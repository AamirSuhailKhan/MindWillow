# External Production & Play Store Readiness Checklist — FocusUp V2.2

**Budget Status:** `INR 0` additional spend (`INR 2,500` startup budget untouched; Play Developer `$25` USD registration requires explicit owner execution & local FX check).

---

## 1. Official Android & Google Play Policy Preparation (Verified Offline)

| Requirement Area | V2.2 Implementation & Compliance State | Owner Action Still Required |
|---|---|---|
| **Target SDK (`targetSdk = 36`)** | Configured `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` in `app/build.gradle.kts` | None locally |
| **Accessibility API Declaration** | Prominent in-app disclosure (`BlockScreen.kt`) preceding Accessibility Settings + plain-language Help/FAQ (`MoreScreen.kt`); never claims disability aid | Record Play Console Accessibility disclosure + boundary-demo video before submission |
| **Families Policy & Ad-Free Child Core** | `adfree` flavor excludes all Ads/UMP/`AD_ID`/WorkManager SDKs; `monetized` enforces `UNKNOWN` age default, adult `18+` UMP consent, & immediate `onContextSafetyChanged` teardown | Declare target audience (`18+` vs mixed-age/Families review), fill Data Safety form honestly per flavor |
| **Foreground Service Declarations** | `AmbientAudioService` declares `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` with user-initiated playback notification & `AudioFocusRequest` | Include `mediaPlayback` justification screenshot/note in Play Console App Content |
| **Exact Alarm Access (`SCHEDULE_EXACT_ALARM`)** | Manifest declared; runtime `canScheduleExactAlarms()` checked with Settings shortcut & non-failing `setAndAllowWhileIdle` fallback (`FocusScheduler.kt`) | Verify Play Console policy alignment for timer/productivity exact alarms |
| **Package Visibility (`<queries>`)** | Minimal scoped `<queries>` in `AndroidManifest.xml` (`LAUNCHER`, `HOME`, `DIAL`, Settings actions, `youtube`, `youtube.kids`, `familylink`) | Ensure Play Store listing declares installed-app query rationale cleanly (blocking selector) |
| **Account & Data Deletion** | `MoreScreen` -> *"Delete local and remote data"* wipes SQLite + Keystore offline immediately and queues encrypted remote deletion retry (`KEY_ENC_PENDING_DELETE`), plus web privacy instructions & Play subscription link | Host live `website/privacy.html` & `website/terms.html` deletion URL once domain/Pages live |
| **Subscription & Rewards Terms** | Proposed `stillfocus_monthly` at `INR 15/month` displayed cleanly from Play `ProductDetails`; adult `18+` optional rewarded ad grants `60` planned advanced minutes with idempotent recovery/refund | Validate `INR 15/month` minimum price tier support in Google Play Console India pricing rules |
| **App Signing & Closed Test** | `adfreeRelease` & `monetizedRelease` configured with R8 minification (`proguard-rules.pro`) and `checkProductionConfig` fail-closed guard | Create offline upload keystore, enroll in Play App Signing, run 12-tester / 14-day closed test if required |

---

## 2. Owner-Provided Placeholders Checklist

- `backend/wrangler.toml` (copied from `wrangler.toml.example`): `database_id`, production `ADMOB_REWARDED_ID`, Worker secret `GOOGLE_SERVICE_ACCOUNT_JSON`, and `0001`+`0002`+`0003` D1 migrations.
- `website/privacy.html` & `website/terms.html`: replace `[OPERATOR_NAME]`, `[SUPPORT_EMAIL]`, `[EFFECTIVE_DATE]`, confirm DPDP wording with counsel, and set `website/app-ads.txt` publisher ID if serving ads.
- `%USERPROFILE%\.gradle\gradle.properties` (never committed): live HTTPS `API_URL`, `ADMOB_APP_ID`, `ADMOB_REWARDED_ID`, `PLAY_PRODUCT_ID`.
