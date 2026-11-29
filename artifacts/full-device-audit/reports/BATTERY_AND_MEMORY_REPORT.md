# Battery, Background Jobs & Memory Report — FocusUp V2.1 (`777a9a6`)

**Hardware Evidence Files (`artifacts/full-device-audit/logs/`):** `meminfo_idle.txt`, `meminfo_active_focus.txt`, `meminfo_active_blocking.txt`, `batterystats.txt` (Line `140` & `679`), `blocking_flicker_logcat.txt`.

---

## 1. Memory Profiling (`dumpsys meminfo com.stillfocus.app`)

| Measurement State | TOTAL PSS | Native Heap | Java / Dalvik | `.dex mmap` | Graphics | Objects (`Views` / `ViewRootImpl` / `AppContexts` / `Activities`) |
|---|---|---|---|---|---|---|
| **Idle (Main UI)** | **`192,945 KB`** (~188.4 MiB) | `27,708 KB` | `16,352 KB` Java (`5,828 KB` Dalvik alloc) | `71,437 KB` | `31,916 KB` | `Views: 7`, `ViewRootImpl: 1`, `AppContexts: 5`, `Activities: 1` |
| **Active Focus Timer** | **`190,631 KB`** (~186.2 MiB) | `32,204 KB` | — | — | — | `Views: 12` |
| **15-Tab Navigation Stress** | **`201,869 KB`** (~197.1 MiB) | — | — | — | — | Elevated icon/tab cache retention |
| **Active Blocking (`FU-001`)** | **`190,482 KB`** (~186.0 MiB) | — | — | — | — | **`Views: 104`**, **`ViewRootImpl: 7`**, **`AppContexts: 14`** |

### Key Memory Defects
1. **Debug Runtime Bloat + `AppIconCache` Leak (`FU-019`):**
   - `UsageTracker.kt:34-61` stores `BitmapDrawable.bitmap` without scaling down to `sizePx = 96` inside an unbounded `ConcurrentHashMap`. On devices with 200+ installed apps (`3 GB–4 GB` RAM budget phones), scrolling `Shield -> Apps` retains uncompressed launcher icons indefinitely.
   - `71.4 MB` `.dex mmap` stems from debug unminified `material-icons-extended` + `play-services-ads`.
2. **Window / Context Thrashing Under `FU-001` Blocking Flicker (`FU-047`):**
   - Under `FU-001`, `BlockingOverlay` attaches and tears down every ~1.2s, exploding `Views` (`7 -> 104`), `ViewRootImpl` (`1 -> 7`), and `AppContexts` (`5 -> 14`).
3. **Unwanted Transitive DB Footprint (`FU-003`):**
   - `meminfo_idle.txt:63-68` and `meminfo_active_blocking.txt:63-66` show **`androidx.work.workdb` (`96 KB`)** and **`com.google.android.datatransport.events` (`56 KB`)** despite 0 WorkManager features used in FocusUp source and `adult = false`.

---

## 2. Battery & Wake Lock Telemetry (`batterystats.txt`)

- **UID Summary (`batterystats.txt:140`):**
  - Estimated power use for `UID u0a116`: **`3.78 mAh` total** (`fg: 3.15 mAh` across `16m 43s 675ms`, `bg: 0.212 mAh` across `17ms`, `fgs: 0.0543 mAh` across `12s 921ms`, `cached: 0.366 mAh` across `4m 41s 850ms`).
  - WiFi network traffic: **`21.57 KB` rx / `10.11 KB` tx**, **`0 ms` WiFi scan** (confirming low baseline network chatter).
- **Spurious Background Wake Lock (`batterystats.txt:679`):**
  - Observed `Wake lock *job*r/com.stillfocus.app/com.google.android.datatransport.runtime.scheduling.jobscheduling.JobInfoSchedulerService` scheduled by Play Services / AdMob DataTransport telemetry despite offline `adult = false` configuration (`FU-003`).
- **Accessibility Tick Cost (`FocusAccessibility`):**
  - `ACTIVE_TICK_MS` (`1,200 ms`) is reasonably light when idle, **except** during `FU-001` strobe loops (`20:37:00.599 -> 20:37:06.729`: 6 SurfaceFlinger tear-down/recreate passes in 6s, draining display + SurfaceFlinger + Accessibility IPC battery).

---

## 3. OEM Background Survival (`FU-004`, `FU-PLAT-01`)

- Infinix NOTE 50X 5G XOS telemetry shows **`POPUP_BLOCK: deny`**, **`ACCESS_RESTRICTED_SETTINGS` sideload lock**, **`Usf_Hiber` freezing**, and **2 prior `DEAD ConnectionRecord`** events before `FocusAccessibility` settled (`task-2685`).
- Removing `WorkManagerInitializer` / `DataTransport` scheduling, fixing `FU-001` overlay stability, bounding `AppIconCache` to an `LruCache`, and adding exact-alarm/battery guidance (`FU-010`, `FU-004`) will simultaneously cut RAM, wake locks, and user-facing service drops.
