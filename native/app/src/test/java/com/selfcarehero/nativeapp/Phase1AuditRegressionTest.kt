package com.selfcarehero.nativeapp

import android.app.Application
import android.os.PowerManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.alarms.BootReceiver
import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootLoadResult
import com.selfcarehero.nativeapp.alarms.DirectBootPersistenceException
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Fault-injection and contract regression tests for Phase 1 audit repairs:
 * - B-001: Failed Direct Boot writes never report success and preserve previous snapshot.
 * - B-002 / B-006: Missing vs Corrupt vs Unreadable outcomes, .bak recovery, quarantine, and non-destructive mutations.
 * - B-003: BroadcastReceiver cleanup guarantees PendingResult.finish() even if PowerManager or WakeLock fails.
 * - B-004: SanctuaryRepository.vaultLoadStateFlow distinguishes Missing, Ready, and LockedOrCorrupt.
 * - TB-001: TimeBlockingAlmanacEngine sorts blocks chronologically by parsed minutes.
 *
 * NOTE: Written against the project's Robolectric/Room/JUnit 4 stack; NOT executed locally (no JDK/SDK in container).
 * Run in Android CI or local JDK 17 environment via:
 *   cd native && ./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.Phase1AuditRegressionTest" --no-daemon
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase1AuditRegressionTest {

    private lateinit var app: Application
    private lateinit var tempDir: File
    private val nowMs = CairnTestFixtures.FIXED_EPOCH_MS

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("cairn_p1_audit_test").toFile()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    private fun sampleAlarm(key: String = "mda:a1", offsetMs: Long = 60_000L) = ScheduledAlarmInstance(
        uniqueKey = key,
        sourceId = key,
        sourceType = "multi_day_alarm",
        requestCode = key.hashCode() and 0x7FFF,
        title = "Focus Check",
        message = "Private message",
        triggerAtEpochMs = nowMs + offsetMs,
        deliveryMode = "hard"
    )

    @Test
    fun b001_failedDirectBootWriteNeverReportsSuccessAndPreservesPriorSnapshot() {
        val storeFile = File(tempDir, "snapshot.json")
        val eventsFile = File(tempDir, "events.json")
        val healthyStore = DeviceProtectedAlarmStore(storeFile, eventsFile)
        healthyStore.savePlan(listOf(sampleAlarm("mda:keep")), nowMs = nowMs)

        val failingStore = DeviceProtectedAlarmStore(
            storeFile = storeFile,
            eventsFile = eventsFile,
            atomicWriteOverride = { _, _ -> false }
        )

        val saveRes = failingStore.trySavePlan(listOf(sampleAlarm("mda:new")), nowMs = nowMs + 1_000L)
        assertTrue(saveRes.isFailure)
        assertTrue(saveRes.exceptionOrNull() is DirectBootPersistenceException)

        val upsertRes = failingStore.tryUpsertSingleInstance(sampleAlarm("mda:other"), nowMs = nowMs + 1_000L)
        assertTrue(upsertRes.isFailure)

        val removeRes = failingStore.tryRemoveByKey("mda:keep", nowMs = nowMs + 1_000L)
        assertTrue(removeRes.isFailure)

        try {
            failingStore.savePlan(listOf(sampleAlarm("mda:throw")), nowMs = nowMs + 1_000L)
            fail("Expected DirectBootPersistenceException on failed savePlan")
        } catch (_: DirectBootPersistenceException) {
            // Expected
        }

        val reloaded = healthyStore.loadSnapshotResult()
        assertTrue(reloaded is DirectBootLoadResult.Loaded)
        val loadedVal = (reloaded as DirectBootLoadResult.Loaded).value
        assertEquals(listOf("mda:keep"), loadedVal.instances.map { it.uniqueKey })
    }

    @Test
    fun b002_missingVsCorruptVsBackupRecoveryAndOversizedSnapshot() {
        val storeFile = File(tempDir, "snapshot_b002.json")
        val eventsFile = File(tempDir, "events_b002.json")
        val store = DeviceProtectedAlarmStore(storeFile, eventsFile)

        // Missing file is distinct from corruption
        assertTrue(store.loadSnapshotResult() is DirectBootLoadResult.Missing)

        // Seed valid snapshot and create matching .bak
        store.savePlan(listOf(sampleAlarm("mda:backup_ok")), nowMs = nowMs)
        val bakFile = File(tempDir, "${storeFile.name}.bak")
        storeFile.copyTo(bakFile, overwrite = true)

        // Corrupt primary with valid .bak -> recovers backup and quarantines primary
        storeFile.writeText("{corrupt_primary")
        val recovered = store.loadSnapshotResult()
        assertTrue(recovered is DirectBootLoadResult.Loaded)
        val recoveredLoaded = recovered as DirectBootLoadResult.Loaded
        assertTrue(recoveredLoaded.recoveredFromBackup)
        assertEquals(listOf("mda:backup_ok"), recoveredLoaded.value.instances.map { it.uniqueKey })
        assertTrue(File(tempDir, "${storeFile.name}.corrupt").exists())

        // Corrupt both primary and .bak -> explicit Corrupt, never overwritten by upsert/remove
        bakFile.writeText("{corrupt_bak")
        val unrecoverable = store.loadSnapshotResult()
        assertTrue(unrecoverable is DirectBootLoadResult.Corrupt)
        assertNotNull((unrecoverable as DirectBootLoadResult.Corrupt).quarantinedFile)
        assertTrue(store.tryUpsertSingleInstance(sampleAlarm("mda:blocked"), nowMs = nowMs).isFailure)
        assertTrue(store.tryRemoveByKey("mda:backup_ok", nowMs = nowMs).isFailure)
        assertEquals("{corrupt_primary", storeFile.readText())

        // Oversized primary without backup -> explicit Corrupt
        bakFile.delete()
        File(tempDir, "${storeFile.name}.corrupt").delete()
        storeFile.writeText("x".repeat(DeviceProtectedAlarmStore.MAX_DE_FILE_BYTES.toInt() + 16))
        assertTrue(store.loadSnapshotResult() is DirectBootLoadResult.Corrupt)
    }

    @Test
    fun b006_eventJournalDistinguishesCorruptOversizedAndPreservesEvidence() {
        val storeFile = File(tempDir, "snapshot_b006.json")
        val eventsFile = File(tempDir, "events_b006.json")
        val store = DeviceProtectedAlarmStore(storeFile, eventsFile)

        assertTrue(store.loadEventsResult() is DirectBootLoadResult.Missing)
        assertTrue(store.tryAppendEvent("alarm_1", "FIRED", "ok", nowMs).isSuccess)
        val eventsBak = File(tempDir, "${eventsFile.name}.bak")
        eventsFile.copyTo(eventsBak, overwrite = true)

        // Corrupt primary recovers valid backup
        eventsFile.writeText("not-json")
        val recovered = store.loadEventsResult()
        assertTrue(recovered is DirectBootLoadResult.Loaded)
        assertTrue((recovered as DirectBootLoadResult.Loaded).recoveredFromBackup)

        // Corrupt both -> refuses append and clearEventsMatching preserves file
        eventsBak.writeText("also-not-json")
        assertTrue(store.loadEventsResult() is DirectBootLoadResult.Corrupt)
        assertFalse(store.appendEvent("alarm_2", "ERROR", "blocked", nowMs + 1))
        store.clearEventsMatching(emptyList())
        assertEquals("not-json", eventsFile.readText())

        // Oversized journal reports Corrupt
        eventsBak.delete()
        eventsFile.writeText("z".repeat(DeviceProtectedAlarmStore.MAX_DE_FILE_BYTES.toInt() + 16))
        assertTrue(store.loadEventsResult() is DirectBootLoadResult.Corrupt)
    }

    @Test
    fun b003_bootReceiverCleanupFinishesPendingResultEvenWhenPowerManagerFails() = runBlocking {
        val finished1 = AtomicBoolean(false)
        val blockRan = AtomicBoolean(false)

        // Simulate getSystemService throwing SecurityException / RuntimeException
        BootReceiver.runWithWakeLockAndFinish(
            appContext = app,
            onFinish = { finished1.set(true) },
            wakeLockTag = "Cairn::TestTag",
            acquireTimeoutMs = 5_000L,
            powerManagerProvider = { throw SecurityException("simulated PM failure") },
            block = { blockRan.set(true) }
        )
        assertTrue("Block should still execute even when PowerManager lookup throws", blockRan.get())
        assertTrue("onFinish/PendingResult.finish must run when PowerManager lookup throws", finished1.get())

        // Simulate block throwing while WakeLock is acquired
        val finished2 = AtomicBoolean(false)
        BootReceiver.runWithWakeLockAndFinish(
            appContext = app,
            onFinish = { finished2.set(true) },
            wakeLockTag = "Cairn::TestTag2",
            acquireTimeoutMs = 5_000L,
            powerManagerProvider = { app.getSystemService(PowerManager::class.java) },
            block = { throw IllegalStateException("simulated worker crash") }
        )
        assertTrue("onFinish/PendingResult.finish must run when broadcast block throws", finished2.get())
    }

    @Test
    fun b004_vaultLoadStateDistinguishesMissingReadyLockedOrCorruptAndRecovery() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val failDecrypt = AtomicBoolean(false)
            val togglingCipher = object : JournalTextCipher {
                override fun encrypt(plainText: String): String = "enc:$plainText"
                override fun decrypt(storedText: String): String {
                    if (failDecrypt.get()) throw IllegalStateException("Keystore unavailable")
                    return storedText.removePrefix("enc:")
                }
            }
            val repo = SanctuaryRepository(app, atRestCipher = togglingCipher, customDb = db)

            // Cold start with empty DB -> Missing (not Ready)
            assertTrue(repo.vaultLoadStateFlow.first() is VaultLoadState.Missing)

            // After persisting valid state -> Ready
            val initial = CairnTestFixtures.freshState().copy(coins = 55)
            repo.persistFullState(initial, nowMs = nowMs)
            val ready = repo.vaultLoadStateFlow.first()
            assertTrue(ready is VaultLoadState.Ready)
            assertEquals(55, (ready as VaultLoadState.Ready).state.coins)

            // Decrypt failure after valid state -> LockedOrCorrupt (never disguised as Missing/seed)
            failDecrypt.set(true)
            val locked = repo.vaultLoadStateFlow.first()
            assertTrue(locked is VaultLoadState.LockedOrCorrupt)

            // Recovery -> Ready again with original coins intact
            failDecrypt.set(false)
            val recovered = repo.vaultLoadStateFlow.first()
            assertTrue(recovered is VaultLoadState.Ready)
            assertEquals(55, (recovered as VaultLoadState.Ready).state.coins)
        } finally {
            db.close()
        }
    }

    @Test
    fun tb001_almanacMonthCellsSortByParsedTimeNotStringOrder() {
        val late = TimeBlockTask(
            id = "tb_10",
            title = "Ten AM",
            date = "2026-05-15",
            scheduledTime = "10:00",
            estimatedDurationMinutes = 30,
            inTimeline = true
        )
        val early = TimeBlockTask(
            id = "tb_9",
            title = "Nine AM",
            date = "2026-05-15",
            scheduledTime = "9:00",
            estimatedDurationMinutes = 30,
            inTimeline = true
        )
        val cells = TimeBlockingAlmanacEngine.buildMonthCalendarMatrix(
            tasks = listOf(late, early),
            anchorDateStr = "2026-05-15",
            todayStr = "2026-05-15",
            unplannedLogs = emptyList()
        )
        val may15 = cells.first { it.date == "2026-05-15" }
        assertEquals(2, may15.blockCount)
        assertEquals(60, may15.plannedMinutes)
        assertEquals(listOf("tb_9", "tb_10"), may15.previewBlocks.map { it.id })
    }
}
