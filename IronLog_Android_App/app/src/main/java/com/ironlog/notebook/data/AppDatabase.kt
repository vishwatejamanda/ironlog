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
        FoodEntryEntity::class
    ],
    version = 4,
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

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "ironlog_notebook.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build().also { INSTANCE = it }
            }
        }
    }
}
