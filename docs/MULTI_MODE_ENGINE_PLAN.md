# FocusUp V2 — Centralized Multi-Mode Engine Implementation Plan

## 1. Design Principles
- **Single Unified Enforcement Service (`FocusAccessibility.kt`):** Zero duplicated accessibility services for individual modes. All 24 local modes (+ Mode #25 `group_study` scoped for future networked release) evaluate through one pure Kotlin policy engine (`ModePolicyEngine` in `core/`).
- **Backward Compatibility:** Preserves `applicationId = "com.stillfocus.app"`, signing identity, and existing `stillfocus.db` tables (`sessions`, `rules`, `plans`, `tasks`, `subjects`, `exams`, `pending_spends`, `usage_daily`, `unlocked_achievements`). Migrates cleanly `v3 -> v4 -> ...`.
- **Offline-First & Budget Safe (`<= ₹2,500`):** Zero paid APIs, zero paid databases, zero child telemetry, zero child ad initialization.

---

## 2. Mode Catalog (25 Modes in `core/ModeCatalog.kt`)

| # | Key | Mode Name | Category | Default Behavior Summary |
|---|---|---|---|---|
| 1 | `study` | Study Mode | STUDY | Focused study blocklist/allowlist + study planner integration |
| 2 | `kids` | Kids Mode | FAMILY | Parent-approved allowlist + YouTube Kids boundary + **AD-FREE** + PIN exit |
| 3 | `youtube_study` | YouTube Study Mode | STUDY | Approved channels/videos/playlists + Shorts/Home/Comments filters + study cap |
| 4 | `deep_focus` | Deep Focus Mode | STUDY | High-strictness session with strict delay + optional DND |
| 5 | `pomodoro` | Pomodoro Mode | STUDY | Structured 25m focus / 5m break auto-cycling |
| 6 | `exam` | Exam Mode | STUDY | Exam countdown priority + strict app & web boundaries |
| 7 | `sleep` | Sleep Mode | WELLBEING | Overnight bedtime blocklist + gentle rest schedule |
| 8 | `work` | Work Mode | PRODUCTIVITY | Daytime work schedule blocking social/entertainment apps |
| 9 | `social_detox` | Social Media Detox | DETOX | Blocks or caps Instagram, Facebook, X, Snapchat, Reddit, etc. |
| 10 | `reels_free` | Reels-Free Mode | DETOX | Keeps messaging intact while blocking Instagram & Facebook Reels feeds |
| 11 | `shorts_free` | Shorts-Free Mode | DETOX | Keeps normal YouTube study intact while blocking Shorts feed |
| 12 | `browser_study` | Browser Study Mode | STUDY | Study domain allowlist + unsafe/distracting domain blocking |
| 13 | `custom` | Custom Mode | CUSTOM | User-configurable template & cloned custom profiles |
| 14 | `safe_browsing` | Safe Browsing Mode | SAFETY | Known adult/unsafe category blocking across supported browsers |
| 15 | `gaming_detox` | Gaming Detox | DETOX | Game package blocklist + launch/daily limits |
| 16 | `morning_routine` | Morning Routine | WELLBEING | Morning phone-free window until study/exercise finishes |
| 17 | `family_time` | Family Time | FAMILY | Shared dinner/evening screen-free boundary |
| 18 | `reading` | Reading Mode | STUDY | Allows reader/notes apps only (allowlist template) |
| 19 | `digital_minimalist` | Digital Minimalist Mode | DETOX | Strict minimal essentials allowlist + mindful pause |
| 20 | `weekend` | Weekend Mode | WELLBEING | Scheduled Sat–Sun screen reduction windows |
| 21 | `meeting` | Meeting Mode | PRODUCTIVITY | Suppresses distracting apps + optional DND during calls/meetings |
| 22 | `meditation` | Meditation Mode | WELLBEING | Quiet timed session + optional ambient audio & DND |
| 23 | `mindful` | Mindful Mode | WELLBEING | Applies 5s mindful breathing pause before target apps |
| 24 | `screen_reduction` | Screen-Time Reduction | DETOX | Aggressive daily screen-time & daily launch-count caps |
| 25 | `group_study` | Group Study Mode *(Future)* | STUDY | Separately scoped offline placeholder disclosing multiplayer requires future server |

---

## 3. Deterministic Rule Precedence Order (`ModePolicyEngine.evaluate`)

From highest priority (`1`) to lowest priority (`8`):

1. **System & Safety Packages (`safePackage`):** OS, SystemUI, Settings, PermissionController, PackageInstaller, Phone/Emergency Dialer, Launcher, active IME keyboards, FocusUp itself, and `com.google.android.apps.youtube.kids` (when Kids Mode active) are **NEVER** blocked.
2. **Kids Safety & Parent Schedules (`kids` active or Parent Bedtime/School-Time schedule active):** Highest enforceable policy tier. Cannot be bypassed by adult Focus modes, expired rewards, or ordinary overrides. Opening regular YouTube / YouTube web triggers `KIDS_YOUTUBE_REDIRECT`. Temporary bypasses require Parent PIN / Biometric approval (`kidsExceptionUntilByPkg`).
3. **Active Parent-Approved Temporary Exception:** Allows specific Kids-approved app temporarily until expiry timestamp.
4. **Per-Package Emergency Bypass (60s):** Applies to adult modes, schedules, and limits so users are never permanently locked out of urgent tools.
5. **Active Focus / Timed Mode (`activeModeState`):** Monotonic `FocusClock` (with post-reboot wall-clock fallback) + strict commitment + allowlist/blocklist + content filters + YouTube Study + Safe Browsing.
6. **Concurrent Scheduled Modes (Conflict Resolution):** Merges all scheduled modes active at `now`:
   - If any active mode is Allowlist-only (`allowlistMode`), allowed apps must satisfy intersection with active allowlists unless explicitly exempt by Kids safety rules.
   - Blocklists, Shorts/Reels filters, Safe Browsing, and blocked domains **union** cleanly (`strictest_wins`).
   - Lowest positive time limit or launch-count limit wins across overlapping active modes.
7. **Daily Usage & Daily Launch-Count Limits:** Enforces per-app minute caps and max daily app opens (`UsageTracker.queryTodayUsage`).
8. **Mindful Breathing Pause (5s):** Fires before impulsive app opens outside hard blocks.

---

## 4. Database Schema Migration (`v3 -> v4`) in `Store.kt`

Non-destructive `onUpgrade` preserves all existing v1–v3 data while adding:
- `modes`: persistent configs for built-in + custom modes (name, icon, color, category, favorite, pinned, duration, strict, allowlist, block/allow apps CSV, limits map, launch limits map, schedule start/end/days, shorts/reels/safeBrowsing flags, domains, dndSuggested, enabled).
- `active_mode`: single-row active/paused mode persistence for process-death and reboot recovery (`mode_id`, `start_wall`, `start_elapsed`, `duration_ms`, `paused_elapsed`, `accumulated_pause_ms`, `boot_count`, `kind`, `subject`).
- `parent_config`: singleton row storing `age_context`, `kids_mode_active`, `parent_restricted_browser`, `safe_browsing_default`, `youtube_kids_guided`, `school_start`, `school_end`, `school_days`, `bedtime_start`, `bedtime_end`, `bedtime_days`, `failed_attempts`, `lockout_until_elapsed`.
- `youtube_study_rules`: `id`, `kind` (`CHANNEL`, `VIDEO`, `PLAYLIST`), `value`, `label`, `created_at`.
- `chapters`: `id`, `subject`, `title`, `completed`, `target_minutes`.
- `browser_categories`: enabled safe-browsing / study category IDs + allowlist/blocklist mode flag.
