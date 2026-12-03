package com.selfcarehero.nativeapp.domain

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

enum class CanonicalBlockState {
    SCHEDULED,
    ACTIVE,
    COMPLETED,
    SKIPPED,
    MISSED,
    UNSCHEDULED
}

enum class DayPeriodKey(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening")
}

enum class QuickPlacement {
    NEXT_FREE,
    NOW,
    SPECIFIC_TIME,
    UNSCHEDULED
}

enum class TimeBlockingMode(val id: String, val label: String) {
    NOW("now", "Now"),
    PLAN("plan", "Plan"),
    REVIEW("review", "Review")
}

enum class NowPrimaryActionKind {
    START,
    PAUSE,
    RESUME,
    COMPLETE,
    SCHEDULE_FIRST,
    CLEAR_FILTER
}

data class NowPrimaryAction(
    val kind: NowPrimaryActionKind,
    val label: String,
    val blockId: String? = null
)

data class PlannedVsElapsedSummary(
    val plannedMinutes: Int,
    val elapsedMinutes: Int,
    val remainingMinutes: Int,
    val displayLabel: String
)

enum class CalmRecoveryChoiceId {
    RECOVER_15M,
    NEXT_FREE,
    SKIP
}

data class CalmRecoveryChoice(
    val id: CalmRecoveryChoiceId,
    val label: String,
    val accessibilityHint: String
)

data class DerivedBlockStateInfo(
    val canonicalState: CanonicalBlockState,
    val isPaused: Boolean,
    val isCurrentWindow: Boolean,
    val isNext: Boolean,
    val isLate: Boolean,
    val startMinute: Int,
    val endMinute: Int,
    val durationMinutes: Int,
    val stateLabel: String,
    val timeRangeLabel: String
)

data class TimelineAgendaEntry(
    val block: TimeBlockTask,
    val derived: DerivedBlockStateInfo,
    val period: DayPeriodKey,
    val gapBeforeMinutes: Int,
    val gapStartTime: String?
)

data class UnscheduledAgendaItem(
    val block: TimeBlockTask,
    val derived: DerivedBlockStateInfo
)

data class DayPeriodGroup(
    val key: DayPeriodKey,
    val label: String,
    val entries: List<TimelineAgendaEntry>
)

data class BlockCountsSummary(
    val scheduled: Int,
    val active: Int,
    val completed: Int,
    val skipped: Int,
    val missed: Int,
    val unscheduled: Int,
    val totalActionable: Int,
    val remainingPlannedMinutes: Int
)

data class HierarchicalDayTimeline(
    val selectedDate: String,
    val isToday: Boolean,
    val isPastDay: Boolean,
    val lowEnergyMode: Boolean,
    val focalBlock: TimelineAgendaEntry?,
    val upNextAfterFocal: TimelineAgendaEntry?,
    val recoveryBlocks: List<TimelineAgendaEntry>,
    val timelinePeriods: List<DayPeriodGroup>,
    val timelineEntries: List<TimelineAgendaEntry>,
    val unscheduledBlocks: List<UnscheduledAgendaItem>,
    val archiveBlocks: List<UnscheduledAgendaItem>,
    val counts: BlockCountsSummary
)

data class QuickCreateBlockInput(
    val title: String,
    val date: String,
    val durationMinutes: Int = 25,
    val placement: QuickPlacement = QuickPlacement.NEXT_FREE,
    val startTime: String? = null,
    val category: String = "deep-work",
    val energy: String = "medium",
    val notes: String? = null,
    val linkedSystemId: String? = null,
    val reminderEnabled: Boolean = true,
    val hardAlarmEnabled: Boolean = false
)

sealed class RescheduleTarget {
    data class Time(
        val dateStr: String? = null,
        val startTime: String,
        val durationMinutes: Int? = null
    ) : RescheduleTarget()

    data class NextFree(
        val dateStr: String,
        val nowMinutes: Int? = null,
        val todayStr: String? = null,
        val startHour: Int = 6,
        val endHour: Int = 23
    ) : RescheduleTarget()

    data class OffsetMinutes(
        val offsetMinutes: Int,
        val todayStr: String? = null
    ) : RescheduleTarget()

    data class Tomorrow(
        val startTime: String? = null,
        val todayStr: String? = null
    ) : RescheduleTarget()

    data object Unscheduled : RescheduleTarget()

    data class Recover15m(
        val startTime: String? = null,
        val todayStr: String? = null,
        val nowMinutes: Int? = null
    ) : RescheduleTarget()
}

data class QuickCreateResult(
    val tasks: List<TimeBlockTask>,
    val created: TimeBlockTask
)

data class CompleteToggleResult(
    val tasks: List<TimeBlockTask>,
    val becameCompleted: Boolean
)

data class FreeTimeSlot(
    val startTime: String,
    val endTime: String,
    val startMinute: Int
)

/**
 * Pure Kotlin Time Blocking lifecycle state machine and hierarchical timeline selector.
 * Distinguishes all 6 canonical block states without mutating existing Room/AppState schemas:
 * SCHEDULED | ACTIVE | COMPLETED | SKIPPED | MISSED | UNSCHEDULED.
 */
object TimeBlockLifecycleEngine {

    private val HH_MM_REGEX = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")

    fun formatMinutesToHHMM(totalMinutes: Int): String {
        val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun getBlockDurationMinutes(task: TimeBlockTask): Int {
        val isDone = task.completed || task.status == "done" || task.outcome == "completed" || task.outcome == "overran"
        val raw = when {
            isDone && task.actualDurationMinutes > 0 -> task.actualDurationMinutes
            task.estimatedDurationMinutes > 0 -> task.estimatedDurationMinutes
            task.actualDurationMinutes > 0 -> task.actualDurationMinutes
            else -> 30
        }
        return max(5, raw)
    }

    fun getDayPeriodForMinute(startMinute: Int): DayPeriodKey {
        return when {
            startMinute < 12 * 60 -> DayPeriodKey.MORNING
            startMinute < 17 * 60 -> DayPeriodKey.AFTERNOON
            else -> DayPeriodKey.EVENING
        }
    }

    fun energyFromTags(tags: List<String>?): String? {
        return tags.orEmpty()
            .firstOrNull { it.startsWith("energy:") }
            ?.substringAfter("energy:")
            ?.takeIf { it in setOf("low", "medium", "high", "recovery") }
    }

    fun withEnergyTag(tags: List<String>?, energy: String?): List<String> {
        val filtered = tags.orEmpty().filterNot { it.startsWith("energy:") }
        val normalized = energy?.trim()?.lowercase()
        return if (!normalized.isNullOrBlank() && normalized in setOf("low", "medium", "high", "recovery")) {
            filtered + "energy:$normalized"
        } else {
            filtered
        }
    }

    fun isLowEnergyPriorityBlock(block: TimeBlockTask, essentialIds: Set<String>): Boolean {
        if (block.id in essentialIds) return true
        val energy = energyFromTags(block.tags)
        if (energy == "low" || energy == "recovery") return true
        if (block.category in setOf("recovery", "buffer", "admin")) return true
        return getBlockDurationMinutes(block) <= 25
    }

    fun validateTimeBlockDraft(
        title: String,
        inTimeline: Boolean,
        scheduledTime: String,
        durationMinutes: Int?
    ): String? {
        if (title.trim().isEmpty()) {
            return "Enter a block title before saving."
        }
        if (durationMinutes == null || durationMinutes < 5 || durationMinutes > 480) {
            return "Duration must be between 5 and 480 minutes."
        }
        if (inTimeline && !HH_MM_REGEX.matches(scheduledTime.trim())) {
            return "Enter a valid start time in HH:mm (24h) format."
        }
        return null
    }

    fun deriveCanonicalBlockState(
        task: TimeBlockTask,
        todayStr: String = DateTimeUtils.todayStr(),
        selectedDate: String? = null,
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    ): DerivedBlockStateInfo {
        val blockDate = task.date.ifBlank { selectedDate ?: todayStr }
        val isToday = blockDate == todayStr
        val isPastDay = blockDate < todayStr

        val durationMinutes = getBlockDurationMinutes(task)
        val hasScheduleSlot = task.inTimeline && task.scheduledTime.isNotBlank()
        val startMinute = if (hasScheduleSlot) DateTimeUtils.parseTimeMinutes(task.scheduledTime) else 0
        val rawEndMinute = if (hasScheduleSlot && !task.plannedEndTime.isNullOrBlank()) {
            DateTimeUtils.parseTimeMinutes(task.plannedEndTime)
        } else {
            startMinute + durationMinutes
        }
        val endMinute = if (hasScheduleSlot) max(startMinute + 5, rawEndMinute) else 0
        val endTimeLabel = if (hasScheduleSlot) {
            task.plannedEndTime?.takeIf { it.isNotBlank() }
                ?: DateTimeUtils.calculateEndTime(task.scheduledTime, durationMinutes)
        } else {
            ""
        }
        val timeRangeLabel = if (hasScheduleSlot) "${task.scheduledTime} - $endTimeLabel" else "Unscheduled"

        val isDone = task.completed || task.status == "done" || task.outcome == "completed" || task.outcome == "overran"
        val isSkipped = !isDone && (task.status == "skipped" || task.outcome == "skipped")
        val isPaused = !isDone && !isSkipped && (
            task.status == "paused" || task.outcome == "interrupted" || task.outcome == "blocked"
        )

        if (isDone) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.COMPLETED,
                isPaused = false,
                isCurrentWindow = false,
                isNext = false,
                isLate = false,
                startMinute = startMinute,
                endMinute = endMinute,
                durationMinutes = durationMinutes,
                stateLabel = "Completed",
                timeRangeLabel = timeRangeLabel
            )
        }

        if (isSkipped) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.SKIPPED,
                isPaused = false,
                isCurrentWindow = false,
                isNext = false,
                isLate = false,
                startMinute = startMinute,
                endMinute = endMinute,
                durationMinutes = durationMinutes,
                stateLabel = "Skipped",
                timeRangeLabel = timeRangeLabel
            )
        }

        if (!hasScheduleSlot) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.UNSCHEDULED,
                isPaused = isPaused,
                isCurrentWindow = false,
                isNext = false,
                isLate = false,
                startMinute = 0,
                endMinute = 0,
                durationMinutes = durationMinutes,
                stateLabel = if (isPaused) "Unscheduled · Paused" else "Unscheduled",
                timeRangeLabel = "No time set"
            )
        }

        val isInTimeWindow = isToday && nowMinutes in startMinute until endMinute
        val isExplicitlyActive = task.status == "inProgress" && !isPaused
        val isPastScheduledEnd = (isToday && nowMinutes >= endMinute) || isPastDay

        if (isExplicitlyActive || (isInTimeWindow && !isPaused)) {
            val activeLabel = if (isExplicitlyActive && !isInTimeWindow) "Active · Timer running" else "Active"
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.ACTIVE,
                isPaused = false,
                isCurrentWindow = isInTimeWindow,
                isNext = false,
                isLate = false,
                startMinute = startMinute,
                endMinute = endMinute,
                durationMinutes = durationMinutes,
                stateLabel = activeLabel,
                timeRangeLabel = timeRangeLabel
            )
        }

        if (isPastScheduledEnd) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.MISSED,
                isPaused = isPaused,
                isCurrentWindow = false,
                isNext = false,
                isLate = true,
                startMinute = startMinute,
                endMinute = endMinute,
                durationMinutes = durationMinutes,
                stateLabel = if (isPaused) "Missed · Paused" else "Missed",
                timeRangeLabel = timeRangeLabel
            )
        }

        return DerivedBlockStateInfo(
            canonicalState = CanonicalBlockState.SCHEDULED,
            isPaused = isPaused,
            isCurrentWindow = false,
            isNext = false,
            isLate = false,
            startMinute = startMinute,
            endMinute = endMinute,
            durationMinutes = durationMinutes,
            stateLabel = if (isPaused) "Scheduled · Paused" else "Scheduled",
            timeRangeLabel = timeRangeLabel
        )
    }

    fun findNextFreeTimeSlot(
        tasks: List<TimeBlockTask>,
        selectedDate: String,
        durationMinutes: Int,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
        startHour: Int = 6,
        endHour: Int = 23,
        excludeBlockId: String? = null
    ): FreeTimeSlot? {
        val duration = max(5, durationMinutes)
        val dayStartMin = startHour * 60
        val dayEndMin = min(24 * 60, (endHour + 1) * 60)

        var earliestMin = dayStartMin
        if (selectedDate == todayStr) {
            val roundedNow = ceil(nowMinutes / 5.0).toInt() * 5
            earliestMin = max(dayStartMin, roundedNow)
        }

        val occupied = TimeBlockingEngine.sortTimeBlockTasksChronologically(
            tasks.filter { t ->
                t.id != excludeBlockId &&
                    t.date == selectedDate &&
                    t.inTimeline &&
                    t.scheduledTime.isNotBlank() &&
                    t.status != "skipped" &&
                    t.outcome != "skipped"
            }
        ).map { t ->
            val s = DateTimeUtils.parseTimeMinutes(t.scheduledTime)
            val e = t.plannedEndTime?.takeIf { it.isNotBlank() }?.let { DateTimeUtils.parseTimeMinutes(it) }
                ?: (s + getBlockDurationMinutes(t))
            s to max(s + 5, e)
        }

        var cursor = earliestMin
        for ((start, end) in occupied) {
            if (end <= cursor) continue
            if (start - cursor >= duration) {
                val startTime = formatMinutesToHHMM(cursor)
                return FreeTimeSlot(
                    startTime = startTime,
                    endTime = DateTimeUtils.calculateEndTime(startTime, duration),
                    startMinute = cursor
                )
            }
            cursor = max(cursor, end)
        }

        if (dayEndMin - cursor >= duration) {
            val startTime = formatMinutesToHHMM(cursor)
            return FreeTimeSlot(
                startTime = startTime,
                endTime = DateTimeUtils.calculateEndTime(startTime, duration),
                startMinute = cursor
            )
        }

        return null
    }

    fun buildHierarchicalDayTimeline(
        tasks: List<TimeBlockTask>,
        selectedDate: String = DateTimeUtils.todayStr(),
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
        lowEnergyMode: Boolean = false
    ): HierarchicalDayTimeline {
        val isToday = selectedDate == todayStr
        val isPastDay = selectedDate < todayStr

        val dayTasks = tasks.filter { (it.date.ifBlank { selectedDate }) == selectedDate }
        val scheduledRaw = TimeBlockingEngine.sortTimeBlockTasksChronologically(
            dayTasks.filter { it.inTimeline && it.scheduledTime.isNotBlank() }
        )
        val unscheduledRaw = dayTasks.filter { !it.inTimeline || it.scheduledTime.isBlank() }

        val scheduledDerived = scheduledRaw.map { block ->
            UnscheduledAgendaItem(
                block = block,
                derived = deriveCanonicalBlockState(
                    task = block,
                    todayStr = todayStr,
                    selectedDate = selectedDate,
                    nowMinutes = nowMinutes
                )
            )
        }.toMutableList()

        // Mark first upcoming non-paused scheduled item as Up Next
        var markedNext = false
        for (idx in scheduledDerived.indices) {
            val cur = scheduledDerived[idx]
            if (
                cur.derived.canonicalState == CanonicalBlockState.SCHEDULED &&
                !cur.derived.isPaused &&
                !markedNext &&
                (!isToday || cur.derived.startMinute >= nowMinutes)
            ) {
                scheduledDerived[idx] = cur.copy(
                    derived = cur.derived.copy(isNext = true, stateLabel = "Up Next")
                )
                markedNext = true
            }
        }

        if (!markedNext) {
            val fallbackIdx = scheduledDerived.indexOfFirst { it.derived.canonicalState == CanonicalBlockState.SCHEDULED }
            if (fallbackIdx >= 0) {
                val cur = scheduledDerived[fallbackIdx]
                scheduledDerived[fallbackIdx] = cur.copy(
                    derived = cur.derived.copy(
                        isNext = true,
                        stateLabel = if (cur.derived.isPaused) "Up Next · Paused" else "Up Next"
                    )
                )
            }
        }

        val activeOrUpcoming = scheduledDerived.filter {
            it.derived.canonicalState == CanonicalBlockState.ACTIVE ||
                it.derived.canonicalState == CanonicalBlockState.SCHEDULED ||
                it.derived.canonicalState == CanonicalBlockState.MISSED
        }

        val timelineEntries = mutableListOf<TimelineAgendaEntry>()
        for (idx in activeOrUpcoming.indices) {
            val cur = activeOrUpcoming[idx]
            val prev = if (idx > 0) activeOrUpcoming[idx - 1] else null
            val gapBefore = if (prev != null) cur.derived.startMinute - prev.derived.endMinute else 0
            timelineEntries.add(
                TimelineAgendaEntry(
                    block = cur.block,
                    derived = cur.derived,
                    period = getDayPeriodForMinute(cur.derived.startMinute),
                    gapBeforeMinutes = if (gapBefore >= 15) gapBefore else 0,
                    gapStartTime = if (gapBefore >= 15 && prev != null) formatMinutesToHHMM(prev.derived.endMinute) else null
                )
            )
        }

        val focalBlock = timelineEntries.firstOrNull { it.derived.canonicalState == CanonicalBlockState.ACTIVE }
            ?: timelineEntries.firstOrNull { it.derived.isNext }
            ?: timelineEntries.firstOrNull { it.derived.canonicalState == CanonicalBlockState.SCHEDULED }

        val upNextAfterFocal = if (focalBlock != null) {
            timelineEntries.firstOrNull {
                it.block.id != focalBlock.block.id &&
                    it.derived.canonicalState == CanonicalBlockState.SCHEDULED &&
                    it.derived.startMinute >= focalBlock.derived.startMinute
            }
        } else {
            null
        }

        val recoveryBlocks = timelineEntries.filter {
            it.derived.canonicalState == CanonicalBlockState.MISSED ||
                (it.derived.canonicalState == CanonicalBlockState.SCHEDULED && it.derived.isPaused)
        }

        val timelinePeriods = listOf(DayPeriodKey.MORNING, DayPeriodKey.AFTERNOON, DayPeriodKey.EVENING)
            .map { key ->
                DayPeriodGroup(
                    key = key,
                    label = key.label,
                    entries = timelineEntries.filter { it.period == key }
                )
            }
            .filter { it.entries.isNotEmpty() }

        val archiveBlocks = mutableListOf<UnscheduledAgendaItem>()
        val unscheduledBlocks = mutableListOf<UnscheduledAgendaItem>()

        for (item in scheduledDerived) {
            if (
                item.derived.canonicalState == CanonicalBlockState.COMPLETED ||
                item.derived.canonicalState == CanonicalBlockState.SKIPPED
            ) {
                archiveBlocks.add(item)
            }
        }

        for (block in unscheduledRaw) {
            val derived = deriveCanonicalBlockState(
                task = block,
                todayStr = todayStr,
                selectedDate = selectedDate,
                nowMinutes = nowMinutes
            )
            val entry = UnscheduledAgendaItem(block, derived)
            if (
                derived.canonicalState == CanonicalBlockState.COMPLETED ||
                derived.canonicalState == CanonicalBlockState.SKIPPED
            ) {
                archiveBlocks.add(entry)
            } else {
                unscheduledBlocks.add(entry)
            }
        }

        val allDerived = scheduledDerived.map { it.derived } +
            unscheduledBlocks.map { it.derived } +
            archiveBlocks.filter { !it.block.inTimeline }.map { it.derived }

        val counts = BlockCountsSummary(
            scheduled = allDerived.count { it.canonicalState == CanonicalBlockState.SCHEDULED },
            active = allDerived.count { it.canonicalState == CanonicalBlockState.ACTIVE },
            completed = allDerived.count { it.canonicalState == CanonicalBlockState.COMPLETED },
            skipped = allDerived.count { it.canonicalState == CanonicalBlockState.SKIPPED },
            missed = allDerived.count { it.canonicalState == CanonicalBlockState.MISSED },
            unscheduled = unscheduledBlocks.size,
            totalActionable = allDerived.count {
                it.canonicalState == CanonicalBlockState.SCHEDULED ||
                    it.canonicalState == CanonicalBlockState.ACTIVE ||
                    it.canonicalState == CanonicalBlockState.MISSED
            } + unscheduledBlocks.size,
            remainingPlannedMinutes = timelineEntries.sumOf { it.derived.durationMinutes }
        )

        return HierarchicalDayTimeline(
            selectedDate = selectedDate,
            isToday = isToday,
            isPastDay = isPastDay,
            lowEnergyMode = lowEnergyMode,
            focalBlock = focalBlock,
            upNextAfterFocal = upNextAfterFocal,
            recoveryBlocks = recoveryBlocks,
            timelinePeriods = timelinePeriods,
            timelineEntries = timelineEntries,
            unscheduledBlocks = unscheduledBlocks,
            archiveBlocks = archiveBlocks,
            counts = counts
        )
    }

    fun createTimeBlockTask(
        existingTasks: List<TimeBlockTask>,
        input: QuickCreateBlockInput,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
        nowMs: Long = System.currentTimeMillis()
    ): QuickCreateResult {
        val cleanTitle = input.title.trim().ifBlank { "Untitled Block" }
        val duration = max(5, input.durationMinutes)

        var inTimeline = true
        var scheduledTime = ""
        var plannedEndTime: String? = null
        var status: String = "planned"
        var actualStartTime: String? = null

        when (input.placement) {
            QuickPlacement.UNSCHEDULED -> {
                inTimeline = false
                scheduledTime = ""
                plannedEndTime = null
            }
            QuickPlacement.NOW -> {
                scheduledTime = formatMinutesToHHMM(nowMinutes)
                plannedEndTime = DateTimeUtils.calculateEndTime(scheduledTime, duration)
                status = "inProgress"
                actualStartTime = scheduledTime
            }
            QuickPlacement.NEXT_FREE -> {
                val slot = findNextFreeTimeSlot(
                    tasks = existingTasks,
                    selectedDate = input.date,
                    durationMinutes = duration,
                    todayStr = todayStr,
                    nowMinutes = nowMinutes
                )
                if (slot != null) {
                    scheduledTime = slot.startTime
                    plannedEndTime = slot.endTime
                } else {
                    inTimeline = false
                    scheduledTime = ""
                    plannedEndTime = null
                }
            }
            QuickPlacement.SPECIFIC_TIME -> {
                scheduledTime = input.startTime?.takeIf { it.isNotBlank() } ?: "09:00"
                plannedEndTime = DateTimeUtils.calculateEndTime(scheduledTime, duration)
            }
        }

        val created = TimeBlockTask(
            id = "tb_${nowMs}_${(existingTasks.size + 1)}",
            title = cleanTitle,
            category = input.category.ifBlank { "deep-work" },
            estimatedDurationMinutes = duration,
            actualDurationMinutes = duration,
            scheduledTime = scheduledTime,
            plannedEndTime = plannedEndTime,
            actualStartTime = actualStartTime,
            date = input.date,
            completed = false,
            completedAt = null,
            inTimeline = inTimeline,
            notes = input.notes?.trim()?.takeIf { it.isNotEmpty() },
            status = status,
            reminderEnabled = input.reminderEnabled,
            hardAlarmEnabled = input.hardAlarmEnabled,
            linkedSystemId = input.linkedSystemId?.takeIf { it.isNotBlank() },
            tags = withEnergyTag(null, input.energy).takeIf { it.isNotEmpty() }
        )

        val sorted = TimeBlockingEngine.sortTimeBlockTasksChronologically(existingTasks + created)
        return QuickCreateResult(tasks = sorted, created = created)
    }

    fun startTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        nowTimeStr: String = DateTimeUtils.nowTimeStr(),
        todayStr: String = DateTimeUtils.todayStr()
    ): List<TimeBlockTask> {
        return tasks.map { t ->
            if (t.id != blockId) {
                t
            } else {
                val duration = getBlockDurationMinutes(t)
                val hasSlot = t.inTimeline && t.scheduledTime.isNotBlank()
                val startTime = if (hasSlot) t.scheduledTime else nowTimeStr
                t.copy(
                    date = t.date.ifBlank { todayStr },
                    inTimeline = true,
                    scheduledTime = startTime,
                    plannedEndTime = if (hasSlot) {
                        t.plannedEndTime?.takeIf { it.isNotBlank() } ?: DateTimeUtils.calculateEndTime(startTime, duration)
                    } else {
                        DateTimeUtils.calculateEndTime(startTime, duration)
                    },
                    completed = false,
                    completedAt = null,
                    status = "inProgress",
                    outcome = null,
                    actualStartTime = t.actualStartTime?.takeIf { it.isNotBlank() } ?: nowTimeStr
                )
            }
        }
    }

    fun pauseTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        reason: String = "Paused calmly"
    ): List<TimeBlockTask> {
        return tasks.map { t ->
            if (t.id != blockId) {
                t
            } else {
                t.copy(
                    completed = false,
                    status = "paused",
                    outcome = "interrupted",
                    contextReason = reason
                )
            }
        }
    }

    fun resumeTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        nowTimeStr: String = DateTimeUtils.nowTimeStr(),
        todayStr: String = DateTimeUtils.todayStr()
    ): List<TimeBlockTask> {
        return tasks.map { t ->
            if (t.id != blockId) {
                t
            } else {
                val duration = getBlockDurationMinutes(t)
                val hasSlot = t.inTimeline && t.scheduledTime.isNotBlank()
                val startTime = if (hasSlot) t.scheduledTime else nowTimeStr
                t.copy(
                    date = t.date.ifBlank { todayStr },
                    inTimeline = true,
                    scheduledTime = startTime,
                    plannedEndTime = t.plannedEndTime?.takeIf { it.isNotBlank() }
                        ?: DateTimeUtils.calculateEndTime(startTime, duration),
                    completed = false,
                    completedAt = null,
                    status = "inProgress",
                    outcome = null,
                    actualStartTime = t.actualStartTime?.takeIf { it.isNotBlank() } ?: nowTimeStr,
                    contextReason = null
                )
            }
        }
    }

    fun completeOrReopenTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        nowIso: String
    ): CompleteToggleResult {
        var becameCompleted = false
        val next = tasks.map { t ->
            if (t.id != blockId) {
                t
            } else {
                val currentlyDone = t.completed || t.status == "done" || t.outcome == "completed" || t.outcome == "overran"
                becameCompleted = !currentlyDone
                if (becameCompleted) {
                    t.copy(
                        completed = true,
                        completedAt = nowIso,
                        status = "done",
                        outcome = "completed",
                        checkInStatus = "resolved",
                        checkInCompletedAt = nowIso
                    )
                } else {
                    t.copy(
                        completed = false,
                        completedAt = null,
                        status = "planned",
                        outcome = "not_started",
                        checkInStatus = null
                    )
                }
            }
        }
        return CompleteToggleResult(tasks = next, becameCompleted = becameCompleted)
    }

    fun skipTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        reason: String = "Skipped intentionally; history preserved"
    ): List<TimeBlockTask> {
        return tasks.map { t ->
            if (t.id != blockId) {
                t
            } else {
                t.copy(
                    completed = false,
                    completedAt = null,
                    status = "skipped",
                    outcome = "skipped",
                    checkInStatus = "resolved",
                    contextReason = reason
                )
            }
        }
    }

    fun rescheduleTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        target: RescheduleTarget
    ): List<TimeBlockTask> {
        val targetBlock = tasks.firstOrNull { it.id == blockId } ?: return tasks
        val duration = getBlockDurationMinutes(targetBlock)

        return when (target) {
            RescheduleTarget.Unscheduled -> tasks.map { t ->
                if (t.id != blockId) t else t.copy(
                    inTimeline = false,
                    scheduledTime = "",
                    plannedEndTime = null,
                    completed = false,
                    completedAt = null,
                    status = "planned",
                    outcome = "rescheduled"
                )
            }

            is RescheduleTarget.NextFree -> {
                val slot = findNextFreeTimeSlot(
                    tasks = tasks,
                    selectedDate = target.dateStr,
                    durationMinutes = duration,
                    todayStr = target.todayStr ?: DateTimeUtils.todayStr(),
                    nowMinutes = target.nowMinutes ?: DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
                    startHour = target.startHour,
                    endHour = target.endHour,
                    excludeBlockId = blockId
                )
                val startTime = slot?.startTime ?: "16:00"
                val endTime = slot?.endTime ?: DateTimeUtils.calculateEndTime(startTime, duration)
                TimeBlockingEngine.sortTimeBlockTasksChronologically(
                    tasks.map { t ->
                        if (t.id != blockId) t else t.copy(
                            date = target.dateStr,
                            inTimeline = true,
                            scheduledTime = startTime,
                            plannedEndTime = endTime,
                            completed = false,
                            completedAt = null,
                            status = "planned",
                            outcome = "rescheduled",
                            checkInStatus = null,
                            contextReason = "Scheduled into open slot"
                        )
                    }
                )
            }

            is RescheduleTarget.OffsetMinutes -> {
                val baseMin = if (targetBlock.scheduledTime.isNotBlank()) {
                    DateTimeUtils.parseTimeMinutes(targetBlock.scheduledTime)
                } else {
                    9 * 60
                }
                val nextStartMin = (baseMin + target.offsetMinutes).coerceIn(0, 23 * 60 + 30)
                val startTime = formatMinutesToHHMM(nextStartMin)
                val endTime = DateTimeUtils.calculateEndTime(startTime, duration)
                TimeBlockingEngine.sortTimeBlockTasksChronologically(
                    tasks.map { t ->
                        if (t.id != blockId) t else t.copy(
                            date = t.date.ifBlank { target.todayStr ?: DateTimeUtils.todayStr() },
                            inTimeline = true,
                            scheduledTime = startTime,
                            plannedEndTime = endTime,
                            completed = false,
                            completedAt = null,
                            status = "planned",
                            outcome = "rescheduled",
                            checkInStatus = null
                        )
                    }
                )
            }

            is RescheduleTarget.Tomorrow -> {
                val baseDate = targetBlock.date.ifBlank { target.todayStr ?: DateTimeUtils.todayStr() }
                val tomorrow = DateTimeUtils.addDays(baseDate, 1)
                val startTime = target.startTime?.takeIf { it.isNotBlank() }
                    ?: targetBlock.scheduledTime.ifBlank { "09:00" }
                val endTime = DateTimeUtils.calculateEndTime(startTime, duration)
                TimeBlockingEngine.sortTimeBlockTasksChronologically(
                    tasks.map { t ->
                        if (t.id != blockId) t else t.copy(
                            date = tomorrow,
                            inTimeline = true,
                            scheduledTime = startTime,
                            plannedEndTime = endTime,
                            completed = false,
                            completedAt = null,
                            status = "planned",
                            outcome = "postponed",
                            checkInStatus = null,
                            contextReason = "Moved to tomorrow"
                        )
                    }
                )
            }

            is RescheduleTarget.Recover15m -> {
                val reducedMinutes = min(15, duration)
                val fallbackTime = target.nowMinutes?.let {
                    formatMinutesToHHMM((((it + 4) / 5) * 5).coerceIn(0, 23 * 60 + 45))
                } ?: DateTimeUtils.nowTimeStr()
                val startTime = target.startTime?.takeIf { it.isNotBlank() }
                    ?: fallbackTime
                val endTime = DateTimeUtils.calculateEndTime(startTime, reducedMinutes)
                TimeBlockingEngine.sortTimeBlockTasksChronologically(
                    tasks.map { t ->
                        if (t.id != blockId) t else t.copy(
                            date = t.date.ifBlank { target.todayStr ?: DateTimeUtils.todayStr() },
                            inTimeline = true,
                            scheduledTime = startTime,
                            plannedEndTime = endTime,
                            estimatedDurationMinutes = reducedMinutes,
                            actualDurationMinutes = reducedMinutes,
                            completed = false,
                            completedAt = null,
                            status = "inProgress",
                            outcome = "partly_done",
                            actualStartTime = startTime,
                            checkInStatus = null,
                            contextReason = "Switched to 15-minute recovery step"
                        )
                    }
                )
            }

            is RescheduleTarget.Time -> {
                val finalDuration = max(5, target.durationMinutes ?: duration)
                val endTime = DateTimeUtils.calculateEndTime(target.startTime, finalDuration)
                TimeBlockingEngine.sortTimeBlockTasksChronologically(
                    tasks.map { t ->
                        if (t.id != blockId) t else t.copy(
                            date = target.dateStr ?: t.date,
                            inTimeline = true,
                            scheduledTime = target.startTime,
                            plannedEndTime = endTime,
                            estimatedDurationMinutes = finalDuration,
                            actualDurationMinutes = finalDuration,
                            completed = false,
                            completedAt = null,
                            status = "planned",
                            outcome = "rescheduled",
                            checkInStatus = null
                        )
                    }
                )
            }
        }
    }

    fun normalizeMode(raw: String?): TimeBlockingMode = when (raw?.trim()?.lowercase()) {
        "now", "today" -> TimeBlockingMode.NOW
        "plan", "timeline" -> TimeBlockingMode.PLAN
        "review", "week" -> TimeBlockingMode.REVIEW
        else -> TimeBlockingMode.NOW
    }

    fun deriveNowPrimaryAction(
        focal: TimelineAgendaEntry?,
        hasCategoryFilter: Boolean
    ): NowPrimaryAction {
        if (focal == null) {
            return if (hasCategoryFilter) {
                NowPrimaryAction(NowPrimaryActionKind.CLEAR_FILTER, "Show All Categories", null)
            } else {
                NowPrimaryAction(NowPrimaryActionKind.SCHEDULE_FIRST, "Schedule First Block", null)
            }
        }
        val derived = focal.derived
        val blockId = focal.block.id
        return when {
            derived.isPaused -> NowPrimaryAction(NowPrimaryActionKind.RESUME, "Resume", blockId)
            derived.canonicalState == CanonicalBlockState.ACTIVE -> NowPrimaryAction(NowPrimaryActionKind.COMPLETE, "Finish", blockId)
            else -> NowPrimaryAction(NowPrimaryActionKind.START, "Start", blockId)
        }
    }

    fun computePlannedVsElapsed(
        block: TimeBlockTask,
        nowMinutes: Int,
        isToday: Boolean
    ): PlannedVsElapsedSummary {
        val planned = if (block.estimatedDurationMinutes > 0) {
            block.estimatedDurationMinutes.coerceAtLeast(5)
        } else {
            getBlockDurationMinutes(block)
        }
        val recordedActual = block.actualDurationMinutes
        val elapsed = when {
            block.completed || block.status == "done" || block.outcome == "completed" || block.outcome == "overran" -> {
                if (recordedActual > 0) recordedActual else planned
            }
            block.status == "paused" -> {
                val startMin = block.actualStartTime?.takeIf { it.isNotBlank() }?.let { DateTimeUtils.parseTimeMinutes(it) }
                val endMin = block.actualEndTime?.takeIf { it.isNotBlank() }?.let { DateTimeUtils.parseTimeMinutes(it) }
                when {
                    startMin != null && endMin != null && endMin >= startMin -> (endMin - startMin).coerceIn(0, planned * 2)
                    recordedActual > 0 && recordedActual != planned && recordedActual != 30 -> recordedActual.coerceIn(0, planned * 2)
                    else -> 0
                }
            }
            block.status == "inProgress" -> {
                val startMin = block.actualStartTime
                    ?.takeIf { it.isNotBlank() }
                    ?.let { DateTimeUtils.parseTimeMinutes(it) }
                    ?: block.scheduledTime.takeIf { it.isNotBlank() }?.let { DateTimeUtils.parseTimeMinutes(it) }
                if (isToday && startMin != null) (nowMinutes - startMin).coerceIn(0, planned * 2) else 0
            }
            isToday && block.inTimeline && block.scheduledTime.isNotBlank() -> {
                val startMin = DateTimeUtils.parseTimeMinutes(block.scheduledTime)
                val endMin = block.plannedEndTime?.takeIf { it.isNotBlank() }
                    ?.let { DateTimeUtils.parseTimeMinutes(it) }
                    ?: (startMin + planned)
                if (nowMinutes in startMin until endMin) {
                    (nowMinutes - startMin).coerceAtLeast(0)
                } else {
                    0
                }
            }
            else -> 0
        }
        val remaining = (planned - elapsed).coerceAtLeast(0)
        return PlannedVsElapsedSummary(
            plannedMinutes = planned,
            elapsedMinutes = elapsed,
            remainingMinutes = remaining,
            displayLabel = "${elapsed}m elapsed · ${planned}m planned"
        )
    }

    fun calmRecoveryChoices(isPaused: Boolean): List<CalmRecoveryChoice> = listOf(
        CalmRecoveryChoice(
            id = CalmRecoveryChoiceId.RECOVER_15M,
            label = if (isPaused) "Resume" else "Recover 15m",
            accessibilityHint = if (isPaused) "Resume paused block" else "Start a calm 15-minute recovery step"
        ),
        CalmRecoveryChoice(
            id = CalmRecoveryChoiceId.NEXT_FREE,
            label = "Move slot",
            accessibilityHint = "Move to the next open slot without shifting later blocks"
        ),
        CalmRecoveryChoice(
            id = CalmRecoveryChoiceId.SKIP,
            label = "Let go",
            accessibilityHint = "Skip without guilt or cascading changes"
        )
    )
}
