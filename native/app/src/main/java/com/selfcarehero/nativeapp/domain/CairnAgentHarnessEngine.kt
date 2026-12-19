package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.domain.harness.AgentHarnessOrchestrator
import com.selfcarehero.nativeapp.domain.harness.AgentRolePreset
import com.selfcarehero.nativeapp.domain.harness.DeniedActionFeedback
import com.selfcarehero.nativeapp.domain.harness.McpProtocolKernel
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

@Serializable
data class AgentStepTrace(
    val stepIndex: Int,
    val phase: String, // "plan" | "read" | "execute" | "propose" | "blocked" | "synthesize"
    val toolName: String,
    val summary: String,
    val ok: Boolean = true
)

@Serializable
data class AgentTurnMessage(
    val id: String,
    val role: String, // "user" | "assistant" | "system"
    val text: String,
    val flightMode: AgentFlightMode = AgentFlightMode.OPENSKY,
    val providerLabel: String = "",
    val modelId: String = "",
    val routeContext: String = "",
    val traceSteps: List<AgentStepTrace> = emptyList(),
    val executedActionIds: List<String> = emptyList(),
    val proposalIds: List<String> = emptyList(),
    val timestampMs: Long = 0L
)

@Serializable
data class AiAgentVaultStore(
    val flightMode: AgentFlightMode = AgentFlightMode.OPENSKY,
    val activeProviderKind: DirectAiProviderKind = DirectAiProviderKind.GOOGLE_GEMINI,
    val selectedModelId: String = DirectAiProviderKind.GOOGLE_GEMINI.defaultModelId,
    val customBaseUrl: String = "",
    val apiKeysByProvider: Map<String, String> = emptyMap(),
    val contextScope: AiContextScope = AiContextScope(),
    val messages: List<AgentTurnMessage> = emptyList(),
    val pendingProposals: List<AgentPendingActionProposal> = emptyList(),
    val executedActions: List<AgentExecutedActionRecord> = emptyList(),
    val deniedFeedback: List<DeniedActionFeedback> = emptyList(),
    val pendingOAuthVerifier: String? = null,
    val openRouterUserId: String? = null,
    val openCodeUsername: String = "",
    val openCodePassword: String = "",
    val activeSquadId: String = "plan_audit"
)

data class HarnessExecutionOutcome(
    val updatedState: AppState?,
    val assistantMessage: AgentTurnMessage,
    val newProposals: List<AgentPendingActionProposal>,
    val executedActions: List<AgentExecutedActionRecord>,
    val hostEffects: List<AgentHostEffect>,
    val errorBanner: String? = null
)

object CairnAgentHarnessEngine {

    fun buildSystemPrompt(
        flightMode: AgentFlightMode,
        contextBundle: AiContextGraphBundle,
        usePolyglotHint: Boolean,
        deniedFeedback: List<DeniedActionFeedback> = emptyList(),
        preset: AgentRolePreset = AgentRolePreset.PLANNER
    ): String = buildString {
        appendLine("You are Cairn Co-Pilot — Preset: ${preset.label} — an integrated, compassionate personal planning & action agent inside the Cairn Android app.")
        appendLine(preset.systemInstruction)
        appendLine("Tone: calm, concise, practical, Ink & Ember discipline. Zero guilt or hype.")
        appendLine("Active Autonomy Mode: ${flightMode.label} (${flightMode.shortSummary}).")
        when (flightMode) {
            AgentFlightMode.FREEFALL -> {
                appendLine("- FREEFALL rules: Inspect needed data with read tools, then immediately execute safe LOW_RISK actions (habits, time blocks, goals, steps, recall notes, practice logs, Life Atlas check-ins, journal notes, or navigation) to help the user right away. Consequential actions are held cleanly for 1-tap approval.")
            }
            AgentFlightMode.OPENSKY -> {
                appendLine("- OPENSKY rules: Use READ_ONLY tools freely to inspect real user data, then invoke write tools so Cairn renders exact diff cards for 1-tap approval before applying.")
            }
            AgentFlightMode.SPACEDIVE -> {
                appendLine("- SPACEDIVE rules: Deep cross-hub research mode. Before giving final recommendations or proposing edits, run multiple cross-hub READ_ONLY tools (Today, free time windows, goals/roadmap, Life Systems, due recall, Life Atlas, Insights) so your plan connects habits, calendar blocks, systems, and recall coherently.")
            }
        }
        appendLine("HARD SAFETY BOUNDARIES:")
        appendLine("- Never modify, silence, or delete hard wake-up or medicine alarms (deliveryMode='hard' or hardAlarmEnabled=true).")
        appendLine("- Never invent facts absent from context or tool results.")
        if (usePolyglotHint) {
            appendLine("""If native tool calling is unavailable, reply with JSON: {"replyText":"...","toolCalls":[{"name":"tool_name","args":{},"rationale":"..."}]}""")
        }
        if (deniedFeedback.isNotEmpty()) {
            appendLine()
            appendLine("Recent user feedback on denied actions (adapt your next plan):")
            deniedFeedback.takeLast(6).forEach { fb ->
                appendLine("- Denied `${fb.toolName}`: ${fb.userReason.ifBlank { "Declined by user" }}")
            }
        }
        appendLine()
        appendLine(contextBundle.promptPrefix)
    }.trim()

    fun runAgentLoop(
        initialState: AppState,
        userPrompt: String,
        flightMode: AgentFlightMode,
        providerKind: DirectAiProviderKind,
        baseUrl: String,
        modelId: String,
        apiKey: String,
        contextBundle: AiContextGraphBundle,
        priorConversation: List<AgentTurnMessage>,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        cancelFlag: AtomicBoolean = AtomicBoolean(false),
        deniedFeedback: List<DeniedActionFeedback> = emptyList(),
        preset: AgentRolePreset = AgentRolePreset.PLANNER,
        openCodeUsername: String = "",
        openCodePassword: String = "",
        httpExecutor: ((url: String, headers: Map<String, String>, body: String, cancelFlag: AtomicBoolean) -> Result<String>)? = null
    ): HarnessExecutionOutcome {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isBlank()) {
            return HarnessExecutionOutcome(
                updatedState = null,
                assistantMessage = AgentTurnMessage(
                    id = DateTimeUtils.nextUniqueId("amsg", nowMs),
                    role = "assistant",
                    text = "Enter a request or choose one of the contextual prompts below.",
                    flightMode = flightMode,
                    routeContext = contextBundle.routeFocusSummary,
                    timestampMs = nowMs
                ),
                newProposals = emptyList(),
                executedActions = emptyList(),
                hostEffects = emptyList()
            )
        }

        // Fallback to rich local deterministic multi-intent agent if Offline Planner or missing remote key
        val useOffline = providerKind == DirectAiProviderKind.OFFLINE_PLANNER ||
            (providerKind.requiresApiKey && apiKey.isBlank()) ||
            ((providerKind == DirectAiProviderKind.CAIRN_GATEWAY || providerKind == DirectAiProviderKind.OPENCODE_SERVER) && baseUrl.isBlank())
        if (useOffline) {
            return runOfflineDeterministicHarness(
                initialState = initialState,
                userPrompt = cleanPrompt,
                flightMode = flightMode,
                contextBundle = contextBundle,
                todayStr = todayStr,
                nowMs = nowMs,
                preset = preset
            )
        }

        val systemPrompt = buildSystemPrompt(
            flightMode = flightMode,
            contextBundle = contextBundle,
            usePolyglotHint = providerKind == DirectAiProviderKind.LOCAL_OLLAMA ||
                providerKind == DirectAiProviderKind.OPENCODE_SERVER ||
                providerKind == DirectAiProviderKind.OPENROUTER ||
                providerKind == DirectAiProviderKind.CAIRN_GATEWAY ||
                preset == AgentRolePreset.PLUGIN_ARCHITECT,
            deniedFeedback = deniedFeedback,
            preset = preset
        )
        val turns = mutableListOf<AgentConversationTurn>()
        priorConversation.takeLast(6).forEach { msg ->
            if (msg.role == "user" || msg.role == "assistant") {
                turns += AgentConversationTurn(role = msg.role, text = msg.text)
            }
        }
        turns += AgentConversationTurn(role = "user", text = cleanPrompt)

        var workingState = initialState
        var stateChanged = false
        val traces = mutableListOf<AgentStepTrace>()
        val executed = mutableListOf<AgentExecutedActionRecord>()
        val proposals = mutableListOf<AgentPendingActionProposal>()
        val hostEffects = mutableListOf<AgentHostEffect>()
        val textSegments = mutableListOf<String>()
        var lastModelUsed = modelId
        var lastProtocol = providerKind.id
        val seenCallFingerprints = mutableSetOf<String>()

        for (loopIdx in 1..flightMode.maxLoops) {
            if (cancelFlag.get()) {
                return HarnessExecutionOutcome(
                    updatedState = if (stateChanged) workingState else null,
                    assistantMessage = AgentTurnMessage(
                        id = DateTimeUtils.nextUniqueId("amsg", nowMs),
                        role = "assistant",
                        text = "Stopped run at your request.",
                        flightMode = flightMode,
                        providerLabel = providerKind.label,
                        modelId = lastModelUsed,
                        routeContext = contextBundle.routeFocusSummary,
                        traceSteps = traces,
                        executedActionIds = executed.map { it.id },
                        proposalIds = proposals.map { it.id },
                        timestampMs = nowMs
                    ),
                    newProposals = proposals,
                    executedActions = executed,
                    hostEffects = hostEffects
                )
            }

            val respResult = DirectAiTransportClient.dispatchTurn(
                providerKind = providerKind,
                baseUrl = baseUrl,
                modelId = modelId,
                apiKey = apiKey,
                systemPrompt = systemPrompt,
                turns = AgentHarnessOrchestrator.compactConversation(turns),
                tools = WholeAppControlRegistry.TOOLS,
                cancelFlag = cancelFlag,
                openCodeUsername = openCodeUsername,
                openCodePassword = openCodePassword,
                httpExecutor = httpExecutor
            )
            if (respResult.isFailure) {
                val errMsg = respResult.exceptionOrNull()?.message ?: "Unable to reach AI provider."
                return HarnessExecutionOutcome(
                    updatedState = if (stateChanged) workingState else null,
                    assistantMessage = AgentTurnMessage(
                        id = DateTimeUtils.nextUniqueId("amsg", nowMs),
                        role = "assistant",
                        text = textSegments.joinToString("\n\n").ifBlank {
                            "Provider request interrupted ($errMsg). Check your key/endpoint or switch to On-Device Planner."
                        },
                        flightMode = flightMode,
                        providerLabel = providerKind.label,
                        modelId = lastModelUsed,
                        routeContext = contextBundle.routeFocusSummary,
                        traceSteps = traces,
                        executedActionIds = executed.map { it.id },
                        proposalIds = proposals.map { it.id },
                        timestampMs = nowMs
                    ),
                    newProposals = proposals,
                    executedActions = executed,
                    hostEffects = hostEffects,
                    errorBanner = errMsg
                )
            }

            val resp = respResult.getOrThrow()
            lastModelUsed = resp.modelUsed
            lastProtocol = resp.protocolUsed
            if (resp.text.isNotBlank()) {
                textSegments += resp.text
            }

            if (resp.toolCalls.isEmpty()) {
                traces += AgentStepTrace(
                    stepIndex = traces.size + 1,
                    phase = "synthesize",
                    toolName = "final_response",
                    summary = "Synthesized response via $lastProtocol ($lastModelUsed, ${resp.latencyMs}ms)",
                    ok = true
                )
                break
            }

            turns += AgentConversationTurn(
                role = "assistant",
                text = resp.text,
                toolCalls = resp.toolCalls
            )

            val toolResultEnvelopes = mutableListOf<ToolCallResultEnvelope>()
            var executedReadOnlyInStep = false

            resp.toolCalls.forEachIndexed { callIdx, call ->
                if (AgentHarnessOrchestrator.isDuplicateCall(call, seenCallFingerprints)) {
                    val dupPayload = buildJsonObject { put("skipped", "Duplicate call prevented to avoid loop") }
                    traces += AgentStepTrace(traces.size + 1, "blocked", call.name, "Duplicate call skipped (cycle guard)", ok = false)
                    toolResultEnvelopes += ToolCallResultEnvelope(call.callId, call.name, dupPayload)
                    return@forEachIndexed
                }
                val def = WholeAppControlRegistry.findTool(call.name)
                if (def == null) {
                    val errPayload = buildJsonObject { put("error", "Unknown tool ${call.name}") }
                    traces += AgentStepTrace(traces.size + 1, "blocked", call.name, "Unknown tool ignored", ok = false)
                    toolResultEnvelopes += ToolCallResultEnvelope(call.callId, call.name, errPayload)
                    return@forEachIndexed
                }

                if (def.riskTier == ToolRiskTier.READ_ONLY) {
                    executedReadOnlyInStep = true
                    val res = WholeAppControlRegistry.executeTool(
                        state = workingState,
                        toolName = call.name,
                        args = call.args,
                        todayStr = todayStr,
                        nowMs = nowMs + callIdx,
                        allowWrite = false
                    )
                    traces += AgentStepTrace(traces.size + 1, "read", call.name, res.summary, res.ok)
                    toolResultEnvelopes += ToolCallResultEnvelope(call.callId, call.name, res.outputJson)
                } else if (preset == AgentRolePreset.SAFE_AUDITOR) {
                    val blockMsg = "Safe Auditor preset is strictly read-only — switch presets to apply or stage edits."
                    traces += AgentStepTrace(traces.size + 1, "blocked", call.name, blockMsg, ok = false)
                    toolResultEnvelopes += ToolCallResultEnvelope(call.callId, call.name, buildJsonObject { put("blocked", blockMsg) })
                } else {
                    val canAutoExecute = flightMode == AgentFlightMode.FREEFALL && def.riskTier == ToolRiskTier.LOW_RISK
                    if (canAutoExecute) {
                        val res = WholeAppControlRegistry.executeTool(
                            state = workingState,
                            toolName = call.name,
                            args = call.args,
                            todayStr = todayStr,
                            nowMs = nowMs + executed.size + callIdx,
                            allowWrite = true
                        )
                        if (res.ok) {
                            res.nextState?.let {
                                workingState = it
                                stateChanged = true
                            }
                            res.hostEffect?.let { hostEffects += it }
                            val rec = AgentExecutedActionRecord(
                                id = DateTimeUtils.nextUniqueId("actx", nowMs + executed.size),
                                toolName = call.name,
                                category = def.category,
                                riskTier = def.riskTier,
                                summary = res.summary,
                                beforeStateJson = res.beforeStateJson,
                                afterSummary = res.summary,
                                timestampMs = nowMs
                            )
                            executed += rec
                            traces += AgentStepTrace(traces.size + 1, "execute", call.name, "Freefall ran: ${res.summary}", ok = true)
                        } else {
                            traces += AgentStepTrace(traces.size + 1, "blocked", call.name, res.rejectedReason ?: res.summary, ok = false)
                        }
                        toolResultEnvelopes += ToolCallResultEnvelope(call.callId, call.name, res.outputJson)
                    } else {
                        // Validate safety boundary via dry run before staging
                        val dryCheck = validateSafetyBoundary(call.name, call.args)
                        if (dryCheck != null) {
                            traces += AgentStepTrace(traces.size + 1, "blocked", call.name, dryCheck, ok = false)
                            toolResultEnvelopes += ToolCallResultEnvelope(call.callId, call.name, buildJsonObject { put("blocked", dryCheck) })
                        } else {
                            val summary = WholeAppControlRegistry.describeArgumentsSummary(call.name, call.args)
                            val prop = AgentPendingActionProposal(
                                id = DateTimeUtils.nextUniqueId("aprop", nowMs + proposals.size + callIdx),
                                toolName = call.name,
                                category = def.category,
                                riskTier = def.riskTier,
                                summary = summary,
                                rationale = call.rationale,
                                argsJson = CloudAiHubEngine.hubJson.encodeToString(call.args),
                                status = "pending",
                                createdAtMs = nowMs
                            )
                            proposals += prop
                            traces += AgentStepTrace(traces.size + 1, "propose", call.name, "Staged for approval: $summary", ok = true)
                            toolResultEnvelopes += ToolCallResultEnvelope(
                                call.callId,
                                call.name,
                                buildJsonObject {
                                    put("stagedForUserApproval", true)
                                    put("proposalId", prop.id)
                                    put("summary", summary)
                                }
                            )
                        }
                    }
                }
            }

            turns += AgentConversationTurn(role = "tool_result", toolResults = toolResultEnvelopes)

            // If no further read inspections happened and we reached write/stage, stop cleanly if no more reads needed
            if (!executedReadOnlyInStep && loopIdx >= flightMode.maxLoops) break
        }

        val finalReply = textSegments.lastOrNull()?.takeIf { it.isNotBlank() } ?: buildFallbackSummaryFromTrace(
            flightMode = flightMode,
            traces = traces,
            executed = executed,
            proposals = proposals
        )

        return HarnessExecutionOutcome(
            updatedState = if (stateChanged) workingState else null,
            assistantMessage = AgentTurnMessage(
                id = DateTimeUtils.nextUniqueId("amsg", nowMs),
                role = "assistant",
                text = finalReply,
                flightMode = flightMode,
                providerLabel = providerKind.label,
                modelId = lastModelUsed,
                routeContext = contextBundle.routeFocusSummary,
                traceSteps = traces,
                executedActionIds = executed.map { it.id },
                proposalIds = proposals.map { it.id },
                timestampMs = nowMs
            ),
            newProposals = proposals,
            executedActions = executed,
            hostEffects = hostEffects
        )
    }

    fun runOfflineDeterministicHarness(
        initialState: AppState,
        userPrompt: String,
        flightMode: AgentFlightMode,
        contextBundle: AiContextGraphBundle,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        preset: AgentRolePreset = AgentRolePreset.PLANNER
    ): HarnessExecutionOutcome {
        val lower = userPrompt.lowercase(Locale.US)
        val traces = mutableListOf<AgentStepTrace>()
        val executed = mutableListOf<AgentExecutedActionRecord>()
        val proposals = mutableListOf<AgentPendingActionProposal>()
        val hostEffects = mutableListOf<AgentHostEffect>()
        var workingState = initialState
        var stateChanged = false

        // Helper to apply or propose a planned tool call matching flightMode & role preset rules
        fun handleTool(toolName: String, args: JsonObject, rationale: String) {
            val def = WholeAppControlRegistry.findTool(toolName) ?: return
            if (def.riskTier == ToolRiskTier.READ_ONLY) {
                val res = WholeAppControlRegistry.executeTool(workingState, toolName, args, todayStr, nowMs, allowWrite = false)
                traces += AgentStepTrace(traces.size + 1, "read", toolName, res.summary, res.ok)
                return
            }
            if (preset == AgentRolePreset.SAFE_AUDITOR) {
                traces += AgentStepTrace(
                    traces.size + 1,
                    "blocked",
                    toolName,
                    "Safe Auditor mode is strictly read-only — mutation skipped.",
                    ok = false
                )
                return
            }
            val boundaryErr = validateSafetyBoundary(toolName, args)
            if (boundaryErr != null) {
                traces += AgentStepTrace(traces.size + 1, "blocked", toolName, boundaryErr, ok = false)
                return
            }
            if (flightMode == AgentFlightMode.FREEFALL && def.riskTier == ToolRiskTier.LOW_RISK) {
                val res = WholeAppControlRegistry.executeTool(workingState, toolName, args, todayStr, nowMs + executed.size, allowWrite = true)
                if (res.ok) {
                    res.nextState?.let { workingState = it; stateChanged = true }
                    res.hostEffect?.let { hostEffects += it }
                    executed += AgentExecutedActionRecord(
                        id = DateTimeUtils.nextUniqueId("actx", nowMs + executed.size),
                        toolName = toolName,
                        category = def.category,
                        riskTier = def.riskTier,
                        summary = res.summary,
                        beforeStateJson = res.beforeStateJson,
                        afterSummary = res.summary,
                        timestampMs = nowMs
                    )
                    traces += AgentStepTrace(traces.size + 1, "execute", toolName, "Freefall ran: ${res.summary}", ok = true)
                } else {
                    traces += AgentStepTrace(traces.size + 1, "blocked", toolName, res.rejectedReason ?: res.summary, ok = false)
                }
            } else {
                val summary = WholeAppControlRegistry.describeArgumentsSummary(toolName, args)
                proposals += AgentPendingActionProposal(
                    id = DateTimeUtils.nextUniqueId("aprop", nowMs + proposals.size),
                    toolName = toolName,
                    category = def.category,
                    riskTier = def.riskTier,
                    summary = summary,
                    rationale = rationale,
                    argsJson = CloudAiHubEngine.hubJson.encodeToString(args),
                    status = "pending",
                    createdAtMs = nowMs
                )
                traces += AgentStepTrace(traces.size + 1, "propose", toolName, "Staged: $summary", ok = true)
            }
        }

        // Always inspect Today first; in Spacedive inspect across 5 hubs
        handleTool("inspect_today_overview", buildJsonObject {}, "Inspect current schedule state")
        if (flightMode == AgentFlightMode.SPACEDIVE || lower.contains("cross-hub") || lower.contains("full") || lower.contains("spacedive")) {
            handleTool("find_free_time_windows", buildJsonObject { put("minMinutes", 25) }, "Find open gaps")
            handleTool("list_goals_and_roadmap", buildJsonObject {}, "Inspect goals & steps")
            handleTool("list_life_systems", buildJsonObject {}, "Inspect repeatable Life Systems")
            handleTool("list_due_recall_and_learning", buildJsonObject {}, "Inspect due Feynman recall cards")
            handleTool("inspect_life_atlas", buildJsonObject { put("filter", "due") }, "Check overdue Life Atlas items")
            handleTool("inspect_insights_and_trends", buildJsonObject {}, "Check weekly trends & mood")
        }

        // Reject unsafe hard-alarm requests immediately with clear trace & explanation
        val hardAlarmBlocked = (lower.contains("hard alarm") || lower.contains("medicine alarm") || lower.contains("wake alarm")) &&
            (lower.contains("delete") || lower.contains("disable") || lower.contains("remove") || lower.contains("silence") || lower.contains("turn off") || lower.contains("create") || lower.contains("set"))
        if (hardAlarmBlocked) {
            traces += AgentStepTrace(
                traces.size + 1,
                "blocked",
                "create_gentle_reminder",
                "Hard wake-up and medicine alarms are protected on-device and cannot be altered or silenced by AI.",
                ok = false
            )
            return HarnessExecutionOutcome(
                updatedState = if (stateChanged) workingState else null,
                assistantMessage = AgentTurnMessage(
                    id = DateTimeUtils.nextUniqueId("amsg", nowMs),
                    role = "assistant",
                    text = "Hard wake-up and medicine alarms stay strictly locked on-device so AI never weakens your reliability safeguards. I can still create a gentle normal reminder or schedule a time block if you'd like.",
                    flightMode = flightMode,
                    providerLabel = DirectAiProviderKind.OFFLINE_PLANNER.label,
                    modelId = DirectAiProviderKind.OFFLINE_PLANNER.defaultModelId,
                    routeContext = contextBundle.routeFocusSummary,
                    traceSteps = traces,
                    timestampMs = nowMs
                ),
                newProposals = emptyList(),
                executedActions = emptyList(),
                hostEffects = emptyList()
            )
        }

        // Intent routing across whole app
        val freeWindows = AiContextGraphBuilder.computeFreeWindows(workingState, todayStr)
        val firstSlot = freeWindows.firstOrNull()
        val timeRegex = Regex("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b")
        val foundTime = timeRegex.find(lower)?.let {
            val h = it.groupValues[1].padStart(2, '0')
            val m = it.groupValues[2]
            "$h:$m"
        }

        when {
            lower.contains("breath") || lower.contains("calm") || lower.contains("anxious") || lower.contains("urge") -> {
                handleTool("navigate_or_launch_tool", buildJsonObject { put("target", "breath_pacer") }, "Open calm breathing reset")
            }
            lower.contains("focus timer") || lower.contains("start timer") -> {
                handleTool("navigate_or_launch_tool", buildJsonObject { put("target", "focus_timer") }, "Launch persisted focus timer")
            }
            lower.contains("open ") || lower.contains("go to ") -> {
                val dest = when {
                    lower.contains("atlas") -> "growth" to "life_atlas"
                    lower.contains("recall") -> "growth" to "recall"
                    lower.contains("system") -> "growth" to "systems"
                    lower.contains("roadmap") -> "growth" to "roadmap"
                    lower.contains("insight") -> "insights" to null
                    lower.contains("reflect") || lower.contains("journal") -> "reflect" to null
                    lower.contains("time block") || lower.contains("timeline") -> "timeblocking" to null
                    lower.contains("setting") -> "settings" to null
                    else -> "today" to null
                }
                handleTool(
                    "navigate_or_launch_tool",
                    buildJsonObject {
                        put("target", dest.first)
                        dest.second?.let { put("growthHub", it) }
                    },
                    "Navigate to ${dest.first}"
                )
            }
        }

        if (lower.contains("schedule") || lower.contains("time block") || lower.contains("focus window") || lower.contains("free window")) {
            handleTool("find_free_time_windows", buildJsonObject { put("minMinutes", 25) }, "Locate open slot")
            if (lower.contains("schedule") || lower.contains("add") || lower.contains("create") || lower.contains("plan")) {
                val durMatch = Regex("(\\d{2,3})\\s*(?:m|min|minutes)").find(lower)?.groupValues?.get(1)?.toIntOrNull()
                val title = extractQuotedOrAfter(userPrompt, listOf("schedule ", "block ", "for ")) ?: "Focused Stone"
                handleTool(
                    "create_time_block",
                    buildJsonObject {
                        put("title", title.take(64))
                        put("durationMinutes", (durMatch ?: 30).coerceIn(10, 120))
                        put("startTime", foundTime ?: firstSlot?.first ?: DateTimeUtils.getCurrentTimeSlot())
                        put("category", "deep-work")
                    },
                    "Place focused block cleanly into open slot"
                )
            }
        }

        if ((lower.contains("add") || lower.contains("create")) && lower.contains("goal")) {
            val title = extractQuotedOrAfter(userPrompt, listOf("goal:", "goal ", "create ", "add ")) ?: "Steady Weekly Focus"
            handleTool(
                "add_goal",
                buildJsonObject {
                    put("title", title.take(80))
                    put("priority", if (lower.contains("high")) "high" else "medium")
                },
                "Add actionable goal"
            )
        }

        if ((lower.contains("add") || lower.contains("create")) && lower.contains("habit")) {
            val title = extractQuotedOrAfter(userPrompt, listOf("habit:", "habit ")) ?: "Evening 5-Min Reset"
            handleTool(
                "add_habit_or_skill",
                buildJsonObject { put("title", title.take(64)); put("nature", "habit") },
                "Create tiny repeatable habit"
            )
        } else if (lower.contains("check in") || lower.contains("log habit") || lower.contains("complete habit")) {
            val candidateHabit = workingState.nodes.firstOrNull { node ->
                node.p != "0" && node.isArchived != true && lower.contains(node.n.lowercase(Locale.US))
            } ?: workingState.nodes.firstOrNull { it.p != "0" && it.isArchived != true }
            if (candidateHabit != null) {
                handleTool("log_habit_checkin", buildJsonObject { put("habitQuery", candidateHabit.id) }, "Log habit check-in")
            }
        }

        if (lower.contains("reminder") && foundTime != null) {
            val title = extractQuotedOrAfter(userPrompt, listOf("reminder:", "reminder ", "remind me to ")) ?: "Gentle Check-in"
            handleTool(
                "create_gentle_reminder",
                buildJsonObject { put("title", title.take(64)); put("timeHm", foundTime); put("deliveryMode", "normal") },
                "Create gentle non-hard reminder"
            )
        }

        if (lower.contains("low energy") || lower.contains("mvd")) {
            val enable = !lower.contains("disable") && !lower.contains("off") && !lower.contains("exit")
            handleTool("update_appearance_or_mvd", buildJsonObject { put("mvdEnabled", enable) }, "Toggle Minimum Viable Day")
        }

        val center = TodayNavigationEngine.buildTodayCommandCenterState(workingState, todayStr = todayStr)
        val atlasSummary = LifeAtlasEngine.buildSummary(workingState, todayStr = todayStr)
        val dueRecall = SpacedRepetitionEngine.getDueLearnedItems(workingState.learnedItems.orEmpty(), todayStr).size
        val summaryReply = buildString {
            appendLine("**${flightMode.label} (${contextBundle.routeFocusSummary})**")
            appendLine("• Today: ${center.stateHeadline} — Next Best: *${center.nextBestStep.title}*")
            if (firstSlot != null) {
                appendLine("• Next free window: **${firstSlot.first}–${firstSlot.second}** (${firstSlot.third}m open)")
            }
            if (dueRecall > 0 || atlasSummary.dueOrOverdueCount > 0) {
                appendLine("• Attention across hubs: $dueRecall due recall card(s), ${atlasSummary.dueOrOverdueCount} due/overdue Life Atlas item(s).")
            }
            if (executed.isNotEmpty()) {
                appendLine("• Auto-executed (${executed.size}): ${executed.joinToString("; ") { it.summary }} (1-tap Undo available).")
            }
            if (proposals.isNotEmpty()) {
                appendLine("• Staged for your approval (${proposals.size}): review diff cards below.")
            }
            if (executed.isEmpty() && proposals.isEmpty()) {
                append("Connect a direct Gemini, OpenAI, Anthropic, or Local key in Provider Vault for natural language reasoning across all 29 tools, or ask me directly to schedule a block, add a goal/habit, or inspect any hub.")
            }
        }.trim()

        return HarnessExecutionOutcome(
            updatedState = if (stateChanged) workingState else null,
            assistantMessage = AgentTurnMessage(
                id = DateTimeUtils.nextUniqueId("amsg", nowMs),
                role = "assistant",
                text = summaryReply,
                flightMode = flightMode,
                providerLabel = DirectAiProviderKind.OFFLINE_PLANNER.label,
                modelId = DirectAiProviderKind.OFFLINE_PLANNER.defaultModelId,
                routeContext = contextBundle.routeFocusSummary,
                traceSteps = traces,
                executedActionIds = executed.map { it.id },
                proposalIds = proposals.map { it.id },
                timestampMs = nowMs
            ),
            newProposals = proposals,
            executedActions = executed,
            hostEffects = hostEffects
        )
    }

    internal fun validateSafetyBoundary(toolName: String, args: JsonObject): String? {
        if (McpProtocolKernel.isHardAlarmMutationAttempt(toolName, args)) {
            return "Hard wake-up and medicine alarms are protected on-device and cannot be altered or silenced by AI."
        }
        return null
    }

    private fun buildFallbackSummaryFromTrace(
        flightMode: AgentFlightMode,
        traces: List<AgentStepTrace>,
        executed: List<AgentExecutedActionRecord>,
        proposals: List<AgentPendingActionProposal>
    ): String = buildString {
        appendLine("Completed ${flightMode.label} pass (${traces.size} steps).")
        if (executed.isNotEmpty()) appendLine("Applied: ${executed.joinToString("; ") { it.summary }}.")
        if (proposals.isNotEmpty()) append("Staged ${proposals.size} change(s) ready for approval.")
    }.trim()

    private fun extractQuotedOrAfter(raw: String, prefixes: List<String>): String? {
        Regex("\"([^\"]{2,64})\"").find(raw)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
        val lower = raw.lowercase(Locale.US)
        prefixes.forEach { p ->
            val idx = lower.indexOf(p)
            if (idx >= 0) {
                val tail = raw.substring(idx + p.length).trim().trim('.', '!', '?')
                if (tail.isNotBlank()) return tail.take(64)
            }
        }
        return null
    }
}
