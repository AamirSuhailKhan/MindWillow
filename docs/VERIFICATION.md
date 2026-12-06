# Verification Evidence — **MindWillow** (`com.stillfocus.app`, `versionName = 2.3.0`, `versionCode = 4`)

> **Strict Truth Policy (`2026-12-06`):** Every test count, lint warning, SQLite `3.50.4` check, APK/QA/AAB byte size, ELF/ZIP alignment output, signing fingerprint, and SHA-256 digest in Sections 1–3 was measured directly against frozen code commit **`b914825`** (`b914825ad466d75bde9dafa8f5020057cef64844`). **Zero physical-device ADB installs, clears, or tests were executed after final hardening** — all hardware items are classified **`OWNER_MANUAL_ACCEPTANCE_PENDING`** in [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md), while historical pre-recovery captures (`4499e0e` / `726b4ff`) remain isolated strictly as historical context in Section 4.

---

## 1. Latest Automated Verification (`2026-12-06`, Frozen Code Commit `b914825`)

| Check | Exact Executed Command | Verified Output | Scope Distinction |
|---|---|---|---|
| **Core Policy, Safety & Backup Tests** | `.\gradlew.bat :core:test --max-workers=2 --no-daemon` | **`70 / 70` PASSED** (`0` fail, `0` err, `0` skipped; `16` XML suites) | Direct production Kotlin execution (24 modes + `group_study`, Shorts `21.47+`, `NotificationFilterPolicy`, `StrictExitProof` replay/action/boot, `ParentSessionPolicy`, `LocalBackupCodec` roundtrip/depth/secrets/FKs, `LivingPlantGrowth` stopwatch) |
| **Android `adfree` Unit Suite** | `.\gradlew.bat :app:testAdfreeDebugUnitTest --max-workers=2 --no-daemon` | **`29 / 29` PASSED** (`0` fail, `0` err, `0` skipped; `4` XML suites) | Mixes production behavioral tests (`UsageTracker`, `Milestone7AppTest` `872` EN/HI strings & `36` plurals incl. Hindi `0`-count, manifest permissions) + structural regression checks (`RecoveryRegressionTest`) |
| **Android `monetized` Unit Suite** | `.\gradlew.bat :app:testMonetizedDebugUnitTest --max-workers=2 --no-daemon` | **`29 / 29` PASSED** (`0` fail, `0` err, `0` skipped; `4` XML suites) | Same app suite compiled against `monetized` flavor (`ADS_ENABLED=true`, AdMob/UMP bridges) |
| **Android Lint (`adfreeDebug` & `monetizedDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug --max-workers=2 --no-daemon` | **`0` errors · `12` warnings** on BOTH flavors | `AndroidGradlePluginVersion` x1, `GradleDependency` x7, `IconLauncherShape` x2 (legacy `mdpi`/`hdpi` round PNG fallbacks while `minSdk=26` uses adaptive XML icons), `RtlHardcoded` x2 (`FocusAccessibility.kt:1321,1972` intentional physical screen geometry) |
| **Multi-Variant APK, QA & AAB Build** | `.\gradlew.bat :app:assembleAdfreeDebug :app:assembleAdfreeQa :app:assembleAdfreeRelease :app:bundleAdfreeRelease :app:assembleMonetizedDebug --max-workers=2 --no-daemon` | **`BUILD SUCCESSFUL in 5m 14s`** (`176` tasks: `38` executed, `138` up-to-date) | Full compilation, R8 shrink (`54,435,590` B / `380,208` lines `mapping.txt`), resource shrink, and AAB bundling |
| **Fail-Closed Release Guard Check** | `.\gradlew.bat :app:assembleMonetizedRelease --no-daemon` | **Expected FAIL (`exit 1`)** at `:app:checkProductionConfig` | Rejects blank/placeholder `API_URL` / `ADMOB_*` cleanly before bundling |
| **Cloudflare Worker D1 & Concurrency Tests** | `node --test backend\test\*.test.mjs` | **`14 / 14` PASSED** (`612.5069 ms`, `0` fail, `0` skipped) | Real SQLite D1 `0001..0003` migrations, `/claim`, `/ssv` ECDSA + `60/hr` throttle, Play outage tolerance in `/spend`, `409` mismatch, concurrent `/spend` & `/purchase` bursts, `/delete` full rate-limit purge, `413/400` validation |
| **SQLite `3.50.4` `v9 -> v10` DDL Migration Script** | `python scratch/verify_db_v10_migration.py` | **PASSED (`SQLite 3.50.4`)** | Synthetic `v9` DB (`20` SQLite objects / `19` app tables) upgraded via `Store.kt`'s exact `createV10Indexes` SQL; verified rollback atomicity, idempotency, `PRAGMA foreign_key_check=[]`, `single_active`, and all `7` `EXPLAIN QUERY PLAN` hits (`0` `TEMP B-TREE`) |

---

## 2. Final Frozen Binary Artifacts (`b914825`, Android SDK `36.0.0`)

*(Complete machine-generated SHA-256 manifest including the clean source ZIP is recorded in [FINAL_ARTIFACT_SHA256.txt](../FINAL_ARTIFACT_SHA256.txt).)*

| Artifact | Exact Bytes | Full SHA-256 Digest | Verified Package / Version / Alignment / SDK Isolation |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | `22,286,249` (`21.25 MB`) | `36a90ee7565c3538a894a7641ec1b3385717c9dc54ed0295cba8bbf7688dfe05` | `com.stillfocus.app` · `2.3.0` (`4`) · `BUILD_COMMIT=b914825` · Debug cert `SHA256=e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc` · `zipalign -P 16`: `0` · All 4 ELF `.so` `PT_LOAD=0x4000` · **`0` Ads/UMP/`AD_ID`/WorkManager** · `FocusNotificationService=True` |
| `app\build\outputs\apk\adfree\qa\app-adfree-qa.apk` | `21,946,333` (`20.93 MB`) | `71e93a3428fa58ee779f593d967655d4b1a70377622b6d35af4a27e5b1589ea6` | `com.stillfocus.app.qa` · `2.3.0-qa` (`4`) · `BUILD_COMMIT=b914825` · Debug cert `e0dd00cc...` · `zipalign -P 16`: `0` · All 4 ELF `.so` `PT_LOAD=0x4000` · **`0` Ads/UMP/`AD_ID`/WorkManager** |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,408,066` (`3.25 MB`) | `15c395b6d8b35dc4d979c6c23d535d017f869175b27bd459dda30018d8e99b06` | `com.stillfocus.app` · `2.3.0` (`4`) · Git rev `b914825ad466d75bde9dafa8f5020057cef64844` · **Unsigned** (`apksigner exit=1`) · **`1` DEX** · `zipalign -P 16`: `0` · All 4 ELF `.so` `PT_LOAD=0x4000` · **`0` Ads/UMP/`AD_ID`/WorkManager** · `FocusNotificationService=True` |
| `app\build\outputs\bundle\adfreeRelease\app-adfree-release.aab` | `6,272,611` (`5.98 MB`) | `f9308f8948c5bb9f8d839188a019dae3ddad7c276b1c76e456f355f7f1e1b1db` | `com.stillfocus.app` · Git rev `b914825ad466d75bde9dafa8f5020057cef64844` · **`1` DEX** (`167` ZIP entries, `language.enableSplit=false`) · All 4 ELF `.so` `PT_LOAD=0x4000` · **`0` Ads/UMP/`AD_ID`/WorkManager** |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,278,110` (`25.06 MB`) | `d0e843df4a266392acfc4c20eda634476be5086315395266637bab3aad8482a4` | `com.stillfocus.app` · `2.3.0` (`4`) · `BUILD_COMMIT=b914825` · Debug cert `e0dd00cc...` · `zipalign -P 16`: `0` · All 4 ELF `.so` `PT_LOAD=0x4000` · `gms.ads`/`ump`/`WorkManager`/`AD_ID`=True (`18+` runtime gated) |

- **Bundled Native Libraries (`.so`):** Exclusively `libandroidx.graphics.path.so` (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), all verified `PT_LOAD p_align = ['0x4000', '0x4000', '0x4000']` (16 KB Android 15+ page compatible).
- **Source Launch-Candidate Archive (`< 20 MB` verified at packaging):** `MindWillow-Complete-Launch-Candidate-Source.zip` (excludes `.git`, `.gradle`, `.kotlin`, `**/build/`, `local.properties`, secrets, APKs/AABs, recordings, and `FINAL_ARTIFACT_SHA256.txt`; CRC `testzip()` clean).

---

## 3. Physical Hardware Acceptance Gate (`OWNER_MANUAL_ACCEPTANCE_PENDING`)

- **`OWNER_MANUAL_ACCEPTANCE_PENDING`:** Physical-device ADB testing was stopped (`adb disconnect` & `adb kill-server`) with zero device modifications or APK installs performed during this final handover. Complete Android `SQLiteOpenHelper` `v9 -> v10` upgrade behavior, `310`-launch blocking containment, `24` modes, YouTube `21.47+` Study/Shorts/Comments checks, Kids PIN/activities on `.qa`, `10` plants, `8` soundscapes, `NotificationListener`, `Reboot`, Backup/Restore `MERGE`/`REPLACE` PIN guard, `Easy View`, Dark/Hindi/`200%`/TalkBack, Performance, and Regain benchmark await personal owner execution via [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md).

---

## 4. Historical Pre-Recovery Hardware Baselines (`4499e0e` + `726b4ff` on `Infinix_X6857B`, `2026-12-05`)

> Preserved strictly as **pre-recovery historical context** (prior to audit/recovery changes — does **not** certify current `b914825` behavior):
- Confirmed earlier Accessibility unbinds (`2026-12-03`) resulted from Transsion/XOS background reclaim kills (`dumpsys activity exit-info` reason `13`) with zero `AndroidRuntime` crashes.
- Preserved historical `stillfocus.db` (`200,704` B) and `stillfocus_vault.xml` (`958` B) across pre-recovery upgrades (`4499e0e` -> `726b4ff`).
- Historical `726b4ff` check recorded `12/12` `com.JindoBlu.FourPlayers` containment, Notification Shade suspend/restore, EN↔HI toggle, and `V3.0` (`ec51501`) Cold Start `1,014 ms`, Hot Start `91 ms`, `0.31%` UI jank.
