# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v9`, Backup `schema = 6`)

> **Verification Honesty Rule:** On **`2026-12-05`**, the Consolidated Batch 1–3 build (`4499e0e`, APK SHA-256 `E5E7A072E208DFF6FAD04AD35B0267A402D5EF1C3365406DC6468C11C61A914F`) was installed in place on the physical **Infinix NOTE 50X 5G** (`Infinix_X6857B`, `720×1600`) and passed live reopen stress (`12/12` `com.JindoBlu.FourPlayers`), YouTube Study Mode feed block, `Block Reels & Shorts` (`https://www.youtube.com/shorts`), Dark/Light/Landscape UI inspection, and `StrictMode`/crash checks. A single `720px` text-truncation fix (`FocusScreen.kt` Pomodoro break `TextButton`s `maxLines = 2`, commit `726b4ff`, APK `C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A`) passed local tests/lint/assembly afterwards; its `adb install -r` is **`DEVICE_UNVERIFIED`** because Wireless ADB timed out during the build.

---

## 1. Latest Automated Verification (`2026-12-05`, commit `726b4ff`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Core Unit Tests** | `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:lintAdfreeDebug --console=plain` | **`60 / 60` PASSED** (`0` fail, `0` err, `0` skip via `core/build/test-results/test/*.xml`) |
| **App Flavor Unit Tests (`adfree`)** | `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:lintAdfreeDebug --console=plain` | **`24 / 24` PASSED** (`0` fail, `0` err, `0` skip via `app/build/test-results/testAdfreeDebugUnitTest/*.xml`) |
| **Android Lint (`adfreeDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug --console=plain` | **`0` errors · `15` warnings** (`app/build/reports/lint-results-adfreeDebug.txt`) |
| **Latest Debug APK (`adfree`, `726b4ff`)** | `.\gradlew.bat :app:assembleAdfreeDebug --console=plain` | **`BUILD SUCCESSFUL in 2m 40s`** (`22,251,473` bytes · `SHA256=C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A`, `DEVICE_UNVERIFIED`) |
| **Prior Batch Baseline (`monetized` & Release, `2026-12-03`)** | `.\gradlew.bat :app:testMonetizedDebugUnitTest :app:lintMonetizedDebug :app:assembleAdfreeRelease` | `24 / 24` PASSED, `0` errors / `15` warnings (`monetized` & `adfreeRelease` predate the `726b4ff` 2-line wrap edit) |
| **Cloudflare Worker Backend Suite** | `node --test backend\test\*.test.mjs` | **`11 / 11` PASSED** (`625.1713 ms`, `0` fail, `0` skipped; `backend/` unchanged since `71e4134`) |

---

## 2. Fresh APK Artifacts & SHA-256 Checksums

| Artifact | Byte Size | SHA-256 | Notes |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` (`726b4ff`) | `22,251,473` bytes | `C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A` | Current disk APK with 2-line Pomodoro break wrap fix (`DEVICE_UNVERIFIED`, install with `adb install -r`) |
| Tested Batch 1–3 APK (`4499e0e`, `2026-12-05 14:08 IST`) | `22,251,473` bytes | `E5E7A072E208DFF6FAD04AD35B0267A402D5EF1C3365406DC6468C11C61A914F` | Verified live on Infinix NOTE 50X 5G below |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` (`2026-12-03`) | `3,246,790` bytes | `1618B227E978A3D3B19A1BC97ED5AE9A2DA4844BE53B856639B6AC3DDC204835` | Pre-`726b4ff` R8 minified unsigned release APK |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` (`2026-12-03`) | `26,240,258` bytes | `0489DD0A7A3C8CE6E60C01818642FF8193BAA3F9A2E2BC471DEBE75016C90FB7` | Pre-`726b4ff` monetized debug variant |

**Preserved Baseline Backup Archive (`2026-12-01` pre-recovery source snapshot):**
- `MindWillow-Latest-Broken-Baseline.zip`: `1,146,216` bytes · SHA-256 `cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`

---

## 3. Physical Hardware Evidence (`Infinix_X6857B`, `2026-12-05`, Build `4499e0e`)

- **Pre-Upgrade Diagnosis (`14:06 IST` on `2026-12-03` build):** `dumpsys accessibility` showed `FocusAccessibility` under `Crashed services` due to Transsion/Infinix XOS memory-reclaim kills (`dumpsys activity exit-info` reason `13` subreasons `205`/`202`/`209` and `REMOVE TASK`, zero `AndroidRuntime` crashes).
- **In-Place Install & State Preservation (`14:08:16 IST`):** `adb install -r` succeeded (`versionCode=4`, `versionName=2.3.0`, APK `E5E7A072...`); `FocusUp blocking` bound cleanly with `Crashed services:{}`; `stillfocus.db` (`196,608` B), `stillfocus_vault.xml` (`958` B), and battery whitelist (`user,com.stillfocus.app,10133`) preserved.
- **Timed Block Reopen Stress (`14:12 IST`, `.\scripts\device-gate.ps1 -TargetPackage com.JindoBlu.FourPlayers -Reopens 12 -DelayMs 1500`):**
  - **Observed:** **`12 / 12` `overlay=True`** (`artifacts/device-gate/20261205-141228/device-gate.mp4`, `10,711,941` B). Reviewing every recorded frame confirmed zero game-menu flash across 12 `force-stop` launches and immediate recovery over Infinix's transient `XBOOST AI` popup (`00:26` -> `00:28`).
- **YouTube Study Mode (`15m`, `14:15 IST`):**
  - **Observed:** Opening YouTube immediately displayed `ACCESSIBILITY_OVERLAY` (`YouTube Study Mode — YouTube is restricted — YouTube feed distraction paused`) over `com.google.android.youtube/.app.honeycomb.Shell$HomeActivity` (`artifacts/device-gate/verify-4499e0e/yt_study.png` & `yt_windows.txt`).
- **`Block Reels & Shorts` (`14:17 IST`):**
  - **Observed:** YouTube Home stayed usable (`yt_home_open.png`) while launching `https://www.youtube.com/shorts` triggered `"YouTube is restricted — Short-video feed blocked"` immediately (`yt_shorts_block.png` + `yt_shorts_block.xml` matching `reel_watch_fragment_root`/`reel_recycler`). FocusUp also enforced its overlay inside XOS's floating SmartPanel mini-window (`after_end.png`). Toggled `Block Reels & Shorts` back OFF cleanly afterwards.
- **`720×1600` UI, Light/Dark & Landscape Screenshots (`artifacts/device-gate/verify-4499e0e/`):**
  - Verified Light Sanctuary (`home.png`, `focus.png`, `block.png`, `plan.png`, `progress.png`, `more.png`), Dark Canopy (`dark_home.png`, `dark_focus.png`, `dark_more.png`, `dark_more_bottom.png` with collapsed `Developer info`), running card-less `Focus` timer (`focus_running_light.png`), and Landscape `NavigationRail` layout (`focus_land.png`). Restored `System` theme and auto-rotation afterwards.
  - **Defect Found & Fixed in `726b4ff`:** `"Start 5-minute Pomodo..."` truncated in `Focus` idle break row (`focus_scrolled.png`); updated `FocusScreen.kt` `TextButton` labels to `maxLines = 2` + `TextAlign.Center`.
- **`StrictMode` / Crash Logs:** Zero `StrictMode` violations and zero `AndroidRuntime` crashes across startup and stress logs.
- **Remaining Hardware Checks Pending (`DEVICE_UNVERIFIED` on `726b4ff`):**
  1. Reconnect Wireless ADB, run `adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` (`C02A9139...`), and visually confirm the 2-line wrapped Pomodoro break buttons on `Focus`.
  2. Explicitly check a sub-minute (`<60s`) saved session inside `Progress -> Session history` (`<1m` label), `Return Home`, Notification Shade pull over active block (`WindowEvidencePolicy`), screen lock/unlock, rule expiry countdown, EN↔HI language toggle, and an allowed educational YouTube video vs unapproved video.
