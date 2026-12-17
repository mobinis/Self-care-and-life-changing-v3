package com.selfcarehero.nativeapp.plugins

import kotlinx.serialization.Serializable

/**
 * Cairn Declarative Plugin Platform v2 — Models, Granular Capabilities & Workflow AST.
 *
 * Strictly declarative, offline-first, and deny-by-default:
 * - Zero arbitrary code execution (no imported Kotlin, Java, JavaScript, DEX, JAR,
 *   APK, native libraries, shell commands, reflection, or unrestricted WebView).
 * - Plugins own isolated persistent collections by default.
 * - Cross-area Cairn access requires explicit user-granted scoped capabilities.
 * - Private journal text, PIN/security, credentials, and phone alarm internals are
 *   permanently hard-denied to plugins.
 */

enum class PluginWorkspaceCapability(
    val id: String,
    val label: String,
    val description: String,
    val isWrite: Boolean = false,
    val riskLevel: String = "low" // "low" | "moderate" | "consequential"
) {
    PLUGIN_STORAGE(
        id = "plugin.storage",
        label = "Plugin-Owned Storage",
        description = "Store and search records strictly inside this plugin's own private workspace.",
        isWrite = false,
        riskLevel = "low"
    ),
    CAIRN_READ_GOALS(
        id = "cairn.read.goals",
        label = "Read Cairn Goals",
        description = "View your goal titles, priorities, and progress to link plugin items to goals.",
        isWrite = false,
        riskLevel = "low"
    ),
    CAIRN_WRITE_GOALS(
        id = "cairn.write.goals",
        label = "Update Cairn Goals",
        description = "Propose or create linked goals and milestones in Cairn (requires approval on consequential edits).",
        isWrite = true,
        riskLevel = "consequential"
    ),
    CAIRN_READ_TASKS_TIMEBLOCKS(
        id = "cairn.read.tasks_timeblocks",
        label = "Read Tasks & Time Blocks",
        description = "View scheduled time blocks and daily focus minutes to connect workflows to your schedule.",
        isWrite = false,
        riskLevel = "low"
    ),
    CAIRN_WRITE_TASKS_TIMEBLOCKS(
        id = "cairn.write.tasks_timeblocks",
        label = "Create Tasks & Time Blocks",
        description = "Add new time blocks or mark linked focus tasks done in Cairn.",
        isWrite = true,
        riskLevel = "consequential"
    ),
    CAIRN_READ_HABITS_ROUTINES(
        id = "cairn.read.habits_routines",
        label = "Read Habits & Routines",
        description = "View habit names, streaks, and life systems to link plugin workflows.",
        isWrite = false,
        riskLevel = "low"
    ),
    CAIRN_WRITE_HABITS_ROUTINES(
        id = "cairn.write.habits_routines",
        label = "Log Habits & Routines",
        description = "Log check-ins or create new habits in Cairn when a plugin workflow runs.",
        isWrite = true,
        riskLevel = "moderate"
    ),
    CAIRN_READ_LEARNING(
        id = "cairn.read.learning",
        label = "Read Learning Records",
        description = "View Feynman topics, spaced-repetition due counts, and study items.",
        isWrite = false,
        riskLevel = "low"
    ),
    CAIRN_WRITE_LEARNING(
        id = "cairn.write.learning",
        label = "Add Learning Records",
        description = "Save study takeaways or new recall topics into Cairn Learning.",
        isWrite = true,
        riskLevel = "moderate"
    ),
    CAIRN_READ_REMINDERS_SUMMARY(
        id = "cairn.read.reminders_summary",
        label = "Read Reminders Summary",
        description = "View non-sensitive reminder titles and times (never accesses phone alarm internals or Direct Boot).",
        isWrite = false,
        riskLevel = "low"
    ),
    CAIRN_WRITE_REMINDERS_NON_ALARM(
        id = "cairn.write.reminders_non_alarm",
        label = "Create Soft Reminders",
        description = "Schedule gentle in-app reminders without touching protected wake-up or medicine alarms.",
        isWrite = true,
        riskLevel = "consequential"
    ),
    CAIRN_READ_INSIGHTS_SUMMARY(
        id = "cairn.read.insights_summary",
        label = "Read Aggregate Insights",
        description = "View aggregate XP, streak, and completion counts without exposing private journal text.",
        isWrite = false,
        riskLevel = "low"
    );

    companion object {
        fun fromId(id: String): PluginWorkspaceCapability? = entries.firstOrNull { it.id == id }
    }
}

enum class PluginPlacementOption(
    val id: String,
    val label: String,
    val description: String
) {
    DEDICATED_SCREEN("dedicated_screen", "Own Full Screen", "Open as a complete multi-screen workspace from Plugins."),
    TODAY_CARD("today_card", "Today Card", "Show a compact live summary card right on your Today screen."),
    NAV_PIN("nav_pin", "Navigation Pin", "Pin a quick shortcut in Cairn's main navigation menu."),
    QUICK_ACTION("quick_action", "Quick Action", "Add a one-tap launch action to the Quick Action sheet."),
    DEEP_LINK("deep_link", "Deep Link", "Allow opening directly via plugin://<id>/<screen> links.");

    companion object {
        fun fromId(id: String): PluginPlacementOption? = entries.firstOrNull { it.id == id }
    }
}

enum class WorkspaceBlockType(
    val id: String,
    val label: String,
    val category: String
) {
    METRIC_SUMMARY("metric_summary", "Metric / KPI Card", "Dashboard"),
    PROGRESS_BAR("progress_bar", "Progress Bar", "Dashboard"),
    CARD("card", "Info / Prompt Card", "Content"),
    FORM("form", "Data Entry Form", "Data"),
    RECORD_LIST("record_list", "Records List", "Data"),
    SEARCH_FILTER_BAR("search_filter_bar", "Search & Filter Bar", "Data"),
    TIMER("timer", "Focus / Session Timer", "Tools"),
    ACTION_BUTTON("action_button", "Workflow Action Button", "Workflow"),
    NAV_LINK("nav_link", "Screen Link Button", "Navigation"),
    SETTINGS_GROUP("settings_group", "Workspace Settings", "Settings");

    companion object {
        fun fromId(id: String): WorkspaceBlockType? = entries.firstOrNull { it.id == id }
    }
}

enum class WorkspaceFieldType(val id: String, val label: String) {
    TEXT("text", "Short Text"),
    MULTILINE("multiline", "Long Note"),
    NUMBER("number", "Number"),
    BOOLEAN("boolean", "Yes / No Switch"),
    CHOICE("choice", "Choice List"),
    DATE("date", "Date (YYYY-MM-DD)"),
    DURATION_MINUTES("duration_minutes", "Duration (Minutes)"),
    RATING("rating", "Rating (1-5)"),
    RELATION_COLLECTION("relation_collection", "Link to Another Collection"),
    RELATION_CAIRN("relation_cairn", "Link to Cairn Item");

    companion object {
        fun fromId(id: String): WorkspaceFieldType? = entries.firstOrNull { it.id == id }
    }
}

@Serializable
data class WorkspaceFieldSchema(
    val key: String,
    val label: String,
    val type: String = WorkspaceFieldType.TEXT.id,
    val required: Boolean = false,
    val defaultValue: String = "",
    val placeholder: String = "",
    val options: List<String> = emptyList(),
    val minNumber: Double? = null,
    val maxNumber: Double? = null,
    val maxLength: Int = 500,
    val targetCollectionId: String? = null,
    val targetCairnArea: String? = null // "goals" | "tasks_timeblocks" | "habits_routines" | "learning" | "reminders"
)

@Serializable
data class WorkspaceCollectionSchema(
    val id: String,
    val name: String,
    val description: String = "",
    val fields: List<WorkspaceFieldSchema> = emptyList(),
    val primaryDisplayField: String = "title",
    val secondaryDisplayField: String = "",
    val searchableFields: List<String> = emptyList()
)

@Serializable
data class WorkspaceConditionExpr(
    val leftOperand: String, // variable name, "input.<field>", or literal
    val operator: String = "equals", // equals | not_equals | gt | gte | lt | lte | contains | is_empty | is_not_empty
    val rightOperand: String = ""
)

@Serializable
data class WorkspaceConditionGroup(
    val combinator: String = "AND", // "AND" | "OR"
    val conditions: List<WorkspaceConditionExpr> = emptyList()
)

@Serializable
data class WorkspaceWorkflowStep(
    val stepId: String,
    val type: String, // condition_branch | calculate | aggregate | set_variable | save_record | update_record | delete_record | navigate_screen | cairn_action | show_message
    val label: String = "",
    // For condition_branch
    val conditionGroup: WorkspaceConditionGroup? = null,
    val thenSteps: List<WorkspaceWorkflowStep> = emptyList(),
    val elseSteps: List<WorkspaceWorkflowStep> = emptyList(),
    // For calculate: targetVar = op(leftExpr, rightExpr)
    val targetVariable: String = "",
    val calcOp: String = "add", // add | sub | mul | div | round | clamp | percent
    val leftExpr: String = "",
    val rightExpr: String = "",
    val clampMin: Double? = null,
    val clampMax: Double? = null,
    // For aggregate: targetVar = aggOp(collectionId, fieldKey)
    val collectionId: String = "",
    val aggregateOp: String = "count", // count | sum | avg | min | max | streak_days
    val aggregateField: String = "",
    val filterField: String = "",
    val filterEquals: String = "",
    // For set_variable / show_message
    val valueTemplate: String = "",
    // For save_record / update_record / delete_record
    val fieldMapping: Map<String, String> = emptyMap(),
    val recordIdExpr: String = "",
    // For navigate_screen
    val targetScreenId: String = "",
    // For cairn_action (brokered through capability permissions!)
    val cairnActionType: String = "", // log_habit | create_timeblock | create_goal | add_learning | create_reminder
    val cairnCapabilityRequired: String = "",
    val cairnActionParams: Map<String, String> = emptyMap(),
    val requiresConfirmation: Boolean = false
)

@Serializable
data class WorkspaceWorkflowDef(
    val id: String,
    val name: String,
    val description: String = "",
    val triggerType: String = "button_tap", // button_tap | form_submit | screen_open | record_saved | cairn_habit_logged | cairn_timeblock_completed | optional_daily_schedule
    val triggerSourceId: String = "", // blockId, collectionId, or screenId
    val scheduleHintHm: String = "", // optional HH:mm for in-app schedule check (never phone alarms)
    val steps: List<WorkspaceWorkflowStep> = emptyList()
)

@Serializable
data class WorkspaceBlockDef(
    val id: String,
    val type: String = WorkspaceBlockType.CARD.id,
    val title: String,
    val subtitle: String = "",
    val body: String = "",
    val collectionId: String = "",
    val workflowId: String = "",
    val targetScreenId: String = "",
    val variableKey: String = "",
    val targetMaxVariable: String = "",
    val unitLabel: String = "",
    val actionLabel: String = "",
    val timerMinutes: Int = 25,
    val filterField: String = "",
    val filterOptions: List<String> = emptyList(),
    val visibleWhen: WorkspaceConditionExpr? = null,
    val settingKeys: List<String> = emptyList()
)

@Serializable
data class WorkspaceScreenDef(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val iconName: String = "layers",
    val blocks: List<WorkspaceBlockDef> = emptyList()
)

@Serializable
data class WorkspaceVariableDef(
    val key: String,
    val label: String,
    val type: String = "text", // text | number | boolean
    val defaultValue: String = ""
)

@Serializable
data class PluginWorkspaceV2Package(
    val formatVersion: Int = 2,
    val pluginId: String,
    val name: String,
    val description: String = "",
    val author: String = "Local User",
    val version: String = "1.0.0",
    val versionCode: Int = 1,
    val placements: List<String> = listOf(PluginPlacementOption.DEDICATED_SCREEN.id),
    val requestedCapabilities: List<String> = listOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id),
    val screens: List<WorkspaceScreenDef> = emptyList(),
    val collections: List<WorkspaceCollectionSchema> = emptyList(),
    val variables: List<WorkspaceVariableDef> = emptyList(),
    val workflows: List<WorkspaceWorkflowDef> = emptyList(),
    val packageSha256: String = ""
)

@Serializable
data class WorkspaceRecord(
    val id: String,
    val collectionId: String,
    val fields: Map<String, String> = emptyMap(),
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class PluginWorkspaceRuntimeState(
    val pluginId: String,
    val activeScreenId: String = "dashboard",
    val variables: Map<String, String> = emptyMap(),
    val recordsByCollection: Map<String, List<WorkspaceRecord>> = emptyMap(),
    val activeSearchQuery: String = "",
    val activeFilters: Map<String, String> = emptyMap(),
    val lastScheduleRunDate: String = "",
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class PluginWorkspaceRollbackSnapshot(
    val previousPackage: PluginWorkspaceV2Package,
    val previousGrantedCapabilities: List<String>,
    val previousState: PluginWorkspaceRuntimeState,
    val capturedAtEpochMs: Long
)

@Serializable
data class InstalledPluginWorkspaceV2(
    val pluginId: String,
    val name: String,
    val description: String,
    val version: String,
    val versionCode: Int,
    val enabled: Boolean = true,
    val activePlacements: List<String> = listOf(PluginPlacementOption.DEDICATED_SCREEN.id),
    val grantedCapabilities: List<String> = listOf(PluginWorkspaceCapability.PLUGIN_STORAGE.id),
    val packageSha256: String = "",
    val installedAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
    val hasRollbackSnapshot: Boolean = false,
    val previousVersion: String? = null
)

@Serializable
data class PluginWorkspaceV2Registry(
    val schemaVersion: Int = 2,
    val plugins: List<InstalledPluginWorkspaceV2> = emptyList()
)

@Serializable
data class PluginWorkspaceOrphanedData(
    val pluginId: String,
    val pluginName: String,
    val recordCount: Int,
    val updatedAtEpochMs: Long
)

data class PlainLanguageValidationIssue(
    val severity: String, // "error" | "warning"
    val location: String,
    val headline: String,
    val fixHint: String,
    val screenId: String? = null
)

data class PluginWorkspaceValidationReport(
    val valid: Boolean,
    val issues: List<PlainLanguageValidationIssue>,
    val packageSha256: String
)

data class PluginPermissionDiff(
    val pluginId: String,
    val isUpdate: Boolean,
    val previousVersion: String?,
    val incomingVersion: String,
    val addedCapabilities: List<String>,
    val unchangedCapabilities: List<String>,
    val removedCapabilities: List<String>,
    val hardDeniedCapabilities: List<String>
)

data class PendingPluginCairnAction(
    val actionId: String,
    val pluginId: String,
    val pluginName: String,
    val actionType: String,
    val capabilityId: String,
    val summary: String,
    val params: Map<String, String>,
    val requiresConfirmation: Boolean
)

data class WorkflowExecutionResult(
    val ok: Boolean,
    val nextState: PluginWorkspaceRuntimeState,
    val messages: List<String> = emptyList(),
    val pendingHostActions: List<PendingPluginCairnAction> = emptyList(),
    val blockedPermissionNotices: List<String> = emptyList(),
    val errorMessage: String? = null,
    val stepsExecuted: Int = 0
)

data class ScopedCairnEntityOption(
    val area: String,
    val entityId: String,
    val title: String,
    val subtitle: String = ""
)

data class ScopedCairnSnapshotForPlugin(
    val goals: List<ScopedCairnEntityOption> = emptyList(),
    val tasksAndTimeBlocks: List<ScopedCairnEntityOption> = emptyList(),
    val habitsAndRoutines: List<ScopedCairnEntityOption> = emptyList(),
    val learningRecords: List<ScopedCairnEntityOption> = emptyList(),
    val remindersSummary: List<ScopedCairnEntityOption> = emptyList(),
    val insightsMetrics: Map<String, String> = emptyMap()
)
