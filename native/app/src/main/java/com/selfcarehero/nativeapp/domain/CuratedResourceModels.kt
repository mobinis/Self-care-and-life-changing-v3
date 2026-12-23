package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable

/**
 * Canonical curated resource & research-pack model (Prompt 6).
 *
 * Design invariants:
 * - Unknown custom resource kinds are preserved verbatim as strings (never coerced to web_article).
 * - Absent external metadata remains null rather than fabricated placeholder text.
 * - Generated summaries/claims are strictly separated and tagged with isGenerated + origin/sourceReferenceIds.
 * - Additive & optional on AppState (curatedLibrary: CuratedLibraryState? = null); Room schema stays v5.
 */
object CuratedResourceKinds {
    const val WEB_ARTICLE = "web_article"
    const val OFFICIAL_DOCS = "official_docs"
    const val ACADEMIC_PAPER = "academic_paper"
    const val BOOK = "book"
    const val BOOK_CHAPTER = "book_chapter"
    const val COURSE = "course"
    const val TUTORIAL = "tutorial"
    const val VIDEO = "video"
    const val PODCAST = "podcast"
    const val DATASET = "dataset"
    const val TOOL = "tool"
    const val REPORT = "report"
    const val PDF = "pdf"
    const val EBOOK = "ebook"
    const val RESEARCH_NOTE = "research_note"
    const val CURATED_COLLECTION = "curated_collection"

    val ALL_KNOWN: Set<String> = setOf(
        WEB_ARTICLE,
        OFFICIAL_DOCS,
        ACADEMIC_PAPER,
        BOOK,
        BOOK_CHAPTER,
        COURSE,
        TUTORIAL,
        VIDEO,
        PODCAST,
        DATASET,
        TOOL,
        REPORT,
        PDF,
        EBOOK,
        RESEARCH_NOTE,
        CURATED_COLLECTION
    )
}

@Serializable
data class ResourceIdentifiers(
    val doi: String? = null,
    val isbn: String? = null,
    val arxivId: String? = null,
    val pmid: String? = null,
    val other: Map<String, String> = emptyMap()
)

@Serializable
data class ResourceEntityLink(
    val type: String = "",
    val id: String = "",
    val label: String? = null
)

@Serializable
data class ResourceHighlight(
    val id: String = "",
    val text: String = "",
    val locator: String? = null,
    val createdAtMs: Long = 0L
)

@Serializable
data class ResourceGeneratedSummary(
    val text: String = "",
    val isGenerated: Boolean = true,
    val modelOrOrigin: String = "unknown",
    val sourceReferenceIds: List<String> = emptyList(),
    val createdAtMs: Long = 0L
)

@Serializable
data class ResourceCitationMetadata(
    val formatted: String? = null,
    val bibtexKey: String? = null,
    val attributionNote: String? = null
)

@Serializable
data class LegacyResourceRef(
    val store: String = "", // 'book' | 'video' | 'course' | 'clx' | 'exploration' | 'saved_link'
    val sourceId: String = ""
)

@Serializable
data class ClassificationEvidence(
    val field: String = "",
    val signal: String = "",
    val target: String = "",
    val weight: Double = 0.0,
    val reason: String = ""
)

@Serializable
data class ResourceClassificationState(
    val status: String = "unclassified", // 'unclassified' | 'auto_applied' | 'needs_review' | 'confirmed' | 'rejected'
    val classifierVersion: String = "det_v1",
    val origin: String = "deterministic", // 'deterministic' | 'ai:<provider>' | 'user'
    val suggestedKind: String? = null,
    val suggestedDomainIds: List<String> = emptyList(),
    val suggestedPdDomainIds: List<String> = emptyList(),
    val suggestedMoneyTrackIds: List<String> = emptyList(),
    val suggestedDifficulty: String? = null,
    val suggestedAudience: String? = null,
    val suggestedTags: List<String> = emptyList(),
    val suggestedEntityLinks: List<ResourceEntityLink> = emptyList(),
    val confidence: Double = 0.0,
    val confidenceTier: String = "low", // 'high' | 'medium' | 'low'
    val evidence: List<ClassificationEvidence> = emptyList(),
    val rationale: String = "",
    val evaluatedAtMs: Long = 0L
)

@Serializable
data class ClassificationCorrectionRecord(
    val resourceId: String = "",
    val canonicalKey: String = "",
    val hostKey: String? = null,
    val acceptedDomainIds: List<String> = emptyList(),
    val rejectedDomainIds: List<String> = emptyList(),
    val confirmedKind: String? = null,
    val userTags: List<String> = emptyList(),
    val correctedAtMs: Long = 0L
)

@Serializable
data class CuratedResourceRecord(
    val id: String = "",
    val kind: String = CuratedResourceKinds.WEB_ARTICLE,
    val title: String = "",
    val subtitle: String? = null,
    val description: String? = null,
    val canonicalUrl: String? = null,
    val sourceUrl: String? = null,
    val author: String? = null,
    val publisher: String? = null,
    val publishedDate: String? = null,
    val accessedDate: String? = null,
    val language: String? = null,
    val durationSeconds: Int? = null,
    val pageCount: Int? = null,
    val format: String? = null,
    val sourceIdentity: String? = null,
    val thumbnailUrl: String? = null,
    val identifiers: ResourceIdentifiers = ResourceIdentifiers(),
    val tags: List<String> = emptyList(),
    val domainId: String? = null,
    val skillId: String? = null,
    val difficulty: String? = null, // 'foundations' | 'intermediate' | 'advanced'
    val intendedAudience: String? = null,
    val prerequisites: List<String> = emptyList(),
    val linkedEntities: List<ResourceEntityLink> = emptyList(),
    val userNotes: String = "",
    val highlights: List<ResourceHighlight> = emptyList(),
    val status: String = "queued", // 'queued' | 'reading' | 'paused' | 'completed' | 'archived'
    val progressPercent: Int? = null,
    val favorite: Boolean = false,
    val inStudyQueue: Boolean = false,
    val archived: Boolean = false,
    val provenance: String = "manual", // 'manual' | 'android_share' | 'browser_share' | 'deep_research_pack' | 'file_import' | 'ai_suggestion' | 'legacy_adapter'
    val verificationStatus: String = "unverified", // 'unverified' | 'verified_by_user' | 'metadata_fetched' | 'broken_link'
    val mergedFromIds: List<String> = emptyList(),
    val duplicateOfId: String? = null,
    val generatedSummary: ResourceGeneratedSummary? = null,
    val citation: ResourceCitationMetadata? = null,
    val legacyRef: LegacyResourceRef? = null,
    val classification: ResourceClassificationState? = null,
    val extraMetadata: Map<String, String> = emptyMap(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class ResearchPackReference(
    val id: String = "",
    val resourceId: String = "",
    val role: String = "secondary", // 'primary' | 'secondary' | 'review' | 'opinion' | 'documentation' | 'data'
    val citationText: String? = null,
    val sourceType: String? = null,
    val author: String? = null,
    val publisher: String? = null,
    val publishedDate: String? = null,
    val url: String? = null,
    val identifier: String? = null,
    val evidenceNotes: String = "",
    val userAnnotation: String = ""
)

@Serializable
data class ResearchClaim(
    val id: String = "",
    val statement: String = "",
    val referenceIds: List<String> = emptyList(),
    val evidenceStrength: String = "unknown", // 'unknown' | 'preliminary' | 'moderate' | 'strong' | 'conflicting'
    val confidenceNote: String? = null,
    val status: String = "uncertain", // 'supported' | 'uncertain' | 'contradictory' | 'open_question'
    val isGenerated: Boolean = false
)

@Serializable
data class ResearchSynthesis(
    val sourceFacts: String = "",
    val interpretation: String = "",
    val openQuestions: List<String> = emptyList(),
    val citationIds: List<String> = emptyList(),
    val isGenerated: Boolean = false,
    val generatedOrigin: String? = null
)

@Serializable
data class ResearchPack(
    val id: String = "",
    val title: String = "",
    val researchQuestion: String = "",
    val scope: String = "",
    val intendedOutcome: String = "",
    val date: String = "",
    val references: List<ResearchPackReference> = emptyList(),
    val claims: List<ResearchClaim> = emptyList(),
    val synthesis: ResearchSynthesis = ResearchSynthesis(),
    val tags: List<String> = emptyList(),
    val archived: Boolean = false,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Serializable
data class CuratedMergeUndoRecord(
    val mergeId: String = "",
    val primaryId: String = "",
    val secondaryId: String = "",
    val primaryBefore: CuratedResourceRecord = CuratedResourceRecord(),
    val secondaryBefore: CuratedResourceRecord = CuratedResourceRecord(),
    val mergedAtMs: Long = 0L
)

@Serializable
data class CuratedLibraryState(
    val version: Int = 1,
    val resources: List<CuratedResourceRecord> = emptyList(),
    val researchPacks: List<ResearchPack> = emptyList(),
    val mergeHistory: List<CuratedMergeUndoRecord> = emptyList(),
    val deletedArchive: List<CuratedResourceRecord> = emptyList(),
    val classificationCorrections: List<ClassificationCorrectionRecord> = emptyList()
)
