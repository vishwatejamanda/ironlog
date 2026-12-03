import Foundation
import SwiftData

struct IronLogBackupPayload: Codable, Sendable {
    var app: String = "IronLog"
    var version: Int = 4
    var exportedAt: Int64 = Int64(Date().timeIntervalSince1970 * 1000)
    var sessions: [SessionDTO] = []
    var splits: [SplitDayDTO] = []
    var cardio: [CardioDTO] = []
    var profile: ProfileDTO?
    var dailySteps: [DailyStepsDTO] = []
    var exerciseLinks: [ExerciseLinkDTO] = []
    var foodEntries: [FoodDTO] = []

    struct SessionDTO: Codable, Sendable {
        var id: String
        var dateIso: String
        var workoutLabel: String
        var notes: String
        var createdAt: Int64
        var exercises: [ExerciseDTO]
    }

    struct ExerciseDTO: Codable, Sendable {
        var id: String
        var exerciseName: String
        var orderIndex: Int
        var sets: [SetDTO]
    }

    struct SetDTO: Codable, Sendable {
        var id: String
        var setNumber: Int
        var weightKg: Double
        var reps: Int
        var completed: Bool
    }

    struct SplitDayDTO: Codable, Sendable {
        var id: String
        var dayName: String
        var workoutTitle: String
        var orderIndex: Int
        var exercises: [SplitExerciseDTO]
    }

    struct SplitExerciseDTO: Codable, Sendable {
        var id: String
        var exerciseName: String
        var targetSets: Int
        var targetReps: String
        var orderIndex: Int
    }

    struct CardioDTO: Codable, Sendable {
        var id: String
        var dateIso: String
        var activityType: String
        var durationMinutes: Int
        var distanceKm: Double
        var inclinePercent: Double
        var steps: Int
        var calories: Int
        var notes: String
        var createdAt: Int64
    }

    struct ProfileDTO: Codable, Sendable {
        var name: String
        var age: Int
        var heightCm: Double
        var weightKg: Double
        var gender: String?
        var dailyStepGoal: Int
        var dailyCalorieGoal: Int
        var dailyProteinGoalG: Int
        var breakfastPlan: String
        var lunchPlan: String
        var snackPlan: String
        var dinnerPlan: String
        var dietNotes: String
    }

    struct DailyStepsDTO: Codable, Sendable {
        var dateIso: String
        var steps: Int
        var goalSteps: Int
        var updatedAt: Int64
    }

    struct ExerciseLinkDTO: Codable, Sendable {
        var exerciseKey: String
        var customUrl: String
        var label: String
    }

    struct FoodDTO: Codable, Sendable {
        var id: String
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
    }
}

enum BackupManager {
    @MainActor
    static func exportToJSON(context: ModelContext) throws -> String {
        let sessions = (try? context.fetch(FetchDescriptor<WorkoutSession>())) ?? []
        let splits = (try? context.fetch(FetchDescriptor<SplitDay>())) ?? []
        let cardio = (try? context.fetch(FetchDescriptor<CardioEntry>())) ?? []
        let profiles = (try? context.fetch(FetchDescriptor<UserProfile>())) ?? []
        let dailySteps = (try? context.fetch(FetchDescriptor<DailySteps>())) ?? []
        let links = (try? context.fetch(FetchDescriptor<ExerciseLink>())) ?? []
        let foods = (try? context.fetch(FetchDescriptor<FoodEntry>())) ?? []

        let sessionDTOs = sessions.map { s in
            IronLogBackupPayload.SessionDTO(
                id: s.id,
                dateIso: s.dateIso,
                workoutLabel: s.workoutLabel,
                notes: s.notes,
                createdAt: s.createdAt,
                exercises: s.exercises.sorted { $0.orderIndex < $1.orderIndex }.map { ex in
                    IronLogBackupPayload.ExerciseDTO(
                        id: ex.id,
                        exerciseName: ex.exerciseName,
                        orderIndex: ex.orderIndex,
                        sets: ex.sets.sorted { $0.setNumber < $1.setNumber }.map { st in
                            IronLogBackupPayload.SetDTO(
                                id: st.id,
                                setNumber: st.setNumber,
                                weightKg: st.weightKg,
                                reps: st.reps,
                                completed: st.completed
                            )
                        }
                    )
                }
            )
        }

        let splitDTOs = splits.sorted { $0.orderIndex < $1.orderIndex }.map { sp in
            IronLogBackupPayload.SplitDayDTO(
                id: sp.id,
                dayName: sp.dayName,
                workoutTitle: sp.workoutTitle,
                orderIndex: sp.orderIndex,
                exercises: sp.exercises.sorted { $0.orderIndex < $1.orderIndex }.map { spe in
                    IronLogBackupPayload.SplitExerciseDTO(
                        id: spe.id,
                        exerciseName: spe.exerciseName,
                        targetSets: spe.targetSets,
                        targetReps: spe.targetReps,
                        orderIndex: spe.orderIndex
                    )
                }
            )
        }

        let cardioDTOs = cardio.map { c in
            IronLogBackupPayload.CardioDTO(
                id: c.id,
                dateIso: c.dateIso,
                activityType: c.activityType,
                durationMinutes: c.durationMinutes,
                distanceKm: c.distanceKm,
                inclinePercent: c.inclinePercent,
                steps: c.steps,
                calories: c.calories,
                notes: c.notes,
                createdAt: c.createdAt
            )
        }

        let profileDTO = profiles.first.map { p in
            IronLogBackupPayload.ProfileDTO(
                name: p.name,
                age: p.age,
                heightCm: p.heightCm,
                weightKg: p.weightKg,
                gender: p.gender,
                dailyStepGoal: p.dailyStepGoal,
                dailyCalorieGoal: p.dailyCalorieGoal,
                dailyProteinGoalG: p.dailyProteinGoalG,
                breakfastPlan: p.breakfastPlan,
                lunchPlan: p.lunchPlan,
                snackPlan: p.snackPlan,
                dinnerPlan: p.dinnerPlan,
                dietNotes: p.dietNotes
            )
        }

        let payload = IronLogBackupPayload(
            sessions: sessionDTOs,
            splits: splitDTOs,
            cardio: cardioDTOs,
            profile: profileDTO,
            dailySteps: dailySteps.map {
                IronLogBackupPayload.DailyStepsDTO(
                    dateIso: $0.dateIso,
                    steps: $0.steps,
                    goalSteps: $0.goalSteps,
                    updatedAt: $0.updatedAt
                )
            },
            exerciseLinks: links.map {
                IronLogBackupPayload.ExerciseLinkDTO(
                    exerciseKey: $0.exerciseKey,
                    customUrl: $0.customUrl,
                    label: $0.label
                )
            },
            foodEntries: foods.map {
                IronLogBackupPayload.FoodDTO(
                    id: $0.id,
                    dateIso: $0.dateIso,
                    mealCategory: $0.mealCategory,
                    foodType: $0.foodType,
                    foodName: $0.foodName,
                    quantity: $0.quantity,
                    unitLabel: $0.unitLabel,
                    caloriesPerUnit: $0.caloriesPerUnit,
                    totalCalories: $0.totalCalories,
                    proteinG: $0.proteinG,
                    carbsG: $0.carbsG,
                    fatG: $0.fatG,
                    notes: $0.notes,
                    createdAt: $0.createdAt
                )
            }
        )

        let encoder = JSONEncoder()
        encoder.outputFormatting = [.prettyPrinted, .sortedKeys]
        let data = try encoder.encode(payload)
        return String(data: data, encoding: .utf8) ?? "{}"
    }

    @MainActor
    static func importFromJSON(_ json: String, context: ModelContext) throws {
        guard let data = json.data(using: .utf8) else {
            throw NSError(domain: "IronLogBackup", code: 1, userInfo: [NSLocalizedDescriptionKey: "Invalid UTF-8 string"])
        }
        let payload = try JSONDecoder().decode(IronLogBackupPayload.self, from: data)

        for sDTO in payload.sessions {
            let session = WorkoutSession(
                id: sDTO.id,
                dateIso: sDTO.dateIso,
                workoutLabel: sDTO.workoutLabel,
                notes: sDTO.notes,
                createdAt: sDTO.createdAt
            )
            context.insert(session)
            for exDTO in sDTO.exercises {
                let ex = ExerciseEntry(
                    id: exDTO.id,
                    exerciseName: exDTO.exerciseName,
                    orderIndex: exDTO.orderIndex,
                    session: session
                )
                context.insert(ex)
                for stDTO in exDTO.sets {
                    let st = SetEntry(
                        id: stDTO.id,
                        setNumber: stDTO.setNumber,
                        weightKg: stDTO.weightKg,
                        reps: stDTO.reps,
                        completed: stDTO.completed,
                        exercise: ex
                    )
                    context.insert(st)
                }
            }
        }

        for spDTO in payload.splits {
            let day = SplitDay(
                id: spDTO.id,
                dayName: spDTO.dayName,
                workoutTitle: spDTO.workoutTitle,
                orderIndex: spDTO.orderIndex
            )
            context.insert(day)
            for speDTO in spDTO.exercises {
                let spe = SplitExercise(
                    id: speDTO.id,
                    exerciseName: speDTO.exerciseName,
                    targetSets: speDTO.targetSets,
                    targetReps: speDTO.targetReps,
                    orderIndex: speDTO.orderIndex,
                    splitDay: day
                )
                context.insert(spe)
            }
        }

        for cDTO in payload.cardio {
            context.insert(
                CardioEntry(
                    id: cDTO.id,
                    dateIso: cDTO.dateIso,
                    activityType: cDTO.activityType,
                    durationMinutes: cDTO.durationMinutes,
                    distanceKm: cDTO.distanceKm,
                    inclinePercent: cDTO.inclinePercent,
                    steps: cDTO.steps,
                    calories: cDTO.calories,
                    notes: cDTO.notes,
                    createdAt: cDTO.createdAt
                )
            )
        }

        if let pDTO = payload.profile {
            context.insert(
                UserProfile(
                    id: 1,
                    name: pDTO.name,
                    age: pDTO.age,
                    heightCm: pDTO.heightCm,
                    weightKg: pDTO.weightKg,
                    gender: pDTO.gender ?? "Male",
                    dailyStepGoal: pDTO.dailyStepGoal,
                    dailyCalorieGoal: pDTO.dailyCalorieGoal,
                    dailyProteinGoalG: pDTO.dailyProteinGoalG,
                    breakfastPlan: pDTO.breakfastPlan,
                    lunchPlan: pDTO.lunchPlan,
                    snackPlan: pDTO.snackPlan,
                    dinnerPlan: pDTO.dinnerPlan,
                    dietNotes: pDTO.dietNotes
                )
            )
        }

        for ds in payload.dailySteps {
            context.insert(DailySteps(dateIso: ds.dateIso, steps: ds.steps, goalSteps: ds.goalSteps, updatedAt: ds.updatedAt))
        }

        for link in payload.exerciseLinks {
            context.insert(ExerciseLink(exerciseKey: link.exerciseKey, customUrl: link.customUrl, label: link.label))
        }

        for f in payload.foodEntries {
            context.insert(
                FoodEntry(
                    id: f.id,
                    dateIso: f.dateIso,
                    mealCategory: f.mealCategory,
                    foodType: f.foodType,
                    foodName: f.foodName,
                    quantity: f.quantity,
                    unitLabel: f.unitLabel,
                    caloriesPerUnit: f.caloriesPerUnit,
                    totalCalories: f.totalCalories,
                    proteinG: f.proteinG,
                    carbsG: f.carbsG,
                    fatG: f.fatG,
                    notes: f.notes,
                    createdAt: f.createdAt
                )
            )
        }

        try context.save()
    }
}
