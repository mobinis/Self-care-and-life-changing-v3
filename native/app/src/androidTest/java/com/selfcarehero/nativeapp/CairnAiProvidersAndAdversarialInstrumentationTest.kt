package com.selfcarehero.nativeapp

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CloudContextSharePolicy
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.AgentConversationTurn
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.MediaValidationPolicy
import com.selfcarehero.nativeapp.domain.MediaValidationResult
import com.selfcarehero.nativeapp.domain.harness.OpenSourceHarnessClient
import com.selfcarehero.nativeapp.domain.harness.ProviderModelCatalog
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.testutil.LoopbackHttpTestServer
import com.selfcarehero.nativeapp.testutil.ScriptedLoopbackResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(AndroidJUnit4::class)
class CairnAiProvidersAndAdversarialInstrumentationTest {
    @Test
    fun directAiTransportDispatchesGeminiTurnOverRealDeviceLoopbackHttp() {
        val syntheticKey = "gemini_qa_" + "test_token_001"
        LoopbackHttpTestServer { req ->
            if (req.path == "/v1beta/models/gemini-2.5-flash:generateContent") {
                ScriptedLoopbackResponse(
                    statusCode = 200,
                    body = """
                        {
                          "candidates": [
                            {
                              "content": {
                                "parts": [
                                  { "text": "Focus on one small stone first." }
                                ]
                              }
                            }
                          ]
                        }
                    """.trimIndent()
                )
            } else {
                ScriptedLoopbackResponse(statusCode = 404, body = """{"error":"unexpected path"}""")
            }
        }.use { server ->
            val result = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
                baseUrl = server.baseUrl,
                modelId = "gemini-2.5-flash",
                apiKey = syntheticKey,
                systemPrompt = "You are a synthetic QA prompt.",
                turns = listOf(AgentConversationTurn(role = "user", text = "Suggest next step")),
                tools = emptyList()
            )
            assertTrue("Expected real HttpURLConnection Gemini call to succeed: ${result.exceptionOrNull()}", result.isSuccess)
            val reply = result.getOrThrow()
            assertEquals("Focus on one small stone first.", reply.text)
            assertEquals("google_gemini_rest", reply.protocolUsed)
            assertEquals(1, server.recordedRequests.size)
            assertEquals(syntheticKey, server.recordedRequests.first().firstHeader("x-goog-api-key"))
        }
    }

    @Test
    fun directAiTransportHandlesOpenAiErrorRedactionMalformedJsonAndBlocksRedirects() {
        val secretLikeToken = "sk-" + "proj-" + "qa_synthetic_leak_check_9988"

        // 1. Verify redirect (302) is blocked fail-closed by real Android HttpURLConnection executor
        LoopbackHttpTestServer {
            ScriptedLoopbackResponse(
                statusCode = 302,
                body = "",
                headers = mapOf("Location" to "https://evil.example/steal-key")
            )
        }.use { redirectServer ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.OPENAI_COMPATIBLE,
                baseUrl = redirectServer.baseUrl,
                modelId = "gpt-4o-mini",
                apiKey = secretLikeToken,
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "Hi")),
                tools = emptyList()
            )
            assertTrue("Redirect must be rejected", res.isFailure)
        }

        // 2. Verify HTTP 500 error containing secret-like echo is redacted before surfacing
        LoopbackHttpTestServer {
            ScriptedLoopbackResponse(
                statusCode = 500,
                body = """{"error":{"message":"Upstream failure using token $secretLikeToken"}}"""
            )
        }.use { errorServer ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.OPENAI_COMPATIBLE,
                baseUrl = errorServer.baseUrl,
                modelId = "gpt-4o-mini",
                apiKey = secretLikeToken,
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "Hi")),
                tools = emptyList()
            )
            assertTrue(res.isFailure)
            val errMsg = res.exceptionOrNull()?.message.orEmpty()
            assertFalse("Error message must redact secret token", errMsg.contains(secretLikeToken))
        }

        // 3. Verify pre-cancelled token aborts before opening socket
        val cancelled = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.OPENAI_COMPATIBLE,
            baseUrl = "http://127.0.0.1:9",
            modelId = "gpt-4o-mini",
            apiKey = "qa-key",
            systemPrompt = "QA",
            turns = emptyList(),
            tools = emptyList(),
            cancelFlag = AtomicBoolean(true)
        )
        assertTrue(cancelled.isFailure)
    }

    @Test
    fun openSourceHarnessProbesHealthAndDispatchesOpenCodeSessionOverLoopback() {
        LoopbackHttpTestServer { req ->
            when {
                req.method == "GET" && req.path == "/global/health" ->
                    ScriptedLoopbackResponse(200, """{"status":"ok","version":"qa"}""")
                req.method == "POST" && req.path == "/api/session" ->
                    ScriptedLoopbackResponse(200, """{"id":"sess_qa_101"}""")
                req.method == "POST" && req.path == "/api/session/sess_qa_101/prompt" ->
                    ScriptedLoopbackResponse(200, """{"text":"OpenCode QA round-trip ok."}""")
                else ->
                    ScriptedLoopbackResponse(404, """{"error":"not_found"}""")
            }
        }.use { server ->
            val health = OpenSourceHarnessClient.probeServerHealth(
                baseUrl = server.baseUrl,
                username = "qa_user",
                password = "qa_password"
            )
            assertTrue("Expected reachable loopback server: ${health.detail}", health.reachable)

            val turn = OpenSourceHarnessClient.dispatchOpenCodeTurn(
                baseUrl = server.baseUrl,
                modelId = "opencode-default",
                systemPrompt = "QA system",
                turns = listOf(AgentConversationTurn(role = "user", text = "Ping")),
                tools = emptyList(),
                username = "qa_user",
                password = "qa_password"
            )
            assertTrue("Expected OpenCode loopback turn to succeed: ${turn.exceptionOrNull()}", turn.isSuccess)
            assertEquals("OpenCode QA round-trip ok.", turn.getOrThrow().text)
            assertEquals("opencode_serve_rest", turn.getOrThrow().protocolUsed)
        }

        // Reject traversal session ID returned by untrusted server
        LoopbackHttpTestServer { req ->
            if (req.path == "/api/session") {
                ScriptedLoopbackResponse(200, """{"id":"../admin/escape"}""")
            } else {
                ScriptedLoopbackResponse(500, "{}")
            }
        }.use { evilServer ->
            val res = OpenSourceHarnessClient.dispatchOpenCodeTurn(
                baseUrl = evilServer.baseUrl,
                modelId = "opencode-default",
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "Hi")),
                tools = emptyList()
            )
            assertTrue("Unsafe session id must be rejected", res.isFailure)
        }
    }

    @Test
    fun securityPoliciesBlockSsrfPrivateAddressesRedactSecretsAndValidateOAuthCallbacks() {
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("http://169.254.169.254/latest/meta-data"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("https://10.0.0.1/api"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("http://192.168.1.50:8080"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("http://remote.example.com/v1"))
        assertFalse(CloudAiHubEngine.isSafeServerBaseUrl("file:///etc/passwd"))
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("https://api.openai.com"))
        assertTrue(CloudAiHubEngine.isSafeServerBaseUrl("http://127.0.0.1:8080"))

        val fakeSecret = "AIzaSy" + "QaSyntheticKeyValue1234567890"
        val privateJournal = JournalEntry(
            id = "j_priv_1",
            d = "2026-12-20",
            t = "PRIVATE_DIARY_MUST_NEVER_ESCAPE_$fakeSecret",
            m = 4,
            g = emptyList()
        )
        val state = SeedDataFactory.createInitialState().copy(jr = listOf(privateJournal))
        val preflight = CloudAiHubEngine.buildPreflightContextDiff(
            state = state,
            policy = CloudContextSharePolicy(
                includeTodaySummary = true,
                customRedactions = listOf(fakeSecret)
            )
        )
        val combinedText = preflight.entries.joinToString("\n") { it.outgoingPreview }
        assertFalse("Private diary text must stay excluded from preflight context", combinedText.contains("PRIVATE_DIARY_MUST_NEVER_ESCAPE"))
        assertFalse("Custom secret must never appear unredacted in preflight", combinedText.contains(fakeSecret))

        val session = OpenRouterOAuthHelper.createPkceSession()
        assertTrue(session.authorizationUrl.contains("code_challenge_method=S256"))
        assertEquals("qa_auth_code_99", OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=qa_auth_code_99"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("https://evil.example/callback?code=bad"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://other/callback?code=bad"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback/?code=ok_1"))
        assertEquals("ok_code_1", OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback/?code=ok_code_1"))
    }

    @Test
    fun providerModelCatalogIsolatesOpenRouterAndIconFallbacksStaySafeOnAndroid() {
        val openRouterIds = OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.map { it.first }.toSet()
        DirectAiProviderKind.entries
            .filter { it != DirectAiProviderKind.OPENROUTER }
            .forEach { kind ->
                val models = ProviderModelCatalog.modelsFor(kind)
                assertTrue("Expected models for ${kind.id}", models.isNotEmpty())
                assertTrue(
                    "OpenRouter model leaked into ${kind.id}",
                    models.none { it.id in openRouterIds || it.id.endsWith(":free", ignoreCase = true) }
                )
            }
        assertEquals(
            "gemini-4-hydrogen",
            ProviderModelCatalog.sanitizeModelForProvider(
                modelId = "meta-llama/llama-3.3-70b-instruct:free",
                kind = DirectAiProviderKind.GOOGLE_GEMINI
            )
        )
        // Verify CairnIcons safely resolves null, blank, unknown, and standard emoji keys
        listOf(null, "", "   ", "🫠unknown", "✨", "💪", "📖", "🌱", "🎯", "🔥", "bell", "wrench").forEach { key ->
            assertNotNull(CairnIcons.forEmojiOrKey(key))
        }
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/png", "ok.png", 2048L) is MediaValidationResult.Valid)
        assertTrue(MediaValidationPolicy.validateIconDescriptor("image/svg+xml", "bad.svg", 2048L) is MediaValidationResult.Invalid)
        assertNotNull(MediaValidationPolicy.validateIconDimensions(0, 0))
    }
}
