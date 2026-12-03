package com.selfcarehero.nativeapp.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.selfcarehero.nativeapp.domain.AdaptiveReminderEngine
import com.selfcarehero.nativeapp.domain.AdvanceReminderOffset
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.BuiltInSoundPreset
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.FutureChecklistItem
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    viewModel: SanctuaryViewModel,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val appState by viewModel.appState.collectAsState()
    val alarmHealth by viewModel.alarmHealth.collectAsState()
    val subTab by viewModel.selectedRemindersSubTab.collectAsState()
    val activeReminders by viewModel.activeReminders.collectAsState()
    val alarmsInRoom by viewModel.alarms.collectAsState()
    val frictionLogs by viewModel.frictionLogs.collectAsState()
    val alarmEvents by viewModel.alarmEvents.collectAsState()

    val settings = appState.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
    var showCreateAlarm by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<MultiDayAlarm?>(null) }
    var showCreateQuickAlert by remember { mutableStateOf(false) }
    var showCreateHorizon by remember { mutableStateOf(false) }

    // Global delivery form drafts
    var allowHard by remember(settings) { mutableStateOf(settings.allowHardAlarms ?: true) }
    var defaultMode by remember(settings) { mutableStateOf(settings.defaultDeliveryMode ?: "normal") }
    var quietStart by remember(settings) { mutableStateOf(settings.quietHoursStart) }
    var quietEnd by remember(settings) { mutableStateOf(settings.quietHoursEnd) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header & Tab Switcher
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(
                                "⏰ Alarms, Reminders & Reliability",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                "${alarmsInRoom.count { it.enabled }} active Room schedules • ${activeReminders.size} adaptive alerts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "health" to "Health Check (${alarmHealth.passedChecksCount}/${alarmHealth.totalChecksCount})",
                            "multiday" to "Alarms (${appState.multiDayAlarms.orEmpty().size + appState.rm.size})",
                            "feed" to "Adaptive (${activeReminders.size})",
                            "horizon" to "Future Plans (${appState.futureHorizonPlans.orEmpty().size})"
                        ).forEach { (id, label) ->
                            val active = subTab == id
                            FilterChip(
                                selected = active,
                                onClick = { viewModel.selectRemindersSubTab(id) },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics {
                                        role = Role.Tab
                                        selected = active
                                    }
                            )
                        }
                    }
                }
            }
        }

        when (subTab) {
            "health" -> {
                item {
                    AlarmHealthCheckSection(
                        health = alarmHealth,
                        scheduler = viewModel.scheduler,
                        alarmEvents = alarmEvents,
                        onBuildDiagnosticLog = { viewModel.buildAlarmDiagnosticLogText() },
                        onRefresh = { viewModel.refreshAlarmHealth() },
                        onTriggerQuickTest = { delaySeconds, hardMode ->
                            viewModel.triggerQuickAlarmTest(delaySeconds, hardMode)
                        },
                        onToast = { viewModel.showToast(it) }
                    )
                }

                item {
                    SanctuarySectionCard(title = "GLOBAL DELIVERY & QUIET HOURS") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Allow Hard Lockscreen Alarms", fontWeight = FontWeight.SemiBold)
                                Text("Uses Full-Screen Intent (zero overlay permission needed)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = allowHard, onCheckedChange = { allowHard = it })
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("normal" to "Default: Normal Alert", "hard" to "Default: Hard Lockscreen").forEach { (m, label) ->
                                FilterChip(selected = defaultMode == m, onClick = { defaultMode = m }, label = { Text(label, fontSize = 11.sp) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = quietStart, onValueChange = { quietStart = it }, label = { Text("Quiet Start HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = quietEnd, onValueChange = { quietEnd = it }, label = { Text("Quiet End HH:mm") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = { viewModel.updateAdaptiveSettings(allowHard, defaultMode, quietStart, quietEnd) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Save Global Alarm Settings") }
                    }
                }
            }

            "multiday" -> {
                item {
                    SanctuarySectionCard(
                        title = "MULTI-DAY & RECURRING ALARMS",
                        actionLabel = "+ New Alarm",
                        onAction = { editingAlarm = null; showCreateAlarm = true }
                    ) {
                        val multiList = appState.multiDayAlarms.orEmpty()
                        if (multiList.isEmpty()) {
                            Text("No custom Multi-Day alarms yet. Create weekday, interval, or multi-time schedules with custom audio.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        multiList.forEach { al ->
                            val entityKey = "mda:${al.id}"
                            val roomEnabled = alarmsInRoom.firstOrNull { it.id == entityKey }?.enabled ?: al.enabled
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f).clickable { editingAlarm = al; showCreateAlarm = true }) {
                                        val presetLabel = BuiltInSoundPreset.fromKey(al.soundPreset).label
                                        val customAudioPresent = !al.customAudioUrl.isNullOrBlank()
                                        val customAudioOk = !customAudioPresent || viewModel.isMediaReadable(al.customAudioUrl)
                                        val soundSummary = when {
                                            customAudioPresent && customAudioOk -> "Custom sound"
                                            customAudioPresent -> "Custom sound missing ($presetLabel fallback)"
                                            else -> presetLabel
                                        }
                                        Text("${if (al.deliveryMode == "hard") "🚨" else "⏰"} ${al.label}", fontWeight = FontWeight.Bold)
                                        Text(
                                            "${al.times.joinToString(", ")} • every ${al.intervalDays}d • ${al.deliveryMode?.uppercase() ?: "NORMAL"} • $soundSummary",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (customAudioPresent && !customAudioOk) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = roomEnabled,
                                        onCheckedChange = { enabled ->
                                            viewModel.toggleAlarmByEntityId(entityKey, enabled)
                                        }
                                    )
                                    IconButton(onClick = { viewModel.deleteAlarmByEntityId(entityKey) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }

                        HorizontalDivider()
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("QUICK / MED / PRAYER ALERTS (${appState.rm.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = { showCreateQuickAlert = true },
                                modifier = Modifier.heightIn(min = 48.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("+ Quick Alert", fontSize = 11.sp)
                            }
                        }
                        appState.rm.forEach { rm ->
                            val isHardAlert = rm.deliveryMode == "hard" || rm.deliveryMode == "intrusive"
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${rm.icon ?: "🔔"} ${rm.n}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${rm.tm} • ${rm.type ?: "custom"} • ${if (isHardAlert) "🚨 Hard Alarm" else "🔔 Normal"}${rm.pillsCount?.let { " • $it pills left" } ?: ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Alarm", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                                    Switch(
                                        checked = isHardAlert,
                                        onCheckedChange = { checked ->
                                            viewModel.toggleQuickAlertDeliveryMode(rm.id, checked)
                                        }
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteAlarmByEntityId("rm:${rm.id}") }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Alert", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            "feed" -> {
                item {
                    SanctuarySectionCard(title = "ADAPTIVE SMART REMINDERS") {
                        if (activeReminders.isEmpty()) {
                            Text("All adaptive reminders cleared or inside Quiet Hours.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        activeReminders.forEach { rem ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${rem.icon} ${rem.title}", fontWeight = FontWeight.Bold)
                                        Text(rem.dueTimeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text(rem.message, style = MaterialTheme.typography.bodySmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { viewModel.snoozeAdaptiveReminder(rem.id, 30) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                            Text("Snooze 30m", fontSize = 11.sp)
                                        }
                                        Button(onClick = { viewModel.dismissAdaptiveReminderToday(rem.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                            Text("Dismiss Today", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (frictionLogs.isNotEmpty() || appState.frictionLogs.orEmpty().isNotEmpty()) {
                    item {
                        SanctuarySectionCard(title = "RECENT FRICTION LOGS") {
                            appState.frictionLogs.orEmpty().take(10).forEach { f ->
                                Text("• ${f.taskTitle ?: f.taskId}: ${f.reason}${f.note?.let { " — $it" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            "horizon" -> {
                item {
                    SanctuarySectionCard(
                        title = "FUTURE HORIZON PLANNING & ADVANCE OFFSETS",
                        actionLabel = "+ Horizon Plan",
                        onAction = { showCreateHorizon = true }
                    ) {
                        val plans = appState.futureHorizonPlans.orEmpty()
                        if (plans.isEmpty()) {
                            Text("Plan future events, exams, trips, or milestones with multi-tier advance alarms (months, weeks, days, hours).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        plans.forEach { plan ->
                            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("📅 ${plan.title}", fontWeight = FontWeight.Bold)
                                            Text("${plan.startDate} ${plan.startTime ?: ""} • ${plan.advanceReminders.size} advance offsets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { viewModel.deleteFutureHorizonPlan(plan.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Plan", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    plan.checklistItems.forEach { chk ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    viewModel.toggleFutureChecklistItem(plan.id, chk.id)
                                                }
                                        ) {
                                            Checkbox(checked = chk.completed, onCheckedChange = { viewModel.toggleFutureChecklistItem(plan.id, chk.id) })
                                            Text(chk.text, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateAlarm) {
        MultiDayAlarmDialog(
            initial = editingAlarm,
            isMediaReadable = { path -> viewModel.isMediaReadable(path) },
            onPreviewSound = { presetKey, customPath -> viewModel.previewAlarmSound(presetKey, customPath) },
            onStopPreview = { viewModel.stopAlarmSoundPreview() },
            onDismiss = {
                viewModel.stopAlarmSoundPreview()
                showCreateAlarm = false
            },
            onPickRingtone = { uri, onPicked ->
                scope.launch {
                    viewModel.copyMediaToAppStorage(uri, subdir = "ringtones", prefix = "alarm").onSuccess { path ->
                        onPicked(path)
                        viewModel.showToast("Custom alarm sound validated and saved")
                    }.onFailure { err ->
                        viewModel.showToast("Audio rejected: ${err.message}")
                    }
                }
            },
            onSave = { alarm ->
                viewModel.stopAlarmSoundPreview()
                viewModel.upsertMultiDayAlarm(alarm)
                showCreateAlarm = false
            }
        )
    }

    if (showCreateQuickAlert) {
        var name by rememberSaveable { mutableStateOf("") }
        var nameError by remember { mutableStateOf<String?>(null) }
        var time by rememberSaveable { mutableStateOf("08:00") }
        var type by rememberSaveable { mutableStateOf("medicine") }
        var pillsStr by rememberSaveable { mutableStateOf("30") }
        var treatAsHardAlarm by rememberSaveable { mutableStateOf(false) }
        Dialog(onDismissRequest = { showCreateQuickAlert = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "New Quick / Medicine Alert",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("medicine" to "💊 Medicine", "prayer" to "🕌 Prayer", "custom" to "🔔 Custom").forEach { (id, lbl) ->
                            FilterChip(selected = type == id, onClick = { type = id }, label = { Text(lbl, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            if (nameError != null && it.isNotBlank()) nameError = null
                        },
                        label = { Text("Alert Label") },
                        isError = nameError != null,
                        supportingText = nameError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time HH:mm") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (type == "medicine") {
                        OutlinedTextField(value = pillsStr, onValueChange = { pillsStr = it.filter(Char::isDigit) }, label = { Text("Starting Pill Count") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("Treat this reminder as an alarm", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                            Text("Wakes lockscreen, loops sound, and bypasses DND", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = treatAsHardAlarm, onCheckedChange = { treatAsHardAlarm = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showCreateQuickAlert = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (name.isBlank()) {
                                    nameError = "Enter an alert label."
                                } else {
                                    viewModel.addQuickAlert(
                                        AlertItem(
                                            id = "alt_${System.currentTimeMillis()}",
                                            n = name.trim(),
                                            icon = if (type == "medicine") "💊" else if (type == "prayer") "🕌" else "🔔",
                                            type = type,
                                            active = true,
                                            tm = time.ifBlank { "08:00" },
                                            pillsCount = if (type == "medicine") pillsStr.toIntOrNull() ?: 30 else null,
                                            pillsLowThreshold = if (type == "medicine") 5 else null,
                                            deliveryMode = if (treatAsHardAlarm) "hard" else "normal"
                                        )
                                    )
                                    showCreateQuickAlert = false
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    if (showCreateHorizon) {
        var title by rememberSaveable { mutableStateOf("") }
        var titleError by remember { mutableStateOf<String?>(null) }
        var startDate by rememberSaveable { mutableStateOf(DateTimeUtils.addDays(DateTimeUtils.todayStr(), 7)) }
        var startTime by rememberSaveable { mutableStateOf("09:00") }
        var offsetDays by rememberSaveable { mutableStateOf("1") }
        var hard by rememberSaveable { mutableStateOf(false) }
        var checkText by rememberSaveable { mutableStateOf("") }
        Dialog(onDismissRequest = { showCreateHorizon = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "New Future Horizon Plan",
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
                        label = { Text("Event / Milestone Title") },
                        isError = titleError != null,
                        supportingText = titleError?.let { err -> { Text(err) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Date YYYY-MM-DD") }, singleLine = true, modifier = Modifier.weight(1.1f))
                        OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Time HH:mm") }, singleLine = true, modifier = Modifier.weight(0.9f))
                    }
                    OutlinedTextField(value = offsetDays, onValueChange = { offsetDays = it.filter(Char::isDigit) }, label = { Text("Remind Days Before") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = checkText, onValueChange = { checkText = it }, label = { Text("Prep Checklist Item (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Hard Lockscreen Advance Alarm", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = hard, onCheckedChange = { hard = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showCreateHorizon = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                        Button(
                            onClick = {
                                if (title.isBlank()) {
                                    titleError = "Enter an event title."
                                } else {
                                    val now = System.currentTimeMillis()
                                    viewModel.addFutureHorizonPlan(
                                        FutureHorizonPlan(
                                            id = "fhp_$now",
                                            title = title.trim(),
                                            startDate = startDate.ifBlank { DateTimeUtils.todayStr() },
                                            startTime = startTime.ifBlank { "09:00" },
                                            advanceReminders = listOf(
                                                AdvanceReminderOffset(
                                                    id = "adv_$now",
                                                    offsetUnit = "days",
                                                    offsetValue = (offsetDays.toIntOrNull() ?: 1).coerceAtLeast(1),
                                                    enabled = true,
                                                    intensity = if (hard) "hard" else "normal"
                                                )
                                            ),
                                            checklistItems = if (checkText.isNotBlank()) {
                                                listOf(FutureChecklistItem("fchk_$now", checkText.trim(), false))
                                            } else emptyList(),
                                            createdAt = now,
                                            updatedAt = now
                                        )
                                    )
                                    showCreateHorizon = false
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) { Text("Save Plan") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiDayAlarmDialog(
    initial: MultiDayAlarm?,
    isMediaReadable: (String?) -> Boolean,
    onPreviewSound: (String, String?) -> Unit,
    onStopPreview: () -> Unit,
    onDismiss: () -> Unit,
    onPickRingtone: (android.net.Uri, (String) -> Unit) -> Unit,
    onSave: (MultiDayAlarm) -> Unit
) {
    var label by rememberSaveable(initial?.id) { mutableStateOf(initial?.label ?: "") }
    var labelError by remember { mutableStateOf<String?>(null) }
    var message by rememberSaveable(initial?.id) { mutableStateOf(initial?.customMessage ?: "") }
    var timesText by rememberSaveable(initial?.id) { mutableStateOf(initial?.times?.joinToString(", ") ?: "08:00") }
    var intervalStr by rememberSaveable(initial?.id) { mutableStateOf((initial?.intervalDays ?: 1).toString()) }
    var deliveryMode by rememberSaveable(initial?.id) { mutableStateOf(initial?.deliveryMode ?: "hard") }
    var vibration by rememberSaveable(initial?.id) { mutableStateOf(initial?.vibrationPattern ?: "pulse") }
    var soundPreset by rememberSaveable(initial?.id) { mutableStateOf(BuiltInSoundPreset.fromKey(initial?.soundPreset).key) }
    var customAudioUrl by rememberSaveable(initial?.id) { mutableStateOf(initial?.customAudioUrl ?: "") }
    var isPreviewing by remember { mutableStateOf(false) }
    var selectedDays by remember { mutableStateOf(initial?.daysOfWeek?.toSet() ?: setOf(0, 1, 2, 3, 4, 5, 6)) }

    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }

    val audioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onPickRingtone(uri) { copiedPath ->
                customAudioUrl = copiedPath
                if (isPreviewing) {
                    isPreviewing = false
                    onStopPreview()
                }
            }
        }
    }

    val hasCustomAudio = customAudioUrl.isNotBlank()
    val customAudioReadable = remember(customAudioUrl) {
        !hasCustomAudio || isMediaReadable(customAudioUrl)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (initial == null) "New Multi-Day Alarm" else "Edit Alarm",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = {
                        label = it
                        if (labelError != null && it.isNotBlank()) labelError = null
                    },
                    label = { Text("Alarm Title") },
                    isError = labelError != null,
                    supportingText = labelError?.let { err -> { Text(err) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = timesText, onValueChange = { timesText = it }, label = { Text("Times HH:mm (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = intervalStr, onValueChange = { intervalStr = it.filter(Char::isDigit) }, label = { Text("Repeat Interval (days)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Weekdays", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0 to "Sun", 1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat").forEach { (idx, name) ->
                        FilterChip(
                            selected = idx in selectedDays,
                            onClick = { selectedDays = if (idx in selectedDays) selectedDays - idx else selectedDays + idx },
                            label = { Text(name, fontSize = 10.sp) }
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = deliveryMode == "normal", onClick = { deliveryMode = "normal" }, label = { Text("🔔 Normal", fontSize = 11.sp) })
                    FilterChip(selected = deliveryMode == "hard", onClick = { deliveryMode = "hard" }, label = { Text("🚨 Hard Lockscreen", fontSize = 11.sp) })
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("none", "subtle", "pulse", "sos", "continuous").forEach { vib ->
                        FilterChip(selected = vibration == vib, onClick = { vibration = vib }, label = { Text("Vib: $vib", fontSize = 10.sp) })
                    }
                }

                Text("Select sound", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BuiltInSoundPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = soundPreset == preset.key,
                            onClick = {
                                soundPreset = preset.key
                                if (isPreviewing) {
                                    isPreviewing = false
                                    onStopPreview()
                                }
                            },
                            label = { Text(preset.label, fontSize = 10.sp) }
                        )
                    }
                }

                if (hasCustomAudio && !customAudioReadable) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            Text(
                                "Custom sound file is missing or unreadable. Fallback (${BuiltInSoundPreset.fromKey(soundPreset).label}) will play until replaced or removed.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { audioLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.LibraryMusic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (!hasCustomAudio) "Choose audio file" else "Replace custom audio file")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            if (isPreviewing) {
                                isPreviewing = false
                                onStopPreview()
                            } else {
                                isPreviewing = true
                                val effectiveCustom = customAudioUrl.takeIf { it.isNotBlank() && customAudioReadable }
                                onPreviewSound(soundPreset, effectiveCustom)
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(if (isPreviewing) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isPreviewing) "Stop preview" else "Preview sound", fontSize = 11.sp)
                    }
                    if (hasCustomAudio) {
                        OutlinedButton(
                            onClick = {
                                customAudioUrl = ""
                                if (isPreviewing) {
                                    isPreviewing = false
                                    onStopPreview()
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(4.dp))
                            Text("Remove custom sound", fontSize = 11.sp)
                        }
                    }
                }

                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Reminder Message (optional)") }, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                    Button(
                        onClick = {
                            if (label.isBlank()) {
                                labelError = "Enter an alarm title."
                            } else {
                                val parsedTimes = timesText.split(",").map { it.trim() }.filter { it.matches(Regex("\\d{2}:\\d{2}")) }
                                    .ifEmpty { listOf("08:00") }
                                onSave(
                                    (initial ?: MultiDayAlarm(
                                        id = "mda_${System.currentTimeMillis()}",
                                        startDate = DateTimeUtils.todayStr()
                                    )).copy(
                                        label = label.trim(),
                                        times = parsedTimes,
                                        intervalDays = (intervalStr.toIntOrNull() ?: 1).coerceAtLeast(1),
                                        daysOfWeek = selectedDays.sorted(),
                                        deliveryMode = deliveryMode,
                                        vibrationPattern = vibration,
                                        soundPreset = soundPreset,
                                        customAudioUrl = customAudioUrl.takeIf { it.isNotBlank() },
                                        customMessage = message.trim().takeIf { it.isNotBlank() },
                                        enabled = true
                                    )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) { Text("Save Alarm") }
                }
            }
        }
    }
}
