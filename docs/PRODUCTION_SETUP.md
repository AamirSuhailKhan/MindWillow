# Production setup (do this only after debug testing)

## 1. Identity and GitHub
Choose a unique brand and final package name (`com.stillfocus.app` is a provisional package). Changing it after publication is not possible. Update `applicationId`, package/namespace if needed, and backend PACKAGE_NAME consistently. Set versionCode for every release. Create a private GitHub repo, then from root run:
```
git init
git add .
git commit -m "Initial StillFocus source"
git branch -M main
git remote add origin YOUR_REPOSITORY_URL
git push -u origin main
```
The included GitHub workflow will run an Android build and lint and upload a debug APK when it succeeds. Check Actions results; the workflow is supplied, not executed here. No signing keys or secrets in GitHub. GitHub free private Actions quotas apply.

## 2. Cloudflare Worker + D1
Install Node 22 LTS locally. From `backend/`:
```
npm install
npm test
npx wrangler login
npx wrangler d1 create stillfocus
```
Copy `wrangler.toml.example` to `wrangler.toml` and replace D1 database ID and production `ADMOB_REWARDED_ID`. Replace PACKAGE_NAME and PRODUCT_ID if chosen differently. Use an actual account; no secret is supplied. Then:
```
npx wrangler d1 migrations apply stillfocus --local
npx wrangler dev
npx wrangler d1 migrations apply stillfocus --remote
npx wrangler deploy
```
Confirm the deployed HTTPS `/health` returns `{"ok":true}`. Set request quotas and WAF/rate-limit rules to protect `/claim`, `/purchase` and `/state`; the app is unauthenticated until a private random access code identifies an installation. Attackers can create new identities, so the per-install claim rate limit alone is not enough. Add alerts and review D1 consumption. Do not collect request bodies/tokens in logs. Use Cloudflare free-tier limits and check billing before enabling paid upgrades. Keep D1 backups/export practices. The Worker uses Node compatibility crypto; test on deployed Workers (Node tests alone do not establish Worker runtime compatibility).

## 3. Google Play developer & billing
- Registration USD 25 one-time + conversion fees/taxes. Use your own identity and payment method. Meet developer identity verification and physical device verification if required. Configure the merchant profile, bank/tax details and app in Play Console.
- Upload a signed AAB to internal or closed testing, set supported countries, create the auto-renewing subscription product `stillfocus_monthly` with one base plan billing monthly (`P1M`), no offers initially. Check whether INR 15 is accepted in India; if not, choose nearest supported price and update store/marketing copy. App reads actual Play localized price.
- Enable the Google Play Android Developer API in a Google Cloud project, create a service account and grant it the minimum Play Console permission necessary for the app and purchase/order operations. Create its JSON credentials securely. Never commit the JSON or put it into Android code. Set it as a Worker secret using `npx wrangler secret put GOOGLE_SERVICE_ACCOUNT_JSON` (paste the JSON privately). Verify current Google permissions and endpoint access. Test service-account OAuth, subscriptionsv2 lookup and acknowledgement in Play license testing.
- Add license testers, use a test account enrolled in the test track, test purchases, pending payments, cancellation, renewal, hold/grace, refunds, restore and expiry. `More > Backup or restore access code` lets the user keep the private random code in a password manager, then restore the original identity on reinstall/device change. It is a bearer secret; no email recovery is implemented. Clearly disclose this limitation; add support escalation before selling publicly.
- The API re-queries Google on access checks; no real-time developer notification/Pub/Sub listener is supplied. Test revoked access; optionally implement RTDN before scale. Never grant entitlement based only on client callback.

## 4. AdMob
Create app/ad unit in AdMob, configure rewarded format with reward amount `60` and reward item `focus_minutes`. Configure server-side verification callback `https://YOUR_WORKER_HOST/ssv`, and fill production ad unit in the Worker. Confirm actual `ad_unit`, custom data, signature and key ID handling using Google's tools. Do not enable production units until consent and age-targeting policy are reviewed. Configure Privacy & Messaging consent messages (UMP). Complete app readiness review, app-ads.txt if applicable (host developer website and add it to listing), payment profile and any required verification. The app uses official test units in debug, local test credits only when no API URL. Live SSV callback grants credits; client reward callback alone does not.

## 5. Configure Android
Place non-secret build settings in your local user-level `%USERPROFILE%\.gradle\gradle.properties` (Linux `~/.gradle/gradle.properties`):
```
API_URL=https://YOUR_WORKER_HOST
ADMOB_APP_ID=ca-app-pub-YOUR_PUBLISHER~YOUR_APP
ADMOB_REWARDED_ID=ca-app-pub-YOUR_PUBLISHER/YOUR_UNIT
PLAY_PRODUCT_ID=stillfocus_monthly
```
The release build guard rejects blank HTTPS API URL and Google sample IDs. This is a configuration check, not a security/policy certification. Don't set a live AdMob unit on a development device build; use debug test mode. With backend in debug, test ads may not yield real SSV; verify via official tools and separate test configuration. Build signed AAB in Android Studio: Build > Generate Signed Bundle/APK > Android App Bundle. Create upload key, store securely, back up, enable Play App Signing. Never send private keys to AI or commit them. Run `:app:lintRelease`, inspect SDK data-safety declarations, and use internal testing.

## 6. Website and policy
Host `website/` on GitHub Pages or Cloudflare Pages (static only). Replace provisional brand, operator name, contact email, website URL, privacy effective date and actual Play listing link. The provided privacy/terms are drafts only, not legal advice. Verify third-party SDK behavior, consent, retention and deletion policy. Add actual contact and cancellation/refund support before launch. Make a video of the accessibility disclosure and blocking flow as requested in Play Console. Do not represent this app as an accessibility tool for disabilities. Do not block uninstall/settings, emergency/phone functions, or user control. Declare usage and advertising data correctly in Data Safety. Initial plan is adult-oriented; do not claim child-directed compatibility until policies are satisfied.

## 7. Closed testing and publication
New personal Play accounts may need 12 opted-in testers continuously for at least 14 days before applying for production access. Verify current requirements in your account. Follow all items in TEST_PLAN, fix defects, capture authentic screenshots and publish only when Google approves. Do not say launch-ready until the actual release candidate has passed each gate. No payment or live infrastructure was created here.
