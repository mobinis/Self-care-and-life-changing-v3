package com.selfcarehero.nativeapp

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.data.AppDatabase
import org.junit.Assert.assertEquals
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
}
