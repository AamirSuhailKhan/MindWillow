# Monetization, Security & Anti-Abuse Report — FocusUp V2.3.0 (`versionCode = 4`)

**Budget & Commercial Gate Status:** `INR 0` additional spend (`INR 2,500` startup budget untouched). Production billing (`INR 15/month` `stillfocus_monthly`), live AdMob rewarded ad SSV, and Cloudflare Worker deployment remain disabled by fail-closed release guards (`FU-EXT-01`, `FU-EXT-02`).

---

## 1. Flavor & Release Security Verification

- **Build Variant Matrix (`app/build.gradle.kts`):**
  - `adfree` (`isDefault = true`, `ADS_ENABLED = false`): Compiles & passes **`18/18`** unit tests (`:app:testAdfreeDebugUnitTest`), **`0`** lint errors, and `assembleAdfreeRelease` R8 shrinking (`3,037,218` bytes unsigned dry-run test artifact).
  - `monetized` (`ADS_ENABLED = true`): Compiles & passes **`18/18`** unit tests (`:app:testMonetizedDebugUnitTest`) and **`0`** lint errors (`app-monetized-debug.apk`: `25,961,618` bytes).
  - Shared application ID (`com.stillfocus.app`) & APK debug signing cert (`CN=Android Debug`, SHA-256 `e0dd...fabc`) verified via `zipalign` (`0`) & `apksigner` (`0`) on `adfreeDebug` `2.3.0`.
- **Fail-Closed Secrets & Config Hygiene:**
  - `android:allowBackup="false"` enforced and asserted by `StageEVerificationTest`.
  - No API secrets, upload keystores, Play service-account JSONs, or real user credentials stored in git.
  - JSON backup export (`v230_device`, `/sdcard/Download/focusup-backup.json` audited & removed) verified `schema = 5`, `appearance_mode = "system"`, and **`SAF_SECRETS_FOUND = False`** (excludes PIN hashes, recovery hashes, Keystore keys, and install tokens).

---

## 2. Parent PIN, Keystore Vault & Recovery Hardening (`SD-12b`, `FU-026b`, `FU-040`)

- **Hardened Caregiver Flow (`KidsAndParentScreen.kt`, `ParentAndSafetyPolicy.kt`):**
  - `ParentAuthController` enforces a monotonic `elapsedRealtime()` 5-minute unlock session across Shield subtab navigation and revokes immediately on manual lock, Kids Mode activation, child transition, PIN change/removal, and process death.
  - Sensitive operations (`CHANGE_PIN`, `REMOVE_PIN`, `DELETE_ALL_DATA`, `RESTORE_PARENT_CONFIG`) enforce fresh PIN re-authentication (`ParentSensitiveAction`).
  - `RecoveryBackupDialog` prevents blind dismissal: `OK` remains disabled until the user enters the exact last 4 characters of the recovery code AND checks the offline confirmation box, with explicit **Copy** and **Strong Biometric** opt-in controls.
  - Rotating the PIN via recovery code cleanly triggers `"PIN Reset · Save New Recovery Code"` (`v230_device/31h_rotated_recovery_dlg_v230.png`) so the newly generated recovery code is never silently lost.
  - `setRecoveryCode()` remains synchronous/suspending (`FU-026b`) before state swap.

---

## 3. Backend / Anti-Abuse Contract (`backend/`, `10/10` Node Tests)

- **Command Verified:** `node --test backend/test/*.test.mjs` -> **`10 / 10` passed (`252.4212ms`, `0` skipped, `0` failed)**.
- **Implemented Controls (`backend/src/index.mjs` + `backend/migrations/0003_duration_contract.sql`):**
  - Duration ceiling aligned across UI, `:core`, Worker, and D1 (`MAX_SESSION_MINUTES = 720`).
  - Rate limiting active (`60/hr` per IP, `30/hr` per install) + `PLAY_LOOKUP_MIN_INTERVAL_MS = 60_000` cooldown and `allowExternalPlayRefresh = false` on `/spend/status`.
  - Idempotent spend/refund accounting protects adult `60`-minute rewarded sessions against double-debit or network loss.
- **Honest External Gates (`FU-EXT-01`, `FU-EXT-02`):** Live Cloudflare Worker/D1 deployment, AdMob SSV signature verification on Play devices, Play Console `INR 15/month` regional floor verification, and release upload keystore generation remain pending owner action outside the offline repo.
