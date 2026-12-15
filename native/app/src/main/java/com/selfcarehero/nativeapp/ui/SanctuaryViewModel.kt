package com.selfcarehero.nativeapp.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.AlarmHealthReport
import com.selfcarehero.nativeapp.alarms.AlarmPermissionSnapshot
import com.selfcarehero.nativeapp.alarms.AlarmWatchdogWorker
import com.selfcarehero.nativeapp.alarms.DeviceSelfTestRunner
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.data.AlarmEventEntity
import com.selfcarehero.nativeapp.data.AlarmReminderEntity
import com.selfcarehero.nativeapp.data.FrictionLogEntity
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.UserPreferencesSnapshot
import com.selfcarehero.nativeapp.domain.ActivityRecord
import com.selfcarehero.nativeapp.domain.AdaptiveReminderChannels
import com.selfcarehero.nativeapp.domain.AdaptiveReminderEngine
import com.selfcarehero.nativeapp.domain.AdaptiveReminderItem
import com.selfcarehero.nativeapp.domain.AgentToolProposal
import com.selfcarehero.nativeapp.domain.AiChatMessage
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AnalyticsAndReviewEngine
import com.selfcarehero.nativeapp.domain.AntiGoalItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BackupSnapshot
import com.selfcarehero.nativeapp.domain.BackupValidationResult
import com.selfcarehero.nativeapp.domain.BookChapter
import com.selfcarehero.nativeapp.domain.BookResourceItem
import com.selfcarehero.nativeapp.domain.BreathSessionEngine
import com.selfcarehero.nativeapp.domain.CategoryTag
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubSessionState
import com.selfcarehero.nativeapp.domain.CloudChatError
import com.selfcarehero.nativeapp.domain.CloudChatMessage
import com.selfcarehero.nativeapp.domain.CloudContextSharePolicy
import com.selfcarehero.nativeapp.domain.CloudProvidersCatalog
import com.selfcarehero.nativeapp.domain.CompanionStateBackupBridge
import com.selfcarehero.nativeapp.domain.CompanionStorageContract
import com.selfcarehero.nativeapp.domain.CustomCloudModelEntry
import com.selfcarehero.nativeapp.domain.CustomCloudPlatformSpec
import com.selfcarehero.nativeapp.domain.CompoundingMetric
import com.selfcarehero.nativeapp.domain.ConnectedGoal
import com.selfcarehero.nativeapp.domain.ConnectedTask
import com.selfcarehero.nativeapp.domain.ConnectedTimeBlock
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EcosystemCascadeAndUndoEngine
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.ExerciseItem
import com.selfcarehero.nativeapp.domain.ExplorationItem
import com.selfcarehero.nativeapp.domain.FeynmanDeckTopic
import com.selfcarehero.nativeapp.domain.FeynmanEngine
import com.selfcarehero.nativeapp.domain.FeynmanPromptModeId
import com.selfcarehero.nativeapp.domain.FeynmanReviewChoice
import com.selfcarehero.nativeapp.domain.FocusSessionEngine
import com.selfcarehero.nativeapp.domain.FocusSessionOutcome
import com.selfcarehero.nativeapp.domain.FrictionLogEntry
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.GoodDeedEntry
import com.selfcarehero.nativeapp.domain.GrowthLabHelpers
import com.selfcarehero.nativeapp.domain.HierarchicalMilestone
import com.selfcarehero.nativeapp.domain.ImpactDeedRecord
import com.selfcarehero.nativeapp.domain.JournalCompanionStoreSnapshot
import com.selfcarehero.nativeapp.domain.JournalDraftSnapshot
import com.selfcarehero.nativeapp.domain.JournalEntityLink
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalEntryType
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.JournalHubMetadata
import com.selfcarehero.nativeapp.domain.JournalHubRecord
import com.selfcarehero.nativeapp.domain.JournalRewritePreview
import com.selfcarehero.nativeapp.domain.LearnItem
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.PrivacyRedactedHomeSummary
import com.selfcarehero.nativeapp.domain.VideoPlaybackProgress
import com.selfcarehero.nativeapp.domain.VideoProgressStoreSnapshot
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.MindMapEngine
import com.selfcarehero.nativeapp.domain.MindMapUndoSnapshot
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.NodeItem
import com.selfcarehero.nativeapp.domain.OfflineCopilotEngine
import com.selfcarehero.nativeapp.domain.QuickAddGoalParams
import com.selfcarehero.nativeapp.domain.QuickAddTaskParams
import com.selfcarehero.nativeapp.domain.QuickPlacement
import com.selfcarehero.nativeapp.domain.RecallAttempt
import com.selfcarehero.nativeapp.domain.RecallCaptureCategoryId
import com.selfcarehero.nativeapp.domain.RelationshipContact
import com.selfcarehero.nativeapp.domain.RelationshipEngine
import com.selfcarehero.nativeapp.domain.CrossHubSynergyEngine
import com.selfcarehero.nativeapp.domain.ResearchQuestion
import com.selfcarehero.nativeapp.domain.ReviewPeriodSummary
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.RoadmapStep
import com.selfcarehero.nativeapp.domain.RoadmapTag
import com.selfcarehero.nativeapp.domain.RoutineFlow
import com.selfcarehero.nativeapp.domain.SM2ReviewInput
import com.selfcarehero.nativeapp.domain.SavedResource
import com.selfcarehero.nativeapp.domain.ScreenTimeAppUsage
import com.selfcarehero.nativeapp.domain.ScreenTimeSessionRecord
import com.selfcarehero.nativeapp.domain.TargetMilestone
import com.selfcarehero.nativeapp.domain.ExplorationSubtask
import android.os.SystemClock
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
import com.selfcarehero.nativeapp.domain.RescheduleTarget
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.ActiveTimeBlockTimerSession
import com.selfcarehero.nativeapp.domain.TimeBlockingAnalytics
import com.selfcarehero.nativeapp.domain.TimeBlockingEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.TransformationCycle
import com.selfcarehero.nativeapp.domain.TransformationDomain
import com.selfcarehero.nativeapp.domain.UnplannedTimeLog
import com.selfcarehero.nativeapp.domain.UrgeItem
import com.selfcarehero.nativeapp.domain.VideoResourceItem
import com.selfcarehero.nativeapp.domain.VirtueEngine
import com.selfcarehero.nativeapp.domain.VirtueRecord
import com.selfcarehero.nativeapp.domain.WeeklyReviewEntry
import com.selfcarehero.nativeapp.domain.WorkoutExerciseLog
import com.selfcarehero.nativeapp.domain.WorkoutRoutineExercise
import com.selfcarehero.nativeapp.domain.WorkoutRoutineTemplate
import com.selfcarehero.nativeapp.domain.WorkoutSessionRecord
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import android.provider.DocumentsContract
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import com.selfcarehero.nativeapp.plugins.AiDraftValidationPreview
import com.selfcarehero.nativeapp.plugins.BuilderCompatibilityReport
import com.selfcarehero.nativeapp.plugins.BuilderDropPlacement
import com.selfcarehero.nativeapp.plugins.BuilderOperationAvailability
import com.selfcarehero.nativeapp.plugins.BuilderOutlineOp
import com.selfcarehero.nativeapp.plugins.BuilderPropertySpec
import com.selfcarehero.nativeapp.plugins.DeleteImpactReport
import com.selfcarehero.nativeapp.plugins.DeterministicRuleDistiller
import com.selfcarehero.nativeapp.plugins.DraftHistoryCheckpoint
import com.selfcarehero.nativeapp.plugins.DraftLoadIntoBuilderResult
import com.selfcarehero.nativeapp.plugins.EditorCanvasMode
import com.selfcarehero.nativeapp.plugins.EditorDraftDocument
import com.selfcarehero.nativeapp.plugins.EditorRecoverySnapshot
import com.selfcarehero.nativeapp.plugins.ExportContextOptions
import com.selfcarehero.nativeapp.plugins.ExportContextPreview
import com.selfcarehero.nativeapp.plugins.DiscoveredAppearanceCatalog
import com.selfcarehero.nativeapp.plugins.FederatedPluginSearchHit
import com.selfcarehero.nativeapp.plugins.HostAppearanceSelection
import com.selfcarehero.nativeapp.plugins.HostCommandBroker
import com.selfcarehero.nativeapp.plugins.HostCommandProposal
import com.selfcarehero.nativeapp.plugins.HostCompatibilityProfile
import com.selfcarehero.nativeapp.plugins.HostRouteDescriptor
import com.selfcarehero.nativeapp.plugins.HostSlotContributionItem
import com.selfcarehero.nativeapp.plugins.InstalledPluginRecord
import com.selfcarehero.nativeapp.plugins.IsolatedPluginStore
import com.selfcarehero.nativeapp.plugins.OrphanedPluginDataSummary
import com.selfcarehero.nativeapp.plugins.PluginActionExecutionContext
import com.selfcarehero.nativeapp.plugins.PluginActivationOutcome
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginAppearancePackBundle
import com.selfcarehero.nativeapp.plugins.PluginCapability
import com.selfcarehero.nativeapp.plugins.PluginCapabilityBroker
import com.selfcarehero.nativeapp.plugins.PluginCryptoAndPath
import com.selfcarehero.nativeapp.plugins.PluginDraftImporter
import com.selfcarehero.nativeapp.plugins.PluginEditorSession
import com.selfcarehero.nativeapp.plugins.PluginExportContextGenerator
import com.selfcarehero.nativeapp.plugins.PluginFontPack
import com.selfcarehero.nativeapp.plugins.PluginHostContributionsEngine
import com.selfcarehero.nativeapp.plugins.PluginImporter
import com.selfcarehero.nativeapp.plugins.PluginInstanceState
import com.selfcarehero.nativeapp.plugins.PluginInterpreter
import com.selfcarehero.nativeapp.plugins.PluginLifecycleManager
import com.selfcarehero.nativeapp.plugins.PluginLifecycleState
import com.selfcarehero.nativeapp.plugins.PluginMotionPack
import com.selfcarehero.nativeapp.plugins.PluginNodeDef
import com.selfcarehero.nativeapp.plugins.PluginNodeType
import com.selfcarehero.nativeapp.plugins.PluginPackageBundle
import com.selfcarehero.nativeapp.plugins.PluginPaletteItem
import com.selfcarehero.nativeapp.plugins.PluginPlatformJson
import com.selfcarehero.nativeapp.plugins.PluginRenderResult
import com.selfcarehero.nativeapp.plugins.PluginScreenRouteDef
import com.selfcarehero.nativeapp.plugins.PluginSimulationPreset
import com.selfcarehero.nativeapp.plugins.PluginSimulationReport
import com.selfcarehero.nativeapp.plugins.PluginSlotId
import com.selfcarehero.nativeapp.plugins.PluginSlotRenderer
import com.selfcarehero.nativeapp.plugins.PluginSlotUiState
import com.selfcarehero.nativeapp.plugins.PluginStarterTemplate
import com.selfcarehero.nativeapp.plugins.PluginTextSanitizer
import com.selfcarehero.nativeapp.plugins.PluginThemePack
import com.selfcarehero.nativeapp.plugins.PluginValidationIssue
import com.selfcarehero.nativeapp.plugins.PluginValidationReport
import com.selfcarehero.nativeapp.plugins.PluginVariableDef
import com.selfcarehero.nativeapp.plugins.PluginVisualBuilderEngine
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.plugins.PluginWikiLinkEngine
import com.selfcarehero.nativeapp.plugins.PreExportGateReport
import com.selfcarehero.nativeapp.plugins.RelinkValidationReport
import com.selfcarehero.nativeapp.plugins.ResolvedMotionRuntime
import com.selfcarehero.nativeapp.plugins.StagedDataImportPreview
import com.selfcarehero.nativeapp.plugins.ThemePackAuditReport
import com.selfcarehero.nativeapp.plugins.TimeBlockSummaryProjection
import com.selfcarehero.nativeapp.plugins.TodaySummaryProjection
import com.selfcarehero.nativeapp.plugins.UninstallDataPolicy
import com.selfcarehero.nativeapp.plugins.WatchDialPreset
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.min

enum class SanctuaryRoute(val route: String, val label: String) {
    TODAY("today", "Home"),
    TIME_BLOCK("timeblocking", "Time Block"),
    GROWTH("growth", "Growth"),
    INSIGHTS("insights", "Insights"),
    REFLECT("reflect", "Reflect"),
    URGE("urge", "Urge Surfing"),
    SETTINGS("settings", "Settings"),
    REMINDERS("reminders", "Alarms & Reminders"),
    PLUGINS("plugins", "Plugins"),
    PLUGIN_EDITOR("plugin_editor", "Visual Plugin Builder"),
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
    VIRTUES("virtues", "Franklin Virtues", "⚖️")
}

class SanctuaryViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    val repository = SanctuaryRepository(application)
    val scheduler = NativeAlarmScheduler(application)
    val safManager = BackupSafManager(application)
    val selfTestRunner = DeviceSelfTestRunner(application)

    val appState: StateFlow<AppState> = repository.appStateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, SeedDataFactory.createInitialState())

    val prefs: StateFlow<UserPreferencesSnapshot> = repository.settingsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferencesSnapshot())

    private val companionPrefs = application.getSharedPreferences("cairn_companion_hub_v1", Context.MODE_PRIVATE)

    private val _journalCompanionStore = MutableStateFlow(
        JournalHubEngine.deserializeStoreSnapshot(companionPrefs.getString("journal_hub_json", null))
    )

    val journalRecords: StateFlow<List<JournalHubRecord>> = combine(appState, _journalCompanionStore) { st, store ->
        JournalHubEngine.hydrateJournalHubRecords(st.jr, store.metadataById)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val journalDraft: StateFlow<JournalDraftSnapshot?> = combine(_journalCompanionStore) { arr ->
        arr[0].activeDraft
    }.stateIn(viewModelScope, SharingStarted.Eagerly, _journalCompanionStore.value.activeDraft)

    val journalHomeSummary: StateFlow<PrivacyRedactedHomeSummary> = combine(journalRecords) { arr ->
        JournalHubEngine.createPrivacyRedactedHomeSummary(arr[0], DateTimeUtils.todayStr())
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PrivacyRedactedHomeSummary(0, 0, 0, false))

    private val _journalLinkPrefill = MutableStateFlow<Pair<JournalEntityLink, String>?>(null)
    val journalLinkPrefill: StateFlow<Pair<JournalEntityLink, String>?> = _journalLinkPrefill.asStateFlow()

    private val _videoProgressMap = MutableStateFlow(
        LibraryResourceEngine.deserializeVideoProgressStore(companionPrefs.getString("video_progress_json", null)).items
    )
    val videoProgressMap: StateFlow<Map<String, VideoPlaybackProgress>> = _videoProgressMap.asStateFlow()

    private val _cloudAiSession = MutableStateFlow(
        runCatching {
            val raw = companionPrefs.getString("cloud_ai_hub_json", null)
            if (raw.isNullOrBlank()) CloudAiHubSessionState()
            else CloudAiHubEngine.hubJson.decodeFromString(CloudAiHubSessionState.serializer(), raw)
        }.getOrDefault(CloudAiHubSessionState())
    )
    val cloudAiSession: StateFlow<CloudAiHubSessionState> = _cloudAiSession.asStateFlow()

    private val _cloudCatalog = MutableStateFlow(CloudAiHubEngine.defaultCatalog())
    val cloudCatalog: StateFlow<CloudProvidersCatalog> = _cloudCatalog.asStateFlow()

    private val _cloudCatalogLoading = MutableStateFlow(false)
    val cloudCatalogLoading: StateFlow<Boolean> = _cloudCatalogLoading.asStateFlow()

    private var activeCloudCancelFlag = AtomicBoolean(false)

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

    private val _isUnlocked = MutableStateFlow(savedStateHandle.get<Boolean>("isUnlocked") ?: false)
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

    private val _showBreathPacer = MutableStateFlow(false)
    val showBreathPacer: StateFlow<Boolean> = _showBreathPacer.asStateFlow()

    private val _showFocusSession = MutableStateFlow(false)
    val showFocusSession: StateFlow<Boolean> = _showFocusSession.asStateFlow()

    private val _focusLinkedBlockId = MutableStateFlow<String?>(null)
    val focusLinkedBlockId: StateFlow<String?> = _focusLinkedBlockId.asStateFlow()

    private val _showCopilot = MutableStateFlow(false)
    val showCopilot: StateFlow<Boolean> = _showCopilot.asStateFlow()

    private val _showBackupHub = MutableStateFlow(false)
    val showBackupHub: StateFlow<Boolean> = _showBackupHub.asStateFlow()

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
        viewModelScope.launch {
            val snapshot = synchronized(_ecosystemUndoSnapshots) {
                val found = _ecosystemUndoSnapshots.firstOrNull { it.rippleId == rippleId }
                if (found != null) {
                    _ecosystemUndoSnapshots.remove(found)
                }
                found
            }
            if (snapshot != null) {
                updateState { current ->
                    EcosystemCascadeAndUndoEngine.applyUndoSnapshot(current, snapshot, rippleId)
                }
                _activeRippleToast.value = null
                showToast("Action undone")
            } else {
                showToast("Cannot undo action")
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

    private val stateMutationMutex = Mutex()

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

    private val pluginIoDispatcher = Dispatchers.IO.limitedParallelism(1)
    val pluginStore = IsolatedPluginStore(application.filesDir)
    val hostCompatibilityProfile = HostCompatibilityProfile()
    val hostCommandBroker = HostCommandBroker()

    private val _pluginRegistry = MutableStateFlow<List<InstalledPluginRecord>>(emptyList())
    val pluginRegistry: StateFlow<List<InstalledPluginRecord>> = _pluginRegistry.asStateFlow()

    private val _selectedPluginId = MutableStateFlow<String?>(savedStateHandle.get<String>("selectedPluginId"))
    val selectedPluginId: StateFlow<String?> = _selectedPluginId.asStateFlow()

    private val _activePluginBundle = MutableStateFlow<PluginPackageBundle?>(null)
    val activePluginBundle: StateFlow<PluginPackageBundle?> = _activePluginBundle.asStateFlow()

    private val _activePluginState = MutableStateFlow<PluginInstanceState?>(null)
    val activePluginState: StateFlow<PluginInstanceState?> = _activePluginState.asStateFlow()

    private val _activePluginRender = MutableStateFlow<PluginRenderResult?>(null)
    val activePluginRender: StateFlow<PluginRenderResult?> = _activePluginRender.asStateFlow()

    private val _todayPluginSlotItems = MutableStateFlow<List<Pair<InstalledPluginRecord, PluginRenderResult>>>(emptyList())
    val todayPluginSlotItems: StateFlow<List<Pair<InstalledPluginRecord, PluginRenderResult>>> = _todayPluginSlotItems.asStateFlow()

    // Phase 6: Safe Host Contributions, Projections, Federated Search & Brokered Proposals
    private val _todaySlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val todaySlotContributions: StateFlow<List<HostSlotContributionItem>> = _todaySlotContributions.asStateFlow()

    private val _quickActionSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val quickActionSlotContributions: StateFlow<List<HostSlotContributionItem>> = _quickActionSlotContributions.asStateFlow()

    private val _growthSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val growthSlotContributions: StateFlow<List<HostSlotContributionItem>> = _growthSlotContributions.asStateFlow()

    private val _systemsSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val systemsSlotContributions: StateFlow<List<HostSlotContributionItem>> = _systemsSlotContributions.asStateFlow()

    private val _insightsSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val insightsSlotContributions: StateFlow<List<HostSlotContributionItem>> = _insightsSlotContributions.asStateFlow()

    private val _timeBlockSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val timeBlockSlotContributions: StateFlow<List<HostSlotContributionItem>> = _timeBlockSlotContributions.asStateFlow()

    private val _settingsSlotContributions = MutableStateFlow<List<HostSlotContributionItem>>(emptyList())
    val settingsSlotContributions: StateFlow<List<HostSlotContributionItem>> = _settingsSlotContributions.asStateFlow()

    private val _searchProviderCount = MutableStateFlow(0)
    val searchProviderCount: StateFlow<Int> = _searchProviderCount.asStateFlow()

    private val _pendingHostCommandProposals = MutableStateFlow<List<HostCommandProposal>>(emptyList())
    val pendingHostCommandProposals: StateFlow<List<HostCommandProposal>> = _pendingHostCommandProposals.asStateFlow()

    private val _federatedSearchQuery = MutableStateFlow("")
    val federatedSearchQuery: StateFlow<String> = _federatedSearchQuery.asStateFlow()

    private val _federatedSearchHits = MutableStateFlow<List<FederatedPluginSearchHit>>(emptyList())
    val federatedSearchHits: StateFlow<List<FederatedPluginSearchHit>> = _federatedSearchHits.asStateFlow()

    // Phase 7: Declarative Appearance & Media Extensions
    private val _pluginsStudioTab = MutableStateFlow("library")
    val pluginsStudioTab: StateFlow<String> = _pluginsStudioTab.asStateFlow()

    private val _latestTodayProjection = MutableStateFlow(PluginHostContributionsEngine.PREVIEW_TODAY_PROJECTION)
    val latestTodayProjection: StateFlow<TodaySummaryProjection> = _latestTodayProjection.asStateFlow()

    private val _latestTimeBlockProjection = MutableStateFlow(PluginHostContributionsEngine.PREVIEW_TIME_BLOCK_PROJECTION)
    val latestTimeBlockProjection: StateFlow<TimeBlockSummaryProjection> = _latestTimeBlockProjection.asStateFlow()

    private val _discoveredAppearanceCatalog = MutableStateFlow(
        PluginAppearanceAndMediaEngine.discoverInstalledAppearanceCatalog(pluginStore, hostCompatibilityProfile)
    )
    val discoveredAppearanceCatalog: StateFlow<DiscoveredAppearanceCatalog> = _discoveredAppearanceCatalog.asStateFlow()

    private val _activeAppearanceSelection = MutableStateFlow(HostAppearanceSelection())
    val activeAppearanceSelection: StateFlow<HostAppearanceSelection> = _activeAppearanceSelection.asStateFlow()

    private val _lastThemeAuditReport = MutableStateFlow<ThemePackAuditReport?>(
        PluginAppearanceAndMediaEngine.auditAndApplyThemePack(PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.first())
    )
    val lastThemeAuditReport: StateFlow<ThemePackAuditReport?> = _lastThemeAuditReport.asStateFlow()

    private val _activeThemePack = MutableStateFlow(PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.first())
    val activeThemePack: StateFlow<PluginThemePack> = _activeThemePack.asStateFlow()

    private val _activeFontPack = MutableStateFlow(PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS.first())
    val activeFontPack: StateFlow<PluginFontPack> = _activeFontPack.asStateFlow()

    private val _resolvedFontScale = MutableStateFlow(1.0)
    val resolvedFontScale: StateFlow<Double> = _resolvedFontScale.asStateFlow()

    private val _resolvedMotionRuntime = MutableStateFlow(
        PluginAppearanceAndMediaEngine.resolveEffectiveMotion(PluginAppearanceAndMediaEngine.BUILTIN_MOTION_PACKS[1], hostReducedMotion = false)
    )
    val resolvedMotionRuntime: StateFlow<ResolvedMotionRuntime> = _resolvedMotionRuntime.asStateFlow()

    private val _lastRingtoneStatusMessage = MutableStateFlow("Non-alarm cue media isolated from phone alarms.")
    val lastRingtoneStatusMessage: StateFlow<String> = _lastRingtoneStatusMessage.asStateFlow()

    private val _pendingStagedPluginReport = MutableStateFlow<PluginValidationReport?>(null)
    val pendingStagedPluginReport: StateFlow<PluginValidationReport?> = _pendingStagedPluginReport.asStateFlow()

    private val _pendingStagedPluginRecord = MutableStateFlow<InstalledPluginRecord?>(null)
    val pendingStagedPluginRecord: StateFlow<InstalledPluginRecord?> = _pendingStagedPluginRecord.asStateFlow()

    private val _pluginDataExportPreview = MutableStateFlow<String?>(null)
    val pluginDataExportPreview: StateFlow<String?> = _pluginDataExportPreview.asStateFlow()

    private val _orphanedPluginData = MutableStateFlow<List<OrphanedPluginDataSummary>>(emptyList())
    val orphanedPluginData: StateFlow<List<OrphanedPluginDataSummary>> = _orphanedPluginData.asStateFlow()

    private val _pendingRelinkPreview = MutableStateFlow<Pair<OrphanedPluginDataSummary, RelinkValidationReport>?>(null)
    val pendingRelinkPreview: StateFlow<Pair<OrphanedPluginDataSummary, RelinkValidationReport>?> = _pendingRelinkPreview.asStateFlow()

    private val _pendingDataImportPreview = MutableStateFlow<StagedDataImportPreview?>(null)
    val pendingDataImportPreview: StateFlow<StagedDataImportPreview?> = _pendingDataImportPreview.asStateFlow()

    private val _lastPluginRuntimeError = MutableStateFlow<String?>(null)
    private val _activePluginSlotUiState = MutableStateFlow(
        PluginSlotRenderer.resolveSlotState(null, null, null, null, null)
    )
    val activePluginSlotUiState: StateFlow<PluginSlotUiState> = _activePluginSlotUiState.asStateFlow()

    private val _pluginEditorSession = MutableStateFlow(restoreInitialEditorSession())
    val pluginEditorSession: StateFlow<PluginEditorSession> = _pluginEditorSession.asStateFlow()

    private val _editorCompatibilityReport = MutableStateFlow(
        PluginVisualBuilderEngine.evaluateCompatibility(_pluginEditorSession.value.draft, hostCompatibilityProfile)
    )
    val editorCompatibilityReport: StateFlow<BuilderCompatibilityReport> = _editorCompatibilityReport.asStateFlow()

    private val _editorGateReport = MutableStateFlow<PreExportGateReport?>(null)
    val editorGateReport: StateFlow<PreExportGateReport?> = _editorGateReport.asStateFlow()

    private val _editorExportedBloomDraftJson = MutableStateFlow<String?>(null)
    val editorExportedBloomDraftJson: StateFlow<String?> = _editorExportedBloomDraftJson.asStateFlow()

    private val _pluginSimulationReport = MutableStateFlow<PluginSimulationReport?>(null)
    val pluginSimulationReport: StateFlow<PluginSimulationReport?> = _pluginSimulationReport.asStateFlow()

    private val _pluginDrafts = MutableStateFlow<List<EditorDraftDocument>>(emptyList())
    val pluginDrafts: StateFlow<List<EditorDraftDocument>> = _pluginDrafts.asStateFlow()

    private val _exportContextPreview = MutableStateFlow<ExportContextPreview?>(null)
    val exportContextPreview: StateFlow<ExportContextPreview?> = _exportContextPreview.asStateFlow()

    private val _pendingAiDraftPreview = MutableStateFlow<AiDraftValidationPreview?>(null)
    val pendingAiDraftPreview: StateFlow<AiDraftValidationPreview?> = _pendingAiDraftPreview.asStateFlow()

    private val _draftHistory = MutableStateFlow<List<DraftHistoryCheckpoint>>(emptyList())
    val draftHistory: StateFlow<List<DraftHistoryCheckpoint>> = _draftHistory.asStateFlow()

    private val _lastAutosaveEpochMs = MutableStateFlow<Long?>(null)
    val lastAutosaveEpochMs: StateFlow<Long?> = _lastAutosaveEpochMs.asStateFlow()

    private val _pendingRecoveryPrompt = MutableStateFlow<EditorRecoverySnapshot?>(null)
    val pendingRecoveryPrompt: StateFlow<EditorRecoverySnapshot?> = _pendingRecoveryPrompt.asStateFlow()

    private var autosaveRecoveryJob: Job? = null
    private var editorDiskRecoveryChecked = false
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
                val loaded = repository.ensureInitialized()
                scheduler.runWatchdogReconciliation(source = "app_open")
                scheduler.scheduleAllFromRoom()
                refreshAlarmHealthInternal()
                loadSelfTestStateAndRefreshRebootLog()
                _selfTestInspector.value = selfTestRunner.inspectLiveScheduleState()
                val today = DateTimeUtils.todayStr()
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
                val activeTimer = updated.activeTimeBlockTimer
                if (activeTimer != null && activeTimer.phase != "ended") {
                    val recovered = TimeBlockTimerEngine.recoverSessionAfterRestart(
                        session = activeTimer,
                        nowEpochMs = System.currentTimeMillis()
                    )
                    if (recovered != null) {
                        syncMonotonicAnchor(recovered)
                        updated = updated.copy(activeTimeBlockTimer = recovered)
                        changed = true
                    }
                } else {
                    syncMonotonicAnchor(null)
                }
                if (changed) {
                    repository.persistFullState(updated)
                }
                hydrateMissingCompanionPrefsFromState(updated)
                withContext(pluginIoDispatcher) {
                    restoreEditorSessionFromDiskIfNeeded()
                    refreshPluginsInternal()
                }
            }.onFailure { err ->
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

    fun markUnlocked() {
        _isUnlocked.value = true
        savedStateHandle["isUnlocked"] = true
        viewModelScope.launch(Dispatchers.IO) {
            repository.settingsStore.resetPinAttempts()
        }
    }

    suspend fun verifyPinWithRateLimit(inputPin: String): Boolean = withContext(Dispatchers.Default) {
        val snap = prefs.value
        val lockout = com.selfcarehero.nativeapp.domain.PinLockoutState(
            failedAttempts = snap.pinFailedAttempts,
            lockedUntilEpochMs = snap.pinLockedUntilEpochMs
        )
        if (com.selfcarehero.nativeapp.domain.PinAttemptLimiter.isLockedOut(lockout)) {
            return@withContext false
        }
        val stored = appState.value.pinHash
        val ok = com.selfcarehero.nativeapp.domain.PinSecurity.verifyPin(inputPin, stored)
        if (ok) {
            withContext(Dispatchers.IO) {
                repository.settingsStore.resetPinAttempts()
            }
            if (com.selfcarehero.nativeapp.domain.PinSecurity.isLegacyHash(stored)) {
                val upgradedHash = com.selfcarehero.nativeapp.domain.PinSecurity.hashPin(inputPin)
                val cur = appState.value
                withContext(Dispatchers.IO) {
                    repository.settingsStore.setPin(
                        rawPin = inputPin,
                        lockApp = cur.lockAppLaunch,
                        lockJournal = cur.lockJournal,
                        lockUrges = cur.lockUrges,
                        lockReviews = cur.lockReviews == true,
                        biometricEnabled = cur.biometricUnlockEnabled == true,
                        precomputedHash = upgradedHash
                    )
                }
                updateState { s -> s.copy(pinHash = upgradedHash) }
            }
        } else {
            withContext(Dispatchers.IO) {
                repository.settingsStore.recordPinFailure()
            }
        }
        ok
    }

    fun lockSession() {
        _isUnlocked.value = false
        savedStateHandle["isUnlocked"] = false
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
    fun setBreathPacerOpen(open: Boolean) { _showBreathPacer.value = open }
    fun setCopilotOpen(open: Boolean) { _showCopilot.value = open }
    fun setBackupHubOpen(open: Boolean) { _showBackupHub.value = open }

    fun openFocusSession(linkedBlockId: String? = null) {
        _focusLinkedBlockId.value = linkedBlockId
        _showFocusSession.value = true
    }

    fun closeFocusSession() {
        _showFocusSession.value = false
        _focusLinkedBlockId.value = null
    }

    fun completeFocusSession(
        blockId: String?,
        durationMinutes: Int,
        title: String,
        targetMinutes: Int = durationMinutes,
        outcome: String = FocusSessionOutcome.COMPLETED.id
    ) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val safeActual = max(1, durationMinutes)
        val safePlanned = max(1, targetMinutes)
        val outcomeEnum = FocusSessionOutcome.fromId(outcome)

        updateStateWithRipple(nowMs = now) { s ->
            EcosystemCascadeAndUndoEngine.applyFocusSessionCompletedCascade(
                state = s,
                blockId = blockId,
                focusMinutes = safeActual,
                title = title.ifBlank { "Deep Focus Sprint" },
                targetMinutes = safePlanned,
                outcome = outcomeEnum.id,
                nowMs = now,
                todayStr = today
            )
        }
    }

    private var timerMonotonicSessionId: String? = null
    private var timerMonotonicPhase: String? = null
    private var timerMonotonicAnchorMs: Long = 0L
    private var lastTimerFinalizeSessionId: String? = null

    private fun syncMonotonicAnchor(session: ActiveTimeBlockTimerSession?) {
        if (session == null || session.phase == "ended") {
            timerMonotonicSessionId = null
            timerMonotonicPhase = null
            timerMonotonicAnchorMs = 0L
            return
        }
        timerMonotonicSessionId = session.sessionId
        timerMonotonicPhase = session.phase
        timerMonotonicAnchorMs = SystemClock.elapsedRealtime()
    }

    private fun monotonicDeltaSecondsOrNull(session: ActiveTimeBlockTimerSession): Int? {
        if (timerMonotonicSessionId != session.sessionId ||
            timerMonotonicPhase != session.phase ||
            timerMonotonicAnchorMs <= 0L
        ) {
            return null
        }
        return ((SystemClock.elapsedRealtime() - timerMonotonicAnchorMs) / 1000L).toInt().coerceIn(0, 12 * 3600)
    }

    fun startPersistedTimer(
        blockId: String? = null,
        title: String? = null,
        targetMinutes: Int? = null,
        variant: String? = null
    ) {
        val nowMs = System.currentTimeMillis()
        val nowTime = DateTimeUtils.nowTimeStr()
        val today = DateTimeUtils.todayStr()
        lastTimerFinalizeSessionId = null
        updateState(rescheduleAlarms = false, toast = "Focus timer running") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val linked = blockId?.let { id -> tbState.tasks.firstOrNull { it.id == id } }
            val chosenVariant = variant ?: linked?.activeScopeVariant ?: "standard"
            val resolvedTitle = title?.trim()?.takeIf { it.isNotEmpty() }
                ?: linked?.let { TimeBlockLifecycleEngine.resolveEffectiveBlockTitle(it) }
                ?: "Deep Focus Sprint"
            val resolvedDuration = targetMinutes?.coerceIn(1, 240)
                ?: linked?.let { TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(it) }
                ?: 25
            val shortRest = (tbState.settings.shortRestMinutes ?: 5).coerceIn(1, 60)
            val session = TimeBlockTimerEngine.startSession(
                linkedBlockId = linked?.id,
                title = resolvedTitle,
                category = linked?.category ?: "deep-work",
                targetWorkMinutes = resolvedDuration,
                shortRestMinutes = shortRest,
                variant = chosenVariant,
                nowEpochMs = nowMs
            )
            syncMonotonicAnchor(session)
            val updatedTasks = if (linked != null) {
                TimeBlockLifecycleEngine.startTimeBlock(
                    tasks = tbState.tasks,
                    blockId = linked.id,
                    nowTimeStr = nowTime,
                    todayStr = today
                )
            } else {
                tbState.tasks
            }
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updatedTasks), s, nowMs)
                .copy(activeTimeBlockTimer = session)
        }
    }

    fun pausePersistedTimer() {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = "Timer paused — paused time is excluded from work") { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            val monoDelta = monotonicDeltaSecondsOrNull(cur)
            val paused = TimeBlockTimerEngine.pauseSession(cur, nowMs, monoDelta)
            syncMonotonicAnchor(paused)
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTasks = if (!paused.linkedBlockId.isNullOrBlank()) {
                TimeBlockLifecycleEngine.pauseTimeBlock(tbState.tasks, paused.linkedBlockId, "Timer paused calmly")
            } else {
                tbState.tasks
            }
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
                .copy(activeTimeBlockTimer = paused)
        }
    }

    fun resumePersistedTimer() {
        val nowMs = System.currentTimeMillis()
        val nowTime = DateTimeUtils.nowTimeStr()
        val today = DateTimeUtils.todayStr()
        updateState(rescheduleAlarms = false, toast = "Timer resumed") { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            val monoDelta = monotonicDeltaSecondsOrNull(cur)
            val resumed = TimeBlockTimerEngine.resumeSession(cur, nowMs, monoDelta)
                .copy(recoveredFromRestart = false)
            syncMonotonicAnchor(resumed)
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTasks = if (!resumed.linkedBlockId.isNullOrBlank()) {
                TimeBlockLifecycleEngine.resumeTimeBlock(tbState.tasks, resumed.linkedBlockId, nowTime, today)
            } else {
                tbState.tasks
            }
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
                .copy(activeTimeBlockTimer = resumed)
        }
    }

    fun startPersistedTimerRest(restKind: String, restMinutes: Int = 5) {
        val nowMs = System.currentTimeMillis()
        val label = when (restKind) {
            "long_rest" -> "Long rest started"
            "custom_rest" -> "Custom rest (${restMinutes}m) started"
            else -> "Short rest (${restMinutes}m) started"
        }
        updateState(rescheduleAlarms = false, toast = label) { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            val monoDelta = monotonicDeltaSecondsOrNull(cur)
            val rested = TimeBlockTimerEngine.startRestPhase(cur, restKind, restMinutes, nowMs, monoDelta)
            syncMonotonicAnchor(rested)
            s.copy(activeTimeBlockTimer = rested)
        }
    }

    fun resumeWorkFromRest() {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = "Back to work interval") { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            val monoDelta = monotonicDeltaSecondsOrNull(cur)
            val resumed = TimeBlockTimerEngine.resumeWorkFromRest(cur, nowMs, monoDelta)
            syncMonotonicAnchor(resumed)
            s.copy(activeTimeBlockTimer = resumed)
        }
    }

    fun extendPersistedTimer(extraMinutes: Int) {
        val safeExtra = extraMinutes.coerceIn(1, 120)
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = "Extended work interval by +${safeExtra}m") { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            val monoDelta = monotonicDeltaSecondsOrNull(cur)
            val extended = TimeBlockTimerEngine.extendWorkSession(cur, safeExtra, nowMs, monoDelta)
            syncMonotonicAnchor(extended)
            s.copy(activeTimeBlockTimer = extended)
        }
    }

    fun switchTimerToSmallerVersion(smallerMinutes: Int = 15, smallerTitle: String? = null) {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = "Switched to smaller ${smallerMinutes}m scope") { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            val monoDelta = monotonicDeltaSecondsOrNull(cur)
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val linked = cur.linkedBlockId?.let { id -> tbState.tasks.firstOrNull { it.id == id } }
            val targetMins = smallerMinutes.coerceIn(5, 120)
            val targetTitle = smallerTitle?.takeIf { it.isNotBlank() }
                ?: linked?.minimumTitle?.takeIf { it.isNotBlank() }
                ?: cur.title
            val updatedTimer = TimeBlockTimerEngine.switchToSmallerVersion(
                session = cur,
                smallerMinutes = targetMins,
                smallerTitle = targetTitle,
                nowEpochMs = nowMs,
                monotonicElapsedDeltaSeconds = monoDelta
            )
            syncMonotonicAnchor(updatedTimer)
            val nextTasks = if (linked != null) {
                tbState.tasks.map { tb ->
                    if (tb.id == linked.id) tb.copy(activeScopeVariant = "minimum", estimatedDurationMinutes = targetMins) else tb
                }
            } else {
                tbState.tasks
            }
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
                .copy(activeTimeBlockTimer = updatedTimer)
        }
    }

    fun logTimerInterruption(reason: String, pauseTimer: Boolean = true) {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = if (pauseTimer) "Interruption logged & timer paused" else "Interruption logged") { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            val monoDelta = monotonicDeltaSecondsOrNull(cur)
            val updated = TimeBlockTimerEngine.logInterruption(cur, reason, pauseTimer, nowMs, monoDelta)
            syncMonotonicAnchor(updated)
            s.copy(activeTimeBlockTimer = updated)
        }
    }

    fun finishPersistedTimer(outcomeOverride: String? = null, notes: String? = null) {
        val today = DateTimeUtils.todayStr()
        val nowMs = System.currentTimeMillis()
        val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
        val nowTime = DateTimeUtils.nowTimeStr()
        updateStateWithRipple(rescheduleAlarms = true, toastOverride = "Focus interval saved", nowMs = nowMs) { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateStateWithRipple null
            if (cur.phase == "ended" || lastTimerFinalizeSessionId == cur.sessionId) {
                return@updateStateWithRipple null
            }
            lastTimerFinalizeSessionId = cur.sessionId
            val monoDelta = monotonicDeltaSecondsOrNull(cur)
            val summary = TimeBlockTimerEngine.finalizeSession(
                session = cur,
                outcomeOverride = outcomeOverride,
                notesOverride = notes,
                nowEpochMs = nowMs,
                monotonicElapsedDeltaSeconds = monoDelta
            )
            syncMonotonicAnchor(null)
            val safeOutcome = when (summary.outcome) {
                "partly_done" -> FocusSessionOutcome.PARTLY_DONE
                "interrupted" -> FocusSessionOutcome.INTERRUPTED
                else -> FocusSessionOutcome.COMPLETED
            }
            val actualMins = max(1, summary.actualWorkMinutes)
            val rewards = FocusSessionEngine.calculateFocusRewards(actualMins, safeOutcome)
            var matchedCategory = "focus"
            var backTriggered = emptyList<String>()
            val affectedHubs = mutableListOf("focus", "progression")

            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = matchedCategory,
                actionTitle = "Focus: ${cur.title}",
                summary = "Completed ${actualMins}m '${cur.title}' (+${rewards.xp} XP)",
                affectedHubs = affectedHubs,
                xpDelta = rewards.xp,
                coinsDelta = rewards.coins,
                nowMs = nowMs,
                todayStr = today
            ) { base ->
                var nextState = base.copy(
                    ev = base.ev + EventRecord(
                        t = nowMs,
                        d = today,
                        n = "focus_${summary.linkedBlockId ?: nowMs}",
                        c = 1,
                        x = rewards.xp
                    ),
                    coins = base.coins + rewards.coins,
                    activeTimeBlockTimer = null
                )
                if (!summary.linkedBlockId.isNullOrBlank()) {
                    val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(nextState)
                    val isDone = summary.outcome == "completed" || summary.outcome == "overran"
                    val nextTasks = tbState.tasks.map { tb ->
                        if (tb.id == summary.linkedBlockId) {
                            matchedCategory = when (tb.category) {
                                "body", "fitness", "health" -> "workout"
                                "study", "learn", "reading" -> "reading"
                                else -> "focus"
                            }
                            tb.copy(
                                completed = isDone,
                                completedAt = if (isDone) nowIso else tb.completedAt,
                                actualEndTime = nowTime,
                                actualDurationMinutes = actualMins,
                                outcome = summary.outcome,
                                status = if (isDone) "done" else if (summary.outcome == "interrupted") "paused" else "planned",
                                actualNotes = summary.notes ?: tb.actualNotes,
                                checkInStatus = "resolved",
                                checkInCompletedAt = nowIso
                            )
                        } else tb
                    }
                    affectedHubs.add("time_blocking")
                    nextState = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), nextState, nowMs)
                    if (isDone) {
                        val completedBlock = nextTasks.firstOrNull { it.id == summary.linkedBlockId }
                        if (completedBlock != null) {
                            val back = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(nextState, completedBlock, today, nowMs)
                            backTriggered = back.triggeredLinks
                            nextState = back.nextState
                        }
                    }
                }
                nextState
            }.let { wrapped ->
                if (matchedCategory != "focus" || backTriggered.isNotEmpty()) {
                    val suffix = if (backTriggered.isNotEmpty()) " • ${backTriggered.joinToString(", ")}" else ""
                    val updatedRipple = wrapped.ripple.copy(
                        sourceHub = matchedCategory,
                        summary = "${wrapped.ripple.summary}$suffix",
                        affectedHubs = (wrapped.ripple.affectedHubs + affectedHubs).distinct()
                    )
                    wrapped.copy(
                        nextState = wrapped.nextState.copy(
                            ecosystemFeed = listOf(updatedRipple) + wrapped.nextState.ecosystemFeed.orEmpty().drop(1)
                        ),
                        ripple = updatedRipple
                    )
                } else wrapped
            }
        }
    }

    fun cancelPersistedTimer() {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = "Timer cancelled — scheduled block kept") { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            syncMonotonicAnchor(null)
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTasks = if (!cur.linkedBlockId.isNullOrBlank()) {
                tbState.tasks.map { tb ->
                    if (tb.id == cur.linkedBlockId && tb.status == "inProgress") {
                        tb.copy(status = "planned", actualStartTime = null)
                    } else tb
                }
            } else {
                tbState.tasks
            }
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
                .copy(activeTimeBlockTimer = null)
        }
    }

    fun dismissTimerRecoveredNotice() {
        updateState(rescheduleAlarms = false) { s ->
            val cur = s.activeTimeBlockTimer ?: return@updateState s
            s.copy(activeTimeBlockTimer = cur.copy(recoveredFromRestart = false))
        }
    }

    fun showToast(message: String) {
        _toastMessage.value = message
        viewModelScope.launch {
            delay(2800)
            if (_toastMessage.value == message) {
                _toastMessage.value = null
            }
        }
    }

    private fun updateState(
        rescheduleAlarms: Boolean = false,
        toast: String? = null,
        transform: (AppState) -> AppState
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                stateMutationMutex.withLock {
                    val current = repository.getCurrentAppStateSync()
                    val next = transform(current)
                    val beforeLvl = XpAndStreakEngine.computeProgression(current.ev).level
                    val afterProg = XpAndStreakEngine.computeProgression(next.ev)
                    repository.persistFullState(next)
                    if (rescheduleAlarms) {
                        scheduler.scheduleAllFromRoom()
                        refreshAlarmHealth()
                    }
                    if (afterProg.level > beforeLvl) {
                        showToast("🎉 Level Up! You reached Level ${afterProg.level} (${afterProg.rankTitle})!")
                    } else if (toast != null) {
                        showToast(toast)
                    }
                    sendWidgetUpdateBroadcast()
                }
            }.onFailure { err ->
                showToast("Could not save change locally: ${err.message ?: "try again"}")
            }
        }
    }

    private fun updateStateWithRipple(
        rescheduleAlarms: Boolean = false,
        toastOverride: String? = null,
        nowMs: Long = System.currentTimeMillis(),
        buildCascade: (AppState) -> EcosystemCascadeAndUndoEngine.CascadeResult?
    ) {
        updateState(rescheduleAlarms = rescheduleAlarms) { current ->
            val cascade = buildCascade(current) ?: return@updateState current
            recordUndoSnapshot(
                EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(
                    state = current,
                    rippleId = cascade.ripple.id,
                    nowMs = nowMs
                )
            )
            showUndoableRippleToast(toastOverride ?: cascade.ripple.summary, cascade.ripple.id)
            cascade.nextState
        }
    }

    private fun sendWidgetUpdateBroadcast() {
        runCatching {
            val intent = Intent("com.selfcarehero.nativeapp.ACTION_WIDGET_UPDATE").apply {
                setPackage(getApplication<Application>().packageName)
            }
            getApplication<Application>().sendBroadcast(intent)
        }
    }

    // === THEME, HEADER, MVD & RESILIENCE ===
    fun toggleDarkMode() {
        viewModelScope.launch(Dispatchers.IO) {
            stateMutationMutex.withLock {
                val curr = repository.getCurrentAppStateSync()
                val nextDark = !(prefs.value.isDarkMode ?: curr.isDarkMode)
                repository.settingsStore.setDarkMode(nextDark)
                repository.persistFullState(curr.copy(isDarkMode = nextDark))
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
        updateState { s ->
            val next = XpAndStreakEngine.useRestDayToken(s, today)
            if (next != null) {
                showToast("🛡️ Rest-Day Shield applied! Streak preserved.")
                next
            } else {
                showToast("No Rest-Day Shield tokens left — earn or buy one in Rewards!")
                s
            }
        }
    }

    fun claimComebackBonus() {
        val cb = appState.value.comebackBonus ?: return
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateState(toast = "🌟 Claimed +${cb.bonusXp} XP & +${cb.bonusCoins} 🪙!") { s ->
            s.copy(
                ev = s.ev + EventRecord(t = now, d = today, n = "comeback_bonus", c = 1, x = cb.bonusXp),
                coins = s.coins + cb.bonusCoins,
                comebackBonus = cb.copy(pending = false)
            )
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

    private fun pushMindMapUndo(label: String, state: AppState) {
        val snap = MindMapUndoSnapshot(
            label = label,
            nodes = state.nodes,
            habitStacks = state.habitStacks
        )
        _mindMapUndoStack.value = (_mindMapUndoStack.value + snap).takeLast(12)
    }

    fun undoLastMindMapChange() {
        val stack = _mindMapUndoStack.value
        val last = stack.lastOrNull() ?: return
        _mindMapUndoStack.value = stack.dropLast(1)
        updateState(toast = "Undid: ${last.label}") { s ->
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
        pushMindMapUndo("Create '${created.n}'", current)
        updateState(toast = "Created pillar '${created.n}'") { s ->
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
        pushMindMapUndo("Add '${created.n}'", current)
        updateState(toast = "Added '${created.n}' to Mind Map") { s ->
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
        pushMindMapUndo("Edit '${title.trim()}'", appState.value)
        updateState(toast = "Updated '${title.trim()}'") { s ->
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
        pushMindMapUndo("Move '$movedLabel'", current)
        updateState(toast = "Moved '$movedLabel' under $destLabel") { s ->
            val (nextNodes, result) = MindMapEngine.moveNodeToParent(s.nodes, nodeId, newParentId)
            if (result.valid) s.copy(nodes = nextNodes) else s
        }
        return true
    }

    fun reorderMindMapSibling(nodeId: String, direction: String) {
        val current = appState.value
        val nextPreview = MindMapEngine.reorderSibling(current.nodes, nodeId, direction)
        if (nextPreview == current.nodes) return
        pushMindMapUndo("Reorder node", current)
        updateState(toast = "Reordered Mind Map branch") { s ->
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
        pushMindMapUndo("Link '$srcName' → '$dstName'", current)
        updateState(toast = "Linked '$srcName' → '$dstName'") { s ->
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
        val current = appState.value
        pushMindMapUndo("Remove relationship", current)
        updateState(toast = "Removed relationship link") { s ->
            s.copy(habitStacks = MindMapEngine.removeRelationship(s.habitStacks, sourceId, targetId))
        }
    }

    fun archiveMindMapSubtree(nodeId: String, archived: Boolean) {
        val current = appState.value
        val label = current.nodes.firstOrNull { it.id == nodeId }?.n ?: "branch"
        pushMindMapUndo(if (archived) "Archive '$label'" else "Restore '$label'", current)
        updateState(toast = if (archived) "Archived '$label' (undoable)" else "Restored '$label'") { s ->
            val (nextNodes, _) = MindMapEngine.archiveNodeSubtree(s.nodes, nodeId, archived)
            s.copy(nodes = nextNodes)
        }
    }

    fun deleteMindMapSubtree(nodeId: String) {
        val current = appState.value
        val label = current.nodes.firstOrNull { it.id == nodeId }?.n ?: "branch"
        val now = System.currentTimeMillis()
        pushMindMapUndo("Delete '$label'", current)
        updateState(toast = "Deleted '$label' — tap Undo to restore") { s ->
            EntityRelationEngine.deleteNodeSubtreeAndCascade(s, nodeId, now)
        }
    }

    fun completeRoutine(routine: RoutineFlow) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateState(toast = "✨ Completed '${routine.name}' (+30 XP, +5 🪙)!") { s ->
            s.copy(
                ev = s.ev + EventRecord(t = now, d = today, n = "routine_${routine.id}", c = 1, x = 30),
                coins = s.coins + 5
            )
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
        updateStateWithRipple(toastOverride = "SM-2 review saved (+15 XP)", nowMs = now) { s ->
            val targetTitle = s.learnedItems.orEmpty().firstOrNull { it.id == itemId }?.title ?: "Knowledge Card"
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "recall",
                actionTitle = "Recall: $targetTitle",
                summary = "SM-2 reviewed '$targetTitle' (grade $grade/5, +15 XP)",
                affectedHubs = listOf("recall", "progression"),
                xpDelta = 15,
                coinsDelta = 2,
                nowMs = now,
                todayStr = today
            ) { base ->
                val updated = base.learnedItems.orEmpty().map { item ->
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
                base.copy(
                    learnedItems = updated,
                    ev = base.ev + EventRecord(t = now, d = today, n = "sm2_$itemId", c = 1, x = 15),
                    coins = base.coins + 2
                )
            }
        }
    }

    fun addLearnedItem(title: String, takeaway: String, pillarId: String, category: String, prompt: String? = null, answer: String? = null) {
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        val item = LearnedItem(
            id = "li_$now",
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
        updateState(
            rescheduleAlarms = false,
            toast = "Captured '${newItem.title}' for recall (+10 XP)"
        ) { s ->
            s.copy(
                learnedItems = listOf(newItem) + s.learnedItems.orEmpty(),
                ev = s.ev + EventRecord(t = now, d = today, n = "feynman_capture_${newItem.id}", c = 1, x = 10),
                coins = s.coins + 2
            )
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
        updateStateWithRipple(
            rescheduleAlarms = false,
            toastOverride = "💎 Marked '${topic.title}' as Mastered (+15 XP)",
            nowMs = now
        ) { s ->
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "recall",
                actionTitle = "Mastered: ${topic.title}",
                summary = "Marked '${topic.title}' as Mastered (+15 XP)",
                affectedHubs = listOf("recall", "progression"),
                xpDelta = 15,
                coinsDelta = 2,
                nowMs = now,
                todayStr = today
            ) { base ->
                val nextLearned = if (topic.source == "learnedItems") {
                    base.learnedItems.orEmpty().map { li ->
                        if (li.id == topic.id) FeynmanEngine.buildMasteredLearnedItem(li, today, now) else li
                    }
                } else base.learnedItems

                val nextLearnStack = if (topic.source == "learnStack") {
                    base.learnStack.map { li ->
                        if (li.id == topic.id) FeynmanEngine.buildMasteredLearnItem(li, today, now) else li
                    }
                } else base.learnStack

                base.copy(
                    learnedItems = nextLearned,
                    learnStack = nextLearnStack,
                    ev = base.ev + EventRecord(t = now, d = today, n = "feynman_mastered_${topic.id}", c = 1, x = 15),
                    coins = base.coins + 2
                )
            }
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
            id = "rec_$now",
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
        updateStateWithRipple(
            rescheduleAlarms = false,
            toastOverride = "🧠 Recall saved • Next review: ${schedule.label} (+20 XP)",
            nowMs = now
        ) { s ->
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "recall",
                actionTitle = "Recall: ${topic.title}",
                summary = "Feynman recall on '${topic.title}' (next: ${schedule.label}, +20 XP)",
                affectedHubs = listOf("recall", "progression"),
                xpDelta = 20,
                coinsDelta = 3,
                nowMs = now,
                todayStr = today
            ) { base ->
                val updatedLearned = if (topic.source == "learnedItems") {
                    base.learnedItems.orEmpty().map { li ->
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
                } else base.learnedItems

                val updatedLearnStack = if (topic.source == "learnStack") {
                    base.learnStack.map { li ->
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
                } else base.learnStack

                base.copy(
                    learnedItems = updatedLearned,
                    learnStack = updatedLearnStack,
                    recallAttempts = (listOf(attempt) + base.recallAttempts.orEmpty()).take(120),
                    ev = base.ev + EventRecord(t = now, d = today, n = "feynman_${topic.id}", c = 1, x = 20),
                    coins = base.coins + 3
                )
            }
        }
    }

    private fun persistJournalStore(nextStore: JournalCompanionStoreSnapshot) {
        _journalCompanionStore.value = nextStore
        companionPrefs.edit().putString("journal_hub_json", JournalHubEngine.serializeStoreSnapshot(nextStore)).apply()
    }

    private fun persistVideoProgressMap(nextMap: Map<String, VideoPlaybackProgress>) {
        _videoProgressMap.value = nextMap
        companionPrefs.edit()
            .putString(
                "video_progress_json",
                LibraryResourceEngine.serializeVideoProgressStore(VideoProgressStoreSnapshot(items = nextMap))
            )
            .apply()
    }

    private fun applyRestoredCloudSession(nextSession: CloudAiHubSessionState) {
        _cloudAiSession.value = nextSession
        runCatching {
            companionPrefs.edit()
                .putString(
                    CompanionStorageContract.KEY_CLOUD_AI_HUB,
                    CloudAiHubEngine.hubJson.encodeToString(CloudAiHubSessionState.serializer(), nextSession)
                )
                .apply()
        }
    }

    private fun buildUnifiedExportState(base: AppState): AppState {
        return CompanionStateBackupBridge.attachCompanionStores(
            state = base,
            journalStore = _journalCompanionStore.value,
            videoProgressMap = _videoProgressMap.value,
            cloudAiSession = _cloudAiSession.value
        )
    }

    private suspend fun buildUnifiedExportJson(base: AppState? = null): String {
        val current = base ?: repository.getCurrentAppStateSync()
        val unified = buildUnifiedExportState(current)
        val payload = BackupEngine.createExportPayload(unified, variantId = "native")
        return SanctuaryJson.encodeToString(com.selfcarehero.nativeapp.domain.ExportPayload.serializer(), payload)
    }

    private fun hydrateMissingCompanionPrefsFromState(state: AppState) {
        val extracted = CompanionStateBackupBridge.extractCompanionStores(state)
        if (!companionPrefs.contains(CompanionStorageContract.KEY_JOURNAL_HUB) && extracted.journalStore != null) {
            persistJournalStore(extracted.journalStore)
        }
        if (!companionPrefs.contains(CompanionStorageContract.KEY_VIDEO_PROGRESS) && extracted.videoProgressMap != null) {
            persistVideoProgressMap(extracted.videoProgressMap)
        }
        if (!companionPrefs.contains(CompanionStorageContract.KEY_CLOUD_AI_HUB) && extracted.cloudAiSession != null) {
            applyRestoredCloudSession(extracted.cloudAiSession)
        }
    }

    private fun applyRestoredCompanionStores(restored: AppState) {
        val extracted = CompanionStateBackupBridge.extractCompanionStores(restored)
        extracted.journalStore?.let { persistJournalStore(it) }
        extracted.videoProgressMap?.let { persistVideoProgressMap(it) }
        extracted.cloudAiSession?.let { applyRestoredCloudSession(it) }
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
        awardReward: Boolean = true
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
        val currentStore = _journalCompanionStore.value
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
        persistJournalStore(
            currentStore.copy(
                metadataById = currentStore.metadataById + (entryId to meta),
                activeDraft = null
            )
        )
        val toastText = if (awardReward) "Reflection saved (+20 XP, +2 🪙)" else "Saved to Journal Hub"
        updateState(toast = toastText) { s ->
            s.copy(
                jr = listOf(entry) + s.jr,
                ev = if (awardReward) s.ev + EventRecord(t = now, d = today, n = "journal", c = 1, x = 20) else s.ev,
                coins = if (awardReward) s.coins + 2 else s.coins
            )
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
        val currentStore = _journalCompanionStore.value
        val prevMeta = currentStore.metadataById[entryId] ?: JournalHubMetadata(entryId = entryId, createdAtMs = now)
        val nextMeta = prevMeta.copy(
            title = validation.cleanTitle,
            entryType = entryType,
            updatedAtMs = now,
            links = links
        )
        persistJournalStore(currentStore.copy(metadataById = currentStore.metadataById + (entryId to nextMeta)))
        updateState(toast = "Updated journal entry") { s ->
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
        val currentStore = _journalCompanionStore.value
        persistJournalStore(currentStore.copy(metadataById = currentStore.metadataById - entryId))
        updateState(toast = "Permanently deleted entry") { s ->
            s.copy(jr = s.jr.filterNot { it.id == entryId })
        }
    }

    fun toggleVirtue(virtueKey: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val spec = VirtueEngine.findVirtue(virtueKey)
        updateState(
            toast = "Virtue '${spec.name}' updated"
        ) { s ->
            val outcome = VirtueEngine.toggleVirtueInRecords(s.virtueRecords, today, virtueKey, now)
            val nextEv = if (outcome.newlyUpheld) {
                s.ev + EventRecord(t = now, d = today, n = "virtue_$virtueKey", c = 1, x = 5)
            } else {
                s.ev
            }
            s.copy(
                virtueRecords = outcome.nextRecords,
                ev = nextEv
            )
        }
    }

    fun saveVirtueReflection(eveningReflection: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val trimmed = eveningReflection.trim()
        val alreadyAwarded = appState.value.virtueRecords
            .orEmpty()
            .firstOrNull { it.date == today }
            ?.eveningReflection
            ?.isNotBlank() == true
        updateState(
            toast = if (trimmed.isNotEmpty() && !alreadyAwarded) {
                "Evening virtue examination saved (+15 XP)"
            } else {
                "Evening virtue examination updated"
            }
        ) { s ->
            val nextRecords = VirtueEngine.saveVirtueReflectionInRecords(
                records = s.virtueRecords,
                todayStr = today,
                eveningReflection = trimmed,
                nowMs = now
            )
            val nextEv = if (trimmed.isNotEmpty() && !alreadyAwarded) {
                s.ev + EventRecord(t = now, d = today, n = "virtue_reflection", c = 1, x = 15)
            } else {
                s.ev
            }
            s.copy(
                virtueRecords = nextRecords,
                ev = nextEv
            )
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
        updateState(toast = "✨ ${periodType.replaceFirstChar { it.uppercase() }} Review completed (+50 XP, +10 🪙)!") { s ->
            val summary: ReviewPeriodSummary = AnalyticsAndReviewEngine.aggregateReviewPeriodData(s, periodType)
            val entry = WeeklyReviewEntry(
                id = "rev_$now",
                periodType = periodType,
                weekStartDate = startDate,
                weekEndDate = today,
                completedAt = now,
                winsText = winsText,
                frictionTags = frictionTags,
                frictionNotes = frictionNotes,
                xpAwarded = 50,
                coinsAwarded = 10,
                vitalityRating = vitalityRating.coerceIn(1, 5),
                nextPeriodCommitments = commitments,
                summary = summary
            )
            s.copy(
                weeklyReviews = listOf(entry) + s.weeklyReviews,
                ev = s.ev + EventRecord(t = now, d = today, n = "review_$periodType", c = 1, x = 50),
                coins = s.coins + 10
            )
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
        val xp = if (outcome == "SURFED" || outcome == "RESISTED") 25 else 10
        val coins = if (outcome == "SURFED" || outcome == "RESISTED") 4 else 1
        val item = UrgeItem(
            id = "urge_$now",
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
            coinsEarned = coins,
            xpEarned = xp
        )
        updateState(toast = "🌊 Urge wave logged ($outcome) +$xp XP, +$coins 🪙") { s ->
            s.copy(
                urges = listOf(item) + s.urges,
                ev = s.ev + EventRecord(t = now, d = today, n = "urge_surf", c = 1, x = xp),
                coins = s.coins + coins
            )
        }
    }

    fun addAntiGoal(name: String, triggerCue: String, replacement: String) {
        val today = DateTimeUtils.todayStr()
        updateState(toast = "Anti-goal added") { s ->
            val ag = AntiGoalItem(
                id = "ag_${System.currentTimeMillis()}",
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
        updateState(toast = "🛡️ Clean day logged (+10 XP)") { s ->
            s.copy(
                antiGoals = s.antiGoals.map {
                    if (it.id == id) it.copy(cleanStreakDays = it.cleanStreakDays + 1, lastCleanDate = today) else it
                },
                ev = s.ev + EventRecord(t = System.currentTimeMillis(), d = today, n = id, c = 1, x = 10)
            )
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

    // === TIME BLOCKING ===
    fun saveTimeBlock(task: TimeBlockTask) {
        updateState(rescheduleAlarms = true, toast = "Saved block '${task.title}'") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val exists = tbState.tasks.any { it.id == task.id }
            val nextTasks = if (exists) tbState.tasks.map { if (it.id == task.id) task else it } else tbState.tasks + task
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s)
        }
    }

    fun deleteTimeBlock(blockId: String) {
        val now = System.currentTimeMillis()
        scheduler.clearPendingSnooze(blockId)
        updateState(rescheduleAlarms = true, toast = "Block removed") { s ->
            EntityRelationEngine.deleteTimeBlockAndCascade(s, blockId, now)
        }
    }

    fun quickCreateTimeBlock(
        input: QuickCreateBlockInput,
        currentMinutes: Int = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr())
    ) {
        val cleanTitle = input.title.trim()
        if (cleanTitle.isEmpty()) {
            showToast("Enter a block title before adding")
            return
        }
        val today = DateTimeUtils.todayStr()
        val nowMs = System.currentTimeMillis()
        val res = TimeBlockLifecycleEngine.createTimeBlockTask(
            existingTasks = TimeBlockingEngine.syncTimeBlockingFromAppState(appState.value).tasks,
            input = input.copy(title = cleanTitle),
            todayStr = today,
            nowMinutes = currentMinutes,
            nowMs = nowMs
        )
        val shouldRescheduleAlarms = res.created.inTimeline &&
            (res.created.reminderEnabled == true || res.created.hardAlarmEnabled == true)
        val slotSuffix = if (res.created.inTimeline && res.created.scheduledTime.isNotBlank()) {
            " at ${res.created.scheduledTime}"
        } else {
            " to Unscheduled pool"
        }
        updateState(
            rescheduleAlarms = shouldRescheduleAlarms,
            toast = "Added '${res.created.title}'$slotSuffix (+5 XP)"
        ) { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val liveRes = TimeBlockLifecycleEngine.createTimeBlockTask(
                existingTasks = tbState.tasks,
                input = input.copy(title = cleanTitle),
                todayStr = today,
                nowMinutes = currentMinutes,
                nowMs = nowMs
            )
            val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = liveRes.tasks), s, nowMs)
            synced.copy(ev = synced.ev + EventRecord(t = nowMs, d = today, n = liveRes.created.id, c = 1, x = 5))
        }
    }

    fun startTimeBlock(blockId: String) {
        val today = DateTimeUtils.todayStr()
        val nowTime = DateTimeUtils.nowTimeStr()
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = "Block started") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTasks = TimeBlockLifecycleEngine.startTimeBlock(
                tasks = tbState.tasks,
                blockId = blockId,
                nowTimeStr = nowTime,
                todayStr = today
            )
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
        }
    }

    fun pauseTimeBlock(blockId: String, reason: String = "Paused calmly") {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = "Block paused — history preserved") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTasks = TimeBlockLifecycleEngine.pauseTimeBlock(tbState.tasks, blockId, reason)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
        }
    }

    fun resumeTimeBlock(blockId: String) {
        val today = DateTimeUtils.todayStr()
        val nowTime = DateTimeUtils.nowTimeStr()
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = false, toast = "Resumed block") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTasks = TimeBlockLifecycleEngine.resumeTimeBlock(
                tasks = tbState.tasks,
                blockId = blockId,
                nowTimeStr = nowTime,
                todayStr = today
            )
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
        }
    }

    fun toggleCompleteTimeBlock(blockId: String) {
        val today = DateTimeUtils.todayStr()
        val nowMs = System.currentTimeMillis()
        val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
        updateState(rescheduleAlarms = true) { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val toggled = TimeBlockLifecycleEngine.completeOrReopenTimeBlock(tbState.tasks, blockId, nowIso)
            val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = toggled.tasks), s, nowMs)
            if (toggled.becameCompleted) {
                scheduler.clearPendingSnooze(blockId)
                val completedBlock = toggled.tasks.firstOrNull { it.id == blockId }
                val blockTitle = completedBlock?.title ?: "Time Block"
                var backSummary = ""
                var backTriggered = emptyList<String>()
                val wrapped = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                    state = s,
                    sourceHub = "focus",
                    actionTitle = "Block: $blockTitle",
                    summary = "Completed block '$blockTitle' (+15 XP)",
                    affectedHubs = listOf("focus", "time_blocking", "progression"),
                    xpDelta = 15,
                    coinsDelta = 2,
                    nowMs = nowMs,
                    todayStr = today
                ) { _ ->
                    val baseDone = synced.copy(
                        ev = synced.ev + EventRecord(t = nowMs, d = today, n = "tb_done_$blockId", c = 1, x = 15),
                        coins = synced.coins + 2
                    )
                    if (completedBlock != null) {
                        val cascade = CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(baseDone, completedBlock, today, nowMs)
                        backSummary = cascade.summaryToast
                        backTriggered = cascade.triggeredLinks
                        cascade.nextState
                    } else baseDone
                }
                val finalToast = if (backSummary.isNotBlank()) "Block completed (+15 XP) • $backSummary" else "Block completed (+15 XP, +2 🪙)"
                val finalRipple = if (backTriggered.isNotEmpty()) {
                    wrapped.ripple.copy(summary = finalToast)
                } else wrapped.ripple
                val finalState = wrapped.nextState.copy(
                    ecosystemFeed = listOf(finalRipple) + wrapped.nextState.ecosystemFeed.orEmpty().drop(1)
                )
                recordUndoSnapshot(
                    EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(s, finalRipple.id, nowMs)
                )
                showUndoableRippleToast(finalToast, finalRipple.id)
                finalState
            } else {
                showToast("Block reopened")
                synced
            }
        }
    }

    fun skipTimeBlock(blockId: String, reason: String = "Skipped intentionally; history preserved") {
        val nowMs = System.currentTimeMillis()
        scheduler.clearPendingSnooze(blockId)
        updateState(rescheduleAlarms = true, toast = "Block skipped — history preserved") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTasks = TimeBlockLifecycleEngine.skipTimeBlock(tbState.tasks, blockId, reason)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
        }
    }

    fun rescheduleTimeBlock(blockId: String, target: RescheduleTarget) {
        val nowMs = System.currentTimeMillis()
        val label = when (target) {
            is RescheduleTarget.Tomorrow -> "Moved block to tomorrow"
            is RescheduleTarget.Unscheduled -> "Moved block to Unscheduled pool"
            is RescheduleTarget.Recover15m -> "Switched to 15m recovery block"
            is RescheduleTarget.NextFree -> "Placed into next open slot"
            is RescheduleTarget.OffsetMinutes -> if (target.offsetMinutes >= 0) "Shifted +${target.offsetMinutes}m" else "Shifted ${target.offsetMinutes}m"
            is RescheduleTarget.Time -> "Rescheduled to ${target.startTime}"
        }
        updateState(rescheduleAlarms = true, toast = label) { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTasks = TimeBlockLifecycleEngine.rescheduleTimeBlock(tbState.tasks, blockId, target)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
        }
    }

    fun completeTimeBlockWithCheckIn(
        blockId: String,
        outcome: String,
        actualDurationMinutes: Int,
        actualActivity: String?,
        actualNotes: String?,
        contextReason: String?
    ) {
        val nowIso = java.time.Instant.now().toString()
        val today = DateTimeUtils.todayStr()
        val nowMs = System.currentTimeMillis()
        if (outcome == "completed" || outcome == "overran") {
            scheduler.clearPendingSnooze(blockId)
        }
        updateState(rescheduleAlarms = true, toast = "Check-in recorded ($outcome)") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val isCompleted = outcome == "completed" || outcome == "overran"
            val nextTasks = tbState.tasks.map { tb ->
                if (tb.id == blockId) {
                    tb.copy(
                        completed = isCompleted,
                        completedAt = if (isCompleted) nowIso else tb.completedAt,
                        outcome = outcome,
                        actualDurationMinutes = max(1, actualDurationMinutes),
                        actualActivity = actualActivity?.takeIf { it.isNotBlank() } ?: tb.title,
                        actualNotes = actualNotes?.takeIf { it.isNotBlank() },
                        contextReason = contextReason?.takeIf { it.isNotBlank() },
                        checkInStatus = "resolved",
                        checkInCompletedAt = nowIso
                    )
                } else tb
            }
            val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = nextTasks), s, nowMs)
            if (isCompleted) {
                val resolvedBlock = nextTasks.firstOrNull { it.id == blockId }
                val blockTitle = resolvedBlock?.title ?: "Time Block"
                val wrapped = EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                    state = s,
                    sourceHub = "focus",
                    actionTitle = "Check-In: $blockTitle",
                    summary = "Checked in '$blockTitle' ($outcome, +20 XP)",
                    affectedHubs = listOf("focus", "time_blocking", "progression"),
                    xpDelta = 20,
                    coinsDelta = 3,
                    nowMs = nowMs,
                    todayStr = today
                ) { _ ->
                    val baseDone = synced.copy(
                        ev = synced.ev + EventRecord(t = nowMs, d = today, n = blockId, c = 1, x = 20),
                        coins = synced.coins + 3
                    )
                    if (resolvedBlock != null) {
                        CrossHubSynergyEngine.applyTimeBlockCompletedBackCascade(baseDone, resolvedBlock, today, nowMs).nextState
                    } else baseDone
                }
                recordUndoSnapshot(
                    EcosystemCascadeAndUndoEngine.capturePreRippleSnapshot(s, wrapped.ripple.id, nowMs)
                )
                showUndoableRippleToast(wrapped.ripple.summary, wrapped.ripple.id)
                wrapped.nextState
            } else synced
        }
    }

    fun splitConsecutiveRange(
        dateStr: String,
        startTime: String,
        endTime: String = "",
        segments: List<com.selfcarehero.nativeapp.domain.ConsecutiveBlockSegmentInput>
    ) {
        val now = System.currentTimeMillis()
        updateState(rescheduleAlarms = true, toast = "Split range into ${segments.size} sequential blocks") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val created = TimeBlockingEngine.createConsecutiveBlockSeries(
                parentRangeId = "rng_$now",
                startSlot = startTime,
                date = dateStr,
                segments = segments,
                nowMs = now
            )
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = tbState.tasks + created), s, now)
        }
    }

    private var lastPastLogSubmitKey: String? = null
    private var lastPastLogSubmitAtMs: Long = 0L

    fun savePastTimeLog(draft: TimeBlockLifecycleEngine.PastTimeLogDraft) {
        val validationError = TimeBlockLifecycleEngine.validatePastTimeLogDraft(draft)
        if (validationError != null) {
            showToast(validationError)
            return
        }
        val now = System.currentTimeMillis()
        val submitKey = listOf(
            draft.existingLogId ?: "new",
            draft.date.trim(),
            draft.title.trim().lowercase(),
            draft.timePrecision,
            draft.startTime.trim(),
            draft.endTime.trim(),
            draft.durationMinutes.toString(),
            draft.origin,
            draft.linkedBlockId ?: "",
            draft.linkedTaskId ?: "",
            draft.outcome
        ).joinToString("|")
        if (draft.existingLogId == null && lastPastLogSubmitKey == submitKey && (now - lastPastLogSubmitAtMs) < 900L) {
            return
        }
        lastPastLogSubmitKey = submitKey
        lastPastLogSubmitAtMs = now

        val nowIso = java.time.Instant.ofEpochMilli(now).toString()
        val isEditing = !draft.existingLogId.isNullOrBlank()
        updateState(toast = if (isEditing) "Updated past time log" else "Saved past time log") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val today = DateTimeUtils.todayStr()
            val (nextLogs, _) = TimeBlockLifecycleEngine.upsertPastTimeLog(
                existingLogs = tbState.unplannedTimeLogs,
                draft = draft,
                plannedTasks = tbState.tasks,
                todayStr = today,
                nowIso = nowIso,
                nowMs = now
            )
            // Strict separation: never mutate planned TimeBlockTask items when saving past-time logs
            val nextTb = tbState.copy(unplannedTimeLogs = nextLogs)
            TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s, now)
        }
    }

    fun deleteUnplannedTimeLog(logId: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Past time record removed") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTb = tbState.copy(unplannedTimeLogs = tbState.unplannedTimeLogs.filterNot { it.id == logId })
            TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s, now)
        }
    }

    fun addCustomCategory(name: String, icon: String, hexColor: String) {
        updateState(toast = "Added category '$name'") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val (nextTb, _) = TimeBlockingEngine.addCustomCategory(tbState, name, icon = icon, hexColor = hexColor)
            TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s)
        }
    }

    fun renameCustomCategory(categoryId: String, newName: String) {
        updateState(toast = "Renamed category") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTb = TimeBlockingEngine.renameCategory(tbState, categoryId, newName)
            TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s)
        }
    }

    fun archiveCustomCategory(categoryId: String, archived: Boolean) {
        updateState(toast = if (archived) "Archived category" else "Restored category") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val nextTb = TimeBlockingEngine.archiveCategory(tbState, categoryId, archived)
            TimeBlockingEngine.syncTimeBlockingToAppState(nextTb, s)
        }
    }

    fun syncWholeSessionDayNote(dateStr: String, noteText: String) {
        updateState(toast = "Day note synced with Journal") { s ->
            TimeBlockingEngine.syncDayNoteToJournal(s, dateStr, noteText)
        }
    }

    fun performDailyShutdown(dateStr: String, rolloverToTomorrow: Boolean) {
        val tomorrowStr = DateTimeUtils.addDays(dateStr, 1)
        updateState(rescheduleAlarms = true, toast = "Daily Shutdown complete!") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val res = TimeBlockingEngine.prepareDailyShutdownRollover(
                tbState.tasks,
                dateStr = dateStr,
                rolloverToTomorrow = rolloverToTomorrow,
                tomorrowStr = tomorrowStr
            )
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = res.updatedTasks), s)
        }
    }

    fun updateTimeBlockingSettings(settings: TimeBlockingSettings) {
        val sanitized = settings.copy(
            startHour = settings.startHour.coerceIn(0, 21),
            endHour = settings.endHour.coerceIn(settings.startHour.coerceIn(0, 21) + 2, 24),
            slotInterval = if (settings.slotInterval == 30) 30 else 60,
            trackingPreference = when (settings.trackingPreference) {
                "ask_minutes", "auto_planned", "timer" -> settings.trackingPreference
                else -> "ask_minutes"
            }
        )
        updateState(rescheduleAlarms = false, toast = "Time blocking settings saved") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(settings = sanitized), s)
        }
    }

    fun resizeTimeBlock(blockId: String, newDurationMinutes: Int) {
        val nowMs = System.currentTimeMillis()
        val safeDur = newDurationMinutes.coerceIn(5, 480)
        updateState(rescheduleAlarms = true, toast = "Resized block to ${safeDur}m") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val updated = TimeBlockLifecycleEngine.resizeTimeBlock(tbState.tasks, blockId, safeDur)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
        }
    }

    fun combineAdjacentTimeBlocks(firstBlockId: String, secondBlockId: String) {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = true, toast = "Combined adjacent blocks") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val updated = TimeBlockLifecycleEngine.combineAdjacentBlocks(tbState.tasks, firstBlockId, secondBlockId)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
        }
    }

    fun splitTimeBlock(blockId: String) {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = true, toast = "Split block into 2 halves") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val updated = TimeBlockLifecycleEngine.splitTimeBlock(tbState.tasks, blockId, nowMs)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
        }
    }

    fun duplicateTimeBlock(blockId: String, targetDate: String? = null) {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = true, toast = "Duplicated block") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val updated = TimeBlockLifecycleEngine.duplicateTimeBlock(tbState.tasks, blockId, targetDate, nowMs)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
        }
    }

    fun copyDayPlan(sourceDate: String, targetDate: String) {
        val nowMs = System.currentTimeMillis()
        updateState(rescheduleAlarms = true, toast = "Copied plan to $targetDate") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val (updated, _) = TimeBlockLifecycleEngine.copyDayPlan(tbState.tasks, sourceDate, targetDate, includeCompleted = true, nowMs = nowMs)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
        }
    }

    fun createRecoveryAdaptationBlock(sourceBlockId: String, useMinimumVariant: Boolean = true) {
        val nowMs = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        val nowTime = DateTimeUtils.nowTimeStr()
        updateState(rescheduleAlarms = false, toast = "Created recovery block — original kept in ledger") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val (updated, adapted) = TimeBlockLifecycleEngine.createRecoveryAdaptationBlock(
                tasks = tbState.tasks,
                sourceBlockId = sourceBlockId,
                useMinimumVariant = useMinimumVariant,
                nowTimeStr = nowTime,
                todayStr = today,
                nowMs = nowMs
            )
            var nextState = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
            if (adapted != null && s.activeTimeBlockTimer == null) {
                val shortRest = (tbState.settings.shortRestMinutes ?: 5).coerceIn(1, 60)
                val session = TimeBlockTimerEngine.startSession(
                    linkedBlockId = adapted.id,
                    title = adapted.title,
                    category = adapted.category,
                    targetWorkMinutes = adapted.estimatedDurationMinutes,
                    shortRestMinutes = shortRest,
                    variant = adapted.activeScopeVariant ?: "minimum",
                    nowEpochMs = nowMs
                )
                nextState = nextState.copy(activeTimeBlockTimer = session)
            }
            nextState
        }
    }

    fun pauseOrRetireTimeBlock(blockId: String, action: String, reason: String? = null) {
        val nowMs = System.currentTimeMillis()
        val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
        val label = if (action == "retire") "Retired plan intentionally" else "Paused plan back to pool"
        updateState(rescheduleAlarms = true, toast = label) { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val updated = TimeBlockLifecycleEngine.pauseOrRetirePlanBlock(tbState.tasks, blockId, action, reason, nowIso)
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
        }
    }

    fun switchBlockScopeVariant(blockId: String, variant: String) {
        val nowMs = System.currentTimeMillis()
        val clean = variant.trim().lowercase().takeIf { it in setOf("minimum", "standard", "stretch") } ?: "standard"
        updateState(rescheduleAlarms = false, toast = "Switched block to $clean scope") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val updated = tbState.tasks.map { tb ->
                if (tb.id != blockId) tb else {
                    val temp = tb.copy(activeScopeVariant = clean)
                    val dur = TimeBlockLifecycleEngine.resolveEffectiveBlockDuration(temp)
                    val nextEnd = if (tb.inTimeline && tb.isFlexible != true && TimeBlockLifecycleEngine.isValidHHMM(tb.scheduledTime)) {
                        DateTimeUtils.calculateEndTime(tb.scheduledTime, dur)
                    } else tb.plannedEndTime
                    temp.copy(estimatedDurationMinutes = dur, plannedEndTime = nextEnd)
                }
            }
            TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = updated), s, nowMs)
        }
    }

    // === GROWTH LAB (ROADMAP, MINDMAP, WORKOUTS, STUDIO, LAB, LIBRARY, EXPLORATION, COMPOUNDING, WELLBEING, IMPACT) ===
    fun saveRoadmapGoal(goal: RoadmapGoal) {
        val now = System.currentTimeMillis()
        updateState(rescheduleAlarms = goal.reminderEnabled == true, toast = "Saved roadmap goal '${goal.title}'") { s ->
            val exists = s.roadmapGoals.any { it.id == goal.id }
            val next = if (exists) s.roadmapGoals.map { if (it.id == goal.id) goal else it } else listOf(goal) + s.roadmapGoals
            val nextRm = if (goal.reminderEnabled == true && !goal.sessionTime.isNullOrBlank()) {
                val remId = "rm_rg_${goal.id}"
                val newAlert = AlertItem(
                    id = remId,
                    n = "Roadmap: ${goal.title}",
                    icon = "🗺️",
                    type = "routine",
                    active = true,
                    tm = goal.sessionTime,
                    deliveryMode = "normal"
                )
                if (s.rm.any { it.id == remId }) s.rm.map { if (it.id == remId) newAlert else it } else listOf(newAlert) + s.rm
            } else s.rm
            s.copy(roadmapGoals = next, rm = nextRm)
        }
    }

    fun saveRoadmapTag(tag: RoadmapTag) {
        updateState(toast = "Saved tag #${tag.name}") { s ->
            val exists = s.roadmapTags.any { it.id == tag.id }
            val next = if (exists) s.roadmapTags.map { if (it.id == tag.id) tag else it } else s.roadmapTags + tag
            s.copy(roadmapTags = next)
        }
    }

    fun deleteRoadmapTag(tagId: String) {
        updateState(toast = "Removed tag") { s ->
            s.copy(
                roadmapTags = s.roadmapTags.filterNot { it.id == tagId },
                roadmapGoals = s.roadmapGoals.map { g -> g.copy(tagIds = g.tagIds.filterNot { it == tagId }) },
                roadmapSteps = s.roadmapSteps.map { st -> st.copy(tagIds = st.tagIds.filterNot { it == tagId }) },
                measurableTargets = s.measurableTargets.map { t -> t.copy(tagIds = t.tagIds.filterNot { it == tagId }) }
            )
        }
    }

    fun addRoadmapStep(
        goalId: String,
        title: String,
        plannedDate: String?,
        parentId: String? = null,
        description: String? = null,
        sessionTime: String? = null,
        durationMinutes: Int? = null,
        tagIds: List<String> = emptyList()
    ) {
        val now = System.currentTimeMillis()
        updateState(toast = if (parentId != null) "Added sub-step" else "Added roadmap step") { s ->
            val step = RoadmapStep(
                id = "rstep_$now",
                parentId = parentId,
                goalId = goalId,
                title = title.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                plannedDate = plannedDate?.takeIf { it.isNotBlank() },
                sessionTime = sessionTime?.takeIf { it.isNotBlank() },
                durationMinutes = durationMinutes,
                tagIds = tagIds,
                order = s.roadmapSteps.count { it.goalId == goalId },
                createdAt = now,
                updatedAt = now
            )
            s.copy(roadmapSteps = s.roadmapSteps + step)
        }
    }

    fun saveRoadmapStep(step: RoadmapStep) {
        val now = System.currentTimeMillis()
        updateState(toast = "Saved step '${step.title}'") { s ->
            val exists = s.roadmapSteps.any { it.id == step.id }
            val next = if (exists) {
                s.roadmapSteps.map { if (it.id == step.id) step.copy(updatedAt = now) else it }
            } else {
                s.roadmapSteps + step.copy(createdAt = now, updatedAt = now)
            }
            s.copy(roadmapSteps = next)
        }
    }

    fun toggleRoadmapStep(stepId: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(nowMs = now) { s ->
            val step = s.roadmapSteps.firstOrNull { it.id == stepId } ?: return@updateStateWithRipple null
            val cascade = CrossHubSynergyEngine.applyRoadmapStepToggleCascade(s, stepId, today, now)
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "roadmap",
                actionTitle = "Roadmap: ${step.title}",
                summary = cascade.summaryToast,
                affectedHubs = listOf("roadmap", "targets", "progression") + if (cascade.triggeredLinks.any { it.contains("Block", true) }) listOf("time_blocking") else emptyList(),
                xpDelta = if (!step.isCompleted) 15 else 0,
                coinsDelta = 0,
                nowMs = now,
                todayStr = today
            ) { cascade.nextState }
        }
    }

    fun appendRoadmapGoalTimestampNote(goalId: String, noteAddition: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Timestamped note saved") { s ->
            s.copy(
                roadmapGoals = s.roadmapGoals.map { g ->
                    if (g.id == goalId) {
                        g.copy(notes = CrossHubSynergyEngine.appendTimestampedNote(g.notes, noteAddition, now), updatedAt = now)
                    } else g
                }
            )
        }
    }

    fun appendRoadmapStepTimestampNote(stepId: String, noteAddition: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Timestamped step note saved") { s ->
            s.copy(
                roadmapSteps = s.roadmapSteps.map { st ->
                    if (st.id == stepId) {
                        st.copy(notes = CrossHubSynergyEngine.appendTimestampedNote(st.notes, noteAddition, now), updatedAt = now)
                    } else st
                }
            )
        }
    }

    fun applyRoadmapTemplate(templateKey: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val (goal, steps) = CrossHubSynergyEngine.buildRoadmapTemplate(templateKey, now, today)
        updateState(toast = "🗺️ Added template '${goal.title}'") { s ->
            s.copy(
                roadmapGoals = listOf(goal) + s.roadmapGoals,
                roadmapSteps = s.roadmapSteps + steps
            )
        }
    }

    fun sendRoadmapStepToTodayAgenda(stepId: String) {
        val step = appState.value.roadmapSteps.firstOrNull { it.id == stepId } ?: return
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateState(toast = "📌 Sent '${step.title}' to Today Agenda") { s ->
            val existing = s.connectedTasks.orEmpty().any { it.title.equals(step.title, true) && it.scheduledDate == today }
            if (existing) s else {
                val task = ConnectedTask(
                    id = "ct_rm_$now",
                    title = step.title,
                    description = step.description,
                    goalId = step.goalId,
                    pillar = "learn",
                    priority = "high",
                    status = "todo",
                    estimatedDurationMinutes = step.durationMinutes ?: 30,
                    scheduledDate = today,
                    isBacklog = false,
                    createdAt = now,
                    updatedAt = now
                )
                s.copy(connectedTasks = listOf(task) + s.connectedTasks.orEmpty())
            }
        }
    }

    fun scheduleEntityTimeBlockAndReminder(
        title: String,
        category: String,
        dateStr: String,
        startTime: String,
        durationMinutes: Int,
        linkedEntityType: String,
        linkedEntityId: String?,
        createReminder: Boolean
    ) {
        val today = DateTimeUtils.todayStr()
        val nowMs = System.currentTimeMillis()
        val cleanDate = dateStr.ifBlank { today }
        val cleanTime = startTime.ifBlank { "09:00" }
        val dur = durationMinutes.coerceIn(10, 360)
        updateState(rescheduleAlarms = createReminder, toast = "📅 Scheduled '$title' at $cleanTime ($cleanDate)") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val createdRes = TimeBlockLifecycleEngine.createTimeBlockTask(
                existingTasks = tbState.tasks,
                input = QuickCreateBlockInput(
                    title = title.trim(),
                    date = cleanDate,
                    durationMinutes = dur,
                    placement = QuickPlacement.SPECIFIC_TIME,
                    startTime = cleanTime,
                    category = category,
                    linkedEntityType = linkedEntityType,
                    linkedEntityId = linkedEntityId
                ),
                todayStr = today,
                nowMinutes = DateTimeUtils.parseTimeMinutes(DateTimeUtils.nowTimeStr()),
                nowMs = nowMs
            )
            val synced = TimeBlockingEngine.syncTimeBlockingToAppState(tbState.copy(tasks = createdRes.tasks), s, nowMs)
            val nextRm = if (createReminder) {
                val alert = AlertItem(
                    id = "rm_sched_$nowMs",
                    n = title.trim(),
                    icon = "📅",
                    type = "routine",
                    active = true,
                    tm = cleanTime,
                    deliveryMode = "normal"
                )
                listOf(alert) + synced.rm
            } else synced.rm
            synced.copy(rm = nextRm)
        }
    }

    fun updateRoadmapGoalStatus(goalId: String, status: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Roadmap goal marked $status") { s ->
            s.copy(roadmapGoals = s.roadmapGoals.map {
                if (it.id == goalId) it.copy(status = status, updatedAt = now) else it
            })
        }
    }

    fun deleteRoadmapGoal(goalId: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Removed roadmap goal") { s ->
            EntityRelationEngine.deleteRoadmapGoalAndCascade(s, goalId, now)
        }
    }

    fun deleteConnectedGoal(goalId: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Removed goal and detached links") { s ->
            EntityRelationEngine.deleteConnectedGoalAndCascade(s, goalId, now)
        }
    }

    fun deleteRoadmapStep(stepId: String) {
        updateState { s ->
            s.copy(roadmapSteps = s.roadmapSteps.filterNot { it.id == stepId || it.parentId == stepId })
        }
    }

    fun saveWorkoutSession(
        routineName: String,
        durationMinutes: Int,
        exercises: List<WorkoutExerciseLog>,
        notes: String?,
        overallRpe: Double? = null,
        routineId: String? = null
    ) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(nowMs = now) { s ->
            val cascade = CrossHubSynergyEngine.applyWorkoutCompletedCascade(
                state = s,
                routineName = routineName,
                routineId = routineId,
                durationMinutes = durationMinutes,
                exercises = exercises,
                notes = notes,
                overallRpe = overallRpe,
                todayStr = today,
                nowMs = now
            )
            val session = cascade.nextState.workoutSessions.firstOrNull()
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "workout",
                actionTitle = "Workout: ${session?.routineName ?: routineName.ifBlank { "Strength Session" }}",
                summary = cascade.summaryToast,
                affectedHubs = listOf("workout", "targets", "compounding", "progression"),
                xpDelta = session?.xpEarned ?: 25,
                coinsDelta = session?.coinsEarned ?: 5,
                nowMs = now,
                todayStr = today
            ) { cascade.nextState }
        }
    }

    fun addCustomExercise(
        name: String,
        pattern: String,
        primaryMuscle: String,
        equipment: String,
        sets: Int,
        reps: Int,
        formCues: List<String> = emptyList(),
        defaultWeightKg: Double? = null
    ) {
        updateState(toast = "Added exercise '$name'") { s ->
            val item = ExerciseItem(
                id = "ex_${System.currentTimeMillis()}",
                name = name.trim(),
                pattern = pattern,
                primaryMuscle = primaryMuscle,
                equipment = equipment,
                formCues = formCues,
                defaultSets = sets.coerceAtLeast(1),
                defaultReps = reps.coerceAtLeast(1),
                defaultWeightKg = defaultWeightKg,
                isCustom = true
            )
            s.copy(exerciseLibrary = listOf(item) + s.exerciseLibrary)
        }
    }

    fun updateExerciseItem(exercise: ExerciseItem) {
        updateState(toast = "Updated exercise '${exercise.name}'") { s ->
            s.copy(exerciseLibrary = s.exerciseLibrary.map { if (it.id == exercise.id) exercise else it })
        }
    }

    fun addWorkoutTemplate(
        name: String,
        description: String,
        estimatedMinutes: Int,
        exercises: List<WorkoutRoutineExercise>,
        linkedTargetId: String? = null,
        linkedSkillId: String? = null,
        warmupNotes: String? = null,
        cooldownNotes: String? = null
    ) {
        val now = System.currentTimeMillis()
        updateState(toast = "Saved routine '$name'") { s ->
            val tpl = WorkoutRoutineTemplate(
                id = "wt_$now",
                name = name.trim(),
                description = description.trim(),
                estimatedMinutes = estimatedMinutes.coerceIn(5, 180),
                exercises = exercises,
                linkedTargetId = linkedTargetId,
                linkedSkillId = linkedSkillId,
                warmupNotes = warmupNotes?.takeIf { it.isNotBlank() },
                cooldownNotes = cooldownNotes?.takeIf { it.isNotBlank() },
                isCustom = true,
                createdAt = now
            )
            s.copy(workoutTemplates = listOf(tpl) + s.workoutTemplates)
        }
    }

    fun updateWorkoutTemplate(template: WorkoutRoutineTemplate) {
        updateState(toast = "Updated routine '${template.name}'") { s ->
            val exists = s.workoutTemplates.any { it.id == template.id }
            val next = if (exists) s.workoutTemplates.map { if (it.id == template.id) template else it } else listOf(template) + s.workoutTemplates
            s.copy(workoutTemplates = next)
        }
    }

    fun deleteWorkoutTemplate(templateId: String) {
        updateState(toast = "Deleted routine template") { s ->
            s.copy(workoutTemplates = s.workoutTemplates.filterNot { it.id == templateId })
        }
    }

    fun updateTransformationDomain(domain: TransformationDomain) {
        updateState(toast = "Updated domain '${domain.name}'") { s ->
            val curr = s.connectedDomains.orEmpty()
            val next = if (curr.any { it.id == domain.id }) curr.map { if (it.id == domain.id) domain else it } else curr + domain
            s.copy(connectedDomains = next)
        }
    }

    fun startTransformationCycle(domainIds: List<String>, days: Int) {
        val today = DateTimeUtils.todayStr()
        val end = DateTimeUtils.addDays(today, days.coerceAtLeast(1))
        val now = System.currentTimeMillis()
        updateState(toast = "Started ${days}-day Transformation Cycle!") { s ->
            val cycle = TransformationCycle(
                id = "cyc_$now",
                domainIds = domainIds,
                cycleDuration = JsonPrimitive(days),
                customDays = days,
                startDate = today,
                endDate = end,
                status = "active",
                createdAt = now,
                updatedAt = now
            )
            s.copy(transformationCycles = listOf(cycle) + s.transformationCycles.orEmpty())
        }
    }

    fun completeTransformationCycle(cycleId: String, notes: String?) {
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        updateState(toast = "✨ Transformation cycle completed (+50 XP, +10 🪙)!") { s ->
            s.copy(
                transformationCycles = s.transformationCycles.orEmpty().map { c ->
                    if (c.id == cycleId) c.copy(status = "completed", reflectionNotes = notes?.takeIf { it.isNotBlank() }, updatedAt = now) else c
                },
                ev = s.ev + EventRecord(t = now, d = today, n = "cycle_$cycleId", c = 1, x = 50),
                coins = s.coins + 10
            )
        }
    }

    fun addMeasurableTarget(title: String, category: String, unit: String, targetValue: Double) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val target = MeasurableTarget(
            id = "tgt_$now",
            title = title.trim(),
            category = category,
            unit = unit.trim(),
            targetValue = targetValue.coerceAtLeast(1.0),
            startDate = today,
            createdAt = now,
            updatedAt = now
        )
        saveMeasurableTarget(target)
    }

    fun saveMeasurableTarget(target: MeasurableTarget) {
        val now = System.currentTimeMillis()
        updateState(
            rescheduleAlarms = target.reminderEnabled == true,
            toast = "Saved target '${target.title}'"
        ) { s ->
            val exists = s.measurableTargets.any { it.id == target.id }
            val clean = target.copy(updatedAt = now)
            val nextTargets = if (exists) s.measurableTargets.map { if (it.id == target.id) clean else it } else listOf(clean) + s.measurableTargets
            val remId = "rm_tgt_${clean.id}"
            val nextRm = if (clean.reminderEnabled == true && !clean.reminderTime.isNullOrBlank()) {
                val alert = AlertItem(
                    id = remId,
                    n = "Target: ${clean.title}",
                    icon = clean.icon,
                    type = "routine",
                    active = true,
                    tm = clean.reminderTime,
                    deliveryMode = "normal"
                )
                if (s.rm.any { it.id == remId }) s.rm.map { if (it.id == remId) alert else it } else listOf(alert) + s.rm
            } else {
                s.rm.filterNot { it.id == remId }
            }
            s.copy(measurableTargets = nextTargets, rm = nextRm)
        }
    }

    fun toggleMeasurableTargetStatus(targetId: String, status: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Target marked $status") { s ->
            s.copy(measurableTargets = s.measurableTargets.map {
                if (it.id == targetId) it.copy(status = status, updatedAt = now) else it
            })
        }
    }

    fun toggleTargetMilestone(targetId: String, milestoneId: String) {
        val now = System.currentTimeMillis()
        updateState { s ->
            s.copy(
                measurableTargets = s.measurableTargets.map { t ->
                    if (t.id == targetId) {
                        val nextMs = t.milestones.map { ms ->
                            if (ms.id == milestoneId) {
                                val nextDone = !ms.isCompleted
                                ms.copy(isCompleted = nextDone, completedAt = if (nextDone) now else null)
                            } else ms
                        }
                        t.copy(milestones = nextMs, updatedAt = now)
                    } else t
                }
            )
        }
    }

    fun deleteMeasurableTarget(targetId: String) {
        updateState(toast = "Removed target") { s ->
            s.copy(
                measurableTargets = s.measurableTargets.filterNot { it.id == targetId },
                rm = s.rm.filterNot { it.id == "rm_tgt_$targetId" }
            )
        }
    }

    fun applyTargetPreset(presetKey: String) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        val target = CrossHubSynergyEngine.buildTargetPreset(presetKey, today, now)
        saveMeasurableTarget(target)
    }

    fun deleteActivityRecord(activityId: String) {
        updateState(toast = "Removed activity log entry") { s ->
            s.copy(activityRecords = s.activityRecords.filterNot { it.id == activityId })
        }
    }

    fun logMeasurableTargetProgress(targetId: String, deltaValue: Double, notes: String?) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(nowMs = now) { s ->
            val tgt = s.measurableTargets.firstOrNull { it.id == targetId } ?: return@updateStateWithRipple null
            val cascade = CrossHubSynergyEngine.applyTargetProgressCascade(s, targetId, deltaValue, notes, today, now)
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "targets",
                actionTitle = "Target: ${tgt.title}",
                summary = cascade.summaryToast,
                affectedHubs = listOf("targets", "compounding", "progression"),
                xpDelta = 15,
                coinsDelta = 2,
                nowMs = now,
                todayStr = today
            ) { cascade.nextState }
        }
    }

    fun logBookReadingSession(bookId: String, pagesRead: Int, durationMinutes: Int, quote: String? = null) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(nowMs = now) { s ->
            val target = s.bookResources.firstOrNull { it.id == bookId } ?: return@updateStateWithRipple null
            val startPage = target.pagesRead
            val clampedEnd = if (target.totalPages > 0) (startPage + max(0, pagesRead)).coerceAtMost(target.totalPages) else startPage + max(0, pagesRead)
            val validation = LibraryResourceEngine.validateReadingSessionInput(startPage, clampedEnd, target.totalPages, max(1, durationMinutes))
            if (!validation.ok) {
                showToast(validation.error ?: "Invalid reading session.")
                return@updateStateWithRipple null
            }
            val cascade = CrossHubSynergyEngine.applyReadingLoggedCascade(s, bookId, pagesRead, durationMinutes, quote, today, now)
            val session = cascade.nextState.readingSessions.firstOrNull()
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "reading",
                actionTitle = "Reading: ${target.title}",
                summary = cascade.summaryToast,
                affectedHubs = listOf("reading", "targets", "compounding", "progression"),
                xpDelta = session?.xpEarned ?: 15,
                coinsDelta = session?.coinsEarned ?: 3,
                nowMs = now,
                todayStr = today
            ) { cascade.nextState }
        }
    }

    fun toggleBookChapter(bookId: String, chapterId: String) {
        updateState { s ->
            s.copy(bookResources = s.bookResources.map { b ->
                if (b.id == bookId) {
                    val nextChapters = b.chapters.map { ch ->
                        if (ch.id == chapterId) ch.copy(read = !ch.read) else ch
                    }
                    val nextPct = LibraryResourceEngine.calcReadingPercent(b.pagesRead, b.totalPages, nextChapters)
                    b.copy(chapters = nextChapters, readingProgressPercent = nextPct)
                } else b
            })
        }
    }

    fun updateBookStatusAndRating(bookId: String, status: String, rating: Int?) {
        updateState(toast = "Updated book status") { s ->
            s.copy(bookResources = s.bookResources.map { b ->
                if (b.id == bookId) b.copy(status = status, userRating = rating ?: b.userRating) else b
            })
        }
    }

    fun addCustomBook(
        title: String,
        author: String,
        totalPages: Int,
        category: String,
        initialPagesRead: Int = 0,
        externalUrl: String = "",
        chapters: List<BookChapter> = emptyList()
    ) {
        val validation = LibraryResourceEngine.validateCustomBookInput(title, totalPages, initialPagesRead, externalUrl)
        if (!validation.ok) {
            showToast(validation.error ?: "Invalid book entry.")
            return
        }
        val cleanChapters = chapters
            .filter { LibraryResourceEngine.validateBookChapterInput(it.title, it.summary, it.practicalExercise).ok }
            .mapIndexed { idx, ch ->
                LibraryResourceEngine.buildBookChapter(
                    index = idx + 1,
                    title = ch.title,
                    summary = ch.summary,
                    practicalExercise = ch.practicalExercise,
                    keyTakeaways = ch.keyTakeaways,
                    read = ch.read
                )
            }
        val pct = LibraryResourceEngine.calcReadingPercent(initialPagesRead, totalPages, cleanChapters)
        updateState(toast = "Added '${title.trim()}' to Library") { s ->
            val book = BookResourceItem(
                id = "bk_${System.currentTimeMillis()}",
                title = title.trim(),
                author = author.trim().ifBlank { "Self-Study" },
                totalPages = totalPages,
                pagesRead = initialPagesRead,
                readingProgressPercent = pct,
                status = if (initialPagesRead >= totalPages && totalPages > 0) "completed" else if (initialPagesRead > 0) "reading" else "want_to_read",
                externalUrl = validation.normalizedUrl,
                category = category,
                chapters = cleanChapters,
                isCustom = true
            )
            s.copy(bookResources = listOf(book) + s.bookResources)
        }
    }

    fun addBookChapter(
        bookId: String,
        title: String,
        summary: String = "",
        practicalExercise: String = "",
        keyTakeaways: List<String> = emptyList()
    ) {
        val check = LibraryResourceEngine.validateBookChapterInput(title, summary, practicalExercise)
        if (!check.ok) {
            showToast(check.error ?: "Invalid chapter.")
            return
        }
        updateState(toast = "Added chapter '${title.trim()}'") { s ->
            s.copy(bookResources = s.bookResources.map { b ->
                if (b.id == bookId) {
                    val newChapter = LibraryResourceEngine.buildBookChapter(
                        index = b.chapters.size + 1,
                        title = title,
                        summary = summary,
                        practicalExercise = practicalExercise,
                        keyTakeaways = keyTakeaways
                    )
                    val nextChapters = b.chapters + newChapter
                    val nextPct = LibraryResourceEngine.calcReadingPercent(b.pagesRead, b.totalPages, nextChapters)
                    b.copy(chapters = nextChapters, readingProgressPercent = nextPct)
                } else b
            })
        }
    }

    fun removeBookChapter(bookId: String, chapterId: String) {
        updateState(toast = "Removed chapter") { s ->
            s.copy(bookResources = s.bookResources.map { b ->
                if (b.id == bookId) {
                    val nextChapters = b.chapters.filterNot { it.id == chapterId }
                    val nextPct = LibraryResourceEngine.calcReadingPercent(b.pagesRead, b.totalPages, nextChapters)
                    b.copy(chapters = nextChapters, readingProgressPercent = nextPct)
                } else b
            })
        }
    }

    fun deleteCustomBook(bookId: String) {
        updateState(toast = "Removed custom book") { s ->
            EntityRelationEngine.deleteBookResourceAndCascade(s, bookId)
        }
    }

    fun addMasterclassVideo(title: String, instructor: String, url: String, category: String) {
        val validation = LibraryResourceEngine.validateMasterclassInput(title, url)
        if (!validation.ok) {
            showToast(validation.error ?: "Invalid video URL.")
            return
        }
        updateState(toast = "Added masterclass '${title.trim()}'") { s ->
            val vid = VideoResourceItem(
                id = "vid_${System.currentTimeMillis()}",
                title = title.trim(),
                instructor = instructor.trim(),
                url = validation.normalizedUrl,
                category = category,
                isCustom = true
            )
            s.copy(videoResources = listOf(vid) + s.videoResources)
        }
    }

    fun toggleVideoFavorite(videoId: String) {
        updateState { s ->
            s.copy(videoResources = s.videoResources.map {
                if (it.id == videoId) it.copy(isFavorite = !it.isFavorite) else it
            })
        }
    }

    fun deleteCustomVideo(videoId: String) {
        val target = appState.value.videoResources.firstOrNull { it.id == videoId } ?: return
        if (LibraryResourceEngine.isSeededSampleVideo(target)) {
            showToast("Starter sample videos can be removed via 'Remove Samples'.")
            return
        }
        val currentMap = _videoProgressMap.value
        if (currentMap.containsKey(videoId)) {
            persistVideoProgressMap(currentMap - videoId)
        }
        updateState(toast = "Removed custom video '${target.title}'") { s ->
            s.copy(videoResources = s.videoResources.filterNot { it.id == videoId })
        }
    }

    fun updateVideoPlaybackProgress(videoId: String, watchedSeconds: Int, durationSeconds: Int, completed: Boolean? = null) {
        val currentMap = _videoProgressMap.value
        val prev = currentMap[videoId]
        val safeDur = max(durationSeconds, prev?.durationSeconds ?: 0)
        val safeWatched = max(0, watchedSeconds)
        val nextDone = completed ?: (prev?.completed == true || (safeDur > 0 && safeWatched >= safeDur))
        val nextItem = VideoPlaybackProgress(
            videoId = videoId,
            watchedSeconds = safeWatched,
            durationSeconds = safeDur,
            completed = nextDone,
            updatedAtMs = System.currentTimeMillis()
        )
        persistVideoProgressMap(currentMap + (videoId to nextItem))
    }

    fun toggleVideoCompleted(videoId: String) {
        val video = appState.value.videoResources.firstOrNull { it.id == videoId } ?: return
        val currentMap = _videoProgressMap.value
        val prev = currentMap[videoId]
        val nextDone = !(prev?.completed ?: false)
        val dur = max(prev?.durationSeconds ?: 0, LibraryResourceEngine.parseDurationLabelToSeconds(video.durationLabel))
        val nextItem = VideoPlaybackProgress(
            videoId = videoId,
            watchedSeconds = if (nextDone && dur > 0) dur else (prev?.watchedSeconds ?: 0),
            durationSeconds = dur,
            completed = nextDone,
            updatedAtMs = System.currentTimeMillis()
        )
        persistVideoProgressMap(currentMap + (videoId to nextItem))
        showToast(if (nextDone) "Marked lecture completed" else "Marked lecture unwatched")
    }

    fun resetVideoProgress(videoId: String) {
        val currentMap = _videoProgressMap.value
        if (currentMap.containsKey(videoId)) {
            persistVideoProgressMap(currentMap - videoId)
        }
        showToast("Reset video watch progress")
    }

    fun saveVideoStudyNote(videoId: String, notes: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Saved video study notes") { s ->
            s.copy(
                videoResources = s.videoResources.map { v ->
                    if (v.id == videoId) {
                        v.copy(
                            userNotes = notes.trim().takeIf { it.isNotBlank() },
                            lastNotesTimestamp = now
                        )
                    } else v
                }
            )
        }
    }

    fun removeSampleBooks() {
        updateState(toast = "Removed starter sample books") { s ->
            s.copy(bookResources = LibraryResourceEngine.removeSeededSampleBooks(s.bookResources))
        }
    }

    fun removeSampleVideos() {
        updateState(toast = "Removed starter sample videos") { s ->
            s.copy(videoResources = LibraryResourceEngine.removeSeededSampleVideos(s.videoResources))
        }
    }

    fun addExploration(
        title: String,
        description: String,
        motivation: String,
        location: String? = null,
        estimatedCost: Double? = null,
        timeEstimateMinutes: Int? = null
    ) {
        val now = System.currentTimeMillis()
        updateState(toast = "Added exploration '$title'") { s ->
            val item = ExplorationItem(
                id = "exp_$now",
                title = title.trim(),
                description = description.trim(),
                motivation = motivation.trim(),
                location = location?.trim()?.takeIf { it.isNotBlank() },
                estimatedCost = estimatedCost,
                timeEstimateMinutes = timeEstimateMinutes,
                createdAt = now,
                updatedAt = now
            )
            s.copy(explorationItems = listOf(item) + s.explorationItems.orEmpty())
        }
    }

    fun updateExplorationItem(updated: ExplorationItem) {
        val now = System.currentTimeMillis()
        updateState(toast = "Updated exploration '${updated.title}'") { s ->
            s.copy(
                explorationItems = s.explorationItems.orEmpty().map {
                    if (it.id == updated.id) updated.copy(updatedAt = now) else it
                }
            )
        }
    }

    fun convertExplorationToGoal(explorationId: String) {
        convertExplorationToKind(explorationId, "connected_goal")
    }

    fun convertExplorationToKind(explorationId: String, kind: String) {
        val now = System.currentTimeMillis()
        val today = DateTimeUtils.todayStr()
        updateState { s ->
            val cascade = CrossHubSynergyEngine.applyExplorationMultiConvert(s, explorationId, kind, now, today)
            showToast(cascade.summaryToast)
            cascade.nextState
        }
    }

    fun deleteExploration(explorationId: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "Removed exploration item") { s ->
            EntityRelationEngine.deleteExplorationAndCascade(s, explorationId, now)
        }
    }

    fun addCompoundingMetric(goalTitle: String, unit: String, targetValue: Double) {
        val now = System.currentTimeMillis()
        updateState(toast = "Added compounding metric '$goalTitle'") { s ->
            val metric = CompoundingMetric(
                id = "cmp_$now",
                goalId = goalTitle.trim(),
                unit = unit.trim(),
                targetValue = targetValue.coerceAtLeast(1.0)
            )
            s.copy(compoundingMetrics = listOf(metric) + s.compoundingMetrics.orEmpty())
        }
    }

    fun deleteCompoundingMetric(metricId: String) {
        updateState(toast = "Removed compounding metric") { s ->
            EntityRelationEngine.deleteCompoundingMetricAndCascade(s, metricId)
        }
    }

    fun logCompoundingDelta(metricId: String, delta: Double, dateOverride: String? = null) {
        val dateStr = dateOverride?.takeIf { it.isNotBlank() } ?: DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(toastOverride = "📈 Compounding entry logged (+15 XP)", nowMs = now) { s ->
            val metric = s.compoundingMetrics.orEmpty().firstOrNull { it.id == metricId }
                ?: return@updateStateWithRipple null
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "compounding",
                actionTitle = "Compounding: ${metric.goalId}",
                summary = "Logged +$delta ${metric.unit} for '${metric.goalId}' (+15 XP)",
                affectedHubs = listOf("compounding", "progression"),
                xpDelta = 15,
                coinsDelta = 0,
                nowMs = now,
                todayStr = dateStr
            ) { base ->
                val next = base.compoundingMetrics.orEmpty().map { m ->
                    if (m.id == metricId) {
                        val nextVal = (m.currentValue + delta).coerceAtLeast(0.0)
                        val pt = com.selfcarehero.nativeapp.domain.CumulativeHistoryPoint(dateStr, delta, nextVal)
                        m.copy(currentValue = nextVal, cumulativeHistory = m.cumulativeHistory + pt)
                    } else m
                }
                base.copy(
                    compoundingMetrics = next,
                    ev = base.ev + EventRecord(t = now, d = dateStr, n = metricId, c = 1, x = 15)
                )
            }
        }
    }

    fun logScreenTimeSession(
        appName: String,
        durationMinutes: Int,
        isIntentional: Boolean,
        triggerCue: String? = null,
        notes: String? = null
    ) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(nowMs = now) { s ->
            val cascade = CrossHubSynergyEngine.applyDigitalSessionCascade(
                state = s,
                appName = appName,
                durationMinutes = durationMinutes,
                isIntentional = isIntentional,
                triggerCue = triggerCue,
                notes = notes,
                todayStr = today,
                nowMs = now
            )
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "wellbeing",
                actionTitle = "Digital: ${appName.trim()}",
                summary = cascade.summaryToast,
                affectedHubs = listOf("wellbeing", "targets"),
                xpDelta = 0,
                coinsDelta = 0,
                nowMs = now,
                todayStr = today
            ) { cascade.nextState }
        }
    }

    fun addScreenTimeApp(name: String, ceilingMinutes: Int, isRisk: Boolean) {
        updateState(toast = "Monitored app '$name' added") { s ->
            val clean = name.trim()
            val exists = s.screenTimeApps.any { it.name.equals(clean, true) }
            val next = if (exists) {
                s.screenTimeApps.map {
                    if (it.name.equals(clean, true)) it.copy(dailyCeilingMinutes = ceilingMinutes.coerceAtLeast(5), isDoomscrollRisk = isRisk) else it
                }
            } else {
                val app = ScreenTimeAppUsage(
                    id = "sta_${System.currentTimeMillis()}",
                    name = clean,
                    dailyCeilingMinutes = ceilingMinutes.coerceAtLeast(5),
                    isDoomscrollRisk = isRisk
                )
                listOf(app) + s.screenTimeApps
            }
            s.copy(screenTimeApps = next)
        }
    }

    fun deleteScreenTimeApp(appId: String) {
        updateState(toast = "Removed monitored app") { s ->
            s.copy(screenTimeApps = s.screenTimeApps.filterNot { it.id == appId })
        }
    }

    fun deleteScreenTimeSession(sessionId: String) {
        updateState(toast = "Removed screen-time session") { s ->
            s.copy(screenTimeSessions = s.screenTimeSessions.filterNot { it.id == sessionId })
        }
    }

    fun addRelationshipContact(name: String, relType: String, cadenceDays: Int, channel: String) {
        updateState(toast = "Added '$name' to Relationship Circle") { s ->
            val c = RelationshipContact(
                id = "rel_${System.currentTimeMillis()}",
                name = name.trim(),
                relationshipType = relType,
                targetCadenceDays = cadenceDays.coerceAtLeast(1),
                preferredChannel = channel
            )
            s.copy(relationshipContacts = listOf(c) + s.relationshipContacts)
        }
    }

    fun setRelationshipFavorite(contactId: String, favorite: Boolean) {
        updateState { s ->
            s.copy(relationshipContacts = s.relationshipContacts.map {
                if (it.id == contactId) it.copy(isFavorite = favorite) else it
            })
        }
    }

    fun checkInRelationshipContact(contactId: String, channelUsed: String? = null, note: String? = null) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(nowMs = now) { s ->
            val contact = s.relationshipContacts.firstOrNull { it.id == contactId } ?: return@updateStateWithRipple null
            val cascade = CrossHubSynergyEngine.applyRelationshipCheckInCascade(s, contactId, channelUsed, note, today, now)
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "impact",
                actionTitle = "Check-In: ${contact.name}",
                summary = cascade.summaryToast,
                affectedHubs = listOf("impact", "targets", "progression"),
                xpDelta = 15,
                coinsDelta = 2,
                nowMs = now,
                todayStr = today
            ) { cascade.nextState }
        }
    }

    fun logImpactOrGoodDeed(
        title: String,
        target: String,
        recipientName: String? = null,
        notes: String? = null,
        impactRating: Int = 3
    ) {
        val today = DateTimeUtils.todayStr()
        val now = System.currentTimeMillis()
        updateStateWithRipple(nowMs = now) { s ->
            val cascade = CrossHubSynergyEngine.applyGoodDeedCascade(s, title, target, recipientName, notes, impactRating, today, now)
            EcosystemCascadeAndUndoEngine.wrapExistingCascadeWithRipple(
                state = s,
                sourceHub = "impact",
                actionTitle = "Impact: ${title.trim()}",
                summary = cascade.summaryToast,
                affectedHubs = listOf("impact", "targets", "progression"),
                xpDelta = 15,
                coinsDelta = 2,
                nowMs = now,
                todayStr = today
            ) { cascade.nextState }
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
                id = "fric_$now",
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
        updateState(toast = "Saved system review (+15 XP)") { s ->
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
            s.copy(
                systems = nextSystems,
                ev = s.ev + EventRecord(t = now, d = today, n = "sys_review_$systemId", c = 1, x = 15),
                coins = s.coins + 3
            )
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
        updateState(toast = "Weekly Life Systems review logged (+25 XP)") { s ->
            val reviewedSet = reviewedSystemIds.toSet()
            val nextSystems = s.systems.orEmpty().map { sys ->
                if (sys.id in reviewedSet || (reviewedSet.isEmpty() && sys.status == "active")) {
                    LifeSystemEngine.applySystemReviewUpdate(system = sys, todayStr = today, nowMs = now)
                } else sys
            }
            val entry = WeeklyReviewEntry(
                id = "sys_wkrev_$now",
                periodType = "weekly",
                weekStartDate = weekStart,
                weekEndDate = weekEnd,
                completedAt = now,
                winsText = winsText.trim().ifBlank { "Reviewed active Life Systems rhythm." },
                frictionTags = listOf("life_systems"),
                frictionNotes = frictionNotes.trim(),
                xpAwarded = 25,
                nextPeriodCommitments = commitmentsText.trim().takeIf { it.isNotEmpty() },
                coinsAwarded = 5
            )
            s.copy(
                systems = nextSystems,
                weeklyReviews = s.weeklyReviews + entry,
                ev = s.ev + EventRecord(t = now, d = today, n = "sys_weekly_review", c = 1, x = 25),
                coins = s.coins + 5
            )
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
        val slotLabel = if (preview.created.inTimeline && preview.created.scheduledTime.isNotBlank()) {
            "at ${preview.created.scheduledTime} (${preview.created.date})"
        } else {
            "to Time Blocking pool"
        }
        // Keep alarms untouched unless user explicitly adds a reminder in Time Blocking
        updateState(rescheduleAlarms = false, toast = "Scheduled '${sys.name}' $slotLabel") { s ->
            val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
            val liveRes = TimeBlockLifecycleEngine.createTimeBlockTask(
                existingTasks = tbState.tasks,
                input = input,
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
            synced.copy(systems = updatedSystems)
        }
        return preview.created.id
    }

    // === UNIVERSAL QUICK ADD ===
    fun submitQuickAdd(
        kind: String, // 'task' | 'timeblock' | 'goal' | 'habit' | 'skill' | 'exploration'
        title: String,
        categoryOrPillar: String,
        durationMinutes: Int,
        startTime: String,
        dateStr: String
    ) {
        if (title.isBlank()) return
        val now = System.currentTimeMillis()
        updateState(rescheduleAlarms = kind == "timeblock", toast = "Created $kind '$title'") { s ->
            when (kind) {
                "timeblock" -> {
                    val tbState = TimeBlockingEngine.syncTimeBlockingFromAppState(s)
                    val placement = if (startTime.isNotBlank()) QuickPlacement.SPECIFIC_TIME else QuickPlacement.UNSCHEDULED
                    val createdRes = TimeBlockLifecycleEngine.createTimeBlockTask(
                        existingTasks = tbState.tasks,
                        input = QuickCreateBlockInput(
                            title = title.trim(),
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
                            title = title.trim(),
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
                        QuickAddGoalParams(title = title.trim(), pillar = categoryOrPillar),
                        nowMs = now
                    )
                    s.copy(connectedGoals = s.connectedGoals.orEmpty() + goal)
                }
                "exploration" -> {
                    val item = ExplorationItem(id = "exp_$now", title = title.trim(), createdAt = now, updatedAt = now)
                    s.copy(explorationItems = listOf(item) + s.explorationItems.orEmpty())
                }
                else -> {
                    val parentPillar = s.nodes.firstOrNull { it.p == "0" && (it.id == categoryOrPillar || it.n.contains(categoryOrPillar, true)) }?.id
                        ?: s.nodes.firstOrNull { it.p == "0" }?.id
                        ?: "learn"
                    val node = NodeItem(
                        id = "n_$now",
                        p = parentPillar,
                        e = if (kind == "skill") "🌱" else "✨",
                        n = title.trim(),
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

    // === SETTINGS, REWARDS, PIN, CLEANUP & SAF BACKUP / ENCRYPTED TOKEN ===
    fun redeemReward(rewardId: String) {
        updateState { s ->
            val reward = s.rewardShop.firstOrNull { it.id == rewardId } ?: return@updateState s
            if (s.coins < reward.cost) {
                showToast("Need ${reward.cost - s.coins} more coins")
                s
            } else {
                showToast("🎁 Redeemed '${reward.title}'!")
                val nextShop = s.rewardShop.map {
                    if (it.id == rewardId) it.copy(redeemedCount = (it.redeemedCount ?: 0) + 1) else it
                }
                val extraToken = if (reward.title.contains("Rest", ignoreCase = true) || reward.title.contains("Shield", ignoreCase = true)) 1 else 0
                s.copy(
                    coins = s.coins - reward.cost,
                    restDayTokens = s.restDayTokens + extraToken,
                    rewardShop = nextShop
                )
            }
        }
    }

    fun buyRestDayShield(costCoins: Int = 15) {
        updateState { s ->
            if (s.coins < costCoins) {
                showToast("Need ${costCoins - s.coins} more coins for a Rest-Day Shield")
                s
            } else {
                showToast("🛡️ Acquired +1 Rest-Day Shield Token!")
                s.copy(coins = s.coins - costCoins, restDayTokens = s.restDayTokens + 1)
            }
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
        viewModelScope.launch(Dispatchers.IO) {
            if (previousAvatar.isNotBlank() && previousAvatar != resolvedAvatar) {
                runCatching { java.io.File(previousAvatar).takeIf { it.exists() }?.delete() }
            }
            repository.settingsStore.setProfileAndTheme(name, currentPreset, resolvedAvatar)
        }
        updateState(toast = if (resolvedAvatar.isBlank() && previousAvatar.isNotBlank()) "Custom icon removed & profile saved" else "Profile & Identity Compass saved") { s ->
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
    }

    fun updateThemePersonalization(nextTheme: ThemePersonalizationSettings) {
        val presetName = nextTheme.activePreset ?: nextTheme.preset ?: "ink_ember_default"
        viewModelScope.launch(Dispatchers.IO) {
            repository.settingsStore.setProfileAndTheme(prefs.value.userName, presetName)
        }
        updateState(toast = "Updated theme ($presetName)") { s ->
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
                    id = "tag_$now",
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
        val enabled = cleanPin.length == 4
        viewModelScope.launch(Dispatchers.Default) {
            val hash = if (enabled) com.selfcarehero.nativeapp.domain.PinSecurity.hashPin(cleanPin) else ""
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
            updateState(toast = if (enabled) "🔐 Salted PBKDF2 PIN lock saved" else "PIN protection disabled") { s ->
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
                val fresh = SeedDataFactory.createInitialState()
                scheduler.clearAllPendingSnoozes()
                persistJournalStore(JournalCompanionStoreSnapshot())
                persistVideoProgressMap(emptyMap())
                _cloudAiSession.value = CloudAiHubSessionState()
                _cloudCatalog.value = CloudAiHubEngine.defaultCatalog()
                runCatching {
                    companionPrefs.edit().remove(CompanionStorageContract.KEY_CLOUD_AI_HUB).apply()
                }
                repository.persistFullState(fresh)
                scheduler.scheduleAllFromRoom()
                refreshAlarmHealthInternal()
                showToast("Reset to clean Cairn starter state")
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
            val json = buildUnifiedExportJson()
            safManager.writeUtf8ToUri(uri, json).onSuccess { bytes ->
                showToast("📥 Backup saved ($bytes bytes). Keep the file somewhere safe.")
            }.onFailure { err ->
                showToast("Export failed: ${err.message}")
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

    fun commitPendingImport() {
        val preview = _pendingImportPreview.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val snapshotJson = runCatching { buildUnifiedExportJson() }.getOrNull()
            if (snapshotJson != null) {
                safManager.savePreImportRestorePoint(snapshotJson).onSuccess { ts ->
                    _preImportRestorePointMs.value = ts
                }
            }
            repository.commitValidatedImport(preview).onSuccess { imported ->
                applyRestoredCompanionStores(imported)
                scheduler.scheduleAllFromRoom()
                refreshAlarmHealth()
                _pendingImportPreview.value = null
                showToast("✅ Restored cleanly! (Pre-import restore point saved)")
                sendWidgetUpdateBroadcast()
            }.onFailure { err ->
                showToast("Import error: ${err.message}")
            }
        }
    }

    fun restoreLastPreImportSnapshot() {
        viewModelScope.launch(Dispatchers.IO) {
            safManager.readPreImportRestorePoint().onSuccess { rawJson ->
                val validation = repository.previewImportJson(rawJson)
                if (!validation.valid || validation.parsedState == null) {
                    showToast("Restore point unreadable: ${validation.error}")
                } else {
                    repository.persistFullState(validation.parsedState, importSource = "pre_import_restore_point")
                    applyRestoredCompanionStores(validation.parsedState)
                    scheduler.scheduleAllFromRoom()
                    refreshAlarmHealth()
                    showToast("⏪ Restored snapshot from before last import")
                    sendWidgetUpdateBroadcast()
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
        viewModelScope.launch(Dispatchers.Default) {
            runCatching {
                val unified = buildUnifiedExportState(appState.value)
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
            runCatching {
                val payload = EncryptedBackupCodec.importSyncToken(token)
                EncryptedBackupCodec.decryptAppState(payload, passphrase)
            }.onSuccess { restored ->
                val snapshotJson = runCatching { buildUnifiedExportJson() }.getOrNull()
                if (snapshotJson != null) {
                    safManager.savePreImportRestorePoint(snapshotJson).onSuccess { ts ->
                        _preImportRestorePointMs.value = ts
                    }
                }
                repository.persistFullState(restored, importSource = "encrypted_sync_token")
                applyRestoredCompanionStores(restored)
                scheduler.scheduleAllFromRoom()
                refreshAlarmHealth()
                showToast("🔓 Decrypted & restored! (Restore point saved)")
                sendWidgetUpdateBroadcast()
            }.onFailure { err ->
                showToast("Decrypt failed: ${err.message}")
            }
        }
    }

    suspend fun buildExportJsonForClipboard(): String = withContext(Dispatchers.IO) {
        buildUnifiedExportJson()
    }

    fun previewPastedBackupJson(rawJson: String) {
        val validation = BackupEngine.validateAndPrepareImport(rawJson, appState.value)
        _pendingImportPreview.value = validation
        showToast(if (validation.valid) "Parsed ${validation.sourceFormat}" else "Rejected: ${validation.error}")
    }

    fun exportMarkdownSummaryToUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val s = appState.value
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
            safManager.writeUtf8ToUri(uri, md).onSuccess { bytes ->
                showToast("📄 Markdown summary saved ($bytes bytes)")
            }.onFailure { err ->
                showToast("Summary export failed: ${err.message}")
            }
        }
    }

    fun createManualSnapshot(label: String) {
        val now = System.currentTimeMillis()
        updateState(toast = "📸 Snapshot checkpoint saved") { s ->
            val inv = BackupEngine.getAppStateInventory(s)
            val unified = buildUnifiedExportState(s)
            val snap = BackupSnapshot(
                id = "snap_$now",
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
        val snap = appState.value.snapshots.firstOrNull { it.id == snapshotId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val validation = BackupEngine.validateAndPrepareImport(snap.stateJson, appState.value)
            if (!validation.valid || validation.parsedState == null) {
                showToast("Snapshot unreadable: ${validation.error}")
            } else {
                val snapshotJson = runCatching { buildUnifiedExportJson() }.getOrNull()
                if (snapshotJson != null) {
                    safManager.savePreImportRestorePoint(snapshotJson).onSuccess { ts ->
                        _preImportRestorePointMs.value = ts
                    }
                }
                repository.persistFullState(validation.parsedState, importSource = "local_snapshot_${snap.id}")
                applyRestoredCompanionStores(validation.parsedState)
                scheduler.scheduleAllFromRoom()
                refreshAlarmHealth()
                showToast("⏪ Restored '${snap.label}' (Pre-import checkpoint saved)")
                sendWidgetUpdateBroadcast()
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

    fun appendCopilotChat(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank()) return
        val reply = OfflineCopilotEngine.answerOfflinePrompt(trimmed, appState.value)
        val now = System.currentTimeMillis()
        updateState { s ->
            val userMsg = AiChatMessage(id = "msg_u_$now", isUser = true, text = trimmed, timestamp = now)
            val botMsg = AiChatMessage(id = "msg_a_${now + 1}", isUser = false, text = reply, timestamp = now + 1)
            s.copy(aiChatHistory = (s.aiChatHistory + userMsg + botMsg).takeLast(30))
        }
    }

    fun formatCopilotBriefing() = OfflineCopilotEngine.analyzeStateForBriefing(appState.value)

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
        LocalCrashReporter.clearCrashLog(getApplication())
        _crashReport.value = null
        viewModelScope.launch(Dispatchers.IO) {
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

                // 4. Programmatic Screen Tour across all 8 routes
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

    // === OFFLINE DECLARATIVE PLUGIN PLATFORM & VISUAL BUILDER ===

    private fun refreshPluginsInternal() {
        val records = pluginStore.loadRegistrySafe().plugins
        _pluginRegistry.value = records
        _orphanedPluginData.value = pluginStore.scanOrphanedData()
        _pluginDrafts.value = pluginStore.listEditorDrafts()

        // Phase 6: Build strictly redacted host projections & evaluate opt-in Tier-3 slots
        val currentAppState = appState.value
        val todayIso = DateTimeUtils.todayStr()
        val nowCalendar = java.util.Calendar.getInstance()
        val nowMins = nowCalendar.get(java.util.Calendar.HOUR_OF_DAY) * 60 + nowCalendar.get(java.util.Calendar.MINUTE)
        val todayProj = PluginHostContributionsEngine.buildRedactedTodaySummaryProjection(currentAppState, todayIso, nowMins)
        val timeBlockProj = PluginHostContributionsEngine.buildRedactedTimeBlockSummaryProjection(currentAppState.timeBlocks, todayIso, nowMins)
        _latestTodayProjection.value = todayProj
        _latestTimeBlockProjection.value = timeBlockProj

        val homeContributions = PluginHostContributionsEngine.getSlotContributions(
            store = pluginStore,
            slotId = PluginSlotId.HOME_CARD.id,
            todayProj = todayProj,
            timeBlockProj = timeBlockProj,
            hostProfile = hostCompatibilityProfile
        )
        _todaySlotContributions.value = homeContributions
        _todayPluginSlotItems.value = homeContributions.map { it.record to it.renderResult }
        _quickActionSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
            store = pluginStore,
            slotId = PluginSlotId.QUICK_ACTION.id,
            todayProj = todayProj,
            timeBlockProj = timeBlockProj,
            hostProfile = hostCompatibilityProfile
        )
        _growthSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
            store = pluginStore,
            slotId = PluginSlotId.GROWTH_HUB.id,
            todayProj = todayProj,
            timeBlockProj = timeBlockProj,
            hostProfile = hostCompatibilityProfile
        )
        _systemsSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
            store = pluginStore,
            slotId = PluginSlotId.SYSTEMS_SPECIALIST_HUB.id,
            todayProj = todayProj,
            timeBlockProj = timeBlockProj,
            hostProfile = hostCompatibilityProfile
        )
        _insightsSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
            store = pluginStore,
            slotId = PluginSlotId.INSIGHTS_TOOL.id,
            todayProj = todayProj,
            timeBlockProj = timeBlockProj,
            hostProfile = hostCompatibilityProfile
        )
        _timeBlockSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
            store = pluginStore,
            slotId = PluginSlotId.TIME_BLOCK_COMPANION.id,
            todayProj = todayProj,
            timeBlockProj = timeBlockProj,
            hostProfile = hostCompatibilityProfile
        )
        _settingsSlotContributions.value = PluginHostContributionsEngine.getSlotContributions(
            store = pluginStore,
            slotId = PluginSlotId.SETTINGS_SECTION.id,
            todayProj = todayProj,
            timeBlockProj = timeBlockProj,
            hostProfile = hostCompatibilityProfile
        )
        _searchProviderCount.value = PluginHostContributionsEngine.getSlotContributions(
            store = pluginStore,
            slotId = PluginSlotId.SEARCH_PROVIDER.id,
            todayProj = todayProj,
            timeBlockProj = timeBlockProj,
            hostProfile = hostCompatibilityProfile
        ).size

        _pendingHostCommandProposals.value = hostCommandBroker.listPendingProposals()
        val currentQuery = _federatedSearchQuery.value.trim()
        _federatedSearchHits.value = if (currentQuery.isNotBlank()) {
            PluginHostContributionsEngine.queryFederatedPluginSearch(pluginStore, currentQuery)
        } else {
            emptyList()
        }

        // Phase 7: Discover installed Tier-4 packs + restore & audit persisted appearance selection
        _discoveredAppearanceCatalog.value = PluginAppearanceAndMediaEngine.discoverInstalledAppearanceCatalog(
            pluginStore,
            hostCompatibilityProfile
        )
        syncAppearanceStateFromSelection(pluginStore.loadAppearanceSelection(), persistToDisk = false)

        val selId = _selectedPluginId.value
        val selRec = if (!selId.isNullOrBlank()) records.firstOrNull { it.pluginId == selId } else null
        if (!selId.isNullOrBlank() && selRec != null && selRec.lifecycleState in setOf(
                PluginLifecycleState.ENABLED.id,
                PluginLifecycleState.INSTALLED.id
            )
        ) {
            pluginStore.loadActivePackage(selId, hostCompatibilityProfile).onSuccess { bundle ->
                val instState = pluginStore.loadInstanceState(selId, selRec.installationId)
                val render = PluginInterpreter.render(
                    manifest = bundle.manifest,
                    document = bundle.document,
                    instanceState = instState,
                    approvedCapabilities = selRec.approvedCapabilities.toSet(),
                    hostProfile = hostCompatibilityProfile
                )
                if (!render.ok) {
                    PluginLifecycleManager.recordExecutionFailure(
                        store = pluginStore,
                        pluginId = selId,
                        reason = render.errorMessage ?: "Plugin render failure"
                    )
                    _pluginRegistry.value = pluginStore.loadRegistrySafe().plugins
                }
                _activePluginBundle.value = bundle
                _activePluginState.value = instState
                _activePluginRender.value = render
            }.onFailure { err ->
                _lastPluginRuntimeError.value = err.message
                _activePluginBundle.value = null
                _activePluginRender.value = null
                _pluginRegistry.value = pluginStore.loadRegistrySafe().plugins
            }
        } else {
            _activePluginBundle.value = null
            _activePluginState.value = null
            _activePluginRender.value = null
        }

        val updatedRec = if (!selId.isNullOrBlank()) {
            _pluginRegistry.value.firstOrNull { it.pluginId == selId }
        } else {
            null
        }
        _activePluginSlotUiState.value = PluginSlotRenderer.resolveSlotState(
            selectedPluginId = selId,
            record = updatedRec,
            bundle = _activePluginBundle.value,
            renderResult = _activePluginRender.value,
            instanceState = _activePluginState.value,
            isLoading = false,
            lastRuntimeError = _lastPluginRuntimeError.value,
            hostProfile = hostCompatibilityProfile
        )
    }

    fun refreshPlugins() {
        viewModelScope.launch(pluginIoDispatcher) {
            refreshPluginsInternal()
        }
    }

    fun openPluginRunner(pluginId: String) {
        _selectedPluginId.value = pluginId
        savedStateHandle["selectedPluginId"] = pluginId
        viewModelScope.launch(pluginIoDispatcher) {
            refreshPluginsInternal()
        }
    }

    fun loadBundledSamplePlugin(assetFileName: String = "daily-calm-checkin.bloomplugin") {
        val safeName = assetFileName.substringAfterLast('/').substringAfterLast('\\')
            .takeIf { it.endsWith(".bloomplugin") } ?: "daily-calm-checkin.bloomplugin"
        val app = getApplication<Application>()
        viewModelScope.launch(pluginIoDispatcher) {
            runCatching {
                app.assets.open("sample_plugins/$safeName").use { input ->
                    val bytes = input.readBytes()
                    stageImportedZipBytes(bytes)
                }
            }.onFailure { err ->
                showToast("Could not load bundled plugin: ${err.message ?: "missing asset"}")
            }
        }
    }

    fun importPluginZipFromUri(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch(pluginIoDispatcher) {
            runCatching {
                val maxRead = hostCompatibilityProfile.quotasForTier(2).maxPackageBytes * 2
                app.contentResolver.openInputStream(uri)?.use { stream ->
                    val baos = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    var read = stream.read(buf)
                    while (read > 0) {
                        total += read
                        if (total > maxRead) {
                            throw SecurityException("Package exceeds size limit")
                        }
                        baos.write(buf, 0, read)
                        read = stream.read(buf)
                    }
                    stageImportedZipBytes(baos.toByteArray())
                } ?: showToast("Unable to open selected .bloomplugin file")
            }.onFailure { err ->
                showToast("Import rejected: ${err.message ?: "malformed package"}")
            }
        }
    }

    fun importPluginFolderFromTreeUri(treeUri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch(pluginIoDispatcher) {
            runCatching {
                val resolver = app.contentResolver
                val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val entries = linkedMapOf<String, ByteArray>()
                var totalBytes = 0L
                val transportQuotas = hostCompatibilityProfile.quotasForTier(2)
                val maxBytes = transportQuotas.maxPackageBytes.toLong()
                val maxFiles = transportQuotas.maxFileCount

                fun walkTree(parentDocId: String, prefix: String) {
                    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
                    resolver.query(
                        childrenUri,
                        arrayOf(
                            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                            DocumentsContract.Document.COLUMN_MIME_TYPE
                        ),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        while (cursor.moveToNext()) {
                            val childId = cursor.getString(0)
                            val name = cursor.getString(1) ?: continue
                            val mime = cursor.getString(2) ?: ""
                            if (name.startsWith(".") || name == ".." || name.contains('/') || name.contains('\\')) {
                                throw SecurityException("Unsafe or hidden folder entry rejected: $name")
                            }
                            val relPath = if (prefix.isEmpty()) name else "$prefix/$name"
                            val norm = PluginCryptoAndPath.normalizeRelativePath(relPath)
                                ?: throw SecurityException("Unsafe folder relative path rejected: $relPath")
                            if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                                walkTree(childId, norm)
                            } else {
                                if (entries.size >= maxFiles) {
                                    throw IllegalArgumentException("Folder exceeds file count limit ($maxFiles)")
                                }
                                if (PluginCryptoAndPath.isForbiddenArtifactPath(norm)) {
                                    throw SecurityException("Forbidden executable/binary artifact rejected: $norm")
                                }
                                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                                val bytes = resolver.openInputStream(docUri)?.use { it.readBytes() } ?: ByteArray(0)
                                totalBytes += bytes.size
                                if (totalBytes > maxBytes) {
                                    throw SecurityException("Folder exceeds package size limit ($maxBytes bytes)")
                                }
                                entries[norm] = bytes
                            }
                        }
                    }
                }

                walkTree(rootDocId, "")
                val (record, report) = pluginStore.stageAndValidatePackage(entries)
                _pendingStagedPluginRecord.value = record
                _pendingStagedPluginReport.value = report
                refreshPluginsInternal()
                if (!report.valid) {
                    showToast("Folder blocked: ${report.issues.firstOrNull { it.severity == "error" }?.message ?: "validation failed"}")
                } else {
                    showToast("Folder staged — review permissions before activating")
                }
            }.onFailure { err ->
                showToast("Folder import failed: ${err.message ?: "invalid folder"}")
            }
        }
    }

    private fun evaluatePendingRelink(report: PluginValidationReport) {
        val manifest = report.manifest
        if (!report.valid || manifest == null) {
            _pendingRelinkPreview.value = null
            return
        }
        val matchingOrphan = _orphanedPluginData.value.firstOrNull { it.pluginId == manifest.pluginId }
        if (matchingOrphan != null) {
            pluginStore.previewRelinkOrphanedData(
                pluginId = manifest.pluginId,
                oldInstallationId = matchingOrphan.installationId,
                candidateManifest = manifest,
                candidateSha256 = report.manifestSha256
            ).onSuccess { relink ->
                _pendingRelinkPreview.value = matchingOrphan to relink
            }
        } else {
            _pendingRelinkPreview.value = null
        }
    }

    private fun stageImportedZipBytes(bytes: ByteArray) {
        val (record, report) = PluginImporter.importZipIntoStore(
            store = pluginStore,
            zipBytes = bytes,
            hostProfile = hostCompatibilityProfile
        )
        _pendingStagedPluginRecord.value = record
        _pendingStagedPluginReport.value = report
        refreshPluginsInternal()
        evaluatePendingRelink(report)
        if (!report.valid) {
            showToast("Package blocked: ${report.issues.firstOrNull { it.severity == "error" }?.message ?: "validation error"}")
        } else {
            showToast("Validated ${report.manifest?.displayName ?: "package"} — confirm permissions")
        }
    }

    fun approveAndActivateStagedPlugin(approvedCapabilities: List<String>, enableImmediately: Boolean = true) {
        val report = _pendingStagedPluginReport.value ?: return
        val manifest = report.manifest ?: return
        viewModelScope.launch(pluginIoDispatcher) {
            val res = PluginLifecycleManager.activateTransactionally(
                store = pluginStore,
                pluginId = manifest.pluginId,
                stagedVersion = manifest.version,
                stagedVersionCode = manifest.versionCode,
                approvedCapabilities = approvedCapabilities,
                enableImmediately = enableImmediately,
                hostProfile = hostCompatibilityProfile
            )
            if (res.outcome == PluginActivationOutcome.ENABLED || res.outcome == PluginActivationOutcome.DISABLED) {
                val activated = res.record!!
                _pendingStagedPluginReport.value = null
                _pendingStagedPluginRecord.value = null
                _selectedPluginId.value = activated.pluginId
                savedStateHandle["selectedPluginId"] = activated.pluginId
                _lastPluginRuntimeError.value = null
                refreshPluginsInternal()
                showToast(res.message)
            } else {
                refreshPluginsInternal()
                showToast(res.message)
            }
        }
    }

    fun confirmAndExecuteRelink(
        orphan: OrphanedPluginDataSummary,
        approvedCapabilities: List<String>,
        enableImmediately: Boolean = true
    ) {
        val report = _pendingStagedPluginReport.value ?: return
        val manifest = report.manifest ?: return
        viewModelScope.launch(pluginIoDispatcher) {
            val res = PluginLifecycleManager.activateTransactionally(
                store = pluginStore,
                pluginId = manifest.pluginId,
                stagedVersion = manifest.version,
                stagedVersionCode = manifest.versionCode,
                approvedCapabilities = approvedCapabilities,
                enableImmediately = enableImmediately,
                hostProfile = hostCompatibilityProfile
            )
            val activated = res.record
            if (activated == null || (res.outcome != PluginActivationOutcome.ENABLED && res.outcome != PluginActivationOutcome.DISABLED)) {
                showToast(res.message)
                return@launch
            }
            pluginStore.confirmAndRelinkOrphanedData(
                pluginId = manifest.pluginId,
                oldInstallationId = orphan.installationId,
                targetInstallationId = activated.installationId,
                candidateManifest = manifest,
                candidateSha256 = report.manifestSha256,
                userConfirmed = true
            ).onSuccess {
                _pendingStagedPluginReport.value = null
                _pendingStagedPluginRecord.value = null
                _pendingRelinkPreview.value = null
                _selectedPluginId.value = activated.pluginId
                savedStateHandle["selectedPluginId"] = activated.pluginId
                refreshPluginsInternal()
                showToast("Validated & re-linked ${orphan.recordCount} preserved record(s)")
            }.onFailure { err ->
                refreshPluginsInternal()
                showToast("Re-link blocked: ${err.message ?: "validation failed"}")
            }
        }
    }

    fun dismissStagedPlugin() {
        _pendingStagedPluginReport.value = null
        _pendingStagedPluginRecord.value = null
        _pendingRelinkPreview.value = null
    }

    fun togglePluginEnabled(pluginId: String, enabled: Boolean) {
        viewModelScope.launch(pluginIoDispatcher) {
            pluginStore.setPluginEnabled(pluginId, enabled).onSuccess {
                _lastPluginRuntimeError.value = null
                refreshPluginsInternal()
                showToast(if (enabled) "${it.displayName} enabled" else "${it.displayName} disabled")
            }.onFailure { err ->
                showToast(err.message ?: "Unable to change plugin state")
            }
        }
    }

    fun recoverQuarantinedPlugin(pluginId: String) {
        viewModelScope.launch(pluginIoDispatcher) {
            PluginLifecycleManager.recoverQuarantinedToDisabled(
                store = pluginStore,
                pluginId = pluginId,
                hostProfile = hostCompatibilityProfile
            ).onSuccess {
                _lastPluginRuntimeError.value = null
                refreshPluginsInternal()
                showToast("${it.displayName} passed re-validation (currently disabled pending your enable)")
            }.onFailure { err ->
                refreshPluginsInternal()
                showToast("Quarantine recovery blocked: ${err.message ?: "failed validation"}")
            }
        }
    }

    fun rollbackPluginVersion(pluginId: String) {
        viewModelScope.launch(pluginIoDispatcher) {
            pluginStore.rollbackPlugin(pluginId).onSuccess {
                _lastPluginRuntimeError.value = null
                refreshPluginsInternal()
                showToast("Rolled back ${it.displayName} to v${it.activeVersion} (disabled pending review)")
            }.onFailure { err ->
                showToast(err.message ?: "Rollback unavailable")
            }
        }
    }

    fun uninstallPluginPackage(pluginId: String, wipeData: Boolean) {
        viewModelScope.launch(pluginIoDispatcher) {
            val ok = pluginStore.uninstallPlugin(
                pluginId = pluginId,
                policy = if (wipeData) UninstallDataPolicy.DELETE_DATA else UninstallDataPolicy.PRESERVE_DATA
            )
            if (_selectedPluginId.value == pluginId) {
                _selectedPluginId.value = null
                savedStateHandle["selectedPluginId"] = null
                _activePluginBundle.value = null
                _activePluginState.value = null
                _activePluginRender.value = null
            }
            refreshPluginsInternal()
            if (ok) {
                showToast(if (wipeData) "Plugin uninstalled & plugin data wiped" else "Plugin uninstalled (plugin data preserved in orphan alert)")
            }
        }
    }

    fun exportOrphanedPluginDataToPreview(pluginId: String, installationId: String) {
        viewModelScope.launch(pluginIoDispatcher) {
            pluginStore.exportPluginDataOnly(pluginId, installationIdOverride = installationId).onSuccess { json ->
                _pluginDataExportPreview.value = json
                showToast("Orphaned plugin-only JSON exported")
            }.onFailure { err ->
                showToast(err.message ?: "Export failed")
            }
        }
    }

    fun deleteOrphanedPluginDataConfirmed(pluginId: String, installationId: String) {
        viewModelScope.launch(pluginIoDispatcher) {
            pluginStore.deleteOrphanedData(pluginId, installationId, confirmed = true).onSuccess {
                refreshPluginsInternal()
                showToast("Confirmed delete: orphaned data removed")
            }.onFailure { err ->
                showToast(err.message ?: "Delete rejected")
            }
        }
    }

    @Suppress("UNUSED_PARAMETER")
    fun executePluginNodeAction(
        pluginId: String,
        nodeId: String,
        formInputs: Map<String, String>,
        targetRecordId: String? = null,
        confirmed: Boolean = true,
        cancelled: Boolean = false,
        onNavigateRoute: (SanctuaryRoute) -> Unit = {}
    ) {
        viewModelScope.launch(pluginIoDispatcher) {
            _lastPluginRuntimeError.value = null
            val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId }
            if (rec == null || rec.lifecycleState != PluginLifecycleState.ENABLED.id) {
                showToast("Plugin is not enabled")
                return@launch
            }
            val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrElse { err ->
                _lastPluginRuntimeError.value = err.message
                refreshPluginsInternal()
                showToast(err.message ?: "Package quarantined")
                return@launch
            }
            val currentState = pluginStore.loadInstanceState(pluginId, rec.installationId)
            val node = bundle.document.nodes.firstOrNull { it.nodeId == nodeId }
            val capName = node?.capabilityRequired
                ?: PluginNodeType.fromId(node?.type.orEmpty())?.requiredCapabilityDefault
                ?: PluginCapability.PLUGIN_STORAGE.id
            val correlationId = "act_${pluginId}_${nodeId}_${java.util.UUID.randomUUID()}"
            val result = PluginInterpreter.executeAction(
                manifest = bundle.manifest,
                document = bundle.document,
                currentState = currentState,
                approvedCapabilities = rec.approvedCapabilities.toSet(),
                nodeId = nodeId,
                formInputs = formInputs,
                context = PluginActionExecutionContext(
                    pluginId = pluginId,
                    installationId = rec.installationId,
                    schemaVersion = bundle.manifest.dataSchemaVersion,
                    capabilityName = capName,
                    correlationId = correlationId,
                    nowEpochMs = System.currentTimeMillis(),
                    targetRecordId = targetRecordId,
                    confirmed = confirmed,
                    cancelled = cancelled
                ),
                hostProfile = hostCompatibilityProfile
            )
            if (result.status == "rejected" || result.status == "cancelled") {
                _lastPluginRuntimeError.value = result.reason
                if (result.reason.contains("Unknown node type", ignoreCase = true) ||
                    result.reason.contains("namespace", ignoreCase = true)
                ) {
                    PluginLifecycleManager.recordExecutionFailure(pluginStore, pluginId, result.reason)
                }
                refreshPluginsInternal()
                showToast(result.reason)
                return@launch
            }
            pluginStore.saveInstanceState(result.nextState, hostCompatibilityProfile, tierOverride = rec.tier).onFailure { quotaErr ->
                _lastPluginRuntimeError.value = quotaErr.message ?: "Plugin storage quota reached"
                refreshPluginsInternal()
                showToast(_lastPluginRuntimeError.value.orEmpty())
                return@launch
            }
            refreshPluginsInternal()
            if (node?.type == PluginNodeType.TIMER_COUNTDOWN.id) {
                val toneId = when (formInputs["soundHook"]) {
                    "calm_bell" -> "tone_tibetan_bowl"
                    "soft_chime" -> "tone_ember_chime"
                    "gentle_gong" -> "tone_breath_bell"
                    else -> null
                }
                if (toneId != null) {
                    val tone = PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK.tones
                        .firstOrNull { it.toneId == toneId }
                    if (tone != null) {
                        PluginAppearanceAndMediaEngine.previewAudioToneSafe(tone)
                    }
                }
            }
            val msg = when {
                result.status == "duplicate" -> "Already saved"
                node?.type == PluginNodeType.DELETE_RECORD.id -> "Deleted from plugin storage"
                node?.type == PluginNodeType.NAVIGATE_ROUTE.id -> "Opened ${result.nextState.activeRouteId}"
                node?.type == PluginNodeType.TIMER_COUNTDOWN.id -> "In-memory timer recorded (${result.nextState.values["last_timer_minutes"] ?: "5"}m)"
                node?.type == PluginNodeType.DISTILL_NOTE.id -> DeterministicRuleDistiller.NON_AI_NOTICE
                node?.type == PluginNodeType.WIKILINK_INDEX.id -> "Created linked note in plugin storage"
                node?.type == PluginNodeType.SEARCH_BAR.id -> "Updated local filter"
                else -> "Saved in plugin storage"
            }
            showToast(msg)
        }
    }

    fun navigatePluginRoute(pluginId: String, targetRouteId: String, args: Map<String, String> = emptyMap()) {
        viewModelScope.launch(pluginIoDispatcher) {
            val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId } ?: return@launch
            val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrNull() ?: return@launch
            val declaredIds = bundle.document.routes.map { it.routeId }.toSet()
            if (declaredIds.isNotEmpty() && targetRouteId !in declaredIds) {
                showToast("Unknown plugin route '$targetRouteId'")
                return@launch
            }
            val currentState = pluginStore.loadInstanceState(pluginId, rec.installationId)
            if (currentState.activeRouteId == targetRouteId) return@launch
            val nextStack = (currentState.routeStack + currentState.activeRouteId).takeLast(16)
            val nextState = currentState.copy(
                activeRouteId = targetRouteId,
                routeStack = nextStack,
                routeArgs = args,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            pluginStore.saveInstanceState(nextState, hostCompatibilityProfile, tierOverride = rec.tier)
            refreshPluginsInternal()
        }
    }

    fun navigatePluginBack(pluginId: String) {
        viewModelScope.launch(pluginIoDispatcher) {
            val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId } ?: return@launch
            val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrNull() ?: return@launch
            val currentState = pluginStore.loadInstanceState(pluginId, rec.installationId)
            val res = PluginInterpreter.navigateBack(currentState, bundle.document, System.currentTimeMillis())
            pluginStore.saveInstanceState(res.nextState, hostCompatibilityProfile, tierOverride = rec.tier)
            refreshPluginsInternal()
        }
    }

    fun createNoteFromDanglingWikiLink(
        pluginId: String,
        targetTitle: String,
        paraCategory: String = "Resource",
        collection: String = "notes"
    ) {
        val cleanTitle = PluginTextSanitizer.sanitizeUserText(targetTitle, 120, preserveNewlines = false)
        if (cleanTitle.isBlank()) return
        viewModelScope.launch(pluginIoDispatcher) {
            val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId }
                ?: return@launch
            if (rec.lifecycleState != PluginLifecycleState.ENABLED.id) {
                showToast("Plugin is not enabled")
                return@launch
            }
            val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrElse { err ->
                showToast(err.message ?: "Plugin package unavailable")
                return@launch
            }
            val auth = PluginCapabilityBroker.authorize(
                manifest = bundle.manifest,
                approvedCapabilities = rec.approvedCapabilities.toSet(),
                requiredCapability = PluginCapability.PLUGIN_STORAGE.id
            )
            if (!auth.allowed) {
                showToast(auth.reason)
                return@launch
            }
            val state = pluginStore.loadInstanceState(pluginId, rec.installationId)
            val nextRecords = state.records.mapValues { it.value.toMutableList() }.toMutableMap()
            val list = nextRecords.getOrPut(collection) { mutableListOf() }
            val normalizedKey = PluginWikiLinkEngine.normalizeTargetKey(cleanTitle)
            if (list.any { !it.isArchived && PluginWikiLinkEngine.normalizeTargetKey(PluginWikiLinkEngine.resolveNoteTitle(it)) == normalizedKey }) {
                showToast("Note '$cleanTitle' already exists")
                return@launch
            }
            val nowMs = System.currentTimeMillis()
            val noteRecord = PluginWikiLinkEngine.createNoteRecordForDanglingTarget(
                pluginId = pluginId,
                schemaVersion = bundle.manifest.dataSchemaVersion,
                targetTitle = cleanTitle,
                paraCategory = paraCategory,
                nowEpochMs = nowMs,
                correlationId = "dangling_${pluginId}_${normalizedKey}_$nowMs"
            )
            list.add(0, noteRecord)
            val nextState = state.copy(records = nextRecords, updatedAtEpochMs = nowMs)
            pluginStore.saveInstanceState(nextState, hostCompatibilityProfile, tierOverride = rec.tier)
                .onSuccess {
                    refreshPluginsInternal()
                    showToast("Created note '[[$cleanTitle]]'")
                }
                .onFailure { err ->
                    showToast(err.message ?: "Unable to create linked note")
                }
        }
    }

    fun togglePluginRecordFlag(
        pluginId: String,
        collection: String,
        recordId: String,
        favorite: Boolean? = null,
        archived: Boolean? = null,
        draft: Boolean? = null
    ) {
        viewModelScope.launch(pluginIoDispatcher) {
            val rec = pluginStore.loadRegistrySafe().plugins.firstOrNull { it.pluginId == pluginId } ?: return@launch
            val bundle = pluginStore.loadActivePackage(pluginId, hostCompatibilityProfile).getOrNull() ?: return@launch
            val auth = PluginCapabilityBroker.authorize(
                manifest = bundle.manifest,
                approvedCapabilities = rec.approvedCapabilities.toSet(),
                requiredCapability = PluginCapability.PLUGIN_STORAGE.id
            )
            if (!auth.allowed) {
                showToast(auth.reason)
                return@launch
            }
            val state = pluginStore.loadInstanceState(pluginId, rec.installationId)
            val nowMs = System.currentTimeMillis()
            val nowIso = java.time.Instant.ofEpochMilli(nowMs).toString()
            var updatedAny = false
            val nextRecords = state.records.mapValues { (col, items) ->
                if (col != collection) items
                else items.map { item ->
                    if (item.id == recordId && item.pluginId == pluginId) {
                        updatedAny = true
                        item.copy(
                            isFavorite = favorite ?: item.isFavorite,
                            isArchived = archived ?: item.isArchived,
                            isDraft = draft ?: item.isDraft,
                            updatedAt = nowIso,
                            editHistoryCount = item.editHistoryCount + 1
                        )
                    } else {
                        item
                    }
                }
            }
            if (!updatedAny) return@launch
            val nextState = state.copy(records = nextRecords, updatedAtEpochMs = nowMs)
            pluginStore.saveInstanceState(nextState, hostCompatibilityProfile, tierOverride = rec.tier)
                .onSuccess {
                    refreshPluginsInternal()
                }
                .onFailure { err ->
                    showToast(err.message ?: "Unable to update entry")
                }
        }
    }

    fun runRuleBasedDistillation(
        pluginId: String,
        nodeId: String,
        sourceText: String,
        title: String = "Distilled Note"
    ) {
        executePluginNodeAction(
            pluginId = pluginId,
            nodeId = nodeId,
            formInputs = mapOf("source_text" to sourceText, "title" to title)
        )
    }

    fun exportPluginDataOnlyToPreview(pluginId: String) {
        viewModelScope.launch(pluginIoDispatcher) {
            pluginStore.exportPluginDataOnly(pluginId).onSuccess { json ->
                _pluginDataExportPreview.value = json
                showToast("Plugin-only backup generated")
            }.onFailure { err ->
                showToast(err.message ?: "Export failed")
            }
        }
    }

    fun clearPluginDataExportPreview() {
        _pluginDataExportPreview.value = null
    }

    fun stagePluginDataImportForPreview(rawJson: String, targetPluginId: String? = null) {
        val staged = pluginStore.stageDataImportPreview(rawJson, targetPluginId, hostCompatibilityProfile)
        _pendingDataImportPreview.value = staged
        if (!staged.valid) {
            showToast("Backup validation error: ${staged.issues.firstOrNull { it.severity == "error" }?.code ?: "invalid"}")
        } else {
            showToast("Staged ${staged.incomingRecordCount} record(s) — confirm below to restore")
        }
    }

    fun confirmStagedDataImport() {
        val staged = _pendingDataImportPreview.value ?: return
        viewModelScope.launch(pluginIoDispatcher) {
            pluginStore.commitStagedDataImport(staged, userConfirmed = true, hostProfile = hostCompatibilityProfile)
                .onSuccess {
                    _pendingDataImportPreview.value = null
                    refreshPluginsInternal()
                    showToast("Plugin-only backup restored safely")
                }
                .onFailure { err ->
                    showToast("Restore rejected: ${err.message ?: "invalid"}")
                }
        }
    }

    fun dismissStagedDataImport() {
        _pendingDataImportPreview.value = null
    }

    // Visual Drag-and-Drop & Accessible Outline Builder Controller (Phase 3c)

    private fun restoreEditorSessionFromDiskIfNeeded() {
        if (editorDiskRecoveryChecked) return
        editorDiskRecoveryChecked = true
        if (!savedStateHandle.get<String>("editorDraftJson").isNullOrBlank()) return
        val snap = pluginStore.loadRecoveryEditorSession() ?: return
        val mode = EditorCanvasMode.entries.firstOrNull { it.name == snap.mode } ?: EditorCanvasMode.VISUAL_DRAG_DROP
        val started = PluginVisualEditorEngine.startSession(snap.draft)
        val recovered = started.copy(
            selectedNodeId = snap.selectedNodeId?.takeIf { sid -> started.draft.document.nodes.any { it.nodeId == sid } } ?: started.selectedNodeId,
            mode = mode
        )
        _pluginEditorSession.value = recovered
        _editorCompatibilityReport.value = PluginVisualBuilderEngine.evaluateCompatibility(recovered.draft, hostCompatibilityProfile)
        _draftHistory.value = pluginStore.listDraftCheckpoints(recovered.draft.draftId)
        _lastAutosaveEpochMs.value = snap.savedAtEpochMs.takeIf { it > 0L }
        val matchingSaved = pluginStore.listEditorDrafts().firstOrNull { it.draftId == recovered.draft.draftId }
        val hasDiffFromSaved = matchingSaved != null &&
            snap.savedAtEpochMs > matchingSaved.updatedAtEpochMs &&
            (matchingSaved.displayName != recovered.draft.displayName ||
                matchingSaved.description != recovered.draft.description ||
                matchingSaved.document != recovered.draft.document)
        if (hasDiffFromSaved) {
            _pendingRecoveryPrompt.value = snap
        }
        savedStateHandle["editorDraftJson"] = PluginPlatformJson.json.encodeToString(EditorDraftDocument.serializer(), recovered.draft)
        savedStateHandle["editorSelectedNodeId"] = recovered.selectedNodeId
        savedStateHandle["editorMode"] = recovered.mode.name
    }

    private fun commitEditorSession(
        nextSession: PluginEditorSession,
        clearGateReport: Boolean = true
    ) {
        val syncedDraft = PluginVisualBuilderEngine.syncAuthoritativeDraftModel(
            nextSession.draft.copy(
                editorMetadata = nextSession.draft.editorMetadata.copy(
                    selectedNodeId = nextSession.selectedNodeId,
                    activeWorkspace = nextSession.mode.name
                )
            )
        )
        val finalizedSession = nextSession.copy(draft = syncedDraft)
        _pluginEditorSession.value = finalizedSession
        _editorCompatibilityReport.value = PluginVisualBuilderEngine.evaluateCompatibility(syncedDraft, hostCompatibilityProfile)
        if (clearGateReport) {
            _editorGateReport.value = null
        }
        savedStateHandle["editorDraftJson"] = PluginPlatformJson.json.encodeToString(EditorDraftDocument.serializer(), syncedDraft)
        savedStateHandle["editorSelectedNodeId"] = finalizedSession.selectedNodeId
        savedStateHandle["editorMode"] = finalizedSession.mode.name
        autosaveRecoveryJob?.cancel()
        autosaveRecoveryJob = viewModelScope.launch(pluginIoDispatcher) {
            delay(800L)
            val now = System.currentTimeMillis()
            pluginStore.saveRecoveryEditorSession(finalizedSession, nowEpochMs = now)
            _lastAutosaveEpochMs.value = now
            _draftHistory.value = pluginStore.listDraftCheckpoints(syncedDraft.draftId)
        }
    }

    fun startNewEditorDraft() {
        val started = PluginVisualEditorEngine.startSession(
            PluginVisualEditorEngine.createDefaultDraft(
                pluginId = "org.cairn.custom.addon.${System.currentTimeMillis() % 10000L}",
                displayName = "New Custom Add-On"
            )
        )
        _pluginSimulationReport.value = null
        commitEditorSession(started.copy(lastActionNotice = "Started fresh local unsigned draft", lastContextVersionWarning = null))
    }

    fun loadEditorTemplate(template: PluginStarterTemplate) {
        val started = PluginVisualEditorEngine.startSession(template.draft.copy(updatedAtEpochMs = System.currentTimeMillis()))
        _pluginSimulationReport.value = null
        commitEditorSession(started.copy(lastActionNotice = "Loaded template: ${template.title}", lastContextVersionWarning = null))
        showToast("Loaded template: ${template.title}")
    }

    fun openSavedEditorDraft(draft: EditorDraftDocument) {
        val started = PluginVisualEditorEngine.startSession(draft)
        _pluginSimulationReport.value = null
        commitEditorSession(started.copy(lastActionNotice = "Reopened saved draft '${draft.displayName.ifBlank { draft.pluginId }}'"))
    }

    fun updateEditorDraftMetadata(
        pluginId: String? = null,
        displayName: String? = null,
        description: String? = null,
        version: String? = null,
        requestedCapabilities: List<String>? = null,
        tier: Int? = null
    ) {
        val sess = _pluginEditorSession.value
        val cur = sess.draft
        val nextTier = tier?.coerceIn(1, 4) ?: cur.tier
        val nextDoc = if (nextTier >= 2 && cur.document.routes.isEmpty()) {
            val defaultRouteId = cur.document.nodes.firstOrNull()?.routeId?.ifBlank { "overview" } ?: "overview"
            cur.document.copy(
                routes = listOf(PluginScreenRouteDef(routeId = defaultRouteId, title = "Overview", description = "Primary plugin screen"))
            )
        } else if (nextTier == 1 && tier == 1 && cur.document.routes.size > 1) {
            cur.document.copy(
                routes = emptyList(),
                nodes = cur.document.nodes.map { it.copy(routeId = "main", targetRouteId = null) }
            )
        } else {
            cur.document
        }
        val next = PluginVisualEditorEngine.applyDraftChange(
            session = sess,
            nextDraft = cur.copy(
                pluginId = pluginId ?: cur.pluginId,
                displayName = displayName ?: cur.displayName,
                description = description ?: cur.description,
                version = version ?: cur.version,
                tier = nextTier,
                document = nextDoc,
                requestedCapabilities = requestedCapabilities ?: cur.requestedCapabilities
            )
        )
        commitEditorSession(next)
    }

    fun setEditorDraftTier(tier: Int) {
        updateEditorDraftMetadata(tier = tier)
    }

    fun updateEditorDraftAppearancePack(appearancePack: PluginAppearancePackBundle?) {
        val sess = _pluginEditorSession.value
        val cur = sess.draft
        val next = PluginVisualEditorEngine.applyDraftChange(
            session = sess,
            nextDraft = cur.copy(
                tier = if (appearancePack != null && cur.tier < 4) 4 else cur.tier,
                document = cur.document.copy(appearancePack = appearancePack)
            )
        )
        commitEditorSession(next)
    }

    fun toggleEditorTargetSlot(slotId: String) {
        val next = PluginVisualEditorEngine.toggleDraftTargetSlot(_pluginEditorSession.value, slotId)
        commitEditorSession(next)
    }

    fun setEditorCanvasMode(mode: EditorCanvasMode) {
        commitEditorSession(_pluginEditorSession.value.copy(mode = mode), clearGateReport = false)
    }

    fun setEditorPaletteFilter(query: String, category: String) {
        _pluginEditorSession.value = _pluginEditorSession.value.copy(
            paletteQuery = query,
            paletteCategory = category
        )
    }

    fun selectEditorNode(nodeId: String?) {
        commitEditorSession(_pluginEditorSession.value.copy(selectedNodeId = nodeId), clearGateReport = false)
    }

    fun dismissEditorNotice() {
        _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = null)
    }

    fun openValidationError(issue: PluginValidationIssue) {
        val targetId = issue.nodeId ?: _pluginEditorSession.value.selectedNodeId
        commitEditorSession(
            _pluginEditorSession.value.copy(
                selectedNodeId = targetId,
                lastActionNotice = "[${issue.code}] ${issue.message}"
            ),
            clearGateReport = false
        )
    }

    fun addEditorPaletteItem(item: PluginPaletteItem, activeRouteId: String? = null) {
        insertEditorPaletteItemRelative(item, null, BuilderDropPlacement.AFTER, activeRouteId)
    }

    fun insertEditorPaletteItemRelative(
        item: PluginPaletteItem,
        targetNodeId: String?,
        placement: BuilderDropPlacement,
        activeRouteId: String? = null
    ) {
        val res = PluginVisualBuilderEngine.insertNodeFromPaletteRelative(
            session = _pluginEditorSession.value,
            item = item,
            targetNodeId = targetNodeId,
            placement = placement,
            hostProfile = hostCompatibilityProfile,
            activeRouteId = activeRouteId
        )
        if (!res.accepted) {
            val msg = res.rejectionReason ?: "Drop rejected"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
            showToast(msg)
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun addEditorChildNode(containerId: String, item: PluginPaletteItem, activeRouteId: String? = null) {
        insertEditorPaletteItemRelative(item, containerId, BuilderDropPlacement.INSIDE, activeRouteId)
    }

    fun moveEditorNodeRelative(
        nodeId: String,
        targetNodeId: String,
        placement: BuilderDropPlacement
    ) {
        val res = PluginVisualBuilderEngine.moveNodeRelative(
            session = _pluginEditorSession.value,
            nodeId = nodeId,
            targetNodeId = targetNodeId,
            placement = placement,
            hostProfile = hostCompatibilityProfile
        )
        if (!res.accepted) {
            val msg = res.rejectionReason ?: "Reorder rejected"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
            showToast(msg)
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun moveEditorNodeByStep(nodeId: String, delta: Int) {
        val res = PluginVisualBuilderEngine.moveSiblingByStep(_pluginEditorSession.value, nodeId, delta)
        if (!res.accepted) {
            val msg = res.rejectionReason ?: "Cannot move block"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun indentEditorNode(nodeId: String) {
        val res = PluginVisualBuilderEngine.indentNode(_pluginEditorSession.value, nodeId, hostCompatibilityProfile)
        if (!res.accepted) {
            val msg = res.rejectionReason ?: "Cannot indent"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
            showToast(msg)
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun outdentEditorNode(nodeId: String) {
        val res = PluginVisualBuilderEngine.outdentNode(_pluginEditorSession.value, nodeId, hostCompatibilityProfile)
        if (!res.accepted) {
            val msg = res.rejectionReason ?: "Cannot outdent"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
            showToast(msg)
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun wrapEditorNodeInContainer(nodeId: String) {
        val res = PluginVisualBuilderEngine.wrapInContainer(_pluginEditorSession.value, nodeId, hostCompatibilityProfile)
        if (!res.accepted) {
            val msg = res.rejectionReason ?: "Cannot wrap"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
            showToast(msg)
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun extractEditorComponent(nodeId: String) {
        val res = PluginVisualBuilderEngine.extractComponent(_pluginEditorSession.value, nodeId)
        if (!res.accepted) {
            showToast(res.rejectionReason ?: "Cannot extract component")
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
            showToast(res.noticeMessage ?: "Extracted component")
        }
    }

    fun getEditorOutlineOpAvailability(nodeId: String?, op: BuilderOutlineOp): BuilderOperationAvailability =
        PluginVisualBuilderEngine.canPerformOutlineOp(_pluginEditorSession.value.draft, nodeId, op, hostCompatibilityProfile)

    fun getEditorDeleteImpact(nodeId: String): DeleteImpactReport =
        PluginVisualBuilderEngine.analyzeDeleteImpact(_pluginEditorSession.value.draft, nodeId)

    fun getPropertySpecsForSelectedNode(node: PluginNodeDef): List<BuilderPropertySpec> =
        PluginVisualBuilderEngine.buildPropertySpecsForNode(_pluginEditorSession.value.draft, node, hostCompatibilityProfile)

    fun applyEditorPropertyValues(nodeId: String, values: Map<String, String>) {
        val sess = _pluginEditorSession.value
        val cur = sess.draft.document.nodes.firstOrNull { it.nodeId == nodeId } ?: return
        val updated = PluginVisualBuilderEngine.applyPropertyValues(cur, values)
        commitEditorSession(PluginVisualEditorEngine.updateNode(sess, updated).copy(lastActionNotice = "Updated '${updated.title.ifBlank { updated.nodeId }}'"))
    }

    fun duplicateEditorNode(nodeId: String) {
        val res = PluginVisualBuilderEngine.duplicateNodeWithUniqueIds(_pluginEditorSession.value, nodeId, hostCompatibilityProfile)
        if (!res.accepted) {
            val msg = res.rejectionReason ?: "Duplicate blocked"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
            showToast(msg)
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun deleteEditorNode(nodeId: String) {
        val res = PluginVisualBuilderEngine.deleteNodeSafely(_pluginEditorSession.value, nodeId)
        if (!res.accepted) {
            showToast(res.rejectionReason ?: "Delete failed")
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun updateEditorNode(updated: PluginNodeDef) {
        commitEditorSession(PluginVisualEditorEngine.updateNode(_pluginEditorSession.value, updated))
    }

    fun addEditorVariable(variable: PluginVariableDef) {
        commitEditorSession(PluginVisualEditorEngine.addVariable(_pluginEditorSession.value, variable))
    }

    fun connectEditorNodes(fromNodeId: String, toNodeId: String, dataType: String) {
        val res = PluginVisualBuilderEngine.connectNodesValidated(_pluginEditorSession.value, fromNodeId, toNodeId, dataType, hostCompatibilityProfile)
        if (!res.accepted) {
            val msg = res.rejectionReason ?: "Connection rejected"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
            showToast(msg)
        } else {
            commitEditorSession(res.session.copy(lastActionNotice = res.noticeMessage))
        }
    }

    fun addEditorRoute(routeId: String, title: String, description: String = "") {
        val (nextDraft, err) = PluginVisualBuilderEngine.addRouteToDraft(_pluginEditorSession.value.draft, routeId, title, description)
        if (err != null) {
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = err)
            showToast(err)
        } else {
            val nextSess = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, nextDraft)
            commitEditorSession(nextSess.copy(lastActionNotice = "Added sub-screen '$title' ($routeId)"))
            showToast("Added screen '$title'")
        }
    }

    fun updateEditorRoute(routeId: String, title: String, description: String = "") {
        val nextDraft = PluginVisualBuilderEngine.updateRouteInDraft(_pluginEditorSession.value.draft, routeId, title, description)
        val nextSess = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, nextDraft)
        commitEditorSession(nextSess.copy(lastActionNotice = "Updated screen '$title'"))
    }

    fun deleteEditorRoute(routeId: String, fallbackRouteId: String = "main") {
        val nextDraft = PluginVisualBuilderEngine.deleteRouteFromDraft(_pluginEditorSession.value.draft, routeId, fallbackRouteId)
        val nextSess = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, nextDraft)
        commitEditorSession(nextSess.copy(lastActionNotice = "Deleted screen '$routeId'"))
        showToast("Deleted screen '$routeId'")
    }

    fun setEditorNodeRoute(nodeId: String, routeId: String) {
        val nextDraft = PluginVisualBuilderEngine.setNodeRoute(_pluginEditorSession.value.draft, nodeId, routeId)
        val nextSess = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, nextDraft)
        commitEditorSession(nextSess.copy(lastActionNotice = "Moved block to screen '$routeId'"))
    }

    fun undoEditor() {
        val next = PluginVisualEditorEngine.undo(_pluginEditorSession.value)
        commitEditorSession(next.copy(lastActionNotice = "Undid change"))
    }

    fun redoEditor() {
        val next = PluginVisualEditorEngine.redo(_pluginEditorSession.value)
        commitEditorSession(next.copy(lastActionNotice = "Redid change"))
    }

    fun saveEditorDraft() {
        val sess = _pluginEditorSession.value
        val now = System.currentTimeMillis()
        viewModelScope.launch(pluginIoDispatcher) {
            pluginStore.saveEditorDraft(sess.draft, nowEpochMs = now)
            pluginStore.saveRecoveryEditorSession(sess, nowEpochMs = now)
            _draftHistory.value = pluginStore.saveDraftCheckpoint(sess.draft, reason = "Saved Draft", nowEpochMs = now)
            _lastAutosaveEpochMs.value = now
            _pendingRecoveryPrompt.value = null
            _pluginDrafts.value = pluginStore.listEditorDrafts()
            val hasErrors = _editorCompatibilityReport.value.blockingErrors.isNotEmpty()
            showToast(
                if (hasErrors) "Saved incomplete local draft (recoverable; export stays blocked until valid)"
                else "Local draft saved offline"
            )
        }
    }

    fun refreshDraftHistoryForCurrentDraft() {
        val draftId = _pluginEditorSession.value.draft.draftId
        viewModelScope.launch(pluginIoDispatcher) {
            _draftHistory.value = pluginStore.listDraftCheckpoints(draftId)
        }
    }

    fun saveManualDraftCheckpoint(reason: String = "Manual Snapshot") {
        val draft = _pluginEditorSession.value.draft
        val cleanReason = reason.trim().ifBlank { "Manual Snapshot" }
        val now = System.currentTimeMillis()
        viewModelScope.launch(pluginIoDispatcher) {
            _draftHistory.value = pluginStore.saveDraftCheckpoint(draft, reason = cleanReason, nowEpochMs = now)
            showToast("Saved snapshot '$cleanReason' in Version History")
        }
    }

    fun restoreDraftCheckpoint(checkpoint: DraftHistoryCheckpoint) {
        val restored = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, checkpoint.draft)
        commitEditorSession(
            restored.copy(lastActionNotice = "Restored snapshot '${checkpoint.reason}' (Undo available)")
        )
        showToast("Restored snapshot '${checkpoint.reason}' (Undo available)")
    }

    fun dismissRecoveryPrompt() {
        _pendingRecoveryPrompt.value = null
    }

    fun revertToLastSavedDraft() {
        val currentDraftId = _pluginEditorSession.value.draft.draftId
        viewModelScope.launch(pluginIoDispatcher) {
            val saved = pluginStore.listEditorDrafts().firstOrNull { it.draftId == currentDraftId }
            pluginStore.clearRecoveryEditorSession()
            _pendingRecoveryPrompt.value = null
            if (saved != null) {
                val restored = PluginVisualEditorEngine.applyDraftChange(_pluginEditorSession.value, saved)
                commitEditorSession(restored.copy(lastActionNotice = "Reverted to last saved draft"))
                showToast("Reverted to last saved draft")
            } else {
                startNewEditorDraft()
                showToast("Discarded uncommitted autosave")
            }
        }
    }

    fun runEditorSimulation(preset: PluginSimulationPreset) {
        val draft = _pluginEditorSession.value.draft
        val report = PluginVisualEditorEngine.simulate(
            draft = draft,
            preset = preset,
            hostProfile = hostCompatibilityProfile
        )
        _pluginSimulationReport.value = report
    }

    fun evaluateEditorPreExportGates(): PreExportGateReport {
        val report = PluginVisualBuilderEngine.evaluatePreExportGates(
            draft = _pluginEditorSession.value.draft,
            hostProfile = hostCompatibilityProfile
        )
        _editorGateReport.value = report
        return report
    }

    fun dismissEditorGateReport() {
        _editorGateReport.value = null
    }

    fun prepareExportBloomDraftJson() {
        _editorExportedBloomDraftJson.value = PluginVisualBuilderEngine.exportDraftAsBloomDraftJson(
            draft = _pluginEditorSession.value.draft,
            hostProfile = hostCompatibilityProfile
        )
    }

    fun dismissExportBloomDraftJson() {
        _editorExportedBloomDraftJson.value = null
    }

    fun saveBloomDraftJsonToUri(uri: Uri) {
        val app = getApplication<Application>()
        val content = _editorExportedBloomDraftJson.value ?: PluginVisualBuilderEngine.exportDraftAsBloomDraftJson(
            draft = _pluginEditorSession.value.draft,
            hostProfile = hostCompatibilityProfile
        )
        viewModelScope.launch(pluginIoDispatcher) {
            runCatching {
                val bytes = content.toByteArray(Charsets.UTF_8)
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: throw IllegalStateException("Unable to open chosen document")
                showToast("Exported ${_pluginEditorSession.value.draft.pluginId}.bloomdraft.json (${bytes.size} bytes)")
            }.onFailure { err ->
                showToast("Draft save failed (nothing exported): ${err.message ?: "error"}")
            }
        }
    }

    fun loadBloomDraftJsonIntoEditor(rawDraftJson: String): DraftLoadIntoBuilderResult {
        val result = PluginVisualBuilderEngine.loadBloomDraftJsonIntoEditor(rawDraftJson, hostCompatibilityProfile)
        if (result.accepted && result.session != null) {
            val loadedSession = result.session.copy(
                lastActionNotice = "Loaded AI draft (${result.session.draft.displayName}) as LOCAL DRAFT / UNSIGNED",
                lastContextVersionWarning = result.contextVersionWarning
            )
            _pluginSimulationReport.value = null
            commitEditorSession(loadedSession)
            showToast(
                result.contextVersionWarning?.let { "Draft loaded with stale context warning" }
                    ?: "AI draft loaded into Visual Builder (local & unsigned)"
            )
        } else {
            val msg = result.rejectionReason ?: "Draft rejected"
            _pluginEditorSession.value = _pluginEditorSession.value.copy(lastActionNotice = msg)
            showToast("Draft rejected (active studio draft unchanged)")
        }
        return result
    }

    fun loadBloomDraftIntoEditorFromUri(uri: Uri, onResult: (DraftLoadIntoBuilderResult) -> Unit = {}) {
        val app = getApplication<Application>()
        viewModelScope.launch(pluginIoDispatcher) {
            val maxRead = hostCompatibilityProfile.quotasForTier(2).maxPackageBytes * 2
            val res = runCatching {
                val rawBytes = app.contentResolver.openInputStream(uri)?.use { stream ->
                    val baos = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    var read = stream.read(buf)
                    while (read > 0) {
                        total += read
                        if (total > maxRead) throw SecurityException("QUOTA_EXCEEDED: Draft exceeds ${maxRead}B.")
                        baos.write(buf, 0, read)
                        read = stream.read(buf)
                    }
                    baos.toByteArray()
                } ?: throw IllegalStateException("Unable to read selected .bloomdraft.json")
                val text = PluginCryptoAndPath.decodeUtf8Strict(rawBytes)
                    ?: throw IllegalArgumentException("INVALID_UTF8: Draft file is not UTF-8 text.")
                loadBloomDraftJsonIntoEditor(text)
            }.getOrElse { err ->
                val failed = DraftLoadIntoBuilderResult(
                    accepted = false,
                    rejectionReason = err.message ?: "Unable to load .bloomdraft.json",
                    issues = listOf(PluginValidationIssue("error", "MALFORMED_DRAFT", err.message ?: "Draft read error"))
                )
                showToast("Draft load failed (existing draft kept)")
                failed
            }
            onResult(res)
        }
    }

    fun loadValidatedAiDraftPreviewIntoEditor(onLoaded: () -> Unit = {}) {
        val preview = _pendingAiDraftPreview.value ?: return
        if (!preview.valid) {
            showToast("Fix draft errors before opening in Visual Builder")
            return
        }
        val res = loadBloomDraftJsonIntoEditor(preview.rawDraftJson)
        if (res.accepted) {
            _pendingAiDraftPreview.value = null
            onLoaded()
        }
    }

    fun stageCompiledEditorDraftForInstall() {
        val draft = _pluginEditorSession.value.draft
        viewModelScope.launch(pluginIoDispatcher) {
            val gateReport = PluginVisualBuilderEngine.evaluatePreExportGates(draft, hostCompatibilityProfile)
            _editorGateReport.value = gateReport
            if (!gateReport.allPassed) {
                val firstFail = gateReport.gates.firstOrNull { !it.passed }
                showToast("Staging blocked at Gate ${firstFail?.gateNumber ?: ""}: ${firstFail?.detail ?: "Fix validation errors"}")
                return@launch
            }
            val (record, report) = pluginStore.stageAndValidatePackage(gateReport.finalizedEntries, hostCompatibilityProfile)
            _pendingStagedPluginRecord.value = record
            _pendingStagedPluginReport.value = report
            refreshPluginsInternal()
            if (!report.valid) {
                showToast("Fix validation errors before installing: ${report.issues.firstOrNull { it.severity == "error" }?.message.orEmpty()}")
            } else {
                showToast("All 10 gates passed — staged for permission confirmation")
            }
        }
    }

    fun exportEditorDraftZipToUri(uri: Uri) {
        val app = getApplication<Application>()
        val draft = _pluginEditorSession.value.draft
        viewModelScope.launch(pluginIoDispatcher) {
            runCatching {
                val gateReport = PluginVisualBuilderEngine.evaluatePreExportGates(draft, hostCompatibilityProfile)
                _editorGateReport.value = gateReport
                if (!gateReport.allPassed || gateReport.finalizedEntries.isEmpty()) {
                    val failGate = gateReport.gates.firstOrNull { !it.passed }
                    throw IllegalStateException("Gate ${failGate?.gateNumber ?: "?"} blocked export: ${failGate?.detail ?: "validation errors"}")
                }
                val zipBytes = PluginImporter.writeDeterministicZip(gateReport.finalizedEntries)
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(zipBytes)
                    out.flush()
                } ?: throw IllegalStateException("Unable to open output stream")
                showToast("Exported ${draft.pluginId}.bloomplugin (${zipBytes.size} bytes, SHA-256 verified)")
            }.onFailure { err ->
                showToast("ZIP export blocked (nothing written): ${err.message ?: "error"}")
            }
        }
    }

    // S9 Export Context (Offline AI Authoring Package Spec Generator)

    fun prepareExportContextPreview(
        userPromptRequest: String = "",
        includeInstalledMetadata: Boolean = false,
        attachedPluginId: String? = null
    ) {
        viewModelScope.launch(pluginIoDispatcher) {
            runCatching {
                val installed = pluginStore.loadRegistrySafe().plugins
                val attachedFiles: Map<String, ByteArray> = if (!attachedPluginId.isNullOrBlank()) {
                    val target = installed.firstOrNull { it.pluginId == attachedPluginId }
                    if (target != null) {
                        val pkgDir = pluginStore.getPackageSlotDirForLifecycle(
                            target.pluginId,
                            target.activeVersion,
                            target.activeVersionCode
                        )
                        if (pkgDir.exists()) {
                            PluginImporter.readFolderEntriesSafe(pkgDir, hostCompatibilityProfile).getOrDefault(emptyMap())
                        } else emptyMap()
                    } else emptyMap()
                } else emptyMap()

                val routes = SanctuaryRoute.entries.map { r ->
                    HostRouteDescriptor(
                        route = r.route,
                        label = r.label,
                        purpose = when (r) {
                            SanctuaryRoute.TODAY -> "Daily Focus Stone, immediate context, recall due & next cue, quick-add links, Plugins entry card."
                            SanctuaryRoute.TIME_BLOCK -> "Now / Plan / Review modes, timeline scheduling, duration presets, focus timer."
                            SanctuaryRoute.GROWTH -> "13 native Growth Hubs (${GrowthHub.entries.joinToString { it.label }})."
                            SanctuaryRoute.INSIGHTS -> "Daily/weekly review scores, analytics charts, adherence metrics, Radar Balance."
                            SanctuaryRoute.REFLECT -> "End-of-day structured reflection, gratitude, and private encrypted journal entries."
                            SanctuaryRoute.URGE -> "90-second breathing & urge-interruption timer with reflection save."
                            SanctuaryRoute.SETTINGS -> "PIN security lock, theme preferences, encrypted JSON vault backup/import, offline APK export."
                            SanctuaryRoute.REMINDERS -> "Protected exact AlarmManager + Direct Boot alarm scheduler and diagnostics self-test."
                            SanctuaryRoute.PLUGINS -> "Offline plugin studio hub: Import ZIP/folder, sample installer, orphaned data recovery, permissions, enable/disable, rollback, uninstall, Export Context."
                            SanctuaryRoute.PLUGIN_EDITOR -> "Interactive drag-and-drop & accessible outline builder, deterministic simulator, .bloomplugin exporter, Export Context."
                            SanctuaryRoute.PLUGIN_DETAIL -> "Host-owned UI container hosting slot approved.plugin.detail."
                        },
                        backBehavior = if (r in setOf(SanctuaryRoute.TODAY, SanctuaryRoute.TIME_BLOCK, SanctuaryRoute.GROWTH, SanctuaryRoute.INSIGHTS)) {
                            "Root bottom-tab destination."
                        } else {
                            "Pops back to Home or Plugins hub."
                        }
                    )
                }

                // Collect private markers purely for internal redaction self-check (never serialized into export)
                val sensitiveMarkers = buildList {
                    prefs.value.pinHash.takeIf { it.isNotBlank() }?.let { add(it) }
                    val curState = _activePluginState.value
                    curState?.records?.values?.flatten()?.forEach { rec ->
                        rec.summary.takeIf { it.length >= 4 }?.let { add(it) }
                    }
                }

                val preview = PluginExportContextGenerator.generate(
                    profile = hostCompatibilityProfile,
                    options = ExportContextOptions(
                        userPromptRequest = userPromptRequest,
                        includeInstalledMetadata = includeInstalledMetadata,
                        attachedPluginId = attachedPluginId
                    ),
                    installedPlugins = installed,
                    attachedPackageFiles = attachedFiles,
                    hostRoutes = routes,
                    knownSensitiveMarkers = sensitiveMarkers
                )
                if (!preview.redactionPassed) {
                    throw SecurityException("Export Context aborted by privacy redaction guard.")
                }
                _exportContextPreview.value = preview
            }.onFailure { err ->
                showToast("Export Context failed: ${err.message ?: "error"}")
            }
        }
    }

    fun dismissExportContextPreview() {
        _exportContextPreview.value = null
    }

    fun saveExportContextToUri(uri: Uri) {
        val preview = _exportContextPreview.value ?: run {
            showToast("Export Context failed: no prepared preview")
            return
        }
        val app = getApplication<Application>()
        viewModelScope.launch(pluginIoDispatcher) {
            runCatching {
                val bytes = preview.markdownContent.toByteArray(Charsets.UTF_8)
                if (bytes.isEmpty()) throw IllegalStateException("Generated context file is empty")
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: throw IllegalStateException("Unable to open chosen document")
                showToast("Saved ${preview.fileName} (${bytes.size} bytes)")
            }.onFailure { err ->
                showToast("Save failed (nothing exported): ${err.message ?: "error"}")
            }
        }
    }

    // S9.6 Import AI Draft (.bloomdraft.json / pasted text)

    fun importAiDraftFromUri(uri: Uri, onLoadedRawText: (String) -> Unit = {}) {
        val app = getApplication<Application>()
        viewModelScope.launch(pluginIoDispatcher) {
            runCatching {
                val maxRead = hostCompatibilityProfile.quotasForTier(2).maxPackageBytes * 2
                val rawBytes = app.contentResolver.openInputStream(uri)?.use { stream ->
                    val baos = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    var read = stream.read(buf)
                    while (read > 0) {
                        total += read
                        if (total > maxRead) {
                            throw SecurityException("QUOTA_EXCEEDED: Draft file exceeds ${maxRead} byte ceiling.")
                        }
                        baos.write(buf, 0, read)
                        read = stream.read(buf)
                    }
                    baos.toByteArray()
                } ?: throw IllegalStateException("Unable to open selected .bloomdraft.json file")

                val rawText = PluginCryptoAndPath.decodeUtf8Strict(rawBytes)
                    ?: throw IllegalArgumentException("INVALID_UTF8: Draft file is not valid UTF-8 text.")
                onLoadedRawText(rawText)
                val preview = PluginDraftImporter.validateDraftJson(rawText, hostCompatibilityProfile)
                _pendingAiDraftPreview.value = preview
                if (preview.valid) {
                    showToast("AI draft validated (${preview.displayName}) — review summary to stage")
                } else {
                    val code = preview.issues.firstOrNull { it.severity == "error" }?.code ?: "INVALID"
                    showToast("AI draft rejected ($code)")
                }
            }.onFailure { err ->
                showToast("Draft import failed: ${err.message ?: "error"}")
            }
        }
    }

    fun validateAiDraftText(rawDraftJson: String) {
        viewModelScope.launch(pluginIoDispatcher) {
            val preview = PluginDraftImporter.validateDraftJson(rawDraftJson, hostCompatibilityProfile)
            _pendingAiDraftPreview.value = preview
            if (preview.valid) {
                showToast("AI draft validated (${preview.displayName}) — review summary to stage")
            } else {
                val code = preview.issues.firstOrNull { it.severity == "error" }?.code ?: "INVALID"
                showToast("AI draft rejected ($code)")
            }
        }
    }

    fun stageValidatedAiDraft() {
        val preview = _pendingAiDraftPreview.value ?: return
        if (!preview.valid || preview.generatedPackageEntries.isEmpty()) {
            showToast("Fix draft errors before staging")
            return
        }
        viewModelScope.launch(pluginIoDispatcher) {
            val (record, report) = pluginStore.stageAndValidatePackage(
                entries = preview.generatedPackageEntries,
                hostProfile = hostCompatibilityProfile
            )
            _pendingStagedPluginRecord.value = record
            _pendingStagedPluginReport.value = report
            _pendingAiDraftPreview.value = null
            refreshPluginsInternal()
            evaluatePendingRelink(report)
            if (!report.valid) {
                showToast("Draft staging blocked: ${report.issues.firstOrNull { it.severity == "error" }?.code ?: "error"}")
            } else {
                showToast("Draft staged (local & unsigned) — review permissions below")
            }
        }
    }

    fun dismissAiDraftPreview() {
        _pendingAiDraftPreview.value = null
    }

    // === PHASE 6: HOST CONTRIBUTIONS, FEDERATED SEARCH & CONFIRMED COMMAND BROKER ===

    fun stageHostCommandProposal(
        pluginId: String,
        approvedCapabilities: List<String>,
        commandType: String,
        title: String,
        summary: String,
        targetRoute: String? = null,
        suggestionKind: String? = null,
        suggestionDurationMin: Int? = null
    ) {
        val outcome = hostCommandBroker.stageCommandProposal(
            pluginId = pluginId,
            approvedCapabilities = approvedCapabilities,
            commandType = commandType,
            title = title,
            summary = summary,
            targetRoute = targetRoute,
            suggestionKind = suggestionKind,
            suggestionDurationMin = suggestionDurationMin
        )
        _pendingHostCommandProposals.value = hostCommandBroker.listPendingProposals()
        showToast(outcome.message)
    }

    fun confirmHostCommandProposal(
        proposalId: String,
        confirmed: Boolean,
        onNavigateRoute: (SanctuaryRoute) -> Unit = {}
    ) {
        val outcome = hostCommandBroker.confirmProposal(proposalId, confirmed)
        _pendingHostCommandProposals.value = hostCommandBroker.listPendingProposals()
        if (outcome.ok && outcome.proposal != null) {
            val prop = outcome.proposal
            if (prop.commandType == "open_host_route" && !prop.targetRoute.isNullOrBlank()) {
                val target = SanctuaryRoute.entries.firstOrNull { it.route == prop.targetRoute }
                if (target != null) {
                    onNavigateRoute(target)
                }
            } else if (prop.commandType == "queue_suggestion") {
                setQuickAddOpen(true)
            }
        }
        showToast(outcome.message)
    }

    fun runFederatedPluginSearch(query: String) {
        _federatedSearchQuery.value = query
        viewModelScope.launch(pluginIoDispatcher) {
            _federatedSearchHits.value = if (query.isBlank()) {
                emptyList()
            } else {
                PluginHostContributionsEngine.queryFederatedPluginSearch(pluginStore, query)
            }
        }
    }

    // === PHASE 7: APPEARANCE & MEDIA EXTENSIONS ===

    fun setPluginsStudioTab(tab: String) {
        _pluginsStudioTab.value = if (tab == "appearance") "appearance" else "library"
    }

    fun openAppearanceStudio() {
        _pluginsStudioTab.value = "appearance"
    }

    private fun syncAppearanceStateFromSelection(
        selection: HostAppearanceSelection,
        persistToDisk: Boolean
    ) {
        val catalog = _discoveredAppearanceCatalog.value
        val themePack = catalog.themePacks
            .firstOrNull { it.pack.packId == selection.themePackId }?.pack
            ?: PluginAppearanceAndMediaEngine.BUILTIN_THEME_PACKS.first()
        val audit = PluginAppearanceAndMediaEngine.auditAndApplyThemePack(themePack)
        val fontPack = catalog.fontPacks
            .firstOrNull { it.pack.packId == selection.fontPackId }?.pack
            ?: PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS.first()
        val fontCheck = PluginAppearanceAndMediaEngine.validateFontPack(
            fontPack.copy(scaleFactor = selection.fontScaleOverride)
        )
        val motionPack = catalog.motionPacks
            .firstOrNull { it.pack.packId == selection.motionPackId }?.pack
            ?: PluginAppearanceAndMediaEngine.BUILTIN_MOTION_PACKS[1]
        val motionRuntime = PluginAppearanceAndMediaEngine.resolveEffectiveMotion(
            pack = motionPack,
            hostReducedMotion = selection.reducedMotionEnabled
        )

        val resolvedSelection = selection.copy(
            themePackId = audit.effectivePack.packId,
            fontPackId = fontCheck.normalizedPack.packId,
            fontScaleOverride = fontCheck.normalizedPack.scaleFactor
        )
        _activeAppearanceSelection.value = resolvedSelection
        _lastThemeAuditReport.value = audit
        _activeThemePack.value = audit.effectivePack
        _activeFontPack.value = fontCheck.normalizedPack
        _resolvedFontScale.value = fontCheck.normalizedPack.scaleFactor
        _resolvedMotionRuntime.value = motionRuntime
        if (persistToDisk) {
            viewModelScope.launch(pluginIoDispatcher) {
                pluginStore.saveAppearanceSelection(resolvedSelection)
            }
        }
    }

    fun selectThemePack(packId: String) {
        val next = _activeAppearanceSelection.value.copy(themePackId = packId)
        syncAppearanceStateFromSelection(next, persistToDisk = true)
        showToast("Applied theme pack: ${_activeThemePack.value.name}")
    }

    fun runContrastRollbackSelfTest(testLowContrast: Boolean = true) {
        val base = _activeThemePack.value
        val candidate = if (testLowContrast) {
            base.copy(
                light = base.light.copy(
                    surface = "#D9D7D0",
                    text = "#B8B5AD"
                )
            )
        } else {
            base
        }
        val audit = PluginAppearanceAndMediaEngine.auditAndApplyThemePack(candidate)
        _lastThemeAuditReport.value = audit
        _activeThemePack.value = audit.effectivePack
        if (audit.rolledBackToDefault) {
            val next = _activeAppearanceSelection.value.copy(themePackId = audit.effectivePack.packId)
            _activeAppearanceSelection.value = next
            viewModelScope.launch(pluginIoDispatcher) { pluginStore.saveAppearanceSelection(next) }
            showToast("Unreadable contrast rejected — auto-rolled back to Ink & Ember safe default")
        } else {
            showToast("Contrast verified WCAG AA (>= 4.5:1)")
        }
    }

    fun selectFontPack(packId: String) {
        val fp = _discoveredAppearanceCatalog.value.fontPacks
            .firstOrNull { it.pack.packId == packId }?.pack
            ?: PluginAppearanceAndMediaEngine.BUILTIN_FONT_PACKS.firstOrNull { it.packId == packId }
            ?: return
        val next = _activeAppearanceSelection.value.copy(
            fontPackId = fp.packId,
            fontScaleOverride = fp.scaleFactor
        )
        syncAppearanceStateFromSelection(next, persistToDisk = true)
        showToast("Applied font pack: ${fp.name}")
    }

    fun updateFontScale(scale: Double) {
        val clamped = scale.coerceIn(0.9, 2.0)
        val next = _activeAppearanceSelection.value.copy(fontScaleOverride = clamped)
        syncAppearanceStateFromSelection(next, persistToDisk = true)
    }

    fun selectMotionPack(packId: String) {
        val next = _activeAppearanceSelection.value.copy(motionPackId = packId)
        syncAppearanceStateFromSelection(next, persistToDisk = true)
    }

    fun toggleReducedMotion(enabled: Boolean) {
        val next = _activeAppearanceSelection.value.copy(reducedMotionEnabled = enabled)
        syncAppearanceStateFromSelection(next, persistToDisk = true)
    }

    fun previewMindfulnessTone(toneId: String) {
        val tone = _discoveredAppearanceCatalog.value.audioPacks
            .flatMap { it.pack.tones }
            .firstOrNull { it.toneId == toneId }
            ?: PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK.tones.firstOrNull { it.toneId == toneId }
            ?: return
        viewModelScope.launch(Dispatchers.Default) {
            val played = PluginAppearanceAndMediaEngine.previewAudioToneSafe(tone)
            _lastRingtoneStatusMessage.value = if (played) {
                "Previewed '${tone.label}' safely via USAGE_MEDIA (alarm channels untouched)."
            } else {
                "Verified '${tone.label}' spec offline (${tone.frequenciesHz.joinToString("/")} Hz · ${tone.channelIsolation})."
            }
            showToast(_lastRingtoneStatusMessage.value)
        }
    }

    fun assignMindfulnessCue(toneId: String, isAlarmChannelTarget: Boolean = false) {
        val tone = _discoveredAppearanceCatalog.value.audioPacks
            .flatMap { it.pack.tones }
            .firstOrNull { it.toneId == toneId }
            ?: PluginAppearanceAndMediaEngine.BUILTIN_AUDIO_PACK.tones.firstOrNull { it.toneId == toneId }
            ?: return
        val outcome = PluginAppearanceAndMediaEngine.requestGuardedRingtoneAssignment(
            tone = tone,
            userConfirmed = true,
            isAlarmChannelTarget = isAlarmChannelTarget
        )
        _lastRingtoneStatusMessage.value = outcome.message
        if (outcome.ok && !outcome.assignedToneId.isNullOrBlank()) {
            val next = _activeAppearanceSelection.value.copy(mindfulnessCueToneId = outcome.assignedToneId)
            syncAppearanceStateFromSelection(next, persistToDisk = true)
        }
        showToast(outcome.message)
    }

    fun selectWatchDialPreview(dialId: String) {
        val next = _activeAppearanceSelection.value.copy(selectedWatchDialId = dialId)
        syncAppearanceStateFromSelection(next, persistToDisk = true)
        val dial = _discoveredAppearanceCatalog.value.watchDials
            .firstOrNull { it.dial.dialId == dialId }?.dial
            ?: PluginAppearanceAndMediaEngine.BUILTIN_WATCH_DIAL_CATALOG.firstOrNull { it.dialId == dialId }
        if (dial != null) {
            showToast("Selected preview dial: ${dial.name}")
        }
    }

    fun resetAppearanceDefaults() {
        val defaults = HostAppearanceSelection()
        syncAppearanceStateFromSelection(defaults, persistToDisk = true)
        _lastRingtoneStatusMessage.value = "Reset to verified Ink & Ember Classic defaults."
        showToast("Appearance & media packs reset to defaults")
    }

    // === SECTION 14: CLOUD AI HUB & CAIRN AGENT GATEWAY ===

    private fun updateCloudSession(transform: (CloudAiHubSessionState) -> CloudAiHubSessionState) {
        val next = transform(_cloudAiSession.value)
        _cloudAiSession.value = next
        runCatching {
            companionPrefs.edit()
                .putString("cloud_ai_hub_json", CloudAiHubEngine.hubJson.encodeToString(CloudAiHubSessionState.serializer(), next))
                .apply()
        }
    }

    fun setCloudGatewayUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        if (clean.isNotBlank() && !CloudAiHubEngine.isSafeServerBaseUrl(clean)) {
            showToast("Gateway URL must be https:// or localhost/10.0.2.2")
            return
        }
        updateCloudSession { it.copy(gatewayBaseUrl = clean) }
        if (clean.isNotBlank()) refreshCloudProviders()
    }

    fun refreshCloudProviders() {
        val baseUrl = _cloudAiSession.value.gatewayBaseUrl.trim()
        if (baseUrl.isBlank()) {
            _cloudCatalog.value = CloudAiHubEngine.defaultCatalog()
            return
        }
        _cloudCatalogLoading.value = true
        viewModelScope.launch(pluginIoDispatcher) {
            val res = CloudAiHubEngine.fetchRemoteProvidersCatalog(baseUrl)
            res.onSuccess { cat ->
                _cloudCatalog.value = cat
            }.onFailure { err ->
                _cloudCatalog.value = CloudAiHubEngine.defaultCatalog(
                    statusDetail = "Server AI gateway unreachable (${err.message ?: "offline"}). Local Command Helper remains available."
                )
            }
            _cloudCatalogLoading.value = false
        }
    }

    fun updateCloudContextPolicy(policy: CloudContextSharePolicy) {
        updateCloudSession { it.copy(contextPolicy = policy) }
    }

    fun toggleCloudSectionExclusion(sectionId: String) {
        updateCloudSession { prev ->
            val current = prev.contextPolicy.excludedItemIds.toMutableSet()
            if (!current.add(sectionId)) current.remove(sectionId)
            prev.copy(contextPolicy = prev.contextPolicy.copy(excludedItemIds = current.toList()))
        }
    }

    fun addCloudCustomRedaction(term: String) {
        val clean = term.trim()
        if (clean.length < 2) return
        updateCloudSession { prev ->
            val next = (prev.contextPolicy.customRedactions + clean).distinct().take(20)
            prev.copy(contextPolicy = prev.contextPolicy.copy(customRedactions = next))
        }
    }

    fun removeCloudCustomRedaction(term: String) {
        updateCloudSession { prev ->
            val next = prev.contextPolicy.customRedactions.filterNot { it == term }
            prev.copy(contextPolicy = prev.contextPolicy.copy(customRedactions = next))
        }
    }

    fun updateCloudDraftPrompt(text: String) {
        updateCloudSession { it.copy(draftPrompt = text) }
    }

    fun switchCloudTarget(
        nextProviderId: String,
        nextModelId: String,
        nextModelLabel: String,
        cancelIfBusy: Boolean = false
    ): Boolean {
        val current = _cloudAiSession.value
        if (cancelIfBusy && !current.inFlightRequestId.isNullOrBlank()) {
            activeCloudCancelFlag.set(true)
        }
        val outcome = CloudAiHubEngine.switchCloudChatTarget(
            session = current,
            nextProviderId = nextProviderId,
            nextModelId = nextModelId,
            nextModelLabel = nextModelLabel,
            finishFirstIfBusy = !cancelIfBusy
        )
        if (!outcome.switched && outcome.blockedReason != null) {
            return false
        }
        updateCloudSession { outcome.session }
        return true
    }

    fun cancelInFlightCloudRequest() {
        activeCloudCancelFlag.set(true)
        updateCloudSession { it.copy(inFlightRequestId = null) }
    }

    fun addCustomCloudPlatform(platform: CustomCloudPlatformSpec) {
        updateCloudSession { prev ->
            val nextPlatforms = (prev.customPlatforms.filterNot { it.id == platform.id } + platform).takeLast(16)
            prev.copy(
                customPlatforms = nextPlatforms,
                selectedProviderId = platform.id,
                selectedModelId = platform.defaultModelId
            )
        }
        showToast("Added AI platform ${platform.label}")
    }

    fun removeCustomCloudPlatform(providerId: String) {
        updateCloudSession { prev ->
            val nextPlatforms = prev.customPlatforms.filterNot { it.id == providerId }
            val fallbackSelected = prev.selectedProviderId == providerId
            prev.copy(
                customPlatforms = nextPlatforms,
                selectedProviderId = if (fallbackSelected) "google_gemini" else prev.selectedProviderId,
                selectedModelId = if (fallbackSelected) "gemini-4-hydrogen" else prev.selectedModelId
            )
        }
    }

    fun addCustomCloudModel(entry: CustomCloudModelEntry) {
        val cleanId = entry.id.trim()
        if (cleanId.isBlank()) return
        val normalized = entry.copy(id = cleanId, label = entry.label.trim().ifBlank { cleanId })
        updateCloudSession { prev ->
            val nextModels = (prev.customModels.filterNot { it.providerId == normalized.providerId && it.id == normalized.id } + normalized).takeLast(48)
            prev.copy(
                customModels = nextModels,
                selectedProviderId = normalized.providerId,
                selectedModelId = normalized.id
            )
        }
        showToast("Added model $cleanId")
    }

    fun removeCustomCloudModel(providerId: String, modelId: String) {
        updateCloudSession { prev ->
            val nextModels = prev.customModels.filterNot { it.providerId == providerId && it.id == modelId }
            prev.copy(customModels = nextModels)
        }
    }

    fun resetCloudChatThread() {
        val prev = _cloudAiSession.value
        activeCloudCancelFlag.set(true)
        updateCloudSession {
            CloudAiHubSessionState(
                gatewayBaseUrl = prev.gatewayBaseUrl,
                selectedProviderId = prev.selectedProviderId,
                selectedModelId = prev.selectedModelId,
                customPlatforms = prev.customPlatforms,
                customModels = prev.customModels
            )
        }
        showToast("Cloud AI thread cleared")
    }

    fun sendCloudPrompt(promptOverride: String? = null) {
        val current = _cloudAiSession.value
        val text = (promptOverride ?: current.draftPrompt).trim()
        if (text.isBlank() || !current.inFlightRequestId.isNullOrBlank()) return

        val reqId = "req_${System.currentTimeMillis()}"
        val now = System.currentTimeMillis()
        val userMsg = CloudChatMessage(
            id = "msg_u_$now",
            role = "user",
            text = text,
            timestamp = now,
            providerId = current.selectedProviderId,
            modelId = current.selectedModelId
        )
        val nextMsgs = current.messages + userMsg
        updateCloudSession {
            it.copy(
                messages = nextMsgs,
                draftPrompt = if (promptOverride == null) "" else it.draftPrompt,
                inFlightRequestId = reqId,
                lastError = null
            )
        }

        val cancelFlag = AtomicBoolean(false)
        activeCloudCancelFlag = cancelFlag
        val snapshotState = appState.value
        val bundle = CloudAiHubEngine.buildPreflightContextDiff(snapshotState, current.contextPolicy)
        val mergedCatalog = CloudAiHubEngine.mergeCatalogWithCustomRegistry(
            _cloudCatalog.value,
            current.customPlatforms,
            current.customModels
        )
        val activeProv = mergedCatalog.providers.firstOrNull { it.id == current.selectedProviderId }
        val activeModel = activeProv?.models?.firstOrNull { it.id == current.selectedModelId }
        val customConfig = current.customPlatforms.firstOrNull { it.id == current.selectedProviderId }

        viewModelScope.launch(pluginIoDispatcher) {
            val res = CloudAiHubEngine.dispatchRemoteChatCompletion(
                baseUrl = current.gatewayBaseUrl,
                providerId = current.selectedProviderId,
                modelId = current.selectedModelId,
                mode = "chat",
                approvedContextText = bundle.outgoingText,
                messages = nextMsgs,
                state = snapshotState,
                supportsToolCalls = activeModel?.supportsToolCalls ?: true,
                customProviderConfig = customConfig,
                cancelled = cancelFlag
            )
            if (cancelFlag.get()) {
                updateCloudSession { s ->
                    if (s.inFlightRequestId == reqId) s.copy(inFlightRequestId = null) else s
                }
                return@launch
            }
            if (!res.ok) {
                updateCloudSession { s ->
                    s.copy(
                        inFlightRequestId = null,
                        lastError = CloudChatError(
                            code = res.errorCode ?: "ERROR",
                            message = res.errorMessage ?: "Provider request failed.",
                            retryable = res.retryable,
                            failedPrompt = text
                        )
                    )
                }
                return@launch
            }

            val replyMsg = CloudChatMessage(
                id = "msg_a_${System.currentTimeMillis()}",
                role = "assistant",
                text = res.replyText,
                timestamp = System.currentTimeMillis(),
                providerId = current.selectedProviderId,
                modelId = current.selectedModelId,
                proposalIds = res.proposals.map { it.id },
                harnessTrace = res.harnessTrace
            )
            updateCloudSession { s ->
                s.copy(
                    inFlightRequestId = null,
                    messages = s.messages + replyMsg,
                    proposals = res.proposals + s.proposals,
                    lastError = null
                )
            }
        }
    }

    fun approveCloudToolProposal(proposalId: String) {
        val proposal = _cloudAiSession.value.proposals.firstOrNull { it.id == proposalId } ?: return
        if (proposal.status != "pending_approval") return

        when (proposal.toolName) {
            "propose_goal_or_roadmap_adjustment" -> {
                val preview = proposal.goalPreview ?: return
                val res = CloudAiHubEngine.applyGoalAdjustmentProposal(preview, appState.value)
                if (!res.ok || res.nextState == null || res.undoSnapshot == null) {
                    showToast(res.error ?: "Could not apply goal adjustment")
                    return
                }
                updateState(toast = "Goal adjustment applied (Undo available)") { _ -> res.nextState }
                updateCloudSession { s ->
                    s.copy(
                        undoStack = s.undoStack + res.undoSnapshot,
                        proposals = s.proposals.map { p ->
                            if (p.id == proposalId) {
                                p.copy(
                                    status = "approved_applied",
                                    undoSnapshotId = res.undoSnapshot.id,
                                    resultMessage = "Applied: ${res.undoSnapshot.label}"
                                )
                            } else p
                        }
                    )
                }
            }
            "propose_reminder_schedule" -> {
                val preview = proposal.reminderPreview ?: return
                val alarm = CloudAiHubEngine.buildMultiDayAlarmFromProposal(preview)
                upsertMultiDayAlarm(alarm)
                updateCloudSession { s ->
                    s.copy(
                        proposals = s.proposals.map { p ->
                            if (p.id == proposalId) {
                                p.copy(
                                    status = "approved_applied",
                                    resultMessage = "Scheduled ${preview.dateYmd} ${preview.timeHm} (${preview.timezone})"
                                )
                            } else p
                        }
                    )
                }
            }
            "propose_declarative_plugin_draft" -> {
                val draftPreview = proposal.pluginPreview ?: return
                val validated = PluginDraftImporter.validateDraftJson(draftPreview.draftJson, hostCompatibilityProfile)
                if (!validated.valid || validated.generatedPackageEntries.isEmpty()) {
                    val err = validated.issues.firstOrNull { it.severity == "error" }?.message ?: "Draft blocked by validator"
                    updateCloudSession { s ->
                        s.copy(proposals = s.proposals.map { p -> if (p.id == proposalId) p.copy(status = "failed", resultMessage = err) else p })
                    }
                    showToast(err)
                    return
                }
                updateCloudSession { s ->
                    s.copy(proposals = s.proposals.map { p -> if (p.id == proposalId) p.copy(status = "applying") else p })
                }
                viewModelScope.launch(pluginIoDispatcher) {
                    val (record, report) = pluginStore.stageAndValidatePackage(
                        entries = validated.generatedPackageEntries,
                        hostProfile = hostCompatibilityProfile
                    )
                    if (!report.valid || record == null) {
                        val err = report.issues.firstOrNull { it.severity == "error" }?.message ?: "Staging blocked"
                        updateCloudSession { s ->
                            s.copy(proposals = s.proposals.map { p -> if (p.id == proposalId) p.copy(status = "failed", resultMessage = err) else p })
                        }
                        showToast(err)
                        return@launch
                    }
                    val act = PluginLifecycleManager.activateTransactionally(
                        store = pluginStore,
                        pluginId = record.pluginId,
                        stagedVersion = record.activeVersion,
                        stagedVersionCode = record.activeVersionCode,
                        approvedCapabilities = validated.requestedCapabilities,
                        enableImmediately = true,
                        hostProfile = hostCompatibilityProfile
                    )
                    refreshPluginsInternal()
                    val ok = act.outcome == PluginActivationOutcome.ENABLED || act.outcome == PluginActivationOutcome.DISABLED
                    updateCloudSession { s ->
                        s.copy(
                            proposals = s.proposals.map { p ->
                                if (p.id == proposalId) {
                                    p.copy(
                                        status = if (ok) "approved_applied" else "failed",
                                        resultMessage = if (ok) "Validated & installed plugin ${record.pluginId}" else act.message
                                    )
                                } else p
                            }
                        )
                    }
                    showToast(act.message)
                }
            }
            "propose_journal_selection_rewrite" -> {
                val rw = proposal.journalRewritePreview ?: return
                applyApprovedJournalSelectionRewrite(rw)
                updateCloudSession { s ->
                    s.copy(
                        proposals = s.proposals.map { p ->
                            if (p.id == proposalId) {
                                p.copy(status = "approved_applied", resultMessage = "Updated journal selection (original preserved)")
                            } else p
                        }
                    )
                }
            }
        }
    }

    fun rejectCloudToolProposal(proposalId: String) {
        updateCloudSession { s ->
            s.copy(
                proposals = s.proposals.map { p ->
                    if (p.id == proposalId) p.copy(status = "rejected", resultMessage = "Rejected before execution.")
                    else p
                }
            )
        }
    }

    fun undoLastCloudGoalChange() {
        val (restored, nextSession, nextState) = CloudAiHubEngine.undoLastGoalRoadmapChange(_cloudAiSession.value, appState.value)
        if (!restored) return
        updateState(toast = "Reverted last AI goal/roadmap change") { _ -> nextState }
        updateCloudSession { nextSession }
    }

    fun applyApprovedJournalSelectionRewrite(preview: JournalRewritePreview) {
        val id = preview.entryId ?: return
        val existingEntry = appState.value.jr.firstOrNull { it.id == id } ?: return
        val now = System.currentTimeMillis()
        val currentStore = _journalCompanionStore.value
        val prevMeta = currentStore.metadataById[id] ?: JournalHubMetadata(entryId = id, createdAtMs = now)
        val preservedOriginal = prevMeta.rewriteOriginalBody ?: existingEntry.t
        val nextMeta = prevMeta.copy(
            rewriteOriginalBody = preservedOriginal,
            rewriteProviderLabel = preview.providerLabel,
            updatedAtMs = now
        )
        persistJournalStore(currentStore.copy(metadataById = currentStore.metadataById + (id to nextMeta)))
        updateState(toast = "Applied journal selection rewrite (original preserved)") { s ->
            s.copy(
                jr = s.jr.map { j ->
                    if (j.id == id) j.copy(t = preview.mergedFullBody) else j
                }
            )
        }
    }

    fun restoreJournalPreRewriteOriginal(entryId: String): String? {
        val currentStore = _journalCompanionStore.value
        val meta = currentStore.metadataById[entryId] ?: return null
        val orig = meta.rewriteOriginalBody ?: return null
        val now = System.currentTimeMillis()
        persistJournalStore(
            currentStore.copy(
                metadataById = currentStore.metadataById + (entryId to meta.copy(
                    rewriteOriginalBody = null,
                    rewriteProviderLabel = null,
                    updatedAtMs = now
                ))
            )
        )
        updateState(toast = "Restored original text before AI rewrite") { s ->
            s.copy(jr = s.jr.map { j -> if (j.id == entryId) j.copy(t = orig) else j })
        }
        return orig
    }
}
