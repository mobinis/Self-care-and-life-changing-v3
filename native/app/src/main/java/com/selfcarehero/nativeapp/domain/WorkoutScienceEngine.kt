package com.selfcarehero.nativeapp.domain

import java.time.ZoneId
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class MajorMuscleGroup(val id: String, val label: String) {
    CHEST("chest", "Chest"),
    BACK("back", "Back"),
    SHOULDERS("shoulders", "Shoulders"),
    ARMS("arms", "Arms"),
    CORE("core", "Core"),
    LEGS("legs", "Legs")
}

enum class WeeklyStimulusZone(val id: String, val label: String) {
    UNTRAINED("untrained", "Fresh (0 sets)"),
    MAINTENANCE_1_3("maintenance_1_3", "Light / Maintenance (1–3)"),
    BUILDING_4_9("building_4_9", "Building (4–9)"),
    OPTIMAL_10_20("optimal_10_20", "Target Zone (10–20)"),
    HIGH_20_PLUS("high_20_plus", "High Volume (20+)")
}

data class MuscleGroupVolumeSummary(
    val group: MajorMuscleGroup,
    val label: String,
    val weeklySets: Int,
    val stimulusZone: WeeklyStimulusZone,
    val zoneLabel: String
)

data class WeeklyMuscleBalanceReport(
    val groups: List<MuscleGroupVolumeSummary>,
    val activeStrengthDays: Int,
    val meetsWhoStrengthGuideline: Boolean,
    val pushSets: Int,
    val pullSets: Int,
    val pushPullRatio: Double?,
    val pushPullGuidance: String,
    val whoSummary: String
)

enum class RpeIntensityZone(val id: String) {
    WARMUP("warmup"),
    PRODUCTIVE_RIR("productive_rir"),
    HEAVY_NEAR_FAILURE("heavy_near_failure"),
    MAX_EFFORT("max_effort")
}

data class RpeAutoregulationGuidance(
    val rpe: Double,
    val rirLabel: String,
    val intensityZone: RpeIntensityZone,
    val guidance: String
)

/**
 * Pure 7-day calisthenics & resistance balance evaluator grounded in:
 * - WHO (2020) muscle-strengthening guidelines (>= 2 days/week across major muscle groups)
 * - Schoenfeld et al. (2017) weekly set volume-hypertrophy dose-response (10-20 sets/wk optimal, 4-9 building)
 * - Structural Push:Pull balance ratio to attenuate anterior shoulder dominance
 * - Helms et al. (2016) & Zourdos et al. (2016) RIR-based RPE autoregulation
 */
object WorkoutScienceEngine {

    private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L
    private const val ONE_DAY_MS = 24L * 60L * 60L * 1000L

    fun evaluateWeeklyMuscleBalance(
        sessions: List<WorkoutSessionRecord>,
        nowMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WeeklyMuscleBalanceReport {
        val cutoffMs = nowMs - SEVEN_DAYS_MS
        val recent = sessions.filter { it.timestamp in cutoffMs..(nowMs + ONE_DAY_MS) }

        val activeDates = linkedSetOf<String>()
        val rawCounts = mutableMapOf<MajorMuscleGroup, Int>().apply {
            MajorMuscleGroup.entries.forEach { put(it, 0) }
        }

        var pushSets = 0
        var pullSets = 0

        for (session in recent) {
            var sessionHadCompletedSet = false
            for (exLog in session.exercises) {
                val completedSets = exLog.sets.count { it.isCompleted }
                if (completedSets == 0) continue
                sessionHadCompletedSet = true

                val name = exLog.exerciseName.lowercase()
                val pattern = exLog.pattern.lowercase()

                when {
                    pattern == "push" || name.contains("push") || name.contains("dip") ||
                        name.contains("press") || name.contains("chest") -> {
                        pushSets += completedSets
                        rawCounts[MajorMuscleGroup.CHEST] = rawCounts.getValue(MajorMuscleGroup.CHEST) + completedSets
                        rawCounts[MajorMuscleGroup.SHOULDERS] = rawCounts.getValue(MajorMuscleGroup.SHOULDERS) + ceil(completedSets * 0.7).toInt()
                        rawCounts[MajorMuscleGroup.ARMS] = rawCounts.getValue(MajorMuscleGroup.ARMS) + ceil(completedSets * 0.8).toInt()
                    }
                    pattern == "pull" || name.contains("pull") || name.contains("chin") || name.contains("row") -> {
                        pullSets += completedSets
                        rawCounts[MajorMuscleGroup.BACK] = rawCounts.getValue(MajorMuscleGroup.BACK) + completedSets
                        rawCounts[MajorMuscleGroup.ARMS] = rawCounts.getValue(MajorMuscleGroup.ARMS) + ceil(completedSets * 0.7).toInt()
                    }
                    pattern == "legs" || name.contains("squat") || name.contains("lunge") || name.contains("jump") -> {
                        rawCounts[MajorMuscleGroup.LEGS] = rawCounts.getValue(MajorMuscleGroup.LEGS) + completedSets
                    }
                    pattern == "core" || name.contains("plank") || name.contains("hollow") ||
                        name.contains("crunch") || name.contains("leg raise") -> {
                        rawCounts[MajorMuscleGroup.CORE] = rawCounts.getValue(MajorMuscleGroup.CORE) + completedSets
                    }
                    else -> {
                        rawCounts[MajorMuscleGroup.CORE] = rawCounts.getValue(MajorMuscleGroup.CORE) + ceil(completedSets * 0.5).toInt()
                    }
                }
            }
            if (sessionHadCompletedSet) {
                val dStr = session.date.ifBlank { DateTimeUtils.formatEpochToLocalDate(session.timestamp, zoneId) }
                activeDates.add(dStr)
            }
        }

        val groups = MajorMuscleGroup.entries.map { group ->
            val sets = rawCounts.getValue(group)
            val zone = classifyZone(sets)
            MuscleGroupVolumeSummary(
                group = group,
                label = group.label,
                weeklySets = sets,
                stimulusZone = zone,
                zoneLabel = zone.label
            )
        }

        val activeStrengthDays = activeDates.size
        val meetsWho = activeStrengthDays >= 2

        var pushPullRatio: Double? = null
        val pushPullGuidance = when {
            pushSets > 0 && pullSets > 0 -> {
                val ratio = ((pushSets.toDouble() / pullSets.toDouble()) * 100.0).roundToInt() / 100.0
                pushPullRatio = ratio
                when {
                    ratio > 1.5 -> "Push-heavy week ($pushSets:$pullSets). Add rows or pull-ups to balance scapular posture."
                    ratio < 0.65 -> "Pull-heavy week ($pushSets:$pullSets). Add pressing movements for balanced upper-body load."
                    else -> "Balanced Push:Pull ratio ($pushSets:$pullSets) supporting joint stability."
                }
            }
            pushSets > 0 && pullSets == 0 ->
                "$pushSets push sets logged with 0 pull sets this week — pair with rows or scapular pulls."
            pullSets > 0 && pushSets == 0 ->
                "$pullSets pull sets logged with 0 push sets this week — pair with push-ups or dips when ready."
            else ->
                "Log push and pull sets to track structural shoulder balance."
        }

        val coveredGroups = groups.count { it.weeklySets > 0 }
        val whoSummary = if (meetsWho) {
            "WHO 2+ strength days met (${activeStrengthDays}d • $coveredGroups/6 groups stimulated)."
        } else {
            "$activeStrengthDays/2 weekly strength days logged ($coveredGroups/6 muscle groups)."
        }

        return WeeklyMuscleBalanceReport(
            groups = groups,
            activeStrengthDays = activeStrengthDays,
            meetsWhoStrengthGuideline = meetsWho,
            pushSets = pushSets,
            pullSets = pullSets,
            pushPullRatio = pushPullRatio,
            pushPullGuidance = pushPullGuidance,
            whoSummary = whoSummary
        )
    }

    private fun classifyZone(sets: Int): WeeklyStimulusZone = when {
        sets <= 0 -> WeeklyStimulusZone.UNTRAINED
        sets <= 3 -> WeeklyStimulusZone.MAINTENANCE_1_3
        sets <= 9 -> WeeklyStimulusZone.BUILDING_4_9
        sets <= 20 -> WeeklyStimulusZone.OPTIMAL_10_20
        else -> WeeklyStimulusZone.HIGH_20_PLUS
    }

    fun getRpeAutoregulationGuidance(rpe: Double): RpeAutoregulationGuidance {
        val clamped = if (rpe.isFinite()) rpe.coerceIn(5.0, 10.0) else 7.0
        return when {
            clamped < 6.0 -> RpeAutoregulationGuidance(
                rpe = clamped,
                rirLabel = "4+ reps in reserve",
                intensityZone = RpeIntensityZone.WARMUP,
                guidance = "Technical practice & blood-flow zone — low systemic fatigue."
            )
            clamped <= 8.5 -> {
                val rir = maxOf(1.5, ((10.0 - clamped) * 10.0).roundToInt() / 10.0)
                RpeAutoregulationGuidance(
                    rpe = clamped,
                    rirLabel = "$rir reps in reserve",
                    intensityZone = RpeIntensityZone.PRODUCTIVE_RIR,
                    guidance = "Optimal hypertrophy/strength zone (1.5–4 RIR): high stimulus with recoverable fatigue."
                )
            }
            clamped < 10.0 -> {
                val rir = ((10.0 - clamped) * 10.0).roundToInt() / 10.0
                RpeAutoregulationGuidance(
                    rpe = clamped,
                    rirLabel = "$rir rep in reserve",
                    intensityZone = RpeIntensityZone.HEAVY_NEAR_FAILURE,
                    guidance = "High neural demand — prioritize full 2–3 min rest and clean form."
                )
            }
            else -> RpeAutoregulationGuidance(
                rpe = 10.0,
                rirLabel = "0 reps in reserve (Limit)",
                intensityZone = RpeIntensityZone.MAX_EFFORT,
                guidance = "Max effort limit — reserve for testing or final set to manage recovery."
            )
        }
    }
}
