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
  1. **`offlineFree` (zero-ads child/family-safe default verification variant):** Excludes `play-services-ads` & `user-messaging-platform` completely via flavor-scoped `monetizedImplementation`, stripping `AD_ID`, `AdServices`, `MobileAdsInitProvider`, and `WorkManagerInitializer` cleanly from merged APK/AAB while keeping a unified `BillingAndAdsFacade` boundary (`NoOp` in `offlineFree`).
  2. **`monetized` (adult-gated hybrid release variant):**Retains `Billing` + `AdMob` + `UMP`, disables automatic `MobileAdsInitProvider` / `WorkManagerInitializer` cold-launch telemetry until verified 18+ UMP consent (`RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT` / `Monetization`), and enforces strict adult-to-child transition teardown + release-guard (`if child isolation unverified, default offlineFree`).
- **Rationale:** Preserves one codebase and package identity (`com.stillfocus.app`), avoids lying to Play Console about age group `18+` exclusively, proves zero `AD_ID`/DataTransport contamination in child-isolated builds, and prevents unintended ad SDK boot telemetry before age gate clearance.

### `ADR-004` — Forward-Only D1 Migration `0003` & Unified Duration Contract (`FU-018`, `FU-024`)
- **Context:** Android UI offered `360m` / `720m` while `0001_init.sql` & `0002_hardening.sql` restricted `CHECK(minutes BETWEEN 1 AND 180)`.
- **Decision:** Keep `0001_init.sql` and `0002_hardening.sql` untouched (never rewrite applied migrations); add `backend/migrations/0003_duration_contract.sql` rebuilding constrained tables if needed (SQLite `ALTER` via safe table rebuild preserving all existing rows) to support up to `720` minutes overall while distinguishing free offline runs (up to `720m` free timer), rewarded credit spend bounds (`1..180` or `1..720` documented per credit/subscription entitlement cleanly), and adding `checkRateLimit` + bounded Play refresh on `/spend/status`.

### `ADR-005` — Ambient Media Foreground Service (`FU-009`) & Background Session Lifecycle (`FU-005`, `FU-010`, `FU-023`)
- **Context:** Ambient audio lived in `MainActivity.onStop()` (`audio.stop()`) and Pomodoro auto-break lived inside `MainActivity` `LaunchedEffect`.
- **Decision:** Introduce `AmbientAudioService` (`foregroundServiceType="mediaPlayback"`) controlled strictly by explicit user audio choice + active session state, with `AudioManager.OnAudioFocusChangeListener` handling calls/interruptions and session-end shutdown. Move Pomodoro break chaining & completion reconciliation into `Store` + `FocusAlarmReceiver` with idempotent transition tokens. Request `POST_NOTIFICATIONS` contextually before/on first focus run and handle `SCHEDULE_EXACT_ALARM` availability honestly.
