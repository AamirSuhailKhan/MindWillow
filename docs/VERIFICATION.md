# Verification Evidence — FocusUp V2.2 Release Candidate (`versionCode=3`)

## 1. Verified Stage C Automated Checks (`2026-11-29`, V2.2.0 / `versionCode=3`)

Windows 11, JDK `17.0.21.1`, Android SDK `API 36` (`build-tools 36.0.0`), Gradle `8.13`, Node `v24.14.1`:

- **Gradle Full Build, Tests & Lint:**
  `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:assembleAdfreeDebug :app:assembleMonetizedDebug :app:assembleAdfreeRelease :app:lintAdfreeDebug --console=plain` -> **BUILD SUCCESSFUL** in `4m 20s` (`153` tasks: `62` executed, `91` up-to-date).
- **`:core:test` (`29/29 PASSED`, `0` skipped, `0` failed):**
  - `RulesTest`: **7/7** · `ModeAndSafetyTest`: **6/6** · `Milestone2CoreTest`: **4/4** · `Milestone3CoreTest`: **3/3** · `Milestone4CoreTest`: **3/3** · `Milestone5CoreTest`: **3/3** · `Milestone7CoreTest`: **3/3**.
- **`:app:testAdfreeDebugUnitTest` (`14/14 PASSED`, `0` skipped, `0` failed):** `AppLogicTest` (**11/11**) + `Milestone7AppTest` (**3/3**, incl. `590` EN/HI strings & `24` plurals parity).
- **`:app:testMonetizedDebugUnitTest` (`14/14 PASSED`, `0` skipped, `0` failed):** `AppLogicTest` (**11/11**) + `Milestone7AppTest` (**3/3**).
- **`:app:lintAdfreeDebug`:** **0 Errors** · **0 `UnusedResources`** · **0 `PluralsCandidate`** · **0 `ObsoleteSdkInt`** · `1` `AndroidGradlePluginVersion` + `7` `GradleDependency` version notices.
- **Merged Manifest Child Isolation Scan (`adfreeDebug` & `adfreeRelease`):** **0 matches** for `AD_ID`, `ADSERVICES`, `MobileAds`, `AdActivity`, `AdService`, `WorkManager`, `APPLICATION_ID`.
- **APK Artifacts (`versionCode=3`, `versionName=2.2.0`):**
  - `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk`: **`20,915,785` bytes** (`ZIPALIGN_EXIT=0`, `APKSIGNER_EXIT=0`, signer `C=US, O=Android, CN=Android Debug`, SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`).
  - `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk`: **`24,877,806` bytes**.
  - `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk`: **`2,980,326` bytes** (R8-shrunk unsigned testing artifact; not signed for Play release).
- **Backend Node Suite (`node --test backend\test\*.test.mjs`):** **10/10 PASSED** (`404.2119ms`, `0` skipped, `0` failed), verifying `0003_duration_contract.sql` (`1..720m`), `/spend/status` rate-limits (`429`) & `0` Play calls, and `/state` cooldown.

---

## 2. Historical Stage A Baseline Hardware Evidence (`777a9a6`, `Infinix NOTE 50X 5G`, Android 16)

- Baseline APK (`artifacts/stage-c-release-candidate/baseline/app-debug-777a9a6.apk`, `25,241,380` bytes) was tested live on `Infinix X6857B` (`192.168.1.2:43983`), recording cold start `2,780 ms` (initial Stage A `1,529 ms` median warm-dex benchmark), hot start `139 ms`, settled `179,582 KB` PSS (`192.9 MB` peak debug), `546` frames (`21` janky / `3.85%`), and 45 baseline screenshots discovering `FU-001`..`FU-048`.

---

## 3. Pending Supervised Post-Fix Physical Device Verification (`adb devices -l` = `0` attached)

- At Stage C close, `adb devices -l` returned `0` attached devices (`Sdk\system-images` also empty).
- Post-Stage-C live checks on `Infinix NOTE 50X 5G` (`FU-UNV-01`) remain required via `adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` cleanly following `artifacts/stage-c-release-candidate/reports/PHYSICAL_DEVICE_ACCEPTANCE_REPORT.md`, alongside Gate 3 Play Console & Cloudflare production setup (`docs/PRODUCTION_SETUP.md`).
