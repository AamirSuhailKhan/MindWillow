# Product Quality Scorecard — FocusUp V2.1 (`777a9a6`)

**Scoring Basis:** Strictly derived from `80` device captures/XMLs, `git 777a9a6` source/manifest/test/Lint inspection, hardware telemetry (`meminfo`, `gfxinfo`, `batterystats`, `appops`, `logcat`), and documented Journey Verdicts. Untested hardware paths (`FU-UNV-01`) are not inflated as passes.

---

## 1. Domain Scorecard

| Evaluation Category | Score (`/ 10`) | Weight | Weighted Pts | Evidence Summary |
|---|---|---|---|---|
| **1. Core Blocking & Policy Enforcement** | **2.5 / 10** | 20% | `0.50` | `FU-001` (1.2s overlay strobe bypasses App/Chrome/Brave/Shorts), `FU-002` (0s Strict bypass via Modes), `FU-013` (IG Reels missed), `FU-014` (empty YT allowlist), `FU-016` (browser allowlist fail-open). Policy unit core (`13/13`) is solid, runtime integration fails live. |
| **2. Timer, Audio, Alarms & Background Reliability** | **4.0 / 10** | 15% | `0.60` | Countdown/Stopwatch + `am kill` process survival & 10s strict Focus dialog pass; ruined by missing `POST_NOTIFICATIONS` (`FU-005`), audio halt in `onStop()` (`FU-009`), inexact alarms (`FU-010`), QS tile race (`FU-012`), `"Study Mode"` mislabel (`FU-017`), and background Pomodoro break drop (`FU-023`). |
| **3. Visual Craft & Brand Originality (Stitch A)** | **6.8 / 10** | 15% | `1.02` | Strong Organic Sanctuary palette/illustrations & Light/Dark harmony (`01`, `12`); penalized by lilac `#ECE6F0` M3 dialogs (`FU-008`), off-screen `Start focusing` (`FU-006`), empty Stage 1 Seed (`FU-034`), clipped tiles/bars (`FU-027`, `FU-029`, `FU-030`, `FU-038`), and tall M3 slider (`FU-037`). |
| **4. Usability, Copy & Navigation Coherence** | **5.2 / 10** | 10% | `0.52` | Working Plan/Insights/Backup flows (`3.4/5`), penalized by broken active Shield switch (`FU-007`), IME `Save domains` crush (`FU-015`), dead rows (`FU-031`), 4-way Settings redundancy (`FU-032`), `Reading Mode` device lockout (`FU-025`), duplicate Parent Area (`FU-043`), and `"above"`/jargon copy (`FU-033`, `FU-039`). |
| **5. Accessibility & Responsive Multi-Form Layout** | **4.8 / 10** | 10% | `0.48` | Smooth Hindi strings cleanly switchable; fails `2.0x` nav wrapping & chart clipping (`FU-021`), `1.3x` Shield tab loss (`15c`), 6 interactive targets `< 48dp` (`FU-038`), unadapted Landscape `NavigationBar` (`FU-022`), weak disabled contrast (`FU-037`), and unverified live TalkBack (`FU-UNV-01`). |
| **6. Child Safety, Security & Play Policy Hygiene** | **4.5 / 10** | 15% | `0.68` | Strong `SecureVault` PBKDF2 + offline ad-free `adult=false` UI + 0 accessibility exfiltration; dragged down severely by `FU-003` (`AD_ID`/`AdServices`/`WorkManager`/`DataTransport` merged in APK), `FU-001` overlay bypass during Kids Mode, `/spend/status` rate-limit gap (`FU-024`), and `FU-011` local wipe lock. |
| **7. Code Quality, DB Durability & Performance** | **6.4 / 10** | 10% | `0.64` | **31/31 unit tests pass**, **0 Lint errors**, SQLite v5 WAL upgrade intact (`143KB -> 147KB`), `99.45%` non-jank frames (`9ms` median). Deductions for `1,529ms` debug cold start (`FU-020`), `192.9MB` idle PSS + unbounded icon cache (`FU-019`), `46` lint warnings (`FU-036`, `FU-045`), and stale docs (`FU-046`). |
| **8. Backend, Legal Website & Commercial Ops Readiness** | **4.2 / 10** | 5% | `0.21` | Worker HMAC/tests `7/7 PASS`, clean `checkProductionConfig` fail-closed guardrails; blocked on `/spend` `180 vs 720` mismatch (`FU-018`), `/spend/status` rate limit (`FU-024`), unresolved `website` / `wrangler` placeholders (`FU-EXT-01`), and pending Play Store external review (`FU-EXT-02`). |

---

## 2. Composite Score Summary

- **Weighted Overall Product Readiness Score:** **`4.65 / 10` (`46.5%` — Alpha / Pre-Commercial Build; NO-GO for Play Launch)**
- **Issue Breakdown (`MASTER_DEVICE_ISSUE_TRACKER.md` — 52 Tracked Items):**
  - **`4` `P0`** Release-Stopping Blockers (`FU-001`..`FU-004`)
  - **`22` `P1`** High-Severity Functional / UX / Policy Defects (`FU-005`..`FU-026`)
  - **`17` `P2`** Polish, Copy, Alignment, i18n & Target Defects (`FU-027`..`FU-043`)
  - **`5` `P3`** Hygiene, Lint & Documentation Maintenance (`FU-044`..`FU-048`)
  - **`2` `External`** Service / Play Console Gates (`FU-EXT-01`, `FU-EXT-02`)
  - **`1` `Platform Limitation`** OEM Infinix Restrictions (`FU-PLAT-01`)
  - **`1` `Unverified`** Deferred Live Hardware Matrix (`FU-UNV-01`)

**Projection:** Resolving Sprint 1 (`FU-001`..`FU-016`) + Sprint 2/3 (`FU-017`..`FU-043`) in Stage C followed by closing `FU-UNV-01` hardware checks is projected to lift technical readiness cleanly into commercial Beta (`>= 8.0 / 10`) before external Play/Cloudflare spending begins (`FU-EXT-01..02`).
