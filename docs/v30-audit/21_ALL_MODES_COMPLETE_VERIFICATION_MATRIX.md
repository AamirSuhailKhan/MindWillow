# All 24 Built-In Modes + Preview Verification Matrix (`21_ALL_MODES_COMPLETE_VERIFICATION_MATRIX.md`)

**Verified Directly From Source:** `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt` (`ModeCatalog.defaultModes()`).  
**Contract:** Exactly **24 enabled local built-in modes** (`futureScoped = false`) + **1 deferred future preview** (`group_study`, `futureScoped = true, enabled = false`).

| # | `id` (`templateKey`) | Display Name (EN) | Category | Duration / Strict | Core Enforcement Rule | Automated Coverage | Hardware Runtime Status |
|---|---|---|---|---|---|---|---|
| 1 | `study` | Study Mode | STUDY | 50m | Distracting apps + Shorts/Reels blocklist | `:core` (`ModeAndSafetyTest`, `Milestone2CoreTest`) | Verified V2.3 (`7925009`/`ec51501`); **Retest V2.4** |
| 2 | `kids` | Kids Mode | FAMILY | 60m · Strict/Allowlist | Allowlist + `KIDS_YOUTUBE_REDIRECT` (`Family Link`/`YT Kids`) | `:core` + `KidsPolicy` tests | Partial V2.3; **Full Child Session Pending** |
| 3 | `youtube_study` | YouTube Study Mode | STUDY | 45m | `youtubeStudyOnly`, fail-closed allowlist, Shorts blocked | `:core` + `YouTubeAndBrowserTest` | **Device Verified V2.3** (`7925009`, channel) |
| 4 | `deep_focus` | Deep Focus Mode | PRODUCTIVITY | 90m · Strict/Allowlist | Strict allowlist + Shorts/Reels/unsafe domains | `:core` + `PresetSync` | **Device Verified V2.3** (`ec51501`) |
| 5 | `pomodoro` | Pomodoro Study | STUDY | 25m | Work 25m + isolated 5m auto break + distracting blocklist | `:core` + `PomodoroCompletionPolicy` | **Device Verified V2.3** (`ec51501`) |
| 6 | `exam` | Exam Mode | STUDY | 120m · Strict/Allowlist | Strict exam allowlist + Shorts/Reels/unsafe domains | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 7 | `sleep` | Sleep Mode | WELLBEING | 480m · Strict/DND | DND + night allowlist + optional 21:30 reminder | `:core` + Alarm code | `UNIT_VERIFIED` · **Hardware Pending** |
| 8 | `work` | Work Mode | PRODUCTIVITY | 60m · DND | Social/gaming blocklist + DND suggestion | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 9 | `social_detox` | Social Media Detox | DETOX | 120m | Social apps + Reels/Shorts blocked | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 10 | `reels_free` | Reels-Free Mode | DETOX | 90m | IG/FB Reels + Shorts filter | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 11 | `shorts_free` | Shorts-Free Mode | DETOX | 90m | YouTube Shorts filter | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 12 | `browser_study` | Browser Study Mode | STUDY | 60m | `browserAllowlistMode` (fail-closed) | `:core` + `BrowserSessionTracker` | **Device Verified V2.3** (Chrome & Brave) |
| 13 | `custom` | Custom Focus Mode | CUSTOM | 45m | User-editable apps, domains, limits & swatches (now live-tinted!) | `:core` + UI fix | `IMPLEMENTED` · **Retest Swatch** |
| 14 | `safe_browsing` | Safe Browsing Mode | SAFETY | 180m | Blocks `blockUnsafeDomains` | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 15 | `gaming_detox` | Gaming Detox | DETOX | 180m · Strict | Blocks gaming apps (incl. `FourPlayers` XBoost Home fallback) | `:core` + PresetSync | `Stage D FourPlayers Verified` |
| 16 | `morning_routine` | Morning Routine | WELLBEING | 45m | Social/video morning cap | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 17 | `family_time` | Family Time | FAMILY | 90m | Blocks social/gaming + DND suggestion | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 18 | `reading` | Reading Mode | STUDY | 45m · Allowlist | Reading app allowlist (fail-open safety guard on empty install) | `:core` + `validateAllowlist` | Verified allowlist check |
| 19 | `digital_minimalist` | Digital Minimalist | DETOX | 180m · Allowlist | Core utility allowlist + unsafe domains | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 20 | `weekend` | Weekend Balance | WELLBEING | 120m | `appLimitsMin` balanced caps | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 21 | `meeting` | Meeting / Class | PRODUCTIVITY | 60m · Strict/DND | DND + distraction blocklist | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 22 | `meditation` | Meditation Mode | WELLBEING | 20m · DND | Calm allowlist + DND | `:core` | `UNIT_VERIFIED` · **Hardware Pending** |
| 23 | `mindful` | Mindful Mode | WELLBEING | 60m | 5s `MINDFUL_PAUSE` countdown before social/YT | `:core` | Verified Stage C (`55b2955`) |
| 24 | `screen_reduction` | Screen-Time Reduction | DETOX | 120m | Daily time + launch caps (`30m` / `8` opens). **Fixed HI `LocaleHelper` key (`screen_reduction`)** | `:core` + Locale check | `UNIT_VERIFIED` · **Retest HI Live** |
| *Preview* | `group_study` | Group Study Mode (Future) | STUDY | 50m · **Disabled** | `futureScoped = true, enabled = false`; shows Future Preview dialog | `StageEVerificationTest` | Verified Preview lock |
