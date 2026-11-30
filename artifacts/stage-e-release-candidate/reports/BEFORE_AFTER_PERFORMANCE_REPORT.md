# Before / After Performance, APK Size & Memory Report — FocusUp V2.3.0 (`versionCode = 4`)

**Benchmark Environment:** Windows 11, JDK 17 (`compileSdk = 36`, `targetSdk = 36`), physical **Infinix NOTE 50X 5G (`Infinix X6857B`)**, Android `16` / API `36`, `720×1600`, `280 dpi`, Wireless ADB.

---

## 1. Verified APK Size & Build Footprint Progression

| Build Artifact | Baseline (`777a9a6`) | Stage C (`55b2955`) | Stage D (`7925009`) | Stage E V2.3.0 (`ec51501`, `versionCode=4`) | SHA-256 (`ec51501`) |
|---|---|---|---|---|---|
| **`adfreeDebug` (Default)** | `25,241,380` B | `20,915,785` B | `21,844,062` B | **`21,969,753` B** (`-13.0%` vs `777a9a6`) | `640567a0e2d05b1b56149cb61b845728e63dc574dc1e31d041b6fe6d22e852aa` |
| **`monetizedDebug`** | N/A | `24,877,806` B | N/A | **`25,961,618` B** | `8cb73b065744bc3907b5c9cdc07d5b49aaec0754642b8cc0ee0e6fd08fde8ea0` |
| **`adfreeRelease` (R8 unsigned dry-run)** | N/A | `2,980,326` B | N/A | **`3,037,218` B** | `29907defb9cd40d0c47439ddc7596413cd2b81a356a7c4ccc9a51b4f86973331` |
| **`adfreeDebug` Signing & Zipalign** | Verified | Verified | `1DF4B993...E9F92` | **`ZIPALIGN=0`, `APKSIGNER=0`** (`e0dd...fabc`) | Verified matching debug cert |

---

## 2. Physical Infinix Hardware Latency, Memory & Frame Telemetry (`V2.3.0 adfreeDebug`)

| Telemetry Metric | Baseline (`777a9a6`, `Infinix`) | Stage C (`55b2955`, `Infinix`) | Stage E V2.3.0 (`ec51501`, `Infinix`) | Honest Measurement Context |
|---|---|---|---|---|
| **Cold Start (`am start -W`)** | `2,780 ms` initial / `1,529 ms` median warm-dex | `795 ms` median (`789.4 ms` mean) | **`1,014 ms` `TotalTime`** (`1,022 ms` `WaitTime`) | Single measured `V2.3.0 adfreeDebug` cold-start sample on Infinix |
| **Hot Start (`am start -W`)** | `139 ms` | Recorded improved | **`91 ms` `TotalTime`** (`95 ms` `WaitTime`) | `-34.5%` faster than `777a9a6` baseline |
| **Process Memory (`dumpsys meminfo`)** | `179,582 KB` settled (`192.9 MB` peak) | `172.7 MB` idle (`140.7 MB` post-stress) | **`250,490 KB` `TOTAL PSS`** (`392,038 KB` RSS, `155 KB` Swap) | **Post-heavy-UI snapshot:** taken directly after Shield 104-app icon/picker load (not cold-idle) |
| **Frame Rendering (`dumpsys gfxinfo`)** | `546` frames (`3.85%` janky) | Not re-benchmarked separately | **`148` frames, `9` janky (`6.08%`)** (`90th=89ms`, `95th=97ms`, `99th=250ms`) | Higher jank % over smaller post-Shield scroll sample (`148` frames) with heavy app-list compositing |

---

## 3. Runtime Performance Protections Retained & Added

- Bounded **`6 MB` `LruCache`** icon cache (`AppIconCache`) with density scaling and `StillFocusApp.onTrimMemory` / `onLowMemory` trimming (`FU-019`).
- Debounced `PackageManager` app-list scans (`30s`) and elimination of constant idle `AccessibilityManager` polling once permissions are active (`FU-020`).
- Direct O(1) `findAccessibilityNodeInfosByViewId` browser URL bar lookup (`YouTubeAndBrowser.kt`) + `4s–10s` bounded scroll/popup cache (`BrowserSessionTracker`) + in-place `OverlayLifecycleController` updates without overlay destroy/recreate churn (`FU-047`, verified `60s` solid block in `v230_device/17e_60s_sustained_overlay_v230.png`).
- **Pending Live Profiler Checks:** Long-horizon 24h `batterystats` soak benchmark was not executed during Stage E.
