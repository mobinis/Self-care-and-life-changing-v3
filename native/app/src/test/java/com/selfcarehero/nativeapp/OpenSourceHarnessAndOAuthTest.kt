package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AiContextScope
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.harness.AgentSquadPreset
import com.selfcarehero.nativeapp.domain.harness.HarnessCliAction
import com.selfcarehero.nativeapp.domain.harness.HarnessCliCommandParser
import com.selfcarehero.nativeapp.domain.harness.MultiAgentSwarmEngine
import com.selfcarehero.nativeapp.domain.harness.OAuthSupportStatus
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.domain.harness.OpenSourceHarnessClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.atomic.AtomicBoolean

class OpenSourceHarnessAndOAuthTest {

    @Test
    fun openRouterPkceSessionGeneratesValidS256ChallengeAndUrl() {
        val session = OpenRouterOAuthHelper.createPkceSession()
        assertTrue(session.codeVerifier.length >= 43)
        val expectedChallenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(session.codeVerifier.toByteArray(Charsets.US_ASCII))
        )
        assertEquals(expectedChallenge, session.codeChallenge)
        assertTrue(session.authorizationUrl.startsWith(OpenRouterOAuthHelper.AUTH_ENDPOINT))
        assertTrue(session.authorizationUrl.contains("code_challenge_method=S256"))
        assertTrue(session.authorizationUrl.contains("cairn%3A%2F%2Fauth%2Fcallback"))
    }

    @Test
    fun openRouterParseCallbackCodeStrictlyValidatesUriAndCode() {
        assertEquals(
            "abc123._~-XYZ999",
            OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=abc123._~-XYZ999")
        )
        assertEquals(
            "code_with_trailing_slash",
            OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback/?code=code_with_trailing_slash&state=ok")
        )
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("https://evil.example/callback?code=abc1234567"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://wrong/callback?code=abc1234567"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/other?code=abc1234567"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=short"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=bad%0Acode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=" + "a".repeat(600)))
        // N-004: Reject duplicate code/state, encoded or case-variant keys, userInfo, explicit ports, control chars, and whitespace
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=first12345&code=second6789"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=validcode123&state=a&state=b"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?%63ode=validcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?CODE=validcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=validcode123&%73tate=ok"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://user:pass@auth/callback?code=validcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth:8080/callback?code=validcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=%20validcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=%ZZvalidcode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code=valid\ncode123"))
        assertNull(OpenRouterOAuthHelper.parseCallbackCode("cairn://auth/callback?code&state=ok"))
    }

    @Test
    fun openRouterExchangeCodeSuccessAndErrorRedaction() {
        val session = OpenRouterOAuthHelper.createPkceSession()
        val okRes = OpenRouterOAuthHelper.exchangeCodeForApiKey(
            authCode = "valid_auth_code_12345",
            codeVerifier = session.codeVerifier
        ) { url, headers, body, _ ->
            assertEquals(OpenRouterOAuthHelper.TOKEN_EXCHANGE_ENDPOINT, url)
            assertEquals("application/json", headers["Accept"])
            assertTrue(body.contains("\"code_challenge_method\":\"S256\""))
            Result.success("""{"key":"sk-or-v1-testkey-1234567890","user_id":"user_42"}""")
        }
        assertTrue(okRes.isSuccess)
        assertEquals("sk-or-v1-testkey-1234567890", okRes.getOrThrow().apiKey)
        assertEquals("user_42", okRes.getOrThrow().userId)

        val errRes = OpenRouterOAuthHelper.exchangeCodeForApiKey(
            authCode = "valid_auth_code_12345",
            codeVerifier = session.codeVerifier
        ) { _, _, _, _ ->
            Result.success("""{"message":"Rejected token sk-or-v1-secret-999999999999"}""")
        }
        assertTrue(errRes.isFailure)
        assertFalse(errRes.exceptionOrNull()?.message.orEmpty().contains("secret-999999999999"))

        val cancelled = OpenRouterOAuthHelper.exchangeCodeForApiKey(
            authCode = "valid_auth_code_12345",
            codeVerifier = session.codeVerifier,
            cancelFlag = AtomicBoolean(true)
        )
        assertTrue(cancelled.isFailure)
    }

    @Test
    fun oauthPolicyMatrixAndByokPresetsStayHonestAndComplete() {
        assertTrue(OpenRouterOAuthHelper.BYOK_PRESETS.size >= 7)
        assertTrue(OpenRouterOAuthHelper.OPENROUTER_RECOMMENDED_MODELS.any { it.first.endsWith(":free") })
        val matrix = OpenRouterOAuthHelper.PROVIDER_OAUTH_POLICY_MATRIX
        assertTrue(matrix.any { it.id == "openrouter_pkce" && it.status == OAuthSupportStatus.SUPPORTED_PKCE.name })
        assertTrue(matrix.any { it.id == "anthropic_consumer_oauth" && it.status == OAuthSupportStatus.TOS_RESTRICTED.name })
        assertTrue(matrix.any { it.id == "gemini_cli_oauth" && it.status == OAuthSupportStatus.TOS_RESTRICTED.name })
    }

    @Test
    fun openCodeBridgeDispatchesSessionAndParsesToolCalls() {
        val seenUrls = mutableListOf<String>()
        var seenAuthHeader: String? = null
        val res = OpenSourceHarnessClient.dispatchOpenCodeTurn(
            baseUrl = "http://127.0.0.1:4096",
            modelId = "opencode-default",
            systemPrompt = "You are Cairn.",
            turns = emptyList(),
            tools = emptyList(),
            username = "opencode",
            password = "secret"
        ) { url, headers, _, _ ->
            seenUrls += url
            seenAuthHeader = headers["Authorization"]
            if (url.endsWith("/api/session")) {
                Result.success("""{"id":"sess_01-ok"}""")
            } else {
                Result.success(
                    """{"parts":[{"type":"text","text":"{\"replyText\":\"Checked today.\",\"toolCalls\":[{\"name\":\"inspect_today_overview\",\"args\":{}}]}"}]}"""
                )
            }
        }
        assertTrue(res.isSuccess)
        assertEquals(listOf("http://127.0.0.1:4096/api/session", "http://127.0.0.1:4096/api/session/sess_01-ok/prompt"), seenUrls)
        assertTrue(seenAuthHeader.orEmpty().startsWith("Basic "))
        assertEquals("Checked today.", res.getOrThrow().text)
        assertEquals(1, res.getOrThrow().toolCalls.size)
        assertEquals("inspect_today_overview", res.getOrThrow().toolCalls.first().name)
    }

    @Test
    fun openCodeBridgeRejectsUnsafeUrlsAndSessionIds() {
        val ssrf = OpenSourceHarnessClient.dispatchOpenCodeTurn(
            baseUrl = "http://169.254.169.254:4096",
            modelId = "opencode-default",
            systemPrompt = "hi",
            turns = emptyList(),
            tools = emptyList()
        )
        assertTrue(ssrf.isFailure)

        val badSession = OpenSourceHarnessClient.dispatchOpenCodeTurn(
            baseUrl = "http://127.0.0.1:4096",
            modelId = "opencode-default",
            systemPrompt = "hi",
            turns = emptyList(),
            tools = emptyList()
        ) { _, _, _, _ ->
            Result.success("""{"id":"../../etc/passwd"}""")
        }
        assertTrue(badSession.isFailure)
    }

    @Test
    fun openCodeHealthProbeAndConfigExportWork() {
        val ok = OpenSourceHarnessClient.probeServerHealth("http://127.0.0.1:4096") { url, _ ->
            if (url.endsWith("/global/health")) Result.success(200 to """{"ok":true}""")
            else Result.success(404 to "not found")
        }
        assertTrue(ok.reachable)
        assertTrue(ok.label.contains("OpenCode"))

        val authReq = OpenSourceHarnessClient.probeServerHealth("http://127.0.0.1:4096") { _, _ ->
            Result.success(401 to "Unauthorized")
        }
        assertTrue(authReq.reachable)
        assertEquals(401, authReq.statusCode)

        val blocked = OpenSourceHarnessClient.probeServerHealth("http://example.com:4096")
        assertFalse(blocked.reachable)

        val exported = OpenSourceHarnessClient.exportOpenCodeConfigJson(includePluginCount = 3)
        assertTrue(exported.contains("opencode.ai/config.json"))
        assertTrue(exported.contains("3 plugin tool(s)"))
    }

    @Test
    fun harnessCliCommandParserHandlesEverySlashCommand() {
        assertTrue(HarnessCliCommandParser.parse("/help") is HarnessCliAction.ShowMessage)
        assertEquals("STATUS_REQUEST", (HarnessCliCommandParser.parse("/status") as HarnessCliAction.ShowMessage).title)
        assertEquals("habit", (HarnessCliCommandParser.parse("/tools habit") as HarnessCliAction.ShowMessage).body)
        assertTrue(HarnessCliCommandParser.parse("/oauth") is HarnessCliAction.TriggerOpenRouterOAuth)
        assertTrue(HarnessCliCommandParser.parse("/connect") is HarnessCliAction.ProbeServer)
        assertTrue(HarnessCliCommandParser.parse("/clear") is HarnessCliAction.ClearThread)
        assertEquals("http://127.0.0.1:4096", (HarnessCliCommandParser.parse("/server http://127.0.0.1:4096") as HarnessCliAction.ConfigureServer).url)
        val squad = HarnessCliCommandParser.parse("/squad plan_audit plan my afternoon") as HarnessCliAction.RunSquad
        assertEquals("plan_audit", squad.squadId)
        assertEquals("plan my afternoon", squad.prompt)
        val mcp = HarnessCliCommandParser.parse("""/mcp find_free_time_windows {"minMinutes":30}""") as HarnessCliAction.DryRunMcpTool
        assertEquals("find_free_time_windows", mcp.toolName)
        assertEquals("opencode", (HarnessCliCommandParser.parse("/export opencode") as HarnessCliAction.ExportConfig).kind)
        assertTrue(HarnessCliCommandParser.parse("Help me plan today") is HarnessCliAction.ForwardToAgent)
        assertTrue(HarnessCliCommandParser.parse("/unknown") is HarnessCliAction.ShowMessage)
    }

    @Test
    fun multiAgentSwarmRunsOfflineBlackboardAndPreservesHardAlarms() {
        val state = AppState(
            rm = listOf(
                AlertItem(id = "rem_med", n = "Medicine Alarm", tm = "08:00", active = true, deliveryMode = "hard")
            )
        )
        val bundle = AiContextGraphBuilder.buildContextBundle(
            state = state,
            routeId = "today",
            growthHubId = null,
            scope = AiContextScope()
        )
        val outcome = MultiAgentSwarmEngine.runSquad(
            squad = AgentSquadPreset.PLAN_AND_AUDIT,
            initialState = state,
            userPrompt = "Help me organize today without deleting any alarm.",
            flightMode = AgentFlightMode.OPENSKY,
            providerKind = DirectAiProviderKind.OFFLINE_PLANNER,
            baseUrl = "",
            modelId = "",
            apiKey = "",
            contextBundle = bundle
        )
        assertTrue(outcome.assistantMessage.text.contains("Plan & Audit Squad"))
        assertTrue(outcome.assistantMessage.text.contains("Safe Auditor"))
        val finalState = outcome.updatedState ?: state
        assertTrue(finalState.rm.any { it.id == "rem_med" && it.active != false && it.deliveryMode == "hard" })
        assertNotEquals("", outcome.assistantMessage.providerLabel)
    }

    @Test
    fun multiAgentSwarmDeduplicatesProposalsAcrossAgentsAndSupportsCancel() {
        val state = AppState()
        val bundle = AiContextGraphBuilder.buildContextBundle(state, "today", null, AiContextScope())
        val dupResponse = """{"replyText":"Proposing block.","toolCalls":[{"name":"create_time_block","args":{"title":"Deep Work","date":"2026-12-19","startTime":"10:00","endTime":"11:00"},"rationale":"focus"}]}"""
        val outcome = MultiAgentSwarmEngine.runSquad(
            squad = AgentSquadPreset.PLAN_AND_AUDIT,
            initialState = state,
            userPrompt = "Slot deep work",
            flightMode = AgentFlightMode.OPENSKY,
            providerKind = DirectAiProviderKind.OPENAI_COMPATIBLE,
            baseUrl = "https://api.openai.com",
            modelId = "gpt-4o-mini",
            apiKey = "sk-test-1234567890",
            contextBundle = bundle
        ) { _, _, _, _ ->
            Result.success("""{"choices":[{"message":{"content":${kotlinx.serialization.json.JsonPrimitive(dupResponse)}}}]}""")
        }
        // Planner & Habit Debugger propose identical create_time_block; dedupe keeps exactly 1!
        assertEquals(1, outcome.newProposals.size)
        assertNotNull(outcome.assistantMessage.traceSteps.firstOrNull { it.summary.contains("[Planner]") })

        val cancelledOutcome = MultiAgentSwarmEngine.runSquad(
            squad = AgentSquadPreset.WHOLE_LIFE,
            initialState = state,
            userPrompt = "Cancelled test",
            flightMode = AgentFlightMode.OPENSKY,
            providerKind = DirectAiProviderKind.OPENAI_COMPATIBLE,
            baseUrl = "https://api.openai.com",
            modelId = "gpt-4o-mini",
            apiKey = "sk-test-1234567890",
            contextBundle = bundle,
            cancelFlag = AtomicBoolean(true)
        )
        assertTrue(cancelledOutcome.assistantMessage.traceSteps.any { it.summary.contains("Cancelled") })
    }

    @Test
    fun healthProbeRedactsSensitiveTokensAndRejectsRedirects() {
        val leaked = OpenSourceHarnessClient.probeServerHealth("http://127.0.0.1:4096") { url, _ ->
            if (url.endsWith("/global/health")) {
                Result.success(200 to """{"token":"sk-or-v1-secret-leak-9999999999"}""")
            } else {
                Result.success(404 to "not found")
            }
        }
        assertTrue(leaked.reachable)
        assertFalse(leaked.detail.contains("secret-leak-9999999999"))

        val redirectBlocked = OpenSourceHarnessClient.dispatchOpenCodeTurn(
            baseUrl = "http://127.0.0.1:4096",
            modelId = "opencode-default",
            systemPrompt = "hi",
            turns = emptyList(),
            tools = emptyList()
        ) { _, _, _, _ ->
            Result.failure(SecurityException("Redirects blocked for security (HTTP 302)."))
        }
        assertTrue(redirectBlocked.isFailure)
        assertTrue(redirectBlocked.exceptionOrNull() is SecurityException)
    }

    @Test
    fun aiHubTabsColdStartOAuthAndPerRunCancellationContractsHold() {
        val candidates = listOf(java.io.File("native/app"), java.io.File("."), java.io.File("app"), java.io.File("../app"))
        val appDir = candidates.firstOrNull {
            java.io.File(it, "src/main/AndroidManifest.xml").exists()
        } ?: error("Unable to locate native/app directory")

        fun readSrc(rel: String): String {
            val f = java.io.File(appDir, "src/main/java/com/selfcarehero/nativeapp/$rel")
            assertTrue("Missing source file: $rel", f.exists())
            return f.readText()
        }

        val aiHub = readSrc("ui/screens/studio/AiHubV3Screen.kt")
        val mainActivity = readSrc("MainActivity.kt")
        val harnessVm = readSrc("ui/SanctuaryViewModelAgentHarness.kt")

        // D-11: All 5 AI Hub tabs + non-saveable transient probe state
        listOf("\"Agent\"", "\"Squads\"", "\"Connect\"", "\"MCP Tools\"", "\"Queue\"").forEach { label ->
            assertTrue("AiHubV3Screen missing tab $label", aiHub.contains(label))
        }
        assertTrue(aiHub.contains("var probingServer by remember { mutableStateOf(false) }"))

        // D-11 / 4-tab contract: MainActivity no longer routes OAuth callbacks into the removed ai_hub route,
        // while encrypted vault protection checks remain intact in SanctuaryViewModelAgentHarness.
        assertFalse(mainActivity.contains("pendingOAuthCode"))
        assertFalse(mainActivity.contains("""pendingOpenRoute.value = "ai_hub""""))
        assertTrue(harnessVm.contains("""repository.loadEncryptedCompanionStoreChecked("cairn_ai_agent_vault_json")"""))
        assertTrue(harnessVm.contains("""companionStoreDecryptBlockedKeys.add("cairn_ai_agent_vault_json")"""))

        // D-11: Per-run cancellation uses fresh AtomicBoolean + activeAgentRunId + CancellationException propagation
        assertTrue(harnessVm.contains("val runId = activeAgentRunId.incrementAndGet()"))
        assertTrue(harnessVm.contains("val runCancelFlag = AtomicBoolean(false)"))
        assertTrue(harnessVm.contains("activeAgentJob?.cancel()"))
        assertTrue(harnessVm.contains("catch (ce: CancellationException)"))
        assertTrue(harnessVm.contains("if (activeAgentRunId.get() == runId)"))
    }
}
