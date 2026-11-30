# Database & Migration Verification Report — FocusUp V2.3.0 (`SQLite v7` & `D1 0003`)

## 1. Android Local SQLite Migrations (`SQLite v5 -> v6 -> v7`)

- **Current Schema Version (`Store.kt`):** `user_version = 7` (upgraded from `v6` in V2.2.0 / commit `718b13c` to persist `mode_preset_state` for versioned preset syncing without overwriting user customizations).
- **Safe Transaction Boundary:** Forward migrations preserve user `tasks`, `sessions`, custom mode edits (e.g., customized duration & excluded packages), custom modes (`custom_*`), and `parent_config` without clearing data or dropping unrelated rows.
- **In-Memory `v5 -> v6 -> v7` DDL Verification:**
  - `PRAGMA user_version` -> `7`
  - `PRAGMA integrity_check` -> `ok`
  - `PRAGMA foreign_key_check` -> `[]` (`0` violations)
  - Preserved synthetic test fixtures: existing `tasks`, `sessions`, custom `study` duration (`45`), `custom_1`, and `parent_config`.
- **Live Physical Device Upgrade (`7925009` SQLite `v6` -> `ec51501` SQLite `v7` via `adb install -r`):**
  - Seeded pre-upgrade `v6` rows: `OpticsChapter` task, customized `Deep Focus Mode` (`50m`), `6` focus sessions, and `1` achievement.
  - Executed `adb install -r app-adfree-debug.apk` (`V2.3.0`, `versionCode = 4`) -> `Success` without uninstalling or clearing data; Accessibility Service stayed bound across upgrade.
  - Post-upgrade live database assertions:
    - `PRAGMA user_version = 7`
    - `PRAGMA integrity_check = ok`
    - `PRAGMA foreign_key_check = []`
    - `mode_preset_state` backfilled **`24`** built-in mode rows (`deep_focus` accurately flagged `customized = 1` preserving its `50m` duration until explicit user **"Reset to recommended defaults"**).
    - `OpticsChapter` task and session records preserved cleanly.
- **JSON Backup Sync (`321a2ef` / `Store.importLocalBackupJson`):**
  - `REPLACE` and `MERGE` backup imports synchronize `mode_preset_state` alongside imported modes so restored pre-V2.3 backups receive accurate preset tracking.
  - Live SAF Export produced `/sdcard/Download/focusup-backup.json` (`schema = 5`, `appearance_mode = "system"`, zero Keystore secrets; temp export file deleted after audit). Note: live SAF Merge restore dialog on Infinix was interrupted by third-party Quick Share UI, so Merge/Replace remains **Unit / Code Verified** (`FU-UNV-01c`).

---

## 2. Preset Versioning Contract (`PresetSyncPolicy.kt` — `PresetAndShieldTest.kt`)

| Scenario | Verified Behavior (`PresetAndShieldTest` `3/3` Passed) |
|---|---|
| **Fresh Install (`v7`)** | Initializes all `24` active built-in modes at `CURRENT_MODE_PRESET_VERSION` (`0` spurious update banners); ignores `custom_*` user modes and `group_study`. |
| **Upgraded Legacy DB (`v5/v6 -> v7`)** | `PresetSyncEngine.deriveStateForLegacyMigration` detects customized duration/strict/apps, marks `customized = true`, surfaces new recommended packages (e.g., `com.dts.freefiremax`, `com.ludo.king`, `com.JindoBlu.FourPlayers` in `Gaming Detox`). |
| **Accept Preset Update** | Adds new recommended packages & default limits while keeping custom duration (`95m`), `strictMode = true`, and user-added packages intact; repeated update scans return empty. |
| **Explicit App Removal & Declined Prompt** | Manual removal adds package to `excludedApps` (not re-added by future preset versions); user decline records `dismissedVersion` until a higher version ships. |
| **Reset to Recommended Defaults** | Verified live on Infinix (`v230_device/11i_deep_after_reset.png`): restored `Deep Focus Mode` `50 min -> 90 min · Strict`. |

---

## 3. Cloudflare D1 Migrations (`backend/migrations/`)

- `0001_init.sql` & `0002_hardening.sql` remain untouched (forward-only migration discipline).
- `0003_duration_contract.sql` rebuilds `spends` & `refunds` (`CHECK(minutes BETWEEN 1 AND 720)`) and recreates `spend_debit` / `refund_credit` triggers after copy.
- Verified locally via **`node --test backend/test/*.test.mjs`** (`10/10` passed). Live Cloudflare D1 execution remains blocked pending owner account & `wrangler.toml` setup (`FU-EXT-01`).
