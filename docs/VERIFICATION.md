# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v8`)

**V3.0 Audit Reports & Tracker:** [docs/v30-audit/README.md](v30-audit/README.md) · [docs/v30-audit/14_MASTER_ISSUE_TRACKER.md](v30-audit/14_MASTER_ISSUE_TRACKER.md) · [docs/v30-audit/40_FINAL_RELEASE_READINESS_VERDICT.md](v30-audit/40_FINAL_RELEASE_READINESS_VERDICT.md)  
**Physical Evidence Folder:** [artifacts/v30-device-acceptance/](../artifacts/v30-device-acceptance/) · **Stage E Historical Baseline:** [FINAL_RELEASE_CANDIDATE_REPORT.md](../artifacts/stage-e-release-candidate/reports/FINAL_RELEASE_CANDIDATE_REPORT.md)

---

## 1. Latest Post-Fix Automated Build, Unit, Backend & Lint Results (`2026-12-01`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Core Unit Tests** | `.\gradlew.bat :core:test` | **`48 / 48` PASSED** (`0` failures, `0` skipped; includes `V30ChallengeRegressionTest` YouTube `21.47.483` Litho/Comments/alias + `LocalBackupCodec` category token & Shield ready-state regressions) |
| **App Flavor Unit Tests** | `.\gradlew.bat :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest` | **`18 / 18` PASSED** on `adfreeDebug` · **`18 / 18` PASSED** on `monetizedDebug` (`0` failures, `0` skipped) |
| **Android Lint (`adfree`)** | `.\gradlew.bat :app:lintAdfreeDebug` | **`0` Errors · `10` Warnings** (`8` dependency/AGP advisories + `2` pre-existing physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices in `FocusAccessibility.kt`) |
| **Debug Variant Assemblies** | `.\gradlew.bat assembleAdfreeDebug assembleMonetizedDebug` | **`BUILD SUCCESSFUL` in `4m 18s`** (`0` errors; upgraded onto live Infinix via `adb install -r` preserving user data & debug signing identity) |
| **Cloudflare Worker Suite** | `node --test backend\test\*.test.mjs` | **`10 / 10` PASSED** (`481.85 ms`, `0` failed, `0` skipped) |

---

## 2. Live Physical Device Verification (`Infinix NOTE 50X 5G` / `Infinix_X6857B`, Android 16 / API 36, `720×1600`, `280 dpi`)

All checks below ran live over Wireless ADB on the owner's **Infinix NOTE 50X 5G** (`adb install -r` over existing data, SQLite `stillfocus.db` `user_version = 8`, `PRAGMA integrity_check = ok`, `PRAGMA foreign_key_check = []`):

### Verified Fixed & Working on Device (`2026-12-01`)
1. **Six-State Shield & Idle Banner Accuracy (`22_shield_idle_fixed.png`, `22b_shield_ready_fixed.png`):** Fixed false `"Protection active"` when only per-mode limits existed; idle Shield cleanly displays `"Protection ready · 2 apps will be restricted during sessions"`.
2. **Hardened Blocking Overlay Across Orientation, Notification Shade, PiP & Split-Screen:**
   - **Notification Shade Suspension (`29b_instagram_overlay.png`, `29c_notif_shade_suspended.png`, `29d_notif_shade_reattached.png`):** Pulling down the notification shade cleanly suspends the accessibility overlay without losing episode continuity, and collapsing the shade re-attaches immediately.
   - **Landscape Containment (`29e_landscape_yt_overlay_fixed.png`, `1600×720`):** `OverlaySizeTier.COMPACT_SPLIT` keeps `Back to focus (Home)`, `Study library`, and `Open focus settings` visible above the fold without clipping.
   - **Real Android Split-Screen (`29f_split_compact_fixed.png`):** Verified live with `FocusUp` (`Study Mode` active) pinned top `[0,0][720,794]` and blocked `Ludo King` bottom `[0,806][720,1600]`; `CREATE_ACCESSIBILITY_OVERLAY` attaches strictly inside `[0,806][720,1600]` leaving `FocusUp` unobscured above.
   - **Picture-in-Picture Micro Tier (`29g_pip_micro_fixed.png`):** YouTube PiP `[294,107 - 692,331]` renders compact `"FocusUp · YouTube · Blocked by Focus Shield · Back to focus (Home)"` without text wrap defects.
   - **20x Launch Stability & Deep Focus / Strict Commitment (`16_strict_exit_dialog.png`):** Repeated blocked-app launches hold opaque overlays; strict 10-second exit countdown verified live (`1h 3m -> 1h 12m` saved focus).
3. **YouTube `21.47.483` Litho Study Mode (`28a–28e`):**
   - Verified approved `@khanacademy`, handle-aliased `@iit -> nptelhrd` (`nptel`), and `@3blue1brown` playback allowed (`28a`, `28b`, `28c`).
   - Verified Comments sheet (`horizontal_title_row`/`modern_title` -> `yt_comments_sheet_open`) blocked immediately (`28d`) and non-study `@MrBeast` entertainment blocked (`28e`).
   - Note: During earlier idle state (`active_mode = []`), `Ludo King` / `Instagram` in legacy session-only `rules` opened normally until a focus session or active mode began (`Protection ready · 2 apps will be restricted during sessions`).
4. **SAF Backup & Restore Roundtrip (`schema = 6`, `study_preferences` Merge + Replace):**
   - Verified real Android SAF Export (`schema = 6` JSON) -> edited `studyPreferences` (`schoolLevel: HIGH_SCHOOL`, `subjects: ["Physics"]`, `learningGoal: "Daily Physics & JEE Practice"`) -> `Restore from local JSON` -> `Merge` -> SQLite confirmed `[(1, 'HIGH_SCHOOL', '', 'PHYSICS', 'en', 'Daily Physics & JEE Practice', 0)]`, then cleanly reset via `Replace`.
5. **UI/UX Fixes, Dark Canopy, Hindi, 200% Scale & Landscape (`14d–25`, `29a`):**
   - **Insights (`25_insights_today_fixed.png`, `25_insights_30_days_fixed.png`, `29a_clear_history_confirm.png`):** Fixed dynamic period headers (`Focus time (today)`, `Focus time (this week)`, `Focus time (last 30 days)`), baseline-aligned day labels, and `Clear interception history?` confirmation modal.
   - **Modes Templates & Settings Navigation (`23_modes_templates_fixed.png`, `24a_settings_from_modes_top.png`, `24b_settings_low_adfree_copy.png`):** Expanded template card width (`220.dp`), fixed `Back` / `Back to Insights` system back handler, and confirmed `adfreeDebug` hides non-functional Play billing CTAs with offline copy.
   - **Plan, Timetable, Dark Canopy, Hindi (`hi`), 200% Scale & TalkBack:** `Smart Study Timetable -> Focus` (`15g–15h`), `Deep Focus -> Study Library Open` gate (`14f`), Dark Canopy (`18_dark_*.png`), Hindi (`19_hindi_*.png`), `200%` compact nav (`20_font200_modes_real.png`), Landscape `NavigationRail` (`21_landscape_modes.png`), and TalkBack zero empty clickable elements verified live.
6. **Pre-Fix vs Post-Fix Measured Device Performance:**
   - **Pre-Fix (`adfreeDebug`):** Cold `961ms / 842ms` (`WaitTime 972 / 848ms`), Warm `103ms`, Hot settled `290ms`; `gfxinfo`: `272` frames, `4` janky (`1.47%`), `p50=11ms`, `p90=17ms`, `p95=34ms`, `p99=77ms`; `meminfo`: `TOTAL PSS=131,516 KB`.
   - **Post-Fix (`adfreeDebug`):** Cold `1421ms / 1343ms` (`WaitTime 1427 / 1348ms`), Warm `103ms`, Hot `287ms`; `gfxinfo`: **`318` frames, `1` janky (`0.31%`)**, `p50=10ms`, `p90=16ms`, `p95=17ms`, **`p99=32ms`**; `meminfo`: `TOTAL PSS=168,179 KB` (`Java 18,772 KB`, `Native 28,528 KB`, `Graphics 22,546 KB`).

---

## 3. Honest Device Limitations & External Blockers Observed

1. **Caregiver PIN Unlock / Recovery Rotation / Kids Mode Exit (`HARDWARE PARTIAL — BLOCKED ON TEST DEVICE DATA`):** Earlier wrong-PIN lockout escalation (`24s -> 120s`, `11d_pin_lockout.png`, `11e_parent_unlocked.png`) passed live. However, automated Phase 6 setup replaced `enc_parent_pin_hash_v1` / `enc_parent_pin_rec_v1` in `stillfocus_vault.xml` with an unrecoverable test recovery state; per non-bypass / data-preservation policy (`pm clear` NOT run), live PIN unlock, recovery-code rotation, and Kids Mode PIN-exit remain unverified on-device until the owner clears/re-onboards PIN state or completes a fresh setup.
2. **`YouTube Kids` & Competitor `Regain` APKs Not Installed (`NOT BENCHMARKED LIVE`):** Neither `com.google.android.apps.youtube.kids` nor `ai.regainapp` is installed on the test phone; therefore `YouTube Kids` allowance playback and side-by-side `Regain` hardware latency comparison were **not** executed live (core policy checks verified via JVM tests only).
3. **Physical Reboot (`BootReceiver`) & Wall-Clock Rollback Anti-Bypass:** Clock-rollback requires root/privileged ADB and full physical power-cycle reboot was not triggered during Wireless ADB testing; covered via unit tests (`PinLockoutPolicy`, `StrictExitProof`, `BootReceiver`).
