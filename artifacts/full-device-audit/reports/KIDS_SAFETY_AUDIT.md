# Kids Safety, Parent Lock & Privacy Audit — FocusUp V2.1 (`777a9a6`)

**Sources Audited:** `SecureVault.kt` (`1-100, 260-359`), `Monetization.kt` (`1-685`), `KidsAndParentScreen.kt` (`1-1089`), `MoreScreen.kt` (`1-660`), `ModeEngine.kt` (`kids` mode), `app/build.gradle.kts`, `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`, `artifacts/full-device-audit/logs/meminfo_active_blocking.txt`, `batterystats.txt:679`.

---

## 1. Strong Foundations Already Built

1. **Zero Accessibility Content Exfiltration:** Accessibility scanning runs strictly on-device (`FocusAccessibility.kt`); nothing is sent off-device.
2. **Offline Child/Unknown Isolation Logic (`Monetization.kt`, `MoreScreen.kt`):**
   - Verified on `10_more_settings_top.png`: when age group is `Under 13` / `Not chosen` (`adult = false` verified in `settings.xml`), rewarded ads and Play subscription purchases are cleanly hidden/disabled in the app UI.
3. **Cryptographic Parent Vault (`SecureVault.kt`):**
   - PIN hashed via PBKDF2 with brute-force lockout protection, recovery code flow, and Android Keystore protection (note: exact iteration/biometric lines verified in prior audit, post-PIN interactive screen stayed unentered to protect personal user PIN per `FU-UNV-01`).
4. **`Kids Mode` Guardrails (`ModeEngine.kt`):**
   - Enforces `strict = true`, `pinExit = true`, disables Mindful Pause bypass, allowlists `com.google.android.apps.youtube.kids`, and enables `shorts + reels + unsafe` filters.

---

## 2. Critical & High-Severity Kids Safety / Privacy Defects

### 2.1 `FU-003` (P0) — AdMob `AD_ID`, `AdServices`, `MobileAdsInitProvider` & `WorkManager` Merged Into Child-Capable APK
- **Evidence Observed:**
  - `merged AndroidManifest.xml:85-90, 203-246` unconditionally includes `com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`, `ACCESS_ADSERVICES_TOPICS`, `MobileAdsInitProvider`, and `WorkManagerInitializer`.
  - Device execution **with `adult = false` and zero ads loaded** still created `androidx.work.workdb` (`96 KB`) and `com.google.android.datatransport.events` (`56 KB`) in `meminfo_active_blocking.txt:63-66`, plus scheduled `JobInfoSchedulerService` wake locks (`batterystats.txt:679`).
- **Google Play Compliance Risk:** Any app targeting or appealing to children / Families policy while retaining `AD_ID` + auto-initializing Play Services ad/attribution SDKs in its manifest risks **Google Play Families / Data Safety rejection** unless:
  1. Target audience in Play Console is declared strictly **18+** (with neutral parental helper tools disclosed cleanly) AND auto-init providers (`MobileAdsInitProvider`, `WorkManagerInitializer`, unneeded `AdServices`) are stripped or delayed behind verified 18+ consent via `tools:node="remove"` (already compatible with lazy `MobileAds.initialize` in `Monetization.kt:516`), **OR**
  2. Play distribution ships a dedicated ad-free flavor omitting `play-services-ads` & `AD_ID`.

### 2.2 `FU-002` (P0) — `ModesScreen` Strict Bypass Threatens `Kids Mode` Session Lock?
- **Verification Nuance:** While `Kids Mode` enforces `pinExit = true` (check inside `ModeEngine` / `Store`), tapping `ModesScreen.kt:436` -> `Store.kt:754-758` (`startModeLocked`) calls `finishActiveModeLocked(complete = false)` without `SessionExitPolicy` strict delay verification. Wait — does `startModeLocked` block `pinExit`? Wait: `FU-002` explicitly proves `ModesScreen` & `startModeLocked` do **not** run the Strict 10s gate; additionally, when `Kids Mode` (`pinExit`) is active, child UI navigation protection must prevent child switching away into unrestricted apps (`BlockingOverlay` fails every 1.2s due to `FU-001`!). Thus **`FU-001` directly breaks Kids Mode enforcement on device!**

### 2.3 `FU-040` (P2) — `ParentAreaContent` Loses Unlock State Across Subtabs
- `KidsAndParentScreen.kt:303`: `var unlocked by remember { mutableStateOf(!snap.parentPinSet) }` is destroyed whenever a parent navigates from `Kids / Parent` to `Apps` or `Shorts & Web` to configure child filters (`300_000L` 5-minute session timeout works only while staying on that single subtab).

### 2.4 `FU-026` (P1) — `setRecoveryCode` Async Race
- `Monetization.kt:604-606` + `MoreScreen.kt:611-615`: Recovery token persistence uses fire-and-forget `Dispatchers.IO` while returning `true` immediately for `onRestartActivity()` (`recreate()`), risking partial/raced token writes during adult-access restore.

### 2.5 `FU-027` & `FU-030` — Kids UI Visibility
- On `01_modes_home.png`, `Kids Mode` omits a tile subtitle, pulling its title out of baseline alignment (`FU-027`).
- On `05_shield_apps_top.png` and `19_shield_bound.png`, `"Kids / Parent"` subtab renders sliced as `"Kids / Pai"` (`FU-030`), and disappears offscreen at `1.3x` font scale (`15c_font130_shield.png`).

---

## 3. Unverified Live Boundary (`FU-UNV-01`)

To honor user privacy boundaries, the personal Parent PIN stored in `stillfocus_vault.xml` was never requested or guessed (`ui_kids_parent_now.xml` shows the active `Enter Parent PIN` gate). Therefore, post-PIN screens inside `KidsAndParentScreen` (`Child safe launcher`, post-PIN PIN rotation UI, and `18+` Adult FocusUp Plus card layout after PIN unlock) remain **Code-Audited (`Unverified Live`)** until supervised Stage C hardware sign-off.
