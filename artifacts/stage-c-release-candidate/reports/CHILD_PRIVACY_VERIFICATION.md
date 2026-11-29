# Child Privacy & Safety Verification Report — FocusUp V2.2 Release Candidate

**Status:** Core & Flavor Isolation **UNIT VERIFIED** | Hardware runtime re-check pending (`FU-UNV-01`) | Play Families Console review external (`FU-EXT-02`)

---

## 1. Build Flavor Isolation (`FU-003a`, `FU-003b`)

- **`adfree` Flavor (Default Distribution Variant, `isDefault = true`):**
  - `ADS_ENABLED = false`.
  - Excludes `com.google.android.gms:play-services-ads` and `com.google.android.ump:user-messaging-platform` at Gradle dependency level (`monetizedImplementation(...)` only).
  - Merged manifest audit (`processAdfreeDebugManifest` & `processAdfreeReleaseManifest`) confirmed **`0` occurrences** of `com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_*`, `MobileAdsInitProvider`, `AdActivity`, `AdService`, `WorkManagerInitializer`, or `APPLICATION_ID` metadata.
- **`monetized` Flavor (`ADS_ENABLED = true`):**
  - Default `UserAgeContext` is **`UNKNOWN`** (strictly child-safe isolated until adult `18+` action).
  - `BillingClient` constructed **lazily on demand** (`getOrCreateBillingClient()`) strictly for adult non-child profiles (`childSafeIsolated == false`).
  - Transitioning to Kids Mode or `UNDER_18` / `UNKNOWN` triggers `MainActivity` -> `money.onContextSafetyChanged(...)` -> `AdController.enforceChildSafetyReset(...)`: clears consent/ad state, destroys loaded `RewardedAd`, ends `BillingClient` connection, resets credits/subscription UI caches, and locks `ParentAuthController`.

---

## 2. Caregiver Controls, Secrets & Kids Mode Invariants (`FU-011`, `FU-040`)

- **Kids Mode Precedence (`ModeEngine.kt`):** Kids Mode, School-Time schedule, and Bedtime schedule take highest precedence above adult focus modes and emergency bypasses (`enforceWithoutEmergency = true`).
- **Parent Auth Session (`ParentAuthController.kt` + `ParentSessionPolicy`):**
  - Unlocks cleanly for a bounded 5-minute `elapsedRealtime` session across Shield tabs (`FU-040`).
  - Automatically revokes on: timeout (`>= 5m`), entering Kids Mode, switching away from adult context, PIN change/removal, and process death (non-persisted memory window).
  - Requires fresh explicit PIN re-authentication before **sensitive actions** (`CHANGE_PIN`, `REMOVE_PIN`, `DELETE_ALL_DATA`, `RESTORE_PARENT_CONFIG`).
- **Keystore Vault (`SecureVault.kt`):** PBKDF2-HMAC-SHA256 salted PIN hashes + 64-hex random installation token + `KEY_ENC_PENDING_DELETE` queue encrypted with AES-256-GCM inside Android Keystore (`allowBackup = false`); never falls back to plaintext if Keystore is corrupted (`PinVerifyResult.VaultError`).
- **Honest Non-Device-Owner Boundaries:** Disclosed transparently in `ParentArea` UI, `website/privacy.html`, and `website/terms.html` — Android Settings and Emergency Dialer stay accessible, and a local caregiver PIN does not constitute verifiable statutory parental consent under DPDP rules.
