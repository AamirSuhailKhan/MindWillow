# Physical Device Test Report

## Environment & Connection Check

- **ADB Status (`adb devices -l`):** Executed on `2026-11-29` (`Android Debug Bridge 37.0.3` / `1.0.41`).
- **Connected Physical Devices:** **0 devices attached** (`List of devices attached` empty).
- **Windows USB PnP Diagnostic (`Get-PnpDevice`):** Observed `Error CM_PROB_FAILED_POST_START — Unknown USB Device (Device Descriptor Request Failed)` on `USB\VID_0000&PID_0002`, preventing PC-to-phone ADB enumeration until USB cable/port/USB-debugging driver handshake succeeds.
- **Target APK Verified Locally:** `app/build/outputs/apk/debug/app-debug.apk` (**23,820,781 bytes**, `2026-11-29 11:41:53`)
  - **Label & Package:** `package='com.stillfocus.app'`, `application-label:'FocusUp'`, `application-label-hi:'FocusUp'`, `versionCode='1'`, `versionName='0.1.0'`, `minSdkVersion='26'`, `targetSdkVersion='36'`
  - **ABIs:** `'arm64-v8a' 'armeabi-v7a' 'x86' 'x86_64'`
  - **Signing (`apksigner`):** Verifies (`v1` JAR signing + `v2` APK Signature Scheme with `CN=Android Debug`, SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`)
  - **Alignment (`zipalign -c -p 4`):** Passed (`exit 0`)

## Root Causes Investigated for Prior `"App not installed."` & Old Name

1. **Old `"StillFocus"` Installer Label (Fixed):** `values/strings.xml`, `values-hi/strings.xml`, UI strings, and website/docs still used `StillFocus`; now rebranded to **FocusUp**.
2. **APK V1+V2 Signing & Icon Fallbacks (Fixed):** Added explicit `enableV1Signing = true` and `enableV2Signing = true` (preserving the exact debug keystore identity) and generated `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher*.png` raster fallbacks alongside `mipmap-anydpi` adaptive icons.
3. **Exact `INSTALL_FAILED_*` Code from Phone (Blocked — No ADB Device):** Because `adb devices -l` shows 0 attached devices (`CM_PROB_FAILED_POST_START`), `adb install` could not yet capture the phone's exact failure code (e.g., `INSTALL_FAILED_UPDATE_INCOMPATIBLE` if an older `com.stillfocus.app` signed with a different key already exists on the phone, `INSTALL_FAILED_OLDER_SDK` if Android < 8.0, or OEM USB/sideload restriction).

## Execution Matrix

| Test Category | Status | Device / OS | Observed Result |
|---|---|---|---|
| ADB Install & Cold Launch | **BLOCKED (No ADB phone)** | — | Connect Android phone cleanly over USB/ADB and run `adb install -r` to capture exact output |
| Onboarding & Disclosures | **BLOCKED (No phone)** | — | — |
| Focus Timer, Strict Mode, Pomodoro Cycle | **BLOCKED (No phone)** | — | — |
| App Blocking, Allowlist & 5s Mindful Pause | **BLOCKED (No phone)** | — | — |
| Instagram Reels / YouTube Shorts / FB Reels | **BLOCKED (No phone)** | — | Experimental heuristics require live app testing |
| Website Blocking (Chrome/Firefox/Edge/Brave/Samsung) | **BLOCKED (No phone)** | — | — |
| Daily Usage Limits, Open Counts & Schedules | **BLOCKED (No phone)** | — | — |
| Emergency Access & Protected System Apps | **BLOCKED (No phone)** | — | — |
| Permission Revocation, Process Kill & Reboot | **BLOCKED (No phone)** | — | — |
| Hindi UI, Dark Mode, TalkBack & Widget | **BLOCKED (No phone)** | — | — |
| Logcat Crash / StrictMode / ANR Trace | **BLOCKED (No phone)** | — | — |
