package com.selfcarehero.nativeapp.domain

import java.time.Clock

enum class FeynmanPromptModeId(val id: String) {
    DEFINITION("definition"),
    EXPLAIN_SIMPLY("explain_simply"),
    WHY("why"),
    HOW("how"),
    EXAMPLE("example"),
    NON_EXAMPLE("non_example"),
    COMPARE("compare"),
    CAUSE_EFFECT("cause_effect"),
    MISCONCEPTION("misconception"),
    APPLY("apply"),
    PREDICT_CHANGE("predict_change"),
    CORRECT_ERROR("correct_error"),
    EVIDENCE("evidence"),
    TEACH_BACK("teach_back"),
    ONE_MINUTE("one_minute"),
    FREE_RECALL("free_recall"),
    SHORT_ANSWER("short_answer"),
    TRANSFER("transfer");

    companion object {
        fun fromId(raw: String?): FeynmanPromptModeId {
            return entries.firstOrNull { it.id == raw } ?: DEFINITION
        }
    }
}

data class FeynmanPromptMode(
    val id: FeynmanPromptModeId,
    val label: String,
    val shortLabel: String,
    val isRecommended: Boolean,
    val hint: String,
    val promptBuilder: (String) -> String
)

data class FeynmanFeedbackResult(
    val hasReference: Boolean,
    val referenceBanner: String,
    val referenceText: String?,
    val specificMove: String,
    val confidenceNotice: String?
)

enum class FeynmanReviewChoice(
    val id: String,
    val label: String,
    val intervalDays: Int,
    val sublabel: String
) {
    SOON("soon", "Soon", 1, "1 day (still fuzzy)"),
    TOMORROW("tomorrow", "Tomorrow", 1, "Next local day"),
    FEW_DAYS("few_days", "In a few days", 3, "~3 days"),
    NEXT_WEEK("next_week", "Next week", 7, "7 days"),
    LATER("later", "Later", 14, "14+ days")
}

data class SimpleReviewScheduleResult(
    val choice: FeynmanReviewChoice,
    val label: String,
    val intervalDays: Int,
    val nextReviewDate: String
)

data class FeynmanDeckTopic(
    val id: String,
    val title: String,
    val source: String, // "learnedItems" | "learnStack" | "custom"
    val category: String,
    val emoji: String,
    val referenceAnswer: String?,
    val practicalNote: String? = null,
    val customPrompt: String? = null,
    val existingExplanation: String? = null,
    val nextReviewDate: String? = null,
    val isDue: Boolean,
    val attemptCount: Int,
    val lastAttemptAt: String? = null,
    // Derived Native Batch 3 recall lifecycle & presentation metadata
    val status: RecallTopicStatus = RecallTopicStatus.DUE,
    val statusReason: String = "",
    val categoryKey: RecallCategoryFilter = RecallCategoryFilter.CONCEPT,
    val categoryLabel: String = "Concept",
    val sourceType: String? = null,
    val sourceTypeLabel: String = "Note",
    val pillarId: String? = null,
    val lastDifficulty: String? = null,
    val masteryLabel: String = "Due",
    val repetitions: Int = 0,
    val teachBackNote: String? = null
)

enum class RecallTopicStatus(
    val id: String,
    val label: String,
    val shortLabel: String,
    val hint: String,
    val priority: Int
) {
    NEWLY_CAPTURED(
        id = "newly_captured",
        label = "Newly captured",
        shortLabel = "New",
        hint = "Recently captured — write a brief plain-language recall attempt.",
        priority = 2
    ),
    NEEDS_REVIEW(
        id = "needs_review",
        label = "Needs review",
        shortLabel = "Needs review",
        hint = "Overdue or marked fuzzy/hard — refresh briefly soon.",
        priority = 0
    ),
    DUE(
        id = "due",
        label = "Due for recall",
        shortLabel = "Due",
        hint = "Ready for active recall today.",
        priority = 1
    ),
    LEARNING(
        id = "learning",
        label = "Learning",
        shortLabel = "Learning",
        hint = "In early practice — next check is scheduled shortly.",
        priority = 3
    ),
    RECALLED(
        id = "recalled",
        label = "Recalled",
        shortLabel = "Recalled",
        hint = "Recalled cleanly with spacing active.",
        priority = 4
    ),
    COMPLETED(
        id = "completed",
        label = "Mastered / Completed",
        shortLabel = "Mastered",
        hint = "Held across reviews or marked mastered.",
        priority = 5
    )
}

enum class RecallStatusFilter(val id: String, val label: String) {
    ALL("all", "All"),
    NEWLY_CAPTURED("newly_captured", "New"),
    DUE("due", "Due"),
    NEEDS_REVIEW("needs_review", "Needs review"),
    LEARNING("learning", "Learning"),
    RECALLED("recalled", "Recalled"),
    COMPLETED("completed", "Mastered");

    fun matches(status: RecallTopicStatus): Boolean = when (this) {
        ALL -> true
        NEWLY_CAPTURED -> status == RecallTopicStatus.NEWLY_CAPTURED
        DUE -> status == RecallTopicStatus.DUE
        NEEDS_REVIEW -> status == RecallTopicStatus.NEEDS_REVIEW
        LEARNING -> status == RecallTopicStatus.LEARNING
        RECALLED -> status == RecallTopicStatus.RECALLED
        COMPLETED -> status == RecallTopicStatus.COMPLETED
    }
}

enum class RecallCaptureCategoryId(
    val id: String,
    val label: String,
    val pillarId: String,
    val category: String,
    val sourceType: String,
    val emoji: String
) {
    CONCEPT("concept", "Concept / Idea", "learn", "Concept", "experience", "💡"),
    BIAS("bias", "Cognitive Bias", "mind", "Cognitive Bias", "other", "🧭"),
    COMMUNICATION("communication", "Communication", "faith", "Communication", "experience", "🗣️"),
    SELFHELP("selfhelp", "Habits & Craft", "build", "Habits & Craft", "experience", "⚙️"),
    READING("reading", "Book / Article", "learn", "Reading Note", "book", "📖"),
    VIDEO("video", "Video / Talk", "learn", "Video Note", "video", "🎬")
}

enum class RecallCategoryFilter(val id: String, val label: String) {
    ALL("all", "All types"),
    CONCEPT("concept", "Concepts"),
    BIAS("bias", "Biases"),
    COMMUNICATION("communication", "Communication"),
    SELFHELP("selfhelp", "Habits & Craft"),
    READING("reading", "Books & Videos"),
    OTHER("other", "Other")
}

data class RecallCategoryInfo(
    val categoryKey: RecallCategoryFilter,
    val categoryLabel: String,
    val sourceTypeLabel: String
)

data class RecallStatusClassification(
    val status: RecallTopicStatus,
    val reason: String
)

data class RecallNextActionGuidance(
    val actionLabel: String,
    val reviewStatusLabel: String,
    val reason: String,
    val isUrgent: Boolean
)

data class RecallValidationResult(
    val valid: Boolean,
    val error: String? = null
)

enum class CalibrationStatus(val id: String) {
    INSUFFICIENT_DATA("insufficient_data"),
    WELL_CALIBRATED("well_calibrated"),
    WATCH_ILLUSION_OF_KNOWING("watch_illusion_of_knowing"),
    UNDERESTIMATING_RECALL("underestimating_recall")
}

data class MetacognitiveCalibrationSummary(
    val sampleSize: Int,
    val overconfidentCount: Int,
    val underconfidentCount: Int,
    val calibratedCount: Int,
    val status: CalibrationStatus,
    val guidance: String
)

object FeynmanEngine {

    val FEYNMAN_PROMPT_MODES: List<FeynmanPromptMode> = listOf(
        // Recommended 6 shown initially
        FeynmanPromptMode(
            id = FeynmanPromptModeId.DEFINITION,
            label = "Definition: What is it?",
            shortLabel = "Definition",
            isRecommended = true,
            hint = "Name the core idea first without textbook jargon.",
            promptBuilder = { topic -> "In 1–2 plain sentences, what is \"$topic\"?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.EXPLAIN_SIMPLY,
            label = "Explain simply",
            shortLabel = "Explain simply",
            isRecommended = true,
            hint = "Replace technical terms with everyday language or an analogy.",
            promptBuilder = { topic -> "Explain \"$topic\" so a curious 12-year-old could grasp it in ~30 seconds." }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.WHY,
            label = "Why does it matter or work?",
            shortLabel = "Why",
            isRecommended = true,
            hint = "Focus on purpose or underlying principle, not just surface facts.",
            promptBuilder = { topic -> "Why does \"$topic\" matter, or why does this principle hold true?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.HOW,
            label = "How does it work?",
            shortLabel = "How",
            isRecommended = true,
            hint = "Trace step A -> step B -> outcome.",
            promptBuilder = { topic -> "Walk through the mechanism: how does \"$topic\" actually work step by step?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.EXAMPLE,
            label = "Give an example",
            shortLabel = "Example",
            isRecommended = true,
            hint = "Specifics expose whether an idea is clear or vague.",
            promptBuilder = { topic -> "Give one concrete real-world example of \"$topic\" in action." }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.NON_EXAMPLE,
            label = "Give a non-example",
            shortLabel = "Non-example",
            isRecommended = true,
            hint = "Defining boundaries sharpens retention.",
            promptBuilder = { topic -> "What looks similar to \"$topic\" on the surface, but is actually NOT it?" }
        ),
        // Full 12 additional modes behind "More modes"
        FeynmanPromptMode(
            id = FeynmanPromptModeId.COMPARE,
            label = "Compare with a related concept",
            shortLabel = "Compare",
            isRecommended = false,
            hint = "State both one similarity and the decisive distinction.",
            promptBuilder = { topic -> "How does \"$topic\" differ from the closest related concept you know?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.CAUSE_EFFECT,
            label = "Explain cause and effect",
            shortLabel = "Cause & effect",
            isRecommended = false,
            hint = "Keep cause before result.",
            promptBuilder = { topic -> "What triggers \"$topic\", and what downstream effect follows?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.MISCONCEPTION,
            label = "Identify a misconception",
            shortLabel = "Misconception",
            isRecommended = false,
            hint = "Contrast the mistaken assumption with what actually happens.",
            promptBuilder = { topic -> "What is the most common mistake or misconception people have about \"$topic\"?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.APPLY,
            label = "Apply to a new situation",
            shortLabel = "Apply",
            isRecommended = false,
            hint = "Name the situation and the exact decision it changes.",
            promptBuilder = { topic -> "How would you apply \"$topic\" to solve a problem today?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.PREDICT_CHANGE,
            label = "Predict what changes when a condition changes",
            shortLabel = "Predict change",
            isRecommended = false,
            hint = "Test edge cases to check mechanism understanding.",
            promptBuilder = { topic -> "For \"$topic\", what happens if the key condition doubles or disappears?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.CORRECT_ERROR,
            label = "Correct an incorrect explanation",
            shortLabel = "Correct error",
            isRecommended = false,
            hint = "Point out what fails and state the missing condition.",
            promptBuilder = { topic -> "Spot and fix a flawed explanation of \"$topic\": \"It works automatically regardless of context.\"" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.EVIDENCE,
            label = "State the evidence or reason",
            shortLabel = "Evidence",
            isRecommended = false,
            hint = "Separate belief from supporting reason.",
            promptBuilder = { topic -> "What observation, logic, or evidence supports \"$topic\"?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.TEACH_BACK,
            label = "Teach it back without notes",
            shortLabel = "Teach-back",
            isRecommended = false,
            hint = "Notice where your wording hesitates—that is the gap.",
            promptBuilder = { topic -> "Close any notes and teach \"$topic\" from memory in 3–4 short lines." }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.ONE_MINUTE,
            label = "One-minute recall",
            shortLabel = "1-min recall",
            isRecommended = false,
            hint = "Speed retrieval without editing yourself first.",
            promptBuilder = { topic -> "In 60 seconds, jot the key points you remember about \"$topic\"." }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.FREE_RECALL,
            label = "Free recall",
            shortLabel = "Free recall",
            isRecommended = false,
            hint = "Then compare with your saved reference.",
            promptBuilder = { topic -> "Write or outline everything you recall about \"$topic\" without cues." }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.SHORT_ANSWER,
            label = "Short-answer question",
            shortLabel = "Short answer",
            isRecommended = false,
            hint = "One crisp sentence is enough.",
            promptBuilder = { topic -> "What single condition must hold for \"$topic\" to work effectively?" }
        ),
        FeynmanPromptMode(
            id = FeynmanPromptModeId.TRANSFER,
            label = "Transfer question",
            shortLabel = "Transfer",
            isRecommended = false,
            hint = "Bridge to another domain or habit.",
            promptBuilder = { topic -> "Where else outside its original context does \"$topic\" show up?" }
        )
    )

    val RECOMMENDED_FEYNMAN_MODES: List<FeynmanPromptMode> = FEYNMAN_PROMPT_MODES.filter { it.isRecommended }
    val MORE_FEYNMAN_MODES: List<FeynmanPromptMode> = FEYNMAN_PROMPT_MODES.filter { !it.isRecommended }
    val SIMPLE_REVIEW_OPTIONS: List<FeynmanReviewChoice> = FeynmanReviewChoice.entries

    private val CAUSAL_REGEX = Regex("\\b(because|since|causes|leads to|results in|so that|therefore|when)\\b")
    private val EXAMPLE_REGEX = Regex("\\b(for example|e\\.g\\.|like when|such as|instance)\\b")
    private val CONTRAST_REGEX = Regex("\\b(unlike|not |instead of|whereas|rather than|but )\\b")

    fun getFeynmanPromptMode(modeId: FeynmanPromptModeId): FeynmanPromptMode {
        return FEYNMAN_PROMPT_MODES.firstOrNull { it.id == modeId } ?: FEYNMAN_PROMPT_MODES.first()
    }

    fun buildFeynmanPromptText(modeId: FeynmanPromptModeId, topicTitle: String): String {
        val mode = getFeynmanPromptMode(modeId)
        val safeTopic = topicTitle.trim().ifBlank { "this topic" }
        return mode.promptBuilder(safeTopic)
    }

    fun evaluateFeynmanAttempt(
        modeId: FeynmanPromptModeId,
        topicTitle: String,
        answer: String,
        referenceAnswer: String? = null,
        confidence: Int? = null
    ): FeynmanFeedbackResult {
        val cleanAnswer = answer.trim()
        val cleanRef = referenceAnswer.orEmpty().trim()
        val hasReference = cleanRef.isNotEmpty()

        val lower = cleanAnswer.lowercase()
        val hasCausal = CAUSAL_REGEX.containsMatchIn(lower)
        val hasExampleCue = EXAMPLE_REGEX.containsMatchIn(lower)
        val hasContrast = CONTRAST_REGEX.containsMatchIn(lower)
        val words = if (cleanAnswer.isEmpty()) emptyList() else cleanAnswer.split(Regex("\\s+"))
        val wordCount = words.size

        val specificMove = when {
            wordCount == 0 ->
                "Even two rough words before revealing helps retrieval. Try jotting a quick phrase next round."
            modeId == FeynmanPromptModeId.DEFINITION && !hasCausal ->
                "You gave a definition; consider adding how it works (mechanism) or why it matters."
            modeId == FeynmanPromptModeId.EXAMPLE && !hasContrast ->
                "Your example gives concrete context; adding a quick non-example clarifies the boundary."
            modeId == FeynmanPromptModeId.NON_EXAMPLE && !hasContrast ->
                "State clearly how your non-example differs from the target concept (X vs Y)."
            (modeId == FeynmanPromptModeId.HOW || modeId == FeynmanPromptModeId.CAUSE_EFFECT) && !hasCausal ->
                "Explain the cause or trigger before the result to test the chain step by step."
            modeId == FeynmanPromptModeId.EXPLAIN_SIMPLY && wordCount < 6 ->
                "Try expanding your simple explanation with one concrete everyday example."
            !hasExampleCue && wordCount < 18 ->
                "Good concise start—adding one specific example or boundary condition locks it in."
            hasReference ->
                "Compare your explanation line-by-line with the saved reference and note any missing condition."
            else ->
                "Check which step still felt fuzzy when wording it aloud, and jot that gap below."
        }

        val confidenceNotice = when {
            confidence != null && confidence >= 4 && wordCount < 8 ->
                "Confidence was $confidence/5, while your written answer is very brief — double-check if a central condition was skipped."
            confidence != null && confidence <= 2 && wordCount >= 10 ->
                "Confidence was $confidence/5, yet you retrieved a solid draft. Notice what you already knew without hints."
            else -> null
        }

        return FeynmanFeedbackResult(
            hasReference = hasReference,
            referenceBanner = if (hasReference) {
                "Saved reference explanation (compare with your own words)"
            } else {
                "Reflection prompt (no reference saved) — self-check what felt unclear or incomplete"
            },
            referenceText = if (hasReference) cleanRef else null,
            specificMove = specificMove,
            confidenceNotice = confidenceNotice
        )
    }

    fun computeSimpleNextReviewDate(
        choice: FeynmanReviewChoice,
        fromDateStr: String = DateTimeUtils.todayStr()
    ): SimpleReviewScheduleResult {
        return SimpleReviewScheduleResult(
            choice = choice,
            label = choice.label,
            intervalDays = choice.intervalDays,
            nextReviewDate = DateTimeUtils.addDays(fromDateStr, choice.intervalDays)
        )
    }

    fun normalizeRecallCategoryInfo(
        rawCategory: String?,
        sourceType: String?,
        source: String?
    ): RecallCategoryInfo {
        val lower = rawCategory.orEmpty().trim().lowercase()
        val sourceTypeLabel = when {
            source == "learnStack" -> "Mental model"
            sourceType == "book" -> "Book note"
            sourceType == "video" -> "Video note"
            sourceType == "article" -> "Article note"
            sourceType == "experience" -> "Experience"
            source == "custom" -> "Quick topic"
            else -> "Note"
        }

        if (lower == "bias" || lower.contains("bias")) {
            return RecallCategoryInfo(RecallCategoryFilter.BIAS, "Cognitive Bias", sourceTypeLabel)
        }
        if (lower == "communication" || lower.contains("communicat")) {
            return RecallCategoryInfo(RecallCategoryFilter.COMMUNICATION, "Communication", sourceTypeLabel)
        }
        if (lower == "selfhelp" || lower.contains("habit") || lower.contains("stoic") || lower.contains("craft")) {
            return RecallCategoryInfo(RecallCategoryFilter.SELFHELP, "Habits & Craft", sourceTypeLabel)
        }
        if (
            sourceType == "book" ||
            sourceType == "video" ||
            sourceType == "article" ||
            lower.contains("reading") ||
            lower.contains("video")
        ) {
            val clean = rawCategory?.trim()?.takeIf { it.isNotEmpty() } ?: "Reading / Media"
            return RecallCategoryInfo(RecallCategoryFilter.READING, clean, sourceTypeLabel)
        }
        if (lower == "islamic" || lower == "affirmation") {
            return RecallCategoryInfo(
                RecallCategoryFilter.OTHER,
                if (lower == "islamic") "Spiritual Peace" else "Affirmations",
                sourceTypeLabel
            )
        }
        if (
            lower.isEmpty() ||
            lower == "general" ||
            lower == "concept" ||
            lower == "wisdom" ||
            lower == "quick_topic" ||
            lower == "custom"
        ) {
            val clean = if (
                !rawCategory.isNullOrBlank() &&
                lower != "general" &&
                lower != "quick_topic" &&
                lower != "custom"
            ) rawCategory.trim() else "Concept"
            return RecallCategoryInfo(RecallCategoryFilter.CONCEPT, clean, sourceTypeLabel)
        }
        return RecallCategoryInfo(RecallCategoryFilter.OTHER, rawCategory?.trim().orEmpty().ifBlank { "Other" }, sourceTypeLabel)
    }

    fun classifyRecallTopicStatus(
        source: String,
        isDue: Boolean,
        nextReviewDate: String?,
        localDateStr: String,
        attemptCount: Int,
        lastAttempt: RecallAttempt? = null,
        learnedItem: LearnedItem? = null,
        learnItem: LearnItem? = null
    ): RecallStatusClassification {
        val hasPriorPractice = attemptCount > 0 ||
            (source == "learnedItems" && learnedItem != null && (
                learnedItem.repetitions > 0 ||
                    (learnedItem.reviewCount ?: 0) > 0 ||
                    learnedItem.lastReviewedAt != null ||
                    !learnedItem.lastReviewedDate.isNullOrBlank()
                )) ||
            (source == "learnStack" && learnItem != null && (
                (learnItem.teachBackCount ?: 0) > 0 ||
                    (learnItem.reviewCount ?: 0) > 0 ||
                    learnItem.lastReviewed != null ||
                    !learnItem.lastTeachBackDate.isNullOrBlank()
                ))

        if (!hasPriorPractice) {
            return RecallStatusClassification(
                status = RecallTopicStatus.NEWLY_CAPTURED,
                reason = "Captured recently — no recall explanation logged yet."
            )
        }

        val isCompletedMastered = !isDue && (
            (source == "learnedItems" && learnedItem != null && (
                learnedItem.masteryLevel == "mastered" ||
                    learnedItem.repetitions >= 6 ||
                    learnedItem.intervalDays >= 60
                )) ||
                (source == "learnStack" && learnItem != null &&
                    learnItem.masteryRating == 3 && (learnItem.teachBackCount ?: 0) >= 2)
            )

        if (isCompletedMastered) {
            return RecallStatusClassification(
                status = RecallTopicStatus.COMPLETED,
                reason = if (!nextReviewDate.isNullOrBlank()) {
                    "Mastered across intervals (next check $nextReviewDate)."
                } else {
                    "Marked as mastered."
                }
            )
        }

        val soonThreshold = DateTimeUtils.addDays(localDateStr, 1)
        val scheduledSoon = !nextReviewDate.isNullOrBlank() &&
            lastAttempt?.nextReviewDate == soonThreshold &&
            lastAttempt.difficulty == "hard"
        val flaggedFuzzy = lastAttempt?.difficulty == "hard" ||
            scheduledSoon ||
            (source == "learnStack" && learnItem?.masteryRating == 1)

        val isOverdue = isDue && !nextReviewDate.isNullOrBlank() && nextReviewDate < localDateStr

        if (flaggedFuzzy || isOverdue) {
            return RecallStatusClassification(
                status = RecallTopicStatus.NEEDS_REVIEW,
                reason = if (isOverdue) {
                    "Overdue since $nextReviewDate — refresh in plain words."
                } else {
                    "Flagged as fuzzy or difficult on last recall."
                }
            )
        }

        if (isDue) {
            return RecallStatusClassification(
                status = RecallTopicStatus.DUE,
                reason = if (!nextReviewDate.isNullOrBlank()) {
                    "Due for recall ($nextReviewDate)."
                } else {
                    "Ready for recall today."
                }
            )
        }

        val hasWiderIntervalOrStrongPass =
            (source == "learnedItems" && learnedItem != null && (
                learnedItem.intervalDays >= 3 ||
                    learnedItem.repetitions >= 2 ||
                    learnedItem.masteryLevel == "retained" ||
                    learnedItem.masteryLevel == "deep"
                )) ||
                (source == "learnStack" && learnItem != null && (learnItem.masteryRating ?: 0) >= 2) ||
                lastAttempt?.difficulty == "easy"

        if (hasWiderIntervalOrStrongPass) {
            return RecallStatusClassification(
                status = RecallTopicStatus.RECALLED,
                reason = if (!nextReviewDate.isNullOrBlank()) {
                    "Recalled clearly • next check $nextReviewDate."
                } else {
                    "Recalled cleanly."
                }
            )
        }

        return RecallStatusClassification(
            status = RecallTopicStatus.LEARNING,
            reason = if (!nextReviewDate.isNullOrBlank()) {
                "In early practice • next check $nextReviewDate."
            } else {
                "In early practice."
            }
        )
    }

    fun buildFeynmanTopicDeck(
        learnedItems: List<LearnedItem>,
        learnStack: List<LearnItem>,
        recallAttempts: List<RecallAttempt>,
        localDateStr: String = DateTimeUtils.todayStr()
    ): List<FeynmanDeckTopic> {
        val attemptCounts = mutableMapOf<String, Int>()
        val latestAttempt = mutableMapOf<String, RecallAttempt>()

        for (att in recallAttempts) {
            attemptCounts[att.topicId] = (attemptCounts[att.topicId] ?: 0) + 1
            val prev = latestAttempt[att.topicId]
            if (prev == null || att.createdAt >= prev.createdAt) {
                latestAttempt[att.topicId] = att
            }
        }

        val topics = mutableListOf<FeynmanDeckTopic>()

        for (item in learnedItems) {
            val reference = (item.recallAnswer ?: item.keyTakeaway ?: item.takeaway).trim()
            val isDue = SpacedRepetitionEngine.isLearnedItemDue(item, localDateStr)
            val attemptCount = attemptCounts[item.id] ?: 0
            val lastAtt = latestAttempt[item.id]
            val classified = classifyRecallTopicStatus(
                source = "learnedItems",
                isDue = isDue,
                nextReviewDate = item.nextReviewDate.ifBlank { null },
                localDateStr = localDateStr,
                attemptCount = attemptCount,
                lastAttempt = lastAtt,
                learnedItem = item
            )
            val normCat = normalizeRecallCategoryInfo(
                rawCategory = item.domain ?: item.category ?: item.pillarId,
                sourceType = item.sourceType,
                source = "learnedItems"
            )
            topics.add(
                FeynmanDeckTopic(
                    id = item.id,
                    title = item.title,
                    source = "learnedItems",
                    category = item.domain ?: item.category ?: item.pillarId.ifBlank { "Wisdom" },
                    emoji = item.emoji ?: "💎",
                    referenceAnswer = reference.ifBlank { null },
                    practicalNote = item.sourceTitle?.takeIf { it.isNotBlank() }?.let { "Source: $it" },
                    customPrompt = item.recallPrompt?.trim()?.takeIf { it.isNotBlank() },
                    existingExplanation = lastAtt?.userAnswer?.takeIf { it.isNotBlank() },
                    nextReviewDate = item.nextReviewDate.ifBlank { null },
                    isDue = isDue,
                    attemptCount = attemptCount,
                    lastAttemptAt = lastAtt?.createdAt,
                    status = classified.status,
                    statusReason = classified.reason,
                    categoryKey = normCat.categoryKey,
                    categoryLabel = normCat.categoryLabel,
                    sourceType = item.sourceType,
                    sourceTypeLabel = normCat.sourceTypeLabel,
                    pillarId = item.pillarId,
                    lastDifficulty = lastAtt?.difficulty,
                    masteryLabel = classified.status.shortLabel,
                    repetitions = item.repetitions
                )
            )
        }

        for (item in learnStack) {
            val reference = item.summary.trim()
            val isDue = item.nextReviewDue.isNullOrBlank() || item.nextReviewDue <= localDateStr
            val attemptCount = attemptCounts[item.id] ?: 0
            val lastAtt = latestAttempt[item.id]
            val classified = classifyRecallTopicStatus(
                source = "learnStack",
                isDue = isDue,
                nextReviewDate = item.nextReviewDue?.ifBlank { null },
                localDateStr = localDateStr,
                attemptCount = attemptCount,
                lastAttempt = lastAtt,
                learnItem = item
            )
            val normCat = normalizeRecallCategoryInfo(
                rawCategory = item.category,
                sourceType = null,
                source = "learnStack"
            )
            topics.add(
                FeynmanDeckTopic(
                    id = item.id,
                    title = item.title,
                    source = "learnStack",
                    category = item.category.ifBlank { "concept" },
                    emoji = "🧠",
                    referenceAnswer = reference.ifBlank { null },
                    practicalNote = item.whyNote.trim().ifBlank { null },
                    customPrompt = null,
                    existingExplanation = (item.userExplanation ?: item.teachBackNote)?.takeIf { it.isNotBlank() },
                    nextReviewDate = item.nextReviewDue?.ifBlank { null },
                    isDue = isDue,
                    attemptCount = attemptCount,
                    lastAttemptAt = lastAtt?.createdAt,
                    status = classified.status,
                    statusReason = classified.reason,
                    categoryKey = normCat.categoryKey,
                    categoryLabel = normCat.categoryLabel,
                    sourceTypeLabel = normCat.sourceTypeLabel,
                    lastDifficulty = lastAtt?.difficulty,
                    masteryLabel = classified.status.shortLabel,
                    repetitions = item.teachBackCount ?: 0,
                    teachBackNote = item.teachBackNote?.trim()?.takeIf { it.isNotBlank() }
                )
            )
        }

        return topics.sortedWith(
            Comparator { a, b ->
                if (a.isDue != b.isDue) return@Comparator if (a.isDue) -1 else 1
                val pa = a.status.priority
                val pb = b.status.priority
                if (pa != pb) return@Comparator pa - pb
                val aUnpracticed = a.attemptCount == 0
                val bUnpracticed = b.attemptCount == 0
                if (aUnpracticed != bUnpracticed) return@Comparator if (aUnpracticed) -1 else 1
                0
            }
        )
    }

    fun getRecallStatusCounts(topics: List<FeynmanDeckTopic>): Map<RecallStatusFilter, Int> {
        val counts = linkedMapOf(
            RecallStatusFilter.ALL to topics.size,
            RecallStatusFilter.NEWLY_CAPTURED to 0,
            RecallStatusFilter.DUE to 0,
            RecallStatusFilter.NEEDS_REVIEW to 0,
            RecallStatusFilter.LEARNING to 0,
            RecallStatusFilter.RECALLED to 0,
            RecallStatusFilter.COMPLETED to 0
        )
        for (topic in topics) {
            val key = when (topic.status) {
                RecallTopicStatus.NEWLY_CAPTURED -> RecallStatusFilter.NEWLY_CAPTURED
                RecallTopicStatus.DUE -> RecallStatusFilter.DUE
                RecallTopicStatus.NEEDS_REVIEW -> RecallStatusFilter.NEEDS_REVIEW
                RecallTopicStatus.LEARNING -> RecallStatusFilter.LEARNING
                RecallTopicStatus.RECALLED -> RecallStatusFilter.RECALLED
                RecallTopicStatus.COMPLETED -> RecallStatusFilter.COMPLETED
            }
            counts[key] = (counts[key] ?: 0) + 1
        }
        return counts
    }

    fun filterFeynmanDeck(
        topics: List<FeynmanDeckTopic>,
        statusFilter: RecallStatusFilter = RecallStatusFilter.ALL,
        categoryFilter: RecallCategoryFilter = RecallCategoryFilter.ALL,
        searchQuery: String = ""
    ): List<FeynmanDeckTopic> {
        val cleanQuery = searchQuery.trim().lowercase()
        return topics.filter { topic ->
            if (!statusFilter.matches(topic.status)) return@filter false
            if (categoryFilter != RecallCategoryFilter.ALL && topic.categoryKey != categoryFilter) {
                return@filter false
            }
            if (cleanQuery.isNotEmpty()) {
                val hay = "${topic.title} ${topic.categoryLabel} ${topic.referenceAnswer.orEmpty()} ${topic.customPrompt.orEmpty()}"
                    .lowercase()
                if (!hay.contains(cleanQuery)) return@filter false
            }
            true
        }
    }

    fun getLowEnergyRecallDeck(
        topics: List<FeynmanDeckTopic>,
        maxItems: Int = 3
    ): List<FeynmanDeckTopic> {
        if (topics.isEmpty()) return emptyList()
        val urgent = topics.filter {
            it.status == RecallTopicStatus.NEEDS_REVIEW ||
                it.status == RecallTopicStatus.DUE ||
                it.status == RecallTopicStatus.NEWLY_CAPTURED
        }
        val pool = if (urgent.isNotEmpty()) {
            urgent
        } else {
            topics.filter { it.status != RecallTopicStatus.COMPLETED }.ifEmpty { topics }
        }
        return pool.take(maxOf(1, maxItems))
    }

    fun getRecallNextActionGuidance(
        topic: FeynmanDeckTopic,
        todayStr: String = DateTimeUtils.todayStr()
    ): RecallNextActionGuidance {
        return when (topic.status) {
            RecallTopicStatus.NEWLY_CAPTURED -> RecallNextActionGuidance(
                actionLabel = "Explain in 2–3 plain sentences from memory",
                reviewStatusLabel = "Newly captured • Never recalled yet",
                reason = "Your first teach-back sets the baseline without needing long notes.",
                isUrgent = true
            )
            RecallTopicStatus.NEEDS_REVIEW -> RecallNextActionGuidance(
                actionLabel = "Do a brief fresh recall and spot what felt fuzzy",
                reviewStatusLabel = if (!topic.nextReviewDate.isNullOrBlank() && topic.nextReviewDate < todayStr) {
                    "Needs review • Overdue since ${topic.nextReviewDate}"
                } else {
                    "Needs review • Flagged hard / soon"
                },
                reason = "Short retrieval now strengthens the weak link before widening spacing.",
                isUrgent = true
            )
            RecallTopicStatus.DUE -> RecallNextActionGuidance(
                actionLabel = "Teach back in your own words before revealing",
                reviewStatusLabel = if (!topic.nextReviewDate.isNullOrBlank()) {
                    "Due today (${topic.nextReviewDate})"
                } else {
                    "Due for recall"
                },
                reason = "Rate confidence 1–5 first, then compare against your saved note.",
                isUrgent = true
            )
            RecallTopicStatus.LEARNING -> RecallNextActionGuidance(
                actionLabel = "Early practice active — jump to a due topic or practice early",
                reviewStatusLabel = if (!topic.nextReviewDate.isNullOrBlank()) {
                    "Learning • Next check ${topic.nextReviewDate}"
                } else {
                    "Learning"
                },
                reason = "Scheduled shortly to confirm retention.",
                isUrgent = false
            )
            RecallTopicStatus.COMPLETED -> RecallNextActionGuidance(
                actionLabel = "Mastered — keep as reference or refresh anytime",
                reviewStatusLabel = if (!topic.nextReviewDate.isNullOrBlank()) {
                    "Mastered • Long interval (${topic.nextReviewDate})"
                } else {
                    "Mastered"
                },
                reason = "Held across multiple reviews; revisit only if needed.",
                isUrgent = false
            )
            RecallTopicStatus.RECALLED -> RecallNextActionGuidance(
                actionLabel = "Recalled — move to next due topic or refine with an example",
                reviewStatusLabel = if (!topic.nextReviewDate.isNullOrBlank()) {
                    "Recalled • Next check ${topic.nextReviewDate}"
                } else {
                    "Recalled"
                },
                reason = "Spacing window is active; no urgent review needed today.",
                isUrgent = false
            )
        }
    }

    fun validateQuickCaptureInput(
        title: String,
        referenceAnswer: String? = null,
        promptQuestion: String? = null
    ): RecallValidationResult {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            return RecallValidationResult(valid = false, error = "Enter a short concept title to capture.")
        }
        if (cleanTitle.length > 140) {
            return RecallValidationResult(valid = false, error = "Keep the concept title under 140 characters.")
        }
        return RecallValidationResult(valid = true, error = null)
    }

    fun buildQuickCaptureLearnedItem(
        title: String,
        categoryId: RecallCaptureCategoryId = RecallCaptureCategoryId.CONCEPT,
        referenceAnswer: String? = null,
        promptQuestion: String? = null,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis(),
        id: String? = null
    ): LearnedItem {
        val cleanTitle = title.trim()
        val cleanRef = referenceAnswer.orEmpty().trim()
        val cleanPrompt = promptQuestion.orEmpty().trim()
        return LearnedItem(
            id = id ?: "li_${nowMs}_${cleanTitle.hashCode().toUInt()}",
            title = cleanTitle,
            pillarId = categoryId.pillarId,
            category = categoryId.category,
            domain = categoryId.category,
            takeaway = cleanRef,
            keyTakeaway = cleanRef.takeIf { it.isNotEmpty() },
            sourceType = categoryId.sourceType,
            emoji = categoryId.emoji,
            recallPrompt = cleanPrompt.takeIf { it.isNotEmpty() },
            recallAnswer = cleanRef.takeIf { it.isNotEmpty() },
            repetitions = 0,
            easeFactor = 2.5,
            intervalDays = 1,
            nextReviewDate = todayStr,
            masteryLevel = "seedling",
            isFavorite = false,
            createdAt = nowMs,
            updatedAt = nowMs
        )
    }

    fun applyLearnedItemEdit(
        items: List<LearnedItem>,
        topicId: String,
        title: String,
        categoryId: RecallCaptureCategoryId? = null,
        referenceAnswer: String? = null,
        promptQuestion: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): List<LearnedItem> {
        val cleanTitle = title.trim()
        return items.map { item ->
            if (item.id != topicId) item
            else {
                val cleanRef = referenceAnswer?.trim()
                val cleanPrompt = promptQuestion?.trim()
                item.copy(
                    title = if (cleanTitle.isNotEmpty()) cleanTitle else item.title,
                    pillarId = categoryId?.pillarId ?: item.pillarId,
                    category = categoryId?.category ?: item.category,
                    domain = categoryId?.category ?: item.domain,
                    sourceType = categoryId?.sourceType ?: item.sourceType,
                    emoji = categoryId?.emoji ?: item.emoji,
                    takeaway = cleanRef ?: item.takeaway,
                    keyTakeaway = if (cleanRef != null) cleanRef.takeIf { it.isNotEmpty() } else item.keyTakeaway,
                    recallAnswer = if (cleanRef != null) cleanRef.takeIf { it.isNotEmpty() } else item.recallAnswer,
                    recallPrompt = if (cleanPrompt != null) cleanPrompt.takeIf { it.isNotEmpty() } else item.recallPrompt,
                    updatedAt = nowMs
                )
            }
        }
    }

    fun applyLearnStackTopicEdit(
        learnStack: List<LearnItem>,
        topicId: String,
        title: String,
        category: String? = null,
        summary: String? = null,
        whyNote: String? = null
    ): List<LearnItem> {
        val cleanTitle = title.trim()
        return learnStack.map { item ->
            if (item.id != topicId) item
            else item.copy(
                title = if (cleanTitle.isNotEmpty()) cleanTitle else item.title,
                category = category?.trim()?.ifBlank { item.category } ?: item.category,
                summary = summary?.trim() ?: item.summary,
                whyNote = whyNote?.trim() ?: item.whyNote
            )
        }
    }

    fun buildMasteredLearnedItem(
        item: LearnedItem,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearnedItem {
        return item.copy(
            masteryLevel = "mastered",
            repetitions = maxOf(item.repetitions, 6),
            intervalDays = maxOf(item.intervalDays, 60),
            nextReviewDate = DateTimeUtils.addDays(todayStr, 60),
            lastReviewedDate = todayStr,
            lastReviewedAt = nowMs,
            updatedAt = nowMs
        )
    }

    fun buildMasteredLearnItem(
        item: LearnItem,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearnItem {
        return item.copy(
            masteryRating = 3,
            teachBackCount = maxOf(item.teachBackCount ?: 0, 2),
            lastTeachBackDate = todayStr,
            lastReviewed = nowMs,
            reviewCount = (item.reviewCount ?: 0) + 1,
            nextReviewDue = DateTimeUtils.addDays(todayStr, 60)
        )
    }

    fun computeUpdatedLearnedItemFromRecall(
        item: LearnedItem,
        difficulty: String?,
        reviewChoice: FeynmanReviewChoice?,
        nextReviewDate: String?,
        intervalDays: Int?,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearnedItem {
        val isLapse = difficulty == "hard" || reviewChoice == FeynmanReviewChoice.SOON
        val nextReps = if (isLapse) maxOf(0, item.repetitions - 1) else item.repetitions + 1
        val nextInterval = maxOf(1, intervalDays ?: reviewChoice?.intervalDays ?: item.intervalDays)
        val nextMastery = when {
            nextReps >= 6 || nextInterval >= 60 -> "mastered"
            nextReps >= 4 || nextInterval >= 21 -> "deep"
            nextReps >= 2 || nextInterval >= 6 -> "retained"
            nextReps >= 1 -> "familiar"
            else -> "seedling"
        }
        return item.copy(
            nextReviewDate = nextReviewDate ?: item.nextReviewDate,
            intervalDays = nextInterval,
            repetitions = nextReps,
            masteryLevel = nextMastery,
            reviewCount = (item.reviewCount ?: item.repetitions) + 1,
            lastReviewedAt = nowMs,
            lastReviewedDate = todayStr,
            updatedAt = nowMs
        )
    }

    fun computeUpdatedLearnStackFromRecall(
        item: LearnItem,
        userAnswer: String?,
        missingPieceNote: String?,
        difficulty: String?,
        reviewChoice: FeynmanReviewChoice?,
        nextReviewDate: String?,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearnItem {
        val derivedMastery = when {
            difficulty == "hard" || reviewChoice == FeynmanReviewChoice.SOON -> 1
            difficulty == "easy" &&
                (reviewChoice == FeynmanReviewChoice.NEXT_WEEK || reviewChoice == FeynmanReviewChoice.LATER) -> 3
            difficulty == "easy" || difficulty == "ok" -> 2
            else -> item.masteryRating
        }
        val cleanAnswer = userAnswer.orEmpty().trim()
        val cleanMissing = missingPieceNote.orEmpty().trim()
        return item.copy(
            userExplanation = cleanAnswer.ifBlank { item.userExplanation },
            teachBackNote = cleanMissing.ifBlank { item.teachBackNote },
            masteryRating = derivedMastery,
            teachBackCount = (item.teachBackCount ?: 0) + 1,
            lastTeachBackDate = todayStr,
            nextReviewDue = nextReviewDate ?: item.nextReviewDue,
            reviewCount = (item.reviewCount ?: 0) + 1,
            lastReviewed = nowMs
        )
    }

    fun suggestNextRecallStartTime(
        nowMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    ): String {
        val rounded = ((nowMinutes + 5 + 14) / 15) * 15
        val clamped = minOf(rounded, 22 * 60)
        val hh = (clamped / 60).toString().padStart(2, '0')
        val mm = (clamped % 60).toString().padStart(2, '0')
        return "$hh:$mm"
    }

    fun buildCustomFeynmanTopic(
        title: String,
        referenceAnswer: String? = null,
        id: String? = null,
        clock: Clock = Clock.systemDefaultZone()
    ): FeynmanDeckTopic {
        val cleanTitle = title.trim().ifBlank { "Untitled topic" }
        val cleanRef = referenceAnswer.orEmpty().trim()
        val slug = cleanTitle.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "topic" }
        return FeynmanDeckTopic(
            id = id ?: "custom_${slug}_${clock.millis()}",
            title = cleanTitle,
            source = "custom",
            category = "quick_topic",
            emoji = "📝",
            referenceAnswer = cleanRef.ifBlank { null },
            nextReviewDate = null,
            isDue = true,
            attemptCount = 0,
            status = RecallTopicStatus.NEWLY_CAPTURED,
            statusReason = "Custom topic ready for immediate retrieval.",
            categoryKey = RecallCategoryFilter.CONCEPT,
            categoryLabel = "Concept",
            sourceTypeLabel = "Quick topic",
            masteryLabel = RecallTopicStatus.NEWLY_CAPTURED.shortLabel
        )
    }

    fun selectRecentRecallAttempts(
        attempts: List<RecallAttempt>,
        limit: Int = 5
    ): List<RecallAttempt> {
        if (attempts.isEmpty()) return emptyList()
        return attempts.sortedByDescending { it.createdAt }.take(limit)
    }

    /**
     * Interleaves topics across distinct categories within each due/upcoming tier
     * (Rohrer & Taylor, 2007; Kornell & Bjork, 2008).
     */
    fun interleaveTopicDeck(topics: List<FeynmanDeckTopic>): List<FeynmanDeckTopic> {
        if (topics.size <= 2) return topics

        fun interleaveBucket(bucket: List<FeynmanDeckTopic>): List<FeynmanDeckTopic> {
            if (bucket.size <= 2) return bucket
            val queues = linkedMapOf<String, ArrayDeque<FeynmanDeckTopic>>()
            for (item in bucket) {
                val cat = item.category.ifBlank { "general" }.lowercase()
                queues.getOrPut(cat) { ArrayDeque() }.addLast(item)
            }
            val result = mutableListOf<FeynmanDeckTopic>()
            var added = true
            while (added) {
                added = false
                for (q in queues.values) {
                    if (q.isNotEmpty()) {
                        result.add(q.removeFirst())
                        added = true
                    }
                }
            }
            return result
        }

        val due = topics.filter { it.isDue }
        val upcoming = topics.filter { !it.isDue }
        return interleaveBucket(due) + interleaveBucket(upcoming)
    }

    /**
     * Evaluates pre-reveal confidence against post-retrieval difficulty (Dunlosky et al., 2013).
     */
    fun computeMetacognitiveCalibration(
        attempts: List<RecallAttempt>,
        windowSize: Int = 12
    ): MetacognitiveCalibrationSummary {
        val recent = selectRecentRecallAttempts(attempts, windowSize)
            .filter { it.confidence != null && !it.difficulty.isNullOrBlank() }

        if (recent.size < 3) {
            return MetacognitiveCalibrationSummary(
                sampleSize = recent.size,
                overconfidentCount = 0,
                underconfidentCount = 0,
                calibratedCount = recent.size,
                status = CalibrationStatus.INSUFFICIENT_DATA,
                guidance = "Complete 3+ recall sessions with confidence and effort ratings to spot calibration patterns."
            )
        }

        var overconfidentCount = 0
        var underconfidentCount = 0
        var calibratedCount = 0

        for (att in recent) {
            val conf = att.confidence ?: 3
            val diff = att.difficulty
            if (conf >= 4 && diff == "hard") {
                overconfidentCount++
            } else if (conf <= 2 && diff == "easy") {
                underconfidentCount++
            } else {
                calibratedCount++
            }
        }

        if (overconfidentCount >= 2 && overconfidentCount >= underconfidentCount) {
            return MetacognitiveCalibrationSummary(
                sampleSize = recent.size,
                overconfidentCount = overconfidentCount,
                underconfidentCount = underconfidentCount,
                calibratedCount = calibratedCount,
                status = CalibrationStatus.WATCH_ILLUSION_OF_KNOWING,
                guidance = "Confidence felt high (${overconfidentCount}× rated 4–5) on items that felt hard to recall. Write one causal sentence before revealing to test fluency."
            )
        }

        if (underconfidentCount >= 2) {
            return MetacognitiveCalibrationSummary(
                sampleSize = recent.size,
                overconfidentCount = overconfidentCount,
                underconfidentCount = underconfidentCount,
                calibratedCount = calibratedCount,
                status = CalibrationStatus.UNDERESTIMATING_RECALL,
                guidance = "You underestimated recall ${underconfidentCount}× (rated 1–2 confidence yet retrieved easily). Trust longer spacing intervals."
            )
        }

        return MetacognitiveCalibrationSummary(
            sampleSize = recent.size,
            overconfidentCount = overconfidentCount,
            underconfidentCount = underconfidentCount,
            calibratedCount = calibratedCount,
            status = CalibrationStatus.WELL_CALIBRATED,
            guidance = "Metacognitive calibration is steady across ${recent.size} sessions — your confidence matches retrieval effort."
        )
    }
}
