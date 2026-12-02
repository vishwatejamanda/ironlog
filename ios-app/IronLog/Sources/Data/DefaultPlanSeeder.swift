import Foundation
import SwiftData

enum DefaultPlanSeeder {
    static let trainingNotes =
        "Warm up before lifting. Use controlled technique and finish most working sets with 1–2 reps left in reserve. " +
        "Rest 2–3 minutes on compound lifts and 60–120 seconds on isolation exercises. " +
        "When you reach the top of the rep range with good form, increase the weight slightly."

    struct PlannedExercise: Sendable {
        let name: String
        let sets: Int
        let reps: String
    }

    struct PlannedDay: Sendable {
        let dayName: String
        let workoutTitle: String
        let exercises: [PlannedExercise]
    }

    static let defaultPlan: [PlannedDay] = [
        PlannedDay(
            dayName: "Monday",
            workoutTitle: "Upper",
            exercises: [
                PlannedExercise(name: "Barbell Bench Press", sets: 3, reps: "6–8"),
                PlannedExercise(name: "Chest-Supported Row", sets: 3, reps: "8–10"),
                PlannedExercise(name: "Incline Dumbbell Press", sets: 2, reps: "8–12"),
                PlannedExercise(name: "Lat Pulldown", sets: 3, reps: "8–12"),
                PlannedExercise(name: "Dumbbell Lateral Raise", sets: 3, reps: "12–15"),
                PlannedExercise(name: "EZ-Bar Curl", sets: 2, reps: "10–12"),
                PlannedExercise(name: "Rope Triceps Pushdown", sets: 2, reps: "10–12")
            ]
        ),
        PlannedDay(
            dayName: "Tuesday",
            workoutTitle: "Lower",
            exercises: [
                PlannedExercise(name: "Barbell Squat", sets: 3, reps: "6–10"),
                PlannedExercise(name: "Romanian Deadlift", sets: 3, reps: "8–10"),
                PlannedExercise(name: "Leg Press", sets: 2, reps: "10–12"),
                PlannedExercise(name: "Seated Leg Curl", sets: 3, reps: "10–12"),
                PlannedExercise(name: "Standing Calf Raise", sets: 3, reps: "12–15"),
                PlannedExercise(name: "Hanging Knee Raise", sets: 3, reps: "10–15"),
                PlannedExercise(name: "Cable Crunch", sets: 2, reps: "12–15")
            ]
        ),
        PlannedDay(
            dayName: "Wednesday",
            workoutTitle: "Recovery",
            exercises: [
                PlannedExercise(name: "Easy Walk", sets: 1, reps: "20–30 min"),
                PlannedExercise(name: "Light Mobility & Stretching", sets: 1, reps: "15–20 min")
            ]
        ),
        PlannedDay(
            dayName: "Thursday",
            workoutTitle: "Push",
            exercises: [
                PlannedExercise(name: "Incline Smith Machine Press", sets: 3, reps: "8–12"),
                PlannedExercise(name: "Machine Chest Press", sets: 2, reps: "10–12"),
                PlannedExercise(name: "Seated Shoulder Press", sets: 2, reps: "8–12"),
                PlannedExercise(name: "Cable Lateral Raise", sets: 3, reps: "12–15"),
                PlannedExercise(name: "Pec Deck Fly", sets: 2, reps: "12–15"),
                PlannedExercise(name: "Overhead Cable Triceps Extension", sets: 2, reps: "10–15"),
                PlannedExercise(name: "Rope Triceps Pushdown", sets: 2, reps: "10–15")
            ]
        ),
        PlannedDay(
            dayName: "Friday",
            workoutTitle: "Pull",
            exercises: [
                PlannedExercise(name: "Pull-Up / Assisted Pull-Up", sets: 3, reps: "6–10"),
                PlannedExercise(name: "Seated Cable Row", sets: 3, reps: "8–12"),
                PlannedExercise(name: "Single-Arm Lat Pulldown", sets: 2, reps: "10–12"),
                PlannedExercise(name: "Reverse Pec Deck", sets: 3, reps: "12–15"),
                PlannedExercise(name: "EZ-Bar Preacher Curl", sets: 3, reps: "10–12"),
                PlannedExercise(name: "Incline Dumbbell Curl", sets: 2, reps: "10–12"),
                PlannedExercise(name: "Hammer Curl", sets: 2, reps: "10–12")
            ]
        ),
        PlannedDay(
            dayName: "Saturday",
            workoutTitle: "Legs + Abs",
            exercises: [
                PlannedExercise(name: "Hack Squat", sets: 3, reps: "8–12"),
                PlannedExercise(name: "Bulgarian Split Squat", sets: 2, reps: "10 each leg"),
                PlannedExercise(name: "Seated Leg Curl", sets: 3, reps: "10–12"),
                PlannedExercise(name: "Leg Extension", sets: 2, reps: "12–15"),
                PlannedExercise(name: "Standing Calf Raise", sets: 3, reps: "12–15"),
                PlannedExercise(name: "Plank", sets: 3, reps: "40–60 sec"),
                PlannedExercise(name: "Cable Crunch", sets: 2, reps: "12–15")
            ]
        ),
        PlannedDay(
            dayName: "Sunday",
            workoutTitle: "Rest",
            exercises: [
                PlannedExercise(name: "Complete Rest", sets: 1, reps: "Full Day")
            ]
        )
    ]

    @MainActor
    static func seedIfEmpty(context: ModelContext) {
        let descriptor = FetchDescriptor<SplitDay>()
        let existing = (try? context.fetch(descriptor)) ?? []
        if existing.isEmpty {
            insertPlan(context: context)
        }
    }

    @MainActor
    static func replaceWithDefaultPlan(context: ModelContext) {
        let descriptor = FetchDescriptor<SplitDay>()
        let existing = (try? context.fetch(descriptor)) ?? []
        existing.forEach { context.delete($0) }
        insertPlan(context: context)
    }

    @MainActor
    private static func insertPlan(context: ModelContext) {
        for (dayIndex, plannedDay) in defaultPlan.enumerated() {
            let day = SplitDay(
                dayName: plannedDay.dayName,
                workoutTitle: plannedDay.workoutTitle,
                orderIndex: dayIndex
            )
            context.insert(day)
            for (exIndex, plannedEx) in plannedDay.exercises.enumerated() {
                let ex = SplitExercise(
                    exerciseName: plannedEx.name,
                    targetSets: plannedEx.sets,
                    targetReps: plannedEx.reps,
                    orderIndex: exIndex,
                    splitDay: day
                )
                context.insert(ex)
            }
        }
        try? context.save()
    }
}
