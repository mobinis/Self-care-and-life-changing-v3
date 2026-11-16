package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.ConsecutiveBlockSegmentInput
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditTimeBlockDialog(
    initialBlock: TimeBlockTask?,
    defaultDate: String,
    defaultStartTime: String,
    categories: List<CategoryTag>,
    existingDayBlocks: List<ConnectedTimeBlock>,
    onDismiss: () -> Unit,
    onSave: (TimeBlockTask) -> Unit
) {
    var title by remember { mutableStateOf(initialBlock?.title ?: "") }
    var category by remember { mutableStateOf(initialBlock?.category ?: categories.firstOrNull()?.id ?: "deep-work") }
    var dateStr by remember { mutableStateOf(initialBlock?.date?.takeIf { it.isNotBlank() } ?: defaultDate) }
    var startTime by remember { mutableStateOf(initialBlock?.scheduledTime?.takeIf { it.isNotBlank() } ?: defaultStartTime) }
    var durationStr by remember { mutableStateOf((initialBlock?.estimatedDurationMinutes ?: 45).toString()) }
    var inTimeline by remember { mutableStateOf(initialBlock?.inTimeline ?: true) }
    var notes by remember { mutableStateOf(initialBlock?.notes ?: "") }
    var reminderEnabled by remember { mutableStateOf(initialBlock?.reminderEnabled ?: true) }
    var hardAlarmEnabled by remember { mutableStateOf(initialBlock?.hardAlarmEnabled ?: false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initialBlock == null) "New Time Block" else "Edit Time Block",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Block Objective") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Place on Timeline", fontWeight = FontWeight.SemiBold)
                    Switch(checked = inTimeline, onCheckedChange = { inTimeline = it })
                }

                if (inTimeline) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateStr,
                            onValueChange = { dateStr = it },
                            label = { Text("Date YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it },
                            label = { Text("Start HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("07:00", "09:00", "11:00", "13:00", "15:00", "18:00", "20:00").forEach { preset ->
                            FilterChip(
                                selected = startTime == preset,
                                onClick = { startTime = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val dur = (durationStr.toIntOrNull() ?: 30).coerceAtLeast(10)
                            val slot = TimeBlockingEngine.findNextFreeSlot(existingDayBlocks, dur)
                            if (slot != null) {
                                startTime = slot.first
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Auto-Fit Next Free Slot")
                    }
                }

                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Planned Duration (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 25, 30, 45, 60, 90).forEach { m ->
                        FilterChip(
                            selected = durationStr == m.toString(),
                            onClick = { durationStr = m.toString() },
                            label = { Text("${m}m", fontSize = 11.sp) }
                        )
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.filter { it.isArchived != true }.forEach { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text("${cat.icon} ${cat.name}", fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Planned Notes / Context") },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Notification Reminder", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hard Lockscreen Alarm", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Fires full-screen alarm at block start", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = hardAlarmEnabled, onCheckedChange = { hardAlarmEnabled = it })
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                val dur = (durationStr.toIntOrNull() ?: 30).coerceIn(5, 360)
                                val safeStart = startTime.ifBlank { "09:00" }
                                val plannedEnd = if (inTimeline) DateTimeUtils.calculateEndTime(safeStart, dur) else null
                                val block = (initialBlock ?: TimeBlockTask(id = "tb_${System.currentTimeMillis()}")).copy(
                                    title = title.trim(),
                                    category = category,
                                    estimatedDurationMinutes = dur,
                                    actualDurationMinutes = initialBlock?.actualDurationMinutes?.takeIf { it > 0 } ?: dur,
                                    scheduledTime = if (inTimeline) safeStart else "",
                                    plannedEndTime = plannedEnd,
                                    date = dateStr.ifBlank { defaultDate },
                                    inTimeline = inTimeline,
                                    notes = notes.trim(),
                                    reminderEnabled = reminderEnabled,
                                    hardAlarmEnabled = hardAlarmEnabled
                                )
                                onSave(block)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Block") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EndOfBlockCheckInDialog(
    block: TimeBlockTask,
    onDismiss: () -> Unit,
    onSubmit: (outcome: String, actualDurationMinutes: Int, actualActivity: String?, actualNotes: String?, contextReason: String?) -> Unit
) {
    val pva = remember(block) { TimeBlockingEngine.computeTaskPlannedVsActual(block) }
    val outcomes = listOf(
        "completed" to "Completed",
        "overran" to "Overran",
        "partly_done" to "Partly Done",
        "replaced" to "Replaced",
        "blocked" to "Blocked",
        "postponed" to "Postponed",
        "abandoned" to "Abandoned",
        "not_started" to "Not Started",
        "skipped" to "Skipped",
        "interrupted" to "Interrupted",
        "rescheduled" to "Rescheduled"
    )
    var outcome by remember { mutableStateOf(block.outcome ?: "completed") }
    var actualDurStr by remember { mutableStateOf((block.actualDurationMinutes.takeIf { it > 0 } ?: block.estimatedDurationMinutes).toString()) }
    var actualActivity by remember { mutableStateOf(block.actualActivity ?: block.title) }
    var contextReason by remember { mutableStateOf(block.contextReason ?: "") }
    var actualNotes by remember { mutableStateOf(block.actualNotes ?: block.notes ?: "") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("⏱️ Accountability Check-In", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(block.title, fontWeight = FontWeight.Bold)
                        Text(
                            "Planned: ${pva.plannedStartTime}–${pva.plannedEndTime} (${pva.plannedDurationMinutes}m) • Variance: ${pva.differenceLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text("Execution Outcome", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    outcomes.forEach { (id, label) ->
                        FilterChip(
                            selected = outcome == id,
                            onClick = { outcome = id },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = actualDurStr,
                    onValueChange = { actualDurStr = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Actual Minutes Spent") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actualActivity,
                    onValueChange = { actualActivity = it },
                    label = { Text("Actual Activity Executed") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contextReason,
                    onValueChange = { contextReason = it },
                    label = { Text("Context / Blocker Reason (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = actualNotes,
                    onValueChange = { actualNotes = it },
                    label = { Text("Reflection & Actual Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val dur = (actualDurStr.toIntOrNull() ?: block.estimatedDurationMinutes).coerceAtLeast(1)
                            onSubmit(outcome, dur, actualActivity, actualNotes, contextReason)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Log Check-In") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConsecutiveRangeSplitDialog(
    defaultDate: String,
    categories: List<CategoryTag>,
    onDismiss: () -> Unit,
    onSplit: (dateStr: String, startTime: String, segments: List<ConsecutiveBlockSegmentInput>) -> Unit
) {
    var startTime by remember { mutableStateOf("09:00") }
    val segments = remember {
        mutableStateListOf(
            ConsecutiveBlockSegmentInput(title = "Deep Focus Segment", durationMinutes = 25, category = "deep-work"),
            ConsecutiveBlockSegmentInput(title = "Active Unwind", durationMinutes = 10, category = "recovery")
        )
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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("⚡ Split Consecutive Range", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Text("Build chained back-to-back blocks starting from a single time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = startTime,
                    onValueChange = { startTime = it },
                    label = { Text("Series Start Time (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                segments.forEachIndexed { idx, seg ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Block #${idx + 1}", fontWeight = FontWeight.Bold)
                                if (segments.size > 1) {
                                    IconButton(onClick = { segments.removeAt(idx) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove segment", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = seg.title,
                                onValueChange = { segments[idx] = seg.copy(title = it) },
                                label = { Text("Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                listOf(10, 15, 25, 45).forEach { mins ->
                                    FilterChip(
                                        selected = seg.durationMinutes == mins,
                                        onClick = { segments[idx] = seg.copy(durationMinutes = mins) },
                                        label = { Text("${mins}m", fontSize = 11.sp) }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                categories.take(4).forEach { cat ->
                                    FilterChip(
                                        selected = seg.category == cat.id,
                                        onClick = { segments[idx] = seg.copy(category = cat.id) },
                                        label = { Text("${cat.icon} ${cat.id}", fontSize = 10.sp) }
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        segments.add(ConsecutiveBlockSegmentInput(title = "Next Block", durationMinutes = 20, category = "deep-work"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.size(4.dp))
                    Text("Add Chained Segment")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSplit(defaultDate, startTime.ifBlank { "09:00" }, segments.toList())
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Create Series") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnplannedTimeLogDialog(
    dateStr: String,
    plannedTasks: List<TimeBlockTask>,
    categories: List<CategoryTag>,
    onDismiss: () -> Unit,
    onSave: (startTime: String, endTime: String, title: String, category: String, notes: String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("14:00") }
    var endTime by remember { mutableStateOf("14:30") }
    var category by remember { mutableStateOf("admin") }
    var notes by remember { mutableStateOf("") }

    val overlap = remember(dateStr, startTime, endTime, plannedTasks) {
        TimeBlockingEngine.checkUnplannedTimeOverlap(
            date = dateStr,
            startTime = startTime.ifBlank { "14:00" },
            endTime = endTime.ifBlank { "14:30" },
            durationMinutes = 30,
            plannedTasks = plannedTasks
        )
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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("⏱️ Log Unplanned Time", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("What happened?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (overlap.hasOverlap) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(overlap.conflictMessage, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.filter { it.isArchived != true }.take(6).forEach { cat ->
                        FilterChip(selected = category == cat.id, onClick = { category = cat.id }, label = { Text("${cat.icon} ${cat.id}", fontSize = 11.sp) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onSave(startTime.ifBlank { "14:00" }, endTime.ifBlank { "14:30" }, title.trim(), category, notes)
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Save Log") }
                }
            }
        }
    }
}

@Composable
fun DailyShutdownRitualDialog(
    dateStr: String,
    tasks: List<TimeBlockTask>,
    onDismiss: () -> Unit,
    onConfirmShutdown: (rolloverToTomorrow: Boolean) -> Unit
) {
    var rollover by remember { mutableStateOf(true) }
    val tomorrow = remember(dateStr) { DateTimeUtils.addDays(dateStr, 1) }
    val preview = remember(tasks, dateStr, rollover) {
        TimeBlockingEngine.prepareDailyShutdownRollover(tasks, dateStr, rollover, tomorrow)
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("🌙 Daily Shutdown Ritual", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Focus Execution Score: ${preview.focusScorePercent}%", fontWeight = FontWeight.Black, style = MaterialTheme.typography.titleMedium)
                        Text("Completed today: ${preview.completedCount} timeline blocks", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(checked = rollover, onCheckedChange = { rollover = it })
                    Text(
                        "Roll unfinished blocks into tomorrow's unscheduled pool ($tomorrow)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onConfirmShutdown(rollover)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Complete Shutdown") }
                }
            }
        }
    }
}
