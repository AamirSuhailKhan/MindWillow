# Architecture Decision Log — FocusUp V2.3.0 (`versionCode = 4`)

All architectural decisions from Stage C (`ADR-001`..`ADR-007`) and Stage E (`ADR-008`..`ADR-012`) are recorded below with invariants and security/privacy rationale.

---

### `ADR-001` — Explicit `OverlayLifecycleController` State Machine (`FU-001`, `FU-047`)
- **Decision:** Separate active restricting package, attached overlay key, own Activity foreground state, floating pill state, and system window visibility from transient `rootInActiveWindow` focus bounces onto FocusUp's own `TYPE_ACCESSIBILITY_OVERLAY` window.
- **Rationale:** Keeps blocking overlays stable (`updateViewLayout` in place, 60s sustained verified on V2.3.0) while preserving Back-key and TalkBack accessibility traversal.

### `ADR-002` — Transactional `SessionTransitionPolicy` (`FU-002`, `FU-017`, `FU-025`)
- **Decision:** Centralize transition rules inside `:core` and `Store`'s synchronized boundary, assigning `__focus_timer__`, `__stopwatch__`, and `__break__` for standalone timers and checking `AllowlistSafetyCheck` against installed apps before allowlist sessions.

### `ADR-003` — Flavor-Level SDK & Manifest Isolation (`FU-003a`, `FU-003b`)
- **Decision:** Maintain shared `applicationId = "com.stillfocus.app"` across two product flavors: `adfree` (`isDefault = true`, `ADS_ENABLED = false`, `0` Ads/UMP/`AD_ID`/`WorkManager` components) and `monetized` (`ADS_ENABLED = true`, adult `18+` UMP consent + immediate adult-to-child teardown).

### `ADR-004` — Forward-Only D1 Migration `0003` & Duration Contract (`FU-018`, `FU-024`)
- **Decision:** Rebuild `spends`/`refunds` in `0003_duration_contract.sql` for `CHECK(minutes BETWEEN 1 AND 720)` aligned with `MAX_SESSION_MINUTES = 720` in `backend/src/index.mjs`, plus per-IP (`60/hr`) / per-install (`30/hr`) rate limiting and `PLAY_LOOKUP_MIN_INTERVAL_MS = 60_000`.

### `ADR-005` — Ambient Media Foreground Service & Background Alarms (`FU-005`, `FU-009`, `FU-010`, `FU-023`)
- **Decision:** Run ambient focus audio inside `AmbientAudioService` (`mediaPlayback` FGS + `AudioFocusRequest`) and execute Pomodoro transition & expiration reconciliation inside `Store` + `FocusAlarmReceiver`.

### `ADR-006` — Process-Scoped `ParentAuthController` (`FU-040`)
- **Decision:** Track a 5-minute monotonic `elapsedRealtime()` unlock window across Shield navigation, clearing automatically on timeout, manual lock, Kids Mode activation, child context change, PIN rotation/removal, and process death, with fresh PIN confirmation for `ParentSensitiveAction` (`CHANGE_PIN`, `REMOVE_PIN`, `DELETE_ALL_DATA`, `RESTORE_PARENT_CONFIG`).

### `ADR-007` — Offline-First Wipe & Synchronous Recovery Key Persistence (`FU-011`, `FU-026b`)
- **Decision:** Wipe local SQLite + Keystore immediately offline and retain only encrypted `KEY_ENC_PENDING_DELETE` retry bearer if remote `/delete` fails offline; enforce suspending recovery-code storage before Activity restart.

---

### `ADR-008` — Multi-Window Bounded `BrowserSessionTracker` (`SD-02`, Commit `0fcdedf`)
- **Context:** Chrome's bottom-toolbar tooltips and popup windows became `rootInActiveWindow` with `url_bar` hidden, causing Browser Study Mode to clear `allowlistMode` and block `khanacademy.org`.
- **Decision:** Inspect all accessibility `TYPE_APPLICATION` windows matching the active foreground browser package (`BrowserWindowSnapshot`), distinguish `OWNED_POPUP_OVER_MAIN`, `ADDRESS_ENTRY`, `NEW_TAB`, `TAB_SWITCHER`, `REDIRECT_OR_NAV_CHANGE`, `HIDDEN_TOOLBAR_CACHED` (`DEFAULT_HIDDEN_TOOLBAR_TTL_MS = 10_000L`), `EXTERNAL_APP`, and `UNVERIFIED_CONTENT`, and evaluate access via `evaluateBrowserObservation` without ever trusting any hostname indefinitely.
- **Rationale:** Stops false blocks over Chrome cookies/3-dot popups (`18c_chrome_popup_menu_v230.png`) and scroll-hidden omniboxes (`17b_chrome_scrolled_allow_v230.png`) while still failing closed cleanly on `example.com` (`17d`, `17g`) or unverified pages without private traffic inspection.

### `ADR-009` — Versioned Presets & SQLite `v7` `mode_preset_state` (`SD-04a`, Commits `718b13c`, `321a2ef`)
- **Context:** Legacy upgraded databases (`v5/v6`) held onto stale mode app sets (`Gaming Detox` missing newer installed games), yet blindly overwriting user-edited modes would erase intentional customizations.
- **Decision:** Add SQLite `v7` table `mode_preset_state` plus pure `PresetSyncEngine` in `PresetSyncPolicy.kt` (`appliedVersion`, `customized`, `dismissedVersion`, `excludedApps`). Preserve custom settings (`durationMin`, `strictMode`, `excludedApps`), surface reviewable preset diffs (e.g., newly installed `Gaming Detox` games), sync `mode_preset_state` during backup JSON imports (`321a2ef`), and offer an explicit **"Reset to recommended defaults"** button (`ModesScreen`).

### `ADR-010` — Six-State Truthful `ShieldStatusEvaluator` (`SD-04b`, Commit `718b13c`)
- **Context:** Showing `"Blocking 1 app"` when blocked rules were configured offline/idle without any running session misled users about actual enforcement.
- **Decision:** Model `ShieldStatusEvaluator` in `ShieldHealth.kt` across explicit states (`Protection ready`, `Protection active`, `Protection is turned off`, `Protection paused`, `Next scheduled restriction`, and `Protection interrupted` / limited `Usage Access`), computing both consumer title and active vs standby count strictly from actual bound enforcement state.

### `ADR-011` — Adaptive Window-Width Layout & Three-State Appearance (`SD-11`, `SD-12a`, Commits `59dfb89`, `321a2ef`)
- **Decision:** Compute `rememberAdaptiveLayoutSpec()` in `FocusComponents.kt` (`LocalWindowInfo.current.containerSize` + `ResponsiveLayoutPolicy`) adapting across `320dp..600dp+` and `1.0x..2.0x` font scaling (stacking `Focus / Stopwatch / Pomodoro`, 2-column preset grids, and switching 5 bottom tabs into 4 tabs + adaptive `More` menu `Modes / Focus / Shield / More` when tight), plus migrating legacy boolean theme preferences into `AppearanceMode` (`SYSTEM`, `LIGHT`, `DARK`) applied consistently across `MainActivity` and `BlockingOverlay`.

### `ADR-012` — Mandatory Caregiver Recovery Verification & Rotated Code Confirmation (`SD-12b`, Commit `dc729a9`)
- **Decision:** Require explicit offline backup confirmation (checkbox + exact last-4 character match + `Copy` button + Strong Biometric opt-in) inside `RecoveryBackupDialog`, and always present `"PIN Reset · Save New Recovery Code"` when rotating a PIN via recovery code instead of dropping the new backup secret.
