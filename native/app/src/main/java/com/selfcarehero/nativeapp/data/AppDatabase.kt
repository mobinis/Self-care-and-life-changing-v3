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
        StateVaultEntity::class
    ],
    version = 2,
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
