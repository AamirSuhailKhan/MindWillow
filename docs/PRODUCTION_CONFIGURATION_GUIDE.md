# Production Configuration Guide — **MindWillow** (`com.stillfocus.app`)

> **Execution Status:** `EXTERNAL_CONFIGURATION_REQUIRED` (`₹0` spent during engineering). Execute these steps **ONLY after** completing [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md) on physical hardware and obtaining owner legal/brand clearance.
> **Package & SKU Guardrails:** Keep `applicationId = "com.stillfocus.app"` and `PRODUCT_ID = "stillfocus_monthly"`. Never commit `backend/wrangler.toml`, `*service-account*.json`, `*.jks`, `*.keystore`, `local.properties`, or `%USERPROFILE%\.gradle\gradle.properties`.

---

## 1. Local Gradle Properties (Never Commit Inside Repository)

Edit `%USERPROFILE%\.gradle\gradle.properties` on the release build machine:

```properties
# Mandatory before building monetizedRelease (preMonetizedReleaseBuild checkProductionConfig fails closed otherwise)
API_URL=https://api.<YOUR_DOMAIN_OR_WORKER>.workers.dev
ADMOB_APP_ID=ca-app-pub-<YOUR_PUBLISHER_ID>~<YOUR_APP_ID>
ADMOB_REWARDED_ID=ca-app-pub-<YOUR_PUBLISHER_ID>/<YOUR_REWARDED_UNIT_ID>
PLAY_PRODUCT_ID=stillfocus_monthly
```

- **`adfree` Track Note:** `adfreeRelease` compiles completely without AdMob/UMP SDKs or `API_URL` (`ADS_ENABLED = false`), suitable for offline/family-isolated distribution tracks.
- **`monetized` Track Enforcement (`app/build.gradle.kts`):** `checkProductionConfig` rejects HTTP URLs, `.invalid`, `example.`, sample AdMob IDs (`ca-app-pub-3940256099942544*`), or placeholder `0000000000`/`9999999999` values cleanly.

---

## 2. Production Upload Keystore & Google Play App Signing

```powershell
# Run outside C:\Users\aamir\FocusUp (for example C:\Users\aamir\Keys\) and back up offline cleanly
mkdir C:\Users\aamir\Keys
keytool -genkey -v -keystore C:\Users\aamir\Keys\mindwillow-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias mindwillow-upload
```

1. Do **NOT** place `.jks`/`.keystore` files inside the repository folder (already git-ignored via `*.jks` / `*.keystore`).
2. Enroll the app in **Google Play App Signing** inside Play Console (`App integrity > Play App Signing`).
3. Build signed production App Bundles using Android Studio (`Build > Generate Signed Bundle / APK > Android App Bundle`, choosing `adfreeRelease` or `monetizedRelease`).
4. Note for existing phone testing: development debug builds use the local Android debug keystore (`CN=Android Debug`). Keep upload release testing on a separate test track or clear separate QA phone profile so you never lose primary phone data.

---

## 3. Cloudflare Worker + D1 Database Provisioning (`backend/`)

> Free-tier compatible (`Workers Free: 100k req/day`, `D1 Free: 5M reads/day · 100k writes/day`).

```powershell
cd C:\Users\aamir\FocusUp\backend

# 1. Authenticate & create D1 database
npx wrangler login
npx wrangler d1 create stillfocus

# 2. Copy config template (git-ignored) and fill database_id & production ADMOB_REWARDED_ID
Copy-Item wrangler.toml.example wrangler.toml
notepad wrangler.toml

# 3. Verify local migrations + all tests BEFORE touching production D1
node --test test\*.test.mjs
npx wrangler d1 migrations apply stillfocus --local

# 4. Apply all 3 migrations to remote production D1 in order:
#    0001_init.sql -> 0002_hardening.sql -> 0003_duration_contract.sql (1..720m contract)
npx wrangler d1 migrations apply stillfocus --remote

# 5. Add minimal-privilege Google Play Android Developer API Service Account JSON secret
npx wrangler secret put GOOGLE_SERVICE_ACCOUNT_JSON

# 6. Deploy Worker and verify /health endpoint
npx wrangler deploy
Invoke-RestMethod https://YOUR_WORKER_HOST/health
```
- **Required Worker Runtime Checks:** Confirm `/health` returns `{"ok":true,"maxSessionMinutes":720,"rewardGrantMinutes":60}`, configure Cloudflare dashboard WAF/rate rules on `/ssv`, `/purchase`, `/claim`, `/spend`, and verify malformed JSON returns `400` / >12 KB body returns `413`.

---

## 4. Google Play Console Billing & License Testing

1. Create subscription product ID `stillfocus_monthly` with auto-renewing monthly base plan (`P1M`) inside **Monetize > Subscriptions**.
2. Review localized Play Console regional pricing floors before publishing (do **not** hardcode fixed INR prices in Play descriptions).
3. Link **Google Cloud Service Account** with **View financial data** + **Manage orders and subscriptions** permissions only, paste JSON exclusively into `wrangler secret put GOOGLE_SERVICE_ACCOUNT_JSON`.
4. Add owner/tester emails to **Setup > License testing** and execute sandbox tests (`MAN-J01..J03`): purchase, pending card flow, grace period, cancellation, expiry, and `Restore / refresh purchases`.

---

## 5. AdMob, SSV & Google UMP Consent (`monetized` Only)

1. Register app in Google AdMob (only if releasing `monetized` adult track).
2. Create **Rewarded Ad Unit** with exact reward configuration:
   - **Reward amount:** `60`
   - **Reward item:** `focus_minutes` *(required by `backend/src/security.mjs` `validateReward`)*
3. Set SSV Callback URL to: `https://YOUR_WORKER_HOST/ssv` and verify test callbacks via AdMob console validator.
4. Configure **Privacy & Messaging (UMP)** consent messages for GDPR/applicable regions; configure `website/app-ads.txt` using your real AdMob publisher ID (`pub-...`).
5. Never click live ads on your own test phone/account; always configure AdMob Test Device IDs during testing.

---

## 6. Legal & Support Website Deployment (`website/`)

1. Replace `[OPERATOR_NAME]`, `[BUSINESS_OR_DEVELOPER_IDENTITY]`, `[SUPPORT_EMAIL]`, `[DATA_CONTROLLER_CONTACT]`, `[EFFECTIVE_DATE]`, and `[APPLICABLE_JURISDICTION]` across:
   - [website/index.html](../website/index.html)
   - [website/privacy.html](../website/privacy.html)
   - [website/terms.html](../website/terms.html)
   - [website/support.html](../website/support.html)
   - [website/delete-data.html](../website/delete-data.html)
2. Publish static `website/` folder on **Cloudflare Pages** or **GitHub Pages** (`₹0/mo`) under HTTPS.
3. Update Privacy Policy URL, Support Email, and Data Deletion URL inside Google Play Console to match live hosted pages before closed testing.
