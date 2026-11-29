# Verification evidence

## Latest verified local checks (Windows 11, JDK 17.0.21.1, Android SDK API 36, Gradle 8.13, Node v24.14.1)

- **Environment setup (Milestone 1):**
  - Eclipse Temurin JDK `17.0.21.1+2` verified via SHA-256 (`eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87`).
  - Android Command-Line Tools `19.0` (`commandlinetools-win-13114758_latest.zip`, SHA-1 `54a582f3bf73e04253602f2d1c80bd5868aac115`) installed (`cmdline-tools 23.0` native `android.exe` blocked by Windows Smart App Control policy; `19.0` pure Java CLI verified).
  - Installed SDK packages under `android-sdk-license` (dated January 16, 2019): `platform-tools` (`37.0.3`, `adb 1.0.41`), `platforms;android-36`, `build-tools;36.0.0`, `build-tools;35.0.0`.
  - Gradle `8.13` wrapper generated via `scripts/setup-gradle.ps1` with SHA-256 verification.

- **Clean Android V2 Build, Unit Tests & Lint (25-Mode Engine, Kids Mode + Parent PIN, YouTube & Browser Study, Productivity Upgrades):**
  - `.\gradlew.bat clean :core:test :app:testDebugUnitTest :app:assembleDebug :app:lintDebug --console=plain` -> **BUILD SUCCESSFUL** in `2m 16s` (`GRADLE_EXIT=0`, `61` actionable tasks: `61` executed, 0 Kotlin compiler warnings).
  - `:core:test` -> **13/13 tests PASSED** (`0` skipped, `0` failures, `0` errors):
    - `TEST-com.stillfocus.core.RulesTest.xml`: **7/7 PASSED** (`0.052s`) — `domainMatchingAndBrowserHostExtraction`, `usageEventsAggregationCapturesDurationAndLaunches`, `streakAndGardenCalculations`, `packageSafetyBlocklistAllowlistAndMindfulPause`, `monotonicTimerAndRebootFallback`, `shortVideoDetectionAvoidsNormalPlayers`, `scheduleDaytimeAndOvernightBoundaries`.
    - `TEST-com.stillfocus.core.ModeAndSafetyTest.xml`: **6/6 PASSED** (`0.225s`) — covers 25-mode catalog (`24` active local modes + `#25` `group_study` `futureScoped = true, enabled = false`), Kids Mode override + YouTube Kids redirect, concurrent mode conflict resolution + launch limits, `ActiveModeClock` pause/resume/reboot fallback, YouTube URLs + Safe Browsing + unsupported browser check, and deterministic study timetable generation.
  - `:app:testDebugUnitTest` (`TEST-com.stillfocus.app.AppLogicTest.xml`) -> **8/8 tests PASSED** (`0.271s`, `0` skipped, `0` failures, `0` errors):
    - Existing 5: `allowlistAndMindfulPauseRulesWorkIndependently`, `pendingSpendStatesAreDistinctAndOrdered`, `scheduleEvaluationInMemoryMatchesOvernightPlans`, `domainNormalizationStripsSchemeAndPaths`, `soundModesAndLocaleTagsStayUnique`.
    - V2 additions 3: `parentConfigConversionAndDayMaskRoundtrip`, `childSafetyDefaultsStayNonAdultAndAdFree`, `storeSnapshotIncludesAllDefaultModesWithoutDummyHistory`.
  - `:app:assembleDebug` -> **PASSED** (`C:\Users\aamir\FocusUp\app\build\outputs\apk\debug\app-debug.apk`, **24,136,077 bytes** / ~23.02 MiB, `2026-11-29 12:37:49`).
  - `:app:lintDebug` -> **0 errors, 8 warnings** (`1` `AndroidGradlePluginVersion` notice for Gradle `8.14.8` + `7` `GradleDependency` version-update notices in `app/build.gradle.kts`; fixed prior `USE_BIOMETRIC` missing permission, API 34+ `TileService.startActivityAndCollapse(PendingIntent)` deprecation, string `% f` format specifier mismatch, `MenuBook` AutoMirrored icon deprecation, `ObsoleteSdkInt`, and unused strings).

- **APK Integrity, Signing, Alignment & Badging Verification:**
  - `apksigner verify --min-sdk-version 21 --verbose --print-certs` -> **Verifies** (`APKSIGNER_EXIT=0`, **v1 JAR signing = true**, **v2 = true**, Signer #1 `C=US, O=Android, CN=Android Debug`, SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`, RSA 2048-bit).
  - `zipalign -c -p 4` -> **Verification successful** (`ZIPALIGN_EXIT=0`).
  - `aapt2 dump badging` -> `package: name='com.stillfocus.app' versionCode='1' versionName='0.1.0' platformBuildVersionName='16' platformBuildVersionCode='36'`, `targetSdkVersion:'36'`, `application-label:'FocusUp'`, `application-label-hi:'FocusUp'`, `application: label='FocusUp' icon='res/mipmap-anydpi-v21/ic_launcher.xml'`, `launchable-activity: name='com.stillfocus.app.MainActivity'`, `native-code: 'arm64-v8a' 'armeabi-v7a' 'x86' 'x86_64'`.

- **Prior Milestone 8 Release R8/ProGuard & Release Lint Dry-Run (before Milestones 9–11 additions):**
  - `.\gradlew.bat :app:assembleRelease :app:lintRelease` with temporary dry-run CLI `-P` flags -> **BUILD SUCCESSFUL** (`RELEASE_CHECK_EXIT=0`, `minifyReleaseWithR8` & `shrinkResources` passed, unsigned dry-run APK `4,282,690` bytes, `lintRelease` **0 errors, 8 warnings**). Temporary unsigned APK deleted immediately after verification. Needs fresh release dry-run after external Play/AdMob setup and physical V2 verification.

- **Backend Cloudflare Worker & D1 migration suite:**
  - `node --check backend/src/index.mjs backend/src/security.mjs` -> **PASSED** (`NODE_CHECK_EXIT=0`).
  - `node --test backend/test/*.test.mjs` -> **7/7 tests PASSED** (`NODE_TEST_EXIT=0`, `495.3214ms`, `0` failed, `0` skipped; Node `v24.14.1` built-in `node:sqlite` in-memory adapter applying `0001_init.sql` + `0002_hardening.sql`).

- **ADB readiness:**
  - `adb devices -l` & `adb mdns services` executed on `2026-11-29` -> ADB daemon active on `tcp:5037`; `List of devices attached` empty (**0 physical devices attached**); `List of discovered mdns services` empty.

- **Still unverified / blocked pending physical device & external accounts:**
  - **Physical Phone V2 Runtime & Install Verification:** `adb install -r`, SQLite `v3 -> v4` on-device migration, onboarding/disclosures, 25-mode overlays, Kids Mode lockout + Parent `PBKDF2`/Biometric unlock + recovery code, YouTube Kids redirect, YT Study & Safe Browsing heuristics across browsers, floating pill, Quick Settings tile, auto-DND, deterministic timetable + chapters, local JSON backup/restore, `UsageEvents` accuracy, process-kill/reboot persistence, battery/memory profiling, TalkBack, Hindi localization, screenshots, and Logcat remain **PENDING PHYSICAL DEVICE** (`docs/DEVICE_TEST_REPORT.md`).
  - **External Production Gates:** Cloudflare Workers/D1 live deployment, Google Play Console `stillfocus_monthly` (`₹15/month`), AdMob UMP & SSV keys, owner legal details in `website/`, Play Families compliance review if child-directed, and signed release AAB (`checkProductionConfig`) remain blocked pending your external accounts and approval (`docs/FINAL_RELEASE_CHECKLIST.md`, `docs/PRIVACY_SAFETY_ASSESSMENT.md`).
