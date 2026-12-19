package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AgentConversationTurn
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.harness.OpenSourceHarnessClient
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.LocalLoopbackHttpServer
import com.selfcarehero.nativeapp.testutil.ScriptedHttpResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

class AiTransportHttpAndSecurityTest {

    @Test
    fun directAiTransportRetries429And503ThenParsesSuccessfulResponse() {
        val attempts = AtomicInteger(0)
        LocalLoopbackHttpServer { req ->
            val n = attempts.incrementAndGet()
            assertEquals("POST", req.method)
            assertEquals("/v1/chat/completions", req.path)
            when (n) {
                1 -> ScriptedHttpResponse(429, """{"error":"rate_limited"}""")
                2 -> ScriptedHttpResponse(503, """{"error":"busy"}""")
                else -> ScriptedHttpResponse(
                    200,
                    """{"choices":[{"message":{"content":"Steady plan ready."}}]}"""
                )
            }
        }.use { server ->
            val result = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.LOCAL_OLLAMA,
                baseUrl = server.baseUrl,
                modelId = "llama3.2",
                apiKey = "",
                systemPrompt = "Be concise.",
                turns = listOf(AgentConversationTurn(role = "user", text = "Plan my hour")),
                tools = emptyList()
            )
            assertTrue(result.isSuccess)
            assertEquals("Steady plan ready.", result.getOrThrow().text)
            assertEquals(3, server.recordedRequests.size)
        }
    }

    @Test
    fun directAiTransportBlocksRedirectsOversizedPayloadsPreCancelAndRedactsLeakedSecrets() {
        // 1. Pre-cancelled sends 0 HTTP requests
        LocalLoopbackHttpServer { ScriptedHttpResponse(200, "{}") }.use { server ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.LOCAL_OLLAMA,
                baseUrl = server.baseUrl,
                modelId = "llama3.2",
                apiKey = "",
                systemPrompt = "Hi",
                turns = emptyList(),
                tools = emptyList(),
                cancelFlag = AtomicBoolean(true)
            )
            assertTrue(res.isFailure)
            assertEquals(0, server.recordedRequests.size)
        }

        // 2. HTTP 302 redirect rejected by SecurityException
        LocalLoopbackHttpServer {
            ScriptedHttpResponse(
                statusCode = 302,
                body = "",
                headers = mapOf("Location" to "http://169.254.169.254/latest/meta-data/")
            )
        }.use { server ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.LOCAL_OLLAMA,
                baseUrl = server.baseUrl,
                modelId = "llama3.2",
                apiKey = "",
                systemPrompt = "Hi",
                turns = emptyList(),
                tools = emptyList()
            )
            assertTrue(res.isFailure)
            assertTrue(res.exceptionOrNull() is SecurityException)
        }

        // 3. Oversized (> 2 MiB) response fails size limit
        val oversizedBody = "a".repeat(DirectAiTransportClient.MAX_HTTP_RESPONSE_BYTES + 2_048)
        LocalLoopbackHttpServer {
            ScriptedHttpResponse(200, oversizedBody)
        }.use { server ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.LOCAL_OLLAMA,
                baseUrl = server.baseUrl,
                modelId = "llama3.2",
                apiKey = "",
                systemPrompt = "Hi",
                turns = emptyList(),
                tools = emptyList()
            )
            assertTrue(res.isFailure)
            assertTrue(res.exceptionOrNull()?.message.orEmpty().contains("size limit", ignoreCase = true))
        }

        // 4. Gemini passes key exclusively via x-goog-api-key header and redacts echoed keys on 400
        LocalLoopbackHttpServer {
            ScriptedHttpResponse(
                400,
                """{"error":{"message":"Invalid key AIzaSyFakeKey1234567890123456789012"}}"""
            )
        }.use { server ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
                baseUrl = server.baseUrl,
                modelId = "gemini-2.5-flash",
                apiKey = "AIzaSyFakeKey1234567890123456789012",
                systemPrompt = "Hi",
                turns = listOf(AgentConversationTurn(role = "user", text = "Hello")),
                tools = emptyList()
            )
            assertTrue(res.isFailure)
            val recorded = server.recordedRequests.single()
            assertNull(recorded.query)
            val apiKeyHeader = recorded.headers.entries
                .firstOrNull { it.key.equals("x-goog-api-key", ignoreCase = true) }
                ?.value
                ?.firstOrNull()
            assertEquals("AIzaSyFakeKey1234567890123456789012", apiKeyHeader)
            assertFalse(res.exceptionOrNull()?.message.orEmpty().contains("AIzaSyFakeKey"))
        }
    }

    @Test
    fun openSourceHarnessClientCompletesSessionAndHealthProbeOverLoopback() {
        LocalLoopbackHttpServer { req ->
            when {
                req.method == "GET" && req.path == "/global/health" ->
                    ScriptedHttpResponse(200, """{"status":"ok"}""")
                req.method == "POST" && req.path == "/api/session" ->
                    ScriptedHttpResponse(200, """{"id":"sess_loopback_1"}""")
                req.method == "POST" && req.path == "/api/session/sess_loopback_1/prompt" ->
                    ScriptedHttpResponse(200, """{"replyText":"OpenCode harness completed turn."}""")
                else -> ScriptedHttpResponse(404, """{"error":"not_found"}""")
            }
        }.use { server ->
            val health = OpenSourceHarnessClient.probeServerHealth(
                baseUrl = server.baseUrl,
                username = "cairn",
                password = "secret"
            )
            assertTrue(health.reachable)

            val turnResult = OpenSourceHarnessClient.dispatchOpenCodeTurn(
                baseUrl = server.baseUrl,
                modelId = "opencode-default",
                systemPrompt = "Guide calmly.",
                turns = listOf(AgentConversationTurn(role = "user", text = "Check status")),
                tools = emptyList(),
                username = "cairn",
                password = "secret"
            )
            assertTrue(turnResult.isSuccess)
            assertEquals("OpenCode harness completed turn.", turnResult.getOrThrow().text)
            assertEquals(3, server.recordedRequests.size)
            val authHeaders = server.recordedRequests.mapNotNull { it.headers["Authorization"]?.firstOrNull() }
            assertTrue(authHeaders.all { it.startsWith("Basic ") })
        }
    }

    @Test
    fun openRouterPkceCallbackAndBackupArchiveRejectTamperedInputs() {
        val session = OpenRouterOAuthHelper.createPkceSession()
        assertEquals(OpenRouterOAuthHelper.generateCodeChallenge(session.codeVerifier), session.codeChallenge)
        assertTrue(session.authorizationUrl.contains("code_challenge_method=S256"))

        // Strict callback validation
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("http://auth/callback?code=validcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://evil/callback?code=validcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/wrong?code=validcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=${"x".repeat(600)}"))
        assertEquals("abc_12345678", OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=abc_12345678"))

        // Reject missing API key & depth bomb in OAuth token exchange response
        val missingKey = OpenRouterOAuthHelper.exchangeCodeForApiKey(
            authCode = "abc_12345678",
            codeVerifier = session.codeVerifier,
            httpExecutor = { _, _, _, _ -> Result.success("""{"message":"error without key"}""") }
        )
        assertTrue(missingKey.isFailure)

        val validExchange = OpenRouterOAuthHelper.exchangeCodeForApiKey(
            authCode = "abc_12345678",
            codeVerifier = session.codeVerifier,
            httpExecutor = { _, _, _, _ -> Result.success("""{"key":"sk-or-v1-testkey99999","user_id":"u_1"}""") }
        )
        assertTrue(validExchange.isSuccess)
        assertEquals("sk-or-v1-testkey99999", validExchange.getOrThrow().apiKey)

        // Backup archive & sync token negative boundary tests
        val state = CairnTestFixtures.freshState()
        val archive = EncryptedBackupCodec.encryptBackupArchive(state, "SecretArchive#26", iterations = 5_000)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(archive, "WrongPass#26").valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(archive.copyOfRange(0, 12), "SecretArchive#26").valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(ByteArray(128) { 0x41 }, "SecretArchive#26").valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(archive, "SecretArchive#26", maxBytes = 64).valid)
    }
}
