# Database, Migration & Backup Verification Report — **MindWillow** (`SQLite v9` & `D1 0003`)

> **Preservation Guarantee:** Preserves `"stillfocus.db"` (`SQLiteOpenHelper` schema **`user_version = 9`**, WAL enabled, foreign-key constraints enabled) and JSON backup **`schema = 6`** (`LocalBackupCodec`) so all existing physical-device user histories, subjects, modes, and credentials migrate seamlessly without wipe or schema breakage.

---

## 1. Local Android SQLite Architecture (`stillfocus.db`, `v1 -> v9`)

### Complete Schema Inventory (`18` Tables)
- **Legacy / Core Tables (`v1–v3`):**
  - `sessions` *(with `UNIQUE INDEX single_active` enforcing at most 1 unfinished row, extended at `v8` with `intention`)*
  - `rules`, `plans`, `tasks` *(extended at `v8` with `source_rule_id`)*, `subjects`, `exams`, `pending_spends`, `usage_daily`, `unlocked_achievements`
- **Multi-Mode & Study Tables (`v4–v7`):**
  - `modes` *(extended at `v9` with `display_order`)*, `active_mode` *(extended at `v6` with `strict`, `v8` with `intention`, `v9` with `session_label`)*
  - `parent_config` *(singleton row id=1)*, `youtube_study_rules` *(extended at `v8` with `subject_tag`, `favorite`, `last_opened_at`, `note`)*
  - `chapters`, `browser_categories`, `mode_preset_state` *(added at `v7` for non-destructive preset sync)*
- **V8 Study & Analytics Tables (`createV8Tables`):**
  - `study_preferences`, `session_templates`, `block_events`

### Non-Destructive Recovery Fixes Implemented (`Store.kt`)
1. **Atomic Row Closing (`closeActiveRowsLocked`):** Wrapped active-mode cleanup and `sessions` updates inside `writableDatabase.transaction` so process death cannot leave half-closed active rows.
2. **Synchronized Async Mutations:** Synchronized every `ioScope` SQLite mutation (`deleteCustomModeAsync`, `deleteYouTubeItemAsync`, `updateYouTubeItemMetaAsync`, `markYouTubeItemOpenedAsync`, chapter/category/template/study-prefs writes) against concurrent foreground reads/writes.
3. **Permanent 24-Mode Order Preservation (`display_order` + `upsertModePreservingOrderLocked`):** Stops `CONFLICT_REPLACE` from bumping edited modes to the bottom row; migrates legacy `custom_*` rows cleanly above `1000` and preserves canonical `ModeCatalog.defaultOrderFor` indices.
4. **30-Day Usage History Backfill:** Fixed backfill range loop (`daysAgo in 1L..29L`) so full 30-day usage aggregates accurately without dropping day 29.
5. **Single Snapshot Emit Discipline:** Eliminated redundant double `emitSnapshot()` emissions during timer/mode starts and clean expirations (`reconcileExpiredQuietLocked`).

---

## 2. Safeguarded Local JSON Backup & Restore (`schema = 6`, [LocalBackupCodec.kt](../core/src/main/kotlin/com/stillfocus/core/LocalBackupCodec.kt))

- **Shared Production Codec (`core` + `app`):** Uses identical production encode/preview/parse code paths between Android `Store.kt` and JVM unit tests (`MAX_BACKUP_CHARS = 2_000_000`).
- **Complete Security & Lockout Guards (`Store.importLocalBackupJson`):**
  - Rejects backups containing forbidden Keystore/secret keys (`LocalBackupCodec.containsForbiddenSecrets`: `install_token`, `pinHash`, `recoveryCode`, `enc_token_v1`, `keystore`, `secret`, etc.).
  - Never exports Keystore secrets, Parent PIN hashes, or offline recovery hashes.
  - Refuses backup restore whenever `studyRulesLocked()` / Kids / School / Bedtime / Strict lock applies unless authenticated.
  - On `BackupImportMode.REPLACE`, cleanly clears orphaned `mode_preset_state` alongside replaced modes and safely resets subjects cleanly (`MERGE` preserves existing active mode/parent School & Bedtime windows without silently activating Kids Mode or biometrics).
  - Parses human display tokens (`"Physics"` -> `StudyCategory.PHYSICS`) safely via `parseStudyCategoryToken` and remaps `sourceRuleId` to avoid stale ID drift.

---

## 3. Cloudflare D1 Migrations (`backend/migrations/`, `node --test: 12/12 PASS`)

- **`0001_init.sql`:** Core `installs`, `purchases`, `claims`, `rewards` (`claim_id UNIQUE`, `+60` trigger), `spends` (`PRIMARY KEY(install_id, id)`).
- **`0002_hardening.sql`:** `checked_at`/`status`/`rebind_count` purchase columns, idempotent `refunds` credit trigger, `rate_limits` counter table.
- **`0003_duration_contract.sql`:** Forward-only table rebuild expanding `spends` and `refunds` `CHECK(minutes BETWEEN 1 AND 720)` bounds to match UI `720m` sessions cleanly while preserving existing balances and triggers.
- **Verified:** `node --test backend\test\*.test.mjs` -> **`12 / 12` PASSED** (`0` failures, `0` skipped), covering D1 migration integrity, atomic rate limits, concurrent spends, SSV ECDSA, IP `/ssv` rate-limiting, and strict `413`/`400` payload validation.
