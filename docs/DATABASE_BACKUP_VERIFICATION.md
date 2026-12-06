# Database, Migration & Backup Verification Report — **MindWillow** (`SQLite v10` & `D1 0003`)

> **Preservation Guarantee:** Non-destructively upgrades `"stillfocus.db"` from `v9` to **`user_version = 10`** (`WAL` enabled, `setForeignKeyConstraintsEnabled(true)`, zero `fallbackToDestructiveMigration`) and maintains JSON backup **`schema = 6`** (`LocalBackupCodec`) so all existing physical-device sessions, custom mode order (`display_order`), subjects, tasks, chapters, exams, schedules, garden plants, settings, and Keystore credentials migrate cleanly without wipe or breakage.

---

## 1. Local Android SQLite Architecture (`stillfocus.db`, `v1 -> v10`)

### Complete Schema Inventory (`19` App Tables + `sqlite_sequence` = `20` SQLite Objects)
- **Legacy / Core Tables (`v1–v3`):**
  - `sessions` *(partial `UNIQUE INDEX single_active ON sessions((1)) WHERE finished IS NULL`; `v8` `intention`; `v10` partial covering index `idx_sessions_finished_start ON sessions(start DESC) WHERE finished IS NOT NULL`)*
  - `rules`, `plans`, `tasks` *(extended at `v8` with `source_rule_id`; `v10` `idx_tasks_subject ON tasks(subject, title)` + `idx_tasks_source_rule ON tasks(source_rule_id)`)*, `subjects`, `exams` *(`v10` `idx_exams_subject_date ON exams(subject, exam_date)`)*, `pending_spends`, `usage_daily`, `unlocked_achievements`
- **Multi-Mode & Study Tables (`v4–v7`):**
  - `modes` *(extended at `v9` with `display_order`)*, `active_mode` *(extended at `v6` with `strict`, `v8` with `intention`, `v9` with `session_label`)*
  - `parent_config` *(singleton row id=1)*, `youtube_study_rules` *(extended at `v8` with `subject_tag`, `favorite`, `last_opened_at`, `note`; `v10` `idx_yt_rules_kind_val ON youtube_study_rules(kind, value)`)*
  - `chapters` *(`v10` `idx_chapters_subject ON chapters(subject, title)`)*, `browser_categories`, `mode_preset_state` *(added at `v7` for non-destructive preset sync)*
- **V8 Study & Analytics Tables (`createV8Tables`):**
  - `study_preferences`, `session_templates`, `block_events` *(`v10` `idx_block_events_ts ON block_events(ts DESC)`)*

### `v9 -> v10` Migration Verification Boundary
- **Verified in C-SQLite (`3.50.4`) against exact `Store.kt` `v1..v9` + `createV10Indexes` DDL (`scratch/verify_db_v10_migration.py`):**
  - Synthetic `v9` database seeded across all active tables (`sessions`, `modes` + `display_order`, `rules`, `plans`, `tasks`, `subjects`, `chapters`, `exams`, `youtube_study_rules`, `session_templates`, `block_events`, `unlocked_achievements`, `parent_config`) migrated cleanly in a transaction (`PRAGMA user_version = 10`, `PRAGMA foreign_key_check = []`).
  - Verified forced SQL error inside `BEGIN IMMEDIATE` rolls back atomically with zero leaked indexes; verified second startup runs `CREATE INDEX IF NOT EXISTS` idempotently; verified `single_active` partial index blocks duplicate open sessions.
  - Verified SQLite `EXPLAIN QUERY PLAN` hits **all 7 new `v10` indexes** directly with zero `TEMP B-TREE` sorts (`idx_sessions_finished_start`, `idx_block_events_ts`, `idx_yt_rules_kind_val`, `idx_tasks_subject`, `idx_tasks_source_rule`, `idx_chapters_subject`, `idx_exams_subject_date`).
- **Pending Device Context (`OWNER_MANUAL_ACCEPTANCE_PENDING`):** Neither Robolectric nor an Android emulator was available locally (`NO_EMULATOR`), and physical-device ADB testing was stopped per handover policy; running `StillFocusDb.onUpgrade(v9 -> v10)` on real Android `SQLiteOpenHelper` awaits [OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md) `MAN-A02`.

### Non-Destructive Concurrency & Lifecycle Hardening (`Store.kt`)
1. **Atomic Row Closing (`closeActiveRowsLocked`):** Wrapped active-mode cleanup and `sessions` updates inside `writableDatabase.transaction` so process death cannot leave half-closed active rows.
2. **Kids Expiry `0L` Sentinel & Legacy Self-Heal (`applyCompletionOutcomeLocked`):** Kids Mode expirations without open Focus rows pass `0L` (never `startWall`), and legacy poisoned `last_completed_session_id >= 1e12` heals immediately to `0L`.
3. **Synchronized Async Mutations & `studyRulesLocked()`:** Synchronized every `ioScope` SQLite mutation (`deleteCustomModeAsync`, `deleteYouTubeItemAsync` clearing `tasks.source_rule_id = 0` inside transaction, `setPrefBooleanAsync`, `toggleModeFavoriteAsync`, etc.) and switched `studyRulesLocked()` to live SQLite query.
4. **Permanent 24-Mode Order Preservation (`display_order` + `upsertModePreservingOrderLocked`) & Bounded Nonces:** Preserves canonical order without `CONFLICT_REPLACE`, and bounds `consumedStrictProofNonces` (`prefs["consumed_strict_nonces"]`) strictly at `16` entries.

---

## 2. Safeguarded Local JSON Backup & Restore (`schema = 6`, [LocalBackupCodec.kt](../core/src/main/kotlin/com/stillfocus/core/LocalBackupCodec.kt))

- **Shared Production Codec (`core` + `app`):** Uses identical production encode/preview/parse code paths between Android `Store.kt` and JVM unit tests (`MAX_BACKUP_CHARS = 2_000_000`, `MAX_JSON_DEPTH = 32` preventing deeply nested DoS, streaming char cap in `MoreScreen`).
- **Complete Security & Lockout Guards (`Store.importLocalBackupJson` & `MoreScreen.kt`):**
  - Rejects backups containing forbidden Keystore/secret keys (`LocalBackupCodec.containsForbiddenSecrets`: `install_token`, `pinHash`, `recoveryCode`, `enc_token_v1`, `fallback_token_v1`, `enc_parent_pin_hash_v1`, `enc_parent_pin_rec_v1`, `enc_sub_until_v1`, `enc_pending_delete_v1`, `keystore`, `secret`).
  - Never exports Keystore secrets, Parent PIN hashes, or offline recovery hashes.
  - Refuses backup restore whenever `studyRulesLocked()` / Kids / School / Bedtime / Strict lock applies, and requires Caregiver PIN confirmation before both `applyParentConfig` and `BackupImportMode.REPLACE` whenever a Caregiver PIN is set.
  - On `BackupImportMode.REPLACE`, cleanly clears orphaned `mode_preset_state` alongside replaced modes and safely resets subjects cleanly; on `MERGE`, preserves existing active mode, custom mode schedules, and Kids safety flags without widening permissions or activating Kids Mode silently, and commits `prefs.edit(commit = true)` synchronously before `emitSnapshot()` (propagating `appearanceMode`/`goalMinutes` cleanly to `MainActivity` via `LaunchedEffect(snap.revision)`).
  - Parses human display tokens (`"Physics"` -> `StudyCategory.PHYSICS`) safely via `parseStudyCategoryToken` and remaps `sourceRuleId` to avoid stale ID drift (`resolveTaskRuleId` returning `0L` for missing targets).

---

## 3. Cloudflare D1 Migrations (`backend/migrations/`, `node --test: 14/14 PASS`)

- **`0001_init.sql`:** Core `installs`, `purchases`, `claims`, `rewards` (`claim_id UNIQUE`, `+60` trigger), `spends` (`PRIMARY KEY(install_id, id)`).
- **`0002_hardening.sql`:** `checked_at`/`status`/`rebind_count` purchase columns, idempotent `refunds` credit trigger, `rate_limits` counter table.
- **`0003_duration_contract.sql`:** Forward-only table rebuild expanding `spends` and `refunds` `CHECK(minutes BETWEEN 1 AND 720)` bounds to match UI `720m` sessions cleanly while preserving existing balances and triggers.
- **Verified:** `node --test backend\test\*.test.mjs` -> **`14 / 14` PASSED** (`0` failures, `0` skipped), covering D1 migration integrity, atomic rate limits, concurrent `/spend` contention, concurrent `/purchase` restore transfer bounds, Play outage tolerance during `/spend`, `409` duration mismatch, SSV ECDSA, IP `/ssv` rate-limiting, `/delete` full rate-limit purge, and strict `413`/`400` payload validation.
