# Botanical UI/UX Design System — **MindWillow** (`Organic Sanctuary`)

> **Scope & Status:** Complete visual, color, typography, motion, illustration, and responsive ergonomics specification verified directly against live source files (`Theme.kt`, `FocusIllustrations.kt`, `LivingGarden.kt`, `GardenShieldArt.kt`, `BlockingOverlay.kt`, `UiAndAppearancePolicy.kt`, `values*/strings.xml`, `res/font/`, `res/drawable/`, `res/mipmap-*/`).
> **Brand Identity Notice:** **MindWillow** is the unified public product identity (emblem, strings, widget/notification surfaces, website, Play Store drafts) pending final owner trademark clearance, preserving Android application ID `com.stillfocus.app`.

---

## 1. Original Botanical Emblem & Brand Architecture

- **Brand Emblem — MindWillow Botanical Arch:** Two curving symmetrical botanical stems converging at a summit beneath a Soft Honey zenith orb (`#E9CA9C`), enclosing a slim central willow trunk anchored by a soft horizontal horizon bar.
- **Rendered Authoritatively Across Every Surface:**
  - **Jetpack Compose In-App Header (`FocusUpLogoMark`):** [FocusIllustrations.kt](app/src/main/java/com/stillfocus/app/ui/components/FocusIllustrations.kt)
  - **Adaptive Launcher Icon:**
    - Background vector [ic_launcher_bg.xml](app/src/main/res/drawable/ic_launcher_bg.xml) (`#204A39` outer canvas, `#1A3E30` central circle canopy)
    - Foreground vector [ic_launcher_fg.xml](app/src/main/res/drawable/ic_launcher_fg.xml) (`#F8F7F2` & `#C5D8B3` converging arch, `#E9CA9C` zenith dot)
    - Android 13+ Monochrome themed icon [ic_launcher_mono.xml](app/src/main/res/drawable/ic_launcher_mono.xml)
    - Density-matched legacy raster mipmaps (`mdpi` 48px through `xxxhdpi` 192px `ic_launcher.png` & circular `ic_launcher_round.png`)
  - **Quick Settings Tile Vector:** [ic_tile_focus.xml](app/src/main/res/drawable/ic_tile_focus.xml) (`24dp` monochrome white arch emblem)
  - **Website Favicon & Brand Mark:** [website/favicon.svg](website/favicon.svg)
  - **Provisional Play Store Artwork:** [mindwillow-icon-512x512.png](docs/play-assets/mindwillow-icon-512x512.png) & [mindwillow-feature-graphic-1024x500.png](docs/play-assets/mindwillow-feature-graphic-1024x500.png)

---

## 2. Dual-Theme Botanical Palette ([Theme.kt](app/src/main/java/com/stillfocus/app/ui/theme/Theme.kt))

Uses complete Material 3 surface tonal hierarchy (`surfaceContainerLowest` through `surfaceContainerHighest`) to eliminate default lilac/purple Material dialog bleed (`SanctuaryLight` / `DarkCanopy`). Supports 3 modes (`AppearanceMode`: `SYSTEM`, `LIGHT`, `DARK`).

### Light Sanctuary (`LightColors` & `LightExtras`)
| Token Role | Symbol | Hex Value | Primary Application |
|---|---|---|---|
| Background | `WarmCream` | `#FAFAF4` | App canvas & idle Focus backdrop |
| Elevated Card Surface | `PureIvory` | `#FFFFFF` | Cards, dialogs (`surfaceContainerLowest`) |
| Tonal / Track Fill | `WarmLinen` | `#F0F0E8` | Duration tracks, segmented pills (`surfaceVariant`) |
| Primary Brand Accent | `Evergreen` | `#234C3A` | Primary CTA pills, active rings, active charts |
| Primary Container | `Matcha` | `#C9EBCE` | Highlights, subtle focus fills |
| Soft Matcha Container | `MatchaSoft` | `#E7F2E4` | Active Shield ready cards, Study cards |
| Honey Accent / Tint | `SoftHoney` / `HoneySoft` | `#E8CB91` / `#FBE9CA` | Pomodoro breaks, Exam, Kids cycle, warnings |
| Lavender / Sky / Peach / Rose | Semantic Pastels | `#D9CDEB` / `#CEDFEA` / `#F7DFD2` / `#F3DCE2` | Categorized mode cards via `modeCardTint` |
| Ink Primary / Muted | `InkGreen` / `MutedNeutral` | `#193429` / `#56685C` | High-contrast copy and captions |
| Stroke / Divider | `StoneBorder` | `#E0E3D7` | Crisp `1.dp` card borders without heavy elevation |
| Error | `SanctuaryError` | `#BA1A1A` | Form validation and destructive confirmation only |

### Midnight Canopy (`DarkColors` & `DarkExtras`)
- **Canvas & Surfaces:** `NightCanopy` (`#0E1813`) -> `NightSurface` (`#14251E`) -> `NightElevated` (`#1C3027`) with `NightBorder` (`#2A3F34`).
- **Accents & Ink:** `MoonlitMatcha` (`#B3DAB0`), `NightMatchaContainer` (`#234736`), `LanternHoney` (`#E8C483`), `NightHoneyTint` (`#3A2D1C`), `NightSkyTint` (`#1D333B`), `NightLavenderTint` (`#2B263D`), `NightPeachTint` (`#3A241C`), `NightRoseTint` (`#361E26`), `MistInk` (`#EDF2EC`), `MutedMist` (`#A2B5A9`).

### Mode Semantic Tinting & Custom Color Swatches (`modeCardTint`)
Supports user-selectable custom swatches (`#204A39`, `#3A6351`, `#456D59`, `#1D4E89`, `#5A4D7C`, `#946421`, `#BA433D`, `#2F4858`) mapped cleanly into active theme tints across both Light and Dark themes without unreadable text contrast.

---

## 3. Bundled Offline Typography & EN/HI Parity

All font files reside offline in `app/src/main/res/font/`:
- **Display / Headings (`HeadingFontFamily`):** `plus_jakarta_sans_semibold.ttf` (`29,780` B) & `plus_jakarta_sans_bold.ttf` (`29,740` B).
- **Body / Numerals (`BodyFontFamily`):** `inter_regular.ttf` (`66,912` B), `inter_medium.ttf` (`66,992` B), `inter_semibold.ttf` (`67,144` B).
- **Devanagari (`hi`):** Clean automatic OS fallback to `Noto Sans Devanagari`; **872 strings** and **36 plural groups** verified at 100% key and placeholder parity between `values/strings.xml` and `values-hi/strings.xml` via `Milestone7AppTest`.

---

## 4. Living Plant Growth & Persistent Garden ([LivingGarden.kt](app/src/main/java/com/stillfocus/app/ui/components/LivingGarden.kt))

1. **Authoritative Progress (`LivingPlantGrowth` in `LivingGardenPolicy.kt`):**
   - Strictly computed from persisted focus session progress (`elapsed / plannedDuration`, or `elapsed / 60m` milestone in Stopwatch mode). Returns `0f` during Pomodoro breaks so breaks never inflate plant growth.
   - Stops cleanly when paused, resumes cleanly from exact millisecond deltas across screen rotation, backgrounding, process kill, theme switch, and reboot.
2. **Continuous 6-Phase Botanical Sequence:** `0` Seed -> `1` Sprout -> `2` Growing leaves -> `3` Budding -> `4` Flourishing -> `5` Full bloom (`<=0.005f`..`>0.85f`), smoothly interpolated via `animateFloatAsState` (disabled when `reduceMotion = true`).
3. **10 Distinct Implemented Species (`PlantSpecies`):**
   - *Sunflower* (`सूरजमुखी`), *Garden Daisy* (`गुलबहार`), *Lavender* (`लैवेंडर`), *Spring Tulip* (`ट्यूलिप`), *Woodland Fern* (`फर्न` with pinnate leaflets and unfurling fiddlehead crosier), *Mini Bonsai* (`बोनसाई` with forked gnarled trunk and layered foliage clouds), *Jade Succulent* (`जेड पौधा` with concentric inner rosette layer), *Cherry Blossom* (`चेरी ब्लॉसम` with 5-petal rotated sakura clusters), *Small Oak* (`छोटा ओक` with forked sturdy limbs & full-bloom acorn), and *Peace Lily* (`पीस लिली` with lanceolate emerald leaves, curved ivory spathe & golden spadix).
   - Unimplemented species are never displayed.
4. **Persistent Garden Sanctuary (`LivingGardenSanctuaryCard` & `GardenIllustration`):**
   - Links completed sessions with stable ID, species tag, subject, intention, timestamp, and duration (`1` leaf = `25m`, progression levels `1` Seed -> `5` Grove). Interrupted/discarded sessions never award completed plants or destroy previously earned garden entries.

---

## 5. Responsive Ergonomics, Motion & Signature Shield

- **`ResponsiveLayoutPolicy` ([UiAndAppearancePolicy.kt](core/src/main/kotlin/com/stillfocus/core/UiAndAppearancePolicy.kt)):** Adapts cleanly from compact `320dp` phones through `>=600dp` tablets and `1.0x..2.0x` font scales (`stackedTimerKinds`, `favouriteColumns`, `useAdaptiveNavMenu`, `useNavigationRail`, `compactDayLabels`, `ringDiameterDp`, zero cropped multi-line break labels).
- **Lightweight Motion:** Lifecycle-aware `rememberInfiniteTransition` gentle sway (`-1.8deg..+1.8deg`) active only while growing (`targetGrowth > 0.005f`) and collapsed to `0f` when `reduceMotion` or system `ANIMATOR_DURATION_SCALE == 0` applies.
- **Signature Blocking Overlay ([BlockingOverlay.kt](app/src/main/java/com/stillfocus/app/BlockingOverlay.kt) & [GardenShieldArt.kt](app/src/main/java/com/stillfocus/app/GardenShieldArt.kt)):** Opaque high-contrast surface (`PixelFormat.OPAQUE`), pre-allocated `Paint`/`Path` canvas scenes (`SANCTUARY`, `TIMED_BLOCK`, `SHORTS_GUARD`, `STUDY_MODE`, `KIDS_WOODLAND`, `MINDFUL_PAUSE`), real blocked app icon badge, single primary *"Return home"* pill CTA, size-tiered `FULL` / `COMPACT_SPLIT` / `MICRO` layouts, and context-gated parent/study/emergency buttons.
