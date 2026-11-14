package com.selfcarehero.nativeapp

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.AlarmPermissionSnapshot
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.data.AlarmReminderEntity
import com.selfcarehero.nativeapp.data.FrictionLogEntity
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.UserPreferencesSnapshot
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupValidationResult
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object NativeCoreMetadata {
    const val CHUNK_LABEL = "Chunk 2 — Native Core (Room, Logic, Alarms, SAF Import)"
    const val PERMISSION_PROFILE = "Alarms + Notifications + Full-Screen Intent (zero SYSTEM_ALERT_WINDOW)"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AlarmChannelManager.ensureChannels(applicationContext)

        val repository = SanctuaryRepository(applicationContext)
        val scheduler = NativeAlarmScheduler(applicationContext)
        val safManager = BackupSafManager(applicationContext)

        setContent {
            val prefs by repository.settingsStore.preferencesFlow.collectAsState(
                initial = UserPreferencesSnapshot()
            )
            val appState by repository.appStateFlow.collectAsState(
                initial = SeedDataFactory.createInitialState()
            )
            val alarms by repository.alarmsFlow.collectAsState(initial = emptyList())
            val frictionLogs by repository.frictionLogsFlow.collectAsState(initial = emptyList())

            val systemDark = isSystemInDarkTheme()
            val isDarkMode = prefs.isDarkMode ?: systemDark

            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    repository.ensureInitialized()
                    scheduler.scheduleAllFromRoom()
                }
            }

            SelfCareHeroNativeTheme(isDarkMode = isDarkMode) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Chunk2CoreHarnessScreen(
                        repository = repository,
                        scheduler = scheduler,
                        safManager = safManager,
                        prefs = prefs,
                        appState = appState,
                        alarms = alarms,
                        frictionLogs = frictionLogs,
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = { enabled ->
                            scope.launch(Dispatchers.IO) {
                                repository.settingsStore.setDarkMode(enabled)
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
private fun Chunk2CoreHarnessScreen(
    repository: SanctuaryRepository,
    scheduler: NativeAlarmScheduler,
    safManager: BackupSafManager,
    prefs: UserPreferencesSnapshot,
    appState: AppState,
    alarms: List<AlarmReminderEntity>,
    frictionLogs: List<FrictionLogEntity>,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var permSnapshot by remember { mutableStateOf(scheduler.getPermissionSnapshot()) }
    var statusBanner by remember { mutableStateOf("Ready. Room DB v${appState.v}, DataStore active.") }
    var pendingImportPreview by remember { mutableStateOf<BackupValidationResult?>(null) }

    val refreshPermissions = {
        permSnapshot = scheduler.getPermissionSnapshot()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshPermissions()
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissions()
        statusBanner = if (granted) {
            "Notifications granted."
        } else {
            "Notifications denied — enable in Android Settings to see reminders."
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val readResult = withContext(Dispatchers.IO) { safManager.readUtf8FromUri(uri) }
            readResult.onSuccess { jsonText ->
                val validation = withContext(Dispatchers.IO) {
                    repository.previewImportJson(jsonText)
                }
                pendingImportPreview = validation
                statusBanner = if (validation.valid) {
                    "Parsed ${validation.sourceFormat}. Review diff and confirm import."
                } else {
                    "Import rejected: ${validation.error}"
                }
            }.onFailure { err ->
                statusBanner = "Could not read file: ${err.message}"
            }
        }
    }

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                val json = repository.buildNativeExportJson()
                safManager.writeUtf8ToUri(uri, json)
            }
            result.onSuccess { bytes ->
                statusBanner = "Exported native JSON backup ($bytes bytes)."
            }.onFailure { err ->
                statusBanner = "Export failed: ${err.message}"
            }
        }
    }

    val progression = remember(appState.ev) { XpAndStreakEngine.computeProgression(appState.ev) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Self-Care Hero Native",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = NativeCoreMetadata.CHUNK_LABEL,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Lvl ${progression.level} (${progression.rankTitle}) • ${progression.totalXp} XP • ${appState.coins} Coins • Streak ${appState.dailyThreeStreak.cur}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = statusBanner,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Alarms") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("SAF Backup") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Core Logic") }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> AlarmsAndPermissionsTab(
                    permSnapshot = permSnapshot,
                    alarms = alarms,
                    frictionLogs = frictionLogs,
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            refreshPermissions()
                        }
                    },
                    onOpenExactAlarmSettings = {
                        context.startActivity(scheduler.buildExactAlarmSettingsIntent())
                    },
                    onOpenFullScreenIntentSettings = {
                        context.startActivity(scheduler.buildFullScreenIntentSettingsIntent())
                    },
                    onOpenBatterySettings = {
                        context.startActivity(scheduler.buildBatteryOptimizationSettingsIntent())
                    },
                    onFire5sTest = { hardMode ->
                        val inst = scheduler.scheduleQuickTestAlarm(5, hardMode)
                        statusBanner = if (hardMode) {
                            "Hard lockscreen alarm armed for 5s (${formatEpochShort(inst.triggerAtEpochMs)}). Lock screen now to test!"
                        } else {
                            "Normal exact reminder armed for 5s (${formatEpochShort(inst.triggerAtEpochMs)})."
                        }
                    },
                    onRescheduleAll = {
                        scope.launch {
                            val count = withContext(Dispatchers.IO) { scheduler.scheduleAllFromRoom() }
                            statusBanner = "Rescheduled $count alarm instances from Room into AlarmManager."
                        }
                    },
                    onAddQuickAlarm = { label, timeStr, hard ->
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                val newAlarm = MultiDayAlarm(
                                    id = "mda_${System.currentTimeMillis()}",
                                    label = label,
                                    times = listOf(timeStr),
                                    intervalDays = 1,
                                    startDate = DateTimeUtils.todayStr(),
                                    enabled = true,
                                    deliveryMode = if (hard) "hard" else "normal",
                                    snoozeDurationMinutes = 5,
                                    customMessage = "Custom native Room alarm ($timeStr)"
                                )
                                repository.upsertMultiDayAlarm(newAlarm)
                                scheduler.scheduleAllFromRoom()
                            }
                            statusBanner = "Saved '$label' at $timeStr to Room & scheduled AlarmManager."
                        }
                    },
                    onToggleAlarm = { entityId, enabled ->
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                repository.toggleAlarmByEntityId(entityId, enabled)
                                scheduler.cancelAlarm(entityId)
                                scheduler.scheduleAllFromRoom()
                            }
                            statusBanner = if (enabled) "Alarm enabled & scheduled." else "Alarm paused & cancelled."
                        }
                    },
                    onDeleteAlarm = { entityId ->
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                scheduler.cancelAlarm(entityId)
                                repository.deleteAlarmByEntityId(entityId)
                                scheduler.scheduleAllFromRoom()
                            }
                            statusBanner = "Deleted alarm from Room & AlarmManager."
                        }
                    }
                )

                1 -> SafImportExportTab(
                    appState = appState,
                    prefs = prefs,
                    pendingPreview = pendingImportPreview,
                    onPickJson = {
                        openDocLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onExportJson = {
                        val fileName = "selfcare-hero-native-${DateTimeUtils.todayStr()}.json"
                        createDocLauncher.launch(fileName)
                    },
                    onLoadSampleLegacy = {
                        scope.launch {
                            val validation = withContext(Dispatchers.IO) {
                                val sample = safManager.buildSampleLegacyV23Json()
                                repository.previewImportJson(sample)
                            }
                            pendingImportPreview = validation
                            statusBanner = "Loaded sample legacy v23 JSON (${validation.checksumVerified}). Confirm below to commit."
                        }
                    },
                    onConfirmImport = {
                        val preview = pendingImportPreview ?: return@SafImportExportTab
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                repository.commitValidatedImport(preview)
                            }
                            result.onSuccess {
                                val count = withContext(Dispatchers.IO) { scheduler.scheduleAllFromRoom() }
                                pendingImportPreview = null
                                statusBanner = "Imported atomically into Room + DataStore & rescheduled $count alarms."
                            }.onFailure { err ->
                                statusBanner = "Commit failed: ${err.message}"
                            }
                        }
                    },
                    onCancelImport = {
                        pendingImportPreview = null
                        statusBanner = "Import preview dismissed."
                    }
                )

                2 -> CoreLogicAndRoomTab(
                    repository = repository,
                    appState = appState,
                    prefs = prefs,
                    isDarkMode = isDarkMode,
                    onToggleDarkMode = onToggleDarkMode,
                    onStatus = { statusBanner = it }
                )
            }
        }
    }
}

@Composable
private fun AlarmsAndPermissionsTab(
    permSnapshot: AlarmPermissionSnapshot,
    alarms: List<AlarmReminderEntity>,
    frictionLogs: List<FrictionLogEntity>,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenFullScreenIntentSettings: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onFire5sTest: (Boolean) -> Unit,
    onRescheduleAll: () -> Unit,
    onAddQuickAlarm: (String, String, Boolean) -> Unit,
    onToggleAlarm: (String, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit
) {
    var quickLabel by remember { mutableStateOf("Posture Check") }
    var quickTime by remember { mutableStateOf("10:30") }
    var quickHard by remember { mutableStateOf(true) }

    SectionCard("Permissions (No SYSTEM_ALERT_WINDOW)") {
        PermissionRow(
            label = "Notifications (POST_NOTIFICATIONS)",
            granted = permSnapshot.notificationsGranted,
            actionLabel = "Grant",
            onClick = onRequestNotifications
        )
        PermissionRow(
            label = "Exact Alarms (canScheduleExactAlarms)",
            granted = permSnapshot.exactAlarmGranted,
            actionLabel = "Open Settings",
            onClick = onOpenExactAlarmSettings
        )
        PermissionRow(
            label = "Full-Screen Lockscreen Intent",
            granted = permSnapshot.fullScreenIntentGranted,
            actionLabel = "Open Settings",
            onClick = onOpenFullScreenIntentSettings
        )
        PermissionRow(
            label = "Battery Exemption (Galaxy M31)",
            granted = permSnapshot.ignoringBatteryOptimizations,
            actionLabel = "Battery UI",
            onClick = onOpenBatterySettings
        )
        Text(
            text = "Galaxy M31 tip: Allow 'Unrestricted' battery / 'Never sleeping apps' so Samsung One UI never delays morning alarms.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    SectionCard("5-Second Hardware Verification") {
        Button(
            onClick = { onFire5sTest(true) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Fire Hard Lockscreen Alarm in 5s")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { onFire5sTest(false) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Normal 5s Test")
            }
            OutlinedButton(
                onClick = onRescheduleAll,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Sync Room Alarms")
            }
        }
    }

    SectionCard("Quick Add Room Alarm") {
        OutlinedTextField(
            value = quickLabel,
            onValueChange = { quickLabel = it },
            label = { Text("Alarm Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = quickTime,
                onValueChange = { quickTime = it },
                label = { Text("Time (HH:mm)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Hard", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = quickHard, onCheckedChange = { quickHard = it })
            }
        }
        Button(
            onClick = {
                if (quickLabel.isNotBlank()) {
                    onAddQuickAlarm(quickLabel.trim(), quickTime.trim().ifBlank { "10:30" }, quickHard)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Save & Schedule Alarm")
        }
    }

    SectionCard("Persisted Room Alarms (${alarms.size})") {
        alarms.forEachIndexed { idx, alarm ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "${alarm.label} (${alarm.deliveryMode.uppercase()})",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Times: ${alarm.timesCsv} | Every ${alarm.intervalDays}d | Next: ${formatEpochShort(alarm.nextTriggerEpochMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (alarm.lastFiredEpochMs != null) {
                        Text(
                            text = "Last fired: ${formatEpochShort(alarm.lastFiredEpochMs)} (${alarm.lastTriggerStatus})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = { onToggleAlarm(alarm.id, it) }
                )
            }
            OutlinedButton(
                onClick = { onDeleteAlarm(alarm.id) },
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Remove")
            }
        }
    }

    SectionCard("Logged Alarm Friction (${frictionLogs.size})") {
        if (frictionLogs.isEmpty()) {
            Text(
                text = "No friction logs yet. Snooze/dismiss a 5s Hard Alarm to record one.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            frictionLogs.take(5).forEach { log ->
                Text(
                    text = "• ${log.taskTitle ?: log.taskId}: ${log.actionTaken ?: "log"} [${log.reason}] at ${formatEpochShort(log.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun SafImportExportTab(
    appState: AppState,
    prefs: UserPreferencesSnapshot,
    pendingPreview: BackupValidationResult?,
    onPickJson: () -> Unit,
    onExportJson: () -> Unit,
    onLoadSampleLegacy: () -> Unit,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit
) {
    SectionCard("Android SAF Backup Import & Native Export") {
        Text(
            text = "Supports v2 ExportPayload (checksum + inventory), storagePersistence snapshots, and raw AppState v20–v24 JSON from the web/hybrid app.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = onPickJson,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Import JSON Backup via SAF")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onExportJson,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Export JSON")
            }
            OutlinedButton(
                onClick = onLoadSampleLegacy,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Sample v23 Test")
            }
        }
        if (prefs.lastImportTimestamp > 0L) {
            Text(
                text = "Last import: ${prefs.lastImportSource} at ${formatEpochShort(prefs.lastImportTimestamp)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }

    if (pendingPreview != null) {
        SectionCard("Import Preview & Diff") {
            if (!pendingPreview.valid) {
                Text(
                    text = "Error: ${pendingPreview.error}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                val chkLabel = when (pendingPreview.checksumVerified) {
                    true -> "Checksum Verified"
                    false -> "Checksum Mismatch Warning"
                    null -> "No Checksum Header"
                }
                Text(
                    text = "Format: ${pendingPreview.sourceFormat} • $chkLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                pendingPreview.inventoryDiff.forEach { diff ->
                    Text(
                        text = "${diff.label}: ${diff.current} -> ${diff.incoming}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onConfirmImport,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Confirm Import")
                    }
                    OutlinedButton(
                        onClick = onCancelImport,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }

    SectionCard("Current Room State Summary") {
        val inv = remember(appState) {
            com.selfcarehero.nativeapp.domain.BackupEngine.getAppStateInventory(appState)
        }
        Text("Schema: v${appState.v} | Habits: ${inv.habitsCount} | Tasks: ${inv.tasksCount}", style = MaterialTheme.typography.bodySmall)
        Text("TimeBlocks: ${inv.timeBlocksCount} | Alarms: ${inv.alarmsCount} | Knowledge: ${inv.learnedItemsCount}", style = MaterialTheme.typography.bodySmall)
        Text("Domains: ${appState.connectedDomains.orEmpty().size} | Journal: ${inv.journalEntriesCount} | Reviews: ${inv.reviewsCount}", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun CoreLogicAndRoomTab(
    repository: SanctuaryRepository,
    appState: AppState,
    prefs: UserPreferencesSnapshot,
    isDarkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onStatus: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var sm2Status by remember { mutableStateOf("Tap Grade 4/5 to test SM-2 interval math & Room update.") }
    var pinInput by remember { mutableStateOf("2468") }
    var pinVerifyResult by remember { mutableStateOf("") }

    SectionCard("DataStore Preferences") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Dark Mode (DataStore)", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = isDarkMode, onCheckedChange = onToggleDarkMode)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("MVD / Low-Energy Mode", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = prefs.mvdModeEnabled,
                onCheckedChange = { enabled ->
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            repository.settingsStore.setMvdMode(enabled)
                            repository.persistFullState(appState.copy(mvdModeEnabled = enabled, lowEnergyMode = enabled))
                        }
                        onStatus("MVD mode ${if (enabled) "ON" else "OFF"} saved to DataStore + Room.")
                    }
                }
            )
        }
        val visibleHabits = remember(appState) { XpAndStreakEngine.getVisibleHabitsForMode(appState) }
        Text(
            text = "Visible habits in current energy mode: ${visibleHabits.size}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    SectionCard("XP, Daily Three & SM-2 Persistence") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        val next = withContext(Dispatchers.IO) {
                            repository.toggleHabitById("w", customXp = 15)
                        }
                        val prog = XpAndStreakEngine.computeProgression(next.ev)
                        onStatus("Toggled 'Drink water': ${prog.totalXp} XP, ${next.coins} coins (persisted in Room).")
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Toggle Water (+15)")
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val (next, out) = withContext(Dispatchers.IO) {
                            repository.reviewFirstDueLearnedItem(5)
                        }
                        sm2Status = if (out != null) {
                            "Next review: ${out.nextReviewDate} (${out.intervalDays}d, EF=${out.easeFactor}, ${out.masteryLevel})"
                        } else {
                            "No learned items found."
                        }
                        onStatus("SM-2 card updated in Room (${next.learnedItems.orEmpty().size} items).")
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("SM-2 Grade 5")
            }
        }
        Text(sm2Status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    SectionCard("Chrono Time-Blocking & PIN Security") {
        val sortedBlocks = remember(appState.timeBlocks) {
            TimeBlockingEngine.sortTimeBlockTasksChronologically(appState.timeBlocks.orEmpty().filter { it.inTimeline })
        }
        Text(
            text = "Chronological Timeline Blocks (${sortedBlocks.size}):",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        sortedBlocks.take(4).forEach { block ->
            val pva = TimeBlockingEngine.computeTaskPlannedVsActual(block)
            Text(
                text = "• ${block.scheduledTime} ${block.title} (${pva.differenceLabel})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

        OutlinedTextField(
            value = pinInput,
            onValueChange = { pinInput = it },
            label = { Text("Test Privacy PIN") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    scope.launch {
                        withContext(Dispatchers.IO) { repository.settingsStore.setPin(pinInput, lockApp = true) }
                        pinVerifyResult = "Saved SHA-256 salted PIN hash to DataStore."
                    }
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save PIN")
            }
            OutlinedButton(
                onClick = {
                    val ok = PinSecurity.verifyPin(pinInput, prefs.pinHash)
                    pinVerifyResult = if (ok) "PIN verified against DataStore SHA-256 hash." else "PIN mismatch!"
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Verify PIN")
            }
        }
        if (pinVerifyResult.isNotBlank()) {
            Text(pinVerifyResult, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

@Composable
private fun PermissionRow(
    label: String,
    granted: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = if (granted) "GRANTED" else "ACTION NEEDED",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
        }
        OutlinedButton(onClick = onClick, shape = RoundedCornerShape(10.dp)) {
            Text(actionLabel)
        }
    }
}

private fun formatEpochShort(epochMs: Long?): String {
    if (epochMs == null || epochMs <= 0L) return "None"
    val fmt = DateTimeFormatter.ofPattern("MMM d HH:mm:ss").withZone(ZoneId.systemDefault())
    return fmt.format(Instant.ofEpochMilli(epochMs))
}
