# MindWillow — Owner Manual Acceptance Guide (`Infinix NOTE 50X 5G`, Android 16)

> **Purpose:** Complete step-by-step physical phone acceptance guide for the owner to run personally after handover. Per the final handover boundary, **no physical-device ADB testing, Wireless ADB connections, or device installs were executed by the agent** (`OWNER_MANUAL_ACCEPTANCE_PENDING`).
> **Target Device:** `Infinix NOTE 50X 5G` (`Infinix_X6857B`, Android 16, `720×1600`, XOS)
> **Safe Data Rule:** **NEVER** run `adb shell pm clear com.stillfocus.app` or wipe `stillfocus.db` / `stillfocus_vault.xml` on your primary test install unless testing an isolated synthetic QA install. Always use `adb install -r`!
> **QA Isolation Warning:** `app-adfree-qa.apk` (`com.stillfocus.app.qa`) has its own separate database, preferences, Keystore keys, and alarms, so it will **not** touch your main `com.stillfocus.app` data. **HOWEVER, NEVER enable Accessibility Service or Notification Listener for BOTH `MindWillow` and `MindWillow QA` at the same time** — running two accessibility blockers simultaneously will cause competing overlays and false blocks. Always toggle the other build's Accessibility OFF before testing one.
> **Diagnostic Script Helper:** Use [scripts/device-gate.ps1](../scripts/device-gate.ps1) (safe read-only `-Scenario StatusOnly` by default).

---

## Part 1 — Quick Smoke Tests (~10 Minutes, Run First)

Run these 6 fast checks right after installing `app-adfree-debug.apk` to confirm the core loop is healthy before spending time on the comprehensive matrix:

| Smoke ID | Check (English / Hinglish) | Exact Steps | Expected Result | Pass / Fail |
|---|---|---|---|---|
| `SMK-01` | **Safe Upgrade & SQLite `v9 -> v10` Check** (`Purana data safe hai?`) | Run `adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk`; open `Modes`, `Progress`, `Planner`, `Garden`, `More` | App opens cleanly as **MindWillow** (`2.3.0`, `Schema v10`); existing sessions, all 24 modes & custom order, Planner items, Garden plants, Settings, and Caregiver PIN remain intact | `PENDING` |
| `SMK-02` | **3-Step Quick Block** (`3-step jaldi block`) | On `Home` / `Shield`, tap **Quick Block** -> Step 1 pick Instagram -> Step 2 pick `15m` -> Step 3 keep exceptions -> Start -> open Instagram | Solid overlay appears immediately with zero flash/touch-through; `Return home` exits cleanly; dialer/camera still open | `PENDING` |
| `SMK-03` | **Focus Timer, Plant Growth & Audio** (`Timer + Paudha + Awaaz`) | Open `Focus` -> pick *Small Oak* or *Peace Lily* -> preview *Rain* sound -> start `2m` Focus -> pause/resume -> finish | Plant grows smoothly `0% -> 100%`, audio preview stops/plays cleanly, and 1 plant + session saves in `Garden` & `Progress` | `PENDING` |
| `SMK-04` | **YouTube Study Guard** (`Sirf padhai wale channels`) | Activate `YouTube Study Mode` (`@khanacademy` approved) -> open YouTube -> watch `@khanacademy` -> tap Home & Shorts | `@khanacademy` plays cleanly; YouTube Home, Shorts, and non-approved channels block immediately | `PENDING` |
| `SMK-05` | **Notification Filter & Shade** (`Shade & Notifications`) | Pull Notification Shade over a blocked overlay -> close shade; optionally enable Notification Filter in `Shield` -> verify Alarm/Call stay intact | Shade suspends overlay cleanly and restores it on close; non-ongoing blocked-app alerts clear while alarms/calls remain untouched | `PENDING` |
| `SMK-06` | **Kids Mode & QA Isolation** (`Bachchon ka mode`) | *(Optional in `com.stillfocus.app.qa`)* Enable Kids Mode + PIN -> test unapproved app & regular YouTube -> exit with PIN | Unapproved apps blocked, regular YouTube redirects to Kids checklist, and PIN required to exit | `PENDING` |

---

## Quick Hinglish Companion Checklist (फटाफट गाइड)

1. **Install (`adb install -r`):** Naya `app-adfree-debug.apk` purane data par upar se install karo (`pm clear` BILKUL mat chalana). Check karo `stillfocus.db`, saved modes, aur Parent PIN intact rahe.
2. **Permissions & XOS Survival:** Accessibility Settings se *MindWillow* ON karo, App Info -> Unrestricted Battery allow karo. Confirm karo notification shade kholne par overlay hat-ta hai aur band karte hi turant wapas aata hai.
3. **310-Launch Blocking Check:** Niche diye table ke hisaab se blocked apps (`FourPlayers`, `Amazon`, `YouTube`, `Instagram`, `Snapchat`, `Chrome`, `Brave`) ko normal app switcher / home screen aur quick-reopen se khol kar dekho — zero screen-flash aur zero touch-through hona chahiye.
4. **Long Duration + YouTube Study + Kids:** 30m/1h/3h background timer + screen-off test karo, YouTube Study me `@khanacademy` chalna aur Home/Shorts/Comments block hona check karo, aur Kids Mode PIN + offline math/breathing/sketch verify karo.
5. **All 24 Modes & UI:** Har ek 24 mode ko ek baar activate karke verify karo; Dark Canopy, Hindi (`हिन्दी`), Landscape, 200% Font Scale, Widget, Quick Tile, Audio aur Backup Export/Merge check karke `Actual Result` aur `PASS/FAIL` bharo.

---

## Pre-Test Setup Commands (Windows PowerShell)

```powershell
# 1. Connect Infinix via Wireless Debugging (ONLY when you are physically at the phone)
adb pair <IP>:<PAIR_PORT> <PAIR_CODE>
adb connect <IP>:<DEBUG_PORT>
adb devices -l

# 2. Check existing MindWillow data BEFORE installing (non-destructive)
powershell -ExecutionPolicy Bypass -File .\scripts\device-gate.ps1 -Scenario StatusOnly

# 3. Install latest local release candidate WITHOUT clearing app data
adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk

# 4. Re-verify installed package version, signature, and clean Accessibility bind
powershell -ExecutionPolicy Bypass -File .\scripts\device-gate.ps1 -Scenario StatusOnly -ExpectedApkPath app\build\outputs\apk\adfree\debug\app-adfree-debug.apk
```

---

## Part 2 — Comprehensive Acceptance Tests (Sections A–K)

> Fill **Actual Result**, **Pass / Fail**, and **Evidence Path** directly in your copy as you execute each test on hardware.

### Section A — Installation, Identity & Data Preservation (`Infinix_X6857B`)

| Test ID | Feature | Sev | Preconditions | Exact Steps | Expected Result | Actual Result | Pass/Fail | Evidence Required | Failure Troubleshooting |
|---|---|---|---|---|---|---|---|---|---|
| `MAN-A01` | In-Place Upgrade & Identity | **P0** | Existing `com.stillfocus.app` install with sessions/modes | Run `adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk`; open app; run `device-gate.ps1 -Scenario StatusOnly` | Updates cleanly (`Success`); displays **MindWillow** title/icon; `versionName=2.3.0`, `versionCode=4` | `PENDING` | `PENDING` | `provenance.txt`, home screenshot | Check signature mismatch (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`); confirm original debug keystore used |
| `MAN-A02` | **Critical SQLite `v9 -> v10` Migration & Vault Preservation** | **P0** | Existing `v9` install with sessions, modes, custom order, timed block, subjects, chapters, tasks (+ YT links), exams, plans, study items, garden plants, settings, & Caregiver vault PIN | After `adb install -r`, inspect `Progress -> History`, `Modes` (custom order & schedules), `Shield` (timed blocks & rules), `Planner` (subjects, chapters, tasks, exams, YT Study links), `Garden` (plant count & badges), `More -> Developer Build Info` (`Schema v10` on debug), and unlock `Parent Area` with existing PIN; force-close and reopen app twice | Zero crash on startup or migration (`PRAGMA user_version = 10`); all record counts, stable IDs, mode ordering (`display_order`), task/YT references, appearance/goal settings, and Caregiver Vault PIN remain intact with zero duplicates and smooth scroll/history loading on repeated launches | `PENDING` | `PENDING` | `Progress` + `Modes` + `Planner` + `Garden` + `Build Info` screenshots | Capture `adb logcat -d -s AndroidRuntime:E SQLiteLog:E` if migration fails |
| `MAN-A03` | First Launch Accessibility Prompt | **P1** | Accessibility disabled | Open `Shield` tab -> tap enable -> read disclosure -> tap Agree -> allow Restricted Settings in App Info if prompted -> enable service | Disclosure clearly explains on-device use before opening Settings; Shield reads **Protection ready** when back in app | `PENDING` | `PENDING` | `Shield` ready screenshot | Android 16 sideload: Settings -> Apps -> MindWillow -> `⋮` -> Allow restricted settings |

---

### Section B — Blocking Reliability (`310` Representative Trials)

> **Instructions:** Do **NOT** rely solely on `am force-stop`. Alternate normal Home/Recents/App-Drawer launches cleanly. You may optionally run `powershell -ExecutionPolicy Bypass -File .\scripts\device-gate.ps1 -Scenario ReopenStress -TargetPackage <pkg> -Reopens 30 -AllowTargetForceStop` for a target app and review the resulting `device-gate.mp4` frame-by-frame to check for flash, flicker, or touch-through.

| Test ID | Target App / Package | Sev | Preconditions | Exact Steps & Trial Target | Expected Result | Missed | Flicker | Touch-Through | Wrong Block | Actual Result | Pass/Fail | Evidence Required |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| `MAN-B01` | `1 2 3 4 Player Games` (`com.JindoBlu.FourPlayers`) | **P0** | Timed block 15m or Gaming Detox active | **30 launches** (15 ordinary Home/Drawer + 15 rapid force-stop/Recents) | Solid opaque overlay every launch over Unity splash & XBOOST AI popup; `Return home` exits cleanly | `_ / 30` | `_` | `_` | `_` | `PENDING` | `PENDING` | Video/logcat (`device-gate.mp4`) |
| `MAN-B02` | Amazon (`in.amazon.mShop.android.shopping` / web) | **P0** | Amazon selected in Timed block / Study mode | **30 launches** (15 launcher/notifications + 15 rapid switches) | Immediate block overlay; zero product feed flash or scrollable touch-through | `_ / 30` | `_` | `_` | `_` | `PENDING` | `PENDING` | Screen recording / photos |
| `MAN-B03` | YouTube (`com.google.android.youtube`) | **P0** | YouTube selected in block mode / Detox | **30 launches** (normal tap + deep links + Recents) | Full app blocked steadily without audio continuing behind overlay | `_ / 30` | `_` | `_` | `_` | `PENDING` | `PENDING` | Screen recording |
| `MAN-B04` | Instagram (`com.instagram.android`) | **P0** | Instagram blocked in Study / Social Detox | **30 launches** (feed + DM notifications + Recents) | Full app blocked steadily; test Reels feed mode separately under section C/D | `_ / 30` | `_` | `_` | `_` | `PENDING` | `PENDING` | Screen recording |
| `MAN-B05` | Snapchat (`com.snapchat.android`) | **P0** | Snapchat blocked in Social Detox | **30 launches** (launcher + lockscreen notification) | Full app blocked immediately; zero camera viewfinder leak | `_ / 30` | `_` | `_` | `_` | `PENDING` | `PENDING` | Screen recording |
| `MAN-B06` | Google Chrome (`com.android.chrome`) | **P0** | Blocked URL (`example.com`) or Browser Study allowlist active | **30 launches/navigations** (type URL, scroll to hide omnibox, cookies/3-dot popup, NTP) | Allowlisted domain (`khanacademy.org`) stays open across scroll/3-dot menus; non-allowlisted site holds solid block | `_ / 30` | `_` | `_` | `_` | `PENDING` | `PENDING` | Screen recording |
| `MAN-B07` | Brave Browser (`com.brave.browser`) | **P0** | Same Browser Study / domain block rules active | **30 launches/navigations** (URL entry, Brave shields popup, scroll, tabs) | Same deterministic fail-closed domain enforcement + zero menu false blocks | `_ / 30` | `_` | `_` | `_` | `PENDING` | `PENDING` | Screen recording |
| `MAN-B08` | Mixed Multi-App Transitions | **P0** | Study Mode + Timed block mixed setup | **100 real manual transitions** cycling Home -> Recents -> WhatsApp/Dialer (allowed) <-> Blocked Apps <-> Notification Shade <-> Rotation <-> Split-Screen | **100% safe apps open cleanly; blocked apps restrict immediately; Shade suspends & restores overlay cleanly; dual split panes hold overlay** (`310 total trials across B01–B08`) | `_ / 100` | `_` | `_` | `_` | `PENDING` | `PENDING` | Summary log + video notes |
| `MAN-B09` | 3-Step Quick Block (`GardenQuickBlock`) | **P0** | Accessibility ON; no active timed block | Tap **Quick Block** -> Step 1 pick 2 apps -> Step 2 choose `15m` -> Step 3 review exceptions -> Activate -> lock/wake phone -> wait expiry | `TimedAppBlock` activates immediately, survives screen-off, keeps exception apps open, and clears automatically on expiry | `N/A` | `_` | `_` | `_` | `PENDING` | `PENDING` | Quick Block screenshots |

---

### Section C — Long-Duration Protection & XOS Recovery

| Test ID | Feature | Sev | Preconditions | Exact Steps | Expected Result | Actual Result | Pass/Fail | Evidence Required | Failure Troubleshooting |
|---|---|---|---|---|---|---|---|---|---|
| `MAN-C01` | 30-Minute Timed/Focus Protection | **P0** | Battery optimization Unrestricted; Accessibility ON | Start 30m Study session; lock screen 15m; wake & open blocked app 5x; wait until natural expiry | Remains enforced full 30m; fires completion alarm/notification; unblocks immediately upon expiry | `PENDING` | `PENDING` | Notification & post-expiry screenshot | Check `dumpsys alarm` and `FocusScheduler` logs |
| `MAN-C02` | 1-Hour Ordinary Background Navigation | **P0** | Active 60m mode + browser/notes active | Use phone normally (Calls, SMS, Chrome allowlisted site, camera) for 60m | Zero false blocks on Dialer/Settings/Launcher; zero overlay leaks on blocked apps at 15/30/45/60m | `PENDING` | `PENDING` | Spot-check timestamps | Check `FocusShield` logs for transient unknown window ticks |
| `MAN-C03` | 3-Hour Stress + XOS Process Recovery | **P0** | 180m Deep Focus / Reading active; test XOS idle/background cleanup | Run normal daily standby + background memory pressure (`Settings -> Shield`); if XOS reclaims Accessibility, open app/Shield | UI never fakes `"Protection active"`; immediately surfaces **Protection interrupted** banner + single tap Settings recovery | `PENDING` | `PENDING` | `Shield` interrupted + recovered screenshots | Run `adb shell dumpsys activity exit-info com.stillfocus.app` to confirm reason |

---

### Section D — YouTube Study Mode Verification

| Test ID | Feature | Sev | Preconditions | Exact Steps | Expected Result | Actual Result | Pass/Fail | Evidence Required | Failure Troubleshooting |
|---|---|---|---|---|---|---|---|---|---|
| `MAN-D01` | Empty Allowlist Fail-Closed & `@khanacademy` Playback | **P0** | `YouTube Study Mode` active (`allowlist`: `@khanacademy` + `@iit`, then test empty list) | First clear rules -> open YouTube (expect block); next approve `@khanacademy` -> tap `"Open"` or search/watch video `@khanacademy`; switch videos -> open Home -> tap Shorts -> open `@MrBeast` | Empty allowlist blocks all of YT; approved `@khanacademy` plays full video cleanly without rec-card false block; `@MrBeast`, Home, & Shorts block cleanly | `PENDING` | `PENDING` | Playback & block screenshots | Inspect YT node IDs (`FocusShield`) if YT updated view hierarchy |
| `MAN-D02` | Comments Drawer, Fullscreen & Rapid Switch | **P1** | `@khanacademy` or `@3blue1brown` watching | Tap Comments on non-kids video (`YouTube 21.47+`); rotate fullscreen; rapidly swipe Recents YT <-> Chrome <-> Settings | Opening Comments attaches `youtube_comments_blocked` immediately; closing returns watch cleanly; zero crash on rapid switching | `PENDING` | `PENDING` | Comments overlay screenshot | Verify `yt_comments_sheet_open` / `engagement_panel_comments` |
| `MAN-D03` | Deep Focus / Strict Edit Lock | **P1** | `Deep Focus Mode` (`strictMode = true`) active | Open `Shield -> YT Study` -> try editing item note, deleting rule, or tapping `"Open lesson"` | Edit inputs/delete disabled cleanly; `"Open lesson"` shows blocked under non-study/strict boundary | `PENDING` | `PENDING` | Disabled UI screenshot | Confirm `editsLocked` condition matches `canModifyStudyRules` |

---

### Section E — Kids Mode & Caregiver Security

| Test ID | Feature | Sev | Preconditions | Exact Steps | Expected Result | Actual Result | Pass/Fail | Evidence Required | Failure Troubleshooting |
|---|---|---|---|---|---|---|---|---|---|
| `MAN-E01` | Caregiver Setup & Offline Recovery (Use Isolated `app-adfree-qa.apk` `com.stillfocus.app.qa`!) | **P0** | Install `app\build\outputs\apk\adfree\qa\app-adfree-qa.apk` side-by-side so personal `com.stillfocus.app` PIN/DB stays untouched | Open `Shield -> Kids / Parent` in **MindWillow QA** -> create PIN -> verify OK stays disabled until checkbox + last 4 chars -> save recovery code | `Strong` biometric toggle available if enrolled; PIN saves atomically; wrong PIN triggers 30s -> 2m -> 10m escalating lockout without touching personal app data | `PENDING` | `PENDING` | PIN & recovery dialogs screenshots | Ensure device has screen-lock + Class 3 fingerprint if testing biometrics |
| `MAN-E02` | Kids Isolation, Approved Apps & `+15m` Guards | **P0** | Kids Mode activated with 1 approved app (e.g., Calculator / Notes) & YT Kids guided ON | Open Regular YouTube -> observe `KIDS_YOUTUBE_REDIRECT`; attempt Chrome (`example.com` vs Safe Browsing); verify approved cap expires & disables app button; verify Quick Tile & Settings deletion refuse Kids exit without PIN | Zero ads/billing visible (`MindWillow Plus` hidden); Quick Tile opens app safely without exiting Kids; regular YT redirects to YT Kids checklist | `PENDING` | `PENDING` | Kids dashboard & YT redirect screenshot | Confirm `Youtube Kids` package visibility (`queries`) if installed |
| `MAN-E03` | Interactive Offline Kids Activities & Bedtime Lock | **P1** | Kids Mode active | Open **Breathing** (verify animated circle + inhale/hold/exhale + cycle counter), **Number Practice** (answer 3 problems -> score/streak increments), **Quiet Reading** (4 bilingual story pages Next/Prev), **Sketch** (draw strokes, swap colors, undo, clear) | All 4 modules operate smoothly offline with zero timers-posing-as-activities; school/bedtime window locks edits cleanly | `PENDING` | `PENDING` | Screenshots of Quiz & Sketch Canvas | Report touch lag or clipped controls at `280 dpi` |

---

### Section F — Complete 24 Built-In Modes Verification Matrix

> **Rule:** Test activation, duration/configuration edit, restriction enforcement over a target app/site, pause/strict timing behavior, and clean completion/stop for EVERY mode below (`ModeCatalog.defaultModes()`), plus `group_study` Future Preview lock.

| # | Mode ID | Default Name | Default Dur / Flags | Steps to Verify | Expected Result | Actual Result | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|---|---|
| 1 | `study` | Study Mode | `50m` · Social+Gaming+Shorts/Reels | Activate -> open Instagram & Short -> Pause -> Finish | Both blocked; Pause halts timer cleanly | `PENDING` | `PENDING` | Log/shot |
| 2 | `kids` | Kids Mode | `60m` · Allowlist+Strict+PIN Exit | Activate -> test unapproved app -> test regular YT -> exit via PIN | Unapproved blocked; YT redirects; PIN required | `PENDING` | `PENDING` | Shot |
| 3 | `youtube_study` | YouTube Study Mode | `45m` · YT Study (`90m` YT limit) + Shorts | Activate -> test `@khanacademy` vs Home vs Shorts | `@khanacademy` plays; Home/Shorts block | `PENDING` | `PENDING` | Shot |
| 4 | `deep_focus` | Deep Focus Mode | `90m` · Strict + Social/Video/Gaming + DND hint | Activate -> attempt early stop (`10s` wait) -> test blocked app | 10s Strict timer runs; elapsed focus saved on end | `PENDING` | `PENDING` | Shot |
| 5 | `pomodoro` | Pomodoro Mode | `25m` · Social+Shorts/Reels | Start 25m sprint -> verify Settings / quick break transition | Break phase displays amber ring (`5m` break) | `PENDING` | `PENDING` | Shot |
| 6 | `exam` | Exam Mode | `120m` · Strict+Unsafe Web+DND | Activate -> open distracting app & unsafe domain -> test Strict end | App & unsafe site blocked; strict countdown fires | `PENDING` | `PENDING` | Log |
| 7 | `sleep` | Sleep Mode | `480m` · 22:30–06:30 schedule + DND | Toggle schedule ON or activate manually -> verify overnight rule | Social/Video/Games blocked; 22:30 overnight wrap | `PENDING` | `PENDING` | Log |
| 8 | `work` | Work Mode | `60m` · M–F 09:00–17:00 + Social/Games | Activate -> verify workplace apps allowed while games/social block | Gaming/social blocked; Slack/Gmail/Outlook allowed | `PENDING` | `PENDING` | Log |
| 9 | `social_detox` | Social Media Detox | `120m` · Social + `5` IG launch cap + Reels | Launch Instagram 5 times (allow up to 5 if unblocked? Wait: blocked by `apps` first; test IG launch cap cleanly if removed from full block) | Blocks full list OR triggers `launch_limit_reached` >5 opens | `PENDING` | `PENDING` | Log |
| 10 | `reels_free` | Reels-Free Mode | `60m` · `blockReels = true` | Activate -> open IG/FB Home vs IG/FB Reels tab | Home allowed; Reels viewer triggers overlay | `PENDING` | `PENDING` | Shot |
| 11 | `shorts_free` | Shorts-Free Mode | `60m` · `blockShorts = true` | Activate -> open YT regular video vs YT Shorts | Regular video stays open; Shorts triggers overlay | `PENDING` | `PENDING` | Shot |
| 12 | `browser_study` | Browser Study Mode | `60m` · Study domain allowlist + Safe Web | Open `khanacademy.org` vs `example.com` in Chrome/Brave | `khanacademy.org` loads cleanly; `example.com` blocks | `PENDING` | `PENDING` | Shot |
| 13 | `custom` | Custom Mode | `30m` · Custom name/color swatch/apps | Create & edit custom mode (`8th` Rose/Blue swatch, 2 apps, 10m) -> activate -> verify row tint & order | Retains `display_order >= 1000`, custom color renders, blocks chosen apps | `PENDING` | `PENDING` | Shot |
| 14 | `safe_browsing` | Safe Browsing Mode | `120m` · `blockUnsafeDomains = true` | Open known adult/betting host in Chrome | Immediately blocked (`safe_browsing_blocked`) | `PENDING` | `PENDING` | Log |
| 15 | `gaming_detox` | Gaming Detox | `120m` · Gaming blocklist + `30m` caps | Launch `FourPlayers` or another game -> exit home | Immediate restriction; `30m` limit config visible in editor | `PENDING` | `PENDING` | Log |
| 16 | `morning_routine` | Morning Routine | `45m` · Daily 06:30–07:30 + Social/Video | Activate -> test Video/Social block vs Reader/Notes allowed | Blocks social/video cleanly during routine | `PENDING` | `PENDING` | Log |
| 17 | `family_time` | Family Time | `60m` · Social/Gaming/Video + DND hint | Activate -> verify dialer/camera remain open while entertainment blocks | Dialer/Camera safe; entertainment apps restricted | `PENDING` | `PENDING` | Log |
| 18 | `reading` | Reading Mode | `45m` · Allowlist (`DEFAULT_READING_STUDY_PACKAGES`) + empty guard | Verify allowlist guard toast if zero reading apps installed; test with 1 reader installed | Never locks out launcher/Settings; permits chosen reader only | `PENDING` | `PENDING` | Log |
| 19 | `digital_minimalist` | Digital Minimalist Mode | `180m` · Games/Video block + Mindful pause Social + Shorts/Reels | Open YouTube/Game (hard block) vs Telegram/Discord (`Mindful Pause` 5s) | Hard blocks games/video; 5s breathing pause on social | `PENDING` | `PENDING` | Shot |
| 20 | `weekend` | Weekend Mode | `120m` · Sat–Sun 09:00–18:00 + Work Comm | Activate or check Sat/Sun schedule -> open Outlook/Teams/Slack | Work communication apps restricted during weekend rest | `PENDING` | `PENDING` | Log |
| 21 | `meeting` | Meeting Mode | `30m` · Social+Gaming+DND | Activate + grant DND -> finish cleanly | Applies Priority DND (`INTERRUPTION_FILTER_PRIORITY`) and restores on stop | `PENDING` | `PENDING` | Log |
| 22 | `meditation` | Meditation Mode | `15m` · Social/Video/Games+DND | Activate + optional Soft Rain audio | Calm blocks + smooth audio focus until expiry | `PENDING` | `PENDING` | Log |
| 23 | `mindful` | Mindful Mode | `60m` · 5s breathing before Social + YouTube | Open Instagram or YouTube -> wait 5s countdown -> tap *"Continue for 5 min"* | Breathing countdown reaches 0 -> grants 5m temporary pass cleanly | `PENDING` | `PENDING` | Shot |
| 24 | `screen_reduction` | Screen-Time Reduction | `120m` · 30m Social/Video cap + 8 IG/Social launches | Verify EN/HI title (`Screen-Time Reduction`), cap slider, usage threshold | Clean bilingual name; enforces once Usage Stats >=30m or >8 launches | `PENDING` | `PENDING` | Log |
| *Preview* | `group_study` | Group Study Mode (Future) | `futureScoped = true`, Disabled | Tap `Group Study` preview row in `Modes` footer | Displays honest future-scoped dialog; cannot start fake sessions | `PENDING` | `PENDING` | Shot |

---

### Section G — Complete UI / UX, Animation, Accessibility & Localization Inspection

| Test ID | Area Checked | Sev | Steps | Expected Result | Actual Result | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|---|
| `MAN-G01` | Botanical Arch Logo & Palette | **P1** | Check App Drawer icon, Home header, Focus screen, Dark Canopy (`Settings -> Appearance -> Dark Canopy`) | Identical MindWillow Botanical Arch everywhere; rich midnight green surfaces in Dark Canopy (no white flash or lilac dialogs) | `PENDING` | `PENDING` | Light & Dark shots |
| `MAN-G02` | Real Plant Growth (`10` Species) & Builder / Simple View | **P1** | Pick *Small Oak* or *Peace Lily* -> run `2m` Focus countdown -> watch `0% -> 100%`; rotate mid-run; test 4-step Custom Mode Builder & Settings `Simple View (Easy Mode)` | Oak sapling & acorn / Peace Lily white spathe bloom monotonically from real elapsed %; break pauses growth (`0%`); Builder steps `1..4` save custom schedule & Simple View simplifies Home/nav cleanly | `PENDING` | `PENDING` | Start/Mid/Done/Garden shots |
| `MAN-G04` | All `10` Botanical Species, `Garden` & `Planner` | **P1** | Cycle all 10 species in `Focus` / `Garden`: **Fern, Lavender, Bonsai, Sakura, Lotus, Sunflower, Bamboo, Willow, Small Oak, Peace Lily**; open `Planner` -> add task, chapter & exam | All 10 species show distinct living botanical shapes and animate smoothly; `Garden` displays earned species & session count; `Planner` saves and persists tasks/exams cleanly | `PENDING` | `PENDING` | Garden + Planner shots |
| `MAN-G03` | Large Text (`200%`), Hindi (`हिन्दी`) & Landscape | **P1** | Set Android System Font Size = Largest (`2.0x`) + Hindi + Landscape (`1600×720`) across all 4 main tabs, Planner, Settings, Dialogs | Zero clipped text, zero overlapped buttons, adaptive 4-tab menu/`NavigationRail` activates cleanly, Pomodoro 2-line break labels wrap cleanly | `PENDING` | `PENDING` | `200%` / HI / Landscape shots |

---

### Section H — Android System Integrations

| Test ID | Feature | Sev | Steps | Expected Result | Actual Result | Pass/Fail | Evidence |
|---|---|---|---|---|---|---|---|
| `MAN-H01` | Widget & Quick Settings Tile | **P1** | Pin **MindWillow** Home Widget -> tap Widget -> start Focus -> verify live Chronometer; drag Quick Tile -> toggle -> verify sync during normal vs Strict/Kids lock | Widget opens Focus tab (`open_tab=1`), counts live, zero negative timer; Tile starts/stops normal sessions and opens MainActivity safely when Strict/Kids lock applies | `PENDING` | `PENDING` | Homescreen + QS shots |
| `MAN-H02` | Floating Timer Pill & Notifications | **P1** | Enable Floating Timer -> launch allowed app -> drag pill to corner -> rotate screen -> tap *Hide*; pull shade -> test ongoing session notification | Pill clamps cleanly inside safe screen insets, shows **X**, drags cleanly, & ongoing chronometer updates without duplicate completion alerts | `PENDING` | `PENDING` | App+Pill & Notif shots |
| `MAN-H03` | `8` Soundscapes (Preview + Vol), Notification Filter & Reboot Reconciliation | **P1** | Test all **8** Focus sounds (**Rain, Forest, Waves, Stream, Night, Fireplace, Wind, White Noise**) via **Preview** (start one -> tap another to verify cancellation) & **Volume** slider -> restart app -> verify volume saved -> start Focus -> finish; enable **Notification Distraction Filter** in `Shield` -> verify alert from blocked app snoozes while Alarm/Phone stay intact -> **Reboot phone** with active Focus / Bedtime schedule -> unlock phone | All 8 soundscapes play cleanly, switch without overlap, persist volume (`"settings"`), and stop cleanly; blocked-app non-ongoing alerts clear while ongoing/alarms stay untouched; after **Reboot**, `BootReceiver` reconciles active timers/schedules accurately without phantom strict bypass | `PENDING` | `PENDING` | Audio + Notif + Reboot log |
| `MAN-H04` | SAF JSON Backup (`MERGE` / `REPLACE` / PIN Guard), Diagnostics & TalkBack | **P1** | Export `mindwillow-backup.json` (`schema = 6`, verify **0** PIN hashes/recovery/install tokens in JSON) -> modify a task/setting -> test `MERGE` -> test `REPLACE` (verify Caregiver PIN is required if PIN configured & confirm Dark Canopy/goalMinutes sync immediately) -> copy **Sanitized diagnostic summary** -> enable **TalkBack** across Home, Focus, Shield, Modes, Planner, Garden, Kids, Settings, & overlays | JSON contains `schema: 6` & 0 secrets; `MERGE` preserves existing custom schedules & Kids safeguards without duplicates; `REPLACE` demands Caregiver PIN & restores cleanly; diagnostics contain version/reason codes with zero PII/notification text; TalkBack reads controls cleanly | `PENDING` | `PENDING` | Exported JSON + Diag + TalkBack |

---

### Section I — Performance & Memory Benchmarks (Optional Manual ADB Commands)

```powershell
# Run ONLY when measuring launch speed, jank, and heap on connected Infinix:
adb shell am force-stop com.stillfocus.app
adb shell am start -W -n com.stillfocus.app/.MainActivity

# Scroll Modes + Shield (100+ apps) + Focus Plant for ~15s, then dump metrics:
adb shell dumpsys gfxinfo com.stillfocus.app
adb shell dumpsys meminfo com.stillfocus.app
adb logcat -d -s StrictMode:* FocusShield:* AndroidRuntime:E
```
- **Target Acceptance Thresholds:** Cold `TotalTime < 1,500 ms`, Hot `< 250 ms`, `StrictMode = 0` lines, `AndroidRuntime:E = 0` lines, `Janky frames < 5%` during scrolling.

---

### Section J — Commercial Sandbox (Only After External Play / AdMob / Cloudflare Provisioning)

| Test ID | Scenario | Steps (On `monetized` Build Only — No Real Money Needed) | Expected Result | Pass/Fail |
|---|---|---|---|---|
| `MAN-J01` | Adult `18+` vs Child/Unknown Isolation | Keep `Age = Unknown` / enable Kids Mode -> open `Settings`; next set `Adult (18+)` | `Unknown`/Kids hides ads/subscribe UI & zeroes `BillingClient`/UMP; `Adult (18+)` initializes billing & UMP cleanly | `PENDING` |
| `MAN-J02` | Play License-Tester Monthly Subscription & Pending Flow | Configure Play Console License Tester + Worker -> test Purchase, Slow Card (**Pending**), Cancel in Grace, Restore on fresh install | Verifies active state, `"Payment pending"` banner, grace notice, & cross-reinstall restore (`30d` rebind cap enforced) | `PENDING` |
| `MAN-J03` | UMP Consent, Rewarded Test Ad (`+60m`) & Crash Spend Recovery | Request EU/non-EU UMP form -> watch test ad -> start 30m premium session -> toggle Airplane mode mid-request -> restore network | SSV grants `+60m`; interrupted `/spend` auto-recovers preserving `stopwatchMode` + `intention` or refunds cleanly via `/refund` | `PENDING` |

---

### Section K — Regain Side-by-Side Comparison Benchmark (Owner Verification)

> Compare **MindWillow** (`com.stillfocus.app`) directly against **Regain** on the same Infinix NOTE 50X 5G under identical conditions.

| Benchmark ID | Comparison Area | Steps on Both Apps | MindWillow Expected Advantage / Parity | MindWillow Result | Regain Result | Pass / Notes |
|---|---|---|---|---|---|---|
| `MAN-K01` | **App & Shorts/Reels Blocking Speed** | Block Instagram + YouTube Shorts -> launch 10x each from Recents & Launcher | Immediate opaque overlay with zero touch-through or flash | `PENDING` | `PENDING` | `PENDING` |
| `MAN-K02` | **YouTube Study Allowlist** | Allow only `@khanacademy` -> play lesson, then tap Home/Shorts/Comments | Plays approved channel cleanly while blocking Home, Shorts & Comments | `PENDING` | `PENDING` | `PENDING` |
| `MAN-K03` | **Modes, Garden & Soundscapes** | Compare focus modes (`24` local), living plant growth (`10` species), and built-in offline audio (`8` soundscapes) | Full offline focus + botanical growth + audio without account login | `PENDING` | `PENDING` | `PENDING` |
| `MAN-K04` | **Kids Mode & Offline Privacy** | Check caregiver PIN, offline kids activities, zero telemetry/ads in `adfree`, and local JSON backup | 100% offline-capable free core, zero ad SDK in `adfree`, Keystore PIN + offline recovery | `PENDING` | `PENDING` | `PENDING` |
