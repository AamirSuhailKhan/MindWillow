# FocusUp Signature Design System — Organic Sanctuary

## 1. Visual Identity & Creative Direction

**FocusUp Signature (Organic Sanctuary)** is FocusUp's original Android UI/UX design language crafted around warm paper textures, botanical evergreen accents, quiet geometric clarity, and calm human encouragement.

- **Core design principles:**
  - **Calm clarity over alarmism:** Distraction boundaries and daily limits guide users softly with botanical warmth rather than neon-red punishment screens or aggressive dark patterns.
  - **Original identity:** Original layout proportions, pastel surface categorization, bespoke vector art (`FocusIllustrations.kt`), and native Material 3 Jetpack Compose ergonomics.
  - **Zero-clutter hierarchy:** Everyday flows—starting a focus session, toggling a blocking shield, checking today's study tasks—stand out on first glance without reading manuals.
  - **Child & family isolation:** Child-facing Kids Mode (`UNDER_18` / `kidsModeActive`) and unknown-age views remain strictly ad-free and free of subscriptions, streaks, or upsells.

---

## 2. Brand Mark, Launcher Icon & Home Widget

- **Original Logo Emblem (`FocusUpLogoMark`, `ic_launcher_fg`, `ic_launcher_mono`):**
  - Dual upward botanical arches flanking a central leaf canopy crowned by a Warm Honey zenith dot (`#E9CA9C`), representing upward intention and stillness.
  - Vector drawables live natively offline in:
    - [ic_launcher_bg.xml](app/src/main/res/drawable/ic_launcher_bg.xml) (`#204A39` Evergreen base with subtle `#2E5D49` organic radial depth)
    - [ic_launcher_fg.xml](app/src/main/res/drawable/ic_launcher_fg.xml) (Matcha `#C5D8B3` / Cream `#F8F7F2` botanical arch mark + Soft Honey `#E9CA9C` zenith dot)
    - [ic_launcher_mono.xml](app/src/main/res/drawable/ic_launcher_mono.xml) (Android 13+ monochrome themed icon layer)
    - [ic_tile_focus.xml](app/src/main/res/drawable/ic_tile_focus.xml) (Quick Settings tile vector)
- **Home-Screen Widget:**
  - Styled via [widget_focus.xml](app/src/main/res/layout/widget_focus.xml), [widget_bg.xml](app/src/main/res/drawable/widget_bg.xml), and [widget_pill.xml](app/src/main/res/drawable/widget_pill.xml): Warm Cream `#F8F7F2` container, crisp `#DDE0D5` 1dp stroke, `24dp` rounded corners, and Evergreen `#204A39` pill action button.

---

## 3. Color Tokens (Light Sanctuary & Dark Night Canopy)

Defined in [Theme.kt](app/src/main/java/com/stillfocus/app/ui/theme/Theme.kt) alongside semantic `LocalFocusExtras` (`FocusSanctuaryExtras`):

### Light Sanctuary Palette
| Role | Token | Hex | Usage |
|---|---|---|---|
| Background | `WarmCream` | `#F8F7F2` | Primary app canvas & overlay card surface |
| Card / Surface | `PureIvory` | `#FFFFFF` | Elevated cards, list containers, dialogs |
| Muted Surface | `WarmLinen` | `#EFEFE8` | Segmented control tracks, secondary chips |
| Primary Brand | `Evergreen` | `#204A39` | Primary CTA pills, selected tabs, focus ring fill |
| Primary Tint | `Matcha` | `#C5D8B3` | Highlight accents, active Focus tabs |
| Soft Matcha | `MatchaSoft` | `#E7F0E0` | Nav active pill indicator, protection banner, study tiles |
| Warm Amber Tint | `SoftHoney` / `HoneySoft` | `#E9CA9C` / `#F6E8CE` | Pomodoro Break halo, Exam spotlight, Screen time card, Kids pastel cycle |
| Lavender Tint | `LavenderMist` | `#D9D2EC` | Deep Focus / Sleep / Meditation mode tiles |
| Sky Tint | `PowderSky` | `#D2E5EB` | Browser & YouTube Study tiles, Kids YouTube safe cards |
| Primary Text | `InkGreen` | `#203C30` | Headlines, titles, high-contrast body text |
| Muted Text | `MutedNeutral` | `#5D6E62` | Subtitles, timestamps, hints |
| Hairline Stroke | `StoneBorder` | `#E1E3D8` | `1dp` card borders and row dividers |
| Error | `SanctuaryError` | `#BA433D` | Validation errors, destructive confirmation only |

### Dark Canopy Palette
| Role | Token | Hex |
|---|---|---|
| Background | `NightCanopy` | `#0E1813` |
| Surface | `NightSurface` | `#16241D` |
| Elevated Container | `NightElevated` | `#1D2F26` |
| Primary Accent | `MoonlitMatcha` | `#B4D7AB` |
| Primary Container | `NightMatchaContainer` | `#234736` |
| Honey Accent / Tint | `LanternHoney` / `NightHoneyTint` | `#E7C186` / `#3A2D1C` |
| Sky / Lavender Tints | `NightSkyTint` / `NightLavenderTint` | `#1E333B` / `#2B263D` |
| Peach / Rose Tints | `NightPeachTint` / `NightRoseTint` | `#362119` / `#361E26` |
| Foreground / Muted Ink | `MistInk` / `MutedMist` | `#EDF2EC` / `#A0B3A7` |
| Border | `NightBorder` | `#293D33` |

### 24-Mode Semantic Tinting (`modeCardTint`)
Modes automatically map into warm sanctuary pastel tiles instead of repetitive gray grids:
- `FAMILY` / `kids` / `morning_routine` -> Honey (`HoneySoft` / `HoneyInk`)
- `sleep` / `meditation` / `mindful` / `deep_focus` -> Lavender (`LavenderMist` / `LavenderInk`)
- `SAFETY` / `youtube_study` / `browser_study` -> Powder Sky (`PowderSky` / `SkyInk`)
- `DETOX` (`social_detox`, `short_form_shield`, `gaming_break`) -> Soft Rose (`RoseSoft` / `RoseInk`)
- High-energy exams & sprint modes (`exam`, `pomodoro_50_10`) -> Warm Peach (`PeachSoft` / `PeachInk`)
- `STUDY` / `WELLBEING` / `PRODUCTIVITY` -> Soft Matcha (`MatchaSoft` / `onPrimaryContainer`)

---

## 4. Typography & Bilingual Localization

All fonts are bundled **100% offline** in `app/src/main/res/font/` (SIL OFL) with automatic Android system fallback to `Noto Sans Devanagari` for Hindi (`hi`):

- **Display / Headings (`HeadingFontFamily`):**
  - `plus_jakarta_sans_semibold.ttf` (Weight 600)
  - `plus_jakarta_sans_bold.ttf` (Weight 700)
- **Body / Labels / Numerals (`BodyFontFamily`):**
  - `inter_regular.ttf` (Weight 400)
  - `inter_medium.ttf` (Weight 500)
  - `inter_semibold.ttf` (Weight 600)

**Type Scale:**
- `displaySmall`: 32sp / 38sp Bold (`-0.5sp` tracking) — large Focus timer numerals
- `headlineLarge`: 26sp / 32sp Bold (`-0.3sp` tracking) — screen greetings and page headers
- `headlineSmall`: 20sp / 26sp SemiBold — section headers and dialog titles
- `titleLarge` / `titleMedium`: 18sp / 15sp SemiBold — card headers and row titles
- `bodyLarge` / `bodyMedium` / `bodySmall`: 15sp / 14sp / 12sp Regular — explanations and metadata
- `labelLarge` / `labelMedium` / `labelSmall`: 13sp / 12sp SemiBold/Medium — CTAs, pills, nav labels

**Bilingual Parity Rule:** Every user-facing string in [strings.xml](app/src/main/res/values/strings.xml) and [values-hi/strings.xml](app/src/main/res/values-hi/strings.xml) maintains exact key-for-key parity (`724` strings + `29` plural groups, checked by `Milestone7AppTest`), complete Material 3 `surfaceContainerLowest..Highest` tonal roles (eliminating generic dialog lilac), and responsive portrait/landscape/`NavigationRail` + IME handling up to 200% system font scale.

---

## 5. Layout, Surfaces & Component Specifications

Implemented in [FocusComponents.kt](app/src/main/java/com/stillfocus/app/ui/components/FocusComponents.kt) and [FocusIllustrations.kt](app/src/main/java/com/stillfocus/app/ui/components/FocusIllustrations.kt):

- **Screen Margins & Rhythm:** `20.dp` horizontal padding, `14.dp–16.dp` vertical spacing inside `LazyColumn` scrollables with full `WindowInsets.safeDrawing` edge-to-edge compliance.
- **Cards (`BotanicalCard`, `SanctuaryDividerListCard`):** `24.dp` corner radius, flat tonal fills with crisp `1.dp` `StoneBorder` / `NightBorder` stroke, zero muddy drop-shadows. Grouped settings and shield summaries use `SanctuaryDividerListCard` with `SanctuarySettingsRow` (`48dp+` touch height).
- **Buttons (`SanctuaryPrimaryButton`):** Full-width `54.dp` capsule pill (`RoundedCornerShape(999.dp)`), Evergreen fill, optional leading icon, subtle press scale `0.985f` over `120ms`.
- **Focus Progress Halo (`FocusRing`):** `238.dp` organic ring flanked by mirrored `BotanicalSprig` illustrations and topped with a zenith marker dot; shifts smoothly between Evergreen (`Focus`) and Soft Honey (`Break`).
- **Custom Canvas Illustrations:** Zero external image dependencies—pure Compose vector/canvas artwork (`FocusUpLogoMark`, `SanctuaryHeroDeskArt`, `StudyLibraryHeroArt`, `ShieldSanctuaryHeroArt`, `SessionCompleteArt`, `BotanicalSprig`, `KidsGardenMeadowArt`, `CalmHorizonArt`, `GardenIllustration` levels `1..6`).

---

## 6. Motion & Accessibility Standards

- **Reduce Motion Support:** Both Android system `Settings.Global.ANIMATOR_DURATION_SCALE == 0` and FocusUp's in-app `"Reduce motion"` preference collapse `animateFloatAsState` durations and pause halo animations across Compose screens (`FocusRing`, `SanctuaryPrimaryButton`) and system overlays (`BlockingOverlay.createBreathingHalo`).
- **Touch Targets & TalkBack:** Interactive controls maintain `48.dp+` height (`minTouchTarget`), explicit `Role.Switch` semantics on `AccessibleSwitchRow`, and clear content descriptions on all icon actions.

---

## 7. Screen-by-Screen Composition

1. **Modes Home ([ModesScreen.kt](app/src/main/java/com/stillfocus/app/ui/screens/ModesScreen.kt)):** Brand header (`FocusUpLogoMark` + Settings shortcut), dynamic time-of-day greeting alongside `SanctuaryHeroDeskArt`, deterministic `ModeRecommendationEngine` suggestion card (with optional evening bedtime cue), horizontal `SessionTemplate` quick-start strip, `Today's focus` goal progress card with Evergreen `Start focusing` CTA, responsive 3-column / 2-column favorite mode tiles (`Kids safe` baseline aligned), built-in `24` modes vs custom mode library separation, `4×2` color palette grid (`48dp+` targets), custom `SanctuaryDurationSlider`, and Safe Allowlist Review dialog.
2. **Focus Session ([FocusScreen.kt](app/src/main/java/com/stillfocus/app/ui/screens/FocusScreen.kt)):** Segmented `Focus | Stopwatch | Pomodoro` capsule pill with `Long break` (`15m`), optional single-line `focusIntention` input + live active-intention chip beneath `FocusRing`, balanced `3+3` quick duration pills (`5–720m`), unified `Pause` / `Resume` / `End` controls with 10s Strict Commitment delay, `Save as template`, `SessionCompleteArt` celebratory completion modal, and grouped `Subject`, `Ambient sound`, and `Strict commitment` settings (`SanctuaryDurationSlider`).
3. **Digital Shield & Study Library ([BlockScreen.kt](app/src/main/java/com/stillfocus/app/ui/screens/BlockScreen.kt), [StudyLibrarySection.kt](app/src/main/java/com/stillfocus/app/ui/screens/StudyLibrarySection.kt)):** Status banner with `ShieldSanctuaryHeroArt` (Matcha ON / Honey Paused-Interrupted-OFF + Manage Shield dialog + exact-alarm fallback prompt), wrapping `FlowRow` `Apps | Shorts & Web | YT Study | Kids / Parent` pills, modular Study Library with `StudyLibraryHeroArt`, optional interests selector, active-only `StudyCategory` filter chips, `Continue learning`, `Favorites`, search/notes/`Add linked task to Plan`, curated official catalogue + offline keyless API disclosure, `AppIconBadge` rows, and searchable categorized app picker (`All / Social / Video / Games / Study / Work`).
4. **My Plan ([PlanScreen.kt](app/src/main/java/com/stillfocus/app/ui/screens/PlanScreen.kt)):** 3-section toggle (`Today` / `Subjects & Schedules` / `Chapters & Timetable`), 7-day calendar strip, `48dp` task checklist nodes with `"From Study Library"` provenance badges, Soft Honey `Upcoming exam` card, `+ Add task` dialog, clear chapter helper guidance, and localized Smart Study Timetable (`TimetableReasonType`).
5. **My Insights & Settings ([StatsScreen.kt](app/src/main/java/com/stillfocus/app/ui/screens/StatsScreen.kt), [MoreScreen.kt](app/src/main/java/com/stillfocus/app/ui/screens/MoreScreen.kt)):** Matcha (`Focus time`) & Honey (`Screen time`) cards, interactive 7-day/30-day bar chart (`TextStyle.NARROW` responsive labels + tap summary), local `Shield interceptions` summary from real `block_events`, interactive Goals picker & Session History dialogs, expressive blossom/lantern `GardenIllustration`, single Settings ⚙️ entry into `MoreScreen` with version info, custom blocking message, gentle bedtime cue toggle, FAQ, replay welcome guide, FocusUp Plus (`₹15/month`, `monetized` adult 18+ only), local backup preview/merge/replace (`schema = 6`), and offline-first remote erasure retry queue.
6. **Onboarding ([OnboardingScreen.kt](app/src/main/java/com/stillfocus/app/ui/screens/OnboardingScreen.kt)) & Navigation ([MainActivity.kt](app/src/main/java/com/stillfocus/app/MainActivity.kt)):** Responsive `NavigationRail` on wide/landscape viewports (`>=600dp`), automatic `NavigationBar` hiding when IME keyboard is open, single-line scaled navigation labels, and 3-page Onboarding with language & goal setup.
7. **Kids Mode & Focus Shield Overlays ([KidsAndParentScreen.kt](app/src/main/java/com/stillfocus/app/ui/screens/KidsAndParentScreen.kt), [BlockingOverlay.kt](app/src/main/java/com/stillfocus/app/BlockingOverlay.kt)):** Meadow header art, offline `kidsActivities` cards, interactive `Calm Breathing` cue, and 3-step YouTube Kids / Family Link verification checklist in ad-free Kids Mode; persistent opaque `BlockingShieldStyle` overlay host with contextual guidance cards, `88dp` framed app icons, optional adult-only custom blocking message, Warm Honey Mindful Pause countdown, Powder Sky YouTube Kids redirect, and Evergreen Floating Timer Pill.
