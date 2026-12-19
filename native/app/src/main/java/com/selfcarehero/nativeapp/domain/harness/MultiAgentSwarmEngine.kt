package com.selfcarehero.nativeapp.domain.harness

import com.selfcarehero.nativeapp.domain.AgentExecutedActionRecord
import com.selfcarehero.nativeapp.domain.AgentFlightMode
import com.selfcarehero.nativeapp.domain.AgentPendingActionProposal
import com.selfcarehero.nativeapp.domain.AgentStepTrace
import com.selfcarehero.nativeapp.domain.AgentTurnMessage
import com.selfcarehero.nativeapp.domain.AiContextGraphBundle
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.CairnAgentHarnessEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DirectAiProviderKind
import com.selfcarehero.nativeapp.domain.HarnessExecutionOutcome
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Multi-Agent Tool-Calling Squad Orchestrator.
 *
 * Chains specialized Cairn agent roles (`Planner`, `Habit Debugger`, `Learning Companion`,
 * `Plugin Architect`, `Daily Coach`, `Safe Auditor`) over a shared blackboard:
 * - Each specialist gets the user goal + prior agents' findings + relevant tool traces.
 * - Duplicate/cycle tool-call fingerprints are deduplicated across the entire squad.
 * - Hard wake-up/medicine alarms stay unconditionally immutable.
 * - Safe Auditor always closes the squad read-only to catch overload or unsafe proposals.
 */

enum class AgentSquadPreset(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val roles: List<AgentRolePreset>
) {
    PLAN_AND_AUDIT(
        id = "plan_audit",
        label = "Plan & Audit Squad",
        shortLabel = "Plan+Audit",
        description = "Planner builds your schedule, Habit Debugger checks friction, Safe Auditor verifies safety & realism.",
        roles = listOf(AgentRolePreset.PLANNER, AgentRolePreset.HABIT_DEBUGGER, AgentRolePreset.SAFE_AUDITOR)
    ),
    DEEP_STUDY(
        id = "deep_study",
        label = "Study Squad",
        shortLabel = "Study",
        description = "Learning Companion reviews recall gaps, Planner slots focused blocks, Safe Auditor guards rest buffers.",
        roles = listOf(AgentRolePreset.LEARNING_COMPANION, AgentRolePreset.PLANNER, AgentRolePreset.SAFE_AUDITOR)
    ),
    PLUGIN_BUILD(
        id = "plugin_build",
        label = "Plugin Builder Squad",
        shortLabel = "Builder",
        description = "Plugin Architect drafts a Studio V3 blueprint, Safe Auditor verifies permissions and zero unsafe patterns.",
        roles = listOf(AgentRolePreset.PLUGIN_ARCHITECT, AgentRolePreset.SAFE_AUDITOR)
    ),
    WHOLE_LIFE(
        id = "whole_life",
        label = "Whole-Life Council",
        shortLabel = "Council",
        description = "Coach picks the lever, Habit Debugger removes friction, Planner places time blocks, Safe Auditor synthesizes.",
        roles = listOf(
            AgentRolePreset.DAILY_COACH,
            AgentRolePreset.HABIT_DEBUGGER,
            AgentRolePreset.PLANNER,
            AgentRolePreset.SAFE_AUDITOR
        )
    );

    companion object {
        fun fromId(raw: String?): AgentSquadPreset? =
            entries.firstOrNull { it.id.equals(raw?.trim(), ignoreCase = true) || it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

object MultiAgentSwarmEngine {

    fun runSquad(
        squad: AgentSquadPreset,
        initialState: AppState,
        userPrompt: String,
        flightMode: AgentFlightMode,
        providerKind: DirectAiProviderKind,
        baseUrl: String,
        modelId: String,
        apiKey: String,
        contextBundle: AiContextGraphBundle,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        cancelFlag: AtomicBoolean = AtomicBoolean(false),
        deniedFeedback: List<DeniedActionFeedback> = emptyList(),
        openCodeUsername: String = "",
        openCodePassword: String = "",
        httpExecutor: ((url: String, headers: Map<String, String>, body: String, cancelFlag: AtomicBoolean) -> Result<String>)? = null
    ): HarnessExecutionOutcome {
        val cleanGoal = userPrompt.trim().ifBlank { "Build a realistic, low-friction plan for today." }
        var workingState = initialState
        var stateChanged = false
        val combinedTraces = mutableListOf<AgentStepTrace>()
        val combinedExecuted = mutableListOf<AgentExecutedActionRecord>()
        val combinedProposals = mutableListOf<AgentPendingActionProposal>()
        val combinedHostEffects = mutableListOf<com.selfcarehero.nativeapp.domain.AgentHostEffect>()
        val blackboardEntries = mutableListOf<String>()
        val seenProposalKeys = mutableSetOf<String>()
        var lastError: String? = null
        var lastModel = modelId

        // In squads, keep writes staged for human review unless the user explicitly picked FREEFALL
        val effectiveMode = if (flightMode == AgentFlightMode.FREEFALL) AgentFlightMode.FREEFALL else AgentFlightMode.OPENSKY

        squad.roles.forEachIndexed { idx, role ->
            if (cancelFlag.get()) {
                combinedTraces += AgentStepTrace(
                    stepIndex = combinedTraces.size + 1,
                    phase = "blocked",
                    toolName = role.id,
                    summary = "[${role.shortLabel}] Cancelled before starting.",
                    ok = false
                )
                return@forEachIndexed
            }

            val rolePrompt = buildString {
                appendLine("Squad: ${squad.label} — Step ${idx + 1}/${squad.roles.size} (${role.label})")
                appendLine("Primary User Goal: $cleanGoal")
                if (blackboardEntries.isNotEmpty()) {
                    appendLine()
                    appendLine("Shared Blackboard (findings from earlier squad specialists):")
                    blackboardEntries.takeLast(3).forEach { appendLine(it.take(900)) }
                }
                if (combinedProposals.isNotEmpty()) {
                    appendLine()
                    appendLine("Already Staged Proposals (do not duplicate):")
                    combinedProposals.takeLast(8).forEach { p ->
                        appendLine("- ${p.toolName}: ${p.summary}")
                    }
                }
                if (role == AgentRolePreset.SAFE_AUDITOR) {
                    appendLine()
                    appendLine("Review the squad's plan strictly read-only. Summarize the best concrete next steps and flag any overload or gaps.")
                }
            }.trim()

            val outcome = CairnAgentHarnessEngine.runAgentLoop(
                initialState = workingState,
                userPrompt = rolePrompt,
                flightMode = if (role == AgentRolePreset.SAFE_AUDITOR) AgentFlightMode.OPENSKY else effectiveMode,
                providerKind = providerKind,
                baseUrl = baseUrl,
                modelId = modelId,
                apiKey = apiKey,
                contextBundle = contextBundle,
                priorConversation = emptyList(),
                todayStr = todayStr,
                nowMs = nowMs + (idx * 100L),
                cancelFlag = cancelFlag,
                deniedFeedback = deniedFeedback,
                preset = role,
                openCodeUsername = openCodeUsername,
                openCodePassword = openCodePassword,
                httpExecutor = httpExecutor
            )

            outcome.updatedState?.let {
                workingState = it
                stateChanged = true
            }
            if (outcome.assistantMessage.modelId.isNotBlank()) {
                lastModel = outcome.assistantMessage.modelId
            }
            outcome.errorBanner?.let { lastError = it }

            outcome.assistantMessage.traceSteps.forEach { st ->
                combinedTraces += st.copy(
                    stepIndex = combinedTraces.size + 1,
                    summary = "[${role.shortLabel}] ${st.summary}"
                )
            }
            combinedExecuted += outcome.executedActions
            combinedHostEffects += outcome.hostEffects

            // Deduplicate proposals across agents by toolName + summary
            outcome.newProposals.forEach { prop ->
                val dedupeKey = "${prop.toolName}::${prop.argsJson}"
                if (seenProposalKeys.add(dedupeKey)) {
                    combinedProposals += prop
                }
            }

            blackboardEntries += "[${role.label}]: ${outcome.assistantMessage.text.trim()}"
        }

        val finalSynthesis = buildString {
            appendLine("## ${squad.label}")
            blackboardEntries.forEach { entry ->
                appendLine()
                appendLine(entry)
            }
            if (combinedProposals.isNotEmpty()) {
                appendLine()
                appendLine("Staged ${combinedProposals.size} unique action(s) in Queue for 1-tap approval.")
            }
        }.trim()

        return HarnessExecutionOutcome(
            updatedState = if (stateChanged) workingState else null,
            assistantMessage = AgentTurnMessage(
                id = DateTimeUtils.nextUniqueId("sqmsg", nowMs),
                role = "assistant",
                text = finalSynthesis,
                flightMode = flightMode,
                providerLabel = "${squad.shortLabel} Squad · ${providerKind.label}",
                modelId = lastModel,
                routeContext = contextBundle.routeFocusSummary,
                traceSteps = combinedTraces,
                executedActionIds = combinedExecuted.map { it.id },
                proposalIds = combinedProposals.map { it.id },
                timestampMs = nowMs
            ),
            newProposals = combinedProposals,
            executedActions = combinedExecuted,
            hostEffects = combinedHostEffects,
            errorBanner = lastError
        )
    }
}
