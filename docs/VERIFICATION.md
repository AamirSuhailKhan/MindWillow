# Verification evidence

## Latest verified local checks (Windows 11, JDK 17.0.21.1, Android SDK API 36, Gradle 8.13, Node v24.14.1)

- **Environment setup (Milestone 1):**
  - Eclipse Temurin JDK `17.0.21.1+2` verified via SHA-256 (`eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87`).
  - Android Command-Line Tools `19.0` (`commandlinetools-win-13114758_latest.zip`, SHA-1 `54a582f3bf73e04253602f2d1c80bd5868aac115`) installed (`cmdline-tools 23.0` native `android.exe` was blocked by Windows Smart App Control policy; `19.0` pure Java CLI runs cleanly).
  - Installed SDK packages under `android-sdk-license` (dated January 16, 2019): `platform-tools` (`37.0.3`, `adb 1.0.41`), `platforms;android-36`, `build-tools;36.0.0`, and `build-tools;35.0.0` (auto-installed by AGP).
  - Gradle `8.13` wrapper generated and verified via `setup-gradle.ps1` SHA-256 verification.

- **Build, test, and lint (Milestone 2 & Milestone 3):**
  - `.\gradlew.bat :core:test :app:assembleDebug :app:lintDebug --console=plain` -> **BUILD SUCCESSFUL** (`GRADLE_EXIT=0`).
  - `:core:test` -> **7/7 JUnit 5 tests PASSED** (`monotonicTimerAndRebootFallback`, `scheduleDaytimeAndOvernightBoundaries`, `domainMatchingAndBrowserHostExtraction`, `packageSafetyAndBlockReasons`, `shortVideoDetectionAvoidsNormalPlayers`, `streakAndGardenCalculations`, `usageEventsAggregationHandlesBoundaries`).
  - `:app:assembleDebug` -> **PASSED** (`app/build/outputs/apk/debug/app-debug.apk`).
  - `:app:lintDebug` -> **0 errors, 8 warnings** (only optional Gradle/dependency newer-version notices; 0 code/API/manifest/resource warnings).
  - `node --test backend/test/*.test.mjs` -> **5/5 passed** (`NODE_EXIT=0`, local `node:sqlite` in-memory adapter).

- **Still unverified / blocked pending later milestones and physical hardware:**
  - No physical Android phone connected over USB yet (device blocking, Reels/Shorts/browser heuristics, UsageStats accuracy, battery, TalkBack, and OEM behavior remain unverified).
  - No live Cloudflare Workers/D1 deployment, Google Play Billing license test, or AdMob SSV live verification executed yet.
  - Signed release AAB (`:app:bundleRelease`) intentionally blocked by `checkProductionConfig` until production backend URL and AdMob IDs are configured after acceptance testing.
