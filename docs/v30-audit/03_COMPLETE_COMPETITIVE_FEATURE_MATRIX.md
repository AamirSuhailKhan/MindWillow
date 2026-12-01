# Complete Competitive Feature Matrix — 86 Item Rows (`A–D`) + 102 Grouped Areas (`E–J`) (`03_COMPLETE_COMPETITIVE_FEATURE_MATRIX.md`)

**Departments Covered:** `86` individual item rows (`A=24`, `B=25`, `C=18`, `D=19`) + `102` grouped scope areas (`E=15`, `F=17`, `G=14`, `H=22`, `I=16`, `J=18`) = **188 total scope areas**.  
**Honesty Constraint:** FocusUp items modified in V2.4 (`61e1b68..HEAD`) without physical device runs today remain `IMPLEMENTED_NOT_DEVICE_VERIFIED` (`UNVERIFIED` on hardware); Regain measurements requiring live phone trials are `UNKNOWN / PENDING HARDWARE`.

---

## Department A — Focus & Productivity (A01–A24)

| ID | Feature | Regain Evidence | FocusUp Location & Status | Position | Gap / Action |
|---|---|---|---|---|---|
| A01 | Countdown Timer | Play (Free, Confirmed) | `FocusScreen`, `Store` (**Verified V2.3**) | Comparable | Verified 1–720m |
| A02 | Stopwatch Mode | Play (Free, Confirmed) | `FocusScreen`, `ActiveModeClock` (**Verified V2.3; fixed `advancedMode` forwarding**) | Comparable | Keep parity |
| A03 | Pomodoro Timer | Play (Free, Confirmed) | `FocusScreen`, `PomodoroCompletionPolicy` (**Verified V2.3; isolated from Modes tab**) | Comparable | Verified |
| A04 | Short Breaks (5m) | Play (Free, Confirmed) | `FocusScreen`, auto/manual `STANDALONE_BREAK_ID` (**Verified V2.3**) | Comparable | Verified |
| A05 | Long Breaks (15m+) | Play (Free, Confirmed) | `FocusScreen` `onStartLongBreak` (**Implemented V2.4**) | Comparable | Verify on device |
| A06 | Custom Durations | Play (Free, Confirmed) | Slider + presets `5..720m` (**Verified V2.3**) | Comparable | Keep `1..720m` D1 parity |
| A07 | Pause & Resume | Play (Free, Public Listing) | `Store.pauseOrResumeActiveModeLocked` (**Fixed reboot pause offset**) | Comparable Locally · **Hardware Pending** | Reboot pause test pending |
| A08 | Background Operation | Play (Confirmed) | `AlarmManager` + Foreground notification (**Verified V2.3**) | Comparable | Verified |
| A09 | Screen-Off Operation | Play (Confirmed) | `ELAPSED_REALTIME_WAKEUP` + AudioFocus (**Verified V2.3**) | Comparable | Verified |
| A10 | Reusable Session Templates | Play (Confirmed) | `StudyCatalog.defaultTemplates` + custom DB CRUD (**Fixed active-switch override drop**) | Comparable | Device QA pending |
| A11 | Session Subjects / Tags | `regain-legal` (Confirmed) | `subjects` table (`General` + custom) (**Verified V2.3**) | Comparable | Verified |
| A12 | Focus Intention | Play (Confirmed) | `sessions.intention` / `active_mode.intention` (**Fixed `advancedMode` & template pass**) | Comparable | Verify on phone |
| A13 | Daily / Exam Goals | `regain-legal` (Confirmed) | `goal` `15..720m` + Insights Goal Picker (**Verified V2.3**) | Comparable | Verified |
| A14 | Focus History Log | `regain-legal` (Confirmed) | `sessions` SQLite table + History Dialog (**Verified V2.3**) | Comparable | Verified |
| A15 | Session / Study Notes | `regain-legal` (Confirmed) | `youtube_study_rules.note` on Study items (**Implemented V2.4**) | Comparable | Device QA |
| A16 | Ambient Sounds | Play (Free/Pro, Confirmed) | Synthesized Rain/Wind/Brown (`AmbientAudioService`) (**Fixed rotation kill & pause sync**) | Comparable (Regain richer library) | Consider lofi OGG packs later |
| A17 | Soundscapes Variety | Play science-backed lofi/nature (Pro) | 3 procedural tracks only (**Verified V2.3**) | **Regain Stronger** | Offline safe procedural audio stays free |
| A18 | Floating Timer Overlay | Play (Confirmed) | Draggable `FloatingPill` (**Fixed RTL `Gravity.RIGHT` & 48dp targets**) | Comparable | Verify on device |
| A19 | Home Screen Widgets | Play (Confirmed) | `FocusWidgetProvider` (**Fixed `goAsync()` cold hydration & negative clock**) | Comparable | Owner manual pin pending |
| A20 | Quick Settings Tile | Android OS QS (Inferred) | `FocusQuickTileService` (**Fixed expiry reconciliation & allowlist safety**) | Comparable | Live tile verify pending |
| A21 | Chronometer Notification | Play (Confirmed) | `FocusScheduler.syncOngoingSessionNotification` (**Verified V2.3**) | Comparable | Verified |
| A22 | Session Completion Art | Play/Rega (Confirmed) | `SessionCompleteArt` dialog (**Implemented V2.4**) | Comparable | Screenshot review |
| A23 | Streak & Consistency | Play / `studyduo` (Confirmed) | 28-day heatmap + daily streak (`StatsScreen`) (**Verified V2.3**) | Comparable | Verified |
| A24 | Custom Themes | Pro Themes (Play, Confirmed) | 3-state `System/Light/Dark` + working 8 `mode.colorHex` swatches (**Fixed tint bug**) | Comparable | Device check |

## Department B — Application Blocking (B01–B25)

| ID | Feature | Regain Evidence | FocusUp Location & Status | Position | Gap / Action |
|---|---|---|---|---|---|
| B01 | Entire App Blocking | Play (Free/Pro, Confirmed) | `ModePolicyEngine.BLOCK_FULL` (**Verified V2.3**) | Comparable | Retest after flicker fixes |
| B02 | Scheduled Blocking | Play (Free limited / Pro unlimited per public listing) | Unlimited `plans` + per-mode schedules (**Verified V2.3; reboot pending**) | **Differs in Pricing Tier (Untested Live Parity)** | Reboot test pending |
| B03 | Immediate One-Tap Block | Play (Confirmed) | `Modes` -> Quick Start (`study`) (**Verified V2.3**) | Comparable | Verified |
| B04 | Daily Time Limits | `UsageStatsManager` (Confirmed) | `ModeConfig.appLimitsMin` + legacy limits (**Verified V2.3**) | Comparable | Boundary tests |
| B05 | Daily Opening Limits | Pro / Wellbeing parity (Inferred) | `ModeConfig.appLaunchLimits` (**Implemented; unverified live**) | Comparable | Live launch-cap stress test |
| B06 | App Allowlist Modes | Play (Confirmed) | `Reading`, `Deep Focus`, `Kids`, Custom allowlists (**Verified V2.3**) | Comparable | Empty allowlist safety verified |
| B07 | App Blocklist Modes | Play (Confirmed) | `Study`, `Work`, `Detox` (**Verified V2.3**) | Comparable | Verified |
| B08 | Overlapping Rule Merge | Strictest wins (Inferred) | Active mode + scheduled modes + legacy merge (**Unit verified**) | Comparable | Device multi-rule test |
| B09 | Detection Latency | Target <300ms (Pending black-box benchmark) | `FocusAccessibility` (`notificationTimeout=50` + `windowEvalCoalescer`) (**Unmeasured**) | **Unknown (Hardware Pending)** | Benchmark vs Regain on Infinix |
| B10 | Overlay Visual Stability | Steady overlay target | Hardened (`windowAnimations=0`, `TYPE_SYSTEM` height gate, Home/obscured hold) (**Unverified post-fix**) | **Regain Stronger Until Verified** | Reproduce & capture 60s video on Infinix |
| B11 | Blocking Card Polish | Clean Rega block UI | **Organic Sanctuary `BlockingShieldStyle`** (`88dp` icon, context badges, custom adult quote) (**Implemented V2.4**) | Comparable | Visual QA on phone |
| B12 | Emergency Exit Option | Emergency override (Inferred) | 60s per-package bypass (locked out in Kids & `allowEmergency=false`) (**Fixed `allowEmergency` policy**) | Comparable | Test emergency lock |
| B13 | Commitment Strict Delay | Regain Pro Strict Lock | 10s monotonic `elapsedRealtime` delay + PIN Kids lock (**Fixed wall-clock bypass**) | Regain Stronger vs OS Uninstall | Honest copy (no irreversible lock claim) |
| B14 | Protected Rule Edits | Pro Strict Lock | Strict/scheduled lock on Study Library edits (**Implemented V2.4**) | Comparable | Test live |
| B15 | Temporary Caregiver Pass | FocusUp Kids unique (`15m` pass) | `ParentArea` `+15m pass` (**Closed both inline & `showTempPassPicker` routes for `YOUTUBE_KIDS_PKG`**) | **Architecture Differs (Dedicated Kids Feature)** | Live child test pending |
| B16 | Mindful Pause Countdown | Pause intervention (Inferred) | 5s breathing pause (`MINDFUL_PAUSE`) + 5m pass (**Verified V2.3**) | Comparable | Verified |
| B17 | Rapid Repeated Launches | Target <300ms zero flash | `HomeTransition` + coalescer (**Pending 20-launch test**) | **Pending Physical Benchmark** | Run 20x launch test |
| B18 | Recent Apps / Overview | Accessibility transition | `TYPE_WINDOW_STATE_CHANGED` + `Keyguard` + `TYPE_SYSTEM` (**Fixed transient drop**) | Comparable | Device Recents stress test |
| B19 | Deep Link Intents | Chrome/YT links | Intent launches caught by `TYPE_WINDOW_STATE_CHANGED` (**Verified V2.3**) | Comparable | Retest deep links |
| B20 | Notification Launch Catch | App launches via notification | Window transition catch (**Unverified explicitly**) | Comparable | Test notification launch |
| B21 | Split-Screen Pane Blocking | Unknown / Platform-dependent | Multi-pane `MultiPaneOverlayPlanner` + `secondaryPaneSlots` for >1 simultaneous blocked pane & resize `updateViewLayout` (**Fixed V3.0 challenge!**) | **Implemented Locally (OEM Multi-Window Hardware Pending)** | Test split-screen & two-blocked-apps on Android 16 |
| B22 | Freeform / Floating Windows | Desktop/OEM windows | Covered via `visiblePanes` `TYPE_APPLICATION` loop (**Implemented**) | Comparable | OEM XBoost/floating test |
| B23 | Picture-in-Picture (PiP) | Unfocused overlay windows | Covered via `visiblePanes` iteration (**Implemented**) | Comparable | Test YouTube PiP |
| B24 | OEM Fullscreen Game Exit | Standard Home action | `CATEGORY_HOME` launcher fallback for `FourPlayers` (**Verified V2.3; Regain not benchmarked**) | **Verified Locally at V2.3 (`ec51501`)** | Keep Infinix XBoost guard |
| B25 | Service Health & Recovery | Battery & Accessibility prompts | 6-stage `ShieldStatusEvaluator` + sideload restricted guide (**Verified V2.3; EN/HI `selective_desc` fixed**) | **Verified Locally at V2.3 (`ec51501`)** | Complete manual reboot test |

## Department C — Digital Distraction Controls (C01–C18)

| ID | Feature | Regain Evidence | FocusUp Location & Status | Position | Gap / Action |
|---|---|---|---|---|---|
| C01 | YouTube Shorts Block | Pro (Play, Confirmed) | `YouTubeAccessibilityRegistry.shortVideo()` (**Verified V2.3; fixed idle legacy toggle**) | Comparable (Free in FocusUp!) | Live YT version check |
| C02 | YouTube Home Feed Block | Pro (Play, Confirmed) | Strict / `ytBlockHome` feed blocking (**Verified V2.3**) | Comparable | Verified |
| C03 | YouTube Study Mode | Pro (Play, Confirmed) | `youtube_study_rules` + `StudyLibrarySection` (**Channels Verified V2.3; fixed editable video label**) | Comparable (Free in FocusUp!) | Test live video/playlist labels |
| C04 | Approved Channels | Pro (Confirmed) | `@handle` / URL parsing + metadata match (**Verified V2.3**) | Comparable | Verified |
| C05 | Approved Single Videos | Pro (Inferred) | Video ID URL + custom match label (**Fixed: added custom label input**) | Partial -> Improved | Test video playback |
| C06 | Approved Playlists | Pro (Inferred) | Playlist ID + custom match label (**Fixed: added custom label input**) | Partial -> Improved | Test playlist playback |
| C07 | YouTube Comments Block | Pro (Confirmed) | `comment_composer` / engagement IDs (**Code ready; pending non-kids video test**) | Pending Verification | Test on video WITH comments |
| C08 | Instagram Reels Block | Pro (Play, Confirmed) | `clips_*`/`reels_*` view IDs + 1-tap full IG block fallback (**Implemented**) | **Limited Compatibility** | Verify against current IG APK |
| C09 | Instagram Feed Restriction | Full IG / Reels | Full app block in Detox / Shield (**Verified V2.3**) | Comparable | Document sub-feed boundary |
| C10 | Facebook Reels Block | Pro (Inferred) | Heuristic IDs + 1-tap full FB fallback (**Implemented**) | **Limited Compatibility** | Verify against installed FB |
| C11 | Snapchat Spotlight Block | Reported in Play/Rewise (Inferred) | **Full-app block only** (`ThirdPartyCompatRegistry.UNSUPPORTED` for Spotlight) | **Regain Stronger (If Active)** | Honest compatibility card added |
| C12 | Supported App Registry | Internal config (undisclosed) | `ThirdPartyCompatRegistry.kt` + Shield badge (**Added V3.0**) | **Transparent Local Status Registry** | Expand as versions tested |
| C13 | Social Media Restrictions | Play (Free/Pro) | `Social Media Detox`, `Digital Minimalist`, limits (**Verified V2.3**) | Comparable | Verified |
| C14 | Gaming Restrictions | Play (Confirmed) | `Gaming Detox`, `FourPlayers` fallback (**Verified V2.3**) | Comparable | Verified |
| C15 | Website Domain Blocklist | Pro (Play, Confirmed) | `legacyDomains` + Mode `domains` (**Fixed idle legacy enforcement!**) | Comparable | Test live domain block |
| C16 | Browser Allowlist Mode | Pro (Public Play Listing) | `BrowserSessionTracker` (`Chrome 158`, `Brave 1.100` tested at `ec51501`; Regain untested live) | **Verified Locally at V2.3 · Free Tier** | Preserves hidden toolbar + 3-dot menu |
| C17 | Adult / Unsafe Categories | Pro Adult Block (Play, Confirmed) | 5 free `DomainCategory` sets (`ADULT_UNSAFE`, etc.) (**Implemented**) | Comparable (Free in FocusUp!) | Live category verification |
| C18 | Notification Blocker / Whitelist | **`NotificationListenerService`** (`Play`, Confirmed) | **Missing** (Auto-DND Focus policy only via `DndHelper`) | **Regain Stronger** | Plan optional `NotificationListenerService` for V3.1 |

## Department D — Education & Planning (D01–D19)

| ID | Feature | Regain Evidence | FocusUp Location & Status | Position | Gap / Action |
|---|---|---|---|---|---|
| D01 | Educational Discovery | Exam tracks onboarding (`regain-legal`) | 6 official channels (`StudyCatalog`) (**Implemented V2.4**) | Comparable Offline | Live YouTube API unconfigured (`OfflineKeyless`) |
| D02 | Subject Selection | `regain-legal` (Confirmed) | DB `subjects` + `StudyCategory` (18 categories) (**Verified V2.3 / Expanded V2.4**) | Comparable | Verified |
| D03 | Exam Preferences | `regain-legal` (`JEE/NEET/UPSC/CAT`, Confirmed) | `study_preferences` (**Connected UI -> Recommendations + Curation V3.0!**) | Comparable | Device check |
| D04 | Learning Goals & Level | Onboarding (`regain-legal`) | `school_level` + `learning_goal` UI fields wired (**Fixed V3.0!**) | Comparable | Verify UI persistence |
| D05 | Study Task Planner | To-dos & tags (`regain-legal`) | `PlanScreen` Today checklist + priorities (**Verified V2.3**) | Comparable | Verified |
| D06 | Subjects Manager | `regain-legal` (Confirmed) | `Plan -> Subjects & Schedules` (**Verified V2.3**) | Comparable | Verified |
| D07 | Chapters Tracker | Syllabus checklist | `chapters` SQLite + `30/45/60/90m` target chips (**Target display & weight wired**) | **Unit Verified Locally · Hardware Pending** | Verified code |
| D08 | Syllabus Completion | Progress checkboxes | Completed vs pending chapters (**Verified V2.3**) | Comparable | Verified |
| D09 | Exam Countdown | Exam date profiles (Play, Public Listing) | Soft Honey `"Upcoming exam"` card (**Verified V2.3**) | Comparable | Verified |
| D10 | Weekly Calendar Strip | Schedule planner (`Play`) | 7-day strip (`PlanScreen`) (**Verified V2.3**) | Comparable | Filters recurring plans cleanly |
| D11 | Timetable Generator | Daily study plan | `generateStudyTimetable()` weighted by exam + chapter minutes + `"Focus"` launch (**Unit Verified; Kids guard added**) | **Unit Verified Locally · Hardware Pending** | Test launch flow |
| D12 | Recurring Study Schedules | Play (Pro unlimited) | `plans` table + `daysMask` (**Verified V2.3**) | Comparable (Free unlimited) | Free unlimited |
| D13 | Lecture-Linked Tasks | Study workflows | `tasks.source_rule_id` + **`"Open lesson"` policy-gated launcher (`canLaunchYouTubeLesson`)** + backup ID remap | **Unit Verified Locally · Hardware Pending** | Test roundtrip |
| D14 | Lecture Notes | Session/resource notes (`regain-legal`) | `youtube_study_rules.note` dialog + edit label (**Fixed V3.0!**) | Comparable | Device QA |
| D15 | Saved Lessons | Saved library | `youtube_study_rules` + Favorite toggle (**Implemented V2.4**) | Comparable | Device QA |
| D16 | Playlists Management | Playlist links | `YouTubeRuleKind.PLAYLIST` + custom match label (**Fixed V3.0**) | Comparable | Device QA |
| D17 | Continue Learning Shelf | Recent items | `last_opened_at` horizontal cards (**Verified SQLite + backup export V3.0!**) | Comparable | Device QA |
| D18 | Revision Scheduling | Daily revision fallback | `TimetableReasonType.DAILY_REVISION` (**Verified V2.3**) | Comparable | Verified |
| D19 | Subject Focus Breakdown | Analytics by tags (`regain-legal`) | `FocusScreen` subject picker + `Insights` history (`subject`) (**Verified V2.3**) | Comparable | Aggregate pie/bar by subject nice in V3.1 |

## Department E — Digital Wellbeing (`E01–E15`, Grouped Summary — `15` Scoped Areas)

- **E01–E07 (Screen Time, Usage Charts, 28d Heatmap, App Usage, Interceptions, Goal Rings):** Focus/Screen Time/Heatmap/Goals verified at `ec51501`; **Shield Interceptions** now uses **restriction-episode tracking** (`OverlayLifecycleController.shouldRecordRestrictionEpisode`, replacing blind 15s dedup so deliberate relaunches 1s apart are counted while notification-shade/volume popups and rotations are deduplicated) + range filtering (`Today`/`7d`/`30d`) + `"Clear history"` button + `Dispatchers.IO` usage loading (`StatsScreen`). Still zero synthetic Focus Score / Brain Health / Time Saved hallucinations.
- **E08–E15 (Detox, Mindful, Sleep, Reading, Bedtime Cue):** All built-in modes live offline; **`Gentle bedtime cue`** schedules a 21:30 local reminder notification (`FocusScheduler.scheduleBedtimeReminder` + `FocusAlarmReceiver.ACTION_BEDTIME_REMINDER` + `BootReceiver` re-sync; pending live device verification).

## Department F — Kids & Family (`F01–F17`, Grouped Summary — `17` Scoped Areas)

- **F01–F17 (Kids Dashboard, Caregiver PIN Lockout, Recovery Rotation, Biometrics, App Caps, School/Bedtime, Family Link + YouTube Kids, Child Ads Isolation):** Dedicated offline Caregiver + Kids Mode flows (`Regain` targets adult/student self-control without dedicated PIN/Kids Mode per public listings). **Hardened in V3.0:** Removed BOTH `+15m pass` routes on `YOUTUBE_KIDS_PKG` (inline & `showTempPassPicker`), bounded `PinLockoutPolicy` + `KeystoreMutationGuard`, off-main-thread PBKDF2 + `clearPassword()`, clipboard `EXTRA_IS_SENSITIVE`, honest naming of Kids tiles as **`Offline guided activity timers`** (`Quiet Reading Timer`, `Number Practice Timer`, `Sketch & Create Timer` + `Calm Breathing`), and Hindi overlay mode localization (`Kids Bedtime` / `School Schedule`).

## Department G — Social Productivity (`G01–G14`, Grouped Summary — `14` Scoped Areas)

- **G01–G14 (Study Groups, Multiplayer Focus Rooms, Friends, Leaderboards, Weekly Leagues, Reactions, Nudges, Referrals):** **Regain Significantly Stronger.** FocusUp intentionally keeps `group_study` as `"Preview (Future)"` (`futureScoped = true`) without fake bots or unmoderated child-accessible rooms. Requires future Cloudflare Durable Objects/KV + moderation budget beyond `₹2,500`.

## Department H, I, J — Product Experience, Commercial & Engineering Summary (`56` Grouped Areas: H `22` · I `16` · J `18`)
- **Design & Accessibility (`H01–H22`):** *Organic Sanctuary 2.0*, bundled `Plus Jakarta Sans` + `Inter`, 100% EN/HI (`740` strings + `29` plurals in both `values` and `values-hi`), `1.0x..2.0x` font scaling, Landscape `NavigationRail`, `48dp+` Floating Pill controls, TalkBack pane titles. Owner visual/screenshot acceptance pending physical session.
- **Commercial (`I01–I16`):** `INR 0 / 2,500` extra spent; `adfree` hides non-functional Plus subscribe buttons unless `ADS_ENABLED` / `API_URL` configured; `monetized` adult `18+` UMP + `INR 15/mo` + 60m SSV ready behind external deployment gates.
- **Engineering Quality (`J01–J18`):** `:core:test` `46/46`, `testAdfreeDebugUnitTest` `18/18`, `testMonetizedDebugUnitTest` `18/18`, Node backend `10/10`, `0` Kotlin compiler warnings/errors, `0` Lint errors (`10` warnings: `8` Gradle/dependency advisories + `2` physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices), `0` `AD_ID`/`WorkManager`/`MobileAds` in `adfree` manifests or DEX, `SQLite v8`, backup `schema = 6` verified end-to-end via shared `LocalBackupCodec` production code.
