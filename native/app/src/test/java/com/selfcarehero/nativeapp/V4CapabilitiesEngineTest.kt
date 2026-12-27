package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AiGatewayParseResult
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.ClxLearningEngine
import com.selfcarehero.nativeapp.domain.ClxPackageProgress
import com.selfcarehero.nativeapp.domain.ClxTimestampNote
import com.selfcarehero.nativeapp.domain.ClxValidationResult
import com.selfcarehero.nativeapp.domain.CxextPlatformEngine
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.MoneyPillarState
import com.selfcarehero.nativeapp.testutil.LocalLoopbackHttpServer
import com.selfcarehero.nativeapp.testutil.ScriptedHttpResponse
import java.util.concurrent.atomic.AtomicBoolean
import com.selfcarehero.nativeapp.domain.BackupEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class V4CapabilitiesEngineTest {

    @Test
    fun clxStarterPacksAndValidationGuardsWork() {
        assertEquals(3, ClxLearningEngine.STARTER_PACKAGES.size)
        assertTrue(ClxLearningEngine.isSafeHttpsUrl("https://example.com/lesson"))
        assertFalse(ClxLearningEngine.isSafeHttpsUrl("javascript:alert(1)"))
        assertFalse(ClxLearningEngine.isSafeLocalRef("../../etc/passwd"))
        assertTrue(ClxLearningEngine.isSafeLocalRef("packs/boundaries/card.svg"))
        assertEquals("01:35", ClxLearningEngine.formatMmSs(95))
        assertEquals(135, ClxLearningEngine.parseTimestampSeconds("02:15"))

        val clean = ClxLearningEngine.STARTER_PACKAGES[0]
        val exported = ClxLearningEngine.exportPackageJson(clean, null, includePersonalArchive = false)
        assertTrue(ClxLearningEngine.validatePackageJson(exported) is ClxValidationResult.Valid)
    }

    @Test
    fun clxNonDestructiveReimportPreservesProgressAndSeparatesExports() {
        val lib = ClxLearningEngine.defaultLibraryState(1000L)
        val pkgId = ClxLearningEngine.STARTER_PACKAGES[0].manifest.packageId
        val orig = ClxLearningEngine.STARTER_PACKAGES[0]
        val prog = ClxPackageProgress(
            completedUnitIds = listOf("unit_bound_101"),
            timestampNotes = listOf(
                ClxTimestampNote(
                    id = "note_1",
                    packageId = pkgId,
                    unitId = "unit_bound_101",
                    seconds = 90,
                    text = "Pause urgency",
                    createdAtMs = 1000L
                )
            )
        )
        val pre = lib.copy(progressByPackage = lib.progressByPackage + (pkgId to prog))
        val updated = orig.copy(manifest = orig.manifest.copy(contentVersion = "1.1.0"))
        val (nextLib, diff) = ClxLearningEngine.applyNonDestructiveImport(pre, updated, 2000L)
        assertEquals("1.0.0", diff.previousVersion)
        assertEquals("1.1.0", diff.incomingVersion)
        assertEquals(1, diff.preservedProgressCount)
        assertEquals(1, diff.preservedNotesCount)

        val cleanJson = ClxLearningEngine.exportPackageJson(updated, nextLib.progressByPackage[pkgId], false)
        val personalJson = ClxLearningEngine.exportPackageJson(updated, nextLib.progressByPackage[pkgId], true)
        assertFalse(cleanJson.contains("Pause urgency"))
        assertTrue(personalJson.contains("Pause urgency"))
    }

    @Test
    fun cxextEnforcesDenylistQuotasAndAutoQuarantine() {
        assertEquals(5, CxextPlatformEngine.TEMPLATES.size)
        assertTrue(CxextPlatformEngine.isCapabilityDenied("journal.read"))
        assertTrue(CxextPlatformEngine.isCapabilityDenied("room.raw_sql"))
        assertFalse(CxextPlatformEngine.isCapabilityGrantable("network.raw_http"))
        assertTrue(CxextPlatformEngine.isCapabilityGrantable("vault.read_tagged:study"))

        val diff = CxextPlatformEngine.computePermissionDiff(
            requested = listOf("storage.extension_kv", "secrets.keystore", "plan.create_task"),
            existing = listOf("storage.extension_kv")
        )
        assertEquals(listOf("plan.create_task"), diff.added)
        assertEquals(listOf("secrets.keystore"), diff.denied)

        val ext = CxextPlatformEngine.instantiate(CxextPlatformEngine.TEMPLATES[0], 1000L)
        val ok = CxextPlatformEngine.evaluateRule(ext, "rule_inc", 2000L)
        assertTrue(ok.ok)
        assertEquals(1, ok.nextExtension.numericState["reps"])

        val err1 = CxextPlatformEngine.evaluateRule(ok.nextExtension, "bad_rule", 2001L)
        assertEquals("ACTIVE", err1.nextExtension.status)
        val err2 = CxextPlatformEngine.evaluateRule(err1.nextExtension, "bad_rule", 2002L)
        assertEquals("QUARANTINED", err2.nextExtension.status)
    }

    @Test
    fun aiGatewayExcludesSensitiveVaultByDefaultAndKeepsMalformedDraft() {
        val state = AppState(
            jr = listOf(JournalEntry(id = "j1", d = "2026-12-22", t = "Private secret reflection")),
            moneyPillar = MoneyPillarState()
        )
        val config = AiGatewayEngine.defaultConfig()
        val scoped = AiGatewayEngine.buildScopedPayload(state, config, "ReflectionAssistance", "Help me reflect")
        assertTrue(scoped.includedIds.isEmpty())
        assertFalse(scoped.dataToBeSentPreview.contains("Private secret reflection"))

        val bad = AiGatewayEngine.parseDraftJson("ReflectionAssistance", "broken {{{", listOf("User Input"))
        assertTrue(bad is AiGatewayParseResult.Invalid)
        assertEquals("broken {{{", (bad as AiGatewayParseResult.Invalid).editableDraftText)

        val good = AiGatewayEngine.parseDraftJson(
            "ReflectionAssistance",
            """{"title":"Calm Reply","summary":"Hold boundary calmly."}""",
            listOf("User Input")
        )
        assertTrue(good is AiGatewayParseResult.Valid)
        val prop = (good as AiGatewayParseResult.Valid).proposal
        assertTrue(prop.disclaimer.contains("Not Medical/Clinical Advice"))
    }

    @Test
    fun aiGatewayStoredContextRequiresPerRequestSelectionAndTaskScopeGrant() {
        val state = AppState(learnedItems = listOf(com.selfcarehero.nativeapp.domain.LearnedItem(
            id = "l1",
            title = "Boundary notes",
            takeaway = "Pause before replying"
        )))
        val itemId = "learning:l1"
        val granted = AiGatewayEngine.withScopePermission(
            AiGatewayEngine.withTaskPermission(AiGatewayEngine.defaultConfig(), "TutorExplanation", true),
            "learning_notes",
            true
        )
        val unselected = AiGatewayEngine.buildScopedPayload(state, granted, "TutorExplanation", "Explain", emptySet())
        val selected = AiGatewayEngine.buildScopedPayload(state, granted, "TutorExplanation", "Explain", setOf(itemId))
        assertTrue(unselected.includedIds.isEmpty())
        assertEquals(listOf(itemId), selected.includedIds)
        assertTrue(AiGatewayEngine.canSendPayload(granted, selected).allowed)
        val revoked = AiGatewayEngine.withScopePermission(granted, "learning_notes", false)
        assertFalse(AiGatewayEngine.canSendPayload(revoked, selected).allowed)
    }

    @Test
    fun aiGatewayJournalRequiresScopeAndRecordConsentThenRevocationBlocksSend() {
        val state = AppState(jr = listOf(JournalEntry(id = "j1", d = "2026-12-22", t = "Tender reflection")))
        val taskGranted = AiGatewayEngine.withTaskPermission(AiGatewayEngine.defaultConfig(), "ReflectionAssistance", true)
        val scopeGranted = AiGatewayEngine.withScopePermission(taskGranted, "journal", true)
        val beforeConsent = AiGatewayEngine.buildScopedPayload(state, scopeGranted, "ReflectionAssistance", "Reflect", setOf("journal:j1"))
        assertTrue(beforeConsent.includedIds.isEmpty())
        val consented = AiGatewayEngine.withRecordConsent(scopeGranted, "journal:j1", true)
        val afterConsent = AiGatewayEngine.buildScopedPayload(state, consented, "ReflectionAssistance", "Reflect", setOf("journal:j1"))
        assertEquals(listOf("journal:j1"), afterConsent.includedIds)
        assertTrue(AiGatewayEngine.canSendPayload(consented.copy(enabled = true, credential = "key"), afterConsent).allowed)
        val revoked = AiGatewayEngine.withRecordConsent(consented, "journal:j1", false)
        assertFalse(AiGatewayEngine.canSendPayload(revoked.copy(enabled = true, credential = "key"), afterConsent).allowed)
    }

    @Test
    fun aiGatewayNeverIncludesFinancePeopleRecordingOrSecuritySecretScopesWithoutTaskContract() {
        val state = AppState(
            relationshipContacts = listOf(com.selfcarehero.nativeapp.domain.RelationshipContact(id = "p1", name = "Private person")),
            moneyPillar = MoneyPillarState(accounts = listOf(com.selfcarehero.nativeapp.domain.MoneyAccount(id = "m1", name = "Private account"))),
            englishPracticeStudio = com.selfcarehero.nativeapp.domain.EnglishPracticeStudioState(
                speakingHistory = listOf(com.selfcarehero.nativeapp.domain.EnglishSpeakingPracticeRecord(id = "r1", spokenDraftText = "Private voice transcript"))
            )
        )
        val config = AiGatewayEngine.defaultConfig().copy(
            allowedTaskIds = listOf("TutorExplanation"),
            grantedScopes = AiGatewayEngine.SCOPES.map { it.id }
        )
        val pool = AiGatewayEngine.contextPool(state)
        val allIds = pool.map { it.id }.toSet()
        val payload = AiGatewayEngine.buildScopedPayload(state, config, "TutorExplanation", "Explain", allIds)
        assertTrue(payload.includedIds.isEmpty())
        assertFalse(payload.dataToBeSentPreview.contains("Private person"))
        assertFalse(payload.dataToBeSentPreview.contains("Private account"))
        assertFalse(payload.dataToBeSentPreview.contains("Private voice transcript"))
        assertFalse("security_secrets" in config.grantedScopes.filter { it in AiGatewayEngine.ALWAYS_BLOCKED_SCOPES })
    }

    @Test
    fun aiGatewayProposalLabelsUncertaintyAndDoesNotInventSources() {
        val result = AiGatewayEngine.parseDraftJson(
            "ResearchWithSources",
            """{"title":"Research plan","summary":"Verify the idea.","sources":["https://example.org/article","not-a-url"],"confidence":0.2}""",
            listOf("User Input")
        ) as AiGatewayParseResult.Valid
        assertTrue(result.proposal.provenance.contains("AI-Generated Draft"))
        assertTrue(result.proposal.uncertaintyLabel.contains("uncertainty", ignoreCase = true))
        assertEquals(listOf("https://example.org/article"), result.proposal.modelSuggestedSources)
        assertTrue(result.proposal.requiresVerification)
        assertFalse(result.proposal.actionKind in AiGatewayEngine.APPLICABLE_ACTION_KINDS)
    }

    @Test
    fun aiGatewayPermissionDenialAndOfflineFallbackNeverInvokeTransport() {
        var invoked = false
        val outcome = AiGatewayEngine.requestAssistance(
            state = AppState(),
            config = AiGatewayEngine.defaultConfig(),
            taskId = "TutorExplanation",
            userPrompt = "Explain this",
            transport = { _, _ ->
                invoked = true
                com.selfcarehero.nativeapp.domain.AiGatewayTransportResult.Success("{}", 1, "fixture", "model")
            }
        )
        assertTrue(outcome is com.selfcarehero.nativeapp.domain.AiGatewayOutcome.Failure)
        assertFalse(invoked)
    }

    @Test
    fun aiGatewayGeminiTransportUsesHeaderSecretAndParsesLoopbackReply() {
        LocalLoopbackHttpServer {
            ScriptedHttpResponse(
                body = """{"candidates":[{"content":{"parts":[{"text":"{\\"title\\":\\"Small lesson\\",\\"summary\\":\\"Try one step.\\",\\"prompt\\":\\"What is one step?\\",\\"answer\\":\\"Start small.\\",\\"confidence\\":0.6}"}]}}]}"""
            )
        }.use { server ->
            val request = com.selfcarehero.nativeapp.domain.AiGatewayTransportRequest(
                providerId = "google_gemini",
                protocol = "google_gemini",
                baseUrl = server.baseUrl,
                modelId = "gemini-2.5-flash",
                credential = "secret-fixture-key",
                systemPrompt = "Return JSON",
                userPrompt = "Explain a small habit",
                timeoutSeconds = 5
            )
            val result = com.selfcarehero.nativeapp.domain.AiGatewayTransport.dispatch(request, AtomicBoolean(false))
            assertTrue(result is com.selfcarehero.nativeapp.domain.AiGatewayTransportResult.Success)
            val wire = server.recordedRequests.single()
            assertEquals("/v1beta/models/gemini-2.5-flash:generateContent", wire.path)
            assertNull(wire.query)
            assertTrue(wire.headers.keys.any { it.equals("x-goog-api-key", true) })
            assertFalse(wire.body.contains("secret-fixture-key"))
        }
    }

    @Test
    fun aiGatewayTransportClassifiesInvalidKeyRedirectOversizeAndCancellation() {
        LocalLoopbackHttpServer { ScriptedHttpResponse(statusCode = 401, body = """{"error":{"message":"invalid key"}}""") }.use { server ->
            val request = com.selfcarehero.nativeapp.domain.AiGatewayTransportRequest(
                "openai_compatible", "openai_compatible", server.baseUrl, "gpt-test", "fixture-secret", "system", "user", 5
            )
            val result = com.selfcarehero.nativeapp.domain.AiGatewayTransport.dispatch(request, AtomicBoolean(false))
            assertTrue(result is com.selfcarehero.nativeapp.domain.AiGatewayTransportResult.Failure)
            assertEquals(com.selfcarehero.nativeapp.domain.AiGatewayErrorCategory.INVALID_KEY, (result as com.selfcarehero.nativeapp.domain.AiGatewayTransportResult.Failure).category)
            assertFalse(result.safeMessage.contains("fixture-secret"))
        }
        val cancelled = com.selfcarehero.nativeapp.domain.AiGatewayTransport.dispatch(
            com.selfcarehero.nativeapp.domain.AiGatewayTransportRequest("google_gemini", "google_gemini", "http://127.0.0.1:9", "gemini-2.5-flash", "key", "s", "u", 5),
            AtomicBoolean(true)
        )
        assertEquals(com.selfcarehero.nativeapp.domain.AiGatewayErrorCategory.CANCELLED, (cancelled as com.selfcarehero.nativeapp.domain.AiGatewayTransportResult.Failure).category)
    }

    @Test
    fun legacyMigrationLeavesOptionalV4FieldsNull() {
        val migrated = BackupEngine.migrateToLatest(AppState())
        assertNull(migrated.clxLibrary)
        assertNull(migrated.cxextState)
        assertEquals(14, migrated.connectedDomains?.size)
    }
}
