# Verification Evidence — **MindWillow** (`com.stillfocus.app`, `versionName = 2.3.0`, `versionCode = 4`)

> **Strict Truth Policy:** Every local test metric, lint result, APK/AAB byte count, and SHA-256 digest in Section 1–3 was measured directly against HEAD **`aba17d6`** (plus consolidated docs). Physical Infinix NOTE 50X 5G captures from **`4499e0e` / `726b4ff`** are retained in Section 4 as **historical pre-recovery hardware baselines**, while post-recovery hardware verification (**`4afb1ef..aba17d6`**) is explicitly classified **`OWNER_MANUAL_ACCEPTANCE_PENDING`** per [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md).

---

## 1. Latest Automated Verification (`2026-12-05`, Commit `aba17d6`)

| Check | Exact Executed Command | Verified Output |
|---|---|---|
| **Core Policy & Parser Tests** | `.\gradlew.bat :core:test --max-workers=2 --console=plain` | **`63 / 63` PASSED** (`0` fail, `0` err, `0` skipped) |
| **Android `adfree` Unit Suite** | `.\gradlew.bat :app:testAdfreeDebugUnitTest --max-workers=2 --console=plain` | **`28 / 28` PASSED** (`0` fail, `0` err, `0` skipped) |
| **Android `monetized` Unit Suite** | `.\gradlew.bat :app:testMonetizedDebugUnitTest --max-workers=2 --console=plain` | **`28 / 28` PASSED** (`0` fail, `0` err, `0` skipped) |
| **Android Lint (`adfreeDebug` & `monetizedDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug --max-workers=2 --console=plain` | **`0` errors · `12` warnings** on BOTH flavors (`8` dependency advisories + `2` `mdpi`/`hdpi` `IconLauncherShape` + `2` intentional `FocusAccessibility.kt:1321,1972` `Gravity.LEFT/RIGHT`; `0` `UnusedResources` across `828` EN/HI strings & `35` plurals) |
| **Release & Bundle Compilation** | `.\gradlew.bat :app:assembleAdfreeDebug :app:assembleAdfreeRelease :app:bundleAdfreeRelease :app:assembleMonetizedDebug --max-workers=2 --console=plain` | **`BUILD SUCCESSFUL in 5m 12s`** (`137` tasks: `44` executed, `93` up-to-date) |
| **Fail-Closed Release Guard Check** | `.\gradlew.bat :app:assembleMonetizedRelease --console=plain` | **Expected FAIL (`exit 1`)** at `:app:checkProductionConfig` (`Set a deployed HTTPS API_URL in ~/.gradle/gradle.properties`) |
| **Cloudflare Worker D1 & Route Tests** | `node --test backend\test\*.test.mjs` | **`12 / 12` PASSED** (`6014.8118 ms` total, `0` fail, `0` skipped; incl. `413` oversized payload, `400` malformed JSON, `/ssv` `60/hr` IP rate limit) |

---

## 2. Fresh APK & AAB Artifacts + Binary Inspection (`aba17d6`, SDK `36.0.0`)

| Artifact | Byte Size | SHA-256 Digest | Verified SDK Inspection (`apkanalyzer` / `zipalign` / `apksigner`) |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | `22,261,553` B (`21.23 MB`) | `54e0a05688432c29dbbb325b9249da14b13a217273c38cd965c5ebd23381a9d5` | `10` DEX · `zipalign -c 4`: `0` · `apksigner verify`: `0` (Android Debug SHA-256 `e0dd...fabc`) · **`0` Ads/UMP/AdServices/WorkManager** · `12` permissions (`allowBackup="false"`, `usesCleartextTraffic="false"`) |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,340,562` B (`3.19 MB`) | `bdc7f93892afc40d321c694ea915575cddf7cb76b584dc1ebd92fa7eac05c701` | **`1` DEX** (**`84.99%` R8 size shrink**, `mapping.txt` `53,363,069` B / `374,717` lines) · `zipalign -c 4`: `0` · `AmbientAudioService` + `FocusAccessibility` kept · **`0` Ads/UMP/`AD_ID`/`WorkManager`** (unsigned pending owner `.jks`) |
| `app\build\outputs\bundle\adfreeRelease\app-adfree-release.aab` | `6,185,353` B (`5.90 MB`) | `6ca9cbc7abccb398035e26349889eee878deab0be935ae20cc1cabac1c17739b` | `167` ZIP entries (`67` `base/res/`, `1` `classes.dex`) · Manifest has **`0` `gms.ads`/`AD_ID`/`androidx.work`** · `FocusAccessibility` & `AmbientAudioService` verified intact |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,253,414` B (`25.04 MB`) | `a7453532c750b1ef32ed5354d4b8a4a3110d98f04038d1fdad4e84b4261ece64` | `11` DEX · `zipalign -c 4`: `0` · `apksigner verify`: `0` · `17` permissions + `gms.ads` (`695`), `ump` (`21`), `adservices` (`34`), `androidx.work` (`318`) gated behind `ADULT_18_PLUS` |

- **Bundled Native Libraries (`.so`):** Exclusively `libandroidx.graphics.path.so` (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) across all artifacts.
- **Preserved Historical Pre-Recovery Snapshot (`2026-12-01`):** `MindWillow-Latest-Broken-Baseline.zip` (`1,146,216` B, `SHA256=cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`).
- **Source Launch-Candidate Archive:** `MindWillow-Complete-Launch-Candidate-Source.zip` (`< 20 MB`, excluding `.git`, `.gradle`, `.kotlin`, `**/build/`, `local.properties`, `backend/wrangler.toml`, APKs/AABs, and `artifacts/` historical binary dumps; CRC `testzip()` clean).

---

## 3. Post-Recovery Hardware Gate (`4afb1ef..aba17d6`)

- **`OWNER_MANUAL_ACCEPTANCE_PENDING`:** Zero `adb` device installs were performed during post-`726b4ff` edits (`4afb1ef..aba17d6`). Complete step-by-step hardware QA covering **Sections A–J** (**`310` launch trials + all `24` built-in modes + `group_study` preview + Dark/HI/200%/Reboot/Backup**) awaits the owner in [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md).

---

## 4. Historical Pre-Recovery Hardware Baselines (`4499e0e` + `726b4ff` on `Infinix_X6857B`, `2026-12-05`)

> Preserved strictly as **pre-recovery reference context** (`726b4ff`, prior to `4afb1ef..aba17d6`):
- Confirmed prior Accessibility unbinds (`2026-12-03`) resulted from Transsion/XOS background reclaim kills (`dumpsys activity exit-info` reason `13`) with zero `AndroidRuntime` crashes.
- Preserved `stillfocus.db` (`200,704` B) and `stillfocus_vault.xml` (`958` B) across in-place `adb install -r` upgrades (`4499e0e` -> `726b4ff`).
- Verified `12/12` `com.JindoBlu.FourPlayers` reopen containment over `XBOOST AI` (`artifacts/device-gate/20261205-141228/device-gate.mp4`), Notification Shade suspend/restore, YouTube Study home block + Shorts `reel_watch_fragment_root` + XOS mini-window block, `720×1600` Dark/Light/Landscape/2-line wrap, `<1m` `22s` history entry, EN↔HI toggle, and `0` `StrictMode`/Crash lines.
- Pre-recovery `V3.0` (`ec51501`) recorded Cold Start `1,014 ms`, Hot Start `91 ms`, and `0.31%` UI jank.
