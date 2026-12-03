import SwiftData
import SwiftUI

struct HistoryView: View {
    @Bindable var vm: IronLogViewModel
    var onOpenDateInEditor: (String) -> Void

    @Query(sort: \WorkoutSession.createdAt, order: .forward) private var allSessions: [WorkoutSession]
    @Query(sort: \CardioEntry.createdAt, order: .forward) private var allCardio: [CardioEntry]
    @Query(sort: \FoodEntry.createdAt, order: .forward) private var allFood: [FoodEntry]
    @Query(sort: \SleepSession.createdAt, order: .reverse) private var allSleep: [SleepSession]
    @Query private var allDailySteps: [DailySteps]
    @Query private var profiles: [UserProfile]

    @State private var currentMonth = Calendar.current.date(from: Calendar.current.dateComponents([.year, .month], from: Date())) ?? Date()
    @State private var pickedDate = Date()

    private var pickedIso: String { IronLogFormat.isoFormatter.string(from: pickedDate) }
    private var loggedDates: Set<String> {
        Set(allSessions.map(\.dateIso) + allCardio.map(\.dateIso) + allFood.map(\.dateIso) + allSleep.map(\.dateIso))
    }

    var body: some View {
        let pickedSessions = allSessions.filter { $0.dateIso == pickedIso }
        let pickedCardio = allCardio.filter { $0.dateIso == pickedIso }
        let pickedFood = allFood.filter { $0.dateIso == pickedIso }
        let pickedSleep = allSleep.first(where: { $0.dateIso == pickedIso })
        let pickedSteps = allDailySteps.first(where: { $0.dateIso == pickedIso })?.steps ?? 0
        let pickedSummary = CalorieCalculator.buildDailySummary(
            dateIso: pickedIso,
            profile: profiles.first,
            sessionsForDate: pickedSessions,
            cardioForDate: pickedCardio,
            dailySteps: pickedSteps,
            foodForDate: pickedFood
        )

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("WORKOUT CALENDAR & HISTORY")
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.accentPrimary)

                    HStack {
                        Button {
                            currentMonth = Calendar.current.date(byAdding: .month, value: -1, to: currentMonth) ?? currentMonth
                        } label: { Image(systemName: "chevron.left") }
                        Spacer()
                        Text(monthTitle(currentMonth))
                            .font(.headline)
                            .foregroundStyle(IronLogTheme.textPrimary)
                        Spacer()
                        Button {
                            currentMonth = Calendar.current.date(byAdding: .month, value: 1, to: currentMonth) ?? currentMonth
                        } label: { Image(systemName: "chevron.right") }
                    }
                    .foregroundStyle(IronLogTheme.textPrimary)

                    calendarGrid

                    HStack {
                        Text(pickedIso)
                            .font(.headline)
                            .foregroundStyle(IronLogTheme.textPrimary)
                        Spacer()
                        Button {
                            onOpenDateInEditor(pickedIso)
                        } label: {
                            Label(pickedSessions.isEmpty && pickedCardio.isEmpty ? "Log on Date" : "Open & Edit", systemImage: "pencil")
                                .font(.caption.bold())
                                .foregroundStyle(IronLogTheme.accentPrimary)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 8)
                                .background(IronLogTheme.surfaceElevated)
                                .clipShape(RoundedRectangle(cornerRadius: 10))
                        }
                    }

                    if !pickedSessions.isEmpty || !pickedCardio.isEmpty || !pickedFood.isEmpty || pickedSteps > 0 {
                        HStack {
                            historyStatCell("STEPS", "\(pickedSteps)", IronLogTheme.accentSteel)
                            historyStatCell("BURNED", "\(pickedSummary.totalActivityBurn) kcal", IronLogTheme.accentOchre)
                            historyStatCell("INTAKE", "\(pickedSummary.totalFoodIntake) kcal", IronLogTheme.textPrimary)
                            let defTitle = pickedSummary.calorieDeficit >= 0 ? "DEFICIT" : "SURPLUS"
                            let defColor = pickedSummary.calorieDeficit >= 0 ? IronLogTheme.accentPrimary : IronLogTheme.dangerRed
                            historyStatCell(defTitle, "\(abs(pickedSummary.calorieDeficit)) kcal", defColor)
                        }
                        .ironCard(background: IronLogTheme.surfaceElevated)
                    }

                    let story = CalorieCalculator.buildDayStory(
                        summary: pickedSummary,
                        sessionsForDate: pickedSessions,
                        cardioForDate: pickedCardio,
                        foodForDate: pickedFood,
                        dailySteps: pickedSteps,
                        sleepForDate: pickedSleep
                    )
                    VStack(alignment: .leading, spacing: 8) {
                        Label("DAY SUMMARY (MORNING TO NIGHT)", systemImage: "doc.text")
                            .font(.caption.monospaced())
                            .foregroundStyle(IronLogTheme.accentPrimary)
                        ForEach(story) { line in
                            VStack(alignment: .leading, spacing: 2) {
                                Text(line.phase.uppercased())
                                    .font(.caption2.monospaced().bold())
                                    .foregroundStyle(IronLogTheme.accentSteel)
                                Text(line.text)
                                    .font(.subheadline)
                                    .foregroundStyle(IronLogTheme.textPrimary)
                            }
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .ironCard(borderColor: IronLogTheme.accentPrimary.opacity(0.45))

                    if pickedSessions.isEmpty && pickedCardio.isEmpty && pickedFood.isEmpty && pickedSteps == 0 && pickedSleep == nil {
                        Text("No workouts, cardio, steps, sleep, or food recorded on this date.")
                            .font(.subheadline)
                            .foregroundStyle(IronLogTheme.textSecondary)
                    } else {
                        if let sl = pickedSleep {
                            VStack(alignment: .leading, spacing: 4) {
                                Text("Sleep • \(SleepEngine.formatDuration(sl.totalSleepMinutes)) • Score \(sl.sleepScore) (\(sl.qualityPercent)%)")
                                    .font(.headline)
                                    .foregroundStyle(Color(hex: 0xF472B6))
                                Text("Deep \(SleepEngine.formatDuration(sl.deepMinutes)) · Core \(SleepEngine.formatDuration(sl.coreMinutes)) · REM \(SleepEngine.formatDuration(sl.remMinutes)) · \(sl.pickupCount) wakeups")
                                    .font(.subheadline)
                                    .foregroundStyle(IronLogTheme.textPrimary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .ironCard(borderColor: Color(hex: 0x9333EA).opacity(0.5))
                        }
                        if !pickedFood.isEmpty {
                            VStack(alignment: .leading, spacing: 4) {
                                Text("Food Intake • \(pickedSummary.totalFoodIntake) kcal")
                                    .font(.headline)
                                    .foregroundStyle(IronLogTheme.accentOchre)
                                ForEach(pickedFood) { f in
                                    Text("• [\(f.mealCategory)] \(f.foodName) (\(f.totalCalories) kcal)")
                                        .font(.subheadline)
                                        .foregroundStyle(IronLogTheme.textPrimary)
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .ironCard(borderColor: IronLogTheme.accentOchre.opacity(0.4))
                            .onTapGesture { onOpenDateInEditor(pickedIso) }
                        }
                        ForEach(pickedCardio) { c in
                            let kcal = CalorieCalculator.calculateCardioCalories(entry: c, bodyWeightKg: pickedSummary.bodyWeightKg)
                            VStack(alignment: .leading, spacing: 4) {
                                Text("\(c.activityType) • \(c.durationMinutes) min • \(kcal) kcal")
                                    .font(.headline)
                                    .foregroundStyle(IronLogTheme.accentSteel)
                                if c.distanceKm > 0 {
                                    Text("\(IronLogFormat.num(c.distanceKm)) km")
                                        .font(.subheadline)
                                        .foregroundStyle(IronLogTheme.textPrimary)
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .ironCard(borderColor: IronLogTheme.accentSteel.opacity(0.4))
                        }
                        ForEach(pickedSessions) { s in
                            let sessKcal = s.exercises.reduce(0) {
                                $0 + CalorieCalculator.calculateExerciseCalories(exerciseName: $1.exerciseName, sets: $1.sets, bodyWeightKg: pickedSummary.bodyWeightKg)
                            }
                            VStack(alignment: .leading, spacing: 6) {
                                Text("\(s.workoutLabel) • \(sessKcal) kcal")
                                    .font(.headline)
                                    .foregroundStyle(IronLogTheme.accentPrimary)
                                ForEach(s.exercises.sorted { $0.orderIndex < $1.orderIndex }) { ex in
                                    let line = ex.sets.sorted { $0.setNumber < $1.setNumber }
                                        .map { "\(IronLogFormat.num($0.weightKg))kg×\($0.reps)" }
                                        .joined(separator: ", ")
                                    let exKcal = CalorieCalculator.calculateExerciseCalories(exerciseName: ex.exerciseName, sets: ex.sets, bodyWeightKg: pickedSummary.bodyWeightKg)
                                    Text("• \(ex.exerciseName): \(line) (\(exKcal) kcal)")
                                        .font(.subheadline)
                                        .foregroundStyle(IronLogTheme.textPrimary)
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .ironCard()
                            .onTapGesture { onOpenDateInEditor(pickedIso) }
                        }
                    }
                }
                .padding(16)
            }
            .background(IronLogTheme.bgBlack)
            .navigationBarHidden(true)
        }
    }

    private var calendarGrid: some View {
        let cal = Calendar.current
        let daysInMonth = cal.range(of: .day, in: .month, for: currentMonth)?.count ?? 30
        let firstWeekday = (cal.component(.weekday, from: currentMonth) + 5) % 7 // Mon=0..Sun=6
        let columns = Array(repeating: GridItem(.flexible(), spacing: 6), count: 7)

        return VStack(spacing: 6) {
            LazyVGrid(columns: columns, spacing: 6) {
                ForEach(["M", "T", "W", "T", "F", "S", "S"], id: \.self) { d in
                    Text(d)
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.textSecondary)
                }
                ForEach(0..<firstWeekday, id: \.self) { _ in
                    Color.clear.frame(height: 40)
                }
                ForEach(1...daysInMonth, id: \.self) { day in
                    let cellDate = cal.date(byAdding: .day, value: day - 1, to: currentMonth) ?? currentMonth
                    let iso = IronLogFormat.isoFormatter.string(from: cellDate)
                    let hasLog = loggedDates.contains(iso)
                    let isSelected = iso == pickedIso

                    Button {
                        pickedDate = cellDate
                    } label: {
                        VStack(spacing: 2) {
                            Text("\(day)")
                                .font(.subheadline.weight(hasLog || isSelected ? .bold : .regular))
                                .foregroundStyle(isSelected ? IronLogTheme.accentPrimary : IronLogTheme.textPrimary)
                            if hasLog {
                                Circle().fill(IronLogTheme.accentPrimary).frame(width: 5, height: 5)
                            }
                        }
                        .frame(maxWidth: .infinity)
                        .frame(height: 40)
                        .background(
                            isSelected ? IronLogTheme.accentPrimary.opacity(0.22) :
                                (hasLog ? IronLogTheme.surfaceElevated : IronLogTheme.surfaceDark)
                        )
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                        .overlay(
                            RoundedRectangle(cornerRadius: 10)
                                .stroke(isSelected ? IronLogTheme.accentPrimary : IronLogTheme.borderSubtle, lineWidth: 1)
                        )
                    }
                }
            }
        }
    }

    private func monthTitle(_ date: Date) -> String {
        let df = DateFormatter()
        df.dateFormat = "MMMM yyyy"
        return df.string(from: date)
    }

    private func historyStatCell(_ label: String, _ value: String, _ color: Color) -> some View {
        VStack(spacing: 2) {
            Text(label)
                .font(.caption2.monospaced())
                .foregroundStyle(IronLogTheme.textSecondary)
            Text(value)
                .font(.caption.monospaced().bold())
                .foregroundStyle(color)
        }
        .frame(maxWidth: .infinity)
    }
}
