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
    val lastAttemptAt: String? = null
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

    fun buildFeynmanTopicDeck(
        learnedItems: List<LearnedItem>,
        learnStack: List<LearnItem>,
        recallAttempts: List<RecallAttempt>,
        localDateStr: String = DateTimeUtils.todayStr()
    ): List<FeynmanDeckTopic> {
        val attemptCounts = mutableMapOf<String, Int>()
        val latestAttempt = mutableMapOf<String, String>()

        for (att in recallAttempts) {
            attemptCounts[att.topicId] = (attemptCounts[att.topicId] ?: 0) + 1
            val prev = latestAttempt[att.topicId].orEmpty()
            if (att.createdAt > prev) {
                latestAttempt[att.topicId] = att.createdAt
            }
        }

        val topics = mutableListOf<FeynmanDeckTopic>()

        for (item in learnedItems) {
            val reference = (item.recallAnswer ?: item.keyTakeaway ?: item.takeaway).trim()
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
                    existingExplanation = null,
                    nextReviewDate = item.nextReviewDate.ifBlank { null },
                    isDue = SpacedRepetitionEngine.isLearnedItemDue(item, localDateStr),
                    attemptCount = attemptCounts[item.id] ?: 0,
                    lastAttemptAt = latestAttempt[item.id]
                )
            )
        }

        for (item in learnStack) {
            val reference = item.summary.trim()
            val isDue = item.nextReviewDue.isNullOrBlank() || item.nextReviewDue <= localDateStr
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
                    attemptCount = attemptCounts[item.id] ?: 0,
                    lastAttemptAt = latestAttempt[item.id]
                )
            )
        }

        return topics.sortedWith(
            Comparator { a, b ->
                if (a.isDue != b.isDue) return@Comparator if (a.isDue) -1 else 1
                val aUnpracticed = a.attemptCount == 0
                val bUnpracticed = b.attemptCount == 0
                if (aUnpracticed != bUnpracticed) return@Comparator if (aUnpracticed) -1 else 1
                0
            }
        )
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
            attemptCount = 0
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
