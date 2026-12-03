package com.ironlog.notebook

import com.ironlog.notebook.data.*
import org.junit.Assert.*
import org.junit.Test

class CalorieAndFoodTest {

    @Test
    fun foodCatalog_hasRichFruitsCarbsAndCurries() {
        assertTrue("Expected 100+ fruits, found ${FoodCatalog.fruits.size}", FoodCatalog.fruits.size >= 100)
        assertTrue("Expected 70+ carbs, found ${FoodCatalog.carbs.size}", FoodCatalog.carbs.size >= 70)
        assertTrue("Expected 70+ curries, found ${FoodCatalog.curries.size}", FoodCatalog.curries.size >= 70)

        val mangoMatches = FoodCatalog.search("man", FoodType.FRUITS)
        assertTrue(mangoMatches.any { it.name.contains("Mango", ignoreCase = true) })

        val riceMatches = FoodCatalog.search("rice", FoodType.CARBS)
        assertTrue(riceMatches.any { it.name.contains("Rice", ignoreCase = true) })

        val paneerMatches = FoodCatalog.search("paneer", FoodType.CURRY)
        assertTrue(paneerMatches.any { it.name.contains("Paneer", ignoreCase = true) })
    }

    @Test
    fun calorieCalculator_computesActivityWiseTotalAndDeficit() {
        val profile = UserProfileEntity(
            name = "Vishal",
            age = 26,
            heightCm = 175.0,
            weightKg = 72.0,
            gender = "Male"
        )

        val benchSets = listOf(
            SetEntryEntity(exerciseEntryId = "e1", setNumber = 1, weightKg = 80.0, reps = 8),
            SetEntryEntity(exerciseEntryId = "e1", setNumber = 2, weightKg = 80.0, reps = 8),
            SetEntryEntity(exerciseEntryId = "e1", setNumber = 3, weightKg = 80.0, reps = 8)
        )
        val unloggedSets = listOf(
            SetEntryEntity(exerciseEntryId = "e2", setNumber = 1, weightKg = 0.0, reps = 0)
        )

        val session = SessionWithExercises(
            session = WorkoutSessionEntity(id = "s1", dateIso = "2026-12-03", workoutLabel = "Push"),
            exercises = listOf(
                ExerciseWithSets(
                    exercise = ExerciseEntryEntity(id = "e1", sessionId = "s1", exerciseName = "Bench Press", orderIndex = 0),
                    sets = benchSets
                ),
                ExerciseWithSets(
                    exercise = ExerciseEntryEntity(id = "e2", sessionId = "s1", exerciseName = "Lateral Raise", orderIndex = 1),
                    sets = unloggedSets
                )
            )
        )

        val walk = CardioEntryEntity(
            id = "c1",
            dateIso = "2026-12-03",
            activityType = "Running",
            durationMinutes = 30,
            distanceKm = 5.0,
            steps = 5000,
            calories = 0
        )

        val foods = listOf(
            FoodEntryEntity(dateIso = "2026-12-03", mealCategory = "Breakfast", foodType = "Fruits", foodName = "Banana (Medium)", totalCalories = 105),
            FoodEntryEntity(dateIso = "2026-12-03", mealCategory = "Lunch", foodType = "Carbs", foodName = "White Rice (Cooked)", totalCalories = 205),
            FoodEntryEntity(dateIso = "2026-12-03", mealCategory = "Lunch", foodType = "Curry", foodName = "Chicken Curry (Homestyle)", totalCalories = 285),
            FoodEntryEntity(dateIso = "2026-12-03", mealCategory = "Dinner", foodType = "Curry", foodName = "Dal Tadka", totalCalories = 195),
            FoodEntryEntity(dateIso = "2026-12-03", mealCategory = "Snack", foodType = "Fruits", foodName = "Apple (Medium)", totalCalories = 95),
            FoodEntryEntity(dateIso = "2026-12-03", mealCategory = "Extra", foodType = "Drinks", foodName = "Black Coffee", totalCalories = 2)
        )

        val summary = CalorieCalculator.buildDailySummary(
            dateIso = "2026-12-03",
            profile = profile,
            sessionsForDate = listOf(session),
            cardioForDate = listOf(walk),
            dailySteps = 8000, // 5000 covered by walk, 3000 extra
            foodForDate = foods
        )

        assertTrue(summary.totalWorkoutBurn > 0)
        assertEquals(0, summary.workoutBurns.first().exercises[1].calories)
        assertTrue(summary.totalCardioBurn >= 300)
        assertEquals(3000, summary.unloggedSteps)
        assertTrue(summary.extraStepsBurn > 0)
        assertEquals(
            summary.totalWorkoutBurn + summary.totalCardioBurn + summary.extraStepsBurn,
            summary.totalActivityBurn
        )
        assertEquals(887, summary.totalFoodIntake)
        assertEquals(summary.totalEnergyOut - summary.totalFoodIntake, summary.calorieDeficit)

        // Breakfast tiffins & Oats checks
        val dosa = FoodCatalog.search("dosa", FoodType.SOUTH_INDIAN)
        val idli = FoodCatalog.search("idli", FoodType.SOUTH_INDIAN)
        val paratha = FoodCatalog.search("paratha", FoodType.NORTH_INDIAN)
        val oats = FoodCatalog.search("oats", FoodType.OATS)
        assertTrue(dosa.isNotEmpty())
        assertTrue(idli.isNotEmpty())
        assertTrue(paratha.isNotEmpty())
        assertTrue(oats.isNotEmpty())

        // Fruit size scaling check
        val apple = FoodCatalog.search("apple", FoodType.FRUITS).first()
        assertTrue((apple.calories * FruitSize.SMALL.multiplier) < apple.calories)
        assertTrue((apple.calories * FruitSize.LARGE.multiplier) > apple.calories)

        // Morning-to-Night simple English day story check
        val story = CalorieCalculator.buildDayStory(
            summary = summary,
            sessionsForDate = listOf(session),
            cardioForDate = listOf(walk),
            foodForDate = foods,
            dailySteps = 8000
        )
        assertTrue(story.any { it.phase == "Morning" && it.text.contains("breakfast", ignoreCase = true) })
        assertTrue(story.any { it.phase == "Afternoon" && it.text.contains("lunch", ignoreCase = true) })
        assertTrue(story.any { it.phase == "Night" && it.text.contains("dinner", ignoreCase = true) })
        assertTrue(story.any { it.phase == "End of Day" && it.text.contains("8000 steps") })
    }
}
