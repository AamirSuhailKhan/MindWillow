# Verification evidence

## Latest verified local checks (Windows 11, JDK 17.0.21.1, Android SDK API 36, Gradle 8.13, Node v24.14.1)

- **Environment setup (Milestone 1):**
  - Eclipse Temurin JDK `17.0.21.1+2` verified via SHA-256 (`eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87`).
  - Android Command-Line Tools `19.0` (`commandlinetools-win-13114758_latest.zip`, SHA-1 `54a582f3bf73e04253602f2d1c80bd5868aac115`) installed (`cmdline-tools 23.0` native `android.exe` blocked by Windows Smart App Control policy; `19.0` pure Java CLI verified).
  - Installed SDK packages under `android-sdk-license` (dated January 16, 2019): `platform-tools` (`37.0.3`, `adb 1.0.41`), `platforms;android-36`, `build-tools;36.0.0`, `build-tools;35.0.0`.
  - Gradle `8.13` wrapper generated via `scripts/setup-gradle.ps1` with SHA-256 verification.

- **Clean Android Build, Unit Tests & Lint (FocusUp rebrand + v1/v2 signing + raster/adaptive icons):**
  - `.\gradlew.bat clean :core:test :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --console=plain` -> **BUILD SUCCESSFUL** in `2m 44s` (`GRADLE_EXIT=0`, `61/61` tasks executed).
  - `:core:test` (`RulesTest`) -> **7/7 tests PASSED** (`0.29s`, 0 skipped, 0 failures, 0 errors): `domainMatchingAndBrowserHostExtraction`, `usageEventsAggregationCapturesDurationAndLaunches`, `streakAndGardenCalculations`, `packageSafetyBlocklistAllowlistAndMindfulPause`, `monotonicTimerAndRebootFallback`, `shortVideoDetectionAvoidsNormalPlayers`, `scheduleDaytimeAndOvernightBoundaries`.
  - `:app:testDebugUnitTest` (`AppLogicTest`) -> **5/5 tests PASSED** (`0.102s`, 0 skipped, 0 failures, 0 errors): `allowlistAndMindfulPauseRulesWorkIndependently`, `pendingSpendStatesAreDistinctAndOrdered`, `scheduleEvaluationInMemoryMatchesOvernightPlans`, `domainNormalizationStripsSchemeAndPaths`, `soundModesAndLocaleTagsStayUnique`.
  - `:app:assembleDebug` -> **PASSED** (`C:\Users\aamir\FocusUp\app\build\outputs\apk\debug\app-debug.apk`, **23,820,781 bytes**, `2026-11-29 11:41:53`).
  - `:app:lintDebug` -> **0 errors, 8 warnings** (1 `AndroidGradlePluginVersion` for Gradle `8.14.8` + 7 `GradleDependency` newer-library notices; 0 code, manifest, resource, `ObsoleteSdkInt`, `PluralsCandidate`, monochrome icon, locale, or API warnings).

- **APK Integrity, Signing, Alignment & Badging Verification:**
  - `apksigner verify --verbose --print-certs` -> **Verifies** (`APKSIGNER_EXIT=0`, v2 verified; `--min-sdk-version 21` confirms both **v1 JAR signing = true** and **v2 = true**), Signer #1 `C=US, O=Android, CN=Android Debug`, SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`, RSA 2048-bit.
  - `zipalign -c -p 4` -> **Verification successful** (`ZIPALIGN_EXIT=0`).
  - `aapt2 dump badging` -> `package: name='com.stillfocus.app' versionCode='1' versionName='0.1.0'`, `minSdkVersion:'26'`, `targetSdkVersion:'36'`, `application-label:'FocusUp'`, `application-label-hi:'FocusUp'`, `native-code: 'arm64-v8a' 'armeabi-v7a' 'x86' 'x86_64'`.

- **Prior Milestone 8 Release R8/ProGuard & Release Lint Dry-Run (before Milestones 9–10 additions):**
  - `.\gradlew.bat :app:assembleRelease :app:lintRelease` with temporary dry-run CLI `-P` flags -> **BUILD SUCCESSFUL** (`RELEASE_CHECK_EXIT=0`, `minifyReleaseWithR8` & `shrinkResources` passed, unsigned dry-run APK `4,282,690` bytes, `lintRelease` **0 errors, 8 warnings**). Temporary unsigned APK deleted immediately after verification.

- **Backend Cloudflare Worker & D1 migration suite:**
  - `node --check backend/src/index.mjs backend/src/security.mjs` -> **PASSED**.
  - `node --test backend/test/*.test.mjs` -> **7/7 tests PASSED** (`NODE_EXIT=0`, `301.3485ms`, Node `v24.14.1` built-in `node:sqlite` in-memory adapter applying `0001_init.sql` + `0002_hardening.sql`, mocked `gstatic.com` key fetch for `/ssv` ECDSA callback + tampering/replay checks, and mocked Google Play purchase responses for restore transfer checks).

- **ADB readiness:**
  - `adb devices -l` executed cleanly on `2026-11-29` (ADB daemon running on `tcp:5037`; `List of devices attached` empty — 0 physical devices attached; Windows PnP showed `Error CM_PROB_FAILED_POST_START` on `USB\VID_0000&PID_0002`).

- **Still unverified / blocked pending physical device & external accounts:**
  - **Phase 6 (Physical phone installation & verification):** `adb install` capture, app blocking, Reels/Shorts/browser detection on current app versions, 5s mindful breathing pause overlay, Study Allowlist mode, `UsageEvents` time/launch count accuracy, background/reboot recovery, emergency access, OEM battery settings flow, battery/memory/startup profiling (`docs/PERFORMANCE_REPORT.md`), TalkBack, Hindi UI/overlay layout, screenshots (`docs/UI_UX_AUDIT.md`), and Home-Screen Widget behavior remain unverified until your Android phone connects cleanly over USB (`docs/DEVICE_TEST_REPORT.md`).
  - **Phase 7 & 8 (External deployment & signed AAB):** Cloudflare Workers/D1 live deployment, Google Play Console `stillfocus_monthly` product & license testing, AdMob UMP & live SSV testing, owner legal details in `website/`, and signed release AAB (`:app:bundleRelease`, guarded by `checkProductionConfig` until live URL/AdMob IDs are configured) remain pending your approval and external accounts (`docs/FINAL_RELEASE_CHECKLIST.md`).
