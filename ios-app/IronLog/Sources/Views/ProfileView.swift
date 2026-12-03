import SwiftData
import SwiftUI
import UniformTypeIdentifiers

struct ProfileView: View {
    @Bindable var vm: IronLogViewModel
    @Environment(\.modelContext) private var modelContext
    @Query private var profiles: [UserProfile]

    @State private var name = ""
    @State private var ageText = ""
    @State private var heightText = ""
    @State private var weightText = ""
    @State private var gender = "Male"
    @State private var stepGoalText = "8000"

    @State private var caloriesText = ""
    @State private var proteinText = ""
    @State private var breakfast = ""
    @State private var lunch = ""
    @State private var snacks = ""
    @State private var dinner = ""
    @State private var dietNotes = ""

    @State private var bedTime = Calendar.current.date(bySettingHour: 23, minute: 0, second: 0, of: Date()) ?? Date()
    @State private var wakeTime = Calendar.current.date(bySettingHour: 7, minute: 0, second: 0, of: Date()) ?? Date()
    @State private var sleepGoalHoursText = "8"

    @State private var showExporter = false
    @State private var showImporter = false
    @State private var exportDoc = BackupJSONDocument(text: "{}")
    @State private var statusMessage: String?
    @State private var showClearConfirm = false
    @State private var keepDefaultSplit = true

    private var currentBMI: Double {
        let h = Double(heightText) ?? 0
        let w = Double(weightText) ?? 0
        guard h > 50, w > 10 else { return 0 }
        return w / pow(h / 100.0, 2)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    Text("PROFILE, DIET & REMINDERS")
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.accentPrimary)
                    Text("Personal Notebook")
                        .font(.title3.bold())
                        .foregroundStyle(IronLogTheme.textPrimary)

                    profileCard
                    dietCard
                    sleepScheduleCard
                    remindersCard
                    backupAndClearCard
                }
                .padding(16)
            }
            .background(IronLogTheme.bgBlack)
            .navigationBarHidden(true)
            .onAppear(perform: loadProfileDrafts)
            .fileExporter(
                isPresented: $showExporter,
                document: exportDoc,
                contentType: .json,
                defaultFilename: "ironlog_backup_\(IronLogFormat.todayIso())"
            ) { result in
                if case .success = result { statusMessage = "Backup exported successfully." }
            }
            .fileImporter(
                isPresented: $showImporter,
                allowedContentTypes: [.json]
            ) { result in
                if case .success(let url) = result {
                    guard url.startAccessingSecurityScopedResource() else { return }
                    defer { url.stopAccessingSecurityScopedResource() }
                    if let content = try? String(contentsOf: url, encoding: .utf8) {
                        do {
                            try BackupManager.importFromJSON(content, context: modelContext)
                            loadProfileDrafts()
                            statusMessage = "Backup imported & merged."
                        } catch {
                            statusMessage = "Invalid backup JSON."
                        }
                    }
                }
            }
            .alert("Clear All Local Data?", isPresented: $showClearConfirm) {
                Button("Clear All", role: .destructive) {
                    vm.clearAllLocalData(keepDefaultSplit: keepDefaultSplit, context: modelContext)
                    loadProfileDrafts()
                    statusMessage = "Local data cleared."
                }
                Button("Cancel", role: .cancel) {}
            } message: {
                Text("This permanently deletes workouts, cardio logs, steps, and profile settings from this iPhone.")
            }
            .alert("IronLog", isPresented: Binding(
                get: { statusMessage != nil },
                set: { if !$0 { statusMessage = nil } }
            )) {
                Button("OK") { statusMessage = nil }
            } message: {
                Text(statusMessage ?? "")
            }
        }
    }

    private var profileCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Label("MY PROFILE", systemImage: "person")
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.accentPrimary)
                Spacer()
                if currentBMI > 0 {
                    Text(String(format: "BMI %.1f", currentBMI))
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.accentSteel)
                }
            }
            TextField("Your Name", text: $name)
                .padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            HStack(spacing: 8) {
                TextField("Age", text: $ageText).keyboardType(.numberPad)
                    .padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
                TextField("Height (cm)", text: $heightText).keyboardType(.decimalPad)
                    .padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
                TextField("Weight (kg)", text: $weightText).keyboardType(.decimalPad)
                    .padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            }
            Picker("Gender", selection: $gender) {
                Text("Male").tag("Male")
                Text("Female").tag("Female")
                Text("Other").tag("Other")
            }
            .pickerStyle(.segmented)
            TextField("Daily Step Goal", text: $stepGoalText).keyboardType(.numberPad)
                .padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            Button("Save Profile") {
                vm.saveProfile(
                    name: name,
                    age: Int(ageText) ?? 0,
                    heightCm: Double(heightText) ?? 0,
                    weightKg: Double(weightText) ?? 0,
                    gender: gender,
                    stepGoal: Int(stepGoalText) ?? 8000,
                    context: modelContext
                )
                statusMessage = "Profile saved."
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .background(IronLogTheme.accentPrimary)
            .foregroundStyle(Color(hex: 0x14110F))
            .fontWeight(.semibold)
            .clipShape(RoundedRectangle(cornerRadius: 10))
        }
        .ironCard()
    }

    private var dietCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Label("SIMPLE DAILY DIET PLAN", systemImage: "fork.knife")
                .font(.caption.monospaced())
                .foregroundStyle(IronLogTheme.accentOchre)
            HStack(spacing: 8) {
                TextField("Calories Goal", text: $caloriesText).keyboardType(.numberPad)
                    .padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
                TextField("Protein (g)", text: $proteinText).keyboardType(.numberPad)
                    .padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            }
            TextField("Breakfast", text: $breakfast).padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            TextField("Lunch", text: $lunch).padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            TextField("Snacks", text: $snacks).padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            TextField("Dinner", text: $dinner).padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            TextField("Diet Notes", text: $dietNotes).padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            Button("Save Diet Plan") {
                vm.saveDietPlan(
                    calories: Int(caloriesText) ?? 0,
                    proteinG: Int(proteinText) ?? 0,
                    breakfast: breakfast,
                    lunch: lunch,
                    snacks: snacks,
                    dinner: dinner,
                    notes: dietNotes,
                    context: modelContext
                )
                statusMessage = "Diet plan saved."
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .background(IronLogTheme.accentOchre)
            .foregroundStyle(Color(hex: 0x14110F))
            .fontWeight(.semibold)
            .clipShape(RoundedRectangle(cornerRadius: 10))
        }
        .ironCard()
    }

    private var remindersCard: some View {
        VStack(alignment: .leading, spacing: 12) {
            Label("DAILY REMINDERS", systemImage: "bell")
                .font(.caption.monospaced())
                .foregroundStyle(IronLogTheme.accentSteel)

            reminderRow(title: "Gym Reminder", config: vm.gymReminder) { updated in
                Task { _ = await vm.updateReminder(updated) }
            } onTest: {
                Task {
                    await ReminderService.triggerTestNotification(type: .gym)
                    statusMessage = "Test notification scheduled in 2 seconds."
                }
            }

            Divider().background(IronLogTheme.borderSubtle)

            reminderRow(title: "Walking Reminder", config: vm.walkingReminder) { updated in
                Task { _ = await vm.updateReminder(updated) }
            } onTest: {
                Task {
                    await ReminderService.triggerTestNotification(type: .walking)
                    statusMessage = "Test notification scheduled in 2 seconds."
                }
            }
        }
        .ironCard()
    }

    private func reminderRow(
        title: String,
        config: ReminderConfig,
        onChange: @escaping (ReminderConfig) -> Void,
        onTest: @escaping () -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Toggle(title, isOn: Binding(
                get: { config.enabled },
                set: { val in
                    var copy = config
                    copy.enabled = val
                    onChange(copy)
                }
            ))
            .tint(IronLogTheme.accentPrimary)

            HStack {
                DatePicker(
                    "Time",
                    selection: Binding(
                        get: { config.dateValue },
                        set: { newDate in
                            let comps = Calendar.current.dateComponents([.hour, .minute], from: newDate)
                            var copy = config
                            copy.hour = comps.hour ?? config.hour
                            copy.minute = comps.minute ?? config.minute
                            onChange(copy)
                        }
                    ),
                    displayedComponents: .hourAndMinute
                )
                .labelsHidden()
                Spacer()
                Button("Test Alert", action: onTest)
                    .font(.caption.bold())
                    .foregroundStyle(IronLogTheme.accentSteel)
            }
        }
    }

    private var backupAndClearCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Label("LOCAL BACKUP & RESET", systemImage: "externaldrive")
                .font(.caption.monospaced())
                .foregroundStyle(IronLogTheme.accentPrimary)

            Button("Export JSON Backup") {
                if let json = try? BackupManager.exportToJSON(context: modelContext) {
                    exportDoc = BackupJSONDocument(text: json)
                    showExporter = true
                }
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .background(IronLogTheme.surfaceElevated)
            .foregroundStyle(IronLogTheme.textPrimary)
            .clipShape(RoundedRectangle(cornerRadius: 10))

            Button("Import JSON Backup") {
                showImporter = true
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(IronLogTheme.accentSteel, lineWidth: 1))
            .foregroundStyle(IronLogTheme.accentSteel)

            Toggle("Keep default 5-day split when clearing", isOn: $keepDefaultSplit)
                .font(.caption)
                .foregroundStyle(IronLogTheme.textSecondary)

            Button("Clear All Local Data") {
                showClearConfirm = true
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(IronLogTheme.dangerRed, lineWidth: 1))
            .foregroundStyle(IronLogTheme.dangerRed)
        }
        .ironCard()
    }

    private var sleepScheduleCard: some View {
        VStack(alignment: .leading, spacing: 10) {
            Label("SLEEP SCHEDULE & MONITOR", systemImage: "moon.zzz")
                .font(.caption.monospaced())
                .foregroundStyle(Color(hex: 0xF472B6))
            Text("Checks iPhone motion & step activity after bedtime so sleep onset pauses until you settle.")
                .font(.caption)
                .foregroundStyle(IronLogTheme.textSecondary)
            DatePicker("Target Bedtime", selection: $bedTime, displayedComponents: .hourAndMinute)
            DatePicker("Target Wake Time", selection: $wakeTime, displayedComponents: .hourAndMinute)
            TextField("Sleep Goal (hours)", text: $sleepGoalHoursText).keyboardType(.decimalPad)
                .padding(10).background(IronLogTheme.bgBlack).clipShape(RoundedRectangle(cornerRadius: 8))
            Button("Save Sleep Schedule") {
                let cal = Calendar.current
                let b = cal.dateComponents([.hour, .minute], from: bedTime)
                let w = cal.dateComponents([.hour, .minute], from: wakeTime)
                let goalMin = Int((Double(sleepGoalHoursText) ?? 8.0) * 60.0)
                vm.saveSleepSchedule(
                    bedHour: b.hour ?? 23,
                    bedMinute: b.minute ?? 0,
                    wakeHour: w.hour ?? 7,
                    wakeMinute: w.minute ?? 0,
                    goalMinutes: goalMin,
                    context: modelContext
                )
                statusMessage = "Sleep schedule saved."
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 10)
            .background(Color(hex: 0x9333EA))
            .foregroundStyle(.white)
            .fontWeight(.semibold)
            .clipShape(RoundedRectangle(cornerRadius: 10))
        }
        .ironCard()
    }

    private func loadProfileDrafts() {
        guard let p = profiles.first else { return }
        name = p.name
        ageText = p.age > 0 ? "\(p.age)" : ""
        heightText = p.heightCm > 0 ? IronLogFormat.num(p.heightCm) : ""
        weightText = p.weightKg > 0 ? IronLogFormat.num(p.weightKg) : ""
        gender = p.gender.isEmpty ? "Male" : p.gender
        stepGoalText = "\(p.dailyStepGoal)"
        caloriesText = p.dailyCalorieGoal > 0 ? "\(p.dailyCalorieGoal)" : ""
        proteinText = p.dailyProteinGoalG > 0 ? "\(p.dailyProteinGoalG)" : ""
        breakfast = p.breakfastPlan
        lunch = p.lunchPlan
        snacks = p.snackPlan
        dinner = p.dinnerPlan
        dietNotes = p.dietNotes
        bedTime = Calendar.current.date(bySettingHour: p.targetBedtimeHour, minute: p.targetBedtimeMinute, second: 0, of: Date()) ?? Date()
        wakeTime = Calendar.current.date(bySettingHour: p.targetWakeHour, minute: p.targetWakeMinute, second: 0, of: Date()) ?? Date()
        sleepGoalHoursText = IronLogFormat.num(Double(p.sleepGoalMinutes) / 60.0)
    }
}

struct BackupJSONDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.json] }
    var text: String

    init(text: String) { self.text = text }
    init(configuration: ReadConfiguration) throws {
        text = String(data: configuration.file.regularFileContents ?? Data(), encoding: .utf8) ?? "{}"
    }
    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: text.data(using: .utf8) ?? Data())
    }
}
