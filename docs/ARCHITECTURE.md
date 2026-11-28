# Architecture

Kotlin/Compose UI -> local SQLite Store (sessions, selected packages, plans, tasks, subjects) and preferences. The native AccessibilityService observes window events; a bounded node scan is used for experimental selective rules only in advanced focus. The same persistent session is read by UI and service. A monotonic clock handles same-boot timing; after reboot it uses a bounded wall-clock fallback. Full-app boundaries apply while focus/schedule is active or the usage limit is reached. Accessibility overlays have an emergency bypass and return-home button; protected packages include system, launcher and dialer roles. No custom VPN, no background upload, no device-owner privilege.

Monetization: HTTPS API bearer = cryptographically random 32-byte access secret stored in private app prefs (backup disabled). Server stores SHA-256 ID and associates the Play obfuscated account ID. Access code can be manually recovered if saved. Treat it as a password. Before public release, review secure storage and recovery. Play Billing client fetches actual monthly offer and sends token to backend. Backend verifies via Google API, acknowledges, and checks current state on new access requests. No entitlement on client callback alone. Subscription purchase tokens reside in D1 for revalidation and must not be logged. AdMob SSV: claim issued for installation, signed callback verified with rotating Google ECDSA public keys; D1 unique tx and claim + trigger grant 60 minutes once. Spend receipts keyed by installation/request ID prevent repeated debits of the same request. A current session continues offline. No forced ads. Basic features work with backend absent.

Minimal backend: Workers + D1; no runtime Node dependencies apart from compatibility crypto. Routes: GET `/health`; GET `/state`; POST `/claim`; POST `/spend` `{minutes,requestId}`; POST `/purchase` `{purchaseToken}`; POST `/delete`; GET `/ssv` signed Google callback. All except health/SSV use the Bearer code. Release guard checks URL and non-sample ad IDs. This architecture trades cross-device sync, automatic account recovery, realtime billing push and premium offline start for lower cost. Retention, abuse protection and external account verification require finalization.

Official references (verify current versions and rules before shipping):
- https://developer.android.com/google/play/requirements/target-sdk
- https://developer.android.com/develop/ui/compose/setup-compose-dependencies-and-compiler
- https://developer.android.com/google/play/billing/integrate
- https://developer.android.com/google/play/billing/security
- https://developers.google.com/admob/android/rewarded
- https://developers.google.com/admob/android/ssv
- https://developers.google.com/admob/android/privacy
- https://support.google.com/googleplay/android-developer/answer/10964491
- https://support.google.com/googleplay/android-developer/answer/14151465
- https://developers.cloudflare.com/workers/
- https://developers.cloudflare.com/d1/
