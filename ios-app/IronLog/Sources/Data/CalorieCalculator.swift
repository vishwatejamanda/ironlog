import Foundation

struct ExerciseBurnItem: Identifiable, Sendable {
    let id = UUID()
    let exerciseName: String
    let activeSetsCount: Int
    let calories: Int
}

struct WorkoutSessionBurn: Identifiable, Sendable {
    let id: String
    let workoutLabel: String
    let totalCalories: Int
    let exercises: [ExerciseBurnItem]
}

struct CardioBurnItem: Identifiable, Sendable {
    let id: String
    let activityType: String
    let durationMinutes: Int
    let distanceKm: Double
    let steps: Int
    let calories: Int
}

struct DailyCalorieSummary: Sendable {
    let dateIso: String
    let bodyWeightKg: Double
    let restingBmrCalories: Int
    let workoutBurns: [WorkoutSessionBurn]
    let totalWorkoutBurn: Int
    let cardioBurns: [CardioBurnItem]
    let totalCardioBurn: Int
    let totalDailySteps: Int
    let unloggedSteps: Int
    let extraStepsBurn: Int
    let totalActivityBurn: Int
    let totalEnergyOut: Int
    let totalFoodIntake: Int
    let intakeByCategory: [String: Int]
    let calorieDeficit: Int // Positive = Deficit, Negative = Surplus
}

enum CalorieCalculator {
    static func resolveBodyWeight(_ profile: UserProfile?) -> Double {
        if let w = profile?.weightKg, (25.0...300.0).contains(w) {
            return w
        }
        return 70.0
    }

    static func calculateBmr(_ profile: UserProfile?) -> Int {
        let weight = resolveBodyWeight(profile)
        let height = profile?.heightCm ?? 0.0
        let age = profile?.age ?? 0
        if height > 80.0 && (10...110).contains(age) {
            let base = (10.0 * weight) + (6.25 * height) - (5.0 * Double(age))
            let genderOffset: Double = switch profile?.gender.lowercased() {
            case "female": -161.0
            case "other", "neutral": -78.0
            default: 5.0
            }
            return max(Int((base + genderOffset).rounded()), 1000)
        } else {
            return max(Int((weight * 22.5).rounded()), 1100)
        }
    }

    static func calculateExerciseCalories(
        exerciseName: String,
        sets: [SetEntry],
        bodyWeightKg: Double
    ) -> Int {
        let activeSets = sets.filter { $0.reps > 0 || $0.weightKg > 0.0 }
        guard !activeSets.isEmpty else { return 0 }

        let lower = exerciseName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let (met, minPerSet): (Double, Double) = {
            let heavy = ["burpee", "kettlebell", "thruster", "clean", "snatch",
                         "squat", "deadlift", "lunge", "sled", "farmer", "battle rope"]
            if heavy.contains(where: { lower.contains($0) }) { return (6.2, 2.0) }

            let compound = ["bench", "press", "row", "pull-up", "pull up", "chin",
                            "dip", "pulldown", "leg press", "hip thrust", "romanian", "rdl",
                            "push-up", "push up"]
            if compound.contains(where: { lower.contains($0) }) { return (5.2, 1.8) }

            let core = ["plank", "crunch", "ab ", "abs", "hanging leg",
                        "russian twist", "mountain climber", "core"]
            if core.contains(where: { lower.contains($0) }) { return (4.2, 1.3) }

            return (3.8, 1.5)
        }()

        let durationMin = Double(activeSets.count) * minPerSet
        let baseKcal = ((met * 3.5 * bodyWeightKg) / 200.0) * durationMin

        let tonnage = activeSets.reduce(0.0) { $0 + $1.weightKg * Double($1.reps) }
        let totalReps = activeSets.reduce(0) { $0 + $1.reps }
        let workBonus = min((tonnage * 0.004) + (Double(totalReps) * 0.12), baseKcal * 0.65)

        return max(Int((baseKcal + workBonus).rounded()), activeSets.count * 4)
    }

    static func estimateCardioCalories(
        activityType: String,
        durationMinutes: Int,
        distanceKm: Double,
        inclinePercent: Double,
        steps: Int,
        bodyWeightKg: Double
    ) -> Int {
        let lower = activityType.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let isRun = lower.contains("run") || lower.contains("jog") || lower.contains("sprint")
        let isCycling = lower.contains("cycl") || lower.contains("bike")
        let isHiitOrJump = lower.contains("hiit") || lower.contains("skip") || lower.contains("jump")
        let isSwim = lower.contains("swim")

        let speedKmh = (durationMinutes > 0 && distanceKm > 0.0)
            ? distanceKm / (Double(durationMinutes) / 60.0)
            : 0.0

        let rawMet: Double = {
            if isHiitOrJump { return 10.5 }
            if isRun {
                let base: Double = speedKmh >= 12.0 ? 11.8 : speedKmh >= 10.0 ? 10.2 : speedKmh >= 8.0 ? 8.8 : 8.0
                return base + (inclinePercent * 0.25)
            }
            if isCycling {
                return speedKmh >= 22.0 ? 9.0 : speedKmh >= 16.0 ? 7.2 : 5.8
            }
            if isSwim { return 7.2 }
            let baseWalk: Double = speedKmh >= 6.0 ? 4.8 : speedKmh >= 4.8 ? 4.0 : 3.5
            return baseWalk + (inclinePercent * 0.35)
        }()
        let met = min(max(rawMet, 2.5), 16.0)

        let durationBurn = durationMinutes > 0
            ? ((met * 3.5 * bodyWeightKg) / 200.0) * Double(durationMinutes)
            : 0.0

        let distanceBurn: Double = {
            guard distanceKm > 0.0 else { return 0.0 }
            let factor = isRun ? 1.03 : (isCycling ? 0.42 : 0.72)
            return distanceKm * bodyWeightKg * factor
        }()

        let stepBurn = steps > 0 ? Double(steps) * 0.04 * (bodyWeightKg / 70.0) : 0.0

        return max(Int(max(durationBurn, distanceBurn, stepBurn).rounded()), 0)
    }

    static func calculateCardioCalories(entry: CardioEntry, bodyWeightKg: Double) -> Int {
        if entry.calories > 0 { return entry.calories }
        return estimateCardioCalories(
            activityType: entry.activityType,
            durationMinutes: entry.durationMinutes,
            distanceKm: entry.distanceKm,
            inclinePercent: entry.inclinePercent,
            steps: entry.steps,
            bodyWeightKg: bodyWeightKg
        )
    }

    static func calculateStepsCalories(steps: Int, bodyWeightKg: Double) -> Int {
        guard steps > 0 else { return 0 }
        return max(Int((Double(steps) * 0.04 * (bodyWeightKg / 70.0)).rounded()), 1)
    }

    static func buildDailySummary(
        dateIso: String,
        profile: UserProfile?,
        sessionsForDate: [WorkoutSession],
        cardioForDate: [CardioEntry],
        dailySteps: Int,
        foodForDate: [FoodEntry]
    ) -> DailyCalorieSummary {
        let weight = resolveBodyWeight(profile)
        let bmr = calculateBmr(profile)

        let workoutBurns = sessionsForDate.sorted { $0.createdAt < $1.createdAt }.map { session in
            let exBurns = session.exercises.sorted { $0.orderIndex < $1.orderIndex }.map { ex in
                let activeCount = ex.sets.filter { $0.reps > 0 || $0.weightKg > 0.0 }.count
                return ExerciseBurnItem(
                    exerciseName: ex.exerciseName,
                    activeSetsCount: activeCount,
                    calories: calculateExerciseCalories(exerciseName: ex.exerciseName, sets: ex.sets, bodyWeightKg: weight)
                )
            }
            return WorkoutSessionBurn(
                id: session.id,
                workoutLabel: session.workoutLabel,
                totalCalories: exBurns.reduce(0) { $0 + $1.calories },
                exercises: exBurns
            )
        }
        let totalWorkoutBurn = workoutBurns.reduce(0) { $0 + $1.totalCalories }

        let cardioBurns = cardioForDate.sorted { $0.createdAt < $1.createdAt }.map { c in
            CardioBurnItem(
                id: c.id,
                activityType: c.activityType,
                durationMinutes: c.durationMinutes,
                distanceKm: c.distanceKm,
                steps: c.steps,
                calories: calculateCardioCalories(entry: c, bodyWeightKg: weight)
            )
        }
        let totalCardioBurn = cardioBurns.reduce(0) { $0 + $1.calories }

        let loggedCardioSteps = cardioForDate.reduce(0) { $0 + $1.steps }
        let unloggedSteps = max(dailySteps - loggedCardioSteps, 0)
        let extraStepsBurn = calculateStepsCalories(steps: unloggedSteps, bodyWeightKg: weight)

        let totalActivityBurn = totalWorkoutBurn + totalCardioBurn + extraStepsBurn
        let totalEnergyOut = bmr + totalActivityBurn

        let totalFoodIntake = foodForDate.reduce(0) { $0 + $1.totalCalories }
        var intakeByCat: [String: Int] = [:]
        for f in foodForDate {
            intakeByCat[f.mealCategory, default: 0] += f.totalCalories
        }

        return DailyCalorieSummary(
            dateIso: dateIso,
            bodyWeightKg: weight,
            restingBmrCalories: bmr,
            workoutBurns: workoutBurns,
            totalWorkoutBurn: totalWorkoutBurn,
            cardioBurns: cardioBurns,
            totalCardioBurn: totalCardioBurn,
            totalDailySteps: dailySteps,
            unloggedSteps: unloggedSteps,
            extraStepsBurn: extraStepsBurn,
            totalActivityBurn: totalActivityBurn,
            totalEnergyOut: totalEnergyOut,
            totalFoodIntake: totalFoodIntake,
            intakeByCategory: intakeByCat,
            calorieDeficit: totalEnergyOut - totalFoodIntake
        )
    }
}
