package com.selfcarehero.nativeapp.domain

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class FocusSessionOutcome(val id: String, val label: String) {
    COMPLETED("completed", "Completed"),
    PARTLY_DONE("partly_done", "Partly done"),
    INTERRUPTED("interrupted", "Interrupted");

    companion object {
        fun fromId(raw: String?): FocusSessionOutcome {
            return entries.firstOrNull { it.id == raw } ?: COMPLETED
        }
    }
}

data class FocusRewardResult(
    val xp: Int,
    val coins: Int
)

data class WoopSummaryResult(
    val isComplete: Boolean,
    val ifThenStatement: String?,
    val outcomeText: String?
)

object FocusSessionEngine {

    fun calculateFocusRewards(
        durationMinutes: Int,
        outcome: FocusSessionOutcome
    ): FocusRewardResult {
        val baseMinutes = max(5, durationMinutes)
        return when (outcome) {
            FocusSessionOutcome.COMPLETED -> FocusRewardResult(
                xp = min(60, (baseMinutes * 0.5).roundToInt() + 15),
                coins = min(10, max(3, (baseMinutes / 15.0).roundToInt()))
            )
            FocusSessionOutcome.PARTLY_DONE -> FocusRewardResult(
                xp = max(5, (baseMinutes * 0.3).roundToInt()),
                coins = max(1, (baseMinutes / 30.0).roundToInt())
            )
            FocusSessionOutcome.INTERRUPTED -> FocusRewardResult(xp = 5, coins = 0)
        }
    }

    fun computePlannedVsActualComparison(
        plannedDurationMinutes: Int,
        actualDurationMinutes: Int,
        outcome: String = "completed",
        userNotes: String? = null
    ): PlannedVsActualComparison {
        val diff = actualDurationMinutes - plannedDurationMinutes
        val diffLabel = when {
            diff < 0 -> "${abs(diff)}m under planned duration"
            diff > 0 -> "${diff}m over planned duration"
            else -> "On schedule"
        }
        val cleanNotes = userNotes?.trim()?.takeIf { it.isNotEmpty() } ?: "None"
        return PlannedVsActualComparison(
            plannedDurationMinutes = plannedDurationMinutes,
            actualDurationMinutes = actualDurationMinutes,
            differenceMinutes = diff,
            differenceLabel = diffLabel,
            outcome = outcome.ifBlank { "completed" },
            notes = cleanNotes
        )
    }

    /**
     * Formats optional WOOP (Wish, Outcome, Obstacle, Plan — Oettingen, 2014)
     * into a concise implementation intention string.
     */
    fun buildWoopImplementationIntention(
        woopOutcome: String? = null,
        woopObstacle: String? = null,
        woopPlan: String? = null
    ): WoopSummaryResult {
        val outcome = woopOutcome.orEmpty().trim()
        val obstacle = woopObstacle.orEmpty().trim()
        val plan = woopPlan.orEmpty().trim()
        val ifThen = if (obstacle.isNotEmpty() && plan.isNotEmpty()) {
            "If \"$obstacle\", then I will \"$plan\"."
        } else {
            null
        }
        return WoopSummaryResult(
            isComplete = outcome.isNotEmpty() && obstacle.isNotEmpty() && plan.isNotEmpty(),
            ifThenStatement = ifThen,
            outcomeText = outcome.ifBlank { null }
        )
    }

    /**
     * Recommends an ultradian/vigilance restorative break proportional to focused session minutes.
     * Grounded in Kleitman (1963) Basic Rest-Activity Cycle and Ariga & Lleras (2011).
     */
    fun getRestorativeBreakRecommendation(minutesCompleted: Int): RestorativeBreakRecommendation {
        return HabitAutomaticityAndCbtEngine.getRestorativeBreakRecommendation(minutesCompleted)
    }
}

