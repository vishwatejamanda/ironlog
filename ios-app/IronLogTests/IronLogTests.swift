import SwiftData
import XCTest
@testable import IronLog

@MainActor
final class IronLogTests: XCTestCase {
    private var container: ModelContainer!
    private var context: ModelContext!
    private var viewModel: IronLogViewModel!

    override func setUp() async throws {
        let schema = Schema([
            WorkoutSession.self,
            ExerciseEntry.self,
            SetEntry.self,
            SplitDay.self,
            SplitExercise.self,
            CardioEntry.self,
            UserProfile.self,
            DailySteps.self,
            ExerciseLink.self,
            FoodEntry.self,
            SleepSession.self,
            SleepMovementEvent.self
        ])
        let config = ModelConfiguration(schema: schema, isStoredInMemoryOnly: true)
        container = try ModelContainer(for: schema, configurations: [config])
        context = container.mainContext
        viewModel = IronLogViewModel()
    }

    func testDefaultPlanSeederPopulatesSevenDays() throws {
        DefaultPlanSeeder.seedIfEmpty(context: context)
        let days = try context.fetch(FetchDescriptor<SplitDay>(sortBy: [SortDescriptor(\.orderIndex)]))
        XCTAssertEqual(days.count, 7)
        XCTAssertEqual(days.first?.dayName, "Monday")
        XCTAssertEqual(days.first?.workoutTitle, "Upper")
        XCTAssertEqual(days.first?.exercises.count, 7)
        XCTAssertEqual(days.last?.dayName, "Sunday")
        XCTAssertEqual(days.last?.workoutTitle, "Rest")
    }

    func testCardioPaceAndSpeedCalculations() {
        let run = CardioEntry(dateIso: "2026-12-01", activityType: "Running", durationMinutes: 30, distanceKm: 5.0)
        XCTAssertEqual(run.paceMinPerKm, 6.0, accuracy: 0.01)
        XCTAssertEqual(run.speedKmH, 10.0, accuracy: 0.01)

        let zeroDist = CardioEntry(dateIso: "2026-12-01", activityType: "Walking", durationMinutes: 25, distanceKm: 0.0)
        XCTAssertEqual(zeroDist.paceMinPerKm, 0.0)
        XCTAssertEqual(zeroDist.speedKmH, 0.0)
    }

    func testProfileBMIAndCategory() {
        let profile = UserProfile(heightCm: 175.0, weightKg: 70.0)
        XCTAssertEqual(profile.bmi, 22.857, accuracy: 0.01)
        XCTAssertEqual(profile.bmiCategory, "Normal")
    }

    func testPreviousPerformanceLookup() throws {
        let pastSession = WorkoutSession(dateIso: "2026-11-28", workoutLabel: "Upper")
        let pastEx = ExerciseEntry(exerciseName: "Barbell Bench Press", orderIndex: 0, session: pastSession)
        let set1 = SetEntry(setNumber: 1, weightKg: 60.0, reps: 8, exercise: pastEx)
        let set2 = SetEntry(setNumber: 2, weightKg: 65.0, reps: 6, exercise: pastEx)
        context.insert(pastSession)
        context.insert(pastEx)
        context.insert(set1)
        context.insert(set2)
        try context.save()

        let sessions = try context.fetch(FetchDescriptor<WorkoutSession>())
        let prev = viewModel.previousPerformance(for: "  barbell bench press ", beforeDate: "2026-12-02", sessions: sessions)
        XCTAssertNotNil(prev)
        XCTAssertEqual(prev?.dateIso, "2026-11-28")
        XCTAssertEqual(prev?.maxWeight, 65.0)
        XCTAssertEqual(prev?.totalReps, 14)
        XCTAssertEqual(prev?.totalVolume, 60.0 * 8 + 65.0 * 6)
    }

    func testExerciseGuideCatalogMatchesAllSplitPatterns() {
        let bench = ExerciseGuideCatalog.findGuide(for: "Barbell Bench Press")
        XCTAssertEqual(bench.movementPattern, .benchPress)
        XCTAssertTrue(bench.primaryMuscles.contains(.chest))

        let rdl = ExerciseGuideCatalog.findGuide(for: "Romanian Deadlift")
        XCTAssertEqual(rdl.movementPattern, .deadliftHinge)
        XCTAssertTrue(rdl.primaryMuscles.contains(.hamstrings))

        let walk = ExerciseGuideCatalog.findGuide(for: "Easy Walk")
        XCTAssertEqual(walk.movementPattern, .walkRun)
        XCTAssertTrue(walk.primaryMuscles.contains(.cardio))
    }

    func testBackupExportAndImportRoundTrip() throws {
        DefaultPlanSeeder.seedIfEmpty(context: context)
        viewModel.saveProfile(name: "Vishal", age: 25, heightCm: 175, weightKg: 72, stepGoal: 9000, context: context)
        viewModel.addCardio(
            dateIso: "2026-12-02",
            activityType: "Walking",
            durationMinutes: 30,
            distanceKm: 2.5,
            inclinePercent: 2.0,
            steps: 3200,
            calories: 140,
            notes: "Morning walk",
            context: context
        )

        let json = try BackupManager.exportToJSON(context: context)
        viewModel.clearAllLocalData(keepDefaultSplit: false, context: context)
        XCTAssertEqual(try context.fetch(FetchDescriptor<CardioEntry>()).count, 0)

        try BackupManager.importFromJSON(json, context: context)
        let restoredCardio = try context.fetch(FetchDescriptor<CardioEntry>())
        let restoredProfile = try context.fetch(FetchDescriptor<UserProfile>()).first
        XCTAssertEqual(restoredCardio.count, 1)
        XCTAssertEqual(restoredCardio.first?.distanceKm, 2.5)
        XCTAssertEqual(restoredProfile?.name, "Vishal")
        XCTAssertEqual(restoredProfile?.dailyStepGoal, 9000)
    }

    func testCustomLinkNormalization() throws {
        viewModel.saveCustomLink(exerciseName: "Barbell Squat", rawUrl: "youtube.com/watch?v=123", label: "Squat Guide", context: context)
        let links = try context.fetch(FetchDescriptor<ExerciseLink>())
        XCTAssertEqual(links.first?.customUrl, "https://youtube.com/watch?v=123")
        XCTAssertEqual(links.first?.exerciseKey, "barbell squat")
    }

    func testCalorieCalculatorAndFoodLogSummary() throws {
        let profile = UserProfile(age: 25, heightCm: 175.0, weightKg: 70.0, gender: "Male")
        XCTAssertEqual(CalorieCalculator.calculateBmr(profile), 1674)

        viewModel.addFood(
            dateIso: "2026-12-03",
            mealCategory: "Breakfast",
            foodType: "Protein",
            foodName: "Whole Egg (Boiled)",
            quantity: 2.0,
            unitLabel: "1 large (50g)",
            caloriesPerUnit: 78,
            proteinG: 6.3,
            carbsG: 0.6,
            fatG: 5.3,
            context: context
        )
        let foods = try context.fetch(FetchDescriptor<FoodEntry>())
        XCTAssertEqual(foods.count, 1)
        XCTAssertEqual(foods.first?.totalCalories, 156)

        let summary = CalorieCalculator.buildDailySummary(
            dateIso: "2026-12-03",
            profile: profile,
            sessionsForDate: [],
            cardioForDate: [],
            dailySteps: 5000,
            foodForDate: foods
        )
        XCTAssertEqual(summary.totalFoodIntake, 156)
        XCTAssertEqual(summary.extraStepsBurn, 200)
        XCTAssertEqual(summary.calorieDeficit, summary.totalEnergyOut - 156)
    }

    func testFoodCatalogSearch() {
        let results = FoodCatalog.search(query: "banana", type: .fruits)
        XCTAssertFalse(results.isEmpty)
        XCTAssertTrue(results.first?.name.lowercased().hasPrefix("banana") == true)

        let idli = FoodCatalog.search(query: "idli", type: .southIndian)
        XCTAssertFalse(idli.isEmpty)

        XCTAssertEqual(FoodType.orderedFor(category: .breakfast).first, .southIndian)
        XCTAssertEqual(FruitSize.small.multiplier, 0.75)
        XCTAssertEqual(FruitSize.large.multiplier, 1.35)
    }

    func testBuildDayStoryMorningToNight() {
        let profile = UserProfile(age: 25, heightCm: 175.0, weightKg: 70.0, gender: "Male")
        let breakfast = FoodEntry(dateIso: "2026-12-03", mealCategory: "Breakfast", foodName: "Idli", totalCalories: 130)
        let summary = CalorieCalculator.buildDailySummary(
            dateIso: "2026-12-03",
            profile: profile,
            sessionsForDate: [],
            cardioForDate: [],
            dailySteps: 4000,
            foodForDate: [breakfast]
        )
        let story = CalorieCalculator.buildDayStory(
            summary: summary,
            sessionsForDate: [],
            cardioForDate: [],
            foodForDate: [breakfast],
            dailySteps: 4000
        )
        XCTAssertTrue(story.contains(where: { $0.phase == "Morning" && $0.text.contains("Idli") }))
        XCTAssertTrue(story.contains(where: { $0.phase == "End of Day" && $0.text.contains("4000 steps") }))
    }

    func testSleepEngineAnalyzeOvernightSignals() {
        let startMs: Int64 = 1_700_000_000_000
        let endMs = startMs + 8 * 3600 * 1000 // 8 hours
        let session = SleepEngine.analyzeOvernightSignals(
            wakeDateIso: "2026-12-03",
            scheduledBedtimeMillis: startMs,
            scheduledWakeMillis: endMs,
            sleepGoalMinutes: 480,
            signals: []
        )
        XCTAssertEqual(session.dateIso, "2026-12-03")
        XCTAssertGreaterThan(session.totalSleepMinutes, 400)
        XCTAssertGreaterThanOrEqual(session.sleepScore, 80)
    }
}
