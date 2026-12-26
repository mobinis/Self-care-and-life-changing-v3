package com.selfcarehero.nativeapp

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SanctuaryViewModelCoreAndPersistenceTest {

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

    private fun awaitLoaded(vm: SanctuaryViewModel) {
        AsyncTestAwait.awaitCondition(description = "ViewModel finishes initial Room hydration") {
            !vm.isStateLoading.value && vm.appState.value.nodes.isNotEmpty()
        }
    }

    @Test
    fun startupHydrationLoadsSeedStateAndSavedStateHandleTracksGrowthHub() {
        val handle = SavedStateHandle()
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle))
        awaitLoaded(vm)

        assertFalse(vm.isStateLoading.value)
        assertTrue(vm.appState.value.connectedDomains.orEmpty().isNotEmpty())
        assertEquals(GrowthHub.DOMAINS, vm.selectedGrowthHub.value)

        vm.selectGrowthHub(GrowthHub.VIRTUES)
        assertEquals(GrowthHub.VIRTUES, vm.selectedGrowthHub.value)
        assertEquals(GrowthHub.VIRTUES.id, handle.get<String>("growthHub"))

        CairnTestFixtures.clearTrackedViewModels()
        val recreated = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, handle))
        awaitLoaded(recreated)
        assertEquals(GrowthHub.VIRTUES, recreated.selectedGrowthHub.value)
    }

    @Test
    fun quickAddEntitiesAndHabitCompletionPersistAcrossViewModelRestart() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)

        val initialXp = XpAndStreakEngine.computeProgression(vm.appState.value.ev).totalXp
        val targetHabit = vm.appState.value.nodes.first { it.p != "0" && !it.id.isBlank() }

        vm.submitQuickAdd(
            kind = "task",
            title = "Write integration test suite",
            categoryOrPillar = "learn",
            durationMinutes = 35,
            startTime = "10:00",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        vm.submitQuickAdd(
            kind = "timeblock",
            title = "Deep Focus Sprint",
            categoryOrPillar = "deep-work",
            durationMinutes = 45,
            startTime = "11:00",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        vm.submitQuickAdd(
            kind = "goal",
            title = "Complete Q4 Architecture Goal",
            categoryOrPillar = "learn",
            durationMinutes = 0,
            startTime = "",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        vm.submitQuickAdd(
            kind = "learning",
            title = "Memory Consolidation Notes",
            categoryOrPillar = "learn",
            durationMinutes = 0,
            startTime = "",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        vm.submitQuickAdd(
            kind = "journal",
            title = "Calm steady reflection after deep work",
            categoryOrPillar = "clarity",
            durationMinutes = 0,
            startTime = "",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        vm.submitQuickAdd(
            kind = "reminder",
            title = "Evening Hydrate Check",
            categoryOrPillar = "health",
            durationMinutes = 0,
            startTime = "19:30",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        vm.toggleHabit(targetHabit.id, customXp = 20)

        AsyncTestAwait.awaitCondition(description = "quick add + habit updates committed to AppState") {
            val s = vm.appState.value
            s.connectedTasks.orEmpty().any { it.title == "Write integration test suite" } &&
                s.connectedTimeBlocks.orEmpty().any { it.title == "Deep Focus Sprint" } &&
                s.connectedGoals.orEmpty().any { it.title == "Complete Q4 Architecture Goal" } &&
                s.learnedItems.orEmpty().any { it.title == "Memory Consolidation Notes" } &&
                s.jr.any { it.t.contains("Calm steady reflection") } &&
                s.rm.any { it.n == "Evening Hydrate Check" } &&
                XpAndStreakEngine.computeProgression(s.ev).totalXp > initialXp
        }

        // Wait briefly for IO persistence into Room state_vault before instantiating fresh VM
        AsyncTestAwait.awaitCondition(description = "Room state_vault reflects persisted entities") {
            val persisted = runBlocking { vm.repository.getCurrentAppStateSync() }
            persisted.connectedTasks.orEmpty().any { it.title == "Write integration test suite" } &&
                persisted.connectedTimeBlocks.orEmpty().any { it.title == "Deep Focus Sprint" } &&
                persisted.connectedGoals.orEmpty().any { it.title == "Complete Q4 Architecture Goal" } &&
                persisted.learnedItems.orEmpty().any { it.title == "Memory Consolidation Notes" } &&
                persisted.jr.any { it.t.contains("Calm steady reflection") } &&
                persisted.rm.any { it.n == "Evening Hydrate Check" } &&
                XpAndStreakEngine.computeProgression(persisted.ev).totalXp > initialXp
        }

        CairnTestFixtures.clearTrackedViewModels()
        val restartedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(restartedVm)
        val restored = restartedVm.appState.value
        assertTrue(restored.connectedTasks.orEmpty().any { it.title == "Write integration test suite" })
        assertTrue(restored.connectedTimeBlocks.orEmpty().any { it.title == "Deep Focus Sprint" })
        assertTrue(restored.connectedGoals.orEmpty().any { it.title == "Complete Q4 Architecture Goal" })
        assertTrue(restored.learnedItems.orEmpty().any { it.title == "Memory Consolidation Notes" })
        assertTrue(restored.jr.any { it.t.contains("Calm steady reflection") })
        assertTrue(restored.rm.any { it.n == "Evening Hydrate Check" })
        assertTrue(XpAndStreakEngine.computeProgression(restored.ev).totalXp > initialXp)
    }

    @Test
    fun globalCaptureInboxPersistsAcrossRestartAndConversionWritesCanonicalTask() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)

        val captureText = "Prepare a calmer Sunday reset"
        vm.submitQuickAdd(
            kind = "inbox",
            title = captureText,
            categoryOrPillar = "idea",
            durationMinutes = 0,
            startTime = "",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        AsyncTestAwait.awaitCondition(description = "global capture saved to durable Inbox") {
            vm.appState.value.captureInbox.orEmpty().any {
                it.text == captureText && it.kindHint == "idea" && it.status == "inbox"
            }
        }
        val captureId = vm.appState.value.captureInbox.orEmpty().first { it.text == captureText }.id

        vm.convertCaptureToTask(captureId)
        AsyncTestAwait.awaitCondition(description = "capture converted into canonical task") {
            val s = vm.appState.value
            s.connectedTasks.orEmpty().any { it.title == captureText } &&
                s.captureInbox.orEmpty().firstOrNull { it.id == captureId }?.status == "converted"
        }
        AsyncTestAwait.awaitCondition(description = "Room state_vault persists converted capture and task") {
            val persisted = runBlocking { vm.repository.getCurrentAppStateSync() }
            persisted.connectedTasks.orEmpty().any { it.title == captureText } &&
                persisted.captureInbox.orEmpty().firstOrNull { it.id == captureId }?.status == "converted"
        }

        CairnTestFixtures.clearTrackedViewModels()
        val restarted = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(restarted)
        val restored = restarted.appState.value
        assertTrue(restored.connectedTasks.orEmpty().any { it.title == captureText })
        assertEquals("converted", restored.captureInbox.orEmpty().firstOrNull { it.id == captureId }?.status)
        assertEquals(captureText, restored.captureInbox.orEmpty().firstOrNull { it.id == captureId }?.text)

        val secondCapture = "Book a quiet coffee with Sam"
        restarted.submitCapture(secondCapture, "note")
        AsyncTestAwait.awaitCondition(description = "second capture persisted") {
            restarted.appState.value.captureInbox.orEmpty().any { it.text == secondCapture }
        }
        val secondId = restarted.appState.value.captureInbox.orEmpty().first { it.text == secondCapture }.id
        restarted.trashCapture(secondId)
        AsyncTestAwait.awaitCondition(description = "trash moves capture to Trash") {
            restarted.appState.value.captureInbox.orEmpty().firstOrNull { it.id == secondId }?.status == "trashed"
        }
        restarted.restoreCapture(secondId)
        AsyncTestAwait.awaitCondition(description = "restore returns capture to Inbox") {
            restarted.appState.value.captureInbox.orEmpty().firstOrNull { it.id == secondId }?.status == "inbox"
        }
    }

    @Test
    fun pinConfigurationRateLimitingAndFactoryResetClearSensitiveState() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)

        vm.savePinConfiguration(
            rawPin = "4829",
            lockAppLaunch = true,
            lockJournal = true,
            lockUrges = false,
            lockReviews = true,
            biometricEnabled = false
        )
        AsyncTestAwait.awaitCondition(description = "PIN configuration hash saved") {
            vm.appState.value.pinLockEnabled && vm.appState.value.pinHash.isNotBlank()
        }

        val wrongOk = runBlocking { vm.verifyPinWithRateLimit("0000") }
        assertFalse(wrongOk)
        AsyncTestAwait.awaitCondition(description = "failed PIN attempt recorded") {
            vm.prefs.value.pinFailedAttempts >= 1
        }

        val rightOk = runBlocking { vm.verifyPinWithRateLimit("4829") }
        assertTrue(rightOk)
        vm.markUnlocked()
        assertTrue(vm.isUnlocked.value)
        AsyncTestAwait.awaitCondition(description = "failed PIN counter cleared after valid PIN") {
            vm.prefs.value.pinFailedAttempts == 0
        }

        vm.performFactoryReset()
        AsyncTestAwait.awaitCondition(description = "factory reset clears PIN and restores clean seed state") {
            !vm.appState.value.pinLockEnabled &&
                vm.appState.value.pinHash.isEmpty() &&
                !vm.isUnlocked.value
        }
    }

    @Test
    fun corruptBackupJsonIsRejectedAndEncryptedSyncTokenRoundTripsSafely() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitLoaded(vm)

        vm.previewPastedBackupJson("{not valid json")
        val invalidPreview = vm.pendingImportPreview.value
        assertNotNull(invalidPreview)
        assertFalse(invalidPreview!!.valid)

        vm.submitQuickAdd(
            kind = "goal",
            title = "RoundTrip Backup Goal",
            categoryOrPillar = "learn",
            durationMinutes = 0,
            startTime = "",
            dateStr = CairnTestFixtures.FIXED_TODAY
        )
        AsyncTestAwait.awaitCondition(description = "goal added before backup") {
            vm.appState.value.connectedGoals.orEmpty().any { it.title == "RoundTrip Backup Goal" }
        }

        vm.generateEncryptedSyncToken("StrongPass#2026")
        val token = AsyncTestAwait.awaitValue(description = "encrypted sync token generated") {
            vm.encryptedSyncToken.value.takeIf { it.isNotBlank() }
        }

        vm.performFactoryReset()
        AsyncTestAwait.awaitCondition(description = "reset removes pre-backup goal") {
            vm.appState.value.connectedGoals.orEmpty().none { it.title == "RoundTrip Backup Goal" }
        }

        vm.restoreFromEncryptedSyncToken(token, "WrongPass#1")
        AsyncTestAwait.awaitCondition(description = "wrong passphrase surfaces decrypt error toast") {
            vm.toastMessage.value?.contains("Decrypt failed", ignoreCase = true) == true
        }

        vm.restoreFromEncryptedSyncToken(token, "StrongPass#2026")
        AsyncTestAwait.awaitCondition(description = "valid passphrase restores goal from encrypted sync token") {
            vm.appState.value.connectedGoals.orEmpty().any { it.title == "RoundTrip Backup Goal" }
        }
    }
}
