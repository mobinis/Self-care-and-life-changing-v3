package com.selfcarehero.nativeapp

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootLoadResult
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.CloudAiHubEngine
import com.selfcarehero.nativeapp.domain.CloudAiHubSessionState
import com.selfcarehero.nativeapp.domain.CompanionStateBackupBridge
import com.selfcarehero.nativeapp.domain.CompanionStorageContract
import com.selfcarehero.nativeapp.domain.EntityRelationEngine
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.JournalCompanionStoreSnapshot
import com.selfcarehero.nativeapp.domain.JournalDraftSnapshot
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffEngine
import com.selfcarehero.nativeapp.domain.ManualAiHandoffSessionState
import com.selfcarehero.nativeapp.domain.MeasurableTarget
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.RoadmapGoal
import com.selfcarehero.nativeapp.domain.VideoPlaybackProgress
import com.selfcarehero.nativeapp.domain.VideoProgressStoreSnapshot
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import com.selfcarehero.nativeapp.plugins.EditorDraftDocument
import com.selfcarehero.nativeapp.plugins.IsolatedPluginStore
import com.selfcarehero.nativeapp.plugins.PluginAppearanceAndMediaEngine
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.deleteMeasurableTarget
import com.selfcarehero.nativeapp.ui.deleteRoadmapGoal
import com.selfcarehero.nativeapp.ui.saveMeasurableTarget
import com.selfcarehero.nativeapp.ui.saveRoadmapGoal
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuditRootFixRegressionTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: SanctuaryRepository
    private val nowMs = CairnTestFixtures.FIXED_EPOCH_MS

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        clearStorage()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SanctuaryRepository(app, customDb = db)
    }

    @After
    fun tearDown() {
        db.close()
        clearStorage()
    }

    private fun clearStorage() {
        CairnTestFixtures.resetRobolectricAppStorage(app)
        File(app.filesDir, "restore_points").deleteRecursively()
        app.getSharedPreferences(CompanionStorageContract.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun manualAiCreateHabitAttachesToRealRootPillarInsteadOfOrphanRootZero() {
        val state = CairnTestFixtures.freshState()
        val reply = """
            ```json
            {
              "cairn_action_plan": {
                "actions": [
                  {
                    "type": "create_habit",
                    "params": { "name": "Read 10 pages", "routineTime": "evening", "pillar": "0" }
                  }
                ]
              }
            }
            ```
        """.trimIndent()
        val parsed = ManualAiHandoffEngine.parseAndValidateAiReply(
            rawReply = reply,
            state = state,
            todayIso = CairnTestFixtures.FIXED_TODAY,
            nowMs = nowMs
        )
        assertTrue("Expected create_habit validation to succeed: ${parsed.errors}", parsed.ok)
        val exec = ManualAiHandoffEngine.executeApprovedAction(
            proposalId = parsed.proposals.first().id,
            appState = state,
            session = ManualAiHandoffSessionState(proposals = parsed.proposals),
            todayIso = CairnTestFixtures.FIXED_TODAY,
            nowMs = nowMs + 100L
        )
        assertTrue(exec.ok)
        val created = exec.nextAppState.nodes.firstOrNull { it.n == "Read 10 pages" }
        assertNotNull(created)
        assertTrue("Created habit must attach to a real pillar (p != \"0\")", created!!.p != "0")
        assertTrue("Parent pillar must exist in roots", exec.nextAppState.nodes.any { it.id == created.p && it.p == "0" })
        val beforeXp = XpAndStreakEngine.computeProgression(exec.nextAppState.ev).totalXp
        val completed = XpAndStreakEngine.toggleHabit(
            state = exec.nextAppState,
            habitId = created.id,
            todayStr = CairnTestFixtures.FIXED_TODAY,
            nowMs = nowMs + 200L
        )
        assertTrue(
            "Expected habit completion event for today",
            completed.ev.any { it.n == created.id && it.d == CairnTestFixtures.FIXED_TODAY }
        )
        assertTrue(
            "Expected XP to increase after completing habit",
            XpAndStreakEngine.computeProgression(completed.ev).totalXp > beforeXp
        )
    }

    @Test
    fun deleteRoadmapGoalCascadesRemovalOfRmRgReminder() {
        val goal = RoadmapGoal(id = "rg_42", title = "Ship Clean Release", reminderEnabled = true, sessionTime = "08:30")
        val state = CairnTestFixtures.freshState().let { base ->
            base.copy(
                roadmapGoals = listOf(goal) + base.roadmapGoals,
                rm = listOf(AlertItem(id = "rm_rg_rg_42", n = "Roadmap: Ship Clean Release", tm = "08:30", active = true)) + base.rm
            )
        }
        val after = EntityRelationEngine.deleteRoadmapGoalAndCascade(state, "rg_42", nowMs)
        assertFalse(after.roadmapGoals.any { it.id == "rg_42" })
        assertFalse(after.rm.any { it.id == "rm_rg_rg_42" })
    }

    @Test
    fun companionBridgeRoundTripsManualAiHandoffSession() {
        val base = CairnTestFixtures.freshState()
        val manual = ManualAiHandoffSessionState(draftGoal = "Finish architecture audit")
        val wrapped = CompanionStateBackupBridge.attachCompanionStores(
            state = base,
            journalStore = JournalCompanionStoreSnapshot(),
            videoProgressMap = mapOf("v1" to VideoPlaybackProgress(videoId = "v1", watchedSeconds = 45, durationSeconds = 120)),
            cloudAiSession = CloudAiHubSessionState(),
            manualAiSession = manual
        )
        assertEquals(manual, wrapped.manualAiSessionBackup)
        val extracted = CompanionStateBackupBridge.extractCompanionStores(wrapped)
        assertEquals(manual, extracted.manualAiSession)
    }

    @Test
    fun backupSafManagerFallsBackToAtomicBakTimestampWhenPrimaryMissing() {
        val saf = BackupSafManager(app)
        val t1 = nowMs - 10_000L
        assertTrue(saf.savePreImportRestorePoint("{\"v\":25,\"coins\":10}", nowMs = t1).isSuccess)
        val primary = File(app.filesDir, "restore_points/pre_import_latest.json")
        val bak = File(app.filesDir, "restore_points/pre_import_latest.json.bak")
        primary.copyTo(bak, overwrite = true)
        bak.setLastModified(t1)
        assertTrue(primary.delete())

        assertEquals(t1, saf.getPreImportRestorePointTimestamp())
    }

    @Test
    fun repositoryPersistFullStatePreservesAlarmAuditHistoryAndAlertStartDate() = runBlocking {
        val base = CairnTestFixtures.freshState()
        val alert = AlertItem(id = "al_keep", n = "Hydrate", tm = "10:00", active = true)
        val stateWithAlert = base.copy(rm = listOf(alert) + base.rm)
        repo.persistFullState(stateWithAlert, nowMs = nowMs)

        val alarmId = "rm:al_keep"
        db.sanctuaryDao().updateAlarmTriggerAudit(
            id = alarmId,
            firedAt = nowMs + 5000L,
            status = "fired",
            nextTrigger = nowMs + 86_400_000L
        )
        val beforeResync = db.sanctuaryDao().getAlarmByIdSync(alarmId)
        assertNotNull(beforeResync)

        repo.persistFullState(stateWithAlert.copy(coins = stateWithAlert.coins + 10), nowMs = nowMs + 10_000L)
        val afterResync = db.sanctuaryDao().getAlarmByIdSync(alarmId)
        assertNotNull(afterResync)
        assertEquals(nowMs + 5000L, afterResync!!.lastFiredEpochMs)
        assertEquals("fired", afterResync.lastTriggerStatus)
        assertEquals(beforeResync!!.startDate, afterResync.startDate)
    }

    @Test
    fun settingsStoreSyncClearsStalePinAndResetToDefaultsClearsAllPreferences() = runBlocking {
        val settings = repo.settingsStore
        settings.setPin(rawPin = "1357", lockApp = true, lockJournal = true, biometricEnabled = true)
        settings.setDarkMode(true)
        assertTrue(settings.getSnapshot().pinLockEnabled)

        val noPinState = CairnTestFixtures.freshState().copy(pinLockEnabled = false, pinHash = "", isDarkMode = false)
        settings.syncFromAppState(noPinState, nowMs = nowMs)
        val synced = settings.getSnapshot()
        assertFalse(synced.pinLockEnabled)
        assertEquals("", synced.pinHash)
        assertFalse(synced.lockAppLaunch)
        assertFalse(synced.lockJournal)
        assertEquals(false, synced.isDarkMode)

        settings.setPin(rawPin = "2468", lockApp = true)
        settings.resetToDefaults(noPinState)
        val reset = settings.getSnapshot()
        assertFalse(reset.pinLockEnabled)
        assertEquals("", reset.pinHash)
        assertNull(
            "Reset to defaults must clear explicit theme preference so system dark mode is honored",
            reset.isDarkMode
        )
    }

    @Test
    fun ensureInitializedPreservesValidPinFromSettingsDataStoreWhenVaultIsEmpty() = runBlocking {
        val settings = repo.settingsStore
        val hash = PinSecurity.hashPin("2468")
        settings.setPin(
            rawPin = "2468",
            lockApp = true,
            lockJournal = true,
            lockUrges = false,
            lockReviews = true,
            biometricEnabled = true,
            precomputedHash = hash
        )
        assertNull("Expected empty Room vault before ensureInitialized()", db.sanctuaryDao().getPrimaryVaultSync())

        val initialized = repo.ensureInitialized()
        assertTrue(initialized.pinLockEnabled)
        assertEquals(hash, initialized.pinHash)
        assertTrue(initialized.lockAppLaunch)
        assertTrue(initialized.lockJournal)
        assertFalse(initialized.lockUrges)
        assertEquals(true, initialized.lockReviews)
        assertEquals(true, initialized.biometricUnlockEnabled)

        val persistedPrefs = settings.getSnapshot()
        assertTrue(persistedPrefs.pinLockEnabled)
        assertEquals(hash, persistedPrefs.pinHash)
        assertTrue(persistedPrefs.lockAppLaunch)
        assertTrue(persistedPrefs.lockJournal)
        assertFalse(persistedPrefs.lockUrges)
        assertTrue(persistedPrefs.lockReviews)
        assertTrue(persistedPrefs.biometricUnlockEnabled)
    }

    @Test
    fun appLaunchPinGateAndHydrationContractsHold() {
        // Initial vault loading and fresh-install loading must block Home rendering
        assertTrue(isVaultAwaitingInitialHydration(VaultLoadState.Loading, isStateLoading = true, stateLoadError = null))
        assertTrue(isVaultAwaitingInitialHydration(VaultLoadState.Loading, isStateLoading = false, stateLoadError = null))
        assertTrue(isVaultAwaitingInitialHydration(VaultLoadState.Missing, isStateLoading = true, stateLoadError = null))
        assertFalse(isVaultAwaitingInitialHydration(VaultLoadState.Missing, isStateLoading = false, stateLoadError = null))
        assertFalse(isVaultAwaitingInitialHydration(VaultLoadState.Ready(CairnTestFixtures.freshState()), isStateLoading = true, stateLoadError = null))
        assertFalse(isVaultAwaitingInitialHydration(VaultLoadState.LockedOrCorrupt(IllegalStateException("boom")), isStateLoading = false, stateLoadError = "boom"))
        assertFalse(isVaultAwaitingInitialHydration(VaultLoadState.Loading, isStateLoading = false, stateLoadError = "boom"))

        // App-launch gate truth table
        assertTrue(shouldShowAppLaunchPinGate(pinLockEnabled = true, lockAppLaunch = true, isUnlocked = false))
        assertFalse(shouldShowAppLaunchPinGate(pinLockEnabled = true, lockAppLaunch = true, isUnlocked = true))
        assertFalse(shouldShowAppLaunchPinGate(pinLockEnabled = true, lockAppLaunch = false, isUnlocked = false))
        assertFalse(shouldShowAppLaunchPinGate(pinLockEnabled = false, lockAppLaunch = true, isUnlocked = false))
        assertFalse(shouldShowAppLaunchPinGate(pinLockEnabled = false, lockAppLaunch = false, isUnlocked = false))
    }

    @Test
    fun populatedVaultRetainsPinAndCorruptHashFailsClosed() = runBlocking {
        val hash = PinSecurity.hashPin("2468")
        repo.persistFullState(
            CairnTestFixtures.freshState().copy(
                pinLockEnabled = true,
                pinHash = hash,
                lockAppLaunch = true
            ),
            nowMs = nowMs
        )
        val loaded = repo.ensureInitialized()
        assertTrue(loaded.pinLockEnabled)
        assertTrue(loaded.lockAppLaunch)
        assertEquals(hash, loaded.pinHash)
        assertTrue(shouldShowAppLaunchPinGate(loaded.pinLockEnabled, loaded.lockAppLaunch, isUnlocked = false))
        assertTrue(PinSecurity.verifyPin("2468", loaded.pinHash))
        assertFalse(PinSecurity.verifyPin("0000", loaded.pinHash))

        // Corrupt stored hash with PIN enabled must stay locked and refuse unlock (no fail-open)
        repo.persistFullState(
            CairnTestFixtures.freshState().copy(
                pinLockEnabled = true,
                pinHash = "corrupt_not_a_hash",
                lockAppLaunch = true
            ),
            nowMs = nowMs + 1_000L
        )
        val corruptLoaded = repo.ensureInitialized()
        assertTrue(shouldShowAppLaunchPinGate(corruptLoaded.pinLockEnabled, corruptLoaded.lockAppLaunch, isUnlocked = false))
        assertFalse(PinSecurity.verifyPin("2468", corruptLoaded.pinHash))
    }

    @Test
    fun viewModelRoadmapAndTargetReminderToggleOffRemovesStaleRemindersCleanly() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(description = "VM initial hydration") {
            !vm.isStateLoading.value && vm.appState.value.nodes.isNotEmpty()
        }

        val goalOn = RoadmapGoal(
            id = "rg_tog",
            title = "Daily Practice",
            sessionTime = "09:15",
            reminderEnabled = true
        )
        vm.saveRoadmapGoal(goalOn)
        AsyncTestAwait.awaitCondition(description = "roadmap reminder created") {
            vm.appState.value.rm.any { it.id == "rm_rg_rg_tog" }
        }

        vm.saveRoadmapGoal(goalOn.copy(reminderEnabled = false))
        AsyncTestAwait.awaitCondition(description = "roadmap reminder removed when toggled off") {
            vm.appState.value.rm.none { it.id == "rm_rg_rg_tog" }
        }

        val targetOn = MeasurableTarget(
            id = "tgt_tog",
            title = "Read Pages",
            targetValue = 100.0,
            unit = "pages",
            reminderEnabled = true,
            reminderTime = "20:00"
        )
        vm.saveMeasurableTarget(targetOn)
        AsyncTestAwait.awaitCondition(description = "target reminder created") {
            vm.appState.value.rm.any { it.id == "rm_tgt_tgt_tog" }
        }

        vm.deleteMeasurableTarget("tgt_tog")
        AsyncTestAwait.awaitCondition(description = "target and reminder removed on delete") {
            vm.appState.value.measurableTargets.none { it.id == "tgt_tog" } &&
                vm.appState.value.rm.none { it.id == "rm_tgt_tgt_tog" }
        }

        // Verify deleteRoadmapGoal removes rm_rg_ even if previously active
        vm.saveRoadmapGoal(goalOn)
        AsyncTestAwait.awaitCondition(description = "roadmap reminder recreated") {
            vm.appState.value.rm.any { it.id == "rm_rg_rg_tog" }
        }
        vm.deleteRoadmapGoal("rg_tog")
        AsyncTestAwait.awaitCondition(description = "deleteRoadmapGoal cleans rm_rg_") {
            vm.appState.value.roadmapGoals.none { it.id == "rg_tog" } &&
                vm.appState.value.rm.none { it.id == "rm_rg_rg_tog" }
        }
    }

    @Test
    fun isolatedPluginAndWorkspaceStoresDeferDirectoryCreationUntilAccessed() {
        val tempRoot = kotlin.io.path.createTempDirectory("cairn-lazy-stores-").toFile()
        try {
            val catalog = PluginAppearanceAndMediaEngine.builtinAppearanceCatalog()
            assertTrue(catalog.themePacks.isNotEmpty())
            assertTrue(catalog.fontPacks.isNotEmpty())
            assertTrue(catalog.motionPacks.isNotEmpty())
            assertTrue(catalog.audioPacks.isNotEmpty())
            assertTrue(catalog.watchDials.isNotEmpty())

            val pluginStore = IsolatedPluginStore(tempRoot)
            val v2Store = PluginWorkspaceV2Store(tempRoot)
            assertFalse(
                "IsolatedPluginStore constructor must not create directories on main thread",
                File(tempRoot, "cairn_plugins_v1").exists()
            )
            assertFalse(
                "PluginWorkspaceV2Store constructor must not create directories on main thread",
                File(tempRoot, "cairn_plugins_v2").exists()
            )

            assertEquals(0, pluginStore.loadRegistrySafe().plugins.size)
            assertTrue(File(tempRoot, "cairn_plugins_v1/packages").isDirectory)
            val draft = EditorDraftDocument(
                draftId = "draft_lazy_1",
                pluginId = "org.cairn.lazycheck",
                displayName = "Lazy Check Plugin",
                description = "Verifies lazy disk initialization"
            )
            pluginStore.saveEditorDraft(draft, nowEpochMs = nowMs)
            assertEquals("draft_lazy_1", pluginStore.listEditorDrafts().firstOrNull()?.draftId)

            assertEquals(0, v2Store.loadRegistrySafe().plugins.size)
            assertTrue(File(tempRoot, "cairn_plugins_v2/packages").isDirectory)
            val v2Draft = PluginWorkspaceV2Templates.blankWorkspace(
                pluginId = "custom.lazy.v2",
                name = "Lazy V2 Draft"
            )
            v2Store.saveDraft(v2Draft)
            assertTrue(v2Store.listDrafts().any { it.pluginId == "custom.lazy.v2" })
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun viewModelHydratesLegacyCompanionPrefsAsynchronouslyAndMigratesPlaintextPrefs() {
        val journalSnap = JournalCompanionStoreSnapshot(
            activeDraft = JournalDraftSnapshot(title = "Async Draft", text = "Recovered asynchronously", mood = 4, savedAtMs = nowMs)
        )
        val videoSnap = VideoProgressStoreSnapshot(
            items = mapOf("vid_async" to VideoPlaybackProgress(videoId = "vid_async", watchedSeconds = 90, durationSeconds = 180))
        )
        val cloudSnap = CloudAiHubSessionState(draftPrompt = "Preserve cloud draft asynchronously")

        val legacyPrefs = app.getSharedPreferences(CompanionStorageContract.PREFS_NAME, Context.MODE_PRIVATE)
        legacyPrefs.edit()
            .putString(CompanionStorageContract.KEY_JOURNAL_HUB, JournalHubEngine.serializeStoreSnapshot(journalSnap))
            .putString(CompanionStorageContract.KEY_VIDEO_PROGRESS, LibraryResourceEngine.serializeVideoProgressStore(videoSnap))
            .putString(
                CompanionStorageContract.KEY_CLOUD_AI_HUB,
                CloudAiHubEngine.hubJson.encodeToString(CloudAiHubSessionState.serializer(), cloudSnap)
            )
            .commit()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(description = "VM hydrates companion stores asynchronously") {
            !vm.isStateLoading.value &&
                vm.journalDraft.value?.title == "Async Draft" &&
                vm.videoProgressMap.value["vid_async"]?.watchedSeconds == 90 &&
                vm.cloudAiSession.value.draftPrompt == "Preserve cloud draft asynchronously"
        }

        assertFalse(legacyPrefs.contains(CompanionStorageContract.KEY_JOURNAL_HUB))
        assertFalse(legacyPrefs.contains(CompanionStorageContract.KEY_VIDEO_PROGRESS))
        assertFalse(legacyPrefs.contains(CompanionStorageContract.KEY_CLOUD_AI_HUB))
    }

    @Test
    fun markUnlockedSetsUnlockedAndClearsOutstandingLockoutCounters() = runBlocking {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(description = "VM initial load before unlock") {
            !vm.isStateLoading.value
        }

        vm.markUnlocked()
        assertTrue(vm.isUnlocked.value)

        vm.repository.settingsStore.recordPinFailure(nowMs = nowMs)
        AsyncTestAwait.awaitCondition(description = "failed PIN attempt reflected in prefs") {
            vm.prefs.value.pinFailedAttempts > 0
        }
        vm.lockSession()
        assertFalse(vm.isUnlocked.value)

        vm.markUnlocked()
        assertTrue(vm.isUnlocked.value)
        AsyncTestAwait.awaitCondition(description = "markUnlocked clears outstanding failed attempts") {
            vm.prefs.value.pinFailedAttempts == 0 && vm.prefs.value.pinLockedUntilEpochMs == 0L
        }
    }

    @Test
    fun pinUnlockRelockAndRetryLifecyclePreservesHashAndClearsAttempts() = runBlocking {
        val hash = PinSecurity.hashPin("2468")
        repo.persistFullState(
            CairnTestFixtures.freshState().copy(
                pinLockEnabled = true,
                pinHash = hash,
                lockAppLaunch = true
            ),
            nowMs = nowMs
        )
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(description = "VM hydrates populated PIN vault") {
            !vm.isStateLoading.value && vm.appState.value.pinHash == hash
        }
        assertFalse(vm.isUnlocked.value)

        // Wrong PIN fails and increments attempt counter
        assertFalse(vm.verifyPinWithRateLimit("0000"))
        AsyncTestAwait.awaitCondition(description = "wrong PIN records attempt") {
            vm.prefs.value.pinFailedAttempts == 1
        }

        // Valid PIN succeeds, resets counter, and unlocks
        assertTrue(vm.verifyPinWithRateLimit("2468"))
        vm.markUnlocked()
        assertTrue(vm.isUnlocked.value)
        AsyncTestAwait.awaitCondition(description = "first unlock clears attempts") {
            vm.prefs.value.pinFailedAttempts == 0 && vm.prefs.value.pinLockedUntilEpochMs == 0L
        }

        // Explicit lock keeps canonical hash and re-locks session
        vm.lockSession()
        assertFalse(vm.isUnlocked.value)
        assertEquals(hash, vm.appState.value.pinHash)

        // Post-relock unlock succeeds cleanly without stale lockout or hash corruption
        assertTrue(vm.verifyPinWithRateLimit("2468"))
        vm.markUnlocked()
        assertTrue(vm.isUnlocked.value)
        assertEquals(hash, vm.appState.value.pinHash)
    }

    @Test
    fun lockSessionClosesGlobalSearchOverlayAndClearsSavedFlag() = runBlocking {
        val savedState = SavedStateHandle()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, savedState))
        AsyncTestAwait.awaitCondition(description = "VM initial load before search lock test") {
            !vm.isStateLoading.value
        }

        vm.markUnlocked()
        vm.openGlobalSearch()
        assertTrue(vm.showGlobalSearch.value)
        assertEquals(true, savedState.get<Boolean>("showGlobalSearch"))

        vm.lockSession()
        assertFalse(vm.isUnlocked.value)
        assertFalse(vm.showGlobalSearch.value)
        assertEquals(false, savedState.get<Boolean>("showGlobalSearch"))
    }

    @Test
    fun deviceProtectedAlarmStoreContextConstructorDefersDiskAccessUntilAccessed() {
        val deLookupCount = AtomicInteger(0)
        val countingContext = object : ContextWrapper(app) {
            override fun getApplicationContext(): Context = this

            override fun createDeviceProtectedStorageContext(): Context {
                deLookupCount.incrementAndGet()
                return app.createDeviceProtectedStorageContext()
            }
        }

        val store = DeviceProtectedAlarmStore(countingContext)
        assertEquals(0, deLookupCount.get())

        val snapshotResult = store.loadSnapshotResult()
        assertTrue(snapshotResult is DirectBootLoadResult.Missing)
        assertEquals(1, deLookupCount.get())

        store.loadSnapshotResult()
        assertEquals(1, deLookupCount.get())
    }

    @Test
    fun sanctuaryRepositoryVaultLoadFlowDispatchesOffCallerThreadAndRunsSingleDecode() = runBlocking {
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "test-io-worker")
        }
        val workerDispatcher = executor.asCoroutineDispatcher()
        try {
            val decryptThreads = CopyOnWriteArrayList<String>()
            val decryptCount = AtomicInteger(0)
            val trackingCipher = object : JournalTextCipher {
                override fun encrypt(plainText: String): String = plainText

                override fun decrypt(storedText: String): String {
                    decryptCount.incrementAndGet()
                    decryptThreads.add(Thread.currentThread().name)
                    return storedText
                }
            }
            val customRepo = SanctuaryRepository(
                context = app,
                atRestCipher = trackingCipher,
                customDb = db,
                ioDispatcher = workerDispatcher
            )
            val seed = CairnTestFixtures.freshState()
            customRepo.persistFullState(seed, nowMs = nowMs)

            val loaded = customRepo.vaultLoadStateFlow.first { it is VaultLoadState.Ready }
            assertTrue(loaded is VaultLoadState.Ready)
            assertEquals(1, decryptCount.get())
            assertTrue(
                "Expected decrypt to run on ioDispatcher thread, observed: $decryptThreads",
                decryptThreads.any { it.startsWith("test-io-worker") }
            )
        } finally {
            workerDispatcher.close()
        }
    }
}
