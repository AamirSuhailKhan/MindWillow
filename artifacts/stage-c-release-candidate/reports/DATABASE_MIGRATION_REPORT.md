# Database Migration & Persistence Report — FocusUp V2.2 Release Candidate

**SQLite Engine:** Native `SQLiteOpenHelper` in WAL mode (`setWriteAheadLoggingEnabled(true)`) with foreign keys enabled (`onConfigure`).

---

## 1. Android Schema Progression (`v1 -> v6` Non-Destructive)

| Version | Migration Highlights | Data Preservation Safeguard |
|---|---|---|
| `v1 -> v2 -> v3 -> v4` | Added `modes`, `active_mode`, `parent_config`, `youtube_study_rules`, `chapters`, `browser_categories`, `pending_spends`, `usage_daily`, `unlocked_achievements` | Additive `CREATE TABLE IF NOT EXISTS` & safe column checks preserving baseline `sessions`, `rules`, `plans`, `tasks`, `subjects`, `exams` |
| `v4 -> v5` | Performance indexes & schema refinements | Additive index creation |
| `v5 -> v6` (Stage C M2) | Added persistent `strict` (`INTEGER NOT NULL DEFAULT 0`) on `active_mode` + `prefs` `last_completed_session_id` idempotency marker (`M4`) | Safe `ALTER TABLE` guarded with column-existence inspection + default values; zero table drops |

---

## 2. Backend D1 Schema (`0001 -> 0002 -> 0003`)

- **`0003_duration_contract.sql`:**
  - Executes cleanly on top of populated `accounts`, `claims`, `spends`, `refunds` D1 databases.
  - Copies rows before attaching `spend_debit` and `refund_credit` triggers so historical ledger transactions never double-fire.
  - Verified directly via `backend/test/db.test.mjs` (`0003 migration preserves balances without double-triggering and enforces 1..720 bounds`) -> **PASS**.

---

## 3. Backup, Restore & Secure Erasure

- **Local JSON Backup (`Store.kt`, `MoreScreen.kt`):** Exports/imports `subjects`, `tasks`, `chapters`, `exams`, `plans`, custom `modes`, `rules`, `youtube_study_rules`, `history`, and `parent_config` (`MERGE` or `REPLACE` previewed cleanly before applying; Parent PIN/Keystore secrets intentionally **omitted** from JSON).
- **Verified Erasure:** Offline delete immediately clears SQLite & Keystore while encrypting a one-time remote erasure token cleanly under Keystore AES-256-GCM (`FU-011`).
- **Pending Live Check:** Hardware `v5 -> v6` live upgrade over the existing Infinix NOTE 50X 5G install database (`FU-UNV-01`).
