package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedResourceClassifier
import com.selfcarehero.nativeapp.domain.CuratedResourceEngine
import com.selfcarehero.nativeapp.domain.ResourceHighlight
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CuratedResourceClassifierTest {

    private fun sampleResource(
        id: String = "res_test_1",
        title: String = "Untitled Note",
        description: String? = null,
        canonicalUrl: String? = null,
        author: String? = null,
        tags: List<String> = emptyList(),
        userNotes: String = "",
        highlights: List<ResourceHighlight> = emptyList()
    ) = CuratedResourceRecord(
        id = id,
        title = title,
        description = description,
        canonicalUrl = canonicalUrl,
        author = author,
        tags = tags,
        userNotes = userNotes,
        highlights = highlights,
        createdAtMs = 1_700_000_000_000L,
        updatedAtMs = 1_700_000_000_000L
    )

    @Test
    fun highConfidenceAutoAppliesOnlyReversibleDomainTagsAndLinks() {
        val rec = sampleResource(
            id = "res_sleep_1",
            title = "Circadian Rhythm and Deep Sleep Recovery Guide",
            description = "Evidence-based insomnia, melatonin timing, and wake time anchors for beginners.",
            canonicalUrl = "https://example.org/sleep/circadian-recovery.pdf",
            tags = listOf("sleep", "circadian")
        )
        val updated = CuratedResourceClassifier.applyAutoClassificationOnImport(rec, nowMs = 1000L)
        assertNotNull(updated.classification)
        assertEquals("auto_applied", updated.classification?.status)
        assertTrue((updated.classification?.confidence ?: 0.0) >= CuratedResourceClassifier.HIGH_CONFIDENCE_THRESHOLD)
        assertEquals("wl_sleep_recovery", updated.domainId)
        assertEquals("foundations", updated.difficulty)
        assertEquals("for beginners", updated.intendedAudience)
        assertTrue(updated.linkedEntities.any { it.type == "domain" && it.id == "wl_sleep_recovery" })
    }

    @Test
    fun mediumConfidenceEntersReviewQueueWithoutForcingDomain() {
        val rec = sampleResource(
            id = "res_med_1",
            title = "Practical Sleep Overview",
            description = "A short note on daily recovery.",
            tags = listOf("wellness")
        )
        val cls = CuratedResourceClassifier.classifyCuratedResource(rec, nowMs = 1000L)
        assertEquals("medium", cls.confidenceTier)
        assertEquals("needs_review", cls.status)
        val updated = CuratedResourceClassifier.applyAutoClassificationOnImport(rec, nowMs = 1000L)
        assertNull(updated.domainId)
        assertTrue(updated.linkedEntities.isEmpty())
    }

    @Test
    fun lowConfidenceStaysUnclassified() {
        val rec = sampleResource(
            id = "res_low_1",
            title = "Miscellaneous Friday Links",
            description = "Random observations collected this week."
        )
        val updated = CuratedResourceClassifier.applyAutoClassificationOnImport(rec, nowMs = 1000L)
        assertEquals("unclassified", updated.classification?.status)
        assertEquals("low", updated.classification?.confidenceTier)
        assertNull(updated.domainId)
        assertNull(updated.difficulty)
        assertNull(updated.intendedAudience)
    }

    @Test
    fun multiDomainSingleIdAndRoadmapGoalLinking() {
        val rec = sampleResource(
            id = "res_multi_1",
            title = "Building an AI SaaS Startup: Pricing, Unit Economics, and LLM Engineering",
            description = "Combining Python LLM APIs with SaaS pricing, CAC, LTV, and revenue strategy.",
            tags = listOf("ai", "saas", "pricing")
        )
        val state = AppState(
            roadmapGoals = listOf(
                RoadmapGoal(id = "goal_saas", title = "Launch AI SaaS Pricing Experiment")
            )
        )
        val updated = CuratedResourceClassifier.applyAutoClassificationOnImport(rec, state = state, nowMs = 1000L)
        assertTrue(updated.classification?.suggestedDomainIds.orEmpty().contains("wl_digital_ai"))
        assertTrue(updated.classification?.suggestedDomainIds.orEmpty().contains("wl_money_ventures"))
        assertTrue(updated.classification?.suggestedMoneyTrackIds.orEmpty().contains("trk_business"))
        assertTrue(updated.linkedEntities.any { it.type == "roadmap_goal" && it.id == "goal_saas" })
        assertEquals("res_multi_1", updated.id)
    }

    @Test
    fun duplicateDetectionDoesNotMergeTitleWithoutAuthor() {
        val existing = listOf(
            sampleResource(id = "res_a", title = "Deep Work Strategies", author = "Author Alpha")
        )
        val noAuthor = sampleResource(id = "res_b", title = "Deep Work Strategies", author = null)
        val diffAuthor = sampleResource(id = "res_c", title = "Deep Work Strategies", author = "Author Beta")
        val sameAuthor = sampleResource(id = "res_d", title = "Deep Work Strategies", author = "Author Alpha")
        assertTrue(CuratedResourceEngine.findDuplicateCandidates(noAuthor, existing).isEmpty())
        assertTrue(CuratedResourceEngine.findDuplicateCandidates(diffAuthor, existing).isEmpty())
        assertEquals(1, CuratedResourceEngine.findDuplicateCandidates(sameAuthor, existing).size)
    }

    @Test
    fun rejectionPersistsAndPreventsOverwriteOnReclassify() {
        val rec = sampleResource(
            id = "res_corr_1",
            title = "Sleep Circadian Recovery Deep Sleep Protocol",
            canonicalUrl = "https://example.org/sleep-protocol",
            tags = listOf("sleep", "circadian")
        )
        val autoApplied = CuratedResourceClassifier.applyAutoClassificationOnImport(rec, nowMs = 1000L)
        val lib0 = CuratedLibraryState(resources = listOf(autoApplied))
        val rejected = CuratedResourceClassifier.rejectClassificationSuggestion(
            library = lib0,
            resourceId = "res_corr_1",
            rejectedDomainIds = listOf("wl_sleep_recovery"),
            nowMs = 2000L
        )
        assertEquals("rejected", rejected.resources.first().classification?.status)
        assertNull(rejected.resources.first().domainId)
        assertEquals(1, rejected.classificationCorrections.size)

        val fresh = CuratedResourceClassifier.classifyCuratedResource(
            record = rec,
            corrections = rejected.classificationCorrections,
            nowMs = 3000L
        )
        assertFalse(fresh.suggestedDomainIds.contains("wl_sleep_recovery"))

        val afterReclassify = CuratedResourceClassifier.reclassifyPendingResources(rejected, nowMs = 4000L)
        assertEquals("rejected", afterReclassify.resources.first().classification?.status)
        assertNull(afterReclassify.resources.first().domainId)
    }

    @Test
    fun confirmedClassificationSurvivesReclassifyAndMinimalPayloadRedactsNotes() {
        val rec = sampleResource(
            id = "res_conf_1",
            title = "Therapy Notes Reference",
            userNotes = "PRIVATE JOURNAL CONTENT",
            highlights = listOf(ResourceHighlight(id = "h1", text = "PRIVATE HIGHLIGHT"))
        )
        val minimal = CuratedResourceClassifier.buildMinimalClassificationPayload(rec)
        assertNull(minimal.userNotes)
        assertNull(minimal.highlights)

        val optedIn = CuratedResourceClassifier.buildMinimalClassificationPayload(rec, includeNotes = true)
        assertEquals("PRIVATE JOURNAL CONTENT", optedIn.userNotes)
        assertEquals(listOf("PRIVATE HIGHLIGHT"), optedIn.highlights)

        val lib0 = CuratedLibraryState(resources = listOf(rec))
        val confirmed = CuratedResourceClassifier.confirmUserClassification(
            library = lib0,
            resourceId = "res_conf_1",
            confirmedDomainIds = listOf("wl_emotional_wellbeing"),
            confirmedKind = "report",
            nowMs = 2000L
        )
        val after = CuratedResourceClassifier.reclassifyPendingResources(confirmed, nowMs = 3000L)
        assertEquals("wl_emotional_wellbeing", after.resources.first().domainId)
        assertEquals("confirmed", after.resources.first().classification?.status)
        assertEquals("report", after.resources.first().kind)
    }

    @Test
    fun malformedAndHallucinatedAiJsonFallsBackDeterministically() {
        val fallback = CuratedResourceClassifier.classifyCuratedResource(
            sampleResource(title = "Python LLM Engineering Guide", tags = listOf("ai", "python")),
            nowMs = 1000L
        )
        assertEquals(fallback, CuratedResourceClassifier.parseAndValidateAiClassificationResponse("{bad json", "gemini", fallback, 2000L))
        assertEquals(
            fallback,
            CuratedResourceClassifier.parseAndValidateAiClassificationResponse(
                """{"suggestedDomainIds":["wl_hallucinated"],"confidence":0.95}""",
                "gemini",
                fallback,
                2000L
            )
        )
        val valid = CuratedResourceClassifier.parseAndValidateAiClassificationResponse(
            """{"suggestedDomainIds":["wl_digital_ai","wl_fake"],"confidence":1.4,"rationale":"Clear AI content"}""",
            "gemini",
            fallback,
            2000L
        )
        assertEquals("ai:gemini", valid.origin)
        assertEquals(listOf("wl_digital_ai"), valid.suggestedDomainIds)
        assertEquals(1.0, valid.confidence, 0.001)
    }

    @Test
    fun brokenLinkAndUnlinkPreserveRecordAndSanitizerClampsConfidence() {
        val rec = CuratedResourceClassifier.applyAutoClassificationOnImport(
            sampleResource(id = "res_keep", title = "Sleep Circadian Deep Sleep Guide", tags = listOf("sleep", "circadian")),
            nowMs = 1000L
        )
        var lib = CuratedLibraryState(resources = listOf(rec))
        lib = CuratedResourceClassifier.markSourceAvailability(lib, "res_keep", "broken_link", 2000L)
        assertEquals(1, lib.resources.size)
        assertEquals("broken_link", lib.resources.first().verificationStatus)

        lib = CuratedResourceClassifier.unlinkEntityFromResource(lib, "res_keep", "domain", "wl_sleep_recovery", 3000L)
        assertEquals(1, lib.resources.size)
        assertNull(lib.resources.first().domainId)

        val poisoned = lib.copy(
            resources = listOf(
                lib.resources.first().copy(
                    classification = lib.resources.first().classification?.copy(confidence = 4.2)
                )
            )
        )
        val clean = CuratedResourceEngine.sanitizeCuratedLibraryState(poisoned)
        assertEquals(1.0, clean.resources.first().classification?.confidence ?: 0.0, 0.001)
    }
}
