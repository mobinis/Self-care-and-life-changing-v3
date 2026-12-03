package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UrgeSurfingScreen(
    viewModel: SanctuaryViewModel,
    onOpenBreathPacer: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()

    if (appState.pinLockEnabled && appState.lockUrges && !isUnlocked && appState.pinHash.isNotBlank()) {
        PinLockGateScreen(
            modifier = modifier,
            title = "Urge Surfing",
            subtitle = "Enter your 4-digit PIN to open protected recovery logs",
            storedHash = appState.pinHash,
            lockoutState = com.selfcarehero.nativeapp.domain.PinLockoutState(
                failedAttempts = prefs.pinFailedAttempts,
                lockedUntilEpochMs = prefs.pinLockedUntilEpochMs
            ),
            biometricEnabled = appState.biometricUnlockEnabled == true || prefs.biometricUnlockEnabled,
            onAttemptPin = { viewModel.verifyPinWithRateLimit(it) },
            onUnlocked = { viewModel.markUnlocked() },
            onDismiss = onBack
        )
        return
    }

    var secondsLeft by rememberSaveable { mutableIntStateOf(600) }
    var running by rememberSaveable { mutableStateOf(false) }
    var wavePhase by remember { mutableFloatStateOf(0f) }

    var preIntensity by rememberSaveable { mutableIntStateOf(7) }
    var postIntensity by rememberSaveable { mutableIntStateOf(3) }
    var trigger by rememberSaveable { mutableStateOf("Late Evening Screen Trigger") }
    var want by rememberSaveable { mutableStateOf("Compulsive scrolling / snack") }
    var choice by rememberSaveable { mutableStateOf("Box Breathing & herbal tea") }
    var note by rememberSaveable { mutableStateOf("") }
    var selectedSensationsRaw by rememberSaveable { mutableStateOf("Facial Heat / Flush||Restless Limbs") }
    var selectedContextsRaw by rememberSaveable { mutableStateOf("Late Evening||Boredom / Aimless") }
    val selectedSensations = remember(selectedSensationsRaw) {
        selectedSensationsRaw.split("||").filter { it.isNotBlank() }
    }
    val selectedContexts = remember(selectedContextsRaw) {
        selectedContextsRaw.split("||").filter { it.isNotBlank() }
    }
    var showAddAntiGoal by rememberSaveable { mutableStateOf(false) }
    val wavePath = remember { Path() }

    LaunchedEffect(Unit) {
        while (true) {
            delay(32L)
            wavePhase += 0.08f
        }
    }

    LaunchedEffect(running) {
        while (running && secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
        if (running && secondsLeft == 0) {
            running = false
            viewModel.showToast("10-minute wave completed. Log your post-wave intensity.")
        }
    }

    val urgeAnalytics = remember(appState) { AnalyticsAndReviewEngine.computeAnalytics(appState).urgeAnalytics }
    val somaticOptions = listOf("Facial Heat / Flush", "Restless Limbs", "Clenched Jaw", "Chest Tightness", "Shallow Breath", "Stomach Knot", "Racing Thoughts")
    val contextOptions = listOf("Late Evening", "Boredom / Aimless", "Screen Trigger", "Fatigue", "Work Stress", "Social Friction")

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live Sine Wave + 10:00 Timer
        item {
            val waveColor = MaterialTheme.colorScheme.secondary
            SanctuarySectionCard(
                title = "CLINICAL URGE SURFING PROTOCOL",
                actionLabel = "Breath Pacer",
                onAction = onOpenBreathPacer
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .semantics {
                                contentDescription = "Live urge wave visualizer, %d minutes %02d seconds left".format(secondsLeft / 60, secondsLeft % 60)
                            }
                    ) {
                        val progress = (600 - secondsLeft) / 600f
                        val amp = (size.height * 0.25f) * (1f + sin(progress * PI.toFloat()))
                        wavePath.reset()
                        val midY = size.height / 2f
                        var x = 0f
                        while (x <= size.width) {
                            val y = midY + sin(x * 0.025f + wavePhase) * amp * cos(wavePhase * 0.35f)
                            if (x == 0f) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                            x += 4f
                        }
                        drawPath(
                            path = wavePath,
                            color = waveColor,
                            style = Stroke(width = 5f, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "%d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text("Tap Breath Pacer for Cyclic Sigh (2-1-6), Resonance (5-5), or Box (4-4-4-4)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { running = !running },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (running) "Pause Wave" else "Ride The Wave")
                        }
                        IconButton(
                            onClick = { running = false; secondsLeft = 600 },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Timer")
                        }
                    }
                }
            }
        }

        // 2. Urge Logger
        item {
            SanctuarySectionCard(title = "URGE WAVE LOGGER") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pre-Wave: $preIntensity / 10", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Slider(value = preIntensity.toFloat(), onValueChange = { preIntensity = it.roundToInt() }, valueRange = 1f..10f, steps = 8)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Post-Wave: $postIntensity / 10", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        Slider(value = postIntensity.toFloat(), onValueChange = { postIntensity = it.roundToInt() }, valueRange = 0f..10f, steps = 9)
                    }
                }
                Text("Somatic Sensations", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    somaticOptions.forEach { s ->
                        val on = s in selectedSensations
                        FilterChip(
                            selected = on,
                            onClick = {
                                val next = if (on) selectedSensations - s else selectedSensations + s
                                selectedSensationsRaw = next.joinToString("||")
                            },
                            label = { Text(s, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text("DBT Context Triggers", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    contextOptions.forEach { c ->
                        val on = c in selectedContexts
                        FilterChip(
                            selected = on,
                            onClick = {
                                val next = if (on) selectedContexts - c else selectedContexts + c
                                selectedContextsRaw = next.joinToString("||")
                            },
                            label = { Text(c, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(value = trigger, onValueChange = { trigger = it }, label = { Text("Trigger") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = want, onValueChange = { want = it }, label = { Text("Craving Want") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = choice, onValueChange = { choice = it }, label = { Text("Mindful Replacement") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Observation Note") }, modifier = Modifier.fillMaxWidth())

                val duration = (600 - secondsLeft).takeIf { it > 0 } ?: 600
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "SURFED", duration)
                            secondsLeft = 600; running = false
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Surfed (+25 XP)", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = {
                            viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "RESISTED", duration)
                            secondsLeft = 600; running = false
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Resisted (+25 XP)", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "PARTIAL_LAPSE", duration) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Partial Lapse", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    OutlinedButton(
                        onClick = { viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "FULL_LAPSE", duration) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Full Lapse", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }

        // 3. Anti-Goals Tracker
        item {
            SanctuarySectionCard(
                title = "ANTI-GOALS TRACKER (${appState.antiGoals.size})",
                actionLabel = "+ Anti-Goal",
                onAction = { showAddAntiGoal = true }
            ) {
                if (appState.antiGoals.isEmpty()) {
                    Text("Add habits you are releasing to track clean-day streaks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    appState.antiGoals.forEach { ag ->
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ag.icon} ${ag.name}", fontWeight = FontWeight.SemiBold)
                                    Text("${ag.cleanStreakDays}d clean", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.secondary)
                                }
                                Text("Trigger: ${ag.triggerCue} • Swap: ${ag.replacementAction}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { viewModel.incrementAntiGoalCleanDay(ag.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                        Text("+1 Clean Day", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.logAntiGoalSlip(ag.id) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("Log Slip (${ag.slipsCountToday})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Urge Analytics & History
        item {
            SanctuarySectionCard(title = "URGE ANALYTICS & HISTORY (${urgeAnalytics.totalUrges})") {
                Text("Success Rate: ${urgeAnalytics.successRate}% • Avg Drop: -${urgeAnalytics.avgIntensityDrop} • Delayed: ${urgeAnalytics.delayedCount}", fontWeight = FontWeight.SemiBold)
                if (urgeAnalytics.topTriggers.isNotEmpty()) {
                    Text("Top Triggers: ${urgeAnalytics.topTriggers.joinToString { "${it.first} (${it.second})" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                appState.urges.take(8).forEach { u ->
                    val drop = u.preIntensity - (u.postIntensity ?: u.preIntensity)
                    Text("• [${u.d} ${u.tm}] ${u.trigger} • ${u.outcomeStatus} (↓$drop)", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    if (showAddAntiGoal) {
        var name by rememberSaveable { mutableStateOf("") }
        var cue by rememberSaveable { mutableStateOf("") }
        var swap by rememberSaveable { mutableStateOf("") }
        var nameError by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { showAddAntiGoal = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "New Anti-Goal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { heading() }
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null && it.isNotBlank()) nameError = null
                        },
                        label = { Text("Behavior to release") },
                        isError = nameError != null,
                        supportingText = nameError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = cue, onValueChange = { cue = it }, label = { Text("Trigger cue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = swap, onValueChange = { swap = it }, label = { Text("Replacement action") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddAntiGoal = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                        Button(onClick = {
                            if (name.isBlank()) {
                                nameError = "Enter a behavior you want to release."
                            } else {
                                viewModel.addAntiGoal(name, cue, swap)
                                showAddAntiGoal = false
                            }
                        }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Save") }
                    }
                }
            }
        }
    }
}
