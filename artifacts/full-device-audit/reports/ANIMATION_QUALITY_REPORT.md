# Animation, Motion & Visual Polish Audit — FocusUp V2.1 (`777a9a6`)

**Hardware Display Capabilities:** `720×1600`, `280 dpi`, 60 / 90 / 120 Hz adaptive refresh (`Infinix X6857B`, Android 16).
**Evidence Inspected:** `gfxinfo_nav_scroll.txt` (`364` frames), `01`..`19a` PNG screenshots, `blocking_flicker_logcat.txt`, `FocusIllustrations.kt`, `FocusScreen.kt`, `BlockingOverlay.kt`.

---

## 1. Motion Strengths in V2.1 Organic Sanctuary

1. **Smooth Steady-State Navigation:** Across 364 measured frames in `gfxinfo_nav_scroll.txt`, **99.45%** (`362/364`) rendered without jank, with a **9 ms median frame** and **4 ms median / 7 ms 99th-percentile GPU draw**.
2. **Focus Countdown Ring (`03`, `18d`, `18f`, `18j2`):** The Organic Sanctuary botanical countdown arc renders smoothly across Focus idle, running, paused (`18f_focus_paused.png`), and Stopwatch active (`18j2_stopwatch_running.png`) states without distracting gimmicks.
3. **Calm Static Illustrations:** Non-chaotic botanical leaves (`01_modes_home.png`, `03_focus_idle.png`, `09_insights_garden_heatmap.png`) fit the mindful positioning cleanly without aggressive gamified confetti.

---

## 2. Motion, Frame-Time & Visual Transition Defects

### 2.1 `FU-001` (P0) — Catastrophic Blocking Overlay Strobe Flicker
- **Measured Defect:** Whenever blocking fires (`blocking_flicker_logcat.txt`, `chrome_domain_block_logcat.txt`, `brave_domain_block_logcat.txt`), `BlockingOverlay` attaches, flashes full-screen white/theme transitions (`19a_blocking_overlay.png` caught mid-transition at `35,585 B`), self-destructs within ~950 ms (`SurfaceFlinger onHandleDestroyed`), exposes the underlying app for ~200 ms, and re-attaches endlessly (~1 Hz strobe).
- **Risk:** Severe user frustration, photosensitivity hazard, and jarring UX failure.
- **Required Stage C Motion Behavior:** Instant calm fade/scale-in **once**, remaining completely rock-solid (`0` tear-downs while user stays on blocked package/URL) until user taps `Return home` or an allowed exit.

### 2.2 `FU-037` (P2) — Default M3 Expressive Slider Thumb Visual Clash
- **Visual Defect (`03f_focus_more_options.png`, `02c_custom_mode_dialog.png`):** `compose-bom:2025.10.01` default M3 `Slider` displays a tall narrow vertical handle bar with sharp cut gaps inside the track, clashing visually with FocusUp's soft rounded Organic Sanctuary cards and circles.
- **Fix Direction:** Build `SanctuaryDurationSlider` with a clean pill/circle thumb and smooth continuous track interpolation.

### 2.3 `FU-034` (P2) — Lifeless Stage 1 Focus Garden State (`09_insights_garden_heatmap.png`)
- New users with `< 50 min` (`0` leaves) see a near-empty white rectangle containing only a faint pale sun and a 9dp brown dot (`FocusIllustrations.kt:323-333`), missing organic hillside depth and a welcoming tiny planted sprout.

### 2.4 Single-Frame Micro-Hitches (`gfxinfo` 99th = `89 ms`) & Keyboard Transition Jerk (`FU-015`)
- While median rendering is fast (`9 ms`), 95th percentile (`38 ms`) and 99th percentile (`89 ms`) show occasional CPU composition spikes when jumping to uncached 104-app lists (`UsageTracker` bitmap loading, `FU-019`) or opening the soft keyboard without hiding `NavigationBar` (`ui_sw_mid.xml`, `FU-015`), causing the bottom nav bar to jump upward atop the IME.

### 2.5 Reduced Motion Preference Check
- **Verification Note:** Neither explicit `ANIMATOR_DURATION_SCALE == 0` testing nor live TalkBack transition sweeps were run before Wireless ADB disconnect (`FU-UNV-01`); motion sensitivity compatibility should be checked alongside TalkBack in Stage C verification.
