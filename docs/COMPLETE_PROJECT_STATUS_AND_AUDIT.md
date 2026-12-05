# FocusUp (`com.stillfocus.app`) — Single Master Status, Architecture & Verification Document

> **Honesty & Provenance Rule:** Every build number, checksum, test count, and hardware observation in this document comes from direct repository/tool inspection up to **`2026-12-05`**. Both Consolidated Batch 1–3 (`4499e0e`, APK `E5E7A072...`) and the follow-up `720px` break-button wrap fix (**`726b4ff`**, APK `C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A`) passed local `:core:test` (`60/60`), `:app:testAdfreeDebugUnitTest` (`24/24`), `:app:lintAdfreeDebug` (`0` errors / `15` warnings), and physical **Infinix NOTE 50X 5G** verification (`12/12` `com.JindoBlu.FourPlayers` reopen stress, Notification Shade suspend/restore, YouTube Study Mode & Shorts, Dark/Light/Landscape UI, 2-line break wrap, `<1m` `22s` history row, EN↔HI toggle, and `0` StrictMode/Crash lines). Historical `V2.1` (`777a9a6`) and `V3.0` (`2026-12-01`) reports remain archived baselines.

---

## 1. Identity, Architecture & Hard Guardrails

- **Application Identity:** `com.stillfocus.app` · `versionName = "2.3.0"` · `versionCode = 4` · `minSdk = 26` · `compileSdk = 36` · `targetSdk = 36` · Android SQLite `v9` · Local JSON backup `schema = 6`.
- **Two Product Flavors ([app/build.gradle.kts](file:///C:/Users/aamir/FocusUp/app/build.gradle.kts)):**
  - `adfree` (`isDefault = true`, `ADS_ENABLED = false`): Offline-first core with zero AdMob, zero UMP, zero `AD_ID`, zero `AdServices`, and zero `WorkManager` (`gms.ads = 0`, `play.core = 0`, `androidx.work = 0` in DEX).
  - `monetized` (`ADS_ENABLED = true`): Adds Google Play Billing / AdMob / UMP behind fail-closed release guards (`checkProductionConfig`).
- **Actual Codebase Stack (Must Preserve Per [AGENTS.md](file:///C:/Users/aamir/FocusUp/AGENTS.md)):**
  - **Core Engine (`core/`):** Pure-Kotlin policy and state modules — [ModeEngine.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt), [OverlayLifecycleController.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/OverlayLifecycleController.kt), [WindowEvidencePolicy.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/WindowEvidencePolicy.kt), [YouTubeAndBrowser.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/YouTubeAndBrowser.kt), [Rules.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/Rules.kt), [LocalBackupCodec.kt](file:///C:/Users/aamir/FocusUp/core/src/main/kotlin/com/stillfocus/core/LocalBackupCodec.kt).
  - **Client Storage ([Store.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/Store.kt)):** Raw `SQLiteOpenHelper` (`stillfocus.db` v9) + Keystore-encrypted caregiver vault (`stillfocus_vault.xml`), reactive `StateFlow<StoreSnapshot>`, monotonic timers (`wall + elapsed + bootCount`), and `AlarmManager` scheduling ([FocusScheduler.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/FocusScheduler.kt)). **Not Room; not `WorkManager`.**
  - **Accessibility Shield ([FocusAccessibility.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/FocusAccessibility.kt) + [AndroidManifest.xml](file:///C:/Users/aamir/FocusUp/app/src/main/AndroidManifest.xml)):** Service `.FocusAccessibility` bound via `BIND_ACCESSIBILITY_SERVICE`, drawing persistent in-place `TYPE_ACCESSIBILITY_OVERLAY` (`PixelFormat.OPAQUE`, `FLAG_NOT_FOCUSABLE`, `windowAnimations = 0`). **Does not require `SYSTEM_ALERT_WINDOW` or Room.**
  - **Media Audio ([AmbientAudioService.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/AmbientAudioService.kt)):** Dedicated `foregroundServiceType="mediaPlayback"` service strictly for ambient sound playback (never misused to hold silent timers).
  - **Optional Monetized Backend ([backend/src/index.mjs](file:///C:/Users/aamir/FocusUp/backend/src/index.mjs) + [0001_init.sql](file:///C:/Users/aamir/FocusUp/backend/migrations/0001_init.sql)–`0003`):** Cloudflare Workers + D1 SQLite strictly for subscription/reward verification (`claim_id UNIQUE`). **Not Neon Postgres; zero accessibility or off-device telemetry upload.**

---

## 2. Exact Latest Verification (`726b4ff` Local + `4499e0e`/`726b4ff` Infinix Hardware, `2026-12-05`)

| Check | Exact Result | Scope / Notes |
|---|---|---|
| `:core:test` (`726b4ff`) | **`60 / 60` PASSED** (`0` fail, `0` skip) | `WindowEvidenceRegressionTest` (`3`), `RecoveryEnforcementTest` (`5`), `LivingGardenTest`, `ModeAndSafetyTest`, `V30ChallengeRegressionTest` |
| `:app:testAdfreeDebugUnitTest` (`726b4ff`) | **`24 / 24` PASSED** (`0` fail, `0` skip) | `RecoveryRegressionTest`, `Milestone7AppTest` EN/HI parity, `StageEVerificationTest`, `AppLogicTest` |
| `:app:lintAdfreeDebug` (`726b4ff`) | **`0` Errors · `15` Warnings** | Verified via `app/build/reports/lint-results-adfreeDebug.txt` |
| `:app:assembleAdfreeDebug` (`726b4ff`) | **`BUILD SUCCESSFUL in 2m 40s`** (`22,251,473` B) | `SHA256=C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A` (**DEVICE VERIFIED**) |
| **Infinix NOTE 50X 5G (`4499e0e` + `726b4ff`)** | **Hardware PASS (`12/12` reopen + Shade + YT Study/Shorts + UI + `<1m` + EN↔HI)** | `artifacts/device-gate/20261205-141228/device-gate.mp4` + `verify-4499e0e/*` + `verify-726b4ff/*`, `0` StrictMode/Crash lines, `stillfocus.db` (`200,704` B) & `stillfocus_vault.xml` (`958` B) preserved |
| `:app:testMonetizedDebugUnitTest` & `:app:lintMonetizedDebug` (`2026-12-03` baseline) | `24 / 24` PASSED · `0` Errors / `15` Warnings | Verified prior to `726b4ff` 2-line wrap edit |
| `node --test backend\test\*.test.mjs` | **`11 / 11` PASSED** (`625.1713 ms`) | Unchanged `backend/` since `71e4134`; includes concurrent atomic `checkRateLimit` burst + window reset |

---

## 3. Chronological Recovery & Hardening Commits (Unpushed Locally Ahead of `b912766`)

1. **`10b0ddf`** — Merged Dec 02 window-evidence enforcement (`WindowEvidencePolicy`, `HoldTransient` guards on speculative own/IME/rootless transitions, new-app transition wake signal, `onUnbind` cleanup, `FLAG_NOT_FOCUSABLE`, YouTube explicit feed precedence over stale watch metadata).
2. **`0b2320c`** — Integrated searchable modal block picker (`GardenQuickBlock.kt`, explicit draft vs active timed rule, atomic save), `260.dp` `LivingFocusLandscape`, and recovery docs.
3. **`71e4134`** — Replaced two-step rate limiter read/write in [backend/src/index.mjs](file:///C:/Users/aamir/FocusUp/backend/src/index.mjs#L79-L90) with single atomic SQLite `INSERT ... ON CONFLICT ... RETURNING count` + burst test (`11/11`).
4. **`58321f0`** — Fixed [.github/workflows/ci.yml](file:///C:/Users/aamir/FocusUp/.github/workflows/ci.yml) (removed broken `setup-android@v3`, switched to runner `$ANDROID_HOME/.../sdkmanager` for `platforms;android-36`/`build-tools;36.0.0`, pointed upload artifact to `app/build/outputs/apk/adfree/debug/*.apk`) and updated stale root [README.md](file:///C:/Users/aamir/FocusUp/README.md) from `v8` to `v9`.
5. **`4f890f2`** — Added [scripts/device-gate.ps1](file:///C:/Users/aamir/FocusUp/scripts/device-gate.ps1) automating `force-stop` -> launch cycles + `screenrecord` + `FocusShield` logcat capture.
6. **`df3017b`** — Fixed `Store.setFocusBlockSelectionAsync` to inspect actual `.commit()` boolean result and return it on `Dispatchers.Main`; audited all UI `Store` call sites (`Dispatchers.IO` / `ioScope` confirmed).
7. **`fcfaceb`** — Added debug-only (`BuildConfig.DEBUG`) non-fatal `StrictMode` `penaltyLog()` in [StillFocusApp.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/StillFocusApp.kt#L11-L26) + regression coverage.
8. **`b754115`** — Added `@Volatile` `bootCountCache` (`Store.kt`), eliminated UI-thread DB read via `canEditTimedBlocks(snap.parentConfig)`, and offloaded `hasBlocking` / `hasUsage` / `computeShieldHealth` onto `Dispatchers.IO` via `produceState`.
9. **`4440527`** — Recorded in-place Infinix NOTE 50X 5G install (`20:06:30 IST`, build `b754115`, `FocusUp blocking` bound, `Crashed services: {}`, `stillfocus.db` `192,512` B preserved).
10. **`efe295c`** — Added 800 ms `recentLaunch` timed-block reopen recovery guard (`!systemShadeExpanded`, `lastWindowStatePkg` in `timedAppBlock.packages`) and `ytAllowStreak` (`< 2` hold inside `com.google.android.youtube` on active `youtube_*` overlay).
11. **`80c15b7`** — Rendered narrow running Focus timer edge-to-edge without outer `BotanicalCard`, enriched `LivingFocusLandscape`, grouped idle presets + 8 species chips into one `SanctuaryDividerListCard`, lowered Break buttons to `TextButton`, formatted `<1m` (`<1 मि`) on Recent Sessions, updated label to `"Lock session (10s to end)"`, tucked debug build info behind collapsed `"Developer info"`, and added shared `SanctuaryEmptyState` + `ShieldPermissionRecoveryCard` ([SanctuaryFeedback.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/ui/components/SanctuaryFeedback.kt)).
12. **`4499e0e`** — Added this consolidated status, architecture, and verification reference doc (`BUILD_COMMIT` `4499e0e` installed & tested on Infinix on `2026-12-05`).
13. **`726b4ff`** — Wrapped Pomodoro break `TextButton` labels (`maxLines = 2`, `TextAlign.Center`) in [FocusScreen.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/ui/screens/FocusScreen.kt#L1002-L1026) after live `720×1600` inspection caught `"Start 5-minute Pomodo..."` ellipsis (`DEVICE VERIFIED` on Infinix).
14. **`37cb01b`–`889e83a`** — Consolidated verification evidence, Infinix hardware artifacts, and master status documentation.

---

## 4. Authoritative Feature & Gate Matrix (`2026-12-05`)

| Area | Latest Code State | Honest Verification State | Next / Optional Action |
|---|---|---|---|
| **Manual Timed Block (`FourPlayers`) & Reopen Guard** | Batch 1 (`efe295c`) | **Hardware PASS (`12/12` + `726b4ff` check) + Unit (`60/60`)** | Verified live reopen stress (`4499e0e`) + active overlay on `726b4ff` (`shade_pre.png`) |
| **Notification Shade (`WindowEvidencePolicy`)** | Merged (`10b0ddf`) | **Hardware PASS (`726b4ff`) + Unit** | Expanded Notification Shade suspended overlay (`shade_expanded.png`); collapse restored overlay immediately (`shade_restored.png`) |
| **YouTube Study Mode & `Block Reels & Shorts`** | Batch 1 (`efe295c`) | **Hardware Partial PASS (`4499e0e`) + Unit** | Verified YouTube Study home block + Shorts block (`reel_watch_fragment_root`) + XOS mini-window block; optional post-Dec02 watch-video spot check |
| **24 Modes Order (`v9`), EN↔HI, Caregiver PIN & Backup (`schema = 6`)** | Preserved (`726b4ff`) | **Hardware + Unit Verified (`stillfocus.db` `200,704` B)** | Verified EN↔HI toggle live (`hindi_home.png`, `hindi_focus.png`) and restored `सिस्टम डिफ़ॉल्ट` |
| **Botanical Sanctuary UI, Immersive Timer, `<1m` & Break Wrap** | Wrap fix (`726b4ff`) | **Hardware PASS (`726b4ff` + `4499e0e`)** | Verified Light/Dark/Landscape, 2-line wrapped break buttons (`focus_break_726b4ff.png`), and `22s` row in `Session history` (`session_history_sub1m.png`) |
| **Performance, ANR & `StrictMode` Diagnostics** | `bootCountCache` + IO `produceState` + Debug `StrictMode` | **Hardware PASS (`0` StrictMode / Crash lines)** | Pre-existing `12-03` accessibility unbind confirmed as XOS memory-reclaim kill (`exit-info` reason `13`) |
| **GitHub Actions CI ([ci.yml](file:///C:/Users/aamir/FocusUp/.github/workflows/ci.yml))** | Updated (`58321f0`) | **Local Commits Ready (`REMOTE_PENDING`)** | Run `git push origin main` when ready so GitHub Actions executes Run #12+ |
| **Play Console, Live Cloudflare Deploy, Live AdMob, `ad-ads.txt`, Legal** | Fail-closed (`11/11` Node tests) | **`BLOCKED_EXTERNAL`** | External owner credentials/accounts (`₹0` extra spend) |

---

## 5. Exact Infinix NOTE 50X 5G (`Infinix_X6857B`, `720×1600`, Android 16) Hardware Evidence (`2026-12-05`)

1. **Pre-Upgrade Diagnosis (`14:06 IST` on `2026-12-03` build):**
   - `dumpsys accessibility` showed `FocusAccessibility` under `Crashed services`.
   - `dumpsys activity exit-info com.stillfocus.app` confirmed Transsion/Infinix XOS background memory-reclaim kills (reason `13` subreasons `205` `reclaim_process_avail`, `202` `reclaim_process_start`, `209` `process_mem_abnormal`, and `10` `REMOVE TASK`) — **zero uncaught `AndroidRuntime` crashes**.
2. **In-Place Upgrades & State Preservation (`14:08` `4499e0e` -> `14:47:23` `726b4ff`):**
   - `adb install -r` succeeded cleanly (`versionCode=4`, `versionName=2.3.0`, `C02A9139...`).
   - `FocusUp blocking` bound cleanly (`Crashed services: {}`), `user,com.stillfocus.app,10133` battery whitelist active, `stillfocus.db` (`200,704` B) and `stillfocus_vault.xml` (`958` B) intact.
3. **Timed Block Reopen Stress Gate (`.\scripts\device-gate.ps1 -TargetPackage com.JindoBlu.FourPlayers -Reopens 12 -DelayMs 1500`):**
   - **`12 / 12` `overlay=True`** ([device-gate.mp4](file:///c:/Users/aamir/FocusUp/artifacts/device-gate/20261205-141228/device-gate.mp4), `10,711,941` B). Frame-by-frame review confirmed `1 2 3 4 Player Games is restricted` (`15 min -> 14 min remaining`) covered every launch without game-menu flash and immediately re-asserted after Infinix's `XBOOST AI` transient popup (`00:26 -> 00:28`). Timed block stopped cleanly afterwards.
4. **Notification Shade Suspend & Restore (`726b4ff`, `14:55 IST`):**
   - Expanding `cmd statusbar expand-notifications` over blocked `com.JindoBlu.FourPlayers` suspended `ACCESSIBILITY_OVERLAY` cleanly (`shade_expanded.png`, `shade_expanded_win.txt`); collapsing `cmd statusbar collapse` immediately re-attached `Window #0 ACCESSIBILITY_OVERLAY` (`shade_restored.png`, `shade_restored_win.txt`). Stopped test block cleanly (`after_stopb.png`).
5. **YouTube Study Mode (`15m`) & `Block Reels & Shorts` (`4499e0e`):**
   - YouTube Study Mode blocked YouTube Home immediately (`yt_study.png`, `yt_windows.txt`).
   - `Block Reels & Shorts` allowed YouTube Home (`yt_home_open.png`) while immediately blocking `https://www.youtube.com/shorts` via `reel_watch_fragment_root` / `reel_recycler` (`yt_shorts_block.png`, `yt_shorts_block.xml`), and enforced overlay protection inside XOS's floating SmartPanel mini-window (`after_end.png`).
6. **UI, Dark/Light Sanctuary, Landscape, `<1m`, EN↔HI & `StrictMode` (`verify-4499e0e/` + `verify-726b4ff/`):**
   - Verified 2-line wrapped Pomodoro break buttons (`focus_break_726b4ff.png`), `<1m` `22s` row in `Completed Focus Sessions` (`session_history_sub1m.png`), full Hindi switch (`hindi_home.png`, `hindi_focus.png`) + clean restore to `सिस्टम डिफ़ॉल्ट` (`home_en.png`), Dark Canopy (`dark_*.png`), running card-less `Focus` timer (`focus_running_light.png`), and Landscape `NavigationRail` (`focus_land.png`).
   - Zero `StrictMode` violations and zero `AndroidRuntime` crashes across all captures (`final-after-hi.txt`, `Crashed services: {}`).

---

## 6. Monetization, External Release Gates & Platform Boundaries (`₹0` Extra Spend)

- **Strictly Free Offline Core (`adfree` Default Flavor):** Core app blocking, timed blocks, Study/Kids presets, YouTube Study Mode, Focus Garden, Planner, Insights, and local JSON backup remain 100% free and offline with zero telemetry or cloud accessibility uploads.
- **Deferred External Release Blockers (`BLOCKED_EXTERNAL`, until hardware gate closes):**
  - **Play Console & Store Setup:** Play Developer registration, Production Release Signing / Play App Signing keystore, Data Safety / Privacy Policy (`website/privacy.html` & `website/terms.html`), and Closed Testing track (`12` testers for `14` days).
  - **Cloudflare Worker (`monetized` only):** Provision live Cloudflare D1 database/secrets (`wrangler.toml` stays untracked), enforce `1..720` contract & `claim_id UNIQUE` (`11/11` local Node tests pass).
  - **AdMob / UMP / Billing (`monetized` only):** Live AdMob App ID & unit IDs, `app-ads.txt`, UMP GDPR/child gating, and Play Billing subscription SKU (`>= ₹15/mo` floor); keep `checkProductionConfig` fail-closed until live keys/legal URLs exist.
- **Known Android / Infinix XOS Platform Boundaries (Documented Honestly, Never Bypassed):**
  - `am force-stop` / XOS background kill unbinds Accessibility until user re-enables (caught by `ShieldHealth` recovery UI + `dumpsys activity exit-info` root-cause confirmation).
  - `ACCESS_RESTRICTED_SETTINGS` sideload restriction on Android 13–16 and XOS transient `XBOOST AI` / SmartPanel mini-window overlays.

---

## 7. Historical Baseline Index (Superseded Context)

- **V2.1 (`777a9a6`) Audit Blockers (`FU-001`..`FU-026`):** [PRODUCTION_BLOCKERS.md](file:///C:/Users/aamir/FocusUp/artifacts/full-device-audit/reports/PRODUCTION_BLOCKERS.md) — archived initial defect list.
- **Stage E V2.3.0 (`ec51501`) Issue Matrix:** [FINAL_MASTER_ISSUE_RESOLUTION_MATRIX.md](file:///C:/Users/aamir/FocusUp/artifacts/stage-e-release-candidate/reports/FINAL_MASTER_ISSUE_RESOLUTION_MATRIX.md) — pre-Dec02 Stage E resolution matrix (`SD-01..SD-13`, `FU-EXT-01/02`, `FU-UNV-01a..01g`).
- **V3.0 (`2026-12-01`) Physical Device Baseline (`FU-301`..`FU-312`):** [14_MASTER_ISSUE_TRACKER.md](file:///C:/Users/aamir/FocusUp/docs/v30-audit/14_MASTER_ISSUE_TRACKER.md) & [V30_FULL_DEVICE_TESTING_AND_FIX_REPORT.md](file:///C:/Users/aamir/FocusUp/docs/V30_FULL_DEVICE_TESTING_AND_FIX_REPORT.md) — pre-v9 / pre-Dec02 Infinix run (`20x` launches, `0.31%` jank, `YouTube 21.47.483`).
- **Pre-Recovery Backup Archive:** Untracked `MindWillow-Latest-Broken-Baseline.zip` (`1,146,216` B, `SHA256=cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`) preserved at repo root.
- **Per-Stage Performance Comparison (`777a9a6` vs `55b2955` vs `ec51501`):** [PERFORMANCE_REPORT.md](file:///C:/Users/aamir/FocusUp/docs/PERFORMANCE_REPORT.md) (`Cold Start 2,780 ms -> 1,014 ms`, `Hot Start 139 ms -> 91 ms`).

---

## 8. Exact Windows Execution Commands (Remaining `726b4ff` Check & Optional Push)

```powershell
# A. Run full local verification suite
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:lintAdfreeDebug :app:assembleAdfreeDebug --no-daemon --console=plain
node --test backend\test\*.test.mjs

# B. Connect Infinix NOTE 50X 5G over USB or Wireless ADB & install 726b4ff WITHOUT wiping data
adb pair <PAIR_IP>:<PAIR_PORT> <6_DIGIT_CODE>   # only needed if Wireless debugging dropped pairing
adb start-server; Start-Sleep -Seconds 5; adb devices -l
adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk

# C. Verify Accessibility service + run live reopen stress gate (when exactly 1 device is attached)
adb shell settings get secure enabled_accessibility_services
adb shell dumpsys accessibility | findstr /i "FocusUp FocusAccessibility Bound Crashed"
powershell -ExecutionPolicy Bypass -File .\scripts\device-gate.ps1 -TargetPackage com.JindoBlu.FourPlayers

# D. Capture StrictMode, FocusShield & crash evidence
adb logcat -d -s FocusShield:* StrictMode:* AndroidRuntime:E > device-evidence.txt

# E. Push local commits to GitHub ONLY when explicitly ready for remote CI
git push origin main
```

*Detailed companion tables live in [VERIFICATION.md](file:///C:/Users/aamir/FocusUp/docs/VERIFICATION.md), [FEATURE_STATUS.md](file:///C:/Users/aamir/FocusUp/docs/FEATURE_STATUS.md), and [TEST_PLAN.md](file:///C:/Users/aamir/FocusUp/docs/TEST_PLAN.md).*
