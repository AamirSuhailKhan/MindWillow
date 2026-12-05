# **MindWillow** (`com.stillfocus.app`) — Consolidated Status, Architecture & Audit Overview (`aba17d6`)

> **Honest Provenance Notice:** Sections 1–2 below reflect exact local builds, tests, lint, backend checks, and SDK inspections verified on **`2026-12-05`** at code commit **`f8d44fd`** (`24` files completed cleanly). Physical hardware verification of the post-`726b4ff` commits (`4afb1ef..f8d44fd`) is classified strictly as **`OWNER_MANUAL_ACCEPTANCE_PENDING`** ([OWNER_MANUAL_ACCEPTANCE_GUIDE.md](OWNER_MANUAL_ACCEPTANCE_GUIDE.md)); historical Infinix NOTE 50X 5G hardware runs from `4499e0e`/`726b4ff` remain separated cleanly in Section 4.

---

## 1. Identity, Architecture & Hard Guardrails

- **Application Identity:** `com.stillfocus.app` (`debug` / `release`) & `com.stillfocus.app.qa` (isolated side-by-side `qa` buildType `MindWillow QA`) · Product Brand **MindWillow** · `versionName = "2.3.0"` · `versionCode = 4` · `minSdk = 26` · `compileSdk = 36` · `targetSdk = 36` · Android SQLite `user_version = 9` (`"stillfocus.db"`, `18` tables) · Caregiver Vault `"stillfocus_vault"` · Backup `schema = 6` · `PLAY_PRODUCT_ID = "stillfocus_monthly"`.
- **Two Product Flavors ([app/build.gradle.kts](../app/build.gradle.kts)):**
  - `adfree` (`isDefault = true`, `ADS_ENABLED = false`): Offline-first core with `0` AdMob, `0` UMP, `0` `AD_ID`, `0` `AdServices`, and `0` `WorkManager` manifest/DEX entries (`app-adfree-release-unsigned.apk` `3.25 MB`, `app-adfree-release.aab` `5.97 MB`, `app-adfree-qa.apk` `19.92 MB`).
  - `monetized` (`ADS_ENABLED = true`): Optional adult `18+` Google Play Billing + UMP rewarded boosts + Cloudflare Worker behind fail-closed `:app:checkProductionConfig`.
- **Complete Technical Reference:** See the 14 consolidated deliverables indexed in **[FINAL_PRE_LAUNCH_VERDICT.md](FINAL_PRE_LAUNCH_VERDICT.md)**.

---

## 2. Exact Latest Local Verification (`2026-12-05`, Code Commit `f8d44fd`)

| Check | Exact Result | Scope / Notes |
|---|---|---|
| `:core:test` | **`66 / 66` PASSED** (`0` fail, `0` skip) | Policy engine (`ModeEngine`), YouTube/Browser (`YouTubeAndBrowser`), Garden (`10` species), `NotificationFilterPolicy`, `Shopping`, Security, WindowEvidence |
| `:app:testAdfreeDebugUnitTest` | **`29 / 29` PASSED** (`0` fail, `0` skip) | `RecoveryRegressionTest`, `Milestone7AppTest` (`872` EN/HI strings / `36` plurals), `StageEVerificationTest`, `AppLogicTest` (`9` `SoundMode` entries) |
| `:app:testMonetizedDebugUnitTest` | **`29 / 29` PASSED** (`0` fail, `0` skip) | Includes `Monetization` recovery & regional pricing string verification |
| `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` | **`0` Errors · `12` Warnings** (Both flavors) | `8` dependency advisories + `2` `mdpi`/`hdpi` `IconLauncherShape` + `2` intentional `FocusAccessibility.kt` RTL `Gravity.LEFT/RIGHT`; `0` `UnusedResources` |
| Build & Release Packaging | **`BUILD SUCCESSFUL in 8m 40s`** | Built `app-adfree-debug.apk` (`21.25 MB`), `app-adfree-qa.apk` (`19.92 MB`), `app-adfree-release-unsigned.apk` (`3.25 MB`, **`84.71%` R8 shrink**), `app-adfree-release.aab` (`5.97 MB`), `app-monetized-debug.apk` (`25.06 MB`); `assembleMonetizedRelease` properly fails closed (`exit 1`) |
| `node --test backend\test\*.test.mjs` | **`12 / 12` PASSED** (`449.7366 ms`) | D1 `0001..0003` (`1..720m`), atomic `checkRateLimit`, `HttpError` `413/400` payload validation, `/ssv` `60/hr` IP rate limit |

---

## 3. Complete Commit Progression (`f023e60..aba17d6`)

1. **`4afb1ef`** — Milestone 1A: `ModeEngine` non-strict adult emergency precedence, `TimedAppBlock` ordering, concurrent `browserAllowlistMode` domain intersection, `parseYouTubeTarget`, Firefox/NTP/unsafe-title prioritization, `extractBrowserHost` whitespace fix.
2. **`55a4c4a`** — Milestone 1B: `!isMainActivityForeground` `recentLaunch` guard, `topApplicationConfirmed` overlay hold, `390ms` Home wakeup, YouTube playlist/`96`-node Litho BFS header walk, split-screen pane area sort & secondary pane rendering, off-main `onServiceConnected()`, collapsed `<=2000ms` intra-app `UsageTracker` transitions.
3. **`c47a7eb`** — Milestone 2: Reactive `AppRuntimeState` shield `StateFlow`s, synchronous `Store.ensureLoadedLocked()` across receivers/Quick Tile/Widget, single widget broadcast sync, race-free `AmbientAudio.setMode(): Boolean` & `AmbientAudioService` foreground entry.
4. **`0d121b4`** — Milestone 3: Unified portrait/landscape strict exit (`requestStopSession`), transactional `closeActiveRowsLocked`, synchronized `ioScope` mutations, `studyRulesLocked()` & secret-rejected backup guards, fail-closed `SecureVault.isHealthy()`, atomic `setParentPin()`, `BIOMETRIC_STRONG`.
5. **`501550e`** — Milestone 4–5: Normalized `@ncertofficial`, locked Study Library edits under active strict/focus boundaries, unified School/Bedtime/Kids schedule locks across Quick Tile/`MainActivity`/`MoreScreen`, genuine interactive Kids **Breathing / Number Practice / Quiet Reading / Sketch Pad** modules.
6. **`9056082`** — Milestone 6–9: Unified **MindWillow Botanical Arch** logo & raster mipmaps, refined 8 plant species Canvas details, stopwatch `focus_more_options`, template tag cleanup, localized `mindwillow-backup.json`, `30d` backfill, `LocalResources.current`, and zero unused strings across `828` EN/HI keys.
7. **`88bbd5f`** — Milestone 11: Worker `HttpError` `413/400` JSON body validation + `/ssv` IP rate-limiting (`12/12` Node tests).
8. **`8e846ce`** — Milestone 12–13: Updated legal/support `website/` (`support.html`, `delete-data.html`, `app-ads.txt.example`), Play Store listing drafts & graphics (`docs/play-assets/`), and safe read-only default `scripts/device-gate.ps1`.
9. **`aba17d6`** — Milestone 10: Reconnect Billing on `ADULT_18_PLUS` entry, persist `stopwatchMode`/`intention` recovery metadata, return `true` from immediate recovery auto-start, remove fixed `₹15` string promise, add `AmbientAudioService` R8 keep rule.
10. **`f8d44fd`** — Final Completeness Pass: All **10 Canvas plant species** (*Small Oak*, *Peace Lily*), **8 offline ambient soundscapes + Volume/Preview**, `Shopping` category + Step 1–3 empty state, optional zero-content `FocusNotificationService`, **4-step Guided Custom Mode Builder**, **Simple View (`easy_mode`)**, sanitized diagnostic export, isolated **`adfreeQa`** (`com.stillfocus.app.qa`) test build, Part 54 scale cost model, & expanded CI.

---

## 4. Historical Pre-Recovery Infinix NOTE 50X 5G Reference (`4499e0e` + `726b4ff`, `2026-12-05`)

> Preserved strictly as **pre-recovery reference baselines** (`726b4ff` prior to `4afb1ef..aba17d6`). Post-recovery hardware acceptance on `aba17d6` awaits the owner (`OWNER_MANUAL_ACCEPTANCE_PENDING`):
- Diagnosed historical Accessibility unbinds (`2026-12-03`) via `dumpsys activity exit-info` as Transsion/XOS background reclaim kills (`reason 13`) with zero `AndroidRuntime` crashes.
- Preserved `stillfocus.db` (`200,704` B) & `stillfocus_vault.xml` (`958` B) across in-place `adb install -r` upgrades.
- Passed pre-recovery `12/12` `com.JindoBlu.FourPlayers` reopen stress (`artifacts/device-gate/20261205-141228/device-gate.mp4`), Notification Shade suspend/restore, YouTube Study home block + Shorts + XOS mini-window block, Light/Dark/Landscape UI, 2-line break wrap, `<1m` (`22s`) history row, EN↔HI toggle, and `0` StrictMode/Crash lines.
- Pre-recovery `ec51501` recorded Cold Start `1,014 ms`, Hot Start `91 ms`, and `0.31%` scrolling jank.
