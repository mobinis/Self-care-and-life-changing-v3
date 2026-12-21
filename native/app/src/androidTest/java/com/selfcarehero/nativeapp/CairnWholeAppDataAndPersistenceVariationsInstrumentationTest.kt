package com.selfcarehero.nativeapp

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.AndroidKeystoreJournalCipher
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.SettingsDataStore
import com.selfcarehero.nativeapp.data.VaultLoadState
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AlmanacTab
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.CircadianConfig
import com.selfcarehero.nativeapp.domain.EncryptedBackupCodec
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.RewardItem
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import com.selfcarehero.nativeapp.domain.TimeBlockingAlmanacEngine
import com.selfcarehero.nativeapp.domain.TimeBlockingSettings
import com.selfcarehero.nativeapp.domain.TodayNavigationEngine
import com.selfcarehero.nativeapp.domain.UrgeItem
import com.selfcarehero.nativeapp.domain.XpAndStreakEngine
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import com.selfcarehero.nativeapp.ui.GrowthHub
import com.selfcarehero.nativeapp.ui.SanctuaryRoute
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exhaustive real-Android persistence, Keystore encryption, backup/restore,
 * migration, PIN rate-limit, and core domain engine variation suite.
 */
@RunWith(AndroidJUnit4::class)
class CairnWholeAppDataAndPersistenceVariationsInstrumentationTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun roomPersistenceRoundTripsUnicodeEmojiInjectionAndLongJournalEntriesEncrypted() {
        val (dbName, db) = SyntheticQaHarness.openIsolatedDatabase(context, "qa_journals")
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_qa_jr_${SyntheticQaHarness.uniqueSuffix()}")
            val repo = SanctuaryRepository(context, atRestCipher = cipher, customDb = db)
            val hostileEntries = listOf(
                JournalEntry(id = "j1", d = "2026-12-20", m = 1, t = "", g = emptyList()),
                JournalEntry(id = "j2", d = "2026-12-20", m = 5, t = "🌱🔥 日本語 العربية Ελληνικά", g = listOf("emoji", "intl")),
                JournalEntry(id = "j3", d = "2026-12-19", m = 3, t = """<script>alert(1)</script> ' OR 1=1 -- {"__proto__":{"polluted":true}}""", g = listOf("sec")),
                JournalEntry(id = "j4", d = "2026-12-18", m = 4, t = "Line1\nLine2\tTabbed\n" + "X".repeat(6_000), g = listOf("long"))
            )
            val state = SeedDataFactory.createInitialState().copy(jr = hostileEntries)
            runBlocking {
                repo.persistFullState(state)
                val rawRow = db.sanctuaryDao().getPrimaryVaultSync()
                assertNotNull(rawRow)
                assertTrue("Vault row must be Keystore-encrypted", rawRow!!.fullStateJson.startsWith("enc_v1:"))
                assertFalse("Plaintext diary must NOT sit in SQLite", rawRow.fullStateJson.contains("polluted"))

                val loaded = repo.vaultLoadStateFlow.first()
                assertTrue(loaded is VaultLoadState.Ready)
                val parsed = (loaded as VaultLoadState.Ready).state
                assertEquals(4, parsed.jr.size)
                assertEquals(hostileEntries[1].t, parsed.jr[1].t)
                assertEquals(hostileEntries[2].t, parsed.jr[2].t)
                assertEquals(hostileEntries[3].t.length, parsed.jr[3].t.length)
            }
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun roomPersistenceRoundTripsTimeBlocksAcrossMidnightOverlapAndZeroDuration() {
        val (dbName, db) = SyntheticQaHarness.openIsolatedDatabase(context, "qa_tb")
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_qa_tb_${SyntheticQaHarness.uniqueSuffix()}")
            val repo = SanctuaryRepository(context, atRestCipher = cipher, customDb = db)
            val blocks = listOf(
                TimeBlockTask(id = "tb_0", title = "Zero min", date = "2026-12-20", scheduledTime = "00:00", estimatedDurationMinutes = 0),
                TimeBlockTask(id = "tb_1", title = "Overlap A", date = "2026-12-20", scheduledTime = "09:00", estimatedDurationMinutes = 90),
                TimeBlockTask(id = "tb_2", title = "Overlap B", date = "2026-12-20", scheduledTime = "09:30", estimatedDurationMinutes = 60),
                TimeBlockTask(id = "tb_3", title = "Late night wrap", date = "2026-12-20", scheduledTime = "23:45", estimatedDurationMinutes = 60),
                TimeBlockTask(id = "tb_4", title = "Completed block", date = "2026-12-20", scheduledTime = "14:00", estimatedDurationMinutes = 45, completed = true)
            )
            runBlocking {
                repo.persistFullState(SeedDataFactory.createInitialState().copy(timeBlocks = blocks))
                val loaded = (repo.vaultLoadStateFlow.first() as VaultLoadState.Ready).state
                assertEquals(5, loaded.timeBlocks.orEmpty().size)
                assertTrue(loaded.timeBlocks.orEmpty().any { it.id == "tb_3" && it.scheduledTime == "23:45" })
                assertTrue(loaded.timeBlocks.orEmpty().any { it.id == "tb_4" && it.completed })
            }
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun roomPersistenceRoundTripsAlertsMultiDayAlarmsAndFutureHorizonPlans() {
        val (dbName, db) = SyntheticQaHarness.openIsolatedDatabase(context, "qa_alarms")
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_qa_al_${SyntheticQaHarness.uniqueSuffix()}")
            val repo = SanctuaryRepository(context, atRestCipher = cipher, customDb = db)
            val state = SeedDataFactory.createInitialState().copy(
                rm = listOf(
                    AlertItem(id = "rm_1", n = "Water", tm = "08:30", active = true, deliveryMode = "normal"),
                    AlertItem(id = "rm_2", n = "Meds", tm = "22:00", active = true, deliveryMode = "hard")
                ),
                multiDayAlarms = listOf(
                    MultiDayAlarm(
                        id = "mda_1",
                        label = "Weekdays Standup",
                        times = listOf("09:00", "17:00"),
                        daysOfWeek = listOf(1, 2, 3, 4, 5),
                        deliveryMode = "hard",
                        enabled = true
                    )
                ),
                futureHorizonPlans = listOf(
                    FutureHorizonPlan(
                        id = "fh_1",
                        title = "Annual Checkup",
                        startDate = "2027-01-15",
                        startTime = "10:00",
                        category = "health"
                    )
                )
            )
            runBlocking {
                repo.persistFullState(state)
                val loaded = (repo.vaultLoadStateFlow.first() as VaultLoadState.Ready).state
                assertEquals(2, loaded.rm.size)
                assertEquals("hard", loaded.rm.first { it.id == "rm_2" }.deliveryMode)
                assertEquals(1, loaded.multiDayAlarms.orEmpty().size)
                assertEquals(2, loaded.multiDayAlarms.orEmpty().first().times.size)
                assertEquals(1, loaded.futureHorizonPlans.orEmpty().size)
            }
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun roomPersistenceRoundTripsRewardsLearnedItemsAndUrgeItems() {
        val (dbName, db) = SyntheticQaHarness.openIsolatedDatabase(context, "qa_misc_models")
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_qa_ms_${SyntheticQaHarness.uniqueSuffix()}")
            val repo = SanctuaryRepository(context, atRestCipher = cipher, customDb = db)
            val state = SeedDataFactory.createInitialState().copy(
                coins = 450,
                rewardShop = listOf(
                    RewardItem(id = "rw_1", title = "Matcha break", cost = 25, icon = "🍵", category = "treat")
                ),
                learnedItems = listOf(
                    LearnedItem(id = "li_1", title = "Chunking", pillarId = "learn", takeaway = "Group concepts into small patterns")
                ),
                urges = listOf(
                    UrgeItem(id = "ug_1", d = "2026-12-20", tm = "21:15", trigger = "Late fatigue", level = 7, preIntensity = 7, postIntensity = 3, choice = "delayed")
                )
            )
            runBlocking {
                repo.persistFullState(state)
                val loaded = (repo.vaultLoadStateFlow.first() as VaultLoadState.Ready).state
                assertEquals(450, loaded.coins)
                assertTrue(loaded.rewardShop.any { it.id == "rw_1" && it.cost == 25 })
                assertTrue(loaded.learnedItems.orEmpty().any { it.id == "li_1" && it.title == "Chunking" })
                assertTrue(loaded.urges.any { it.id == "ug_1" && it.postIntensity == 3 })
            }
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun backupEngineExportsAndValidatesV2AndRawStateAcrossVariations() {
        val state = SeedDataFactory.createInitialState().copy(
            coins = 999,
            jr = listOf(JournalEntry(id = "b_j1", d = "2026-12-20", m = 4, t = "Export roundtrip ✓", g = listOf("qa")))
        )
        val payload = BackupEngine.createExportPayload(state, variantId = "native", nowMs = 1_797_600_000_000L)
        val encoded = SanctuaryJson.encodeToString(payload)
        val resV2 = BackupEngine.validateAndPrepareImport(encoded, currentState = SeedDataFactory.createInitialState())
        assertTrue(resV2.error ?: "Expected v2 import valid", resV2.valid)
        assertEquals(999, resV2.parsedState?.coins)

        val rawJson = SanctuaryJson.encodeToString(state)
        val resRaw = BackupEngine.validateAndPrepareImport(rawJson, currentState = null)
        assertTrue(resRaw.error ?: "Expected raw AppState import valid", resRaw.valid)
        assertEquals(1, resRaw.parsedState?.jr?.size)
    }

    @Test
    fun backupEngineRejectsEmptyMalformedOversizedAndTamperedPayloads() {
        assertFalse(BackupEngine.validateAndPrepareImport("").valid)
        assertFalse(BackupEngine.validateAndPrepareImport("   ").valid)
        assertFalse(BackupEngine.validateAndPrepareImport("{broken_json").valid)
        assertFalse(BackupEngine.validateAndPrepareImport("[]").valid)
        assertFalse(BackupEngine.validateAndPrepareImport("null").valid)

        val valid = BackupEngine.createExportPayload(SeedDataFactory.createInitialState().copy(coins = 50))
        val validEncoded = SanctuaryJson.encodeToString(valid)
        val encoded = validEncoded.replace(""""coins":50""", """"coins":999999""")
        assertNotEquals("Tampered JSON fixture must differ from original export", validEncoded, encoded)
        val tampered = BackupEngine.validateAndPrepareImport(encoded)
        assertEquals("Tampered checksum must be flagged unverified", false, tampered.checksumVerified)
        assertEquals("Tampered checksum must set integritySource=failed", "failed", tampered.integritySource)
        val (dbName, db) = SyntheticQaHarness.openIsolatedDatabase(context, "qa_tampered_backup")
        try {
            val cipher = AndroidKeystoreJournalCipher("cairn_qa_tamper_${SyntheticQaHarness.uniqueSuffix()}")
            val repo = SanctuaryRepository(context, atRestCipher = cipher, customDb = db)
            runBlocking {
                repo.persistFullState(SeedDataFactory.createInitialState().copy(coins = 50))
                val commitResult = repo.commitValidatedImport(tampered)
                assertTrue("Tampered checksum import must be rejected by commit boundary", commitResult.isFailure)
                assertEquals(50, repo.getCurrentAppStateSync().coins)
            }
        } finally {
            db.close()
            context.deleteDatabase(dbName)
        }

        val deeplyNested = "{".repeat(80) + "}".repeat(80)
        assertFalse("Deeply nested malformed payload must be rejected", BackupEngine.validateAndPrepareImport(deeplyNested).valid)
    }

    @Test
    fun backupEngineLegacyMigrationV20ToV24PreservesData() {
        val base = SeedDataFactory.createInitialState().copy(
            v = 19,
            coins = 123,
            jr = listOf(JournalEntry(id = "mig_j", d = "2026-01-01", m = 3, t = "Keep me"))
        )
        val v20 = BackupEngine.migrateToV20(base, nowMs = 1_797_600_000_000L)
        val v21 = BackupEngine.migrateToV21(v20, nowMs = 1_797_600_000_000L)
        val v22 = BackupEngine.migrateToV22(v21)
        val v23 = BackupEngine.migrateToV23(v22)
        val v24 = BackupEngine.migrateToV24(v23)
        assertEquals(123, v24.coins)
        assertTrue(v24.jr.any { it.id == "mig_j" && it.t == "Keep me" })
    }

    @Test
    fun encryptedBackupCodecRoundTripsUnicodeEmptyAndHeavyStates() {
        val pass = "SynthPass!2026-🌱"
        listOf(
            SeedDataFactory.createInitialState().copy(jr = emptyList(), timeBlocks = emptyList()),
            SeedDataFactory.createInitialState().copy(
                coins = 777,
                jr = (0 until 25).map { JournalEntry(id = "eb_$it", d = "2026-12-20", m = (it % 5) + 1, t = "Note #$it 日本語 🔥") }
            )
        ).forEach { sample ->
            val enc = EncryptedBackupCodec.encryptBackupArchive(sample, pass, iterations = 1_500)
            val dec = EncryptedBackupCodec.decryptBackupArchive(enc, pass)
            assertTrue(dec.error ?: "Expected valid decryption", dec.valid)
            assertEquals(sample.jr.size, dec.parsedState?.jr?.size)
            assertEquals(sample.coins, dec.parsedState?.coins)
        }
    }

    @Test
    fun encryptedBackupCodecRejectsWrongPassphraseEmptyAndCorruptedHeaders() {
        val sample = SeedDataFactory.createInitialState().copy(coins = 55)
        val enc = EncryptedBackupCodec.encryptBackupArchive(sample, "correct-pass-1", iterations = 1_500)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(enc, "wrong-pass").valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(enc, "").valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive(ByteArray(0), "correct-pass-1").valid)
        assertFalse(EncryptedBackupCodec.decryptBackupArchive("not-an-archive".toByteArray(), "correct-pass-1").valid)
    }

    @Test
    fun settingsDataStorePersistsAllPreferencesAndDarkMvdPinModesAcrossReset() {
        val store = SettingsDataStore(context)
        runBlocking {
            store.setDarkMode(true)
            store.setMvdMode(true)
            store.setDefaultDeliveryMode("hard")
            store.setProfileAndTheme(userName = "QA Tester", stylePreset = "sage", avatarPath = null)
            val snap = store.getSnapshot()
            assertTrue(snap.isDarkMode == true)
            assertTrue(snap.mvdModeEnabled)
            assertEquals("hard", snap.defaultDeliveryMode)
            assertEquals("QA Tester", snap.userName)

            store.resetToDefaults(SeedDataFactory.createInitialState())
            val after = store.getSnapshot()
            assertFalse(after.isDarkMode == true)
            assertFalse(after.mvdModeEnabled)
        }
    }

    @Test
    fun pinSecurityHashVerifyAndRateLimiterCooldownVariations() {
        listOf("0000", "1234", "9876", "4826", "7319").forEach { pin ->
            val h1 = PinSecurity.hashPin(pin)
            val h2 = PinSecurity.hashPin(pin)
            assertNotEquals("Salted hashes must differ across calls", h1, h2)
            assertTrue(PinSecurity.verifyPin(pin, h1))
            assertTrue(PinSecurity.verifyPin(pin, h2))
            assertFalse(PinSecurity.verifyPin("5555".takeIf { it != pin } ?: "1111", h1))
        }
        assertFalse(PinSecurity.verifyPin("", PinSecurity.hashPin("1234")))
        assertFalse(PinSecurity.verifyPin("1234", "malformed_hash"))

        var state = PinAttemptLimiter.recordSuccess()
        assertFalse(PinAttemptLimiter.isLockedOut(state))
        repeat(4) { state = PinAttemptLimiter.recordFailure(state, nowMs = 1_000L + it) }
        assertFalse("4th wrong attempt should not yet lock", PinAttemptLimiter.isLockedOut(state, nowMs = 1_010L))
        state = PinAttemptLimiter.recordFailure(state, nowMs = 2_000L)
        assertTrue("5th wrong attempt must lock", PinAttemptLimiter.isLockedOut(state, nowMs = 2_001L))
        assertFalse("Lock must expire after cooldown", PinAttemptLimiter.isLockedOut(state, nowMs = 600_000L))
    }

    @Test
    fun xpAndStreakEngineHandlesEmptyNegativeDuplicateAndCapVariations() {
        val empty = XpAndStreakEngine.computeProgression(emptyList())
        assertEquals(1, empty.level)
        assertEquals(35, empty.totalXp)

        val dupEvents = listOf(
            EventRecord(t = 1_000L, d = "2026-12-20", n = "h1", c = 1, x = 10),
            EventRecord(t = 2_000L, d = "2026-12-20", n = "h1", c = 0, x = 0),
            EventRecord(t = 3_000L, d = "2026-12-20", n = "h1", c = -5, x = -20),
            EventRecord(t = 4_000L, d = "2026-12-20", n = "h2", c = 500, x = 250)
        )
        val prog = XpAndStreakEngine.computeProgression(dupEvents)
        assertTrue(prog.level >= 1)
        assertTrue(prog.totalXp >= 35)
    }

    @Test
    fun timeBlockingAlmanacEngineDayRhythmAndTabNormalizationVariations() {
        listOf(
            "today" to AlmanacTab.TODAY,
            "WEEK" to AlmanacTab.WEEK,
            " Month " to AlmanacTab.MONTH,
            "inbox" to AlmanacTab.INBOX,
            "review" to AlmanacTab.REVIEW,
            "unknown_tab" to AlmanacTab.TODAY,
            null to AlmanacTab.TODAY
        ).forEach { (raw, expected) ->
            assertEquals(expected, TimeBlockingAlmanacEngine.normalizeTab(raw))
        }

        val tasks = listOf(
            TimeBlockTask(
                id = "r1",
                title = "Deep",
                date = "2026-12-20",
                scheduledTime = "09:00",
                estimatedDurationMinutes = 60,
                actualDurationMinutes = 60,
                completed = true,
                category = "deep-work"
            ),
            TimeBlockTask(
                id = "r2",
                title = "Rest",
                date = "2026-12-20",
                scheduledTime = "11:00",
                estimatedDurationMinutes = 30,
                category = "rest"
            ),
            TimeBlockTask(
                id = "r3",
                title = "Fallback",
                date = "2026-12-20",
                scheduledTime = "13:00",
                estimatedDurationMinutes = 15,
                actualDurationMinutes = 0,
                completed = true,
                category = "learning"
            )
        )
        val rhythm = TimeBlockingAlmanacEngine.computeDayRhythm(tasks, "2026-12-20", TimeBlockingSettings(), CircadianConfig())
        assertTrue(rhythm.plannedMinutes >= 105)
        assertTrue(rhythm.focusedMinutes >= 75)
        assertTrue(rhythm.recoveryMinutes >= 30)
    }

    @Test
    fun todayNavigationEngineHistoryPushBackAndMetaForEveryRouteAndHub() {
        SanctuaryRoute.entries.forEach { route ->
            val meta = TodayNavigationEngine.resolveRouteMeta(route.route)
            assertTrue("Route meta title blank for ${route.route}", meta.title.isNotBlank())
        }
        GrowthHub.entries.forEach { hub ->
            val meta = TodayNavigationEngine.resolveGrowthHubMeta(hub.id)
            assertTrue("Hub meta title blank for ${hub.id}", meta.title.isNotBlank())
        }
        val home = TodayNavigationEngine.normalizeDestination(SanctuaryRoute.TODAY.route)
        val plan = TodayNavigationEngine.normalizeDestination(SanctuaryRoute.TIME_BLOCK.route)
        val grow = TodayNavigationEngine.normalizeDestination(SanctuaryRoute.GROWTH.route, GrowthHub.LAB.id)
        var history = TodayNavigationEngine.pushNavHistory(emptyList(), home, plan)
        history = TodayNavigationEngine.pushNavHistory(history, plan, grow)
        val back1 = TodayNavigationEngine.resolveBackDestination(history, grow)
        assertEquals(plan.routeId, back1.target?.routeId)
        val back2 = TodayNavigationEngine.resolveBackDestination(back1.nextHistory, plan)
        assertEquals(home.routeId, back2.target?.routeId)
    }
}
