package com.selfcarehero.nativeapp

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.net.Uri
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.CompanionStoreEntity
import com.selfcarehero.nativeapp.data.CompanionStoreLoadResult
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.StateVaultEntity
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.data.VaultReplacementBlockedException
import com.selfcarehero.nativeapp.data.VaultSafeguardStatus
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BackupSnapshot
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import com.selfcarehero.nativeapp.testutil.AsyncTestAwait
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.testutil.MainDispatcherRule
import com.selfcarehero.nativeapp.ui.SanctuaryViewModel
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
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
import androidx.core.util.AtomicFile
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale
import javax.crypto.AEADBadTagException

/**
 * Focused regression tests for P1 vault import/restore data-integrity safeguards:
 * - Unreadable existing vaults are never silently overwritten.
 * - Replacement requires verified durable raw-payload preservation (or a verified pre-import snapshot on healthy vaults).
 * - Fallback seed state never authorizes local snapshot restore or counts as a backup.
 * - Status messages never claim a restore point was saved unless verification succeeded.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VaultImportSafeguardTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: SanctuaryRepository
    private lateinit var safManager: BackupSafManager

    private val nowMs = CairnTestFixtures.FIXED_EPOCH_MS
    private val corruptPayload = "enc_v1:NOT_VALID_BASE64_###_CORRUPT_VAULT_PAYLOAD"

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        clearTestStorage()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SanctuaryRepository(app, customDb = db)
        safManager = BackupSafManager(app)
    }

    @After
    fun tearDown() {
        db.close()
        clearTestStorage()
    }

    private fun clearTestStorage() {
        CairnTestFixtures.resetRobolectricAppStorage(app)
        val restoreDir = File(app.filesDir, "restore_points")
        if (restoreDir.exists()) {
            restoreDir.deleteRecursively()
        }
    }

    private fun awaitVmLoaded(vm: SanctuaryViewModel) {
        AsyncTestAwait.awaitCondition(description = "ViewModel finishes initial vault load") {
            !vm.isStateLoading.value
        }
    }

    private fun buildValidImportJson(coins: Int): String {
        val state = CairnTestFixtures.freshState().copy(coins = coins)
        return SanctuaryJson.encodeToString(BackupEngine.createExportPayload(state, nowMs = nowMs))
    }

    private fun buildSyncToken(coins: Int, passphrase: String = "StrongPass#2026"): String {
        val state = CairnTestFixtures.freshState().copy(coins = coins)
        val payload = EncryptedBackupCodec.encryptAppState(state, passphrase, label = "Test Backup")
        return EncryptedBackupCodec.exportSyncToken(payload)
    }

    private fun blockRestorePointsDirectoryWithRegularFile() {
        val blocker = File(app.filesDir, "restore_points")
        blocker.deleteRecursively()
        blocker.parentFile?.mkdirs()
        blocker.writeText("not-a-directory", StandardCharsets.UTF_8)
        assertTrue(blocker.isFile)
    }

    @Test
    fun repositoryCommitValidatedImportBlocksUnreadableVaultWithoutPreservation() = runBlocking {
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        val preview = BackupEngine.validateAndPrepareImport(buildValidImportJson(coins = 500))
        assertTrue(preview.valid)

        val result = repo.commitValidatedImport(preview)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is VaultReplacementBlockedException)
        assertEquals(corruptPayload, db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)
    }

    @Test
    fun repositoryReplaceVaultBlocksWhenPreservationFailsOrReceiptCannotBeVerified() = runBlocking {
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        val incoming = CairnTestFixtures.freshState().copy(coins = 555)

        val failedPreserve = repo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            preserveUnreadableVault = { Result.failure(IllegalStateException("disk full")) }
        )
        assertTrue(failedPreserve.isFailure)
        assertEquals(corruptPayload, db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)

        val forgedReceipt = repo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            preserveUnreadableVault = {
                Result.success(
                    VaultSafeguardStatus.RawVaultPreserved(
                        fileName = "missing.bin",
                        filePath = File(app.filesDir, "restore_points/missing.bin").absolutePath,
                        timestampMs = nowMs,
                        byteCount = corruptPayload.toByteArray(StandardCharsets.UTF_8).size,
                        sha256Hex = "0".repeat(64)
                    )
                )
            }
        )
        assertTrue(forgedReceipt.isFailure)
        assertEquals(corruptPayload, db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)
    }

    @Test
    fun repositoryReplaceVaultAllowsReplacementOnlyAfterVerifiedRawPreservation() = runBlocking {
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        val incoming = CairnTestFixtures.freshState().copy(coins = 612)

        val result = repo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            preserveUnreadableVault = { existing ->
                safManager.preserveRawUnreadableVault(
                    rawVaultPayload = existing.fullStateJson,
                    schemaVersion = existing.schemaVersion,
                    vaultUpdatedAtMs = existing.updatedAtEpochMs,
                    nowMs = nowMs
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

        assertTrue(result.isSuccess)
        val safeguard = result.getOrThrow().safeguard
        assertTrue(safeguard is VaultSafeguardStatus.RawVaultPreserved)
        val preserved = safeguard as VaultSafeguardStatus.RawVaultPreserved
        assertEquals(corruptPayload, File(preserved.filePath).readText(StandardCharsets.UTF_8))
        assertEquals(612, repo.getCurrentAppStateSync().coins)
    }

    @Test
    fun healthyVaultBlocksReplacementWhenPreImportSnapshotSaveFails() = runBlocking {
        val healthy = CairnTestFixtures.freshState().copy(coins = 321)
        repo.persistFullState(healthy, nowMs = nowMs)

        val incoming = healthy.copy(coins = 999)
        val blocked = repo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            saveHealthySnapshot = { Result.failure(IllegalStateException("write error")) }
        )

        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull() is VaultReplacementBlockedException)
        assertEquals(321, repo.getCurrentAppStateSync().coins)
    }

    @Test
    fun backupSafManagerPreservesUniqueRawPayloadsAndDetectsChecksumTampering() {
        val first = safManager.preserveRawUnreadableVault(
            rawVaultPayload = corruptPayload,
            schemaVersion = 25,
            vaultUpdatedAtMs = nowMs - 1000L,
            nowMs = nowMs
        ).getOrThrow()
        val second = safManager.preserveRawUnreadableVault(
            rawVaultPayload = corruptPayload + "_v2",
            schemaVersion = 25,
            vaultUpdatedAtMs = nowMs - 500L,
            nowMs = nowMs + 10L
        ).getOrThrow()

        assertTrue(first.fileName != second.fileName)
        assertEquals(corruptPayload, safManager.readPreservedRawVault(first).getOrThrow())
        assertEquals(corruptPayload + "_v2", safManager.readPreservedRawVault(second).getOrThrow())
        assertEquals(2, safManager.listPreservedRawVaults().size)

        File(first.filePath).writeText("tampered", StandardCharsets.UTF_8)
        assertTrue(safManager.readPreservedRawVault(first).isFailure)
    }

    @Test
    fun viewModelCommitPendingImportBlocksWhenPreservationFailsAndNeverClaimsSaved() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        runBlocking {
            seedVm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        }
        CairnTestFixtures.clearTrackedViewModels()
        blockRestorePointsDirectoryWithRegularFile()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)
        assertNotNull(vm.stateLoadError.value)

        vm.previewPastedBackupJson(buildValidImportJson(coins = 888))
        assertTrue(vm.pendingImportPreview.value?.valid == true)

        vm.commitPendingImport()
        val toast = AsyncTestAwait.awaitValue(description = "blocked import toast") {
            vm.toastMessage.value?.takeIf { it.contains("blocked", ignoreCase = true) }
        }
        assertFalse(toast.contains("Pre-import restore point saved", ignoreCase = true))
        assertFalse(toast.contains("checkpoint saved", ignoreCase = true))
        assertNotNull(vm.pendingImportPreview.value)
        assertNull(vm.preImportRestorePointMs.value)
        assertEquals(corruptPayload, runBlocking { vm.repository.dao.getPrimaryVaultSync()?.fullStateJson })
    }

    @Test
    fun viewModelCommitPendingImportPreservesUnreadableRawVaultAndReportsHonestStatus() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        runBlocking {
            seedVm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)
        assertNotNull(vm.stateLoadError.value)

        vm.previewPastedBackupJson(buildValidImportJson(coins = 888))
        vm.commitPendingImport()

        val toast = AsyncTestAwait.awaitValue(description = "preserved raw vault import toast") {
            vm.toastMessage.value?.takeIf { it.contains("preserved", ignoreCase = true) }
        }
        assertFalse(toast.contains("Pre-import restore point saved", ignoreCase = true))
        assertNull(vm.preImportRestorePointMs.value)
        assertNull(vm.pendingImportPreview.value)
        assertEquals(888, runBlocking { vm.repository.getCurrentAppStateSync().coins })

        val preservedFiles = vm.safManager.listPreservedRawVaults()
        assertEquals(1, preservedFiles.size)
        assertEquals(corruptPayload, preservedFiles.first().readText(StandardCharsets.UTF_8))
    }

    @Test
    fun viewModelSyncTokenRestoreProtectsUnreadableVaultOnFailureAndPreservesOnSuccess() {
        val token = buildSyncToken(coins = 741)

        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        runBlocking {
            seedVm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        }
        CairnTestFixtures.clearTrackedViewModels()

        // Part 1: preservation failure blocks overwrite
        blockRestorePointsDirectoryWithRegularFile()
        val blockedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(blockedVm)

        blockedVm.restoreFromEncryptedSyncToken(token, "StrongPass#2026")
        val blockedToast = AsyncTestAwait.awaitValue(description = "blocked sync token restore toast") {
            blockedVm.toastMessage.value?.takeIf { it.contains("blocked", ignoreCase = true) }
        }
        assertFalse(blockedToast.contains("restore point saved", ignoreCase = true))
        assertEquals(corruptPayload, runBlocking { blockedVm.repository.dao.getPrimaryVaultSync()?.fullStateJson })

        // Part 2: once storage is healthy, raw payload is verified & preserved before replacement
        File(app.filesDir, "restore_points").delete()
        blockedVm.restoreFromEncryptedSyncToken(token, "StrongPass#2026")
        val okToast = AsyncTestAwait.awaitValue(description = "preserved raw vault sync token restore toast") {
            blockedVm.toastMessage.value?.takeIf { it.contains("preserved", ignoreCase = true) }
        }
        assertFalse(okToast.contains("Pre-import restore point saved", ignoreCase = true))
        assertEquals(741, runBlocking { blockedVm.repository.getCurrentAppStateSync().coins })
        assertEquals(1, blockedVm.safManager.listPreservedRawVaults().size)
        assertEquals(corruptPayload, blockedVm.safManager.listPreservedRawVaults().first().readText(StandardCharsets.UTF_8))
    }

    @Test
    fun viewModelRestoreLocalSnapshotBlocksWhenVaultIsUnreadableWithoutUsingFallbackSeedState() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        runBlocking {
            seedVm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)
        assertNotNull(vm.stateLoadError.value)

        vm.restoreLocalSnapshot("any_snapshot_id")
        val toast = AsyncTestAwait.awaitValue(description = "blocked local snapshot toast") {
            vm.toastMessage.value?.takeIf { it.contains("Restore blocked", ignoreCase = true) }
        }
        assertTrue(toast.contains("unreadable", ignoreCase = true))
        assertFalse(toast.contains("checkpoint saved", ignoreCase = true))
        assertFalse(toast.contains("restore point saved", ignoreCase = true))
        assertEquals(corruptPayload, runBlocking { vm.repository.dao.getPrimaryVaultSync()?.fullStateJson })
    }

    @Test
    fun healthyVaultImportAndLocalSnapshotRestoreStillSucceedAndVerifyRestorePoint() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)

        val snapState = CairnTestFixtures.freshState().copy(coins = 111)
        val snap = BackupSnapshot(
            id = "snap_healthy_1",
            timestamp = nowMs,
            label = "Healthy Checkpoint",
            level = 1,
            xp = 0,
            skillsCount = snapState.nodes.size,
            stateJson = SanctuaryJson.encodeToString(AppState.serializer(), snapState)
        )
        runBlocking {
            vm.repository.persistFullState(snapState.copy(coins = 222, snapshots = listOf(snap)), nowMs = nowMs)
        }

        // Healthy pending import
        vm.previewPastedBackupJson(buildValidImportJson(coins = 333))
        vm.commitPendingImport()
        val importToast = AsyncTestAwait.awaitValue(description = "healthy import toast") {
            vm.toastMessage.value?.takeIf { it.contains("Pre-import restore point saved", ignoreCase = true) }
        }
        assertTrue(importToast.contains("Restored cleanly", ignoreCase = true))
        assertNotNull(vm.preImportRestorePointMs.value)
        assertEquals(333, runBlocking { vm.repository.getCurrentAppStateSync().coins })
        val savedJson = vm.safManager.readPreImportRestorePoint().getOrThrow()
        assertTrue(savedJson.contains("\"coins\":222"))

        // Healthy local snapshot restore
        runBlocking {
            vm.repository.persistFullState(snapState.copy(coins = 444, snapshots = listOf(snap)), nowMs = nowMs + 100L)
        }
        vm.restoreLocalSnapshot("snap_healthy_1")
        val snapToast = AsyncTestAwait.awaitValue(description = "healthy local snapshot restore toast") {
            vm.toastMessage.value?.takeIf { it.contains("Healthy Checkpoint", ignoreCase = true) }
        }
        assertTrue(snapToast.contains("Pre-import restore point saved", ignoreCase = true))
        assertEquals(111, runBlocking { vm.repository.getCurrentAppStateSync().coins })
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format(Locale.ROOT, "%02x", b))
        }
        return sb.toString()
    }

    @Test
    fun failedCandidateVerificationPreservesExistingHealthyRestorePointAndCleansTempFiles() {
        var failCandidateReadBackDecrypt = false
        var decryptCallsForCandidate = 0
        val controllableCipher = object : JournalTextCipher {
            override fun encrypt(plainText: String): String = "enc_test:$plainText"
            override fun decrypt(storedText: String): String {
                if (failCandidateReadBackDecrypt) {
                    decryptCallsForCandidate += 1
                    // Call 1 is the in-memory check; call 2 is the post-write candidate read-back check.
                    if (decryptCallsForCandidate >= 2) {
                        throw IllegalStateException("Simulated candidate decrypt failure")
                    }
                }
                return storedText.removePrefix("enc_test:")
            }
        }
        val manager = BackupSafManager(app, atRestCipher = controllableCipher)
        val healthyV1 = buildValidImportJson(coins = 101)
        val healthyV2 = buildValidImportJson(coins = 202)

        assertTrue(manager.savePreImportRestorePoint(healthyV1, nowMs = nowMs).isSuccess)
        assertEquals(healthyV1, manager.readPreImportRestorePoint().getOrThrow())

        // Trigger failure AFTER temp candidate write but BEFORE target replacement.
        failCandidateReadBackDecrypt = true
        decryptCallsForCandidate = 0
        val failed = manager.savePreImportRestorePoint(healthyV2, nowMs = nowMs + 1_000L)
        assertTrue(failed.isFailure)

        // Prior healthy restore point must remain intact and no temp candidate files left behind.
        failCandidateReadBackDecrypt = false
        assertEquals(healthyV1, manager.readPreImportRestorePoint().getOrThrow())
        val restoreDir = File(app.filesDir, "restore_points")
        val leftovers = restoreDir.listFiles { f -> f.name.endsWith(".tmp") || f.name.endsWith(".new") }.orEmpty()
        assertTrue("Expected no leftover candidate temp files", leftovers.isEmpty())
    }

    @Test
    fun successfulCandidateAtomicallyReplacesPreviousRestorePointAndLeavesNoTempFiles() {
        val healthyV1 = buildValidImportJson(coins = 150)
        val healthyV2 = buildValidImportJson(coins = 250)

        assertTrue(safManager.savePreImportRestorePoint(healthyV1, nowMs = nowMs).isSuccess)
        assertEquals(healthyV1, safManager.readPreImportRestorePoint().getOrThrow())

        assertTrue(safManager.savePreImportRestorePoint(healthyV2, nowMs = nowMs + 5_000L).isSuccess)
        assertEquals(healthyV2, safManager.readPreImportRestorePoint().getOrThrow())
        assertEquals(nowMs + 5_000L, safManager.getPreImportRestorePointTimestamp())

        val restoreDir = File(app.filesDir, "restore_points")
        val leftovers = restoreDir.listFiles { f -> f.name.endsWith(".tmp") || f.name.endsWith(".new") }.orEmpty()
        assertTrue("Expected no leftover candidate temp files", leftovers.isEmpty())
    }

    @Test
    fun repositoryRejectsPreservationReceiptOutsideRestorePointsDirectoryEvenWithExactBytes() = runBlocking {
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        val incoming = CairnTestFixtures.freshState().copy(coins = 901)
        val exactBytes = corruptPayload.toByteArray(StandardCharsets.UTF_8)
        val exactSha = sha256Hex(exactBytes)

        val outsideFile = File(app.filesDir, "outside_copy.bin")
        outsideFile.writeBytes(exactBytes)
        File(app.filesDir, "restore_points").mkdirs()

        val directOutside = repo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            preserveUnreadableVault = {
                Result.success(
                    VaultSafeguardStatus.RawVaultPreserved(
                        fileName = outsideFile.name,
                        filePath = outsideFile.absolutePath,
                        timestampMs = nowMs,
                        byteCount = exactBytes.size,
                        sha256Hex = exactSha
                    )
                )
            }
        )
        assertTrue(directOutside.isFailure)
        assertTrue(directOutside.exceptionOrNull() is VaultReplacementBlockedException)
        assertEquals(corruptPayload, db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)

        val traversalPath = File(app.filesDir, "restore_points/../outside_copy.bin").absolutePath
        val traversalResult = repo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            preserveUnreadableVault = {
                Result.success(
                    VaultSafeguardStatus.RawVaultPreserved(
                        fileName = "outside_copy.bin",
                        filePath = traversalPath,
                        timestampMs = nowMs,
                        byteCount = exactBytes.size,
                        sha256Hex = exactSha
                    )
                )
            }
        )
        assertTrue(traversalResult.isFailure)
        assertTrue(traversalResult.exceptionOrNull() is VaultReplacementBlockedException)
        assertEquals(corruptPayload, db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)
    }

    @Test
    fun repositoryRejectsSameLengthAlteredPreservedPayloadEvenWithMatchingCallerChecksum() = runBlocking {
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        val incoming = CairnTestFixtures.freshState().copy(coins = 902)
        val exactBytes = corruptPayload.toByteArray(StandardCharsets.UTF_8)
        val exactSha = sha256Hex(exactBytes)

        val alteredPayload = corruptPayload.dropLast(1) + if (corruptPayload.last() == 'X') "Y" else "X"
        val alteredBytes = alteredPayload.toByteArray(StandardCharsets.UTF_8)
        assertEquals(exactBytes.size, alteredBytes.size)

        val restoreDir = File(app.filesDir, "restore_points").apply { mkdirs() }
        val alteredFile = File(restoreDir, "raw_vault_preserved_same_len.bin")
        alteredFile.writeBytes(alteredBytes)

        val result = repo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            preserveUnreadableVault = {
                Result.success(
                    VaultSafeguardStatus.RawVaultPreserved(
                        fileName = alteredFile.name,
                        filePath = alteredFile.absolutePath,
                        timestampMs = nowMs,
                        byteCount = exactBytes.size,
                        sha256Hex = exactSha
                    )
                )
            }
        )
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is VaultReplacementBlockedException)
        assertEquals(corruptPayload, db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)
    }

    @Test
    fun finalAtomicFileWriteFailurePreservesPreviousHealthyRestorePointAndCleansTempFiles() {
        val healthyV1 = buildValidImportJson(coins = 123)
        val healthyV2 = buildValidImportJson(coins = 456)
        assertTrue(safManager.savePreImportRestorePoint(healthyV1, nowMs = nowMs).isSuccess)
        assertEquals(healthyV1, safManager.readPreImportRestorePoint().getOrThrow())

        val failedCommit = safManager.savePreImportRestorePointInternal(
            rawExportJson = healthyV2,
            nowMs = nowMs + 2_000L,
            targetCommit = { target, bytes ->
                val af = AtomicFile(target)
                val out = af.startWrite()
                try {
                    out.write(bytes, 0, minOf(12, bytes.size))
                    throw IOException("Simulated disk error during final AtomicFile write")
                } catch (err: Exception) {
                    af.failWrite(out)
                    throw err
                }
            }
        )

        assertTrue(failedCommit.isFailure)
        assertEquals(healthyV1, safManager.readPreImportRestorePoint().getOrThrow())
        val restoreDir = File(app.filesDir, "restore_points")
        val leftovers = restoreDir.listFiles { f ->
            f.name.endsWith(".tmp") || f.name.endsWith(".new") || f.name.endsWith(".bak")
        }.orEmpty()
        assertTrue("Expected no leftover temp/new/bak files after failWrite", leftovers.isEmpty())
    }

    @Test
    fun interruptedAtomicFileWriteStillRecoversPreviousHealthyRestorePoint() {
        val healthyV1 = buildValidImportJson(coins = 210)
        assertTrue(safManager.savePreImportRestorePoint(healthyV1, nowMs = nowMs).isSuccess)

        val target = File(app.filesDir, "restore_points/pre_import_latest.json")
        val originalBytes = target.readBytes()
        val af = AtomicFile(target)
        val partialOut = af.startWrite()
        partialOut.write("partial-uncommitted-payload".toByteArray(StandardCharsets.UTF_8))
        partialOut.flush()
        partialOut.close() // Deliberately do not call finishWrite() to simulate interruption mid-write.

        assertEquals(healthyV1, safManager.readPreImportRestorePoint().getOrThrow())
        assertTrue(originalBytes.contentEquals(target.readBytes()))
    }

    @Test
    fun injectedAeadBadTagExceptionBlocksWithoutPreservationAndPreservesVerbatimWhenEnabled() = runBlocking {
        val sealedSample = "enc_v1:AAEAAQIDBAUGBwgJCgsMDQ4PEBESExQVFhcYGRobHB0="
        val aeadFailCipher = object : JournalTextCipher {
            override fun encrypt(plainText: String): String = "enc_ok:$plainText"
            override fun decrypt(storedText: String): String {
                if (storedText == sealedSample) {
                    throw AEADBadTagException("Simulated GCM authentication tag failure")
                }
                return storedText.removePrefix("enc_ok:")
            }
        }
        val aeadRepo = SanctuaryRepository(app, atRestCipher = aeadFailCipher, customDb = db)
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, sealedSample))
        val incoming = CairnTestFixtures.freshState().copy(coins = 789)

        val blocked = aeadRepo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            preserveUnreadableVault = null
        )
        assertTrue(blocked.isFailure)
        assertTrue(blocked.exceptionOrNull() is VaultReplacementBlockedException)
        assertTrue(blocked.exceptionOrNull()?.cause is AEADBadTagException)
        assertEquals(sealedSample, db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)

        val preservedResult = aeadRepo.replaceVaultWithSafeguard(
            nextState = incoming,
            importSource = "test_import",
            preserveUnreadableVault = { existing ->
                safManager.preserveRawUnreadableVault(
                    rawVaultPayload = existing.fullStateJson,
                    schemaVersion = existing.schemaVersion,
                    vaultUpdatedAtMs = existing.updatedAtEpochMs,
                    nowMs = nowMs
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
        assertTrue(preservedResult.isSuccess)
        val rawSaved = preservedResult.getOrThrow().safeguard as VaultSafeguardStatus.RawVaultPreserved
        assertEquals(sealedSample, File(rawSaved.filePath).readText(StandardCharsets.UTF_8))
        assertEquals(789, aeadRepo.getCurrentAppStateSync().coins)
    }

    @Test
    fun viewModelRestoreLocalSnapshotBlocksAfterVaultCorruptsAndDropsStaleCachedState() {
        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)

        val snapState = CairnTestFixtures.freshState().copy(coins = 111)
        val cachedSnap = BackupSnapshot(
            id = "snap_cached_1",
            timestamp = nowMs,
            label = "Cached Healthy Snapshot",
            level = 1,
            xp = 0,
            skillsCount = snapState.nodes.size,
            stateJson = SanctuaryJson.encodeToString(AppState.serializer(), snapState)
        )
        runBlocking {
            vm.repository.persistFullState(snapState.copy(coins = 222, snapshots = listOf(cachedSnap)), nowMs = nowMs)
        }
        AsyncTestAwait.awaitCondition(description = "cached lastValidAppState contains snapshot") {
            vm.appState.value.snapshots.any { it.id == "snap_cached_1" }
        }

        // Corrupt the stored DB vault directly after a valid in-memory cache exists.
        runBlocking {
            vm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs + 50L, corruptPayload))
        }
        // Fail closed: once the stored vault is corrupt, stale cached snapshots must not be
        // presented as readable state and local snapshot restore must still be blocked.
        AsyncTestAwait.awaitCondition(description = "corrupt vault fails closed and drops stale cached snapshots") {
            vm.vaultLoadState.value is VaultLoadState.LockedOrCorrupt &&
                vm.appState.value.snapshots.none { it.id == "snap_cached_1" }
        }
        assertTrue(vm.appState.value.snapshots.none { it.id == "snap_cached_1" })

        vm.restoreLocalSnapshot("snap_cached_1")
        val toast = AsyncTestAwait.awaitValue(description = "blocked cached snapshot restore toast") {
            vm.toastMessage.value?.takeIf { it.contains("Restore blocked", ignoreCase = true) }
        }
        assertTrue(toast.contains("unreadable", ignoreCase = true))
        assertFalse(toast.contains("checkpoint saved", ignoreCase = true))
        assertFalse(toast.contains("restore point saved", ignoreCase = true))
        assertEquals(corruptPayload, runBlocking { vm.repository.dao.getPrimaryVaultSync()?.fullStateJson })
    }

    @Test
    fun companionStoreLoadCheckedDistinguishesMissingFromDecryptFailure() = runBlocking {
        assertTrue(repo.loadEncryptedCompanionStoreChecked("missing_key") is CompanionStoreLoadResult.Missing)

        db.sanctuaryDao().upsertCompanionStore(
            CompanionStoreEntity(
                storeKey = "journal_hub_json",
                payloadJson = corruptPayload,
                updatedAtMs = nowMs
            )
        )
        val result = repo.loadEncryptedCompanionStoreChecked("journal_hub_json")
        assertTrue(result is CompanionStoreLoadResult.DecryptFailed)
        assertNull(repo.loadEncryptedCompanionStore("journal_hub_json"))
        // Raw unreadable companion payload must remain intact in Room.
        assertEquals(corruptPayload, db.sanctuaryDao().getCompanionStoreSync("journal_hub_json")?.payloadJson)
    }

    @Test
    fun viewModelRestoreLastPreImportSnapshotRecoversUnreadableVaultAndPreservesRawBytes() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        val healthySnapshotJson = buildValidImportJson(coins = 404)
        assertTrue(seedVm.safManager.savePreImportRestorePoint(healthySnapshotJson, nowMs = nowMs).isSuccess)
        runBlocking {
            seedVm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs + 10L, corruptPayload))
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)
        assertNotNull(vm.stateLoadError.value)

        vm.restoreLastPreImportSnapshot()
        val toast = AsyncTestAwait.awaitValue(description = "recovered from pre-import snapshot toast") {
            vm.toastMessage.value?.takeIf { it.contains("preserved", ignoreCase = true) }
        }
        assertFalse(toast.contains("Pre-import restore point saved", ignoreCase = true))
        assertNull(vm.stateLoadError.value)
        assertEquals(404, runBlocking { vm.repository.getCurrentAppStateSync().coins })

        val preservedFiles = vm.safManager.listPreservedRawVaults()
        assertEquals(1, preservedFiles.size)
        assertEquals(corruptPayload, preservedFiles.first().readText(StandardCharsets.UTF_8))
    }

    @Test
    fun viewModelExportsAndSyncTokenFailClosedOnUnreadableVaultWithoutSeedDiff() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        runBlocking {
            seedVm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)
        assertNotNull(vm.stateLoadError.value)

        vm.previewPastedBackupJson(buildValidImportJson(coins = 777))
        val preview = vm.pendingImportPreview.value
        assertNotNull(preview)
        assertTrue(preview!!.valid)
        assertTrue(preview.inventoryDiff.isEmpty())

        vm.generateEncryptedSyncToken("StrongPass#2026")
        AsyncTestAwait.awaitCondition(description = "sync token generation fails closed on unreadable vault") {
            vm.toastMessage.value?.contains("Encryption error", ignoreCase = true) == true
        }
        assertTrue(vm.encryptedSyncToken.value.isBlank())

        val jsonOut = File(app.cacheDir, "unreadable_export.json")
        vm.exportSafBackupToUri(Uri.fromFile(jsonOut))
        AsyncTestAwait.awaitCondition(description = "JSON export reports failure toast instead of crashing") {
            vm.toastMessage.value?.contains("Export failed", ignoreCase = true) == true
        }
        assertFalse(jsonOut.exists())

        val mdOut = File(app.cacheDir, "unreadable_export.md")
        vm.exportMarkdownSummaryToUri(Uri.fromFile(mdOut))
        AsyncTestAwait.awaitCondition(description = "Markdown export fails closed on unreadable vault") {
            vm.toastMessage.value?.contains("Summary export failed", ignoreCase = true) == true
        }
        assertFalse(mdOut.exists())
    }

    @Test
    fun viewModelClearsStateLoadErrorAfterSuccessfulGuardedImport() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        runBlocking {
            seedVm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)
        assertNotNull(vm.stateLoadError.value)

        vm.previewPastedBackupJson(buildValidImportJson(coins = 654))
        vm.commitPendingImport()
        AsyncTestAwait.awaitCondition(description = "stateLoadError clears after verified guarded import") {
            vm.stateLoadError.value == null &&
                runBlocking { vm.repository.getCurrentAppStateSync().coins } == 654
        }
    }

    @Test
    fun companionStoreDecryptBlockPreventsOverwritingUnreadableGatewayConfigAndJournalStore() {
        val rawUnreadableGateway = "enc_v1:NOT_VALID_BASE64_###_CORRUPT_GATEWAY_CONFIG"
        val rawUnreadableJournal = "enc_v1:NOT_VALID_BASE64_###_CORRUPT_JOURNAL_STORE"
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        runBlocking {
            seedVm.repository.dao.upsertCompanionStore(
                CompanionStoreEntity(
                    storeKey = com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_AI_GATEWAY_CONFIG,
                    payloadJson = rawUnreadableGateway,
                    updatedAtMs = nowMs
                )
            )
            seedVm.repository.dao.upsertCompanionStore(
                CompanionStoreEntity(
                    storeKey = com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_JOURNAL_HUB,
                    payloadJson = rawUnreadableJournal,
                    updatedAtMs = nowMs
                )
            )
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        AsyncTestAwait.awaitCondition(description = "unreadable companion stores are blocked from overwrite") {
            com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_AI_GATEWAY_CONFIG in vm.companionStoreDecryptBlockedKeys &&
                com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_JOURNAL_HUB in vm.companionStoreDecryptBlockedKeys
        }

        vm.persistJournalStore(com.selfcarehero.nativeapp.domain.JournalCompanionStoreSnapshot())
        vm.updateAiGatewayConfig { it.copy(modelId = "should-not-overwrite") }
        AsyncTestAwait.awaitCondition(description = "protection toast emitted") {
            vm.toastMessage.value?.contains("protected", ignoreCase = true) == true
        }

        runBlocking {
            assertEquals(
                rawUnreadableGateway,
                vm.repository.dao.getCompanionStoreSync(com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_AI_GATEWAY_CONFIG)?.payloadJson
            )
            assertEquals(
                rawUnreadableJournal,
                vm.repository.dao.getCompanionStoreSync(
                    com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_JOURNAL_HUB
                )?.payloadJson
            )
        }
    }

    @Test
    fun performFactoryResetClearsStateLoadErrorAndBlockedCompanionKeysOnSuccess() {
        val seedVm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(seedVm)
        runBlocking {
            seedVm.repository.dao.upsertVault(StateVaultEntity("primary", 25, nowMs, corruptPayload))
            seedVm.repository.dao.upsertCompanionStore(
                CompanionStoreEntity(
                    storeKey = com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_AI_GATEWAY_CONFIG,
                    payloadJson = corruptPayload,
                    updatedAtMs = nowMs
                )
            )
        }
        CairnTestFixtures.clearTrackedViewModels()

        val vm = CairnTestFixtures.trackForCleanup(SanctuaryViewModel(app, SavedStateHandle()))
        awaitVmLoaded(vm)
        assertNotNull(vm.stateLoadError.value)
        vm.companionStoreDecryptBlockedKeys.add(com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_AI_GATEWAY_CONFIG)

        vm.performFactoryReset()
        AsyncTestAwait.awaitCondition(description = "factory reset clears error and blocked keys") {
            vm.stateLoadError.value == null &&
                vm.companionStoreDecryptBlockedKeys.isEmpty() &&
                vm.toastMessage.value?.contains("starter state", ignoreCase = true) == true
        }
        assertNull(runBlocking { vm.repository.dao.getCompanionStoreSync(com.selfcarehero.nativeapp.domain.CompanionStorageContract.KEY_AI_GATEWAY_CONFIG) })
    }

    @Test
    fun encryptedBackupCodecRejectsTamperedChecksumMetadata() {
        val state = CairnTestFixtures.freshState().copy(coins = 333)
        val encrypted = EncryptedBackupCodec.encryptAppState(state, "strong-passphrase", nowMs = nowMs)
        val tampered = encrypted.copy(checksum = "0000000000000000")
        val failed = runCatching { EncryptedBackupCodec.decryptAppState(tampered, "strong-passphrase") }
        assertTrue("Expected checksum mismatch failure", failed.isFailure)
        assertTrue(failed.exceptionOrNull()?.message?.contains("checksum", ignoreCase = true) == true)
    }

    @Test
    fun alarmInstanceStateMachineProtectsRingingRecordAcrossBackwardClockSkew() {
        val inst = com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance(
            uniqueKey = "mda:skew:07:00",
            sourceId = "skew",
            sourceType = "multi_day_alarm",
            requestCode = 42,
            title = "Wake",
            message = "Up",
            triggerAtEpochMs = nowMs + 60_000L,
            deliveryMode = "hard",
            snoozeDurationMinutes = 5,
            category = "routine",
            soundPreset = "chime",
            customAudioUrl = null,
            vibrationPattern = "continuous"
        )
        val ringing = com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine.createScheduled(inst, nowMs)
            .copy(state = com.selfcarehero.nativeapp.domain.AlarmInstanceState.RINGING, updatedAtMs = nowMs + 5_000L)

        val merged = com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine.createFromScheduledOrExisting(
            inst,
            ringing,
            nowMs
        )
        assertEquals(com.selfcarehero.nativeapp.domain.AlarmInstanceState.RINGING, merged.state)
    }

    @Test
    fun localCrashReporterWritesAtomicallyAndReadsBackRedactedTrace() {
        com.selfcarehero.nativeapp.domain.LocalCrashReporter.clearCrashLog(app)
        val ex = IllegalStateException("boom AIzaSyFAKEKEY1234567890123456789012345")
        com.selfcarehero.nativeapp.domain.LocalCrashReporter.recordUncaughtException(
            context = app,
            thread = Thread.currentThread(),
            throwable = ex,
            buildInfoLine = "test-build",
            nowMs = nowMs
        )
        val snap = com.selfcarehero.nativeapp.domain.LocalCrashReporter.readLastCrashReport(app)
        assertNotNull(snap)
        assertTrue(snap!!.hasCrash)
        assertTrue(snap.stackTraceTail.contains("boom"))
        assertFalse(snap.stackTraceTail.contains("AIzaSyFAKEKEY1234567890123456789012345"))
    }
}

