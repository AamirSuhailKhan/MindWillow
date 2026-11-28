# StillFocus • Android focus and study productivity

**Version 0.1.0 — source-code release candidate, not a certified or published app.** Original working-name brand; verify trademark and choose the final application ID before creating a Play listing. Designed around an INR 2,500 budget. No paid AI API or backend is required for basic offline usage.

## Read this first (Windows beginner)

1. Extract the ZIP to `C:\Projects\StillFocus` (avoid nested copies and OneDrive). Install [Android Studio](https://developer.android.com/studio). In SDK Manager install Android 16/API 36, Build Tools 36 and Platform Tools. Use Android Studio's bundled JDK or JDK 17. Ensure JAVA_HOME points at the JDK; `java -version` should work.
2. Open **the extracted StillFocus folder** (the one containing `settings.gradle.kts`) in Android Studio. If asked, set Android Gradle JDK to bundled JDK 17+ and Gradle version 8.13. Set SDK path via Studio; `local.properties` is machine-specific and not provided. First sync needs internet.
3. The archive does not contain the Gradle wrapper JAR or downloaded dependencies. Generate the official wrapper in PowerShell at the project root:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\scripts\setup-gradle.ps1
   .\gradlew.bat :core:test :app:assembleDebug :app:lintDebug
   ```
   The script downloads Gradle over HTTPS, checks its published SHA-256, and generates the wrapper. Alternatively install Gradle 8.13 and run `gradle wrapper --gradle-version 8.13`. Do not run untrusted scripts or disable the system execution policy globally. Linux/macOS: use `bash scripts/setup-gradle.sh` (requires curl, unzip, sha256sum), then `./gradlew :app:assembleDebug`.
4. Enable Developer Options and USB debugging on a physical Android phone, connect via USB, approve your computer's fingerprint, and press Run in Android Studio. Or install `app/build/outputs/apk/debug/app-debug.apk`. If Android restricts accessibility on a sideloaded APK, use the OS's legitimate App Info restricted-settings flow only for your own trusted build, or install via Play internal testing. Never bypass OS security controls.
5. Open the app, go to **Block**, read the disclosure, enable its accessibility service and optionally Usage Access. Select a nonessential app, go to Focus, and start a short session. Confirm the selected app shows the boundary overlay. Try emergency access, ending the session, lock/unlock, changing permissions, and reopening after process death. Do not use the app as the only way to enforce safety-critical limits.
6. Under More, an adult test user may select the 18+ toggle and load Google's official test rewarded ad. With no backend configured, **debug-only** credits allow advanced-session testing. The debug app does not grant real subscriptions. Internet and Google Play Services are required for test ads. Never click live ads on your own account.
7. Before spending INR 2,500, follow `docs/TEST_PLAN.md`, `docs/PRODUCTION_SETUP.md` and `docs/FEATURE_STATUS.md`. The Android build was not executed in the authoring environment (SDK/Gradle/network unavailable). Fix any build/device failures in Antigravity before publishing. `docs/VERIFICATION.md` lists actual executed checks.

## Source map
- `app/` native Kotlin/Jetpack Compose application, SQLite database, permissions, accessibility overlay and monetization clients.
- `core/` dependency-free Kotlin focus clock, scheduling and rules + JUnit tests.
- `backend/` Cloudflare Worker (JavaScript ES modules) and D1 SQL schema, reward verification, purchase verification, private access code recovery and tests. No paid dependency at runtime.
- `website/` responsive static marketing site, privacy and terms drafts. Not deployed.
- `scripts/` Windows/Linux Gradle bootstrap, standalone Kotlin checks.
- `.github/workflows/ci.yml` GitHub CI definition to build/test Android with actual SDK (not run here).
- `docs/` architecture, release instructions, product status, test plan, developer handoff.

## Cost and product decisions
- Android first, offline-first. Native SQLiteOpenHelper and SharedPreferences instead of Room/DataStore/Hilt to minimize initial dependencies; keep a single repository. No runtime Gemini API.
- Basic app blocking, timer, study planner, schedules and analytics remain free. Premium sessions add experimental selective content rules. One verified optional ad grants 60 **planned session minutes**; credits are debited at session start, not refunded when a session ends early. Current sessions run offline once authorized. New live premium sessions need a network verification.
- INR 15/month is a proposed price; the app displays the actual Google Play product price. Confirm the price range in Console. Ads are optional, only available after the adult gate and consent flow. Initial target intended 18+; targeting minors requires separate review and policy implementation.
- Budget: free local tools, GitHub and free-tier Cloudflare; Google Play's one-time USD 25 registration plus local conversion/fees may exceed INR 2,500. Don't buy a domain, hosting, or premium builder now. No guarantee that free quotas or exact prices remain available.

## What this is not
Not a clone of Regain, not a signed AAB, not a Play-approved launch, and not verified feature parity. Android UI and service integration are authored but uncompiled here. The website and legal text require the owner's details. Live backend, ads, purchase, policy, signing, physical-device and closed-test gates remain. See feature status for deliberately deferred features.
