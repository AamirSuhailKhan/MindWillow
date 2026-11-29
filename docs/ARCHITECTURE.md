# FocusUp V2 — Architecture Summary

## Android Client (`app/` + `core/`)
- **Core Policy & Scheduling Engine (`core/`):** Dependency-free Kotlin containing `ModeCatalog` (24 local modes + future `group_study`), `ModePolicyEngine` (deterministic 8-tier rule precedence: OS Safety > Kids/Parent Schedules > Parent Temp Exception > Adult Emergency > Active Mode & Concurrent Schedule Conflict Union > Daily Minute & Launch Limits > Content/Web Filters > Mindful Pause), `ActiveModeClock` (monotonic + pause/resume + reboot wall fallback), `YouTubeAndBrowser.kt`, `Rules.kt`, and `generateStudyTimetable`.
- **Persistence (`Store.kt`, SQLite v4):** Non-destructive migrations `v1 -> v2 -> v3 -> v4` adding `modes`, `active_mode`, `parent_config`, `youtube_study_rules`, `chapters`, and `browser_categories` alongside `sessions`, `rules`, `plans`, `tasks`, `subjects`, `exams`, `pending_spends`, `usage_daily`, and `unlocked_achievements`. Includes local SAF JSON export/import omitting sensitive Keystore secrets.
- **Credential & PIN Vault (`SecureVault.kt`):** Android Keystore AES-256-GCM wrapping both the 64-hex installation token and salted `PBKDF2WithHmacSHA256` caregiver PIN & recovery code hashes, with persistent exponential rate-limiting lockouts.
- **Unified Enforcement (`FocusAccessibility.kt`, `BlockingOverlay.kt`):** Zero idle polling (`0%` ticks when idle or screen off), bounded accessibility scans only when selective content/browser rules apply, localized boundary/mindful/YouTube Kids overlays, optional compact floating timer pill, and automatic DND sync (`DndHelper.kt`).
- **UI & System Integration (`ui/`, `FocusQuickTileService.kt`, `FocusWidgetProvider.kt`):** Material 3 Compose (`Modes`, `Focus`, `Shield`, `Plan`, `Insights`), locked full-screen `KidsModeScreen` when active, bilingual EN/HI resources, Quick Settings Tile, and Widget.

## Child Safety Isolation & Monetization (`Monetization.kt`, `backend/`)
- Neutral `UserAgeContext` defaults to `UNKNOWN`; `MobileAds.initialize`, UMP, rewarded ads, and billing flows are completely disabled whenever `kidsModeActive == true` or `ageContext != ADULT_18_PLUS`.
- Optional adult ₹15/month Play subscription (`stillfocus_monthly`), adult 18+ rewarded ad (+60m SSV), Cloudflare Worker + D1 schema remain unchanged in security and zero-cost design.
