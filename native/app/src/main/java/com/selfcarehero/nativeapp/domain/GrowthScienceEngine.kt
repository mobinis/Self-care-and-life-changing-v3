package com.selfcarehero.nativeapp.domain

import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CompoundingSparkPoint(
    val date: String,
    val value: Double,
    val normalizedY: Float
)

data class CompoundingAnalytics(
    val progressPct: Int,
    val activeDaysLogged: Int,
    val lallyAutomaticityPct: Int,
    val lallyStageLabel: String,
    val velocity7dPerDay: Double,
    val velocity30dPerDay: Double,
    val clear1PctMultiplier30d: Double,
    val clear1PctMultiplier365d: Double,
    val projected30dValue: Double,
    val estimatedDaysToTarget: Int?,
    val sparklinePoints: List<CompoundingSparkPoint>
)

data class SdtNeedsBalance(
    val autonomyVitalityPct: Int,
    val competencePct: Int,
    val relatednessPct: Int
)

data class TransformationScienceSummary(
    val totalDomains: Int,
    val measuredDomains: Int,
    val measuredPct: Int,
    val activeCyclesCount: Int,
    val completedCyclesCount: Int,
    val stageOfChange: String,
    val sdtNeeds: SdtNeedsBalance
)

data class TransformationPortfolioInsight(
    val avgCurrentScore: Double,
    val avgTargetScore: Double,
    val largestGapDomainId: String?,
    val largestGapDomainKey: String?,
    val largestGapDomainName: String?,
    val largestGapPoints: Int,
    val bottleneckArea: String,
    val bottleneckHint: String
)

data class ExplorationScienceSummary(
    val totalCount: Int,
    val exploringCount: Int,
    val committedCount: Int,
    val explorationSharePct: Int,
    val ambidexterityLabel: String,
    val totalQuestions: Int,
    val resolvedQuestions: Int,
    val curiosityClosurePct: Int
)

data class MemoryRetentionScienceSummary(
    val totalItems: Int,
    val dueNowCount: Int,
    val meanEaseFactor: Double,
    val retentionIndexPct: Int,
    val earlyCount: Int,
    val retainedCount: Int,
    val durableCount: Int,
    val retainedRatioPct: Int
)

data class GrowthEcosystemSynergy(
    val virtuesUpheldToday: Int,
    val virtueWeeklyAdherencePct: Int,
    val journalCountToday: Int,
    val dueRecallCount: Int,
    val retentionIndexPct: Int,
    val compoundingMetricsCount: Int,
    val avgCompoundingProgressPct: Int,
    val explorationCount: Int,
    val activeCyclesCount: Int,
    val synergyScorePct: Int
)

object GrowthScienceEngine {

    private val VITALITY_KEYS = setOf("health", "vitality", "body", "sleep", "diet", "mindset", "resilience")
    private val COMPETENCE_KEYS = setOf("career", "focus", "learning", "wealth", "systems", "execution", "build", "intellect")
    private val RELATEDNESS_KEYS = setOf("relationships", "character", "creativity", "environment", "joy", "contribution")

    fun computeCompoundingAnalytics(
        metric: CompoundingMetric,
        todayStr: String = DateTimeUtils.todayStr()
    ): CompoundingAnalytics {
        val target = if (metric.targetValue.isFinite()) max(1.0, metric.targetValue) else 1.0
        val current = if (metric.currentValue.isFinite()) max(0.0, metric.currentValue) else 0.0
        val baseline = if (metric.baselineValue.isFinite()) max(0.0, metric.baselineValue) else 0.0
        val rawPct = (current / target) * 100.0
        val progressPct = if (rawPct.isFinite()) rawPct.roundToInt().coerceIn(0, 100) else 0

        val history = metric.cumulativeHistory
        val activeDaysLogged = history.mapNotNull { it.date.takeIf { d -> d.isNotBlank() } }.toSet().size
        val lallyRaw = if (activeDaysLogged <= 0) 0.0 else (1.0 - exp(-activeDaysLogged / 22.0)) * 100.0
        val lallyAutomaticityPct = lallyRaw.roundToInt().coerceIn(0, 100)
        val lallyStageLabel = when {
            activeDaysLogged >= 50 -> "Automatic"
            activeDaysLogged >= 21 -> "Stabilizing"
            activeDaysLogged >= 7 -> "Building Groove"
            else -> "Initiating"
        }

        val start7d = DateTimeUtils.addDays(todayStr, -6)
        val start30d = DateTimeUtils.addDays(todayStr, -29)
        var delta7d = 0.0
        var delta30d = 0.0
        history.forEach { pt ->
            if (pt.date.isNotBlank()) {
                if (pt.date in start7d..todayStr) delta7d += pt.delta
                if (pt.date in start30d..todayStr) delta30d += pt.delta
            }
        }

        val velocity7dPerDay = ((delta7d / 7.0) * 100.0).roundToInt() / 100.0
        val velocity30dPerDay = ((delta30d / 30.0) * 100.0).roundToInt() / 100.0
        val bestVelocity = if (velocity7dPerDay > 0.0) velocity7dPerDay else velocity30dPerDay

        val remaining = max(0.0, target - current)
        val estimatedDaysToTarget = when {
            remaining == 0.0 -> 0
            bestVelocity > 0.0 -> ceil(remaining / bestVelocity).toInt()
            else -> null
        }

        val projected30dValue = (((current + bestVelocity * 30.0) * 10.0).roundToInt()) / 10.0

        val rawSeries = when {
            history.size >= 2 -> history.takeLast(14).map { it.date to it.value }
            history.size == 1 -> listOf("Start" to baseline, history[0].date to history[0].value)
            else -> listOf("Start" to baseline, todayStr to current)
        }
        val maxVal = max(1.0, max(baseline, rawSeries.maxOfOrNull { it.second } ?: 1.0))
        val sparkline = rawSeries.map { (d, v) ->
            CompoundingSparkPoint(
                date = d,
                value = v,
                normalizedY = (v / maxVal).toFloat().coerceIn(0f, 1f)
            )
        }

        return CompoundingAnalytics(
            progressPct = progressPct,
            activeDaysLogged = activeDaysLogged,
            lallyAutomaticityPct = lallyAutomaticityPct,
            lallyStageLabel = lallyStageLabel,
            velocity7dPerDay = velocity7dPerDay,
            velocity30dPerDay = velocity30dPerDay,
            clear1PctMultiplier30d = 1.35,
            clear1PctMultiplier365d = 37.78,
            projected30dValue = projected30dValue,
            estimatedDaysToTarget = estimatedDaysToTarget,
            sparklinePoints = sparkline
        )
    }

    fun computeTransformationScience(
        domains: List<TransformationDomain>,
        cycles: List<TransformationCycle>,
        goals: List<ConnectedGoal>
    ): TransformationScienceSummary {
        val totalDomains = domains.size
        val measuredDomains = domains.count { it.baseline.status == "measured" }
        val measuredPct = if (totalDomains > 0) ((measuredDomains.toDouble() / totalDomains) * 100.0).roundToInt() else 0
        val activeCyclesCount = cycles.count { it.status == "active" }
        val completedCyclesCount = cycles.count { it.status == "completed" }

        var vitTotal = 0
        var vitReady = 0
        var compTotal = 0
        var compReady = 0
        var relTotal = 0
        var relReady = 0

        domains.forEach { d ->
            val key = d.key.lowercase()
            val hasActivity = d.baseline.status == "measured" ||
                d.goalIds.isNotEmpty() ||
                d.habitIds.isNotEmpty() ||
                d.skillIds.isNotEmpty()
            when {
                key in VITALITY_KEYS -> {
                    vitTotal++
                    if (hasActivity) vitReady++
                }
                key in RELATEDNESS_KEYS -> {
                    relTotal++
                    if (hasActivity) relReady++
                }
                key in COMPETENCE_KEYS || key.isNotEmpty() -> {
                    compTotal++
                    if (hasActivity) compReady++
                }
            }
        }

        val activeGoalsCount = goals.count { it.status == "active" || it.status == "completed" }
        val stageOfChange = when {
            completedCyclesCount >= 1 && (activeCyclesCount >= 1 || measuredDomains >= 5) -> "Maintenance"
            activeCyclesCount >= 1 || activeGoalsCount >= 2 -> "Action"
            measuredDomains >= 1 || activeGoalsCount >= 1 -> "Preparation"
            else -> "Contemplation"
        }

        return TransformationScienceSummary(
            totalDomains = totalDomains,
            measuredDomains = measuredDomains,
            measuredPct = measuredPct,
            activeCyclesCount = activeCyclesCount,
            completedCyclesCount = completedCyclesCount,
            stageOfChange = stageOfChange,
            sdtNeeds = SdtNeedsBalance(
                autonomyVitalityPct = if (vitTotal > 0) ((vitReady.toDouble() / vitTotal) * 100.0).roundToInt() else 0,
                competencePct = if (compTotal > 0) ((compReady.toDouble() / compTotal) * 100.0).roundToInt() else 0,
                relatednessPct = if (relTotal > 0) ((relReady.toDouble() / relTotal) * 100.0).roundToInt() else 0
            )
        )
    }

    fun computeTransformationPortfolioInsight(
        domains: List<TransformationDomain>,
        cycles: List<TransformationCycle>,
        goals: List<ConnectedGoal>
    ): TransformationPortfolioInsight {
        if (domains.isEmpty()) {
            return TransformationPortfolioInsight(
                avgCurrentScore = 0.0,
                avgTargetScore = 0.0,
                largestGapDomainId = null,
                largestGapDomainKey = null,
                largestGapDomainName = null,
                largestGapPoints = 0,
                bottleneckArea = "Energy & Vitality",
                bottleneckHint = "Assess your first life domain to spotlight your highest-leverage focus."
            )
        }
        val science = computeTransformationScience(domains, cycles, goals)
        val avgCurr = ((domains.sumOf { it.baseline.currentScore.coerceIn(0, 10) }.toDouble() / domains.size) * 10.0).roundToInt() / 10.0
        val avgTgt = ((domains.sumOf { it.baseline.targetScore.coerceIn(0, 10) }.toDouble() / domains.size) * 10.0).roundToInt() / 10.0

        val largestGap = domains.maxByOrNull {
            (it.baseline.targetScore - it.baseline.currentScore).coerceAtLeast(0)
        }
        val gapPts = largestGap?.let { (it.baseline.targetScore - it.baseline.currentScore).coerceAtLeast(0) } ?: 0

        val pillars = listOf(
            "Energy & Vitality" to science.sdtNeeds.autonomyVitalityPct,
            "Capability & Systems" to science.sdtNeeds.competencePct,
            "Connection & Craft" to science.sdtNeeds.relatednessPct
        )
        val lowest = pillars.minByOrNull { it.second } ?: ("Energy & Vitality" to 0)
        val spread = (pillars.maxOf { it.second } - lowest.second).coerceAtLeast(0)

        val (area, hint) = when {
            science.measuredDomains == 0 -> "Baseline Needed" to
                "Tap any domain below to score where you stand today (1–10) and set a realistic 90-day target."
            spread < 12 && lowest.second >= 60 -> "Balanced Portfolio" to
                "Your foundational pillars are balanced (${lowest.second}%+ across pillars). Keep compounding your active cycle."
            lowest.first == "Energy & Vitality" -> "Energy & Vitality" to
                "Sleep, recovery, and physical energy govern follow-through everywhere else. Anchor one steady health stone."
            lowest.first == "Connection & Craft" -> "Connection & Craft" to
                "Relationships, character, or creative renewal lag behind execution. Schedule one restorative connection block."
            else -> "Capability & Systems" to
                "Clarify concrete systems, skills, or focus blocks so intent translates reliably into weekly action."
        }

        return TransformationPortfolioInsight(
            avgCurrentScore = avgCurr,
            avgTargetScore = avgTgt,
            largestGapDomainId = largestGap?.id,
            largestGapDomainKey = largestGap?.key,
            largestGapDomainName = largestGap?.name,
            largestGapPoints = gapPts,
            bottleneckArea = area,
            bottleneckHint = hint
        )
    }

    fun computeExplorationScience(items: List<ExplorationItem>): ExplorationScienceSummary {
        var exploring = 0
        var committed = 0
        var totalQ = 0
        var resolvedQ = 0
        items.forEach { item ->
            if (item.status == "idea" || item.status == "researching") exploring++
            else if (item.status != "abandoned") committed++
            totalQ += item.researchQuestions.size
            resolvedQ += item.researchQuestions.count { it.resolved }
        }
        val activeTotal = exploring + committed
        val sharePct = if (activeTotal > 0) ((exploring.toDouble() / activeTotal) * 100.0).roundToInt() else 0
        val label = when {
            activeTotal == 0 -> "Fresh Canvas"
            sharePct >= 70 -> "High Exploration"
            sharePct <= 30 -> "High Execution"
            else -> "Balanced Ambidexterity"
        }
        val closurePct = if (totalQ > 0) ((resolvedQ.toDouble() / totalQ) * 100.0).roundToInt() else 0
        return ExplorationScienceSummary(
            totalCount = items.size,
            exploringCount = exploring,
            committedCount = committed,
            explorationSharePct = sharePct,
            ambidexterityLabel = label,
            totalQuestions = totalQ,
            resolvedQuestions = resolvedQ,
            curiosityClosurePct = closurePct
        )
    }

    fun computeMemoryRetentionScience(
        items: List<LearnedItem>,
        todayStr: String = DateTimeUtils.todayStr()
    ): MemoryRetentionScienceSummary {
        if (items.isEmpty()) {
            return MemoryRetentionScienceSummary(0, 0, 2.5, 0, 0, 0, 0, 0)
        }
        var dueNow = 0
        var efSum = 0.0
        var retSum = 0.0
        var early = 0
        var retained = 0
        var durable = 0

        items.forEach { item ->
            if (SpacedRepetitionEngine.isLearnedItemDue(item, todayStr)) dueNow++
            val ef = if (item.easeFactor.isFinite() && item.easeFactor > 0.0) item.easeFactor.coerceIn(1.3, 5.0) else 2.5
            efSum += ef
            val reps = max(0, item.repetitions)
            val interval = item.intervalDays.coerceIn(1, 3650)
            val stability = max(1.5, interval * (ef / 2.2))
            val overdue = if (item.nextReviewDate.isNotBlank() && item.nextReviewDate < todayStr) {
                max(0, DateTimeUtils.daysBetween(item.nextReviewDate, todayStr))
            } else 0
            val baseStrength = if (reps == 0) 0.45 else min(0.98, 0.62 + reps * 0.08)
            val retrRaw = baseStrength * exp(-overdue / stability)
            val retr = if (retrRaw.isFinite()) retrRaw.coerceIn(0.1, 1.0) else 0.1
            retSum += retr
            when (item.masteryLevel) {
                "mastered" -> durable++
                "deep", "retained" -> retained++
                else -> early++
            }
        }

        val total = items.size
        val meanEf = ((efSum / total).let { if (it.isFinite()) it else 2.5 } * 100.0).roundToInt() / 100.0
        val retIdx = ((retSum / total).let { if (it.isFinite()) it else 0.0 } * 100.0).roundToInt().coerceIn(0, 100)
        val retainedPct = (((retained + durable).toDouble() / total) * 100.0).roundToInt().coerceIn(0, 100)

        return MemoryRetentionScienceSummary(
            totalItems = total,
            dueNowCount = dueNow,
            meanEaseFactor = meanEf,
            retentionIndexPct = retIdx,
            earlyCount = early,
            retainedCount = retained,
            durableCount = durable,
            retainedRatioPct = retainedPct
        )
    }

    fun computeGrowthEcosystemSynergy(
        appState: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): GrowthEcosystemSynergy {
        val matrix = VirtueEngine.buildFranklinWeeklyMatrix(appState.virtueRecords, todayStr)
        val todayVirtues = appState.virtueRecords.orEmpty().firstOrNull { it.date == todayStr }?.virtues.orEmpty()
        val virtuesToday = todayVirtues.values.count { it }
        val mem = computeMemoryRetentionScience(appState.learnedItems.orEmpty(), todayStr)
        val compList = appState.compoundingMetrics.orEmpty()
        val avgComp = if (compList.isEmpty()) 0 else {
            (compList.sumOf { m ->
                ((max(0.0, m.currentValue) / max(1.0, m.targetValue)) * 100.0).roundToInt().coerceIn(0, 100)
            } / compList.size)
        }
        val journalToday = appState.jr.count { it.d == todayStr }
        val activeCycles = appState.transformationCycles.orEmpty().count { it.status == "active" }
        val expCount = appState.explorationItems.orEmpty().size

        val vScore = min(25, ((matrix.adherencePct / 100.0) * 25.0).roundToInt())
        val rScore = if (mem.totalItems > 0) min(25, ((mem.retentionIndexPct / 100.0) * 25.0).roundToInt()) else 0
        val cScore = if (compList.isNotEmpty()) min(25, ((avgComp / 100.0) * 25.0).roundToInt()) else 0
        val pScore = (if (journalToday > 0) 10 else 0) + (if (activeCycles > 0) 10 else 0) + (if (expCount > 0) 5 else 0)

        return GrowthEcosystemSynergy(
            virtuesUpheldToday = virtuesToday,
            virtueWeeklyAdherencePct = matrix.adherencePct,
            journalCountToday = journalToday,
            dueRecallCount = mem.dueNowCount,
            retentionIndexPct = mem.retentionIndexPct,
            compoundingMetricsCount = compList.size,
            avgCompoundingProgressPct = avgComp,
            explorationCount = expCount,
            activeCyclesCount = activeCycles,
            synergyScorePct = min(100, vScore + rScore + cScore + pScore)
        )
    }
}
