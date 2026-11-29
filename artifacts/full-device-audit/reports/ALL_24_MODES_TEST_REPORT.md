# All Modes Test Report (24 Active + 1 Future Preview) — FocusUp V2.1 (`777a9a6`)

**Source Evaluated:** `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt:293-607` (`ModeCatalog.defaultModes()`), `ModeEngine.kt:195, 515-525, 888-908`, `Rules.kt`, `Store.kt:754-758`, `ModesScreen.kt:414-480, 962`.
**Device Environment:** Infinix NOTE 50X 5G (Android 16), installed third-party packages enumerated via `pm list packages -3`.

---

## 1. Mode Count & Catalog Discrepancy (`FU-028`)

`ModeCatalog.defaultModes()` defines **25 rows**, of which **24 are enabled operational modes** and **1 is disabled with `futureScoped = true`** (`group_study`). Because `ModesScreen.kt:450, 480` renders `snap.modes.size`, the UI displays **`All 25 Modes`** / **`All (25)`**, directly contradicting Stitch Direction A and `website/index.html:46` (`All 24 Modes`).

---

## 2. Mode-by-Mode Audit Matrix

> **Method Note:** Rules, mode IDs, durations, categories, flags, and app allow/blocklists below are directly observed from `ModeEngine.kt:293-607`. Live hardware sessions were executed for `study`, `youtube_study`, `pomodoro` (tab/config), and `custom` creation; enforcement paths sharing `FocusAccessibility` inherit **`FU-001`** (overlay flicker) until fixed, and Strict modes are exposed to **`FU-002`** (Modes home bypass).

| # | Mode ID | Category & Duration | Rules / Behaviour Configured | Live / Code Status | Defect(s) Found |
|---|---|---|---|---|---|
| 1 | `study` *(Fav)* | `STUDY` · `50m` | Blocks `social + gaming`, `shorts + reels` | **Live Tested (UI + Enforcement)**: Timer runs (`18k`); app block triggers `FU-001` flicker (`blocking_flicker_logcat.txt`); also hijacked as hardcoded label for Focus/Stopwatch (`FU-017`) | `FU-001`, `FU-002`, `FU-017`, `FU-041` |
| 2 | `kids` *(Fav)* | `FAMILY` · `60m` | `allowlistMode=true` (`com.google.android.apps.youtube.kids`), `strict=true`, `pinExit=true`, no mindful pause, `shorts+reels+unsafe` | **Code-Audited** (post-PIN live test skipped per personal PIN boundary `FU-UNV-01`); tile UI has no subtitle (`01_modes_home.png`) | `FU-001`, `FU-002`, `FU-027`, `FU-UNV-01` |
| 3 | `youtube_study` *(Fav)* | `STUDY` · `45m` | `ytStudy=true`, `shorts=true`, YouTube `90m` daily limit | **Live Tested**: YouTube Shorts URL triggered block + hit `FU-001` flicker (`yt_study_shorts_logcat.txt`); title truncates `"YouTube Stu..."` (`01`); empty YT allowlist allows all regular videos (`FU-014`); IG Reels missed (`FU-013`) | `FU-001`, `FU-013`, `FU-014`, `FU-027` |
| 4 | `deep_focus` *(Fav)* | `STUDY` · `90m` | Blocks `social + video + gaming`, `shorts + reels`, `strict=true`, `dnd=true` | **Code-Audited + Strict Gate UI Verified**: Strict 10s exit works inside Focus tab (`18g`), **bypassed in 0s** if user starts another mode from `ModesScreen` (`FU-002`) | `FU-001`, `FU-002` |
| 5 | `pomodoro` *(Fav)* | `STUDY` · `25m` | Blocks `social`, `shorts + reels` | **Partial Live + Code-Audited**: Pomodoro tab UI renders (`03c`); 5m auto-break relies on foreground `MainActivity` `LaunchedEffect` and fails when backgrounded (`FU-023`) | `FU-001`, `FU-002`, `FU-023` |
| 6 | `exam` | `STUDY` · `120m` | Blocks `social + video + gaming`, `shorts + reels + unsafe`, `strict=true`, `dnd=true` | **Code-Audited**: Subject to Strict bypass (`FU-002`), overlay flicker (`FU-001`), and `1.5x`/`2.0x` missing DND guidance if DND denied | `FU-001`, `FU-002` |
| 7 | `sleep` | `WELLBEING` · `480m` | Blocks `social + video + gaming`, `shorts + reels`, `dnd=true`, `22:30–06:30` daily *(disabled by default)* | **Code-Audited**: Duration `480m` exceeds `180m` backend limit if advanced credit check applies (`FU-018`); schedule row on Shield is dead (`FU-031`) | `FU-001`, `FU-018`, `FU-031` |
| 8 | `work` | `PRODUCTIVITY` · `60m` | Blocks `social + gaming`, `shorts + reels`, `09:00–17:00 M–F` *(disabled by default)* | **Code-Audited**: Shares blocking engine (`FU-001`) | `FU-001`, `FU-031` |
| 9 | `social_detox` | `DETOX` · `120m` | Blocks `social`, Instagram `5` opens cap, `reels` | **Code-Audited + IG Live Gap**: Play Store IG Reels missed by heuristic IDs (`FU-013`) when activated selectively | `FU-001`, `FU-013` |
| 10 | `reels_free` | `DETOX` · `60m` | `reels=true` | **Failing on Target Hardware**: IG Reels URL (`UrlHandlerActivity -> InstagramMainActivity`) did not trigger block (`FU-013`) | `FU-001`, `FU-013` |
| 11 | `shorts_free` | `DETOX` · `60m` | `shorts=true` | **Live Trigger + Flicker**: YouTube Shorts detected cleanly in `yt_study_shorts_logcat.txt`, then hit `FU-001` | `FU-001` |
| 12 | `browser_study` | `STUDY` · `60m` | `browserAllowlistMode=true` (`DEFAULT_STUDY_SAFE_DOMAINS`), `unsafe=true` | **Code-Audited Bug (`FU-016`)**: Fails open (`allowlistMode=false`) whenever `detectedBrowserHost == null` (New Tab, hidden omnibox on scroll, >180 nodes) | `FU-001`, `FU-016` |
| 13 | `custom` | `CUSTOM` · `30m` | Empty template (`Customize` / `+ New`) | **Live Tested (`02c`, `18a`)**: Created/opened cleanly; 8th color swatch clipped (`FU-038`), lilac dialog (`FU-008`), domain field unnormalized (`FU-026`) | `FU-008`, `FU-026`, `FU-038` |
| 14 | `safe_browsing` | `SAFETY` · `120m` | `unsafe=true` | **Live Tested (Chrome & Brave base engine)**: Domain/host detection works (`chrome_domain_block_logcat.txt`), blocked view hits `FU-001` strobe loop; MITM copy jargon (`FU-039`) | `FU-001`, `FU-039` |
| 15 | `gaming_detox` | `DETOX` · `120m` | `gaming` `30m` daily limit (`DEFAULT_GAMING_PACKAGES`) | **Device Inventory Gap (`FU-041`)**: Lists `com.dts.freefireth`, **missing installed games** (`com.dts.freefiremax`, `com.ludo.king`, `com.JindoBlu.FourPlayers`, `com.wildspike.wormszone`) | `FU-001`, `FU-041` |
| 16 | `morning_routine` | `WELLBEING` · `45m` | Blocks `social + video`, `06:30–07:30` daily *(disabled by default)* | **Code-Audited** | `FU-001`, `FU-031` |
| 17 | `family_time` | `FAMILY` · `60m` | Blocks `social + gaming + video`, `dnd=true` | **Code-Audited** | `FU-001` |
| 18 | `reading` | `STUDY` · `45m` | `allowlistMode=true` (`com.amazon.kindle`, `com.google.android.apps.books`, `com.adobe.reader`), `dnd=true` | **FAILS ON HARDWARE (`FU-025`)**: **0 of 3** allowlisted reading apps exist on Infinix NOTE 50X 5G; activating locks out third-party apps immediately without prompting user | `FU-001`, `FU-025` |
| 19 | `digital_minimalist` | `DETOX` · `180m` | Blocks `gaming + video`, `shorts + reels`, 5s `mindfulPause` on `DEFAULT_SOCIAL_PACKAGES` | **Code-Audited**: `5s` Mindful Pause aborted by `FU-001` 1.2s self-destruct loop | `FU-001` |
| 20 | `weekend` | `WELLBEING` · `120m` | Blocks `Slack + Teams`, `Sat/Sun 09:00–18:00` *(disabled by default)* | **Device Inventory Note (`FU-041`)**: Useful template but narrow default package list; schedules unlinked on Shield (`FU-031`) | `FU-001`, `FU-031`, `FU-041` |
| 21 | `meeting` | `PRODUCTIVITY` · `30m` | Blocks `social + gaming`, `dnd=true` | **Code-Audited** | `FU-001` |
| 22 | `meditation` | `WELLBEING` · `15m` | Blocks `social + video + gaming`, `dnd=true` | **Code-Audited**: Shortest calm mode; Ambient Sound stops on backgrounding (`FU-009`) | `FU-001`, `FU-009` |
| 23 | `mindful` | `WELLBEING` · `60m` | 5s `mindfulPause` on `DEFAULT_SOCIAL_PACKAGES + YouTube` | **Broken Live via `FU-001`**: 5s countdown overlay destroys itself every ~1.2s before completing | `FU-001` |
| 24 | `screen_reduction` | `DETOX` · `120m` | `30m` daily limit on `social + video`, `8` opens/day on `social` | **Code-Audited**: Uses `UsageTracker` (`12h` lookback fixes midnight opens); blocking UI affected by `FU-001` | `FU-001` |
| 25 | `group_study` *(Future)* | `STUDY` · `50m` | `futureScoped=true, enabled=false` | **UI Leak (`FU-028`)**: Disabled correctly, yet increments `"All 25 Modes"` / `"All (25)"` counters | `FU-028` |

---

## 3. Critical Cross-Mode Findings

1. **Modes Home Does Not Honor Strict Commitment (`FU-002` — P0):** Activating any mode in `ModesScreen.kt:436` invokes `Store.kt:754-758`, ending an active `strictMode = true` session in 0 seconds instead of requiring the 10s countdown (`18g_strict_end_dialog.png`).
2. **Allowlist Modes Need Pre-Activation Package Checks (`FU-025` — P1):** `hasInvalidEmptyAllowlist()` (`ModeEngine.kt:195`) only tests `apps.isEmpty()`, ignoring whether none of `apps` exist on the user's phone (`Reading Mode` = 0/3 installed on this Infinix device).
3. **Overlay Self-Destruct Breaks Enforcement Across All 24 Active Modes (`FU-001` — P0):** Every mode's app block, Mindful Pause, daily limit, open cap, Shorts block, and browser block currently shares `FocusAccessibility.attachOverlay()` and fails identically once overlaid.
