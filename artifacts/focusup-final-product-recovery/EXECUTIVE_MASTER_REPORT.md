# FocusUp — Final Product Recovery, Engineering Architecture & UX Transformation Report

**Date:** `2026-12-02`  
**Authoritative Workspace:** `C:\Users\aamir\FocusUp` (Git `main`, preserved history, remote `https://github.com/AamirSuhailKhan/MindWillow.git`)  
**Package / Versioning:** `com.stillfocus.app` · `versionName = "2.3.0"` · `versionCode = 4` · SQLite `v9` · Backup `schema = 6`  
**Hardware Status:** **`DEVICE_UNVERIFIED`** (`adb devices -l` empty — no Infinix NOTE 50X 5G connected over Wireless ADB during this recovery build)  
**Unavailable Inputs:** `fake updated.pdf` and `app image.pdf` were not present on disk (`UNAVAILABLE` — addressed via comprehensive owner-reported failure checklist from prompt + baseline inspection)  
**Baseline Archive:** `C:\Users\aamir\FocusUp\MindWillow-Latest-Broken-Baseline.zip` (`1,146,216` bytes, SHA-256 `cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`)

---

## 1. Executive Summary of Engineering Recovery

This recovery pass eliminated the core reliability, enforcement, database-ordering, lock-contention, reactive-UI, and visual-depth defects found after `387f8e1` while maintaining strict package identity (`com.stillfocus.app`), signing continuity, zero data wipe, `₹0` extra spend inside the `₹2,500` ceiling, and zero fabricated features or test results.

### What Was Diagnosed & Repaired in Code (`2026-12-02`)
1. **P0 App Blocking & `TimedAppBlock` Lifecycle (`LivingGardenPolicy.kt`, `ModeEngine.kt`, `Store.kt`, `FocusAccessibility.kt`):**
   - Added standalone `TimedAppBlock` with independent `FocusClock` countdown or `null` ("Until turned off") persistence via `Store.readTimedAppBlock()` / `setTimedAppBlockSync()` / `clearTimedAppBlockSync()`.
   - Reordered `ModePolicyEngine.evaluate()`: `TimedAppBlock` executes ahead of adult `emergencyBypassUntilElapsed`, carries `enforceWithoutEmergency = true`, and shields protected OEM/system packages safely.
   - Added non-starving `windowEvaluationQueued`, trailing `CONTENT_SCAN_DEBOUNCE_MS` scheduling, `lastWindowStatePkg` splash/OpenGL window fallback (`hasRootlessAppWindow`) for games such as `com.JindoBlu.FourPlayers`, and cleared `AppRuntimeState.isMainActivityForeground` immediately in `onActivityPaused` (when not rotating).
   - Preserved Infinix XOS `NotificationShade >= 35%` height suspension cleanly without adding invalid `win.isFocused || win.isActive` requirements.
   - Added sanitized RAM ring buffer `BlockingDiagnosticLog` (`MAX_ENTRIES = 50`, zero window text or PII).
2. **P0 YouTube Study Enforcement (`YouTubeAndBrowser.kt`, `FocusAccessibility.kt`):**
   - Stopped inline Home/Search autoplay previews (`player_view` / `watch_player` without `WATCH_CONTAINER_IDS` = `watch_panel`/`watch_list`/`next_gen_watch_layout`) from masquerading as full `WATCH_VIDEO` playback while preserving approved `CHANNEL_OR_PLAYLIST` pages (`collapsing_header_container`, `tabs_bar_view`) even alongside bottom `pivot_bar` + miniplayer.
   - Added native `FAST_ANCHOR_IDS` C++-backed lookup (`findAccessibilityNodeInfosByViewId`) and `collectSelectedPivotNavTokens` (`isSelected` / `"selected"`) inside `FocusAccessibility.kt`.
3. **P0 Mode Ordering & Template Session Identity (`Store.kt`, `LocaleHelper.kt`):**
   - Upgraded SQLite schema **`v8 -> v9`** with `modes.display_order` (auto-healing previously scrambled rows to canonical `ModeCatalog.defaultOrderFor(id)` and ordering `custom_*` rows at `1000+`) and `active_mode.session_label`.
   - Replaced destructive `CONFLICT_REPLACE` mutations on `modes` across save/preset-update/reset/restore with `upsertModePreservingOrderLocked` (`db.update`).
   - Added shared `LocaleHelper.resolveActiveLabel(...)` so template names (e.g. `"Morning Study"`) appear accurately across Home, Focus, Mini-Strip, Shield, Floating Pill, Quick Tile, Ongoing Notification, and Home Widget, while separating future-scoped `Group Study` out of the 24 operational modes list in `ModesScreen.kt`.
4. **P0 ANR Lock Contention & Icon Caching (`Store.kt`, `UsageTracker.kt`, `FocusComponents.kt`, `StatsScreen.kt`, `KidsAndParentScreen.kt`):**
   - Moved `FocusWidgetProvider.updateAll`, `FocusScheduler.syncOngoingSessionNotification`, and `TileService.requestListeningState` outside `Store`'s `@Synchronized emitSnapshot()` monitor via `syncExternalSurfacesAsync(snap)`.
   - Added `AppIconCache.getCachedBitmap()` + `suspend fun loadBitmap()` so scrollable app rows never invoke `PackageManager.getApplicationIcon` synchronously on the UI thread.
5. **P1 Reactive UI, Insights Accuracy & 3-Step `Block Apps` (`GardenQuickBlock.kt`, `BlockScreen.kt`, `StatsScreen.kt`, `PlanScreen.kt`, `MoreScreen.kt`, `app/build.gradle.kts`):**
   - Replaced `"Focus time (today)"` 7-day history leakage with today's 4 real time-of-day blocks (`Morning`, `Afternoon`, `Evening`, `Night`).
   - Preserved DB accuracy for sub-minute canceled sessions while adding honest `Xs` formatting (`duration_seconds_fmt`) + toggle (`Hide canceled sessions under 1 min`) in Session History.
   - Fixed `PlanScreen` subject reset bug using `rememberSaveable`, `pendingAddedSubject`, `ImeAction.Done`, and synced `addSubject(clean)` selection cleanly across Tasks, Chapters, and Exams.
   - Built **3-Step `Block Apps`** (`GardenQuickBlockSection`) with real app categories, `15m..120m` + `"Until turned off"` + `"Custom"` minutes, single dominant CTA (`Block N apps for ...`), active vs saved-rules separation, and Caregiver PIN guard.
   - Exposed `BuildConfig.BUILD_COMMIT` + `BUILD_TIME_UTC` + schema `v9` + buffered diagnostics count in Debug Settings (`MoreScreen.kt`).
6. **Botanical Living Sanctuary Design & 8 Live Growing Plant Species (`Theme.kt`, `LivingGarden.kt`, `GardenShieldArt.kt`, `BlockingOverlay.kt`, `FocusScreen.kt`):**
   - Documented 3 visual directions (`focusup_creative_directions.md`) and harmonized Google Stitch `mindful_sanctuary` tokens (`#fafaf4`, `#234c3a`, `#c9ebce`, `#e8cb91`, `#cedfea`, `#d9cdeb`, `#14251e` Night Canopy dark mode).
   - Built `PlantSpeciesArtwork` supporting **8 distinct species** (Sunflower, Daisy, Lavender, Tulip, Fern, Bonsai, Jade Succulent, Cherry Blossom) driven strictly by authoritative `LivingPlantGrowth.fraction(...)`, plus `LivingGardenSanctuaryCard` terraced hillside scene displaying real earned focus sessions (never cloned pots or fake sessions), and `GardenShieldArtView` native Canvas headers on `BlockingOverlay`.

---

## 2. Automated Verification Evidence (`2026-12-02`)

| Gate | Command | Exact Result |
|---|---|---|
| Core Suite (`:core:test`) | `.\gradlew.bat :core:test --no-daemon --console=plain` | **`52 / 52` PASSED** (`0` fail, `0` skipped, `13` suites) |
| App Tests (`adfreeDebug`) | `.\gradlew.bat :app:testAdfreeDebugUnitTest --no-daemon --console=plain` | **`23 / 23` PASSED** (`0` fail, `0` skipped, `4` suites) |
| App Tests (`monetizedDebug`) | `.\gradlew.bat :app:testMonetizedDebugUnitTest --no-daemon --console=plain` | **`23 / 23` PASSED** (`0` fail, `0` skipped, `4` suites) |
| Android Lint (`adfreeDebug` & `monetizedDebug`) | `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug` | **`0` Errors · `11` Warnings** (`8` dependency advisories + `2` `RtlHardcoded` + `1` `LocalContextResourcesRead`) |
| Cloudflare Worker Suite | `node --test backend\test\*.test.mjs` | **`10 / 10` PASSED** (`342.1913 ms`, `0` fail) |
| `adfreeDebug` APK | `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | `22,240,737` bytes · SHA-256 `f72cbcc513ec4916ff0b1bf09197af544b19f8c9b44f46b09030ebc1858f9623` · `ad_work_dex=0` |
| `monetizedDebug` APK | `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,232,598` bytes · SHA-256 `59a408c55e78efd5805e456ffb79c0a234b9050299e4ba8a9b64bf465856fc35` |
| `adfreeRelease` R8 APK | `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,223,302` bytes · SHA-256 `0dd7230ee6b1b6ba6247eb9a38b10a7ab23e068e3f90d17d8f3d9702ac7ef1b1` · `ad_work_dex=0` |
| EN / HI Parity | `values/strings.xml` vs `values-hi/strings.xml` | `790` strings + `34` plurals matched 100% |

---

## 3. Honest Regain / Rewise Competitive Position (Evidence-Only)

*(No synthetic `/10` scores or unmeasured hardware latency claims.)*
- **Verified FocusUp Strengths (`adfree` & Offline-First):** Zero forced account login, zero ad SDKs/trackers in `adfree`, free full access to `24` local focus modes, `TimedAppBlock`, Shorts/Reels/Browser filters, YouTube Study channel allowlists, interactive Study Planner + Timetable, EN/HI bilingual parity (`790` strings + `34` plurals), 8 live botanical plant species & scenic Living Garden, and Kids/Caregiver PIN + Keystore isolation (`SecureVault`).
- **Measured / Observed Regain Advantages (`ai.regainapp` / `com.reewise.app` public benchmarks):** Live multiplayer Focus Rooms, weekly social leagues/friend nudges, mascot character flow (`Rega`), Play/App Store multi-million install maturity, and iOS companion (`FamilyControls`) — plus Regain includes optional `NotificationListenerService` notification muting (`FocusUp` presently uses system Auto-DND and intentionally defers `group_study` / iOS under the `₹2,500` cost ceiling).
- **Required Hardware Verification Before Claiming Runtime Superiority:** Re-connect Infinix NOTE 50X 5G over Wireless ADB (`adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk`), execute `TimedAppBlock` (`FourPlayers` 20x reopen), YouTube `HOME_FEED` vs `@khanacademy`, SQLite `v8 -> v9` upgrade migration, and live frame/latency profiling (`adb shell dumpsys gfxinfo`).
