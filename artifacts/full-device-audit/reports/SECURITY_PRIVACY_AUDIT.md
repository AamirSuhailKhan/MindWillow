# Security & Privacy Audit — FocusUp V2.1 (`777a9a6`)

**Audit Targets:** Android client (`AndroidManifest.xml`, merged manifest, `SecureVault.kt`, `FocusAccessibility.kt`, `Store.kt`, `Monetization.kt`, `MoreScreen.kt`, `app/build.gradle.kts`), Cloudflare Worker (`backend/src/index.mjs`, `security.mjs`, `migrations/`), and hardware runtime (`meminfo`, `batterystats`, `appops`, `apksigner`).

---

## 1. Verified Security Strengths

1. **Strict On-Device Accessibility Processing:** `FocusAccessibility.kt` evaluates foreground packages, Shorts/Reels UI IDs, and browser `url_bar` hosts locally on-device with zero off-device transmission of accessibility nodes or visited URLs.
2. **Cryptographic Parent Lock (`SecureVault.kt`):** Parent PIN & recovery secrets live inside `stillfocus_vault.xml` backed by Android Keystore & PBKDF2 hashing with brute-force backoff lockout; local JSON backup (`Store.kt` schema 5) explicitly strips secrets before export.
3. **Production Build Fails Closed (`app/build.gradle.kts:67-89`):** `checkProductionConfig` aborts release packaging if placeholder AdMob IDs or blank `API_URL` remain.
4. **Hardened Auth & HMAC Helpers Verified (`backend/`):** `node --test backend/test/*.test.mjs` passed **7/7** tests cleanly (`282.36ms`), exercising backend HMAC/token/signature logic (`security.mjs`).

---

## 2. Critical & High-Severity Security / Privacy Findings

| ID | Severity | Vulnerability / Gap | Impact & Fix |
|---|---|---|---|
| `FU-001` | **P0** | **Enforcement Bypass via 1.2s Overlay Self-Destruct (`FocusAccessibility.kt:251-259, 727-734`)** | Every block (`App`, `YouTube Shorts`, `Chrome`, `Brave`) flashes off for ~200 ms every ~1s, enabling trivial tap-through bypass of Kids Mode, App Blocks, Domain Blocks, and 5s Mindful Pause. Fix overlay focus/window-tracking state immediately. |
| `FU-002` | **P0** | **0-Second Strict Mode Bypass (`Store.kt:754-758`, `ModesScreen.kt:436`)** | Activating any mode from `Modes` silently kills an active Strict Commitment session (`complete = false`) without the 10s `SessionExitPolicy` check. Enforce `isStrictActive()` confirmation in both UI & `Store.startModeLocked`. |
| `FU-003` | **P0** | **Unauthorized Ad-SDK Manifest Footprint & Wake-Lock DBs (`merged AndroidManifest.xml:85-90, 203-246`)** | `AD_ID`, `ACCESS_ADSERVICES_*`, `MobileAdsInitProvider`, and `WorkManagerInitializer` initialize automatically offline even when `adult = false`, creating `workdb` (`96 KB`), `datatransport.events` (`56 KB`), and `JobInfoSchedulerService` wake-locks. Strip auto-init providers / restrict Ad-ID by target audience or build flavor. |
| `FU-011` | **P1** | **Remote Failure Traps Local Sensitive Data (`MoreScreen.kt:640-647`)** | `if (money.deleteRemote()) { store.clear() }` blocks users from erasing local SQLite history and Parent Vault whenever `API_URL` is configured offline/unreachable. Always permit local wipe independently. |
| `FU-016` | **P1** | **Browser Allowlist Fail-Open (`ModeEngine.kt:888-908`)** | When Chrome/Brave scrolls and hides `url_bar` (or `url_bar` sits past `180` scanned nodes) and 15s cache expires, `detectedBrowserHost == null` turns off `allowlistMode`, bypassing `Browser Study Mode`. |
| `FU-013` / `FU-014` | **P1** | **Partial Content Filter Bypasses** | Play Store Instagram Reels deep link bypassed `INSTAGRAM_REEL_IDS`; empty YouTube allowlist allows all regular videos (`approvedItems.isEmpty() -> null`) and `4+`-char substring matches in `ytSnippet` permit weak keyword leaks. |
| `FU-024` | **P1** | **Missing Rate Limit on `POST /spend/status` (`backend/src/index.mjs:271-288`)** | Unlike `/state`, `/claim`, `/spend`, `/refund`, `/purchase`, `/delete`, `/spend/status` runs 2 D1 queries + `state()` (including Play subscription refresh lookups!) with zero `checkRateLimit()`. |
| `FU-026` | **P1** | **Recovery Token Async Race (`Monetization.kt:604-606`)** | `vault.replaceToken()` launches async IO after returning `true` for immediate `onRestartActivity()`, risking lost/partial token restoration. |
| `FU-040` | **P2** | **Unnecessary Repeated Parent PIN Exposure (`KidsAndParentScreen.kt:303`)** | Relocks on subtab swap, pushing parents to re-enter their PIN repeatedly across subtabs in view of others nearby. |

---

## 3. Signing & Supply Chain Baseline

- Current APK (`app-debug.apk`, `25,241,380 B`) is signed `v2` with **`CN=Android Debug`** (SHA-256 `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`) — strictly for local testing (`FU-EXT-02`).
- Zero secrets or private keys were observed checked into git (`wrangler.toml.example`, `app-ads.txt.example`, `AGENTS.md` compliance confirmed).
