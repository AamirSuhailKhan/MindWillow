# Verification evidence

## Latest verified local checks (Windows 11, JDK 17.0.21.1, Android SDK API 36, Gradle 8.13, Node v24.14.1)

- **Environment setup (Milestone 1):**
  - Eclipse Temurin JDK `17.0.21.1+2` verified via SHA-256 (`eafba0944f777abdc74d5aad16049c9b5a1275b6ce99e2939ba9f7f3e6f08c87`).
  - Android Command-Line Tools `19.0` (`commandlinetools-win-13114758_latest.zip`, SHA-1 `54a582f3bf73e04253602f2d1c80bd5868aac115`) installed (`cmdline-tools 23.0` native `android.exe` blocked by Windows Smart App Control policy; `19.0` pure Java CLI verified).
  - SDK packages installed under `android-sdk-license` (dated January 16, 2019): `platform-tools` (`37.0.3`, `adb 1.0.41`), `platforms;android-36`, `build-tools;36.0.0`, `build-tools;35.0.0`.
  - Gradle `8.13` wrapper generated via `scripts/setup-gradle.ps1` with SHA-256 verification.

- **Core Kotlin & JUnit 5 suite (Milestone 3–5):**
  - `.\gradlew.bat :core:test` -> **7/7 tests PASSED** (`monotonicTimerAndRebootFallback`, `scheduleDaytimeAndOvernightBoundaries`, `domainMatchingAndBrowserHostExtraction`, `packageSafetyAndBlockReasons`, `shortVideoDetectionAvoidsNormalPlayers`, `streakAndGardenCalculations`, `usageEventsAggregationHandlesBoundaries`).

- **Android build & lint (Milestone 5 — UI/UX, Garden, Hindi, Sounds, Widget):**
  - `.\gradlew.bat :app:packageDebugResources --rerun-tasks :core:test :app:assembleDebug :app:lintDebug --console=plain` -> **BUILD SUCCESSFUL** (`GRADLE_EXIT=0`, 54/54 tasks executed).
  - `:app:assembleDebug` -> **PASSED** (`app/build/outputs/apk/debug/app-debug.apk`).
  - `:app:lintDebug` -> **0 errors, 8 warnings** (all 8 warnings are optional newer Gradle/library version notices; 0 code, manifest, resource, plural, monochrome icon, locale, or API warnings).

- **Backend Cloudflare Worker & D1 migration suite (Milestone 4):**
  - `node --test backend/test/*.test.mjs` -> **6/6 tests PASSED** (`NODE_EXIT=0`, executed with Node `v24.14.1` built-in `node:sqlite` in-memory adapter applying `0001_init.sql` + `0002_hardening.sql` and mocked Google Play API responses for subscription restore transfer testing).

- **Still unverified / blocked pending physical device & external accounts:**
  - **Physical phone verification (Phase 6):** No Android device connected via USB yet. App blocking, Reels/Shorts/browser detection on current app versions, `UsageEvents` accuracy, background/reboot recovery, emergency access, TalkBack, battery/memory profiling, and widget behavior on real Android hardware are unverified.
  - **Live external integrations (Phase 7):** Cloudflare Workers/D1 live deployment, Google Play Console `stillfocus_monthly` product & license testing, AdMob UMP live geography consent & live SSV callbacks, website publication, and signed release AAB (`:app:bundleRelease`) remain pending external accounts and physical-device sign-off.
