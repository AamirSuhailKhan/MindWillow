# Performance Benchmark Report — FocusUp V2.1 (`777a9a6`)

**Test Device:** Infinix NOTE 50X 5G (`Infinix X6857B`, Android 16 / API 36, `arm64-v8a`, `720×1600`, `280 dpi`, 60/90/120 Hz display)
**Artifact Tested:** Debug APK (`25,241,380 B` unminified); Release R8 dry-run APK (`4,804,898 B`) / AAB (`9,305,361 B`) built for static size verification only (not executed live due to unsigned/unconfigured release flags).

---

## 1. App Startup Latency (`FU-020`)

| Launch Type | Raw Trials (`am start -W` `ThisTime`/`TotalTime`) | Median | Commercial Target (Debug / Release) | Verdict |
|---|---|---|---|---|
| **Cold Start** (`5` trials) | `1643 ms`, `1592 ms`, `1529 ms`, `1497 ms`, `1497 ms` (`WaitTime` up to `1663 ms`) | **`1,529 ms`** | `< 800 ms` (Release) / `< 1,000 ms` (Debug) | **FAIL (`FU-020` P1)** |
| **Hot Start** (`3` trials) | `117 ms`, `142 ms`, `88 ms` | **`117 ms`** | `< 150 ms` | **PASS** |

**Measured Contributors to `1,529 ms` Cold Start:**
1. Large unminified Debug DEX allocation (`71,437 KB` `.dex mmap` in `meminfo_idle.txt`) amplified by `androidx.compose.material:material-icons-extended` (`app/build.gradle.kts:57`) and Play Services Ads (`24.7.0`).
2. `InitializationProvider` eagerly starting **`WorkManagerInitializer`** and **`MobileAdsInitProvider`** on main process startup (`merged AndroidManifest.xml:203-255`, `FU-003`) before UI renders.
3. Synchronous snapshot / icon work early in startup lifecycle.
4. No custom Jetpack Compose Baseline Profile (`baseline-prof.txt`) verified in release measurements yet.

---

## 2. UI Rendering & Scroll Performance (`gfxinfo_nav_scroll.txt`)

Measured across active multi-tab navigation and 104-app/Insights scrolling:

| Metric (`gfxinfo`) | Measured Value | Interpretation |
|---|---|---|
| Total Frames Analyzed | **`364`** | Statistically clean nav/scroll sweep |
| Janky Frames | **`2` (`0.55%`)** | Low overall dropped frame count |
| 50th Percentile Frame Time | **`9 ms`** | Smooth typical frame (fits 90 Hz / 120 Hz budget lightly) |
| 90th Percentile Frame Time | **`25 ms`** | Occasional spikes above `16.6 ms` (60 Hz) / `8.3 ms` (120 Hz) |
| 95th Percentile Frame Time | **`38 ms`** | Visible micro-stutter on heavy tab transitions |
| 99th Percentile Frame Time | **`89 ms`** | Severe single-frame hitch (dialog open / 104-app load) |
| GPU 50th / 99th Percentile | **`4 ms` / `7 ms`** | GPU draw fast; bottlenecks are CPU main-thread composition/bitmaps |

**Root Cause of CPU Composition Spikes:** Loading unscaled `BitmapDrawable` icons synchronously or unbounded in `AppIconCache` (`UsageTracker.kt:34-61`), plus large initial lazy compositions when switching complex tabs (`BlockScreen`, `StatsScreen`).

---

## 3. Binary & Code Footprint Comparison

| Artifact / Metric | Debug Build | Release R8 Dry-Run | Gap / Recommendation |
|---|---|---|---|
| APK Size | `25,241,380 B` (~24.1 MiB) | `4,804,898 B` (~4.6 MiB) | R8 shrinks binary by **81%**, proving Compose/icons tree-shake cleanly; live Release benchmarking still required post-config |
| AAB Size | — | `9,305,361 B` (~8.9 MiB) | Clean sub-10 MB Play delivery size |
| Unused Resources (Lint) | `27 UnusedResources` | `27` (prior to shrinkResources) | Remove dead strings/resources (`FU-045`) and enable `isShrinkResources = true` verify check |

---

## 4. Prioritized Performance Action Items

1. Remove auto `MobileAdsInitProvider` and `WorkManagerInitializer` (`tools:node="remove"`, `FU-003`) from cold startup critical path.
2. Replace `AppIconCache` `ConcurrentHashMap` with bounded `LruCache` scaled cleanly to `96×96` (`FU-019`).
3. Measure Release R8 (`minifyEnabled = true`) cold start & `gfxinfo` on physical phone once `FU-001`..`FU-003` are fixed, and add Baseline Profile generation if Release cold start remains `> 800 ms`.
