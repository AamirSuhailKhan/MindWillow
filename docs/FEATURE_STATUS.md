# Feature Status & Launch Matrix

**Statuses:**
- **Implemented / Locally Tested:** Source compiled cleanly (`assembleDebug` + `lintDebug` 0 errors) and unit/backend logic passed on JVM / Node.
- **Experimental / Device Unverified:** Authored and compiled, relies on third-party app/browser UI heuristics or device hardware APIs; must pass physical phone verification.
- **Deferred (Out of Initial Scope):** Intentionally excluded from v0.1.0 launch scope to maintain budget and reliability.
- **Blocked (External Setup Required):** Requires user/operator account credentials, live Play/AdMob configuration, or physical Android phone testing.

---

## 1. Core & UI Features

| Feature | Status | Evidence & Notes | Production Blocker? |
|---|---|---|---|
| Native Jetpack Compose UI & Botanical Design System | Implemented / Compiled | `Theme.kt`, `FocusComponents.kt`, custom `Canvas` focus ring, edge-to-edge light/dark system bars | Physical phone layout/TalkBack/120Hz verification |
| 3-Slide Onboarding (`HorizontalPager`) | Implemented / Compiled | `OnboardingScreen.kt`; discloses local storage, accessibility control, and emergency access | Physical device verification |
| Focus Timer (5–180 min), Strict 10s Delay, 5m Pomodoro Break | Implemented / Core Tested | `FocusClock` monotonic + reboot wall-clock fallback tested in `RulesTest.kt` | Physical lock-screen/reboot/process-death verification |
| App Picker with Real Icons, Search, Filters (`LazyColumn`) | Implemented / Compiled | `BlockScreen.kt` + `AppIconCache` off-main-thread icon loading | Device scroll performance & icon rendering test |
| Full-App Blocking Overlay & Safety Protections | Implemented / Core Tested | `FocusAccessibility.kt` + `BlockingOverlay.kt`; zero idle polling, screen-off pause, per-pkg 60s emergency bypass, `RoleManager` + IME + dialer + settings protection | Must pass all Phase 6 safety tests on physical phone |
| Daily App Usage Limits & Usage Analytics (`Today` / `7d` / `30d`) | Implemented / Core Tested | `UsageTracker.kt` uses `UsageEvents` + `usage_daily` table; pure event aggregation tested in `RulesTest.kt` | Real device UsageStats accuracy verification |
| Recurring Focus Schedules (Daytime & Overnight) | Implemented / Core Tested | Material 3 `TimePicker` UI + `Schedule` overnight boundary tests in `RulesTest.kt` | Device background/midnight/OEM verification |
| Study Tasks (Priority & Subject), Subjects, Multi-Exam Countdown | Implemented / Compiled | SQLite v2 schema (`onUpgrade` 1->2 migration) + Material 3 `DatePickerDialog` | Physical device persistence verification |
| Virtual Focus Garden & Real DB Achievements | Implemented / Core Tested | `gardenSummary` & `calculateStreak` tested in `RulesTest.kt`; 7 real DB-earned achievements | Physical device visual verification |
| 3 Offline Ambient Sounds (`Soft Rain`, `Forest Wind`, `Warm Hum`) | Implemented / Compiled | `AmbientAudio.kt` (WAV + lightweight `AudioTrack` synthesis); stops when backgrounded | Real audio playback & interruption verification |
| English & Hindi (`values-hi`) Localization + In-App Switcher | Implemented / Compiled | `LocaleHelper.kt` + `bundle.language.enableSplit = false` + `<plurals>` | Manual UI inspection in Hindi on phone |
| Home-Screen Widget (`AppWidgetProvider`) | Implemented / Compiled | `FocusWidgetProvider.kt`; updates on session start/finish | Launcher placement & tap test on phone |

## 2. Experimental Features (Must Verify on Physical Phone Before Selling)

| Feature | Status | Caveat / Risk |
|---|---|---|
| Instagram Reels, YouTube Shorts & Facebook Reels Blocking | Experimental / Core Tested | Resource-ID heuristics (`shortVideo`); disable or hide before release if broken on current Play Store app versions |
| Browser Website Domain Blocking | Experimental / Core Tested | Address-bar view-ID heuristic (`extractBrowserHost` tested in `RulesTest.kt`); not a VPN; incognito/private tabs or hidden toolbars may bypass |

## 3. Monetization, Security & Infrastructure

| Feature | Status | Evidence & Notes | Production Blocker? |
|---|---|---|---|
| Keystore AES-256-GCM Protected Installation Secret | Implemented / Compiled | `SecureVault.kt` encrypts 64-hex token in `stillfocus_vault` + migrates legacy prefs | Device Keystore verification |
| Durable Crash-Safe Spend Recovery & Idempotent `/refund` | Implemented / Backend Tested | `pending_spends` SQLite state machine + `/spend/status` + `/refund` tested in `routes.test.mjs` & `db.test.mjs` | Live Worker + device kill-between-debit-and-start test |
| Google Play Monthly Subscription (`stillfocus_monthly`, proposed ₹15/mo) | Implemented / Backend Tested | Billing `8.3.0` (`enablePrepaidPlans`); live Play price display; backend `subscriptionsv2` verification & 5m cache | Play Console account, INR 15 price availability check, license testing |
| Cross-Reinstall Subscription Ownership Transfer | Implemented / Backend Tested | `/purchase` (`restore: true`) transfers ownership with 3-rebind/30d limit; tested in `routes.test.mjs` | End-to-end Play license testing |
| Optional Rewarded Ad (+60 planned min, 18+ gate, UMP, SSV) | Implemented / Backend Tested | AdMob `24.7.0` + UMP `3.2.0`; waits for `MobileAds.initialize`; blocked during active sessions; SSV ECDSA raw/encoded tested | AdMob account, UMP live geography test, live SSV callback test |
| Cloudflare Worker + D1 Schema (`0001_init.sql` + `0002_hardening.sql`) | Implemented / Locally Tested | Privacy-preserving IP/install rate limits, ghost-write avoidance on `/state`; 6/6 Node tests pass | Cloudflare account deployment & live Wrangler runtime check |
| Local + Remote Data Deletion | Implemented / Backend Tested | Wipes local SQLite + Keystore vault + remote D1 `installs` cascade | Live device + Worker test |
| Website (`index.html`, `privacy.html`, `terms.html`) & GitHub CI | Authored / Updated | Responsive light/dark site; legal drafts contain `[OPERATOR_NAME]`/`[SUPPORT_EMAIL]` placeholders | Owner legal details + Cloudflare/GitHub Pages hosting |
| Release ProGuard/R8 & Signed AAB Configuration | Configured / Guarded | `isMinifyEnabled = true`, `proguard-rules.pro`; intentionally blocked by `checkProductionConfig` until live IDs set | Upload keystore + live config + Play App Signing |

## 4. Intentionally Deferred Features (Out of v0.1.0 Scope)

- Cloud cross-device study history sync
- Multiplayer study rooms / leaderboards
- YouTube channel-level allowlist
- AI chat / runtime LLM tutor (avoids paid API costs)
- iOS version, custom admin web panel, Firebase Crashlytics, referral codes
