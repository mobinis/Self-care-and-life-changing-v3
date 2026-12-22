package com.selfcarehero.nativeapp.ui.screens

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EnglishFlagshipCurriculumCatalog
import com.selfcarehero.nativeapp.domain.EnglishLessonSpec
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioEngine
import com.selfcarehero.nativeapp.domain.EnglishPracticeStudioState
import com.selfcarehero.nativeapp.domain.EnglishStudioSummarySnapshot
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.TtsPlaybackAvailability
import com.selfcarehero.nativeapp.ui.VoiceCaptureAvailability
import com.selfcarehero.nativeapp.ui.VoiceCaptureCapabilityInspector
import com.selfcarehero.nativeapp.ui.advanceEnglishScenarioTurn
import com.selfcarehero.nativeapp.ui.components.CairnCard
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnProgressTrack
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSectionTitle
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnStatPill
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.components.CairnTagBadge
import com.selfcarehero.nativeapp.ui.logEnglishRealWorldApplication
import com.selfcarehero.nativeapp.ui.logEnglishSpeakingPractice
import com.selfcarehero.nativeapp.ui.openEnglishLesson
import com.selfcarehero.nativeapp.ui.openEnglishScenario
import com.selfcarehero.nativeapp.ui.practiceEnglishPlaybook
import com.selfcarehero.nativeapp.ui.resetEnglishScenario
import com.selfcarehero.nativeapp.ui.reviewEnglishMistakeItem
import com.selfcarehero.nativeapp.ui.setEnglishSpeechRate
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EnglishSpeakingStudioContent(
    appState: AppState,
    studio: EnglishPracticeStudioState,
    activeLesson: EnglishLessonSpec,
    ttsAvailability: TtsPlaybackAvailability,
    isTtsSpeaking: Boolean,
    onSpeakText: (String, Float) -> Boolean,
    onStopSpeak: () -> Unit,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val context = LocalContext.current
    val lowEnergy = appState.lowEnergyMode || appState.mvdModeEnabled == true
    val voiceStatus = remember(context) { VoiceCaptureCapabilityInspector.inspect(context) }

    val defaultSeconds = if (lowEnergy) activeLesson.speakingCue.lowEnergySeconds else activeLesson.speakingCue.targetSeconds
    var targetDurationSeconds by rememberSaveable(activeLesson.id, lowEnergy) {
        mutableIntStateOf(defaultSeconds)
    }
    var remainingSeconds by rememberSaveable(activeLesson.id, lowEnergy) {
        mutableIntStateOf(defaultSeconds)
    }
    var timerRunning by rememberSaveable(activeLesson.id) { mutableStateOf(false) }
    var elapsedSeconds by rememberSaveable(activeLesson.id) { mutableIntStateOf(0) }
    var usedAudioModel by rememberSaveable(activeLesson.id) { mutableStateOf(false) }
    var draftText by rememberSaveable(activeLesson.id) { mutableStateOf("") }
    var showDraftFeedback by rememberSaveable(activeLesson.id) { mutableStateOf(false) }
    var pacingScore by rememberSaveable(activeLesson.id) { mutableIntStateOf(3) }
    var clarityScore by rememberSaveable(activeLesson.id) { mutableIntStateOf(3) }
    var pauseScore by rememberSaveable(activeLesson.id) { mutableIntStateOf(3) }
    var flagDifficult by rememberSaveable(activeLesson.id) { mutableStateOf(false) }
    var submissionId by rememberSaveable(activeLesson.id) {
        mutableStateOf(DateTimeUtils.nextUniqueId("spk_sub", System.currentTimeMillis()))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        timerRunning = false
        onStopSpeak()
    }

    LaunchedEffect(timerRunning, targetDurationSeconds) {
        if (!timerRunning) return@LaunchedEffect
        val startMonoMs = SystemClock.elapsedRealtime()
        val startRemaining = remainingSeconds
        while (timerRunning && remainingSeconds > 0) {
            delay(250L)
            val deltaSecs = ((SystemClock.elapsedRealtime() - startMonoMs) / 1000L).toInt().coerceAtLeast(0)
            val nextRem = (startRemaining - deltaSecs).coerceAtLeast(0)
            if (nextRem != remainingSeconds) {
                remainingSeconds = nextRem
                elapsedSeconds = (targetDurationSeconds - nextRem).coerceAtLeast(1)
            }
            if (nextRem == 0) {
                timerRunning = false
            }
        }
    }

    val learnPal = style.categoryPalette("learning")
    val draftFeedback = remember(draftText, showDraftFeedback, activeLesson.id) {
        if (showDraftFeedback) EnglishPracticeStudioEngine.evaluateSpokenDraftText(draftText, activeLesson)
        else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Lesson context selector strip
        CairnCard(borderColor = learnPal.border) {
            CairnSectionTitle(
                title = "Speaking Practice Studio",
                subtitle = activeLesson.title,
                categoryKey = "learning",
                icon = CairnIcons.Volume2,
                badgeText = if (lowEnergy) "Low-Energy ${defaultSeconds}s" else "${targetDurationSeconds}s Drill"
            )
            Text(
                text = activeLesson.speakingCue.promptTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(30 to "30s Quick", 60 to "60s Steady", 90 to "90s Deep").forEach { (secs, label) ->
                    CairnSelectChip(
                        label = label,
                        selected = targetDurationSeconds == secs,
                        onClick = {
                            timerRunning = false
                            targetDurationSeconds = secs
                            remainingSeconds = secs
                            elapsedSeconds = 0
                        },
                        categoryKey = "learning"
                    )
                }
            }

            // Monotonic Countdown Clock
            CairnSunkenBox(borderColor = learnPal.border) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (remainingSeconds == 0) "Target Reached" else "Speaking Countdown",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                        val minsPart = remainingSeconds / 60
                        val secsPart = remainingSeconds % 60
                        Text(
                            text = "%02d:%02d".format(minsPart, secsPart),
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = CairnMonoFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = if (timerRunning) style.emberText else style.text
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CairnPrimaryButton(
                            onClick = {
                                if (remainingSeconds == 0) {
                                    remainingSeconds = targetDurationSeconds
                                }
                                timerRunning = !timerRunning
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = if (timerRunning) CairnIcons.Pause else CairnIcons.Play,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (timerRunning) "Pause" else "Start")
                        }
                        CairnSecondaryButton(
                            onClick = {
                                timerRunning = false
                                remainingSeconds = targetDurationSeconds
                                elapsedSeconds = 0
                                submissionId = DateTimeUtils.nextUniqueId("spk_sub", System.currentTimeMillis())
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Reset")
                        }
                    }
                }
                val progFrac = if (targetDurationSeconds > 0) {
                    ((targetDurationSeconds - remainingSeconds).toFloat() / targetDurationSeconds.toFloat()).coerceIn(0f, 1f)
                } else 0f
                CairnProgressTrack(
                    progress = progFrac,
                    categoryKey = "learning",
                    height = 5.dp,
                    contentDescriptionText = "Speaking countdown progress"
                )
            }
        }

        // Model Phrase Audio Playback (Offline TTS with graceful fallback)
        CairnCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Model Lines & Pronunciation Rhythm",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.weight(1f).semantics { heading() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CairnSelectChip(
                        label = "0.85x Slow",
                        selected = studio.preferredSpeechRate < 0.95f,
                        onClick = { viewModel.setEnglishSpeechRate(0.85f) },
                        categoryKey = "learning"
                    )
                    CairnSelectChip(
                        label = "1.0x Normal",
                        selected = studio.preferredSpeechRate >= 0.95f,
                        onClick = { viewModel.setEnglishSpeechRate(1.0f) },
                        categoryKey = "learning"
                    )
                }
            }

            if (ttsAvailability == TtsPlaybackAvailability.UNAVAILABLE) {
                CairnSunkenBox(borderColor = style.lineStrong) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(CairnIcons.VolumeX, contentDescription = null, tint = style.text2, modifier = Modifier.size(16.dp))
                        Text(
                            text = "Device speech synthesizer unavailable — follow the stress and pause cues aloud cleanly on your own.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }
            }

            activeLesson.speakingCue.modelLines.forEachIndexed { idx, line ->
                CairnSunkenBox {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "\"$line\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = style.text,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        CairnSecondaryButton(
                            onClick = {
                                if (isTtsSpeaking) {
                                    onStopSpeak()
                                } else {
                                    if (onSpeakText(line, studio.preferredSpeechRate)) {
                                        usedAudioModel = true
                                    }
                                }
                            },
                            enabled = ttsAvailability == TtsPlaybackAvailability.READY,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = if (isTtsSpeaking) CairnIcons.Square else CairnIcons.Volume2,
                                contentDescription = "Play model phrase ${idx + 1}",
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isTtsSpeaking) "Stop" else "Listen", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Text(
                text = "Stress cue: ${activeLesson.speakingCue.stressNote}",
                style = MaterialTheme.typography.bodySmall,
                color = learnPal.ink
            )
            Text(
                text = "Rhythm tip: ${activeLesson.speakingCue.rhythmTip}",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }

        // Honest Voice / Microphone Capability Status Banner
        CairnCard(
            color = if (voiceStatus.availability == VoiceCaptureAvailability.READY) style.okSoft else style.surface,
            borderColor = style.lineStrong
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = CairnIcons.ShieldCheck,
                    contentDescription = null,
                    tint = if (voiceStatus.availability == VoiceCaptureAvailability.READY) style.ok else style.emberText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = voiceStatus.headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text
                )
            }
            Text(
                text = voiceStatus.detail,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
        }

        // Written Draft Structure & Clarity Feedback (Honest offline text analysis)
        CairnCard {
            Text(
                text = "Optional Draft & Structure Check",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Type what you said (or plan to say) to inspect sentence length, natural hooks, and connector traps. This checks written phrasing only — never spoken audio.",
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            OutlinedTextField(
                value = draftText,
                onValueChange = {
                    draftText = it
                    showDraftFeedback = false
                },
                label = { Text("Your spoken response draft (optional)") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CairnSecondaryButton(
                    onClick = { showDraftFeedback = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Check Structure")
                }
                if (ttsAvailability == TtsPlaybackAvailability.READY && draftText.isNotBlank()) {
                    CairnSecondaryButton(
                        onClick = { onSpeakText(draftText, studio.preferredSpeechRate) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.Volume2, contentDescription = "Hear draft aloud", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Hear It")
                    }
                }
            }
            if (draftFeedback != null) {
                CairnSunkenBox(
                    borderColor = if (draftFeedback.passedStructureCheck) style.ok.copy(alpha = 0.45f) else style.ember.copy(alpha = 0.45f),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    CairnTagBadge(
                        text = draftFeedback.label,
                        isEmber = !draftFeedback.passedStructureCheck
                    )
                    draftFeedback.strengths.forEach { s ->
                        Text(text = "• $s", style = MaterialTheme.typography.bodySmall, color = style.text)
                    }
                    draftFeedback.suggestions.forEach { tip ->
                        Text(text = "Tip: $tip", style = MaterialTheme.typography.bodySmall, color = style.emberText)
                    }
                    Text(
                        text = draftFeedback.disclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text3
                    )
                }
            }
        }

        // Behavioral Self-Check Rubric & Save Practice Log
        CairnCard {
            Text(
                text = "Post-Speaking Self-Check",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.text,
                modifier = Modifier.semantics { heading() }
            )
            activeLesson.speakingCue.checklistPrompts.forEach { check ->
                Text(text = "• $check", style = MaterialTheme.typography.bodySmall, color = style.text2)
            }
            SpeakingRatingRow("Pacing (Unhurried)", pacingScore) { pacingScore = it }
            SpeakingRatingRow("Clarity (Key Words)", clarityScore) { clarityScore = it }
            SpeakingRatingRow("Pause Control", pauseScore) { pauseScore = it }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(style.smallCorner))
                    .clickable(role = Role.Checkbox) { flagDifficult = !flagDifficult }
                    .padding(vertical = 4.dp)
            ) {
                Checkbox(checked = flagDifficult, onCheckedChange = { flagDifficult = it })
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Mark tricky for spaced review later",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text
                )
            }

            val minSpeakSecs = if (lowEnergy) 1 else EnglishPracticeStudioEngine.MIN_VALID_SPEAKING_SECONDS
            val canSaveSpeaking = elapsedSeconds >= minSpeakSecs
            if (!canSaveSpeaking) {
                Text(
                    text = "Start the countdown and speak for at least ${minSpeakSecs}s before saving — Cairn never logs fabricated minutes.",
                    style = MaterialTheme.typography.labelSmall,
                    color = style.emberText
                )
            }
            CairnPrimaryButton(
                onClick = {
                    val saved = viewModel.logEnglishSpeakingPractice(
                        lessonId = activeLesson.id,
                        promptTitle = activeLesson.speakingCue.promptTitle,
                        durationSeconds = elapsedSeconds,
                        lowEnergyAdapted = lowEnergy,
                        usedModelAudio = usedAudioModel,
                        micCapabilityStatus = voiceStatus.statusCode,
                        spokenDraftText = draftText,
                        selfCheckPacing = pacingScore,
                        selfCheckClarity = clarityScore,
                        selfCheckPauseControl = pauseScore,
                        flagDifficultForReview = flagDifficult,
                        clientSubmissionId = submissionId
                    )
                    if (saved) {
                        timerRunning = false
                        elapsedSeconds = 0
                        remainingSeconds = targetDurationSeconds
                        submissionId = DateTimeUtils.nextUniqueId("spk_sub", System.currentTimeMillis())
                    }
                },
                enabled = canSaveSpeaking,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Icon(CairnIcons.CheckCircle2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save Speaking Session")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeakingRatingRow(
    label: String,
    value: Int,
    onSelect: (Int) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "$label · $value/5",
            style = MaterialTheme.typography.labelMedium,
            color = style.text2
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..5).forEach { rating ->
                CairnSelectChip(
                    label = "$rating",
                    selected = value == rating,
                    onClick = { onSelect(rating) },
                    categoryKey = "learning"
                )
            }
        }
    }
}

@Composable
internal fun EnglishConversationScenariosContent(
    studio: EnglishPracticeStudioState,
    ttsAvailability: TtsPlaybackAvailability,
    onSpeakText: (String, Float) -> Boolean,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val activeScenario = remember(studio.activeScenarioId) {
        EnglishFlagshipCurriculumCatalog.scenarioById(studio.activeScenarioId)
            ?: EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS.first()
    }
    val progress = studio.scenarioProgressById[activeScenario.id]
    val currentTurnIdx = (progress?.currentTurnIndex ?: 0).coerceAtLeast(0)
    val isCompletedView = currentTurnIdx >= activeScenario.turns.size
    var lastOutcomeHeadline by rememberSaveable(activeScenario.id) { mutableStateOf("") }
    var lastOutcomeDetail by rememberSaveable(activeScenario.id) { mutableStateOf("") }
    var lastOutcomeStrong by rememberSaveable(activeScenario.id) { mutableStateOf(false) }
    var customReplyDraft by rememberSaveable(activeScenario.id, currentTurnIdx) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Horizontal picker of all 12 scenarios
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(EnglishFlagshipCurriculumCatalog.CONVERSATION_SCENARIOS, key = { it.id }) { sc ->
                val done = (studio.scenarioProgressById[sc.id]?.completedCount ?: 0) > 0
                val label = if (done) "${sc.title} ✓" else sc.title
                CairnSelectChip(
                    label = label,
                    selected = sc.id == activeScenario.id,
                    onClick = {
                        lastOutcomeHeadline = ""
                        lastOutcomeDetail = ""
                        viewModel.openEnglishScenario(sc.id)
                    },
                    categoryKey = "relationships"
                )
            }
        }

        val relPal = style.categoryPalette("relationships")
        CairnCard(borderColor = relPal.border) {
            CairnSectionTitle(
                title = activeScenario.title,
                subtitle = "${activeScenario.category} · ${activeScenario.difficultyLabel}",
                categoryKey = "relationships",
                icon = CairnIcons.HeartHandshake,
                badgeText = "Turn ${minOf(currentTurnIdx + 1, activeScenario.turns.size)}/${activeScenario.turns.size}"
            )
            Text(
                text = activeScenario.contextSummary,
                style = MaterialTheme.typography.bodySmall,
                color = style.text2
            )
            if (activeScenario.conversationalObjective.isNotBlank()) {
                Text(
                    text = "Goal: ${activeScenario.conversationalObjective}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = relPal.ink
                )
            }

            if (lastOutcomeHeadline.isNotBlank()) {
                CairnSunkenBox(
                    borderColor = if (lastOutcomeStrong) style.ok.copy(alpha = 0.5f) else style.ember.copy(alpha = 0.5f),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(
                        text = lastOutcomeHeadline,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (lastOutcomeStrong) style.ok else style.emberText
                    )
                    Text(
                        text = lastOutcomeDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                }
            }

            if (isCompletedView) {
                CairnSunkenBox(borderColor = style.ok.copy(alpha = 0.5f)) {
                    Text(
                        text = "Conversation Complete!",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.ok
                    )
                    Text(
                        text = "Core takeaway: ${activeScenario.takeawayRule}",
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text
                    )
                    Text(
                        text = "Completed ${progress?.completedCount ?: 1} time(s).",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                        color = style.text2
                    )
                    CairnPrimaryButton(
                        onClick = {
                            lastOutcomeHeadline = ""
                            lastOutcomeDetail = ""
                            viewModel.resetEnglishScenario(activeScenario.id)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(CairnIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Replay Scenario")
                    }
                }
            } else {
                val turn = activeScenario.turns[currentTurnIdx]
                CairnSunkenBox(borderColor = relPal.border) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${turn.speakerName} says:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = relPal.ink
                        )
                        if (ttsAvailability == TtsPlaybackAvailability.READY) {
                            CairnSecondaryButton(
                                onClick = { onSpeakText(turn.speakerLine, studio.preferredSpeechRate) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(CairnIcons.Volume2, contentDescription = "Hear speaker", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Hear", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Text(
                        text = "\"${turn.speakerLine}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = style.text
                    )
                    Text(
                        text = "Cue: ${turn.listenerCue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text2
                    )
                }

                Text(
                    text = "Choose how you respond:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                turn.choices.forEach { choice ->
                    Surface(
                        shape = RoundedCornerShape(style.controlCorner),
                        color = style.surface,
                        border = BorderStroke(1.dp, style.lineStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(style.controlCorner))
                            .clickable(role = Role.Button) {
                                val outcome = viewModel.advanceEnglishScenarioTurn(
                                    scenarioId = activeScenario.id,
                                    choiceId = choice.id
                                )
                                lastOutcomeHeadline = outcome.feedbackHeadline
                                lastOutcomeDetail = outcome.feedbackDetail
                                lastOutcomeStrong = outcome.isStrongMove
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = choice.spokenText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = style.text
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = customReplyDraft,
                    onValueChange = { customReplyDraft = it },
                    label = { Text("Or type your own spoken reply for structure feedback") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                CairnSecondaryButton(
                    onClick = {
                        if (customReplyDraft.isNotBlank()) {
                            val outcome = viewModel.advanceEnglishScenarioTurn(
                                scenarioId = activeScenario.id,
                                choiceId = null,
                                customDraft = customReplyDraft
                            )
                            lastOutcomeHeadline = outcome.feedbackHeadline
                            lastOutcomeDetail = outcome.feedbackDetail
                            lastOutcomeStrong = outcome.isStrongMove
                            customReplyDraft = ""
                        }
                    },
                    enabled = customReplyDraft.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Submit Custom Reply")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EnglishReviewAndPlaybooksContent(
    studio: EnglishPracticeStudioState,
    summary: EnglishStudioSummarySnapshot,
    todayStr: String,
    ttsAvailability: TtsPlaybackAvailability,
    onSpeakText: (String, Float) -> Boolean,
    viewModel: SanctuaryViewModel
) {
    val style = LocalSanctuaryStyle.current
    val clipboard = LocalClipboardManager.current
    val dueReviews = remember(studio.reviewQueue, todayStr) {
        EnglishPracticeStudioEngine.getDueReviewItems(studio, todayStr)
    }
    var playbookCatFilter by rememberSaveable { mutableStateOf("all") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Spaced Review & Mistake Retention Queue
        CairnCard {
            CairnSectionTitle(
                title = "Spaced Review & Difficult Items",
                subtitle = "${dueReviews.size} due today · ${studio.reviewQueue.count { !it.resolved }} total active",
                categoryKey = "joy",
                icon = CairnIcons.Brain,
                badgeText = "${dueReviews.size} due"
            )
            if (dueReviews.isEmpty()) {
                Text(
                    text = "No difficult phrases or missed exercises due right now. Practice lessons or mark tricky speaking prompts to build your retention deck.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                dueReviews.take(6).forEach { rev ->
                    var retryNote by rememberSaveable(rev.id) { mutableStateOf("") }
                    CairnSunkenBox(borderColor = style.ember.copy(alpha = 0.45f)) {
                        Text(
                            text = rev.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text
                        )
                        Text(
                            text = rev.promptText,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Text(
                            text = "Guidance: ${rev.expectedGuidance}",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.ok
                        )
                        OutlinedTextField(
                            value = retryNote,
                            onValueChange = { retryNote = it },
                            label = { Text("Retry response cleanly (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1 to "Again", 3 to "Hard", 4 to "Good", 5 to "Easy").forEach { (grade, lbl) ->
                                CairnSecondaryButton(
                                    onClick = { viewModel.reviewEnglishMistakeItem(rev.id, grade, retryNote) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (EnglishFlagshipCurriculumCatalog.lessonById(rev.sourceId) != null) {
                                CairnSelectChip(
                                    label = "Open Lesson",
                                    selected = false,
                                    onClick = { viewModel.openEnglishLesson(rev.sourceId, "lesson") },
                                    categoryKey = "learning"
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Evidence-Based Communication Competencies & Weak Areas
        CairnCard {
            CairnSectionTitle(
                title = "Communication Evidence & Focus Areas",
                subtitle = "Stages grow strictly from completed lessons, drills & dialogues",
                categoryKey = "learning",
                icon = CairnIcons.TrendingUp
            )
            summary.dimensionCompetencies.forEach { comp ->
                CairnSunkenBox(
                    borderColor = if (comp.isWeakArea) style.ember.copy(alpha = 0.5f) else style.line
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = comp.dimension.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text,
                            modifier = Modifier.weight(1f)
                        )
                        CairnTagBadge(
                            text = if (comp.isWeakArea) "Needs Review" else comp.evidenceStage,
                            isEmber = comp.isWeakArea
                        )
                    }
                    Text(
                        text = comp.evidenceSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                }
            }
        }

        // 2b. Log Real-World Conversation Application (drives Applied -> Consistent mastery!)
        CairnCard {
            var appContext by rememberSaveable { mutableStateOf("Everyday chat") }
            var appNote by rememberSaveable { mutableStateOf("") }
            var appConfidence by rememberSaveable { mutableIntStateOf(3) }
            CairnSectionTitle(
                title = "Log Real-World Practice (${studio.realWorldApplications.size})",
                subtitle = "Using phrases outside the app turns Practised into Applied & Consistent",
                categoryKey = "relationships",
                icon = CairnIcons.CheckCircle2
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Everyday chat", "Work call", "Café / shop", "Phone call", "Group Q&A").forEach { ctx ->
                    CairnSelectChip(
                        label = ctx,
                        selected = appContext == ctx,
                        onClick = { appContext = ctx },
                        categoryKey = "relationships"
                    )
                }
            }
            OutlinedTextField(
                value = appNote,
                onValueChange = { appNote = it.take(400) },
                label = { Text("What did you say & how did it feel?") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            SpeakingRatingRow("Comfort in the moment", appConfidence) { appConfidence = it }
            CairnPrimaryButton(
                onClick = {
                    val logged = viewModel.logEnglishRealWorldApplication(
                        lessonId = studio.activeLessonId,
                        contextLabel = appContext,
                        outcomeNote = appNote,
                        confidenceRating = appConfidence
                    )
                    if (logged) appNote = ""
                },
                enabled = appNote.trim().length >= 4,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Log Real-World Rep")
            }
            if (studio.realWorldApplications.isNotEmpty()) {
                studio.realWorldApplications.take(4).forEach { entry ->
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = entry.contextLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "${entry.dateStr} · ${entry.confidenceRating}/5",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                        Text(
                            text = entry.outcomeNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                    }
                }
            }
        }

        // 3. Real-Life Playbook Scripts Library (all 16 scripts ported cleanly)
        CairnCard {
            CairnSectionTitle(
                title = "Real-Life Playbook Scripts (16)",
                subtitle = "${studio.completedPlaybookIds.size}/16 practised · Spoken scripts for boundaries, care & calm",
                categoryKey = "relationships",
                icon = CairnIcons.BookOpen
            )
            val catOptions = remember {
                listOf("all" to "All") + EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES
                    .map { it.categoryId to it.categoryLabel }
                    .distinctBy { it.first }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(catOptions, key = { it.first }) { (cid, lbl) ->
                    CairnSelectChip(
                        label = lbl,
                        selected = playbookCatFilter == cid,
                        onClick = { playbookCatFilter = cid },
                        categoryKey = "relationships"
                    )
                }
            }
            val visiblePlaybooks = remember(playbookCatFilter) {
                if (playbookCatFilter == "all") EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES
                else EnglishFlagshipCurriculumCatalog.PLAYBOOK_GUIDES.filter { it.categoryId == playbookCatFilter }
            }
            visiblePlaybooks.forEach { pb ->
                val isPractised = pb.id in studio.completedPlaybookIds
                CairnSunkenBox(borderColor = if (isPractised) style.ok.copy(alpha = 0.45f) else style.line) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = pb.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text
                            )
                            Text(
                                text = "${pb.categoryLabel} · ${pb.durationMinutes}m",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                        if (isPractised) {
                            CairnTagBadge(text = "Practised", isEmber = false)
                        }
                    }
                    Text(
                        text = pb.whenToUse,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.text2
                    )
                    pb.scripts.forEach { script ->
                        Surface(
                            shape = RoundedCornerShape(style.smallCorner),
                            color = style.bg,
                            border = BorderStroke(1.dp, style.line),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = script.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.emberText
                                )
                                Text(
                                    text = "\"${script.text}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = style.text
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (ttsAvailability == TtsPlaybackAvailability.READY) {
                                        CairnSecondaryButton(
                                            onClick = { onSpeakText(script.text, studio.preferredSpeechRate) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(CairnIcons.Volume2, contentDescription = "Hear script", modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Hear", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    CairnSecondaryButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(script.text))
                                            viewModel.showToast("Copied '${script.label}'")
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(CairnIcons.Copy, contentDescription = "Copy script", modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CairnSecondaryButton(
                            onClick = { viewModel.practiceEnglishPlaybook(pb.id, saveToRecall = false) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text(if (isPractised) "Re-Practise" else "Mark Practised", style = MaterialTheme.typography.labelSmall)
                        }
                        CairnSecondaryButton(
                            onClick = { viewModel.practiceEnglishPlaybook(pb.id, saveToRecall = true) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("+ Recall Card", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // 4. Speaking Practice History Log
        CairnCard {
            CairnSectionTitle(
                title = "Speaking Practice History (${studio.speakingHistory.size})",
                subtitle = "${summary.totalSpeakingMinutes} total minutes practiced aloud",
                categoryKey = "learning",
                icon = CairnIcons.Clock
            )
            if (studio.speakingHistory.isEmpty()) {
                Text(
                    text = "No speaking drills logged yet. Open the Speak tab to run your first 30–60s practice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
            } else {
                studio.speakingHistory.take(10).forEach { rec ->
                    CairnSunkenBox {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = rec.promptTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = style.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            Text(
                                text = "${rec.dateStr} · ${rec.durationSeconds}s",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                                color = style.text2
                            )
                        }
                        Text(
                            text = "Self-check: Pacing ${rec.selfCheckPacing}/5 · Clarity ${rec.selfCheckClarity}/5 · Pauses ${rec.selfCheckPauseControl}/5",
                            style = MaterialTheme.typography.labelSmall,
                            color = style.text2
                        )
                        if (rec.draftFeedbackSummary.isNotBlank()) {
                            Text(
                                text = "Draft note: ${rec.draftFeedbackSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = style.emberText
                            )
                        }
                    }
                }
            }
        }
    }
}
