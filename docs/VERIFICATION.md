# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v9`, Backup `schema = 6`)

> **Verification Honesty Rule:** Automated checks, exact APK checksums, Lint XML counts, and local unit suites below reflect direct observations on **`2026-12-03`** after applying Consolidated Batch 1 + 2 + 3 (`FocusAccessibility` 800 ms timed-block reopen guard & `ytAllowStreak` hold; immersive edge-to-edge running `FocusScreen` timer & layered `LivingFocusLandscape`; `<1m` recent sessions, friendly `"Lock session (10s to end)"`, collapsed `"Developer info"`, shared `SanctuaryEmptyState` & `ShieldPermissionRecoveryCard`) into `C:\Users\aamir\FocusUp`. **Physical device installation and runtime acceptance for this new APK (`4AE16896DB...`) remain `DEVICE_UNVERIFIED`** (`adb devices -l` and `adb mdns services` returned empty). Prior installs (`20:06 IST` on `b754115`, `17:57 IST` on `58deb33`, `16:33 IST` on `23b3266`) predate Batch 1–3 and do not verify them.

---

## 1. Latest Post-Merge Automated Verification (`2026-12-03`, `.\scripts\verify-recovery.ps1`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Core Unit Tests** | `.\gradlew.bat :core:test --no-daemon --console=plain` | **`60 / 60` PASSED** (`0` failures, `0` errors, `0` skipped; includes `WindowEvidenceRegressionTest` (3 methods), `RecoveryEnforcementTest`, `LivingGardenTest`, `ModeAndSafetyTest`, `V30ChallengeRegressionTest`) |
| **App Flavor Unit Tests (`adfree`)** | `.\gradlew.bat :app:testAdfreeDebugUnitTest --no-daemon --console=plain` | **`24 / 24` PASSED** (`0` failures, `0` errors, `0` skipped; includes `RecoveryRegressionTest` with `setFocusBlockSelectionAsync` & `StrictMode` checks) |
| **App Flavor Unit Tests (`monetized`)** | `.\gradlew.bat :app:testMonetizedDebugUnitTest --no-daemon --console=plain` | **`24 / 24` PASSED** (`0` failures, `0` errors, `0` skipped) |
| **Android Lint (`adfreeDebug` & `monetizedDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug` | **`0` Errors · `15` Warnings** in both `lint-results-adfreeDebug.xml` and `lint-results-monetizedDebug.xml` |
| **Variant Assemblies & R8 Release** | `.\gradlew.bat :app:assembleAdfreeDebug :app:assembleMonetizedDebug :app:assembleAdfreeRelease` | **`BUILD SUCCESSFUL`** (`162` actionable tasks across `verify-recovery.ps1`) |
| **Cloudflare Worker Backend Suite** | `node --test backend\test\*.test.mjs` | **`11 / 11` PASSED** (`625.1713 ms`, `0` fail, `0` skipped; includes atomic `checkRateLimit` concurrent burst + window reset test) |

---

## 2. Fresh APK Artifacts & SHA-256 Checksums (`2026-12-03`)

| Artifact | Byte Size | SHA-256 | Notes (`apkanalyzer.bat`) |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | `22,251,473` bytes | `4AE16896DB2BCC3D834734BE80BC2E4E3B25B2D0E237B750D47C93C55FBC274F` | Consolidated Batch 1–3 debug build, ready for `adb install -r` when ADB reconnects (`DEVICE_UNVERIFIED`) |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,246,790` bytes | `1618B227E978A3D3B19A1BC97ED5AE9A2DA4844BE53B856639B6AC3DDC204835` | R8 minified unsigned release APK |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,240,258` bytes | `0489DD0A7A3C8CE6E60C01818642FF8193BAA3F9A2E2BC471DEBE75016C90FB7` | Monetized variant (`gms.ads`, UMP & Billing included for adult `18+` gating) |

**Preserved Baseline Backup Archive (`2026-12-01` pre-recovery source snapshot):**
- `MindWillow-Latest-Broken-Baseline.zip`: `1,146,216` bytes · SHA-256 `cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`

---

## 3. Physical Hardware Status (`DEVICE_UNVERIFIED` on Batch 1–3 APK `4AE16896DB...`)

- **Current ADB State (`2026-12-03 22:38 IST`):** `adb devices -l` and `adb mdns services` returned empty, so APK `4AE16896DB2BCC3D834734BE80BC2E4E3B25B2D0E237B750D47C93C55FBC274F` is **source fixed — verification pending**. Once Wireless ADB reconnects, install in place with `adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` (preserving `stillfocus.db`, PIN vault, and Accessibility binding).
- **Prior Baseline Install Reference (`2026-12-03 20:06:30 IST`, pre-Batch `b754115`):** In-place `adb install -r` succeeded on **Infinix NOTE 50X 5G** (`192.168.1.2:35853`), preserving `stillfocus.db` (`192,512` bytes) and `FocusUp blocking` Accessibility binding.
- **Final Hardware Gate Checklist (Pending execution on APK `4AE16896DB...`):**
  1. Block `Amazon` and `FourPlayers` (`com.JindoBlu.FourPlayers`) independently for `15` minutes; test immediate reopening and reopening after `5s`, `15s`, and `60s`, plus switching between blocked and allowed apps, Recent Apps, Home, and Back (`30` repeated launches per target).
  2. Verify ordinary **Study Mode** with blocked apps and **YouTube Study Mode** across `30` repeated launches/switches (Home feed, Shorts, approved educational videos, unapproved videos, comments, fullscreen, rapid switching, missing metadata; confirm stale approval cannot authorize normal YouTube Home).
  3. Verify `Return Home` never cancels an underlying rule, overlay does not repeatedly blink or allow touch-through, screen lock/unlock, Notification Shade (including Infinix `WindowEvidencePolicy`), and actual rule expiration.
  4. Verify modal app-selection dialog + activation flow, animated plant growth (`LivingFocusLandscape` `260.dp`), pause/resume, completed sessions in **My Living Garden**, EN/HI, Dark/Light, and StrictMode/ANR performance inspection.
