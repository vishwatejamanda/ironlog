package com.ironlog.notebook.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WorkoutSessionEntity::class,
        ExerciseEntryEntity::class,
        SetEntryEntity::class,
        SplitDayEntity::class,
        SplitExerciseEntity::class,
        CardioEntryEntity::class,
        UserProfileEntity::class,
        DailyStepsEntity::class,
        ExerciseLinkEntity::class,
        FoodEntryEntity::class,
        SleepSessionEntity::class,
        SleepMovementEventEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS cardio_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        dateIso TEXT NOT NULL,
                        activityType TEXT NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        distanceKm REAL NOT NULL,
                        inclinePercent REAL NOT NULL,
                        steps INTEGER NOT NULL,
                        calories INTEGER NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_profile (
                        id INTEGER NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        age INTEGER NOT NULL,
                        heightCm REAL NOT NULL,
                        weightKg REAL NOT NULL,
                        dailyStepGoal INTEGER NOT NULL,
                        dailyCalorieGoal INTEGER NOT NULL,
                        dailyProteinGoalG INTEGER NOT NULL,
                        breakfastPlan TEXT NOT NULL,
                        lunchPlan TEXT NOT NULL,
                        snackPlan TEXT NOT NULL,
                        dinnerPlan TEXT NOT NULL,
                        dietNotes TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_steps (
                        dateIso TEXT NOT NULL PRIMARY KEY,
                        steps INTEGER NOT NULL,
                        goalSteps INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exercise_links (
                        exerciseKey TEXT NOT NULL PRIMARY KEY,
                        customUrl TEXT NOT NULL,
                        label TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN gender TEXT NOT NULL DEFAULT 'Male'"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS food_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        dateIso TEXT NOT NULL,
                        mealCategory TEXT NOT NULL,
                        foodType TEXT NOT NULL,
                        foodName TEXT NOT NULL,
                        quantity REAL NOT NULL,
                        unitLabel TEXT NOT NULL,
                        caloriesPerUnit INTEGER NOT NULL,
                        totalCalories INTEGER NOT NULL,
                        proteinG REAL NOT NULL,
                        carbsG REAL NOT NULL,
                        fatG REAL NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_food_entries_dateIso ON food_entries(dateIso)"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN targetBedtimeHour INTEGER NOT NULL DEFAULT 23")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN targetBedtimeMinute INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN targetWakeHour INTEGER NOT NULL DEFAULT 7")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN targetWakeMinute INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN sleepGoalMinutes INTEGER NOT NULL DEFAULT 480")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sleep_sessions (
                        id TEXT NOT NULL PRIMARY KEY,
                        dateIso TEXT NOT NULL,
                        inBedAtMillis INTEGER NOT NULL,
                        sleepStartMillis INTEGER NOT NULL,
                        wakeTimeMillis INTEGER NOT NULL,
                        totalSleepMinutes INTEGER NOT NULL,
                        awakeMinutes INTEGER NOT NULL,
                        deepMinutes INTEGER NOT NULL,
                        coreMinutes INTEGER NOT NULL,
                        remMinutes INTEGER NOT NULL,
                        sleepScore INTEGER NOT NULL,
                        qualityPercent INTEGER NOT NULL,
                        pickupCount INTEGER NOT NULL,
                        postBedtimeSteps INTEGER NOT NULL,
                        midNightSteps INTEGER NOT NULL,
                        detectionStatus TEXT NOT NULL,
                        source TEXT NOT NULL,
                        segmentsJson TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_sleep_sessions_dateIso ON sleep_sessions(dateIso)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS sleep_movement_events (
                        id TEXT NOT NULL PRIMARY KEY,
                        nightDateIso TEXT NOT NULL,
                        timestampMillis INTEGER NOT NULL,
                        eventType TEXT NOT NULL,
                        stepDelta INTEGER NOT NULL,
                        description TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_sleep_movement_events_nightDateIso ON sleep_movement_events(nightDateIso)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ironlog_notebook.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { INSTANCE = it }
            }
        }
    }
}
