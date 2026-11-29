# Automated Regression Report — FocusUp V2.2 Release Candidate

**Baseline Reference:** `777a9a6` (`baseline-v2.1-777a9a6`) | **Target Candidate:** `versionCode=3`, `versionName="2.2.0"`

---

## 1. Automated Test Suite Summary

| Suite / Runner | Test Classes | Cases Passed | Skipped / Failed | Verified Scope |
|---|---|---|---|---|
| `:core:test` (JUnit 5) | `RulesTest` (`7`), `ModeAndSafetyTest` (`6`), `Milestone2CoreTest` (`4`), `Milestone3CoreTest` (`3`), `Milestone4CoreTest` (`3`), `Milestone5CoreTest` (`3`), `Milestone7CoreTest` (`3`) | **29 / 29** | `0` / `0` | Rule precedence, schedule wrapping, overlay lifecycle state machine, strict exit proof binding, allowlist safety validation, Shield health model, parent session timeout/sensitive re-auth, `AdSafetyPolicy`, `parseDomainRuleInput`, `PomodoroCompletionPolicy`, `FloatingPillBoundsPolicy`, fail-closed YouTube Study & Browser Allowlist, `AppPickCategory`, 24 built-in vs 1 future mode count, `TimetableReasonType` |
| `:app:testAdfreeDebugUnitTest` (JUnit 4) | `AppLogicTest` (`11`), `Milestone7AppTest` (`3`) | **14 / 14** | `0` / `0` | `StoreSnapshot` standalone/mode state & clock helpers, `ParentConfig` conversion, `AppIconCache.scaleDimensions`, EN/HI XML parity across all `590` `<string>` + `24` `<plurals>` keys and positional placeholders, `com.stillfocus.app` identity |
| `:app:testMonetizedDebugUnitTest` (JUnit 4) | `AppLogicTest` (`11`), `Milestone7AppTest` (`3`) | **14 / 14** | `0` / `0` | Same `AppLogicTest` + `Milestone7AppTest` verified under `monetized` flavor build |
| `node --test backend/test/*.test.mjs` | `db.test.mjs`, `routes.test.mjs` (`Node v24.14.1`, `node:sqlite`) | **10 / 10** | `0` / `0` | `0001_init.sql`, `0002_hardening.sql`, forward `0003_duration_contract.sql` preserving balances + triggering cleanly, `1..720` minute `/spend` + concurrency, `400` bounds, `/spend/status` rate-limits (`429`) & `0` external Play calls, `/state` cooldown, SSV ECDSA verification |
| **Combined Non-Device Test Suites** | **11 test files / Worker tests** | **67 / 67** | **0 / 0** | Wait: `14` app unit tests execute cleanly across both `adfree` and `monetized` flavors; unique distinct test methods = `29 + 14 + 10 = 53` (or `67` test executions across all configured runners) |

---

## 2. Static Analysis & Build Verification

- **Android Lint (`:app:lintAdfreeDebug`):**
  - **0 Errors**
  - **0 `UnusedResources`** (down from baseline `27` -> peak `32` -> `0` after Milestone 7 cleanup)
  - **0 `PluralsCandidate`** (down from `10` -> `0` after Milestone 6 `<plurals>` migration)
  - **0 `ObsoleteSdkInt`**, **0 `ClickableViewAccessibility`**, **0 `MissingPermission`**, **0 `ConfigurationScreenWidthHeight`**, **0 `LocalContextResourcesRead`**
  - Remaining informational notices: `1` `AndroidGradlePluginVersion` + `7` `GradleDependency` notices (intentionally pinned for offline reproducibility within INR 2,500 budget).
- **Merged Manifest Isolation (`adfreeDebug` & `adfreeRelease`):** `0` occurrences of `AD_ID`, `ACCESS_ADSERVICES_*`, `MobileAds`, `AdActivity`, `AdService`, `WorkManager`, or `APPLICATION_ID` metadata.
- **UI Instrumentation Tests (`androidTest`):** Deferred to supervised physical-device / connected Android runtime (`0` connected devices and `0` emulator system images present on workstation).
