# Verification evidence

## Latest verified local checks (Windows 11, JDK 17.0.21.1, Android SDK API 36, Gradle 8.13, Node v24.14.1)

- **Environment setup (Milestone 1):**
  - Eclipse Temurin JDK `17.0.21.1+2` verified via SHA-256 (`eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87`).
  - Android Command-Line Tools `19.0` (`commandlinetools-win-13114758_latest.zip`, SHA-1 `54a582f3bf73e04253602f2d1c80bd5868aac115`) installed (`cmdline-tools 23.0` native `android.exe` blocked by Windows Smart App Control policy; `19.0` pure Java CLI verified).
  - Installed SDK packages under `android-sdk-license` (dated January 16, 2019): `platform-tools` (`37.0.3`, `adb 1.0.41`), `platforms;android-36`, `build-tools;36.0.0`, `build-tools;35.0.0`.
  - Gradle `8.13` wrapper generated via `scripts/setup-gradle.ps1` with SHA-256 verification.

- **Core Kotlin & JUnit 5 suite:**
  - `.\gradlew.bat :core:test --rerun-tasks` -> **7/7 tests PASSED** (`0.265s`, 0 skipped, 0 failures): `monotonicTimerAndRebootFallback`, `scheduleDaytimeAndOvernightBoundaries`, `domainMatchingAndBrowserHostExtraction`, `packageSafetyAndBlockReasons`, `shortVideoDetectionAvoidsNormalPlayers`, `streakAndGardenCalculations`, `usageEventsAggregationHandlesBoundaries`.

- **Android App JVM Unit Tests:**
  - `.\gradlew.bat :app:testDebugUnitTest --rerun-tasks` -> **4/4 tests PASSED** (`0.169s`, 0 skipped, 0 failures): `scheduleEvaluationInMemoryMatchesOvernightPlans`, `pendingSpendStatesAreDistinctAndOrdered`, `soundModesAndLocaleTagsStayUnique`, `domainNormalizationStripsSchemeAndPaths`.

- **Android Debug APK & Lint:**
  - `.\gradlew.bat :core:test --rerun-tasks :app:testDebugUnitTest --rerun-tasks :app:assembleDebug :app:lintDebug --console=plain` -> **BUILD SUCCESSFUL** (`GRADLE_EXIT=0`, 59/59 tasks executed).
  - `:app:assembleDebug` -> **PASSED** (`C:\Users\aamir\FocusUp\app\build\outputs\apk\debug\app-debug.apk`, 23,731,911 bytes).
  - `:app:lintDebug` -> **0 errors, 8 warnings** (1 `AndroidGradlePluginVersion` for Gradle `8.14.8` + 7 `GradleDependency` newer-library notices; 0 code, manifest, resource, plural, monochrome icon, locale, or API warnings).

- **Release R8/ProGuard & Release Lint Dry-Run (Prior to tightening `checkProductionConfig` placeholder block):**
  - `.\gradlew.bat :app:assembleRelease :app:lintRelease` with temporary dry-run CLI `-P` flags -> **BUILD SUCCESSFUL** (`RELEASE_CHECK_EXIT=0`, `minifyReleaseWithR8` & `shrinkResources` passed, unsigned dry-run APK `4,282,690` bytes, `lintRelease` **0 errors, 8 warnings**). Temporary unsigned APK deleted immediately after verification.

- **Backend Cloudflare Worker & D1 migration suite:**
  - `node --check backend/src/index.mjs backend/src/security.mjs` -> **PASSED**.
  - `node --test backend/test/*.test.mjs` -> **7/7 tests PASSED** (`NODE_EXIT=0`, 2,398.1ms, Node `v24.14.1` built-in `node:sqlite` in-memory adapter applying `0001_init.sql` + `0002_hardening.sql`, mocked `gstatic.com` key fetch for `/ssv` ECDSA callback + tampering/replay checks, and mocked Google Play purchase responses for restore transfer checks).

- **ADB readiness:**
  - `adb devices -l` executed cleanly (ADB daemon active on port 5037; 0 physical devices attached yet).

- **Still unverified / blocked pending physical device & external accounts:**
  - **Phase 6 (Physical phone verification):** App blocking, Reels/Shorts/browser detection on current app versions, `UsageEvents` accuracy, background/reboot recovery, emergency access, battery/memory profiling, TalkBack, Hindi UI/overlay layout, and Home-Screen Widget behavior remain unverified until your Android phone is connected via USB.
  - **Phase 7 & 8 (External deployment & signed AAB):** Cloudflare Workers/D1 live deployment, Google Play Console `stillfocus_monthly` product & license testing, AdMob UMP & live SSV testing, owner legal details in `website/`, and signed release AAB (`:app:bundleRelease`, guarded by `checkProductionConfig` until live URL/AdMob IDs are configured) remain pending your approval and external accounts.
