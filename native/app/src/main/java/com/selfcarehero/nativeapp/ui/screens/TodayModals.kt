package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AdvanceReminderOffset
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.FutureChecklistItem
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RoutineFlow
import kotlinx.coroutines.delay

@Composable
fun RoutinePlayerModal(
    routine: RoutineFlow,
    onDismiss: () -> Unit,
    onComplete: (RoutineFlow) -> Unit
) {
    val steps = routine.steps
    var stepIdx by remember { mutableIntStateOf(0) }
    var remainingSec by remember(stepIdx) {
        mutableIntStateOf(steps.getOrNull(stepIdx)?.durationSeconds?.coerceAtLeast(5) ?: 60)
    }
    var running by remember { mutableStateOf(true) }

    LaunchedEffect(running, stepIdx) {
        while (running && remainingSec > 0) {
            delay(1000L)
            remainingSec--
        }
        if (running && remainingSec == 0) {
            if (stepIdx < steps.lastIndex) {
                stepIdx++
            } else {
                running = false
                onComplete(routine)
                onDismiss()
            }
        }
    }

    val currentStep = steps.getOrNull(stepIdx)
    val mins = remainingSec / 60
    val secs = remainingSec % 60

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${routine.icon} ${routine.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }

                if (steps.isNotEmpty()) {
                    LinearProgressIndicator(
                        progress = { (stepIdx + 1) / steps.size.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Step ${stepIdx + 1} of ${steps.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(currentStep?.icon ?: "✨", fontSize = 30.sp)
                        Text(
                            text = currentStep?.name ?: "Mindful Transition",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        if (!currentStep?.guidanceNote.isNullOrBlank()) {
                            Text(
                                text = currentStep?.guidanceNote.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { running = !running }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                        Icon(if (running) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (running) "Pause" else "Resume")
                    }
                    Button(
                        onClick = {
                            if (stepIdx < steps.lastIndex) {
                                stepIdx++
                            } else {
                                onComplete(routine)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (stepIdx < steps.lastIndex) "Next" else "Finish (+30 XP)")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FrictionLogModalDialog(
    taskTitle: String,
    scheduledTime: String?,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, note: String?) -> Unit,
    onEnableMvd: () -> Unit
) {
    val reasons = listOf(
        "low_energy" to "🔋 Low Energy",
        "lack_of_focus" to "🎯 Lack of Focus",
        "unclear_steps" to "❓ Unclear Steps",
        "environment_distraction" to "📱 Distraction",
        "need_more_time" to "⏳ Need More Time",
        "overwhelmed" to "🌊 Overwhelmed",
        "hormonal_shift" to "🌙 Bodily Shift",
        "unexpected_emergency" to "🚨 Unexpected Priority",
        "forgot" to "💭 Forgot Cue",
        "muscle_memory_autopilot" to "🔄 Autopilot Slip",
        "other" to "✏️ Other Context"
    )
    var selectedReason by remember { mutableStateOf("low_energy") }
    var note by remember { mutableStateOf("") }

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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "🌊 Friction & Compassion Log",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(taskTitle, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (!scheduledTime.isNullOrBlank()) {
                            Text(scheduledTime, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    reasons.forEach { (id, label) ->
                        FilterChip(
                            selected = selectedReason == id,
                            onClick = { selectedReason = id },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }
                if (selectedReason == "low_energy" || selectedReason == "overwhelmed") {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Switch to MVD Essentials today?", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = onEnableMvd, modifier = Modifier.heightIn(min = 48.dp)) { Text("Enable MVD", fontSize = 11.sp) }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Compassionate note (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSubmit(selectedReason, note)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Log Friction") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditDailyChecklistModalDialog(
    habits: List<NodeItem>,
    pillars: List<NodeItem>,
    onDismiss: () -> Unit,
    onUpsertHabit: (NodeItem) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    var tab by remember { mutableStateOf("all") }
    var editing by remember { mutableStateOf<NodeItem?>(null) }
    var creating by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var emoji by remember { mutableStateOf("✨") }
    var parentId by remember { mutableStateOf(pillars.firstOrNull()?.id ?: "body") }
    var kind by remember { mutableStateOf("check") }
    var goalStr by remember { mutableStateOf("1") }
    var routineTime by remember { mutableStateOf("morning") }
    var anchor by remember { mutableStateOf("") }

    fun loadForm(node: NodeItem?) {
        nameError = null
        if (node == null) {
            name = ""
            emoji = "✨"
            parentId = pillars.firstOrNull()?.id ?: "body"
            kind = "check"
            goalStr = "1"
            routineTime = "morning"
            anchor = ""
        } else {
            name = node.n
            emoji = node.e
            parentId = node.p
            kind = node.k
            goalStr = node.g.toString()
            routineTime = node.routineTime ?: "anytime"
            anchor = node.ifThenAnchor.orEmpty()
        }
    }

    val filtered = habits.filter { tab == "all" || (it.routineTime ?: "anytime") == tab }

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
                    .heightIn(max = 580.dp)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "⚙️ Customize Daily Checklist",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all", "morning", "afternoon", "evening", "anytime").forEach { t ->
                        FilterChip(
                            selected = tab == t,
                            onClick = { tab = t },
                            label = { Text(t.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                        )
                    }
                }

                if (!creating && editing == null) {
                    Button(
                        onClick = {
                            loadForm(null)
                            creating = true
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add New Habit")
                    }
                }

                if (creating || editing != null) {
                    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(if (creating) "New Habit" else "Edit Habit", fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = emoji, onValueChange = { emoji = it.take(4) }, label = { Text("Icon") }, modifier = Modifier.weight(0.3f), singleLine = true)
                                OutlinedTextField(
                                    value = name,
                                    onValueChange = {
                                        name = it
                                        if (nameError != null && it.isNotBlank()) nameError = null
                                    },
                                    label = { Text("Habit Name") },
                                    isError = nameError != null,
                                    supportingText = nameError?.let { err -> { Text(err) } },
                                    modifier = Modifier.weight(0.7f),
                                    singleLine = true
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("check", "count", "step", "quit").forEach { k ->
                                    FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k, fontSize = 11.sp) })
                                }
                            }
                            if (kind == "count") {
                                OutlinedTextField(
                                    value = goalStr,
                                    onValueChange = { goalStr = it.filter { c -> c.isDigit() } },
                                    label = { Text("Daily Target Count") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pillars.take(6).forEach { p ->
                                    FilterChip(selected = parentId == p.id, onClick = { parentId = p.id }, label = { Text("${p.e} ${p.n}", fontSize = 11.sp) })
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("morning", "afternoon", "evening", "anytime").forEach { rt ->
                                    FilterChip(selected = routineTime == rt, onClick = { routineTime = rt }, label = { Text(rt, fontSize = 11.sp) })
                                }
                            }
                            OutlinedTextField(value = anchor, onValueChange = { anchor = it }, label = { Text("If-Then Anchor (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { creating = false; editing = null }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                                Button(
                                    onClick = {
                                        if (name.isBlank()) {
                                            nameError = "Enter a habit name."
                                        } else {
                                            val base = editing ?: NodeItem(id = "h_${System.currentTimeMillis()}", nature = "habit")
                                            onUpsertHabit(
                                                base.copy(
                                                    p = parentId,
                                                    e = emoji.ifBlank { "✨" },
                                                    n = name.trim(),
                                                    k = kind,
                                                    g = if (kind == "count") (goalStr.toIntOrNull() ?: 1).coerceAtLeast(1) else 1,
                                                    routineTime = routineTime,
                                                    ifThenAnchor = anchor.trim().takeIf { it.isNotBlank() }
                                                )
                                            )
                                            creating = false
                                            editing = null
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Save") }
                            }
                        }
                    }
                }

                HorizontalDivider()
                filtered.forEach { h ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${h.e} ${h.n}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("${h.k} • ${h.routineTime ?: "anytime"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            creating = false
                            editing = h
                            loadForm(h)
                        }) { Icon(Icons.Default.Edit, contentDescription = "Edit") }
                        IconButton(onClick = { onDeleteHabit(h.id) }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FutureHorizonEditorDialog(
    initialPlan: FutureHorizonPlan?,
    onDismiss: () -> Unit,
    onSave: (FutureHorizonPlan) -> Unit
) {
    var title by remember { mutableStateOf(initialPlan?.title.orEmpty()) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var startDate by remember { mutableStateOf(initialPlan?.startDate?.ifBlank { DateTimeUtils.daysFromNowStr(7) } ?: DateTimeUtils.daysFromNowStr(7)) }
    var startTime by remember { mutableStateOf(initialPlan?.startTime ?: "09:00") }
    var location by remember { mutableStateOf(initialPlan?.location.orEmpty()) }
    var notes by remember { mutableStateOf(initialPlan?.notes.orEmpty()) }
    var checklistRaw by remember {
        mutableStateOf(initialPlan?.checklistItems?.joinToString("\n") { it.text }.orEmpty())
    }
    var offsetDays by remember { mutableStateOf("1") }
    var hardAlarm by remember { mutableStateOf(initialPlan?.advanceReminders?.any { it.intensity == "hard" } == true) }
    var woopOutcome by remember { mutableStateOf(initialPlan?.woopOutcome.orEmpty()) }
    var woopObstacle by remember { mutableStateOf(initialPlan?.woopObstacle.orEmpty()) }
    var woopPlan by remember { mutableStateOf(initialPlan?.woopPlan.orEmpty()) }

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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "🧭 Future Horizon Plan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null && it.isNotBlank()) titleError = null
                    },
                    label = { Text("Event / Trip / Milestone Title") },
                    isError = titleError != null,
                    supportingText = titleError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("HH:mm") }, singleLine = true, modifier = Modifier.weight(0.7f))
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = offsetDays,
                        onValueChange = { offsetDays = it.filter { c -> c.isDigit() } },
                        label = { Text("Remind days before") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(selected = hardAlarm, onClick = { hardAlarm = !hardAlarm }, label = { Text(if (hardAlarm) "🚨 Hard" else "🔔 Normal") }, modifier = Modifier.heightIn(min = 48.dp))
                }
                OutlinedTextField(
                    value = checklistRaw,
                    onValueChange = { checklistRaw = it },
                    label = { Text("Checklist items (1 per line)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                HorizontalDivider()
                Text("Optional WOOP Mental Contrasting (Oettingen 2014)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = woopOutcome, onValueChange = { woopOutcome = it }, label = { Text("Best Outcome (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = woopObstacle, onValueChange = { woopObstacle = it }, label = { Text("Inner Obstacle (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = woopPlan, onValueChange = { woopPlan = it }, label = { Text("Then I will... (If-Then plan)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                val woopSummary = FocusSessionEngine.buildWoopImplementationIntention(woopOutcome, woopObstacle, woopPlan)
                woopSummary.ifThenStatement?.let { stmt ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(stmt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(10.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                titleError = "Enter a plan title."
                            } else {
                                val now = System.currentTimeMillis()
                                val items = checklistRaw.lines().map { it.trim() }.filter { it.isNotBlank() }
                                    .mapIndexed { i, text -> FutureChecklistItem(id = "chk_${now}_$i", text = text, completed = false) }
                                val advVal = (offsetDays.toIntOrNull() ?: 1).coerceAtLeast(1)
                                val plan = (initialPlan ?: FutureHorizonPlan(id = "fhp_$now", createdAt = now)).copy(
                                    title = title.trim(),
                                    startDate = startDate.trim(),
                                    startTime = startTime.trim(),
                                    location = location.trim().takeIf { it.isNotBlank() },
                                    notes = notes.trim().takeIf { it.isNotBlank() },
                                    woopOutcome = woopOutcome.trim().takeIf { it.isNotBlank() },
                                    woopObstacle = woopObstacle.trim().takeIf { it.isNotBlank() },
                                    woopPlan = woopPlan.trim().takeIf { it.isNotBlank() },
                                    checklistItems = items.ifEmpty { initialPlan?.checklistItems.orEmpty() },
                                    advanceReminders = listOf(
                                        AdvanceReminderOffset(
                                            id = "adv_$now",
                                            offsetUnit = "days",
                                            offsetValue = advVal,
                                            enabled = true,
                                            intensity = if (hardAlarm) "hard" else "normal"
                                        )
                                    ),
                                    updatedAt = now
                                )
                                onSave(plan)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Save Plan") }
                }
            }
        }
    }
}

@Composable
fun CreateContractDialog(
    habits: List<NodeItem>,
    maxCoins: Int,
    onDismiss: () -> Unit,
    onCreate: (habitId: String, habitName: String, coins: Int, days: Int) -> Unit
) {
    var selectedHabit by remember { mutableStateOf(habits.firstOrNull()) }
    var stakeStr by remember { mutableStateOf("10") }
    var daysStr by remember { mutableStateOf("7") }

    Dialog(onDismissRequest = onDismiss) {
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
                    "📜 Sign Habit Contract",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text("Stake Carrot Coins (max $maxCoins) and double them on completion!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (habits.isEmpty()) {
                    Text("Add at least one habit before signing a habit contract.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                habits.take(5).forEach { h ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { selectedHabit = h }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = selectedHabit?.id == h.id, onCheckedChange = { selectedHabit = h })
                        Text("${h.e} ${h.n}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stakeStr, onValueChange = { stakeStr = it.filter { c -> c.isDigit() } }, label = { Text("Stake 🪙") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = daysStr, onValueChange = { daysStr = it.filter { c -> c.isDigit() } }, label = { Text("Days (3–30)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val h = selectedHabit ?: return@Button
                            onCreate(h.id, h.n, stakeStr.toIntOrNull() ?: 10, daysStr.toIntOrNull() ?: 7)
                            onDismiss()
                        },
                        enabled = selectedHabit != null,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Stake & Sign") }
                }
            }
        }
    }
}
