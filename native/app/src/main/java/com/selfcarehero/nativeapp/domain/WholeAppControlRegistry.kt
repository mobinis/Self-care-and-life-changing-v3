package com.selfcarehero.nativeapp.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.Locale
import kotlin.math.roundToInt

@Serializable
enum class ToolRiskTier {
    READ_ONLY,
    LOW_RISK,
    CONSEQUENTIAL,
    SENSITIVE
}

@Serializable
data class AgentToolDefinition(
    val name: String,
    val category: String,
    val label: String,
    val description: String,
    val riskTier: ToolRiskTier,
    val parametersSchema: JsonObject,
    val supportsUndo: Boolean = true
)

sealed interface AgentHostEffect {
    data class Navigate(val routeId: String, val growthHubId: String? = null) : AgentHostEffect
    data class OpenBreathPacer(val techniqueId: String? = null) : AgentHostEffect
    data class OpenFocusTimer(val linkedBlockId: String? = null, val durationMinutes: Int? = null, val title: String? = null) : AgentHostEffect
}

@Serializable
data class AgentExecutedActionRecord(
    val id: String,
    val toolName: String,
    val category: String,
    val riskTier: ToolRiskTier,
    val summary: String,
    val beforeStateJson: String? = null,
    val afterSummary: String = "",
    val timestampMs: Long = 0L,
    val undone: Boolean = false
)

@Serializable
data class AgentPendingActionProposal(
    val id: String,
    val toolName: String,
    val category: String,
    val riskTier: ToolRiskTier,
    val summary: String,
    val rationale: String = "",
    val argsJson: String,
    val status: String = "pending", // "pending" | "approved" | "rejected" | "failed"
    val createdAtMs: Long = 0L,
    val validationError: String? = null
)

data class ToolExecutionResult(
    val ok: Boolean,
    val summary: String,
    val outputJson: JsonObject,
    val nextState: AppState? = null,
    val hostEffect: AgentHostEffect? = null,
    val beforeStateJson: String? = null,
    val rejectedReason: String? = null
)

object WholeAppControlRegistry {

    private fun objSchema(
        properties: Map<String, JsonObject>,
        required: List<String> = emptyList()
    ): JsonObject = buildJsonObject {
        put("type", "object")
        put("properties", JsonObject(properties))
        if (required.isNotEmpty()) {
            put("required", buildJsonArray { required.forEach { add(JsonPrimitive(it)) } })
        }
    }

    private fun strProp(desc: String, enumVals: List<String>? = null): JsonObject = buildJsonObject {
        put("type", "string")
        put("description", desc)
        if (!enumVals.isNullOrEmpty()) {
            put("enum", buildJsonArray { enumVals.forEach { add(JsonPrimitive(it)) } })
        }
    }

    private fun intProp(desc: String): JsonObject = buildJsonObject {
        put("type", "integer")
        put("description", desc)
    }

    private fun boolProp(desc: String): JsonObject = buildJsonObject {
        put("type", "boolean")
        put("description", desc)
    }

    val TOOLS: List<AgentToolDefinition> = listOf(
        // === 13 READ_ONLY TOOLS ===
        AgentToolDefinition(
            name = "inspect_today_overview",
            category = "today",
            label = "Inspect Today",
            description = "Read today's active habits, completion counts, next-best recommendation, and MVD status.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(emptyMap()),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "list_time_blocks",
            category = "timeblocking",
            label = "List Time Blocks",
            description = "List scheduled, flexible, and completed time blocks for a date (YYYY-MM-DD, defaults to today).",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(mapOf("dateYmd" to strProp("Optional date YYYY-MM-DD"))),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "find_free_time_windows",
            category = "timeblocking",
            label = "Find Free Windows",
            description = "Find open schedule gaps today that fit at least minMinutes between wake and bedtime.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(mapOf("minMinutes" to intProp("Minimum window duration in minutes (default 25)"))),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "list_goals_and_roadmap",
            category = "growth",
            label = "List Goals & Roadmap",
            description = "Read active connected goals, roadmap goals, and open roadmap steps.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(emptyMap()),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "list_life_systems",
            category = "systems",
            label = "List Life Systems",
            description = "Inspect all repeatable Life Systems including minimum/standard actions, anchors, and fallback plans.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(emptyMap()),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "list_habits_and_skills",
            category = "growth",
            label = "List Habits & Skills",
            description = "List active habits, skills, practice minutes, and today's check-in status.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(emptyMap()),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "list_due_recall_and_learning",
            category = "recall",
            label = "List Due Recall",
            description = "Inspect Feynman recall cards and spaced-repetition items due today.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(emptyMap()),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "inspect_life_atlas",
            category = "life_atlas",
            label = "Inspect Life Atlas",
            description = "Read Life Atlas IRL trackers, overdue items, due today counts, and metrics.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(mapOf("filter" to strProp("Filter: all or due", listOf("all", "due")))),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "inspect_insights_and_trends",
            category = "insights",
            label = "Inspect Insights",
            description = "Read 7-day completion rates, XP progression, mood trend, and urge surfing outcomes.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(emptyMap()),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "list_journal_summaries",
            category = "reflect",
            label = "Journal Stats",
            description = "Read privacy-safe mood scores, dates, and tags for recent journal entries.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(mapOf("limit" to intProp("Max entries to summarize (default 8)"))),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "list_gentle_reminders",
            category = "reminders",
            label = "List Reminders",
            description = "Inspect active gentle reminders and verify locked hard wake/medicine alarm boundaries.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(emptyMap()),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "list_courses_and_library",
            category = "library",
            label = "List Courses & Library",
            description = "Inspect courses (with progress % and next lesson), books, masterclass videos, study queue counts, and study minutes.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(mapOf("filter" to strProp("Optional filter: all, courses, books, videos, queue", listOf("all", "courses", "books", "videos", "queue")))),
            supportsUndo = false
        ),
        AgentToolDefinition(
            name = "search_workspace",
            category = "search",
            label = "Search Workspace",
            description = "Search across habits, goals, roadmap steps, time blocks, Life Systems, Life Atlas, courses, books, videos, and learned items.",
            riskTier = ToolRiskTier.READ_ONLY,
            parametersSchema = objSchema(mapOf("query" to strProp("Search keyword")), required = listOf("query")),
            supportsUndo = false
        ),

        // === 20 WRITE & WHOLE-APP CONTROL TOOLS ===
        AgentToolDefinition(
            name = "log_habit_checkin",
            category = "today",
            label = "Check In Habit",
            description = "Toggle or record today's check-in for a habit or skill by id or name.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(mapOf("habitQuery" to strProp("Habit id or title substring")), required = listOf("habitQuery"))
        ),
        AgentToolDefinition(
            name = "add_habit_or_skill",
            category = "growth",
            label = "Add Habit / Skill",
            description = "Create a new habit or skill item in a pillar.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "title" to strProp("Short clear habit or skill title"),
                    "nature" to strProp("habit or skill", listOf("habit", "skill")),
                    "pillar" to strProp("Pillar hint: body, mind, build, learn, care"),
                    "anchor" to strProp("Optional if-then implementation cue")
                ),
                required = listOf("title")
            )
        ),
        AgentToolDefinition(
            name = "create_time_block",
            category = "timeblocking",
            label = "Create Time Block",
            description = "Schedule a time block today or on a specific date; auto-fits next open window if startTime is omitted.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "title" to strProp("Block title"),
                    "durationMinutes" to intProp("Duration 5..240 minutes (default 30)"),
                    "startTime" to strProp("Optional 24h HH:mm; leave blank to auto-fit next open slot"),
                    "dateYmd" to strProp("Optional YYYY-MM-DD (defaults to today)"),
                    "category" to strProp("Category", listOf("deep-work", "admin", "recovery", "fitness", "creative", "personal"))
                ),
                required = listOf("title")
            )
        ),
        AgentToolDefinition(
            name = "complete_or_skip_time_block",
            category = "timeblocking",
            label = "Update Time Block Status",
            description = "Mark an existing time block completed, paused, or skipped by blockId or title.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "blockQuery" to strProp("Time block ID or title substring"),
                    "status" to strProp("Target status", listOf("completed", "skipped", "paused"))
                ),
                required = listOf("blockQuery", "status")
            )
        ),
        AgentToolDefinition(
            name = "reschedule_time_block",
            category = "timeblocking",
            label = "Reschedule Time Block",
            description = "Move a non-hard-alarm time block to a new HH:mm time or YYYY-MM-DD date.",
            riskTier = ToolRiskTier.CONSEQUENTIAL,
            parametersSchema = objSchema(
                mapOf(
                    "blockQuery" to strProp("Block ID or title substring"),
                    "startTime" to strProp("New 24h HH:mm time"),
                    "dateYmd" to strProp("Optional YYYY-MM-DD target date")
                ),
                required = listOf("blockQuery", "startTime")
            )
        ),
        AgentToolDefinition(
            name = "add_goal",
            category = "growth",
            label = "Create Goal",
            description = "Add a connected goal or roadmap goal with priority and optional target date.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "title" to strProp("Goal title"),
                    "description" to strProp("Short outcome & why it matters"),
                    "priority" to strProp("Priority", listOf("low", "medium", "high")),
                    "targetDate" to strProp("Optional target YYYY-MM-DD")
                ),
                required = listOf("title")
            )
        ),
        AgentToolDefinition(
            name = "update_goal_status",
            category = "growth",
            label = "Update Goal Status",
            description = "Update status or priority on an existing connected or roadmap goal.",
            riskTier = ToolRiskTier.CONSEQUENTIAL,
            parametersSchema = objSchema(
                mapOf(
                    "goalQuery" to strProp("Goal ID or title substring"),
                    "status" to strProp("Target status", listOf("active", "paused", "completed")),
                    "priority" to strProp("Optional priority", listOf("low", "medium", "high"))
                ),
                required = listOf("goalQuery")
            )
        ),
        AgentToolDefinition(
            name = "add_roadmap_step",
            category = "growth",
            label = "Add Roadmap Step",
            description = "Add an actionable step under an existing roadmap goal (or the newest active goal).",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "title" to strProp("Concrete step title"),
                    "goalQuery" to strProp("Optional parent goal ID or title substring"),
                    "plannedDate" to strProp("Optional YYYY-MM-DD date"),
                    "durationMinutes" to intProp("Optional estimated duration in minutes")
                ),
                required = listOf("title")
            )
        ),
        AgentToolDefinition(
            name = "complete_roadmap_step",
            category = "growth",
            label = "Complete Roadmap Step",
            description = "Mark an open roadmap step completed by ID or title substring.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(mapOf("stepQuery" to strProp("Step ID or title substring")), required = listOf("stepQuery"))
        ),
        AgentToolDefinition(
            name = "create_life_system",
            category = "systems",
            label = "Create Life System",
            description = "Design a repeatable Life System with minimum (bad-day), standard actions, cue trigger, and recovery plan.",
            riskTier = ToolRiskTier.CONSEQUENTIAL,
            parametersSchema = objSchema(
                mapOf(
                    "name" to strProp("System name"),
                    "minimumAction" to strProp("Smallest 60-second or bad-day minimum action"),
                    "standardAction" to strProp("Normal day action"),
                    "triggerCue" to strProp("Existing daily cue / anchor"),
                    "preferredTime" to strProp("Preferred window", listOf("morning", "afternoon", "evening", "anytime"))
                ),
                required = listOf("name", "minimumAction", "standardAction")
            )
        ),
        AgentToolDefinition(
            name = "log_learning_note",
            category = "recall",
            label = "Save Learning / Recall Card",
            description = "Save a key takeaway and spaced-repetition recall card.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "title" to strProp("Topic title"),
                    "takeaway" to strProp("Concise core insight"),
                    "recallPrompt" to strProp("Optional Feynman test-yourself question")
                ),
                required = listOf("title", "takeaway")
            )
        ),
        AgentToolDefinition(
            name = "log_skill_practice",
            category = "growth",
            label = "Log Skill Practice",
            description = "Record focused practice minutes onto a skill and emit an activity entry.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "skillQuery" to strProp("Skill ID or name"),
                    "minutes" to intProp("Minutes practiced (5..240)"),
                    "note" to strProp("Optional practice reflection")
                ),
                required = listOf("skillQuery", "minutes")
            )
        ),
        AgentToolDefinition(
            name = "log_life_atlas_entry",
            category = "life_atlas",
            label = "Log Life Atlas Item",
            description = "Record progress or completion on an active Life Atlas tracker.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "itemQuery" to strProp("Life Atlas item ID or title"),
                    "delta" to strProp("Optional numeric increment (e.g. '1' or '500')"),
                    "note" to strProp("Optional note")
                ),
                required = listOf("itemQuery")
            )
        ),
        AgentToolDefinition(
            name = "add_reflection_note",
            category = "reflect",
            label = "Add Journal Note",
            description = "Save a structured reflection note to Journal with mood (0..4) and tags.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "text" to strProp("Reflection note body"),
                    "mood" to intProp("Mood rating 0 (rough) .. 4 (great), default 3"),
                    "tag" to strProp("Optional tag such as focus, gratitude, clarity")
                ),
                required = listOf("text")
            )
        ),
        AgentToolDefinition(
            name = "create_gentle_reminder",
            category = "reminders",
            label = "Create Gentle Reminder",
            description = "Add a non-intrusive normal gentle reminder (never touches or replaces hard wake/medicine alarms).",
            riskTier = ToolRiskTier.CONSEQUENTIAL,
            parametersSchema = objSchema(
                mapOf(
                    "title" to strProp("Reminder title"),
                    "timeHm" to strProp("24h HH:mm reminder time"),
                    "deliveryMode" to strProp("Must be 'normal'; hard alarms cannot be set by AI")
                ),
                required = listOf("title", "timeHm")
            )
        ),
        AgentToolDefinition(
            name = "update_appearance_or_mvd",
            category = "settings",
            label = "Toggle MVD / Theme",
            description = "Enable or disable Low-Energy / MVD mode, or adjust dark mode preference.",
            riskTier = ToolRiskTier.CONSEQUENTIAL,
            parametersSchema = objSchema(
                mapOf(
                    "mvdEnabled" to boolProp("Set true to activate Minimum Viable Day low-energy mode, false for full view"),
                    "darkMode" to boolProp("Optional true/false for dark theme")
                )
            )
        ),
        AgentToolDefinition(
            name = "toggle_course_lesson",
            category = "library",
            label = "Toggle Course Lesson",
            description = "Complete or toggle a course lesson (defaults to the course's next incomplete lesson when lessonQuery is omitted).",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "courseQuery" to strProp("Course ID or title substring"),
                    "lessonQuery" to strProp("Optional lesson ID or title substring")
                ),
                required = listOf("courseQuery")
            )
        ),
        AgentToolDefinition(
            name = "log_course_study_session",
            category = "library",
            label = "Log Course Study",
            description = "Record focused study minutes, optional notes, and optional spaced-recall takeaway on a course.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "courseQuery" to strProp("Course ID or title substring"),
                    "durationMinutes" to intProp("Minutes studied (1..600, default 25)"),
                    "lessonQuery" to strProp("Optional lesson ID or title substring"),
                    "recallSummary" to strProp("Optional key insight to reinforce recall"),
                    "markLessonComplete" to boolProp("Optional true to also mark the lesson completed")
                ),
                required = listOf("courseQuery", "durationMinutes")
            )
        ),
        AgentToolDefinition(
            name = "schedule_learning_block",
            category = "library",
            label = "Schedule Study Block",
            description = "Schedule a course lesson, book reading, or masterclass video into today's next open circadian focus window.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "entityType" to strProp("Resource type: course, book, or video", listOf("course", "book", "video")),
                    "query" to strProp("Course, book, or video ID or title substring"),
                    "durationMinutes" to intProp("Optional duration in minutes (10..120)")
                ),
                required = listOf("entityType", "query")
            )
        ),
        AgentToolDefinition(
            name = "navigate_or_launch_tool",
            category = "navigation",
            label = "Navigate / Launch Tool",
            description = "Navigate to a Cairn screen/hub or launch the Breath Pacer or Focus Timer.",
            riskTier = ToolRiskTier.LOW_RISK,
            parametersSchema = objSchema(
                mapOf(
                    "target" to strProp(
                        "Destination route or modal",
                        listOf("today", "timeblocking", "growth", "insights", "reflect", "urge", "settings", "reminders", "plugins", "breath_pacer", "focus_timer")
                    ),
                    "growthHub" to strProp("Optional growth hub: domains, systems, roadmap, mindmap, body, recall, library, virtues, life_atlas")
                ),
                required = listOf("target")
            ),
            supportsUndo = false
        )
    )

    fun findTool(name: String): AgentToolDefinition? = TOOLS.firstOrNull { it.name == name }

    fun describeArgumentsSummary(toolName: String, args: JsonObject): String {
        fun s(k: String): String = (args[k] as? JsonPrimitive)?.content?.trim().orEmpty()
        return when (toolName) {
            "log_habit_checkin" -> "Check in '${s("habitQuery")}'"
            "add_habit_or_skill" -> "Add ${s("nature").ifBlank { "habit" }} '${s("title")}'"
            "create_time_block" -> "Schedule '${s("title")}' (${s("durationMinutes").ifBlank { "30" }}m @ ${s("startTime").ifBlank { "auto-slot" }})"
            "complete_or_skip_time_block" -> "Mark '${s("blockQuery")}' as ${s("status").ifBlank { "completed" }}"
            "reschedule_time_block" -> "Reschedule '${s("blockQuery")}' -> ${s("startTime")}"
            "add_goal" -> "Create goal '${s("title")}'"
            "update_goal_status" -> "Update goal '${s("goalQuery")}' -> ${s("status").ifBlank { s("priority") }}"
            "add_roadmap_step" -> "Add roadmap step '${s("title")}'"
            "complete_roadmap_step" -> "Complete step '${s("stepQuery")}'"
            "create_life_system" -> "Create Life System '${s("name")}' (min: ${s("minimumAction")})"
            "log_learning_note" -> "Save recall card '${s("title")}'"
            "log_skill_practice" -> "Log ${s("minutes")}m practice for '${s("skillQuery")}'"
            "log_life_atlas_entry" -> "Log Life Atlas entry for '${s("itemQuery")}'"
            "add_reflection_note" -> "Save reflection note (${s("text").take(42)}...)"
            "create_gentle_reminder" -> "Gentle reminder '${s("title")}' at ${s("timeHm")}"
            "update_appearance_or_mvd" -> "Update MVD=${s("mvdEnabled").ifBlank { "unchanged" }}"
            "toggle_course_lesson" -> "Toggle lesson in '${s("courseQuery")}'"
            "log_course_study_session" -> "Log ${s("durationMinutes")}m course study on '${s("courseQuery")}'"
            "schedule_learning_block" -> "Schedule ${s("entityType")} block for '${s("query")}'"
            "navigate_or_launch_tool" -> "Open ${s("target")}${s("growthHub").takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}"
            else -> "$toolName(${args.entries.take(3).joinToString { "${it.key}=${it.value}" }})"
        }
    }

    fun executeTool(
        state: AppState,
        toolName: String,
        args: JsonObject,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        allowWrite: Boolean = true
    ): ToolExecutionResult {
        fun s(k: String): String = (args[k] as? JsonPrimitive)?.content?.trim().orEmpty()
        fun i(k: String): Int? = (args[k] as? JsonPrimitive)?.content?.toIntOrNull()
        fun d(k: String): Double? = (args[k] as? JsonPrimitive)?.content?.toDoubleOrNull()
        fun b(k: String): Boolean? = (args[k] as? JsonPrimitive)?.content?.lowercase(Locale.US)?.let {
            when (it) {
                "true" -> true
                "false" -> false
                else -> null
            }
        }

        val def = findTool(toolName)
            ?: return ToolExecutionResult(
                ok = false,
                summary = "Unknown tool '$toolName'",
                outputJson = buildJsonObject { put("error", "unknown_tool") },
                rejectedReason = "Tool '$toolName' is not registered."
            )

        if (def.riskTier != ToolRiskTier.READ_ONLY && !allowWrite) {
            return ToolExecutionResult(
                ok = false,
                summary = "Write tool requires approval in current flight mode",
                outputJson = buildJsonObject { put("blocked", "approval_required") },
                rejectedReason = "Write blocked pending approval"
            )
        }

        val beforeJson = if (def.riskTier != ToolRiskTier.READ_ONLY && def.supportsUndo) {
            SanctuaryJson.encodeToString(AppState.serializer(), state)
        } else null

        val nowMinutes = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())

        return when (toolName) {
            // === READ TOOLS ===
            "inspect_today_overview" -> {
                val center = TodayNavigationEngine.buildTodayCommandCenterState(state, todayStr = todayStr, nowMinutes = nowMinutes)
                val windows = AiContextGraphBuilder.computeFreeWindows(state, todayStr, nowMinutes)
                val payload = buildJsonObject {
                    put("today", todayStr)
                    put("scheduleStatus", center.scheduleStatus.name)
                    put("lowEnergyMode", center.lowEnergyMode)
                    put("nextBestTitle", center.nextBestStep.title)
                    put("openBlocks", center.quickStats.openBlocks)
                    put("completedBlocks", center.quickStats.completedBlocks)
                    put("dueRecall", center.quickStats.dueRecall)
                    put("freeWindows", buildJsonArray {
                        windows.forEach { w -> add(JsonPrimitive("${w.first}-${w.second} (${w.third}m)")) }
                    })
                }
                ToolExecutionResult(true, "Inspected Today (${center.quickStats.openBlocks} open blocks, ${windows.size} free slots)", payload)
            }
            "list_time_blocks" -> {
                val targetDate = s("dateYmd").takeIf { AiContextGraphBuilder.isSafeDateYmd(it) } ?: todayStr
                val list = state.timeBlocks.orEmpty().filter { it.date == targetDate && it.status != "retired" }
                val payload = buildJsonObject {
                    put("date", targetDate)
                    put("count", list.size)
                    put("blocks", buildJsonArray {
                        list.take(25).forEach { blk ->
                            add(buildJsonObject {
                                put("id", blk.id)
                                put("title", blk.title)
                                put("scheduledTime", blk.scheduledTime)
                                put("duration", blk.estimatedDurationMinutes)
                                put("status", blk.status ?: if (blk.completed) "completed" else "scheduled")
                                put("hardAlarmEnabled", blk.hardAlarmEnabled == true)
                            })
                        }
                    })
                }
                ToolExecutionResult(true, "Listed ${list.size} time blocks on $targetDate", payload)
            }
            "find_free_time_windows" -> {
                val minM = (i("minMinutes") ?: 25).coerceIn(10, 240)
                val windows = AiContextGraphBuilder.computeFreeWindows(state, todayStr, nowMinutes, minWindowMinutes = minM)
                val payload = buildJsonObject {
                    put("minMinutes", minM)
                    put("windows", buildJsonArray {
                        windows.forEach { (st, en, dur) ->
                            add(buildJsonObject {
                                put("startTime", st)
                                put("endTime", en)
                                put("minutes", dur)
                            })
                        }
                    })
                }
                ToolExecutionResult(true, "Found ${windows.size} open slots >= ${minM}m today", payload)
            }
            "list_goals_and_roadmap" -> {
                val cGoals = state.connectedGoals.orEmpty()
                val rGoals = state.roadmapGoals
                val steps = state.roadmapSteps.filter { it.isArchived != true }
                val payload = buildJsonObject {
                    put("connectedGoals", buildJsonArray {
                        cGoals.take(15).forEach { g ->
                            add(buildJsonObject { put("id", g.id); put("title", g.title); put("status", g.status); put("priority", g.priority) })
                        }
                    })
                    put("roadmapGoals", buildJsonArray {
                        rGoals.take(15).forEach { g ->
                            add(buildJsonObject { put("id", g.id); put("title", g.title); put("status", g.status); put("priority", g.priority) })
                        }
                    })
                    put("openSteps", buildJsonArray {
                        steps.filter { !it.isCompleted }.take(20).forEach { st ->
                            add(buildJsonObject { put("id", st.id); put("goalId", st.goalId); put("title", st.title); put("plannedDate", st.plannedDate ?: "") })
                        }
                    })
                }
                ToolExecutionResult(true, "Read ${cGoals.size + rGoals.size} goals and ${steps.count { !it.isCompleted }} open steps", payload)
            }
            "list_life_systems" -> {
                val sys = state.systems.orEmpty().filter { it.status != "archived" }
                val payload = buildJsonObject {
                    put("count", sys.size)
                    put("systems", buildJsonArray {
                        sys.take(15).forEach { item ->
                            add(buildJsonObject {
                                put("id", item.id)
                                put("name", item.name)
                                put("status", item.status)
                                put("minimum", item.minimum.title)
                                put("standard", item.standard.title)
                                put("trigger", item.trigger ?: "")
                            })
                        }
                    })
                }
                ToolExecutionResult(true, "Listed ${sys.size} Life Systems", payload)
            }
            "list_habits_and_skills" -> {
                val doneToday = state.ev.filter { it.d == todayStr && it.c > 0 }.map { it.n }.toSet()
                val nodes = state.nodes.filter { it.p != "0" && it.isArchived != true }
                val payload = buildJsonObject {
                    put("items", buildJsonArray {
                        nodes.take(25).forEach { n ->
                            add(buildJsonObject {
                                put("id", n.id)
                                put("name", n.n)
                                put("nature", n.nature)
                                put("doneToday", n.id in doneToday)
                                put("practiceMinutesTotal", n.practiceMinutesTotal ?: 0)
                            })
                        }
                    })
                }
                ToolExecutionResult(true, "Listed ${nodes.size} active habits/skills", payload)
            }
            "list_due_recall_and_learning" -> {
                val due = SpacedRepetitionEngine.getDueLearnedItems(state.learnedItems.orEmpty(), todayStr)
                val payload = buildJsonObject {
                    put("dueCount", due.size)
                    put("totalLearned", state.learnedItems.orEmpty().size)
                    put("dueItems", buildJsonArray {
                        due.take(12).forEach { item ->
                            add(buildJsonObject {
                                put("id", item.id)
                                put("title", item.title)
                                put("takeaway", item.takeaway.take(160))
                                put("mastery", item.masteryLevel)
                            })
                        }
                    })
                }
                ToolExecutionResult(true, "Found ${due.size} due recall cards", payload)
            }
            "inspect_life_atlas" -> {
                val filterDue = s("filter").equals("due", ignoreCase = true)
                val summary = LifeAtlasEngine.buildSummary(state, todayStr = todayStr)
                val dueToday = summary.snapshots.count { it.dueState == LifeAtlasDueState.DUE_TODAY }
                val source = if (filterDue) summary.attentionSnapshots else summary.snapshots
                val payload = buildJsonObject {
                    put("activeCount", summary.totalActive)
                    put("dueOrOverdueCount", summary.dueOrOverdueCount)
                    put("dueTodayCount", dueToday)
                    put("items", buildJsonArray {
                        source.take(15).forEach { snap ->
                            add(buildJsonObject {
                                put("id", snap.item.id)
                                put("title", snap.item.title)
                                put("dueState", snap.dueState.label)
                                put("value", snap.primaryDisplayValue)
                            })
                        }
                    })
                }
                ToolExecutionResult(true, "Inspected Life Atlas (${summary.dueOrOverdueCount} due/overdue, ${summary.loggedTodayCount} logged today)", payload)
            }
            "inspect_insights_and_trends" -> {
                val prog = XpAndStreakEngine.computeProgression(state.ev)
                val weekly = AnalyticsAndReviewEngine.computeWeeklyInsights(state)
                val payload = buildJsonObject {
                    put("level", prog.level)
                    put("rankTitle", prog.rankTitle)
                    put("totalXp", prog.totalXp)
                    put("weeklyXp", weekly.totalXp)
                    put("weeklyCompletions", weekly.totalCompletions)
                    put("averageMood", weekly.averageMood)
                    put("urgesTotal", state.urges.size)
                    put("urgesResisted", state.urges.count { it.outcomeStatus == "SURFED" || it.outcomeStatus == "RESISTED" })
                }
                ToolExecutionResult(true, "Read insights (Lvl ${prog.level}, ${weekly.totalCompletions} weekly check-ins)", payload)
            }
            "list_journal_summaries" -> {
                val limit = (i("limit") ?: 8).coerceIn(1, 20)
                val recent = state.jr.take(limit)
                val payload = buildJsonObject {
                    put("count", state.jr.size)
                    put("entries", buildJsonArray {
                        recent.forEach { j ->
                            add(buildJsonObject {
                                put("id", j.id)
                                put("date", j.d)
                                put("mood", j.m)
                                put("tags", buildJsonArray { j.g.forEach { add(JsonPrimitive(it)) } })
                                put("lengthChars", j.t.length)
                            })
                        }
                    })
                }
                ToolExecutionResult(true, "Summarized ${recent.size} recent journal dates/moods", payload)
            }
            "list_gentle_reminders" -> {
                val normal = state.rm.filter { it.deliveryMode != "hard" }
                val hardCount = state.rm.count { it.deliveryMode == "hard" } +
                    state.multiDayAlarms.orEmpty().count { it.deliveryMode == "hard" }
                val payload = buildJsonObject {
                    put("gentleCount", normal.size)
                    put("protectedHardAlarmsCount", hardCount)
                    put("gentleReminders", buildJsonArray {
                        normal.take(15).forEach { r ->
                            add(buildJsonObject {
                                put("id", r.id)
                                put("title", r.n)
                                put("timeHm", r.tm)
                                put("active", r.active != false)
                            })
                        }
                    })
                }
                ToolExecutionResult(true, "Listed ${normal.size} gentle reminders ($hardCount hard alarms locked)", payload)
            }
            "list_courses_and_library" -> {
                val filter = s("filter").lowercase(Locale.US).ifBlank { "all" }
                val summary = CourseAndLearningProgressionEngine.computeCombinedLearningSummary(state, todayStr = todayStr)
                val courses = state.courses.orEmpty().let { list ->
                    if (filter == "queue") list.filter { it.inStudyQueue } else list
                }
                val books = state.bookResources.let { list ->
                    if (filter == "queue") list.filter { it.inStudyQueue } else list
                }
                val videos = state.videoResources.let { list ->
                    if (filter == "queue") list.filter { it.inStudyQueue } else list
                }
                val payload = buildJsonObject {
                    put("filter", filter)
                    put("queuedCount", summary.queuedCount)
                    put("totalStudyHours", summary.totalStudyHours)
                    put("weeklyLearningMinutes", summary.weeklyLearningMinutes)
                    put("recommendedNextAction", summary.recommendedNextAction)
                    if (filter in setOf("all", "courses", "queue")) {
                        put("courses", buildJsonArray {
                            courses.take(12).forEach { c ->
                                val snap = CourseAndLearningProgressionEngine.computeCourseProgress(c)
                                add(buildJsonObject {
                                    put("id", c.id)
                                    put("title", c.title)
                                    put("status", c.status)
                                    put("inStudyQueue", c.inStudyQueue)
                                    put("progressPercent", snap.progressPercent)
                                    put("completedLessons", snap.completedLessons)
                                    put("totalLessons", snap.totalLessons)
                                    put("nextLesson", snap.nextLesson?.title ?: "")
                                    put("studyMinutesLogged", c.studyMinutesLogged)
                                })
                            }
                        })
                    }
                    if (filter in setOf("all", "books", "queue")) {
                        put("books", buildJsonArray {
                            books.take(12).forEach { bk ->
                                add(buildJsonObject {
                                    put("id", bk.id)
                                    put("title", bk.title)
                                    put("author", bk.author)
                                    put("status", bk.status)
                                    put("inStudyQueue", bk.inStudyQueue)
                                    put("pagesRead", bk.pagesRead)
                                    put("totalPages", bk.totalPages)
                                    put("quotesCount", bk.favoriteQuotes.orEmpty().size)
                                })
                            }
                        })
                    }
                    if (filter in setOf("all", "videos", "queue")) {
                        put("videos", buildJsonArray {
                            videos.take(12).forEach { v ->
                                add(buildJsonObject {
                                    put("id", v.id)
                                    put("title", v.title)
                                    put("instructor", v.instructor ?: "")
                                    put("duration", v.durationLabel)
                                    put("inStudyQueue", v.inStudyQueue)
                                })
                            }
                        })
                    }
                }
                ToolExecutionResult(true, "Courses (${courses.size}), Books (${books.size}), Videos (${videos.size})", payload)
            }
            "search_workspace" -> {
                val q = s("query").lowercase(Locale.US)
                if (q.isBlank()) {
                    return ToolExecutionResult(false, "Missing search query", buildJsonObject { put("error", "empty_query") })
                }
                val hits = mutableListOf<String>()
                state.nodes.filter { it.isArchived != true && it.n.lowercase(Locale.US).contains(q) }.take(6).forEach {
                    hits += "habit/skill[${it.id}]: ${it.n}"
                }
                state.timeBlocks.orEmpty().filter { it.title.lowercase(Locale.US).contains(q) }.take(6).forEach {
                    hits += "timeblock[${it.id}]: ${it.title} (${it.date} ${it.scheduledTime})"
                }
                state.roadmapGoals.filter { it.title.lowercase(Locale.US).contains(q) }.take(6).forEach {
                    hits += "roadmapGoal[${it.id}]: ${it.title}"
                }
                state.systems.orEmpty().filter { it.name.lowercase(Locale.US).contains(q) }.take(6).forEach {
                    hits += "system[${it.id}]: ${it.name}"
                }
                state.learnedItems.orEmpty().filter { it.title.lowercase(Locale.US).contains(q) || it.takeaway.lowercase(Locale.US).contains(q) }.take(6).forEach {
                    hits += "learned[${it.id}]: ${it.title}"
                }
                state.courses.orEmpty().filter { c ->
                    c.title.lowercase(Locale.US).contains(q) ||
                        c.subtitle.lowercase(Locale.US).contains(q) ||
                        c.providerOrInstructor.lowercase(Locale.US).contains(q) ||
                        c.modules.any { m -> m.lessons.any { l -> l.title.lowercase(Locale.US).contains(q) } }
                }.take(6).forEach { c ->
                    hits += "course[${c.id}]: ${c.title} (${c.status})"
                }
                state.bookResources.filter {
                    it.title.lowercase(Locale.US).contains(q) || it.author.lowercase(Locale.US).contains(q)
                }.take(6).forEach { bk ->
                    hits += "book[${bk.id}]: ${bk.title} (${bk.pagesRead}/${bk.totalPages}p)"
                }
                state.videoResources.filter {
                    it.title.lowercase(Locale.US).contains(q) || (it.instructor ?: "").lowercase(Locale.US).contains(q)
                }.take(6).forEach { v ->
                    hits += "video[${v.id}]: ${v.title}"
                }
                state.lifeAtlasItems.orEmpty().filter { it.title.lowercase(Locale.US).contains(q) }.take(6).forEach {
                    hits += "lifeAtlas[${it.id}]: ${it.title}"
                }
                state.becomingPathways.orEmpty().filter { p ->
                    p.domainName.lowercase(Locale.US).contains(q) ||
                        p.directionStatement.lowercase(Locale.US).contains(q) ||
                        p.valuesWhy.lowercase(Locale.US).contains(q) ||
                        p.practices.any { pr -> !pr.isArchived && pr.title.lowercase(Locale.US).contains(q) }
                }.take(6).forEach { p ->
                    hits += "becoming[${p.id}]: ${p.domainName} (${p.status})"
                }
                WholeLifeDomainCatalog.DOMAINS.filter { d ->
                    d.title.lowercase(Locale.US).contains(q) ||
                        d.shortTitle.lowercase(Locale.US).contains(q) ||
                        d.summary.lowercase(Locale.US).contains(q) ||
                        d.lessons.any { l -> l.title.lowercase(Locale.US).contains(q) } ||
                        d.competencies.any { c -> c.title.lowercase(Locale.US).contains(q) }
                }.take(6).forEach { d ->
                    hits += "wholelife[${d.id}]: ${d.title} (${d.shortTitle})"
                }
                MoneyPillarEngine.sanitizeState(state.moneyPillar).ventures.filter { v ->
                    v.name.lowercase(Locale.US).contains(q) ||
                        v.targetAudience.lowercase(Locale.US).contains(q) ||
                        v.modelKind.label.lowercase(Locale.US).contains(q) ||
                        v.modelKind.id.lowercase(Locale.US).contains(q)
                }.take(4).forEach { v ->
                    hits += "venture[${v.id}]: ${v.name} (${v.status})"
                }
                val payload = buildJsonObject {
                    put("query", q)
                    put("hitCount", hits.size)
                    put("hits", buildJsonArray { hits.forEach { add(JsonPrimitive(it)) } })
                }
                ToolExecutionResult(true, "Found ${hits.size} workspace matches for '$q'", payload)
            }

            // === WRITE TOOLS ===
            "log_habit_checkin" -> {
                val q = s("habitQuery").lowercase(Locale.US)
                val target = state.nodes.firstOrNull {
                    it.p != "0" && it.isArchived != true && (it.id.equals(q, ignoreCase = true) || it.n.lowercase(Locale.US).contains(q))
                } ?: return ToolExecutionResult(false, "No habit matching '$q'", buildJsonObject { put("error", "not_found") })
                val next = XpAndStreakEngine.toggleHabit(state, target.id, todayStr = todayStr, nowMs = nowMs)
                val done = next.ev.any { it.n == target.id && it.d == todayStr }
                ToolExecutionResult(
                    ok = true,
                    summary = "${if (done) "Checked in" else "Unchecked"} '${target.n}'",
                    outputJson = buildJsonObject { put("habitId", target.id); put("name", target.n); put("doneToday", done) },
                    nextState = next,
                    beforeStateJson = beforeJson
                )
            }
            "add_habit_or_skill" -> {
                val title = s("title").take(80)
                if (title.isBlank()) return ToolExecutionResult(false, "Title required", buildJsonObject { put("error", "blank_title") })
                val nature = if (s("nature") == "skill") "skill" else "habit"
                val pillarHint = s("pillar").lowercase(Locale.US)
                val pillarId = state.nodes.firstOrNull {
                    it.p == "0" && (it.id.equals(pillarHint, ignoreCase = true) || it.n.lowercase(Locale.US).contains(pillarHint))
                }?.id ?: state.nodes.firstOrNull { it.p == "0" }?.id ?: "learn"
                val node = NodeItem(
                    id = DateTimeUtils.nextUniqueId("node_ai", nowMs),
                    p = pillarId,
                    e = if (nature == "skill") "🎯" else "✨",
                    n = title,
                    k = "check",
                    g = 1,
                    nature = nature,
                    ifThenAnchor = s("anchor").takeIf { it.isNotBlank() },
                    isCustom = true,
                    skillStage = if (nature == "skill") "learning" else null
                )
                val next = state.copy(nodes = state.nodes + node)
                ToolExecutionResult(
                    ok = true,
                    summary = "Added $nature '${node.n}'",
                    outputJson = buildJsonObject { put("nodeId", node.id); put("title", node.n) },
                    nextState = next,
                    beforeStateJson = beforeJson
                )
            }
            "create_time_block" -> {
                val title = s("title").take(96)
                if (title.isBlank()) return ToolExecutionResult(false, "Title required", buildJsonObject { put("error", "blank_title") })
                val dur = (i("durationMinutes") ?: 30).coerceIn(5, 240)
                val date = s("dateYmd").takeIf { AiContextGraphBuilder.isSafeDateYmd(it) } ?: todayStr
                val requestedStart = s("startTime")
                val freeSlot = AiContextGraphBuilder.computeFreeWindows(state, date, nowMinutes, dur).firstOrNull()?.first
                val startTime = when {
                    requestedStart.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$")) -> requestedStart
                    !freeSlot.isNullOrBlank() -> freeSlot
                    else -> DateTimeUtils.getCurrentTimeSlot()
                }
                val category = s("category").takeIf {
                    it in setOf("deep-work", "admin", "recovery", "fitness", "creative", "personal")
                } ?: "deep-work"
                val endTime = DateTimeUtils.calculateEndTime(startTime, dur)
                val block = TimeBlockTask(
                    id = DateTimeUtils.nextUniqueId("tb_ai", nowMs),
                    title = title,
                    category = category,
                    estimatedDurationMinutes = dur,
                    actualDurationMinutes = dur,
                    scheduledTime = startTime,
                    plannedEndTime = endTime,
                    date = date,
                    completed = false,
                    inTimeline = true,
                    status = "scheduled",
                    origin = "scheduled"
                )
                val next = state.copy(timeBlocks = state.timeBlocks.orEmpty() + block)
                ToolExecutionResult(
                    ok = true,
                    summary = "Scheduled '$title' ($date $startTime-$endTime, ${dur}m)",
                    outputJson = buildJsonObject { put("blockId", block.id); put("startTime", startTime); put("date", date) },
                    nextState = next,
                    beforeStateJson = beforeJson
                )
            }
            "complete_or_skip_time_block" -> {
                val q = s("blockQuery").lowercase(Locale.US)
                val st = s("status").lowercase(Locale.US)
                if (st !in setOf("completed", "skipped", "paused")) {
                    return ToolExecutionResult(false, "Invalid status '$st'", buildJsonObject { put("error", "invalid_status") })
                }
                val blk = state.timeBlocks.orEmpty().firstOrNull {
                    it.id.equals(q, ignoreCase = true) || (it.date == todayStr && it.title.lowercase(Locale.US).contains(q))
                } ?: state.timeBlocks.orEmpty().firstOrNull { it.title.lowercase(Locale.US).contains(q) }
                    ?: return ToolExecutionResult(false, "No time block matching '$q'", buildJsonObject { put("error", "not_found") })
                val updatedList = state.timeBlocks.orEmpty().map {
                    if (it.id == blk.id) it.copy(completed = st == "completed", status = st) else it
                }
                ToolExecutionResult(
                    ok = true,
                    summary = "Marked '${blk.title}' as $st",
                    outputJson = buildJsonObject { put("blockId", blk.id); put("status", st) },
                    nextState = state.copy(timeBlocks = updatedList),
                    beforeStateJson = beforeJson
                )
            }
            "reschedule_time_block" -> {
                val q = s("blockQuery").lowercase(Locale.US)
                val newTime = s("startTime")
                if (!newTime.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$"))) {
                    return ToolExecutionResult(false, "Use 24h HH:mm startTime", buildJsonObject { put("error", "invalid_time") })
                }
                val blk = state.timeBlocks.orEmpty().firstOrNull {
                    it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q)
                } ?: return ToolExecutionResult(false, "No time block matching '$q'", buildJsonObject { put("error", "not_found") })
                if (blk.hardAlarmEnabled == true) {
                    return ToolExecutionResult(
                        ok = false,
                        summary = "Blocked: '${blk.title}' has a locked hard alarm",
                        outputJson = buildJsonObject { put("blocked", "hard_alarm_boundary") },
                        rejectedReason = "Hard wake-up and medicine alarms are protected on-device and cannot be altered or silenced by AI."
                    )
                }
                val newDate = s("dateYmd").takeIf { AiContextGraphBuilder.isSafeDateYmd(it) } ?: blk.date
                val endTime = DateTimeUtils.calculateEndTime(newTime, blk.estimatedDurationMinutes.coerceIn(5, 480))
                val updated = state.timeBlocks.orEmpty().map {
                    if (it.id == blk.id) {
                        it.copy(date = newDate, scheduledTime = newTime, plannedEndTime = endTime, status = "scheduled")
                    } else it
                }
                ToolExecutionResult(
                    ok = true,
                    summary = "Rescheduled '${blk.title}' to $newDate $newTime",
                    outputJson = buildJsonObject { put("blockId", blk.id); put("startTime", newTime); put("date", newDate) },
                    nextState = state.copy(timeBlocks = updated),
                    beforeStateJson = beforeJson
                )
            }
            "add_goal" -> {
                val title = s("title").take(96)
                if (title.isBlank()) return ToolExecutionResult(false, "Goal title required", buildJsonObject { put("error", "blank_title") })
                val priority = s("priority").takeIf { it in setOf("low", "medium", "high") } ?: "medium"
                val targetDate = s("targetDate").takeIf { AiContextGraphBuilder.isSafeDateYmd(it) }
                val rg = RoadmapGoal(
                    id = DateTimeUtils.nextUniqueId("goal_ai", nowMs),
                    title = title,
                    description = s("description").take(280),
                    targetCompletionDate = targetDate,
                    priority = priority,
                    status = "active",
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                ToolExecutionResult(
                    ok = true,
                    summary = "Created goal '${rg.title}' ($priority)",
                    outputJson = buildJsonObject { put("goalId", rg.id); put("title", rg.title) },
                    nextState = state.copy(roadmapGoals = state.roadmapGoals + rg),
                    beforeStateJson = beforeJson
                )
            }
            "update_goal_status" -> {
                val q = s("goalQuery").lowercase(Locale.US)
                val status = s("status").takeIf { it in setOf("active", "paused", "completed") }
                val priority = s("priority").takeIf { it in setOf("low", "medium", "high") }
                val roadmapMatch = state.roadmapGoals.firstOrNull {
                    it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q)
                }
                val connectedMatch = state.connectedGoals.orEmpty().firstOrNull {
                    it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q)
                }
                when {
                    roadmapMatch != null -> {
                        val nextRg = state.roadmapGoals.map {
                            if (it.id == roadmapMatch.id) it.copy(status = status ?: it.status, priority = priority ?: it.priority, updatedAt = nowMs) else it
                        }
                        ToolExecutionResult(
                            ok = true,
                            summary = "Updated roadmap goal '${roadmapMatch.title}'",
                            outputJson = buildJsonObject { put("goalId", roadmapMatch.id) },
                            nextState = state.copy(roadmapGoals = nextRg),
                            beforeStateJson = beforeJson
                        )
                    }
                    connectedMatch != null -> {
                        val nextCg = state.connectedGoals.orEmpty().map {
                            if (it.id == connectedMatch.id) it.copy(status = status ?: it.status, priority = priority ?: it.priority, updatedAt = nowMs) else it
                        }
                        ToolExecutionResult(
                            ok = true,
                            summary = "Updated connected goal '${connectedMatch.title}'",
                            outputJson = buildJsonObject { put("goalId", connectedMatch.id) },
                            nextState = state.copy(connectedGoals = nextCg),
                            beforeStateJson = beforeJson
                        )
                    }
                    else -> ToolExecutionResult(false, "No goal matching '$q'", buildJsonObject { put("error", "not_found") })
                }
            }
            "add_roadmap_step" -> {
                val title = s("title").take(96)
                if (title.isBlank()) return ToolExecutionResult(false, "Step title required", buildJsonObject { put("error", "blank_title") })
                val q = s("goalQuery").lowercase(Locale.US)
                val parent = state.roadmapGoals.firstOrNull {
                    q.isNotBlank() && (it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q))
                } ?: state.roadmapGoals.firstOrNull { it.status != "completed" && it.status != "archived" }
                    ?: return ToolExecutionResult(false, "No roadmap goal found to attach step", buildJsonObject { put("error", "no_goal") })
                val step = RoadmapStep(
                    id = DateTimeUtils.nextUniqueId("step_ai", nowMs),
                    goalId = parent.id,
                    title = title,
                    plannedDate = s("plannedDate").takeIf { AiContextGraphBuilder.isSafeDateYmd(it) },
                    durationMinutes = i("durationMinutes")?.coerceIn(5, 240),
                    order = state.roadmapSteps.count { it.goalId == parent.id },
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                ToolExecutionResult(
                    ok = true,
                    summary = "Added step '${step.title}' to '${parent.title}'",
                    outputJson = buildJsonObject { put("stepId", step.id); put("goalId", parent.id) },
                    nextState = state.copy(roadmapSteps = state.roadmapSteps + step),
                    beforeStateJson = beforeJson
                )
            }
            "complete_roadmap_step" -> {
                val q = s("stepQuery").lowercase(Locale.US)
                val step = state.roadmapSteps.firstOrNull {
                    !it.isCompleted && (it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q))
                } ?: return ToolExecutionResult(false, "No open step matching '$q'", buildJsonObject { put("error", "not_found") })
                val nextSteps = state.roadmapSteps.map {
                    if (it.id == step.id) it.copy(isCompleted = true, updatedAt = nowMs) else it
                }
                ToolExecutionResult(
                    ok = true,
                    summary = "Completed roadmap step '${step.title}'",
                    outputJson = buildJsonObject { put("stepId", step.id) },
                    nextState = state.copy(roadmapSteps = nextSteps),
                    beforeStateJson = beforeJson
                )
            }
            "create_life_system" -> {
                val name = s("name").take(72)
                val minAct = s("minimumAction").take(100)
                val stdAct = s("standardAction").take(100)
                if (name.isBlank() || minAct.isBlank() || stdAct.isBlank()) {
                    return ToolExecutionResult(false, "System name, minimum, and standard actions required", buildJsonObject { put("error", "missing_fields") })
                }
                val pref = s("preferredTime").takeIf { it in setOf("morning", "afternoon", "evening", "anytime") } ?: "anytime"
                val sys = LifeSystem(
                    id = DateTimeUtils.nextUniqueId("sys_ai", nowMs),
                    name = name,
                    icon = "🧭",
                    minimum = SystemActionLevel(level = "minimum", title = minAct),
                    standard = SystemActionLevel(level = "standard", title = stdAct),
                    trigger = s("triggerCue").takeIf { it.isNotBlank() },
                    preferredTime = pref,
                    status = "active",
                    isVisibleToday = true,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                ToolExecutionResult(
                    ok = true,
                    summary = "Created Life System '${sys.name}' (min: $minAct)",
                    outputJson = buildJsonObject { put("systemId", sys.id); put("name", sys.name) },
                    nextState = state.copy(systems = state.systems.orEmpty() + sys),
                    beforeStateJson = beforeJson
                )
            }
            "log_learning_note" -> {
                val title = s("title").take(84)
                val takeaway = s("takeaway").take(420)
                if (title.isBlank() || takeaway.isBlank()) {
                    return ToolExecutionResult(false, "Title and takeaway required", buildJsonObject { put("error", "missing_fields") })
                }
                val item = LearnedItem(
                    id = DateTimeUtils.nextUniqueId("lrn_ai", nowMs),
                    title = title,
                    takeaway = takeaway,
                    recallPrompt = s("recallPrompt").takeIf { it.isNotBlank() },
                    nextReviewDate = todayStr,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                ToolExecutionResult(
                    ok = true,
                    summary = "Saved recall note '${item.title}'",
                    outputJson = buildJsonObject { put("learnedId", item.id) },
                    nextState = state.copy(learnedItems = state.learnedItems.orEmpty() + item),
                    beforeStateJson = beforeJson
                )
            }
            "log_skill_practice" -> {
                val q = s("skillQuery").lowercase(Locale.US)
                val mins = (i("minutes") ?: 20).coerceIn(5, 240)
                val skill = state.nodes.firstOrNull {
                    it.p != "0" && it.isArchived != true && (it.id.equals(q, ignoreCase = true) || it.n.lowercase(Locale.US).contains(q))
                } ?: return ToolExecutionResult(false, "No skill matching '$q'", buildJsonObject { put("error", "not_found") })
                val updatedNodes = state.nodes.map {
                    if (it.id == skill.id) {
                        it.copy(
                            practiceMinutesTotal = (it.practiceMinutesTotal ?: 0) + mins,
                            lastPracticedDate = todayStr
                        )
                    } else it
                }
                val rec = ActivityRecord(
                    id = DateTimeUtils.nextUniqueId("act_ai", nowMs),
                    date = todayStr,
                    timestamp = nowMs,
                    title = "${skill.n} Practice",
                    domain = "learning",
                    skillId = skill.id,
                    value = mins.toDouble(),
                    unit = "min",
                    durationMinutes = mins,
                    notes = s("note").takeIf { it.isNotBlank() }
                )
                ToolExecutionResult(
                    ok = true,
                    summary = "Logged ${mins}m practice for '${skill.n}'",
                    outputJson = buildJsonObject { put("skillId", skill.id); put("minutes", mins) },
                    nextState = state.copy(nodes = updatedNodes, activityRecords = listOf(rec) + state.activityRecords),
                    beforeStateJson = beforeJson
                )
            }
            "log_life_atlas_entry" -> {
                val q = s("itemQuery").lowercase(Locale.US)
                val item = state.lifeAtlasItems.orEmpty().firstOrNull {
                    !it.archived && (it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q))
                } ?: return ToolExecutionResult(false, "No Life Atlas item matching '$q'", buildJsonObject { put("error", "not_found") })
                val outcome = LifeAtlasEngine.logProgress(
                    items = state.lifeAtlasItems.orEmpty(),
                    logs = state.lifeAtlasLogs.orEmpty(),
                    itemId = item.id,
                    todayStr = todayStr,
                    nowMs = nowMs,
                    delta = d("delta"),
                    note = s("note")
                ) ?: return ToolExecutionResult(false, "Unable to log item", buildJsonObject { put("error", "log_failed") })
                ToolExecutionResult(
                    ok = true,
                    summary = "Logged Life Atlas entry for '${item.title}'",
                    outputJson = buildJsonObject { put("itemId", item.id) },
                    nextState = state.copy(lifeAtlasItems = outcome.updatedItems, lifeAtlasLogs = outcome.updatedLogs),
                    beforeStateJson = beforeJson
                )
            }
            "add_reflection_note" -> {
                val text = s("text").take(1500)
                if (text.isBlank()) return ToolExecutionResult(false, "Reflection text required", buildJsonObject { put("error", "blank_text") })
                val mood = (i("mood") ?: 3).coerceIn(0, 4)
                val tag = s("tag").takeIf { it.isNotBlank() }
                val entry = JournalEntry(
                    id = DateTimeUtils.nextUniqueId("jr_ai", nowMs),
                    d = todayStr,
                    m = mood,
                    t = text,
                    g = listOfNotNull(tag)
                )
                ToolExecutionResult(
                    ok = true,
                    summary = "Saved journal note (mood $mood/4)",
                    outputJson = buildJsonObject { put("entryId", entry.id); put("date", todayStr) },
                    nextState = state.copy(jr = listOf(entry) + state.jr),
                    beforeStateJson = beforeJson
                )
            }
            "create_gentle_reminder" -> {
                val title = s("title").take(84)
                val timeHm = s("timeHm")
                val mode = s("deliveryMode").trim().lowercase(Locale.US)
                val hardFlag = b("hardAlarmEnabled") == true || s("hardAlarmEnabled") == "1"
                if (hardFlag || mode in setOf("hard", "intrusive", "alarm", "wakeup", "wake_up", "medicine", "urgent")) {
                    return ToolExecutionResult(
                        ok = false,
                        summary = "Blocked hard alarm creation by AI safety rule",
                        outputJson = buildJsonObject { put("blocked", "hard_alarm_boundary") },
                        rejectedReason = "Hard wake-up and medicine alarms are protected on-device and cannot be altered or silenced by AI."
                    )
                }
                if (title.isBlank() || !timeHm.matches(Regex("^([01]\\d|2[0-3]):[0-5]\\d$"))) {
                    return ToolExecutionResult(false, "Reminder needs non-blank title and 24h HH:mm time", buildJsonObject { put("error", "invalid_args") })
                }
                val rem = AlertItem(
                    id = DateTimeUtils.nextUniqueId("rem_ai", nowMs),
                    n = title,
                    icon = "🔔",
                    type = "custom",
                    active = true,
                    tm = timeHm,
                    deliveryMode = "normal"
                )
                ToolExecutionResult(
                    ok = true,
                    summary = "Created gentle reminder '${rem.n}' at $timeHm",
                    outputJson = buildJsonObject { put("reminderId", rem.id); put("timeHm", timeHm) },
                    nextState = state.copy(rm = state.rm + rem),
                    beforeStateJson = beforeJson
                )
            }
            "update_appearance_or_mvd" -> {
                val mvd = b("mvdEnabled")
                val dark = b("darkMode")
                if (mvd == null && dark == null) {
                    return ToolExecutionResult(false, "Specify mvdEnabled or darkMode", buildJsonObject { put("error", "no_changes") })
                }
                val next = state.copy(
                    lowEnergyMode = mvd ?: state.lowEnergyMode,
                    mvdModeEnabled = mvd ?: state.mvdModeEnabled,
                    isDarkMode = dark ?: state.isDarkMode
                )
                ToolExecutionResult(
                    ok = true,
                    summary = "Updated workspace preference (${mvd?.let { "MVD=$it " } ?: ""}${dark?.let { "Dark=$it" } ?: ""})".trim(),
                    outputJson = buildJsonObject {
                        mvd?.let { put("mvdEnabled", it) }
                        dark?.let { put("darkMode", it) }
                    },
                    nextState = next,
                    beforeStateJson = beforeJson
                )
            }
            "toggle_course_lesson" -> {
                val cq = s("courseQuery").lowercase(Locale.US)
                val lq = s("lessonQuery").lowercase(Locale.US)
                val course = state.courses.orEmpty().firstOrNull {
                    it.id.equals(cq, ignoreCase = true) || it.title.lowercase(Locale.US).contains(cq)
                } ?: return ToolExecutionResult(false, "No course matching '$cq'", buildJsonObject { put("error", "not_found") })
                val allLessons = course.modules.sortedBy { it.order }.flatMap { it.lessons.sortedBy { l -> l.order } }
                val lesson = if (lq.isNotBlank()) {
                    allLessons.firstOrNull { it.id.equals(lq, ignoreCase = true) || it.title.lowercase(Locale.US).contains(lq) }
                } else {
                    CourseAndLearningProgressionEngine.computeCourseProgress(course).nextLesson ?: allLessons.lastOrNull()
                } ?: return ToolExecutionResult(false, "No matching lesson in '${course.title}'", buildJsonObject { put("error", "lesson_not_found") })
                val res = CourseAndLearningProgressionEngine.applyCourseLessonToggleCascade(
                    state = state,
                    courseId = course.id,
                    lessonId = lesson.id,
                    todayStr = todayStr,
                    nowMs = nowMs
                )
                ToolExecutionResult(
                    ok = true,
                    summary = res.summaryToast,
                    outputJson = buildJsonObject {
                        put("courseId", course.id)
                        put("lessonId", lesson.id)
                        put("xpDelta", res.xpDelta)
                    },
                    nextState = res.nextState,
                    beforeStateJson = beforeJson
                )
            }
            "log_course_study_session" -> {
                val cq = s("courseQuery").lowercase(Locale.US)
                val dur = (i("durationMinutes") ?: 25).coerceIn(1, 600)
                val lq = s("lessonQuery").lowercase(Locale.US)
                val course = state.courses.orEmpty().firstOrNull {
                    it.id.equals(cq, ignoreCase = true) || it.title.lowercase(Locale.US).contains(cq)
                } ?: return ToolExecutionResult(false, "No course matching '$cq'", buildJsonObject { put("error", "not_found") })
                val lesson = if (lq.isNotBlank()) {
                    course.modules.flatMap { it.lessons }.firstOrNull {
                        it.id.equals(lq, ignoreCase = true) || it.title.lowercase(Locale.US).contains(lq)
                    }
                } else CourseAndLearningProgressionEngine.computeCourseProgress(course).nextLesson
                val recallSum = s("recallSummary").takeIf { it.isNotBlank() }
                val res = CourseAndLearningProgressionEngine.applyCourseStudySessionCascade(
                    state = state,
                    courseId = course.id,
                    lessonId = lesson?.id,
                    durationMinutes = dur,
                    recallSummary = recallSum,
                    markLessonComplete = b("markLessonComplete") == true,
                    saveToRecallCards = recallSum != null,
                    todayStr = todayStr,
                    nowMs = nowMs
                )
                ToolExecutionResult(
                    ok = true,
                    summary = res.summaryToast,
                    outputJson = buildJsonObject {
                        put("courseId", course.id)
                        put("durationMinutes", dur)
                        put("xpDelta", res.xpDelta)
                    },
                    nextState = res.nextState,
                    beforeStateJson = beforeJson
                )
            }
            "schedule_learning_block" -> {
                val kind = s("entityType").lowercase(Locale.US)
                val q = s("query").lowercase(Locale.US)
                val dur = i("durationMinutes")
                val targetId = when (kind) {
                    "course" -> state.courses.orEmpty().firstOrNull {
                        it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q)
                    }?.id
                    "book" -> state.bookResources.firstOrNull {
                        it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q)
                    }?.id
                    "video" -> state.videoResources.firstOrNull {
                        it.id.equals(q, ignoreCase = true) || it.title.lowercase(Locale.US).contains(q)
                    }?.id
                    else -> null
                } ?: return ToolExecutionResult(false, "No $kind matching '$q'", buildJsonObject { put("error", "not_found") })
                val res = CourseAndLearningProgressionEngine.scheduleNextLearningTimeBlock(
                    state = state,
                    entityType = kind,
                    entityId = targetId,
                    durationMinutes = dur,
                    todayStr = todayStr,
                    nowMs = nowMs
                )
                ToolExecutionResult(
                    ok = res.triggeredLinks.isNotEmpty(),
                    summary = res.summaryToast,
                    outputJson = buildJsonObject { put("entityType", kind); put("entityId", targetId) },
                    nextState = res.nextState,
                    beforeStateJson = beforeJson
                )
            }
            "navigate_or_launch_tool" -> {
                val target = s("target").lowercase(Locale.US)
                val hub = s("growthHub").takeIf { it.isNotBlank() }?.lowercase(Locale.US)
                val effect = when (target) {
                    "breath_pacer" -> AgentHostEffect.OpenBreathPacer()
                    "focus_timer" -> AgentHostEffect.OpenFocusTimer()
                    "today", "timeblocking", "growth", "insights", "reflect", "urge", "settings", "reminders", "plugins" ->
                        AgentHostEffect.Navigate(routeId = target, growthHubId = if (target == "growth") (hub ?: "domains") else null)
                    else -> return ToolExecutionResult(false, "Unknown destination '$target'", buildJsonObject { put("error", "invalid_target") })
                }
                ToolExecutionResult(
                    ok = true,
                    summary = "Launched $target${hub?.let { " ($it)" } ?: ""}",
                    outputJson = buildJsonObject { put("launched", target) },
                    hostEffect = effect
                )
            }
            else -> ToolExecutionResult(false, "Unhandled tool '$toolName'", buildJsonObject { put("error", "unhandled") })
        }
    }

    fun decodeSnapshot(beforeJson: String?): AppState? {
        if (beforeJson.isNullOrBlank()) return null
        return runCatching { SanctuaryJson.decodeFromString(AppState.serializer(), beforeJson) }.getOrNull()
    }
}
