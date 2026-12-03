import SwiftData
import SwiftUI

enum NavTab: String, CaseIterable, Identifiable {
    case today = "Today"
    case food = "Food"
    case sleep = "Sleep"
    case history = "History"
    case progress = "Stats"
    case split = "Split"
    case profile = "Profile"

    var id: String { rawValue }
    var systemImage: String {
        switch self {
        case .today: return "square.and.pencil"
        case .food: return "fork.knife"
        case .sleep: return "moon.zzz"
        case .history: return "calendar"
        case .progress: return "chart.xyaxis.line"
        case .split: return "rectangle.split.3x1"
        case .profile: return "person.crop.circle"
        }
    }
}

struct MainTabView: View {
    @Bindable var vm: IronLogViewModel
    @Environment(\.modelContext) private var modelContext
    @Environment(\.scenePhase) private var scenePhase
    @Query private var profiles: [UserProfile]
    @State private var selectedTab: NavTab = .today

    var body: some View {
        TabView(selection: $selectedTab) {
            TodayView(
                vm: vm,
                onOpenProfile: { selectedTab = .profile },
                onOpenFoodTab: { selectedTab = .food },
                onOpenSleep: { selectedTab = .sleep }
            )
            .tabItem { Label(NavTab.today.rawValue, systemImage: NavTab.today.systemImage) }
            .tag(NavTab.today)

            FoodView(vm: vm, onOpenLogCardio: { selectedTab = .today })
                .tabItem { Label(NavTab.food.rawValue, systemImage: NavTab.food.systemImage) }
                .tag(NavTab.food)

            SleepAnalyticsView(vm: vm, onOpenProfile: { selectedTab = .profile })
                .tabItem { Label(NavTab.sleep.rawValue, systemImage: NavTab.sleep.systemImage) }
                .tag(NavTab.sleep)

            HistoryView(vm: vm, onOpenDateInEditor: { dateIso in
                vm.selectedDateIso = dateIso
                selectedTab = .today
            })
            .tabItem { Label(NavTab.history.rawValue, systemImage: NavTab.history.systemImage) }
            .tag(NavTab.history)

            ProgressViewScreen(vm: vm)
                .tabItem { Label(NavTab.progress.rawValue, systemImage: NavTab.progress.systemImage) }
                .tag(NavTab.progress)

            SplitView(vm: vm)
                .tabItem { Label(NavTab.split.rawValue, systemImage: NavTab.split.systemImage) }
                .tag(NavTab.split)

            ProfileView(vm: vm)
                .tabItem { Label(NavTab.profile.rawValue, systemImage: NavTab.profile.systemImage) }
                .tag(NavTab.profile)
        }
        .tint(IronLogTheme.accentPrimary)
        .onChange(of: scenePhase) { _, phase in
            let goal = profiles.first?.dailyStepGoal ?? 8000
            if phase == .active {
                vm.startStepTracking(goal: goal, context: modelContext)
            } else if phase == .background {
                vm.stopStepTracking()
            }
        }
        .onAppear {
            let goal = profiles.first?.dailyStepGoal ?? 8000
            vm.startStepTracking(goal: goal, context: modelContext)
        }
    }
}
