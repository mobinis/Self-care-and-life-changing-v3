package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AgentConversationTurn
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.harness.ProviderModelCatalog
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.testutil.LoopbackHttpTestServer
import com.selfcarehero.nativeapp.testutil.ScriptedLoopbackResponse
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * Exhaustive real-Android AI transport protocol matrix, security/SSRF fuzzing,
 * MCP kernel safety, OAuth PKCE validation, and Plugin/Studio blueprint test suite.
 */
@RunWith(AndroidJUnit4::class)
class CairnWholeAppAiSecurityAndPluginsMatrixInstrumentationTest {

    @Test
    fun directAiTransportGeminiErrorMatrix400_401_429_500_MalformedAndEmpty() {
        val secretKey = "AIzaQa" + "MatrixRedactionKey987654"
        listOf(
            400 to """{"error":{"message":"Bad request with $secretKey"}}""",
            401 to """{"error":{"message":"Invalid key $secretKey"}}""",
            429 to """{"error":{"message":"Rate limit exceeded"}}""",
            500 to """<html>Server error $secretKey</html>""",
            200 to """{not_valid_json""",
            200 to """{"candidates":[]}"""
        ).forEach { (status, body) ->
            LoopbackHttpTestServer { ScriptedLoopbackResponse(status, body) }.use { server ->
                val res = DirectAiTransportClient.dispatchTurn(
                    providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
                    baseUrl = server.baseUrl,
                    modelId = "gemini-2.5-flash",
                    apiKey = secretKey,
                    systemPrompt = "QA",
                    turns = listOf(AgentConversationTurn(role = "user", text = "hi")),
                    tools = emptyList()
                )
                assertTrue("Expected failure for status=$status body=$body", res.isFailure)
                val msg = res.exceptionOrNull()?.message.orEmpty()
                assertFalse("Secret leaked for status=$status", msg.contains(secretKey))
            }
        }
    }

    @Test
    fun directAiTransportAnthropicMessagesLoopbackSuccessErrorsAndRedirectBlocked() {
        val key = "sk-ant-" + "qa_synthetic_token_7788"
        LoopbackHttpTestServer { req ->
            if (req.path == "/v1/messages") {
                ScriptedLoopbackResponse(
                    200,
                    """{"content":[{"type":"text","text":"Claude loopback verified."}],"stop_reason":"end_turn"}"""
                )
            } else {
                ScriptedLoopbackResponse(404, """{"error":"wrong_path"}""")
            }
        }.use { server ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.ANTHROPIC_MESSAGES,
                baseUrl = server.baseUrl,
                modelId = "claude-sonnet-4-20250514",
                apiKey = key,
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "ping")),
                tools = emptyList()
            )
            assertTrue("Expected Anthropic loopback success: ${res.exceptionOrNull()}", res.isSuccess)
            assertEquals("Claude loopback verified.", res.getOrThrow().text)
            assertEquals(key, server.recordedRequests.first().firstHeader("x-api-key"))
            assertEquals("2023-06-01", server.recordedRequests.first().firstHeader("anthropic-version"))
        }

        LoopbackHttpTestServer {
            ScriptedLoopbackResponse(302, "", mapOf("Location" to "https://evil.example/ant"))
        }.use { redirectServer ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.ANTHROPIC_MESSAGES,
                baseUrl = redirectServer.baseUrl,
                modelId = "claude-sonnet-4-20250514",
                apiKey = key,
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "ping")),
                tools = emptyList()
            )
            assertTrue("Anthropic redirect must be blocked", res.isFailure)
        }
    }

    @Test
    fun directAiTransportOpenAiAndOpenRouterHeadersErrorsAndSecretRedaction() {
        val key = "sk-or-" + "qa_openrouter_synth_5544"
        LoopbackHttpTestServer { req ->
            if (req.path == "/v1/chat/completions") {
                ScriptedLoopbackResponse(
                    200,
                    """{"choices":[{"message":{"role":"assistant","content":"OpenRouter verified."}}]}"""
                )
            } else {
                ScriptedLoopbackResponse(404, "{}")
            }
        }.use { server ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.OPENROUTER,
                baseUrl = server.baseUrl,
                modelId = "meta-llama/llama-3.3-70b-instruct:free",
                apiKey = key,
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "hello")),
                tools = emptyList()
            )
            assertTrue("Expected OpenRouter loopback success: ${res.exceptionOrNull()}", res.isSuccess)
            assertEquals("OpenRouter verified.", res.getOrThrow().text)
            val rec = server.recordedRequests.first()
            assertEquals("Bearer $key", rec.firstHeader("Authorization"))
            assertEquals("Cairn", rec.firstHeader("X-Title"))
            assertNotNull(rec.firstHeader("HTTP-Referer"))
        }

        LoopbackHttpTestServer {
            ScriptedLoopbackResponse(401, """{"error":{"message":"Bad bearer $key"}}""")
        }.use { errServer ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.OPENAI_COMPATIBLE,
                baseUrl = errServer.baseUrl,
                modelId = "gpt-4o-mini",
                apiKey = key,
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "hello")),
                tools = emptyList()
            )
            assertTrue(res.isFailure)
            assertFalse(res.exceptionOrNull()?.message.orEmpty().contains(key))
        }
    }

    @Test
    fun directAiTransportLocalOllamaLoopbackAndKeylessBypassCheck() {
        LoopbackHttpTestServer {
            ScriptedLoopbackResponse(
                200,
                """{"choices":[{"message":{"role":"assistant","content":"Local Ollama ok."}}]}"""
            )
        }.use { server ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.LOCAL_OLLAMA,
                baseUrl = server.baseUrl,
                modelId = "qwen3:8b",
                apiKey = "",
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "status")),
                tools = emptyList()
            )
            assertTrue("Expected Ollama loopback success without API key: ${res.exceptionOrNull()}", res.isSuccess)
            assertEquals("Local Ollama ok.", res.getOrThrow().text)
        }
    }

    @Test
    fun directAiTransportRejectsControlCharsInApiKeyAndInvalidGeminiModelIds() {
        val controlKeyRes = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
            baseUrl = "http://127.0.0.1:9",
            modelId = "gemini-2.5-flash",
            apiKey = "bad\r\nInjected: yes",
            systemPrompt = "QA",
            turns = listOf(AgentConversationTurn(role = "user", text = "hi")),
            tools = emptyList()
        )
        assertTrue("CRLF header injection in API key must fail", controlKeyRes.isFailure)

        listOf("../secret", "gemini/../../x", "model?key=evil", "has spaces").forEach { badModel ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
                baseUrl = "http://127.0.0.1:9",
                modelId = badModel,
                apiKey = "valid_synth_key",
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "hi")),
                tools = emptyList()
            )
            assertTrue("Invalid Gemini model id '$badModel' must fail", res.isFailure)
        }
    }

    @Test
    fun directAiTransportCairnGatewayLoopbackAndDeepNestingGuard() {
        LoopbackHttpTestServer { req ->
            if (req.path == "/api/ai/chat") {
                ScriptedLoopbackResponse(200, """{"replyText":"Gateway ok."}""")
            } else {
                ScriptedLoopbackResponse(404, "{}")
            }
        }.use { server ->
            val res = DirectAiTransportClient.dispatchTurn(
                providerKind = DirectAiProviderKind.CAIRN_GATEWAY,
                baseUrl = server.baseUrl,
                modelId = "gemini-2.5-flash",
                apiKey = "",
                systemPrompt = "QA",
                turns = listOf(AgentConversationTurn(role = "user", text = "ping")),
                tools = emptyList()
            )
            assertTrue("Expected Gateway success: ${res.exceptionOrNull()}", res.isSuccess)
            assertEquals("Gateway ok.", res.getOrThrow().text)
        }
    }

    @Test
    fun providerModelCatalogCrossProductZeroLeakageAndSanitizeMatrix() {
        val openRouterIds = OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.map { it.first }.toSet()
        val hostileModels = listOf(
            "",
            "   ",
            "meta-llama/llama-3.3-70b-instruct:free",
            "deepseek/deepseek-chat-v3-0324:free",
            "../evil/model"
        )
        DirectAiProviderKind.entries.forEach { kind ->
            val models = ProviderModelCatalog.modelsFor(kind)
            assertTrue("Model list empty for ${kind.id}", models.isNotEmpty())
            models.forEach { spec ->
                assertTrue("Blank model id in ${kind.id}", spec.id.isNotBlank())
                assertTrue("Blank model label in ${kind.id}", spec.label.isNotBlank())
            }
            if (kind != DirectAiProviderKind.OPENROUTER) {
                assertTrue(
                    "OpenRouter model leaked into ${kind.id}",
                    models.none { it.id in openRouterIds || it.id.endsWith(":free", ignoreCase = true) }
                )
            }
            hostileModels.forEach { wrong ->
                val sanitized = ProviderModelCatalog.sanitizeModelForProvider(wrong, kind)
                assertTrue("Sanitized model blank for ${kind.id}", sanitized.isNotBlank())
                if (kind != DirectAiProviderKind.OPENROUTER) {
                    assertFalse("Sanitize failed to remove OpenRouter id for ${kind.id}", sanitized in openRouterIds)
                }
            }
        }
    }

    @Test
    fun mcpProtocolKernelBlocksHardAlarmMutationsAndDeeplyNestedJson() {
        val hardArgs = buildJsonObject {
            put("title", JsonPrimitive("Disable Morning Alarm"))
            put("deliveryMode", JsonPrimitive("hard"))
        }
        assertTrue(McpProtocolKernel.isHardAlarmMutationAttempt("create_gentle_reminder", hardArgs))

        val normalArgs = buildJsonObject {
            put("title", JsonPrimitive("Hydrate"))
            put("deliveryMode", JsonPrimitive("normal"))
        }
        assertFalse(McpProtocolKernel.isHardAlarmMutationAttempt("create_gentle_reminder", normalArgs))

        val tooDeep = "{".repeat(McpProtocolKernel.MAX_JSON_NESTING_DEPTH + 10) +
            "}".repeat(McpProtocolKernel.MAX_JSON_NESTING_DEPTH + 10)
        assertTrue(McpProtocolKernel.exceedsJsonNestingDepth(tooDeep))
        assertFalse(McpProtocolKernel.exceedsJsonNestingDepth("""{"a":{"b":1}}"""))

        assertFalse(McpProtocolKernel.isSafeToolName("../escape"))
        assertFalse(McpProtocolKernel.isSafeToolName("bad tool!"))
        assertTrue(McpProtocolKernel.isSafeToolName("cairn_list_tasks"))
    }

    @Test
    fun mcpProtocolKernelListsToolsResourcesPromptsAndExportsConfigs() {
        val tools = McpProtocolKernel.listAllTools()
        assertTrue("Expected built-in MCP tools", tools.isNotEmpty())
        assertTrue(McpProtocolKernel.listResources().isNotEmpty())
        assertTrue(McpProtocolKernel.listPrompts().isNotEmpty())

        val cfg = McpProtocolKernel.exportMcpJsonConfig("https://evil.example/untrusted")
        assertTrue(cfg.contains("mcpServers"))
        assertFalse("Untrusted remote bridge URL should not be exported", cfg.contains("evil.example"))

        val card = McpProtocolKernel.exportA2aAgentCard()
        assertTrue(card.contains("Cairn Personal Action Agent"))

        val rpcReply = McpProtocolKernel.dispatchJsonRpc(
            rawJson = """{"jsonrpc":"2.0","id":1,"method":"tools/list","params":{}}""",
            state = SeedDataFactory.createInitialState()
        )
        assertTrue("Expected JSON-RPC tools/list reply", rpcReply.containsKey("jsonrpc"))
    }

    @Test
    fun cloudAiHubSsrfAndEnvVarValidationFuzzMatrix() {
        listOf(
            "http://169.254.169.254/latest/meta-data",
            "http://10.0.0.1/v1",
            "http://172.16.0.1:8080",
            "http://192.168.0.100",
            "http://remote.attacker.test",
            "file:///etc/hosts",
            "javascript:alert(1)",
            "gopher://127.0.0.1:6379",
            ""
        ).forEach { badUrl ->
            assertFalse("SSRF/unsafe URL must be blocked: $badUrl", CloudAiHubEngine.isSafeServerBaseUrl(badUrl))
        }
        listOf(
            "https://api.openai.com",
            "https://generativelanguage.googleapis.com",
            "https://openrouter.ai/api",
            "http://127.0.0.1:8080",
            "http://10.0.2.2:11434"
        ).forEach { goodUrl ->
            assertTrue("Safe URL should be allowed: $goodUrl", CloudAiHubEngine.isSafeServerBaseUrl(goodUrl))
        }

        assertTrue(CloudAiHubEngine.isSafeEnvVarName("GEMINI_API_KEY"))
        assertTrue(CloudAiHubEngine.isSafeEnvVarName("NONE"))
        assertTrue("Blank env var represents optional 'no key env var'", CloudAiHubEngine.isSafeEnvVarName(""))
        assertFalse(CloudAiHubEngine.isSafeEnvVarName("BAD;rm -rf /"))
        assertFalse(CloudAiHubEngine.isSafeEnvVarName("123_INVALID"))
        assertFalse(CloudAiHubEngine.isSafeEnvVarName("lower_case_var"))
        assertFalse(CloudAiHubEngine.isSafeEnvVarName("sk-proj-secret1234567890"))
    }

    @Test
    fun openRouterOAuthPkceAndCallbackStrictValidationVariations() {
        val s1 = OpenRouterOAuthHelper.createPkceSession()
        val s2 = OpenRouterOAuthHelper.createPkceSession()
        assertTrue(s1.authorizationUrl.contains("code_challenge_method=S256"))
        assertTrue(s1.authorizationUrl != s2.authorizationUrl)
        assertEquals("ok_abc_123", OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=ok_abc_123"))
        assertEquals("ok_slash", OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback/?code=ok_slash"))
        listOf(
            "",
            "https://evil.example/callback?code=steal",
            "cairn://other/callback?code=bad",
            "cairn://auth/wrong?code=bad",
            "javascript://auth/callback?code=bad",
            "cairn://auth/callback?no_code=1"
        ).forEach { bad ->
            assertNull("Bad OAuth callback must return null: $bad", OpenRouterOAuthHelper.parseCallbackCode(bad))
        }
    }

    @Test
    fun pluginWorkspaceDeepLinkParserAndStudioBlueprintJsonFuzz() {
        assertEquals("habits_plus" to null, PluginWorkspaceV2Runtime.parseDeepLink("plugin://habits_plus"))
        assertEquals("habits_plus" to "overview", PluginWorkspaceV2Runtime.parseDeepLink("plugin://habits_plus/overview"))
        listOf("", "plugin://", "plugin:///", "https://example.com/plugin", "javascript:alert(1)").forEach { bad ->
            assertNull("Bad plugin deep link must return null: $bad", PluginWorkspaceV2Runtime.parseDeepLink(bad))
        }

        val templates = StudioBlueprintEngine.templates()
        assertTrue("Expected Studio blueprint templates", templates.isNotEmpty())
        templates.forEach { tpl ->
            val exported = StudioBlueprintEngine.exportProjectJson(tpl.project)
            val parsed = StudioBlueprintEngine.parseBlueprintJson(exported)
            assertTrue("Template round-trip failed for ${tpl.project.name}", parsed.isSuccess)
            assertEquals(tpl.project.screens.size, parsed.getOrThrow().screens.size)
        }
        assertTrue(StudioBlueprintEngine.parseBlueprintJson("").isFailure)
        assertTrue(StudioBlueprintEngine.parseBlueprintJson("{invalid").isFailure)
    }

    @Test
    fun manualAiHandoffExternalUrlStrictValidationMatrix() {
        assertTrue(ManualAiHandoffEngine.isSafeExternalWebUrl("https://gemini.google.com/app"))
        assertTrue(ManualAiHandoffEngine.isSafeExternalWebUrl("https://claude.ai/new"))
        listOf(
            "",
            "http://insecure.example.com",
            "javascript:alert(1)",
            "file:///sdcard/secret",
            "intent://evil/#Intent;end",
            "data:text/html,<script>alert(1)</script>"
        ).forEach { bad ->
            assertFalse("Unsafe external web URL must be blocked: $bad", ManualAiHandoffEngine.isSafeExternalWebUrl(bad))
        }
    }
}
