package com.selfcarehero.nativeapp.domain

import java.time.Clock
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class DailyTimeMetrics(
    val totalTasks: Int,
    val scheduledTasks: Int,
    val unscheduledTasks: Int,
    val completedTasks: Int,
    val estimatedHours: Double,
    val completedHours: Double,
    val focusScore: Int,
    val categoryHours: Map<String, Int>
)

data class TaskPlannedVsActual(
    val taskId: String,
    val title: String,
    val plannedDurationMinutes: Int,
    val actualDurationMinutes: Int,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val differenceMinutes: Int,
    val differenceLabel: String,
    val differenceSummary: String,
    val outcome: String,
    val notes: String,
    val plannedStartTime: String,
    val plannedEndTime: String
)

data class TimeBlockOverlap<T>(
    val blockAId: String,
    val blockBId: String,
    val blockA: T,
    val blockB: T,
    val date: String,
    val overlapMinutes: Int
)

data class GroupedBlockProgress(
    val totalTasks: Int,
    val completedTasks: Int,
    val percent: Int,
    val percentComplete: Int
)

data class ConsecutiveBlockSegmentInput(
    val id: String? = null,
    val title: String,
    val durationMinutes: Int,
    val category: String,
    val notes: String? = null,
    val hardAlarmEnabled: Boolean = false
)

data class UnplannedOverlapResult(
    val hasConflict: Boolean,
    val hasOverlap: Boolean,
    val conflictingTasks: List<TimeBlockTask>,
    val conflictMessage: String,
    val conflictDetails: String
)

data class TimelineGap(
    val startTime: String,
    val endTime: String,
    val durationMinutes: Int,
    val gapType: String, // 'focus_window' | 'rest_gap'
    val isPast: Boolean = false
)

data class EnergyBadgeInfo(
    val level: String, // 'high' | 'medium' | 'low' | 'recovery'
    val label: String,
    val icon: String
)

data class DayWorkload(
    val date: String,
    val dayName: String,
    val totalMinutes: Int,
    val totalHours: Double,
    val completedMinutes: Int,
    val completedHours: Double,
    val taskCount: Int,
    val completedCount: Int,
    val isOverloaded: Boolean
)

data class WeekWorkloadSummary(
    val days: List<DayWorkload>,
    val totalWeekMinutes: Int,
    val totalWeekHours: Double,
    val completedWeekMinutes: Int,
    val completedWeekHours: Double,
    val overloadedDayCount: Int,
    val busiestDay: String?
)

object TimeBlockingEngine {
    val DEFAULT_CATEGORY_REGISTRY = listOf(
        CategoryTag("deep-work", "Deep Work / Goals", "bg-emerald-500/10 text-emerald-400 border-emerald-500/20", "🟢"),
        CategoryTag("admin", "Admin / Chores", "bg-slate-500/10 text-slate-400 border-slate-500/20", "🔵"),
        CategoryTag("recovery", "Active Recovery / Rest", "bg-purple-500/10 text-purple-400 border-purple-500/20", "🟣"),
        CategoryTag("personal", "Personal / Routine", "bg-amber-500/10 text-amber-400 border-amber-500/20", "🟡"),
        CategoryTag("urgent", "Urgent / High Priority", "bg-rose-500/10 text-rose-400 border-rose-500/20", "🔴"),
        CategoryTag("creative", "Creative / Passion", "bg-indigo-500/10 text-indigo-400 border-indigo-500/20", "🎨"),
        CategoryTag("fitness", "Health & Fitness", "bg-teal-500/10 text-teal-400 border-teal-500/20", "🏃"),
        CategoryTag("social", "Social & Family", "bg-pink-500/10 text-pink-400 border-pink-500/20", "👥"),
        CategoryTag("buffer", "Buffer / Transition", "bg-sky-500/10 text-sky-400 border-sky-500/20", "🛡️")
    )

    val TIMELINE_HOURLY_SLOTS = listOf(
        "06:00", "07:00", "08:00", "09:00", "10:00", "11:00",
        "12:00", "13:00", "14:00", "15:00", "16:00", "17:00",
        "18:00", "19:00", "20:00", "21:00", "22:00", "23:00"
    )

    fun createInitialSeedState(clock: Clock = Clock.systemDefaultZone()): TimeBlockingState {
        val today = DateTimeUtils.todayStr(clock)
        val baseTs = clock.millis()
        return TimeBlockingState(
            categories = DEFAULT_CATEGORY_REGISTRY,
            autoBufferEnabled = true,
            checkpointAlertsEnabled = true,
            tasks = listOf(
                TimeBlockTask(
                    id = "task_${baseTs - 10000}",
                    title = "Morning Sun Exposure & Breath Ritual",
                    category = "recovery",
                    estimatedDurationMinutes = 20,
                    actualDurationMinutes = 20,
                    scheduledTime = "07:00",
                    date = today,
                    completed = true,
                    completedAt = "${today}T07:20:00Z",
                    inTimeline = true
                ),
                TimeBlockTask(
                    id = "tb_ref_learn_programming",
                    title = "Learn programming",
                    category = "deep-work",
                    estimatedDurationMinutes = 60,
                    actualDurationMinutes = 45,
                    scheduledTime = "09:00",
                    plannedEndTime = "10:00",
                    actualStartTime = "09:00",
                    actualEndTime = "09:45",
                    date = today,
                    completed = true,
                    completedAt = "${today}T09:45:00Z",
                    inTimeline = true,
                    outcome = "completed",
                    notes = "",
                    actualNotes = ""
                ),
                TimeBlockTask(
                    id = "task_${baseTs - 7000}",
                    title = "Active Recovery & Somatic Unwind",
                    category = "buffer",
                    estimatedDurationMinutes = 15,
                    actualDurationMinutes = 15,
                    scheduledTime = "10:00",
                    date = today,
                    completed = false,
                    inTimeline = true,
                    isBuffer = true
                ),
                TimeBlockTask(
                    id = "task_${baseTs - 6000}",
                    title = "Review System Pull Requests & Roadmap Sync",
                    category = "admin",
                    estimatedDurationMinutes = 45,
                    actualDurationMinutes = 45,
                    scheduledTime = "11:00",
                    date = today,
                    completed = false,
                    inTimeline = true
                ),
                TimeBlockTask(
                    id = "task_${baseTs - 5000}",
                    title = "Aerobic Movement & Posture Reset",
                    category = "fitness",
                    estimatedDurationMinutes = 30,
                    actualDurationMinutes = 30,
                    scheduledTime = "14:00",
                    date = today,
                    completed = false,
                    inTimeline = true
                ),
                TimeBlockTask(
                    id = "task_${baseTs - 4000}",
                    title = "Brain Dump: Outline Offline Audio Synthesizer",
                    category = "creative",
                    estimatedDurationMinutes = 45,
                    actualDurationMinutes = 45,
                    scheduledTime = "",
                    date = today,
                    completed = false,
                    inTimeline = false
                ),
                TimeBlockTask(
                    id = "task_${baseTs - 3000}",
                    title = "Brain Dump: Clean Inbox & Export Progress Backup",
                    category = "admin",
                    estimatedDurationMinutes = 20,
                    actualDurationMinutes = 20,
                    scheduledTime = "",
                    date = today,
                    completed = false,
                    inTimeline = false
                ),
                TimeBlockTask(
                    id = "task_${baseTs - 2000}",
                    title = "Brain Dump: Family Call & Gratitude Journal",
                    category = "social",
                    estimatedDurationMinutes = 25,
                    actualDurationMinutes = 25,
                    scheduledTime = "",
                    date = today,
                    completed = false,
                    inTimeline = false
                )
            ),
            shutdownReports = emptyList(),
            settings = TimeBlockingSettings(startHour = 6, endHour = 23, slotInterval = 60),
            unplannedTimeLogs = emptyList(),
            daySessions = emptyMap()
        )
    }

    /**
     * Strict chronological sorting matching timeBlockingEngine.ts:
     * 1. scheduledTime minutes (default 09:00 = 540 if blank)
     * 2. plannedEndTime minutes (or start + estimatedDurationMinutes)
     * 3. orderInSeries
     * 4. deterministic id
     */
    fun sortTimeBlockTasksChronologically(tasks: List<TimeBlockTask>): List<TimeBlockTask> {
        if (tasks.size <= 1) return tasks.toList()
        return tasks.sortedWith { a, b ->
            val aStart = DateTimeUtils.parseTimeMinutes(a.scheduledTime.ifBlank { "09:00" })
            val bStart = DateTimeUtils.parseTimeMinutes(b.scheduledTime.ifBlank { "09:00" })
            if (aStart != bStart) return@sortedWith aStart.compareTo(bStart)

            val aDur = if (a.estimatedDurationMinutes > 0) a.estimatedDurationMinutes else 30
            val bDur = if (b.estimatedDurationMinutes > 0) b.estimatedDurationMinutes else 30
            val aEnd = if (!a.plannedEndTime.isNullOrBlank()) {
                val raw = DateTimeUtils.parseTimeMinutes(a.plannedEndTime)
                if (raw <= aStart) raw + 1440 else raw
            } else aStart + aDur
            val bEnd = if (!b.plannedEndTime.isNullOrBlank()) {
                val raw = DateTimeUtils.parseTimeMinutes(b.plannedEndTime)
                if (raw <= bStart) raw + 1440 else raw
            } else bStart + bDur
            if (aEnd != bEnd) return@sortedWith aEnd.compareTo(bEnd)

            val aOrder = a.orderInSeries ?: 0
            val bOrder = b.orderInSeries ?: 0
            if (aOrder != bOrder) return@sortedWith aOrder.compareTo(bOrder)

            a.id.compareTo(b.id)
        }
    }

    fun computeTaskPlannedVsActual(task: TimeBlockTask): TaskPlannedVsActual {
        val planned = task.estimatedDurationMinutes
        val actual = task.actualDurationMinutes
        val diff = actual - planned
        val diffLabel = when {
            diff < 0 -> "${abs(diff)}m under planned duration"
            diff > 0 -> "${diff}m over planned duration"
            else -> "On schedule"
        }
        val startTime = task.scheduledTime.ifBlank { "09:00" }
        val endTime = task.plannedEndTime?.takeIf { it.isNotBlank() } ?: DateTimeUtils.calculateEndTime(startTime, planned)
        val resolvedNotes = when {
            !task.actualNotes.isNullOrBlank() -> task.actualNotes.trim()
            !task.notes.isNullOrBlank() -> task.notes.trim()
            else -> "None"
        }
        return TaskPlannedVsActual(
            taskId = task.id,
            title = task.title,
            plannedDurationMinutes = planned,
            actualDurationMinutes = actual,
            plannedMinutes = planned,
            actualMinutes = actual,
            differenceMinutes = diff,
            differenceLabel = diffLabel,
            differenceSummary = diffLabel,
            outcome = task.outcome ?: if (task.completed) "completed" else "scheduled",
            notes = resolvedNotes,
            plannedStartTime = startTime,
            plannedEndTime = endTime
        )
    }

    fun computeDailyTimeMetrics(tasks: List<TimeBlockTask>, dateStr: String): DailyTimeMetrics {
        val dayTasks = tasks.filter { it.date == dateStr }
        val scheduledTasks = dayTasks.filter { it.inTimeline }
        val completedTasks = dayTasks.filter { it.completed }

        val estimatedMinutes = scheduledTasks.sumOf { it.estimatedDurationMinutes }
        val completedMinutes = completedTasks.sumOf {
            if (it.actualDurationMinutes > 0) it.actualDurationMinutes else it.estimatedDurationMinutes
        }

        val estimatedHours = ((estimatedMinutes / 60.0) * 10.0).roundToInt() / 10.0
        val completedHours = ((completedMinutes / 60.0) * 10.0).roundToInt() / 10.0
        val focusScore = if (estimatedHours > 0.0) {
            min(100, ((completedHours / estimatedHours) * 100.0).roundToInt())
        } else if (completedTasks.isNotEmpty()) {
            100
        } else {
            0
        }

        val categoryHours = mutableMapOf<String, Int>()
        dayTasks.forEach { t ->
            val mins = when {
                t.actualDurationMinutes > 0 -> t.actualDurationMinutes
                t.estimatedDurationMinutes > 0 -> t.estimatedDurationMinutes
                else -> 30
            }
            categoryHours[t.category] = (categoryHours[t.category] ?: 0) + mins
        }

        return DailyTimeMetrics(
            totalTasks = dayTasks.size,
            scheduledTasks = scheduledTasks.size,
            unscheduledTasks = dayTasks.count { !it.inTimeline },
            completedTasks = completedTasks.size,
            estimatedHours = estimatedHours,
            completedHours = completedHours,
            focusScore = focusScore,
            categoryHours = categoryHours
        )
    }

    fun detectTimeBlockOverlaps(blocks: List<ConnectedTimeBlock>): List<TimeBlockOverlap<ConnectedTimeBlock>> {
        val overlaps = mutableListOf<TimeBlockOverlap<ConnectedTimeBlock>>()
        val parsed = blocks.map { b ->
            val startM = DateTimeUtils.parseTimeMinutes(b.startTime)
            val dur = b.estimatedDurationMinutes.takeIf { it > 0 } ?: (b.durationMinutes ?: 30)
            val endM = if (b.endTime.isNotBlank()) {
                val rawEnd = DateTimeUtils.parseTimeMinutes(b.endTime)
                if (rawEnd <= startM) rawEnd + 1440 else rawEnd
            } else startM + dur
            Triple(b, startM, endM)
        }
        for (i in parsed.indices) {
            for (j in i + 1 until parsed.size) {
                val (a, aStart, aEnd) = parsed[i]
                val (b, bStart, bEnd) = parsed[j]
                if (a.date.isNotBlank() && b.date.isNotBlank() && a.date != b.date) continue
                val maxStart = max(aStart, bStart)
                val minEnd = min(aEnd, bEnd)
                if (minEnd > maxStart) {
                    overlaps.add(
                        TimeBlockOverlap(
                            blockAId = a.id,
                            blockBId = b.id,
                            blockA = a,
                            blockB = b,
                            date = a.date.ifBlank { b.date },
                            overlapMinutes = minEnd - maxStart
                        )
                    )
                }
            }
        }
        return overlaps
    }

    fun calculateGroupedBlockProgress(
        allocatedTaskIds: List<String>?,
        allTasks: List<ConnectedTask>
    ): GroupedBlockProgress {
        if (allocatedTaskIds.isNullOrEmpty()) {
            return GroupedBlockProgress(0, 0, 0, 0)
        }
        val matching = allTasks.filter { it.id in allocatedTaskIds }
        if (matching.isEmpty()) {
            return GroupedBlockProgress(allocatedTaskIds.size, 0, 0, 0)
        }
        val doneCount = matching.count { it.status == "done" }
        val percent = ((doneCount.toDouble() / matching.size.toDouble()) * 100.0).roundToInt()
        return GroupedBlockProgress(
            totalTasks = matching.size,
            completedTasks = doneCount,
            percent = percent,
            percentComplete = percent
        )
    }

    fun createConsecutiveBlockSeries(
        parentRangeId: String,
        startSlot: String,
        date: String,
        segments: List<ConsecutiveBlockSegmentInput>,
        nowMs: Long = System.currentTimeMillis()
    ): List<TimeBlockTask> {
        var currentStartMins = DateTimeUtils.parseTimeMinutes(startSlot)
        val total = segments.size
        return segments.mapIndexed { idx, seg ->
            val scheduledTime = DateTimeUtils.formatMinutesToTime(currentStartMins)
            val dur = seg.durationMinutes.coerceIn(5, 480)
            val endMinutes = currentStartMins + dur
            val plannedEndTime = DateTimeUtils.formatMinutesToTime(endMinutes)
            currentStartMins = endMinutes

            TimeBlockTask(
                id = seg.id ?: "tb_block_${nowMs}_$idx",
                title = seg.title.trim().ifBlank { "Block ${idx + 1}" },
                category = seg.category.ifBlank { "deep-work" },
                estimatedDurationMinutes = dur,
                actualDurationMinutes = dur,
                scheduledTime = scheduledTime,
                plannedEndTime = plannedEndTime,
                date = date,
                completed = false,
                inTimeline = true,
                notes = seg.notes ?: "",
                parentRangeId = parentRangeId,
                orderInSeries = idx + 1,
                seriesTotalBlocks = total,
                normalCheckInRequired = true,
                hardAlarmEnabled = seg.hardAlarmEnabled,
                checkInStatus = "pending"
            )
        }
    }

    fun recalculateConsecutiveBlockSeries(
        tasksInSeries: List<TimeBlockTask>,
        initialStartTime: String? = null
    ): List<TimeBlockTask> {
        if (tasksInSeries.isEmpty()) return emptyList()
        val sorted = tasksInSeries.sortedBy { it.orderInSeries ?: 0 }
        val baseStart = initialStartTime ?: sorted.first().scheduledTime.ifBlank { "09:00" }
        var curM = DateTimeUtils.parseTimeMinutes(baseStart)
        val total = sorted.size

        return sorted.mapIndexed { idx, task ->
            val scheduledTime = DateTimeUtils.formatMinutesToTime(curM)
            val dur = if (task.estimatedDurationMinutes > 0) task.estimatedDurationMinutes else 15
            val endMins = curM + dur
            val plannedEndTime = DateTimeUtils.formatMinutesToTime(endMins)
            curM = endMins

            task.copy(
                scheduledTime = scheduledTime,
                plannedEndTime = plannedEndTime,
                orderInSeries = idx + 1,
                seriesTotalBlocks = total
            )
        }
    }

    fun checkUnplannedTimeOverlap(
        date: String? = null,
        startTime: String,
        endTime: String? = null,
        durationMinutes: Int? = null,
        plannedTasks: List<TimeBlockTask>
    ): UnplannedOverlapResult {
        if (!TimeBlockLifecycleEngine.isValidHHMM(startTime)) {
            return UnplannedOverlapResult(
                hasConflict = false,
                hasOverlap = false,
                conflictingTasks = emptyList(),
                conflictMessage = "",
                conflictDetails = ""
            )
        }
        val uStart = DateTimeUtils.parseTimeMinutes(startTime.trim())
        val uEnd = if (!endTime.isNullOrBlank() && TimeBlockLifecycleEngine.isValidHHMM(endTime) && endTime.trim() != startTime.trim()) {
            val rawU = DateTimeUtils.parseTimeMinutes(endTime.trim())
            if (rawU <= uStart) rawU + 1440 else rawU
        } else {
            uStart + (durationMinutes ?: 60)
        }

        val prevDate = if (!date.isNullOrBlank()) DateTimeUtils.addDays(date, -1) else null
        val activeTasks = plannedTasks.filter { t ->
            t.status !in setOf("skipped", "cancelled", "retired") &&
                t.outcome != "skipped" &&
                t.scheduledTime.isNotBlank() &&
                TimeBlockLifecycleEngine.isValidHHMM(t.scheduledTime)
        }

        val conflicting = mutableListOf<TimeBlockTask>()
        for (t in activeTasks) {
            val tStart = DateTimeUtils.parseTimeMinutes(t.scheduledTime)
            val dur = if (t.estimatedDurationMinutes > 0) t.estimatedDurationMinutes else 30
            val tEnd = if (!t.plannedEndTime.isNullOrBlank() && TimeBlockLifecycleEngine.isValidHHMM(t.plannedEndTime)) {
                val rawT = DateTimeUtils.parseTimeMinutes(t.plannedEndTime)
                if (rawT <= tStart) rawT + 1440 else rawT
            } else {
                tStart + dur
            }
            val matchesDay = date.isNullOrBlank() || t.date.isBlank() || t.date == date
            val spillsFromPrevDay = prevDate != null && t.date == prevDate && tEnd > 1440
            if (matchesDay) {
                if (max(uStart, tStart) < min(uEnd, tEnd)) {
                    conflicting.add(t)
                }
            } else if (spillsFromPrevDay) {
                val spillEnd = tEnd - 1440
                if (max(uStart, 0) < min(uEnd, spillEnd)) {
                    conflicting.add(t)
                }
            }
        }

        val msg = if (conflicting.isNotEmpty()) {
            val summary = conflicting.joinToString(", ") { "\"${it.title}\" (${it.scheduledTime})" }
            "Notice: This unplanned period ($startTime–${endTime ?: "end"}) overlaps ${conflicting.size} planned block(s): $summary. Both records remain distinct and are not double-counted."
        } else ""

        return UnplannedOverlapResult(
            hasConflict = conflicting.isNotEmpty(),
            hasOverlap = conflicting.isNotEmpty(),
            conflictingTasks = conflicting,
            conflictMessage = msg,
            conflictDetails = msg
        )
    }

    fun findTimelineGaps(
        blocks: List<ConnectedTimeBlock>,
        startHour: Int = 6,
        endHour: Int = 23
    ): List<TimelineGap> {
        val dayStartMins = startHour * 60
        val dayEndMins = endHour * 60
        val sortedBlocks = blocks
            .filter { it.startTime.isNotBlank() && it.endTime.isNotBlank() }
            .map {
                val startM = DateTimeUtils.parseTimeMinutes(it.startTime)
                val rawEnd = DateTimeUtils.parseTimeMinutes(it.endTime)
                val endM = if (rawEnd <= startM) rawEnd + 1440 else rawEnd
                Triple(it, startM, endM)
            }
            .sortedBy { it.second }

        val gaps = mutableListOf<TimelineGap>()
        var cursor = dayStartMins
        for ((_, startMins, endMins) in sortedBlocks) {
            if (startMins > cursor) {
                val gapMins = startMins - cursor
                if (gapMins >= 10) {
                    gaps.add(
                        TimelineGap(
                            startTime = DateTimeUtils.formatMinutesToTime(cursor),
                            endTime = DateTimeUtils.formatMinutesToTime(startMins),
                            durationMinutes = gapMins,
                            gapType = if (gapMins <= 30) "rest_gap" else "focus_window"
                        )
                    )
                }
            }
            cursor = max(cursor, endMins)
        }
        if (cursor < dayEndMins) {
            val gapMins = dayEndMins - cursor
            if (gapMins >= 10) {
                gaps.add(
                    TimelineGap(
                        startTime = DateTimeUtils.formatMinutesToTime(cursor),
                        endTime = DateTimeUtils.formatMinutesToTime(dayEndMins),
                        durationMinutes = gapMins,
                        gapType = if (gapMins <= 30) "rest_gap" else "focus_window"
                    )
                )
            }
        }
        return gaps
    }

    fun adjustBlockDuration(
        block: ConnectedTimeBlock,
        deltaMinutes: Int,
        minMinutes: Int = 15,
        maxMinutes: Int = 360,
        nowMs: Long = System.currentTimeMillis()
    ): ConnectedTimeBlock {
        val current = block.actualDurationMinutes ?: block.estimatedDurationMinutes.takeIf { it > 0 } ?: 30
        val newDuration = (current + deltaMinutes).coerceIn(minMinutes, maxMinutes)
        val newEndTime = DateTimeUtils.calculateEndTime(block.startTime, newDuration)
        return block.copy(
            estimatedDurationMinutes = newDuration,
            actualDurationMinutes = newDuration,
            endTime = newEndTime,
            updatedAt = nowMs
        )
    }

    fun findNextFreeSlot(
        blocks: List<ConnectedTimeBlock>,
        durationMinutes: Int,
        startHour: Int = 6,
        endHour: Int = 23
    ): Pair<String, String>? {
        val gaps = findTimelineGaps(blocks, startHour, endHour)
        val matchingGap = gaps.firstOrNull { it.durationMinutes >= durationMinutes } ?: return null
        return matchingGap.startTime to DateTimeUtils.calculateEndTime(matchingGap.startTime, durationMinutes)
    }

    fun getEnergyBadge(tags: List<String> = emptyList(), category: String = ""): EnergyBadgeInfo {
        val energyTag = tags.firstOrNull { it.startsWith("energy:") }
        val explicitLevel = energyTag?.substringAfter("energy:")
        return when {
            explicitLevel == "high" || (explicitLevel == null && (category == "deep-work" || category == "workout")) ->
                EnergyBadgeInfo("high", "High Energy", "⚡")
            explicitLevel == "recovery" || (explicitLevel == null && (category == "mindfulness" || category == "recovery" || category == "buffer")) ->
                EnergyBadgeInfo("recovery", "Recovery", "🌿")
            explicitLevel == "low" || (explicitLevel == null && (category == "admin" || category == "shallow-work")) ->
                EnergyBadgeInfo("low", "Low Energy", "☕")
            else ->
                EnergyBadgeInfo("medium", "Moderate Energy", "🎯")
        }
    }

    fun autoSlotBestSkyWindow(
        tasks: List<TimeBlockTask>,
        dateStr: String,
        durationMinutes: Int,
        category: String,
        config: CircadianConfig = CircadianConfig()
    ): Pair<String, String> {
        val dur = durationMinutes.coerceIn(10, 240)
        val dayBlocks = tasks
            .filter {
                it.inTimeline &&
                    it.date == dateStr &&
                    it.scheduledTime.isNotBlank() &&
                    it.status !in setOf("skipped", "cancelled", "retired") &&
                    it.outcome != "skipped"
            }
            .map { tb ->
                val startM = DateTimeUtils.parseTimeMinutes(tb.scheduledTime)
                val endM = tb.plannedEndTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }?.let {
                    val raw = DateTimeUtils.parseTimeMinutes(it)
                    if (raw <= startM) raw + 1440 else raw
                } ?: (startM + max(15, tb.estimatedDurationMinutes))
                ConnectedTimeBlock(
                    id = tb.id,
                    date = tb.date,
                    startTime = tb.scheduledTime,
                    endTime = DateTimeUtils.formatMinutesToTime(endM),
                    estimatedDurationMinutes = tb.estimatedDurationMinutes,
                    title = tb.title,
                    category = tb.category
                )
            }
        val gaps = findTimelineGaps(dayBlocks, startHour = 6, endHour = 23)
        val desiredEnergy = when {
            category in setOf("deep-work", "creative", "urgent", "work") -> "high"
            category in setOf("recovery", "buffer", "mindfulness", "rest") -> "recovery"
            category in setOf("admin", "shallow-work") -> "low"
            else -> "medium"
        }
        val bands = CircadianSleepEngine.buildSkyHorizonBands(config)

        val candidates = mutableListOf<Triple<String, String, Int>>()
        for (gap in gaps) {
            if (gap.durationMinutes < dur) continue
            val gapStart = DateTimeUtils.parseTimeMinutes(gap.startTime)
            val gapEnd = DateTimeUtils.parseTimeMinutes(gap.endTime)
            for (band in bands) {
                val winStart = max(gapStart, band.startMinute)
                val winEnd = min(gapEnd, band.endMinute)
                if (winEnd - winStart < dur) continue
                val score = when {
                    band.recommendedEnergy == desiredEnergy -> 100
                    desiredEnergy == "high" && band.recommendedEnergy == "medium" -> 78
                    desiredEnergy == "low" && band.recommendedEnergy in setOf("low", "recovery") -> 90
                    desiredEnergy == "recovery" && band.recommendedEnergy in setOf("recovery", "low") -> 88
                    band.id == "night" && desiredEnergy == "high" -> 20
                    else -> 55
                }
                candidates.add(Triple(DateTimeUtils.formatMinutesToTime(winStart), band.shortLabel, score))
            }
        }
        val best = candidates.maxByOrNull { it.third }
        if (best != null) return best.first to best.second
        val fallback = gaps.firstOrNull { it.durationMinutes >= dur }?.startTime ?: "09:00"
        return fallback to "Next Open"
    }

    private val DAY_NAMES = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun computeWeekWorkload(tasks: List<TimeBlockTask>, weekDates: List<LocalDate>): WeekWorkloadSummary {
        val days = weekDates.map { d ->
            val dIso = DateTimeUtils.formatDateISO(d)
            val dayName = DAY_NAMES[DateTimeUtils.toJsDayOfWeek(d)]
            val dayTasks = tasks.filter { it.date == dIso && it.inTimeline }
            val totalMinutes = dayTasks.sumOf {
                when {
                    it.actualDurationMinutes > 0 -> it.actualDurationMinutes
                    it.estimatedDurationMinutes > 0 -> it.estimatedDurationMinutes
                    else -> 30
                }
            }
            val completedMinutes = dayTasks.filter { it.completed }.sumOf {
                when {
                    it.actualDurationMinutes > 0 -> it.actualDurationMinutes
                    it.estimatedDurationMinutes > 0 -> it.estimatedDurationMinutes
                    else -> 30
                }
            }
            val totalHours = ((totalMinutes / 60.0) * 10.0).roundToInt() / 10.0
            val completedHours = ((completedMinutes / 60.0) * 10.0).roundToInt() / 10.0
            DayWorkload(
                date = dIso,
                dayName = dayName,
                totalMinutes = totalMinutes,
                totalHours = totalHours,
                completedMinutes = completedMinutes,
                completedHours = completedHours,
                taskCount = dayTasks.size,
                completedCount = dayTasks.count { it.completed },
                isOverloaded = totalMinutes > 360
            )
        }
        val totalWeekMinutes = days.sumOf { it.totalMinutes }
        val completedWeekMinutes = days.sumOf { it.completedMinutes }
        val busiest = days.maxByOrNull { it.totalMinutes }?.takeIf { it.totalMinutes > 0 }
        return WeekWorkloadSummary(
            days = days,
            totalWeekMinutes = totalWeekMinutes,
            totalWeekHours = ((totalWeekMinutes / 60.0) * 10.0).roundToInt() / 10.0,
            completedWeekMinutes = completedWeekMinutes,
            completedWeekHours = ((completedWeekMinutes / 60.0) * 10.0).roundToInt() / 10.0,
            overloadedDayCount = days.count { it.isOverloaded },
            busiestDay = busiest?.let { "${it.dayName} (${it.totalHours}h)" }
        )
    }

    fun filterAgendaItems(
        tasks: List<TimeBlockTask>,
        query: String = "",
        filter: String = "all", // 'all' | 'pending' | 'completed'
        startDate: String? = null
    ): List<TimeBlockTask> {
        var items = tasks.filter { it.inTimeline && it.scheduledTime.isNotBlank() && it.date.isNotBlank() }
        if (filter == "pending") items = items.filter { !it.completed }
        else if (filter == "completed") items = items.filter { it.completed }
        if (!startDate.isNullOrBlank()) items = items.filter { it.date >= startDate }
        if (query.isNotBlank()) {
            val q = query.lowercase().trim()
            items = items.filter {
                it.title.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    (it.notes?.lowercase()?.contains(q) == true)
            }
        }
        return items.sortedWith { a, b ->
            if (a.date != b.date) a.date.compareTo(b.date)
            else DateTimeUtils.parseTimeMinutes(a.scheduledTime).compareTo(DateTimeUtils.parseTimeMinutes(b.scheduledTime))
        }
    }

    fun filterBacklogPool(
        tasks: List<TimeBlockTask>,
        query: String = "",
        category: String = "all",
        maxDurationMinutes: Int? = null
    ): List<TimeBlockTask> {
        var pool = tasks.filter { !it.inTimeline || it.scheduledTime.isBlank() }
        if (category != "all") pool = pool.filter { it.category == category }
        if (maxDurationMinutes != null && maxDurationMinutes > 0) {
            pool = pool.filter { (if (it.estimatedDurationMinutes > 0) it.estimatedDurationMinutes else 30) <= maxDurationMinutes }
        }
        if (query.isNotBlank()) {
            val q = query.lowercase().trim()
            pool = pool.filter {
                it.title.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    (it.notes?.lowercase()?.contains(q) == true)
            }
        }
        return pool
    }

    fun addCustomCategory(
        state: TimeBlockingState,
        name: String,
        icon: String = "🏷️",
        colorClass: String = "bg-amber-500/10 text-amber-400 border-amber-500/20",
        hexColor: String = "#F59E0B",
        nowMs: Long = System.currentTimeMillis()
    ): Pair<TimeBlockingState, CategoryTag> {
        val cat = CategoryTag(
            id = "custom_${nowMs}_${name.hashCode().let { abs(it) % 10000 }}",
            name = name.trim().ifBlank { "Custom Category" },
            colorClass = colorClass,
            icon = icon,
            isCustom = true,
            isArchived = false,
            hexColor = hexColor
        )
        val base = state.categories.ifEmpty { DEFAULT_CATEGORY_REGISTRY }
        val next = state.copy(categories = base + cat)
        return next to cat
    }

    fun archiveCategory(state: TimeBlockingState, categoryId: String, isArchived: Boolean = true): TimeBlockingState {
        val base = state.categories.ifEmpty { DEFAULT_CATEGORY_REGISTRY }
        return state.copy(categories = base.map { if (it.id == categoryId) it.copy(isArchived = isArchived) else it })
    }

    fun renameCategory(state: TimeBlockingState, categoryId: String, newName: String): TimeBlockingState {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return state
        val base = state.categories.ifEmpty { DEFAULT_CATEGORY_REGISTRY }
        return state.copy(categories = base.map { if (it.id == categoryId) it.copy(name = trimmed) else it })
    }

    fun syncTimeBlockingFromAppState(appState: AppState): TimeBlockingState {
        val taskMap = linkedMapOf<String, TimeBlockTask>()
        appState.timeBlocks.orEmpty().forEach { tb ->
            if (tb.id.isNotBlank()) taskMap[tb.id] = tb
        }
        appState.connectedTimeBlocks.orEmpty().forEach { block ->
            if (block.id.isNotBlank() && !taskMap.containsKey(block.id)) {
                taskMap[block.id] = RelationshipEngine.connectedTimeBlockToTimeBlockTask(block)
            }
        }
        val representedLinkedEntityIds = appState.connectedTimeBlocks.orEmpty()
            .mapNotNull { it.linkedEntityId?.takeIf(String::isNotBlank) }
            .toSet()

        appState.connectedTasks.orEmpty().forEach { task ->
            val linkedViaBlock = !task.timeBlockId.isNullOrBlank() && taskMap.containsKey(task.timeBlockId)
            val alreadyRepresented = taskMap.containsKey(task.id) || task.id in representedLinkedEntityIds
            if (!linkedViaBlock && !alreadyRepresented) {
                val linkedBlock = appState.connectedTimeBlocks.orEmpty()
                    .firstOrNull { it.id == task.timeBlockId || it.id == task.id }
                taskMap[task.id] = RelationshipEngine.connectedTaskToTimeBlockTask(task, linkedBlock)
            }
        }

        val sortedTasks = sortTimeBlockTasksChronologically(taskMap.values.toList())
        val categories = DEFAULT_CATEGORY_REGISTRY.toMutableList()
        val existingIds = categories.mapTo(mutableSetOf()) { it.id }
        appState.customCategories.orEmpty().forEach { c ->
            if (existingIds.add(c.id)) categories.add(c)
        }

        return TimeBlockingState(
            tasks = sortedTasks,
            categories = categories,
            shutdownReports = emptyList(),
            autoBufferEnabled = appState.timeBlockingAutoBufferEnabled ?: true,
            checkpointAlertsEnabled = true,
            settings = appState.timeBlockingSettings ?: TimeBlockingSettings(startHour = 6, endHour = 23, slotInterval = 60, trackingPreference = "ask_minutes"),
            unplannedTimeLogs = appState.unplannedTimeLogs.orEmpty(),
            daySessions = appState.timeBlockingDaySessions.orEmpty()
        )
    }

    fun syncTimeBlockingToAppState(
        tbState: TimeBlockingState,
        currentAppState: AppState,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val tbTasks = sortTimeBlockTasksChronologically(tbState.tasks)
        val tbById = tbTasks.associateBy { it.id }
        val existingBlocksMap = currentAppState.connectedTimeBlocks.orEmpty().associateBy { it.id }

        val updatedBlocks = tbTasks.filter { it.inTimeline }.map { tb ->
            val prev = existingBlocksMap[tb.id]
            val converted = RelationshipEngine.timeBlockTaskToConnectedTimeBlock(tb, nowMs)
            prev?.copy(
                date = converted.date,
                startTime = converted.startTime,
                endTime = converted.endTime,
                estimatedDurationMinutes = converted.estimatedDurationMinutes,
                actualDurationMinutes = converted.actualDurationMinutes,
                isCompleted = converted.outcome == "completed",
                title = converted.title,
                category = converted.category,
                outcome = converted.outcome,
                reminderEnabled = converted.reminderEnabled,
                hardAlarmEnabled = converted.hardAlarmEnabled,
                notes = converted.notes,
                updatedAt = nowMs
            ) ?: converted
        }

        val updatedTasks = currentAppState.connectedTasks.orEmpty().map { task ->
            val matchedTb = tbById[task.id] ?: task.timeBlockId?.let { tbById[it] }
            when {
                matchedTb != null -> {
                    val isDone = matchedTb.completed || matchedTb.outcome == "completed"
                    task.copy(
                        title = matchedTb.title.ifBlank { task.title },
                        status = if (isDone) "done" else "todo",
                        estimatedDurationMinutes = if (matchedTb.estimatedDurationMinutes > 0) matchedTb.estimatedDurationMinutes else task.estimatedDurationMinutes,
                        actualDurationMinutes = matchedTb.actualDurationMinutes.takeIf { it > 0 } ?: task.actualDurationMinutes,
                        scheduledDate = matchedTb.date.ifBlank { task.scheduledDate },
                        timeBlockId = if (matchedTb.inTimeline) matchedTb.id else null,
                        isBacklog = !matchedTb.inTimeline,
                        notes = matchedTb.notes ?: task.notes,
                        completedAt = if (isDone) (task.completedAt ?: nowMs) else null,
                        updatedAt = nowMs
                    )
                }
                task.timeBlockId != null -> {
                    // Preserve user task safely as backlog if its scheduled block was deleted
                    task.copy(timeBlockId = null, isBacklog = true, updatedAt = nowMs)
                }
                else -> task
            }
        }

        return currentAppState.copy(
            timeBlocks = tbTasks,
            connectedTimeBlocks = updatedBlocks,
            connectedTasks = updatedTasks,
            unplannedTimeLogs = tbState.unplannedTimeLogs,
            timeBlockingDaySessions = tbState.daySessions,
            customCategories = tbState.categories.filter { it.isCustom == true },
            timeBlockingSettings = tbState.settings,
            timeBlockingAutoBufferEnabled = tbState.autoBufferEnabled
        )
    }

    data class CalendarGridBlockLayout(
        val task: TimeBlockTask,
        val startMinutes: Int,
        val endMinutes: Int,
        val topFractionHours: Float,
        val durationHours: Float,
        val leftFraction: Float,
        val widthFraction: Float,
        val columnIndex: Int,
        val totalColumns: Int
    )

    /**
     * Exact port of GoogleCalendarTimeGrid.tsx collision cluster + greedy interval coloring layout.
     */
    fun computeGoogleCalendarGridBlocks(
        tasks: List<TimeBlockTask>,
        selectedDate: String,
        startHour: Int = 6
    ): List<CalendarGridBlockLayout> {
        data class Item(
            val task: TimeBlockTask,
            val startMins: Int,
            val endMins: Int,
            val durMins: Int
        )

        val dateBlocks = tasks
            .filter { it.inTimeline && it.scheduledTime.isNotBlank() && it.date == selectedDate }
            .map { t ->
                val startM = DateTimeUtils.parseTimeMinutes(t.scheduledTime)
                val dur = max(10, if (t.actualDurationMinutes > 0) t.actualDurationMinutes else t.estimatedDurationMinutes)
                val endM = t.plannedEndTime?.takeIf { it.isNotBlank() }?.let {
                    val rawEnd = DateTimeUtils.parseTimeMinutes(it)
                    if (rawEnd <= startM) rawEnd + 1440 else rawEnd
                } ?: (startM + dur)
                Item(task = t, startMins = startM, endMins = max(startM + 10, endM), durMins = dur)
            }
            .sortedWith(
                compareBy<Item> { it.startMins }
                    .thenBy { it.endMins }
                    .thenBy { it.task.title }
            )

        val clusters = mutableListOf<List<Item>>()
        var currentCluster = mutableListOf<Item>()
        var clusterEnd = -1
        for (b in dateBlocks) {
            if (currentCluster.isEmpty()) {
                currentCluster.add(b)
                clusterEnd = b.endMins
            } else if (b.startMins < clusterEnd) {
                currentCluster.add(b)
                clusterEnd = max(clusterEnd, b.endMins)
            } else {
                clusters.add(currentCluster)
                currentCluster = mutableListOf(b)
                clusterEnd = b.endMins
            }
        }
        if (currentCluster.isNotEmpty()) clusters.add(currentCluster)

        val minStartM = startHour * 60
        val out = mutableListOf<CalendarGridBlockLayout>()

        for (cluster in clusters) {
            val columns = mutableListOf<MutableList<Item>>()
            val assignedCols = mutableListOf<Int>()
            for (item in cluster) {
                var placed = -1
                for (cIdx in columns.indices) {
                    val last = columns[cIdx].last()
                    if (item.startMins >= last.endMins) {
                        columns[cIdx].add(item)
                        placed = cIdx
                        break
                    }
                }
                if (placed == -1) {
                    placed = columns.size
                    columns.add(mutableListOf(item))
                }
                assignedCols.add(placed)
            }
            val numCols = columns.size
            cluster.forEachIndexed { idx, item ->
                val col = assignedCols[idx]
                val widthFrac = 1f / numCols.toFloat()
                val leftFrac = col * widthFrac
                val relStartM = max(0, item.startMins - minStartM)
                out.add(
                    CalendarGridBlockLayout(
                        task = item.task,
                        startMinutes = item.startMins,
                        endMinutes = item.endMins,
                        topFractionHours = relStartM / 60f,
                        durationHours = max(10, item.durMins) / 60f,
                        leftFraction = leftFrac,
                        widthFraction = widthFrac,
                        columnIndex = col,
                        totalColumns = numCols
                    )
                )
            }
        }
        return out
    }

    data class ShutdownRolloverResult(
        val updatedTasks: List<TimeBlockTask>,
        val completedCount: Int,
        val rolledOverCount: Int,
        val focusScorePercent: Int
    )

    fun prepareDailyShutdownRollover(
        tasks: List<TimeBlockTask>,
        dateStr: String,
        rolloverToTomorrow: Boolean,
        tomorrowStr: String
    ): ShutdownRolloverResult {
        val inactiveStatuses = setOf("skipped", "cancelled", "retired")
        val dayTimeline = tasks.filter {
            it.date == dateStr &&
                it.inTimeline &&
                it.status !in inactiveStatuses &&
                it.outcome !in setOf("skipped", "cancelled", "abandoned")
        }
        val completedCount = dayTimeline.count { it.completed || it.outcome == "completed" }
        val focusScore = if (dayTimeline.isEmpty()) 100 else ((completedCount * 100.0) / dayTimeline.size).roundToInt()

        var rolled = 0
        val nextTasks = tasks.map { t ->
            val isInactive = t.status in inactiveStatuses || t.outcome in setOf("skipped", "cancelled", "abandoned")
            val isUnfinishedDayBlock = t.date == dateStr &&
                t.inTimeline &&
                !isInactive &&
                !t.completed &&
                t.outcome != "completed"
            if (rolloverToTomorrow && isUnfinishedDayBlock) {
                rolled++
                t.copy(
                    date = tomorrowStr,
                    inTimeline = false,
                    scheduledTime = "",
                    plannedEndTime = null,
                    outcome = "postponed",
                    checkInStatus = "resolved"
                )
            } else {
                t
            }
        }
        return ShutdownRolloverResult(
            updatedTasks = nextTasks,
            completedCount = completedCount,
            rolledOverCount = rolled,
            focusScorePercent = focusScore
        )
    }

    /**
     * Bidirectional idempotent sync between a day's Whole-Session Note and AppState.jr journal entries.
     */
    fun syncDayNoteToJournal(
        appState: AppState,
        sessionDate: String,
        reflectionText: String,
        moodRating: Int = 2,
        nowMs: Long = System.currentTimeMillis()
    ): AppState {
        val trimmed = reflectionText.trim()
        val entryId = "jr_tb_$sessionDate"
        val updatedSessions = appState.timeBlockingDaySessions.orEmpty().toMutableMap()
        updatedSessions[sessionDate] = TimeBlockingDaySession(
            date = sessionDate,
            wholeSessionNote = reflectionText,
            linkedJournalEntryId = if (trimmed.isEmpty()) null else entryId,
            updatedAt = nowMs.toString()
        )

        val currentJr = appState.jr.toMutableList()
        val existingIdx = currentJr.indexOfFirst { it.timeBlockingSessionDate == sessionDate || it.id == entryId }
        if (trimmed.isEmpty()) {
            if (existingIdx >= 0) currentJr.removeAt(existingIdx)
        } else if (existingIdx >= 0) {
            val prev = currentJr[existingIdx]
            currentJr[existingIdx] = prev.copy(t = trimmed, m = moodRating.coerceIn(0, 4))
        } else {
            currentJr.add(
                0,
                JournalEntry(
                    id = entryId,
                    d = sessionDate,
                    m = moodRating.coerceIn(0, 4),
                    t = trimmed,
                    g = listOf("time-blocking", "daily-note"),
                    timeBlockingSessionDate = sessionDate
                )
            )
        }

        return appState.copy(
            timeBlockingDaySessions = updatedSessions,
            jr = currentJr
        )
    }
}
