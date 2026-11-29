# Button and Interaction Matrix — FocusUp V2.1 (`777a9a6`)

This matrix documents every tested, dead, broken, small-target, and unverified interactive control across all primary screens, modals, overlays, and Android system entry points on the physical **Infinix NOTE 50X 5G** (`720×1600`, `280 dpi`, Android 16).

---

## 1. Global Navigation & Top Bar Controls

| Surface | Control | Verified Behavior | Status | Linked Issue(s) |
|---|---|---|---|---|
| Bottom Bar | `Modes` tab (`open_tab=0`) | Navigates cleanly to Modes Home; wraps `"Mode\ns"` at `font_scale=2.0` (`15f_font200_modes.png`) | **Partial** | `FU-021`, `FU-022` |
| Bottom Bar | `Focus` tab (`open_tab=1`) | Navigates cleanly to Focus session tab; persists below keyboard & in Landscape (`16b_land_focus.png`) | **Partial** | `FU-015`, `FU-022` |
| Bottom Bar | `Shield` tab | Navigates cleanly to Digital Shield (`05_shield_apps_top.png`) | **Pass** (layout flaws in Landscape/IME) | `FU-015`, `FU-022` |
| Bottom Bar | `Plan` tab | Navigates cleanly to My Plan (`07_plan_today.png`) | **Pass** | `FU-015`, `FU-022` |
| Bottom Bar | `Insights` tab | Navigates cleanly; wraps `"Insigh\nts"` at `font_scale=2.0` (`15h_font200_insights.png`) | **Partial** | `FU-021`, `FU-022` |
| Modes Top Bar | ⚙️ `Settings` icon | Opens `More` / Settings (`10_more_settings_top.png`) | **Pass** | `FU-032` |
| Insights Header | `Stats` / `More` FilterChips + `⚙️` | Redundant 4-way navigation (`Stats\|More` chips + `⚙️` + `Settings & FocusUp Plus >` row) (`08_insights_overview.png`) | **Cluttered** | `FU-032` |

---

## 2. `Modes` Home & `All 25 Modes` Library (`ModesScreen`)

| Control / Location | Observed Result & Hit Size | Status | Linked Issue(s) |
|---|---|---|---|
| `Start focusing` hero CTA (`Study`) | Starts `study` mode (`50m`) immediately; **bypasses Strict Commitment 10s exit gate** if strict session is active (`ModesScreen.kt:436` -> `Store.kt:754-758`) | **BROKEN (P0)** | `FU-002` |
| Favourite Mode Tile (`Study Mode`) | Activates `study`; bypasses active strict countdown (`01_modes_home.png`, `18k_study_mode_active_modes.png`) | **BROKEN (P0)** | `FU-002` |
| Favourite Mode Tile (`YouTube Study Mode`) | Truncates title to `"YouTube Stu..."` in 3-col portrait row (`01_modes_home.png`) and at `2.0x` (`15f`) | **UI Defect** | `FU-027`, `FU-021` |
| Favourite Mode Tile (`Kids Mode`) | Passes `subtitle = null` (`ModesScreen.kt:423`), misaligning text baseline vs adjacent tiles (`01_modes_home.png`) | **UI Defect** | `FU-027` |
| `All 25 Modes` card | Opens Modes Library (`02_modes_library.png`); counts `group_study` (`futureScoped=true`) so label says `25` instead of Stitch `"24"` | **Copy Mismatch** | `FU-028` |
| Library Search + Category Chips | Filters modes across categories (`02_modes_library.png`, `02b_modes_library_scroll.png`) | **Pass** | — |
| Library Mode `Start` (`Reading Mode`) | Activates `allowlistMode=true` (`kindle, books, adobe`) with `0` of `3` installed -> locks non-safe third-party apps (`ModeEngine.kt:515-525`) | **Broken Guard** | `FU-025` |
| Library Mode `Customize` button | Opens customization dialog cleanly (`18a_customize_mode_dialog.png`); dialog uses cool M3 lilac `#ECE6F0` surface (`FU-008`) | **Visual Flaw** | `FU-008` |
| Edit/Create Mode Domain field | Saves `domainsText.split(',')` raw without `normalizeDomainRule()` (`ModesScreen.kt:962`) | **Bug** | `FU-026` |
| Color Swatch Row (`ModesScreen.kt:809, 1163`) | 8th swatch half-clipped (`02c_custom_mode_dialog.png`); targets `30.dp` / `34.dp` (`< 48.dp`) | **Alignment + A11y** | `FU-038` |
| Icon Picker Chips (`ModesScreen.kt:830`) | `40.dp` touch target (`< 48.dp`) | **A11y Target** | `FU-038` |
| `Active mode` Quick Stop button (`18k`) | Visible banner action; still lacks unified Strict check when switching via Modes CTA | **Partial** | `FU-002` |

---

## 3. `Focus Session` Tab (`FocusScreen`)

| Control | Observed Result | Status | Linked Issue(s) |
|---|---|---|---|
| `Focus \| Stopwatch \| Pomodoro` Selector | Switches timer views cleanly (`03`, `03b`, `03c`); clipped vertically in `1600×720` Landscape (`16b_land_focus.png`) | **Partial** | `FU-022` |
| `Enable blocking` Honey Card Action | Navigates to Shield/Accessibility onboarding (`03_focus_idle.png`); pushes `Start focusing` completely below the fold on `720×1600` (`03`, `12b`, `13b`) | **Layout Blocker** | `FU-006` |
| Duration Preset Chips (`15..360 min`) | Wraps awkwardly 4 + 2 (`03`); `360 min` (`720f` slider) exceeds backend `180 min` D1 limit (`backend/src/index.mjs:246`) | **Mismatch + Polish** | `FU-018`, `FU-048` |
| `More session options` Slider (`FocusScreen.kt:656`) | Works; renders oversized tall vertical M3 Expressive bar thumb (`03f_focus_more_options.png`) | **Visual Clash** | `FU-037` |
| `Subject` Picker Row & Dialog | Opens Subject modal (`03d_focus_subject_picker.png`), updates subject; M3 lilac background (`FU-008`) | **Visual Flaw** | `FU-008` |
| `Ambient sound` Picker Row & Dialog | Opens Sound modal (`03e_focus_sound_picker.png`); audio halts immediately on `MainActivity.onStop()` (`MainActivity.kt:128-131`) | **Functional Gap** | `FU-008`, `FU-009` |
| `Strict commitment` Row & Toggle | Title truncates `"Strict commitment (10s exit de..."` (`03f_focus_more_options.png`, `FocusComponents.kt:174`); live 10s dialog works when tapping Stop (`18g_strict_end_dialog.png`) | **UI Clip + Bypassed Elsewhere** | `FU-002`, `FU-029` |
| `Start focusing` Primary CTA (`Focus`) | Below fold when Shield disabled (`FU-006`); starts timer with hardcoded `"study"` mode (`18d_focus_running.png`, `Store.kt:617`) | **Layout + Label Bug** | `FU-006`, `FU-017` |
| `Start stopwatch` CTA | Below fold when Shield disabled; runs (`18j2_stopwatch_running.png`), mislabels subtitle `"Study Mode"` (`Store.kt:617`, `MainActivity.kt:452`) | **Label + Scope Bug** | `FU-006`, `FU-017` |
| `Pause` / `Resume` Button | Pauses/resumes cleanly (`18f_focus_paused.png`) | **Pass** | — |
| `End session` / Strict Exit Dialog | Live 10s countdown + `"Hold on — Strict Commitment Active"` works (`18g_strict_end_dialog.png`), cool lilac dialog (`FU-008`) | **Pass (Logic)** | `FU-008` |

---

## 4. `Digital Shield` Tab (`BlockScreen` & `KidsAndParentScreen`)

| Control | Observed Result | Status | Linked Issue(s) |
|---|---|---|---|
| `Protection is active` Switch (`BlockScreen.kt:204-207`) | **BUG:** Tapping when `checked = true` pops up `"Accessibility disclosure / I agree · open settings"` instead of Turn-off/Manage dialog (`19_shield_bound.png`, `ui_kids_parent_now.xml`) | **Broken UX (P1)** | `FU-007` |
| `Blocked apps` Row (`>` chevron) | Opens/expands 104-app list (`06_shield_app_list.png`); linear alphabetical list (`FU-048`) | **Pass** | `FU-048` |
| `Daily screen time limit` / `App opening limits` Rows | Interactive; saves rules to SQLite; verified `com.JindoBlu.FourPlayers` usage tracking | **Pass** | — |
| `Schedules` Row (`BlockScreen.kt:507-512`) | **DEAD ROW:** `onClick = null`, no chevron (`05_shield_apps_top.png`, `19_shield_bound.png`) — tap does nothing | **Dead Control** | `FU-031` |
| Shield Sub-Pills (`Apps`, `Shorts & Web`, `YT Study`, `Kids / Parent`) | Overflow horizontal width: `"Kids / Pai"` clipped at `1.0x` (`05`, `19`), pushed off-screen at `1.3x` (`15c`) | **Layout Clip** | `FU-030`, `FU-021` |
| `Block Reels & Shorts` Switch | Enables `shorts=true`; blocks YouTube Shorts (hit `FU-001` flicker), **missed Instagram Reels** (`UrlHandlerActivity -> InstagramMainActivity`) | **Partial Failure** | `FU-001`, `FU-013` |
| `Save domains` Button (`BlockScreen.kt:325-343`) | **IME CRUSH BUG:** Clipped to 59px (`[67,1051][653,1110]`) above NavigationBar when keyboard open (`ui_sw_mid.xml`); failed tap in `task-2647` until keyboard dismissed + scrolled | **Blocked While Typing** | `FU-015` |
| Domain Text Field Clear/Delete | Saves normalized domains once scrolled (`chrome_domain_block_logcat.txt`); jargon in copy (`FU-039`) | **Pass (after scroll)** | `FU-015`, `FU-039` |
| `Enter Parent PIN` Unlock (`KidsAndParentScreen`) | Present & verified protected in `ui_kids_parent_now.xml`; `ParentAreaContent` relocks immediately upon switching back to any other Shield subtab (`KidsAndParentScreen.kt:303`) | **State Loss Bug** | `FU-040`, `FU-UNV-01` |

---

## 5. `My Plan` Tab (`PlanScreen`)

| Control | Observed Result | Status | Linked Issue(s) |
|---|---|---|---|
| Weekly Date Strip (`Mon..Sun`) | Switches selected date (`07_plan_today.png`) | **Pass** | — |
| Calendar Icon Top-Right | Toggles DatePicker / date jump (`PlanScreen`) | **Pass** | — |
| Task Checkbox (`PlanScreen.kt:280`) | Works (`17a`..`17g`); interactive area `28.dp` (`< 48.dp`) | **A11y Target** | `FU-038` |
| `+ Add task` Button | Opens Task Modal (`07b_plan_add_task_dialog.png`), TimePicker (`17b`), inserts & shows in list; contradicts `"Add ... above"` copy (`FU-033`) | **Pass (Copy Fix)** | `FU-033`, `FU-008` |
| `Add exam` / Subject Buttons | Opens DatePicker (`17e`) and subject creation; Subject delete icon `20.dp` (`PlanScreen.kt:419`, `< 48.dp`) | **A11y Target** | `FU-038` |
| `Add chapter` OutlinedButton (`PlanScreen.kt:607`) | Works when non-empty; **disabled state contrast nearly invisible** (`07_plan_today.png`, `12d_dark_plan.png`) | **Contrast Flaw** | `FU-037` |
| `Generate study timetable` CTA | Generates local schedule cleanly (`17d_plan_timetable_generated.png`); prints `"1 blocks"` grammar bug & hardcoded English reasons | **Grammar + i18n** | `FU-033`, `FU-035`, `FU-036` |

---

## 6. `Insights` & `More` (`StatsScreen`, `MoreScreen`)

| Control | Observed Result | Status | Linked Issue(s) |
|---|---|---|---|
| `7 days` / `30 days` Selector | Switches analytics span cleanly (`08_insights_overview.png`) | **Pass** | — |
| Heatmap Day Cells (`StatsScreen.kt:424`) | Visualizes daily activity (`09_insights_garden_heatmap.png`); `26.dp` height (`< 48.dp` if interactive) | **A11y Target** | `FU-038` |
| `Goals & Focus Garden` Row (`StatsScreen.kt:326`) | **DEAD ROW:** `onClick = null`, no chevron (`08_insights_overview.png`) | **Dead Control** | `FU-031` |
| `Session history` Row (`StatsScreen.kt:332`) | **DEAD ROW:** `onClick = null`, no chevron (`08_insights_overview.png`) | **Dead Control** | `FU-031` |
| `Settings & FocusUp Plus >` Row | Navigates cleanly to `More` (`10_more_settings_top.png`) | **Pass** | `FU-032` |
| `Share weekly summary` Button | Triggers Android Share sheet intent cleanly | **Pass** | — |
| `Parent Configuration Area` (Top Hero & List Row) | Duplicate entry point on same scrollable screen (`MoreScreen.kt:228, 421`) | **Duplicate UI** | `FU-043` |
| `Dark theme` / `Language` Switchers | Tested live across Light/Dark & English/Hindi (`12..14`) | **Pass** | — |
| `Floating timer` Toggle | Saves `floating_timer` preference (`settings.xml`); live drag not verified (`FU-UNV-01`) | **Unverified Live** | `FU-UNV-01` |
| `Restore Adult Access` (`MoreScreen.kt:611-615`) | Async `vault.replaceToken()` race before immediate `onRestartActivity()` (`Monetization.kt:604-606`) | **Race Condition** | `FU-026` |
| `Delete all data` (`MoreScreen.kt:640-647`) | Blocks `store.clear()` offline whenever `API_URL` is configured & `deleteRemote()` fails | **Offline Blocker** | `FU-011` |

---

## 7. System Surfaces & Blocking Overlay (`BlockingOverlay`, `FocusQuickTileService`, `FocusWidgetProvider`)

| Control | Observed Result | Status | Linked Issue(s) |
|---|---|---|---|
| Overlay `Return home` / `Emergency` | Overlay attaches & destroys every ~1.2s (`FU-001`), preventing clean reliable interaction | **Broken Live (P0)** | `FU-001` |
| Floating Timer Pill Touch (`BlockingOverlay.kt:324`) | `setOnTouchListener` omits `v.performClick()` (`ClickableViewAccessibility`); live drag not verified | **Lint + Unverified** | `FU-044`, `FU-UNV-01` |
| Quick Settings Tile (`FocusQuickTileService.kt:30-50`) | Registered in `dumpsys`; `syncTileState()` races asynchronously before `startModeAsync`/`finishActiveModeAsync` completes; live shade tap unverified | **Race + Unverified** | `FU-012`, `FU-UNV-01` |
| Launcher Widget (`FocusWidgetProvider.kt:62-64`) | Registered (`appWidgetId=379`); omits `putExtra("open_tab", 1)` & lacks live `Chronometer`; live click unverified | **Bug + Unverified** | `FU-042`, `FU-UNV-01` |
