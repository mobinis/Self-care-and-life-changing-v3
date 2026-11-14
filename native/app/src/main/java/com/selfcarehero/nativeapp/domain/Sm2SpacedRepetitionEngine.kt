package com.selfcarehero.nativeapp.domain

import java.time.Clock
import kotlin.math.max
import kotlin.math.roundToInt

data class SM2State(
    val repetitions: Int = 0,
    val intervalDays: Int = 1,
    val easeFactor: Double = 2.5,
    val lastReviewDate: String = "",
    val nextReviewDate: String = ""
)

data class SM2CalculationResult(
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val nextReviewDate: String,
    val isDue: Boolean = false
)

data class SM2ReviewInput(
    val grade: Int, // 0..5
    val repetitions: Int = 0,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 1
)

data class SM2ReviewOutput(
    val repetitions: Int,
    val easeFactor: Double,
    val intervalDays: Int,
    val nextReviewDate: String,
    val masteryLevel: String // 'seedling' | 'familiar' | 'retained' | 'deep' | 'mastered'
)

data class MasteryMetadata(
    val label: String,
    val description: String,
    val colorHex: String,
    val icon: String
)

object SM2Algorithm {
    fun calculate(
        previous: SM2State = SM2State(),
        grade: Int,
        clock: Clock = Clock.systemDefaultZone()
    ): SM2CalculationResult {
        val clampedGrade = grade.coerceIn(0, 5)
        var repetitions = previous.repetitions
        var intervalDays = if (previous.intervalDays <= 0) 1 else previous.intervalDays
        var easeFactor = if (previous.easeFactor <= 0.0) 2.5 else previous.easeFactor

        val qDiff = 5 - clampedGrade
        val rawEf = easeFactor + (0.1 - qDiff * (0.08 + qDiff * 0.02))
        val roundedEf = (rawEf * 100.0).roundToInt() / 100.0
        easeFactor = max(1.3, roundedEf)

        if (clampedGrade >= 3) {
            intervalDays = when (repetitions) {
                0 -> 1
                1 -> 6
                else -> (intervalDays * easeFactor).roundToInt()
            }
            repetitions += 1
        } else {
            repetitions = 0
            intervalDays = 1
        }

        val nextReviewDate = DateTimeUtils.daysFromNowStr(intervalDays, clock)
        return SM2CalculationResult(
            repetitions = repetitions,
            intervalDays = intervalDays,
            easeFactor = easeFactor,
            nextReviewDate = nextReviewDate,
            isDue = false
        )
    }

    fun isCardDue(nextReviewDate: String?, clock: Clock = Clock.systemDefaultZone()): Boolean {
        if (nextReviewDate.isNullOrBlank()) return true
        return nextReviewDate <= DateTimeUtils.todayStr(clock)
    }
}

object SpacedRepetitionEngine {
    fun calculateSM2(
        input: SM2ReviewInput,
        fromDateStr: String? = null,
        clock: Clock = Clock.systemDefaultZone()
    ): SM2ReviewOutput {
        val baseDate = fromDateStr ?: DateTimeUtils.todayStr(clock)
        var nextRepetitions = input.repetitions
        var nextInterval = input.intervalDays

        val q = input.grade.coerceIn(0, 5)
        var newEase = input.easeFactor + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))
        if (newEase < 1.3) newEase = 1.3
        newEase = (newEase * 100.0).roundToInt() / 100.0

        if (q >= 3) {
            nextInterval = when (nextRepetitions) {
                0 -> 1
                1 -> 6
                else -> (input.intervalDays * newEase).roundToInt()
            }
            nextRepetitions += 1
        } else {
            nextRepetitions = 0
            nextInterval = 1
        }

        if (nextInterval < 1) nextInterval = 1
        val nextDate = DateTimeUtils.addDays(baseDate, nextInterval)

        val masteryLevel = when {
            nextRepetitions >= 6 || nextInterval >= 60 -> "mastered"
            nextRepetitions >= 4 || nextInterval >= 21 -> "deep"
            nextRepetitions >= 2 || nextInterval >= 6 -> "retained"
            nextRepetitions == 1 -> "familiar"
            else -> "seedling"
        }

        return SM2ReviewOutput(
            repetitions = nextRepetitions,
            easeFactor = newEase,
            intervalDays = nextInterval,
            nextReviewDate = nextDate,
            masteryLevel = masteryLevel
        )
    }

    fun isLearnedItemDue(
        item: LearnedItem,
        todayStr: String? = null,
        clock: Clock = Clock.systemDefaultZone()
    ): Boolean {
        val currentDay = todayStr ?: DateTimeUtils.todayStr(clock)
        if (item.nextReviewDate.isBlank()) return true
        return item.nextReviewDate <= currentDay
    }

    fun getDueLearnedItems(
        items: List<LearnedItem>,
        todayStr: String? = null,
        clock: Clock = Clock.systemDefaultZone()
    ): List<LearnedItem> {
        val currentDay = todayStr ?: DateTimeUtils.todayStr(clock)
        return items.filter { isLearnedItemDue(it, currentDay, clock) }
    }

    fun getMasteryMetadata(level: String): MasteryMetadata {
        return when (level) {
            "mastered" -> MasteryMetadata("Mastered", "Deeply crystallized & instinctual", "#10B981", "💎")
            "deep" -> MasteryMetadata("Deeply Learned", "Strong retention across long intervals", "#3B82F6", "🧠")
            "retained" -> MasteryMetadata("Retained", "Solid recall with growing spacing", "#F59E0B", "🌱")
            "familiar" -> MasteryMetadata("Familiar", "Initial review passed", "#EA580C", "🌿")
            else -> MasteryMetadata("Seedling", "Newly captured or needing review reinforcement", "#71717A", "🌱")
        }
    }

    fun createDefaultLearnedItem(
        id: String,
        title: String = "Untitled Insight",
        pillarId: String = "learn",
        category: String = "General",
        takeaway: String = "",
        sourceTitle: String = "",
        sourceType: String = "experience",
        tags: List<String> = emptyList(),
        recallPrompt: String = "",
        recallAnswer: String = "",
        nextReviewDate: String? = null,
        clock: Clock = Clock.systemDefaultZone(),
        nowMs: Long = clock.millis()
    ): LearnedItem {
        val today = DateTimeUtils.todayStr(clock)
        return LearnedItem(
            id = id,
            title = title,
            pillarId = pillarId,
            category = category,
            takeaway = takeaway,
            sourceTitle = sourceTitle,
            sourceType = sourceType,
            tags = tags,
            recallPrompt = recallPrompt,
            recallAnswer = recallAnswer,
            repetitions = 0,
            easeFactor = 2.5,
            intervalDays = 1,
            nextReviewDate = nextReviewDate ?: today,
            masteryLevel = "seedling",
            isFavorite = false,
            createdAt = nowMs,
            updatedAt = nowMs
        )
    }
}
