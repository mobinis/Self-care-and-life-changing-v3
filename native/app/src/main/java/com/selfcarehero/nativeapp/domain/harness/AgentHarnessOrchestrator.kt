package com.selfcarehero.nativeapp.domain.harness

import com.selfcarehero.nativeapp.domain.AgentConversationTurn
import com.selfcarehero.nativeapp.domain.AgentExecutedActionRecord
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AgentPendingActionProposal
import com.selfcarehero.nativeapp.domain.AgentStepTrace
import com.selfcarehero.nativeapp.domain.AgentTurnMessage
import com.selfcarehero.nativeapp.domain.AiContextGraphBundle
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.ParsedToolInvocation
import com.selfcarehero.nativeapp.domain.ToolRiskTier
import com.selfcarehero.nativeapp.domain.WholeAppControlRegistry
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale

/**
 * Open-source-inspired Agent Harness Orchestrator:
 * - Role presets (incl. Plugin Architect that emits Studio V3 blueprints)
 * - Cycle / duplicate-call detector to halt infinite tool loops
 * - Token-budgeted context compaction
 * - Risk-tiered Human-in-the-Loop (HitL) middleware policy
 * - Deny-with-feedback injection so rejected actions teach the next turn
 */

enum class AgentRolePreset(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val recommendedFlightMode: AgentFlightMode,
    val systemInstruction: String
) {
    PLANNER(
        id = "planner",
        label = "Day Planner",
        shortLabel = "Planner",
        description = "Builds realistic time-blocked plans around your free windows and energy.",
        recommendedFlightMode = AgentFlightMode.OPENSKY,
        systemInstruction = "Act as a calm daily planner. Inspect free windows, active habits, and deadlines before proposing time blocks. Keep plans realistic with recovery buffers."
    ),
    DAILY_COACH(
        id = "daily_coach",
        label = "Daily Coach",
        shortLabel = "Coach",
        description = "Helps pick your single highest-leverage next step with zero guilt.",
        recommendedFlightMode = AgentFlightMode.FREEFALL,
        systemInstruction = "Act as a grounded personal coach. Recommend one concrete next step and keep minimum-viable-day options visible when energy is low."
    ),
    HABIT_DEBUGGER(
        id = "habit_debugger",
        label = "Habit Debugger",
        shortLabel = "Habits",
        description = "Spots friction, cue breaks, and oversized habits — suggests tiny repairs.",
        recommendedFlightMode = AgentFlightMode.SPACEDIVE,
        systemInstruction = "Diagnose habit friction using cue, craving, response, and reward mechanics. Inspect streaks and life systems, then propose smaller fallback anchors."
    ),
    LEARNING_COMPANION(
        id = "learning_companion",
        label = "Learning Companion",
        shortLabel = "Learn",
        description = "Connects Feynman notes, due spaced-repetition cards, and study blocks.",
        recommendedFlightMode = AgentFlightMode.OPENSKY,
        systemInstruction = "Help the learner practice active recall, break tricky topics into plain-language summaries, and schedule focused recall blocks."
    ),
    PLUGIN_ARCHITECT(
        id = "plugin_architect",
        label = "Plugin Architect",
        shortLabel = "Builder",
        description = "Designs interactive Studio V3 plugin screens, forms, metrics, and MCP tools.",
        recommendedFlightMode = AgentFlightMode.OPENSKY,
        systemInstruction = """Act as Cairn's Studio V3 Plugin Architect. Output a valid JSON blueprint fenced with ```cairn_studio_blueprint containing {"studioVersion":3,"name":"...","summary":"...","screens":[{"id":"home","title":"...","nodes":[{"id":"n1","type":"metric","label":"...","props":{"value":"0","unit":"today"}}]}]}. Never emit JavaScript, Kotlin, HTML, or shell commands."""
    ),
    SAFE_AUDITOR(
        id = "safe_auditor",
        label = "Safe Auditor",
        shortLabel = "Audit",
        description = "Read-only analyst across Today, Goals, Systems, and Plugins. Never mutates data.",
        recommendedFlightMode = AgentFlightMode.SPACEDIVE,
        systemInstruction = "Operate strictly read-only. Inspect cross-hub data, identify gaps or overloaded days, and provide a concise action checklist without calling mutating tools."
    );

    companion object {
        fun fromId(raw: String?): AgentRolePreset? =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
    }
}

enum class HitlDecisionKind {
    ALLOW_READ,
    AUTO_EXECUTE,
    STAGE_FOR_APPROVAL,
    BLOCKED_SAFETY,
    BLOCKED_ROLE_POLICY,
    BLOCKED_PERMISSION
}

data class HitlGateDecision(
    val kind: HitlDecisionKind,
    val reason: String
)

@Serializable
data class DeniedActionFeedback(
    val proposalId: String,
    val toolName: String,
    val userReason: String,
    val timestampMs: Long = 0L
)

object AgentHarnessOrchestrator {
    private const val MAX_HISTORY_TURNS = 8
    private const val MAX_TOOL_RESULT_CHARS = 1600

    /**
     * Computes a deterministic, key-order-independent call fingerprint for cycle/duplicate detection.
     */
    fun fingerprintCall(call: ParsedToolInvocation): String {
        val canonicalArgs = canonicalizeJson(call.args)
        return "${call.name.trim().lowercase(Locale.US)}::$canonicalArgs"
    }

    private fun canonicalizeJson(el: kotlinx.serialization.json.JsonElement): String = when (el) {
        is JsonObject -> el.keys.sorted().joinToString(prefix = "{", postfix = "}", separator = ",") { k ->
            "${CloudAiHubEngine.hubJson.encodeToString(JsonPrimitive.serializer(), JsonPrimitive(k))}:${canonicalizeJson(el.getValue(k))}"
        }
        is kotlinx.serialization.json.JsonArray -> el.joinToString(prefix = "[", postfix = "]", separator = ",") { item ->
            canonicalizeJson(item)
        }
        else -> CloudAiHubEngine.hubJson.encodeToString(kotlinx.serialization.json.JsonElement.serializer(), el)
    }

    /**
     * Detects duplicate calls within the current loop window to prevent runaway LLM loops.
     */
    fun isDuplicateCall(
        call: ParsedToolInvocation,
        seenFingerprints: MutableSet<String>
    ): Boolean {
        val fp = fingerprintCall(call)
        return !seenFingerprints.add(fp)
    }

    /**
     * Central Human-in-the-Loop middleware policy matrix.
     */
    fun evaluateHitlGate(
        tool: McpToolDescriptor,
        args: JsonObject,
        flightMode: AgentFlightMode,
        preset: AgentRolePreset,
        grantedCapsByPlugin: Map<String, Set<String>> = emptyMap()
    ): HitlGateDecision {
        // 1. Hard wake-up and medicine alarm lock (unconditional)
        if (McpProtocolKernel.isHardAlarmMutationAttempt(tool.name, args)) {
            return HitlGateDecision(
                HitlDecisionKind.BLOCKED_SAFETY,
                "Hard wake-up and medicine alarms are permanently protected from AI modification."
            )
        }

        // 2. Plugin capability permission check
        if (tool.source == "plugin" && tool.pluginId != null) {
            val req = tool.requiredCapability.orEmpty()
            val granted = grantedCapsByPlugin[tool.pluginId].orEmpty()
            if (req.isNotBlank() && req != "plugin.storage" && req !in granted) {
                return HitlGateDecision(
                    HitlDecisionKind.BLOCKED_PERMISSION,
                    "Plugin '${tool.pluginName ?: tool.pluginId}' needs permission '$req' granted first."
                )
            }
        }

        // 3. Safe Auditor strictly enforces read-only
        if (preset == AgentRolePreset.SAFE_AUDITOR && tool.riskTier != ToolRiskTier.READ_ONLY) {
            return HitlGateDecision(
                HitlDecisionKind.BLOCKED_ROLE_POLICY,
                "Safe Auditor mode is read-only — switch presets to propose changes."
            )
        }

        // 4. Risk-tiered policy
        return when (tool.riskTier) {
            ToolRiskTier.READ_ONLY -> HitlGateDecision(HitlDecisionKind.ALLOW_READ, "Safe read-only inspection.")
            ToolRiskTier.LOW_RISK -> {
                if (flightMode == AgentFlightMode.FREEFALL) {
                    HitlGateDecision(HitlDecisionKind.AUTO_EXECUTE, "Freefall mode runs low-risk edits with Undo.")
                } else {
                    HitlGateDecision(HitlDecisionKind.STAGE_FOR_APPROVAL, "Staged for 1-tap approval.")
                }
            }
            ToolRiskTier.CONSEQUENTIAL,
            ToolRiskTier.SENSITIVE -> HitlGateDecision(
                HitlDecisionKind.STAGE_FOR_APPROVAL,
                "Requires explicit approval before changing your data."
            )
        }
    }

    /**
     * Compacts conversation history to stay within local/small-model token budgets
     * while preserving recent turns and user feedback on denied proposals.
     */
    fun compactConversation(
        turns: List<AgentConversationTurn>,
        maxTurns: Int = MAX_HISTORY_TURNS
    ): List<AgentConversationTurn> {
        if (turns.size <= maxTurns) return turns.map { compactToolResults(it) }
        val head = turns.take(1).map { compactToolResults(it) }
        val tail = turns.takeLast(maxTurns - 1).map { compactToolResults(it) }
        return head + tail
    }

    private fun compactToolResults(turn: AgentConversationTurn): AgentConversationTurn {
        if (turn.role != "tool_result" || turn.toolResults.isEmpty()) return turn
        val compacted = turn.toolResults.map { env ->
            val raw = CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), env.resultJson)
            if (raw.length <= MAX_TOOL_RESULT_CHARS) env
            else env.copy(
                resultJson = buildJsonObject {
                    put("compacted", true)
                    put("preview", raw.take(MAX_TOOL_RESULT_CHARS - 80) + "…")
                }
            )
        }
        return turn.copy(toolResults = compacted)
    }

    fun buildPresetSystemPrompt(
        preset: AgentRolePreset,
        flightMode: AgentFlightMode,
        contextBundle: AiContextGraphBundle,
        deniedFeedback: List<DeniedActionFeedback> = emptyList(),
        pluginToolCount: Int = 0
    ): String = buildString {
        appendLine("You are Cairn Co-Pilot — Preset: ${preset.label}.")
        appendLine(preset.systemInstruction)
        appendLine("Autonomy mode: ${flightMode.label} (${flightMode.shortSummary}).")
        appendLine("Available tools: ${WholeAppControlRegistry.TOOLS.size} built-in + $pluginToolCount plugin MCP tools.")
        appendLine("SAFETY: Never alter hard alarms (deliveryMode='hard'). Never invent data missing from context or tool outputs.")
        if (deniedFeedback.isNotEmpty()) {
            appendLine()
            appendLine("Recent user feedback on denied actions (adapt your next proposal):")
            deniedFeedback.takeLast(4).forEach { fb ->
                appendLine("- Denied `${fb.toolName}`: ${fb.userReason.ifBlank { "No reason given" }}")
            }
        }
        appendLine()
        appendLine(contextBundle.promptPrefix)
    }.trim()

    fun stageProposalFromCall(
        call: ParsedToolInvocation,
        tool: McpToolDescriptor,
        nowMs: Long = System.currentTimeMillis(),
        index: Int = 0
    ): AgentPendingActionProposal {
        val summary = if (tool.source == "builtin") {
            WholeAppControlRegistry.describeArgumentsSummary(call.name, call.args)
        } else {
            "Run ${tool.title}"
        }
        return AgentPendingActionProposal(
            id = DateTimeUtils.nextUniqueId("mcp_prop", nowMs + index),
            toolName = call.name,
            category = tool.category,
            riskTier = tool.riskTier,
            summary = summary,
            rationale = call.rationale,
            argsJson = CloudAiHubEngine.hubJson.encodeToString(JsonObject.serializer(), call.args),
            status = "pending",
            createdAtMs = nowMs
        )
    }

    fun buildDenyFeedbackEntry(
        proposal: AgentPendingActionProposal,
        reason: String,
        nowMs: Long = System.currentTimeMillis()
    ): DeniedActionFeedback = DeniedActionFeedback(
        proposalId = proposal.id,
        toolName = proposal.toolName,
        userReason = reason.trim().take(240),
        timestampMs = nowMs
    )
}
