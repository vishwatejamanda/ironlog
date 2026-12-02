# Android Application Analysis (`IronLog_Android_App`)

## 1. Overview
**IronLog** is a local-first, offline-capable digital gym notebook, 5-day workout split planner, cardio/step tracker, diet & profile manager, and animated exercise form guide built natively for Android.

- **Package / Application ID**: `com.ironlog.notebook`
- **Min SDK**: 26 (Android 8.0) | **Target / Compile SDK**: 34 (Android 14)
- **Version**: `1.0.0` (`versionCode = 1`)
- **Language & UI**: Kotlin `2.0.0` + Jetpack Compose (Material 3, BOM `2024.06.00`)
- **Architecture**: Single-Activity (`MainActivity`) + MVVM (`MainViewModel : AndroidViewModel`) + Room SQLite (`AppDatabase` v3) + `StateFlow` reactive streams.
- **Backend / Auth**: **None (100% Local-First)**. Zero remote API calls, zero cloud accounts, zero third-party analytics. Data is stored locally in `ironlog_notebook.db` (Room SQLite) and `SharedPreferences`, with manual JSON Backup Export/Import via Android Storage Access Framework (`CreateDocument` / `OpenDocument`).

---

## 2. Screen & Navigation Flow
`MainActivity` hosts a Material 3 `Scaffold` with a 5-tab `NavigationBar` (`NavTab`):
1. **Today (`TodayScreen.kt`)**
   - Time-of-day greeting (`Good Morning` / `Good Afternoon` / `Good Evening`) + user's name from `UserProfileEntity` + IronLog vector mark (`ic_ironlog_mark`).
   - Selected date header with quick **"Today"** return button when editing past dates.
   - **Daily Steps Card**: Live hardware step counter (`StepTracker`) or manual step entry, progress bar toward `dailyStepGoal`.
   - **Reminder Status Banner**: Quick status for Gym & Walking reminders, tappable to jump to **Profile**.
   - **Walk/Run Cardio Logger**: Dialog (`CardioLogDialog`) & cards (`CardioLogCard`) for Walking, Running, Treadmill, Outdoor, or custom activities — duration, distance (km), auto-calculated pace (min/km) & speed (km/h), incline %, steps, calories, notes.
   - **Workout Sessions (`SessionCard`)**: Create blank or load from 5-Day Split; rename session; add/rename/delete exercises; add/edit/delete sets (weight kg + reps); live **Previous Performance** comparison banner (`LAST (YYYY-MM-DD): ...` + volume/weight/rep delta); session notes.
   - **Form & Muscle Guide Trigger (`▶`)**: Opens `ExerciseGuideSheet` for any exercise or cardio activity.
2. **History (`HistoryScreen.kt`)**
   - Interactive monthly calendar grid highlighting dates with logged workouts or cardio.
   - Selecting any date lists its cardio entries and workout sessions; tapping **"Open & Edit"** switches `selectedDate` and navigates to **Today**.
3. **Progress (`ProgressScreen.kt`)**
   - Summary stat cards: Total Workouts, Total Sets, Last 7 Days, Last 30 Days, Today's Steps, Walk/Run Distance (km), Total Logged Steps.
   - Exercise selector chips + two custom `Canvas` line charts: **Top Weight (kg)** and **Total Reps per Session** with start-to-latest delta.
4. **Split (`SplitScreen.kt`)**
   - Displays the pre-seeded **5-Day Workout Split** (Monday Upper, Tuesday Lower, Wednesday Recovery, Thursday Push, Friday Pull, Saturday Legs + Abs, Sunday Rest) + Training Notes card.
   - Add/edit/delete split days and exercises; **Reset 5-Day** button restores the default split; tapping any exercise opens `ExerciseGuideSheet`.
5. **Profile (`ProfileScreen.kt` + `BackupScreen.kt`)**
   - **My Profile**: Name, Age, Height (cm), Weight (kg), Daily Step Goal, live **BMI** calculation & category (`Underweight`, `Normal`, `Overweight`, `Obese`).
   - **Simple Daily Diet Plan**: Daily Calorie Goal, Protein Goal (g), Breakfast, Lunch, Snacks, Dinner, Diet Notes.
   - **Daily Reminders & Alarms**: Gym & Walking toggles, time picker, Alert Mode (`Notification`, `Alarm`, `Alarm + Notif`), Test Alert button, Exact Alarm permission check.
   - **Data Backup & Clear (`LocalBackupAndClearSection`)**: Export JSON backup, Import/Merge JSON backup, Clear All Local Data (with option to keep default 5-day split).

---

## 3. Data Layer & Persistence (`AppDatabase` v3)
Room SQLite database (`ironlog_notebook.db`) with migrations `1→2` and `2→3`:
- `workout_sessions` (`WorkoutSessionEntity`)
- `exercise_entries` (`ExerciseEntryEntity`, FK cascade to session)
- `set_entries` (`SetEntryEntity`, FK cascade to exercise)
- `split_days` (`SplitDayEntity`)
- `split_exercises` (`SplitExerciseEntity`, FK cascade to split day)
- `cardio_entries` (`CardioEntryEntity`)
- `user_profile` (`UserProfileEntity`, singleton `id = 1`)
- `daily_steps` (`DailyStepsEntity`, PK `dateIso`)
- `exercise_links` (`ExerciseLinkEntity`, PK `exerciseKey` lowercase)

`SharedPreferences`:
- `ironlog_step_prefs` (`last_sensor_total`, `last_sensor_date`)
- `ironlog_reminders_prefs` (`gym_*`, `walking_*` enabled/hour/minute/mode)

---

## 4. Permissions & Device Hardware
Declared in `AndroidManifest.xml`:
- `POST_NOTIFICATIONS` (Android 13+ runtime permission for reminders)
- `ACTIVITY_RECOGNITION` (Android 10+ runtime permission for hardware step counter)
- `SCHEDULE_EXACT_ALARM` (Exact alarm scheduling via `AlarmManager`)
- `VIBRATE`, `WAKE_LOCK`, `USE_FULL_SCREEN_INTENT`, `RECEIVE_BOOT_COMPLETED` (full-screen `AlarmAlertActivity` + `BootReceiver` rescheduling)
- Optional hardware features: `android.hardware.sensor.stepcounter`, `android.hardware.sensor.stepdetector`

---

## 5. Theme & Visual Design
Defined in `Theme.kt`:
- **Background (`BgBlack`)**: `#141518`
- **Surface (`SurfaceDark`)**: `#1C1E22`
- **Elevated Surface (`SurfaceElevated`)**: `#25282E`
- **Border (`BorderSubtle`)**: `#333740`
- **Primary Accent (`AccentPrimary` / Burnt Copper)**: `#D97742`
- **Secondary Accent (`AccentSteel` / Muted Steel)**: `#6B9AC4`
- **Tertiary Accent (`AccentOchre`)**: `#D4A14A`
- **Error (`DangerRed`)**: `#D65A5A`
- **Text Primary / Secondary**: `#ECE9E2` / `#9BA1AC`
- **Typography**: Clean sans-serif headings/body + `FontFamily.Monospace` for uppercase labels & metrics.

---

## 6. Dependencies (`app/build.gradle.kts`)
- AndroidX Core KTX `1.13.1`, Lifecycle Runtime/ViewModel Compose `2.8.3`, Activity Compose `1.9.0`
- Jetpack Compose BOM `2024.06.00` (UI, Material3, Material Icons Extended)
- Room `2.6.1` (`room-runtime`, `room-ktx`, `room-compiler` via KSP `2.0.0-1.0.24`)
- `kotlinx-serialization-json:1.6.3` (note: `BackupManager.kt` uses `org.json.JSONObject` / `JSONArray`)
