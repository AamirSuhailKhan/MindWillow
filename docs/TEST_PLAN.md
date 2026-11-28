# Acceptance and launch gate checklist

Record each device model, Android version, app version, permission state, steps, expected/actual and pass/fail. Never mark unexecuted tests as passed.

## Build and installation
- [ ] Android Studio Gradle sync and `:core:test :app:assembleDebug :app:lintDebug` succeed on JDK17 + API36.
- [ ] Test Android 8/10/13/14/15/16 where available; target physical phones, including Samsung/Xiaomi/Realme/Pixel where feasible. No reliance on emulator alone.
- [ ] Screens fit narrow phones, landscape, large font, TalkBack, edge-to-edge system bars and dark mode. Review 120Hz performance and scrolling long app lists.
- [ ] App lists only launchable apps; no unnecessary broad package visibility or background permission.

## Focus and data
- [ ] 5/25/180 min; start/end/reopen; no double sessions; history accurate; lock screen, kill process, reboot, battery saver, manual time change, DST and midnight boundaries. Known: reboot uses wall clock fallback; no expiry notification when neither UI nor service runs.
- [ ] Strict delay is voluntary, emergency exit remains possible. Pomodoro manual break, no app blocking from focus session during break (scheduled/daily boundaries may still apply).
- [ ] Add/delete/toggle tasks; subject selection, valid/invalid exam dates; stats show real history, no placeholder data; clearing data resets history and rules.
- [ ] Schedule weekday/overnight, changes while active, day boundary, delete schedule; daily limit tested with/without Usage access.
- [ ] Battery/CPU/memory measured using Android Profiler; service stops polling after disable. Optimize polling and DB access if needed.

## Safety and blocking (must pass)
- [ ] Explicit in-app disclosure shown before permission request, denial supported, disable/uninstall accessible.
- [ ] Selected apps show overlay, unrelated apps remain usable, expiry ends overlay, rapid app switches/home/back, rotation, screen lock, notification shade, incoming calls, emergency dialer, permission settings, accessibility settings, launcher and system UI stay accessible. If any failure: disable enforcement and fix before shipping.
- [ ] Emergency access lasts ~60 seconds and can be used without payment; no accessibility action other than user-requested return home.
- [ ] App selected/removed while session active, service restarts, permission revoked, OEM battery restrictions; no overlay left behind.
- [ ] Selective feeds vs normal videos, browser address-field cases on each version; test no false positives on normal content. Record support matrix. Experimental features should remain gated/hidden if unreliable.
- [ ] No screen text or URLs sent to backend/ad SDK; no logs containing personal data. Inspect network and release manifest.

## Ads / paid / backend
- [ ] Test ad only in development; denial, consent choices, no fill, ad close before reward, offline, duplicate callback, invalid signature, wrong ad unit/reward, callback delay; exactly 60 credits once; server rejects malformed inputs. No ad during session.
- [ ] Adult gate and actual policy settings, UMP test geography and privacy options. Ads disabled until approved; consider disabling for all nonadult/unknown ages.
- [ ] D1 migrations and deployed HTTPS health. Run abuse, key rotation, rate-limit, parallel spend, delayed callback and upstream failure tests on Worker. Confirm no secrets in client/CI/logs.
- [ ] Credit debit failure/retry/idempotency; crash between debit and local start; implement recovery/refund support before live billing. Ensure credits never negative.
- [ ] Play test product shows real localized price; pending purchase does not grant; subscription verified and acknowledged, restore with private code, expired/on-hold/cancelled/refunded access; verify using Play license testing. Test duplicate and stolen/random code scenarios. Provide customer support for lost access code before public sales.
- [ ] Remote/local deletion and reinstall; store cancellation is separate. Verify privacy policy matches SDK behavior and retention.

## Release
- [ ] Unique brand/package, developer verification, tax/payment profile, audience/content rating, accessibility declaration/video, privacy & terms contact details, data safety, app-ads.txt if required, signed release build, Play App Signing, backup upload key, authentic screenshots. Closed testing and production approval as required. All actual defects resolved. No guarantees from AI-generated code alone.
