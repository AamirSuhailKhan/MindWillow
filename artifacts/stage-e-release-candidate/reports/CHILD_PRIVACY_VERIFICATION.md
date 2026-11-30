# Child Privacy & Safety Verification Report — FocusUp V2.3.0 (`versionCode = 4`)

**Verification Mandate:** Maintain an ad-free, non-tracking, offline-capable core for children and families under Google Play Families rules and India DPDP awareness, while gating adult monetization cleanly behind explicit `18+` age declaration and consent.

---

## 1. Flavor-Level SDK & Manifest Isolation (`adfree` Default vs `monetized`)

Verified directly against compiled merged manifests and DEX inspection on `V2.3.0`:

| Manifest / Bytecode Signal | `adfreeDebug` & `adfreeRelease` (Default Build) | `monetizedDebug` (Adult Hybrid Variant) |
|---|---|---|
| Package ID | `com.stillfocus.app` | `com.stillfocus.app` |
| `com.google.android.gms.permission.AD_ID` | **`0`** occurrences | **`2`** |
| `ACCESS_ADSERVICES_*` permissions | **`0`** occurrences | **`3`** |
| `MobileAds` / `AdActivity` / `AdService` | **`0`** / **`0`** / **`0`** | **`1`** / **`2`** / **`1`** |
| `WorkManager` (`androidx.work`) | **`0`** (`gms_ads=False`, `ump=False`) | **`14`** DEX refs (`1` manifest) (`gms_ads=True`, `ump=True`) |
| `android:allowBackup` (`AndroidManifest.xml`) | `false` (`StageEVerificationTest` asserted) | `false` |
| Billing-transitive `DataTransport` note | **Transparent Disclosure:** `4` dormant manifest entries originate solely from transitive `play-billing:8.3.0` (`adfree` never initializes billing/ads SDKs or uploads telemetry; documented honestly in `REMAINING_LIMITATIONS.md`). | Present alongside `Billing` + `AdMob` + `UMP` |

---

## 2. Runtime Mixed-Age & Caregiver Safety Guards (`StageEVerificationTest`, `ModeAndSafetyTest`, Live Infinix)

- **Fail-Safe Defaults (`AdSafetyPolicy` in `ParentAndSafetyPolicy.kt`):**
  - `UserAgeContext.UNKNOWN` and `UserAgeContext.UNDER_18` return `canInitializeAdsSdk(...) == false` and `canInitializeBilling(...) == false` in both flavors (`StageEVerificationTest` passed across both `adfree` and `monetized` flavor unit runs).
  - Active `kidsModeActive == true` disables Ads & Billing regardless of declared adult age, and `AdSafetyPolicy.shouldResetAdsSession(wasAdultEligible = true, nowAdultEligible = false)` triggers immediate UMP/Ad teardown + `TFCD/TFUA` reset upon adult-to-child transition.
- **On-Device Content & Permission Boundaries:**
  - **YouTube Study Mode (`FU-014` / `SD-01`):** Empty allowlist fails closed (`0` rules blocked `@khanacademy` and Shorts on device); matched channels/watch pages operate locally without uploading accessibility trees or DOM text off-device.
  - **Browser Study Mode (`SD-02`):** Bounded Chrome/Brave multi-window observation inspects visible address-bar hostnames and page titles in-memory only; incognito/private browsing contents are never logged or transmitted, and unknown sites outside the allowlist fail closed cleanly.
  - **Kids Override & Caregiver Lock (`ModeAndSafetyTest`, Live `v230_device/24d..31h`):**
    - Unit test proves `Kids Mode` overrides adult focus sessions and adult emergency bypass (`KIDS_YOUTUBE_REDIRECT` -> `YouTube Kids`).
    - Live Infinix test verified `SD-12b` caregiver recovery UX: empty/invalid confirmation keeps `OK` disabled, last-4 mismatch (`XXXX`) shows `"Enter the exact last 4 characters above"`, mandatory offline backup acknowledgment + Strong Biometric opt-in toggle work cleanly, recovery code flow resets PIN and shows a distinct `"PIN Reset · Save New Recovery Code"` dialog without discarding the newly rotated recovery code.
    - **Keystore Vault Post-Test Audit:** Confirmed `VAULT_KEY_NAMES_ONLY = ['enc_token_v1', 'parent_pin_fails', 'parent_pin_lock_until']` — zero stale test PIN hash or recovery hash retained on device.
  - **Offline Data Wipe (`FU-011`):** `Monetization.deleteAllData()` wipes local SQLite + Keystore offline first, leaving only encrypted `KEY_ENC_PENDING_DELETE` retry bearer if remote `/delete` fails offline.
- **Accessibility Data Commitment:** FocusUp never transmits screen text, YouTube/browser titles, package names, or Accessibility node trees to any backend or third party.
