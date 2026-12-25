package com.selfcarehero.nativeapp

import android.app.Application
import android.content.Intent
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.alarms.BootReceiver
import com.selfcarehero.nativeapp.domain.CompanionStorageContract
import com.selfcarehero.nativeapp.domain.JournalCompanionStoreSnapshot
import com.selfcarehero.nativeapp.domain.JournalDraftSnapshot
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LibraryResourceEngine
import com.selfcarehero.nativeapp.domain.VideoPlaybackProgress
import com.selfcarehero.nativeapp.domain.VideoProgressStoreSnapshot
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Store
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Runtime
import com.selfcarehero.nativeapp.plugins.PluginWorkspaceV2Templates
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import com.selfcarehero.nativeapp.ui.updateAgentVault
import com.selfcarehero.nativeapp.ui.updateCloudDraftPrompt
import com.selfcarehero.nativeapp.ui.updateManualAiGoalDraft
import kotlinx.coroutines.runBlocking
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

/**
 * Targeted regression suite for Phase 3.1 error-handling and collection-safety fixes:
 * - Checked JSON decoding for Journal & Video Progress companion stores.
 * - Corrupt-JSON companion store overwrite protection across all 5 encrypted stores.
 * - Safe fallback / validation when PluginWorkspaceV2Package has empty screens.
 * - Sanitized error logging and resilient BootReceiver handling.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ErrorHandlingHardeningTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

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

    @Test
    fun checkedCompanionDecodersFailOnMalformedJsonWhilePreservingValidAndBlankPayloads() {
        assertTrue(JournalHubEngine.decodeStoreSnapshotResult(null).isSuccess)
        assertTrue(JournalHubEngine.decodeStoreSnapshotResult("   ").isSuccess)

        val validJournal = JournalCompanionStoreSnapshot(
            activeDraft = JournalDraftSnapshot(title = "Morning Reset", text = "Steady breath")
        )
        val encodedJournal = JournalHubEngine.serializeStoreSnapshot(validJournal)
        val decodedJournal = JournalHubEngine.decodeStoreSnapshotResult(encodedJournal)
        assertTrue(decodedJournal.isSuccess)
        assertEquals("Morning Reset", decodedJournal.getOrThrow().activeDraft?.title)

        val malformedJournal = JournalHubEngine.decodeStoreSnapshotResult("{corrupt-journal-json")
        assertTrue("Malformed JSON must surface Result.failure", malformedJournal.isFailure)

        assertTrue(LibraryResourceEngine.decodeVideoProgressStoreResult(null).isSuccess)
        val validVideo = VideoProgressStoreSnapshot(
            items = mapOf(
                "vid_1" to VideoPlaybackProgress(
                    videoId = "vid_1",
                    watchedSeconds = 120,
                    durationSeconds = 300,
                    completed = false,
                    updatedAtMs = CairnTestFixtures.FIXED_EPOCH_MS
                )
            )
        )
        val encodedVideo = LibraryResourceEngine.serializeVideoProgressStore(validVideo)
        val decodedVideo = LibraryResourceEngine.decodeVideoProgressStoreResult(encodedVideo)
        assertTrue(decodedVideo.isSuccess)
        assertEquals(120, decodedVideo.getOrThrow().items["vid_1"]?.watchedSeconds)

        val malformedVideo = LibraryResourceEngine.decodeVideoProgressStoreResult("not-json-at-all")
        assertTrue("Malformed video progress JSON must surface Result.failure", malformedVideo.isFailure)
    }

    @Test
    fun corruptJsonInAnyEncryptedCompanionStoreBlocksOverwriteAcrossStartupHydration() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(timeoutMs = 20_000L, description = "seed ViewModel ready") {
            !seedVm.isStateLoading.value
        }

        val corruptPayload = "{corrupt_decrypted_json_that_must_not_be_overwritten"
        val allStoreKeys = CompanionStorageContract.ALL_COMPANION_KEYS + "cairn_ai_agent_vault_json"
        runBlocking {
            allStoreKeys.forEach { key ->
                seedVm.repository.saveEncryptedCompanionStore(key, corruptPayload)
            }
        }
        val storedBeforeRestart = runBlocking {
            allStoreKeys.associateWith { key ->
                seedVm.repository.dao.getCompanionStoreSync(key)?.payloadJson
            }
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(
            timeoutMs = 20_000L,
            description = "all 5 unreadable companion stores blocked on startup"
        ) {
            !vm.isStateLoading.value &&
                allStoreKeys.all { it in vm.companionStoreDecryptBlockedKeys }
        }

        // Attempt mutations against each protected companion store; none may overwrite raw SQLite rows.
        vm.persistJournalStore(JournalCompanionStoreSnapshot(activeDraft = JournalDraftSnapshot(title = "Overwrite")))
        vm.persistVideoProgressMap(
            mapOf("vid_x" to VideoPlaybackProgress(videoId = "vid_x", watchedSeconds = 50, durationSeconds = 100))
        )
        vm.updateCloudDraftPrompt("Attempted overwrite prompt")
        vm.updateManualAiGoalDraft("Attempted manual overwrite")
        vm.updateAgentVault { it.copy(selectedModelId = "attempted-overwrite-model") }

        AsyncTestAwait.awaitCondition(description = "blocked protection toast/banner remain active") {
            vm.agentErrorBanner.value != null &&
                vm.toastMessage.value?.contains("protected", ignoreCase = true) == true
        }

        runBlocking {
            allStoreKeys.forEach { key ->
                assertEquals(
                    "Protected companion store '$key' must preserve raw Room payload",
                    storedBeforeRestart[key],
                    vm.repository.dao.getCompanionStoreSync(key)?.payloadJson
                )
            }
        }
    }

    @Test
    fun pluginWorkspaceV2EmptyScreensAreHandledWithoutNoSuchElementException() {
        val store = PluginWorkspaceV2Store(app.filesDir)
        val template = PluginWorkspaceV2Templates.connectedStudyWorkspace()
        val emptyScreensPkg = template.copy(screens = emptyList())

        val initial = PluginWorkspaceV2Runtime.createInitialState(emptyScreensPkg)
        assertEquals("dashboard", initial.activeScreenId)

        val installResult = store.installOrUpdate(
            pkg = emptyScreensPkg,
            approvedCapabilities = emptyScreensPkg.requestedCapabilities
        )
        assertFalse("Empty screens package should fail validation cleanly, never crash with NoSuchElementException", installResult.isSuccess)
        assertNotNull(installResult.exceptionOrNull())
    }

    @Test
    fun viewModelSanitizedWarningAndBootReceiverHandleErrorsWithoutThrowing() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(description = "ViewModel ready") {
            !vm.isStateLoading.value
        }

        // Must never throw even with exception message containing sensitive-looking text
        vm.logSanitizedWarning("unit_probe_op", IllegalStateException("secret=AIzaSyFAKE1234567890"))

        val receiver = BootReceiver()
        val bootResult = runCatching {
            receiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        }
        assertTrue("BootReceiver must complete cleanly even on fresh DB", bootResult.isSuccess)
    }
}
