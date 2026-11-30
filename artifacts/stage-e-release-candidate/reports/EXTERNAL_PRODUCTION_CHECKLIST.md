# External Production & Play Store Readiness Checklist — FocusUp V2.3.0

**Budget Status:** `INR 0` additional spend (`INR 2,500` total startup budget untouched; external Play registration / Cloudflare / legal steps require explicit owner approval and execution).

---

## 1. Google Play Policy & Store Preparation

| Gate | V2.3.0 Readiness Inside Repo | Owner Action Required Externally |
|---|---|---|
| **Target SDK (`36`) & Signing** | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`; `assembleAdfreeRelease` R8 shrink verified (`3,037,218` B unsigned test build) | Generate encrypted offline release upload keystore (`keytool`), enroll in Play App Signing, configure `%USERPROFILE%\.gradle\gradle.properties` |
| **Accessibility API Disclosure** | Prominent in-app disclosure precedes Settings navigation (`BlockScreen`), plain Help/FAQ in `MoreScreen`, zero off-device capture | Record Accessibility disclosure & `Return home` demo video for Play Console App Content |
| **Families & Ad Isolation** | Default `adfree` variant has `0` `AD_ID`/`AdServices`/`MobileAds`/`WorkManager`; `monetized` defaults to `UNKNOWN` age & disables Ads/Billing in Kids/Under-18 context (`StageEVerificationTest` passed across both flavors) | Decide release track (`adfree` child/family track vs `monetized` adult track), complete Play Data Safety & Target Audience forms |
| **Exact Alarms & FGS (`mediaPlayback`)** | `SCHEDULE_EXACT_ALARM` check + `setAndAllowWhileIdle` fallback; `AmbientAudioService` user-started media FGS | Submit standard Play FGS / alarm declarations during release setup |
| **Subscription (`INR 15/month`) & Rewards** | `stillfocus_monthly` + adult `60`-min rewarded flow with rate-limited Worker verification (`10/10` Node tests) | Confirm `INR 15/month` regional minimum tier in Play Console, set up Google Play Service Account & live AdMob IDs |
| **Closed Testing Gate** | Internal debug (`versionCode = 4`, `2.3.0`) verified on `Infinix NOTE 50X 5G` | Run 12-tester / 14-day Play closed test & clear remaining manual checks (`BootReceiver` reboot, TalkBack traversal, launcher widget pin) |

---

## 2. Owner Placeholders to Replace Before Live Release (`FU-EXT-01`)

1. **`backend/wrangler.toml`** (copy from `backend/wrangler.toml.example`): set Cloudflare D1 `database_id`, production `ADMOB_REWARDED_ID`, Worker secret `GOOGLE_SERVICE_ACCOUNT_JSON`, and apply migrations `0001_init.sql`, `0002_hardening.sql`, `0003_duration_contract.sql`.
2. **`website/`**: replace `[OPERATOR_NAME]`, `[SUPPORT_EMAIL]`, `[EFFECTIVE_DATE]` in `privacy.html` & `terms.html`, confirm DPDP wording, and publish `app-ads.txt` if serving ads.
3. **Local Gradle (`%USERPROFILE%\.gradle\gradle.properties`, never commit):** provide production `API_URL`, `ADMOB_APP_ID`, `ADMOB_REWARDED_ID`, `PLAY_PRODUCT_ID`, and release keystore credentials.
