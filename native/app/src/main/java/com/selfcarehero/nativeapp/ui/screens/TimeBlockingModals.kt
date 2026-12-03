package com.selfcarehero.nativeapp.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.ConsecutiveBlockSegmentInput
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateOrEditTimeBlockDialog(
    initialBlock: TimeBlockTask?,
    defaultDate: String,
    defaultStartTime: String,
    todayStr: String = DateTimeUtils.todayStr(),
    currentMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
    startHour: Int = 6,
    endHour: Int = 23,
    categories: List<CategoryTag>,
    allTasks: List<TimeBlockTask> = emptyList(),
    systems: List<LifeSystem> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (TimeBlockTask) -> Unit,
    onStartBlock: ((String) -> Unit)? = null,
    onPauseBlock: ((String) -> Unit)? = null,
    onResumeBlock: ((String) -> Unit)? = null,
    onToggleComplete: ((String) -> Unit)? = null,
    onSkipBlock: ((String) -> Unit)? = null,
    onRescheduleBlock: ((String, RescheduleTarget) -> Unit)? = null,
    onOpenFocus: ((TimeBlockTask) -> Unit)? = null,
    onOpenCheckIn: ((TimeBlockTask) -> Unit)? = null,
    onDeleteBlock: ((TimeBlockTask) -> Unit)? = null
) {
    val blockKey = initialBlock?.id ?: "new"
    var title by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.title ?: "") }
    var category by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.category?.ifBlank { null } ?: categories.firstOrNull()?.id ?: "deep-work")
    }
    var energy by rememberSaveable(blockKey) {
        mutableStateOf(TimeBlockLifecycleEngine.energyFromTags(initialBlock?.tags) ?: "medium")
    }
    var dateStr by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.date?.takeIf { it.isNotBlank() } ?: defaultDate)
    }
    var startTime by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.scheduledTime?.takeIf { it.isNotBlank() } ?: defaultStartTime)
    }
    var durationStr by rememberSaveable(blockKey) {
        mutableStateOf((initialBlock?.estimatedDurationMinutes ?: 30).toString())
    }
    var inTimeline by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.inTimeline ?: true) }
    var notes by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.notes ?: "") }
    var linkedSystemId by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.linkedSystemId ?: "") }
    var reminderEnabled by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.reminderEnabled ?: true) }
    var hardAlarmEnabled by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.hardAlarmEnabled ?: false) }
    var validationError by remember(blockKey) { mutableStateOf<String?>(null) }
    var confirmDelete by remember(blockKey) { mutableStateOf(false) }

    val derivedInitial = remember(initialBlock, todayStr, currentMinutes) {
        initialBlock?.let {
            TimeBlockLifecycleEngine.deriveCanonicalBlockState(
                task = it,
                todayStr = todayStr,
                selectedDate = it.date.ifBlank { defaultDate },
                nowMinutes = currentMinutes
            )
        }
    }

    val parsedDuration = durationStr.toIntOrNull()
    val endsAtLabel = remember(inTimeline, startTime, parsedDuration) {
        if (!inTimeline || parsedDuration == null || parsedDuration < 5) {
            null
        } else if (TimeBlockLifecycleEngine.validateTimeBlockDraft("ok", true, startTime, parsedDuration) == null) {
            DateTimeUtils.calculateEndTime(startTime.trim(), parsedDuration)
        } else {
            null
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
                        text = if (initialBlock == null) "New Time Block" else "Edit Time Block",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (derivedInitial != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = derivedInitial.stateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (validationError != null) validationError = null
                    },
                    label = { Text("Block Objective") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Placement", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = inTimeline,
                        onClick = { inTimeline = true; validationError = null },
                        label = { Text("Timeline Slot", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = !inTimeline,
                        onClick = { inTimeline = false; validationError = null },
                        label = { Text("Unscheduled Pool", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }

                if (inTimeline) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateStr,
                            onValueChange = { dateStr = it; validationError = null },
                            label = { Text("Date YYYY-MM-DD") },
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { startTime = it; validationError = null },
                            label = { Text("Start HH:mm") },
                            singleLine = true,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    if (endsAtLabel != null) {
                        Text(
                            text = "Planned window: ${startTime.trim()} - $endsAtLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("07:00", "09:00", "11:00", "13:00", "15:00", "18:00", "20:00").forEach { preset ->
                            FilterChip(
                                selected = startTime == preset,
                                onClick = { startTime = preset; validationError = null },
                                label = { Text(preset, fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val dur = (durationStr.toIntOrNull() ?: 30).coerceAtLeast(5)
                            val slot = TimeBlockLifecycleEngine.findNextFreeTimeSlot(
                                tasks = allTasks,
                                selectedDate = dateStr.ifBlank { defaultDate },
                                durationMinutes = dur,
                                todayStr = todayStr,
                                nowMinutes = currentMinutes,
                                startHour = startHour,
                                endHour = endHour,
                                excludeBlockId = initialBlock?.id
                            )
                            if (slot != null) {
                                startTime = slot.startTime
                                validationError = null
                            } else {
                                validationError = "No open ${dur}m slot left on ${dateStr.ifBlank { defaultDate }}."
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Find Next Free Slot")
                    }
                }

                OutlinedTextField(
                    value = durationStr,
                    onValueChange = {
                        durationStr = it.filter { ch -> ch.isDigit() }
                        if (validationError != null) validationError = null
                    },
                    label = { Text("Planned Duration (minutes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(5, 15, 25, 30, 45, 60, 90).forEach { m ->
                        FilterChip(
                            selected = durationStr == m.toString(),
                            onClick = { durationStr = m.toString(); validationError = null },
                            label = { Text("${m}m", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Energy Demand", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "low" to "☕ Low",
                        "medium" to "🎯 Medium",
                        "high" to "⚡ High",
                        "recovery" to "🌿 Recovery"
                    ).forEach { (id, lbl) ->
                        FilterChip(
                            selected = energy == id,
                            onClick = { energy = id },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.filter { it.isArchived != true }.forEach { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text("${cat.icon} ${cat.name}", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (systems.isNotEmpty()) {
                    Text("Link Life System (Optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = linkedSystemId.isBlank(),
                            onClick = { linkedSystemId = "" },
                            label = { Text("None", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        systems.filter { it.status != "archived" }.take(6).forEach { sys ->
                            FilterChip(
                                selected = linkedSystemId == sys.id,
                                onClick = { linkedSystemId = sys.id },
                                label = { Text("${sys.icon} ${sys.name}", fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Planned Notes / Context") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Notification Reminder", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        modifier = Modifier.semantics {
                            contentDescription = "Notification Reminder"
                            stateDescription = if (reminderEnabled) "On" else "Off"
                        }
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hard Lockscreen Alarm", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Fires full-screen alarm at block start", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = hardAlarmEnabled,
                        onCheckedChange = { hardAlarmEnabled = it },
                        modifier = Modifier.semantics {
                            contentDescription = "Hard Lockscreen Alarm"
                            stateDescription = if (hardAlarmEnabled) "On" else "Off"
                        }
                    )
                }

                if (initialBlock != null && derivedInitial != null) {
                    HorizontalDivider()
                    Text("Lifecycle & Quick Reschedule", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (derivedInitial.canonicalState != CanonicalBlockState.COMPLETED) {
                            if (derivedInitial.isPaused) {
                                onResumeBlock?.let { resumeCb ->
                                    OutlinedButton(
                                        onClick = { resumeCb(initialBlock.id); onDismiss() },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resume", fontSize = 11.sp)
                                    }
                                }
                            } else if (derivedInitial.canonicalState == CanonicalBlockState.ACTIVE) {
                                onPauseBlock?.let { pauseCb ->
                                    OutlinedButton(
                                        onClick = { pauseCb(initialBlock.id); onDismiss() },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pause", fontSize = 11.sp)
                                    }
                                }
                            } else {
                                onStartBlock?.let { startCb ->
                                    OutlinedButton(
                                        onClick = { startCb(initialBlock.id); onDismiss() },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Start Now", fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        onOpenFocus?.let { focusCb ->
                            OutlinedButton(
                                onClick = { focusCb(initialBlock); onDismiss() },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Focus Timer", fontSize = 11.sp)
                            }
                        }

                        onToggleComplete?.let { doneCb ->
                            OutlinedButton(
                                onClick = { doneCb(initialBlock.id); onDismiss() },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (derivedInitial.canonicalState == CanonicalBlockState.COMPLETED) "Reopen" else "Complete",
                                    fontSize = 11.sp
                                )
                            }
                        }

                        onOpenCheckIn?.let { checkInCb ->
                            OutlinedButton(
                                onClick = { onDismiss(); checkInCb(initialBlock) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Check In", fontSize = 11.sp) }
                        }

                        if (derivedInitial.canonicalState != CanonicalBlockState.SKIPPED) {
                            onSkipBlock?.let { skipCb ->
                                OutlinedButton(
                                    onClick = { skipCb(initialBlock.id); onDismiss() },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Skip", fontSize = 11.sp)
                                }
                            }
                        }

                        onRescheduleBlock?.let { reschedCb ->
                            OutlinedButton(
                                onClick = {
                                    reschedCb(
                                        initialBlock.id,
                                        RescheduleTarget.NextFree(
                                            dateStr = dateStr.ifBlank { defaultDate },
                                            nowMinutes = currentMinutes,
                                            todayStr = todayStr,
                                            startHour = startHour,
                                            endHour = endHour
                                        )
                                    )
                                    onDismiss()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Next Free", fontSize = 11.sp) }

                            if (initialBlock.inTimeline) {
                                OutlinedButton(
                                    onClick = {
                                        reschedCb(initialBlock.id, RescheduleTarget.OffsetMinutes(30, todayStr))
                                        onDismiss()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("+30m", fontSize = 11.sp) }
                            }

                            OutlinedButton(
                                onClick = {
                                    reschedCb(initialBlock.id, RescheduleTarget.Tomorrow(todayStr = todayStr))
                                    onDismiss()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Tomorrow", fontSize = 11.sp) }

                            if (initialBlock.inTimeline) {
                                OutlinedButton(
                                    onClick = {
                                        reschedCb(initialBlock.id, RescheduleTarget.Unscheduled)
                                        onDismiss()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Move to Pool", fontSize = 11.sp) }
                            }
                        }
                    }

                    if (onDeleteBlock != null) {
                        if (!confirmDelete) {
                            OutlinedButton(
                                onClick = { confirmDelete = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Remove Block")
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { confirmDelete = false },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Keep") }
                                Button(
                                    onClick = { onDeleteBlock(initialBlock); onDismiss() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Confirm Remove") }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Cancel") }
                    Button(
                        onClick = {
                            val dur = durationStr.toIntOrNull()
                            val cleanStart = startTime.trim()
                            val error = TimeBlockLifecycleEngine.validateTimeBlockDraft(
                                title = title,
                                inTimeline = inTimeline,
                                scheduledTime = cleanStart,
                                durationMinutes = dur
                            )
                            if (error != null) {
                                validationError = error
                                return@Button
                            }
                            val safeDur = dur!!.coerceIn(5, 480)
                            val plannedEnd = if (inTimeline) DateTimeUtils.calculateEndTime(cleanStart, safeDur) else null
                            val nextTags = TimeBlockLifecycleEngine.withEnergyTag(initialBlock?.tags, energy)
                            val block = (initialBlock ?: TimeBlockTask(id = "tb_${System.currentTimeMillis()}")).copy(
                                title = title.trim(),
                                category = category,
                                estimatedDurationMinutes = safeDur,
                                actualDurationMinutes = initialBlock?.actualDurationMinutes?.takeIf { it > 0 } ?: safeDur,
                                scheduledTime = if (inTimeline) cleanStart else "",
                                plannedEndTime = plannedEnd,
                                date = dateStr.trim().ifBlank { defaultDate },
                                inTimeline = inTimeline,
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                                linkedSystemId = linkedSystemId.takeIf { it.isNotBlank() },
                                tags = nextTags.takeIf { it.isNotEmpty() },
                                reminderEnabled = reminderEnabled,
                                hardAlarmEnabled = hardAlarmEnabled
                            )
                            onSave(block)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
                Text("⏱️ Accountability Check-In", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                Text("⚡ Split Consecutive Range", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                                    IconButton(onClick = { segments.removeAt(idx) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove segment", modifier = Modifier.size(18.dp))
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
                Text("⏱️ Log Unplanned Time", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                Text("🌙 Daily Shutdown Ritual", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Focus Execution Score: ${preview.focusScorePercent}%", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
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
