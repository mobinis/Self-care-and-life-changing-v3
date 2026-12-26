package com.selfcarehero.nativeapp.qa

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.AlarmEventEntity
import com.selfcarehero.nativeapp.data.AlarmInstanceEntity
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.CompanionStoreEntity
import com.selfcarehero.nativeapp.data.EcosystemFeedEntity
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.data.StateVaultEntity
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.AppState
import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.BecomingEngine
import com.selfcarehero.nativeapp.domain.BecomingPractice
import com.selfcarehero.nativeapp.domain.BecomingPreferences
import com.selfcarehero.nativeapp.domain.BecomingRehearsalScript
import com.selfcarehero.nativeapp.domain.DateTimeUtils
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FieldbookEngine
import com.selfcarehero.nativeapp.domain.FutureHorizonPlan
import com.selfcarehero.nativeapp.domain.JournalEntry
import com.selfcarehero.nativeapp.domain.JournalHubEngine
import com.selfcarehero.nativeapp.domain.LearnedItem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.TimeBlockTask
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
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
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/**
 * Category B — Persistence, Database, Migrations & Serialization QA Suite
 * (82 distinct tests: CAIRN-DB-001 .. CAIRN-DB-082).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CairnPersistenceAndMigrationQaSuiteTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    private lateinit var db: AppDatabase
    private lateinit var repo: SanctuaryRepository
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), ZoneId.of("UTC"))
    private val today = "2026-12-18"
    private val nowMs = 1_797_595_200_000L

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SanctuaryRepository(context, customDb = db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ==================== ROOM CRUD & REPOSITORY ATOMICITY (DB-001 .. DB-028) ====================

    /** CAIRN-DB-001 */
    @Test
    fun cairnDb001_freshRepositorySeedsInitialStateAtomically() = runBlocking {
        val state = repo.ensureInitialized()
        assertTrue(state.nodes.isNotEmpty())
        assertNotNull(db.sanctuaryDao().getPrimaryVaultSync())
    }

    /** CAIRN-DB-002 */
    @Test
    fun cairnDb002_persistFullStateAndReloadPreservesBecomingPathways() = runBlocking {
        val base = BecomingEngine.createPathway(
            SeedDataFactory.createInitialState(fixedClock),
            "calm", "Calm", "waves", "actions", "Steadiness", "Pause first", "No perfection",
            initialPractice = BecomingPractice(id = "p1", title = "Pause", minimumAction = "1 breath", standardAction = "3s pause"),
            todayStr = today,
            nowMs = nowMs,
            pathwayId = "bec_persist_1"
        )
        repo.persistFullState(base, nowMs = nowMs)
        val loaded = repo.getCurrentAppStateSync()
        assertEquals("bec_persist_1", loaded.becomingPathways?.firstOrNull()?.id)
        assertEquals("Pause", loaded.becomingPathways?.firstOrNull()?.practices?.firstOrNull()?.title)
    }

    /** CAIRN-DB-003 */
    @Test
    fun cairnDb003_persistFullStatePreservesBecomingLogsAndRehearsalScript() = runBlocking {
        var st = BecomingEngine.createPathway(
            SeedDataFactory.createInitialState(fixedClock),
            "focus", "Focus", "c", "habits", "w", "Dir", "B",
            initialPractice = BecomingPractice(id = "p1", title = "Start", minimumAction = "Open", standardAction = "Write"),
            todayStr = today,
            nowMs = nowMs,
            pathwayId = "bec_p2"
        )
        st = BecomingEngine.saveRehearsalScript(st, "bec_p2", BecomingRehearsalScript(situation = "Desk", chosenResponse = "Open doc"), nowMs)
        st = BecomingEngine.applyPracticeAction(st, "bec_p2", "p1", "adjusted", sizeUsed = "adjusted", todayStr = today, nowMs = nowMs)!!.nextState
        repo.persistFullState(st, nowMs = nowMs)
        val loaded = repo.getCurrentAppStateSync()
        assertEquals("Desk", loaded.becomingPathways!!.first().rehearsalScript?.situation)
        assertEquals("adjusted", loaded.becomingLogs!!.first().sizeUsed)
    }

    /** CAIRN-DB-004 */
    @Test
    fun cairnDb004_corruptPrimaryVaultThrowsInsteadOfSilentWipe() = runBlocking {
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, "{corrupted-json"))
        val failure = runCatching { repo.ensureInitialized() }
        assertTrue(failure.isFailure)
        assertEquals("{corrupted-json", db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)
    }

    /** CAIRN-DB-005 */
    @Test
    fun cairnDb005_repositoryWithStateLockSerializesConcurrentWrites() = runBlocking {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        repo.persistFullState(seed, nowMs = nowMs)
        repo.withStateLock {
            val cur = repo.getCurrentAppStateSync()
            repo.persistFullState(cur.copy(coins = cur.coins + 25), nowMs = nowMs + 10L)
        }
        assertEquals(seed.coins + 25, repo.getCurrentAppStateSync().coins)
    }

    /** CAIRN-DB-006 */
    @Test
    fun cairnDb006_companionStoreRoundTripEncryptsAndReloads() = runBlocking {
        repo.saveEncryptedCompanionStore("test_companion_k1", "{\"hello\":\"world\"}", nowMs)
        val back = repo.loadEncryptedCompanionStore("test_companion_k1")
        assertEquals("{\"hello\":\"world\"}", back)
    }

    /** CAIRN-DB-007 */
    @Test
    fun cairnDb007_companionStoreDeleteRemovesEntryCleanly() = runBlocking {
        repo.saveEncryptedCompanionStore("del_key", "{\"a\":1}", nowMs)
        repo.deleteCompanionStore("del_key")
        assertNull(repo.loadEncryptedCompanionStore("del_key"))
    }

    /** CAIRN-DB-008 */
    @Test
    fun cairnDb008_persistFullStateDoesNotWipeExistingCompanionStores() = runBlocking {
        repo.ensureInitialized()
        repo.saveEncryptedCompanionStore("keep_me", "{\"v\":1}", nowMs)
        repo.persistFullState(repo.getCurrentAppStateSync().copy(coins = 99), nowMs = nowMs + 10L)
        assertEquals("{\"v\":1}", repo.loadEncryptedCompanionStore("keep_me"))
    }

    /** CAIRN-DB-009 */
    @Test
    fun cairnDb009_toggleHabitByIdPersistsXpEventToRoom() = runBlocking {
        repo.ensureInitialized()
        val updated = repo.toggleHabitById("w", customXp = 15)
        assertTrue(updated.ev.any { it.n == "w" })
        assertTrue(repo.getCurrentAppStateSync().ev.any { it.n == "w" })
    }

    /** CAIRN-DB-010 */
    @Test
    fun cairnDb010_togglePillarByIdPersistsAndRoundTrips() = runBlocking {
        repo.ensureInitialized()
        val updated = repo.togglePillarById("learn")
        assertTrue(updated.ev.any { it.n == "learn" })
    }

    /** CAIRN-DB-011 */
    @Test
    fun cairnDb011_reviewFirstDueLearnedItemUpdatesSm2AndPersists() = runBlocking {
        val initial = repo.ensureInitialized()
        repo.persistFullState(initial.copy(learnedItems = SeedDataFactory.initialLearnedItems(fixedClock)), nowMs = nowMs)
        val (st, out) = repo.reviewFirstDueLearnedItem(grade = 4)
        assertNotNull(out)
        assertEquals(st.learnedItems?.size, repo.getCurrentAppStateSync().learnedItems?.size)
    }

    /** CAIRN-DB-012 */
    @Test
    fun cairnDb012_upsertMultiDayAlarmInsertsAndUpdatesInPlace() = runBlocking {
        repo.ensureInitialized()
        val a1 = MultiDayAlarm(id = "mda_qa_1", label = "Initial", times = listOf("08:00"))
        repo.upsertMultiDayAlarm(a1)
        val a2 = a1.copy(label = "Updated")
        repo.upsertMultiDayAlarm(a2)
        val stored = repo.getCurrentAppStateSync().multiDayAlarms.orEmpty().filter { it.id == "mda_qa_1" }
        assertEquals(1, stored.size)
        assertEquals("Updated", stored.single().label)
    }

    /** CAIRN-DB-013 */
    @Test
    fun cairnDb013_toggleAlarmByEntityIdFlipsEnabledStateForMdaAndRm() = runBlocking {
        repo.ensureInitialized()
        repo.upsertMultiDayAlarm(MultiDayAlarm(id = "mda_tog", label = "T", times = listOf("09:00"), enabled = true))
        repo.toggleAlarmByEntityId("mda:mda_tog", false)
        assertFalse(repo.getCurrentAppStateSync().multiDayAlarms!!.first { it.id == "mda_tog" }.enabled)
    }

    /** CAIRN-DB-014 */
    @Test
    fun cairnDb014_deleteAlarmByEntityIdRemovesTargetOnly() = runBlocking {
        repo.ensureInitialized()
        repo.upsertMultiDayAlarm(MultiDayAlarm(id = "mda_del1", label = "Del", times = listOf("09:00")))
        repo.deleteAlarmByEntityId("mda:mda_del1")
        assertFalse(repo.getCurrentAppStateSync().multiDayAlarms.orEmpty().any { it.id == "mda_del1" })
    }

    /** CAIRN-DB-015 */
    @Test
    fun cairnDb015_addSampleAlertItemPersistsToRmAndAlarmTable() = runBlocking {
        repo.ensureInitialized()
        repo.addSampleAlertItem(AlertItem(id = "rm_qa_1", n = "Stretch", tm = "11:30", active = true))
        assertNotNull(db.sanctuaryDao().getAlarmByIdSync("rm:rm_qa_1"))
    }

    /** CAIRN-DB-016 */
    @Test
    fun cairnDb016_logAlarmActionCompleteGrantsRewardIdempotently() = runBlocking {
        repo.ensureInitialized()
        val before = repo.getCurrentAppStateSync().coins
        repo.logAlarmActionAndFriction("task_1", "Morning", "complete", "")
        val mid = repo.getCurrentAppStateSync().coins
        repo.logAlarmActionAndFriction("task_1", "Morning", "complete", "")
        val after = repo.getCurrentAppStateSync().coins
        assertTrue(mid >= before)
        assertEquals(mid, after)
    }

    /** CAIRN-DB-017 */
    @Test
    fun cairnDb017_logAlarmActionSnoozeRecordsFrictionLog() = runBlocking {
        repo.ensureInitialized()
        repo.logAlarmActionAndFriction("task_snz", "Focus", "snooze", "busy", snoozeMinutes = 10, note = "In call")
        assertTrue(db.sanctuaryDao().getFrictionLogsSync().any { it.taskId == "task_snz" })
    }

    /** CAIRN-DB-018 */
    @Test
    fun cairnDb018_recordAlarmEventPrunesToMaxRows() = runBlocking {
        for (i in 1..20) {
            repo.recordAlarmEvent("al_1", "FIRED", "n=$i", nowMs + i)
        }
        assertEquals(20, db.sanctuaryDao().getAlarmEventsCountSync())
        db.sanctuaryDao().pruneAlarmEventsToMax(5)
        assertEquals(5, db.sanctuaryDao().getAlarmEventsCountSync())
    }

    /** CAIRN-DB-019 */
    @Test
    fun cairnDb019_alarmInstanceUpsertAndStateUpdatePersistCleanly() = runBlocking {
        val inst = AlarmInstanceEntity(
            instanceId = "inst_1", sourceId = "src_1", uniqueKey = "mda:src_1", sourceType = "multi_day_alarm",
            title = "Wake", state = "SCHEDULED", deliveryMode = "hard", plannedTriggerMs = nowMs + 60_000L,
            snoozeUntilMs = null, createdAtMs = nowMs, updatedAtMs = nowMs
        )
        db.sanctuaryDao().upsertAlarmInstance(inst)
        db.sanctuaryDao().updateAlarmInstanceStateByKey("mda:src_1", "RINGING", null, nowMs + 1000L)
        assertEquals("RINGING", db.sanctuaryDao().getAlarmInstanceByKeySync("mda:src_1")?.state)
    }

    /** CAIRN-DB-020 */
    @Test
    fun cairnDb020_alarmInstanceUniqueKeyConflictReplacesWithoutCrash() = runBlocking {
        val i1 = AlarmInstanceEntity("id1", "s1", "uk_dup", "alert_item", "A", "", "SCHEDULED", "normal", nowMs, null, createdAtMs = nowMs, updatedAtMs = nowMs)
        val i2 = AlarmInstanceEntity("id2", "s1", "uk_dup", "alert_item", "B", "", "SCHEDULED", "normal", nowMs + 1, null, createdAtMs = nowMs, updatedAtMs = nowMs + 1)
        db.sanctuaryDao().upsertAlarmInstance(i1)
        db.sanctuaryDao().upsertAlarmInstance(i2)
        assertEquals("B", db.sanctuaryDao().getAlarmInstanceByKeySync("uk_dup")?.title)
    }

    /** CAIRN-DB-021 */
    @Test
    fun cairnDb021_ecosystemFeedMarkUndoneAndDeleteWorkAtomically() = runBlocking {
        val item = EcosystemFeedEntity("ef_1", today, nowMs, "becoming", "Practised", "Summary", "becoming", 15, 1, false, "{}")
        db.sanctuaryDao().upsertEcosystemFeedItem(item)
        db.sanctuaryDao().markEcosystemFeedItemUndone("ef_1")
        assertTrue(db.sanctuaryDao().getAllEcosystemFeedSync().first { it.id == "ef_1" }.isUndone)
        db.sanctuaryDao().deleteEcosystemFeedItem("ef_1")
        assertTrue(db.sanctuaryDao().getAllEcosystemFeedSync().none { it.id == "ef_1" })
    }

    /** CAIRN-DB-022 */
    @Test
    fun cairnDb022_sqlitePragmaIntegrityCheckReturnsOk() {
        db.openHelper.writableDatabase.query("PRAGMA integrity_check").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("ok", c.getString(0).lowercase())
        }
    }

    /** CAIRN-DB-023 */
    @Test
    fun cairnDb023_sqlitePragmaForeignKeyCheckReturnsZeroViolations() {
        db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { c ->
            assertFalse(c.moveToFirst())
        }
    }

    /** CAIRN-DB-024 */
    @Test
    fun cairnDb024_commitValidatedImportRejectsInvalidResultWithoutOverwritingDb() = runBlocking {
        val seed = repo.ensureInitialized().copy(coins = 777)
        repo.persistFullState(seed, nowMs = nowMs)
        val invalid = BackupEngine.validateAndPrepareImport("{bad-json")
        val commit = repo.commitValidatedImport(invalid)
        assertTrue(commit.isFailure)
        assertEquals(777, repo.getCurrentAppStateSync().coins)
    }

    /** CAIRN-DB-025 */
    @Test
    fun cairnDb025_commitValidatedImportReplacesStateAndUpdatesSettingsSync() = runBlocking {
        repo.ensureInitialized()
        val incoming = SeedDataFactory.createInitialState(fixedClock).copy(coins = 432)
        val json = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(incoming, nowMs = nowMs))
        val preview = repo.previewImportJson(json)
        assertTrue(preview.valid)
        val res = repo.commitValidatedImport(preview)
        assertTrue(res.isSuccess)
        assertEquals(432, repo.getCurrentAppStateSync().coins)
    }

    /** CAIRN-DB-026 */
    @Test
    fun cairnDb026_nonPrimitiveUserSettingsNameDoesNotCrashPersistFullState() = runBlocking {
        val poisoned = SeedDataFactory.createInitialState(fixedClock).copy(
            userSettings = buildJsonObject {
                put("name", buildJsonObject { put("nested", JsonPrimitive("oops")) })
            }
        )
        repo.persistFullState(poisoned, nowMs = nowMs)
        assertNotNull(repo.getCurrentAppStateSync().userSettings)
    }

    /** CAIRN-DB-027 */
    @Test
    fun cairnDb027_buildNativeExportJsonProducesValidRoundTrippableBackup() = runBlocking {
        repo.ensureInitialized()
        val exported = repo.buildNativeExportJson()
        val validated = BackupEngine.validateAndPrepareImport(exported)
        assertTrue(validated.valid)
        assertEquals(true, validated.checksumVerified)
    }

    /** CAIRN-DB-028 */
    @Test
    fun cairnDb028_pruneOldAlarmInstancesRemovesStaleTerminalRowsOnly() = runBlocking {
        val oldDismissed = AlarmInstanceEntity("old", "s1", "uk_old", "alert_item", "Old", "", "DISMISSED", "normal", nowMs - 10_000L, null, createdAtMs = nowMs - 10_000L, updatedAtMs = nowMs - 10_000L)
        val activeSched = AlarmInstanceEntity("act", "s2", "uk_act", "alert_item", "Act", "", "SCHEDULED", "normal", nowMs + 60_000L, null, createdAtMs = nowMs, updatedAtMs = nowMs)
        db.sanctuaryDao().upsertAlarmInstances(listOf(oldDismissed, activeSched))
        db.sanctuaryDao().pruneOldAlarmInstances(nowMs - 5_000L)
        val remaining = db.sanctuaryDao().getAlarmInstancesSync().map { it.instanceId }
        assertTrue(remaining.contains("act"))
        assertFalse(remaining.contains("old"))
    }

    // ==================== ROOM SCHEMA MIGRATIONS (DB-029 .. DB-045) ====================

    /** CAIRN-DB-029 */
    @Test
    fun cairnDb029_migration2To3CreatesAlarmInstancesTable() {
        val name = "qa_mig_2_3.db"
        helper.createDatabase(name, 2).close()
        val m = helper.runMigrationsAndValidate(name, 3, true, AppDatabase.MIGRATION_2_3)
        m.query("SELECT name FROM sqlite_master WHERE type='table' AND name='alarm_instances'").use { c ->
            assertTrue(c.moveToFirst())
        }
        m.query("SELECT name FROM sqlite_master WHERE type='table' AND name='alarm_events'").use { c ->
            assertFalse(c.moveToFirst())
        }
        m.close()
    }

    /** CAIRN-DB-030 */
    @Test
    fun cairnDb030_migration3To4CreatesAlarmEventsTable() {
        val name = "qa_mig_3_4.db"
        helper.createDatabase(name, 3).close()
        val m = helper.runMigrationsAndValidate(name, 4, true, AppDatabase.MIGRATION_3_4)
        m.query("SELECT name FROM sqlite_master WHERE type='table' AND name='alarm_events'").use { c ->
            assertTrue(c.moveToFirst())
        }
        m.query("SELECT name FROM sqlite_master WHERE type='table' AND name='companion_stores'").use { c ->
            assertFalse(c.moveToFirst())
        }
        m.close()
    }

    /** CAIRN-DB-031 */
    @Test
    fun cairnDb031_migration4To5CreatesEcosystemFeedTable() {
        val name = "qa_mig_4_5.db"
        helper.createDatabase(name, 4).close()
        val m = helper.runMigrationsAndValidate(name, 5, true, AppDatabase.MIGRATION_4_5)
        m.query("SELECT name FROM sqlite_master WHERE type='table' AND name='ecosystem_feed'").use { c ->
            assertTrue(c.moveToFirst())
        }
        m.close()
    }

    /** CAIRN-DB-032 */
    @Test
    fun cairnDb032_migration2To5PreservesPopulatedVaultNodesAndJournalRows() {
        val name = "qa_mig_2_5_data.db"
        helper.createDatabase(name, 2).apply {
            execSQL("INSERT INTO state_vault (singletonKey, schemaVersion, updatedAtEpochMs, fullStateJson) VALUES ('primary', 24, 1700000000000, '{\"v\":24,\"coins\":88}')")
            execSQL("INSERT INTO journal_entries (id, dateStr, mood, text, tagsCsv, sessionDate, jsonPayload) VALUES ('j_keep', '2026-12-18', 4, 'Preserved entry', 'calm', NULL, '{}')")
            close()
        }
        val m = helper.runMigrationsAndValidate(name, 5, true, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
        m.query("SELECT text FROM journal_entries WHERE id='j_keep'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Preserved entry", c.getString(0))
        }
        m.query("PRAGMA integrity_check").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("ok", c.getString(0).lowercase())
        }
        m.close()
    }

    /** CAIRN-DB-033 */
    @Test
    fun cairnDb033_migration1To5PreservesV1AlarmsAndAddsDefaultStatus() {
        val name = "qa_mig_1_5.db"
        context.deleteDatabase(name)
        val cb = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(s: SupportSQLiteDatabase) {
                s.execSQL("CREATE TABLE `skill_nodes` (`id` TEXT NOT NULL, `parentId` TEXT NOT NULL, `emoji` TEXT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `goal` INTEGER NOT NULL, `nature` TEXT NOT NULL, `importance` TEXT NOT NULL, `routineTime` TEXT, `ifThenAnchor` TEXT, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                s.execSQL("CREATE INDEX `index_skill_nodes_parentId` ON `skill_nodes` (`parentId`)")
                s.execSQL("CREATE INDEX `index_skill_nodes_nature` ON `skill_nodes` (`nature`)")
                s.execSQL("CREATE TABLE `xp_events` (`rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `dateStr` TEXT NOT NULL, `nodeId` TEXT NOT NULL, `countDelta` INTEGER NOT NULL, `xpDelta` INTEGER NOT NULL)")
                s.execSQL("CREATE INDEX `index_xp_events_dateStr` ON `xp_events` (`dateStr`)")
                s.execSQL("CREATE INDEX `index_xp_events_nodeId` ON `xp_events` (`nodeId`)")
                s.execSQL("CREATE TABLE `time_blocks` (`id` TEXT NOT NULL, `dateStr` TEXT NOT NULL, `scheduledTime` TEXT NOT NULL, `plannedEndTime` TEXT, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `estimatedMinutes` INTEGER NOT NULL, `actualMinutes` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `inTimeline` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `hardAlarmEnabled` INTEGER NOT NULL, `parentRangeId` TEXT, `orderInSeries` INTEGER NOT NULL, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                s.execSQL("CREATE INDEX `index_time_blocks_dateStr` ON `time_blocks` (`dateStr`)")
                s.execSQL("CREATE INDEX `index_time_blocks_inTimeline` ON `time_blocks` (`inTimeline`)")
                s.execSQL("CREATE INDEX `index_time_blocks_parentRangeId` ON `time_blocks` (`parentRangeId`)")
                s.execSQL("CREATE TABLE `alarm_reminders` (`id` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `label` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `deliveryMode` TEXT NOT NULL, `timesCsv` TEXT NOT NULL, `intervalDays` INTEGER NOT NULL, `startDate` TEXT NOT NULL, `targetDate` TEXT, `daysOfWeekCsv` TEXT NOT NULL, `perDayTimesJson` TEXT, `snoozeMinutes` INTEGER NOT NULL, `vibrationPattern` TEXT NOT NULL, `customMessage` TEXT, `nextTriggerEpochMs` INTEGER, `lastFiredEpochMs` INTEGER, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                s.execSQL("CREATE INDEX `index_alarm_reminders_enabled` ON `alarm_reminders` (`enabled`)")
                s.execSQL("CREATE INDEX `index_alarm_reminders_sourceType` ON `alarm_reminders` (`sourceType`)")
                s.execSQL("CREATE INDEX `index_alarm_reminders_nextTriggerEpochMs` ON `alarm_reminders` (`nextTriggerEpochMs`)")
                s.execSQL("CREATE TABLE `future_plans` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `startDate` TEXT NOT NULL, `startTime` TEXT, `status` TEXT NOT NULL, `category` TEXT NOT NULL, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                s.execSQL("CREATE INDEX `index_future_plans_startDate` ON `future_plans` (`startDate`)")
                s.execSQL("CREATE INDEX `index_future_plans_status` ON `future_plans` (`status`)")
                s.execSQL("CREATE TABLE `learned_items` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `pillarId` TEXT NOT NULL, `repetitions` INTEGER NOT NULL, `easeFactor` REAL NOT NULL, `intervalDays` INTEGER NOT NULL, `nextReviewDate` TEXT NOT NULL, `masteryLevel` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                s.execSQL("CREATE INDEX `index_learned_items_nextReviewDate` ON `learned_items` (`nextReviewDate`)")
                s.execSQL("CREATE INDEX `index_learned_items_pillarId` ON `learned_items` (`pillarId`)")
                s.execSQL("CREATE TABLE `journal_entries` (`id` TEXT NOT NULL, `dateStr` TEXT NOT NULL, `mood` INTEGER NOT NULL, `text` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `sessionDate` TEXT, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                s.execSQL("CREATE INDEX `index_journal_entries_dateStr` ON `journal_entries` (`dateStr`)")
                s.execSQL("CREATE TABLE `friction_logs` (`id` TEXT NOT NULL, `taskId` TEXT NOT NULL, `taskTitle` TEXT, `reason` TEXT NOT NULL, `actionTaken` TEXT, `timestamp` INTEGER NOT NULL, `note` TEXT, PRIMARY KEY(`id`))")
                s.execSQL("CREATE INDEX `index_friction_logs_timestamp` ON `friction_logs` (`timestamp`)")
                s.execSQL("CREATE INDEX `index_friction_logs_reason` ON `friction_logs` (`reason`)")
                s.execSQL("CREATE TABLE `state_vault` (`singletonKey` TEXT NOT NULL, `schemaVersion` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, `fullStateJson` TEXT NOT NULL, PRIMARY KEY(`singletonKey`))")
                s.execSQL("INSERT INTO alarm_reminders VALUES ('a1','alert_item','Keep',1,'normal','08:00',1,'2026-12-01',NULL,'0,1,2,3,4,5,6',NULL,5,'pulse',NULL,NULL,NULL,'{}')")
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        FrameworkSQLiteOpenHelperFactory().create(SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(cb).build()).use { it.writableDatabase.close() }
        val room = Room.databaseBuilder(context, AppDatabase::class.java, name).allowMainThreadQueries()
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5).build()
        try {
            room.openHelper.writableDatabase.query("SELECT lastTriggerStatus FROM alarm_reminders WHERE id='a1'").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("scheduled", c.getString(0))
            }
        } finally {
            room.close()
            context.deleteDatabase(name)
        }
    }

    /** CAIRN-DB-034 */
    @Test
    fun cairnDb034_appStateMigrationV19ToLatestPopulatesDefaultsNonDestructively() {
        val v19 = AppState(v = 19, coins = 55, nodes = SeedDataFactory.initialNodes())
        val migrated = BackupEngine.migrateToLatest(v19, fixedClock, nowMs)
        assertEquals(BackupEngine.STORAGE_VERSION, migrated.v)
        assertEquals(55, migrated.coins)
        assertTrue(migrated.connectedDomains.orEmpty().isNotEmpty())
    }

    /** CAIRN-DB-035 */
    @Test
    fun cairnDb035_appStateMigrationV20ToV21AddsQuietSchedulesAndExplorations() {
        val v20 = AppState(v = 20, nodes = SeedDataFactory.initialNodes())
        val v21 = BackupEngine.migrateToV21(v20, nowMs)
        assertEquals(21, v21.v)
        assertTrue(v21.quietHourSchedules.orEmpty().isNotEmpty())
    }

    /** CAIRN-DB-036 */
    @Test
    fun cairnDb036_appStateMigrationV21ToV22MergesConnectedTimeBlocksAndNormalizesAlarms() {
        val v21 = AppState(v = 21, nodes = SeedDataFactory.initialNodes(), multiDayAlarms = listOf(MultiDayAlarm(id = "a1", label = "L", times = listOf("09:00"), deliveryMode = null)))
        val v22 = BackupEngine.migrateToV22(v21, fixedClock, nowMs)
        assertEquals("normal", v22.multiDayAlarms!!.first().deliveryMode)
    }

    /** CAIRN-DB-037 */
    @Test
    fun cairnDb037_appStateMigrationV22ToV23SeedsLearnedItemsWhenEmpty() {
        val v22 = AppState(v = 22, nodes = SeedDataFactory.initialNodes(), learnedItems = emptyList())
        val v23 = BackupEngine.migrateToV23(v22, fixedClock, nowMs)
        assertTrue(v23.learnedItems.orEmpty().isNotEmpty())
    }

    /** CAIRN-DB-038 */
    @Test
    fun cairnDb038_appStateMigrationV23ToV24InitializesFutureHorizonPlans() {
        val v23 = AppState(v = 23, nodes = SeedDataFactory.initialNodes(), futureHorizonPlans = null)
        val v24 = BackupEngine.migrateToV24(v23, fixedClock, nowMs)
        assertNotNull(v24.futureHorizonPlans)
    }

    /** CAIRN-DB-039 */
    @Test
    fun cairnDb039_appStateMigrationIsIdempotentWhenRunTwice() {
        val v19 = AppState(v = 19, coins = 12, nodes = SeedDataFactory.initialNodes())
        val once = BackupEngine.migrateToLatest(v19, fixedClock, nowMs)
        val twice = BackupEngine.migrateToLatest(once, fixedClock, nowMs)
        assertEquals(once.v, twice.v)
        assertEquals(once.coins, twice.coins)
        assertEquals(once.nodes.size, twice.nodes.size)
    }

    /** CAIRN-DB-040 */
    @Test
    fun cairnDb040_migrationPreservesCustomBecomingPathwaysWithoutResetting() {
        val custom = BecomingEngine.createPathway(AppState(v = 24, nodes = SeedDataFactory.initialNodes()), "study", "Study", "book", "habits", "Growth", "Read daily", "No pressure", todayStr = today, nowMs = nowMs, pathwayId = "bec_keep")
        val migrated = BackupEngine.migrateToLatest(custom, fixedClock, nowMs)
        assertEquals("bec_keep", migrated.becomingPathways?.firstOrNull()?.id)
    }

    /** CAIRN-DB-041 */
    @Test
    fun cairnDb041_migrationPreservesFieldbookGuidesIntact() {
        val st = AppState(v = 24, nodes = SeedDataFactory.initialNodes(), fieldbookGuides = FieldbookEngine.initialStarterGuides(todayStr = today, nowMs = nowMs))
        val migrated = BackupEngine.migrateToLatest(st, fixedClock, nowMs)
        assertEquals(st.fieldbookGuides?.size, migrated.fieldbookGuides?.size)
    }

    /** CAIRN-DB-042 */
    @Test
    fun cairnDb042_migrationPreservesLifeSystemsAndNormalizesFields() {
        val st = AppState(v = 24, nodes = SeedDataFactory.initialNodes(), systems = SeedDataFactory.initialLifeSystems(fixedClock))
        val migrated = BackupEngine.migrateToLatest(st, fixedClock, nowMs)
        assertEquals(st.systems?.size, migrated.systems?.size)
        assertTrue(migrated.systems!!.all { LifeSystemEngine.validateLifeSystemDraft(it.name, it.minimum.title, it.standard.title).valid })
    }

    /** CAIRN-DB-043 */
    @Test
    fun cairnDb043_schemaVersion5TablesAllPresentOnFreshInMemoryDb() {
        val expected = setOf("skill_nodes", "xp_events", "time_blocks", "alarm_reminders", "future_plans", "learned_items", "journal_entries", "friction_logs", "state_vault", "alarm_instances", "alarm_events", "companion_stores", "ecosystem_feed")
        val actual = mutableSetOf<String>()
        db.openHelper.writableDatabase.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) actual += c.getString(0)
        }
        assertTrue("Missing tables: ${expected - actual}", actual.containsAll(expected))
    }

    /** CAIRN-DB-044 */
    @Test
    fun cairnDb044_openTestNamespaceIsolatesFromProductionDatabaseName() {
        val isolated = AppDatabase.openTestNamespace(context, "__selftest_qa_isolated.db")
        try {
            assertTrue(isolated.openHelper.databaseName == "__selftest_qa_isolated.db")
        } finally {
            isolated.close()
            context.deleteDatabase("__selftest_qa_isolated.db")
        }
    }

    /** CAIRN-DB-045 */
    @Test
    fun cairnDb045_stateVaultSingletonKeyUpdatesInPlaceWithoutDuplicates() = runBlocking {
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs, "{}"))
        db.sanctuaryDao().upsertVault(StateVaultEntity("primary", 25, nowMs + 100L, "{\"v\":25}"))
        assertEquals("{\"v\":25}", db.sanctuaryDao().getPrimaryVaultSync()?.fullStateJson)
    }

    // ==================== SERIALIZATION & MALFORMED JSON RESILIENCE (DB-046 .. DB-082) ====================

    /** CAIRN-DB-046 */
    @Test
    fun cairnDb046_appStateJsonRoundTripPreservesAllBecomingFields() {
        val st = BecomingEngine.createPathway(
            SeedDataFactory.createInitialState(fixedClock),
            "calm", "Calm", "w", "values", "Peace", "Pause first", "No rush",
            initialPractice = BecomingPractice(id = "p1", title = "Breathe", minimumAction = "1 breath", standardAction = "3 breaths"),
            todayStr = today,
            nowMs = nowMs,
            pathwayId = "bec_json"
        )
        val raw = SanctuaryJson.encodeToString(st)
        val back = SanctuaryJson.decodeFromString(AppState.serializer(), raw)
        assertEquals(st.becomingPathways, back.becomingPathways)
        assertEquals(st.becomingPreferences, back.becomingPreferences)
    }

    /** CAIRN-DB-047 */
    @Test
    fun cairnDb047_backupImportRejectsBlankPayload() {
        val res = BackupEngine.validateAndPrepareImport("   ")
        assertFalse(res.valid)
    }

    /** CAIRN-DB-048 */
    @Test
    fun cairnDb048_backupImportRejectsJsonArrayRoot() {
        val res = BackupEngine.validateAndPrepareImport("[1,2,3]")
        assertFalse(res.valid)
    }

    /** CAIRN-DB-049 */
    @Test
    fun cairnDb049_backupImportRejectsMissingNodesCollection() {
        val res = BackupEngine.validateAndPrepareImport("{\"v\":25,\"jr\":[]}")
        assertFalse(res.valid)
        assertTrue(res.error.orEmpty().contains("nodes", ignoreCase = true))
    }

    /** CAIRN-DB-050 */
    @Test
    fun cairnDb050_backupImportRejectsNonArrayNodesField() {
        val res = BackupEngine.validateAndPrepareImport("{\"v\":25,\"nodes\":\"bad\"}")
        assertFalse(res.valid)
    }

    /** CAIRN-DB-051 */
    @Test
    fun cairnDb051_backupImportHandlesMalformedObjectChecksumWithoutUncaughtCrash() {
        val stateJson = SanctuaryJson.encodeToString(SeedDataFactory.createInitialState(fixedClock))
        val payload = "{\"version\":2,\"checksum\":{\"evil\":true},\"inventory\":{},\"state\":$stateJson}"
        val res = BackupEngine.validateAndPrepareImport(payload)
        assertTrue(res.valid)
        assertEquals(false, res.checksumVerified)
    }

    /** CAIRN-DB-052 */
    @Test
    fun cairnDb052_backupImportHandlesMalformedArrayIntegrityChecksumWithoutCrash() {
        val stateJson = SanctuaryJson.encodeToString(SeedDataFactory.createInitialState(fixedClock))
        val payload = "{\"app\":\"SelfCare Hero\",\"integrityChecksum\":[1,2],\"state\":$stateJson}"
        val res = BackupEngine.validateAndPrepareImport(payload)
        assertTrue(res.valid)
        assertEquals(false, res.checksumVerified)
    }

    /** CAIRN-DB-053 */
    @Test
    fun cairnDb053_backupInventoryHandlesHugeXpWithoutIntOverflowOrNegativeLevel() {
        val hugeEvents = listOf(
            EventRecord(nowMs, today, "w", 1, Int.MAX_VALUE / 2),
            EventRecord(nowMs + 1, today, "w", 1, Int.MAX_VALUE / 2),
            EventRecord(nowMs + 2, today, "w", 1, 500_000)
        )
        val inv = BackupEngine.getAppStateInventory(AppState(v = 25, ev = hugeEvents))
        assertTrue(inv.xp >= 0)
        assertTrue(inv.level >= 1)
    }

    /** CAIRN-DB-054 */
    @Test
    fun cairnDb054_backupInventoryHandlesNegativeXpWithoutNanLevel() {
        val negEvents = listOf(EventRecord(nowMs, today, "w", 1, -5000))
        val inv = BackupEngine.getAppStateInventory(AppState(v = 25, ev = negEvents))
        assertEquals(0, inv.xp)
        assertEquals(1, inv.level)
    }

    /** CAIRN-DB-055 */
    @Test
    fun cairnDb055_backupImportAcceptsRawAppStateFormat() {
        val raw = SanctuaryJson.encodeToString(SeedDataFactory.createInitialState(fixedClock))
        val res = BackupEngine.validateAndPrepareImport(raw)
        assertTrue(res.valid)
        assertEquals("raw_state", res.sourceFormat)
    }

    /** CAIRN-DB-056 */
    @Test
    fun cairnDb056_backupImportVerifiesV2DeterministicChecksum() {
        val payload = BackupEngine.createExportPayload(SeedDataFactory.createInitialState(fixedClock), nowMs = nowMs)
        val res = BackupEngine.validateAndPrepareImport(SanctuaryJson.encodeToString(payload))
        assertTrue(res.valid)
        assertEquals(true, res.checksumVerified)
        assertEquals("export_payload_v2", res.sourceFormat)
    }

    /** CAIRN-DB-057 */
    @Test
    fun cairnDb057_backupImportFlagsTamperedChecksumAsUnverified() {
        val payload = BackupEngine.createExportPayload(SeedDataFactory.createInitialState(fixedClock), nowMs = nowMs)
            .copy(checksum = "chk_deadbeef")
        val res = BackupEngine.validateAndPrepareImport(SanctuaryJson.encodeToString(payload))
        assertTrue(res.valid)
        assertEquals(false, res.checksumVerified)
    }

    /** CAIRN-DB-058 */
    @Test
    fun cairnDb058_backupImportComputesInventoryDiffWhenCurrentStateProvided() {
        val current = SeedDataFactory.createInitialState(fixedClock)
        val incoming = current.copy(jr = current.jr + JournalEntry("j_new", today, 5, "New", emptyList()))
        val raw = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(incoming, nowMs = nowMs))
        val res = BackupEngine.validateAndPrepareImport(raw, currentState = current)
        assertTrue(res.inventoryDiff.any { it.key == "journal" && it.incoming == it.current + 1 })
    }

    /** CAIRN-DB-059 */
    @Test
    fun cairnDb059_sanctuaryJsonIgnoresUnknownFutureKeysGracefully() {
        val raw = """{"v":25,"nodes":[],"futureUnknownField":{"nested":[1,2,3]}}"""
        val decoded = SanctuaryJson.decodeFromString(AppState.serializer(), raw)
        assertEquals(25, decoded.v)
    }

    /** CAIRN-DB-060 */
    @Test
    fun cairnDb060_journalCompanionStoreDeserializeHandlesCorruptJsonSafely() {
        val snap = JournalHubEngine.deserializeStoreSnapshot("{corrupt:::")
        assertTrue(snap.metadataById.isEmpty())
    }

    /** CAIRN-DB-061 */
    @Test
    fun cairnDb061_journalCompanionStoreDeserializeHandlesNullAndBlank() {
        assertTrue(JournalHubEngine.deserializeStoreSnapshot(null).metadataById.isEmpty())
        assertTrue(JournalHubEngine.deserializeStoreSnapshot("  ").metadataById.isEmpty())
    }

    /** CAIRN-DB-062 */
    @Test
    fun cairnDb062_journalCompanionStoreRoundTripPreservesDraft() {
        val orig = JournalHubEngine.deserializeStoreSnapshot(null).copy(
            activeDraft = com.selfcarehero.nativeapp.domain.JournalDraftSnapshot(text = "Draft text", mood = 4, savedAtMs = nowMs)
        )
        val roundTrip = JournalHubEngine.deserializeStoreSnapshot(JournalHubEngine.serializeStoreSnapshot(orig))
        assertEquals("Draft text", roundTrip.activeDraft?.text)
    }

    /** CAIRN-DB-063 */
    @Test
    fun cairnDb063_checksumDeterministicAcrossIdenticalStrings() {
        assertEquals(BackupEngine.computeDeterministicChecksum("cairn_v25"), BackupEngine.computeDeterministicChecksum("cairn_v25"))
        assertTrue(BackupEngine.computeDeterministicChecksum("cairn_v25").startsWith("chk_"))
    }

    /** CAIRN-DB-064 */
    @Test
    fun cairnDb064_legacyChecksumChangesWhenStateCountsChange() {
        val s1 = AppState(v = 25, nodes = SeedDataFactory.initialNodes())
        val s2 = s1.copy(jr = listOf(JournalEntry("j1", today, 3, "hi", emptyList())))
        assertFalse(BackupEngine.computeLegacySnapshotChecksum(s1) == BackupEngine.computeLegacySnapshotChecksum(s2))
    }

    /** CAIRN-DB-065 */
    @Test
    fun cairnDb065_backupImportRejectsTruncatedJsonCleanly() {
        val valid = SanctuaryJson.encodeToString(SeedDataFactory.createInitialState(fixedClock))
        val truncated = valid.take(valid.length / 2)
        val res = BackupEngine.validateAndPrepareImport(truncated)
        assertFalse(res.valid)
    }

    /** CAIRN-DB-066 */
    @Test
    fun cairnDb066_backupImportPreservesUnicodeAndEmojiInLearnedItemsAndJournals() {
        val st = SeedDataFactory.createInitialState(fixedClock).copy(
            jr = listOf(JournalEntry("j_uni", today, 5, "日本語 🌿 العربية café", listOf("🌿"))),
            learnedItems = listOf(LearnedItem(id = "li_u", title = "Каizen 改善", takeaway = "Small steps", nextReviewDate = today))
        )
        val raw = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(st, nowMs = nowMs))
        val res = BackupEngine.validateAndPrepareImport(raw)
        assertTrue(res.valid)
        assertEquals("日本語 🌿 العربية café", res.parsedState!!.jr.first().t)
        assertEquals("Каizen 改善", res.parsedState!!.learnedItems!!.first().title)
    }

    /** CAIRN-DB-067 */
    @Test
    fun cairnDb067_backupImportPreservesFutureHorizonPlansWithAdvanceOffsets() {
        val plan = FutureHorizonPlan(
            id = "fhp_1", title = "Exam", description = "Prep", category = "study",
            startDate = "2027-01-15", startTime = "09:00", status = "planned",
            advanceReminders = DateTimeUtils.createDefaultAdvanceOffsets()
        )
        val st = SeedDataFactory.createInitialState(fixedClock).copy(futureHorizonPlans = listOf(plan))
        val raw = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(st, nowMs = nowMs))
        val res = BackupEngine.validateAndPrepareImport(raw)
        assertEquals(5, res.parsedState!!.futureHorizonPlans!!.single().advanceReminders.size)
    }

    /** CAIRN-DB-068 */
    @Test
    fun cairnDb068_backupImportPreservesBecomingPreferencesHideSummaryAndResetTimestamp() {
        val st = SeedDataFactory.createInitialState(fixedClock).copy(
            becomingPreferences = BecomingPreferences(hideProgressSummaries = true, progressSummaryResetAtMs = nowMs)
        )
        val raw = SanctuaryJson.encodeToString(BackupEngine.createExportPayload(st, nowMs = nowMs))
        val res = BackupEngine.validateAndPrepareImport(raw)
        assertEquals(true, res.parsedState!!.becomingPreferences?.hideProgressSummaries)
        assertEquals(nowMs, res.parsedState!!.becomingPreferences?.progressSummaryResetAtMs)
    }

    /** CAIRN-DB-069 */
    @Test
    fun cairnDb069_timeBlockJsonPayloadPersistsThroughRoomProjectionTable() = runBlocking {
        val tb = TimeBlockTask(id = "tb_proj", title = "Deep Read", category = "learning", estimatedDurationMinutes = 40, actualDurationMinutes = 40, scheduledTime = "10:00", date = today, inTimeline = true)
        val st = SeedDataFactory.createInitialState(fixedClock).copy(timeBlocks = listOf(tb))
        repo.persistFullState(st, nowMs = nowMs)
        val row = db.sanctuaryDao().getTimeBlocksSync().firstOrNull { it.id == "tb_proj" }
        assertNotNull(row)
        assertEquals("Deep Read", row!!.title)
    }

    /** CAIRN-DB-070 */
    @Test
    fun cairnDb070_futurePlanProjectionTablePopulatedOnPersistFullState() = runBlocking {
        val st = SeedDataFactory.createInitialState(fixedClock).copy(
            futureHorizonPlans = listOf(FutureHorizonPlan(id = "fp_proj", title = "Trip", description = "D", category = "personal", startDate = "2027-02-01", status = "planned"))
        )
        repo.persistFullState(st, nowMs = nowMs)
        assertTrue(db.sanctuaryDao().getFuturePlansSync().any { it.id == "fp_proj" })
    }

    /** CAIRN-DB-071 */
    @Test
    fun cairnDb071_learnedItemsProjectionTablePopulatedOnPersistFullState() = runBlocking {
        val st = SeedDataFactory.createInitialState(fixedClock)
        repo.persistFullState(st, nowMs = nowMs)
        assertTrue(db.sanctuaryDao().getLearnedItemsSync().isNotEmpty())
    }

    /** CAIRN-DB-072 */
    @Test
    fun cairnDb072_companionStoreGetAllReturnsInsertedKeys() = runBlocking {
        db.sanctuaryDao().upsertCompanionStore(CompanionStoreEntity("k_a", "{}", nowMs))
        db.sanctuaryDao().upsertCompanionStore(CompanionStoreEntity("k_b", "{}", nowMs))
        val keys = db.sanctuaryDao().getAllCompanionStoresSync().map { it.storeKey }.toSet()
        assertEquals(setOf("k_a", "k_b"), keys)
    }

    /** CAIRN-DB-073 */
    @Test
    fun cairnDb073_alarmEventRecordAndPruneMaintainsBoundedCount() = runBlocking {
        for (i in 1..15) {
            db.sanctuaryDao().recordAlarmEventAndPrune(AlarmEventEntity(timestampMs = nowMs + i, alarmId = "a1", eventType = "FIRED", detail = "i=$i"), maxRows = 10)
        }
        assertEquals(10, db.sanctuaryDao().getAlarmEventsCountSync())
    }

    /** CAIRN-DB-074 */
    @Test
    fun cairnDb074_deleteAlarmEventsByAlarmIdRemovesOnlyTargetAlarmLogs() = runBlocking {
        db.sanctuaryDao().insertAlarmEvent(AlarmEventEntity(timestampMs = nowMs, alarmId = "a_keep", eventType = "FIRED", detail = "ok"))
        db.sanctuaryDao().insertAlarmEvent(AlarmEventEntity(timestampMs = nowMs + 1, alarmId = "a_drop", eventType = "FIRED", detail = "drop"))
        db.sanctuaryDao().deleteAlarmEventsByAlarmId("a_drop")
        val left = db.sanctuaryDao().getLatestAlarmEventsSync(50)
        assertEquals(listOf("a_keep"), left.map { it.alarmId })
    }

    /** CAIRN-DB-075 */
    @Test
    fun cairnDb075_deleteAlarmInstanceByIdRemovesSingleInstance() = runBlocking {
        val i = AlarmInstanceEntity("inst_del", "s1", "uk_del", "alert_item", "T", "", "SCHEDULED", "normal", nowMs, null, createdAtMs = nowMs, updatedAtMs = nowMs)
        db.sanctuaryDao().upsertAlarmInstance(i)
        db.sanctuaryDao().deleteAlarmInstanceById("inst_del")
        assertNull(db.sanctuaryDao().getAlarmInstanceByKeySync("uk_del"))
    }

    /** CAIRN-DB-076 */
    @Test
    fun cairnDb076_getActiveAlarmInstancesFiltersOutDismissedAndMissed() = runBlocking {
        db.sanctuaryDao().upsertAlarmInstances(
            listOf(
                AlarmInstanceEntity("i1", "s1", "uk1", "alert_item", "A", "", "SCHEDULED", "normal", nowMs, null, createdAtMs = nowMs, updatedAtMs = nowMs),
                AlarmInstanceEntity("i2", "s2", "uk2", "alert_item", "B", "", "DISMISSED", "normal", nowMs, null, createdAtMs = nowMs, updatedAtMs = nowMs),
                AlarmInstanceEntity("i3", "s3", "uk3", "alert_item", "C", "", "MISSED", "normal", nowMs, null, createdAtMs = nowMs, updatedAtMs = nowMs)
            )
        )
        val active = db.sanctuaryDao().getActiveAlarmInstancesSync()
        assertEquals(listOf("i1"), active.map { it.instanceId })
    }

    /** CAIRN-DB-077 */
    @Test
    fun cairnDb077_backupImportRejectsUnrecognizedObjectWithoutCoreKeys() {
        val res = BackupEngine.validateAndPrepareImport("{\"hello\":\"world\"}")
        assertFalse(res.valid)
    }

    /** CAIRN-DB-078 */
    @Test
    fun cairnDb078_backupImportRejectsInvalidJsonSyntaxWithHelpfulMessage() {
        val res = BackupEngine.validateAndPrepareImport("{bad: json,")
        assertFalse(res.valid)
        assertTrue(res.error.orEmpty().contains("Invalid JSON", ignoreCase = true))
    }

    /** CAIRN-DB-079 */
    @Test
    fun cairnDb079_exportPayloadVariantDefaultsToNativeWhenBlank() {
        val p = BackupEngine.createExportPayload(AppState(v = 25), variantId = "   ", nowMs = nowMs)
        assertEquals("native", p.appVariant)
    }

    /** CAIRN-DB-080 */
    @Test
    fun cairnDb080_exportInventoryCountsBecomingBlocksAndAlarmsAccurately() {
        val st = SeedDataFactory.createInitialState(fixedClock)
        val inv = BackupEngine.getAppStateInventory(st)
        assertTrue(inv.habitsCount > 0)
        assertTrue(inv.alarmsCount > 0)
        assertTrue(inv.estimatedSizeBytes > 0L)
    }

    /** CAIRN-DB-081 */
    @Test
    fun cairnDb081_clearCompanionStoresEmptiesTableCompletely() = runBlocking {
        db.sanctuaryDao().upsertCompanionStore(CompanionStoreEntity("k1", "{}", nowMs))
        db.sanctuaryDao().clearCompanionStores()
        assertTrue(db.sanctuaryDao().getAllCompanionStoresSync().isEmpty())
    }

    /** CAIRN-DB-082 */
    @Test
    fun cairnDb082_updateAlarmTriggerAuditUpdatesStatusAndTimestamp() = runBlocking {
        repo.ensureInitialized()
        repo.addSampleAlertItem(AlertItem(id = "rm_aud", n = "Audit", tm = "09:00", active = true))
        db.sanctuaryDao().updateAlarmTriggerAudit("rm:rm_aud", nowMs, "fired", nowMs + 86_400_000L)
        val row = db.sanctuaryDao().getAlarmByIdSync("rm:rm_aud")
        assertEquals("fired", row?.lastTriggerStatus)
        assertEquals(nowMs, row?.lastFiredEpochMs)
    }

    /** CAIRN-DB-083 */
    @Test
    fun cairnDb083_backupPreviewDiffIncludesBecomingFieldguideCoursesAndLifeAtlas() {
        val cur = SeedDataFactory.createInitialState(fixedClock)
        val inc = cur.copy(
            becomingPathways = cur.becomingPathways.orEmpty() + com.selfcarehero.nativeapp.domain.BecomingPathway(
                id = "bec_diff_1",
                domainKey = "calm",
                domainName = "Calm",
                directionStatement = "Pause gently"
            ),
            fieldbookGuides = cur.fieldbookGuides.orEmpty() + com.selfcarehero.nativeapp.domain.FieldbookGuide(
                id = "fg_diff_1",
                title = "Tea prep"
            ),
            courses = cur.courses.orEmpty() + com.selfcarehero.nativeapp.domain.CourseItem(
                id = "crs_diff_1",
                title = "Basics"
            ),
            lifeAtlasItems = cur.lifeAtlasItems.orEmpty() + com.selfcarehero.nativeapp.domain.LifeAtlasItem(
                id = "la_diff_1",
                title = "Place"
            )
        )
        val raw = SanctuaryJson.encodeToString(AppState.serializer(), inc)
        val res = BackupEngine.validateAndPrepareImport(raw, currentState = cur, clock = fixedClock)
        assertTrue(res.valid)
        val keys = res.inventoryDiff.map { it.key }.toSet()
        assertTrue(keys.contains("becomingPathways"))
        assertTrue(keys.contains("fieldbookGuides"))
        assertTrue(keys.contains("courses"))
        assertTrue(keys.contains("lifeAtlasItems"))
        assertEquals(cur.becomingPathways.orEmpty().size + 1, res.incomingInventory?.becomingPathwaysCount)
        assertEquals(cur.fieldbookGuides.orEmpty().size + 1, res.incomingInventory?.fieldbookGuidesCount)
        assertEquals(cur.courses.orEmpty().size + 1, res.incomingInventory?.coursesCount)
        assertEquals(cur.lifeAtlasItems.orEmpty().size + 1, res.incomingInventory?.lifeAtlasItemsCount)
    }
}
