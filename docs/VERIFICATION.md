# Verification evidence

## Latest verified local & physical-device checks (`2026-11-29`)

### 1. Build, Unit Tests, Lint, Signing & Backend (Windows 11, JDK 17.0.21.1, Android SDK API 36, Gradle 8.13, Node v24.14.1)

- **Gradle Suite:** `.\gradlew.bat :core:test :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --console=plain` -> **BUILD SUCCESSFUL** in `1m 35s` (`GRADLE_EXIT=0`, `59` actionable tasks: `16` executed, `43` up-to-date).
- **`:core:test` -> 13/13 tests PASSED** (`0` skipped, `0` failures, `0` errors):
  - `TEST-com.stillfocus.core.RulesTest.xml`: **7/7 PASSED** (`0.052s`).
  - `TEST-com.stillfocus.core.ModeAndSafetyTest.xml`: **6/6 PASSED** (`0.225s`).
- **`:app:testDebugUnitTest` (`TEST-com.stillfocus.app.AppLogicTest.xml`) -> 8/8 tests PASSED** (`0.227s`, `0` skipped, `0` failures, `0` errors).
- **`:app:lintDebug` -> 0 errors, 8 warnings** (`1` `AndroidGradlePluginVersion` notice + `7` `GradleDependency` version-update notices).
- **Debug APK (`app/build/outputs/apk/debug/app-debug.apk`):** **24,930,798 bytes** (`2026-11-29 14:29:38`).
  - `apksigner verify --min-sdk-version 21 --verbose --print-certs`: **Verifies** (`APKSIGNER_EXIT=0`, v1 = `true`, v2 = `true`, Signer #1 `C=US, O=Android, CN=Android Debug`, SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`).
  - `zipalign -c -p 4`: **Verification successful** (`ZIPALIGN_EXIT=0`).
- **Backend (`node --test backend/test/*.test.mjs`):** **7/7 tests PASSED** (`NODE_TEST_EXIT=0`, `420.8404ms`, `0` skipped, `0` failed).

### 2. Physical Device Verification (`Infinix NOTE 50X 5G` / `Infinix X6857B`, Android 16 / API 36, `192.168.1.2:43983`)

- **Wireless ADB Install & Reinstall:** `adb -s 192.168.1.2:43983 install -r` -> `Performing Streamed Install -> Success` (`REINSTALL_EXIT=0`).
- **Permissions Verified:** `GET_USAGE_STATS: allow`, `FocusAccessibility` active (`AccessibilityEnabled: 1`), `USE_BIOMETRIC` & `ACCESS_NOTIFICATION_POLICY` granted.
- **Functional & Safety Flows Verified Live:**
  - `Study Mode` (50m) activation, live countdown sync to Focus screen, and real `8m` session persistence into Insights & Focus chart.
  - Live `TYPE_ACCESSIBILITY_OVERLAY` blocking over `com.google.android.apps.maps` (`Protect this moment · Maps · Study Mode · 47 min remaining`).
  - Process-death recovery (`am kill com.stillfocus.app`) preserving active `Study Mode`.
  - Parent PIN setup (`PBKDF2`), recovery code dialog (`ND8K-FJN8-YZLP-E2ZK`), Kids Mode lock requirement, ad-free Kids Mode screen, wrong-PIN rejection (`Wrong PIN (4 tries left before cooldown)`), and PIN unlock.
  - Dark theme, Hindi (`हिन्दी`) localization, and visual screenshot audit (`artifacts/device-screenshots/`), with 0 `com.stillfocus.app` crashes/ANRs in Logcat (`AndroidRuntime:E *:F`).
- **Performance Observed (Debug Build):** Cold start `2,780 ms`, hot start `139 ms`, settled RAM `179,582 KB` TOTAL PSS, `546` frames (`21` janky / `3.85%`, `50th: 10ms`).

### 3. Still Pending Before Launch

- Live in-app testing for Instagram/Facebook Reels, YouTube Shorts, YouTube Study Mode, and Safe Browsing URL-bar heuristics across browsers.
- Phone reboot recovery check (requires user reboot approval), TalkBack audit, and release R8/AAB verification.
- External Play Console (`stillfocus_monthly` at `INR 15/month`), AdMob UMP + SSV, Cloudflare Worker/D1 deployment, and Play Families compliance review.
