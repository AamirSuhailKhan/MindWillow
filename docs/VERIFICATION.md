# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v9`, Backup `schema = 6`)

> **Verification Honesty Rule:** Automated checks, exact APK checksums, Lint XML counts, and `apkanalyzer.bat` DEX/manifest checks below reflect direct observations on **`2026-12-02`**. At **`16:33 IST`** (`2026-12-02`), the refreshed `23b3266` `app-adfree-debug.apk` was installed in-place onto the owner's **Infinix NOTE 50X 5G** (`adb -s 192.168.1.2:43791 install -r`, preserving `stillfocus.db`, Accessibility binding, and Usage Access) for interactive owner QA (`OWNER_TESTING_READY`). Owner-referenced local PDFs (`fake updated.pdf`, `app image.pdf`) remained absent from disk (`UNAVAILABLE`). Historical `2026-12-01` hardware proof on prior baseline `ec51501` / V3.0 is preserved separately in Section 3.

---

## 1. Latest Post-Recovery Automated Verification (`2026-12-02`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Core Unit Tests** | `.\gradlew.bat :core:test --no-daemon --console=plain` | **`52 / 52` PASSED** (`0` failures, `0` errors, `0` skipped across `13` suites; includes `LivingGardenTest` covering `TimedAppBlock`, 30x repeat launches, emergency-bypass precedence, YouTube Home inline preview vs channel tabs, `LivingPlantGrowth` 8-species tag/progress math, and sanitized `BlockingDiagnosticLog`) |
| **App Flavor Unit Tests (`adfree`)** | `.\gradlew.bat :app:testAdfreeDebugUnitTest --no-daemon --console=plain` | **`23 / 23` PASSED** (`0` failures, `0` errors, `0` skipped across `4` suites; includes `RecoveryRegressionTest`, `Milestone7AppTest` EN/HI parity, `StageEVerificationTest`, `AppLogicTest`) |
| **App Flavor Unit Tests (`monetized`)** | `.\gradlew.bat :app:testMonetizedDebugUnitTest --no-daemon --console=plain` | **`23 / 23` PASSED** (`0` failures, `0` errors, `0` skipped across `4` suites) |
| **Android Lint (`adfreeDebug` & `monetizedDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug` | **`0` Errors · `11` Warnings** (`AndroidGradlePluginVersion=1`, `GradleDependency=7`, `LocalContextResourcesRead=1`, `RtlHardcoded=2`) |
| **Variant Assemblies & R8 Release** | `.\gradlew.bat :app:assembleAdfreeDebug :app:assembleMonetizedDebug :app:assembleAdfreeRelease` | **`BUILD SUCCESSFUL`** (`0` errors; debug `BUILD_COMMIT` + `BUILD_TIME_UTC` embedded in `BuildConfig` for debug builds) |
| **Cloudflare Worker Backend Suite** | `node --test backend\test\*.test.mjs` | **`10 / 10` PASSED** (`342.1913 ms`, `0` fail, `0` skipped) |
| **EN / HI Resource Parity** | `app/src/main/res/values/strings.xml` vs `values-hi/strings.xml` | **`790` strings + `34` plurals** matched 100% (`Milestone7AppTest` enforced) |

---

## 2. Fresh APK Artifacts, SHA-256 Checksums & Zero-Ads Isolation (`2026-12-02`)

| Artifact | Byte Size | SHA-256 | Zero-Ad / WorkManager Check (`apkanalyzer.bat`) |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` (installed build `23b3266`) | `22,240,737` bytes | `8906cb856bd0cb7c0e307fa26830a7c200790def28bffdcd182e7e0a689587c7` | Refreshed `BuildConfig.BUILD_COMMIT=23b3266` binary installed on Infinix `16:33 IST`; prior pre-commit build `f72cbcc...` verified `ad_work_dex = 0` · `ad_work_manifest = 0` |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,223,302` bytes | `0dd7230ee6b1b6ba6247eb9a38b10a7ab23e068e3f90d17d8f3d9702ac7ef1b1` | `ad_work_dex = 0` · `ad_work_manifest = 0` |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,232,598` bytes | `59a408c55e78efd5805e456ffb79c0a234b9050299e4ba8a9b64bf465856fc35` | Monetized variant (`gms.ads`, UMP & Billing included for adult `18+` gating) |

**Preserved Baseline Backup Archive (`2026-12-01` pre-recovery source snapshot):**
- `MindWillow-Latest-Broken-Baseline.zip`: `1,146,216` bytes · SHA-256 `cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`

---

## 3. Physical Hardware Status & Pending Infinix Acceptance

- **In-Place Hardware Install (`2026-12-02 16:33 IST`):** **`INSTALL_AND_BIND_VERIFIED`** on **Infinix NOTE 50X 5G** (`192.168.1.2:43791`, `Infinix_X6857B`, Android 16):
  - `adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` -> `Success` (`versionCode=4`, `versionName=2.3.0`, `firstInstallTime=2026-12-01 17:05:56`, `lastUpdateTime=2026-12-02 16:33:26`).
  - Preserved `stillfocus.db` (`184,320` bytes + `-shm`/`-wal`), `enabled_accessibility_services = com.stillfocus.app/com.stillfocus.app.FocusAccessibility` (actively bound in `dumpsys accessibility`), and `GET_USAGE_STATS = allow` with zero crashes in `logcat`.
  - Feature-level runtime acceptance below is handed over for live owner verification (`OWNER_QA_PENDING`).
- **Pending On-Device Acceptance Checklist (Next Hardware Session):**
  1. Install in place without wiping user data: `adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` and confirm `stillfocus.db` `user_version = 9` migration integrity (`PRAGMA integrity_check = ok`, existing PIN/vault preserved).
  2. Verify 3-step `Block Apps` (`GardenQuickBlockSection`) blocking `com.JindoBlu.FourPlayers` across `20x+` rapid re-launches, emergency bypass denial during `TimedAppBlock`, and expiry after countdown.
  3. Verify `NotificationShade >= 35%` suspension/re-attachment and zero WindowManager churn flicker on Infinix XOS.
  4. Verify YouTube Study inline Home autoplay / Search preview rejection vs approved `@khanacademy` / `@3blue1brown` watch & channel playback.
  5. Verify editing any of the 24 modes keeps exact `display_order`, launching `"Morning Study"` displays `"Morning Study"`, adding `"Maths"` keeps it selected in Planner, and completing a >=1m session adds the chosen species into **My Living Garden**.
  6. Capture live Infinix screenshots in Light / Night Canopy / EN / HI / Landscape.

*(Prior `2026-12-01` Infinix NOTE 50X 5G hardware run history remains documented under [docs/v30-audit/14_MASTER_ISSUE_TRACKER.md](v30-audit/14_MASTER_ISSUE_TRACKER.md) and [artifacts/v30-device-acceptance/](../artifacts/v30-device-acceptance/).)*
