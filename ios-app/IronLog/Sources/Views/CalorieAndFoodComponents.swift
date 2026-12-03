import SwiftData
import SwiftUI

struct DailyCalorieSummaryBanner: View {
    let summary: DailyCalorieSummary
    let dailyCalorieGoal: Int
    var onAddFood: () -> Void
    var onLogCardio: () -> Void

    @State private var showBreakdown = false

    private var isDeficit: Bool { summary.calorieDeficit >= 0 }
    private var deficitColor: Color { isDeficit ? IronLogTheme.accentPrimary : IronLogTheme.dangerRed }
    private var deficitLabel: String { isDeficit ? "CALORIE DEFICIT" : "CALORIE SURPLUS" }
    private var deficitValue: String { "\(abs(summary.calorieDeficit)) kcal" }

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Label("DAILY CALORIES & DEFICIT", systemImage: "flame.fill")
                    .font(.caption.monospaced())
                    .foregroundStyle(IronLogTheme.accentPrimary)
                Spacer()
                Text("Wt \(IronLogFormat.num(summary.bodyWeightKg)) kg")
                    .font(.caption2.monospaced())
                    .foregroundStyle(IronLogTheme.textSecondary)
            }

            HStack(spacing: 8) {
                kpiBox(label: deficitLabel, value: deficitValue, accent: deficitColor)
                kpiBox(label: "BURNED", value: "\(summary.totalActivityBurn) kcal", accent: IronLogTheme.accentOchre)
                kpiBox(label: "INTAKE", value: "\(summary.totalFoodIntake) kcal", accent: IronLogTheme.accentSteel)
            }

            let goalSuffix = dailyCalorieGoal > 0 ? " · Goal \(summary.totalFoodIntake)/\(dailyCalorieGoal)" : ""
            Text("Out \(summary.totalEnergyOut) (Resting \(summary.restingBmrCalories) + Activity \(summary.totalActivityBurn)) − Intake \(summary.totalFoodIntake)\(goalSuffix)")
                .font(.caption2.monospaced())
                .foregroundStyle(IronLogTheme.textSecondary)

            Button {
                withAnimation(.easeInOut(duration: 0.2)) { showBreakdown.toggle() }
            } label: {
                HStack {
                    Text("Workouts \(summary.totalWorkoutBurn) · Walk/Run \(summary.totalCardioBurn) · Steps \(summary.extraStepsBurn) kcal")
                        .font(.caption2.monospaced())
                        .foregroundStyle(IronLogTheme.textPrimary)
                        .lineLimit(1)
                    Spacer()
                    Label(showBreakdown ? "Hide" : "Breakdown", systemImage: showBreakdown ? "chevron.up" : "chevron.down")
                        .font(.caption2.bold())
                        .foregroundStyle(IronLogTheme.accentPrimary)
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 8)
                .background(IronLogTheme.surfaceElevated)
                .clipShape(RoundedRectangle(cornerRadius: 10))
            }
            .buttonStyle(.plain)

            if showBreakdown {
                VStack(alignment: .leading, spacing: 8) {
                    Text("ACTIVITY-WISE CALORIE BURN")
                        .font(.caption2.monospaced())
                        .foregroundStyle(IronLogTheme.accentOchre)

                    if summary.workoutBurns.isEmpty && summary.cardioBurns.isEmpty && summary.extraStepsBurn == 0 {
                        Text("Log sets/reps in workouts, walking/running, or steps to calculate activity burn.")
                            .font(.caption2)
                            .foregroundStyle(IronLogTheme.textSecondary)
                    } else {
                        ForEach(summary.workoutBurns) { wb in
                            VStack(alignment: .leading, spacing: 3) {
                                HStack {
                                    Text(wb.workoutLabel)
                                        .font(.caption.monospaced())
                                        .foregroundStyle(IronLogTheme.accentPrimary)
                                    Spacer()
                                    Text("\(wb.totalCalories) kcal")
                                        .font(.caption.monospaced())
                                        .foregroundStyle(IronLogTheme.accentPrimary)
                                }
                                ForEach(wb.exercises) { ex in
                                    HStack {
                                        Text("  \(ex.exerciseName) (\(ex.activeSetsCount) sets)")
                                            .font(.caption2)
                                            .foregroundStyle(IronLogTheme.textSecondary)
                                        Spacer()
                                        Text("\(ex.calories) kcal")
                                            .font(.caption2)
                                            .foregroundStyle(IronLogTheme.textPrimary)
                                    }
                                }
                            }
                        }

                        ForEach(summary.cardioBurns) { cb in
                            let distPart = cb.distanceKm > 0 ? " · \(IronLogFormat.num(cb.distanceKm)) km" : ""
                            HStack {
                                Text("\(cb.activityType) (\(cb.durationMinutes) min\(distPart))")
                                    .font(.caption.monospaced())
                                    .foregroundStyle(IronLogTheme.accentSteel)
                                Spacer()
                                Text("\(cb.calories) kcal")
                                    .font(.caption.monospaced())
                                    .foregroundStyle(IronLogTheme.accentSteel)
                            }
                        }

                        if summary.totalDailySteps > 0 {
                            let note = summary.unloggedSteps < summary.totalDailySteps
                                ? "Daily Steps (\(summary.unloggedSteps) extra of \(summary.totalDailySteps))"
                                : "Daily Steps (\(summary.totalDailySteps) steps)"
                            HStack {
                                Text(note)
                                    .font(.caption2)
                                    .foregroundStyle(IronLogTheme.textSecondary)
                                Spacer()
                                Text("\(summary.extraStepsBurn) kcal")
                                    .font(.caption2)
                                    .foregroundStyle(IronLogTheme.textPrimary)
                            }
                        }

                        Divider().background(IronLogTheme.borderSubtle)
                        HStack {
                            Text("Total Activity Burned")
                                .font(.caption.bold())
                                .foregroundStyle(IronLogTheme.textPrimary)
                            Spacer()
                            Text("\(summary.totalActivityBurn) kcal")
                                .font(.caption.bold())
                                .foregroundStyle(IronLogTheme.accentOchre)
                        }
                    }
                }
                .padding(10)
                .background(IronLogTheme.bgBlack.opacity(0.65))
                .clipShape(RoundedRectangle(cornerRadius: 10))
            }

            HStack(spacing: 8) {
                Button(action: onAddFood) {
                    Label("+ Add Food", systemImage: "fork.knife")
                        .font(.caption.bold())
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                        .foregroundStyle(IronLogTheme.accentPrimary)
                        .background(IronLogTheme.surfaceElevated)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(IronLogTheme.accentPrimary.opacity(0.6), lineWidth: 1))
                }
                Button(action: onLogCardio) {
                    Label("+ Walk / Run", systemImage: "figure.run")
                        .font(.caption.bold())
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 8)
                        .foregroundStyle(IronLogTheme.accentSteel)
                        .background(IronLogTheme.surfaceElevated)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(IronLogTheme.accentSteel.opacity(0.6), lineWidth: 1))
                }
            }
        }
        .ironCard()
    }

    private func kpiBox(label: String, value: String, accent: Color) -> some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(label)
                .font(.system(size: 9, weight: .medium, design: .monospaced))
                .foregroundStyle(IronLogTheme.textSecondary)
                .lineLimit(1)
            Text(value)
                .font(.subheadline.bold())
                .foregroundStyle(accent)
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 8)
        .padding(.vertical, 10)
        .background(IronLogTheme.surfaceElevated)
        .clipShape(RoundedRectangle(cornerRadius: 10))
        .overlay(RoundedRectangle(cornerRadius: 10).stroke(accent.opacity(0.35), lineWidth: 1))
    }
}

struct FoodLogSectionCard: View {
    let foodForDate: [FoodEntry]
    var onAddFoodForCategory: (MealCategory) -> Void
    var onDeleteFood: (FoodEntry) -> Void
    var onSaveFoodLog: (() -> Void)? = nil

    private var totalIntake: Int { foodForDate.reduce(0) { $0 + $1.totalCalories } }
    private var totalProtein: Double { foodForDate.reduce(0.0) { $0 + $1.proteinG } }
    private var totalCarbs: Double { foodForDate.reduce(0.0) { $0 + $1.carbsG } }
    private var totalFat: Double { foodForDate.reduce(0.0) { $0 + $1.fatG } }

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text("FOOD LOG & MEALS")
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.accentSteel)
                    Text("\(totalIntake) kcal · P \(IronLogFormat.num(totalProtein))g · C \(IronLogFormat.num(totalCarbs))g · F \(IronLogFormat.num(totalFat))g")
                        .font(.caption2.monospaced())
                        .foregroundStyle(IronLogTheme.textSecondary)
                }
                Spacer()
                Button {
                    onAddFoodForCategory(.breakfast)
                } label: {
                    Label("Food", systemImage: "plus")
                        .font(.caption.bold())
                        .foregroundStyle(IronLogTheme.accentPrimary)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 6)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(IronLogTheme.accentPrimary.opacity(0.6), lineWidth: 1))
                }
            }

            ForEach(MealCategory.allCases) { category in
                let items = foodForDate.filter { $0.mealCategory.caseInsensitiveCompare(category.label) == .orderedSame }
                let catKcal = items.reduce(0) { $0 + $1.totalCalories }

                VStack(alignment: .leading, spacing: 6) {
                    HStack {
                        Text(category.label)
                            .font(.subheadline.bold())
                            .foregroundStyle(IronLogTheme.textPrimary)
                        Text("\(catKcal) kcal")
                            .font(.caption.monospaced())
                            .foregroundStyle(catKcal > 0 ? IronLogTheme.accentOchre : IronLogTheme.textSecondary)
                        Spacer()
                        Button("+ Add") { onAddFoodForCategory(category) }
                            .font(.caption.bold())
                            .foregroundStyle(IronLogTheme.accentPrimary)
                    }

                    if items.isEmpty {
                        Text("No items logged in \(category.label.lowercased())")
                            .font(.caption2)
                            .foregroundStyle(IronLogTheme.textSecondary)
                    } else {
                        ForEach(items) { entry in
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(entry.foodName)
                                        .font(.subheadline.weight(.medium))
                                        .foregroundStyle(IronLogTheme.textPrimary)
                                    let qtyStr = "\(IronLogFormat.num(entry.quantity)) × \(entry.unitLabel)"
                                    let macroStr = (entry.proteinG > 0 || entry.carbsG > 0)
                                        ? " · P \(IronLogFormat.num(entry.proteinG))g · C \(IronLogFormat.num(entry.carbsG))g"
                                        : ""
                                    Text("\(entry.foodType) · \(qtyStr)\(macroStr)")
                                        .font(.caption2)
                                        .foregroundStyle(IronLogTheme.textSecondary)
                                }
                                Spacer()
                                Text("\(entry.totalCalories) kcal")
                                    .font(.caption.monospaced().bold())
                                    .foregroundStyle(IronLogTheme.accentSteel)
                                Button { onDeleteFood(entry) } label: {
                                    Image(systemName: "xmark")
                                        .font(.caption)
                                        .foregroundStyle(IronLogTheme.textSecondary)
                                }
                            }
                            .padding(.horizontal, 10)
                            .padding(.vertical, 7)
                            .background(IronLogTheme.bgBlack.opacity(0.45))
                            .clipShape(RoundedRectangle(cornerRadius: 8))
                        }
                    }
                }
                .padding(10)
                .background(IronLogTheme.surfaceElevated)
                .clipShape(RoundedRectangle(cornerRadius: 10))
            }

            if let onSaveFoodLog {
                Button(action: onSaveFoodLog) {
                    Label("Save Food Log (\(totalIntake) kcal)", systemImage: "checkmark")
                        .font(.subheadline.bold())
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 10)
                        .background(IronLogTheme.accentPrimary)
                        .foregroundStyle(Color(hex: 0x14110F))
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                }
            }
        }
        .ironCard()
    }
}

struct FoodLogSheet: View {
    let initialCategory: MealCategory
    var onSave: (String, String, String, Double, String, Int, Double, Double, Double, String) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var selectedCategory: MealCategory
    @State private var selectedType: FoodType?
    @State private var selectedFruitSize: FruitSize = .medium
    @State private var searchQuery = ""
    @State private var selectedItem: FoodCatalogItem?
    @State private var customName = ""
    @State private var customUnit = "serving"
    @State private var customCalories = ""
    @State private var customProtein = ""
    @State private var customCarbs = ""
    @State private var customFat = ""
    @State private var quantityText = "1"
    @State private var notesText = ""

    init(
        initialCategory: MealCategory,
        onSave: @escaping (String, String, String, Double, String, Int, Double, Double, Double, String) -> Void
    ) {
        self.initialCategory = initialCategory
        self.onSave = onSave
        _selectedCategory = State(initialValue: initialCategory)
        _selectedType = State(initialValue: initialCategory == .breakfast ? .southIndian : .fruits)
    }

    private var filteredItems: [FoodCatalogItem] {
        let queryType = searchQuery.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty ? selectedType : nil
        return Array(FoodCatalog.search(query: searchQuery, type: queryType).prefix(40))
    }

    private var isFruitContext: Bool {
        selectedType == .fruits || selectedItem?.type == .fruits
    }

    private func applyItem(_ item: FoodCatalogItem, size: FruitSize) {
        selectedItem = item
        customName = item.name
        if item.type == .fruits {
            let scaled = Int((Double(item.calories) * size.multiplier).rounded())
            customUnit = "\(size.label) (\(item.unitLabel))"
            customCalories = "\(scaled)"
            customProtein = IronLogFormat.num(item.proteinG * size.multiplier)
            customCarbs = IronLogFormat.num(item.carbsG * size.multiplier)
            customFat = IronLogFormat.num(item.fatG * size.multiplier)
        } else {
            customUnit = item.unitLabel
            customCalories = "\(item.calories)"
            customProtein = IronLogFormat.num(item.proteinG)
            customCarbs = IronLogFormat.num(item.carbsG)
            customFat = IronLogFormat.num(item.fatG)
        }
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Meal") {
                    Picker("Meal Category", selection: $selectedCategory) {
                        ForEach(MealCategory.allCases) { cat in
                            Text(cat.label).tag(cat)
                        }
                    }
                    .pickerStyle(.segmented)
                    .onChange(of: selectedCategory) { _, newCat in
                        if newCat == .breakfast && selectedType == .fruits {
                            selectedType = .southIndian
                        }
                    }
                }

                Section("Food Type Filter") {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            filterChip(title: "All", isSelected: selectedType == nil) { selectedType = nil }
                            ForEach(FoodType.orderedFor(category: selectedCategory)) { ft in
                                filterChip(title: ft.label, isSelected: selectedType == ft) {
                                    selectedType = ft
                                    if ft == .custom { selectedItem = nil }
                                }
                            }
                        }
                    }
                }

                if isFruitContext {
                    Section("Fruit Size") {
                        Picker("Size", selection: $selectedFruitSize) {
                            ForEach(FruitSize.allCases) { sz in
                                Text("\(sz.label) (\(Int(sz.multiplier * 100))%)").tag(sz)
                            }
                        }
                        .pickerStyle(.segmented)
                        .onChange(of: selectedFruitSize) { _, newSize in
                            if let item = selectedItem, item.type == .fruits {
                                applyItem(item, size: newSize)
                            }
                        }
                    }
                }

                if selectedType != .custom {
                    Section("Search Food Catalog (\(FoodCatalog.allItems.count) items)") {
                        TextField("Search idli, dosa, poha, oats, chicken...", text: $searchQuery)
                        ForEach(filteredItems) { item in
                            Button {
                                applyItem(item, size: selectedFruitSize)
                            } label: {
                                HStack {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(item.name)
                                            .font(.subheadline.weight(.medium))
                                            .foregroundStyle(IronLogTheme.textPrimary)
                                        Text("\(item.type.label) · \(item.unitLabel) · P \(IronLogFormat.num(item.proteinG))g")
                                            .font(.caption2)
                                            .foregroundStyle(IronLogTheme.textSecondary)
                                    }
                                    Spacer()
                                    Text("\(item.calories) kcal")
                                        .font(.caption.monospaced().bold())
                                        .foregroundStyle(IronLogTheme.accentPrimary)
                                }
                            }
                        }
                    }
                }

                Section("Selected / Custom Details") {
                    TextField("Food Name", text: $customName)
                    HStack {
                        TextField("Qty", text: $quantityText).keyboardType(.decimalPad)
                        TextField("Unit", text: $customUnit)
                    }
                    TextField("Calories per unit (kcal)", text: $customCalories).keyboardType(.numberPad)
                    HStack {
                        TextField("Protein (g)", text: $customProtein).keyboardType(.decimalPad)
                        TextField("Carbs (g)", text: $customCarbs).keyboardType(.decimalPad)
                        TextField("Fat (g)", text: $customFat).keyboardType(.decimalPad)
                    }
                    TextField("Notes (optional)", text: $notesText)
                }
            }
            .navigationTitle("Add Food")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        let qty = Double(quantityText) ?? 1.0
                        let kcal = Int(customCalories) ?? 0
                        let p = Double(customProtein) ?? 0.0
                        let c = Double(customCarbs) ?? 0.0
                        let f = Double(customFat) ?? 0.0
                        let fType = selectedItem?.type.label ?? (selectedType?.label ?? FoodType.custom.label)
                        onSave(
                            selectedCategory.label,
                            fType,
                            customName,
                            qty,
                            customUnit,
                            kcal,
                            p,
                            c,
                            f,
                            notesText
                        )
                        dismiss()
                    }
                    .disabled(customName.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                    .foregroundStyle(IronLogTheme.accentPrimary)
                }
            }
        }
    }

    private func filterChip(title: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(title, action: action)
            .font(.caption.bold())
            .foregroundStyle(isSelected ? Color(hex: 0x14110F) : IronLogTheme.textPrimary)
            .padding(.horizontal, 10)
            .padding(.vertical, 6)
            .background(isSelected ? IronLogTheme.accentPrimary : IronLogTheme.surfaceElevated)
            .clipShape(Capsule())
    }
}
