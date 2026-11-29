# Production Launch Blockers — FocusUp V2.1 (`777a9a6`)

**Decision Rule:** Zero items in Section 1 (**P0 Release Blockers**) or critical Section 2 (**P1 Core Trust / Store Policy Defects**) may remain open before internal closed beta, Play Console submission, or production monetization enablement (`AGENTS.md`).

---

## 1. Hard Release Stoppers (`P0` — Cannot Ship Under Any Circumstance)

| Blocker | Location | Concrete Hardware / Manifest Proof | Why It Is Fatal |
|---|---|---|---|
| **`FU-001`** Blocking Overlay 1.2s Self-Destruct Flicker | `FocusAccessibility.kt:251-259, 727-734` | `blocking_flicker_logcat.txt` (`6` teardown loops in `6s`), `chrome_domain_block_logcat.txt`, `brave_domain_block_logcat.txt`, `yt_study_shorts_logcat.txt`, `19a_blocking_overlay.png` | Completely defeats app blocking, browser domain blocking, YouTube Shorts blocking, 5s Mindful Pause, and Kids Mode enforcement with rapid white flashes (`ViewRootImpl: 7`, `AppContexts: 14`). |
| **`FU-002`** Strict Commitment 0-Second Bypass | `Store.kt:754-758`, `ModesScreen.kt:436`, `MainActivity.kt:386-390` | Starting another mode via `Modes` calls `finishActiveModeLocked(complete = false)` without `SessionExitPolicy` 10s check | Users can escape active `Strict` (`Deep Focus`, `Exam`, `Kids`) sessions in 2 taps with zero countdown. |
| **`FU-003`** AdMob `AD_ID` / `AdServices` / `WorkManager` in Child-Capable APK | `app/build.gradle.kts:62-63`, `merged AndroidManifest.xml:85-90, 203-246` | `meminfo_active_blocking.txt:63-66` (`workdb 96 KB`, `datatransport.events 56 KB`), `batterystats.txt:679` (`JobInfoSchedulerService`) while `adult=false` | High risk of Google Play **Families / Data Safety violation**, misleading privacy posture, background wake locks, and unwanted analytics storage. |
| **`FU-004`** Android 16 Restricted Settings & Infinix `POPUP_BLOCK: deny` Onboarding Gap | `BlockScreen.kt:250-281, 603-624` | `cmd appops` (`ACCESS_RESTRICTED_SETTINGS reject`, `POPUP_BLOCK: deny`), `task-2685` (`2 DEAD ConnectionRecords`, `-32s` rebind) | Real users installing off-Play / testers / OEM devices fail silently or get blocked by Android 13–16 Restricted Settings & Transsion XOS hibernation without step-by-step App Info onboarding. |

---

## 2. Critical Launch & Store-Rejection Hazards (`P1` Priority)

1. **`FU-005` Silent Sessions (`POST_NOTIFICATIONS` Never Requested):** Android 16 defaults channel importance to `NONE` (`granted=false`, `active_notifications.txt:2`); users get zero ongoing focus timer or completion notifications.
2. **`FU-006` Primary `Start focusing` CTA Hidden Below Fold (`FocusScreen`):** First impression shows no Start button without scrolling (`03_focus_idle.png`, `12b_dark_focus.png`).
3. **`FU-007` Broken Active Shield Switch (`BlockScreen.kt:204-207`):** Attempting to turn OFF active Shield shows `"Accessibility disclosure / I agree · open settings"` onboarding consent loop (`19_shield_bound.png`).
4. **`FU-009` Audio Dies on Background/Lock (`MainActivity.kt:128-131`):** `onStop()` kills study rain/wind immediately instead of staying alive cleanly in background with audio focus.
5. **`FU-010` Missing Exact Alarm Declaration (`AndroidManifest.xml`, `FocusScheduler.kt:43-51`):** `canScheduleExactAlarms()` is always `false`, causing Doze drift on session finish.
6. **`FU-011` Offline Local Wipe Trap (`MoreScreen.kt:640-647`):** Refuses to wipe user's local SQLite/vault (`store.clear()`) if backend `deleteRemote()` cannot be reached offline.
7. **`FU-013` / `FU-014` / `FU-016` Filter Bypasses:** Instagram Reels deep link missed live; empty YouTube allowlist permits all non-Home videos & permissive 4-char `ytSnippet` leaks; `browserAllowMode` fails open whenever `url_bar` disappears (`ModeEngine.kt:888`).
8. **`FU-015` IME Viewport Crush (`BlockScreen.kt:325-343`, `ui_sw_mid.xml`):** Soft keyboard + persistent `NavigationBar` slices `Save domains` into `[67,1051][653,1110]`, blocking button clicks while typing.
9. **`FU-018` / `FU-024` Backend Contract & Rate-Limit Bugs:** `360`/`720` min Android durations fail `CHECK(minutes BETWEEN 1 AND 180)` on `/spend`; `/spend/status` lacks rate limiting; legal/config placeholders remain unresolved (`privacy.html`, `terms.html`, `wrangler.toml.example`).
10. **`FU-025` `Reading Mode` Accidental Lockout:** Allowlists 3 uninstalled packages (`kindle`, `books`, `adobe`), locking non-safe third-party apps on typical phones without prompting first.
11. **`FU-008` / `FU-021` / `FU-022` High-Visibility UI & Accessibility Deficits:** Cool purple `#ECE6F0` M3 dialogs clash on every modal; `2.0x` font splits `Mode\ns`/`Insigh\nts` & clips charts (`1.3x` hides `Kids / Parent`); Landscape clips Focus bar.
12. **`FU-019` / `FU-020` / `FU-023` / `FU-012` / `FU-017` / `FU-026`:** `192.9 MB` idle PSS + unbounded `ConcurrentHashMap` icon cache; `1,529 ms` debug cold start; background Pomodoro auto-break drop; QS Tile race; Stopwatch/Countdown `"Study Mode"` mislabel; recovery write race.

---

## 3. External & Unverified Pre-Launch Gates

- **`FU-EXT-01` & `FU-EXT-02` (Do Not Execute Until Stage C Fixes Pass):** Production Cloudflare Worker + D1 deployment, Play Console upload keystore + ₹15/month `stillfocus_monthly` verification, live AdMob unit provisioning & `app-ads.txt`, live `privacy.html`/`terms.html` contact resolution, closed testing track (`12` testers / `14` days if required), Accessibility prominent disclosure video review, and Families/Data Safety policy compliance.
- **`FU-UNV-01` (Deferred Hardware Tests):** Post-PIN `Kids Mode` & `Adult 18+ Plus` live screens, `FloatingTimerPill` live drag, live QS Tile & Home Widget clicks, live `TalkBack` traversal, and physical `adb reboot` persistence (`BootReceiver`).
