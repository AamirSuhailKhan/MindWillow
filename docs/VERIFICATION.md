# Verification evidence

Executed locally in the authoring container: Kotlin JVM 1.9.0 + Java 21 standalone checks for dependency-free `Rules.kt`; Node 22 `node --test backend/test/*.test.mjs` using local SQLite adapter; Node syntax validation; XML parse and archive verification. These tests do not prove Android build success, deployed Workers behavior, live Google integrations or policy approval.

- 17 core logic checks passed (monotonic timer, expiry, reboot fallback, schedule overnight boundaries, domain suffix safety, protected package selection, daily limit, short-video ID heuristics).
- 5 Node tests passed (auth, ECDSA signed reward and tampering, subscription state/expiry, SQLite reward idempotency, API routes/spend/deletion with local SQLite).

Blocked: no Android SDK, Gradle or ADB installed in authoring environment; network DNS for Google SDK, Gradle and Maven blocked. No actual APK/AAB build or instrumentation test; dependency versions pinned but not resolved here. No Cloudflare/Play/AdMob credentials or deployment. No physical Android device. GitHub CI file is supplied but not run. See FEATURE_STATUS and TEST_PLAN. Do not label as launch-ready until all gates pass.

Reproduce core checks with `kotlinc core/src/main/kotlin/com/stillfocus/core/Rules.kt scripts/CoreChecks.kt -include-runtime -d core-checks.jar` then `java -jar core-checks.jar`. Node checks: `node --test backend/test/*.test.mjs` from repository root. No npm install needed for these tests. Android Gradle commands in README.
