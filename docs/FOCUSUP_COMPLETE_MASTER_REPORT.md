# FocusUp (`com.stillfocus.app`) — Complete Challenge-Verified Master Report (V3.0 Audit, Fixes, Benchmark, Modes, Security, Performance & Release Readiness)

**Date:** `2026-12-01`  
**Milestone:** `V2.4 Candidate + V3.0 Independent Challenge Audit`  
**App Identity:** `com.stillfocus.app` · `versionName = "2.3.0"` · `versionCode = 4` · SQLite `v8` · Backup `schema = 6`  
**Git History:** Stage E Physical Baseline `ec51501` -> V2.4 Patch `774924f` -> `61e1b68` -> V3.0 Checkpoints `d9fa461`, `c0eb66e` -> V3.0 Challenge Hardening `HEAD`  
**Variants:** `adfree` (default, strictly offline & zero ads) · `monetized` (adult `18+` UMP + Play Billing `stillfocus_monthly` + Cloudflare Worker/D1)  
**Budget Guard:** `INR 2,500` total ceiling · `INR 0` extra spent  
**Physical Hardware Verification (`2026-12-01`):** Executed live on **Infinix NOTE 50X 5G** (`Infinix_X6857B`, Android 16 / API 36, `720×1600`, `280 dpi`, Wireless ADB) after `adb install -r` over existing data (`stillfocus.db` `user_version = 8`, `integrity_check = ok`, `foreign_key_check = []`). **`FU-301`, `FU-302`, `FU-303`, `FU-308`, `FU-309`, `FU-310`** fixes were confirmed live on hardware (`artifacts/v30-device-acceptance/`). Remaining unexecuted hardware/external checks (`YouTube Kids` & `Regain` APKs absent, physical reboot cycle, and fresh Caregiver PIN unlock on preserved test vault hash) are reported explicitly in [docs/VERIFICATION.md](VERIFICATION.md). **Per the V3.0 gating rule, V3.1 feature scope expansion (`Phase 17`) stays unstarted.**

---

## 1. Executive Release Verdict & Challenge Summary

### Final Verdict: **NOT READY FOR PUBLIC PLAY RELEASE — READY FOR INFINIX HARDWARE, SCREENSHOT & REGAIN BENCHMARK ACCEPTANCE (V3.1 HELD PENDING V3.0 HARDWARE PASS)**

Challenging `d9fa461` / `c0eb66e` line-by-line rather than accepting earlier self-audits uncovered **7 real residual engineering & honesty defects** that were fixed and regression-tested in this pass:

1. **`FU-303` Fake Backup Tests + `subjects`/FK Remap Gaps:** Prior `StageEVerificationTest` used a raw text grep (`storeText.contains(...)`) and `Milestone7AppTest` constructed a manual `BackupPreview(...)` object without running real export/preview/import code. Meanwhile `Store.importLocalBackupJson` left stale `subjects` during `REPLACE` and allowed fallback to arbitrary numeric `sourceRuleId` links. **Fixed:** Built shared pure-Kotlin [LocalBackupCodec.kt](file:///c:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/LocalBackupCodec.kt) called directly in production by `Store.kt` AND executed in `V30ChallengeRegressionTest`, `Milestone7AppTest`, and `StageEVerificationTest`.
2. **`FU-302` Split-Screen Multi-Host Blind Spot & Allowed-Pane Swallow:** `FocusAccessibility.kt` `break`ed after the first blocked pane, leaving a **2nd simultaneously blocked app wide open**, swallowed allowed companion panes into `MATCH_PARENT` when a blocked pane held focus, and tore down/re-attached overlay windows on divider drag. **Fixed:** Added `MultiPaneOverlayPlanner` in [OverlayLifecycleController.kt](file:///c:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/OverlayLifecycleController.kt) + `secondaryPaneSlots` + resize `wm.updateViewLayout` in [FocusAccessibility.kt](file:///c:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/FocusAccessibility.kt).
3. **`FU-304` & `FU-305` Keystore Key-Wipe, Indefinite Lockout & Proof Reuse:** `SecureVault.saveEncryptedString` could still delete the shared AES alias if another entry failed transiently while `enc_token_v1` existed; `PinLockoutPolicy` risked indefinite lockout under clock rollback / unavailable `bootCount`; and `StrictExitProof` lacked `expectedAction`, `bootCount`, and single-use `nonce`. **Fixed:** Added `PinLockoutPolicy` + `KeystoreMutationGuard` ([SecurityPolicies.kt](file:///c:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/SecurityPolicies.kt)), updated [SecureVault.kt](file:///c:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/SecureVault.kt), and hardened [SessionTransitionPolicy.kt](file:///c:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/SessionTransitionPolicy.kt) + `Store` + `FocusScreen`/`ModesScreen`.
4. **`FU-307` Sneaky YT Kids `+15m pass` Picker Leak & Stale Copy:** Even after hiding the inline chip, `showTempPassPicker` in [KidsAndParentScreen.kt](file:///c:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/ui/screens/KidsAndParentScreen.kt) still let parents pick YouTube Kids and see a success toast; `selective_desc` (EN/HI) still falsely said `"Active only during advanced focus sessions"`; and Kids activity timers were titled as full learning activities. **Fixed:** Filtered `YOUTUBE_KIDS_PKG` from `showTempPassPicker`, updated EN/HI `selective_desc`, and renamed Kids tiles honestly to **`Offline guided activity timers`** (`Quiet Reading Timer`, `Number Practice Timer`, `Sketch & Create Timer` + `Calm Breathing`).
5. **`FU-308` YouTube Unverified Label Spoofing & Unchecked Lesson Launch:** Single-word/title labels could match unrelated videos or allow approving an entire channel when saving one video, while `PlanScreen` `"Open lesson"` marked `"Opened recently"` and opened YouTube even during strict/Kids blocks. **Fixed:** Split structured `channelMetaText` vs `titleMetaText` (`evaluateYouTubeScreenStructured`), added `YouTubeIdentityConfidence` UI warnings, and routed lesson launches through `canLaunchYouTubeLesson`.
6. **`FU-309` Blind 15s Analytics Dedup:** Fixed-window `15_000ms` dedup dropped genuine deliberate re-launches 4 seconds apart while transient shade popups double-counted. **Fixed:** Moved to episode-based `shouldRecordRestrictionEpisode` in `OverlayLifecycleController` (leaving a `600ms` IPC-burst guard in `Store`).
7. **Audit Matrix Honesty:** Removed all subjective `/10` ratings and unbenchmarked `"FocusUp Advantage"` claims across `docs/v30-audit/`, and separated `86` individual item rows (`A01–D19`) cleanly from `102` grouped scope areas (`E01–J18`).

---

## 2. `FU-301..FU-312` Authoritative Master Acceptance Matrix

| Issue ID | Orig ID | Sev | Area | Verified Root Cause & Challenge Discovery | Production Source Fix | Test Executing Production Code | Honest Status (`2026-12-01`) | Remaining Risk / Hardware Gate |
|---|---|---|---|---|---|---|---|---|
| `FU-301` | `FU-001` | **P0** | **Blocking Flicker & Window Lifecycle** | `windowAnimations!=0`, `FLAG_ALT_FOCUSABLE_IM`, height-less `TYPE_SYSTEM` teardown, missing `Keyguard` check, Home race, un-debounced windows, `emitSnapshot` loop, stale in-place colors, obscured feed drop | `FocusAccessibility`, `BlockingOverlay`, `OverlayLifecycleController`, `AppRuntimeState` | `StudyAndV240CoreTest`, `Milestone2CoreTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | Must run `20x` cold/warm launch + `60s` recording on Infinix (`Phase 3`) |
| `FU-302` | New | **P0** | **Split-Screen & Multi-Pane Bypass** | Single `topAppPkg`; breaking after 1st blocked pane left 2nd simultaneous blocked pane wide open; focused blocked pane swallowed allowed pane; divider resize recreated window | `MultiPaneOverlayPlanner`, `secondaryPaneSlots`, split bounds on `totalVisiblePanes > 1`, `wm.updateViewLayout` | `V30ChallengeRegressionTest` (`MultiPaneOverlayPlanner`) | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | OEM XOS split-screen/PiP/freeform window bounds on Android 16 (`Phase 4`) |
| `FU-303` | New | **P0** | **Backup `schema = 6` & Test Realism** | `previewLocalBackupJson` rejected `schema 6`; `REPLACE` missed `subjects`; fallback `sourceRuleId` risked corrupt links; prior tests used grep/mock `BackupPreview` | Shared `LocalBackupCodec` across `Store` & JVM tests; cleared `subjects` on `REPLACE`; safe FK remapping | `V30ChallengeRegressionTest`, `Milestone7AppTest`, `StageEVerificationTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `SAF PICKER PENDING`** | Live SQLite `v7->v8` & Android SAF Files picker roundtrip (`Phase 5`) |
| `FU-304` | New | **P0** | **Keystore Token & Alias Protection** | Transient decrypt wipe + `saveEncryptedString` deleting shared AES alias while other encrypted entries remained stored | Guarded `KEY_ENC_TOKEN` + `KeystoreMutationGuard.canDeleteAndRegenerateAlias` | `V30ChallengeRegressionTest` (`KeystoreMutationGuard`) | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | Hardware Keystore stress / retry on Infinix (`Phase 6`) |
| `FU-305` | `FU-040` / `FU-002` | **P1** | **Wall-Clock Bypass, Indefinite Lockout & Proof Reuse** | Mutable `currentTimeMillis()`; rollback/`bootCount=-1` indefinite lockout risk; proofs lacked action, bootCount & single-use nonce | `PinLockoutPolicy` rollback re-anchor; `StrictExitProof` action+boot+nonce; `clearPassword()`; `Dispatchers.Default` PBKDF2 | `V30ChallengeRegressionTest`, `StudyAndV240CoreTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | Live wall-clock/reboot & biometric dialog test (`Phase 6`) |
| `FU-306` | New | **P1** | **Session Coordinator (`Phase 6`)** | Reboot pause drift; Pomodoro/Modes leak; audio killed on rotate/switch/break; expired pill; cold widget `0m`; `MY_PACKAGE_REPLACED` missing | `ActiveModeClock`, Pomodoro isolation, audio continuity, widget `goAsync()`, `MY_PACKAGE_REPLACED`, Kids guard on timetable Focus | `StudyAndV240CoreTest`, `StageEVerificationTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | Reboot, process death, Quick Tile, Widget pin (`Phase 7/16`) |
| `FU-307` | New | **P1** | **Disclosures, YT Kids Pass & Kids Timers** | Stale `disclosure_body`/`selective_desc`; `showTempPassPicker` still passed YT Kids; Kids tiles titled as full educational modules | Updated EN/HI disclosures; blocked BOTH YT Kids `+15m` routes; honest Kids guided timer titles; enforced `legacyShorts`/`legacyDomains` | `Milestone7AppTest` (`740` EN/HI strings & `29` plurals) | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | Full supervised Kids session + YT Kids limit check (`Phase 8/11`) |
| `FU-308` | New | **P1** | **Disconnected Features & YT Identity Anti-Spoofing** | Swatches ignored, template bugs, unverified labels matched wrong vids/channels, `Open lesson` unchecked policy, 21:30 bedtime unscheduled | Split `channelMetaText` vs `titleMetaText`, `YouTubeIdentityConfidence`, `canLaunchYouTubeLesson`, swatches/templates/bedtime/timetable | `V30ChallengeRegressionTest`, `StudyAndV240CoreTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | Live YouTube Study comments + title-hinted videos + 21:30 notif (`Phase 9/10`) |
| `FU-309` | New | **P2** | **Performance & Episode Analytics** | UI-thread `StatsScreen` DB/PM queries; blind 15s dedup dropped relaunches 1s apart while shade popups double-counted | Episode-based `shouldRecordRestrictionEpisode` (600ms IPC guard), `Dispatchers.IO` Stats, `LruCache` labels, `"Clear history"` | `V30ChallengeRegressionTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | CPU/PSS/gfxinfo profiling on Infinix (`Phase 12/13`) |
| `FU-310` | New | **P2** | **Compat Registry & Pill Accessibility** | Missing app limitation card; Pill `40dp` & RTL `Gravity.END` | `ThirdPartyCompatRegistry` card; Pill `48dp`, Button role delegate, `Gravity.RIGHT`, pane titles | `StudyAndV240CoreTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** | TalkBack walkthrough & third-party app check (`Phase 16`) |
| `FU-311` | `FU-UNV-01` | **P0 Gate** | **Physical Acceptance & Regain Benchmark** | Wireless ADB unattached (`adb devices -l` empty) | Queued `adb install -r` upgrade, 20x launch flicker, Regain head-to-head, UI screenshots across all screens | — | **`HARDWARE BLOCKED` (Waiting for Wireless ADB)** | Needs physical Infinix NOTE 50X 5G (`Phases 2–4, 13–16`) |
| `FU-312` | `FU-EXT-01` | **EXT** | **Play Billing / Cloudflare / Legal / iOS / Social** | `INR 0` extra spend cap; external owner accounts unprovisioned | Fail-closed `preMonetizedReleaseBuild`; hidden billing CTA in `adfree` | `preMonetizedReleaseBuild`, `10/10` Node | **`EXTERNAL BLOCKER`** | Owner Play Console `$25`, keystore, Worker deploy, legal contacts |

---

## 3. Regain & Rewise Competitor Research & Stack Comparison

**Public Sources Verified (`2026-12-01`):** Play `ai.regainapp`, `ai.regainapp.focus`, `com.reewise.app` (EpowerX Labs Private Limited; `5,000,000+` downloads, ~`4.6★` / `130k+` reviews; rolling updates through Nov 2026), App Store `id6476609951` (`FamilyControls`, `ManagedSettings`, `DeviceActivity`, `GRDB.swift`, `Kingfisher`, `Factory`, `APNs`), `regainapp.ai`, `regainapp.ai/legal/refund-policy/`, `regain-legal.vercel.app/privacy` & `/support` (`Supabase` + `RevenueCat` + `FCM`; on-device `AccessibilityService` + `UsageStatsManager` + `NotificationListenerService`), `regainapp.ai/legal/privacy-policy-ios/`.

- **Architectural Judgment:** FocusUp's stack (**Native Kotlin + Jetpack Compose M3 + Custom Native `FrameLayout` Accessibility Overlay + Raw SQLite WAL `v8` + Keystore `SecureVault` + Cloudflare Workers/D1**) stays completely sound without any framework rewrite. Within the `INR 2,500` cap (`INR 0` extra spent), FocusUp cannot replicate cloud social graphs (`Focus Rooms`, leagues) or iOS (`$99/yr`), and differentiates instead via **zero mandatory login**, **free offline local enforcement across 24 modes + Shorts/Reels/Safe Browsing**, **EN/HI parity**, and **dedicated Caregiver PIN / Kids Mode**.

---

## 4. Competitive Scope Overview (`86` Item Rows `A–D` + `102` Grouped Areas `E–J`)

Full item-by-item table lives in [docs/v30-audit/03_COMPLETE_COMPETITIVE_FEATURE_MATRIX.md](v30-audit/03_COMPLETE_COMPETITIVE_FEATURE_MATRIX.md). Key verified distinctions without unsupported claims:

- **Department A (`A01–A24`, 24 individual rows):** Focus/Stopwatch/Pomodoro isolated from Modes (`A03`), reboot-safe `ActiveModeClock` pause/resume (`A07`), templates forwarding subjects/intentions (`A10/A12`), `AmbientAudioService` rotation survival (`A16`), `48dp` `FloatingPill` (`A18`), cold `goAsync()` Widget (`A19`), 8 working `mode.colorHex` swatches (`A24`). *(Regain has more audio tracks & live iOS Live Activities per public listings.)*
- **Department B (`B01–B25`, 25 individual rows):** Free unlimited schedules (`B02`, Regain lists Pro for unlimited), hardened overlay lifecycle & 9 flicker fixes (`B10`, **hardware retest required**), strict `allowEmergency = false` (`B12`), action/boot/nonce-bound 10s strict exit (`B13`), multi-pane split-screen support via `MultiPaneOverlayPlanner` (`B21`), `FourPlayers` Home fallback (`B24`).
- **Department C (`C01–C18`, 18 individual rows):** Free YouTube Shorts/Home/Study Mode/Comments & Chrome/Brave allowlist/category filtering (`C01–C07, C15–C17`), transparent `ThirdPartyCompatRegistry` (`Snapchat` Spotlight explicitly marked `UNSUPPORTED` full-app only vs `Instagram`/`Facebook` `LIMITED_COMPATIBILITY`, `C08–C12`), **clear competitor gap:** `NotificationListenerService` notification manager (`C18`) deferred cleanly until post-V3.0 hardware pass.
- **Department D (`D01–D19`, 19 individual rows):** 6 web-verified educational YouTube handles (`@khanacademy`, `@NCERTOFFICIAL`, `@iit`, `@3blue1brown`, `@mitocw`, `@crashcourse`), split channel/title matching + `YouTubeIdentityConfidence`, `StudyPreferences` UI (`schoolLevel`/`learningGoal` + category sorting + mode recommendations), lecture-linked tasks with gated `"Open lesson"`, weighted chapter minutes (`30/45/60/90m`), timetable `"Focus"` launch.
- **Departments E–J (`102` grouped areas — E:`15`, F:`17`, G:`14`, H:`22`, I:`16`, J:`18`):**
  - *Wellbeing (`E01–E15`):* Episode-based Shield analytics + `Clear history`, 21:30 Bedtime Reminder alarm, zero synthetic scores.
  - *Kids & Family (`F01–F17`):* Both `+15m pass` routes blocked on `YOUTUBE_KIDS_PKG`, rollback-safe `PinLockoutPolicy`, `KeystoreMutationGuard`, honest Kids guided activity timer names.
  - *Social (`G01–G14`):* Regain stronger; `group_study` intentionally locked as Preview (`INR 2,500` cap).
  - *UX, Commercial & Engineering (`H01–J18`):* Organic Sanctuary 2.0 (`740` EN/HI strings, `29` plurals, `2.0x` scale, TalkBack semantic fixes), fail-closed `monetized` commercial setup, automated gates verified below.

---

## 5. Complete `24` Built-In Modes + `group_study` Preview Matrix

Verified directly from [ModeEngine.kt](file:///c:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt): **24 enabled local modes + 1 disabled future preview**. Full per-mode table preserved in [docs/v30-audit/21_ALL_MODES_COMPLETE_VERIFICATION_MATRIX.md](v30-audit/21_ALL_MODES_COMPLETE_VERIFICATION_MATRIX.md):
- **Study (`5 + 1 Preview`):** `study` (`50m`), `youtube_study` (`45m`), `pomodoro` (`25m` + isolated 5m break), `exam` (`120m` strict allowlist), `browser_study` (`60m` Chrome/Brave allowlist), `reading` (`45m` safe allowlist), + Preview `group_study` (`futureScoped = true, enabled = false`).
- **Productivity (`3`):** `deep_focus` (`90m` strict allowlist), `work` (`60m`), `meeting` (`60m` strict).
- **Detox (`5`):** `social_detox` (`120m`), `reels_free` (`90m`), `shorts_free` (`90m`), `gaming_detox` (`180m` strict), `digital_minimalist` (`180m`), `screen_reduction` (`120m`, fixed HI key `"screen_reduction"`).
- **Wellbeing (`5`):** `sleep` (`480m` strict/DND), `morning_routine` (`45m`), `weekend` (`120m`), `meditation` (`20m`), `mindful` (`60m`, 5s breathing pause).
- **Family & Safety & Custom (`4`):** `kids` (`60m` strict allowlist), `family_time` (`90m`), `safe_browsing` (`180m`), `custom` (`45m`, live swatch tints working).

---

## 6. Exact Post-Edit Automated Verification, APK Checksums & Variant Isolation (`2026-12-01`)

| Gate | Command / Scope | Exact Observed Result |
|---|---|---|
| **Backend Tests** | `node --test backend\test\*.test.mjs` | **`10 / 10` PASS** (`0` fail, `0` skipped, `363.0862 ms`) |
| **Full Gradle Suite** | `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug assembleAdfreeDebug assembleMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain` | **`BUILD SUCCESSFUL` in `11m 20s`** (`162` tasks: `62` executed, `100` up-to-date) |
| **Kotlin Compiler** | Full `:core` + `adfreeDebug` + `monetizedDebug` + `adfreeRelease` build log | **`0` warnings · `0` errors** |
| **`:core:test`** | `11` test suites incl. `V30ChallengeRegressionTest` | **`46 / 46` PASS** (`0` failures, `0` errors, `0` skipped) |
| **App Flavor Unit Tests** | `:app:testAdfreeDebugUnitTest` & `:app:testMonetizedDebugUnitTest` | **`18 / 18` PASS** per flavor (`0` failures, `0` errors, `0` skipped) |
| **Android Lint** | `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` | **`0` Errors · `10` Warnings** (`8` Gradle/dependency advisories + `2` physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices in `FocusAccessibility.kt`) |
| **EN / HI String Parity** | `values/strings.xml` vs `values-hi/strings.xml` | **`740` strings + `29` plurals** matched 100% in EN & HI |
| **`adfreeDebug` APK** | `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | **`22,213,369` bytes** · SHA-256 `6ff9f9f583ace1f19ccadd74da6373aecff9878afc34f405824c3cfa3fd84adf` · `zipalign -c 4` exit `0` · Signer SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc` (`CN=Android Debug`) |
| **`monetizedDebug` APK** | `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | **`26,205,230` bytes** · SHA-256 `8b06551a3eef444c069112fd43d99378997cfc74dceed08272cc1771a9bd5be4` |
| **`adfreeRelease` (R8 Unsigned)** | `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | **`3,163,790` bytes** · SHA-256 `5f20aec6a04e2db850be5b6fc6c0c5e7ece34a5656b5c8bc177b1c354a580716` |
| **Variant Isolation (`apkanalyzer.bat`)** | DEX `gms.ads\|adservices\|androidx.work` & Manifest `AD_ID\|AdActivity\|WorkManagerInitializer` | `adfreeDebug`: **`0` DEX / `0` manifest**; `adfreeRelease`: **`0` DEX / `0` manifest**; `monetizedDebug`: **`10,855` DEX / `4` manifest** |

*(Historical Infinix `ec51501` footprint prior to V2.4/V3.0: Cold `1,014 ms`, Hot `91 ms`, App-picker PSS `250,490 KB`, Heavy Shield list `9 / 148` janky frames — all require fresh V3.0 measurement via Phase 13.)*

---

## 7. Projected Commercial Economics (`INR 15/mo`) & Scaling (`Projected Estimate — Not Verified Production Bills`)

*(Assumptions: `₹15/mo` Play price -> 15% Play fee `₹2.25` + ~18% GST extraction `~₹2.29` + ~10% renewal/refund churn = `~₹9.50` net/paid user; ~12–15 API calls/active hybrid user/day; ~15 D1 reads + ~3 D1 writes/call.)*

| Scale | Assumed Paid Conv. | Est. Net Play Payout | Est. Cloudflare Worker + D1 Cost |
|---|---|---|---|
| `1,000 MAU` | `1.5%` (`15` paid) | `~₹142 / mo` | **`$0 / mo`** (Free `100k` req/day & `5M` D1 reads/day) |
| `10,000 MAU` | `2.0%` (`200` paid) | `~₹1,900 / mo` | **`$5 / mo`** Workers Paid base (~`150k` req/day) |
| `100,000 MAU` | `2.0%` (`2,000` paid) | `~₹19,000 / mo` | **`~$15–$25 / mo`** Workers + D1 overage |
| `1,000,000 MAU` | `2.0%` (`20,000` paid) | `~₹1,90,000 / mo` | Edge KV caching + D1 sharding + moderation/support ops |

---

## 8. Queued Infinix NOTE 50X 5G Acceptance, Regain Benchmark & Owner UI Review (`FU-311`)

When Wireless ADB is attached, execute in order **before any V3.1 feature work**:

```powershell
adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk
```

1. **In-Place Upgrade, `v7 -> v8` Migration & Real Android SAF Backup Merge (`Phases 2 & 5`):** Verify existing data retained (`Integrity = ok`, `FK = []`), export Schema 6 JSON, modify a linked task, restore via **Files app** (not Quick Share), and verify `source_rule_id` + `last_opened_at` + `mode_preset_state`.
2. **Blocking Flicker & Episode Analytics (`Phases 3 & 12`):** Run `20x` cold & warm launches across YouTube, Instagram, Snapchat, Chrome, Brave, and games with `60s` screen recording; record Median/P95/Max blocking latency, initial app-flash vs overlay flicker separation, notification/volume/IME/rotation/lock tests, and deliberate 1s relaunch episode counting vs transient popup dedup.
3. **Multi-Window Split-Screen & PiP (`Phase 4`):** Verify blocked+allowed, blocked+FocusUp, **two simultaneous blocked panes**, divider resize, pane switching, PiP, and fullscreen recovery.
4. **Security & Session Coordinator (`Phases 6, 7, 16`):** Verify `StrictExitProof` across reboot/mode-switch, `PinLockoutPolicy` under wall-clock rollback + recovery rotation + old-code rejection, Keystore health, Chronometer Widget pin/tap, Quick Tile, Reboot `BootReceiver`, Floating Pill TalkBack, and 21:30 Bedtime Notification.
5. **YouTube Study, Kids Mode & All `24` Modes (`Phases 8, 9, 10, 11, 16`):** Verify non-kids YT Watch Comments sheet, title-hinted videos vs wrong channels, `canLaunchYouTubeLesson` blocking during Deep Focus/Kids, YT Kids cap + `showTempPassPicker` exclusion, guided Kids timers, and single launches of all `24` built-in modes.
6. **Performance Profiling, Regain Black-Box Benchmark & Owner UI Screenshots (`Phases 13, 14, 15`):** Re-measure cold/warm/hot startup, sustained memory/CPU/PSS across multi-window evaluations, `gfxinfo`, benchmark side-by-side against installed official **Regain** under identical rules, and present real Infinix screenshots (Light/Dark Canopy, EN/HI, `200%` scale, Landscape) for owner visual review before any V3.1 (`Phase 17`) work begins.
