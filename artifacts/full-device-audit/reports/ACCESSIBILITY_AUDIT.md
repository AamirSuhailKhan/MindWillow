# Accessibility & Inclusive Design Audit — FocusUp V2.1 (`777a9a6`)

**Physical Testing Scope:** Infinix NOTE 50X 5G (`720×1600`, `280 dpi`, Android 16) — live `system font_scale` sweeps at `1.3x`, `1.5x`, `2.0x` (restored to `1.0x`), Landscape (`1600×720`, restored to Portrait), Lint XML scan, and source touch-target/semantics audit.
**Unverified Scope (`FU-UNV-01`):** Supervised live TalkBack traversal (`com.google.android.marvin.talkback` confirmed installed) remained incomplete when Wireless ADB disconnected at `20:49`.

---

## 1. Large Font Scaling Failures (`1.3x`, `1.5x`, `2.0x`) — `FU-021` (P1)

| Scale Tested | Evidence Screenshot(s) | Observed Defect(s) |
|---|---|---|
| `1.0x` Portrait Baseline | `05_shield_apps_top.png`, `03f`, `19` | `"Kids / Parent"` clipped (`"Kids / Pai"`); `"Strict commitment (10s exit de..."` clipped; `"YouTube Stu..."` clipped |
| `1.3x` Font Scale | `15a_font130_modes.png`, `15c_font130_shield.png` | **`Kids / Parent` subtab pushed completely off-screen** (`15c_font130_shield.png`); `ModesScreen.kt:414-442` tiles squeeze aggressively |
| `1.5x` Font Scale | `15d_font150_modes.png` | Tight card text collisions across 3-column grid |
| `2.0x` Font Scale | `15f_font200_modes.png`, `15g_font200_focus.png`, `15h_font200_insights.png` | Bottom `NavigationBarItem` breaks words mid-syllable (`"Mode\ns"`, `"Insigh\nts"`, `MainActivity.kt:288`); `YouTube Study` shrinks to `"YouT..."`; Insights bar chart X-labels clip (`Mo/We/Th/Su`, `StatsScreen.kt:281-315`) |

---

## 2. Sub-`48.dp` Touch Targets — `FU-038` (P2)

Material & WCAG 2.1 AA touch target minimum on Android is **`48.dp × 48.dp`**. Six interactive elements fall short directly in Compose layout code:

| File & Line | Control | Coded Touch Size | Defect / Impact |
|---|---|---|---|
| `ModesScreen.kt:1163` | Custom mode color swatch | **`30.dp`** | 8th swatch also half-clipped horizontally (`02c_custom_mode_dialog.png`) |
| `ModesScreen.kt:809` | Edit mode color swatch | **`34.dp`** | Too small for thumb/motor accuracy |
| `ModesScreen.kt:830` | Mode icon picker item | **`40.dp`** | Below `48.dp` minimum |
| `PlanScreen.kt:280` | Task completion circle | **`28.dp`** | Tiny hit area for daily checklist |
| `PlanScreen.kt:419` | Subject delete icon | **`20.dp`** | Extremely tight hit box (`< half` of minimum!) |
| `StatsScreen.kt:424` | Heatmap day cell | **`26.dp` height** | Compact visual cell lacks outer `48.dp` touch padding if interactive |

---

## 3. Contrast, Semantics, IME & Screen Reader Gaps

1. **Blocked Interactive Button Under IME (`FU-015` — P1):** Opening the soft keyboard on `Shield -> Shorts & Web` traps `Save domains` inside a `59px` vertical strip (`[67,1051][653,1110]`, `ui_sw_mid.xml`), blocking Switch Access/touch activation while IME is up.
2. **Low-Contrast Disabled `Add chapter` Button (`FU-037` — P2):** Disabled `OutlinedButton` (`PlanScreen.kt:607-615`) blends nearly invisibly against dark surfaces (`12d_dark_plan.png`) and weakly on cream (`07_plan_today.png`).
3. **TalkBack `ClickableViewAccessibility` (`FU-044` — P3):** `BlockingOverlay.kt:324` overrides `setOnTouchListener` on the Floating Timer Pill without invoking `v.performClick()` inside `ACTION_UP`.
4. **Accessibility Service Onboarding Clarity (`FU-004`, `FU-007`):**
   - `BlockScreen.kt:250-281` lacks visual Android 16 App Info `Allow restricted settings` guidance when sideloaded (`ACCESS_RESTRICTED_SETTINGS` rejection).
   - `BlockScreen.kt:204-207` active `Protection is active` switch re-opens `"I agree"` consent instead of Manage/Turn Off guidance (`19_shield_bound.png`).
5. **Cool Purple Modal Color Clash (`FU-008` — P1):** Missing `surfaceContainer*` tokens in `Theme.kt:105-157` causes M3 dialogs (`02c`, `03d`, `07b`, `18g`) to drop into cool lilac `#ECE6F0`.
6. **Orientation Accessibility (`FU-022` — P1):** Landscape (`1600×720`, `16b_land_focus.png`) clips the `Focus | Stopwatch | Pomodoro` selector under the fixed bottom `NavigationBar`.
