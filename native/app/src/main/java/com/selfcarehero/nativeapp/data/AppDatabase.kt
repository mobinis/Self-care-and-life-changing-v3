package com.selfcarehero.nativeapp.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SkillNodeEntity::class,
        XpEventEntity::class,
        TimeBlockEntity::class,
        AlarmReminderEntity::class,
        FuturePlanEntity::class,
        LearnedItemEntity::class,
        JournalEntryEntity::class,
        FrictionLogEntity::class,
        StateVaultEntity::class,
        AlarmInstanceEntity::class,
        AlarmEventEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sanctuaryDao(): SanctuaryDao

    companion object {
        private const val DB_NAME = "selfcare_hero_sanctuary.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE alarm_reminders ADD COLUMN lastTriggerStatus TEXT NOT NULL DEFAULT 'scheduled'"
                )
                db.execSQL(
                    "ALTER TABLE future_plans ADD COLUMN priorityIndex INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `alarm_instances` (`instanceId` TEXT NOT NULL, `sourceId` TEXT NOT NULL, `uniqueKey` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `title` TEXT NOT NULL, `message` TEXT NOT NULL, `state` TEXT NOT NULL, `deliveryMode` TEXT NOT NULL, `plannedTriggerMs` INTEGER NOT NULL, `snoozeUntilMs` INTEGER, `snoozeMinutes` INTEGER NOT NULL, `soundPreset` TEXT NOT NULL, `customAudioUrl` TEXT, `vibrationPattern` TEXT NOT NULL, `createdAtMs` INTEGER NOT NULL, `updatedAtMs` INTEGER NOT NULL, PRIMARY KEY(`instanceId`))"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_alarm_instances_uniqueKey` ON `alarm_instances` (`uniqueKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_instances_sourceId` ON `alarm_instances` (`sourceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_instances_state` ON `alarm_instances` (`state`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_instances_plannedTriggerMs` ON `alarm_instances` (`plannedTriggerMs`)")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `alarm_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestampMs` INTEGER NOT NULL, `alarmId` TEXT NOT NULL, `eventType` TEXT NOT NULL, `detail` TEXT NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_events_timestampMs` ON `alarm_events` (`timestampMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_events_alarmId` ON `alarm_events` (`alarmId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_events_eventType` ON `alarm_events` (`eventType`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        fun openTestNamespace(context: Context, dbName: String = "selfcare_hero_selftest_ns.db"): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                dbName
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
        }
    }
}
