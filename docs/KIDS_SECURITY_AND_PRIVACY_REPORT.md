# Kids Safety, Security Hardening & Privacy Architecture Report — **MindWillow**

> **Privacy Mandate:** Offline-first architecture storing zero accessibility content, zero browsing history, zero screen captures, zero keystrokes, and zero child behavioral profiles off-device. Child/unknown-age paths contain zero advertisements and zero billing initialization.

---

## 1. Cryptographic Vault & Caregiver Access Security ([SecureVault.kt](../app/src/main/java/com/stillfocus/app/SecureVault.kt), [SecurityPolicies.kt](../core/src/main/kotlin/com/stillfocus/core/SecurityPolicies.kt))

| Security Surface | Hardened Implementation | Verification Scope |
|---|---|---|
| **Credential Storage** | SharedPreferences `"stillfocus_vault"` encrypted via Android Keystore **`AES/GCM/NoPadding` (256-bit)**; `android:allowBackup="false"`, excluded across `<data-extraction-rules>` & `<full-backup-content>`. | `RecoveryRegressionTest`, `StageEVerificationTest` |
| **Fail-Closed Keystore Guarantees** | `isHealthy()` requires both valid alias AND `healthState == VaultHealthState.HEALTHY`. `getOrCreateToken()` returns `""` instead of degrading to plaintext if encrypted write fails. `KeystoreMutationGuard.canDeleteAndRegenerateAlias` stops single-key failure from wiping other intact secrets. | `RecoveryRegressionTest`, `V30ChallengeRegressionTest` |
| **Atomic Caregiver PIN Setup & Recovery** | 4–8 digit PINs salted via 16-byte `SecureRandom` + **`PBKDF2WithHmacSHA256` (`65,536` iterations)** off main thread (`Dispatchers.Default`/`IO` with `clearPassword()`). `setParentPin()` encrypts PIN + recovery hashes atomically and commits via single `vaultPrefs.edit().commit()`. `resetPinWithRecovery()` returns `VaultError` cleanly on Keystore failure. | `RecoveryRegressionTest`, `ParentAndSafetyPolicy` |
| **Clock-Rollback Proof PIN Lockout** | `PinLockoutPolicy` escalates cool-downs (`5->30s`, `7->2m`, `9->10m`), uses `BOOT_COUNT` + `elapsedRealtime()` monotonic ticks, and caps backwards wall-clock deltas so setting the system clock back cannot create an infinite lockout. | `V30ChallengeRegressionTest` |
| **Biometrics & Process-Local Reauth** | `KidsAndParentScreen` strictly enforces `BiometricManager.Authenticators.BIOMETRIC_STRONG` (`Class 3`), checks lockout status on IO before prompting, and uses process-local `ParentAuthController` (`5m` monotonic session + `ParentSensitiveAction` fresh PIN gate on PIN changes, removal, data wipe, and restore). | `RecoveryRegressionTest`, `ParentAndSafetyPolicy` |
| **Action/Boot/Nonce `StrictExitProof`** | Portrait & landscape strict exit paths unified cleanly in `FocusScreen`; `StrictExitProof` binds `sessionId`, `expectedAction`, `bootCount`, consumed one-time `nonce`, and `10s` monotonic `elapsedRealtime()` delay across Modes, Focus, Widget, and Quick Tile. | `RecoveryRegressionTest`, `SessionTransitionPolicy` |

---

## 2. Comprehensive Kids Mode & Family Boundary Hardening

- **Schedule & Tile/Backup Lock Enforcement (`Store`, `FocusQuickTileService`, `MainActivity`, `MoreScreen`):**
  - Active Kids Mode, active School Schedule (`schoolSchedule`), or active Bedtime Schedule (`bedtimeSchedule`) lock rule/library edits (`StudyLibrarySection`), Quick Tile instant stops/toggles, Kids activity transitions (`kidsLocked`), timetable launches, backup import, and PIN-less data deletion cleanly until caregiver unlock.
- **No Fake Kids Learning Modules (`KidsInteractiveActivityPanel`):**
  - Replaced placeholder static clocks with four genuine offline interactive modules: **Calm Breathing** (animated breath halo + inhale/hold/exhale cues + cycle counter), **Number Practice** (offline arithmetic quiz with score & streak), **Quiet Reading** (4-page bilingual nature reflection reader), and **Creative Sketch Pad** (touch Canvas drawing with 4 palette swatches, undo stack, and clear action).
  - *Honest Boundary Preserved:* Does not pretend to inspect internals of external **YouTube Kids** or impersonate system **Google Family Link**; guides parents through the verified 3-step official checklist (`Approved Content Only` + `Search Off`) and closes both `+15m` temporary pass routes on `YOUTUBE_KIDS_PKG`. Also preserves `rememberSaveable` across rotation on unlock dialogs and disables Kids app buttons once daily per-app cap expires.

---

## 3. Child Privacy, DPDP India Awareness & Advertising Isolation ([AdSafetyPolicy](../core/src/main/kotlin/com/stillfocus/core/ParentAndSafetyPolicy.kt))

- **Default `adfree` Flavor:** `ADS_ENABLED = false`; compiles cleanly via `NoOpRewardedAdController` (`0` Google Mobile Ads / UMP / `AD_ID` / `AdServices` / `WorkManager` manifest or DEX entries). *Note:* `com.android.billingclient:billing:8.3.0` brings zero runtime ads (`Monetization` lazy-initializes BillingClient ONLY when adult 18+ eligible).
- **`monetized` Flavor Mixed-Age Isolation (`AdBridgeFactory`):**
  - Neutral `UserAgeContext` starts at `UNKNOWN`; any non-adult (`UNKNOWN` / `UNDER_18`) or `kidsModeActive == true` profile disables ad initialization, UMP forms, and purchase buttons, immediately calling `enforceChildSafetyReset` (`TFCD`, `TFUA`, `MAX_AD_CONTENT_RATING_G`, consent reset, and `client.endConnection()`).
- **Legal Honesty Boundary (DPDP Act, 2023):** Explicitly discloses in Parent Area and `website/privacy.html` that an on-device local caregiver PIN controls MindWillow app settings only and does not constitute verifiable statutory parental consent under DPDP Section 9.

---

## 4. Network & Backend Validation Security

- `android:usesCleartextTraffic="false"` in `AndroidManifest.xml`, `Monetization.kt` enforces `https://` + `instanceFollowRedirects = false` + `Authorization: Bearer <64-hex>` with SHA-256 install token hashing on server.
- Cloudflare Worker enforces atomic D1 SQLite rate limits (`rate_limits` table across `/claim`, `/spend`, `/spend/status`, `/refund`, `/purchase`, `/delete`, and `/ssv`), strict 12,000-byte UTF-8 JSON body checks returning `413` on oversized bodies and `400` on malformed JSON, and ECDSA verification on AdMob SSV callbacks.
