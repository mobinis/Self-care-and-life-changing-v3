package com.selfcarehero.nativeapp.domain

import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

data class EnglishLevelProgressSnapshot(
    val level: EnglishLevelSpec,
    val completedLessons: Int,
    val totalLessons: Int,
    val progressPercent: Int,
    val nextLesson: EnglishLessonSpec?,
    val prerequisitesMet: Boolean = true,
    val unlockedByPlacement: Boolean = false
)

data class EnglishDimensionCompetency(
    val dimension: EnglishSkillDimension,
    val evidenceStage: String, // "Not enough evidence yet" | "Explored" | "Practised" | "Applied" | "Consistent"
    val lessonsCompleted: Int,
    val exercisesAttempted: Int,
    val exercisesPassed: Int,
    val speakingSessions: Int,
    val realWorldApplications: Int = 0,
    val unresolvedMistakes: Int,
    val averageSelfCheck: Double?,
    val isWeakArea: Boolean,
    val evidenceSummary: String
)

data class EnglishRecommendation(
    val id: String,
    val kind: String, // "due_review" | "weak_area" | "continue_lesson" | "speaking_drill" | "scenario" | "low_energy" | "baseline_start"
    val title: String,
    val subtitle: String,
    val reason: String,
    val actionLabel: String,
    val targetMode: String,
    val targetLessonId: String? = null,
    val targetScenarioId: String? = null,
    val targetReviewId: String? = null,
    val estimatedMinutes: Int = 5,
    val isLowEnergyAdapted: Boolean = false
)

data class SpokenDraftFeedback(
    val label: String,
    val passedStructureCheck: Boolean,
    val wordCount: Int,
    val strengths: List<String>,
    val suggestions: List<String>,
    val evaluatedDimensions: List<String>,
    val disclaimer: String
)

data class ExerciseEvaluationOutcome(
    val nextStudio: EnglishPracticeStudioState,
    val isCorrect: Boolean,
    val feedbackHeadline: String,
    val detailedFeedback: String,
    val evaluatedDimensions: Map<String, String> = emptyMap(),
    val disclaimerNote: String? = null,
    val addedReviewItem: Boolean = false,
    val acceptedAlternativeMatched: Boolean = false
)

data class ScenarioTurnOutcome(
    val nextStudio: EnglishPracticeStudioState,
    val feedbackHeadline: String,
    val feedbackDetail: String,
    val isStrongMove: Boolean,
    val scenarioCompletedNow: Boolean,
    val addedReviewItem: Boolean = false
)

data class EnglishStudioSummarySnapshot(
    val completedLessonsCount: Int,
    val totalLessonsCount: Int,
    val overallProgressPercent: Int,
    val speakingSessionsCount: Int,
    val totalSpeakingMinutes: Int,
    val completedScenariosCount: Int,
    val totalScenariosCount: Int,
    val realWorldApplicationsCount: Int,
    val dueReviewCount: Int,
    val unresolvedMistakesCount: Int,
    val completedPlaybooksCount: Int,
    val streakDays: Int,
    val resumeLevelId: String,
    val resumeLessonId: String,
    val levelSnapshots: List<EnglishLevelProgressSnapshot>,
    val dimensionCompetencies: List<EnglishDimensionCompetency>,
    val weakDimensions: List<EnglishDimensionCompetency>,
    val primaryRecommendation: EnglishRecommendation
)

data class EnglishStudioCommitResult(
    val accepted: Boolean,
    val summaryToast: String,
    val nextState: AppState,
    val triggeredLinks: List<String> = emptyList(),
    val xpDelta: Int = 0,
    val coinsDelta: Int = 0,
    val duplicateIgnored: Boolean = false
)

object EnglishPracticeStudioEngine {

    const val MAX_SPEAKING_HISTORY = 200
    const val MAX_REVIEW_QUEUE = 250
    const val MAX_REAL_WORLD_APPLICATIONS = 200
    const val MAX_PROCESSED_KEYS = 200
    const val MIN_VALID_SPEAKING_SECONDS = 5
    const val TOKEN_SEPARATOR = "|||"

    private val DOUBLE_BECAUSE_SO_REGEX = Regex("""\bbecause\b.*\bso\b""", RegexOption.IGNORE_CASE)
    private val DOUBLE_ALTHOUGH_BUT_REGEX = Regex("""\b(although|though)\b.*\bbut\b""", RegexOption.IGNORE_CASE)
    private val OVER_APOLOGY_REGEX = Regex("""\b(sorry my english|bad english|forgive my english|excuse my poor)\b""", RegexOption.IGNORE_CASE)
    private val FILLER_CRUTCH_REGEX = Regex("""\b(um+|uh+|er+|ah+|like,?\s+you know)\b""", RegexOption.IGNORE_CASE)
    private val REPEATED_INTENSIFIER_REGEX = Regex("""\b(very\s+very|really\s+really|so\s+so)\b""", RegexOption.IGNORE_CASE)
    private val CLAUSE_SPLIT_REGEX = Regex("""[.!?]+""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val LEADING_TRAILING_PUNCT_REGEX = Regex("""^[\s.,!?;:"'()\[\]—–\-]+|[\s.,!?;:"'()\[\]—–\-]+$""")
    private val NON_ALNUM_APOS_REGEX = Regex("""[^a-z0-9'\s]""")
    private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")

    const val NON_AUDIO_DISCLAIMER =
        "Text Structure & Phrasing Check — offline rule check only (does NOT evaluate spoken voice, accent, or audio pronunciation)."

    fun normalizeForMatch(raw: String): String {
        return raw
            .replace('\u2019', '\'')
            .replace('\u2018', '\'')
            .replace('\u201C', '"')
            .replace('\u201D', '"')
            .replace('\u2014', ' ')
            .replace('\u2013', ' ')
            .lowercase(Locale.ROOT)
            .replace(NON_ALNUM_APOS_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    private fun matchesSignalWordBoundary(normalizedText: String, signal: String): Boolean {
        val normSig = normalizeForMatch(signal)
        if (normSig.isBlank()) return false
        return Regex("""(?:^|\s)${Regex.escape(normSig)}(?:\s|$)""").containsMatchIn(normalizedText)
    }

    private fun isValidIsoDate(dateStr: String?): Boolean {
        return !dateStr.isNullOrBlank() && ISO_DATE_REGEX.matches(dateStr.trim())
    }

    fun sanitizeState(state: EnglishPracticeStudioState?): EnglishPracticeStudioState {
        val base = state ?: EnglishPracticeStudioState()
        val firstLevelId = EnglishFlagshipCurriculumCatalog.LEVELS.first().id
        val firstLessonId = EnglishFlagshipCurriculumCatalog.orderedLessons().first().id
        val validLevel = if (EnglishFlagshipCurriculumCatalog.LEVELS.any { it.id == base.selectedLevelId }) {
            base.selectedLevelId
        } else {
            firstLevelId
        }
        val validLesson = base.activeLessonId?.takeIf { EnglishFlagshipCurriculumCatalog.lessonById(it) != null }
            ?: firstLessonId
        val validScenario = base.activeScenarioId?.takeIf { EnglishFlagshipCurriculumCatalog.scenarioById(it) != null }
            ?: EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS.first().id
        val validMode = base.activeStudioMode.takeIf { it in setOf("path", "lesson", "speaking", "scenarios", "review") }
            ?: "path"
        val validBaselineLevel = base.placementBaselineLevelId?.takeIf { lvlId ->
            EnglishFlagshipCurriculumCatalog.LEVELS.any { it.id == lvlId }
        }

        val sanitizedLessons = base.lessonProgressById.mapValues { (key, prog) ->
            prog.copy(
                lessonId = prog.lessonId.ifBlank { key },
                attemptsCount = prog.attemptsCount.coerceAtLeast(0),
                passedExerciseCount = prog.exerciseCorrect.values.count { it },
                realWorldAppliedCount = prog.realWorldAppliedCount.coerceAtLeast(0),
                confidenceRating = prog.confidenceRating?.coerceIn(1, 5)
            )
        }

        val sanitizedQueue = base.reviewQueue
            .map { entry ->
                entry.copy(
                    repetitions = entry.repetitions.coerceAtLeast(0),
                    intervalDays = entry.intervalDays.coerceIn(1, 3650),
                    easeFactor = if (entry.easeFactor.isFinite()) entry.easeFactor.coerceIn(1.3, 3.2) else 2.5,
                    attemptsCount = entry.attemptsCount.coerceAtLeast(1),
                    dueDateStr = entry.dueDateStr.takeIf { isValidIsoDate(it) } ?: ""
                )
            }
            .take(MAX_REVIEW_QUEUE)

        return base.copy(
            selectedLevelId = validLevel,
            activeLessonId = validLesson,
            activeScenarioId = validScenario,
            activeStudioMode = validMode,
            lessonProgressById = sanitizedLessons,
            speakingHistory = base.speakingHistory.take(MAX_SPEAKING_HISTORY),
            reviewQueue = sanitizedQueue,
            realWorldApplications = base.realWorldApplications.take(MAX_REAL_WORLD_APPLICATIONS),
            processedSubmissionKeys = base.processedSubmissionKeys.takeLast(MAX_PROCESSED_KEYS),
            completedPlaybookIds = base.completedPlaybookIds.distinct(),
            placementBaselineLevelId = validBaselineLevel,
            weeklyTargetMinutes = base.weeklyTargetMinutes.coerceIn(10, 600),
            dailyGoalMinutes = base.dailyGoalMinutes.coerceIn(2, 120),
            lastPracticedDate = base.lastPracticedDate?.takeIf { isValidIsoDate(it) } ?: "",
            streakDays = base.streakDays.coerceAtLeast(0),
            preferredSpeechRate = if (base.preferredSpeechRate.isFinite()) {
                base.preferredSpeechRate.coerceIn(0.75f, 1.25f)
            } else 1.0f
        )
    }

    fun isLevelUnlockedByPlacement(
        studio: EnglishPracticeStudioState,
        level: EnglishLevelSpec
    ): Boolean {
        val baseLvlId = studio.placementBaselineLevelId ?: return false
        val baseOrder = EnglishFlagshipCurriculumCatalog.LEVELS.firstOrNull { it.id == baseLvlId }?.order ?: return false
        return level.order <= baseOrder
    }

    fun computeLevelProgress(
        studio: EnglishPracticeStudioState,
        level: EnglishLevelSpec
    ): EnglishLevelProgressSnapshot {
        val lessons = EnglishFlagshipCurriculumCatalog.lessonsForLevel(level.id)
        val completed = lessons.count { studio.lessonProgressById[it.id]?.completed == true }
        val total = lessons.size
        val pct = if (total == 0) 0 else ((completed.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        val next = lessons.firstOrNull { studio.lessonProgressById[it.id]?.completed != true } ?: lessons.firstOrNull()
        val prevLevel = EnglishFlagshipCurriculumCatalog.LEVELS.firstOrNull { it.order == level.order - 1 }
        val unlockedPlacement = isLevelUnlockedByPlacement(studio, level)
        val prevLevelStarted = prevLevel == null ||
            EnglishFlagshipCurriculumCatalog.lessonsForLevel(prevLevel.id)
                .any { studio.lessonProgressById[it.id]?.completed == true }
        return EnglishLevelProgressSnapshot(
            level = level,
            completedLessons = completed,
            totalLessons = total,
            progressPercent = pct,
            nextLesson = next,
            prerequisitesMet = prevLevelStarted || unlockedPlacement,
            unlockedByPlacement = unlockedPlacement
        )
    }

    fun getDueReviewItems(
        studio: EnglishPracticeStudioState,
        todayStr: String = DateTimeUtils.todayStr()
    ): List<EnglishReviewMistakeEntry> {
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        return studio.reviewQueue
            .filter { !it.resolved && (it.dueDateStr.isBlank() || it.dueDateStr <= safeToday) }
            .sortedWith(
                compareBy<EnglishReviewMistakeEntry> { it.dueDateStr.ifBlank { safeToday } }
                    .thenByDescending { it.attemptsCount }
            )
    }

    fun applySelfBaselinePlacement(
        studio: EnglishPracticeStudioState,
        confidenceKey: String, // "avoid" | "hesitant" | "one_on_one" | "comfortable"
        goalContext: String
    ): EnglishPracticeStudioState {
        val cleanGoal = goalContext.trim().take(160)
        val suggestedLevelId = when (confidenceKey) {
            "comfortable" -> "level_5_fluency"
            "one_on_one" -> "level_3_conversation"
            "hesitant" -> "level_2_sentences"
            else -> "level_1_foundations"
        }
        val firstLesson = EnglishFlagshipCurriculumCatalog.lessonsForLevel(suggestedLevelId).firstOrNull()
            ?: EnglishFlagshipCurriculumCatalog.orderedLessons().first()
        return sanitizeState(studio).copy(
            placementCompleted = true,
            placementBaselineLevelId = suggestedLevelId,
            selectedLevelId = suggestedLevelId,
            activeLessonId = firstLesson.id,
            selfBaselineConfidence = confidenceKey,
            selfBaselineGoalContext = cleanGoal
        )
    }

    fun computeDimensionCompetencies(studio: EnglishPracticeStudioState): List<EnglishDimensionCompetency> {
        return EnglishFlagshipCurriculumCatalog.DIMENSIONS.map { dim ->
            val dimLessons = EnglishFlagshipCurriculumCatalog.LESSONS.filter { it.dimensionId == dim.id }
            val completedLessons = dimLessons.count { studio.lessonProgressById[it.id]?.completed == true }
            var attemptedEx = 0
            var passedEx = 0
            dimLessons.forEach { lesson ->
                val prog = studio.lessonProgressById[lesson.id]
                if (prog != null) {
                    attemptedEx += prog.exerciseCorrect.size
                    passedEx += prog.exerciseCorrect.values.count { it }
                }
            }
            val dimSpeaking = studio.speakingHistory.filter { it.dimensionId == dim.id }
            val speakingCount = dimSpeaking.size
            val avgSelfCheck = if (dimSpeaking.isNotEmpty()) {
                dimSpeaking.map {
                    (it.selfCheckPacing + it.selfCheckClarity + it.selfCheckPauseControl) / 3.0
                }.average()
            } else {
                null
            }
            val dimApps = studio.realWorldApplications.filter { it.dimensionId == dim.id }
            val appDistinctDays = dimApps.map { it.dateStr }.filter { isValidIsoDate(it) }.toSet().size
            val unresolvedMistakes = studio.reviewQueue.count { !it.resolved && it.dimensionId == dim.id }
            val scenarioTouches = EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS
                .filter { it.dimensionId == dim.id }
                .sumOf { sc -> studio.scenarioProgressById[sc.id]?.completedCount ?: 0 }

            val totalSignals = completedLessons + attemptedEx + speakingCount + scenarioTouches + dimApps.size
            val stage = when {
                totalSignals == 0 -> "Not enough evidence yet"
                dimApps.size >= 3 && appDistinctDays >= 2 && unresolvedMistakes == 0 &&
                    (avgSelfCheck == null || avgSelfCheck >= 3.5) -> "Consistent"
                dimApps.isNotEmpty() || scenarioTouches >= 1 -> "Applied"
                speakingCount >= 1 || passedEx >= 1 || completedLessons >= 1 -> "Practised"
                else -> "Explored"
            }

            val accuracyLow = attemptedEx >= 2 && (passedEx.toDouble() / attemptedEx.toDouble()) < 0.6
            val selfCheckLow = avgSelfCheck != null && avgSelfCheck < 3.0
            val flaggedSpeaking = dimSpeaking.any { it.difficultyFlagged }
            val isWeak = unresolvedMistakes > 0 || accuracyLow || selfCheckLow || flaggedSpeaking

            val summary = when {
                totalSignals == 0 && unresolvedMistakes == 0 -> "No completed practice logged yet in this area."
                else -> buildString {
                    append("$completedLessons/${dimLessons.size} lessons")
                    if (attemptedEx > 0) append(" · $passedEx/$attemptedEx checks")
                    if (speakingCount > 0) append(" · $speakingCount spoken")
                    if (dimApps.isNotEmpty()) append(" · ${dimApps.size} real-life")
                    if (unresolvedMistakes > 0) append(" · $unresolvedMistakes review")
                }
            }

            EnglishDimensionCompetency(
                dimension = dim,
                evidenceStage = stage,
                lessonsCompleted = completedLessons,
                exercisesAttempted = attemptedEx,
                exercisesPassed = passedEx,
                speakingSessions = speakingCount,
                realWorldApplications = dimApps.size,
                unresolvedMistakes = unresolvedMistakes,
                averageSelfCheck = avgSelfCheck,
                isWeakArea = isWeak,
                evidenceSummary = summary
            )
        }
    }

    fun evaluateSpokenDraftText(
        draftText: String,
        lesson: EnglishLessonSpec? = null
    ): SpokenDraftFeedback {
        val clean = draftText.trim()
        if (clean.isBlank()) {
            return SpokenDraftFeedback(
                label = "Add a short drafted response first",
                passedStructureCheck = false,
                wordCount = 0,
                strengths = emptyList(),
                suggestions = listOf("Write 1–3 short spoken sentences as if saying them aloud to someone."),
                evaluatedDimensions = listOf("Completeness"),
                disclaimer = NON_AUDIO_DISCLAIMER
            )
        }

        val words = clean.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
        val wordCount = words.size
        val sentences = clean.split(CLAUSE_SPLIT_REGEX).map { it.trim() }.filter { it.isNotBlank() }
        val longestSentenceWords = sentences.maxOfOrNull { it.split(WHITESPACE_REGEX).count { w -> w.isNotBlank() } } ?: wordCount

        val strengths = mutableListOf<String>()
        val suggestions = mutableListOf<String>()
        val evaluatedDims = mutableListOf("Length", "Sentence Construction", "Naturalness", "Clarity")

        if (wordCount in 6..55) {
            strengths += "Conversational length ($wordCount words) — focused enough for real talk."
        } else if (wordCount < 6) {
            suggestions += "Expand slightly ($wordCount words so far) — add one brief detail or friendly follow-up."
        } else {
            suggestions += "Long draft ($wordCount words) — consider breaking it into 2–3 shorter pauses."
        }

        if (longestSentenceWords <= 20 && sentences.isNotEmpty()) {
            strengths += "Crisp thought groups (longest sentence is $longestSentenceWords words)."
        } else if (longestSentenceWords > 20) {
            suggestions += "Sentence runs $longestSentenceWords words without punctuation — split it into two calmer sentences."
        }

        if (DOUBLE_BECAUSE_SO_REGEX.containsMatchIn(clean)) {
            evaluatedDims += "Grammar"
            suggestions += "Avoid doubling 'because' and 'so' in the same sentence — pick one connector."
        }
        if (DOUBLE_ALTHOUGH_BUT_REGEX.containsMatchIn(clean)) {
            evaluatedDims += "Grammar"
            suggestions += "Avoid pairing 'although/though' with 'but' — use either 'Although X, Y' or 'X, but Y'."
        }
        if (FILLER_CRUTCH_REGEX.containsMatchIn(clean)) {
            suggestions += "Drop written filler crutches ('um/uh/like you know') and pause silently instead."
        }
        if (REPEATED_INTENSIFIER_REGEX.containsMatchIn(clean)) {
            suggestions += "Swap repeated intensifiers ('very very', 'really really') for one clearer word."
        }
        if (OVER_APOLOGY_REGEX.containsMatchIn(clean)) {
            suggestions += "Skip apologizing for your English — open directly with your name or thought."
        } else {
            strengths += "Confident opening — avoids apologizing for your English."
        }

        if (clean.contains('?')) {
            strengths += "Includes a question hook to keep conversation two-way."
        } else if (lesson != null && lesson.speakingCue.modelLines.any { it.contains('?') }) {
            suggestions += "Consider ending with an easy open question or confirmation check ('...right?' / 'How about you?')."
        }

        val hasHardStructureIssue = suggestions.any {
            it.startsWith("Avoid ") || it.startsWith("Expand ") || it.startsWith("Skip ") || it.startsWith("Drop ")
        }
        val passed = wordCount >= 6 && !hasHardStructureIssue
        val label = if (passed) {
            "Clear conversational structure"
        } else {
            "Good start — refine ${suggestions.size} phrasing detail${if (suggestions.size == 1) "" else "s"}"
        }
        return SpokenDraftFeedback(
            label = label,
            passedStructureCheck = passed,
            wordCount = wordCount,
            strengths = strengths,
            suggestions = suggestions,
            evaluatedDimensions = evaluatedDims.distinct(),
            disclaimer = NON_AUDIO_DISCLAIMER
        )
    }

    fun evaluateExerciseSubmission(
        studio: EnglishPracticeStudioState,
        lessonId: String,
        exerciseId: String,
        submittedInput: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): ExerciseEvaluationOutcome {
        val safeStudio = sanitizeState(studio)
        val lesson = EnglishFlagshipCurriculumCatalog.lessonById(lessonId)
            ?: return ExerciseEvaluationOutcome(safeStudio, false, "Lesson not found", "Pick a lesson from the path.")
        val exercise = lesson.exercises.firstOrNull { it.id == exerciseId }
            ?: return ExerciseEvaluationOutcome(safeStudio, false, "Exercise not found", "Select an exercise item.")

        val cleanInput = submittedInput.trim()
        if (cleanInput.isBlank()) {
            return ExerciseEvaluationOutcome(
                nextStudio = safeStudio,
                isCorrect = false,
                feedbackHeadline = "Enter or choose an answer first",
                detailedFeedback = exercise.hint
            )
        }

        val eval = when (exercise.kind) {
            "fill_blank" -> evaluateFillBlank(exercise, cleanInput)
            "order_words" -> evaluateOrderWords(exercise, cleanInput)
            "error_correction" -> evaluateErrorCorrection(exercise, cleanInput)
            "open_draft", "sentence_build" -> evaluateOpenOrSentenceBuild(exercise, lesson, cleanInput)
            else -> evaluateChoiceOrUpgrade(exercise, cleanInput)
        }

        val existingProg = safeStudio.lessonProgressById[lessonId] ?: EnglishStudioLessonProgress(lessonId = lessonId)
        val nextAnswers = existingProg.exerciseAnswers + (exerciseId to cleanInput)
        val nextCorrectMap = existingProg.exerciseCorrect + (exerciseId to eval.isCorrect)
        val prevBest = existingProg.exerciseBestScore[exerciseId] ?: 0
        val currentScore = if (eval.isCorrect) 100 else 40
        val nextBestMap = existingProg.exerciseBestScore + (exerciseId to max(prevBest, currentScore))
        val updatedStage = if (existingProg.completed) existingProg.masteryStatus else "practised"

        val nextProgress = existingProg.copy(
            lastPracticedDate = todayStr,
            exerciseAnswers = nextAnswers,
            exerciseCorrect = nextCorrectMap,
            exerciseBestScore = nextBestMap,
            attemptsCount = existingProg.attemptsCount + 1,
            passedExerciseCount = nextCorrectMap.values.count { it },
            masteryStatus = updatedStage
        )

        var nextQueue = safeStudio.reviewQueue
        var addedReview = false
        val reviewItemId = "rev_ex_${lessonId}_$exerciseId"
        if (!eval.isCorrect) {
            val existingRev = nextQueue.firstOrNull { it.id == reviewItemId }
            val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 1), fromDateStr = todayStr)
            val updatedRev = EnglishReviewMistakeEntry(
                id = reviewItemId,
                itemType = "exercise",
                sourceId = lessonId,
                dimensionId = lesson.dimensionId,
                title = "${lesson.title} · Practice Check",
                promptText = exercise.prompt,
                userAttempt = if (exercise.kind in setOf("choice", "upgrade")) {
                    exercise.options.firstOrNull { it.id == cleanInput }?.text ?: cleanInput
                } else {
                    cleanInput.replace(TOKEN_SEPARATOR, " ")
                },
                expectedGuidance = when (exercise.kind) {
                    "choice", "upgrade" -> exercise.options.firstOrNull { it.id == exercise.correctOptionId }?.text ?: exercise.explanation
                    "order_words" -> exercise.expectedOrderTokens.joinToString(" ")
                    "fill_blank" -> exercise.acceptedAlternatives.firstOrNull().orEmpty().ifBlank { exercise.sampleStrongResponse }
                    else -> exercise.sampleStrongResponse.ifBlank { exercise.explanation }
                },
                dueDateStr = todayStr,
                repetitions = 0,
                intervalDays = sm2.intervalDays,
                easeFactor = sm2.easeFactor,
                resolved = false,
                attemptsCount = (existingRev?.attemptsCount ?: 0) + 1,
                lastReviewedDate = todayStr
            )
            nextQueue = (listOf(updatedRev) + nextQueue.filterNot { it.id == reviewItemId }).take(MAX_REVIEW_QUEUE)
            addedReview = true
        } else {
            nextQueue = nextQueue.map { rev ->
                if (rev.id == reviewItemId) {
                    val sm2 = SpacedRepetitionEngine.calculateSM2(
                        SM2ReviewInput(
                            grade = 4,
                            repetitions = rev.repetitions,
                            intervalDays = rev.intervalDays,
                            easeFactor = rev.easeFactor
                        ),
                        fromDateStr = todayStr
                    )
                    rev.copy(
                        repetitions = sm2.repetitions,
                        intervalDays = sm2.intervalDays,
                        easeFactor = sm2.easeFactor,
                        dueDateStr = sm2.nextReviewDate,
                        resolved = sm2.repetitions >= 2,
                        lastReviewedDate = todayStr
                    )
                } else rev
            }
        }

        val nextStudio = updateStreakDates(safeStudio, todayStr).copy(
            activeLessonId = lessonId,
            selectedLevelId = lesson.levelId,
            lessonProgressById = safeStudio.lessonProgressById + (lessonId to nextProgress),
            reviewQueue = nextQueue
        )

        return ExerciseEvaluationOutcome(
            nextStudio = nextStudio,
            isCorrect = eval.isCorrect,
            feedbackHeadline = eval.headline,
            detailedFeedback = eval.detail,
            evaluatedDimensions = eval.dimensions,
            disclaimerNote = eval.disclaimer,
            addedReviewItem = addedReview,
            acceptedAlternativeMatched = eval.acceptedAlt
        )
    }

    private data class InternalEvalResult(
        val isCorrect: Boolean,
        val headline: String,
        val detail: String,
        val dimensions: Map<String, String>,
        val disclaimer: String? = null,
        val acceptedAlt: Boolean = false
    )

    private fun evaluateChoiceOrUpgrade(exercise: EnglishExerciseSpec, cleanInput: String): InternalEvalResult {
        val picked = exercise.options.firstOrNull { it.id == cleanInput }
        val isCorrect = picked != null && picked.id == exercise.correctOptionId
        val dims = mapOf(
            "Correctness" to if (isCorrect) "Matched natural option" else "Needs refinement",
            "Naturalness" to if (isCorrect) "Warm & idiomatic" else "Check tone contrast below"
        )
        val detail = buildString {
            if (picked != null) {
                append(picked.optionFeedback)
                append("\n")
            }
            append(exercise.explanation)
        }
        return InternalEvalResult(
            isCorrect = isCorrect,
            headline = if (isCorrect) "Natural choice!" else "Let's look closer",
            detail = detail,
            dimensions = dims
        )
    }

    private fun evaluateFillBlank(exercise: EnglishExerciseSpec, cleanInput: String): InternalEvalResult {
        val normInput = normalizeForMatch(cleanInput)
        val normalizedAlts = exercise.acceptedAlternatives.map { normalizeForMatch(it) }.filter { it.isNotBlank() }
        val matchedAlt = normInput in normalizedAlts
        val dims = mapOf(
            "Correctness" to if (matchedAlt) "Exact phrase match" else "Different wording",
            "Vocabulary" to if (matchedAlt) "Natural expression" else "Try the cue phrase"
        )
        val detail = if (matchedAlt) {
            "Clean phrasing! ${exercise.explanation}"
        } else {
            "Expected: ${exercise.acceptedAlternatives.joinToString(" / ")}.\n${exercise.explanation}"
        }
        return InternalEvalResult(
            isCorrect = matchedAlt,
            headline = if (matchedAlt) "Spot on!" else "Close — check the exact phrase",
            detail = detail,
            dimensions = dims,
            acceptedAlt = matchedAlt && normalizedAlts.indexOf(normInput) > 0
        )
    }

    private fun evaluateOrderWords(exercise: EnglishExerciseSpec, cleanInput: String): InternalEvalResult {
        val submittedTokens = if (cleanInput.contains(TOKEN_SEPARATOR)) {
            cleanInput.split(TOKEN_SEPARATOR).map { it.trim() }.filter { it.isNotBlank() }
        } else {
            emptyList()
        }
        val expectedNorm = normalizeForMatch(exercise.expectedOrderTokens.joinToString(" "))
        val submittedNorm = if (submittedTokens.isNotEmpty()) {
            normalizeForMatch(submittedTokens.joinToString(" "))
        } else {
            normalizeForMatch(cleanInput)
        }
        val altNorms = exercise.acceptedAlternatives.map { normalizeForMatch(it) }
        val isMatch = submittedNorm == expectedNorm || submittedNorm in altNorms

        val firstMismatchPos = if (!isMatch && submittedTokens.isNotEmpty()) {
            submittedTokens.zip(exercise.expectedOrderTokens).indexOfFirst { (a, b) ->
                normalizeForMatch(a) != normalizeForMatch(b)
            }.takeIf { it >= 0 }
        } else null

        val dims = mapOf(
            "Sentence Construction" to if (isMatch) "Natural word order" else "Order mismatch",
            "Clarity" to if (isMatch) "Flows smoothly" else "Reorder opening/closing chunk"
        )
        val detail = buildString {
            if (isMatch) {
                append(exercise.explanation)
            } else {
                if (firstMismatchPos != null) {
                    append("Check chunk #${firstMismatchPos + 1} ('${submittedTokens[firstMismatchPos]}').\n")
                } else if (submittedTokens.size != exercise.expectedOrderTokens.size && submittedTokens.isNotEmpty()) {
                    append("Use all ${exercise.expectedOrderTokens.size} phrase blocks (${submittedTokens.size} placed).\n")
                }
                append("Natural order: \"${exercise.expectedOrderTokens.joinToString(" ")}\"\n")
                append(exercise.explanation)
            }
        }
        return InternalEvalResult(
            isCorrect = isMatch,
            headline = if (isMatch) "Natural sentence order!" else "Adjust the phrase order",
            detail = detail,
            dimensions = dims,
            acceptedAlt = submittedNorm != expectedNorm && submittedNorm in altNorms
        )
    }

    private fun evaluateErrorCorrection(exercise: EnglishExerciseSpec, cleanInput: String): InternalEvalResult {
        val normInput = normalizeForMatch(cleanInput)
        val normErroneous = normalizeForMatch(exercise.erroneousSentence)
        if (normInput == normErroneous) {
            return InternalEvalResult(
                isCorrect = false,
                headline = "Same as the original sentence",
                detail = "That still matches the awkward phrasing. Hint: ${exercise.hint}\n${exercise.explanation}",
                dimensions = mapOf(
                    "Grammar" to "Unchanged error",
                    "Correctness" to "Needs revision"
                )
            )
        }
        val altNorms = exercise.acceptedAlternatives.map { normalizeForMatch(it) }.filter { it.isNotBlank() }
        val exactAlt = normInput in altNorms
        val draftCheck = evaluateSpokenDraftText(cleanInput, null)
        // Accept close natural paraphrases if they include key repair structure without claiming full AI grading
        val looksRepaired = exactAlt || (draftCheck.passedStructureCheck && altNorms.any { alt ->
            val altWords = alt.split(" ").filter { it.length >= 3 }.toSet()
            val inputWords = normInput.split(" ").toSet()
            altWords.isNotEmpty() && altWords.intersect(inputWords).size.toDouble() / altWords.size.toDouble() >= 0.72
        })

        val dims = mapOf(
            "Grammar" to if (looksRepaired) "Error resolved" else "Still check structure",
            "Naturalness" to if (exactAlt) "Matches natural phrasing" else if (looksRepaired) "Acceptable alternative phrasing" else "Compare with sample"
        )
        val detail = if (looksRepaired) {
            buildString {
                if (!exactAlt) append("Good alternative phrasing! ")
                append(exercise.explanation)
                if (exercise.sampleStrongResponse.isNotBlank()) {
                    append("\nModel: \"${exercise.sampleStrongResponse}\"")
                }
            }
        } else {
            "Compare with a natural fix: \"${exercise.sampleStrongResponse.ifBlank { exercise.acceptedAlternatives.firstOrNull().orEmpty() }}\"\n${exercise.explanation}"
        }
        return InternalEvalResult(
            isCorrect = looksRepaired,
            headline = when {
                exactAlt -> "Clean fix!"
                looksRepaired -> "Good alternative fix!"
                else -> "Keep refining the correction"
            },
            detail = detail,
            dimensions = dims,
            disclaimer = if (!exactAlt) NON_AUDIO_DISCLAIMER else null,
            acceptedAlt = looksRepaired && !exactAlt
        )
    }

    private fun evaluateOpenOrSentenceBuild(
        exercise: EnglishExerciseSpec,
        lesson: EnglishLessonSpec,
        cleanInput: String
    ): InternalEvalResult {
        val draftCheck = evaluateSpokenDraftText(cleanInput, lesson)
        val normInput = normalizeForMatch(cleanInput)
        val altNorms = exercise.acceptedAlternatives.map { normalizeForMatch(it) }
        val exactAlt = normInput in altNorms
        val matchedSignal = exactAlt || exercise.keywordSignals.isEmpty() ||
            exercise.keywordSignals.any { sig -> matchesSignalWordBoundary(normInput, sig) }
        val isCorrect = exactAlt || (draftCheck.passedStructureCheck && matchedSignal)

        val dims = mapOf(
            "Structure" to if (draftCheck.passedStructureCheck) "Clear thought groups" else "Refine phrasing",
            "Relevance" to if (matchedSignal) "Uses lesson pattern" else "Add target cue phrase",
            "Clarity" to if (isCorrect) "Conversational & direct" else "Tighten wording"
        )
        val detail = buildString {
            if (draftCheck.strengths.isNotEmpty()) append(draftCheck.strengths.joinToString(" "))
            val extraTips = draftCheck.suggestions.toMutableList()
            if (!matchedSignal) {
                extraTips += "Try including a key lesson signal (${exercise.keywordSignals.take(3).joinToString(" / ")})."
            }
            if (extraTips.isNotEmpty()) {
                if (isNotEmpty()) append("\n")
                append("Suggestions: ${extraTips.joinToString(" ")}")
            }
            if (exercise.sampleStrongResponse.isNotBlank()) {
                append("\nExample strong phrasing: \"${exercise.sampleStrongResponse}\"")
            }
        }
        return InternalEvalResult(
            isCorrect = isCorrect,
            headline = if (isCorrect) "Solid structured draft" else "Draft needs one small adjustment",
            detail = detail,
            dimensions = dims,
            disclaimer = draftCheck.disclaimer,
            acceptedAlt = exactAlt
        )
    }

    fun retryExerciseWithoutLosingHistory(
        studio: EnglishPracticeStudioState,
        lessonId: String,
        exerciseId: String
    ): EnglishPracticeStudioState {
        val prog = studio.lessonProgressById[lessonId] ?: return studio
        // Preserve attemptsCount, passedExerciseCount history best scores, and reviewQueue!
        return studio.copy(
            lessonProgressById = studio.lessonProgressById + (
                lessonId to prog.copy(
                    exerciseAnswers = prog.exerciseAnswers - exerciseId,
                    exerciseCorrect = prog.exerciseCorrect - exerciseId
                )
            )
        )
    }

    fun hasMinimumEvidenceToCompleteLesson(
        studio: EnglishPracticeStudioState,
        lessonId: String
    ): Boolean {
        val prog = studio.lessonProgressById[lessonId]
        val hasExerciseEvidence = (prog?.attemptsCount ?: 0) >= 1
        val hasSpeakingEvidence = studio.speakingHistory.any { it.lessonId == lessonId }
        return hasExerciseEvidence || hasSpeakingEvidence
    }

    fun completeLessonCascade(
        state: AppState,
        lessonId: String,
        confidenceRating: Int? = null,
        lowEnergyAdapted: Boolean = false,
        notes: String = "",
        saveToRecallCard: Boolean = false,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val lesson = EnglishFlagshipCurriculumCatalog.lessonById(lessonId)
            ?: return CascadeMutationResult(state, "English lesson not found.")
        val baseStudio = sanitizeState(state.englishPracticeStudio)
        val existing = baseStudio.lessonProgressById[lessonId] ?: EnglishStudioLessonProgress(lessonId = lessonId)
        val wasAlreadyDone = existing.completed

        // Honest progress invariant: lesson cannot be completed merely by opening its screen!
        val hasEvidence = wasAlreadyDone || lowEnergyAdapted || hasMinimumEvidenceToCompleteLesson(baseStudio, lessonId)
        if (!hasEvidence) {
            return CascadeMutationResult(
                nextState = state,
                summaryToast = "Attempt at least 1 exercise or speaking drill before completing '${lesson.title}'."
            )
        }

        val updatedStage = when {
            existing.realWorldAppliedCount >= 3 -> "consistent"
            existing.realWorldAppliedCount >= 1 -> "applied"
            else -> "practised"
        }
        val updatedProg = existing.copy(
            completed = true,
            completedAtMs = existing.completedAtMs ?: nowMs,
            lastPracticedDate = todayStr,
            notes = notes.trim().ifBlank { existing.notes },
            confidenceRating = confidenceRating?.coerceIn(1, 5) ?: existing.confidenceRating,
            lowEnergyCompleted = existing.lowEnergyCompleted || lowEnergyAdapted,
            masteryStatus = updatedStage
        )
        val nextProgressMap = baseStudio.lessonProgressById + (lessonId to updatedProg)

        val ordered = EnglishFlagshipCurriculumCatalog.orderedLessons()
        val currentIdx = ordered.indexOfFirst { it.id == lessonId }
        val nextLesson = if (currentIdx >= 0) {
            ordered.drop(currentIdx + 1).firstOrNull { nextProgressMap[it.id]?.completed != true }
                ?: ordered.firstOrNull { nextProgressMap[it.id]?.completed != true }
                ?: ordered.getOrElse(minOf(currentIdx + 1, ordered.lastIndex)) { lesson }
        } else lesson

        val nextStudio = updateStreakDates(baseStudio, todayStr).copy(
            selectedLevelId = nextLesson.levelId,
            activeLessonId = nextLesson.id,
            lessonProgressById = nextProgressMap
        )

        var current = state.copy(englishPracticeStudio = nextStudio)
        var xpDelta = 0
        var coinsDelta = 0
        var rewardOutcome: RewardGrantOutcome? = null
        val triggered = mutableListOf("English Studio")

        if (!wasAlreadyDone) {
            val mins = if (lowEnergyAdapted) 2 else lesson.estimatedMinutes
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = current,
                kind = RewardActionKind.COURSE_LESSON,
                rawXp = GamificationAndRewardEngine.baseRewardFor(RewardActionKind.COURSE_LESSON, mins).baseXp,
                rawCoins = 3,
                eventNodeId = lesson.id,
                idempotencyKey = "eng_lesson_${lesson.id}",
                todayStr = todayStr,
                nowMs = nowMs,
                emitEventRecord = true
            )
            current = reward.nextState
            rewardOutcome = reward
            xpDelta += reward.xpAwarded
            coinsDelta += reward.coinsAwarded
            val act = ActivityRecord(
                id = DateTimeUtils.nextUniqueId("act_eng", nowMs),
                date = todayStr,
                timestamp = nowMs,
                title = "English Practice: ${lesson.title}",
                domain = "learning",
                value = mins.toDouble(),
                unit = "min",
                durationMinutes = mins,
                notes = lesson.objective,
                xpEarned = reward.xpAwarded,
                coinsEarned = reward.coinsAwarded
            )
            current = current.copy(activityRecords = listOf(act) + current.activityRecords)
            triggered += "Learning Log"
        }

        if (saveToRecallCard) {
            val alreadyHasCard = current.learnedItems.orEmpty().any {
                it.sourceType == "english_studio" && it.title.equals(lesson.title, ignoreCase = true)
            }
            if (!alreadyHasCard) {
                val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 4), fromDateStr = todayStr)
                val card = LearnedItem(
                    id = DateTimeUtils.nextUniqueId("lrn_eng", nowMs),
                    title = lesson.title,
                    pillarId = "learn",
                    category = "Everyday English",
                    domain = "learning",
                    takeaway = lesson.corePattern,
                    keyTakeaway = lesson.corePattern,
                    sourceTitle = "English Speaking Studio",
                    sourceType = "english_studio",
                    tags = listOf("English", "Speaking", lesson.dimensionId),
                    recallPrompt = lesson.recallQuestion,
                    recallAnswer = lesson.recallAnswer,
                    repetitions = 1,
                    easeFactor = sm2.easeFactor,
                    intervalDays = sm2.intervalDays,
                    nextReviewDate = sm2.nextReviewDate,
                    masteryLevel = sm2.masteryLevel,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                current = current.copy(learnedItems = listOf(card) + current.learnedItems.orEmpty())
                triggered += "Memory Cards"
            }
        }

        val rewardStr = rewardOutcome?.let { GamificationAndRewardEngine.formatRewardSuffix(it) }.orEmpty()
        return CascadeMutationResult(
            nextState = current,
            summaryToast = if (wasAlreadyDone) {
                "Updated review notes for '${lesson.title}'"
            } else {
                "Completed '${lesson.title}'$rewardStr · Up next: ${nextLesson.title}"
            },
            triggeredLinks = triggered.distinct(),
            xpDelta = xpDelta,
            coinsDelta = coinsDelta
        )
    }

    fun recordSpeakingPracticeCascade(
        state: AppState,
        lessonId: String?,
        promptTitle: String,
        durationSeconds: Int,
        lowEnergyAdapted: Boolean,
        usedModelAudio: Boolean,
        micCapabilityStatus: String,
        spokenDraftText: String,
        selfCheckPacing: Int,
        selfCheckClarity: Int,
        selfCheckPauseControl: Int,
        flagDifficultForReview: Boolean,
        clientSubmissionId: String = "",
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val baseStudio = sanitizeState(state.englishPracticeStudio)

        // Idempotency guard against double-taps / duplicate submissions
        if (clientSubmissionId.isNotBlank() && clientSubmissionId in baseStudio.processedSubmissionKeys) {
            return CascadeMutationResult(
                nextState = state,
                summaryToast = "Speaking session already saved."
            )
        }

        // Honest duration guard: never fabricate fake speaking minutes!
        val minAllowed = if (lowEnergyAdapted) 1 else MIN_VALID_SPEAKING_SECONDS
        if (durationSeconds < minAllowed) {
            return CascadeMutationResult(
                nextState = state,
                summaryToast = "Speak for at least ${minAllowed}s before saving so your log stays honest."
            )
        }

        val safeSecs = durationSeconds.coerceIn(minAllowed, 1800)
        val lesson = EnglishFlagshipCurriculumCatalog.lessonById(lessonId)
        val dimId = lesson?.dimensionId ?: "clarity_pacing"
        val cleanDraft = spokenDraftText.trim()
        val draftEval = if (cleanDraft.isNotBlank()) evaluateSpokenDraftText(cleanDraft, lesson) else null
        val pacing = selfCheckPacing.coerceIn(1, 5)
        val clarity = selfCheckClarity.coerceIn(1, 5)
        val pauses = selfCheckPauseControl.coerceIn(1, 5)

        val record = EnglishSpeakingPracticeRecord(
            id = DateTimeUtils.nextUniqueId("eng_spk", nowMs),
            clientSubmissionId = clientSubmissionId,
            dateStr = todayStr,
            timestampMs = nowMs,
            lessonId = lesson?.id.orEmpty(),
            promptTitle = promptTitle.trim().ifBlank { lesson?.speakingCue?.promptTitle ?: "Guided Speaking Practice" },
            durationSeconds = safeSecs,
            lowEnergyAdapted = lowEnergyAdapted,
            usedModelAudio = usedModelAudio,
            micCapabilityStatus = micCapabilityStatus.ifBlank { "manifest_gated" },
            spokenDraftText = cleanDraft,
            draftFeedbackSummary = draftEval?.label.orEmpty(),
            selfCheckPacing = pacing,
            selfCheckClarity = clarity,
            selfCheckPauseControl = pauses,
            difficultyFlagged = flagDifficultForReview,
            dimensionId = dimId
        )

        val avgCheck = (pacing + clarity + pauses) / 3.0
        var nextQueue = baseStudio.reviewQueue
        val triggered = mutableListOf("Speaking Log")

        if (flagDifficultForReview || avgCheck < 3.0 || (draftEval != null && !draftEval.passedStructureCheck)) {
            val reviewId = "rev_spk_${lesson?.id ?: "free"}_${todayStr}_${record.id.takeLast(6)}"
            val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 2), fromDateStr = todayStr)
            val revEntry = EnglishReviewMistakeEntry(
                id = reviewId,
                itemType = "speaking_phrase",
                sourceId = lesson?.id.orEmpty(),
                dimensionId = dimId,
                title = "Retry Speaking: ${record.promptTitle}",
                promptText = lesson?.speakingCue?.modelLines?.firstOrNull() ?: record.promptTitle,
                userAttempt = cleanDraft.ifBlank { "Self-check avg ${String.format(Locale.US, "%.1f", avgCheck)}/5" },
                expectedGuidance = lesson?.speakingCue?.stressNote ?: "Slow down 10%, pause between chunks, and stress key words.",
                dueDateStr = todayStr,
                repetitions = 0,
                intervalDays = sm2.intervalDays,
                easeFactor = sm2.easeFactor,
                resolved = false,
                attemptsCount = 1,
                lastReviewedDate = todayStr
            )
            nextQueue = (listOf(revEntry) + nextQueue).take(MAX_REVIEW_QUEUE)
            triggered += "Review Queue"
        }

        val nextKeys = if (clientSubmissionId.isNotBlank()) {
            (baseStudio.processedSubmissionKeys + clientSubmissionId).takeLast(MAX_PROCESSED_KEYS)
        } else baseStudio.processedSubmissionKeys

        val nextStudio = updateStreakDates(baseStudio, todayStr).copy(
            speakingHistory = (listOf(record) + baseStudio.speakingHistory).take(MAX_SPEAKING_HISTORY),
            reviewQueue = nextQueue,
            processedSubmissionKeys = nextKeys
        )
        val mins = max(1, (safeSecs + 59) / 60)
        val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state.copy(englishPracticeStudio = nextStudio),
            kind = RewardActionKind.COURSE_LESSON,
            rawXp = max(5, mins * 4),
            rawCoins = 2,
            eventNodeId = record.id,
            idempotencyKey = if (clientSubmissionId.isNotBlank()) "eng_spk_$clientSubmissionId" else null,
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = true
        )
        val act = ActivityRecord(
            id = DateTimeUtils.nextUniqueId("act_engspk", nowMs),
            date = todayStr,
            timestamp = nowMs,
            title = "Speaking Practice: ${record.promptTitle}",
            domain = "learning",
            value = mins.toDouble(),
            unit = "min",
            durationMinutes = mins,
            notes = if (cleanDraft.isNotBlank()) "Drafted + self-checked ($clarity/5 clarity)" else "Timed aloud drill (${safeSecs}s)",
            xpEarned = reward.xpAwarded,
            coinsEarned = reward.coinsAwarded
        )
        val nextState = reward.nextState.copy(
            activityRecords = listOf(act) + reward.nextState.activityRecords
        )
        return CascadeMutationResult(
            nextState = nextState,
            summaryToast = "Logged ${safeSecs}s speaking practice (+${reward.xpAwarded} XP)",
            triggeredLinks = triggered.distinct(),
            xpDelta = reward.xpAwarded,
            coinsDelta = reward.coinsAwarded
        )
    }

    fun logRealWorldApplicationCascade(
        state: AppState,
        lessonId: String?,
        contextLabel: String,
        outcomeNote: String,
        confidenceRating: Int,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val cleanNote = outcomeNote.trim()
        if (cleanNote.length < 4) {
            return CascadeMutationResult(state, "Write a short note about how the real-life conversation went.")
        }
        val baseStudio = sanitizeState(state.englishPracticeStudio)
        val lesson = EnglishFlagshipCurriculumCatalog.lessonById(lessonId)
        val dimId = lesson?.dimensionId ?: "social_disagreement"
        val record = EnglishRealWorldApplicationRecord(
            id = DateTimeUtils.nextUniqueId("eng_app", nowMs),
            dateStr = todayStr,
            timestampMs = nowMs,
            lessonId = lesson?.id.orEmpty(),
            dimensionId = dimId,
            contextLabel = contextLabel.trim().ifBlank { "Everyday conversation" }.take(60),
            outcomeNote = cleanNote.take(400),
            confidenceRating = confidenceRating.coerceIn(1, 5)
        )
        val updatedLessons = if (lesson != null) {
            val prev = baseStudio.lessonProgressById[lesson.id] ?: EnglishStudioLessonProgress(lessonId = lesson.id)
            val newAppCount = prev.realWorldAppliedCount + 1
            val nextStage = if (newAppCount >= 3) "consistent" else "applied"
            baseStudio.lessonProgressById + (
                lesson.id to prev.copy(
                    realWorldAppliedCount = newAppCount,
                    realWorldAppliedNote = cleanNote.take(240),
                    masteryStatus = nextStage,
                    lastPracticedDate = todayStr
                )
            )
        } else baseStudio.lessonProgressById

        val nextStudio = updateStreakDates(baseStudio, todayStr).copy(
            lessonProgressById = updatedLessons,
            realWorldApplications = (listOf(record) + baseStudio.realWorldApplications).take(MAX_REAL_WORLD_APPLICATIONS)
        )
        val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state.copy(englishPracticeStudio = nextStudio),
            kind = RewardActionKind.FEYNMAN_CAPTURE,
            rawXp = 12,
            rawCoins = 3,
            eventNodeId = record.id,
            idempotencyKey = null,
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = false
        )
        return CascadeMutationResult(
            nextState = reward.nextState,
            summaryToast = "Logged real-world practice (+${reward.xpAwarded} XP)",
            triggeredLinks = listOf("Real-World Application"),
            xpDelta = reward.xpAwarded,
            coinsDelta = reward.coinsAwarded
        )
    }

    fun advanceConversationTurn(
        studio: EnglishPracticeStudioState,
        scenarioId: String,
        choiceId: String?,
        customDraft: String? = null,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): ScenarioTurnOutcome {
        val safeStudio = sanitizeState(studio)
        val scenario = EnglishFlagshipCurriculumCatalog.scenarioById(scenarioId)
            ?: return ScenarioTurnOutcome(safeStudio, "Scenario not found", "Select a conversation scenario.", false, false)
        val existing = safeStudio.scenarioProgressById[scenarioId] ?: EnglishConversationProgress(scenarioId = scenarioId)
        val turnIdx = existing.currentTurnIndex.coerceIn(0, scenario.turns.lastIndex)
        val turn = scenario.turns[turnIdx]

        val cleanDraft = customDraft?.trim().orEmpty()
        val chosenOption = choiceId?.let { id -> turn.choices.firstOrNull { it.id == id } }

        if (chosenOption == null && cleanDraft.isBlank()) {
            return ScenarioTurnOutcome(
                nextStudio = safeStudio,
                feedbackHeadline = "Pick a reply or draft your own line",
                feedbackDetail = turn.listenerCue,
                isStrongMove = false,
                scenarioCompletedNow = false
            )
        }

        val isStrong: Boolean
        val headline: String
        val detail: String
        val nextDraftMap = existing.customDraftsByTurn.toMutableMap()
        val nextStrongMap = existing.turnStrongFlags.toMutableMap()
        val nextChoiceIds = existing.selectedChoiceIds.toMutableList()
        var nextQueue = safeStudio.reviewQueue
        var addedReview = false

        if (chosenOption != null) {
            isStrong = chosenOption.isStrongChoice
            headline = "${chosenOption.toneTag} · ${if (isStrong) "Works smoothly" else "Watch the tone"}"
            detail = chosenOption.feedback
            nextChoiceIds += chosenOption.id
            if (!isStrong) {
                val bestOption = turn.choices.firstOrNull { it.isStrongChoice }
                val revId = "rev_sc_${scenarioId}_t$turnIdx"
                val existingRev = nextQueue.firstOrNull { it.id == revId }
                val revEntry = EnglishReviewMistakeEntry(
                    id = revId,
                    itemType = "scenario_turn",
                    sourceId = scenarioId,
                    dimensionId = scenario.dimensionId,
                    title = "${scenario.title} · Turn ${turnIdx + 1}",
                    promptText = "${turn.speakerName}: \"${turn.speakerLine}\"",
                    userAttempt = chosenOption.spokenText,
                    expectedGuidance = bestOption?.spokenText ?: scenario.takeawayRule,
                    dueDateStr = todayStr,
                    repetitions = 0,
                    intervalDays = 1,
                    easeFactor = 2.5,
                    resolved = false,
                    attemptsCount = (existingRev?.attemptsCount ?: 0) + 1,
                    lastReviewedDate = todayStr
                )
                nextQueue = (listOf(revEntry) + nextQueue.filterNot { it.id == revId }).take(MAX_REVIEW_QUEUE)
                addedReview = true
            }
        } else {
            val draftEval = evaluateSpokenDraftText(cleanDraft, null)
            isStrong = draftEval.passedStructureCheck
            headline = "Custom Reply Check · ${draftEval.label}"
            detail = buildString {
                if (draftEval.strengths.isNotEmpty()) append(draftEval.strengths.joinToString(" "))
                if (draftEval.suggestions.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append(draftEval.suggestions.joinToString(" "))
                }
                append("\nNote: ${draftEval.disclaimer}")
            }
            nextDraftMap[turnIdx] = cleanDraft
        }
        nextStrongMap[turnIdx] = isStrong

        val isLastTurn = turnIdx >= scenario.turns.lastIndex
        val updatedProgress = existing.copy(
            currentTurnIndex = if (isLastTurn) scenario.turns.size else turnIdx + 1,
            selectedChoiceIds = nextChoiceIds,
            customDraftsByTurn = nextDraftMap,
            turnStrongFlags = nextStrongMap,
            completedCount = if (isLastTurn) existing.completedCount + 1 else existing.completedCount,
            lastOutcomeTag = if (isStrong) "clear_fluent" else "needs_polish",
            lastCompletedDate = if (isLastTurn) todayStr else existing.lastCompletedDate,
            updatedAtMs = nowMs
        )

        val nextStudio = updateStreakDates(safeStudio, todayStr).copy(
            activeScenarioId = scenarioId,
            scenarioProgressById = safeStudio.scenarioProgressById + (scenarioId to updatedProgress),
            reviewQueue = nextQueue
        )

        return ScenarioTurnOutcome(
            nextStudio = nextStudio,
            feedbackHeadline = headline,
            feedbackDetail = detail,
            isStrongMove = isStrong,
            scenarioCompletedNow = isLastTurn,
            addedReviewItem = addedReview
        )
    }

    fun resetConversationScenario(
        studio: EnglishPracticeStudioState,
        scenarioId: String,
        nowMs: Long = System.currentTimeMillis()
    ): EnglishPracticeStudioState {
        val existing = studio.scenarioProgressById[scenarioId] ?: EnglishConversationProgress(scenarioId = scenarioId)
        val reset = existing.copy(
            currentTurnIndex = 0,
            selectedChoiceIds = emptyList(),
            customDraftsByTurn = emptyMap(),
            turnStrongFlags = emptyMap(),
            updatedAtMs = nowMs
        )
        return studio.copy(
            activeScenarioId = scenarioId,
            scenarioProgressById = studio.scenarioProgressById + (scenarioId to reset)
        )
    }

    fun reviewMistakeQueueItem(
        state: AppState,
        reviewId: String,
        qualityGrade: Int,
        retryDraft: String = "",
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val baseStudio = sanitizeState(state.englishPracticeStudio)
        val target = baseStudio.reviewQueue.firstOrNull { it.id == reviewId }
            ?: return CascadeMutationResult(state, "Review item not found.")

        val grade = qualityGrade.coerceIn(0, 5)
        val sm2 = SpacedRepetitionEngine.calculateSM2(
            SM2ReviewInput(
                grade = grade,
                repetitions = target.repetitions,
                intervalDays = target.intervalDays,
                easeFactor = target.easeFactor
            ),
            fromDateStr = todayStr
        )
        val isResolved = grade >= 4 && sm2.repetitions >= 2
        val updatedEntry = target.copy(
            userAttempt = retryDraft.trim().ifBlank { target.userAttempt },
            repetitions = sm2.repetitions,
            intervalDays = sm2.intervalDays,
            easeFactor = sm2.easeFactor,
            dueDateStr = sm2.nextReviewDate,
            resolved = isResolved,
            attemptsCount = target.attemptsCount + 1,
            lastReviewedDate = todayStr
        )

        val nextQueue = baseStudio.reviewQueue.map { if (it.id == reviewId) updatedEntry else it }
        val nextStudio = updateStreakDates(baseStudio, todayStr).copy(reviewQueue = nextQueue)
        val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
            state = state.copy(englishPracticeStudio = nextStudio),
            kind = RewardActionKind.FEYNMAN_CAPTURE,
            rawXp = if (grade >= 3) 8 else 4,
            rawCoins = 1,
            eventNodeId = target.id,
            idempotencyKey = "eng_rev_${target.id}_$todayStr",
            todayStr = todayStr,
            nowMs = nowMs,
            emitEventRecord = false
        )
        val msg = if (isResolved) {
            "Mastered '${target.title}' — review interval complete"
        } else {
            "Scheduled next review for ${sm2.nextReviewDate} (${sm2.intervalDays}d)"
        }
        return CascadeMutationResult(
            nextState = reward.nextState,
            summaryToast = msg,
            triggeredLinks = listOf("Spaced Review"),
            xpDelta = reward.xpAwarded,
            coinsDelta = reward.coinsAwarded
        )
    }

    fun markPlaybookPracticedCascade(
        state: AppState,
        playbookId: String,
        saveToRecall: Boolean = false,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val pb = EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES.firstOrNull { it.id == playbookId }
            ?: return CascadeMutationResult(state, "Playbook script not found.")
        val baseStudio = sanitizeState(state.englishPracticeStudio)
        val nextIds = (listOf(pb.id) + baseStudio.completedPlaybookIds).distinct()
        var current = state.copy(
            englishPracticeStudio = updateStreakDates(baseStudio, todayStr).copy(completedPlaybookIds = nextIds)
        )
        val triggered = mutableListOf("Playbook Script")
        if (saveToRecall) {
            val already = current.learnedItems.orEmpty().any {
                it.sourceType == "english_playbook" && it.title.equals(pb.title, ignoreCase = true)
            }
            if (!already) {
                val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 4), fromDateStr = todayStr)
                val firstScript = pb.scripts.firstOrNull()?.text ?: pb.recallAnswer
                val card = LearnedItem(
                    id = DateTimeUtils.nextUniqueId("lrn_pb", nowMs),
                    title = pb.title,
                    pillarId = "learn",
                    category = pb.categoryLabel,
                    domain = "learning",
                    takeaway = firstScript,
                    keyTakeaway = pb.recallAnswer,
                    sourceTitle = "Real-Life Playbook",
                    sourceType = "english_playbook",
                    tags = listOf("Playbook", pb.categoryLabel),
                    recallPrompt = pb.recallPrompt,
                    recallAnswer = pb.recallAnswer,
                    repetitions = 1,
                    easeFactor = sm2.easeFactor,
                    intervalDays = sm2.intervalDays,
                    nextReviewDate = sm2.nextReviewDate,
                    masteryLevel = sm2.masteryLevel,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                current = current.copy(learnedItems = listOf(card) + current.learnedItems.orEmpty())
                triggered += "Memory Cards"
            }
        }
        return CascadeMutationResult(
            nextState = current,
            summaryToast = "Practised '${pb.title}' script",
            triggeredLinks = triggered
        )
    }

    fun computeNextRecommendation(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): EnglishRecommendation {
        val studio = sanitizeState(state.englishPracticeStudio)
        val lowEnergy = state.lowEnergyMode || state.mvdModeEnabled == true
        val dueReviews = getDueReviewItems(studio, todayStr)
        val competencies = computeDimensionCompetencies(studio)
        val weakDims = competencies.filter { it.isWeakArea }

        // 1. Due review items take priority (evidence-backed forgetting risk)
        if (dueReviews.isNotEmpty()) {
            val top = dueReviews.first()
            return EnglishRecommendation(
                id = "rec_rev_${top.id}",
                kind = if (lowEnergy) "low_energy" else "due_review",
                title = "Review: ${top.title}",
                subtitle = top.promptText,
                reason = "${dueReviews.size} item${if (dueReviews.size == 1) "" else "s"} due for spaced retention from your past practice.",
                actionLabel = if (lowEnergy) "Quick 2m Review" else "Review Now",
                targetMode = "review",
                targetReviewId = top.id,
                targetLessonId = top.sourceId.takeIf { EnglishFlagshipCurriculumCatalog.lessonById(it) != null },
                estimatedMinutes = if (lowEnergy) 2 else 4,
                isLowEnergyAdapted = lowEnergy
            )
        }

        // 2. Weak dimension detected through actual mistakes or low speaking checks
        if (weakDims.isNotEmpty()) {
            val weakest = weakDims.first()
            val candidateLesson = EnglishFlagshipCurriculumCatalog.orderedLessons()
                .firstOrNull { it.dimensionId == weakest.dimension.id && studio.lessonProgressById[it.id]?.completed != true }
                ?: EnglishFlagshipCurriculumCatalog.orderedLessons().firstOrNull { it.dimensionId == weakest.dimension.id }
            if (candidateLesson != null) {
                return EnglishRecommendation(
                    id = "rec_weak_${weakest.dimension.id}",
                    kind = "weak_area",
                    title = "Strengthen ${weakest.dimension.shortTitle}: ${candidateLesson.title}",
                    subtitle = if (lowEnergy) candidateLesson.lowEnergyTip else candidateLesson.objective,
                    reason = "Evidence (${weakest.evidenceSummary}) highlights this area for reinforcement.",
                    actionLabel = if (lowEnergy) "2m Speaking Rep" else "Practice Focus Area",
                    targetMode = if (lowEnergy) "speaking" else "lesson",
                    targetLessonId = candidateLesson.id,
                    estimatedMinutes = if (lowEnergy) 2 else candidateLesson.estimatedMinutes,
                    isLowEnergyAdapted = lowEnergy
                )
            }
        }

        // 3. Active unfinished lesson or next incomplete sequential lesson
        val activeLesson = EnglishFlagshipCurriculumCatalog.lessonById(studio.activeLessonId)
        val ordered = EnglishFlagshipCurriculumCatalog.orderedLessons()
        val nextUncompleted = activeLesson?.takeIf { studio.lessonProgressById[it.id]?.completed != true }
            ?: ordered.firstOrNull { studio.lessonProgressById[it.id]?.completed != true }

        if (nextUncompleted != null) {
            val hasStarted = (studio.lessonProgressById[nextUncompleted.id]?.attemptsCount ?: 0) > 0
            val noDataYet = studio.lessonProgressById.isEmpty() && studio.speakingHistory.isEmpty()
            return EnglishRecommendation(
                id = "rec_les_${nextUncompleted.id}",
                kind = when {
                    lowEnergy -> "low_energy"
                    noDataYet -> "baseline_start"
                    else -> "continue_lesson"
                },
                title = if (hasStarted) "Resume: ${nextUncompleted.title}" else "Next Lesson: ${nextUncompleted.title}",
                subtitle = if (lowEnergy) nextUncompleted.lowEnergyTip else nextUncompleted.objective,
                reason = when {
                    lowEnergy -> "Low-Energy mode active — gentle 2-minute spoken rep keeps your rhythm steady."
                    noDataYet -> "Not enough practice evidence yet — start here or set your baseline level anytime."
                    hasStarted -> "Pick up right where you paused in ${EnglishFlagshipCurriculumCatalog.LEVELS.firstOrNull { it.id == nextUncompleted.levelId }?.title ?: "your path"}."
                    else -> "Next structured step along your Everyday English Speaking path."
                },
                actionLabel = if (lowEnergy) "2m Gentle Rep" else if (hasStarted) "Resume Lesson" else "Start Lesson",
                targetMode = if (lowEnergy) "speaking" else "lesson",
                targetLessonId = nextUncompleted.id,
                estimatedMinutes = if (lowEnergy) 2 else nextUncompleted.estimatedMinutes,
                isLowEnergyAdapted = lowEnergy
            )
        }

        // 4. Uncompleted conversation scenarios once main path completes
        val nextScenario = EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS
            .firstOrNull { (studio.scenarioProgressById[it.id]?.completedCount ?: 0) == 0 }
            ?: EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS.first()

        return EnglishRecommendation(
            id = "rec_sc_${nextScenario.id}",
            kind = "scenario",
            title = "Roleplay: ${nextScenario.title}",
            subtitle = nextScenario.contextSummary,
            reason = "All guided lessons completed — sharpen real-time reflexes inside interactive scenarios.",
            actionLabel = "Open Roleplay",
            targetMode = "scenarios",
            targetScenarioId = nextScenario.id,
            estimatedMinutes = if (lowEnergy) 3 else 6,
            isLowEnergyAdapted = lowEnergy
        )
    }

    fun computeStudioSummary(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): EnglishStudioSummarySnapshot {
        val studio = sanitizeState(state.englishPracticeStudio)
        val ordered = EnglishFlagshipCurriculumCatalog.orderedLessons()
        val completedCount = ordered.count { studio.lessonProgressById[it.id]?.completed == true }
        val totalCount = ordered.size
        val pct = if (totalCount == 0) 0 else ((completedCount.toDouble() / totalCount.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)

        val levelSnaps = EnglishFlagshipCurriculumCatalog.LEVELS.map { lvl ->
            computeLevelProgress(studio, lvl)
        }
        val competencies = computeDimensionCompetencies(studio)
        val weakDims = competencies.filter { it.isWeakArea }
        val dueReviews = getDueReviewItems(studio, todayStr)
        val totalSpeakingSecs = studio.speakingHistory.sumOf { it.durationSeconds.coerceAtLeast(0) }
        val completedScenarios = EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS.count {
            (studio.scenarioProgressById[it.id]?.completedCount ?: 0) > 0
        }
        val rec = computeNextRecommendation(state, todayStr)
        val resumeLesson = rec.targetLessonId
            ?: studio.activeLessonId
            ?: ordered.first().id
        val resumeLevel = EnglishFlagshipCurriculumCatalog.lessonById(resumeLesson)?.levelId ?: studio.selectedLevelId

        return EnglishStudioSummarySnapshot(
            completedLessonsCount = completedCount,
            totalLessonsCount = totalCount,
            overallProgressPercent = pct,
            speakingSessionsCount = studio.speakingHistory.size,
            totalSpeakingMinutes = (totalSpeakingSecs + 30) / 60,
            completedScenariosCount = completedScenarios,
            totalScenariosCount = EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS.size,
            realWorldApplicationsCount = studio.realWorldApplications.size,
            dueReviewCount = dueReviews.size,
            unresolvedMistakesCount = studio.reviewQueue.count { !it.resolved },
            completedPlaybooksCount = studio.completedPlaybookIds.size,
            streakDays = studio.streakDays,
            resumeLevelId = resumeLevel,
            resumeLessonId = resumeLesson,
            levelSnapshots = levelSnaps,
            dimensionCompetencies = competencies,
            weakDimensions = weakDims,
            primaryRecommendation = rec
        )
    }

    fun schedulePracticeTimeBlock(
        state: AppState,
        lessonId: String? = null,
        durationMinutes: Int? = null,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): CascadeMutationResult {
        val studio = sanitizeState(state.englishPracticeStudio)
        val lesson = EnglishFlagshipCurriculumCatalog.lessonById(lessonId ?: studio.activeLessonId)
        val dur = (durationMinutes ?: lesson?.estimatedMinutes ?: 15).coerceIn(5, 90)
        val title = if (lesson != null) "English Studio: ${lesson.title}" else "Everyday English Speaking Practice"

        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(state)
        val (slotTime, bandLabel) = TimeBlockingEngine.autoSlotBestSkyWindow(
            tasks = tbState.tasks,
            dateStr = todayStr,
            durationMinutes = dur,
            category = "learning",
            config = state.circadianConfig
        )
        val block = TimeBlockTask(
            id = DateTimeUtils.nextUniqueId("tb_eng", nowMs),
            title = title,
            category = "learning",
            estimatedDurationMinutes = dur,
            actualDurationMinutes = dur,
            scheduledTime = slotTime,
            plannedEndTime = DateTimeUtils.calculateEndTime(slotTime, dur),
            date = todayStr,
            inTimeline = true,
            linkedEntityType = "english_studio",
            linkedEntityId = lesson?.id ?: "studio",
            notes = lesson?.objective ?: "Guided English speaking & conversation session"
        )
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(
            tbState = tbState.copy(tasks = tbState.tasks + block),
            currentAppState = state,
            nowMs = nowMs
        )
        return CascadeMutationResult(
            nextState = synced,
            summaryToast = "Scheduled '$title' today at $slotTime ($bandLabel)",
            triggeredLinks = listOf("Time Blocking ($slotTime)")
        )
    }

    fun validateStateInvariants(studio: EnglishPracticeStudioState): List<String> {
        val errors = mutableListOf<String>()
        if (studio.streakDays < 0) errors += "streakDays is negative"
        if (studio.speakingHistory.size > MAX_SPEAKING_HISTORY) errors += "speakingHistory exceeds max bound"
        if (studio.reviewQueue.size > MAX_REVIEW_QUEUE) errors += "reviewQueue exceeds max bound"
        if (studio.realWorldApplications.size > MAX_REAL_WORLD_APPLICATIONS) errors += "realWorldApplications exceeds max bound"
        studio.reviewQueue.forEach { entry ->
            if (!entry.easeFactor.isFinite() || entry.easeFactor < 1.3) {
                errors += "Invalid easeFactor on ${entry.id}"
            }
            if (entry.intervalDays < 1) errors += "Invalid intervalDays on ${entry.id}"
            if (entry.dueDateStr.isNotBlank() && !isValidIsoDate(entry.dueDateStr)) {
                errors += "Malformed dueDateStr on ${entry.id}"
            }
        }
        studio.lessonProgressById.forEach { (id, prog) ->
            if (prog.attemptsCount < 0) errors += "Negative attemptsCount on $id"
            if (prog.confidenceRating != null && prog.confidenceRating !in 1..5) {
                errors += "Out-of-range confidenceRating on $id"
            }
        }
        return errors
    }

    private fun updateStreakDates(
        studio: EnglishPracticeStudioState,
        todayStr: String
    ): EnglishPracticeStudioState {
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        val prevDate = studio.lastPracticedDate
        val nextStreak = when {
            prevDate == safeToday -> max(1, studio.streakDays)
            prevDate != null &&
                isValidIsoDate(prevDate) &&
                DateTimeUtils.daysBetween(prevDate, safeToday) in 0..1 ->
                studio.streakDays + 1
            else -> 1
        }
        return studio.copy(
            lastPracticedDate = safeToday,
            streakDays = nextStreak
        )
    }
}
