# MindWillow (`com.stillfocus.app`)

**MindWillow** (**Organic Sanctuary**) is an original offline-first native Android (Kotlin + Jetpack Compose) focus timer, distraction blocker, study planner, living botanical sanctuary, and family/child-protection assistant.

> *Brand Note:* The public product identity is **MindWillow** (subject to final owner trademark clearance), while preserving Android package ID `com.stillfocus.app`, local database `"stillfocus.db"` (`user_version = 9`), Keystore vault `"stillfocus_vault"`, and `PLAY_PRODUCT_ID = "stillfocus_monthly"`.

---

## Pre-Launch Release Candidate Status (`aba17d6`, `2026-12-05`)

- **Overall Classification:** **`ENGINEERING-READY RELEASE CANDIDATE — OWNER ACCEPTANCE PENDING`**
  - **Local Automated Suite:** **`READY`** (`:core:test` **`63/63`**, `:app:testAdfreeDebugUnitTest` **`28/28`**, `:app:testMonetizedDebugUnitTest` **`28/28`**, `:app:lintAdfreeDebug` & `:app:lintMonetizedDebug` **`0` errors**, Cloudflare Worker Node suite **`12/12`**, `assembleAdfreeDebug`/`assembleAdfreeRelease`/`bundleAdfreeRelease`/`assembleMonetizedDebug` **`BUILD SUCCESSFUL`**, `assembleMonetizedRelease` properly **fails closed** at `:app:checkProductionConfig`).
  - **Physical Hardware Acceptance (`Infinix NOTE 50X 5G`):** **`OWNER MANUAL ACCEPTANCE PENDING`** (post-`726b4ff` commits `4afb1ef..aba17d6` intentionally await owner manual verification per [docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md](docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md); historical pre-recovery checks at `4499e0e`/`726b4ff` remain recorded separately in [docs/VERIFICATION.md](docs/VERIFICATION.md)).
  - **Commercial Play Publishing:** **`NOT APPROVED`** pending manual hardware acceptance, legal `website/` host & brand clearance, Play Console 12-tester closed test track, signing keystore, and optional live Cloudflare/AdMob/Billing setup.
- **Default Flavor (`adfree`, `isDefault = true`):** Strictly offline-capable free core with **`0` Google Mobile Ads, `0` UMP, `0` `AD_ID`, `0` `AdServices`, and `0` `WorkManager`** DEX/manifest entries (`app-adfree-release.aab` `5.90 MB`, `app-adfree-release-unsigned.apk` `3.19 MB`).
- **Adult Hybrid Variant (`monetized`, `18+`):** Fail-closed optional Google Play Billing (`stillfocus_monthly`, Play regional localized pricing) + adult `18+` UMP-gated rewarded focus boosts (`60` minutes) + hardened Cloudflare Worker/D1 server verification ([docs/PRODUCTION_CONFIGURATION_GUIDE.md](docs/PRODUCTION_CONFIGURATION_GUIDE.md)).

---

## Core Architecture & Engineering Highlights

1. **Botanical Arch Identity & Real Living Plant Canvas ([docs/BOTANICAL_UI_UX_DESIGN_SYSTEM.md](docs/BOTANICAL_UI_UX_DESIGN_SYSTEM.md)):**
   - Original Light Sanctuary (`#FAFAF4` / `#234C3A` / `#C9EBCE`) & Dark Canopy (`#0E1813` / `#14251E`) Material 3 hierarchy, 8 growth-linked Jetpack Compose plant species (`Sunflower`, `Garden Daisy`, `Lavender`, `Spring Tulip`, `Woodland Fern`, `Mini Bonsai`, `Jade Succulent`, `Cherry Blossom`) driven strictly by persisted focus duration (`LivingPlantGrowth`), bundled offline `Plus Jakarta Sans` + `Inter`, and 100% EN/HI parity (`828` strings / `35` plurals).
2. **Modes Library (`24` Built-In Modes + `1` Deferred Preview) & Deterministic Engine ([core/ModeEngine.kt](core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt)):**
   - Unified `ModePolicyEngine` conflict resolution (`safePackage -> Kids/Schedules -> TimedAppBlock -> Merged Active/Scheduled Modes (allowlist intersection) -> Adult Emergency Pass -> Usage/Launch Limits -> YouTube/Browser/Mindful Pause`), SQLite `v9` permanent `display_order`, unified strict exit (`StrictExitProof`), and explicitly locked `group_study` future preview.
3. **Hardened Accessibility Shield, YouTube Study (`21.47.483` Litho) & Multi-Window Browsers ([docs/BLOCKING_AND_YOUTUBE_ENGINE_REPORT.md](docs/BLOCKING_AND_YOUTUBE_ENGINE_REPORT.md)):**
   - Zero-flicker persistent opaque overlay (`UpdateContentInPlace`), `800ms recentLaunch` guard, `390ms` Home-transition hold, reactive `AppRuntimeState` `StateFlow` banners + XOS reclaim recovery, bounded 96-node Litho YouTube header extraction + Shorts/Comments filters, per-window `BrowserWindowSnapshot` filtering, and transparent `ThirdPartyCompatRegistry`.
4. **Security Vault, Offline Kids Interactive Activities & Safeguarded Backups ([docs/KIDS_SECURITY_AND_PRIVACY_REPORT.md](docs/KIDS_SECURITY_AND_PRIVACY_REPORT.md), [docs/DATABASE_BACKUP_VERIFICATION.md](docs/DATABASE_BACKUP_VERIFICATION.md)):**
   - Fail-closed AES-256 Keystore `"stillfocus_vault"`, atomic `65,536`-iteration `PBKDF2WithHmacSHA256` PINs, `BIOMETRIC_STRONG`, clock-rollback-safe monotonic lockout, offline Kids **Breathing / Number Practice / Quiet Reading / Creative Sketch** modules, and shared `schema = 6` `LocalBackupCodec` with forbidden-secret rejection.

---

## Windows Build & Test Commands

```powershell
# Run core + both Android flavor unit tests + lint + release & debug artifacts (JDK 17)
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug :app:assembleAdfreeDebug :app:assembleAdfreeRelease :app:bundleAdfreeRelease :app:assembleMonetizedDebug --max-workers=2 --console=plain

# Verify fail-closed monetizedRelease production gate (expected non-zero failure without ~/.gradle/gradle.properties)
.\gradlew.bat :app:assembleMonetizedRelease --console=plain

# Run Cloudflare Worker D1 + security tests (Node.js)
node --test backend\test\*.test.mjs
```

---

## Launch-Candidate Documentation Index (`docs/`)

Start with **[docs/FINAL_PRE_LAUNCH_VERDICT.md](docs/FINAL_PRE_LAUNCH_VERDICT.md)** and **[docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md](docs/OWNER_MANUAL_ACCEPTANCE_GUIDE.md)**. Complete technical documentation:
- [MASTER_ISSUE_RESOLUTION_MATRIX.md](docs/MASTER_ISSUE_RESOLUTION_MATRIX.md) · [ARCHITECTURE_AND_SOURCE_CHANGES.md](docs/ARCHITECTURE_AND_SOURCE_CHANGES.md) · [COMPLETE_FEATURE_VERIFICATION.md](docs/COMPLETE_FEATURE_VERIFICATION.md)
- [BLOCKING_AND_YOUTUBE_ENGINE_REPORT.md](docs/BLOCKING_AND_YOUTUBE_ENGINE_REPORT.md) · [KIDS_SECURITY_AND_PRIVACY_REPORT.md](docs/KIDS_SECURITY_AND_PRIVACY_REPORT.md) · [BOTANICAL_UI_UX_DESIGN_SYSTEM.md](docs/BOTANICAL_UI_UX_DESIGN_SYSTEM.md)
- [PERFORMANCE_AND_ANR_ENGINEERING.md](docs/PERFORMANCE_AND_ANR_ENGINEERING.md) · [DATABASE_BACKUP_VERIFICATION.md](docs/DATABASE_BACKUP_VERIFICATION.md) · [MONETIZATION_AND_BACKEND_REPORT.md](docs/MONETIZATION_AND_BACKEND_REPORT.md)
- [GOOGLE_PLAY_SUBMISSION_CHECKLIST.md](docs/GOOGLE_PLAY_SUBMISSION_CHECKLIST.md) · [PRODUCTION_CONFIGURATION_GUIDE.md](docs/PRODUCTION_CONFIGURATION_GUIDE.md) · [REGAIN_COMPITIVE_GAP_MATRIX.md](docs/REGAIN_COMPITIVE_GAP_MATRIX.md)
- Core & historical logs: [docs/VERIFICATION.md](docs/VERIFICATION.md), [docs/FEATURE_STATUS.md](docs/FEATURE_STATUS.md), [docs/TEST_PLAN.md](docs/TEST_PLAN.md), [docs/COMPLETE_PROJECT_STATUS_AND_AUDIT.md](docs/COMPLETE_PROJECT_STATUS_AND_AUDIT.md), [DESIGN.md](DESIGN.md).
