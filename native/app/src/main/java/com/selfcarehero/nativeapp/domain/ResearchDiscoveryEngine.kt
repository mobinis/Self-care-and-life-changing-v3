package com.selfcarehero.nativeapp.domain

import java.util.Locale

enum class ResearchDiscoveryTab(val id: String, val label: String) {
    CONTINUE("continue", "Continue"),
    RECENT("recent", "Recent"),
    PACKS("packs", "Packs"),
    TOPICS("topics", "Topics"),
    SAVED_FOR_LATER("saved_for_later", "Saved"),
    REVIEW_QUEUE("review_queue", "Review")
}

data class ResearchDiscoveryFilters(
    val query: String = "",
    val kind: String? = null,
    val domainId: String? = null,
    val packId: String? = null,
    val status: String? = null,
    val sourceRole: String? = null,
    val onlyBrokenLinks: Boolean = false
) {
    fun activeCount(): Int {
        var count = 0
        if (!kind.isNullOrBlank()) count++
        if (!domainId.isNullOrBlank()) count++
        if (!packId.isNullOrBlank()) count++
        if (!status.isNullOrBlank()) count++
        if (!sourceRole.isNullOrBlank()) count++
        if (onlyBrokenLinks) count++
        return count
    }
}

data class ResourceIntegritySummary(
    val hasSourceText: Boolean,
    val hasUserNotes: Boolean,
    val hasGeneratedSummary: Boolean,
    val hasInferredSuggestion: Boolean,
    val isBrokenLink: Boolean,
    val missingMetadata: List<String>,
    val memberPackIds: List<String>,
    val publishedDate: String?,
    val accessedDate: String?
)

data class PackAuditSummary(
    val totalClaims: Int,
    val supportedCount: Int,
    val uncertainCount: Int,
    val contradictoryCount: Int,
    val unsupportedClaimsCount: Int,
    val openQuestionsCount: Int,
    val brokenSourceCount: Int,
    val missingMetadataRefCount: Int,
    val hasGeneratedSynthesis: Boolean,
    val sourceRoles: List<String>
)

data class TopicDomainGroup(
    val domainId: String,
    val label: String,
    val resourceIds: List<String>
)

data class ResourceMetadataPatch(
    val title: String? = null,
    val updateAuthor: Boolean = false,
    val author: String? = null,
    val updatePublisher: Boolean = false,
    val publisher: String? = null,
    val updatePublishedDate: Boolean = false,
    val publishedDate: String? = null,
    val updateDescription: Boolean = false,
    val description: String? = null,
    val kind: String? = null,
    val status: String? = null,
    val progressPercent: Int? = null,
    val inStudyQueue: Boolean? = null,
    val favorite: Boolean? = null,
    val userNotes: String? = null,
    val verificationStatus: String? = null
)

/**
 * Pure Kotlin Research Discovery, Integrity Audit & canonical linking engine (Prompt 9).
 * Mirrors src/engines/researchDiscoveryEngine.ts without duplicating any Library store.
 */
object ResearchDiscoveryEngine {

    private val VALID_STUDY_STATUSES = setOf("queued", "reading", "paused", "completed", "archived")
    private val VALID_CLAIM_STATUSES = setOf("supported", "uncertain", "contradictory", "open_question")
    private val VALID_VERIFICATION_STATUSES = setOf("unverified", "verified_by_user", "metadata_fetched", "broken_link")

    fun getDomainLabel(domainId: String?): String? {
        if (domainId.isNullOrBlank()) return null
        return WholeLifeDomainCatalog.DOMAINS.find { it.id == domainId }?.shortTitle
            ?: domainId.removePrefix("wl_").replace('_', ' ')
    }

    fun buildResourceIntegritySummary(
        record: CuratedResourceRecord,
        packs: List<ResearchPack>
    ): ResourceIntegritySummary {
        val missing = buildList {
            if (record.author.isNullOrBlank()) add("author")
            if (record.publisher.isNullOrBlank()) add("publisher")
            if (record.publishedDate.isNullOrBlank()) add("publication date")
            if (record.canonicalUrl.isNullOrBlank() &&
                record.sourceUrl.isNullOrBlank() &&
                record.extraMetadata["attachmentRef"].isNullOrBlank()
            ) {
                add("source URL/file")
            }
        }
        val memberPackIds = packs
            .filter { !it.archived && it.references.any { ref -> ref.resourceId == record.id } }
            .map { it.id }

        return ResourceIntegritySummary(
            hasSourceText = !record.description.isNullOrBlank() || !record.extraMetadata["extractedText"].isNullOrBlank(),
            hasUserNotes = record.userNotes.isNotBlank() || record.highlights.isNotEmpty(),
            hasGeneratedSummary = record.generatedSummary?.let { it.isGenerated && it.text.isNotBlank() } == true,
            hasInferredSuggestion = record.classification?.status in setOf("auto_applied", "needs_review"),
            isBrokenLink = record.verificationStatus == "broken_link",
            missingMetadata = missing,
            memberPackIds = memberPackIds,
            publishedDate = record.publishedDate?.trim()?.ifEmpty { null },
            accessedDate = record.accessedDate?.trim()?.ifEmpty { null }
        )
    }

    fun buildPackAuditSummary(
        pack: ResearchPack,
        resourcesById: Map<String, CuratedResourceRecord>
    ): PackAuditSummary {
        var supported = 0
        var uncertain = 0
        var contradictory = 0
        var unsupported = 0
        for (claim in pack.claims) {
            when (claim.status) {
                "supported" -> supported++
                "uncertain", "open_question" -> uncertain++
                "contradictory" -> contradictory++
            }
            if (claim.referenceIds.isEmpty()) unsupported++
        }
        var brokenSources = 0
        var missingMetaRefs = 0
        val roles = linkedSetOf<String>()
        for (ref in pack.references) {
            roles.add(ref.role)
            val res = resourcesById[ref.resourceId]
            if (res?.verificationStatus == "broken_link") brokenSources++
            val hasAuthor = !res?.author.isNullOrBlank() || !ref.author.isNullOrBlank()
            val hasDate = !res?.publishedDate.isNullOrBlank() || !ref.publishedDate.isNullOrBlank()
            if (!hasAuthor || !hasDate) missingMetaRefs++
        }
        return PackAuditSummary(
            totalClaims = pack.claims.size,
            supportedCount = supported,
            uncertainCount = uncertain,
            contradictoryCount = contradictory,
            unsupportedClaimsCount = unsupported,
            openQuestionsCount = pack.synthesis.openQuestions.size,
            brokenSourceCount = brokenSources,
            missingMetadataRefCount = missingMetaRefs,
            hasGeneratedSynthesis = pack.synthesis.isGenerated,
            sourceRoles = roles.toList()
        )
    }

    fun filterCuratedResources(
        resources: List<CuratedResourceRecord>,
        packs: List<ResearchPack>,
        filters: ResearchDiscoveryFilters,
        includeArchived: Boolean = false,
        includePrivateNotes: Boolean = false
    ): List<CuratedResourceRecord> {
        val q = filters.query.trim().lowercase(Locale.ROOT)
        val activePacksById = packs.filterNot { it.archived }.associateBy { it.id }

        return resources.filter { r ->
            if (!includeArchived && r.archived) return@filter false
            if (!filters.kind.isNullOrBlank() && r.kind != filters.kind) return@filter false
            if (!filters.domainId.isNullOrBlank()) {
                val hasEdge = r.linkedEntities.any { it.type == "domain" && it.id == filters.domainId }
                if (r.domainId != filters.domainId && !hasEdge) return@filter false
            }
            if (!filters.status.isNullOrBlank() && r.status != filters.status) return@filter false
            if (filters.onlyBrokenLinks && r.verificationStatus != "broken_link") return@filter false
            if (!filters.packId.isNullOrBlank()) {
                val pack = activePacksById[filters.packId] ?: return@filter false
                if (pack.references.none { it.resourceId == r.id }) return@filter false
            }
            if (!filters.sourceRole.isNullOrBlank()) {
                val matchesRole = packs.any { p ->
                    !p.archived && p.references.any { ref ->
                        ref.resourceId == r.id && ref.role == filters.sourceRole
                    }
                }
                if (!matchesRole) return@filter false
            }
            if (q.isEmpty()) return@filter true

            val packText = packs
                .filter { p -> !p.archived && p.references.any { it.resourceId == r.id } }
                .joinToString(" ") { p -> "${p.title} ${p.claims.joinToString(" ") { it.statement }}" }
            val parts = buildList {
                add(r.title)
                add(r.subtitle.orEmpty())
                add(r.author.orEmpty())
                add(r.publisher.orEmpty())
                add(r.canonicalUrl.orEmpty())
                add(r.sourceUrl.orEmpty())
                add(r.description.orEmpty())
                add(r.kind.replace('_', ' '))
                add(getDomainLabel(r.domainId).orEmpty())
                add(r.domainId.orEmpty())
                add(r.tags.joinToString(" "))
                add(r.linkedEntities.joinToString(" ") { "${it.type} ${it.label.orEmpty()}" })
                add(packText)
                // Strict privacy boundary: private notes/highlights excluded unless caller opts in (Vault only).
                if (includePrivateNotes) {
                    add(r.userNotes)
                    add(r.highlights.joinToString(" ") { it.text })
                }
            }
            parts.joinToString(" ").lowercase(Locale.ROOT).contains(q)
        }
    }

    fun filterResearchPacks(
        packs: List<ResearchPack>,
        filters: ResearchDiscoveryFilters,
        resourcesById: Map<String, CuratedResourceRecord>
    ): List<ResearchPack> {
        val q = filters.query.trim().lowercase(Locale.ROOT)
        return packs.filter { pack ->
            if (pack.archived) return@filter false
            if (!filters.packId.isNullOrBlank() && pack.id != filters.packId) return@filter false
            if (!filters.sourceRole.isNullOrBlank() && pack.references.none { it.role == filters.sourceRole }) {
                return@filter false
            }
            if (!filters.domainId.isNullOrBlank()) {
                val hasDomain = pack.references.any { ref ->
                    val res = resourcesById[ref.resourceId] ?: return@any false
                    res.domainId == filters.domainId ||
                        res.linkedEntities.any { it.type == "domain" && it.id == filters.domainId }
                }
                if (!hasDomain) return@filter false
            }
            if (filters.onlyBrokenLinks) {
                if (pack.references.none { resourcesById[it.resourceId]?.verificationStatus == "broken_link" }) {
                    return@filter false
                }
            }
            if (q.isEmpty()) return@filter true
            val refText = pack.references.joinToString(" ") { ref ->
                val res = resourcesById[ref.resourceId]
                "${res?.title.orEmpty()} ${ref.citationText.orEmpty()} ${ref.author.orEmpty()}"
            }
            listOf(
                pack.title,
                pack.researchQuestion,
                pack.scope,
                pack.intendedOutcome,
                pack.tags.joinToString(" "),
                pack.claims.joinToString(" ") { it.statement },
                pack.synthesis.openQuestions.joinToString(" "),
                refText
            ).joinToString(" ").lowercase(Locale.ROOT).contains(q)
        }
    }

    fun getResourcesForTab(
        resources: List<CuratedResourceRecord>,
        tab: ResearchDiscoveryTab
    ): List<CuratedResourceRecord> {
        val active = resources.filterNot { it.archived }
        return when (tab) {
            ResearchDiscoveryTab.CONTINUE -> active
                .filter { it.status == "reading" || ((it.progressPercent ?: 0) in 1..99) }
                .sortedByDescending { it.updatedAtMs }
            ResearchDiscoveryTab.RECENT -> active
                .sortedWith(compareByDescending<CuratedResourceRecord> { it.createdAtMs }.thenByDescending { it.updatedAtMs })
            ResearchDiscoveryTab.SAVED_FOR_LATER -> active
                .filter { it.inStudyQueue || it.favorite || it.status == "queued" }
                .sortedWith(compareByDescending<CuratedResourceRecord> { it.favorite }.thenByDescending { it.updatedAtMs })
            ResearchDiscoveryTab.REVIEW_QUEUE -> active
                .filter { it.classification?.status == "needs_review" }
                .sortedByDescending { it.classification?.confidence ?: 0.0 }
            ResearchDiscoveryTab.TOPICS, ResearchDiscoveryTab.PACKS -> active
                .sortedByDescending { it.updatedAtMs }
        }
    }

    fun computeTopicGroups(resources: List<CuratedResourceRecord>): List<TopicDomainGroup> {
        val buckets = linkedMapOf<String, MutableList<String>>()
        for (r in resources) {
            if (r.archived) continue
            val ids = linkedSetOf<String>()
            r.domainId?.takeIf { it.isNotBlank() }?.let(ids::add)
            r.linkedEntities.filter { it.type == "domain" && it.id.isNotBlank() }.forEach { ids.add(it.id) }
            if (ids.isEmpty()) ids.add("unassigned")
            ids.forEach { id -> buckets.getOrPut(id) { mutableListOf() }.add(r.id) }
        }
        return buckets.entries.map { (id, resIds) ->
            TopicDomainGroup(
                domainId = id,
                label = if (id == "unassigned") "Unassigned / General" else (getDomainLabel(id) ?: id),
                resourceIds = resIds
            )
        }.sortedWith(
            compareBy<TopicDomainGroup> { it.domainId == "unassigned" }
                .thenByDescending { it.resourceIds.size }
                .thenBy { it.label }
        )
    }

    fun updateResourceMetadata(
        library: CuratedLibraryState?,
        resourceId: String,
        patch: ResourceMetadataPatch,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        return base.copy(
            resources = base.resources.map { r ->
                if (r.id != resourceId) r else {
                    val nextTitle = patch.title?.trim()?.ifEmpty { null }?.take(400) ?: r.title
                    val nextStatus = patch.status?.takeIf { VALID_STUDY_STATUSES.contains(it) } ?: r.status
                    val nextVerif = patch.verificationStatus?.takeIf { VALID_VERIFICATION_STATUSES.contains(it) }
                        ?: r.verificationStatus
                    r.copy(
                        title = nextTitle,
                        author = if (patch.updateAuthor) patch.author?.trim()?.ifEmpty { null }?.take(300) else r.author,
                        publisher = if (patch.updatePublisher) patch.publisher?.trim()?.ifEmpty { null }?.take(300) else r.publisher,
                        publishedDate = if (patch.updatePublishedDate) patch.publishedDate?.trim()?.ifEmpty { null }?.take(64) else r.publishedDate,
                        description = if (patch.updateDescription) patch.description?.trim()?.ifEmpty { null }?.take(4000) else r.description,
                        kind = patch.kind?.let(CuratedResourceEngine::normalizeResourceKind) ?: r.kind,
                        status = nextStatus,
                        progressPercent = patch.progressPercent?.coerceIn(0, 100) ?: r.progressPercent,
                        inStudyQueue = patch.inStudyQueue ?: r.inStudyQueue,
                        favorite = patch.favorite ?: r.favorite,
                        userNotes = patch.userNotes?.take(20000) ?: r.userNotes,
                        verificationStatus = nextVerif,
                        updatedAtMs = nowMs
                    )
                }
            }
        )
    }

    fun addResourceToPack(
        library: CuratedLibraryState?,
        packId: String,
        resourceId: String,
        role: String = "secondary",
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        val res = base.resources.find { it.id == resourceId } ?: return base
        return base.copy(
            researchPacks = base.researchPacks.map { pack ->
                if (pack.id != packId) pack
                else if (pack.references.any { it.resourceId == resourceId }) pack
                else {
                    val newRef = ResearchPackReference(
                        id = "ref_${packId}_$resourceId".take(128),
                        resourceId = res.id,
                        role = role,
                        citationText = res.title,
                        sourceType = res.kind,
                        author = res.author,
                        publisher = res.publisher,
                        publishedDate = res.publishedDate,
                        url = res.canonicalUrl ?: res.sourceUrl,
                        identifier = res.identifiers.doi ?: res.identifiers.isbn ?: res.identifiers.arxivId
                    )
                    pack.copy(references = pack.references + newRef, updatedAtMs = nowMs)
                }
            }
        )
    }

    fun removeResourceFromPack(
        library: CuratedLibraryState?,
        packId: String,
        resourceId: String,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        return base.copy(
            researchPacks = base.researchPacks.map { pack ->
                if (pack.id != packId) pack else {
                    val removedRefIds = pack.references
                        .filter { it.resourceId == resourceId }
                        .map { it.id }
                        .toSet()
                    if (removedRefIds.isEmpty()) pack else {
                        pack.copy(
                            references = pack.references.filterNot { it.resourceId == resourceId },
                            claims = pack.claims.map { c ->
                                c.copy(referenceIds = c.referenceIds.filterNot { removedRefIds.contains(it) })
                            },
                            updatedAtMs = nowMs
                        )
                    }
                }
            }
        )
    }

    fun linkEntityToResource(
        library: CuratedLibraryState?,
        resourceId: String,
        link: ResourceEntityLink,
        nowMs: Long
    ): CuratedLibraryState {
        val base = library ?: CuratedLibraryState()
        if (link.type.isBlank() || link.id.isBlank()) return base
        return base.copy(
            resources = base.resources.map { r ->
                if (r.id != resourceId) r else {
                    val exists = r.linkedEntities.any { it.type == link.type && it.id == link.id }
                    val nextLinks = if (exists) r.linkedEntities else r.linkedEntities + link
                    val nextDomain = if (link.type == "domain" && r.domainId.isNullOrBlank()) link.id else r.domainId
                    r.copy(domainId = nextDomain, linkedEntities = nextLinks, updatedAtMs = nowMs)
                }
            }
        )
    }

    fun addOpenQuestionToPack(
        library: CuratedLibraryState?,
        packId: String,
        question: String,
        nowMs: Long
    ): CuratedLibraryState {
        val trimmed = question.trim().take(500)
        if (trimmed.isEmpty()) return library ?: CuratedLibraryState()
        val base = library ?: CuratedLibraryState()
        return base.copy(
            researchPacks = base.researchPacks.map { pack ->
                if (pack.id != packId || pack.synthesis.openQuestions.contains(trimmed)) pack else {
                    pack.copy(
                        synthesis = pack.synthesis.copy(
                            openQuestions = pack.synthesis.openQuestions + trimmed
                        ),
                        updatedAtMs = nowMs
                    )
                }
            }
        )
    }

    fun updatePackClaimStatus(
        library: CuratedLibraryState?,
        packId: String,
        claimId: String,
        status: String,
        confidenceNote: String? = null,
        nowMs: Long
    ): CuratedLibraryState {
        if (!VALID_CLAIM_STATUSES.contains(status)) return library ?: CuratedLibraryState()
        val base = library ?: CuratedLibraryState()
        return base.copy(
            researchPacks = base.researchPacks.map { pack ->
                if (pack.id != packId) pack else {
                    pack.copy(
                        claims = pack.claims.map { c ->
                            if (c.id != claimId) c else {
                                c.copy(
                                    status = status,
                                    confidenceNote = confidenceNote?.trim()?.ifEmpty { null } ?: c.confidenceNote
                                )
                            }
                        },
                        updatedAtMs = nowMs
                    )
                }
            }
        )
    }
}
