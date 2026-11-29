# Monetization & Backend Security Report — FocusUp V2.2 Release Candidate

**Budget Constraint Check:** `INR 0 / 2,500` additional spend (`$0` spent; no paid APIs introduced).
**Production Guards Active:** No live AdMob ads, live Play Billing transactions, or live Cloudflare Worker deployment executed during Stage C.

---

## 1. Backend Contract & Hardening (`backend/`)

- **Migration `0003_duration_contract.sql` (`FU-018`):**
  - Safely rebuilds `spends` and `refunds` tables from legacy `CHECK(minutes BETWEEN 1 AND 180)` to **`CHECK(minutes BETWEEN 1 AND 720)`**, matching Android UI timers (`5..720m`).
  - Preserves all existing account balances, claims, spends, and refunds during table swap and recreates `spend_debit` / `refund_credit` triggers cleanly **after** `INSERT ... SELECT` copy (preventing double-debit/double-credit corruption).
- **`/spend/status` & `/state` Hardening (`backend/src/index.mjs`, `FU-024a`):**
  - Added per-IP (`60/hr`) and per-install (`30/hr`) D1 `checkRateLimit` guards to `POST /spend/status`.
  - Passed `allowExternalPlayRefresh = false` on `/spend/status` so status polling never amplifies outbound Google Play Developer API quota calls (`0` upstream Play lookups per call).
  - Added `PLAY_LOOKUP_MIN_INTERVAL_MS = 60_000` cooldown on `/state` Play subscription re-verification.
- **Verification:** `node --test backend/test/*.test.mjs` -> **`10 / 10 PASSED`** (`db.test.mjs` + `routes.test.mjs`).

---

## 2. Client Monetization & Offline Erasure (`Monetization.kt`, `FU-011`, `FU-026b`)

- **Offline Account Deletion Decoupled (`FU-011`):**
  - `Monetization.deleteAllData()` clears local SQLite + Keystore vault immediately offline, creates a fresh unlinked install identity, and stores the previous remote deletion bearer encrypted in `KEY_ENC_PENDING_DELETE` (`SecureVault`) for automatic/manual online retry when connectivity resumes.
- **Synchronous Recovery Code Import (`FU-026b`):**
  - `suspend fun setRecoveryCode()` validates 64-hex recovery input and completes `vault.replaceToken()` cleanly on `Dispatchers.IO` before returning `RecoveryCodeResult` and allowing Activity restart.
- **Pricing & Reward Contract Preserved:**
  - Proposed Play product `stillfocus_monthly` at `INR 15/month` (displayed price read from Play `ProductDetails` once Play Console validation succeeds).
  - Optional adult `18+` rewarded ad grants `60` planned advanced focus minutes via Worker ECDSA SSV verification (`monetized` flavor only).
  - `preMonetizedReleaseBuild` task `checkProductionConfig` fails closed unless real HTTPS `API_URL` and non-sample AdMob IDs exist in user Gradle properties.
