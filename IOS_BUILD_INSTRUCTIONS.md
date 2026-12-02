# iOS Build & Cloud Distribution Instructions (Windows 11 → iPhone 13)

> **Important**: Windows 11 cannot run Xcode or compile native iOS binaries locally. All `.swift` editing and Git management can be done offline on Windows, while compilation and `.ipa` packaging run on a cloud macOS runner (Codemagic, GitHub Actions `macos-latest`, or Xcode Cloud).

---

## 1. Prerequisites
- GitHub repository containing this workspace (with `/ios-app/` intact).
- Free **Codemagic** account (or **GitHub Actions** / **Xcode Cloud**).
- For physical **iPhone 13** installation from Windows: **Sideloadly** or **AltStore** (with your own Apple ID) OR a paid Apple Developer Program membership (`$99/yr`) for TestFlight/App Store distribution.

---

## 2. Cloud Build via Codemagic (`ios-app/codemagic.yaml`)
1. Push the repository to GitHub.
2. In Codemagic, add your repository and select `ios-app/codemagic.yaml`.
3. Run the **`ios-simulator-build-and-test`** workflow:
   - Executes `xcodebuild test` on the **iPhone 13 Simulator** (`CODE_SIGNING_ALLOWED=NO`).
   - Archives and packages `IronLog-unsigned.ipa` as a downloadable build artifact.

---

## 3. Signing & Installing on iPhone 13
### Option A: Free Apple ID via Sideloadly (Windows 11)
1. Download `IronLog-unsigned.ipa` from Codemagic artifacts.
2. Connect your **iPhone 13** to your Windows 11 PC via USB.
3. Open **Sideloadly**, select `IronLog-unsigned.ipa`, enter your Apple ID, and click **Start**.
4. On iPhone 13: **Settings → General → VPN & Device Management** → Trust your Apple ID certificate.
   *(Note: Free Apple ID signatures expire every 7 days and require re-signing.)*

### Option B: Paid Apple Developer Account (TestFlight / Codemagic Automatic Signing)
1. In Xcode / App Store Connect, register your Bundle ID (replace `com.example.ironlog` in `ios-app/IronLog.xcodeproj/project.pbxproj` and `ios-app/project.yml`).
2. Configure App Store Connect API keys in Codemagic's encrypted environment variables (never commit `.p8` keys or `.p12` certificates to Git).
