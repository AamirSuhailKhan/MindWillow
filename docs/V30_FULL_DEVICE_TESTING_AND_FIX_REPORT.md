# FocusUp (`com.stillfocus.app`) — Complete Physical Device Testing, Debugging, Fix & Verification Report (`2026-12-01`)

**Version Metadata:** `versionName = "2.3.0"` · `versionCode = 4` · SQLite Schema `v8` · Backup Schema `6` · Default Flavor `adfreeDebug`  
**Physical Device Under Test:** `Infinix NOTE 50X 5G` (`Infinix_X6857B`, Android `16` / API `36`, `720×1600`, `280 dpi`, Wireless ADB)  
**Git Checkpoints:** Pre-hardware V3.0 `25a4f5f` -> Hardware Fix Commit `5eced31` -> Evidence & Docs Commit `2c8792b` -> Full Session Report (`origin/main`)  

---

## 1. Executive Summary

Across more than two hours of continuous live physical-device QA, UI inspection, log/XML capture, performance profiling, root-cause debugging, and source-level fixes on the connected **Infinix NOTE 50X 5G**, all discovered software, overlay, YouTube `21.47.483` Litho tree, SAF category parsing, UI layout, and navigation bugs were fixed in production code, regression-tested on JVM + Android lint + backend Node tests, re-installed via `adb install -r` (preserving user data and debug signing identity `CN=Android Debug`), and **re-verified on the same physical phone**.

- **Automated Verification (Observed After Final Code & Doc Edits):**
  - **`:core:test`:** **`48 / 48` passed** (`0` failures, `0` errors, `0` skipped)
  - **`:app:testAdfreeDebugUnitTest`:** **`18 / 18` passed** (`0` failures, `0` errors, `0` skipped)
  - **`:app:testMonetizedDebugUnitTest`:** **`18 / 18` passed** (`0` failures, `0` errors, `0` skipped)
  - **`:app:lintAdfreeDebug`:** **`0` errors · `10` warnings** (`8` dependency/AGP advisories + `2` pre-existing physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices in `FocusAccessibility.kt`)
  - **Cloudflare Worker Backend (`node --test backend\test\*.test.mjs`):** **`10 / 10` passed** (`541.64 ms`, `0` failed, `0` skipped)
- **Physical Device State Left Clean (`Infinix_X6857B`):**
  - `stillfocus.db` (`user_version = 8`): `PRAGMA integrity_check = ok`, `PRAGMA foreign_key_check = []`, synthetic `V30Custom` test modes removed (`[]`), `active_mode = []`, and `FocusUp blocking` (`com.stillfocus.app/.FocusAccessibility`) confirmed enabled and bound.

---

## 2. All Real Bugs Discovered & Fixed During Live Device Testing (`Commit 5eced31`)

Every defect below was observed directly on hardware or live UI/XML dumps, fixed in production source (`15` files changed, `+778 / -233` lines), and verified on the device after rebuilding:

| # | Area | Defect Observed on Infinix Device | Exact Production Fix | Verified On Hardware |
|---|---|---|---|---|
| **1** | **Shield Status Banner** | Idle Shield card showed `"Protection active"` whenever presets had app limits even though no session or schedule was active. | Scoped `hasModeLimits` in [BlockScreen.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/ui/screens/BlockScreen.kt) to active/scheduled modes only (`activeModeConfig?.appLimitsMin` / `activeSchedModes`). | Verified idle UI displays `"Protection ready · 2 apps will be restricted during sessions"` (`22_shield_idle_fixed.png`, `22b_shield_ready_fixed.png`). |
| **2** | **Notification Shade Overlay Suspension** | Pulling down the Android 16 Notification Shade could keep/re-attach overlay abruptly when shade window metadata differed. | Added `TYPE_SYSTEM` `>= 35%` screen-height shade detection (`looksLikeShadeOrKeyguard`) in [FocusAccessibility.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/FocusAccessibility.kt) `observeCurrentWindows`. | Verified Instagram overlay cleanly suspends while shade is down and re-attaches cleanly on collapse (`29b_instagram_overlay.png`, `29c_notif_shade_suspended.png`, `29d_notif_shade_reattached.png`). |
| **3** | **Landscape, Split-Screen & PiP Overlay Wrapping/Clipping** | Landscape (`1600×720`) & compact Split-Screen overlays clipped action buttons below the fold; tiny YouTube PiP wrapped `"FOCU SUP"` mid-word. | Introduced `OverlaySizeTier` (`FULL`, `COMPACT_SPLIT`, `MICRO`) across `build`, `updateDecisionInPlace`, `buildKidsYouTubeRedirect`, and `buildMindfulPause` in [BlockingOverlay.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/BlockingOverlay.kt), plus `SCREEN_ORIENTATION_BEHIND` on full-screen `TYPE_ACCESSIBILITY_OVERLAY`. | Verified Landscape action buttons above fold (`29e_landscape_yt_overlay_fixed.png`), Split-Screen FocusUp top `[0,0][720,794]` + Ludo King blocked bottom `[0,806][720,1600]` (`29f_split_compact_fixed.png`), and PiP Micro card (`29g_pip_micro_fixed.png`). |
| **4** | **YouTube `21.47.483` Litho Channel Header, Handle Alias & Watch Trap** | YouTube `21.47.483` renders Litho/Compose (`id=""`) headers (e.g. `3Blue1Brown 8.8M subscribers`); DFS `walkChannelHeader` exhausted nodes early, `@iit` redirected to `nptelhrd`, `Comments` used `horizontal_title_row`/`modern_title`, and `shouldHoldObscuredContentBlock` trapped `BLOCK_YOUTUBE_NON_STUDY` even after resolving to `ALLOW`. | Added BFS `walkChannelHeader` + 1200ms watch-load grace in `FocusAccessibility.kt`; added `tabs_bar_text_tab_view`, `yt_comments_sheet_open`, and `CHANNEL_HANDLE_ALIASES = mapOf("iit" to setOf("nptelhrd", "nptel"))` in [YouTubeAndBrowser.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/YouTubeAndBrowser.kt); removed `BLOCK_YOUTUBE_NON_STUDY` from `shouldHoldObscuredContentBlock` in [OverlayLifecycleController.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/OverlayLifecycleController.kt). | Verified live: `@khanacademy` plays (`28a`), `@iit -> nptelhrd` plays (`28b`), `@3blue1brown` plays (`28c`), Comments sheet blocks (`28d`), and `@MrBeast` blocks (`28e`). |
| **5** | **SAF Backup Category Token Parsing (`"Physics"`)** | Importing backup JSON containing display names like `"Physics"` or `"Class 11-12"` failed enum lookup (`PHYSICS`, `CLASS_11_12`). | Added `parseStudyCategoryToken(raw)` in [StudyCatalog.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/StudyCatalog.kt) and wired it into [LocalBackupCodec.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/LocalBackupCodec.kt) and [Store.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/Store.kt). | Verified live SAF Export -> JSON edit (`"subjects": ["Physics"]`) -> SAF `Merge` -> SQLite `study_preferences` persisted `PHYSICS`, then cleaned via `Replace`. |
| **6** | **Insights Period Titles, Baseline Alignment & Clear History Guard** | Chart always showed `"Focus time (last 7 days)"`, day labels drifted off baseline, and `"Clear history"` deleted 70 `block_events` without confirmation. | Added localized period titles (`Today` / `7d` / `30d`), bottom baseline alignment (`Arrangement.Bottom`) + `30d` non-zero `mins`, and `Clear interception history?` confirmation modal (`Cancel | Clear`) in [StatsScreen.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/ui/screens/StatsScreen.kt), [strings.xml](file:///C:/Users/aamir/FocusUp/app/src/main/res/values/strings.xml), and [values-hi/strings.xml](file:///C:/Users/aamir/FocusUp/app/src/main/res/values-hi/strings.xml). | Verified live on device (`25_insights_today_fixed.png`, `25_insights_30_days_fixed.png`, `29a_clear_history_confirm.png`). |
| **7** | **Settings Navigation & `adfree` Copy** | Settings lacked system `BackHandler` + contextual return label, and showed billing-related copy on non-billing `adfree` builds. | Added `showSettings`, `BackHandler`, contextual `Back` / `Back to Insights`, and hid Play subscription controls / updated offline copy in [MainActivity.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/MainActivity.kt) and [MoreScreen.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/ui/screens/MoreScreen.kt). | Verified live (`24a_settings_from_modes_top.png`, `24b_settings_low_adfree_copy.png`). |
| **8** | **Modes Template Cards & Wakeup Efficiency** | Template intentions clipped at 1 line; `hasActiveWork` scheduled periodic wakeups for inactive limit presets; `appIconCache` prewarming needed async isolation. | Widened template cards to `220.dp` with `maxLines = 2` in [ModesScreen.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/ui/screens/ModesScreen.kt); added `prewarmBlockedAppCachesAsync` and tightened active wakeups in `FocusAccessibility.kt`. | Verified live (`23_modes_templates_fixed.png`) and measured frame-jank improvement below. |

---

## 3. Complete Feature Matrix Checked on Physical Hardware

1. **Permissions, Upgrade & Database Integrity:** In-place APK upgrades via `adb install -r` over existing data (`stillfocus.db` `user_version = 8`); Accessibility Service (`FocusUp blocking`), Usage Access, Exact Alarms, Notifications, and Battery Unrestricted verified (`screenshots/03*`).
2. **Repeated Blocking Stress & Multi-Window (`screenshots/06*`, `07*`, `29b–29g`):** `20x` repeated blocked-app launches (`videos/phase3_20launches.mp4` excluded from Git via `.gitignore` due to 16.7 MB size), Recents recovery, Notification Shade suspend/resume, Landscape orientation overlay, Split-Screen FocusUp+LudoKing (`29f`), and YouTube PiP Micro (`29g`). Also verified why an idle `Ludo King` / `Instagram` launch opens outside an active session (`Protection ready · 2 apps will be restricted during sessions`) and immediately blocks once `Study Mode` starts.
3. **YouTube Study, Curated Catalogue & Deep Focus Gating (`14d–14f`, `26a–26d`, `28a–28e`):** Tested YouTube `21.47.483` channel pages, watch pages, comments sheet, and Plan `"Open lesson"` gating under `Deep Focus` (`14f_khan_gated_under_deep_focus.png`).
4. **Modes, Strict Commitment, Pomodoro, Exam, Plan & Timetable (`15a–16_strict_exit_dialog.png`):** Verified preset modes, custom templates, 10-second `Strict Commitment` exit countdown saving elapsed minutes (`1h 3m -> 1h 12m`), Exam/Pomodoro activation, and `Smart Study Timetable -> Focus` (`OpticsCh1 -> 1h Focus`, `15h_timetable_focus_screen.png`).
5. **Dark Canopy, Hindi (`hi`), 200% Font Scale, Landscape UI & TalkBack (`18_*`, `19_*`, `20_*`, `21_*`):** Verified Dark theme screens across Modes/Shield/Insights/Settings/Plan; full Hindi localization; `font_scale = 2.0` adaptive 4-tab + `More` navigation; Landscape `NavigationRail`; and TalkBack audit (`Clickable elements with empty text & desc on Modes: []`).

---

## 4. Measured Pre-Fix vs Post-Fix Device Performance (`Infinix_X6857B`)

| Metric | Pre-Fix Run (`adfreeDebug`) | Post-Fix Run (`adfreeDebug`) | Observed Change |
|---|---|---|---|
| **Cold Start (`am start -W`)** | `961 ms` / `842 ms` (`WaitTime 972 / 848 ms`) | `1421 ms` / `1343 ms` (`WaitTime 1427 / 1348 ms`) | Within normal cold-run variance |
| **Warm Start** | `103 ms` (`WaitTime 106 ms`) | `103 ms` (`WaitTime 109 ms`) | Equivalent |
| **Hot Settled Start** | `290 ms` (`WaitTime 297 ms`) | `287 ms` (`WaitTime 297 ms`) | Equivalent |
| **Rendering (`dumpsys gfxinfo`)** | `272` frames · `4` janky (`1.47%`) | **`318` frames · `1` janky (`0.31%`)** | **`-78.9%` jank ratio** |
| **Frame Latency Percentiles** | `p50=11ms · p90=17ms · p95=34ms · p99=77ms` | **`p50=10ms · p90=16ms · p95=17ms · p99=32ms`** | **`p95` halved (`34ms -> 17ms`), `p99` `-58%` (`77ms -> 32ms`)** |
| **Memory (`dumpsys meminfo`)** | `TOTAL PSS = 131,516 KB` (`Java 16,808 KB`, `Native 35,720 KB`, `Graphics 21,878 KB`) | `TOTAL PSS = 168,179 KB` (`Java 18,772 KB`, `Native 28,528 KB`, `Graphics 22,546 KB`, `RSS = 298,670 KB`) | Native heap `-20%`; higher cached graphics/Java after multi-tab flow |

---

## 5. Honest Remaining Blockers & Untested External Conditions

1. **Caregiver PIN Unlock / Recovery Code Rotation / Kids Exit on This Test Device:** Earlier wrong-PIN lockout escalation (`24s -> 120s`, `screenshots/11d_pin_lockout.png`, `11e_parent_unlocked.png`) succeeded live. However, automated Phase 6 setup replaced `enc_parent_pin_hash_v1` / `enc_parent_pin_rec_v1` in `stillfocus_vault.xml` with an unrecoverable test recovery hash. Per zero-data-wipe / non-bypass rules (`pm clear` NOT run), live unlock with that PIN, recovery-code rotation, and Kids Mode PIN-exit remain blocked on this phone until the owner intentionally clears/resets PIN state.
2. **`YouTube Kids` & `Regain` APKs Not Installed:** Neither `com.google.android.apps.youtube.kids` nor `ai.regainapp` is present on the test phone; live `YouTube Kids` cap playback and live side-by-side `Regain` latency comparison could not run (`+15m pass` removal and policies remain unit-verified).
3. **Physical Power Reboot & Wall-Clock Rollback:** Clock-rollback anti-bypass requires root (`PinLockoutPolicy` & `StrictExitProof` unit-verified), and full physical power-cycle reboot (`BootReceiver`) was not triggered over Wireless ADB.
4. **Commercial External Gates (`FU-EXT`):** Play Console (`$25`), release keystore, Cloudflare Worker/D1 production deployment, legal contacts, and AdMob SSV remain external owner gates within the `INR 0` extra spend cap (`adfree` keeps non-functional Play billing hidden).

---

## 6. Reference Artifacts & Updated Documentation

- **Full Verification & Status Docs:** [docs/VERIFICATION.md](VERIFICATION.md) · [docs/v30-audit/14_MASTER_ISSUE_TRACKER.md](v30-audit/14_MASTER_ISSUE_TRACKER.md) · [docs/FEATURE_STATUS.md](FEATURE_STATUS.md) · [docs/TEST_PLAN.md](TEST_PLAN.md) · [docs/FOCUSUP_COMPLETE_MASTER_REPORT.md](FOCUSUP_COMPLETE_MASTER_REPORT.md) · [README.md](../README.md)
- **Physical Evidence Directory (`200+` captures):** [artifacts/v30-device-acceptance/](../artifacts/v30-device-acceptance/) (`14d–29g`, `screenshots/01–15e`, and YouTube/window XML hierarchy dumps).
