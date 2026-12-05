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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.CanonicalBlockState
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.ConsecutiveBlockSegmentInput
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import com.selfcarehero.nativeapp.ui.theme.CairnStatusWarn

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
    onDeleteBlock: ((TimeBlockTask) -> Unit)? = null,
    onDuplicateBlock: ((TimeBlockTask) -> Unit)? = null,
    onPauseOrRetirePlan: ((blockId: String, action: String) -> Unit)? = null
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
    var placementMode by rememberSaveable(blockKey) {
        mutableStateOf(
            when {
                initialBlock?.isFlexible == true -> "flexible"
                initialBlock?.inTimeline == false -> "unscheduled"
                else -> "exact"
            }
        )
    }
    var startTime by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.scheduledTime?.takeIf { it.isNotBlank() } ?: defaultStartTime)
    }
    var windowStart by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.windowStart?.takeIf { it.isNotBlank() } ?: "09:00")
    }
    var windowEnd by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.windowEnd?.takeIf { it.isNotBlank() } ?: "12:00")
    }
    var durationStr by rememberSaveable(blockKey) {
        mutableStateOf((initialBlock?.estimatedDurationMinutes ?: 30).toString())
    }
    var bufferMinutes by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.bufferMinutes ?: 0) }
    var origin by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.origin?.takeIf { it.isNotBlank() } ?: "scheduled")
    }
    var isProtectedRecovery by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.isProtectedRecovery == true)
    }
    var showVariantsEditor by rememberSaveable(blockKey) {
        mutableStateOf(
            !initialBlock?.minimumTitle.isNullOrBlank() ||
                initialBlock?.minimumDurationMinutes != null ||
                !initialBlock?.stretchTitle.isNullOrBlank() ||
                initialBlock?.stretchDurationMinutes != null
        )
    }
    var activeScopeVariant by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.activeScopeVariant ?: "standard")
    }
    var minimumTitle by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.minimumTitle ?: "") }
    var minimumDurationStr by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.minimumDurationMinutes?.toString() ?: "")
    }
    var stretchTitle by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.stretchTitle ?: "") }
    var stretchDurationStr by rememberSaveable(blockKey) {
        mutableStateOf(initialBlock?.stretchDurationMinutes?.toString() ?: "")
    }
    var notes by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.notes ?: "") }
    var linkedSystemId by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.linkedSystemId ?: "") }
    var reminderEnabled by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.reminderEnabled ?: true) }
    var hardAlarmEnabled by rememberSaveable(blockKey) { mutableStateOf(initialBlock?.hardAlarmEnabled ?: false) }
    var validationError by remember(blockKey) { mutableStateOf<String?>(null) }
    var confirmDelete by remember(blockKey) { mutableStateOf(false) }

    val inTimeline = placementMode != "unscheduled"
    val isFlexible = placementMode == "flexible"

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
    val endsAtLabel = remember(placementMode, startTime, parsedDuration) {
        if (placementMode != "exact" || parsedDuration == null || parsedDuration < 5) {
            null
        } else if (TimeBlockLifecycleEngine.validateTimeBlockDraft("ok", true, startTime, parsedDuration) == null) {
            DateTimeUtils.calculateEndTime(startTime.trim(), parsedDuration)
        } else {
            null
        }
    }

    val conflictReport = remember(allTasks, dateStr, placementMode, startTime, parsedDuration, bufferMinutes, initialBlock?.id) {
        if (placementMode == "exact" && TimeBlockLifecycleEngine.isValidHHMM(startTime) && (parsedDuration ?: 0) >= 5) {
            TimeBlockLifecycleEngine.detectBlockDraftConflicts(
                tasks = allTasks,
                candidateDate = dateStr.ifBlank { defaultDate },
                candidateStartTime = startTime.trim(),
                candidateDurationMinutes = parsedDuration ?: 30,
                candidateBufferMinutes = bufferMinutes,
                excludeBlockId = initialBlock?.id
            )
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "exact" to "Exact Slot",
                        "flexible" to "Flexible Window",
                        "unscheduled" to "Unscheduled Pool"
                    ).forEach { (id, lbl) ->
                        FilterChip(
                            selected = placementMode == id,
                            onClick = { placementMode = id; validationError = null },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (placementMode == "exact") {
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
                            text = "Planned slot: ${startTime.trim()} - $endsAtLabel" +
                                if (bufferMinutes > 0) " (+${bufferMinutes}m buffer)" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (conflictReport != null && (conflictReport.hasOverlap || conflictReport.hasBufferCollision)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, CairnStatusWarn)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = CairnStatusWarn, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${conflictReport.explanation}. Adjust time, tap Next Free Slot, or save intentionally.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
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
                } else if (placementMode == "flexible") {
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it; validationError = null },
                        label = { Text("Date YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = windowStart,
                            onValueChange = { windowStart = it; validationError = null },
                            label = { Text("Window start") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = windowEnd,
                            onValueChange = { windowEnd = it; validationError = null },
                            label = { Text("Window end") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Flexible windows stay fluid inside $windowStart–$windowEnd without pinning to an exact minute.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

                Text("Transition Buffer After Block", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 5, 10, 15, 30).forEach { buf ->
                        FilterChip(
                            selected = bufferMinutes == buf,
                            onClick = { bufferMinutes = buf },
                            label = { Text(if (buf == 0) "No buffer" else "+${buf}m", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Origin", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "scheduled" to "Scheduled",
                        "unscheduled" to "Unscheduled",
                        "recovery" to "Recovery",
                        "spontaneous" to "Spontaneous"
                    ).forEach { (id, lbl) ->
                        FilterChip(
                            selected = origin == id,
                            onClick = { origin = id },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Protected Recovery Space", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Guarded breathing room on timeline", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = isProtectedRecovery,
                        onCheckedChange = { isProtectedRecovery = it },
                        modifier = Modifier.semantics {
                            contentDescription = "Protected Recovery Space"
                            stateDescription = if (isProtectedRecovery) "On" else "Off"
                        }
                    )
                }

                OutlinedButton(
                    onClick = { showVariantsEditor = !showVariantsEditor },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text(if (showVariantsEditor) "Hide Min / Std / Stretch Scope" else "Configure Min / Std / Stretch Scope", fontSize = 12.sp)
                }

                if (showVariantsEditor) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Active Scope Variant", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("minimum" to "Min", "standard" to "Standard", "stretch" to "Stretch").forEach { (k, lbl) ->
                                    FilterChip(
                                        selected = activeScopeVariant == k,
                                        onClick = { activeScopeVariant = k },
                                        label = { Text(lbl, fontSize = 11.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = minimumTitle,
                                    onValueChange = { minimumTitle = it },
                                    label = { Text("Minimum step title") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = minimumDurationStr,
                                    onValueChange = { minimumDurationStr = it.filter { ch -> ch.isDigit() }.take(3) },
                                    label = { Text("Min m") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = stretchTitle,
                                    onValueChange = { stretchTitle = it },
                                    label = { Text("Stretch step title") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = stretchDurationStr,
                                    onValueChange = { stretchDurationStr = it.filter { ch -> ch.isDigit() }.take(3) },
                                    label = { Text("Stretch m") },
                                    singleLine = true,
                                    modifier = Modifier.weight(0.6f)
                                )
                            }
                        }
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
                            onDuplicateBlock?.let { dupCb ->
                                OutlinedButton(
                                    onClick = { dupCb(initialBlock); onDismiss() },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Duplicate", fontSize = 11.sp) }
                            }

                            onPauseOrRetirePlan?.let { prCb ->
                                OutlinedButton(
                                    onClick = { prCb(initialBlock.id, "pause"); onDismiss() },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Pause Plan", fontSize = 11.sp) }

                                OutlinedButton(
                                    onClick = { prCb(initialBlock.id, "retire"); onDismiss() },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Retire Plan", fontSize = 11.sp) }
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
                            val validateExact = placementMode == "exact"
                            if (placementMode == "flexible" && (!TimeBlockLifecycleEngine.isValidHHMM(windowStart) || !TimeBlockLifecycleEngine.isValidHHMM(windowEnd))) {
                                validationError = "Enter valid HH:mm flexible window bounds (e.g. 09:00 and 12:00)."
                                return@Button
                            }
                            val error = TimeBlockLifecycleEngine.validateTimeBlockDraft(
                                title = title,
                                inTimeline = validateExact,
                                scheduledTime = cleanStart,
                                durationMinutes = dur
                            )
                            if (error != null) {
                                validationError = error
                                return@Button
                            }
                            val safeDur = dur!!.coerceIn(5, 480)
                            val plannedEnd = if (validateExact) DateTimeUtils.calculateEndTime(cleanStart, safeDur) else null
                            val nextTags = TimeBlockLifecycleEngine.withEnergyTag(initialBlock?.tags, energy)
                            val block = (initialBlock ?: TimeBlockTask(id = "tb_${System.currentTimeMillis()}")).copy(
                                title = title.trim(),
                                category = category,
                                estimatedDurationMinutes = safeDur,
                                actualDurationMinutes = initialBlock?.actualDurationMinutes?.takeIf { it > 0 } ?: safeDur,
                                scheduledTime = if (validateExact) cleanStart else "",
                                plannedEndTime = plannedEnd,
                                date = dateStr.trim().ifBlank { defaultDate },
                                inTimeline = inTimeline,
                                notes = notes.trim().takeIf { it.isNotEmpty() },
                                linkedSystemId = linkedSystemId.takeIf { it.isNotBlank() },
                                tags = nextTags.takeIf { it.isNotEmpty() },
                                reminderEnabled = reminderEnabled,
                                hardAlarmEnabled = hardAlarmEnabled,
                                isFlexible = if (isFlexible) true else null,
                                windowStart = if (isFlexible) windowStart.trim() else null,
                                windowEnd = if (isFlexible) windowEnd.trim() else null,
                                origin = origin,
                                bufferMinutes = bufferMinutes.takeIf { it > 0 },
                                isProtectedRecovery = if (isProtectedRecovery) true else null,
                                standardTitle = title.trim(),
                                standardDurationMinutes = safeDur,
                                minimumTitle = minimumTitle.trim().ifBlank { null },
                                minimumDurationMinutes = minimumDurationStr.toIntOrNull()?.coerceIn(5, 240),
                                stretchTitle = stretchTitle.trim().ifBlank { null },
                                stretchDurationMinutes = stretchDurationStr.toIntOrNull()?.coerceIn(5, 480),
                                activeScopeVariant = activeScopeVariant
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
                    .imePadding()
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
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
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
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val dur = (actualDurStr.toIntOrNull() ?: block.estimatedDurationMinutes).coerceAtLeast(1)
                            onSubmit(outcome, dur, actualActivity, actualNotes, contextReason)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
                    .imePadding()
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
                                        label = { Text("${mins}m", fontSize = 11.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                categories.take(4).forEach { cat ->
                                    FilterChip(
                                        selected = seg.category == cat.id,
                                        onClick = { segments[idx] = seg.copy(category = cat.id) },
                                        label = { Text("${cat.icon} ${cat.id}", fontSize = 10.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp)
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.size(4.dp))
                    Text("Add Chained Segment")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            onSplit(defaultDate, startTime.ifBlank { "09:00" }, segments.toList())
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
    initialLog: UnplannedTimeLog? = null,
    initialOriginBlockId: String? = null,
    connectedTasks: List<ConnectedTask> = emptyList(),
    nodes: List<NodeItem> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (startTime: String, endTime: String, title: String, category: String, notes: String?) -> Unit = { _, _, _, _, _ -> },
    onSaveDraft: ((TimeBlockLifecycleEngine.PastTimeLogDraft) -> Unit)? = null,
    onDelete: ((String) -> Unit)? = null
) {
    val logKey = "${initialLog?.id ?: "new"}|${initialOriginBlockId ?: ""}|$dateStr"
    val prelinkedBlock = remember(initialOriginBlockId, plannedTasks) {
        initialOriginBlockId?.let { id -> plannedTasks.firstOrNull { it.id == id } }
    }
    val initialNormalized = remember(initialLog, dateStr) {
        initialLog?.let { TimeBlockLifecycleEngine.normalizePastTimeLog(it, todayStr = dateStr) }
    }
    val isEditing = initialNormalized != null

    var title by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.title ?: prelinkedBlock?.title ?: "")
    }
    var timePrecision by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.timePrecision ?: "approximate")
    }
    var timePeriod by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.timePeriod ?: "anytime")
    }
    var durationStr by rememberSaveable(logKey) {
        mutableStateOf(
            (initialNormalized?.durationMinutes ?: prelinkedBlock?.estimatedDurationMinutes ?: 30)
                .coerceIn(5, 1440)
                .toString()
        )
    }
    var startTime by rememberSaveable(logKey) {
        mutableStateOf(
            initialNormalized?.startTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }
                ?: prelinkedBlock?.scheduledTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }
                ?: ""
        )
    }
    var endTime by rememberSaveable(logKey) {
        mutableStateOf(
            initialNormalized?.endTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }
                ?: prelinkedBlock?.plannedEndTime?.takeIf { TimeBlockLifecycleEngine.isValidHHMM(it) }
                ?: ""
        )
    }
    var origin by rememberSaveable(logKey) {
        mutableStateOf(
            initialNormalized?.origin
                ?: if (prelinkedBlock != null) "planned" else "unscheduled"
        )
    }
    var linkedBlockId by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.linkedBlockId ?: prelinkedBlock?.id ?: "")
    }
    var linkedTaskId by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.linkedTaskId ?: "")
    }
    var whatWasDone by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.whatWasDone ?: "")
    }
    var outcome by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.outcome ?: "completed")
    }
    var partialPercentStr by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.partialCompletionPercent?.toString() ?: "")
    }
    var interrupted by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.interrupted == true)
    }
    var frictionTagsCsv by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.frictionTags.orEmpty().joinToString(","))
    }
    var frictionReason by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.frictionReason ?: "")
    }
    var nextAdjustment by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.nextAdjustment ?: "")
    }
    var category by rememberSaveable(logKey) {
        mutableStateOf(
            initialNormalized?.category?.ifBlank { null }
                ?: prelinkedBlock?.category?.ifBlank { null }
                ?: "admin"
        )
    }
    var notes by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.notes ?: "")
    }
    var energyBefore by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.energyBefore ?: "")
    }
    var energyAfter by rememberSaveable(logKey) {
        mutableStateOf(initialNormalized?.energyAfter ?: "")
    }
    var validationError by remember(logKey) { mutableStateOf<String?>(null) }
    var confirmDelete by remember(logKey) { mutableStateOf(false) }

    val selectedFrictionTags = remember(frictionTagsCsv) {
        frictionTagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }
    val parsedDuration = durationStr.trim().toIntOrNull() ?: 0

    val sameDayPlannedBlocks = remember(plannedTasks, dateStr) {
        TimeBlockingEngine.sortTimeBlockTasksChronologically(
            plannedTasks.filter { it.date == dateStr && it.inTimeline }
        )
    }
    val existingTaskOptions = remember(plannedTasks, connectedTasks, nodes) {
        val list = mutableListOf<Triple<String, String, String>>() // id, label, categoryHint
        plannedTasks.filter { !it.inTimeline }.take(12).forEach { b ->
            list.add(Triple(b.id, "Unscheduled block: ${b.title}", b.category))
        }
        connectedTasks.filter { it.status != "done" }.take(12).forEach { t ->
            list.add(Triple(t.id, "Task: ${t.title}", "deep-work"))
        }
        nodes.filter { it.isArchived != true && it.n.isNotBlank() }.take(10).forEach { n ->
            list.add(Triple(n.id, "Practice: ${n.n}", "health"))
        }
        list
    }

    val linkResolution = remember(initialNormalized, origin, linkedBlockId, linkedTaskId, plannedTasks, connectedTasks, nodes) {
        val probe = UnplannedTimeLog(
            origin = origin,
            linkedBlockId = linkedBlockId.ifBlank { null },
            linkedTaskId = linkedTaskId.ifBlank { null }
        )
        TimeBlockLifecycleEngine.resolvePastTimeLinkStatus(
            log = probe,
            blocks = plannedTasks,
            tasks = connectedTasks,
            nodes = nodes
        )
    }

    val overlap = remember(dateStr, timePrecision, startTime, endTime, parsedDuration, plannedTasks) {
        if (timePrecision == "exact" && TimeBlockLifecycleEngine.isValidHHMM(startTime)) {
            TimeBlockingEngine.checkUnplannedTimeOverlap(
                date = dateStr,
                startTime = startTime.trim(),
                endTime = endTime.trim(),
                durationMinutes = parsedDuration.coerceIn(5, 1440),
                plannedTasks = plannedTasks
            )
        } else {
            TimeBlockingEngine.checkUnplannedTimeOverlap(
                date = dateStr,
                startTime = "",
                plannedTasks = emptyList()
            )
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
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isEditing) "Edit Past Time Log" else "Log Past Time",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Record what actually happened on ${DateTimeUtils.getDayLabel(dateStr)} without modifying planned blocks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("What happened? *") },
                    placeholder = { Text("e.g., Client call, deep reading, walk") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Precision Toggle: Approximate Window vs Exact Times
                Text("Time precision", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "approximate" to "Approximate window",
                        "exact" to "Exact times"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = timePrecision == id,
                            onClick = {
                                timePrecision = id
                                validationError = null
                                if (id == "exact" && startTime.isBlank()) {
                                    startTime = "14:00"
                                    endTime = DateTimeUtils.calculateEndTime("14:00", (durationStr.toIntOrNull() ?: 30).coerceIn(5, 1440))
                                }
                            },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        )
                    }
                }

                if (timePrecision == "approximate") {
                    Text("Time of day", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("morning", "afternoon", "evening", "night", "anytime").forEach { period ->
                            FilterChip(
                                selected = timePeriod == period,
                                onClick = { timePeriod = period },
                                label = { Text(TimeBlockLifecycleEngine.formatPastTimePeriodLabel(period), fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(
                        text = "Counts toward daily time totals without fabricating clock timestamps on your timeline.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = startTime,
                            onValueChange = { raw ->
                                startTime = raw
                                validationError = null
                                val endClean = endTime.trim()
                                if (TimeBlockLifecycleEngine.isValidHHMM(raw) && TimeBlockLifecycleEngine.isValidHHMM(endClean)) {
                                    val sM = DateTimeUtils.parseTimeMinutes(raw.trim())
                                    val eM = DateTimeUtils.parseTimeMinutes(endClean)
                                    if (eM > sM) {
                                        durationStr = (eM - sM).coerceIn(5, 1440).toString()
                                    }
                                }
                            },
                            label = { Text("Start HH:mm") },
                            placeholder = { Text("14:00") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = endTime,
                            onValueChange = { raw ->
                                endTime = raw
                                validationError = null
                                val startClean = startTime.trim()
                                if (TimeBlockLifecycleEngine.isValidHHMM(startClean) && TimeBlockLifecycleEngine.isValidHHMM(raw)) {
                                    val sM = DateTimeUtils.parseTimeMinutes(startClean)
                                    val eM = DateTimeUtils.parseTimeMinutes(raw.trim())
                                    if (eM > sM) {
                                        durationStr = (eM - sM).coerceIn(5, 1440).toString()
                                    }
                                }
                            },
                            label = { Text("End HH:mm") },
                            placeholder = { Text("14:30") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (overlap.hasOverlap) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, CairnStatusWarn)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = CairnStatusWarn)
                                Text(overlap.conflictMessage, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Duration Presets & Exact Minutes Input
                Text("Duration spent (minutes)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(15, 30, 45, 60, 90).forEach { preset ->
                        FilterChip(
                            selected = durationStr.trim() == preset.toString(),
                            onClick = {
                                durationStr = preset.toString()
                                validationError = null
                                if (timePrecision == "exact" && TimeBlockLifecycleEngine.isValidHHMM(startTime)) {
                                    endTime = DateTimeUtils.calculateEndTime(startTime.trim(), preset)
                                }
                            },
                            label = { Text("${preset}m", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = {
                        durationStr = it.filter { ch -> ch.isDigit() }.take(4)
                        validationError = null
                    },
                    label = { Text("Minutes (5–1440)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // Origin & Non-Destructive Linkage
                Text("Where this time came from", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "unscheduled" to "Unscheduled",
                        "planned" to "Planned block",
                        "existing_task" to "Existing task"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = origin == id,
                            onClick = {
                                origin = id
                                if (id == "unscheduled") {
                                    linkedBlockId = ""
                                    linkedTaskId = ""
                                } else if (id == "planned") {
                                    linkedTaskId = ""
                                } else {
                                    linkedBlockId = ""
                                }
                            },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (origin == "planned") {
                    Text(
                        text = "Links for honest review only — original planned block timing stays untouched.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (sameDayPlannedBlocks.isEmpty()) {
                        Text(
                            text = "No scheduled blocks on ${DateTimeUtils.getDayLabel(dateStr)}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            sameDayPlannedBlocks.take(10).forEach { block ->
                                FilterChip(
                                    selected = linkedBlockId == block.id,
                                    onClick = {
                                        linkedBlockId = block.id
                                        if (title.isBlank()) title = block.title
                                        if (category == "admin" && block.category.isNotBlank()) category = block.category
                                    },
                                    label = {
                                        Text(
                                            text = "${block.scheduledTime} ${block.title}",
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                } else if (origin == "existing_task") {
                    if (existingTaskOptions.isEmpty()) {
                        Text(
                            text = "No backlog tasks or open practices found to link.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            existingTaskOptions.take(10).forEach { (id, label, catHint) ->
                                FilterChip(
                                    selected = linkedTaskId == id,
                                    onClick = {
                                        linkedTaskId = id
                                        if (title.isBlank()) {
                                            title = label.substringAfter(": ").trim()
                                        }
                                        if (category == "admin" && catHint.isNotBlank()) {
                                            category = catHint
                                        }
                                    },
                                    label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                if (linkResolution.isOrphaned) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, CairnStatusWarn)
                    ) {
                        Text(
                            text = "Original item removed — past log history preserved.",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                // Outcome & Partial Progress
                Text("Outcome", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        "completed" to "Completed",
                        "partly_done" to "Partly done",
                        "interrupted" to "Interrupted",
                        "overran" to "Overran",
                        "blocked" to "Blocked",
                        "replaced" to "Replaced",
                        "abandoned" to "Abandoned"
                    ).forEach { (id, label) ->
                        FilterChip(
                            selected = outcome == id,
                            onClick = {
                                outcome = id
                                if (id == "interrupted") interrupted = true
                            },
                            label = { Text(label, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                if (outcome == "partly_done" || outcome == "interrupted") {
                    Text("Completion estimate (%)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf("25", "50", "75").forEach { pct ->
                            FilterChip(
                                selected = partialPercentStr.trim() == pct,
                                onClick = { partialPercentStr = pct },
                                label = { Text("${pct}%", fontSize = 11.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        OutlinedTextField(
                            value = partialPercentStr,
                            onValueChange = { partialPercentStr = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("0–100%") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = whatWasDone,
                    onValueChange = { whatWasDone = it },
                    label = { Text("What was actually done (optional)") },
                    placeholder = { Text("Concrete progress, milestone, or deliverable") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Interrupted or derailed?", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = interrupted,
                        onCheckedChange = { interrupted = it },
                        modifier = Modifier.semantics {
                            contentDescription = "Interrupted or derailed"
                            stateDescription = if (interrupted) "Yes" else "No"
                        }
                    )
                }

                Text("Friction tags (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TimeBlockLifecycleEngine.DEFAULT_FRICTION_TAGS.forEach { (tagId, tagLabel) ->
                        val active = tagId in selectedFrictionTags
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = if (active) selectedFrictionTags - tagId else selectedFrictionTags + tagId
                                frictionTagsCsv = next.joinToString(",")
                            },
                            label = { Text(tagLabel, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = frictionReason,
                    onValueChange = { frictionReason = it },
                    label = { Text("What got in the way? (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = nextAdjustment,
                    onValueChange = { nextAdjustment = it },
                    label = { Text("Next adjustment (optional)") },
                    placeholder = { Text("e.g., Silence notifications before deep blocks") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    categories.filter { it.isArchived != true }.take(8).forEach { cat ->
                        FilterChip(
                            selected = category == cat.id,
                            onClick = { category = cat.id },
                            label = { Text("${cat.icon} ${cat.name}", fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Additional notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Energy check-in before (optional, non-clinical)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("" to "Skip", "low" to "Low", "steady" to "Steady", "high" to "High", "prefer_not_to_say" to "Prefer not to say").forEach { (id, lbl) ->
                        FilterChip(
                            selected = energyBefore == id,
                            onClick = { energyBefore = id },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                Text("Energy check-in after (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("" to "Skip", "low" to "Low", "steady" to "Steady", "high" to "High", "prefer_not_to_say" to "Prefer not to say").forEach { (id, lbl) ->
                        FilterChip(
                            selected = energyAfter == id,
                            onClick = { energyAfter = id },
                            label = { Text(lbl, fontSize = 11.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                val historyEntries = initialNormalized?.editHistory.orEmpty()
                if (historyEntries.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Edit history (${historyEntries.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    historyEntries.takeLast(5).reversed().forEach { entry ->
                        Text(
                            text = "${entry.editedAt.take(16).replace("T", " ")} · ${entry.summary}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                        )
                    }
                }

                if (initialNormalized != null && onDelete != null) {
                    if (!confirmDelete) {
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Delete past log")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { confirmDelete = false },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Keep") }
                            Button(
                                onClick = {
                                    onDelete(initialNormalized.id)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Confirm Delete") }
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
                            val draft = TimeBlockLifecycleEngine.PastTimeLogDraft(
                                existingLogId = initialNormalized?.id,
                                date = dateStr,
                                title = title.trim(),
                                category = category,
                                timePrecision = timePrecision,
                                startTime = if (timePrecision == "exact") startTime.trim() else "",
                                endTime = if (timePrecision == "exact") endTime.trim() else "",
                                timePeriod = if (timePrecision == "approximate") timePeriod else "anytime",
                                durationMinutes = durationStr.trim().toIntOrNull() ?: 0,
                                origin = origin,
                                linkedBlockId = if (origin == "planned") linkedBlockId.ifBlank { null } else null,
                                linkedTaskId = if (origin == "existing_task") linkedTaskId.ifBlank { null } else null,
                                whatWasDone = whatWasDone.trim().ifBlank { null },
                                outcome = outcome,
                                partialCompletionPercent = if (outcome == "partly_done" || outcome == "interrupted") {
                                    partialPercentStr.trim().toIntOrNull()
                                } else {
                                    null
                                },
                                interrupted = interrupted,
                                frictionTags = selectedFrictionTags.toList(),
                                frictionReason = frictionReason.trim().ifBlank { null },
                                nextAdjustment = nextAdjustment.trim().ifBlank { null },
                                notes = notes.trim().ifBlank { null },
                                energyBefore = energyBefore.ifBlank { null },
                                energyAfter = energyAfter.ifBlank { null }
                            )
                            val err = TimeBlockLifecycleEngine.validatePastTimeLogDraft(draft)
                            if (err != null) {
                                validationError = err
                            } else {
                                if (onSaveDraft != null) {
                                    onSaveDraft(draft)
                                } else {
                                    onSave(
                                        draft.startTime,
                                        draft.endTime,
                                        draft.title,
                                        draft.category,
                                        draft.notes
                                    )
                                }
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text(if (isEditing) "Update Log" else "Save Log") }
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
