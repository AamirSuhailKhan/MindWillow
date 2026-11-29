# Architecture Decision Log — FocusUp V2.2 Release Candidate

All major Stage C architectural changes are recorded here with alternatives considered and security/privacy rationale.

---

### `ADR-001` — Explicit `OverlayLifecycleController` State Machine (`FU-001`, `FU-047`)
- **Context:** `FocusAccessibility` previously evaluated `rootInActiveWindow?.packageName == packageName` to dismiss `BlockingOverlay`, destroying its own `TYPE_ACCESSIBILITY_OVERLAY` window ~1s after attaching it because the overlay took window focus.
- **Decision:** Extract a pure deterministic state controller (`OverlayLifecycleController` in `:core` / `:app` boundary) tracking `activeRestrictingPackage`, `attachedOverlayRestrictionKey`, `ownActivityForeground`, `floatingPillAttached`, `systemWindowVisible`, and mindful-pause deadline independently from transient `rootInActiveWindow` bounces onto FocusUp's own accessibility overlay window.
- **Rationale:** Makes overlay operations idempotent (`updateViewLayout` / in-place content updates when restriction key matches), prevents self-destruction loops without disabling overlay focus/keyboard accessibility (`Back` key & TalkBack traversal remain functional), and stabilizes `ViewRootImpl` / `AppContexts`.

### `ADR-002` — Transactional `SessionTransitionPolicy` in `:core` + `Store` (`FU-002`, `FU-025`, `FU-017`)
- **Context:** Strict Commitment 10s delay lived only inside `FocusScreen` UI; tapping any mode from `ModesScreen` directly aborted running strict sessions via `Store.startModeLocked`. Free Focus / Stopwatch timers also reused `mode_id = "study"`.
- **Decision:** Centralize transition validation in `SessionTransitionPolicy` inside `:core` and enforce it at `Store`'s synchronized transaction boundary (requiring confirmed `strictExitConfirmed` token bound to active `sessionId`, Kids caregiver PIN unlock for Kids Mode changes, and `AllowlistSafetyCheck` against installed packages). Assign distinct non-blocking internal standalone timer identities (`standalone_focus`, `standalone_stopwatch`, `standalone_pomodoro`) unless the user picks a blocking Mode.
- **Rationale:** Guarantees no UI button, tile, widget, or deep-link can bypass Strict Commitment, Kids lock, or lock out devices lacking Kindle/Adobe (`FU-025`).

### `ADR-003` — Build-Level Ad SDK & Manifest Isolation (`FU-003`)
- **Context:** Unconditionally depending on `play-services-ads` and `user-messaging-platform` in `app/build.gradle.kts` merged `AD_ID`, `ACCESS_ADSERVICES_*`, `MobileAdsInitProvider`, `WorkManagerInitializer`, and `DataTransport` wake locks into APKs even when `adult = false`.
- **Decision:** Configure explicit Android build variants (`productFlavors` preserving identical `applicationId = "com.stillfocus.app"` across flavors):
  1. **`adfree` (`isDefault = true`, zero-ads child/family-safe default variant):** Excludes `play-services-ads` & `user-messaging-platform` completely via `monetizedImplementation`, stripping `AD_ID`, `ACCESS_ADSERVICES_*`, `MobileAdsInitProvider`, and `WorkManagerInitializer` cleanly from merged APK/AAB while keeping a unified `RewardedAdController` (`NoOpRewardedAdController` in `adfree`).
  2. **`monetized` (adult-gated hybrid release variant):** Retains `Billing` + `AdMob` + `UMP`, moves `APPLICATION_ID` meta-data into `src/monetized/AndroidManifest.xml`, enforces adult-only UMP consent (`RequestConfiguration.MAX_AD_CONTENT_RATING_G`), configures lazy `BillingClient`, and enforces immediate `onContextSafetyChanged` lockout + `consentInformation.reset()` + `TFCD/TFUA=true` reset upon adult->child transition or consent withdrawal.
- **Rationale:** Preserves one codebase and package identity (`com.stillfocus.app`), proves zero `AD_ID`/`AdServices`/`WorkManager` manifest contamination in `adfree` via merged manifest audit, and prevents premature GMS initialization before verified `18+` user consent.

### `ADR-004` — Forward-Only D1 Migration `0003` & Unified Duration Contract (`FU-018`, `FU-024`)
- **Context:** Android UI offered `360m` / `720m` while `0001_init.sql` & `0002_hardening.sql` restricted `CHECK(minutes BETWEEN 1 AND 180)`.
- **Decision:** Keep `0001_init.sql` and `0002_hardening.sql` untouched (never rewrite applied migrations); add `backend/migrations/0003_duration_contract.sql` safely rebuilding `spends` and `refunds` (`CHECK(minutes BETWEEN 1 AND 720)`) and recreating `spend_debit`/`refund_credit` triggers AFTER data copy so historical credits never double-fire. Align `MAX_SESSION_MINUTES = 720` in `backend/src/index.mjs`, expose contract limits on `/health`, and enforce per-IP (`60/hr`) + per-install (`30/hr`) rate limiting with `allowExternalPlayRefresh = false` on `/spend/status` plus `PLAY_LOOKUP_MIN_INTERVAL_MS = 60_000`.

### `ADR-005` — Ambient Media Foreground Service (`FU-009`) & Background Session Lifecycle (`FU-005`, `FU-010`, `FU-023`)
- **Context:** Ambient audio lived in `MainActivity.onStop()` (`audio.stop()`) and Pomodoro auto-break lived inside `MainActivity` `LaunchedEffect`.
- **Decision:** Introduce `AmbientAudioService` (`foregroundServiceType="mediaPlayback"`) controlled strictly by explicit user audio choice + active session state, with `AudioManager.OnAudioFocusChangeListener` handling calls/interruptions and session-end shutdown. Move Pomodoro break chaining & completion reconciliation into `Store` + `FocusAlarmReceiver` with idempotent transition tokens. Request `POST_NOTIFICATIONS` contextually before/on first focus run and handle `SCHEDULE_EXACT_ALARM` availability honestly.

### `ADR-006` — Process-Scoped `ParentAuthController` & Fresh Action Re-Auth (`FU-040`)
- **Context:** Keeping unlock state locally in `ParentAreaContent` reset it every time Shield subtabs switched, while storing unlock persistently would weaken caregiver lock boundaries across restarts or Kids Mode transitions.
- **Decision:** Introduce `ParentAuthController` owned by `MainActivity` and backed by `ParentSessionPolicy` in `:core`, measuring a 5-minute monotonic `elapsedRealtime()` window across Shield navigation, revoking automatically on expiry, manual lock, Kids Mode activation, child context switch, PIN change/removal, and process restart, and requiring fresh PIN verification (`ParentSensitiveAction`) for `CHANGE_PIN`, `REMOVE_PIN`, `DELETE_ALL_DATA`, and `RESTORE_PARENT_CONFIG`.

### `ADR-007` — Offline-First Account Wipe & Synchronous Keystore Token Recovery (`FU-011`, `FU-026`)
- **Context:** `deleteRemote()` blocked local data erasure offline, while `setRecoveryCode()` wrote to `SecureVault` asynchronously right before `recreate()`.
- **Decision:** Execute `store.clear()` + fresh install-token rotation immediately offline in `Monetization.deleteAllData()`, keeping ONLY an encrypted retry bearer slot in `SecureVault` (`KEY_ENC_PENDING_DELETE`) if `/delete` fails offline. Make `setRecoveryCode()` a `suspend` contract (`RecoveryCodeResult`) that synchronously awaits Keystore verification before swapping state or restarting Activity, and share `parseDomainRuleInput` across `ModesScreen` and browser blocking rules.
