package com.selfcarehero.nativeapp

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootEventEntry
import com.selfcarehero.nativeapp.alarms.DirectBootLoadResult
import com.selfcarehero.nativeapp.alarms.DirectBootRecoverySource
import com.selfcarehero.nativeapp.data.AndroidKeystoreJournalCipher
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.CompanionStoreLoadResult
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class CairnPersistenceMigrationAndRecoveryInstrumentationTest {
    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun roomIncrementalMigrations2To3_3To4_4To5_preserveVaultAndCreateIndexes() {
        val dbName = SyntheticQaHarness.uniqueDbName("instr_stepwise")
        context.deleteDatabase(dbName)
        try {
            migrationHelper.createDatabase(dbName, 2).use { db ->
                db.execSQL(
                    """
                    INSERT INTO state_vault (singletonKey, schemaVersion, updatedAtEpochMs, fullStateJson)
                    VALUES ('primary', 25, 1797595200000, '{"v":25,"coins":42}')
                    """.trimIndent()
                )
            }

            migrationHelper.runMigrationsAndValidate(dbName, 3, true, AppDatabase.MIGRATION_2_3).use { v3 ->
                v3.query("SELECT name FROM sqlite_master WHERE type='table' AND name='alarm_instances'").use {
                    assertTrue(it.moveToFirst())
                }
            }

            migrationHelper.runMigrationsAndValidate(dbName, 4, true, AppDatabase.MIGRATION_3_4).use { v4 ->
                v4.query("SELECT name FROM sqlite_master WHERE type='table' AND name='alarm_events'").use {
                    assertTrue(it.moveToFirst())
                }
            }

            migrationHelper.runMigrationsAndValidate(dbName, 5, true, AppDatabase.MIGRATION_4_5).use { v5 ->
                v5.query("SELECT fullStateJson FROM state_vault WHERE singletonKey='primary'").use {
                    assertTrue(it.moveToFirst())
                    assertEquals("""{"v":25,"coins":42}""", it.getString(0))
                }
                v5.query("SELECT name FROM sqlite_master WHERE type='table' AND name='companion_stores'").use {
                    assertTrue(it.moveToFirst())
                }
                v5.query("SELECT name FROM sqlite_master WHERE type='table' AND name='ecosystem_feed'").use {
                    assertTrue(it.moveToFirst())
                }
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun corruptedEncryptedVaultSurfacesLockedOrCorruptWithoutSilentWipe() {
        val (dbName, isolatedDb) = SyntheticQaHarness.openIsolatedDatabase(context, "vault_fail_closed")
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_instr_vault_${SyntheticQaHarness.uniqueSuffix()}")
            val repo = SanctuaryRepository(context, atRestCipher = cipher, customDb = isolatedDb)
            val syntheticState = SeedDataFactory.createInitialState().copy(coins = 321)

            runBlocking {
                assertEquals(VaultLoadState.Missing, repo.vaultLoadStateFlow.first())
                repo.persistFullState(syntheticState)
                val ready = repo.vaultLoadStateFlow.first()
                assertTrue(ready is VaultLoadState.Ready)
                assertEquals(321, (ready as VaultLoadState.Ready).state.coins)

                // Corrupt encrypted vault row directly in SQLite to simulate ciphertext tampering
                val writable = isolatedDb.openHelper.writableDatabase
                writable.execSQL("UPDATE state_vault SET fullStateJson = 'enc_v1:tampered_ciphertext_payload' WHERE singletonKey = 'primary'")

                val loadState = repo.vaultLoadStateFlow.first()
                assertTrue("Corrupt vault must surface LockedOrCorrupt", loadState is VaultLoadState.LockedOrCorrupt)

                val unlockAttempt = runCatching { repo.ensureInitialized() }
                assertTrue("ensureInitialized must fail closed instead of resetting user data", unlockAttempt.isFailure)
            }
        } finally {
            isolatedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun encryptedCompanionStoreLifecycleDetectsCorruptKeystoreEnvelope() {
        val (dbName, isolatedDb) = SyntheticQaHarness.openIsolatedDatabase(context, "companion_store")
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_instr_comp_${SyntheticQaHarness.uniqueSuffix()}")
            val repo = SanctuaryRepository(context, atRestCipher = cipher, customDb = isolatedDb)
            val key = "qa_companion_journal"

            runBlocking {
                assertEquals(CompanionStoreLoadResult.Missing, repo.loadEncryptedCompanionStoreChecked(key))
                repo.saveEncryptedCompanionStore(key, """{"entry":"Synthetic calm reflection"}""")
                val loaded = repo.loadEncryptedCompanionStoreChecked(key)
                assertTrue(loaded is CompanionStoreLoadResult.Loaded)
                assertTrue((loaded as CompanionStoreLoadResult.Loaded).json.contains("Synthetic calm reflection"))

                val raw = isolatedDb.sanctuaryDao().getCompanionStoreSync(key)
                assertNotNull(raw)
                assertTrue(raw!!.payloadJson.startsWith("enc_v1:"))

                isolatedDb.openHelper.writableDatabase.execSQL(
                    "UPDATE companion_stores SET payloadJson = 'enc_v1:invalid_gcm_tag' WHERE storeKey = '$key'"
                )
                val failed = repo.loadEncryptedCompanionStoreChecked(key)
                assertTrue(failed is CompanionStoreLoadResult.DecryptFailed)
            }
        } finally {
            isolatedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun encryptedBackupArchiveRoundTripsDetectsWrongPassphraseAndBitFlips() {
        val syntheticState = SeedDataFactory.createInitialState().copy(coins = 777)
        val passphrase = "cairn-synthetic-pass-91"
        val archive = EncryptedBackupCodec.encryptBackupArchive(
            state = syntheticState,
            passphrase = passphrase,
            iterations = 2_000
        )

        val ok = EncryptedBackupCodec.decryptBackupArchive(archive, passphrase)
        assertTrue(ok.error ?: "expected valid archive", ok.valid)
        assertEquals(777, ok.parsedState?.coins)

        val wrongPass = EncryptedBackupCodec.decryptBackupArchive(archive, "wrong-passphrase")
        assertFalse(wrongPass.valid)

        val corrupted = archive.copyOf()
        corrupted[corrupted.lastIndex] = (corrupted[corrupted.lastIndex].toInt() xor 0xFF).toByte()
        val tampered = EncryptedBackupCodec.decryptBackupArchive(corrupted, passphrase)
        assertFalse(tampered.valid)
    }

    @Test
    fun deviceProtectedAlarmStoreRecoversFromAtomicBackupAndQuarantinesCorruptPrimaryInDeContext() {
        val deContext = context.createDeviceProtectedStorageContext()
        val deScratch = File(deContext.noBackupFilesDir, "cairn_qa_de_${SyntheticQaHarness.uniqueSuffix()}")
        deScratch.mkdirs()
        try {
            val storeFile = File(deScratch, "qa_direct_boot_snapshot.json")
            val eventsFile = File(deScratch, "qa_direct_boot_events.json")
            val logs = mutableListOf<String>()
            val store = DeviceProtectedAlarmStore(
                storeFile = storeFile,
                eventsFile = eventsFile,
                warnLogger = { logs += it }
            )

            val nowMs = 1_797_600_000_000L
            val firstInstance = ScheduledAlarmInstance(
                uniqueKey = "qa_alarm_1",
                sourceId = "qa_1",
                sourceType = "alert_item",
                requestCode = 101,
                title = "Synthetic Alarm 1",
                message = "Take a stretch break",
                triggerAtEpochMs = nowMs + 60_000L,
                deliveryMode = "normal"
            )
            val secondInstance = firstInstance.copy(
                uniqueKey = "qa_alarm_2",
                sourceId = "qa_2",
                requestCode = 102,
                title = "Synthetic Alarm 2",
                triggerAtEpochMs = nowMs + 120_000L
            )

            store.savePlan(listOf(firstInstance), nowMs = nowMs)
            store.savePlan(listOf(secondInstance), nowMs = nowMs + 1_000L)
            // AtomicFile.finishWrite() deletes .bak on successful commit; seed .bak from the last
            // valid commit before simulating primary corruption (e.g. crash/bit-flip mid-write).
            val backupFile = File(deScratch, "${storeFile.name}.bak")
            storeFile.copyTo(backupFile, overwrite = true)
            storeFile.writeText("{corrupt_json_without_closing_brace", Charsets.UTF_8)

            val recovered = store.loadSnapshotResult()
            assertTrue("Expected backup recovery, got $recovered", recovered is DirectBootLoadResult.Loaded)
            val loaded = recovered as DirectBootLoadResult.Loaded
            assertTrue(loaded.recoveredFromBackup)
            assertEquals(DirectBootRecoverySource.BACKUP_FILE, loaded.recoverySource)
            assertEquals(listOf("qa_alarm_2"), loaded.value.instances.map { it.uniqueKey })
            val quarantinedFile = File(deScratch, "${storeFile.name}.corrupt")
            assertTrue(quarantinedFile.exists())
            assertEquals("{corrupt_json_without_closing_brace", quarantinedFile.readText(Charsets.UTF_8))

            val sampleEvent = DirectBootEventEntry(
                timestampMs = nowMs,
                alarmId = "qa_alarm_1",
                eventType = "scheduled",
                detail = "synthetic"
            )
            eventsFile.writeText("{corrupt_events", Charsets.UTF_8)
            store.clearEventsMatching(listOf(sampleEvent))
            assertTrue("Corrupt event journal file must remain preserved", eventsFile.exists())
            assertTrue(
                "Corrupt event journal must remain flagged Corrupt",
                store.loadEventsResult() is DirectBootLoadResult.Corrupt
            )
        } finally {
            deScratch.deleteRecursively()
        }
    }

    @Test
    fun userMutationsAndPreferencesPersistAcrossDatabaseReopenAndRepositoryReload() {
        val dbName = SyntheticQaHarness.uniqueDbName("instr_reopen_roundtrip")
        context.deleteDatabase(dbName)
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_instr_reopen_${SyntheticQaHarness.uniqueSuffix()}")
            val initialDb = androidx.room.Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(
                    AppDatabase.MIGRATION_1_2,
                    AppDatabase.MIGRATION_2_3,
                    AppDatabase.MIGRATION_3_4,
                    AppDatabase.MIGRATION_4_5
                )
                .build()
            try {
                val firstRepo = SanctuaryRepository(context, atRestCipher = cipher, customDb = initialDb)
                runBlocking {
                    val base = firstRepo.ensureInitialized()
                    val mutated = base.copy(
                        coins = base.coins + 45,
                        isDarkMode = true,
                        sharedTags = base.sharedTags + com.selfcarehero.nativeapp.domain.SharedTag(
                            id = "instr_persisted_tag",
                            name = "ReopenVerified",
                            color = "#5F8D4E",
                            scope = "universal",
                            createdAt = 1_797_600_000_000L
                        )
                    )
                    firstRepo.withStateLock {
                        firstRepo.persistFullState(mutated, nowMs = 1_797_600_000_000L)
                    }
                }
            } finally {
                initialDb.close()
            }

            val reopenedDb = androidx.room.Room.databaseBuilder(context, AppDatabase::class.java, dbName)
                .addMigrations(
                    AppDatabase.MIGRATION_1_2,
                    AppDatabase.MIGRATION_2_3,
                    AppDatabase.MIGRATION_3_4,
                    AppDatabase.MIGRATION_4_5
                )
                .build()
            try {
                val secondRepo = SanctuaryRepository(context, atRestCipher = cipher, customDb = reopenedDb)
                val restored = runBlocking { secondRepo.ensureInitialized() }
                assertTrue(restored.isDarkMode)
                assertTrue(restored.sharedTags.any { it.id == "instr_persisted_tag" && it.name == "ReopenVerified" })
            } finally {
                reopenedDb.close()
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun rapidConcurrentWriteMutexMutationsPreserveEveryCommitWithoutLoss() {
        val (dbName, isolatedDb) = SyntheticQaHarness.openIsolatedDatabase(context, "instr_concurrent_mutex")
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_instr_conc_${SyntheticQaHarness.uniqueSuffix()}")
            val repo = SanctuaryRepository(context, atRestCipher = cipher, customDb = isolatedDb)
            val baseCoins = runBlocking { repo.ensureInitialized().coins }
            val commitCount = 8

            runBlocking {
                val jobs = (1..commitCount).map { idx ->
                    async(Dispatchers.IO) {
                        repo.withStateLock {
                            val current = repo.getCurrentAppStateSync()
                            repo.persistFullState(
                                current.copy(
                                    coins = current.coins + 1,
                                    sharedTags = current.sharedTags + com.selfcarehero.nativeapp.domain.SharedTag(
                                        id = "instr_conc_$idx",
                                        name = "Conc$idx",
                                        color = "#C87050",
                                        scope = "universal",
                                        createdAt = 1_797_600_000_000L + idx
                                    )
                                ),
                                nowMs = 1_797_600_000_000L + idx
                            )
                        }
                    }
                }
                jobs.forEach { it.await() }
            }

            val finalState = runBlocking { repo.getCurrentAppStateSync() }
            assertEquals(baseCoins + commitCount, finalState.coins)
            val tagIds = finalState.sharedTags.map { it.id }.toSet()
            (1..commitCount).forEach { idx ->
                assertTrue("Concurrent tag instr_conc_$idx missing", "instr_conc_$idx" in tagIds)
            }
        } finally {
            isolatedDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
