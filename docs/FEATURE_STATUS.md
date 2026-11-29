# FocusUp V2 — Feature Status & Launch Matrix

**Statuses:**
- **Implemented / Core Tested:** Authored, compiled cleanly (`assembleDebug` + `lintDebug` 0 errors), and deterministic logic verified in `:core:test` / `:app:testDebugUnitTest` / backend `node --test`.
- **Implemented / Compiled:** UI, services, Android APIs, and local DB schema v4 authored and compiled; awaits physical phone runtime check.
- **Experimental / Device Unverified:** Relies on third-party YouTube/Instagram/Facebook/browser accessibility view IDs; must be verified on real Play Store app versions before release.
- **Future Scoped:** Group Study Mode (`group_study`) intentionally scoped for future server-backed collaboration outside the ₹0 offline budget.
- **Blocked (External Setup / Phone Required):** Requires physical Android phone connection, Cloudflare deployment, Play Console, or AdMob accounts.

---

## 1. Centralized Multi-Mode & Core Features

| Feature | Status | Evidence & Notes | Production Blocker? |
|---|---|---|---|
| Centralized Multi-Mode Engine (24 Local + Group Study Future) | Implemented / Core Tested | `ModeCatalog` & `ModePolicyEngine` in `core/ModeEngine.kt`; single `FocusAccessibility` evaluator (`ModeAndSafetyTest.kt` passes) | Physical phone multi-mode & conflict tests |
| Custom Modes (Name, Icon, Duration, App/Domain Lists, Strictness, DND) | Implemented / Compiled | `ModesScreen.kt` + SQLite v4 `modes` table (`Store.kt`) | Physical UI customization check |
| Kids Mode (Dedicated Ad-Free UI, Allowlist, Bedtime & School Schedules) | Implemented / Core Tested | `KidsModeScreen.kt` + `KidsPolicyConfig` (`Kids` safety cannot be overridden by adult modes or expired credits) | Physical device Kids lock & reboot test |
| Parent Area (PBKDF2 PIN, Lockout Rate-Limit, Recovery Key, Biometrics) | Implemented / Compiled | `SecureVault.kt` (`PBKDF2WithHmacSHA256` + Keystore AES-GCM + exponential cooldown) + API 28+ `BiometricPrompt` + Family Link guide | Device Keystore & BiometricPrompt test |
| Official YouTube Kids Redirect & Guided Setup | Implemented / Core Tested | `BlockingOverlay.buildKidsYouTubeRedirect` + `YOUTUBE_KIDS_PKG` detection + `KIDS_YOUTUBE_REDIRECT` core test | Live YouTube Kids launch & web fallback test |
| Focus Timer, Stopwatch, Auto-Pomodoro & Ambient Audio | Implemented / Core Tested | `ActiveModeClock` pause/resume + stopwatch + reboot fallback (`ModeAndSafetyTest.kt`) + 3 offline sounds | Physical stopwatch/reboot/audio check |
| Quick Settings Tile, Floating Timer Pill, DND & Reduced Motion | Implemented / Compiled | `FocusQuickTileService.kt`, `BlockingOverlay.buildFloatingPill`, `DndHelper.kt`, `reduce_motion` support | Live Quick Settings tile & DND permission check |
| Planner (Calendar, Chapters, Auto Timetable, Tasks, Exams, Schedules) | Implemented / Core Tested | `generateStudyTimetable` (`ModeAndSafetyTest.kt`), `chapters` table, M3 Date/Time pickers | Device persistence & midnight checks |
| Insights (28-Day Heatmap, Adult Distraction Insights, Garden, Share) | Implemented / Core Tested | `StatsScreen.kt`, real SQLite queries only, adult-gated distraction card, `Intent.ACTION_SEND` | Real device usage-count check |
| Local JSON Backup & Restore + EN/HI Localization + Home Widget | Implemented / Compiled | SAF JSON export/import in `MoreScreen.kt` (excludes secrets), `values-hi` full coverage, `FocusWidgetProvider` | Phone SAF backup & Hindi layout review |

## 2. Experimental Content & Web Filters (Must Verify on Physical Phone)

| Feature | Status | Caveat / Risk |
|---|---|---|
| YouTube Study Mode (Approved Channels/Videos/Playlists + Experimental Feed/Comments Filters) | Experimental / Core Tested | `YouTubeAndBrowser.kt` URL parsing & curated links verified; Home/Explore/Comments view-ID hiding depends on Play Store YouTube versions |
| Browser Study Allowlist & Safe Browsing Categories | Experimental / Core Tested | URL-bar matching across 9 supported browsers + unsupported browser warning; performs **no** HTTPS MITM interception |
| Instagram Reels, YouTube Shorts & Facebook Reels Blocking | Experimental / Core Tested | Resource-ID heuristics (`shortVideo`); hide or refine if broken on live app versions |

## 3. Monetization, Child Safety & Infrastructure

| Feature | Status | Evidence & Notes | Production Blocker? |
|---|---|---|---|
| Ad-Free Child / Unknown-Age SDK Isolation & Neutral Age Profile | Implemented / Core Tested | `UserAgeContext` defaults to `UNKNOWN`; `Monetization.childSafeIsolated` blocks `MobileAds.initialize`, UMP, rewarded ads, and billing in child/Kids contexts | Physical Play & AdMob gate test; Families Policy review |
| Keystore Vault, Play Monthly Sub (₹15/mo proposed) & 18+ Rewarded Ad (+60m) | Implemented / Backend Tested | Billing `8.3.0`, crash recovery `pending_spends`, SSV ECDSA verification (`7/7` backend Node tests pass) | Cloudflare deploy, Play Console & AdMob setup |
| Release ProGuard/R8 & Signed AAB Configuration | Configured / Guarded | `FocusQuickTileService` + manifest classes kept in `proguard-rules.pro`; guarded by `checkProductionConfig` | Live API/AdMob IDs + upload keystore |
