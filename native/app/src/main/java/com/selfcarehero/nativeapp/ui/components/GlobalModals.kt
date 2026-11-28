package com.selfcarehero.nativeapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BreathPhase
import com.selfcarehero.nativeapp.domain.BreathProtocolEngine
import com.selfcarehero.nativeapp.domain.BreathTechniqueId
import com.selfcarehero.nativeapp.domain.CopilotRecommendation
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.FocusSessionOutcome
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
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
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Button(
                onClick = { onDismiss(); onOpenQuickAdd() },
                modifier = Modifier.fillMaxWidth(),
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
                Triple("Alarm Health", "10s test & 1-tap fixes") { onOpenAlarmHealth() },
                Triple("Time Block", "Plan schedule slots") { onNavigate(SanctuaryRoute.TIME_BLOCK, null) },
                Triple("Log Workout", "Calisthenics & reps") { onNavigate(SanctuaryRoute.GROWTH, GrowthHub.BODY) },
                Triple("Reflect & Journal", "Mood & weekly review") { onNavigate(SanctuaryRoute.REFLECT, null) },
                Triple("Breath Pacer", "Cyclic Sigh, Resonance & Box") { onOpenBreathPacer() },
                Triple("Urge Surfing", "Ride wave & pause") { onNavigate(SanctuaryRoute.URGE, null) },
                Triple("Focus Timer", "Live Pomodoro sprint") { onOpenFocusTimer() },
                Triple("Offline Copilot", "Local smart tools") { onOpenCopilot() },
                Triple("Alarms & Alerts", "Hard & adaptive rules") { onNavigate(SanctuaryRoute.REMINDERS, null) },
                Triple("Backup & Sync", "SAF JSON & AES token") { onOpenBackupHub() },
                Triple("Settings", "Theme, PIN & MVD") { onNavigate(SanctuaryRoute.SETTINGS, null) }
            )

            gridItems.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { (title, sub, action) ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onDismiss()
                                    action()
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

    val targetScale = when (stepState.phase) {
        BreathPhase.INHALE, BreathPhase.TOP_UP_INHALE, BreathPhase.HOLD -> 1.25f
        BreathPhase.EXHALE, BreathPhase.PAUSE -> 0.85f
    }
    val circleScale by animateFloatAsState(targetValue = targetScale, animationSpec = tween(900), label = "breath")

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
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(protocol.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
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
                            label = { Text(spec.shortLabel, fontSize = 11.sp) }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(circleScale)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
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
                    Button(onClick = { running = !running }) {
                        Text(if (running) "Pause" else "Resume")
                    }
                    OutlinedButton(onClick = onDismiss) {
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
    onFinishFocus: (blockId: String?, actualMinutes: Int, title: String, targetMinutes: Int, outcome: String) -> Unit
) {
    val presets = XpAndStreakEngine.FOCUS_PRESET_CONFIGS.values.toList()
    var selectedPresetKey by remember { mutableStateOf("pomodoro") }
    var targetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }
    var sessionTitle by remember { mutableStateOf(initialTitle) }
    var selectedOutcome by remember { mutableStateOf(FocusSessionOutcome.COMPLETED) }

    LaunchedEffect(running) {
        while (running && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
        if (running && remainingSeconds == 0) {
            running = false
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
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Focus Session Timer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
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
                            label = { Text("${p.label} (${p.minutes}m)", fontSize = 11.sp) }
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
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = breakRec.guidance,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = breakRec.citation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    FocusSessionOutcome.entries.forEach { outcome ->
                        FilterChip(
                            selected = selectedOutcome == outcome,
                            onClick = { selectedOutcome = outcome },
                            label = { Text(outcome.label, fontSize = 11.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { running = !running }) {
                        Icon(if (running) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text(if (running) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = {
                        running = false
                        onFinishFocus(linkedBlockId, completedMins, sessionTitle, targetMinutes, selectedOutcome.id)
                        onDismiss()
                    }) {
                        Text("Save (+${previewRewards.xp} XP)")
                    }
                }
                OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel")
                }
            }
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
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Universal Quick Add", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    kinds.forEach { (id, label) ->
                        FilterChip(
                            selected = kind == id,
                            onClick = {
                                kind = id
                                category = if (id == "timeblock") "deep-work" else "build"
                            },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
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
                            label = { Text(opt) }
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
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onCreate(kind, title.trim(), category, durationStr.toIntOrNull() ?: 30, startTime.ifBlank { "10:00" }, today)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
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
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Offline Copilot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(briefing.headline, fontWeight = FontWeight.Bold)
                        Text(briefing.summary, style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { onDismiss(); onTriggerBriefingAction(briefing) }) {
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
                    Button(onClick = {
                        if (input.isNotBlank()) {
                            onSendPrompt(input)
                            input = ""
                        }
                    }) { Text("Ask") }
                }
            }
        }
    }
}
