import SwiftData
import SwiftUI

struct FoodView: View {
    @Bindable var vm: IronLogViewModel
    var onOpenLogCardio: () -> Void

    @Environment(\.modelContext) private var modelContext
    @Query(sort: \WorkoutSession.createdAt, order: .forward) private var allSessions: [WorkoutSession]
    @Query(sort: \CardioEntry.createdAt, order: .forward) private var allCardio: [CardioEntry]
    @Query(sort: \FoodEntry.createdAt, order: .forward) private var allFood: [FoodEntry]
    @Query private var profiles: [UserProfile]
    @Query private var allDailySteps: [DailySteps]

    @State private var addFoodCategory: MealCategory?
    @State private var savedBannerText: String?

    private var todayIso: String { IronLogFormat.todayIso() }
    private var userProfile: UserProfile? { profiles.first }
    private var sessionsForDate: [WorkoutSession] { allSessions.filter { $0.dateIso == vm.selectedDateIso } }
    private var cardioForDate: [CardioEntry] { allCardio.filter { $0.dateIso == vm.selectedDateIso } }
    private var foodForDate: [FoodEntry] { allFood.filter { $0.dateIso == vm.selectedDateIso } }
    private var stepsForDate: Int {
        if vm.selectedDateIso == todayIso {
            return allDailySteps.first(where: { $0.dateIso == todayIso })?.steps ?? vm.stepTracker.todayHardwareSteps
        }
        return allDailySteps.first(where: { $0.dateIso == vm.selectedDateIso })?.steps ?? 0
    }
    private var dailySummary: DailyCalorieSummary {
        CalorieCalculator.buildDailySummary(
            dateIso: vm.selectedDateIso,
            profile: userProfile,
            sessionsForDate: sessionsForDate,
            cardioForDate: cardioForDate,
            dailySteps: stepsForDate,
            foodForDate: foodForDate
        )
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    headerBar

                    DailyCalorieSummaryBanner(
                        summary: dailySummary,
                        dailyCalorieGoal: userProfile?.dailyCalorieGoal ?? 0,
                        onAddFood: { addFoodCategory = .breakfast },
                        onLogCardio: onOpenLogCardio
                    )

                    FoodLogSectionCard(
                        foodForDate: foodForDate,
                        onAddFoodForCategory: { cat in addFoodCategory = cat },
                        onDeleteFood: { entry in vm.deleteFood(entry, context: modelContext) },
                        onSaveFoodLog: {
                            savedBannerText = "Food log saved (\(dailySummary.totalFoodIntake) kcal)"
                        }
                    )

                    if let prof = userProfile {
                        let hasPlan = [prof.breakfastPlan, prof.lunchPlan, prof.snackPlan, prof.dinnerPlan].contains { !$0.isEmpty }
                        if hasPlan {
                            VStack(alignment: .leading, spacing: 6) {
                                Label("MY DIET PLAN REFERENCE", systemImage: "fork.knife")
                                    .font(.caption.monospaced())
                                    .foregroundStyle(IronLogTheme.accentOchre)
                                if !prof.breakfastPlan.isEmpty { Text("Breakfast: \(prof.breakfastPlan)").font(.caption).foregroundStyle(IronLogTheme.textSecondary) }
                                if !prof.lunchPlan.isEmpty { Text("Lunch: \(prof.lunchPlan)").font(.caption).foregroundStyle(IronLogTheme.textSecondary) }
                                if !prof.snackPlan.isEmpty { Text("Snack: \(prof.snackPlan)").font(.caption).foregroundStyle(IronLogTheme.textSecondary) }
                                if !prof.dinnerPlan.isEmpty { Text("Dinner: \(prof.dinnerPlan)").font(.caption).foregroundStyle(IronLogTheme.textSecondary) }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .ironCard()
                        }
                    }
                }
                .padding(16)
            }
            .background(IronLogTheme.bgBlack)
            .navigationBarHidden(true)
            .sheet(item: $addFoodCategory) { initCategory in
                FoodLogSheet(initialCategory: initCategory) { cat, fType, fName, qty, unit, kcal, p, c, f, notes in
                    vm.addFood(
                        dateIso: vm.selectedDateIso,
                        mealCategory: cat,
                        foodType: fType,
                        foodName: fName,
                        quantity: qty,
                        unitLabel: unit,
                        caloriesPerUnit: kcal,
                        proteinG: p,
                        carbsG: c,
                        fatG: f,
                        notes: notes,
                        context: modelContext
                    )
                }
            }
            .alert("IronLog", isPresented: Binding(
                get: { savedBannerText != nil },
                set: { if !$0 { savedBannerText = nil } }
            )) {
                Button("OK") { savedBannerText = nil }
            } message: {
                Text(savedBannerText ?? "")
            }
        }
    }

    private var headerBar: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text("FOOD & CALORIE LOG")
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.accentPrimary)
                HStack(spacing: 6) {
                    Button { shiftDate(by: -1) } label: {
                        Image(systemName: "chevron.left").foregroundStyle(IronLogTheme.textSecondary)
                    }
                    Text(vm.selectedDateIso == todayIso ? "Today · \(vm.formattedHeaderDate(vm.selectedDateIso))" : vm.formattedHeaderDate(vm.selectedDateIso))
                        .font(.subheadline.bold())
                        .foregroundStyle(vm.selectedDateIso == todayIso ? IronLogTheme.textPrimary : IronLogTheme.accentOchre)
                    Button { shiftDate(by: 1) } label: {
                        Image(systemName: "chevron.right").foregroundStyle(IronLogTheme.textSecondary)
                    }
                }
            }
            Spacer()
            Button {
                addFoodCategory = .breakfast
            } label: {
                Label("Add Food", systemImage: "plus")
                    .font(.caption.bold())
                    .foregroundStyle(Color(hex: 0x14110F))
                    .padding(.horizontal, 10)
                    .padding(.vertical, 8)
                    .background(IronLogTheme.accentPrimary)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
            }
        }
    }

    private func shiftDate(by days: Int) {
        guard let d = IronLogFormat.isoFormatter.date(from: vm.selectedDateIso),
              let shifted = Calendar.current.date(byAdding: .day, value: days, to: d) else { return }
        vm.selectedDateIso = IronLogFormat.isoFormatter.string(from: shifted)
    }
}
