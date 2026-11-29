# FocusUp Full Device Audit (Stage A Baseline — Commit `777a9a6`)

**Date:** 2026-11-29
**Repository:** `C:\Users\aamir\FocusUp` (`HEAD = 777a9a6`, clean diff — zero code modifications during Stage A/B)
**Application:** FocusUp (`com.stillfocus.app`, `versionCode = 2`, `versionName = 2.1.0`, `minSdk = 26`, `targetSdk = 36`, Debug APK `25,241,380 B` signed `v2` by `CN=Android Debug`)
**Physical Hardware:** Infinix NOTE 50X 5G (`Infinix X6857B`, Android 16 / API 36, `arm64-v8a`, `720×1600`, `280 dpi`, 60/90/120 Hz, status-bar cutout `Rect(0, 74 - 0, 0)`) via Wireless ADB
**Evidence Corpus:** `80` device PNG screenshots + matching XML hierarchies (`artifacts/full-device-audit/baseline/screenshots/` & `logs/`), hardware `meminfo` / `gfxinfo` / `batterystats` / `logcat` traces, clean Gradle & Node test runs, and 100% source inspection.

---

## 1. Executive Verdict

**Launch Verdict: NOT READY FOR COMMERCIAL LAUNCH (`NO-GO`).**

FocusUp V2.1 ("Organic Sanctuary" commits `a09d43a`, `3099446`, `777a9a6`) establishes strong foundational architecture (`core` pure Kotlin policy engine, SQLite v5 WAL database, PBKDF2 + Android Keystore `SecureVault`, offline-first study tools, zero-ads child isolation logic, and a warm visual palette), with **all 31 automated JVM/Node tests passing**.

However, real physical-device verification on the Infinix NOTE 50X 5G exposed **4 P0 release-stopping blockers** and **22 P1 high-severity defects** that prevent shipping today:
1. **`FU-001` (P0) — Live Blocking Overlay Flicker Loop:** Once `FocusAccessibility` is enabled on Android 16, `BlockingOverlay` attaches without `FLAG_NOT_FOCUSABLE`. On the very next accessibility/tick pass (~950 ms), `FocusAccessibility.kt:255` reads `rootInActiveWindow?.packageName == packageName` and calls `removeOverlay()` on its own overlay, destroying and re-creating a fresh overlay every ~1.2 s (`blocking_flicker_logcat.txt`, `chrome_domain_block_logcat.txt`, `brave_domain_block_logcat.txt`, `19a_blocking_overlay.png`). Users can tap into blocked apps during the ~200 ms gaps every second, 5-second Mindful Pause countdowns reset before completion, and `ViewRootImpl` / `SurfaceFlinger` thrashing drains CPU/battery.
2. **`FU-002` (P0) — Strict Commitment Bypass:** Tapping any favourite mode tile on `ModesScreen.kt:436` invokes `Store.kt:754-758` (`startModeLocked`), which calls `finishActiveModeLocked(complete = false)` without checking `SessionExitPolicy` (`STRICT_EXIT_DELAY_MS`), terminating active strict sessions in 0 seconds.
3. **`FU-003` (P0) — AdMob / Play Services / WorkManager Merged Into Child-Eligible Binary:** `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml:85-90, 203-246` merges `AD_ID`, `ACCESS_ADSERVICES_*`, `MobileAdsInitProvider`, and `WorkManagerInitializer`, writing `androidx.work.workdb` (`96 KB`), `com.google.android.datatransport.events` (`56 KB`), and scheduling `JobInfoSchedulerService` wake-lock jobs (`batterystats.txt:679`) even while `adult = false`.
4. **`FU-004` (P0) — Android 16 Restricted Settings & Infinix `POPUP_BLOCK: deny` Onboarding Gap:** Sideloaded installs hit `ACCESS_RESTRICTED_SETTINGS: default; rejectTime=...` and OEM `POPUP_BLOCK: deny` (`appops`), plus background `FocusAccessibility` rebinds (`ServiceRecord createTime=-32s`), without guided OS troubleshooting inside the app.

Beyond P0s, physical inspection revealed missing `POST_NOTIFICATIONS` permission request (`importance=NONE` / `granted=false`), clipped/off-screen `Start focusing` CTA (`03_focus_idle.png`, `12b_dark_focus.png`), cool lilac Material 3 dialogs (`Theme.kt:105-157`), broken active Shield switch (`BlockScreen.kt:204-207`), IME BottomBar overlap hiding `Save domains`, Ambient Sound dying on `onStop()`, `Reading Mode` locking phones missing Kindle/Books/Adobe, `2.0x` font wrapping/clipping, missing Landscape navigation rails, Hindi English leaks, and unresolved backend/legal external setup (`API_URL`, AdMob, Play Console, website placeholders).

---

## 2. Clean Baseline Verification Matrix (`HEAD = 777a9a6`)

| Check | Command / Source | Result Observed |
|---|---|---|
| `:core:test` (`RulesTest` 7, `ModeAndSafetyTest` 6) | `.\gradlew.bat :core:test :app:testDebugUnitTest --console=plain` | **13/13 PASSED** (`0` fail/err/skip) |
| `:app:testDebugUnitTest` (`AppLogicTest` 11) | Same Gradle invocation | **11/11 PASSED** (`0` fail/err/skip) |
| Backend Worker Tests | `node --test backend/test/*.test.mjs` | **7/7 PASSED** (`282.36ms`) |
| `:app:lintDebug` & `:app:lintRelease` | `app/build/reports/lint-results-debug.xml` | **0 Errors, 46 Warnings** (`1` AGP, `7` GradleDep, `10` PluralsCandidate, `27` UnusedResources, `1` ClickableViewAccessibility) |
| Debug APK Signing & Zipalign | `apksigner` / `aapt2` on `app-debug.apk` (`25,241,380 B`) | `v2` verified (`CN=Android Debug`, `minSdk 26`, `targetSdk 36`) |
| Release R8 Dry Run | `:app:assembleRelease`, `:app:bundleRelease` (temp flags) | R8 minify passed (`4,804,898 B` unsigned APK, `9,305,361 B` AAB) |
| Database & User Data Preservation | `adb install -r` upgrade `versionCode 1 -> 2` | `stillfocus.db` (`143,360 B -> 147,456 B`), `settings.xml`, `stillfocus_vault.xml` intact |
| Crash & ANR Check (All Device Runs) | `logcat` + on-device monkey/nav runs | **0** `com.stillfocus.app` crashes / ANRs |

---

## 3. Top Hardware Findings by Area

| Domain | Verified Pass | Critical Gaps Exposed |
|---|---|---|
| **Modes & Home (`01..02c`, `18k`)** | Greeting hero, custom mode creation, Search/Category chips | `"YouTube Stu..."` truncates; `Kids Mode` missing subtitle offsets title; `"All 25 Modes"` vs 24 promise; `Reading` locks phone; `Gaming Detox` misses installed games |
| **Focus Timer & Stopwatch (`03..04`, `18d..18l`)** | Ring animation, Strict 10s dialog, `am kill` survival, Pomodoro tab UI | `Start focusing` pushed off-screen; Stopwatch & 25m show `"Study Mode"`; Audio stops in `onStop()`; No notification permission/ongoing alert; Exact alarms unused |
| **Digital Shield & Blocking (`05..06d`, `19`, `19a`)** | `Blocked (1)` tracked `FourPlayers`, Chrome/Brave `url_bar` & `Shorts` triggered overlay, `1m today · 2 opens` tracked | **P0 1.2s overlay self-destruct strobe loop**; Shield active toggle opens Onboarding Disclosure; `Schedules` row dead; IG Reels URL missed; Empty YT allowlist leaves videos unblocked; IME crushes `Save domains` |
| **Plan & Timetable (`07..07e`, `17a..17g`)** | Tasks CRUD, DatePicker, TimePicker, exam countdown, local timetable math | Contradictory `"above"` hint; `"1 blocks"` grammar bug; `Chapters` + `"Deterministic Daily Timetable"` clutter Today; Timetable reasons hardcoded English |
| **Insights & Garden (`08..09`, `13e`, `15h`)** | Real SQLite stats, 7d/30d switch, share intent, adult-gated completion card | Redundant Settings links (chips + gear + row); Dead non-clickable Garden/History rows; Blank Stage 1 Seed art; `"sessions"`/`"m"`/`"h"` leak in Hindi; `2.0x` chart X-clipping |
| **Kids Safety, Parent & Monetization** | PIN PBKDF2 + Lockout + Recovery + Bio; Child/Unknown hides ads & billing | `ParentAreaContent` loses unlock on subtab switch; Post-PIN Kids/Adult live UI gated behind personal PIN; `AD_ID`/WorkManager merged in manifest; `spends<=180` mismatches app `720` |

---

## 4. Stage A Complete Hardware Coverage & Unverified Gates

- **Executed Live on Hardware:** Cold/Hot start, `meminfo` (Idle / Active Focus / 15-Tab Nav / Active Blocking), `gfxinfo`, `batterystats`, English Light/Dark, Hindi Light/Dark, Font Scaling (`1.3x`, `1.5x`, `2.0x`), Portrait & Landscape (`1600×720`), Planner CRUD + Timetable + Cleanup, Focus Countdown/Pause/Strict-10s/Stopwatch/Process-Death (`am kill`), Accessibility Service Bound (`19_shield_bound.png`), App Block (`com.JindoBlu.FourPlayers`), YouTube Shorts (`youtube_study`), Instagram Reels (`shorts=true`), Chrome & Brave (`url_bar` on `example.org`).
- **Honest Unverified / Blocked Hardware Items:**
  - `Kids Mode` & `Adult 18+ Plus` live screens (correctly PIN-protected behind user's personal Parent PIN; never bypassed).
  - `Floating Timer Pill` live drag, manual `Quick Settings Tile` shade toggle, `Home Widget` launcher tap, and `Supervised TalkBack` swipe traversal (Wireless ADB endpoint timed out at `20:49` before the final toggle batch; `com.google.android.marvin.talkback`, `FocusWidgetProvider` `id=379`, and `FocusQuickTileService` verified registered/installed via `pm`/`dumpsys`).
  - Physical phone reboot (`adb reboot`) deferred to avoid dropping Wireless Debugging without user readiness.

---

## 5. Recommended Path Forward (Stage B -> Stage C)

Review the complete issue inventory in [MASTER_DEVICE_ISSUE_TRACKER.md](file:///C:/Users/aamir/FocusUp/artifacts/full-device-audit/reports/MASTER_DEVICE_ISSUE_TRACKER.md) and sprint sequence in [PRIORITIZED_FIX_PLAN.md](file:///C:/Users/aamir/FocusUp/artifacts/full-device-audit/reports/PRIORITIZED_FIX_PLAN.md). Upon Stage C approval, resolve Sprint 1 (P0 blocking overlay focus flag + Strict bypass + manifest sanitization + `POST_NOTIFICATIONS` + Shield switch) before UI polish and Stitch Direction A alignment fixes.
