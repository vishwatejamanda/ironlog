package com.ironlog.notebook.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

data class ExerciseBurnItem(
    val exerciseName: String,
    val activeSetsCount: Int,
    val calories: Int
)

data class WorkoutSessionBurn(
    val sessionId: String,
    val workoutLabel: String,
    val totalCalories: Int,
    val exercises: List<ExerciseBurnItem>
)

data class CardioBurnItem(
    val id: String,
    val activityType: String,
    val durationMinutes: Int,
    val distanceKm: Double,
    val steps: Int,
    val calories: Int
)

data class DailyCalorieSummary(
    val dateIso: String,
    val bodyWeightKg: Double,
    val restingBmrCalories: Int,
    val workoutBurns: List<WorkoutSessionBurn>,
    val totalWorkoutBurn: Int,
    val cardioBurns: List<CardioBurnItem>,
    val totalCardioBurn: Int,
    val totalDailySteps: Int,
    val unloggedSteps: Int,
    val extraStepsBurn: Int,
    val totalActivityBurn: Int,
    val totalEnergyOut: Int,
    val totalFoodIntake: Int,
    val intakeByCategory: Map<String, Int>,
    val calorieDeficit: Int // Positive = Deficit (lost), Negative = Surplus
)

object CalorieCalculator {

    fun resolveBodyWeight(profile: UserProfileEntity?): Double {
        return profile?.weightKg?.takeIf { it in 25.0..300.0 } ?: 70.0
    }

    fun calculateBmr(profile: UserProfileEntity?): Int {
        val weight = resolveBodyWeight(profile)
        val height = profile?.heightCm ?: 0.0
        val age = profile?.age ?: 0
        return if (height > 80.0 && age in 10..110) {
            val base = (10.0 * weight) + (6.25 * height) - (5.0 * age)
            val genderOffset = when (profile?.gender?.lowercase()) {
                "female" -> -161.0
                "other", "neutral" -> -78.0
                else -> 5.0
            }
            (base + genderOffset).roundToInt().coerceAtLeast(1000)
        } else {
            (weight * 22.5).roundToInt().coerceAtLeast(1100)
        }
    }

    fun calculateExerciseCalories(
        exerciseName: String,
        sets: List<SetEntryEntity>,
        bodyWeightKg: Double
    ): Int {
        val activeSets = sets.filter { it.reps > 0 || it.weightKg > 0.0 }
        if (activeSets.isEmpty()) return 0

        val lower = exerciseName.trim().lowercase()
        val (met, minPerSet) = when {
            listOf(
                "burpee", "kettlebell", "thruster", "clean", "snatch",
                "squat", "deadlift", "lunge", "sled", "farmer", "battle rope"
            ).any { lower.contains(it) } -> 6.2 to 2.0

            listOf(
                "bench", "press", "row", "pull-up", "pull up", "chin",
                "dip", "pulldown", "leg press", "hip thrust", "romanian", "rdl",
                "push-up", "push up"
            ).any { lower.contains(it) } -> 5.2 to 1.8

            listOf(
                "plank", "crunch", "ab ", "abs", "hanging leg",
                "russian twist", "mountain climber", "core"
            ).any { lower.contains(it) } -> 4.2 to 1.3

            else -> 3.8 to 1.5
        }

        val durationMin = activeSets.size * minPerSet
        val baseKcal = ((met * 3.5 * bodyWeightKg) / 200.0) * durationMin

        val tonnage = activeSets.sumOf { it.weightKg * it.reps }
        val totalReps = activeSets.sumOf { it.reps }
        val workBonus = ((tonnage * 0.004) + (totalReps * 0.12)).coerceAtMost(baseKcal * 0.65)

        return (baseKcal + workBonus).roundToInt().coerceAtLeast(activeSets.size * 4)
    }

    fun estimateCardioCalories(
        activityType: String,
        durationMinutes: Int,
        distanceKm: Double,
        inclinePercent: Double,
        steps: Int,
        bodyWeightKg: Double
    ): Int {
        val lower = activityType.trim().lowercase()
        val isRun = lower.contains("run") || lower.contains("jog") || lower.contains("sprint")
        val isCycling = lower.contains("cycl") || lower.contains("bike")
        val isHiitOrJump = lower.contains("hiit") || lower.contains("skip") || lower.contains("jump")
        val isSwim = lower.contains("swim")

        val speedKmh = if (durationMinutes > 0 && distanceKm > 0.0) {
            distanceKm / (durationMinutes / 60.0)
        } else 0.0

        val met = when {
            isHiitOrJump -> 10.5
            isRun -> when {
                speedKmh >= 12.0 -> 11.8
                speedKmh >= 10.0 -> 10.2
                speedKmh >= 8.0 -> 8.8
                else -> 8.0
            } + (inclinePercent * 0.25)
            isCycling -> when {
                speedKmh >= 22.0 -> 9.0
                speedKmh >= 16.0 -> 7.2
                else -> 5.8
            }
            isSwim -> 7.2
            else -> {
                val baseWalkMet = when {
                    speedKmh >= 6.0 -> 4.8
                    speedKmh >= 4.8 -> 4.0
                    else -> 3.5
                }
                baseWalkMet + (inclinePercent * 0.35)
            }
        }.coerceIn(2.5, 16.0)

        val durationBurn = if (durationMinutes > 0) {
            ((met * 3.5 * bodyWeightKg) / 200.0) * durationMinutes
        } else 0.0

        val distanceBurn = if (distanceKm > 0.0) {
            val factor = when {
                isRun -> 1.03
                isCycling -> 0.42
                else -> 0.72
            }
            distanceKm * bodyWeightKg * factor
        } else 0.0

        val stepBurn = if (steps > 0) {
            steps * 0.04 * (bodyWeightKg / 70.0)
        } else 0.0

        return maxOf(durationBurn, distanceBurn, stepBurn).roundToInt().coerceAtLeast(0)
    }

    fun calculateCardioCalories(entry: CardioEntryEntity, bodyWeightKg: Double): Int {
        if (entry.calories > 0) return entry.calories
        return estimateCardioCalories(
            activityType = entry.activityType,
            durationMinutes = entry.durationMinutes,
            distanceKm = entry.distanceKm,
            inclinePercent = entry.inclinePercent,
            steps = entry.steps,
            bodyWeightKg = bodyWeightKg
        )
    }

    fun calculateStepsCalories(steps: Int, bodyWeightKg: Double): Int {
        if (steps <= 0) return 0
        return (steps * 0.04 * (bodyWeightKg / 70.0)).roundToInt().coerceAtLeast(1)
    }

    fun buildDailySummary(
        dateIso: String,
        profile: UserProfileEntity?,
        sessionsForDate: List<SessionWithExercises>,
        cardioForDate: List<CardioEntryEntity>,
        dailySteps: Int,
        foodForDate: List<FoodEntryEntity>
    ): DailyCalorieSummary {
        val weight = resolveBodyWeight(profile)
        val bmr = calculateBmr(profile)

        val workoutBurns = sessionsForDate.sortedBy { it.session.createdAt }.map { sb ->
            val exBurns = sb.exercises.sortedBy { it.exercise.orderIndex }.map { ex ->
                val activeCount = ex.sets.count { it.reps > 0 || it.weightKg > 0.0 }
                ExerciseBurnItem(
                    exerciseName = ex.exercise.exerciseName,
                    activeSetsCount = activeCount,
                    calories = calculateExerciseCalories(ex.exercise.exerciseName, ex.sets, weight)
                )
            }
            WorkoutSessionBurn(
                sessionId = sb.session.id,
                workoutLabel = sb.session.workoutLabel,
                totalCalories = exBurns.sumOf { it.calories },
                exercises = exBurns
            )
        }
        val totalWorkoutBurn = workoutBurns.sumOf { it.totalCalories }

        val cardioBurns = cardioForDate.sortedBy { it.createdAt }.map { c ->
            CardioBurnItem(
                id = c.id,
                activityType = c.activityType,
                durationMinutes = c.durationMinutes,
                distanceKm = c.distanceKm,
                steps = c.steps,
                calories = calculateCardioCalories(c, weight)
            )
        }
        val totalCardioBurn = cardioBurns.sumOf { it.calories }

        val loggedCardioSteps = cardioForDate.sumOf { it.steps }
        val unloggedSteps = (dailySteps - loggedCardioSteps).coerceAtLeast(0)
        val extraStepsBurn = calculateStepsCalories(unloggedSteps, weight)

        val totalActivityBurn = totalWorkoutBurn + totalCardioBurn + extraStepsBurn
        val totalEnergyOut = bmr + totalActivityBurn

        val totalFoodIntake = foodForDate.sumOf { it.totalCalories }
        val intakeByCategory = foodForDate
            .groupBy { it.mealCategory }
            .mapValues { (_, list) -> list.sumOf { it.totalCalories } }

        val deficit = totalEnergyOut - totalFoodIntake

        return DailyCalorieSummary(
            dateIso = dateIso,
            bodyWeightKg = weight,
            restingBmrCalories = bmr,
            workoutBurns = workoutBurns,
            totalWorkoutBurn = totalWorkoutBurn,
            cardioBurns = cardioBurns,
            totalCardioBurn = totalCardioBurn,
            totalDailySteps = dailySteps,
            unloggedSteps = unloggedSteps,
            extraStepsBurn = extraStepsBurn,
            totalActivityBurn = totalActivityBurn,
            totalEnergyOut = totalEnergyOut,
            totalFoodIntake = totalFoodIntake,
            intakeByCategory = intakeByCategory,
            calorieDeficit = deficit
        )
    }

    data class DayTimelineLine(
        val phase: String,
        val text: String
    )

    fun buildDayStory(
        summary: DailyCalorieSummary,
        sessionsForDate: List<SessionWithExercises>,
        cardioForDate: List<CardioEntryEntity>,
        foodForDate: List<FoodEntryEntity>,
        dailySteps: Int,
        sleepForDate: SleepSessionEntity? = null
    ): List<DayTimelineLine> {
        val hasAnything = sessionsForDate.isNotEmpty() ||
            cardioForDate.isNotEmpty() ||
            foodForDate.isNotEmpty() ||
            dailySteps > 0 ||
            sleepForDate != null

        if (!hasAnything) {
            return listOf(
                DayTimelineLine(
                    phase = "Summary",
                    text = "Nothing was logged on this date."
                )
            )
        }

        val lines = mutableListOf<DayTimelineLine>()
        val timeFmt = DateTimeFormatter.ofPattern("hh:mm a")
        val zone = ZoneId.systemDefault()

        fun hourOf(ts: Long): Int =
            runCatching { Instant.ofEpochMilli(ts).atZone(zone).hour }.getOrDefault(12)

        fun timeLabel(ts: Long): String =
            runCatching { Instant.ofEpochMilli(ts).atZone(zone).format(timeFmt) }.getOrDefault("")

        fun formatQty(q: Double): String =
            if (q % 1.0 == 0.0) q.toInt().toString() else String.format("%.1f", q)

        if (sleepForDate != null) {
            if (sleepForDate.totalSleepMinutes == 0) {
                lines.add(
                    DayTimelineLine(
                        "Sleep",
                        "No continuous sleep recorded overnight (${sleepForDate.postBedtimeSteps} steps detected)."
                    )
                )
            } else {
                val wakeStr = timeLabel(sleepForDate.wakeTimeMillis)
                val delayPart = if (sleepForDate.postBedtimeSteps > 0) " (${sleepForDate.postBedtimeSteps} post-bedtime steps)" else ""
                lines.add(
                    DayTimelineLine(
                        "Sleep",
                        "Slept ${SleepEngine.formatDuration(sleepForDate.totalSleepMinutes)} (Score ${sleepForDate.sleepScore}, ${sleepForDate.qualityPercent}% quality), waking up at $wakeStr$delayPart."
                    )
                )
            }
        }

        fun describeFoods(category: String): String? {
            val items = foodForDate.filter { it.mealCategory.equals(category, ignoreCase = true) }
            if (items.isEmpty()) return null
            val total = items.sumOf { it.totalCalories }
            val names = items.joinToString(", ") { f ->
                val qPrefix = if (f.quantity != 1.0) "${formatQty(f.quantity)}× " else ""
                "$qPrefix${f.foodName}"
            }
            return "$names ($total kcal)"
        }

        data class ActivityEvent(
            val createdAt: Long,
            val hour: Int,
            val description: String
        )

        val activities = mutableListOf<ActivityEvent>()
        cardioForDate.forEach { c ->
            val kcal = calculateCardioCalories(c, summary.bodyWeightKg)
            val distPart = if (c.distanceKm > 0) " covering ${formatQty(c.distanceKm)} km" else ""
            val t = timeLabel(c.createdAt)
            val atTime = if (t.isNotEmpty()) " at $t" else ""
            activities.add(
                ActivityEvent(
                    createdAt = c.createdAt,
                    hour = hourOf(c.createdAt),
                    description = "Did ${c.activityType} for ${c.durationMinutes} min$distPart$atTime and burned $kcal kcal."
                )
            )
        }
        sessionsForDate.forEach { sb ->
            val sessKcal = sb.exercises.sumOf {
                calculateExerciseCalories(it.exercise.exerciseName, it.sets, summary.bodyWeightKg)
            }
            val exNames = sb.exercises.sortedBy { it.exercise.orderIndex }
                .take(4)
                .joinToString(", ") { it.exercise.exerciseName }
            val exText = if (exNames.isNotEmpty()) " ($exNames)" else ""
            val t = timeLabel(sb.session.createdAt)
            val atTime = if (t.isNotEmpty()) " at $t" else ""
            activities.add(
                ActivityEvent(
                    createdAt = sb.session.createdAt,
                    hour = hourOf(sb.session.createdAt),
                    description = "Finished ${sb.session.workoutLabel}$exText$atTime and burned $sessKcal kcal."
                )
            )
        }
        val sortedActivities = activities.sortedBy { it.createdAt }

        // Morning
        describeFoods("Breakfast")?.let {
            lines.add(DayTimelineLine("Morning", "For breakfast, had $it."))
        }
        sortedActivities.filter { it.hour < 12 }.forEach {
            lines.add(DayTimelineLine("Morning", it.description))
        }

        // Afternoon
        describeFoods("Lunch")?.let {
            lines.add(DayTimelineLine("Afternoon", "For lunch, ate $it."))
        }
        sortedActivities.filter { it.hour in 12..16 }.forEach {
            lines.add(DayTimelineLine("Afternoon", it.description))
        }

        // Evening
        describeFoods("Snack")?.let {
            lines.add(DayTimelineLine("Evening", "Had snacks: $it."))
        }
        sortedActivities.filter { it.hour >= 17 }.forEach {
            lines.add(DayTimelineLine("Evening", it.description))
        }

        // Night
        describeFoods("Dinner")?.let {
            lines.add(DayTimelineLine("Night", "For dinner, had $it."))
        }
        describeFoods("Extra")?.let {
            lines.add(DayTimelineLine("Extra", "Also had extras: $it."))
        }

        // Full Day Conclusion
        val balanceWord = if (summary.calorieDeficit >= 0) "calorie deficit" else "calorie surplus"
        val stepsPart = if (dailySteps > 0) "walked $dailySteps steps, " else ""
        lines.add(
            DayTimelineLine(
                phase = "End of Day",
                text = "You ${stepsPart}burned ${summary.totalActivityBurn} activity kcal, ate ${summary.totalFoodIntake} kcal, and finished with a ${abs(summary.calorieDeficit)} kcal $balanceWord."
            )
        )

        return lines
    }
}
