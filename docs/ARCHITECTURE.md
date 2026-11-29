# Architecture

## Android Client (`app/` + `core/`)
- **Core Logic (`core/`):** Dependency-free Kotlin (`Rules.kt`) containing `FocusClock` (monotonic `elapsedRealtime` + bounded post-reboot wall-clock fallback), `Schedule` (daytime + overnight rules), `safePackage` / `blockReason`, `extractBrowserHost` / `hostMatches`, `shortVideo` heuristics, `calculateStreak`, `gardenSummary`, and `aggregateUsageEvents`.
- **Persistence & Analytics (`Store.kt`, `UsageTracker.kt`):**
  - SQLite v3 (`stillfocus.db`) with WAL mode (`setWriteAheadLoggingEnabled(true)`) and explicit schema migrations (`onUpgrade` 1 -> 2 -> 3).
  - Tables: `sessions`, `rules`, `plans`, `tasks`, `subjects`, `exams`, `pending_spends`, `usage_daily`, `unlocked_achievements`.
  - Reactive `StateFlow<StoreSnapshot>`, `installedApps`, and `todayUsage` updated on `Dispatchers.IO` so Compose UI never blocks the main thread.
  - `UsageTracker` aggregates `UsageEvents` (`ACTIVITY_RESUMED`/`PAUSED`/`STOPPED`) clamped to window bounds and snapshots daily totals locally for Today / 7-Day / 30-Day analytics.
- **Blocking Engine (`FocusAccessibility.kt`, `BlockingOverlay.kt`):**
  - Subscribes to `Store.snapshot` and `SCREEN_ON` / `SCREEN_OFF` / `USER_PRESENT` broadcasts; halts all periodic ticks when idle or screen off (`0%` idle polling).
  - Protects launcher, dialer, settings, installers, permission controller, and active IME keyboards.
  - Handles transient system windows via `rootInActiveWindow`, tracks per-package 60-second emergency bypasses (`bypassUntilByPkg`), and renders an interactive localized `BlockingOverlay` intercepting Back cleanly via `GLOBAL_ACTION_HOME`.
- **UI/UX, Audio, Localization & Widget (`ui/`, `AmbientAudio.kt`, `LocaleHelper.kt`, `FocusWidgetProvider.kt`):**
  - Serene botanical Compose design system (`StillFocusTheme`) with edge-to-edge support, adaptive landscape Focus layout, animated `Canvas` Focus Ring & Virtual Garden, Material 3 Date/Time pickers, 3 offline ambient soundscapes, English/Hindi (`values-hi`) support (`bundle.language.enableSplit = false`), and native `AppWidgetProvider`.

## Monetization, Keystore Vault & Backend (`Monetization.kt`, `SecureVault.kt`, `backend/`)
- **Credential Security:** `SecureVault` encrypts the 32-byte random Bearer access secret (`install_token`) using an Android Keystore AES-256-GCM key in private `stillfocus_vault` preferences (cloud/device backup disabled via `allowBackup="false"` and `data_extraction_rules.xml`).
- **Crash-Safe Credit Recovery:** `authorizeAndStart()` writes a `PENDING_DEBIT` record to SQLite `pending_spends` before `POST /spend`, promotes to `DEBITED`, starts the local session, and marks `CONSUMED`. On process crash or interruption, `recoverPendingSpends()` reconciles `POST /spend/status` and lets the user resume or idempotently `POST /refund`.
- **Play Billing & Restore:** Billing `8.3.0` (`enableOneTimeProducts().enablePrepaidPlans()`) verifies subscriptions via Cloudflare Worker + Google `subscriptionsv2` API (`5`-minute verification cache, immediate recheck near expiry), acknowledges pending purchases, and supports cross-reinstall ownership transfer via `restore: true` (capped at 3 transfers per 30 days).
- **AdMob SSV & Abuse Protection:** UMP consent + 18+ gate before `MobileAds.initialize`; ads blocked during active sessions; SSV verifies Google's rotating ECDSA-SHA256 keys (`gstatic.com/admob/reward/verifier-keys.json`) with key-fetch cooldowns; privacy-preserving SHA-256 IP + per-install rate limits protect D1 writes and upstream Play calls.
