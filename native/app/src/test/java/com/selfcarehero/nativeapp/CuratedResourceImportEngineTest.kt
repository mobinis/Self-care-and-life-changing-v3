package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.data.ShareIntentResourceExtractor
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CommitImportOptions
import com.selfcarehero.nativeapp.domain.CuratedLibraryState
import com.selfcarehero.nativeapp.domain.CuratedNetworkSafety
import com.selfcarehero.nativeapp.domain.CuratedPdfInspector
import com.selfcarehero.nativeapp.domain.CuratedResourceImportEngine
import com.selfcarehero.nativeapp.domain.CuratedResourceKinds
import com.selfcarehero.nativeapp.domain.CuratedResourceRecord
import com.selfcarehero.nativeapp.domain.DuplicateResolutionActions
import com.selfcarehero.nativeapp.domain.PdfExtractionStatuses
import com.selfcarehero.nativeapp.domain.SsrfUrlCheckResult
import com.selfcarehero.nativeapp.domain.TargetPackModes
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.Deflater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CuratedResourceImportEngineTest {

    @Test
    fun ssrfGuardRejectsPrivateInternalAndMalformedUrls() {
        val blockedCases = listOf(
            "http://localhost:3000/test",
            "http://127.0.0.1/admin",
            "http://10.0.0.5/internal",
            "http://172.16.4.12/docs",
            "http://192.168.1.50/router",
            "http://169.254.169.254/latest/meta-data/",
            "http://100.64.0.1/cgnat",
            "http://[::1]/loopback",
            "http://[fc00::1]/ula",
            "http://[fe80::1]/link",
            "http://service.local/api",
            "http://user:pass@example.com/private",
            "javascript:alert(1)",
            "file:///etc/passwd"
        )
        for (url in blockedCases) {
            val res = CuratedNetworkSafety.checkSsrfSafeHttpUrl(url)
            assertTrue("Expected SSRF/validation block for $url", res is SsrfUrlCheckResult.Blocked)
        }

        val allowed = CuratedNetworkSafety.checkSsrfSafeHttpUrl("https://arxiv.org/abs/2301.07041?utm_source=test")
        assertTrue(allowed is SsrfUrlCheckResult.Allowed)
        assertEquals(
            "https://arxiv.org/abs/2301.07041",
            (allowed as SsrfUrlCheckResult.Allowed).canonicalUrl
        )
    }

    @Test
    fun multiUrlStagingIsolatesInvalidEntriesAndDetectsDuplicates() {
        val existing = CuratedResourceRecord(
            id = "res_existing_1",
            kind = CuratedResourceKinds.ACADEMIC_PAPER,
            title = "Existing Paper",
            canonicalUrl = "https://arxiv.org/abs/2301.07041",
            sourceUrl = "https://arxiv.org/abs/2301.07041"
        )
        val state = AppState(
            curatedLibrary = CuratedLibraryState(resources = listOf(existing))
        )

        val preview = CuratedResourceImportEngine.stageMultiUrlLines(
            rawText = """
                [Duplicate Paper](https://arxiv.org/abs/2301.07041?utm_medium=share)
                https://developer.android.com/jetpack/compose
                http://127.0.0.1/secret
                javascript:alert(1)
            """.trimIndent(),
            state = state
        )

        assertTrue(preview.hasAnyValid)
        assertEquals(2, preview.errors.size)
        val validItems = preview.items.filter { it.valid }
        assertEquals(2, validItems.size)
        val dupItem = validItems.first { it.canonicalUrl == "https://arxiv.org/abs/2301.07041" }
        assertEquals("canonical_url", dupItem.duplicateMatch?.reason)
        assertEquals(DuplicateResolutionActions.SKIP_DUPLICATE, dupItem.duplicateAction)
        val freshItem = validItems.first { it.canonicalUrl == "https://developer.android.com/jetpack/compose" }
        assertNull(freshItem.duplicateMatch)
        assertEquals(CuratedResourceKinds.OFFICIAL_DOCS, freshItem.kind)
    }

    @Test
    fun csvAndBibtexImportStageRealFieldsWithoutFabrication() {
        val csv = """
            title,url,kind,author
            Deliberate Practice,https://example.org/practice,web_article,
            Blocked Private,http://192.168.0.1/x,web_article,Admin
        """.trimIndent()
        val csvPreview = CuratedResourceImportEngine.stageCsvImport(csv, AppState())
        assertTrue(csvPreview.hasAnyValid)
        assertEquals(1, csvPreview.errors.size)
        val csvItem = csvPreview.items.first { it.valid }
        assertEquals("Deliberate Practice", csvItem.title)
        assertNull(csvItem.author)

        val bib = """
            @article{ericsson1993,
              title = {The Role of Deliberate Practice in the Acquisition of Expert Performance},
              author = {K. Anders Ericsson},
              year = {1993},
              doi = {10.1037/0033-295X.100.3.363}
            }
        """.trimIndent()
        val bibPreview = CuratedResourceImportEngine.stageBibtexImport(bib, AppState())
        assertTrue(bibPreview.hasAnyValid)
        assertEquals(1, bibPreview.items.size)
        val bibItem = bibPreview.items.first()
        assertEquals(CuratedResourceKinds.ACADEMIC_PAPER, bibItem.kind)
        assertEquals("K. Anders Ericsson", bibItem.author)
        assertEquals("1993", bibItem.publishedDate)
        assertEquals("10.1037/0033-295x.100.3.363", bibItem.doi)
    }

    @Test
    fun markdownDeepResearchPackFlagsUnresolvedCitationsAndPreservesClaims() {
        val md = """
            # Retrieval Practice Deep Research
            ## Research Question
            Does spaced retrieval improve long-term retention over rereading?

            ## Claims
            - Active retrieval outperforms passive rereading across intervals [1]
            - Sleep consolidation enhances memory traces [99]

            ## Sources
            1. [Roediger & Karpicke 2006](https://example.org/roediger-2006) — Test-enhanced learning

            ## Open Questions
            - Optimal spacing interval for motor skills?
        """.trimIndent()

        val preview = CuratedResourceImportEngine.stageMarkdownResearchPack(md, AppState())
        assertTrue(preview.hasAnyValid)
        val draft = preview.packDraft!!
        assertEquals("Retrieval Practice Deep Research", draft.title)
        assertEquals("Does spaced retrieval improve long-term retention over rereading?", draft.researchQuestion)
        assertEquals(2, draft.claims.size)
        assertTrue(draft.hasUnresolvedCitations)
        assertEquals("supported", draft.claims[0].status)
        assertEquals("uncertain", draft.claims[1].status)
        assertEquals(1, draft.openQuestions.size)
    }

    @Test
    fun jsonPackAndIdempotentCommitAvoidsDuplicatesAndSupportsExistingPack() {
        val jsonPack = """
            {
              "schema": "cairn_research_pack_v1",
              "pack": {
                "title": "Decision Hygiene Pack",
                "researchQuestion": "Which checklists reduce judgment noise?",
                "resources": [
                  {
                    "id": "r1",
                    "title": "Noise Overview",
                    "kind": "book",
                    "url": "https://example.org/noise-book",
                    "author": "Kahneman"
                  }
                ],
                "claims": [
                  {
                    "id": "c1",
                    "statement": "Structured decomposition reduces judgment variability.",
                    "referenceIds": ["r1"],
                    "evidenceStrength": "moderate",
                    "status": "supported"
                  }
                ]
              }
            }
        """.trimIndent()

        val preview1 = CuratedResourceImportEngine.stageJsonResearchPack(jsonPack, AppState())
        assertTrue(preview1.hasAnyValid)
        val commit1 = CuratedResourceImportEngine.commitStagedImport(
            currentLibrary = null,
            preview = preview1,
            options = CommitImportOptions(
                targetPackMode = TargetPackModes.NEW_PACK,
                nowMs = 1_700_000_000_000L
            )
        )
        assertEquals(1, commit1.addedCount)
        assertEquals(1, commit1.nextLibrary.resources.size)
        assertEquals(1, commit1.nextLibrary.researchPacks.size)
        val packId = commit1.committedPackId!!

        // Re-importing same pack skips duplicate resource cleanly
        val stateAfterFirst = AppState(curatedLibrary = commit1.nextLibrary)
        val preview2 = CuratedResourceImportEngine.stageJsonResearchPack(jsonPack, stateAfterFirst)
        assertEquals(DuplicateResolutionActions.SKIP_DUPLICATE, preview2.items.first().duplicateAction)
        val commit2 = CuratedResourceImportEngine.commitStagedImport(
            currentLibrary = commit1.nextLibrary,
            preview = preview2,
            options = CommitImportOptions(
                targetPackMode = TargetPackModes.EXISTING_PACK,
                existingPackId = packId,
                nowMs = 1_700_000_005_000L
            )
        )
        assertEquals(0, commit2.addedCount)
        assertEquals(1, commit2.skippedCount)
        assertEquals(1, commit2.nextLibrary.resources.size)
    }

    @Test
    fun pdfInspectorDetectsValidCompressedEncryptedAndInvalidPdfs() {
        val rawPdf = """
            %PDF-1.4
            /Title (Cognitive Load Primer)
            /Author (Sweller)
            1 0 obj
            << /Length 44 >>
            stream
            BT (Working memory has limited slots.) Tj ET
            endstream
            endobj
        """.trimIndent().toByteArray(StandardCharsets.ISO_8859_1)

        val rawRes = CuratedPdfInspector.inspectPdfBytes(rawPdf, "primer.pdf")
        assertTrue(rawRes.ok)
        assertEquals(PdfExtractionStatuses.FULL_TEXT, rawRes.extractionStatus)
        assertEquals("Cognitive Load Primer", rawRes.title)
        assertTrue(rawRes.extractedText.contains("Working memory"))

        // FlateDecode compressed PDF stream
        val contentPayload = "BT (Spaced repetition boosts recall.) Tj ET".toByteArray(StandardCharsets.ISO_8859_1)
        val deflater = Deflater()
        deflater.setInput(contentPayload)
        deflater.finish()
        val compOut = ByteArrayOutputStream()
        val buf = ByteArray(256)
        while (!deflater.finished()) {
            val n = deflater.deflate(buf)
            if (n > 0) compOut.write(buf, 0, n)
        }
        deflater.end()
        val flateBytes = compOut.toByteArray()

        val header = "%PDF-1.4\n1 0 obj\n<< /Filter /FlateDecode /Length ${flateBytes.size} >>\nstream\n"
            .toByteArray(StandardCharsets.ISO_8859_1)
        val footer = "\nendstream\nendobj\n".toByteArray(StandardCharsets.ISO_8859_1)
        val combinedFlate = header + flateBytes + footer
        val flateRes = CuratedPdfInspector.inspectPdfBytes(combinedFlate, "compressed.pdf")
        assertTrue(flateRes.ok)
        assertEquals(PdfExtractionStatuses.FULL_TEXT, flateRes.extractionStatus)
        assertTrue(flateRes.extractedText.contains("Spaced repetition"))

        // Encrypted PDF fails text extraction honestly without throwing and preserves attachment entry
        val encPdf = "%PDF-1.4\n/Encrypt 2 0 R\n/Filter /Standard\n".toByteArray(StandardCharsets.ISO_8859_1)
        val encRes = CuratedPdfInspector.inspectPdfBytes(encPdf, "locked.pdf")
        assertTrue(encRes.ok)
        assertEquals(PdfExtractionStatuses.ENCRYPTED_OR_UNSUPPORTED, encRes.extractionStatus)
        assertEquals("", encRes.extractedText)

        // Non-PDF rejected
        val invalidRes = CuratedPdfInspector.inspectPdfBytes("hello world".toByteArray(), "bad.pdf")
        assertFalse(invalidRes.ok)
        assertEquals(PdfExtractionStatuses.INVALID_PDF, invalidRes.extractionStatus)
    }

    @Test
    fun shareIntentTextExtractorClassifiesUrlsMarkdownAndNotes() {
        val urlPreview = ShareIntentResourceExtractor.parseSharedTextPayload(
            sharedText = "Great read https://developer.android.com/topic/architecture",
            sharedSubject = "Android Architecture",
            state = AppState()
        )!!
        assertTrue(urlPreview.hasAnyValid)
        assertEquals("Android Architecture", urlPreview.items.first().title)
        assertEquals("android_share", urlPreview.items.first().provenance)

        val plainNote = ShareIntentResourceExtractor.parseSharedTextPayload(
            sharedText = "Remember to structure retrieval prompts by concept rather than page number.",
            sharedSubject = "Study Heuristic",
            state = AppState()
        )!!
        assertTrue(plainNote.hasAnyValid)
        assertEquals(CuratedResourceKinds.RESEARCH_NOTE, plainNote.items.first().kind)
        assertEquals("Study Heuristic", plainNote.items.first().title)
    }
}
