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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.theme.CairnWaveAmber
import com.selfcarehero.nativeapp.ui.theme.CairnWaveSage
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
    var selectedSensations by remember { mutableStateOf(listOf("Facial Heat / Flush", "Restless Limbs")) }
    var selectedContexts by remember { mutableStateOf(listOf("Late Evening", "Boredom / Aimless")) }
    var showAddAntiGoal by remember { mutableStateOf(false) }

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
            viewModel.showToast("🎉 10-minute wave completed! Log your post-wave intensity.")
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
            SanctuarySectionCard(
                title = "🌊 CLINICAL URGE SURFING PROTOCOL",
                actionLabel = "🌬️ Breath Pacer",
                onAction = onOpenBreathPacer
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(92.dp).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        val progress = (600 - secondsLeft) / 600f
                        val amp = (size.height * 0.25f) * (1f + sin(progress * PI.toFloat()))
                        val path = Path()
                        val midY = size.height / 2f
                        var x = 0f
                        while (x <= size.width) {
                            val y = midY + sin(x * 0.025f + wavePhase) * amp * cos(wavePhase * 0.35f)
                            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                            x += 4f
                        }
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(listOf(CairnWaveSage, CairnWaveAmber, CairnWaveSage)),
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "%d:%02d".format(secondsLeft / 60, secondsLeft % 60),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text("Tap Breath Pacer for Cyclic Sigh (2-1-6), Resonance (5-5), or Box (4-4-4-4)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { running = !running }) {
                            Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(if (running) "Pause Wave" else "Ride The Wave")
                        }
                        IconButton(onClick = { running = false; secondsLeft = 600 }) {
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
                        FilterChip(selected = on, onClick = { selectedSensations = if (on) selectedSensations - s else selectedSensations + s }, label = { Text(s, fontSize = 11.sp) })
                    }
                }
                Text("DBT Context Triggers", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    contextOptions.forEach { c ->
                        val on = c in selectedContexts
                        FilterChip(selected = on, onClick = { selectedContexts = if (on) selectedContexts - c else selectedContexts + c }, label = { Text(c, fontSize = 11.sp) })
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
                        modifier = Modifier.weight(1f)
                    ) { Text("Surfed (+25 XP)") }
                    OutlinedButton(
                        onClick = {
                            viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "RESISTED", duration)
                            secondsLeft = 600; running = false
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Resisted (+25 XP)") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "PARTIAL_LAPSE", duration) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Partial Lapse", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { viewModel.logUrgeWave(trigger, preIntensity, postIntensity, selectedSensations, selectedContexts, want, choice, note, "FULL_LAPSE", duration) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Full Lapse", fontSize = 11.sp) }
                }
            }
        }

        // 3. Anti-Goals Tracker
        item {
            SanctuarySectionCard(
                title = "🛡️ ANTI-GOALS TRACKER (${appState.antiGoals.size})",
                actionLabel = "+ Anti-Goal",
                onAction = { showAddAntiGoal = true }
            ) {
                if (appState.antiGoals.isEmpty()) {
                    Text("Add habits you are releasing to track clean-day streaks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    appState.antiGoals.forEach { ag ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ag.icon} ${ag.name}", fontWeight = FontWeight.Bold)
                                    Text("${ag.cleanStreakDays}d clean", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                                }
                                Text("Trigger: ${ag.triggerCue} • Swap: ${ag.replacementAction}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { viewModel.incrementAntiGoalCleanDay(ag.id) }, modifier = Modifier.weight(1f)) { Text("+1 Clean Day") }
                                    OutlinedButton(
                                        onClick = { viewModel.logAntiGoalSlip(ag.id) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Log Slip (${ag.slipsCountToday})") }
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
        var name by remember { mutableStateOf("") }
        var cue by remember { mutableStateOf("") }
        var swap by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddAntiGoal = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🛡️ New Anti-Goal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Behavior to release") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = cue, onValueChange = { cue = it }, label = { Text("Trigger cue") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = swap, onValueChange = { swap = it }, label = { Text("Replacement action") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showAddAntiGoal = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        Button(onClick = {
                            if (name.isNotBlank()) {
                                viewModel.addAntiGoal(name, cue, swap)
                                showAddAntiGoal = false
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Save") }
                    }
                }
            }
        }
    }
}
