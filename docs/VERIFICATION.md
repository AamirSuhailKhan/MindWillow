# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v9`, Backup `schema = 6`)

> **Verification Honesty Rule:** Automated checks, exact APK checksums, Lint XML counts, and `apkanalyzer.bat` DEX checks below reflect direct observations after integrating ChatGPT's enforcement recovery patch (`FocusUp-Enforcement-Recovery-source.zip`) into `C:\Users\aamir\FocusUp` on **`2026-12-02`** (while preserving the local Gradle wrapper and Infinix XOS `NotificationShade` height-based suspension without requiring `isFocused`/`isActive`). **Physical device installation and the 12-item hardware acceptance suite on this merged APK remain `DEVICE_UNVERIFIED`** (`adb devices -l` and `adb mdns services` returned empty). Prior hardware install proof (`16:33 IST` on `23b3266`) predates these merged enforcement and UI changes and does not verify them.

---

## 1. Latest Post-Recovery Automated Verification (`2026-12-02`, `.\scripts\verify-recovery.ps1`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Core Unit Tests** | `.\gradlew.bat :core:test --no-daemon --console=plain` | **`57 / 57` PASSED** (`0` failures, `0` errors, `0` skipped; includes `RecoveryEnforcementTest`, `LivingGardenTest`, `ModeAndSafetyTest`, `V30ChallengeRegressionTest`) |
| **App Flavor Unit Tests (`adfree`)** | `.\gradlew.bat :app:testAdfreeDebugUnitTest --no-daemon --console=plain` | **`23 / 23` PASSED** (`0` failures, `0` errors, `0` skipped; includes `RecoveryRegressionTest`, `Milestone7AppTest` EN/HI parity, `StageEVerificationTest`, `AppLogicTest`) |
| **App Flavor Unit Tests (`monetized`)** | `.\gradlew.bat :app:testMonetizedDebugUnitTest --no-daemon --console=plain` | **`23 / 23` PASSED** (`0` failures, `0` errors, `0` skipped) |
| **Android Lint (`adfreeDebug` & `monetizedDebug`)** | `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug` | **`0` Errors · `11` Warnings** in both `lint-results-adfreeDebug.xml` and `lint-results-monetizedDebug.xml` |
| **Variant Assemblies & R8 Release** | `.\gradlew.bat :app:assembleAdfreeDebug :app:assembleMonetizedDebug :app:assembleAdfreeRelease` | **`BUILD SUCCESSFUL`** (`162` actionable tasks across `verify-recovery.ps1`) |
| **Cloudflare Worker Backend Suite** | `node --test backend\test\*.test.mjs` | **`10 / 10` PASSED** (`374.3043 ms`, `0` fail, `0` skipped) |

---

## 2. Fresh APK Artifacts & SHA-256 Checksums (`2026-12-02`)

| Artifact | Byte Size | SHA-256 | Notes (`apkanalyzer.bat`) |
|---|---|---|---|
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | `22,244,485` bytes | `6CEA117BAC5D0B74DAE5363BE31C17D05FD91C9B3361DC129FD94EA1696D9632` | Target build for `adb install -r` (`gms.ads = 0`, `play.core = 0`, `androidx.work = 0` in DEX) |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,243,434` bytes | `80FF1855C2881B217C6D35B06FDC1DB4C17893A14DC0920EA84DA4B79A0F6123` | R8 minified unsigned release APK |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,236,346` bytes | `059C537379ECAD8C565F160FA6EB0869BF59EA7E826677E433615D6EFE69E240` | Monetized variant (`gms.ads`, UMP & Billing included for adult `18+` gating) |

**Preserved Baseline Backup Archive (`2026-12-01` pre-recovery source snapshot):**
- `MindWillow-Latest-Broken-Baseline.zip`: `1,146,216` bytes · SHA-256 `cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`

---

## 3. Physical Hardware Status (`DEVICE_UNVERIFIED`) & Required 12-Item Acceptance

- **Current ADB State (`2026-12-02`):** `adb devices -l` and `adb mdns services` returned empty. Once Wireless ADB reconnects, install in place with `adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` (preserving `stillfocus.db`, Keystore PIN vault, and permissions — NEVER uninstall or `pm clear`).
- **Prior Baseline Reference (`2026-12-02 16:33 IST`, pre-merge `23b3266`):** In-place `adb -s 192.168.1.2:43791 install -r` succeeded on **Infinix NOTE 50X 5G** (`Infinix_X6857B`, Android 16), preserving `stillfocus.db` (`v9`) and Accessibility binding.
- **Pending On-Device Acceptance Checklist (Must be executed with screen recordings on APK `6CEA117BAC...`):**
  1. Block `FourPlayers` (`com.JindoBlu.FourPlayers`) for `15` minutes and open/reopen `30` times during the active restriction.
  2. Verify ordinary **Study Mode** with blocked apps.
  3. Verify **YouTube Study** across `30` repeated launches and app-switching cycles.
  4. Test approved (`@khanacademy` / `@3blue1brown`) and unapproved YouTube content (including Shorts/Home/missing-header denial).
  5. Verify that **Return Home** does not cancel an active rule.
  6. Verify no repeated overlay flickering or touch-through (and verify Infinix Notification Shade `>= 35%` suspension still works).
  7. Verify allowed applications remain accessible.
  8. Verify actual rule expiration.
  9. Verify mode ordering after customizing modes.
  10. Test the new botanical timer (`LivingFocusLandscape`), real plant growth, pause/resume, and **My Living Garden** (strictly completed focus sessions).
  11. Inspect ANR logs (`logcat`, `dumpsys`, `gfxinfo`) and measure runtime responsiveness.

*(Prior `2026-12-01` Infinix NOTE 50X 5G hardware run history remains documented under [docs/v30-audit/14_MASTER_ISSUE_TRACKER.md](v30-audit/14_MASTER_ISSUE_TRACKER.md) and [artifacts/v30-device-acceptance/](../artifacts/v30-device-acceptance/).)*
