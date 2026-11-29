# FocusUp V2 — Final Release Readiness Checklist

**OVERALL LAUNCH STATUS: NOT LAUNCH-READY YET**
Automated compilation, `:core:test`, `:app:testDebugUnitTest`, `:app:lintDebug`, `apksigner`, `zipalign`, and `backend` tests verify locally, while physical phone installation/testing (`adb`), Play Console Families/Accessibility review, and live external backend/Play/AdMob setup remain open.

## Gate 1 — Local Build, Security & Offline Logic
- [x] JDK `17.0.21.1`, Android SDK `API 36`, Build Tools `36.0.0`, Gradle `8.13` wrapper verified.
- [x] `:core:test` (`RulesTest` + `ModeAndSafetyTest`) and `:app:testDebugUnitTest` (`AppLogicTest`) pass locally.
- [x] `:app:assembleDebug` (`v1+v2` signing, `zipalign`, `FocusUp` labels/icons) and `:app:lintDebug` (`0` errors) pass.
- [x] `backend/test/*.test.mjs` (`7/7`) pass via `node:sqlite` + mocked Play/SSV responses.
- [x] Secrets, keystores, `local.properties`, and `backend/wrangler.toml` excluded from Git.

## Gate 2 — Physical Android Device Installation & Testing (Blocked — Phone Connection Required)
- [ ] Connect Android phone via Wireless ADB or USB (`adb devices -l`), install `app-debug.apk` cleanly (without Play Protect bypasses or silent data deletion).
- [ ] Verify DB migration `v1/v3 -> v4` preserves existing user data.
- [ ] Verify Multi-Mode activation, conflict resolution, pause/resume, process-death recovery, reboot recovery, and Quick Settings Tile.
- [ ] Verify Kids Mode UI, PIN rate-limiting/recovery, optional Biometrics, Bedtime/School schedules, and YouTube Kids redirect on live `com.google.android.youtube` + browsers.
- [ ] Test YouTube Study, Shorts/Reels, and Browser Safe Browsing on real Play Store app versions; disable/hide unreliable experimental rules.
- [ ] Capture actual screenshots (`UI_UX_AUDIT.md`), Logcat clean pass, and profiler metrics (`PERFORMANCE_REPORT.md`).

## Gate 3 — Live Infrastructure, DPDP & Google Play Release Gates (Blocked — Owner Accounts Required)
- [ ] Deploy Cloudflare Worker + D1 (`0001_init.sql` & `0002_hardening.sql`) and verify HTTPS `/health`, `/ssv`, `/spend/status`, `/refund`.
- [ ] Register Play Developer account (USD 25 — requires explicit user approval against INR 2,500 budget), verify `stillfocus_monthly` INR 15 tier availability, and complete License Tester checks.
- [ ] Complete Play Families Policy / Target Audience & Accessibility declaration videos + India DPDP legal counsel review of age/consent text in `website/`.
- [ ] Configure AdMob rewarded unit, SSV, UMP consent (strictly Adult 18+ gated), fill owner placeholders in `website/`, generate private upload keystore, and build signed `:app:bundleRelease` after passing all Gate 2 & 3 checks.
