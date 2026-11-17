package com.selfcarehero.nativeapp

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.components.BreathPacerModal
import com.selfcarehero.nativeapp.ui.components.FloatingToastBanner
import com.selfcarehero.nativeapp.ui.components.FocusSessionModal
import com.selfcarehero.nativeapp.ui.components.OfflineCopilotDialog
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.components.QuickActionSpeedDialSheet
import com.selfcarehero.nativeapp.ui.components.SanctuaryBottomBar
import com.selfcarehero.nativeapp.ui.components.SanctuaryHeaderBar
import com.selfcarehero.nativeapp.ui.components.UniversalQuickAddDialog
import com.selfcarehero.nativeapp.ui.screens.GrowthScreen
import com.selfcarehero.nativeapp.ui.screens.InsightsScreen
import com.selfcarehero.nativeapp.ui.screens.ReflectScreen
import com.selfcarehero.nativeapp.ui.screens.RemindersScreen
import com.selfcarehero.nativeapp.ui.screens.SettingsScreen
import com.selfcarehero.nativeapp.ui.screens.TimeBlockingScreen
import com.selfcarehero.nativeapp.ui.screens.TodayScreen
import com.selfcarehero.nativeapp.ui.screens.UrgeSurfingScreen
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme

object NativeCoreMetadata {
    const val CHUNK_LABEL = "Chunk 2/3/4 — Native Core, Full Compose Sanctuary & Signed Release (v3.0.0)"
    const val PERMISSION_PROFILE = "Alarms + Notifications + Full-Screen Intent (zero SYSTEM_ALERT_WINDOW)"
}

class MainActivity : ComponentActivity() {
    private val pendingOpenRoute = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AlarmChannelManager.ensureChannels(applicationContext)
        pendingOpenRoute.value = intent?.getStringExtra(EXTRA_OPEN_ROUTE)

        setContent {
            val viewModel: SanctuaryViewModel = viewModel()
            val pendingRoute by pendingOpenRoute
            SanctuaryAppRoot(
                viewModel = viewModel,
                pendingRoute = pendingRoute,
                onConsumePendingRoute = { pendingOpenRoute.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_OPEN_ROUTE)?.let { route ->
            pendingOpenRoute.value = route
        }
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
    }
}

@Composable
private fun SanctuaryAppRoot(
    viewModel: SanctuaryViewModel,
    pendingRoute: String? = null,
    onConsumePendingRoute: () -> Unit = {}
) {
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val activeReminders by viewModel.activeReminders.collectAsState()
    val alarmHealth by viewModel.alarmHealth.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val showActionSheet by viewModel.showActionSheet.collectAsState()
    val showQuickAdd by viewModel.showQuickAdd.collectAsState()
    val showBreathPacer by viewModel.showBreathPacer.collectAsState()
    val showFocusSession by viewModel.showFocusSession.collectAsState()
    val focusLinkedBlockId by viewModel.focusLinkedBlockId.collectAsState()
    val showCopilot by viewModel.showCopilot.collectAsState()
    val showBackupHub by viewModel.showBackupHub.collectAsState()

    val systemDark = isSystemInDarkTheme()
    val isDarkMode = prefs.isDarkMode ?: systemDark

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.previewSafImportFromUri(uri)
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportSafBackupToUri(uri)
        }
    }

    SelfCareHeroNativeTheme(
        isDarkMode = isDarkMode,
        themeSettings = appState.themePersonalization,
        presetOverride = prefs.stylePreset
    ) {
        val requiresAppLaunchPin = appState.pinLockEnabled &&
            appState.lockAppLaunch &&
            appState.pinHash.isNotBlank() &&
            !isUnlocked

        if (requiresAppLaunchPin) {
            PinLockGateScreen(
                title = "Self-Care Hero Sanctuary",
                subtitle = "Enter your 4-digit PIN to unlock",
                storedHash = appState.pinHash,
                onUnlocked = { viewModel.markUnlocked() }
            )
            return@SelfCareHeroNativeTheme
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRouteStr = backStackEntry?.destination?.route ?: SanctuaryRoute.TODAY.route
        val currentRoute = SanctuaryRoute.entries.firstOrNull { it.route == currentRouteStr } ?: SanctuaryRoute.TODAY

        fun navigateTo(route: SanctuaryRoute, growthHub: GrowthHub? = null) {
            if (growthHub != null) {
                viewModel.selectGrowthHub(growthHub)
            }
            if (currentRoute == route) return
            navController.navigate(route.route) {
                popUpTo(SanctuaryRoute.TODAY.route) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        LaunchedEffect(pendingRoute, requiresAppLaunchPin) {
            if (!requiresAppLaunchPin && pendingRoute == SanctuaryRoute.REMINDERS.route) {
                viewModel.selectRemindersSubTab(if (alarmHealth.allCriticalReady) "multiday" else "health")
                navigateTo(SanctuaryRoute.REMINDERS)
                onConsumePendingRoute()
            }
        }

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                SanctuaryHeaderBar(
                    appState = appState,
                    currentRoute = currentRoute,
                    isDarkMode = isDarkMode,
                    activeReminderCount = activeReminders.size,
                    onBackToToday = { navigateTo(SanctuaryRoute.TODAY) },
                    onToggleMvd = { viewModel.toggleMvdMode() },
                    onOpenReminders = { navigateTo(SanctuaryRoute.REMINDERS) },
                    onToggleTheme = { viewModel.toggleDarkMode() },
                    onOpenSettings = { navigateTo(SanctuaryRoute.SETTINGS) },
                    onToggleLowEnergy = { viewModel.toggleLowEnergy() },
                    onOpenBreathPacer = { viewModel.setBreathPacerOpen(true) },
                    onOpenCopilot = { viewModel.setCopilotOpen(true) },
                    onOpenBackupHub = { viewModel.setBackupHubOpen(true) },
                    onLockApp = { viewModel.lockSession() }
                )
            },
            bottomBar = {
                SanctuaryBottomBar(
                    currentRoute = currentRoute,
                    onSelectRoute = { route -> navigateTo(route) },
                    onOpenSpeedDial = { viewModel.setActionSheetOpen(true) }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = SanctuaryRoute.TODAY.route,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(SanctuaryRoute.TODAY.route) {
                        TodayScreen(
                            viewModel = viewModel,
                            onNavigate = { route -> navigateTo(route) },
                            onNavigateGrowth = { hub -> navigateTo(SanctuaryRoute.GROWTH, hub) }
                        )
                    }
                    composable(SanctuaryRoute.REFLECT.route) {
                        ReflectScreen(
                            viewModel = viewModel,
                            onNavigate = { route -> navigateTo(route) },
                            onOpenBreathPacer = { viewModel.setBreathPacerOpen(true) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(SanctuaryRoute.URGE.route) {
                        UrgeSurfingScreen(
                            viewModel = viewModel,
                            onOpenBreathPacer = { viewModel.setBreathPacerOpen(true) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(SanctuaryRoute.TIME_BLOCK.route) {
                        TimeBlockingScreen(viewModel = viewModel)
                    }
                    composable(SanctuaryRoute.GROWTH.route) {
                        GrowthScreen(viewModel = viewModel)
                    }
                    composable(SanctuaryRoute.INSIGHTS.route) {
                        InsightsScreen(
                            viewModel = viewModel,
                            onNavigate = { route -> navigateTo(route) }
                        )
                    }
                    composable(SanctuaryRoute.REMINDERS.route) {
                        RemindersScreen(viewModel = viewModel)
                    }
                    composable(SanctuaryRoute.SETTINGS.route) {
                        SettingsScreen(
                            viewModel = viewModel,
                            isDarkMode = isDarkMode,
                            onOpenAlarmHealth = {
                                viewModel.selectRemindersSubTab("health")
                                navigateTo(SanctuaryRoute.REMINDERS)
                            }
                        )
                    }
                }

                FloatingToastBanner(
                    message = toastMessage,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                )
            }
        }

        if (showActionSheet) {
            QuickActionSpeedDialSheet(
                onDismiss = { viewModel.setActionSheetOpen(false) },
                onOpenQuickAdd = { viewModel.setQuickAddOpen(true) },
                onNavigate = { route, hub -> navigateTo(route, hub) },
                onOpenAlarmHealth = {
                    viewModel.selectRemindersSubTab("health")
                    navigateTo(SanctuaryRoute.REMINDERS)
                },
                onOpenBreathPacer = { viewModel.setBreathPacerOpen(true) },
                onOpenFocusTimer = { viewModel.openFocusSession(null) },
                onOpenCopilot = { viewModel.setCopilotOpen(true) },
                onOpenBackupHub = { viewModel.setBackupHubOpen(true) }
            )
        }

        if (showQuickAdd) {
            UniversalQuickAddDialog(
                onDismiss = { viewModel.setQuickAddOpen(false) },
                onCreate = { kind, title, cat, dur, start, date ->
                    viewModel.submitQuickAdd(kind, title, cat, dur, start, date)
                }
            )
        }

        if (showBreathPacer) {
            BreathPacerModal(
                onDismiss = { viewModel.setBreathPacerOpen(false) },
                onCompletedCycle = { viewModel.showToast("🌬️ Calm restored (+10 XP)") }
            )
        }

        if (showFocusSession) {
            val linkedTitle = focusLinkedBlockId?.let { id ->
                appState.timeBlocks.orEmpty().firstOrNull { it.id == id }?.title
            } ?: "Deep Focus Sprint"
            FocusSessionModal(
                initialTitle = linkedTitle,
                linkedBlockId = focusLinkedBlockId,
                onDismiss = { viewModel.closeFocusSession() },
                onFinishFocus = { blockId, mins, title ->
                    viewModel.completeFocusSession(blockId, mins, title)
                }
            )
        }

        if (showCopilot) {
            val briefing = viewModel.formatCopilotBriefing()
            OfflineCopilotDialog(
                appState = appState,
                briefing = briefing,
                onDismiss = { viewModel.setCopilotOpen(false) },
                onSendPrompt = { prompt -> viewModel.appendCopilotChat(prompt) },
                onTriggerBriefingAction = { rec ->
                    when {
                        rec.suggestedActionLabel.contains("MVD", ignoreCase = true) -> viewModel.toggleMvdMode()
                        rec.suggestedActionLabel.contains("Time", ignoreCase = true) -> navigateTo(SanctuaryRoute.TIME_BLOCK)
                        else -> navigateTo(SanctuaryRoute.REFLECT)
                    }
                }
            )
        }

        if (showBackupHub) {
            val preview by viewModel.pendingImportPreview.collectAsState()
            Dialog(onDismissRequest = { viewModel.setBackupHubOpen(false) }) {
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
                        Text("💾 SAF Backup & Restore", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
                        Text(
                            "Export portable JSON (v20–v24 compatible) or import any saved backup cleanly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    createBackupLauncher.launch("selfcare-hero-native-${DateTimeUtils.todayStr()}.json")
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Export JSON") }
                            OutlinedButton(
                                onClick = {
                                    openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Import JSON") }
                        }
                        if (preview != null) {
                            val p = preview!!
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (!p.valid) {
                                        Text("Invalid backup: ${p.error}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    } else {
                                        Text("Ready: ${p.sourceFormat}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                                        p.inventoryDiff.take(4).forEach { diff ->
                                            Text("${diff.label}: ${diff.current} -> ${diff.incoming}", style = MaterialTheme.typography.labelSmall)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { viewModel.commitPendingImport() }, modifier = Modifier.weight(1f)) { Text("Commit") }
                                            OutlinedButton(onClick = { viewModel.dismissPendingImport() }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(onClick = { viewModel.setBackupHubOpen(false) }, modifier = Modifier.fillMaxWidth()) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

