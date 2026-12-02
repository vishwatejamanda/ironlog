# IronLog — Cross-Platform Digital Gym Notebook (Android + Native iOS)

This workspace contains the existing native **Android** application (`IronLog_Android_App/`) and a completely independent, native **Swift 6 + SwiftUI** **iOS** application (`/ios-app/`) targeting **iPhone 13 (iOS 17.0+)**.

## Workspace Layout
- `IronLog_Android_App/` — Original Kotlin + Jetpack Compose + Room SQLite Android app (unmodified).
- `ios-app/` — Native Swift 6 + SwiftUI + SwiftData iOS project (`IronLog.xcodeproj`, `codemagic.yaml`, `IronLogTests`).
- `IronLog_iOS_PWA/` — Standalone iPhone-ready Progressive Web App.
- Documentation:
  - [ANDROID_ANALYSIS.md](ANDROID_ANALYSIS.md)
  - [IOS_ARCHITECTURE.md](IOS_ARCHITECTURE.md)
  - [ANDROID_IOS_FEATURE_MAPPING.md](ANDROID_IOS_FEATURE_MAPPING.md)
  - [IOS_DEVELOPMENT_PLAN.md](IOS_DEVELOPMENT_PLAN.md)
  - [IOS_BUILD_INSTRUCTIONS.md](IOS_BUILD_INSTRUCTIONS.md)
  - [IOS_TESTING_CHECKLIST.md](IOS_TESTING_CHECKLIST.md)
  - [API_DOCUMENTATION.md](API_DOCUMENTATION.md)

## Quick Start for iOS (from Windows 11)
1. Push this repository to GitHub.
2. Connect the repo to **Codemagic** using `ios-app/codemagic.yaml`.
3. Run the `ios-simulator-build-and-test` workflow to execute `IronLogTests` and generate `IronLog-unsigned.ipa` for your iPhone 13.
