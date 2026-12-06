# Final Independent Audit Report — **MindWillow** (`com.stillfocus.app`)

> **Audit Date:** `2026-12-06` · **Package / QA Package:** `com.stillfocus.app` / `com.stillfocus.app.qa` (`versionName = 2.3.0`, `versionCode = 4`, `minSdk = 26`, `targetSdk = 36`, SQLite Schema `v10`, Local Backup `schema = 6`)
> **Strict Independence Standard:** No historical report or earlier test result was trusted without re-inspecting actual source files, rebuilding release/QA artifacts, checking merged manifests/DEX/ELF alignment, and writing regression tests against real failure paths.

---

## 1. Audited Module & File Coverage

Every active subsystem in `C:\Users\aamir\FocusUp` was inspected directly at the source level:

| Subsystem | Files Inspected | Notes |
|---|---|---|
| **Core Kotlin Engine (`core/`)** | `Rules.kt`, `ModeEngine.kt`, `ModePolicyEngine.kt`, `ModeCatalog.kt`, `NotificationFilterPolicy.kt`, `LifecyclePolicy.kt`, `LivingGardenPolicy.kt`, `LocalBackupCodec.kt`, `SecurityPolicies.kt`, `PresetSyncPolicy.kt`, `SessionTransitionPolicy.kt`, `YouTubeAndBrowser.kt`, `WindowEvidencePolicy.kt`, `AdSafetyPolicy.kt`, `BillingAndAccessPolicies.kt` | Verified 24 active built-in modes + `group_study` preview, conflict priorities, strict exit proofs, JSON parser bounds, and fail-closed safety policies |
| **Android Services, Storage & Monetization (`app/`)** | `Store.kt`, `FocusAccessibility.kt`, `FocusNotificationService.kt`, `BlockingOverlay.kt`, `MainActivity.kt`, `AmbientAudio.kt`, `Monetization.kt`, `StillFocusApp.kt`, `AppRuntimeState.kt`, `ParentAuthController.kt`, `app/build.gradle.kts`, `AndroidManifest.xml`, `proguard-rules.pro` | Audited SQLite v9→v10 migration, Accessibility/Notification boundaries, Billing/UMP/Worker integration, and ProGuard keep rules |
| **Compose UI, Botanical Views & Localization (`ui/`, `res/`)** | `FocusScreen.kt`, `ModesScreen.kt`, `PlanScreen.kt`, `StatsScreen.kt`, `BlockScreen.kt`, `KidsAndParentScreen.kt`, `MoreScreen.kt`, `LivingGarden.kt`, `values/strings.xml`, `values-hi/strings.xml` | Audited responsive scaling, Dark Canopy styling, TalkBack semantics, touch targets, plural formatting, and non-ASCII labels |
| **Cloudflare Worker Backend & SQL (`backend/`)** | `backend/src/index.mjs`, `backend/src/security.mjs`, `backend/migrations/0001..0003.sql`, `backend/test/*.test.mjs` | Audited auth tokens, ECDSA SSV verification, Play Developer API `/subscriptionsv2`, D1 migrations, and atomic rate/rebind guards |
| **Public Legal / Docs Site (`website/`, `docs/`)** | `website/{index,privacy,terms,support,delete-data}.html`, `docs/*.md` | Audited flavor honesty, privacy claims, deletion instructions, and reconciliation across all 208 historical issues (`MW-001..MW-208`) |

---

## 2. Independent Findings Fixed During This Audit (`AUD-01` through `AUD-20`)

Full line-by-line tracking and verification mapping appear in [MASTER_ISSUE_RESOLUTION_MATRIX.md](MASTER_ISSUE_RESOLUTION_MATRIX.md). Summary by severity: **`4` P0**, **`12` P1**, **`4` P2** (`20` confirmed local findings, all **`SOURCE_FIXED`** cleanly without unneeded rewrites):

### Critical (`P0`) Fixes
- **`AUD-01` — Notification Filter Safety & Consistency:** [NotificationFilterPolicy.kt](../core/src/main/kotlin/com/stillfocus/core/NotificationFilterPolicy.kt) & [FocusNotificationService.kt](../app/src/main/java/com/stillfocus/app/FocusNotificationService.kt) now derive restrictions directly from unified `ModePolicyEngine.resolveEffectiveState()`, protect essential dialer/MMS/system/launcher/MindWillow packages (`protectedPackages(appCtx) + ModeCatalog.DEFAULT_READING_STUDY_PACKAGES`), respect temporary pauses and expired timers, keep allowlist-mode safe, and added explicit `-keep` in [proguard-rules.pro](../app/proguard-rules.pro). Never reads notification text/bodies (`android.title`/`android.text` remain untouched).
- **`AUD-02` — Modern YouTube `21.47+` Shorts Detection:** Added missing `"reel_watch_fragment_root"` and `"shorts_player_view_pager"` IDs to `Rules.YOUTUBE_SHORT_IDS` in [Rules.kt](../core/src/main/kotlin/com/stillfocus/core/Rules.kt) so `shortVideo()` modes (`shorts_free`, `study`, `digital_minimalist`, `youtube_study`, etc.) catch modern Shorts containers consistently with `YouTubeAccessibilityRegistry`.
- **`AUD-03` — Kids Expiry Poison-Pill Session ID:** Fixed `openSession?.id ?: 0L` (previously `startWall ~ 1.76e12ms`) in [Store.kt](../app/src/main/java/com/stillfocus/app/Store.kt) plus one-time self-heal for legacy `last_completed_session_id >= 1_000_000_000_000L`, preventing permanent suppression of later focus completions.
- **`AUD-04` — Stopwatch Plant/Achievement Parity & False 1s Unlock:** Introduced `LivingPlantGrowth.isEligibleCompletedSession()` in [LivingGardenPolicy.kt](../core/src/main/kotlin/com/stillfocus/core/LivingGardenPolicy.kt) (`>= 10m` when duration hits `720m` sentinel; `actual >= duration` otherwise) and updated [LivingGarden.kt](../app/src/main/java/com/stillfocus/app/ui/components/LivingGarden.kt), [StatsScreen.kt](../app/src/main/java/com/stillfocus/app/ui/screens/StatsScreen.kt), and [Store.kt](../app/src/main/java/com/stillfocus/app/Store.kt) (also requiring `actual >= 60s` for `first_session`).

### Major (`P1`) & Polish (`P2`) Fixes
- **`AUD-05` & `AUD-06` (`P1`):** Unified non-strict Kids/schedule locks inside `Store.tryFinishActiveLocked`, propagated `RequiresCaregiverPin` callbacks cleanly to `MainActivity` and `ModesScreen`, moved `studyRulesLocked()` to live SQLite reads under `@Synchronized`, synchronized `setPrefBooleanAsync`/`toggleModeFavoriteAsync`, and fixed hidden 180-credit Stopwatch charge in `MainActivity.authorizeAndStart`.
- **`AUD-07` & `AUD-08` (`P1`):** Fixed `generateStudyTimetable` small `15m` goal allocation (`minBlock = 5`), preserved active tasks/chapters/exams even if parent subject was removed, cleaned dangling `tasks.source_rule_id` in `deleteYouTubeItemAsync`, added `MAX_JSON_DEPTH = 32` to `LocalBackupCodec.JsonParser`, bounded SAF backup reading in `MoreScreen`, fixed Merge schedule/Kids-restriction preservation + synchronous `commit()`, and synced `MainActivity` prefs on `snap.revision`.
- **`AUD-09` (`P1`):** Upgraded `stillfocus.db` non-destructively from `v9` to **`v10`** (`createV10Indexes(db)` adding 7 covering indexes on `sessions`, `block_events`, `youtube_study_rules`, `tasks`, `chapters`, `exams`) and updated UI `Schema v10`.
- **`AUD-10` (`P1`):** Fixed `Monetization.kt` main-thread Billing callbacks, awaited `verifyPurchasesNow()` before `refresh()` in `restore()`, guarded phantom pending-delete banner on empty vault token, saved `pendingRecovery` when offline `/refund` fails; hardened [backend/src/index.mjs](../backend/src/index.mjs) with 1h expired-Play lookup cooldown, Play-outage resilience inside `/spend`, `409` duration mismatch protection, atomic SQL rebind-limit update in `/purchase`, and `rate_limits` cleanup inside `/delete`.
- **`AUD-11`–`AUD-19` (`P1`/`P2`):** Fixed `externalTabRequest == 0` notification routing, inverted `FocusScreen` `headerSub`, unified `sound_volume` pref store (`"settings"`), removed `GENTLE_AMBIENCE` 1 Hz wrap glitch via independent `padPhaseA/C/E`, cleaned `BlockingOverlay` `MICRO` duplicate string & unused `FULL`-tier halo animator, fixed Hindi `0`-app plural (`modes_builder_review_fmt`) & Devanagari weekday `.take(3)` truncation, improved TalkBack `liveRegion=Polite` / radio semantics / 48dp Kids swatches, and fixed [website/index.html](../website/index.html) (`10` species) & [website/delete-data.html](../website/delete-data.html) (removed instruction to email raw secret token).
- **`AUD-20` (`P1`):** Added comprehensive behavioral tests covering all 24 active built-in modes + `group_study`, deep-nesting backup DoS, Kids `0L` sentinel, `15m` 4-subject timetable, stopwatch eligibility, `50`-entry diagnostic FIFO, Hindi `0`-count plural formatting, and removed test tautologies in `AppLogicTest` / `StageEVerificationTest`.

---

## 3. Reconciled Historical Inventory (`MW-001` through `MW-208`)

Every single historical issue (`MW-001`..`MW-208`) was verified character-for-character against Appendix A (`0` missing IDs, `0` description mismatches) in [MASTER_ISSUE_RESOLUTION_MATRIX.md](MASTER_ISSUE_RESOLUTION_MATRIX.md):

- **Total Reconciled Entries:** `208` (`MW-001`..`MW-208`) + `20` new findings (`AUD-01`..`AUD-20`)
- **Automated Evidence Coverage:** `105` `MW-*` items carry direct `UNIT_VERIFIED` assertions + `4` `INTEGRATION_VERIFIED` backend route tests; `174` carry `SOURCE_FIXED` fixes cleanly verified by inspection/compilation.
- **Explicit Platform / External / Deferral Truth:** `15` rows explicitly declare `PLATFORM_LIMITED` (e.g., OEM XOS aggressive background killing, Android 13+ Restricted Settings prompt, OS Settings pin, 3-finger screenshot gestures, dynamic external app View ID drift), `4` remain `INTENTIONALLY_DEFERRED` (`group_study` future preview, multi-child profiles, cloud cross-device sync, `adfree` AdMob omission), `15` remain `EXTERNAL_CONFIGURATION_REQUIRED` (Cloudflare Worker deploy, D1 migrations, Play Console SKU/tester/review, AdMob SSV setup, upload keystore, legal contact publishing), and `182` await live hardware / owner visual & physical acceptance (`OWNER_MANUAL_ACCEPTANCE_PENDING`).

---

## 4. Automated Test, Lint & Security Verification Summary

Executed locally on current code (`C:\Users\aamir\FocusUp`):

| Check Command | Observed Result | Scope / Notes |
|---|---|---|
| `:core:test` | **`69/69` PASSED** (`0` fail, `0` skip, `16` suites) | Covers all 24 modes, YT Study rules/shorts, notification filter policy, JSON depth limit, stopwatch plant rules, strict exit, PBKDF2/lockout, backup codec |
| `:app:testAdfreeDebugUnitTest` | **`29/29` PASSED** (`0` fail, `0` skip, `4` suites) | Includes `AppLogicTest`, `RecoveryRegressionTest`, `StageEVerificationTest`, `Milestone7AppTest` (`872` EN/HI strings + `36` plurals including Hindi `0`-count) |
| `:app:testMonetizedDebugUnitTest` | **`29/29` PASSED** (`0` fail, `0` skip, `4` suites) | Mirrors full app suite cleanly under `monetized` flavor manifest/AdBridge/Worker code |
| `node --test backend\test\*.test.mjs` | **`13/13` PASSED** (`0` fail, `0` skip) | Covers D1 schema `0001..0003`, auth tokens, ECDSA SSV, atomic rate limits, `/spend` Play-outage tolerance & `409`, `/purchase` rebind cap, `/delete` |
| `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` | **`0` Errors · `12` Warnings each** | `AndroidGradlePluginVersion` x1, `GradleDependency` x7, `IconLauncherShape` x2 (legacy `mipmap-mdpi`/`hdpi` round fallback PNGs; `minSdk=26` uses adaptive XML icons), `RtlHardcoded` x2 (`FocusAccessibility.kt:1321,1972` intentional physical screen geometry — preserved intentionally) |
| `:app:assembleMonetizedRelease` | **Verified Fail-Closed (documented gate)** | Aborts cleanly at `:app:checkProductionConfig` when HTTPS `API_URL` / live AdMob IDs are unset |

---

## 5. Honest Remaining Blockers Before Store Submission

1. **Physical Hardware Acceptance (`Infinix NOTE 50X 5G`):** Wireless ADB non-destructive hardware checks follow directly in this verification wave, plus owner hands-on visual sign-off for TalkBack, Hindi/Dark Canopy aesthetics, 200% scaling, landscape, Regain benchmark, and Play demo recording (`OWNER_MANUAL_ACCEPTANCE_PENDING`).
2. **External Launch Provisioning (`₹0` local compliance preserved):** Google Play Developer account registration & identity checks, RSA upload keystore & Play App Signing, Cloudflare Worker + D1 deployment, Play Console `stillfocus_monthly` SKU, AdMob live App/Rewarded IDs (only if publishing `monetized`), Privacy Policy/Website hosting with real legal contact details, and `12 testers / 14 days` closed testing remain `EXTERNAL_CONFIGURATION_REQUIRED`.
