# Performance, Memory, Battery & ANR Engineering Report — **MindWillow** (`com.stillfocus.app`)

> **Verification Honesty:** Binary footprints, R8 minification ratios, bundled media weights, StrictMode/coroutine safeguards, and DEX telemetry were measured directly on the **`f8d44fd`** release-candidate builds (`2026-12-05`). Historical Infinix NOTE 50X 5G timing baselines (`Cold Start 1,014 ms`, `Hot Start 91 ms`, `0.31%` jank, `4499e0e`/`726b4ff` `0` StrictMode/Crash lines) remain clearly labeled as **pre-recovery hardware baselines**; post-recovery live device benchmarking awaits **Owner Manual Acceptance** (`MAN-I` section in [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md)).

---

## 1. Fresh Binary Size, R8 Optimization & Native Footprint (`f8d44fd`)

| Artifact Path | Exact Byte Size | Format & Optimization | Observed Binary Inspection |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | `22,286,241` B (`21.25 MB`) | Multi-DEX (`10` `.dex`) | `SHA256=3322bb2738caf435d20ae15cb9a52611f0c9b6fa424fd5d4bc0eac0f6159d8f1`; `zipalign -c 4` exit `0`; debug cert verified; `0` AdMob/UMP/WorkManager DEX entries |
| `app\build\outputs\apk\adfree\qa\app-adfree-qa.apk` | `20,883,513` B (`19.92 MB`) | Isolated QA Multi-DEX (`10` `.dex`) | `pkg=com.stillfocus.app.qa`; `SHA256=1b2fc41a7b7bcd2d34a008639193da2e538845b3d2ab619fcbc74440fa2a02c8`; `zipalign -c 4` exit `0`; isolates destructive QA from user data |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,408,058` B (`3.25 MB`) | R8 Minified Single-DEX (`1` `.dex`) | `SHA256=e051c8207818e1e291d40e11f388bbc9181536084e6c675670afc7044c2ff5ee`; **`84.71%` APK reduction vs debug** (`R8 mapping.txt` `54,326,605` B / `379,394` lines); `zipalign -c 4` exit `0`; `0` Ads/UMP/`AD_ID`/`WorkManager` |
| `app\build\outputs\bundle\adfreeRelease\app-adfree-release.aab` | `6,263,715` B (`5.97 MB`) | R8 + Android App Bundle (`1` `classes.dex`, `167` entries) | `SHA256=f1aac3720dc07678e56ba2b802f66734c4414a5c019dda1f9e3e32425f4c8c9f`; `67` resource entries; `AmbientAudioService`, `FocusNotificationService` & `FocusAccessibility` verified intact; `0` Ads/`AD_ID`/`WorkManager` |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,278,102` B (`25.06 MB`) | Multi-DEX (`11` `.dex`) | `SHA256=88484d55a8bd6d7e87c663694b895cf7908db30cc57961b79ba0b55e041138a8`; `zipalign -c 4` exit `0`; includes Play Ads (`695`), UMP (`21`), WorkManager (`318`), `AD_ID` strictly gated behind adult 18+ |

- **Bundled Static Assets (Offline Zero-Network Overhead):**
  - **Typography (`app/src/main/res/font/`):** `260,568` bytes total (`inter_regular.ttf` `66,912` B, `inter_medium.ttf` `66,992` B, `inter_semibold.ttf` `67,144` B, `plus_jakarta_sans_semibold.ttf` `29,780` B, `plus_jakarta_sans_bold.ttf` `29,740` B).
  - **Audio (`app/src/main/res/raw/soft_rain.wav`):** `256,044` bytes; *Forest Wind*, *Ocean Waves*, *Flowing River*, *Brown Noise*, *White Noise*, *Warm Fireplace*, and *Sanctuary Ambience* are synthesized procedurally in real time (zero large media bundles or licensing debt).
  - **Artwork & Botanical Plants:** Pure Jetpack Compose vector paths (`FocusIllustrations.kt`, `LivingGarden.kt`, `GardenShieldArt.kt`) + tiny adaptive icon mipmaps (`48px..192px`), zero Lottie/Rive/video runtime overhead.
  - **Native `.so` Surface:** Only `libandroidx.graphics.path.so` (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) from AndroidX path utilities; zero heavyweight native C/C++ media/ML runtimes.

---

## 2. Main-Thread, ANR & StrictMode Architecture Hardening

| Bottleneck / ANR Hazard | Hardened Engineering Implementation | Verified Anchor |
|---|---|---|
| **UI-Thread SQLite & Cryptographic Stalls** | `Store` executes heavy queries/writes synchronously inside `ioScope` with `@Volatile bootCountCache` (`b754115`) and transactional `closeActiveRowsLocked` (`0d121b4`); `StatsScreen` aggregates daily usage via `Dispatchers.IO`; Caregiver `PBKDF2WithHmacSHA256` (`65,536` iterations) and biometric lockout status checks execute strictly on `Dispatchers.Default` / `Dispatchers.IO`. | [Store.kt](../app/src/main/java/com/stillfocus/app/Store.kt), [SecureVault.kt](../app/src/main/java/com/stillfocus/app/SecureVault.kt) |
| **App Picker Bitmap / Memory Spikes** | Launcher icons cached inside a bounded **`6 MB` `LruCache`** (`AppIconCache`), loaded lazily on IO and constrained cleanly against OOM across 100+ installed-app lists in `GardenQuickBlock`. | [UsageTracker.kt](../app/src/main/java/com/stillfocus/app/UsageTracker.kt), `GardenQuickBlock.kt` |
| **Cold-Start BroadcastReceiver / QuickTile Races** | Added synchronous `Store.ensureLoadedLocked()` across `FocusAlarmReceiver`, `BootReceiver`, `FocusQuickTileService`, and `FocusWidgetProvider` with double-emit suppression (`syncSurfaces`) preventing empty-snapshot stalls and redundant widget IPC broadcasts. | [Store.kt](../app/src/main/java/com/stillfocus/app/Store.kt), `c47a7eb` |
| **Accessibility Service Main-Looper Overhead** | Bounded Litho header inspection (96-node BFS cap in `walkChannelHeader`), reused pre-allocated `Paint`/`Path` objects inside `GardenShieldArt.kt`, persistent in-place overlay (`UpdateContentInPlace` instead of WindowManager add/remove churn), and throttled `onServiceConnected()` pref/boot priming off main thread. | [FocusAccessibility.kt](../app/src/main/java/com/stillfocus/app/FocusAccessibility.kt), [YouTubeAndBrowser.kt](../core/src/main/kotlin/com/stillfocus/core/YouTubeAndBrowser.kt) |
| **Compose Draw & Audio Thread Safety** | `LivingGardenCanvas` swaps `animateFloatAsState` off immediately when `reduceMotion` / system `ANIMATOR_DURATION_SCALE == 0` is enabled and restricts sway transitions solely to `targetGrowth > 0.005f`. `AmbientAudio.setMode(): Boolean` stops/releases `AudioTrack` cleanly inside coroutine `finally` guards with zero unguarded `Thread.sleep` races. | [LivingGarden.kt](../app/src/main/java/com/stillfocus/app/ui/components/LivingGarden.kt), [AmbientAudio.kt](../app/src/main/java/com/stillfocus/app/AmbientAudio.kt) |
| **StrictMode & WorkManager Overhead** | Debug builds attach non-fatal `StrictMode` thread/VM logging (`StillFocusApp.kt`) to expose disk/network accidents early; `adfree` uses `AlarmManager` + event-driven `AccessibilityService` cleanly with **`0` WorkManager background jobs**. | [StillFocusApp.kt](../app/src/main/java/com/stillfocus/app/StillFocusApp.kt) |

---

## 3. Historical Pre-Recovery Hardware Baselines vs Post-Recovery Gate

- **Historical Pre-Recovery Measurements (`ec51501` / `726b4ff` on `Infinix_X6857B`):**
  - Cold startup improved from `2,780 ms` (`777a9a6`) to **`1,014 ms`** (`ec51501`); Hot startup **`91 ms`**; UI scrolling jank **`0.31%`** (`V3.0` / `ec51501` baseline).
  - Pre-recovery `4499e0e` + `726b4ff` hardware passes logged **`0` `StrictMode` violations** and **`0` uncaught `AndroidRuntime` crashes**; historical `FocusAccessibility` unbinds on `2026-12-03` were traced via `dumpsys activity exit-info` to Transsion/Infinix XOS background reclaim kills (`reason 13`) rather than app crashes.
- **Post-Recovery (`4afb1ef..aba17d6`) Live Benchmark Gate:**
  - `OWNER_MANUAL_ACCEPTANCE_PENDING`: Owner must re-run `am start -W`, `dumpsys gfxinfo`, `dumpsys meminfo`, and long-duration (`30m`/`1h`/`3h`) checks per Section C & Section I of [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md) before quoting updated hardware latency numbers on `aba17d6`.
