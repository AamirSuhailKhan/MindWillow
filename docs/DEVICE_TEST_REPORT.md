# Physical Device Test Report

## Environment & Connection Check

- **Device Tested:** **Infinix NOTE 50X 5G** (`Manufacturer: INFINIX`, `Model: Infinix X6857B`, `Device: Infinix-X6857B`)
- **OS & Hardware:** Android **16** (`API 36`), ABI `arm64-v8a`, Display `720x1600` (`280 dpi`), `/data/user/0` free space `14 GB`
- **ADB Connection:** Wireless ADB paired & connected on `192.168.1.2:43983` (`Android Debug Bridge 37.0.3` / `1.0.41`, `guid=adb-141303153C025110-ND8CNC`).
- **Installed Debug APK:** `C:\Users\aamir\FocusUp\app\build\outputs\apk\debug\app-debug.apk` (**24,930,798 bytes**, `2026-11-29 14:29:38`)
  - **Label & Package:** `package='com.stillfocus.app'`, `application-label:'FocusUp'`, `application-label-hi:'FocusUp'`, `versionCode='1'`, `versionName='0.1.0'`, `targetSdkVersion:'36'`
  - **Signing (`apksigner`):** Verifies (`v1` + `v2`, `CN=Android Debug`, SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`)
  - **ADB Install & Reinstall:** `Performing Streamed Install -> Success` (`INSTALL_EXIT=0`, `REINSTALL_EXIT=0`)

## Execution Matrix

| Test Category | Status | Device / OS | Observed Result |
|---|---|---|---|
| Wireless ADB Install, Reinstall & Cold Launch | **PASSED** | Infinix X6857B (Android 16) | Clean install & reinstall (`exit 0`), `MainActivity` launched with 0 crashes in Logcat |
| Permissions (`Usage Access`, `Accessibility`, `USE_BIOMETRIC`, `ACCESS_NOTIFICATION_POLICY`) | **PASSED** | Infinix X6857B (Android 16) | `GET_USAGE_STATS: allow`, `FocusAccessibility` bound as persistent service (`AccessibilityEnabled: 1`), `USE_BIOMETRIC` & `ACCESS_NOTIFICATION_POLICY` granted |
| Multi-Mode Activation (`Study Mode` 50m) & Focus Sync | **PASSED** | Infinix X6857B (Android 16) | Activated `Study Mode` (`49:58`), synced live countdown (`49:57`) to Focus screen and persisted `8m` real session into Insights & Focus chart |
| Live App Blocking Overlay (`Maps` during `Study Mode`) | **PASSED** | Infinix X6857B (Android 16) | `FocusAccessibility` intercepted `com.google.android.apps.maps` with `TYPE_ACCESSIBILITY_OVERLAY` (`Window{d22f0c5 u0 com.stillfocus.app}`) showing `"Protect this moment · Maps · Study Mode · 47 min remaining"` |
| Kids Mode Lockout, Parent PIN (`2468`), Recovery Code & Wrong-PIN Guard | **PASSED** | Infinix X6857B (Android 16) | Blocked Kids Mode activation until PIN set; generated recovery code `ND8K-FJN8-YZLP-E2ZK`; rendered ad-free locked Kids Mode; rejected wrong PIN `1111` (`Wrong PIN (4 tries left before cooldown)`); unlocked with `2468` |
| Process-Death Recovery (`am kill com.stillfocus.app`) | **PASSED** | Infinix X6857B (Android 16) | Relaunched cleanly with active `Study Mode` (`General · 45:27`) intact from SQLite |
| Dark Theme & Hindi (`हिन्दी`) Localization | **PASSED** | Infinix X6857B (Android 16) | Verified Dark theme across More/Focus and Hindi UI (`इसे अपना बनाएँ।`, `एक समय में एक काम।`, `सत्र समाप्त करें`); localized remaining More subtitles after initial Hindi inspection |
| Screenshots & UI/UX Fixes Applied + Retested | **PASSED** | Infinix X6857B (Android 16) | Fixed Kids Mode raw package fallback (`YouTube Kids / Not installed`), compact active-permissions Shield card, `BlockingOverlay` halo icon, `StatsScreen` empty-chart guidance, and Hindi More subtitles |
| Logcat Stability (`AndroidRuntime:E *:F`) | **PASSED** | Infinix X6857B (Android 16) | Zero `com.stillfocus.app` crashes, fatal exceptions, or ANRs across all test sessions |
| Instagram/Facebook Reels, YouTube Shorts, YT Study & Safe Browsing Live Heuristics | **PENDING** | — | Core parsers/rules unit-tested (`13/13`), live in-app social/browser testing not yet run |
| Phone Reboot Recovery, Battery Saver / OEM Auto-Start, TalkBack & Play/AdMob Live Billing | **PENDING** | — | Reboot requires explicit user approval; billing/ads require Play Console & AdMob external setup |
