# iOS Architecture Specification (`IronLog` — Swift 6 + SwiftUI)

## 1. Architectural Pattern: MVVM + SwiftData
The iOS application inside `/ios-app/` mirrors the Android app's clean, local-first architecture using native Apple frameworks:

- **UI Layer**: SwiftUI (`@main` `IronLogApp`, `MainTabView`, 5 feature views + `ExerciseGuideSheet`)
- **Presentation / State Layer**: `@Observable @MainActor final class IronLogViewModel`
- **Persistence Layer**: `SwiftData` (`ModelContainer` storing all 9 `@Model` entities locally on-device) + `UserDefaults` for lightweight reminder preferences
- **Device Services**:
  - `StepTrackerService`: `CoreMotion` (`CMPedometer`) for iPhone 13 M-series motion coprocessor step counting
  - `ReminderService`: `UserNotifications` (`UNUserNotificationCenter`) for daily scheduled Gym & Walking notifications
- **Security / Credentials**: `KeychainService` helper included for any future sensitive tokens (no remote auth exists in the current app)
- **Networking**: `URLSession` (`async/await`) reserved for optional user-opened custom links; no remote backend is used

---

## 2. Folder Structure (`/ios-app/`)
```text
ios-app/
├── IronLog.xcodeproj/
│   └── project.pbxproj
├── IronLog/
│   ├── Info.plist
│   ├── Sources/
│   │   ├── IronLogApp.swift
│   │   ├── Theme/
│   │   │   └── IronLogTheme.swift
│   │   ├── Models/
│   │   │   └── IronLogModels.swift
│   │   ├── Data/
│   │   │   ├── DefaultPlanSeeder.swift
│   │   │   ├── ExerciseGuideCatalog.swift
│   │   │   └── BackupManager.swift
│   │   ├── Services/
│   │   │   ├── StepTrackerService.swift
│   │   │   ├── ReminderService.swift
│   │   │   └── KeychainService.swift
│   │   ├── ViewModels/
│   │   │   └── IronLogViewModel.swift
│   │   └── Views/
│   │       ├── MainTabView.swift
│   │       ├── TodayView.swift
│   │       ├── HistoryView.swift
│   │       ├── ProgressView.swift
│   │       ├── SplitView.swift
│   │       ├── ProfileView.swift
│   │       └── ExerciseGuideSheet.swift
├── IronLogTests/
│   └── IronLogTests.swift
└── codemagic.yaml
```

---

## 3. SwiftData Schema & Relationships
- `WorkoutSession` (`@Model`) → `exercises: [ExerciseEntry]` (`@Relationship(deleteRule: .cascade)`)
- `ExerciseEntry` (`@Model`) → `sets: [SetEntry]` (`@Relationship(deleteRule: .cascade)`)
- `SetEntry` (`@Model`)
- `SplitDay` (`@Model`) → `exercises: [SplitExercise]` (`@Relationship(deleteRule: .cascade)`)
- `SplitExercise` (`@Model`)
- `CardioEntry` (`@Model`)
- `UserProfile` (`@Model`, singleton `profileId == 1`)
- `DailySteps` (`@Model`, keyed by `dateIso`)
- `ExerciseLink` (`@Model`, keyed by `exerciseKey`)

---

## 4. iOS Human Interface Guidelines Adaptations
- Native `TabView` with 5 tabs matching `NavTab` (`Today`, `History`, `Progress`, `Split`, `Profile`) styled with `.tint(IronLogTheme.accentPrimary)`.
- Native `.sheet` / `.presentationDetents([.large])` for `ExerciseGuideSheet`, `CardioLogSheet`, and `NewWorkoutSheet`.
- Native `DatePicker` (`displayedComponents: .hourAndMinute`) for Gym & Walking reminders.
- Native `.fileExporter` and `.fileImporter` (`UTType.json`) for Android-compatible JSON Backup Export/Import.
- Native `keyboardType(.decimalPad)` / `.numberPad` with toolbar **Done** dismissal for fast gym set entry on iPhone 13.
