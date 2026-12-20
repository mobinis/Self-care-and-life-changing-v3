package com.selfcarehero.nativeapp.domain

import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Json
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Validator
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Cairn Zero-API Manual AI Handoff & Local Action Harness.
 *
 * Design principles:
 * - Zero API keys, zero provider API endpoints, zero scraping, zero browser automation,
 *   and zero stored third-party credentials.
 * - Honest manual handoff: Cairn prepares a privacy-filtered brief that the user reviews
 *   and manually shares/copies/opens in any consumer AI website or app. The user pastes or
 *   imports the reply back into Cairn's local action harness.
 * - Strict typed schema validation, risk-tiered approvals, optional pre-approval for
 *   user-selected LOW_RISK actions only, full action history, and genuine undo where reversible.
 * - Preserves legacy Cloud AI Hub conversations and redactions via lossless migration.
 */

enum class ManualAiIntent(
    val id: String,
    val label: String,
    val subtitle: String,
    val promptGuidance: String
) {
    TURN_GOAL_INTO_PLAN(
        id = "turn_goal_into_plan",
        label = "Goal to Plan",
        subtitle = "Break a goal into milestones, time blocks, and habits.",
        promptGuidance = "Turn the user's goal into a concrete, realistic Cairn plan using create_goal, create_timeblock, and create_habit actions."
    ),
    PLAN_DAY_BLOCKS(
        id = "plan_day_blocks",
        label = "Plan My Day",
        subtitle = "Arrange realistic time blocks with recovery buffers.",
        promptGuidance = "Organize today's or tomorrow's schedule with realistic time blocks and gentle buffers using create_timeblock or reschedule_timeblock."
    ),
    HABITS_AND_ROUTINES(
        id = "habits_and_routines",
        label = "Habits & Routines",
        subtitle = "Design sustainable habits or a resilient Life System.",
        promptGuidance = "Propose sustainable habits (create_habit) or a full tiered Life System with minimum/standard/recovery steps (create_life_system)."
    ),
    LEARNING_PLAN(
        id = "learning_plan",
        label = "Learning Plan",
        subtitle = "Create study takeaways, recall cards, and focus sessions.",
        promptGuidance = "Propose spaced-repetition learning items (create_learning_item) and matching study blocks (create_timeblock)."
    ),
    ANALYZE_DATA(
        id = "analyze_data",
        label = "Find Patterns",
        subtitle = "Spot trends in the Cairn data you deliberately select.",
        promptGuidance = "Analyze only the explicitly shared data, explain observed patterns plainly, and optionally propose a concise save_insight_note or small schedule/habit adjustment."
    ),
    DESIGN_PLUGIN(
        id = "design_plugin",
        label = "Design Plugin",
        subtitle = "Draft or upgrade a multi-screen declarative Cairn workspace.",
        promptGuidance = "Propose a declarative Plugin Workspace v2 package using propose_plugin_workspace with screens, collections, workflows, and minimal requestedCapabilities. Never include scripts, HTML, JavaScript, or code."
    ),
    REFLECT_AND_RECOVER(
        id = "reflect_and_recover",
        label = "Reflect & Recover",
        subtitle = "Create calm recovery steps or urge-surfing plans.",
        promptGuidance = "Help the user step back calmly and optionally propose a gentle recovery plan (create_urge_recovery_plan) or reflection insight note (save_insight_note)."
    ),
    FREEFORM(
        id = "freeform",
        label = "Open Co-Pilot",
        subtitle = "Ask anything across goals, tasks, learning, or plugins.",
        promptGuidance = "Help the user thoughtfully across Cairn and only include actions in cairn_action_plan that directly match what the user asked for."
    );

    companion object {
        fun fromId(id: String): ManualAiIntent = entries.firstOrNull { it.id == id } ?: FREEFORM
    }
}

enum class ActionRiskTier(val id: String, val label: String, val allowPreApproval: Boolean) {
    LOW_RISK("low_risk", "Low Risk", allowPreApproval = true),
    CONSEQUENTIAL("consequential", "Consequential", allowPreApproval = false),
    SENSITIVE("sensitive", "Sensitive", allowPreApproval = false);

    companion object {
        fun fromId(id: String): ActionRiskTier = entries.firstOrNull { it.id == id } ?: CONSEQUENTIAL
    }
}

@Serializable
data class ManualAiConsumerShortcut(
    val id: String,
    val name: String,
    val url: String,
    val note: String = "Opens in your browser. Free third-party service terms may change."
)

@Serializable
data class ManualAiContextSelection(
    val includeTodaySummary: Boolean = true,
    val includeGoals: Boolean = false,
    val includeTimeBlocks: Boolean = false,
    val includeHabitsAndRoutines: Boolean = false,
    val includeLearning: Boolean = false,
    val includeRemindersSummary: Boolean = false,
    val includeInsightsSummary: Boolean = false,
    val includeInstalledPluginSchemas: Boolean = false,
    val includeBecoming: Boolean = false,
    // Private journals are ALWAYS excluded unless the user explicitly selects specific entry IDs.
    val selectedJournalEntryIds: List<String> = emptyList(),
    val customRedactions: List<String> = emptyList()
)

@Serializable
data class PreparedContextSection(
    val id: String,
    val title: String,
    val summary: String,
    val previewText: String,
    val redactedMatches: Int = 0
)

data class PreparedAiHandoffBrief(
    val intent: ManualAiIntent,
    val userGoal: String,
    val fullBriefText: String,
    val contextOnlyText: String,
    val includedSections: List<PreparedContextSection>,
    val excludedByDefault: List<String>,
    val totalRedactedCount: Int,
    val byteSize: Int,
    val disclosureNote: String
)

@Serializable
data class CairnActionCapabilitySpec(
    val type: String,
    val label: String,
    val category: String,
    val riskTier: String,
    val reversible: Boolean,
    val description: String,
    val requiredParams: List<String>
)

@Serializable
data class ProposedCairnAction(
    val id: String,
    val actionType: String,
    val title: String,
    val summary: String,
    val rationale: String = "",
    val riskTier: String = ActionRiskTier.CONSEQUENTIAL.id,
    val reversible: Boolean = true,
    val params: Map<String, String> = emptyMap(),
    val pluginPackageJson: String? = null,
    val status: String = "pending_approval", // pending_approval | applied | rejected | failed | undone
    val resultMessage: String? = null,
    val historyEntryId: String? = null
)

@Serializable
data class ActionUndoRecord(
    val kind: String, // remove_goal | restore_goal | remove_timeblock | restore_timeblock | remove_habit | remove_event | remove_life_system | remove_learning | remove_reminder | remove_urge | remove_insight_note | non_reversible
    val targetId: String = "",
    val previousJson: String? = null,
    val extraTimestamp: Long = 0L
)

@Serializable
data class HarnessActionHistoryEntry(
    val id: String,
    val proposalId: String,
    val actionType: String,
    val title: String,
    val summary: String,
    val riskTier: String,
    val outcome: String, // applied | auto_applied | rejected | failed | undone
    val detail: String,
    val timestampMs: Long,
    val reversible: Boolean = false,
    val undoneAtMs: Long? = null,
    val undoRecord: ActionUndoRecord? = null
)

@Serializable
data class ManualAiNoteRecord(
    val id: String,
    val title: String,
    val body: String,
    val tags: List<String> = emptyList(),
    val createdAtMs: Long = 0L
)

@Serializable
data class ManualAiThreadEntry(
    val id: String,
    val role: String, // "user_brief" | "ai_reply" | "system"
    val text: String,
    val timestampMs: Long,
    val sourceLabel: String = "",
    val migratedFromLegacy: Boolean = false
)

@Serializable
data class PreApprovalPolicy(
    val preApprovedLowRiskActionTypes: List<String> = emptyList()
)

@Serializable
data class ManualAiHandoffSessionState(
    val schemaVersion: Int = 2,
    val selectedIntentId: String = ManualAiIntent.FREEFORM.id,
    val draftGoal: String = "",
    val contextSelection: ManualAiContextSelection = ManualAiContextSelection(),
    val shortcuts: List<ManualAiConsumerShortcut> = ManualAiHandoffEngine.DEFAULT_SHORTCUTS,
    val preApprovalPolicy: PreApprovalPolicy = PreApprovalPolicy(),
    val lastPreparedBrief: String = "",
    val pendingRawReply: String = "",
    val threadEntries: List<ManualAiThreadEntry> = emptyList(),
    val proposals: List<ProposedCairnAction> = emptyList(),
    val actionHistory: List<HarnessActionHistoryEntry> = emptyList(),
    val savedInsightNotes: List<ManualAiNoteRecord> = emptyList(),
    val legacyMigrated: Boolean = false
)

data class AiReplyParseResult(
    val ok: Boolean,
    val assistantSummary: String = "",
    val proposals: List<ProposedCairnAction> = emptyList(),
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val repairPrompt: String? = null
)

data class ActionExecutionOutcome(
    val ok: Boolean,
    val nextAppState: AppState,
    val nextSession: ManualAiHandoffSessionState,
    val message: String,
    val handoffPluginDraft: PluginWorkspaceV2Package? = null
)

data class ActionUndoOutcome(
    val ok: Boolean,
    val nextAppState: AppState,
    val nextSession: ManualAiHandoffSessionState,
    val message: String
)

object ManualAiHandoffEngine {

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        isLenient = true
        explicitNulls = false
    }

    const val MANUAL_HANDOFF_DISCLOSURE =
        "Manual handoff only: Cairn never sends your data automatically, never asks for API keys or third-party passwords, and external AI cannot call Cairn tools directly. External free AI services are independent and their free limits may change."

    val ALWAYS_EXCLUDED_FROM_BRIEF: List<String> = listOf(
        "PIN hashes, lock settings & biometric state",
        "Encrypted Vault archives & recovery passphrases",
        "Passwords, API keys & auth tokens",
        "Phone alarm internals & Direct Boot alarm codecs",
        "Private Journal entries (unless you explicitly select a specific entry)"
    )

    val DEFAULT_SHORTCUTS: List<ManualAiConsumerShortcut> = listOf(
        ManualAiConsumerShortcut(
            id = "chatgpt",
            name = "ChatGPT",
            url = "https://chatgpt.com",
            note = "Opens in your browser. Free access is controlled by OpenAI and may change."
        ),
        ManualAiConsumerShortcut(
            id = "claude",
            name = "Claude",
            url = "https://claude.ai",
            note = "Opens in your browser. Free access is controlled by Anthropic and may change."
        ),
        ManualAiConsumerShortcut(
            id = "gemini",
            name = "Gemini",
            url = "https://gemini.google.com",
            note = "Opens in your browser. Free access is controlled by Google and may change."
        ),
        ManualAiConsumerShortcut(
            id = "perplexity",
            name = "Perplexity",
            url = "https://www.perplexity.ai",
            note = "Opens in your browser. Free access is controlled by Perplexity and may change."
        )
    )

    val CAPABILITY_REGISTRY: List<CairnActionCapabilitySpec> = listOf(
        CairnActionCapabilitySpec(
            type = "create_goal",
            label = "Create Goal",
            category = "Goals",
            riskTier = ActionRiskTier.LOW_RISK.id,
            reversible = true,
            description = "Add a new connected goal with priority and optional target date.",
            requiredParams = listOf("title")
        ),
        CairnActionCapabilitySpec(
            type = "update_goal",
            label = "Update Existing Goal",
            category = "Goals",
            riskTier = ActionRiskTier.CONSEQUENTIAL.id,
            reversible = true,
            description = "Edit title, priority, status, progress, or target date of an existing goal.",
            requiredParams = listOf("goalId")
        ),
        CairnActionCapabilitySpec(
            type = "create_timeblock",
            label = "Add Time Block",
            category = "Schedule",
            riskTier = ActionRiskTier.LOW_RISK.id,
            reversible = true,
            description = "Schedule a time block with start time, duration, and category.",
            requiredParams = listOf("title", "startTime")
        ),
        CairnActionCapabilitySpec(
            type = "reschedule_timeblock",
            label = "Reschedule Time Block",
            category = "Schedule",
            riskTier = ActionRiskTier.CONSEQUENTIAL.id,
            reversible = true,
            description = "Move or resize an existing scheduled time block.",
            requiredParams = listOf("blockId", "startTime")
        ),
        CairnActionCapabilitySpec(
            type = "create_habit",
            label = "Create Habit / Skill",
            category = "Habits",
            riskTier = ActionRiskTier.LOW_RISK.id,
            reversible = true,
            description = "Add a new habit or skill with an optional if-then anchor and routine time.",
            requiredParams = listOf("name")
        ),
        CairnActionCapabilitySpec(
            type = "log_habit_checkin",
            label = "Log Habit Check-In",
            category = "Habits",
            riskTier = ActionRiskTier.LOW_RISK.id,
            reversible = true,
            description = "Record a completion event for an existing habit.",
            requiredParams = listOf("habitId")
        ),
        CairnActionCapabilitySpec(
            type = "create_life_system",
            label = "Create Life System / Routine",
            category = "Routines",
            riskTier = ActionRiskTier.CONSEQUENTIAL.id,
            reversible = true,
            description = "Create a tiered Life System with minimum, standard, and recovery actions.",
            requiredParams = listOf("name", "minimumTitle", "standardTitle")
        ),
        CairnActionCapabilitySpec(
            type = "create_learning_item",
            label = "Add Learning / Recall Item",
            category = "Learning",
            riskTier = ActionRiskTier.LOW_RISK.id,
            reversible = true,
            description = "Save a concept, takeaway, and active-recall prompt to Cairn Learning.",
            requiredParams = listOf("title", "takeaway")
        ),
        CairnActionCapabilitySpec(
            type = "create_non_alarm_reminder",
            label = "Create Soft Reminder",
            category = "Reminders",
            riskTier = ActionRiskTier.CONSEQUENTIAL.id,
            reversible = true,
            description = "Add a gentle in-app reminder (never modifies protected wake-up or medicine alarms).",
            requiredParams = listOf("title", "timeHm")
        ),
        CairnActionCapabilitySpec(
            type = "create_urge_recovery_plan",
            label = "Save Recovery / Urge Plan",
            category = "Recovery",
            riskTier = ActionRiskTier.LOW_RISK.id,
            reversible = true,
            description = "Log a structured trigger, urge intensity, and calm recovery choice.",
            requiredParams = listOf("trigger", "choice")
        ),
        CairnActionCapabilitySpec(
            type = "save_insight_note",
            label = "Save Pattern / Insight Note",
            category = "Insights",
            riskTier = ActionRiskTier.LOW_RISK.id,
            reversible = true,
            description = "Save an AI-assisted pattern summary to your Co-Pilot notes without touching private journals.",
            requiredParams = listOf("title", "body")
        ),
        CairnActionCapabilitySpec(
            type = "create_becoming_practice_draft",
            label = "Add Becoming Practice Draft",
            category = "Becoming",
            riskTier = ActionRiskTier.LOW_RISK.id,
            reversible = true,
            description = "Add a small observable practice with a minimum and standard version to an active Becoming pathway.",
            requiredParams = listOf("pathwayQuery", "title", "minimumAction", "standardAction")
        ),
        CairnActionCapabilitySpec(
            type = "propose_plugin_workspace",
            label = "Open Plugin Workspace Draft",
            category = "Plugins",
            riskTier = ActionRiskTier.SENSITIVE.id,
            reversible = false,
            description = "Validate a declarative Plugin Workspace v2 package and open it in Visual Studio for review before installation.",
            requiredParams = listOf("pluginPackage")
        )
    )

    private val capabilityByType: Map<String, CairnActionCapabilitySpec> =
        CAPABILITY_REGISTRY.associateBy { it.type }

    private val secretRedactionPatterns = listOf(
        Regex("\\bAIza[0-9A-Za-z_-]{20,}\\b"),
        Regex("\\bsk-(?:proj-|ant-)?[0-9A-Za-z_-]{16,}\\b"),
        Regex("\\bgh[pousr]_[0-9A-Za-z_]{16,}\\b"),
        Regex("\\bBearer\\s+[0-9A-Za-z._-]{12,}\\b", RegexOption.IGNORE_CASE),
        Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}"),
        Regex("\\b(?:pin|passcode|password)\\s*[:=]\\s*\\S+", RegexOption.IGNORE_CASE)
    )

    private val forbiddenReplyPatterns = listOf(
        "<script",
        "javascript:",
        "vbscript:",
        "eval(",
        "runtime.getruntime",
        "processbuilder",
        "dexclassloader",
        "system.loadlibrary",
        "cairn.read.journal_private",
        "pin.read",
        "alarm.bypass",
        "vault.export",
        "filesystem.write",
        "shell.exec"
    )

    fun capabilitySpec(type: String): CairnActionCapabilitySpec? = capabilityByType[type.trim().lowercase(Locale.ROOT)]

    fun isSafeExternalWebUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isBlank() || clean.length > 512) return false
        val normalized = SafeExternalLinkPolicy.normalizeSafeHttpUrl(clean) ?: return false
        val uri = runCatching { URI(normalized) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "https") return false
        if (!uri.userInfo.isNullOrBlank()) return false
        if (host == "localhost" || host == "127.0.0.1" || host.endsWith(".local")) return false
        return host.contains('.')
    }

    fun canAutoApply(proposal: ProposedCairnAction, policy: PreApprovalPolicy): Boolean {
        val spec = capabilitySpec(proposal.actionType) ?: return false
        val tier = ActionRiskTier.fromId(spec.riskTier)
        if (!tier.allowPreApproval) return false
        return spec.type in policy.preApprovedLowRiskActionTypes
    }

    fun toggleLowRiskPreApproval(
        policy: PreApprovalPolicy,
        actionType: String
    ): Pair<PreApprovalPolicy, String?> {
        val spec = capabilitySpec(actionType)
            ?: return policy to "Unknown action type '$actionType'."
        val tier = ActionRiskTier.fromId(spec.riskTier)
        if (!tier.allowPreApproval) {
            return policy to "'${spec.label}' is ${tier.label} and always requires your direct confirmation."
        }
        val current = policy.preApprovedLowRiskActionTypes.toMutableSet()
        val added = current.add(spec.type)
        if (!added) current.remove(spec.type)
        return policy.copy(preApprovedLowRiskActionTypes = current.sorted()) to null
    }

    fun migrateFromLegacyCloudSession(
        legacy: CloudAiHubSessionState,
        existing: ManualAiHandoffSessionState = ManualAiHandoffSessionState()
    ): ManualAiHandoffSessionState {
        if (existing.legacyMigrated) return existing
        val migratedEntries = legacy.messages.map { msg ->
            ManualAiThreadEntry(
                id = "migrated_${msg.id}",
                role = when (msg.role) {
                    "user" -> "user_brief"
                    "assistant" -> "ai_reply"
                    else -> "system"
                },
                text = msg.text,
                timestampMs = msg.timestamp,
                sourceLabel = listOfNotNull(msg.providerId, msg.modelId).joinToString(" / ").ifBlank { "Previous AI Hub" },
                migratedFromLegacy = true
            )
        }
        val mergedThread = (migratedEntries + existing.threadEntries)
            .distinctBy { it.id }
            .sortedBy { it.timestampMs }
            .takeLast(80)
        val mergedRedactions = (existing.contextSelection.customRedactions + legacy.contextPolicy.customRedactions)
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinct()
            .take(25)
        val nextContext = existing.contextSelection.copy(
            includeTodaySummary = legacy.contextPolicy.includeTodaySummary,
            includeGoals = existing.contextSelection.includeGoals || legacy.contextPolicy.includeGoalsAndRoadmap,
            includeHabitsAndRoutines = existing.contextSelection.includeHabitsAndRoutines || legacy.contextPolicy.includeHabitsAndSkills,
            includeTimeBlocks = existing.contextSelection.includeTimeBlocks || legacy.contextPolicy.includeTimeBlocks,
            customRedactions = mergedRedactions
        )
        return existing.copy(
            draftGoal = existing.draftGoal.ifBlank { legacy.draftPrompt },
            contextSelection = nextContext,
            threadEntries = mergedThread,
            legacyMigrated = true
        )
    }

    fun redactText(input: String, customTerms: List<String> = emptyList()): Pair<String, Int> {
        var text = input.replace("\u0000", "")
        var count = 0
        secretRedactionPatterns.forEach { rx ->
            text = rx.replace(text) {
                count += 1
                "[REDACTED]"
            }
        }
        customTerms
            .map { it.trim() }
            .filter { it.length >= 2 }
            .sortedByDescending { it.length }
            .forEach { term ->
                val rx = Regex(Regex.escape(term), RegexOption.IGNORE_CASE)
                text = rx.replace(text) {
                    count += 1
                    "[REDACTED]"
                }
            }
        return text to count
    }

    fun buildPrivacyFilteredBrief(
        state: AppState,
        intent: ManualAiIntent,
        userGoal: String,
        selection: ManualAiContextSelection,
        installedPluginsSummary: List<String> = emptyList(),
        todayIso: String = DateTimeUtils.todayStr()
    ): PreparedAiHandoffBrief {
        val cleanGoal = sanitizeText(userGoal, 1600, true)
        val sections = mutableListOf<PreparedContextSection>()
        val contextBlocks = mutableListOf<String>()
        var totalRedacted = 0

        fun addSection(id: String, title: String, summary: String, rawBody: String) {
            val (redacted, count) = redactText(rawBody, selection.customRedactions)
            totalRedacted += count
            sections += PreparedContextSection(
                id = id,
                title = title,
                summary = if (count > 0) "$summary ($count redacted)" else summary,
                previewText = redacted,
                redactedMatches = count
            )
            contextBlocks += "### $title\n$redacted"
        }

        if (selection.includeTodaySummary) {
            val todayXp = state.ev.filter { it.d == todayIso }.sumOf { it.x }
            val todayBlocks = state.timeBlocks.orEmpty().filter { it.date == todayIso }
            val doneBlocks = todayBlocks.count { it.completed }
            addSection(
                id = "today_summary",
                title = "Today Overview (Aggregate)",
                summary = "Date, XP, streak & block progress",
                rawBody = "Date: $todayIso\nToday XP: $todayXp\nDaily-3 Streak: ${state.dailyThreeStreak.cur} (Best: ${state.dailyThreeStreak.best})\nLow-Energy MVD Mode: ${if (state.lowEnergyMode) "Active" else "Off"}\nToday Time Blocks: $doneBlocks/${todayBlocks.size} completed"
            )
        }

        if (selection.includeGoals) {
            val activeGoals = state.connectedGoals.orEmpty()
                .filter { it.status != "archived" }
                .take(12)
            val body = if (activeGoals.isEmpty()) {
                "No active goals saved yet."
            } else {
                activeGoals.joinToString("\n") { g ->
                    "- [id=${g.id}] ${g.title} | status=${g.status} | priority=${g.priority} | progress=${g.progressPercent}% | target=${g.targetDate ?: "none"}"
                }
            }
            addSection("goals", "Active Goals", "${activeGoals.size} goal(s)", body)
        }

        if (selection.includeTimeBlocks) {
            val blocks = state.timeBlocks.orEmpty()
                .filter { it.date >= todayIso }
                .take(14)
                .ifEmpty { state.timeBlocks.orEmpty().takeLast(10) }
            val body = if (blocks.isEmpty()) {
                "No scheduled time blocks."
            } else {
                blocks.joinToString("\n") { b ->
                    "- [id=${b.id}] ${b.date} ${b.scheduledTime} (${b.estimatedDurationMinutes}m) ${b.title} [${b.category}] done=${b.completed}"
                }
            }
            addSection("time_blocks", "Scheduled Time Blocks", "${blocks.size} block(s)", body)
        }

        if (selection.includeHabitsAndRoutines) {
            val habits = state.nodes.filter { it.isArchived != true }.take(14)
            val systems = state.systems.orEmpty().filter { it.status != "archived" }.take(8)
            val body = buildString {
                if (habits.isNotEmpty()) {
                    appendLine("Habits & Skills:")
                    habits.forEach { h ->
                        appendLine("- [id=${h.id}] ${h.n} (${h.nature}, time=${h.routineTime ?: "anytime"}, importance=${h.importance})")
                    }
                }
                if (systems.isNotEmpty()) {
                    appendLine("Life Systems:")
                    systems.forEach { s ->
                        appendLine("- [id=${s.id}] ${s.name} | min='${s.minimum.title}' | std='${s.standard.title}'")
                    }
                }
            }.trim().ifBlank { "No active habits or Life Systems yet." }
            addSection("habits_routines", "Habits & Life Systems", "${habits.size} habit(s), ${systems.size} system(s)", body)
        }

        if (selection.includeLearning) {
            val items = state.learnedItems.orEmpty().takeLast(12)
            val body = if (items.isEmpty()) {
                "No learning items saved yet."
            } else {
                items.joinToString("\n") { item ->
                    "- [id=${item.id}] ${item.title} (${item.masteryLevel}, nextReview=${item.nextReviewDate.ifBlank { "unscheduled" }}): ${item.takeaway.take(100)}"
                }
            }
            addSection("learning", "Learning & Recall Items", "${items.size} item(s)", body)
        }

        if (selection.includeRemindersSummary) {
            val reminders = state.rm.filter { it.active != false }.take(10)
            val body = if (reminders.isEmpty()) {
                "No active in-app reminders."
            } else {
                reminders.joinToString("\n") { r ->
                    "- [id=${r.id}] ${r.n} at ${r.tm} (mode=${r.deliveryMode ?: "normal"})"
                }
            }
            addSection("reminders_summary", "In-App Reminders Summary (Non-Alarm)", "${reminders.size} reminder(s)", body)
        }

        if (selection.includeInsightsSummary) {
            val last7Events = state.ev.takeLast(40)
            val totalXpRecent = last7Events.sumOf { it.x }
            val urgesCount = state.urges.size
            val completedBlocks = state.timeBlocks.orEmpty().count { it.completed }
            addSection(
                id = "insights_summary",
                title = "Aggregate Insights Summary",
                summary = "Recent XP, focus completions & recovery counts",
                rawBody = "Recent logged events: ${last7Events.size} ($totalXpRecent XP)\nCompleted time blocks total: $completedBlocks\nUrge-surfing sessions logged: $urgesCount\nWeekly reviews logged: ${state.weeklyReviews.size}"
            )
        }

        if (selection.includeInstalledPluginSchemas && installedPluginsSummary.isNotEmpty()) {
            addSection(
                id = "plugin_schemas",
                title = "Installed Plugin Workspace Schemas",
                summary = "${installedPluginsSummary.size} plugin(s)",
                rawBody = installedPluginsSummary.joinToString("\n")
            )
        }

        if (selection.includeBecoming) {
            val activeCount = state.becomingPathways.orEmpty().count { it.status == "active" }
            addSection(
                id = "becoming_pathways",
                title = "Becoming Pathways (Private Journals Excluded)",
                summary = "$activeCount active pathway(s)",
                rawBody = BecomingEngine.buildAiHandoffSummary(state, includePrivateJournals = false)
            )
        }

        // Private journal entries: ONLY included if user explicitly picked specific entry IDs.
        if (selection.selectedJournalEntryIds.isNotEmpty()) {
            val selectedIds = selection.selectedJournalEntryIds.toSet()
            val chosen = state.jr.filter { it.id in selectedIds }.take(3)
            if (chosen.isNotEmpty()) {
                val body = chosen.joinToString("\n\n") { entry ->
                    "Entry [${entry.d}, mood=${entry.m}/5]:\n${entry.t.take(600)}"
                }
                addSection(
                    id = "explicit_journal_entries",
                    title = "Explicitly Selected Journal Entries (${chosen.size})",
                    summary = "${chosen.size} deliberately shared entry(ies)",
                    rawBody = body
                )
            }
        }

        val (redactedGoal, goalRedactions) = redactText(cleanGoal, selection.customRedactions)
        totalRedacted += goalRedactions

        val contextOnly = if (contextBlocks.isEmpty()) {
            "(No Cairn workspace data was attached by user choice.)"
        } else {
            contextBlocks.joinToString("\n\n")
        }

        val contractBlock = buildActionPlanContractPrompt(intent)
        val fullBrief = buildString {
            appendLine("You are helping me inside Cairn (an offline-first personal growth, time-blocking, habits, learning, and declarative plugin app).")
            appendLine("IMPORTANT: You do NOT have automatic tool access to Cairn. I will paste your response back into Cairn's local action harness, review every proposed change, and approve only what I want.")
            appendLine()
            appendLine("## Mode: ${intent.label}")
            appendLine(intent.promptGuidance)
            appendLine()
            appendLine("## My Request")
            appendLine(redactedGoal.ifBlank { "Help me organize my next steps in Cairn based on the context below." })
            appendLine()
            appendLine("## Selected Cairn Context (Privacy-Filtered)")
            appendLine(contextOnly)
            appendLine()
            appendLine(contractBlock)
        }.trim()

        return PreparedAiHandoffBrief(
            intent = intent,
            userGoal = redactedGoal,
            fullBriefText = fullBrief,
            contextOnlyText = contextOnly,
            includedSections = sections,
            excludedByDefault = ALWAYS_EXCLUDED_FROM_BRIEF,
            totalRedactedCount = totalRedacted,
            byteSize = fullBrief.toByteArray(StandardCharsets.UTF_8).size,
            disclosureNote = MANUAL_HANDOFF_DISCLOSURE
        )
    }

    private fun buildActionPlanContractPrompt(intent: ManualAiIntent): String {
        val supportedTypes = CAPABILITY_REGISTRY.joinToString(", ") { it.type }
        val pluginHint = if (intent == ManualAiIntent.DESIGN_PLUGIN) {
            """
            For propose_plugin_workspace, include a "pluginPackage" JSON object matching PluginWorkspaceV2Package:
            { "formatVersion": 2, "pluginId": "org.cairn.my.workspace", "name": "...", "description": "...", "version": "1.0.0", "versionCode": 1, "placements": ["dedicated_screen","today_card"], "requestedCapabilities": ["plugin.storage"], "screens": [...], "collections": [...], "variables": [...], "workflows": [...] }
            Never include JavaScript, HTML, Kotlin, shell commands, or private journal/alarm capabilities.
            """.trimIndent()
        } else {
            ""
        }
        return buildString {
            appendLine("## Return Format for Cairn Local Action Harness")
            appendLine("First write a brief, clear plain-English explanation. Then include ONE fenced ```json block with this exact shape:")
            appendLine("```json")
            appendLine("{")
            appendLine("  \"cairn_action_plan\": {")
            appendLine("    \"schemaVersion\": 2,")
            appendLine("    \"summary\": \"One-sentence summary of the proposed plan\",")
            appendLine("    \"actions\": [")
            appendLine("      {")
            appendLine("        \"type\": \"create_timeblock\",")
            appendLine("        \"title\": \"Short human title\",")
            appendLine("        \"rationale\": \"Why this helps\",")
            appendLine("        \"params\": { \"title\": \"Deep Study\", \"date\": \"YYYY-MM-DD\", \"startTime\": \"09:30\", \"durationMinutes\": \"45\", \"category\": \"deep-work\" }")
            appendLine("      }")
            appendLine("    ]")
            appendLine("  }")
            appendLine("}")
            appendLine("```")
            appendLine("Supported action types: $supportedTypes")
            if (pluginHint.isNotBlank()) {
                appendLine(pluginHint)
            }
        }.trim()
    }

    fun parseAndValidateAiReply(
        rawReply: String,
        state: AppState,
        todayIso: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): AiReplyParseResult {
        val trimmed = rawReply.trim()
        if (trimmed.isBlank()) {
            return AiReplyParseResult(
                ok = false,
                errors = listOf("Paste or import an AI response first before validating."),
                repairPrompt = buildRepairPrompt("The pasted response was empty.")
            )
        }
        if (trimmed.length > 260_000) {
            return AiReplyParseResult(
                ok = false,
                errors = listOf("The pasted AI response is larger than Cairn's 260 KB safety limit."),
                repairPrompt = buildRepairPrompt("Return a shorter cairn_action_plan under 200 KB.")
            )
        }
        val lower = trimmed.lowercase()
        val forbidden = forbiddenReplyPatterns.firstOrNull { lower.contains(it) }
        if (forbidden != null) {
            return AiReplyParseResult(
                ok = false,
                errors = listOf("Blocked unsafe or executable content ('$forbidden') in the AI reply. Nothing in Cairn was changed."),
                repairPrompt = buildRepairPrompt("Remove executable code, scripts, or forbidden capabilities ('$forbidden') and use only declarative Cairn actions.")
            )
        }

        val jsonCandidate = extractJsonPayload(trimmed)
        if (jsonCandidate == null) {
            return AiReplyParseResult(
                ok = false,
                assistantSummary = trimmed.take(500),
                errors = listOf("No cairn_action_plan JSON block was found in the pasted reply. You can still read the text, or ask the AI to format its plan as a cairn_action_plan JSON block."),
                repairPrompt = buildRepairPrompt("No ```json cairn_action_plan block was detected.")
            )
        }

        val rootElement = runCatching { json.parseToJsonElement(jsonCandidate) }.getOrElse { err ->
            return AiReplyParseResult(
                ok = false,
                errors = listOf("The AI returned malformed JSON (${err.message?.take(120) ?: "syntax error"}). Nothing in Cairn was changed."),
                repairPrompt = buildRepairPrompt("Fix the JSON syntax error (${err.message?.take(80) ?: "invalid JSON"}) and return valid JSON.")
            )
        }

        val rootObj = rootElement as? JsonObject ?: return AiReplyParseResult(
            ok = false,
            errors = listOf("The JSON payload must be an object containing 'cairn_action_plan'."),
            repairPrompt = buildRepairPrompt("Wrap the response in a JSON object with a top-level 'cairn_action_plan' object.")
        )

        val planObj = (rootObj["cairn_action_plan"] as? JsonObject) ?: rootObj
        val actionsEl = planObj["actions"] as? JsonArray ?: return AiReplyParseResult(
            ok = false,
            errors = listOf("The 'cairn_action_plan' is missing an 'actions' array."),
            repairPrompt = buildRepairPrompt("Include an 'actions' array inside 'cairn_action_plan'.")
        )
        if (actionsEl.isEmpty()) {
            val summaryText = (planObj["summary"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            return AiReplyParseResult(
                ok = true,
                assistantSummary = summaryText.ifBlank { "The AI reply had no workspace actions to apply." },
                proposals = emptyList(),
                warnings = listOf("No Cairn actions were included in this reply.")
            )
        }
        if (actionsEl.size > 20) {
            return AiReplyParseResult(
                ok = false,
                errors = listOf("Too many actions in one plan (${actionsEl.size}). Cairn accepts up to 20 actions per handoff for safe review."),
                repairPrompt = buildRepairPrompt("Limit the 'actions' array to 20 or fewer actions.")
            )
        }

        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val proposals = mutableListOf<ProposedCairnAction>()

        actionsEl.forEachIndexed { idx, el ->
            val obj = el as? JsonObject
            if (obj == null) {
                errors += "Action #${idx + 1} must be a JSON object."
                return@forEachIndexed
            }
            val typeRaw = (obj["type"] as? JsonPrimitive)?.contentOrNull?.trim()?.lowercase().orEmpty()
            val spec = capabilitySpec(typeRaw)
            if (spec == null) {
                errors += "Action #${idx + 1} uses unsupported type '$typeRaw'."
                return@forEachIndexed
            }
            val paramsObj = obj["params"] as? JsonObject ?: JsonObject(emptyMap())
            val flatParams = linkedMapOf<String, String>()
            paramsObj.forEach { (k, v) ->
                if (k != "pluginPackage") {
                    val str = jsonElementToString(v)
                    if (str.isNotBlank()) flatParams[k] = sanitizeText(str, 1000, true)
                }
            }
            val customTitle = sanitizeText((obj["title"] as? JsonPrimitive)?.contentOrNull.orEmpty(), 120, false)
            val rationale = sanitizeText((obj["rationale"] as? JsonPrimitive)?.contentOrNull.orEmpty(), 280, false)

            val (validated, actionErrors, proposal) = validateSingleAction(
                index = idx,
                spec = spec,
                customTitle = customTitle,
                rationale = rationale,
                params = flatParams,
                rawActionObj = obj,
                rawParamsObj = paramsObj,
                state = state,
                todayIso = todayIso,
                nowMs = nowMs
            )
            if (!validated || proposal == null) {
                errors += actionErrors
            } else {
                proposals += proposal
            }
        }

        if (errors.isNotEmpty()) {
            return AiReplyParseResult(
                ok = false,
                errors = errors,
                warnings = warnings,
                repairPrompt = buildRepairPrompt(errors.joinToString(" | "))
            )
        }

        val summary = sanitizeText(
            (planObj["summary"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                .ifBlank { "Validated ${proposals.size} proposed Cairn action(s) ready for review." },
            400,
            true
        )
        return AiReplyParseResult(
            ok = true,
            assistantSummary = summary,
            proposals = proposals,
            warnings = warnings
        )
    }

    private fun validateSingleAction(
        index: Int,
        spec: CairnActionCapabilitySpec,
        customTitle: String,
        rationale: String,
        params: MutableMap<String, String>,
        rawActionObj: JsonObject,
        rawParamsObj: JsonObject,
        state: AppState,
        todayIso: String,
        nowMs: Long
    ): Triple<Boolean, List<String>, ProposedCairnAction?> {
        val errs = mutableListOf<String>()
        val actionId = "act_${nowMs}_${index}"
        var summary = ""
        var pluginJson: String? = null

        when (spec.type) {
            "create_goal" -> {
                val title = sanitizeText(params["title"].orEmpty(), 120, false)
                if (title.isBlank()) errs += "Action #${index + 1} (create_goal) needs a non-empty 'title'."
                val targetDate = params["targetDate"]?.trim()?.takeIf { it.isNotBlank() }
                if (targetDate != null && !isValidYmd(targetDate)) {
                    errs += "Action #${index + 1} has invalid targetDate '$targetDate' (use YYYY-MM-DD)."
                }
                val priority = params["priority"]?.lowercase()?.takeIf { it in setOf("low", "medium", "high", "critical") } ?: "medium"
                params["title"] = title
                params["priority"] = priority
                summary = "Create goal '$title' (priority: $priority${targetDate?.let { ", target $it" } ?: ""})"
            }
            "update_goal" -> {
                val goalId = params["goalId"].orEmpty().trim()
                val existing = state.connectedGoals.orEmpty().firstOrNull { it.id == goalId }
                if (existing == null) {
                    errs += "Action #${index + 1} (update_goal) references unknown goalId '$goalId'."
                } else {
                    val targetDate = params["targetDate"]?.trim()?.takeIf { it.isNotBlank() }
                    if (targetDate != null && !isValidYmd(targetDate)) {
                        errs += "Action #${index + 1} has invalid targetDate '$targetDate'."
                    }
                    val nextTitle = params["title"]?.ifBlank { existing.title } ?: existing.title
                    summary = "Update goal '${existing.title}' -> '$nextTitle'"
                }
            }
            "create_timeblock" -> {
                val title = sanitizeText(params["title"].orEmpty(), 120, false)
                val date = params["date"]?.trim()?.ifBlank { todayIso } ?: todayIso
                val startTime = params["startTime"]?.trim().orEmpty()
                val duration = (params["durationMinutes"]?.toIntOrNull() ?: 30).coerceIn(5, 480)
                if (title.isBlank()) errs += "Action #${index + 1} (create_timeblock) needs a 'title'."
                if (!isValidYmd(date)) errs += "Action #${index + 1} has invalid date '$date' (use YYYY-MM-DD)."
                if (!isValidHm(startTime)) errs += "Action #${index + 1} has invalid startTime '$startTime' (use HH:mm)."
                params["title"] = title
                params["date"] = date
                params["startTime"] = startTime
                params["durationMinutes"] = duration.toString()
                params["category"] = params["category"]?.ifBlank { "deep-work" } ?: "deep-work"
                summary = "Schedule '$title' on $date at $startTime (${duration}m)"
            }
            "reschedule_timeblock" -> {
                val blockId = params["blockId"].orEmpty().trim()
                val existing = state.timeBlocks.orEmpty().firstOrNull { it.id == blockId }
                val startTime = params["startTime"]?.trim().orEmpty()
                val date = params["date"]?.trim()?.ifBlank { existing?.date ?: todayIso } ?: todayIso
                if (existing == null) errs += "Action #${index + 1} (reschedule_timeblock) references unknown blockId '$blockId'."
                if (!isValidHm(startTime)) errs += "Action #${index + 1} has invalid startTime '$startTime'."
                if (!isValidYmd(date)) errs += "Action #${index + 1} has invalid date '$date'."
                params["date"] = date
                params["startTime"] = startTime
                summary = "Reschedule '${existing?.title ?: blockId}' to $date at $startTime"
            }
            "create_habit" -> {
                val name = sanitizeText(params["name"] ?: params["title"].orEmpty(), 100, false)
                if (name.isBlank()) errs += "Action #${index + 1} (create_habit) needs a 'name'."
                params["name"] = name
                val routineTime = params["routineTime"]?.lowercase()?.takeIf { it in setOf("morning", "afternoon", "evening", "anytime") } ?: "anytime"
                params["routineTime"] = routineTime
                val pillarHint = params["pillarId"]?.trim().takeIf { !it.isNullOrBlank() }
                    ?: params["pillar"]?.trim().takeIf { !it.isNullOrBlank() }
                    ?: params["parentId"]?.trim().takeIf { !it.isNullOrBlank() }
                val resolvedPillar = resolveHabitParentPillarId(state, pillarHint)
                params["pillarId"] = resolvedPillar
                summary = "Create habit '$name' ($routineTime)"
            }
            "log_habit_checkin" -> {
                val habitId = params["habitId"].orEmpty().trim()
                val habit = state.nodes.firstOrNull { it.id == habitId }
                if (habit == null) {
                    errs += "Action #${index + 1} (log_habit_checkin) references unknown habitId '$habitId'."
                } else {
                    val count = (params["count"]?.toIntOrNull() ?: 1).coerceIn(1, 20)
                    params["count"] = count.toString()
                    summary = "Log check-in for '${habit.n}' (+$count)"
                }
            }
            "create_life_system" -> {
                val name = sanitizeText(params["name"].orEmpty(), 100, false)
                val minTitle = sanitizeText(params["minimumTitle"].orEmpty(), 120, false)
                val stdTitle = sanitizeText(params["standardTitle"].orEmpty(), 120, false)
                if (name.isBlank() || minTitle.isBlank() || stdTitle.isBlank()) {
                    errs += "Action #${index + 1} (create_life_system) needs 'name', 'minimumTitle', and 'standardTitle'."
                }
                params["name"] = name
                params["minimumTitle"] = minTitle
                params["standardTitle"] = stdTitle
                summary = "Create Life System '$name' (Min: $minTitle / Std: $stdTitle)"
            }
            "create_learning_item" -> {
                val title = sanitizeText(params["title"].orEmpty(), 120, false)
                val takeaway = sanitizeText(params["takeaway"].orEmpty(), 600, true)
                if (title.isBlank() || takeaway.isBlank()) {
                    errs += "Action #${index + 1} (create_learning_item) needs 'title' and 'takeaway'."
                }
                params["title"] = title
                params["takeaway"] = takeaway
                summary = "Save learning item '$title'"
            }
            "create_non_alarm_reminder" -> {
                val title = sanitizeText(params["title"].orEmpty(), 100, false)
                val timeHm = params["timeHm"]?.trim().orEmpty()
                if (title.isBlank()) errs += "Action #${index + 1} (create_non_alarm_reminder) needs a 'title'."
                if (!isValidHm(timeHm)) errs += "Action #${index + 1} has invalid timeHm '$timeHm' (use HH:mm)."
                // Strictly force non-alarm normal delivery mode
                params["title"] = title
                params["timeHm"] = timeHm
                params["deliveryMode"] = "normal"
                summary = "Add gentle in-app reminder '$title' at $timeHm (does not alter phone alarms)"
            }
            "create_urge_recovery_plan" -> {
                val trigger = sanitizeText(params["trigger"].orEmpty(), 140, false)
                val choice = sanitizeText(params["choice"].orEmpty(), 200, false)
                if (trigger.isBlank() || choice.isBlank()) {
                    errs += "Action #${index + 1} (create_urge_recovery_plan) needs 'trigger' and 'choice'."
                }
                params["trigger"] = trigger
                params["choice"] = choice
                summary = "Save recovery plan for trigger '$trigger' -> '$choice'"
            }
            "save_insight_note" -> {
                val title = sanitizeText(params["title"].orEmpty(), 120, false)
                val body = sanitizeText(params["body"].orEmpty(), 1200, true)
                if (title.isBlank() || body.isBlank()) {
                    errs += "Action #${index + 1} (save_insight_note) needs 'title' and 'body'."
                }
                params["title"] = title
                params["body"] = body
                summary = "Save pattern insight note '$title'"
            }
            "create_becoming_practice_draft" -> {
                val pathwayQuery = sanitizeText(params["pathwayQuery"].orEmpty(), 120, false)
                val title = sanitizeText(params["title"].orEmpty(), 100, false)
                val minimumAction = sanitizeText(params["minimumAction"].orEmpty(), 160, false)
                val standardAction = sanitizeText(params["standardAction"].orEmpty(), 180, false)
                val matched = state.becomingPathways.orEmpty().firstOrNull { p ->
                    p.id.equals(pathwayQuery, ignoreCase = true) ||
                        p.domainName.contains(pathwayQuery, ignoreCase = true)
                } ?: state.becomingPathways.orEmpty().firstOrNull { it.status == "active" }
                if (matched == null) {
                    errs += "Action #${index + 1} (create_becoming_practice_draft) found no Becoming pathway to attach to."
                }
                if (title.isBlank() || minimumAction.isBlank() || standardAction.isBlank()) {
                    errs += "Action #${index + 1} (create_becoming_practice_draft) needs 'title', 'minimumAction', and 'standardAction'."
                }
                params["pathwayId"] = matched?.id.orEmpty()
                params["title"] = title
                params["minimumAction"] = minimumAction
                params["standardAction"] = standardAction
                params["cueText"] = sanitizeText(params["cueText"].orEmpty(), 120, false)
                params["durationMinutes"] = (params["durationMinutes"]?.toIntOrNull() ?: 10).coerceIn(1, 120).toString()
                summary = "Add Becoming practice '$title' (min: $minimumAction) to '${matched?.domainName ?: pathwayQuery}'"
            }
            "propose_plugin_workspace" -> {
                val pkgEl = rawParamsObj["pluginPackage"] ?: rawActionObj["pluginPackage"]
                val pkgRaw = when (pkgEl) {
                    is JsonObject -> PluginWorkspaceV2Json.json.encodeToString(JsonObject.serializer(), pkgEl)
                    is JsonPrimitive -> pkgEl.contentOrNull.orEmpty()
                    else -> ""
                }
                if (pkgRaw.isBlank()) {
                    errs += "Action #${index + 1} (propose_plugin_workspace) needs a 'pluginPackage' object."
                } else {
                    val decoded = runCatching {
                        PluginWorkspaceV2Json.json.decodeFromString(PluginWorkspaceV2Package.serializer(), pkgRaw)
                    }.getOrNull()
                    if (decoded == null) {
                        errs += "Action #${index + 1} pluginPackage could not be decoded as PluginWorkspaceV2Package."
                    } else {
                        val report = PluginWorkspaceV2Validator.validate(decoded)
                        if (!report.valid) {
                            val firstErr = report.issues.firstOrNull { it.severity == "error" }
                            errs += "Plugin workspace draft failed validation: ${firstErr?.headline ?: "invalid schema"} (${firstErr?.fixHint ?: ""})"
                        } else {
                            val canonical = decoded.copy(packageSha256 = report.packageSha256)
                            pluginJson = PluginWorkspaceV2Json.json.encodeToString(PluginWorkspaceV2Package.serializer(), canonical)
                            summary = "Open validated plugin draft '${canonical.name}' (${canonical.screens.size} screens, ${canonical.collections.size} collections) in Visual Studio"
                        }
                    }
                }
            }
        }

        if (errs.isNotEmpty()) return Triple(false, errs, null)

        return Triple(
            true,
            emptyList(),
            ProposedCairnAction(
                id = actionId,
                actionType = spec.type,
                title = customTitle.ifBlank { spec.label },
                summary = summary,
                rationale = rationale,
                riskTier = spec.riskTier,
                reversible = spec.reversible,
                params = params.toMap(),
                pluginPackageJson = pluginJson,
                status = "pending_approval"
            )
        )
    }

    fun executeApprovedAction(
        proposalId: String,
        appState: AppState,
        session: ManualAiHandoffSessionState,
        autoApplied: Boolean = false,
        todayIso: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): ActionExecutionOutcome {
        val proposal = session.proposals.firstOrNull { it.id == proposalId }
            ?: return ActionExecutionOutcome(false, appState, session, "Proposed action not found.")
        if (proposal.status != "pending_approval") {
            return ActionExecutionOutcome(false, appState, session, "Action is already ${proposal.status}.")
        }
        if (autoApplied && !canAutoApply(proposal, session.preApprovalPolicy)) {
            return ActionExecutionOutcome(false, appState, session, "This action requires your explicit approval.")
        }

        var nextState = appState
        var nextNotes = session.savedInsightNotes
        var undoRecord: ActionUndoRecord? = null
        var detail = proposal.summary
        var handoffDraft: PluginWorkspaceV2Package? = null
        val p = proposal.params

        try {
            when (proposal.actionType) {
                "create_goal" -> {
                    val newId = DateTimeUtils.nextUniqueId("goal_ai", nowMs)
                    val newGoal = ConnectedGoal(
                        id = newId,
                        title = p["title"].orEmpty(),
                        description = p["description"].orEmpty(),
                        priority = p["priority"] ?: "medium",
                        status = "active",
                        targetDate = p["targetDate"]?.takeIf { it.isNotBlank() },
                        progressPercent = 0,
                        createdAt = nowMs,
                        updatedAt = nowMs
                    )
                    nextState = appState.copy(connectedGoals = appState.connectedGoals.orEmpty() + newGoal)
                    undoRecord = ActionUndoRecord(kind = "remove_goal", targetId = newId)
                    detail = "Created goal '${newGoal.title}'."
                }
                "update_goal" -> {
                    val goalId = p["goalId"].orEmpty()
                    val existing = appState.connectedGoals.orEmpty().firstOrNull { it.id == goalId }
                        ?: throw IllegalStateException("Goal '$goalId' no longer exists.")
                    val prevJson = SanctuaryJson.encodeToString(ConnectedGoal.serializer(), existing)
                    val updated = existing.copy(
                        title = p["title"]?.ifBlank { existing.title } ?: existing.title,
                        description = p["description"]?.ifBlank { existing.description } ?: existing.description,
                        priority = p["priority"]?.ifBlank { existing.priority } ?: existing.priority,
                        status = p["status"]?.ifBlank { existing.status } ?: existing.status,
                        targetDate = p["targetDate"]?.takeIf { it.isNotBlank() } ?: existing.targetDate,
                        progressPercent = p["progressPercent"]?.toIntOrNull()?.coerceIn(0, 100) ?: existing.progressPercent,
                        updatedAt = nowMs
                    )
                    nextState = appState.copy(
                        connectedGoals = appState.connectedGoals.orEmpty().map { if (it.id == goalId) updated else it }
                    )
                    undoRecord = ActionUndoRecord(kind = "restore_goal", targetId = goalId, previousJson = prevJson)
                    detail = "Updated goal '${updated.title}'."
                }
                "create_timeblock" -> {
                    val newId = DateTimeUtils.nextUniqueId("tb_ai", nowMs)
                    val duration = (p["durationMinutes"]?.toIntOrNull() ?: 30).coerceIn(5, 480)
                    val startHm = p["startTime"] ?: "09:00"
                    val block = TimeBlockTask(
                        id = newId,
                        title = p["title"].orEmpty(),
                        category = p["category"] ?: "deep-work",
                        estimatedDurationMinutes = duration,
                        actualDurationMinutes = duration,
                        scheduledTime = startHm,
                        plannedEndTime = computeEndTimeHm(startHm, duration),
                        date = p["date"] ?: todayIso,
                        completed = false,
                        inTimeline = true,
                        notes = p["notes"],
                        status = "scheduled",
                        origin = "scheduled"
                    )
                    nextState = appState.copy(timeBlocks = appState.timeBlocks.orEmpty() + block)
                    undoRecord = ActionUndoRecord(kind = "remove_timeblock", targetId = newId)
                    detail = "Scheduled '${block.title}' on ${block.date} at ${block.scheduledTime}."
                }
                "reschedule_timeblock" -> {
                    val blockId = p["blockId"].orEmpty()
                    val existing = appState.timeBlocks.orEmpty().firstOrNull { it.id == blockId }
                        ?: throw IllegalStateException("Time block '$blockId' no longer exists.")
                    val prevJson = SanctuaryJson.encodeToString(TimeBlockTask.serializer(), existing)
                    val duration = p["durationMinutes"]?.toIntOrNull()?.coerceIn(5, 480) ?: existing.estimatedDurationMinutes
                    val startHm = p["startTime"] ?: existing.scheduledTime
                    val updated = existing.copy(
                        date = p["date"] ?: existing.date,
                        scheduledTime = startHm,
                        estimatedDurationMinutes = duration,
                        plannedEndTime = computeEndTimeHm(startHm, duration)
                    )
                    nextState = appState.copy(
                        timeBlocks = appState.timeBlocks.orEmpty().map { if (it.id == blockId) updated else it }
                    )
                    undoRecord = ActionUndoRecord(kind = "restore_timeblock", targetId = blockId, previousJson = prevJson)
                    detail = "Rescheduled '${updated.title}' to ${updated.date} at ${updated.scheduledTime}."
                }
                "create_habit" -> {
                    val newId = DateTimeUtils.nextUniqueId("hab_ai", nowMs)
                    val pillarHint = p["pillarId"]?.trim().takeIf { !it.isNullOrBlank() }
                        ?: p["pillar"]?.trim().takeIf { !it.isNullOrBlank() }
                        ?: p["parentId"]?.trim().takeIf { !it.isNullOrBlank() }
                    val resolvedParentId = resolveHabitParentPillarId(appState, pillarHint)
                    val node = NodeItem(
                        id = newId,
                        p = resolvedParentId,
                        e = p["emoji"]?.take(2)?.ifBlank { "✨" } ?: "✨",
                        n = p["name"].orEmpty(),
                        k = "check",
                        g = (p["dailyGoal"]?.toIntOrNull() ?: 1).coerceIn(1, 20),
                        nature = p["nature"]?.takeIf { it in setOf("habit", "skill", "technique", "concept", "course") } ?: "habit",
                        importance = p["importance"]?.takeIf { it in setOf("critical", "high", "medium", "low") } ?: "medium",
                        ifThenAnchor = p["ifThenAnchor"]?.takeIf { it.isNotBlank() },
                        routineTime = p["routineTime"] ?: "anytime",
                        description = p["description"]?.takeIf { it.isNotBlank() },
                        isCustom = true
                    )
                    nextState = appState.copy(nodes = appState.nodes + node)
                    undoRecord = ActionUndoRecord(kind = "remove_habit", targetId = newId)
                    detail = "Added habit '${node.n}' under pillar '$resolvedParentId'."
                }
                "log_habit_checkin" -> {
                    val habitId = p["habitId"].orEmpty()
                    val habit = appState.nodes.firstOrNull { it.id == habitId }
                        ?: throw IllegalStateException("Habit '$habitId' not found.")
                    val count = (p["count"]?.toIntOrNull() ?: 1).coerceIn(1, 20)
                    val ev = EventRecord(
                        t = nowMs,
                        d = todayIso,
                        n = habitId,
                        c = count,
                        x = 15 * count
                    )
                    nextState = appState.copy(ev = appState.ev + ev)
                    undoRecord = ActionUndoRecord(kind = "remove_event", targetId = habitId, extraTimestamp = nowMs)
                    detail = "Logged check-in for '${habit.n}'."
                }
                "create_life_system" -> {
                    val newId = DateTimeUtils.nextUniqueId("sys_ai", nowMs)
                    val sys = LifeSystem(
                        id = newId,
                        name = p["name"].orEmpty(),
                        purpose = p["purpose"].orEmpty(),
                        minimum = SystemActionLevel(level = "minimum", title = p["minimumTitle"].orEmpty()),
                        standard = SystemActionLevel(level = "standard", title = p["standardTitle"].orEmpty()),
                        stretch = p["stretchTitle"]?.takeIf { it.isNotBlank() }?.let {
                            SystemActionLevel(level = "stretch", title = it)
                        },
                        trigger = p["trigger"]?.takeIf { it.isNotBlank() },
                        recoveryAction = p["recoveryAction"]?.takeIf { it.isNotBlank() },
                        lowEnergyPlan = p["lowEnergyPlan"]?.takeIf { it.isNotBlank() },
                        preferredTime = p["preferredTime"]?.takeIf { it in setOf("morning", "afternoon", "evening", "anytime") } ?: "anytime",
                        createdAt = nowMs,
                        updatedAt = nowMs
                    )
                    nextState = appState.copy(systems = appState.systems.orEmpty() + sys)
                    undoRecord = ActionUndoRecord(kind = "remove_life_system", targetId = newId)
                    detail = "Created Life System '${sys.name}'."
                }
                "create_learning_item" -> {
                    val newId = DateTimeUtils.nextUniqueId("lrn_ai", nowMs)
                    val item = LearnedItem(
                        id = newId,
                        title = p["title"].orEmpty(),
                        category = p["category"]?.ifBlank { "General" } ?: "General",
                        takeaway = p["takeaway"].orEmpty(),
                        recallPrompt = p["recallPrompt"]?.takeIf { it.isNotBlank() },
                        recallAnswer = p["recallAnswer"]?.takeIf { it.isNotBlank() },
                        nextReviewDate = p["nextReviewDate"]?.takeIf { isValidYmd(it) } ?: todayIso,
                        masteryLevel = "seedling",
                        createdAt = nowMs,
                        updatedAt = nowMs
                    )
                    nextState = appState.copy(learnedItems = appState.learnedItems.orEmpty() + item)
                    undoRecord = ActionUndoRecord(kind = "remove_learning", targetId = newId)
                    detail = "Added learning item '${item.title}'."
                }
                "create_non_alarm_reminder" -> {
                    val newId = DateTimeUtils.nextUniqueId("rem_ai", nowMs)
                    val reminder = AlertItem(
                        id = newId,
                        n = p["title"].orEmpty(),
                        icon = "🔔",
                        type = "custom",
                        active = true,
                        tm = p["timeHm"] ?: "09:00",
                        deliveryMode = "normal"
                    )
                    nextState = appState.copy(rm = appState.rm + reminder)
                    undoRecord = ActionUndoRecord(kind = "remove_reminder", targetId = newId)
                    detail = "Added soft in-app reminder '${reminder.n}' at ${reminder.tm}."
                }
                "create_urge_recovery_plan" -> {
                    val newId = DateTimeUtils.nextUniqueId("urge_ai", nowMs)
                    val item = UrgeItem(
                        id = newId,
                        d = todayIso,
                        tm = p["timeHm"]?.takeIf { isValidHm(it) } ?: "12:00",
                        trigger = p["trigger"].orEmpty(),
                        level = (p["intensity"]?.toIntOrNull() ?: 5).coerceIn(1, 10),
                        want = p["want"].orEmpty(),
                        choice = p["choice"].orEmpty(),
                        note = p["note"].orEmpty(),
                        preIntensity = (p["intensity"]?.toIntOrNull() ?: 5).coerceIn(1, 10),
                        outcomeStatus = "SURFED"
                    )
                    nextState = appState.copy(urges = appState.urges + item)
                    undoRecord = ActionUndoRecord(kind = "remove_urge", targetId = newId)
                    detail = "Saved urge recovery plan for '${item.trigger}'."
                }
                "save_insight_note" -> {
                    val newId = DateTimeUtils.nextUniqueId("note_ai", nowMs)
                    val note = ManualAiNoteRecord(
                        id = newId,
                        title = p["title"].orEmpty(),
                        body = p["body"].orEmpty(),
                        tags = p["tags"].orEmpty().split(',').map { it.trim() }.filter { it.isNotBlank() },
                        createdAtMs = nowMs
                    )
                    nextNotes = listOf(note) + nextNotes
                    undoRecord = ActionUndoRecord(kind = "remove_insight_note", targetId = newId)
                    detail = "Saved pattern insight '${note.title}'."
                }
                "create_becoming_practice_draft" -> {
                    val pathwayId = p["pathwayId"].orEmpty()
                    val pathway = appState.becomingPathways.orEmpty().firstOrNull { it.id == pathwayId }
                        ?: throw IllegalStateException("Becoming pathway '$pathwayId' not found.")
                    val newPrId = DateTimeUtils.nextUniqueId("bpr_ai", nowMs)
                    val practice = BecomingPractice(
                        id = newPrId,
                        title = p["title"].orEmpty(),
                        minimumAction = p["minimumAction"].orEmpty(),
                        standardAction = p["standardAction"].orEmpty(),
                        cueText = p["cueText"].orEmpty(),
                        durationMinutes = (p["durationMinutes"]?.toIntOrNull() ?: 10).coerceIn(1, 120),
                        updatedAtMs = nowMs
                    )
                    nextState = BecomingEngine.upsertPractice(appState, pathway.id, practice, nowMs)
                    undoRecord = ActionUndoRecord(
                        kind = "remove_becoming_practice",
                        targetId = pathway.id,
                        previousJson = newPrId
                    )
                    detail = "Added practice '${practice.title}' to Becoming '${pathway.domainName}'."
                }
                "propose_plugin_workspace" -> {
                    val rawPkg = proposal.pluginPackageJson
                        ?: throw IllegalStateException("Missing validated plugin draft payload.")
                    val pkg = PluginWorkspaceV2Json.json.decodeFromString(PluginWorkspaceV2Package.serializer(), rawPkg)
                    val validation = PluginWorkspaceV2Validator.validate(pkg)
                    if (!validation.valid) {
                        throw IllegalStateException("Plugin draft failed re-validation.")
                    }
                    handoffDraft = pkg.copy(packageSha256 = validation.packageSha256)
                    undoRecord = ActionUndoRecord(kind = "non_reversible", targetId = pkg.pluginId)
                    detail = "Loaded '${pkg.name}' into Visual Plugin Studio for review (not installed until you approve permissions)."
                }
                else -> throw IllegalStateException("Unsupported action '${proposal.actionType}'.")
            }
        } catch (err: Exception) {
            val histId = DateTimeUtils.nextUniqueId("hist_fail", nowMs)
            val failEntry = HarnessActionHistoryEntry(
                id = histId,
                proposalId = proposalId,
                actionType = proposal.actionType,
                title = proposal.title,
                summary = proposal.summary,
                riskTier = proposal.riskTier,
                outcome = "failed",
                detail = err.message ?: "Action failed",
                timestampMs = nowMs,
                reversible = false
            )
            val failedSession = session.copy(
                proposals = session.proposals.map {
                    if (it.id == proposalId) it.copy(status = "failed", resultMessage = failEntry.detail, historyEntryId = histId)
                    else it
                },
                actionHistory = (listOf(failEntry) + session.actionHistory).take(80)
            )
            return ActionExecutionOutcome(false, appState, failedSession, failEntry.detail)
        }

        val histId = DateTimeUtils.nextUniqueId("hist", nowMs)
        val entry = HarnessActionHistoryEntry(
            id = histId,
            proposalId = proposalId,
            actionType = proposal.actionType,
            title = proposal.title,
            summary = proposal.summary,
            riskTier = proposal.riskTier,
            outcome = if (autoApplied) "auto_applied" else "applied",
            detail = detail,
            timestampMs = nowMs,
            reversible = undoRecord != null && undoRecord.kind != "non_reversible",
            undoRecord = undoRecord
        )
        val nextSession = session.copy(
            proposals = session.proposals.map {
                if (it.id == proposalId) it.copy(status = "applied", resultMessage = detail, historyEntryId = histId)
                else it
            },
            actionHistory = (listOf(entry) + session.actionHistory).take(80),
            savedInsightNotes = nextNotes.take(40)
        )
        return ActionExecutionOutcome(
            ok = true,
            nextAppState = nextState,
            nextSession = nextSession,
            message = detail,
            handoffPluginDraft = handoffDraft
        )
    }

    fun rejectProposal(
        proposalId: String,
        session: ManualAiHandoffSessionState,
        nowMs: Long = System.currentTimeMillis()
    ): ManualAiHandoffSessionState {
        val proposal = session.proposals.firstOrNull { it.id == proposalId } ?: return session
        if (proposal.status != "pending_approval") return session
        val histId = DateTimeUtils.nextUniqueId("hist_rej", nowMs)
        val entry = HarnessActionHistoryEntry(
            id = histId,
            proposalId = proposalId,
            actionType = proposal.actionType,
            title = proposal.title,
            summary = proposal.summary,
            riskTier = proposal.riskTier,
            outcome = "rejected",
            detail = "Declined before any change was made.",
            timestampMs = nowMs,
            reversible = false
        )
        return session.copy(
            proposals = session.proposals.map {
                if (it.id == proposalId) it.copy(status = "rejected", resultMessage = entry.detail, historyEntryId = histId)
                else it
            },
            actionHistory = (listOf(entry) + session.actionHistory).take(80)
        )
    }

    fun undoActionEntry(
        historyEntryId: String,
        appState: AppState,
        session: ManualAiHandoffSessionState,
        nowMs: Long = System.currentTimeMillis()
    ): ActionUndoOutcome {
        val entry = session.actionHistory.firstOrNull { it.id == historyEntryId }
            ?: return ActionUndoOutcome(false, appState, session, "History entry not found.")
        if (!entry.reversible || entry.undoneAtMs != null || entry.undoRecord == null) {
            return ActionUndoOutcome(false, appState, session, "This action cannot be undone.")
        }
        val rec = entry.undoRecord
        var nextState = appState
        var nextNotes = session.savedInsightNotes

        when (rec.kind) {
            "remove_goal" -> {
                nextState = appState.copy(connectedGoals = appState.connectedGoals.orEmpty().filterNot { it.id == rec.targetId })
            }
            "restore_goal" -> {
                val prev = rec.previousJson?.let {
                    runCatching { SanctuaryJson.decodeFromString(ConnectedGoal.serializer(), it) }.getOrNull()
                } ?: return ActionUndoOutcome(false, appState, session, "Previous goal snapshot unavailable.")
                nextState = appState.copy(
                    connectedGoals = appState.connectedGoals.orEmpty().map { if (it.id == rec.targetId) prev else it }
                )
            }
            "remove_timeblock" -> {
                nextState = appState.copy(timeBlocks = appState.timeBlocks.orEmpty().filterNot { it.id == rec.targetId })
            }
            "restore_timeblock" -> {
                val prev = rec.previousJson?.let {
                    runCatching { SanctuaryJson.decodeFromString(TimeBlockTask.serializer(), it) }.getOrNull()
                } ?: return ActionUndoOutcome(false, appState, session, "Previous time block snapshot unavailable.")
                nextState = appState.copy(
                    timeBlocks = appState.timeBlocks.orEmpty().map { if (it.id == rec.targetId) prev else it }
                )
            }
            "remove_habit" -> {
                nextState = appState.copy(nodes = appState.nodes.filterNot { it.id == rec.targetId })
            }
            "remove_event" -> {
                nextState = appState.copy(
                    ev = appState.ev.filterNot { it.n == rec.targetId && it.t == rec.extraTimestamp }
                )
            }
            "remove_life_system" -> {
                nextState = appState.copy(systems = appState.systems.orEmpty().filterNot { it.id == rec.targetId })
            }
            "remove_learning" -> {
                nextState = appState.copy(learnedItems = appState.learnedItems.orEmpty().filterNot { it.id == rec.targetId })
            }
            "remove_reminder" -> {
                nextState = appState.copy(rm = appState.rm.filterNot { it.id == rec.targetId })
            }
            "remove_urge" -> {
                nextState = appState.copy(urges = appState.urges.filterNot { it.id == rec.targetId })
            }
            "remove_insight_note" -> {
                nextNotes = nextNotes.filterNot { it.id == rec.targetId }
            }
            "remove_becoming_practice" -> {
                val practiceId = rec.previousJson.orEmpty()
                if (practiceId.isBlank()) return ActionUndoOutcome(false, appState, session, "Practice ID unavailable for undo.")
                nextState = BecomingEngine.deletePractice(appState, rec.targetId, practiceId, nowMs)
            }
            else -> return ActionUndoOutcome(false, appState, session, "Undo is not supported for '${rec.kind}'.")
        }

        val nextSession = session.copy(
            proposals = session.proposals.map {
                if (it.id == entry.proposalId) it.copy(status = "undone", resultMessage = "Undone by user.") else it
            },
            actionHistory = session.actionHistory.map {
                if (it.id == historyEntryId) it.copy(outcome = "undone", undoneAtMs = nowMs) else it
            },
            savedInsightNotes = nextNotes
        )
        return ActionUndoOutcome(true, nextState, nextSession, "Undid: ${entry.title}")
    }

    private fun extractJsonPayload(raw: String): String? {
        val fenced = Regex("```(?:json)?\\s*(\\{[\\s\\S]*?\\})\\s*```", RegexOption.IGNORE_CASE)
            .findAll(raw)
            .map { it.groupValues[1].trim() }
            .toList()
        fenced.firstOrNull { it.contains("cairn_action_plan") }?.let { return it }
        if (fenced.isNotEmpty()) return fenced.first()

        val firstBrace = raw.indexOf('{')
        val lastBrace = raw.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return raw.substring(firstBrace, lastBrace + 1).trim()
        }
        return null
    }

    private fun jsonElementToString(el: JsonElement): String {
        return when (el) {
            is JsonPrimitive -> el.contentOrNull.orEmpty()
            is JsonArray -> el.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString(", ")
            is JsonObject -> el.toString()
        }
    }

    private fun buildRepairPrompt(issue: String): String {
        return "Your previous reply could not be validated by Cairn ($issue). Please reply again with a single valid ```json block containing {\"cairn_action_plan\":{\"schemaVersion\":2,\"summary\":\"...\",\"actions\":[...]}} using only supported Cairn action types and no code/scripts."
    }

    private fun computeEndTimeHm(startHm: String, durationMinutes: Int): String {
        return runCatching {
            val start = LocalTime.parse(startHm)
            start.plusMinutes(durationMinutes.toLong()).format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
        }.getOrDefault(startHm)
    }

    private fun isValidYmd(raw: String): Boolean =
        runCatching { LocalDate.parse(raw.trim()) }.isSuccess

    private fun isValidHm(raw: String): Boolean {
        val m = Regex("^([01]\\d|2[0-3]):([0-5]\\d)$").matchEntire(raw.trim())
        return m != null
    }

    private fun sanitizeText(raw: String, maxLen: Int, preserveNewlines: Boolean): String {
        val cleaned = raw.replace("\u0000", "").let {
            if (preserveNewlines) it.replace("\r\n", "\n") else it.replace(Regex("[\\r\\n]+"), " ")
        }.trim()
        return if (cleaned.length <= maxLen) cleaned else cleaned.substring(0, maxLen)
    }

    internal fun resolveHabitParentPillarId(state: AppState, hint: String?): String {
        val roots = state.nodes.filter { it.p == "0" }
        val trimmed = hint?.trim().orEmpty()
        if (trimmed.isNotBlank() && trimmed != "0") {
            roots.firstOrNull { it.id.equals(trimmed, ignoreCase = true) || it.n.equals(trimmed, ignoreCase = true) }
                ?.let { return it.id }
            roots.firstOrNull { it.n.contains(trimmed, ignoreCase = true) }
                ?.let { return it.id }
        }
        return roots.firstOrNull { it.id == "learn" }?.id
            ?: roots.firstOrNull()?.id
            ?: "learn"
    }
}
