# Test Plan — **MindWillow** Launch Candidate (`com.stillfocus.app`, `aba17d6`)

## 1. Automated Local Suite Gate (`READY` — Observed on `aba17d6`)

```powershell
# 1. Pure-Kotlin policy engine + both Android flavors + Android Lint (JDK 17)
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug --max-workers=2 --console=plain

# 2. Release R8 APK/AAB & Debug APKs
.\gradlew.bat :app:assembleAdfreeDebug :app:assembleAdfreeRelease :app:bundleAdfreeRelease :app:assembleMonetizedDebug --max-workers=2 --console=plain

# 3. Verify fail-closed monetizedRelease gate (expected exit code 1 without prod URL/IDs)
.\gradlew.bat :app:assembleMonetizedRelease --console=plain

# 4. Cloudflare Worker D1 + payload/SSV security tests
node --test backend\test\*.test.mjs
```

- **Latest Verified Local Baseline (`2026-12-05`, `aba17d6`):**
  - `:core:test`: **`63 / 63` PASSED** (`0` fail, `0` skipped)
  - `:app:testAdfreeDebugUnitTest`: **`28 / 28` PASSED** (`0` fail, `0` skipped)
  - `:app:testMonetizedDebugUnitTest`: **`28 / 28` PASSED** (`0` fail, `0` skipped)
  - `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug`: **`0` errors · `12` warnings** each
  - `node --test backend\test\*.test.mjs`: **`12 / 12` PASSED** (`0` fail, `0` skipped)

---

## 2. Physical Hardware Acceptance Gate (`OWNER_MANUAL_ACCEPTANCE_PENDING`)

Post-recovery source fixes (`4afb1ef..aba17d6`) must be verified manually by the owner on physical hardware (`Infinix NOTE 50X 5G`, Android 16, `720×1600`) without wiping existing personal `stillfocus.db` data (`adb install -r`, **never** `pm clear` on primary install).

Follow the complete test workbook in **[docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md)** (**Sections A–J**):
- **Section A:** In-place upgrade, **MindWillow** identity, `v9` DB & Vault preservation, Restricted Settings / Accessibility disclosure flow.
- **Section B (`310` Launches):** `30` launches each across `FourPlayers`, `Amazon`, `YouTube`, `Instagram`, `Snapchat`, `Chrome`, `Brave` (normal UI switches + optional `device-gate.ps1 -Scenario ReopenStress` with video inspection) + `100` mixed transitions (Shade, Rotation, Split-Screen).
- **Section C:** `30m` timer lock, `1h` background stability, `3h` XOS memory-reclaim recovery UI.
- **Section D:** Empty YT Study fail-closed check, `@khanacademy` playback vs Home/Shorts/Comments/`@MrBeast`, strict edit locks.
- **Section E:** Caregiver PIN (on isolated test profile), `BIOMETRIC_STRONG`, offline recovery ack, YouTube Kids redirect, interactive offline Breathing/Quiz/Reader/Sketch modules.
- **Section F:** Individual live verification of all **`24` built-in modes** (`study`..`screen_reduction`) + `group_study` Future Preview lock.
- **Section G–I:** Botanical Arch branding, 8 living plant growth progressions, `200%` font scale, Hindi (`हिन्दी`), Landscape, Widget, Quick Tile, Floating Pill, `AmbientAudio`, `Reboot`, SAF `schema = 6` JSON backup, TalkBack, and `am start -W` / `gfxinfo` / `meminfo`.
- **Section J:** Sandbox Billing, UMP, Rewarded SSV (`+60m`), and crash spend recovery on `monetized` only after [PRODUCTION_CONFIGURATION_GUIDE.md](PRODUCTION_CONFIGURATION_GUIDE.md).
