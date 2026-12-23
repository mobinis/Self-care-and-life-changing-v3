package com.selfcarehero.nativeapp

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.annotation.VisibleForTesting
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.selfcarehero.nativeapp.data.ShareIntentResourceExtractor
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.AgentHostEffect
import com.selfcarehero.nativeapp.domain.CopilotBriefingTarget
import com.selfcarehero.nativeapp.domain.CopilotRoutingEngine
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.GlobalSearchActionKind
import com.selfcarehero.nativeapp.domain.LocalCrashReporter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.ToolkitTab
import com.selfcarehero.nativeapp.domain.harness.OpenRouterOAuthHelper
import com.selfcarehero.nativeapp.plugins.PluginPlacementOption
import com.selfcarehero.nativeapp.ui.*
import com.selfcarehero.nativeapp.ui.components.BreathPacerModal
import com.selfcarehero.nativeapp.ui.components.CairnLogoMark
import com.selfcarehero.nativeapp.ui.components.CairnPrimaryButton
import com.selfcarehero.nativeapp.ui.components.CairnSecondaryButton
import com.selfcarehero.nativeapp.ui.components.EcosystemFeedModal
import com.selfcarehero.nativeapp.ui.components.FloatingToastBanner
import com.selfcarehero.nativeapp.ui.components.FocusSessionModal
import com.selfcarehero.nativeapp.ui.components.EveningShutdownDialog
import com.selfcarehero.nativeapp.ui.components.LifeToolkitModal
import com.selfcarehero.nativeapp.ui.components.LivingConstellationDialog
import com.selfcarehero.nativeapp.ui.components.OfflineCopilotDialog
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.components.PocketWinsDialog
import com.selfcarehero.nativeapp.ui.components.QuickActionSpeedDialSheet
import com.selfcarehero.nativeapp.ui.components.RecentsPrivacyEffect
import com.selfcarehero.nativeapp.ui.components.RewardStoreModal
import com.selfcarehero.nativeapp.ui.components.SanctuaryBottomBar
import com.selfcarehero.nativeapp.ui.components.SanctuaryHeaderBar
import com.selfcarehero.nativeapp.ui.components.ThoughtReframeDialog
import com.selfcarehero.nativeapp.ui.components.UniversalQuickAddDialog
import com.selfcarehero.nativeapp.ui.components.WarmConnectionSheetDialog
import com.selfcarehero.nativeapp.ui.screens.AiCommandCenterScreen
import com.selfcarehero.nativeapp.ui.screens.EnglishPracticeStudioWorkspaceOverlay
import com.selfcarehero.nativeapp.ui.screens.FieldbookWorkspaceOverlay
import com.selfcarehero.nativeapp.ui.screens.GlobalSearchOverlay
import com.selfcarehero.nativeapp.ui.screens.ReportProblemDialog
import com.selfcarehero.nativeapp.ui.screens.MoneyPillarWorkspaceOverlay
import com.selfcarehero.nativeapp.ui.screens.PersonalDevelopmentEcosystemWorkspaceOverlay
import com.selfcarehero.nativeapp.ui.screens.GrowthScreen
import com.selfcarehero.nativeapp.ui.screens.LearnHubScreen
import com.selfcarehero.nativeapp.ui.screens.PlanHubScreen
import com.selfcarehero.nativeapp.ui.screens.VaultHubScreen
import com.selfcarehero.nativeapp.ui.screens.YouHubScreen
import com.selfcarehero.nativeapp.ui.screens.InsightsScreen
import com.selfcarehero.nativeapp.ui.screens.PluginDetailScreen
import com.selfcarehero.nativeapp.ui.screens.PluginVisualEditorScreen
import com.selfcarehero.nativeapp.ui.screens.PluginsManagerScreen
import com.selfcarehero.nativeapp.ui.screens.ReflectScreen
import com.selfcarehero.nativeapp.ui.screens.RemindersScreen
import com.selfcarehero.nativeapp.ui.screens.SettingsScreen
import com.selfcarehero.nativeapp.ui.screens.TimeBlockingScreen
import com.selfcarehero.nativeapp.ui.screens.TodayScreen
import com.selfcarehero.nativeapp.ui.screens.CuratedResourceDetailDialog
import com.selfcarehero.nativeapp.ui.screens.ResearchPackDetailDialog
import com.selfcarehero.nativeapp.ui.screens.UniversalResourceCaptureDialog
import com.selfcarehero.nativeapp.ui.screens.UrgeSurfingScreen
import com.selfcarehero.nativeapp.ui.theme.LocalSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.ResolveScreenSanctuaryStyle
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme

object NativeCoreMetadata {
    const val CHUNK_LABEL = "Chunk 2/3/4/5 — Native Core, Ink & Ember Cairn & Signed Release (v3.6.0)"
    const val PERMISSION_PROFILE = "Alarms + Notifications + Full-Screen Intent (zero SYSTEM_ALERT_WINDOW)"
}

internal fun shouldShowAppLaunchPinGate(
    pinLockEnabled: Boolean,
    lockAppLaunch: Boolean,
    isUnlocked: Boolean
): Boolean = pinLockEnabled && lockAppLaunch && !isUnlocked

internal fun isVaultAwaitingInitialHydration(
    vaultLoadState: VaultLoadState,
    isStateLoading: Boolean,
    stateLoadError: String?
): Boolean = (vaultLoadState is VaultLoadState.Loading ||
    (vaultLoadState is VaultLoadState.Missing && isStateLoading)) &&
    stateLoadError.isNullOrBlank()

internal object CairnDeepLinkSanitizer {
    private const val MAX_PLUGIN_DEEP_LINK_LENGTH = 124
    private val SAFE_NAV_EXTRA_REGEX = Regex("^[a-z0-9_]{1,48}$")
    private val SAFE_PLUGIN_DEEP_LINK_REGEX = Regex(
        "^plugin://[a-z0-9][a-z0-9._-]{1,63}(/[a-z0-9][a-z0-9._-]{0,47})?$"
    )

    fun sanitizeNavExtra(raw: String?): String? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (trimmed.any { it.isISOControl() || it.isWhitespace() }) return null
        if (SAFE_NAV_EXTRA_REGEX.matches(trimmed)) return trimmed
        if (trimmed.length <= MAX_PLUGIN_DEEP_LINK_LENGTH &&
            !trimmed.contains("..") &&
            SAFE_PLUGIN_DEEP_LINK_REGEX.matches(trimmed)
        ) {
            return trimmed
        }
        return null
    }
}

class MainActivity : FragmentActivity() {
    private val pendingOpenRoute = mutableStateOf<String?>(null)
    private val pendingOpenHub = mutableStateOf<String?>(null)
    private val pendingOAuthCode = mutableStateOf<String?>(null)
    private val pendingShareIntent = mutableStateOf<Intent?>(null)
    private val pendingShareNonce = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        pendingOpenRoute.value = sanitizeNavExtra(intent?.getStringExtra(EXTRA_OPEN_ROUTE))
        pendingOpenHub.value = sanitizeNavExtra(intent?.getStringExtra(EXTRA_OPEN_HUB))
        pendingOAuthCode.value = OpenRouterOAuthHelper.parseCallbackCode(intent?.dataString)
        if (pendingOAuthCode.value != null && pendingOpenRoute.value == null) {
            pendingOpenRoute.value = "ai_hub"
        }
        if (ShareIntentResourceExtractor.isShareIntent(intent)) {
            pendingShareIntent.value = Intent(intent)
            pendingShareNonce.value = pendingShareNonce.value + 1
        }

        setContent {
            val viewModel: SanctuaryViewModel = viewModel()
            val pendingRoute by pendingOpenRoute
            val pendingHub by pendingOpenHub
            val oauthCode by pendingOAuthCode
            val shareIntent by pendingShareIntent
            val shareNonce by pendingShareNonce
            LaunchedEffect(oauthCode) {
                val code = oauthCode
                if (!code.isNullOrBlank()) {
                    pendingOAuthCode.value = null
                    viewModel.handleOpenRouterOAuthCallback(code)
                }
            }
            SanctuaryAppRoot(
                viewModel = viewModel,
                pendingRoute = pendingRoute,
                pendingHub = pendingHub,
                onConsumePendingRoute = {
                    pendingOpenRoute.value = null
                    pendingOpenHub.value = null
                },
                pendingShareIntent = shareIntent,
                pendingShareNonce = shareNonce,
                onConsumePendingShare = {
                    pendingShareIntent.value = null
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        OpenRouterOAuthHelper.parseCallbackCode(intent.dataString)?.let { code ->
            pendingOAuthCode.value = code
            pendingOpenRoute.value = "ai_hub"
        }
        sanitizeNavExtra(intent.getStringExtra(EXTRA_OPEN_ROUTE))?.let { route ->
            pendingOpenRoute.value = route
            pendingOpenHub.value = sanitizeNavExtra(intent.getStringExtra(EXTRA_OPEN_HUB))
        }
        if (ShareIntentResourceExtractor.isShareIntent(intent)) {
            pendingShareIntent.value = Intent(intent)
            pendingShareNonce.value = pendingShareNonce.value + 1
        }
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
        const val EXTRA_OPEN_HUB = "extra_open_hub"

        @VisibleForTesting
        internal fun sanitizeNavExtra(raw: String?): String? = CairnDeepLinkSanitizer.sanitizeNavExtra(raw)
    }
}

@VisibleForTesting
@Composable
internal fun SanctuaryAppRoot(
    viewModel: SanctuaryViewModel,
    pendingRoute: String? = null,
    pendingHub: String? = null,
    onConsumePendingRoute: () -> Unit = {},
    pendingShareIntent: Intent? = null,
    pendingShareNonce: Int = 0,
    onConsumePendingShare: () -> Unit = {}
) {
    val appState by viewModel.appState.collectAsState()
    val prefs by viewModel.prefs.collectAsState()
    val activeReminders by viewModel.activeReminders.collectAsState()
    val alarmHealth by viewModel.alarmHealth.collectAsState()
    val isUnlocked by viewModel.isUnlocked.collectAsState()
    val selectedGrowthHub by viewModel.selectedGrowthHub.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val activeRippleToast by viewModel.activeRippleToast.collectAsState()
    val showEcosystemFeed by viewModel.showEcosystemFeed.collectAsState()
    val showActionSheet by viewModel.showActionSheet.collectAsState()
    val showQuickAdd by viewModel.showQuickAdd.collectAsState()
    val showGlobalSearch by viewModel.showGlobalSearch.collectAsState()
    val showBreathPacer by viewModel.showBreathPacer.collectAsState()
    val showFocusSession by viewModel.showFocusSession.collectAsState()
    val focusLinkedBlockId by viewModel.focusLinkedBlockId.collectAsState()
    val showCopilot by viewModel.showCopilot.collectAsState()
    val showBackupHub by viewModel.showBackupHub.collectAsState()
    val showRewardStore by viewModel.showRewardStore.collectAsState()
    val showResourceCapture by viewModel.showResourceCapture.collectAsState()
    val selectedCuratedResourceId by viewModel.selectedCuratedResourceId.collectAsState()
    val selectedResearchPackId by viewModel.selectedResearchPackId.collectAsState()
    val fieldbookOpen by viewModel.fieldbookOpen.collectAsState()
    val englishStudioOpen by viewModel.englishStudioOpen.collectAsState()
    val learningEcosystemOpen by viewModel.learningEcosystemOpen.collectAsState()
    val moneyPillarOpen by viewModel.moneyPillarOpen.collectAsState()
    val activeFieldbookGuideId by viewModel.activeFieldbookGuideId.collectAsState()
    val fieldbookStepSessionGuideId by viewModel.fieldbookStepSessionGuideId.collectAsState()
    val showLifeToolkit by viewModel.showLifeToolkit.collectAsState()
    val lifeToolkitInitialTab by viewModel.lifeToolkitInitialTab.collectAsState()
    val showLifeConstellation by viewModel.showLifeConstellation.collectAsState()
    val showPocketWinsJar by viewModel.showPocketWinsJar.collectAsState()
    val showThoughtReframe by viewModel.showThoughtReframe.collectAsState()
    val showEveningShutdown by viewModel.showEveningShutdown.collectAsState()
    val activeWarmContactId by viewModel.activeWarmContactId.collectAsState()
    val screenTourTargetRoute by viewModel.screenTourTargetRoute.collectAsState()
    val crashReport by viewModel.crashReport.collectAsState()
    val stateLoadError by viewModel.stateLoadError.collectAsState()
    val activeThemePack by viewModel.activeThemePack.collectAsState()
    val activeFontPack by viewModel.activeFontPack.collectAsState()
    val resolvedFontScale by viewModel.resolvedFontScale.collectAsState()
    val resolvedMotionRuntime by viewModel.resolvedMotionRuntime.collectAsState()
    val pluginV2Registry by viewModel.pluginV2Registry.collectAsState()
    val vaultLoadState by viewModel.vaultLoadState.collectAsState()
    val isStateLoading by viewModel.isStateLoading.collectAsState()
    val manualAiPendingPluginHandoff by viewModel.manualAiPendingPluginHandoff.collectAsState()
    val tier4ReducedMotion = resolvedMotionRuntime.effectiveDurationMs == 0

    val systemDark = isSystemInDarkTheme()
    val isDarkMode = prefs.isDarkMode ?: systemDark

    var showReportProblem by rememberSaveable { mutableStateOf(false) }
    var lastBackgroundedAtMs by rememberSaveable { mutableStateOf(0L) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (appState.pinLockEnabled) {
            lastBackgroundedAtMs = System.currentTimeMillis()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissions()
        val pausedAt = lastBackgroundedAtMs
        if (pausedAt > 0L) {
            lastBackgroundedAtMs = 0L
            if (appState.pinLockEnabled && (System.currentTimeMillis() - pausedAt) >= 10_000L) {
                viewModel.lockSession()
            }
        }
    }

    var hubPassphrase by remember { mutableStateOf("") }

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

    val createEncryptedBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val pass = hubPassphrase
        hubPassphrase = ""
        if (uri != null && pass.isNotEmpty()) {
            viewModel.exportEncryptedArchiveToUri(uri, pass)
        }
    }

    val openEncryptedBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val pass = hubPassphrase
        hubPassphrase = ""
        if (uri != null && pass.isNotEmpty()) {
            viewModel.previewEncryptedArchiveFromUri(uri, pass)
        }
    }

    SelfCareHeroNativeTheme(
        isDarkMode = isDarkMode,
        themeSettings = appState.themePersonalization,
        presetOverride = prefs.stylePreset,
        tier4ThemePack = activeThemePack,
        tier4FontPack = activeFontPack,
        tier4FontScale = resolvedFontScale.toFloat(),
        tier4ReducedMotion = tier4ReducedMotion
    ) {
        RecentsPrivacyEffect(hideInRecents = appState.pinLockEnabled)

        if (isVaultAwaitingInitialHydration(vaultLoadState, isStateLoading, stateLoadError)) {
            val style = LocalSanctuaryStyle.current
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = style.bg
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CairnLogoMark(size = 44.dp, description = "Loading Cairn")
                }
            }
            return@SelfCareHeroNativeTheme
        }

        val requiresAppLaunchPin = shouldShowAppLaunchPinGate(
            pinLockEnabled = appState.pinLockEnabled,
            lockAppLaunch = appState.lockAppLaunch,
            isUnlocked = isUnlocked
        )

        if (requiresAppLaunchPin) {
            PinLockGateScreen(
                title = "Cairn",
                subtitle = "Enter your 4-digit PIN to unlock",
                storedHash = appState.pinHash,
                lockoutState = PinLockoutState(
                    failedAttempts = prefs.pinFailedAttempts,
                    lockedUntilEpochMs = prefs.pinLockedUntilEpochMs
                ),
                biometricEnabled = appState.biometricUnlockEnabled == true || prefs.biometricUnlockEnabled,
                onAttemptPin = { viewModel.verifyPinWithRateLimit(it) },
                onUnlocked = { viewModel.markUnlocked() }
            )
            return@SelfCareHeroNativeTheme
        }

        // Only stage incoming Android Share payloads AFTER vault hydration and PIN unlock gate pass.
        LaunchedEffect(pendingShareNonce, isUnlocked) {
            val incomingShare = pendingShareIntent
            if (incomingShare != null && !requiresAppLaunchPin) {
                onConsumePendingShare()
                viewModel.stageSharedIntent(incomingShare)
            }
        }

        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val isNavGraphReady = backStackEntry != null
        val currentRouteStr = backStackEntry?.destination?.route ?: SanctuaryRoute.TODAY.route
        val currentRoute = SanctuaryRoute.entries.firstOrNull { it.route == currentRouteStr } ?: SanctuaryRoute.TODAY
        var lastWorkspaceRouteId by rememberSaveable { mutableStateOf(SanctuaryRoute.TODAY.route) }
        var lastWorkspaceGrowthHubId by rememberSaveable { mutableStateOf<String?>(null) }
        LaunchedEffect(isNavGraphReady, currentRoute, selectedGrowthHub) {
            if (isNavGraphReady && currentRoute != SanctuaryRoute.AI_HUB) {
                lastWorkspaceRouteId = currentRoute.route
                lastWorkspaceGrowthHubId = if (currentRoute == SanctuaryRoute.GROWTH) selectedGrowthHub.id else null
            }
        }

        var navHistoryRaw by rememberSaveable { mutableStateOf("") }
        val navHistory = TodayNavigationEngine.deserializeNavHistory(navHistoryRaw)
        val currentDestination = TodayNavigationEngine.normalizeDestination(
            routeId = currentRoute.route,
            growthHubId = if (currentRoute == SanctuaryRoute.GROWTH) selectedGrowthHub.id else null
        )
        val backPreview = TodayNavigationEngine.resolveBackDestination(navHistory, currentDestination)

        fun navigateTo(
            route: SanctuaryRoute,
            growthHub: GrowthHub? = null,
            recordHistory: Boolean = true
        ): Boolean {
            if (showActionSheet) {
                viewModel.setActionSheetOpen(false)
            }
            if (showGlobalSearch) {
                viewModel.closeGlobalSearch()
            }
            if (englishStudioOpen) {
                viewModel.closeEnglishStudio()
            }
            if (learningEcosystemOpen) {
                viewModel.closeLearningEcosystem()
            }
            if (moneyPillarOpen) {
                viewModel.closeMoneyPillar()
            }
            if (fieldbookOpen) {
                viewModel.closeFieldbook()
            }
            val effectiveHub = growthHub ?: if (route == SanctuaryRoute.GROWTH) selectedGrowthHub else null
            if (growthHub != null) {
                viewModel.selectGrowthHub(growthHub)
            }
            val graphReady = runCatching { navController.graph.findNode(route.route) != null }
                .getOrDefault(false) && navController.currentDestination != null
            if (!graphReady) return false
            val liveRouteStr = navController.currentDestination?.route ?: SanctuaryRoute.TODAY.route
            val liveRoute = SanctuaryRoute.entries.firstOrNull { it.route == liveRouteStr } ?: SanctuaryRoute.TODAY
            val liveDestination = TodayNavigationEngine.normalizeDestination(
                routeId = liveRoute.route,
                growthHubId = if (liveRoute == SanctuaryRoute.GROWTH) selectedGrowthHub.id else null
            )
            val nextDest = TodayNavigationEngine.normalizeDestination(
                routeId = route.route,
                growthHubId = effectiveHub?.id
            )
            if (liveDestination == nextDest) return true
            if (recordHistory) {
                val updatedHistory = TodayNavigationEngine.pushNavHistory(
                    history = navHistory,
                    from = liveDestination,
                    to = nextDest
                )
                navHistoryRaw = TodayNavigationEngine.serializeNavHistory(updatedHistory)
            }
            if (liveRoute == route) return true
            if (route == SanctuaryRoute.TODAY) {
                val popped = navController.popBackStack(SanctuaryRoute.TODAY.route, inclusive = false)
                if (!popped) {
                    navController.navigate(SanctuaryRoute.TODAY.route) {
                        popUpTo(navController.graph.id) {
                            inclusive = true
                        }
                        launchSingleTop = true
                    }
                }
            } else {
                navController.navigate(route.route) {
                    popUpTo(SanctuaryRoute.TODAY.route) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            return true
        }

        fun handleBack() {
            if (showActionSheet) {
                viewModel.setActionSheetOpen(false)
                return
            }
            if (showGlobalSearch) {
                viewModel.closeGlobalSearch()
                return
            }
            if (fieldbookStepSessionGuideId != null) {
                viewModel.exitFieldbookStepMode()
                return
            }
            if (activeFieldbookGuideId != null) {
                viewModel.selectFieldbookGuide(null)
                return
            }
            if (englishStudioOpen) {
                viewModel.closeEnglishStudio()
                return
            }
            if (learningEcosystemOpen) {
                viewModel.closeLearningEcosystem()
                return
            }
            if (moneyPillarOpen) {
                viewModel.closeMoneyPillar()
                return
            }
            if (fieldbookOpen) {
                viewModel.closeFieldbook()
                return
            }
            val resolution = TodayNavigationEngine.resolveBackDestination(navHistory, currentDestination)
            if (resolution.shouldExitApp || resolution.target == null) return
            navHistoryRaw = TodayNavigationEngine.serializeNavHistory(resolution.nextHistory)
            val targetRoute = SanctuaryRoute.entries.firstOrNull { it.route == resolution.target.routeId }
                ?: SanctuaryRoute.TODAY
            val targetHub = resolution.target.growthHubId?.let { hubId ->
                GrowthHub.entries.firstOrNull { it.id == hubId }
            }
            navigateTo(route = targetRoute, growthHub = targetHub, recordHistory = false)
        }

        BackHandler(enabled = showActionSheet || showGlobalSearch || englishStudioOpen || learningEcosystemOpen || moneyPillarOpen || fieldbookOpen || !backPreview.shouldExitApp) {
            handleBack()
        }

        LaunchedEffect(pendingRoute, pendingHub, requiresAppLaunchPin, isStateLoading, isNavGraphReady) {
            if (!requiresAppLaunchPin && isNavGraphReady && !pendingRoute.isNullOrBlank()) {
                if (pendingRoute.startsWith("plugin://")) {
                    if (isStateLoading) return@LaunchedEffect
                    if (viewModel.handlePluginV2DeepLink(pendingRoute)) {
                        if (!navigateTo(SanctuaryRoute.PLUGIN_DETAIL)) return@LaunchedEffect
                    }
                    onConsumePendingRoute()
                    return@LaunchedEffect
                }
                val targetRoute = SanctuaryRoute.entries.firstOrNull { it.route == pendingRoute }
                if (targetRoute != null) {
                    if (targetRoute == SanctuaryRoute.REMINDERS) {
                        val sub = if (pendingHub == "health" || !alarmHealth.allCriticalReady) "health" else "multiday"
                        viewModel.selectRemindersSubTab(sub)
                    }
                    val targetHub = pendingHub?.let { hubId ->
                        GrowthHub.entries.firstOrNull { it.id == hubId }
                    }
                    withFrameNanos { }
                    if (!navigateTo(targetRoute, targetHub)) return@LaunchedEffect
                }
                onConsumePendingRoute()
            }
        }

        LaunchedEffect(manualAiPendingPluginHandoff, isNavGraphReady) {
            if (manualAiPendingPluginHandoff != null && isNavGraphReady) {
                viewModel.setCopilotOpen(false)
                viewModel.consumeManualAiPluginHandoff()
                navigateTo(SanctuaryRoute.PLUGIN_EDITOR)
            }
        }

        LaunchedEffect(screenTourTargetRoute, requiresAppLaunchPin, isNavGraphReady) {
            val targetRoute = screenTourTargetRoute
            if (!requiresAppLaunchPin && isNavGraphReady && !targetRoute.isNullOrBlank()) {
                val routeEnum = SanctuaryRoute.entries.firstOrNull { it.route == targetRoute }
                if (routeEnum != null) {
                    if (navigateTo(routeEnum)) {
                        withFrameNanos { }
                        withFrameNanos { }
                        viewModel.confirmScreenTourRouteRendered(targetRoute)
                    }
                }
            }
        }

        LaunchedEffect(isNavGraphReady) {
            if (!isNavGraphReady) return@LaunchedEffect
            viewModel.agentHostEffects.collect { effect ->
                when (effect) {
                    is AgentHostEffect.Navigate -> {
                        val destRoute = SanctuaryRoute.entries.firstOrNull { it.route == effect.routeId } ?: SanctuaryRoute.TODAY
                        val destHub = effect.growthHubId?.let { hid ->
                            GrowthHub.entries.firstOrNull { it.id == hid }
                        }
                        navigateTo(destRoute, destHub)
                    }
                    is AgentHostEffect.OpenBreathPacer -> viewModel.setBreathPacerOpen(true)
                    is AgentHostEffect.OpenFocusTimer -> viewModel.openFocusSession(effect.linkedBlockId)
                }
            }
        }

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                SanctuaryHeaderBar(
                    appState = appState,
                    currentRoute = currentRoute,
                    selectedGrowthHub = selectedGrowthHub,
                    isDarkMode = isDarkMode,
                    activeReminderCount = activeReminders.size,
                    backButtonLabel = TodayNavigationEngine.getBackButtonLabel(backPreview.target),
                    onBack = { handleBack() },
                    onToggleLowEnergyMvd = { viewModel.toggleMvdMode() },
                    onOpenReminders = { navigateTo(SanctuaryRoute.REMINDERS) },
                    onToggleTheme = { viewModel.toggleDarkMode() },
                    onOpenSettings = { navigateTo(SanctuaryRoute.SETTINGS) },
                    onOpenBreathPacer = { viewModel.setBreathPacerOpen(true) },
                    onOpenCopilot = { navigateTo(SanctuaryRoute.AI_HUB) },
                    onOpenBackupHub = { viewModel.setBackupHubOpen(true) },
                    onLockApp = { viewModel.lockSession() },
                    onOpenLifeToolkit = { viewModel.openLifeToolkit(ToolkitTab.DUMP) },
                    onOpenLifeConstellation = { viewModel.openLifeConstellation() },
                    onOpenPocketWinsJar = { viewModel.openPocketWinsJar() },
                    onOpenThoughtReframe = { viewModel.openThoughtReframe() },
                    onOpenEveningShutdown = { viewModel.openEveningShutdown() },
                    onOpenInsights = { navigateTo(SanctuaryRoute.INSIGHTS) },
                    onOpenQuickAdd = { viewModel.setActionSheetOpen(true) },
                    onOpenGlobalSearch = { viewModel.openGlobalSearch() },
                    onOpenReportProblem = { showReportProblem = true }
                )
            },
            bottomBar = {
                SanctuaryBottomBar(
                    currentRoute = currentRoute,
                    selectedGrowthHub = selectedGrowthHub,
                    onSelectRoute = { route -> navigateTo(route) },
                    onOpenSpeedDial = { viewModel.setActionSheetOpen(true) }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                NavHost(
                    navController = navController,
                    startDestination = SanctuaryRoute.TODAY.route,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 900.dp)
                ) {
                    composable(SanctuaryRoute.TODAY.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "today",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            TodayScreen(
                                viewModel = viewModel,
                                onNavigate = { route -> navigateTo(route) },
                                onNavigateGrowth = { hub -> navigateTo(SanctuaryRoute.GROWTH, hub) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.PLAN.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "systems",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            PlanHubScreen(
                                viewModel = viewModel,
                                onOpenTimeBlocking = { navigateTo(SanctuaryRoute.TIME_BLOCK) },
                                onNavigate = { route -> navigateTo(route) },
                                onNavigateGrowth = { hub -> navigateTo(SanctuaryRoute.GROWTH, hub) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.LEARN.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "body",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            LearnHubScreen(
                                viewModel = viewModel,
                                onNavigate = { route -> navigateTo(route) },
                                onNavigateGrowth = { hub -> navigateTo(SanctuaryRoute.GROWTH, hub) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.VAULT.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "reflect",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            VaultHubScreen(
                                viewModel = viewModel,
                                onNavigate = { route -> navigateTo(route) },
                                onNavigateGrowth = { hub -> navigateTo(SanctuaryRoute.GROWTH, hub) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.YOU.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "insights",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            YouHubScreen(
                                viewModel = viewModel,
                                onNavigate = { route -> navigateTo(route) },
                                onNavigateGrowth = { hub -> navigateTo(SanctuaryRoute.GROWTH, hub) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.REFLECT.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "reflect",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            ReflectScreen(
                                viewModel = viewModel,
                                onNavigate = { route -> navigateTo(route) },
                                onOpenBreathPacer = { viewModel.setBreathPacerOpen(true) },
                                onBack = { handleBack() }
                            )
                        }
                    }
                    composable(SanctuaryRoute.URGE.route) {
                        UrgeSurfingScreen(
                            viewModel = viewModel,
                            onOpenBreathPacer = { viewModel.setBreathPacerOpen(true) },
                            onBack = { handleBack() },
                            onNavigateToBecoming = {
                                viewModel.selectGrowthHub(GrowthHub.STUDIO)
                                navigateTo(SanctuaryRoute.GROWTH)
                            },
                            onNavigateToReflect = {
                                navigateTo(SanctuaryRoute.REFLECT)
                            }
                        )
                    }
                    composable(SanctuaryRoute.TIME_BLOCK.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "timeblocking",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            TimeBlockingScreen(
                                viewModel = viewModel,
                                onNavigate = { route -> navigateTo(route) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.GROWTH.route) {
                        val growthOverrideKey = when (selectedGrowthHub) {
                            GrowthHub.BODY -> "workout"
                            GrowthHub.STUDIO -> "studio"
                            GrowthHub.SYSTEMS -> "growth"
                            else -> "body"
                        }
                        ResolveScreenSanctuaryStyle(
                            screenKey = growthOverrideKey,
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            GrowthScreen(
                                viewModel = viewModel,
                                onNavigate = { route -> navigateTo(route) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.INSIGHTS.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "insights",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            InsightsScreen(
                                viewModel = viewModel,
                                onNavigate = { route -> navigateTo(route) },
                                onBack = { handleBack() }
                            )
                        }
                    }
                    composable(SanctuaryRoute.REMINDERS.route) {
                        RemindersScreen(
                            viewModel = viewModel,
                            onOpenBecomingStudio = { pathwayId ->
                                viewModel.openBecomingPathway(pathwayId)
                                navigateTo(SanctuaryRoute.GROWTH)
                            }
                        )
                    }
                    composable(SanctuaryRoute.SETTINGS.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "settings",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            SettingsScreen(
                                viewModel = viewModel,
                                isDarkMode = isDarkMode,
                                onOpenAlarmHealth = {
                                    viewModel.selectRemindersSubTab("health")
                                    navigateTo(SanctuaryRoute.REMINDERS)
                                },
                                onOpenPlugins = { navigateTo(SanctuaryRoute.PLUGINS) },
                                onNavigate = { route -> navigateTo(route) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.AI_HUB.route) {
                        ResolveScreenSanctuaryStyle(
                            screenKey = "ai_hub",
                            themeSettings = appState.themePersonalization,
                            presetOverride = prefs.stylePreset,
                            isDarkMode = isDarkMode,
                            tier4ThemePack = activeThemePack,
                            tier4FontPack = activeFontPack,
                            tier4FontScale = resolvedFontScale.toFloat(),
                            tier4ReducedMotion = tier4ReducedMotion
                        ) {
                            AiCommandCenterScreen(
                                viewModel = viewModel,
                                originRouteId = lastWorkspaceRouteId,
                                originGrowthHubId = lastWorkspaceGrowthHubId,
                                onOpenStudio = { navigateTo(SanctuaryRoute.PLUGIN_EDITOR) }
                            )
                        }
                    }
                    composable(SanctuaryRoute.PLUGINS.route) {
                        PluginsManagerScreen(
                            viewModel = viewModel,
                            onOpenRunner = { pluginId ->
                                viewModel.openPluginRunner(pluginId)
                                navigateTo(SanctuaryRoute.PLUGIN_DETAIL)
                            },
                            onOpenVisualEditor = { navigateTo(SanctuaryRoute.PLUGIN_EDITOR) }
                        )
                    }
                    composable(SanctuaryRoute.PLUGIN_DETAIL.route) {
                        PluginDetailScreen(
                            viewModel = viewModel,
                            onOpenManager = { navigateTo(SanctuaryRoute.PLUGINS) },
                            onNavigateRoute = { route -> navigateTo(route) }
                        )
                    }
                    composable(SanctuaryRoute.PLUGIN_EDITOR.route) {
                        PluginVisualEditorScreen(
                            viewModel = viewModel,
                            onOpenManager = { navigateTo(SanctuaryRoute.PLUGINS) },
                            onOpenAiHub = { navigateTo(SanctuaryRoute.AI_HUB) }
                        )
                    }
                }

                if (fieldbookOpen) {
                    ResolveScreenSanctuaryStyle(
                        screenKey = "growth",
                        themeSettings = appState.themePersonalization,
                        presetOverride = prefs.stylePreset,
                        isDarkMode = isDarkMode,
                        tier4ThemePack = activeThemePack,
                        tier4FontPack = activeFontPack,
                        tier4FontScale = resolvedFontScale.toFloat(),
                        tier4ReducedMotion = tier4ReducedMotion
                    ) {
                        FieldbookWorkspaceOverlay(
                            viewModel = viewModel,
                            onNavigate = { route ->
                                viewModel.closeFieldbook()
                                navigateTo(route)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 900.dp)
                        )
                    }
                }

                if (englishStudioOpen) {
                    ResolveScreenSanctuaryStyle(
                        screenKey = "growth",
                        themeSettings = appState.themePersonalization,
                        presetOverride = prefs.stylePreset,
                        isDarkMode = isDarkMode,
                        tier4ThemePack = activeThemePack,
                        tier4FontPack = activeFontPack,
                        tier4FontScale = resolvedFontScale.toFloat(),
                        tier4ReducedMotion = tier4ReducedMotion
                    ) {
                        EnglishPracticeStudioWorkspaceOverlay(
                            viewModel = viewModel,
                            onClose = { viewModel.closeEnglishStudio() },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 900.dp)
                        )
                    }
                }

                if (learningEcosystemOpen) {
                    ResolveScreenSanctuaryStyle(
                        screenKey = "growth",
                        themeSettings = appState.themePersonalization,
                        presetOverride = prefs.stylePreset,
                        isDarkMode = isDarkMode,
                        tier4ThemePack = activeThemePack,
                        tier4FontPack = activeFontPack,
                        tier4FontScale = resolvedFontScale.toFloat(),
                        tier4ReducedMotion = tier4ReducedMotion
                    ) {
                        PersonalDevelopmentEcosystemWorkspaceOverlay(
                            viewModel = viewModel,
                            onClose = { viewModel.closeLearningEcosystem() },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 900.dp)
                        )
                    }
                }

                if (moneyPillarOpen) {
                    ResolveScreenSanctuaryStyle(
                        screenKey = "growth",
                        themeSettings = appState.themePersonalization,
                        presetOverride = prefs.stylePreset,
                        isDarkMode = isDarkMode,
                        tier4ThemePack = activeThemePack,
                        tier4FontPack = activeFontPack,
                        tier4FontScale = resolvedFontScale.toFloat(),
                        tier4ReducedMotion = tier4ReducedMotion
                    ) {
                        MoneyPillarWorkspaceOverlay(
                            viewModel = viewModel,
                            onClose = { viewModel.closeMoneyPillar() },
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 900.dp)
                        )
                    }
                }

                val effectiveToastMessage = activeRippleToast?.message ?: toastMessage
                FloatingToastBanner(
                    message = effectiveToastMessage,
                    canUndo = activeRippleToast?.canUndo == true,
                    onUndo = {
                        activeRippleToast?.rippleId?.let { rId ->
                            viewModel.undoEcosystemRipple(rId)
                        }
                    },
                    onDismiss = {
                        viewModel.dismissActiveRippleToast()
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                )
            }
        }

        if (showGlobalSearch) {
            ResolveScreenSanctuaryStyle(
                screenKey = "today",
                themeSettings = appState.themePersonalization,
                presetOverride = prefs.stylePreset,
                isDarkMode = isDarkMode,
                tier4ThemePack = activeThemePack,
                tier4FontPack = activeFontPack,
                tier4FontScale = resolvedFontScale.toFloat(),
                tier4ReducedMotion = tier4ReducedMotion
            ) {
                GlobalSearchOverlay(
                    viewModel = viewModel,
                    onDismiss = { viewModel.closeGlobalSearch() },
                    onExecuteAction = { actionKind, targetId, secondaryId ->
                        if (actionKind == GlobalSearchActionKind.OPEN_VAULT_RESOURCES &&
                            !targetId.isNullOrBlank() &&
                            secondaryId == "curated_resource"
                        ) {
                            viewModel.openCuratedResourceDetail(targetId)
                            return@GlobalSearchOverlay
                        }
                        if (actionKind == GlobalSearchActionKind.OPEN_VAULT_RESOURCES &&
                            !targetId.isNullOrBlank() &&
                            secondaryId == "research_pack"
                        ) {
                            viewModel.openResearchPackDetail(targetId)
                            return@GlobalSearchOverlay
                        }
                        viewModel.closeGlobalSearch()
                        when (actionKind) {
                            GlobalSearchActionKind.OPEN_PLAN_TASKS,
                            GlobalSearchActionKind.OPEN_PLAN_GOALS -> navigateTo(SanctuaryRoute.PLAN)
                            GlobalSearchActionKind.OPEN_TIME_BLOCK -> navigateTo(SanctuaryRoute.TIME_BLOCK)
                            GlobalSearchActionKind.OPEN_PLAN_INITIATIVES -> navigateTo(SanctuaryRoute.GROWTH, GrowthHub.ROADMAP)
                            GlobalSearchActionKind.OPEN_SYSTEMS -> navigateTo(SanctuaryRoute.GROWTH, GrowthHub.SYSTEMS)
                            GlobalSearchActionKind.OPEN_MINDMAP -> navigateTo(SanctuaryRoute.GROWTH, GrowthHub.MINDMAP)
                            GlobalSearchActionKind.OPEN_PD_DOMAIN -> viewModel.openLearningEcosystem(
                                mode = "path",
                                domainId = targetId
                            )
                            GlobalSearchActionKind.OPEN_PD_LESSON -> viewModel.openLearningEcosystem(
                                mode = "lesson",
                                domainId = secondaryId,
                                lessonId = targetId
                            )
                            GlobalSearchActionKind.OPEN_PD_SCENARIO -> viewModel.openLearningEcosystem(
                                mode = "scenarios",
                                domainId = secondaryId,
                                scenarioId = targetId
                            )
                            GlobalSearchActionKind.OPEN_ENGLISH_LESSON -> viewModel.openEnglishStudio(
                                mode = "lesson",
                                lessonId = targetId
                            )
                            GlobalSearchActionKind.OPEN_WHOLE_LIFE_DOMAIN -> {
                                targetId?.let { viewModel.selectWholeLifeDomain(it) }
                                navigateTo(SanctuaryRoute.GROWTH, GrowthHub.DOMAINS)
                            }
                            GlobalSearchActionKind.OPEN_MONEY_TAB -> viewModel.openMoneyPillar(
                                tab = targetId ?: "overview"
                            )
                            GlobalSearchActionKind.OPEN_MONEY_LESSON -> {
                                if (!secondaryId.isNullOrBlank()) {
                                    viewModel.selectMoneyTrackAndLesson(secondaryId, targetId)
                                }
                                viewModel.openMoneyPillar(tab = "learn")
                            }
                            GlobalSearchActionKind.OPEN_MONEY_VENTURE -> {
                                targetId?.let { viewModel.selectMoneyVenture(it) }
                                viewModel.openMoneyPillar(tab = "ventures")
                            }
                            GlobalSearchActionKind.OPEN_FIELDBOOK -> viewModel.openFieldbook(targetId)
                            GlobalSearchActionKind.OPEN_THINGS_LEARNED -> navigateTo(SanctuaryRoute.GROWTH, GrowthHub.THINGS_LEARNED)
                            GlobalSearchActionKind.OPEN_LIFE_ATLAS -> navigateTo(SanctuaryRoute.GROWTH, GrowthHub.LIFE_ATLAS)
                            GlobalSearchActionKind.OPEN_LIBRARY -> navigateTo(SanctuaryRoute.GROWTH, GrowthHub.LIBRARY)
                            GlobalSearchActionKind.OPEN_CLX_PACKAGE -> {
                                targetId?.let { viewModel.selectClxPackage(it) }
                                navigateTo(SanctuaryRoute.GROWTH, GrowthHub.LIBRARY)
                            }
                            GlobalSearchActionKind.OPEN_EXPLORATION -> navigateTo(SanctuaryRoute.GROWTH, GrowthHub.EXPLORATION)
                            GlobalSearchActionKind.OPEN_REFLECT -> navigateTo(SanctuaryRoute.REFLECT)
                            GlobalSearchActionKind.QUICK_ADD_TASK -> viewModel.setQuickAddOpen(true)
                            GlobalSearchActionKind.OPEN_RESOURCE_CAPTURE -> viewModel.openResourceCapture()
                            GlobalSearchActionKind.OPEN_VAULT_RESOURCES -> navigateTo(SanctuaryRoute.VAULT)
                        }
                    }
                )
            }
        }

        if (showActionSheet) {
            val quickPlugins = pluginV2Registry.filter {
                it.enabled && (PluginPlacementOption.QUICK_ACTION.id in it.activePlacements || PluginPlacementOption.NAV_PIN.id in it.activePlacements)
            }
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
                onOpenCopilot = { navigateTo(SanctuaryRoute.AI_HUB) },
                onOpenBackupHub = { viewModel.setBackupHubOpen(true) },
                onOpenRewardStore = { viewModel.setRewardStoreOpen(true) },
                onOpenFieldbook = { viewModel.openFieldbook() },
                onOpenLifeToolkit = { viewModel.openLifeToolkit(ToolkitTab.DUMP) },
                onOpenResourceCapture = { viewModel.openResourceCapture() },
                quickActionPlugins = quickPlugins,
                onOpenPluginWorkspace = { pluginId ->
                    viewModel.openPluginWorkspaceV2(pluginId)
                    navigateTo(SanctuaryRoute.PLUGIN_DETAIL)
                }
            )
        }

        if (showResourceCapture) {
            ResolveScreenSanctuaryStyle(
                screenKey = "library",
                themeSettings = appState.themePersonalization,
                presetOverride = prefs.stylePreset,
                isDarkMode = isDarkMode,
                tier4ThemePack = activeThemePack,
                tier4FontPack = activeFontPack,
                tier4FontScale = resolvedFontScale.toFloat(),
                tier4ReducedMotion = tier4ReducedMotion
            ) {
                UniversalResourceCaptureDialog(
                    viewModel = viewModel,
                    onDismiss = { viewModel.dismissResourceCapture() },
                    onCommitDoneNavigateToResources = { navigateTo(SanctuaryRoute.VAULT) }
                )
            }
        }

        val activeCuratedResource = selectedCuratedResourceId?.let { id ->
            appState.curatedLibrary?.resources?.firstOrNull { it.id == id }
        }
        if (activeCuratedResource != null) {
            ResolveScreenSanctuaryStyle(
                screenKey = "library",
                themeSettings = appState.themePersonalization,
                presetOverride = prefs.stylePreset,
                isDarkMode = isDarkMode,
                tier4ThemePack = activeThemePack,
                tier4FontPack = activeFontPack,
                tier4FontScale = resolvedFontScale.toFloat(),
                tier4ReducedMotion = tier4ReducedMotion
            ) {
                CuratedResourceDetailDialog(
                    resource = activeCuratedResource,
                    viewModel = viewModel,
                    onDismiss = { viewModel.dismissCuratedResourceDetail() }
                )
            }
        }

        val activeResearchPack = selectedResearchPackId?.let { id ->
            appState.curatedLibrary?.researchPacks?.firstOrNull { it.id == id }
        }
        if (activeResearchPack != null) {
            ResolveScreenSanctuaryStyle(
                screenKey = "library",
                themeSettings = appState.themePersonalization,
                presetOverride = prefs.stylePreset,
                isDarkMode = isDarkMode,
                tier4ThemePack = activeThemePack,
                tier4FontPack = activeFontPack,
                tier4FontScale = resolvedFontScale.toFloat(),
                tier4ReducedMotion = tier4ReducedMotion
            ) {
                ResearchPackDetailDialog(
                    pack = activeResearchPack,
                    viewModel = viewModel,
                    onDismiss = { viewModel.dismissResearchPackDetail() }
                )
            }
        }

        if (showRewardStore) {
            RewardStoreModal(
                viewModel = viewModel,
                onDismiss = { viewModel.setRewardStoreOpen(false) }
            )
        }

        if (showReportProblem) {
            ReportProblemDialog(
                activeRoute = currentRoute.route,
                subArea = if (currentRoute == SanctuaryRoute.GROWTH) selectedGrowthHub.id else "",
                onDismiss = { showReportProblem = false },
                onSavedMessage = { msg -> viewModel.showToast(msg) }
            )
        }

        if (showLifeToolkit) {
            LifeToolkitModal(
                initialTabId = lifeToolkitInitialTab,
                onDismiss = { viewModel.closeLifeToolkit() },
                onCaptureBrainDump = { rawText, autoSlot, onComplete ->
                    viewModel.captureBrainDumpToTimeBlocks(
                        rawText = rawText,
                        autoSlot = autoSlot,
                        onComplete = {
                            onComplete()
                            navigateTo(SanctuaryRoute.TIME_BLOCK)
                        }
                    )
                },
                onPromoteMatrixItem = { item ->
                    viewModel.promoteMatrixItemToTimeBlock(item)
                },
                onSaveDecisionToReflect = { question, optA, optB, result ->
                    viewModel.saveDecisionToReflect(question, optA, optB, result)
                },
                onResetCompleteToast = {
                    viewModel.completeBreathPacerSession()
                },
                onSaveCompassionToReflect = { draft ->
                    viewModel.saveCompassionToReflect(draft)
                },
                onCopyBoundaryToast = { msg ->
                    viewModel.showToast(msg)
                }
            )
        }

        if (showPocketWinsJar) {
            PocketWinsDialog(
                appState = appState,
                onDismiss = { viewModel.closePocketWinsJar() },
                onLogKindnessNote = { text, target ->
                    viewModel.savePocketKindnessNote(text, target)
                }
            )
        }

        if (showLifeConstellation) {
            LivingConstellationDialog(
                appState = appState,
                onDismiss = { viewModel.closeLifeConstellation() },
                onCheckInPerson = { personId ->
                    viewModel.checkInRelationshipContact(personId)
                },
                onToggleHabit = { habitId ->
                    viewModel.toggleHabit(habitId)
                },
                onOpenReflect = { navigateTo(SanctuaryRoute.REFLECT) },
                onOpenGrowthSystems = { navigateTo(SanctuaryRoute.GROWTH, GrowthHub.SYSTEMS) },
                onOpenPocketWins = {
                    viewModel.closeLifeConstellation()
                    viewModel.openPocketWinsJar()
                }
            )
        }

        if (showThoughtReframe) {
            ThoughtReframeDialog(
                onDismiss = { viewModel.closeThoughtReframe() },
                onSaveReframe = { draft ->
                    viewModel.saveThoughtReframeToReflect(draft)
                }
            )
        }

        if (showEveningShutdown) {
            EveningShutdownDialog(
                appState = appState,
                onDismiss = { viewModel.closeEveningShutdown() },
                onCarryBlockToTomorrow = { blockId ->
                    viewModel.carryBlockToTomorrow(blockId)
                },
                onSealEveningShutdown = { gratitudes, carried, released, note ->
                    viewModel.saveEveningShutdownToReflect(gratitudes, carried, released, note)
                }
            )
        }

        val warmContact = activeWarmContactId?.let { id ->
            appState.relationshipContacts.firstOrNull { it.id == id }
        }
        if (warmContact != null) {
            WarmConnectionSheetDialog(
                contact = warmContact,
                onDismiss = { viewModel.closeWarmConnectionSheet() },
                onCopiedMessage = { msg -> viewModel.showToast(msg) },
                onLogCheckIn = { contactId, channel, note ->
                    viewModel.checkInRelationshipContact(contactId, channel, note)
                }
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
                onCompletedCycle = { viewModel.completeBreathPacerSession() }
            )
        }

        if (showFocusSession) {
            val linkedBlock = focusLinkedBlockId?.let { id ->
                appState.timeBlocks.orEmpty().firstOrNull { it.id == id }
            }
            val linkedTitle = linkedBlock?.title ?: "Deep Focus Sprint"
            val tbSettings = appState.timeBlockingSettings
            FocusSessionModal(
                initialTitle = linkedTitle,
                linkedBlockId = focusLinkedBlockId,
                onDismiss = { viewModel.closeFocusSession() },
                onFinishFocus = { blockId, mins, title, targetMins, outcome ->
                    viewModel.completeFocusSession(blockId, mins, title, targetMins, outcome)
                },
                activeTimer = appState.activeTimeBlockTimer,
                shortRestDefaultMinutes = tbSettings?.shortRestMinutes ?: 5,
                longRestDefaultMinutes = tbSettings?.longRestMinutes ?: 15,
                onStartPersisted = { blockId, title, targetMins ->
                    viewModel.startPersistedTimer(blockId = blockId, title = title, targetMinutes = targetMins)
                },
                onPausePersisted = { viewModel.pausePersistedTimer() },
                onResumePersisted = { viewModel.resumePersistedTimer() },
                onStartRestPersisted = { restKind, restMins -> viewModel.startPersistedTimerRest(restKind, restMins) },
                onResumeWorkFromRest = { viewModel.resumeWorkFromRest() },
                onExtendPersisted = { extraMins -> viewModel.extendPersistedTimer(extraMins) },
                onSwitchSmallerPersisted = { smallerMins, smallerTitle -> viewModel.switchTimerToSmallerVersion(smallerMins, smallerTitle) },
                onLogInterruptionPersisted = { reason, pause -> viewModel.logTimerInterruption(reason, pause) },
                onFinishPersisted = { outcome, notes -> viewModel.finishPersistedTimer(outcome, notes) },
                onCancelPersisted = { viewModel.cancelPersistedTimer() },
                onOpenFieldbookGuide = if (linkedBlock?.linkedEntityType == "fieldbook" && !linkedBlock.linkedEntityId.isNullOrBlank()) {
                    {
                        viewModel.closeFocusSession()
                        viewModel.startFieldbookStepMode(linkedBlock.linkedEntityId, linkedBlock.id)
                    }
                } else null
            )
        }

        if (showCopilot) {
            val briefing = viewModel.formatCopilotBriefing()
            val cloudSession by viewModel.cloudAiSession.collectAsState()
            val cloudCatalog by viewModel.cloudCatalog.collectAsState()
            val cloudLoading by viewModel.cloudCatalogLoading.collectAsState()
            val manualSession by viewModel.manualAiSession.collectAsState()
            val manualParseErrors by viewModel.manualAiLastParseErrors.collectAsState()
            val manualRepairPrompt by viewModel.manualAiRepairPrompt.collectAsState()
            val preparedBrief = viewModel.buildCurrentManualAiBrief()
            OfflineCopilotDialog(
                appState = appState,
                briefing = briefing,
                cloudSession = cloudSession,
                cloudCatalog = cloudCatalog,
                cloudLoadingCatalog = cloudLoading,
                onSetCloudGatewayUrl = viewModel::setCloudGatewayUrl,
                onRefreshCloudProviders = viewModel::refreshCloudProviders,
                onSwitchCloudTarget = viewModel::switchCloudTarget,
                onUpdateCloudContextPolicy = viewModel::updateCloudContextPolicy,
                onToggleCloudSectionExclusion = viewModel::toggleCloudSectionExclusion,
                onAddCloudRedaction = viewModel::addCloudCustomRedaction,
                onRemoveCloudRedaction = viewModel::removeCloudCustomRedaction,
                onUpdateCloudDraftPrompt = viewModel::updateCloudDraftPrompt,
                onSendCloudPrompt = viewModel::sendCloudPrompt,
                onCancelCloudRequest = viewModel::cancelInFlightCloudRequest,
                onApproveCloudProposal = viewModel::approveCloudToolProposal,
                onRejectCloudProposal = viewModel::rejectCloudToolProposal,
                onUndoLastCloudGoalChange = viewModel::undoLastCloudGoalChange,
                onResetCloudThread = viewModel::resetCloudChatThread,
                onAddCustomPlatform = viewModel::addCustomCloudPlatform,
                onRemoveCustomPlatform = viewModel::removeCustomCloudPlatform,
                onAddCustomModel = viewModel::addCustomCloudModel,
                onRemoveCustomModel = viewModel::removeCustomCloudModel,
                manualAiSession = manualSession,
                preparedManualBrief = preparedBrief,
                manualAiParseErrors = manualParseErrors,
                manualAiRepairPrompt = manualRepairPrompt,
                onSelectManualAiIntent = viewModel::setManualAiIntent,
                onUpdateManualAiGoalDraft = viewModel::updateManualAiGoalDraft,
                onUpdateManualAiContextSelection = viewModel::updateManualAiContextSelection,
                onToggleManualAiJournalEntry = viewModel::toggleManualAiJournalEntrySelection,
                onAddManualAiRedaction = viewModel::addManualAiRedactionTerm,
                onRemoveManualAiRedaction = viewModel::removeManualAiRedactionTerm,
                onAddManualAiShortcut = viewModel::addManualAiShortcut,
                onRecordManualAiHandoff = viewModel::recordManualAiBriefHandoff,
                onUpdateManualAiRawReply = viewModel::updateManualAiRawReply,
                onValidateManualAiReply = viewModel::validateAndStageManualAiReply,
                onApproveManualAiProposal = viewModel::approveManualAiProposal,
                onRejectManualAiProposal = viewModel::rejectManualAiProposal,
                onToggleManualAiLowRiskPreApproval = viewModel::toggleManualAiLowRiskPreApproval,
                onUndoManualAiHistoryEntry = viewModel::undoManualAiHistoryEntry,
                onShowManualAiToast = viewModel::showToast,
                onOpenFullAiHub = {
                    viewModel.setCopilotOpen(false)
                    navigateTo(SanctuaryRoute.AI_HUB)
                },
                onDismiss = { viewModel.setCopilotOpen(false) },
                onSendPrompt = { prompt -> viewModel.appendCopilotChat(prompt) },
                onTriggerBriefingAction = { rec ->
                    when (CopilotRoutingEngine.resolveBriefingDestination(rec).target) {
                        CopilotBriefingTarget.BREATH_PACER -> viewModel.setBreathPacerOpen(true)
                        CopilotBriefingTarget.TODAY -> navigateTo(SanctuaryRoute.TODAY)
                        CopilotBriefingTarget.GROWTH_RECALL -> navigateTo(SanctuaryRoute.GROWTH, GrowthHub.RECALL)
                        CopilotBriefingTarget.TIME_BLOCK -> navigateTo(SanctuaryRoute.TIME_BLOCK)
                        CopilotBriefingTarget.REFLECT -> navigateTo(SanctuaryRoute.REFLECT)
                    }
                }
            )
        }

        if (showEcosystemFeed) {
            EcosystemFeedModal(
                feed = appState.ecosystemFeed.orEmpty(),
                onDismiss = { viewModel.setEcosystemFeedOpen(false) },
                onUndoRipple = { rippleId -> viewModel.undoEcosystemRipple(rippleId) },
                onNavigateToHub = { hubName ->
                    viewModel.setEcosystemFeedOpen(false)
                    when (hubName.lowercase()) {
                        "workout", "body" -> {
                            viewModel.selectGrowthHub(GrowthHub.BODY)
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.BODY)
                        }
                        "reading", "library", "study" -> {
                            viewModel.selectGrowthHub(GrowthHub.LIBRARY)
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.LIBRARY)
                        }
                        "roadmap" -> {
                            viewModel.selectGrowthHub(GrowthHub.ROADMAP)
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.ROADMAP)
                        }
                        "system", "systems" -> {
                            viewModel.selectGrowthHub(GrowthHub.SYSTEMS)
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.SYSTEMS)
                        }
                        "recall" -> {
                            viewModel.selectGrowthHub(GrowthHub.RECALL)
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.RECALL)
                        }
                        "compounding" -> {
                            viewModel.selectGrowthHub(GrowthHub.COMPOUNDING)
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.COMPOUNDING)
                        }
                        "targets", "lab", "progression" -> {
                            viewModel.openProgressionLabTab("targets")
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.LAB)
                        }
                        "wellbeing", "digital" -> {
                            viewModel.openProgressionLabTab("digital")
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.LAB)
                        }
                        "impact", "relationship", "relationships" -> {
                            viewModel.openProgressionLabTab("impact")
                            navigateTo(SanctuaryRoute.GROWTH, GrowthHub.LAB)
                        }
                        "focus", "time_block", "time_blocking", "timeblocking" -> {
                            navigateTo(SanctuaryRoute.TIME_BLOCK)
                        }
                        "habit", "habits", "today" -> {
                            navigateTo(SanctuaryRoute.TODAY)
                        }
                        "breath", "urge" -> {
                            viewModel.setBreathPacerOpen(true)
                        }
                        "reflect" -> {
                            navigateTo(SanctuaryRoute.REFLECT)
                        }
                        "insights" -> {
                            navigateTo(SanctuaryRoute.INSIGHTS)
                        }
                        else -> {
                            val hub = GrowthHub.entries.firstOrNull {
                                it.name.equals(hubName, ignoreCase = true) || it.id.equals(hubName, ignoreCase = true)
                            }
                            if (hub != null) {
                                viewModel.selectGrowthHub(hub)
                                navigateTo(SanctuaryRoute.GROWTH, hub)
                            } else {
                                navigateTo(SanctuaryRoute.TODAY)
                            }
                        }
                    }
                }
            )
        }

        if (showBackupHub) {
            val preview by viewModel.pendingImportPreview.collectAsState()
            val preImportRestoreMs by viewModel.preImportRestorePointMs.collectAsState()
            val style = LocalSanctuaryStyle.current
            Dialog(onDismissRequest = {
                hubPassphrase = ""
                viewModel.setBackupHubOpen(false)
            }) {
                Surface(
                    shape = RoundedCornerShape(style.cardCorner),
                    color = style.surfaceRaised,
                    border = BorderStroke(1.dp, style.lineStrong),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 640.dp)
                        .imePadding()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("SAF Backup & Restore", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = style.text)
                            Text(
                                "Export encrypted .scb ZIP archives (AES-256-GCM + 600k PBKDF2) or portable JSON (v20–v25).",
                                style = MaterialTheme.typography.bodySmall,
                                color = style.text2
                            )
                        }
                        HorizontalDivider(color = style.line)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = hubPassphrase,
                                onValueChange = { hubPassphrase = it },
                                label = { Text("Passphrase (min 6 chars for .scb)") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnPrimaryButton(
                                    onClick = {
                                        runCatching {
                                            createEncryptedBackupLauncher.launch("cairn-backup-${DateTimeUtils.todayStr()}.scb")
                                        }.onFailure {
                                            viewModel.showToast("No file saver app available on this device.")
                                        }
                                    },
                                    enabled = hubPassphrase.length >= 6,
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Export .scb") }
                                CairnSecondaryButton(
                                    onClick = {
                                        runCatching {
                                            openEncryptedBackupLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                                        }.onFailure {
                                            viewModel.showToast("No file picker app available on this device.")
                                        }
                                    },
                                    enabled = hubPassphrase.isNotEmpty(),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Import .scb") }
                            }
                            HorizontalDivider(color = style.line)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                CairnSecondaryButton(
                                    onClick = {
                                        createBackupLauncher.launch("cairn-backup-${DateTimeUtils.todayStr()}.json")
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Export JSON") }
                                CairnSecondaryButton(
                                    onClick = {
                                        openBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Import JSON") }
                            }
                            if (preImportRestoreMs != null) {
                                CairnSecondaryButton(
                                    onClick = { viewModel.restoreLastPreImportSnapshot() },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) { Text("Restore Pre-Import Snapshot") }
                            }
                            preview?.let { p ->
                                Surface(
                                    shape = RoundedCornerShape(style.controlCorner),
                                    color = style.surfaceSunken,
                                    border = BorderStroke(1.dp, style.line),
                                    tonalElevation = 0.dp
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (!p.valid) {
                                            Text(
                                                "Import blocked — your existing workspace is unchanged (${p.error}). Choose another backup file or export a clean copy.",
                                                color = style.danger,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        } else {
                                            val checksumFailed = p.checksumVerified == false
                                            val checksumOk = p.checksumVerified == true
                                            val statusLabel = when {
                                                checksumFailed -> "Import blocked — your existing data is unchanged (checksum mismatch on ${p.sourceFormat}). Re-export a clean backup or check the file."
                                                checksumOk -> "Verified: ${p.sourceFormat}"
                                                else -> "Unverified (no checksum): ${p.sourceFormat}"
                                            }
                                            val statusColor = when {
                                                checksumFailed -> style.danger
                                                checksumOk -> style.ok
                                                else -> style.warn
                                            }
                                            Text(statusLabel, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = statusColor)
                                            p.inventoryDiff.take(4).forEach { diff ->
                                                Text("${diff.label}: ${diff.current} -> ${diff.incoming}", style = MaterialTheme.typography.labelSmall, color = style.text2)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                CairnPrimaryButton(
                                                    onClick = { viewModel.commitPendingImport() },
                                                    enabled = !checksumFailed,
                                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                                ) { Text("Commit") }
                                                CairnSecondaryButton(onClick = { viewModel.dismissPendingImport() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Cancel") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = style.line)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        ) {
                            CairnSecondaryButton(
                                onClick = {
                                    hubPassphrase = ""
                                    viewModel.setBackupHubOpen(false)
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Text("Close")
                            }
                        }
                    }
                }
            }
        }

        val activeCrash = crashReport
        if (activeCrash != null && activeCrash.hasCrash) {
            val crashClipboard = LocalClipboardManager.current
            val formattedCrash = LocalCrashReporter.formatCrashSummary(activeCrash)
            val style = LocalSanctuaryStyle.current
            Dialog(onDismissRequest = { viewModel.dismissCrashReport() }) {
                Surface(
                    shape = RoundedCornerShape(style.cardCorner),
                    color = style.surfaceRaised,
                    border = BorderStroke(1.dp, style.danger),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Crash Recovery Report",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.danger,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "Last run stopped unexpectedly${activeCrash.activeScreenTourRoute?.let { " on screen '$it'" } ?: ""}. Copy this log to share.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Surface(
                            shape = RoundedCornerShape(style.controlCorner),
                            color = style.surfaceSunken,
                            border = BorderStroke(1.dp, style.line),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = formattedCrash,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = style.text
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnSecondaryButton(
                                onClick = {
                                    crashClipboard.setText(AnnotatedString(formattedCrash))
                                    viewModel.showToast("Crash log copied")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Copy Crash Log")
                            }
                            CairnPrimaryButton(
                                onClick = { viewModel.dismissCrashReport() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }

        val activeLoadError = stateLoadError
        if (!activeLoadError.isNullOrBlank() && !showBackupHub) {
            val style = LocalSanctuaryStyle.current
            Dialog(onDismissRequest = {}) {
                Surface(
                    shape = RoundedCornerShape(style.cardCorner),
                    color = style.surfaceRaised,
                    border = BorderStroke(1.dp, style.danger),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Encrypted Vault Attention Needed",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = style.danger,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = activeLoadError,
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text2
                        )
                        Text(
                            text = "Your stored encrypted vault was kept untouched. Tap Open Backups to restore from a .scb or .json backup, or tap Retry Restore if device credentials were locked.",
                            style = MaterialTheme.typography.bodySmall,
                            color = style.text
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            CairnSecondaryButton(
                                onClick = { viewModel.setBackupHubOpen(true) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Open Backups") }
                            CairnPrimaryButton(
                                onClick = { viewModel.retryLoadState() },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Retry Restore") }
                        }
                    }
                }
            }
        }
    }
}

