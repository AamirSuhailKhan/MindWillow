# Backend Worker & Website Readiness Audit — FocusUp V2.1 (`777a9a6`)

**Backend Files Audited:** `backend/src/index.mjs` (`1-378`), `backend/src/security.mjs` (`1-100`), `backend/migrations/0001_init.sql`, `backend/migrations/0002_hardening.sql`, `backend/wrangler.toml.example`, `backend/test/*.test.mjs`.
**Website Files Audited:** `website/index.html`, `website/privacy.html`, `website/terms.html`, `website/style.css`, `website/404.html`, `website/app-ads.txt.example`.

---

## 1. Cloudflare Worker & D1 Schema Audit

### 1.1 Automated Tests
- `node --test backend/test/*.test.mjs` executed cleanly with **7/7 PASSED (`282.3644ms`, 0 failed, 0 skipped)**.

### 1.2 Backend Code & Schema Defects
| ID | Severity | File & Line | Defect | Required Resolution |
|---|---|---|---|---|
| `FU-018` | **P1** | `backend/src/index.mjs:246`, `0001_init.sql:9`, `0002_hardening.sql:9` | Server `/spend` rejects `minutes > 180` (`CHECK(minutes BETWEEN 1 AND 180)`), whereas Android UI permits `360 min` preset & `720 min` slider (`FocusScreen.kt:593, 659`, `Store.kt:596`). | Align bounds cleanly across UI & D1 migration (`1..720` or explicit `<= 180` credit spend limit). |
| `FU-024` | **P1** | `backend/src/index.mjs:271-288` | `/spend/status` executes two D1 SELECTs and `state()` (including Play subscription refresh logic) with **no `checkRateLimit()`** guard, unlike `/state`, `/claim`, `/spend`, `/refund`, `/purchase`, `/delete`. | Add per-install & per-IP `checkRateLimit` on `/spend/status`. |
| `FU-EXT-01` | **External** | `backend/wrangler.toml.example:8-12` | Contains `REPLACE_WITH_D1_ID` / unprovisioned Cloudflare Worker & D1 deployment (currently zero live calls; free-tier compatible). | Deploy only after Stage C app/backend code fixes complete. |

---

## 2. Static Website, Legal Policies & `app-ads.txt` Audit

| File & Line | Finding | Linked Issue |
|---|---|---|
| `website/index.html:46` | Markets `"All 24 Modes"`, whereas app currently renders `"All 25 Modes"` (`ModesScreen.kt:450` counting `futureScoped` `group_study`). | `FU-028` |
| `website/privacy.html:19-22` | Contains unresolved operator placeholders (`[OPERATOR_NAME]`, `[SUPPORT_EMAIL]`). Play Store & AdMob reject unpopulated privacy contacts. | `FU-024`, `FU-EXT-01` |
| `website/terms.html:19-21` | Contains unresolved `[OPERATOR_NAME]` / `[SUPPORT_EMAIL]` placeholders. | `FU-024`, `FU-EXT-01` |
| `website/app-ads.txt.example:3` | Contains placeholder publisher ID (`pub-0000...` / `REPLACE_WITH_*`); live AdMob verification requires hosted `app-ads.txt` matching real Play developer website + AdMob publisher ID. | `FU-EXT-01` |

---

## 3. Privacy Policy Alignment Check

- Website privacy/architecture intent ("offline-first, accessibility data never leaves the phone") matches the Android runtime (`0` network leakage verified via `batterystats` `21.57 KB` rx / `10.11 KB` tx total), **except** for the unmasked transitive Play Services / AdMob SDK manifest permissions and `DataTransport` background DB (`FU-003`), which MUST be cleaned up so Data Safety disclosures remain 100% accurate.
