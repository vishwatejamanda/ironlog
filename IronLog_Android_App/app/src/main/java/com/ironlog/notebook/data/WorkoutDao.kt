package com.ironlog.notebook.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateIso DESC, createdAt DESC")
    fun observeAllSessions(): Flow<List<SessionWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE dateIso = :dateIso ORDER BY createdAt ASC")
    fun observeSessionsForDate(dateIso: String): Flow<List<SessionWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateIso DESC, createdAt DESC")
    suspend fun getAllSessionsOnce(): List<SessionWithExercises>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity)

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Delete
    suspend fun deleteSession(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(exercise: ExerciseEntryEntity)

    @Update
    suspend fun updateExercise(exercise: ExerciseEntryEntity)

    @Delete
    suspend fun deleteExercise(exercise: ExerciseEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSet(set: SetEntryEntity)

    @Update
    suspend fun updateSet(set: SetEntryEntity)

    @Delete
    suspend fun deleteSet(set: SetEntryEntity)

    // Custom Split Queries
    @Transaction
    @Query("SELECT * FROM split_days ORDER BY orderIndex ASC")
    fun observeSplitDays(): Flow<List<SplitDayWithExercises>>

    @Transaction
    @Query("SELECT * FROM split_days ORDER BY orderIndex ASC")
    suspend fun getSplitDaysOnce(): List<SplitDayWithExercises>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplitDay(day: SplitDayEntity)

    @Update
    suspend fun updateSplitDay(day: SplitDayEntity)

    @Delete
    suspend fun deleteSplitDay(day: SplitDayEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSplitExercise(exercise: SplitExerciseEntity)

    @Update
    suspend fun updateSplitExercise(exercise: SplitExerciseEntity)

    @Delete
    suspend fun deleteSplitExercise(exercise: SplitExerciseEntity)

    // Custom Walking / Running / Cardio Queries
    @Query("SELECT * FROM cardio_entries ORDER BY dateIso DESC, createdAt DESC")
    fun observeAllCardio(): Flow<List<CardioEntryEntity>>

    @Query("SELECT * FROM cardio_entries ORDER BY dateIso DESC, createdAt DESC")
    suspend fun getAllCardioOnce(): List<CardioEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCardio(entry: CardioEntryEntity)

    @Update
    suspend fun updateCardio(entry: CardioEntryEntity)

    @Delete
    suspend fun deleteCardio(entry: CardioEntryEntity)

    // User Profile & Simple Diet Plan
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    // Daily Steps Tracking
    @Query("SELECT * FROM daily_steps WHERE dateIso = :dateIso")
    fun observeDailySteps(dateIso: String): Flow<DailyStepsEntity?>

    @Query("SELECT * FROM daily_steps ORDER BY dateIso DESC")
    fun observeAllDailySteps(): Flow<List<DailyStepsEntity>>

    @Query("SELECT * FROM daily_steps WHERE dateIso = :dateIso")
    suspend fun getDailyStepsOnce(dateIso: String): DailyStepsEntity?

    @Query("SELECT * FROM daily_steps ORDER BY dateIso DESC")
    suspend fun getAllDailyStepsOnce(): List<DailyStepsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySteps(entry: DailyStepsEntity)

    // Custom Exercise Links
    @Query("SELECT * FROM exercise_links")
    fun observeAllExerciseLinks(): Flow<List<ExerciseLinkEntity>>

    @Query("SELECT * FROM exercise_links")
    suspend fun getAllExerciseLinksOnce(): List<ExerciseLinkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExerciseLink(link: ExerciseLinkEntity)

    @Query("DELETE FROM exercise_links WHERE exerciseKey = :exerciseKey")
    suspend fun deleteExerciseLink(exerciseKey: String)

    // Food & Calorie Intake Logs
    @Query("SELECT * FROM food_entries ORDER BY dateIso DESC, createdAt ASC")
    fun observeAllFood(): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries WHERE dateIso = :dateIso ORDER BY createdAt ASC")
    fun observeFoodForDate(dateIso: String): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entries ORDER BY dateIso DESC, createdAt ASC")
    suspend fun getAllFoodOnce(): List<FoodEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFood(entry: FoodEntryEntity)

    @Update
    suspend fun updateFood(entry: FoodEntryEntity)

    @Delete
    suspend fun deleteFood(entry: FoodEntryEntity)

    // Sleep Sessions & Night Movement Events
    @Query("SELECT * FROM sleep_sessions ORDER BY dateIso DESC, createdAt DESC")
    fun observeAllSleepSessions(): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE dateIso = :dateIso ORDER BY createdAt DESC LIMIT 1")
    fun observeSleepForDate(dateIso: String): Flow<SleepSessionEntity?>

    @Query("SELECT * FROM sleep_sessions WHERE dateIso = :dateIso ORDER BY createdAt DESC LIMIT 1")
    suspend fun getSleepForDateOnce(dateIso: String): SleepSessionEntity?

    @Query("SELECT * FROM sleep_sessions ORDER BY dateIso DESC, createdAt DESC")
    suspend fun getAllSleepOnce(): List<SleepSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleepSession(entry: SleepSessionEntity)

    @Update
    suspend fun updateSleepSession(entry: SleepSessionEntity)

    @Delete
    suspend fun deleteSleepSession(entry: SleepSessionEntity)

    @Query("SELECT * FROM sleep_movement_events ORDER BY timestampMillis DESC")
    fun observeAllSleepEvents(): Flow<List<SleepMovementEventEntity>>

    @Query("SELECT * FROM sleep_movement_events WHERE nightDateIso = :nightDateIso ORDER BY timestampMillis ASC")
    fun observeSleepEventsForNight(nightDateIso: String): Flow<List<SleepMovementEventEntity>>

    @Query("SELECT * FROM sleep_movement_events WHERE nightDateIso = :nightDateIso ORDER BY timestampMillis ASC")
    suspend fun getSleepEventsForNightOnce(nightDateIso: String): List<SleepMovementEventEntity>

    @Query("SELECT * FROM sleep_movement_events ORDER BY timestampMillis ASC")
    suspend fun getAllSleepEventsOnce(): List<SleepMovementEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleepEvent(event: SleepMovementEventEntity)

    @Query("DELETE FROM sleep_movement_events WHERE nightDateIso = :nightDateIso")
    suspend fun deleteSleepEventsForNight(nightDateIso: String)

    // Clear all local user data
    @Query("DELETE FROM workout_sessions")
    suspend fun deleteAllSessions()

    @Query("DELETE FROM cardio_entries")
    suspend fun deleteAllCardio()

    @Query("DELETE FROM split_days")
    suspend fun deleteAllSplitDays()

    @Query("DELETE FROM user_profile")
    suspend fun deleteAllProfile()

    @Query("DELETE FROM daily_steps")
    suspend fun deleteAllDailySteps()

    @Query("DELETE FROM exercise_links")
    suspend fun deleteAllExerciseLinks()

    @Query("DELETE FROM food_entries")
    suspend fun deleteAllFood()

    @Query("DELETE FROM sleep_sessions")
    suspend fun deleteAllSleepSessions()

    @Query("DELETE FROM sleep_movement_events")
    suspend fun deleteAllSleepEvents()

    @Transaction
    suspend fun clearAllUserData() {
        deleteAllSessions()
        deleteAllCardio()
        deleteAllSplitDays()
        deleteAllProfile()
        deleteAllDailySteps()
        deleteAllExerciseLinks()
        deleteAllFood()
        deleteAllSleepSessions()
        deleteAllSleepEvents()
    }
}
