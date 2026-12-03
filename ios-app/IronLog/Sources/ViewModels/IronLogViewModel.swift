import Foundation
import Observation
import SwiftData

@Observable
@MainActor
final class IronLogViewModel {
    var selectedDateIso: String = IronLogFormat.todayIso()
    var gymReminder: ReminderConfig = ReminderService.load(type: .gym)
    var walkingReminder: ReminderConfig = ReminderService.load(type: .walking)

    let stepTracker = StepTrackerService()

    var greetingTitle: String {
        let hour = Calendar.current.component(.hour, from: Date())
        switch hour {
        case 5...11: return "Good Morning"
        case 12...16: return "Good Afternoon"
        default: return "Good Evening"
        }
    }

    func formattedHeaderDate(_ iso: String) -> String {
        guard let date = IronLogFormat.isoFormatter.date(from: iso) else { return iso }
        let df = DateFormatter()
        df.dateFormat = "EEE, dd MMM yyyy"
        return df.string(from: date)
    }

    func previousPerformance(
        for exerciseName: String,
        beforeDate: String,
        sessions: [WorkoutSession]
    ) -> PreviousPerformance? {
        let clean = exerciseName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        guard !clean.isEmpty else { return nil }

        let past = sessions
            .filter { $0.dateIso < beforeDate }
            .sorted { $0.dateIso > $1.dateIso }

        for s in past {
            if let ex = s.exercises.first(where: {
                $0.exerciseName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() == clean
            }), !ex.sets.isEmpty {
                let sortedSets = ex.sets.sorted { $0.setNumber < $1.setNumber }
                let summary = sortedSets.map { "\(IronLogFormat.num($0.weightKg))kg×\($0.reps)" }.joined(separator: " · ")
                let vol = sortedSets.reduce(0.0) { $0 + $1.weightKg * Double($1.reps) }
                let maxW = sortedSets.map(\.weightKg).max() ?? 0.0
                let reps = sortedSets.reduce(0) { $0 + $1.reps }
                return PreviousPerformance(
                    dateIso: s.dateIso,
                    setsSummary: summary,
                    totalVolume: vol,
                    maxWeight: maxW,
                    totalReps: reps
                )
            }
        }
        return nil
    }

    func createWorkoutSession(dateIso: String, label: String, fromSplit: SplitDay? = nil, context: ModelContext) {
        let trimmed = label.trimmingCharacters(in: .whitespacesAndNewlines)
        let session = WorkoutSession(dateIso: dateIso, workoutLabel: trimmed.isEmpty ? "Workout" : trimmed)
        context.insert(session)

        if let split = fromSplit {
            let sorted = split.exercises.sorted { $0.orderIndex < $1.orderIndex }
            for (idx, spEx) in sorted.enumerated() {
                let entry = ExerciseEntry(exerciseName: spEx.exerciseName, orderIndex: idx, session: session)
                context.insert(entry)
                let setCount = max(1, spEx.targetSets)
                for sIdx in 1...setCount {
                    let st = SetEntry(setNumber: sIdx, weightKg: 0, reps: 0, exercise: entry)
                    context.insert(st)
                }
            }
        }
        try? context.save()
    }

    func deleteSession(_ session: WorkoutSession, context: ModelContext) {
        context.delete(session)
        try? context.save()
    }

    func addExercise(to session: WorkoutSession, name: String, context: ModelContext) {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        let ex = ExerciseEntry(exerciseName: trimmed, orderIndex: session.exercises.count, session: session)
        context.insert(ex)
        let firstSet = SetEntry(setNumber: 1, weightKg: 0, reps: 0, exercise: ex)
        context.insert(firstSet)
        try? context.save()
    }

    func deleteExercise(_ exercise: ExerciseEntry, context: ModelContext) {
        context.delete(exercise)
        try? context.save()
    }

    func addSet(to exercise: ExerciseEntry, context: ModelContext) {
        let sorted = exercise.sets.sorted { $0.setNumber < $1.setNumber }
        let last = sorted.last
        let newSet = SetEntry(
            setNumber: sorted.count + 1,
            weightKg: last?.weightKg ?? 0.0,
            reps: last?.reps ?? 0,
            exercise: exercise
        )
        context.insert(newSet)
        try? context.save()
    }

    func deleteSet(_ set: SetEntry, from exercise: ExerciseEntry, context: ModelContext) {
        context.delete(set)
        let remaining = exercise.sets.filter { $0.id != set.id }.sorted { $0.setNumber < $1.setNumber }
        for (idx, item) in remaining.enumerated() {
            item.setNumber = idx + 1
        }
        try? context.save()
    }

    func addCardio(
        dateIso: String,
        activityType: String,
        durationMinutes: Int,
        distanceKm: Double,
        inclinePercent: Double,
        steps: Int,
        calories: Int,
        notes: String,
        context: ModelContext
    ) {
        let cleanType = activityType.trimmingCharacters(in: .whitespacesAndNewlines)
        let entry = CardioEntry(
            dateIso: dateIso,
            activityType: cleanType.isEmpty ? "Walking" : cleanType,
            durationMinutes: max(1, durationMinutes),
            distanceKm: max(0.0, distanceKm),
            inclinePercent: max(0.0, inclinePercent),
            steps: max(0, steps),
            calories: max(0, calories),
            notes: notes.trimmingCharacters(in: .whitespacesAndNewlines)
        )
        context.insert(entry)
        try? context.save()
    }

    func deleteCardio(_ entry: CardioEntry, context: ModelContext) {
        context.delete(entry)
        try? context.save()
    }

    func addSplitDay(dayName: String, workoutTitle: String, orderIndex: Int, context: ModelContext) {
        let d = dayName.trimmingCharacters(in: .whitespacesAndNewlines)
        let w = workoutTitle.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !d.isEmpty || !w.isEmpty else { return }
        let day = SplitDay(
            dayName: d.isEmpty ? "Day \(orderIndex + 1)" : d,
            workoutTitle: w.isEmpty ? "Session" : w,
            orderIndex: orderIndex
        )
        context.insert(day)
        try? context.save()
    }

    func addSplitExercise(to day: SplitDay, name: String, targetSets: Int, targetReps: String, context: ModelContext) {
        let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return }
        let reps = targetReps.trimmingCharacters(in: .whitespacesAndNewlines)
        let ex = SplitExercise(
            exerciseName: trimmed,
            targetSets: min(max(targetSets, 1), 20),
            targetReps: reps.isEmpty ? "8-12" : reps,
            orderIndex: day.exercises.count,
            splitDay: day
        )
        context.insert(ex)
        try? context.save()
    }

    func upsertTodaySteps(_ steps: Int, goal: Int, context: ModelContext) {
        let today = IronLogFormat.todayIso()
        let descriptor = FetchDescriptor<DailySteps>(predicate: #Predicate { $0.dateIso == today })
        if let existing = (try? context.fetch(descriptor))?.first {
            existing.steps = max(0, steps)
            existing.goalSteps = max(500, goal)
            existing.updatedAt = Int64(Date().timeIntervalSince1970 * 1000)
        } else {
            context.insert(DailySteps(dateIso: today, steps: max(0, steps), goalSteps: max(500, goal)))
        }
        try? context.save()
    }

    func startStepTracking(goal: Int, context: ModelContext) {
        stepTracker.startTracking { [weak self] hardwareSteps in
            self?.upsertTodaySteps(hardwareSteps, goal: goal, context: context)
        }
    }

    func stopStepTracking() {
        stepTracker.stopTracking()
    }

    func saveProfile(
        name: String,
        age: Int,
        heightCm: Double,
        weightKg: Double,
        gender: String = "Male",
        stepGoal: Int,
        context: ModelContext
    ) {
        let profile = fetchOrCreateProfile(context: context)
        profile.name = name.trimmingCharacters(in: .whitespacesAndNewlines)
        profile.age = min(max(age, 0), 130)
        profile.heightCm = max(0.0, heightCm)
        profile.weightKg = max(0.0, weightKg)
        profile.gender = gender.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "Male" : gender
        profile.dailyStepGoal = max(500, stepGoal)
        profile.updatedAt = Int64(Date().timeIntervalSince1970 * 1000)
        try? context.save()
    }

    func addFood(
        dateIso: String,
        mealCategory: String,
        foodType: String,
        foodName: String,
        quantity: Double,
        unitLabel: String,
        caloriesPerUnit: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        notes: String = "",
        context: ModelContext
    ) {
        let cleanName = foodName.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanName.isEmpty else { return }
        let qty = max(0.1, quantity)
        let totalKcal = max(0, Int((Double(max(0, caloriesPerUnit)) * qty).rounded()))
        let entry = FoodEntry(
            dateIso: dateIso,
            mealCategory: mealCategory,
            foodType: foodType,
            foodName: cleanName,
            quantity: qty,
            unitLabel: unitLabel.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? "serving" : unitLabel,
            caloriesPerUnit: max(0, caloriesPerUnit),
            totalCalories: totalKcal,
            proteinG: max(0.0, proteinG * qty),
            carbsG: max(0.0, carbsG * qty),
            fatG: max(0.0, fatG * qty),
            notes: notes.trimmingCharacters(in: .whitespacesAndNewlines)
        )
        context.insert(entry)
        try? context.save()
    }

    func deleteFood(_ entry: FoodEntry, context: ModelContext) {
        context.delete(entry)
        try? context.save()
    }

    func saveDietPlan(
        calories: Int,
        proteinG: Int,
        breakfast: String,
        lunch: String,
        snacks: String,
        dinner: String,
        notes: String,
        context: ModelContext
    ) {
        let profile = fetchOrCreateProfile(context: context)
        profile.dailyCalorieGoal = max(0, calories)
        profile.dailyProteinGoalG = max(0, proteinG)
        profile.breakfastPlan = breakfast.trimmingCharacters(in: .whitespacesAndNewlines)
        profile.lunchPlan = lunch.trimmingCharacters(in: .whitespacesAndNewlines)
        profile.snackPlan = snacks.trimmingCharacters(in: .whitespacesAndNewlines)
        profile.dinnerPlan = dinner.trimmingCharacters(in: .whitespacesAndNewlines)
        profile.dietNotes = notes.trimmingCharacters(in: .whitespacesAndNewlines)
        profile.updatedAt = Int64(Date().timeIntervalSince1970 * 1000)
        try? context.save()
    }

    func saveCustomLink(exerciseName: String, rawUrl: String, label: String, context: ModelContext) {
        let key = exerciseName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let trimmedUrl = rawUrl.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !key.isEmpty, !trimmedUrl.isEmpty else { return }
        let normalized = (trimmedUrl.hasPrefix("http://") || trimmedUrl.hasPrefix("https://"))
            ? trimmedUrl
            : "https://\(trimmedUrl)"
        let cleanLabel = label.trimmingCharacters(in: .whitespacesAndNewlines)
        let descriptor = FetchDescriptor<ExerciseLink>(predicate: #Predicate { $0.exerciseKey == key })
        if let existing = (try? context.fetch(descriptor))?.first {
            existing.customUrl = normalized
            existing.label = cleanLabel.isEmpty ? "My Saved Link" : cleanLabel
        } else {
            context.insert(ExerciseLink(exerciseKey: key, customUrl: normalized, label: cleanLabel.isEmpty ? "My Saved Link" : cleanLabel))
        }
        try? context.save()
    }

    func deleteCustomLink(exerciseName: String, context: ModelContext) {
        let key = exerciseName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let descriptor = FetchDescriptor<ExerciseLink>(predicate: #Predicate { $0.exerciseKey == key })
        if let existing = (try? context.fetch(descriptor))?.first {
            context.delete(existing)
            try? context.save()
        }
    }

    func updateReminder(_ config: ReminderConfig) async -> Bool {
        let ok = await ReminderService.requestPermissionAndSchedule(config)
        let saved = ok ? config : ReminderConfig(type: config.type, enabled: false, hour: config.hour, minute: config.minute)
        ReminderService.save(saved)
        switch saved.type {
        case .gym: gymReminder = saved
        case .walking: walkingReminder = saved
        }
        return ok
    }

    func saveSleepSchedule(bedHour: Int, bedMinute: Int, wakeHour: Int, wakeMinute: Int, goalMinutes: Int, context: ModelContext) {
        let profile = fetchOrCreateProfile(context: context)
        profile.targetBedtimeHour = min(max(bedHour, 0), 23)
        profile.targetBedtimeMinute = min(max(bedMinute, 0), 59)
        profile.targetWakeHour = min(max(wakeHour, 0), 23)
        profile.targetWakeMinute = min(max(wakeMinute, 0), 59)
        profile.sleepGoalMinutes = min(max(goalMinutes, 240), 720)
        profile.updatedAt = Int64(Date().timeIntervalSince1970 * 1000)
        try? context.save()
    }

    func saveSleepSession(
        dateIso: String,
        inBedAtMillis: Int64,
        sleepStartMillis: Int64,
        wakeTimeMillis: Int64,
        pickupCount: Int,
        awakeExtraMinutes: Int,
        postBedtimeSteps: Int,
        midNightSteps: Int,
        status: String,
        source: String,
        notes: String,
        existingId: String? = nil,
        context: ModelContext
    ) {
        let profile = fetchOrCreateProfile(context: context)
        let (sb, sw) = SleepEngine.scheduledWindowMillis(
            wakeDateIso: dateIso,
            bedHour: profile.targetBedtimeHour,
            bedMinute: profile.targetBedtimeMinute,
            wakeHour: profile.targetWakeHour,
            wakeMinute: profile.targetWakeMinute
        )
        let spanMin = max(0, Int((wakeTimeMillis - sleepStartMillis) / 60_000))
        var gaps: [(Int, Int)] = []
        if awakeExtraMinutes > 0 && spanMin > 30 {
            let count = max(1, pickupCount)
            let perGap = max(2, awakeExtraMinutes / count)
            for idx in 1...count {
                let offset = max(5, min(max(5, spanMin - perGap), (spanMin * idx) / (count + 1)))
                gaps.append((offset, perGap))
            }
        }
        let recent = (try? context.fetch(FetchDescriptor<SleepSession>())) ?? []
        let built = SleepEngine.buildSessionFromTimes(
            dateIso: dateIso,
            inBedAtMillis: inBedAtMillis,
            sleepStartMillis: sleepStartMillis,
            wakeTimeMillis: wakeTimeMillis,
            awakeGaps: gaps,
            pickupCount: pickupCount,
            postBedtimeSteps: postBedtimeSteps,
            midNightSteps: midNightSteps,
            sleepGoalMinutes: profile.sleepGoalMinutes,
            scheduledBedtimeMillis: sb,
            scheduledWakeMillis: sw,
            recentSessions: recent,
            detectionStatus: status,
            source: source,
            notes: notes,
            existingId: existingId
        )
        if let eid = existingId, let existing = recent.first(where: { $0.id == eid }) {
            existing.inBedAtMillis = built.inBedAtMillis
            existing.sleepStartMillis = built.sleepStartMillis
            existing.wakeTimeMillis = built.wakeTimeMillis
            existing.totalSleepMinutes = built.totalSleepMinutes
            existing.awakeMinutes = built.awakeMinutes
            existing.deepMinutes = built.deepMinutes
            existing.coreMinutes = built.coreMinutes
            existing.remMinutes = built.remMinutes
            existing.sleepScore = built.sleepScore
            existing.qualityPercent = built.qualityPercent
            existing.pickupCount = built.pickupCount
            existing.postBedtimeSteps = built.postBedtimeSteps
            existing.midNightSteps = built.midNightSteps
            existing.detectionStatus = built.detectionStatus
            existing.source = built.source
            existing.segmentsJson = built.segmentsJson
            existing.notes = built.notes
        } else {
            context.insert(built)
        }
        try? context.save()
    }

    func confirmSleepSession(_ session: SleepSession, context: ModelContext) {
        session.detectionStatus = "Confirmed"
        try? context.save()
    }

    func deleteSleepSession(_ session: SleepSession, context: ModelContext) {
        context.delete(session)
        try? context.save()
    }

    func logPostBedtimeStillAwake(stepDelta: Int = 0, reason: String = "Manual awake check", context: ModelContext) {
        let profile = fetchOrCreateProfile(context: context)
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let nightIso = SleepEngine.currentNightWakeDateIso(nowMillis: nowMs, bedHour: profile.targetBedtimeHour)
        let df = DateFormatter(); df.dateFormat = "hh:mm a"
        let t = df.string(from: Date())
        context.insert(SleepMovementEvent(
            nightDateIso: nightIso,
            timestampMillis: nowMs,
            eventType: stepDelta > 0 ? "POST_BEDTIME_STEPS" : "POST_BEDTIME_SCREEN",
            stepDelta: stepDelta,
            eventDescription: "Not asleep yet (\(reason)) at \(t)"
        ))
        try? context.save()
    }

    func refreshOvernightSleepCheck(context: ModelContext) async -> SleepSession? {
        let profile = fetchOrCreateProfile(context: context)
        let nowMs = Int64(Date().timeIntervalSince1970 * 1000)
        let nightIso = SleepEngine.currentNightWakeDateIso(nowMillis: nowMs, bedHour: profile.targetBedtimeHour)
        let (sb, sw) = SleepEngine.scheduledWindowMillis(
            wakeDateIso: nightIso,
            bedHour: profile.targetBedtimeHour,
            bedMinute: profile.targetBedtimeMinute,
            wakeHour: profile.targetWakeHour,
            wakeMinute: profile.targetWakeMinute
        )
        let winStart = Date(timeIntervalSince1970: TimeInterval(sb - 90 * 60_000) / 1000.0)
        let winEnd = Date(timeIntervalSince1970: TimeInterval(min(nowMs, sw + 180 * 60_000)) / 1000.0)
        let hwSignals = await stepTracker.fetchOvernightMotionSignals(from: winStart, to: winEnd)

        let existingEvents = ((try? context.fetch(FetchDescriptor<SleepMovementEvent>())) ?? []).filter { $0.nightDateIso == nightIso }
        let manualSignals = existingEvents.map {
            NightActivitySignal(timestampMillis: $0.timestampMillis, stepDelta: $0.stepDelta, screenActive: $0.eventType.contains("SCREEN"), unlocked: true, note: $0.eventDescription)
        }
        let allSignals = (hwSignals + manualSignals).sorted { $0.timestampMillis < $1.timestampMillis }

        let allSleep = (try? context.fetch(FetchDescriptor<SleepSession>())) ?? []
        if let existing = allSleep.first(where: { $0.dateIso == nightIso }),
           existing.detectionStatus == "Confirmed" || existing.source == "Manual" {
            return existing
        }
        guard nowMs >= sw - 60 * 60_000 else { return nil }

        let analyzed = SleepEngine.analyzeOvernightSignals(
            wakeDateIso: nightIso,
            scheduledBedtimeMillis: sb,
            scheduledWakeMillis: max(sb + 60 * 60_000, min(nowMs, sw + 90 * 60_000)),
            sleepGoalMinutes: profile.sleepGoalMinutes,
            signals: allSignals,
            recentSessions: allSleep
        )
        if let existing = allSleep.first(where: { $0.dateIso == nightIso }) {
            context.delete(existing)
        }
        context.insert(analyzed)
        try? context.save()
        return analyzed
    }

    func clearAllLocalData(keepDefaultSplit: Bool, context: ModelContext) {
        ((try? context.fetch(FetchDescriptor<WorkoutSession>())) ?? []).forEach { context.delete($0) }
        ((try? context.fetch(FetchDescriptor<CardioEntry>())) ?? []).forEach { context.delete($0) }
        ((try? context.fetch(FetchDescriptor<SplitDay>())) ?? []).forEach { context.delete($0) }
        ((try? context.fetch(FetchDescriptor<UserProfile>())) ?? []).forEach { context.delete($0) }
        ((try? context.fetch(FetchDescriptor<DailySteps>())) ?? []).forEach { context.delete($0) }
        ((try? context.fetch(FetchDescriptor<ExerciseLink>())) ?? []).forEach { context.delete($0) }
        ((try? context.fetch(FetchDescriptor<FoodEntry>())) ?? []).forEach { context.delete($0) }
        ((try? context.fetch(FetchDescriptor<SleepSession>())) ?? []).forEach { context.delete($0) }
        ((try? context.fetch(FetchDescriptor<SleepMovementEvent>())) ?? []).forEach { context.delete($0) }
        try? context.save()

        if keepDefaultSplit {
            DefaultPlanSeeder.seedIfEmpty(context: context)
        }
        ReminderService.cancelAll()
        gymReminder = ReminderService.load(type: .gym)
        walkingReminder = ReminderService.load(type: .walking)
        selectedDateIso = IronLogFormat.todayIso()
    }

    private func fetchOrCreateProfile(context: ModelContext) -> UserProfile {
        let descriptor = FetchDescriptor<UserProfile>(predicate: #Predicate { $0.id == 1 })
        if let existing = (try? context.fetch(descriptor))?.first {
            return existing
        }
        let created = UserProfile(id: 1)
        context.insert(created)
        return created
    }
}
