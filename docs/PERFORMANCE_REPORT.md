# Performance, APK Size & Memory Report — FocusUp V2.3.0 (`versionCode = 4`)

## 1. Verified Build Footprint Comparison (Windows 11, JDK 17, API 36)

| Build Artifact | Baseline (`777a9a6`) | Stage C (`55b2955`) | Stage D (`7925009`) | Stage E V2.3.0 (`ec51501`) | Delta vs `777a9a6` |
|---|---|---|---|---|---|
| **`adfreeDebug` (Default)** | `25,241,380` B | `20,915,785` B | `21,844,062` B | **`21,969,753` B** | **`-3,271,627` B (`-13.0%`)** |
| **`monetizedDebug`** | N/A | `24,877,806` B | N/A | **`25,961,618` B** | Adult Billing/UMP/Ads variant |
| **`adfreeRelease` (R8 unsigned)** | N/A | `2,980,326` B | N/A | **`3,037,218` B** | R8 + resource shrunk test build |
| **Code/Resource Lint Warnings** | `27` `UnusedResources` | `0` | `0` | **`0`** (`8` dep notices only) | Zero `UnusedResources` / `PluralsCandidate` |

---

## 2. Physical Device Telemetry (`Infinix X6857B`, Android `16` / API `36`)

| Metric | Baseline (`777a9a6`) | Stage C (`55b2955`) | Stage E V2.3.0 (`ec51501`) | Scope Notes |
|---|---|---|---|---|
| **Cold Start (`am start -W`)** | `2,780 ms` initial (`1,529 ms` median) | `795 ms` median (`789.4 ms` mean) | **`1,014 ms` `TotalTime`** (`1,022 ms` `WaitTime`) | Measured on `adfreeDebug` `2.3.0` |
| **Hot Start (`am start -W`)** | `139 ms` | Recorded improved | **`91 ms` `TotalTime`** (`95 ms` `WaitTime`) | `-34.5%` vs baseline |
| **Memory (`dumpsys meminfo`)** | `179,582 KB` settled (`192.9 MB` peak) | `172.7 MB` idle (`140.7 MB` post-stress) | **`250,490 KB` `TOTAL PSS`** (`392,038 KB` RSS, `155 KB` Swap) | Captured right after loading 104-app Shield picker (`6 MB` `AppIconCache` active) |
| **Rendering (`dumpsys gfxinfo`)** | `546` frames (`3.85%` janky) | Not sampled separately | **`148` frames, `9` janky (`6.08%`)** (`90th=89ms`, `95th=97ms`, `99th=250ms`) | Heavy Shield app-list compositing window (`148` frames) |

Full detail and methodology in [BEFORE_AFTER_PERFORMANCE_REPORT.md](../artifacts/stage-e-release-candidate/reports/BEFORE_AFTER_PERFORMANCE_REPORT.md).
