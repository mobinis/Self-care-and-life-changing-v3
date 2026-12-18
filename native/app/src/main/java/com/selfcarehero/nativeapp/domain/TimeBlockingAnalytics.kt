package com.selfcarehero.nativeapp.domain

import java.time.Clock
import java.time.DayOfWeek
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CategoryBreakdownItem(
    val categoryId: String,
    val name: String,
    val color: String,
    val icon: String,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val unplannedMinutes: Int,
    val totalSpentMinutes: Int,
    val sharePercent: Int
)

data class BlockVarianceRow(
    val id: String,
    val title: String,
    val category: String,
    val scheduledTime: String,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val varianceMinutes: Int,
    val outcome: String,
    val isCompleted: Boolean
)

data class DayTimeSpentOverview(
    val date: String,
    val plannedMinutes: Int,
    val actualPlannedMinutes: Int,
    val unplannedMinutesRaw: Int,
    val unplannedMinutesDeduplicated: Int,
    val totalMinutesSpent: Int,
    val completedBlocksCount: Int,
    val totalScheduledBlocks: Int,
    val varianceMinutes: Int,
    val categoryBreakdown: List<CategoryBreakdownItem>,
    val blockVariances: List<BlockVarianceRow>
)

data class AllocationSegment(
    val id: String,
    val label: String,
    val color: String,
    val minutes: Int,
    val startMinutes: Int,
    val endMinutes: Int,
    val startTime: String,
    val endTime: String,
    val percentOfDay: Float,
    val kind: String // 'planned' | 'unplanned' | 'free' | 'sleep'
)

data class DayBarSeriesEntry(
    val date: String,
    val dayShort: String,
    val plannedMinutes: Int,
    val actualCompletedMinutes: Int,
    val unplannedMinutes: Int,
    val totalMinutesSpent: Int
)

data class HeatmapDayCell(
    val date: String,
    val totalMinutesSpent: Int,
    val plannedMinutes: Int,
    val level: Int // 0..4
)

data class WeeklyTimeOverview(
    val startDate: String,
    val endDate: String,
    val weekDays: List<DayBarSeriesEntry>,
    val heatmapDays: List<HeatmapDayCell>,
    val categoryBreakdown: List<CategoryBreakdownItem>,
    val totalMinutesSpent: Int,
    val avgMinutesPerDay: Int,
    val mostFocusedDay: String?
)

data class CrossAppBlockIdea(
    val id: String,
    val source: String, // 'becoming' | 'journal' | 'book' | 'video' | 'goal'
    val title: String,
    val subtitle: String,
    val suggestedCategory: String,
    val suggestedMinutes: Int,
    val icon: String,
    val linkedEntityType: String? = null,
    val linkedEntityId: String? = null
)

data class CognitiveLoadAssessment(
    val totalMinutes: Int,
    val deepWorkMinutes: Int,
    val bufferMinutes: Int,
    val bufferPercent: Int,
    val ericssonCeilingExceeded: Boolean,
    val lowBufferWarning: Boolean,
    val warnings: List<String>,
    val summary: String
)

data class OpenTransitionGap(
    val id: String,
    val startTime: String,
    val endTime: String,
    val durationMinutes: Int
)

data class TimeBlockAgendaViewModel(
    val selectedDate: String,
    val focusNow: TimeBlockTask?,
    val upNext: TimeBlockTask?,
    val checkInNeeded: List<TimeBlockTask>,
    val lateBlocks: List<TimeBlockTask>,
    val remainingScheduled: List<TimeBlockTask>,
    val completedBlocks: List<TimeBlockTask>,
    val backlogBlocks: List<TimeBlockTask>,
    val openTransitionGaps: List<OpenTransitionGap>,
    val unplannedLogs: List<UnplannedTimeLog>
)

enum class MissedBlockAction(val id: String) {
    LATER("later"),
    TOMORROW("tomorrow"),
    RECOVER("recover"),
    SKIP("skip"),
    PAUSE("pause");

    companion object {
        fun fromId(id: String): MissedBlockAction = entries.firstOrNull { it.id == id } ?: LATER
    }
}

/**
 * Pure analytics, 24h allocation, cognitive load, cross-app ideas, and non-cascading missed-block engine
 * matching src/utils/timeBlockingAnalytics.ts and src/utils/betaViewModels.ts.
 */
object TimeBlockingAnalytics {

    private val CATEGORY_COLOR_MAP = mapOf(
        "deep-work" to "#3D7A5A",
        "admin" to "#64748B",
        "recovery" to "#4E6E8E",
        "personal" to "#B86A36",
        "urgent" to "#B83232",
        "creative" to "#6E5A8A",
        "fitness" to "#3D7A5A",
        "social" to "#A65252",
        "buffer" to "#7B7870"
    )

    private fun categoryColor(catId: String, categoryMap: Map<String, CategoryTag>): String {
        val hex = categoryMap[catId]?.hexColor
        if (!hex.isNullOrBlank()) return hex
        return CATEGORY_COLOR_MAP[catId] ?: "#3D7A5A"
    }

    private fun mergeIntervals(intervals: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
        if (intervals.isEmpty()) return emptyList()
        val sorted = intervals
            .map { (s, e) -> s.coerceIn(0, 1440) to e.coerceIn(0, 1440) }
            .filter { it.second > it.first }
            .sortedWith(compareBy<Pair<Int, Int>> { it.first }.thenBy { it.second })
        if (sorted.isEmpty()) return emptyList()

        val merged = mutableListOf(sorted.first())
        for (idx in 1 until sorted.size) {
            val prev = merged.last()
            val cur = sorted[idx]
            if (cur.first <= prev.second) {
                merged[merged.lastIndex] = prev.first to max(prev.second, cur.second)
            } else {
                merged.add(cur)
            }
        }
        return merged
    }

    private fun overlapMinutesBetween(aStart: Int, aEnd: Int, mergedOther: List<Pair<Int, Int>>): Int {
        var overlap = 0
        for ((bStart, bEnd) in mergedOther) {
            val s = max(aStart, bStart)
            val e = min(aEnd, bEnd)
            if (e > s) overlap += (e - s)
        }
        return overlap
    }

    fun resolveLogIntervalOrNull(log: UnplannedTimeLog): Pair<Int, Int>? {
        if (log.timePrecision == "approximate") return null
        if (!TimeBlockLifecycleEngine.isValidHHMM(log.startTime)) return null
        val s = DateTimeUtils.parseTimeMinutes(log.startTime.trim())
        val e = if (TimeBlockLifecycleEngine.isValidHHMM(log.endTime)) {
            val candidateEnd = DateTimeUtils.parseTimeMinutes(log.endTime.trim())
            if (candidateEnd > s) candidateEnd else min(1440, s + max(5, log.durationMinutes))
        } else {
            min(1440, s + max(5, log.durationMinutes))
        }
        return s to min(1440, max(s + 5, e))
    }

    fun computeDayTimeSpentOverview(
        tbState: TimeBlockingState,
        dateStr: String = DateTimeUtils.todayStr()
    ): DayTimeSpentOverview {
        val categoryMap = tbState.categories.associateBy { it.id }
        val dayTimeline = TimeBlockingEngine.sortTimeBlockTasksChronologically(
            tbState.tasks.filter { it.date == dateStr && it.inTimeline }
        )
        val dayUnplanned = tbState.unplannedTimeLogs.filter { it.date == dateStr }

        val plannedIntervals = mutableListOf<Pair<Int, Int>>()
        var plannedTotal = 0
        var actualPlannedTotal = 0
        var completedCount = 0

        val catPlanned = mutableMapOf<String, Int>()
        val catActual = mutableMapOf<String, Int>()
        val catUnplanned = mutableMapOf<String, Int>()
        val blockRows = mutableListOf<BlockVarianceRow>()

        for (task in dayTimeline) {
            val planMins = max(5, task.estimatedDurationMinutes)
            val isDone = task.completed || task.outcome == "completed" || task.outcome == "overran"
            val actMins = if (isDone) max(1, task.actualDurationMinutes) else 0
            plannedTotal += planMins
            actualPlannedTotal += actMins
            if (isDone) completedCount++

            val cat = task.category.ifBlank { "deep-work" }
            catPlanned[cat] = (catPlanned[cat] ?: 0) + planMins
            catActual[cat] = (catActual[cat] ?: 0) + actMins

            if (isDone && task.scheduledTime.isNotBlank()) {
                val s = DateTimeUtils.parseTimeMinutes(task.scheduledTime)
                val e = s + actMins
                plannedIntervals.add(s to min(1440, e))
            }

            blockRows.add(
                BlockVarianceRow(
                    id = task.id,
                    title = task.title,
                    category = cat,
                    scheduledTime = task.scheduledTime.ifBlank { "—" },
                    plannedMinutes = planMins,
                    actualMinutes = actMins,
                    varianceMinutes = if (isDone) actMins - planMins else 0,
                    outcome = task.outcome ?: if (isDone) "completed" else (task.status ?: "scheduled"),
                    isCompleted = isDone
                )
            )
        }

        val mergedPlannedCompleted = mergeIntervals(plannedIntervals)
        var unplannedRaw = 0
        var unplannedDedup = 0

        for (log in dayUnplanned) {
            val interval = resolveLogIntervalOrNull(log)
            val rawDur = if (interval != null) {
                max(max(5, log.durationMinutes), max(0, interval.second - interval.first))
            } else {
                max(5, log.durationMinutes)
            }
            unplannedRaw += rawDur

            val overlap = if (interval != null && interval.second > interval.first) {
                overlapMinutesBetween(interval.first, interval.second, mergedPlannedCompleted)
            } else {
                0
            }
            val dedupDur = max(0, rawDur - overlap)
            unplannedDedup += dedupDur

            val cat = log.category.ifBlank { "admin" }
            catUnplanned[cat] = (catUnplanned[cat] ?: 0) + dedupDur
        }

        val totalSpent = actualPlannedTotal + unplannedDedup
        val allCatIds = (catPlanned.keys + catActual.keys + catUnplanned.keys).distinct()
        val breakdown = allCatIds.map { catId ->
            val tag = categoryMap[catId]
            val pM = catPlanned[catId] ?: 0
            val aM = catActual[catId] ?: 0
            val uM = catUnplanned[catId] ?: 0
            val spent = aM + uM
            CategoryBreakdownItem(
                categoryId = catId,
                name = tag?.name ?: catId.replace('-', ' ').replaceFirstChar { it.uppercase() },
                color = categoryColor(catId, categoryMap),
                icon = tag?.icon ?: "📌",
                plannedMinutes = pM,
                actualMinutes = aM,
                unplannedMinutes = uM,
                totalSpentMinutes = spent,
                sharePercent = if (totalSpent > 0) ((spent * 100.0) / totalSpent).roundToInt() else 0
            )
        }.sortedByDescending { it.totalSpentMinutes.takeIf { s -> s > 0 } ?: it.plannedMinutes }

        return DayTimeSpentOverview(
            date = dateStr,
            plannedMinutes = plannedTotal,
            actualPlannedMinutes = actualPlannedTotal,
            unplannedMinutesRaw = unplannedRaw,
            unplannedMinutesDeduplicated = unplannedDedup,
            totalMinutesSpent = totalSpent,
            completedBlocksCount = completedCount,
            totalScheduledBlocks = dayTimeline.size,
            varianceMinutes = actualPlannedTotal - plannedTotal,
            categoryBreakdown = breakdown,
            blockVariances = blockRows
        )
    }

    fun buildDayAllocationSegments(
        tbState: TimeBlockingState,
        dateStr: String,
        wakeTime: String = "07:00",
        bedTime: String = "23:00"
    ): List<AllocationSegment> {
        val categoryMap = tbState.categories.associateBy { it.id }
        val dayTimeline = TimeBlockingEngine.sortTimeBlockTasksChronologically(
            tbState.tasks.filter { it.date == dateStr && it.inTimeline && it.scheduledTime.isNotBlank() }
        )
        val dayUnplanned = tbState.unplannedTimeLogs.filter { it.date == dateStr }

        val wakeM = CircadianSleepEngine.parseTimeToMinutes(wakeTime).coerceIn(180, 720)
        val bedM = CircadianSleepEngine.parseTimeToMinutes(bedTime).coerceIn(wakeM + 120, 1440)

        data class RawSpan(
            val id: String,
            val label: String,
            val color: String,
            val start: Int,
            val end: Int,
            val kind: String
        )

        val busySpans = mutableListOf<RawSpan>()
        dayTimeline.forEach { t ->
            val s = DateTimeUtils.parseTimeMinutes(t.scheduledTime).coerceIn(0, 1435)
            val dur = if (t.completed && t.actualDurationMinutes > 0) t.actualDurationMinutes else max(10, t.estimatedDurationMinutes)
            val e = min(1440, s + dur)
            busySpans.add(
                RawSpan(
                    id = t.id,
                    label = t.title,
                    color = categoryColor(t.category, categoryMap),
                    start = s,
                    end = e,
                    kind = "planned"
                )
            )
        }
        dayUnplanned.forEach { u ->
            val interval = resolveLogIntervalOrNull(u) ?: return@forEach
            val s = interval.first.coerceIn(0, 1435)
            val e = interval.second.coerceIn(s + 5, 1440)
            busySpans.add(
                RawSpan(
                    id = u.id,
                    label = u.title,
                    color = categoryColor(u.category, categoryMap),
                    start = s,
                    end = e,
                    kind = "unplanned"
                )
            )
        }

        val sortedBusy = busySpans.sortedBy { it.start }
        val segments = mutableListOf<AllocationSegment>()
        var cursor = 0

        if (wakeM > 0) {
            segments.add(
                AllocationSegment(
                    id = "sleep_morning",
                    label = "Sleep / Rest",
                    color = "#64748B",
                    minutes = wakeM,
                    startMinutes = 0,
                    endMinutes = wakeM,
                    startTime = "00:00",
                    endTime = CircadianSleepEngine.formatMinutes(wakeM),
                    percentOfDay = (wakeM / 1440f) * 100f,
                    kind = "sleep"
                )
            )
            cursor = wakeM
        }

        for (span in sortedBusy) {
            val s = max(cursor, span.start)
            if (s >= span.end) continue
            if (s > cursor) {
                val freeEnd = min(s, bedM)
                if (freeEnd > cursor) {
                    val m = freeEnd - cursor
                    segments.add(
                        AllocationSegment(
                            id = "free_${cursor}_$freeEnd",
                            label = "Unstructured / Open",
                            color = "#CBD5E1",
                            minutes = m,
                            startMinutes = cursor,
                            endMinutes = freeEnd,
                            startTime = CircadianSleepEngine.formatMinutes(cursor),
                            endTime = CircadianSleepEngine.formatMinutes(freeEnd),
                            percentOfDay = (m / 1440f) * 100f,
                            kind = "free"
                        )
                    )
                }
            }
            val dur = span.end - s
            segments.add(
                AllocationSegment(
                    id = span.id,
                    label = span.label,
                    color = span.color,
                    minutes = dur,
                    startMinutes = s,
                    endMinutes = span.end,
                    startTime = CircadianSleepEngine.formatMinutes(s),
                    endTime = CircadianSleepEngine.formatMinutes(span.end),
                    percentOfDay = (dur / 1440f) * 100f,
                    kind = span.kind
                )
            )
            cursor = span.end
        }

        if (cursor < bedM) {
            val m = bedM - cursor
            segments.add(
                AllocationSegment(
                    id = "free_evening_$cursor",
                    label = "Unstructured / Open",
                    color = "#CBD5E1",
                    minutes = m,
                    startMinutes = cursor,
                    endMinutes = bedM,
                    startTime = CircadianSleepEngine.formatMinutes(cursor),
                    endTime = CircadianSleepEngine.formatMinutes(bedM),
                    percentOfDay = (m / 1440f) * 100f,
                    kind = "free"
                )
            )
            cursor = bedM
        }

        if (cursor < 1440) {
            val m = 1440 - cursor
            segments.add(
                AllocationSegment(
                    id = "sleep_night",
                    label = "Night Rest",
                    color = "#64748B",
                    minutes = m,
                    startMinutes = cursor,
                    endMinutes = 1440,
                    startTime = CircadianSleepEngine.formatMinutes(cursor),
                    endTime = "24:00",
                    percentOfDay = (m / 1440f) * 100f,
                    kind = "sleep"
                )
            )
        }

        return segments
    }

    fun computeWeeklyTimeOverview(
        tbState: TimeBlockingState,
        anchorDateStr: String
    ): WeeklyTimeOverview {
        val anchor = DateTimeUtils.parseDateISO(anchorDateStr)
        val monday = anchor.with(DayOfWeek.MONDAY)
        val weekDates = (0..6).map { monday.plusDays(it.toLong()) }

        val weekBars = mutableListOf<DayBarSeriesEntry>()
        val aggregatedCats = mutableMapOf<String, MutableList<Int>>() // [planned, actual, unplanned]
        val categoryMap = tbState.categories.associateBy { it.id }

        var totalSpent = 0
        var bestDay: String? = null
        var bestDayMins = 0

        for (d in weekDates) {
            val dIso = DateTimeUtils.formatDateISO(d)
            val dayOverview = computeDayTimeSpentOverview(tbState, dIso)
            totalSpent += dayOverview.totalMinutesSpent
            if (dayOverview.totalMinutesSpent > bestDayMins) {
                bestDayMins = dayOverview.totalMinutesSpent
                bestDay = dIso
            }
            weekBars.add(
                DayBarSeriesEntry(
                    date = dIso,
                    dayShort = d.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                    plannedMinutes = dayOverview.plannedMinutes,
                    actualCompletedMinutes = dayOverview.actualPlannedMinutes,
                    unplannedMinutes = dayOverview.unplannedMinutesDeduplicated,
                    totalMinutesSpent = dayOverview.totalMinutesSpent
                )
            )
            dayOverview.categoryBreakdown.forEach { cb ->
                val acc = aggregatedCats.getOrPut(cb.categoryId) { mutableListOf(0, 0, 0) }
                acc[0] += cb.plannedMinutes
                acc[1] += cb.actualMinutes
                acc[2] += cb.unplannedMinutes
            }
        }

        val heatmapCells = (27 downTo 0).map { offset ->
            val dIso = DateTimeUtils.formatDateISO(anchor.minusDays(offset.toLong()))
            val ov = computeDayTimeSpentOverview(tbState, dIso)
            val lvl = when {
                ov.totalMinutesSpent >= 240 -> 4
                ov.totalMinutesSpent >= 120 -> 3
                ov.totalMinutesSpent >= 45 -> 2
                ov.totalMinutesSpent > 0 -> 1
                else -> 0
            }
            HeatmapDayCell(
                date = dIso,
                totalMinutesSpent = ov.totalMinutesSpent,
                plannedMinutes = ov.plannedMinutes,
                level = lvl
            )
        }

        val weeklyCategoryBreakdown = aggregatedCats.map { (catId, counts) ->
            val tag = categoryMap[catId]
            val spent = counts[1] + counts[2]
            CategoryBreakdownItem(
                categoryId = catId,
                name = tag?.name ?: catId.replace('-', ' ').replaceFirstChar { it.uppercase() },
                color = categoryColor(catId, categoryMap),
                icon = tag?.icon ?: "📌",
                plannedMinutes = counts[0],
                actualMinutes = counts[1],
                unplannedMinutes = counts[2],
                totalSpentMinutes = spent,
                sharePercent = if (totalSpent > 0) ((spent * 100.0) / totalSpent).roundToInt() else 0
            )
        }.sortedByDescending { it.totalSpentMinutes.takeIf { s -> s > 0 } ?: it.plannedMinutes }

        return WeeklyTimeOverview(
            startDate = DateTimeUtils.formatDateISO(weekDates.first()),
            endDate = DateTimeUtils.formatDateISO(weekDates.last()),
            weekDays = weekBars,
            heatmapDays = heatmapCells,
            categoryBreakdown = weeklyCategoryBreakdown,
            totalMinutesSpent = totalSpent,
            avgMinutesPerDay = (totalSpent / 7.0).roundToInt(),
            mostFocusedDay = bestDay
        )
    }

    fun collectCrossAppBlockIdeas(appState: AppState): List<CrossAppBlockIdea> {
        val ideas = mutableListOf<CrossAppBlockIdea>()

        appState.roadmapGoals
            .filter { it.status != "completed" && it.status != "archived" && it.title.isNotBlank() }
            .take(4)
            .forEach { goal ->
                ideas.add(
                    CrossAppBlockIdea(
                        id = "idea_goal_${goal.id}",
                        source = "goal",
                        title = goal.title,
                        subtitle = "Roadmap Goal • ${goal.priority}",
                        suggestedCategory = "deep-work",
                        suggestedMinutes = goal.estimatedDurationMinutes ?: 45,
                        icon = "🗺️"
                    )
                )
            }

        appState.bookResources
            .filter { it.status == "reading" || it.status == "to-read" }
            .take(3)
            .forEach { book ->
                ideas.add(
                    CrossAppBlockIdea(
                        id = "idea_book_${book.id}",
                        source = "book",
                        title = "Read: ${book.title}",
                        subtitle = "Library Book • ${book.author ?: "Study"}",
                        suggestedCategory = "creative",
                        suggestedMinutes = 30,
                        icon = "📚"
                    )
                )
            }

        appState.videoResources
            .filter { it.title.isNotBlank() && (it.playCount ?: 0) == 0 }
            .take(3)
            .forEach { vid ->
                ideas.add(
                    CrossAppBlockIdea(
                        id = "idea_video_${vid.id}",
                        source = "video",
                        title = "Study: ${vid.title}",
                        subtitle = "Video Resource",
                        suggestedCategory = "deep-work",
                        suggestedMinutes = 30,
                        icon = "🎬"
                    )
                )
            }

        appState.jr
            .filter { it.t.isNotBlank() }
            .take(2)
            .forEach { entry ->
                val snippet = entry.t.trim().lineSequence().firstOrNull()?.take(48) ?: "Journal reflection"
                ideas.add(
                    CrossAppBlockIdea(
                        id = "idea_jr_${entry.id}",
                        source = "journal",
                        title = "Follow up: $snippet",
                        subtitle = "Journal • ${entry.d}",
                        suggestedCategory = "personal",
                        suggestedMinutes = 20,
                        icon = "📓"
                    )
                )
            }

        appState.becomingPathways.orEmpty()
            .filter { it.status == "active" }
            .take(3)
            .forEach { pathway ->
                val pr = pathway.practices.firstOrNull { !it.isArchived }
                if (pr != null) {
                    val hint = pr.minimumAction.ifBlank { pr.standardAction }.ifBlank { pathway.directionStatement }
                    ideas.add(
                        CrossAppBlockIdea(
                            id = "idea_bec_${pathway.id}_${pr.id}",
                            source = "becoming",
                            title = "${pathway.domainName}: ${pr.title}",
                            subtitle = "Becoming • ${hint.take(48)}",
                            suggestedCategory = "learning",
                            suggestedMinutes = pr.durationMinutes.coerceIn(5, 60),
                            icon = pathway.icon.ifBlank { "sparkles" },
                            linkedEntityType = "becoming",
                            linkedEntityId = pathway.id
                        )
                    )
                }
            }

        FieldbookEngine.activeGuides(appState)
            .sortedByDescending { it.pinned || it.purpose == FieldbookPurposeIds.PRACTISE }
            .take(4)
            .forEach { guide ->
                ideas.add(
                    CrossAppBlockIdea(
                        id = "idea_fb_${guide.id}",
                        source = "fieldbook",
                        title = "Use: ${guide.title}",
                        subtitle = "Fieldbook · ${FieldbookEngine.shapeMeta(guide.shape).label}",
                        suggestedCategory = if (guide.purpose == FieldbookPurposeIds.PRACTISE) "learning" else "personal",
                        suggestedMinutes = guide.estimatedMinutes.coerceIn(5, 120),
                        icon = "📖",
                        linkedEntityType = "fieldbook",
                        linkedEntityId = guide.id
                    )
                )
            }

        return ideas
    }

    /**
     * Evaluates Ericsson 270m deep-work ceiling, Kleitman 90m focus limits, and 20% slack buffer margin.
     */
    fun evaluateCognitiveLoad(
        tasks: List<TimeBlockTask>,
        dateStr: String
    ): CognitiveLoadAssessment {
        val dayTasks = tasks.filter { it.date == dateStr && it.inTimeline }
        val totalMins = dayTasks.sumOf { max(5, it.estimatedDurationMinutes) }
        val deepWorkMins = dayTasks
            .filter { it.category == "deep-work" || it.category == "urgent" }
            .sumOf { max(5, it.estimatedDurationMinutes) }
        val bufferMins = dayTasks
            .filter { it.isBuffer == true || it.category == "buffer" || it.category == "recovery" }
            .sumOf { max(5, it.estimatedDurationMinutes) }
        val bufferPct = if (totalMins > 0) ((bufferMins * 100.0) / totalMins).roundToInt() else 100

        val ericssonExceeded = deepWorkMins > 270
        val lowBuffer = dayTasks.size >= 2 && bufferPct < 20
        val warnings = mutableListOf<String>()
        if (ericssonExceeded) {
            warnings.add("Deep work exceeds ~4.5h (270m Ericsson focus ceiling) — consider moving 1 block or keeping minimum scope.")
        }
        if (lowBuffer) {
            warnings.add("Transition/recovery buffer is $bufferPct% (under 20% slack margin). Enable Auto-Buffer or add a 15m pause.")
        }
        val summary = if (warnings.isEmpty()) {
            "Sustainable pace (${deepWorkMins}m deep focus, $bufferPct% recovery buffer)."
        } else {
            warnings.first()
        }

        return CognitiveLoadAssessment(
            totalMinutes = totalMins,
            deepWorkMinutes = deepWorkMins,
            bufferMinutes = bufferMins,
            bufferPercent = bufferPct,
            ericssonCeilingExceeded = ericssonExceeded,
            lowBufferWarning = lowBuffer,
            warnings = warnings,
            summary = summary
        )
    }

    fun buildTimeBlockAgendaViewModel(
        appState: AppState,
        selectedDate: String,
        currentMinutes: Int,
        todayStr: String = DateTimeUtils.todayStr()
    ): TimeBlockAgendaViewModel {
        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(appState)
        val dayTasks = TimeBlockingEngine.sortTimeBlockTasksChronologically(
            tbState.tasks.filter { it.date == selectedDate }
        )
        val timeline = dayTasks.filter { it.inTimeline }
        val backlog = dayTasks.filter { !it.inTimeline }
        val completed = timeline.filter { it.completed || it.outcome == "completed" || it.outcome == "overran" }
        val activePending = timeline.filter {
            !it.completed && it.outcome != "completed" && it.outcome != "skipped" && it.status != "skipped"
        }

        val focusNow = if (selectedDate == todayStr) {
            activePending.firstOrNull { t ->
                val s = DateTimeUtils.parseTimeMinutes(t.scheduledTime.ifBlank { "09:00" })
                val e = s + max(10, t.estimatedDurationMinutes)
                currentMinutes in s until e
            }
        } else null

        val lateBlocks = activePending.filter { t ->
            if (t.id == focusNow?.id || t.checkInStatus == "resolved") return@filter false
            val s = DateTimeUtils.parseTimeMinutes(t.scheduledTime.ifBlank { "09:00" })
            val e = s + max(10, t.estimatedDurationMinutes)
            if (selectedDate == todayStr) currentMinutes >= e else selectedDate < todayStr
        }

        val checkInNeeded = lateBlocks.filter { it.checkInStatus != "resolved" }
        val remaining = activePending.filter { t ->
            t.id != focusNow?.id && lateBlocks.none { it.id == t.id }
        }
        val upNext = remaining.firstOrNull()

        val rawGaps = TimeBlockingEngine.findTimelineGaps(
            appState.connectedTimeBlocks.orEmpty().filter { it.date == selectedDate },
            tbState.settings.startHour,
            tbState.settings.endHour
        )
        val openTransitionGaps = rawGaps.mapIndexed { idx, g ->
            OpenTransitionGap(
                id = "gap_${idx}_${g.startTime}",
                startTime = g.startTime,
                endTime = g.endTime,
                durationMinutes = g.durationMinutes
            )
        }

        return TimeBlockAgendaViewModel(
            selectedDate = selectedDate,
            focusNow = focusNow,
            upNext = upNext,
            checkInNeeded = checkInNeeded,
            lateBlocks = lateBlocks,
            remainingScheduled = remaining,
            completedBlocks = completed,
            backlogBlocks = backlog,
            openTransitionGaps = openTransitionGaps,
            unplannedLogs = tbState.unplannedTimeLogs.filter { it.date == selectedDate }
        )
    }

    /**
     * Non-cascading recovery decision for a missed/late TimeBlockTask (does not alter other blocks or OS alarms).
     */
    fun applyMissedBlockDecision(
        tasks: List<TimeBlockTask>,
        blockId: String,
        action: MissedBlockAction,
        currentMinutes: Int,
        todayStr: String,
        clock: Clock = Clock.systemDefaultZone()
    ): List<TimeBlockTask> {
        val nextQuarterMins = (((currentMinutes + 14) / 15) * 15).coerceIn(360, 1410)
        val laterTime = DateTimeUtils.formatMinutesToTime(nextQuarterMins)
        val tomorrowStr = DateTimeUtils.addDays(todayStr, 1)

        return tasks.map { block ->
            if (block.id != blockId) {
                block
            } else {
                when (action) {
                    MissedBlockAction.LATER -> block.copy(
                        date = todayStr,
                        inTimeline = true,
                        scheduledTime = laterTime,
                        plannedEndTime = DateTimeUtils.calculateEndTime(laterTime, block.estimatedDurationMinutes),
                        status = "later",
                        outcome = "postponed",
                        checkInStatus = "resolved"
                    )
                    MissedBlockAction.TOMORROW -> block.copy(
                        date = tomorrowStr,
                        inTimeline = true,
                        plannedEndTime = block.scheduledTime.takeIf { it.isNotBlank() }?.let {
                            DateTimeUtils.calculateEndTime(it, block.estimatedDurationMinutes)
                        },
                        status = "tomorrow",
                        outcome = "postponed",
                        checkInStatus = "resolved"
                    )
                    MissedBlockAction.RECOVER -> {
                        val minDur = min(15, max(5, block.estimatedDurationMinutes))
                        block.copy(
                            date = todayStr,
                            inTimeline = true,
                            scheduledTime = laterTime,
                            estimatedDurationMinutes = minDur,
                            actualDurationMinutes = minDur,
                            plannedEndTime = DateTimeUtils.calculateEndTime(laterTime, minDur),
                            status = "scheduled",
                            outcome = "scheduled",
                            checkInStatus = null
                        )
                    }
                    MissedBlockAction.SKIP -> block.copy(
                        status = "skipped",
                        outcome = "skipped",
                        checkInStatus = "resolved",
                        completed = false
                    )
                    MissedBlockAction.PAUSE -> block.copy(
                        inTimeline = false,
                        scheduledTime = "",
                        plannedEndTime = null,
                        status = "paused",
                        outcome = "postponed",
                        checkInStatus = "resolved"
                    )
                }
            }
        }
    }

    data class EnergyPairEntry(
        val title: String,
        val before: String,
        val after: String
    )

    data class FrictionPatternItem(
        val tag: String,
        val count: Int
    )

    data class ReviewInsightsSummary(
        val date: String,
        val stateCounts: Map<String, Int>,
        val exactLogsCount: Int,
        val approximateLogsCount: Int,
        val frictionPatterns: List<FrictionPatternItem>,
        val recoveryDecisions: List<String>,
        val nextAdjustments: List<String>,
        val energyPairs: List<EnergyPairEntry>
    )

    fun formatEnergyCheckInLabel(raw: String?): String = when (raw?.trim()?.lowercase()) {
        "low" -> "Low"
        "steady" -> "Steady"
        "high" -> "High"
        "prefer_not_to_say" -> "Prefer not to say"
        else -> "Not noted"
    }

    fun computeReviewInsightsSummary(
        tasks: List<TimeBlockTask>,
        pastLogs: List<UnplannedTimeLog>,
        dateStr: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    ): ReviewInsightsSummary {
        val dayBlocks = tasks.filter { it.date == dateStr }
        val dayLogs = pastLogs.filter { it.date == dateStr }

        val counts = linkedMapOf(
            "completed" to 0,
            "partial" to 0,
            "missed" to 0,
            "paused" to 0,
            "interrupted" to 0,
            "recovered" to 0,
            "cancelled" to 0,
            "flexible" to 0,
            "retired" to 0,
            "planned" to 0
        )

        val recoveryDecisions = mutableListOf<String>()
        dayBlocks.forEach { block ->
            val derived = TimeBlockLifecycleEngine.deriveCanonicalBlockState(
                task = block,
                todayStr = todayStr,
                selectedDate = dateStr,
                nowMinutes = nowMinutes
            )
            val key = when (derived.displayStateKey) {
                "ready", "active" -> "planned"
                else -> derived.displayStateKey
            }
            counts[key] = (counts[key] ?: 0) + 1

            if (block.adaptedFromBlockId != null || block.origin == "recovery" || block.outcome == "recovered") {
                recoveryDecisions += "${block.title}: adapted (${block.estimatedDurationMinutes}m)"
            } else if (block.status == "retired") {
                recoveryDecisions += "${block.title}: retired intentionally"
            } else if (block.outcome == "replaced" && !block.contextReason.isNullOrBlank()) {
                recoveryDecisions += "${block.title}: ${block.contextReason}"
            }
        }

        var exactCount = 0
        var approxCount = 0
        val frictionTally = mutableMapOf<String, Int>()
        val adjustments = mutableListOf<String>()
        val energyPairs = mutableListOf<EnergyPairEntry>()

        dayLogs.forEach { log ->
            if (log.timePrecision == "approximate") approxCount++ else exactCount++
            when (log.outcome?.trim()?.lowercase()) {
                "partial", "partly_done" -> counts["partial"] = (counts["partial"] ?: 0) + 1
                "interrupted" -> counts["interrupted"] = (counts["interrupted"] ?: 0) + 1
                "completed", "overran" -> counts["completed"] = (counts["completed"] ?: 0) + 1
                "blocked" -> counts["paused"] = (counts["paused"] ?: 0) + 1
                "replaced" -> counts["recovered"] = (counts["recovered"] ?: 0) + 1
                "abandoned" -> counts["cancelled"] = (counts["cancelled"] ?: 0) + 1
            }
            if (log.interrupted == true && log.outcome?.trim()?.lowercase() != "interrupted") {
                counts["interrupted"] = (counts["interrupted"] ?: 0) + 1
            }
            log.frictionTags.orEmpty().forEach { tag ->
                val clean = tag.trim()
                if (clean.isNotEmpty()) {
                    frictionTally[clean] = (frictionTally[clean] ?: 0) + 1
                }
            }
            log.nextAdjustment?.trim()?.takeIf { it.isNotEmpty() }?.let { adjustments += it }
            if (!log.energyBefore.isNullOrBlank() || !log.energyAfter.isNullOrBlank()) {
                energyPairs += EnergyPairEntry(
                    title = log.title,
                    before = formatEnergyCheckInLabel(log.energyBefore),
                    after = formatEnergyCheckInLabel(log.energyAfter)
                )
            }
        }

        val frictionPatterns = frictionTally.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { FrictionPatternItem(tag = it.key, count = it.value) }

        return ReviewInsightsSummary(
            date = dateStr,
            stateCounts = counts,
            exactLogsCount = exactCount,
            approximateLogsCount = approxCount,
            frictionPatterns = frictionPatterns,
            recoveryDecisions = recoveryDecisions.distinct(),
            nextAdjustments = adjustments.distinct(),
            energyPairs = energyPairs
        )
    }
}

