# FocusUp (`com.stillfocus.app`) — Complete Consolidated Master Report (Competitive Benchmark, V3.0 Audit, Fixes, Modes Matrix, Performance & Verification)

**Date:** `2026-12-01`  
**Milestone:** `V2.4 Candidate + V3.0 Independent Steelman Audit`  
**App Identity:** `com.stillfocus.app` · `versionName = "2.3.0"` · `versionCode = 4` · SQLite `v8` · Backup `schema = 6`  
**Git History:** Stage E Physical Baseline `ec51501` -> V2.4 Patch `774924f` -> `61e1b68` -> V3.0 Checkpoint #1 `d9fa461` -> V3.0 Checkpoint #2 `c0eb66e`  
**Variants:** `adfree` (default, strictly offline & ad-free) · `monetized` (adult `18+` UMP + Play Billing `stillfocus_monthly` + Cloudflare Worker/D1)  
**Target Budget:** `INR 2,500` total ceiling · `INR 0` extra spent  
**Physical Hardware Status:** Previous hardware baseline passed on **Infinix NOTE 50X 5G** (Android 16 / API 36, `720×1600`, `280 dpi`) at **`ec51501`**. Wireless ADB was disconnected today (`adb devices -l` empty), so **all post-`ec51501` V2.4/V3.0 builds are honestly classified as `UNIT/BUILD VERIFIED · DEVICE UNVERIFIED`** until retested on the phone.

---

## Table of Contents

1. [Executive Verdict & Scorecard](#1-executive-verdict--scorecard)
2. [Regain & Rewise Competitor Research (Steelman View)](#2-regain--rewise-competitor-research-steelman-view)
3. [Deep Technology Stack Comparison & Migration Verdict](#3-deep-technology-stack-comparison--migration-verdict)
4. [Complete Competitive Feature Matrix (Departments A–J)](#4-complete-competitive-feature-matrix-departments-aj)
5. [Competitive Gap Prioritization & Product Strategy](#5-competitive-gap-prioritization--product-strategy)
6. [Zero-Fake-Functionality Execution Chain Audit & Engineering Fixes](#6-zero-fake-functionality-execution-chain-audit--engineering-fixes)
7. [Authoritative Master Issue Tracker (`FU-301..FU-312`) & Feature Status](#7-authoritative-master-issue-tracker-fu-301fu-312--feature-status)
8. [All 24 Built-In Modes + Preview Verification Matrix](#8-all-24-built-in-modes--preview-verification-matrix)
9. [Exact Automated Build, Test, Lint, APK, Variant & Performance Proof](#9-exact-automated-build-test-lint-apk-variant--performance-proof)
10. [Commercial Economics (`INR 15/mo`), Infrastructure Scaling & Roadmap](#10-commercial-economics-inr-15mo-infrastructure-scaling--roadmap)
11. [Infinix NOTE 50X 5G Physical Acceptance & Regain Benchmark Plan](#11-infinix-note-50x-5g-physical-acceptance--regain-benchmark-plan)

---

## 1. Executive Verdict & Scorecard

### Current Release Decision: **NOT YET READY FOR PUBLIC PLAY RELEASE — READY FOR INFINIX HARDWARE & REGAIN BENCHMARK ACCEPTANCE**

1. **Automated Engineering Gate (`2026-12-01`):** **PASSING** (`:core:test` `42/42`, `:app:testAdfreeDebugUnitTest` `18/18`, `:app:testMonetizedDebugUnitTest` `18/18`, Node backend `10/10`, `0` Kotlin compiler warnings/errors, `0` Lint errors, `adfreeRelease` R8 APK built cleanly, `0` Ads/AdServices/WorkManager entries in `adfree` DEX or manifests).
2. **Audit Repairs Completed (`d9fa461` & `c0eb66e`):** Every broken, disconnected, or misleading execution chain discovered in `61e1b68` has been fixed in source — including Backup `schema = 6` preview/import remapping, 9 overlay flicker vectors, split-screen/PiP bypass, wall-clock strict/PIN bypasses, reboot paused-clock drift, ignored swatch colors, broken Hindi mode title, non-working Kids YT `+15m` pass, disconnected `StudyPreferences`, unclickable Plan linked tasks, unscheduled bedtime notifications, main-thread PBKDF2/Stats I/O, `ThirdPartyCompatRegistry`, and Play Accessibility/Plus copy accuracy.
3. **Why FocusUp Can Beat Regain/Rewise:** Zero mandatory login, strict offline privacy (`adfree` flavor), free access to all 24 modes, Pomodoro, ambient sounds, Shorts/Reels filters, 5 Safe Browsing categories, Study Library + linked tasks/timetable launch, bilingual EN/HI (`736` strings + `29` plurals), and true hardware-Keystore Caregiver PIN + Kids Mode + YouTube Kids isolation.
4. **Why Regain/Rewise Is Currently Stronger:** Mature `5M+` Play field testing, live social accountability (`Focus Rooms`, weekly leagues, `Rega` mascot, referrals), per-app `NotificationListenerService` notification filtering, live iOS `FamilyControls` app, and an unverified flicker lead on FocusUp until `20x` Infinix retesting + side-by-side Regain latency checks pass.

| Dimension | FocusUp Current Rating | Regain / Rewise Benchmark | Evidence Basis |
|---|---|---|---|
| **Offline Core Privacy (`adfree`)** | **Strong (`9.0 / 10`)** | Lower (Cloud accounts + Supabase + FCM push) | Zero login, `0` AD_ID/MobileAds/WorkManager DEX entries in `adfree`, Android Keystore `SecureVault` |
| **Core Blocking Reliability** | **Pending Hardware Retest (`6.5 -> Target 9.0`)** | Strong (`4.6★` / 5M+ Play users) | Fixed 9 flicker/race/split-screen vectors in code; cannot award 9/10 until Infinix 20x launch + Regain benchmark pass |
| **Strict Commitment Security** | **Good (`8.0 / 10`, Honest Bounds)** | Stronger vs OS Uninstall (`Pro`) | Fixed wall-clock `elapsedRealtime` cheat & Kids lock; honestly admits OS uninstall/Settings boundaries |
| **YouTube Study & Educational Tools** | **Good Offline (`8.0 / 10`)** | Comparable (YouTube Study `Pro`) | 6 verified channels, Study Library notes/favorites/linked-lesson tasks/timetable launch, editable video match labels; keyless live API deferred |
| **Kids Mode & Parental Safety** | **Differentiated Advantage (`8.0 / 10`)** | Minimal / Non-focus | Dedicated Kids dashboard, hardware-Keystore Caregiver PIN, Family Link/YT Kids checklist; needs supervised live child run |
| **Social Accountability** | **Deferred (`1.0 / 10`)** | **Very Strong (`9.5 / 10`)** | Focus Rooms, weekly leagues, Rega companion, referrals absent within `₹2,500` ceiling |
| **UI/UX & Bilingual Polish** | **Strong (`8.5 / 10`)** | Polished Commercial UI | Organic Sanctuary 2.0, custom Canvas art, `mode.colorHex` swatches fixed, EN/HI parity, `2.0x` font scaling, TalkBack semantic fixes |
| **Commercial & Production Infra** | **Pre-Release (`4.0 / 10`)** | Mature Production | Backend tests `10/10` pass, release `preMonetizedReleaseBuild` fails closed until owner provisions Worker, `$25` Play, keystore, & legal domains |

---

## 2. Regain & Rewise Competitor Research (Steelman View)

**Research Scope (`2026-12-01`):** Strictly public Google Play / App Store listings, official product & legal web pages, and disclosed platform privacy declarations. **Zero binary reverse-engineering, private endpoint probing, or fabricated telemetry.**

| Attribute | Regain (Original / Flagship) | Rewise (Rebranded / Companion Listing) | Regain / Rewise iOS |
|---|---|---|---|
| **App Name** | *Regain: Study Timer for Focus / Screen Time & App Blocker* | *Rewise: Study Focus, App Block* (transitioning Regain identity) | *Rewise: Study Focus, App Block* |
| **Developer Identity** | EpowerX Labs Private Limited (`epowerxlabs`, founders known for *Where Is My Train*) | EpowerX Labs Private Limited (accounts, features & PRO subscriptions carry over per Rewise FAQ) | Aariz Rasheed / EpowerX Labs publisher association on App Store |
| **Package / Store ID** | `ai.regainapp` (and companion reference `ai.regainapp.focus`) | `com.reewise.app` (Play listing noted in `regain-legal` docs alongside `ai.regainapp.focus`) | App Store `id6476609951` |
| **Platform** | Android | Android | iOS |
| **Verified Reach & Rating** | `5,000,000+` Play downloads (3M+ marketing cite), ~`4.6★` across `130,000+` reviews | Shared/carried ecosystem | Active App Store listing |
| **Latest Public Update Window** | Rolling weekly/monthly cadence; late November 2026 updates observed | Synced via `regain-legal.vercel.app` | Ongoing updates |
| **Monetization & Pricing** | Pro ~`₹84–₹199/month` (`₹199` list), ~`₹299–₹999/year` (`₹999` list), plus referral perks & promo bundles | Carries over PRO entitlements | Apple In-App Purchase via RevenueCat |
| **Refund Policy** | Android: 24-hour refund window (`subscriptions@regainapp.ai` / Google Play). iOS: Apple `reportaproblem.apple.com` only | Same EpowerX Labs legal framework | Apple standard refund portal |
| **Primary Public Sources** | `https://play.google.com/store/apps/details?id=ai.regainapp`, `ai.regainapp.focus`, `https://www.regainapp.ai/`, `https://regainapp.ai/legal/refund-policy/` | `https://regain-legal.vercel.app/privacy`, `https://regain-legal.vercel.app/support` | `https://www.regainapp.ai/legal/privacy-policy-ios/`, `https://apps.apple.com/app/id6476609951` |

### Free vs Paid Regain Capabilities & Steelman Strengths

- **Regain Free Tier:** Focus/Stopwatch/Pomodoro timers, basic screen-time usage insights, core app tracking, onboarding with "Rega" companion, guest/Google/Apple sign-in, limited schedules, focus rooms/leaderboards entry, home widgets.
- **Regain / Rewise Pro:** **Strict Mode** (prevents quitting or uninstall bypass until session ends), **Reels & Shorts sub-feed blocking**, **YouTube Study Mode**, **Website & Adult Content blocking**, **unlimited schedules**, **science-backed focus music/themes**, **notification whitelist/blocker controls**.
- **Why Students Choose Regain/Rewise:**
  1. **Instant exam-aspirant fit (`JEE/NEET/UPSC/CAT`):** Focus-room accountability, weekly leagues, nudges/reactions, and mascot personality (`Rega`) lower isolation during long solo prep.
  2. **Surgical short-video blocking:** Blocking Reels/Shorts while keeping Instagram/YouTube usable receives consistently high user praise.
  3. **Polished onboarding & clarity:** Blocked screens clearly identify what was blocked and why without developer jargon.
  4. **Cross-platform coverage:** Native Android + iOS (`FamilyControls`) parity for students using iPad + Android phone.

---

## 3. Deep Technology Stack Comparison & Migration Verdict

**Classification Scale:** `1. Officially Confirmed` | `2. Publicly Observable` | `3. Reasonable Technical Inference` | `4. Third-Party Reported` | `5. Unknown`

| Layer | Regain / Rewise Public Stack & Evidence | FocusUp (`com.stillfocus.app`) Implementation | Advantages & Disadvantages | Recommendation & Migration Verdict |
|---|---|---|---|---|
| **Android Language & UI** | Native Android app; exact Compose/XML ratio `5. Unknown` | Native **Kotlin + Jetpack Compose M3** (`compose-bom:2025.10.01`, `minSdk 26`, `targetSdk 36`) | Compose yields compact APKs (`3.14 MB` R8 `adfreeRelease`), smooth Canvas art, instant dark/2.0x scaling | **Keep Kotlin + Compose.** Zero Flutter/RN rewrite needed. |
| **Android Blocking Service** | **AccessibilityService** (`1. Officially Confirmed` in `regain-legal/privacy`: checks foreground apps, Shorts/Reels & URLs strictly on-device, never uploaded) | **`FocusAccessibility`** + pure **`ModePolicyEngine`** + **`OverlayLifecycleController`** | Equal OS foundation; Regain relies on mature Play production tuning | **Keep AccessibilityService.** Hardened (`windowAnimations=0`, `KeyguardManager`, `TYPE_SYSTEM` height gate, split-screen multi-pane, Home/obscured holds). |
| **App Usage Metrics** | **Android UsageStatsManager** (`1. Officially Confirmed`) | **`UsageTracker.kt`** (`UsageStatsManager`, bounded LruCache 6 MB icons) | Same OS API capability | **Keep `UsageStatsManager`.** Moved Compose Stats queries to `Dispatchers.IO`. |
| **Notification Filtering** | **NotificationListenerService / Whitelist** (`2. Publicly Observable` in Store features) | Auto-DND via `ACCESS_NOTIFICATION_POLICY` only (`DndHelper`) | Regain can mute specific apps while whitelisting calls/mentors; FocusUp uses coarse DND | **Optional scoped `NotificationListenerService` planned for V3.1 (`Priority P2`).** |
| **Blocking Overlay Surface** | System overlay (`TYPE_ACCESSIBILITY_OVERLAY` / `TYPE_APPLICATION_OVERLAY`, `3. Inference`) | **`BlockingOverlay.kt`** custom Android `View` host inside **`FrameLayout`** (`PixelFormat.OPAQUE`) | Native Views attach with zero Compose cold-window overhead | **Keep custom native View host.** Fixed `updateDecisionInPlace` colors, `dispatchKeyEvent` Back key, `48dp` pill targets. |
| **iOS Ecosystem** | **Swift, `FamilyControls`, `ManagedSettings`, `DeviceActivity`, `GRDB.swift`, `Kingfisher`, `Factory`, `APNs`** (`1. Officially Confirmed` in `regainapp.ai/legal/privacy-policy-ios/`) | **Android-only** (`INR 2,500` cap) | Cross-platform reach vs focused Android velocity | **Defer iOS** until Android Play revenue justifies `$99/yr` Apple Developer fee. |
| **Local Database** | iOS `GRDB.swift` (`1. Confirmed`); Android SQLite/Room (`3. Inferred`) | **Raw SQLite WAL (`v8`)** + Keystore **`SecureVault`** | Direct SQL control, zero ORM bloat, deterministic forward migrations | **Keep SQLite v8.** Fixed `schema 6` backup preview, 15s `block_events` dedup, monotonic PIN lockout. |
| **Backend & Cloud Sync** | **Supabase (PostgreSQL + RLS)** + **Firebase Cloud Messaging** (`1. Officially Confirmed`) | **Cloudflare Workers + D1 (`0001..0003`)**, offline-first with zero required login | Regain enables multi-device sync & Focus Rooms; FocusUp runs near `₹0/mo` free tier with zero forced cloud data | **Keep Cloudflare Workers + D1.** Only add optional encrypted sync in future paid Plus phase. |
| **Subscription Infrastructure** | **RevenueCat** (`1. Officially Confirmed` for Play/App Store entitlement management) | Direct **Play Billing `8.3.0`** + Cloudflare Worker `/purchase` & AdMob SSV | Direct Worker has `$0` middleman cut vs RevenueCat | **Keep direct Play Billing + Worker.** Isolate dormant Billing usage cleanly on release review. |

**Architectural Judgment:** Switching FocusUp to Flutter, Supabase, or RevenueCat would breach the `₹2,500` budget and weaken FocusUp's offline-first privacy moat without solving a single Android OS blocking edge case.

---

## 4. Complete Competitive Feature Matrix (Departments A–J)

**Scope:** **178 evaluated areas** — **86 item rows (`A01–D19`)** plus **92 grouped assessment parameters (`E01–J18`)**. FocusUp items modified in `61e1b68..HEAD` stay `IMPLEMENTED_NOT_DEVICE_VERIFIED` until hardware retest; unmeasured live Regain timings remain `PENDING HARDWARE`.

### Department A — Focus & Productivity (`A01–A24`)

| ID | Feature | Regain Evidence | FocusUp Location & Status | Position | Gap / Action |
|---|---|---|---|---|---|
| A01 | Countdown Timer | Play (Free, Confirmed) | `FocusScreen`, `Store` (**Verified V2.3**) | Comparable | Verified 1–720m |
| A02 | Stopwatch Mode | Play (Free, Confirmed) | `FocusScreen`, `ActiveModeClock` (**Verified V2.3; fixed `advancedMode` forwarding**) | Comparable | Keep parity |
| A03 | Pomodoro Timer | Play (Free, Confirmed) | `FocusScreen`, `PomodoroCompletionPolicy` (**Verified V2.3; isolated from Modes tab**) | Comparable | Verified |
| A04 | Short Breaks (5m) | Play (Free, Confirmed) | `FocusScreen`, auto/manual `STANDALONE_BREAK_ID` (**Verified V2.3**) | Comparable | Verified |
| A05 | Long Breaks (15m+) | Play (Free, Confirmed) | `FocusScreen` `onStartLongBreak` (**Implemented V2.4**) | Comparable | Verify on device |
| A06 | Custom Durations | Play (Free, Confirmed) | Slider + presets `5..720m` (**Verified V2.3**) | Comparable | Keep `1..720m` D1 parity |
| A07 | Pause & Resume | Play (Free, Confirmed) | `Store.pauseOrResumeActiveModeLocked` (**Fixed reboot pause offset**) | FocusUp Advantage (Offline Clock) | Reboot pause test pending |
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

### Department B — Application Blocking (`B01–B25`)

| ID | Feature | Regain Evidence | FocusUp Location & Status | Position | Gap / Action |
|---|---|---|---|---|---|
| B01 | Entire App Blocking | Play (Free/Pro, Confirmed) | `ModePolicyEngine.BLOCK_FULL` (**Verified V2.3**) | Comparable | Retest after flicker fixes |
| B02 | Scheduled Blocking | Play (Free limited / Pro unlimited) | Unlimited `plans` + per-mode schedules (**Verified V2.3**) | **FocusUp Potential Advantage (Free)** | Reboot test pending |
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
| B15 | Temporary Caregiver Pass | FocusUp Kids unique (`15m` pass) | `ParentArea` `+15m pass` (**Fixed: hidden on `YOUTUBE_KIDS_PKG`**) | **FocusUp Advantage** | Live child test pending |
| B16 | Mindful Pause Countdown | Pause intervention (Inferred) | 5s breathing pause (`MINDFUL_PAUSE`) + 5m pass (**Verified V2.3**) | Comparable | Verified |
| B17 | Rapid Repeated Launches | Target <300ms zero flash | `HomeTransition` + coalescer (**Pending 20-launch test**) | **Pending Physical Benchmark** | Run 20x launch test |
| B18 | Recent Apps / Overview | Accessibility transition | `TYPE_WINDOW_STATE_CHANGED` + `Keyguard` + `TYPE_SYSTEM` (**Fixed transient drop**) | Comparable | Device Recents stress test |
| B19 | Deep Link Intents | Chrome/YT links | Intent launches caught by `TYPE_WINDOW_STATE_CHANGED` (**Verified V2.3**) | Comparable | Retest deep links |
| B20 | Notification Launch Catch | App launches via notification | Window transition catch (**Unverified explicitly**) | Comparable | Test notification launch |
| B21 | Split-Screen Pane Blocking | Unknown / Platform-dependent | Multi-pane `visiblePanes` + bounds-scoped overlay (**Fixed V3.0!**) | **FocusUp Potential Advantage** | Test split-screen on Android 16 |
| B22 | Freeform / Floating Windows | Desktop/OEM windows | Covered via `visiblePanes` `TYPE_APPLICATION` loop (**Implemented**) | Comparable | OEM XBoost/floating test |
| B23 | Picture-in-Picture (PiP) | Unfocused overlay windows | Covered via `visiblePanes` iteration (**Implemented**) | Comparable | Test YouTube PiP |
| B24 | OEM Fullscreen Game Exit | Standard Home action | `CATEGORY_HOME` launcher fallback for `FourPlayers` (**Verified V2.3**) | **FocusUp Verified Advantage** | Keep Infinix XBoost guard |
| B25 | Service Health & Recovery | Battery & Accessibility prompts | 6-stage `ShieldStatusEvaluator` + sideload restricted guide (**Verified V2.3; fixed false Shorts claim**) | **FocusUp Verified Advantage** | Complete manual reboot test |

### Department C — Digital Distraction Controls (`C01–C18`)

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
| C12 | Supported App Registry | Internal config | `ThirdPartyCompatRegistry.kt` + Shield badge (**Added V3.0!**) | **FocusUp Transparency Advantage** | Expand as versions tested |
| C13 | Social Media Restrictions | Play (Free/Pro) | `Social Media Detox`, `Digital Minimalist`, limits (**Verified V2.3**) | Comparable | Verified |
| C14 | Gaming Restrictions | Play (Confirmed) | `Gaming Detox`, `FourPlayers` fallback (**Verified V2.3**) | Comparable | Verified |
| C15 | Website Domain Blocklist | Pro (Play, Confirmed) | `legacyDomains` + Mode `domains` (**Fixed idle legacy enforcement!**) | Comparable | Test live domain block |
| C16 | Browser Allowlist Mode | Pro (Confirmed) | `BrowserSessionTracker` (`Chrome 158`, `Brave 1.100`) (**Verified V2.3**) | **FocusUp Verified Advantage** | Preserves hidden toolbar + 3-dot menu |
| C17 | Adult / Unsafe Categories | Pro Adult Block (Play, Confirmed) | 5 free `DomainCategory` sets (`ADULT_UNSAFE`, etc.) (**Implemented**) | Comparable (Free in FocusUp!) | Live category verification |
| C18 | Notification Blocker / Whitelist | **`NotificationListenerService`** (`Play`, Confirmed) | **Missing** (Auto-DND Focus policy only via `DndHelper`) | **Regain Stronger** | Plan optional `NotificationListenerService` for V3.1 |

### Department D — Education & Planning (`D01–D19`)

| ID | Feature | Regain Evidence | FocusUp Location & Status | Position | Gap / Action |
|---|---|---|---|---|---|
| D01 | Educational Discovery | Exam tracks onboarding (`regain-legal`) | 6 official channels (`StudyCatalog`) (**Implemented V2.4**) | Comparable Offline | Live YouTube API unconfigured (`OfflineKeyless`) |
| D02 | Subject Selection | `regain-legal` (Confirmed) | DB `subjects` + `StudyCategory` (18 categories) (**Verified V2.3 / Expanded V2.4**) | Comparable | Verified |
| D03 | Exam Preferences | `regain-legal` (`JEE/NEET/UPSC/CAT`, Confirmed) | `study_preferences` (**Connected UI -> Recommendations + Curation V3.0!**) | Comparable | Device check |
| D04 | Learning Goals & Level | Onboarding (`regain-legal`) | `school_level` + `learning_goal` UI fields wired (**Fixed V3.0!**) | Comparable | Verify UI persistence |
| D05 | Study Task Planner | To-dos & tags (`regain-legal`) | `PlanScreen` Today checklist + priorities (**Verified V2.3**) | Comparable | Verified |
| D06 | Subjects Manager | `regain-legal` (Confirmed) | `Plan -> Subjects & Schedules` (**Verified V2.3**) | Comparable | Verified |
| D07 | Chapters Tracker | Syllabus checklist | `chapters` SQLite + `30/45/60/90m` target chips (**Fixed target display & weight!**) | **FocusUp Advantage** | Verified code |
| D08 | Syllabus Completion | Progress checkboxes | Completed vs pending chapters (**Verified V2.3**) | Comparable | Verified |
| D09 | Exam Countdown | Exam date profiles (Play, Confirmed) | Soft Honey `"Upcoming exam"` card (**Verified V2.3**) | Comparable | Verified |
| D10 | Weekly Calendar Strip | Schedule planner (`Play`) | 7-day strip (`PlanScreen`) (**Verified V2.3**) | Comparable | Filters recurring plans cleanly |
| D11 | Timetable Generator | Daily study plan | `generateStudyTimetable()` weighted by exam + **chapter minutes** + **"Focus" launch** (**Enhanced V3.0!**) | **FocusUp Advantage** | Test launch flow |
| D12 | Recurring Study Schedules | Play (Pro unlimited) | `plans` table + `daysMask` (**Verified V2.3**) | Comparable | Free unlimited |
| D13 | Lecture-Linked Tasks | Study workflows | `tasks.source_rule_id` + **`"Open lesson"` direct launcher** + backup ID remap (**Fixed V3.0!**) | **FocusUp Advantage** | Test roundtrip |
| D14 | Lecture Notes | Session/resource notes (`regain-legal`) | `youtube_study_rules.note` dialog + edit label (**Fixed V3.0!**) | Comparable | Device QA |
| D15 | Saved Lessons | Saved library | `youtube_study_rules` + Favorite toggle (**Implemented V2.4**) | Comparable | Device QA |
| D16 | Playlists Management | Playlist links | `YouTubeRuleKind.PLAYLIST` + custom match label (**Fixed V3.0**) | Comparable | Device QA |
| D17 | Continue Learning Shelf | Recent items | `last_opened_at` horizontal cards (**Verified SQLite + backup export V3.0!**) | Comparable | Device QA |
| D18 | Revision Scheduling | Daily revision fallback | `TimetableReasonType.DAILY_REVISION` (**Verified V2.3**) | Comparable | Verified |
| D19 | Subject Focus Breakdown | Analytics by tags (`regain-legal`) | `FocusScreen` subject picker + `Insights` history (`subject`) (**Verified V2.3**) | Comparable | Aggregate pie/bar by subject nice in V3.1 |

### Departments E–J — Wellbeing, Kids, Social, UX, Commercial & Engineering Summary (`92 Grouped Parameters`)

- **Department E — Digital Wellbeing (`E01–E15`):** Focus/Screen Time/Heatmap/Goals verified at `ec51501`; **Shield Interceptions** now has 15s deduplication + range filtering (`Today`/`7d`/`30d`) + `"Clear history"` button + `Dispatchers.IO` usage loading (`StatsScreen`). Zero synthetic Focus Score / Brain Health / Time Saved hallucinations. **`Gentle bedtime cue`** now schedules a daily 21:30 local notification (`FocusScheduler.scheduleBedtimeReminder` + `FocusAlarmReceiver.ACTION_BEDTIME_REMINDER` + `BootReceiver` re-sync).
- **Department F — Kids & Family (`F01–F17`):** Strongest structural differentiation against Regain (`Regain` has no dedicated PIN/Kids Mode/YouTube Kids isolation). Fixed in V3.0: removed broken `+15m pass` button on `YOUTUBE_KIDS_PKG`, monotonic PIN lockout (`elapsedRealtime`), off-main-thread PBKDF2 + `clearPassword()`, clipboard `EXTRA_IS_SENSITIVE`, live countdown timers on Kids offline tiles (`Calm Breathing`, `Quiet Reading`, `Number Practice`, `Sketch & Create`), and Hindi translation for `Kids Bedtime` / `School Schedule` overlays.
- **Department G — Social Productivity (`G01–G14`):** **Regain Significantly Stronger.** FocusUp intentionally keeps `group_study` as `"Preview (Future)"` (`futureScoped = true`) without fake bots or unmoderated child-accessible rooms. Requires future Cloudflare Durable Objects/KV + moderation budget beyond `₹2,500`.
- **Department H, I, J — Product Experience, Commercial & Engineering (`H01–J18`):**
  - **UX & Accessibility:** *Organic Sanctuary 2.0*, bundled `Plus Jakarta Sans` + `Inter`, 100% EN/HI (`736` strings + `29` plurals in both `values` and `values-hi`), `1.0x..2.0x` font scaling, Landscape `NavigationRail`, `48dp+` Floating Pill controls, TalkBack pane titles.
  - **Commercial:** `INR 0 / 2,500` extra spent; `adfree` hides non-functional Plus subscribe buttons unless `ADS_ENABLED`/`API_URL` configured; `monetized` adult `18+` UMP + `INR 15/mo` + 60m SSV ready behind external deployment gates.
  - **Engineering Quality:** `:core:test` `42/42`, `testAdfreeDebugUnitTest` `18/18`, `testMonetizedDebugUnitTest` `18/18`, Node backend `10/10`, `0` Kotlin compiler warnings/errors, `0` Lint errors (`10` warnings: `8` dependency advisories + `2` physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices), `0` `AD_ID`/`WorkManager`/`MobileAds` in `adfree` manifests or DEX, `SQLite v8`, backup `schema = 6` (`previewLocalBackupJson` + `export -> import` foreign-key remapping fixed).

---

## 5. Competitive Gap Prioritization & Product Strategy

- **Tier 1 (`P0 / P1` — Fixed in `d9fa461` & `c0eb66e`, Ready for Hardware Acceptance):**
  1. **Blocking Stability & Zero-Flicker Overlay (`P0`):** `windowAnimations = 0`, cutout `SHORT_EDGES`, removed `FLAG_ALT_FOCUSABLE_IM`, height-gated `TYPE_SYSTEM` teardown, `KeyguardManager`, Home-exit & obscured content holds, split-screen/PiP multi-pane evaluation, `updateDecisionInPlace` style updates, `FloatingPill` `Gravity.RIGHT` & `48dp` targets.
  2. **Data Integrity (`P0`):** `Store.previewLocalBackupJson()` supports `schema in 1..6`, foreign-key `sourceRuleId` & `last_opened_at` preserved across restore, Keystore `enc_token_v1` ciphertext guarded on transient unavailability.
  3. **Centralized Monotonic Authorization (`P1`):** `elapsedRealtime` + `bootCount` on `StrictExitProof` & `SecureVault` lockout, reboot-safe `ActiveModeClock.pause`/`resume`, `SessionTemplate` overrides + `pomodoro_cycle` isolation, `AmbientAudioService` rotation survival & pause sync.
  4. **Google Play Accessibility & Value Truth (`P1`):** Honest EN/HI `disclosure_body` and `plus_desc`, free-tier enforcement of `legacyShortsEnabled`/`legacyDomains`, removed non-functional `+15m pass` on YouTube Kids.
- **Tier 2 (`P2` — V3.1 Sprint After V2.4 Hardware Pass):**
  1. Opt-in scoped `NotificationListenerService` notification silencer + essential caller/mentor whitelist.
  2. Official YouTube Data API v3 educational proxy via Cloudflare Worker once Worker quota is deployed.
  3. Insights subject-breakdown chart (`sessions.subject`).
  4. 2–3 compact loopable SIL/CC0 soundscapes (`₹0` cost).
- **Tier 3 (`P3 / External` — Deferred Until Post-Launch Revenue):**
  - Invite-only Study Rooms (`group_study` -> Cloudflare Durable Objects + moderation + 18+ gating) & native iOS `FamilyControls` / SwiftUI app (`$99/yr` Apple membership).

---

## 6. Zero-Fake-Functionality Execution Chain Audit & Engineering Fixes

| Feature / File | Previous `61e1b68` Reality | Engineering Action Taken (`d9fa461..c0eb66e`) | Final Honest Classification |
|---|---|---|---|
| **Backup `schema = 6`** (`Store.kt`) | **BROKEN:** `previewLocalBackupJson()` rejected `schema = 6` exports | Fixed `schema in 1..6`, remapped `sourceRuleId`, exported `lastOpenedAt`, added assertion | `IMPLEMENTED_NOT_DEVICE_VERIFIED` *(Unit checked)* |
| **Mode Swatch Picker `colorHex`** (`ModesScreen`, `Theme`) | **BROKEN:** Saved to SQLite, ignored at all 6 render sites | Added `customColorHex` tint mapping in `Theme.modeCardTint` & wired all 6 sites | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **Reusable `SessionTemplate`** (`ModesScreen`, `MainActivity`) | **BROKEN on switch:** Dropped `subject`/`intention`, failed strict switch | Routed through `onActivateMode(..., tplOverride)` -> strict/replace guards | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **`Gentle bedtime cue`** (`MoreScreen`, `FocusScheduler`) | **PARTIAL:** Only highlighted Sleep Mode in `ModesScreen` after 21:30 | Wired daily `AlarmManager` 21:30 notification (`ACTION_BEDTIME_REMINDER`) + `BootReceiver` sync | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **`StudyPreferences`** (`StudyLibrarySection`, `ModesScreen`) | **PARTIAL:** `school_level` & `learning_goal` never edited; no curation link | Wired UI fields + banner; connected `preferredCategories` to `StudyCatalog` & recommendations | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **Lecture-Linked Tasks** (`PlanScreen`, `StudyLibrarySection`) | **PARTIAL:** Task badge had no lecture launcher | Added clickable `"Open lesson"` button calling `openYouTubeStudyItem` + `markYouTubeItemOpenedAsync` | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **YouTube URL Imports** (`StudyLibrarySection`) | **BROKEN for playback match:** Video/playlist URL saved `"Video <id>"` with no match label | Added editable display & match label field on Add & Edit Note dialogs | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **`Chapters.targetMinutes` & Timetable** (`PlanScreen`, `ModeEngine`) | **PARTIAL:** Fixed `45m`, unused in generator, rows non-clickable | Added `30/45/60/90m` chips, weighted minutes in `generateStudyTimetable`, added `"Focus"` button | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **`block_events` Interceptions** (`FocusAccessibility`, `Store`, `StatsScreen`) | **PARTIAL:** Un-deduplicated bursts, ignored date filter, no clear action | Added 15s `(pkg, reasonCode)` dedup, decoupled from `emitSnapshot()`, range filter + `"Clear history"` | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **`ParentArea` YT Kids `+15m pass`** (`KidsAndParentScreen`) | **MISLEADING:** Offered chip & success toast while `ModePolicyEngine` skipped YT Kids | Removed fake chip on `YOUTUBE_KIDS_PKG` | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **`Shorts & Web` Legacy Switches** (`BlockScreen`, `ModeEngine`, `ShieldHealth`) | **MISLEADING:** Claimed active while gated off | Enabled genuine local enforcement for `legacyShortsEnabled` & `legacyDomains` | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **`KidsLearningActivity` Tiles** (`KidsAndParentScreen`) | **UI_ONLY (except breathing):** Static duration text | Added live countdown timers for Quiet Reading / Number Practice / Sketch & Create | `IMPLEMENTED_NOT_DEVICE_VERIFIED` |
| **`OfflineKeylessYouTubeProvider`** (`StudyCatalog.kt`) | Explicitly disclosed keyless offline boundary (`isLiveApiConfigured = false`) | Preserved honest disclosure; zero fake results | `EXTERNAL_NOT_CONFIGURED` |
| **`group_study` Mode** (`ModeEngine.kt`, `ModesScreen`) | Explicitly marked `"Preview (Future)"` (`futureScoped = true`) | Preserved preview lock; zero fake multiplayer bots | `INTENTIONALLY_DEFERRED` |
| **Cloudflare / Play / AdMob Production** (`backend/`, `Monetization`) | Fail-closed until external owner setup (`API_URL`, Keystore, `$25` Play) | Hid broken Subscribe button in `adfree`; made `plus_desc` & `website/index.html` truthful | `EXTERNAL_NOT_CONFIGURED` |

---

## 7. Authoritative Master Issue Tracker (`FU-301..FU-312`) & Feature Status

| Issue ID | Orig ID | Sev | Area | Root Cause Found in `61e1b68` | Engineering Fix (`d9fa461..c0eb66e`) | Regression Test | Status (`2026-12-01`) |
|---|---|---|---|---|---|---|---|
| `FU-301` | `FU-001` (Reopened) | **P0** | **Blocking Flicker & Window Lifecycle** | `windowAnimations!=0`, `FLAG_ALT_FOCUSABLE_IM`, height-less `TYPE_SYSTEM` teardown, missing `Keyguard` check, Home race, un-debounced windows, `emitSnapshot` loop, stale in-place colors, obscured feed drop | Fixed all 9 vectors in `FocusAccessibility`, `BlockingOverlay`, `OverlayLifecycleController`, `AppRuntimeState` | `StudyAndV240CoreTest`, `Milestone2CoreTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** |
| `FU-302` | New | **P0** | **Split-Screen & PiP Bypass** | Inspected only 1 `topAppPkg`; `MainActivity` cleared blocking globally | Added `visiblePanes` multi-window evaluation & split-pane scoped overlay bounds | Static compile + code audit | **`IMPLEMENTED` · `DEVICE UNVERIFIED`** |
| `FU-303` | New | **P0** | **Backup `schema = 6` Broken** | `previewLocalBackupJson()` rejected `schema = 6` | Fixed `schema in 1..6`, `lastOpenedAt` + `sourceRuleId` remap, `REPLACE` resets | `StageEVerificationTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** |
| `FU-304` | New | **P0** | **Keystore Token Destruction Risk** | `getOrCreateToken()` wiped key if transient Keystore decrypt failed | Guarded existing `KEY_ENC_TOKEN` on `KEYSTORE_UNAVAILABLE` | Code audit | **`IMPLEMENTED` · `DEVICE UNVERIFIED`** |
| `FU-305` | `FU-040` / `FU-002` | **P1** | **Wall-Clock Bypass (`Strict` & `PIN Lockout`)** | Relied on mutable `System.currentTimeMillis()`; main-thread PBKDF2 | `elapsedRealtime` + `bootCount`, `clearPassword()`, `Dispatchers.Default` PBKDF2, sensitive clip extras | `StudyAndV240CoreTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** |
| `FU-306` | New | **P1** | **Session Coordinator Gaps** | Reboot paused-clock drift; Pomodoro/Modes leak; audio killed on rotation/switch; expired pill; cold widget `0m`; missing `MY_PACKAGE_REPLACED` | Fixed `ActiveModeClock`, isolated Pomodoro, audio continuity, widget `goAsync()`, `MY_PACKAGE_REPLACED` | `StudyAndV240CoreTest`, `StageEVerificationTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** |
| `FU-307` | New | **P1** | **Play Disclosure & YT Kids Fake Pass** | `disclosure_body` understated scope; fake `+15m pass` on YT Kids | Updated EN/HI `disclosure_body`, removed YT Kids pass, enforced `legacyShorts`/`legacyDomains` | `Milestone7AppTest` | **`IMPLEMENTED` / `UNIT_VERIFIED`** |
| `FU-308` | New | **P1** | **Disconnected V2.4 Features** | Ignored swatches, template switch bugs, uneditable YT labels, unused `study_preferences`, non-clickable tasks, unscheduled bedtime, HI string key bug | Wired end-to-end across `Modes`, `StudyLibrary`, `Plan`, `Stats`, `FocusScheduler`, `LocaleHelper`, `Theme` | `StudyAndV240CoreTest`, EN/HI tests | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** |
| `FU-309` | New | **P2** | **Performance & UI-Thread DB Reads** | `StatsScreen` UI-thread SQLite + PM queries; un-deduped `emitSnapshot()` churn | `produceState(Dispatchers.IO)`, `LruCache` labels, 15s dedup + `Clear history` | Build/lint clean | **`IMPLEMENTED` · `DEVICE UNVERIFIED`** |
| `FU-310` | New | **P2** | **Compat Registry & `FloatingPill` Accessibility** | Missing sub-feed compat card; Pill `40dp` & RTL `Gravity.END` | Added `ThirdPartyCompatRegistry` + Shield card; Pill `48dp`, Button role, `Gravity.RIGHT`, pane titles | `StudyAndV240CoreTest` | **`IMPLEMENTED` / `UNIT_VERIFIED` · `DEVICE UNVERIFIED`** |
| `FU-311` | `FU-UNV-01a..g` | **P0 Gate** | **Physical Device Acceptance & Regain Benchmark** | Wireless ADB not attached during this session | Queued for Infinix: `adb install -r`, 20x launch flicker, 60s Regain benchmark, Kids + YT Kids, non-kids YT comments, widget, reboot, TalkBack, SAF Merge | — | **`UNVERIFIED` (Waiting for Infinix Wireless ADB)** |
| `FU-312` | `FU-EXT-01..02` | **EXT** | **Play Billing / Cloudflare / Legal / iOS / Social** | Within `₹0` extra spend; external accounts undeployed | Fail-closed release guards; hid broken Plus billing card in `adfree` | `preMonetizedReleaseBuild`, `10/10` Node | **`EXTERNAL BLOCKER`** |

*(See also [docs/FEATURE_STATUS.md](FEATURE_STATUS.md) for the area-by-area feature status mapping.)*

---

## 8. All 24 Built-In Modes + Preview Verification Matrix

Verified directly from `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt` (`ModeCatalog.defaultModes()`): **24 enabled local built-in modes** (`futureScoped = false`) + **1 deferred future preview** (`group_study`).

| # | `id` (`templateKey`) | Display Name (EN) | Category | Duration / Strict | Core Enforcement Rule | Automated Coverage | Hardware Runtime Status |
|---|---|---|---|---|---|---|---|
| 1 | `study` | Study Mode | STUDY | 50m | Distracting apps + Shorts/Reels blocklist | `:core` | Verified V2.3 (`7925009`/`ec51501`); **Retest V2.4** |
| 2 | `kids` | Kids Mode | FAMILY | 60m · Strict/Allowlist | Allowlist + `KIDS_YOUTUBE_REDIRECT` (`Family Link`/`YT Kids`) | `:core` | Partial V2.3; **Full Child Session Pending** |
| 3 | `youtube_study` | YouTube Study Mode | STUDY | 45m | `youtubeStudyOnly`, fail-closed allowlist, Shorts blocked | `:core` | **Device Verified V2.3** (`7925009`, channel) |
| 4 | `deep_focus` | Deep Focus Mode | PRODUCTIVITY | 90m · Strict/Allowlist | Strict allowlist + Shorts/Reels/unsafe domains | `:core` | **Device Verified V2.3** (`ec51501`) |
| 5 | `pomodoro` | Pomodoro Study | STUDY | 25m | Work 25m + isolated 5m auto break + distracting blocklist | `:core` | **Device Verified V2.3** (`ec51501`) |
| 6 | `exam` | Exam Mode | STUDY | 120m · Strict/Allowlist | Strict exam allowlist + Shorts/Reels/unsafe domains | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 7 | `sleep` | Sleep Mode | WELLBEING | 480m · Strict/DND | DND + night allowlist + optional 21:30 reminder | `:core` + Alarm | `UNIT_VERIFIED` · **Hardware Pending** |
| 8 | `work` | Work Mode | PRODUCTIVITY | 60m · DND | Social/gaming blocklist + DND suggestion | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 9 | `social_detox` | Social Media Detox | DETOX | 120m | Social apps + Reels/Shorts blocked | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 10 | `reels_free` | Reels-Free Mode | DETOX | 90m | IG/FB Reels + Shorts filter | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 11 | `shorts_free` | Shorts-Free Mode | DETOX | 90m | YouTube Shorts filter | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 12 | `browser_study` | Browser Study Mode | STUDY | 60m | `browserAllowlistMode` (fail-closed) | `:core` | **Device Verified V2.3** (Chrome & Brave) |
| 13 | `custom` | Custom Focus Mode | CUSTOM | 45m | User-editable apps, domains, limits & swatches (now live-tinted!) | `:core` | `IMPLEMENTED` · **Retest Swatch** |
| 14 | `safe_browsing` | Safe Browsing Mode | SAFETY | 180m | Blocks `blockUnsafeDomains` | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 15 | `gaming_detox` | Gaming Detox | DETOX | 180m · Strict | Blocks gaming apps (`FourPlayers` XBoost Home fallback) | `:core` | `Stage D FourPlayers Verified` |
| 16 | `morning_routine` | Morning Routine | WELLBEING | 45m | Social/video morning cap | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 17 | `family_time` | Family Time | FAMILY | 90m | Blocks social/gaming + DND suggestion | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 18 | `reading` | Reading Mode | STUDY | 45m · Allowlist | Reading app allowlist (fail-open safety guard on empty install) | `:core` | Verified allowlist check |
| 19 | `digital_minimalist` | Digital Minimalist | DETOX | 180m · Allowlist | Core utility allowlist + unsafe domains | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 20 | `weekend` | Weekend Balance | WELLBEING | 120m | `appLimitsMin` balanced caps | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 21 | `meeting` | Meeting / Class | PRODUCTIVITY | 60m · Strict/DND | DND + distraction blocklist | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 22 | `meditation` | Meditation Mode | WELLBEING | 20m · DND | Calm allowlist + DND | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 23 | `mindful` | Mindful Mode | WELLBEING | 60m | 5s `MINDFUL_PAUSE` countdown before social/YT | `:core` | Verified Stage C (`55b2955`) |
| 24 | `screen_reduction` | Screen-Time Reduction | DETOX | 120m | Daily time + launch caps (`30m` / `8` opens); fixed HI key | `:core` + Locale | `UNIT_VERIFIED` · **Retest HI Live** |
| *Preview* | `group_study` | Group Study Mode (Future) | STUDY | 50m · **Disabled** | `futureScoped = true, enabled = false`; Future Preview dialog | `StageEVerificationTest` | Verified Preview lock |

---

## 9. Exact Automated Build, Test, Lint, APK, Variant & Performance Proof

### A. Latest Automated Gate (`V2.4 Candidate + V3.0 Audit Fixes — 2026-12-01`)

| Check | Exact Command / Scope | Exact Observed Result |
|---|---|---|
| **Full Gradle Suite** | `.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug assembleAdfreeDebug assembleMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain` | **`BUILD SUCCESSFUL` in `10m 34s`** (`162` actionable tasks: `74` executed, `88` up-to-date) |
| **Kotlin Compiler** | Full `:core` + `adfreeDebug` + `monetizedDebug` + `adfreeRelease` build log | **`0` warnings · `0` errors** |
| **Backend Tests** | `node --test backend\test\*.test.mjs` | **`10 / 10` PASS** (`0` fail, `0` skipped, `295.3256 ms`) |
| **`:core:test`** | `:core:test` (`10` suites) | **`42 / 42` PASS** (`0` failures, `0` errors, `0` skipped) |
| **`adfree` & `monetized` Unit Tests** | `:app:testAdfreeDebugUnitTest` & `:app:testMonetizedDebugUnitTest` | **`18 / 18` PASS** per flavor (`0` failures, `0` errors, `0` skipped) |
| **Android Lint** | `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` | **`0` Errors · `10` Warnings** (`8` Gradle/dependency advisories + `2` intentional physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices in `FocusAccessibility.kt`) |
| **Localization Parity** | `values/strings.xml` vs `values-hi/strings.xml` | **`736` strings + `29` plurals** matched 100% in EN & HI |
| **`adfreeDebug` APK** | `app\build\outputs\apk\adfree\debug\app-adfree-debug.apk` | **`22,210,505` B** · SHA-256 `6431f63af615f457ee70853fb6b3ea4e8239cb466d8f1d7db42990b78e22c66f` · `zipalign -c 4` exit `0` · Signer SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc` (`CN=Android Debug`) |
| **`monetizedDebug` APK** | `app\build\outputs\apk\monetized\debug\app-monetized-debug.apk` | **`26,202,366` B** · SHA-256 `2ceeb256f4f902c82eb857558b3cb5299720630d76c60d9999282f658b8b8980` |
| **`adfreeRelease` (R8 Unsigned)** | `app\build\outputs\apk\adfree\release\app-adfree-release-unsigned.apk` | **`3,144,542` B** · SHA-256 `16cf6f4b73ca3ec7633c4f5e59fa526f2c567afcb6314ac6e32815e78dae6ac6` |
| **Variant Isolation (`adfree` vs `monetized`)** | `apkanalyzer.bat dex packages` (`gms.ads\|adservices\|androidx.work`) & `manifest print` (`AD_ID\|AdActivity\|WorkManagerInitializer`) | `adfreeDebug`: **`0` DEX / `0` manifest**; `adfreeRelease`: **`0` DEX / `0` manifest**; `monetizedDebug`: **`10,855` DEX / `4` manifest** |

### B. Historical Hardware Footprint & Device Proof (`ec51501` Baseline on Infinix NOTE 50X 5G)

- **Cold Start (`am start -W`, `ec51501` `adfreeDebug`):** `1,014 ms` `TotalTime` (`1,022 ms` `WaitTime`), improved from `2,780 ms` initial baseline.
- **Hot Start (`am start -W`, `ec51501`):** `91 ms` `TotalTime` (`-34.5%` vs `139 ms` baseline).
- **Memory & Rendering (`ec51501`):** `250,490 KB` `TOTAL PSS` right after loading 104-app Shield picker (`6 MB` `AppIconCache` active); `148` frames, `9` janky (`6.08%`) during heavy Shield app-list compositing window.
- **Physical Flows Verified at `ec51501` / `7925009`:** `SD-01` YouTube Study (`YouTube 21.47.483`), `SD-02` multi-window Chrome `158` & Brave `1.100` (`khanacademy.org` vs `example.com`), `SD-03..05` Six-State Shield + `FourPlayers` Home fallback, `SD-06..13` Focus/Pomodoro/Modes `v6->v7` migration, `2.0x` font scaling, Dark Canopy, Hindi live UI, RecoveryBackupDialog + Keystore vault audit, Landscape, & SAF Export (`schema=5`). *(Re-verification required now on `c0eb66e` SQLite `v8` / `schema = 6`.)*

---

## 10. Commercial Economics (`INR 15/mo`), Infrastructure Scaling & Roadmap

- **Cloudflare Workers + D1 (`monetized` adult API):**
  - `100–1,000 MAU`: **`$0/mo`** (inside Cloudflare Workers Free `100k req/day` & D1 `5M reads/day`).
  - `10,000 MAU` (~10–20 req/user/day): ~`100k–200k req/day` -> Workers Paid **`$5/mo`** base (`10M` included monthly requests).
  - `100,000 MAU`: ~`$5–$15/mo` Workers + D1 reads/writes while `/state` cooldown + local caching keep D1 hits minimal.
  - `1,000,000 MAU`: Requires KV/edge session tokens + D1 sharding or scaled compute.
- **`INR 15/month` Reality Check:** After Google Play India's 15% service fee and GST handling plus UPI/card renewal churn, net yield per retained subscriber is roughly `₹10–₹11/mo`. This ultra-accessible price point for Indian students is **only profitable if per-user cloud/moderation cost stays near `$0.00`** — making FocusUp's offline-first local database architecture structurally suited to `₹15/mo` where heavy cloud-sync competitors would operate at a loss.
- **Post-V2.4 Hardware Roadmap (`V3.1+`):**
  1. `NotificationListenerService` opt-in distraction silencer + essential caller/mentor whitelist.
  2. Official YouTube Data API v3 educational proxy via Cloudflare Worker (after API key quota review).
  3. Invite-only `Group Study` cohorts (`group_study` -> Cloudflare Durable Objects + moderation + strict `18+` separation).
  4. Native iOS SwiftUI (`FamilyControls`, `ManagedSettings`, `DeviceActivity`) companion funded after Android revenue clears `$99/yr`.

---

## 11. Infinix NOTE 50X 5G Physical Acceptance & Regain Benchmark Plan

Connect Wireless ADB (`adb pair` + `adb connect`) and install preserving data:

```powershell
adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk
```

Execute these physical acceptance gates before marking V2.4 / V3.0 `RELEASE CANDIDATE`:

1. **Upgrade & `schema = 6` Backup Roundtrip (`FU-303`):** Verify `v7 -> v8` migration preserves existing sessions/modes -> export JSON in `More -> Backup & Restore`, add a linked task, restore via **Merge** in Files app, and confirm `source_rule_id`, `last_opened_at`, and `mode_preset_state` integrity.
2. **`20x` Launch Flicker Audit & Regain Benchmark (`FU-301`):** Launch a blocked app (`Instagram` / `YouTube Shorts`) 20 consecutive times with a 60s screen recording -> confirm zero black-flash frames or card tint stalls; compare blocking latency and Home-return steadiness head-to-head against installed **Regain** on the same Infinix device.
3. **Split-Screen / PiP & Template Switching (`FU-302`, `FU-306/308`):** Open a blocked app in Android 16 split-screen beside FocusUp/Settings and verify split-pane scoped overlay without locking the allowed pane; switch modes with swatches/templates and verify isolated Pomodoro breaks + unbroken ambient audio.
4. **Study Library, Planner & Bedtime Notification (`FU-308`):** Edit video/playlist match labels & note labels, persist `schoolLevel`/`learningGoal`, open a lesson from a Plan linked task (`"Open lesson"`), start a session from Timetable (`"Focus"`), and verify the 21:30 Bedtime Reminder notification.
5. **Kids Mode, YouTube Kids, Comments, TalkBack, Widget & Reboot (`FU-UNV-01`):** Test Kids offline activity timers (`Quiet Reading`, `Number Practice`, `Sketch & Create`), Caregiver PIN & recovery rotation, YouTube Kids isolation, non-kids YouTube Comments sheet blocking, TalkBack traversal (`48dp` Pill + pane titles), Chronometer Widget pin, and physical Reboot (`BootReceiver`).
