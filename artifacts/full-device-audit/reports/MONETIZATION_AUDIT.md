# Monetization, Subscriptions & Ad Isolation Audit — FocusUp V2.1 (`777a9a6`)

**Product Model Under Review:** Total startup budget ₹2,500 (₹0 extra spend); proposed subscription **₹15/month** (`stillfocus_monthly`); **1 optional 18+ rewarded ad = 60 premium focus minutes**; child-facing interfaces strictly ad-free; core focus/blocking/study tools remain free offline.

---

## 1. Child Protection & Offline Free Value (Verified Strengths)

1. **Verified Child/Default UI Isolation (`10_more_settings_top.png`, `settings.xml`):** With `adult = false` (`Under 13` / `Not chosen`), More/Settings cleanly disables and hides subscription upgrades and rewarded ads, keeping core Focus timer, Stopwatch, Pomodoro, 24 active modes, Plan/Timetable, Insights, and Shield free and offline.
2. **Non-Intrusive Placement:** Verified across all `80` device screenshots (`01`..`19a`): zero banner ads, interstitials, or aggressive paywall popups interrupt focus flows.
3. **Production Safety Gate (`app/build.gradle.kts:67-89`):** `checkProductionConfig` prevents accidentally shipping Google test AdMob IDs (`ca-app-pub-3940256099942544...`) or empty `API_URL` in release builds.

---

## 2. Monetization Blockers & Integrity Gaps

### 2.1 Code & Compliance Blockers (Must Fix in Stage C)
1. **`FU-003` (P0) — AdMob Manifest Leakage:** `play-services-ads:24.7.0` + `user-messaging-platform:3.2.0` inject `AD_ID`, `ACCESS_ADSERVICES_*`, `MobileAdsInitProvider`, and `WorkManagerInitializer` into the merged manifest (`merged AndroidManifest.xml:85-90, 203-246`), causing DataTransport jobs and WorkManager DB creation (`meminfo_active_blocking.txt:63-66`, `batterystats.txt:679`) even when `adult = false`. This threatens Google Play Families approval and conflicts with strict child isolation.
2. **`FU-018` (P1) — Backend `/spend` Duration Mismatch (`180` vs `720`):** Clicking Focus presets like **`360 min`** (`FocusScreen.kt:593`) or sliding to **`720`** (`Store.kt:596`) while spending rewarded credits fails with `HTTP 400` because `backend/src/index.mjs:246` and D1 DDL (`0001_init.sql:9`, `0002_hardening.sql:9`) cap `minutes <= 180`.
3. **`FU-024` (P1) — Unthrottled `/spend/status` (`backend/src/index.mjs:271-288`):** Exposed to repeated polling abuse that triggers `state()` / Google Play status checks without rate limits.
4. **`FU-026` (P1) — `setRecoveryCode` Write Race (`Monetization.kt:604-606`):** Adult/Plus recovery code restoration restarts `MainActivity` before IO token persistence finishes.
5. **`FU-011` (P1) — Remote Account Deletion Blocks Local Clear (`MoreScreen.kt:640-647`):** Must separate local data deletion (`store.clear()`) from online Play/Worker revocation.

### 2.2 External Setup & Commercial Feasibility Risks (`FU-EXT-01`, `FU-EXT-02`, `FU-UNV-01`)
1. **Unconfigured Credentials & Placeholders (`FU-EXT-01`):** `API_URL` blank, test AdMob IDs in Gradle, `REPLACE_WITH_*` in `backend/wrangler.toml.example`, placeholder `[OPERATOR_NAME]` / `[SUPPORT_EMAIL]` in `website/privacy.html` & `terms.html`, and `pub-0000...` in `website/app-ads.txt.example`.
2. **Play ₹15/month Regional Floor Check (`FU-EXT-01`):** Operator must verify Play Console minimum INR subscription pricing threshold (`stillfocus_monthly`) in India during Play Console external setup (after code fixes pass!). Note `AGENTS.md`: **no production payment or ads until all external setup and gates pass**.
3. **Unverified Live Adult `18+` Rewarded UI (`FU-UNV-01`):** Post-PIN Adult unlock & live Plus UI on device stayed uninspected to avoid entering personal Parent PIN (`ui_kids_parent_now.xml`).
