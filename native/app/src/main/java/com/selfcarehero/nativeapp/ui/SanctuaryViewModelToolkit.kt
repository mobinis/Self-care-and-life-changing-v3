package com.selfcarehero.nativeapp.ui

import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.DecisionResult
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.LifeToolkitEngine
import com.selfcarehero.nativeapp.domain.MatrixItem
import com.selfcarehero.nativeapp.domain.MatrixQuadrant
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.SanctuaryDepthEngine
import com.selfcarehero.nativeapp.domain.SelfCarePsychologyEngine
import com.selfcarehero.nativeapp.domain.SelfCompassionDraft
import com.selfcarehero.nativeapp.domain.ThoughtReframeDraft
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.ToolkitTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

fun SanctuaryViewModel.openLifeToolkit(tab: ToolkitTab = ToolkitTab.DUMP) {
    _lifeToolkitInitialTab.value = tab.id
    _showLifeToolkit.value = true
}

fun SanctuaryViewModel.closeLifeToolkit() {
    _showLifeToolkit.value = false
}

/**
 * Atomically captures up to 12 Brain Dump lines into Time Blocking using the existing
 * stateMutationMutex and repository persistence path. Side effects run strictly after
 * persistFullState returns cleanly.
 */
fun SanctuaryViewModel.captureBrainDumpToTimeBlocks(
    rawText: String,
    autoSlot: Boolean,
    currentMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
    onComplete: (() -> Unit)? = null
) {
    val lines = LifeToolkitEngine.parseBrainDumpLines(rawText)
    if (lines.isEmpty()) {
        showToast("Write at least one line to capture")
        return
    }
    val today = DateTimeUtils.todayStr()
    val nowMs = System.currentTimeMillis()
    viewModelScope.launch(Dispatchers.IO) {
        runCatching {
            var scheduledCount = 0
            stateMutationMutex.withLock {
                repository.withStateLock {
                    val current = repository.getCurrentAppStateSync()
                    val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(current)
                    val (nextTasks, slotted) = LifeToolkitEngine.planBrainDumpCaptures(
                        lines = lines,
                        existingTasks = tbState.tasks,
                        autoSlot = autoSlot,
                        todayStr = today,
                        nowMinutes = currentMinutes,
                        nowMs = nowMs
                    )
                    scheduledCount = slotted
                    val next = TimeBlockingEngine.syncTimeBlockingToAppState(
                        tbState.copy(tasks = nextTasks),
                        current,
                        nowMs
                    )
                    repository.persistFullState(next)
                }
                if (scheduledCount > 0) {
                    scheduler.scheduleAllFromRoom()
                    refreshAlarmHealth()
                }
                sendWidgetUpdateBroadcast()
            }
            val noun = if (lines.size == 1) "task" else "tasks"
            val destLabel = when {
                autoSlot && scheduledCount == lines.size -> "your day"
                autoSlot && scheduledCount > 0 -> "your day ($scheduledCount slotted)"
                else -> "Ready to place"
            }
            showToast("Captured ${lines.size} $noun into $destLabel")
            if (onComplete != null) {
                withContext(Dispatchers.Main) {
                    onComplete()
                }
            }
        }.onFailure { err ->
            showToast("Could not capture brain dump: ${err.message ?: "try again"}")
        }
    }
}

fun SanctuaryViewModel.promoteMatrixItemToTimeBlock(
    item: MatrixItem,
    currentMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
) {
    val meta = LifeToolkitEngine.inferQuickBlockMeta(item.text)
    val shouldSlotNow = item.quadrant == MatrixQuadrant.DO
    quickCreateTimeBlock(
        input = QuickCreateBlockInput(
            title = item.text,
            date = DateTimeUtils.todayStr(),
            durationMinutes = meta.durationMinutes,
            placement = if (shouldSlotNow) QuickPlacement.NEXT_FREE else QuickPlacement.UNSCHEDULED,
            category = meta.category,
            energy = meta.energy,
            reminderEnabled = shouldSlotNow
        ),
        currentMinutes = currentMinutes
    )
}

fun SanctuaryViewModel.saveDecisionToReflect(
    question: String,
    optA: String,
    optB: String,
    result: DecisionResult
) {
    val cleanTitle = question.trim().ifBlank {
        "${optA.trim().ifBlank { "Option A" }} vs ${optB.trim().ifBlank { "Option B" }}"
    }
    val text = LifeToolkitEngine.formatDecisionJournalText(cleanTitle, optA, optB, result)
    saveJournalEntry(
        text = text,
        mood = 4,
        tags = listOf("decision", "clarity"),
        title = cleanTitle,
        entryType = JournalEntryType.DAILY_REFLECTION.id,
        awardReward = true
    )
}

fun SanctuaryViewModel.setDailyWeather(weatherId: String) {
    val resolved = SelfCarePsychologyEngine.resolveWeather(weatherId)
    val today = DateTimeUtils.todayStr()
    val now = System.currentTimeMillis()
    _selectedWeatherId.value = resolved.id
    savedStateHandle["selectedWeatherId"] = resolved.id
    updateStateWithRipple(
        toastOverride = "Inner weather: ${resolved.label}",
        nowMs = now
    ) { s ->
        val nextSettings = buildJsonObject {
            s.userSettings?.forEach { (k, v) ->
                if (k != SanctuaryDepthEngine.USER_SETTING_WEATHER_ID && k != SanctuaryDepthEngine.USER_SETTING_WEATHER_DATE) {
                    put(k, v)
                }
            }
            put(SanctuaryDepthEngine.USER_SETTING_WEATHER_ID, JsonPrimitive(resolved.id))
            put(SanctuaryDepthEngine.USER_SETTING_WEATHER_DATE, JsonPrimitive(today))
        }
        val nextState = s.copy(userSettings = nextSettings)
        EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
            state = s,
            sourceHub = "today",
            actionTitle = "Inner Weather: ${resolved.label}",
            summary = resolved.shortNote,
            affectedHubs = listOf("today", "timeblocking", "reflect", "insights"),
            xpDelta = 0,
            coinsDelta = 0,
            nowMs = now,
            todayStr = today
        ) { nextState }
    }
}

fun SanctuaryViewModel.openLifeConstellation() {
    _showLifeConstellation.value = true
}

fun SanctuaryViewModel.closeLifeConstellation() {
    _showLifeConstellation.value = false
}

fun SanctuaryViewModel.openPocketWinsJar() {
    _showPocketWinsJar.value = true
}

fun SanctuaryViewModel.closePocketWinsJar() {
    _showPocketWinsJar.value = false
}

fun SanctuaryViewModel.saveCompassionToReflect(draft: SelfCompassionDraft) {
    val letter = SelfCarePsychologyEngine.buildSelfCompassionLetter(draft)
    saveJournalEntry(
        text = letter,
        mood = 4,
        tags = listOf("self-compassion", "kindness", "gratitude"),
        title = "Self-Compassion Pause",
        entryType = JournalEntryType.DAILY_REFLECTION.id,
        awardReward = true,
        toastOverride = "Saved to Reflect with warmth"
    )
}

fun SanctuaryViewModel.savePocketKindnessNote(text: String, target: String = "self") {
    val clean = text.trim()
    if (clean.isEmpty()) {
        showToast("Write a short note of kindness first")
        return
    }
    logImpactOrGoodDeed(
        title = clean,
        target = target.trim().ifBlank { "self" },
        notes = "Added from Pocket Wins Jar",
        impactRating = 4
    )
}

fun SanctuaryViewModel.openThoughtReframe() {
    _showThoughtReframe.value = true
}

fun SanctuaryViewModel.closeThoughtReframe() {
    _showThoughtReframe.value = false
}

fun SanctuaryViewModel.openEveningShutdown() {
    _showEveningShutdown.value = true
}

fun SanctuaryViewModel.closeEveningShutdown() {
    _showEveningShutdown.value = false
}

fun SanctuaryViewModel.openWarmConnectionSheet(contactId: String) {
    _activeWarmContactId.value = contactId
}

fun SanctuaryViewModel.closeWarmConnectionSheet() {
    _activeWarmContactId.value = null
}

fun SanctuaryViewModel.saveThoughtReframeToReflect(draft: ThoughtReframeDraft) {
    val text = SanctuaryDepthEngine.buildThoughtReframeEntry(draft)
    saveJournalEntry(
        text = text,
        mood = 4,
        tags = listOf("reframe", "self-compassion", "clarity"),
        title = "Thought Reframe (${draft.trap.label})",
        entryType = JournalEntryType.DAILY_REFLECTION.id,
        awardReward = true,
        toastOverride = "Saved balanced reframe to Reflect"
    )
}

fun SanctuaryViewModel.saveEveningShutdownToReflect(
    gratitudes: List<String>,
    carriedTitles: List<String>,
    releasedTitles: List<String>,
    closingNote: String
) {
    val text = SanctuaryDepthEngine.buildEveningShutdownEntry(
        gratitudes = gratitudes,
        carriedTitles = carriedTitles,
        releasedTitles = releasedTitles,
        closingIntention = closingNote
    )
    saveJournalEntry(
        text = text,
        mood = 4,
        tags = listOf("evening-closure", "gratitude", "rest"),
        title = "Evening Closure",
        entryType = JournalEntryType.EVENING_WIND_DOWN.id,
        awardReward = true,
        toastOverride = "Day gently sealed — rest well tonight"
    )
}

fun SanctuaryViewModel.carryBlockToTomorrow(blockId: String) {
    val today = DateTimeUtils.todayStr()
    rescheduleTimeBlock(blockId, RescheduleTarget.Tomorrow(todayStr = today))
}
