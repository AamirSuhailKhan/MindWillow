# Verification Evidence — FocusUp (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v8`)

**V3.0 Audit Reports & Tracker:** [docs/v30-audit/README.md](v30-audit/README.md) · [docs/v30-audit/14_MASTER_ISSUE_TRACKER.md](v30-audit/14_MASTER_ISSUE_TRACKER.md) · [docs/v30-audit/40_FINAL_RELEASE_READINESS_VERDICT.md](v30-audit/40_FINAL_RELEASE_READINESS_VERDICT.md)  
**Stage E Baseline Reports (`ec51501`):** [FINAL_RELEASE_CANDIDATE_REPORT.md](../artifacts/stage-e-release-candidate/reports/FINAL_RELEASE_CANDIDATE_REPORT.md) · [FINAL_MASTER_ISSUE_RESOLUTION_MATRIX.md](../artifacts/stage-e-release-candidate/reports/FINAL_MASTER_ISSUE_RESOLUTION_MATRIX.md) · [PHYSICAL_DEVICE_ACCEPTANCE_REPORT.md](../artifacts/stage-e-release-candidate/reports/PHYSICAL_DEVICE_ACCEPTANCE_REPORT.md)

---

## 1. Latest Automated Build, Unit, Backend & Lint Results (`V2.4 Candidate + V3.0 Audit Fixes — 2026-12-01`)

| Check | Exact Command / Scope | Observed Result |
|---|---|---|
| **Full Gradle Verification** | `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug assembleAdfreeDebug assembleMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain` | **`BUILD SUCCESSFUL` in `10m 34s`** (`162` actionable tasks: `74` executed, `88` up-to-date, exit `0`) |
| **Kotlin Compiler Warnings / Errors** | Full `:core` + `adfreeDebug` + `monetizedDebug` + `adfreeRelease` build log | **`0` warnings · `0` errors** |
| **`:core:test` (`10` suites)** | `:core:test` | **`42 / 42` PASSED** (`0` failures, `0` errors, `0` skipped) |
| **`:app:testAdfreeDebugUnitTest`** | `AppLogicTest`, `Milestone7AppTest`, `StageEVerificationTest` | **`18 / 18` PASSED** (`0` failures, `0` errors, `0` skipped) |
| **`:app:testMonetizedDebugUnitTest`** | `AppLogicTest`, `Milestone7AppTest`, `StageEVerificationTest` | **`18 / 18` PASSED** (`0` failures, `0` errors, `0` skipped) |
| **Android Lint (`adfree` & `monetized`)** | `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` | **`0` Errors · `10` Warnings** (`8` Gradle/dependency advisories + `2` intentional physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices in `FocusAccessibility.kt`) |
| **Cloudflare Worker Suite** | `node --test backend\test\*.test.mjs` | **`10 / 10` PASSED** (`295.3256 ms`, `0` failed, `0` skipped) |
| **EN / HI String Parity** | `values/strings.xml` vs `values-hi/strings.xml` | **`736` strings + `29` plurals** matched in EN & HI |
| **Output APKs (`versionCode = 4`, `2.3.0`)** | `assemble*` outputs + `zipalign` + `apksigner` | `adfreeDebug`: **`22,210,505` B** (SHA-256 `6431f63af615f457ee70853fb6b3ea4e8239cb466d8f1d7db42990b78e22c66f`, `zipalign=0`, Signer SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`); `monetizedDebug`: **`26,202,366` B** (SHA-256 `2ceeb256f4f902c82eb857558b3cb5299720630d76c60d9999282f658b8b8980`); `adfreeRelease` (unsigned R8): **`3,144,542` B** (SHA-256 `16cf6f4b73ca3ec7633c4f5e59fa526f2c567afcb6314ac6e32815e78dae6ac6`) |
| **Variant Isolation (`adfree` vs `monetized`)** | `apkanalyzer.bat dex packages` (`gms.ads\|adservices\|androidx.work`) & `manifest print` (`AD_ID\|AdActivity\|WorkManagerInitializer`) | `adfreeDebug`: **`0` DEX / `0` manifest**; `adfreeRelease`: **`0` DEX / `0` manifest**; `monetizedDebug`: **`10,855` DEX / `4` manifest** |

*(Prior Stage E `ec51501` automated gate also passed cleanly: `37/37` core, `18/18` per flavor, `10/10` backend, SQLite `v5->v6->v7` integrity verified.)*

---

## 2. Historical Physical Device Acceptance Baseline (`ec51501` on `Infinix NOTE 50X 5G`, Android `16` / API `36`, `720×1600`)

> **Important Honesty Notice:** The physical runs below were captured at `7925009` and `ec51501` (SQLite `v7`). Wireless ADB was disconnected (`adb devices -l` empty) on `2026-12-01`, so all post-`ec51501` V2.4 & V3.0 builds (`774924f`, `61e1b68`, `d9fa461..HEAD`) are **`DEVICE_UNVERIFIED`** until retested on the Infinix phone.

- **Stage D Regression Retest (`7925009`, `21,844,062` B):** Verified `SD-01` YouTube Study (`YouTube 21.47.483`: empty fail-closed, `@khanacademy` watch allowed, Home/Shorts/`@TSeries` blocked; note selected Khan lecture had Made-for-Kids comments disabled on YouTube), `SD-03` `FourPlayers` `Return home` -> `XOSLauncher`, `SD-06` Focus CTA above fold, `SD-07` `All (24)` + `Group Study` `Preview`, `SD-08` aligned favourite tiles, `SD-09` `PackageManager` Insights labels, and `SD-10` `3×2` customize chips (`artifacts/stage-e-release-candidate/phase3_7925009/`).
- **V2.3.0 In-Place Upgrade (`v6 -> v7`) & Feature Acceptance (`ec51501`):**
  - Preserved `OpticsChapter`, `6` sessions, `1` achievement, and customized `Deep Focus Mode` (`50m`), backfilled `24` `mode_preset_state` rows, `user_version = 7`, `integrity_check = ok`, `foreign_key_check = []`, and restored `50m -> 90m · Strict` via `"Reset to recommended defaults"` (`SD-04a`).
  - Verified **`SD-02`** across **Chrome `158.0.8127.42`** (cookies/3-dot popups & hidden omnibox on `khanacademy.org`, `example.com` blocked steady `60s`) & **Brave `1.100.59`** (`v230_device/17a..18c`).
  - Verified **`SD-04b`** (`"Protection ready"`, `"Protection active"`, `"Protection is turned off"`), **`SD-11`** (`2.0x` font scaling with `Modes / Focus / Shield / More`), **`SD-12a`** (`Dark Canopy` + overlay), **`SD-12b`** (`RecoveryBackupDialog` mandatory ack/last-4/biometric/rotation + clean Keystore vault audit), **`SD-13`** (`"BREAK"` + `"Rest & recharge"`), Insights `"Shield"` wording, Planner, Hindi, Landscape, & SAF Export (`schema=5`, `0` secrets; temp file cleaned).
- **Clean Restored Device State (`ec51501`):** `screen_off_timeout = 15000 ms`, `font_scale = 1.0`, Appearance `System`, English default, Portrait, `youtube_study_rules = 0`, `VAULT_KEY_NAMES_ONLY = ['enc_token_v1', 'parent_pin_fails', 'parent_pin_lock_until']`.

---

## 3. Queued Physical Acceptance & Regain Benchmark (`FU-311` — Waiting for Wireless ADB)

1. In-place upgrade (`adb install -r`) preserving user data + SQLite `v7 -> v8` migration integrity & `schema = 6` Backup Merge roundtrip (`FU-303`).
2. `20x` repeated blocked-app launch + `60s` screen recording flicker audit (`FU-301`) + split-screen/PiP containment (`FU-302`).
3. Side-by-side live blocking latency & visual stability comparison against installed **Regain** on the same Infinix device.
4. Study Library custom video/playlist match labels, `schoolLevel`/`learningGoal` persistence, Plan `"Open lesson"`, Timetable `"Focus"` launch, 21:30 Bedtime Notification, Kids + YouTube Kids flow, non-kids YouTube Comments sheet, TalkBack traversal (`48dp` Pill + pane titles), Launcher Widget pin, and Reboot persistence (`FU-UNV-01`, `FU-EXT-01..02`).
