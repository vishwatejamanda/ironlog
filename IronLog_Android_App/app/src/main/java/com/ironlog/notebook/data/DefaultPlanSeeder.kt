package com.ironlog.notebook.data

object DefaultPlanSeeder {
    const val TRAINING_NOTES =
        "Warm up before lifting. Use controlled technique and finish most working sets with 1–2 reps left in reserve. " +
            "Rest 2–3 minutes on compound lifts and 60–120 seconds on isolation exercises. " +
            "When you reach the top of the rep range with good form, increase the weight slightly."

    private data class PlannedExercise(
        val name: String,
        val sets: Int,
        val reps: String
    )

    private data class PlannedDay(
        val dayName: String,
        val workoutTitle: String,
        val exercises: List<PlannedExercise>
    )

    private val defaultPlan = listOf(
        PlannedDay(
            dayName = "Monday",
            workoutTitle = "Upper",
            exercises = listOf(
                PlannedExercise("Barbell Bench Press", 3, "6–8"),
                PlannedExercise("Chest-Supported Row", 3, "8–10"),
                PlannedExercise("Incline Dumbbell Press", 2, "8–12"),
                PlannedExercise("Lat Pulldown", 3, "8–12"),
                PlannedExercise("Dumbbell Lateral Raise", 3, "12–15"),
                PlannedExercise("EZ-Bar Curl", 2, "10–12"),
                PlannedExercise("Rope Triceps Pushdown", 2, "10–12")
            )
        ),
        PlannedDay(
            dayName = "Tuesday",
            workoutTitle = "Lower",
            exercises = listOf(
                PlannedExercise("Barbell Squat", 3, "6–10"),
                PlannedExercise("Romanian Deadlift", 3, "8–10"),
                PlannedExercise("Leg Press", 2, "10–12"),
                PlannedExercise("Seated Leg Curl", 3, "10–12"),
                PlannedExercise("Standing Calf Raise", 3, "12–15"),
                PlannedExercise("Hanging Knee Raise", 3, "10–15"),
                PlannedExercise("Cable Crunch", 2, "12–15")
            )
        ),
        PlannedDay(
            dayName = "Wednesday",
            workoutTitle = "Recovery",
            exercises = listOf(
                PlannedExercise("Easy Walk", 1, "20–30 min"),
                PlannedExercise("Light Mobility & Stretching", 1, "15–20 min")
            )
        ),
        PlannedDay(
            dayName = "Thursday",
            workoutTitle = "Push",
            exercises = listOf(
                PlannedExercise("Incline Smith Machine Press", 3, "8–12"),
                PlannedExercise("Machine Chest Press", 2, "10–12"),
                PlannedExercise("Seated Shoulder Press", 2, "8–12"),
                PlannedExercise("Cable Lateral Raise", 3, "12–15"),
                PlannedExercise("Pec Deck Fly", 2, "12–15"),
                PlannedExercise("Overhead Cable Triceps Extension", 2, "10–15"),
                PlannedExercise("Rope Triceps Pushdown", 2, "10–15")
            )
        ),
        PlannedDay(
            dayName = "Friday",
            workoutTitle = "Pull",
            exercises = listOf(
                PlannedExercise("Pull-Up / Assisted Pull-Up", 3, "6–10"),
                PlannedExercise("Seated Cable Row", 3, "8–12"),
                PlannedExercise("Single-Arm Lat Pulldown", 2, "10–12"),
                PlannedExercise("Reverse Pec Deck", 3, "12–15"),
                PlannedExercise("EZ-Bar Preacher Curl", 3, "10–12"),
                PlannedExercise("Incline Dumbbell Curl", 2, "10–12"),
                PlannedExercise("Hammer Curl", 2, "10–12")
            )
        ),
        PlannedDay(
            dayName = "Saturday",
            workoutTitle = "Legs + Abs",
            exercises = listOf(
                PlannedExercise("Hack Squat", 3, "8–12"),
                PlannedExercise("Bulgarian Split Squat", 2, "10 each leg"),
                PlannedExercise("Seated Leg Curl", 3, "10–12"),
                PlannedExercise("Leg Extension", 2, "12–15"),
                PlannedExercise("Standing Calf Raise", 3, "12–15"),
                PlannedExercise("Plank", 3, "40–60 sec"),
                PlannedExercise("Cable Crunch", 2, "12–15")
            )
        ),
        PlannedDay(
            dayName = "Sunday",
            workoutTitle = "Rest",
            exercises = listOf(
                PlannedExercise("Complete Rest", 1, "Full Day")
            )
        )
    )

    suspend fun seedIfEmpty(dao: WorkoutDao) {
        if (dao.getSplitDaysOnce().isEmpty()) {
            insertPlan(dao)
        }
    }

    suspend fun replaceWithDefaultPlan(dao: WorkoutDao) {
        dao.getSplitDaysOnce().forEach { dao.deleteSplitDay(it.day) }
        insertPlan(dao)
    }

    private suspend fun insertPlan(dao: WorkoutDao) {
        defaultPlan.forEachIndexed { dayIndex, plannedDay ->
            val dayEntity = SplitDayEntity(
                dayName = plannedDay.dayName,
                workoutTitle = plannedDay.workoutTitle,
                orderIndex = dayIndex
            )
            dao.insertSplitDay(dayEntity)
            plannedDay.exercises.forEachIndexed { exIndex, plannedEx ->
                dao.insertSplitExercise(
                    SplitExerciseEntity(
                        splitDayId = dayEntity.id,
                        exerciseName = plannedEx.name,
                        targetSets = plannedEx.sets,
                        targetReps = plannedEx.reps,
                        orderIndex = exIndex
                    )
                )
            }
        }
    }
}
