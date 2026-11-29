# FocusUp • Android focus, study & family digital wellbeing

**Version 2.2.0 (`versionCode=3`) — Stage C release candidate (pre-publication, not yet Play-certified).** Preserves technical package identity `com.stillfocus.app`, debug signing identity, SQLite v6 schema, and INR 2,500 budget constraints (`INR 0` additional spend). Core timer, 24 local focus modes, app blocking, study planner, Focus Garden, Kids Mode, and EN/HI localization operate **100% offline with zero ads**.

## Read this first (Windows beginner)

1. Open `C:\Users\aamir\FocusUp` in Android Studio or Windows PowerShell (`JDK 17`, `Android SDK API 36`, `Build Tools 36`, `Platform Tools`).
2. Generate the Gradle wrapper once if `.gradle/wrapper` is missing:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\setup-gradle.ps1
   ```
3. Verify offline core logic, `adfree` (default) & `monetized` product flavors, APK builds, and Android Lint:
   ```powershell
   .\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:assembleAdfreeDebug :app:lintAdfreeDebug
   node --test backend\test\*.test.mjs
   ```
4. **Flavor architecture (`adfree` default vs `monetized`):**
   - `adfree` (`isDefault = true`, `ADS_ENABLED = false`): excludes Google Play Services Ads, Ad ID (`AD_ID`), AdServices, UMP, and WorkManager from merged manifests.
   - `monetized` (`ADS_ENABLED = true`): includes Play Services Ads & UMP consent strictly gated behind Adult `18+` confirmation (`UserAgeContext.ADULT_18_PLUS` + `!kidsModeActive`), resetting and tearing down whenever switched to Child/Unknown profiles.
5. **Physical phone installation (Infinix NOTE 50X 5G / Android 16 via Wireless ADB):**
   - Connect via `adb pair` / `adb connect <ip>:<port>` and install `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk`.
   - If Android 13–16 displays **Restricted setting** when enabling Accessibility on a direct APK install, open FocusUp **App Info > 3-dot menu > Allow restricted settings** (normal Android OS user control) before toggling Accessibility on.
6. Check `docs/VERIFICATION.md`, `docs/TEST_PLAN.md`, `docs/PRODUCTION_SETUP.md`, and `artifacts/stage-c-release-candidate/reports/` for exact executed checks, deferred Play Console / Cloudflare external gates, and supervised hardware steps.

## Source map
- `app/`: Native Kotlin + Jetpack Compose (`ui/` Organic Sanctuary theme, `Store.kt` SQLite v6 WAL, `FocusAccessibility.kt`, `AmbientAudioService.kt`, `FocusScheduler.kt`, `FocusQuickTileService.kt`, `FocusWidgetProvider.kt`, `SecureVault.kt` Keystore PBKDF2/AES-GCM).
- `core/`: Dependency-free Kotlin policy, clock, overlay lifecycle, transition policy, YouTube/Browser filters & JUnit 5 test suite.
- `backend/`: Cloudflare Worker + D1 schema (`0001_init.sql`, `0002_hardening.sql`, `0003_duration_contract.sql` supporting 1..720m), rate-limited `/spend/status`, SSV/Play verification, and Node `node:test` suite.
- `website/`: Static preview & legal templates (`[OPERATOR_NAME]`, `[SUPPORT_EMAIL]`, `[EFFECTIVE_DATE]` placeholders for owner completion).
- `docs/` & `artifacts/stage-c-release-candidate/reports/`: Architecture docs, checklists, baseline artifacts, and all 15 Stage C verification reports.

## Cost & product guardrails
- INR 2,500 total budget (`INR 0` extra spend); zero paid AI APIs.
- Proposed INR 15/month adult `stillfocus_monthly` Play subscription + optional adult 18+ rewarded ad (+60 planned advanced minutes) remain guarded by `checkProductionConfig` until live external setup and Play Console validation complete.
