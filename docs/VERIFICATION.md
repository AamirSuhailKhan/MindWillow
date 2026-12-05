# Verification Evidence — **MindWillow** (`com.stillfocus.app`, `versionName = 2.3.0`, `versionCode = 4`)

> **Strict Truth Policy:** Every local test metric, lint result, APK/AAB/QA byte count, and SHA-256 digest in Section 1–2 was measured directly against HEAD **`f8d44fd`** (`2026-12-05`). Physical Infinix NOTE 50X 5G captures from **`4499e0e` / `726b4ff`** are retained in Section 4 as **historical pre-recovery hardware baselines**, while post-recovery hardware verification (**`4afb1ef..f8d44fd`**) is explicitly classified **`OWNER_MANUAL_ACCEPTANCE_PENDING`** per [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md).

---

## 1. Latest Automated Verification (`2026-12-05`, Code Commit `f8d44fd`)

| Check | Exact Executed Command | Verified Output |
|---|---|---|
| **Core Policy & Parser Tests** | `.\gradlew.bat :core:test --max-workers=2 --console=plain` | **`66 / 66` PASSED** (`0` fail, `0` err, `0` skipped; includes `CompletionFeatureTest` for `10` plant species, `Shopping`, & `NotificationFilterPolicy`) |
| **Android `adfree` Unit Suite** | `.\gradlew.bat :app:testAdfreeDebugUnitTest --max-workers=2 --console=plain` | **`29 / 29` PASSED** (`0` fail, `0` err, `0` skipped; includes `Milestone7AppTest` `872` EN/HI strings & `36` plurals) |
| **Android `monetized` Unit Suite** | `.\gradlew.bat :app:testMonetizedDebugUnitTest --max-workers=2 --console=plain` | **`29 / 29` PASSED** (`0` fail, `0` err, `0` skipped) |
| **Android Lint (`adfreeDebug` & `monetizedDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug --max-workers=2 --console=plain` | **`0` errors · `12` warnings** on BOTH flavors (`8` dependency advisories + `2` `mdpi`/`hdpi` `IconLauncherShape` + `2` intentional `FocusAccessibility.kt:1321,1972` `Gravity.LEFT/RIGHT`; `0` `UnusedResources`, `0` `PluralsCandidate`, `0` `UseKtx`) |
| **Multi-Variant Release, Debug & QA Compilation** | `.\gradlew.bat :app:assembleAdfreeDebug :app:assembleAdfreeQa :app:assembleAdfreeRelease :app:bundleAdfreeRelease :app:assembleMonetizedDebug --max-workers=2 --console=plain` | **`BUILD SUCCESSFUL in 8m 40s`** (`208` tasks: `122` executed, `86` up-to-date) |
| **Fail-Closed Release Guard Check** | `.\gradlew.bat :app:assembleMonetizedRelease --console=plain` | **Expected FAIL (`exit 1`)** at `:app:checkProductionConfig` (`Set a deployed HTTPS API_URL in ~/.gradle/gradle.properties`) |
| **Cloudflare Worker D1 & Route Tests** | `node --test backend\test\*.test.mjs` | **`12 / 12` PASSED** (`449.7366 ms`, `0` fail, `0` skipped; includes HTTP `413/400` payload validation & `/ssv` `60/hr` IP rate limit) |

---

## 2. Fresh APK, QA & AAB Artifacts + Binary Inspection (`f8d44fd`, SDK `36.0.0`)

| Artifact | Byte Size | SHA-256 Digest | Verified SDK Inspection (`apkanalyzer` / `zipalign` / `apksigner`) |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | `22,286,241` B (`21.25 MB`) | `3322bb2738caf435d20ae15cb9a52611f0c9b6fa424fd5d4bc0eac0f6159d8f1` | `pkg=com.stillfocus.app` · `10` DEX · `zipalign=0` · `apksigner=0` · **`0` Ads/UMP/WorkManager** · `AD_ID=False` · `FocusNotificationService` present |
| `app\build\outputs\apk\adfree\qa\app-adfree-qa.apk` | `20,883,513` B (`19.92 MB`) | `1b2fc41a7b7bcd2d34a008639193da2e538845b3d2ab619fcbc74440fa2a02c8` | `pkg=com.stillfocus.app.qa` *(side-by-side isolated DB/PIN QA build, `MindWillow QA`)* · `10` DEX · `zipalign=0` · `apksigner=0` · **`0` Ads/UMP/WorkManager** |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,408,058` B (`3.25 MB`) | `e051c8207818e1e291d40e11f388bbc9181536084e6c675670afc7044c2ff5ee` | **`1` DEX** (**`84.71%` R8 size shrink**, `mapping.txt` `54,326,605` B / `379,394` lines) · `zipalign=0` · **`0` Ads/UMP/`AD_ID`/WorkManager** (unsigned pending owner `.jks`) |
| `app\build\outputs\bundle\adfreeRelease\app-adfree-release.aab` | `6,263,715` B (`5.97 MB`) | `f1aac3720dc07678e56ba2b802f66734c4414a5c019dda1f9e3e32425f4c8c9f` | `167` ZIP entries (`67` `base/res/`, `1` `classes.dex`) · Manifest has **`0` `gms.ads`/`AD_ID`/`androidx.work`** · `FocusNotificationService` intact |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,278,102` B (`25.06 MB`) | `88484d55a8bd6d7e87c663694b895cf7908db30cc57961b79ba0b55e041138a8` | `pkg=com.stillfocus.app` · `11` DEX · `zipalign=0` · `apksigner=0` · `gms.ads=695`, `ump=21`, `work=318`, `AD_ID=True` strictly isolated behind `ADULT_18_PLUS` |

- **Bundled Native Libraries (`.so`):** Exclusively `libandroidx.graphics.path.so` (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) across all artifacts.
- **Preserved Historical Pre-Recovery Snapshot (`2026-12-01`):** `MindWillow-Latest-Broken-Baseline.zip` (`1,146,216` B, `SHA256=cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`).
- **Source Launch-Candidate Archive (`< 20 MB` verified at packaging):** `MindWillow-Complete-Launch-Candidate-Source.zip` (excludes `.git`, `.gradle`, `.kotlin`, `**/build/`, `local.properties`, `backend/wrangler.toml`, APKs/AABs, and `artifacts/` historical binary dumps; CRC `testzip()` clean).

---

## 3. Post-Recovery Hardware Gate (`4afb1ef..f8d44fd`)

- **`OWNER_MANUAL_ACCEPTANCE_PENDING`:** Zero `adb` device installs were performed during recovery/completion commits (`4afb1ef..f8d44fd`). Complete hardware acceptance across **Sections A–J** (**`310` launch trials + `24` built-in modes + `group_study` preview + `10` plants + `8` soundscapes + `NotificationListener` + `Easy View` + Dark/HI/`200%`/Reboot/Backup + isolated `.qa` PIN test**) awaits owner execution via [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md).

---

## 4. Historical Pre-Recovery Hardware Baselines (`4499e0e` + `726b4ff` on `Infinix_X6857B`, `2026-12-05`)

> Preserved strictly as **pre-recovery reference context** (`726b4ff`, prior to `4afb1ef..f8d44fd`):
- Confirmed historical Accessibility unbinds (`2026-12-03`) resulted from Transsion/XOS background reclaim kills (`dumpsys activity exit-info` reason `13`) with zero `AndroidRuntime` crashes.
- Preserved `stillfocus.db` (`200,704` B) and `stillfocus_vault.xml` (`958` B) across in-place `adb install -r` upgrades (`4499e0e` -> `726b4ff`).
- Verified `12/12` `com.JindoBlu.FourPlayers` reopen containment over `XBOOST AI` (`artifacts/device-gate/20261205-141228/device-gate.mp4`), Notification Shade suspend/restore, YouTube Study home block + Shorts `reel_watch_fragment_root` + XOS mini-window block, `720×1600` Dark/Light/Landscape/2-line wrap, `<1m` `22s` history entry, EN↔HI toggle, and `0` `StrictMode`/Crash lines.
- Pre-recovery `V3.0` (`ec51501`) recorded Cold Start `1,014 ms`, Hot Start `91 ms`, and `0.31%` UI jank.
