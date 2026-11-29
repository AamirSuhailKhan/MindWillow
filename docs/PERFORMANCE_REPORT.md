# Performance, APK Size & Battery Efficiency Report

## 1. Verified Build Footprint (Measured Locally on Windows 11)

| Build Artifact / Configuration | Measured Size | Verification Status | Notes |
|---|---|---|---|
| **Debug APK** (`app/build/outputs/apk/debug/app-debug.apk`) | **24,930,798 bytes** (~23.78 MiB) | Verified (`2026-11-29 14:29:38`) | Clean V2 build after real-device UI/UX fixes, v1+v2 signing, adaptive + raster icons |
| **Cold Start (`am start -S -W`, Debug)** | **2,780 ms** (`WaitTime: 2,791 ms`) | Infinix X6857B (Android 16) | Unoptimized debug APK cold launch before R8/baseline profile |
| **Hot / Warm Start (`am start -W`, Debug)** | **139 ms** (`WaitTime: 145 ms`) | Infinix X6857B (Android 16) | Task brought cleanly to foreground |
| **Settled RAM (`dumpsys meminfo`)** | **179,582 KB** (~175.4 MB) TOTAL PSS | Infinix X6857B (Android 16) | Native Heap `24,244 KB`, Dalvik Heap `10,332 KB`, `Views: 11`, `WebViews: 0` |
| **UI Rendering (`dumpsys gfxinfo`)** | **546 frames**, **21 janky (3.85%)** | Infinix X6857B (Android 16) | `50th: 10ms`, `90th: 42ms`, `95th: 89ms` (debug build) |
| **Release R8 Dry-Run APK** (`minifyReleaseWithR8` + `shrinkResources`) | **4,282,690 bytes** (~4.08 MiB) | Verified in Milestone 8 (`RELEASE_CHECK_EXIT=0`, temporary unsigned APK deleted) | Uses `app/proguard-rules.pro`; release bundle remains blocked by `checkProductionConfig` until live Play/AdMob/HTTPS config |

---

## 2. Implemented Architecture & Power-Efficiency Controls (Code Verified)

- **Zero-Polling Idle Blocking (`FocusAccessibility.kt`):** Eliminates background loops when idle; responds to accessibility window changes and handles `ACTION_SCREEN_ON` / `ACTION_SCREEN_OFF` broadcasts cleanly.
- **Flicker-Free Window Inspection (`FocusAccessibility.kt` & `BlockingOverlay.kt`):** Verifies `rootInActiveWindow` state cleanly and reuses overlay handles rather than tearing down and recreating overlays on burst UI events.
- **Off-Main-Thread Storage, Keystore & App Icons (`Store.kt`, `SecureVault.kt`, `UsageTracker.kt`):**
  - SQLite runs in WAL mode with reactive `StateFlow` updates and offloaded writes.
  - `SecureVault` offloads Android Keystore AES-256-GCM encryption/decryption off the UI thread.
  - `UsageTracker` aggregates OS `UsageEvents` directly and caches launcher icons via `AppIconCache`.
- **OEM Battery Kill Prevention (`BlockScreen.kt`):** Checks `PowerManager.isIgnoringBatteryOptimizations` and surfaces a diagnostic card with a `Build.MANUFACTURER` battery settings shortcut so users on aggressive OEM skins can whitelist FocusUp cleanly.
- **Virtualized Lists (`BlockScreen.kt`):** Uses Compose `LazyColumn` for installed app rules, limits, and mindful-pause switches instead of rendering full `Column` lists up front.

---

## 3. Physical Device Performance Benchmarks (Pending Android Hardware)

`adb devices -l` returned **0 attached devices** on `2026-11-28`. All live hardware metrics below remain unmeasured and are **not** estimated:

| Metric | Target Tooling | Status |
|---|---|---|
| **Cold & Warm Startup Time (ms)** | `adb shell am start -W` across 5 launches | **PENDING PHYSICAL DEVICE** |
| **Idle & Active PSS RAM Usage (MB)** | `adb shell dumpsys meminfo com.stillfocus.app` | **PENDING PHYSICAL DEVICE** |
| **Background / Idle CPU %** | Android Studio Profiler / `top -p` over 15 min | **PENDING PHYSICAL DEVICE** |
| **24-Hour Battery Impact (%)** | `adb shell dumpsys batterystats com.stillfocus.app` | **PENDING PHYSICAL DEVICE** |
| **UI Jank & 60/120Hz Scroll Smoothness** | `adb shell dumpsys gfxinfo com.stillfocus.app` | **PENDING PHYSICAL DEVICE** |
| **Accessibility Window-Switch Latency** | Logcat monotonic timing during real app transitions | **PENDING PHYSICAL DEVICE** |
