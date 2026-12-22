package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioEngine
import com.selfcarehero.nativeapp.domain.ExerciseEvaluationOutcome
import com.selfcarehero.nativeapp.domain.ScenarioTurnOutcome

private fun SanctuaryViewModel.isVaultLockedOrCorrupt(): Boolean {
    if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
        showToast("Vault is locked or unreadable — unlock or restore a backup before making changes.")
        return true
    }
    return false
}

fun SanctuaryViewModel.openEnglishStudio(
    mode: String? = null,
    lessonId: String? = null,
    scenarioId: String? = null
) {
    val sanitized = EnglishPracticeStudioEngine.sanitizeState(appState.value.englishPracticeStudio)
    val resolvedLesson = lessonId?.takeIf { EnglishFlagshipCurriculumCatalog.lessonById(it) != null }
    val resolvedLevel = resolvedLesson?.let { EnglishFlagshipCurriculumCatalog.lessonById(it)?.levelId }
    val resolvedScenario = scenarioId?.takeIf { EnglishFlagshipCurriculumCatalog.scenarioById(it) != null }
    val resolvedMode = mode?.takeIf { it in setOf("path", "lesson", "speaking", "scenarios", "review") }
        ?: when {
            resolvedScenario != null -> "scenarios"
            resolvedLesson != null -> "lesson"
            else -> sanitized.activeStudioMode
        }

    if (mode != null || resolvedLesson != null || resolvedScenario != null || appState.value.englishPracticeStudio == null) {
        updateState(rescheduleAlarms = false) { s ->
            val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
            s.copy(
                englishPracticeStudio = base.copy(
                    selectedLevelId = resolvedLevel ?: base.selectedLevelId,
                    activeLessonId = resolvedLesson ?: base.activeLessonId,
                    activeScenarioId = resolvedScenario ?: base.activeScenarioId,
                    activeStudioMode = resolvedMode
                )
            )
        }
    }
    _englishStudioOpen.value = true
    savedStateHandle["englishStudioOpen"] = true
}

fun SanctuaryViewModel.closeEnglishStudio() {
    _englishStudioOpen.value = false
    savedStateHandle["englishStudioOpen"] = false
}

fun SanctuaryViewModel.selectEnglishStudioMode(mode: String) {
    val safeMode = mode.takeIf { it in setOf("path", "lesson", "speaking", "scenarios", "review") } ?: return
    updateState(rescheduleAlarms = false) { s ->
        val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
        s.copy(englishPracticeStudio = base.copy(activeStudioMode = safeMode))
    }
}

fun SanctuaryViewModel.selectEnglishLevel(levelId: String) {
    if (EnglishFlagshipCurriculumCatalog.LEVELS.none { it.id == levelId }) return
    updateState(rescheduleAlarms = false) { s ->
        val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
        s.copy(englishPracticeStudio = base.copy(selectedLevelId = levelId))
    }
}

fun SanctuaryViewModel.applyEnglishBaselinePlacement(
    confidenceKey: String,
    goalContext: String
) {
    if (isVaultLockedOrCorrupt()) return
    updateState(
        rescheduleAlarms = false,
        toast = "Starting path calibrated — you can adjust your level anytime."
    ) { s ->
        val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
        s.copy(
            englishPracticeStudio = EnglishPracticeStudioEngine.applySelfBaselinePlacement(
                studio = base,
                confidenceKey = confidenceKey,
                goalContext = goalContext
            )
        )
    }
}

fun SanctuaryViewModel.openEnglishLesson(lessonId: String, mode: String = "lesson") {
    val lesson = EnglishFlagshipCurriculumCatalog.lessonById(lessonId) ?: return
    val safeMode = mode.takeIf { it in setOf("lesson", "speaking") } ?: "lesson"
    updateState(rescheduleAlarms = false) { s ->
        val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
        s.copy(
            englishPracticeStudio = base.copy(
                selectedLevelId = lesson.levelId,
                activeLessonId = lesson.id,
                activeStudioMode = safeMode
            )
        )
    }
}

fun SanctuaryViewModel.openEnglishScenario(scenarioId: String) {
    val scenario = EnglishFlagshipCurriculumCatalog.scenarioById(scenarioId) ?: return
    updateState(rescheduleAlarms = false) { s ->
        val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
        s.copy(
            englishPracticeStudio = base.copy(
                activeScenarioId = scenario.id,
                activeStudioMode = "scenarios"
            )
        )
    }
}

fun SanctuaryViewModel.setEnglishSpeechRate(rate: Float) {
    val safeRate = rate.coerceIn(0.75f, 1.25f)
    updateState(rescheduleAlarms = false) { s ->
        val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
        s.copy(englishPracticeStudio = base.copy(preferredSpeechRate = safeRate))
    }
}

fun SanctuaryViewModel.submitEnglishExerciseAnswer(
    lessonId: String,
    exerciseId: String,
    submittedInput: String
): ExerciseEvaluationOutcome {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val currentStudio = EnglishPracticeStudioEngine.sanitizeState(appState.value.englishPracticeStudio)
    val outcome = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
        studio = currentStudio,
        lessonId = lessonId,
        exerciseId = exerciseId,
        submittedInput = submittedInput,
        todayStr = today,
        nowMs = now
    )
    if (submittedInput.trim().isNotBlank() && !isVaultLockedOrCorrupt()) {
        updateState(rescheduleAlarms = false) { s ->
            val liveStudio = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
            val evaluated = EnglishPracticeStudioEngine.evaluateExerciseSubmission(
                studio = liveStudio,
                lessonId = lessonId,
                exerciseId = exerciseId,
                submittedInput = submittedInput,
                todayStr = today,
                nowMs = now
            )
            s.copy(englishPracticeStudio = evaluated.nextStudio)
        }
    }
    return outcome
}

fun SanctuaryViewModel.retryEnglishExercise(lessonId: String, exerciseId: String) {
    if (isVaultLockedOrCorrupt()) return
    updateState(rescheduleAlarms = false) { s ->
        val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
        s.copy(
            englishPracticeStudio = EnglishPracticeStudioEngine.retryExerciseWithoutLosingHistory(
                studio = base,
                lessonId = lessonId,
                exerciseId = exerciseId
            )
        )
    }
}

fun SanctuaryViewModel.completeEnglishLesson(
    lessonId: String,
    confidenceRating: Int? = null,
    lowEnergyAdapted: Boolean = false,
    notes: String = "",
    saveToRecallCard: Boolean = true
): Boolean {
    if (isVaultLockedOrCorrupt()) return false
    val lesson = EnglishFlagshipCurriculumCatalog.lessonById(lessonId) ?: return false
    val liveState = appState.value
    val liveStudio = EnglishPracticeStudioEngine.sanitizeState(liveState.englishPracticeStudio)
    val alreadyDone = liveStudio.lessonProgressById[lessonId]?.completed == true
    val hasEvidence = alreadyDone || lowEnergyAdapted || EnglishPracticeStudioEngine.hasMinimumEvidenceToCompleteLesson(liveStudio, lessonId)
    if (!hasEvidence) {
        showToast("Attempt at least 1 exercise or speaking drill before completing '${lesson.title}'.")
        return false
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = EnglishPracticeStudioEngine.completeLessonCascade(
            state = s,
            lessonId = lessonId,
            confidenceRating = confidenceRating,
            lowEnergyAdapted = lowEnergyAdapted,
            notes = notes,
            saveToRecallCard = saveToRecallCard,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "English Lesson: ${lesson.title}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "insights") + cascade.triggeredLinks,
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
    return true
}

fun SanctuaryViewModel.logEnglishSpeakingPractice(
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
    clientSubmissionId: String = ""
): Boolean {
    if (isVaultLockedOrCorrupt()) return false
    val minAllowed = if (lowEnergyAdapted) 1 else EnglishPracticeStudioEngine.MIN_VALID_SPEAKING_SECONDS
    if (durationSeconds < minAllowed) {
        showToast("Speak for at least ${minAllowed}s before saving so your log stays honest.")
        return false
    }
    val liveStudio = EnglishPracticeStudioEngine.sanitizeState(appState.value.englishPracticeStudio)
    if (clientSubmissionId.isNotBlank() && clientSubmissionId in liveStudio.processedSubmissionKeys) {
        showToast("Speaking session already saved.")
        return false
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = EnglishPracticeStudioEngine.recordSpeakingPracticeCascade(
            state = s,
            lessonId = lessonId,
            promptTitle = promptTitle,
            durationSeconds = durationSeconds,
            lowEnergyAdapted = lowEnergyAdapted,
            usedModelAudio = usedModelAudio,
            micCapabilityStatus = micCapabilityStatus,
            spokenDraftText = spokenDraftText,
            selfCheckPacing = selfCheckPacing,
            selfCheckClarity = selfCheckClarity,
            selfCheckPauseControl = selfCheckPauseControl,
            flagDifficultForReview = flagDifficultForReview,
            clientSubmissionId = clientSubmissionId,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Speaking Drill",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "insights") + cascade.triggeredLinks,
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
    return true
}

fun SanctuaryViewModel.logEnglishRealWorldApplication(
    lessonId: String?,
    contextLabel: String,
    outcomeNote: String,
    confidenceRating: Int
): Boolean {
    if (isVaultLockedOrCorrupt()) return false
    if (outcomeNote.trim().length < 4) {
        showToast("Write a short note about how the real-life conversation went.")
        return false
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = EnglishPracticeStudioEngine.logRealWorldApplicationCascade(
            state = s,
            lessonId = lessonId,
            contextLabel = contextLabel,
            outcomeNote = outcomeNote,
            confidenceRating = confidenceRating,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Real-World English Practice",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "insights") + cascade.triggeredLinks,
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
    return true
}

fun SanctuaryViewModel.advanceEnglishScenarioTurn(
    scenarioId: String,
    choiceId: String?,
    customDraft: String? = null
): ScenarioTurnOutcome {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val previewStudio = EnglishPracticeStudioEngine.sanitizeState(appState.value.englishPracticeStudio)
    val outcome = EnglishPracticeStudioEngine.advanceConversationTurn(
        studio = previewStudio,
        scenarioId = scenarioId,
        choiceId = choiceId,
        customDraft = customDraft,
        todayStr = today,
        nowMs = now
    )
    if ((!choiceId.isNullOrBlank() || !customDraft.isNullOrBlank()) && !isVaultLockedOrCorrupt()) {
        updateState(
            rescheduleAlarms = false,
            toast = if (outcome.scenarioCompletedNow) "Completed scenario!" else null
        ) { s ->
            val live = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
            val evaluated = EnglishPracticeStudioEngine.advanceConversationTurn(
                studio = live,
                scenarioId = scenarioId,
                choiceId = choiceId,
                customDraft = customDraft,
                todayStr = today,
                nowMs = now
            )
            s.copy(englishPracticeStudio = evaluated.nextStudio)
        }
    }
    return outcome
}

fun SanctuaryViewModel.resetEnglishScenario(scenarioId: String) {
    val now = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val base = EnglishPracticeStudioEngine.sanitizeState(s.englishPracticeStudio)
        s.copy(
            englishPracticeStudio = EnglishPracticeStudioEngine.resetConversationScenario(
                studio = base,
                scenarioId = scenarioId,
                nowMs = now
            )
        )
    }
}

fun SanctuaryViewModel.reviewEnglishMistakeItem(
    reviewId: String,
    qualityGrade: Int,
    retryDraft: String = ""
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = EnglishPracticeStudioEngine.reviewMistakeQueueItem(
            state = s,
            reviewId = reviewId,
            qualityGrade = qualityGrade,
            retryDraft = retryDraft,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "English Review",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "recall"),
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.practiceEnglishPlaybook(
    playbookId: String,
    saveToRecall: Boolean = false
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    val playbook = EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES.firstOrNull { it.id == playbookId }
    val toastMsg = if (playbook == null) {
        "Playbook script not found."
    } else if (saveToRecall) {
        "Practised '${playbook.title}' & saved to Recall"
    } else {
        "Practised '${playbook.title}' script"
    }
    updateState(rescheduleAlarms = false, toast = toastMsg) { s ->
        EnglishPracticeStudioEngine.markPlaybookPracticedCascade(
            state = s,
            playbookId = playbookId,
            saveToRecall = saveToRecall,
            todayStr = today,
            nowMs = now
        ).nextState
    }
}

fun SanctuaryViewModel.scheduleEnglishStudioTimeBlock(
    lessonId: String? = null,
    durationMinutes: Int? = null
) {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(rescheduleAlarms = true, nowMs = now) { s ->
        val cascade = EnglishPracticeStudioEngine.schedulePracticeTimeBlock(
            state = s,
            lessonId = lessonId,
            durationMinutes = durationMinutes,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Schedule English Practice",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "timeblocking"),
            xpDelta = 0,
            coinsDelta = 0,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}
