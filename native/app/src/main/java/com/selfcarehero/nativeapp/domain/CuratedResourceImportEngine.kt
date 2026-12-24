package com.selfcarehero.nativeapp.domain

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

object DuplicateResolutionActions {
    const val ADD_NEW = "add_new"
    const val SKIP_DUPLICATE = "skip_duplicate"
    const val MERGE_INTO_EXISTING = "merge_into_existing"
}

object TargetPackModes {
    const val RESOURCES_ONLY = "resources_only"
    const val NEW_PACK = "new_pack"
    const val EXISTING_PACK = "existing_pack"
}

data class StagedImportResource(
    val tempId: String,
    val include: Boolean = true,
    val valid: Boolean = true,
    val error: String? = null,
    val kind: String = CuratedResourceKinds.WEB_ARTICLE,
    val title: String = "",
    val author: String? = null,
    val publisher: String? = null,
    val publishedDate: String? = null,
    val description: String? = null,
    val sourceUrl: String? = null,
    val canonicalUrl: String? = null,
    val rawInputUrl: String? = null,
    val doi: String? = null,
    val isbn: String? = null,
    val arxivId: String? = null,
    val tags: List<String> = emptyList(),
    val userNotes: String = "",
    val provenance: String = "manual",
    val attachmentRef: String? = null,
    val extractionStatus: String? = "local_only",
    val extractionNote: String? = null,
    val duplicateMatch: DuplicateCandidateMatch? = null,
    val duplicateAction: String = DuplicateResolutionActions.ADD_NEW,
    val localCitationRefId: String? = null,
    val sourceRole: String = "secondary",
    val needsCitationReview: Boolean = false
)

data class StagedResearchPackDraft(
    val title: String,
    val researchQuestion: String,
    val scope: String = "",
    val intendedOutcome: String = "",
    val date: String = "",
    val claims: List<ResearchClaim> = emptyList(),
    val sourceFacts: String = "",
    val interpretation: String = "",
    val openQuestions: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val hasUnresolvedCitations: Boolean = false
)

data class ImportStagePreview(
    val format: String,
    val items: List<StagedImportResource> = emptyList(),
    val packDraft: StagedResearchPackDraft? = null,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val hasAnyValid: Boolean = false
)

data class CommitImportOptions(
    val targetPackMode: String = TargetPackModes.RESOURCES_ONLY,
    val existingPackId: String? = null,
    val newPackTitle: String? = null,
    val newPackQuestion: String? = null,
    val newPackScope: String? = null,
    val newPackOutcome: String? = null,
    val nowMs: Long = System.currentTimeMillis()
)

data class CommitImportResult(
    val nextLibrary: CuratedLibraryState,
    val addedCount: Int,
    val mergedCount: Int,
    val skippedCount: Int,
    val failedCount: Int,
    val committedPackId: String? = null,
    val errors: List<String> = emptyList()
)

/**
 * Pure Kotlin resource capture, validation, bulk import, and idempotent commit engine.
 * Mirrors src/engines/curatedResourceImportEngine.ts.
 */
object CuratedResourceImportEngine {

    const val MAX_TEXT_IMPORT_BYTES = 2 * 1024 * 1024

    private val LINE_MD_LINK_REGEX = Regex("^(?:[-*]|\\d+\\.)?\\s*\\[([^\\]]+)\\]\\(([^)\\s]+)\\)(?:\\s*[—-]\\s*(.+))?$")
    private val LINE_URL_EXTRACT_REGEX = Regex("(https?://\\S+|(?:javascript|data|file|ftp)://?\\S*)", RegexOption.IGNORE_CASE)
    private val BIB_ENTRY_REGEX = Regex("@([a-zA-Z]+)\\s*\\{\\s*([^,\\s]+)\\s*,([\\s\\S]*?)\\n\\s*\\}")
    private val MD_QUESTION_HEADER = Regex("^##+\\s*(?:research\\s+)?question\\b", RegexOption.IGNORE_CASE)
    private val MD_SOURCES_HEADER = Regex("^##+\\s*(sources|references|citations|links)", RegexOption.IGNORE_CASE)
    private val MD_CLAIMS_HEADER = Regex("^##+\\s*(claims|findings|key findings|summary)", RegexOption.IGNORE_CASE)
    private val MD_QUESTIONS_HEADER = Regex("^##+\\s*(open questions|gaps|uncertainties)", RegexOption.IGNORE_CASE)
    private val MD_REF_DEF_REGEX = Regex("^\\[([A-Za-z0-9_-]{1,24})\\]:\\s*(\\S+)(?:\\s+[\"']?(.+?)[\"']?)?$")
    private val MD_NUMBERED_SRC_REGEX = Regex(
        "^(?:[-*]|(\\d+)\\.)?\\s*(?:\\[([A-Za-z0-9_-]{1,24})\\])?\\s*\\[([^\\]]+)\\]\\(([^)\\s]+)\\)(?:\\s*[—:-]\\s*(.+))?$"
    )
    private val MD_BARE_SRC_REGEX = Regex(
        "^(?:[-*]|\\d+\\.)\\s*(?:\\[([A-Za-z0-9_-]{1,24})\\])?\\s*(.*?)\\s+(https?://\\S+|(?:javascript|data|file|ftp)://?\\S*)$",
        RegexOption.IGNORE_CASE
    )
    private val MD_INLINE_LINK_REGEX = Regex("\\[([^\\]]+)\\]\\(([^)\\s]+)\\)")
    private val MD_CITE_KEY_REGEX = Regex("\\[([0-9A-Za-z_-]{1,12})\\](?!\\()")
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun stageUrlInput(
        rawUrl: String,
        state: AppState,
        customTitle: String? = null,
        customKind: String? = null,
        notes: String = "",
        tags: List<String> = emptyList(),
        provenance: String = "manual"
    ): ImportStagePreview {
        val catalog = CuratedResourceEngine.projectExistingLibraryResources(state)
        return when (val ssrf = CuratedNetworkSafety.checkSsrfSafeHttpUrl(rawUrl)) {
            is SsrfUrlCheckResult.Blocked -> {
                ImportStagePreview(
                    format = "single_url",
                    errors = listOf(ssrf.reason),
                    hasAnyValid = false,
                    items = listOf(
                        StagedImportResource(
                            tempId = "stage_url_invalid_0",
                            include = false,
                            valid = false,
                            error = ssrf.reason,
                            kind = customKind ?: CuratedResourceKinds.WEB_ARTICLE,
                            title = customTitle?.trim()?.ifEmpty { null } ?: rawUrl.trim().ifEmpty { "Invalid URL" },
                            rawInputUrl = rawUrl,
                            tags = tags,
                            userNotes = notes,
                            provenance = provenance,
                            duplicateAction = DuplicateResolutionActions.SKIP_DUPLICATE
                        )
                    )
                )
            }
            is SsrfUrlCheckResult.Allowed -> {
                val safeUrl = ssrf.canonicalUrl
                val item = attachDuplicateStatus(
                    StagedImportResource(
                        tempId = CuratedResourceEngine.createStableResourceId("stage", safeUrl),
                        include = true,
                        valid = true,
                        kind = customKind?.takeIf { it.isNotBlank() }
                            ?.let(CuratedResourceEngine::normalizeResourceKind)
                            ?: inferKindFromUrl(safeUrl),
                        title = customTitle?.trim()?.ifEmpty { null } ?: fallbackTitleFromUrl(safeUrl),
                        sourceUrl = safeUrl,
                        canonicalUrl = safeUrl,
                        rawInputUrl = rawUrl,
                        doi = CuratedResourceEngine.normalizeDoi(safeUrl),
                        arxivId = CuratedResourceEngine.normalizeArxivId(safeUrl),
                        tags = tags,
                        userNotes = notes,
                        provenance = provenance,
                        extractionStatus = "local_only",
                        extractionNote = "Saved locally from URL; external metadata not fetched yet."
                    ),
                    catalog
                )
                ImportStagePreview(
                    format = "single_url",
                    items = listOf(item),
                    hasAnyValid = true
                )
            }
        }
    }

    fun stageMultiUrlLines(
        rawText: String,
        state: AppState,
        provenance: String = "manual"
    ): ImportStagePreview {
        val catalog = CuratedResourceEngine.projectExistingLibraryResources(state)
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val items = mutableListOf<StagedImportResource>()
        val errors = mutableListOf<String>()
        val seenBatchUrls = mutableSetOf<String>()

        lines.forEachIndexed { idx, line ->
            val mdMatch = LINE_MD_LINK_REGEX.matchEntire(line)
            var candTitle = ""
            var candUrl = line
            var candNotes = ""
            if (mdMatch != null) {
                candTitle = mdMatch.groupValues[1].trim()
                candUrl = mdMatch.groupValues[2].trim()
                candNotes = mdMatch.groupValues[3].trim()
            } else {
                val urlMatch = LINE_URL_EXTRACT_REGEX.find(line)
                if (urlMatch != null) {
                    candUrl = urlMatch.groupValues[1].trimEnd(')', ',', '.', ';')
                    candTitle = line.replace(urlMatch.groupValues[1], "")
                        .trimStart('-', '*', '.', ')', ' ', '—')
                        .trimEnd('-', ' ', '—')
                        .trim()
                }
            }

            when (val ssrf = CuratedNetworkSafety.checkSsrfSafeHttpUrl(candUrl)) {
                is SsrfUrlCheckResult.Blocked -> {
                    val err = "Line ${idx + 1}: ${ssrf.reason}"
                    errors.add(err)
                    items.add(
                        StagedImportResource(
                            tempId = "batch_bad_$idx",
                            include = false,
                            valid = false,
                            error = ssrf.reason,
                            title = candTitle.ifEmpty { candUrl.take(80) },
                            rawInputUrl = candUrl,
                            provenance = provenance,
                            duplicateAction = DuplicateResolutionActions.SKIP_DUPLICATE
                        )
                    )
                }
                is SsrfUrlCheckResult.Allowed -> {
                    val safeUrl = ssrf.canonicalUrl
                    if (seenBatchUrls.add(safeUrl)) {
                        items.add(
                            attachDuplicateStatus(
                                StagedImportResource(
                                    tempId = CuratedResourceEngine.createStableResourceId("batch", "${idx}_$safeUrl"),
                                    include = true,
                                    valid = true,
                                    kind = inferKindFromUrl(safeUrl),
                                    title = candTitle.ifEmpty { fallbackTitleFromUrl(safeUrl) },
                                    sourceUrl = safeUrl,
                                    canonicalUrl = safeUrl,
                                    rawInputUrl = candUrl,
                                    doi = CuratedResourceEngine.normalizeDoi(safeUrl),
                                    arxivId = CuratedResourceEngine.normalizeArxivId(safeUrl),
                                    userNotes = candNotes,
                                    provenance = provenance,
                                    extractionStatus = "local_only"
                                ),
                                catalog
                            )
                        )
                    }
                }
            }
        }

        return ImportStagePreview(
            format = "multi_url",
            items = items,
            errors = errors,
            hasAnyValid = items.any { it.valid }
        )
    }

    fun stageCsvImport(rawCsv: String, state: AppState, provenance: String = "file_import"): ImportStagePreview {
        if (rawCsv.length > MAX_TEXT_IMPORT_BYTES) {
            return ImportStagePreview(
                format = "csv",
                errors = listOf("CSV exceeds the 2 MB import safety limit."),
                hasAnyValid = false
            )
        }
        val rows = parseCsvRows(rawCsv)
        if (rows.size < 2) {
            return ImportStagePreview(
                format = "csv",
                errors = listOf("CSV must contain a header row and at least one data row."),
                hasAnyValid = false
            )
        }
        val headers = rows.first().map { h ->
            h.lowercase(Locale.ROOT).filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }
        }
        fun col(row: List<String>, vararg names: String): String {
            for (name in names) {
                val idx = headers.indexOf(name)
                if (idx >= 0 && idx < row.size && row[idx].isNotBlank()) return row[idx].trim()
            }
            return ""
        }

        val catalog = CuratedResourceEngine.projectExistingLibraryResources(state)
        val items = mutableListOf<StagedImportResource>()
        val errors = mutableListOf<String>()

        for (i in 1 until rows.size) {
            val r = rows[i]
            val title = col(r, "title", "name")
            val urlRaw = col(r, "url", "link", "sourceurl")
            val kind = CuratedResourceEngine.normalizeResourceKind(col(r, "kind", "type").ifEmpty { null })
            val author = col(r, "author", "creator").ifEmpty { null }
            val publisher = col(r, "publisher", "site").ifEmpty { null }
            val publishedDate = col(r, "publisheddate", "date", "year").ifEmpty { null }
            val doi = CuratedResourceEngine.normalizeDoi(col(r, "doi"))
            val isbn = CuratedResourceEngine.normalizeIsbn(col(r, "isbn"))
            val arxivId = CuratedResourceEngine.normalizeArxivId(col(r, "arxivid", "arxiv"))
            val tags = col(r, "tags").split(';', '|').map { it.trim() }.filter { it.isNotEmpty() }
            val notes = col(r, "notes", "usernotes", "summary")

            var safeUrl: String? = null
            var rowErr: String? = null
            if (urlRaw.isNotEmpty()) {
                when (val ssrf = CuratedNetworkSafety.checkSsrfSafeHttpUrl(urlRaw)) {
                    is SsrfUrlCheckResult.Blocked -> rowErr = "Row ${i + 1}: ${ssrf.reason}"
                    is SsrfUrlCheckResult.Allowed -> safeUrl = ssrf.canonicalUrl
                }
            }
            if (rowErr == null && title.isEmpty() && safeUrl == null) {
                rowErr = "Row ${i + 1}: Missing both title and valid URL."
            }

            if (rowErr != null) {
                errors.add(rowErr)
                items.add(
                    StagedImportResource(
                        tempId = "csv_bad_$i",
                        include = false,
                        valid = false,
                        error = rowErr,
                        kind = kind,
                        title = title.ifEmpty { urlRaw.ifEmpty { "Row ${i + 1}" } },
                        author = author,
                        publisher = publisher,
                        publishedDate = publishedDate,
                        doi = doi,
                        isbn = isbn,
                        arxivId = arxivId,
                        tags = tags,
                        userNotes = notes,
                        provenance = provenance,
                        duplicateAction = DuplicateResolutionActions.SKIP_DUPLICATE
                    )
                )
            } else {
                items.add(
                    attachDuplicateStatus(
                        StagedImportResource(
                            tempId = CuratedResourceEngine.createStableResourceId("csv", "${i}_${safeUrl ?: title}"),
                            include = true,
                            valid = true,
                            kind = kind,
                            title = title.ifEmpty { safeUrl?.let(::fallbackTitleFromUrl).orEmpty() },
                            author = author,
                            publisher = publisher,
                            publishedDate = publishedDate,
                            sourceUrl = safeUrl,
                            canonicalUrl = safeUrl,
                            doi = doi,
                            isbn = isbn,
                            arxivId = arxivId,
                            tags = tags,
                            userNotes = notes,
                            provenance = provenance
                        ),
                        catalog
                    )
                )
            }
        }

        return ImportStagePreview(
            format = "csv",
            items = items,
            errors = errors,
            hasAnyValid = items.any { it.valid }
        )
    }

    fun stageBibtexImport(rawBib: String, state: AppState, provenance: String = "file_import"): ImportStagePreview {
        if (rawBib.length > MAX_TEXT_IMPORT_BYTES) {
            return ImportStagePreview(
                format = "bibtex",
                errors = listOf("BibTeX input exceeds the 2 MB import safety limit."),
                hasAnyValid = false
            )
        }
        val catalog = CuratedResourceEngine.projectExistingLibraryResources(state)
        val items = mutableListOf<StagedImportResource>()
        val errors = mutableListOf<String>()
        var idx = 0

        for (match in BIB_ENTRY_REGEX.findAll(rawBib)) {
            idx++
            val bibType = match.groupValues[1].lowercase(Locale.ROOT)
            val citeKey = match.groupValues[2].trim()
            val body = match.groupValues[3]

            fun readField(field: String): String? {
                val r = Regex("\\b$field\\s*=\\s*(?:\\{([\\s\\S]*?)\\}|\"([^\"]*)\")", RegexOption.IGNORE_CASE)
                val m = r.find(body) ?: return null
                val raw = m.groupValues[1].ifEmpty { m.groupValues[2] }
                return raw.replace(WHITESPACE_REGEX, " ").trim().takeIf { it.isNotEmpty() }
            }

            val title = readField("title")
            val urlRaw = readField("url")
            val doi = CuratedResourceEngine.normalizeDoi(readField("doi"))
            val isbn = CuratedResourceEngine.normalizeIsbn(readField("isbn"))
            val arxivId = CuratedResourceEngine.normalizeArxivId(readField("eprint") ?: urlRaw)

            var safeUrl: String? = null
            var err: String? = null
            if (!urlRaw.isNullOrBlank()) {
                when (val ssrf = CuratedNetworkSafety.checkSsrfSafeHttpUrl(urlRaw)) {
                    is SsrfUrlCheckResult.Blocked -> err = "@$bibType{$citeKey}: ${ssrf.reason}"
                    is SsrfUrlCheckResult.Allowed -> safeUrl = ssrf.canonicalUrl
                }
            }
            if (title.isNullOrBlank()) {
                err = "@$bibType{$citeKey}: Missing required BibTeX title."
            }

            if (err != null) {
                errors.add(err)
                items.add(
                    StagedImportResource(
                        tempId = "bib_bad_$idx",
                        include = false,
                        valid = false,
                        error = err,
                        kind = CuratedResourceKinds.ACADEMIC_PAPER,
                        title = citeKey,
                        author = readField("author"),
                        publisher = readField("publisher") ?: readField("journal"),
                        publishedDate = readField("year"),
                        doi = doi,
                        isbn = isbn,
                        arxivId = arxivId,
                        provenance = provenance,
                        duplicateAction = DuplicateResolutionActions.SKIP_DUPLICATE
                    )
                )
            } else {
                val kind = when (bibType) {
                    "book" -> CuratedResourceKinds.BOOK
                    "techreport" -> CuratedResourceKinds.REPORT
                    else -> CuratedResourceKinds.ACADEMIC_PAPER
                }
                items.add(
                    attachDuplicateStatus(
                        StagedImportResource(
                            tempId = CuratedResourceEngine.createStableResourceId("bib", "${citeKey}_$title"),
                            include = true,
                            valid = true,
                            kind = kind,
                            title = title.orEmpty(),
                            author = readField("author"),
                            publisher = readField("publisher") ?: readField("journal") ?: readField("booktitle"),
                            publishedDate = readField("year"),
                            description = readField("abstract"),
                            sourceUrl = safeUrl,
                            canonicalUrl = safeUrl,
                            doi = doi,
                            isbn = isbn,
                            arxivId = arxivId,
                            provenance = provenance,
                            localCitationRefId = citeKey
                        ),
                        catalog
                    )
                )
            }
        }

        if (idx == 0) {
            errors.add("No valid BibTeX entries (@article, @book, @misc, etc.) were detected.")
        }

        return ImportStagePreview(
            format = "bibtex",
            items = items,
            errors = errors,
            hasAnyValid = items.any { it.valid }
        )
    }

    fun stageJsonResearchPack(rawJson: String, state: AppState, provenance: String = "deep_research_pack"): ImportStagePreview {
        if (rawJson.length > MAX_TEXT_IMPORT_BYTES) {
            return ImportStagePreview(
                format = "json_pack",
                errors = listOf("JSON payload exceeds the 2 MB import safety limit."),
                hasAnyValid = false
            )
        }
        val parsed = runCatching { SanctuaryJson.parseToJsonElement(rawJson) }.getOrElse { err ->
            return ImportStagePreview(
                format = "json_pack",
                errors = listOf("Invalid JSON syntax: ${err.message ?: "parse error"}"),
                hasAnyValid = false
            )
        }

        val packObj: JsonObject? = when (parsed) {
            is JsonObject -> (parsed["pack"] as? JsonObject) ?: parsed
            else -> null
        }
        val rawList: List<JsonElement> = when (parsed) {
            is JsonArray -> parsed
            is JsonObject -> {
                val target = packObj ?: parsed
                val refs = target["references"] as? JsonArray
                val res = target["resources"] as? JsonArray
                (refs ?: res)?.toList() ?: emptyList()
            }
            else -> emptyList()
        }
        if (rawList.isEmpty()) {
            return ImportStagePreview(
                format = "json_pack",
                errors = listOf("JSON payload contained no references or resources array."),
                hasAnyValid = false
            )
        }

        val catalog = CuratedResourceEngine.projectExistingLibraryResources(state)
        val items = mutableListOf<StagedImportResource>()
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val refKeyToTempId = mutableMapOf<String, String>()

        fun JsonObject.str(key: String): String? =
            (this[key] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

        rawList.forEachIndexed { idx, el ->
            val obj = el as? JsonObject
            if (obj == null) {
                errors.add("Item ${idx + 1}: Not a JSON object.")
                return@forEachIndexed
            }
            val rawUrl = obj.str("url") ?: obj.str("sourceUrl")
            val rawTitle = obj.str("title").orEmpty()
            var safeUrl: String? = null
            var err: String? = null
            if (!rawUrl.isNullOrBlank()) {
                when (val ssrf = CuratedNetworkSafety.checkSsrfSafeHttpUrl(rawUrl)) {
                    is SsrfUrlCheckResult.Blocked -> err = "Reference ${idx + 1}: ${ssrf.reason}"
                    is SsrfUrlCheckResult.Allowed -> safeUrl = ssrf.canonicalUrl
                }
            }
            if (err == null && rawTitle.isEmpty() && safeUrl == null) {
                err = "Reference ${idx + 1}: Missing both title and valid URL."
            }

            val tempId = CuratedResourceEngine.createStableResourceId("jsonref", "${idx}_${safeUrl ?: rawTitle}")
            obj.str("id")?.let { refKeyToTempId[it] = tempId }

            if (err != null) {
                errors.add(err)
                items.add(
                    StagedImportResource(
                        tempId = tempId,
                        include = false,
                        valid = false,
                        error = err,
                        kind = CuratedResourceEngine.normalizeResourceKind(obj.str("kind") ?: obj.str("sourceType")),
                        title = rawTitle.ifEmpty { rawUrl ?: "Reference ${idx + 1}" },
                        provenance = provenance,
                        duplicateAction = DuplicateResolutionActions.SKIP_DUPLICATE
                    )
                )
            } else {
                val roleRaw = obj.str("role") ?: "secondary"
                val role = if (roleRaw in setOf("primary", "review", "opinion", "documentation", "data")) roleRaw else "secondary"
                val tags = (obj["tags"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { s -> s.isNotEmpty() } }
                    ?: emptyList()
                items.add(
                    attachDuplicateStatus(
                        StagedImportResource(
                            tempId = tempId,
                            include = true,
                            valid = true,
                            kind = CuratedResourceEngine.normalizeResourceKind(obj.str("kind") ?: obj.str("sourceType")),
                            title = rawTitle.ifEmpty { safeUrl?.let(::fallbackTitleFromUrl).orEmpty() },
                            author = obj.str("author"),
                            publisher = obj.str("publisher"),
                            publishedDate = obj.str("publishedDate"),
                            description = obj.str("description"),
                            sourceUrl = safeUrl,
                            canonicalUrl = safeUrl,
                            doi = CuratedResourceEngine.normalizeDoi(obj.str("doi")),
                            isbn = CuratedResourceEngine.normalizeIsbn(obj.str("isbn")),
                            arxivId = CuratedResourceEngine.normalizeArxivId(obj.str("arxivId")),
                            tags = tags,
                            userNotes = obj.str("userNotes") ?: obj.str("evidenceNotes") ?: "",
                            provenance = provenance,
                            localCitationRefId = obj.str("id") ?: "ref_${idx + 1}",
                            sourceRole = role
                        ),
                        catalog
                    )
                )
            }
        }

        var packDraft: StagedResearchPackDraft? = null
        if (packObj != null) {
            val packTitle = packObj.str("title")
            if (packTitle != null) {
                val claims = mutableListOf<ResearchClaim>()
                var hasUnresolved = false
                val claimsArr = packObj["claims"] as? JsonArray
                claimsArr?.forEachIndexed { idx, cEl ->
                    val co = cEl as? JsonObject ?: return@forEachIndexed
                    val stmt = co.str("statement") ?: return@forEachIndexed
                    val rawRefIds = (co["referenceIds"] as? JsonArray)
                        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                        ?: emptyList()
                    val resolvedRefIds = rawRefIds.mapNotNull { refKeyToTempId[it] }
                    val missing = rawRefIds.size > resolvedRefIds.size
                    if (missing) hasUnresolved = true
                    val evRaw = co.str("evidenceStrength") ?: "unknown"
                    val ev = if (evRaw in setOf("preliminary", "moderate", "strong", "conflicting")) evRaw else "unknown"
                    val stRaw = co.str("status") ?: "uncertain"
                    val status = when {
                        missing -> "uncertain"
                        stRaw in setOf("supported", "contradictory", "open_question") -> stRaw
                        else -> "uncertain"
                    }
                    val isGen = (co["isGenerated"] as? JsonPrimitive)?.booleanOrNull == true
                    claims.add(
                        ResearchClaim(
                            id = "claim_${idx + 1}",
                            statement = stmt,
                            referenceIds = resolvedRefIds,
                            evidenceStrength = ev,
                            confidenceNote = if (missing) {
                                "Unresolved source citation flagged for manual review."
                            } else {
                                co.str("confidenceNote")
                            },
                            status = status,
                            isGenerated = isGen
                        )
                    )
                }
                if (hasUnresolved) {
                    warnings.add("Some claim citations could not be matched to valid imported references and were flagged for review.")
                }
                val syn = packObj["synthesis"] as? JsonObject
                val openQ = (syn?.get("openQuestions") as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                    ?: emptyList()
                val packTags = (packObj["tags"] as? JsonArray)
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                    ?: emptyList()
                packDraft = StagedResearchPackDraft(
                    title = packTitle,
                    researchQuestion = packObj.str("researchQuestion") ?: packTitle,
                    scope = packObj.str("scope").orEmpty(),
                    intendedOutcome = packObj.str("intendedOutcome").orEmpty(),
                    date = packObj.str("date") ?: DateTimeUtils.todayStr(),
                    claims = claims,
                    sourceFacts = syn?.str("sourceFacts").orEmpty(),
                    interpretation = syn?.str("interpretation").orEmpty(),
                    openQuestions = openQ,
                    tags = packTags,
                    hasUnresolvedCitations = hasUnresolved
                )
            }
        }

        return ImportStagePreview(
            format = "json_pack",
            items = items,
            packDraft = packDraft,
            errors = errors,
            warnings = warnings,
            hasAnyValid = items.any { it.valid }
        )
    }

    fun stageMarkdownResearchPack(
        rawMarkdown: String,
        state: AppState,
        fallbackTitle: String = "Imported Research Pack",
        provenance: String = "deep_research_pack"
    ): ImportStagePreview {
        if (rawMarkdown.length > MAX_TEXT_IMPORT_BYTES) {
            return ImportStagePreview(
                format = "markdown_pack",
                errors = listOf("Markdown document exceeds the 2 MB safety limit."),
                hasAnyValid = false
            )
        }

        val catalog = CuratedResourceEngine.projectExistingLibraryResources(state)
        val lines = rawMarkdown.lines()
        var title = fallbackTitle
        var question = ""
        var scope = ""
        var outcome = ""
        val openQuestions = mutableListOf<String>()
        val rawClaims = mutableListOf<Pair<String, List<String>>>()
        val items = mutableListOf<StagedImportResource>()
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val citeKeyToTempId = mutableMapOf<String, String>()
        val urlToTempId = mutableMapOf<String, String>()
        val bodyFactsLines = mutableListOf<String>()

        fun registerSource(citeKey: String?, srcTitle: String, rawUrl: String, noteText: String, lineNo: Int) {
            when (val ssrf = CuratedNetworkSafety.checkSsrfSafeHttpUrl(rawUrl)) {
                is SsrfUrlCheckResult.Blocked -> {
                    errors.add("Line $lineNo: ${ssrf.reason}")
                    items.add(
                        StagedImportResource(
                            tempId = CuratedResourceEngine.createStableResourceId("md_bad", "${lineNo}_$rawUrl"),
                            include = false,
                            valid = false,
                            error = ssrf.reason,
                            title = srcTitle.ifEmpty { rawUrl },
                            rawInputUrl = rawUrl,
                            userNotes = noteText,
                            provenance = provenance,
                            duplicateAction = DuplicateResolutionActions.SKIP_DUPLICATE,
                            needsCitationReview = true
                        )
                    )
                }
                is SsrfUrlCheckResult.Allowed -> {
                    val safeUrl = ssrf.canonicalUrl
                    val existing = urlToTempId[safeUrl]
                    if (existing != null) {
                        if (citeKey != null) citeKeyToTempId[citeKey] = existing
                        return
                    }
                    val tempId = CuratedResourceEngine.createStableResourceId("mdsrc", "${items.size}_$safeUrl")
                    urlToTempId[safeUrl] = tempId
                    if (citeKey != null) citeKeyToTempId[citeKey] = tempId
                    items.add(
                        attachDuplicateStatus(
                            StagedImportResource(
                                tempId = tempId,
                                include = true,
                                valid = true,
                                kind = inferKindFromUrl(safeUrl),
                                title = srcTitle.trim().ifEmpty { fallbackTitleFromUrl(safeUrl) },
                                sourceUrl = safeUrl,
                                canonicalUrl = safeUrl,
                                rawInputUrl = rawUrl,
                                doi = CuratedResourceEngine.normalizeDoi(safeUrl),
                                arxivId = CuratedResourceEngine.normalizeArxivId(safeUrl),
                                userNotes = noteText,
                                provenance = provenance,
                                localCitationRefId = citeKey
                            ),
                            catalog
                        )
                    )
                }
            }
        }

        var inSection = "none"
        lines.forEachIndexed { idx, rawLine ->
            val lineNo = idx + 1
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            if (trimmed.startsWith("# ")) {
                inSection = "none"
                if (title == fallbackTitle) title = trimmed.drop(2).trim().ifEmpty { fallbackTitle }
                return@forEachIndexed
            }
            if (MD_QUESTION_HEADER.containsMatchIn(trimmed)) {
                inSection = "question"
                return@forEachIndexed
            }
            if (MD_SOURCES_HEADER.containsMatchIn(trimmed)) {
                inSection = "sources"
                return@forEachIndexed
            }
            if (MD_CLAIMS_HEADER.containsMatchIn(trimmed)) {
                inSection = "claims"
                return@forEachIndexed
            }
            if (MD_QUESTIONS_HEADER.containsMatchIn(trimmed)) {
                inSection = "questions"
                return@forEachIndexed
            }
            if (trimmed.startsWith("##")) {
                inSection = "none"
            }
            if (trimmed.startsWith("Question:", ignoreCase = true)) {
                question = trimmed.substringAfter(":").trim()
                return@forEachIndexed
            }
            if (trimmed.startsWith("Research Question:", ignoreCase = true)) {
                question = trimmed.substringAfter(":").trim()
                return@forEachIndexed
            }
            if (trimmed.startsWith("Scope:", ignoreCase = true)) {
                scope = trimmed.substringAfter(":").trim()
                return@forEachIndexed
            }
            if (trimmed.startsWith("Outcome:", ignoreCase = true) ||
                trimmed.startsWith("Intended Outcome:", ignoreCase = true)
            ) {
                outcome = trimmed.substringAfter(":").trim()
                return@forEachIndexed
            }

            if (inSection == "question" && question.isEmpty() && !trimmed.startsWith("#")) {
                question = trimmed.trimStart('-', '*', ' ').trim()
                bodyFactsLines.add(trimmed)
                return@forEachIndexed
            }

            val refDef = MD_REF_DEF_REGEX.matchEntire(trimmed)
            if (refDef != null) {
                registerSource(
                    citeKey = refDef.groupValues[1],
                    srcTitle = refDef.groupValues[3],
                    rawUrl = refDef.groupValues[2],
                    noteText = "",
                    lineNo = lineNo
                )
                return@forEachIndexed
            }

            val numSrc = MD_NUMBERED_SRC_REGEX.matchEntire(trimmed)
            if (numSrc != null) {
                val ck = numSrc.groupValues[2].ifEmpty { numSrc.groupValues[1] }.ifEmpty { null }
                registerSource(ck, numSrc.groupValues[3], numSrc.groupValues[4], numSrc.groupValues[5], lineNo)
                if (inSection == "claims") {
                    val mappedId = ck ?: urlToTempId[CuratedResourceEngine.normalizeCanonicalUrl(numSrc.groupValues[4]) ?: ""]
                    rawClaims.add(trimmed to listOfNotNull(mappedId))
                }
                return@forEachIndexed
            }

            val bareSrc = MD_BARE_SRC_REGEX.matchEntire(trimmed)
            if (bareSrc != null && (inSection == "sources" || !trimmed.contains("[["))) {
                registerSource(
                    citeKey = bareSrc.groupValues[1].ifEmpty { null },
                    srcTitle = bareSrc.groupValues[2],
                    rawUrl = bareSrc.groupValues[3],
                    noteText = "",
                    lineNo = lineNo
                )
                return@forEachIndexed
            }

            val inlineIds = mutableListOf<String>()
            for (m in MD_INLINE_LINK_REGEX.findAll(trimmed)) {
                registerSource(null, m.groupValues[1], m.groupValues[2], "", lineNo)
                val canon = CuratedResourceEngine.normalizeCanonicalUrl(m.groupValues[2])
                if (canon != null) urlToTempId[canon]?.let(inlineIds::add)
            }

            if (inSection == "questions" && (trimmed.startsWith("-") || trimmed.startsWith("*"))) {
                openQuestions.add(trimmed.trimStart('-', '*', ' '))
                return@forEachIndexed
            }

            if (inSection == "claims" || MD_CITE_KEY_REGEX.containsMatchIn(trimmed)) {
                val keys = inlineIds.toMutableList()
                for (cm in MD_CITE_KEY_REGEX.findAll(trimmed)) {
                    keys.add(cm.groupValues[1])
                }
                val cleanStmt = trimmed.trimStart('-', '*', ' ')
                if (cleanStmt.isNotEmpty()) {
                    rawClaims.add(cleanStmt to keys)
                }
            }

            bodyFactsLines.add(trimmed)
        }

        var hasUnresolved = false
        val claims = rawClaims.mapIndexed { idx, (statement, citeKeys) ->
            val resolved = mutableListOf<String>()
            val unresolved = mutableListOf<String>()
            for (key in citeKeys) {
                val mapped = citeKeyToTempId[key] ?: key.takeIf { id -> items.any { it.tempId == id } }
                if (mapped != null) {
                    if (mapped !in resolved) resolved.add(mapped)
                } else {
                    unresolved.add(key)
                }
            }
            if (unresolved.isNotEmpty() || resolved.isEmpty()) hasUnresolved = true
            ResearchClaim(
                id = "md_claim_${idx + 1}",
                statement = statement,
                referenceIds = resolved,
                evidenceStrength = if (resolved.isNotEmpty() && unresolved.isEmpty()) "preliminary" else "unknown",
                confidenceNote = when {
                    unresolved.isNotEmpty() ->
                        "Citation key(s) [${unresolved.joinToString(", ")}] could not be resolved automatically; flagged for review."
                    resolved.isEmpty() ->
                        "No citation link mapped automatically; verify supporting source."
                    else -> null
                },
                status = if (unresolved.isNotEmpty() || resolved.isEmpty()) "uncertain" else "supported",
                isGenerated = false
            )
        }

        if (hasUnresolved) {
            warnings.add("One or more claim citations could not be resolved reliably and were flagged for manual review.")
        }

        return ImportStagePreview(
            format = "markdown_pack",
            items = items,
            packDraft = StagedResearchPackDraft(
                title = title,
                researchQuestion = question.ifEmpty { title },
                scope = scope,
                intendedOutcome = outcome,
                date = DateTimeUtils.todayStr(),
                claims = claims,
                sourceFacts = bodyFactsLines.joinToString("\n").take(12_000),
                openQuestions = openQuestions,
                tags = listOf("imported-research"),
                hasUnresolvedCitations = hasUnresolved
            ),
            errors = errors,
            warnings = warnings,
            hasAnyValid = items.any { it.valid } || claims.isNotEmpty()
        )
    }

    fun stagePdfFileImport(
        bytes: ByteArray,
        fileName: String,
        state: AppState,
        provenance: String = "file_import"
    ): ImportStagePreview {
        val inspected = CuratedPdfInspector.inspectPdfBytes(bytes, fileName)
        val catalog = CuratedResourceEngine.projectExistingLibraryResources(state)
        val baseTitle = fileName.replace(Regex("\\.pdf$", RegexOption.IGNORE_CASE), "")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifEmpty { "PDF Document" }

        if (!inspected.ok) {
            return ImportStagePreview(
                format = "file_pdf",
                errors = listOf(inspected.extractionNote),
                hasAnyValid = false,
                items = listOf(
                    StagedImportResource(
                        tempId = CuratedResourceEngine.createStableResourceId("pdf_bad", fileName),
                        include = false,
                        valid = false,
                        error = inspected.extractionNote,
                        kind = CuratedResourceKinds.PDF,
                        title = baseTitle,
                        author = inspected.author,
                        publishedDate = inspected.publishedDate,
                        description = inspected.subject,
                        tags = listOf("pdf"),
                        provenance = provenance,
                        attachmentRef = inspected.fileName,
                        extractionStatus = inspected.extractionStatus,
                        extractionNote = inspected.extractionNote,
                        duplicateAction = DuplicateResolutionActions.SKIP_DUPLICATE
                    )
                )
            )
        }

        val item = attachDuplicateStatus(
            StagedImportResource(
                tempId = CuratedResourceEngine.createStableResourceId("pdf", "${inspected.fileName}_${inspected.byteLength}"),
                include = true,
                valid = true,
                kind = CuratedResourceKinds.PDF,
                title = inspected.title ?: baseTitle,
                author = inspected.author,
                publishedDate = inspected.publishedDate,
                description = inspected.subject,
                tags = listOf("pdf"),
                userNotes = inspected.extractedText.take(8_000),
                provenance = provenance,
                attachmentRef = inspected.fileName,
                extractionStatus = inspected.extractionStatus,
                extractionNote = inspected.extractionNote
            ),
            catalog
        )
        val warnings = if (inspected.extractionStatus == PdfExtractionStatuses.FULL_TEXT) emptyList() else listOf(inspected.extractionNote)
        return ImportStagePreview(
            format = "file_pdf",
            items = listOf(item),
            warnings = warnings,
            hasAnyValid = true
        )
    }

    fun stageTextFileImport(
        rawText: String,
        fileName: String,
        state: AppState,
        provenance: String = "file_import"
    ): ImportStagePreview {
        if (rawText.length > MAX_TEXT_IMPORT_BYTES) {
            return ImportStagePreview(
                format = "file_text",
                errors = listOf("File \"$fileName\" exceeds the 2 MB text import safety cap."),
                hasAnyValid = false
            )
        }
        val lower = fileName.lowercase(Locale.ROOT)
        if (lower.endsWith(".json")) return stageJsonResearchPack(rawText, state, provenance)
        if (lower.endsWith(".csv")) return stageCsvImport(rawText, state, provenance)
        if (lower.endsWith(".bib")) return stageBibtexImport(rawText, state, provenance)
        if (lower.endsWith(".md") || lower.endsWith(".markdown")) {
            val mdTitle = fileName.replace(Regex("\\.(md|markdown)$", RegexOption.IGNORE_CASE), "")
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .ifEmpty { "Markdown Research" }
            val mdPreview = stageMarkdownResearchPack(rawText, state, mdTitle, provenance)
            if (mdPreview.hasAnyValid) return mdPreview
        }

        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return ImportStagePreview(
                format = "file_text",
                errors = listOf("File \"$fileName\" is empty."),
                hasAnyValid = false
            )
        }

        val catalog = CuratedResourceEngine.projectExistingLibraryResources(state)
        val title = fileName.replace(Regex("\\.(txt|md|markdown)$", RegexOption.IGNORE_CASE), "")
            .replace('_', ' ')
            .replace('-', ' ')
            .trim()
            .ifEmpty { "Text Note" }
        val item = attachDuplicateStatus(
            StagedImportResource(
                tempId = CuratedResourceEngine.createStableResourceId("txt", "${fileName}_${trimmed.take(48)}"),
                include = true,
                valid = true,
                kind = CuratedResourceKinds.RESEARCH_NOTE,
                title = title,
                description = "Imported local file ($fileName)",
                tags = listOf("file-import"),
                userNotes = trimmed.take(12_000),
                provenance = provenance,
                attachmentRef = fileName,
                extractionStatus = "text_file",
                extractionNote = "Imported local text from $fileName (${trimmed.length} chars)."
            ),
            catalog
        )
        return ImportStagePreview(
            format = "file_text",
            items = listOf(item),
            hasAnyValid = true
        )
    }

    fun commitStagedImport(
        currentLibrary: CuratedLibraryState?,
        preview: ImportStagePreview,
        options: CommitImportOptions = CommitImportOptions(),
        fullState: AppState? = null
    ): CommitImportResult {
        val nowMs = options.nowMs
        val base = CuratedResourceEngine.sanitizeCuratedLibraryState(currentLibrary)
        val nextResources = base.resources.toMutableList()
        val nextPacks = base.researchPacks.toMutableList()

        var addedCount = 0
        var mergedCount = 0
        var skippedCount = 0
        var failedCount = preview.errors.size
        val tempIdToFinalResourceId = mutableMapOf<String, String>()
        val refRefs = mutableListOf<ResearchPackReference>()

        for (staged in preview.items) {
            if (!staged.valid) {
                failedCount++
                continue
            }
            if (!staged.include) {
                skippedCount++
                continue
            }
            val match = staged.duplicateMatch
            if (match != null && staged.duplicateAction == DuplicateResolutionActions.SKIP_DUPLICATE) {
                tempIdToFinalResourceId[staged.tempId] = match.existingId
                skippedCount++
            } else if (match != null && staged.duplicateAction == DuplicateResolutionActions.MERGE_INTO_EXISTING) {
                val existingIdx = nextResources.indexOfFirst { it.id == match.existingId }
                if (existingIdx >= 0) {
                    val prev = nextResources[existingIdx]
                    val mergedNotes = listOf(prev.userNotes.trim(), staged.userNotes.trim())
                        .filter { it.isNotEmpty() }
                        .joinToString("\n\n---\n\n")
                    nextResources[existingIdx] = prev.copy(
                        author = prev.author ?: staged.author,
                        publisher = prev.publisher ?: staged.publisher,
                        publishedDate = prev.publishedDate ?: staged.publishedDate,
                        description = prev.description ?: staged.description,
                        canonicalUrl = prev.canonicalUrl ?: staged.canonicalUrl,
                        sourceUrl = prev.sourceUrl ?: staged.sourceUrl,
                        identifiers = prev.identifiers.copy(
                            doi = prev.identifiers.doi ?: staged.doi,
                            isbn = prev.identifiers.isbn ?: staged.isbn,
                            arxivId = prev.identifiers.arxivId ?: staged.arxivId
                        ),
                        tags = (prev.tags + staged.tags).distinct(),
                        userNotes = mergedNotes,
                        updatedAtMs = nowMs
                    )
                    tempIdToFinalResourceId[staged.tempId] = prev.id
                    mergedCount++
                } else {
                    tempIdToFinalResourceId[staged.tempId] = match.existingId
                    skippedCount++
                }
            } else {
                val seedVal = staged.canonicalUrl ?: "${staged.title}_${staged.doi ?: staged.isbn ?: nowMs}"
                val newId = CuratedResourceEngine.createStableResourceId("res", seedVal)
                val uniqueId = if (nextResources.any { it.id == newId }) "${newId}_${addedCount + 1}" else newId
                val extra = buildMap<String, String> {
                    staged.attachmentRef?.let { put("attachmentRef", it) }
                    staged.extractionStatus?.let { put("extractionStatus", it) }
                    staged.extractionNote?.let { put("extractionNote", it) }
                }
                val newRecord = CuratedResourceRecord(
                    id = uniqueId,
                    kind = CuratedResourceEngine.normalizeResourceKind(staged.kind),
                    title = staged.title.trim(),
                    description = staged.description,
                    canonicalUrl = staged.canonicalUrl,
                    sourceUrl = staged.sourceUrl,
                    author = staged.author,
                    publisher = staged.publisher,
                    publishedDate = staged.publishedDate,
                    identifiers = ResourceIdentifiers(doi = staged.doi, isbn = staged.isbn, arxivId = staged.arxivId),
                    tags = staged.tags,
                    userNotes = staged.userNotes,
                    status = "queued",
                    inStudyQueue = true,
                    provenance = staged.provenance,
                    verificationStatus = if (staged.extractionStatus == "url_metadata") "metadata_fetched" else "unverified",
                    extraMetadata = extra,
                    createdAtMs = nowMs,
                    updatedAtMs = nowMs
                )
                val classifiedRecord = CuratedResourceClassifier.applyAutoClassificationOnImport(
                    record = newRecord,
                    state = fullState,
                    corrections = base.classificationCorrections,
                    nowMs = nowMs
                )
                nextResources.add(classifiedRecord)
                tempIdToFinalResourceId[staged.tempId] = uniqueId
                addedCount++
            }

            val mappedResId = tempIdToFinalResourceId[staged.tempId]
            if (mappedResId != null) {
                refRefs.add(
                    ResearchPackReference(
                        id = staged.tempId,
                        resourceId = mappedResId,
                        role = staged.sourceRole,
                        sourceType = staged.kind,
                        author = staged.author,
                        publisher = staged.publisher,
                        publishedDate = staged.publishedDate,
                        url = staged.canonicalUrl ?: staged.sourceUrl,
                        identifier = staged.doi ?: staged.isbn ?: staged.arxivId,
                        evidenceNotes = staged.extractionNote.orEmpty(),
                        userAnnotation = staged.userNotes
                    )
                )
            }
        }

        var committedPackId: String? = null
        if (options.targetPackMode == TargetPackModes.NEW_PACK &&
            (refRefs.isNotEmpty() || (preview.packDraft?.claims?.isNotEmpty() == true))
        ) {
            val packTitle = options.newPackTitle?.trim()?.ifEmpty { null }
                ?: preview.packDraft?.title
                ?: "Research Pack"
            val packId = CuratedResourceEngine.createStableResourceId("pack", "${packTitle}_$nowMs")
            val refIdSet = refRefs.map { it.id }.toSet()
            val claims = (preview.packDraft?.claims ?: emptyList()).map { c ->
                c.copy(referenceIds = c.referenceIds.filter { it in refIdSet })
            }
            nextPacks.add(
                ResearchPack(
                    id = packId,
                    title = packTitle,
                    researchQuestion = options.newPackQuestion?.trim()?.ifEmpty { null }
                        ?: preview.packDraft?.researchQuestion
                        ?: packTitle,
                    scope = options.newPackScope?.trim().orEmpty().ifEmpty { preview.packDraft?.scope.orEmpty() },
                    intendedOutcome = options.newPackOutcome?.trim().orEmpty().ifEmpty { preview.packDraft?.intendedOutcome.orEmpty() },
                    date = preview.packDraft?.date?.ifEmpty { null } ?: DateTimeUtils.todayStr(),
                    references = refRefs,
                    claims = claims,
                    synthesis = ResearchSynthesis(
                        sourceFacts = preview.packDraft?.sourceFacts.orEmpty(),
                        interpretation = preview.packDraft?.interpretation.orEmpty(),
                        openQuestions = preview.packDraft?.openQuestions.orEmpty(),
                        citationIds = refRefs.map { it.id },
                        isGenerated = false
                    ),
                    tags = preview.packDraft?.tags.orEmpty(),
                    createdAtMs = nowMs,
                    updatedAtMs = nowMs
                )
            )
            committedPackId = packId
        } else if (options.targetPackMode == TargetPackModes.EXISTING_PACK && !options.existingPackId.isNullOrBlank()) {
            val idx = nextPacks.indexOfFirst { it.id == options.existingPackId }
            if (idx >= 0) {
                val prev = nextPacks[idx]
                val existingResIds = prev.references.map { it.resourceId }.toSet()
                val newRefs = refRefs.filter { it.resourceId !in existingResIds }
                val refIdSet = refRefs.map { it.id }.toSet()
                val extraClaims = (preview.packDraft?.claims ?: emptyList()).mapIndexed { cIdx, c ->
                    c.copy(
                        id = "${c.id}_${nowMs}_$cIdx",
                        referenceIds = c.referenceIds.filter { it in refIdSet }
                    )
                }
                nextPacks[idx] = prev.copy(
                    references = prev.references + newRefs,
                    claims = prev.claims + extraClaims,
                    updatedAtMs = nowMs
                )
                committedPackId = prev.id
            }
        }

        return CommitImportResult(
            nextLibrary = CuratedResourceEngine.sanitizeCuratedLibraryState(
                base.copy(resources = nextResources, researchPacks = nextPacks)
            ),
            addedCount = addedCount,
            mergedCount = mergedCount,
            skippedCount = skippedCount,
            failedCount = failedCount,
            committedPackId = committedPackId,
            errors = preview.errors
        )
    }

    private fun attachDuplicateStatus(
        draft: StagedImportResource,
        catalog: List<CuratedResourceRecord>
    ): StagedImportResource {
        if (!draft.valid) {
            return draft.copy(include = false, duplicateAction = DuplicateResolutionActions.SKIP_DUPLICATE)
        }
        val probe = CuratedResourceRecord(
            id = draft.tempId,
            title = draft.title,
            author = draft.author,
            canonicalUrl = draft.canonicalUrl,
            sourceUrl = draft.sourceUrl,
            identifiers = ResourceIdentifiers(doi = draft.doi, isbn = draft.isbn, arxivId = draft.arxivId)
        )
        val firstMatch = CuratedResourceEngine.findDuplicateCandidates(probe, catalog).firstOrNull()
        return draft.copy(
            duplicateMatch = firstMatch,
            duplicateAction = if (firstMatch != null) {
                DuplicateResolutionActions.SKIP_DUPLICATE
            } else {
                DuplicateResolutionActions.ADD_NEW
            }
        )
    }

    private fun inferKindFromUrl(url: String?): String {
        if (url.isNullOrBlank()) return CuratedResourceKinds.WEB_ARTICLE
        val lower = url.lowercase(Locale.ROOT)
        return when {
            lower.contains("arxiv.org/") || lower.contains("doi.org/") || lower.contains("pubmed.ncbi") ->
                CuratedResourceKinds.ACADEMIC_PAPER
            lower.endsWith(".pdf") -> CuratedResourceKinds.PDF
            lower.contains("youtube.com/") || lower.contains("youtu.be/") || lower.contains("vimeo.com/") ->
                CuratedResourceKinds.VIDEO
            lower.contains("docs.") || lower.contains("/docs/") || lower.contains("developer.") ->
                CuratedResourceKinds.OFFICIAL_DOCS
            lower.contains("github.com/") -> CuratedResourceKinds.TOOL
            else -> CuratedResourceKinds.WEB_ARTICLE
        }
    }

    private fun fallbackTitleFromUrl(url: String): String {
        return runCatching {
            val uri = URI(url)
            val seg = uri.rawPath.orEmpty().split('/').lastOrNull { it.isNotBlank() }
            if (!seg.isNullOrBlank()) {
                URLDecoder.decode(seg, StandardCharsets.UTF_8.name())
                    .replace('-', ' ')
                    .replace('_', ' ')
                    .replace(Regex("\\.\\w{2,5}$"), "")
                    .trim()
                    .ifEmpty { uri.host ?: url }
            } else {
                uri.host ?: url
            }
        }.getOrDefault(url)
    }

    private fun parseCsvRows(rawCsv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < rawCsv.length) {
            val ch = rawCsv[i]
            when {
                inQuotes -> {
                    if (ch == '"' && i + 1 < rawCsv.length && rawCsv[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else if (ch == '"') {
                        inQuotes = false
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    row.add(cell.toString().trim())
                    cell.setLength(0)
                }
                ch == '\n' || ch == '\r' -> {
                    if (ch == '\r' && i + 1 < rawCsv.length && rawCsv[i + 1] == '\n') i++
                    row.add(cell.toString().trim())
                    if (row.any { it.isNotEmpty() }) rows.add(row)
                    row = mutableListOf()
                    cell.setLength(0)
                }
                else -> cell.append(ch)
            }
            i++
        }
        row.add(cell.toString().trim())
        if (row.any { it.isNotEmpty() }) rows.add(row)
        return rows
    }
}
