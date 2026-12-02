import SwiftData
import SwiftUI

struct SplitView: View {
    @Bindable var vm: IronLogViewModel
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \SplitDay.orderIndex, order: .forward) private var splitDays: [SplitDay]

    @State private var showAddDayAlert = false
    @State private var newDayName = ""
    @State private var newWorkoutTitle = ""
    @State private var guideExerciseName: String?

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("5-DAY WORKOUT SPLIT")
                                .font(.caption.monospaced())
                                .foregroundStyle(IronLogTheme.accentPrimary)
                            Text("Weekly Blueprint")
                                .font(.title3.bold())
                                .foregroundStyle(IronLogTheme.textPrimary)
                        }
                        Spacer()
                        Button("Reset 5-Day") {
                            DefaultPlanSeeder.replaceWithDefaultPlan(context: modelContext)
                        }
                        .font(.caption.bold())
                        .foregroundStyle(IronLogTheme.accentSteel)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 8)
                        .overlay(RoundedRectangle(cornerRadius: 10).stroke(IronLogTheme.borderSubtle, lineWidth: 1))

                        Button {
                            showAddDayAlert = true
                        } label: {
                            Label("Day", systemImage: "plus")
                                .font(.caption.bold())
                                .foregroundStyle(Color(hex: 0x14110F))
                                .padding(.horizontal, 10)
                                .padding(.vertical, 8)
                                .background(IronLogTheme.accentPrimary)
                                .clipShape(RoundedRectangle(cornerRadius: 10))
                        }
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        Text("TRAINING NOTES")
                            .font(.caption.monospaced())
                            .foregroundStyle(IronLogTheme.accentSteel)
                        Text(DefaultPlanSeeder.trainingNotes)
                            .font(.subheadline)
                            .foregroundStyle(IronLogTheme.textPrimary)
                    }
                    .ironCard(
                        background: IronLogTheme.accentSteel.opacity(0.10),
                        borderColor: IronLogTheme.accentSteel.opacity(0.35)
                    )

                    ForEach(splitDays) { day in
                        SplitDayCardView(day: day, vm: vm) { name in
                            guideExerciseName = name
                        }
                    }
                }
                .padding(16)
            }
            .background(IronLogTheme.bgBlack)
            .navigationBarHidden(true)
            .alert("New Split Day", isPresented: $showAddDayAlert) {
                TextField("Day (e.g. Monday)", text: $newDayName)
                TextField("Focus (e.g. Upper)", text: $newWorkoutTitle)
                Button("Save") {
                    vm.addSplitDay(dayName: newDayName, workoutTitle: newWorkoutTitle, orderIndex: splitDays.count, context: modelContext)
                    newDayName = ""
                    newWorkoutTitle = ""
                }
                Button("Cancel", role: .cancel) {}
            }
            .sheet(item: Binding(
                get: { guideExerciseName.map { SplitGuideId(name: $0) } },
                set: { guideExerciseName = $0?.name }
            )) { item in
                ExerciseGuideSheet(exerciseName: item.name, vm: vm)
            }
        }
    }
}

private struct SplitGuideId: Identifiable {
    let id = UUID()
    let name: String
}

private struct SplitDayCardView: View {
    @Bindable var day: SplitDay
    @Bindable var vm: IronLogViewModel
    var onOpenGuide: (String) -> Void
    @Environment(\.modelContext) private var modelContext

    @State private var exName = ""
    @State private var targetSets = "3"
    @State private var targetReps = "8-12"

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(day.dayName.uppercased())
                        .font(.caption.monospaced())
                        .foregroundStyle(IronLogTheme.accentSteel)
                    Text(day.workoutTitle)
                        .font(.headline)
                        .foregroundStyle(IronLogTheme.textPrimary)
                }
                Spacer()
                Button {
                    modelContext.delete(day)
                    try? modelContext.save()
                } label: {
                    Image(systemName: "trash")
                        .foregroundStyle(IronLogTheme.textSecondary)
                }
            }

            ForEach(day.exercises.sorted { $0.orderIndex < $1.orderIndex }) { ex in
                HStack {
                    Button {
                        onOpenGuide(ex.exerciseName)
                    } label: {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(ex.exerciseName)
                                .font(.subheadline.weight(.medium))
                                .foregroundStyle(IronLogTheme.textPrimary)
                            Text("\(ex.targetSets) × \(ex.targetReps)")
                                .font(.caption.monospaced())
                                .foregroundStyle(IronLogTheme.textSecondary)
                        }
                    }
                    Spacer()
                    Button {
                        onOpenGuide(ex.exerciseName)
                    } label: {
                        Image(systemName: "play.circle")
                            .foregroundStyle(IronLogTheme.accentPrimary)
                    }
                    Button {
                        modelContext.delete(ex)
                        try? modelContext.save()
                    } label: {
                        Image(systemName: "xmark")
                            .font(.caption)
                            .foregroundStyle(IronLogTheme.textSecondary)
                    }
                }
            }

            HStack(spacing: 6) {
                TextField("Exercise", text: $exName)
                    .padding(8)
                    .background(IronLogTheme.bgBlack)
                    .clipShape(RoundedRectangle(cornerRadius: 8))
                TextField("Sets", text: $targetSets)
                    .keyboardType(.numberPad)
                    .frame(width: 44)
                    .padding(8)
                    .background(IronLogTheme.bgBlack)
                    .clipShape(RoundedRectangle(cornerRadius: 8))
                TextField("Reps", text: $targetReps)
                    .frame(width: 68)
                    .padding(8)
                    .background(IronLogTheme.bgBlack)
                    .clipShape(RoundedRectangle(cornerRadius: 8))
                Button {
                    vm.addSplitExercise(
                        to: day,
                        name: exName,
                        targetSets: Int(targetSets) ?? 3,
                        targetReps: targetReps,
                        context: modelContext
                    )
                    exName = ""
                } label: {
                    Image(systemName: "plus.circle.fill")
                        .font(.title3)
                        .foregroundStyle(IronLogTheme.accentPrimary)
                }
            }
        }
        .ironCard()
    }
}
