# FocusUp V2.2 — Acceptance and Launch Gate Checklist

Record device model, Android version, app version (`2.2.0` / `versionCode=3`), permission state, steps, expected/actual output, and pass/fail for every item. Never mark unexecuted tests as passed.

## 1. Build, Unit Suites, Flavor Isolation & Localization (Stage C Verified)
- [x] JDK `17.0.21.1` + Android SDK `API 36` + Gradle `8.13` wrapper verified locally.
- [x] `:core:test` (`29/29`), `:app:testAdfreeDebugUnitTest` (`14/14`), `:app:testMonetizedDebugUnitTest` (`14/14`), `:app:lintAdfreeDebug` (`0` errors, `0` resource/plural/code warnings), `adfreeRelease` R8 check, and `backend/test/*.test.mjs` (`10/10`) pass locally (`590` EN/HI strings & `24` plurals in 100% parity).
- [ ] Reconnect physical Android phone (`Infinix NOTE 50X 5G`, Android 16) via Wireless ADB and install `app/build/outputs/apk/adfree/debug/app-adfree-debug.apk`.
- [ ] Test across Android versions where available (target Android 8–16; Samsung/Xiaomi/Realme/Pixel).
- [ ] Verify portrait, landscape two-pane Focus view, narrow screens (`<= 360dp`), large font scaling (`1.3x–2.0x`), dark mode status-bar contrast, TalkBack navigation, and 120Hz scrolling in `Block` app list.
- [ ] Verify Hindi (`हिन्दी`) and English switching across all 5 tabs, dialogs, overlay, and home-screen widget.

## 2. Core Focus, Planner, Garden & Data
- [ ] 5/25/180 min focus sessions: start, end, reopen after process kill, lock screen, phone reboot, battery saver, midnight boundary, manual clock manipulation.
- [ ] Strict 10-second exit delay works voluntarily and never blocks emergency access.
- [ ] Pomodoro 5-min manual break does not enforce focus-session block (scheduled/daily limits behave as configured).
- [ ] Add/complete/delete tasks with subjects & priority; add/delete subjects; add/delete exams via DatePicker; add/delete recurring schedules via TimePicker; verify overnight schedule boundaries.
- [ ] Verify Virtual Focus Garden growth stages, leaf counter, streak preservation before midnight, and all 7 real DB achievements (`First Step`, `3-Day Rhythm`, etc.).
- [ ] Verify all 3 ambient sounds (`Soft Rain`, `Forest Wind`, `Warm Study Hum`) stop cleanly when leaving foreground or ending session.
- [ ] Verify Home-Screen Widget updates on session start/finish and launches Focus tab on tap.
- [ ] Measure battery, CPU, and memory using Android Profiler / `dumpsys batterystats`; confirm zero idle polling when no session/schedule/limit is active.

## 3. Safety and Blocking (Mandatory Release Gates)
- [ ] Prominent Accessibility disclosure dialog appears before opening Accessibility Settings; declining works gracefully.
- [ ] Selected distracting apps show the Focus boundary overlay; unselected apps remain usable; expiry removes overlay immediately.
- [ ] Rapid app switches, Home, Back on overlay, screen rotation, lock/unlock, notification shade, incoming phone calls, emergency dialer, Settings, Accessibility Settings, keyboards (IMEs), and launcher remain safe and accessible.
- [ ] Emergency access grants ~60 seconds bypass per app without payment or overwriting another app's bypass.
- [ ] Permission revocation mid-session leaves no stuck overlay.
- [ ] Experimental Reels/Shorts & Website blocking tested on current YouTube, Instagram, Facebook, Chrome, Firefox, Edge, Brave, Samsung Internet versions — confirm zero false positives on normal videos or search queries. Disable/hide experimental rules before launch if unreliable.
- [ ] Verify zero screen text, app titles, or URLs are transmitted off-device.

## 4. Ads, Billing, Recovery & Backend
- [ ] Test crash/kill recovery: simulate interruption after `/spend` debit and confirm top recovery banner resumes session or refunds credits once without loss.
- [ ] Verify Keystore encryption protects access token in `stillfocus_vault.xml`.
- [ ] Test official test rewarded ad flow: 18+ gate, UMP consent options, ad closed early (no reward), offline error, network recovery, 60-min grant, and verify ads cannot launch during an active session.
- [ ] Deploy Cloudflare Worker + apply `0001_init.sql` & `0002_hardening.sql` to D1; verify HTTPS `/health`, `/ssv`, `/spend/status`, `/refund`, IP rate limits, and Worker logs contain no tokens/PII.
- [ ] Verify Google Play Console `stillfocus_monthly` product price (confirm INR 15 eligibility), license test purchase, pending payment, acknowledgement, cancellation, grace period, expiry, refund/revocation, and cross-reinstall `Restore purchases` transfer.
- [ ] Verify `Delete local and remote data` wipes SQLite, Keystore token, and remote D1 records cleanly.

## 5. Store Listing, Legal & Release
- [ ] Finalize unique brand/applicationId if needed, replace `[OPERATOR_NAME]`/`[SUPPORT_EMAIL]` in `website/`, host static site + `app-ads.txt` if needed.
- [ ] Record Accessibility disclosure & blocking demonstration video for Play Console declaration; complete Data Safety & Audience (18+) declarations.
- [ ] Configure `~/.gradle/gradle.properties` with live HTTPS `API_URL`, `ADMOB_APP_ID`, `ADMOB_REWARDED_ID`, build signed release AAB (`:app:bundleRelease`), run `:app:lintRelease`, complete Play closed testing (12 testers / 14 days if required), and publish only after all gates pass.
