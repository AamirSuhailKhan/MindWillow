# Alignment, Spacing, Typography & Responsive Layout Audit

**Device Baseline:** `720×1600` (`411.4×914.3 dp` @ `1.75x`, cutout height `74px` top, bottom gesture bar ~`27px`)
**Font Scales Verified:** `1.0x`, `1.3x`, `1.5x`, `2.0x` | **Orientations Verified:** Portrait (`720×1600`), Landscape (`1600×720`)

---

## 1. Visual Hierarchy, Grid & Rhythm Observations

| Area | Baseline Rule | Observed Reality in Screenshots / XML | Defect ID |
|---|---|---|---|
| **Horizontal Outer Margins** | `20.dp` (`35px`) across all 5 tabs | Consistent `[35, ...]..[685, ...]` margins across Modes, Focus, Shield, Plan, Insights, More | Pass |
| **Card Corner Radii & Borders** | `24.dp` (`BotanicalCard`), `22.dp` (`SanctuaryDividerListCard`), `1.dp` hairline `#DDE0D5` | Cohesive across Light & Dark themes; ruined only by `#ECE6F0` M3 `AlertDialog` (`Theme.kt`) | `FU-008` |
| **Modes Favourite 3-Card Alignment** | Equal vertical baseline for icon + title + subtitle | `Study Mode` (`50m`) & `YouTube Stu...` (`45m`) sit higher than `Kids Mode` (`subtitle=null`), causing uneven title baselines (`01_modes_home.png`) | `FU-027` |
| **Focus Tab Above-the-Fold Rhythm** | Ring + Core settings + Primary CTA visible at `1.0x` | `Start focusing` is pushed completely off the `1600px` bottom edge whenever `"Enable blocking"` honey card is present (`03`, `12b`, `13b`) | `FU-006` |
| **Shield Subtab Strip** | 4 clean pills within `650px` usable width | `"Kids / Parent"` (`[584,796][685,823]`) clips to `"Kids / Pai"` at `1.0x` (`05`, `19`) and scrolls out completely at `1.3x` (`15c`) | `FU-030` |
| **Focus Settings Label Width** | 1-line label or proper subtitle | `"Strict commitment (10s exit delay)"` exceeds row width alongside Switch -> clips `"de..."` (`03f`) | `FU-029` |
| **Custom Mode Color Swatches** | Centered palette within dialog width | `LazyRow` clips 8th swatch (`ModesScreen.kt:803,1157`) at right dialog padding edge (`02c_custom_mode_dialog.png`) | `FU-038` |
| **Insights Top Chrome Height** | Single clean header (`Stats` OR dropdown + gear) | `MainActivity` `Stats | More` chips + `StatsScreen` title + ⚙️ gear consume extra vertical ~60dp (`08_insights_overview.png`) | `FU-032` |

---

## 2. Font Scale `1.3x`, `1.5x`, `2.0x` Layout Stress Results

| Scale | Modes (`15a/d/f`) | Focus (`15b/g`) | Shield (`15c`) | Plan (`15e`) | Insights (`15h`) |
|---|---|---|---|---|---|
| **`1.3x`** | `YouTube Stu...` truncates further; 3-col cards tight | Chips stay legible; CTA far below fold | `"Kids / Parent"` chip pushed entirely past right edge | Readable; `Subjects & schedules` wraps slightly | Readable; `"Goals & Focus Garden"` clips slightly |
| **`1.5x`** | Tiles compress to `"Study..."`, `"Kids..."`, `"YouT..."` | Ring numbers remain clear; switches wrap cleanly | App list rows expand cleanly | Day strip stays usable; timeline tight | `"Settings & FocusUp..."` clips |
| **`2.0x`** (`15f/g/h`) | **FAIL:** Nav labels split mid-word (`"Mode\ns"`, `"Insigh\nts"`); fav tiles unreadable (`"YouT..."`) | **FAIL:** Ring tight around `25:00`; scrolling works; bottom nav splits words | App tiles expand tall; nav bar splits | Scrollable; small `28dp` check dot hard to target cleanly | **FAIL:** Weekly chart X-labels collide/clip (`"Mo"`, `"We"`, `"Th"`, `"Su"`); `"Goals & Focus Gard..."` truncates |

**Fix Priority:** High (`FU-021`). Require `fontScale` responsive wrapping on Favourite Cards (`1-column` or `FlowRow` at `>=1.3x`), `maxLines = 1` + concise nav labels, 1-letter chart day initials at `>=1.4x`, and wrapping Shield chips (`FlowRow`).

---

## 3. Landscape Orientation (`1600×720`) Audit (`16a..16e`)

| Screen | Screenshot | Observed Behavior | Verdict |
|---|---|---|---|
| **Modes** | `16a_land_modes.png` | Shows greeting & partial progress card; wasted right margin; bottom bar eats height | Needs `NavigationRail` + 2-pane (`FU-022`) |
| **Focus** | `16b_land_focus.png` | Two-pane `wide = maxWidth >= 600.dp` triggers for ring+controls ONLY AFTER scrolling past `Enable blocking`, yet `Focus | Stopwatch | Pomodoro` bar gets clipped right above the bottom `NavigationBar` | Needs `NavigationRail` & compact header (`FU-022`) |
| **Shield** | `16c_land_shield.png` | Status banner fills whole height; rules invisible without scroll | Needs `NavigationRail` & split pane |
| **Plan** | `16d_land_plan.png` | Wide 7-day strip looks spacious, yet Today card sits below fold | Needs 2-column Timeline + Add/Chapters |
| **Insights** | `16e_land_insights.png` | Extra top `Stats | More` bar + bottom `NavigationBar` leaves <30% screen for Hero tiles | Needs `NavigationRail` + remove extra chips (`FU-032`) |

---

## 4. Software IME & Viewport Collision Audit (`11b`, `ui_sw_mid.xml`)

- **`11b_kbd_plan_add_task.png` (`Add task` Dialog):** `AlertDialog` handles keyboard moderately, though Subject dropdown & Priorities tighten vertically; `CreateCustomModeDialog` (`1145` `.imePadding()`) scrolls nicely.
- **`ui_sw_mid.xml` (`Shield -> Shorts & Web`):** **CRITICAL VIEWPORT CRUSH (`FU-015`).** When `Blocked domains` `OutlinedTextField` opens the IME, `MainActivity`'s persistent `bottomBar` rises to `y = 1110..1250`, pinning `Save domains` inside a clipped `[67,1051][653,1110]` strip (`59px` tall vs `95px` normal) right on top of the nav divider and hiding `"Digital Shield"` into `[35,0][314,5]` (`5px` tall!). Tapping `Save domains` in this crushed state failed `onClick` (`task-2637`, `task-2647`). Hiding `NavigationBar` when `WindowInsets.isImeVisible` fixes this cleanly.
