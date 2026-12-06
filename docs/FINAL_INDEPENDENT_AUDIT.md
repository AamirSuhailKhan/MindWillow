# Final Independent Audit Report — **MindWillow** (`com.stillfocus.app`)

> **Audit Date:** `2026-12-06` · **Frozen Code Commit:** `b914825` (`b914825ad466d75bde9dafa8f5020057cef64844`) · **Package / QA Package:** `com.stillfocus.app` / `com.stillfocus.app.qa` (`versionName = 2.3.0`, `versionCode = 4`, `minSdk = 26`, `targetSdk = 36`, SQLite Schema `v10`, Local Backup `schema = 6`)
> **Strict Independence Standard:** No historical report or earlier test result was trusted without re-inspecting actual source files, testing SQLite `v10` query plans directly in `SQLite 3.50.4`, rebuilding all release/QA artifacts, checking merged manifests/DEX/signing/ELF alignment, and writing regression tests against real failure paths. Physical-device ADB testing was stopped (`OWNER_MANUAL_ACCEPTANCE_PENDING`).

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
- **`AUD-07` & `AUD-08` (`P1`):** Fixed `generateStudyTimetable` small `15m` goal allocation (`minBlock = 5`), preserved active tasks/chapters/exams even if parent subject was removed, cleaned dangling `tasks.source_rule_id` in `deleteYouTubeItemAsync`, added `MAX_JSON_DEPTH = 32` to `LocalBackupCodec.JsonParser` + expanded `FORBIDDEN_SECRET_KEYS` with exact `SecureVault` keys, bounded SAF backup reading in `MoreScreen`, added Caregiver PIN prompt for `BackupImportMode.REPLACE` & fixed hardcoded `applyParentConfig=true` bug (`MoreScreen.kt:808,832`), fixed Merge schedule/Kids-restriction preservation + synchronous `commit()`, and synced `MainActivity` prefs on `snap.revision`.
- **`AUD-09` (`P1`):** Upgraded `stillfocus.db` non-destructively from `v9` to **`v10`** (`createV10Indexes(db)` adding partial `idx_sessions_finished_start ON sessions(start DESC) WHERE finished IS NOT NULL` + 6 covering indexes across `block_events`, `youtube_study_rules`, `tasks`, `chapters`, `exams`, verified via C-SQLite `3.50.4` `EXPLAIN QUERY PLAN` with zero `TEMP B-TREE` sorts) and updated UI `Schema v10`.
- **`AUD-10` (`P1`):** Fixed `Monetization.kt` main-thread Billing callbacks, added `restoreInFlight`/`connectInFlight` guards, awaited `verifyPurchasesNow()` before `refresh()` in `restore()`, guarded phantom pending-delete banner on empty vault token, saved `pendingRecovery` when offline `/refund` fails; hardened [backend/src/index.mjs](../backend/src/index.mjs) with 1h expired-Play lookup cooldown, Play-outage resilience inside `/spend`, `409` duration mismatch protection, atomic SQL rebind-limit update in `/purchase`, and complete 5-key `rate_limits` cleanup (incl. `spend:`) inside `/delete`.
- **`AUD-11`–`AUD-19` (`P1`/`P2`):** Fixed `externalTabRequest == 0` notification routing, inverted `FocusScreen` `headerSub`, unified `sound_volume` pref store (`"settings"`), scrubbed legacy poisoned `rawLastHandled` Kids ID (`Store.kt:954`), removed `GENTLE_AMBIENCE` 1 Hz wrap glitch via independent `padPhaseA/C/E`, cleaned `BlockingOverlay` `MICRO` duplicate string & unused `FULL`-tier halo animator, fixed Hindi `0`-app plural (`modes_builder_review_fmt`) & Devanagari weekday `.take(3)` truncation, improved TalkBack `liveRegion=Polite` / radio semantics / 48dp Kids swatches, and fixed [website/index.html](../website/index.html) (`10` species) & [website/delete-data.html](../website/delete-data.html) (removed instruction to email raw secret token).
- **`AUD-20` (`P1`):** Added comprehensive behavioral tests covering all 24 active built-in modes + `group_study`, strict proof replay/action/boot rejection, `ParentSessionPolicy`, deep-nesting backup DoS, full `LocalBackupCodec` roundtrip/schema/secret/orphan-FK checks, Kids `0L` sentinel, `15m` 4-subject timetable, stopwatch eligibility, `50`-entry diagnostic FIFO, Hindi `0`-count plural formatting, concurrent `/spend` & `/purchase` Worker contention, and removed test tautologies in `AppLogicTest` / `StageEVerificationTest`.

---

## 3. Reconciled Historical Inventory (`MW-001` through `MW-208`)

Every single historical issue (`MW-001`..`MW-208`) was verified character-for-character against Appendix A (`0` missing IDs, `0` description mismatches) in [MASTER_ISSUE_RESOLUTION_MATRIX.md](MASTER_ISSUE_RESOLUTION_MATRIX.md):

- **Total Reconciled Entries:** `208` (`MW-001`..`MW-208`) + `20` new findings (`AUD-01`..`AUD-20`)
- **Automated Evidence Coverage:** `105` `MW-*` items carry direct `UNIT_VERIFIED` assertions + `4` `INTEGRATION_VERIFIED` build/backend checks; `174` carry `SOURCE_FIXED` fixes cleanly verified by inspection/compilation.
- **Explicit Platform / External / Deferral Truth:** `15` rows explicitly declare `PLATFORM_LIMITED` (e.g., OEM XOS aggressive background killing, Android 13+ Restricted Settings prompt, OS Settings pin, 3-finger screenshot gestures, dynamic external app View ID drift), `4` remain `INTENTIONALLY_DEFERRED` (`group_study` future preview, multi-child profiles, cloud cross-device sync, `adfree` AdMob omission), `15` remain `EXTERNAL_CONFIGURATION_REQUIRED` (Cloudflare Worker deploy, D1 migrations, Play Console SKU/tester/review, AdMob SSV setup, upload keystore, legal contact publishing), and `189` explicitly carry `OWNER_MANUAL_ACCEPTANCE_PENDING` across all live device, UI, accessibility, DB runtime, and commercial sandbox checks.

---

## 4. Automated Test, Lint & Security Verification Summary

Executed locally on current code (`C:\Users\aamir\FocusUp`):

| Check Command | Observed Result | Scope / Notes |
|---|---|---|
| `:core:test` | **`70/70` PASSED** (`0` fail, `0` skip, `16` suites) | Direct production execution covering all 24 modes, YT Study rules/shorts, notification filter policy, JSON depth/secret/schema bounds, `StrictExitProof` replay/action/boot, `ParentSessionPolicy`, stopwatch plant rules, `15m` timetable |
| `:app:testAdfreeDebugUnitTest` | **`29/29` PASSED** (`0` fail, `0` skip, `4` suites) | Production `UsageTracker`, `Milestone7AppTest` (`872` EN/HI strings + `36` plurals incl. Hindi `0`-count), `AppLogicTest`, `StageEVerificationTest`, plus source-contract assertions (`RecoveryRegressionTest`) |
| `:app:testMonetizedDebugUnitTest` | **`29/29` PASSED** (`0` fail, `0` skip, `4` suites) | Mirrors full app suite cleanly under `monetized` flavor manifest/AdBridge/Worker code |
| `node --test backend\test\*.test.mjs` | **`14/14` PASSED** (`0` fail, `0` skip) | Covers D1 schema `0001..0003`, auth tokens, ECDSA SSV, atomic rate limits, concurrent `/spend` & `/purchase` bursts, `/spend` Play-outage tolerance & `409`, `/delete` 5-key rate-limit purge |
| `python scratch/verify_db_v10_migration.py` | **PASSED (`SQLite 3.50.4`)** | Replicates `v9` schema -> `v10` transaction, rollback atomicity, idempotency, `single_active`, and `EXPLAIN QUERY PLAN` hitting all 7 `createV10Indexes` (`0` `TEMP B-TREE`) |
| `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` | **`0` Errors · `12` Warnings each** | `AndroidGradlePluginVersion` x1, `GradleDependency` x7, `IconLauncherShape` x2 (legacy `mipmap-mdpi`/`hdpi` round fallback PNGs; `minSdk=26` uses adaptive XML icons), `RtlHardcoded` x2 (`FocusAccessibility.kt:1321,1972` intentional physical screen geometry — preserved intentionally) |
| `:app:assembleAdfree*` & `:app:bundleAdfreeRelease` | **`BUILD SUCCESSFUL` on `b914825`** | All 5 binaries built, `zipalign -c -P 16 4` exit `0`, all 4 ELF `.so` `PT_LOAD=0x4000`, `0` Ads/UMP/`AD_ID`/WorkManager in `adfree`; exact sizes & SHA-256 in [VERIFICATION.md](VERIFICATION.md) & [FINAL_ARTIFACT_SHA256.txt](../FINAL_ARTIFACT_SHA256.txt) |
| `:app:assembleMonetizedRelease` | **Verified Fail-Closed (documented gate)** | Aborts cleanly at `:app:checkProductionConfig` when HTTPS `API_URL` / live AdMob IDs are unset |

---

## 5. Honest Remaining Blockers Before Store Submission

1. **Physical Hardware & Visual Acceptance (`OWNER_MANUAL_ACCEPTANCE_PENDING`):** All physical-device activities were stopped cleanly per final handover rules. Owner runs [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md) manually on `Infinix NOTE 50X 5G` (`Android SQLiteOpenHelper` `v9 -> v10`, `310` launch trials, `24` modes, YouTube, `.qa` Caregiver security, `10` plants, `8` sounds, Notification filter, TalkBack, Dark Canopy, Hindi, `200%` font, Reboot, Regain benchmark, and Play demo capture).
2. **External Launch Provisioning (`EXTERNAL_CONFIGURATION_REQUIRED`, `₹0` local compliance preserved):** Google Play Developer account registration & identity checks, RSA upload keystore & Play App Signing, Cloudflare Worker + D1 deployment, Play Console `stillfocus_monthly` SKU, AdMob live App/Rewarded IDs (only if publishing `monetized`), Privacy Policy/Website hosting with real legal contact details, and `12 testers / 14 days` closed testing remain `EXTERNAL_CONFIGURATION_REQUIRED`.
