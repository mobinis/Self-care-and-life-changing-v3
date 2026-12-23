package com.selfcarehero.nativeapp.domain

import java.net.URI
import java.util.Locale

data class DuplicateCandidateMatch(
    val existingId: String,
    val reason: String, // 'doi' | 'isbn' | 'arxiv' | 'canonical_url' | 'title_author'
    val confidence: String // 'exact' | 'high'
)

data class CuratedValidationOutcome(
    val ok: Boolean,
    val errors: List<String>
)

data class CuratedMergeResult(
    val state: CuratedLibraryState,
    val mergeRecord: CuratedMergeUndoRecord
)

/**
 * Pure domain engine for Cairn's canonical Curated Resources & Research Packs model.
 * Mirrors src/engines/curatedResourceEngine.ts.
 *
 * - Reuses SafeExternalLinkPolicy.normalizeSafeHttpUrl for safe URL validation.
 * - Preserves unknown custom resource types verbatim.
 * - Omits absent metadata from citations instead of fabricating placeholders.
 * - Projects existing AppState library records read-only without duplicating them.
 */
object CuratedResourceEngine {

    private const val MAX_URL_LENGTH = 2048
    private const val MAX_MERGE_HISTORY = 100
    private const val MAX_DELETED_ARCHIVE = 500
    private const val MAX_RESOURCES = 5000
    private const val MAX_PACKS = 500
    private const val MAX_CORRECTIONS = 500

    private val TRACKING_QUERY_PARAMS = setOf(
        "fbclid", "gclid", "dclid", "yclid", "msclkid",
        "mc_cid", "mc_eid", "igshid", "ref_src", "ref_url", "mkt_tok"
    )

    private val VALID_STATUSES = setOf("queued", "reading", "paused", "completed", "archived")
    private val VALID_DIFFICULTIES = setOf("foundations", "intermediate", "advanced")
    private val VALID_PROVENANCES = setOf(
        "manual", "android_share", "browser_share", "deep_research_pack",
        "file_import", "ai_suggestion", "legacy_adapter"
    )
    private val VALID_VERIFICATIONS = setOf(
        "unverified", "verified_by_user", "metadata_fetched", "broken_link"
    )
    private val VALID_SOURCE_ROLES = setOf(
        "primary", "secondary", "review", "opinion", "documentation", "data"
    )
    private val VALID_EVIDENCE_STRENGTHS = setOf(
        "unknown", "preliminary", "moderate", "strong", "conflicting"
    )
    private val VALID_CLAIM_STATUSES = setOf(
        "supported", "uncertain", "contradictory", "open_question"
    )
    private val VALID_LEGACY_STORES = setOf(
        "book", "video", "course", "clx", "exploration", "saved_link"
    )
    private val VALID_CLASSIFICATION_STATUSES = setOf(
        "unclassified", "auto_applied", "needs_review", "confirmed", "rejected"
    )
    private val VALID_CONFIDENCE_TIERS = setOf("high", "medium", "low")

    private val DANGEROUS_KEYS = setOf("__proto__", "constructor", "prototype")

    private val DOI_PREFIX_REGEX = Regex("^https?://(dx\\.)?doi\\.org/", RegexOption.IGNORE_CASE)
    private val DOI_LABEL_REGEX = Regex("^doi:\\s*", RegexOption.IGNORE_CASE)
    private val DOI_VALID_REGEX = Regex("^10\\.\\d{4,9}/\\S+$")

    private val ISBN_LABEL_REGEX = Regex("^isbn(?:[-\\s]?(?:10|13))?[:\\s-]*", RegexOption.IGNORE_CASE)
    private val ISBN_VALID_REGEX = Regex("^(\\d{9}[\\dX]|\\d{13})$")

    private val ARXIV_PREFIX_REGEX = Regex("^https?://arxiv\\.org/(abs|pdf)/", RegexOption.IGNORE_CASE)
    private val ARXIV_LABEL_REGEX = Regex("^arxiv:\\s*", RegexOption.IGNORE_CASE)
    private val ARXIV_PDF_REGEX = Regex("\\.pdf$", RegexOption.IGNORE_CASE)
    private val ARXIV_VALID_REGEX = Regex("^(\\d{4}\\.\\d{4,5}(v\\d+)?|[a-z-]+(\\.[a-z-]+)?/\\d{7}(v\\d+)?)$")

    private val KIND_SEP_REGEX = Regex("[\\s-]+")
    private val KIND_STRIP_REGEX = Regex("[^a-z0-9_]")
    private val TITLE_STRIP_REGEX = Regex("[^a-z0-9\\s]+")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9]")

    fun normalizeResourceKind(raw: String?): String {
        if (raw.isNullOrBlank()) return CuratedResourceKinds.WEB_ARTICLE
        val cleaned = raw.trim()
            .lowercase(Locale.ROOT)
            .replace(KIND_SEP_REGEX, "_")
            .replace(KIND_STRIP_REGEX, "")
            .take(64)
        return cleaned.ifEmpty { CuratedResourceKinds.WEB_ARTICLE }
    }

    fun isKnownResourceKind(kind: String): Boolean = CuratedResourceKinds.ALL_KNOWN.contains(kind)

    fun normalizeCanonicalUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank() || rawUrl.length > MAX_URL_LENGTH) return null
        val safeUrl = SafeExternalLinkPolicy.normalizeSafeHttpUrl(rawUrl) ?: return null
        return try {
            val uri = URI(safeUrl)
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme != "http" && scheme != "https") return null
            if (!uri.rawUserInfo.isNullOrEmpty()) return null
            val host = uri.host?.lowercase(Locale.ROOT) ?: return null
            if (host.length < 2 || host.any { it.isWhitespace() }) return null

            val port = when {
                scheme == "https" && uri.port == 443 -> -1
                scheme == "http" && uri.port == 80 -> -1
                else -> uri.port
            }
            val rawPath = uri.rawPath.orEmpty()
            val normalizedPath = when {
                rawPath.isEmpty() -> "/"
                rawPath.length > 1 && rawPath.endsWith("/") -> rawPath.trimEnd('/')
                else -> rawPath
            }
            val keptQuery = uri.rawQuery
                ?.split("&")
                ?.mapNotNull { pair ->
                    if (pair.isEmpty()) return@mapNotNull null
                    val idx = pair.indexOf('=')
                    val key = if (idx >= 0) pair.substring(0, idx) else pair
                    val value = if (idx >= 0) pair.substring(idx + 1) else ""
                    val lowerKey = key.lowercase(Locale.ROOT)
                    if (lowerKey.startsWith("utm_") || TRACKING_QUERY_PARAMS.contains(lowerKey)) {
                        null
                    } else {
                        key to value
                    }
                }
                ?.sortedWith(compareBy({ it.first }, { it.second }))
                ?.takeIf { it.isNotEmpty() }
                ?.joinToString("&") { (k, v) -> if (v.isEmpty()) k else "$k=$v" }

            val authority = if (port > 0) "$host:$port" else host
            buildString {
                append(scheme)
                append("://")
                append(authority)
                append(normalizedPath)
                if (keptQuery != null) {
                    append('?')
                    append(keptQuery)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeDoi(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .replace(DOI_PREFIX_REGEX, "")
            .replace(DOI_LABEL_REGEX, "")
            .trim()
            .lowercase(Locale.ROOT)
        return if (DOI_VALID_REGEX.matches(cleaned)) cleaned else null
    }

    fun normalizeIsbn(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .replace(ISBN_LABEL_REGEX, "")
            .replace(KIND_SEP_REGEX, "")
            .uppercase(Locale.ROOT)
        return if (ISBN_VALID_REGEX.matches(cleaned)) cleaned else null
    }

    fun normalizeArxivId(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .replace(ARXIV_PREFIX_REGEX, "")
            .replace(ARXIV_LABEL_REGEX, "")
            .replace(ARXIV_PDF_REGEX, "")
            .trim()
            .lowercase(Locale.ROOT)
        return if (ARXIV_VALID_REGEX.matches(cleaned)) cleaned else null
    }

    fun normalizeStableTitleKey(title: String?): String {
        if (title.isNullOrBlank()) return ""
        return title.lowercase(Locale.ROOT)
            .replace(TITLE_STRIP_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    fun createStableResourceId(seedPrefix: String, seedValue: String, fallbackMs: Long = 0L): String {
        val cleanPrefix = seedPrefix.lowercase(Locale.ROOT).replace(KIND_STRIP_REGEX, "").ifEmpty { "res" }
        val input = seedValue.trim().ifEmpty { fallbackMs.toString() }
        var hash = 0x811c9dc5u
        for (ch in input) {
            hash = hash xor ch.code.toUInt()
            hash *= 0x01000193u
        }
        val hex = hash.toString(16).padStart(8, '0')
        val slug = normalizeStableTitleKey(input).replace(" ", "_").take(24).ifEmpty { "item" }
        return "${cleanPrefix}_${slug}_$hex"
    }

    fun findDuplicateCandidates(
        candidate: CuratedResourceRecord,
        existing: List<CuratedResourceRecord>
    ): List<DuplicateCandidateMatch> {
        val matches = mutableListOf<DuplicateCandidateMatch>()
        val candDoi = normalizeDoi(candidate.identifiers.doi)
        val candIsbn = normalizeIsbn(candidate.identifiers.isbn)
        val candArxiv = normalizeArxivId(candidate.identifiers.arxivId)
        val candUrl = normalizeCanonicalUrl(candidate.canonicalUrl ?: candidate.sourceUrl)
        val candTitle = normalizeStableTitleKey(candidate.title)
        val candAuthor = normalizeStableTitleKey(candidate.author)

        for (item in existing) {
            if (item.id == candidate.id || item.archived) continue
            val itemDoi = normalizeDoi(item.identifiers.doi)
            if (candDoi != null && itemDoi != null && candDoi == itemDoi) {
                matches.add(DuplicateCandidateMatch(item.id, "doi", "exact"))
                continue
            }
            val itemIsbn = normalizeIsbn(item.identifiers.isbn)
            if (candIsbn != null && itemIsbn != null && candIsbn == itemIsbn) {
                matches.add(DuplicateCandidateMatch(item.id, "isbn", "exact"))
                continue
            }
            val itemArxiv = normalizeArxivId(item.identifiers.arxivId)
            if (candArxiv != null && itemArxiv != null && candArxiv == itemArxiv) {
                matches.add(DuplicateCandidateMatch(item.id, "arxiv", "exact"))
                continue
            }
            val itemUrl = normalizeCanonicalUrl(item.canonicalUrl ?: item.sourceUrl)
            if (candUrl != null && itemUrl != null && candUrl == itemUrl) {
                matches.add(DuplicateCandidateMatch(item.id, "canonical_url", "exact"))
                continue
            }
            val itemTitle = normalizeStableTitleKey(item.title)
            val itemAuthor = normalizeStableTitleKey(item.author)
            if (candTitle.length >= 6 && candAuthor.length >= 3 && candTitle == itemTitle && candAuthor == itemAuthor) {
                matches.add(DuplicateCandidateMatch(item.id, "title_author", "high"))
            }
        }
        return matches
    }

    fun validateCuratedResource(record: CuratedResourceRecord): CuratedValidationOutcome {
        val errors = mutableListOf<String>()
        if (record.title.isBlank()) {
            errors.add("Resource title is required.")
        }
        if (!record.sourceUrl.isNullOrBlank() && normalizeCanonicalUrl(record.sourceUrl) == null) {
            errors.add("Source URL must be a valid http:// or https:// URL without credentials or control characters.")
        }
        if (!record.canonicalUrl.isNullOrBlank() && normalizeCanonicalUrl(record.canonicalUrl) == null) {
            errors.add("Canonical URL must be a valid http:// or https:// URL.")
        }
        if (!record.thumbnailUrl.isNullOrBlank() && normalizeCanonicalUrl(record.thumbnailUrl) == null) {
            errors.add("Thumbnail URL must be a valid http:// or https:// URL.")
        }
        if (record.progressPercent != null && (record.progressPercent < 0 || record.progressPercent > 100)) {
            errors.add("Progress percentage must be between 0 and 100.")
        }
        if (record.durationSeconds != null && record.durationSeconds < 0) {
            errors.add("Duration cannot be negative.")
        }
        if (record.pageCount != null && record.pageCount < 1) {
            errors.add("Page count must be at least 1.")
        }
        if (record.generatedSummary != null && !record.generatedSummary.isGenerated) {
            errors.add("Generated summaries must explicitly set isGenerated=true.")
        }
        return CuratedValidationOutcome(errors.isEmpty(), errors)
    }

    fun validateResearchPack(pack: ResearchPack): CuratedValidationOutcome {
        val errors = mutableListOf<String>()
        if (pack.title.isBlank()) {
            errors.add("Research pack title is required.")
        }
        if (pack.researchQuestion.isBlank()) {
            errors.add("Research question or subject is required.")
        }
        val refIds = pack.references.map { it.id }.toSet()
        for (ref in pack.references) {
            if (ref.resourceId.isBlank()) {
                errors.add("Reference ${ref.id} must link to a stable resourceId.")
            }
            if (!ref.url.isNullOrBlank() && normalizeCanonicalUrl(ref.url) == null) {
                errors.add("Reference ${ref.id} has an invalid or unsafe URL.")
            }
        }
        for (claim in pack.claims) {
            if (claim.statement.isBlank()) {
                errors.add("Claim ${claim.id} statement cannot be empty.")
            }
            for (rid in claim.referenceIds) {
                if (!refIds.contains(rid)) {
                    errors.add("Claim ${claim.id} references unknown reference ID \"$rid\".")
                }
            }
        }
        return CuratedValidationOutcome(errors.isEmpty(), errors)
    }

    fun formatCitation(record: CuratedResourceRecord, style: String = "plain"): String {
        val title = record.title.trim()
        val author = record.author?.trim()?.ifEmpty { null }
        val date = record.publishedDate?.trim()?.ifEmpty { null }
        val publisher = record.publisher?.trim()?.ifEmpty { null }
        val url = normalizeCanonicalUrl(record.canonicalUrl ?: record.sourceUrl)
        val doi = normalizeDoi(record.identifiers.doi)

        if (style == "bibtex") {
            val baseWord = (author ?: title).split(WHITESPACE_REGEX).firstOrNull().orEmpty().ifEmpty { "ref" }
            val yearPrefix = date?.take(4).orEmpty()
            val keyBase = (baseWord + yearPrefix)
                .lowercase(Locale.ROOT)
                .replace(NON_ALNUM_REGEX, "")
                .ifEmpty { record.id.lowercase(Locale.ROOT).replace(NON_ALNUM_REGEX, "") }
            val fields = mutableListOf("  title = {$title}")
            if (author != null) fields.add("  author = {$author}")
            if (date != null && date.length >= 4 && date.take(4).all { it.isDigit() }) {
                fields.add("  year = {${date.take(4)}}")
            }
            if (publisher != null) fields.add("  publisher = {$publisher}")
            if (doi != null) fields.add("  doi = {$doi}")
            if (url != null) fields.add("  url = {$url}")
            return "@misc{$keyBase,\n${fields.joinToString(",\n")}\n}"
        }

        if (style == "apa_like") {
            val parts = mutableListOf<String>()
            if (author != null) parts.add("$author.")
            if (date != null) parts.add("($date).")
            parts.add("$title.")
            if (publisher != null) parts.add("$publisher.")
            if (doi != null) parts.add("https://doi.org/$doi")
            else if (url != null) parts.add(url)
            return parts.joinToString(" ")
        }

        val parts = mutableListOf<String>()
        if (author != null) parts.add(author)
        if (date != null) parts.add("($date)")
        parts.add(title)
        if (publisher != null) parts.add(publisher)
        if (doi != null) parts.add("DOI: $doi")
        else if (url != null) parts.add(url)
        return parts.joinToString(" — ")
    }

    private fun dedupeStrings(items: List<String>): List<String> {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<String>()
        for (raw in items) {
            val trimmed = raw.trim()
            val key = trimmed.lowercase(Locale.ROOT)
            if (trimmed.isEmpty() || !seen.add(key)) continue
            out.add(trimmed)
        }
        return out
    }

    fun mergeResources(
        state: CuratedLibraryState,
        primaryId: String,
        secondaryId: String,
        nowMs: Long
    ): CuratedMergeResult? {
        if (primaryId == secondaryId) return null
        val primary = state.resources.find { it.id == primaryId } ?: return null
        val secondary = state.resources.find { it.id == secondaryId } ?: return null

        val mergeId = createStableResourceId("merge", "${primaryId}_${secondaryId}_$nowMs", nowMs)
        val mergedNotes = listOf(primary.userNotes.trim(), secondary.userNotes.trim())
            .filter { it.isNotEmpty() }
            .joinToString("\n\n---\n\n")

        val seenLinks = primary.linkedEntities.map { "${it.type}:${it.id}" }.toMutableSet()
        val mergedLinks = primary.linkedEntities + secondary.linkedEntities.filter {
            seenLinks.add("${it.type}:${it.id}")
        }

        val seenHighlights = primary.highlights.map { it.text.trim().lowercase(Locale.ROOT) }.toMutableSet()
        val mergedHighlights = primary.highlights + secondary.highlights.filter {
            seenHighlights.add(it.text.trim().lowercase(Locale.ROOT))
        }

        val maxProgress = when {
            primary.progressPercent == null && secondary.progressPercent == null -> null
            else -> maxOf(primary.progressPercent ?: 0, secondary.progressPercent ?: 0)
        }

        val merged = primary.copy(
            subtitle = primary.subtitle ?: secondary.subtitle,
            description = primary.description ?: secondary.description,
            canonicalUrl = primary.canonicalUrl ?: secondary.canonicalUrl,
            sourceUrl = primary.sourceUrl ?: secondary.sourceUrl,
            author = primary.author ?: secondary.author,
            publisher = primary.publisher ?: secondary.publisher,
            publishedDate = primary.publishedDate ?: secondary.publishedDate,
            accessedDate = primary.accessedDate ?: secondary.accessedDate,
            language = primary.language ?: secondary.language,
            durationSeconds = primary.durationSeconds ?: secondary.durationSeconds,
            pageCount = primary.pageCount ?: secondary.pageCount,
            format = primary.format ?: secondary.format,
            sourceIdentity = primary.sourceIdentity ?: secondary.sourceIdentity,
            thumbnailUrl = primary.thumbnailUrl ?: secondary.thumbnailUrl,
            identifiers = ResourceIdentifiers(
                doi = primary.identifiers.doi ?: secondary.identifiers.doi,
                isbn = primary.identifiers.isbn ?: secondary.identifiers.isbn,
                arxivId = primary.identifiers.arxivId ?: secondary.identifiers.arxivId,
                pmid = primary.identifiers.pmid ?: secondary.identifiers.pmid,
                other = secondary.identifiers.other + primary.identifiers.other
            ),
            tags = dedupeStrings(primary.tags + secondary.tags),
            prerequisites = dedupeStrings(primary.prerequisites + secondary.prerequisites),
            linkedEntities = mergedLinks,
            userNotes = mergedNotes,
            highlights = mergedHighlights,
            favorite = primary.favorite || secondary.favorite,
            inStudyQueue = primary.inStudyQueue || secondary.inStudyQueue,
            progressPercent = maxProgress,
            mergedFromIds = dedupeStrings(primary.mergedFromIds + listOf(secondary.id) + secondary.mergedFromIds),
            extraMetadata = secondary.extraMetadata + primary.extraMetadata,
            updatedAtMs = nowMs
        )

        val mergeRecord = CuratedMergeUndoRecord(
            mergeId = mergeId,
            primaryId = primaryId,
            secondaryId = secondaryId,
            primaryBefore = primary,
            secondaryBefore = secondary,
            mergedAtMs = nowMs
        )

        val updatedPacks = state.researchPacks.map { pack ->
            pack.copy(
                references = pack.references.map { ref ->
                    if (ref.resourceId == secondaryId) ref.copy(resourceId = primaryId) else ref
                }
            )
        }

        val updatedState = state.copy(
            resources = state.resources
                .filterNot { it.id == secondaryId }
                .map { if (it.id == primaryId) merged else it },
            researchPacks = updatedPacks,
            mergeHistory = (state.mergeHistory + mergeRecord).takeLast(MAX_MERGE_HISTORY)
        )
        return CuratedMergeResult(updatedState, mergeRecord)
    }

    fun undoMerge(state: CuratedLibraryState, mergeId: String): CuratedLibraryState {
        val entry = state.mergeHistory.find { it.mergeId == mergeId } ?: return state
        val withoutMerged = state.resources.filterNot { it.id == entry.primaryId || it.id == entry.secondaryId }
        return state.copy(
            resources = withoutMerged + entry.primaryBefore + entry.secondaryBefore,
            mergeHistory = state.mergeHistory.filterNot { it.mergeId == mergeId }
        )
    }

    fun archiveResource(
        state: CuratedLibraryState,
        id: String,
        archived: Boolean,
        nowMs: Long
    ): CuratedLibraryState {
        return state.copy(
            resources = state.resources.map { r ->
                if (r.id == id) {
                    val nextStatus = when {
                        archived -> "archived"
                        r.status == "archived" -> "queued"
                        else -> r.status
                    }
                    r.copy(archived = archived, status = nextStatus, updatedAtMs = nowMs)
                } else {
                    r
                }
            }
        )
    }

    fun softDeleteResource(
        state: CuratedLibraryState,
        id: String,
        nowMs: Long
    ): CuratedLibraryState {
        val target = state.resources.find { it.id == id } ?: return state
        val archivedCopy = target.copy(archived = true, updatedAtMs = nowMs)
        return state.copy(
            resources = state.resources.filterNot { it.id == id },
            deletedArchive = (listOf(archivedCopy) + state.deletedArchive).take(MAX_DELETED_ARCHIVE)
        )
    }

    fun restoreDeletedResource(
        state: CuratedLibraryState,
        id: String,
        nowMs: Long
    ): CuratedLibraryState {
        val target = state.deletedArchive.find { it.id == id } ?: return state
        val alreadyPresent = state.resources.any { it.id == id }
        return state.copy(
            deletedArchive = state.deletedArchive.filterNot { it.id == id },
            resources = if (alreadyPresent) state.resources else state.resources + target.copy(archived = false, updatedAtMs = nowMs)
        )
    }

    /**
     * Zero-duplication read-only adapter projecting existing Native AppState records
     * (bookResources, videoResources, courses, clxLibrary, explorationItems.savedResources)
     * into canonical CuratedResourceRecord shape.
     * Unknown metadata remains null. Legacy stores remain untouched.
     */
    fun projectExistingLibraryResources(state: AppState): List<CuratedResourceRecord> {
        val projected = mutableListOf<CuratedResourceRecord>()

        for (book in state.bookResources) {
            val status = when (book.status) {
                "completed", "finished" -> "completed"
                "reading" -> "reading"
                else -> "queued"
            }
            val progress = when {
                book.readingProgressPercent in 0..100 && book.readingProgressPercent > 0 -> book.readingProgressPercent
                book.totalPages > 0 -> ((book.pagesRead.toDouble() / book.totalPages.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                else -> null
            }
            projected.add(
                CuratedResourceRecord(
                    id = "book:${book.id}",
                    kind = CuratedResourceKinds.BOOK,
                    title = book.title,
                    subtitle = book.subtitle.trim().ifEmpty { null },
                    description = book.description.trim().ifEmpty { null },
                    author = book.author.trim().ifEmpty { null },
                    canonicalUrl = normalizeCanonicalUrl(book.externalUrl),
                    sourceUrl = normalizeCanonicalUrl(book.externalUrl),
                    pageCount = book.totalPages.takeIf { it > 0 },
                    format = book.format?.trim()?.ifEmpty { null },
                    tags = listOfNotNull(book.category.trim().ifEmpty { null }),
                    domainId = book.linkedDomainId,
                    skillId = book.linkedSkillId,
                    userNotes = book.userNotes,
                    highlights = book.favoriteQuotes.orEmpty()
                        .filter { it.isNotBlank() }
                        .mapIndexed { idx, quote ->
                            ResourceHighlight(id = "book:${book.id}:quote:$idx", text = quote.trim())
                        },
                    status = status,
                    progressPercent = progress,
                    favorite = book.isFavorite,
                    inStudyQueue = book.inStudyQueue || status == "reading",
                    provenance = "legacy_adapter",
                    verificationStatus = "unverified",
                    legacyRef = LegacyResourceRef(store = "book", sourceId = book.id),
                    updatedAtMs = book.lastReadTimestamp ?: 0L
                )
            )
        }

        for (video in state.videoResources) {
            val safeUrl = normalizeCanonicalUrl(video.url)
            projected.add(
                CuratedResourceRecord(
                    id = "video:${video.id}",
                    kind = CuratedResourceKinds.VIDEO,
                    title = video.title,
                    description = video.description.trim().ifEmpty { null },
                    canonicalUrl = safeUrl,
                    sourceUrl = safeUrl,
                    author = video.instructor?.trim()?.ifEmpty { null },
                    publisher = video.platform?.trim()?.ifEmpty { null },
                    sourceIdentity = video.platform?.trim()?.ifEmpty { null },
                    tags = dedupeStrings(listOfNotNull(video.category.trim().ifEmpty { null }) + video.tags),
                    domainId = video.linkedDomainId,
                    skillId = video.linkedSkillId,
                    userNotes = video.userNotes.orEmpty(),
                    status = if ((video.playCount ?: 0) > 0) "reading" else "queued",
                    favorite = video.isFavorite,
                    inStudyQueue = video.inStudyQueue,
                    provenance = "legacy_adapter",
                    verificationStatus = "unverified",
                    legacyRef = LegacyResourceRef(store = "video", sourceId = video.id),
                    updatedAtMs = video.lastPlayedTimestamp ?: 0L
                )
            )
        }

        for (course in state.courses.orEmpty()) {
            val safeUrl = normalizeCanonicalUrl(course.externalUrl)
            val allLessons = course.modules.flatMap { it.lessons }
            val completedLessons = allLessons.count { it.completed }
            val progress = if (allLessons.isNotEmpty()) {
                ((completedLessons.toDouble() / allLessons.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
            } else {
                null
            }
            val mappedStatus = when (course.status) {
                "completed" -> "completed"
                "active" -> "reading"
                "paused" -> "paused"
                else -> "queued"
            }
            val links = buildList {
                if (!course.linkedGoalId.isNullOrBlank()) add(ResourceEntityLink("goal", course.linkedGoalId))
                if (!course.linkedRoadmapGoalId.isNullOrBlank()) add(ResourceEntityLink("roadmap_goal", course.linkedRoadmapGoalId))
                if (!course.linkedTargetId.isNullOrBlank()) add(ResourceEntityLink("target", course.linkedTargetId))
            }
            projected.add(
                CuratedResourceRecord(
                    id = "course:${course.id}",
                    kind = CuratedResourceKinds.COURSE,
                    title = course.title,
                    subtitle = course.subtitle.trim().ifEmpty { null },
                    description = course.description.trim().ifEmpty { null },
                    canonicalUrl = safeUrl,
                    sourceUrl = safeUrl,
                    author = course.providerOrInstructor.trim().ifEmpty { null },
                    tags = dedupeStrings(listOfNotNull(course.category.trim().ifEmpty { null }) + course.tags),
                    domainId = course.linkedDomainId,
                    skillId = course.linkedSkillId,
                    difficulty = course.difficulty.takeIf { VALID_DIFFICULTIES.contains(it) },
                    linkedEntities = links,
                    userNotes = course.notes,
                    status = mappedStatus,
                    progressPercent = progress,
                    favorite = course.isFavorite,
                    inStudyQueue = course.inStudyQueue || mappedStatus == "reading",
                    provenance = "legacy_adapter",
                    verificationStatus = "unverified",
                    legacyRef = LegacyResourceRef(store = "course", sourceId = course.id),
                    createdAtMs = course.createdAt,
                    updatedAtMs = course.updatedAt
                )
            )
        }

        val clx = state.clxLibrary
        if (clx != null) {
            for (pkg in clx.packages.values) {
                val manifest = pkg.manifest
                val progressObj = clx.progressByPackage[manifest.packageId]
                val totalUnits = pkg.modules.sumOf { it.units.size }
                val doneUnits = progressObj?.completedUnitIds?.size ?: 0
                val progress = if (totalUnits > 0) {
                    ((doneUnits.toDouble() / totalUnits.toDouble()) * 100.0).toInt().coerceIn(0, 100)
                } else {
                    null
                }
                val diff = manifest.difficultyRange.lowercase(Locale.ROOT).takeIf { VALID_DIFFICULTIES.contains(it) }
                projected.add(
                    CuratedResourceRecord(
                        id = "clx:${manifest.packageId}",
                        kind = CuratedResourceKinds.COURSE,
                        title = manifest.title,
                        subtitle = manifest.subtitle.trim().ifEmpty { null },
                        description = manifest.subtitle.trim().ifEmpty { null },
                        publisher = manifest.attribution.trim().ifEmpty { null },
                        format = "clx",
                        tags = manifest.domainTags,
                        domainId = manifest.domainTags.firstOrNull(),
                        difficulty = diff,
                        prerequisites = manifest.prerequisites,
                        status = when {
                            totalUnits > 0 && doneUnits >= totalUnits -> "completed"
                            doneUnits > 0 -> "reading"
                            else -> "queued"
                        },
                        progressPercent = progress,
                        inStudyQueue = doneUnits in 1 until totalUnits,
                        provenance = "legacy_adapter",
                        verificationStatus = "verified_by_user",
                        legacyRef = LegacyResourceRef(store = "clx", sourceId = manifest.packageId)
                    )
                )
            }
        }

        for (exp in state.explorationItems.orEmpty()) {
            for ((idx, saved) in exp.savedResources.withIndex()) {
                val safeUrl = normalizeCanonicalUrl(saved.url)
                if (saved.title.isBlank() && safeUrl == null) continue
                projected.add(
                    CuratedResourceRecord(
                        id = "exploration:${exp.id}:link:$idx",
                        kind = CuratedResourceKinds.WEB_ARTICLE,
                        title = saved.title.trim().ifEmpty { safeUrl ?: "Saved link" },
                        canonicalUrl = safeUrl,
                        sourceUrl = safeUrl,
                        linkedEntities = listOf(ResourceEntityLink("exploration", exp.id, exp.title)),
                        userNotes = saved.notes.orEmpty(),
                        provenance = "legacy_adapter",
                        verificationStatus = "unverified",
                        legacyRef = LegacyResourceRef(store = "saved_link", sourceId = "${exp.id}:$idx"),
                        createdAtMs = exp.createdAt,
                        updatedAtMs = exp.updatedAt
                    )
                )
            }
        }

        state.curatedLibrary?.resources?.let { projected.addAll(it) }
        return projected
    }

    fun sanitizeCuratedLibraryState(raw: CuratedLibraryState?): CuratedLibraryState {
        if (raw == null) return CuratedLibraryState()
        val resources = raw.resources.mapNotNull(::sanitizeResource).take(MAX_RESOURCES)
        val packs = raw.researchPacks.mapNotNull(::sanitizePack).take(MAX_PACKS)
        val deleted = raw.deletedArchive.mapNotNull(::sanitizeResource).take(MAX_DELETED_ARCHIVE)
        val history = raw.mergeHistory.mapNotNull { entry ->
            val p = sanitizeResource(entry.primaryBefore) ?: return@mapNotNull null
            val s = sanitizeResource(entry.secondaryBefore) ?: return@mapNotNull null
            if (entry.mergeId.isBlank() || entry.primaryId.isBlank() || entry.secondaryId.isBlank()) return@mapNotNull null
            entry.copy(primaryBefore = p, secondaryBefore = s)
        }.takeLast(MAX_MERGE_HISTORY)
        val corrections = raw.classificationCorrections
            .mapNotNull(::sanitizeCorrection)
            .takeLast(MAX_CORRECTIONS)
        return CuratedLibraryState(
            version = 1,
            resources = resources,
            researchPacks = packs,
            mergeHistory = history,
            deletedArchive = deleted,
            classificationCorrections = corrections
        )
    }

    private fun sanitizeClassification(raw: ResourceClassificationState?): ResourceClassificationState? {
        if (raw == null) return null
        val clampedConf = if (raw.confidence.isFinite()) raw.confidence.coerceIn(0.0, 1.0) else 0.0
        val status = if (VALID_CLASSIFICATION_STATUSES.contains(raw.status)) raw.status else "unclassified"
        val tier = if (VALID_CONFIDENCE_TIERS.contains(raw.confidenceTier)) {
            raw.confidenceTier
        } else {
            when {
                clampedConf >= 0.78 -> "high"
                clampedConf >= 0.45 -> "medium"
                else -> "low"
            }
        }
        val cleanEvidence = raw.evidence.take(40).mapNotNull { ev ->
            if (ev.field.isBlank() || ev.target.isBlank()) return@mapNotNull null
            val w = if (ev.weight.isFinite()) ev.weight.coerceIn(-1.0, 2.0) else 0.0
            ClassificationEvidence(
                field = ev.field.trim().take(48),
                signal = ev.signal.trim().take(120),
                target = ev.target.trim().take(120),
                weight = w,
                reason = ev.reason.trim().take(240)
            )
        }
        val cleanLinks = raw.suggestedEntityLinks.take(32).mapNotNull { link ->
            if (link.type.isBlank() || link.id.isBlank()) return@mapNotNull null
            ResourceEntityLink(
                type = link.type.trim().take(64),
                id = link.id.trim().take(128),
                label = link.label?.trim()?.ifEmpty { null }?.take(120)
            )
        }
        return ResourceClassificationState(
            status = status,
            classifierVersion = raw.classifierVersion.trim().ifEmpty { "det_v1" }.take(40),
            origin = raw.origin.trim().ifEmpty { "deterministic" }.take(80),
            suggestedKind = raw.suggestedKind?.let(::normalizeResourceKind),
            suggestedDomainIds = dedupeStrings(raw.suggestedDomainIds).take(16),
            suggestedPdDomainIds = dedupeStrings(raw.suggestedPdDomainIds).take(12),
            suggestedMoneyTrackIds = dedupeStrings(raw.suggestedMoneyTrackIds).take(12),
            suggestedDifficulty = raw.suggestedDifficulty?.takeIf { VALID_DIFFICULTIES.contains(it) },
            suggestedAudience = raw.suggestedAudience?.trim()?.ifEmpty { null }?.take(160),
            suggestedTags = dedupeStrings(raw.suggestedTags).take(24),
            suggestedEntityLinks = cleanLinks,
            confidence = clampedConf,
            confidenceTier = tier,
            evidence = cleanEvidence,
            rationale = raw.rationale.trim().take(600),
            evaluatedAtMs = raw.evaluatedAtMs.coerceAtLeast(0L)
        )
    }

    private fun sanitizeCorrection(raw: ClassificationCorrectionRecord): ClassificationCorrectionRecord? {
        if (raw.resourceId.isBlank() || raw.canonicalKey.isBlank()) return null
        return ClassificationCorrectionRecord(
            resourceId = raw.resourceId.trim().take(128),
            canonicalKey = raw.canonicalKey.trim().take(512),
            hostKey = raw.hostKey?.trim()?.ifEmpty { null }?.take(180),
            acceptedDomainIds = dedupeStrings(raw.acceptedDomainIds).take(16),
            rejectedDomainIds = dedupeStrings(raw.rejectedDomainIds).take(16),
            confirmedKind = raw.confirmedKind?.let(::normalizeResourceKind),
            userTags = dedupeStrings(raw.userTags).take(32),
            correctedAtMs = raw.correctedAtMs.coerceAtLeast(0L)
        )
    }

    private fun sanitizeMap(raw: Map<String, String>, maxEntries: Int = 32): Map<String, String> {
        val out = linkedMapOf<String, String>()
        for ((k, v) in raw) {
            if (out.size >= maxEntries) break
            if (DANGEROUS_KEYS.contains(k)) continue
            out[k.take(64)] = v.take(500)
        }
        return out
    }

    private fun sanitizeResource(r: CuratedResourceRecord): CuratedResourceRecord? {
        if (r.id.isBlank() || r.title.isBlank()) return null
        val safeSource = normalizeCanonicalUrl(r.sourceUrl)
        val safeCanonical = normalizeCanonicalUrl(r.canonicalUrl) ?: safeSource
        val safeThumb = normalizeCanonicalUrl(r.thumbnailUrl)
        val safeGen = r.generatedSummary?.takeIf { it.isGenerated && it.text.isNotBlank() }?.copy(
            text = r.generatedSummary.text.trim().take(8000),
            modelOrOrigin = r.generatedSummary.modelOrOrigin.trim().ifEmpty { "unknown" }.take(120)
        )
        return r.copy(
            id = r.id.trim().take(128),
            kind = normalizeResourceKind(r.kind),
            title = r.title.trim().take(400),
            subtitle = r.subtitle?.trim()?.ifEmpty { null }?.take(400),
            description = r.description?.trim()?.ifEmpty { null }?.take(4000),
            canonicalUrl = safeCanonical,
            sourceUrl = safeSource,
            thumbnailUrl = safeThumb,
            identifiers = ResourceIdentifiers(
                doi = normalizeDoi(r.identifiers.doi),
                isbn = normalizeIsbn(r.identifiers.isbn),
                arxivId = normalizeArxivId(r.identifiers.arxivId),
                pmid = r.identifiers.pmid?.trim()?.ifEmpty { null }?.take(64),
                other = sanitizeMap(r.identifiers.other, 16)
            ),
            tags = dedupeStrings(r.tags).take(32),
            prerequisites = dedupeStrings(r.prerequisites).take(20),
            difficulty = r.difficulty?.takeIf { VALID_DIFFICULTIES.contains(it) },
            status = if (VALID_STATUSES.contains(r.status)) r.status else "queued",
            progressPercent = r.progressPercent?.coerceIn(0, 100),
            durationSeconds = r.durationSeconds?.takeIf { it >= 0 },
            pageCount = r.pageCount?.takeIf { it >= 1 },
            provenance = if (VALID_PROVENANCES.contains(r.provenance)) r.provenance else "manual",
            verificationStatus = if (VALID_VERIFICATIONS.contains(r.verificationStatus)) r.verificationStatus else "unverified",
            generatedSummary = safeGen,
            legacyRef = r.legacyRef?.takeIf { VALID_LEGACY_STORES.contains(it.store) && it.sourceId.isNotBlank() },
            classification = sanitizeClassification(r.classification),
            extraMetadata = sanitizeMap(r.extraMetadata, 32)
        )
    }

    private fun sanitizePack(p: ResearchPack): ResearchPack? {
        if (p.id.isBlank() || p.title.isBlank()) return null
        val refs = p.references.filter { it.id.isNotBlank() && it.resourceId.isNotBlank() }.take(200).map { ref ->
            ref.copy(
                role = if (VALID_SOURCE_ROLES.contains(ref.role)) ref.role else "secondary",
                sourceType = ref.sourceType?.let(::normalizeResourceKind),
                url = normalizeCanonicalUrl(ref.url)
            )
        }
        val claims = p.claims.filter { it.id.isNotBlank() && it.statement.isNotBlank() }.take(300).map { c ->
            c.copy(
                evidenceStrength = if (VALID_EVIDENCE_STRENGTHS.contains(c.evidenceStrength)) c.evidenceStrength else "unknown",
                status = if (VALID_CLAIM_STATUSES.contains(c.status)) c.status else "uncertain"
            )
        }
        return p.copy(
            id = p.id.trim().take(128),
            title = p.title.trim().take(300),
            references = refs,
            claims = claims,
            tags = dedupeStrings(p.tags).take(32)
        )
    }
}
