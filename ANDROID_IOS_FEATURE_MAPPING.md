# Android ↔ iOS Feature Mapping

| Feature | Android Implementation | iOS Implementation | Required APIs / Frameworks | Permissions | Dependencies | Status | Testing Status |
|---|---|---|---|---|---|---|---|
| **5-Tab Navigation** | `MainActivity` + Material 3 `NavigationBar` | `MainTabView` + SwiftUI `TabView` | SwiftUI | None | None | Implemented | UI Checklist |
| **Theme & Branding** | `Theme.kt` (`#141518`, `#D97742`, `#6B9AC4`, `#D4A14A`) | `IronLogTheme.swift` (exact hex palette) | SwiftUI | None | None | Implemented | UI Checklist |
| **Today's Notebook & Sets** | `TodayScreen.kt` + `WorkoutSessionEntity` / `ExerciseEntryEntity` / `SetEntryEntity` | `TodayView.swift` + SwiftData `@Model` classes | SwiftUI, SwiftData | None | None | Implemented | Unit + UI |
| **Previous Performance Diff** | `MainViewModel.getPreviousPerformance()` | `IronLogViewModel.previousPerformance(for:beforeDate:)` | Foundation | None | None | Implemented | Unit Tested |
| **5-Day Split & Seeder** | `DefaultPlanSeeder.kt` + `SplitScreen.kt` | `DefaultPlanSeeder.swift` + `SplitView.swift` | SwiftData | None | None | Implemented | Unit Tested |
| **Walk / Run Cardio Logger** | `CardioEntryEntity` + `CardioLogDialog` | `CardioEntry` + `CardioLogSheet` | SwiftUI, SwiftData | None | None | Implemented | Unit Tested |
| **Exercise Form Animations** | `ExerciseGuideSheet.kt` (`Canvas` + `rememberInfiniteTransition`) | `ExerciseGuideSheet.swift` (`TimelineView` + SwiftUI `Canvas`) | SwiftUI | None | None | Implemented | UI Checklist |
| **Front & Back Muscle Map** | `MuscleMapCanvas` in `ExerciseGuideSheet.kt` | `MuscleMapCanvas` in `ExerciseGuideSheet.swift` | SwiftUI | None | None | Implemented | UI Checklist |
| **Custom Exercise Links** | `ExerciseLinkEntity` + Intent URL | `ExerciseLink` + SwiftUI `Link` / `openURL` | SwiftUI | None | None | Implemented | Unit Tested |
| **Calendar History** | `HistoryScreen.kt` | `HistoryView.swift` | SwiftUI, Foundation `Calendar` | None | None | Implemented | UI Checklist |
| **Progress & Line Charts** | `ProgressScreen.kt` (`Canvas` path) | `ProgressView.swift` (SwiftUI `Path` line chart) | SwiftUI | None | None | Implemented | Unit Tested |
| **Hardware Step Counter** | `StepTracker.kt` (`Sensor.TYPE_STEP_COUNTER`) | `StepTrackerService.swift` (`CMPedometer`) | `CoreMotion` | `NSMotionUsageDescription` | None | Implemented | Physical iPhone |
| **Profile, BMI & Diet Plan** | `ProfileScreen.kt` + `UserProfileEntity` | `ProfileView.swift` + `UserProfile` | SwiftUI, SwiftData | None | None | Implemented | Unit Tested |
| **Gym & Walking Reminders** | `ReminderScheduler.kt` (`AlarmManager` + `AlarmAlertActivity`) | `ReminderService.swift` (`UNUserNotificationCenter`) | `UserNotifications` | Notification Authorization | None | Adapted* | Simulator / iPhone |
| **JSON Backup Export/Import** | `BackupManager.kt` + SAF | `BackupManager.swift` + `.fileExporter` / `.fileImporter` | `UniformTypeIdentifiers` | None | None | Implemented | Unit Tested |

### *Platform Limitation Note: Alarms vs. Notifications
- **Android** allows apps to schedule full-screen wake-up alarms (`AlarmManager.setAlarmClock` + `USE_FULL_SCREEN_INTENT` + `AlarmAlertActivity`) and reschedule on `BOOT_COMPLETED`.
- **iOS** does not allow third-party apps to launch a full-screen alarm UI over the lock screen or run arbitrary background alarm receivers without Apple's restricted AlarmKit/Critical Alerts entitlement.
- **Native iOS Alternative**: `ReminderService` uses `UNUserNotificationCenter` with `UNCalendarNotificationTrigger(dateMatching:repeats: true)` and `UNNotificationSound.default` (plus a **Test Alert** trigger) so daily Gym & Walking reminders fire reliably on iPhone 13 without needing special entitlements.
