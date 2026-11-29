# User Journey Audit — First-Time User Experience & Core Flows

**Persona Lens:** First-time Indian student (Class 12 / JEE / University), Non-technical Parent, and Daily Power User on Android 16 (Infinix NOTE 50X 5G).

---

## Journey 1 — Fresh Install -> Onboarding -> First Focus Session (Portrait)
1. **Onboarding (`OnboardingScreen.kt`):** Clean 3-page sanctuary intro with inline language (`EN / हिन्दी / System`) & Daily Goal (`60m..240m`) chips.
   - **Friction:** Never explains or asks Android 13–16 **Notification Permission** (`FU-005`), so session completion notifications fail silently (`importance=NONE`). Cannot replay onboarding later (`FU-043`).
2. **Lands on `Modes` Home (`01_modes_home.png`):** Sees `"Today's focus"` + `"Start focusing"` (starts 50m Study Mode directly!) and 3 tiles (`Study Mode`, `Kids Mode`, `YouTube Stu...`).
   - **Friction:** New user doesn't realize `"Start focusing"` on `Modes` starts a **50m Study Mode** (blocking all social & gaming apps!) whereas tapping `Focus` tab gives **25m Focus**! Furthermore `YouTube Stu...` is cut off and `"All 25 Modes"` sounds like 25 active modes even though 1 is disabled Future preview (`FU-027`, `FU-028`).
3. **Switches to `Focus` Tab (`03_focus_idle.png`):** Sees amber `"Enable blocking"` box, `Focus | Stopwatch | Pomodoro` toggle, big `25:00` ring, and duration chips... **NO `Start focusing` BUTTON VISIBLE (`FU-006`)!** User must scroll down past Strict/Subject/Sound rows to start! When starting a `25m` Focus or `Stopwatch` (`18d`, `18j2`), circle confusingly displays `"Study Mode"` instead of user's subject or `"Stopwatch"` (`FU-017`).

**FTUE Verdict:** **3.0 / 5** — Warm visuals, but broken `Start focusing` above-the-fold placement and silent notification gap hurt first impression.

---

## Journey 2 — Setting Up Distraction Blocking & Content Filters
1. **Taps `"Set up blocking"` -> `Shield` Tab (`05_shield_apps_top.png`):** Taps `"Turn on Shield"` -> reads clear prominent Accessibility Disclosure (`I agree · open settings`).
2. **Sideloaded Android 16 Friction (`FU-004`):** Android 16 blocks Accessibility with `Restricted setting` unless App Info -> 3-dots -> `Allow restricted settings` is toggled first (`ACCESS_RESTRICTED_SETTINGS reject`), and Infinix XOS sets `POPUP_BLOCK: deny` + battery optimization. App shows battery card AFTER accessibility is enabled (`19_shield_bound.png`), but gives **0 help** for Restricted Settings BEFORE accessibility is turned on!
3. **Enabling Rules (`06_shield_app_list.png`, `19_shield_bound.png`):** Selecting an app works cleanly (`Blocked (1)`), tracking usage (`1m today · 2 opens`).
   - **Critical Failure (`FU-001`):** Launching blocked `1 2 3 4 Player Games` triggers FocusUp's overlay, which **self-destructs every ~1.2 seconds**, strobing back into the game (`blocking_flicker_logcat.txt`). Same strobe breaks Chrome (`example.org`), Brave (`example.org`), and YouTube Shorts (`yt_study_shorts_logcat.txt`).
   - **Toggle Bug (`FU-007`):** Trying to turn `Protection is active` OFF opens onboarding disclosure `"I agree · open settings"`.
   - **Website Filter Input (`FU-015`):** Typing domain on `Shorts & Web` pins clipped `Save domains` atop the NavBar (`task-2647` failed click until manually scrolling IME away).
   - **Instagram Reels (`FU-013`) & Empty YT Study (`FU-014`):** Launching Instagram Reels did not trigger blocking; `YouTube Study Mode` without manual allowlist items lets all non-Home videos play unrestricted.

**Blocking Journey Verdict:** **1.5 / 5** — `FU-001` overlay strobe loop and IG/YT edge failures break core product trust.

---

## Journey 3 — Study Planning & Reviewing Insights
1. **`Plan` Tab (`07_plan_today.png`, `17a..17g`):** Adding a task, marking complete (`LineThrough`), picking exam dates, and adding recurring time schedules all persist accurately.
   - **Friction:** `"Add your first study goal above"` points up when button is below (`FU-033`), `Subjects & schedules` collapses cleanly, yet `Subject Chapters` and `"Deterministic Daily Timetable"` crowd Today view and report `"1 blocks"`. Clicking `Schedules` on Shield tab does nothing (`FU-031`).
2. **`Insights` Tab (`08`, `09`, `13e`):** Charts & 28-day heatmap show true SQLite data (`8m`), real Device Screen Time (`35h 4m`), and working Share Sheet.
   - **Friction:** Dead `Goals & Focus Garden` & `Session history` rows ignore taps (`FU-031`), Seed Stage 1 looks blank (`FU-034`), Settings appears in 4 places (`FU-032`), and Hindi still shows English `"2 sessions · 8m"` (`FU-035`).

**Planner/Insights Verdict:** **3.4 / 5** — Accurate offline DB math undermined by copy/navigation polish gaps.

---

## Journey 4 — Strict Commitment Integrity & Ambient Focus
1. User enables **Strict Commitment (10s exit delay)** (`18g..18h`) and picks **Soft Rain** (`03e`) -> locks phone or switches to PDF reader to study.
   - **Failures:** `MainActivity.onStop()` immediately kills ambient audio (`FU-009`), Strict commitment can be bypassed in **0 seconds** simply by tapping any favourite tile on `Modes` (`FU-002`), and Pomodoro auto-break never launches if screen is off (`FU-023`).

**Deep Study Verdict:** **2.2 / 5** — `FU-002` and `FU-009` severely weaken deep-work sessions.

---

## Journey 5 — Parent Locking Kids Mode / Adult Confirming 18+ Plus
1. **Child Safety:** By default `UserAgeContext = UNKNOWN` -> zero ads (`MobileAds.initialize` skipped), zero billing, strict safety. Parent Area is cleanly PIN/biometric locked (`06d`, `ui_kids_parent_now.xml`).
   - **Friction:** Switching from `Kids / Parent` to `Apps` on `Shield` resets Parent unlock immediately (`FU-040`). On `More`, `"Parent Configuration Area"` is duplicated twice (`FU-043`). Offline user cannot wipe local DB if remote delete fails (`FU-011`). Adult 18+ selection of `360 min` preset fails against backend `180` cap (`FU-018`). **Play compliance risk:** Manifest still ships `AD_ID` & `WorkManagerInitializer` (`FU-003`).
