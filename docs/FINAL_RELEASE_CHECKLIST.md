# FocusUp V2.2 — Final Release Readiness Checklist

**OVERALL LAUNCH STATUS: SOFTWARE RELEASE CANDIDATE VERIFIED LOCALLY — PHYSICAL DEVICE REGRESSION & EXTERNAL STORE SETUP REQUIRED BEFORE LAUNCH**
All automated `:core:test` (`29/29`), `:app:testAdfreeDebugUnitTest` (`14/14`), `:app:testMonetizedDebugUnitTest` (`14/14`), `:app:lintAdfreeDebug` (`0` errors, `0` code/resource/plural warnings), `adfree` manifest isolation checks (`0` Ads/WorkManager components), R8 shrinking (`assembleAdfreeRelease`), `apksigner`/`zipalign`, and `backend` Node tests (`10/10`) pass cleanly. Post-Stage-C supervised phone checks (`adb`) and Play Console / Cloudflare live configuration remain required before production publication.

## Gate 1 — Local Build, Security, Localization & Offline Logic
- [x] JDK `17.0.21.1`, Android SDK `API 36`, Build Tools `36.0.0`, Gradle `8.13` wrapper verified.
- [x] `:core:test` (`29/29` JUnit 5 tests), `:app:testAdfreeDebugUnitTest` (`14/14`), and `:app:testMonetizedDebugUnitTest` (`14/14`) pass (`590` EN/HI strings & `24` plural groups in 100% parity).
- [x] `adfree` (`isDefault = true`) & `monetized` debug builds + `adfreeRelease` R8 build pass; `:app:lintAdfreeDebug` reports `0` errors and `0` `UnusedResources`/`PluralsCandidate`/`ObsoleteSdkInt` warnings.
- [x] `backend/test/*.test.mjs` (`10/10`) verify `0001_init.sql` + `0002_hardening.sql` + `0003_duration_contract.sql` (`1..720m`), SSV, `/spend/status` rate limits, and bounded `/state` Play lookups.
- [x] Secrets, keystores, `local.properties`, and `backend/wrangler.toml` excluded from Git.

## Gate 2 — Physical Android Device Regression Verification (Infinix NOTE 50X 5G / Android 16 Reconnect Needed)
- [ ] Reconnect Infinix NOTE 50X 5G via Wireless ADB (`adb pair` / `adb connect`), install `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` cleanly preserving DB records (`v5 -> v6` non-destructive migration).
- [ ] Verify sustained `>= 60s` blocking overlay stability (`FU-001`), active Shield Manage dialog (`FU-007`), Strict Switch guard (`FU-002`), Reading Mode empty-allowlist guard (`FU-025`), and Android 16 Restricted Settings App Info guidance (`FU-004`).
- [ ] Verify ongoing notification, Pomodoro background transition, `AmbientAudioService` background playback & audio ducking, `SCHEDULE_EXACT_ALARM`, Quick Tile sync, Widget (`open_tab=1`), and Floating Pill drag/hide/bounds.
- [ ] Verify supervised post-PIN Kids Mode, YouTube Kids redirect, YouTube Study fail-closed flow, Browser Allowlist across scroll/NTP, and Instagram/Facebook Reels experimental fallback.
- [ ] Capture post-Stage-C light/dark, EN/HI, `1.3x–2.0x` font scale, landscape `NavigationRail`, IME keyboard behavior, `meminfo`, `am start -W`, and `boot`/process-death evidence cleanly.

## Gate 3 — Live Infrastructure, DPDP & Google Play Release Gates (Owner Accounts Required)
- [ ] Deploy Cloudflare Worker + apply `0001_init.sql`, `0002_hardening.sql`, and `0003_duration_contract.sql` to D1; verify live HTTPS `/health`, `/ssv`, `/spend/status`, `/refund`.
- [ ] Register Play Developer account (USD 25 against owner budget approval), verify `stillfocus_monthly` INR 15 tier availability, and complete License Tester checks.
- [ ] Complete Play Families Policy / Target Audience & Accessibility declaration videos + India DPDP legal counsel verification of `website/` operator & consent text.
- [ ] Configure AdMob rewarded unit, SSV, UMP consent (strictly Adult 18+ gated), fill owner placeholders in `website/`, generate private upload keystore, and build signed `bundleAdfreeRelease` / `bundleMonetizedRelease` after passing Gate 2 & 3.
