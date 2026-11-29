# UI/UX Screen-by-Screen & Visual Design Audit

**Benchmark:** FocusUp Signature Direction A — **Organic Sanctuary** (vs Regain/Rewise anti-cloning mandate & user-approved Stitch Direction A banner)
**Physical Viewport:** Infinix NOTE 50X 5G (`720×1600` = ~`411×914 dp` @ `1.75x`)

---

## 1. Visual Identity & Design System Assessment (`Theme.kt`, `FocusComponents.kt`, `FocusIllustrations.kt`)

### What Succeeds
- **Original Botanical Aesthetic:** Zero visual cloning of Regain/Rewise dark-neon gamification. Warm parchment (`WarmCream` / `PureIvory`), Evergreen (`#204A39`), soft Matcha (`#E4EFE0`), Honey (`#F6E8CE`), Powder Sky (`#D2E5EB`), and Night Canopy (`#102019`) dark mode render tastefully across `01_modes_home.png` and `12_dark_modes.png`.
- **Distinctive Custom Canvas Marks:** `FocusUpLogoMark` (twin ascending botanical arches + rising zenith node), `SanctuaryHeroDeskArt` (cup, stacked books, potted sprout), and `FocusRing` aura feel handcrafted and serene.

### What Fails Visual Craft
1. **Material 3 Cool Lilac Dialog Regression (`FU-008`):** `Theme.kt:105-157` leaves M3 `surfaceContainerLow..Highest` unset. Consequently every `AlertDialog` (`02c`, `03d`, `03e`, `07b`, `18a`, `18b`, `18g`) breaks the warm organic aesthetic with cold purple-grey `#ECE6F0` cards.
2. **M3 2025.10 Expressive Slider Track Collision (`FU-037`):** Default Compose M3 `Slider` displays a tall vertical stop bar & heavy capsule track (`03f`, `02c`) instead of a refined sleek slider matching Stitch minimalism.
3. **Inconsistent Empty/Disabled States:** Disabled `Add chapter` outlined button (`07`, `12d`) has faint text contrast; Stage 1 Seed Garden (`09`) looks 85% blank.

---

## 2. Screen-by-Screen Detailed Critique

### Screen A — `Modes` Home & Library (`01`, `02`, `02b`, `02c`, `12`, `13`, `15a/d/f`, `16a`, `18k`)
- **Strengths:** Calm `"Good evening!"` greeting + `Today's focus 8m / 2h` progress bar + single primary `"Start focusing"` pill cleanly anchored above fold (`01_modes_home.png`).
- **Gaps vs Stitch Direction A:**
  - **Tile Truncation & Misalignment (`FU-027`):** `YouTube Stu...` cuts mid-word while `Kids Mode` lacks a subtitle (`ModesScreen.kt:423`), dropping `"Kids Mode"` baseline below `"Study Mode"` / `"YouTube Stu..."`.
  - **Mismatched Mode Count (`FU-028`):** Displays `"All 25 Modes"` while Stitch/docs specify `24` (counts disabled `Group Study Mode (Future)`).
  - **Custom Mode Dialog (`02c`):** Lilac background (`FU-008`), 8th accent color swatch clipped on right (`FU-038`), `30.dp` hit targets, oversized slider bar.

### Screen B — `Focus Session` (`03`, `03b..03f`, `04`, `12b`, `13b`, `15b/g`, `16b`, `18d..18j3`)
- **Strengths:** Clean segmented selector (`Focus | Stopwatch | Pomodoro`), crisp circular clock with 60 perimeter ticks, tabular numerals (`tnum`), soft breathing halo, and honest Strict 10-second confirmation dialog (`18g..18h`).
- **Gaps vs Stitch Direction A:**
  - **CTA Below the Fold (`FU-006`):** On `03_focus_idle.png` & `12b_dark_focus.png`, the honey `"Enable blocking..."` card pushes `Subject / Sound / Strict` and the primary `▶ Start focusing` CTA completely off the bottom edge!
  - **Misleading Mode Label (`FU-017`):** Both Focus countdown (`18d`) and Stopwatch (`18j2`) render `"Study Mode"` inside the circle.
  - **Clipped Row Title (`FU-029`):** `"Strict commitment (10s exit de..."` truncates in `03f_focus_more_options.png`.
  - **Uneven 4+2 Chips (`FU-048`):** `15, 25, 50, 90 / 180, 360 min` wraps awkwardly; Stopwatch hides sound/subject options oddly vs Focus (`MainActivity.kt` / `FocusScreen.kt`).

### Screen C — `Digital Shield` (`05`, `06`, `06b..06d`, `12c`, `13c`, `15c`, `16c`, `19`)
- **Strengths:** Calm Matcha (`Protection is active`) vs Honey (`Protection is turned off`) status cards, clear app icons, clean usage stats (`1m today · 2 opens`), expandable per-app limit controls.
- **Gaps vs Stitch Direction A:**
  - **Broken Active Switch (`FU-007`):** Toggling `Switch(checked = true)` on `19_shield_bound.png` opens `"Accessibility disclosure (I agree · open settings)"`.
  - **Subtab Clip (`FU-030`):** `"Kids / Pai"` cuts off on the right edge at `1.0x` (`05`, `19`) and vanishes at `1.3x` (`15c`).
  - **Dead `Schedules` Row (`FU-031`):** Missing `>` chevron and `onClick`.
  - **Technical Copy & IME Bug (`FU-039`, `FU-015`):** `"HTTPS MITM interception"` / `"accessibility view IDs"` in `06b2`; IME keyboard crushes `Save domains`.

### Screen D — `My Plan` (`07..07e`, `11b`, `12d`, `13d`, `14c`, `15e`, `16d`, `17a..17g`)
- **Strengths:** Clean 7-day strip with schedule/exam dot indicators, Honey Exam Countdown badge, smooth M3 DatePicker & TimePicker CRUD.
- **Gaps vs Stitch Direction A:**
  - **Directional Contradiction (`FU-033`):** `"Add your first study goal above"` when `+ Add task` is directly below (`07_plan_today.png`).
  - **Inline Technical Cards (`FU-033`):** `Subject Chapters` + `"Deterministic Daily Timetable"` overwhelm Today's minimalist journal compared to Direction A Stitch's calm timeline, plus `"1 blocks"` Snackbar (`17d`).
  - **Tiny Hit Target (`FU-038`):** Timeline check dot is `28.dp`.

### Screen E — `My Insights` & `More` (`08`, `09`, `10`, `10b`, `12e/g`, `13e/f`, `14d`, `15h`, `16e`)
- **Strengths:** Balanced Matcha (`Focus time`) + Honey (`Screen time`) tiles, clean weekly bars, 28-day heatmap, real SQLite data, solid `More` switches + SAF Backup/Restore.
- **Gaps vs Stitch Direction A:**
  - **Redundant Navigation (`FU-032`):** Top `Stats | More` chips + ⚙️ gear + bottom `Settings & FocusUp Plus >` all exist at once.
  - **Dead Rows (`FU-031`):** `Goals & Focus Garden` and `Session history` omit chevrons & tap handlers.
  - **Blank Garden Stage 1 (`FU-034`) & Hindi Leaks (`FU-035`):** `09` shows only a brown dot; `13e` shows `"2 sessions"`, `"8m"`, `"35h 16m"`.
  - **Duplicate Parent Area & Missing Info (`FU-043`):** `More` shows `Parent Configuration Area` twice (`10`, `10b`) with zero Version/Help/Onboarding Replay row.
