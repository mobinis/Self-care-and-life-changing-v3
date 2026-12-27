package com.selfcarehero.nativeapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.selfcarehero.nativeapp.domain.AiGatewayEngine
import com.selfcarehero.nativeapp.domain.AiGatewayErrorCategory
import com.selfcarehero.nativeapp.domain.AiGatewayParseResult
import com.selfcarehero.nativeapp.domain.AiGatewayTransport
import com.selfcarehero.nativeapp.domain.AiGatewayTransportRequest
import com.selfcarehero.nativeapp.domain.AiGatewayTransportResult
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.testutil.android.LocalLoopbackHttpServer
import com.selfcarehero.nativeapp.testutil.android.ScriptedHttpResponse
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CairnAiGatewayPermissionAndTransportInstrumentationTest {

    @Test
    fun gatewayStartsDisabledAndDoesNotIncludeJournalByDefault() {
        val state = AppState(jr = listOf(JournalEntry(id = "jr_private", d = "2026-12-27", t = "Private note")))
        val config = AiGatewayEngine.defaultConfig()
        val payload = AiGatewayEngine.buildScopedPayload(state, config, "ReflectionAssistance", "Help me reflect")
        assertFalse(config.enabled)
        assertTrue(payload.includedIds.isEmpty())
        assertFalse(payload.dataToBeSentPreview.contains("Private note"))
    }

    @Test
    fun taskAndScopeDenialNeverInvokesTransport() {
        var invoked = false
        val result = AiGatewayEngine.requestAssistance(
            state = AppState(),
            config = AiGatewayEngine.defaultConfig(),
            taskId = "TutorExplanation",
            userPrompt = "Explain this",
            transport = { _, _ ->
                invoked = true
                AiGatewayTransportResult.Success("{}", 1, "fixture", "model")
            }
        )
        assertTrue(result is com.selfcarehero.nativeapp.domain.AiGatewayOutcome.Failure)
        assertFalse(invoked)
    }

    @Test
    fun revokedRecordConsentBlocksPreviouslyPreparedJournalPayload() {
        val state = AppState(jr = listOf(JournalEntry(id = "jr_one", d = "2026-12-27", t = "Consent scoped reflection")))
        var config = AiGatewayEngine.withTaskPermission(AiGatewayEngine.defaultConfig(), "ReflectionAssistance", true)
        config = AiGatewayEngine.withScopePermission(config, "journal", true)
        config = AiGatewayEngine.withRecordConsent(config, "journal:jr_one", true)
        val payload = AiGatewayEngine.buildScopedPayload(state, config, "ReflectionAssistance", "Reflect", setOf("journal:jr_one"))
        assertEquals(listOf("journal:jr_one"), payload.includedIds)
        val revoked = AiGatewayEngine.withRecordConsent(config, "journal:jr_one", false).copy(enabled = true, credential = "key")
        assertFalse(AiGatewayEngine.canSendPayload(revoked, payload).allowed)
    }

    @Test
    fun loopbackGeminiTransportSendsApiKeyOnlyAsHeader() {
        LocalLoopbackHttpServer {
            ScriptedHttpResponse(
                body = """{"candidates":[{"content":{"parts":[{"text":"{\\"title\\":\\"Small step\\",\\"summary\\":\\"Practice once.\\",\\"prompt\\":\\"What is the next step?\\",\\"answer\\":\\"Practice once.\\",\\"confidence\\":0.6}"}]}}]}"""
            )
        }.use { server ->
            val result = AiGatewayTransport.dispatch(
                AiGatewayTransportRequest("google_gemini", "google_gemini", server.baseUrl, "gemini-2.5-flash", "instrumentation-fixture-key", "system", "user", 5),
                AtomicBoolean(false)
            )
            assertTrue(result is AiGatewayTransportResult.Success)
            val wire = server.recordedRequests.single()
            assertEquals("/v1beta/models/gemini-2.5-flash:generateContent", wire.path)
            assertTrue(wire.headers.keys.any { it.equals("x-goog-api-key", true) })
            assertFalse(wire.body.contains("instrumentation-fixture-key"))
            assertFalse(wire.path.contains("instrumentation-fixture-key"))
        }
    }

    @Test
    fun transportClassifiesInvalidKeyAndCanceledRequestWithoutLeakingCredential() {
        LocalLoopbackHttpServer {
            ScriptedHttpResponse(statusCode = 401, body = """{"error":{"message":"invalid key"}}""")
        }.use { server ->
            val result = AiGatewayTransport.dispatch(
                AiGatewayTransportRequest("openai_compatible", "openai_compatible", server.baseUrl, "gpt-fixture", "instrumentation-secret", "system", "user", 5),
                AtomicBoolean(false)
            ) as AiGatewayTransportResult.Failure
            assertEquals(AiGatewayErrorCategory.INVALID_KEY, result.category)
            assertFalse(result.safeMessage.contains("instrumentation-secret"))
        }
        val canceled = AiGatewayTransport.dispatch(
            AiGatewayTransportRequest("google_gemini", "google_gemini", "http://127.0.0.1:9", "gemini-2.5-flash", "key", "system", "user", 5),
            AtomicBoolean(true)
        ) as AiGatewayTransportResult.Failure
        assertEquals(AiGatewayErrorCategory.CANCELLED, canceled.category)
    }

    @Test
    fun proposalIsLabeledAsDraftAndExternalSourcesAreMarkedUnverified() {
        val parsed = AiGatewayEngine.parseDraftJson(
            "ResearchWithSources",
            """{"title":"Research","summary":"Verify claims.","sources":["https://example.org/source"],"confidence":0.2}""",
            listOf("User Input")
        ) as AiGatewayParseResult.Valid
        assertTrue(parsed.proposal.provenance.contains("AI-Generated Draft"))
        assertTrue(parsed.proposal.requiresVerification)
        assertTrue(parsed.proposal.uncertaintyLabel.contains("uncertainty", ignoreCase = true))
        assertTrue(parsed.proposal.citations.any { it.startsWith("Unverified external link:") })
        assertFalse(parsed.proposal.actionKind in AiGatewayEngine.APPLICABLE_ACTION_KINDS)
    }
}
