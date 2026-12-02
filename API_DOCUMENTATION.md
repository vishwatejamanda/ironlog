# API & Data Schema Documentation

## 1. Remote Backend & Authentication
**IronLog** (both Android and iOS) is a **100% local-first, offline-first application**:
- **Remote API Endpoints**: None.
- **Authentication**: None required; all user data stays on-device.
- **Credentials**: No API keys or secrets are stored or required (`KeychainService.swift` is provided only as a standard security utility if future cloud sync is ever added).

---

## 2. Interoperable JSON Backup Schema (v3)
Both Android (`BackupManager.kt`) and iOS (`BackupManager.swift`) read and write the exact same JSON structure so backups can be transferred between Android and iPhone 13:

```json
{
  "app": "IronLog",
  "version": 3,
  "exportedAt": 1733120000000,
  "sessions": [
    {
      "id": "uuid",
      "dateIso": "2026-12-02",
      "workoutLabel": "Monday — Upper",
      "notes": "",
      "createdAt": 1733120000000,
      "exercises": [
        {
          "id": "uuid",
          "exerciseName": "Barbell Bench Press",
          "orderIndex": 0,
          "sets": [
            { "id": "uuid", "setNumber": 1, "weightKg": 60.0, "reps": 8, "completed": true }
          ]
        }
      ]
    }
  ],
  "splits": [],
  "cardio": [],
  "profile": {
    "name": "",
    "age": 0,
    "heightCm": 0.0,
    "weightKg": 0.0,
    "dailyStepGoal": 8000,
    "dailyCalorieGoal": 0,
    "dailyProteinGoalG": 0,
    "breakfastPlan": "",
    "lunchPlan": "",
    "snackPlan": "",
    "dinnerPlan": "",
    "dietNotes": ""
  },
  "dailySteps": [],
  "exerciseLinks": []
}
```
