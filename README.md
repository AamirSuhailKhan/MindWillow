# MindWillow (`com.stillfocus.app`)

**MindWillow** (**Organic Sanctuary**) is an original offline-first native Android (Kotlin + Jetpack Compose) focus timer, distraction blocker, study planner, living botanical sanctuary, and family/child-protection assistant.

> *Brand Note:* The public product identity is **MindWillow** (subject to final owner trademark clearance), while preserving Android package ID `com.stillfocus.app`, local database `"stillfocus.db"` (`user_version = 10`), Keystore vault `"stillfocus_vault"`, and `PLAY_PRODUCT_ID = "stillfocus_monthly"`.

---

## Pre-Launch Release Candidate Status (`2026-12-06`)

- **Overall Classification:** **`LOCAL ENGINEERING VERIFIED — OWNER MANUAL ACCEPTANCE PENDING — COMMERCIAL PUBLISHING NOT APPROVED`**
  - **Local Automated Suite (`b914825`):** **`READY`** (`:core:test` **`70/70`**, `:app:testAdfreeDebugUnitTest` **`29/29`**, `:app:testMonetizedDebugUnitTest` **`29/29`**, `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` **`0` errors (`12` warnings)**, Cloudflare Worker Node suite **`14/14`**, C-SQLite `3.50.4` `v9->v10` DDL & all `7` query plans verified, `assembleMonetizedRelease` properly **fails closed** at `:app:checkProductionConfig`).
  - **Physical Hardware Acceptance (`Infinix NOTE 50X 5G`):** **`OWNER_MANUAL_ACCEPTANCE_PENDING`** (all physical-device ADB activities stopped per final handover boundary; owner executes [docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md](docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md) personally, while historical pre-recovery checks at `4499e0e`/`726b4ff` remain separated in [docs/VERIFICATION.md](docs/VERIFICATION.md)).
  - **Commercial Play Publishing:** **`NOT APPROVED`** pending manual hardware acceptance, legal `website/` host & brand clearance, Play Console 12-tester closed test track, signing keystore, and optional live Cloudflare/AdMob/Billing setup.
- **Default Flavor (`adfree`, `isDefault = true`):** Strictly offline-capable free core with **`0` Google Mobile Ads, `0` UMP, `0` `AD_ID`, `0` `AdServices`, and `0` `WorkManager`** DEX/manifest entries (`app-adfree-release.aab`, `app-adfree-release-unsigned.apk`, plus isolated side-by-side `app-adfree-qa.apk` `com.stillfocus.app.qa`; exact byte metrics in [docs/VERIFICATION.md](docs/VERIFICATION.md)).
- **Adult Hybrid Variant (`monetized`, `18+`):** Fail-closed optional Google Play Billing (`stillfocus_monthly`, Play regional localized pricing) + adult `18+` UMP-gated rewarded focus boosts (`60` minutes) + hardened Cloudflare Worker/D1 server verification ([docs/PRODUCTION_CONFIGURATION_GUIDE.md](docs/PRODUCTION_CONFIGURATION_GUIDE.md)).

---

## Core Architecture & Engineering Highlights

1. **Botanical Arch Identity, 10 Living Plants & 8 Soundscapes ([docs/BOTANICAL_UI_UX_DESIGN_SYSTEM.md](docs/BOTANICAL_UI_UX_DESIGN_SYSTEM.md)):**
   - Original Light Sanctuary (`#FAFAF4` / `#234C3A` / `#C9EBCE`) & Dark Canopy (`#0E1813` / `#14251E`) Material 3 hierarchy, **10 growth-linked Compose plant species** (*Sunflower, Garden Daisy, Lavender, Spring Tulip, Woodland Fern, Mini Bonsai, Jade Succulent, Cherry Blossom, Small Oak, Peace Lily*) driven strictly by persisted focus duration (`LivingPlantGrowth`), **8 offline ambient soundscapes** (`Soft Rain`, `Forest Wind`, `Ocean Waves`, `Flowing River`, `Brown Noise`, `White Noise`, `Warm Fireplace`, `Sanctuary Ambience`) with live **Volume** slider & **Preview**, Simple View (`easy_mode`), bundled offline `Plus Jakarta Sans` + `Inter`, and 100% EN/HI parity (`872` strings / `36` plurals).
2. **Modes Library (`24` Built-In Modes + 4-Step Builder + `group_study` Preview) ([core/ModeEngine.kt](core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt)):**
   - Unified `ModePolicyEngine` conflict resolution, SQLite `v10` permanent `display_order` & covering query indexes, unified strict exit (`StrictExitProof`), **4-step Guided Custom Mode Builder**, and explicitly locked `group_study` future preview.
3. **Hardened Accessibility Shield, Optional Notification Filter, YouTube `21.47.483` & Browsers ([docs/BLOCKING_AND_YOUTUBE_ENGINE_REPORT.md](docs/BLOCKING_AND_YOUTUBE_ENGINE_REPORT.md)):**
   - Zero-flicker persistent opaque overlay (`UpdateContentInPlace`), `800ms recentLaunch` guard, `390ms` Home hold, `Shopping` app filtering + illustrated empty states, optional zero-content-reading `FocusNotificationService` (`NotificationListenerService` + `NotificationFilterPolicy`), bounded 96-node Litho YouTube header extraction + Shorts/Comments filters, and per-window `BrowserWindowSnapshot` filtering.
4. **Security Vault, Offline Kids Activities, Diagnostics & Backup ([docs/KIDS_SECURITY_AND_PRIVACY_REPORT.md](docs/KIDS_SECURITY_AND_PRIVACY_REPORT.md), [docs/DATABASE_BACKUP_VERIFICATION.md](docs/DATABASE_BACKUP_VERIFICATION.md)):**
   - Fail-closed AES-256 Keystore `"stillfocus_vault"`, atomic `65,536`-iteration `PBKDF2WithHmacSHA256` PINs, `BIOMETRIC_STRONG`, clock-rollback lockout, offline Kids **Breathing / Number Practice / Quiet Reading / Creative Sketch**, user-initiated sanitized diagnostic summary, isolated `adfreeQa` (`com.stillfocus.app.qa`) test build, and shared `schema = 6` `LocalBackupCodec`.

---

## Windows Build & Test Commands

```powershell
# Run core + both Android flavor unit tests + lint + QA + release/debug artifacts (JDK 17)
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug :app:assembleAdfreeDebug :app:assembleAdfreeQa :app:assembleAdfreeRelease :app:bundleAdfreeRelease :app:assembleMonetizedDebug --max-workers=2 --console=plain

# Verify fail-closed monetizedRelease production gate (expected non-zero failure without ~/.gradle/gradle.properties)
.\gradlew.bat :app:assembleMonetizedRelease --console=plain

# Run Cloudflare Worker D1 + security tests (Node.js)
node --test backend\test\*.test.mjs
```

---

## Launch-Candidate Documentation Index (`docs/`)

Start with **[docs/FINAL_PRE_LAUNCH_VERDICT.md](docs/FINAL_PRE_LAUNCH_VERDICT.md)**, **[docs/FINAL_INDEPENDENT_AUDIT.md](docs/FINAL_INDEPENDENT_AUDIT.md)**, and **[docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md](docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md)**. Complete technical documentation:
- [MASTER_ISSUE_RESOLUTION_MATRIX.md](docs/MASTER_ISSUE_RESOLUTION_MATRIX.md) · [ARCHITECTURE_AND_SOURCE_CHANGES.md](docs/ARCHITECTURE_AND_SOURCE_CHANGES.md) · [COMPLETE_FEATURE_VERIFICATION.md](docs/COMPLETE_FEATURE_VERIFICATION.md)
- [BLOCKING_AND_YOUTUBE_ENGINE_REPORT.md](docs/BLOCKING_AND_YOUTUBE_ENGINE_REPORT.md) · [KIDS_SECURITY_AND_PRIVACY_REPORT.md](docs/KIDS_SECURITY_AND_PRIVACY_REPORT.md) · [BOTANICAL_UI_UX_DESIGN_SYSTEM.md](docs/BOTANICAL_UI_UX_DESIGN_SYSTEM.md)
- [PERFORMANCE_AND_ANR_ENGINEERING.md](docs/PERFORMANCE_AND_ANR_ENGINEERING.md) · [DATABASE_BACKUP_VERIFICATION.md](docs/DATABASE_BACKUP_VERIFICATION.md) · [MONETIZATION_AND_BACKEND_REPORT.md](docs/MONETIZATION_AND_BACKEND_REPORT.md)
- [GOOGLE_PLAY_SUBMISSION_CHECKLIST.md](docs/GOOGLE_PLAY_SUBMISSION_CHECKLIST.md) · [PRODUCTION_CONFIGURATION_GUIDE.md](docs/PRODUCTION_CONFIGURATION_GUIDE.md) · [REGAIN_COMPITIVE_GAP_MATRIX.md](docs/REGAIN_COMPITIVE_GAP_MATRIX.md)
- Core & historical logs: [docs/VERIFICATION.md](docs/VERIFICATION.md), [docs/FEATURE_STATUS.md](docs/FEATURE_STATUS.md), [docs/TEST_PLAN.md](docs/TEST_PLAN.md), [docs/COMPLETE_PROJECT_STATUS_AND_AUDIT.md](docs/COMPLETE_PROJECT_STATUS_AND_AUDIT.md), [DESIGN.md](DESIGN.md).
