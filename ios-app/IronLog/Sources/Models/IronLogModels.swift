import Foundation
import SwiftData

@Model
final class WorkoutSession {
    @Attribute(.unique) var id: String
    var dateIso: String
    var workoutLabel: String
    var notes: String
    var createdAt: Int64

    @Relationship(deleteRule: .cascade, inverse: \ExerciseEntry.session)
    var exercises: [ExerciseEntry] = []

    init(
        id: String = UUID().uuidString,
        dateIso: String,
        workoutLabel: String,
        notes: String = "",
        createdAt: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    ) {
        self.id = id
        self.dateIso = dateIso
        self.workoutLabel = workoutLabel
        self.notes = notes
        self.createdAt = createdAt
    }
}

@Model
final class ExerciseEntry {
    @Attribute(.unique) var id: String
    var exerciseName: String
    var orderIndex: Int
    var session: WorkoutSession?

    @Relationship(deleteRule: .cascade, inverse: \SetEntry.exercise)
    var sets: [SetEntry] = []

    init(
        id: String = UUID().uuidString,
        exerciseName: String,
        orderIndex: Int = 0,
        session: WorkoutSession? = nil
    ) {
        self.id = id
        self.exerciseName = exerciseName
        self.orderIndex = orderIndex
        self.session = session
    }
}

@Model
final class SetEntry {
    @Attribute(.unique) var id: String
    var setNumber: Int
    var weightKg: Double
    var reps: Int
    var completed: Bool
    var exercise: ExerciseEntry?

    init(
        id: String = UUID().uuidString,
        setNumber: Int,
        weightKg: Double = 0.0,
        reps: Int = 0,
        completed: Bool = true,
        exercise: ExerciseEntry? = nil
    ) {
        self.id = id
        self.setNumber = setNumber
        self.weightKg = weightKg
        self.reps = reps
        self.completed = completed
        self.exercise = exercise
    }
}

@Model
final class SplitDay {
    @Attribute(.unique) var id: String
    var dayName: String
    var workoutTitle: String
    var orderIndex: Int

    @Relationship(deleteRule: .cascade, inverse: \SplitExercise.splitDay)
    var exercises: [SplitExercise] = []

    init(
        id: String = UUID().uuidString,
        dayName: String,
        workoutTitle: String,
        orderIndex: Int = 0
    ) {
        self.id = id
        self.dayName = dayName
        self.workoutTitle = workoutTitle
        self.orderIndex = orderIndex
    }
}

@Model
final class SplitExercise {
    @Attribute(.unique) var id: String
    var exerciseName: String
    var targetSets: Int
    var targetReps: String
    var orderIndex: Int
    var splitDay: SplitDay?

    init(
        id: String = UUID().uuidString,
        exerciseName: String,
        targetSets: Int = 3,
        targetReps: String = "8-12",
        orderIndex: Int = 0,
        splitDay: SplitDay? = nil
    ) {
        self.id = id
        self.exerciseName = exerciseName
        self.targetSets = targetSets
        self.targetReps = targetReps
        self.orderIndex = orderIndex
        self.splitDay = splitDay
    }
}

@Model
final class CardioEntry {
    @Attribute(.unique) var id: String
    var dateIso: String
    var activityType: String
    var durationMinutes: Int
    var distanceKm: Double
    var inclinePercent: Double
    var steps: Int
    var calories: Int
    var notes: String
    var createdAt: Int64

    init(
        id: String = UUID().uuidString,
        dateIso: String,
        activityType: String = "Walking",
        durationMinutes: Int = 25,
        distanceKm: Double = 0.0,
        inclinePercent: Double = 0.0,
        steps: Int = 0,
        calories: Int = 0,
        notes: String = "",
        createdAt: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    ) {
        self.id = id
        self.dateIso = dateIso
        self.activityType = activityType
        self.durationMinutes = durationMinutes
        self.distanceKm = distanceKm
        self.inclinePercent = inclinePercent
        self.steps = steps
        self.calories = calories
        self.notes = notes
        self.createdAt = createdAt
    }

    var paceMinPerKm: Double {
        distanceKm > 0 ? Double(durationMinutes) / distanceKm : 0
    }

    var speedKmH: Double {
        (durationMinutes > 0 && distanceKm > 0) ? distanceKm / (Double(durationMinutes) / 60.0) : 0
    }
}

@Model
final class UserProfile {
    @Attribute(.unique) var id: Int
    var name: String
    var age: Int
    var heightCm: Double
    var weightKg: Double
    var gender: String
    var dailyStepGoal: Int
    var dailyCalorieGoal: Int
    var dailyProteinGoalG: Int
    var breakfastPlan: String
    var lunchPlan: String
    var snackPlan: String
    var dinnerPlan: String
    var dietNotes: String
    var targetBedtimeHour: Int = 23
    var targetBedtimeMinute: Int = 0
    var targetWakeHour: Int = 7
    var targetWakeMinute: Int = 0
    var sleepGoalMinutes: Int = 480
    var updatedAt: Int64

    init(
        id: Int = 1,
        name: String = "",
        age: Int = 0,
        heightCm: Double = 0.0,
        weightKg: Double = 0.0,
        gender: String = "Male",
        dailyStepGoal: Int = 8000,
        dailyCalorieGoal: Int = 0,
        dailyProteinGoalG: Int = 0,
        breakfastPlan: String = "",
        lunchPlan: String = "",
        snackPlan: String = "",
        dinnerPlan: String = "",
        dietNotes: String = "",
        targetBedtimeHour: Int = 23,
        targetBedtimeMinute: Int = 0,
        targetWakeHour: Int = 7,
        targetWakeMinute: Int = 0,
        sleepGoalMinutes: Int = 480,
        updatedAt: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    ) {
        self.id = id
        self.name = name
        self.age = age
        self.heightCm = heightCm
        self.weightKg = weightKg
        self.gender = gender
        self.dailyStepGoal = dailyStepGoal
        self.dailyCalorieGoal = dailyCalorieGoal
        self.dailyProteinGoalG = dailyProteinGoalG
        self.breakfastPlan = breakfastPlan
        self.lunchPlan = lunchPlan
        self.snackPlan = snackPlan
        self.dinnerPlan = dinnerPlan
        self.dietNotes = dietNotes
        self.targetBedtimeHour = targetBedtimeHour
        self.targetBedtimeMinute = targetBedtimeMinute
        self.targetWakeHour = targetWakeHour
        self.targetWakeMinute = targetWakeMinute
        self.sleepGoalMinutes = sleepGoalMinutes
        self.updatedAt = updatedAt
    }

    var bmi: Double {
        guard heightCm > 50.0, weightKg > 10.0 else { return 0.0 }
        let m = heightCm / 100.0
        return weightKg / (m * m)
    }

    var bmiCategory: String {
        switch bmi {
        case ..<18.5: return "Underweight"
        case ..<25.0: return "Normal"
        case ..<30.0: return "Overweight"
        default: return "Obese"
        }
    }
}

@Model
final class DailySteps {
    @Attribute(.unique) var dateIso: String
    var steps: Int
    var goalSteps: Int
    var updatedAt: Int64

    init(
        dateIso: String,
        steps: Int = 0,
        goalSteps: Int = 8000,
        updatedAt: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    ) {
        self.dateIso = dateIso
        self.steps = steps
        self.goalSteps = goalSteps
        self.updatedAt = updatedAt
    }
}

@Model
final class ExerciseLink {
    @Attribute(.unique) var exerciseKey: String
    var customUrl: String
    var label: String

    init(exerciseKey: String, customUrl: String, label: String = "Custom Video / Guide") {
        self.exerciseKey = exerciseKey
        self.customUrl = customUrl
        self.label = label
    }
}

@Model
final class FoodEntry {
    @Attribute(.unique) var id: String
    var dateIso: String
    var mealCategory: String
    var foodType: String
    var foodName: String
    var quantity: Double
    var unitLabel: String
    var caloriesPerUnit: Int
    var totalCalories: Int
    var proteinG: Double
    var carbsG: Double
    var fatG: Double
    var notes: String
    var createdAt: Int64

    init(
        id: String = UUID().uuidString,
        dateIso: String,
        mealCategory: String = "Breakfast",
        foodType: String = "Fruits",
        foodName: String,
        quantity: Double = 1.0,
        unitLabel: String = "serving",
        caloriesPerUnit: Int = 0,
        totalCalories: Int = 0,
        proteinG: Double = 0.0,
        carbsG: Double = 0.0,
        fatG: Double = 0.0,
        notes: String = "",
        createdAt: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    ) {
        self.id = id
        self.dateIso = dateIso
        self.mealCategory = mealCategory
        self.foodType = foodType
        self.foodName = foodName
        self.quantity = quantity
        self.unitLabel = unitLabel
        self.caloriesPerUnit = caloriesPerUnit
        self.totalCalories = totalCalories
        self.proteinG = proteinG
        self.carbsG = carbsG
        self.fatG = fatG
        self.notes = notes
        self.createdAt = createdAt
    }
}

@Model
final class SleepSession {
    @Attribute(.unique) var id: String
    var dateIso: String
    var inBedAtMillis: Int64
    var sleepStartMillis: Int64
    var wakeTimeMillis: Int64
    var totalSleepMinutes: Int
    var awakeMinutes: Int
    var deepMinutes: Int
    var coreMinutes: Int
    var remMinutes: Int
    var sleepScore: Int
    var qualityPercent: Int
    var pickupCount: Int
    var postBedtimeSteps: Int
    var midNightSteps: Int
    var detectionStatus: String
    var source: String
    var segmentsJson: String
    var notes: String
    var createdAt: Int64

    init(
        id: String = UUID().uuidString,
        dateIso: String,
        inBedAtMillis: Int64,
        sleepStartMillis: Int64,
        wakeTimeMillis: Int64,
        totalSleepMinutes: Int,
        awakeMinutes: Int = 0,
        deepMinutes: Int = 0,
        coreMinutes: Int = 0,
        remMinutes: Int = 0,
        sleepScore: Int = 0,
        qualityPercent: Int = 0,
        pickupCount: Int = 0,
        postBedtimeSteps: Int = 0,
        midNightSteps: Int = 0,
        detectionStatus: String = "Manual",
        source: String = "Manual",
        segmentsJson: String = "[]",
        notes: String = "",
        createdAt: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    ) {
        self.id = id
        self.dateIso = dateIso
        self.inBedAtMillis = inBedAtMillis
        self.sleepStartMillis = sleepStartMillis
        self.wakeTimeMillis = wakeTimeMillis
        self.totalSleepMinutes = totalSleepMinutes
        self.awakeMinutes = awakeMinutes
        self.deepMinutes = deepMinutes
        self.coreMinutes = coreMinutes
        self.remMinutes = remMinutes
        self.sleepScore = sleepScore
        self.qualityPercent = qualityPercent
        self.pickupCount = pickupCount
        self.postBedtimeSteps = postBedtimeSteps
        self.midNightSteps = midNightSteps
        self.detectionStatus = detectionStatus
        self.source = source
        self.segmentsJson = segmentsJson
        self.notes = notes
        self.createdAt = createdAt
    }
}

@Model
final class SleepMovementEvent {
    @Attribute(.unique) var id: String
    var nightDateIso: String
    var timestampMillis: Int64
    var eventType: String
    var stepDelta: Int
    var eventDescription: String

    init(
        id: String = UUID().uuidString,
        nightDateIso: String,
        timestampMillis: Int64,
        eventType: String,
        stepDelta: Int = 0,
        eventDescription: String = ""
    ) {
        self.id = id
        self.nightDateIso = nightDateIso
        self.timestampMillis = timestampMillis
        self.eventType = eventType
        self.stepDelta = stepDelta
        self.eventDescription = eventDescription
    }
}

struct PreviousPerformance: Sendable {
    let dateIso: String
    let setsSummary: String
    let totalVolume: Double
    let maxWeight: Double
    let totalReps: Int
}

enum IronLogFormat {
    static func num(_ v: Double) -> String {
        if v.truncatingRemainder(dividingBy: 1.0) == 0.0 {
            return String(Int(v))
        }
        return String(format: "%.1f", v)
    }

    static func todayIso() -> String {
        isoFormatter.string(from: Date())
    }

    static let isoFormatter: DateFormatter = {
        let f = DateFormatter()
        f.calendar = Calendar(identifier: .gregorian)
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "yyyy-MM-dd"
        return f
    }()
}
