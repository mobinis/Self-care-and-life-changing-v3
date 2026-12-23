package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedResourceEngine
import com.selfcarehero.nativeapp.domain.CuratedResourceKinds
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.ResearchClaim
import com.selfcarehero.nativeapp.domain.ResearchPack
import com.selfcarehero.nativeapp.domain.ResearchPackReference
import com.selfcarehero.nativeapp.domain.ResourceEntityLink
import com.selfcarehero.nativeapp.domain.ResourceGeneratedSummary
import com.selfcarehero.nativeapp.domain.ResourceHighlight
import com.selfcarehero.nativeapp.domain.ResourceIdentifiers
import com.selfcarehero.nativeapp.domain.SavedResource
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CuratedResourceEngineTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun canonicalUrlNormalizationStripsTrackingAndRejectsUnsafeSchemes() {
        assertEquals(
            "https://example.com/docs/guide?a=1&b=2",
            CuratedResourceEngine.normalizeCanonicalUrl(
                "HTTPS://Example.COM:443/docs/guide/?utm_source=x&b=2&fbclid=abc&a=1#frag"
            )
        )
        assertNull(CuratedResourceEngine.normalizeCanonicalUrl("javascript:alert(1)"))
        assertNull(CuratedResourceEngine.normalizeCanonicalUrl("data:text/html,hi"))
        assertNull(CuratedResourceEngine.normalizeCanonicalUrl("https://user:pass@example.com/x"))
        assertNull(CuratedResourceEngine.normalizeCanonicalUrl("file:///etc/passwd"))
    }

    @Test
    fun identifiersAndCustomResourceKindsNormalizeWithoutCoercion() {
        assertEquals("10.1038/nature12345", CuratedResourceEngine.normalizeDoi("https://doi.org/10.1038/NATURE12345"))
        assertEquals("9780262033848", CuratedResourceEngine.normalizeIsbn("ISBN-13: 978-0-262-03384-8"))
        assertEquals("2301.07041v2", CuratedResourceEngine.normalizeArxivId("https://arxiv.org/pdf/2301.07041v2.pdf"))
        assertNull(CuratedResourceEngine.normalizeDoi("not-a-doi"))
        assertNull(CuratedResourceEngine.normalizeIsbn("123"))

        assertEquals("interactive_simulation", CuratedResourceEngine.normalizeResourceKind("Interactive-Simulation"))
        assertTrue(CuratedResourceEngine.isKnownResourceKind(CuratedResourceKinds.ACADEMIC_PAPER))
        assertFalse(CuratedResourceEngine.isKnownResourceKind("interactive_simulation"))
    }

    @Test
    fun legacyAppStateFixtureLeavesCuratedLibraryNullAndRoundTripsUnknownKinds() {
        val legacyJson = """{"v":23,"profileName":"Cairn User"}"""
        val decoded = json.decodeFromString(AppState.serializer(), legacyJson)
        assertNull(decoded.curatedLibrary)

        val custom = CuratedResourceRecord(
            id = "res_custom_1",
            kind = "field_monograph",
            title = "Custom Field Monograph",
            canonicalUrl = "https://example.org/monograph",
            identifiers = ResourceIdentifiers(doi = "10.1000/mono"),
            extraMetadata = mapOf("edition" to "2nd")
        )
        val encoded = json.encodeToString(CuratedLibraryState.serializer(), CuratedLibraryState(resources = listOf(custom)))
        val roundTripped = json.decodeFromString(CuratedLibraryState.serializer(), encoded)
        assertEquals("field_monograph", roundTripped.resources.first().kind)
        assertEquals("2nd", roundTripped.resources.first().extraMetadata["edition"])
    }

    @Test
    fun citationsOmitMissingMetadataAndNeverFabricatePlaceholders() {
        val minimal = CuratedResourceRecord(id = "m1", title = "Offline First Design")
        assertEquals("Offline First Design", CuratedResourceEngine.formatCitation(minimal, "plain"))
        assertEquals("Offline First Design.", CuratedResourceEngine.formatCitation(minimal, "apa_like"))
        assertEquals("@misc{offline,\n  title = {Offline First Design}\n}", CuratedResourceEngine.formatCitation(minimal, "bibtex"))

        val full = minimal.copy(
            author = "Vaswani et al.",
            publishedDate = "2017-06-12",
            publisher = "NeurIPS",
            identifiers = ResourceIdentifiers(doi = "10.48550/arXiv.1706.03762")
        )
        assertTrue(CuratedResourceEngine.formatCitation(full, "apa_like").contains("https://doi.org/10.48550/arxiv.1706.03762"))
        assertTrue(CuratedResourceEngine.formatCitation(full, "bibtex").contains("year = {2017}"))
    }

    @Test
    fun duplicateDetectionAndValidationEnforceInvariants() {
        val existing = listOf(
            CuratedResourceRecord(id = "d1", title = "Paper", identifiers = ResourceIdentifiers(doi = "10.1000/xyz")),
            CuratedResourceRecord(id = "d2", title = "Archived", identifiers = ResourceIdentifiers(doi = "10.9999/old"), archived = true)
        )
        val match = CuratedResourceEngine.findDuplicateCandidates(
            CuratedResourceRecord(id = "n1", title = "Copy", identifiers = ResourceIdentifiers(doi = "DOI: 10.1000/XYZ")),
            existing
        )
        assertEquals(1, match.size)
        assertEquals("doi", match.first().reason)
        assertTrue(
            CuratedResourceEngine.findDuplicateCandidates(
                CuratedResourceRecord(id = "n2", title = "Copy", identifiers = ResourceIdentifiers(doi = "10.9999/old")),
                existing
            ).isEmpty()
        )

        val badRes = CuratedResourceEngine.validateCuratedResource(
            CuratedResourceRecord(
                title = "",
                sourceUrl = "javascript:bad()",
                progressPercent = 120,
                generatedSummary = ResourceGeneratedSummary(text = "x", isGenerated = false)
            )
        )
        assertFalse(badRes.ok)
        assertTrue(badRes.errors.size >= 4)

        val badPack = CuratedResourceEngine.validateResearchPack(
            ResearchPack(
                id = "p1",
                title = "Pack",
                researchQuestion = "Q?",
                references = listOf(ResearchPackReference(id = "ref1", resourceId = "res1")),
                claims = listOf(ResearchClaim(id = "c1", statement = "S", referenceIds = listOf("missing")))
            )
        )
        assertFalse(badPack.ok)
    }

    @Test
    fun mergeUndoAndSoftDeleteRestorePreserveAllUserData() {
        val r1 = CuratedResourceRecord(
            id = "r1",
            title = "Primary",
            userNotes = "Note A",
            tags = listOf("focus"),
            highlights = listOf(ResourceHighlight("h1", "Core idea")),
            linkedEntities = listOf(ResourceEntityLink("domain", "dom_1")),
            progressPercent = 30
        )
        val r2 = CuratedResourceRecord(
            id = "r2",
            title = "Secondary",
            author = "Ada",
            userNotes = "Note B",
            tags = listOf("focus", "habits"),
            highlights = listOf(ResourceHighlight("h2", "core idea"), ResourceHighlight("h3", "Second idea")),
            identifiers = ResourceIdentifiers(isbn = "9780262033848"),
            progressPercent = 80,
            favorite = true
        )
        val initial = CuratedLibraryState(resources = listOf(r1, r2))
        val mergeResult = CuratedResourceEngine.mergeResources(initial, "r1", "r2", 1000L)
        assertNotNull(mergeResult)
        val mergedState = mergeResult!!.state
        assertEquals(1, mergedState.resources.size)
        assertEquals("Ada", mergedState.resources.first().author)
        assertEquals(80, mergedState.resources.first().progressPercent)
        assertEquals(2, mergedState.resources.first().highlights.size)

        val undone = CuratedResourceEngine.undoMerge(mergedState, mergeResult.mergeRecord.mergeId)
        assertEquals(2, undone.resources.size)
        assertTrue(undone.mergeHistory.isEmpty())

        val archived = CuratedResourceEngine.archiveResource(undone, "r1", true, 2000L)
        assertTrue(archived.resources.first { it.id == "r1" }.archived)
        val deleted = CuratedResourceEngine.softDeleteResource(archived, "r1", 3000L)
        assertEquals(1, deleted.resources.size)
        assertEquals(1, deleted.deletedArchive.size)
        val restored = CuratedResourceEngine.restoreDeletedResource(deleted, "r1", 4000L)
        assertEquals(2, restored.resources.size)
        assertTrue(restored.deletedArchive.isEmpty())
    }

    @Test
    fun projectExistingLibraryResourcesProjectsReadOnlyWithoutDuplicating() {
        val state = AppState(
            bookResources = listOf(
                BookResourceItem(id = "b1", title = "Deep Work", author = "Cal Newport", totalPages = 300, pagesRead = 150, status = "reading")
            ),
            videoResources = listOf(
                VideoResourceItem(id = "v1", title = "Focus Talk", url = "https://example.com/watch?utm_source=x", platform = "Web")
            ),
            explorationItems = listOf(
                ExplorationItem(
                    id = "e1",
                    title = "Research Topic",
                    savedResources = listOf(SavedResource(title = "Guide", url = "https://example.org/guide"))
                )
            )
        )
        val projected = CuratedResourceEngine.projectExistingLibraryResources(state)
        assertEquals(3, projected.size)
        assertTrue(projected.all { it.provenance == "legacy_adapter" })
        assertEquals("https://example.com/watch", projected.first { it.legacyRef?.store == "video" }.canonicalUrl)
        assertEquals(50, projected.first { it.legacyRef?.store == "book" }.progressPercent)
        assertEquals(1, state.bookResources.size)
    }
}
