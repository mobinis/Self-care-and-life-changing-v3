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
        AlarmInstanceEntity::class
    ],
    version = 3,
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
                    """
                    CREATE TABLE IF NOT EXISTS `alarm_instances` (
                        `instanceId` TEXT NOT NULL,
                        `sourceId` TEXT NOT NULL,
                        `uniqueKey` TEXT NOT NULL,
                        `sourceType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `message` TEXT NOT NULL DEFAULT '',
                        `state` TEXT NOT NULL,
                        `deliveryMode` TEXT NOT NULL,
                        `plannedTriggerMs` INTEGER NOT NULL,
                        `snoozeUntilMs` INTEGER,
                        `snoozeMinutes` INTEGER NOT NULL DEFAULT 10,
                        `soundPreset` TEXT NOT NULL DEFAULT 'chime',
                        `customAudioUrl` TEXT,
                        `vibrationPattern` TEXT NOT NULL DEFAULT 'pulse',
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`instanceId`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_alarm_instances_uniqueKey` ON `alarm_instances` (`uniqueKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_instances_sourceId` ON `alarm_instances` (`sourceId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_instances_state` ON `alarm_instances` (`state`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_alarm_instances_plannedTriggerMs` ON `alarm_instances` (`plannedTriggerMs`)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
