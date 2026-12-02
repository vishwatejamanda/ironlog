# iPhone 13 Testing Checklist

## A. Tests Verified on Windows 11 (Offline Static Verification)
- [x] Swift 6 syntax, `@MainActor` / `Sendable` annotations, SwiftData `@Model` relationships, and `Info.plist` keys reviewed.
- [x] `codemagic.yaml`, `project.yml`, and `IronLog.xcodeproj/project.pbxproj` paths verified against `/ios-app/` source files.
- [x] Android project (`IronLog_Android_App/`) verified untouched.

## B. Tests Requiring macOS Cloud Runner (`xcodebuild test`)
- [ ] `IronLogTests.testDefaultPlanSeederPopulatesSevenDays`
- [ ] `IronLogTests.testCardioPaceAndSpeedCalculations`
- [ ] `IronLogTests.testProfileBMIAndCategory`
- [ ] `IronLogTests.testPreviousPerformanceLookup`
- [ ] `IronLogTests.testExerciseGuideCatalogMatchesAllSplitPatterns`
- [ ] `IronLogTests.testBackupExportAndImportRoundTrip`
- [ ] `IronLogTests.testCustomLinkNormalization`

## C. Physical iPhone 13 Checklist (6.1" OLED, iOS 17+)
1. **Launch & Safe Area**: Dark graphite `#141518` background, no notch/Dynamic Island clipping, 5-tab bar responsive.
2. **Today Tab**:
   - Greeting shows time-of-day + saved profile name.
   - Hardware step counter (`CoreMotion` `CMPedometer`) prompts for Motion & Fitness permission and updates today's steps.
   - Manual step edit persists across app restarts.
   - **Walk/Run** logger computes Pace (`min/km`) and Speed (`km/h`) accurately.
   - **Workout** session creation from 5-Day Split populates all exercises & sets; keyboard decimal/number pad works smoothly; Previous Performance banner compares volume against past dates.
3. **Exercise Form & Muscle Guide**:
   - Tapping `▶` opens `ExerciseGuideSheet` with smooth 60fps `TimelineView` animation, Front/Back Muscle Map, step-by-step instructions, and custom URL link saving/opening.
4. **History Tab**: Monthly calendar highlights logged workout/cardio dates; tapping **Open & Edit** switches to Today for that date.
5. **Progress Tab**: Stats cards & line charts render Top Weight and Total Reps per session.
6. **Split Tab**: 7-day blueprint displays Training Notes, allows adding/deleting exercises, and **Reset 5-Day** restores defaults.
7. **Profile Tab**: Live BMI updates; Diet Plan saves; Gym & Walking notifications fire on schedule (and via **Test Alert**); JSON Export/Import round-trips cleanly with Android backups.
