# Physical Device Test Report

## Environment & Connection Check

- **ADB Status (`adb devices -l`, `adb mdns services`):** Executed on `2026-11-29` (`Android Debug Bridge 37.0.3` / `1.0.41`).
- **Connected Physical Devices:** **0 devices attached** (`List of devices attached` and `List of discovered mdns services` both empty).
- **Windows USB PnP Diagnostic (`Get-PnpDevice`):** Earlier USB check showed `Error CM_PROB_FAILED_POST_START — Unknown USB Device (Device Descriptor Request Failed)` on `USB\VID_0000&PID_0002`, preventing USB ADB enumeration. Wireless ADB (`adb pair <ip:port>` + `adb connect <ip:port>`) avoids USB cable/port issues entirely once paired on the same Wi-Fi network.
- **Target APK Verified Locally (FocusUp V2):** `app/build/outputs/apk/debug/app-debug.apk` (**24,136,077 bytes** / ~23.02 MiB, built `2026-11-29 12:37:49`)
  - **Label & Package (`aapt2 dump badging`):** `package='com.stillfocus.app'`, `application-label:'FocusUp'`, `application-label-hi:'FocusUp'`, `versionCode='1'`, `versionName='0.1.0'`, `minSdkVersion:'26'` (`build.gradle.kts`), `targetSdkVersion:'36'`
  - **ABIs:** `'arm64-v8a' 'armeabi-v7a' 'x86' 'x86_64'`
  - **Signing (`apksigner verify --min-sdk-version 21`):** Verifies (`v1` JAR signing = true, `v2` APK Signature Scheme = true, Signer #1 `C=US, O=Android, CN=Android Debug`, SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`, RSA 2048-bit)
  - **Alignment (`zipalign -c -p 4`):** Passed (`exit 0`)

## Root Causes Investigated for Prior `"App not installed."` & Old Name

1. **Google Play Protect Enhanced Fraud Protection (Confirmed from Phone Screenshots):** Tapping a sideloaded APK directly inside a messaging app (WhatsApp) triggered Google Play Protect (`"App blocked to protect your device — This app can request access to sensitive data"` -> `"App not installed."`) because `FocusAccessibility` declares `BIND_ACCESSIBILITY_SERVICE`. Do not weaken Play Protect; install via ADB (`adb install -r`) from Windows or a verified file installer / future Play Console release.
2. **Old `"StillFocus"` APK Copy Installed / Opened (`11:47` screenshot):** The phone was opening an older pre-rebrand APK. Current builds emit `application-label:'FocusUp'` and `application-label-hi:'FocusUp'`.
3. **APK V1+V2 Signing & Icon Fallbacks (Fixed):** Explicit `enableV1Signing = true` and `enableV2Signing = true` (preserving the exact debug keystore identity) plus `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher*.png` raster fallbacks alongside adaptive icons.
4. **Exact Device Install Code (Pending Phone Connection):** Once paired over Wireless ADB or USB, `adb install -r app/build/outputs/apk/debug/app-debug.apk` will verify fresh install/upgrade behavior directly without signature conflicts (`INSTALL_FAILED_UPDATE_INCOMPATIBLE` if an older APK with a different key is installed on the phone).

## Execution Matrix

| Test Category | Status | Device / OS | Observed Result |
|---|---|---|---|
| ADB Install & Cold Launch | **PENDING PHYSICAL DEVICE** | — | Connect via Wireless ADB (`adb pair` + `adb connect`) or USB and run `adb install -r` |
| Onboarding, Disclosures & Age Context | **PENDING PHYSICAL DEVICE** | — | — |
| V2 25-Mode Engine (`Study`, `Deep Focus`, `Pomodoro`, `Exam`, `Sleep`, etc.) | **PENDING PHYSICAL DEVICE** | — | Unit-tested in `:core:test` (`13/13`); device runtime pending |
| Pause/Resume, Stopwatch & Quick Settings Tile | **PENDING PHYSICAL DEVICE** | — | — |
| Kids Mode Lockout, Parent PIN (`PBKDF2`) + Biometric & Recovery Code | **PENDING PHYSICAL DEVICE** | — | Unit-tested PIN/age/isolation rules; physical lock/UI pending |
| YouTube Kids Redirect Overlay & Approved YT Study Rules | **PENDING PHYSICAL DEVICE** | — | Parser & rules unit-tested; live Accessibility UI pending |
| Safe Browsing Categories & Unsupported-Browser Warning | **PENDING PHYSICAL DEVICE** | — | Chrome/Firefox/Edge/Brave/Opera/Samsung/Vivaldi pending |
| App Blocking, Daily Time/Launch Caps, 5s Mindful Pause & Strict Exit | **PENDING PHYSICAL DEVICE** | — | — |
| Reels / Shorts Blocking Heuristics | **PENDING PHYSICAL DEVICE** | — | Experimental Accessibility heuristics require live apps |
| Study Planner Chapters, Deterministic Timetable & Local JSON Backup/Restore | **PENDING PHYSICAL DEVICE** | — | — |
| Ad-Free Kids Isolation vs 18+ Billing/Rewarded Ad UI | **PENDING PHYSICAL DEVICE** | — | Play Billing & AdMob UMP require signed test track + adult device session |
| Permission Revocation, Process Kill, Reboot & Logcat ANR/Crash Trace | **PENDING PHYSICAL DEVICE** | — | — |
