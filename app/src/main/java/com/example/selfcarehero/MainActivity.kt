package com.example.selfcarehero

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.selfcarehero.data.FirestoreSyncRepository
import com.example.selfcarehero.data.SelfCareRepository
import com.example.selfcarehero.ui.components.HeaderBar
import com.example.selfcarehero.ui.dialogs.*
import com.example.selfcarehero.ui.screens.*
import com.example.selfcarehero.ui.theme.*
import com.example.selfcarehero.ui.viewmodel.SelfCareViewModel
import com.example.selfcarehero.ui.viewmodel.TabType
import com.example.selfcarehero.utils.SoundHapticsManager
import com.example.selfcarehero.data.UrgeSurfRepository
import com.example.selfcarehero.ui.viewmodel.UrgeSurfViewModel
import kotlinx.coroutines.delay

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.provider.Settings
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewClientCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.example.selfcarehero.utils.ReminderScheduler
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    private var webViewInstance: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SelfCareHeroTheme(isDarkMode = true) {
                BloomQuestWebViewScreen(
                    onWebViewCreated = { wv ->
                        webViewInstance = wv
                        handleLaunchIntent(intent, wv)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        webViewInstance?.let { handleLaunchIntent(intent, it) }
    }

    private fun handleLaunchIntent(intent: Intent, webView: WebView) {
        val openAlertId = intent.getStringExtra("open_alert_id")
        if (!openAlertId.isNullOrBlank()) {
            webView.postDelayed({
                webView.evaluateJavascript(
                    "window.dispatchEvent(new CustomEvent('bloomquest-open-reminder', { detail: { id: '$openAlertId' } }));",
                    null
                )
            }, 1000)
        }
    }
}

class BloomQuestNativeBridgeHandler(
    private val context: Context,
    private val webView: WebView
) {
    fun handleCommand(jsonStr: String): String {
        try {
            val json = JSONObject(jsonStr)
            val action = json.optString("action")
            when (action) {
                "getPermissions" -> {
                    val exactAlarmAllowed = ReminderScheduler.canScheduleExactAlarms(context)
                    val notificationsAllowed = ReminderScheduler.areNotificationsEnabled(context)
                    val fullScreenIntentAllowed = ReminderScheduler.canUseFullScreenIntent(context)
                    return JSONObject().apply {
                        put("status", "ok")
                        put("exactAlarmAllowed", exactAlarmAllowed)
                        put("notificationsAllowed", notificationsAllowed)
                        put("fullScreenIntentAllowed", fullScreenIntentAllowed)
                    }.toString()
                }

                "requestExactAlarmPermission" -> {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:" + context.packageName)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    }
                    return JSONObject().apply { put("status", "requested") }.toString()
                }

                "requestNotificationPermission" -> {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                        if (context is ComponentActivity) {
                            context.requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
                        }
                    } else {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(intent)
                    }
                    return JSONObject().apply { put("status", "requested") }.toString()
                }

                "scheduleReminder" -> {
                    val alertObj = json.optJSONObject("reminder")
                        ?: return JSONObject().apply { put("error", "missing reminder") }.toString()
                    val id = alertObj.optString("id", "")
                    val name = alertObj.optString("title", "Reminder")
                    val time = alertObj.optString("time", "09:00")
                    val mode = alertObj.optString("deliveryMode", "normal")
                    val type = alertObj.optString("type", "custom")
                    val daysJson = alertObj.optJSONArray("days")
                    val daysList = mutableListOf<Int>()
                    if (daysJson != null) {
                        for (i in 0 until daysJson.length()) {
                            daysList.add(daysJson.optInt(i))
                        }
                    } else {
                        daysList.addAll(listOf(0, 1, 2, 3, 4, 5, 6))
                    }

                    val alertItem = com.example.selfcarehero.model.AlertItem(
                        id = id,
                        n = name,
                        tm = time,
                        type = type,
                        active = true,
                        days = daysList,
                        deliveryMode = mode
                    )
                    ReminderScheduler.scheduleAlert(context, alertItem)
                    return JSONObject().apply { put("status", "scheduled"); put("id", id) }.toString()
                }

                "cancelReminder" -> {
                    val id = json.optString("id")
                    if (id.isNotBlank()) {
                        ReminderScheduler.cancelAlert(context, id)
                    }
                    return JSONObject().apply { put("status", "cancelled"); put("id", id) }.toString()
                }

                "snoozeReminder" -> {
                    val id = json.optString("id")
                    val name = json.optString("title", "Reminder")
                    val minutes = json.optInt("minutes", 10)
                    val mode = json.optString("deliveryMode", "normal")
                    if (id.isNotBlank()) {
                        ReminderScheduler.snoozeAlert(
                            context = context,
                            alertId = id,
                            alertName = name,
                            alertType = "custom",
                            deliveryMode = mode,
                            snoozeMinutes = minutes
                        )
                    }
                    return JSONObject().apply { put("status", "snoozed"); put("id", id) }.toString()
                }

                "syncAllReminders" -> {
                    val remindersArray = json.optJSONArray("reminders")
                    if (remindersArray != null) {
                        val items = mutableListOf<com.example.selfcarehero.model.AlertItem>()
                        for (i in 0 until remindersArray.length()) {
                            val r = remindersArray.optJSONObject(i) ?: continue
                            val id = r.optString("id", "")
                            if (id.isBlank()) continue
                            val name = r.optString("title", "Reminder")
                            val time = r.optString("time", "09:00")
                            val mode = r.optString("deliveryMode", "normal")
                            val active = r.optBoolean("enabled", true)
                            val type = r.optString("type", "custom")
                            val daysJson = r.optJSONArray("days")
                            val daysList = mutableListOf<Int>()
                            if (daysJson != null) {
                                for (d in 0 until daysJson.length()) daysList.add(daysJson.optInt(d))
                            } else {
                                daysList.addAll(listOf(0, 1, 2, 3, 4, 5, 6))
                            }
                            items.add(
                                com.example.selfcarehero.model.AlertItem(
                                    id = id,
                                    n = name,
                                    tm = time,
                                    type = type,
                                    active = active,
                                    days = daysList,
                                    deliveryMode = mode
                                )
                            )
                        }
                        ReminderScheduler.scheduleAllReminders(context, items)
                    }
                    return JSONObject().apply { put("status", "synced") }.toString()
                }
            }
        } catch (e: Exception) {
            return JSONObject().apply { put("error", e.message ?: "unknown") }.toString()
        }
        return JSONObject().apply { put("status", "unrecognized_command") }.toString()
    }
}

class BloomQuestJavascriptInterface(private val handler: BloomQuestNativeBridgeHandler) {
    @JavascriptInterface
    fun postMessage(jsonString: String): String {
        return handler.handleCommand(jsonString)
    }

    @JavascriptInterface
    fun getPermissionStatus(): String {
        return handler.handleCommand("{\"action\":\"getPermissions\"}")
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BloomQuestWebViewScreen(
    onWebViewCreated: (WebView) -> Unit = {}
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            val assetLoader = WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
                .build()

            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.parseColor("#121413"))

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    allowFileAccess = false
                    allowContentAccess = false
                    mediaPlaybackRequiresUserGesture = false
                    cacheMode = WebSettings.LOAD_DEFAULT
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }

                val bridgeHandler = BloomQuestNativeBridgeHandler(context, this)

                // 1. AndroidX WebMessageListener with strict origin check
                if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                    val allowedOrigins = setOf("https://appassets.androidplatform.net")
                    WebViewCompat.addWebMessageListener(
                        this,
                        "BloomQuestNativeBridge",
                        allowedOrigins
                    ) { _, message, _, _, replyProxy ->
                        val res = bridgeHandler.handleCommand(message.data ?: "{}")
                        replyProxy.postMessage(res)
                    }
                }

                // 2. High-performance JavascriptInterface fallback
                addJavascriptInterface(
                    BloomQuestJavascriptInterface(bridgeHandler),
                    "BloomQuestNative"
                )

                webViewClient = object : WebViewClientCompat() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest
                    ): WebResourceResponse? {
                        return assetLoader.shouldInterceptRequest(request.url)
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        val urlStr = request.url.toString()
                        if (!urlStr.startsWith("https://appassets.androidplatform.net")) {
                            try {
                                val browserIntent = Intent(Intent.ACTION_VIEW, request.url).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                                context.startActivity(browserIntent)
                                return true
                            } catch (_: Exception) {}
                        }
                        return false
                    }
                }

                loadUrl("https://appassets.androidplatform.net/assets/web/index.html")
                webViewRef = this
                onWebViewCreated(this)
            }
        },
        update = { webView ->
            webViewRef = webView
        }
    )
}

@Composable
fun MainApp(
    viewModel: SelfCareViewModel,
    urgeSurfViewModel: UrgeSurfViewModel
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val state by viewModel.state.collectAsState()
    val toastMessage by viewModel.toast.collectAsState()
    val showUrgeScreen by viewModel.showUrgeSurfingScreen.collectAsState()
    val isPinUnlocked by viewModel.isPinSessionUnlocked.collectAsState()

    if (showUrgeScreen) {
        if (state.pinLockEnabled && state.lockUrges && !isPinUnlocked) {
            com.example.selfcarehero.ui.components.PinProtectedScreen(
                sectionName = "Urge Surfing Protocol",
                sectionIcon = "🌊",
                viewModel = viewModel,
                onDismiss = { viewModel.closeUrgeSurfingScreen() }
            )
        } else {
            UrgeSurfingScreen(
                viewModel = urgeSurfViewModel,
                onBack = { viewModel.closeUrgeSurfingScreen() }
            )
        }
    } else if (state.pinLockEnabled && state.lockAppLaunch && !isPinUnlocked) {
        com.example.selfcarehero.ui.components.PinProtectedScreen(
            sectionName = "BloomQuest",
            sectionIcon = "🛡️",
            viewModel = viewModel
        )
    } else {
        // Back handling: If on secondary tab, return to TODAY
        if (currentTab != TabType.TODAY) {
            BackHandler {
                viewModel.selectTab(TabType.TODAY)
            }
        }

        // Auto-dismiss toast
        LaunchedEffect(toastMessage) {
            if (toastMessage != null) {
                delay(2500L)
                viewModel.clearToast()
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                HeaderBar(viewModel = viewModel)
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bottom_nav_bar")
            ) {
                TabType.entries.forEach { tab ->
                    val isSelected = currentTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { viewModel.selectTab(tab) },
                        alwaysShowLabel = false,
                        icon = {
                            Text(
                                text = tab.iconEmoji,
                                fontSize = if (isSelected) 18.sp else 15.sp
                            )
                        },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 9.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Screen Switching with smooth transitions
            when (currentTab) {
                TabType.TODAY -> TodayScreen(viewModel = viewModel)
                TabType.SKILLS -> SkillsScreen(viewModel = viewModel)
                TabType.LEARN -> LearnScreen(viewModel = viewModel)
                TabType.VIDEOS -> VideoLibraryScreen(viewModel = viewModel)
                TabType.STUDY -> StudyScreen(viewModel = viewModel)
                TabType.JOURNAL -> {
                    if (state.pinLockEnabled && state.lockJournal && !isPinUnlocked) {
                        com.example.selfcarehero.ui.components.PinProtectedScreen(
                            sectionName = "Confidential Journal & Reflections",
                            sectionIcon = "✍️",
                            viewModel = viewModel
                        )
                    } else {
                        JournalScreen(viewModel = viewModel)
                    }
                }
                TabType.ALERTS -> AlertsScreen(viewModel = viewModel)
                TabType.STATS -> StatsScreen(viewModel = viewModel)
            }

            // Toast Floating Notification
            AnimatedVisibility(
                visible = toastMessage != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { -40 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { -40 }),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(PastelApricotAmber)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = toastMessage ?: "",
                        color = LightTextEspresso,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }

    // Modal Overlays
    val showCloudSync by viewModel.showCloudSyncDialog.collectAsState()
    if (showCloudSync) {
        CloudSyncDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showCloudSyncDialog.value = false }
        )
    }

    val showEditNode by viewModel.showEditNodeDialog.collectAsState()
    val editingNode by viewModel.editingNode.collectAsState()
    if (showEditNode) {
        SkillEditDialog(
            node = editingNode,
            viewModel = viewModel,
            onDismiss = { viewModel.showEditNodeDialog.value = false }
        )
    }

    val showFocusTimer by viewModel.showFocusTimerDialog.collectAsState()
    if (showFocusTimer) {
        FocusTimerDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showFocusTimerDialog.value = false }
        )
    }

    val showUrge by viewModel.showUrgeDialog.collectAsState()
    if (showUrge) {
        UrgeSurfingDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showUrgeDialog.value = false }
        )
    }

    val showRewardShop by viewModel.showRewardShopDialog.collectAsState()
    if (showRewardShop) {
        RewardShopDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showRewardShopDialog.value = false }
        )
    }

    val showAddLearn by viewModel.showAddLearnDialog.collectAsState()
    if (showAddLearn) {
        AddLearnDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showAddLearnDialog.value = false }
        )
    }

    val showTeachBack by viewModel.showTeachBackDialog.collectAsState()
    val teachBackTarget by viewModel.teachBackTargetItem.collectAsState()
    if (showTeachBack && teachBackTarget != null) {
        com.example.selfcarehero.ui.dialogs.TeachBackDialog(
            item = teachBackTarget!!,
            viewModel = viewModel,
            onDismiss = {
                viewModel.showTeachBackDialog.value = false
                viewModel.teachBackTargetItem.value = null
            }
        )
    }

    val showAddTopic by viewModel.showAddTopicDialog.collectAsState()
    if (showAddTopic) {
        AddTopicDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showAddTopicDialog.value = false }
        )
    }

    val showAddAlert by viewModel.showAddAlertDialog.collectAsState()
    if (showAddAlert) {
        AddAlertDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showAddAlertDialog.value = false }
        )
    }

    // Weekly Review Dialog
    val showWeeklyReview by viewModel.showWeeklyReviewDialog.collectAsState()
    if (showWeeklyReview) {
        WeeklyReviewDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showWeeklyReviewDialog.value = false }
        )
    }

    // Confirm Restore Dialog with 'CONFIRM' safety guard
    val showConfirmRestore by viewModel.showConfirmRestoreDialog.collectAsState()
    val pendingSnapshot by viewModel.pendingRestoreSnapshot.collectAsState()
    if (showConfirmRestore && pendingSnapshot != null) {
        ConfirmRestoreDialog(
            snapshot = pendingSnapshot,
            onConfirm = { viewModel.executeConfirmedRestore() },
            onDismiss = {
                viewModel.showConfirmRestoreDialog.value = false
                viewModel.pendingRestoreSnapshot.value = null
            }
        )
    }

    // Reset Hero Guard Dialog
    val showResetHero by viewModel.showResetHeroDialog.collectAsState()
    if (showResetHero) {
        ResetHeroDialog(
            onConfirm = { viewModel.executeResetHero() },
            onDismiss = { viewModel.showResetHeroDialog.value = false }
        )
    }

    // Celebration Gold Shimmer Modal
    val showCelebration by viewModel.showCelebration.collectAsState()
    val celebrationTitle by viewModel.celebrationTitle.collectAsState()
    val celebrationSubtitle by viewModel.celebrationSubtitle.collectAsState()
    if (showCelebration) {
        CelebrationDialog(
            title = celebrationTitle,
            subtitle = celebrationSubtitle,
            onDismiss = { viewModel.showCelebration.value = false }
        )
    }

    // Comeback Bonus Welcome Dialog
    if (state.comebackBonus != null && state.comebackBonus?.pending == true) {
        ComebackBonusDialog(
            bonus = state.comebackBonus!!,
            onDismiss = { viewModel.dismissComebackBonus() }
        )
    }

    // Guided Routine Player Dialog
    val showRoutinePlayer by viewModel.showRoutinePlayerDialog.collectAsState()
    val activeRoutine by viewModel.activeRoutine.collectAsState()
    if (showRoutinePlayer && activeRoutine != null) {
        RoutinePlayerDialog(
            routine = activeRoutine!!,
            viewModel = viewModel,
            onDismiss = {
                viewModel.showRoutinePlayerDialog.value = false
                viewModel.activeRoutine.value = null
            }
        )
    }

    // Somatic Breath Pacer Dialog
    val showBreathPacer by viewModel.showBreathPacerDialog.collectAsState()
    if (showBreathPacer) {
        BreathPacerDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showBreathPacerDialog.value = false }
        )
    }


    // Executive Monthly Recap Dialog
    val showMonthlyRecap by viewModel.showMonthlyRecapDialog.collectAsState()
    if (showMonthlyRecap) {
        MonthlyRecapDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showMonthlyRecapDialog.value = false }
        )
    }

    // Anti-Goal Edit Dialog
    val showEditAntiGoal by viewModel.showEditAntiGoalDialog.collectAsState()
    val editingAntiGoal by viewModel.editingAntiGoal.collectAsState()
    if (showEditAntiGoal) {
        com.example.selfcarehero.ui.dialogs.AntiGoalEditDialog(
            item = editingAntiGoal,
            viewModel = viewModel,
            onDismiss = {
                viewModel.showEditAntiGoalDialog.value = false
                viewModel.editingAntiGoal.value = null
            }
        )
    }

    // 90-Day Life Sprint Dialog
    val showSprintGoal by viewModel.showSprintGoalDialog.collectAsState()
    if (showSprintGoal) {
        com.example.selfcarehero.ui.dialogs.SprintGoalDialog(
            goal = state.activeSprint,
            viewModel = viewModel,
            onDismiss = { viewModel.showSprintGoalDialog.value = false }
        )
    }

    // Circadian Sleep Settings Dialog
    val showCircadianSettings by viewModel.showCircadianSettingsDialog.collectAsState()
    if (showCircadianSettings) {
        com.example.selfcarehero.ui.dialogs.CircadianSettingsDialog(
            config = state.circadianConfig,
            viewModel = viewModel,
            onDismiss = { viewModel.showCircadianSettingsDialog.value = false }
        )
    }

    // Carrot-Coin Habit Staking Dialog
    val showHabitContract by viewModel.showHabitContractDialog.collectAsState()
    if (showHabitContract) {
        com.example.selfcarehero.ui.dialogs.HabitContractDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showHabitContractDialog.value = false }
        )
    }

    // Streak Break Rescue Dialog
    val showRescueContract by viewModel.showRescueContractDialog.collectAsState()
    val rescueTarget by viewModel.rescueContractTarget.collectAsState()
    if (showRescueContract && rescueTarget != null) {
        com.example.selfcarehero.ui.dialogs.StreakBreakRescueDialog(
            contract = rescueTarget!!,
            viewModel = viewModel,
            onDismiss = {
                viewModel.showRescueContractDialog.value = false
                viewModel.rescueContractTarget.value = null
            }
        )
    }

    // Book & EQ Guide In-App Reader Modal
    val selectedBookForReading by viewModel.selectedBookForReading.collectAsState()
    if (selectedBookForReading != null) {
        BookReaderDialog(
            book = selectedBookForReading!!,
            viewModel = viewModel,
            onDismiss = { viewModel.closeBookReader() }
        )
    }

    // Add Custom Book / PDF Dialog
    val showAddBook by viewModel.showAddBookDialog.collectAsState()
    if (showAddBook) {
        AddBookDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showAddBookDialog.value = false }
        )
    }

    // AI Progression Export / Import Dialog
    val showAiExportImport by viewModel.showAiExportImportDialog.collectAsState()
    if (showAiExportImport) {
        ProgressionExportImportDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showAiExportImportDialog.value = false }
        )
    }

    // PIN Settings & Verification Dialogs (Phase 3, Feature 12)
    val showPinSettings by viewModel.showPinSettingsDialog.collectAsState()
    if (showPinSettings) {
        com.example.selfcarehero.ui.dialogs.PinSettingsDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showPinSettingsDialog.value = false }
        )
    }

    val showPinVerification by viewModel.showPinVerificationDialog.collectAsState()
    val pinTitle by viewModel.pinVerificationTitle.collectAsState()
    val pinSubtitle by viewModel.pinVerificationSubtitle.collectAsState()
    if (showPinVerification) {
        com.example.selfcarehero.ui.dialogs.PinVerificationDialog(
            viewModel = viewModel,
            title = pinTitle,
            subtitle = pinSubtitle,
            onDismiss = { viewModel.showPinVerificationDialog.value = false }
        )
    }

    // Future Learning Roadmap Dialogs
    val showAddRoadmapGoal by viewModel.showAddRoadmapGoalDialog.collectAsState()
    val editingRoadmapGoal by viewModel.editingRoadmapGoal.collectAsState()
    if (showAddRoadmapGoal) {
        RoadmapGoalDialog(
            goal = editingRoadmapGoal,
            viewModel = viewModel,
            onDismiss = {
                viewModel.showAddRoadmapGoalDialog.value = false
                viewModel.editingRoadmapGoal.value = null
            }
        )
    }

    val showAddRoadmapStep by viewModel.showAddRoadmapStepDialog.collectAsState()
    val editingRoadmapStep by viewModel.editingRoadmapStep.collectAsState()
    val roadmapStepGoalId by viewModel.roadmapStepGoalId.collectAsState()
    val roadmapStepParentId by viewModel.roadmapStepParentId.collectAsState()
    if (showAddRoadmapStep) {
        RoadmapStepDialog(
            step = editingRoadmapStep,
            goalId = roadmapStepGoalId,
            parentId = roadmapStepParentId,
            viewModel = viewModel,
            onDismiss = {
                viewModel.showAddRoadmapStepDialog.value = false
                viewModel.editingRoadmapStep.value = null
            }
        )
    }

    val showRoadmapTagDialog by viewModel.showRoadmapTagDialog.collectAsState()
    if (showRoadmapTagDialog) {
        RoadmapTagDialog(
            viewModel = viewModel,
            onDismiss = { viewModel.showRoadmapTagDialog.value = false }
        )
    }
    }
}
