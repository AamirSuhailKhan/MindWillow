# Production setup (do this only after Phase 6 physical-device testing)

## 1. Identity and GitHub
Choose a unique brand and final package name (`com.stillfocus.app` is a provisional package). Changing it after Play publication is not possible. Update `applicationId` in `app/build.gradle.kts` and `PACKAGE_NAME` in `backend/wrangler.toml` consistently. Increment `versionCode` for every release. Never commit signing keys, `service-account.json`, `local.properties`, or `backend/wrangler.toml`.

## 2. Cloudflare Worker + D1
Install Node 22+ LTS locally. From `backend/`:
```powershell
npm install
npm test
npx wrangler login
npx wrangler d1 create stillfocus
```
Copy `wrangler.toml.example` to `wrangler.toml` (git-ignored) and fill your D1 `database_id`, `PACKAGE_NAME`, `PRODUCT_ID`, and production `ADMOB_REWARDED_ID`. Apply **all three** migrations (`0001_init.sql`, `0002_hardening.sql`, and `0003_duration_contract.sql`):
```powershell
npx wrangler d1 migrations apply stillfocus --local
npx wrangler dev
npx wrangler d1 migrations apply stillfocus --remote
npx wrangler deploy
```
Confirm `https://YOUR_WORKER_HOST/health` returns `{"ok":true}`. Configure Cloudflare WAF / rate-limiting rules as an additional edge layer above the Worker's built-in D1 `rate_limits` checks. Test deployed Worker runtime directly (Node local SQLite tests alone do not verify Cloudflare edge execution).

## 3. Google Play Developer & Billing
- Registration USD 25 one-time + local conversion/tax fees. Complete developer identity & device verification.
- Upload an internal-test signed AAB, set supported countries, and create auto-renewing subscription `stillfocus_monthly` (`P1M` monthly base plan). Confirm INR 15 pricing eligibility in Play Console for India (or update store/website copy to match the minimum supported tier if Play requires a higher floor).
- Enable Google Play Android Developer API in Google Cloud, create a service account with minimal Play Console purchase-verification permissions, download its JSON privately, and store it ONLY in Cloudflare Worker secrets:
  ```powershell
  npx wrangler secret put GOOGLE_SERVICE_ACCOUNT_JSON
  ```
- Test with Play License Testers: active subscription, pending payment, grace period, cancellation, renewal, expiry, refund revocation, and cross-reinstall `Restore / refresh purchases`.

## 4. AdMob & UMP
- Create rewarded ad unit in AdMob with reward amount `60` and reward item `focus_minutes`.
- Configure SSV callback URL: `https://YOUR_WORKER_HOST/ssv`.
- Configure Privacy & Messaging (UMP) consent forms and complete app readiness review.
- Test first with official AdMob test device IDs before enabling live ads; never click live ads on your own device/account.

## 5. Release Build & Signing
Add non-secret release properties to `%USERPROFILE%\.gradle\gradle.properties` (never inside repo):
```properties
API_URL=https://YOUR_WORKER_HOST
ADMOB_APP_ID=ca-app-pub-YOUR_PUBLISHER~YOUR_APP
ADMOB_REWARDED_ID=ca-app-pub-YOUR_PUBLISHER/YOUR_UNIT
PLAY_PRODUCT_ID=stillfocus_monthly
```
`preMonetizedReleaseBuild` (`checkProductionConfig`) blocks public monetized release builds until HTTPS `API_URL` and non-sample AdMob IDs are set. Choose `adfreeRelease` (zero advertising/UMP SDKs) or `monetizedRelease` (adult-gated AdMob + Play Billing) via Android Studio (**Build > Generate Signed Bundle / APK > Android App Bundle**), enable Play App Signing, back up your upload keystore offline, and run `.\gradlew.bat :app:lintAdfreeDebug :app:lintMonetizedDebug`.

## 6. Website, Policy & Closed Testing
Update `[OPERATOR_NAME]`, `[SUPPORT_EMAIL]`, and `[EFFECTIVE_DATE]` in `website/` and host static files on Cloudflare Pages or GitHub Pages (free tier). Add `app-ads.txt` if required by AdMob. Complete Play Console Accessibility declaration video (showing explicit disclosure and user control; never represent FocusUp as a disability tool), Data Safety, and closed testing (12 testers for 14 days if required on personal accounts).
