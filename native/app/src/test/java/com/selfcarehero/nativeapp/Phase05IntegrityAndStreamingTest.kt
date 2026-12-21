package com.selfcarehero.nativeapp

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.HabitAutomaticityAndCbtEngine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

/**
 * Regression tests for Phase 0.5 integrity and streaming verification fixes:
 * - Streaming SHA-256 verification (BQ-PERF-001) across small, multi-chunk, mismatch, oversize, truncated, empty, and missing inputs.
 * - Mandatory checksumVerified == false rejection at repository and ViewModel trust boundaries (BQ-DATA-004).
 * - Non-recursive snapshot creation and sibling snapshot preservation on restore (BQ-DATA-005).
 *
 * NOTE: Written against the project's Robolectric/Room/JUnit 4 stack; run via:
 *   cd native && ./gradlew :app:testDebugUnitTest --tests "com.selfcarehero.nativeapp.Phase05IntegrityAndStreamingTest" --no-daemon
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Phase05IntegrityAndStreamingTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: SanctuaryRepository
    private val nowMs = CairnTestFixtures.FIXED_EPOCH_MS

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SanctuaryRepository(app, customDb = db)
    }

    @After
    fun tearDown() {
        db.close()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(Locale.ROOT, it) }

    private fun tempFile(name: String, bytes: ByteArray): File {
        val file = File(app.cacheDir, name)
        file.parentFile?.mkdirs()
        file.writeBytes(bytes)
        return file
    }

    private fun awaitVmLoaded(vm: SanctuaryViewModel) {
        AsyncTestAwait.awaitCondition(description = "ViewModel finishes loading") {
            !vm.isStateLoading.value
        }
    }

    private fun tamperedV2BackupJson(coins: Int): String {
        val state = CairnTestFixtures.freshState().copy(coins = coins)
        val payload = BackupEngine.createExportPayload(state, variantId = "native", nowMs = nowMs)
        val raw = SanctuaryJson.encodeToString(payload)
        val obj = SanctuaryJson.parseToJsonElement(raw).jsonObject.toMutableMap()
        obj["checksum"] = JsonPrimitive("chk_deadbeef")
        return SanctuaryJson.encodeToString(JsonObject.serializer(), JsonObject(obj))
    }

    @Test
    fun streamingVerifyAcceptsExactSmallAndMultiChunkPayloads() {
        val small = "cairn-vault-small-sample".toByteArray(StandardCharsets.UTF_8)
        val smallFile = tempFile("stream_small.bin", small)
        assertTrue(SanctuaryRepository.verifyPreservedFileMatchesBytes(smallFile, small, sha256Hex(small)))

        // Span multiple 8,192-byte chunks to exercise buffer loop boundaries.
        val multiChunk = ByteArray(20_000) { idx -> ((idx * 31) and 0xFF).toByte() }
        val multiFile = tempFile("stream_multi.bin", multiChunk)
        assertTrue(SanctuaryRepository.verifyPreservedFileMatchesBytes(multiFile, multiChunk, sha256Hex(multiChunk)))
    }

    @Test
    fun streamingVerifyRejectsMismatchOversizeTruncatedWrongShaAndMissingFile() {
        val expected = ByteArray(10_500) { idx -> (idx % 251).toByte() }
        val expectedSha = sha256Hex(expected)

        val mismatchBytes = expected.copyOf().also { it[9_000] = (it[9_000].toInt() xor 0x01).toByte() }
        val mismatchFile = tempFile("stream_mismatch.bin", mismatchBytes)
        assertFalse(SanctuaryRepository.verifyPreservedFileMatchesBytes(mismatchFile, expected, expectedSha))

        val oversizeFile = tempFile("stream_oversize.bin", expected + byteArrayOf(0x42))
        assertFalse(SanctuaryRepository.verifyPreservedFileMatchesBytes(oversizeFile, expected, expectedSha))

        val truncatedFile = tempFile("stream_truncated.bin", expected.copyOf(expected.size - 1))
        assertFalse(SanctuaryRepository.verifyPreservedFileMatchesBytes(truncatedFile, expected, expectedSha))

        val exactFile = tempFile("stream_wrong_sha.bin", expected)
        assertFalse(SanctuaryRepository.verifyPreservedFileMatchesBytes(exactFile, expected, "0".repeat(64)))

        val missingFile = File(app.cacheDir, "does_not_exist_${nowMs}.bin")
        assertFalse(SanctuaryRepository.verifyPreservedFileMatchesBytes(missingFile, expected, expectedSha))

        val directory = File(app.cacheDir, "stream_dir_${nowMs}").apply { mkdirs() }
        assertFalse(SanctuaryRepository.verifyPreservedFileMatchesBytes(directory, expected, expectedSha))
    }

    @Test
    fun streamingVerifyAcceptsEmptyFileOnlyWhenExpectedBytesAreEmpty() {
        val empty = ByteArray(0)
        val emptyFile = tempFile("stream_empty.bin", empty)
        assertTrue(SanctuaryRepository.verifyPreservedFileMatchesBytes(emptyFile, empty, sha256Hex(empty)))

        val nonEmpty = "x".toByteArray(StandardCharsets.UTF_8)
        assertFalse(SanctuaryRepository.verifyPreservedFileMatchesBytes(emptyFile, nonEmpty, sha256Hex(nonEmpty)))
    }

    @Test
    fun replaceVaultAndCommitValidatedImportRejectFalseChecksumWithoutModifyingVault() = runBlocking {
        val initial = CairnTestFixtures.freshState().copy(coins = 100)
        repo.persistFullState(initial, nowMs = nowMs)

        val tampered = BackupEngine.validateAndPrepareImport(tamperedV2BackupJson(coins = 999))
        assertTrue(tampered.valid)
        assertEquals(false, tampered.checksumVerified)

        val commitRes = repo.commitValidatedImport(tampered)
        assertTrue(commitRes.isFailure)
        assertEquals(100, repo.getCurrentAppStateSync().coins)

        val directRes = repo.replaceVaultWithSafeguard(
            nextState = initial.copy(coins = 777),
            importSource = "bypass_attempt",
            saveHealthySnapshot = { Result.success(nowMs) },
            checksumVerified = false,
            nowMs = nowMs
        )
        assertTrue(directRes.isFailure)
        assertEquals(100, repo.getCurrentAppStateSync().coins)
    }

    @Test
    fun viewModelCommitPendingImportBlocksTamperedChecksum() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)
        val initialCoins = 123
        runBlocking {
            vm.repository.persistFullState(CairnTestFixtures.freshState().copy(coins = initialCoins), nowMs = nowMs)
        }

        vm.previewPastedBackupJson(tamperedV2BackupJson(coins = 888))
        assertEquals(false, vm.pendingImportPreview.value?.checksumVerified)

        vm.commitPendingImport()
        val toast = AsyncTestAwait.awaitValue(description = "checksum mismatch toast") {
            vm.toastMessage.value?.takeIf { it.contains("checksum", ignoreCase = true) }
        }
        assertTrue(toast.contains("blocked", ignoreCase = true))
        assertEquals(initialCoins, runBlocking { vm.repository.getCurrentAppStateSync().coins })
    }

    @Test
    fun viewModelCreateAndRestoreLocalSnapshotPreventsRecursionAndPreservesSiblings() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)

        runBlocking {
            vm.repository.persistFullState(CairnTestFixtures.freshState().copy(coins = 50), nowMs = nowMs)
        }
        AsyncTestAwait.awaitCondition(description = "initial coins loaded") {
            vm.appState.value.coins == 50
        }

        vm.createManualSnapshot("Checkpoint A")
        AsyncTestAwait.awaitCondition(description = "Checkpoint A persisted") {
            vm.appState.value.snapshots.any { it.label == "Checkpoint A" }
        }
        val snapA = vm.appState.value.snapshots.first { it.label == "Checkpoint A" }
        val decodedSnapA = SanctuaryJson.decodeFromString(AppState.serializer(), snapA.stateJson)
        assertTrue("Snapshot payload must not embed nested snapshots", decodedSnapA.snapshots.isEmpty())

        vm.createManualSnapshot("Checkpoint B")
        AsyncTestAwait.awaitCondition(description = "Checkpoint B persisted") {
            vm.appState.value.snapshots.size >= 2 &&
                vm.appState.value.snapshots.any { it.label == "Checkpoint B" }
        }
        val expectedIds = vm.appState.value.snapshots.map { it.id }.toSet()

        vm.restoreLocalSnapshot(snapA.id)
        AsyncTestAwait.awaitValue(description = "Checkpoint A restored toast") {
            vm.toastMessage.value?.takeIf { it.contains("Restored 'Checkpoint A'", ignoreCase = false) }
        }
        val afterRestoreIds = runBlocking { vm.repository.getCurrentAppStateSync().snapshots.map { it.id }.toSet() }
        assertEquals("Restoring a local snapshot must preserve all sibling checkpoints", expectedIds, afterRestoreIds)
    }

    @Test
    fun strippedExportPayloadV2ChecksumFailsClosed() {
        val state = CairnTestFixtures.freshState().copy(coins = 321)
        val payload = BackupEngine.createExportPayload(state, variantId = "native", nowMs = nowMs)
        val obj = SanctuaryJson.parseToJsonElement(SanctuaryJson.encodeToString(payload)).jsonObject.toMutableMap()
        obj.remove("checksum")
        val strippedJson = SanctuaryJson.encodeToString(JsonObject.serializer(), JsonObject(obj))

        val result = BackupEngine.validateAndPrepareImport(strippedJson)
        assertTrue(result.valid)
        assertEquals("export_payload_v2", result.sourceFormat)
        assertEquals(false, result.checksumVerified)
        assertEquals("failed", result.integritySource)
    }

    @Test
    fun encryptedArchiveMarksAeadGcmIntegritySource() {
        val state = CairnTestFixtures.freshState().copy(coins = 444)
        val archive = EncryptedBackupCodec.encryptBackupArchive(
            state = state,
            passphrase = "archive-passphrase-123",
            iterations = 1_000,
            nowMs = nowMs
        )
        val decoded = EncryptedBackupCodec.decryptBackupArchive(archive, "archive-passphrase-123")
        assertTrue(decoded.valid)
        assertEquals(true, decoded.checksumVerified)
        assertEquals("aead_gcm", decoded.integritySource)
        assertEquals(444, decoded.parsedState?.coins)
    }

    @Test
    fun habitAutomaticityHandlesBlankReferenceDateWithLocalDateFallback() {
        val report = HabitAutomaticityAndCbtEngine.computeHabitAutomaticity(
            events = emptyList(),
            nodeId = "nonexistent_habit",
            referenceDateStr = ""
        )
        assertEquals(0, report.activeDays66)
        assertEquals(0, report.automaticityPct)
    }
}
