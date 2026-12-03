package com.ironlog.notebook.data

import androidx.room.*
import java.util.UUID

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dateIso: String, // YYYY-MM-DD (never overwritten across dates)
    val workoutLabel: String, // e.g. Push, Pull, Legs, Upper, Custom
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "exercise_entries",
    foreignKeys = [ForeignKey(
        entity = WorkoutSessionEntity::class,
        parentColumns = ["id"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("sessionId"), Index("exerciseName")]
)
data class ExerciseEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val sessionId: String,
    val exerciseName: String,
    val orderIndex: Int = 0
)

@Entity(
    tableName = "set_entries",
    foreignKeys = [ForeignKey(
        entity = ExerciseEntryEntity::class,
        parentColumns = ["id"],
        childColumns = ["exerciseEntryId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("exerciseEntryId")]
)
data class SetEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val exerciseEntryId: String,
    val setNumber: Int,
    val weightKg: Double = 0.0,
    val reps: Int = 0,
    val completed: Boolean = true
)

@Entity(tableName = "split_days")
data class SplitDayEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dayName: String, // e.g., Monday, Day 1, Push
    val workoutTitle: String,
    val orderIndex: Int = 0
)

@Entity(
    tableName = "split_exercises",
    foreignKeys = [ForeignKey(
        entity = SplitDayEntity::class,
        parentColumns = ["id"],
        childColumns = ["splitDayId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("splitDayId")]
)
data class SplitExerciseEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val splitDayId: String,
    val exerciseName: String,
    val targetSets: Int = 3,
    val targetReps: String = "8-12",
    val orderIndex: Int = 0
)

data class ExerciseWithSets(
    @Embedded val exercise: ExerciseEntryEntity,
    @Relation(parentColumn = "id", entityColumn = "exerciseEntryId")
    val sets: List<SetEntryEntity>
)

data class SessionWithExercises(
    @Embedded val session: WorkoutSessionEntity,
    @Relation(entity = ExerciseEntryEntity::class, parentColumn = "id", entityColumn = "sessionId")
    val exercises: List<ExerciseWithSets>
)

data class SplitDayWithExercises(
    @Embedded val day: SplitDayEntity,
    @Relation(parentColumn = "id", entityColumn = "splitDayId")
    val exercises: List<SplitExerciseEntity>
)

data class PreviousPerformance(
    val dateIso: String,
    val sets: List<SetEntryEntity>,
    val totalVolume: Double,
    val maxWeight: Double,
    val totalReps: Int
)

@Entity(tableName = "cardio_entries")
data class CardioEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dateIso: String,
    val activityType: String = "Walking", // Walking, Running, Treadmill, Outdoor
    val durationMinutes: Int = 25,
    val distanceKm: Double = 0.0,
    val inclinePercent: Double = 0.0,
    val steps: Int = 0,
    val calories: Int = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val age: Int = 0,
    val heightCm: Double = 0.0,
    val weightKg: Double = 0.0,
    val gender: String = "Male",
    val dailyStepGoal: Int = 8000,
    val dailyCalorieGoal: Int = 0,
    val dailyProteinGoalG: Int = 0,
    val breakfastPlan: String = "",
    val lunchPlan: String = "",
    val snackPlan: String = "",
    val dinnerPlan: String = "",
    val dietNotes: String = "",
    val targetBedtimeHour: Int = 23,
    val targetBedtimeMinute: Int = 0,
    val targetWakeHour: Int = 7,
    val targetWakeMinute: Int = 0,
    val sleepGoalMinutes: Int = 480,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_steps")
data class DailyStepsEntity(
    @PrimaryKey val dateIso: String,
    val steps: Int = 0,
    val goalSteps: Int = 8000,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "exercise_links")
data class ExerciseLinkEntity(
    @PrimaryKey val exerciseKey: String,
    val customUrl: String,
    val label: String = "Custom Video / Guide"
)

@Entity(tableName = "food_entries", indices = [Index("dateIso")])
data class FoodEntryEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dateIso: String, // YYYY-MM-DD
    val mealCategory: String = "Breakfast", // Breakfast, Lunch, Dinner, Snack, Extra
    val foodType: String = "Fruits", // Fruits, Carbs, Curry, Protein, Vegetables, Drinks, Snacks & Extra, Custom
    val foodName: String,
    val quantity: Double = 1.0,
    val unitLabel: String = "serving",
    val caloriesPerUnit: Int = 0,
    val totalCalories: Int = 0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sleep_sessions", indices = [Index("dateIso")])
data class SleepSessionEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val dateIso: String, // Wake-up date YYYY-MM-DD
    val inBedAtMillis: Long,
    val sleepStartMillis: Long,
    val wakeTimeMillis: Long,
    val totalSleepMinutes: Int,
    val awakeMinutes: Int = 0,
    val deepMinutes: Int = 0,
    val coreMinutes: Int = 0,
    val remMinutes: Int = 0,
    val sleepScore: Int = 0,
    val qualityPercent: Int = 0,
    val pickupCount: Int = 0,
    val postBedtimeSteps: Int = 0,
    val midNightSteps: Int = 0,
    val detectionStatus: String = "Manual", // Confirmed, Auto-Detected, Delayed by Steps, Delayed by Screen, All-Nighter, Manual
    val source: String = "Manual", // PhoneSensors, Manual, HealthSync
    val segmentsJson: String = "[]",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sleep_movement_events", indices = [Index("nightDateIso")])
data class SleepMovementEventEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val nightDateIso: String, // Wake-up date YYYY-MM-DD
    val timestampMillis: Long,
    val eventType: String, // POST_BEDTIME_STEPS, POST_BEDTIME_SCREEN, STILLNESS_START, MIDNIGHT_WAKE_STEPS, MIDNIGHT_SCREEN_PICKUP, MORNING_WAKE_STEPS, ALL_NIGHT_ACTIVE
    val stepDelta: Int = 0,
    val description: String = ""
)
