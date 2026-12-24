package com.selfcarehero.nativeapp

import android.app.Application
import android.os.Bundle
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootLoadResult
import com.selfcarehero.nativeapp.alarms.DirectBootRecoverySource
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.StateVaultEntity
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets

/**
 * Behavioral persistence, process-death recovery, partial-write rollback, cipher failure blocking,
 * and concurrent mutation serialization tests (zero Thread.sleep).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersistenceAndProcessDeathRecoveryRobolectricTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @After
    fun tearDown() {
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    private fun awaitLoaded(vm: SanctuaryViewModel) {
        AsyncTestAwait.awaitCondition(description = "ViewModel ready") {
            !vm.isStateLoading.value
        }
    }

    @Test
    fun userMutationsAndSavedStateHandleSurviveDatabaseCloseAndProcessDeathRestart() {
        val originalHandle = SavedStateHandle()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, originalHandle))
        awaitLoaded(vm)

        vm.selectGrowthHub(GrowthHub.LIFE_ATLAS)
        vm.selectLabTab("skills")
        vm.selectBecomingPathway("deep_focus")
        vm.selectRemindersSubTab("multiday")
        vm.toggleDarkMode()
        vm.submitQuickAdd(
            kind = "timeblock",
            title = "Survives Process Kill",
            categoryOrPillar = "deep-work",
            durationMinutes = 50,
            startTime = "09:30",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        vm.submitQuickAdd(
            kind = "journal",
            title = "Quiet evening note retained across DB reopen",
            categoryOrPillar = "clarity",
            durationMinutes = 0,
            startTime = "",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )

        AsyncTestAwait.awaitCondition(description = "Room & DataStore contain mutated entities before kill") {
            val persisted = runBlocking { vm.repository.getCurrentAppStateSync() }
            val prefSnap = runBlocking { vm.repository.settingsStore.getSnapshot() }
            persisted.connectedTimeBlocks.orEmpty().any { it.title == "Survives Process Kill" } &&
                persisted.jr.any { it.t.contains("Quiet evening note retained") } &&
                prefSnap.isDarkMode == persisted.isDarkMode
        }

        val expectedDarkMode = vm.appState.value.isDarkMode

        // Simulate OS process death: clear VM store, close singleton Room DB, parcel & restore SavedStateHandle keys
        val savedBundle = Bundle().apply {
            putString("growthHub", originalHandle.get<String>("growthHub"))
            putString("labTab", originalHandle.get<String>("labTab"))
            putString("becomingPathwayId", originalHandle.get<String>("becomingPathwayId"))
            putString("remindersSubTab", originalHandle.get<String>("remindersSubTab"))
        }
        val restoredHandle = SavedStateHandle(
            savedBundle.keySet().associateWith { key -> savedBundle.get(key) }
        )
        CairnTestFixtures.clearTrackedViewModels()
        AppDatabase.resetInstanceForTesting()

        val recreated = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, restoredHandle))
        awaitLoaded(recreated)

        assertEquals(GrowthHub.LIFE_ATLAS, recreated.selectedGrowthHub.value)
        assertEquals("skills", recreated.selectedLabTab.value)
        assertEquals("deep_focus", recreated.selectedBecomingPathwayId.value)
        assertEquals("multiday", recreated.selectedRemindersSubTab.value)
        assertEquals(expectedDarkMode, recreated.appState.value.isDarkMode)
        assertTrue(recreated.appState.value.connectedTimeBlocks.orEmpty().any { it.title == "Survives Process Kill" })
        assertTrue(recreated.appState.value.jr.any { it.t.contains("Quiet evening note retained") })
        val reopenedMirroredBlocks = runBlocking { recreated.repository.dao.getTimeBlocksSync() }
        assertTrue(reopenedMirroredBlocks.any { it.title == "Survives Process Kill" })
    }

    @Test
    fun interruptedRestorePointCommitAndCorruptDirectBootPrimaryRecoverCleanly() {
        val safManager = BackupSafManager(app)
        val healthyJson = SanctuaryJson.encodeToString(
            BackupEngine.createExportPayload(CairnTestFixtures.freshState().copy(coins = 888), nowMs = 1_000L)
        )
        val candidateReplacementJson = SanctuaryJson.encodeToString(
            BackupEngine.createExportPayload(CairnTestFixtures.freshState().copy(coins = 999), nowMs = 2_000L)
        )

        assertTrue(safManager.savePreImportRestorePoint(healthyJson, nowMs = 1_000L).isSuccess)
        val interrupted = safManager.savePreImportRestorePointInternal(
            rawExportJson = candidateReplacementJson,
            nowMs = 2_000L,
            targetCommit = { _, _ -> throw IOException("Simulated power loss during commit") }
        )
        assertTrue("Interrupted commit must fail cleanly", interrupted.isFailure)
        assertEquals(healthyJson, safManager.readPreImportRestorePoint().getOrThrow())
        val leftoverTemps = File(app.filesDir, "restore_points")
            .listFiles { f -> f.name.startsWith(".pre_import_candidate_") }
            .orEmpty()
        assertTrue("Temporary candidate files must be cleaned up on failure", leftoverTemps.isEmpty())

        // Verify DeviceProtectedAlarmStore recovers valid snapshot from .bak when primary JSON is truncated
        val scratchDir = File(app.filesDir, "direct_boot_rollback_test").apply {
            deleteRecursively()
            mkdirs()
        }
        try {
            val storeFile = File(scratchDir, "direct_boot.json")
            val eventsFile = File(scratchDir, "direct_boot_events.json")
            val store = DeviceProtectedAlarmStore(storeFile = storeFile, eventsFile = eventsFile)
            val futureTrigger = CairnTestFixtures.FIXED_EPOCH_MS + 120_000L
            store.savePlan(
                listOf(
                    ScheduledAlarmInstance(
                        uniqueKey = "rb_alarm_1",
                        sourceId = "rb_1",
                        sourceType = "alert_item",
                        requestCode = 77,
                        title = "Atomic Recoverable Alarm",
                        message = "Steady cue",
                        triggerAtEpochMs = futureTrigger,
                        deliveryMode = "normal"
                    )
                ),
                nowMs = CairnTestFixtures.FIXED_EPOCH_MS
            )
            storeFile.copyTo(File(scratchDir, "${storeFile.name}.bak"), overwrite = true)
            storeFile.writeText("{\"truncated_json\": ", StandardCharsets.UTF_8)

            val loaded = store.loadSnapshotResult()
            assertTrue("Expected recovery from .bak, got $loaded", loaded is DirectBootLoadResult.Loaded)
            val recovered = loaded as DirectBootLoadResult.Loaded
            assertTrue(recovered.recoveredFromBackup)
            assertEquals(DirectBootRecoverySource.BACKUP_FILE, recovered.recoverySource)
            assertEquals(listOf("rb_alarm_1"), recovered.value.instances.map { it.uniqueKey })
            assertTrue(File(scratchDir, "${storeFile.name}.corrupt").exists())
        } finally {
            scratchDir.deleteRecursively()
        }
    }

    @Test
    fun corruptVaultBlocksMutationsAndSurfacesRecoveryUiWithoutSilentWipe() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(seedVm)
        val corruptRaw = "enc_v1:TAMPERED_AUTH_TAG_###"
        runBlocking {
            seedVm.repository.dao.upsertVault(
                StateVaultEntity("primary", 25, CairnTestFixtures.FIXED_EPOCH_MS, corruptRaw)
            )
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        AsyncTestAwait.awaitCondition(description = "corrupt vault surfaces LockedOrCorrupt and stateLoadError") {
            vm.vaultLoadState.value is VaultLoadState.LockedOrCorrupt &&
                !vm.stateLoadError.value.isNullOrBlank()
        }

        val blockedResult = runBlocking {
            vm.updateStateLocked(toast = "Should block") { it.copy(coins = 4242) }
        }
        assertEquals(null, blockedResult)
        assertEquals(corruptRaw, runBlocking { vm.repository.dao.getPrimaryVaultSync()?.fullStateJson })

        composeTestRule.setContent {
            SanctuaryAppRoot(viewModel = vm)
        }
        composeTestRule.waitUntilAtLeastOneExists(hasText("Encrypted Vault Attention Needed"), timeoutMillis = 6_000L)
        composeTestRule.onNodeWithText("Open Backups").assertIsDisplayed()
        composeTestRule.onNodeWithText("Retry Restore").assertIsDisplayed()
        assertFalse(vm.stateLoadError.value.isNullOrBlank())
    }

    @Test
    fun rapidConcurrentStateMutationsSerializeWithoutLostUpdates() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)
        val baseCoins = vm.appState.value.coins
        val mutationCount = 12

        runBlocking {
            val jobs = (1..mutationCount).map { idx ->
                async(Dispatchers.IO) {
                    val committed = vm.updateStateLocked { current ->
                        val markerTag = com.selfcarehero.nativeapp.domain.SharedTag(
                            id = "conc_tag_$idx",
                            name = "Concurrent_$idx",
                            color = "#C87050",
                            scope = "universal",
                            createdAt = CairnTestFixtures.FIXED_EPOCH_MS + idx
                        )
                        current.copy(
                            coins = current.coins + 1,
                            sharedTags = current.sharedTags + markerTag
                        )
                    }
                    assertNotNull("Mutation #$idx must commit cleanly", committed)
                }
            }
            jobs.awaitAll()
        }

        val immediateDbState = runBlocking { vm.repository.getCurrentAppStateSync() }
        assertEquals(baseCoins + mutationCount, immediateDbState.coins)
        val immediateTagIds = immediateDbState.sharedTags.map { it.id }.toSet()
        (1..mutationCount).forEach { idx ->
            assertTrue("Missing Room-persisted concurrent tag #$idx", "conc_tag_$idx" in immediateTagIds)
        }

        AsyncTestAwait.awaitCondition(description = "vm.appState emits final concurrent commit") {
            val state = vm.appState.value
            state.coins == baseCoins + mutationCount &&
                (1..mutationCount).all { idx -> state.sharedTags.any { it.id == "conc_tag_$idx" } }
        }
        assertEquals(baseCoins + mutationCount, vm.appState.value.coins)
        val actualTagIds = vm.appState.value.sharedTags.map { it.id }.toSet()
        (1..mutationCount).forEach { idx ->
            assertTrue("Missing concurrent tag #$idx", "conc_tag_$idx" in actualTagIds)
        }

        // Re-open DB cleanly to prove every concurrent commit landed on disk
        CairnTestFixtures.clearTrackedViewModels()
        AppDatabase.resetInstanceForTesting()
        val reopened = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(reopened)
        assertEquals(baseCoins + mutationCount, reopened.appState.value.coins)
        val reopenedTags = reopened.appState.value.sharedTags.map { it.id }.toSet()
        (1..mutationCount).forEach { idx ->
            assertTrue("Missing persisted concurrent tag #$idx after DB reopen", "conc_tag_$idx" in reopenedTags)
        }
    }
}
