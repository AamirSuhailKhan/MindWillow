# Monetization, Entitlements & Cloudflare Backend Report — **MindWillow**

> **Cost & Deployment Boundary:** **`₹0` additional money spent** (`INR 2,500` startup budget strictly respected). Zero production billing, zero live AdMob SSV callbacks, and zero remote Cloudflare deployments executed during development. Release `monetized` builds remain fail-closed (`EXTERNAL_CONFIGURATION_REQUIRED`).

---

## 1. Two-Flavor Architecture & Entitlement Model

- **`adfree` (`isDefault = true`, `ADS_ENABLED = false`):**
  - Strictly offline-capable core with zero AdMob, UMP consent, `AD_ID`, `AdServices`, or `WorkManager` components (`NoOpRewardedAdController`).
  - Settings screen (`MoreScreen.kt`) automatically hides non-functional subscribe/ad triggers when offline without `API_URL` / `ADS_ENABLED`.
- **`monetized` (`ADS_ENABLED = true`, adult `18+` hybrid tier):**
  - Optional Google Play Billing monthly subscription SKU (`PLAY_PRODUCT_ID = "stillfocus_monthly"`) plus optional UMP-gated rewarded video focus boosts (`60` minutes).
  - Centralized `evaluateCapabilities` in [ModeEngine.kt](../core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt) enforces 5 states cleanly: `CHILD_SAFE_ISOLATED`, `FREE_BASIC`, `REWARD_CREDITS_ACTIVE`, `SUBSCRIPTION_ACTIVE`, and `EXPIRED`.
  - Localized Plus offer string updated to honest `"Optional monthly plan · Google Play price: %1$s"` without promising unverified `₹15` regional floors prior to Play Console setup.

---

## 2. Client Recovery, Billing Lifecycle & Crash-Safe Spend Accounting ([Monetization.kt](../app/src/main/java/com/stillfocus/app/Monetization.kt))

1. **Adult Context Re-Entry Connect Fix (`aba17d6`):** Switching from `UNKNOWN`/`UNDER_18` into `ADULT_18_PLUS` inside `onContextSafetyChanged` now invokes BOTH `refresh()` and `connect(silentRestore = true)` so BillingClient connects and resolves regional `ProductDetails` price immediately without leaving stale `"Billing unavailable"` labels.
2. **Crash-Safe Spend State Machine (`pending_spends` + Metadata Preservation):**
   - Before calling `/spend`, `authorizeAndStart` persists a `PendingSpend` SQLite row (`STATE_PENDING_DEBIT`) alongside `stopwatchMode` and `intention` metadata keyed by `requestId` (`pending_spend_meta_<requestId>` in `SharedPreferences`, avoiding any schema bump to `stillfocus.db v9`).
   - If `/spend` times out or throws `IOException` after a server debit, `recoverPendingSpends(autoStartRequestId = requestId)` checks `/spend/status`, transitions confirmed debits to `STATE_DEBITED`, auto-starts the session preserving exact `stopwatchMode` and `intention`, cleans up metadata, and returns **`true`** cleanly to UI callers.
   - Manual `resumeRecoveredSession()` likewise propagates `stopwatchMode` and `intention` cleanly through `tryStartStandaloneTimerLocked`, and failed local starts automatically invoke `/refund` idempotently.
3. **Offline First Data Deletion (`deleteAllData`):** Immediately clears local SQLite + Keystore offline and stores only an encrypted retry token (`KEY_ENC_PENDING_DELETE`) if remote `/delete` is unreachable.

---

## 3. Cloudflare Worker & D1 Backend Hardening ([backend/src/index.mjs](../backend/src/index.mjs), `12/12` Node Tests PASS)

Verified locally against SQLite + Web Crypto `node:test` (`node --test backend\test\*.test.mjs` -> **`12 / 12` PASSED**):

| Control | Implementation & Verification |
|---|---|
| **Payload Size & JSON Validation (`88bbd5f`)** | `body(req)` enforces declared `content-length <= 12,000` and UTF-8 encoded byte length `<= 12,000` returning HTTP **`413`** (`Payload too large`), and rejects invalid JSON, primitives, or arrays returning HTTP **`400`** (`Invalid JSON body`) cleanly via typed `HttpError` handling (never leaks `503` on client malformed JSON). |
| **SSV IP Rate-Limiting (`88bbd5f`)** | Added `checkRateLimit(env, ipKey(req, 'ssv'), 60, HOUR, reqNow)` BEFORE query parsing and AdMob verifier-key fetching (`429` on burst). |
| **Atomic Concurrency & Bounds** | Single atomic SQL `INSERT INTO rate_limits ... ON CONFLICT DO UPDATE ... RETURNING count`; single conditional SQL `INSERT INTO spends ... WHERE (SELECT credits ...) >= ?`; D1 `CHECK(minutes BETWEEN 1 AND 720)` + triggers via `0003_duration_contract.sql`. |
| **Bounded External Play Lookups** | `/spend/status` (`30/hr` per-install, `60/hr` per-IP) uses local cached DB state exclusively (`allowExternalPlayRefresh = false`); `/state` respects `PLAY_LOOKUP_MIN_INTERVAL_MS = 60_000` cooldown and `VERIFY_CACHE_MS = 5m`. |
| **Idempotent Restore Rebind Cap** | Ownership transfers on reinstall (`restore = true`) require explicit flag and enforce `MAX_REBINDS_PER_WINDOW = 3` per 30 days (`429` above cap). |

---

## 4. Fail-Closed Release Production Gate (`app/build.gradle.kts`)

- `checkProductionConfig` hooks `preMonetizedReleaseBuild` and blocks public `monetizedRelease` compilation unless valid HTTPS `API_URL`, live `ADMOB_APP_ID`, and live `ADMOB_REWARDED_ID` are set in local `%USERPROFILE%\.gradle\gradle.properties`.
- **Unit Economics Note (Projected Estimate — Pre-Launch):** Keeping core modes, planner, blocking, garden, and Kids 100% local in SQLite eliminates server traffic from offline users cleanly inside Cloudflare Workers/D1 free tiers until scale requires paid plans.
