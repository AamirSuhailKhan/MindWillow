# Blocking, Overlay, XOS Reliability & YouTube/Browser Engine Report — **MindWillow**

> **Verification Scope:** Pure-Kotlin policy and parser rules are verified across `:core:test` (`63/63` unit/regression tests), plus Android runtime/lifecycle source checks in `:app`. Hardware validation on `Infinix NOTE 50X 5G` (Android 16) awaits **Owner Manual Acceptance** per [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md).

---

## 1. Unified Restriction Engine Precedence (`ModePolicyEngine.evaluate`)

All 24 local built-in modes, custom modes, scheduled rules, daily caps, manual timed blocks, browser rules, and Kids policies converge deterministically through [ModeEngine.kt](../core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt):

1. **OS Safety & Self-Protection (`safePackage`):** SystemUI, Settings, Android core (`android`), emergency/default dialers, launcher, active IME keyboards, `PermissionController`, `PackageInstaller`, and `com.stillfocus.app` are always allowed. Note: in Kids Mode + confirmed `youtubeKidsGuidedDone`, `com.google.android.apps.youtube.kids` follows explicit cap/redirect policy.
2. **Kids Safety & Parent Schedules (`kidsModeActive || schoolSchedule || bedtimeSchedule`):**
   - Highest enforceable boundary; **never** overridden by adult Focus modes, expired reward state, or adult emergency passes.
   - Regular YouTube app or YouTube web hosts redirect cleanly (`BlockAction.KIDS_YOUTUBE_REDIRECT`).
   - Temporary `+15m` caregiver passes (`kidsExceptionUntilElapsedByPkg`) never apply to `YOUTUBE_KIDS_PKG`, and Kids per-app daily usage caps apply even to approved apps.
3. **Independent Timed App Block (`TimedAppBlock` in [LivingGardenPolicy.kt](../core/src/main/kotlin/com/stillfocus/core/LivingGardenPolicy.kt)):**
   - Evaluated **before** adult emergency bypass (`enforceWithoutEmergency = true`) so manual `"Block apps"` rules survive focus transitions, overlay dismissals, and stale adult bypasses.
4. **Merged Active Mode + Concurrent Scheduled Modes:**
   - Computes concurrent active modes safely (strictest-wins conflict union across `blockShorts`, `blockReels`, `apps`, `domains`, `appLimitsMin`, `appLaunchLimits`, and **intersection** across all concurrent `browserAllowlistMode` domain sets).
5. **Adult Non-Strict Emergency Bypass (60s):**
   - Moved **ahead** of Step 4 limits/mode/focus rules cleanly (fixed in recovery commit `4afb1ef`), while preserving strict (`strictMode = true`), `!allowEmergency`, Kids/School/Bedtime schedules, `TimedAppBlock`, and active `youtubeStudyOnly` immunity.
6. **Usage Minute Limits & Daily Launch Limits (`aggregateUsageDetails`):**
   - Lowest positive minute/launch threshold wins (`daily_limit_reached`, `launch_limit_reached`).
   - Fixed intra-app activity-switch inflation in [UsageTracker.kt](../app/src/main/java/com/stillfocus/app/UsageTracker.kt) (`buildRawUsageEvents` collapses `ACTIVITY_PAUSED -> ACTIVITY_RESUMED <= 2,000ms` transitions inside the same open app, ignores stale `ACTIVITY_STOPPED`, and closes open sessions on `SCREEN_NON_INTERACTIVE`).
7. **YouTube / Reels / Browser Content Filtering & 5s Mindful Pause:**
   - Enforces `shouldTriggerMindfulPause` only when no hard block fired across any active mode (`hardBlockedInMode` fixed cleanly across both allowlist and blocklist modes).

---

## 2. Anti-Reopening, Anti-Flicker & Multi-Pane Split-Screen Hardening

Resolved across [OverlayLifecycleController.kt](../core/src/main/kotlin/com/stillfocus/core/OverlayLifecycleController.kt), [WindowEvidencePolicy.kt](../core/src/main/kotlin/com/stillfocus/core/WindowEvidencePolicy.kt), and [FocusAccessibility.kt](../app/src/main/java/com/stillfocus/app/FocusAccessibility.kt):

- **Zero Window Recreation Flicker:** Persistent opaque `FrameLayout` (`PixelFormat.OPAQUE`, `windowAnimations = 0`, `FLAG_NOT_FOCUSABLE`) updates content in place (`UpdateContentInPlace`) instead of tearing down and re-attaching `TYPE_ACCESSIBILITY_OVERLAY`.
- **Reopening Guard (`800ms recentLaunch`):** Blocks aggressive splash/menu re-entry attempts (e.g., Unity/OpenGL games such as `com.JindoBlu.FourPlayers`) across transient OEM overlays (`XBOOST AI`), honoring `!AppRuntimeState.isMainActivityForeground`.
- **Transient & Home-Transition Holds:** Checks genuine Notification Shade evidence (`WindowEvidencePolicy.suspendsOverlay`: `heightFraction >= 0.35f` AND focused/active root), schedules a `390ms` wakeup across `shouldHoldDuringHomeTransition`, and enforces `topApplicationConfirmed` guards so obscured overlays do not drop prematurely.
- **Multi-Pane Split-Screen & PiP (`MultiPaneOverlayPlanner` + `secondaryPaneSlots`):** Inspects `TYPE_APPLICATION` panes ordered by area, keeps secondary restricted panes covered (`MINDFUL_PAUSE` / `KIDS_YOUTUBE_REDIRECT` / `BLOCK_FULL` rendered accurately), avoids clearing `browserTracker` mid-loop, and dispatches `navigateHomeFromBlockedApp(pkg)` cleanly.
- **Reactive Protection Health & XOS Recovery:** `AppRuntimeState` exposes live `StateFlow` signals for `isAccessibilityBound`, `isAccessibilityInterrupted`, and `isShieldTemporarilyPaused`; `FocusAccessibility.onServiceConnected()` primes `bootCount` + prefs off main thread and clears stale `isAccessibilityInterrupted` upon live `evaluate()`.

---

## 3. YouTube Study Mode (`21.47.483` Litho & Anti-Spoofing) & Browser Filtering

Verified in [YouTubeAndBrowser.kt](../core/src/main/kotlin/com/stillfocus/core/YouTubeAndBrowser.kt) (`YouTubeAccessibilityRegistry`, `BrowserSessionTracker`, `parseYouTubeTarget`, `extractBrowserHost`) and [ThirdPartyCompatRegistry.kt](../core/src/main/kotlin/com/stillfocus/core/ThirdPartyCompatRegistry.kt):

- **Fail-Closed Default:** Empty approved YouTube Study list rejects all regular YouTube playback (`youtube_no_approved_items`).
- **Channel / Video / Playlist Isolation & Spoof Resistance:**
  - `parseYouTubeTarget` supports `@handle`, schemeless `youtube.com/...`, `http://`, `youtu.be/<id>`, `/live/<id>`, and `/playlist?list=...`.
  - Channel header extraction combines standard IDs (`STRUCTURED_META_IDS`), `walkChannelHeader` playlist title population, and a bounded 96-node Litho `id=""` header BFS fallback.
  - Video/playlist rules require matching `WATCH_VIDEO` / `PLAYLIST` context plus specific IDs or multi-word hints (`isSpecificVideoTitleHint`), preventing single video rules from unlocking an entire creator's unrelated catalog.
  - Curated defaults normalized (`@ncertofficial`, `@khanacademy`, `@iit -> nptelhrd` alias, `@3blue1brown`, `@mitocw`, `@crashcourse`); Shorts viewpagers (`reel_watch_fragment_root`, `reel_recycler`, `shorts_player_view_pager`) and open Comments sheets (`yt_comments_sheet_open`, `comments_section`) block cleanly.
- **Multi-Window Browser Allowlist & Safe Browsing:**
  - Supported browsers (`SUPPORTED_BROWSERS`: Chrome, Chrome Beta/Dev, Firefox/Fenix/Focus, Edge, Brave, Opera, Samsung Internet, Vivaldi) use per-window `BrowserWindowSnapshot` inspection preserving main URL state when owned cookies/3-dot popups open, trusting bounded `HIDDEN_TOOLBAR_CACHED` scroll states (10s TTL), honoring NTP (`BROWSER_NTP_VIEW_IDS`) only when genuine NTP evidence exists, checking `UNSAFE_TITLE_KEYWORDS` before address-entry grace, and intersecting concurrent `browserAllowlistMode` rules.
  - Unsupported browsers (`isLikelyBrowserPackage` not in `SUPPORTED_BROWSERS`) fail safely (`BLOCK_BROWSER_UNSUPPORTED`) under Safe Browsing or allowlist rules.
- **Honest Third-Party Compatibility Boundaries:** Explicit `ThirdPartyCompatRegistry` surfaces `VERIFIED` (YouTube, Chrome, Brave), `LIMITED_COMPATIBILITY` heuristics (Instagram/Facebook Reels, with 1-tap full-app fallback), and `UNSUPPORTED` sub-feeds (Snapchat Spotlight -> full-app block only). MindWillow never installs MITM proxy certificates or uploads accessibility trees or browser history off-device.
