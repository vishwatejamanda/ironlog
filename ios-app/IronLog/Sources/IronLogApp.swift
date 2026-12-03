import SwiftData
import SwiftUI

@main
struct IronLogApp: App {
    @State private var viewModel = IronLogViewModel()

    var sharedModelContainer: ModelContainer = {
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
        let config = ModelConfiguration(schema: schema, isStoredInMemoryOnly: false)
        do {
            return try ModelContainer(for: schema, configurations: [config])
        } catch {
            fatalError("Could not create SwiftData ModelContainer: \(error)")
        }
    }()

    var body: some Scene {
        WindowGroup {
            MainTabView(vm: viewModel)
                .preferredColorScheme(.dark)
                .onAppear {
                    DefaultPlanSeeder.seedIfEmpty(context: sharedModelContainer.mainContext)
                }
        }
        .modelContainer(sharedModelContainer)
    }
}
