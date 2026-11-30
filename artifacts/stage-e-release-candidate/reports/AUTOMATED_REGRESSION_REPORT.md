# Automated Regression Report — FocusUp V2.3.0 (`versionCode = 4`, Commit `ec51501`)

All commands listed below were executed on the final V2.3.0 code state (`ec51501`) with zero mocked assertions, zero skipped tests, and exit code `0`.

---

## 1. Gradle Full Build, Test & Lint Verification

**Command:**
`.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug assembleAdfreeDebug assembleMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain`

**Outcome:** **`BUILD SUCCESSFUL` in `15m 15s`** (`162` actionable tasks, exit `0`).

| Suite / Task | Result | Coverage Breakdown |
|---|---|---|
| **`:core:test`** | **`37 / 37` PASSED** (`0` failed, `0` skipped) | `Milestone2CoreTest` (`4/4`), `Milestone3CoreTest` (`5/5`), `Milestone4CoreTest` (`3/3`), `Milestone5CoreTest` (`3/3`), `Milestone7CoreTest` (`3/3`), `ModeAndSafetyTest` (`7/7`), `PresetAndShieldTest` (`3/3`), `RulesTest` (`7/7`), `UiAndAppearanceTest` (`2/2`) |
| **`:app:testAdfreeDebugUnitTest`** | **`18 / 18` PASSED** (`0` failed, `0` skipped) | `AppLogicTest` (`11/11`), `Milestone7AppTest` (`3/3`), `StageEVerificationTest` (`4/4`) |
| **`:app:testMonetizedDebugUnitTest`** | **`18 / 18` PASSED** (`0` failed, `0` skipped) | `AppLogicTest` (`11/11`), `Milestone7AppTest` (`3/3`), `StageEVerificationTest` (`4/4`) |
| **`:app:lintAdfreeDebug`** | **`0` Errors · `0` Code/Resource Warnings** | Only `8` external dependency version notices (`1` `AndroidGradlePluginVersion`, `7` `GradleDependency`); `0` `UnusedResources`, `0` `PluralsCandidate`, `0` `ClickableViewAccessibility` |
| **`:app:lintMonetizedDebug`** | **`0` Errors · `0` Code/Resource Warnings** | Same `8` dependency version notices only |
| **`assembleAdfreeDebug`** | **PASSED** | `21,969,753` bytes (`app-adfree-debug.apk`), `zipalign=0`, `apksigner=0` |
| **`assembleMonetizedDebug`** | **PASSED** | `25,961,618` bytes (`app-monetized-debug.apk`) |
| **`assembleAdfreeRelease`** | **PASSED** | `3,037,218` bytes (`app-adfree-release-unsigned.apk`, R8 shrunk) |

---

## 2. Backend & SQLite Schema Regression Checks

| Check | Command / Scope | Exact Outcome |
|---|---|---|
| **Cloudflare Worker Node Suite** | `node --test backend/test/*.test.mjs` | **`10 / 10` PASSED** (`0` failed, `0` skipped, `252.4212 ms`) |
| **SQLite `v5 -> v6 -> v7` In-Memory DDL Check** | Host SQLite upgrade replay (`Store` schema contract) | `PRAGMA user_version = 7`, `PRAGMA integrity_check = ok`, `PRAGMA foreign_key_check = []`, custom `study` duration (`45`), `custom_1`, `tasks`, `sessions`, `parent_config` preserved |
| **EN / HI Resource Parity** | `strings.xml` vs `values-hi/strings.xml` + `Milestone7AppTest` | **`627` `<string>` + `28` `<plurals>`** 100% matched across both locales |
| **Merged Manifest & DEX Variant Isolation** | Inspected `adfreeDebug`, `adfreeRelease`, `monetizedDebug` (`321a2ef`; unchanged manifest/deps at `ec51501`) | `adfree`: `AD_ID=0`, `ADSERVICES=0`, `MobileAds=0`, `AdActivity=0`, `WorkManager=0`, `4` dormant `billing:8.3.0` `DataTransport` refs. `monetized`: `AD_ID=2`, `ADSERVICES=3`, `MobileAds=1`, `AdActivity=2`, `AdService=1`, `androidx.work=14` |
