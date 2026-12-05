package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BreathPhase
import com.selfcarehero.nativeapp.domain.BreathProtocolEngine
import com.selfcarehero.nativeapp.domain.BreathTechniqueId
import com.selfcarehero.nativeapp.domain.CopilotRecommendation
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.FocusSessionOutcome
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.theme.CairnStatusPass
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionSpeedDialSheet(
    onDismiss: () -> Unit,
    onOpenQuickAdd: () -> Unit,
    onNavigate: (SanctuaryRoute, GrowthHub?) -> Unit,
    onOpenAlarmHealth: () -> Unit = { onNavigate(SanctuaryRoute.REMINDERS, null) },
    onOpenBreathPacer: () -> Unit,
    onOpenFocusTimer: () -> Unit,
    onOpenCopilot: () -> Unit,
    onOpenBackupHub: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Button(
                onClick = { onDismiss(); onOpenQuickAdd() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Universal Quick Add (Task, Block, Goal, Habit)", fontWeight = FontWeight.SemiBold)
            }

            val gridItems = listOf(
                Triple("Time Block", "Plan schedule slots") { onNavigate(SanctuaryRoute.TIME_BLOCK, null) },
                Triple("Life Systems", "Minimum & recovery plans") { onNavigate(SanctuaryRoute.GROWTH, GrowthHub.SYSTEMS) },
                Triple("Feynman Recall", "Active recall practice") { onNavigate(SanctuaryRoute.GROWTH, GrowthHub.RECALL) },
                Triple("Domains & Skills", "Practice & skill trees") { onNavigate(SanctuaryRoute.GROWTH, GrowthHub.DOMAINS) },
                Triple("Focus Timer", "Live Pomodoro sprint") { onOpenFocusTimer() },
                Triple("Reflect & Journal", "Mood & weekly review") { onNavigate(SanctuaryRoute.REFLECT, null) },
                Triple("Offline Copilot", "Schedule & XP helper") { onOpenCopilot() },
                Triple("Breath Pacer", "Cyclic Sigh & Box") { onOpenBreathPacer() },
                Triple("Alarm Health", "10s test & 1-tap fixes") { onOpenAlarmHealth() },
                Triple("Urge Surfing", "Ride wave & pause") { onNavigate(SanctuaryRoute.URGE, null) },
                Triple("Log Workout", "Calisthenics & reps") { onNavigate(SanctuaryRoute.GROWTH, GrowthHub.BODY) },
                Triple("Alarms & Alerts", "Hard & adaptive rules") { onNavigate(SanctuaryRoute.REMINDERS, null) },
                Triple("Backup & Sync", "SAF .scb & JSON") { onOpenBackupHub() },
                Triple("Plugins & Studio", "Add-ons & visual builder") { onNavigate(SanctuaryRoute.PLUGINS, null) },
                Triple("Settings", "Theme, PIN & MVD") { onNavigate(SanctuaryRoute.SETTINGS, null) }
            )

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                gridItems.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (title, sub, action) ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(role = Role.Button) {
                                        onDismiss()
                                        action()
                                    }
                                    .semantics(mergeDescendants = true) {
                                        role = Role.Button
                                        contentDescription = "$title: $sub"
                                    },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathPacerModal(
    onDismiss: () -> Unit,
    onCompletedCycle: () -> Unit = {}
) {
    var selectedTechnique by remember { mutableStateOf(BreathTechniqueId.SIGH) }
    var running by remember { mutableStateOf(true) }
    var stepState by remember { mutableStateOf(BreathProtocolEngine.createInitialBreathState(BreathTechniqueId.SIGH)) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    val protocol = BreathProtocolEngine.getBreathProtocol(selectedTechnique)

    val style = LocalSanctuaryStyle.current
    val targetScale = when {
        style.reducedMotion -> 1.0f
        stepState.phase == BreathPhase.INHALE || stepState.phase == BreathPhase.TOP_UP_INHALE || stepState.phase == BreathPhase.HOLD -> 1.25f
        else -> 0.85f
    }
    val circleScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (style.reducedMotion) snap() else tween(900),
        label = "breath"
    )

    LaunchedEffect(running, selectedTechnique) {
        while (running) {
            delay(1000L)
            elapsedSec++
            val tick = BreathProtocolEngine.tickBreathState(stepState, selectedTechnique)
            stepState = tick.nextState
            if (tick.cycleCompleted && tick.nextState.cyclesCompleted % 3 == 0) {
                onCompletedCycle()
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    protocol.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    BreathTechniqueId.entries.forEach { tech ->
                        val spec = BreathProtocolEngine.getBreathProtocol(tech)
                        FilterChip(
                            selected = selectedTechnique == tech,
                            onClick = {
                                selectedTechnique = tech
                                stepState = BreathProtocolEngine.createInitialBreathState(tech)
                                elapsedSec = 0
                            },
                            label = { Text(spec.shortLabel, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(circleScale)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        .semantics(mergeDescendants = true) {
                            liveRegion = LiveRegionMode.Polite
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stepState.phase.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${stepState.secondsRemaining}s", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Text(
                    text = protocol.timingLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(protocol.citation, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(protocol.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    text = "Cycles completed: ${stepState.cyclesCompleted} • Elapsed: ${elapsedSec}s",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { running = !running }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (running) "Pause" else "Resume")
                    }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusSessionModal(
    initialTitle: String = "Deep Focus Sprint",
    linkedBlockId: String?,
    onDismiss: () -> Unit,
    onFinishFocus: (blockId: String?, actualMinutes: Int, title: String, targetMinutes: Int, outcome: String) -> Unit,
    activeTimer: ActiveTimeBlockTimerSession? = null,
    shortRestDefaultMinutes: Int = 5,
    longRestDefaultMinutes: Int = 15,
    onStartPersisted: ((blockId: String?, title: String, targetMinutes: Int) -> Unit)? = null,
    onPausePersisted: (() -> Unit)? = null,
    onResumePersisted: (() -> Unit)? = null,
    onStartRestPersisted: ((restKind: String, restMinutes: Int) -> Unit)? = null,
    onResumeWorkFromRest: (() -> Unit)? = null,
    onExtendPersisted: ((extraMinutes: Int) -> Unit)? = null,
    onSwitchSmallerPersisted: ((smallerMinutes: Int, smallerTitle: String?) -> Unit)? = null,
    onLogInterruptionPersisted: ((reason: String, pauseTimer: Boolean) -> Unit)? = null,
    onFinishPersisted: ((outcomeOverride: String?, notes: String?) -> Unit)? = null,
    onCancelPersisted: (() -> Unit)? = null
) {
    val presets = XpAndStreakEngine.FOCUS_PRESET_CONFIGS.values.toList()
    var selectedPresetKey by remember { mutableStateOf("pomodoro") }
    var targetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    var sessionTitle by remember { mutableStateOf(initialTitle) }
    var selectedOutcome by remember { mutableStateOf(FocusSessionOutcome.COMPLETED) }
    var customRestMinutesStr by remember { mutableStateOf("10") }
    var showInterruptionBox by remember { mutableStateOf(false) }
    var interruptionNote by remember { mutableStateOf("") }
    var sessionNotes by remember { mutableStateOf(activeTimer?.notes ?: "") }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val activePersisted = activeTimer?.takeIf { it.phase != "ended" }

    LaunchedEffect(running, activePersisted?.sessionId, activePersisted?.phase) {
        if (activePersisted != null) {
            while (true) {
                nowEpochMs = System.currentTimeMillis()
                delay(1000L)
            }
        } else {
            while (running && remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            }
            if (running && remainingSeconds == 0) {
                running = false
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Work & Rest Timer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() }
                )

                if (activePersisted != null && onFinishPersisted != null) {
                    val snap = remember(activePersisted, nowEpochMs) {
                        TimeBlockTimerEngine.computeSnapshot(activePersisted, nowEpochMs)
                    }
                    if (activePersisted.recoveredFromRestart) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, CairnStatusWarn),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Recovered persisted session cleanly after restart.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Text(
                        text = activePersisted.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${snap.phaseLabel} · ${activePersisted.activeVariant.replaceFirstChar { it.uppercase() }} scope",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (snap.phase == "paused") CairnStatusWarn else MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = snap.formattedRemaining,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (snap.phase == "paused") CairnStatusWarn else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )

                    // Strictly separate Work | Paused | Rest | Total readouts
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TimerMetricBox("Work", snap.formattedWork, Modifier.weight(1f))
                        TimerMetricBox("Paused", snap.formattedPaused, Modifier.weight(1f))
                        TimerMetricBox("Rest", snap.formattedRest, Modifier.weight(1f))
                        TimerMetricBox("Total", snap.formattedTotal, Modifier.weight(1f))
                    }
                    Text(
                        text = "Paused time is excluded from work totals. Extensions only happen when tapped.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        when (snap.phase) {
                            "paused" -> Button(
                                onClick = { onResumePersisted?.invoke() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Resume")
                            }
                            "short_rest", "long_rest", "custom_rest" -> Button(
                                onClick = { onResumeWorkFromRest?.invoke() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Back to Work")
                            }
                            else -> Button(
                                onClick = { onPausePersisted?.invoke() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Pause, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Pause")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onFinishPersisted("completed", sessionNotes.ifBlank { null })
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Finish") }
                    }

                    Text("Explicit Extensions & Scope", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(5, 10, 15).forEach { ext ->
                            OutlinedButton(
                                onClick = { onExtendPersisted?.invoke(ext) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text("+${ext}m", fontSize = 11.sp) }
                        }
                        OutlinedButton(
                            onClick = { onSwitchSmallerPersisted?.invoke(15, null) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Smaller 15m step", fontSize = 11.sp) }
                    }

                    Text("Rest Intervals", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onStartRestPersisted?.invoke("short_rest", shortRestDefaultMinutes) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Short (${shortRestDefaultMinutes}m)", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = { onStartRestPersisted?.invoke("long_rest", longRestDefaultMinutes) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Long (${longRestDefaultMinutes}m)", fontSize = 11.sp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = customRestMinutesStr,
                            onValueChange = { customRestMinutesStr = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Custom rest min") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val mins = (customRestMinutesStr.toIntOrNull() ?: 10).coerceIn(1, 90)
                                onStartRestPersisted?.invoke("custom_rest", mins)
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) { Text("Start Rest") }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showInterruptionBox = !showInterruptionBox },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Interruption (${activePersisted.interruptionsCount})", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = {
                                onFinishPersisted("partly_done", sessionNotes.ifBlank { null })
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Finish Early", fontSize = 11.sp) }
                    }

                    if (showInterruptionBox) {
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Call / Message", "Context switch", "Need reset").forEach { tag ->
                                    FilterChip(
                                        selected = interruptionNote == tag,
                                        onClick = { interruptionNote = tag },
                                        label = { Text(tag, fontSize = 11.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = interruptionNote,
                                onValueChange = { interruptionNote = it },
                                label = { Text("What interrupted?") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onLogInterruptionPersisted?.invoke(interruptionNote.ifBlank { "External interruption" }, true)
                                    interruptionNote = ""
                                    showInterruptionBox = false
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) { Text("Log & Pause Timer") }
                        }
                    }

                    OutlinedTextField(
                        value = sessionNotes,
                        onValueChange = { sessionNotes = it },
                        label = { Text("Session note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                onCancelPersisted?.invoke()
                                onDismiss()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Cancel Session") }
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Keep Running") }
                    }
                } else {
                    OutlinedTextField(
                        value = sessionTitle,
                        onValueChange = { sessionTitle = it },
                        label = { Text("Focus Objective") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { p ->
                            FilterChip(
                                selected = selectedPresetKey == p.key,
                                onClick = {
                                    if (!running) {
                                        selectedPresetKey = p.key
                                        targetMinutes = p.minutes
                                        remainingSeconds = p.minutes * 60
                                    }
                                },
                                label = { Text("${p.label} (${p.minutes}m)", fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    val mins = remainingSeconds / 60
                    val secs = remainingSeconds % 60
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    val completedMins = ((targetMinutes * 60 - remainingSeconds) / 60).coerceAtLeast(1)
                    val previewComparison = FocusSessionEngine.computePlannedVsActualComparison(
                        plannedDurationMinutes = targetMinutes,
                        actualDurationMinutes = completedMins,
                        outcome = selectedOutcome.id
                    )
                    val previewRewards = FocusSessionEngine.calculateFocusRewards(completedMins, selectedOutcome)
                    Text(
                        text = "Planned ${targetMinutes}m • Elapsed ${completedMins}m (${previewComparison.differenceLabel})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    val breakRec = remember(completedMins) {
                        FocusSessionEngine.getRestorativeBreakRecommendation(completedMins)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Recovery Break: ${breakRec.title}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = CairnStatusPass
                            )
                            Text(
                                text = breakRec.guidance,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (onStartPersisted != null) {
                        Button(
                            onClick = { onStartPersisted(linkedBlockId, sessionTitle, targetMinutes) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Start Persisted Timer (${targetMinutes}m)")
                        }
                    } else {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            FocusSessionOutcome.entries.forEach { outcome ->
                                FilterChip(
                                    selected = selectedOutcome == outcome,
                                    onClick = { selectedOutcome = outcome },
                                    label = { Text(outcome.label, fontSize = 11.sp) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = { running = !running }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Icon(if (running) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.size(6.dp))
                                Text(if (running) "Pause" else "Start")
                            }
                            OutlinedButton(onClick = {
                                running = false
                                onFinishFocus(linkedBlockId, completedMins, sessionTitle, targetMinutes, selectedOutcome.id)
                                onDismiss()
                            }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("Save (+${previewRewards.xp} XP)")
                            }
                        }
                    }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerMetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UniversalQuickAddDialog(
    onDismiss: () -> Unit,
    onCreate: (kind: String, title: String, categoryOrPillar: String, duration: Int, startTime: String, date: String) -> Unit
) {
    val kinds = listOf(
        "task" to "Task",
        "timeblock" to "Time Block",
        "goal" to "Goal",
        "habit" to "Habit",
        "skill" to "Skill",
        "exploration" to "Exploration"
    )
    var kind by remember { mutableStateOf("task") }
    var title by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf("build") }
    var startTime by remember { mutableStateOf("10:00") }
    var durationStr by remember { mutableStateOf("30") }
    val today = remember { DateTimeUtils.todayStr() }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Universal Quick Add", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    kinds.forEach { (id, label) ->
                        FilterChip(
                            selected = kind == id,
                            onClick = {
                                kind = id
                                category = if (id == "timeblock") "deep-work" else "build"
                            },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null && it.isNotBlank()) titleError = null
                    },
                    label = { Text("Title") },
                    isError = titleError != null,
                    supportingText = titleError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                val options = if (kind == "timeblock") {
                    listOf("deep-work", "admin", "recovery", "fitness", "creative", "personal")
                } else {
                    listOf("learn", "build", "body", "mind", "care")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { opt ->
                        FilterChip(
                            selected = category == opt,
                            onClick = { category = opt },
                            label = { Text(opt) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                if (kind == "timeblock" || kind == "task") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (kind == "timeblock") {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start HH:mm") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = durationStr,
                            onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Minutes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = "Enter a short title before saving."
                            } else {
                                onCreate(
                                    kind,
                                    title.trim(),
                                    category,
                                    (durationStr.toIntOrNull() ?: 30).coerceIn(5, 480),
                                    startTime.ifBlank { "10:00" },
                                    today
                                )
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Create") }
                }
            }
        }
    }
}

@Composable
fun OfflineCopilotDialog(
    appState: AppState,
    briefing: CopilotRecommendation,
    onDismiss: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onTriggerBriefingAction: (CopilotRecommendation) -> Unit
) {
    var input by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Offline Copilot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(briefing.headline, fontWeight = FontWeight.Bold)
                        Text(briefing.summary, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { onDismiss(); onTriggerBriefingAction(briefing) }, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(briefing.suggestedActionLabel)
                        }
                    }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val msgs = appState.aiChatHistory.takeLast(8)
                    if (msgs.isEmpty()) {
                        Text(
                            "Ask offline about free schedule slots, XP streak, or urge regulation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                    } else {
                        msgs.forEach { msg ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (msg.isUser) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = (if (msg.isUser) "You: " else "Copilot: ") + msg.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = { Text("Ask offline...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (input.isNotBlank()) {
                                onSendPrompt(input)
                                input = ""
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Ask") }
                }
            }
        }
    }
}
