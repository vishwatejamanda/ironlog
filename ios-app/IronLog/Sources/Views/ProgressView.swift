import SwiftData
import SwiftUI

struct ProgressViewScreen: View {
    @Bindable var vm: IronLogViewModel
    @Query private var allSessions: [WorkoutSession]
    @Query private var allCardio: [CardioEntry]
    @Query private var allDailySteps: [DailySteps]
    @Query private var allFood: [FoodEntry]
    @Query(sort: \SleepSession.dateIso, order: .reverse) private var allSleep: [SleepSession]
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

                    let latestSleep = allSleep.first
                    let last7Sleep = allSleep.filter {
                        guard let d = IronLogFormat.isoFormatter.date(from: $0.dateIso), $0.totalSleepMinutes > 0 else { return false }
                        let days = Calendar.current.dateComponents([.day], from: d, to: Date()).day ?? 99
                        return (0...6).contains(days)
                    }
                    let avg7 = last7Sleep.isEmpty ? 0 : last7Sleep.reduce(0) { $0 + $1.totalSleepMinutes } / last7Sleep.count
                    LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                        statCard(
                            "LAST NIGHT SLEEP",
                            latestSleep.map { "\(SleepEngine.formatDuration($0.totalSleepMinutes)) (Score \($0.sleepScore))" } ?? "--"
                        )
                        statCard("7-DAY AVG SLEEP", avg7 > 0 ? SleepEngine.formatDuration(avg7) : "--")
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

private enum SleepPeriodTab: String, CaseIterable, Identifiable {
    case day = "Day"
    case week = "Week"
    case month = "Month"
    var id: String { rawValue }
}

struct SleepAnalyticsView: View {
    @Bindable var vm: IronLogViewModel
    var onOpenProfile: () -> Void = {}

    @Environment(\.modelContext) private var modelContext
    @Query(sort: \SleepSession.dateIso, order: .reverse) private var allSleep: [SleepSession]
    @Query(sort: \SleepMovementEvent.timestampMillis, order: .forward) private var allEvents: [SleepMovementEvent]
    @Query private var profiles: [UserProfile]

    @State private var period: SleepPeriodTab = .day
    @State private var selectedDate = Date()
    @State private var showLogSheet = false
    @State private var statusBanner: String?

    private let sleepViolet = Color(hex: 0x9333EA)
    private let sleepVioletTrack = Color(hex: 0x33204A)
    private let sleepPink = Color(hex: 0xF472B6)
    private let sleepPinkTrack = Color(hex: 0x472138)
    private let sleepDeep = Color(hex: 0x6366F1)
    private let sleepCore = Color(hex: 0x3B82F6)
    private let sleepRem = Color(hex: 0xA855F7)
    private let sleepAwake = Color(hex: 0xF59E0B)

    private var profile: UserProfile? { profiles.first }
    private var goalMin: Int { min(max(profile?.sleepGoalMinutes ?? 480, 240), 720) }
    private var selectedIso: String { IronLogFormat.isoFormatter.string(from: selectedDate) }

    var body: some View {
        let map = Dictionary(uniqueKeysWithValues: allSleep.map { ($0.dateIso, $0) })
        let daySession = map[selectedIso]
        let bedH = profile?.targetBedtimeHour ?? 23
        let bedM = profile?.targetBedtimeMinute ?? 0
        let wakeH = profile?.targetWakeHour ?? 7
        let wakeM = profile?.targetWakeMinute ?? 0
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let activeNightIso = SleepEngine.currentNightWakeDateIso(nowMillis: nowMs, bedHour: bedH)
        let (schedBed, _) = SleepEngine.scheduledWindowMillis(wakeDateIso: activeNightIso, bedHour: bedH, bedMinute: bedM, wakeHour: wakeH, wakeMinute: wakeM)
        let liveEval = SleepEngine.evaluateLiveBedtimeStatus(
            nowMillis: nowMs,
            scheduledBedtimeMillis: schedBed,
            signals: allEvents.filter { $0.nightDateIso == activeNightIso }.map {
                NightActivitySignal(timestampMillis: $0.timestampMillis, stepDelta: $0.stepDelta, screenActive: $0.eventType.contains("SCREEN"), unlocked: true, note: $0.eventDescription)
            }
        )

        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    // Segmented Day | Week | Month + Sensor Check + Log
                    HStack {
                        Button {
                            Task {
                                let res = await vm.refreshOvernightSleepCheck(context: modelContext)
                                statusBanner = res != nil
                                    ? "Checked iPhone sensors: \(SleepEngine.formatDuration(res!.totalSleepMinutes))"
                                    : liveEval.headline
                            }
                        } label: {
                            Image(systemName: "waveform.path.ecg")
                                .foregroundStyle(sleepViolet)
                        }
                        Spacer()
                        Picker("Period", selection: $period) {
                            ForEach(SleepPeriodTab.allCases) { p in
                                Text(p.rawValue).tag(p)
                            }
                        }
                        .pickerStyle(.segmented)
                        .frame(maxWidth: 220)
                        Spacer()
                        Button {
                            showLogSheet = true
                        } label: {
                            Image(systemName: "square.and.pencil")
                                .foregroundStyle(IronLogTheme.textPrimary)
                        }
                    }

                    // Date / Week / Month Stepper
                    HStack {
                        Button {
                            shiftPeriod(-1)
                        } label: { Image(systemName: "chevron.left") }
                        Spacer()
                        Text(periodTitle)
                            .font(.headline)
                            .foregroundStyle(IronLogTheme.textPrimary)
                        Spacer()
                        Button {
                            shiftPeriod(1)
                        } label: { Image(systemName: "chevron.right") }
                    }
                    .foregroundStyle(IronLogTheme.textPrimary)

                    if let statusBanner {
                        Text(statusBanner)
                            .font(.caption)
                            .foregroundStyle(sleepPink)
                    }

                    switch period {
                    case .day:
                        liveNightBanner(liveEval: liveEval, bedH: bedH, bedM: bedM)
                        if let s = daySession {
                            daySleepContent(s)
                        } else {
                            emptySleepCard
                        }
                    case .week:
                        let dates = weekDates(around: selectedDate)
                        let prevDates = weekDates(around: Calendar.current.date(byAdding: .day, value: -7, to: selectedDate) ?? selectedDate)
                        periodSummaryView(
                            dates: dates,
                            previousDates: prevDates,
                            map: map,
                            periodWord: "week",
                            isMonth: false
                        )
                    case .month:
                        let dates = monthDates(around: selectedDate)
                        let prevDate = Calendar.current.date(byAdding: .month, value: -1, to: selectedDate) ?? selectedDate
                        let prevDates = monthDates(around: prevDate)
                        periodSummaryView(
                            dates: dates,
                            previousDates: prevDates,
                            map: map,
                            periodWord: "month",
                            isMonth: true
                        )
                    }
                }
                .padding(16)
            }
            .background(IronLogTheme.bgBlack)
            .navigationBarHidden(true)
            .sheet(isPresented: $showLogSheet) {
                LogSleepSheet(
                    dateIso: selectedIso,
                    existing: daySession,
                    defaultBedHour: bedH,
                    defaultBedMinute: bedM,
                    defaultWakeHour: wakeH,
                    defaultWakeMinute: wakeM
                ) { inBed, start, wake, pickups, extraAwake, postSteps, midSteps, status, notes in
                    vm.saveSleepSession(
                        dateIso: selectedIso,
                        inBedAtMillis: inBed,
                        sleepStartMillis: start,
                        wakeTimeMillis: wake,
                        pickupCount: pickups,
                        awakeExtraMinutes: extraAwake,
                        postBedtimeSteps: postSteps,
                        midNightSteps: midSteps,
                        status: status,
                        source: "Manual",
                        notes: notes,
                        existingId: daySession?.id,
                        context: modelContext
                    )
                }
            }
        }
    }

    private func liveNightBanner(liveEval: LiveBedtimeEvaluation, bedH: Int, bedM: Int) -> some View {
        let isAlert = liveEval.state == .notAsleepYetSteps || liveEval.state == .notAsleepYetScreen
        return VStack(alignment: .leading, spacing: 6) {
            HStack {
                Label("NIGHT SENSOR MONITOR", systemImage: isAlert ? "figure.walk" : "moon.stars")
                    .font(.caption2.monospaced())
                    .foregroundStyle(isAlert ? sleepAwake : sleepViolet)
                Spacer()
                Button(String(format: "Target %02d:%02d", bedH, bedM), action: onOpenProfile)
                    .font(.caption2.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
            }
            Text(liveEval.headline)
                .font(.subheadline.bold())
                .foregroundStyle(IronLogTheme.textPrimary)
            Text(liveEval.detail)
                .font(.caption)
                .foregroundStyle(IronLogTheme.textSecondary)
            HStack(spacing: 8) {
                Button("Check iPhone Motion") {
                    Task {
                        _ = await vm.refreshOvernightSleepCheck(context: modelContext)
                        statusBanner = "Updated from iPhone pedometer & motion coprocessor"
                    }
                }
                .font(.caption.bold())
                .foregroundStyle(sleepPink)
                .padding(.horizontal, 10).padding(.vertical, 6)
                .overlay(RoundedRectangle(cornerRadius: 8).stroke(sleepViolet.opacity(0.6), lineWidth: 1))

                Button("Not Asleep Yet") {
                    vm.logPostBedtimeStillAwake(stepDelta: 0, reason: "Awake after bedtime", context: modelContext)
                    statusBanner = "Marked awake — sleep timer paused"
                }
                .font(.caption.bold())
                .foregroundStyle(sleepAwake)
                .padding(.horizontal, 10).padding(.vertical, 6)
                .overlay(RoundedRectangle(cornerRadius: 8).stroke(sleepAwake.opacity(0.6), lineWidth: 1))
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .ironCard(borderColor: isAlert ? sleepAwake.opacity(0.75) : IronLogTheme.borderSubtle)
    }

    @ViewBuilder
    private func daySleepContent(_ s: SleepSession) -> some View {
        let insight = SleepEngine.getInsight(session: s, goalMinutes: goalMin)
        let goalProg = min(1.0, max(0.0, Double(s.totalSleepMinutes) / Double(max(1, goalMin))))
        let scoreProg = min(1.0, max(0.0, Double(s.sleepScore) / 100.0))

        VStack(spacing: 10) {
            ZStack {
                Circle().stroke(sleepVioletTrack, lineWidth: 16)
                Circle()
                    .trim(from: 0, to: goalProg)
                    .stroke(sleepViolet, style: StrokeStyle(lineWidth: 16, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                Circle().stroke(sleepPinkTrack, lineWidth: 16).padding(22)
                Circle()
                    .trim(from: 0, to: scoreProg)
                    .stroke(sleepPink, style: StrokeStyle(lineWidth: 16, lineCap: .round))
                    .rotationEffect(.degrees(-90))
                    .padding(22)
                VStack(spacing: 2) {
                    Text("\(s.sleepScore)")
                        .font(.system(size: 40, weight: .bold))
                        .foregroundStyle(IronLogTheme.textPrimary)
                    Text("Sleep score")
                        .font(.caption)
                        .foregroundStyle(IronLogTheme.textSecondary)
                }
            }
            .frame(width: 190, height: 190)

            Text(insight.title)
                .font(.title3.bold())
                .foregroundStyle(IronLogTheme.textPrimary)
            Text(insight.message)
                .font(.caption)
                .foregroundStyle(IronLogTheme.textSecondary)
                .multilineTextAlignment(.center)
        }

        if s.detectionStatus != "Confirmed" && s.detectionStatus != "Manual" {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(s.detectionStatus.uppercased())
                        .font(.caption2.monospaced())
                        .foregroundStyle(sleepPink)
                    if !s.notes.isEmpty {
                        Text(s.notes).font(.caption).foregroundStyle(IronLogTheme.textPrimary)
                    }
                }
                Spacer()
                Button("Confirm") {
                    vm.confirmSleepSession(s, context: modelContext)
                }
                .font(.caption.bold())
                .padding(.horizontal, 12).padding(.vertical, 6)
                .background(sleepViolet)
                .foregroundStyle(.white)
                .clipShape(RoundedRectangle(cornerRadius: 8))
            }
            .ironCard(background: sleepVioletTrack.opacity(0.45), borderColor: sleepViolet)
        }

        HStack(spacing: 10) {
            VStack(alignment: .leading, spacing: 4) {
                Label("Sleep time", systemImage: "moon.zzz")
                    .font(.caption)
                    .foregroundStyle(IronLogTheme.textSecondary)
                Text(SleepEngine.formatDuration(s.totalSleepMinutes))
                    .font(.title2.bold())
                    .foregroundStyle(IronLogTheme.textPrimary)
                Text(insight.durationTag)
                    .font(.caption.bold())
                    .foregroundStyle(insight.durationTag == "Low" ? sleepAwake : Color.green)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .ironCard()

            VStack(alignment: .leading, spacing: 4) {
                Label("Sleep quality", systemImage: "sparkles")
                    .font(.caption)
                    .foregroundStyle(IronLogTheme.textSecondary)
                Text("\(s.qualityPercent)%")
                    .font(.title2.bold())
                    .foregroundStyle(IronLogTheme.textPrimary)
                Text(insight.qualityTag)
                    .font(.caption.bold())
                    .foregroundStyle(insight.qualityTag == "Low" ? sleepAwake : Color.green)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .ironCard()
        }

        let segs = SleepEngine.decodeSegments(s.segmentsJson)
        let totalDur = max(1, segs.reduce(0) { $0 + $1.durationMin })
        VStack(spacing: 8) {
            GeometryReader { geo in
                HStack(spacing: 1) {
                    ForEach(segs) { seg in
                        let w = geo.size.width * CGFloat(seg.durationMin) / CGFloat(totalDur)
                        Rectangle()
                            .fill(stageColor(seg.type))
                            .frame(width: max(2, w))
                    }
                }
            }
            .frame(height: 36)
            .clipShape(RoundedRectangle(cornerRadius: 8))

            HStack {
                Text(shortTime(s.sleepStartMillis))
                Spacer()
                Text(s.postBedtimeSteps > 0 ? "\(s.postBedtimeSteps) post-bed steps" : "\(s.pickupCount) wakeups")
                    .foregroundStyle(sleepPink)
                Spacer()
                Text(shortTime(s.wakeTimeMillis))
            }
            .font(.caption2.monospaced())
            .foregroundStyle(IronLogTheme.textSecondary)
        }
        .ironCard()

        let span = max(1, s.deepMinutes + s.coreMinutes + s.remMinutes + s.awakeMinutes)
        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
            stageTile("Deep", sleepDeep, s.deepMinutes, (s.deepMinutes * 100) / span, s.deepMinutes < 55 ? "Low" : "Good")
            stageTile("Core", sleepCore, s.coreMinutes, (s.coreMinutes * 100) / span, "Good")
            stageTile("REM", sleepRem, s.remMinutes, (s.remMinutes * 100) / span, s.remMinutes < 60 ? "Low" : "Good")
            stageTile("Awake", sleepAwake, s.awakeMinutes, (s.awakeMinutes * 100) / span, "\(s.pickupCount) pickups")
        }
    }

    private func stageTile(_ title: String, _ color: Color, _ mins: Int, _ pct: Int, _ status: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack {
                Circle().fill(color).frame(width: 8, height: 8)
                Text(title).font(.subheadline).foregroundStyle(IronLogTheme.textPrimary)
                Spacer()
                Text("\(pct)%").font(.caption).foregroundStyle(IronLogTheme.textSecondary)
            }
            Text(SleepEngine.formatDuration(mins))
                .font(.title3.bold())
                .foregroundStyle(IronLogTheme.textPrimary)
            Text(status)
                .font(.caption2.bold())
                .foregroundStyle(status == "Low" ? IronLogTheme.dangerRed : Color.green)
        }
        .ironCard()
    }

    private var emptySleepCard: some View {
        VStack(spacing: 12) {
            Text("No Sleep Logged for \(selectedIso)")
                .font(.headline)
                .foregroundStyle(IronLogTheme.textPrimary)
            Text("Tap Check iPhone Motion or Log Sleep to enter bedtime & wake time.")
                .font(.caption)
                .foregroundStyle(IronLogTheme.textSecondary)
                .multilineTextAlignment(.center)
            Button("Log Sleep") { showLogSheet = true }
                .font(.subheadline.bold())
                .padding(.horizontal, 18).padding(.vertical, 10)
                .background(sleepViolet)
                .foregroundStyle(.white)
                .clipShape(RoundedRectangle(cornerRadius: 10))
        }
        .frame(maxWidth: .infinity)
        .ironCard()
    }

    private func periodSummaryView(
        dates: [Date],
        previousDates: [Date],
        map: [String: SleepSession],
        periodWord: String,
        isMonth: Bool
    ) -> some View {
        let sessions = dates.compactMap { map[IronLogFormat.isoFormatter.string(from: $0)] }.filter { $0.totalSleepMinutes > 0 }
        let prev = previousDates.compactMap { map[IronLogFormat.isoFormatter.string(from: $0)] }.filter { $0.totalSleepMinutes > 0 }
        let avgMin = sessions.isEmpty ? 0 : sessions.reduce(0) { $0 + $1.totalSleepMinutes } / sessions.count
        let avgQual = sessions.isEmpty ? 0 : sessions.reduce(0) { $0 + $1.qualityPercent } / sessions.count
        let avgDeep = sessions.isEmpty ? 0 : sessions.reduce(0) { $0 + $1.deepMinutes } / sessions.count
        let prevAvg = prev.isEmpty ? 0 : prev.reduce(0) { $0 + $1.totalSleepMinutes } / prev.count
        let diff = avgMin - prevAvg
        let totalMin = sessions.reduce(0) { $0 + $1.totalSleepMinutes }
        let bestDeep = sessions.max(by: { $0.deepMinutes < $1.deepMinutes })
        let bestQual = sessions.max(by: { $0.qualityPercent < $1.qualityPercent })
        let maxScale = max(goalMin + 60, sessions.map(\.totalSleepMinutes).max() ?? goalMin)

        return VStack(alignment: .leading, spacing: 12) {
            Text(SleepEngine.formatDuration(avgMin))
                .font(.system(size: 32, weight: .bold))
                .foregroundStyle(IronLogTheme.textPrimary)
            Text("Avg sleep time")
                .font(.caption)
                .foregroundStyle(IronLogTheme.textSecondary)

            HStack {
                VStack(alignment: .leading) {
                    Text("\(avgQual)%").font(.headline).foregroundStyle(IronLogTheme.textPrimary)
                    Text("Avg quality").font(.caption2).foregroundStyle(IronLogTheme.textSecondary)
                }.frame(maxWidth: .infinity, alignment: .leading)
                VStack(alignment: .leading) {
                    Text(SleepEngine.formatDuration(avgDeep)).font(.headline).foregroundStyle(IronLogTheme.textPrimary)
                    Text("Avg deep").font(.caption2).foregroundStyle(IronLogTheme.textSecondary)
                }.frame(maxWidth: .infinity, alignment: .leading)
            }

            VStack(alignment: .leading, spacing: 8) {
                Text("Goal: \(SleepEngine.formatDuration(goalMin))")
                    .font(.caption2.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
                GeometryReader { geo in
                    let h = geo.size.height
                    let goalY = h * CGFloat(1.0 - min(1.0, Double(goalMin) / Double(max(1, maxScale))))
                    ZStack(alignment: .bottomLeading) {
                        Path { p in
                            p.move(to: CGPoint(x: 0, y: goalY))
                            p.addLine(to: CGPoint(x: geo.size.width, y: goalY))
                        }
                        .stroke(style: StrokeStyle(lineWidth: 1, dash: [5, 4]))
                        .foregroundStyle(IronLogTheme.textSecondary.opacity(0.6))

                        HStack(alignment: .bottom, spacing: isMonth ? 2 : 6) {
                            ForEach(Array(dates.enumerated()), id: \.offset) { _, d in
                                let iso = IronLogFormat.isoFormatter.string(from: d)
                                let mins = map[iso]?.totalSleepMinutes ?? 0
                                let barH = max(mins > 0 ? 4 : 2, h * CGFloat(min(1.0, Double(mins) / Double(max(1, maxScale)))))
                                RoundedRectangle(cornerRadius: 4)
                                    .fill(mins <= 0 ? Color.gray.opacity(0.25) : (mins >= goalMin ? sleepViolet : Color.gray.opacity(0.55)))
                                    .frame(height: barH)
                                    .frame(maxWidth: .infinity)
                            }
                        }
                    }
                }
                .frame(height: 145)
            }
            .ironCard()

            LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 10) {
                periodTile("Total sleep time", SleepEngine.formatDuration(totalMin), "\(sessions.count) nights")
                let delta = prev.isEmpty ? "No prev \(periodWord)" : "\(diff >= 0 ? "+" : "-")\(SleepEngine.formatDuration(abs(diff)))"
                periodTile("vs previous \(periodWord)", delta, "")
                periodTile("Best deep sleep", bestDeep.map { SleepEngine.formatDuration($0.deepMinutes) } ?? "--", bestDeep?.dateIso ?? "")
                periodTile("Best sleep quality", bestQual.map { "\($0.qualityPercent)%" } ?? "--", bestQual?.dateIso ?? "")
            }
        }
    }

    private func periodTile(_ label: String, _ primary: String, _ sub: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            if !sub.isEmpty {
                Text(sub).font(.caption2).foregroundStyle(IronLogTheme.textSecondary)
            }
            Text(primary).font(.title3.bold()).foregroundStyle(IronLogTheme.textPrimary)
            Text(label).font(.caption2).foregroundStyle(IronLogTheme.textSecondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .ironCard()
    }

    private func stageColor(_ t: SleepStageType) -> Color {
        switch t {
        case .deep: return sleepDeep
        case .core: return sleepCore
        case .rem: return sleepRem
        case .awake: return sleepAwake
        }
    }

    private func shortTime(_ ms: Int64) -> String {
        let df = DateFormatter(); df.dateFormat = "hh:mm a"
        return df.string(from: Date(timeIntervalSince1970: TimeInterval(ms) / 1000.0))
    }

    private var periodTitle: String {
        let df = DateFormatter()
        switch period {
        case .day:
            df.dateFormat = "EEE, MMM d"
            return df.string(from: selectedDate)
        case .week:
            return "Week of \(IronLogFormat.isoFormatter.string(from: weekDates(around: selectedDate).first ?? selectedDate))"
        case .month:
            df.dateFormat = "MMMM yyyy"
            return df.string(from: selectedDate)
        }
    }

    private func shiftPeriod(_ delta: Int) {
        let comp: Calendar.Component = period == .day ? .day : (period == .week ? .weekOfYear : .month)
        selectedDate = Calendar.current.date(byAdding: comp, value: delta, to: selectedDate) ?? selectedDate
    }

    private func weekDates(around date: Date) -> [Date] {
        let cal = Calendar.current
        let weekday = (cal.component(.weekday, from: date) + 5) % 7
        let monday = cal.date(byAdding: .day, value: -weekday, to: date) ?? date
        return (0..<7).compactMap { cal.date(byAdding: .day, value: $0, to: monday) }
    }

    private func monthDates(around date: Date) -> [Date] {
        let cal = Calendar.current
        guard let range = cal.range(of: .day, in: .month, for: date),
              let first = cal.date(from: cal.dateComponents([.year, .month], from: date)) else { return [] }
        return range.compactMap { cal.date(byAdding: .day, value: $0 - 1, to: first) }
    }
}

private struct LogSleepSheet: View {
    @Environment(\.dismiss) private var dismiss
    let dateIso: String
    let existing: SleepSession?
    let defaultBedHour: Int
    let defaultBedMinute: Int
    let defaultWakeHour: Int
    let defaultWakeMinute: Int
    let onSave: (Int64, Int64, Int64, Int, Int, Int, Int, String, String) -> Void

    @State private var bedTime = Date()
    @State private var wakeTime = Date()
    @State private var pickupsText = "0"
    @State private var postStepsText = "0"
    @State private var isAllNighter = false
    @State private var notes = ""

    var body: some View {
        NavigationStack {
            Form {
                Toggle("Did not sleep (All-nighter)", isOn: $isAllNighter)
                if !isAllNighter {
                    DatePicker("Fell Asleep", selection: $bedTime, displayedComponents: .hourAndMinute)
                    DatePicker("Wake Up", selection: $wakeTime, displayedComponents: .hourAndMinute)
                    TextField("Night wakeups", text: $pickupsText).keyboardType(.numberPad)
                    TextField("Post-bedtime steps", text: $postStepsText).keyboardType(.numberPad)
                }
                TextField("Notes", text: $notes)
            }
            .navigationTitle("Log Sleep (\(dateIso))")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        let cal = Calendar.current
                        let bC = cal.dateComponents([.hour, .minute], from: bedTime)
                        let wC = cal.dateComponents([.hour, .minute], from: wakeTime)
                        let (startMs, wakeMs) = SleepEngine.scheduledWindowMillis(
                            wakeDateIso: dateIso,
                            bedHour: bC.hour ?? defaultBedHour,
                            bedMinute: bC.minute ?? defaultBedMinute,
                            wakeHour: wC.hour ?? defaultWakeHour,
                            wakeMinute: wC.minute ?? defaultWakeMinute
                        )
                        if isAllNighter {
                            onSave(startMs, startMs, startMs, Int(pickupsText) ?? 0, 0, Int(postStepsText) ?? 0, 0, "All-Nighter (Manual)", notes)
                        } else {
                            let pickups = Int(pickupsText) ?? 0
                            onSave(startMs - 15 * 60_000, startMs, wakeMs, pickups, pickups * 8, Int(postStepsText) ?? 0, 0, "Confirmed", notes)
                        }
                        dismiss()
                    }
                }
            }
            .onAppear {
                let cal = Calendar.current
                if let e = existing {
                    bedTime = Date(timeIntervalSince1970: TimeInterval(e.sleepStartMillis) / 1000.0)
                    wakeTime = Date(timeIntervalSince1970: TimeInterval(e.wakeTimeMillis) / 1000.0)
                    pickupsText = "\(e.pickupCount)"
                    postStepsText = "\(e.postBedtimeSteps)"
                    notes = e.notes
                } else {
                    bedTime = cal.date(bySettingHour: defaultBedHour, minute: defaultBedMinute, second: 0, of: Date()) ?? Date()
                    wakeTime = cal.date(bySettingHour: defaultWakeHour, minute: defaultWakeMinute, second: 0, of: Date()) ?? Date()
                }
            }
        }
    }
}
