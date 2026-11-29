# Localization & Copy Quality Audit (English & Hindi) — FocusUp V2.1 (`777a9a6`)

**Resources Inspected:** `app/src/main/res/values/strings.xml`, `app/src/main/res/values-hi/strings.xml`, `app/build/reports/lint-results-debug.xml`.
**Live Hardware Screenshots:** English Light/Dark (`01..12g`), Hindi Light (`13..13f_hi_light*`), Hindi Dark (`14..14d_hi_dark*`), Shield & Plan (`06b2`, `07`, `17d`, `19`).

---

## 1. Resource Coverage Verification (`EN` vs `HI`)

- **String Keys:** **`537` English strings** vs **`537` Hindi strings** (`0` missing keys in `values-hi/strings.xml`).
- **Plurals Keys:** **`10` `<plurals>` blocks** defined in both `values` and `values-hi` (`0` missing).
- **Intentionally Shared / Transliterated Keys (`8`):** `app_name`, `kids_family_link_title`, `kids_yt_kids_title`, `lang_en`, `lang_hi`, `modes_tag_shorts_reels`, `overlay_brand`, `plus_title`.
- **Visual Layout Check in Hindi (`13b`, `13d`, `13e`):** Overall Hindi layout wraps well on Modes, Focus, and Settings without crashes. However, runtime string formatting introduces several mixed-language bugs below.

---

## 2. Localization & Copy Defects

### 2.1 `FU-035` (P2) — Hardcoded English Text Leaks Into Hindi (`हिन्दी`) Locale
| Leak Location | Exact Unlocalized String(s) | Visual / Code Proof |
|---|---|---|
| `StatsScreen.kt:445, 565-615` | `"2 sessions · 8m"`, `"35h 16m"`, `"8m"` (`h`, `m`, `sessions`) | Captured verbatim on Hindi screen `13e_hi_light_insights.png` |
| `BlockScreen.kt:361` | `"Adult & Unsafe Sites"`, `"Social Media"` (`cat.label` raw enum/model labels) | Code verified (`BlockScreen.kt:361`) |
| `core/ModeEngine.kt:995-999` | `"Urgent exam prep"`, `"chapters pending"` timetable reasons | Code verified (`ModeEngine.kt:995-999`) |
| `MainActivity.kt:227, 469` | `"Break"` session label | Code verified (`MainActivity.kt:227, 469`) |

### 2.2 `FU-036` (P2) — 10 Missing `<plurals>` Blocks (`Lint PluralsCandidate`)
`:app:lintDebug` flagged **10 `PluralsCandidate` warnings** across `app/src/main/res/values/strings.xml:363, 410, 444, 504, 549, 573, 587, 594, 595, 598`, producing real grammatical defects observed on hardware:
- `"Blocking 1 apps · Filters ready"` (`19_shield_bound.png`)
- `"Generated local study timetable (1 blocks)"` (`17d_plan_timetable_generated.png`)

### 2.3 `FU-033`, `FU-039`, `FU-028` (P2) — Misleading Copy, Developer Jargon & Counter Drift
1. **Directional Error (`FU-033`):** `PlanScreen` (`07_plan_today.png`, `13d_hi_light_plan.png`) displays `"No tasks yet. Add your first study goal above."` even though `+ Add task` renders **below** the empty card.
2. **Developer Jargon (`FU-039`):** Consumer cards display `"Deterministic Daily Timetable"` (`07`), `"accessibility view IDs"`, and `"FocusUp never performs HTTPS MITM interception"` (`06b2_shield_shorts_web_scroll.png`). Replace with warm, everyday language while keeping technical precision accessible under an optional FAQ toggle.
3. **Count Mismatch (`FU-028`):** Home card says `"All 25 Modes"` (`ModesScreen.kt:450`) due to disabled `group_study (futureScoped=true)` while design/website state `"All 24 Modes"` (`website/index.html:46`).
4. **Generic/Truncated Labels (`FU-027`, `FU-029`, `FU-030`):** `"YouTube Stu..."`, `"Strict commitment (10s exit de..."`, and `"Kids / Pai"` need cleaner concise strings and/or multi-line support.
