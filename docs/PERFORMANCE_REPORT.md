# Performance, APK Size & Memory Report — FocusUp V2.2 (`versionCode=3`)

## 1. Verified Build Footprint & Artifact Comparison (Windows 11, JDK 17, API 36)

| Build Artifact / Measurement | Baseline (`777a9a6`) | Stage C V2.2 (`versionCode=3`) | Delta / Status |
|---|---|---|---|
| **Primary Debug APK (`adfreeDebug` default vs baseline)** | `25,241,380` bytes (`app-debug-777a9a6.apk`) | **`20,915,785` bytes** (`app-adfree-debug.apk`) | **-4,325,595 bytes (-17.1%)** by isolating GMS Ads/UMP/`WorkManager` out of default `adfree` build |
| **Monetized Debug APK (`monetizedDebug`)** | N/A | **`24,877,806` bytes** (`app-monetized-debug.apk`) | Compiled & tested with Play Billing + Adult UMP/Ads |
| **Unsigned Release R8 APK (`adfreeRelease`)** | N/A | **`2,980,326` bytes** (`app-adfree-release-unsigned.apk`) | R8 + resource shrinking verified; unsigned dry-run test artifact only |
| **EN / HI Resource Dead Entries (`Lint`)** | `27` `UnusedResources` (peaked `32` M6) | **`0` `UnusedResources`**, **`0` `PluralsCandidate`** | Verified cleanly via `:app:lintAdfreeDebug` |

---

## 2. Stage C Runtime, Memory & Main-Thread Improvements (Code-Verified)

- **Bounded Density-Aware Icon Cache (`UsageTracker.kt`, `StillFocusApp.kt`, `FU-019`):**
  - Replaced unbounded `ConcurrentHashMap<String, Bitmap?>` (which ignored `sizePx` on `BitmapDrawable`) with a **`6 MB` `LruCache`** measuring `allocationByteCount / 1024`, downscaling oversized launcher bitmaps proportionally (`AppIconCache.scaleDimensions` unit tested).
  - Wired `StillFocusApp.onTrimMemory` and `onLowMemory` to evict cached icons cleanly (`25%`/`50%`/`0%`) on background/low-memory signals.
- **Launch Path & Main-Thread IPC Reduction (`MainActivity.kt`, `Store.kt`, `FU-020`):**
  - Eliminated duplicate initial `refreshSnapshotAsync()` call within `1.5s` of `Store` creation.
  - Added `30s` debounce on redundant `PackageManager` app scans (`refreshAppsAndUsageAsync`) and ran 6-day `UsageEvents` history backfill at most once per `Store` lifetime.
  - Removed unconditional 3-second `AccessibilityManager`/`AppOpsManager` main-thread polling inside `StillFocusAppRoot` once permissions are granted (polls 5s only while `!permitted || !usageAllowed`).
  - Excluded GMS `MobileAdsInitProvider` and `WorkManagerInitializer` from `adfree` default manifests.
- **Accessibility & Overlay Efficiency (`FocusAccessibility.kt`, `BlockingOverlay.kt`, `FU-047`):**
  - Added direct O(1) `findAccessibilityNodeInfosByViewId` across `BROWSER_URL_VIEW_IDS` and capped browser host cache TTL cleanly at `4s`.
  - Replaced tear-down/recreate churn with in-place updates via `OverlayLifecycleController`.

---

## 3. Physical Device Telemetry Status (`FU-UNV-01`)

- **Baseline Hardware Measures (`777a9a6`, `Infinix X6857B`):** Debug cold start `2,780 ms` (median `1,529 ms` across 5 launch runs), hot start `139 ms`, `179,582 KB` settled TOTAL PSS (`192.9 MB` peak `.dex 71.4 MB`), `546` frames (`3.85%` janky).
- **Post-Stage-C Hardware Re-Measurement:** **`PENDING PHYSICAL DEVICE`** (`adb devices -l` = `0` connected at Stage C close). Post-fix startup (`am start -W`), memory (`dumpsys meminfo`), battery (`batterystats`), and `gfxinfo` **are NOT estimated or fabricated**; run them directly once the phone reconnects via Wireless ADB.
