# Database, Persistence & Backup Audit — FocusUp V2.1 (`777a9a6`)

**Sources Audited:** `Store.kt` (`1-400, 451-654, 730-810, 1055-1120, 1651-2050`), `SecureVault.kt`, `Monetization.kt:599-651`, `MoreScreen.kt:611-647`, `ModeEngine.kt`, `backend/migrations/0001_init.sql` & `0002_hardening.sql`.
**On-Device Evidence:** Upgrade install `adb install -r` (`versionCode 1 -> 2`), `run-as com.stillfocus.app ls /shared_prefs`, `dumpsys meminfo com.stillfocus.app`.

---

## 1. Local SQLite Architecture Assessment (Strong Core)

- **Engine Configuration:** Schema **v5** running SQLite `WAL` (Write-Ahead Logging) with `setForeignKeyConstraintsEnabled(true)` (`Store.kt:233-376`).
- **Schema Coverage (15 Core Tables Observed):** `sessions` (with partial unique index `single_active` enforcing at most one active running session), `rules`, `plans`, `tasks`, `subjects`, `exams`, `pending_spends`, `usage_daily`, `unlocked_achievements`, `modes`, `active_mode`, `parent_config`, `youtube_study_rules`, `chapters`, and `browser_categories`.
- **Upgrade Preservation Test (PASS):** Upgrading in-place (`adb install -r`) from prior user build `versionCode = 1` to V2.1 `versionCode = 2` (`777a9a6`) preserved:
  - `stillfocus.db` (`143,360 B -> 147,456 B`) with existing tasks/sessions/rules intact (`08_insights_overview.png` showed user's prior `35h 16m`, `2 sessions · 8m`).
  - `settings.xml` and `stillfocus_vault.xml` completely intact.
- **Test Coverage:** Core persistence/business policy logic covered cleanly by `RulesTest` (`7/7`), `ModeAndSafetyTest` (`6/6`), and `AppLogicTest` (`11/11`).

---

## 2. Backup, Import & Deletion Audit

### 2.1 Local JSON Backup Export / Import (Code-Audited)
- Export format uses `schema 5` JSON and intentionally **excludes Keystore secrets / Parent PIN / recovery secrets**, preserving offline data portability cleanly.
- `importLocalBackupJson` safely enforces a **`<= 2 MB` size limit**, supports **MERGE** and **REPLACE** strategies, and requires Parent PIN verification whenever `applyParentConfig` is active.
- **Limitation (`FU-UNV-01`):** End-to-end document picker UI export/re-import roundtrip on Android 16 SAF was code-audited rather than executed live in Stage A.

### 2.2 Critical Data Lifecycle Bugs
1. **`FU-011` (P1) — Offline Local Data Deletion Blocked by Remote Gate:**
   - `MoreScreen.kt:640-647` writes `if (money.deleteRemote()) { store.clear() }` (`Monetization.kt:625-651`).
   - Whenever production `API_URL` is configured and the user is offline or Cloudflare fails, **FocusUp refuses to delete the user's local SQLite database, preferences, and vault**! Users must always be able to wipe local device data offline cleanly.
2. **`FU-026` (P1) — Unnormalized Mode Domains & Recovery Write Race:**
   - `ModesScreen.kt:962` persists `domainsText.split(',')` verbatim without `normalizeDomainRule()`, polluting `modes` rows with unmatchable full URLs (`https://.../`).
   - `Monetization.kt:604-606` runs `vault.replaceToken(normalized)` inside a fire-and-forget `Dispatchers.IO` coroutine while immediately returning `true` to `MoreScreen.kt:614`, which calls `onRestartActivity()` (`recreate()`) — racing persistence against activity restart.
3. **`FU-002` (P0) — `startModeLocked` Force-Finishes Active Strict Row:**
   - `Store.kt:754-758` inserts the new `active_mode` row after calling `finishActiveModeLocked(complete = false)` without asserting `!isStrictActive()` / confirmed exit, breaking transactional strictness invariants.

---

## 3. Transitive Dependency Database Pollution (`FU-003`) & Server Schema Mismatch (`FU-018`)

- **Spurious On-Device DBs Created Offline:** `meminfo_active_blocking.txt:63-66` proved `play-services-ads` / `WorkManagerInitializer` / `DataTransport` initialized and created **`androidx.work.workdb` (`96 KB`)** and **`com.google.android.datatransport.events` (`56 KB`)** even with `adult = false` and zero ads displayed.
- **Local vs Server Schema Constraint Mismatch (`FU-018`):** Local `Store.kt:596` and `FocusScreen.kt:593, 659` accept focus durations `1..720` min (`360 min` preset chip), whereas Cloudflare D1 tables in `backend/migrations/0001_init.sql:9` and `0002_hardening.sql:9` enforce **`CHECK(minutes BETWEEN 1 AND 180)`**, rejecting valid >3h sessions on `/spend`.
