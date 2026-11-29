# Before / After Performance Comparison Report — FocusUp V2.2

**Note on Honesty:** Only directly observed baseline (`777a9a6`) and post-Stage-C (`2.2.0`) measurements are reported. Live phone benchmarks post-Stage-C remain `PENDING DEVICE RECONNECT` because `adb devices -l` returned `0` devices at Stage C close.

---

## 1. Build Size, Providers & Static Footprint Comparison

| Metric | Baseline `V2.1 (777a9a6)` | Stage C `V2.2 (2.2.0, vc=3)` | Difference |
|---|---|---|---|
| Default Debug APK Size | `25,241,380` bytes | **`20,915,785` bytes (`adfreeDebug`)** | **`-4,325,595` bytes (`-17.1%`)** |
| Release R8 Shrunk Size (unsigned test) | Not measured at baseline | **`2,980,326` bytes (`adfreeRelease`)** | Clean R8 shrink + resource strip |
| Monetized Debug APK Size | `25,241,380` bytes (bundled always) | **`24,877,806` bytes (`monetizedDebug`)** | `-363,574` bytes (resource cleanup) |
| Ads / UMP / WorkManager Providers in Default Manifest | Present (`MobileAdsInitProvider`, `WorkManagerInitializer`, `AD_ID`) | **`0` matches in `adfree`** | **100% eliminated** from child-safe default APK |
| Lint Errors / Code & Resource Warnings | `0` err / `46+` warnings (`10` Plurals, `27` Unused, `1` ClickableViewAccessibility, `2` MissingPermission baseline) | **`0` err / `0` code & resource warnings** (`8` AGP/dep notices only) | **`100%` of actionable warnings resolved** |

---

## 2. Runtime Optimization Engineering vs Hardware Re-Benchmark

| Optimization | Root Cause Fixed | Automated / Code Status | Live `Infinix NOTE 50X 5G` Re-Measure |
|---|---|---|---|
| **Bounded `6 MB` `LruCache` + Density Bitmap Scaling** (`FU-019`) | Unbounded `ConcurrentHashMap` + full-size unscaled `BitmapDrawable` retention + missing `onTrimMemory` eviction | `Milestone7AppTest` (`scaleDimensions`), `StillFocusApp.onTrimMemory` | **Pending `adb shell dumpsys meminfo`** vs `179.6–192.9 MB` baseline |
| **Launch Path & Binder IPC Cleanup** (`FU-020`) | Redundant `Store` initial snapshot + PM rescan on `onResume` + unconditional 3s `hasBlocking`/`hasUsage` main-thread polling + default `MobileAds`/`WorkManager` init | Code & build verified | **Pending `adb shell am start -W`** vs `1,529–2,780 ms` debug baseline |
| **Overlay & Pill Lifecycle Stability** (`FU-047`) | Overlay tear-down/recreate `AppContexts` churn (`14` / `ViewRootImpl: 7` baseline) replaced by `OverlayLifecycleController.updateDecisionInPlace` | `:core:test` (`Milestone2CoreTest`) | **Pending `dumpsys meminfo` / `gfxinfo`** post-fix |
