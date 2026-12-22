package com.selfcarehero.nativeapp.domain

import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class HabitMoodCorrelation(
    val habitName: String,
    val habitEmoji: String,
    val avgMoodDone: Double,
    val avgMoodNotDone: Double,
    val deltaPercent: Int,
    val totalDoneDays: Int
)

data class PillarBalance(
    val learnPercent: Int,
    val buildPercent: Int,
    val bodyPercent: Int,
    val dominantPillar: String
)

data class UrgeAnalytics(
    val totalUrges: Int,
    val avgIntensity: Double,
    val delayedCount: Int,
    val successRate: Int,
    val topTriggers: List<Pair<String, Int>>,
    val avgIntensityDrop: Double,
    val surfedCount: Int,
    val topSomaticSensations: List<Pair<String, Int>>
)

data class AdvancedAnalyticsData(
    val correlations: List<HabitMoodCorrelation>,
    val pillarBalance: PillarBalance,
    val urgeAnalytics: UrgeAnalytics
)

data class WeeklyTopSkill(
    val id: String,
    val name: String,
    val emoji: String,
    val nature: String,
    val importance: String,
    val xpEarned: Int,
    val completionCount: Int,
    val activeDays: Int,
    val hybridScore: Double,
    val momentumTag: String
)

data class WeeklyInsightsData(
    val startDate: String,
    val endDate: String,
    val totalXp: Int,
    val totalCompletions: Int,
    val dailyThreeDays: Int,
    val topSkills: List<WeeklyTopSkill>,
    val moodCounts: List<Int>,
    val dominantMoodIndex: Int,
    val dominantMoodEmoji: String,
    val dominantMoodLabel: String,
    val averageMood: Double,
    val gratitudeEntries: List<GoodDeedEntry>
)

data class DailyExecutionPoint(
    val date: String,
    val dayLabel: String,
    val plannedMinutes: Int,
    val actualMinutes: Int,
    val efficiencyRatio: Int
)

data class PlannedVsActualAnalysis(
    val totalPlannedMinutes: Int,
    val totalActualMinutes: Int,
    val completionRatePercent: Int,
    val dailySeries: List<DailyExecutionPoint>,
    val averageDailyPlannedMinutes: Int,
    val averageDailyActualMinutes: Int
)

data class CategoryAllocationSlice(
    val category: String,
    val label: String,
    val color: String,
    val minutes: Int,
    val percentage: Int,
    val taskCount: Int
)

data class EnergyAllocationBreakdown(
    val tier: String,
    val label: String,
    val color: String,
    val count: Int,
    val percentage: Int,
    val totalMinutes: Int
)

data class HabitMoodTrendPoint(
    val date: String,
    val dayLabel: String,
    val habitsCompleted: Int,
    val moodRating: Int?
)

data class PeriodMetricsSnapshot(
    val focusMinutes: Int,
    val habitCompletions: Int,
    val tasksCompleted: Int,
    val avgMood: Double,
    val plannedMinutes: Int
)

data class ComparativeDeltas(
    val focusTimePercent: Int,
    val habitsPercent: Int,
    val tasksPercent: Int,
    val moodDelta: Double
)

data class ComparativeAnalyticsSummary(
    val period7d: PeriodMetricsSnapshot,
    val period30d: PeriodMetricsSnapshot,
    val deltas: ComparativeDeltas
)

data class RadialGaugeMetrics(
    val focusGoalPercent: Int,
    val habitConsistencyPercent: Int,
    val deepWorkPercent: Int,
    val energyBalancePercent: Int,
    val averageDailyFocusMinutes: Int,
    val totalActiveDays: Int
)

data class MultiAxisRadarDimension(
    val key: String,
    val label: String,
    val score: Int,
    val color: String,
    val icon: String,
    val details: String
)

data class MultiAxisRadarData(
    val dimensions: List<MultiAxisRadarDimension>,
    val dominantAxis: String,
    val overallSymmetryScore: Int
)

data class TargetProjection(
    val target: MeasurableTarget,
    val progress7: Double,
    val dailyVelocity: Double,
    val remaining: Double,
    val daysToComplete: Int,
    val projectedDateStr: String,
    val percent: Int,
    val isOnTrack: Boolean
)

data class UnifiedHeatmapDetails(
    val workouts: Int,
    val readingPages: Int,
    val digitalMins: Int,
    val impactDeeds: Int,
    val habits: Int,
    val mood: Int?
)

data class UnifiedHeatmapDay(
    val date: String,
    val count: Int,
    val intensity: Int,
    val details: UnifiedHeatmapDetails
)

data class FrictionReasonStat(
    val reason: String,
    val label: String,
    val emoji: String,
    val count: Int,
    val percentage: Int
)

data class FrictionPatternAnalysis(
    val totalLogs: Int,
    val snoozeCount: Int,
    val missCount: Int,
    val pauseCount: Int,
    val topReason: FrictionReasonStat?,
    val breakdown: List<FrictionReasonStat>,
    val peakWindow: String,
    val peakWindowLabel: String,
    val recommendation: String
)

data class ReviewDueStatus(
    val isDue: Boolean,
    val daysOverdue: Int,
    val lastReviewDate: String?,
    val periodType: String,
    val title: String,
    val message: String
)

data class DayStreakActivity(
    val date: String,
    val intensity: Int,
    val count: Int,
    val pillars: List<String>
)

data class RollingStreakRecap(
    val days: List<DayStreakActivity>,
    val currentStreak: Int,
    val bestStreak: Int,
    val activeDaysCount: Int,
    val totalDays: Int,
    val adherencePercent: Int
)

object AnalyticsAndReviewEngine {

    val FRICTION_TAG_OPTIONS = listOf(
        "#procrastination",
        "#distraction",
        "#fatigue",
        "#overwhelm",
        "#burnout",
        "#poor_sleep",
        "#schedule_clash",
        "#perfectionism",
        "#low_motivation",
        "#digital_drift"
    )

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    fun computeAnalytics(state: AppState): AdvancedAnalyticsData {
        val correlations = mutableListOf<HabitMoodCorrelation>()
        val habits = state.nodes.filter { it.p != "0" }
        val moodByDate = linkedMapOf<String, Int>()
        state.jr.forEach { moodByDate[it.d] = it.m }
        val totalMoodCount = moodByDate.size
        val totalMoodSum = moodByDate.values.sum()
        val doneDatesByHabit = HashMap<String, HashSet<String>>(habits.size * 2)
        state.ev.forEach { ev ->
            doneDatesByHabit.getOrPut(ev.n) { HashSet() }.add(ev.d)
        }

        habits.forEach { habit ->
            val doneDates = doneDatesByHabit[habit.id]
            if (doneDates.isNullOrEmpty()) return@forEach

            var sumDone = 0
            var countDone = 0
            doneDates.forEach { date ->
                val mood = moodByDate[date]
                if (mood != null) {
                    sumDone += mood
                    countDone++
                }
            }

            if (countDone > 0) {
                val sumNotDone = totalMoodSum - sumDone
                val countNotDone = totalMoodCount - countDone
                val avgDone = sumDone.toDouble() / countDone
                val avgNotDone = if (countNotDone > 0) sumNotDone.toDouble() / countNotDone else 2.0
                val deltaPercent = (((avgDone - avgNotDone) / 4.0) * 100.0).roundToInt()
                correlations.add(
                    HabitMoodCorrelation(
                        habitName = habit.n,
                        habitEmoji = habit.e,
                        avgMoodDone = round1(avgDone),
                        avgMoodNotDone = round1(avgNotDone),
                        deltaPercent = deltaPercent,
                        totalDoneDays = countDone
                    )
                )
            }
        }

        var learnCount = 0
        var buildCount = 0
        var bodyCount = 0
        val nodeById = state.nodes.associateBy { it.id }
        state.ev.forEach { ev ->
            val node = nodeById[ev.n]
            if (node != null) {
                when {
                    node.p == "learn" || node.id == "learn" -> learnCount++
                    node.p == "build" || node.id == "build" -> buildCount++
                    node.p == "body" || node.id == "body" -> bodyCount++
                }
            }
        }
        val totalPillars = (learnCount + buildCount + bodyCount).coerceAtLeast(1)
        val learnPct = ((learnCount.toDouble() / totalPillars) * 100.0).roundToInt()
        val buildPct = ((buildCount.toDouble() / totalPillars) * 100.0).roundToInt()
        val bodyPct = ((bodyCount.toDouble() / totalPillars) * 100.0).roundToInt()
        val dominantPillar = when {
            learnPct >= 50 -> "Learn"
            buildPct >= 50 -> "Build"
            bodyPct >= 50 -> "Body"
            else -> "Balanced"
        }

        val urges = state.urges
        val totalUrges = urges.size
        var totalIntensity = 0
        var totalDrop = 0
        var delayedCount = 0
        var surfedCount = 0
        val triggerMap = mutableMapOf<String, Int>()
        val sensationMap = mutableMapOf<String, Int>()

        urges.forEach { u ->
            totalIntensity += u.preIntensity
            val post = u.postIntensity ?: u.preIntensity
            totalDrop += (u.preIntensity - post)
            if (u.outcomeStatus == "SURFED" || u.outcomeStatus == "RESISTED") delayedCount++
            if (u.outcomeStatus == "SURFED") surfedCount++
            if (u.trigger.isNotBlank()) triggerMap[u.trigger] = (triggerMap[u.trigger] ?: 0) + 1
            u.somaticSensations.forEach { s -> sensationMap[s] = (sensationMap[s] ?: 0) + 1 }
        }

        val avgIntensity = if (totalUrges > 0) round1(totalIntensity.toDouble() / totalUrges) else 0.0
        val avgDrop = if (totalUrges > 0) round1(totalDrop.toDouble() / totalUrges) else 0.0
        val successRate = if (totalUrges > 0) ((delayedCount.toDouble() / totalUrges) * 100.0).roundToInt() else 100

        return AdvancedAnalyticsData(
            correlations = correlations,
            pillarBalance = PillarBalance(learnPct, buildPct, bodyPct, dominantPillar),
            urgeAnalytics = UrgeAnalytics(
                totalUrges = totalUrges,
                avgIntensity = avgIntensity,
                delayedCount = delayedCount,
                successRate = successRate,
                topTriggers = triggerMap.entries.sortedByDescending { it.value }.take(4).map { it.key to it.value },
                avgIntensityDrop = avgDrop,
                surfedCount = surfedCount,
                topSomaticSensations = sensationMap.entries.sortedByDescending { it.value }.take(4).map { it.key to it.value }
            )
        )
    }

    fun computeWeeklyInsights(state: AppState, clock: Clock = Clock.systemDefaultZone()): WeeklyInsightsData {
        val startDate = DateTimeUtils.daysAgoStr(7, clock)
        val endDate = DateTimeUtils.todayStr(clock)
        val recentEvents = state.ev.filter { it.d in startDate..endDate }
        val totalXp = recentEvents.sumOf { it.x }

        val moodCounts = IntArray(5)
        var sumMood = 0
        var moodTotal = 0
        state.jr.filter { it.d in startDate..endDate }.forEach { j ->
            if (j.m in 0..4) {
                moodCounts[j.m]++
                sumMood += j.m
                moodTotal++
            }
        }
        val maxMood = moodCounts.maxOrNull() ?: 0
        val dominantMoodIndex = moodCounts.indexOfFirst { it == maxMood }.coerceAtLeast(0)
        val moodEmojis = listOf("😢", "😔", "😐", "🙂", "😄")
        val moodLabels = listOf("Heavy", "Low", "Neutral", "Good", "Radiant")

        val nodeById = state.nodes.associateBy { it.id }
        val skillData = mutableMapOf<String, Triple<Int, Int, MutableSet<String>>>()
        recentEvents.forEach { e ->
            val cur = skillData[e.n] ?: Triple(0, 0, mutableSetOf())
            cur.third.add(e.d)
            skillData[e.n] = Triple(cur.first + e.x, cur.second + 1, cur.third)
        }

        val topSkills = skillData.mapNotNull { (id, data) ->
            val node = nodeById[id] ?: return@mapNotNull null
            val activeDays = data.third.size
            val hybridScore = data.first * 0.4 + data.second * 10 + activeDays * 15
            val momentumTag = when {
                activeDays >= 6 -> "🔥 7-Day Streak"
                data.second >= 8 -> "💪 Master Reps"
                data.first >= 60 -> "⚡ High Growth"
                else -> "🌱 Consistent Anchor"
            }
            WeeklyTopSkill(
                id = node.id,
                name = node.n,
                emoji = node.e,
                nature = node.nature,
                importance = node.importance,
                xpEarned = data.first,
                completionCount = data.second,
                activeDays = activeDays,
                hybridScore = hybridScore,
                momentumTag = momentumTag
            )
        }.sortedByDescending { it.hybridScore }.take(4)

        return WeeklyInsightsData(
            startDate = startDate,
            endDate = endDate,
            totalXp = totalXp,
            totalCompletions = recentEvents.size,
            dailyThreeDays = state.dailyThreeStreak.cur,
            topSkills = topSkills,
            moodCounts = moodCounts.toList(),
            dominantMoodIndex = dominantMoodIndex,
            dominantMoodEmoji = moodEmojis.getOrElse(dominantMoodIndex) { "🙂" },
            dominantMoodLabel = moodLabels.getOrElse(dominantMoodIndex) { "Good" },
            averageMood = if (moodTotal > 0) round1(sumMood.toDouble() / moodTotal) else 3.0,
            gratitudeEntries = state.goodDeeds.take(3)
        )
    }

    fun computePlannedVsActualExecution(
        timeBlocks: List<ConnectedTimeBlock> = emptyList(),
        days: Int = 7,
        clock: Clock = Clock.systemDefaultZone()
    ): PlannedVsActualAnalysis {
        val dailySeries = mutableListOf<DailyExecutionPoint>()
        var totalPlanned = 0
        var totalActual = 0
        val blocksByDate = timeBlocks.groupBy { it.date }

        for (i in (days - 1) downTo 0) {
            val dStr = DateTimeUtils.daysAgoStr(i, clock)
            val dayLabel = DateTimeUtils.getDayLabel(dStr)
            var dayPlanned = 0
            var dayActual = 0

            blocksByDate[dStr].orEmpty().forEach { b ->
                val planned = b.estimatedDurationMinutes.takeIf { it > 0 } ?: (b.durationMinutes ?: 30)
                dayPlanned += planned
                if (b.outcome == "completed" || b.isCompleted == true) {
                    dayActual += (b.actualDurationMinutes ?: planned)
                } else if (b.outcome == "partly_done") {
                    dayActual += (planned * 0.5).roundToInt()
                }
            }
            totalPlanned += dayPlanned
            totalActual += dayActual
            val ratio = if (dayPlanned > 0) min(100, ((dayActual.toDouble() / dayPlanned) * 100.0).roundToInt()) else if (dayActual > 0) 100 else 0
            dailySeries.add(DailyExecutionPoint(dStr, dayLabel, dayPlanned, dayActual, ratio))
        }

        val completionRatePercent = if (totalPlanned > 0) {
            min(100, ((totalActual.toDouble() / totalPlanned) * 100.0).roundToInt())
        } else if (totalActual > 0) 100 else 0
        val safeDays = days.coerceAtLeast(1)

        return PlannedVsActualAnalysis(
            totalPlannedMinutes = totalPlanned,
            totalActualMinutes = totalActual,
            completionRatePercent = completionRatePercent,
            dailySeries = dailySeries,
            averageDailyPlannedMinutes = (totalPlanned.toDouble() / safeDays).roundToInt(),
            averageDailyActualMinutes = (totalActual.toDouble() / safeDays).roundToInt()
        )
    }

    fun computeRadialGaugeMetrics(
        state: AppState,
        days: Int = 7,
        clock: Clock = Clock.systemDefaultZone()
    ): RadialGaugeMetrics {
        val startDate = DateTimeUtils.daysAgoStr(days, clock)
        var totalActualMinutes = 0
        var deepWorkMinutes = 0
        var recoveryMinutes = 0
        val activeDays = mutableSetOf<String>()

        state.connectedTimeBlocks.orEmpty().filter { it.date >= startDate }.forEach { b ->
            if (b.outcome == "completed" || b.isCompleted == true) {
                val mins = b.actualDurationMinutes ?: b.estimatedDurationMinutes.takeIf { it > 0 } ?: (b.durationMinutes ?: 30)
                totalActualMinutes += mins
                activeDays.add(b.date)
                when (b.category.lowercase()) {
                    "deep-work", "code", "writing", "creative" -> deepWorkMinutes += mins
                    "recovery", "health", "mindset", "care" -> recoveryMinutes += mins
                }
            }
        }

        val safeDays = days.coerceAtLeast(1)
        val avgDailyFocus = (totalActualMinutes.toDouble() / safeDays).roundToInt()
        val focusGoalPercent = min(100, ((avgDailyFocus / 120.0) * 100.0).roundToInt())
        val habitEvents = state.ev.count { it.d >= startDate }
        val totalHabits = state.nodes.count { it.p != "0" || it.nature == "habit" }.coerceAtLeast(1)
        val habitConsistencyPercent = min(100, ((habitEvents.toDouble() / (totalHabits * safeDays)) * 100.0).roundToInt())
        val deepWorkPercent = if (totalActualMinutes > 0) min(100, ((deepWorkMinutes.toDouble() / totalActualMinutes) * 100.0).roundToInt()) else 0
        val energyBalancePercent = if (totalActualMinutes > 0) {
            min(100, (((recoveryMinutes * 2.0 + deepWorkMinutes) / (totalActualMinutes * 1.5)) * 100.0).roundToInt())
        } else 0

        return RadialGaugeMetrics(
            focusGoalPercent = focusGoalPercent,
            habitConsistencyPercent = habitConsistencyPercent,
            deepWorkPercent = deepWorkPercent,
            energyBalancePercent = energyBalancePercent,
            averageDailyFocusMinutes = avgDailyFocus,
            totalActiveDays = activeDays.size
        )
    }

    fun computeMultiAxisPillarRadar(
        state: AppState,
        days: Int = 30,
        clock: Clock = Clock.systemDefaultZone()
    ): MultiAxisRadarData {
        val safeDays = days.coerceAtLeast(1)
        val startDate = DateTimeUtils.daysAgoStr(safeDays, clock)
        val nodeById = state.nodes.associateBy { it.id }

        val learnEvents = state.ev.count { it.d >= startDate && (nodeById[it.n]?.p == "learn" || nodeById[it.n]?.id == "learn") }
        val readingSessions = state.readingSessions.count { it.date >= startDate }
        val courseSessions = state.courseSessions.orEmpty().filter { it.date >= startDate }
        val courseStudyMinutes = courseSessions.sumOf { it.durationMinutes }
        val learnScore = ((learnEvents * 10 + readingSessions * 15 + courseSessions.size * 15) * (30.0 / safeDays)).roundToInt().coerceIn(0, 100)

        val buildEvents = state.ev.count { it.d >= startDate && (nodeById[it.n]?.p == "build" || nodeById[it.n]?.id == "build") }
        val completedTasks = state.connectedTasks.orEmpty().count { it.status == "done" }
        val buildScore = ((buildEvents * 8 + completedTasks * 6) * (30.0 / safeDays)).roundToInt().coerceIn(0, 100)

        val bodyEvents = state.ev.count { it.d >= startDate && (nodeById[it.n]?.p == "body" || nodeById[it.n]?.id == "body") }
        val workouts = state.workoutSessions.count { it.date >= startDate }
        val bodyScore = ((bodyEvents * 10 + workouts * 20) * (30.0 / safeDays)).roundToInt().coerceIn(0, 100)

        val urgesSurfed = state.urges.count { it.d >= startDate && it.outcomeStatus == "SURFED" }
        val reflections = state.jr.count { it.d >= startDate }
        val mindScore = ((urgesSurfed * 15 + reflections * 10) * (30.0 / safeDays)).roundToInt().coerceIn(0, 100)

        val deeds = state.impactDeeds.count { it.date >= startDate }
        val goodDeeds = state.goodDeeds.count { it.d >= startDate }
        val virtues = state.virtueRecords.orEmpty().count { it.date >= startDate }
        val careScore = ((deeds * 15 + goodDeeds * 10 + virtues * 10) * (30.0 / safeDays)).roundToInt().coerceIn(0, 100)

        val learnSummaryLabel = if (courseSessions.isNotEmpty()) {
            "$learnEvents items · ${courseSessions.size} lessons (${courseStudyMinutes}m)"
        } else {
            "$learnEvents items studied"
        }

        val dims = listOf(
            MultiAxisRadarDimension("learn", "Learn & Wisdom", learnScore, "#6E5A8A", "🧠", learnSummaryLabel),
            MultiAxisRadarDimension("build", "Build & Deep Flow", buildScore, "#B86A36", "⚡", "$completedTasks tasks shipped"),
            MultiAxisRadarDimension("body", "Body & Vitality", bodyScore, "#3D7A5A", "💪", "$workouts workouts completed"),
            MultiAxisRadarDimension("mind", "Mind & Defusion", mindScore, "#4E6E8E", "🌊", "$urgesSurfed urges surfed"),
            MultiAxisRadarDimension("care", "Care & Virtues", careScore, "#A65252", "🤝", "${deeds + goodDeeds} deeds logged")
        )
        val activeCount = dims.count { it.score > 0 }
        val dominantAxis = if (activeCount == 0) "Unstarted" else dims.maxByOrNull { it.score }?.label ?: "Balanced"
        val avg = dims.map { it.score }.average()
        val variance = dims.map { (it.score - avg).pow(2.0) }.average().let { if (it.isFinite()) it.coerceAtLeast(0.0) else 0.0 }
        val symmetry = if (activeCount == 0) {
            0
        } else {
            ((100.0 - sqrt(variance)) * (activeCount.toDouble() / dims.size)).roundToInt().coerceIn(0, 100)
        }

        return MultiAxisRadarData(dims, dominantAxis, symmetry)
    }

    private val PLACEHOLDER_REGEX = Regex("\\b(test|dummy|placeholder|sample|todo)\\b", RegexOption.IGNORE_CASE)

    fun countPlaceholderItems(state: AppState): Int {
        val tbCount = state.timeBlocks.orEmpty().count { PLACEHOLDER_REGEX.containsMatchIn(it.title) }
        val ctbCount = state.connectedTimeBlocks.orEmpty().count { PLACEHOLDER_REGEX.containsMatchIn(it.title) }
        val advCount = state.advancedReminders.orEmpty().count { PLACEHOLDER_REGEX.containsMatchIn(it.title) }
        val mdaCount = state.multiDayAlarms.orEmpty().count { PLACEHOLDER_REGEX.containsMatchIn(it.label) }
        val nodeCount = state.nodes.count { it.p != "0" && PLACEHOLDER_REGEX.containsMatchIn(it.n) }
        return tbCount + ctbCount + advCount + mdaCount + nodeCount
    }

    fun computeCategoryAllocation(
        timeBlocks: List<ConnectedTimeBlock> = emptyList(),
        days: Int = 30,
        clock: Clock = Clock.systemDefaultZone()
    ): List<CategoryAllocationSlice> {
        val startDate = DateTimeUtils.daysAgoStr(days, clock)
        val relevantBlocks = timeBlocks.filter { it.date >= startDate }
        val categoryMap = linkedMapOf<String, Pair<Int, Int>>() // minutes to count
        var totalMinutes = 0

        relevantBlocks.forEach { b ->
            val rawCat = b.category.ifBlank { "deep-work" }.lowercase()
            val duration = b.actualDurationMinutes
                ?: b.estimatedDurationMinutes.takeIf { it > 0 }
                ?: (b.durationMinutes ?: 30)
            val prev = categoryMap[rawCat] ?: (0 to 0)
            categoryMap[rawCat] = (prev.first + duration) to (prev.second + 1)
            totalMinutes += duration
        }

        val categoryMeta = mapOf(
            "deep-work" to ("Deep Focus" to "ember"),
            "work" to ("Work & Craft" to "work"),
            "code" to ("Work & Craft" to "work"),
            "writing" to ("Writing" to "learn"),
            "creative" to ("Creative" to "learn"),
            "learning" to ("Learning" to "learn"),
            "reading" to ("Reading" to "learn"),
            "health" to ("Body & Fitness" to "body"),
            "workout" to ("Body & Fitness" to "body"),
            "body" to ("Body & Fitness" to "body"),
            "recovery" to ("Recovery" to "mind"),
            "mindset" to ("Mindfulness" to "mind"),
            "care" to ("Care & Virtues" to "people"),
            "people" to ("Relationships" to "people")
        )

        return categoryMap.entries.map { (catKey, pair) ->
            val meta = categoryMeta[catKey]
                ?: (catKey.replace('-', ' ').replaceFirstChar { it.uppercase() } to "learn")
            val pct = if (totalMinutes > 0) ((pair.first.toDouble() / totalMinutes) * 100.0).roundToInt() else 0
            CategoryAllocationSlice(
                category = catKey,
                label = meta.first,
                color = meta.second,
                minutes = pair.first,
                percentage = pct,
                taskCount = pair.second
            )
        }.sortedByDescending { it.minutes }
    }

    fun computeEnergyAllocation(
        tasks: List<ConnectedTask> = emptyList(),
        timeBlocks: List<ConnectedTimeBlock> = emptyList()
    ): List<EnergyAllocationBreakdown> {
        val counts = mutableMapOf("high" to 0, "medium" to 0, "low" to 0, "recovery" to 0)
        val minutes = mutableMapOf("high" to 0, "medium" to 0, "low" to 0, "recovery" to 0)
        var totalCount = 0

        tasks.forEach { t ->
            val tagEnergy = t.tags.firstOrNull { it.startsWith("energy:") }?.removePrefix("energy:")
            val level = when {
                tagEnergy != null && tagEnergy in counts -> tagEnergy
                t.priority == "critical" || t.priority == "high" -> "high"
                t.priority == "low" -> "low"
                else -> "medium"
            }
            counts[level] = (counts[level] ?: 0) + 1
            minutes[level] = (minutes[level] ?: 0) + (t.actualDurationMinutes ?: t.estimatedDurationMinutes.takeIf { it > 0 } ?: 30)
            totalCount++
        }

        timeBlocks.forEach { b ->
            val tagEnergy = b.tags.firstOrNull { it.startsWith("energy:") }?.removePrefix("energy:")
            val level = when {
                tagEnergy != null && tagEnergy in counts -> tagEnergy
                b.priority == "critical" || b.priority == "high" -> "high"
                b.priority == "low" -> "low"
                b.category == "recovery" || b.category == "rest" -> "recovery"
                else -> "medium"
            }
            counts[level] = (counts[level] ?: 0) + 1
            minutes[level] = (minutes[level] ?: 0) + (b.actualDurationMinutes ?: b.estimatedDurationMinutes.takeIf { it > 0 } ?: (b.durationMinutes ?: 30))
            totalCount++
        }

        val tiers = listOf(
            Triple("high", "High Focus / Peak Flow", "danger"),
            Triple("medium", "Moderate Output", "warn"),
            Triple("low", "Low Energy / Light Tasks", "ok"),
            Triple("recovery", "Restorative / Recovery", "mind")
        )

        return tiers.map { (tier, label, colorKey) ->
            val cnt = counts[tier] ?: 0
            val mins = minutes[tier] ?: 0
            val pct = if (totalCount > 0) ((cnt.toDouble() / totalCount) * 100.0).roundToInt() else 0
            EnergyAllocationBreakdown(
                tier = tier,
                label = label,
                color = colorKey,
                count = cnt,
                percentage = pct,
                totalMinutes = mins
            )
        }
    }

    fun computeHabitMoodTrendSeries(
        state: AppState,
        days: Int = 14,
        clock: Clock = Clock.systemDefaultZone()
    ): List<HabitMoodTrendPoint> {
        val points = mutableListOf<HabitMoodTrendPoint>()
        val earliestDate = DateTimeUtils.daysAgoStr((days - 1).coerceAtLeast(0), clock)
        val evCountByDate = HashMap<String, Int>(days * 2)
        state.ev.forEach { ev ->
            if (ev.d >= earliestDate) {
                evCountByDate[ev.d] = (evCountByDate[ev.d] ?: 0) + 1
            }
        }
        val firstMoodByDate = HashMap<String, Int>(days * 2)
        state.jr.forEach { j ->
            if (j.d >= earliestDate) {
                firstMoodByDate.putIfAbsent(j.d, j.m)
            }
        }
        for (i in (days - 1) downTo 0) {
            val dStr = DateTimeUtils.daysAgoStr(i, clock)
            val label = DateTimeUtils.getDayLabel(dStr)
            val habitsDone = evCountByDate[dStr] ?: 0
            val moodRating = firstMoodByDate[dStr]
            points.add(
                HabitMoodTrendPoint(
                    date = dStr,
                    dayLabel = label,
                    habitsCompleted = habitsDone,
                    moodRating = moodRating
                )
            )
        }
        return points
    }

    fun computeComparativeMetrics(
        state: AppState,
        clock: Clock = Clock.systemDefaultZone()
    ): ComparativeAnalyticsSummary {
        val nowMs = clock.millis()
        val d7Str = DateTimeUtils.daysAgoStr(7, clock)
        val d30Str = DateTimeUtils.daysAgoStr(30, clock)

        val blocks7 = state.connectedTimeBlocks.orEmpty().filter { it.date >= d7Str }
        val focus7 = blocks7
            .filter { it.outcome == "completed" || it.isCompleted == true }
            .sumOf { it.actualDurationMinutes ?: it.estimatedDurationMinutes.takeIf { m -> m > 0 } ?: 30 }
        val planned7 = blocks7.sumOf { it.estimatedDurationMinutes.takeIf { m -> m > 0 } ?: 30 }
        val habits7 = state.ev.count { it.d >= d7Str }
        val cutoff7Ms = nowMs - 7L * 86_400_000L
        val tasks7 = state.connectedTasks.orEmpty().count { it.status == "done" && (it.completedAt ?: it.updatedAt) >= cutoff7Ms }
        val moods7 = state.jr.filter { it.d >= d7Str }.map { it.m }
        val avgMood7 = if (moods7.isNotEmpty()) round1(moods7.average()) else 3.0

        val blocks30 = state.connectedTimeBlocks.orEmpty().filter { it.date >= d30Str }
        val focus30 = blocks30
            .filter { it.outcome == "completed" || it.isCompleted == true }
            .sumOf { it.actualDurationMinutes ?: it.estimatedDurationMinutes.takeIf { m -> m > 0 } ?: 30 }
        val planned30 = blocks30.sumOf { it.estimatedDurationMinutes.takeIf { m -> m > 0 } ?: 30 }
        val habits30 = state.ev.count { it.d >= d30Str }
        val cutoff30Ms = nowMs - 30L * 86_400_000L
        val tasks30 = state.connectedTasks.orEmpty().count { it.status == "done" && (it.completedAt ?: it.updatedAt) >= cutoff30Ms }
        val moods30 = state.jr.filter { it.d >= d30Str }.map { it.m }
        val avgMood30 = if (moods30.isNotEmpty()) round1(moods30.average()) else 3.0

        val weeklyAvgFocus30 = (focus30 / 4.28).roundToInt()
        val focusDelta = if (weeklyAvgFocus30 > 0) {
            (((focus7 - weeklyAvgFocus30).toDouble() / weeklyAvgFocus30) * 100.0).roundToInt()
        } else 0

        val weeklyAvgHabits30 = (habits30 / 4.28).roundToInt()
        val habitsDelta = if (weeklyAvgHabits30 > 0) {
            (((habits7 - weeklyAvgHabits30).toDouble() / weeklyAvgHabits30) * 100.0).roundToInt()
        } else 0

        val tasksDelta = if (tasks30 > 0) {
            (((tasks7 * 4.28 - tasks30) / tasks30) * 100.0).roundToInt()
        } else 0

        val moodDelta = round1(avgMood7 - avgMood30)

        return ComparativeAnalyticsSummary(
            period7d = PeriodMetricsSnapshot(focus7, habits7, tasks7, avgMood7, planned7),
            period30d = PeriodMetricsSnapshot(focus30, habits30, tasks30, avgMood30, planned30),
            deltas = ComparativeDeltas(focusDelta, habitsDelta, tasksDelta, moodDelta)
        )
    }

    fun computeTargetProjections(
        state: AppState,
        clock: Clock = Clock.systemDefaultZone()
    ): List<TargetProjection> {
        val today = DateTimeUtils.todayStr(clock)
        val sevenDaysAgo = DateTimeUtils.daysAgoStr(7, clock)
        val thirtyDaysAgo = DateTimeUtils.daysAgoStr(30, clock)

        val recordsByTargetId = state.activityRecords.groupBy { it.targetId }

        return state.measurableTargets.map { target ->
            val targetRecords = recordsByTargetId[target.id].orEmpty()
            var progress7 = 0.0
            var progress30 = 0.0
            targetRecords.forEach { r ->
                if (r.date >= thirtyDaysAgo) {
                    progress30 += r.value
                    if (r.date >= sevenDaysAgo) {
                        progress7 += r.value
                    }
                }
            }

            val dailyVel7 = progress7 / 7.0
            val dailyVel30 = progress30 / 30.0
            val chosenVelocity = when {
                dailyVel7 > 0.0 -> dailyVel7
                dailyVel30 > 0.0 -> dailyVel30
                else -> 0.5
            }

            val remaining = max(0.0, target.targetValue - target.currentProgress)
            val daysToComplete = if (chosenVelocity > 0.0) kotlin.math.ceil(remaining / chosenVelocity).toInt() else 999
            val projectedDateStr = if (daysToComplete < 365) DateTimeUtils.daysFromNowStr(daysToComplete, clock) else "Over 1 year"
            val denom = if (target.targetValue > 0.0) target.targetValue else 1.0
            val percent = ((target.currentProgress / denom) * 100.0).roundToInt().coerceIn(0, 100)
            val budgetDays = target.targetDate?.takeIf { it.isNotBlank() }?.let { DateTimeUtils.daysBetween(today, it) } ?: 60

            TargetProjection(
                target = target,
                progress7 = round1(progress7),
                dailyVelocity = round1(chosenVelocity),
                remaining = round1(remaining),
                daysToComplete = daysToComplete,
                projectedDateStr = projectedDateStr,
                percent = percent,
                isOnTrack = daysToComplete <= budgetDays
            )
        }
    }

    fun computeUnifiedHeatmap98Days(
        state: AppState,
        domain: String = "all",
        clock: Clock = Clock.systemDefaultZone()
    ): List<UnifiedHeatmapDay> {
        val totalDays = 98
        val earliestDate = DateTimeUtils.daysAgoStr(totalDays - 1, clock)
        val workoutsByDate = HashMap<String, Int>(totalDays)
        state.workoutSessions.forEach { if (it.date >= earliestDate) workoutsByDate[it.date] = (workoutsByDate[it.date] ?: 0) + 1 }
        val readingStatsByDate = HashMap<String, Pair<Int, Int>>(totalDays) // count to pages
        state.readingSessions.forEach { r ->
            if (r.date >= earliestDate) {
                val prev = readingStatsByDate[r.date] ?: (0 to 0)
                readingStatsByDate[r.date] = (prev.first + 1) to (prev.second + max(0, r.pagesRead))
            }
        }
        val coursesByDate = HashMap<String, Int>(totalDays)
        state.courseSessions.orEmpty().forEach { if (it.date >= earliestDate) coursesByDate[it.date] = (coursesByDate[it.date] ?: 0) + 1 }
        val digitalStatsByDate = HashMap<String, Pair<Int, Int>>(totalDays) // count to mins
        state.screenTimeSessions.forEach { s ->
            if (s.date >= earliestDate) {
                val prev = digitalStatsByDate[s.date] ?: (0 to 0)
                digitalStatsByDate[s.date] = (prev.first + 1) to (prev.second + max(0, s.durationMinutes))
            }
        }
        val impactByDate = HashMap<String, Int>(totalDays)
        state.impactDeeds.forEach { if (it.date >= earliestDate) impactByDate[it.date] = (impactByDate[it.date] ?: 0) + 1 }
        val habitsByDate = HashMap<String, Int>(totalDays)
        state.ev.forEach { if (it.d >= earliestDate) habitsByDate[it.d] = (habitsByDate[it.d] ?: 0) + 1 }
        val moodByDate = HashMap<String, Int>(totalDays)
        state.jr.forEach { j ->
            if (j.d >= earliestDate) moodByDate.putIfAbsent(j.d, j.m)
        }

        val days = mutableListOf<UnifiedHeatmapDay>()
        for (i in (totalDays - 1) downTo 0) {
            val dStr = DateTimeUtils.daysAgoStr(i, clock)
            val workoutCount = workoutsByDate[dStr] ?: 0
            val (readingCount, readingPages) = readingStatsByDate[dStr] ?: (0 to 0)
            val courseCount = coursesByDate[dStr] ?: 0
            val (digitalCount, digitalMins) = digitalStatsByDate[dStr] ?: (0 to 0)
            val impactCount = impactByDate[dStr] ?: 0
            val habitCount = habitsByDate[dStr] ?: 0
            val dayMood = moodByDate[dStr]

            val count = when (domain) {
                "workout" -> workoutCount
                "reading" -> if (readingPages > 0) readingCount else 0
                "digital" -> digitalCount
                "impact" -> impactCount
                "habit" -> habitCount
                else -> workoutCount + readingCount + courseCount + impactCount + if (habitCount > 0) 1 else 0
            }

            val intensity = when {
                count <= 0 -> 0
                count == 1 -> 1
                count == 2 -> 2
                count in 3..4 -> 3
                else -> 4
            }

            days.add(
                UnifiedHeatmapDay(
                    date = dStr,
                    count = count,
                    intensity = intensity,
                    details = UnifiedHeatmapDetails(
                        workouts = workoutCount,
                        readingPages = readingPages,
                        digitalMins = digitalMins,
                        impactDeeds = impactCount,
                        habits = habitCount,
                        mood = dayMood
                    )
                )
            )
        }
        return days
    }

    private val FRICTION_LABELS = mapOf(
        "low_energy" to ("Not Enough Energy" to "🔋"),
        "lack_of_focus" to ("Lack of Focus" to "🎯"),
        "unclear_steps" to ("Unclear Instructions" to "❓"),
        "environment_distraction" to ("Distraction / Interruption" to "📱"),
        "need_more_time" to ("Behind / Need More Time" to "⏳"),
        "overwhelmed" to ("Feeling Overwhelmed" to "🌊"),
        "hormonal_shift" to ("Bodily / Circadian Shift" to "🌙"),
        "unexpected_emergency" to ("Unexpected Priority" to "🚨"),
        "forgot" to ("Missed Cue / Forgot" to "💭"),
        "muscle_memory_autopilot" to ("Autopilot Routine Slip" to "🔄"),
        "other" to ("Other Context" to "✏️")
    )

    fun analyzeFrictionPatterns(
        frictionLogs: List<FrictionLogEntry>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): FrictionPatternAnalysis {
        if (frictionLogs.isEmpty()) {
            return FrictionPatternAnalysis(
                totalLogs = 0,
                snoozeCount = 0,
                missCount = 0,
                pauseCount = 0,
                topReason = null,
                breakdown = emptyList(),
                peakWindow = "none",
                peakWindowLabel = "No data yet",
                recommendation = "Log reasons whenever you snooze or pause an alarm to reveal your peak resistance windows."
            )
        }

        var snoozeCount = 0
        var missCount = 0
        var pauseCount = 0
        val counts = mutableMapOf<String, Int>()
        val windowCounts = mutableMapOf("morning" to 0, "afternoon" to 0, "evening" to 0, "night" to 0)

        frictionLogs.forEach { log ->
            val reason = if (FRICTION_LABELS.containsKey(log.reason)) log.reason else "other"
            counts[reason] = (counts[reason] ?: 0) + 1
            when (log.actionTaken) {
                "snooze" -> snoozeCount++
                "miss" -> missCount++
                else -> pauseCount++
            }
            if (log.timestamp > 0) {
                val hour = Instant.ofEpochMilli(log.timestamp).atZone(zoneId).hour
                val win = when {
                    hour in 5..11 -> "morning"
                    hour in 12..16 -> "afternoon"
                    hour in 17..21 -> "evening"
                    else -> "night"
                }
                windowCounts[win] = (windowCounts[win] ?: 0) + 1
            }
        }

        val total = frictionLogs.size
        val breakdown = counts.map { (reason, count) ->
            val (label, emoji) = FRICTION_LABELS[reason] ?: ("Other Context" to "✏️")
            FrictionReasonStat(reason, label, emoji, count, ((count.toDouble() / total) * 100.0).roundToInt())
        }.sortedByDescending { it.count }

        val topReason = breakdown.firstOrNull()
        val topWinEntry = windowCounts.maxByOrNull { it.value }
        val topWin = if (topWinEntry != null && topWinEntry.value > 0) topWinEntry.key else "none"
        val peakWindowLabel = when (topWin) {
            "morning" -> "Morning (05:00–12:00)"
            "afternoon" -> "Afternoon (12:00–17:00)"
            "evening" -> "Evening (17:00–22:00)"
            "night" -> "Night (22:00–05:00)"
            else -> "Balanced across hours"
        }

        val recommendation = when (topReason?.reason) {
            "low_energy", "hormonal_shift" ->
                "Low energy leads your friction logs — shift heavy blocks earlier or activate Minimum Viable Day (MVD) when fatigued."
            "lack_of_focus", "environment_distraction" ->
                "Focus/distraction drives most snoozes — try 15m Time Boxing sprints and mute distracting apps before this window."
            "unclear_steps", "overwhelmed" ->
                "Ambiguity or overwhelm stalls execution — split big tasks into 3 micro-actions (⚡ 3x 15m) ahead of time."
            "need_more_time" ->
                "Tasks frequently overrun — add a 15m Auto-Buffer between blocks or extend block duration."
            else ->
                "Track friction after snoozes for 5–7 days to tune your alarm windows."
        }

        return FrictionPatternAnalysis(
            totalLogs = total,
            snoozeCount = snoozeCount,
            missCount = missCount,
            pauseCount = pauseCount,
            topReason = topReason,
            breakdown = breakdown,
            peakWindow = topWin,
            peakWindowLabel = peakWindowLabel,
            recommendation = recommendation
        )
    }

    // === ReviewEngine (reviewEngine.ts) ===

    fun calculatePeriodDateRange(
        periodType: String,
        referenceDateStr: String? = null,
        clock: Clock = Clock.systemDefaultZone()
    ): Pair<String, String> {
        val endDate = referenceDateStr ?: DateTimeUtils.todayStr(clock)
        val daysOffset = if (periodType == "weekly") 6 else 29
        val startDate = DateTimeUtils.addDays(endDate, -daysOffset)
        return startDate to endDate
    }

    fun formatMinutesToHoursMinutes(minutes: Int): String {
        if (minutes <= 0) return "0m"
        val hrs = minutes / 60
        val rem = minutes % 60
        return when {
            hrs > 0 && rem > 0 -> "${hrs}h ${rem}m"
            hrs > 0 -> "${hrs}h"
            else -> "${rem}m"
        }
    }

    fun aggregateReviewPeriodData(
        state: AppState,
        periodType: String,
        customStartDate: String? = null,
        customEndDate: String? = null,
        clock: Clock = Clock.systemDefaultZone(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ReviewPeriodSummary {
        val (startDate, endDate) = if (!customStartDate.isNullOrBlank() && !customEndDate.isNullOrBlank()) {
            customStartDate to customEndDate
        } else {
            calculatePeriodDateRange(periodType, clock = clock)
        }
        val startMs = DateTimeUtils.parseLocalDateTimeEpoch(startDate, "00:00", zoneId)
        val endMs = DateTimeUtils.parseLocalDateTimeEpoch(endDate, "23:59", zoneId) + 59_999L

        var focusPlanned = 0
        var focusCompleted = 0
        state.connectedTimeBlocks.orEmpty().forEach { tb ->
            if (tb.date in startDate..endDate) {
                focusPlanned += (tb.durationMinutes ?: 0)
                if (tb.outcome == "completed") {
                    focusCompleted += (tb.actualDurationMinutes ?: tb.durationMinutes ?: 0)
                } else {
                    val actualMins = tb.actualDurationMinutes ?: 0
                    if (actualMins > 0) {
                        focusCompleted += actualMins
                    }
                }
            }
        }
        val focusRate = if (focusPlanned > 0) min(100, ((focusCompleted.toDouble() / focusPlanned) * 100.0).roundToInt()) else if (focusCompleted > 0) 100 else 0

        val tasksCompleted = state.connectedTasks.orEmpty().count { t ->
            t.status == "done" && (t.completedAt ?: t.updatedAt.takeIf { it > 0 } ?: t.createdAt) in startMs..endMs
        }
        val goalsCompleted = state.connectedGoals.orEmpty().count { g ->
            (g.status == "completed" || g.progressPercent == 100) &&
                (g.completedAt ?: g.updatedAt.takeIf { it > 0 } ?: g.createdAt) in startMs..endMs
        }

        val domainHits = state.connectedDomains.orEmpty().mapNotNull { domain ->
            val tCount = state.connectedTasks.orEmpty().count { t ->
                t.domainId == domain.id && t.status == "done" && (t.completedAt ?: t.updatedAt) in startMs..endMs
            }
            val gCount = state.connectedGoals.orEmpty().count { g ->
                g.domainId == domain.id && (g.status == "completed" || g.progressPercent == 100) && (g.completedAt ?: g.updatedAt) in startMs..endMs
            }
            val sum = tCount + gCount
            if (sum > 0) DomainMilestoneHit(domain.key, domain.name, sum) else null
        }

        val habits = state.nodes.filter { it.nature == "habit" || it.p != "0" }
        val habitEvents = state.ev.filter { e ->
            val d = if (e.t > 0) DateTimeUtils.formatEpochToLocalDate(e.t, zoneId) else e.d
            d in startDate..endDate
        }
        val trackedDays = if (periodType == "weekly") 7 else 30
        val possible = habits.size * trackedDays
        val habitPct = if (possible > 0) min(100, ((habitEvents.size.toDouble() / possible) * 100.0).roundToInt()) else if (habitEvents.isNotEmpty()) 100 else 0

        val periodWorkouts = state.workoutSessions.filter { w ->
            val d = w.date.ifBlank { DateTimeUtils.formatEpochToLocalDate(w.timestamp, zoneId) }
            d in startDate..endDate
        }
        var volumeKg = 0.0
        periodWorkouts.forEach { w ->
            w.exercises.forEach { ex ->
                ex.sets.forEach { set ->
                    if (set.isCompleted && set.weightKg > 0 && set.reps > 0) {
                        volumeKg += set.weightKg * set.reps
                    }
                }
            }
        }

        var readingPages = 0
        state.readingSessions.forEach { rs ->
            val d = rs.date.ifBlank { DateTimeUtils.formatEpochToLocalDate(rs.timestamp, zoneId) }
            if (d in startDate..endDate) readingPages += max(0, rs.endPage - rs.startPage)
        }

        var screenTotal = 0
        var screenIntentional = 0
        state.screenTimeSessions.forEach { st ->
            val d = st.date.ifBlank { DateTimeUtils.formatEpochToLocalDate(st.timestamp, zoneId) }
            if (d in startDate..endDate) {
                screenTotal += st.durationMinutes
                if (st.isIntentional) screenIntentional += st.durationMinutes
            }
        }
        val intentionalPct = if (screenTotal > 0) ((screenIntentional.toDouble() / screenTotal) * 100.0).roundToInt() else 100

        val moods = state.jr.filter { it.d in startDate..endDate }.map { it.m }
        val avgMood = if (moods.isNotEmpty()) round1(moods.average()) else 3.0

        return ReviewPeriodSummary(
            periodType = periodType,
            startDate = startDate,
            endDate = endDate,
            focusMinutesPlanned = focusPlanned,
            focusMinutesCompleted = focusCompleted,
            focusCompletionRate = focusRate,
            tasksCompletedCount = tasksCompleted,
            goalsCompletedCount = goalsCompleted,
            domainMilestonesHit = domainHits,
            habitsTrackedDays = trackedDays,
            habitConsistencyPercent = habitPct,
            bestHabitStreak = state.dailyThreeStreak.best,
            workoutSessionsCount = periodWorkouts.size,
            workoutVolumeKg = if (volumeKg > 0) volumeKg.roundToInt() else null,
            readingPagesCount = readingPages,
            screenTimeMinutesTotal = screenTotal,
            intentionalScreenTimePercent = intentionalPct,
            averageMoodScore = avgMood
        )
    }

    fun isReviewDue(
        state: AppState,
        periodType: String = "weekly",
        clock: Clock = Clock.systemDefaultZone(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ReviewDueStatus {
        val reviews = state.weeklyReviews.filter { (it.periodType ?: "weekly") == periodType }
        val latest = reviews.maxByOrNull { it.completedAt }
        val today = DateTimeUtils.todayStr(clock)
        val todayLocal = DateTimeUtils.parseDateISO(today, clock)
        val jsDow = DateTimeUtils.toJsDayOfWeek(todayLocal)
        val dom = todayLocal.dayOfMonth

        return if (periodType == "weekly") {
            if (latest == null) {
                val hasActivity = state.activityRecords.size >= 3 ||
                    state.connectedTimeBlocks.orEmpty().size >= 2 ||
                    state.ev.size >= 3
                val due = hasActivity || jsDow == 0 || jsDow == 1
                ReviewDueStatus(
                    isDue = due,
                    daysOverdue = 0,
                    lastReviewDate = null,
                    periodType = "weekly",
                    title = if (due) "Weekly Synthesis Due" else "Weekly Review",
                    message = if (due) "Synthesize achievements, circadian energy, and forward focus for the upcoming week." else "No weekly review due yet."
                )
            } else {
                val lastDate = latest.weekEndDate.ifBlank {
                    if (latest.completedAt > 0) DateTimeUtils.formatEpochToLocalDate(latest.completedAt, zoneId) else ""
                }
                val daysSince = if (lastDate.isNotBlank()) DateTimeUtils.daysBetween(lastDate, today) else 7
                val due = daysSince >= 7 || ((jsDow == 0 || jsDow == 1) && daysSince >= 5)
                val overdue = max(0, daysSince - 7)
                ReviewDueStatus(
                    isDue = due,
                    daysOverdue = overdue,
                    lastReviewDate = lastDate,
                    periodType = "weekly",
                    title = if (overdue > 2) "Weekly Review Overdue (${overdue}d)" else "Weekly Synthesis Due",
                    message = "Last completed ${if (lastDate.isNotBlank()) DateTimeUtils.getDayLabel(lastDate) else "recently"}. Align your focus domains."
                )
            }
        } else {
            if (latest == null) {
                val isMonthEnd = dom >= 27 || dom <= 3
                ReviewDueStatus(
                    isDue = isMonthEnd,
                    daysOverdue = 0,
                    lastReviewDate = null,
                    periodType = "monthly",
                    title = "Monthly Life Audit Due",
                    message = "Review 30-day macro trajectories, domain milestones, and physical conditioning."
                )
            } else {
                val lastDate = latest.weekEndDate.ifBlank {
                    if (latest.completedAt > 0) DateTimeUtils.formatEpochToLocalDate(latest.completedAt, zoneId) else ""
                }
                val daysSince = if (lastDate.isNotBlank()) DateTimeUtils.daysBetween(lastDate, today) else 30
                val due = daysSince >= 30 || ((dom >= 27 || dom <= 3) && daysSince >= 25)
                val overdue = max(0, daysSince - 30)
                ReviewDueStatus(
                    isDue = due,
                    daysOverdue = overdue,
                    lastReviewDate = lastDate,
                    periodType = "monthly",
                    title = if (overdue > 3) "Monthly Audit Overdue (${overdue}d)" else "Monthly Life Audit Due",
                    message = "Last monthly synthesis was $lastDate."
                )
            }
        }
    }

    fun computeRollingStreakRecap(
        state: AppState,
        daysCount: Int = 28,
        clock: Clock = Clock.systemDefaultZone(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): RollingStreakRecap {
        val safeDays = daysCount.coerceAtLeast(1)
        val dateList = (safeDays - 1 downTo 0).map { DateTimeUtils.daysAgoStr(it, clock) }
        val dateSet = dateList.toHashSet()

        val focusDates = HashSet<String>()
        state.connectedTimeBlocks.orEmpty().forEach {
            if (it.date in dateSet && (it.outcome == "completed" || (it.actualDurationMinutes ?: 0) > 0)) {
                focusDates.add(it.date)
            }
        }
        val readingDates = HashSet<String>()
        state.readingSessions.forEach {
            val d = it.date.ifBlank { DateTimeUtils.formatEpochToLocalDate(it.timestamp, zoneId) }
            if (d in dateSet) readingDates.add(d)
        }
        val courseDates = HashSet<String>()
        state.courseSessions.orEmpty().forEach {
            val d = it.date.ifBlank { DateTimeUtils.formatEpochToLocalDate(it.timestamp, zoneId) }
            if (d in dateSet) courseDates.add(d)
        }
        val taskDates = HashSet<String>()
        state.connectedTasks.orEmpty().forEach {
            if (it.status == "done") {
                val ts = it.completedAt ?: it.updatedAt
                if (ts > 0) {
                    val d = DateTimeUtils.formatEpochToLocalDate(ts, zoneId)
                    if (d in dateSet) taskDates.add(d)
                }
            }
        }
        val workoutDates = HashSet<String>()
        state.workoutSessions.forEach {
            val d = it.date.ifBlank { DateTimeUtils.formatEpochToLocalDate(it.timestamp, zoneId) }
            if (d in dateSet) workoutDates.add(d)
        }
        val habitCountByDate = HashMap<String, Int>()
        state.ev.forEach {
            val d = if (it.t > 0) DateTimeUtils.formatEpochToLocalDate(it.t, zoneId) else it.d
            if (d in dateSet) habitCountByDate[d] = (habitCountByDate[d] ?: 0) + 1
        }
        val journalDates = HashSet<String>()
        state.jr.forEach { if (it.d in dateSet) journalDates.add(it.d) }
        val reviewDates = HashSet<String>()
        state.weeklyReviews.forEach {
            val d = it.weekEndDate.ifBlank {
                if (it.completedAt > 0) DateTimeUtils.formatEpochToLocalDate(it.completedAt, zoneId) else ""
            }
            if (d in dateSet) reviewDates.add(d)
        }
        val activityDates = HashSet<String>()
        state.activityRecords.forEach { if (it.date in dateSet) activityDates.add(it.date) }

        val resultDays = ArrayList<DayStreakActivity>(dateList.size)
        for (dStr in dateList) {
            val pillars = mutableListOf<String>()
            var count = 0

            val hasFocus = dStr in focusDates
            val hasReading = dStr in readingDates
            val hasCourseStudy = dStr in courseDates
            val hasTasks = dStr in taskDates
            if (hasFocus || hasReading || hasCourseStudy || hasTasks) {
                pillars.add("Learn")
                if (hasFocus) count++
                if (hasReading) count++
                if (hasCourseStudy) count++
                if (hasTasks) count++
            }

            if (dStr in workoutDates) {
                pillars.add("Body")
                count++
            }

            val habitCount = habitCountByDate[dStr] ?: 0
            if (habitCount > 0) {
                pillars.add("Habit")
                count += habitCount
            }

            if (dStr in journalDates || dStr in reviewDates) {
                pillars.add("Mind")
                count++
            }

            if (pillars.isEmpty() && dStr in activityDates) {
                pillars.add("Activity")
                count++
            }

            val intensity = when {
                pillars.size >= 3 || count >= 5 -> 3
                pillars.size >= 2 || count >= 3 -> 2
                pillars.isNotEmpty() || count >= 1 -> 1
                else -> 0
            }
            resultDays.add(DayStreakActivity(dStr, intensity, count, pillars))
        }

        var currentStreak = 0
        var bestStreak = 0
        var tempStreak = 0
        var activeDays = 0
        for (day in resultDays) {
            if (day.intensity > 0) {
                activeDays++
                tempStreak++
                if (tempStreak > bestStreak) bestStreak = tempStreak
            } else {
                tempStreak = 0
            }
        }
        for (idx in resultDays.indices.reversed()) {
            if (resultDays[idx].intensity > 0) {
                currentStreak++
            } else {
                if (idx == resultDays.lastIndex) continue
                break
            }
        }
        val adherencePercent = ((activeDays.toDouble() / daysCount.coerceAtLeast(1)) * 100.0).roundToInt()
        return RollingStreakRecap(resultDays, currentStreak, bestStreak, activeDays, daysCount, adherencePercent)
    }

    fun generateReviewMarkdownExport(
        review: WeeklyReviewEntry,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val pName = if (review.periodType == "monthly") "Monthly" else "Weekly"
        val completedText = if (review.completedAt > 0L) {
            val zdt = Instant.ofEpochMilli(review.completedAt).atZone(zoneId)
            "${zdt.toLocalDate()} at ${"%02d:%02d".format(java.util.Locale.US, zdt.hour, zdt.minute)}"
        } else {
            review.weekEndDate
        }
        val sb = StringBuilder()
        sb.appendLine("# $pName Reflection & Synthesis")
        sb.appendLine("**Date Period:** ${review.weekStartDate} to ${review.weekEndDate}")
        sb.appendLine("**Completed On:** $completedText")
        sb.appendLine("**Vitality Rating:** ${review.vitalityRating ?: 4} / 5")
        sb.appendLine()

        val summary = review.summary
        if (summary != null) {
            sb.appendLine("## Quantitative Execution Snapshot")
            sb.appendLine()
            sb.appendLine("| Metric | Achieved Value |")
            sb.appendLine("| :--- | :--- |")
            sb.appendLine(
                "| **Deep Focus Time** | ${formatMinutesToHoursMinutes(summary.focusMinutesCompleted)} (${summary.focusCompletionRate}% of planned ${formatMinutesToHoursMinutes(summary.focusMinutesPlanned)}) |"
            )
            sb.appendLine("| **Tasks Completed** | ${summary.tasksCompletedCount} tasks |")
            sb.appendLine("| **Goals Reached** | ${summary.goalsCompletedCount} goals |")
            sb.appendLine("| **Habit Consistency** | ${summary.habitConsistencyPercent}% (Best rhythm: ${summary.bestHabitStreak} days) |")
            val volNote = summary.workoutVolumeKg?.let { " ($it kg volume)" } ?: ""
            sb.appendLine("| **Workouts Completed** | ${summary.workoutSessionsCount} sessions$volNote |")
            sb.appendLine("| **Pages Read** | ${summary.readingPagesCount} pages |")
            sb.appendLine(
                "| **Intentional Screen-Time** | ${summary.intentionalScreenTimePercent}% (${formatMinutesToHoursMinutes(summary.screenTimeMinutesTotal)} total) |"
            )
            sb.appendLine("| **Average Mood Score** | ${"%.1f".format(java.util.Locale.US, summary.averageMoodScore)} / 4.0 |")
            sb.appendLine()

            if (summary.domainMilestonesHit.isNotEmpty()) {
                sb.appendLine("### Transformation Domain Progress")
                summary.domainMilestonesHit.forEach { d ->
                    sb.appendLine("- **${d.domainName}**: ${d.count} completed milestones")
                }
                sb.appendLine()
            }
        }

        sb.appendLine("## Wins & Breakthroughs")
        sb.appendLine(review.winsText.ifBlank { "*(No wins recorded)*" })
        sb.appendLine()

        sb.appendLine("## Bottlenecks & Friction Points")
        if (review.frictionTags.isNotEmpty()) {
            sb.appendLine("**Friction Tags:** ${review.frictionTags.joinToString(", ")}")
            sb.appendLine()
        }
        sb.appendLine(review.frictionNotes.ifBlank { "*(No friction notes recorded)*" })
        sb.appendLine()

        sb.appendLine("## Forward Commitments for Next Period")
        review.focusDomainName?.takeIf { it.isNotBlank() }?.let { sb.appendLine("**Focus Domain:** $it") }
        review.focusSkillName?.takeIf { it.isNotBlank() }?.let { sb.appendLine("**Focus Skill:** $it") }
        sb.appendLine(review.nextPeriodCommitments?.takeIf { it.isNotBlank() } ?: "*(No forward commitments recorded)*")
        sb.appendLine()
        sb.appendLine("---")
        sb.append("*Generated by Cairn Offline Life Operating System • 100% On-Device Privacy Guaranteed*")
        return sb.toString()
    }
}
