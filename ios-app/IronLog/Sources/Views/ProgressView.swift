import SwiftData
import SwiftUI

struct ProgressViewScreen: View {
    @Bindable var vm: IronLogViewModel
    @Query private var allSessions: [WorkoutSession]
    @Query private var allCardio: [CardioEntry]
    @Query private var allDailySteps: [DailySteps]
    @Query private var allFood: [FoodEntry]
    @Query private var profiles: [UserProfile]
    @State private var selectedExercise = ""

    private var todayIso: String { IronLogFormat.todayIso() }
    private var todayStepsCount: Int {
        allDailySteps.first(where: { $0.dateIso == todayIso })?.steps ?? vm.stepTracker.todayHardwareSteps
    }

    private var exerciseNames: [String] {
        let raw = allSessions.flatMap(\.exercises).map { $0.exerciseName.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
        var seen = Set<String>()
        return raw.filter { seen.insert($0.lowercased()).inserted }.sorted()
    }

    private var points: [(date: String, maxWeight: Double, totalReps: Int)] {
        let target = selectedExercise.isEmpty ? (exerciseNames.first ?? "") : selectedExercise
        guard !target.isEmpty else { return [] }
        return allSessions.sorted { $0.dateIso < $1.dateIso }.compactMap { s in
            let sets = s.exercises.filter { $0.exerciseName.caseInsensitiveCompare(target) == .orderedSame }.flatMap(\.sets)
            guard !sets.isEmpty else { return nil }
            return (s.dateIso, sets.map(\.weightKg).max() ?? 0, sets.reduce(0) { $0 + $1.reps })
        }
    }

    var body: some View {
        let totalSets = allSessions.reduce(0) { $0 + $1.exercises.reduce(0) { $0 + $1.sets.count } }
        let totalDist = allCardio.reduce(0.0) { $0 + $1.distanceKm }
        let totalSteps = allDailySteps.reduce(0) { $0 + $1.steps }
        let todaySummary = CalorieCalculator.buildDailySummary(
            dateIso: todayIso,
            profile: profiles.first,
            sessionsForDate: allSessions.filter { $0.dateIso == todayIso },
            cardioForDate: allCardio.filter { $0.dateIso == todayIso },
            dailySteps: todayStepsCount,
            foodForDate: allFood.filter { $0.dateIso == todayIso }
        )

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("PROGRESS & ANALYTICS")
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.accentPrimary)

                    LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                        statCard("TOTAL WORKOUTS", "\(allSessions.count)")
                        statCard("TOTAL SETS", "\(totalSets)")
                        statCard("TODAY'S STEPS", "\(todayStepsCount)")
                        statCard("WALK / RUN DIST", "\(IronLogFormat.num(totalDist)) km")
                        statCard("TODAY BURNED", "\(todaySummary.totalActivityBurn) kcal")
                        statCard("TODAY INTAKE", "\(todaySummary.totalFoodIntake) kcal")
                    }

                    let defTitle = todaySummary.calorieDeficit >= 0 ? "TODAY DEFICIT" : "TODAY SURPLUS"
                    statCard(defTitle, "\(abs(todaySummary.calorieDeficit)) kcal (Out \(todaySummary.totalEnergyOut) − In \(todaySummary.totalFoodIntake))")

                    if totalSteps > 0 {
                        statCard("TOTAL LOGGED STEPS", "\(totalSteps) steps (\(allDailySteps.count) days)")
                    }

                    Text("SELECT EXERCISE CHART")
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.textSecondary)

                    if exerciseNames.isEmpty {
                        Text("Log exercises in Today's Notebook to unlock charts.")
                            .foregroundStyle(IronLogTheme.textSecondary)
                    } else {
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(exerciseNames, id: \.self) { name in
                                    let active = (selectedExercise.isEmpty ? exerciseNames.first : selectedExercise) == name
                                    Button(name) { selectedExercise = name }
                                        .font(.caption.bold())
                                        .foregroundStyle(active ? Color(hex: 0x14110F) : IronLogTheme.textPrimary)
                                        .padding(.horizontal, 12)
                                        .padding(.vertical, 7)
                                        .background(active ? IronLogTheme.accentPrimary : IronLogTheme.surfaceElevated)
                                        .clipShape(Capsule())
                                }
                            }
                        }
                    }

                    if !points.isEmpty {
                        let activeName = selectedExercise.isEmpty ? (exerciseNames.first ?? "") : selectedExercise
                        VStack(alignment: .leading, spacing: 8) {
                            Text("\(activeName) — Top Weight (kg)")
                                .font(.headline)
                                .foregroundStyle(IronLogTheme.textPrimary)
                            MinimalLineChart(values: points.map(\.maxWeight), lineColor: IronLogTheme.accentPrimary)
                                .frame(height: 140)
                        }
                        .ironCard()

                        VStack(alignment: .leading, spacing: 8) {
                            Text("\(activeName) — Total Reps per Session")
                                .font(.headline)
                                .foregroundStyle(IronLogTheme.textPrimary)
                            MinimalLineChart(values: points.map { Double($0.totalReps) }, lineColor: IronLogTheme.accentSteel)
                                .frame(height: 140)
                        }
                        .ironCard()
                    }
                }
                .padding(16)
            }
            .background(IronLogTheme.bgBlack)
            .navigationBarHidden(true)
        }
    }

    private func statCard(_ label: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label)
                .font(.caption2.monospaced())
                .foregroundStyle(IronLogTheme.textSecondary)
            Text(value)
                .font(.title3.bold())
                .foregroundStyle(IronLogTheme.textPrimary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .ironCard()
    }
}

private struct MinimalLineChart: View {
    let values: [Double]
    let lineColor: Color

    var body: some View {
        Canvas { ctx, size in
            guard !values.isEmpty else { return }
            let minVal = (values.min() ?? 0) * 0.9
            let maxVal = max((values.max() ?? 1) * 1.1, minVal + 1)
            let span = maxVal - minVal

            let stepX = values.count == 1 ? size.width / 2 : size.width / CGFloat(values.count - 1)
            let pts: [CGPoint] = values.enumerated().map { idx, val in
                let x = values.count == 1 ? size.width / 2 : CGFloat(idx) * stepX
                let norm = (val - minVal) / span
                let y = size.height - CGFloat(norm) * (size.height - 16) - 8
                return CGPoint(x: x, y: y)
            }

            if pts.count > 1 {
                var path = Path()
                path.move(to: pts[0])
                for pt in pts.dropFirst() { path.addLine(to: pt) }
                ctx.stroke(path, with: .color(lineColor), style: StrokeStyle(lineWidth: 3, lineCap: .round))
            }
            for pt in pts {
                let circle = Path(ellipseIn: CGRect(x: pt.x - 5, y: pt.y - 5, width: 10, height: 10))
                ctx.fill(circle, with: .color(lineColor))
            }
        }
    }
}
