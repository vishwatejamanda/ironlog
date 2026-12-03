import Foundation

struct ExerciseBurnItem: Identifiable, Sendable {
    let id = UUID()
    let exerciseName: String
    let activeSetsCount: Int
    let calories: Int
}

struct WorkoutSessionBurn: Identifiable, Sendable {
    let id: String
    let workoutLabel: String
    let totalCalories: Int
    let exercises: [ExerciseBurnItem]
}

struct CardioBurnItem: Identifiable, Sendable {
    let id: String
    let activityType: String
    let durationMinutes: Int
    let distanceKm: Double
    let steps: Int
    let calories: Int
}

struct DailyCalorieSummary: Sendable {
    let dateIso: String
    let bodyWeightKg: Double
    let restingBmrCalories: Int
    let workoutBurns: [WorkoutSessionBurn]
    let totalWorkoutBurn: Int
    let cardioBurns: [CardioBurnItem]
    let totalCardioBurn: Int
    let totalDailySteps: Int
    let unloggedSteps: Int
    let extraStepsBurn: Int
    let totalActivityBurn: Int
    let totalEnergyOut: Int
    let totalFoodIntake: Int
    let intakeByCategory: [String: Int]
    let calorieDeficit: Int // Positive = Deficit, Negative = Surplus
}

enum CalorieCalculator {
    static func resolveBodyWeight(_ profile: UserProfile?) -> Double {
        if let w = profile?.weightKg, (25.0...300.0).contains(w) {
            return w
        }
        return 70.0
    }

    static func calculateBmr(_ profile: UserProfile?) -> Int {
        let weight = resolveBodyWeight(profile)
        let height = profile?.heightCm ?? 0.0
        let age = profile?.age ?? 0
        if height > 80.0 && (10...110).contains(age) {
            let base = (10.0 * weight) + (6.25 * height) - (5.0 * Double(age))
            let genderOffset: Double = switch profile?.gender.lowercased() {
            case "female": -161.0
            case "other", "neutral": -78.0
            default: 5.0
            }
            return max(Int((base + genderOffset).rounded()), 1000)
        } else {
            return max(Int((weight * 22.5).rounded()), 1100)
        }
    }

    static func calculateExerciseCalories(
        exerciseName: String,
        sets: [SetEntry],
        bodyWeightKg: Double
    ) -> Int {
        let activeSets = sets.filter { $0.reps > 0 || $0.weightKg > 0.0 }
        guard !activeSets.isEmpty else { return 0 }

        let lower = exerciseName.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let (met, minPerSet): (Double, Double) = {
            let heavy = ["burpee", "kettlebell", "thruster", "clean", "snatch",
                         "squat", "deadlift", "lunge", "sled", "farmer", "battle rope"]
            if heavy.contains(where: { lower.contains($0) }) { return (6.2, 2.0) }

            let compound = ["bench", "press", "row", "pull-up", "pull up", "chin",
                            "dip", "pulldown", "leg press", "hip thrust", "romanian", "rdl",
                            "push-up", "push up"]
            if compound.contains(where: { lower.contains($0) }) { return (5.2, 1.8) }

            let core = ["plank", "crunch", "ab ", "abs", "hanging leg",
                        "russian twist", "mountain climber", "core"]
            if core.contains(where: { lower.contains($0) }) { return (4.2, 1.3) }

            return (3.8, 1.5)
        }()

        let durationMin = Double(activeSets.count) * minPerSet
        let baseKcal = ((met * 3.5 * bodyWeightKg) / 200.0) * durationMin

        let tonnage = activeSets.reduce(0.0) { $0 + $1.weightKg * Double($1.reps) }
        let totalReps = activeSets.reduce(0) { $0 + $1.reps }
        let workBonus = min((tonnage * 0.004) + (Double(totalReps) * 0.12), baseKcal * 0.65)

        return max(Int((baseKcal + workBonus).rounded()), activeSets.count * 4)
    }

    static func estimateCardioCalories(
        activityType: String,
        durationMinutes: Int,
        distanceKm: Double,
        inclinePercent: Double,
        steps: Int,
        bodyWeightKg: Double
    ) -> Int {
        let lower = activityType.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        let isRun = lower.contains("run") || lower.contains("jog") || lower.contains("sprint")
        let isCycling = lower.contains("cycl") || lower.contains("bike")
        let isHiitOrJump = lower.contains("hiit") || lower.contains("skip") || lower.contains("jump")
        let isSwim = lower.contains("swim")

        let speedKmh = (durationMinutes > 0 && distanceKm > 0.0)
            ? distanceKm / (Double(durationMinutes) / 60.0)
            : 0.0

        let rawMet: Double = {
            if isHiitOrJump { return 10.5 }
            if isRun {
                let base: Double = speedKmh >= 12.0 ? 11.8 : speedKmh >= 10.0 ? 10.2 : speedKmh >= 8.0 ? 8.8 : 8.0
                return base + (inclinePercent * 0.25)
            }
            if isCycling {
                return speedKmh >= 22.0 ? 9.0 : speedKmh >= 16.0 ? 7.2 : 5.8
            }
            if isSwim { return 7.2 }
            let baseWalk: Double = speedKmh >= 6.0 ? 4.8 : speedKmh >= 4.8 ? 4.0 : 3.5
            return baseWalk + (inclinePercent * 0.35)
        }()
        let met = min(max(rawMet, 2.5), 16.0)

        let durationBurn = durationMinutes > 0
            ? ((met * 3.5 * bodyWeightKg) / 200.0) * Double(durationMinutes)
            : 0.0

        let distanceBurn: Double = {
            guard distanceKm > 0.0 else { return 0.0 }
            let factor = isRun ? 1.03 : (isCycling ? 0.42 : 0.72)
            return distanceKm * bodyWeightKg * factor
        }()

        let stepBurn = steps > 0 ? Double(steps) * 0.04 * (bodyWeightKg / 70.0) : 0.0

        return max(Int(max(durationBurn, distanceBurn, stepBurn).rounded()), 0)
    }

    static func calculateCardioCalories(entry: CardioEntry, bodyWeightKg: Double) -> Int {
        if entry.calories > 0 { return entry.calories }
        return estimateCardioCalories(
            activityType: entry.activityType,
            durationMinutes: entry.durationMinutes,
            distanceKm: entry.distanceKm,
            inclinePercent: entry.inclinePercent,
            steps: entry.steps,
            bodyWeightKg: bodyWeightKg
        )
    }

    static func calculateStepsCalories(steps: Int, bodyWeightKg: Double) -> Int {
        guard steps > 0 else { return 0 }
        return max(Int((Double(steps) * 0.04 * (bodyWeightKg / 70.0)).rounded()), 1)
    }

    static func buildDailySummary(
        dateIso: String,
        profile: UserProfile?,
        sessionsForDate: [WorkoutSession],
        cardioForDate: [CardioEntry],
        dailySteps: Int,
        foodForDate: [FoodEntry]
    ) -> DailyCalorieSummary {
        let weight = resolveBodyWeight(profile)
        let bmr = calculateBmr(profile)

        let workoutBurns = sessionsForDate.sorted { $0.createdAt < $1.createdAt }.map { session in
            let exBurns = session.exercises.sorted { $0.orderIndex < $1.orderIndex }.map { ex in
                let activeCount = ex.sets.filter { $0.reps > 0 || $0.weightKg > 0.0 }.count
                return ExerciseBurnItem(
                    exerciseName: ex.exerciseName,
                    activeSetsCount: activeCount,
                    calories: calculateExerciseCalories(exerciseName: ex.exerciseName, sets: ex.sets, bodyWeightKg: weight)
                )
            }
            return WorkoutSessionBurn(
                id: session.id,
                workoutLabel: session.workoutLabel,
                totalCalories: exBurns.reduce(0) { $0 + $1.calories },
                exercises: exBurns
            )
        }
        let totalWorkoutBurn = workoutBurns.reduce(0) { $0 + $1.totalCalories }

        let cardioBurns = cardioForDate.sorted { $0.createdAt < $1.createdAt }.map { c in
            CardioBurnItem(
                id: c.id,
                activityType: c.activityType,
                durationMinutes: c.durationMinutes,
                distanceKm: c.distanceKm,
                steps: c.steps,
                calories: calculateCardioCalories(entry: c, bodyWeightKg: weight)
            )
        }
        let totalCardioBurn = cardioBurns.reduce(0) { $0 + $1.calories }

        let loggedCardioSteps = cardioForDate.reduce(0) { $0 + $1.steps }
        let unloggedSteps = max(dailySteps - loggedCardioSteps, 0)
        let extraStepsBurn = calculateStepsCalories(steps: unloggedSteps, bodyWeightKg: weight)

        let totalActivityBurn = totalWorkoutBurn + totalCardioBurn + extraStepsBurn
        let totalEnergyOut = bmr + totalActivityBurn

        let totalFoodIntake = foodForDate.reduce(0) { $0 + $1.totalCalories }
        var intakeByCat: [String: Int] = [:]
        for f in foodForDate {
            intakeByCat[f.mealCategory, default: 0] += f.totalCalories
        }

        return DailyCalorieSummary(
            dateIso: dateIso,
            bodyWeightKg: weight,
            restingBmrCalories: bmr,
            workoutBurns: workoutBurns,
            totalWorkoutBurn: totalWorkoutBurn,
            cardioBurns: cardioBurns,
            totalCardioBurn: totalCardioBurn,
            totalDailySteps: dailySteps,
            unloggedSteps: unloggedSteps,
            extraStepsBurn: extraStepsBurn,
            totalActivityBurn: totalActivityBurn,
            totalEnergyOut: totalEnergyOut,
            totalFoodIntake: totalFoodIntake,
            intakeByCategory: intakeByCat,
            calorieDeficit: totalEnergyOut - totalFoodIntake
        )
    }

    struct DayTimelineLine: Identifiable, Sendable {
        let id = UUID()
        let phase: String
        let text: String
    }

    static func buildDayStory(
        summary: DailyCalorieSummary,
        sessionsForDate: [WorkoutSession],
        cardioForDate: [CardioEntry],
        foodForDate: [FoodEntry],
        dailySteps: Int,
        sleepForDate: SleepSession? = nil
    ) -> [DayTimelineLine] {
        let hasAnything = !sessionsForDate.isEmpty || !cardioForDate.isEmpty || !foodForDate.isEmpty || dailySteps > 0 || sleepForDate != nil
        guard hasAnything else {
            return [DayTimelineLine(phase: "Summary", text: "Nothing was logged on this date.")]
        }

        var lines: [DayTimelineLine] = []
        let timeFmt = DateFormatter()
        timeFmt.dateFormat = "hh:mm a"

        func hourOf(_ tsMs: Int64) -> Int {
            let d = Date(timeIntervalSince1970: TimeInterval(tsMs) / 1000.0)
            return Calendar.current.component(.hour, from: d)
        }

        func timeLabel(_ tsMs: Int64) -> String {
            let d = Date(timeIntervalSince1970: TimeInterval(tsMs) / 1000.0)
            return timeFmt.string(from: d)
        }

        if let sl = sleepForDate {
            if sl.totalSleepMinutes == 0 {
                lines.append(DayTimelineLine(phase: "Sleep", text: "No continuous sleep recorded overnight (\(sl.postBedtimeSteps) steps detected)."))
            } else {
                let wakeStr = timeLabel(sl.wakeTimeMillis)
                let delayPart = sl.postBedtimeSteps > 0 ? " (\(sl.postBedtimeSteps) post-bedtime steps)" : ""
                lines.append(DayTimelineLine(phase: "Sleep", text: "Slept \(SleepEngine.formatDuration(sl.totalSleepMinutes)) (Score \(sl.sleepScore), \(sl.qualityPercent)% quality), waking up at \(wakeStr)\(delayPart)."))
            }
        }

        func describeFoods(_ category: String) -> String? {
            let items = foodForDate.filter { $0.mealCategory.caseInsensitiveCompare(category) == .orderedSame }
            guard !items.isEmpty else { return nil }
            let total = items.reduce(0) { $0 + $1.totalCalories }
            let names = items.map { f in
                let qPrefix = f.quantity != 1.0 ? "\(IronLogFormat.num(f.quantity))× " : ""
                return "\(qPrefix)\(f.foodName)"
            }.joined(separator: ", ")
            return "\(names) (\(total) kcal)"
        }

        struct ActivityEvent {
            let createdAt: Int64
            let hour: Int
            let description: String
        }

        var activities: [ActivityEvent] = []
        for c in cardioForDate {
            let kcal = calculateCardioCalories(entry: c, bodyWeightKg: summary.bodyWeightKg)
            let distPart = c.distanceKm > 0 ? " covering \(IronLogFormat.num(c.distanceKm)) km" : ""
            let t = timeLabel(c.createdAt)
            let atTime = t.isEmpty ? "" : " at \(t)"
            activities.append(ActivityEvent(
                createdAt: c.createdAt,
                hour: hourOf(c.createdAt),
                description: "Did \(c.activityType) for \(c.durationMinutes) min\(distPart)\(atTime) and burned \(kcal) kcal."
            ))
        }
        for s in sessionsForDate {
            let sessKcal = s.exercises.reduce(0) {
                $0 + calculateExerciseCalories(exerciseName: $1.exerciseName, sets: $1.sets, bodyWeightKg: summary.bodyWeightKg)
            }
            let exNames = s.exercises.sorted { $0.orderIndex < $1.orderIndex }.prefix(4).map(\.exerciseName).joined(separator: ", ")
            let exText = exNames.isEmpty ? "" : " (\(exNames))"
            let t = timeLabel(s.createdAt)
            let atTime = t.isEmpty ? "" : " at \(t)"
            activities.append(ActivityEvent(
                createdAt: s.createdAt,
                hour: hourOf(s.createdAt),
                description: "Finished \(s.workoutLabel)\(exText)\(atTime) and burned \(sessKcal) kcal."
            ))
        }
        let sorted = activities.sorted { $0.createdAt < $1.createdAt }

        if let b = describeFoods("Breakfast") { lines.append(DayTimelineLine(phase: "Morning", text: "For breakfast, had \(b).")) }
        for a in sorted where a.hour < 12 { lines.append(DayTimelineLine(phase: "Morning", text: a.description)) }

        if let l = describeFoods("Lunch") { lines.append(DayTimelineLine(phase: "Afternoon", text: "For lunch, ate \(l).")) }
        for a in sorted where (12...16).contains(a.hour) { lines.append(DayTimelineLine(phase: "Afternoon", text: a.description)) }

        if let sn = describeFoods("Snack") { lines.append(DayTimelineLine(phase: "Evening", text: "Had snacks: \(sn).")) }
        for a in sorted where a.hour >= 17 { lines.append(DayTimelineLine(phase: "Evening", text: a.description)) }

        if let dn = describeFoods("Dinner") { lines.append(DayTimelineLine(phase: "Night", text: "For dinner, had \(dn).")) }
        if let ex = describeFoods("Extra") { lines.append(DayTimelineLine(phase: "Extra", text: "Also had extras: \(ex).")) }

        let balanceWord = summary.calorieDeficit >= 0 ? "calorie deficit" : "calorie surplus"
        let stepsPart = dailySteps > 0 ? "walked \(dailySteps) steps, " : ""
        lines.append(DayTimelineLine(
            phase: "End of Day",
            text: "You \(stepsPart)burned \(summary.totalActivityBurn) activity kcal, ate \(summary.totalFoodIntake) kcal, and finished with a \(abs(summary.calorieDeficit)) kcal \(balanceWord)."
        ))

        return lines
    }
}

enum SleepStageType: String, Codable, Sendable {
    case deep = "DEEP"
    case core = "CORE"
    case rem = "REM"
    case awake = "AWAKE"

    var label: String {
        switch self {
        case .deep: return "Deep"
        case .core: return "Core"
        case .rem: return "REM"
        case .awake: return "Awake"
        }
    }
}

struct SleepSegment: Codable, Identifiable, Sendable {
    var id: String { "\(type.rawValue)_\(startOffsetMin)_\(durationMin)" }
    let type: SleepStageType
    let startOffsetMin: Int
    let durationMin: Int
}

struct NightActivitySignal: Sendable {
    let timestampMillis: Int64
    let stepDelta: Int
    let screenActive: Bool
    let unlocked: Bool
    let note: String
}

enum OvernightState: Sendable {
    case beforeBedtime
    case notAsleepYetSteps
    case notAsleepYetScreen
    case asleepEstimated
}

struct LiveBedtimeEvaluation: Sendable {
    let state: OvernightState
    let headline: String
    let detail: String
    let postBedtimeSteps: Int
}

struct SleepSummaryInsight: Sendable {
    let title: String
    let message: String
    let durationTag: String
    let qualityTag: String
}

enum SleepEngine {
    static let minMs: Int64 = 60_000
    static let sleepLatencyMin: Int = 15

    static func scheduledWindowMillis(
        wakeDateIso: String,
        bedHour: Int,
        bedMinute: Int,
        wakeHour: Int,
        wakeMinute: Int
    ) -> (Int64, Int64) {
        let cal = Calendar.current
        let wakeDate = IronLogFormat.isoFormatter.date(from: wakeDateIso) ?? Date()
        let bH = min(max(bedHour, 0), 23)
        let bM = min(max(bedMinute, 0), 59)
        let wH = min(max(wakeHour, 0), 23)
        let wM = min(max(wakeMinute, 0), 59)

        var wakeComps = cal.dateComponents([.year, .month, .day], from: wakeDate)
        wakeComps.hour = wH
        wakeComps.minute = wM
        let wakeDt = cal.date(from: wakeComps) ?? wakeDate

        let bedBaseDate: Date
        if bH > wH || (bH == wH && bM >= wM) {
            bedBaseDate = cal.date(byAdding: .day, value: -1, to: wakeDate) ?? wakeDate
        } else {
            bedBaseDate = wakeDate
        }
        var bedComps = cal.dateComponents([.year, .month, .day], from: bedBaseDate)
        bedComps.hour = bH
        bedComps.minute = bM
        let bedDt = cal.date(from: bedComps) ?? bedBaseDate

        return (Int64(bedDt.timeIntervalSince1970 * 1000), Int64(wakeDt.timeIntervalSince1970 * 1000))
    }

    static func currentNightWakeDateIso(nowMillis: Int64 = Int64(Date().timeIntervalSince1970 * 1000), bedHour: Int = 23) -> String {
        let now = Date(timeIntervalSince1970: TimeInterval(nowMillis) / 1000.0)
        let hour = Calendar.current.component(.hour, from: now)
        let cutoff = max(bedHour - 3, 16)
        if hour >= cutoff {
            let tomorrow = Calendar.current.date(byAdding: .day, value: 1, to: now) ?? now
            return IronLogFormat.isoFormatter.string(from: tomorrow)
        }
        return IronLogFormat.isoFormatter.string(from: now)
    }

    static func evaluateLiveBedtimeStatus(
        nowMillis: Int64,
        scheduledBedtimeMillis: Int64,
        signals: [NightActivitySignal]
    ) -> LiveBedtimeEvaluation {
        let fmt = DateFormatter()
        fmt.dateFormat = "hh:mm a"
        func f(_ ms: Int64) -> String { fmt.string(from: Date(timeIntervalSince1970: TimeInterval(ms) / 1000.0)) }

        if nowMillis < scheduledBedtimeMillis {
            return LiveBedtimeEvaluation(
                state: .beforeBedtime,
                headline: "Before Bedtime (\(f(scheduledBedtimeMillis)))",
                detail: "Overnight step & motion check starts at your target bedtime.",
                postBedtimeSteps: 0
            )
        }

        let post = signals.filter { $0.timestampMillis >= scheduledBedtimeMillis && $0.timestampMillis <= nowMillis }.sorted { $0.timestampMillis < $1.timestampMillis }
        let postSteps = post.reduce(0) { $0 + max(0, $1.stepDelta) }
        if let stepEv = post.last(where: { $0.stepDelta >= 5 }), (nowMillis - stepEv.timestampMillis) <= 25 * minMs {
            return LiveBedtimeEvaluation(
                state: .notAsleepYetSteps,
                headline: "Not Asleep Yet — Steps Detected",
                detail: "\(postSteps) steps detected after bedtime (last at \(f(stepEv.timestampMillis))). Sleep onset waits until you settle.",
                postBedtimeSteps: postSteps
            )
        }
        if let scrEv = post.last(where: { $0.screenActive || $0.unlocked }), (nowMillis - scrEv.timestampMillis) <= 18 * minMs {
            return LiveBedtimeEvaluation(
                state: .notAsleepYetScreen,
                headline: "Not Asleep Yet — Motion/Phone Active",
                detail: "Movement or phone activity detected at \(f(scrEv.timestampMillis)) after bedtime.",
                postBedtimeSteps: postSteps
            )
        }
        let lastAny = post.last(where: { $0.stepDelta >= 5 || $0.screenActive || $0.unlocked })
        let settled = (lastAny?.timestampMillis ?? scheduledBedtimeMillis) + Int64(sleepLatencyMin) * minMs
        return LiveBedtimeEvaluation(
            state: .asleepEstimated,
            headline: "Settled Since \(f(min(settled, nowMillis)))",
            detail: lastAny != nil ? "\(postSteps) post-bedtime steps before settling." : "Quiet overnight stillness since bedtime.",
            postBedtimeSteps: postSteps
        )
    }

    static func analyzeOvernightSignals(
        wakeDateIso: String,
        scheduledBedtimeMillis: Int64,
        scheduledWakeMillis: Int64,
        sleepGoalMinutes: Int,
        signals: [NightActivitySignal],
        recentSessions: [SleepSession] = []
    ) -> SleepSession {
        let windowStart = scheduledBedtimeMillis - 90 * minMs
        let windowEnd = scheduledWakeMillis + 240 * minMs
        let active = signals.filter { $0.timestampMillis >= windowStart && $0.timestampMillis <= windowEnd && ($0.stepDelta >= 5 || $0.screenActive || $0.unlocked) }.sorted { $0.timestampMillis < $1.timestampMillis }

        if active.isEmpty {
            let sleepStart = scheduledBedtimeMillis + Int64(sleepLatencyMin) * minMs
            let wake = max(scheduledWakeMillis, sleepStart + 60 * minMs)
            return buildSessionFromTimes(
                dateIso: wakeDateIso,
                inBedAtMillis: scheduledBedtimeMillis,
                sleepStartMillis: sleepStart,
                wakeTimeMillis: wake,
                awakeGaps: [],
                pickupCount: 0,
                postBedtimeSteps: 0,
                midNightSteps: 0,
                sleepGoalMinutes: sleepGoalMinutes,
                scheduledBedtimeMillis: scheduledBedtimeMillis,
                scheduledWakeMillis: scheduledWakeMillis,
                recentSessions: recentSessions,
                detectionStatus: "Auto-Estimated (Quiet iPhone)",
                source: "PhoneSensors",
                notes: "iPhone stayed completely still overnight. Confirm or adjust if needed."
            )
        }

        let early = active.filter { $0.timestampMillis < scheduledBedtimeMillis }
        let inBedAt = early.last.map { $0.timestampMillis + 2 * minMs } ?? scheduledBedtimeMillis
        let candidates = active.filter { $0.timestampMillis >= scheduledBedtimeMillis - 60 * minMs }
        let preLimit = scheduledBedtimeMillis + 240 * minMs

        var sleepStart: Int64?
        var postSteps = 0
        var delayedBySteps = false
        var delayedByScreen = false

        if let first = candidates.first, first.timestampMillis - scheduledBedtimeMillis >= 60 * minMs {
            sleepStart = scheduledBedtimeMillis + Int64(sleepLatencyMin) * minMs
        } else {
            var cursor = scheduledBedtimeMillis
            for ev in candidates {
                if ev.timestampMillis > preLimit { break }
                if ev.timestampMillis - cursor >= 45 * minMs && cursor > scheduledBedtimeMillis {
                    sleepStart = cursor + Int64(sleepLatencyMin) * minMs
                    break
                }
                if ev.timestampMillis >= scheduledBedtimeMillis {
                    if ev.stepDelta >= 5 { postSteps += ev.stepDelta; delayedBySteps = true }
                    if ev.screenActive || ev.unlocked { delayedByScreen = true }
                }
                cursor = ev.timestampMillis
            }
            if sleepStart == nil {
                let pre = candidates.filter { $0.timestampMillis <= preLimit }
                if let lastPre = pre.last {
                    let nextAfter = candidates.first(where: { $0.timestampMillis > preLimit })?.timestampMillis ?? scheduledWakeMillis
                    if nextAfter - lastPre.timestampMillis >= 60 * minMs {
                        sleepStart = lastPre.timestampMillis + Int64(sleepLatencyMin) * minMs
                    }
                }
            }
        }

        guard let onset = sleepStart, onset < scheduledWakeMillis - 30 * minMs else {
            let allSteps = active.filter { $0.timestampMillis >= scheduledBedtimeMillis }.reduce(0) { $0 + $1.stepDelta }
            return SleepSession(
                dateIso: wakeDateIso,
                inBedAtMillis: inBedAt,
                sleepStartMillis: scheduledBedtimeMillis,
                wakeTimeMillis: scheduledBedtimeMillis,
                totalSleepMinutes: 0,
                awakeMinutes: Int(max(0, (scheduledWakeMillis - scheduledBedtimeMillis) / minMs)),
                deepMinutes: 0, coreMinutes: 0, remMinutes: 0,
                sleepScore: 0, qualityPercent: 0,
                pickupCount: active.filter { $0.screenActive || $0.unlocked }.count,
                postBedtimeSteps: allSteps,
                midNightSteps: 0,
                detectionStatus: "All-Nighter (Active Overnight)",
                source: "PhoneSensors",
                segmentsJson: "[]",
                notes: "Continuous steps or motion detected overnight (\(allSteps) steps)."
            )
        }

        let postOnset = candidates.filter { $0.timestampMillis > onset }
        let morningThreshold = max(onset + 120 * minMs, min(scheduledWakeMillis - 90 * minMs, onset + 210 * minMs))
        var wakeTime = scheduledWakeMillis
        var midEvents: [NightActivitySignal] = []

        for (idx, ev) in postOnset.enumerated() {
            if ev.timestampMillis >= morningThreshold {
                let nextEv = idx + 1 < postOnset.count ? postOnset[idx + 1] : nil
                let quietUntilNext = (nextEv?.timestampMillis ?? (ev.timestampMillis + 30 * minMs)) - ev.timestampMillis
                let isSnooze = ev.stepDelta < 10 && nextEv != nil && quietUntilNext >= 20 * minMs && ev.timestampMillis < scheduledWakeMillis - 5 * minMs
                if isSnooze {
                    midEvents.append(ev)
                    continue
                }
                if ev.stepDelta >= 10 || ev.unlocked || ev.screenActive {
                    wakeTime = ev.timestampMillis
                    break
                }
            } else {
                midEvents.append(ev)
            }
        }
        if wakeTime <= onset + 60 * minMs {
            wakeTime = max(scheduledWakeMillis, onset + 60 * minMs)
        }

        var gaps: [(Int, Int)] = []
        var midSteps = 0
        var pickups = 0
        if let firstMid = midEvents.first {
            var cStart = firstMid.timestampMillis
            var cEnd = cStart
            var cSteps = firstMid.stepDelta
            var cPick = (firstMid.screenActive || firstMid.unlocked) ? 1 : 0
            for ev in midEvents.dropFirst() {
                if ev.timestampMillis - cEnd <= 15 * minMs {
                    cEnd = ev.timestampMillis
                    cSteps += ev.stepDelta
                    if ev.screenActive || ev.unlocked { cPick += 1 }
                } else {
                    let dur = min(180, max(3, Int((cEnd - cStart) / minMs) + (cSteps >= 20 ? 6 : 4)))
                    let off = max(1, Int((cStart - onset) / minMs))
                    gaps.append((off, dur))
                    midSteps += cSteps
                    pickups += max(1, cPick)
                    cStart = ev.timestampMillis; cEnd = ev.timestampMillis; cSteps = ev.stepDelta
                    cPick = (ev.screenActive || ev.unlocked) ? 1 : 0
                }
            }
            let dur = min(180, max(3, Int((cEnd - cStart) / minMs) + (cSteps >= 20 ? 6 : 4)))
            let off = max(1, Int((cStart - onset) / minMs))
            gaps.append((off, dur))
            midSteps += cSteps
            pickups += max(1, cPick)
        }

        let status = (delayedBySteps && postSteps >= 5) ? "Delayed by Steps" :
            (delayedByScreen ? "Delayed by Motion" : (midSteps > 0 || pickups > 0 ? "Auto-Detected (With Pickups)" : "Auto-Detected"))

        var notes: [String] = []
        if postSteps > 0 { notes.append("\(postSteps) steps after bedtime pushed onset") }
        if midSteps > 0 { notes.append("\(midSteps) mid-night steps (\(pickups) wakeups)") }

        return buildSessionFromTimes(
            dateIso: wakeDateIso,
            inBedAtMillis: inBedAt,
            sleepStartMillis: onset,
            wakeTimeMillis: wakeTime,
            awakeGaps: gaps,
            pickupCount: pickups,
            postBedtimeSteps: postSteps,
            midNightSteps: midSteps,
            sleepGoalMinutes: sleepGoalMinutes,
            scheduledBedtimeMillis: scheduledBedtimeMillis,
            scheduledWakeMillis: scheduledWakeMillis,
            recentSessions: recentSessions,
            detectionStatus: status,
            source: "PhoneSensors",
            notes: notes.joined(separator: " • ")
        )
    }

    static func buildSessionFromTimes(
        dateIso: String,
        inBedAtMillis: Int64,
        sleepStartMillis: Int64,
        wakeTimeMillis: Int64,
        awakeGaps: [(Int, Int)] = [],
        pickupCount: Int = 0,
        postBedtimeSteps: Int = 0,
        midNightSteps: Int = 0,
        sleepGoalMinutes: Int = 480,
        scheduledBedtimeMillis: Int64? = nil,
        scheduledWakeMillis: Int64? = nil,
        recentSessions: [SleepSession] = [],
        detectionStatus: String = "Manual",
        source: String = "Manual",
        notes: String = "",
        existingId: String? = nil
    ) -> SleepSession {
        let safeInBed = min(inBedAtMillis, sleepStartMillis)
        let spanMin = max(0, Int((wakeTimeMillis - sleepStartMillis) / minMs))
        let latencyMin = max(0, Int((sleepStartMillis - safeInBed) / minMs))
        let cleaned = awakeGaps.filter { $0.0 > 0 && $0.0 < spanMin && $0.1 > 0 }.sorted { $0.0 < $1.0 }
        let midAwake = min(spanMin, cleaned.reduce(0) { $0 + $1.1 })
        let totalSleep = max(0, spanMin - midAwake)
        let totalAwake = latencyMin + midAwake

        let segs = buildTimelineSegments(spanMinutes: spanMin, awakeGaps: cleaned)
        let deep = segs.filter { $0.type == .deep }.reduce(0) { $0 + $1.durationMin }
        let core = segs.filter { $0.type == .core }.reduce(0) { $0 + $1.durationMin }
        let rem = segs.filter { $0.type == .rem }.reduce(0) { $0 + $1.durationMin }

        let inBedTotal = max(1, Int((wakeTimeMillis - safeInBed) / minMs))
        let eff = min(100.0, max(0.0, (Double(totalSleep) / Double(inBedTotal)) * 100.0))
        let pickPen = min(20.0, Double(pickupCount) * 3.5)
        let stepPen = min(10.0, Double(midNightSteps) / 25.0)
        let quality = min(100, max(0, Int((eff - pickPen - stepPen).rounded())))

        let goal = min(660, max(300, sleepGoalMinutes))
        let durRatio: Double = totalSleep <= goal
            ? min(1.0, max(0.0, Double(totalSleep) / Double(goal)))
            : max(0.75, 1.0 - Double(totalSleep - goal) / 360.0)
        let durPts = durRatio * 45.0

        var consPts = 20.0
        if let sb = scheduledBedtimeMillis, let sw = scheduledWakeMillis {
            let bDiff = Double(abs(sleepStartMillis - sb)) / Double(minMs)
            let wDiff = Double(abs(wakeTimeMillis - sw)) / Double(minMs)
            let avgD = (bDiff + wDiff) / 2.0
            let pen = min(1.0, max(0.0, (avgD - 15.0) / 120.0))
            consPts = 25.0 * (1.0 - pen)
        } else if !recentSessions.isEmpty {
            consPts = 22.0
        }
        let restPts = (Double(quality) / 100.0) * 30.0
        let score = totalSleep < 30 ? 0 : min(100, max(0, Int((durPts + consPts + restPts).rounded())))

        return SleepSession(
            id: existingId ?? UUID().uuidString,
            dateIso: dateIso,
            inBedAtMillis: safeInBed,
            sleepStartMillis: sleepStartMillis,
            wakeTimeMillis: wakeTimeMillis,
            totalSleepMinutes: totalSleep,
            awakeMinutes: totalAwake,
            deepMinutes: deep,
            coreMinutes: core,
            remMinutes: rem,
            sleepScore: score,
            qualityPercent: quality,
            pickupCount: pickupCount,
            postBedtimeSteps: postBedtimeSteps,
            midNightSteps: midNightSteps,
            detectionStatus: detectionStatus,
            source: source,
            segmentsJson: encodeSegments(segs),
            notes: notes
        )
    }

    static func buildTimelineSegments(spanMinutes: Int, awakeGaps: [(Int, Int)]) -> [SleepSegment] {
        guard spanMinutes > 0 else { return [] }
        var result: [SleepSegment] = []
        var cursor = 0

        func addRun(_ start: Int, _ len: Int) {
            var pos = start
            var remLen = len
            while remLen > 0 {
                let prog = Double(pos) / Double(max(1, spanMinutes))
                let cyc = min(remLen, 90)
                if cyc < 18 {
                    result.append(SleepSegment(type: .core, startOffsetMin: pos, durationMin: cyc))
                    pos += cyc; remLen -= cyc; continue
                }
                let deepShare = prog < 0.35 ? 0.30 : (prog < 0.65 ? 0.16 : 0.08)
                let remShare = prog < 0.30 ? 0.14 : (prog < 0.65 ? 0.24 : 0.32)
                let dMin = max(4, Int((Double(cyc) * deepShare).rounded()))
                let rMin = max(4, Int((Double(cyc) * remShare).rounded()))
                let cLead = max(4, Int((Double(cyc - dMin - rMin) * 0.6).rounded()))
                let cTail = max(0, cyc - dMin - rMin - cLead)
                result.append(SleepSegment(type: .core, startOffsetMin: pos, durationMin: cLead)); pos += cLead
                result.append(SleepSegment(type: .deep, startOffsetMin: pos, durationMin: dMin)); pos += dMin
                if cTail > 0 { result.append(SleepSegment(type: .core, startOffsetMin: pos, durationMin: cTail)); pos += cTail }
                result.append(SleepSegment(type: .rem, startOffsetMin: pos, durationMin: rMin)); pos += rMin
                remLen -= cyc
            }
        }

        for (gStart, gDur) in awakeGaps.sorted(by: { $0.0 < $1.0 }) {
            let s = min(spanMinutes, max(cursor, gStart))
            if s > cursor { addRun(cursor, s - cursor) }
            let d = min(gDur, spanMinutes - s)
            if d > 0 { result.append(SleepSegment(type: .awake, startOffsetMin: s, durationMin: d)) }
            cursor = s + d
        }
        if cursor < spanMinutes { addRun(cursor, spanMinutes - cursor) }
        return result
    }

    static func encodeSegments(_ segments: [SleepSegment]) -> String {
        (try? JSONEncoder().encode(segments)).flatMap { String(data: $0, encoding: .utf8) } ?? "[]"
    }

    static func decodeSegments(_ json: String) -> [SleepSegment] {
        guard let data = json.data(using: .utf8),
              let arr = try? JSONDecoder().decode([SleepSegment].self, from: data) else { return [] }
        return arr.filter { $0.durationMin > 0 }
    }

    static func getInsight(session: SleepSession, goalMinutes: Int, calorieDeficit: Int = 0) -> SleepSummaryInsight {
        let durTag = session.totalSleepMinutes >= goalMinutes ? "Optimal" : (session.totalSleepMinutes >= goalMinutes - 60 ? "Normal" : "Low")
        let qualTag = session.qualityPercent >= 85 ? "Excellent" : (session.qualityPercent >= 70 ? "Good" : (session.qualityPercent >= 50 ? "Fair" : "Low"))
        let title: String
        let msg: String
        if session.totalSleepMinutes == 0 {
            title = "No Sleep Recorded"
            msg = "Continuous movement or no sleep window was logged."
        } else if session.sleepScore >= 85 {
            title = "You Are Refreshed and Rested"
            msg = "Congrats on your excellent sleep! Try moderate exercise to stay healthy and sleep even better."
        } else if session.sleepScore >= 70 {
            title = "Solid Night of Sleep"
            msg = session.postBedtimeSteps > 0
                ? "\(session.postBedtimeSteps) steps after bedtime delayed your sleep onset."
                : "Good recovery balance. Keep a consistent bedtime tonight."
        } else if session.sleepScore >= 50 {
            title = "Light or Short Recovery"
            msg = calorieDeficit > 400
                ? "Short sleep with a \(calorieDeficit) kcal deficit increases fatigue. Wind down earlier tonight."
                : "Try putting your phone down earlier after bedtime."
        } else {
            title = "Restless Night"
            msg = "Short or interrupted sleep (\(session.pickupCount) wakeups). Prioritize rest tonight."
        }
        return SleepSummaryInsight(title: title, message: msg, durationTag: durTag, qualityTag: qualTag)
    }

    static func formatDuration(_ minutes: Int) -> String {
        let s = max(0, minutes)
        let h = s / 60
        let m = s % 60
        if h > 0 { return "\(h)h \(m)m" }
        return "\(m)m"
    }
}
