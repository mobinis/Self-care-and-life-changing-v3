package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.RoutineFlow
import com.selfcarehero.nativeapp.ui.components.CairnIcons
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSegmentBar
import com.selfcarehero.nativeapp.ui.components.CairnSelectChip
import com.selfcarehero.nativeapp.ui.components.CairnSunkenBox
import com.selfcarehero.nativeapp.ui.theme.CairnMonoFamily
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayQuickAddDialog(
    appState: AppState,
    today: String,
    onDismiss: () -> Unit,
    onSaveHabit: (name: String, emoji: String, anchor: String?, cue: String?, essential: Boolean) -> Unit,
    onSaveTask: (title: String, duration: Int, date: String) -> Unit,
    onSaveHorizon: (title: String, startDate: String, isRange: Boolean, endDate: String?, startTime: String?, loc: String?) -> Unit,
    onSaveCapture: (text: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var mode by remember { mutableIntStateOf(3) } // 0=Practice, 1=Task, 2=Horizon, 3=Inbox Capture
    var name by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var emoji by remember { mutableStateOf("🌿") }
    var anchor by remember { mutableStateOf("") }
    var essential by remember { mutableStateOf(false) }
    var cue by remember { mutableStateOf("") }

    var duration by remember { mutableIntStateOf(30) }

    var startDate by remember { mutableStateOf(today) }
    var isRange by remember { mutableStateOf(false) }
    var endDate by remember { mutableStateOf(today) }
    var startTime by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Capture",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                    CairnSecondaryButton(onClick = onDismiss) {
                        Icon(CairnIcons.X, contentDescription = "Close", modifier = Modifier.size(16.dp))
                    }
                }

                CairnSegmentBar(
                    items = listOf(3 to "Inbox", 0 to "Practice", 1 to "Task", 2 to "Horizon"),
                    selectedValue = mode,
                    onSelect = { mode = it; nameError = null }
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; nameError = null },
                    label = {
                        Text(
                            when (mode) {
                                3 -> "Capture anything"
                                0 -> "Practice Name"
                                1 -> "Task Title"
                                else -> "Horizon Plan Title"
                            }
                        )
                    },
                    singleLine = mode != 3,
                    maxLines = if (mode == 3) 4 else 1,
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it, color = style.danger) } },
                    modifier = Modifier.fillMaxWidth()
                )
                if (mode == 3) {
                    Text(
                        text = "Auto-saved to Vault → Inbox. Triage into a task, goal, or note when you're ready.",
                        style = MaterialTheme.typography.labelSmall,
                        color = style.text3
                    )
                }

                when (mode) {
                    0 -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = emoji,
                                onValueChange = { emoji = it.take(4) },
                                label = { Text("Icon") },
                                singleLine = true,
                                modifier = Modifier.width(84.dp)
                            )
                            OutlinedTextField(
                                value = anchor,
                                onValueChange = { anchor = it },
                                label = { Text("After I... (If-Then cue)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = cue,
                            onValueChange = { cue = it },
                            label = { Text("Context Tag / Location") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = essential,
                                    role = Role.Checkbox,
                                    onValueChange = { essential = it }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = essential,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = style.primary,
                                    checkmarkColor = style.onPrimary
                                )
                            )
                            Text(
                                text = "Include in Low-Energy / MVD Essentials",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text
                            )
                        }
                    }

                    1 -> {
                        Text(
                            text = "Estimated duration",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.text2
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 30, 45, 60).forEach { mins ->
                                CairnSelectChip(
                                    label = "${mins}m",
                                    selected = duration == mins,
                                    onClick = { duration = mins },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    else -> {
                        OutlinedTextField(
                            value = startDate,
                            onValueChange = { startDate = it },
                            label = { Text("Start Date (YYYY-MM-DD)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = isRange,
                                    role = Role.Checkbox,
                                    onValueChange = { isRange = it }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isRange,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = style.primary,
                                    checkmarkColor = style.onPrimary
                                )
                            )
                            Text("Multi-day range", style = MaterialTheme.typography.bodySmall, color = style.text)
                        }
                        if (isRange) {
                            OutlinedTextField(
                                value = endDate,
                                onValueChange = { endDate = it },
                                label = { Text("End Date (YYYY-MM-DD)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Time (HH:mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = location,
                                onValueChange = { location = it },
                                label = { Text("Location") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
                    CairnPrimaryButton(
                        onClick = {
                            if (name.isBlank()) {
                                nameError = "Please enter a name"
                                return@CairnPrimaryButton
                            }
                            when (mode) {
                                3 -> onSaveCapture(name.trim())
                                0 -> onSaveHabit(name.trim(), emoji.ifBlank { "🌿" }, anchor.ifBlank { null }, cue.ifBlank { null }, essential)
                                1 -> onSaveTask(name.trim(), duration, today)
                                else -> onSaveHorizon(
                                    name.trim(),
                                    startDate,
                                    isRange,
                                    if (isRange) endDate else null,
                                    startTime.ifBlank { null },
                                    location.ifBlank { null }
                                )
                            }
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FrictionLogDialog(
    taskTitle: String,
    scheduledTime: String?,
    onDismiss: () -> Unit,
    onSave: (reason: String, adjustment: String) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var reason by remember { mutableStateOf("Energy dip") }
    var customReason by remember { mutableStateOf("") }
    var adjustment by remember { mutableStateOf("") }
    val presetReasons = listOf("Energy dip", "Scope too large", "External interruption", "Unclear first step")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(CairnIcons.AlertTriangle, contentDescription = null, tint = style.warn, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Compassion & Friction Check-In",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Text(
                    text = "For: $taskTitle" + (scheduledTime?.let { " ($it)" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = style.text2
                )
                Text(
                    text = "What got in the way?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text2
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presetReasons.forEach { preset ->
                        CairnSelectChip(
                            label = preset,
                            selected = reason == preset,
                            onClick = { reason = preset }
                        )
                    }
                }
                OutlinedTextField(
                    value = customReason,
                    onValueChange = { customReason = it },
                    label = { Text("Extra detail (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = adjustment,
                    onValueChange = { adjustment = it },
                    label = { Text("Smallest gentler adjustment next time") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
                    CairnPrimaryButton(
                        onClick = {
                            val finalReason = if (customReason.isNotBlank()) "$reason: ${customReason.trim()}" else reason
                            onSave(finalReason, adjustment.trim())
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Log Check-In", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@Composable
fun HorizonPlanDialog(
    initialPlan: FutureHorizonPlan?,
    defaultDate: String,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        startDate: String,
        isRange: Boolean,
        endDate: String?,
        startTime: String?,
        location: String?,
        existingId: String?
    ) -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var title by remember { mutableStateOf(initialPlan?.title ?: "") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var startDate by remember { mutableStateOf(initialPlan?.startDate ?: defaultDate) }
    var isRange by remember { mutableStateOf(initialPlan?.isRange == true) }
    var endDate by remember { mutableStateOf(initialPlan?.endDate ?: defaultDate) }
    var startTime by remember { mutableStateOf(initialPlan?.startTime ?: "") }
    var location by remember { mutableStateOf(initialPlan?.location ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialPlan == null) "New Future Horizon" else "Edit Future Horizon",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleError = null },
                    label = { Text("Event or Milestone Title") },
                    singleLine = true,
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it, color = style.danger) } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = startDate,
                    onValueChange = { startDate = it },
                    label = { Text("Start Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = isRange,
                            role = Role.Checkbox,
                            onValueChange = { isRange = it }
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isRange,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(
                            checkedColor = style.primary,
                            checkmarkColor = style.onPrimary
                        )
                    )
                    Text("Date Range", style = MaterialTheme.typography.bodySmall, color = style.text)
                }
                if (isRange) {
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it },
                    label = { Text("Start Time (optional, HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancel", style = MaterialTheme.typography.labelLarge) }
                    CairnPrimaryButton(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = "Please enter a milestone title"
                                return@CairnPrimaryButton
                            }
                            onSave(
                                title.trim(),
                                startDate.trim().ifBlank { defaultDate },
                                isRange,
                                if (isRange) endDate.trim() else null,
                                startTime.trim().ifBlank { null },
                                location.trim().ifBlank { null },
                                initialPlan?.id
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@Composable
fun BreathPacerDialog(
    reducedMotion: Boolean = false,
    onDismiss: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var pattern by remember { mutableStateOf("Cyclic Sighing") }
    var running by remember { mutableStateOf(true) }
    var phase by remember { mutableStateOf("Inhale deeply") }
    var secondsRemaining by remember { mutableIntStateOf(4) }

    LaunchedEffect(running, pattern) {
        if (!running) return@LaunchedEffect
        val cycle = when (pattern) {
            "Box 4-4-4-4" -> listOf("Inhale" to 4, "Hold" to 4, "Exhale" to 4, "Hold" to 4)
            "Coherence 5.5" -> listOf("Inhale slowly" to 6, "Exhale slowly" to 6)
            else -> listOf("Inhale" to 3, "Top-off sip" to 2, "Long slow exhale" to 6)
        }
        var idx = 0
        while (running) {
            val (pName, secs) = cycle[idx % cycle.size]
            phase = pName
            for (s in secs downTo 1) {
                secondsRemaining = s
                delay(1000L)
            }
            idx++
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(CairnIcons.Wind, contentDescription = null, tint = style.emberText, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Breath Pacer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.text,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("Cyclic Sighing", "Coherence 5.5", "Box 4-4-4-4").forEach { p ->
                        CairnSelectChip(
                            label = p,
                            selected = pattern == p,
                            onClick = { pattern = p },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                CairnSunkenBox(
                    borderColor = style.ember.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp)
                            .semantics(mergeDescendants = true) {
                                liveRegion = LiveRegionMode.Polite
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${secondsRemaining}s",
                            style = MaterialTheme.typography.displayMedium.copy(fontFamily = CairnMonoFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = style.ember
                        )
                        Text(
                            text = phase,
                            style = MaterialTheme.typography.titleMedium,
                            color = style.text
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = { running = !running },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(if (running) CairnIcons.Pause else CairnIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (running) "Pause" else "Resume", style = MaterialTheme.typography.labelLarge)
                    }
                    CairnPrimaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Done", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }
}

@Composable
fun RoutinePlayerDialog(
    routine: RoutineFlow,
    onDismiss: () -> Unit,
    onComplete: () -> Unit
) {
    val style = LocalSanctuaryStyle.current
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = routine.steps.getOrNull(stepIndex)
    var remaining by remember(stepIndex) { mutableIntStateOf(step?.durationSeconds ?: 30) }

    LaunchedEffect(stepIndex, step) {
        while (remaining > 0) {
            delay(1000L)
            remaining--
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(style.cardCorner),
            color = style.surfaceRaised,
            border = BorderStroke(1.dp, style.lineStrong),
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = routine.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = style.text,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (routine.steps.isNotEmpty()) {
                        "Step ${stepIndex + 1} of ${routine.steps.size}"
                    } else {
                        "Ready to complete"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = CairnMonoFamily),
                    color = style.emberText
                )
                CairnSunkenBox {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = step?.name ?: "Complete",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = style.text
                        )
                        Text(
                            text = step?.guidanceNote ?: routine.description,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            color = style.text2
                        )
                        Text(
                            text = "${remaining}s",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = CairnMonoFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = style.ember
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    CairnSecondaryButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) { Text("Close", style = MaterialTheme.typography.labelLarge) }
                    CairnPrimaryButton(
                        onClick = {
                            if (stepIndex + 1 < routine.steps.size) {
                                stepIndex++
                            } else {
                                onComplete()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (stepIndex + 1 < routine.steps.size) "Next Step" else "Finish (+30 XP)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
