package com.selfcarehero.nativeapp.ui

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.plugins.studio.StudioBlueprintEngine
import com.selfcarehero.nativeapp.plugins.studio.StudioEditorState
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.AlarmHealthReport
import com.selfcarehero.nativeapp.alarms.AlarmPermissionSnapshot
import com.selfcarehero.nativeapp.alarms.AlarmWatchdogWorker
import com.selfcarehero.nativeapp.alarms.DeviceSelfTestRunner
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.data.AlarmEventEntity
import com.selfcarehero.nativeapp.data.AlarmReminderEntity
import com.selfcarehero.nativeapp.data.CompanionStoreLoadResult
import com.selfcarehero.nativeapp.data.FrictionLogEntity
import com.selfcarehero.nativeapp.data.GuardedReplaceResult
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.UserPreferencesSnapshot
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.data.VaultSafeguardStatus
import com.selfcarehero.nativeapp.domain.AdaptiveReminderChannels
import com.selfcarehero.nativeapp.domain.AdaptiveReminderEngine
import com.selfcarehero.nativeapp.domain.AdaptiveReminderItem
import com.selfcarehero.nativeapp.domain.AgentHostEffect
import com.selfcarehero.nativeapp.domain.AiAgentVaultStore
import com.selfcarehero.nativeapp.domain.AiChatMessage
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.AntiGoalItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BackupSnapshot
import com.selfcarehero.nativeapp.domain.BackupValidationResult
import com.selfcarehero.nativeapp.domain.BreathSessionEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CaptureInboxEngine
import com.selfcarehero.nativeapp.domain.CaptureInboxMutation
import com.selfcarehero.nativeapp.domain.CloudAiHubSessionState
import com.selfcarehero.nativeapp.domain.CloudProvidersCatalog
import com.selfcarehero.nativeapp.domain.CommitImportResult
import com.selfcarehero.nativeapp.domain.CompanionStateBackupBridge
import com.selfcarehero.nativeapp.domain.CompanionStorageContract
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.ImportStagePreview
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.GoodDeedEntry
import com.selfcarehero.nativeapp.domain.FeynmanDeckTopic
import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanPromptModeId
import com.selfcarehero.nativeapp.domain.FeynmanReviewChoice
import com.selfcarehero.nativeapp.domain.FrictionLogEntry
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.GamificationAndRewardEngine
import com.selfcarehero.nativeapp.domain.JournalCompanionStoreSnapshot
import com.selfcarehero.nativeapp.domain.JournalDraftSnapshot
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import com.selfcarehero.nativeapp.domain.JournalHubRecord
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.PrivacyRedactedHomeSummary
import com.selfcarehero.nativeapp.domain.VideoPlaybackProgress
import com.selfcarehero.nativeapp.domain.VideoProgressStoreSnapshot
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.MindMapUndoSnapshot
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.QuickAddGoalParams
import com.selfcarehero.nativeapp.domain.QuickAddTaskParams
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RecallAttempt
import com.selfcarehero.nativeapp.domain.RecallCaptureCategoryId
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.ReviewPeriodSummary
import com.selfcarehero.nativeapp.domain.RewardActionKind
import com.selfcarehero.nativeapp.domain.RoutineFlow
import com.selfcarehero.nativeapp.domain.SM2ReviewInput
import android.provider.Settings
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.ChecklistStatus
import com.selfcarehero.nativeapp.domain.CrashReportSnapshot
import com.selfcarehero.nativeapp.domain.FeatureTestRegistryEngine
import com.selfcarehero.nativeapp.domain.GuidedAnswer
import com.selfcarehero.nativeapp.domain.LocalCrashReporter
import com.selfcarehero.nativeapp.domain.PersistedSelfTestState
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScreenTourEntry
import com.selfcarehero.nativeapp.domain.ScreenThemeOverride
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SelfTestEngine
import com.selfcarehero.nativeapp.domain.SelfTestInspectorSnapshot
import com.selfcarehero.nativeapp.domain.SelfTestStatus
import com.selfcarehero.nativeapp.domain.SharedTag
import com.selfcarehero.nativeapp.domain.SpacedRepetitionEngine
import com.selfcarehero.nativeapp.domain.ThemePersonalizationSettings
import com.selfcarehero.nativeapp.domain.TimeBlockLifecycleEngine
import com.selfcarehero.nativeapp.domain.TimeBlockTimerEngine
import com.selfcarehero.nativeapp.domain.QuickCreateBlockInput
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.UrgeItem
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import com.selfcarehero.nativeapp.plugins.AiDraftValidationPreview
import com.selfcarehero.nativeapp.plugins.BuilderCompatibilityReport
import com.selfcarehero.nativeapp.plugins.DraftHistoryCheckpoint
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.EditorDraftDocument
import com.selfcarehero.nativeapp.plugins.EditorRecoverySnapshot
import com.selfcarehero.nativeapp.plugins.ExportContextPreview
import com.selfcarehero.nativeapp.plugins.DiscoveredAppearanceCatalog
import com.selfcarehero.nativeapp.plugins.FederatedPluginSearchHit
import com.selfcarehero.nativeapp.plugins.HostAppearanceSelection
import com.selfcarehero.nativeapp.plugins.HostCommandBroker
import com.selfcarehero.nativeapp.plugins.HostCommandProposal
import com.selfcarehero.nativeapp.plugins.HostCompatibilityProfile
import com.selfcarehero.nativeapp.plugins.HostSlotContributionItem
import com.selfcarehero.nativeapp.plugins.InstalledPluginRecord
import com.selfcarehero.nativeapp.plugins.IsolatedPluginStore
import com.selfcarehero.nativeapp.plugins.OrphanedPluginDataSummary
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginEditorSession
import com.selfcarehero.nativeapp.plugins.PluginFontPack
import com.selfcarehero.nativeapp.plugins.PluginHostContributionsEngine
import com.selfcarehero.nativeapp.plugins.PluginInstanceState
import com.selfcarehero.nativeapp.plugins.PluginPackageBundle
import com.selfcarehero.nativeapp.plugins.PluginPlatformJson
import com.selfcarehero.nativeapp.plugins.PluginRenderResult
import com.selfcarehero.nativeapp.plugins.PluginSimulationReport
import com.selfcarehero.nativeapp.plugins.PluginSlotRenderer
import com.selfcarehero.nativeapp.plugins.PluginSlotUiState
import com.selfcarehero.nativeapp.plugins.PluginThemePack
import com.selfcarehero.nativeapp.plugins.PluginValidationReport
import com.selfcarehero.nativeapp.plugins.PluginVisualBuilderEngine
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.PreExportGateReport
import com.selfcarehero.nativeapp.plugins.RelinkValidationReport
import com.selfcarehero.nativeapp.plugins.ResolvedMotionRuntime
import com.selfcarehero.nativeapp.plugins.StagedDataImportPreview
import com.selfcarehero.nativeapp.plugins.ThemePackAuditReport
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffSessionState
import com.selfcarehero.nativeapp.plugins.InstalledPluginWorkspaceV2
import com.selfcarehero.nativeapp.plugins.PendingPluginCairnAction
import com.selfcarehero.nativeapp.plugins.PluginPermissionDiff
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceOrphanedData
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceRuntimeState
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Package
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceValidationReport
import com.selfcarehero.nativeapp.plugins.TimeBlockSummaryProjection
import com.selfcarehero.nativeapp.plugins.TodaySummaryProjection
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.math.min

enum class SanctuaryRoute(val route: String, val label: String) {
    TODAY("today", "Today"),
    PLAN("plan", "Plan"),
    TIME_BLOCK("timeblocking", "Time Blocking"),
    LEARN("learn", "Learn"),
    VAULT("vault", "Vault"),
    YOU("you", "You"),
    GROWTH("growth", "Growth"),
    INSIGHTS("insights", "Insights"),
    REFLECT("reflect", "Reflect"),
    URGE("urge", "Urge Surfing"),
    SETTINGS("settings", "Settings"),
    REMINDERS("reminders", "Alarms & Reminders"),
    PLUGINS("plugins", "Plugins"),
    PLUGIN_EDITOR("plugin_editor", "Visual Builder"),
    PLUGIN_DETAIL("plugin_detail", "Plugin Runner")
}

enum class GrowthHub(val id: String, val label: String, val emoji: String) {
    DOMAINS("domains", "Domains", "🌐"),
    SYSTEMS("systems", "Life Systems", "🧭"),
    THINGS_LEARNED("things_learned", "Things I Learned", "💎"),
    ROADMAP("roadmap", "Roadmap", "🗺️"),
    MINDMAP("mindmap", "Mind Map", "🌿"),
    BODY("body", "Calisthenics", "💪"),
    STUDIO("studio", "Transformation", "✨"),
    LAB("lab", "Progression Lab", "🎯"),
    RECALL("recall", "Feynman Recall", "🧠"),
    LIBRARY("library", "Library", "📚"),
    EXPLORATION("exploration", "Explorations", "💡"),
    COMPOUNDING("compounding", "Compounding", "📈"),
    VIRTUES("virtues", "Franklin Virtues", "⚖️"),
    LIFE_ATLAS("life_atlas", "Life Atlas", "🗂️")
}

class SanctuaryViewModel(
    application: Application,
    internal val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    val repository = SanctuaryRepository(application)
    val scheduler = NativeAlarmScheduler(application)
    val safManager = BackupSafManager(application)
    val selfTestRunner = DeviceSelfTestRunner(application)

    val vaultLoadState: StateFlow<VaultLoadState> = repository.vaultLoadStateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, VaultLoadState.Loading)

    val appState: StateFlow<AppState> = vaultLoadState
        .map(repository::mapVaultLoadStateToAppState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, SeedDataFactory.createInitialState())

    val prefs: StateFlow<UserPreferencesSnapshot> = repository.settingsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferencesSnapshot())

    internal val companionPrefs by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        getApplication<Application>().getSharedPreferences("cairn_companion_hub_v1", Context.MODE_PRIVATE)
    }
    internal val companionStoreMutex = Mutex()
    private val journalWriteSeq = AtomicLong(0L)
    private val videoWriteSeq = AtomicLong(0L)
    private val cloudSessionWriteSeq = AtomicLong(0L)
    private val manualSessionWriteSeq = AtomicLong(0L)
    private val toastSeq = AtomicLong(0L)
    internal val agentVaultUpdateLock = Any()
    internal val companionStoreDecryptBlockedKeys: MutableSet<String> =
        java.util.Collections.synchronizedSet(mutableSetOf<String>())

    internal val _journalCompanionStore = MutableStateFlow(JournalCompanionStoreSnapshot())

    val journalRecords: StateFlow<List<JournalHubRecord>> = combine(appState, _journalCompanionStore) { st, store ->
        JournalHubEngine.hydrateJournalHubRecords(st.jr, store.metadataById)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val journalDraft: StateFlow<JournalDraftSnapshot?> = combine(_journalCompanionStore) { arr ->
        arr[0].activeDraft
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val journalHomeSummary: StateFlow<PrivacyRedactedHomeSummary> = combine(journalRecords) { arr ->
        JournalHubEngine.createPrivacyRedactedHomeSummary(arr[0], DateTimeUtils.todayStr())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PrivacyRedactedHomeSummary(0, 0, 0, false))

    private val _journalLinkPrefill = MutableStateFlow<Pair<JournalEntityLink, String>?>(null)
    val journalLinkPrefill: StateFlow<Pair<JournalEntityLink, String>?> = _journalLinkPrefill.asStateFlow()

    internal val _videoProgressMap = MutableStateFlow<Map<String, VideoPlaybackProgress>>(emptyMap())
    val videoProgressMap: StateFlow<Map<String, VideoPlaybackProgress>> = _videoProgressMap.asStateFlow()

    internal val _cloudAiSession = MutableStateFlow(CloudAiHubSessionState())
    val cloudAiSession: StateFlow<CloudAiHubSessionState> = _cloudAiSession.asStateFlow()

    internal val _cloudCatalog = MutableStateFlow(CloudAiHubEngine.defaultCatalog())
    val cloudCatalog: StateFlow<CloudProvidersCatalog> = _cloudCatalog.asStateFlow()

    internal val _cloudCatalogLoading = MutableStateFlow(false)
    val cloudCatalogLoading: StateFlow<Boolean> = _cloudCatalogLoading.asStateFlow()

    internal var activeCloudCancelFlag = AtomicBoolean(false)

    internal val _manualAiSession = MutableStateFlow(ManualAiHandoffSessionState())
    val manualAiSession: StateFlow<ManualAiHandoffSessionState> = _manualAiSession.asStateFlow()

    internal val _manualAiLastParseErrors = MutableStateFlow<List<String>>(emptyList())
    val manualAiLastParseErrors: StateFlow<List<String>> = _manualAiLastParseErrors.asStateFlow()

    internal val _manualAiRepairPrompt = MutableStateFlow<String?>(null)
    val manualAiRepairPrompt: StateFlow<String?> = _manualAiRepairPrompt.asStateFlow()

    internal val _manualAiPendingPluginHandoff = MutableStateFlow<PluginWorkspaceV2Package?>(null)
    val manualAiPendingPluginHandoff: StateFlow<PluginWorkspaceV2Package?> = _manualAiPendingPluginHandoff.asStateFlow()

    internal val agentVaultWriteSeq = AtomicLong(0L)
    internal val _agentVault = MutableStateFlow(AiAgentVaultStore())
    val agentVault: StateFlow<AiAgentVaultStore> = _agentVault.asStateFlow()

    internal val _agentBusy = MutableStateFlow(false)
    val agentBusy: StateFlow<Boolean> = _agentBusy.asStateFlow()

    internal val _agentErrorBanner = MutableStateFlow<String?>(null)
    val agentErrorBanner: StateFlow<String?> = _agentErrorBanner.asStateFlow()

    internal val _agentHostEffects = MutableSharedFlow<AgentHostEffect>(extraBufferCapacity = 8)
    val agentHostEffects: SharedFlow<AgentHostEffect> = _agentHostEffects.asSharedFlow()

    internal val _pendingAgentPromptDraft = MutableStateFlow<String?>(null)
    val pendingAgentPromptDraft: StateFlow<String?> = _pendingAgentPromptDraft.asStateFlow()

    internal val _studioEditorState = MutableStateFlow(StudioBlueprintEngine.createInitialState())
    val studioEditorState: StateFlow<StudioEditorState> = _studioEditorState.asStateFlow()

    internal val activeAgentRunId = AtomicLong(0L)
    internal var activeAgentJob: Job? = null
    @Volatile
    internal var activeAgentCancelFlag = AtomicBoolean(false)

    val alarms: StateFlow<List<AlarmReminderEntity>> = repository.alarmsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val frictionLogs: StateFlow<List<FrictionLogEntity>> = repository.frictionLogsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val alarmEvents: StateFlow<List<AlarmEventEntity>> = repository.alarmEventsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeReminders: StateFlow<List<AdaptiveReminderItem>> = combine(appState, prefs) { st, _ ->
        AdaptiveReminderEngine.generateAdaptiveReminders(st)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedGrowthHub = MutableStateFlow(
        GrowthHub.entries.firstOrNull { it.id == savedStateHandle.get<String>("growthHub") } ?: GrowthHub.DOMAINS
    )
    val selectedGrowthHub: StateFlow<GrowthHub> = _selectedGrowthHub.asStateFlow()

    private val _selectedLabTab = MutableStateFlow(
        savedStateHandle.get<String>("labTab") ?: "targets"
    )
    val selectedLabTab: StateFlow<String> = _selectedLabTab.asStateFlow()

    private val _selectedBecomingPathwayId = MutableStateFlow(
        savedStateHandle.get<String>("becomingPathwayId")
    )
    val selectedBecomingPathwayId: StateFlow<String?> = _selectedBecomingPathwayId.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _permissionSnapshot = MutableStateFlow(
        AlarmPermissionSnapshot(
            notificationsGranted = true,
            exactAlarmGranted = true,
            fullScreenIntentGranted = true,
            ignoringBatteryOptimizations = false
        )
    )
    val permissionSnapshot: StateFlow<AlarmPermissionSnapshot> = _permissionSnapshot.asStateFlow()

    private val _alarmHealth = MutableStateFlow(
        AlarmHealthReport(
            permissions = _permissionSnapshot.value,
            notificationsEnabledInSystem = true,
            hardChannelUsable = true,
            normalChannelUsable = true,
            hardChannelBypassDnd = false,
            backgroundRestricted = false,
            powerSaveModeActive = false,
            dndActive = false,
            alarmVolumeLevel = 5,
            alarmVolumeMax = 7,
            scheduledCount = 0,
            nextAlarmAtMs = null,
            nextAlarmTitle = null,
            lastRescheduledAtMs = 0L,
            lastFiredAtMs = 0L,
            lastFiredTitle = null,
            lastScheduleMode = "pending",
            evaluatedHealth = null,
            lastResultSummary = "Loading..."
        )
    )
    val alarmHealth: StateFlow<AlarmHealthReport> = _alarmHealth.asStateFlow()

    private val _selectedRemindersSubTab = MutableStateFlow(
        savedStateHandle.get<String>("remindersSubTab") ?: "health"
    )
    val selectedRemindersSubTab: StateFlow<String> = _selectedRemindersSubTab.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _showActionSheet = MutableStateFlow(false)
    val showActionSheet: StateFlow<Boolean> = _showActionSheet.asStateFlow()

    private val _showQuickAdd = MutableStateFlow(false)
    val showQuickAdd: StateFlow<Boolean> = _showQuickAdd.asStateFlow()

    private val _vaultSectionRequest = MutableStateFlow<String?>(null)
    val vaultSectionRequest: StateFlow<String?> = _vaultSectionRequest.asStateFlow()

    private val _showGlobalSearch = MutableStateFlow(savedStateHandle.get<Boolean>("showGlobalSearch") ?: false)
    val showGlobalSearch: StateFlow<Boolean> = _showGlobalSearch.asStateFlow()

    private val _showBreathPacer = MutableStateFlow(false)
    val showBreathPacer: StateFlow<Boolean> = _showBreathPacer.asStateFlow()

    internal val _showFocusSession = MutableStateFlow(false)
    val showFocusSession: StateFlow<Boolean> = _showFocusSession.asStateFlow()

    internal val _focusLinkedBlockId = MutableStateFlow<String?>(null)
    val focusLinkedBlockId: StateFlow<String?> = _focusLinkedBlockId.asStateFlow()

    private val _showBackupHub = MutableStateFlow(false)
    val showBackupHub: StateFlow<Boolean> = _showBackupHub.asStateFlow()

    private val _showRewardStore = MutableStateFlow(false)
    val showRewardStore: StateFlow<Boolean> = _showRewardStore.asStateFlow()

    internal val _fieldbookOpen = MutableStateFlow(savedStateHandle.get<Boolean>("fieldbookOpen") ?: false)
    val fieldbookOpen: StateFlow<Boolean> = _fieldbookOpen.asStateFlow()

    internal val _activeFieldbookGuideId = MutableStateFlow(savedStateHandle.get<String>("activeFieldbookGuideId"))
    val activeFieldbookGuideId: StateFlow<String?> = _activeFieldbookGuideId.asStateFlow()

    internal val _fieldbookStepSessionGuideId = MutableStateFlow(savedStateHandle.get<String>("fieldbookStepSessionGuideId"))
    val fieldbookStepSessionGuideId: StateFlow<String?> = _fieldbookStepSessionGuideId.asStateFlow()

    internal val _fieldbookStepSessionTimeBlockId = MutableStateFlow(savedStateHandle.get<String>("fieldbookStepSessionBlockId"))
    val fieldbookStepSessionTimeBlockId: StateFlow<String?> = _fieldbookStepSessionTimeBlockId.asStateFlow()

    internal val _englishStudioOpen = MutableStateFlow(savedStateHandle.get<Boolean>("englishStudioOpen") ?: false)
    val englishStudioOpen: StateFlow<Boolean> = _englishStudioOpen.asStateFlow()

    internal val _learningEcosystemOpen = MutableStateFlow(savedStateHandle.get<Boolean>("learningEcosystemOpen") ?: false)
    val learningEcosystemOpen: StateFlow<Boolean> = _learningEcosystemOpen.asStateFlow()

    internal val _moneyPillarOpen = MutableStateFlow(savedStateHandle.get<Boolean>("moneyPillarOpen") ?: false)
    val moneyPillarOpen: StateFlow<Boolean> = _moneyPillarOpen.asStateFlow()

    internal val _showLifeToolkit = MutableStateFlow(false)
    val showLifeToolkit: StateFlow<Boolean> = _showLifeToolkit.asStateFlow()

    internal val _lifeToolkitInitialTab = MutableStateFlow("dump")
    val lifeToolkitInitialTab: StateFlow<String> = _lifeToolkitInitialTab.asStateFlow()

    internal val _selectedWeatherId = MutableStateFlow(savedStateHandle.get<String>("selectedWeatherId") ?: "breezy")
    val selectedWeatherId: StateFlow<String> = _selectedWeatherId.asStateFlow()

    internal val _showLifeConstellation = MutableStateFlow(false)
    val showLifeConstellation: StateFlow<Boolean> = _showLifeConstellation.asStateFlow()

    internal val _showPocketWinsJar = MutableStateFlow(false)
    val showPocketWinsJar: StateFlow<Boolean> = _showPocketWinsJar.asStateFlow()

    internal val _showThoughtReframe = MutableStateFlow(false)
    val showThoughtReframe: StateFlow<Boolean> = _showThoughtReframe.asStateFlow()

    internal val _showEveningShutdown = MutableStateFlow(false)
    val showEveningShutdown: StateFlow<Boolean> = _showEveningShutdown.asStateFlow()

    internal val _activeWarmContactId = MutableStateFlow<String?>(null)
    val activeWarmContactId: StateFlow<String?> = _activeWarmContactId.asStateFlow()

    internal val _showResourceCapture = MutableStateFlow(false)
    val showResourceCapture: StateFlow<Boolean> = _showResourceCapture.asStateFlow()

    internal val _stagedResourcePreview = MutableStateFlow<ImportStagePreview?>(null)
    val stagedResourcePreview: StateFlow<ImportStagePreview?> = _stagedResourcePreview.asStateFlow()

    internal val _resourceLookupBusy = MutableStateFlow(false)
    val resourceLookupBusy: StateFlow<Boolean> = _resourceLookupBusy.asStateFlow()

    internal val _resourceLookupStatus = MutableStateFlow<String?>(null)
    val resourceLookupStatus: StateFlow<String?> = _resourceLookupStatus.asStateFlow()

    internal val _lastImportCommitResult = MutableStateFlow<CommitImportResult?>(null)
    val lastImportCommitResult: StateFlow<CommitImportResult?> = _lastImportCommitResult.asStateFlow()

    internal val _selectedCuratedResourceId = MutableStateFlow<String?>(null)
    val selectedCuratedResourceId: StateFlow<String?> = _selectedCuratedResourceId.asStateFlow()

    internal val _selectedResearchPackId = MutableStateFlow<String?>(null)
    val selectedResearchPackId: StateFlow<String?> = _selectedResearchPackId.asStateFlow()

    data class ActiveRippleToastState(
        val message: String,
        val rippleId: String,
        val canUndo: Boolean = true
    )

    private val _activeRippleToast = MutableStateFlow<ActiveRippleToastState?>(null)
    val activeRippleToast: StateFlow<ActiveRippleToastState?> = _activeRippleToast.asStateFlow()

    private val _showEcosystemFeed = MutableStateFlow(false)
    val showEcosystemFeed: StateFlow<Boolean> = _showEcosystemFeed.asStateFlow()

    private val _ecosystemUndoSnapshots = mutableListOf<EcosystemCascadeAndUndoEngine.PreRippleSnapshot>()

    fun setEcosystemFeedOpen(open: Boolean) {
        _showEcosystemFeed.value = open
    }

    fun dismissActiveRippleToast() {
        _activeRippleToast.value = null
    }

    private val _rippleToastLock = Any()
    private var rippleToastJob: Job? = null

    fun showUndoableRippleToast(message: String, rippleId: String) {
        _activeRippleToast.value = ActiveRippleToastState(
            message = message,
            rippleId = rippleId,
            canUndo = true
        )
        synchronized(_rippleToastLock) {
            rippleToastJob?.cancel()
            rippleToastJob = viewModelScope.launch {
                delay(5500L)
                if (_activeRippleToast.value?.rippleId == rippleId) {
                    _activeRippleToast.value = null
                }
            }
        }
    }

    fun recordUndoSnapshot(snapshot: EcosystemCascadeAndUndoEngine.PreRippleSnapshot) {
        synchronized(_ecosystemUndoSnapshots) {
            _ecosystemUndoSnapshots.add(0, snapshot)
            if (_ecosystemUndoSnapshots.size > 15) {
                _ecosystemUndoSnapshots.removeAt(_ecosystemUndoSnapshots.size - 1)
            }
        }
    }

    fun undoEcosystemRipple(rippleId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val snapshot = synchronized(_ecosystemUndoSnapshots) {
                _ecosystemUndoSnapshots.firstOrNull { it.rippleId == rippleId }
            }
            if (snapshot == null) {
                showToast("Cannot undo action")
                return@launch
            }
            val committed = updateStateLocked(rescheduleAlarms = true) { current ->
                EcosystemCascadeAndUndoEngine.applyUndoSnapshot(current, snapshot, rippleId)
            }
            if (committed != null) {
                synchronized(_ecosystemUndoSnapshots) {
                    _ecosystemUndoSnapshots.remove(snapshot)
                }
                _activeRippleToast.value = null
                showToast("Action undone")
            }
        }
    }

    fun buildEveningReflectionDigest(): String {
        return EcosystemCascadeAndUndoEngine.buildEveningReflectionDigest(appState.value)
    }

    private val _pendingImportPreview = MutableStateFlow<BackupValidationResult?>(null)
    val pendingImportPreview: StateFlow<BackupValidationResult?> = _pendingImportPreview.asStateFlow()

    private val _preImportRestorePointMs = MutableStateFlow<Long?>(null)
    val preImportRestorePointMs: StateFlow<Long?> = _preImportRestorePointMs.asStateFlow()

    internal val _pendingCreateTimeBlockSlot = MutableStateFlow<String?>(null)
    val pendingCreateTimeBlockSlot: StateFlow<String?> = _pendingCreateTimeBlockSlot.asStateFlow()

    internal val stateMutationMutex = Mutex()
    internal val pinVerificationMutex = Mutex()

    private val _encryptedSyncToken = MutableStateFlow("")
    val encryptedSyncToken: StateFlow<String> = _encryptedSyncToken.asStateFlow()

    private val _selfTestState = MutableStateFlow(PersistedSelfTestState())
    val selfTestState: StateFlow<PersistedSelfTestState> = _selfTestState.asStateFlow()

    private val _isRunningSelfTest = MutableStateFlow(false)
    val isRunningSelfTest: StateFlow<Boolean> = _isRunningSelfTest.asStateFlow()

    private val _guidedCountdownSeconds = MutableStateFlow(0)
    val guidedCountdownSeconds: StateFlow<Int> = _guidedCountdownSeconds.asStateFlow()

    private val _guidedCountdownLabel = MutableStateFlow("")
    val guidedCountdownLabel: StateFlow<String> = _guidedCountdownLabel.asStateFlow()

    private val _selfTestInspector = MutableStateFlow<SelfTestInspectorSnapshot?>(null)
    val selfTestInspector: StateFlow<SelfTestInspectorSnapshot?> = _selfTestInspector.asStateFlow()

    private val _lastProbeOutput = MutableStateFlow("")
    val lastProbeOutput: StateFlow<String> = _lastProbeOutput.asStateFlow()

    private val _screenTourTargetRoute = MutableStateFlow<String?>(null)
    val screenTourTargetRoute: StateFlow<String?> = _screenTourTargetRoute.asStateFlow()

    private val _crashReport = MutableStateFlow<CrashReportSnapshot?>(null)
    val crashReport: StateFlow<CrashReportSnapshot?> = _crashReport.asStateFlow()

    private val _isStateLoading = MutableStateFlow(true)
    val isStateLoading: StateFlow<Boolean> = _isStateLoading.asStateFlow()

    private val _stateLoadError = MutableStateFlow<String?>(null)
    val stateLoadError: StateFlow<String?> = _stateLoadError.asStateFlow()

    private val _mindMapUndoStack = MutableStateFlow<List<MindMapUndoSnapshot>>(emptyList())
    val mindMapUndoStack: StateFlow<List<MindMapUndoSnapshot>> = _mindMapUndoStack.asStateFlow()

    internal val pluginIoDispatcher = Dispatchers.IO.limitedParallelism(1)
    val pluginStore: IsolatedPluginStore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        IsolatedPluginStore(application.filesDir)
    }
    val pluginV2Store: PluginWorkspaceV2Store by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PluginWorkspaceV2Store(application.filesDir)
    }
    val hostCompatibilityProfile = HostCompatibilityProfile()
    val hostCommandBroker = HostCommandBroker()

    internal val _pluginV2Registry = MutableStateFlow<List<InstalledPluginWorkspaceV2>>(emptyList())
    val pluginV2Registry: StateFlow<List<InstalledPluginWorkspaceV2>> = _pluginV2Registry.asStateFlow()

    internal val _activePluginV2Id = MutableStateFlow<String?>(savedStateHandle.get<String>("activePluginV2Id"))
    val activePluginV2Id: StateFlow<String?> = _activePluginV2Id.asStateFlow()

    internal val _activePluginV2Package = MutableStateFlow<PluginWorkspaceV2Package?>(null)
    val activePluginV2Package: StateFlow<PluginWorkspaceV2Package?> = _activePluginV2Package.asStateFlow()

    internal val _activePluginV2State = MutableStateFlow<PluginWorkspaceRuntimeState?>(null)
    val activePluginV2State: StateFlow<PluginWorkspaceRuntimeState?> = _activePluginV2State.asStateFlow()

    internal val _pluginV2BuilderDraft = MutableStateFlow(PluginWorkspaceV2Templates.connectedStudyWorkspace())
    val pluginV2BuilderDraft: StateFlow<PluginWorkspaceV2Package> = _pluginV2BuilderDraft.asStateFlow()

    internal val _pendingPluginV2Import = MutableStateFlow<Triple<PluginWorkspaceV2Package, PluginWorkspaceValidationReport, PluginPermissionDiff>?>(null)
    val pendingPluginV2Import: StateFlow<Triple<PluginWorkspaceV2Package, PluginWorkspaceValidationReport, PluginPermissionDiff>?> = _pendingPluginV2Import.asStateFlow()

    internal val _pendingPluginV2CairnActions = MutableStateFlow<List<PendingPluginCairnAction>>(emptyList())
    val pendingPluginV2CairnActions: StateFlow<List<PendingPluginCairnAction>> = _pendingPluginV2CairnActions.asStateFlow()

    internal val _pluginV2OrphanedData = MutableStateFlow<List<PluginWorkspaceOrphanedData>>(emptyList())
    val pluginV2OrphanedData: StateFlow<List<PluginWorkspaceOrphanedData>> = _pluginV2OrphanedData.asStateFlow()

    internal val _pluginV2ExportJsonPreview = MutableStateFlow<String?>(null)
    val pluginV2ExportJsonPreview: StateFlow<String?> = _pluginV2ExportJsonPreview.asStateFlow()

    internal val _pluginRegistry = MutableStateFlow<List<InstalledPluginRecord>>(emptyList())
    val pluginRegistry: StateFlow<List<InstalledPluginRecord>> = _pluginRegistry.asStateFlow()

    internal val _selectedPluginId = MutableStateFlow<String?>(savedStateHandle.get<String>("selectedPluginId"))
    val selectedPluginId: StateFlow<String?> = _selectedPluginId.asStateFlow()

    internal val _activePluginBundle = MutableStateFlow<PluginPackageBundle?>(null)
    val activePluginBundle: StateFlow<PluginPackageBundle?> = _activePluginBundle.asStateFlow()

    internal val _activePluginState = MutableStateFlow<PluginInstanceState?>(null)
    val activePluginState: StateFlow<PluginInstanceState?> = _activePluginState.asStateFlow()

    internal val _activePluginRender = MutableStateFlow<PluginRenderResult?>(null)
    val activePluginRender: StateFlow<PluginRenderResult?> = _activePluginRender.asStateFlow()

    internal val _todayPluginSlotItems = MutableStateFlow<List<Pair<InstalledPluginRecord, PluginRenderResult>>>(emptyList())
    val todayPluginSlotItems: StateFlow<List<Pair<InstalledPluginRecord, PluginRenderResult>>> = _todayPluginSlotItems.asStateFlow()

    // Phase 6: Safe Host Contributions, Projections, Federated Search & Brokered Proposals
    internal val _todaySlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val todaySlotContributions: StateFlow<List<HostSlotContributionItem>> = _todaySlotContributions.asStateFlow()

    internal val _quickActionSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val quickActionSlotContributions: StateFlow<List<HostSlotContributionItem>> = _quickActionSlotContributions.asStateFlow()

    internal val _growthSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val growthSlotContributions: StateFlow<List<HostSlotContributionItem>> = _growthSlotContributions.asStateFlow()

    internal val _systemsSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val systemsSlotContributions: StateFlow<List<HostSlotContributionItem>> = _systemsSlotContributions.asStateFlow()

    internal val _insightsSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val insightsSlotContributions: StateFlow<List<HostSlotContributionItem>> = _insightsSlotContributions.asStateFlow()

    internal val _timeBlockSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val timeBlockSlotContributions: StateFlow<List<HostSlotContributionItem>> = _timeBlockSlotContributions.asStateFlow()

    internal val _settingsSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val settingsSlotContributions: StateFlow<List<HostSlotContributionItem>> = _settingsSlotContributions.asStateFlow()

    internal val _searchProviderCount = MutableStateFlow(0)
    val searchProviderCount: StateFlow<Int> = _searchProviderCount.asStateFlow()

    internal val _pendingHostCommandProposals = MutableStateFlow<List<HostCommandProposal>>(emptyList())
    val pendingHostCommandProposals: StateFlow<List<HostCommandProposal>> = _pendingHostCommandProposals.asStateFlow()

    internal val _federatedSearchQuery = MutableStateFlow("")
    val federatedSearchQuery: StateFlow<String> = _federatedSearchQuery.asStateFlow()

    internal val _federatedSearchHits = MutableStateFlow<List<FederatedPluginSearchHit>>(emptyList())
    val federatedSearchHits: StateFlow<List<FederatedPluginSearchHit>> = _federatedSearchHits.asStateFlow()

    // Phase 7: Declarative Appearance & Media Extensions
    internal val _pluginsStudioTab = MutableStateFlow("library")
    val pluginsStudioTab: StateFlow<String> = _pluginsStudioTab.asStateFlow()

    internal val _latestTodayProjection = MutableStateFlow(PluginHostContributionsEngine.PREVIEW_TODAY_PROJECTION)
    val latestTodayProjection: StateFlow<TodaySummaryProjection> = _latestTodayProjection.asStateFlow()

    internal val _latestTimeBlockProjection = MutableStateFlow(PluginHostContributionsEngine.PREVIEW_TIME_BLOCK_PROJECTION)
    val latestTimeBlockProjection: StateFlow<TimeBlockSummaryProjection> = _latestTimeBlockProjection.asStateFlow()

    internal val _discoveredAppearanceCatalog = MutableStateFlow(
        PluginAppearanceAndMediaEngine.builtinAppearanceCatalog()
    )
    val discoveredAppearanceCatalog: StateFlow<DiscoveredAppearanceCatalog> = _discoveredAppearanceCatalog.asStateFlow()

    internal val _activeAppearanceSelection = MutableStateFlow(HostAppearanceSelection())
    val activeAppearanceSelection: StateFlow<HostAppearanceSelection> = _activeAppearanceSelection.asStateFlow()

    internal val _lastThemeAuditReport = MutableStateFlow<ThemePackAuditReport?>(
        PluginAppearanceAndMediaEngine.auditAndApplyThemePack(PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.first())
    )
    val lastThemeAuditReport: StateFlow<ThemePackAuditReport?> = _lastThemeAuditReport.asStateFlow()

    internal val _activeThemePack = MutableStateFlow(PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.first())
    val activeThemePack: StateFlow<PluginThemePack> = _activeThemePack.asStateFlow()

    internal val _activeFontPack = MutableStateFlow(PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS.first())
    val activeFontPack: StateFlow<PluginFontPack> = _activeFontPack.asStateFlow()

    internal val _resolvedFontScale = MutableStateFlow(1.0)
    val resolvedFontScale: StateFlow<Double> = _resolvedFontScale.asStateFlow()

    internal val _resolvedMotionRuntime = MutableStateFlow(
        PluginAppearanceAndMediaEngine.resolveEffectiveMotion(PluginAppearanceAndMediaEngine.BUILTIN_MOTION_PACKS[1], hostReducedMotion = false)
    )
    val resolvedMotionRuntime: StateFlow<ResolvedMotionRuntime> = _resolvedMotionRuntime.asStateFlow()

    internal val _lastRingtoneStatusMessage = MutableStateFlow("Non-alarm cue media isolated from phone alarms.")
    val lastRingtoneStatusMessage: StateFlow<String> = _lastRingtoneStatusMessage.asStateFlow()

    internal val _pendingStagedPluginReport = MutableStateFlow<PluginValidationReport?>(null)
    val pendingStagedPluginReport: StateFlow<PluginValidationReport?> = _pendingStagedPluginReport.asStateFlow()

    internal val _pendingStagedPluginRecord = MutableStateFlow<InstalledPluginRecord?>(null)
    val pendingStagedPluginRecord: StateFlow<InstalledPluginRecord?> = _pendingStagedPluginRecord.asStateFlow()

    internal val _pluginDataExportPreview = MutableStateFlow<String?>(null)
    val pluginDataExportPreview: StateFlow<String?> = _pluginDataExportPreview.asStateFlow()

    internal val _orphanedPluginData = MutableStateFlow<List<OrphanedPluginDataSummary>>(emptyList())
    val orphanedPluginData: StateFlow<List<OrphanedPluginDataSummary>> = _orphanedPluginData.asStateFlow()

    internal val _pendingRelinkPreview = MutableStateFlow<Pair<OrphanedPluginDataSummary, RelinkValidationReport>?>(null)
    val pendingRelinkPreview: StateFlow<Pair<OrphanedPluginDataSummary, RelinkValidationReport>?> = _pendingRelinkPreview.asStateFlow()

    internal val _pendingDataImportPreview = MutableStateFlow<StagedDataImportPreview?>(null)
    val pendingDataImportPreview: StateFlow<StagedDataImportPreview?> = _pendingDataImportPreview.asStateFlow()

    internal val _lastPluginRuntimeError = MutableStateFlow<String?>(null)
    internal val _activePluginSlotUiState = MutableStateFlow(
        PluginSlotRenderer.resolveSlotState(null, null, null, null, null)
    )
    val activePluginSlotUiState: StateFlow<PluginSlotUiState> = _activePluginSlotUiState.asStateFlow()

    internal val _pluginEditorSession = MutableStateFlow(restoreInitialEditorSession())
    val pluginEditorSession: StateFlow<PluginEditorSession> = _pluginEditorSession.asStateFlow()

    internal val _editorCompatibilityReport = MutableStateFlow(
        PluginVisualBuilderEngine.evaluateCompatibility(_pluginEditorSession.value.draft, hostCompatibilityProfile)
    )
    val editorCompatibilityReport: StateFlow<BuilderCompatibilityReport> = _editorCompatibilityReport.asStateFlow()

    internal val _editorGateReport = MutableStateFlow<PreExportGateReport?>(null)
    val editorGateReport: StateFlow<PreExportGateReport?> = _editorGateReport.asStateFlow()

    internal val _editorExportedBloomDraftJson = MutableStateFlow<String?>(null)
    val editorExportedBloomDraftJson: StateFlow<String?> = _editorExportedBloomDraftJson.asStateFlow()

    internal val _pluginSimulationReport = MutableStateFlow<PluginSimulationReport?>(null)
    val pluginSimulationReport: StateFlow<PluginSimulationReport?> = _pluginSimulationReport.asStateFlow()

    internal val _pluginDrafts = MutableStateFlow<List<EditorDraftDocument>>(emptyList())
    val pluginDrafts: StateFlow<List<EditorDraftDocument>> = _pluginDrafts.asStateFlow()

    internal val _exportContextPreview = MutableStateFlow<ExportContextPreview?>(null)
    val exportContextPreview: StateFlow<ExportContextPreview?> = _exportContextPreview.asStateFlow()

    internal val _pendingAiDraftPreview = MutableStateFlow<AiDraftValidationPreview?>(null)
    val pendingAiDraftPreview: StateFlow<AiDraftValidationPreview?> = _pendingAiDraftPreview.asStateFlow()

    internal val _draftHistory = MutableStateFlow<List<DraftHistoryCheckpoint>>(emptyList())
    val draftHistory: StateFlow<List<DraftHistoryCheckpoint>> = _draftHistory.asStateFlow()

    internal val _lastAutosaveEpochMs = MutableStateFlow<Long?>(null)
    val lastAutosaveEpochMs: StateFlow<Long?> = _lastAutosaveEpochMs.asStateFlow()

    internal val _pendingRecoveryPrompt = MutableStateFlow<EditorRecoverySnapshot?>(null)
    val pendingRecoveryPrompt: StateFlow<EditorRecoverySnapshot?> = _pendingRecoveryPrompt.asStateFlow()

    internal var autosaveRecoveryJob: Job? = null
    internal var editorDiskRecoveryChecked = false
    private var guidedCountdownJob: Job? = null
    private var screenTourDeferred: CompletableDeferred<String>? = null

    private fun restoreInitialEditorSession(): PluginEditorSession {
        val rawJson = savedStateHandle.get<String>("editorDraftJson")
        val savedSelected = savedStateHandle.get<String>("editorSelectedNodeId")
        val savedMode = savedStateHandle.get<String>("editorMode")
            ?.let { rawMode -> EditorCanvasMode.entries.firstOrNull { it.name == rawMode } }
        val base = if (!rawJson.isNullOrBlank()) {
            runCatching {
                val restored = PluginPlatformJson.tolerantJson.decodeFromString(EditorDraftDocument.serializer(), rawJson)
                PluginVisualEditorEngine.startSession(restored)
            }.getOrNull() ?: PluginVisualEditorEngine.startSession()
        } else {
            PluginVisualEditorEngine.startSession()
        }
        return base.copy(
            selectedNodeId = savedSelected?.takeIf { sid -> base.draft.document.nodes.any { it.nodeId == sid } } ?: base.selectedNodeId,
            mode = savedMode ?: base.mode
        )
    }

    init {
        loadInitialState()
    }

    fun retryLoadState() {
        loadInitialState()
    }

    private fun loadInitialState() {
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            _isStateLoading.value = true
            _stateLoadError.value = null
            runCatching {
                AlarmChannelManager.recreateDeletedChannelsIfNeeded(app)
                AlarmChannelManager.ensureChannels(app)
                AlarmWatchdogWorker.ensureScheduled(app)
                _preImportRestorePointMs.value = safManager.getPreImportRestorePointTimestamp()
                val today = DateTimeUtils.todayStr()
                val nowMs = System.currentTimeMillis()
                val finalLoaded = stateMutationMutex.withLock {
                    val committedState = repository.withStateLock {
                        val loaded = repository.ensureInitialized()
                        var updated = loaded
                        var changed = false
                        if (loaded.lastVisitDate.isNotBlank() && loaded.lastVisitDate != today) {
                            val cb = XpAndStreakEngine.evaluateComebackBonus(loaded.lastVisitDate, today)
                            updated = updated.copy(
                                lastVisitDate = today,
                                comebackBonus = cb ?: updated.comebackBonus
                            )
                            changed = true
                        }
                        val withStore = GamificationAndRewardEngine.ensureStarterCatalogIfEmpty(updated)
                        if (withStore != updated) {
                            updated = withStore
                            changed = true
                        }
                        val withQuests = GamificationAndRewardEngine.ensureWeeklyQuestsForCurrentWeek(updated, today)
                        if (withQuests != updated) {
                            updated = withQuests
                            changed = true
                        }
                        val withContracts = GamificationAndRewardEngine.evaluateHabitContracts(updated, today)
                        if (withContracts != updated) {
                            updated = withContracts
                            changed = true
                        }
                        val activeTimer = updated.activeTimeBlockTimer
                        if (activeTimer != null && activeTimer.phase != "ended") {
                            val recovered = TimeBlockTimerEngine.recoverSessionAfterRestart(
                                session = activeTimer,
                                nowEpochMs = nowMs
                            )
                            if (recovered != null) {
                                updated = updated.copy(activeTimeBlockTimer = recovered)
                                changed = true
                            }
                        }
                        if (changed) {
                            repository.persistFullState(updated, nowMs = nowMs)
                        }
                        updated
                    }
                    syncMonotonicAnchor(committedState.activeTimeBlockTimer)
                    scheduler.runWatchdogReconciliation(source = "app_open")
                    scheduler.scheduleAllFromRoom()
                    refreshAlarmHealthInternal()
                    loadSelfTestStateAndRefreshRebootLog()
                    _selfTestInspector.value = selfTestRunner.inspectLiveScheduleState()
                    hydrateAndMigrateEncryptedCompanionStores(committedState)
                    committedState
                }
                withContext(pluginIoDispatcher) {
                    restoreEditorSessionFromDiskIfNeeded()
                    refreshPluginsInternal()
                    refreshPluginWorkspacesV2Internal()
                }
            }.onFailure { err ->
                logSanitizedWarning("loadInitialState", err)
                _stateLoadError.value = err.message ?: "Unable to restore local workspace state."
            }
            _isStateLoading.value = false
        }
    }

    fun selectGrowthHub(hub: GrowthHub) {
        _selectedGrowthHub.value = hub
        savedStateHandle["growthHub"] = hub.id
    }

    fun selectLabTab(tabId: String) {
        _selectedLabTab.value = tabId
        savedStateHandle["labTab"] = tabId
    }

    fun openProgressionLabTab(tabId: String) {
        selectLabTab(tabId)
        selectGrowthHub(GrowthHub.LAB)
    }

    fun selectBecomingPathway(pathwayId: String?) {
        _selectedBecomingPathwayId.value = pathwayId
        savedStateHandle["becomingPathwayId"] = pathwayId
    }

    fun openBecomingPathway(pathwayId: String) {
        selectBecomingPathway(pathwayId)
        selectGrowthHub(GrowthHub.STUDIO)
    }

    fun markUnlocked() {
        _isUnlocked.value = true
        val snap = prefs.value
        if (snap.pinFailedAttempts > 0 || snap.pinLockedUntilEpochMs > 0L) {
            viewModelScope.launch(Dispatchers.IO) {
                repository.settingsStore.resetPinAttempts()
            }
        }
    }

    suspend fun verifyPinWithRateLimit(inputPin: String): Boolean = withContext(Dispatchers.Default) {
        pinVerificationMutex.withLock {
            val snap = withContext(Dispatchers.IO) { repository.settingsStore.getSnapshot() }
            val lockout = com.selfcarehero.nativeapp.domain.PinLockoutState(
                failedAttempts = snap.pinFailedAttempts,
                lockedUntilEpochMs = snap.pinLockedUntilEpochMs
            )
            if (com.selfcarehero.nativeapp.domain.PinAttemptLimiter.isLockedOut(lockout)) {
                return@withLock false
            }
            val stored = appState.value.pinHash
            val ok = com.selfcarehero.nativeapp.domain.PinSecurity.verifyPin(inputPin, stored)
            if (ok) {
                if (snap.pinFailedAttempts > 0 || snap.pinLockedUntilEpochMs > 0L) {
                    withContext(Dispatchers.IO) {
                        repository.settingsStore.resetPinAttempts()
                    }
                }
                if (com.selfcarehero.nativeapp.domain.PinSecurity.isLegacyHash(stored)) {
                    val upgradedHash = com.selfcarehero.nativeapp.domain.PinSecurity.hashPin(inputPin)
                    val committed = withContext(Dispatchers.IO) {
                        updateStateLocked { s -> s.copy(pinHash = upgradedHash) }
                    }
                    if (committed != null) {
                        val after = committed.second
                        withContext(Dispatchers.IO) {
                            repository.settingsStore.setPin(
                                rawPin = inputPin,
                                lockApp = after.lockAppLaunch,
                                lockJournal = after.lockJournal,
                                lockUrges = after.lockUrges,
                                lockReviews = after.lockReviews == true,
                                biometricEnabled = after.biometricUnlockEnabled == true,
                                precomputedHash = upgradedHash
                            )
                        }
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    repository.settingsStore.recordPinFailure()
                }
            }
            ok
        }
    }

    fun lockSession() {
        _isUnlocked.value = false
        closeGlobalSearch()
    }

    fun selectRemindersSubTab(tab: String) {
        _selectedRemindersSubTab.value = tab
        savedStateHandle["remindersSubTab"] = tab
    }

    private fun refreshAlarmHealthInternal() {
        _permissionSnapshot.value = scheduler.getPermissionSnapshot()
        _alarmHealth.value = scheduler.getAlarmHealthReport()
    }

    fun refreshAlarmHealth() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshAlarmHealthInternal()
        }
    }

    fun refreshPermissions() {
        refreshAlarmHealth()
    }

    fun triggerQuickAlarmTest(delaySeconds: Int = 10, hardMode: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            scheduler.scheduleQuickTestAlarm(delaySeconds = delaySeconds, hardMode = hardMode)
            refreshAlarmHealthInternal()
            val report = _alarmHealth.value
            val msg = when {
                !report.permissions.exactAlarmGranted ->
                    "⚠️ Exact Alarms denied — test scheduled inexact (~${delaySeconds}s+)! Tap Allow Exact Alarms below."
                !report.permissions.notificationsGranted || !report.notificationsEnabledInSystem ->
                    "⚠️ Notifications blocked — enable Notifications so the ${delaySeconds}s test alert is visible!"
                hardMode && !report.permissions.fullScreenIntentGranted ->
                    "⚠️ ${delaySeconds}s Hard test armed (notification-only until Full-Screen Intent is allowed)."
                hardMode ->
                    "🚨 Hard lockscreen test alarm armed for ${delaySeconds}s — lock screen now to verify!"
                else ->
                    "🔔 Normal exact reminder test armed for ${delaySeconds}s"
            }
            showToast(msg)
        }
    }

    fun setActionSheetOpen(open: Boolean) { _showActionSheet.value = open }
    fun setQuickAddOpen(open: Boolean) { _showQuickAdd.value = open }
    fun requestVaultSection(sectionId: String) { _vaultSectionRequest.value = sectionId }
    fun consumeVaultSectionRequest() { _vaultSectionRequest.value = null }
    fun openGlobalSearch() {
        _showGlobalSearch.value = true
        savedStateHandle["showGlobalSearch"] = true
    }
    fun closeGlobalSearch() {
        _showGlobalSearch.value = false
        savedStateHandle["showGlobalSearch"] = false
    }
    fun setBreathPacerOpen(open: Boolean) { _showBreathPacer.value = open }
    fun setBackupHubOpen(open: Boolean) { _showBackupHub.value = open }
    fun setRewardStoreOpen(open: Boolean) { _showRewardStore.value = open }

    fun dismissAllTransientOverlays() {
        _showActionSheet.value = false
        closeGlobalSearch()
        _showQuickAdd.value = false
        _showBreathPacer.value = false
        closeFocusSession()
        _showBackupHub.value = false
        _showRewardStore.value = false
        dismissResourceCapture()
        dismissCuratedResourceDetail()
        dismissResearchPackDetail()
        closeFieldbook()
        closeEnglishStudio()
        closeLearningEcosystem()
        closeMoneyPillar()
        closeLifeToolkit()
        closeLifeConstellation()
        closePocketWinsJar()
        closeThoughtReframe()
        closeEveningShutdown()
        closeWarmConnectionSheet()
        setEcosystemFeedOpen(false)
    }

    internal var timerMonotonicSessionId: String? = null
    internal var timerMonotonicPhase: String? = null
    internal var timerMonotonicAnchorMs: Long = 0L
    internal var lastTimerFinalizeSessionId: String? = null

    internal var lastPastLogSubmitKey: String? = null
    internal var lastPastLogSubmitAtMs: Long = 0L

    fun showToast(message: String) {
        val seq = toastSeq.incrementAndGet()
        _toastMessage.value = message
        viewModelScope.launch {
            delay(2800)
            if (toastSeq.get() == seq) {
                _toastMessage.value = null
            }
        }
    }

    internal suspend fun updateStateLocked(
        rescheduleAlarms: Boolean = false,
        toast: String? = null,
        onCommitted: suspend (before: AppState, after: AppState) -> Unit = { _, _ -> },
        transform: (AppState) -> AppState?
    ): Pair<AppState, AppState>? {
        if (vaultLoadState.value is VaultLoadState.LockedOrCorrupt) {
            showToast("Vault is locked or unreadable — unlock or restore a backup before making changes.")
            return null
        }
        return runCatching {
            stateMutationMutex.withLock {
                var currentState: AppState? = null
                var nextState: AppState? = null
                var unchanged = false
                var beforeLvl = 0
                var afterProg: com.selfcarehero.nativeapp.domain.XpProgressionSummary? = null
                repository.withStateLock {
                    val cur = repository.getCurrentAppStateSync()
                    val nxt = transform(cur) ?: return@withStateLock
                    currentState = cur
                    nextState = nxt
                    if (nxt == cur) {
                        unchanged = true
                        return@withStateLock
                    }
                    beforeLvl = XpAndStreakEngine.computeProgression(cur.ev).level
                    afterProg = XpAndStreakEngine.computeProgression(nxt.ev)
                    repository.persistFullState(nxt)
                }
                val current = currentState ?: return@withLock null
                val next = nextState ?: return@withLock null
                if (unchanged) return@withLock current to current
                onCommitted(current, next)
                val committedProg = afterProg ?: XpAndStreakEngine.computeProgression(next.ev)
                if (rescheduleAlarms) {
                    scheduler.scheduleAllFromRoom()
                    refreshAlarmHealth()
                }
                if (committedProg.level > beforeLvl) {
                    showToast("🎉 Level Up! You reached Level ${committedProg.level} (${committedProg.rankTitle})!")
                } else if (toast != null) {
                    showToast(toast)
                }
                sendWidgetUpdateBroadcast()
                current to next
            }
        }.onFailure { err ->
            logSanitizedWarning("updateStateLocked", err)
            showToast("Could not save change locally: ${err.message ?: "try again"}")
        }.getOrNull()
    }

    internal fun logSanitizedWarning(operation: String, err: Throwable) {
        runCatching {
            android.util.Log.w("CairnViewModel", "$operation failed (${err::class.java.simpleName})")
        }
    }

    internal fun updateState(
        rescheduleAlarms: Boolean = false,
        toast: String? = null,
        onCommitted: suspend (before: AppState, after: AppState) -> Unit = { _, _ -> },
        transform: (AppState) -> AppState
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            updateStateLocked(
                rescheduleAlarms = rescheduleAlarms,
                toast = toast,
                onCommitted = onCommitted
            ) { current ->
                transform(current)
            }
        }
    }

    internal fun updateStateWithRipple(
        rescheduleAlarms: Boolean = false,
        toastOverride: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        onCommitted: suspend (before: AppState, after: AppState) -> Unit = { _, _ -> },
        buildCascade: (AppState) -> EcosystemCascadeAndUndoEngine.CascadeResult?
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            var pendingCascade: EcosystemCascadeAndUndoEngine.CascadeResult? = null
            var preState: AppState? = null
            val committed = updateStateLocked(rescheduleAlarms = rescheduleAlarms) { current ->
                val cascade = buildCascade(current) ?: return@updateStateLocked null
                preState = current
                pendingCascade = cascade
                cascade.nextState
            }
            val cascade = pendingCascade
            val before = preState
            if (committed != null && committed.first != committed.second && cascade != null && before != null) {
                onCommitted(committed.first, committed.second)
                recordUndoSnapshot(
                    EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(
                        state = before,
                        rippleId = cascade.ripple.id,
                        nowMs = nowMs
                    )
                )
                showUndoableRippleToast(toastOverride ?: cascade.ripple.summary, cascade.ripple.id)
            }
        }
    }

    internal fun sendWidgetUpdateBroadcast() {
        runCatching {
            val app = getApplication<Application>()
            val intent = Intent("com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE").apply {
                component = ComponentName(
                    app,
                    com.selfcarehero.nativeapp.widget.SelfCareHeroWidgetProvider::class.java
                )
            }
            app.sendBroadcast(intent)
        }.onFailure { err ->
            logSanitizedWarning("sendWidgetUpdateBroadcast", err)
        }
    }

    // === THEME, HEADER, MVD & RESILIENCE ===
    fun toggleDarkMode() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                stateMutationMutex.withLock {
                    val nextDark = repository.withStateLock {
                        val curr = repository.getCurrentAppStateSync()
                        val currentPref = prefs.value.isDarkMode
                        val targetDark = !(currentPref ?: curr.isDarkMode)
                        repository.persistFullState(curr.copy(isDarkMode = targetDark))
                        targetDark
                    }
                    repository.settingsStore.setDarkMode(nextDark)
                }
            }.onFailure { err ->
                logSanitizedWarning("toggleDarkMode", err)
                showToast("Could not update theme: ${err.message ?: "try again"}")
            }
        }
    }

    fun toggleMvdMode() {
        val currentMvd = appState.value.mvdModeEnabled == true
        val next = !currentMvd
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        updateState(toast = if (next) "🛡️ MVD Essentials Mode ON" else "✨ Standard View Restored") { s ->
            EcosystemCascadeAndUndoEngine.applyLowEnergyDayAdaptation(s, next, now, today)
        }
    }

    fun toggleLowEnergy() {
        val next = !appState.value.lowEnergyMode
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        updateState(toast = if (next) "🔋 Low-Energy Mode Active" else "⚡ Standard Energy Mode") { s ->
            EcosystemCascadeAndUndoEngine.applyLowEnergyDayAdaptation(s, next, now, today)
                .copy(mvdModeEnabled = s.mvdModeEnabled, lowEnergyMode = next)
        }
    }

    fun exitLowEnergyMode() {
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        updateState(toast = "✨ Full Mode Restored") { s ->
            EcosystemCascadeAndUndoEngine.applyLowEnergyDayAdaptation(s, false, now, today)
        }
    }

    fun setMvdEssentialIds(ids: List<String>) {
        updateState(toast = "Updated MVD essentials (${ids.size} items)") { s ->
            s.copy(mvdEssentialTaskIds = ids, lowEnergyEssentialIds = ids)
        }
    }

    fun useRestDayToken() {
        val today = DateTimeUtils.todayStr()
        var noTokensLeft = false
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked { s ->
                val next = XpAndStreakEngine.useRestDayToken(s, today)
                if (next == null) {
                    noTokensLeft = true
                    null
                } else {
                    GamificationAndRewardEngine.evaluateHabitContracts(next, today)
                }
            }
            if (committed != null && committed.first != committed.second) {
                showToast("🛡️ Rest-Day Shield applied! Streak & contracts protected today.")
            } else if (noTokensLeft) {
                showToast("No Rest-Day Shield tokens left — earn or buy one in Rewards!")
            }
        }
    }

    fun claimComebackBonus() {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        var toastText: String? = null
        updateState(
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val cb = s.comebackBonus?.takeIf { it.pending } ?: return@updateState s
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s.copy(comebackBonus = cb.copy(pending = false)),
                kind = RewardActionKind.COMEBACK_BONUS,
                rawXp = cb.bonusXp,
                rawCoins = cb.bonusCoins,
                eventNodeId = "comeback_bonus",
                idempotencyKey = "comeback_$today",
                todayStr = today,
                nowMs = now
            )
            toastText = "🌟 Welcome back ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
            reward.nextState
        }
    }

    // === HABITS, PILLARS & CONTRACTS ===
    fun toggleHabit(habitId: String, customXp: Int = 15) {
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        updateStateWithRipple(nowMs = now) { s ->
            EcosystemCascadeAndUndoEngine.applyHabitToggledCascade(
                state = s,
                habitId = habitId,
                customXp = customXp,
                nowMs = now,
                todayStr = today
            )
        }
    }

    fun logHabitDelta(habitId: String, countDelta: Int, xpDelta: Int) {
        if (countDelta == 0) return
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        updateStateWithRipple(nowMs = now) { s ->
            EcosystemCascadeAndUndoEngine.applyHabitDeltaCascade(
                state = s,
                habitId = habitId,
                delta = countDelta,
                xpDeltaOverride = xpDelta,
                nowMs = now,
                todayStr = today
            )
        }
    }

    fun togglePillar(pillarId: String) {
        updateState { s -> XpAndStreakEngine.togglePillar(s, pillarId) }
    }

    fun upsertNodeItem(node: NodeItem) {
        updateState(toast = "Saved '${node.n}'") { s ->
            val exists = s.nodes.any { it.id == node.id }
            val nextNodes = if (exists) s.nodes.map { if (it.id == node.id) node else it } else s.nodes + node
            s.copy(nodes = nextNodes)
        }
    }

    fun updateNodeMasteryAndMeta(
        nodeId: String,
        masteryLevel: Int,
        whyLearn: String? = null,
        lifeBenefits: String? = null,
        targetDeadline: String? = null,
        ifThenAnchor: String? = null,
        emoji: String? = null,
        updateMetaFields: Boolean = false
    ) {
        updateState(toast = if (updateMetaFields) "Updated skill metadata" else "Mastery set to ${masteryLevel.coerceIn(0, 10)}/10") { s ->
            s.copy(nodes = s.nodes.map { n ->
                if (n.id == nodeId) {
                    if (updateMetaFields) {
                        n.copy(
                            masteryLevel = masteryLevel.coerceIn(0, 10),
                            whyLearn = whyLearn?.trim()?.takeIf { it.isNotEmpty() },
                            lifeBenefits = lifeBenefits?.trim()?.takeIf { it.isNotEmpty() },
                            targetDeadline = targetDeadline?.trim()?.takeIf { it.isNotEmpty() },
                            ifThenAnchor = ifThenAnchor?.trim()?.takeIf { it.isNotEmpty() },
                            e = emoji?.takeIf { it.isNotBlank() } ?: n.e
                        )
                    } else {
                        n.copy(masteryLevel = masteryLevel.coerceIn(0, 10))
                    }
                } else n
            })
        }
    }

    fun archiveNodeItem(nodeId: String, archived: Boolean) {
        updateState(toast = if (archived) "Archived item" else "Restored item") { s ->
            s.copy(nodes = s.nodes.map { if (it.id == nodeId) it.copy(isArchived = archived) else it })
        }
    }

    internal fun pushMindMapUndo(label: String, state: AppState) {
        val snap = MindMapUndoSnapshot(
            label = label,
            nodes = state.nodes,
            habitStacks = state.habitStacks
        )
        _mindMapUndoStack.value = (_mindMapUndoStack.value + snap).takeLast(12)
    }

    fun undoLastMindMapChange() {
        val last = _mindMapUndoStack.value.lastOrNull() ?: return
        updateState(
            toast = "Undid: ${last.label}",
            onCommitted = { _, _ ->
                val curStack = _mindMapUndoStack.value
                if (curStack.lastOrNull() == last) {
                    _mindMapUndoStack.value = curStack.dropLast(1)
                }
            }
        ) { s ->
            s.copy(nodes = last.nodes, habitStacks = last.habitStacks)
        }
    }

    fun createMindMapRootPillar(
        title: String,
        emoji: String = "🌿",
        colorHex: String? = null,
        description: String? = null
    ): String? {
        val current = appState.value
        val now = System.currentTimeMillis()
        val (_, created) = MindMapEngine.createRootPillar(
            nodes = current.nodes,
            title = title,
            emoji = emoji,
            colorHex = colorHex,
            description = description,
            nowMs = now
        )
        if (created == null) {
            showToast(MindMapEngine.validateNodeTitle(title).error ?: "Enter a valid pillar name")
            return null
        }
        updateState(
            toast = "Created pillar '${created.n}'",
            onCommitted = { before, _ -> pushMindMapUndo("Create '${created.n}'", before) }
        ) { s ->
            if (s.nodes.any { it.id == created.id }) s else s.copy(nodes = s.nodes + created)
        }
        return created.id
    }

    fun addMindMapChildNode(
        parentId: String,
        title: String,
        emoji: String = "🌱",
        nature: String = "skill",
        importance: String = "medium",
        routineTime: String = "anytime",
        whyLearn: String? = null,
        note: String? = null,
        ifThenAnchor: String? = null,
        masteryLevel: Int = 3
    ): String? {
        val current = appState.value
        val now = System.currentTimeMillis()
        val (_, created) = MindMapEngine.addChildNode(
            nodes = current.nodes,
            parentId = parentId,
            title = title,
            emoji = emoji,
            nature = nature,
            importance = importance,
            routineTime = routineTime,
            whyLearn = whyLearn,
            note = note,
            ifThenAnchor = ifThenAnchor,
            masteryLevel = masteryLevel,
            nowMs = now
        )
        if (created == null) {
            showToast(MindMapEngine.validateNodeTitle(title).error ?: "Could not add child node")
            return null
        }
        updateState(
            toast = "Added '${created.n}' to Mind Map",
            onCommitted = { before, _ -> pushMindMapUndo("Add '${created.n}'", before) }
        ) { s ->
            if (s.nodes.any { it.id == created.id }) s else s.copy(nodes = s.nodes + created)
        }
        return created.id
    }

    fun updateMindMapNodeDetails(
        nodeId: String,
        title: String,
        emoji: String,
        nature: String,
        importance: String,
        routineTime: String,
        note: String,
        whyLearn: String,
        lifeBenefits: String,
        targetDeadline: String,
        ifThenAnchor: String,
        masteryLevel: Int,
        colorHex: String? = null
    ): Boolean {
        val validation = MindMapEngine.validateNodeTitle(title)
        if (!validation.valid) {
            showToast(validation.error ?: "Enter a valid node title")
            return false
        }
        updateState(
            toast = "Updated '${title.trim()}'",
            onCommitted = { before, _ -> pushMindMapUndo("Edit '${title.trim()}'", before) }
        ) { s ->
            val (nextNodes, _) = MindMapEngine.updateNodeDetails(
                nodes = s.nodes,
                nodeId = nodeId,
                title = title,
                emoji = emoji,
                nature = nature,
                importance = importance,
                routineTime = routineTime,
                note = note,
                whyLearn = whyLearn,
                lifeBenefits = lifeBenefits,
                targetDeadline = targetDeadline,
                ifThenAnchor = ifThenAnchor,
                masteryLevel = masteryLevel,
                colorHex = colorHex,
                updateTextFields = true
            )
            s.copy(nodes = nextNodes)
        }
        return true
    }

    fun moveMindMapNode(nodeId: String, newParentId: String): Boolean {
        val current = appState.value
        val check = MindMapEngine.canMoveNodeToParent(current.nodes, nodeId, newParentId)
        if (!check.valid) {
            showToast(check.error ?: "Cannot move node there")
            return false
        }
        val movedLabel = current.nodes.firstOrNull { it.id == nodeId }?.n ?: "node"
        val destLabel = if (newParentId == "0") {
            "Top-level Pillar"
        } else {
            current.nodes.firstOrNull { it.id == newParentId }?.n ?: "parent"
        }
        updateState(
            toast = "Moved '$movedLabel' under $destLabel",
            onCommitted = { before, _ -> pushMindMapUndo("Move '$movedLabel'", before) }
        ) { s ->
            val (nextNodes, result) = MindMapEngine.moveNodeToParent(s.nodes, nodeId, newParentId)
            if (result.valid) s.copy(nodes = nextNodes) else s
        }
        return true
    }

    fun reorderMindMapSibling(nodeId: String, direction: String) {
        val current = appState.value
        val nextPreview = MindMapEngine.reorderSibling(current.nodes, nodeId, direction)
        if (nextPreview == current.nodes) return
        updateState(
            toast = "Reordered Mind Map branch",
            onCommitted = { before, _ -> pushMindMapUndo("Reorder node", before) }
        ) { s ->
            s.copy(nodes = MindMapEngine.reorderSibling(s.nodes, nodeId, direction))
        }
    }

    fun createMindMapRelationship(sourceId: String, targetId: String, relationLabel: String): Boolean {
        val current = appState.value
        val (_, validation) = MindMapEngine.createRelationship(
            nodes = current.nodes,
            existingLinks = current.habitStacks,
            sourceId = sourceId,
            targetId = targetId,
            relationLabel = relationLabel
        )
        if (!validation.valid) {
            showToast(validation.error ?: "Could not link nodes")
            return false
        }
        val srcName = current.nodes.firstOrNull { it.id == sourceId }?.n ?: "Node"
        val dstName = current.nodes.firstOrNull { it.id == targetId }?.n ?: "Node"
        updateState(
            toast = "Linked '$srcName' → '$dstName'",
            onCommitted = { before, _ -> pushMindMapUndo("Link '$srcName' → '$dstName'", before) }
        ) { s ->
            val (nextLinks, res) = MindMapEngine.createRelationship(
                nodes = s.nodes,
                existingLinks = s.habitStacks,
                sourceId = sourceId,
                targetId = targetId,
                relationLabel = relationLabel
            )
            if (res.valid) s.copy(habitStacks = nextLinks) else s
        }
        return true
    }

    fun removeMindMapRelationship(sourceId: String, targetId: String) {
        updateState(
            toast = "Removed relationship link",
            onCommitted = { before, _ -> pushMindMapUndo("Remove relationship", before) }
        ) { s ->
            s.copy(habitStacks = MindMapEngine.removeRelationship(s.habitStacks, sourceId, targetId))
        }
    }

    fun archiveMindMapSubtree(nodeId: String, archived: Boolean) {
        val current = appState.value
        val label = current.nodes.firstOrNull { it.id == nodeId }?.n ?: "branch"
        updateState(
            toast = if (archived) "Archived '$label' (undoable)" else "Restored '$label'",
            onCommitted = { before, _ ->
                pushMindMapUndo(if (archived) "Archive '$label'" else "Restore '$label'", before)
            }
        ) { s ->
            val (nextNodes, _) = MindMapEngine.archiveNodeSubtree(s.nodes, nodeId, archived)
            s.copy(nodes = nextNodes)
        }
    }

    fun deleteMindMapSubtree(nodeId: String) {
        val current = appState.value
        val label = current.nodes.firstOrNull { it.id == nodeId }?.n ?: "branch"
        val now = System.currentTimeMillis()
        updateState(
            toast = "Deleted '$label' — tap Undo to restore",
            onCommitted = { before, _ -> pushMindMapUndo("Delete '$label'", before) }
        ) { s ->
            EntityRelationEngine.deleteNodeSubtreeAndCascade(s, nodeId, now)
        }
    }

    fun completeRoutine(routine: RoutineFlow) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        var toastText: String? = null
        updateState(
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val spec = GamificationAndRewardEngine.baseRewardFor(RewardActionKind.ROUTINE_COMPLETE)
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s,
                kind = RewardActionKind.ROUTINE_COMPLETE,
                rawXp = spec.baseXp,
                rawCoins = spec.baseCoins,
                eventNodeId = "routine_${routine.id}",
                idempotencyKey = "routine_${routine.id}_$today",
                todayStr = today,
                nowMs = now
            )
            val withQuest = GamificationAndRewardEngine.recordQuestProgress(
                state = reward.nextState,
                questTypes = setOf("consistency"),
                amount = 1,
                todayStr = today
            )
            toastText = "✨ Completed '${routine.name}' ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
            withQuest
        }
    }

    fun completeBreathPacerSession(xpReward: Int = BreathSessionEngine.DEFAULT_BREATH_XP) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(
            toastOverride = "Calm restored (+${xpReward} XP)",
            nowMs = now
        ) { s ->
            EcosystemCascadeAndUndoEngine.applyBreathPacerCascade(
                state = s,
                cycleCount = 1,
                xpReward = xpReward,
                nowMs = now,
                todayStr = today
            )
        }
    }

    // === SPACED REPETITION, JOURNAL, URGES & VIRTUES ===
    fun reviewLearnedItem(itemId: String, grade: Int) {
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        updateStateWithRipple(nowMs = now) { s ->
            val targetTitle = s.learnedItems.orEmpty().firstOrNull { it.id == itemId }?.title ?: "Knowledge Card"
            val updated = s.learnedItems.orEmpty().map { item ->
                if (item.id == itemId) {
                    val out = SpacedRepetitionEngine.calculateSM2(
                        SM2ReviewInput(grade, item.repetitions, item.easeFactor, item.intervalDays)
                    )
                    item.copy(
                        repetitions = out.repetitions,
                        easeFactor = out.easeFactor,
                        intervalDays = out.intervalDays,
                        nextReviewDate = out.nextReviewDate,
                        masteryLevel = out.masteryLevel,
                        lastReviewedAt = now,
                        lastReviewedDate = today,
                        reviewCount = (item.reviewCount ?: 0) + 1,
                        updatedAt = now
                    )
                } else item
            }
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s.copy(learnedItems = updated),
                kind = RewardActionKind.RECALL_REVIEW,
                rawXp = 15,
                rawCoins = 2,
                eventNodeId = "sm2_$itemId",
                idempotencyKey = "sm2_${itemId}_$today",
                todayStr = today,
                nowMs = now
            )
            val withQuests = GamificationAndRewardEngine.recordQuestProgress(
                state = reward.nextState,
                questTypes = setOf("reflect"),
                amount = 1,
                todayStr = today
            )
            val suffix = GamificationAndRewardEngine.formatRewardSuffix(reward)
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "recall",
                actionTitle = "Recall: $targetTitle",
                summary = "SM-2 reviewed '$targetTitle' (grade $grade/5, $suffix)",
                affectedHubs = listOf("recall", "progression"),
                xpDelta = reward.xpAwarded,
                coinsDelta = reward.coinsAwarded,
                nowMs = now,
                todayStr = today
            ) { withQuests }
        }
    }

    fun addLearnedItem(title: String, takeaway: String, pillarId: String, category: String, prompt: String? = null, answer: String? = null) {
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        val item = LearnedItem(
            id = DateTimeUtils.nextUniqueId("li", now),
            title = title.trim(),
            pillarId = pillarId,
            category = category,
            takeaway = takeaway.trim(),
            recallPrompt = prompt?.takeIf { it.isNotBlank() },
            recallAnswer = answer?.takeIf { it.isNotBlank() },
            nextReviewDate = today,
            createdAt = now,
            updatedAt = now
        )
        updateState(toast = "Added knowledge card '${item.title}'") { s ->
            s.copy(learnedItems = listOf(item) + s.learnedItems.orEmpty())
        }
    }

    fun deleteLearnedItem(itemId: String) {
        updateState(toast = "Removed knowledge card") { s ->
            EntityRelationEngine.deleteLearnedItemAndCascade(s, itemId)
        }
    }

    fun quickCaptureFeynmanTopic(
        title: String,
        categoryId: RecallCaptureCategoryId = RecallCaptureCategoryId.CONCEPT,
        referenceAnswer: String = "",
        promptQuestion: String = ""
    ): String? {
        val validation = FeynmanEngine.validateQuickCaptureInput(
            title = title,
            referenceAnswer = referenceAnswer,
            promptQuestion = promptQuestion
        )
        if (!validation.valid) {
            showToast(validation.error ?: "Enter a valid recall topic title")
            return null
        }
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val newItem = FeynmanEngine.buildQuickCaptureLearnedItem(
            title = title,
            categoryId = categoryId,
            referenceAnswer = referenceAnswer,
            promptQuestion = promptQuestion,
            todayStr = today,
            nowMs = now
        )
        var toastText: String? = null
        updateState(
            rescheduleAlarms = false,
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s.copy(learnedItems = listOf(newItem) + s.learnedItems.orEmpty()),
                kind = RewardActionKind.FEYNMAN_CAPTURE,
                rawXp = 10,
                rawCoins = 2,
                eventNodeId = "feynman_capture_${newItem.id}",
                idempotencyKey = "feynman_cap_${newItem.id}",
                todayStr = today,
                nowMs = now
            )
            toastText = "Captured '${newItem.title}' for recall ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
            reward.nextState
        }
        return newItem.id
    }

    fun updateFeynmanTopic(
        topicId: String,
        source: String,
        title: String,
        categoryId: RecallCaptureCategoryId? = null,
        learnStackCategory: String? = null,
        referenceOrSummary: String = "",
        promptOrWhy: String = ""
    ): Boolean {
        val validation = FeynmanEngine.validateQuickCaptureInput(
            title = title,
            referenceAnswer = referenceOrSummary,
            promptQuestion = promptOrWhy
        )
        if (!validation.valid) {
            showToast(validation.error ?: "Enter a valid recall topic title")
            return false
        }
        val now = System.currentTimeMillis()
        updateState(
            rescheduleAlarms = false,
            toast = "Updated recall topic '${title.trim()}'"
        ) { s ->
            when (source) {
                "learnedItems" -> s.copy(
                    learnedItems = FeynmanEngine.applyLearnedItemEdit(
                        items = s.learnedItems.orEmpty(),
                        topicId = topicId,
                        title = title,
                        categoryId = categoryId,
                        referenceAnswer = referenceOrSummary,
                        promptQuestion = promptOrWhy,
                        nowMs = now
                    )
                )
                "learnStack" -> s.copy(
                    learnStack = FeynmanEngine.applyLearnStackTopicEdit(
                        learnStack = s.learnStack,
                        topicId = topicId,
                        title = title,
                        category = learnStackCategory,
                        summary = referenceOrSummary,
                        whyNote = promptOrWhy
                    )
                )
                else -> s
            }
        }
        return true
    }

    fun markFeynmanTopicMastered(topic: FeynmanDeckTopic) {
        if (topic.source == "custom") return
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(rescheduleAlarms = false, nowMs = now) { s ->
            val nextLearned = if (topic.source == "learnedItems") {
                s.learnedItems.orEmpty().map { li ->
                    if (li.id == topic.id) FeynmanEngine.buildMasteredLearnedItem(li, today, now) else li
                }
            } else s.learnedItems

            val nextLearnStack = if (topic.source == "learnStack") {
                s.learnStack.map { li ->
                    if (li.id == topic.id) FeynmanEngine.buildMasteredLearnItem(li, today, now) else li
                }
            } else s.learnStack

            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s.copy(learnedItems = nextLearned, learnStack = nextLearnStack),
                kind = RewardActionKind.FEYNMAN_MASTERY,
                rawXp = 15,
                rawCoins = 2,
                eventNodeId = "feynman_mastered_${topic.id}",
                idempotencyKey = "feynman_master_${topic.id}_$today",
                todayStr = today,
                nowMs = now
            )
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "recall",
                actionTitle = "Mastered: ${topic.title}",
                summary = "💎 Marked '${topic.title}' as Mastered ${GamificationAndRewardEngine.formatRewardSuffix(reward)}",
                affectedHubs = listOf("recall", "progression"),
                xpDelta = reward.xpAwarded,
                coinsDelta = reward.coinsAwarded,
                nowMs = now,
                todayStr = today
            ) { reward.nextState }
        }
    }

    fun recordFeynmanRecallAttempt(
        topic: FeynmanDeckTopic,
        modeId: FeynmanPromptModeId,
        prompt: String,
        userAnswer: String,
        confidence: Int?,
        difficulty: String?,
        reviewChoice: FeynmanReviewChoice,
        missingPieceNote: String? = null
    ) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val schedule = FeynmanEngine.computeSimpleNextReviewDate(reviewChoice, today)
        val cleanAnswer = userAnswer.trim()
        val effectiveDifficulty = difficulty ?: if (reviewChoice == FeynmanReviewChoice.SOON) "hard" else null
        val attempt = RecallAttempt(
            id = DateTimeUtils.nextUniqueId("rec", now),
            topicId = topic.id,
            topicTitle = topic.title,
            modeId = modeId.id,
            prompt = prompt.trim(),
            userAnswer = cleanAnswer,
            confidence = confidence?.coerceIn(1, 5),
            difficulty = effectiveDifficulty,
            createdAt = java.time.Instant.ofEpochMilli(now).toString(),
            nextReviewDate = schedule.nextReviewDate
        )
        updateStateWithRipple(rescheduleAlarms = false, nowMs = now) { s ->
            val updatedLearned = if (topic.source == "learnedItems") {
                s.learnedItems.orEmpty().map { li ->
                    if (li.id == topic.id) {
                        FeynmanEngine.computeUpdatedLearnedItemFromRecall(
                            item = li,
                            difficulty = effectiveDifficulty,
                            reviewChoice = reviewChoice,
                            nextReviewDate = schedule.nextReviewDate,
                            intervalDays = schedule.intervalDays,
                            todayStr = today,
                            nowMs = now
                        )
                    } else li
                }
            } else s.learnedItems

            val updatedLearnStack = if (topic.source == "learnStack") {
                s.learnStack.map { li ->
                    if (li.id == topic.id) {
                        FeynmanEngine.computeUpdatedLearnStackFromRecall(
                            item = li,
                            userAnswer = cleanAnswer,
                            missingPieceNote = missingPieceNote,
                            difficulty = effectiveDifficulty,
                            reviewChoice = reviewChoice,
                            nextReviewDate = schedule.nextReviewDate,
                            todayStr = today,
                            nowMs = now
                        )
                    } else li
                }
            } else s.learnStack

            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s.copy(
                    learnedItems = updatedLearned,
                    learnStack = updatedLearnStack,
                    recallAttempts = (listOf(attempt) + s.recallAttempts.orEmpty()).take(120)
                ),
                kind = RewardActionKind.RECALL_REVIEW,
                rawXp = 20,
                rawCoins = 3,
                eventNodeId = "feynman_${topic.id}",
                idempotencyKey = "feynman_recall_${topic.id}_$today",
                todayStr = today,
                nowMs = now
            )
            val withQuests = GamificationAndRewardEngine.recordQuestProgress(
                state = reward.nextState,
                questTypes = setOf("reflect"),
                amount = 1,
                todayStr = today
            )
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "recall",
                actionTitle = "Recall: ${topic.title}",
                summary = "🧠 Recall saved • Next: ${schedule.label} ${GamificationAndRewardEngine.formatRewardSuffix(reward)}",
                affectedHubs = listOf("recall", "progression"),
                xpDelta = reward.xpAwarded,
                coinsDelta = reward.coinsAwarded,
                nowMs = now,
                todayStr = today
            ) { withQuests }
        }
    }

    internal fun persistJournalStore(nextStore: JournalCompanionStoreSnapshot) {
        _journalCompanionStore.value = nextStore
        if (CompanionStorageContract.KEY_JOURNAL_HUB in companionStoreDecryptBlockedKeys) {
            showToast("Journal companion store is unreadable and protected — edit not persisted")
            return
        }
        val seq = journalWriteSeq.incrementAndGet()
        val serialized = JournalHubEngine.serializeStoreSnapshot(nextStore)
        viewModelScope.launch(Dispatchers.IO) {
            companionStoreMutex.withLock {
                if (CompanionStorageContract.KEY_JOURNAL_HUB in companionStoreDecryptBlockedKeys) return@withLock
                if (journalWriteSeq.get() != seq) return@withLock
                runCatching {
                    repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_JOURNAL_HUB, serialized)
                    if (companionPrefs.contains(CompanionStorageContract.KEY_JOURNAL_HUB)) {
                        companionPrefs.edit().remove(CompanionStorageContract.KEY_JOURNAL_HUB).commit()
                    }
                }.onFailure { err ->
                    logSanitizedWarning("persistJournalStore", err)
                    showToast("Failed to save journal companion data")
                }
            }
        }
    }

    internal fun persistVideoProgressMap(nextMap: Map<String, VideoPlaybackProgress>) {
        _videoProgressMap.value = nextMap
        if (CompanionStorageContract.KEY_VIDEO_PROGRESS in companionStoreDecryptBlockedKeys) {
            showToast("Video progress store is unreadable and protected — change not persisted")
            return
        }
        val seq = videoWriteSeq.incrementAndGet()
        val serialized = LibraryResourceEngine.serializeVideoProgressStore(VideoProgressStoreSnapshot(items = nextMap))
        viewModelScope.launch(Dispatchers.IO) {
            companionStoreMutex.withLock {
                if (CompanionStorageContract.KEY_VIDEO_PROGRESS in companionStoreDecryptBlockedKeys) return@withLock
                if (videoWriteSeq.get() != seq) return@withLock
                runCatching {
                    repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_VIDEO_PROGRESS, serialized)
                    if (companionPrefs.contains(CompanionStorageContract.KEY_VIDEO_PROGRESS)) {
                        companionPrefs.edit().remove(CompanionStorageContract.KEY_VIDEO_PROGRESS).commit()
                    }
                }.onFailure { err ->
                    logSanitizedWarning("persistVideoProgressMap", err)
                    showToast("Failed to save video progress")
                }
            }
        }
    }

    internal fun applyRestoredCloudSession(nextSession: CloudAiHubSessionState) {
        _cloudAiSession.value = nextSession
        if (CompanionStorageContract.KEY_CLOUD_AI_HUB in companionStoreDecryptBlockedKeys) {
            showToast("AI session store is unreadable and protected — change not persisted")
            return
        }
        val seq = cloudSessionWriteSeq.incrementAndGet()
        val serialized = runCatching {
            CloudAiHubEngine.hubJson.encodeToString(CloudAiHubSessionState.serializer(), nextSession)
        }.onFailure { err ->
            logSanitizedWarning("serializeCloudAiSession", err)
            showToast("Could not encode AI session state")
        }.getOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            companionStoreMutex.withLock {
                if (CompanionStorageContract.KEY_CLOUD_AI_HUB in companionStoreDecryptBlockedKeys) return@withLock
                if (cloudSessionWriteSeq.get() != seq) return@withLock
                runCatching {
                    repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_CLOUD_AI_HUB, serialized)
                    if (companionPrefs.contains(CompanionStorageContract.KEY_CLOUD_AI_HUB)) {
                        companionPrefs.edit().remove(CompanionStorageContract.KEY_CLOUD_AI_HUB).commit()
                    }
                }.onFailure { err ->
                    logSanitizedWarning("applyRestoredCloudSession", err)
                    showToast("Failed to save AI session data")
                }
            }
        }
    }

    internal fun persistManualAiSession(nextSession: ManualAiHandoffSessionState) {
        _manualAiSession.value = nextSession
        if (CompanionStorageContract.KEY_MANUAL_AI_HANDOFF in companionStoreDecryptBlockedKeys) {
            showToast("Manual AI handoff store is unreadable and protected — change not persisted")
            return
        }
        val seq = manualSessionWriteSeq.incrementAndGet()
        val serialized = runCatching {
            ManualAiHandoffEngine.json.encodeToString(ManualAiHandoffSessionState.serializer(), nextSession)
        }.onFailure { err ->
            logSanitizedWarning("serializeManualAiSession", err)
            showToast("Could not encode manual AI handoff state")
        }.getOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            companionStoreMutex.withLock {
                if (CompanionStorageContract.KEY_MANUAL_AI_HANDOFF in companionStoreDecryptBlockedKeys) return@withLock
                if (manualSessionWriteSeq.get() != seq) return@withLock
                runCatching {
                    repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_MANUAL_AI_HANDOFF, serialized)
                }.onFailure { err ->
                    logSanitizedWarning("persistManualAiSession", err)
                    showToast("Failed to save manual AI handoff session")
                }
            }
        }
    }

    private fun buildUnifiedExportState(base: AppState): AppState {
        return CompanionStateBackupBridge.attachCompanionStores(
            state = base,
            journalStore = _journalCompanionStore.value,
            videoProgressMap = _videoProgressMap.value,
            cloudAiSession = _cloudAiSession.value,
            manualAiSession = _manualAiSession.value
        )
    }

    private suspend fun buildUnifiedExportJson(base: AppState? = null): String {
        val current = base ?: repository.getCurrentAppStateSync()
        val unified = buildUnifiedExportState(current)
        val payload = BackupEngine.createExportPayload(unified, variantId = "native")
        return SanctuaryJson.encodeToString(com.selfcarehero.nativeapp.domain.ExportPayload.serializer(), payload)
    }

    private suspend fun hydrateAndMigrateEncryptedCompanionStores(state: AppState) {
        val extracted = CompanionStateBackupBridge.extractCompanionStores(state)
        companionStoreMutex.withLock {
            // 1. Journal companion store (drafts, metadata, pre-rewrite originals)
            val journalLoad = runCatching {
                repository.loadEncryptedCompanionStoreChecked(CompanionStorageContract.KEY_JOURNAL_HUB)
            }.getOrElse { err ->
                logSanitizedWarning("loadCompanion_journal", err)
                CompanionStoreLoadResult.DecryptFailed(err)
            }
            if (journalLoad is CompanionStoreLoadResult.DecryptFailed) {
                companionStoreDecryptBlockedKeys.add(CompanionStorageContract.KEY_JOURNAL_HUB)
            } else if (journalWriteSeq.get() == 0L) {
                companionStoreDecryptBlockedKeys.remove(CompanionStorageContract.KEY_JOURNAL_HUB)
                val encJournal = (journalLoad as? CompanionStoreLoadResult.Loaded)?.json
                if (!encJournal.isNullOrBlank()) {
                    val decodedJournal = JournalHubEngine.decodeStoreSnapshotResult(encJournal)
                    if (decodedJournal.isSuccess) {
                        _journalCompanionStore.value = decodedJournal.getOrThrow()
                        if (companionPrefs.contains(CompanionStorageContract.KEY_JOURNAL_HUB)) {
                            companionPrefs.edit().remove(CompanionStorageContract.KEY_JOURNAL_HUB).commit()
                        }
                    } else {
                        decodedJournal.exceptionOrNull()?.let { logSanitizedWarning("decodeCompanion_journal", it) }
                        companionStoreDecryptBlockedKeys.add(CompanionStorageContract.KEY_JOURNAL_HUB)
                    }
                } else {
                    val legacyJournal = companionPrefs.getString(CompanionStorageContract.KEY_JOURNAL_HUB, null)
                    if (!legacyJournal.isNullOrBlank()) {
                        val decodedLegacy = JournalHubEngine.decodeStoreSnapshotResult(legacyJournal)
                        if (decodedLegacy.isSuccess) {
                            _journalCompanionStore.value = decodedLegacy.getOrThrow()
                            runCatching {
                                repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_JOURNAL_HUB, legacyJournal)
                                companionPrefs.edit().remove(CompanionStorageContract.KEY_JOURNAL_HUB).commit()
                            }.onFailure { err ->
                                logSanitizedWarning("migrateLegacyCompanion_journal", err)
                            }
                        } else {
                            decodedLegacy.exceptionOrNull()?.let { logSanitizedWarning("decodeLegacyCompanion_journal", it) }
                        }
                    } else if (extracted.journalStore != null) {
                        _journalCompanionStore.value = extracted.journalStore
                        runCatching {
                            repository.saveEncryptedCompanionStore(
                                CompanionStorageContract.KEY_JOURNAL_HUB,
                                JournalHubEngine.serializeStoreSnapshot(extracted.journalStore)
                            )
                        }.onFailure { err ->
                            logSanitizedWarning("extractSaveCompanion_journal", err)
                        }
                    }
                }
            }

            // 2. Video progress store
            val videoLoad = runCatching {
                repository.loadEncryptedCompanionStoreChecked(CompanionStorageContract.KEY_VIDEO_PROGRESS)
            }.getOrElse { err ->
                logSanitizedWarning("loadCompanion_video", err)
                CompanionStoreLoadResult.DecryptFailed(err)
            }
            if (videoLoad is CompanionStoreLoadResult.DecryptFailed) {
                companionStoreDecryptBlockedKeys.add(CompanionStorageContract.KEY_VIDEO_PROGRESS)
            } else if (videoWriteSeq.get() == 0L) {
                companionStoreDecryptBlockedKeys.remove(CompanionStorageContract.KEY_VIDEO_PROGRESS)
                val encVideo = (videoLoad as? CompanionStoreLoadResult.Loaded)?.json
                if (!encVideo.isNullOrBlank()) {
                    val decodedVideo = LibraryResourceEngine.decodeVideoProgressStoreResult(encVideo)
                    if (decodedVideo.isSuccess) {
                        _videoProgressMap.value = decodedVideo.getOrThrow().items
                        if (companionPrefs.contains(CompanionStorageContract.KEY_VIDEO_PROGRESS)) {
                            companionPrefs.edit().remove(CompanionStorageContract.KEY_VIDEO_PROGRESS).commit()
                        }
                    } else {
                        decodedVideo.exceptionOrNull()?.let { logSanitizedWarning("decodeCompanion_video", it) }
                        companionStoreDecryptBlockedKeys.add(CompanionStorageContract.KEY_VIDEO_PROGRESS)
                    }
                } else {
                    val legacyVideo = companionPrefs.getString(CompanionStorageContract.KEY_VIDEO_PROGRESS, null)
                    if (!legacyVideo.isNullOrBlank()) {
                        val decodedLegacyVideo = LibraryResourceEngine.decodeVideoProgressStoreResult(legacyVideo)
                        if (decodedLegacyVideo.isSuccess) {
                            _videoProgressMap.value = decodedLegacyVideo.getOrThrow().items
                            runCatching {
                                repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_VIDEO_PROGRESS, legacyVideo)
                                companionPrefs.edit().remove(CompanionStorageContract.KEY_VIDEO_PROGRESS).commit()
                            }.onFailure { err ->
                                logSanitizedWarning("migrateLegacyCompanion_video", err)
                            }
                        } else {
                            decodedLegacyVideo.exceptionOrNull()?.let { logSanitizedWarning("decodeLegacyCompanion_video", it) }
                        }
                    } else if (extracted.videoProgressMap != null) {
                        _videoProgressMap.value = extracted.videoProgressMap
                        runCatching {
                            repository.saveEncryptedCompanionStore(
                                CompanionStorageContract.KEY_VIDEO_PROGRESS,
                                LibraryResourceEngine.serializeVideoProgressStore(
                                    VideoProgressStoreSnapshot(items = extracted.videoProgressMap)
                                )
                            )
                        }.onFailure { err ->
                            logSanitizedWarning("extractSaveCompanion_video", err)
                        }
                    }
                }
            }

            // 3. Cloud AI Hub session store (gateway config & transcripts)
            val cloudLoad = runCatching {
                repository.loadEncryptedCompanionStoreChecked(CompanionStorageContract.KEY_CLOUD_AI_HUB)
            }.getOrElse { err ->
                logSanitizedWarning("loadCompanion_cloudAi", err)
                CompanionStoreLoadResult.DecryptFailed(err)
            }
            if (cloudLoad is CompanionStoreLoadResult.DecryptFailed) {
                companionStoreDecryptBlockedKeys.add(CompanionStorageContract.KEY_CLOUD_AI_HUB)
            } else if (cloudSessionWriteSeq.get() == 0L) {
                companionStoreDecryptBlockedKeys.remove(CompanionStorageContract.KEY_CLOUD_AI_HUB)
                val encCloud = (cloudLoad as? CompanionStoreLoadResult.Loaded)?.json
                if (!encCloud.isNullOrBlank()) {
                    val decodedCloud = runCatching {
                        CloudAiHubEngine.hubJson.decodeFromString(CloudAiHubSessionState.serializer(), encCloud)
                    }
                    if (decodedCloud.isSuccess) {
                        _cloudAiSession.value = decodedCloud.getOrThrow()
                        if (companionPrefs.contains(CompanionStorageContract.KEY_CLOUD_AI_HUB)) {
                            companionPrefs.edit().remove(CompanionStorageContract.KEY_CLOUD_AI_HUB).commit()
                        }
                    } else {
                        decodedCloud.exceptionOrNull()?.let { logSanitizedWarning("decodeCompanion_cloudAi", it) }
                        companionStoreDecryptBlockedKeys.add(CompanionStorageContract.KEY_CLOUD_AI_HUB)
                    }
                } else {
                    val legacyCloud = companionPrefs.getString(CompanionStorageContract.KEY_CLOUD_AI_HUB, null)
                    if (!legacyCloud.isNullOrBlank()) {
                        val decodedLegacyCloud = runCatching {
                            CloudAiHubEngine.hubJson.decodeFromString(CloudAiHubSessionState.serializer(), legacyCloud)
                        }
                        if (decodedLegacyCloud.isSuccess) {
                            _cloudAiSession.value = decodedLegacyCloud.getOrThrow()
                            runCatching {
                                repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_CLOUD_AI_HUB, legacyCloud)
                                companionPrefs.edit().remove(CompanionStorageContract.KEY_CLOUD_AI_HUB).commit()
                            }.onFailure { err ->
                                logSanitizedWarning("migrateLegacyCompanion_cloudAi", err)
                            }
                        } else {
                            decodedLegacyCloud.exceptionOrNull()?.let { logSanitizedWarning("decodeLegacyCompanion_cloudAi", it) }
                        }
                    } else if (extracted.cloudAiSession != null) {
                        _cloudAiSession.value = extracted.cloudAiSession
                        runCatching {
                            repository.saveEncryptedCompanionStore(
                                CompanionStorageContract.KEY_CLOUD_AI_HUB,
                                CloudAiHubEngine.hubJson.encodeToString(
                                    CloudAiHubSessionState.serializer(),
                                    extracted.cloudAiSession
                                )
                            )
                        }.onFailure { err ->
                            logSanitizedWarning("extractSaveCompanion_cloudAi", err)
                        }
                    }
                }
            }

            // 4. Manual AI Handoff session (zero-API co-pilot + lossless legacy Cloud AI migration)
            if (manualSessionWriteSeq.get() == 0L) {
                val manualLoad = runCatching {
                    repository.loadEncryptedCompanionStoreChecked(CompanionStorageContract.KEY_MANUAL_AI_HANDOFF)
                }.getOrElse { err ->
                    logSanitizedWarning("loadCompanion_manualAi", err)
                    CompanionStoreLoadResult.DecryptFailed(err)
                }
                if (manualLoad is CompanionStoreLoadResult.DecryptFailed) {
                    companionStoreDecryptBlockedKeys.add(CompanionStorageContract.KEY_MANUAL_AI_HANDOFF)
                } else {
                    companionStoreDecryptBlockedKeys.remove(CompanionStorageContract.KEY_MANUAL_AI_HANDOFF)
                    val encManualAi = (manualLoad as? CompanionStoreLoadResult.Loaded)?.json
                    var manualDecodeFailed = false
                    val loadedManual = if (!encManualAi.isNullOrBlank()) {
                        val decodedManual = runCatching {
                            ManualAiHandoffEngine.json.decodeFromString(ManualAiHandoffSessionState.serializer(), encManualAi)
                        }
                        if (decodedManual.isSuccess) {
                            decodedManual.getOrThrow()
                        } else {
                            manualDecodeFailed = true
                            decodedManual.exceptionOrNull()?.let { logSanitizedWarning("decodeCompanion_manualAi", it) }
                            companionStoreDecryptBlockedKeys.add(CompanionStorageContract.KEY_MANUAL_AI_HANDOFF)
                            null
                        }
                    } else if (extracted.manualAiSession != null) {
                        runCatching {
                            repository.saveEncryptedCompanionStore(
                                CompanionStorageContract.KEY_MANUAL_AI_HANDOFF,
                                ManualAiHandoffEngine.json.encodeToString(
                                    ManualAiHandoffSessionState.serializer(),
                                    extracted.manualAiSession
                                )
                            )
                        }.onFailure { err ->
                            logSanitizedWarning("extractSaveCompanion_manualAi", err)
                        }
                        extracted.manualAiSession
                    } else {
                        ManualAiHandoffSessionState()
                    }
                    if (!manualDecodeFailed && loadedManual != null) {
                        val legacyCloudState = _cloudAiSession.value
                        val migratedManual = if (!loadedManual.legacyMigrated && (legacyCloudState.messages.isNotEmpty() || legacyCloudState.contextPolicy.customRedactions.isNotEmpty())) {
                            val migrated = ManualAiHandoffEngine.migrateFromLegacyCloudSession(legacyCloudState, loadedManual)
                            runCatching {
                                repository.saveEncryptedCompanionStore(
                                    CompanionStorageContract.KEY_MANUAL_AI_HANDOFF,
                                    ManualAiHandoffEngine.json.encodeToString(ManualAiHandoffSessionState.serializer(), migrated)
                                )
                            }.onFailure { err ->
                                logSanitizedWarning("saveMigratedManualAi", err)
                            }
                            migrated
                        } else {
                            loadedManual
                        }
                        if (manualSessionWriteSeq.get() == 0L) {
                            _manualAiSession.value = migratedManual
                        }
                    }
                }
            }

            // 5. Integrated AI Agent Vault (encrypted API keys, flight mode, context scope, thread & undo records)
            if (agentVaultWriteSeq.get() == 0L) {
                val agentLoad = runCatching {
                    repository.loadEncryptedCompanionStoreChecked("cairn_ai_agent_vault_json")
                }.getOrElse { err ->
                    logSanitizedWarning("loadCompanion_agentVault", err)
                    CompanionStoreLoadResult.DecryptFailed(err)
                }
                if (agentLoad is CompanionStoreLoadResult.DecryptFailed) {
                    companionStoreDecryptBlockedKeys.add("cairn_ai_agent_vault_json")
                    _agentErrorBanner.value = "Encrypted AI agent vault could not be decrypted and is protected from overwrite."
                } else {
                    companionStoreDecryptBlockedKeys.remove("cairn_ai_agent_vault_json")
                    val encAgentVault = (agentLoad as? CompanionStoreLoadResult.Loaded)?.json
                    if (!encAgentVault.isNullOrBlank()) {
                        val decodedAgentVault = runCatching {
                            CloudAiHubEngine.hubJson.decodeFromString(AiAgentVaultStore.serializer(), encAgentVault)
                        }
                        if (decodedAgentVault.isSuccess) {
                            if (agentVaultWriteSeq.get() == 0L) {
                                _agentVault.value = decodedAgentVault.getOrThrow()
                            }
                        } else {
                            decodedAgentVault.exceptionOrNull()?.let { logSanitizedWarning("decodeCompanion_agentVault", it) }
                            companionStoreDecryptBlockedKeys.add("cairn_ai_agent_vault_json")
                            _agentErrorBanner.value = "Encrypted AI agent vault data is unreadable and protected from overwrite."
                        }
                    }
                }
            }
            if (companionStoreDecryptBlockedKeys.isNotEmpty()) {
                showToast("Some encrypted companion data could not be decrypted and is protected from overwrite")
            }
        }
    }

    private suspend fun applyRestoredCompanionStores(restored: AppState) {
        val extracted = CompanionStateBackupBridge.extractCompanionStores(restored)
        companionStoreMutex.withLock {
            companionStoreDecryptBlockedKeys.removeAll(CompanionStorageContract.ALL_COMPANION_KEYS.toSet())

            journalWriteSeq.incrementAndGet()
            val nextJournal = extracted.journalStore ?: JournalCompanionStoreSnapshot()
            _journalCompanionStore.value = nextJournal
            if (extracted.journalStore != null) {
                runCatching {
                    repository.saveEncryptedCompanionStore(
                        CompanionStorageContract.KEY_JOURNAL_HUB,
                        JournalHubEngine.serializeStoreSnapshot(nextJournal)
                    )
                }.onFailure { err ->
                    logSanitizedWarning("restoreCompanion_journal", err)
                    showToast("Failed to save restored journal companion data")
                }
            } else {
                runCatching { repository.deleteCompanionStore(CompanionStorageContract.KEY_JOURNAL_HUB) }
                    .onFailure { logSanitizedWarning("deleteCompanion_journal", it) }
            }

            videoWriteSeq.incrementAndGet()
            val nextVideo = extracted.videoProgressMap ?: emptyMap()
            _videoProgressMap.value = nextVideo
            if (nextVideo.isNotEmpty()) {
                runCatching {
                    repository.saveEncryptedCompanionStore(
                        CompanionStorageContract.KEY_VIDEO_PROGRESS,
                        LibraryResourceEngine.serializeVideoProgressStore(VideoProgressStoreSnapshot(items = nextVideo))
                    )
                }.onFailure { err ->
                    logSanitizedWarning("restoreCompanion_video", err)
                    showToast("Failed to save restored video progress")
                }
            } else {
                runCatching { repository.deleteCompanionStore(CompanionStorageContract.KEY_VIDEO_PROGRESS) }
                    .onFailure { logSanitizedWarning("deleteCompanion_video", it) }
            }

            cloudSessionWriteSeq.incrementAndGet()
            val nextCloud = extracted.cloudAiSession ?: CloudAiHubSessionState()
            _cloudAiSession.value = nextCloud
            if (extracted.cloudAiSession != null) {
                runCatching {
                    val encoded = CloudAiHubEngine.hubJson.encodeToString(CloudAiHubSessionState.serializer(), nextCloud)
                    repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_CLOUD_AI_HUB, encoded)
                }.onFailure { err ->
                    logSanitizedWarning("restoreCompanion_cloudAi", err)
                    showToast("Failed to save restored AI session data")
                }
            } else {
                runCatching { repository.deleteCompanionStore(CompanionStorageContract.KEY_CLOUD_AI_HUB) }
                    .onFailure { logSanitizedWarning("deleteCompanion_cloudAi", it) }
            }

            manualSessionWriteSeq.incrementAndGet()
            val nextManual = extracted.manualAiSession ?: ManualAiHandoffSessionState()
            _manualAiSession.value = nextManual
            _manualAiLastParseErrors.value = emptyList()
            _manualAiRepairPrompt.value = null
            if (extracted.manualAiSession != null) {
                runCatching {
                    val encoded = ManualAiHandoffEngine.json.encodeToString(ManualAiHandoffSessionState.serializer(), nextManual)
                    repository.saveEncryptedCompanionStore(CompanionStorageContract.KEY_MANUAL_AI_HANDOFF, encoded)
                }.onFailure { err ->
                    logSanitizedWarning("restoreCompanion_manualAi", err)
                    showToast("Failed to save restored manual AI handoff session")
                }
            } else {
                runCatching { repository.deleteCompanionStore(CompanionStorageContract.KEY_MANUAL_AI_HANDOFF) }
                    .onFailure { logSanitizedWarning("deleteCompanion_manualAi", it) }
            }

            runCatching {
                val editor = companionPrefs.edit()
                CompanionStorageContract.ALL_COMPANION_KEYS.forEach { editor.remove(it) }
                editor.commit()
            }.onFailure { err ->
                logSanitizedWarning("clearLegacyCompanionPrefs", err)
            }
        }
        _mindMapUndoStack.value = emptyList()
        synchronized(_ecosystemUndoSnapshots) { _ecosystemUndoSnapshots.clear() }
        _activeRippleToast.value = null
        syncMonotonicAnchor(restored.activeTimeBlockTimer)
    }

    fun saveJournalDraft(
        title: String,
        text: String,
        mood: Int,
        entryType: String,
        tagsText: String,
        links: List<JournalEntityLink>
    ) {
        val current = _journalCompanionStore.value
        val draft = JournalDraftSnapshot(
            title = title,
            text = text,
            mood = mood.coerceIn(0, 4),
            entryType = entryType,
            tagsText = tagsText,
            links = links,
            savedAtMs = System.currentTimeMillis()
        )
        persistJournalStore(current.copy(activeDraft = draft))
    }

    fun clearJournalDraft() {
        val current = _journalCompanionStore.value
        if (current.activeDraft != null) {
            persistJournalStore(current.copy(activeDraft = null))
        }
    }

    fun openJournalWithLink(
        link: JournalEntityLink,
        entryType: String = JournalEntryType.STUDY_NOTE.id
    ) {
        _journalLinkPrefill.value = link to entryType
    }

    fun clearJournalLinkPrefill() {
        _journalLinkPrefill.value = null
    }

    fun saveJournalEntry(
        text: String,
        mood: Int,
        tags: List<String>,
        title: String = "",
        entryType: String = JournalEntryType.DAILY_REFLECTION.id,
        links: List<JournalEntityLink> = emptyList(),
        awardReward: Boolean = true,
        toastOverride: String? = null
    ) {
        val validation = JournalHubEngine.validateJournalEntry(text, mood, title)
        if (!validation.ok) {
            showToast(validation.error ?: "Invalid reflection entry.")
            return
        }
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val cleanTags = JournalHubEngine.normalizeTags(tags)
        val entryId = "jr_$now"
        val entry = JournalEntry(
            id = entryId,
            d = today,
            m = validation.clampedMood,
            t = validation.cleanText,
            g = cleanTags
        )
        val meta = JournalHubMetadata(
            entryId = entryId,
            title = validation.cleanTitle,
            entryType = entryType,
            archived = false,
            deletedAtMs = null,
            createdAtMs = now,
            updatedAtMs = now,
            links = links
        )
        updateStateWithRipple(
            toastOverride = toastOverride,
            nowMs = now,
            onCommitted = { _, _ ->
                val latestStore = _journalCompanionStore.value
                persistJournalStore(
                    latestStore.copy(
                        metadataById = latestStore.metadataById + (entryId to meta),
                        activeDraft = null
                    )
                )
            }
        ) { s ->
            val withEntry = s.copy(jr = listOf(entry) + s.jr)
            val actionLabel = validation.cleanTitle.ifBlank {
                JournalEntryType.fromId(entryType).label
            }
            if (!awardReward) {
                EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                    state = s,
                    sourceHub = "reflect",
                    actionTitle = actionLabel,
                    summary = "Saved to Journal Hub",
                    affectedHubs = listOf("reflect", "insights", "today"),
                    xpDelta = 0,
                    coinsDelta = 0,
                    nowMs = now,
                    todayStr = today
                ) { withEntry }
            } else {
                val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                    state = withEntry,
                    kind = RewardActionKind.JOURNAL_ENTRY,
                    rawXp = 20,
                    rawCoins = 2,
                    eventNodeId = "journal",
                    idempotencyKey = null,
                    todayStr = today,
                    nowMs = now
                )
                val withQuest = GamificationAndRewardEngine.recordQuestProgress(
                    state = reward.nextState,
                    questTypes = setOf("reflect"),
                    amount = 1,
                    todayStr = today
                )
                val suffix = GamificationAndRewardEngine.formatRewardSuffix(reward)
                EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                    state = s,
                    sourceHub = "reflect",
                    actionTitle = actionLabel,
                    summary = "Reflection saved $suffix".trim(),
                    affectedHubs = listOf("reflect", "insights", "today", "progression"),
                    xpDelta = reward.xpAwarded,
                    coinsDelta = reward.coinsAwarded,
                    nowMs = now,
                    todayStr = today
                ) { withQuest }
            }
        }
    }

    fun updateJournalEntryContent(
        entryId: String,
        title: String,
        text: String,
        mood: Int,
        entryType: String,
        tags: List<String>,
        links: List<JournalEntityLink>
    ) {
        val validation = JournalHubEngine.validateJournalEntry(text, mood, title)
        if (!validation.ok) {
            showToast(validation.error ?: "Invalid reflection entry.")
            return
        }
        val now = System.currentTimeMillis()
        val cleanTags = JournalHubEngine.normalizeTags(tags)
        updateState(
            toast = "Updated journal entry",
            onCommitted = { _, _ ->
                val latestStore = _journalCompanionStore.value
                val prevMeta = latestStore.metadataById[entryId] ?: JournalHubMetadata(entryId = entryId, createdAtMs = now)
                val nextMeta = prevMeta.copy(
                    title = validation.cleanTitle,
                    entryType = entryType,
                    updatedAtMs = now,
                    links = links
                )
                persistJournalStore(latestStore.copy(metadataById = latestStore.metadataById + (entryId to nextMeta)))
            }
        ) { s ->
            s.copy(
                jr = s.jr.map { j ->
                    if (j.id == entryId) j.copy(m = validation.clampedMood, t = validation.cleanText, g = cleanTags) else j
                }
            )
        }
    }

    fun setJournalArchived(entryId: String, archived: Boolean) {
        val now = System.currentTimeMillis()
        val currentStore = _journalCompanionStore.value
        val prev = currentStore.metadataById[entryId] ?: JournalHubMetadata(entryId = entryId, createdAtMs = now)
        persistJournalStore(
            currentStore.copy(
                metadataById = currentStore.metadataById + (entryId to prev.copy(archived = archived, deletedAtMs = null, updatedAtMs = now))
            )
        )
        showToast(if (archived) "Archived entry" else "Restored from Archive")
    }

    fun moveJournalToTrash(entryId: String) {
        val now = System.currentTimeMillis()
        val currentStore = _journalCompanionStore.value
        val prev = currentStore.metadataById[entryId] ?: JournalHubMetadata(entryId = entryId, createdAtMs = now)
        persistJournalStore(
            currentStore.copy(
                metadataById = currentStore.metadataById + (entryId to prev.copy(deletedAtMs = now, updatedAtMs = now))
            )
        )
        showToast("Moved entry to Trash")
    }

    fun restoreJournalFromTrash(entryId: String) {
        val now = System.currentTimeMillis()
        val currentStore = _journalCompanionStore.value
        val prev = currentStore.metadataById[entryId] ?: JournalHubMetadata(entryId = entryId, createdAtMs = now)
        persistJournalStore(
            currentStore.copy(
                metadataById = currentStore.metadataById + (entryId to prev.copy(deletedAtMs = null, updatedAtMs = now))
            )
        )
        showToast("Restored entry from Trash")
    }

    fun purgeJournalEntry(entryId: String) {
        updateState(
            toast = "Permanently deleted entry",
            onCommitted = { _, _ ->
                val latestStore = _journalCompanionStore.value
                persistJournalStore(latestStore.copy(metadataById = latestStore.metadataById - entryId))
            }
        ) { s ->
            s.copy(jr = s.jr.filterNot { it.id == entryId })
        }
    }

    fun toggleVirtue(virtueKey: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val spec = VirtueEngine.findVirtue(virtueKey)
        val idempotencyKey = "virtue_${virtueKey}_$today"
        var toastText: String? = null
        updateState(
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val outcome = VirtueEngine.toggleVirtueInRecords(s.virtueRecords, today, virtueKey, now)
            val withRecords = s.copy(virtueRecords = outcome.nextRecords)
            if (outcome.newlyUpheld) {
                val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                    state = withRecords,
                    kind = RewardActionKind.VIRTUE_TOGGLE,
                    rawXp = 5,
                    rawCoins = 0,
                    eventNodeId = "virtue_$virtueKey",
                    idempotencyKey = idempotencyKey,
                    todayStr = today,
                    nowMs = now
                )
                val withQuest = GamificationAndRewardEngine.recordQuestProgress(
                    state = reward.nextState,
                    questTypes = setOf("reflect"),
                    amount = 1,
                    todayStr = today
                )
                toastText = "Virtue '${spec.name}' upheld ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
                withQuest
            } else {
                val withoutEv = withRecords.copy(
                    ev = withRecords.ev.filterNot { it.n == "virtue_$virtueKey" && it.d == today }
                )
                val reversed = GamificationAndRewardEngine.reverseAwardedAction(
                    state = withoutEv,
                    kind = RewardActionKind.VIRTUE_TOGGLE,
                    idempotencyKey = idempotencyKey,
                    todayStr = today
                )
                toastText = "Virtue '${spec.name}' unmarked"
                reversed
            }
        }
    }

    fun saveVirtueReflection(eveningReflection: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val trimmed = eveningReflection.trim()
        var toastText: String? = null
        updateState(
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val nextRecords = VirtueEngine.saveVirtueReflectionInRecords(
                records = s.virtueRecords,
                todayStr = today,
                eveningReflection = trimmed,
                nowMs = now
            )
            val base = s.copy(virtueRecords = nextRecords)
            if (trimmed.isNotEmpty()) {
                val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                    state = base,
                    kind = RewardActionKind.VIRTUE_REFLECTION,
                    rawXp = 15,
                    rawCoins = 0,
                    eventNodeId = "virtue_reflection",
                    idempotencyKey = "virtue_refl_$today",
                    todayStr = today,
                    nowMs = now
                )
                val withQuest = if (reward.xpAwarded > 0) {
                    GamificationAndRewardEngine.recordQuestProgress(reward.nextState, setOf("reflect"), 1, today)
                } else reward.nextState
                toastText =
                    if (reward.xpAwarded > 0) "Evening virtue examination saved ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
                    else "Evening virtue examination updated"
                withQuest
            } else {
                toastText = "Evening virtue examination updated"
                base
            }
        }
    }

    fun submitReviewWizard(
        periodType: String,
        winsText: String,
        frictionTags: List<String>,
        frictionNotes: String,
        vitalityRating: Int,
        commitments: String
    ) {
        val today = DateTimeUtils.todayStr()
        val daysBack = if (periodType == "monthly") 30 else 7
        val startDate = DateTimeUtils.daysAgoStr(daysBack)
        val now = System.currentTimeMillis()
        var toastText: String? = null
        updateState(
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val summary: ReviewPeriodSummary = AnalyticsAndReviewEngine.aggregateReviewPeriodData(s, periodType)
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s,
                kind = RewardActionKind.PERIOD_REVIEW,
                rawXp = 50,
                rawCoins = 10,
                eventNodeId = "review_$periodType",
                idempotencyKey = "review_${periodType}_$today",
                todayStr = today,
                nowMs = now
            )
            val entry = WeeklyReviewEntry(
                id = DateTimeUtils.nextUniqueId("rev", now),
                periodType = periodType,
                weekStartDate = startDate,
                weekEndDate = today,
                completedAt = now,
                winsText = winsText,
                frictionTags = frictionTags,
                frictionNotes = frictionNotes,
                xpAwarded = reward.xpAwarded,
                coinsAwarded = reward.coinsAwarded,
                vitalityRating = vitalityRating.coerceIn(1, 5),
                nextPeriodCommitments = commitments,
                summary = summary
            )
            val withQuest = GamificationAndRewardEngine.recordQuestProgress(
                state = reward.nextState.copy(weeklyReviews = listOf(entry) + reward.nextState.weeklyReviews),
                questTypes = setOf("reflect"),
                amount = 1,
                todayStr = today
            )
            toastText = "✨ ${periodType.replaceFirstChar { it.uppercase() }} Review completed ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
            withQuest
        }
    }

    fun logUrgeWave(
        trigger: String,
        preIntensity: Int,
        postIntensity: Int,
        sensations: List<String>,
        contextTags: List<String>,
        want: String,
        choice: String,
        note: String,
        outcome: String,
        durationSeconds: Int
    ) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val resisted = outcome == "SURFED" || outcome == "RESISTED"
        val spec = GamificationAndRewardEngine.baseRewardFor(RewardActionKind.URGE_SURF, flag = resisted)
        var toastText: String? = null
        updateState(
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s,
                kind = RewardActionKind.URGE_SURF,
                rawXp = spec.baseXp,
                rawCoins = spec.baseCoins,
                eventNodeId = "urge_surf",
                idempotencyKey = null,
                todayStr = today,
                nowMs = now
            )
            val item = UrgeItem(
                id = DateTimeUtils.nextUniqueId("urge", now),
                d = today,
                tm = java.time.LocalTime.now().toString().take(5),
                trigger = trigger,
                level = preIntensity,
                want = want,
                choice = choice,
                note = note,
                preIntensity = preIntensity,
                postIntensity = postIntensity,
                somaticSensations = sensations,
                contextTags = contextTags,
                outcomeStatus = outcome,
                durationSeconds = durationSeconds,
                coinsEarned = reward.coinsAwarded,
                xpEarned = reward.xpAwarded
            )
            val withQuest = GamificationAndRewardEngine.recordQuestProgress(
                state = reward.nextState.copy(urges = listOf(item) + reward.nextState.urges),
                questTypes = setOf("reflect"),
                amount = 1,
                todayStr = today
            )
            toastText = "🌊 Urge wave logged ($outcome) ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
            withQuest
        }
    }

    fun addAntiGoal(name: String, triggerCue: String, replacement: String) {
        val today = DateTimeUtils.todayStr()
        updateState(toast = "Anti-goal added") { s ->
            val ag = AntiGoalItem(
                id = DateTimeUtils.nextUniqueId("ag"),
                name = name.trim(),
                triggerCue = triggerCue.trim(),
                replacementAction = replacement.trim(),
                cleanStreakDays = 1,
                lastCleanDate = today
            )
            s.copy(antiGoals = listOf(ag) + s.antiGoals)
        }
    }

    fun incrementAntiGoalCleanDay(id: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        var duplicateName: String? = null
        var toastText: String? = null
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked(
                onCommitted = { _, _ -> toastText?.let { showToast(it) } }
            ) { s ->
                val target = s.antiGoals.firstOrNull { it.id == id } ?: return@updateStateLocked null
                if (target.lastCleanDate == today) {
                    duplicateName = target.name
                    return@updateStateLocked null
                }
                val updated = s.antiGoals.map {
                    if (it.id == id) it.copy(cleanStreakDays = it.cleanStreakDays + 1, lastCleanDate = today) else it
                }
                val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                    state = s.copy(antiGoals = updated),
                    kind = RewardActionKind.ANTIGOAL_CLEAN_DAY,
                    rawXp = 10,
                    rawCoins = 1,
                    eventNodeId = id,
                    idempotencyKey = "antigoal_${id}_$today",
                    todayStr = today,
                    nowMs = now
                )
                toastText = "🛡️ Clean day logged ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
                reward.nextState
            }
            if (committed == null && duplicateName != null) {
                showToast("🛡️ Today's clean day already logged for '$duplicateName'")
            }
        }
    }

    fun logAntiGoalSlip(id: String) {
        updateState(toast = "Slip logged cleanly — reset & reflect") { s ->
            s.copy(
                antiGoals = s.antiGoals.map {
                    if (it.id == id) it.copy(cleanStreakDays = 0, slipsCountToday = it.slipsCountToday + 1) else it
                }
            )
        }
    }

    // === ALARMS, REMINDERS, HORIZON PLANS & FRICTION ===
    fun upsertMultiDayAlarm(alarm: MultiDayAlarm) {
        updateState(rescheduleAlarms = true, toast = "Saved alarm '${alarm.label}'") { s ->
            val existing = s.multiDayAlarms.orEmpty()
            val next = if (existing.any { it.id == alarm.id }) existing.map { if (it.id == alarm.id) alarm else it } else listOf(alarm) + existing
            s.copy(multiDayAlarms = next)
        }
    }

    fun toggleAlarmByEntityId(entityId: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            stateMutationMutex.withLock {
                repository.toggleAlarmByEntityId(entityId, enabled)
                scheduler.cancelAlarm(entityId)
                if (!enabled) {
                    scheduler.clearPendingSnooze(entityId.removePrefix("mda:").removePrefix("rm:"))
                }
                scheduler.scheduleAllFromRoom()
                refreshAlarmHealthInternal()
                showToast(if (enabled) "Alarm armed" else "Alarm paused")
            }
        }
    }

    fun deleteAlarmByEntityId(entityId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            stateMutationMutex.withLock {
                scheduler.cancelAlarm(entityId)
                scheduler.clearPendingSnooze(entityId.removePrefix("mda:").removePrefix("rm:"))
                repository.deleteAlarmByEntityId(entityId)
                scheduler.scheduleAllFromRoom()
                refreshAlarmHealthInternal()
                showToast("Alarm deleted")
            }
        }
    }

    fun addQuickAlert(alert: AlertItem) {
        updateState(rescheduleAlarms = true, toast = "Saved alert '${alert.n}'") { s ->
            s.copy(rm = listOf(alert) + s.rm)
        }
    }

    fun toggleQuickAlertDeliveryMode(alertId: String, hardMode: Boolean) {
        val mode = if (hardMode) "hard" else "normal"
        updateState(
            rescheduleAlarms = true,
            toast = if (hardMode) "Alert set to Full-Screen Hard Alarm" else "Alert set to Standard Notification"
        ) { s ->
            s.copy(rm = s.rm.map { if (it.id == alertId) it.copy(deliveryMode = mode) else it })
        }
    }

    fun toggleQuickAlertActive(alertId: String, active: Boolean) {
        updateState(
            rescheduleAlarms = true,
            toast = if (active) "Alert active" else "Alert paused"
        ) { s ->
            s.copy(rm = s.rm.map { if (it.id == alertId) it.copy(active = active) else it })
        }
    }

    fun buildAlarmDiagnosticLogText(): String {
        return scheduler.buildDiagnosticReportText(_alarmHealth.value, alarmEvents.value)
    }

    fun updateAdaptiveSettings(allowHardAlarms: Boolean, defaultDeliveryMode: String, quietStart: String, quietEnd: String) {
        updateState(rescheduleAlarms = true, toast = "Updated delivery & quiet-hours settings") { s ->
            val base = s.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
            s.copy(
                adaptiveReminderSettings = base.copy(
                    allowHardAlarms = allowHardAlarms,
                    defaultDeliveryMode = defaultDeliveryMode,
                    quietHoursStart = quietStart,
                    quietHoursEnd = quietEnd
                )
            )
        }
    }

    fun toggleAdaptiveSoundEnabled() {
        updateState(rescheduleAlarms = true) { s ->
            val base = s.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
            s.copy(adaptiveReminderSettings = base.copy(soundEnabled = !base.soundEnabled))
        }
    }

    fun updateAdaptiveChannels(channels: AdaptiveReminderChannels) {
        updateState(rescheduleAlarms = true) { s ->
            val base = s.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
            s.copy(adaptiveReminderSettings = base.copy(channels = channels))
        }
    }

    fun snoozeAdaptiveReminder(reminderId: String, minutes: Int = 30) {
        val until = System.currentTimeMillis() + minutes * 60_000L
        updateState(toast = "Snoozed reminder for ${minutes}m") { s ->
            val base = s.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
            s.copy(adaptiveReminderSettings = base.copy(snoozedUntil = base.snoozedUntil + (reminderId to until)))
        }
    }

    fun dismissAdaptiveReminderToday(reminderId: String) {
        val today = DateTimeUtils.todayStr()
        updateState(toast = "Dismissed for today") { s ->
            val base = s.adaptiveReminderSettings ?: AdaptiveReminderEngine.DEFAULT_SETTINGS
            s.copy(adaptiveReminderSettings = base.copy(dismissedToday = base.dismissedToday + (reminderId to today)))
        }
    }

    fun addFutureHorizonPlan(plan: FutureHorizonPlan) {
        updateState(rescheduleAlarms = true, toast = "Saved Future Horizon plan '${plan.title}'") { s ->
            val curr = s.futureHorizonPlans.orEmpty()
            val next = if (curr.any { it.id == plan.id }) curr.map { if (it.id == plan.id) plan else it } else listOf(plan) + curr
            s.copy(futureHorizonPlans = next)
        }
    }

    fun toggleFutureChecklistItem(planId: String, itemId: String) {
        updateState { s ->
            s.copy(futureHorizonPlans = s.futureHorizonPlans.orEmpty().map { p ->
                if (p.id == planId) {
                    p.copy(checklistItems = p.checklistItems.map { c ->
                        if (c.id == itemId) c.copy(completed = !c.completed) else c
                    })
                } else p
            })
        }
    }

    fun deleteFutureHorizonPlan(planId: String) {
        updateState(rescheduleAlarms = true, toast = "Horizon plan removed") { s ->
            s.copy(futureHorizonPlans = s.futureHorizonPlans.orEmpty().filterNot { it.id == planId })
        }
    }

    fun logFrictionReason(taskId: String, taskTitle: String, reason: String, note: String?) {
        val now = System.currentTimeMillis()
        updateState(toast = "Friction logged without judgment") { s ->
            val entry = FrictionLogEntry(
                id = DateTimeUtils.nextUniqueId("fric", now),
                taskId = taskId,
                taskTitle = taskTitle,
                reason = reason,
                note = note?.takeIf { it.isNotBlank() },
                customNote = note?.takeIf { it.isNotBlank() },
                timestamp = now,
                actionTaken = "pause"
            )
            s.copy(frictionLogs = listOf(entry) + s.frictionLogs.orEmpty())
        }
    }

    // === LIFE SYSTEMS (ZERO ALARM MUTATION; DELEGATES PRACTICE COMPLETION) ===
    fun upsertLifeSystem(system: LifeSystem) {
        val now = System.currentTimeMillis()
        val normalized = LifeSystemEngine.normalizeLifeSystem(
            system.copy(updatedAt = now, createdAt = if (system.createdAt > 0L) system.createdAt else now),
            nowMs = now
        )
        updateState(toast = "Saved system '${normalized.name}'") { s ->
            val curr = s.systems.orEmpty()
            val exists = curr.any { it.id == normalized.id }
            val next = if (exists) curr.map { if (it.id == normalized.id) normalized else it } else listOf(normalized) + curr
            s.copy(systems = next)
        }
    }

    fun pauseLifeSystem(systemId: String, reason: String? = "rest", note: String? = null) {
        val now = System.currentTimeMillis()
        updateState(toast = "System paused safely without penalty") { s ->
            s.copy(
                systems = s.systems.orEmpty().map { sys ->
                    if (sys.id == systemId) {
                        sys.copy(
                            status = "paused",
                            pausedReason = reason ?: "rest",
                            pausedNote = note?.trim()?.takeIf { it.isNotEmpty() },
                            updatedAt = now
                        )
                    } else sys
                }
            )
        }
    }

    fun resumeLifeSystem(systemId: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "System resumed") { s ->
            s.copy(
                systems = s.systems.orEmpty().map { sys ->
                    if (sys.id == systemId) {
                        sys.copy(
                            status = "active",
                            pausedReason = null,
                            pausedNote = null,
                            updatedAt = now
                        )
                    } else sys
                }
            )
        }
    }

    fun archiveLifeSystem(systemId: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "System archived") { s ->
            s.copy(
                systems = s.systems.orEmpty().map { sys ->
                    if (sys.id == systemId) {
                        sys.copy(status = "archived", isVisibleToday = false, updatedAt = now)
                    } else sys
                }
            )
        }
    }

    fun deleteLifeSystem(systemId: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "System removed") { s ->
            EntityRelationEngine.deleteLifeSystemAndCascade(s, systemId, now)
        }
    }

    fun executeLifeSystemAction(systemId: String, level: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(nowMs = now) { s ->
            EcosystemCascadeAndUndoEngine.applyLifeSystemActionCascade(
                state = s,
                systemId = systemId,
                level = level,
                nowMs = now,
                todayStr = today
            )
        }
    }

    fun restoreLifeSystem(systemId: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "System restored") { s ->
            s.copy(
                systems = s.systems.orEmpty().map { sys ->
                    if (sys.id == systemId) {
                        sys.copy(status = "active", pausedReason = null, pausedNote = null, isVisibleToday = true, updatedAt = now)
                    } else sys
                }
            )
        }
    }

    fun recordLifeSystemReview(
        systemId: String,
        updatedMinTitle: String? = null,
        updatedTrigger: String? = null,
        updatedRecoveryAction: String? = null,
        nextPrompt: String? = null
    ) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        var toastText: String? = null
        updateState(
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val nextSystems = s.systems.orEmpty().map { sys ->
                if (sys.id == systemId) {
                    LifeSystemEngine.applySystemReviewUpdate(
                        system = sys,
                        updatedMinTitle = updatedMinTitle,
                        updatedTrigger = updatedTrigger,
                        updatedRecoveryAction = updatedRecoveryAction,
                        nextPrompt = nextPrompt,
                        todayStr = today,
                        nowMs = now
                    )
                } else sys
            }
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s.copy(systems = nextSystems),
                kind = RewardActionKind.LIFE_SYSTEM_REVIEW,
                rawXp = 15,
                rawCoins = 3,
                eventNodeId = "sys_review_$systemId",
                idempotencyKey = "sys_rev_${systemId}_$today",
                todayStr = today,
                nowMs = now
            )
            toastText = "Saved system review ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
            reward.nextState
        }
    }

    fun completeWeeklySystemsReviewSession(
        reviewedSystemIds: List<String>,
        winsText: String,
        frictionNotes: String,
        commitmentsText: String = ""
    ) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val weekStart = LifeSystemEngine.getWeekMondayForDate(today)
        val weekEnd = DateTimeUtils.addDays(weekStart, 6)
        var toastText: String? = null
        updateState(
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val reviewedSet = reviewedSystemIds.toSet()
            val nextSystems = s.systems.orEmpty().map { sys ->
                if (sys.id in reviewedSet || (reviewedSet.isEmpty() && sys.status == "active")) {
                    LifeSystemEngine.applySystemReviewUpdate(system = sys, todayStr = today, nowMs = now)
                } else sys
            }
            val reward = GamificationAndRewardEngine.evaluateAndApplyReward(
                state = s.copy(systems = nextSystems),
                kind = RewardActionKind.LIFE_SYSTEM_WEEKLY_REVIEW,
                rawXp = 25,
                rawCoins = 5,
                eventNodeId = "sys_weekly_review",
                idempotencyKey = "sys_wkrev_$weekStart",
                todayStr = today,
                nowMs = now
            )
            val entry = WeeklyReviewEntry(
                id = DateTimeUtils.nextUniqueId("sys_wkrev", now),
                periodType = "weekly",
                weekStartDate = weekStart,
                weekEndDate = weekEnd,
                completedAt = now,
                winsText = winsText.trim().ifBlank { "Reviewed active Life Systems rhythm." },
                frictionTags = listOf("life_systems"),
                frictionNotes = frictionNotes.trim(),
                xpAwarded = reward.xpAwarded,
                nextPeriodCommitments = commitmentsText.trim().takeIf { it.isNotEmpty() },
                coinsAwarded = reward.coinsAwarded
            )
            toastText = "Weekly Life Systems review logged ${GamificationAndRewardEngine.formatRewardSuffix(reward)}"
            reward.nextState.copy(weeklyReviews = reward.nextState.weeklyReviews + entry)
        }
    }

    fun scheduleLifeSystemTimeBlock(
        systemId: String,
        dateStr: String,
        placement: com.selfcarehero.nativeapp.domain.QuickPlacement,
        scheduledTimeOverride: String? = null,
        durationMinutes: Int = 25
    ): String? {
        val sys = appState.value.systems.orEmpty().firstOrNull { it.id == systemId } ?: return null
        val today = DateTimeUtils.todayStr()
        val nowMs = System.currentTimeMillis()
        val nowMinutes = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
        val input = LifeSystemEngine.buildSuggestedTimeBlockInput(
            system = sys,
            targetDateStr = dateStr.ifBlank { today },
            placement = placement,
            scheduledTimeOverride = scheduledTimeOverride,
            durationMinutes = durationMinutes
        )
        val preview = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = TimeBlockingEngine.syncTimeBlockingFromAppState(appState.value).tasks,
            input = input,
            todayStr = today,
            nowMinutes = nowMinutes,
            nowMs = nowMs
        )
        var toastText: String? = null
        // Keep alarms untouched unless user explicitly adds a reminder in Time Blocking
        updateState(
            rescheduleAlarms = false,
            onCommitted = { _, _ -> toastText?.let { showToast(it) } }
        ) { s ->
            val liveSys = s.systems.orEmpty().firstOrNull { it.id == systemId } ?: return@updateState s
            val liveInput = LifeSystemEngine.buildSuggestedTimeBlockInput(
                system = liveSys,
                targetDateStr = dateStr.ifBlank { today },
                placement = placement,
                scheduledTimeOverride = scheduledTimeOverride,
                durationMinutes = durationMinutes
            )
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val liveRes = TimeBlockLifecycleEngine.createTimeBlockTask(
                existingTasks = tbState.tasks,
                input = liveInput,
                todayStr = today,
                nowMinutes = nowMinutes,
                nowMs = nowMs
            )
            val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = liveRes.tasks), s, nowMs)
            val updatedSystems = synced.systems.orEmpty().map { item ->
                if (item.id == systemId) {
                    item.copy(
                        linkedTimeBlockIds = (item.linkedTimeBlockIds + liveRes.created.id).distinct(),
                        updatedAt = nowMs
                    )
                } else item
            }
            val liveSlotLabel = if (liveRes.created.inTimeline && liveRes.created.scheduledTime.isNotBlank()) {
                "at ${liveRes.created.scheduledTime} (${liveRes.created.date})"
            } else {
                "to Time Blocking pool"
            }
            toastText = "Scheduled '${liveSys.name}' $liveSlotLabel"
            synced.copy(systems = updatedSystems)
        }
        return preview.created.id
    }

    // === UNIVERSAL QUICK ADD ===
    fun submitQuickAdd(
        kind: String, // 'inbox' | 'task' | 'timeblock' | 'goal' | 'habit' | 'skill' | 'learning' | 'journal' | 'experience' | 'reminder' | 'exploration'
        title: String,
        categoryOrPillar: String,
        durationMinutes: Int,
        startTime: String,
        dateStr: String
    ) {
        if (title.isBlank()) return
        if (kind == "inbox") {
            submitCapture(title, categoryOrPillar.ifBlank { CaptureInboxEngine.KIND_UNSORTED })
            return
        }
        val cleanTitle = title.trim()
        val now = System.currentTimeMillis()
        val toastLabel = when (kind) {
            "timeblock" -> "time block"
            "learning" -> "learning note"
            "journal" -> "journal entry"
            "experience" -> "experience"
            "reminder" -> "reminder"
            else -> kind
        }
        updateState(rescheduleAlarms = kind == "timeblock" || kind == "reminder", toast = "Created $toastLabel '$cleanTitle'") { s ->
            when (kind) {
                "timeblock" -> {
                    val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
                    val placement = if (startTime.isNotBlank()) QuickPlacement.SPECIFIC_TIME else QuickPlacement.UNSCHEDULED
                    val createdRes = TimeBlockLifecycleEngine.createTimeBlockTask(
                        existingTasks = tbState.tasks,
                        input = QuickCreateBlockInput(
                            title = cleanTitle,
                            date = dateStr,
                            durationMinutes = durationMinutes.coerceIn(5, 480),
                            placement = placement,
                            startTime = startTime.takeIf { it.isNotBlank() },
                            category = categoryOrPillar
                        ),
                        todayStr = DateTimeUtils.todayStr(),
                        nowMinutes = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
                        nowMs = now
                    )
                    TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = createdRes.tasks), s, now)
                }
                "task" -> {
                    val (task, tb) = RelationshipEngine.createQuickAddTask(
                        QuickAddTaskParams(
                            title = cleanTitle,
                            pillar = categoryOrPillar,
                            estimatedDurationMinutes = durationMinutes,
                            scheduledDate = dateStr
                        ),
                        nowMs = now
                    )
                    s.copy(
                        connectedTasks = s.connectedTasks.orEmpty() + task,
                        connectedTimeBlocks = if (tb != null) s.connectedTimeBlocks.orEmpty() + tb else s.connectedTimeBlocks
                    )
                }
                "goal" -> {
                    val goal = RelationshipEngine.createQuickAddGoal(
                        QuickAddGoalParams(title = cleanTitle, pillar = categoryOrPillar),
                        nowMs = now
                    )
                    s.copy(connectedGoals = s.connectedGoals.orEmpty() + goal)
                }
                "learning" -> {
                    val item = LearnedItem(
                        id = DateTimeUtils.nextUniqueId("li", now),
                        title = cleanTitle,
                        pillarId = categoryOrPillar,
                        category = categoryOrPillar,
                        takeaway = cleanTitle,
                        nextReviewDate = dateStr,
                        createdAt = now,
                        updatedAt = now
                    )
                    s.copy(learnedItems = listOf(item) + s.learnedItems.orEmpty())
                }
                "journal" -> {
                    val entry = JournalEntry(
                        id = DateTimeUtils.nextUniqueId("jr", now),
                        d = dateStr,
                        m = 3,
                        t = cleanTitle,
                        g = listOf(categoryOrPillar).filter { it.isNotBlank() }
                    )
                    s.copy(jr = listOf(entry) + s.jr)
                }
                "experience" -> {
                    val moment = GoodDeedEntry(
                        id = DateTimeUtils.nextUniqueId("exp_moment", now),
                        d = dateStr,
                        tm = startTime.ifBlank { DateTimeUtils.nowTimeStr() },
                        target = if (categoryOrPillar == "care") "others" else "self",
                        text = cleanTitle
                    )
                    s.copy(goodDeeds = listOf(moment) + s.goodDeeds)
                }
                "reminder" -> {
                    val alertTime = startTime.takeIf { it.isNotBlank() } ?: "09:00"
                    val alert = AlertItem(
                        id = DateTimeUtils.nextUniqueId("rm", now),
                        n = cleanTitle,
                        icon = "🔔",
                        type = "custom",
                        active = true,
                        tm = alertTime,
                        times = listOf(alertTime),
                        deliveryMode = "normal"
                    )
                    s.copy(rm = listOf(alert) + s.rm)
                }
                "exploration" -> {
                    val item = ExplorationItem(id = DateTimeUtils.nextUniqueId("exp", now), title = cleanTitle, createdAt = now, updatedAt = now)
                    s.copy(explorationItems = listOf(item) + s.explorationItems.orEmpty())
                }
                else -> {
                    val parentPillar = s.nodes.firstOrNull { it.p == "0" && (it.id == categoryOrPillar || it.n.contains(categoryOrPillar, true)) }?.id
                        ?: s.nodes.firstOrNull { it.p == "0" }?.id
                        ?: "learn"
                    val node = NodeItem(
                        id = DateTimeUtils.nextUniqueId("n", now),
                        p = parentPillar,
                        e = if (kind == "skill") "🌱" else "✨",
                        n = cleanTitle,
                        k = "check",
                        g = 1,
                        nature = if (kind == "skill") "skill" else "habit",
                        routineTime = "anytime"
                    )
                    s.copy(nodes = s.nodes + node)
                }
            }
        }
    }

    // === GLOBAL CAPTURE INBOX (durable, local-first, canonical conversions) ===

    fun submitCapture(
        text: String,
        kindHint: String = CaptureInboxEngine.KIND_UNSORTED
    ) {
        runCaptureMutation { state ->
            CaptureInboxEngine.addCapture(
                state = state,
                text = text,
                kindHint = kindHint,
                sourceSurface = "quick_add"
            )
        }
    }

    fun reclassifyCapture(captureId: String, kindHint: String) {
        runCaptureMutation { state ->
            CaptureInboxEngine.reclassify(state = state, captureId = captureId, kindHint = kindHint)
        }
    }

    fun convertCaptureToTask(captureId: String) {
        val today = DateTimeUtils.todayStr()
        runCaptureMutation { state ->
            CaptureInboxEngine.convertToTask(state = state, captureId = captureId, dateStr = today)
        }
    }

    fun convertCaptureToGoal(captureId: String) {
        runCaptureMutation { state ->
            CaptureInboxEngine.convertToGoal(state = state, captureId = captureId)
        }
    }

    fun convertCaptureToNote(captureId: String) {
        val today = DateTimeUtils.todayStr()
        runCaptureMutation { state ->
            CaptureInboxEngine.convertToNote(state = state, captureId = captureId, dateStr = today)
        }
    }

    fun archiveCapture(captureId: String) {
        runCaptureMutation { state ->
            CaptureInboxEngine.archive(state = state, captureId = captureId)
        }
    }

    fun trashCapture(captureId: String) {
        runCaptureMutation { state ->
            CaptureInboxEngine.trash(state = state, captureId = captureId)
        }
    }

    fun restoreCapture(captureId: String) {
        runCaptureMutation { state ->
            CaptureInboxEngine.restore(state = state, captureId = captureId)
        }
    }

    fun deleteCapturePermanently(captureId: String) {
        // Runs against the latest committed state inside updateStateLocked so a stale UI copy can
        // never remove a capture that was converted after the screen rendered.
        runCaptureMutation { state ->
            CaptureInboxEngine.deletePermanently(state = state, captureId = captureId)
        }
    }

    private fun runCaptureMutation(
        mutation: (AppState) -> CaptureInboxMutation
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            var outcome: CaptureInboxMutation? = null
            // transform returns null when the pure engine rejects the mutation;
            // updateStateLocked then leaves the committed state untouched.
            val committed = updateStateLocked { state ->
                val result = mutation(state)
                outcome = result
                result.nextState
            }
            val result = outcome ?: return@launch
            if (committed != null && committed.first != committed.second) {
                showToast(result.message)
            } else if (result.nextState == null) {
                showToast(result.message)
            }
        }
    }

    // === SETTINGS, REWARDS STORE, QUESTS, CONTRACTS, PIN, CLEANUP & SAF BACKUP ===
    fun redeemReward(rewardId: String, note: String? = null) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        var toastText: String? = null
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked { s ->
                val res = GamificationAndRewardEngine.redeemReward(
                    state = s,
                    rewardId = rewardId,
                    nowMs = now,
                    todayStr = today,
                    note = note
                )
                toastText = res.message
                if (res.nextState == s) null else res.nextState
            }
            val msg = toastText
            if (msg != null && (committed != null || msg.isNotBlank())) {
                if (committed == null && msg.startsWith("Could not")) return@launch
                showToast(msg)
            }
        }
    }

    fun saveCustomReward(
        id: String?,
        title: String,
        cost: Int,
        icon: String,
        description: String?,
        category: String,
        cooldownHours: Int
    ) {
        val now = System.currentTimeMillis()
        var toastText: String? = null
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked { s ->
                val res = GamificationAndRewardEngine.saveRewardItem(
                    state = s,
                    id = id,
                    title = title,
                    cost = cost,
                    icon = icon,
                    description = description,
                    category = category,
                    cooldownHours = cooldownHours,
                    nowMs = now
                )
                toastText = res.message
                if (res.nextState == s) null else res.nextState
            }
            if (committed != null || toastText != null) {
                toastText?.let { showToast(it) }
            }
        }
    }

    fun deleteReward(rewardId: String) {
        var toastText: String? = null
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked { s ->
                val res = GamificationAndRewardEngine.deleteRewardItem(s, rewardId)
                toastText = res.message
                if (res.nextState == s) null else res.nextState
            }
            if (committed != null || toastText != null) {
                toastText?.let { showToast(it) }
            }
        }
    }

    fun buyRestDayShield(costCoins: Int = 15) {
        var rejectedToast: String? = null
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked(toast = "🛡️ Acquired +1 Rest-Day Shield Token! (-$costCoins 🪙)") { s ->
                if (s.coins < costCoins) {
                    rejectedToast = "Need ${costCoins - s.coins} more coins for a Rest-Day Shield"
                    null
                } else {
                    s.copy(coins = s.coins - costCoins, restDayTokens = s.restDayTokens + 1)
                }
            }
            if (committed == null && rejectedToast != null) {
                rejectedToast?.let { showToast(it) }
            }
        }
    }

    fun claimWeeklyQuest(questId: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        var toastText: String? = null
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked { s ->
                val res = GamificationAndRewardEngine.claimWeeklyQuest(
                    state = s,
                    questId = questId,
                    nowMs = now,
                    todayStr = today
                )
                toastText = res.message
                if (res.nextState == s) null else res.nextState
            }
            if (committed != null || toastText != null) {
                toastText?.let { showToast(it) }
            }
        }
    }

    fun createHabitContract(habitId: String, targetDays: Int = 7, stakedCoins: Int = 10) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        var toastText: String? = null
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked { s ->
                val res = GamificationAndRewardEngine.createHabitContract(
                    state = s,
                    habitId = habitId,
                    targetDays = targetDays,
                    stakedCoins = stakedCoins,
                    todayStr = today,
                    nowMs = now
                )
                toastText = res.message
                if (res.nextState == s) null else res.nextState
            }
            if (committed != null || toastText != null) {
                toastText?.let { showToast(it) }
            }
        }
    }

    fun cancelHabitContract(contractId: String) {
        var toastText: String? = null
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked { s ->
                val res = GamificationAndRewardEngine.cancelHabitContract(s, contractId)
                toastText = res.message
                if (res.nextState == s) null else res.nextState
            }
            if (committed != null || toastText != null) {
                toastText?.let { showToast(it) }
            }
        }
    }

    fun updateDailyXpCaps(softCap: Int, hardCap: Int) {
        val safeSoft = softCap.coerceIn(60, 600)
        val safeHard = hardCap.coerceIn(safeSoft + 50, 1200)
        updateState(toast = "Updated daily pacing caps ($safeSoft soft / $safeHard hard XP)") { s ->
            s.copy(dailyXpSoftCap = safeSoft, dailyXpHardCap = safeHard)
        }
    }

    fun saveWorkoutWeeklySplit(split: Map<String, String>) {
        val serialized = split.entries.joinToString(",") { "${it.key}:${it.value}" }
        updateState(toast = "Saved weekly workout split") { s ->
            val nextSettings = buildJsonObject {
                s.userSettings?.forEach { (k, v) ->
                    if (k != "workoutSplit") put(k, v)
                }
                put("workoutSplit", JsonPrimitive(serialized))
            }
            s.copy(userSettings = nextSettings)
        }
    }

    fun saveProfile(name: String, coreStatement: String, sprintTitle: String, avatarPath: String? = null) {
        val currentPreset = prefs.value.stylePreset
        val previousAvatar = prefs.value.userAvatarPath
        val resolvedAvatar = avatarPath?.trim() ?: previousAvatar
        val toastMsg = if (resolvedAvatar.isBlank() && previousAvatar.isNotBlank()) "Custom icon removed & profile saved" else "Profile & Identity Compass saved"
        viewModelScope.launch(Dispatchers.IO) {
            val committed = updateStateLocked(toast = toastMsg) { s ->
                s.copy(
                    userSettings = buildJsonObject {
                        s.userSettings?.forEach { (k, v) ->
                            if (k != "name" && k != "avatarPath") put(k, v)
                        }
                        put("name", JsonPrimitive(name.trim()))
                        if (resolvedAvatar.isNotBlank()) {
                            put("avatarPath", JsonPrimitive(resolvedAvatar))
                        }
                    },
                    identityCompass = buildJsonObject { put("coreStatement", JsonPrimitive(coreStatement.trim())) },
                    sprintGoal = buildJsonObject { put("title", JsonPrimitive(sprintTitle.trim())) }
                )
            }
            if (committed != null) {
                repository.settingsStore.setProfileAndTheme(name, currentPreset, resolvedAvatar)
                if (previousAvatar.isNotBlank() && previousAvatar != resolvedAvatar) {
                    runCatching { java.io.File(previousAvatar).takeIf { it.exists() }?.delete() }
                }
            }
        }
    }

    fun updateThemePersonalization(nextTheme: ThemePersonalizationSettings) {
        val presetName = nextTheme.activePreset ?: nextTheme.preset ?: "ink_ember_default"
        updateState(
            toast = "Updated theme ($presetName)",
            onCommitted = { _, _ ->
                repository.settingsStore.setProfileAndTheme(prefs.value.userName, presetName)
            }
        ) { s ->
            s.copy(themePersonalization = nextTheme)
        }
    }

    fun setScreenLayoutOverride(screenId: String, preset: String?, density: String? = null) {
        updateState(toast = "Updated screen override for $screenId") { s ->
            val current = s.themePersonalization ?: ThemePersonalizationSettings()
            val nextOverrides = current.screenOverrides.orEmpty().toMutableMap()
            nextOverrides[screenId] = ScreenThemeOverride(preset = preset, density = density)
            s.copy(themePersonalization = current.copy(screenOverrides = nextOverrides))
        }
    }

    fun clearScreenLayoutOverride(screenId: String) {
        updateState(toast = "Cleared screen override for $screenId") { s ->
            val current = s.themePersonalization ?: ThemePersonalizationSettings()
            val nextOverrides = current.screenOverrides.orEmpty().toMutableMap()
            nextOverrides.remove(screenId)
            s.copy(themePersonalization = current.copy(screenOverrides = nextOverrides))
        }
    }

    fun upsertSharedTag(name: String, colorHex: String, scope: String = "universal") {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val now = System.currentTimeMillis()
        updateState(toast = "🏷️ Tag '$cleanName' saved") { s ->
            val existing = s.sharedTags.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
            val nextList = if (existing != null) {
                s.sharedTags.map {
                    if (it.id == existing.id) it.copy(name = cleanName, color = colorHex, scope = scope) else it
                }
            } else {
                s.sharedTags + SharedTag(
                    id = DateTimeUtils.nextUniqueId("tag", now),
                    name = cleanName,
                    color = colorHex,
                    scope = scope,
                    createdAt = now
                )
            }
            s.copy(sharedTags = nextList)
        }
    }

    fun deleteSharedTag(tagId: String) {
        updateState(toast = "Removed tag") { s ->
            s.copy(sharedTags = s.sharedTags.filterNot { it.id == tagId })
        }
    }

    fun savePinConfiguration(
        rawPin: String,
        lockAppLaunch: Boolean,
        lockJournal: Boolean,
        lockUrges: Boolean,
        lockReviews: Boolean,
        biometricEnabled: Boolean = false
    ) {
        val cleanPin = rawPin.trim()
        if (cleanPin.isNotEmpty() && (cleanPin.length != 4 || !cleanPin.all { it.isDigit() })) {
            showToast("PIN must be exactly 4 digits (or leave blank to disable).")
            return
        }
        val enabled = cleanPin.length == 4
        viewModelScope.launch(Dispatchers.Default) {
            val hash = if (enabled) com.selfcarehero.nativeapp.domain.PinSecurity.hashPin(cleanPin) else ""
            val committed = withContext(Dispatchers.IO) {
                updateStateLocked(toast = if (enabled) "🔐 Salted PBKDF2 PIN lock saved" else "PIN protection disabled") { s ->
                    s.copy(
                        pinLockEnabled = enabled,
                        pinHash = hash,
                        lockAppLaunch = enabled && lockAppLaunch,
                        lockJournal = enabled && lockJournal,
                        lockUrges = enabled && lockUrges,
                        lockReviews = enabled && lockReviews,
                        biometricUnlockEnabled = enabled && biometricEnabled
                    )
                }
            }
            if (committed != null) {
                withContext(Dispatchers.IO) {
                    repository.settingsStore.setPin(
                        rawPin = if (enabled) cleanPin else "",
                        lockApp = lockAppLaunch,
                        lockJournal = lockJournal,
                        lockUrges = lockUrges,
                        lockReviews = lockReviews,
                        biometricEnabled = biometricEnabled,
                        precomputedHash = hash
                    )
                }
            }
        }
    }

    fun clearDemoAndPlaceholders() {
        val now = System.currentTimeMillis()
        updateState(rescheduleAlarms = true, toast = "Cleared placeholder/sample items cleanly") { s ->
            EntityRelationEngine.clearPlaceholdersAndCascade(s, now)
        }
    }

    fun performFactoryReset() {
        viewModelScope.launch(Dispatchers.IO) {
            stateMutationMutex.withLock {
                val previousAvatarPath = prefs.value.userAvatarPath
                val fresh = SeedDataFactory.createInitialState()
                val persistResult = runCatching {
                    repository.withStateLock {
                        repository.persistFullState(fresh)
                    }
                }
                if (persistResult.isFailure) {
                    val reason = persistResult.exceptionOrNull()?.message ?: "storage error"
                    showToast("Factory reset aborted — could not write starter state ($reason)")
                    return@withLock
                }
                _stateLoadError.value = null
                scheduler.clearAllPendingSnoozes()
                val companionResetFailures = companionStoreMutex.withLock {
                    companionStoreDecryptBlockedKeys.clear()
                    journalWriteSeq.incrementAndGet()
                    videoWriteSeq.incrementAndGet()
                    cloudSessionWriteSeq.incrementAndGet()
                    manualSessionWriteSeq.incrementAndGet()
                    agentVaultWriteSeq.incrementAndGet()
                    _journalCompanionStore.value = JournalCompanionStoreSnapshot()
                    _videoProgressMap.value = emptyMap()
                    _cloudAiSession.value = CloudAiHubSessionState()
                    _cloudCatalog.value = CloudAiHubEngine.defaultCatalog()
                    _manualAiSession.value = ManualAiHandoffSessionState()
                    _manualAiLastParseErrors.value = emptyList()
                    _manualAiRepairPrompt.value = null
                    activeAgentRunId.incrementAndGet()
                    activeAgentCancelFlag.set(true)
                    activeAgentJob?.cancel()
                    activeAgentJob = null
                    _agentVault.value = AiAgentVaultStore()
                    _agentBusy.value = false
                    _agentErrorBanner.value = null
                    var resetFailures = 0
                    CompanionStorageContract.ALL_COMPANION_KEYS.forEach { key ->
                        runCatching { repository.deleteCompanionStore(key) }
                            .onFailure {
                                resetFailures += 1
                                logSanitizedWarning("factoryReset_deleteCompanion", it)
                            }
                    }
                    runCatching { repository.deleteCompanionStore("cairn_ai_agent_vault_json") }
                        .onFailure {
                            resetFailures += 1
                            logSanitizedWarning("factoryReset_deleteAgentVault", it)
                        }
                    runCatching {
                        val editor = companionPrefs.edit()
                        CompanionStorageContract.ALL_COMPANION_KEYS.forEach { editor.remove(it) }
                        editor.commit()
                    }.onFailure {
                        resetFailures += 1
                        logSanitizedWarning("factoryReset_clearLegacyPrefs", it)
                    }
                    resetFailures
                }
                _mindMapUndoStack.value = emptyList()
                synchronized(_ecosystemUndoSnapshots) { _ecosystemUndoSnapshots.clear() }
                _activeRippleToast.value = null
                syncMonotonicAnchor(null)
                lastTimerFinalizeSessionId = null
                if (previousAvatarPath.isNotBlank()) {
                    runCatching {
                        val appFilesDir = getApplication<Application>().filesDir.canonicalFile
                        val avatarFile = java.io.File(previousAvatarPath).canonicalFile
                        if (avatarFile.path.startsWith(appFilesDir.path + java.io.File.separator) && avatarFile.exists()) {
                            avatarFile.delete()
                        }
                    }.onFailure {
                        logSanitizedWarning("factoryReset_deleteAvatar", it)
                    }
                }
                var criticalResetFailures = 0
                runCatching {
                    repository.settingsStore.resetToDefaults(fresh)
                }.onFailure {
                    criticalResetFailures += 1
                    logSanitizedWarning("factoryReset_settings", it)
                }
                _isUnlocked.value = false
                runCatching { safManager.clearPreImportRestorePoint() }
                    .onFailure { logSanitizedWarning("factoryReset_clearRestorePoint", it) }
                _preImportRestorePointMs.value = null
                runCatching { com.selfcarehero.nativeapp.domain.LocalCrashReporter.clearCrashLog(getApplication<Application>()) }
                    .onFailure { logSanitizedWarning("factoryReset_clearCrashLog", it) }
                _crashReport.value = null
                scheduler.scheduleAllFromRoom()
                refreshAlarmHealthInternal()
                sendWidgetUpdateBroadcast()
                val totalResetIssues = companionResetFailures + criticalResetFailures
                if (totalResetIssues > 0) {
                    showToast("Factory reset partially completed ($totalResetIssues storage error(s)); retry before handoff")
                } else {
                    showToast("Reset to clean Cairn starter state")
                }
            }
        }
    }

    fun previewSafImportFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            safManager.readUtf8FromUri(uri).onSuccess { jsonText ->
                val validation = repository.previewImportJson(jsonText)
                _pendingImportPreview.value = validation
                showToast(if (validation.valid) "Parsed ${validation.sourceFormat}" else "Rejected: ${validation.error}")
            }.onFailure { err ->
                showToast("Read failed: ${err.message}")
            }
        }
    }

    fun exportSafBackupToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = buildUnifiedExportJson()
                safManager.writeUtf8ToUri(uri, json).getOrThrow()
            }.onSuccess { bytes ->
                showToast("📥 Backup saved ($bytes bytes). Keep the file somewhere safe.")
            }.onFailure { err ->
                showToast("Export failed: ${err.message ?: "unable to read vault"}")
            }
        }
    }

    fun exportEncryptedArchiveToUri(uri: Uri, passphrase: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val unified = buildUnifiedExportState(repository.getCurrentAppStateSync())
                val archiveBytes = EncryptedBackupCodec.encryptBackupArchive(unified, passphrase)
                safManager.writeBytesToUri(uri, archiveBytes).getOrThrow()
            }.onSuccess { bytes ->
                showToast("🔐 Encrypted backup saved ($bytes bytes). Keep the file somewhere safe.")
            }.onFailure { err ->
                showToast("Encrypted export failed: ${err.message}")
            }
        }
    }

    fun previewEncryptedArchiveFromUri(uri: Uri, passphrase: String) {
        viewModelScope.launch(Dispatchers.IO) {
            safManager.readBytesFromUri(uri).onSuccess { bytes ->
                val validation = repository.previewEncryptedArchive(bytes, passphrase)
                _pendingImportPreview.value = validation
                showToast(
                    if (validation.valid) "🔓 Decrypted & verified archive (${validation.sourceFormat})"
                    else "Rejected: ${validation.error}"
                )
            }.onFailure { err ->
                showToast("Encrypted read failed: ${err.message}")
            }
        }
    }

    private suspend fun replaceStateWithSafeguard(
        nextState: AppState,
        importSource: String,
        checksumVerified: Boolean? = null
    ): Result<GuardedReplaceResult> {
        return repository.replaceVaultWithSafeguard(
            nextState = nextState,
            importSource = importSource,
            saveHealthySnapshot = { healthyState ->
                val snapshotJson = buildUnifiedExportJson(base = healthyState)
                safManager.savePreImportRestorePoint(snapshotJson)
            },
            checksumVerified = checksumVerified,
            preserveUnreadableVault = { existingVault ->
                safManager.preserveRawUnreadableVault(
                    rawVaultPayload = existingVault.fullStateJson,
                    schemaVersion = existingVault.schemaVersion,
                    vaultUpdatedAtMs = existingVault.updatedAtEpochMs
                ).map { receipt ->
                    VaultSafeguardStatus.RawVaultPreserved(
                        fileName = receipt.fileName,
                        filePath = receipt.filePath,
                        timestampMs = receipt.preservedAtMs,
                        byteCount = receipt.byteCount,
                        sha256Hex = receipt.sha256Hex
                    )
                }
            }
        )
    }

    private fun formatSafeguardSuffix(safeguard: VaultSafeguardStatus): String {
        return when (safeguard) {
            is VaultSafeguardStatus.ExportSnapshotSaved ->
                "Pre-import restore point saved."
            is VaultSafeguardStatus.RawVaultPreserved ->
                "Original unreadable encrypted vault preserved as ${safeguard.fileName} (${safeguard.byteCount} bytes)."
            is VaultSafeguardStatus.NoPriorVault ->
                "No prior vault existed to back up."
        }
    }

    fun commitPendingImport() {
        val preview = _pendingImportPreview.value ?: return
        val incoming = preview.parsedState
        if (!preview.valid || incoming == null) {
            showToast("Import blocked: ${preview.error ?: "invalid backup payload"}")
            return
        }
        if (preview.checksumVerified == false) {
            showToast("Import blocked: backup integrity checksum mismatch.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            stateMutationMutex.withLock {
                replaceStateWithSafeguard(
                    nextState = incoming,
                    importSource = preview.sourceFormat,
                    checksumVerified = preview.checksumVerified
                ).onSuccess { result ->
                    if (result.safeguard is VaultSafeguardStatus.ExportSnapshotSaved) {
                        _preImportRestorePointMs.value = result.safeguard.timestampMs
                    }
                    _stateLoadError.value = null
                    applyRestoredCompanionStores(result.restoredState)
                    scheduler.scheduleAllFromRoom()
                    refreshAlarmHealth()
                    _pendingImportPreview.value = null
                    showToast("✅ Restored cleanly. ${formatSafeguardSuffix(result.safeguard)}")
                    sendWidgetUpdateBroadcast()
                }.onFailure { err ->
                    showToast("Import blocked: ${err.message ?: "could not safeguard existing vault"}")
                }
            }
        }
    }

    fun restoreLastPreImportSnapshot() {
        viewModelScope.launch(Dispatchers.IO) {
            safManager.readPreImportRestorePoint().onSuccess { rawJson ->
                stateMutationMutex.withLock {
                    val readableCurrent = try {
                        repository.getCurrentAppStateSync()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (err: Exception) {
                        logSanitizedWarning("restoreLastPreImportSnapshot_readCurrent", err)
                        null
                    }
                    val validation = BackupEngine.validateAndPrepareImport(rawJson, readableCurrent)
                    val incoming = validation.parsedState
                    if (!validation.valid || incoming == null) {
                        showToast("Restore point unreadable: ${validation.error}")
                        return@withLock
                    }
                    if (validation.checksumVerified == false) {
                        showToast("Restore blocked: pre-import restore point checksum mismatch.")
                        return@withLock
                    }
                    replaceStateWithSafeguard(
                        nextState = incoming,
                        importSource = "pre_import_restore_point",
                        checksumVerified = validation.checksumVerified
                    ).onSuccess { result ->
                        if (result.safeguard is VaultSafeguardStatus.ExportSnapshotSaved) {
                            _preImportRestorePointMs.value = result.safeguard.timestampMs
                        }
                        _stateLoadError.value = null
                        applyRestoredCompanionStores(result.restoredState)
                        scheduler.scheduleAllFromRoom()
                        refreshAlarmHealth()
                        showToast("⏪ Restored snapshot from before last import. ${formatSafeguardSuffix(result.safeguard)}")
                        sendWidgetUpdateBroadcast()
                    }.onFailure { err ->
                        showToast("Restore blocked: ${err.message ?: "could not safeguard existing vault"}")
                    }
                }
            }.onFailure { err ->
                showToast(err.message ?: "No pre-import restore point available")
            }
        }
    }

    fun dismissPendingImport() {
        _pendingImportPreview.value = null
    }

    fun generateEncryptedSyncToken(passphrase: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val current = repository.getCurrentAppStateSync()
                val unified = buildUnifiedExportState(current)
                val payload = EncryptedBackupCodec.encryptAppState(unified, passphrase, label = "Encrypted Backup")
                EncryptedBackupCodec.exportSyncToken(payload)
            }.onSuccess { token ->
                _encryptedSyncToken.value = token
                showToast("🔐 Generated AES-GCM encrypted backup token")
            }.onFailure { err ->
                showToast("Encryption error: ${err.message}")
            }
        }
    }

    fun restoreFromEncryptedSyncToken(token: String, passphrase: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val restored = runCatching {
                val payload = EncryptedBackupCodec.importSyncToken(token)
                EncryptedBackupCodec.decryptAppState(payload, passphrase)
            }.getOrElse { err ->
                showToast("Decrypt failed: ${err.message}")
                return@launch
            }
            stateMutationMutex.withLock {
                replaceStateWithSafeguard(
                    nextState = restored,
                    importSource = "encrypted_sync_token",
                    checksumVerified = true
                ).onSuccess { result ->
                    if (result.safeguard is VaultSafeguardStatus.ExportSnapshotSaved) {
                        _preImportRestorePointMs.value = result.safeguard.timestampMs
                    }
                    _stateLoadError.value = null
                    applyRestoredCompanionStores(result.restoredState)
                    scheduler.scheduleAllFromRoom()
                    refreshAlarmHealth()
                    showToast("🔓 Decrypted & restored. ${formatSafeguardSuffix(result.safeguard)}")
                    sendWidgetUpdateBroadcast()
                }.onFailure { err ->
                    showToast("Restore blocked: ${err.message ?: "could not safeguard existing vault"}")
                }
            }
        }
    }

    suspend fun buildExportJsonForClipboard(): String = withContext(Dispatchers.IO) {
        buildUnifiedExportJson()
    }

    fun previewPastedBackupJson(rawJson: String) {
        val diffBase = if (_stateLoadError.value.isNullOrBlank() && !_isStateLoading.value) {
            appState.value
        } else {
            null
        }
        val validation = BackupEngine.validateAndPrepareImport(rawJson, diffBase)
        _pendingImportPreview.value = validation
        showToast(if (validation.valid) "Parsed ${validation.sourceFormat}" else "Rejected: ${validation.error}")
    }

    fun exportMarkdownSummaryToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val s = repository.getCurrentAppStateSync()
                val inv = BackupEngine.getAppStateInventory(s)
                val md = buildString {
                    appendLine("# Cairn System Report (${DateTimeUtils.todayStr()})")
                    appendLine()
                    appendLine("- **Level**: ${inv.level} (${inv.xp} XP · ${inv.coins} coins)")
                    appendLine("- **Habits & Skills**: ${inv.habitsCount}")
                    appendLine("- **Connected Goals / Tasks**: ${inv.goalsCount} / ${inv.tasksCount}")
                    appendLine("- **Life Systems**: ${inv.systemsCount}")
                    appendLine("- **Time Blocks**: ${inv.timeBlocksCount}")
                    appendLine("- **Workout Sessions**: ${inv.workoutsCount}")
                    appendLine("- **Reading Sessions**: ${inv.readingSessionsCount}")
                    appendLine("- **Journal Entries**: ${inv.journalEntriesCount}")
                    appendLine("- **Period Reviews**: ${inv.reviewsCount}")
                    appendLine()
                    appendLine("## Active Life Systems")
                    s.systems.orEmpty().forEach { sys ->
                        appendLine("- ${sys.icon} **${sys.name}** (${sys.status}) — Min: ${sys.minimum.title}")
                    }
                    appendLine()
                    appendLine("## Recent Reflections")
                    s.jr.takeLast(5).reversed().forEach { j ->
                        appendLine("- **${j.d}** (Mood ${j.m}/5): ${j.t.take(180)}")
                    }
                }
                safManager.writeUtf8ToUri(uri, md).getOrThrow()
            }.onSuccess { bytes ->
                showToast("📄 Markdown summary saved ($bytes bytes)")
            }.onFailure { err ->
                showToast("Summary export failed: ${err.message ?: "unable to read vault"}")
            }
        }
    }

    fun createManualSnapshot(label: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "📸 Snapshot checkpoint saved") { s ->
            val inv = BackupEngine.getAppStateInventory(s)
            val unified = buildUnifiedExportState(s).copy(snapshots = emptyList())
            val snap = BackupSnapshot(
                id = DateTimeUtils.nextUniqueId("snap", now),
                timestamp = now,
                label = label.trim().ifBlank { "Manual Checkpoint" },
                level = inv.level,
                xp = inv.xp,
                skillsCount = inv.habitsCount,
                stateJson = SanctuaryJson.encodeToString(AppState.serializer(), unified)
            )
            val next = (listOf(snap) + s.snapshots).take(10)
            s.copy(snapshots = next)
        }
    }

    fun restoreLocalSnapshot(snapshotId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            stateMutationMutex.withLock {
                val currentPersisted = try {
                    repository.getCurrentAppStateSync()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (err: Exception) {
                    showToast(
                        "Restore blocked: existing encrypted vault is unreadable, so local snapshots cannot be verified safely (${err.message ?: "vault locked"}). Your original vault data was left untouched."
                    )
                    return@withLock
                }
                val snap = currentPersisted.snapshots.firstOrNull { it.id == snapshotId }
                if (snap == null) {
                    showToast("Restore blocked: selected local snapshot was not found in the stored vault.")
                    return@withLock
                }
                val validation = BackupEngine.validateAndPrepareImport(snap.stateJson, currentPersisted)
                val parsed = validation.parsedState
                if (!validation.valid || parsed == null) {
                    showToast("Snapshot unreadable: ${validation.error}")
                    return@withLock
                }
                if (validation.checksumVerified == false) {
                    showToast("Restore blocked: snapshot integrity checksum mismatch.")
                    return@withLock
                }
                val restoredWithSnapshots = parsed.copy(snapshots = currentPersisted.snapshots)
                replaceStateWithSafeguard(
                    nextState = restoredWithSnapshots,
                    importSource = "local_snapshot_${snap.id}",
                    checksumVerified = validation.checksumVerified
                ).onSuccess { result ->
                    if (result.safeguard is VaultSafeguardStatus.ExportSnapshotSaved) {
                        _preImportRestorePointMs.value = result.safeguard.timestampMs
                    }
                    applyRestoredCompanionStores(result.restoredState)
                    scheduler.scheduleAllFromRoom()
                    refreshAlarmHealth()
                    showToast("⏪ Restored '${snap.label}'. ${formatSafeguardSuffix(result.safeguard)}")
                    sendWidgetUpdateBroadcast()
                }.onFailure { err ->
                    showToast("Restore blocked: ${err.message ?: "could not safeguard existing vault"}")
                }
            }
        }
    }

    suspend fun copyMediaToAppStorage(uri: Uri, subdir: String, prefix: String): Result<String> {
        return withContext(Dispatchers.IO) {
            safManager.copyUriToAppStorage(uri, subdir = subdir, filePrefix = prefix)
        }
    }

    fun previewAlarmSound(soundPreset: String, customAudioUrl: String?) {
        com.selfcarehero.nativeapp.alarms.AlarmKlaxonPlayer.preview(
            context = getApplication(),
            soundPreset = soundPreset,
            customAudioUrl = customAudioUrl
        )
    }

    fun stopAlarmSoundPreview() {
        com.selfcarehero.nativeapp.alarms.AlarmKlaxonPlayer.stopPreview(getApplication())
    }

    fun isMediaReadable(path: String?): Boolean = BackupSafManager.isMediaFileReadable(path)

    // === DEVICE SELF-TEST & INTERACTIVE CHECKLIST ===
    private suspend fun loadSelfTestStateAndRefreshRebootLog() {
        val raw = runCatching { repository.settingsStore.getSelfTestJson() }.getOrNull()
        val parsed = if (!raw.isNullOrBlank()) {
            runCatching {
                SanctuaryJson.decodeFromString(PersistedSelfTestState.serializer(), raw)
            }.getOrNull()
        } else null
        var merged = SelfTestEngine.mergeWithCatalog(parsed ?: PersistedSelfTestState())

        val loadedCrash = LocalCrashReporter.readLastCrashReport(getApplication())
        if (loadedCrash != null && loadedCrash.hasCrash) {
            _crashReport.value = loadedCrash
            val formattedCrash = LocalCrashReporter.formatCrashSummary(loadedCrash)
            val updatedTour = if (!loadedCrash.activeScreenTourRoute.isNullOrBlank()) {
                merged.screenTourResults.map { entry ->
                    if (entry.route == loadedCrash.activeScreenTourRoute) {
                        entry.copy(
                            status = SelfTestStatus.FAIL,
                            detail = "Crashed on screen ${entry.route} in previous run"
                        )
                    } else entry
                }
            } else {
                merged.screenTourResults
            }
            merged = merged.copy(
                screenTourResults = updatedTour,
                lastCrashSummary = formattedCrash
            )
            persistSelfTestState(merged)
        }

        if (merged.rebootProbe.armedAtMs > 0L) {
            scheduler.flushDirectBootEventsToRoom()
            val events = repository.dao.getLatestAlarmEventsSync(limit = 150).map {
                AlarmEventDiagnosticPolicy.DiagnosticEventRow(it.timestampMs, it.alarmId, it.eventType, it.detail)
            }
            val summary = SelfTestEngine.evaluateReboot3MinLog(
                armedAtMs = merged.rebootProbe.armedAtMs,
                expectedTriggerMs = merged.rebootProbe.expectedTriggerMs,
                events = events,
                nowMs = System.currentTimeMillis()
            )
            merged = merged.copy(
                rebootProbe = merged.rebootProbe.copy(lastCheckedAtMs = System.currentTimeMillis(), summary = summary)
            )
            persistSelfTestState(merged)
        }
        _selfTestState.value = merged
    }

    private suspend fun persistSelfTestState(state: PersistedSelfTestState) {
        _selfTestState.value = state
        runCatching {
            repository.settingsStore.saveSelfTestJson(
                SanctuaryJson.encodeToString(PersistedSelfTestState.serializer(), state)
            )
        }
    }

    fun dismissCrashReport() {
        _crashReport.value = null
        viewModelScope.launch(Dispatchers.IO) {
            LocalCrashReporter.clearCrashLog(getApplication())
            val next = _selfTestState.value.copy(lastCrashSummary = null)
            persistSelfTestState(next)
        }
    }

    fun confirmScreenTourRouteRendered(route: String) {
        val currentDeferred = screenTourDeferred
        if (currentDeferred != null && !currentDeferred.isCompleted) {
            currentDeferred.complete(route)
        }
    }

    fun runEverythingSelfTest() {
        if (_isRunningSelfTest.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _isRunningSelfTest.value = true
            val appCtx = getApplication<Application>()
            try {
                // 1. A1..A13 Automatic Checks
                val autoResults = selfTestRunner.runAllAutomaticChecks { _, latest ->
                    val current = _selfTestState.value
                    _selfTestState.value = current.copy(
                        autoResults = current.autoResults.map { if (it.id == latest.id) latest else it }
                    )
                }

                // 2. AD1..AD20 Deep Alarm Tests
                val deepResults = selfTestRunner.runAllDeepAlarmTests { _, latest ->
                    val current = _selfTestState.value
                    _selfTestState.value = current.copy(
                        deepAlarmResults = current.deepAlarmResults.map { if (it.id == latest.id) latest else it }
                    )
                }

                // 3. 32-Feature Registry in isolated Room namespace
                val featureResults = runCatching {
                    selfTestRunner.runFeatureRegistryChecks()
                }.getOrElse { err ->
                    FeatureTestRegistryEngine.defaultCatalog().map {
                        it.copy(
                            covered = false,
                            status = SelfTestStatus.FAIL,
                            detail = "NOT COVERED — registry runner error: ${err.message}"
                        )
                    }
                }

                // 4. Programmatic Screen Tour across all 14 routes
                val tourResults = mutableListOf<ScreenTourEntry>()
                for (entry in SelfTestEngine.defaultScreenTourCatalog()) {
                    LocalCrashReporter.saveScreenTourRouteBeforeVisit(appCtx, entry.route)
                    val deferred = CompletableDeferred<String>()
                    screenTourDeferred = deferred
                    _screenTourTargetRoute.value = entry.route
                    val visitedRoute = withTimeoutOrNull(3_000L) { deferred.await() }
                    val resEntry = if (visitedRoute == entry.route) {
                        entry.copy(status = SelfTestStatus.PASS, detail = "Navigated & rendered cleanly")
                    } else {
                        entry.copy(status = SelfTestStatus.FAIL, detail = "Timed out rendering screen ${entry.route}")
                    }
                    tourResults.add(resEntry)
                }
                // Return to Settings cleanly and clear tour breadcrumb
                val backDeferred = CompletableDeferred<String>()
                screenTourDeferred = backDeferred
                _screenTourTargetRoute.value = SanctuaryRoute.SETTINGS.route
                withTimeoutOrNull(2_000L) { backDeferred.await() }
                _screenTourTargetRoute.value = null
                screenTourDeferred = null
                LocalCrashReporter.clearScreenTourProgress(appCtx)

                val crashSnap = LocalCrashReporter.readLastCrashReport(appCtx)
                val crashText = crashSnap?.let { LocalCrashReporter.formatCrashSummary(it) }

                val finalState = SelfTestEngine.mergeWithCatalog(
                    _selfTestState.value.copy(
                        lastAutoRunAtMs = System.currentTimeMillis(),
                        autoResults = autoResults,
                        deepAlarmResults = deepResults,
                        featureCoverage = featureResults,
                        screenTourResults = tourResults,
                        lastCrashSummary = crashText
                    )
                )
                persistSelfTestState(finalState)
                refreshAlarmHealthInternal()
                _selfTestInspector.value = selfTestRunner.inspectLiveScheduleState()
                val summary = SelfTestEngine.computeSummary(finalState)
                showToast("Run everything done: ${summary.fullChecklistHeadline}")
            } finally {
                _screenTourTargetRoute.value = null
                screenTourDeferred = null
                LocalCrashReporter.clearScreenTourProgress(appCtx)
                _isRunningSelfTest.value = false
            }
        }
    }

    fun runAllAutomaticSelfTests() {
        if (_isRunningSelfTest.value) return
        viewModelScope.launch(Dispatchers.IO) {
            _isRunningSelfTest.value = true
            try {
                val results = selfTestRunner.runAllAutomaticChecks { _, latest ->
                    val current = _selfTestState.value
                    val updated = current.autoResults.map { item ->
                        if (item.id == latest.id) latest else item
                    }
                    _selfTestState.value = current.copy(autoResults = updated)
                }
                val finalState = SelfTestEngine.mergeWithCatalog(
                    _selfTestState.value.copy(
                        lastAutoRunAtMs = System.currentTimeMillis(),
                        autoResults = results
                    )
                )
                persistSelfTestState(finalState)
                refreshAlarmHealthInternal()
                val summary = SelfTestEngine.computeSummary(finalState)
                showToast("Self-test done: ${summary.autoPassed}/${summary.autoTotal} automatic checks passed")
            } finally {
                _isRunningSelfTest.value = false
            }
        }
    }

    fun ensureWatchdogAndRecheck() {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmWatchdogWorker.ensureScheduled(getApplication())
            showToast("Watchdog job re-enqueued — re-running checks...")
            runAllAutomaticSelfTests()
        }
    }

    fun triggerGuidedSelfTest(testId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val appCtx = getApplication<Application>()
            fun launchExternal(intent: Intent) {
                runCatching {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    appCtx.startActivity(intent)
                }.onFailure {
                    showToast("Unable to open system Settings automatically")
                }
            }
            when (testId) {
                SelfTestEngine.GUIDED_GD01_SCREEN_ON -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd01_10s",
                        title = "Self-Test GD1: Screen-On Ring (10s)",
                        message = "Verify loud ringing, alarm screen visibility, Snooze and Dismiss.",
                        triggerAtEpochMs = now + 10_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(10, "GD1 Screen-On Ring Test")
                    showToast("GD1 armed for 10 seconds — stay on screen")
                }
                SelfTestEngine.GUIDED_GD02_LOCKED -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd02_30s",
                        title = "Self-Test GD2: Lockscreen Wake (30s)",
                        message = "Did your screen turn on and show this alarm over the lockscreen?",
                        triggerAtEpochMs = now + 30_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(30, "GD2 Locked-Screen Test (lock phone now)")
                    showToast("GD2 armed for 30s — lock screen now")
                }
                SelfTestEngine.GUIDED_GD03_SWIPED -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd03_60s",
                        title = "Self-Test GD3: Swiped-Away Test (60s)",
                        message = "App survived swipe from Recents and triggered on schedule.",
                        triggerAtEpochMs = now + 60_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(60, "GD3 Swiped-Away Test (swipe app from Recents)")
                    showToast("GD3 armed for 60s — swipe app away from Recents now")
                }
                SelfTestEngine.GUIDED_GD04_DND -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd04_dnd",
                        title = "Self-Test GD4: DND Override (15s)",
                        message = "Verifying hard alarm audio bypasses Do Not Disturb.",
                        triggerAtEpochMs = now + 15_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(15, "GD4 DND Override Test")
                    showToast("GD4 armed for 15s — ensure DND is ON")
                }
                SelfTestEngine.GUIDED_GD05_BATTERY_SAVER -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd05_saver",
                        title = "Self-Test GD5: Battery Saver (30s)",
                        message = "Hard alarm ringing under OS Battery Saver.",
                        triggerAtEpochMs = now + 30_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(30, "GD5 Battery Saver Test (lock screen)")
                    showToast("GD5 armed for 30s with Battery Saver")
                }
                SelfTestEngine.GUIDED_GD06_SCREEN_OFF_5M -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd06_5m",
                        title = "Self-Test GD6: 5-Min Screen-Off Doze",
                        message = "Triggered accurately after 5 minutes screen-off Doze.",
                        triggerAtEpochMs = now + 300_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(300, "GD6 5-Minute Doze Test (turn screen off)")
                    showToast("GD6 armed for 5 minutes — lock screen and unplug USB")
                }
                SelfTestEngine.GUIDED_GD07_REBOOT_BEFORE_UNLOCK,
                SelfTestEngine.GUIDED_GD08_REBOOT_AFTER_UNLOCK -> {
                    arm3MinRebootProbe()
                }
                SelfTestEngine.GUIDED_GD09_TIMEZONE,
                SelfTestEngine.GUIDED_GD10_CLOCK_CHANGE -> {
                    launchExternal(Intent(Settings.ACTION_DATE_SETTINGS))
                    showToast("Change timezone/clock in Date & Time, then return and tap Refresh Inspector")
                }
                SelfTestEngine.GUIDED_GD11_AIRPLANE -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd11_airplane",
                        title = "Self-Test GD11: Offline Airplane Mode",
                        message = "Triggered cleanly with zero network connectivity.",
                        triggerAtEpochMs = now + 15_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(15, "GD11 Airplane Mode Test")
                    showToast("GD11 armed for 15s")
                }
                SelfTestEngine.GUIDED_GD12_PHONE_CALL -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd12_call",
                        title = "Self-Test GD12: Call Audio-Focus Test",
                        message = "Triggered during voice call audio-focus check.",
                        triggerAtEpochMs = now + 15_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(15, "GD12 Call Concurrency Test (start a call)")
                    showToast("GD12 armed for 15s")
                }
                SelfTestEngine.GUIDED_GD13_BLUETOOTH -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd13_bt",
                        title = "Self-Test GD13: Bluetooth Audio Output",
                        message = "Verify alarm audio behavior with Bluetooth headset connected.",
                        triggerAtEpochMs = now + 15_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(15, "GD13 Bluetooth Output Test")
                    showToast("GD13 armed for 15s — check AD11 for route warning")
                }
                SelfTestEngine.GUIDED_GD14_SAME_MINUTE -> {
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd14_norm",
                        title = "Self-Test GD14: Normal Candidate",
                        message = "Same-minute Normal candidate.",
                        triggerAtEpochMs = now + 10_000L,
                        hardMode = false
                    )
                    scheduler.scheduleSelfTestAlarm(
                        uniqueKey = "__selftest_gd14_hard",
                        title = "Self-Test GD14: Hard Winner",
                        message = "Same-minute Hard winner.",
                        triggerAtEpochMs = now + 10_000L,
                        hardMode = true
                    )
                    startGuidedCountdown(10, "GD14 Concurrent Same-Minute Test")
                    showToast("GD14 armed concurrent Hard + Normal pair for 10s")
                }
                SelfTestEngine.GUIDED_GD15_NOTIFS_OFF -> {
                    launchExternal(scheduler.buildNotificationSettingsIntent())
                }
                SelfTestEngine.GUIDED_GD16_EXACT_OFF -> {
                    launchExternal(scheduler.buildExactAlarmSettingsIntent())
                }
                SelfTestEngine.GUIDED_GD17_VOL_ZERO -> {
                    launchExternal(scheduler.buildSoundSettingsIntent())
                }
                SelfTestEngine.GUIDED_GD18_VIBRATION -> {
                    val (_, msg) = selfTestRunner.playSelfTestVibration()
                    showToast(msg)
                }
                SelfTestEngine.GUIDED_GD19_REMINDER_ACTIONS -> {
                    val (_, msg) = selfTestRunner.postSelfTestReminderNotificationWithActions()
                    showToast(msg)
                }
                SelfTestEngine.GUIDED_GD20_UPGRADE_KEEP_DATA -> {
                    val st = appState.value
                    showToast("Snapshot: ${st.nodes.size} nodes, ${st.ev.size} events, ${st.multiDayAlarms.orEmpty().size} alarms ready to compare after upgrade")
                }
            }
            val next = _selfTestState.value.copy(
                guidedTests = _selfTestState.value.guidedTests.map { g ->
                    if (g.id == testId) g.copy(lastTriggeredAtMs = now) else g
                }
            )
            persistSelfTestState(next)
            refreshAlarmHealthInternal()
        }
    }

    private fun startGuidedCountdown(seconds: Int, label: String) {
        guidedCountdownJob?.cancel()
        guidedCountdownJob = viewModelScope.launch {
            _guidedCountdownLabel.value = label
            for (rem in seconds downTo 0) {
                _guidedCountdownSeconds.value = rem
                if (rem == 0) break
                delay(1_000L)
            }
            _guidedCountdownLabel.value = ""
        }
    }

    fun answerGuidedQuestion(testId: String, questionId: String, answer: GuidedAnswer) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val current = _selfTestState.value
            val updated = current.copy(
                guidedTests = current.guidedTests.map { g ->
                    if (g.id != testId) {
                        g
                    } else {
                        g.copy(
                            questions = g.questions.map { q ->
                                if (q.id == questionId) q.copy(answer = answer, answeredAtMs = now) else q
                            }
                        )
                    }
                }
            )
            persistSelfTestState(updated)
        }
    }

    fun setChecklistItemStatus(itemId: String, status: ChecklistStatus) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val current = _selfTestState.value
            val updated = current.copy(
                checklist = current.checklist.map { item ->
                    if (item.id == itemId) item.copy(status = status, updatedAtMs = now) else item
                }
            )
            persistSelfTestState(updated)
        }
    }

    fun updateChecklistItemNote(itemId: String, note: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val current = _selfTestState.value
            val updated = current.copy(
                checklist = current.checklist.map { item ->
                    if (item.id == itemId) item.copy(note = note, updatedAtMs = now) else item
                }
            )
            persistSelfTestState(updated)
        }
    }

    fun arm3MinRebootProbe() {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val triggerAt = now + 180_000L
            scheduler.scheduleSelfTestAlarm(
                uniqueKey = "__selftest_reboot_3m",
                title = "Self-Test Reboot Probe (3m)",
                message = "Reboot recovery verified! BootReceiver kept this alarm alive across restart.",
                triggerAtEpochMs = triggerAt,
                hardMode = true,
                persistToRoomAndDirectBoot = true
            )
            val probe = _selfTestState.value.rebootProbe.copy(
                armedAtMs = now,
                expectedTriggerMs = triggerAt,
                lastCheckedAtMs = now,
                summary = "Armed for 3 minutes from now. Reboot your phone now, then check the event log after reboot."
            )
            persistSelfTestState(_selfTestState.value.copy(rebootProbe = probe))
            refreshAlarmHealthInternal()
            showToast("3-min reboot test alarm armed — reboot your phone now!")
        }
    }

    fun check3MinRebootProbeLog() {
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            scheduler.flushDirectBootEventsToRoom()
            val current = _selfTestState.value
            val events = repository.dao.getLatestAlarmEventsSync(limit = 150).map {
                AlarmEventDiagnosticPolicy.DiagnosticEventRow(it.timestampMs, it.alarmId, it.eventType, it.detail)
            }
            val summary = SelfTestEngine.evaluateReboot3MinLog(
                armedAtMs = current.rebootProbe.armedAtMs,
                expectedTriggerMs = current.rebootProbe.expectedTriggerMs,
                events = events,
                nowMs = now
            )
            persistSelfTestState(
                current.copy(
                    rebootProbe = current.rebootProbe.copy(lastCheckedAtMs = now, summary = summary)
                )
            )
            showToast("Reboot probe log refreshed")
        }
    }

    fun buildFullSelfTestCopyReport(): String {
        val deviceInfo = selfTestRunner.captureDeviceInfo()
        val rows = alarmEvents.value.take(100).map {
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = it.timestampMs,
                alarmId = it.alarmId,
                eventType = it.eventType,
                detail = it.detail
            )
        }
        return SelfTestEngine.formatCopyReport(
            deviceInfo = deviceInfo,
            state = _selfTestState.value,
            events = rows,
            nowMs = System.currentTimeMillis()
        )
    }

    fun buildSelfTestMarkdownReport(): String {
        val deviceInfo = selfTestRunner.captureDeviceInfo()
        val rows = alarmEvents.value.take(100).map {
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = it.timestampMs,
                alarmId = it.alarmId,
                eventType = it.eventType,
                detail = it.detail
            )
        }
        return SelfTestEngine.formatMarkdownReport(
            deviceInfo = deviceInfo,
            state = _selfTestState.value,
            events = rows,
            inspector = _selfTestInspector.value,
            nowMs = System.currentTimeMillis()
        )
    }

    fun buildSelfTestJsonReport(): String {
        val deviceInfo = selfTestRunner.captureDeviceInfo()
        val rows = alarmEvents.value.take(100).map {
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = it.timestampMs,
                alarmId = it.alarmId,
                eventType = it.eventType,
                detail = it.detail
            )
        }
        return SelfTestEngine.formatJsonReport(
            deviceInfo = deviceInfo,
            state = _selfTestState.value,
            events = rows,
            inspector = _selfTestInspector.value,
            nowMs = System.currentTimeMillis()
        )
    }

    fun exportDiagnosticReportToUri(uri: android.net.Uri, asJson: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val content = if (asJson) buildSelfTestJsonReport() else buildSelfTestMarkdownReport()
            val result = safManager.writeUtf8ToUri(uri, content)
            result.onSuccess { bytes ->
                showToast("Exported ${if (asJson) "JSON" else "Markdown"} report ($bytes bytes)")
            }.onFailure { err ->
                showToast("Export failed: ${err.message ?: "unable to write"}")
            }
        }
    }

    fun refreshSelfTestInspector() {
        viewModelScope.launch(Dispatchers.IO) {
            scheduler.flushDirectBootEventsToRoom()
            _selfTestInspector.value = selfTestRunner.inspectLiveScheduleState()
            refreshAlarmHealthInternal()
            showToast("Live OS & Room alarm inspector refreshed")
        }
    }

    fun triggerFiringMatrixTest(delaySec: Int, hardMode: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val safeDelay = delaySec.coerceIn(5, 120)
            val now = System.currentTimeMillis()
            val modeLabel = if (hardMode) "Hard" else "Normal"
            val key = "__selftest_matrix_${if (hardMode) "hard" else "norm"}_${safeDelay}s_$now"
            scheduler.scheduleSelfTestAlarm(
                uniqueKey = key,
                title = "Firing Matrix (${safeDelay}s $modeLabel)",
                message = "Measuring real OS wakeup trigger drift for ${safeDelay}s $modeLabel probe.",
                triggerAtEpochMs = now + safeDelay * 1000L,
                hardMode = hardMode
            )
            startGuidedCountdown(safeDelay, "${safeDelay}s $modeLabel Drift Probe")
            _lastProbeOutput.value = "Armed ${safeDelay}s $modeLabel probe ($key). Drift (ms) will appear in Alarm Events below after it fires."
            _selfTestInspector.value = selfTestRunner.inspectLiveScheduleState()
            showToast("Armed ${safeDelay}s $modeLabel test alarm")
        }
    }

    fun runSoundAndFallbackProbe() {
        viewModelScope.launch(Dispatchers.IO) {
            val (_, msg) = selfTestRunner.probeSoundPresetAndMissingFallback()
            _lastProbeOutput.value = msg
            showToast(msg)
        }
    }

    fun runSameMinuteCollisionProbe() {
        viewModelScope.launch(Dispatchers.IO) {
            val (_, msg) = selfTestRunner.probeSameMinuteCollision()
            _lastProbeOutput.value = msg
            showToast(msg)
        }
    }

    fun launchLockscreenFsiVisualPreview() {
        val (_, msg) = selfTestRunner.launchLockscreenVisualPreview()
        _lastProbeOutput.value = msg
        showToast(msg)
    }

}
