# MindWillow Signature Design System — Organic Sanctuary

> *Expanded Visual & Technical Reference:* See [docs/BOTANICAL_UI_UX_DESIGN_SYSTEM.md](docs/BOTANICAL_UI_UX_DESIGN_SYSTEM.md).

## 1. Visual Identity & Brand Architecture

**MindWillow Signature (`Organic Sanctuary`)** is MindWillow's original Android UI/UX design language crafted around warm cream textures, botanical evergreen accents, quiet geometric clarity, and calm human encouragement (preserving Android `applicationId = "com.stillfocus.app"`).

- **Brand Emblem — MindWillow Botanical Arch:**
  - Two symmetrical botanical arch stems converging beneath a Soft Honey zenith orb (`#E9CA9C`), framing a vertical central willow trunk over a calm horizon bar.
  - Shared across Jetpack Compose (`FocusUpLogoMark` in [FocusIllustrations.kt](app/src/main/java/com/stillfocus/app/ui/components/FocusIllustrations.kt)), adaptive launcher drawables ([ic_launcher_bg.xml](app/src/main/res/drawable/ic_launcher_bg.xml) `#204A39`/`#1A3E30`, [ic_launcher_fg.xml](app/src/main/res/drawable/ic_launcher_fg.xml) `#F8F7F2`/`#C5D8B3`/`#E9CA9C`, [ic_launcher_mono.xml](app/src/main/res/drawable/ic_launcher_mono.xml)), 4x-supersampled raster mipmaps (`mdpi`..`xxxhdpi`), [ic_tile_focus.xml](app/src/main/res/drawable/ic_tile_focus.xml), [website/favicon.svg](website/favicon.svg), and provisional Play artwork in [docs/play-assets/](docs/play-assets/PLAY_STORE_LISTING_DRAFT.md).
- **Home-Screen Widget (`FocusWidgetProvider`):** Styled via [widget_focus.xml](app/src/main/res/layout/widget_focus.xml) with live chronometer count, single clean broadcast sync, and Kids/Strict guard alignment.

---

## 2. Color Tokens (Light Sanctuary & Dark Canopy, [Theme.kt](app/src/main/java/com/stillfocus/app/ui/theme/Theme.kt))

Complete Material 3 tonal hierarchy (`surfaceContainerLowest..Highest`) eliminates generic Material purple/lilac dialog wash across Light, Dark, and System appearance modes.

### Light Sanctuary Palette
| Role | Token | Exact Hex | Usage |
|---|---|---|---|
| Background | `WarmCream` | `#FAFAF4` | Primary app canvas & Focus backdrop |
| Card / Surface | `PureIvory` | `#FFFFFF` | Elevated cards, list containers, dialogs (`surfaceContainerLowest`) |
| Tonal Track | `WarmLinen` | `#F0F0E8` | Segmented control tracks, secondary chips (`surfaceVariant`) |
| Primary Brand | `Evergreen` | `#234C3A` | Primary CTA pills, selected controls, active focus ring |
| Primary Container | `Matcha` | `#C9EBCE` | Highlight accents, active Focus fills |
| Soft Matcha | `MatchaSoft` | `#E7F2E4` | Ready shield banner, study tiles |
| Honey Accent / Tint | `SoftHoney` / `HoneySoft` | `#E8CB91` / `#FBE9CA` | Pomodoro break halo, Exam/Kids cards, amber warnings |
| Category Pastels | Lavender / Sky / Peach / Rose | `#D9CDEB` / `#CEDFEA` / `#F7DFD2` / `#F3DCE2` | Semantic mode cards + working custom swatches via `modeCardTint` |
| Ink / Muted | `InkGreen` / `MutedNeutral` | `#193429` / `#56685C` | High-contrast body copy and captions |
| Hairline Stroke | `StoneBorder` | `#E0E3D7` | `1.dp` card borders and dividers |
| Error | `SanctuaryError` | `#BA1A1A` | Validation errors and destructive confirmation only |

### Dark Canopy Palette
- **Surfaces:** `NightCanopy` (`#0E1813`) -> `NightSurface` (`#14251E`) -> `NightElevated` (`#1C3027`) with `NightBorder` (`#2A3F34`).
- **Accents & Tints:** `MoonlitMatcha` (`#B3DAB0`), `NightMatchaContainer` (`#234736`), `LanternHoney` (`#E8C483`), `NightHoneyTint` (`#3A2D1C`), `NightSkyTint` (`#1D333B`), `NightLavenderTint` (`#2B263D`), `NightPeachTint` (`#3A241C`), `NightRoseTint` (`#361E26`), `MistInk` (`#EDF2EC`), `MutedMist` (`#A2B5A9`).

---

## 3. Typography, Bilingual Parity & Living Botanical Motion

- **Bundled Offline Fonts (`app/src/main/res/font/`):**
  - Display / Headings (`HeadingFontFamily`): `plus_jakarta_sans_semibold.ttf` (`29,780` B) & `plus_jakarta_sans_bold.ttf` (`29,740` B).
  - Body / Numerals (`BodyFontFamily`): `inter_regular.ttf` (`66,912` B), `inter_medium.ttf` (`66,992` B), `inter_semibold.ttf` (`67,144` B).
  - Hindi (`hi`) falls back cleanly to system `Noto Sans Devanagari`; **`872` strings** and **`36` plural groups** maintain 100% EN/HI key and format parity (`Milestone7AppTest`).
- **Living Botanical Garden (`LivingGarden.kt` + `LivingGardenPolicy.kt`):**
  - Strictly computes growth progress `0f..1f` from persisted elapsed focus time (`0f` during Pomodoro breaks so breaks never inflate growth), smoothly animating 6 continuous botanical phases across **10 distinct species**: *Sunflower*, *Garden Daisy*, *Lavender*, *Spring Tulip*, *Woodland Fern* (pinnate fronds + unfurling crosier), *Mini Bonsai* (forked trunk + layered foliage clouds), *Jade Succulent* (nested rosettes), *Cherry Blossom* (5-petal sakura clusters), *Small Oak* (branching canopy + golden acorn), and *Peace Lily* (lanceolate foliage + curved white spathe & spadix).
- **Motion, Portrait/Landscape & Touch Accessibility:**
  - `reduceMotion` and `ANIMATOR_DURATION_SCALE == 0` cleanly freeze Compose Sway/Pulse animations and `BlockingOverlay` breathing halos.
  - `ResponsiveLayoutPolicy` adapts across `320dp` phones to `>=600dp` tablets/landscape (`NavigationRail`), IME-safe scrollable modals, and `2.0x` large font scales (`48.dp+` interactive targets).

---

## 4. Screen & System Integration Summary

1. **Modes & Home (`ModesScreen.kt`):** MindWillow header, deterministic recommendations, `SessionTemplate` strip, permanent SQLite `v9` order across `24` built-in modes + **4-Step Guided Custom Mode Builder** + locked `group_study` preview, custom 8-swatch color grid, and clean `Simple View (Easy Mode)` simplification.
2. **Focus & Garden (`FocusScreen.kt`, `LivingGarden.kt`):** Edge-to-edge living botanical Focus canvas (`Focus`, `Stopwatch` with `focus_more_options`, `Pomodoro` with wrapping break actions), unified portrait/landscape strict `10s` exit delay, intentions, and **8 offline ambient soundscapes** (`Soft Rain`, `Forest Wind`, `Ocean Waves`, `Flowing River`, `Brown Noise`, `White Noise`, `Warm Fireplace`, `Sanctuary Ambience`) with live **Volume** slider & **Preview** (`AmbientAudioService`).
3. **Shield, YT Study & Kids (`BlockScreen.kt`, `GardenQuickBlock.kt`, `KidsAndParentScreen.kt`):** Reactive `StateFlow` shield status banner with XOS interrupt recovery, `Shopping` category + Step 1–3 builder + optional `FocusNotificationService` notification filter, full-inventory `6 MB` `AppIconCache` searchable pickers, Litho-resilient `StudyLibrarySection`, and offline interactive Kids **Breathing / Number Practice / Quiet Reading / Sketch Pad** protected by Keystore AES-256 PIN + `BIOMETRIC_STRONG`.
4. **Planner, Insights & Settings (`PlanScreen.kt`, `StatsScreen.kt`, `MoreScreen.kt`):** Offline syllabus/timetable generator, `<1m` session precision, scoped `rangeSessions` garden insights, real `block_events` charts, `schema = 6` JSON backup, user-initiated sanitized diagnostic clipboard summary, Simple View toggle, and honest localized Play pricing messaging (`plus_offer_fmt`, hidden completely in offline `adfree`).
