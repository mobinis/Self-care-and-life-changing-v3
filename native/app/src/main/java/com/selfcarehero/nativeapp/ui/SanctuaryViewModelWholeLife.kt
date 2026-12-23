package com.selfcarehero.nativeapp.ui

import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.WholeLifeDomainCatalog
import com.selfcarehero.nativeapp.domain.WholeLifeDomainEngine
import com.selfcarehero.nativeapp.domain.WholeLifeExerciseResult

private fun SanctuaryViewModel.isWholeLifeVaultLocked(): Boolean {
    if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
        showToast("Vault is locked or unreadable — unlock or restore before making changes.")
        return true
    }
    return false
}

fun SanctuaryViewModel.selectWholeLifeDomain(domainId: String) {
    if (isWholeLifeVaultLocked()) return
    if (WholeLifeDomainCatalog.domainById(domainId) == null) return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val wl = WholeLifeDomainEngine.sanitizeState(s.wholeLifeProgress)
        s.copy(wholeLifeProgress = wl.copy(activeDomainId = domainId, updatedAtMs = nowMs))
    }
}

fun SanctuaryViewModel.toggleWholeLifeLesson(lessonId: String) {
    if (isWholeLifeVaultLocked()) return
    val lesson = WholeLifeDomainCatalog.lessonById(lessonId) ?: return
    val nowMs = System.currentTimeMillis()
    var wasCompleted = false
    updateState(rescheduleAlarms = false) { s ->
        val wl = WholeLifeDomainEngine.sanitizeState(s.wholeLifeProgress)
        val next = WholeLifeDomainEngine.toggleLessonCompletion(wl, lessonId, nowMs)
        wasCompleted = lessonId in next.completedLessonIds
        s.copy(wholeLifeProgress = next)
    }
    if (wasCompleted) {
        showToast("Completed '${lesson.title}'")
    }
}

fun SanctuaryViewModel.submitWholeLifeExercise(
    domainId: String,
    chosenIndex: Int
): WholeLifeExerciseResult? {
    if (isWholeLifeVaultLocked()) return null
    val current = WholeLifeDomainEngine.sanitizeState(appState.value.wholeLifeProgress)
    val nowMs = System.currentTimeMillis()
    val result = WholeLifeDomainEngine.evaluateExercise(current, domainId, chosenIndex, nowMs)
    updateState(rescheduleAlarms = false) { s ->
        val latest = WholeLifeDomainEngine.sanitizeState(s.wholeLifeProgress)
        val evaluated = WholeLifeDomainEngine.evaluateExercise(latest, domainId, chosenIndex, nowMs)
        s.copy(wholeLifeProgress = evaluated.nextProgress)
    }
    showToast(if (result.isCorrect) "Self-check passed!" else "Review explanation and try again")
    return result
}

fun SanctuaryViewModel.logWholeLifePracticalAction(domainId: String) {
    if (isWholeLifeVaultLocked()) return
    val dom = WholeLifeDomainCatalog.domainById(domainId) ?: return
    val nowMs = System.currentTimeMillis()
    updateState(rescheduleAlarms = false) { s ->
        val wl = WholeLifeDomainEngine.sanitizeState(s.wholeLifeProgress)
        s.copy(wholeLifeProgress = WholeLifeDomainEngine.incrementPracticalAction(wl, domainId, nowMs))
    }
    showToast("Logged applied rep for ${dom.shortTitle}")
}

fun SanctuaryViewModel.saveWholeLifeLessonToRecall(lessonId: String): Boolean {
    if (isWholeLifeVaultLocked()) return false
    val lesson = WholeLifeDomainCatalog.lessonById(lessonId) ?: return false
    val dom = WholeLifeDomainCatalog.domainById(lesson.domainId)
    val alreadyExists = appState.value.learnedItems.orEmpty().any {
        it.title.trim().equals(lesson.title.trim(), ignoreCase = true)
    }
    if (alreadyExists) {
        showToast("Concept already in Feynman & Recall deck")
        return false
    }
    val pillar = when (dom?.pillarGroup) {
        "body" -> "body"
        "craft" -> "build"
        else -> "learn"
    }
    addLearnedItem(
        title = lesson.title,
        takeaway = lesson.summary,
        pillarId = pillar,
        category = dom?.shortTitle ?: "Whole-Life",
        prompt = lesson.recallPrompt,
        answer = lesson.recallAnswer
    )
    return true
}

fun SanctuaryViewModel.scheduleWholeLifeDomainBlock(domainId: String) {
    if (isWholeLifeVaultLocked()) return
    val dom = WholeLifeDomainCatalog.domainById(domainId) ?: return
    val scorecardId = appState.value.connectedDomains.orEmpty()
        .firstOrNull { it.key in dom.linkedScorecardKeys }?.id
    quickCreateTimeBlock(
        QuickCreateBlockInput(
            title = "${dom.shortTitle}: ${dom.microChallengeTitle}",
            date = DateTimeUtils.todayStr(),
            durationMinutes = dom.defaultBlockMinutes,
            category = dom.defaultBlockCategory,
            energy = if (dom.pillarGroup == "body") "calm" else "deep",
            linkedEntityType = if (dom.id == "wl_money_ventures") "money_pillar" else "domain",
            linkedEntityId = if (dom.id == "wl_money_ventures") {
                appState.value.moneyPillar?.activePathwayId?.takeIf { it.isNotBlank() }
            } else {
                scorecardId
            }
        )
    )
}
