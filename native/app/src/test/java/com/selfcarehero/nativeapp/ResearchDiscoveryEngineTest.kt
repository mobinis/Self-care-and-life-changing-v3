package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.ResearchClaim
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryEngine
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryFilters
import com.selfcarehero.nativeapp.domain.ResearchDiscoveryTab
import com.selfcarehero.nativeapp.domain.ResearchPack
import com.selfcarehero.nativeapp.domain.ResearchPackReference
import com.selfcarehero.nativeapp.domain.ResearchSynthesis
import com.selfcarehero.nativeapp.domain.ResourceClassificationState
import com.selfcarehero.nativeapp.domain.ResourceEntityLink
import com.selfcarehero.nativeapp.domain.ResourceGeneratedSummary
import com.selfcarehero.nativeapp.domain.ResourceMetadataPatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResearchDiscoveryEngineTest {

    private fun sampleResource(
        id: String = "res_1",
        title: String = "Deliberate Practice Study",
        kind: String = "paper",
        author: String? = "A. Researcher",
        publisher: String? = "Journal of Skill",
        publishedDate: String? = "2024-03-10",
        status: String = "reading",
        progressPercent: Int = 40,
        verificationStatus: String = "unverified",
        userNotes: String = "SECRET_PRIVATE_NOTE_TOKEN",
        classification: ResourceClassificationState? = null,
        createdAtMs: Long = 1000L,
        updatedAtMs: Long = 2000L
    ) = CuratedResourceRecord(
        id = id,
        title = title,
        kind = kind,
        sourceUrl = "https://example.org/$id",
        canonicalUrl = "https://example.org/$id",
        author = author,
        publisher = publisher,
        publishedDate = publishedDate,
        accessedDate = "2026-01-12",
        description = "Source abstract about feedback loops.",
        domainId = "wl_learning",
        tags = listOf("practice", "feedback"),
        provenance = "manual",
        verificationStatus = verificationStatus,
        status = status,
        progressPercent = progressPercent,
        inStudyQueue = true,
        favorite = false,
        archived = false,
        userNotes = userNotes,
        highlights = emptyList(),
        linkedEntities = listOf(ResourceEntityLink("domain", "wl_learning", "Learning")),
        classification = classification,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs
    )

    private fun samplePack(resourceId: String = "res_1") = ResearchPack(
        id = "pack_1",
        title = "Skill Acquisition Evidence",
        researchQuestion = "When does feedback improve mastery?",
        scope = "Cognitive skills",
        intendedOutcome = "Study protocol",
        tags = listOf("learning"),
        archived = false,
        references = listOf(
            ResearchPackReference(
                id = "ref_1",
                resourceId = resourceId,
                role = "primary",
                citationText = "Deliberate Practice Study",
                sourceType = "paper"
            )
        ),
        claims = listOf(
            ResearchClaim(
                id = "clm_1",
                statement = "Immediate feedback beats delayed feedback.",
                status = "supported",
                evidenceStrength = "moderate",
                referenceIds = listOf("ref_1"),
                isGenerated = false
            ),
            ResearchClaim(
                id = "clm_2",
                statement = "Contradictory finding in open-ended domains.",
                status = "contradictory",
                evidenceStrength = "conflicting",
                referenceIds = emptyList(),
                isGenerated = true
            )
        ),
        synthesis = ResearchSynthesis(
            sourceFacts = "Source facts",
            interpretation = "Apply early feedback",
            openQuestions = listOf("Does spacing shift transfer?"),
            isGenerated = true
        ),
        createdAtMs = 1000L,
        updatedAtMs = 2000L
    )

    @Test
    fun enforcesPrivateUserNotesBoundaryInLearnVsVault() {
        val res = sampleResource()
        val pack = samplePack()

        val learnResults = ResearchDiscoveryEngine.filterCuratedResources(
            resources = listOf(res),
            packs = listOf(pack),
            filters = ResearchDiscoveryFilters(query = "SECRET_PRIVATE_NOTE_TOKEN"),
            includePrivateNotes = false
        )
        assertTrue(learnResults.isEmpty())

        val vaultResults = ResearchDiscoveryEngine.filterCuratedResources(
            resources = listOf(res),
            packs = listOf(pack),
            filters = ResearchDiscoveryFilters(query = "SECRET_PRIVATE_NOTE_TOKEN"),
            includePrivateNotes = true
        )
        assertEquals(1, vaultResults.size)
    }

    @Test
    fun filtersByBrokenLinksRoleAndPackClaims() {
        val r1 = sampleResource(id = "res_1", status = "reading")
        val r2 = sampleResource(
            id = "res_2",
            title = "Broken Link Item",
            verificationStatus = "broken_link",
            status = "queued"
        )
        val pack = samplePack(resourceId = "res_1")

        val broken = ResearchDiscoveryEngine.filterCuratedResources(
            listOf(r1, r2),
            listOf(pack),
            ResearchDiscoveryFilters(onlyBrokenLinks = true)
        )
        assertEquals(listOf("res_2"), broken.map { it.id })

        val byRole = ResearchDiscoveryEngine.filterCuratedResources(
            listOf(r1, r2),
            listOf(pack),
            ResearchDiscoveryFilters(sourceRole = "primary")
        )
        assertEquals(listOf("res_1"), byRole.map { it.id })

        val byClaim = ResearchDiscoveryEngine.filterCuratedResources(
            listOf(r1, r2),
            listOf(pack),
            ResearchDiscoveryFilters(query = "open-ended")
        )
        assertEquals(listOf("res_1"), byClaim.map { it.id })
    }

    @Test
    fun organizesTabsAndTopicGroupsWithoutDuplication() {
        val r1 = sampleResource(id = "res_1", status = "reading", createdAtMs = 100L)
        val r2 = sampleResource(
            id = "res_2",
            status = "queued",
            progressPercent = 0,
            createdAtMs = 300L,
            classification = ResourceClassificationState(
                status = "needs_review",
                confidence = 0.72,
                confidenceTier = "medium",
                classifierVersion = "v1",
                origin = "deterministic",
                rationale = "Matched keyword"
            )
        )

        assertEquals(listOf("res_1"), ResearchDiscoveryEngine.getResourcesForTab(listOf(r1, r2), ResearchDiscoveryTab.CONTINUE).map { it.id })
        assertEquals(listOf("res_2", "res_1"), ResearchDiscoveryEngine.getResourcesForTab(listOf(r1, r2), ResearchDiscoveryTab.RECENT).map { it.id })
        assertEquals(listOf("res_2"), ResearchDiscoveryEngine.getResourcesForTab(listOf(r1, r2), ResearchDiscoveryTab.REVIEW_QUEUE).map { it.id })

        val groups = ResearchDiscoveryEngine.computeTopicGroups(listOf(r1, r2))
        assertEquals(1, groups.size)
        assertEquals(listOf("res_1", "res_2"), groups[0].resourceIds)
    }

    @Test
    fun buildsHonestIntegrityAndPackAuditSummaries() {
        val sparse = sampleResource(
            id = "res_sparse",
            author = null,
            publisher = null,
            publishedDate = null,
            verificationStatus = "broken_link"
        ).copy(
            sourceUrl = null,
            canonicalUrl = null,
            generatedSummary = ResourceGeneratedSummary(
                text = "Auto summary",
                isGenerated = true,
                modelOrOrigin = "local",
                createdAtMs = 1L
            )
        )
        val pack = samplePack(resourceId = "res_sparse")

        val summary = ResearchDiscoveryEngine.buildResourceIntegritySummary(sparse, listOf(pack))
        assertTrue(summary.isBrokenLink)
        assertTrue(summary.hasGeneratedSummary)
        assertNull(summary.publishedDate)
        assertEquals(listOf("author", "publisher", "publication date", "source URL/file"), summary.missingMetadata)

        val audit = ResearchDiscoveryEngine.buildPackAuditSummary(pack, mapOf(sparse.id to sparse))
        assertEquals(1, audit.supportedCount)
        assertEquals(1, audit.contradictoryCount)
        assertEquals(1, audit.unsupportedClaimsCount)
        assertEquals(1, audit.brokenSourceCount)
        assertTrue(audit.hasGeneratedSynthesis)
        assertFalse(audit.sourceRoles.isEmpty())
    }

    @Test
    fun updatesMetadataMembershipLinksAndCleansDanglingClaimRefs() {
        val r1 = sampleResource(id = "res_1")
        val r2 = sampleResource(id = "res_2", title = "Second Source")
        val lib = CuratedLibraryState(
            resources = listOf(r1, r2),
            researchPacks = listOf(samplePack("res_1"))
        )

        val updated = ResearchDiscoveryEngine.updateResourceMetadata(
            lib,
            "res_1",
            ResourceMetadataPatch(title = "Updated Title", updateAuthor = true, author = "   ", status = "completed", progressPercent = 130),
            nowMs = 3000L
        )
        assertEquals("Updated Title", updated.resources[0].title)
        assertNull(updated.resources[0].author)
        assertEquals(100, updated.resources[0].progressPercent)

        val added = ResearchDiscoveryEngine.addResourceToPack(updated, "pack_1", "res_2", "secondary", nowMs = 3100L)
        assertEquals(2, added.researchPacks[0].references.size)
        val addedAgain = ResearchDiscoveryEngine.addResourceToPack(added, "pack_1", "res_2", "secondary", nowMs = 3200L)
        assertEquals(2, addedAgain.researchPacks[0].references.size)

        val removed = ResearchDiscoveryEngine.removeResourceFromPack(addedAgain, "pack_1", "res_1", nowMs = 3300L)
        assertEquals(1, removed.researchPacks[0].references.size)
        assertTrue(removed.researchPacks[0].claims[0].referenceIds.isEmpty())

        val linked = ResearchDiscoveryEngine.linkEntityToResource(
            removed,
            "res_2",
            ResourceEntityLink("roadmap_goal", "goal_1", "Ship Mastery"),
            nowMs = 3400L
        )
        assertEquals(2, linked.resources[1].linkedEntities.size)

        val withQuestion = ResearchDiscoveryEngine.addOpenQuestionToPack(linked, "pack_1", "What about experts?", nowMs = 3500L)
        assertEquals(2, withQuestion.researchPacks[0].synthesis.openQuestions.size)

        val claimUpdated = ResearchDiscoveryEngine.updatePackClaimStatus(withQuestion, "pack_1", "clm_2", "uncertain", nowMs = 3600L)
        assertEquals("uncertain", claimUpdated.researchPacks[0].claims[1].status)
    }
}
