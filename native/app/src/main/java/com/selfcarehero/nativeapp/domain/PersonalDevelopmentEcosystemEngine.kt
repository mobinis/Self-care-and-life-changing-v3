package com.selfcarehero.nativeapp.domain

import kotlin.math.max

data class LearningCompetencySnapshot(
    val competency: LearningCompetencySpec,
    val evidenceStage: String, // "Not enough evidence yet" | "Explored" | "Practised" | "Applied" | "Consistent"
    val lessonsExplored: Int,
    val lessonsCompleted: Int,
    val exercisesAttempted: Int,
    val exercisesPassed: Int,
    val scenarioMovesStrong: Int,
    val appliedCount: Int,
    val recallPassedCount: Int,
    val isWeakArea: Boolean,
    val evidenceSummary: String,
    val contentCompleted: Boolean = false,
    val skillPracticed: Boolean = false,
    val skillDemonstratedInExercises: Boolean = false,
    val skillRepeatedlyDemonstrated: Boolean = false,
    val realWorldApplicationObserved: Boolean = false,
    val confidenceNote: String = "Not enough evidence yet."
)

data class LearningDomainProgressSnapshot(
    val domain: LearningDomainSpec,
    val pathway: LearningPathwaySpec,
    val completedLessons: Int,
    val totalLessons: Int,
    val progressPercent: Int,
    val completedScenarios: Int,
    val totalScenarios: Int,
    val appliedCount: Int,
    val dueReviewCount: Int,
    val nextLesson: LearningLessonSpec?,
    val isPreferred: Boolean,
    val englishStudioBridgeNote: String? = null,
    val competencies: List<LearningCompetencySnapshot> = emptyList(),
    val mandatoryCompleted: Int = completedLessons,
    val mandatoryTotal: Int = totalLessons,
    val optionalCompleted: Int = 0,
    val optionalTotal: Int = 0,
    val crossDomainLinks: List<LearningCrossDomainLink> = emptyList()
)

data class LearningRecommendation(
    val id: String,
    val kind: String, // "journal_bridge" | "due_review" | "weak_area" | "continue_lesson" | "scenario" | "low_energy" | "explore_domain"
    val title: String,
    val subtitle: String,
    val reason: String,
    val actionLabel: String,
    val targetDomainId: String,
    val targetMode: String,
    val targetLessonId: String? = null,
    val targetScenarioId: String? = null,
    val targetReviewId: String? = null,
    val targetEnglishScenarioId: String? = null,
    val estimatedMinutes: Int = 7,
    val isLowEnergyAdapted: Boolean = false
)

data class LearningJournalBridgeSuggestion(
    val id: String,
    val matchedLabel: String,
    val title: String,
    val reason: String,
    val domainId: String,
    val lessonId: String?,
    val scenarioId: String?,
    val englishStudioScenarioId: String? = null,
    val estimatedMinutes: Int = 3
)

data class LearningExerciseOutcome(
    val nextEcosystem: LearningEcosystemState,
    val accepted: Boolean,
    val isCorrect: Boolean,
    val isNonGradedReflection: Boolean = false,
    val headline: String,
    val detail: String,
    val addedReviewItem: Boolean = false,
    val structuredFeedback: LearningStructuredFeedback = LearningStructuredFeedback(),
    val duplicateIgnored: Boolean = false
)

data class LearningScenarioOutcome(
    val nextEcosystem: LearningEcosystemState,
    val accepted: Boolean,
    val isStrongOrValidAlternative: Boolean,
    val usedValidAlternative: Boolean,
    val scenarioCompletedNow: Boolean,
    val headline: String,
    val detail: String,
    val addedReviewItem: Boolean = false
)

data class LearningEcosystemSummarySnapshot(
    val completedLessonsCount: Int,
    val totalLessonsCount: Int,
    val overallProgressPercent: Int,
    val completedScenariosCount: Int,
    val totalScenariosCount: Int,
    val totalAppliedChallenges: Int,
    val dueReviewCountTotal: Int,
    val cappedDueReviewCount: Int,
    val dailyReviewCap: Int,
    val streakDays: Int,
    val englishStudioCompletedLessons: Int,
    val englishStudioTotalLessons: Int,
    val domainSnapshots: List<LearningDomainProgressSnapshot>,
    val weakCompetencies: List<LearningCompetencySnapshot>,
    val journalSuggestions: List<LearningJournalBridgeSuggestion>,
    val primaryRecommendation: LearningRecommendation,
    val secondaryRecommendations: List<LearningRecommendation>,
    val dismissedRecommendationsCount: Int = 0
)

data class LearningCascadeResult(
    val accepted: Boolean,
    val summaryToast: String,
    val nextState: AppState,
    val triggeredLinks: List<String> = emptyList(),
    val xpDelta: Int = 0,
    val coinsDelta: Int = 0,
    val duplicateIgnored: Boolean = false
)

/**
 * Shared pure domain engine for Cairn's Phase 5 Personal Development Learning Ecosystem.
 *
 * Reuses existing single-source-of-truth helpers:
 * - [EnglishPracticeStudioEngine.normalizeForMatch] for text normalization
 * - [SpacedRepetitionEngine.calculateSM2] for SM-2 scheduling
 * - [GamificationAndRewardEngine] for subtle daily-capped rewards
 * - [TimeBlockingEngine] for optional practice scheduling
 * - [DateTimeUtils] for date arithmetic
 *
 * Guarantees:
 * - Real-evidence progression: opening a lesson NEVER marks a competency Practised/Applied/Consistent.
 * - Privacy boundary: privateReflectionNote is NEVER scored, analyzed, or leaked into recommendations.
 * - Non-clinical safety: Journal->Practice suggestions are gentle, opt-in, dismissible, and never diagnose.
 * - Phase 4 English Studio progress is read read-only for Domain C without conflating language fluency
 *   with general interpersonal competence.
 */
object PersonalDevelopmentEcosystemEngine {

    const val MAX_APPLIED_CHALLENGES = 300
    const val MAX_REVIEW_QUEUE = 300
    const val MAX_PROCESSED_KEYS = 200
    const val MAX_DAILY_REVIEW_CAP = 10
    const val MIN_REFLECTION_CHARS = 3

    private val ISO_DATE_REGEX = Regex("""^\d{4}-\d{2}-\d{2}$""")
    private val VALID_MODES = setOf("domains", "path", "lesson", "scenarios", "review")

    private fun isValidIsoDate(dateStr: String?): Boolean =
        !dateStr.isNullOrBlank() && ISO_DATE_REGEX.matches(dateStr.trim())

    private fun matchesSignalWordBoundary(normalizedText: String, signal: String): Boolean {
        val normSig = EnglishPracticeStudioEngine.normalizeForMatch(signal)
        if (normSig.isBlank()) return false
        return Regex("""(?:^|\s)${Regex.escape(normSig)}(?:\s|$)""").containsMatchIn(normalizedText)
    }

    /** Plain human-friendly SM-2 labels aligned with LEARNING_ENGINE_SPECIFICATION.md. */
    fun sm2RatingLabel(grade: Int): String = when {
        grade <= 1 -> "Blanked"
        grade == 2 -> "Fuzzy"
        grade == 3 || grade == 4 -> "Got It"
        else -> "Effortless"
    }

    fun sanitizeState(state: LearningEcosystemState?): LearningEcosystemState {
        val base = state ?: LearningEcosystemState()
        val firstDomain = PersonalDevelopmentCurriculumCatalog.DOMAINS.first()
        val validDomain = PersonalDevelopmentCurriculumCatalog.domainById(base.activeDomainId) ?: firstDomain
        val validPathway = PersonalDevelopmentCurriculumCatalog.pathwayForDomain(validDomain.id)
            ?: PersonalDevelopmentCurriculumCatalog.PATHWAYS.first()
        val validLesson = base.activeLessonId
            ?.takeIf { PersonalDevelopmentCurriculumCatalog.lessonById(it) != null }
            ?: PersonalDevelopmentCurriculumCatalog.lessonsForDomain(validDomain.id).firstOrNull()?.id
            ?: PersonalDevelopmentCurriculumCatalog.orderedLessons().first().id
        val validScenario = base.activeScenarioId
            ?.takeIf { PersonalDevelopmentCurriculumCatalog.scenarioById(it) != null }
            ?: PersonalDevelopmentCurriculumCatalog.scenariosForDomain(validDomain.id).firstOrNull()?.id
            ?: PersonalDevelopmentCurriculumCatalog.SCENARIOS.first().id
        val validMode = base.activeStudioMode.takeIf { it in VALID_MODES } ?: "domains"
        val validPreferred = base.preferredDomainIds
            .filter { PersonalDevelopmentCurriculumCatalog.domainById(it) != null }
            .distinct()

        val sanitizedLessons = base.lessonProgressById
            .filterKeys { PersonalDevelopmentCurriculumCatalog.lessonById(it) != null }
            .mapValues { (key, prog) ->
                val spec = PersonalDevelopmentCurriculumCatalog.lessonById(key)
                prog.copy(
                    lessonId = prog.lessonId.ifBlank { key },
                    attemptsCount = prog.attemptsCount.coerceAtLeast(0),
                    appliedCount = prog.appliedCount.coerceAtLeast(0),
                    confidenceRating = prog.confidenceRating?.coerceIn(1, 5),
                    completedDateStr = prog.completedDateStr?.takeIf { isValidIsoDate(it) },
                    completedContentVersion = prog.completedContentVersion?.coerceAtLeast(1)
                        ?: if (prog.completed) prog.contentVersion.coerceAtLeast(1) else null,
                    archivedCompletionHistory = prog.archivedCompletionHistory
                        .filter { it.contentVersion >= 1 }
                        .takeLast(PersonalDevelopmentAssessmentEngine.MAX_ARCHIVED_COMPLETIONS_PER_LESSON),
                    assessmentHistory = prog.assessmentHistory
                        .filter { it.id.isNotBlank() && it.exerciseId.isNotBlank() }
                        .takeLast(PersonalDevelopmentAssessmentEngine.MAX_ATTEMPT_HISTORY_PER_LESSON),
                    contentVersion = max(1, prog.contentVersion.coerceAtLeast(spec?.contentVersion ?: 1))
                )
            }

        val sanitizedScenarios = base.scenarioProgressById
            .filterKeys { PersonalDevelopmentCurriculumCatalog.scenarioById(it) != null }
            .mapValues { (key, prog) ->
                val spec = PersonalDevelopmentCurriculumCatalog.scenarioById(key)
                val validTurn = prog.currentTurnId?.takeIf { tid -> spec?.turns?.any { it.id == tid } == true }
                    ?: spec?.turns?.firstOrNull()?.id
                prog.copy(
                    scenarioId = prog.scenarioId.ifBlank { key },
                    currentTurnId = validTurn,
                    strongMovesCount = prog.strongMovesCount.coerceAtLeast(0),
                    alternativeMovesCount = prog.alternativeMovesCount.coerceAtLeast(0),
                    totalMovesCount = prog.totalMovesCount.coerceAtLeast(0),
                    completedDateStr = prog.completedDateStr?.takeIf { isValidIsoDate(it) }
                )
            }

        val sanitizedApplied = base.appliedChallenges
            .filter { it.id.isNotBlank() && it.outcomeNote.isNotBlank() }
            .map {
                it.copy(
                    confidenceRating = it.confidenceRating.coerceIn(1, 5),
                    dateStr = if (isValidIsoDate(it.dateStr)) it.dateStr else DateTimeUtils.todayStr()
                )
            }
            .takeLast(MAX_APPLIED_CHALLENGES)

        val sanitizedReview = base.reviewQueue
            .filter { it.id.isNotBlank() }
            .map { item ->
                item.copy(
                    repetitions = item.repetitions.coerceAtLeast(0),
                    intervalDays = item.intervalDays.coerceIn(1, 3650),
                    easeFactor = if (!item.easeFactor.isFinite() || item.easeFactor < 1.3) 2.5 else item.easeFactor.coerceIn(1.3, 5.0),
                    dueDateStr = if (isValidIsoDate(item.dueDateStr)) item.dueDateStr else DateTimeUtils.todayStr(),
                    lastReviewedDateStr = item.lastReviewedDateStr?.takeIf { isValidIsoDate(it) }
                )
            }
            .takeLast(MAX_REVIEW_QUEUE)

        return base.copy(
            schemaVersion = max(1, base.schemaVersion),
            activeDomainId = validDomain.id,
            activePathwayId = validPathway.id,
            activeLessonId = validLesson,
            activeScenarioId = validScenario,
            activeStudioMode = validMode,
            preferredDomainIds = validPreferred,
            dismissedJournalSuggestionIds = base.dismissedJournalSuggestionIds.distinct().takeLast(64),
            dismissedRecommendationIds = base.dismissedRecommendationIds.filter { it.isNotBlank() }.distinct().takeLast(64),
            lastContentVersionSeen = max(1, base.lastContentVersionSeen),
            dailyReviewCap = base.dailyReviewCap.coerceIn(0, MAX_DAILY_REVIEW_CAP),
            lessonProgressById = sanitizedLessons,
            scenarioProgressById = sanitizedScenarios,
            appliedChallenges = sanitizedApplied,
            reviewQueue = sanitizedReview,
            processedSubmissionKeys = base.processedSubmissionKeys.filter { it.isNotBlank() }.distinct().takeLast(MAX_PROCESSED_KEYS),
            lastPracticedDate = base.lastPracticedDate?.takeIf { isValidIsoDate(it) },
            streakDays = base.streakDays.coerceAtLeast(0)
        )
    }

    fun validateStateInvariants(eco: LearningEcosystemState): List<String> {
        val errors = mutableListOf<String>()
        if (eco.streakDays < 0) errors += "streakDays is negative"
        if (eco.dailyReviewCap !in 0..MAX_DAILY_REVIEW_CAP) errors += "dailyReviewCap out of bounds"
        if (eco.appliedChallenges.size > MAX_APPLIED_CHALLENGES) errors += "appliedChallenges exceeds max bound"
        if (eco.reviewQueue.size > MAX_REVIEW_QUEUE) errors += "reviewQueue exceeds max bound"
        if (eco.processedSubmissionKeys.size > MAX_PROCESSED_KEYS) errors += "processedSubmissionKeys exceeds max bound"
        if (PersonalDevelopmentCurriculumCatalog.domainById(eco.activeDomainId) == null) {
            errors += "activeDomainId unknown: ${eco.activeDomainId}"
        }
        eco.reviewQueue.forEach { item ->
            if (!item.easeFactor.isFinite() || item.easeFactor < 1.3) {
                errors += "Invalid easeFactor on ${item.id}"
            }
            if (item.intervalDays < 1) errors += "Invalid intervalDays on ${item.id}"
            if (item.dueDateStr.isNotBlank() && !isValidIsoDate(item.dueDateStr)) {
                errors += "Malformed dueDateStr on ${item.id}"
            }
        }
        eco.lessonProgressById.forEach { (id, prog) ->
            if (prog.attemptsCount < 0) errors += "Negative attemptsCount on $id"
            if (prog.appliedCount < 0) errors += "Negative appliedCount on $id"
            if (prog.confidenceRating != null && prog.confidenceRating !in 1..5) {
                errors += "Out-of-range confidenceRating on $id"
            }
            if (prog.assessmentHistory.size > PersonalDevelopmentAssessmentEngine.MAX_ATTEMPT_HISTORY_PER_LESSON) {
                errors += "assessmentHistory exceeds max bound on $id"
            }
            if (prog.archivedCompletionHistory.size > PersonalDevelopmentAssessmentEngine.MAX_ARCHIVED_COMPLETIONS_PER_LESSON) {
                errors += "archivedCompletionHistory exceeds max bound on $id"
            }
        }
        return errors
    }

    fun arePrerequisitesMet(eco: LearningEcosystemState, lessonId: String): Boolean {
        val lesson = PersonalDevelopmentCurriculumCatalog.lessonById(lessonId) ?: return false
        return lesson.prerequisiteLessonIds.all { prereqId ->
            eco.lessonProgressById[prereqId]?.completed == true
        }
    }

    fun hasMinimumEvidenceToCompleteLesson(eco: LearningEcosystemState, lessonId: String): Boolean {
        val lesson = PersonalDevelopmentCurriculumCatalog.lessonById(lessonId) ?: return false
        val prog = eco.lessonProgressById[lessonId] ?: return false
        if (prog.completed) return true
        val submittedAny = prog.exerciseSubmitted.values.any { it }
        val hasApplied = prog.appliedCount > 0 || eco.appliedChallenges.any { it.lessonId == lessonId }
        val linkedScenarioDone = PersonalDevelopmentCurriculumCatalog.SCENARIOS.any { sc ->
            lessonId in sc.linkedLessonIds && eco.scenarioProgressById[sc.id]?.completed == true
        }
        return submittedAny || hasApplied || linkedScenarioDone || lesson.exercises.isEmpty()
    }

    fun markLessonExplored(eco: LearningEcosystemState, lessonId: String, nowMs: Long = System.currentTimeMillis()): LearningEcosystemState {
        val clean = sanitizeState(eco)
        val lesson = PersonalDevelopmentCurriculumCatalog.lessonById(lessonId) ?: return clean
        val existing = clean.lessonProgressById[lessonId]
            ?: LearningLessonProgress(lessonId = lessonId, contentVersion = lesson.contentVersion)
        // Preserve completedContentVersion so learners keep historical proof when lesson content updates.
        val updated = existing.copy(
            explored = true,
            lastTouchedAtMs = nowMs,
            completedContentVersion = existing.completedContentVersion
                ?: if (existing.completed) existing.contentVersion else null,
            contentVersion = max(existing.contentVersion, lesson.contentVersion)
        )
        return clean.copy(
            activeDomainId = lesson.domainId,
            activePathwayId = lesson.pathwayId,
            activeLessonId = lesson.id,
            lessonProgressById = clean.lessonProgressById + (lessonId to updated)
        )
    }

    fun evaluateExerciseSubmission(
        eco: LearningEcosystemState,
        lessonId: String,
        exerciseId: String,
        submittedInput: String,
        clientSubmissionId: String = "",
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearningExerciseOutcome {
        val clean = sanitizeState(eco)
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        val lesson = PersonalDevelopmentCurriculumCatalog.lessonById(lessonId)
            ?: return LearningExerciseOutcome(clean, false, false, false, "Lesson not found", "Could not locate that lesson.")
        val exercise = lesson.exercises.firstOrNull { it.id == exerciseId }
            ?: return LearningExerciseOutcome(clean, false, false, false, "Exercise not found", "Could not locate that exercise.")

        val trimmed = submittedInput.trim()
        if (trimmed.isBlank()) {
            return LearningExerciseOutcome(
                nextEcosystem = clean,
                accepted = false,
                isCorrect = false,
                isNonGradedReflection = exercise.isNonGradedReflection,
                headline = "Add a response first",
                detail = "Choose an option or write a brief thought before submitting."
            )
        }

        if (clientSubmissionId.isNotBlank() && clientSubmissionId in clean.processedSubmissionKeys) {
            return LearningExerciseOutcome(
                nextEcosystem = clean,
                accepted = false,
                isCorrect = clean.lessonProgressById[lessonId]?.exerciseCorrect?.get(exerciseId) == true,
                isNonGradedReflection = exercise.isNonGradedReflection,
                headline = "Already recorded",
                detail = "Duplicate submission ignored safely.",
                duplicateIgnored = true
            )
        }

        val existing = clean.lessonProgressById[lessonId]
            ?: LearningLessonProgress(lessonId = lessonId, contentVersion = lesson.contentVersion)

        val eval = PersonalDevelopmentAssessmentEngine.evaluate(exercise, trimmed)
        if (!eval.accepted) {
            return LearningExerciseOutcome(
                nextEcosystem = clean,
                accepted = false,
                isCorrect = false,
                isNonGradedReflection = eval.isNonGradedReflection,
                headline = eval.headline,
                detail = eval.detail,
                structuredFeedback = eval.structuredFeedback
            )
        }

        val nextHistory = PersonalDevelopmentAssessmentEngine.appendAttemptHistory(
            existing = existing.assessmentHistory,
            exercise = exercise,
            result = eval,
            contentVersion = lesson.contentVersion,
            todayStr = safeToday,
            nowMs = nowMs
        )

        val nextKeys = if (clientSubmissionId.isNotBlank()) {
            (clean.processedSubmissionKeys + clientSubmissionId).distinct().takeLast(MAX_PROCESSED_KEYS)
        } else {
            clean.processedSubmissionKeys
        }

        // Private personal reflection exercises are never graded or converted into mastery claims
        if (eval.isNonGradedReflection) {
            val updatedProg = existing.copy(
                explored = true,
                attemptsCount = existing.attemptsCount + 1,
                exerciseSubmitted = existing.exerciseSubmitted + (exerciseId to true),
                // Privacy boundary: reflections are intentionally stored privately and NEVER marked "correct/incorrect" score.
                privateReflectionNote = trimmed.take(600),
                assessmentHistory = nextHistory,
                lastTouchedAtMs = nowMs
            )
            return LearningExerciseOutcome(
                nextEcosystem = updateStreakDates(
                    clean.copy(
                        lessonProgressById = clean.lessonProgressById + (lessonId to updatedProg),
                        processedSubmissionKeys = nextKeys
                    ),
                    safeToday
                ),
                accepted = true,
                isCorrect = true,
                isNonGradedReflection = true,
                headline = eval.headline,
                detail = eval.detail,
                structuredFeedback = eval.structuredFeedback
            )
        }

        val updatedProg = existing.copy(
            explored = true,
            attemptsCount = existing.attemptsCount + 1,
            exerciseSubmitted = existing.exerciseSubmitted + (exerciseId to true),
            exerciseCorrect = existing.exerciseCorrect + (exerciseId to eval.isCorrect),
            exerciseSelectedText = existing.exerciseSelectedText + (exerciseId to eval.selectedDisplay),
            assessmentHistory = nextHistory,
            lastTouchedAtMs = nowMs
        )

        var addedReview = false
        var nextQueue = clean.reviewQueue
        if (eval.shouldQueueReview && lesson.recallQuestion.isNotBlank()) {
            val reviewId = "pdr_miss_${exercise.id}"
            if (nextQueue.none { it.id == reviewId && !it.resolved }) {
                val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 1), fromDateStr = safeToday)
                nextQueue = (nextQueue + LearningReviewItem(
                    id = reviewId,
                    domainId = lesson.domainId,
                    lessonId = lesson.id,
                    competencyId = lesson.competencyIds.firstOrNull().orEmpty(),
                    title = "${lesson.title} — Check",
                    prompt = exercise.prompt,
                    answer = exercise.explanation.ifBlank { lesson.recallAnswer },
                    sourceKind = "exercise_miss",
                    repetitions = sm2.repetitions,
                    easeFactor = sm2.easeFactor,
                    intervalDays = sm2.intervalDays,
                    dueDateStr = safeToday
                )).takeLast(MAX_REVIEW_QUEUE)
                addedReview = true
            }
        }

        val detail = if (!eval.isCorrect && addedReview) {
            "${eval.detail} Added to your Review queue so you can retry gently."
        } else {
            eval.detail
        }

        return LearningExerciseOutcome(
            nextEcosystem = updateStreakDates(
                clean.copy(
                    lessonProgressById = clean.lessonProgressById + (lessonId to updatedProg),
                    reviewQueue = nextQueue,
                    processedSubmissionKeys = nextKeys
                ),
                safeToday
            ),
            accepted = true,
            isCorrect = eval.isCorrect,
            isNonGradedReflection = false,
            headline = eval.headline,
            detail = detail,
            addedReviewItem = addedReview,
            structuredFeedback = eval.structuredFeedback
        )
    }

    fun retryExerciseWithoutLosingHistory(
        eco: LearningEcosystemState,
        lessonId: String,
        exerciseId: String
    ): LearningEcosystemState {
        val clean = sanitizeState(eco)
        val existing = clean.lessonProgressById[lessonId] ?: return clean
        val updated = existing.copy(
            exerciseSubmitted = existing.exerciseSubmitted - exerciseId,
            exerciseSelectedText = existing.exerciseSelectedText - exerciseId
        )
        return clean.copy(lessonProgressById = clean.lessonProgressById + (lessonId to updated))
    }

    fun completeLessonCascade(
        state: AppState,
        lessonId: String,
        confidenceRating: Int? = null,
        lowEnergyAdapted: Boolean = false,
        saveToRecallCard: Boolean = true,
        clientSubmissionId: String = "",
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearningCascadeResult {
        val eco = sanitizeState(state.learningEcosystem)
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        val lesson = PersonalDevelopmentCurriculumCatalog.lessonById(lessonId)
            ?: return LearningCascadeResult(false, "Lesson not found.", state)

        if (clientSubmissionId.isNotBlank() && clientSubmissionId in eco.processedSubmissionKeys) {
            return LearningCascadeResult(false, "Lesson completion already recorded.", state, duplicateIgnored = true)
        }

        val existing = eco.lessonProgressById[lessonId]
            ?: LearningLessonProgress(lessonId = lessonId, contentVersion = lesson.contentVersion)
        val alreadyCompleted = existing.completed
        val hasEvidence = alreadyCompleted || lowEnergyAdapted || hasMinimumEvidenceToCompleteLesson(eco, lessonId)
        if (!hasEvidence) {
            return LearningCascadeResult(
                accepted = false,
                summaryToast = "Try at least 1 exercise in '${lesson.title}' first so progress reflects real practice.",
                nextState = state
            )
        }

        val versionPreserved = PersonalDevelopmentAssessmentEngine.preserveCompletionHistory(
            existing = existing,
            currentLessonVersion = lesson.contentVersion,
            newCompletedDateStr = safeToday,
            newLowEnergyAdapted = lowEnergyAdapted,
            nowMs = nowMs
        )
        val updatedProg = versionPreserved.copy(
            explored = true,
            confidenceRating = confidenceRating?.coerceIn(1, 5) ?: versionPreserved.confidenceRating
        )

        var nextQueue = eco.reviewQueue
        val triggeredLinks = mutableListOf<String>()
        if (lesson.recallQuestion.isNotBlank()) {
            val recallId = "pdr_lesson_${lesson.id}"
            if (nextQueue.none { it.id == recallId }) {
                val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 4), fromDateStr = safeToday)
                nextQueue = (nextQueue + LearningReviewItem(
                    id = recallId,
                    domainId = lesson.domainId,
                    lessonId = lesson.id,
                    competencyId = lesson.competencyIds.firstOrNull().orEmpty(),
                    title = lesson.title,
                    prompt = lesson.recallQuestion,
                    answer = lesson.recallAnswer,
                    sourceKind = "lesson_recall",
                    repetitions = sm2.repetitions,
                    easeFactor = sm2.easeFactor,
                    intervalDays = sm2.intervalDays,
                    dueDateStr = sm2.nextReviewDate
                )).takeLast(MAX_REVIEW_QUEUE)
                triggeredLinks += "Review Queue"
            }
        }

        val nextKeys = if (clientSubmissionId.isNotBlank()) {
            (eco.processedSubmissionKeys + clientSubmissionId).distinct().takeLast(MAX_PROCESSED_KEYS)
        } else {
            eco.processedSubmissionKeys
        }

        val nextEco = updateStreakDates(
            eco.copy(
                activeDomainId = lesson.domainId,
                activePathwayId = lesson.pathwayId,
                activeLessonId = lesson.id,
                lessonProgressById = eco.lessonProgressById + (lessonId to updatedProg),
                reviewQueue = nextQueue,
                processedSubmissionKeys = nextKeys
            ),
            safeToday
        )

        // Optional save to shared Recall Deck (LearnedItem) without duplicating existing card
        var nextLearned = state.learnedItems
        if (saveToRecallCard && lesson.recallQuestion.isNotBlank()) {
            val cardId = "pd_recall_${lesson.id}"
            val currentLearned = nextLearned.orEmpty()
            if (currentLearned.none { it.id == cardId }) {
                val sm2 = SpacedRepetitionEngine.calculateSM2(SM2ReviewInput(grade = 4), fromDateStr = safeToday)
                val domain = PersonalDevelopmentCurriculumCatalog.domainById(lesson.domainId)
                nextLearned = currentLearned + LearnedItem(
                    id = cardId,
                    title = lesson.title,
                    pillarId = "learn",
                    category = domain?.shortTitle ?: "Personal Dev",
                    domain = domain?.id,
                    takeaway = lesson.summary,
                    sourceTitle = domain?.title ?: "Learning Ecosystem",
                    sourceType = "personal_dev_studio",
                    tags = listOf("personal_dev", lesson.domainId),
                    recallPrompt = lesson.recallQuestion,
                    recallAnswer = lesson.recallAnswer,
                    repetitions = sm2.repetitions,
                    easeFactor = sm2.easeFactor,
                    intervalDays = sm2.intervalDays,
                    nextReviewDate = sm2.nextReviewDate,
                    masteryLevel = sm2.masteryLevel,
                    createdAt = nowMs,
                    updatedAt = nowMs
                )
                triggeredLinks += "Recall"
            }
        }

        var nextState = state.copy(
            learningEcosystem = nextEco,
            learnedItems = nextLearned
        )
        var xpDelta = 0
        var coinsDelta = 0
        if (!alreadyCompleted) {
            val rewardSpec = GamificationAndRewardEngine.baseRewardFor(RewardActionKind.COURSE_LESSON, lesson.estimatedMinutes)
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = nextState,
                kind = RewardActionKind.COURSE_LESSON,
                rawXp = rewardSpec.baseXp,
                rawCoins = rewardSpec.baseCoins,
                eventNodeId = lesson.id,
                idempotencyKey = clientSubmissionId.trim().takeIf { it.isNotBlank() } ?: "pd_lesson_${lesson.id}",
                todayStr = safeToday,
                nowMs = nowMs
            )
            nextState = reward.nextState
            xpDelta = reward.xpAwarded
            coinsDelta = reward.coinsAwarded
        }

        val toast = if (alreadyCompleted) {
            "Updated '${lesson.title}' notes."
        } else {
            val modeTag = if (lowEnergyAdapted) " (2-min minimum)" else ""
            "Completed '${lesson.title}'$modeTag."
        }
        return LearningCascadeResult(
            accepted = true,
            summaryToast = toast,
            nextState = nextState,
            triggeredLinks = triggeredLinks,
            xpDelta = xpDelta,
            coinsDelta = coinsDelta
        )
    }

    fun advanceScenarioTurn(
        eco: LearningEcosystemState,
        scenarioId: String,
        optionId: String,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearningScenarioOutcome {
        val clean = sanitizeState(eco)
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        val scenario = PersonalDevelopmentCurriculumCatalog.scenarioById(scenarioId)
            ?: return LearningScenarioOutcome(clean, false, false, false, false, "Scenario not found", "Could not locate scenario.")
        val current = clean.scenarioProgressById[scenarioId] ?: LearningScenarioProgress(
            scenarioId = scenarioId,
            currentTurnId = scenario.turns.firstOrNull()?.id
        )
        val activeTurnId = current.currentTurnId ?: scenario.turns.firstOrNull()?.id
        val turn = scenario.turns.firstOrNull { it.id == activeTurnId }
            ?: return LearningScenarioOutcome(clean, false, false, false, false, "Turn not found", "Reset the scenario to replay.")
        val option = turn.options.firstOrNull { it.id == optionId }
            ?: return LearningScenarioOutcome(clean, false, false, false, false, "Choose an option", "Pick one of the listed responses.")

        val isStrong = option.quality == "strong"
        val isAlt = option.isValidAlternative || option.quality == "valid_alternative"
        val completedNow = option.nextTurnId == null
        val updated = current.copy(
            currentTurnId = option.nextTurnId ?: turn.id,
            completed = current.completed || completedNow,
            strongMovesCount = current.strongMovesCount + if (isStrong) 1 else 0,
            alternativeMovesCount = current.alternativeMovesCount + if (isAlt) 1 else 0,
            totalMovesCount = current.totalMovesCount + 1,
            lastMoveFeedback = option.rationale,
            completedDateStr = if (completedNow) (current.completedDateStr ?: safeToday) else current.completedDateStr,
            lastUpdatedAtMs = nowMs
        )

        var nextQueue = clean.reviewQueue
        var addedReview = false
        if (!isStrong && !isAlt) {
            val reviewId = "pdr_sc_${scenarioId}_${turn.id}"
            if (nextQueue.none { it.id == reviewId && !it.resolved }) {
                nextQueue = (nextQueue + LearningReviewItem(
                    id = reviewId,
                    domainId = scenario.domainId,
                    lessonId = scenario.linkedLessonIds.firstOrNull().orEmpty(),
                    competencyId = scenario.competencyIds.firstOrNull().orEmpty(),
                    title = "Scenario: ${scenario.title}",
                    prompt = turn.prompt,
                    answer = turn.options.firstOrNull { it.quality == "strong" }?.responseMove ?: option.rationale,
                    sourceKind = "scenario_review",
                    dueDateStr = safeToday
                )).takeLast(MAX_REVIEW_QUEUE)
                addedReview = true
            }
        }

        val headline = when {
            isStrong -> "Strong move"
            isAlt -> "Valid alternative strategy"
            else -> "Risky / weak move — worth noting"
        }

        return LearningScenarioOutcome(
            nextEcosystem = updateStreakDates(
                clean.copy(
                    activeDomainId = scenario.domainId,
                    activeScenarioId = scenario.id,
                    scenarioProgressById = clean.scenarioProgressById + (scenarioId to updated),
                    reviewQueue = nextQueue
                ),
                safeToday
            ),
            accepted = true,
            isStrongOrValidAlternative = isStrong || isAlt,
            usedValidAlternative = isAlt,
            scenarioCompletedNow = completedNow && !current.completed,
            headline = headline,
            detail = option.rationale,
            addedReviewItem = addedReview
        )
    }

    fun resetScenario(eco: LearningEcosystemState, scenarioId: String, nowMs: Long = System.currentTimeMillis()): LearningEcosystemState {
        val clean = sanitizeState(eco)
        val scenario = PersonalDevelopmentCurriculumCatalog.scenarioById(scenarioId) ?: return clean
        val fresh = LearningScenarioProgress(
            scenarioId = scenarioId,
            currentTurnId = scenario.turns.firstOrNull()?.id,
            completed = clean.scenarioProgressById[scenarioId]?.completed == true,
            completedDateStr = clean.scenarioProgressById[scenarioId]?.completedDateStr,
            lastUpdatedAtMs = nowMs
        )
        return clean.copy(scenarioProgressById = clean.scenarioProgressById + (scenarioId to fresh))
    }

    fun logAppliedChallengeCascade(
        state: AppState,
        lessonId: String?,
        domainId: String?,
        contextLabel: String,
        outcomeNote: String,
        confidenceRating: Int = 3,
        clientSubmissionId: String = "",
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearningCascadeResult {
        val eco = sanitizeState(state.learningEcosystem)
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        val trimmedNote = outcomeNote.trim()
        if (trimmedNote.length < 4) {
            return LearningCascadeResult(false, "Write a brief note on how the real-world attempt went.", state)
        }
        if (clientSubmissionId.isNotBlank() && clientSubmissionId in eco.processedSubmissionKeys) {
            return LearningCascadeResult(false, "Real-world attempt already saved.", state, duplicateIgnored = true)
        }
        val lesson = lessonId?.let { PersonalDevelopmentCurriculumCatalog.lessonById(it) }
        val resolvedDomainId = lesson?.domainId
            ?: domainId?.takeIf { PersonalDevelopmentCurriculumCatalog.domainById(it) != null }
            ?: eco.activeDomainId
        val compId = lesson?.competencyIds?.firstOrNull()
            ?: PersonalDevelopmentCurriculumCatalog.domainById(resolvedDomainId)?.competencies?.firstOrNull()?.id.orEmpty()

        val record = LearningAppliedChallengeRecord(
            id = DateTimeUtils.nextUniqueId("pd_app", nowMs),
            domainId = resolvedDomainId,
            lessonId = lesson?.id.orEmpty(),
            competencyId = compId,
            contextLabel = contextLabel.trim().ifBlank { "Everyday life" }.take(80),
            outcomeNote = trimmedNote.take(400),
            confidenceRating = confidenceRating.coerceIn(1, 5),
            dateStr = safeToday,
            createdAtMs = nowMs
        )

        var nextLessons = eco.lessonProgressById
        if (lesson != null) {
            val prev = nextLessons[lesson.id] ?: LearningLessonProgress(lessonId = lesson.id, contentVersion = lesson.contentVersion)
            nextLessons = nextLessons + (lesson.id to prev.copy(
                explored = true,
                appliedCount = prev.appliedCount + 1,
                lastTouchedAtMs = nowMs
            ))
        }
        val nextKeys = if (clientSubmissionId.isNotBlank()) {
            (eco.processedSubmissionKeys + clientSubmissionId).distinct().takeLast(MAX_PROCESSED_KEYS)
        } else {
            eco.processedSubmissionKeys
        }
        val nextEco = updateStreakDates(
            eco.copy(
                lessonProgressById = nextLessons,
                appliedChallenges = (eco.appliedChallenges + record).takeLast(MAX_APPLIED_CHALLENGES),
                processedSubmissionKeys = nextKeys
            ),
            safeToday
        )
        return LearningCascadeResult(
            accepted = true,
            summaryToast = "Real-world attempt logged — evidence updated honestly.",
            nextState = state.copy(learningEcosystem = nextEco),
            triggeredLinks = listOf("Competency Evidence")
        )
    }

    fun reviewQueueItemCascade(
        state: AppState,
        reviewId: String,
        qualityGrade: Int,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearningCascadeResult {
        val eco = sanitizeState(state.learningEcosystem)
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        val idx = eco.reviewQueue.indexOfFirst { it.id == reviewId }
        if (idx < 0) {
            return LearningCascadeResult(false, "Review item not found.", state)
        }
        val item = eco.reviewQueue[idx]
        val clampedGrade = qualityGrade.coerceIn(0, 5)
        val sm2 = SpacedRepetitionEngine.calculateSM2(
            SM2ReviewInput(
                grade = clampedGrade,
                repetitions = item.repetitions,
                easeFactor = item.easeFactor,
                intervalDays = item.intervalDays
            ),
            fromDateStr = safeToday
        )
        val updatedItem = item.copy(
            repetitions = sm2.repetitions,
            easeFactor = sm2.easeFactor,
            intervalDays = sm2.intervalDays,
            dueDateStr = sm2.nextReviewDate,
            lastReviewedDateStr = safeToday,
            resolved = sm2.repetitions >= 3 && clampedGrade >= 3
        )
        val nextQueue = eco.reviewQueue.toMutableList().apply { set(idx, updatedItem) }
        val nextEco = updateStreakDates(eco.copy(reviewQueue = nextQueue), safeToday)
        return LearningCascadeResult(
            accepted = true,
            summaryToast = "${sm2RatingLabel(clampedGrade)} — next check in ${sm2.intervalDays}d.",
            nextState = state.copy(learningEcosystem = nextEco)
        )
    }

    fun setPreferredDomains(eco: LearningEcosystemState, preferredIds: List<String>): LearningEcosystemState {
        val clean = sanitizeState(eco)
        val filtered = preferredIds.filter { PersonalDevelopmentCurriculumCatalog.domainById(it) != null }.distinct()
        return clean.copy(preferredDomainIds = filtered)
    }

    fun togglePreferredDomain(eco: LearningEcosystemState, domainId: String): LearningEcosystemState {
        if (PersonalDevelopmentCurriculumCatalog.domainById(domainId) == null) return sanitizeState(eco)
        val clean = sanitizeState(eco)
        val next = if (domainId in clean.preferredDomainIds) {
            clean.preferredDomainIds - domainId
        } else {
            clean.preferredDomainIds + domainId
        }
        return clean.copy(preferredDomainIds = next)
    }

    fun setDailyReviewCap(eco: LearningEcosystemState, cap: Int): LearningEcosystemState =
        sanitizeState(eco).copy(dailyReviewCap = cap.coerceIn(0, MAX_DAILY_REVIEW_CAP))

    fun dismissJournalSuggestion(eco: LearningEcosystemState, suggestionId: String): LearningEcosystemState {
        if (suggestionId.isBlank()) return sanitizeState(eco)
        val clean = sanitizeState(eco)
        return clean.copy(dismissedJournalSuggestionIds = (clean.dismissedJournalSuggestionIds + suggestionId).distinct().takeLast(64))
    }

    fun dismissRecommendation(eco: LearningEcosystemState, recommendationId: String): LearningEcosystemState {
        if (recommendationId.isBlank()) return sanitizeState(eco)
        val clean = sanitizeState(eco)
        return clean.copy(dismissedRecommendationIds = (clean.dismissedRecommendationIds + recommendationId).distinct().takeLast(64))
    }

    fun restoreDismissedRecommendations(eco: LearningEcosystemState): LearningEcosystemState =
        sanitizeState(eco).copy(dismissedRecommendationIds = emptyList())

    /**
     * Gentle, local-only Journal -> Practice Loop (Phase 5 roadmap 5.2).
     * Never profiles covertly, never diagnoses clinical conditions, and always stays dismissible.
     */
    fun deriveJournalBridgeSuggestions(
        journalEntries: List<JournalEntry>,
        eco: LearningEcosystemState,
        todayStr: String = DateTimeUtils.todayStr()
    ): List<LearningJournalBridgeSuggestion> {
        if (journalEntries.isEmpty()) return emptyList()
        val recent = journalEntries
            .filter { entry ->
                !isValidIsoDate(entry.d) || DateTimeUtils.daysBetween(entry.d, todayStr) in 0..14
            }
            .sortedByDescending { it.d }
            .take(12)
        if (recent.isEmpty()) return emptyList()

        val combined = EnglishPracticeStudioEngine.normalizeForMatch(
            recent.joinToString(" ") { entry -> "${entry.t} ${entry.g.joinToString(" ")}" }
        )
        if (combined.isBlank()) return emptyList()

        val candidates = listOf(
            Triple(
                "jb_english_chat",
                listOf("english", "speaking", "awkward", "conversation", "presentation"),
                LearningJournalBridgeSuggestion(
                    id = "jb_english_chat",
                    matchedLabel = "Recent conversation note",
                    title = "Try a 3-min communication warm-up",
                    reason = "You recently mentioned conversation or speaking—a light practice rep can build calm familiarity.",
                    domainId = "dom_comm",
                    lessonId = "pd_comm_1",
                    scenarioId = "pds_comm_listen_first",
                    englishStudioScenarioId = "sc_everyday_small_talk",
                    estimatedMinutes = 3
                )
            ),
            Triple(
                "jb_boundary_pressure",
                listOf("boundary", "boundaries", "pressure", "guilt", "overcommitted", "no"),
                LearningJournalBridgeSuggestion(
                    id = "jb_boundary_pressure",
                    matchedLabel = "Recent boundary note",
                    title = "Review calm boundary phrasing",
                    reason = "An optional 4-minute refresher on declining kindly without rambling excuses.",
                    domainId = "dom_comm",
                    lessonId = "pd_comm_3",
                    scenarioId = "pds_social_pressure_defense",
                    estimatedMinutes = 4
                )
            ),
            Triple(
                "jb_procrastination",
                listOf("procrastinated", "procrastination", "stuck", "avoided", "overwhelmed"),
                LearningJournalBridgeSuggestion(
                    id = "jb_procrastination",
                    matchedLabel = "Recent friction note",
                    title = "Slice one stuck task to 2 minutes",
                    reason = "Small concrete starts often lower resistance faster than pushing harder.",
                    domainId = "dom_habits",
                    lessonId = "pd_habits_3",
                    scenarioId = "pds_habits_focus_slice",
                    estimatedMinutes = 2
                )
            ),
            Triple(
                "jb_stress_pause",
                listOf("stressed", "exhausted", "drained", "irritable", "tense", "tired"),
                LearningJournalBridgeSuggestion(
                    id = "jb_stress_pause",
                    matchedLabel = "Recent energy note",
                    title = "Take a non-clinical pause & rest check",
                    reason = "Educational reminder only: naming energy cues early helps pick rest over rumination.",
                    domainId = "dom_emotion",
                    lessonId = "pd_emo_5",
                    scenarioId = "pds_emo_pause_reply",
                    estimatedMinutes = 3
                )
            )
        )

        return candidates
            .filter { (id, keywords, _) ->
                id !in eco.dismissedJournalSuggestionIds && keywords.any { kw -> matchesSignalWordBoundary(combined, kw) }
            }
            .map { it.third }
            .take(2)
    }

    /** Computes transparent, non-fakeable evidence stage strictly from real practice & application. */
    fun computeCompetencyEvidenceStage(
        lessonsExplored: Int,
        exercisesPassed: Int,
        strongScenarioMoves: Int,
        appliedCount: Int,
        appliedDistinctWeeksSpanDays: Int,
        recallPassedCount: Int
    ): String {
        val practicedEvidence = exercisesPassed + strongScenarioMoves
        return when {
            appliedCount >= 3 && (appliedDistinctWeeksSpanDays >= 14 || recallPassedCount >= 2) -> "Consistent"
            appliedCount >= 1 -> "Applied"
            practicedEvidence >= 1 -> "Practised"
            lessonsExplored >= 1 -> "Explored"
            else -> "Not enough evidence yet"
        }
    }

    fun computeCompetencySnapshots(eco: LearningEcosystemState, domainId: String? = null): List<LearningCompetencySnapshot> {
        val domains = if (domainId != null) {
            listOfNotNull(PersonalDevelopmentCurriculumCatalog.domainById(domainId))
        } else {
            PersonalDevelopmentCurriculumCatalog.DOMAINS
        }
        return domains.flatMap { domain ->
            domain.competencies.map { comp ->
                val linkedLessons = PersonalDevelopmentCurriculumCatalog.lessonsForCompetency(comp.id)
                    .filter { it.domainId == domain.id }
                val explored = linkedLessons.count { eco.lessonProgressById[it.id]?.explored == true }
                val completed = linkedLessons.count { eco.lessonProgressById[it.id]?.completed == true }
                var attempted = 0
                var passed = 0
                linkedLessons.forEach { l ->
                    val prog = eco.lessonProgressById[l.id]
                    if (prog != null) {
                        val gradedIds = l.exercises.filter { !it.isNonGradedReflection }.map { it.id }.toSet()
                        attempted += prog.exerciseSubmitted.count { (exId, submitted) -> submitted && exId in gradedIds }
                        passed += prog.exerciseCorrect.count { (exId, ok) -> ok && exId in gradedIds }
                    }
                }
                val strongScenarioMoves = PersonalDevelopmentCurriculumCatalog.scenariosForCompetency(comp.id)
                    .filter { it.domainId == domain.id }
                    .sumOf { sc ->
                        val sp = eco.scenarioProgressById[sc.id]
                        (sp?.strongMovesCount ?: 0) + (sp?.alternativeMovesCount ?: 0)
                    }
                val appRecords = eco.appliedChallenges.filter { it.competencyId == comp.id }
                val appliedCount = appRecords.size
                val spanDays = if (appRecords.size >= 2) {
                    val sortedDates = appRecords.map { it.dateStr }.filter { isValidIsoDate(it) }.sorted()
                    if (sortedDates.size >= 2) DateTimeUtils.daysBetween(sortedDates.first(), sortedDates.last()) else 0
                } else 0
                val recallPassed = eco.reviewQueue.count { it.competencyId == comp.id && it.repetitions >= 2 }

                val stage = computeCompetencyEvidenceStage(
                    lessonsExplored = explored,
                    exercisesPassed = passed,
                    strongScenarioMoves = strongScenarioMoves,
                    appliedCount = appliedCount,
                    appliedDistinctWeeksSpanDays = spanDays,
                    recallPassedCount = recallPassed
                )
                val weak = attempted >= 2 && passed.toDouble() / attempted.toDouble() < 0.6
                val contentCompleted = completed > 0
                val skillPracticed = attempted > 0 || strongScenarioMoves > 0
                val skillDemonstrated = passed > 0 || strongScenarioMoves > 0
                val skillRepeated = (passed + strongScenarioMoves) >= 2 || recallPassed >= 2
                val realWorldObserved = appliedCount > 0
                val confidenceNote = when {
                    realWorldObserved && skillRepeated && spanDays >= 14 ->
                        "Stronger evidence: repeated practice plus real-world attempts across ${spanDays}d."
                    realWorldObserved ->
                        "Moderate evidence: applied in real life ($appliedCount×); more repetition builds consistency."
                    skillRepeated ->
                        "Practice evidence only: demonstrated repeatedly in exercises, but real-world application not yet logged."
                    skillDemonstrated ->
                        "Early confidence: demonstrated once so far; real-world transfer not yet observed."
                    contentCompleted ->
                        "Reading completed only — exercise or scenario checks are still needed to gauge skill."
                    explored > 0 ->
                        "Low confidence: explored only — no graded practice or real-world evidence yet."
                    else ->
                        "Not enough evidence yet — start a lesson or scenario check when ready."
                }
                val summaryText = "$completed/${linkedLessons.size} lessons · $passed/$attempted checks · $appliedCount real-world"
                LearningCompetencySnapshot(
                    competency = comp,
                    evidenceStage = stage,
                    lessonsExplored = explored,
                    lessonsCompleted = completed,
                    exercisesAttempted = attempted,
                    exercisesPassed = passed,
                    scenarioMovesStrong = strongScenarioMoves,
                    appliedCount = appliedCount,
                    recallPassedCount = recallPassed,
                    isWeakArea = weak,
                    evidenceSummary = summaryText,
                    contentCompleted = contentCompleted,
                    skillPracticed = skillPracticed,
                    skillDemonstratedInExercises = skillDemonstrated,
                    skillRepeatedlyDemonstrated = skillRepeated,
                    realWorldApplicationObserved = realWorldObserved,
                    confidenceNote = confidenceNote
                )
            }
        }
    }

    fun computeEcosystemSummary(
        state: AppState,
        todayStr: String = DateTimeUtils.todayStr()
    ): LearningEcosystemSummarySnapshot {
        val eco = sanitizeState(state.learningEcosystem)
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        val lowEnergy = state.lowEnergyMode || state.mvdModeEnabled == true

        // Read-only Phase 4 bridge — never mutates or conflates English fluency with general communication.
        val engStudio = EnglishPracticeStudioEngine.sanitizeState(state.englishPracticeStudio)
        val engCompleted = engStudio.lessonProgressById.values.count { it.completed }
        val engTotal = EnglishFlagshipCurriculumCatalog.orderedLessons().size

        val allComps = computeCompetencySnapshots(eco)
        val domainSnapshots = PersonalDevelopmentCurriculumCatalog.DOMAINS.map { domain ->
            val pathway = PersonalDevelopmentCurriculumCatalog.pathwayForDomain(domain.id)
                ?: error("Missing curriculum pathway for domain ${domain.id}")
            val dLessons = PersonalDevelopmentCurriculumCatalog.lessonsForDomain(domain.id)
            val dMandatory = dLessons.filter { !it.isOptional }
            val dOptional = dLessons.filter { it.isOptional }
            val dDone = dLessons.count { eco.lessonProgressById[it.id]?.completed == true }
            val dMandDone = dMandatory.count { eco.lessonProgressById[it.id]?.completed == true }
            val dOptDone = dOptional.count { eco.lessonProgressById[it.id]?.completed == true }
            val dScenarios = PersonalDevelopmentCurriculumCatalog.scenariosForDomain(domain.id)
            val dScDone = dScenarios.count { eco.scenarioProgressById[it.id]?.completed == true }
            val dApplied = eco.appliedChallenges.count { it.domainId == domain.id }
            val dDue = eco.reviewQueue.count { !it.resolved && it.domainId == domain.id && it.dueDateStr <= safeToday }
            val nextLesson = dMandatory.firstOrNull {
                eco.lessonProgressById[it.id]?.completed != true && arePrerequisitesMet(eco, it.id)
            } ?: dLessons.firstOrNull {
                eco.lessonProgressById[it.id]?.completed != true && arePrerequisitesMet(eco, it.id)
            } ?: dLessons.firstOrNull { eco.lessonProgressById[it.id]?.completed != true }
            val bridgeNote = if (domain.linksToEnglishStudio) {
                "Phase 4 English Studio (separate language fluency): $engCompleted/$engTotal speaking lessons completed"
            } else null

            LearningDomainProgressSnapshot(
                domain = domain,
                pathway = pathway,
                completedLessons = dDone,
                totalLessons = dLessons.size,
                progressPercent = if (dMandatory.isNotEmpty()) ((dMandDone * 100) / dMandatory.size).coerceIn(0, 100) else 0,
                completedScenarios = dScDone,
                totalScenarios = dScenarios.size,
                appliedCount = dApplied,
                dueReviewCount = dDue,
                nextLesson = nextLesson,
                isPreferred = domain.id in eco.preferredDomainIds,
                englishStudioBridgeNote = bridgeNote,
                competencies = allComps.filter { it.competency.domainId == domain.id },
                mandatoryCompleted = dMandDone,
                mandatoryTotal = dMandatory.size,
                optionalCompleted = dOptDone,
                optionalTotal = dOptional.size,
                crossDomainLinks = PersonalDevelopmentCurriculumCatalog.crossLinksForDomain(domain.id)
            )
        }

        val totalCompleted = domainSnapshots.sumOf { it.completedLessons }
        val totalLessons = domainSnapshots.sumOf { it.totalLessons }
        val totalScDone = domainSnapshots.sumOf { it.completedScenarios }
        val totalSc = domainSnapshots.sumOf { it.totalScenarios }
        val dueReviews = eco.reviewQueue.filter { !it.resolved && it.dueDateStr <= safeToday }
        val effectiveCap = if (lowEnergy) 0 else eco.dailyReviewCap
        val cappedDue = dueReviews.take(effectiveCap)
        val weakComps = allComps.filter { it.isWeakArea }
        val journalSuggestions = deriveJournalBridgeSuggestions(state.jr, eco, safeToday)

        val candidates = mutableListOf<LearningRecommendation>()

        // Priority 1: Low-Energy friendly quick step
        if (lowEnergy) {
            val activeLesson = domainSnapshots
                .sortedByDescending { it.isPreferred }
                .mapNotNull { it.nextLesson }
                .firstOrNull()
                ?: PersonalDevelopmentCurriculumCatalog.orderedLessons().first()
            candidates += LearningRecommendation(
                id = "rec_low_energy_${activeLesson.id}",
                kind = "low_energy",
                title = "2-min check-in: ${activeLesson.title}",
                subtitle = "Low-Energy Mode active — zero overdue guilt.",
                reason = "Gentle minimum preserves continuity while honoring today's energy.",
                actionLabel = "Open 2-min version",
                targetDomainId = activeLesson.domainId,
                targetMode = "lesson",
                targetLessonId = activeLesson.id,
                estimatedMinutes = 2,
                isLowEnergyAdapted = true
            )
        }

        // Priority 2: Gentle Journal -> Practice Loop suggestion
        journalSuggestions.firstOrNull()?.let { jb ->
            candidates += LearningRecommendation(
                id = "rec_${jb.id}",
                kind = "journal_bridge",
                title = jb.title,
                subtitle = jb.matchedLabel,
                reason = jb.reason,
                actionLabel = "Try (${jb.estimatedMinutes} min)",
                targetDomainId = jb.domainId,
                targetMode = if (jb.lessonId != null) "lesson" else "scenarios",
                targetLessonId = jb.lessonId,
                targetScenarioId = jb.scenarioId,
                targetEnglishScenarioId = jb.englishStudioScenarioId,
                estimatedMinutes = jb.estimatedMinutes
            )
        }

        // Priority 3: Capped due SM-2 review (never an intimidating overdue wall!)
        if (!lowEnergy && cappedDue.isNotEmpty()) {
            val top = cappedDue.first()
            candidates += LearningRecommendation(
                id = "rec_review_${top.id}",
                kind = "due_review",
                title = "Quick recall (${cappedDue.size} today)",
                subtitle = top.title,
                reason = "Capped daily retrieval strengthens memory without creating backlog pressure.",
                actionLabel = "Review now",
                targetDomainId = top.domainId,
                targetMode = "review",
                targetReviewId = top.id,
                estimatedMinutes = 2
            )
        }

        // Priority 4: Weak competency practice
        weakComps.firstOrNull()?.let { wc ->
            val targetLesson = PersonalDevelopmentCurriculumCatalog.lessonsForDomain(wc.competency.domainId)
                .firstOrNull { wc.competency.id in it.competencyIds }
            if (targetLesson != null) {
                candidates += LearningRecommendation(
                    id = "rec_weak_${wc.competency.id}",
                    kind = "weak_area",
                    title = "Revisit: ${wc.competency.title}",
                    subtitle = wc.evidenceSummary,
                    reason = "Recent checks suggest another quick pass will lock this concept in.",
                    actionLabel = "Practice",
                    targetDomainId = targetLesson.domainId,
                    targetMode = "lesson",
                    targetLessonId = targetLesson.id,
                    estimatedMinutes = 5
                )
            }
        }

        // Priority 5: Preferred domain (or active domain) next prerequisite-ready lesson
        val orderedDomains = domainSnapshots.sortedWith(
            compareByDescending<LearningDomainProgressSnapshot> { it.isPreferred }
                .thenByDescending { it.domain.id == eco.activeDomainId }
                .thenBy { it.completedLessons }
        )
        orderedDomains.forEach { snap ->
            val next = snap.nextLesson
            if (next != null && candidates.none { it.targetLessonId == next.id }) {
                val why = when {
                    snap.isPreferred -> "Matches your chosen priority domain (${snap.domain.shortTitle})."
                    totalCompleted == 0 -> "Friendly starting lesson with zero prerequisites required."
                    else -> "Next prerequisite-ready step in ${snap.domain.shortTitle}."
                }
                candidates += LearningRecommendation(
                    id = "rec_next_${next.id}",
                    kind = if (totalCompleted == 0) "explore_domain" else "continue_lesson",
                    title = next.title,
                    subtitle = "${snap.domain.shortTitle} · ${next.estimatedMinutes} min",
                    reason = why,
                    actionLabel = if (totalCompleted == 0) "Start here" else "Continue",
                    targetDomainId = next.domainId,
                    targetMode = "lesson",
                    targetLessonId = next.id,
                    estimatedMinutes = next.estimatedMinutes
                )
            }
        }

        val fallback = LearningRecommendation(
            id = "rec_fallback_scenario",
            kind = "scenario",
            title = "Practice a real-world scenario",
            subtitle = "Multi-turn applied choices across Domains A–F",
            reason = "You've completed the core lessons—scenarios deepen transfer into real situations.",
            actionLabel = "Open Scenarios",
            targetDomainId = eco.activeDomainId,
            targetMode = "scenarios",
            targetScenarioId = eco.activeScenarioId,
            estimatedMinutes = 5
        )
        val visibleCandidates = candidates.filter { it.id !in eco.dismissedRecommendationIds }
        val primary = visibleCandidates.firstOrNull() ?: fallback
        val secondary = visibleCandidates.drop(1).take(3)

        return LearningEcosystemSummarySnapshot(
            completedLessonsCount = totalCompleted,
            totalLessonsCount = totalLessons,
            overallProgressPercent = if (totalLessons > 0) ((totalCompleted * 100) / totalLessons).coerceIn(0, 100) else 0,
            completedScenariosCount = totalScDone,
            totalScenariosCount = totalSc,
            totalAppliedChallenges = eco.appliedChallenges.size,
            dueReviewCountTotal = dueReviews.size,
            cappedDueReviewCount = cappedDue.size,
            dailyReviewCap = eco.dailyReviewCap,
            streakDays = eco.streakDays,
            englishStudioCompletedLessons = engCompleted,
            englishStudioTotalLessons = engTotal,
            domainSnapshots = domainSnapshots,
            weakCompetencies = weakComps,
            journalSuggestions = journalSuggestions,
            primaryRecommendation = primary,
            secondaryRecommendations = secondary,
            dismissedRecommendationsCount = eco.dismissedRecommendationIds.size
        )
    }

    fun schedulePracticeTimeBlock(
        state: AppState,
        lessonId: String? = null,
        durationMinutes: Int? = null,
        todayStr: String = DateTimeUtils.todayStr(),
        nowMs: Long = System.currentTimeMillis()
    ): LearningCascadeResult {
        val eco = sanitizeState(state.learningEcosystem)
        val lesson = PersonalDevelopmentCurriculumCatalog.lessonById(lessonId ?: eco.activeLessonId)
        val domain = lesson?.let { PersonalDevelopmentCurriculumCatalog.domainById(it.domainId) }
        val dur = (durationMinutes ?: lesson?.estimatedMinutes ?: 10).coerceIn(5, 90)
        val title = if (lesson != null) "${domain?.shortTitle ?: "Learning"}: ${lesson.title}" else "Personal Development Practice"

        val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(state)
        val (slotTime, bandLabel) = TimeBlockingEngine.autoSlotBestSkyWindow(
            tasks = tbState.tasks,
            dateStr = todayStr,
            durationMinutes = dur,
            category = "learning",
            config = state.circadianConfig
        )
        val block = TimeBlockTask(
            id = DateTimeUtils.nextUniqueId("tb_pd", nowMs),
            title = title,
            category = "learning",
            estimatedDurationMinutes = dur,
            actualDurationMinutes = dur,
            scheduledTime = slotTime,
            plannedEndTime = DateTimeUtils.calculateEndTime(slotTime, dur),
            date = todayStr,
            inTimeline = true,
            linkedEntityType = "personal_dev_studio",
            linkedEntityId = lesson?.id ?: "ecosystem",
            notes = lesson?.whyItMatters ?: "Guided personal development session"
        )
        val synced = TimeBlockingEngine.syncTimeBlockingToAppState(
            tbState = tbState.copy(tasks = tbState.tasks + block),
            currentAppState = state,
            nowMs = nowMs
        )
        return LearningCascadeResult(
            accepted = true,
            summaryToast = "Scheduled '$title' today at $slotTime ($bandLabel)",
            nextState = synced,
            triggeredLinks = listOf("Time Blocking ($slotTime)")
        )
    }

    private fun updateStreakDates(eco: LearningEcosystemState, todayStr: String): LearningEcosystemState {
        val safeToday = todayStr.takeIf { isValidIsoDate(it) } ?: DateTimeUtils.todayStr()
        val prevDate = eco.lastPracticedDate
        val nextStreak = when {
            prevDate == safeToday -> max(1, eco.streakDays)
            prevDate != null && isValidIsoDate(prevDate) && DateTimeUtils.daysBetween(prevDate, safeToday) in 0..1 ->
                eco.streakDays + 1
            else -> 1
        }
        return eco.copy(lastPracticedDate = safeToday, streakDays = nextStreak)
    }
}
