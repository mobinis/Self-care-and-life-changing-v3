package com.selfcarehero.nativeapp

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomMigrationContractTest {

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun migrate2To4PreservesDataAndValidatesSchemas() {
        val dbName = "migration_v2_v4_test.db"
        helper.createDatabase(dbName, 2).apply {
            execSQL(
                """
                INSERT INTO alarm_reminders (
                    id, sourceType, label, enabled, deliveryMode, timesCsv, intervalDays,
                    startDate, targetDate, daysOfWeekCsv, perDayTimesJson, snoozeMinutes,
                    vibrationPattern, customMessage, nextTriggerEpochMs, lastFiredEpochMs,
                    lastTriggerStatus, jsonPayload
                ) VALUES (
                    'rem_keep_1', 'alert_item', 'Morning Water', 1, 'hard', '07:30', 1,
                    '2026-11-25', NULL, '0,1,2,3,4,5,6', NULL, 10,
                    'pulse', 'Drink a glass', 1764055800000, NULL,
                    'scheduled', '{}'
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO future_plans (
                    id, title, startDate, startTime, status, category, priorityIndex, jsonPayload
                ) VALUES (
                    'plan_keep_1', 'Steady Week', '2026-11-30', '09:00', 'active', 'health', 2, '{}'
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO state_vault (singletonKey, schemaVersion, updatedAtEpochMs, fullStateJson)
                VALUES ('primary', 24, 1764055800000, '{"v":24}')
                """.trimIndent()
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            dbName,
            5,
            true,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5
        )

        migratedDb.query("SELECT label, deliveryMode, lastTriggerStatus FROM alarm_reminders WHERE id = 'rem_keep_1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Morning Water", cursor.getString(0))
            assertEquals("hard", cursor.getString(1))
            assertEquals("scheduled", cursor.getString(2))
        }

        migratedDb.query("SELECT title, priorityIndex FROM future_plans WHERE id = 'plan_keep_1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Steady Week", cursor.getString(0))
            assertEquals(2, cursor.getInt(1))
        }

        migratedDb.query("SELECT fullStateJson FROM state_vault WHERE singletonKey = 'primary'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("{\"v\":24}", cursor.getString(0))
        }

        migratedDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('alarm_instances', 'alarm_events', 'companion_stores', 'ecosystem_feed')").use { cursor ->
            val tables = mutableSetOf<String>()
            while (cursor.moveToNext()) tables += cursor.getString(0)
            assertEquals(setOf("alarm_instances", "alarm_events", "companion_stores", "ecosystem_feed"), tables)
        }
        migratedDb.close()
    }

    @Test
    fun migrate1Through4AddsColumnsNonDestructivelyAndOpensRoomDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "migration_v1_v4_test.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `skill_nodes` (`id` TEXT NOT NULL, `parentId` TEXT NOT NULL, `emoji` TEXT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `goal` INTEGER NOT NULL, `nature` TEXT NOT NULL, `importance` TEXT NOT NULL, `routineTime` TEXT, `ifThenAnchor` TEXT, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_skill_nodes_parentId` ON `skill_nodes` (`parentId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_skill_nodes_nature` ON `skill_nodes` (`nature`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `xp_events` (`rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `dateStr` TEXT NOT NULL, `nodeId` TEXT NOT NULL, `countDelta` INTEGER NOT NULL, `xpDelta` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_xp_events_dateStr` ON `xp_events` (`dateStr`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_xp_events_nodeId` ON `xp_events` (`nodeId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `time_blocks` (`id` TEXT NOT NULL, `dateStr` TEXT NOT NULL, `scheduledTime` TEXT NOT NULL, `plannedEndTime` TEXT, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `estimatedMinutes` INTEGER NOT NULL, `actualMinutes` INTEGER NOT NULL, `completed` INTEGER NOT NULL, `inTimeline` INTEGER NOT NULL, `reminderEnabled` INTEGER NOT NULL, `hardAlarmEnabled` INTEGER NOT NULL, `parentRangeId` TEXT, `orderInSeries` INTEGER NOT NULL, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_time_blocks_dateStr` ON `time_blocks` (`dateStr`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_time_blocks_inTimeline` ON `time_blocks` (`inTimeline`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_time_blocks_parentRangeId` ON `time_blocks` (`parentRangeId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `alarm_reminders` (`id` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `label` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `deliveryMode` TEXT NOT NULL, `timesCsv` TEXT NOT NULL, `intervalDays` INTEGER NOT NULL, `startDate` TEXT NOT NULL, `targetDate` TEXT, `daysOfWeekCsv` TEXT NOT NULL, `perDayTimesJson` TEXT, `snoozeMinutes` INTEGER NOT NULL, `vibrationPattern` TEXT NOT NULL, `customMessage` TEXT, `nextTriggerEpochMs` INTEGER, `lastFiredEpochMs` INTEGER, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_reminders_enabled` ON `alarm_reminders` (`enabled`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_reminders_sourceType` ON `alarm_reminders` (`sourceType`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_reminders_nextTriggerEpochMs` ON `alarm_reminders` (`nextTriggerEpochMs`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `future_plans` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `startDate` TEXT NOT NULL, `startTime` TEXT, `status` TEXT NOT NULL, `category` TEXT NOT NULL, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_future_plans_startDate` ON `future_plans` (`startDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_future_plans_status` ON `future_plans` (`status`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `learned_items` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `pillarId` TEXT NOT NULL, `repetitions` INTEGER NOT NULL, `easeFactor` REAL NOT NULL, `intervalDays` INTEGER NOT NULL, `nextReviewDate` TEXT NOT NULL, `masteryLevel` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_learned_items_nextReviewDate` ON `learned_items` (`nextReviewDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_learned_items_pillarId` ON `learned_items` (`pillarId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `journal_entries` (`id` TEXT NOT NULL, `dateStr` TEXT NOT NULL, `mood` INTEGER NOT NULL, `text` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `sessionDate` TEXT, `jsonPayload` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_journal_entries_dateStr` ON `journal_entries` (`dateStr`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `friction_logs` (`id` TEXT NOT NULL, `taskId` TEXT NOT NULL, `taskTitle` TEXT, `reason` TEXT NOT NULL, `actionTaken` TEXT, `timestamp` INTEGER NOT NULL, `note` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_friction_logs_timestamp` ON `friction_logs` (`timestamp`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_friction_logs_reason` ON `friction_logs` (`reason`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `state_vault` (`singletonKey` TEXT NOT NULL, `schemaVersion` INTEGER NOT NULL, `updatedAtEpochMs` INTEGER NOT NULL, `fullStateJson` TEXT NOT NULL, PRIMARY KEY(`singletonKey`))")

                db.execSQL(
                    """
                    INSERT INTO alarm_reminders (
                        id, sourceType, label, enabled, deliveryMode, timesCsv, intervalDays,
                        startDate, targetDate, daysOfWeekCsv, perDayTimesJson, snoozeMinutes,
                        vibrationPattern, customMessage, nextTriggerEpochMs, lastFiredEpochMs, jsonPayload
                    ) VALUES (
                        'v1_alarm', 'multi_day_alarm', 'Evening Wind-down', 1, 'normal', '21:00', 1,
                        '2026-11-25', NULL, '0,1,2,3,4,5,6', NULL, 5,
                        'pulse', NULL, NULL, NULL, '{}'
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO future_plans (id, title, startDate, startTime, status, category, jsonPayload)
                    VALUES ('v1_plan', 'First Trail', '2026-12-01', NULL, 'planned', 'personal', '{}')
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val openConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(callback)
            .build()
        FrameworkSQLiteOpenHelperFactory().create(openConfig).use { rawHelper ->
            rawHelper.writableDatabase.close()
        }

        val migratedRoom = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5
            )
            .build()

        try {
            migratedRoom.openHelper.writableDatabase.query(
                "SELECT label, lastTriggerStatus FROM alarm_reminders WHERE id = 'v1_alarm'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Evening Wind-down", cursor.getString(0))
                assertEquals("scheduled", cursor.getString(1))
            }
            migratedRoom.openHelper.writableDatabase.query(
                "SELECT title, priorityIndex FROM future_plans WHERE id = 'v1_plan'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("First Trail", cursor.getString(0))
                assertEquals(0, cursor.getInt(1))
            }
            migratedRoom.openHelper.writableDatabase.query(
                "SELECT name FROM sqlite_master WHERE type='table' AND name IN ('companion_stores', 'ecosystem_feed')"
            ).use { cursor ->
                val v5Tables = mutableSetOf<String>()
                while (cursor.moveToNext()) v5Tables += cursor.getString(0)
                assertEquals(setOf("companion_stores", "ecosystem_feed"), v5Tables)
            }
        } finally {
            migratedRoom.close()
            context.deleteDatabase(dbName)
        }
    }

    /**
     * Deterministic synthetic schema-verified Room v2 -> v5 contract test covering all 13 v5 tables,
     * PRAGMA integrity/foreign-key checks, and Room DAO hydration.
     * Note: This tests schema migration mechanics using synthetic rows; it does NOT substitute for
     * an owner-exported historical `.scb`/`.db` production snapshot (P3-GATE-04).
     */
    @Test
    fun migrate2To5PreservesAllV2TablesAndOpensAllThirteenV5TablesThroughDao() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "migration_v2_v5_all_tables_contract.db"
        context.deleteDatabase(dbName)

        helper.createDatabase(dbName, 2).apply {
            execSQL(
                """
                INSERT INTO skill_nodes (
                    id, parentId, emoji, name, kind, goal, nature, importance, routineTime, ifThenAnchor, jsonPayload
                ) VALUES ('node_1', 'pillars_root', '🌿', 'Breath', 'habit', 1, 'positive', 'high', '07:00', 'After waking', '{}')
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO xp_events (timestamp, dateStr, nodeId, countDelta, xpDelta)
                VALUES (1764055800000, '2026-12-01', 'node_1', 1, 15)
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO time_blocks (
                    id, dateStr, scheduledTime, plannedEndTime, title, category, estimatedMinutes,
                    actualMinutes, completed, inTimeline, reminderEnabled, hardAlarmEnabled,
                    parentRangeId, orderInSeries, jsonPayload
                ) VALUES ('tb_1', '2026-12-01', '09:00', '09:45', 'Deep Work', 'focus', 45, 0, 0, 1, 1, 0, NULL, 0, '{}')
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO alarm_reminders (
                    id, sourceType, label, enabled, deliveryMode, timesCsv, intervalDays,
                    startDate, targetDate, daysOfWeekCsv, perDayTimesJson, snoozeMinutes,
                    vibrationPattern, customMessage, nextTriggerEpochMs, lastFiredEpochMs,
                    lastTriggerStatus, jsonPayload
                ) VALUES (
                    'rem_all_1', 'multi_day_alarm', 'Morning Bell', 1, 'hard', '07:00', 1,
                    '2026-12-01', NULL, '0,1,2,3,4,5,6', NULL, 10,
                    'pulse', 'Begin gently', 1764572400000, NULL, 'scheduled', '{}'
                )
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO future_plans (
                    id, title, startDate, startTime, status, category, priorityIndex, jsonPayload
                ) VALUES ('fp_1', 'Winter Reading', '2026-12-15', '18:00', 'planned', 'learning', 1, '{}')
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO learned_items (
                    id, title, pillarId, repetitions, easeFactor, intervalDays,
                    nextReviewDate, masteryLevel, isFavorite, jsonPayload
                ) VALUES ('li_1', 'Retrieval Practice', 'node_1', 3, 2.5, 6, '2026-12-07', 'familiar', 1, '{}')
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO journal_entries (id, dateStr, mood, text, tagsCsv, sessionDate, jsonPayload)
                VALUES ('jr_1', '2026-12-01', 4, 'Synthetic migration check note', 'calm', NULL, '{}')
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO friction_logs (id, taskId, taskTitle, reason, actionTaken, timestamp, note)
                VALUES ('fr_1', 'tb_1', 'Deep Work', 'tired', 'snooze', 1764055900000, 'Need water')
                """.trimIndent()
            )
            execSQL(
                """
                INSERT INTO state_vault (singletonKey, schemaVersion, updatedAtEpochMs, fullStateJson)
                VALUES ('primary', 25, 1764055800000, '{"v":25,"coins":42}')
                """.trimIndent()
            )
            close()
        }

        val migratedSqlite = helper.runMigrationsAndValidate(
            dbName,
            5,
            true,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
            AppDatabase.MIGRATION_4_5
        )
        migratedSqlite.query("PRAGMA integrity_check").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("ok", c.getString(0).lowercase())
        }
        migratedSqlite.query("PRAGMA foreign_key_check").use { c ->
            assertFalse(c.moveToFirst())
        }
        migratedSqlite.close()

        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5
            )
            .build()

        try {
            val dao = roomDb.sanctuaryDao()
            assertEquals("{\"v\":25,\"coins\":42}", dao.getPrimaryVaultSync()?.fullStateJson)
            assertEquals(listOf("Morning Bell"), dao.getAllAlarmsSync().map { it.label })
            assertEquals(listOf("Deep Work"), dao.getTimeBlocksSync().map { it.title })
            assertEquals(listOf("Winter Reading"), dao.getFuturePlansSync().map { it.title })
            assertEquals(listOf("Retrieval Practice"), dao.getLearnedItemsSync().map { it.title })
            assertEquals(listOf("fr_1"), dao.getFrictionLogsSync().map { it.id })

            val sqliteDb = roomDb.openHelper.writableDatabase
            sqliteDb.query("SELECT name FROM skill_nodes WHERE id = 'node_1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Breath", cursor.getString(0))
            }
            sqliteDb.query("SELECT xpDelta FROM xp_events WHERE nodeId = 'node_1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(15, cursor.getInt(0))
            }
            sqliteDb.query("SELECT text FROM journal_entries WHERE id = 'jr_1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Synthetic migration check note", cursor.getString(0))
            }

            val allTables = mutableSetOf<String>()
            sqliteDb.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
                while (c.moveToNext()) allTables += c.getString(0)
            }
            val expectedV5Tables = setOf(
                "skill_nodes", "xp_events", "time_blocks", "alarm_reminders",
                "future_plans", "learned_items", "journal_entries", "friction_logs",
                "state_vault", "alarm_instances", "alarm_events", "companion_stores", "ecosystem_feed"
            )
            assertTrue("Missing migrated v5 tables: ${expectedV5Tables - allTables}", allTables.containsAll(expectedV5Tables))
            assertNotNull(dao.getAlarmInstancesSync())
            assertNotNull(dao.getLatestAlarmEventsSync(10))
            assertNotNull(dao.getAllCompanionStoresSync())
            assertNotNull(dao.getAllEcosystemFeedSync())
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }
}
