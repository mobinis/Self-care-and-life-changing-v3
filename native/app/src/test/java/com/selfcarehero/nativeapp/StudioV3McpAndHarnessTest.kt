package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.AgentConversationTurn
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AgentPendingActionProposal
import com.selfcarehero.nativeapp.domain.AiAgentVaultStore
import com.selfcarehero.nativeapp.domain.AiContextGraphBuilder
import com.selfcarehero.nativeapp.domain.AiContextScope
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CairnAgentHarnessEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.DirectAiTransportClient
import com.selfcarehero.nativeapp.domain.ParsedToolInvocation
import com.selfcarehero.nativeapp.domain.ToolCallResultEnvelope
import com.selfcarehero.nativeapp.domain.ToolRiskTier
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import com.selfcarehero.nativeapp.domain.harness.AgentHarnessOrchestrator
import com.selfcarehero.nativeapp.domain.harness.AgentRolePreset
import com.selfcarehero.nativeapp.domain.harness.DetectedToolProtocol
import com.selfcarehero.nativeapp.domain.harness.HitlDecisionKind
import com.selfcarehero.nativeapp.domain.harness.KeylessExternalBridge
import com.selfcarehero.nativeapp.domain.harness.KeylessToolRoundTripResult
import com.selfcarehero.nativeapp.domain.harness.McpErrorCodes
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import com.selfcarehero.nativeapp.domain.harness.UniversalToolCallParser
import com.selfcarehero.nativeapp.plugins.InstalledPluginWorkspaceV2
import com.selfcarehero.nativeapp.plugins.PluginArchiveValidator
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceCapability
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowDef
import com.selfcarehero.nativeapp.plugins.WorkspaceWorkflowStep
import com.selfcarehero.nativeapp.plugins.studio.StudioActionKind
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioNodeKind
import java.io.ByteArrayInputStream
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioV3McpAndHarnessTest {

    private val emptyState = AppState()

    @Test
    fun mcpInitializeListsCapabilitiesAndRejectsInvalidJsonOrNullBytes() {
        val initResp = McpProtocolKernel.dispatchJsonRpc(
            rawJson = """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{}}""",
            state = emptyState
        )
        assertEquals("2.0", initResp["jsonrpc"]?.jsonPrimitive?.content)
        val result = initResp["result"]!!.jsonObject
        assertEquals(McpProtocolKernel.PROTOCOL_VERSION, result["protocolVersion"]?.jsonPrimitive?.content)
        assertEquals(McpProtocolKernel.SERVER_NAME, result["serverInfo"]!!.jsonObject["name"]?.jsonPrimitive?.content)

        val badJson = McpProtocolKernel.dispatchJsonRpc("{not-json", emptyState)
        assertEquals(McpErrorCodes.PARSE_ERROR, badJson["error"]!!.jsonObject["code"]?.jsonPrimitive?.int)

        val nullByte = McpProtocolKernel.dispatchJsonRpc("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\"\u0000}", emptyState)
        assertEquals(McpErrorCodes.INVALID_REQUEST, nullByte["error"]!!.jsonObject["code"]?.jsonPrimitive?.int)

        val unknownMethod = McpProtocolKernel.dispatchJsonRpc(
            """{"jsonrpc":"2.0","id":9,"method":"shell/exec"}""",
            emptyState
        )
        assertEquals(McpErrorCodes.METHOD_NOT_FOUND, unknownMethod["error"]!!.jsonObject["code"]?.jsonPrimitive?.int)
    }

    @Test
    fun mcpToolsListAndCallEnforceHardAlarmLockAndApprovalGating() {
        val listResp = McpProtocolKernel.dispatchJsonRpc(
            """{"jsonrpc":"2.0","id":2,"method":"tools/list"}""",
            emptyState
        )
        val tools = listResp["result"]!!.jsonObject["tools"]!!.jsonArray
        assertTrue("Expected built-in tools to be listed", tools.isNotEmpty())

        // Read-only executes cleanly
        val readResp = McpProtocolKernel.dispatchJsonRpc(
            """{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"inspect_today_overview","arguments":{}}}""",
            emptyState,
            allowWrite = false
        )
        assertFalse(readResp["result"]!!.jsonObject["isError"]!!.jsonPrimitive.boolean)

        // Hard wake-up/medicine alarm is permanently locked even if allowWrite=true
        val alarmBlocked = McpProtocolKernel.dispatchJsonRpc(
            """{"jsonrpc":"2.0","id":4,"method":"tools/call","params":{"name":"create_gentle_reminder","arguments":{"title":"Wake","deliveryMode":"hard"}}}""",
            emptyState,
            allowWrite = true
        )
        assertEquals(McpErrorCodes.SAFETY_LOCKED, alarmBlocked["error"]!!.jsonObject["code"]?.jsonPrimitive?.int)
    }

    @Test
    fun mcpPluginToolBridgeGatesMissingCapabilitiesAndPublishesGrantedTools() {
        val installed = listOf(
            InstalledPluginWorkspaceV2(
                pluginId = "habit_lab",
                name = "Habit Lab",
                description = "Custom habit tracker",
                version = "1.0.0",
                versionCode = 1,
                enabled = true,
                grantedCapabilities = listOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id)
            )
        )
        val pkg = PluginWorkspaceV2Package(
            pluginId = "habit_lab",
            name = "Habit Lab",
            workflows = listOf(
                WorkspaceWorkflowDef(
                    id = "log_win",
                    name = "Log Daily Win",
                    steps = listOf(
                        WorkspaceWorkflowStep(
                            stepId = "s1",
                            type = "cairn_action",
                            cairnActionType = "log_habit",
                            cairnCapabilityRequired = PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id
                        )
                    )
                )
            )
        )
        val specs = McpProtocolKernel.extractPluginToolSpecs(installed, mapOf("habit_lab" to pkg))
        assertEquals(1, specs.size)
        assertEquals(PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id, specs.first().requiredCapability)

        // Without permission -> excluded from tools/list and denied on tools/call
        val deniedList = McpProtocolKernel.listAllTools(specs, mapOf("habit_lab" to setOf("plugin.storage")))
        assertTrue(deniedList.none { it.source == "plugin" })

        val deniedCall = McpProtocolKernel.dispatchJsonRpc(
            rawJson = """{"jsonrpc":"2.0","id":5,"method":"tools/call","params":{"name":"plugin_habit_lab__log_win","arguments":{}}}""",
            state = emptyState,
            pluginSpecs = specs,
            grantedCapsByPlugin = mapOf("habit_lab" to setOf("plugin.storage")),
            allowWrite = true
        )
        assertEquals(McpErrorCodes.PERMISSION_DENIED, deniedCall["error"]!!.jsonObject["code"]?.jsonPrimitive?.int)

        // With permission granted -> listed and callable
        val grantedCaps = mapOf("habit_lab" to setOf(PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id))
        val grantedList = McpProtocolKernel.listAllTools(specs, grantedCaps)
        assertTrue(grantedList.any { it.name == "plugin_habit_lab__log_win" })

        val okCall = McpProtocolKernel.dispatchJsonRpc(
            rawJson = """{"jsonrpc":"2.0","id":6,"method":"tools/call","params":{"name":"plugin_habit_lab__log_win","arguments":{"input":"Walk"}}}""",
            state = emptyState,
            pluginSpecs = specs,
            grantedCapsByPlugin = grantedCaps,
            allowWrite = true
        )
        assertFalse(okCall["result"]!!.jsonObject["isError"]!!.jsonPrimitive.boolean)
    }

    @Test
    fun mcpResourcesPromptsAndConfigsExportCleanly() {
        val resRead = McpProtocolKernel.dispatchJsonRpc(
            """{"jsonrpc":"2.0","id":10,"method":"resources/read","params":{"uri":"cairn://today/overview"}}""",
            emptyState
        )
        assertTrue(resRead["result"]!!.jsonObject["contents"]!!.jsonArray.isNotEmpty())

        val promptGet = McpProtocolKernel.dispatchJsonRpc(
            """{"jsonrpc":"2.0","id":11,"method":"prompts/get","params":{"name":"plugin_architect","arguments":{"user_goal":"Study tracker"}}}""",
            emptyState
        )
        assertTrue(promptGet["result"]!!.jsonObject["messages"]!!.jsonArray.isNotEmpty())

        // Unsafe LAN HTTP URL falls back safely to loopback
        val mcpCfg = McpProtocolKernel.exportMcpJsonConfig(localBridgeUrl = "http://evil.example.com/mcp", includePluginCount = 2)
        assertTrue(mcpCfg.contains("127.0.0.1"))
        assertFalse(mcpCfg.contains("evil.example.com"))

        val card = McpProtocolKernel.exportA2aAgentCard()
        assertTrue(card.contains("humanInTheLoop"))
        assertTrue(card.contains("hardAlarmLocked"))
    }

    @Test
    fun universalParserHandlesAllSevenOpenSourceProtocolsAndSafetyLimits() {
        // 1. Hermes XML
        val hermes = UniversalToolCallParser.parse(
            """Checking your day now. <tool_call>{"name":"inspect_today_overview","arguments":{}}</tool_call>"""
        )
        assertEquals(DetectedToolProtocol.HERMES_XML, hermes.protocol)
        assertEquals(1, hermes.toolCalls.size)
        assertEquals("inspect_today_overview", hermes.toolCalls.first().name)

        // 2. ReAct text
        val react = UniversalToolCallParser.parse(
            "Thought: Let's find open slots.\nAction: find_free_time_windows\nAction Input: {\"minMinutes\":30}"
        )
        assertEquals(DetectedToolProtocol.REACT_TEXT, react.protocol)
        assertEquals("find_free_time_windows", react.toolCalls.first().name)

        // 3. OpenAI tool_calls (stringified arguments)
        val openAi = UniversalToolCallParser.parse(
            """{"tool_calls":[{"id":"call_9","function":{"name":"find_free_time_windows","arguments":"{\"minMinutes\":45}"}}]}"""
        )
        assertEquals(DetectedToolProtocol.OPENAI_TOOL_CALLS, openAi.protocol)
        assertEquals("45", openAi.toolCalls.first().args["minMinutes"]?.jsonPrimitive?.content)

        // 4. Anthropic tool_use
        val anth = UniversalToolCallParser.parse(
            """{"content":[{"type":"text","text":"Looking up goals."},{"type":"tool_use","id":"tu_1","name":"list_goals_and_roadmap","input":{}}]}"""
        )
        assertEquals(DetectedToolProtocol.ANTHROPIC_TOOL_USE, anth.protocol)
        assertEquals("list_goals_and_roadmap", anth.toolCalls.first().name)

        // 5. Gemini functionCall
        val gemini = UniversalToolCallParser.parse(
            """{"functionCall":{"name":"list_life_systems","args":{}}}"""
        )
        assertEquals(DetectedToolProtocol.GEMINI_FUNCTION_CALL, gemini.protocol)
        assertEquals("list_life_systems", gemini.toolCalls.first().name)

        // 6. MCP JSON-RPC 2.0
        val mcp = UniversalToolCallParser.parse(
            """{"jsonrpc":"2.0","id":"r1","method":"tools/call","params":{"name":"inspect_life_atlas","arguments":{"filter":"due"}}}"""
        )
        assertEquals(DetectedToolProtocol.MCP_JSON_RPC, mcp.protocol)
        assertEquals("inspect_life_atlas", mcp.toolCalls.first().name)

        // 7. Cairn fenced JSON + Studio Blueprint detection
        val blueprintReply = """
            Here is your tracker:
            ```cairn_studio_blueprint
            {"studioVersion":3,"id":"water_log","name":"Water Log","screens":[{"id":"home","title":"Today","nodes":[]}]}
            ```
        """.trimIndent()
        val bpParsed = UniversalToolCallParser.parse(blueprintReply)
        assertNotNull(bpParsed.detectedStudioBlueprintJson)

        // Oversized & null-byte rejected safely
        val oversized = UniversalToolCallParser.parse("a".repeat(UniversalToolCallParser.MAX_INPUT_CHARS + 10))
        assertNotNull(oversized.rejectedReason)
        val nullRejected = UniversalToolCallParser.parse("hi\u0000there")
        assertNotNull(nullRejected.rejectedReason)
    }

    @Test
    fun orchestratorDetectsCyclesCompactsContextAndEnforcesHitlPolicy() {
        val seen = mutableSetOf<String>()
        val call = ParsedToolInvocation("c1", "inspect_today_overview", buildJsonObject {})
        assertFalse(AgentHarnessOrchestrator.isDuplicateCall(call, seen))
        assertTrue(AgentHarnessOrchestrator.isDuplicateCall(call, seen))

        val hugeTurn = AgentConversationTurn(
            role = "tool_result",
            toolResults = listOf(
                ToolCallResultEnvelope(
                    "c1",
                    "inspect_today_overview",
                    buildJsonObject { put("blob", "x".repeat(4000)) }
                )
            )
        )
        val compacted = AgentHarnessOrchestrator.compactConversation(listOf(hugeTurn))
        val preview = compacted.first().toolResults.first().resultJson["compacted"]?.jsonPrimitive?.boolean
        assertEquals(true, preview)

        val tools = McpProtocolKernel.listAllTools()
        val writeTool = tools.first { it.riskTier == ToolRiskTier.CONSEQUENTIAL }
        val auditorDecision = AgentHarnessOrchestrator.evaluateHitlGate(
            tool = writeTool,
            args = buildJsonObject {},
            flightMode = AgentFlightMode.FREEFALL,
            preset = AgentRolePreset.SAFE_AUDITOR
        )
        assertEquals(HitlDecisionKind.BLOCKED_ROLE_POLICY, auditorDecision.kind)

        val bundle = AiContextGraphBuilder.buildContextBundle(emptyState, "today", null, AiContextScope())
        val prop = AgentPendingActionProposal(
            id = "p1", toolName = "create_time_block", category = "timeblocking",
            riskTier = ToolRiskTier.CONSEQUENTIAL, summary = "Add block", argsJson = "{}"
        )
        val fb = AgentHarnessOrchestrator.buildDenyFeedbackEntry(prop, "Too late in the evening")
        val sysPrompt = AgentHarnessOrchestrator.buildPresetSystemPrompt(
            AgentRolePreset.PLANNER, AgentFlightMode.OPENSKY, bundle, listOf(fb)
        )
        assertTrue(sysPrompt.contains("Too late in the evening"))
    }

    @Test
    fun keylessBridgeValidatesUrlsAndFormatsRoundTripEnvelopes() {
        assertNull(KeylessExternalBridge.validateKeylessEndpointUrl("http://127.0.0.1:11434"))
        assertNull(KeylessExternalBridge.validateKeylessEndpointUrl("http://10.0.2.2:11434"))
        assertNull(KeylessExternalBridge.validateKeylessEndpointUrl("https://my-box.tailnet.ts.net"))
        assertNotNull(KeylessExternalBridge.validateKeylessEndpointUrl("http://192.168.1.55:11434"))

        val bundle = AiContextGraphBuilder.buildContextBundle(emptyState, "today", null, AiContextScope())
        val prompt = KeylessExternalBridge.buildRoundTripPrompt(
            userGoal = "Plan a calm morning",
            preset = AgentRolePreset.PLANNER,
            flightMode = AgentFlightMode.OPENSKY,
            contextBundle = bundle,
            tools = McpProtocolKernel.listAllTools()
        )
        assertTrue(prompt.contains("No API Required"))
        assertTrue(prompt.contains("inspect_today_overview"))

        val followUp = KeylessExternalBridge.buildToolResultFollowUpEnvelope(
            listOf(KeylessToolRoundTripResult("inspect_today_overview", true, "2 habits done", buildJsonObject { put("done", 2) }))
        )
        assertTrue(followUp.contains("inspect_today_overview [OK]"))
    }

    @Test
    fun studioBlueprintEngineSupportsUndoRedoCycleSafeReparentingAndPluginV2Compile() {
        var st = StudioBlueprintEngine.createInitialState(StudioBlueprintEngine.templates().last().project) // blank
        st = StudioBlueprintEngine.insertNode(st, StudioNodeKind.CARD, labelOverride = "Outer Group", nowMs = 100L)
        val outerId = st.selectedNodeId!!
        st = StudioBlueprintEngine.insertNode(st, StudioNodeKind.CARD, parentContainerId = outerId, labelOverride = "Inner Group", nowMs = 200L)
        val innerId = st.selectedNodeId!!
        st = StudioBlueprintEngine.insertNode(st, StudioNodeKind.TOOL_RUNNER, parentContainerId = innerId, labelOverride = "Run Today Tool", nowMs = 300L)
        val leafId = st.selectedNodeId!!

        // Cycle guard: cannot nest outer inside inner!
        val afterCycleAttempt = StudioBlueprintEngine.reparentNodeIntoContainer(st, outerId, innerId)
        assertEquals(st.project, afterCycleAttempt.project)

        // Undo & Redo work cleanly
        val afterUndo = StudioBlueprintEngine.undo(st)
        assertEquals(2, StudioBlueprintEngine.countNodes(afterUndo.activeScreen!!.nodes))
        val afterRedo = StudioBlueprintEngine.redo(afterUndo)
        assertEquals(3, StudioBlueprintEngine.countNodes(afterRedo.activeScreen!!.nodes))

        // Lift leaf back to root and reorder
        var lifted = StudioBlueprintEngine.liftNodeToRoot(st, leafId)
        assertEquals(2, lifted.activeScreen!!.nodes.size)
        lifted = StudioBlueprintEngine.moveRootNodeToIndex(lifted, leafId, 0)
        assertEquals(leafId, lifted.activeScreen!!.nodes.first().id)

        // Update action binding & compile cleanly into PluginPlatformV2Package
        val bound = StudioBlueprintEngine.updateNode(lifted, leafId) {
            it.copy(action = it.action.copy(kind = StudioActionKind.LOG_HABIT, target = "Stretch"))
        }
        val pkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(bound.project)
        assertTrue(pkg.requestedCapabilities.contains(PluginWorkspaceCapability.CAIRN_WRITE_HABITS_ROUTINES.id))
        assertTrue(pkg.workflows.isNotEmpty())

        // AI blueprint parser rejects empty screens and parses valid blueprints
        val badBp = StudioBlueprintEngine.parseBlueprintJson("""{"studioVersion":3,"id":"x","name":"X","screens":[]}""")
        assertTrue(badBp.isFailure)
        val goodBp = StudioBlueprintEngine.parseBlueprintJson(StudioBlueprintEngine.exportProjectJson(bound.project))
        assertTrue(goodBp.isSuccess)
    }

    @Test
    fun auditHardeningBlocksOversizedStreamsArgsAndFakeBlueprintProse() {
        // Bounded stream reader enforces exact byte caps before allocating full stream
        val smallData = "hello".toByteArray()
        assertEquals(5, PluginArchiveValidator.readStreamBounded(ByteArrayInputStream(smallData), 10L, "small").size)
        val overflow = runCatching {
            PluginArchiveValidator.readStreamBounded(ByteArrayInputStream(ByteArray(1024)), 256L, "big_entry")
        }
        assertTrue("Expected SecurityException on oversized stream", overflow.isFailure)
        assertTrue(overflow.exceptionOrNull() is SecurityException)

        // MCP tools/call rejects oversized arguments payload cleanly
        val hugeArgVal = "z".repeat(McpProtocolKernel.MAX_ARGS_BYTES + 128)
        val oversizedMcp = McpProtocolKernel.dispatchJsonRpc(
            rawJson = """{"jsonrpc":"2.0","id":77,"method":"tools/call","params":{"name":"inspect_today_overview","arguments":{"blob":"$hugeArgVal"}}}""",
            state = emptyState
        )
        assertEquals(McpErrorCodes.INVALID_PARAMS, oversizedMcp["error"]!!.jsonObject["code"]?.jsonPrimitive?.int)

        // Prose mentioning studioVersion and screens is NOT falsely treated as a valid blueprint
        val fakeProse = "```\nThe format uses \"studioVersion\" and \"screens\" keys.\n```"
        val proseParsed = UniversalToolCallParser.parse(fakeProse)
        assertNull(proseParsed.detectedStudioBlueprintJson)

        // Persistent deniedFeedback flows into CairnAgentHarnessEngine.buildSystemPrompt and survives JSON round-trip
        val prop = AgentPendingActionProposal(
            id = "p_deny", toolName = "create_time_block", category = "timeblocking",
            riskTier = ToolRiskTier.CONSEQUENTIAL, summary = "Late meeting", argsJson = "{}"
        )
        val fb = AgentHarnessOrchestrator.buildDenyFeedbackEntry(prop, "Keep evenings free")
        val bundle = AiContextGraphBuilder.buildContextBundle(emptyState, "today", null, AiContextScope())
        val prompt = CairnAgentHarnessEngine.buildSystemPrompt(
            flightMode = AgentFlightMode.OPENSKY,
            contextBundle = bundle,
            usePolyglotHint = false,
            deniedFeedback = listOf(fb)
        )
        assertTrue(prompt.contains("Keep evenings free"))

        // Backward-compatible deserialization of legacy AiAgentVaultStore JSON lacking deniedFeedback
        val legacyVault = CloudAiHubEngine.hubJson.decodeFromString(
            AiAgentVaultStore.serializer(),
            """{"flightMode":"OPENSKY"}"""
        )
        assertTrue(legacyVault.deniedFeedback.isEmpty())
    }

    @Test
    fun adversarialParserHandlesNestedJsonProseBracesAndTypeConfusion() {
        // 1. Nested JSON inside Hermes <tool_call> must NOT truncate at first '}'
        val nestedHermes = UniversalToolCallParser.parse(
            """Sure! <tool_call>{"name":"create_time_block","arguments":{"title":"Deep Work","meta":{"nested":{"depth":2}}}}</tool_call>"""
        )
        assertEquals(DetectedToolProtocol.HERMES_XML, nestedHermes.protocol)
        assertEquals(1, nestedHermes.toolCalls.size)
        assertEquals("create_time_block", nestedHermes.toolCalls.first().name)
        assertEquals(
            "2",
            nestedHermes.toolCalls.first().args["meta"]!!.jsonObject["nested"]!!.jsonObject["depth"]!!.jsonPrimitive.content
        )

        // 2. Nested JSON inside ReAct Action Input must NOT truncate
        val nestedReact = UniversalToolCallParser.parse(
            "Thought: Schedule study\nAction: create_time_block\nAction Input: {\"title\":\"Recall\",\"extra\":{\"tag\":\"math\"}}"
        )
        assertEquals(DetectedToolProtocol.REACT_TEXT, nestedReact.protocol)
        assertEquals(1, nestedReact.toolCalls.size)
        assertEquals("math", nestedReact.toolCalls.first().args["extra"]!!.jsonObject["tag"]!!.jsonPrimitive.content)

        // 3. Prose {example} before a real tool call JSON must not hijack extraction
        val proseBeforeTool = UniversalToolCallParser.parse(
            """Use format {placeholder} when needed. Now calling: {"functionCall":{"name":"inspect_today_overview","args":{}}}"""
        )
        assertEquals(DetectedToolProtocol.GEMINI_FUNCTION_CALL, proseBeforeTool.protocol)
        assertEquals(1, proseBeforeTool.toolCalls.size)
        assertEquals("inspect_today_overview", proseBeforeTool.toolCalls.first().name)

        // 4. Type-confused payloads must not throw ClassCastException / IllegalArgumentException
        val confusedPayloads = listOf(
            """{"tool_calls":"not-an-array"}""",
            """{"content":[{"type":"tool_use","name":{"bad":1},"input":["not-obj"]}]}""",
            """{"jsonrpc":"2.0","method":"tools/call","params":{"name":["arr"],"arguments":"str"}}""",
            """<tool_call>{"name":["bad"],"arguments":["not-obj"]}</tool_call>""",
            "[".repeat(64) + "]".repeat(64)
        )
        confusedPayloads.forEach { payload ->
            val res = UniversalToolCallParser.parse(payload)
            assertTrue("Malformed payload should produce 0 tool calls: $payload", res.toolCalls.isEmpty())
        }
    }

    @Test
    fun adversarialMcpBlocksAlarmAliasesUtf8OverflowDepthBombAndSlugCollisions() {
        // 1. Mixed-case/whitespace/alias hard-alarm bypass attempts blocked across MCP, Orchestrator, and Registry
        val bypassArgsList = listOf(
            """{"title":"Wake","timeHm":"07:00","deliveryMode":"Hard "}""",
            """{"title":"Meds","timeHm":"08:00","deliveryMode":"MEDICINE"}""",
            """{"title":"Alarm","timeHm":"06:30","deliveryMode":"alarm"}""",
            """{"title":"Wake","timeHm":"07:00","deliveryMode":"normal","hardAlarmEnabled":true}""",
            """{"title":"Wake","timeHm":"07:00","deliveryMode":"normal","hardAlarmEnabled":"1"}"""
        )
        val reminderTool = McpProtocolKernel.listAllTools().first { it.name == "create_gentle_reminder" }
        bypassArgsList.forEach { rawArgs ->
            val rpc = """{"jsonrpc":"2.0","id":81,"method":"tools/call","params":{"name":"create_gentle_reminder","arguments":$rawArgs}}"""
            val mcpRes = McpProtocolKernel.dispatchJsonRpc(rpc, emptyState, allowWrite = true)
            assertEquals(
                "MCP must block hard-alarm bypass: $rawArgs",
                McpErrorCodes.SAFETY_LOCKED,
                mcpRes["error"]!!.jsonObject["code"]?.jsonPrimitive?.int
            )
            val parsedArgs = CloudAiHubEngine.hubJson.parseToJsonElement(rawArgs).jsonObject
            val hitl = AgentHarnessOrchestrator.evaluateHitlGate(
                tool = reminderTool,
                args = parsedArgs,
                flightMode = AgentFlightMode.FREEFALL,
                preset = AgentRolePreset.PLANNER
            )
            assertEquals(HitlDecisionKind.BLOCKED_SAFETY, hitl.kind)
            val exec = WholeAppControlRegistry.executeTool(emptyState, "create_gentle_reminder", parsedArgs, allowWrite = true)
            assertFalse("Registry must block hard-alarm bypass: $rawArgs", exec.ok)
        }

        // 2. Type confusion in MCP JSON-RPC must return structured errors cleanly
        val badRpcPayloads = listOf(
            """{"jsonrpc":"2.0","id":1,"method":{}}""",
            """{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"inspect_today_overview","arguments":[]}}""",
            """{"jsonrpc":"2.0","id":3,"method":"resources/read","params":{"uri":{}}}""",
            """{"jsonrpc":"2.0","id":4,"method":"prompts/get","params":{"name":[]}}"""
        )
        badRpcPayloads.forEach { raw ->
            val resp = McpProtocolKernel.dispatchJsonRpc(raw, emptyState)
            assertNotNull("Expected structured JSON-RPC error for $raw", resp["error"])
        }

        // 3. UTF-8 multi-byte overflow (4 bytes per emoji, < MAX_RPC_BYTES chars but > MAX_RPC_BYTES UTF-8 bytes)
        val emojiBlob = "\uD83D\uDE00".repeat((McpProtocolKernel.MAX_RPC_BYTES / 3) + 64)
        val utf8Overflow = McpProtocolKernel.dispatchJsonRpc(
            """{"jsonrpc":"2.0","id":90,"method":"tools/call","params":{"name":"inspect_today_overview","arguments":{"x":"$emojiBlob"}}}""",
            emptyState
        )
        assertEquals(McpErrorCodes.INVALID_REQUEST, utf8Overflow["error"]!!.jsonObject["code"]?.jsonPrimitive?.int)

        // 4. Deep JSON nesting bomb rejected before parser recursion
        val depthBomb = """{"jsonrpc":"2.0","id":91,"method":"initialize","params":${"[".repeat(48)}${"]".repeat(48)}}"""
        val bombResp = McpProtocolKernel.dispatchJsonRpc(depthBomb, emptyState)
        assertEquals(McpErrorCodes.INVALID_REQUEST, bombResp["error"]!!.jsonObject["code"]?.jsonPrimitive?.int)

        // 5. Plugin slug collision guard ("my-app" vs "my_app" produce distinct canonical MCP tool names)
        val slugA = McpProtocolKernel.buildPluginToolName("my-app", "sync")
        val slugB = McpProtocolKernel.buildPluginToolName("my_app", "sync")
        assertNotEquals("Hyphen and underscore plugin IDs must not collide", slugA, slugB)
    }

    @Test
    fun adversarialOrchestratorAndHarnessEnforceKeyOrderCyclesSafeAuditorAndTransportGuards() {
        // 1. Canonical JSON fingerprinting catches duplicate tool calls even with reordered keys
        val seen = mutableSetOf<String>()
        val callA = ParsedToolInvocation(
            callId = "c1",
            name = "create_time_block",
            args = buildJsonObject {
                put("a", 1)
                put("b", buildJsonObject { put("x", "hi"); put("y", "lo") })
            }
        )
        val callB = ParsedToolInvocation(
            callId = "c2",
            name = "create_time_block",
            args = buildJsonObject {
                put("b", buildJsonObject { put("y", "lo"); put("x", "hi") })
                put("a", 1)
            }
        )
        assertFalse(AgentHarnessOrchestrator.isDuplicateCall(callA, seen))
        assertTrue("Reordered JSON keys must still trigger duplicate detector", AgentHarnessOrchestrator.isDuplicateCall(callB, seen))

        // 2. SAFE_AUDITOR preset blocks mutations in BOTH offline harness and remote agent loop
        val bundle = AiContextGraphBuilder.buildContextBundle(emptyState, "today", null, AiContextScope())
        val offlineAudit = CairnAgentHarnessEngine.runOfflineDeterministicHarness(
            initialState = emptyState,
            userPrompt = "Schedule a deep work block at 14:00 and add a habit",
            flightMode = AgentFlightMode.FREEFALL,
            contextBundle = bundle,
            preset = AgentRolePreset.SAFE_AUDITOR
        )
        assertNull("SAFE_AUDITOR offline must never mutate state", offlineAudit.updatedState)
        assertTrue("SAFE_AUDITOR offline must stage zero write proposals", offlineAudit.newProposals.isEmpty())

        var capturedBody = ""
        val remoteAudit = CairnAgentHarnessEngine.runAgentLoop(
            initialState = emptyState,
            userPrompt = "Add a study habit right now",
            flightMode = AgentFlightMode.FREEFALL,
            providerKind = DirectAiProviderKind.LOCAL_OLLAMA,
            baseUrl = "http://127.0.0.1:11434",
            modelId = "llama3.2",
            apiKey = "",
            contextBundle = bundle,
            priorConversation = emptyList(),
            preset = AgentRolePreset.SAFE_AUDITOR,
            httpExecutor = { _, _, body, _ ->
                if (capturedBody.isEmpty()) {
                    capturedBody = body
                    Result.success(
                        """{"choices":[{"message":{"content":"","tool_calls":[{"id":"t1","function":{"name":"add_habit_or_skill","arguments":"{\"name\":\"Read\"}"}}]}}]}"""
                    )
                } else {
                    Result.success("""{"choices":[{"message":{"content":"Audit complete (read-only)."}}]}""")
                }
            }
        )
        assertNull("SAFE_AUDITOR remote loop must never mutate state", remoteAudit.updatedState)
        assertTrue("SAFE_AUDITOR remote loop must not stage mutating proposals", remoteAudit.newProposals.isEmpty())
        assertTrue(
            "SAFE_AUDITOR remote loop must record a blocked Safe Auditor trace step",
            remoteAudit.assistantMessage.traceSteps.any {
                it.phase == "blocked" && it.toolName == "add_habit_or_skill" && it.summary.contains("Safe Auditor")
            }
        )
        assertTrue("Preset instructions must be injected into request payload", capturedBody.contains(AgentRolePreset.SAFE_AUDITOR.label))

        // 3. DirectAiTransportClient parsers survive type-confused & depth-bomb JSON without crashing
        val malformed = """{"candidates":"not-array","choices":{"bad":1},"content":"str","error":[]}"""
        assertEquals("", DirectAiTransportClient.parseGeminiResponse(malformed, "g", 1L).text)
        assertEquals("", DirectAiTransportClient.parseOpenAiResponse(malformed, "o", "openai", 1L).text)
        assertEquals("", DirectAiTransportClient.parseAnthropicResponse(malformed, "a", 1L).text)
        val bomb = "[".repeat(48) + "]".repeat(48)
        assertTrue(DirectAiTransportClient.extractErrorDetail(500, bomb).contains("HTTP 500"))
    }

    @Test
    fun adversarialStudioBlueprintDeduplicatesNestedIdsEnforcesBoundsAndRoundTripsV2() {
        // 1. Duplicating a container with multiple children must yield strictly unique node IDs
        var st = StudioBlueprintEngine.createInitialState(StudioBlueprintEngine.templates().last().project)
        st = StudioBlueprintEngine.insertNode(st, StudioNodeKind.CARD, labelOverride = "Container", nowMs = 500L)
        val parentId = st.selectedNodeId!!
        st = StudioBlueprintEngine.insertNode(st, StudioNodeKind.METRIC, parentContainerId = parentId, labelOverride = "Child A", nowMs = 501L)
        st = StudioBlueprintEngine.insertNode(st, StudioNodeKind.CHECKLIST, parentContainerId = parentId, labelOverride = "Child B", nowMs = 502L)
        val duplicated = StudioBlueprintEngine.duplicateNode(st, parentId, nowMs = 600L)
        val allIds = mutableListOf<String>()
        fun collectIds(nodes: List<com.selfcarehero.nativeapp.plugins.studio.StudioNode>) {
            nodes.forEach { n ->
                allIds += n.id
                collectIds(n.children)
            }
        }
        collectIds(duplicated.activeScreen!!.nodes)
        assertEquals("Every duplicated node and nested child must have a unique ID", allIds.size, allIds.toSet().size)

        // 2. parseBlueprintJson deduplicates duplicate screen/node IDs and rejects nesting bombs
        val dupJson = """
            {
              "studioVersion": 3,
              "id": "My Bad..ID!!",
              "name": "Dup Test",
              "screens": [
                {
                  "id": "home",
                  "title": "One",
                  "nodes": [
                    {"id": "dup", "type": "metric", "label": "A"},
                    {"id": "dup", "type": "metric", "label": "B"}
                  ]
                },
                {
                  "id": "home",
                  "title": "Two",
                  "nodes": []
                }
              ]
            }
        """.trimIndent()
        val parsed = StudioBlueprintEngine.parseBlueprintJson(dupJson).getOrThrow()
        assertEquals(2, parsed.screens.map { it.id }.toSet().size)
        assertEquals(2, parsed.screens.first().nodes.map { it.id }.toSet().size)
        assertEquals(StudioNodeKind.METRIC, parsed.screens.first().nodes.first().kind)
        assertTrue(parsed.id.matches(Regex("^[a-z0-9_]+$")))

        val depthBomb = """{"studioVersion":3,"id":"x","name":"X","screens":${"[".repeat(30)}${"]".repeat(30)}}"""
        assertTrue(StudioBlueprintEngine.parseBlueprintJson(depthBomb).isFailure)

        // 3. Round-trip StudioProject -> PluginWorkspaceV2Package -> StudioProject preserves screens & unique IDs
        val compiledPkg = StudioBlueprintEngine.toPluginWorkspaceV2Package(duplicated.project)
        val roundTripped = StudioBlueprintEngine.fromPluginWorkspaceV2Package(compiledPkg)
        assertEquals(compiledPkg.name, roundTripped.name)
        assertTrue(roundTripped.screens.isNotEmpty())
        val rtIds = roundTripped.screens.flatMap { it.nodes }.map { it.id }
        assertEquals(rtIds.size, rtIds.toSet().size)
    }

    @Test
    fun localBridgeUrlValidationAndGeminiEmptyCandidateFailure() {
        assertTrue(McpProtocolKernel.isLocalBridgeUrl("http://127.0.0.1:8787/mcp"))
        assertTrue(McpProtocolKernel.isLocalBridgeUrl("http://localhost:8787/mcp"))
        assertTrue(McpProtocolKernel.isLocalBridgeUrl("http://10.0.2.2:8787/mcp"))
        assertTrue(McpProtocolKernel.isLocalBridgeUrl("http://[::1]:8787/mcp"))
        assertFalse(McpProtocolKernel.isLocalBridgeUrl("https://evil.example/untrusted"))
        assertFalse(McpProtocolKernel.isLocalBridgeUrl("http://user:pass@localhost:8787/mcp"))
        assertFalse(McpProtocolKernel.isLocalBridgeUrl("javascript:alert(1)"))
        assertFalse(McpProtocolKernel.isLocalBridgeUrl("http://127.0.0.1:8787/mcp\nX-Injected: 1"))

        val exported = McpProtocolKernel.exportMcpJsonConfig("https://evil.example/untrusted")
        assertFalse("Untrusted remote bridge URL must not be exported", exported.contains("evil.example"))
        assertTrue("Untrusted bridge URL must fall back to loopback default", exported.contains("http://127.0.0.1:8787/mcp"))

        val emptyCandidates = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com",
            modelId = "gemini-2.5-flash",
            apiKey = "AIzaTestKeyForUnitTest12345",
            systemPrompt = "You are concise.",
            turns = listOf(AgentConversationTurn(role = "user", text = "Hello")),
            tools = emptyList(),
            httpExecutor = { _, _, _, _ -> Result.success("""{"candidates":[]}""") }
        )
        assertTrue("Empty Gemini candidates response must fail", emptyCandidates.isFailure)

        val blocked = DirectAiTransportClient.dispatchTurn(
            providerKind = DirectAiProviderKind.GOOGLE_GEMINI,
            baseUrl = "https://generativelanguage.googleapis.com",
            modelId = "gemini-2.5-flash",
            apiKey = "AIzaTestKeyForUnitTest12345",
            systemPrompt = "You are concise.",
            turns = listOf(AgentConversationTurn(role = "user", text = "Hello")),
            tools = emptyList(),
            httpExecutor = { _, _, _, _ -> Result.success("""{"promptFeedback":{"blockReason":"SAFETY"}}""") }
        )
        assertTrue("Safety-blocked empty Gemini response must fail", blocked.isFailure)
        assertTrue(blocked.exceptionOrNull()?.message.orEmpty().contains("SAFETY"))
        assertEquals("", DirectAiTransportClient.parseGeminiResponse("""{"candidates":"not-array"}""", "g", 1L).text)
    }
}
