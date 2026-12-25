package com.selfcarehero.nativeapp

import android.app.Application
import android.content.Intent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.alarms.BootReceiver
import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootLoadResult
import com.selfcarehero.nativeapp.alarms.DirectBootPersistenceException
import com.selfcarehero.nativeapp.alarms.DirectBootRecoverySource
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.CompanionStoreLoadResult
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.widget.SelfCareHeroWidgetProvider
import kotlinx.coroutines.CancellationException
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
import java.util.concurrent.atomic.AtomicInteger

/**
 * Phase 2 behavioral regression tests covering:
 * - F-003 / F-004 / B-014: AtomicFile crash/interrupted-write permutations and truthful recoverySource provenance.
 * - B-011: loadSnapshotOrThrow() and loadEventsOrThrow() distinguish Missing vs Corrupt.
 * - F-002 / F-005 / B-012: SanctuaryRepository.loadEncryptedCompanionStoreChecked Missing/Loaded/DecryptFailed behavior.
 * - B-003 / N-001: BootReceiver.runWithWakeLockAndFinish rethrows CancellationException and invokes onFinish exactly once.
 *
 * NOTE: Verified statically in container; NOT executed locally (no JDK/Android SDK in container).
 * Run in JDK 17 / Android SDK 36 environment:
 *   cd native && ./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.Phase2AuditRegressionTest" --no-daemon
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase2AuditRegressionTest {

    private lateinit var app: Application
    private lateinit var tempDir: File
    private val nowMs = CairnTestFixtures.FIXED_EPOCH_MS

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        tempDir = Files.createTempDirectory("cairn_p2_audit_test").toFile()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    private fun sampleAlarm(key: String = "mda:p2", offsetMs: Long = 60_000L) = ScheduledAlarmInstance(
        uniqueKey = key,
        sourceId = key,
        sourceType = "multi_day_alarm",
        requestCode = key.hashCode() and 0x7FFF,
        title = "Phase 2 Check",
        message = "Private",
        triggerAtEpochMs = nowMs + offsetMs,
        deliveryMode = "hard"
    )

    @Test
    fun b014_validPrimaryWinsOverStaleBakAndLeftoverNewFile() {
        val storeFile = File(tempDir, "snap_perm.json")
        val eventsFile = File(tempDir, "events_perm.json")
        val store = DeviceProtectedAlarmStore(storeFile, eventsFile, warnLogger = {})

        // Write valid primary
        store.savePlan(listOf(sampleAlarm("mda:fresh")), nowMs = nowMs)

        // Simulate stale/corrupt .bak AND interrupted .new staging file
        File(tempDir, "${storeFile.name}.bak").writeText("{stale_corrupt_bak")
        File(tempDir, "${storeFile.name}.new").writeText("{interrupted_new_write")

        val res = store.loadSnapshotResult()
        assertTrue(res is DirectBootLoadResult.Loaded)
        val loaded = res as DirectBootLoadResult.Loaded
        assertFalse("Valid primary must not be reported as backup recovery", loaded.recoveredFromBackup)
        assertEquals(DirectBootRecoverySource.PRIMARY, loaded.recoverySource)
        assertEquals(listOf("mda:fresh"), loaded.value.instances.map { it.uniqueKey })
    }

    @Test
    fun b014_missingPrimaryRecoversValidBackupWithTruthfulProvenance() {
        val storeFile = File(tempDir, "snap_missing_primary.json")
        val eventsFile = File(tempDir, "events_missing_primary.json")
        val store = DeviceProtectedAlarmStore(storeFile, eventsFile, warnLogger = {})

        store.savePlan(listOf(sampleAlarm("mda:from_bak")), nowMs = nowMs)
        val bak = File(tempDir, "${storeFile.name}.bak")
        storeFile.copyTo(bak, overwrite = true)
        assertTrue(storeFile.delete())

        val res = store.loadSnapshotResult()
        assertTrue(res is DirectBootLoadResult.Loaded)
        val loaded = res as DirectBootLoadResult.Loaded
        assertTrue(loaded.recoveredFromBackup)
        assertEquals(DirectBootRecoverySource.BACKUP_FILE, loaded.recoverySource)
        assertEquals(listOf("mda:from_bak"), loaded.value.instances.map { it.uniqueKey })
    }

    @Test
    fun b014_corruptPrimaryQuarantinesExactBytesAndRecoversBackup() {
        val storeFile = File(tempDir, "snap_corrupt_primary.json")
        val eventsFile = File(tempDir, "events_corrupt_primary.json")
        val warnings = mutableListOf<String>()
        val store = DeviceProtectedAlarmStore(storeFile, eventsFile, warnLogger = { warnings.add(it) })

        store.savePlan(listOf(sampleAlarm("mda:bak_good")), nowMs = nowMs)
        storeFile.copyTo(File(tempDir, "${storeFile.name}.bak"), overwrite = true)
        storeFile.writeText("{corrupt_evidence")

        val res = store.loadSnapshotResult()
        assertTrue(res is DirectBootLoadResult.Loaded)
        val loaded = res as DirectBootLoadResult.Loaded
        assertTrue(loaded.recoveredFromBackup)
        assertEquals(DirectBootRecoverySource.BACKUP_FILE, loaded.recoverySource)
        assertEquals(listOf("mda:bak_good"), loaded.value.instances.map { it.uniqueKey })
        val quarantined = File(tempDir, "${storeFile.name}.corrupt")
        assertTrue(quarantined.exists())
        assertEquals("{corrupt_evidence", quarantined.readText())
        assertEquals("{corrupt_evidence", storeFile.readText())
        assertTrue(warnings.isNotEmpty())
    }

    @Test
    fun b011_loadOrThrowDistinguishesMissingFromCorrupt() {
        val storeFile = File(tempDir, "snap_throw.json")
        val eventsFile = File(tempDir, "events_throw.json")
        val store = DeviceProtectedAlarmStore(storeFile, eventsFile, warnLogger = {})

        assertTrue(store.loadSnapshotOrThrow().instances.isEmpty())
        assertTrue(store.loadEventsOrThrow().isEmpty())

        storeFile.writeText("{broken")
        eventsFile.writeText("{broken_events")

        try {
            store.loadSnapshotOrThrow()
            fail("Expected DirectBootPersistenceException on corrupt snapshot")
        } catch (_: DirectBootPersistenceException) {
            // Expected
        }

        try {
            store.loadEventsOrThrow()
            fail("Expected DirectBootPersistenceException on corrupt event journal")
        } catch (_: DirectBootPersistenceException) {
            // Expected
        }
    }

    @Test
    fun b012_loadEncryptedCompanionStoreCheckedReturnsMissingLoadedAndDecryptFailed() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val failDecrypt = AtomicBoolean(false)
            val togglingCipher = object : JournalTextCipher {
                override fun encrypt(plainText: String): String = "enc_v1:$plainText"
                override fun decrypt(storedText: String): String {
                    if (failDecrypt.get()) throw IllegalStateException("Keystore locked")
                    return storedText.removePrefix("enc_v1:")
                }
            }
            val repo = SanctuaryRepository(app, atRestCipher = togglingCipher, customDb = db)
            val key = "cairn_ai_agent_vault_json"

            assertTrue(repo.loadEncryptedCompanionStoreChecked(key) is CompanionStoreLoadResult.Missing)

            repo.saveEncryptedCompanionStore(key, """{"ok":true}""", nowMs = nowMs)
            val loaded = repo.loadEncryptedCompanionStoreChecked(key)
            assertTrue(loaded is CompanionStoreLoadResult.Loaded)
            assertEquals("""{"ok":true}""", (loaded as CompanionStoreLoadResult.Loaded).json)

            failDecrypt.set(true)
            val failed = repo.loadEncryptedCompanionStoreChecked(key)
            assertTrue(failed is CompanionStoreLoadResult.DecryptFailed)
            assertNotNull((failed as CompanionStoreLoadResult.DecryptFailed).cause)
        } finally {
            db.close()
        }
    }

    @Test
    fun b003_cancellationExceptionPropagatesAndFinishRunsOnce() = runBlocking {
        val finishCount = AtomicInteger(0)
        var caughtCancellation = false
        try {
            BootReceiver.runWithWakeLockAndFinish(
                appContext = app,
                onFinish = { finishCount.incrementAndGet() },
                wakeLockTag = "Cairn::CancelTest",
                acquireTimeoutMs = 5_000L,
                powerManagerProvider = { null },
                block = { throw CancellationException("simulated coroutine cancellation") }
            )
        } catch (_: CancellationException) {
            caughtCancellation = true
        }
        assertTrue("CancellationException must not be swallowed", caughtCancellation)
        assertEquals("onFinish/PendingResult.finish must run exactly once", 1, finishCount.get())
    }

    @Test
    fun alarmReceiverAndBootReceiverHandleNullPendingResultSafely() = runBlocking {
        val executed = AtomicBoolean(false)
        BootReceiver.runWithWakeLockAndFinish(
            appContext = app,
            pendingResult = null,
            wakeLockTag = "Cairn::NullPendingResultTest",
            acquireTimeoutMs = 5_000L,
            powerManagerProvider = { null },
            block = { executed.set(true) }
        )
        assertTrue("Block must execute cleanly when goAsync() returns null", executed.get())
    }

    @Test
    fun p3Batch01_bootReceiverRecordsSanitizedErrorWithoutLeakingMessage() = runBlocking {
        val finishCount = AtomicInteger(0)
        val secretPayload = "secret-user-text-do-not-log"
        BootReceiver.runWithWakeLockAndFinish(
            appContext = app,
            onFinish = { finishCount.incrementAndGet() },
            wakeLockTag = "Cairn::ErrorDiagTest",
            acquireTimeoutMs = 5_000L,
            powerManagerProvider = { null },
            block = { throw IllegalStateException(secretPayload) }
        )
        assertEquals("onFinish must run exactly once on unexpected exception", 1, finishCount.get())
        val eventsResult = DeviceProtectedAlarmStore(app).loadEventsResult()
        assertTrue("Direct Boot event journal should be readable", eventsResult is DirectBootLoadResult.Loaded)
        val events = (eventsResult as DirectBootLoadResult.Loaded).value
        val recorded = events.lastOrNull {
            it.alarmId == "boot_receiver" &&
                it.eventType == AlarmEventDiagnosticPolicy.EVENT_ERROR &&
                it.detail.contains("IllegalStateException")
        }
        assertNotNull("Expected sanitized EVENT_ERROR with exception class name", recorded)
        assertFalse(
            "Diagnostic detail must never leak raw exception message",
            recorded!!.detail.contains(secretPayload)
        )
    }

    @Test
    fun widgetProviderHandlesActionWidgetUpdateWithEmptyOrMissingWidgetIds() {
        val provider = SelfCareHeroWidgetProvider()
        provider.onReceive(app, Intent(SelfCareHeroWidgetProvider.ACTION_WIDGET_UPDATE))
        provider.onReceive(app, Intent("com.selfcarehero.nativeapp.UNSUPPORTED_WIDGET_ACTION"))
    }
}
