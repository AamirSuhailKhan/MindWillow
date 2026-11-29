# Competitor Functional & Identity Gap Analysis — FocusUp V2.1 (`777a9a6`)

**Creative Mandate Check:** Preserve FocusUp's original **Organic Sanctuary** identity (`WarmCream`, `PureIvory`, `Evergreen`, `NightCanopy`, botanical canvas illustrations) — **never copy Regain or Rewise** visual styling, dark-neon palettes, or layout tropes.
**Functional Comparison Lens:** Evaluate whether FocusUp delivers reliable day-to-day commercial utility compared to mature student/focus blocker & parental-wellbeing categories, based strictly on FocusUp's verified codebase and physical Infinix NOTE 50X 5G testing.

---

## 1. Visual Identity & Positioning Differentiation

| Dimension | FocusUp Organic Sanctuary (`777a9a6`) | Gap to Reach World-Class Commercial Craft |
|---|---|---|
| **Visual Personality** | Distinct serene parchment & Evergreen botanical direction (`01_modes_home.png`, `12_dark_modes.png`, `03_focus_idle.png`) — visually completely distinct from neon-dark / arcade blockers | Remove cool lilac Material 3 dialog bleed (`#ECE6F0`, `FU-008`), M3 tall bar slider (`FU-037`), clipped swatches (`FU-038`), and lifeless Stage 1 Seed card (`FU-034`) |
| **Target Affordance Clarity** | Combines Student Prep (`My Plan`, `Subjects`, `Exam Countdown`, `YouTube Study`), Deep Focus (`24 Active Modes`, `Strict 10s`), and Ad-Free `Kids Mode` in one offline tool | Resolve below-the-fold `Start focusing` CTA (`FU-006`), empty-direction wording contradictions (`FU-033`), and developer copy (`FU-039`) |
| **Accessible Pricing Model** | Free offline core + proposed **₹15/month** optional Plus + 1 optional 18+ rewarded ad (60 min) + zero child ads | Fix P0 blocking/strict defects + compliance manifest (`FU-003`) before external pricing/Play testing (`FU-EXT-01`, `FU-EXT-02`) |

---

## 2. Core Functional Parity & Differentiator Gaps (Evidence-Backed)

| Functional Pillar | Commercial Expectation | FocusUp Verified Status (`777a9a6`) | Closing Issue(s) |
|---|---|---|---|
| **1. Rock-Solid App Blocking** | Instant solid shield over distracting apps with zero tap-through leaks | **FAILING (`FU-001`)**: Attaches cleanly, then self-destructs every ~1.2s (`blocking_flicker_logcat.txt`), allowing 200ms tap-throughs | `FU-001`, `FU-047` |
| **2. Strict Lockout Integrity** | Unbreakable commitment once Strict mode is toggled on | **FAILING (`FU-002`)**: Strict 10s exit works inside Focus tab (`18g`), yet tapping any mode in `Modes` kills it in **0 seconds** | `FU-002` |
| **3. Shorts & Reels Filtering** | Reliable one-tap prevention of doom-scrolling Shorts & Reels | **PARTIAL (`FU-013`)**: YouTube Shorts detected (`yt_study_shorts_logcat.txt`, then hit `FU-001`); **Instagram Reels URL bypassed** detection entirely | `FU-001`, `FU-013` |
| **4. Educational YouTube Filtering** | Study-only YouTube experience without endless recommendations | **WEAK DEFAULT (`FU-014`)**: Empty allowlist permits all non-Home videos; `SEARCH` allowed; 4-char match scans arbitrary screen snippet | `FU-014` |
| **5. Browser Study & Domain Rules** | Consistent URL blocking across Chrome/Brave plus safe study allowlists | **PARTIAL (`FU-015`, `FU-016`, `FU-026`)**: Chrome/Brave `url_bar` blocked `example.org` (hit `FU-001`); `browserAllowMode` fails open on hidden toolbar; IME crushes `Save domains`; Mode UI skips normalization | `FU-001`, `FU-015`, `FU-016`, `FU-026` |
| **6. Focus Audio & Lock-Screen Continuity** | Soundscapes & ongoing notification survive leaving the app or locking screen | **FAILING (`FU-005`, `FU-009`, `FU-010`, `FU-023`)**: Audio stops in `onStop()`; `POST_NOTIFICATIONS` never requested; inexact alarms; Pomodoro auto-break dies in background | `FU-005`, `FU-009`, `FU-010`, `FU-023` |
| **7. Bilingual First-Time Student/Parent UX** | Plain everyday EN & HI language, easy OEM permission setup, no dead rows | **PARTIAL**: Crisp `537/537` strings, yet `13e` leaks English `"sessions"`/`"m"`/`"h"`, Restricted Settings/OEM guidance lacks pre-enable help (`FU-004`), active toggle re-asks consent (`FU-007`), and `Reading` mode locks phones missing Kindle (`FU-025`) | `FU-004`, `FU-007`, `FU-025`, `FU-031`, `FU-035`, `FU-036` |
| **8. Kids Mode & Play Families Safety** | Strictly isolated zero-ad environment with reliable PIN persistence & Play policy cleanliness | **BLOCKED AT MANIFEST (`FU-003`)**: UI hides ads/billing properly (`10`), yet merged manifest includes `AD_ID` + auto `WorkManager`/`AdServices`/`MobileAdsInitProvider`; subtabs reset Parent unlock (`FU-040`) | `FU-003`, `FU-040`, `FU-UNV-01` |

---

## 3. Summary Competitive Verdict

FocusUp's architectural blueprint (offline-first SQLite v5, pure Kotlin policy core, 24 active study/detox/kids modes, local timetable + exam tracker, Calm Organic Sanctuary art) gives it **genuine product differentiation** once stabilized. Today, however, **P0 enforcement regressions (`FU-001`, `FU-002`) and missing background continuity (`FU-005`, `FU-009`, `FU-010`, `FU-023`)** prevent it from competing safely against established blockers until Stage C completes.
