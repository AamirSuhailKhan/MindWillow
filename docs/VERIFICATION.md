# Verification Evidence — FocusUp V2.3.0 (`versionCode = 4`, Commit `ec51501`)

**Full Stage E Reports:** [FINAL_RELEASE_CANDIDATE_REPORT.md](../artifacts/stage-e-release-candidate/reports/FINAL_RELEASE_CANDIDATE_REPORT.md) · [FINAL_MASTER_ISSUE_RESOLUTION_MATRIX.md](../artifacts/stage-e-release-candidate/reports/FINAL_MASTER_ISSUE_RESOLUTION_MATRIX.md) · [PHYSICAL_DEVICE_ACCEPTANCE_REPORT.md](../artifacts/stage-e-release-candidate/reports/PHYSICAL_DEVICE_ACCEPTANCE_REPORT.md)

---

## 1. Automated Build, Unit, Migration, Backend & Lint Results (`ec51501`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Full Gradle Verification** | `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug assembleAdfreeDebug assembleMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain` | **`BUILD SUCCESSFUL` in `15m 15s`** (`162` tasks, exit `0`) |
| **`:core:test` (`9` suites)** | `:core:test` | **`37 / 37` PASSED** (`0` failed, `0` skipped) |
| **`:app:testAdfreeDebugUnitTest`** | `AppLogicTest` (`11`), `Milestone7AppTest` (`3`), `StageEVerificationTest` (`4`) | **`18 / 18` PASSED** (`0` failed, `0` skipped) |
| **`:app:testMonetizedDebugUnitTest`** | `AppLogicTest` (`11`), `Milestone7AppTest` (`3`), `StageEVerificationTest` (`4`) | **`18 / 18` PASSED** (`0` failed, `0` skipped) |
| **Android Lint (`adfree` & `monetized`)** | `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` | **`0` Errors · `0` Code/Resource Warnings** (`8` external dependency version notices only) |
| **Cloudflare Worker Suite** | `node --test backend/test/*.test.mjs` | **`10 / 10` PASSED** (`252.4212 ms`, `0` failed, `0` skipped) |
| **SQLite `v5 -> v6 -> v7` In-Memory** | Forward migration replay check | `user_version = 7`, `integrity_check = ok`, `foreign_key_check = []`, existing rows preserved |
| **Output APKs (`versionCode = 4`, `2.3.0`)** | `assemble*` outputs | `adfreeDebug`: **`21,969,753` B** (`zipalign=0`, `apksigner=0`); `monetizedDebug`: **`25,961,618` B**; `adfreeRelease`: **`3,037,218` B** (unsigned R8 shrink test) |
| **Variant Isolation (`adfree` vs `monetized`)** | Merged manifests + DEX inspection | `adfree`: `0` `AD_ID`, `AdServices`, `MobileAds`, `AdActivity`, `WorkManager` (`4` dormant `billing:8.3.0` `DataTransport` manifest entries disclosed honestly). |

---

## 2. Physical Device Acceptance (`Infinix NOTE 50X 5G`, Android `16` / API `36`, `720×1600`)

- **Stage D Regression Retest (`7925009`, `21,844,062` B):** Verified `SD-01` YouTube Study (`YouTube 21.47.483`: empty fail-closed, `@khanacademy` watch allowed, Home/Shorts/`@TSeries` blocked; note selected Khan lecture had Made-for-Kids comments disabled on YouTube), `SD-03` `FourPlayers` `Return home` -> `XOSLauncher`, `SD-06` Focus CTA above fold, `SD-07` `All (24)` + `Group Study` `Preview`, `SD-08` aligned favourite tiles, `SD-09` `PackageManager` Insights labels, and `SD-10` `3×2` customize chips (`artifacts/stage-e-release-candidate/phase3_7925009/`).
- **V2.3.0 In-Place Upgrade (`v6 -> v7`) & Feature Acceptance (`ec51501`):**
  - Preserved `OpticsChapter`, `6` sessions, `1` achievement, and customized `Deep Focus Mode` (`50m`), backfilled `24` `mode_preset_state` rows, `user_version = 7`, `integrity_check = ok`, `foreign_key_check = []`, and restored `50m -> 90m · Strict` via `"Reset to recommended defaults"` (`SD-04a`).
  - Verified **`SD-02`** across **Chrome `158.0.8127.42`** (cookies/3-dot popups & hidden omnibox on `khanacademy.org`, `example.com` blocked steady `60s`) & **Brave `1.100.59`** (`v230_device/17a..18c`).
  - Verified **`SD-04b`** (`"Protection ready"`, `"Protection active"`, `"Protection is turned off"`), **`SD-11`** (`2.0x` font scaling with `Modes / Focus / Shield / More`), **`SD-12a`** (`Dark Canopy` + overlay), **`SD-12b`** (`RecoveryBackupDialog` mandatory ack/last-4/biometric/rotation + clean Keystore vault audit), **`SD-13`** (`"BREAK"` + `"Rest & recharge"`), Insights `"Shield"` wording, Planner, Hindi, Landscape, & SAF Export (`schema=5`, `0` secrets; temp file cleaned).
- **Clean Restored Device State:** `screen_off_timeout = 15000 ms`, `font_scale = 1.0`, Appearance `System`, English default, Portrait, `youtube_study_rules = 0`, `VAULT_KEY_NAMES_ONLY = ['enc_token_v1', 'parent_pin_fails', 'parent_pin_lock_until']`.
- **Remaining Open Manual / External Checks:** Live TalkBack traversal (`FU-UNV-01f`), supervised Reboot `BootReceiver` (`FU-UNV-01e`), manual Home-screen widget pin (`FU-UNV-01d`), uninterrupted live SAF Merge restore (`FU-UNV-01c`), remaining unlaunched built-in modes among `24` (`FU-UNV-01g`), non-kids YouTube Comments sheet spot-check, plus external Cloudflare & Play Console gates (`FU-EXT-01..02`).
