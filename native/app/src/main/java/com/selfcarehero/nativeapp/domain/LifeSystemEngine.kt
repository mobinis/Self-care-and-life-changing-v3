package com.selfcarehero.nativeapp.domain

import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

enum class SystemComputedStatus(val id: String) {
    NOT_STARTED("not_started"),
    MINIMUM_KEPT_ALIVE("minimum_kept_alive"),
    STANDARD_COMPLETED("standard_completed"),
    STRETCH_AVAILABLE("stretch_available"),
    RECOVERY_AVAILABLE("recovery_available"),
    NEEDS_ADJUSTMENT("needs_adjustment"),
    PAUSED("paused")
}

enum class SystemConditionMode(val id: String, val chipLabel: String) {
    NORMAL("normal", "Normal"),
    LOW_ENERGY("low_energy", "Low energy"),
    BAD_MOOD("bad_mood", "Bad mood"),
    TIME_PRESSURE("time_pressure", "Short on time"),
    TRAVEL("travel", "Travel"),
    INTERRUPTION("interruption", "Interrupted"),
    EMERGENCY("emergency", "Emergency"),
    ILLNESS("illness", "Illness / Pause");

    companion object {
        fun fromId(id: String?): SystemConditionMode =
            entries.firstOrNull { it.id == id } ?: NORMAL
    }
}

enum class SystemAdjustment(val id: String) {
    LOWER_MINIMUM("lower_minimum"),
    CHANGE_TRIGGER("change_trigger"),
    MOVE_TIME("move_time"),
    CLARIFY_STEPS("clarify_steps"),
    ENABLE_RECOVERY("enable_recovery"),
    PAUSE_TEMPORARILY("pause_temporarily"),
    NO_CHANGE("no_change")
}

data class SystemStatusSummary(
    val systemId: String,
    val status: SystemComputedStatus,
    val selectedLevel: String, // 'minimum' | 'standard' | 'stretch'
    val completedPracticeCount: Int,
    val linkedPracticeCount: Int,
    val completionPercent: Int,
    val activeDaysThisWeek: Int,
    val frictionCount: Int,
    val missingPracticeIds: List<String>,
    val pausedReason: String? = null
)

data class SystemReviewItem(
    val system: LifeSystem,
    val summary: SystemStatusSummary,
    val suggestedAdjustment: SystemAdjustment,
    val adjustmentNote: String
)

data class WeeklySystemsOverview(
    val totalActiveSystems: Int,
    val pausedSystemsCount: Int,
    val systemsWithMomentumThisWeek: Int,
    val averageActiveDaysThisWeek: Double,
    val items: List<SystemReviewItem>,
    val systemsNeedingAdjustment: List<SystemReviewItem>
)

data class ConditionActionPlan(
    val condition: SystemConditionMode,
    val label: String,
    val title: String,
    val guidance: String,
    val level: String, // 'minimum' | 'standard' | 'stretch'
    val recommendPause: Boolean,
    val suggestedPauseReason: String? = null
)

data class LinkedReminderReference(
    val id: String,
    val title: String,
    val timeLabel: String,
    val source: String // 'alert' | 'advanced' | 'multiday'
)

data class LinkedEntityRef(
    val id: String,
    val title: String,
    val subtitle: String = ""
)

data class LinkedEntitiesResolution(
    val goals: List<LinkedEntityRef>,
    val targets: List<LinkedEntityRef>,
    val routines: List<LinkedEntityRef>,
    val reminders: List<LinkedReminderReference>,
    val timeBlocks: List<LinkedEntityRef>,
    val missingIds: List<String>
)

object LifeSystemEngine {

    fun normalizeActionLevel(
        input: SystemActionLevel?,
        defaultLevel: String,
        defaultTitle: String
    ): SystemActionLevel {
        if (input == null) {
            return SystemActionLevel(
                level = defaultLevel,
                title = defaultTitle,
                description = "",
                kind = "check"
            )
        }
        val normalizedLevel = when (input.level) {
            "minimum", "standard", "stretch" -> input.level
            else -> defaultLevel
        }
        val normalizedKind = when (input.kind) {
            "check", "count", "duration", "step", "existing_practice" -> input.kind
            else -> "check"
        }
        return input.copy(
            level = normalizedLevel,
            title = input.title.trim().ifBlank { defaultTitle },
            description = input.description.trim(),
            kind = normalizedKind,
            targetValue = input.targetValue?.takeIf { it > 0 },
            unit = input.unit?.trim()?.takeIf { it.isNotEmpty() },
            linkedPracticeIds = input.linkedPracticeIds?.filter { it.isNotBlank() }?.distinct()
        )
    }

    fun normalizeLifeSystem(
        input: LifeSystem,
        nowMs: Long = System.currentTimeMillis()
    ): LifeSystem {
        val normalizedId = input.id.trim().ifBlank { "system_$nowMs" }
        val normalizedPreferredTime = when (input.preferredTime) {
            "morning", "afternoon", "evening", "anytime" -> input.preferredTime
            else -> "anytime"
        }
        val normalizedCadence = when (input.reviewCadence) {
            "weekly", "monthly" -> input.reviewCadence
            else -> "weekly"
        }
        val normalizedPriority = when (input.priority) {
            "essential", "high", "normal", "low" -> input.priority
            else -> "normal"
        }
        val normalizedStatus = when (input.status) {
            "active", "paused", "archived" -> input.status
            else -> "active"
        }
        return input.copy(
            id = normalizedId,
            name = input.name.trim().ifBlank { "Untitled system" },
            area = input.area?.trim()?.takeIf { it.isNotEmpty() },
            icon = input.icon.ifBlank { "⚙️" },
            purpose = input.purpose.trim(),
            whyItMatters = input.whyItMatters?.trim()?.takeIf { it.isNotEmpty() },
            practiceIds = input.practiceIds.filter { it.isNotBlank() }.distinct(),
            linkedGoalIds = input.linkedGoalIds.filter { it.isNotBlank() }.distinct(),
            linkedTargetIds = input.linkedTargetIds.filter { it.isNotBlank() }.distinct(),
            linkedRoutineIds = input.linkedRoutineIds.filter { it.isNotBlank() }.distinct(),
            linkedReminderIds = input.linkedReminderIds.filter { it.isNotBlank() }.distinct(),
            linkedTimeBlockIds = input.linkedTimeBlockIds.filter { it.isNotBlank() }.distinct(),
            minimum = normalizeActionLevel(input.minimum, "minimum", "Smallest useful action"),
            standard = normalizeActionLevel(input.standard, "standard", "Normal practice"),
            stretch = input.stretch?.takeIf {
                it.title.isNotBlank() || it.description.isNotBlank() || !it.linkedPracticeIds.isNullOrEmpty()
            }?.let { normalizeActionLevel(it, "stretch", "Optional stretch") },
            trigger = input.trigger?.trim()?.takeIf { it.isNotEmpty() },
            preferredTime = normalizedPreferredTime,
            activeWeekdays = input.activeWeekdays?.filter { it in 0..6 }?.distinct(),
            recoveryAction = input.recoveryAction?.trim()?.takeIf { it.isNotEmpty() },
            recoveryWindowMinutes = input.recoveryWindowMinutes?.takeIf { it > 0 },
            lowEnergyPlan = input.lowEnergyPlan?.trim()?.takeIf { it.isNotEmpty() },
            badMoodPlan = input.badMoodPlan?.trim()?.takeIf { it.isNotEmpty() },
            timePressurePlan = input.timePressurePlan?.trim()?.takeIf { it.isNotEmpty() },
            travelFallback = input.travelFallback?.trim()?.takeIf { it.isNotEmpty() },
            interruptionPlan = input.interruptionPlan?.trim()?.takeIf { it.isNotEmpty() },
            emergencyPlan = input.emergencyPlan?.trim()?.takeIf { it.isNotEmpty() },
            illnessOrPainPause = input.illnessOrPainPause?.trim()?.takeIf { it.isNotEmpty() },
            weeklyReviewPrompt = input.weeklyReviewPrompt?.trim()?.takeIf { it.isNotEmpty() },
            reviewCadence = normalizedCadence,
            priority = normalizedPriority,
            status = normalizedStatus,
            createdAt = if (input.createdAt > 0L) input.createdAt else nowMs,
            updatedAt = if (input.updatedAt > 0L) input.updatedAt else nowMs
        )
    }

    fun getEventValueForPractice(
        events: List<EventRecord>,
        practiceId: String,
        dateStr: String
    ): Int {
        if (practiceId.isBlank() || dateStr.isBlank() || events.isEmpty()) return 0
        return events
            .asSequence()
            .filter { it.n == practiceId && it.d == dateStr }
            .sumOf { if (it.c > 0) it.c else 1 }
    }

    fun isActionCompleted(
        events: List<EventRecord>,
        action: SystemActionLevel?,
        fallbackPracticeIds: List<String>,
        dateStr: String
    ): Boolean {
        if (action == null) return false
        val candidates = if (!action.linkedPracticeIds.isNullOrEmpty()) {
            action.linkedPracticeIds
        } else {
            fallbackPracticeIds
        }
        if (candidates.isEmpty()) return false
        val target = (action.targetValue ?: 1).coerceAtLeast(1)
        return candidates.any { id -> getEventValueForPractice(events, id, dateStr) >= target }
    }

    fun getWeekMondayForDate(targetDateStr: String, clock: Clock = Clock.systemDefaultZone()): String {
        return try {
            val d = DateTimeUtils.parseDateISO(targetDateStr, clock)
            DateTimeUtils.formatDateISO(d.with(DayOfWeek.MONDAY))
        } catch (_: Exception) {
            DateTimeUtils.currentWeekMondayStr(clock)
        }
    }

    fun computeActiveDaysThisWeek(
        events: List<EventRecord>,
        practiceIds: List<String>,
        targetDateStr: String = DateTimeUtils.todayStr()
    ): Int {
        if (practiceIds.isEmpty() || events.isEmpty()) return 0
        val mondayStr = getWeekMondayForDate(targetDateStr)
        val sundayStr = DateTimeUtils.addDays(mondayStr, 6)
        val weekDates = DateTimeUtils.getDatesBetween(mondayStr, sundayStr).toSet()
        val practiceSet = practiceIds.toSet()
        return events
            .asSequence()
            .filter { it.n in practiceSet && it.d in weekDates && it.c >= 0 }
            .map { it.d }
            .distinct()
            .count()
    }

    fun countSystemFriction(
        frictionLogs: List<FrictionLogEntry>?,
        system: LifeSystem,
        targetDateStr: String = DateTimeUtils.todayStr(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Int {
        if (frictionLogs.isNullOrEmpty()) return 0
        val linkedIds = collectAllReferencedPracticeIds(system).toSet()
        val windowStart = DateTimeUtils.addDays(targetDateStr, -14)
        return frictionLogs.count { log ->
            val isLinked = log.taskId == system.id || log.taskId in linkedIds
            if (!isLinked) {
                false
            } else {
                val logDate = Instant.ofEpochMilli(log.timestamp).atZone(zoneId).toLocalDate()
                val logDateStr = DateTimeUtils.formatDateISO(logDate)
                logDateStr >= windowStart && logDateStr <= targetDateStr
            }
        }
    }

    fun getSystemFrictionReasons(
        frictionLogs: List<FrictionLogEntry>?,
        system: LifeSystem
    ): List<String> {
        if (frictionLogs.isNullOrEmpty()) return emptyList()
        val linkedIds = collectAllReferencedPracticeIds(system).toSet()
        return frictionLogs
            .filter { it.taskId == system.id || it.taskId in linkedIds }
            .map { it.reason }
    }

    fun isSystemActiveOnDate(system: LifeSystem, dateStr: String): Boolean {
        val weekdays = system.activeWeekdays
        if (weekdays.isNullOrEmpty()) return true
        return try {
            val d = DateTimeUtils.parseDateISO(dateStr)
            val jsDow = DateTimeUtils.toJsDayOfWeek(d)
            jsDow in weekdays
        } catch (_: Exception) {
            true
        }
    }

    fun collectAllReferencedPracticeIds(system: LifeSystem): List<String> {
        return buildList {
            addAll(system.practiceIds)
            addAll(system.minimum.linkedPracticeIds.orEmpty())
            addAll(system.standard.linkedPracticeIds.orEmpty())
            addAll(system.stretch?.linkedPracticeIds.orEmpty())
        }.filter { it.isNotBlank() }.distinct()
    }

    fun computeSystemStatusSummary(
        system: LifeSystem,
        state: AppState,
        targetDateStr: String = DateTimeUtils.todayStr(),
        isLowEnergy: Boolean = false,
        isMvd: Boolean = false,
        currentTime: String = DateTimeUtils.nowTimeStr()
    ): SystemStatusSummary {
        val events = state.ev
        val existingNodeIds = state.nodes.mapTo(mutableSetOf()) { it.id }
        val allPracticeIds = collectAllReferencedPracticeIds(system)
        val missingPracticeIds = allPracticeIds.filter { it !in existingNodeIds }
        val completedPracticesToday = allPracticeIds.count { id ->
            getEventValueForPractice(events, id, targetDateStr) > 0
        }
        val activeDaysThisWeek = computeActiveDaysThisWeek(events, allPracticeIds, targetDateStr)
        val frictionCount = countSystemFriction(state.frictionLogs, system, targetDateStr)

        val isMinimumDone = isActionCompleted(events, system.minimum, system.practiceIds, targetDateStr)
        val isStandardDone = isActionCompleted(events, system.standard, system.practiceIds, targetDateStr)
        val isStretchDone = system.stretch != null &&
            isActionCompleted(events, system.stretch, system.practiceIds, targetDateStr)

        val selectedLevel = when {
            isLowEnergy || isMvd -> "minimum"
            isStandardDone -> if (system.stretch != null) "stretch" else "standard"
            isMinimumDone -> "standard"
            else -> "minimum"
        }

        val status = when {
            system.status == "paused" || system.status == "archived" -> SystemComputedStatus.PAUSED
            frictionCount >= 3 && !isStandardDone -> SystemComputedStatus.NEEDS_ADJUSTMENT
            isStandardDone -> if (system.stretch != null && !isStretchDone) {
                SystemComputedStatus.STRETCH_AVAILABLE
            } else {
                SystemComputedStatus.STANDARD_COMPLETED
            }
            isMinimumDone -> SystemComputedStatus.MINIMUM_KEPT_ALIVE
            else -> {
                val isPastPreferredTime =
                    (system.preferredTime == "morning" && currentTime > "12:00") ||
                        (system.preferredTime == "afternoon" && currentTime > "17:00")
                if (!system.recoveryAction.isNullOrBlank() && (isLowEnergy || isMvd || isPastPreferredTime)) {
                    SystemComputedStatus.RECOVERY_AVAILABLE
                } else {
                    SystemComputedStatus.NOT_STARTED
                }
            }
        }

        val completionPercent = when {
            isStandardDone -> if (isStretchDone) 120 else 100
            isMinimumDone -> 50
            else -> 0
        }

        return SystemStatusSummary(
            systemId = system.id,
            status = status,
            selectedLevel = selectedLevel,
            completedPracticeCount = completedPracticesToday,
            linkedPracticeCount = allPracticeIds.size,
            completionPercent = completionPercent,
            activeDaysThisWeek = activeDaysThisWeek,
            frictionCount = frictionCount,
            missingPracticeIds = missingPracticeIds,
            pausedReason = if (system.status == "paused") system.pausedReason else null
        )
    }

    fun computeAllSystemSummaries(
        systems: List<LifeSystem>,
        state: AppState,
        targetDateStr: String = DateTimeUtils.todayStr(),
        isLowEnergy: Boolean = false,
        isMvd: Boolean = false,
        currentTime: String = DateTimeUtils.nowTimeStr()
    ): Map<String, SystemStatusSummary> {
        return systems.associate { sys ->
            sys.id to computeSystemStatusSummary(
                system = sys,
                state = state,
                targetDateStr = targetDateStr,
                isLowEnergy = isLowEnergy,
                isMvd = isMvd,
                currentTime = currentTime
            )
        }
    }

    private fun priorityRank(priority: String): Int = when (priority) {
        "essential" -> 0
        "high" -> 1
        "normal" -> 2
        else -> 3
    }

    fun selectTodaysSystem(
        systems: List<LifeSystem>,
        summaries: Map<String, SystemStatusSummary>,
        targetDateStr: String = DateTimeUtils.todayStr()
    ): LifeSystem? {
        val eligible = systems.filter {
            it.status == "active" && it.isVisibleToday && isSystemActiveOnDate(it, targetDateStr)
        }
        val pool = if (eligible.isNotEmpty()) {
            eligible
        } else {
            systems.filter { it.status == "active" && it.isVisibleToday }
        }
        return pool.sortedWith(
            compareBy<LifeSystem> { priorityRank(it.priority) }
                .thenByDescending { summaries[it.id]?.frictionCount ?: 0 }
                .thenBy { it.createdAt }
        ).firstOrNull()
    }

    fun selectTodaysSystemWithPausedFallback(
        systems: List<LifeSystem>,
        summaries: Map<String, SystemStatusSummary>,
        targetDateStr: String = DateTimeUtils.todayStr()
    ): LifeSystem? {
        val activeMatch = selectTodaysSystem(systems, summaries, targetDateStr)
        if (activeMatch != null) return activeMatch
        return systems
            .filter { it.status == "paused" && it.isVisibleToday }
            .maxByOrNull { it.updatedAt }
    }

    fun getEffectivePracticeForAction(
        system: LifeSystem,
        level: String,
        nodes: List<NodeItem>
    ): NodeItem? {
        val action = when (level) {
            "minimum" -> system.minimum
            "stretch" -> system.stretch
            else -> system.standard
        }
        val candidateIds = buildList {
            addAll(action?.linkedPracticeIds.orEmpty())
            addAll(system.practiceIds)
        }.distinct()
        return candidateIds.firstNotNullOfOrNull { id -> nodes.firstOrNull { it.id == id } }
    }

    fun suggestSystemAdjustment(
        summary: SystemStatusSummary,
        reasons: List<String>
    ): SystemAdjustment {
        return when {
            "unclear_steps" in reasons -> SystemAdjustment.CLARIFY_STEPS
            "forgot" in reasons -> SystemAdjustment.CHANGE_TRIGGER
            "low_energy" in reasons || "overwhelmed" in reasons -> SystemAdjustment.LOWER_MINIMUM
            "need_more_time" in reasons -> SystemAdjustment.MOVE_TIME
            summary.frictionCount >= 3 -> SystemAdjustment.ENABLE_RECOVERY
            else -> SystemAdjustment.NO_CHANGE
        }
    }

    fun getAdjustmentExplanation(adjustment: SystemAdjustment): String = when (adjustment) {
        SystemAdjustment.LOWER_MINIMUM ->
            "The smallest useful action might be too large on low-energy days. Consider reducing the minimum."
        SystemAdjustment.CHANGE_TRIGGER ->
            "The current anchor cue may be easy to miss. Try pairing this action with an established routine."
        SystemAdjustment.MOVE_TIME ->
            "Time pressure caused friction. Shifting this action to a quieter part of your day could help."
        SystemAdjustment.CLARIFY_STEPS ->
            "Unclear starting steps create hesitation. Clarify exactly what the first 60 seconds look like."
        SystemAdjustment.ENABLE_RECOVERY ->
            "Friction occurred several times recently. Define a quick recovery action for hectic days."
        SystemAdjustment.PAUSE_TEMPORARILY ->
            "Your attention may be needed elsewhere. Pausing keeps the system intact until you are ready."
        SystemAdjustment.NO_CHANGE ->
            "The system is running steadily. No adjustments needed right now."
    }

    fun computeWeeklySystemsOverview(
        systems: List<LifeSystem>,
        state: AppState,
        targetDateStr: String = DateTimeUtils.todayStr()
    ): WeeklySystemsOverview {
        val activeSystems = systems.filter { it.status == "active" }
        val pausedCount = systems.count { it.status == "paused" }
        val summaries = computeAllSystemSummaries(activeSystems, state, targetDateStr)

        val items = activeSystems.map { system ->
            val summary = summaries[system.id]
                ?: computeSystemStatusSummary(system, state, targetDateStr)
            val reasons = getSystemFrictionReasons(state.frictionLogs, system)
            val adjustment = suggestSystemAdjustment(summary, reasons)
            SystemReviewItem(
                system = system,
                summary = summary,
                suggestedAdjustment = adjustment,
                adjustmentNote = getAdjustmentExplanation(adjustment)
            )
        }

        val needingAdjustment = items.filter {
            it.summary.status == SystemComputedStatus.NEEDS_ADJUSTMENT ||
                (it.suggestedAdjustment != SystemAdjustment.NO_CHANGE && it.summary.frictionCount > 0)
        }
        val withMomentum = items.count { it.summary.activeDaysThisWeek > 0 }
        val totalDays = items.sumOf { it.summary.activeDaysThisWeek }
        val avgDays = if (activeSystems.isNotEmpty()) {
            ((totalDays.toDouble() / activeSystems.size) * 10.0).roundToInt() / 10.0
        } else 0.0

        return WeeklySystemsOverview(
            totalActiveSystems = activeSystems.size,
            pausedSystemsCount = pausedCount,
            systemsWithMomentumThisWeek = withMomentum,
            averageActiveDaysThisWeek = avgDays,
            items = items,
            systemsNeedingAdjustment = needingAdjustment
        )
    }

    fun selectActionForCondition(
        system: LifeSystem,
        condition: SystemConditionMode
    ): ConditionActionPlan {
        return when (condition) {
            SystemConditionMode.LOW_ENERGY -> ConditionActionPlan(
                condition = condition,
                label = "Low Energy Plan",
                title = system.lowEnergyPlan?.trim()?.takeIf { it.isNotEmpty() } ?: system.minimum.title,
                guidance = if (!system.lowEnergyPlan.isNullOrBlank()) {
                    "Low-energy fallback keeps your system alive without demanding normal capacity."
                } else {
                    "Use your minimum (${system.minimum.title}) to protect your energy."
                },
                level = "minimum",
                recommendPause = false
            )
            SystemConditionMode.BAD_MOOD -> ConditionActionPlan(
                condition = condition,
                label = "Bad Mood / Low Bandwidth",
                title = system.badMoodPlan?.trim()?.takeIf { it.isNotEmpty() } ?: system.minimum.title,
                guidance = system.badMoodPlan?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "Pick a low-cognitive-load version with zero guilt, or pause for rest if needed.",
                level = "minimum",
                recommendPause = false
            )
            SystemConditionMode.TIME_PRESSURE -> ConditionActionPlan(
                condition = condition,
                label = "Time-Pressure Version",
                title = system.timePressurePlan?.trim()?.takeIf { it.isNotEmpty() } ?: system.minimum.title,
                guidance = system.timePressurePlan?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "Use a 60-second single-step version or shift to recovery later without touching reminders.",
                level = "minimum",
                recommendPause = false
            )
            SystemConditionMode.TRAVEL -> ConditionActionPlan(
                condition = condition,
                label = "Travel / Context Change",
                title = system.travelFallback?.trim()?.takeIf { it.isNotEmpty() } ?: system.minimum.title,
                guidance = system.travelFallback?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "Use a portable fallback that preserves purpose without needing home gear or schedule.",
                level = "minimum",
                recommendPause = false
            )
            SystemConditionMode.INTERRUPTION -> ConditionActionPlan(
                condition = condition,
                label = "After Interruption",
                title = system.interruptionPlan?.trim()?.takeIf { it.isNotEmpty() }
                    ?: system.recoveryAction?.trim()?.takeIf { it.isNotEmpty() }
                    ?: system.minimum.title,
                guidance = system.interruptionPlan?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "Resume gently with the smallest useful action. No catch-up punishment required.",
                level = "minimum",
                recommendPause = false
            )
            SystemConditionMode.EMERGENCY -> ConditionActionPlan(
                condition = condition,
                label = "Emergency Priority",
                title = system.emergencyPlan?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "Pause safely — urgent real-world needs come first.",
                guidance = "Safety and urgent priorities outrank app tracking. Pausing keeps your system intact without guilt.",
                level = "minimum",
                recommendPause = true,
                suggestedPauseReason = "emergency"
            )
            SystemConditionMode.ILLNESS -> ConditionActionPlan(
                condition = condition,
                label = "Illness or Pain Care",
                title = system.illnessOrPainPause?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "Rest and recover — pause this system safely.",
                guidance = "Rest is care, not failure. Pause without penalty or choose only a gentle, non-strenuous option.",
                level = "minimum",
                recommendPause = true,
                suggestedPauseReason = "illness"
            )
            SystemConditionMode.NORMAL -> ConditionActionPlan(
                condition = condition,
                label = "Normal Path",
                title = system.minimum.title,
                guidance = system.minimum.description.ifBlank { system.standard.title },
                level = "minimum",
                recommendPause = false
            )
        }
    }

    fun formatPauseReasonLabel(reason: String?): String = when (reason) {
        "illness" -> "Paused · Illness / Pain"
        "emergency" -> "Paused · Emergency"
        "travel" -> "Paused · Travel"
        "rest" -> "Paused · Rest"
        "custom" -> "Paused · Recovery"
        else -> "Paused"
    }

    fun resolveLinkedEntitiesSummary(
        system: LifeSystem,
        state: AppState,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LinkedEntitiesResolution {
        val missingIds = mutableListOf<String>()

        val goalPool = (state.connectedGoals.orEmpty().map { it.id to it.title } +
            state.roadmapGoals.map { it.id to it.title }).toMap()
        val goals = system.linkedGoalIds.mapNotNull { gid ->
            val title = goalPool[gid]
            if (title != null) LinkedEntityRef(gid, title) else {
                missingIds.add(gid)
                null
            }
        }

        val targetMap = state.measurableTargets.associateBy { it.id }
        val targets = system.linkedTargetIds.mapNotNull { tid ->
            val found = targetMap[tid]
            if (found != null) LinkedEntityRef(found.id, found.title, found.unit) else {
                missingIds.add(tid)
                null
            }
        }

        val routineMap = state.routines.associateBy { it.id }
        val routines = system.linkedRoutineIds.mapNotNull { rid ->
            val found = routineMap[rid]
            if (found != null) LinkedEntityRef(found.id, found.name, found.targetTime) else {
                missingIds.add(rid)
                null
            }
        }

        val alertMap = state.rm.associateBy { it.id }
        val advMap = state.advancedReminders.orEmpty().associateBy { it.id }
        val multiMap = state.multiDayAlarms.orEmpty().associateBy { it.id }
        val reminders = mutableListOf<LinkedReminderReference>()
        for (remId in system.linkedReminderIds) {
            val alertHit = alertMap[remId]
            if (alertHit != null) {
                reminders.add(
                    LinkedReminderReference(
                        id = alertHit.id,
                        title = alertHit.n,
                        timeLabel = alertHit.tm.ifBlank { alertHit.times?.firstOrNull().orEmpty() },
                        source = "alert"
                    )
                )
                continue
            }
            val advHit = advMap[remId]
            if (advHit != null) {
                val zdt = Instant.ofEpochMilli(advHit.scheduledTime).atZone(zoneId)
                reminders.add(
                    LinkedReminderReference(
                        id = advHit.id,
                        title = advHit.title,
                        timeLabel = "%02d:%02d".format(java.util.Locale.US, zdt.hour, zdt.minute),
                        source = "advanced"
                    )
                )
                continue
            }
            val multiHit = multiMap[remId]
            if (multiHit != null) {
                reminders.add(
                    LinkedReminderReference(
                        id = multiHit.id,
                        title = multiHit.label,
                        timeLabel = multiHit.times.firstOrNull().orEmpty(),
                        source = "multiday"
                    )
                )
                continue
            }
            missingIds.add(remId)
        }

        val blockPool = buildMap {
            state.timeBlocks.orEmpty().forEach { tb ->
                put(tb.id, LinkedEntityRef(tb.id, tb.title, tb.scheduledTime.ifBlank { tb.date }))
            }
            state.connectedTimeBlocks.orEmpty().forEach { cb ->
                putIfAbsent(cb.id, LinkedEntityRef(cb.id, cb.title, cb.startTime.ifBlank { cb.date }))
            }
        }
        val timeBlocks = system.linkedTimeBlockIds.mapNotNull { bid ->
            val found = blockPool[bid]
            if (found != null) found else {
                missingIds.add(bid)
                null
            }
        }

        return LinkedEntitiesResolution(
            goals = goals,
            targets = targets,
            routines = routines,
            reminders = reminders,
            timeBlocks = timeBlocks,
            missingIds = missingIds
        )
    }

    fun getWeeklySystemReflectionQuestions(): List<String> = listOf(
        "What worked smoothly this week?",
        "What created friction or hesitation?",
        "Which condition (energy, mood, time, environment) made action hardest?",
        "Was your minimum action genuinely small enough for a hard day?",
        "Was your anchor trigger real and reliably noticed?",
        "What single small adjustment would make next week easier?",
        "What counts as enough during a hard week?"
    )

    data class LifeSystemValidation(
        val valid: Boolean,
        val nameError: String? = null,
        val minError: String? = null,
        val stdError: String? = null
    )

    data class DailySystemsCheckInSummary(
        val totalActiveToday: Int,
        val keptAliveToday: Int,
        val standardDoneToday: Int,
        val remainingCount: Int,
        val recoveryCount: Int,
        val pausedTodayCount: Int,
        val allKeptAlive: Boolean
    )

    fun validateLifeSystemDraft(
        name: String,
        minTitle: String,
        stdTitle: String
    ): LifeSystemValidation {
        val cleanName = name.trim()
        val cleanMin = minTitle.trim()
        val cleanStd = stdTitle.trim()
        val nameErr = when {
            cleanName.isEmpty() -> "Enter a Life System name."
            cleanName.length > 80 -> "System name must be 80 characters or less."
            else -> null
        }
        val minErr = when {
            cleanMin.isEmpty() -> "Enter a minimum hard-day action."
            cleanMin.length > 140 -> "Minimum action must be 140 characters or less."
            else -> null
        }
        val stdErr = when {
            cleanStd.isEmpty() -> "Enter a standard normal-day action."
            cleanStd.length > 140 -> "Standard action must be 140 characters or less."
            else -> null
        }
        return LifeSystemValidation(
            valid = nameErr == null && minErr == null && stdErr == null,
            nameError = nameErr,
            minError = minErr,
            stdError = stdErr
        )
    }

    fun formatActiveWeekdaysSummary(activeWeekdays: List<Int>?): String {
        val normalized = activeWeekdays?.filter { it in 0..6 }?.distinct()?.sorted().orEmpty()
        if (normalized.isEmpty() || normalized.size == 7) return "Daily"
        if (normalized == listOf(1, 2, 3, 4, 5)) return "Weekdays"
        if (normalized == listOf(0, 6)) return "Weekends"
        val names = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        return normalized.joinToString(", ") { names[it] }
    }

    fun computeNextReviewDate(
        cadence: String,
        todayStr: String = DateTimeUtils.todayStr()
    ): String {
        val daysAhead = if (cadence == "monthly") 28 else 7
        return DateTimeUtils.addDays(todayStr, daysAhead)
    }

    fun isReviewDue(
        system: LifeSystem,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (system.status != "active") return false
        val next = system.nextReviewDate?.trim()
        if (!next.isNullOrEmpty()) {
            return next <= todayStr
        }
        val last = system.lastReviewedAt ?: return true
        val thresholdDays = if (system.reviewCadence == "monthly") 28L else 7L
        val elapsedDays = (nowMs - last) / 86_400_000L
        return elapsedDays >= thresholdDays
    }

    fun applySystemReviewUpdate(
        system: LifeSystem,
        updatedMinTitle: String? = null,
        updatedTrigger: String? = null,
        updatedRecoveryAction: String? = null,
        nextPrompt: String? = null,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LifeSystem {
        val nextMin = updatedMinTitle?.trim()?.takeIf { it.isNotEmpty() }?.let { title ->
            system.minimum.copy(title = title)
        } ?: system.minimum
        return system.copy(
            minimum = nextMin,
            trigger = if (updatedTrigger != null) updatedTrigger.trim().takeIf { it.isNotEmpty() } else system.trigger,
            recoveryAction = if (updatedRecoveryAction != null) updatedRecoveryAction.trim().takeIf { it.isNotEmpty() } else system.recoveryAction,
            weeklyReviewPrompt = if (nextPrompt != null) nextPrompt.trim().takeIf { it.isNotEmpty() } else system.weeklyReviewPrompt,
            lastReviewedAt = nowMs,
            nextReviewDate = computeNextReviewDate(system.reviewCadence, todayStr),
            updatedAt = nowMs
        )
    }

    fun computeDailySystemsCheckIn(
        systems: List<LifeSystem>,
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr(),
        isLowEnergy: Boolean = false,
        isMvd: Boolean = false,
        currentTime: String = DateTimeUtils.nowTimeStr()
    ): DailySystemsCheckInSummary {
        val summaries = computeAllSystemSummaries(
            systems = systems,
            state = state,
            targetDateStr = todayStr,
            isLowEnergy = isLowEnergy,
            isMvd = isMvd,
            currentTime = currentTime
        )
        val activeToday = systems.filter { it.status == "active" && isSystemActiveOnDate(it, todayStr) }
        val pausedToday = systems.count { it.status == "paused" && it.isVisibleToday }
        val keptAlive = activeToday.count { sys ->
            when (summaries[sys.id]?.status) {
                SystemComputedStatus.MINIMUM_KEPT_ALIVE,
                SystemComputedStatus.STANDARD_COMPLETED,
                SystemComputedStatus.STRETCH_AVAILABLE -> true
                else -> false
            }
        }
        val standardDone = activeToday.count { sys ->
            when (summaries[sys.id]?.status) {
                SystemComputedStatus.STANDARD_COMPLETED,
                SystemComputedStatus.STRETCH_AVAILABLE -> true
                else -> false
            }
        }
        val recoveryCount = activeToday.count { sys ->
            summaries[sys.id]?.status == SystemComputedStatus.RECOVERY_AVAILABLE ||
                summaries[sys.id]?.status == SystemComputedStatus.NEEDS_ADJUSTMENT
        }
        val remaining = (activeToday.size - keptAlive).coerceAtLeast(0)
        return DailySystemsCheckInSummary(
            totalActiveToday = activeToday.size,
            keptAliveToday = keptAlive,
            standardDoneToday = standardDone,
            remainingCount = remaining,
            recoveryCount = recoveryCount,
            pausedTodayCount = pausedToday,
            allKeptAlive = activeToday.isNotEmpty() && remaining == 0
        )
    }

    fun buildSuggestedTimeBlockInput(
        system: LifeSystem,
        targetDateStr: String = DateTimeUtils.todayStr(),
        placement: QuickPlacement? = null,
        scheduledTimeOverride: String? = null,
        durationMinutes: Int = 25
    ): QuickCreateBlockInput {
        val defaultSlot = when (system.preferredTime) {
            "morning" -> "08:30"
            "afternoon" -> "14:00"
            "evening" -> "19:30"
            else -> null
        }
        val resolvedStart = scheduledTimeOverride?.trim()?.takeIf { it.matches(Regex("^\\d{2}:\\d{2}$")) }
            ?: defaultSlot
        val resolvedPlacement = placement ?: when {
            resolvedStart != null -> QuickPlacement.SPECIFIC_TIME
            else -> QuickPlacement.NEXT_FREE
        }
        val areaLower = system.area?.trim()?.lowercase().orEmpty()
        val category = when {
            areaLower.contains("learn") || areaLower.contains("study") -> "study"
            areaLower.contains("body") || areaLower.contains("health") || areaLower.contains("move") -> "fitness"
            areaLower.contains("care") || areaLower.contains("rest") -> "recovery"
            areaLower.contains("work") || areaLower.contains("build") -> "deep-work"
            else -> "wellness"
        }
        val cleanAction = system.standard.title.trim().ifBlank { system.minimum.title }
        return QuickCreateBlockInput(
            title = "${system.name}: $cleanAction".take(90),
            date = targetDateStr,
            durationMinutes = durationMinutes.coerceIn(10, 180),
            placement = resolvedPlacement,
            startTime = if (resolvedPlacement == QuickPlacement.SPECIFIC_TIME) resolvedStart else null,
            category = category,
            energy = if (durationMinutes <= 15) "low" else "medium",
            notes = "Minimum fallback: ${system.minimum.title}",
            linkedSystemId = system.id,
            reminderEnabled = false,
            hardAlarmEnabled = false
        )
    }
}
