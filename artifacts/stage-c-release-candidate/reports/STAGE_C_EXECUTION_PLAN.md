# Stage C Execution Plan — FocusUp V2.2 Release Candidate

**Baseline:** `777a9a6` (`baseline-v2.1-777a9a6`) | **Target:** `versionCode=3`, `versionName="2.2.0"` (preserving package `com.stillfocus.app` & signing identity) | **Budget Spent:** `INR 0 / 2,500`

---

## Milestone Roadmap & Commit Sequence

1. **Milestone 1 — Baseline & Regression Infrastructure**
   - Preserve `777a9a6` via tag `baseline-v2.1-777a9a6` and archived APK (`17FCC456...01F5`).
   - Establish `STAGE_C_ISSUE_RESOLUTION_MATRIX.md` tracking all `52` baseline items (`FU-001`..`FU-048`, `FU-EXT-01..02`, `FU-PLAT-01`, `FU-UNV-01`) + newly discovered defects using strict evidence statuses (`OPEN`, `FIX IMPLEMENTED`, `UNIT VERIFIED`, `INSTRUMENTATION VERIFIED`, `DEVICE VERIFIED`, `EXTERNAL BLOCKER`, `PLATFORM LIMITATION`, `UNVERIFIED`).
   - Add test infrastructure (`core` pure tests, `app` Robolectric/AndroidX SQLite & Compose UI tests, manifest audit checks, `backend` extended boundary tests).

2. **Milestone 2 — Core Blocking & Session Authorization (`FU-001`, `FU-002`, `FU-004`, `FU-007`, `FU-025`, `FU-047`)**
   - Build dedicated `OverlayLifecycleController` separating active foreground app, own Activity, overlay window, floating pill, system UI, and unknown windows; eliminate 1.2s self-destruct flicker & stabilize mindful pause (`FU-001`, `FU-047`).
   - Centralize `SessionTransitionPolicy` in `core` + `Store` transaction boundary so `Modes` tiles, library, `Focus`, `Stopwatch`, `Pomodoro`, `QuickTile`, `Widget`, notifications, and schedules obey Strict 10s exit and Kids PIN gates consistently (`FU-002`).
   - Validate allowlists against installed packages before mode activation + clear review sheet (`FU-025`).
   - Create `ShieldHealthModel` + repair active Shield switch + honest Android 13–16 Restricted Settings / Infinix OEM guidance (`FU-004`, `FU-007`).

3. **Milestone 3 — Child Privacy, Monetization & Backend Security (`FU-003`, `FU-011`, `FU-018`, `FU-024`, `FU-026`, `FU-040`)**
   - Resolve `FU-003` honestly via `internalFree` (zero `play-services-ads`, `AD_ID`, `AdServices`, `WorkManagerInitializer`, `DataTransport`) vs `monetized` product flavor/config OR strict manifest & lazy-SDK isolation verified via merged-manifest & runtime checks, preserving single coherent codebase and neutral age/18+ gating.
   - Hoist lifecycle-aware expiring `ParentAuthorizationController` (`FU-040`).
   - Decouple local offline data wipe from remote deletion retry queue (`FU-011`); await synchronous verified `SecureVault` writes cleanly without Keystore plaintext fallback (`FU-026`).
   - Add forward D1 migration `0003_duration_720.sql` + Worker duration contract (`1..720` distinguishing free vs credit cap) + `/spend/status` rate limit & extended Node regression suite (`FU-018`, `FU-024`).

4. **Milestone 4 — Timer, Background Reliability & System Integration (`FU-005`, `FU-009`, `FU-010`, `FU-012`, `FU-017`, `FU-023`, `FU-042`, `FU-044`)**
   - Separate standalone Focus / Stopwatch / Pomodoro / Mode session identities (`FU-017`); move Pomodoro auto-break & idempotent completion transitions into `Store` / alarms (`FU-023`).
   - Request `POST_NOTIFICATIONS` contextually + add live chronometer ongoing focus notification + completion notifications (`FU-005`).
   - Evaluate `SCHEDULE_EXACT_ALARM` cleanly with denied/revoked fallback (`FU-010`).
   - Move user-initiated ambient soundscapes into a dedicated Foreground Media Playback Service with `AudioFocusRequest` (`FU-009`).
   - Fix `FocusQuickTileService` async state sync (`FU-012`), `FocusWidgetProvider` `open_tab=1` routing (`FU-042`), and `FloatingTimerPill` bounds/`performClick()` (`FU-044`).

5. **Milestone 5 — Content Filtering & Mode Reliability (`FU-013`, `FU-014`, `FU-016`, `FU-026`, `FU-041`, `FU-048`)**
   - YouTube Study: fail closed / require setup or curated preset when allowlist empty; replace 4-char full-snippet substring checks with explicit `PLAYER_VIEW_IDS` (`owner_text`, `channel_header`, `video_title`) + clear unrecognized/unsupported state (`FU-014`).
   - Browser Study: unify `normalizeDomainRule` + `hostMatches` everywhere (`FU-026`); preserve fail-closed allowlist context during collapsed omnibox/scroll + safe chrome/brave handling (`FU-016`).
   - Shorts & Reels: conservative compatibility handling + clean disabling/clarifying unsupported Instagram/Facebook Reels controls unless version-verified (`FU-013`).
   - Expand regional gaming/social/reading presets + full searchable categorized App Picker (`FU-041`, `FU-048`).
   - Regression-verify all 24 active local modes (`group_study` excluded as future preview).

6. **Milestone 6 — FocusUp Signature UI/UX Refinement & Bilingual Accessibility (`FU-006`, `FU-008`, `FU-015`, `FU-021`, `FU-022`, `FU-027`..`FU-039`, `FU-043`)**
   - Complete Material 3 `surfaceContainerLowest..Highest` Organic Sanctuary tokens in Light & Dark (`FU-008`), sleek organic duration slider + visible disabled contrasts (`FU-037`), >=`48dp` interactive targets (`FU-038`), `NavigationRail` responsive landscape (`FU-022`), IME bottom-bar hide (`FU-015`).
   - Polish Modes tiles & `"All 24 Modes"` copy (`FU-027`, `FU-028`), Focus above-the-fold CTA & Strict subtitle (`FU-006`, `FU-029`), Shield non-clipped subtabs & live `Schedules` destination + everyday language (`FU-030`, `FU-031`, `FU-039`), calm Plan journal vs secondary tabs (`FU-033`), single Insights/More settings flow + expressive Seed Garden (`FU-031`, `FU-032`, `FU-034`), friendly Kids screen & clean More About/FAQ/Onboarding replay (`FU-043`).
   - Eliminate all Hindi leaks & `<plurals>` omissions (`FU-035`, `FU-036`) and verify `1.0x..2.0x` scaling (`FU-021`).

7. **Milestone 7 — Performance, Lint, Tests, Emulator & Hardware Verification (`FU-019`, `FU-020`, `FU-045`, `FU-046`, `FU-UNV-01`)**
   - Bounded density-aware `LruCache` icons (`FU-019`), startup profile & initialization cleanup (`FU-020`), prune dead resources & review dependencies (`FU-045`), update docs (`FU-046`), run full JVM/Instrumentation/AndroidX/Compose/Node suites + emulator + supervised physical Infinix acceptance tests.

8. **Milestone 8 — Production Preparation & Release Candidate Sign-Off (`FU-EXT-01..02`)**
   - Prepare Play Store target SDK / Accessibility / Families / Data Safety templates & update `README.md`, `DESIGN.md`, `docs/*`, and all 15 final Stage C reports cleanly with `0` fabricated claims.
