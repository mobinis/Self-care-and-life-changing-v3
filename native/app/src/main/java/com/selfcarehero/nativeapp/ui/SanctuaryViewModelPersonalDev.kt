package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.LearningExerciseOutcome
import com.selfcarehero.nativeapp.domain.LearningScenarioOutcome
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentCurriculumCatalog
import com.selfcarehero.nativeapp.domain.PersonalDevelopmentEcosystemEngine

private fun SanctuaryViewModel.isPersonalDevVaultLocked(): Boolean {
    if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
        showToast("Vault is locked or unreadable — unlock or restore a backup before making changes.")
        return true
    }
    return false
}

fun SanctuaryViewModel.openLearningEcosystem(
    mode: String? = null,
    domainId: String? = null,
    lessonId: String? = null,
    scenarioId: String? = null
) {
    val sanitized = PersonalDevelopmentEcosystemEngine.sanitizeState(appState.value.learningEcosystem)
    val resolvedLesson = lessonId?.takeIf { PersonalDevelopmentCurriculumCatalog.lessonById(it) != null }
    val resolvedScenario = scenarioId?.takeIf { PersonalDevelopmentCurriculumCatalog.scenarioById(it) != null }
    val resolvedDomain = resolvedLesson?.let { PersonalDevelopmentCurriculumCatalog.lessonById(it)?.domainId }
        ?: resolvedScenario?.let { PersonalDevelopmentCurriculumCatalog.scenarioById(it)?.domainId }
        ?: domainId?.takeIf { PersonalDevelopmentCurriculumCatalog.domainById(it) != null }
    val resolvedPathway = resolvedDomain?.let { PersonalDevelopmentCurriculumCatalog.pathwayForDomain(it)?.id }
    val validModes = setOf("domains", "path", "lesson", "scenarios", "review")
    val resolvedMode = mode?.takeIf { it in validModes }
        ?: when {
            resolvedScenario != null -> "scenarios"
            resolvedLesson != null -> "lesson"
            resolvedDomain != null -> "path"
            else -> sanitized.activeStudioMode
        }

    if (mode != null || resolvedDomain != null || resolvedLesson != null || resolvedScenario != null || appState.value.learningEcosystem == null) {
        updateState(rescheduleAlarms = false) { s ->
            val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
            val updated = base.copy(
                activeDomainId = resolvedDomain ?: base.activeDomainId,
                activePathwayId = resolvedPathway ?: base.activePathwayId,
                activeLessonId = resolvedLesson ?: base.activeLessonId,
                activeScenarioId = resolvedScenario ?: base.activeScenarioId,
                activeStudioMode = resolvedMode
            )
            val explored = if (resolvedLesson != null) {
                PersonalDevelopmentEcosystemEngine.markLessonExplored(updated, resolvedLesson)
            } else {
                updated
            }
            s.copy(learningEcosystem = explored)
        }
    }
    _learningEcosystemOpen.value = true
    savedStateHandle["learningEcosystemOpen"] = true
}

fun SanctuaryViewModel.closeLearningEcosystem() {
    _learningEcosystemOpen.value = false
    savedStateHandle["learningEcosystemOpen"] = false
}

fun SanctuaryViewModel.selectPersonalDevMode(mode: String) {
    if (mode !in setOf("domains", "path", "lesson", "scenarios", "review")) return
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(learningEcosystem = base.copy(activeStudioMode = mode))
    }
}

fun SanctuaryViewModel.selectPersonalDevDomain(domainId: String, openPath: Boolean = false) {
    val domain = PersonalDevelopmentCurriculumCatalog.domainById(domainId) ?: return
    val pathway = PersonalDevelopmentCurriculumCatalog.pathwayForDomain(domain.id) ?: return
    val firstLesson = PersonalDevelopmentCurriculumCatalog.lessonsForDomain(domain.id).firstOrNull()?.id
    val firstScenario = PersonalDevelopmentCurriculumCatalog.scenariosForDomain(domain.id).firstOrNull()?.id
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(
            learningEcosystem = base.copy(
                activeDomainId = domain.id,
                activePathwayId = pathway.id,
                activeLessonId = firstLesson ?: base.activeLessonId,
                activeScenarioId = firstScenario ?: base.activeScenarioId,
                activeStudioMode = if (openPath) "path" else base.activeStudioMode
            )
        )
    }
}

fun SanctuaryViewModel.togglePersonalDevPreferredDomain(domainId: String) {
    if (isPersonalDevVaultLocked()) return
    if (PersonalDevelopmentCurriculumCatalog.domainById(domainId) == null) return
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(learningEcosystem = PersonalDevelopmentEcosystemEngine.togglePreferredDomain(base, domainId))
    }
}

fun SanctuaryViewModel.setPersonalDevDailyReviewCap(cap: Int) {
    if (isPersonalDevVaultLocked()) return
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(learningEcosystem = PersonalDevelopmentEcosystemEngine.setDailyReviewCap(base, cap))
    }
}

fun SanctuaryViewModel.dismissPersonalDevJournalSuggestion(suggestionId: String) {
    if (isPersonalDevVaultLocked()) return
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(learningEcosystem = PersonalDevelopmentEcosystemEngine.dismissJournalSuggestion(base, suggestionId))
    }
}

fun SanctuaryViewModel.dismissPersonalDevRecommendation(recommendationId: String) {
    if (isPersonalDevVaultLocked()) return
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(learningEcosystem = PersonalDevelopmentEcosystemEngine.dismissRecommendation(base, recommendationId))
    }
}

fun SanctuaryViewModel.restoreDismissedPersonalDevRecommendations() {
    if (isPersonalDevVaultLocked()) return
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(learningEcosystem = PersonalDevelopmentEcosystemEngine.restoreDismissedRecommendations(base))
    }
}

fun SanctuaryViewModel.openPersonalDevLesson(lessonId: String) {
    if (PersonalDevelopmentCurriculumCatalog.lessonById(lessonId) == null) return
    val now = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(
            learningEcosystem = PersonalDevelopmentEcosystemEngine.markLessonExplored(base, lessonId, nowMs = now)
                .copy(activeStudioMode = "lesson")
        )
    }
}

fun SanctuaryViewModel.openPersonalDevScenario(scenarioId: String) {
    val scenario = PersonalDevelopmentCurriculumCatalog.scenarioById(scenarioId) ?: return
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(
            learningEcosystem = base.copy(
                activeDomainId = scenario.domainId,
                activePathwayId = scenario.pathwayId,
                activeScenarioId = scenario.id,
                activeStudioMode = "scenarios"
            )
        )
    }
}

fun SanctuaryViewModel.submitPersonalDevExercise(
    lessonId: String,
    exerciseId: String,
    submittedInput: String,
    clientSubmissionId: String = ""
): LearningExerciseOutcome {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    if (isPersonalDevVaultLocked()) {
        val current = PersonalDevelopmentEcosystemEngine.sanitizeState(appState.value.learningEcosystem)
        return LearningExerciseOutcome(
            nextEcosystem = current,
            accepted = false,
            isCorrect = false,
            headline = "Vault locked",
            detail = "Unlock or restore a backup before submitting responses."
        )
    }
    var finalOutcome: LearningExerciseOutcome? = null
    updateState(rescheduleAlarms = false) { s ->
        val live = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        val evaluated = PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
            eco = live,
            lessonId = lessonId,
            exerciseId = exerciseId,
            submittedInput = submittedInput,
            clientSubmissionId = clientSubmissionId,
            todayStr = today,
            nowMs = now
        )
        finalOutcome = evaluated
        if (evaluated.accepted) s.copy(learningEcosystem = evaluated.nextEcosystem) else s
    }
    return finalOutcome ?: PersonalDevelopmentEcosystemEngine.evaluateExerciseSubmission(
        eco = PersonalDevelopmentEcosystemEngine.sanitizeState(appState.value.learningEcosystem),
        lessonId = lessonId,
        exerciseId = exerciseId,
        submittedInput = submittedInput,
        clientSubmissionId = clientSubmissionId,
        todayStr = today,
        nowMs = now
    )
}

fun SanctuaryViewModel.retryPersonalDevExercise(lessonId: String, exerciseId: String) {
    if (isPersonalDevVaultLocked()) return
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(
            learningEcosystem = PersonalDevelopmentEcosystemEngine.retryExerciseWithoutLosingHistory(
                eco = base,
                lessonId = lessonId,
                exerciseId = exerciseId
            )
        )
    }
}

fun SanctuaryViewModel.completePersonalDevLesson(
    lessonId: String,
    confidenceRating: Int? = null,
    lowEnergyAdapted: Boolean = false,
    saveToRecallCard: Boolean = true,
    clientSubmissionId: String = ""
): Boolean {
    if (isPersonalDevVaultLocked()) return false
    val lesson = PersonalDevelopmentCurriculumCatalog.lessonById(lessonId) ?: return false
    val live = PersonalDevelopmentEcosystemEngine.sanitizeState(appState.value.learningEcosystem)
    val alreadyDone = live.lessonProgressById[lessonId]?.completed == true
    val hasEvidence = alreadyDone || lowEnergyAdapted || PersonalDevelopmentEcosystemEngine.hasMinimumEvidenceToCompleteLesson(live, lessonId)
    if (!hasEvidence) {
        showToast("Try at least 1 exercise in '${lesson.title}' before completing it.")
        return false
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    var accepted = false
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = PersonalDevelopmentEcosystemEngine.completeLessonCascade(
            state = s,
            lessonId = lessonId,
            confidenceRating = confidenceRating,
            lowEnergyAdapted = lowEnergyAdapted,
            saveToRecallCard = saveToRecallCard,
            clientSubmissionId = clientSubmissionId,
            todayStr = today,
            nowMs = now
        )
        accepted = cascade.accepted
        if (!cascade.accepted) {
            return@updateStateWithRipple null
        }
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Learning: ${lesson.title}",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "insights") + cascade.triggeredLinks,
            xpDelta = cascade.xpDelta,
            coinsDelta = cascade.coinsDelta,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
    return accepted
}

fun SanctuaryViewModel.advancePersonalDevScenario(
    scenarioId: String,
    optionId: String
): LearningScenarioOutcome {
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    if (isPersonalDevVaultLocked()) {
        val current = PersonalDevelopmentEcosystemEngine.sanitizeState(appState.value.learningEcosystem)
        return LearningScenarioOutcome(
            nextEcosystem = current,
            accepted = false,
            isStrongOrValidAlternative = false,
            usedValidAlternative = false,
            scenarioCompletedNow = false,
            headline = "Vault locked",
            detail = "Unlock or restore a backup before advancing scenarios."
        )
    }
    var finalOutcome: LearningScenarioOutcome? = null
    updateState(rescheduleAlarms = false) { s ->
        val live = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        val evaluated = PersonalDevelopmentEcosystemEngine.advanceScenarioTurn(
            eco = live,
            scenarioId = scenarioId,
            optionId = optionId,
            todayStr = today,
            nowMs = now
        )
        finalOutcome = evaluated
        if (evaluated.accepted) s.copy(learningEcosystem = evaluated.nextEcosystem) else s
    }
    val resolved = finalOutcome ?: PersonalDevelopmentEcosystemEngine.advanceScenarioTurn(
        eco = PersonalDevelopmentEcosystemEngine.sanitizeState(appState.value.learningEcosystem),
        scenarioId = scenarioId,
        optionId = optionId,
        todayStr = today,
        nowMs = now
    )
    if (resolved.scenarioCompletedNow) {
        showToast("Scenario completed!")
    }
    return resolved
}

fun SanctuaryViewModel.resetPersonalDevScenario(scenarioId: String) {
    if (isPersonalDevVaultLocked()) return
    val now = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val base = PersonalDevelopmentEcosystemEngine.sanitizeState(s.learningEcosystem)
        s.copy(learningEcosystem = PersonalDevelopmentEcosystemEngine.resetScenario(base, scenarioId, nowMs = now))
    }
}

fun SanctuaryViewModel.logPersonalDevAppliedChallenge(
    lessonId: String?,
    domainId: String?,
    contextLabel: String,
    outcomeNote: String,
    confidenceRating: Int = 3
): Boolean {
    if (isPersonalDevVaultLocked()) return false
    if (outcomeNote.trim().length < 4) {
        showToast("Write a short note on how the real-world attempt went.")
        return false
    }
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = PersonalDevelopmentEcosystemEngine.logAppliedChallengeCascade(
            state = s,
            lessonId = lessonId,
            domainId = domainId,
            contextLabel = contextLabel,
            outcomeNote = outcomeNote,
            confidenceRating = confidenceRating,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Real-World Practice",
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

fun SanctuaryViewModel.reviewPersonalDevItem(
    reviewId: String,
    qualityGrade: Int
) {
    if (isPersonalDevVaultLocked()) return
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(nowMs = now) { s ->
        val cascade = PersonalDevelopmentEcosystemEngine.reviewQueueItemCascade(
            state = s,
            reviewId = reviewId,
            qualityGrade = qualityGrade,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Ecosystem Review",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "recall"),
            xpDelta = 0,
            coinsDelta = 0,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}

fun SanctuaryViewModel.schedulePersonalDevTimeBlock(
    lessonId: String? = null,
    durationMinutes: Int? = null
) {
    if (isPersonalDevVaultLocked()) return
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    updateStateWithRipple(rescheduleAlarms = true, nowMs = now) { s ->
        val cascade = PersonalDevelopmentEcosystemEngine.schedulePracticeTimeBlock(
            state = s,
            lessonId = lessonId,
            durationMinutes = durationMinutes,
            todayStr = today,
            nowMs = now
        )
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "library",
            actionTitle = "Schedule Learning Practice",
            summary = cascade.summaryToast,
            affectedHubs = listOf("library", "timeblocking"),
            xpDelta = 0,
            coinsDelta = 0,
            nowMs = now,
            todayStr = today
        ) { cascade.nextState }
    }
}
