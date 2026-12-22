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
    val timeRangeLabel: String,
    val displayStateKey: String = "planned" // planned | ready | active | paused | completed | partial | missed | interrupted | recovered | cancelled | flexible | retired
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
    val linkedEntityType: String? = null,
    val linkedEntityId: String? = null,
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
        return "%02d:%02d".format(java.util.Locale.US, h, m)
    }

    fun formatDurationMinsShort(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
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
        val norm = ((startMinute % 1440) + 1440) % 1440
        return when {
            norm < 12 * 60 -> DayPeriodKey.MORNING
            norm < 17 * 60 -> DayPeriodKey.AFTERNOON
            else -> DayPeriodKey.EVENING
        }
    }

    fun resolveChapterLabel(key: DayPeriodKey, settings: TimeBlockingSettings? = null): String {
        val map = settings?.chapterLabels.orEmpty()
        val lookup = when (key) {
            DayPeriodKey.MORNING -> map["morning"]
            DayPeriodKey.AFTERNOON -> map["afternoon"]
            DayPeriodKey.EVENING -> map["evening"]
        }
        return lookup?.trim()?.takeIf { it.isNotEmpty() } ?: key.label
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

    fun resolveEffectiveBlockTitle(task: TimeBlockTask): String {
        return when (task.activeScopeVariant) {
            "minimum" -> task.minimumTitle?.takeIf { it.isNotBlank() } ?: task.title
            "stretch" -> task.stretchTitle?.takeIf { it.isNotBlank() } ?: task.title
            else -> task.standardTitle?.takeIf { it.isNotBlank() } ?: task.title
        }
    }

    fun resolveEffectiveBlockDuration(task: TimeBlockTask): Int {
        val variantDur = when (task.activeScopeVariant) {
            "minimum" -> task.minimumDurationMinutes
            "stretch" -> task.stretchDurationMinutes
            else -> task.standardDurationMinutes
        }
        return if (variantDur != null && variantDur > 0) variantDur else getBlockDurationMinutes(task)
    }

    fun resolveBufferMeaning(task: TimeBlockTask): String = when {
        task.isProtectedRecovery == true || task.category == "recovery" || task.origin == "recovery" -> "protected"
        task.isFlexible == true -> "flexible"
        else -> "optional"
    }

    fun formatBufferMeaningLabel(task: TimeBlockTask): String = when (resolveBufferMeaning(task)) {
        "protected" -> "Protected buffer"
        "flexible" -> "Flexible buffer"
        else -> "Optional buffer"
    }

    fun sanitizeCorruptBlockOrNull(task: TimeBlockTask): TimeBlockTask? {
        if (task.id.isBlank()) return null
        val safeTitle = task.title.trim().ifBlank { "Untitled Block" }
        val safeDur = task.estimatedDurationMinutes.coerceIn(5, 480)
        val safeStart = task.scheduledTime.trim().takeIf { isValidHHMM(it) } ?: ""
        val safeEnd = task.plannedEndTime?.trim()?.takeIf { isValidHHMM(it) }
            ?: if (safeStart.isNotEmpty() && task.inTimeline && task.isFlexible != true) {
                DateTimeUtils.calculateEndTime(safeStart, safeDur)
            } else null
        val safeWinStart = task.windowStart?.trim()?.takeIf { isValidHHMM(it) }
        val safeWinEnd = task.windowEnd?.trim()?.takeIf { isValidHHMM(it) }
        val validTimeline = task.inTimeline && (safeStart.isNotEmpty() || (task.isFlexible == true && safeWinStart != null))
        return task.copy(
            title = safeTitle,
            estimatedDurationMinutes = safeDur,
            scheduledTime = if (validTimeline && task.isFlexible != true) safeStart else "",
            plannedEndTime = if (validTimeline && task.isFlexible != true) safeEnd else null,
            windowStart = safeWinStart,
            windowEnd = safeWinEnd,
            inTimeline = validTimeline
        )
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
        val hasExactSlot = task.inTimeline && task.isFlexible != true && isValidHHMM(task.scheduledTime)
        val flexStart = task.windowStart?.trim()?.takeIf { task.isFlexible == true && isValidHHMM(it) }
        val hasFlexWindow = flexStart != null
        val hasMalformedSlot = task.inTimeline && task.isFlexible != true &&
            task.scheduledTime.isNotBlank() && !isValidHHMM(task.scheduledTime)
        val effectiveTimeStr = when {
            hasExactSlot -> task.scheduledTime.trim()
            flexStart != null -> flexStart
            else -> ""
        }
        val hasTimelinePlacement = hasExactSlot || (task.inTimeline && hasFlexWindow)

        val startMinute = if (hasTimelinePlacement) {
            DateTimeUtils.parseTimeMinutes(effectiveTimeStr)
        } else 0
        val parsedEndRaw = when {
            hasExactSlot && !task.plannedEndTime.isNullOrBlank() && isValidHHMM(task.plannedEndTime) ->
                DateTimeUtils.parseTimeMinutes(task.plannedEndTime.trim())
            hasFlexWindow && !task.windowEnd.isNullOrBlank() && isValidHHMM(task.windowEnd) ->
                DateTimeUtils.parseTimeMinutes(task.windowEnd.trim())
            hasTimelinePlacement -> startMinute + durationMinutes
            else -> 0
        }
        val unwrappedEnd = if (hasTimelinePlacement) {
            if (parsedEndRaw <= startMinute && (hasExactSlot || !task.windowEnd.isNullOrBlank())) {
                // Midnight-crossing block or window (e.g., 23:30 to 00:30)
                parsedEndRaw + 1440
            } else {
                max(startMinute + 5, parsedEndRaw)
            }
        } else 0

        val endTimeLabel = when {
            hasFlexWindow -> task.windowEnd?.takeIf { isValidHHMM(it) }
                ?: DateTimeUtils.calculateEndTime(effectiveTimeStr, durationMinutes)
            hasExactSlot -> task.plannedEndTime?.takeIf { isValidHHMM(it) }
                ?: DateTimeUtils.calculateEndTime(effectiveTimeStr, durationMinutes)
            else -> ""
        }
        val timeRangeLabel = when {
            hasFlexWindow -> "Flexible $effectiveTimeStr–$endTimeLabel (${durationMinutes}m)"
            hasExactSlot -> "$effectiveTimeStr - $endTimeLabel"
            hasMalformedSlot -> "Invalid slot (${task.scheduledTime.trim().take(12)})"
            else -> "Unscheduled"
        }

        val isRetired = !task.retiredAt.isNullOrBlank() || task.status == "retired"
        val isCancelled = !isRetired && (task.status == "cancelled" || task.outcome == "cancelled" || task.outcome == "abandoned")
        val isPartial = !isRetired && !isCancelled && !task.completed && task.outcome == "partly_done" && task.status != "inProgress"
        val isDone = !isRetired && !isCancelled && (task.completed || task.status == "done" || task.outcome == "completed" || task.outcome == "overran")
        val isSkipped = !isDone && !isRetired && !isCancelled && (task.status == "skipped" || task.outcome == "skipped")
        val isInterrupted = !isDone && !isSkipped && !isRetired && !isCancelled && task.outcome == "interrupted" && task.status != "paused"
        val isPaused = !isDone && !isSkipped && !isRetired && !isCancelled && (
            task.status == "paused" || task.outcome == "interrupted" || task.outcome == "blocked"
        )
        val isRecovered = !task.adaptedFromBlockId.isNullOrBlank() || task.outcome == "recovered" || task.origin == "recovery"

        if (isDone) {
            val label = when {
                isRecovered -> "Recovered · Completed"
                task.outcome == "overran" -> "Completed (Overran)"
                else -> "Completed"
            }
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.COMPLETED,
                isPaused = false,
                isCurrentWindow = false,
                isNext = false,
                isLate = false,
                startMinute = startMinute,
                endMinute = unwrappedEnd,
                durationMinutes = durationMinutes,
                stateLabel = label,
                timeRangeLabel = timeRangeLabel,
                displayStateKey = if (isRecovered) "recovered" else "completed"
            )
        }

        if (isPartial) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.COMPLETED,
                isPaused = false,
                isCurrentWindow = false,
                isNext = false,
                isLate = false,
                startMinute = startMinute,
                endMinute = unwrappedEnd,
                durationMinutes = durationMinutes,
                stateLabel = "Partial",
                timeRangeLabel = timeRangeLabel,
                displayStateKey = "partial"
            )
        }

        if (isRetired) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.SKIPPED,
                isPaused = false,
                isCurrentWindow = false,
                isNext = false,
                isLate = false,
                startMinute = startMinute,
                endMinute = unwrappedEnd,
                durationMinutes = durationMinutes,
                stateLabel = "Retired",
                timeRangeLabel = timeRangeLabel,
                displayStateKey = "retired"
            )
        }

        if (isCancelled) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.SKIPPED,
                isPaused = false,
                isCurrentWindow = false,
                isNext = false,
                isLate = false,
                startMinute = startMinute,
                endMinute = unwrappedEnd,
                durationMinutes = durationMinutes,
                stateLabel = "Cancelled",
                timeRangeLabel = timeRangeLabel,
                displayStateKey = "cancelled"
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
                endMinute = unwrappedEnd,
                durationMinutes = durationMinutes,
                stateLabel = "Skipped",
                timeRangeLabel = timeRangeLabel,
                displayStateKey = "cancelled"
            )
        }

        if (!hasTimelinePlacement) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.UNSCHEDULED,
                isPaused = isPaused,
                isCurrentWindow = false,
                isNext = false,
                isLate = false,
                startMinute = 0,
                endMinute = 0,
                durationMinutes = durationMinutes,
                stateLabel = when {
                    isPaused -> "Paused · Flexible"
                    hasFlexWindow -> "Flexible window"
                    else -> "Unscheduled"
                },
                timeRangeLabel = when {
                    hasFlexWindow -> timeRangeLabel
                    hasMalformedSlot -> timeRangeLabel
                    else -> "No time set"
                },
                displayStateKey = when {
                    isPaused -> "paused"
                    hasFlexWindow -> "flexible"
                    else -> "flexible"
                }
            )
        }

        val isInTimeWindow = !hasFlexWindow && isToday && nowMinutes in startMinute until unwrappedEnd
        val isExplicitlyActive = task.status == "inProgress" && !isPaused
        val isPastScheduledEnd = (isToday && nowMinutes >= unwrappedEnd) || isPastDay

        if (isExplicitlyActive || (isInTimeWindow && !isPaused)) {
            val activeLabel = when {
                isRecovered && isExplicitlyActive -> "Active · Recovery"
                isExplicitlyActive && !isInTimeWindow -> "Active · Timer running"
                else -> "Active"
            }
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.ACTIVE,
                isPaused = false,
                isCurrentWindow = isInTimeWindow,
                isNext = false,
                isLate = false,
                startMinute = startMinute,
                endMinute = unwrappedEnd,
                durationMinutes = durationMinutes,
                stateLabel = activeLabel,
                timeRangeLabel = timeRangeLabel,
                displayStateKey = "active"
            )
        }

        if (isPastScheduledEnd && !hasFlexWindow) {
            return DerivedBlockStateInfo(
                canonicalState = CanonicalBlockState.MISSED,
                isPaused = isPaused,
                isCurrentWindow = false,
                isNext = false,
                isLate = true,
                startMinute = startMinute,
                endMinute = unwrappedEnd,
                durationMinutes = durationMinutes,
                stateLabel = when {
                    isInterrupted -> "Interrupted"
                    isPaused -> "Missed · Paused"
                    else -> "Missed"
                },
                timeRangeLabel = timeRangeLabel,
                displayStateKey = when {
                    isInterrupted -> "interrupted"
                    isPaused -> "paused"
                    else -> "missed"
                }
            )
        }

        val isReadyNow = isToday && !hasFlexWindow && !isPaused && (startMinute - nowMinutes) in 0..15
        return DerivedBlockStateInfo(
            canonicalState = CanonicalBlockState.SCHEDULED,
            isPaused = isPaused,
            isCurrentWindow = false,
            isNext = false,
            isLate = false,
            startMinute = startMinute,
            endMinute = unwrappedEnd,
            durationMinutes = durationMinutes,
            stateLabel = when {
                isInterrupted -> "Interrupted"
                isPaused -> "Paused"
                hasFlexWindow -> "Flexible window"
                isRecovered -> "Recovered"
                isReadyNow -> "Ready"
                else -> "Planned"
            },
            timeRangeLabel = timeRangeLabel,
            displayStateKey = when {
                isInterrupted -> "interrupted"
                isPaused -> "paused"
                hasFlexWindow -> "flexible"
                isRecovered -> "recovered"
                isReadyNow -> "ready"
                else -> "planned"
            }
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

        val prevDate = DateTimeUtils.addDays(selectedDate, -1)
        val dayIntervals = tasks.filter { t ->
            t.id != excludeBlockId &&
                t.date == selectedDate &&
                t.inTimeline &&
                t.isFlexible != true &&
                isValidHHMM(t.scheduledTime) &&
                t.status !in setOf("skipped", "cancelled", "retired") &&
                t.outcome != "skipped"
        }.map { t ->
            val s = DateTimeUtils.parseTimeMinutes(t.scheduledTime.trim())
            val rawEnd = t.plannedEndTime?.takeIf { isValidHHMM(it) }?.let {
                val parsed = DateTimeUtils.parseTimeMinutes(it.trim())
                if (parsed <= s) parsed + 1440 else parsed
            } ?: (s + getBlockDurationMinutes(t))
            val bufferedEnd = max(s + 5, rawEnd) + max(0, t.bufferMinutes ?: 0)
            s to min(1440, bufferedEnd)
        }

        val prevSpillIntervals = tasks.filter { t ->
            t.id != excludeBlockId &&
                t.date == prevDate &&
                t.inTimeline &&
                t.isFlexible != true &&
                isValidHHMM(t.scheduledTime) &&
                t.status !in setOf("skipped", "cancelled", "retired") &&
                t.outcome != "skipped"
        }.mapNotNull { t ->
            val s = DateTimeUtils.parseTimeMinutes(t.scheduledTime.trim())
            val rawEnd = t.plannedEndTime?.takeIf { isValidHHMM(it) }?.let {
                val parsed = DateTimeUtils.parseTimeMinutes(it.trim())
                if (parsed <= s) parsed + 1440 else parsed
            } ?: (s + getBlockDurationMinutes(t))
            val bufferedEnd = max(s + 5, rawEnd) + max(0, t.bufferMinutes ?: 0)
            if (bufferedEnd > 1440) (0 to (bufferedEnd - 1440)) else null
        }

        val occupied = (dayIntervals + prevSpillIntervals).sortedBy { it.first }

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
        lowEnergyMode: Boolean = false,
        settings: TimeBlockingSettings? = null
    ): HierarchicalDayTimeline {
        val isToday = selectedDate == todayStr
        val isPastDay = selectedDate < todayStr

        val dayTasks = tasks.filter { (it.date.ifBlank { selectedDate }) == selectedDate }
        val scheduledRaw = dayTasks.filter {
            (it.inTimeline && it.isFlexible != true && isValidHHMM(it.scheduledTime)) ||
                (it.inTimeline && it.isFlexible == true && isValidHHMM(it.windowStart))
        }.sortedBy {
            val keyTime = if (it.isFlexible == true) {
                it.windowStart?.takeIf { ws -> isValidHHMM(ws) } ?: it.scheduledTime
            } else {
                it.scheduledTime
            }
            DateTimeUtils.parseTimeMinutes(keyTime)
        }
        val scheduledIds = scheduledRaw.mapTo(mutableSetOf()) { it.id }
        val unscheduledRaw = dayTasks.filter { it.id !in scheduledIds }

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
                it.derived.canonicalState == CanonicalBlockState.MISSED ||
                it.derived.canonicalState == CanonicalBlockState.COMPLETED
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
                    label = resolveChapterLabel(key, settings),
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

        val existingIds = existingTasks.mapTo(mutableSetOf()) { it.id }
        var idSuffix = existingTasks.size + 1
        var uniqueId = "tb_${nowMs}_$idSuffix"
        while (uniqueId in existingIds) {
            idSuffix++
            uniqueId = "tb_${nowMs}_$idSuffix"
        }

        val created = TimeBlockTask(
            id = uniqueId,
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
            linkedEntityType = input.linkedEntityType?.takeIf { it.isNotBlank() },
            linkedEntityId = input.linkedEntityId?.takeIf { it.isNotBlank() },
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
                TimeBlockingEngine.sortTimeBlockTasksChronologically(
                    tasks.map { t ->
                        if (t.id != blockId) t else if (slot != null) t.copy(
                            date = target.dateStr,
                            inTimeline = true,
                            scheduledTime = slot.startTime,
                            plannedEndTime = slot.endTime,
                            completed = false,
                            completedAt = null,
                            status = "planned",
                            outcome = "rescheduled",
                            checkInStatus = null,
                            contextReason = "Scheduled into open slot"
                        ) else t.copy(
                            date = target.dateStr,
                            inTimeline = false,
                            scheduledTime = "",
                            plannedEndTime = null,
                            completed = false,
                            completedAt = null,
                            status = "planned",
                            outcome = "rescheduled",
                            checkInStatus = null,
                            contextReason = "Day full — moved to flexible pool"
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
                        if (t.id != blockId) t else {
                            val hasRecordedActual = t.completed || t.outcome in setOf("completed", "overran", "partly_done")
                            t.copy(
                                date = target.dateStr ?: t.date,
                                inTimeline = true,
                                scheduledTime = target.startTime,
                                plannedEndTime = endTime,
                                estimatedDurationMinutes = finalDuration,
                                actualDurationMinutes = if (hasRecordedActual && t.actualDurationMinutes > 0) t.actualDurationMinutes else finalDuration,
                                completed = false,
                                completedAt = null,
                                status = "planned",
                                outcome = "rescheduled",
                                checkInStatus = null
                            )
                        }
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
                if (isToday && startMin != null) {
                    DateTimeUtils.computeOvernightElapsedMinutes(startMin, nowMinutes).coerceIn(0, planned * 2)
                } else {
                    0
                }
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

    // === SLICE 2: PAST-TIME LOGGING PURE DOMAIN HELPERS ===

    private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    val PAST_TIME_PRECISIONS = setOf("exact", "approximate")
    val PAST_TIME_PERIODS = setOf("morning", "afternoon", "evening", "night", "anytime")
    val PAST_TIME_ORIGINS = setOf("planned", "unscheduled", "existing_task")
    val PAST_TIME_OUTCOMES = setOf(
        "completed",
        "partly_done",
        "interrupted",
        "overran",
        "blocked",
        "replaced",
        "abandoned"
    )
    val DEFAULT_FRICTION_TAGS = listOf(
        "distraction" to "Distraction",
        "fatigue" to "Low energy",
        "urgent_request" to "Urgent request",
        "unclear_scope" to "Unclear scope",
        "overestimated" to "Underestimated time",
        "context_switch" to "Context switch"
    )
    const val MAX_PAST_TIME_EDIT_HISTORY = 20

    data class PastTimeLogDraft(
        val existingLogId: String? = null,
        val date: String = "",
        val title: String = "",
        val category: String = "admin",
        val timePrecision: String = "approximate",
        val startTime: String = "",
        val endTime: String = "",
        val timePeriod: String = "anytime",
        val durationMinutes: Int = 30,
        val origin: String = "unscheduled",
        val linkedBlockId: String? = null,
        val linkedTaskId: String? = null,
        val whatWasDone: String? = null,
        val outcome: String = "completed",
        val partialCompletionPercent: Int? = null,
        val interrupted: Boolean = false,
        val frictionTags: List<String> = emptyList(),
        val frictionReason: String? = null,
        val nextAdjustment: String? = null,
        val notes: String? = null,
        val energyBefore: String? = null,
        val energyAfter: String? = null
    )

    data class PastTimeLinkResolution(
        val origin: String,
        val displayLabel: String,
        val isOrphaned: Boolean
    )

    fun isValidHHMM(raw: String?): Boolean {
        return !raw.isNullOrBlank() && HH_MM_REGEX.matches(raw.trim())
    }

    fun formatPastTimePeriodLabel(period: String?): String = when (period?.trim()?.lowercase()) {
        "morning" -> "Morning"
        "afternoon" -> "Afternoon"
        "evening" -> "Evening"
        "night" -> "Night"
        else -> "Anytime"
    }

    fun formatPastTimeOutcomeLabel(outcome: String?): String = when (outcome?.trim()?.lowercase()) {
        "completed" -> "Completed"
        "partly_done" -> "Partly done"
        "interrupted" -> "Interrupted"
        "overran" -> "Overran"
        "blocked" -> "Blocked"
        "replaced" -> "Replaced"
        "abandoned" -> "Abandoned"
        else -> "Logged"
    }

    fun formatPastTimeOriginLabel(origin: String?): String = when (origin?.trim()?.lowercase()) {
        "planned" -> "Planned block"
        "existing_task" -> "Existing task"
        else -> "Unscheduled"
    }

    fun formatPastTimeWindowLabel(log: UnplannedTimeLog): String {
        val isApprox = log.timePrecision == "approximate" || !isValidHHMM(log.startTime)
        return if (!isApprox && isValidHHMM(log.endTime)) {
            "${log.startTime.trim()}–${log.endTime.trim()}"
        } else if (!isApprox) {
            "${log.startTime.trim()} (~${max(5, log.durationMinutes)}m)"
        } else {
            "~${formatPastTimePeriodLabel(log.timePeriod)} (~${max(5, log.durationMinutes)}m)"
        }
    }

    fun validatePastTimeLogDraft(draft: PastTimeLogDraft): String? {
        if (draft.title.trim().isEmpty()) {
            return "Enter what you worked on before saving."
        }
        if (draft.durationMinutes !in 5..1440) {
            return "Duration must be between 5 and 1,440 minutes."
        }
        val precision = draft.timePrecision.trim().lowercase()
        if (precision == "exact") {
            val cleanStart = draft.startTime.trim()
            val cleanEnd = draft.endTime.trim()
            if (!isValidHHMM(cleanStart)) {
                return "Enter a valid start time in HH:mm format (or switch to Approximate)."
            }
            if (cleanEnd.isNotEmpty() && !isValidHHMM(cleanEnd)) {
                return "Enter a valid end time in HH:mm format."
            }
            if (cleanEnd.isNotEmpty()) {
                val startM = DateTimeUtils.parseTimeMinutes(cleanStart)
                val endM = DateTimeUtils.parseTimeMinutes(cleanEnd)
                if (endM <= startM) {
                    return "End time must be later than start time."
                }
            }
        }
        val partial = draft.partialCompletionPercent
        if (partial != null && partial !in 0..100) {
            return "Completion percentage must be between 0% and 100%."
        }
        return null
    }

    fun normalizePastTimeLog(
        log: UnplannedTimeLog,
        todayStr: String = DateTimeUtils.todayStr(),
        fallbackId: String? = null
    ): UnplannedTimeLog {
        val cleanId = log.id.trim().ifBlank { fallbackId ?: "upl_norm" }
        val cleanDate = log.date.trim().takeIf { ISO_DATE_REGEX.matches(it) } ?: todayStr
        val cleanTitle = log.title.trim().ifBlank { "Past session" }
        val cleanCategory = log.category.trim().ifBlank { "admin" }
        val requestedPrecision = log.timePrecision?.trim()?.lowercase()
        val hasValidStart = isValidHHMM(log.startTime)

        val resolvedPrecision = when (requestedPrecision) {
            "exact" -> if (hasValidStart) "exact" else "approximate"
            "approximate" -> "approximate"
            else -> if (hasValidStart) "exact" else "approximate"
        }

        val normalizedPeriod = log.timePeriod?.trim()?.lowercase()?.takeIf { it in PAST_TIME_PERIODS }
        val finalStart: String
        val finalEnd: String
        val finalDuration: Int
        val finalPeriod: String?
        val finalHasConflict: Boolean?
        val finalConflictDetails: String?

        if (resolvedPrecision == "approximate") {
            finalStart = ""
            finalEnd = ""
            finalDuration = (if (log.durationMinutes > 0) log.durationMinutes else 30).coerceIn(5, 1440)
            finalPeriod = normalizedPeriod ?: "anytime"
            finalHasConflict = false
            finalConflictDetails = null
        } else {
            val cleanStart = log.startTime.trim()
            val startM = DateTimeUtils.parseTimeMinutes(cleanStart)
            val cleanEndRaw = log.endTime.trim()
            if (isValidHHMM(cleanEndRaw) && DateTimeUtils.parseTimeMinutes(cleanEndRaw) > startM) {
                val endM = DateTimeUtils.parseTimeMinutes(cleanEndRaw)
                finalStart = cleanStart
                finalEnd = cleanEndRaw
                finalDuration = if (log.durationMinutes in 5..1440) {
                    log.durationMinutes
                } else {
                    (endM - startM).coerceIn(5, 1440)
                }
            } else {
                finalDuration = (if (log.durationMinutes > 0) log.durationMinutes else 30).coerceIn(5, 1440)
                finalStart = cleanStart
                finalEnd = formatMinutesToHHMM(min(23 * 60 + 59, startM + finalDuration))
            }
            finalPeriod = normalizedPeriod
            finalHasConflict = log.hasConflictWithPlanned
            finalConflictDetails = log.conflictDetails?.trim()?.takeIf { it.isNotEmpty() }
        }

        val resolvedOrigin = log.origin?.trim()?.lowercase()?.takeIf { it in PAST_TIME_ORIGINS }
            ?: when {
                !log.linkedBlockId.isNullOrBlank() -> "planned"
                !log.linkedTaskId.isNullOrBlank() -> "existing_task"
                else -> "unscheduled"
            }

        val resolvedOutcome = log.outcome?.trim()?.lowercase()?.takeIf { it in PAST_TIME_OUTCOMES }
        val resolvedPartial = log.partialCompletionPercent?.coerceIn(0, 100)
        val resolvedTags = log.frictionTags
            .orEmpty()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .takeIf { it.isNotEmpty() }
        val resolvedHistory = log.editHistory
            .orEmpty()
            .takeLast(MAX_PAST_TIME_EDIT_HISTORY)
            .takeIf { it.isNotEmpty() }

        return log.copy(
            id = cleanId,
            date = cleanDate,
            startTime = finalStart,
            endTime = finalEnd,
            durationMinutes = finalDuration,
            title = cleanTitle,
            category = cleanCategory,
            notes = log.notes?.trim()?.takeIf { it.isNotEmpty() },
            hasConflictWithPlanned = finalHasConflict,
            conflictDetails = finalConflictDetails,
            timePrecision = resolvedPrecision,
            timePeriod = finalPeriod,
            origin = resolvedOrigin,
            linkedBlockId = if (resolvedOrigin == "planned") log.linkedBlockId?.trim()?.takeIf { it.isNotEmpty() } else null,
            linkedTaskId = if (resolvedOrigin == "existing_task") log.linkedTaskId?.trim()?.takeIf { it.isNotEmpty() } else null,
            whatWasDone = log.whatWasDone?.trim()?.takeIf { it.isNotEmpty() },
            outcome = resolvedOutcome,
            partialCompletionPercent = resolvedPartial,
            interrupted = log.interrupted,
            frictionTags = resolvedTags,
            frictionReason = log.frictionReason?.trim()?.takeIf { it.isNotEmpty() },
            nextAdjustment = log.nextAdjustment?.trim()?.takeIf { it.isNotEmpty() },
            updatedAt = log.updatedAt?.trim()?.takeIf { it.isNotEmpty() },
            editHistory = resolvedHistory,
            energyBefore = log.energyBefore?.trim()?.lowercase()?.takeIf { it in setOf("low", "steady", "high", "prefer_not_to_say") },
            energyAfter = log.energyAfter?.trim()?.lowercase()?.takeIf { it in setOf("low", "steady", "high", "prefer_not_to_say") }
        )
    }

    fun normalizePastTimeLogs(
        logs: List<UnplannedTimeLog>,
        todayStr: String = DateTimeUtils.todayStr()
    ): List<UnplannedTimeLog> {
        if (logs.isEmpty()) return emptyList()
        val byId = LinkedHashMap<String, UnplannedTimeLog>(logs.size)
        logs.forEachIndexed { index, raw ->
            val norm = normalizePastTimeLog(
                log = raw,
                todayStr = todayStr,
                fallbackId = "upl_legacy_$index"
            )
            val existing = byId[norm.id]
            if (existing == null) {
                byId[norm.id] = norm
            } else {
                val existingStamp = existing.updatedAt ?: existing.createdAt
                val candidateStamp = norm.updatedAt ?: norm.createdAt
                if (candidateStamp > existingStamp) {
                    byId[norm.id] = norm
                }
            }
        }
        return byId.values.toList()
    }

    fun upsertPastTimeLog(
        existingLogs: List<UnplannedTimeLog>,
        draft: PastTimeLogDraft,
        plannedTasks: List<TimeBlockTask>,
        todayStr: String = DateTimeUtils.todayStr(),
        nowIso: String,
        nowMs: Long
    ): Pair<List<UnplannedTimeLog>, UnplannedTimeLog> {
        val precision = if (draft.timePrecision.trim().lowercase() == "exact" && isValidHHMM(draft.startTime)) {
            "exact"
        } else {
            "approximate"
        }

        val resolvedDuration = if (precision == "exact") {
            val sMin = DateTimeUtils.parseTimeMinutes(draft.startTime.trim())
            val endClean = draft.endTime.trim()
            if (isValidHHMM(endClean) && DateTimeUtils.parseTimeMinutes(endClean) > sMin) {
                if (draft.durationMinutes in 5..1440) draft.durationMinutes else (DateTimeUtils.parseTimeMinutes(endClean) - sMin).coerceIn(5, 1440)
            } else {
                draft.durationMinutes.coerceIn(5, 1440)
            }
        } else {
            draft.durationMinutes.coerceIn(5, 1440)
        }

        val resolvedStart = if (precision == "exact") draft.startTime.trim() else ""
        val resolvedEnd = if (precision == "exact") {
            val sMin = DateTimeUtils.parseTimeMinutes(resolvedStart)
            val endClean = draft.endTime.trim()
            if (isValidHHMM(endClean) && DateTimeUtils.parseTimeMinutes(endClean) > sMin) {
                endClean
            } else {
                formatMinutesToHHMM(min(23 * 60 + 59, sMin + resolvedDuration))
            }
        } else {
            ""
        }

        val overlap = if (precision == "exact") {
            TimeBlockingEngine.checkUnplannedTimeOverlap(
                date = draft.date.ifBlank { todayStr },
                startTime = resolvedStart,
                endTime = resolvedEnd,
                durationMinutes = resolvedDuration,
                plannedTasks = plannedTasks
            )
        } else {
            null
        }

        val normalizedOrigin = draft.origin.trim().lowercase().takeIf { it in PAST_TIME_ORIGINS } ?: "unscheduled"
        val normalizedOutcome = draft.outcome.trim().lowercase().takeIf { it in PAST_TIME_OUTCOMES } ?: "completed"
        val partialPct = if (normalizedOutcome == "partly_done" || normalizedOutcome == "interrupted") {
            draft.partialCompletionPercent?.coerceIn(0, 100)
        } else {
            null
        }

        val existing = draft.existingLogId?.let { id -> existingLogs.firstOrNull { it.id == id } }
        val logId = existing?.id ?: run {
            var candidate = "upl_$nowMs"
            val existingIds = existingLogs.mapTo(mutableSetOf()) { it.id }
            var suffix = 1
            while (candidate in existingIds) {
                candidate = "upl_${nowMs}_$suffix"
                suffix++
            }
            candidate
        }

        val nextHistory = if (existing != null) {
            val changes = mutableListOf<String>()
            if (existing.durationMinutes != resolvedDuration) {
                changes.add("duration ${existing.durationMinutes}m → ${resolvedDuration}m")
            }
            if ((existing.outcome ?: "") != normalizedOutcome) {
                changes.add("outcome ${formatPastTimeOutcomeLabel(existing.outcome)} → ${formatPastTimeOutcomeLabel(normalizedOutcome)}")
            }
            val prevWindow = formatPastTimeWindowLabel(existing)
            val nextPeriodVal = if (precision == "approximate") draft.timePeriod.ifBlank { "anytime" } else null
            val nextPreview = UnplannedTimeLog(
                startTime = resolvedStart,
                endTime = resolvedEnd,
                durationMinutes = resolvedDuration,
                timePrecision = precision,
                timePeriod = nextPeriodVal
            )
            val nextWindow = formatPastTimeWindowLabel(nextPreview)
            if (prevWindow != nextWindow) {
                changes.add("window $prevWindow → $nextWindow")
            }
            if (existing.title.trim() != draft.title.trim()) {
                changes.add("title updated")
            }
            val summary = if (changes.isNotEmpty()) changes.joinToString("; ") else "Edited past log details"
            val entry = PastTimeEditEntry(
                editedAt = nowIso,
                summary = summary,
                previousDurationMinutes = existing.durationMinutes,
                previousOutcome = existing.outcome
            )
            (existing.editHistory.orEmpty() + entry).takeLast(MAX_PAST_TIME_EDIT_HISTORY)
        } else {
            null
        }

        val built = normalizePastTimeLog(
            UnplannedTimeLog(
                id = logId,
                date = draft.date.ifBlank { todayStr },
                startTime = resolvedStart,
                endTime = resolvedEnd,
                durationMinutes = resolvedDuration,
                title = draft.title.trim(),
                category = draft.category.ifBlank { "admin" },
                notes = draft.notes?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = existing?.createdAt?.ifBlank { nowIso } ?: nowIso,
                hasConflictWithPlanned = if (precision == "exact") overlap?.hasOverlap == true else false,
                conflictDetails = if (precision == "exact") overlap?.conflictDetails?.takeIf { it.isNotEmpty() } else null,
                timePrecision = precision,
                timePeriod = if (precision == "approximate") draft.timePeriod.trim().lowercase().takeIf { it in PAST_TIME_PERIODS } ?: "anytime" else null,
                origin = normalizedOrigin,
                linkedBlockId = if (normalizedOrigin == "planned") draft.linkedBlockId?.takeIf { it.isNotBlank() } else null,
                linkedTaskId = if (normalizedOrigin == "existing_task") draft.linkedTaskId?.takeIf { it.isNotBlank() } else null,
                whatWasDone = draft.whatWasDone?.trim()?.takeIf { it.isNotEmpty() },
                outcome = normalizedOutcome,
                partialCompletionPercent = partialPct,
                interrupted = draft.interrupted || normalizedOutcome == "interrupted" || draft.frictionTags.isNotEmpty() || !draft.frictionReason.isNullOrBlank(),
                frictionTags = draft.frictionTags.map { it.trim() }.filter { it.isNotEmpty() }.distinct().takeIf { it.isNotEmpty() },
                frictionReason = draft.frictionReason?.trim()?.takeIf { it.isNotEmpty() },
                nextAdjustment = draft.nextAdjustment?.trim()?.takeIf { it.isNotEmpty() },
                updatedAt = if (existing != null) nowIso else null,
                editHistory = nextHistory,
                energyBefore = draft.energyBefore?.trim()?.lowercase()?.takeIf { it in setOf("low", "steady", "high", "prefer_not_to_say") },
                energyAfter = draft.energyAfter?.trim()?.lowercase()?.takeIf { it in setOf("low", "steady", "high", "prefer_not_to_say") }
            ),
            todayStr = todayStr
        )

        val updatedList = if (existing != null) {
            existingLogs.map { if (it.id == existing.id) built else it }
        } else {
            listOf(built) + existingLogs
        }
        return updatedList to built
    }

    fun resolvePastTimeLinkStatus(
        log: UnplannedTimeLog,
        blocks: List<TimeBlockTask>,
        tasks: List<ConnectedTask> = emptyList(),
        nodes: List<NodeItem> = emptyList()
    ): PastTimeLinkResolution {
        val origin = log.origin?.trim()?.lowercase()
            ?: when {
                !log.linkedBlockId.isNullOrBlank() -> "planned"
                !log.linkedTaskId.isNullOrBlank() -> "existing_task"
                else -> "unscheduled"
            }

        return when (origin) {
            "planned" -> {
                val blockId = log.linkedBlockId
                if (blockId.isNullOrBlank()) {
                    PastTimeLinkResolution(origin, "Planned block", isOrphaned = false)
                } else {
                    val found = blocks.firstOrNull { it.id == blockId }
                    if (found != null) {
                        val timeHint = found.scheduledTime.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""
                        PastTimeLinkResolution(origin, "Planned: ${found.title}$timeHint", isOrphaned = false)
                    } else {
                        PastTimeLinkResolution(origin, "Original item removed", isOrphaned = true)
                    }
                }
            }
            "existing_task" -> {
                val taskId = log.linkedTaskId
                if (taskId.isNullOrBlank()) {
                    PastTimeLinkResolution(origin, "Existing task", isOrphaned = false)
                } else {
                    val foundTask = tasks.firstOrNull { it.id == taskId }
                    val foundBlock = blocks.firstOrNull { it.id == taskId }
                    val foundNode = nodes.firstOrNull { it.id == taskId }
                    val label = foundTask?.title ?: foundBlock?.title ?: foundNode?.n
                    if (!label.isNullOrBlank()) {
                        PastTimeLinkResolution(origin, "Task: $label", isOrphaned = false)
                    } else {
                        PastTimeLinkResolution(origin, "Original item removed", isOrphaned = true)
                    }
                }
            }
            else -> PastTimeLinkResolution("unscheduled", "Unscheduled", isOrphaned = false)
        }
    }

    // === COMPLETE TIME BLOCKING HELPERS: CONFLICTS, WAVE/DIAL PROJECTION, FUTURE PLANNING, BUFFER & RECOVERY ===

    data class BlockConflictReport(
        val hasOverlap: Boolean,
        val hasBufferCollision: Boolean,
        val directConflicts: List<TimeBlockTask>,
        val bufferConflicts: List<TimeBlockTask>,
        val explanation: String
    )

    data class DialArcSlice(
        val blockId: String,
        val title: String,
        val startMinuteInDay: Int, // 0..1439
        val endMinuteInDay: Int, // 1..1440
        val startAngleDeg: Float,
        val sweepAngleDeg: Float,
        val displayStateKey: String,
        val stateLabel: String,
        val timeRangeLabel: String,
        val isFlexible: Boolean,
        val isMidnightContinuation: Boolean,
        val isProtectedRecovery: Boolean,
        val categoryColorHex: String?,
        val accessibleDescription: String
    )

    data class WaveDialDayProjection(
        val selectedDate: String,
        val timeline: HierarchicalDayTimeline,
        val dialSlices: List<DialArcSlice>,
        val currentMinuteInDay: Int,
        val activeCountdownLabel: String?
    )

    fun detectBlockDraftConflicts(
        tasks: List<TimeBlockTask>,
        candidateDate: String,
        candidateStartTime: String,
        candidateDurationMinutes: Int,
        candidateBufferMinutes: Int = 0,
        excludeBlockId: String? = null
    ): BlockConflictReport {
        if (!isValidHHMM(candidateStartTime) || candidateDurationMinutes <= 0) {
            return BlockConflictReport(false, false, emptyList(), emptyList(), "")
        }
        val candStart = DateTimeUtils.parseTimeMinutes(candidateStartTime.trim())
        val candEnd = candStart + max(5, candidateDurationMinutes)
        val candBufferedEnd = candEnd + max(0, candidateBufferMinutes)

        val direct = mutableListOf<TimeBlockTask>()
        val bufferHits = mutableListOf<TimeBlockTask>()

        val prevDate = DateTimeUtils.addDays(candidateDate, -1)

        tasks.forEach { other ->
            if (other.id == excludeBlockId) return@forEach
            if (!other.inTimeline || other.isFlexible == true) return@forEach
            if (other.status in setOf("skipped", "cancelled", "retired")) return@forEach
            if (!isValidHHMM(other.scheduledTime)) return@forEach

            val otherStartRaw = DateTimeUtils.parseTimeMinutes(other.scheduledTime)
            val otherDur = getBlockDurationMinutes(other)
            val otherEndRaw = other.plannedEndTime?.takeIf { isValidHHMM(it) }?.let {
                val parsed = DateTimeUtils.parseTimeMinutes(it)
                if (parsed <= otherStartRaw) parsed + 1440 else parsed
            } ?: (otherStartRaw + otherDur)
            val otherBufferedEnd = otherEndRaw + max(0, other.bufferMinutes ?: 0)

            val intervalOnTarget: Pair<Int, Int>? = when (other.date) {
                candidateDate -> otherStartRaw to otherEndRaw
                prevDate -> if (otherEndRaw > 1440) 0 to (otherEndRaw - 1440) else null
                else -> null
            }
            val bufferedIntervalOnTarget: Pair<Int, Int>? = when (other.date) {
                candidateDate -> otherStartRaw to otherBufferedEnd
                prevDate -> if (otherBufferedEnd > 1440) 0 to (otherBufferedEnd - 1440) else null
                else -> null
            }

            if (intervalOnTarget != null) {
                val (os, oe) = intervalOnTarget
                if (candStart < oe && candEnd > os) {
                    direct += other
                    return@forEach
                }
            }
            if (bufferedIntervalOnTarget != null) {
                val (bs, be) = bufferedIntervalOnTarget
                if (candStart < be && candBufferedEnd > bs) {
                    bufferHits += other
                }
            }
        }

        val parts = mutableListOf<String>()
        if (direct.isNotEmpty()) {
            val desc = direct.joinToString(", ") { "${it.title} (${it.scheduledTime})" }
            parts += "Overlaps $desc"
        }
        if (bufferHits.isNotEmpty()) {
            val desc = bufferHits.joinToString(", ") { "${it.title} (${it.scheduledTime})" }
            parts += "Touches transition buffer near $desc"
        }
        return BlockConflictReport(
            hasOverlap = direct.isNotEmpty(),
            hasBufferCollision = bufferHits.isNotEmpty(),
            directConflicts = direct,
            bufferConflicts = bufferHits,
            explanation = parts.joinToString(" · ")
        )
    }

    /**
     * Builds the shared Wave + Radial Dial projection from the exact same authoritative block list.
     * Supports midnight-crossing blocks by splitting startMin..1440 and 0..overflow on day boundary.
     */
    fun buildWaveAndDialProjection(
        tasks: List<TimeBlockTask>,
        selectedDate: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
        lowEnergyMode: Boolean = false,
        settings: TimeBlockingSettings? = null,
        categoryMap: Map<String, CategoryTag> = emptyMap()
    ): WaveDialDayProjection {
        val timeline = buildHierarchicalDayTimeline(
            tasks = tasks,
            selectedDate = selectedDate,
            todayStr = todayStr,
            nowMinutes = nowMinutes,
            lowEnergyMode = lowEnergyMode,
            settings = settings
        )

        val dialSlices = mutableListOf<DialArcSlice>()

        fun addSlicesForEntry(
            block: TimeBlockTask,
            derived: DerivedBlockStateInfo,
            startMinInDay: Int,
            endMinUnwrapped: Int,
            isCont: Boolean
        ) {
            val safeStart = startMinInDay.coerceIn(0, 1439)
            val safeEnd = endMinUnwrapped.coerceIn(safeStart + 5, 2880)
            val colorHex = block.color?.takeIf { it.isNotBlank() } ?: categoryMap[block.category]?.hexColor
            val flex = block.isFlexible == true

            if (safeEnd <= 1440) {
                val dur = max(5, safeEnd - safeStart)
                val startDeg = -90f + (safeStart / 1440f) * 360f
                val sweepDeg = max(4f, (dur / 1440f) * 360f)
                dialSlices += DialArcSlice(
                    blockId = block.id,
                    title = block.title,
                    startMinuteInDay = safeStart,
                    endMinuteInDay = safeEnd,
                    startAngleDeg = startDeg,
                    sweepAngleDeg = sweepDeg,
                    displayStateKey = derived.displayStateKey,
                    stateLabel = derived.stateLabel,
                    timeRangeLabel = derived.timeRangeLabel,
                    isFlexible = flex,
                    isMidnightContinuation = isCont,
                    isProtectedRecovery = block.isProtectedRecovery == true || block.category == "recovery" || block.origin == "recovery",
                    categoryColorHex = colorHex,
                    accessibleDescription = "${block.title}, ${derived.stateLabel}, ${derived.timeRangeLabel}, ${derived.durationMinutes} minutes"
                )
            } else {
                // First segment: startMin..1440
                val firstDur = max(5, 1440 - safeStart)
                val firstStartDeg = -90f + (safeStart / 1440f) * 360f
                val firstSweep = max(4f, (firstDur / 1440f) * 360f)
                dialSlices += DialArcSlice(
                    blockId = block.id,
                    title = block.title,
                    startMinuteInDay = safeStart,
                    endMinuteInDay = 1440,
                    startAngleDeg = firstStartDeg,
                    sweepAngleDeg = firstSweep,
                    displayStateKey = derived.displayStateKey,
                    stateLabel = derived.stateLabel,
                    timeRangeLabel = derived.timeRangeLabel,
                    isFlexible = flex,
                    isMidnightContinuation = false,
                    isProtectedRecovery = block.isProtectedRecovery == true || block.category == "recovery" || block.origin == "recovery",
                    categoryColorHex = colorHex,
                    accessibleDescription = "${block.title} (part 1 through midnight), ${derived.timeRangeLabel}"
                )
                // Midnight overflow segment: 0..(safeEnd - 1440)
                val overflowEnd = (safeEnd - 1440).coerceIn(5, 1435)
                dialSlices += DialArcSlice(
                    blockId = block.id,
                    title = "${block.title} (after midnight)",
                    startMinuteInDay = 0,
                    endMinuteInDay = overflowEnd,
                    startAngleDeg = -90f,
                    sweepAngleDeg = max(4f, (overflowEnd / 1440f) * 360f),
                    displayStateKey = derived.displayStateKey,
                    stateLabel = derived.stateLabel,
                    timeRangeLabel = derived.timeRangeLabel,
                    isFlexible = flex,
                    isMidnightContinuation = true,
                    isProtectedRecovery = block.isProtectedRecovery == true || block.category == "recovery" || block.origin == "recovery",
                    categoryColorHex = colorHex,
                    accessibleDescription = "${block.title} (continuation past midnight), ${derived.timeRangeLabel}"
                )
            }
        }

        timeline.timelineEntries.forEach { entry ->
            addSlicesForEntry(
                block = entry.block,
                derived = entry.derived,
                startMinInDay = entry.derived.startMinute,
                endMinUnwrapped = entry.derived.endMinute,
                isCont = false
            )
        }

        // Also include previous day's midnight-crossing blocks spilling into selectedDate
        val prevDate = DateTimeUtils.addDays(selectedDate, -1)
        tasks.filter {
            it.date == prevDate &&
                it.inTimeline &&
                it.isFlexible != true &&
                it.status !in setOf("skipped", "cancelled", "retired") &&
                isValidHHMM(it.scheduledTime)
        }.forEach { prevBlock ->
            val derivedPrev = deriveCanonicalBlockState(prevBlock, todayStr, prevDate, nowMinutes)
            if (derivedPrev.endMinute > 1440) {
                val overflowEnd = (derivedPrev.endMinute - 1440).coerceIn(5, 1435)
                addSlicesForEntry(
                    block = prevBlock,
                    derived = derivedPrev,
                    startMinInDay = 0,
                    endMinUnwrapped = overflowEnd,
                    isCont = true
                )
            }
        }

        val activeCountdownLabel = timeline.focalBlock?.let { focal ->
            val elapsed = computePlannedVsElapsed(focal.block, nowMinutes, selectedDate == todayStr)
            if (focal.derived.canonicalState == CanonicalBlockState.ACTIVE) {
                "${elapsed.remainingMinutes}m left of ${elapsed.plannedMinutes}m"
            } else {
                "${focal.derived.timeRangeLabel} · ${focal.derived.durationMinutes}m"
            }
        }

        return WaveDialDayProjection(
            selectedDate = selectedDate,
            timeline = timeline,
            dialSlices = dialSlices,
            currentMinuteInDay = nowMinutes.coerceIn(0, 1439),
            activeCountdownLabel = activeCountdownLabel
        )
    }

    fun resizeTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        newDurationMinutes: Int
    ): List<TimeBlockTask> {
        val safeDur = newDurationMinutes.coerceIn(5, 480)
        return tasks.map { t ->
            if (t.id != blockId) t else {
                val hasSlot = t.inTimeline && t.isFlexible != true && isValidHHMM(t.scheduledTime)
                val nextEnd = if (hasSlot) DateTimeUtils.calculateEndTime(t.scheduledTime, safeDur) else t.plannedEndTime
                val hasRecordedActual = t.completed || t.status == "done" || t.outcome in setOf("completed", "overran", "partly_done")
                t.copy(
                    estimatedDurationMinutes = safeDur,
                    actualDurationMinutes = if (hasRecordedActual && t.actualDurationMinutes > 0) t.actualDurationMinutes else safeDur,
                    plannedEndTime = nextEnd
                )
            }
        }
    }

    fun combineAdjacentBlocks(
        tasks: List<TimeBlockTask>,
        firstBlockId: String,
        secondBlockId: String
    ): List<TimeBlockTask> {
        val first = tasks.firstOrNull { it.id == firstBlockId } ?: return tasks
        val second = tasks.firstOrNull { it.id == secondBlockId } ?: return tasks
        if (first.id == second.id) return tasks
        if (first.date != second.date) return tasks

        val ordered = listOf(first, second).sortedBy {
            DateTimeUtils.parseTimeMinutes(it.scheduledTime.ifBlank { "23:59" })
        }
        val lead = ordered[0]
        val tail = ordered[1]
        val combinedDuration = (getBlockDurationMinutes(lead) + getBlockDurationMinutes(tail)).coerceIn(5, 480)
        val combinedTitle = if (lead.title.equals(tail.title, ignoreCase = true)) {
            lead.title
        } else {
            "${lead.title} + ${tail.title}"
        }
        val combinedNotes = listOfNotNull(
            lead.notes?.takeIf { it.isNotBlank() },
            tail.notes?.takeIf { it.isNotBlank() }
        ).joinToString(" | ").takeIf { it.isNotEmpty() }
        val combinedEnd = if (lead.inTimeline && isValidHHMM(lead.scheduledTime)) {
            DateTimeUtils.calculateEndTime(lead.scheduledTime, combinedDuration)
        } else lead.plannedEndTime

        val merged = lead.copy(
            title = combinedTitle,
            estimatedDurationMinutes = combinedDuration,
            actualDurationMinutes = combinedDuration,
            plannedEndTime = combinedEnd,
            notes = combinedNotes,
            bufferMinutes = tail.bufferMinutes ?: lead.bufferMinutes
        )
        return tasks.filterNot { it.id == tail.id }.map { if (it.id == merged.id) merged else it }
    }

    private fun nextUniqueBlockId(usedIds: MutableSet<String>, baseId: String): String {
        if (usedIds.add(baseId)) return baseId
        var suffix = 1
        while (true) {
            val candidate = "${baseId}_$suffix"
            if (usedIds.add(candidate)) return candidate
            suffix++
        }
    }

    fun splitTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<TimeBlockTask> {
        val source = tasks.firstOrNull { it.id == blockId } ?: return tasks
        val totalDur = getBlockDurationMinutes(source)
        if (totalDur < 10) return tasks

        val rawHalf = totalDur / 2
        val firstDur = (((rawHalf + 2) / 5) * 5).coerceIn(5, totalDur - 5)
        val secondDur = totalDur - firstDur

        val hasExactSlot = source.inTimeline && source.isFlexible != true && isValidHHMM(source.scheduledTime)
        val firstEnd = if (hasExactSlot) DateTimeUtils.calculateEndTime(source.scheduledTime, firstDur) else source.plannedEndTime
        val secondStart = if (hasExactSlot) firstEnd.orEmpty() else source.scheduledTime
        val secondEnd = if (hasExactSlot) DateTimeUtils.calculateEndTime(secondStart, secondDur) else source.plannedEndTime
        val crossesMidnight = hasExactSlot &&
            isValidHHMM(secondStart) &&
            DateTimeUtils.parseTimeMinutes(secondStart) < DateTimeUtils.parseTimeMinutes(source.scheduledTime)
        val part2Date = if (crossesMidnight && source.date.isNotBlank()) {
            DateTimeUtils.addDays(source.date, 1)
        } else {
            source.date
        }

        val usedIds = tasks.mapTo(mutableSetOf()) { it.id }
        val splitId = nextUniqueBlockId(usedIds, "tb_${nowMs}_split_${tasks.size + 1}")
        val cleanBaseTitle = source.title.removeSuffix(" (Part 1)").trim()
        val part1 = source.copy(
            title = "$cleanBaseTitle (Part 1)",
            estimatedDurationMinutes = firstDur,
            actualDurationMinutes = firstDur,
            plannedEndTime = firstEnd,
            bufferMinutes = null
        )
        val part2 = source.copy(
            id = splitId,
            date = part2Date,
            title = "$cleanBaseTitle (Part 2)",
            estimatedDurationMinutes = secondDur,
            actualDurationMinutes = secondDur,
            scheduledTime = secondStart,
            plannedEndTime = secondEnd,
            completed = false,
            completedAt = null,
            actualStartTime = null,
            actualEndTime = null,
            status = "planned",
            outcome = null,
            checkInStatus = null,
            checkInCompletedAt = null,
            hardAlarmEnabled = false
        )
        return TimeBlockingEngine.sortTimeBlockTasksChronologically(
            tasks.map { if (it.id == source.id) part1 else it } + part2
        )
    }

    fun duplicateTimeBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        targetDate: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): List<TimeBlockTask> {
        val source = tasks.firstOrNull { it.id == blockId } ?: return tasks
        val destDate = targetDate?.takeIf { it.isNotBlank() } ?: source.date
        val usedIds = tasks.mapTo(mutableSetOf()) { it.id }
        val dupId = nextUniqueBlockId(usedIds, "tb_${nowMs}_dup_${tasks.size + 1}")
        val dup = source.copy(
            id = dupId,
            date = destDate,
            completed = false,
            completedAt = null,
            actualStartTime = null,
            actualEndTime = null,
            actualDurationMinutes = source.estimatedDurationMinutes,
            status = "planned",
            outcome = null,
            checkInStatus = null,
            checkInCompletedAt = null,
            retiredAt = null,
            adaptedFromBlockId = null
        )
        return TimeBlockingEngine.sortTimeBlockTasksChronologically(tasks + dup)
    }

    fun copyDayPlan(
        tasks: List<TimeBlockTask>,
        sourceDate: String,
        targetDate: String,
        includeCompleted: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<TimeBlockTask>, Int> {
        if (sourceDate == targetDate) return tasks to 0
        val sourceBlocks = tasks.filter {
            it.date == sourceDate &&
                it.status !in setOf("cancelled", "retired") &&
                (includeCompleted || !it.completed)
        }
        if (sourceBlocks.isEmpty()) return tasks to 0
        val existingSignatures = tasks.filter { it.date == targetDate }
            .map { "${it.title.trim().lowercase()}|${it.scheduledTime.trim()}" }
            .toMutableSet()
        val usedIds = tasks.mapTo(mutableSetOf()) { it.id }

        val additions = mutableListOf<TimeBlockTask>()
        sourceBlocks.forEachIndexed { idx, src ->
            val sig = "${src.title.trim().lowercase()}|${src.scheduledTime.trim()}"
            if (existingSignatures.add(sig)) {
                val copyId = nextUniqueBlockId(usedIds, "tb_${nowMs}_cp_${idx}")
                additions += src.copy(
                    id = copyId,
                    date = targetDate,
                    completed = false,
                    completedAt = null,
                    actualStartTime = null,
                    actualEndTime = null,
                    actualDurationMinutes = src.estimatedDurationMinutes,
                    status = "planned",
                    outcome = null,
                    checkInStatus = null,
                    checkInCompletedAt = null,
                    retiredAt = null,
                    adaptedFromBlockId = null
                )
            }
        }
        return TimeBlockingEngine.sortTimeBlockTasksChronologically(tasks + additions) to additions.size
    }

    /**
     * Records a non-destructive recovery adaptation as a new block linked to [sourceBlockId]
     * so original planned data is never silently overwritten.
     */
    fun createRecoveryAdaptationBlock(
        tasks: List<TimeBlockTask>,
        sourceBlockId: String,
        useMinimumVariant: Boolean = true,
        nowTimeStr: String = DateTimeUtils.nowTimeStr(),
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): Pair<List<TimeBlockTask>, TimeBlockTask?> {
        val source = tasks.firstOrNull { it.id == sourceBlockId } ?: return tasks to null
        val recoveryMins = if (useMinimumVariant) {
            source.minimumDurationMinutes?.coerceIn(5, 120) ?: min(15, getBlockDurationMinutes(source))
        } else {
            getBlockDurationMinutes(source)
        }
        val recoveryTitle = if (useMinimumVariant) {
            source.minimumTitle?.takeIf { it.isNotBlank() } ?: "${source.title} (Minimum step)"
        } else {
            "${source.title} (Recovery)"
        }
        val endTime = DateTimeUtils.calculateEndTime(nowTimeStr, recoveryMins)
        val usedIds = tasks.mapTo(mutableSetOf()) { it.id }
        val recId = nextUniqueBlockId(usedIds, "tb_${nowMs}_rec")
        val adapted = TimeBlockTask(
            id = recId,
            title = recoveryTitle,
            category = source.category,
            estimatedDurationMinutes = recoveryMins,
            actualDurationMinutes = recoveryMins,
            scheduledTime = nowTimeStr,
            plannedEndTime = endTime,
            actualStartTime = nowTimeStr,
            date = todayStr,
            completed = false,
            inTimeline = true,
            notes = source.notes,
            status = "inProgress",
            outcome = "recovered",
            origin = "recovery",
            activeScopeVariant = if (useMinimumVariant) "minimum" else (source.activeScopeVariant ?: "standard"),
            adaptedFromBlockId = source.id,
            linkedSystemId = source.linkedSystemId,
            reminderEnabled = false,
            hardAlarmEnabled = false
        )
        val preservedTasks = tasks.map { t ->
            if (t.id == source.id) {
                t.copy(
                    outcome = "replaced",
                    contextReason = "Adapted into recovery block '$recoveryTitle'",
                    checkInStatus = "resolved"
                )
            } else t
        }
        return TimeBlockingEngine.sortTimeBlockTasksChronologically(preservedTasks + adapted) to adapted
    }

    fun pauseOrRetirePlanBlock(
        tasks: List<TimeBlockTask>,
        blockId: String,
        action: String, // "pause" | "retire"
        reason: String? = null,
        nowIso: String = java.time.Instant.now().toString()
    ): List<TimeBlockTask> {
        val cleanReason = reason?.trim()?.takeIf { it.isNotEmpty() }
        return tasks.map { t ->
            if (t.id != blockId) t else {
                if (action == "retire") {
                    t.copy(
                        inTimeline = false,
                        scheduledTime = "",
                        plannedEndTime = null,
                        completed = false,
                        status = "retired",
                        outcome = "skipped",
                        retiredAt = nowIso,
                        pausedReason = cleanReason ?: "Plan retired intentionally",
                        contextReason = cleanReason ?: "Retired cleanly without failure",
                        checkInStatus = "resolved"
                    )
                } else {
                    t.copy(
                        inTimeline = false,
                        scheduledTime = "",
                        plannedEndTime = null,
                        completed = false,
                        status = "paused",
                        pausedReason = cleanReason ?: "Plan paused intentionally",
                        contextReason = cleanReason ?: "Paused in plan pool"
                    )
                }
            }
        }
    }
}
