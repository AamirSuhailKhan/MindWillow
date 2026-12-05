# FocusUp (`com.stillfocus.app`) — Single Master Status, Architecture & Verification Document

> **Honesty & Provenance Rule:** Every build number, checksum, test count, and hardware observation in this document comes from direct repository/tool inspection up to **`2026-12-05`**. Consolidated Batch 1–3 (`4499e0e`, APK `E5E7A072E2...`) passed live hardware gates on **Infinix NOTE 50X 5G** (`12/12` `com.JindoBlu.FourPlayers` reopen stress, YouTube Study Mode feed block, `Block Reels & Shorts`, Dark/Light/Landscape UI, `0` StrictMode/crash errors). Post-inspection UI fix **`726b4ff`** (APK `C02A9139...`, 2-line wrap on `FocusScreen` Pomodoro break `TextButton`s) passed local `:core:test` (`60/60`), `:app:testAdfreeDebugUnitTest` (`24/24`), `:app:lintAdfreeDebug` (`0` errors / `15` warnings), and `:app:assembleAdfreeDebug`, and awaits `adb install -r` (`DEVICE_UNVERIFIED`). Historical `V2.1` (`777a9a6`) and `V3.0` (`2026-12-01`) reports remain archived baselines.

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

## 2. Exact Latest Verification (`726b4ff` Local + `4499e0e` Infinix Hardware, `2026-12-05`)

| Check | Exact Result | Scope / Notes |
|---|---|---|
| `:core:test` (`726b4ff`) | **`60 / 60` PASSED** (`0` fail, `0` skip) | `WindowEvidenceRegressionTest` (`3`), `RecoveryEnforcementTest` (`5`), `LivingGardenTest`, `ModeAndSafetyTest`, `V30ChallengeRegressionTest` |
| `:app:testAdfreeDebugUnitTest` (`726b4ff`) | **`24 / 24` PASSED** (`0` fail, `0` skip) | `RecoveryRegressionTest`, `Milestone7AppTest` EN/HI parity, `StageEVerificationTest`, `AppLogicTest` |
| `:app:lintAdfreeDebug` (`726b4ff`) | **`0` Errors · `15` Warnings** | Verified via `app/build/reports/lint-results-adfreeDebug.txt` |
| `:app:assembleAdfreeDebug` (`726b4ff`) | **`BUILD SUCCESSFUL in 2m 40s`** (`22,251,473` B) | `SHA256=C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A` (`DEVICE_UNVERIFIED` pending reconnect) |
| **Infinix NOTE 50X 5G (`4499e0e` APK `E5E7A072...`)** | **`12 / 12` `com.JindoBlu.FourPlayers` · YT Study & Shorts · UI Light/Dark/Land PASS** | `artifacts/device-gate/20261205-141228/device-gate.mp4` (`10,711,941` B), `artifacts/device-gate/verify-4499e0e/*`, `0` StrictMode/Crash lines, `stillfocus.db` (`196,608` B) & `stillfocus_vault.xml` (`958` B) preserved |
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
13. **`726b4ff`** — Wrapped Pomodoro break `TextButton` labels (`maxLines = 2`, `TextAlign.Center`) in [FocusScreen.kt](file:///C:/Users/aamir/FocusUp/app/src/main/java/com/stillfocus/app/ui/screens/FocusScreen.kt#L1002-L1026) after live `720×1600` inspection caught `"Start 5-minute Pomodo..."` ellipsis (`DEVICE_UNVERIFIED` pending reconnect).

---

## 4. Authoritative Feature & Gate Matrix (`2026-12-05`)

| Area | Latest Code State | Honest Verification State | Next Required Action |
|---|---|---|---|
| **Manual Timed Block (`FourPlayers`) & Reopen Guard** | Batch 1 (`efe295c`) | **Hardware PASS (`12/12` on `4499e0e`) + Unit (`60/60`)** | Re-check Notification Shade pull, lock/unlock, & natural countdown expiry on device |
| **YouTube Study Mode & `Block Reels & Shorts`** | Batch 1 (`efe295c`) | **Hardware Partial PASS (`4499e0e`) + Unit** | Verified YouTube Study home block + Shorts block (`reel_watch_fragment_root`) + XOS mini-window block; approved `@khanacademy`/`@3blue1brown` vs unapproved video watch check pending |
| **24 Modes Order (`v9`), Caregiver PIN Vault & Offline Backup (`schema = 6`)** | Preserved (`4499e0e`) | **Unit Verified · Upgrade DB Intact (`196,608` B)** | Verify EN↔HI switch, mode edit order retention, & completed garden sprouting |
| **Botanical Sanctuary UI, Immersive Timer & Break Buttons** | Wrap fix (`726b4ff`) | **Hardware (`4499e0e` Light/Dark/Land) · `726b4ff` Pending** | Install `C02A9139...` via `adb install -r` & visually confirm unwrapped break buttons + `<1m` inside `Session history` |
| **Performance, ANR & `StrictMode` Diagnostics** | `bootCountCache` + IO `produceState` + Debug `StrictMode` | **Hardware PASS (`0` StrictMode / Crash lines on `4499e0e`)** | Pre-existing `12-03` accessibility unbind confirmed as XOS memory-reclaim kill (`exit-info` reason `13`) |
| **GitHub Actions CI ([ci.yml](file:///C:/Users/aamir/FocusUp/.github/workflows/ci.yml))** | Updated (`58321f0`) | **Local Commit Unpushed (`REMOTE_PENDING`)** | Run `git push origin main` when ready so GitHub Actions executes Run #12+ |
| **Play Console, Live Cloudflare Deploy, Live AdMob, `ad-ads.txt`, Legal** | Fail-closed (`11/11` Node tests) | **`BLOCKED_EXTERNAL`** | External owner credentials/accounts after hardware gate passes (`₹0` extra spend) |

---

## 5. Exact Infinix NOTE 50X 5G (`Infinix_X6857B`, `720×1600`, Android 16) Hardware Evidence (`2026-12-05`)

1. **Pre-Upgrade Diagnosis (`14:06 IST` on `2026-12-03` build):**
   - `dumpsys accessibility` showed `FocusAccessibility` under `Crashed services`.
   - `dumpsys activity exit-info com.stillfocus.app` confirmed Transsion/Infinix XOS background memory-reclaim kills (reason `13` subreasons `205` `reclaim_process_avail`, `202` `reclaim_process_start`, `209` `process_mem_abnormal`, and `10` `REMOVE TASK`) — **zero uncaught `AndroidRuntime` crashes**.
2. **In-Place Install & State Preservation (`14:08:16 IST`, build `4499e0e` `E5E7A072...`):**
   - `adb install -r` succeeded (`versionCode=4`, `versionName=2.3.0`, `22,251,473` B).
   - `FocusUp blocking` bound cleanly (`Crashed services: {}`), `user,com.stillfocus.app,10133` battery optimization whitelist active, `stillfocus.db` (`196,608` B) and `stillfocus_vault.xml` (`958` B) intact.
3. **Timed Block Reopen Stress Gate (`.\scripts\device-gate.ps1 -TargetPackage com.JindoBlu.FourPlayers -Reopens 12 -DelayMs 1500`):**
   - **`12 / 12` `overlay=True`** ([device-gate.mp4](file:///c:/Users/aamir/FocusUp/artifacts/device-gate/20261205-141228/device-gate.mp4), `10,711,941` B). Frame-by-frame video review confirmed `1 2 3 4 Player Games is restricted` (`15 min -> 14 min remaining`) covered every launch without game-menu flash and immediately re-asserted after Infinix's `XBOOST AI` transient popup (`00:26 -> 00:28`). Timed block stopped cleanly afterwards.
4. **YouTube Study Mode (`15m`, `14:15 IST`):**
   - Launching YouTube displayed `ACCESSIBILITY_OVERLAY` immediately (`"YouTube Study Mode — YouTube is restricted — YouTube feed distraction paused"`) over `com.google.android.youtube/.app.honeycomb.Shell$HomeActivity` (`yt_study.png`, `yt_windows.txt`, `yt_dump.xml`). Ended mode cleanly afterwards.
5. **`Block Reels & Shorts` (`14:17 IST`):**
   - YouTube Home remained usable (`yt_home_open.png`) while launching `https://www.youtube.com/shorts` triggered `"YouTube is restricted — Short-video feed blocked"` immediately (`yt_shorts_block.png`, `yt_shorts_block.xml` matching `reel_watch_fragment_root` / `reel_recycler` / `reel_watch_player`), and FocusUp also enforced its overlay inside XOS's floating SmartPanel mini-window (`after_end.png`). Toggled `Block Reels & Shorts` back OFF cleanly.
6. **UI, Dark/Light Sanctuary, Landscape & `StrictMode` (`artifacts/device-gate/verify-4499e0e/`):**
   - Inspected Light Sanctuary (`home.png`, `focus.png`, `focus_scrolled.png`, `focus_running_light.png`, `block.png`, `block_shorts.png`, `block_yt.png`, `plan.png`, `progress.png`, `progress_recent.png`, `more.png`), Dark Canopy (`dark_home.png`, `dark_focus.png`, `dark_more.png`, `dark_more_bottom.png` showing collapsed `Developer info`), and Landscape `NavigationRail` (`focus_land.png`). Restored `System` theme and auto-rotation afterwards.
   - Zero `StrictMode` violations and zero `AndroidRuntime` crash lines across startup/stress logs.
   - One live `720×1600` polish defect caught (`"Start 5-minute Pomodo..."` ellipsis) and fixed in `726b4ff` (`DEVICE_UNVERIFIED` pending reconnect/re-install).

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
