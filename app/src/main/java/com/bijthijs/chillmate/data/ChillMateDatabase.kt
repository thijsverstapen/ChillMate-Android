package com.bijthijs.chillmate.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfile::class,
        NightEntry::class,
        StdTestRecord::class,
        DrugDoseTimerRecord::class,
        SaferSessionPlan::class,
        JournalEntry::class,
        RiskCheckRecord::class
    ],
    version = 4,
    exportSchema = false
)
abstract class ChillMateDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun nightEntryDao(): NightEntryDao
    abstract fun stdTestDao(): StdTestDao
    abstract fun drugTimerDao(): DrugTimerDao
    abstract fun saferSessionPlanDao(): SaferSessionPlanDao
    abstract fun journalDao(): JournalDao
    abstract fun riskCheckDao(): RiskCheckDao

    companion object {
        @Volatile
        private var instance: ChillMateDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE night_entries ADD COLUMN locationLatitude REAL")
                db.execSQL("ALTER TABLE night_entries ADD COLUMN locationLongitude REAL")
                db.execSQL("ALTER TABLE safer_session_plans ADD COLUMN partnerModeEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE safer_session_plans ADD COLUMN sharedSafetyPlan TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE safer_session_plans ADD COLUMN agreedBoundaries TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE safer_session_plans ADD COLUMN groupMemberNamesJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE safer_session_plans ADD COLUMN groupCheckInMinutes INTEGER NOT NULL DEFAULT 90")
                db.execSQL("ALTER TABLE safer_session_plans ADD COLUMN aftercareReminderForEveryone INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE journal_entries ADD COLUMN photoPathsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN profileImagePath TEXT")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // iOS 4.0.0: STI test records can carry a result photo.
                db.execSQL("ALTER TABLE std_test_records ADD COLUMN resultPhotoPath TEXT")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Risk checker: serotonin / dehydration / stimulant risk pills.
                db.execSQL("ALTER TABLE risk_check_records ADD COLUMN serotoninLevel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE risk_check_records ADD COLUMN dehydrationLevel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE risk_check_records ADD COLUMN stimulantLevel TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): ChillMateDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ChillMateDatabase::class.java,
                    "chillmate.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build().also { instance = it }
            }
    }
}
