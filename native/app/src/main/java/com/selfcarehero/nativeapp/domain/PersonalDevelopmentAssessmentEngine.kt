package com.selfcarehero.nativeapp.domain

/**
 * Structured 5-part educational feedback returned by deterministic local exercise evaluators.
 * Intentionally transparent: never claims AI grading or hidden psychological inference.
 */
data class LearningStructuredFeedback(
    val understoodCorrectly: String = "",
    val whatWasMissing: String = "",
    val whyItMatters: String = "",
    val alternativeExplanation: String = "",
    val howToImprove: String = "",
    val evaluationMethod: String = "Deterministic local rubric"
)

data class ExerciseEvaluationResult(
    val accepted: Boolean,
    val isCorrect: Boolean,
    val isNonGradedReflection: Boolean = false,
    val selectedDisplay: String = "",
    val headline: String,
    val detail: String,
    val structuredFeedback: LearningStructuredFeedback = LearningStructuredFeedback(),
    val shouldQueueReview: Boolean = false
)

/**
 * Dedicated per-type assessment evaluators for Cairn's Phase 5 Personal Development Ecosystem.
 *
 * Replaces monolithic `when` branching so each exercise kind enforces clear educational rules,
 * honest feedback, and append-only attempt records without fabricating AI evaluation.
 */
object PersonalDevelopmentAssessmentEngine {

    const val MIN_REFLECTION_CHARS = 3
    const val MAX_ATTEMPT_HISTORY_PER_LESSON = 50
    const val MAX_ARCHIVED_COMPLETIONS_PER_LESSON = 10

    private fun normalize(text: String): String = EnglishPracticeStudioEngine.normalizeForMatch(text)

    private fun matchesSignalWordBoundary(normalizedText: String, signal: String): Boolean {
        val normSig = normalize(signal)
        if (normSig.isBlank()) return false
        return if (normSig.none { it.isLetterOrDigit() }) {
            normalizedText.contains(signal.trim())
        } else {
            Regex("""(?:^|\s)${Regex.escape(normSig)}(?:\s|$)""").containsMatchIn(normalizedText)
        }
    }

    private fun matchesSignal(rawTrimmed: String, normalizedText: String, signal: String): Boolean {
        val trimmedSig = signal.trim()
        if (trimmedSig.isEmpty()) return false
        return if (trimmedSig.none { it.isLetterOrDigit() }) {
            rawTrimmed.contains(trimmedSig)
        } else {
            matchesSignalWordBoundary(normalizedText, trimmedSig)
        }
    }

    private fun resolveOptionIndex(exercise: LearningExerciseSpec, trimmed: String): Int {
        trimmed.toIntOrNull()?.let { return it }
        val target = normalize(trimmed)
        return exercise.options.indexOfFirst { normalize(it) == target }
    }

    private fun buildFeedback(
        exercise: LearningExerciseSpec,
        isCorrect: Boolean,
        understood: String,
        missing: String,
        howToImprove: String
    ): LearningStructuredFeedback = LearningStructuredFeedback(
        understoodCorrectly = understood,
        whatWasMissing = missing,
        whyItMatters = exercise.whyItMattersHint.ifBlank { exercise.explanation },
        alternativeExplanation = exercise.alternativeReasoningHint,
        howToImprove = if (isCorrect) {
            "Try noticing one everyday moment this week where this principle applies."
        } else {
            howToImprove
        }
    )

    private object OpenReflectionHandler {
        fun evaluate(exercise: LearningExerciseSpec, trimmed: String): ExerciseEvaluationResult {
            if (trimmed.length < MIN_REFLECTION_CHARS) {
                return ExerciseEvaluationResult(
                    accepted = false,
                    isCorrect = false,
                    isNonGradedReflection = true,
                    headline = "Write a brief note",
                    detail = "Add at least $MIN_REFLECTION_CHARS characters for your private reflection."
                )
            }
            return ExerciseEvaluationResult(
                accepted = true,
                isCorrect = true,
                isNonGradedReflection = true,
                selectedDisplay = "",
                headline = "Reflection saved privately",
                detail = "Stored locally inside your vault only—never graded or used to claim skill mastery.",
                structuredFeedback = LearningStructuredFeedback(
                    understoodCorrectly = "You paused to capture your own observation.",
                    whatWasMissing = "Nothing required—personal reflections are never scored.",
                    whyItMatters = exercise.explanation.ifBlank { "Brief self-observation supports honest learning." },
                    alternativeExplanation = "Revisit this note later only if you want to compare context.",
                    howToImprove = "Keep entries short, concrete, and non-judgmental.",
                    evaluationMethod = "Private local save (not graded)"
                ),
                shouldQueueReview = false
            )
        }
    }

    private object ChoiceOptionEvaluator {
        fun evaluate(exercise: LearningExerciseSpec, trimmed: String): ExerciseEvaluationResult {
            val idx = resolveOptionIndex(exercise, trimmed)
            val isCorrect = idx == exercise.correctOptionIndex || idx in exercise.acceptedAlternativeIndices
            val selected = if (idx in exercise.options.indices) exercise.options[idx] else trimmed.take(240)
            val criteriaText = if (exercise.rubricCriteria.isNotEmpty()) {
                exercise.rubricCriteria.joinToString("; ")
            } else {
                "Separating stronger evidence or practical reasoning from weaker shortcuts"
            }
            val feedback = buildFeedback(
                exercise = exercise,
                isCorrect = isCorrect,
                understood = if (isCorrect) {
                    "You picked the option aligned with: $criteriaText."
                } else {
                    "You engaged with the prompt and tested one interpretation."
                },
                whatWasMissing = if (isCorrect) {
                    "No core element missed for this check."
                } else {
                    "Look closely at: $criteriaText."
                },
                howToImprove = "Compare your pick with the reasoning note and retry once you spot the key distinction."
            )
            return ExerciseEvaluationResult(
                accepted = true,
                isCorrect = isCorrect,
                selectedDisplay = selected,
                headline = if (isCorrect) "Solid reasoning" else "Worth revisiting",
                detail = exercise.explanation,
                structuredFeedback = feedback,
                shouldQueueReview = !isCorrect
            )
        }
    }

    private object ScenarioAnalysisEvaluator {
        fun evaluate(exercise: LearningExerciseSpec, trimmed: String): ExerciseEvaluationResult {
            val idx = resolveOptionIndex(exercise, trimmed)
            val isPrimary = idx == exercise.correctOptionIndex
            val isAlt = idx in exercise.acceptedAlternativeIndices
            val isCorrect = isPrimary || isAlt
            val selected = if (idx in exercise.options.indices) exercise.options[idx] else trimmed.take(240)
            val criteriaText = exercise.rubricCriteria.joinToString("; ").ifBlank {
                "Checking observable context before jumping to conclusions"
            }
            val feedback = buildFeedback(
                exercise = exercise,
                isCorrect = isCorrect,
                understood = when {
                    isPrimary -> "You identified the strongest grounded response for the situation ($criteriaText)."
                    isAlt -> "You picked a valid alternative strategy that still protects clarity and respect."
                    else -> "You weighed the situation directly—now compare assumptions against observable facts."
                },
                whatWasMissing = if (isCorrect) {
                    "Nothing essential missed in this scenario check."
                } else {
                    "Check what evidence is actually available before assuming motive or committing quickly ($criteriaText)."
                },
                howToImprove = "Re-read the scenario facts and ask what benign or practical alternative could also explain the event."
            )
            return ExerciseEvaluationResult(
                accepted = true,
                isCorrect = isCorrect,
                selectedDisplay = selected,
                headline = when {
                    isPrimary -> "Grounded read"
                    isAlt -> "Valid alternative read"
                    else -> "Worth revisiting"
                },
                detail = exercise.explanation,
                structuredFeedback = feedback,
                shouldQueueReview = !isCorrect
            )
        }
    }

    private object ArgumentEvaluationEvaluator {
        fun evaluate(exercise: LearningExerciseSpec, trimmed: String): ExerciseEvaluationResult {
            val idx = resolveOptionIndex(exercise, trimmed)
            val isCorrect = idx == exercise.correctOptionIndex || idx in exercise.acceptedAlternativeIndices
            val selected = if (idx in exercise.options.indices) exercise.options[idx] else trimmed.take(240)
            val premisesSummary = if (exercise.argumentPremises.isNotEmpty()) {
                "Check link between premises (${exercise.argumentPremises.size}) and the conclusion."
            } else {
                "Check whether premises genuinely support the conclusion."
            }
            val criteriaText = exercise.rubricCriteria.joinToString("; ").ifBlank { premisesSummary }
            val feedback = buildFeedback(
                exercise = exercise,
                isCorrect = isCorrect,
                understood = if (isCorrect) {
                    "You examined the reasoning gap itself rather than relying on labels or confident tone."
                } else {
                    "You tested the claim—next focus directly on the premise-to-conclusion bridge."
                },
                whatWasMissing = if (isCorrect) {
                    "Key gap identified accurately."
                } else {
                    "Missing check: $criteriaText"
                },
                howToImprove = "Ask two questions: (1) Is each premise independently verified? (2) Does it actually prove the conclusion?"
            )
            return ExerciseEvaluationResult(
                accepted = true,
                isCorrect = isCorrect,
                selectedDisplay = selected,
                headline = if (isCorrect) "Strong argument audit" else "Check the premise gap",
                detail = exercise.explanation,
                structuredFeedback = feedback,
                shouldQueueReview = !isCorrect
            )
        }
    }

    private object ReasoningRewriteEvaluator {
        fun evaluate(exercise: LearningExerciseSpec, trimmed: String): ExerciseEvaluationResult {
            val norm = normalize(trimmed)
            val words = norm.split(" ").count { it.isNotBlank() }
            val hasLength = words >= 4
            val matchedSignals = exercise.requiredSignals.filter { sig -> matchesSignal(trimmed, norm, sig) }
            val hasSignal = exercise.requiredSignals.isEmpty() || matchedSignals.isNotEmpty()
            val isCorrect = hasLength && hasSignal
            val criteriaText = exercise.rubricCriteria.joinToString("; ").ifBlank {
                "Clear, specific wording (4+ words) naming the core move"
            }
            val feedback = buildFeedback(
                exercise = exercise,
                isCorrect = isCorrect,
                understood = when {
                    isCorrect -> "Your phrasing covers the core move ($criteriaText) in your own words."
                    hasLength -> "You drafted a complete thought, which makes refining easy."
                    else -> "Good start—expand into one complete sentence so the skill is concrete."
                },
                whatWasMissing = when {
                    !hasLength -> "Too brief to evaluate reliably (aim for at least 4 clear words)."
                    !hasSignal -> "Rubric cue not yet spotted. Aim for elements like: ${exercise.requiredSignals.take(4).joinToString(", ")}."
                    else -> "Core criteria met under deterministic keyword check."
                },
                howToImprove = "Rewrite in 1 calm sentence that names the concrete situation, question, or request."
            )
            return ExerciseEvaluationResult(
                accepted = true,
                isCorrect = isCorrect,
                selectedDisplay = trimmed.take(240),
                headline = if (isCorrect) "Clear rewrite" else "Sharpen your wording",
                detail = if (isCorrect) {
                    exercise.explanation
                } else {
                    "${exercise.explanation} (Deterministic rubric check — review against criteria rather than treating as AI grading.)"
                },
                structuredFeedback = feedback,
                shouldQueueReview = !isCorrect
            )
        }
    }

    private object MultiStepExerciseEvaluator {
        fun evaluate(exercise: LearningExerciseSpec, trimmed: String): ExerciseEvaluationResult {
            val norm = normalize(trimmed)
            val words = norm.split(" ").count { it.isNotBlank() }
            val lineCount = trimmed.lines().count { it.trim().isNotEmpty() }
            val hasSubstance = words >= 8 || lineCount >= 2
            val hasSignal = exercise.requiredSignals.isEmpty() ||
                exercise.requiredSignals.any { sig -> matchesSignal(trimmed, norm, sig) }
            val isCorrect = hasSubstance && hasSignal
            val stepCount = exercise.multiStepPrompts.size
            val feedback = buildFeedback(
                exercise = exercise,
                isCorrect = isCorrect,
                understood = if (isCorrect) {
                    "You worked through the multi-step structure ($stepCount prompts) with concrete details."
                } else {
                    "You began breaking the problem down—adding all steps makes the plan much lighter to act on."
                },
                whatWasMissing = when {
                    !hasSubstance -> "Include brief responses for at least 2 of the $stepCount steps (8+ words total)."
                    !hasSignal -> "Make sure at least one line names a concrete action, time window, or externalized step."
                    else -> "Structure looks complete under deterministic local checks."
                },
                howToImprove = "Answer each numbered line briefly on its own line—short and concrete beats polished."
            )
            return ExerciseEvaluationResult(
                accepted = true,
                isCorrect = isCorrect,
                selectedDisplay = trimmed.take(240),
                headline = if (isCorrect) "Structured plan saved" else "Add the remaining steps",
                detail = exercise.explanation,
                structuredFeedback = feedback,
                shouldQueueReview = !isCorrect
            )
        }
    }

    fun evaluate(exercise: LearningExerciseSpec, submittedInput: String): ExerciseEvaluationResult {
        val trimmed = submittedInput.trim()
        if (trimmed.isBlank()) {
            return ExerciseEvaluationResult(
                accepted = false,
                isCorrect = false,
                isNonGradedReflection = exercise.isNonGradedReflection,
                headline = "Add a response first",
                detail = "Choose an option or write a brief thought before submitting."
            )
        }
        if (exercise.isNonGradedReflection || exercise.kind == "open_reflection") {
            return OpenReflectionHandler.evaluate(exercise, trimmed)
        }
        return when (exercise.kind) {
            "choice", "evidence_check", "fallacy_spot" -> ChoiceOptionEvaluator.evaluate(exercise, trimmed)
            "scenario_analysis" -> ScenarioAnalysisEvaluator.evaluate(exercise, trimmed)
            "argument_evaluation" -> ArgumentEvaluationEvaluator.evaluate(exercise, trimmed)
            "rewrite_prompt", "error_correction" -> ReasoningRewriteEvaluator.evaluate(exercise, trimmed)
            "multi_step" -> MultiStepExerciseEvaluator.evaluate(exercise, trimmed)
            else -> ExerciseEvaluationResult(
                accepted = false,
                isCorrect = false,
                headline = "Unsupported exercise format",
                detail = "Exercise type '${exercise.kind}' is not recognized."
            )
        }
    }

    fun appendAttemptHistory(
        existing: List<LearningAssessmentAttempt>,
        exercise: LearningExerciseSpec,
        result: ExerciseEvaluationResult,
        contentVersion: Int,
        todayStr: String,
        nowMs: Long
    ): List<LearningAssessmentAttempt> {
        val summary = if (result.isNonGradedReflection) {
            "Private reflection saved (content not stored in assessment history)"
        } else {
            result.selectedDisplay.take(120)
        }
        val attempt = LearningAssessmentAttempt(
            id = DateTimeUtils.nextUniqueId("pda", nowMs),
            exerciseId = exercise.id,
            exerciseKind = exercise.kind,
            submittedSummary = summary,
            isCorrect = result.isCorrect,
            isNonGradedReflection = result.isNonGradedReflection,
            contentVersion = contentVersion,
            dateStr = todayStr,
            timestampMs = nowMs
        )
        return (existing + attempt).takeLast(MAX_ATTEMPT_HISTORY_PER_LESSON)
    }

    fun preserveCompletionHistory(
        existing: LearningLessonProgress,
        currentLessonVersion: Int,
        newCompletedDateStr: String,
        newLowEnergyAdapted: Boolean,
        nowMs: Long
    ): LearningLessonProgress {
        val prevCompletedVersion = existing.completedContentVersion ?: existing.contentVersion
        val shouldArchive = existing.completed && prevCompletedVersion < currentLessonVersion
        val nextArchive = if (shouldArchive) {
            val snapshot = LearningCompletionSnapshot(
                contentVersion = prevCompletedVersion,
                completedDateStr = existing.completedDateStr.orEmpty(),
                lowEnergyAdapted = existing.lowEnergyAdapted,
                timestampMs = existing.lastTouchedAtMs
            )
            (existing.archivedCompletionHistory + snapshot).takeLast(MAX_ARCHIVED_COMPLETIONS_PER_LESSON)
        } else {
            existing.archivedCompletionHistory
        }
        return existing.copy(
            completed = true,
            lowEnergyAdapted = if (shouldArchive) newLowEnergyAdapted else (existing.lowEnergyAdapted || newLowEnergyAdapted),
            completedDateStr = existing.completedDateStr ?: newCompletedDateStr,
            completedContentVersion = currentLessonVersion,
            archivedCompletionHistory = nextArchive,
            contentVersion = currentLessonVersion,
            lastTouchedAtMs = nowMs
        )
    }
}
