# Google Play Submission, Policy & Launch Checklist — **MindWillow**

> **Release Readiness Classification:** Software architecture & build gates verified locally (`com.stillfocus.app`, `versionName = 2.3.0`, `versionCode = 4`, `targetSdk = 36`, `minSdk = 26`). **All 40 external launch steps below remain `EXTERNAL_CONFIGURATION_REQUIRED` / `OWNER_ACTION_REQUIRED`** until completed personally by the owner at submission time. Re-check current Google Play Policy docs on your actual upload date.

---

## 1. Master 40-Point External Launch Checklist (Part 68)

| # | Gate Item | Owner Responsibility / Evidence Target | Status |
|---|---|---|---|
| 1 | Final brand name clearance | Confirm **MindWillow** trademark/Play availability cleanly in target territories | `OWNER_PENDING` |
| 2 | Final logo approval | Approve Botanical Arch icon (`512×512`) & feature graphic (`1024×500`) | `OWNER_PENDING` |
| 3 | Legal operator details | Replace `[OPERATOR_NAME]` & `[BUSINESS_OR_DEVELOPER_IDENTITY]` across `website/` | `OWNER_PENDING` |
| 4 | Support email | Configure real monitored email for `[SUPPORT_EMAIL]` & `[DATA_CONTROLLER_CONTACT]` | `OWNER_PENDING` |
| 5 | Privacy-policy publication | Deploy `website/privacy.html` (plus `terms.html`, `support.html`, `delete-data.html`) over HTTPS | `OWNER_PENDING` |
| 6 | Developer account registration | Pay Google Play registration ($25 USD; budget allowance tracked) | `EXTERNAL_REQUIRED` |
| 7 | Developer identity verification | Complete Google identity & D-U-N-S / gov ID verification | `EXTERNAL_REQUIRED` |
| 8 | Applicable device verification | Complete personal account Play phone verification if required | `EXTERNAL_REQUIRED` |
| 9 | Package registration | Lock `com.stillfocus.app` inside first internal/closed track upload | `EXTERNAL_REQUIRED` |
| 10 | Production signing key | Generate RSA 2048 upload `.jks` outside repo and store encrypted offline backups | `EXTERNAL_REQUIRED` |
| 11 | Play App Signing | Opt in to Google-managed Play App Signing key on first upload | `EXTERNAL_REQUIRED` |
| 12 | Signed AAB | Build & sign `app-adfree-release.aab` (or `monetized` once configured) | `EXTERNAL_REQUIRED` |
| 13 | Accessibility declaration | Submit non-disability digital wellbeing declaration in Play Console **App Content** | `EXTERNAL_REQUIRED` |
| 14 | Accessibility demonstration | Record unedited screen video showing disclosure dialog -> Settings -> Return Home block | `OWNER_PENDING` |
| 15 | Foreground-service declarations | Declare `mediaPlayback` strictly for user-initiated Ambient Audio (`AmbientAudioService`) | `EXTERNAL_REQUIRED` |
| 16 | Sensitive permission declarations | Declare `PACKAGE_USAGE_STATS` (Usage Access), `SCHEDULE_EXACT_ALARM`, `POST_NOTIFICATIONS`, `<queries>` | `EXTERNAL_REQUIRED` |
| 17 | Data Safety form | Complete accurate declaration distinguishing `adfree` (zero telemetry) vs `monetized` (Billing/Ads/Worker) | `EXTERNAL_REQUIRED` |
| 18 | Target audience selection | Declare target age cleanly (`18+` if publishing `monetized`, OR neutral/Families review for `adfree`) | `EXTERNAL_REQUIRED` |
| 19 | Families requirements | Confirm Families compliance ONLY if opting into under-13/mixed store discovery (`adfree` recommended) | `EXTERNAL_REQUIRED` |
| 20 | Content rating | Complete IARC questionnaire cleanly (`Productivity` / `Education`, zero user chat) | `EXTERNAL_REQUIRED` |
| 21 | Ads declaration | Declare **"No"** ads for `adfreeRelease`; declare **"Yes"** ONLY for `monetizedRelease` | `EXTERNAL_REQUIRED` |
| 22 | Account deletion requirements | Enter live `website/delete-data.html` URL & confirm in-app `Delete local and remote data` | `EXTERNAL_REQUIRED` |
| 23 | Store listing | Enter title, descriptions, icon, feature graphic from `docs/play-assets/PLAY_STORE_LISTING_DRAFT.md` | `EXTERNAL_REQUIRED` |
| 24 | Actual screenshots | Capture clean `720×1600`+ screenshots directly from physical Infinix during Manual Acceptance | `OWNER_PENDING` |
| 25 | Closed testing | Publish internal -> closed testing track | `EXTERNAL_REQUIRED` |
| 26 | Minimum tester requirements | Complete Play Console closed-test threshold (`12` opted-in testers for `14` continuous days on personal accounts) | `EXTERNAL_REQUIRED` |
| 27 | Production-access application | Submit honest answers explaining closed-test feedback fixes before Production unlock | `EXTERNAL_REQUIRED` |
| 28 | Cloudflare Worker deployment | Run `npx wrangler deploy` on owner Cloudflare account | `EXTERNAL_REQUIRED` |
| 29 | D1 production migration | Apply `0001_init.sql`, `0002_hardening.sql`, `0003_duration_contract.sql` remotely | `EXTERNAL_REQUIRED` |
| 30 | Production secrets | Set `GOOGLE_SERVICE_ACCOUNT_JSON` via `wrangler secret put` | `EXTERNAL_REQUIRED` |
| 31 | Play Billing product setup | Create `stillfocus_monthly` base plan (`P1M`) if publishing `monetized` | `EXTERNAL_REQUIRED` |
| 32 | Regional subscription-price check | Verify Google Play localized price floors in India & target countries | `EXTERNAL_REQUIRED` |
| 33 | AdMob configuration | Link live `ADMOB_APP_ID` & `ADMOB_REWARDED_ID` (`monetized` only) | `EXTERNAL_REQUIRED` |
| 34 | Consent configuration | Configure UMP GDPR / child-isolation privacy forms (`monetized` only) | `EXTERNAL_REQUIRED` |
| 35 | Rewarded SSV | Configure AdMob SSV callback `https://YOUR_WORKER_HOST/ssv` (`focus_minutes = 60`) | `EXTERNAL_REQUIRED` |
| 36 | `app-ads.txt` where required | Publish `app-ads.txt` at domain root (`website/app-ads.txt.example`) for `monetized` | `EXTERNAL_REQUIRED` |
| 37 | Sandbox & closed commercial QA | Verify `MAN-J01..J03` on closed test track with Play License Testers | `OWNER_PENDING` |
| 38 | Release review | Wait for Google Play review approval cleanly (address any automated warnings honestly) | `EXTERNAL_REQUIRED` |
| 39 | Controlled rollout | Use staged percentage rollout (`10% -> 25% -> 50% -> 100%`) if unlocked on account | `EXTERNAL_REQUIRED` |
| 40 | Post-launch monitoring & rollback | Watch Android Vitals ANR/crash rate, Cloudflare Worker logs, and billing refunds; halt rollout on regression | `OWNER_PENDING` |

---

## 2. Google Play Accessibility Policy & Reviewer Demo Video Script (Part 56)

### Compliance Anchors Checked in Code
- `isAccessibilityTool` is **NOT** set in `res/xml/accessibility.xml` (correctly classified as digital wellbeing/parental utility, not a disability aid).
- Prominent in-app disclosure modal runs before Android Accessibility Settings (`BlockScreen.kt`) explaining: foreground app package read on-device, optional Shorts/Reels/YouTube/Browser view-ID inspection when user-enabled, **zero off-device upload**, easy toggle/pause/uninstall control, and honest non-bypassable limits.
- Restricted Settings onboarding uses standard Settings intents — never attempts to bypass Android 13+ Play Protect / Restricted Settings.

### Reviewer Demonstration Video Script (~60–90 Seconds Unedited Capture)
1. **0:00–0:15 (Prominent Disclosure):** Open MindWillow -> navigate to `Shield` -> tap enable toggle -> pause cleanly on screen showing the full Accessibility disclosure dialog with legible acceptance button.
2. **0:15–0:35 (User Grant in System Settings):** Tap `"I agree · open settings"` -> open *Downloaded apps / Installed services -> MindWillow* -> turn service ON and confirm system dialog.
3. **0:35–0:55 (User-Configured Boundary):** Return to MindWillow `Shield -> Apps` -> select a test app (e.g., Instagram or game) -> choose `15m` -> tap **Block**.
4. **0:55–1:15 (Core Behavior & User Control):** Launch that app -> show calm MindWillow overlay -> tap **Return home** -> re-open MindWillow `Shield` and tap **Stop** / **Pause** to demonstrate instant user control.

---

## 3. Data Safety, Target Audience & Sensitive Permission Drafts (Part 57–58)

### A. Flavor-Scoped Data Safety Truth Matrix
| Data Category | **`adfreeRelease` (Recommended Families / Offline Track)** | **`monetizedRelease` (Strict `18+` Adult Hybrid Track)** |
|---|---|---|
| Account / Login PII (Email/Name/Phone) | **No** | **No** |
| Accessibility content / browsing URLs | **Never collected or shared** (strictly ephemeral on-device memory) | **Never collected or shared** (strictly ephemeral on-device memory) |
| App usage stats & study schedules | **Local on-device only** (`stillfocus.db`, `allowBackup="false"`) | **Local on-device only** |
| App info / purchase token / install ID | **Not transmitted** (`BuildConfig.API_URL` empty; `BillingClient` never initialized; zero ad SDKs) | **Collected & encrypted in transit (HTTPS)** for Play purchase check, SSV rewards, & Google UMP/AdMob only (`Delete local and remote data` supported) |
| Advertising / Device IDs (`AD_ID`) | **None (`0` manifest/DEX occurrences)** | **Collected by Google Mobile Ads SDK strictly after `ADULT_18_PLUS` + UMP consent** |

> **Binary SDK Note (`adfree` vs `monetized`):** `adfree` physically excludes Google Mobile Ads, UMP, `AD_ID`, and `WorkManager` from its APK/AAB (`0` DEX/manifest occurrences). `com.android.billingclient:billing-ktx` is declared in shared dependencies and remains permanently disabled (`monetizationEnabled = false`) in `adfree` — it never starts `BillingClient` or performs network I/O.

### B. Target Audience & Content Policy Strategy (Critical!)
- **If submitting `monetizedRelease`:** Select Target Audience **18 and over (`Adult`)** cleanly inside Play Console so AdMob / `AD_ID` / Play Billing policies match DPDP India & Play Families rules cleanly, while documenting in-app Kids Mode as a voluntary adult-operated family boundary with strict child ad-SDK isolation.
- **If targeting Families / under-13 store discovery:** **Submit `adfreeRelease` ONLY** (`0` `AD_ID`, `0` `AdServices`, `0` `MobileAds`, `0` `WorkManager`) and submit Families policy review materials cleanly. Do **NOT** mix AdMob SDKs into a Families-opted listing.

### C. Sensitive Permission Justifications
1. **`PACKAGE_USAGE_STATS` (Special Access):** Solely powers local daily screen-time charts (`Insights`) and user-configured daily app minute limits (`Shield`); data never leaves device.
2. **`FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK`:** Solely runs `AmbientAudioService` for user-started rain/wind/brown background focus audio with media notification and audio focus handling.
3. **`SCHEDULE_EXACT_ALARM` & `RECEIVE_BOOT_COMPLETED`:** Fires timely session/break completion alerts and local 21:30 bedtime reminders, and reconciles active timers/schedules after reboot (`BootReceiver`).
4. **`POST_NOTIFICATIONS`:** Displays ongoing timer chronometer and completion notifications (requested contextually on Android 13+).
5. **`<queries>` Packages:** Narrowly declares `youtube.kids`, `familylink`, `youtube`, launcher/home intents, dialer, and system settings links — **does NOT declare `QUERY_ALL_PACKAGES`**. Note: launcher-app picking relies on `ACTION_MAIN` + `CATEGORY_LAUNCHER` queries cleanly.
