package com.selfcarehero.nativeapp.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure 5-tab calendar, month matrix, 12-month focus heatmap, no-guilt continuity streak,
 * Day Rhythm Ring, overlap detection, and smart gap scoring engine for Cairn Almanac.
 *
 * Intentionally decoupled from Android UI/Room so every rule stays fast to unit-test and
 * preserves Room schema version 5 untouched.
 */
enum class AlmanacTab(val id: String, val label: String) {
    TODAY("today", "Today"),
    WEEK("week", "Week"),
    MONTH("month", "Month"),
    INBOX("inbox", "Inbox"),
    REVIEW("review", "Review")
}

data class AlmanacDayRhythm(
    val plannedMinutes: Int,
    val focusedMinutes: Int,
    val recoveryMinutes: Int,
    val openMinutes: Int,
    val capacityMinutes: Int,
    val completedCount: Int,
    val totalCount: Int,
    val circadianFitPct: Int,
    val workloadLevel: String // "light" | "balanced" | "full" | "heavy"
)

data class AlmanacCategoryBreakdown(
    val categoryId: String,
    val plannedMinutes: Int,
    val focusedMinutes: Int,
    val sharePct: Int,
    val blockCount: Int
)

data class AlmanacMonthCell(
    val date: String,
    val dayNumber: Int,
    val inMonth: Boolean,
    val isToday: Boolean,
    val blockCount: Int,
    val completedCount: Int,
    val plannedMinutes: Int,
    val focusedMinutes: Int,
    val hasRestProtection: Boolean,
    val heatLevel: Int, // 0..4
    val previewBlocks: List<TimeBlockTask>
)

data class AlmanacHeatmapDay(
    val date: String,
    val focusedMinutes: Int,
    val plannedMinutes: Int,
    val completedCount: Int,
    val hasRestProtection: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val heatLevel: Int // 0..4
)

data class AlmanacMonthLabel(
    val weekIndex: Int,
    val label: String
)

data class AlmanacYearHeatmap(
    val weeks: List<List<AlmanacHeatmapDay>>,
    val monthLabels: List<AlmanacMonthLabel>,
    val totalFocusedMinutes: Int,
    val activeDays: Int,
    val protectedRestDays: Int,
    val currentContinuityStreak: Int,
    val bestContinuityStreak: Int
)

data class AlmanacSmartGapSuggestion(
    val blockId: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val bandLabel: String,
    val exactEnergyMatch: Boolean,
    val isTomorrow: Boolean
)

data class AlmanacLayoutBlock(
    val task: TimeBlockTask,
    val startMin: Int,
    val endMin: Int,
    val durationMin: Int,
    val columnIndex: Int,
    val totalColumns: Int,
    val hasOverlap: Boolean
)

object TimeBlockingAlmanacEngine {
    private val MONTH_NAMES = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val ISO_FMT: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun normalizeTab(raw: String?): AlmanacTab = when (raw?.trim()?.lowercase()) {
        "today", "now" -> AlmanacTab.TODAY
        "week", "plan", "timeline" -> AlmanacTab.WEEK
        "month", "year", "calendar" -> AlmanacTab.MONTH
        "inbox", "pool", "backlog" -> AlmanacTab.INBOX
        "review", "shutdown" -> AlmanacTab.REVIEW
        else -> AlmanacTab.TODAY
    }

    fun snapMinutesTo15(rawMinutes: Int, minMinutes: Int = 0, maxMinutes: Int = 1425): Int {
        val snapped = ((rawMinutes + 7) / 15) * 15
        return snapped.coerceIn(minMinutes, maxMinutes)
    }

    fun snapDurationTo15(rawMinutes: Int, minMinutes: Int = 15, maxMinutes: Int = 240): Int {
        val snapped = ((rawMinutes + 7) / 15) * 15
        return snapped.coerceIn(minMinutes, maxMinutes)
    }

    fun isRecoveryBlock(task: TimeBlockTask): Boolean {
        val cat = task.category.trim().lowercase()
        val tags = task.tags.orEmpty().map { it.trim().lowercase() }
        return cat == "rest" || cat == "recovery" || "recovery" in tags || "rest" in tags ||
            task.title.contains("recovery", ignoreCase = true) || task.title.contains("rest", ignoreCase = true)
    }

    fun energyOfBlock(task: TimeBlockTask): String {
        val explicit = TimeBlockLifecycleEngine.energyFromTags(task.tags)
        if (!explicit.isNullOrBlank()) return explicit
        return when (task.category.trim().lowercase()) {
            "deep-work", "work", "focus", "learning", "learn", "study" -> "deep"
            "rest", "recovery", "health", "body", "mind" -> "calm"
            else -> "steady"
        }
    }

    fun energyMatchesBand(desiredEnergy: String, bandRecommendedEnergy: String?): Boolean {
        val band = bandRecommendedEnergy?.trim()?.lowercase() ?: return false
        return when (desiredEnergy.trim().lowercase()) {
            "high", "deep" -> band == "high"
            "medium", "steady" -> band == "medium" || band == "high"
            "low" -> band == "low" || band == "recovery"
            "recovery", "calm" -> band == "recovery" || band == "low"
            else -> band == desiredEnergy.trim().lowercase()
        }
    }

    fun heatLevelForMinutes(focusedMinutes: Int, hasRestProtection: Boolean): Int = when {
        focusedMinutes >= 180 -> 4
        focusedMinutes >= 105 -> 3
        focusedMinutes >= 45 -> 2
        focusedMinutes > 0 || hasRestProtection -> 1
        else -> 0
    }

    fun detectOverlaps(tasks: List<TimeBlockTask>, dateStr: String): Set<String> {
        val scheduled = tasks.filter {
            it.date == dateStr && it.inTimeline && it.status != "skipped" && it.scheduledTime.isNotBlank()
        }.map { t ->
            val start = DateTimeUtils.parseTimeMinutes(t.scheduledTime)
            val dur = max(10, t.estimatedDurationMinutes)
            Triple(t.id, start, start + dur)
        }.sortedBy { it.second }

        val overlaps = mutableSetOf<String>()
        for (i in scheduled.indices) {
            for (j in i + 1 until scheduled.size) {
                if (scheduled[j].second < scheduled[i].third) {
                    overlaps.add(scheduled[i].first)
                    overlaps.add(scheduled[j].first)
                } else {
                    break
                }
            }
        }
        return overlaps
    }

    fun canonicalCategoryKey(categoryId: String): String = when (categoryId.trim().lowercase()) {
        "deep-work", "work", "focus" -> "deep-work"
        "learning", "learn", "study" -> "learning"
        "health", "body", "fitness" -> "health"
        "relationships", "people", "care" -> "relationships"
        "rest", "recovery" -> "rest"
        else -> "systems"
    }

    fun dayChapterForMinute(minuteOfDay: Int): String = when {
        minuteOfDay < 720 -> "Morning"
        minuteOfDay < 1080 -> "Afternoon"
        else -> "Evening"
    }

    fun layoutOverlappingBlocks(
        tasks: List<TimeBlockTask>,
        dateStr: String
    ): List<AlmanacLayoutBlock> {
        data class Item(val task: TimeBlockTask, val startMin: Int, val endMin: Int, val durationMin: Int)

        val scheduled = tasks.filter {
            it.date == dateStr && it.inTimeline && it.status != "skipped" && it.scheduledTime.isNotBlank()
        }.map { t ->
            val start = DateTimeUtils.parseTimeMinutes(t.scheduledTime)
            val dur = max(15, t.estimatedDurationMinutes)
            Item(t, start, start + dur, dur)
        }.sortedWith(compareBy<Item> { it.startMin }.thenByDescending { it.durationMin }.thenBy { it.task.id })

        if (scheduled.isEmpty()) return emptyList()

        val clusters = mutableListOf<MutableList<Item>>()
        var current = mutableListOf<Item>()
        var clusterEnd = -1
        for (item in scheduled) {
            if (current.isEmpty() || item.startMin < clusterEnd) {
                current.add(item)
                clusterEnd = max(clusterEnd, item.endMin)
            } else {
                clusters.add(current)
                current = mutableListOf(item)
                clusterEnd = item.endMin
            }
        }
        if (current.isNotEmpty()) clusters.add(current)

        val output = mutableListOf<AlmanacLayoutBlock>()
        for (cluster in clusters) {
            val columnEnds = mutableListOf<Int>()
            val assigned = mutableListOf<Pair<Item, Int>>()
            for (item in cluster) {
                var col = columnEnds.indexOfFirst { it <= item.startMin }
                if (col == -1) {
                    col = columnEnds.size
                    columnEnds.add(item.endMin)
                } else {
                    columnEnds[col] = item.endMin
                }
                assigned.add(item to col)
            }
            val totalColumns = max(1, columnEnds.size)
            val hasOverlap = totalColumns > 1
            for ((item, col) in assigned) {
                output.add(
                    AlmanacLayoutBlock(
                        task = item.task,
                        startMin = item.startMin,
                        endMin = item.endMin,
                        durationMin = item.durationMin,
                        columnIndex = col,
                        totalColumns = totalColumns,
                        hasOverlap = hasOverlap
                    )
                )
            }
        }
        return output
    }

    fun computeDayRhythm(
        tasks: List<TimeBlockTask>,
        dateStr: String,
        settings: TimeBlockingSettings,
        circadianConfig: CircadianConfig
    ): AlmanacDayRhythm {
        val capacityMinutes = max(120, (settings.endHour - settings.startHour) * 60)
        val dayTasks = tasks.filter { it.date == dateStr && it.inTimeline && it.status != "skipped" }
        val plannedMinutes = dayTasks.sumOf { max(0, it.estimatedDurationMinutes) }
        val completed = dayTasks.filter { it.completed }
        val focusedMinutes = completed.sumOf {
            max(0, if (it.actualDurationMinutes > 0) it.actualDurationMinutes else it.estimatedDurationMinutes)
        }
        val recoveryMinutes = dayTasks.filter { isRecoveryBlock(it) }.sumOf { max(0, it.estimatedDurationMinutes) }
        val openMinutes = max(0, capacityMinutes - plannedMinutes)
        val loadRatio = plannedMinutes.toDouble() / max(240.0, capacityMinutes * 0.65)
        val workloadLevel = when {
            plannedMinutes == 0 -> "light"
            loadRatio > 1.05 -> "heavy"
            loadRatio > 0.78 -> "full"
            loadRatio > 0.35 -> "balanced"
            else -> "light"
        }
        val fitPct = CircadianSleepEngine.computeCircadianFitPercent(dayTasks, circadianConfig)
        return AlmanacDayRhythm(
            plannedMinutes = plannedMinutes,
            focusedMinutes = focusedMinutes,
            recoveryMinutes = recoveryMinutes,
            openMinutes = openMinutes,
            capacityMinutes = capacityMinutes,
            completedCount = completed.size,
            totalCount = dayTasks.size,
            circadianFitPct = fitPct,
            workloadLevel = workloadLevel
        )
    }

    fun computeCategoryBreakdown(
        tasks: List<TimeBlockTask>,
        dateStr: String
    ): List<AlmanacCategoryBreakdown> {
        val dayTasks = tasks.filter { it.date == dateStr && it.inTimeline && it.status != "skipped" }
        val totalPlanned = dayTasks.sumOf { max(0, it.estimatedDurationMinutes) }
        return dayTasks.groupBy { it.category.ifBlank { "systems" } }
            .map { (cat, list) ->
                val planned = list.sumOf { max(0, it.estimatedDurationMinutes) }
                val focused = list.filter { it.completed }.sumOf {
                    max(0, if (it.actualDurationMinutes > 0) it.actualDurationMinutes else it.estimatedDurationMinutes)
                }
                val share = if (totalPlanned > 0) ((planned * 100f) / totalPlanned).roundToInt() else 0
                AlmanacCategoryBreakdown(
                    categoryId = cat,
                    plannedMinutes = planned,
                    focusedMinutes = focused,
                    sharePct = share,
                    blockCount = list.size
                )
            }
            .sortedByDescending { it.plannedMinutes }
    }

    fun buildMonthCalendarMatrix(
        tasks: List<TimeBlockTask>,
        anchorDateStr: String,
        todayStr: String,
        unplannedLogs: List<UnplannedTimeLog> = emptyList(),
        weekStartMonday: Boolean = true
    ): List<AlmanacMonthCell> {
        val anchor = runCatching { LocalDate.parse(anchorDateStr, ISO_FMT) }
            .getOrElse { LocalDate.parse(todayStr, ISO_FMT) }
        val firstOfMonth = anchor.withDayOfMonth(1)
        val startDow = if (weekStartMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val gridStart = firstOfMonth.with(TemporalAdjusters.previousOrSame(startDow))

        val tasksByDate = tasks
            .filter { it.inTimeline && it.status != "skipped" }
            .groupBy { it.date }
        val logsByDate = unplannedLogs.groupBy { it.date }

        return (0 until 42).map { offset ->
            val dt = gridStart.plusDays(offset.toLong())
            val iso = dt.format(ISO_FMT)
            val list = tasksByDate[iso].orEmpty().sortedBy { DateTimeUtils.parseTimeMinutes(it.scheduledTime) }
            val logs = logsByDate[iso].orEmpty()
            val completed = list.filter { it.completed }
            val planned = list.sumOf { max(0, it.estimatedDurationMinutes) }
            val logFocused = logs.filter { it.outcome == "productive" }.sumOf { max(0, it.durationMinutes) }
            val focused = completed.sumOf {
                max(0, if (it.actualDurationMinutes > 0) it.actualDurationMinutes else it.estimatedDurationMinutes)
            } + logFocused
            val hasRest = list.any { isRecoveryBlock(it) && (it.completed || iso <= todayStr) } ||
                logs.any { it.outcome == "recovery" }

            AlmanacMonthCell(
                date = iso,
                dayNumber = dt.dayOfMonth,
                inMonth = dt.monthValue == anchor.monthValue && dt.year == anchor.year,
                isToday = iso == todayStr,
                blockCount = list.size,
                completedCount = completed.size,
                plannedMinutes = planned,
                focusedMinutes = focused,
                hasRestProtection = hasRest,
                heatLevel = heatLevelForMinutes(focused, hasRest),
                previewBlocks = list.take(3)
            )
        }
    }

    fun buildYearHeatmap(
        tasks: List<TimeBlockTask>,
        todayStr: String,
        unplannedLogs: List<UnplannedTimeLog> = emptyList(),
        numWeeks: Int = 26
    ): AlmanacYearHeatmap {
        val safeWeeks = numWeeks.coerceIn(12, 52)
        val today = runCatching { LocalDate.parse(todayStr, ISO_FMT) }.getOrElse { LocalDate.now() }
        val endSunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
        val startMonday = endSunday.minusDays((safeWeeks * 7L) - 1L)

        val focusedByDate = mutableMapOf<String, Int>()
        val plannedByDate = mutableMapOf<String, Int>()
        val completedByDate = mutableMapOf<String, Int>()
        val restDays = mutableSetOf<String>()

        for (t in tasks) {
            if (!t.inTimeline || t.status == "skipped") continue
            val est = max(0, t.estimatedDurationMinutes)
            plannedByDate[t.date] = (plannedByDate[t.date] ?: 0) + est
            if (t.completed) {
                val done = max(0, if (t.actualDurationMinutes > 0) t.actualDurationMinutes else est)
                focusedByDate[t.date] = (focusedByDate[t.date] ?: 0) + done
                completedByDate[t.date] = (completedByDate[t.date] ?: 0) + 1
                if (isRecoveryBlock(t)) restDays.add(t.date)
            } else if (isRecoveryBlock(t) && t.date <= todayStr) {
                restDays.add(t.date)
            }
        }
        for (log in unplannedLogs) {
            if (log.outcome == "productive") {
                focusedByDate[log.date] = (focusedByDate[log.date] ?: 0) + max(0, log.durationMinutes)
            } else if (log.outcome == "recovery") {
                restDays.add(log.date)
            }
        }

        val weeks = mutableListOf<List<AlmanacHeatmapDay>>()
        val monthLabels = mutableListOf<AlmanacMonthLabel>()
        var prevMonth = -1
        var totalFocused = 0
        var activeDays = 0
        var protectedRestDays = 0
        var run = 0
        var bestStreak = 0
        val continuityFlags = mutableListOf<Boolean>()

        for (w in 0 until safeWeeks) {
            val col = mutableListOf<AlmanacHeatmapDay>()
            for (d in 0 until 7) {
                val dt = startMonday.plusDays(w * 7L + d)
                val iso = dt.format(ISO_FMT)
                if (d == 0 && dt.monthValue != prevMonth) {
                    monthLabels.add(AlmanacMonthLabel(w, MONTH_NAMES.getOrElse(dt.monthValue - 1) { "" }))
                    prevMonth = dt.monthValue
                }
                val isFuture = dt.isAfter(today)
                val focused = if (isFuture) 0 else (focusedByDate[iso] ?: 0)
                val planned = plannedByDate[iso] ?: 0
                val completedCount = completedByDate[iso] ?: 0
                val hasRest = !isFuture && iso in restDays
                val counts = !isFuture && (focused > 0 || hasRest)

                if (!isFuture) {
                    totalFocused += focused
                    if (focused > 0) activeDays += 1
                    else if (hasRest) protectedRestDays += 1
                    continuityFlags.add(counts)
                    if (counts) {
                        run += 1
                        if (run > bestStreak) bestStreak = run
                    } else {
                        run = 0
                    }
                }
                col.add(
                    AlmanacHeatmapDay(
                        date = iso,
                        focusedMinutes = focused,
                        plannedMinutes = planned,
                        completedCount = completedCount,
                        hasRestProtection = hasRest,
                        isToday = iso == todayStr,
                        isFuture = isFuture,
                        heatLevel = if (isFuture) 0 else heatLevelForMinutes(focused, hasRest)
                    )
                )
            }
            weeks.add(col)
        }

        // No-guilt streak walks backwards from today (leaves today open if still in progress)
        var currentStreak = 0
        for (i in continuityFlags.indices.reversed()) {
            if (continuityFlags[i]) {
                currentStreak += 1
            } else if (i == continuityFlags.lastIndex) {
                continue
            } else {
                break
            }
        }

        return AlmanacYearHeatmap(
            weeks = weeks,
            monthLabels = monthLabels,
            totalFocusedMinutes = totalFocused,
            activeDays = activeDays,
            protectedRestDays = protectedRestDays,
            currentContinuityStreak = currentStreak,
            bestContinuityStreak = bestStreak
        )
    }

    fun suggestBestGapForTask(
        task: TimeBlockTask,
        allTasks: List<TimeBlockTask>,
        todayStr: String,
        settings: TimeBlockingSettings,
        circadianConfig: CircadianConfig,
        nowMinutes: Int
    ): AlmanacSmartGapSuggestion {
        val dur = max(15, task.estimatedDurationMinutes)
        val desiredEnergy = energyOfBlock(task)
        val tomorrowStr = runCatching { LocalDate.parse(todayStr, ISO_FMT).plusDays(1).format(ISO_FMT) }
            .getOrDefault(todayStr)

        fun searchDay(dateStr: String, minStartMin: Int): AlmanacSmartGapSuggestion? {
            val dayStart = max(minStartMin, settings.startHour * 60)
            val dayEnd = max(dayStart + dur, settings.endHour * 60)
            val busy = allTasks.filter {
                it.date == dateStr && it.inTimeline && it.status != "skipped" && it.scheduledTime.isNotBlank()
            }.map { t ->
                val s = DateTimeUtils.parseTimeMinutes(t.scheduledTime)
                s to (s + max(15, t.estimatedDurationMinutes))
            }.sortedBy { it.first }

            var cursor = snapMinutesTo15(dayStart, settings.startHour * 60, dayEnd)
            val bands = CircadianSleepEngine.buildSkyHorizonBands(circadianConfig)
            val candidates = mutableListOf<Triple<Int, String, Boolean>>()

            for ((s, e) in busy) {
                if (s - cursor >= dur) {
                    val band = bands.firstOrNull { cursor >= it.startMinute && cursor < it.endMinute }
                    val matches = energyMatchesBand(desiredEnergy, band?.recommendedEnergy)
                    candidates.add(Triple(cursor, band?.shortLabel ?: "Open slot", matches))
                }
                cursor = max(cursor, snapMinutesTo15(e, settings.startHour * 60, dayEnd))
            }
            if (dayEnd - cursor >= dur) {
                val band = bands.firstOrNull { cursor >= it.startMinute && cursor < it.endMinute }
                val matches = energyMatchesBand(desiredEnergy, band?.recommendedEnergy)
                candidates.add(Triple(cursor, band?.shortLabel ?: "Open slot", matches))
            }
            val chosen = candidates.firstOrNull { it.third } ?: candidates.firstOrNull() ?: return null
            val startStr = TimeBlockLifecycleEngine.formatMinutesToHHMM(chosen.first)
            val endStr = TimeBlockLifecycleEngine.formatMinutesToHHMM(min(1439, chosen.first + dur))
            return AlmanacSmartGapSuggestion(
                blockId = task.id,
                date = dateStr,
                startTime = startStr,
                endTime = endStr,
                bandLabel = chosen.second,
                exactEnergyMatch = chosen.third,
                isTomorrow = dateStr == tomorrowStr
            )
        }

        return searchDay(todayStr, nowMinutes)
            ?: searchDay(tomorrowStr, settings.startHour * 60)
            ?: AlmanacSmartGapSuggestion(
                blockId = task.id,
                date = tomorrowStr,
                startTime = "09:00",
                endTime = TimeBlockLifecycleEngine.formatMinutesToHHMM(540 + dur),
                bandLabel = "Morning slot",
                exactEnergyMatch = false,
                isTomorrow = true
            )
    }

    fun formatHoursMins(totalMinutes: Int): String {
        val safe = max(0, totalMinutes)
        val h = safe / 60
        val m = safe % 60
        return when {
            h == 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }

    fun formatWeekDates(anchorDateStr: String, weekStartMonday: Boolean = true): List<LocalDate> {
        val anchor = runCatching { LocalDate.parse(anchorDateStr, ISO_FMT) }.getOrElse { LocalDate.now() }
        val startDow = if (weekStartMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val monday = anchor.with(TemporalAdjusters.previousOrSame(startDow))
        return (0 until 7).map { monday.plusDays(it.toLong()) }
    }
}
