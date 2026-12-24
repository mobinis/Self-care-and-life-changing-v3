package com.selfcarehero.nativeapp

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.selfcarehero.nativeapp.alarms.DeviceSelfTestRunner
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.DriftProblemCode
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.StateVaultEntity
import com.selfcarehero.nativeapp.data.TimeBlockEntity
import com.selfcarehero.nativeapp.data.VaultDriftStatus
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BreathProtocolEngine
import com.selfcarehero.nativeapp.domain.BreathTechniqueId
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalTextCipher
import com.selfcarehero.nativeapp.domain.OemBatteryGuideCatalog
import com.selfcarehero.nativeapp.domain.OemBrandId
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SelfTestStatus
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.importexport.BackupSafManager
import com.selfcarehero.nativeapp.plugins.PluginVisualBuilderEngine
import com.selfcarehero.nativeapp.plugins.PluginVisualEditorEngine
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import com.selfcarehero.nativeapp.ui.theme.resolveFontPresetMeta
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Targeted regression suite for P3-DATA-01:
 * - Strictly read-only Room v5 dual-truth drift diagnostics and Self-Test wiring (zero PII, zero auto-writes).
 * - Expanded backup/restore corruption fuzzing (.scb ZIP slip, bad magic/version/KDF, schema skew, intact restore point).
 * - Swept dynamic .first() / .last() hardening on UI/domain/plugin helpers.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DataIntegrityAndDriftDiagnosticsTest {

    private lateinit var app: Application
    private lateinit var db: AppDatabase
    private lateinit var repo: SanctuaryRepository
    private lateinit var safManager: BackupSafManager

    private val nowMs = CairnTestFixtures.FIXED_EPOCH_MS
    private val testCipher = object : JournalTextCipher {
        override fun encrypt(plainText: String): String = "enc_v1:$plainText"
        override fun decrypt(storedText: String): String {
            require(storedText.startsWith("enc_v1:") && !storedText.contains("CORRUPT")) {
                "Simulated cipher failure"
            }
            return storedText.removePrefix("enc_v1:")
        }
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
        File(app.filesDir, "restore_points").deleteRecursively()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SanctuaryRepository(app, atRestCipher = testCipher, customDb = db)
        safManager = BackupSafManager(app, atRestCipher = testCipher)
    }

    @After
    fun tearDown() {
        db.close()
        File(app.filesDir, "restore_points").deleteRecursively()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @Test
    fun healthySyncedRoomDbReportsConsistentWithZeroWritesAndSurfacesInSelfTest() = runBlocking {
        val secretJournal = "PRIVATE_DIARY_SECRET_P3_DATA_01"
        val richState = CairnTestFixtures.freshState().copy(
            coins = 432,
            jr = listOf(
                JournalEntry(
                    id = "jr_drift_1",
                    d = CairnTestFixtures.FIXED_TODAY,
                    m = 5,
                    t = secretJournal,
                    g = listOf("calm")
                )
            ),
            timeBlocks = listOf(
                TimeBlockTask(
                    id = "tb_drift_1",
                    title = "SECRET_BLOCK_TITLE",
                    category = "focus",
                    estimatedDurationMinutes = 30,
                    actualDurationMinutes = 30,
                    scheduledTime = "09:00",
                    date = CairnTestFixtures.FIXED_TODAY,
                    inTimeline = true
                )
            ),
            rm = listOf(
                AlertItem(
                    id = "rm_drift_1",
                    n = "SECRET_ALERT_NAME",
                    icon = "🔔",
                    type = "custom",
                    active = true,
                    tm = "10:00"
                )
            )
        )
        repo.persistFullState(richState, nowMs = nowMs)
        val vaultBefore = db.sanctuaryDao().getPrimaryVaultSync()!!

        val report = repo.inspectVaultDriftReadOnly()
        assertEquals(VaultDriftStatus.CONSISTENT, report.status)
        assertEquals(12, report.findings.size)
        assertTrue(report.problemCodes.isEmpty())

        val summaryLine = report.toSafeSummaryLine()
        assertTrue(summaryLine.contains("status=CONSISTENT"))
        assertFalse(summaryLine.contains(secretJournal))
        assertFalse(summaryLine.contains("SECRET_BLOCK_TITLE"))
        assertFalse(summaryLine.contains("SECRET_ALERT_NAME"))

        // Verify strictly read-only behavior on vault and mirrored tables.
        val vaultAfter = db.sanctuaryDao().getPrimaryVaultSync()!!
        assertEquals(vaultBefore.updatedAtEpochMs, vaultAfter.updatedAtEpochMs)
        assertEquals(vaultBefore.fullStateJson, vaultAfter.fullStateJson)

        val runner = DeviceSelfTestRunner(app, customRepository = repo)
        val a2Result = runner.checkRoomDatabase()
        assertEquals(SelfTestStatus.PASS, a2Result.status)
        assertTrue(a2Result.reason.contains("CONSISTENT"))
    }

    @Test
    fun mirroredTableDriftIsDetectedReadOnlyWithoutAutoRepairAndFlagsSelfTest() = runBlocking {
        val secretJournal = "PRIVATE_DIARY_MUST_NEVER_APPEAR_IN_SUMMARY"
        val base = CairnTestFixtures.freshState().copy(
            jr = listOf(
                JournalEntry(
                    id = "jr_synced_1",
                    d = CairnTestFixtures.FIXED_TODAY,
                    m = 4,
                    t = secretJournal,
                    g = listOf("clarity")
                )
            )
        )
        repo.persistFullState(base, nowMs = nowMs)
        val vaultBefore = db.sanctuaryDao().getPrimaryVaultSync()!!

        // Inject synthetic mirrored-table drift without touching state_vault:
        // 1) An extra orphan row in time_blocks.
        // 2) Field & payload divergence in skill_nodes.
        db.sanctuaryDao().upsertTimeBlock(
            TimeBlockEntity(
                id = "tb_orphan_drift",
                dateStr = CairnTestFixtures.FIXED_TODAY,
                scheduledTime = "14:00",
                plannedEndTime = "14:30",
                title = "ORPHAN_SECRET_TASK",
                category = "focus",
                estimatedMinutes = 30,
                actualMinutes = 0,
                completed = false,
                inTimeline = true,
                reminderEnabled = false,
                hardAlarmEnabled = false,
                parentRangeId = null,
                orderInSeries = 0,
                jsonPayload = "{}"
            )
        )
        val firstNode = db.sanctuaryDao().getSkillNodesSync().first()
        val driftedPayload = SanctuaryJson.encodeToString(
            com.selfcarehero.nativeapp.domain.NodeItem.serializer(),
            SanctuaryJson.decodeFromString(com.selfcarehero.nativeapp.domain.NodeItem.serializer(), firstNode.jsonPayload)
                .copy(n = "DRIFTED_NODE_NAME")
        )
        db.sanctuaryDao().insertNodes(
            listOf(firstNode.copy(name = "DRIFTED_NODE_NAME", jsonPayload = driftedPayload))
        )

        val report = repo.inspectVaultDriftReadOnly()
        assertEquals(VaultDriftStatus.DRIFT_DETECTED, report.status)
        assertTrue(DriftProblemCode.EXTRA_IN_TABLE in report.problemCodes)
        assertTrue(DriftProblemCode.FIELD_MISMATCH in report.problemCodes)
        assertTrue(DriftProblemCode.PAYLOAD_MISMATCH in report.problemCodes)

        val summary = report.toSafeSummaryLine()
        assertTrue(summary.contains("status=DRIFT_DETECTED"))
        assertTrue(summary.contains("time_blocks"))
        assertTrue(summary.contains("skill_nodes"))
        assertFalse(summary.contains("ORPHAN_SECRET_TASK"))
        assertFalse(summary.contains("DRIFTED_NODE_NAME"))
        assertFalse(summary.contains(secretJournal))

        // Confirm zero automatic repairs or writes occurred during inspection.
        assertEquals(vaultBefore.updatedAtEpochMs, db.sanctuaryDao().getPrimaryVaultSync()?.updatedAtEpochMs)
        assertNotNull(db.sanctuaryDao().getTimeBlocksSync().firstOrNull { it.id == "tb_orphan_drift" })

        val runner = DeviceSelfTestRunner(app, customRepository = repo)
        val a2Result = runner.checkRoomDatabase()
        assertEquals(SelfTestStatus.NEEDS_ATTENTION, a2Result.status)
        assertTrue(a2Result.reason.contains("DRIFT_DETECTED"))
    }

    @Test
    fun missingOrCorruptVaultReportsIncompleteComparisonWithoutOverwriting() = runBlocking {
        val missingReport = repo.inspectVaultDriftReadOnly()
        assertEquals(VaultDriftStatus.INCOMPLETE_COMPARISON, missingReport.status)
        assertTrue(DriftProblemCode.VAULT_MISSING in missingReport.problemCodes)

        val corruptVault = "enc_v1:CORRUPT_UNDECRYPTABLE_VAULT_BYTES"
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, corruptVault))

        val corruptReport = repo.inspectVaultDriftReadOnly()
        assertEquals(VaultDriftStatus.INCOMPLETE_COMPARISON, corruptReport.status)
        assertTrue(DriftProblemCode.VAULT_DECRYPT_FAILED in corruptReport.problemCodes)
        assertEquals(corruptVault, db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)
    }

    @Test
    fun backupValidationAndFuzzingRejectsCorruptArchivesAndPreservesExistingRestorePoint() = runBlocking {
        val healthy = CairnTestFixtures.freshState().copy(coins = 555)
        repo.persistFullState(healthy, nowMs = nowMs)
        val existingRestoreJson = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(healthy, nowMs = nowMs))
        assertTrue(safManager.savePreImportRestorePoint(existingRestoreJson, nowMs = nowMs).isSuccess)

        // 1. Schema version skew & structural corruption
        val badVersions = listOf(0, -3, BackupEngine.STORAGE_VERSION + 1, 999)
        for (badV in badVersions) {
            val skewedRaw = SanctuaryJson.encodeToString(healthy.copy(v = badV))
            val res = BackupEngine.validateAndPrepareImport(skewedRaw, currentState = healthy)
            assertFalse("Expected schema v$badV to be rejected", res.valid)
        }
        val validEnvelope = BackupEngine.createExportPayload(healthy, nowMs = nowMs).copy(schemaVersion = 999)
        assertFalse(BackupEngine.validateAndPrepareImport(SanctuaryJson.encodeToString(validEnvelope)).valid)
        assertFalse(BackupEngine.validateAndPrepareImport("[]").valid)
        assertFalse(BackupEngine.validateAndPrepareImport("""{"v":25,"nodes":"not-array"}""").valid)

        // 2. Malicious / malformed encrypted .scb archives
        val passphrase = "FuzzPassword#2026"
        val zipSlipScb = buildSyntheticScbArchive(
            passphrase = passphrase,
            entryName = "../escape.json",
            entryBytes = existingRestoreJson.toByteArray(StandardCharsets.UTF_8)
        )
        val zipSlipResult = EncryptedBackupCodec.decryptBackupArchive(zipSlipScb, passphrase)
        assertFalse(zipSlipResult.valid)

        val missingJsonScb = buildSyntheticScbArchive(
            passphrase = passphrase,
            entryName = "notes.txt",
            entryBytes = "hello".toByteArray(StandardCharsets.UTF_8)
        )
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(missingJsonScb, passphrase).valid)

        val validScb = EncryptedBackupCodec.encryptBackupArchive(healthy, passphrase, iterations = 2_000, nowMs = nowMs)
        val badMagic = validScb.clone().also { it[0] = 'X'.code.toByte() }
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(badMagic, passphrase).valid)

        val badFormatVer = validScb.clone().also { it[8] = 99 } // version int byte in header
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(badFormatVer, passphrase).valid)

        val badIterations = validScb.clone().also {
            it[9] = 0
            it[10] = 0
            it[11] = 0
            it[12] = 5
        }
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(badIterations, passphrase).valid)

        // 3. Invalid Base64 / truncated sync token rejects cleanly
        val badToken = runCatching { EncryptedBackupCodec.importSyncToken("!!!not_base64_or_json!!!") }
        assertTrue(badToken.isFailure)

        // 4. Attempting commit with rejected validation preserves BOTH primary vault and restore point.
        val commitRejected = repo.commitValidatedImport(
            validation = zipSlipResult,
            saveHealthySnapshot = { state ->
                val raw = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(state, nowMs = nowMs + 1_000L))
                safManager.savePreImportRestorePoint(raw, nowMs = nowMs + 1_000L)
            }
        )
        assertTrue(commitRejected.isFailure)
        assertEquals(555, repo.getCurrentAppStateSync().coins)
        assertEquals(existingRestoreJson, safManager.readPreImportRestorePoint().getOrThrow())
        assertEquals(nowMs, safManager.getPreImportRestorePointTimestamp())
    }

    @Test
    fun sweptFirstAndLastHelpersHandleMissingOrBoundaryInputsWithoutThrowing() {
        OemBrandId.entries.forEach { brandId ->
            assertNotNull(OemBatteryGuideCatalog.findById(brandId))
        }
        assertEquals("warm_editorial", resolveFontPresetMeta(null).id)
        assertEquals("warm_editorial", resolveFontPresetMeta("nonexistent_preset").id)
        assertEquals("jetbrains_mono", resolveFontPresetMeta("jetbrains_mono").id)

        val sess = PluginVisualEditorEngine.startSession()
        val firstNodeId = sess.draft.document.nodes.firstOrNull()?.nodeId
        assertNotNull(firstNodeId)

        val missingIndent = PluginVisualBuilderEngine.indentNode(sess, "__missing_node_id__")
        assertFalse(missingIndent.accepted)
        val firstIndent = PluginVisualBuilderEngine.indentNode(sess, firstNodeId!!)
        assertFalse(firstIndent.accepted)
        val missingOutdent = PluginVisualBuilderEngine.outdentNode(sess, "__missing_node_id__")
        assertFalse(missingOutdent.accepted)

        BreathTechniqueId.entries.forEach { tech ->
            val st = BreathProtocolEngine.createInitialBreathState(tech)
            assertTrue(st.secondsRemaining > 0)
        }
    }

    private fun buildSyntheticScbArchive(
        passphrase: String,
        entryName: String,
        entryBytes: ByteArray,
        iterations: Int = 2_000
    ): ByteArray {
        val zipBytes = ByteArrayOutputStream().use { raw ->
            ZipOutputStream(raw).use { zos ->
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(entryBytes)
                zos.closeEntry()
            }
            raw.toByteArray()
        }
        val rng = SecureRandom()
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val header = ByteArrayOutputStream().use { raw ->
            DataOutputStream(raw).use { dos ->
                dos.write("SCHB1".toByteArray(StandardCharsets.US_ASCII))
                dos.writeInt(1)
                dos.writeInt(iterations)
                dos.write(salt)
                dos.write(iv)
            }
            raw.toByteArray()
        }
        val chars = passphrase.toCharArray()
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(chars, salt, iterations, 256))
            .encoded
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
        cipher.updateAAD(header)
        val ciphertext = cipher.doFinal(zipBytes)
        return header + ciphertext
    }
}
