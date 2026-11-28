# Final Release Readiness Checklist

**OVERALL LAUNCH STATUS: NOT LAUNCH-READY YET**
Automated builds, unit tests, R8 shrinker dry-run, and backend SQLite tests pass locally. Physical-device gates and external production setup gates remain open.

## Gate 1 — Local Build, Tests & Static Security (Passed Locally)
- [x] JDK `17.0.21.1`, Android SDK `API 36`, Build Tools `36.0.0`, Gradle `8.13` wrapper verified.
- [x] `:core:test` passed (`RulesTest`).
- [x] `:app:testDebugUnitTest` passed (`AppLogicTest`).
- [x] `:app:assembleDebug` and `:app:lintDebug` passed with `0` errors.
- [x] Release R8/ProGuard + `shrinkResources` + `:app:lintRelease` dry-run passed (`0` errors; `checkProductionConfig` actively blocks placeholder config).
- [x] `backend/test/*.test.mjs` passed (`node:sqlite` + mocked Play/SSV responses).
- [x] Secrets, keystores, `local.properties`, and `backend/wrangler.toml` excluded from Git.

## Gate 2 — Physical Android Device Verification (Blocked — Phone Needed)
- [ ] Connect physical Android device (`adb devices -l`) and install debug APK.
- [ ] Verify all blocking, safety, emergency access, process-death, reboot, lock-screen, and permission-revocation scenarios in `docs/TEST_PLAN.md`.
- [ ] Test Reels/Shorts & browser domain blocking on current Play Store app versions; disable/hide experimental toggles if unreliable.
- [ ] Capture screenshots and Logcat / Profiler metrics (`DEVICE_TEST_REPORT.md`, `UI_UX_AUDIT.md`, `PERFORMANCE_REPORT.md`).

## Gate 3 — Live Infrastructure & Store Compliance (Blocked — External Accounts & Owner Consent Needed)
- [ ] Deploy Cloudflare Worker + D1 migrations (`0001_init.sql` & `0002_hardening.sql`) and test real Worker HTTPS runtime + rate limits.
- [ ] Register Google Play Developer account (USD 25 one-time fee — requires explicit user approval against INR 2,500 budget).
- [ ] Create `stillfocus_monthly` subscription in Play Console, check INR 15 price availability, and test active/pending/grace/cancel/refund/reinstall restore with License Testers.
- [ ] Configure AdMob rewarded ad unit (`60` `focus_minutes`), SSV URL, UMP consent forms, and test with official AdMob test device IDs.
- [ ] Fill `[OPERATOR_NAME]`, `[SUPPORT_EMAIL]`, and `[EFFECTIVE_DATE]` in `website/` and host static site + `app-ads.txt`.
- [ ] Generate private upload keystore, build signed `:app:bundleRelease` with live properties, record Play Console accessibility disclosure video, complete closed testing (12 testers / 14 days if required), and obtain Play approval.
