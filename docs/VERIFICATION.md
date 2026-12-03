# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v9`, Backup `schema = 6`)

> **Verification Honesty Rule:** Automated checks, exact APK checksums, Lint XML counts, and `apkanalyzer.bat` checks below reflect direct observations on **`2026-12-03`** after merging `MindWillow-Dec02-Recovery-source.zip` (`DEC02_RECOVERY_README.md`) plus atomic `checkRateLimit`, `setFocusBlockSelectionAsync` commit propagation, `StrictMode` debug logging, `bootCount` volatile caching, and UI `produceState`/`Dispatchers.IO` offloading into `C:\Users\aamir\FocusUp`. At **`20:06 IST`**, the rebuilt `b754115` `app-adfree-debug.apk` (`D12F394047...`) was installed in place via `adb install -r` onto **Infinix NOTE 50X 5G** (`INSTALL_AND_BIND_VERIFIED`, preserving `stillfocus.db`, PIN vault, and bound `FocusUp blocking` service) for live manual owner QA (`OWNER_TESTING_READY`). Runtime acceptance items in Section 3 await manual/scripted execution on device.

---

## 1. Latest Post-Merge Automated Verification (`2026-12-03`, `.\scripts\verify-recovery.ps1`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Core Unit Tests** | `.\gradlew.bat :core:test --no-daemon --console=plain` | **`60 / 60` PASSED** (`0` failures, `0` errors, `0` skipped; includes `WindowEvidenceRegressionTest` (3 methods), `RecoveryEnforcementTest`, `LivingGardenTest`, `ModeAndSafetyTest`, `V30ChallengeRegressionTest`) |
| **App Flavor Unit Tests (`adfree`)** | `.\gradlew.bat :app:testAdfreeDebugUnitTest --no-daemon --console=plain` | **`24 / 24` PASSED** (`0` failures, `0` errors, `0` skipped; includes `RecoveryRegressionTest` with `setFocusBlockSelectionAsync` & `StrictMode` checks) |
| **App Flavor Unit Tests (`monetized`)** | `.\gradlew.bat :app:testMonetizedDebugUnitTest --no-daemon --console=plain` | **`24 / 24` PASSED** (`0` failures, `0` errors, `0` skipped) |
| **Android Lint (`adfreeDebug` & `monetizedDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug` | **`0` Errors · `15` Warnings** in both `lint-results-adfreeDebug.xml` and `lint-results-monetizedDebug.xml` |
| **Variant Assemblies & R8 Release** | `.\gradlew.bat :app:assembleAdfreeDebug :app:assembleMonetizedDebug :app:assembleAdfreeRelease` | **`BUILD SUCCESSFUL`** (`162` actionable tasks across `verify-recovery.ps1`) |
| **Cloudflare Worker Backend Suite** | `node --test backend\test\*.test.mjs` | **`11 / 11` PASSED** (`625.1713 ms`, `0` fail, `0` skipped; includes atomic `checkRateLimit` concurrent burst + window reset test) |

---

## 2. Fresh APK Artifacts & SHA-256 Checksums (`2026-12-03`)

| Artifact | Byte Size | SHA-256 | Notes (`apkanalyzer.bat`) |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | `22,248,393` bytes | `D12F394047474A6BA74748B0B9D4AD1E969A43FA42BE72130559B809020DF138` | Latest debug build (`bootCountCache`, IO `produceState` permission/health reads, `StrictMode` debug `penaltyLog()`, `setFocusBlockSelectionAsync` commit fix), ready for `adb install -r` |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,246,790` bytes | `1618B227E978A3D3B19A1BC97ED5AE9A2DA4844BE53B856639B6AC3DDC204835` | R8 minified unsigned release APK |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,240,258` bytes | `0489DD0A7A3C8CE6E60C01818642FF8193BAA3F9A2E2BC471DEBE75016C90FB7` | Monetized variant (`gms.ads`, UMP & Billing included for adult `18+` gating) |

**Preserved Baseline Backup Archive (`2026-12-01` pre-recovery source snapshot):**
- `MindWillow-Latest-Broken-Baseline.zip`: `1,146,216` bytes · SHA-256 `cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`

---

## 3. Physical Hardware Status (`INSTALL_AND_BIND_VERIFIED` · `OWNER_TESTING_READY`)

- **In-Place Hardware Install (`2026-12-03 20:06:30 IST`):** Installed `app-adfree-debug.apk` (`SHA256=D12F394047474A6BA74748B0B9D4AD1E969A43FA42BE72130559B809020DF138`) onto **Infinix NOTE 50X 5G** (`adb-141303153C025110-ND8CNC._adb-tls-connect._tcp`, `192.168.1.2:35853`, `Infinix_X6857B`, Android 16) via `adb install -r` (`Success`, `versionCode=4`, `versionName=2.3.0`, `firstInstallTime=2026-12-01 17:05:56`, `lastUpdateTime=2026-12-03 20:06:30`).
- **Preserved State & Service Bind:** `stillfocus.db` (`192,512` bytes), `stillfocus_vault.xml` (`958` bytes), `settings.xml` (`1,345` bytes), and `enabled_accessibility_services = com.stillfocus.app/com.stillfocus.app.FocusAccessibility` preserved intact; `dumpsys accessibility` shows `Bound services: FocusUp blocking` and `Crashed services: {}` (`dropbox` crash at `2026-12-02 17:59:53` was external `com.oceanwing.soundcore`).
- **Owner Manual Verification / Device Gate Checklist (`OWNER_QA_PENDING` on APK `D12F394047...`):**
  1. Block `Amazon` and `FourPlayers` (`com.JindoBlu.FourPlayers`) independently for `15` minutes; test immediate reopening and reopening after `5s`, `15s`, and `60s`, plus switching between blocked and allowed apps, Recent Apps, Home, and Back (`30` repeated launches per target).
  2. Verify ordinary **Study Mode** with blocked apps and **YouTube Study Mode** across `30` repeated launches/switches (Home feed, Shorts, approved educational videos, unapproved videos, comments, fullscreen, rapid switching, missing metadata; confirm stale approval cannot authorize normal YouTube Home).
  3. Verify `Return Home` never cancels an underlying rule, overlay does not repeatedly blink or allow touch-through, screen lock/unlock, Notification Shade (including Infinix `WindowEvidencePolicy`), and actual rule expiration.
  4. Verify modal app-selection dialog + activation flow, animated plant growth (`LivingFocusLandscape` `260.dp`), pause/resume, completed sessions in **My Living Garden**, EN/HI, Dark/Light, and StrictMode/ANR performance inspection.
