# FocusUp V2.2 — Feature Status & Launch Matrix

**Statuses:**
- **Implemented / Unit Verified:** Authored, compiled across `adfree` (default) & `monetized` flavors (`lintAdfreeDebug` `0` errors), and verified via `:core:test` (`29/29`), `:app:testAdfreeDebugUnitTest` (`14/14`), `:app:testMonetizedDebugUnitTest` (`14/14`), or backend `node --test` (`10/10`).
- **Implemented / Compiled (Hardware Pending):** Authored & compiled in V2.2 (`versionCode=3`, `versionName=2.2.0`); awaits supervised `Infinix NOTE 50X 5G` post-fix verification (`adb devices -l` detached at Stage C close).
- **Experimental / Compat-Scoped:** Relies on third-party YouTube/Instagram/Facebook/browser UI elements; fail-closed guards + 1-tap full Instagram/Facebook block fallback implemented.
- **Future Scoped:** Group Study Mode (`group_study`) disabled cleanly (`enabled=false`, excluded from 24 built-in count).
- **Blocked (External Setup / Phone Required):** Requires supervised phone reconnect, Cloudflare Worker/D1 deployment, Google Play Console registration, and owner legal placeholders.

---

## 1. Centralized Multi-Mode & Core Features

| Feature | Status | Evidence & Notes | Production Blocker? |
|---|---|---|---|
| Centralized Multi-Mode Engine (24 Local + Group Study Future) | Implemented / Unit Verified | `ModeCatalog` & `ModePolicyEngine` in `core/ModeEngine.kt`, `OverlayLifecycleController`, `SessionTransitionPolicy`, safe allowlist validation (`ModeAndSafetyTest`, `Milestone2CoreTest`, `Milestone5CoreTest`, `Milestone7CoreTest`) | Supervised post-fix `Infinix` live check |
| Custom Modes (`4×2` Color Grid, `48dp+` Swatches, Categorized App Picker, Normalized Domains) | Implemented / Unit Verified | `ModesScreen.kt`, `parseDomainRuleInput`, `AppPickCategory` (`Milestone3CoreTest`, `Milestone5CoreTest`), SQLite v6 `modes` table | Supervised UI check |
| Kids Mode (`adfree` Default Build, Approved Allowlist, Bedtime & School Schedules) | Implemented / Unit Verified | `KidsModeScreen.kt`, `KidsPolicyConfig`, `adfree` merged manifest confirmed `0` Ads/UMP/`AD_ID`/WorkManager | Supervised post-PIN `Infinix` check |
| Parent Area (`PBKDF2`, Lockout, Recovery Key, Biometrics, Persistent `ParentAuthController`) | Implemented / Unit Verified | `SecureVault.kt`, `ParentSessionPolicy` (`Milestone3CoreTest`) retaining 5m subtab auth window + mandatory fresh PIN for `CHANGE_PIN`/`REMOVE_PIN`/`DELETE_ALL_DATA` | Supervised PIN & biometric check |
| Official YouTube Kids Redirect & Guided Setup | Implemented / Unit Verified | `BlockingOverlay.buildKidsYouTubeRedirect` + `YOUTUBE_KIDS_PKG` detection (`ModeAndSafetyTest`) | Live YouTube Kids launch check |
| Focus Timer, Stopwatch, Auto-Pomodoro & `AmbientAudioService` (Media Playback FGS + AudioFocus) | Implemented / Unit Verified | `Standalone` IDs (`FU-017`), `PomodoroCompletionPolicy` in `Store.reconcileExpiredQuietLocked` (`Milestone4CoreTest`), `AmbientAudioService` (`FU-009`), `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM` | Live background completion & Doze check |
| Quick Settings Tile, Floating Timer Pill (Clamp + Hide), DND & Reduce Motion | Implemented / Unit Verified | `FocusQuickTileService.kt` post-commit sync, `FloatingPillBoundsPolicy.clamp()` (`Milestone4CoreTest`), `PillTouchTextView`, `FocusWidgetProvider` `open_tab=1` + Chronometer | Live Tile, Widget & Pill drag check (`FU-UNV-01`) |
| Planner (3-Tab Clean View, Chapters Helper, Localized Timetable, Tasks, Exams, Schedules) | Implemented / Unit Verified | `generateStudyTimetable` with `TimetableReasonType` (`Milestone7CoreTest`), `PlanScreen.kt` 3 sections (`Today` / `Subjects & Schedules` / `Chapters & Timetable`), `48dp` targets | Device persistence check |
| Insights (`NavigationRail`, Interactive Goals/History Rows, Stage 1 Sprout Garden, Heatmap) | Implemented / Unit Verified | `StatsScreen.kt`, `FocusIllustrations.kt`, responsive `NARROW` weekday chart labels, single Settings path | Real device usage-count check |
| Local JSON Backup/Restore + Full EN/HI Parity (`590` Strings, `24` Plurals) + Bounded `6 MB` `LruCache` Icons | Implemented / Unit Verified | `Milestone7AppTest` verifies `590/590` strings & `24/24` plurals parity + `AppIconCache.scaleDimensions`; `MoreScreen` FAQ & Onboarding replay | Phone SAF backup & screenshot diff |

## 2. Content & Web Filters (Fail-Closed & Honest Compatibility)

| Feature | Status | Caveat / Risk |
|---|---|---|
| YouTube Study Mode (`STRUCTURED_META_IDS`, Fail-Closed Empty Allowlist, 1-Tap Starter Channels) | Implemented / Unit Verified | Fails closed (`youtube_no_approved_items`) when allowlist empty; `SEARCH` & word-boundary matching tested in `Milestone5CoreTest`. Live Play Store YouTube UI subject to app updates |
| Browser Study Allowlist & Safe Browsing Categories (O(1) URL Lookup + NTP Fail-Closed) | Implemented / Unit Verified | Always preserves `allowlistMode=true` even when URL bar collapses (`Milestone5CoreTest`, `FocusAccessibility.kt`); performs zero HTTPS MITM or history storage |
| Instagram Reels, YouTube Shorts & Facebook Reels Blocking + Full-App Fallback | Implemented / Experimental | Added `clips_viewer_media_info` / `clips_right_action_bar` / `reels_feed_container` + honest experimental notice & 1-tap full Instagram/Facebook block button (`BlockScreen.kt`) |

## 3. Monetization, Child Safety & Infrastructure

| Feature | Status | Evidence & Notes | Production Blocker? |
|---|---|---|---|
| `adfree` vs `monetized` Flavor Separation + Child / Unknown-Age Lockout | Implemented / Unit Verified | `adfree` excludes Ads/UMP/WorkManager (`0` manifest matches); `monetized` gates behind `ADULT_18_PLUS` + `AdSafetyPolicy` teardown (`Milestone3CoreTest`, `Milestone7CoreTest`) | Play Console Families & Data Safety review |
| Keystore Vault, Offline Delete Queue (`KEY_ENC_PENDING_DELETE`), Play Sub & 18+ Rewarded Ad (+60m) | Implemented / Backend Tested | Offline delete completes locally + retries remotely; `0003_duration_contract.sql` supports `1..720m` + `/spend/status` rate limits (`10/10` Node tests) | Cloudflare deploy, Play Console (`INR 15/mo`) & AdMob setup |
| Release R8 Shrinking & Signed AAB Configuration | Configured / Guarded | `assembleAdfreeRelease` R8 APK builds cleanly (`~2.98 MB` unsigned); `preMonetizedReleaseBuild` guarded by `checkProductionConfig` | Live `API_URL`/AdMob IDs + upload keystore |
