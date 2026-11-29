# Master Device Issue Tracker — FocusUp V2.1 (`777a9a6`)

All findings below are strictly grounded in observed hardware screenshots, UI XML dumps, `adb logcat` / `dumpsys` output, Gradle/Node test output, Lint XML, and source inspection at commit `777a9a6`. Every issue contains all 12 mandatory tracking fields.

---

### `FU-001` — Live Blocking Overlay 1.2s Self-Destruct Flicker Loop
- **Severity:** `P0`
- **Affected feature:** App Blocking, YouTube Study/Shorts Filtering, Browser Domain Blocking, 5s Mindful Pause (`FocusAccessibility`, `BlockingOverlay`)
- **Actual problem:** When FocusUp attaches its blocking overlay over a restricted app (`com.JindoBlu.FourPlayers`, `Chrome example.org`, `Brave example.org`, `YouTube Shorts`), the overlay stays up ~100–950 ms, then tears itself down (`SurfaceFlinger onHandleDestroyed`), exposing the restricted app/site before attaching a new window ~200 ms later in an endless loop.
- **Expected behavior:** Once attached over a blocked app or URL, `BlockingOverlay` remains solid and interactive until the user taps `Return home`, `Open settings`, `Emergency` (if allowed), or the mode expires.
- **Reproduction steps:** 1) Enable FocusUp Accessibility service. 2) Block `1 2 3 4 Player Games` (`Blocked (1)`). 3) Start `YouTube Study Mode` (or `Study Mode`). 4) Launch `com.JindoBlu.FourPlayers` or `example.org` in Chrome/Brave while blocked. 5) Observe `logcat` `WindowManager` focus flip every ~1 s.
- **Screenshot / log evidence:** `artifacts/full-device-audit/logs/blocking_flicker_logcat.txt` (`20:37:00.601 -> 20:37:06.729`: 6 consecutive attach/destroy cycles), `chrome_domain_block_logcat.txt`, `brave_domain_block_logcat.txt`, `yt_study_shorts_logcat.txt`, `artifacts/full-device-audit/baseline/screenshots/19a_blocking_overlay.png` (mid-transition white flash frame `35,585 B`).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/FocusAccessibility.kt:251-259`, `FocusAccessibility.kt:727-734`
- **Root cause:** `attachOverlay` adds `TYPE_ACCESSIBILITY_OVERLAY` without `FLAG_NOT_FOCUSABLE` so the overlay captures window focus. Subsequently, `ACTIVE_TICK_MS` (`1200ms`) or `stateCollector` invokes `evaluate()`, which reads `rootInActiveWindow?.packageName == "com.stillfocus.app"` and hits `if (pkg == packageName ... ) { removeOverlay(); removeFloatingPill(); return }` (`FocusAccessibility.kt:255`), destroying its own overlay.
- **User impact:** Complete functional bypass (users tap underlying app/video during 200 ms gaps), violent strobe flashing, Mindful Pause 5s countdown aborted before 0, high CPU/SurfaceFlinger/battery churn (`ViewRootImpl: 7` in `meminfo_active_blocking.txt`).
- **Recommended solution:** Track active overlay window token/visibility explicitly (`overlayHandles != null`) instead of relying blindly on `rootInActiveWindow` when `pkg == packageName`; only call `removeOverlay()` when `MainActivity` is genuinely resumed foreground OR check `rootInActiveWindow?.windowId` / maintain last non-overlay foreground package + `onAccessibilityEvent` window tracking; inspect `TYPE_WINDOWS_CHANGED` / `AccessibilityWindowInfo` or add foreground check on `ActivityManager`/overlay view detachment.
- **Verification status:** Verified failing on physical Infinix NOTE 50X 5G (`Android 16`).

---

### `FU-002` — Instant 0-Second Bypass of Strict Commitment Mode via Modes Home
- **Severity:** `P0`
- **Affected feature:** Strict Commitment Mode (`strictMode`, `SessionExitPolicy`)
- **Actual problem:** Starting any non-strict mode from `Modes` silently terminates an active strict session immediately with zero 10-second countdown delay.
- **Expected behavior:** While `snap.isStrictActive()` is true (or Kids locked), activating another mode must require the `STRICT_EXIT_DELAY_MS` (`10s`) confirmation gate (or remain blocked until session ends).
- **Reproduction steps:** 1) Start a 90m `Deep Focus Mode` (`strictMode=true`) or Focus session with Strict enabled. 2) Tap `Modes` bottom tab -> tap `Study Mode` tile. 3) Active session ends silently (`complete = false`) in 0s.
- **Screenshot / log evidence:** Observed via code path tracing alongside `18g_strict_end_dialog.png` and `18k_study_mode_active_modes.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/Store.kt:754-758`, `app/src/main/java/com/stillfocus/app/ui/screens/ModesScreen.kt:436`, `app/src/main/java/com/stillfocus/app/MainActivity.kt:386-390`
- **Root cause:** `startModeLocked` unconditionally calls `finishActiveModeLocked(complete = false)` whenever an active session row exists, and `ModesScreen` triggers `onActivateMode` directly without checking `snap.isStrictActive()`.
- **User impact:** Defeats the core promise of Strict Commitment Mode in two taps.
- **Recommended solution:** Guard `ModesScreen` activation (`onActivate`, `onActivateMode`, quick Study CTA) when `snap.isSessionActive()`: prompt confirmation, and enforce the 10-second countdown dialog if `snap.isStrictActive()`; also enforce check inside `Store.startModeLocked` unless explicitly confirmed.
- **Verification status:** Verified in source inspection (`777a9a6`).

---

### `FU-003` — Transitive AdMob `AD_ID`, `AdServices`, `MobileAdsInitProvider` & `WorkManager` Merged Into Child-Capable APK
- **Severity:** `P0` (Google Play Families / Privacy Compliance)
- **Affected feature:** APK Manifest, Child Isolation, Storage/Background footprint
- **Actual problem:** Merged manifest injects `com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS`, `MobileAdsInitProvider`, and `WorkManagerInitializer`. On-device execution creates `androidx.work.workdb` (`96 KB`), `com.google.android.datatransport.events` (`56 KB`), and schedules `JobInfoSchedulerService` wake-locks even when `adult=false` and zero ads were shown.
- **Expected behavior:** Child/offline builds or non-adult sessions must not expose Families-prohibited `AD_ID` collection, auto-init providers, or spurious WorkManager/DataTransport telemetry DBs/jobs unless explicitly initialized under confirmed 18+ consent, OR `AD_ID`/`AdServices`/`MobileAdsInitProvider` should be controlled/audited against target audience (`18+` vs Families).
- **Reproduction steps:** Build `:app:processDebugMainManifest` or inspect `dumpsys meminfo com.stillfocus.app` and `dumpsys batterystats` after clean offline install (`adult=false`).
- **Screenshot / log evidence:** `artifacts/full-device-audit/logs/meminfo_active_blocking.txt:63-66` (`workdb 96`, `datatransport.events 56`), `batterystats.txt:679`, `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml:85-90, 203-246`.
- **Relevant source file & line:** `app/build.gradle.kts:62-63`, `app/src/main/AndroidManifest.xml:55-57`, `merged AndroidManifest.xml:85-90, 203-246`
- **Root cause:** `play-services-ads:24.7.0` and `user-messaging-platform:3.2.0` ship manifest providers (`MobileAdsInitProvider`, `WorkManagerInitializer`) and ad-ID/AdServices permissions unconditionally into merged manifest.
- **User impact:** High risk of Google Play Families policy rejection / Data Safety mismatch if target audience includes under-13/families, plus wasted battery/RAM.
- **Recommended solution:** Either strictly scope Play Console target audience to 18+ with neutral Kids Mode tool disclosures AND disable auto `WorkManagerInitializer` / `MobileAdsInitProvider` lazy-init via `tools:node="remove"` (`MobileAds.initialize` is already manual in `Monetization.kt:516`), or separate ad-free Play Families flavor without `play-services-ads` & `AD_ID`.
- **Verification status:** Verified in merged manifest & device `meminfo`/`batterystats`.

---

### `FU-004` — Android 16 `ACCESS_RESTRICTED_SETTINGS` & Infinix `POPUP_BLOCK: deny` Onboarding Failures
- **Severity:** `P0`
- **Affected feature:** Permission Onboarding, Background Accessibility Reliability
- **Actual problem:** Sideloaded APK exhibits `ACCESS_RESTRICTED_SETTINGS: default; rejectTime=...` and Infinix `POPUP_BLOCK: deny` in `cmd appops`, causing `FocusAccessibility` enablement to fail/drop until user finds App Info -> "Allow restricted settings" and Infinix Auto-Start/Popup/Unrestricted Battery settings; system also rebound `FocusAccessibility` (`ServiceRecord createTime=-32s`, 2 `DEAD` records in `dumpsys activity services`).
- **Expected behavior:** Clear in-app guided steps for Android 13–16 Restricted Settings and OEM background/popup restrictions, plus verification helper and graceful degradation.
- **Reproduction steps:** Sideload APK (`adb install -r`), tap `I agree · open settings` on `Accessibility disclosure`, inspect `cmd appops get com.stillfocus.app` & `dumpsys activity services`.
- **Screenshot / log evidence:** Step 2430 `appops` output, `19_shield_bound.png` (`Keep blocking reliable on INFINIX`), `task-2685` (`2 DEAD ConnectionRecords`).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/BlockScreen.kt:250-281, 603-624`
- **Root cause:** Android 13+ blocks `BIND_ACCESSIBILITY_SERVICE` for sideloaded APKs (`installerPackageName=null`) unless Restricted Settings is explicitly allowed; Infinix XOS defaults `POPUP_BLOCK: deny` and aggressive `Usf_Hiber` freezing.
- **User impact:** Non-technical users see "Restricted setting / unavailable" or silent service death on Infinix/Xiaomi/Realme devices.
- **Recommended solution:** Add a clear Android 13+ "Allow restricted settings" visual help card inside `Accessibility disclosure` + button to open App Info (`ACTION_APPLICATION_DETAILS_SETTINGS`), plus OEM battery/autostart checklist link in `More` and `Shield`.
- **Verification status:** Verified on physical Infinix NOTE 50X 5G.

---

### `FU-005` — `POST_NOTIFICATIONS` Never Requested (`importance=NONE`) & Missing Ongoing Focus Notification
- **Severity:** `P1`
- **Affected feature:** Focus Session Notifications (`FocusScheduler`, `MainActivity`)
- **Actual problem:** `com.stillfocus.app` has `POST_NOTIFICATIONS: granted=false` and OS notification channel importance `NONE`; runtime permission dialog is never requested anywhere in the app, and no active timer notification is displayed while a focus session runs.
- **Expected behavior:** Prompt for `POST_NOTIFICATIONS` contextually when starting the first session (or during onboarding) on Android 13+, and display a live chronometer/ongoing notification (`Pause` / `Open`) during active sessions alongside reliable completion alerts.
- **Reproduction steps:** Install on Android 16, start focus session, let finish -> zero notification delivered; check `dumpsys notification` and `dumpsys package com.stillfocus.app`.
- **Screenshot / log evidence:** `artifacts/full-device-audit/logs/active_notifications.txt:2` (`com.stillfocus.app (10116) importance=NONE userSet=false`), step 2434 (`POST_NOTIFICATIONS: granted=false`).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/FocusScheduler.kt:59-84`, `app/src/main/java/com/stillfocus/app/MainActivity.kt:101-140`
- **Root cause:** `ActivityResultContracts.RequestPermission` for `Manifest.permission.POST_NOTIFICATIONS` is completely absent from `MainActivity.kt` and all screens.
- **User impact:** Silent completion when app is backgrounded; no lockscreen/status-bar timer feedback.
- **Recommended solution:** Add `rememberLauncherForActivityResult(RequestPermission())` triggered gently upon first session activation or notification CTA, and add ongoing session notification builder + cancel on session end.
- **Verification status:** Verified on physical device & source.

---

### `FU-006` — `Start focusing` CTA Pushed Completely Below Fold on Idle `Focus` Screen
- **Severity:** `P1`
- **Affected feature:** `Focus` Screen Primary Conversion Flow (`FocusScreen`)
- **Actual problem:** When Blocking isn't active, the tall honey `"Enable blocking to protect your session"` card sits above the `Focus | Stopwatch | Pomodoro` selector and `FocusRing`, pushing the primary `Start focusing` CTA completely off the bottom of the 720×1600 screen in both Light and Dark themes.
- **Expected behavior:** Primary focus timer, quick controls, and `▶ Start focusing` CTA are visible above the fold on initial visit, matching Direction A Stitch composition.
- **Reproduction steps:** Launch FocusUp without accessibility enabled -> tap `Focus` tab.
- **Screenshot / log evidence:** `03_focus_idle.png`, `12b_dark_focus.png`, `13b_hi_light_focus.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/FocusScreen.kt:165-185, 332-380`, `app/src/main/java/com/stillfocus/app/ui/components/FocusComponents.kt:443`
- **Root cause:** Unconditional vertical `BotanicalCard` banner (~140dp) + 236dp `FocusRing` + segmented bar + 2-row duration chips exceed ~720dp height before reaching the settings card & CTA.
- **User impact:** High first-impression friction; users may wonder where the Start button is.
- **Recommended solution:** Compact the `"Enable blocking"` prompt into a slim 1-line actionable pill or banner below the primary CTA, tighten `FocusRing` card padding / 200dp ring size, and surface `Subject / Sound / Strict + Start focusing` above the fold.
- **Verification status:** Verified visually on physical device (`03`, `12b`, `13b`).

---

### `FU-007` — Toggling Active `Protection is active` Switch Opens Accessibility Disclosure Instead of Pausing/Disabling
- **Severity:** `P1`
- **Affected feature:** `Digital Shield` Master Switch (`BlockScreen`)
- **Actual problem:** When `permitted == true`, `Protection is active` shows an enabled Material Switch; tapping the switch (`true -> false`) pops up `"Accessibility disclosure — FocusUp uses Android accessibility events... I agree · open settings"` instead of opening Accessibility settings directly or pausing Shield.
- **Expected behavior:** Tapping an active toggle should cleanly guide to turn off the service in Accessibility Settings (or offer a clear Shield pause confirmation), never re-show onboarding consent phrasing (`"I agree"`).
- **Reproduction steps:** 1) Enable FocusAccessibility. 2) Open `Shield` tab -> tap the green `Switch` on `Protection is active`.
- **Screenshot / log evidence:** `19_shield_bound.png` & step 2449 `ui_kids_parent_now.xml` (`Accessibility disclosure / I agree · open settings`).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/BlockScreen.kt:204-207`
- **Root cause:** `Switch(checked = true, onCheckedChange = { showDisclosure = true })` reuses the onboarding disclosure dialog flag for turning OFF an already-permitted service.
- **User impact:** Confusing UX loop making users feel forced to re-consent when trying to turn blocking off.
- **Recommended solution:** Show a clear "Manage Accessibility Protection" dialog with "Open Accessibility Settings to turn off" (or local Shield pause) when `checked == true`.
- **Verification status:** Verified on physical device & source.

---

### `FU-008` — Cool Lilac Material 3 Dialog Surfaces Clash With Warm Cream Organic Sanctuary Palette
- **Severity:** `P1`
- **Affected feature:** All `AlertDialog` and M3 container surfaces (`Theme.kt`)
- **Actual problem:** Every modal dialog (`New custom mode`, `Customize Mode`, `Subject`, `Ambient sound`, `Add task`, `Strict exit`, `App picker`) renders with M3's default cool lavender-grey `#ECE6F0` / dark purple surface instead of warm Ivory `#FFFEFC` or Night Surface `#182921`.
- **Expected behavior:** All dialogs harmonize with Warm Cream / Pure Ivory in Light theme and Night Surface / Elevated in Dark theme.
- **Reproduction steps:** Open any dialog (`Subject`, `+ Add task`, `New custom mode`, `Modes -> Customize`).
- **Screenshot / log evidence:** `02c_custom_mode_dialog.png`, `03d_focus_subject_picker.png`, `03e_focus_sound_picker.png`, `07b_plan_add_task_dialog.png`, `18a`, `18b`, `18g`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/theme/Theme.kt:105-157`
- **Root cause:** Compose M3 `lightColorScheme(...)` and `darkColorScheme(...)` leave `surfaceContainerLowest`..`surfaceContainerHighest` unset, falling back to Material 3 baseline purple tokens (`#ECE6F0`).
- **User impact:** Jarring visual inconsistency across every modal flow.
- **Recommended solution:** Explicitly populate `surfaceContainerLowest`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, and `surfaceContainerHighest` in both `LightColors` (`#FFFEFC`, `#F8F7F2`, `#F2EFE9`...) and `DarkColors` (`#102019`, `#182921`, `#21362C`...).
- **Verification status:** Verified on physical device & source (`Theme.kt:105-157`).

---

### `FU-009` — Ambient Study Audio Stops Immediately Upon Leaving Foreground or Locking Screen
- **Severity:** `P1`
- **Affected feature:** Offline Ambient Soundscapes (`AmbientAudio`, `MainActivity`)
- **Actual problem:** `MainActivity.onStop()` unconditionally calls `audio.stop()`. Switching to a permitted study app (YouTube Study, Kindle, PDF) or pressing the power button kills the ambient sound. Also lacks `AudioFocusRequest` handling if a phone call or study video plays.
- **Expected behavior:** Ambient audio continues playing seamlessly during an active session across screen lock/app switches (optionally managed via a lightweight foreground media/focus notification service with Play/Pause toggle) and ducks/pauses on phone calls.
- **Reproduction steps:** Start a session -> choose `Soft rain` -> press Home or lock screen -> audio halts instantly.
- **Screenshot / log evidence:** Confirmed in `MainActivity.kt:128-131` and `AmbientAudio.kt:24-122`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/MainActivity.kt:128-131`, `app/src/main/java/com/stillfocus/app/AmbientAudio.kt:33-108`
- **Root cause:** `AmbientAudio` lives purely inside `MainActivity` UI lifecycle (`onStop -> audio.stop()`) with no background Service or `AudioManager.OnAudioFocusChangeListener`.
- **User impact:** Cannot listen to Rain/Wind/Brown Noise while studying in another app or with screen off.
- **Recommended solution:** Move `AmbientAudio` playback into a dedicated lightweight foreground service tied to active session state + `AudioFocusRequest` + notification toggle, or clearly auto-resume/label only after fixing background support.
- **Verification status:** Verified in source inspection.

---

### `FU-010` — No Exact Alarm Permission Declared -> Session Completion Alarms Delayed by Doze
- **Severity:** `P1`
- **Affected feature:** Background Session Completion (`FocusScheduler`, `FocusAlarmReceiver`)
- **Actual problem:** `FocusScheduler.scheduleCompletion` checks `am.canScheduleExactAlarms()` on Android 12+, which always returns `false` because neither `SCHEDULE_EXACT_ALARM` nor `USE_EXACT_ALARM` appears in `AndroidManifest.xml`. All completion alarms fall back to `setAndAllowWhileIdle()`.
- **Expected behavior:** Focus timers notify and reconcile reliably on-time at completion even in idle/Doze state.
- **Reproduction steps:** Inspect `AndroidManifest.xml:4-12` and `FocusScheduler.kt:43-51`.
- **Screenshot / log evidence:** Confirmed in `AndroidManifest.xml:4-12`, `FocusScheduler.kt:43-51`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/FocusScheduler.kt:43-51`, `app/src/main/AndroidManifest.xml:4-12`
- **Root cause:** Missing `SCHEDULE_EXACT_ALARM` permission declaration + optional Settings CTA if denied on Android 14+.
- **User impact:** Focus/Pomodoro completion notifications and post-session blocking release can slip by several minutes under Doze.
- **Recommended solution:** Declare `<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />` (appropriate for user-initiated focus alarms) or an ongoing foreground timer service for active sessions, with Settings fallback if revoked.
- **Verification status:** Verified in source inspection.

---

### `FU-011` — Offline Local Data Deletion Blocked When Remote Backend Is Set But Unreachable
- **Severity:** `P1`
- **Affected feature:** Delete Local & Remote Data (`MoreScreen`, `Monetization`)
- **Actual problem:** When `API_URL` is configured (production release) and the user is offline or backend fails, `MoreScreen.kt:641` checks `if (money.deleteRemote()) { store.clear() }` — refusing to wipe local SQLite/prefs/vault!
- **Expected behavior:** Users can always erase all local data offline immediately (`store.clear()`) with an option/queued retry or explicit prompt for remote deletion when online.
- **Reproduction steps:** Inspect `MoreScreen.kt:638-648` and `Monetization.kt:625-651`.
- **Screenshot / log evidence:** Confirmed in `MoreScreen.kt:638-648`, `Monetization.kt:625-636`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/MoreScreen.kt:640-647`, `app/src/main/java/com/stillfocus/app/Monetization.kt:625-651`
- **Root cause:** Synchronous coupled `if (money.deleteRemote()) store.clear()` gate requires HTTPS success before clearing local database.
- **User impact:** Offline user or user on flaky network is blocked from deleting their own local study/focus history and Parent setup.
- **Recommended solution:** Offer "Delete local data now" fallback (or store pending remote revocation/warn cleanly after clearing local store) while clarifying Play subscription cancellation happens in Play Store.
- **Verification status:** Verified in source inspection.

---

### `FU-012` — Quick Settings Tile State Synchronization Race After Tap
- **Severity:** `P1`
- **Affected feature:** Android Quick Settings Tile (`FocusQuickTileService`)
- **Actual problem:** `onClick()` dispatches `store.startModeAsync(...)` or `store.finishActiveModeAsync(...)` asynchronously on `ioScope` and immediately executes `syncTileState()` on the main thread, reading the stale pre-update `store.snapshot.value`.
- **Expected behavior:** Quick Tile cleanly awaits update or sets expected target state cleanly before `tile.updateTile()`, and shows localized mode/status (`"Start 50m Study"` when idle rather than `"Start"`).
- **Reproduction steps:** Inspect `FocusQuickTileService.kt:29-51, 113`.
- **Screenshot / log evidence:** Confirmed in `FocusQuickTileService.kt:29-51, 113` (and `dumpsys` tile registration check).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/FocusQuickTileService.kt:30-50, 110-115`
- **Root cause:** Fire-and-forget coroutine launch (`startModeAsync`) followed immediately by synchronous `syncTileState()` reading unchanged `StateFlow`.
- **User impact:** Quick Settings tile remains dimmed or active until panel closes/reopens (`onStartListening`).
- **Recommended solution:** Execute `startModeLocked` / `finishActiveModeLocked` in a coroutine or `Executors.newSingleThreadExecutor()` and invoke `syncTileState()` on completion on main thread, plus request `TileService.requestListeningState` from `Store.emitSnapshot()`.
- **Verification status:** Verified in source inspection.

---

### `FU-013` — `Block Reels & Shorts` Missed Instagram Reels Deep Link (`com.instagram.android`)
- **Severity:** `P1`
- **Affected feature:** Reels & Shorts Experimental Filter (`Rules.kt`, `FocusAccessibility`)
- **Actual problem:** With `shorts=true` (`Block Reels & Shorts` toggled ON) and active `YouTube Study Mode` running, launching `https://www.instagram.com/reels/` (`UrlHandlerActivity -> InstagramMainActivity`) produced 0 `BlockingOverlay` attaches over a 3s observation window, whereas `YouTube Shorts` did fire (then hit `FU-001`).
- **Expected behavior:** Opening Reels in Instagram triggers `BLOCK_REELS` cleanly (or feature is clearly scoped/hidden if heuristic view IDs don't match live Play Store Instagram).
- **Reproduction steps:** Enable FocusAccessibility -> Enable `Block Reels & Shorts` -> start session -> open `https://www.instagram.com/reels/`.
- **Screenshot / log evidence:** `steps/2577/output.txt:67-95` (`UrlHandlerActivity -> InstagramMainActivity`, zero `Window{... com.stillfocus.app}` overlays).
- **Relevant source file & line:** `core/src/main/kotlin/com/stillfocus/core/Rules.kt:139-157`, `app/src/main/java/com/stillfocus/app/FocusAccessibility.kt:300`
- **Root cause:** Modern Play Store Instagram `InstagramMainActivity` Reels / `UrlHandlerActivity` screen either uses obfuscated/updated resource IDs outside `INSTAGRAM_REEL_IDS` (`clips_viewer_view_pager`, `clips_viewer_root`, `clips_video_container`, `clips_swipe_refresh_container`) or nests them past `maxNodes = 180` (`scanNodes`), or `youtube_study` did not enable `blockReels` unless `legacyShortsEnabled` triggers via `selectiveFeatureAuthorized` (`reelsRequested` was true, confirming detection IDs missed!).
- **User impact:** Users relying on `Reels-Free Mode` or `Block Reels & Shorts` get unblocked Instagram Reels.
- **Recommended solution:** Capture live Instagram Reels view-ID tree on Play Store IG build (`debug/audit`), update ID matchers + contentDesc/tab cues, or hide/disable unverified Reels claims prior to release per `docs/TEST_PLAN.md` Rule #29.
- **Verification status:** Verified failing on physical Infinix NOTE 50X 5G (`com.instagram.android`).

---

### `FU-014` — Empty YouTube Study Allowlist Permits All Regular Videos & Weak Substring Allowlist Matching
- **Severity:** `P1`
- **Affected feature:** YouTube Study Mode (`YouTubeAccessibilityRegistry`, `BlockScreen`)
- **Actual problem:** When no study channels/videos are added (`youtubeItems.isEmpty()`, the default state in `06c_shield_yt_study.png`), `evaluateYouTubeScreen` returns `null` (completely unrestricted) on `WATCH_VIDEO` and `CHANNEL_OR_PLAYLIST`. `SEARCH` also always returns `null`. When items exist, matching checks only `cleanHandle.length >= 4 && cleanHandle in normalizedScreen`, allowing any video whose comments preview/title/description mentions a 4+ letter keyword (e.g. `"ncert"`, `"khan"`) to bypass.
- **Expected behavior:** Default `YouTube Study Mode` should either ship with clear opt-in curated defaults / prompt user when empty, constrain matching closer to `owner_text` / channel header / `video_title` nodes rather than full concatenated `ytSnippet`, and clarify Search limitations.
- **Reproduction steps:** Inspect `YouTubeAndBrowser.kt:180-223` and `06c_shield_yt_study.png`.
- **Screenshot / log evidence:** Confirmed in `core/src/main/kotlin/com/stillfocus/core/YouTubeAndBrowser.kt:180-223` and `FocusAccessibility.kt:319-324`.
- **Relevant source file & line:** `core/src/main/kotlin/com/stillfocus/core/YouTubeAndBrowser.kt:180-223`, `app/src/main/java/com/stillfocus/app/FocusAccessibility.kt:319-324`
- **Root cause:** `if (approvedItems.isEmpty()) return null` + indiscriminate `ytSnippet` collection of all node text/desc up to 350 chars.
- **User impact:** Default 1-tap `YouTube Study Mode` fails to filter non-study videos cleanly; loose text snippet match allows false-positive allowlist hits.
- **Recommended solution:** Pre-check/prompt on activating `youtube_study` if allowlist empty (or offer 1-tap preset add of curated educational channels), and match `PLAYER_VIEW_IDS` (`owner_text`, `channel_header`, `video_title`) specifically rather than arbitrary screen text.
- **Verification status:** Verified in source inspection.

---

### `FU-015` — IME Keyboard Crushes `Shorts & Web` Viewport Over `Save domains` Button
- **Severity:** `P1`
- **Affected feature:** Blocked Websites Input (`BlockScreen`, `MainActivity`)
- **Actual problem:** With the soft keyboard open on `Blocked domains`, `Scaffold`'s bottom `NavigationBar` shifts above the keyboard (`y = 1110..1250`), crushing the screen and pinning `Save domains` into a half-clipped 59px band (`[67,1051][653,1110]`). Tapping `Save domains` while clipped failed to execute `onClick` until manually dismissing IME and scrolling mid-screen (`task-2647` vs `task-2657`).
- **Expected behavior:** Hide `NavigationBar` while typing (or apply proper `imePadding` / `BringIntoViewRequester`) so `Save domains` renders fully unclipped and clickable above the IME.
- **Reproduction steps:** Open `Shield -> Shorts & Web` -> tap `Blocked domains` -> type domain -> observe button pinned/clipped directly atop `NavigationBar`.
- **Screenshot / log evidence:** `artifacts/full-device-audit/logs/ui_sw_mid.xml` (`Digital Shield` compressed to `[35,0][314,5]`, `Save domains` clipped `[67,1051][653,1110]`), `task-2647`, `task-2657`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/MainActivity.kt:253-302`, `app/src/main/java/com/stillfocus/app/ui/screens/BlockScreen.kt:325-343`
- **Root cause:** `MainActivity` `Scaffold` leaves persistent `bottomBar` visible during software IME resize (`adjustResize`), squeezing `LazyColumn` into ~1110px above nav+keyboard.
- **User impact:** Users struggle to save blocked websites and accidentally hit keyboard keys or miss the clipped button.
- **Recommended solution:** Hide bottom `NavigationBar` when `WindowInsets.isImeVisible` is true and add `.imePadding()` cleanly inside `Scaffold` content, plus `bringIntoView` on Save CTA.
- **Verification status:** Verified failing on physical Infinix NOTE 50X 5G (`task-2647`).

---

### `FU-016` — `browserAllowMode` Fails Open When Omnibox URL Node Is Missing (`ModeEngine.kt:888`) + 180-Node Scan Limit
- **Severity:** `P1`
- **Affected feature:** `Browser Study Mode` (`browserAllowlistMode=true`) & Safe Browsing
- **Actual problem:** `ModeEngine.kt:888` only enters `allowlistMode = true` if `ctx.detectedBrowserHost != null`. When Chrome/Brave opens a New Tab, custom tab, reader view, or hides the omnibox on scroll (or `url_bar` sits past `scanNodes` `maxNodes = 180`), `detectedBrowserHost` is `null` and `evaluateBrowserAccess` receives `allowlistMode = false`, allowing unapproved pages/titles unless unsafe keywords match.
- **Expected behavior:** Clear handling when `browserAllowMode` is active and host is unknown (e.g., show neutral safe search / preserve brief last-known host unless user navigates to internal NTP) + target `url_bar` cleanly beyond 180 nodes if needed.
- **Reproduction steps:** Inspect `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt:888-908` and `FocusAccessibility.kt:300`.
- **Screenshot / log evidence:** Confirmed in `ModeEngine.kt:888-908`, `FocusAccessibility.kt:300-345`.
- **Relevant source file & line:** `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt:888-908`, `app/src/main/java/com/stillfocus/app/FocusAccessibility.kt:300-345`
- **Root cause:** Explicit guard `browserAllowMode != null && ctx.detectedBrowserHost != null` drops allowlist enforcement whenever host is null.
- **User impact:** Scrolling down inside Chrome/Brave hides `url_bar` on many pages, clearing host after title changes or 15s cache expiry (`BROWSER_HOST_CACHE_MS = 15_000L`), allowing unapproved browsing.
- **Recommended solution:** Preserve `allowlistMode` policy consistently on non-NTP/search states, or match URL/title cautiously while preventing false blocks on New Tab / address bar typing.
- **Verification status:** Verified in source inspection (`Chrome`/`Brave` `url_bar` verified in `task-2548`).

---

### `FU-017` — Free Focus Countdown & Stopwatch Display `"Study Mode"` Instead of Chosen Subject or Stopwatch
- **Severity:** `P1`
- **Affected feature:** Focus Timer & Stopwatch UI (`Store.start`, `MainActivity`, `FocusScreen`)
- **Actual problem:** Starting a normal 25m Focus session (subject `General`) or a Stopwatch session from the `Focus` tab creates `active_mode` with hardcoded `"study"` (`Store.kt:617`, `MainActivity.kt:452`), causing the running ring subtitle and banner to display `"Study Mode"` even though the user never selected Study Mode (`18d_focus_running.png`, `18j2_stopwatch_running.png`).
- **Expected behavior:** Focus tab countdown displays the user's selected subject (`General`, `Mathematics`, etc.) or `"Focus Session"`, and Stopwatch displays `"Stopwatch"` + selected subject.
- **Reproduction steps:** 1) Open `Focus` tab -> select `Focus` or `Stopwatch` -> tap `Start focusing`. 2) Observe subtitle under `25:00` or `00:04` reads `"Study Mode"`.
- **Screenshot / log evidence:** `18d_focus_running.png`, `18f_focus_paused.png`, `18j_stopwatch_running.png`, `18j2_stopwatch_running.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/Store.kt:616-617`, `app/src/main/java/com/stillfocus/app/MainActivity.kt:341-345, 452-455`, `FocusScreen.kt:266-270`
- **Root cause:** `Store.start()` inserts `mode_id = "study"` into `active_mode`, and `MainActivity` / `FocusScreen` check `activeModeObj` BEFORE `session?.subject`.
- **User impact:** Confusing mode misattribution; users think Focus started `"Study Mode"` (which also applies `Study Mode` social/gaming block lists unexpectedly during a standalone Stopwatch!).
- **Recommended solution:** Use dedicated internal mode/clock or check `activeMode.subject` for standalone Focus/Stopwatch sessions instead of forcing `"study"` mode blocking/label onto standalone timer & stopwatch runs unless desired.
- **Verification status:** Verified visually on physical device (`18d`, `18j2`) & source.

---

### `FU-018` — Backend `/spend` Rejects `minutes > 180` While Android UI Allows `360` & `720` Min Sessions
- **Severity:** `P1`
- **Affected feature:** Paid/Rewarded Focus Session Authorization (`FocusScreen`, `Store`, `backend`)
- **Actual problem:** Android `FocusScreen` provides a `360 min` preset chip (`FocusScreen.kt:593`) and slider up to `720` min (`Store.kt:596`), but Cloudflare Worker (`backend/src/index.mjs:246`) and D1 (`0001_init.sql:9`, `0002_hardening.sql:9`) enforce `minutes <= 180` (`CHECK(minutes BETWEEN 1 AND 180)`), rejecting any >3h session with `HTTP 400 Invalid duration or request ID`.
- **Expected behavior:** Backend validation/D1 schema and Android UI bounds must match (e.g., cap rewarded/credit spend at 180 or align server max cleanly to 720, or handle subscribed unlimited bypass consistently).
- **Reproduction steps:** Toggle Advanced mode on 18+ with credits -> select `360 min` -> tap `Start focusing` against live Worker.
- **Screenshot / log evidence:** `FocusScreen.kt:593, 659` (`360` chip / `720f` max) vs `backend/src/index.mjs:246` & `0001_init.sql:9` (`180`).
- **Relevant source file & line:** `backend/src/index.mjs:246`, `backend/migrations/0001_init.sql:9`, `app/src/main/java/com/stillfocus/app/ui/screens/FocusScreen.kt:593, 659`
- **Root cause:** Independent duration bounds chosen in Android UI vs SQLite/Worker DDL.
- **User impact:** Choosing `360 min` or >180m in Advanced mode fails with a server `400` error.
- **Recommended solution:** Either align backend `CHECK(minutes BETWEEN 1 AND 720)` + migration or restrict non-subscribed credit spend slider/chips to `<= 180` min when using credits.
- **Verification status:** Verified in source inspection (`777a9a6`).

---

### `FU-019` — High Debug Idle Memory (`192.9 MB` PSS / `71.4 MB` `.dex`) & Unbounded `AppIconCache`
- **Severity:** `P1`
- **Affected feature:** RAM Efficiency, Low-End Device Stability (`AppIconCache`, Dependencies)
- **Actual problem:** Idle PSS is `192,945 KB` (navigating 15 tabs hits `201,869 KB`; active blocking `ViewRootImpl: 7` / `AppContexts: 14`). `AppIconCache` (`UsageTracker.kt:35`) stores full `BitmapDrawable.bitmap` (ignoring `sizePx = 96`!) in an unbounded `ConcurrentHashMap`. `material-icons-extended` + debug APK bloat inflates `.dex` mmap (`71.4 MB`) & R8 APK (`4.8 MB` release vs `25.2 MB` debug).
- **Expected behavior:** Bounded `LruCache` scaled cleanly to `96px`, trim unused `material-icons-extended` dependencies (or rely strictly on R8 tree shaking for release), keep release idle PSS well under `100 MB`.
- **Reproduction steps:** Run `dumpsys meminfo com.stillfocus.app` idle and after scrolling 104 apps + insights.
- **Screenshot / log evidence:** `artifacts/full-device-audit/logs/meminfo_idle.txt`, `meminfo_active_blocking.txt`, `UsageTracker.kt:34-61`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/UsageTracker.kt:34-61`, `app/build.gradle.kts:57`
- **Root cause:** Unbounded `ConcurrentHashMap` + unscaled `BitmapDrawable` bypass (`UsageTracker.kt:48-50`) + full `material-icons-extended` debug DEX.
- **User impact:** Elevated OOM/kill pressure on budget 2–4 GB Android phones when Accessibility service runs alongside heavy apps.
- **Recommended solution:** Replace `ConcurrentHashMap` with memory-bounded `android.util.LruCache` (e.g., 4–8 MB cap), scale oversized `BitmapDrawable` to `96×96`, and benchmark Release R8 `meminfo`.
- **Verification status:** Verified via hardware `meminfo` & source.

---

### `FU-020` — Slow Cold Startup (`1,529 ms` Median Debug)
- **Severity:** `P1`
- **Affected feature:** Cold Launch Latency (`StillFocusApp`, `MainActivity`, `Store`)
- **Actual problem:** 5-trial cold start on Infinix NOTE 50X 5G took `1497–1643 ms` (`1,529 ms` median; `WaitTime` up to `1,663 ms`), exceeding the <800 ms commercial responsiveness target.
- **Expected behavior:** Cold start `< 800–1,000 ms` on Release R8 + Baseline Profiles.
- **Reproduction steps:** Force-stop app and time `am start -W -n com.stillfocus.app/.MainActivity` across 5 cold trials.
- **Screenshot / log evidence:** Stage A benchmark trials (`1643, 1592, 1529, 1497, 1497 ms`; `app-debug.apk` `25.2 MB` vs Release `4.8 MB`).
- **Relevant source file & line:** `app/build.gradle.kts:57-63`, `app/src/main/java/com/stillfocus/app/Store.kt:253-256`, `merged AndroidManifest.xml:240-255`
- **Root cause:** Unminified debug DEX loading (`25.2 MB`), `InitializationProvider` eagerly running WorkManager + ProfileInstaller, and eager SQLite WAL snapshot/icon queries on launch.
- **User impact:** Sluggish opening feel compared to top-tier native utility apps.
- **Recommended solution:** Benchmark Release R8 APK, add Jetpack Compose `ProfileInstaller` / Baseline Profile rules, lazy-init `AppWidget` & heavy queries cleanly off launch critical path, and prune unused `WorkManagerInitializer`.
- **Verification status:** Verified on physical device (debug build).

---

### `FU-021` — Font Scaling `1.3x–2.0x` Clipping & Awkward Bottom Navigation Mid-Word Wrapping
- **Severity:** `P1` (Accessibility / Large Text)
- **Affected feature:** Bottom Navigation Bar, Modes Favourite Tiles, Insights Bar Chart, Shield Subtabs
- **Actual problem:** At `font_scale = 2.0` (`15f_font200_modes.png`, `15h_font200_insights.png`), `NavigationBarItem` wraps `"Modes"` to `"Mode\ns"` and `"Insights"` to `"Insigh\nts"`; `YouTube Study` shrinks to `"YouT..."`; chart X-labels clip (`Mo/We/Th/Su`). At `1.3x` (`15c_font130_shield.png`), `Kids / Parent` pill scrolls completely off-screen.
- **Expected behavior:** `maxLines = 1` with `softWrap = false` or responsive `autoSize`/adaptive layout on nav labels & chart ticks, `FlowRow` or vertically stacking favourite tiles above `fontScale >= 1.3f` so every word stays readable.
- **Reproduction steps:** `adb shell settings put system font_scale 2.0` -> inspect all 5 tabs.
- **Screenshot / log evidence:** `15a_font130_modes.png`, `15c_font130_shield.png`, `15d_font150_modes.png`, `15f_font200_modes.png`, `15g_font200_focus.png`, `15h_font200_insights.png`.
- **Relevant source file & line:** `MainActivity.kt:288`, `ModesScreen.kt:414-442`, `StatsScreen.kt:281-315`, `BlockScreen.kt:292`
- **Root cause:** Fixed 3-column `Row` for favourite tiles and fixed `7`-column bar X-labels without `fontScale` breakpoints or `maxLines = 1` ellipsis/concise labels.
- **User impact:** Severely degraded legibility for users with low vision / large accessibility font size.
- **Recommended solution:** Stack/wrap favourite mode tiles at `LocalDensity.current.fontScale >= 1.3f`, enforce `maxLines = 1` + concise `labelSmall` on `NavigationBar`, use 1-letter weekday initials (`M/T/W`) at `fontScale > 1.4f`, and allow `FlowRow` or wrap on Shield pills.
- **Verification status:** Verified visually at `1.3x`, `1.5x`, `2.0x` on physical device.

---

### `FU-022` — Landscape Orientation Lacks NavigationRail & Clips Focus Segmented Selector
- **Severity:** `P1`
- **Affected feature:** Landscape Multi-Orientation Support (`MainActivity`, all 5 screens)
- **Actual problem:** In `1600×720` landscape (`16a..16e`), horizontal bottom `NavigationBar` consumes ~80dp vertically, leaving <300dp content viewport; on `16b_land_focus.png` the `Focus | Stopwatch | Pomodoro` bar gets clipped bottom/under nav bar before scrolling, and Modes/Shield/Plan/Insights do not adapt to 2-column landscape grids.
- **Expected behavior:** Switch bottom `NavigationBar` to left `NavigationRail` on `maxWidth >= 600.dp` (landscape/tablet) and use 2-column layouts where natural.
- **Reproduction steps:** Rotate phone to Landscape (`user_rotation = 1`) -> switch across all 5 tabs.
- **Screenshot / log evidence:** `16a_land_modes.png`, `16b_land_focus.png`, `16c_land_shield.png`, `16d_land_plan.png`, `16e_land_insights.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/MainActivity.kt:256-302`, `FocusScreen.kt:277-330`
- **Root cause:** `FocusScreen` splits 2 panes at `maxWidth >= 600.dp`, yet `MainActivity` always puts a bottom `NavigationBar` and keeps `Modes`, `Shield`, `Plan`, and `Insights` strictly single-column.
- **User impact:** Cramped vertical scrolling and awkward landscape usability.
- **Recommended solution:** Adopt `NavigationRail` in `MainActivity` when width > height (or `>= 600.dp` compact height) and reduce top header padding in landscape.
- **Verification status:** Verified visually on physical device (`16a..16e`).

---

### `FU-023` — Pomodoro Auto-Break Fails Whenever App Is Backgrounded or Killed
- **Severity:** `P1`
- **Affected feature:** Pomodoro Cycle Auto-Break (`MainActivity`, `Store`, `FocusAlarmReceiver`)
- **Actual problem:** Automatic 5-minute Pomodoro break start runs strictly inside `MainActivity`'s UI `LaunchedEffect(snap.lastNaturalFocusEventId)` (`MainActivity.kt:221-233`). When `MainActivity` is backgrounded or process-killed at timer completion (`FocusAlarmReceiver` -> `reconcileBackgroundLifecycleLocked`), `lastNaturalFocusEventId` never auto-starts a break in the background.
- **Expected behavior:** If `pomodoro_cycle` is enabled, `FocusAlarmReceiver` / `Store.reconcileBackgroundLifecycleLocked` should trigger/notify or cleanly handle Pomodoro break transition consistently whether app is open or backgrounded.
- **Reproduction steps:** Inspect `MainActivity.kt:221-233` vs `FocusAlarmReceiver.kt:13-16`.
- **Screenshot / log evidence:** Source verified (`MainActivity.kt:221-233`, `FocusAlarmReceiver.kt:13-16`).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/MainActivity.kt:221-233`, `app/src/main/java/com/stillfocus/app/FocusAlarmReceiver.kt:13-16`
- **Root cause:** Break-chaining logic placed in Compose `LaunchedEffect` instead of `Store.finish()` / `Store.reconcileBackgroundLifecycleLocked()`.
- **User impact:** Pomodoro users locking their screen or studying in another app miss their 5-min break transition.
- **Recommended solution:** Handle `pomodoro_cycle` break start (or break prompt notification action) directly in `Store` natural completion path with clear notification copy.
- **Verification status:** Verified in source inspection.

---

### `FU-024` — Backend `/spend/status` Lacks Rate Limiting + Unresolved Legal/Worker Placeholders
- **Severity:** `P1` (Security / Deployment Readiness)
- **Affected feature:** Cloudflare Worker API & Static Website (`backend/`, `website/`)
- **Actual problem:** `/spend/status` (`backend/src/index.mjs:271-288`) runs two D1 SELECT queries + `state()` (`currentExpiry` + Play refresh lookup!) with zero `checkRateLimit()` protection, enabling abuse / Play API quota exhaustion if called repeatedly with valid Bearer tokens. Also `website/privacy.html:19-22`, `terms.html:19-21`, `wrangler.toml.example:8-12`, and `app-ads.txt.example:3` contain unresolved placeholders (`[OPERATOR_NAME]`, `[SUPPORT_EMAIL]`, `REPLACE_WITH_D1_ID`, `REPLACE_WITH_REAL_AD_UNIT_ID`).
- **Expected behavior:** Rate-limit `/spend/status` (`checkRateLimit(env, "spend_status:" + id, ...)`); resolve all legal/config placeholders prior to live hosting.
- **Reproduction steps:** Inspect `backend/src/index.mjs:271-288` and `website/*.html`.
- **Screenshot / log evidence:** Confirmed directly in `backend/src/index.mjs:271-288`, `website/privacy.html:19-22`, `website/terms.html:19-21`, `backend/wrangler.toml.example:8-12`.
- **Relevant source file & line:** `backend/src/index.mjs:271-288`, `website/privacy.html:19-22`, `website/terms.html:19-21`
- **Root cause:** Rate limiter added to `/state`, `/claim`, `/spend`, `/refund`, `/purchase`, `/delete` in `index.mjs` but omitted on `/spend/status`; website/config placeholders await operator entity details.
- **User impact:** Potential abuse vector on `/spend/status` triggering repeated Play lookup costs; cannot publish without filled privacy/terms/D1 IDs.
- **Recommended solution:** Add per-install + per-IP rate limit on `/spend/status` (`backend/src/index.mjs:271`); replace placeholders when operator deploys Cloudflare + website.
- **Verification status:** Verified in source inspection.

---

### `FU-025` — `Reading Mode` Allowlists 3 Uninstalled Apps -> Locks Out Entire Device
- **Severity:** `P1`
- **Affected feature:** Pre-built `Reading Mode` (`ModeCatalog`)
- **Actual problem:** `ModeCatalog` configures `reading` (`ModeEngine.kt:515-525`) with `allowlistMode = true` and `apps = setOf("com.amazon.kindle", "com.google.android.apps.books", "com.adobe.reader")`. None of those 3 apps are installed on the Infinix NOTE 50X 5G (`pm list packages -3`). Because `apps.isNotEmpty()`, `hasInvalidEmptyAllowlist()` returns `false`, so tapping `Reading Mode` immediately locks out **every user app** (WhatsApp, Dialer? Wait — Dialer/SystemUI are protected via `safePackage`, yet every third-party utility/note app is blocked!).
- **Expected behavior:** Warn and prompt app selection before activating an allowlist mode when **0 of its allowlisted apps are installed** on the user's phone!
- **Reproduction steps:** Tap `Modes -> All 25 Modes -> Reading Mode -> Start` on a device lacking Kindle, Google Play Books, and Adobe Reader.
- **Screenshot / log evidence:** `pm list packages -3` output (`com.amazon.kindle`, `books`, `adobe.reader` all absent) + `ModeEngine.kt:195, 515-525`.
- **Relevant source file & line:** `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt:195, 515-525`, `app/src/main/java/com/stillfocus/app/ui/screens/ModesScreen.kt:432, 514`
- **Root cause:** `hasInvalidEmptyAllowlist()` only checks `apps.isEmpty()`, ignoring whether any `apps` package actually exists in `installedApps`.
- **User impact:** Surprising lock-out of all user apps upon trying `Reading Mode`.
- **Recommended solution:** Check `mode.allowlistMode && mode.apps.none { it in installedPkgSet }` in UI (`ModesScreen`) and open customization picker so user picks their installed reading app (PDF viewer, browser, Docs, etc.) first.
- **Verification status:** Verified via device package inventory + source inspection.

---

### `FU-026` — `ModesScreen` Skips Domain Normalization & `setRecoveryCode` Async Vault Race
- **Severity:** `P1`
- **Affected feature:** Custom/Edit Mode Domains & Adult Recovery Code Restore (`ModesScreen`, `Monetization`)
- **Actual problem:** (a) `ModesScreen.kt:962` saves `domainsText.split(',')` raw without calling `normalizeDomainRule()`, so entering `https://reddit.com/r/all` fails `hostMatches()` during browsing. (b) `Monetization.kt:604-606` writes restored recovery token via async `launch(Dispatchers.IO) { vault.replaceToken(normalized) }` and immediately returns `true`, triggering `MoreScreen.kt:614` -> `onRestartActivity()` (`recreate()`) before IO write finishes cleanly!
- **Expected behavior:** Apply `normalizeDomainRule()` on Mode domain saves just like `BlockScreen.kt:336`; await `vault.replaceToken(normalized)` before recreating activity/restarting.
- **Reproduction steps:** Inspect `ModesScreen.kt:962` and `Monetization.kt:599-609` + `MoreScreen.kt:611-615`.
- **Screenshot / log evidence:** Source verified verbatim (`ModesScreen.kt:962`, `Monetization.kt:599-609`, `MoreScreen.kt:611-615`).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/ModesScreen.kt:962`, `app/src/main/java/com/stillfocus/app/Monetization.kt:599-609`, `app/src/main/java/com/stillfocus/app/ui/screens/MoreScreen.kt:611-615`
- **Root cause:** Missing `normalizeDomainRule` reuse in `ModesScreen`; fire-and-forget IO coroutine coupled to immediate UI `onRestartActivity()`.
- **User impact:** Custom domain blocking silently fails on pasted URLs; Adult access code restore can fail to persist across immediate activity restart.
- **Recommended solution:** Reuse `normalizeDomainRule` in `ModesScreen`; make `setRecoveryCode` a suspend call or await `withContext(Dispatchers.IO)` before calling `onRestartActivity()`.
- **Verification status:** Verified in source inspection.

---

### `FU-027` — `Your favourite modes` Card Truncates `"YouTube Stu..."` & Misaligns `Kids Mode` Baseline
- **Severity:** `P2`
- **Affected feature:** `Modes` Home 3-Column Favourite Tiles (`ModesScreen`, `FocusComponents`)
- **Actual problem:** 3 equal tiles across 720px squeeze `"YouTube Study Mode"` into `"YouTube Stu..."` with `"45m"` underneath (`Study Mode / 50m`), while `"Kids Mode"` passes `subtitle = null` (`ModesScreen.kt:423`), offsetting its vertical center downwards relative to adjacent titles (`01_modes_home.png`).
- **Expected behavior:** Uniform 2-line alignment across all 3 tiles (give `Kids Mode` a calm subtitle like `"Safe space"` or align top icons/titles evenly) and allow concise mode display labels or 2 lines (`maxLines = 2`) without ellipsis.
- **Reproduction steps:** Open `Modes` home tab on 720×1600 screen.
- **Screenshot / log evidence:** `01_modes_home.png`, `12_dark_modes.png`, `18k_study_mode_active_modes.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/ModesScreen.kt:421-425`, `FocusComponents.kt:293-308`
- **Root cause:** `maxLines = 1` + fixed `Arrangement.Center` combined with inconsistent `subtitle = null` only for `"kids"`.
- **User impact:** Visual asymmetry and truncated mode title on primary home screen.
- **Recommended solution:** Provide `"Protected"` / `"Child-safe"` subtitle on `Kids Mode` tile, align column via `Arrangement.Top` inside uniform minHeight, and allow concise favourite names or `maxLines = 2`.
- **Verification status:** Verified visually (`01_modes_home.png`).

---

### `FU-028` — Copy Mismatch: `"All 25 Modes"` vs Promised `"24 Modes"` & Stitch Direction A
- **Severity:** `P2`
- **Affected feature:** Modes Library Counter & Marketing Copy (`ModesScreen`, `ModeCatalog`, `website/`)
- **Actual problem:** Prompt, Stitch mockup, and `website/index.html:46` emphasize `"All 24 Modes"`, whereas `ModesScreen.kt:450` displays `snap.modes.size` (`"All 25 Modes"`, `"All (25)"`) because disabled `group_study (futureScoped=true)` is included in `defaultModes()`.
- **Expected behavior:** Either exclude `futureScoped` rows from the primary numeric count (`"All 24 Modes"`, keeping a clear `"Coming soon"` preview inside Library footer) or align docs/strings consistently to `"24 active modes (+1 preview)"`.
- **Reproduction steps:** View `Modes` home card & `All 25 Modes` chip.
- **Screenshot / log evidence:** `01_modes_home.png`, `02_modes_library.png`, `18k_study_mode_active_modes.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/ModesScreen.kt:450, 480`, `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt:597-606`
- **Root cause:** `snap.modes.size` counts `group_study` (`futureScoped = true, enabled = false`).
- **User impact:** Contradictory product numbering on the first screen.
- **Recommended solution:** Count `!it.futureScoped` for the `"All 24 Modes"` label (or separate Future Preview section at bottom of library).
- **Verification status:** Verified visually (`01`, `02`).

---

### `FU-029` — `"Strict commitment (10s exit de..."` Clipped (`FocusComponents.kt:174`)
- **Severity:** `P2`
- **Affected feature:** Focus Settings Card (`FocusScreen`, `FocusComponents`)
- **Actual problem:** `SanctuarySettingsRow` sets `maxLines = 1, overflow = TextOverflow.Ellipsis` on `title` (`FocusComponents.kt:174`), cutting off `"Strict commitment (10s exit delay)"` right after `"de..."`.
- **Expected behavior:** Move `"(10s exit delay)"` to `valueOrSubtitle` (like `Ambient sound` -> `Off`) OR set `maxLines = 2` on `SanctuarySettingsRow` title.
- **Reproduction steps:** Open `Focus` tab and scroll slightly to the grouped Ivory settings card.
- **Screenshot / log evidence:** `03f_focus_more_options.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/components/FocusComponents.kt:174`, `FocusScreen.kt:627-637`
- **Root cause:** Long parenthetical placed inside single-line `title` slot alongside a trailing `Switch`.
- **User impact:** Unreadable/truncated strict setting explanation.
- **Recommended solution:** Put `"Strict commitment"` as `title` and `"10s exit delay"` as `valueOrSubtitle`, matching `SanctuarySettingsRow` design.
- **Verification status:** Verified visually (`03f_focus_more_options.png`).

---

### `FU-030` — Shield `Kids / Parent` Subtab Clipped at Right Edge (`"Kids / Pai"`) at `1.0x` Portrait
- **Severity:** `P2`
- **Affected feature:** `Digital Shield` Sub-Navigation Strip (`BlockScreen`)
- **Actual problem:** Horizontal `LazyRow` of 4 `FilterChip`s overflows 720px width at standard `1.0x` font scale, visually severing `"Kids / Parent"` to `"Kids / Pai"`.
- **Expected behavior:** Either use concise labels (`Apps`, `Web & Shorts`, `YouTube`, `Kids/Parent`) with `FlowRow` or `8.dp` spacing so all 4 pills fit cleanly with 0 cut-off characters on 720px screens.
- **Reproduction steps:** Open `Shield` tab in portrait at `1.0x` scale.
- **Screenshot / log evidence:** `05_shield_apps_top.png`, `19_shield_bound.png`, `ui_shield_bound.xml` (`[584,796][685,823]`).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/BlockScreen.kt:286-300`
- **Root cause:** 4 wide labels inside `LazyRow` exceed `360dp - 40dp padding` (`320dp`).
- **User impact:** Looks visually broken on first glance and obscures Kids/Parent entry.
- **Recommended solution:** Shorten labels (`Apps`, `Shorts & Web`, `YT Study`, `Family`) or wrap cleanly in `FlowRow` / horizontal-scrollable indicator.
- **Verification status:** Verified visually (`05`, `19`).

---

### `FU-031` — Dead Non-Clickable Rows Without `>` Chevron (`Goals & Focus Garden`, `Session history`, `Schedules`)
- **Severity:** `P2`
- **Affected feature:** `Insights` & `Digital Shield` Card Lists (`StatsScreen`, `BlockScreen`)
- **Actual problem:** Three list items styled inside `SanctuaryDividerListCard` (`Goals & Focus Garden`, `Session history` in `StatsScreen`; `Schedules` in `BlockScreen`) have `onClick = null`, displaying no `>` chevron and doing nothing when tapped, despite looking identical to interactive settings rows right below them (`Settings & FocusUp Plus >`).
- **Expected behavior:** Tapping `Goals & Focus Garden` opens/scrolls to Garden section (or Daily Goal picker); `Session history` scrolls to Recent Sessions; `Schedules` navigates to `Plan -> Subjects & schedules` (or displays interactive chevron).
- **Reproduction steps:** Tap `"Goals & Focus Garden"`, `"Session history"`, or `"Schedules"` on Insights/Shield tabs -> zero response.
- **Screenshot / log evidence:** `05_shield_apps_top.png`, `08_insights_overview.png`, `19_shield_bound.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/StatsScreen.kt:326-337`, `BlockScreen.kt:507-512`
- **Root cause:** `onClick` omitted from `SanctuarySettingsRow` calls (and `FocusComponents.kt:190` only renders chevron when `onClick != null`).
- **User impact:** Dead-touch UI confusion; users assume rows are broken.
- **Recommended solution:** Wire `onClick` handlers to scroll `LazyListState` or switch tabs/sheets cleanly so every card row responds consistently.
- **Verification status:** Verified visually (`05`, `08`) & in source.

---

### `FU-032` — Redundant 4-Way Settings Navigation on `Insights` Tab
- **Severity:** `P2`
- **Affected feature:** `Insights` & `More` Navigation (`MainActivity`, `StatsScreen`)
- **Actual problem:** When viewing `Insights`, the user sees 3 simultaneous ways to enter Settings/`More`: top-left `Stats | More` chips, top-right ⚙️ `Settings` icon button, AND bottom list row `Settings & FocusUp Plus >` (`08_insights_overview.png`), plus `Modes` top-right ⚙️ icon button. Meanwhile `Stats` + `More` chips look clunky and diverge from Direction A Stitch's `"This week v"` header.
- **Expected behavior:** One clean Settings/More gear button (top-right across `Modes`/`Insights`, or inside Insights list card) without redundant segmented `Stats | More` chips at top.
- **Reproduction steps:** Open `Insights` tab -> inspect top chips + gear + bottom row.
- **Screenshot / log evidence:** `08_insights_overview.png`, `10_more_settings_top.png`, `13e_hi_light_insights.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/MainActivity.kt:525-580` (tab 4 switcher), `StatsScreen.kt:182-190, 338-344`
- **Root cause:** `MainActivity` adds a top `FilterChip` bar (`Stats | More`) on top of `StatsScreen` which already had its own `⚙️` button and `Settings & FocusUp Plus` row.
- **User impact:** Visual clutter and wasted vertical space (`~60dp`) above every Insights/More screen.
- **Recommended solution:** Remove the redundant `Stats | More` top chips from `MainActivity` (keeping clean `Back to Insights` when on `More`, or promoting `More` nicely) and keep one consistent entry affordance.
- **Verification status:** Verified visually (`08`, `10`).

---

### `FU-033` — Contradictory `"above"` Empty Task Hint, `"Deterministic Daily Timetable"` Jargon & `"1 blocks"` Plural Bug
- **Severity:** `P2`
- **Affected feature:** `My Plan` Tab (`PlanScreen`)
- **Actual problem:** (1) Empty tasks card says `"No tasks yet. Add your first study goal above."` while `+ Add task` button sits **below** (`07_plan_today.png`). (2) Primary Plan tab displays raw developer card `"Deterministic Daily Timetable"` & `"Subject Chapters"` directly inline, and snackbar outputs `"Generated local study timetable (1 blocks)"` (`17d_plan_timetable_generated.png`).
- **Expected behavior:** Update empty text to `"Add your first study goal below"` / place `+ Add task` inline inside card; rename `"Deterministic Daily Timetable"` -> `"Daily Study Plan"` (localized) using proper plurals; group Chapters/Timetable under organized expandable sections.
- **Reproduction steps:** View empty `Plan` tab; click `Generate study timetable` with 1 subject.
- **Screenshot / log evidence:** `07_plan_today.png`, `13d_hi_light_plan.png`, `17d_plan_timetable_generated.png`.
- **Relevant source file & line:** `PlanScreen.kt:263, 642, 662`, `strings.xml` (`plan_tasks_empty`, `plan_timetable_title`, `plan_timetable_generated_fmt`)
- **Root cause:** V2 card reordering moved `+ Add task` below the Today card without updating `plan_tasks_empty`; timetable string uses `%d blocks` instead of `<plurals>`.
- **User impact:** Directional confusion for new users, unpolished technical copy, grammar bug.
- **Recommended solution:** Fix wording/direction, move `<plurals>` for blocks, and declutter primary Plan timeline.
- **Verification status:** Verified visually (`07`, `17d`).

---

### `FU-034` — Stage 1 `Focus Garden` Illustration Appears Almost Completely Blank (`0 leaves`)
- **Severity:** `P2`
- **Affected feature:** `Virtual Focus Garden` (`FocusIllustrations`, `StatsScreen`)
- **Actual problem:** At Stage 1 (`0` leaves, `< 50 min` total focus — every new user!), `GardenIllustration` renders a near-empty white card with a faint sun circle, tiny tan mound, and 9dp brown dot (`09_insights_garden_heatmap.png`).
- **Expected behavior:** Even Stage 1 Seed should present warm meadow hills, rich soil, planted seed/sprout silhouette, and motivational visual detail so new users feel inspired.
- **Reproduction steps:** Scroll to `Your Focus Garden` card when `leaves < 1` (`09_insights_garden_heatmap.png`).
- **Screenshot / log evidence:** `09_insights_garden_heatmap.png`, `FocusIllustrations.kt:308-333`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/components/FocusIllustrations.kt:323-333`
- **Root cause:** `if (garden.leaves >= 1)` skips drawing any sprout/leaves at `0` leaves, leaving just a 9dp brown circle on an arc.
- **User impact:** Looks like a broken/unfinished placeholder graphic to new users.
- **Recommended solution:** Draw layered soft meadow hills, gentle tiny green cotyledon/seedbed detail at 0 leaves, and warm botanical backdrop matching `KidsGardenMeadowArt`.
- **Verification status:** Verified visually (`09`) & in source.

---

### `FU-035` — Hardcoded English Text Leaks Into Hindi (`हिन्दी`) Locale
- **Severity:** `P2`
- **Affected feature:** Hindi Localization (`StatsScreen`, `BlockScreen`, `ModeEngine`, `MainActivity`, `ModesScreen`)
- **Actual problem:** Switching app language to Hindi (`हिन्दी`) leaves `"2 sessions · 8m"`, `"35h 16m"` (`13e_hi_light_insights.png`), browser categories (`"Adult & Unsafe Sites"`, `"Social Media"` in `BlockScreen.kt:361`), timetable reasons (`"Urgent exam prep"`, `"chapters pending"` in `ModeEngine.kt:995-999`), `"Break"` (`MainActivity.kt:227,469`), and `"General"` leaked in English.
- **Expected behavior:** 100% Hindi localized strings with zero English fragments when user picks `हिन्दी`.
- **Reproduction steps:** Switch Language -> Hindi -> check Insights (`13e`), Shield -> Shorts & Web (`cat.label`), Plan -> Timetable, Focus -> Break.
- **Screenshot / log evidence:** `13e_hi_light_insights.png` (`2 sessions · 8m`, `35h 16m`, `8m`), `ModeEngine.kt:995-999`, `BlockScreen.kt:361`, `StatsScreen.kt:445, 565-615`, `MainActivity.kt:227,469`.
- **Relevant source file & line:** `StatsScreen.kt:445, 565-615`, `BlockScreen.kt:361`, `core/ModeEngine.kt:995-999`, `MainActivity.kt:227, 469`, `FocusScreen.kt:267-269`
- **Root cause:** Inline English string templates in Kotlin files instead of Android `stringResource` / `pluralStringResource` helpers.
- **User impact:** Mixed English/Hindi text undermines polished bilingual experience.
- **Recommended solution:** Replace all inline English unit/label strings (`h`, `m`, `sessions`, `cat.label`, timetable reasons, `Break`) with `strings.xml` + `values-hi/strings.xml` plurals/resources.
- **Verification status:** Verified visually (`13e`) & in source.

---

### `FU-036` — 10 English/Hindi Strings Lack Proper Plural Forms (`Lint PluralsCandidate`)
- **Severity:** `P2`
- **Affected feature:** Resource Strings (`strings.xml`)
- **Actual problem:** Lint flags 10 strings using fixed plural words for count `1` (e.g., `"Blocking 1 apps · Filters ready"` on `19_shield_bound.png`, `"1 blocks"` on `17d_plan_timetable_generated.png`, `"0m today · 1 opens"` fallback/etc.).
- **Expected behavior:** Proper `<plurals>` handling (`one` vs `other`) in both EN and HI.
- **Reproduction steps:** Run `:app:lintDebug` or block 1 app -> read Shield status (`Blocking 1 apps`).
- **Screenshot / log evidence:** `19_shield_bound.png`, `17d_plan_timetable_generated.png`, `app/build/reports/lint-results-debug.xml`.
- **Relevant source file & line:** `app/src/main/res/values/strings.xml:363, 410, 444, 504, 549, 573, 587, 594, 595, 598`
- **Root cause:** Single `<string>` format placeholders used where `<plurals>` should be applied.
- **User impact:** Grammatical errors (`1 apps`, `1 blocks`, `1 sessions`).
- **Recommended solution:** Convert all 10 `PluralsCandidate` keys cleanly to `<plurals>` in `values` and `values-hi`.
- **Verification status:** Verified visually (`19`, `17d`) & via Lint XML.

---

### `FU-037` — Low-Contrast Disabled `Add chapter` Button & Oversized M3 `Slider` Thumb Bar
- **Severity:** `P2`
- **Affected feature:** `Plan` Disabled OutlinedButton Contrast & Duration `Slider` (`PlanScreen`, `FocusScreen`, `ModesScreen`)
- **Actual problem:** Disabled `OutlinedButton` (`Add chapter` in `07_plan_today.png` & `12d_dark_plan.png`) has ultra-faint text/border against surface (`12d` Dark Canopy nearly invisible), and Material 3 2025.10 `Slider` defaults to a tall narrow vertical bar thumb (`03f_focus_more_options.png`, `02c_custom_mode_dialog.png`) that looks disproportionate against rounded Organic Sanctuary cards.
- **Expected behavior:** Crisp accessible disabled contrast ratio + rounded circular organic thumb/track matching FocusUp style.
- **Reproduction steps:** Open `Plan` (empty chapter field) and `Focus -> More session options`.
- **Screenshot / log evidence:** `03f_focus_more_options.png`, `02c_custom_mode_dialog.png`, `07_plan_today.png`, `12d_dark_plan.png`.
- **Relevant source file & line:** `PlanScreen.kt:607-615`, `FocusScreen.kt:656-660`, `ModesScreen.kt:849-853, 1176-1180`
- **Root cause:** Default Compose M3 `OutlinedButton` disabled colors and M3 Expressive default `Slider` track/thumb styling in `compose-bom:2025.10.01`.
- **User impact:** Users struggle to read disabled CTAs; slider visually clashes with rounded organic components.
- **Recommended solution:** Create a reusable `SanctuaryDurationSlider` with smooth pill thumb/track and configure `outlinedButtonColors` disabled alpha/border cleanly.
- **Verification status:** Verified visually (`03f`, `02c`, `07`, `12d`).

---

### `FU-038` — 8th Color Swatch Clipped in Custom Mode Dialog & Small Touch Targets (`< 48dp`)
- **Severity:** `P2` (UI Alignment & Accessibility Touch Size)
- **Affected feature:** Custom Mode Dialog & Interactive Touch Targets (`ModesScreen`, `PlanScreen`, `StatsScreen`)
- **Actual problem:** In `02c_custom_mode_dialog.png`, the 8th color circle in `LazyRow` is sliced in half at the right edge; swatch touch targets are `30.dp` (`ModesScreen.kt:1163`) and `34.dp` (`809`), icon picker buttons `40.dp` (`830`), task check circle `28.dp` (`PlanScreen.kt:280`), subject delete icon `20.dp` (`PlanScreen.kt:419`), and heatmap cells `26.dp` tall (`StatsScreen.kt:424`) — all below Material/WCAG `48.dp` minimum touch size.
- **Expected behavior:** Use `FlowRow` (2 neat rows of 4× `48dp` targets) or proper padded `48dp` interactive containers on every clickable control.
- **Reproduction steps:** Open `New custom mode` -> inspect swatch row & inspect sizes across screens.
- **Screenshot / log evidence:** `02c_custom_mode_dialog.png` + `Select-String` touch-target audit (`< 44dp`).
- **Relevant source file & line:** `ModesScreen.kt:803-838, 1157-1173`, `PlanScreen.kt:280, 419`, `StatsScreen.kt:424`
- **Root cause:** Fixed `LazyRow` without end padding/FlowRow wrap and small literal `.size(...)` directly on `.clickable` elements.
- **User impact:** Harder to tap accurately, especially for motor-impaired or small-thumb users; TalkBack/Accessibility Scanner flags touch target warnings.
- **Recommended solution:** Wrap outer clickable hitboxes to minimum `48.dp` (`minInteractiveComponentSize` / padding) while keeping visual dot crisp inside; convert swatch row to centered 4×2 `FlowRow`.
- **Verification status:** Verified visually (`02c`) & via source scan.

---

### `FU-039` — Technical Developer Jargon in User-Facing `Shield` & `Plan` Copy
- **Severity:** `P2`
- **Affected feature:** User-Facing Copy (`BlockScreen`, `PlanScreen`)
- **Actual problem:** Consumer-facing text uses developer engineering phrasing: `"accessibility view IDs"`, `"FocusUp never performs HTTPS MITM interception"` (`06b2_shield_shorts_web_scroll.png`), and `"Deterministic Daily Timetable"` (`07_plan_today.png`).
- **Expected behavior:** Warm, clear everyday language understandable by students/parents (e.g., `"FocusUp checks screen labels locally and never reads private messages or traffic"`, `"Smart Daily Study Plan"`).
- **Reproduction steps:** Read `Shield -> Shorts & Web` and `Plan`.
- **Screenshot / log evidence:** `06b2_shield_shorts_web_scroll.png`, `06b3_shield_shorts_web_bottom.png`, `07_plan_today.png`.
- **Relevant source file & line:** `strings.xml` (`safe_browsing_unsupported`, `block_heuristic_note`, `plan_timetable_title`)
- **Root cause:** Developer-authored technical disclaimers placed verbatim in primary user cards.
- **User impact:** Intimidates non-technical users, contradicting universal usability objective.
- **Recommended solution:** Rewrite copy in plain student/parent-friendly EN & HI; keep precise technical accuracy in subtle "How it works" expandable FAQ if desired.
- **Verification status:** Verified visually (`06b2`, `07`).

---

### `FU-040` — `ParentAreaContent` Immediately Relocks Whenever Switching `Shield` Subtabs
- **Severity:** `P2`
- **Affected feature:** Parent Configuration Area (`KidsAndParentScreen`)
- **Actual problem:** `var unlocked by remember { mutableStateOf(!snap.parentPinSet) }` (`KidsAndParentScreen.kt:303`) is scoped only to `ParentAreaContent`'s composition. Switching from `Kids / Parent` to `Apps` or `YT Study` disposes `ParentAreaContent` and discards `unlocked = true` despite the intended 5-minute (`300_000L`) session grace timer.
- **Expected behavior:** Hoist Parent Area unlock timestamp to `MainActivity` / in-memory session state (`5 min` idle timeout + manual `"Lock area"` button still works immediately).
- **Reproduction steps:** Inspect `KidsAndParentScreen.kt:303, 318-323`.
- **Screenshot / log evidence:** Confirmed in `KidsAndParentScreen.kt:303-323`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/KidsAndParentScreen.kt:303-323`
- **Root cause:** Unhoisted `remember` inside conditional `if (subTab == 3)` branch.
- **User impact:** Parents configuring both Blocked Apps and Parent Area have to re-enter PIN repeatedly on tab switches.
- **Recommended solution:** Store ephemeral `parentAreaUnlockedUntilElapsed` inside `MainActivity` or `Store` memory (cleared on app background/timeout/manual lock).
- **Verification status:** Verified in source inspection.

---

### `FU-041` — `Gaming Detox` & `Weekend Mode` Default App Lists Miss Popular Installed Apps
- **Severity:** `P2`
- **Affected feature:** Pre-built `Gaming Detox` & `Weekend Mode` (`ModeCatalog`)
- **Actual problem:** `DEFAULT_GAMING_PACKAGES` lists `com.dts.freefireth` (missing `com.dts.freefiremax`, `com.ludo.king`, `com.JindoBlu.FourPlayers`, `com.wildspike.wormszone` actually installed on this Indian test phone!). `Weekend Mode` only includes `Slack` and `Teams`.
- **Expected behavior:** Include top Indian/regional packages (`Free Fire MAX`, `Ludo King`, `BGMI` variants, `Clash Royale`, etc.) AND prompt user on first edit if 0 target apps matched installed packages.
- **Reproduction steps:** Compare `pm list packages -3` on test phone with `ModeEngine.kt:276-282, 548`.
- **Screenshot / log evidence:** `pm list packages -3` (`com.dts.freefiremax`, `com.ludo.king`, `com.JindoBlu.FourPlayers`, `com.wildspike.wormszone`) vs `ModeEngine.kt:276-282`.
- **Relevant source file & line:** `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt:276-282, 548`
- **Root cause:** Hardcoded small package sample without regional app variants.
- **User impact:** Activating `Gaming Detox` leaves games installed on the device unblocked by default.
- **Recommended solution:** Expand `DEFAULT_GAMING_PACKAGES` cleanly and surface a 1-tap "Customize apps for your phone" prompt/badge when 0 listed packages are installed.
- **Verification status:** Verified via device package inventory + source.

---

### `FU-042` — `FocusWidgetProvider` Opens Default Tab Instead of `Focus` Tab & Shows Static Text
- **Severity:** `P2`
- **Affected feature:** Home Screen Widget (`FocusWidgetProvider`)
- **Actual problem:** `FocusWidgetProvider.kt:62-64` builds `Intent(context, MainActivity::class.java)` without `putExtra("open_tab", 1)`, so tapping `"Quick focus"` opens `Modes` (or whatever tab was last left open) instead of `Focus` timer. Also `updatePeriodMillis=1800000` means widget never displays elapsed countdown cleanly (`"Active: Study Mode"` static label).
- **Expected behavior:** Pass `open_tab = 1` cleanly (just like `FocusScheduler.kt:68` does!) and optionally use a `Chronometer` in `widget_focus.xml` when counting down/up.
- **Reproduction steps:** Inspect `FocusWidgetProvider.kt:40-70` & `dumpsys appwidget` (`updatePeriodMillis=1800000`).
- **Screenshot / log evidence:** Confirmed in `FocusWidgetProvider.kt:62-64` & `task-2685` `dumpsys appwidget`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/FocusWidgetProvider.kt:40-70`
- **Root cause:** Missing intent extra `"open_tab"` + `TextView` instead of `Chronometer` / periodic refresh.
- **User impact:** Inconsistent deep-link behavior from launcher widget.
- **Recommended solution:** Add `putExtra("open_tab", 1)` to `FocusWidgetProvider.kt:63` and consider `ViewStub`/native `Chronometer` for live active countdown.
- **Verification status:** Verified in source inspection & `dumpsys appwidget`.

---

### `FU-043` — `MoreScreen` Duplicates `Parent Configuration Area` & Lacks About/Version, Help & Onboarding Replay
- **Severity:** `P2`
- **Affected feature:** `More` / Settings Screen (`MoreScreen`)
- **Actual problem:** `MoreScreen` places a `"Parent Configuration Area"` button inside the top `User Age Profile` card (`MoreScreen.kt:228`) AND repeats `"Parent Configuration Area"` again in the grouped list card below (`MoreScreen.kt:421`), while omitting app version (`BuildConfig.VERSION_NAME`), quick FAQ/Help, Support link, and `"Replay welcome guide"`.
- **Expected behavior:** Keep one clean `Parent Configuration Area` entry, add an `About FocusUp` card (`v2.1.0`, `"Replay intro"`, offline privacy summary, support link when published).
- **Reproduction steps:** Open `Insights -> More` -> scroll top to bottom.
- **Screenshot / log evidence:** `10_more_settings_top.png`, `10b_more_settings_bottom.png`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/ui/screens/MoreScreen.kt:227-231, 420-425`
- **Root cause:** Duplicate `onOpenParentArea` triggers added across two adjacent cards while informational/support rows were omitted.
- **User impact:** Confusing duplicate control and no self-service Help / version info on phone.
- **Recommended solution:** Deduplicate `Parent Configuration Area` and add clean `About & Help` row with `BuildConfig.VERSION_NAME` + onboarding reset trigger.
- **Verification status:** Verified visually (`10`, `10b`) & in source.

---

### `FU-044` — Lint `ClickableViewAccessibility` Warning in `BlockingOverlay`
- **Severity:** `P3`
- **Affected feature:** Floating Timer Pill Touch Listener (`BlockingOverlay`)
- **Actual problem:** `BlockingOverlay.kt:324` overrides `setOnTouchListener` on the Floating Timer Pill without calling `v.performClick()` inside `ACTION_UP`.
- **Expected behavior:** Call `v.performClick()` on tap inside `ACTION_UP` so TalkBack/Lint pass cleanly.
- **Reproduction steps:** Run `:app:lintDebug` or inspect `BlockingOverlay.kt:324`.
- **Screenshot / log evidence:** `app/build/reports/lint-results-debug.xml` (`ClickableViewAccessibility`).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/BlockingOverlay.kt:324`
- **Root cause:** Custom drag-vs-tap touch handler omitted `v.performClick()`.
- **User impact:** Accessibility/Lint hygiene warning; screen reader users may miss click semantics on floating pill.
- **Recommended solution:** Invoke `v.performClick()` on non-drag `ACTION_UP` tap cleanly.
- **Verification status:** Verified in Lint XML & source (`BlockingOverlay.kt:324`).

---

### `FU-045` — 45 Remaining Lint Maintenance Warnings (`27 UnusedResources`, `7 GradleDep`, `1 AGP`, `10 PluralsCandidate` tracked in `FU-036`)
- **Severity:** `P3`
- **Affected feature:** Build Hygiene & App Size
- **Actual problem:** `lint-results-debug.xml` reports 27 unused string/drawable resources (accumulated across pre-Sanctuary iterations) and 8 minor Gradle/dependency version notices (`AGP/Gradle 8.13 vs 8.14.8`, `core-ktx`, `compose-bom`, `activity-compose`, `lifecycle`, `billing`, `play-services-ads`, `ump`).
- **Expected behavior:** Remove dead unused strings cleanly (`0` `UnusedResources`) once copy stabilizes and assess dependency upgrades safely against Android 16 compatibility.
- **Reproduction steps:** Read `app/build/reports/lint-results-debug.xml`.
- **Screenshot / log evidence:** Summary table from `lint-results-debug.xml` (`46` total warnings).
- **Relevant source file & line:** `app/build.gradle.kts:53-63`, `gradle/wrapper/gradle-wrapper.properties:3`, `app/src/main/res/values/strings.xml`
- **Root cause:** Legacy pre-redesign resource strings left behind after Organic Sanctuary refactor.
- **User impact:** Slight APK/maintenance bloat; outdated `docs/VERIFICATION.md` claiming 8 warnings.
- **Recommended solution:** Audit & prune unused strings/resources carefully (preserving any needed strings) after copy review.
- **Verification status:** Verified via `:app:lintDebug` XML.

---

### `FU-046` — Repository Documentation Drift (`docs/VERIFICATION.md`, `FEATURE_STATUS.md`, `README.md`)
- **Severity:** `P3`
- **Affected feature:** Project Documentation & QA Traceability
- **Actual problem:** `README.md:3` still states `Version 0.1.0` while Gradle builds `2.1.0`; `docs/VERIFICATION.md` reports stale metrics (`8` lint warnings vs actual `46`, `AppLogicTest 8/8` vs actual `11/11`, `Maps` working prior to V2.1 P0 overlay regression).
- **Expected behavior:** Accurate, commit-pinned docs updated cleanly alongside Stage C verification.
- **Reproduction steps:** Compare `README.md`, `docs/VERIFICATION.md` vs actual `777a9a6` outputs.
- **Screenshot / log evidence:** Read verbatim in `README.md:3`, `docs/VERIFICATION.md:1-34`.
- **Relevant source file & line:** `README.md:3`, `docs/VERIFICATION.md:1-34`, `docs/FEATURE_STATUS.md:1-41`
- **Root cause:** Docs were not refreshed after later `777a9a6` UI/logic commits.
- **User impact:** Misleads maintainers and release reviewers about current test/lint/device status.
- **Recommended solution:** Refresh `docs/VERIFICATION.md`, `FEATURE_STATUS.md`, and `README.md` with accurate Stage C results once fixes pass.
- **Verification status:** Verified in source inspection.

---

### `FU-047` — `BlockingOverlay` Native View Styling & `AppContexts: 14` Allocation Churn Under Flicker
- **Severity:** `P3`
- **Affected feature:** Overlay Visual Consistency & Memory Hygiene (`BlockingOverlay`)
- **Actual problem:** When `FU-001` repeatedly builds and removes `BlockingOverlay` every 1.2s, `meminfo_active_blocking.txt` shows `AppContexts: 14` & `ViewRootImpl: 7` (vs `AppContexts: 5`, `ViewRootImpl: 1` idle); visually `BlockingOverlay` uses legacy Android View `GradientDrawable` rectangles rather than matching the Organic Sanctuary leaf/typography polish (`FocusComponents`/`FocusIllustrations`).
- **Expected behavior:** Single persistent non-flickering overlay window (`ViewRootImpl <= 2`) with refined Organic Sanctuary typography & calm visual balance.
- **Reproduction steps:** Launch blocked app while Accessibility active -> run `dumpsys meminfo com.stillfocus.app`.
- **Screenshot / log evidence:** `meminfo_active_blocking.txt:42-43` vs `meminfo_idle.txt:42-43`; `BlockingOverlay.kt:27-121`.
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/BlockingOverlay.kt:27-121`, `FocusAccessibility.kt:559-600`
- **Root cause:** `FU-001` repeatedly instantiates new overlay layouts every ~1s + non-Compose `BlockingOverlay` builder defaults.
- **User impact:** Extra allocations and less cohesive sanctuary feel during block intervention.
- **Recommended solution:** Fix `FU-001` first, reuse/update single view instance (`updateViewLayout`), and refine typography/spacing to match Organic Sanctuary.
- **Verification status:** Verified via hardware `meminfo` & source.

---

### `FU-048` — Focus Duration Chip Wrapping (`4+2`) & `Shield` Uncategorized 104-App List
- **Severity:** `P3`
- **Affected feature:** `Focus` Duration Selector & `Shield` App Selector (`FocusScreen`, `BlockScreen`)
- **Actual problem:** Six duration chips (`15, 25, 50, 90, 180, 360 min`) wrap into an unbalanced 4 + 2 row (`03_focus_idle.png`), and `Shield -> Apps` displays 104 apps linearly without distraction-category quick chips (`Social`, `Video`, `Games`) or selected-first sorting.
- **Expected behavior:** Even 3×2 or horizontally scrolled duration pills (`HorizontalPager`/`LazyRow` or concise `15m / 25m / 45m / 60m`) and distraction category presets/pinned blocked apps at top of `Shield`.
- **Reproduction steps:** View `Focus` idle screen and `Shield -> Apps`.
- **Screenshot / log evidence:** `03_focus_idle.png`, `06_shield_app_list.png`.
- **Relevant source file & line:** `FocusScreen.kt:588-608`, `BlockScreen.kt:128-141, 544-563`
- **Root cause:** Fixed 6-item `FlowRow` & alphabetical-only `UsageTracker.loadInstalledApps` sort.
- **User impact:** Minor visual imbalance on Focus and tedious scrolling through 104 apps on Shield.
- **Recommended solution:** Group common durations into 1 clean 4-chip row (putting 90m/180m/360m cleanly inside duration slider sheet) and sort selected/blocked apps to top of `Shield` list.
- **Verification status:** Verified visually (`03`, `06`).

---

### `FU-EXT-01` — Unconfigured External Production Services & Website Legal Placeholders
- **Severity:** `External`
- **Affected feature:** Subscriptions, Rewarded Ads SSV, Cloudflare Worker API, Legal Website (`app/build.gradle.kts`, `backend/`, `website/`)
- **Actual problem:** `API_URL` is blank; `ADMOB_APP_ID` / `ADMOB_REWARDED_ID` default to Google's test IDs (`ca-app-pub-3940256099942544...`); `backend/wrangler.toml.example` has `REPLACE_WITH_*`; `website/privacy.html`, `terms.html`, `app-ads.txt.example` contain `[OPERATOR_NAME]` / `[SUPPORT_EMAIL]` / `pub-0000...` placeholders.
- **Expected behavior:** Deploy live Cloudflare Worker + D1, configure Play product `stillfocus_monthly` (`₹15/mo` regional pricing eligibility confirmed), replace AdMob IDs and legal contact details via operator's `~/.gradle/gradle.properties`.
- **Reproduction steps:** Inspect `app/build.gradle.kts:17-20, 67-89`, `backend/wrangler.toml.example`, `website/*.html`.
- **Screenshot / log evidence:** Read verbatim (`app/build.gradle.kts`, `backend/wrangler.toml.example`, `website/*.html`, `10_more_settings_top.png` adult disabled offline).
- **Relevant source file & line:** `app/build.gradle.kts:17-20, 67-89`, `backend/wrangler.toml.example:8-12`, `website/privacy.html:19-22`
- **Root cause:** Pre-launch setup intentionally paused within ₹2,500 budget until code/device blockers pass (`AGENTS.md`).
- **User impact:** Release build (`checkProductionConfig`) correctly fails closed until configured.
- **Recommended solution:** Complete external Play Console / Cloudflare free-tier / AdMob setup only AFTER Stage C code & hardware fixes pass.
- **Verification status:** Verified in build config & source (`checkProductionConfig`).

---

### `FU-EXT-02` — Google Play Store Review Gates Pending (Signing Keystore, Closed Testing, Accessibility & Families Review)
- **Severity:** `External`
- **Affected feature:** Play Console Release Pipeline
- **Actual problem:** Debug build is signed with `CN=Android Debug`; Play App Signing upload keystore, 12-tester/14-day closed test (if required on personal account), Accessibility prominent disclosure video, and Families/Data Safety declarations have not been submitted.
- **Expected behavior:** Signed release AAB (`:app:bundleRelease`) passing all Play Store policy checks and closed-testing gates.
- **Reproduction steps:** Inspect `app/build.gradle.kts:24-44` & `docs/TEST_PLAN.md:40-43`.
- **Screenshot / log evidence:** `apksigner` on `app-debug.apk` + `:app:assembleRelease` unsigned dry-run.
- **Relevant source file & line:** `app/build.gradle.kts:24-44`, `docs/TEST_PLAN.md:40-43`
- **Root cause:** External Play Console prerequisites.
- **User impact:** App cannot be distributed via Google Play yet.
- **Recommended solution:** Keep internal/debug distribution free until Stage C verification succeeds, then enroll Play Console ($25 budget note) and follow `docs/PRODUCTION_SETUP.md`.
- **Verification status:** Verified against repo config.

---

### `FU-PLAT-01` — Infinix XOS OEM Restrictions (`POPUP_BLOCK: deny`, `SmartPanel_handleView`, `Usf_Hiber`)
- **Severity:** `Platform Limitation`
- **Affected feature:** OEM Background Service Persistence & Edge UI Collision (`FocusAccessibility`, `FloatingTimerPill`)
- **Actual problem:** Physical Infinix NOTE 50X 5G runs `com.transsion.smartpanel` (`Window #0 SmartPanel_handleView` visible on right screen edge across screenshots near `y~730`), defaults third-party `POPUP_BLOCK: deny` in `appops`, logs `Usf_Hiber/importantScene`, and showed `2 DEAD ConnectionRecords` before current `FocusAccessibility` bind (`task-2685`).
- **Expected behavior:** Graceful battery/popup guidance + keep `FloatingTimerPill` default X/Y clear of common OEM right-edge swipe handles (`x = 16dp, y = 44dp` top-right currently sits safely above `SmartPanel`, though dragging right/middle collides).
- **Reproduction steps:** Run `cmd appops get com.stillfocus.app` & `dumpsys activity services` on Infinix NOTE 50X 5G.
- **Screenshot / log evidence:** Step 2430 `appops`, `task-2685` `ServiceRecord`, `19_shield_bound.png` (`SmartPanel` handle).
- **Relevant source file & line:** `app/src/main/java/com/stillfocus/app/FocusAccessibility.kt:459-525`, `BlockScreen.kt:250-281`
- **Root cause:** Transsion XOS background hibernation & permission defaults outside app sandbox control.
- **User impact:** Users must manually disable battery optimization for reliable multi-hour background blocking on Infinix/Tecno/Itel devices.
- **Recommended solution:** Keep `BlockScreen` OEM battery warning actionable and add direct App Info / Popup guidance in Help/Shield (`Keep blocking reliable on INFINIX` -> deep-link straight to App Info if ignore battery intent fails).
- **Verification status:** Verified on physical Infinix NOTE 50X 5G.

---

### `FU-UNV-01` — Post-PIN Kids/Adult Live UI, Floating Pill Drag, QS Tile Tap, Widget Tap, TalkBack Swipe & Reboot Persistence Unverified Live
- **Severity:** `Unverified`
- **Affected feature:** PIN-Gated Kids Mode & Adult Plus UI (`KidsAndParentScreen`, `MoreScreen`), `FloatingTimerPill`, `FocusQuickTileService`, `FocusWidgetProvider`, TalkBack live sweep, Physical Reboot (`BootReceiver`)
- **Actual problem:** Live device execution of (a) post-PIN Kids Mode & Adult `18+` Plus cards was skipped to avoid touching/requesting personal Parent PIN; (b) `FloatingTimerPill` drag, manual QS Tile click, `Home Widget` launcher click, and live TalkBack sweep were not reached before Wireless ADB timed out at `20:49` (`task-2693`); (c) `adb reboot` was deferred to avoid dropping Wireless Debugging without interrupting user.
- **Expected behavior:** Verify all 6 items cleanly on physical hardware under user supervision during/after Stage C!
- **Reproduction steps:** Re-enable Wireless Debugging -> verify post-fix under controlled supervision with user unlocking Parent Area if desired.
- **Screenshot / log evidence:** `ui_kids_parent_now.xml` (`Enter Parent PIN`), `task-2685` (`com.google.android.marvin.talkback` installed, `FocusWidgetProvider id=379` & `FocusQuickTileService` registered), `task-2693` ADB disconnect.
- **Relevant source file & line:** `KidsAndParentScreen.kt:103-649`, `MoreScreen.kt:234-324`, `FocusQuickTileService.kt`, `FocusWidgetProvider.kt`, `BootReceiver.kt`, `FocusAccessibility.kt:424-535`
- **Root cause:** User privacy PIN boundary + Wireless ADB idle timeout + Wireless ADB reboot cutoff.
- **User impact:** Runtime confidence on those 6 hardware paths remains code-audited rather than device-observed.
- **Recommended solution:** Run dedicated post-Stage-C hardware acceptance pass covering all 6 remaining scenarios once Wireless Debugging is reconnected.
- **Verification status:** Explicitly tracked as `Unverified Live (Code & Manifest Audited)`.
