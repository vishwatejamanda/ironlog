import SwiftData
import SwiftUI

struct TodayView: View {
    @Bindable var vm: IronLogViewModel
    var onOpenProfile: () -> Void
    var onOpenFoodTab: () -> Void = {}
    var onOpenSleep: () -> Void = {}

    @Environment(\.modelContext) private var modelContext
    @Query(sort: \WorkoutSession.createdAt, order: .forward) private var allSessions: [WorkoutSession]
    @Query(sort: \SplitDay.orderIndex, order: .forward) private var splitDays: [SplitDay]
    @Query(sort: \CardioEntry.createdAt, order: .forward) private var allCardio: [CardioEntry]
    @Query private var profiles: [UserProfile]
    @Query private var allDailySteps: [DailySteps]
    @Query(sort: \FoodEntry.createdAt, order: .forward) private var allFood: [FoodEntry]
    @Query(sort: \SleepSession.createdAt, order: .reverse) private var allSleep: [SleepSession]
    @Query(sort: \SleepMovementEvent.timestampMillis, order: .forward) private var allSleepEvents: [SleepMovementEvent]

    @State private var showNewSessionSheet = false
    @State private var showCardioSheet = false
    @State private var showFoodSheet = false
    @State private var foodSheetCategory: MealCategory = .breakfast
    @State private var showEditStepsAlert = false
    @State private var stepsDraft = ""
    @State private var guideExerciseName: String?

    private var todayIso: String { IronLogFormat.todayIso() }
    private var userProfile: UserProfile? { profiles.first }
    private var todaySteps: Int {
        allDailySteps.first(where: { $0.dateIso == todayIso })?.steps ?? vm.stepTracker.todayHardwareSteps
    }
    private var stepGoal: Int { userProfile?.dailyStepGoal ?? 8000 }

    private var sessionsForDate: [WorkoutSession] {
        allSessions.filter { $0.dateIso == vm.selectedDateIso }
    }
    private var cardioForDate: [CardioEntry] {
        allCardio.filter { $0.dateIso == vm.selectedDateIso }
    }
    private var foodForDate: [FoodEntry] {
        allFood.filter { $0.dateIso == vm.selectedDateIso }
    }
    private var stepsForSelectedDate: Int {
        if vm.selectedDateIso == todayIso { return todaySteps }
        return allDailySteps.first(where: { $0.dateIso == vm.selectedDateIso })?.steps ?? 0
    }
    private var dailySummary: DailyCalorieSummary {
        CalorieCalculator.buildDailySummary(
            dateIso: vm.selectedDateIso,
            profile: userProfile,
            sessionsForDate: sessionsForDate,
            cardioForDate: cardioForDate,
            dailySteps: stepsForSelectedDate,
            foodForDate: foodForDate
        )
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    headerBar
                    DailyCalorieSummaryBanner(
                        summary: dailySummary,
                        dailyCalorieGoal: userProfile?.dailyCalorieGoal ?? 0,
                        onAddFood: {
                            foodSheetCategory = .breakfast
                            showFoodSheet = true
                        },
                        onLogCardio: { showCardioSheet = true }
                    )
                    if vm.selectedDateIso == todayIso {
                        stepsCard
                        reminderBanner
                    }

                    Button(action: onOpenFoodTab) {
                        HStack {
                            Label(
                                foodForDate.isEmpty
                                    ? "Food Log · No meals logged yet"
                                    : "Food Log · \(foodForDate.count) items · \(dailySummary.totalFoodIntake) kcal",
                                systemImage: "fork.knife"
                            )
                            .font(.subheadline)
                            .foregroundStyle(IronLogTheme.textPrimary)
                            Spacer()
                            Text("Open Food →")
                                .font(.caption.bold())
                                .foregroundStyle(IronLogTheme.accentPrimary)
                        }
                        .ironCard()
                    }
                    .buttonStyle(.plain)

                    sleepSummaryCard

                    if sessionsForDate.isEmpty && cardioForDate.isEmpty {
                        emptyDayCard
                    } else {
                        ForEach(cardioForDate) { entry in
                            CardioLogCardView(
                                entry: entry,
                                onOpenGuide: { guideExerciseName = entry.activityType },
                                onDelete: { vm.deleteCardio(entry, context: modelContext) }
                            )
                        }
                        ForEach(sessionsForDate) { session in
                            SessionCardView(
                                session: session,
                                allSessions: allSessions,
                                dateIso: vm.selectedDateIso,
                                vm: vm,
                                onOpenGuide: { name in guideExerciseName = name }
                            )
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            }
            .background(IronLogTheme.bgBlack)
            .navigationBarHidden(true)
            .sheet(isPresented: $showNewSessionSheet) {
                NewWorkoutSheet(splitDays: splitDays) { label, split in
                    vm.createWorkoutSession(dateIso: vm.selectedDateIso, label: label, fromSplit: split, context: modelContext)
                }
            }
            .sheet(isPresented: $showCardioSheet) {
                CardioLogSheet { type, min, dist, inc, steps, cal, notes in
                    vm.addCardio(
                        dateIso: vm.selectedDateIso,
                        activityType: type,
                        durationMinutes: min,
                        distanceKm: dist,
                        inclinePercent: inc,
                        steps: steps,
                        calories: cal,
                        notes: notes,
                        context: modelContext
                    )
                }
            }
            .sheet(isPresented: $showFoodSheet) {
                FoodLogSheet(initialCategory: foodSheetCategory) { cat, fType, fName, qty, unit, kcal, p, c, f, notes in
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
            .sheet(item: Binding(
                get: { guideExerciseName.map { IdentifiableString(value: $0) } },
                set: { guideExerciseName = $0?.value }
            )) { item in
                ExerciseGuideSheet(exerciseName: item.value, vm: vm)
            }
            .alert("Update Today's Steps", isPresented: $showEditStepsAlert) {
                TextField("Steps", text: $stepsDraft)
                    .keyboardType(.numberPad)
                Button("Save") {
                    if let val = Int(stepsDraft) {
                        vm.upsertTodaySteps(val, goal: stepGoal, context: modelContext)
                    }
                }
                Button("Cancel", role: .cancel) {}
            }
        }
    }

    private var sleepSummaryCard: some View {
        let sleepForDate = allSleep.first(where: { $0.dateIso == vm.selectedDateIso })
        let bedH = userProfile?.targetBedtimeHour ?? 23
        let bedM = userProfile?.targetBedtimeMinute ?? 0
        let wakeH = userProfile?.targetWakeHour ?? 7
        let wakeM = userProfile?.targetWakeMinute ?? 0
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let activeNightIso = SleepEngine.currentNightWakeDateIso(nowMillis: nowMs, bedHour: bedH)
        let (schedBed, _) = SleepEngine.scheduledWindowMillis(wakeDateIso: activeNightIso, bedHour: bedH, bedMinute: bedM, wakeHour: wakeH, wakeMinute: wakeM)
        let liveEval = SleepEngine.evaluateLiveBedtimeStatus(
            nowMillis: nowMs,
            scheduledBedtimeMillis: schedBed,
            signals: allSleepEvents.filter { $0.nightDateIso == activeNightIso }.map {
                NightActivitySignal(timestampMillis: $0.timestampMillis, stepDelta: $0.stepDelta, screenActive: $0.eventType.contains("SCREEN"), unlocked: true, note: $0.eventDescription)
            }
        )
        let isAwakeAlert = vm.selectedDateIso == todayIso && (liveEval.state == .notAsleepYetSteps || liveEval.state == .notAsleepYetScreen)
        let labelText: String = {
            if isAwakeAlert { return liveEval.headline }
            if let s = sleepForDate {
                return "Sleep · \(SleepEngine.formatDuration(s.totalSleepMinutes)) · Score \(s.sleepScore) (\(s.qualityPercent)%)"
            }
            return String(format: "Sleep · Not logged yet (Target %02d:%02d)", bedH, bedM)
        }()

        return Button(action: onOpenSleep) {
            HStack {
                Label(labelText, systemImage: "moon.zzz")
                    .font(.subheadline)
                    .foregroundStyle(IronLogTheme.textPrimary)
                Spacer()
                Text("Open Sleep →")
                    .font(.caption.bold())
                    .foregroundStyle(Color(hex: 0xF472B6))
            }
            .ironCard(borderColor: isAwakeAlert ? IronLogTheme.accentOchre : IronLogTheme.borderSubtle)
        }
        .buttonStyle(.plain)
    }

    private var headerBar: some View {
        HStack(alignment: .center) {
            VStack(alignment: .leading, spacing: 2) {
                let name = userProfile?.name.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
                let title = vm.selectedDateIso == todayIso
                    ? (name.isEmpty ? vm.greetingTitle : "\(vm.greetingTitle), \(name)")
                    : "EDITING LOG"
                Text(title)
                    .font(.title3.bold())
                    .foregroundStyle(vm.selectedDateIso == todayIso ? IronLogTheme.textPrimary : IronLogTheme.accentOchre)
                Text(vm.formattedHeaderDate(vm.selectedDateIso))
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
            }
            Spacer()
            HStack(spacing: 6) {
                if vm.selectedDateIso != todayIso {
                    Button("Today") { vm.selectedDateIso = todayIso }
                        .font(.caption.bold())
                        .padding(.horizontal, 10)
                        .padding(.vertical, 7)
                        .background(IronLogTheme.surfaceDark)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                }
                Button {
                    showCardioSheet = true
                } label: {
                    Label("Walk/Run", systemImage: "figure.run")
                        .font(.caption.bold())
                        .foregroundStyle(IronLogTheme.accentSteel)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 8)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(IronLogTheme.accentSteel.opacity(0.6), lineWidth: 1))
                }
                Button {
                    showNewSessionSheet = true
                } label: {
                    Label("Workout", systemImage: "plus")
                        .font(.caption.bold())
                        .foregroundStyle(Color(hex: 0x14110F))
                        .padding(.horizontal, 10)
                        .padding(.vertical, 8)
                        .background(IronLogTheme.accentPrimary)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
            }
        }
    }

    private var stepsCard: some View {
        let progress = min(Double(todaySteps) / Double(max(stepGoal, 1)), 1.0)
        return VStack(alignment: .leading, spacing: 8) {
            HStack {
                Label("TODAY'S STEPS", systemImage: "figure.walk")
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.accentPrimary)
                Spacer()
                Button("Edit") {
                    stepsDraft = String(todaySteps)
                    showEditStepsAlert = true
                }
                .font(.caption.bold())
                .foregroundStyle(IronLogTheme.accentSteel)
            }
            HStack(alignment: .firstTextBaseline) {
                Text("\(todaySteps)")
                    .font(.title2.bold())
                    .foregroundStyle(IronLogTheme.textPrimary)
                Text("/ \(stepGoal) goal")
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
                Spacer()
                Text(vm.stepTracker.isTrackingActive ? "CoreMotion Live" : "Manual / Ready")
                    .font(.caption2.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
            }
            ProgressView(value: progress)
                .tint(IronLogTheme.accentPrimary)
        }
        .ironCard()
    }

    private var reminderBanner: some View {
        let gymStatus = vm.gymReminder.enabled ? "Gym \(vm.gymReminder.formattedTime)" : "Gym Off"
        let walkStatus = vm.walkingReminder.enabled ? "Walk \(vm.walkingReminder.formattedTime)" : "Walk Off"
        return Button(action: onOpenProfile) {
            HStack {
                Image(systemName: "bell")
                    .foregroundStyle(IronLogTheme.accentOchre)
                Text("Reminders: \(gymStatus) · \(walkStatus)")
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
                Spacer()
                Text("Configure")
                    .font(.caption.bold())
                    .foregroundStyle(IronLogTheme.accentPrimary)
            }
            .ironCard(background: IronLogTheme.surfaceDark)
        }
        .buttonStyle(.plain)
    }

    private var emptyDayCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("No session logged for this date.")
                .font(.headline)
                .foregroundStyle(IronLogTheme.textPrimary)
            Text("Load a day from your 5-Day Split, log walking/running, or start a blank session.")
                .font(.subheadline)
                .foregroundStyle(IronLogTheme.textSecondary)

            Button {
                showCardioSheet = true
            } label: {
                Label("Log Custom Walking / Running", systemImage: "figure.run")
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .foregroundStyle(IronLogTheme.accentSteel)
                    .overlay(RoundedRectangle(cornerRadius: 10).stroke(IronLogTheme.accentSteel.opacity(0.6), lineWidth: 1))
            }

            if !splitDays.isEmpty {
                Divider().background(IronLogTheme.borderSubtle)
                Text("FROM YOUR 5-DAY SPLIT")
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.accentPrimary)
                ForEach(splitDays) { sp in
                    Button {
                        vm.createWorkoutSession(
                            dateIso: vm.selectedDateIso,
                            label: "\(sp.dayName) — \(sp.workoutTitle)",
                            fromSplit: sp,
                            context: modelContext
                        )
                    } label: {
                        HStack {
                            Text("\(sp.dayName): \(sp.workoutTitle) (\(sp.exercises.count) items)")
                                .font(.subheadline)
                                .foregroundStyle(IronLogTheme.textPrimary)
                            Spacer()
                            Image(systemName: "chevron.right")
                                .font(.caption)
                                .foregroundStyle(IronLogTheme.textSecondary)
                        }
                        .padding(10)
                        .background(IronLogTheme.surfaceElevated)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                    }
                }
            }
        }
        .ironCard()
    }
}

private struct IdentifiableString: Identifiable {
    let id = UUID()
    let value: String
}

private struct CardioLogCardView: View {
    let entry: CardioEntry
    var onOpenGuide: () -> Void
    var onDelete: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Label("\(entry.activityType) • \(entry.durationMinutes) min", systemImage: "figure.run")
                    .font(.headline)
                    .foregroundStyle(IronLogTheme.accentSteel)
                Spacer()
                Button(action: onOpenGuide) {
                    Image(systemName: "play.circle")
                        .foregroundStyle(IronLogTheme.accentPrimary)
                }
                Button(action: onDelete) {
                    Image(systemName: "trash")
                        .foregroundStyle(IronLogTheme.textSecondary)
                }
            }
            HStack(spacing: 12) {
                if entry.distanceKm > 0 {
                    Text("Distance: \(IronLogFormat.num(entry.distanceKm)) km")
                        .font(.subheadline)
                        .foregroundStyle(IronLogTheme.textPrimary)
                }
                if entry.paceMinPerKm > 0 {
                    Text("Pace: \(IronLogFormat.num(entry.paceMinPerKm)) min/km")
                        .font(.subheadline)
                        .foregroundStyle(IronLogTheme.accentPrimary)
                }
                if entry.speedKmH > 0 {
                    Text("\(IronLogFormat.num(entry.speedKmH)) km/h")
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.textSecondary)
                }
            }
            let extras = [
                entry.inclinePercent > 0 ? "Incline: \(IronLogFormat.num(entry.inclinePercent))%" : nil,
                entry.steps > 0 ? "Steps: \(entry.steps)" : nil,
                entry.calories > 0 ? "\(entry.calories) kcal" : nil
            ].compactMap { $0 }.joined(separator: " · ")
            if !extras.isEmpty {
                Text(extras)
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
            }
            if !entry.notes.isEmpty {
                Text("Note: \(entry.notes)")
                    .font(.caption)
                    .foregroundStyle(IronLogTheme.textSecondary)
            }
        }
        .ironCard(borderColor: IronLogTheme.accentSteel.opacity(0.45))
    }
}

private struct SessionCardView: View {
    @Bindable var session: WorkoutSession
    let allSessions: [WorkoutSession]
    let dateIso: String
    @Bindable var vm: IronLogViewModel
    var onOpenGuide: (String) -> Void

    @Environment(\.modelContext) private var modelContext
    @State private var newExerciseName = ""

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                TextField("Workout Label", text: $session.workoutLabel)
                    .font(.headline)
                    .foregroundStyle(IronLogTheme.accentPrimary)
                Button {
                    vm.deleteSession(session, context: modelContext)
                } label: {
                    Image(systemName: "trash")
                        .foregroundStyle(IronLogTheme.textSecondary)
                }
            }

            let sortedExercises = session.exercises.sorted { $0.orderIndex < $1.orderIndex }
            ForEach(sortedExercises) { ex in
                ExerciseBlockView(
                    exercise: ex,
                    previous: vm.previousPerformance(for: ex.exerciseName, beforeDate: dateIso, sessions: allSessions),
                    vm: vm,
                    onOpenGuide: { onOpenGuide(ex.exerciseName) },
                    onDelete: { vm.deleteExercise(ex, context: modelContext) }
                )
            }

            HStack(spacing: 8) {
                TextField("Add exercise (e.g. Bench Press)", text: $newExerciseName)
                    .padding(10)
                    .background(IronLogTheme.bgBlack)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
                Button {
                    vm.addExercise(to: session, name: newExerciseName, context: modelContext)
                    newExerciseName = ""
                } label: {
                    Image(systemName: "plus")
                        .bold()
                        .foregroundStyle(Color(hex: 0x14110F))
                        .padding(11)
                        .background(IronLogTheme.accentPrimary)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
            }

            TextField("Workout notes (energy, form cues, soreness...)", text: $session.notes, axis: .vertical)
                .lineLimit(2...4)
                .padding(10)
                .background(IronLogTheme.bgBlack)
                .clipShape(RoundedRectangle(cornerRadius: 10))
                .font(.subheadline)
        }
        .ironCard()
    }
}

private struct ExerciseBlockView: View {
    @Bindable var exercise: ExerciseEntry
    let previous: PreviousPerformance?
    @Bindable var vm: IronLogViewModel
    var onOpenGuide: () -> Void
    var onDelete: () -> Void

    @Environment(\.modelContext) private var modelContext

    var body: some View {
        let sortedSets = exercise.sets.sorted { $0.setNumber < $1.setNumber }
        let todayVol = sortedSets.reduce(0.0) { $0 + $1.weightKg * Double($1.reps) }

        VStack(alignment: .leading, spacing: 8) {
            HStack {
                TextField("Exercise", text: $exercise.exerciseName)
                    .font(.subheadline.bold())
                    .foregroundStyle(IronLogTheme.textPrimary)
                Button(action: onOpenGuide) {
                    Image(systemName: "play.circle")
                        .foregroundStyle(IronLogTheme.accentPrimary)
                }
                Button(action: onDelete) {
                    Image(systemName: "xmark")
                        .font(.caption)
                        .foregroundStyle(IronLogTheme.textSecondary)
                }
            }

            if let previous {
                VStack(alignment: .leading, spacing: 3) {
                    Text("LAST (\(previous.dateIso)): \(previous.setsSummary)")
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.accentSteel)
                    if todayVol > 0 {
                        let diff = todayVol - previous.totalVolume
                        Text(diff >= 0 ? "Vol +\(IronLogFormat.num(diff))kg ↑" : "Vol \(IronLogFormat.num(diff))kg ↓")
                            .font(.caption.monospaced())
                            .foregroundStyle(diff >= 0 ? IronLogTheme.accentPrimary : IronLogTheme.accentOchre)
                    }
                }
                .padding(8)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(IronLogTheme.bgBlack.opacity(0.65))
                .clipShape(RoundedRectangle(cornerRadius: 8))
            } else {
                Text("First recorded session for this exercise")
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
            }

            HStack {
                Text("SET").frame(width: 36, alignment: .leading)
                Text("KG").frame(maxWidth: .infinity, alignment: .leading)
                Text("REPS").frame(maxWidth: .infinity, alignment: .leading)
                Spacer().frame(width: 28)
            }
            .font(.caption2.monospaced())
            .foregroundStyle(IronLogTheme.textSecondary)

            ForEach(sortedSets) { setItem in
                SetRowEditorView(
                    setItem: setItem,
                    onDelete: { vm.deleteSet(setItem, from: exercise, context: modelContext) }
                )
            }

            Button {
                vm.addSet(to: exercise, context: modelContext)
            } label: {
                Label("Add Set", systemImage: "plus")
                    .font(.caption.bold())
                    .foregroundStyle(IronLogTheme.accentPrimary)
            }
        }
        .ironCard(background: IronLogTheme.surfaceElevated, cornerRadius: 12)
    }
}

private struct SetRowEditorView: View {
    @Bindable var setItem: SetEntry
    var onDelete: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            Text("#\(setItem.setNumber)")
                .font(.caption.monospaced())
                .foregroundStyle(IronLogTheme.textSecondary)
                .frame(width: 32, alignment: .leading)
            TextField("0", value: $setItem.weightKg, format: .number)
                .keyboardType(.decimalPad)
                .padding(8)
                .background(IronLogTheme.bgBlack)
                .clipShape(RoundedRectangle(cornerRadius: 8))
            TextField("0", value: $setItem.reps, format: .number)
                .keyboardType(.numberPad)
                .padding(8)
                .background(IronLogTheme.bgBlack)
                .clipShape(RoundedRectangle(cornerRadius: 8))
            Button(action: onDelete) {
                Image(systemName: "minus.circle")
                    .foregroundStyle(IronLogTheme.textSecondary)
            }
        }
    }
}

private struct NewWorkoutSheet: View {
    let splitDays: [SplitDay]
    var onCreate: (String, SplitDay?) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var customLabel = ""

    var body: some View {
        NavigationStack {
            Form {
                Section("Custom Workout") {
                    TextField("Workout Name (Upper, Push, etc.)", text: $customLabel)
                    Button("Create Blank Session") {
                        onCreate(customLabel.isEmpty ? "Workout" : customLabel, nil)
                        dismiss()
                    }
                    .foregroundStyle(IronLogTheme.accentPrimary)
                }
                if !splitDays.isEmpty {
                    Section("Load From 5-Day Split") {
                        ForEach(splitDays) { sp in
                            Button("\(sp.dayName): \(sp.workoutTitle) (\(sp.exercises.count) items)") {
                                onCreate("\(sp.dayName) — \(sp.workoutTitle)", sp)
                                dismiss()
                            }
                        }
                    }
                }
            }
            .navigationTitle("Start Session")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
            }
        }
    }
}

private struct CardioLogSheet: View {
    var onSave: (String, Int, Double, Double, Int, Int, String) -> Void
    @Environment(\.dismiss) private var dismiss

    @State private var activityType = "Walking"
    @State private var durationText = "25"
    @State private var distanceText = ""
    @State private var inclineText = ""
    @State private var stepsText = ""
    @State private var caloriesText = ""
    @State private var notesText = ""

    var body: some View {
        NavigationStack {
            Form {
                Section("Activity Type") {
                    Picker("Preset", selection: $activityType) {
                        ForEach(["Walking", "Running", "Treadmill", "Outdoor"], id: \.self) { t in
                            Text(t).tag(t)
                        }
                    }
                    .pickerStyle(.segmented)
                    TextField("Custom Activity Name", text: $activityType)
                }
                Section("Metrics") {
                    TextField("Duration (minutes)", text: $durationText).keyboardType(.numberPad)
                    TextField("Distance (km)", text: $distanceText).keyboardType(.decimalPad)
                    TextField("Incline (%)", text: $inclineText).keyboardType(.decimalPad)
                    TextField("Steps", text: $stepsText).keyboardType(.numberPad)
                    TextField("Calories (optional)", text: $caloriesText).keyboardType(.numberPad)
                    TextField("Route / Speed / Notes", text: $notesText)
                }
            }
            .navigationTitle("Log Walking / Running")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        onSave(
                            activityType,
                            Int(durationText) ?? 25,
                            Double(distanceText) ?? 0.0,
                            Double(inclineText) ?? 0.0,
                            Int(stepsText) ?? 0,
                            Int(caloriesText) ?? 0,
                            notesText
                        )
                        dismiss()
                    }
                    .foregroundStyle(IronLogTheme.accentPrimary)
                }
            }
        }
    }
}
