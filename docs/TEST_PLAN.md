# Test Plan — **MindWillow** Launch Candidate (`com.stillfocus.app`)

## 1. Automated Local Suite Gate (`READY` — Observed on `2026-12-06`)

```powershell
# 1. Pure-Kotlin policy engine + both Android flavors + Android Lint (JDK 17)
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug --max-workers=2 --console=plain

# 2. Release R8 APK/AAB, Isolated QA APK & Debug APKs
.\gradlew.bat :app:assembleAdfreeDebug :app:assembleAdfreeQa :app:assembleAdfreeRelease :app:bundleAdfreeRelease :app:assembleMonetizedDebug --max-workers=2 --console=plain

# 3. Verify fail-closed monetizedRelease gate (expected exit code 1 without prod URL/IDs)
.\gradlew.bat :app:assembleMonetizedRelease --console=plain

# 4. Cloudflare Worker D1 + payload/SSV security tests
node --test backend\test\*.test.mjs
```

- **Latest Verified Local Baseline (`2026-12-06`, Frozen Code Commit `b914825`):**
  - `:core:test`: **`70 / 70` PASSED** (`0` fail, `0` skipped)
  - `:app:testAdfreeDebugUnitTest`: **`29 / 29` PASSED** (`0` fail, `0` skipped)
  - `:app:testMonetizedDebugUnitTest`: **`29 / 29` PASSED** (`0` fail, `0` skipped)
  - `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug`: **`0` errors · `12` warnings** each
  - `node --test backend\test\*.test.mjs`: **`14 / 14` PASSED** (`0` fail, `0` skipped)
  - SQLite `3.50.4` `v9 -> v10` DDL Migration Script: **`7/7` `EXPLAIN QUERY PLAN` index checks + rollback + idempotency PASSED** (`SQLiteOpenHelper` device runtime remains manual)

---

## 2. Physical Hardware Acceptance Gate (`OWNER_MANUAL_ACCEPTANCE_PENDING`)

Post-audit hardening fixes (`4afb1ef..b914825`) must be verified personally by the owner on physical hardware (`Infinix NOTE 50X 5G`, Android 16, `720×1600`). Keep primary `com.stillfocus.app` data intact via `adb install -r`; install `app\build\outputs\apk\adfree\qa\app-adfree-qa.apk` (`com.stillfocus.app.qa`) for destructive PIN/Kids reset scenarios.

Follow the complete workbook in **[docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md)** (**Sections A–K**):
- **Section A:** In-place upgrade, **MindWillow** identity, `v10` DB & Vault preservation, Restricted Settings / Accessibility disclosure flow.
- **Section B (`310` Launches):** `30` launches each across `FourPlayers`, `Amazon`, `YouTube`, `Instagram`, `Snapchat`, `Chrome`, `Brave` (ordinary switches + optional `device-gate.ps1 -Scenario ReopenStress` video check) + `100` mixed transitions (Shade, Rotation, Split-Screen), plus optional `FocusNotificationService` alert suppression vs call/alarm retention.
- **Section C:** `30m` timer lock, `1h` background stability, `3h` XOS memory-reclaim recovery UI.
- **Section D:** Empty YT Study fail-closed check, `@khanacademy` playback vs Home/Shorts/Comments/`@MrBeast`, strict edit locks.
- **Section E:** Caregiver PIN (on isolated `.qa` `MindWillow QA`), `BIOMETRIC_STRONG`, offline recovery ack, YouTube Kids redirect, interactive offline Breathing/Quiz/Reader/Sketch modules.
- **Section F:** Individual live verification of all **`24` built-in modes** (`study`..`screen_reduction`), `4-step Custom Mode Builder`, & `group_study` Future Preview lock.
- **Section G–I:** Botanical Arch branding, all `10` plant species progression (incl. *Small Oak* & *Peace Lily*), all `8` soundscapes + Volume slider + Preview, `Simple View` (`easy_mode`), `200%` font scale, Hindi (`हिन्दी`), Landscape, Widget, Quick Tile, Floating Pill, `Reboot`, SAF `schema = 6` JSON backup, sanitized diagnostics copy, TalkBack, and `am start -W` / `gfxinfo` / `meminfo`.
- **Section J:** Sandbox Billing, UMP, Rewarded SSV (`+60m`), and crash spend recovery on `monetized` only after [PRODUCTION_CONFIGURATION_GUIDE.md](PRODUCTION_CONFIGURATION_GUIDE.md).
