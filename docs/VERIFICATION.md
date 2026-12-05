# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v9`, Backup `schema = 6`)

> **Verification Honesty Rule:** On **`2026-12-05`**, both Consolidated Batch 1–3 (`4499e0e`, APK `E5E7A072...`) and the final 2-line wrap fix (`726b4ff`, APK SHA-256 `C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A`) were installed in place on the physical **Infinix NOTE 50X 5G** (`Infinix_X6857B`, `720×1600`, Android 16) and verified live with `stillfocus.db` + `stillfocus_vault.xml` preserved, `Crashed services: {}`, and zero `StrictMode` / `AndroidRuntime` crash lines.

---

## 1. Latest Automated Verification (`2026-12-05`, commit `726b4ff`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Core Unit Tests** | `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:lintAdfreeDebug --console=plain` | **`60 / 60` PASSED** (`0` fail, `0` err, `0` skip via `core/build/test-results/test/*.xml`) |
| **App Flavor Unit Tests (`adfree`)** | `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:lintAdfreeDebug --console=plain` | **`24 / 24` PASSED** (`0` fail, `0` err, `0` skip via `app/build/test-results/testAdfreeDebugUnitTest/*.xml`) |
| **Android Lint (`adfreeDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug --console=plain` | **`0` errors · `15` warnings** (`app/build/reports/lint-results-adfreeDebug.txt`) |
| **Latest Debug APK (`adfree`, `726b4ff`)** | `.\gradlew.bat :app:assembleAdfreeDebug --console=plain` | **`BUILD SUCCESSFUL in 2m 40s`** (`22,251,473` bytes · `SHA256=C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A`, **DEVICE VERIFIED**) |
| **Prior Batch Baseline (`monetized` & Release, `2026-12-03`)** | `.\gradlew.bat :app:testMonetizedDebugUnitTest :app:lintMonetizedDebug :app:assembleAdfreeRelease` | `24 / 24` PASSED, `0` errors / `15` warnings (`monetized` & `adfreeRelease` predate the `726b4ff` 2-line wrap edit) |
| **Cloudflare Worker Backend Suite** | `node --test backend\test\*.test.mjs` | **`11 / 11` PASSED** (`625.1713 ms`, `0` fail, `0` skipped; `backend/` unchanged since `71e4134`) |

---

## 2. Fresh APK Artifacts & SHA-256 Checksums

| Artifact | Byte Size | SHA-256 | Notes |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` (`726b4ff`) | `22,251,473` bytes | `C02A91394864537016F41D3249DB085B2BF314D80441DE3BAE8B83DEB05EF06A` | Installed & verified live on Infinix NOTE 50X 5G (`2026-12-05 14:47:23 IST`) |
| Prior Batch 1–3 APK (`4499e0e`, `2026-12-05 14:08 IST`) | `22,251,473` bytes | `E5E7A072E208DFF6FAD04AD35B0267A402D5EF1C3365406DC6468C11C61A914F` | Verified `12/12` `device-gate.ps1` + YT Study/Shorts + Dark/Light/Landscape UI |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` (`2026-12-03`) | `3,246,790` bytes | `1618B227E978A3D3B19A1BC97ED5AE9A2DA4844BE53B856639B6AC3DDC204835` | Pre-`726b4ff` R8 minified unsigned release APK |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` (`2026-12-03`) | `26,240,258` bytes | `0489DD0A7A3C8CE6E60C01818642FF8193BAA3F9A2E2BC471DEBE75016C90FB7` | Pre-`726b4ff` monetized debug variant |

**Preserved Baseline Backup Archive (`2026-12-01` pre-recovery source snapshot):**
- `MindWillow-Latest-Broken-Baseline.zip`: `1,146,216` bytes · SHA-256 `cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`

---

## 3. Physical Hardware Evidence (`Infinix_X6857B`, `2026-12-05`, `4499e0e` + `726b4ff`)

- **Pre-Upgrade Diagnosis (`14:06 IST` on `2026-12-03` build):** `dumpsys accessibility` showed `FocusAccessibility` under `Crashed services` due to Transsion/Infinix XOS memory-reclaim kills (`dumpsys activity exit-info` reason `13` subreasons `205`/`202`/`209` and `REMOVE TASK`, zero `AndroidRuntime` crashes).
- **In-Place Install & State Preservation (`726b4ff`, `14:47:23 IST`):** `adb install -r` succeeded (`versionCode=4`, `versionName=2.3.0`, APK `C02A9139...`); `FocusUp blocking` bound cleanly (`Crashed services:{}`); `stillfocus.db` (`200,704` B), `stillfocus_vault.xml` (`958` B), and battery whitelist (`user,com.stillfocus.app,10133`) preserved.
- **Timed Block Reopen Stress (`4499e0e`, `.\scripts\device-gate.ps1 -TargetPackage com.JindoBlu.FourPlayers -Reopens 12 -DelayMs 1500`):**
  - **`12 / 12` `overlay=True`** (`artifacts/device-gate/20261205-141228/device-gate.mp4`, `10,711,941` B). Reviewing every recorded frame confirmed zero game-menu flash across 12 `force-stop` launches and immediate recovery over Infinix's transient `XBOOST AI` popup (`00:26 -> 00:28`).
- **Notification Shade Suspend & Restore Over Active Block (`726b4ff`, `14:55 IST`):**
  - Expanded `cmd statusbar expand-notifications` while `1 2 3 4 Player Games` was actively blocked: FocusUp suspended `ACCESSIBILITY_OVERLAY` cleanly so notifications remained unobstructed (`artifacts/device-gate/verify-726b4ff/shade_expanded.png` & `shade_expanded_win.txt`).
  - Collapsed `cmd statusbar collapse`: `Window #0 ACCESSIBILITY_OVERLAY` immediately re-attached (`12 min remaining`, `shade_restored.png` & `shade_restored_win.txt`). Stopped temporary timed block afterwards (`after_stopb.png`).
- **YouTube Study Mode (`15m`) & `Block Reels & Shorts` (`4499e0e`):**
  - YouTube Study Mode immediately displayed `ACCESSIBILITY_OVERLAY` (`"YouTube feed distraction paused"`) over `Shell$HomeActivity` (`yt_study.png`, `yt_windows.txt`).
  - `Block Reels & Shorts` kept YouTube Home accessible (`yt_home_open.png`) while immediately blocking `https://www.youtube.com/shorts` via `reel_watch_fragment_root` / `reel_recycler` (`yt_shorts_block.png`, `"Short-video feed blocked"`), plus blocked XOS SmartPanel floating YouTube mini-window (`after_end.png`).
- **720×1600 UI, Light/Dark, Landscape, `<1m` & EN↔HI (`4499e0e` + `726b4ff`):**
  - **2-Line Break Wrap Fix (`726b4ff`):** Verified `"Start 5-minute Pomodoro break"` wrapped cleanly onto 2 centered lines next to `"Long break"` with zero ellipsis (`focus_break_726b4ff.png`).
  - **`<1m` History (`726b4ff`):** Completed a 15s session and unchecked `"Hide canceled sessions under 1 min"` in `Progress -> Session history`; row rendered cleanly as `2026-12-05 · General 22s` (`session_history_sub1m.png`).
  - **EN↔HI Toggle (`726b4ff`):** Switched to `हिन्दी (Hindi)` via `Settings -> Language`, verified full Hindi Home & Focus UI (`hindi_home.png`, `hindi_focus.png`, including `"5-मिनट पोमोडोरो ब्रेक शुरू करें"`), and restored `सिस्टम डिफ़ॉल्ट` (`home_en.png`) + `Shorts & Reels: Allowed`.
  - **Themes & Orientation (`4499e0e`):** Verified Light Sanctuary, Dark Canopy (`dark_home.png`, `dark_focus.png`, `dark_more_bottom.png` collapsed `Developer info`), card-less running timer (`focus_running_light.png`), and Landscape `NavigationRail` (`focus_land.png`).
- **`StrictMode` / Crash Logs:** Zero `StrictMode` violations and zero `AndroidRuntime` crashes across startup, stress, Notification Shade, and EN↔HI checks (`final-after-hi.txt`, `Crashed services:{}`).
- **Honest Unexecuted Optional Edge Cases on Post-Dec02 Code (Pre-verified in `V3.0` baseline `7925009`/`ec51501`):** physical power reboot (`BootReceiver`), home-screen widget pin, live TalkBack speech traversal, lock/unlock countdown expiry, and approved `@khanacademy` vs unapproved YouTube watch-video playback.
