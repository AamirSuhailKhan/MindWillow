# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v9`, Backup `schema = 6`)

> **Verification Honesty Rule:** Automated checks, exact APK checksums, Lint XML counts, and `apkanalyzer.bat` DEX checks below reflect direct observations after integrating ChatGPT's enforcement recovery patch (`FocusUp-Enforcement-Recovery-source.zip`) into `C:\Users\aamir\FocusUp` on **`2026-12-02`** (while preserving the local Gradle wrapper and Infinix XOS `NotificationShade` height-based suspension without requiring `isFocused`/`isActive`). At **`17:57 IST`**, the rebuilt `58deb33` `app-adfree-debug.apk` (`SHA256=541E2261...`) was installed in place via `adb install -r` onto **Infinix NOTE 50X 5G** (`INSTALL_AND_BIND_VERIFIED`, preserving `stillfocus.db`, PIN vault, and Accessibility binding) for live owner QA (`OWNER_QA_PENDING`). Feature-level hardware acceptance items in Section 3 are unexecuted until interactive QA completes.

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
| `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` (`58deb33`, installed) | `22,244,485` bytes | `541E22613E22E580DBD050F6AEAA6A2D93F90AFE9EDC55661F437B9213346FC4` | Target build installed in place via `adb install -r` at `17:57 IST` (`gms.ads = 0`, `play.core = 0`, `androidx.work = 0` in DEX) |
| `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | `3,243,434` bytes | `80FF1855C2881B217C6D35B06FDC1DB4C17893A14DC0920EA84DA4B79A0F6123` | R8 minified unsigned release APK |
| `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | `26,236,346` bytes | `059C537379ECAD8C565F160FA6EB0869BF59EA7E826677E433615D6EFE69E240` | Monetized variant (`gms.ads`, UMP & Billing included for adult `18+` gating) |

**Preserved Baseline Backup Archive (`2026-12-01` pre-recovery source snapshot):**
- `MindWillow-Latest-Broken-Baseline.zip`: `1,146,216` bytes · SHA-256 `cc9418080999611b4d79ede4e80babda6058c9777aedff28559e6c05e8519038`

---

## 3. Physical Hardware Status (`INSTALL_AND_BIND_VERIFIED` · `OWNER_TESTING_READY`)

- **In-Place Hardware Install (`2026-12-02 17:57 IST`):** Installed `app-adfree-debug.apk` (`SHA256=541E22613E22E580DBD050F6AEAA6A2D93F90AFE9EDC55661F437B9213346FC4`) onto **Infinix NOTE 50X 5G** (`adb-141303153C025110-ND8CNC._adb-tls-connect._tcp`, `192.168.1.2:45183`, `Infinix_X6857B`, Android 16) via `adb install -r` (`Success`, `versionCode=4`, `versionName=2.3.0`, `firstInstallTime=2026-12-01 17:05:56`, `lastUpdateTime=2026-12-02 17:57:14`).
- **Preserved State & Service Bind:** `stillfocus.db` (`192,512` bytes + `-shm`/`-wal`), `stillfocus_vault.xml` (`958` bytes), `settings.xml` (`1,288` bytes), and `enabled_accessibility_services = com.stillfocus.app/com.stillfocus.app.FocusAccessibility` preserved intact; `dumpsys accessibility` shows `Bound services: FocusUp blocking` and `Crashed services: {}`.
- **Owner Interactive Verification Ready (`OWNER_QA_PENDING`):** Feature-level runtime acceptance checklist below is handed over to the owner for live testing on device:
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
