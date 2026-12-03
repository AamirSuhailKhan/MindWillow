# FocusUp (`com.stillfocus.app`)

FocusUp (**Organic Sanctuary**) is an original offline-first native Android (Kotlin + Jetpack Compose) focus timer, distraction blocker, study planner, and parental-protection assistant engineered for children, families, and focused adults.

---

## Current Recovery Candidate Status — `V2.4 Recovery` (`versionName = 2.3.0`, `versionCode = 4`, SQLite `v9`, Backup `schema = 6`)

- **Default Flavor (`adfree`, `isDefault = true`):** Strictly offline-capable core with zero AdMob, zero UMP, zero `AD_ID`, zero `AdServices`, and zero `WorkManager` background initializers (`0` DEX / `0` manifest entries verified in `adfreeDebug`).
- **Adult Hybrid Variant (`monetized`):** Optional Google Play Billing (`stillfocus_monthly`, target `INR 15/month`) + adult `18+` UMP-gated rewarded focus boosts (`60` minutes) + Cloudflare Worker/D1 server verification (fail-closed until external owner setup in `docs/PRODUCTION_SETUP.md`).
- **Design Identity:** *FocusUp — Botanical Living Sanctuary* (Warm Cream / Matcha / Honey / Lavender / Sky / Peach / Rose / Night Canopy) supporting **System / Light Sanctuary / Dark Canopy** themes, 8 growth-linked plant species (`LivingFocusLandscape` + `LivingGardenSanctuaryCard`), bundled `Plus Jakarta Sans` + `Inter`, English + Hindi resources matched 100% (`Milestone7AppTest`), adaptive `320dp..600dp+` / `1.0x..2.0x` font scaling, Landscape `NavigationRail`, Home-screen chronometer widget (`FocusWidgetProvider`), and Quick Settings tile (`FocusQuickTileService`).
- **Verification Scope (`2026-12-03`):** Automated local suites pass (`:core:test` `60/60`, `:app:testAdfreeDebugUnitTest` `24/24`, `:app:testMonetizedDebugUnitTest` `24/24`, Node backend `11/11`, `0` lint errors / `15` warnings across both flavors). **Physical hardware acceptance of Consolidated Batch 1–3 APK (`4AE16896DB...`) on Infinix NOTE 50X 5G (Android 16) remains `DEVICE_UNVERIFIED`** pending final device check (`adb devices -l` empty); see [docs/VERIFICATION.md](docs/VERIFICATION.md), [docs/FEATURE_STATUS.md](docs/FEATURE_STATUS.md), and [DEC02_RECOVERY_README.md](DEC02_RECOVERY_README.md).

---

## Key Capabilities & V2.4 / V3.0 Engineering Additions

1. **Modes Library (`24` local built-in modes + `1` future `Group Study Mode` preview):** Study, Kids, YouTube Study, Deep Focus, Pomodoro (work + `"Rest & recharge"` break), Browser Study, Gaming Detox, Digital Minimalist, Reading, Safe Browsing, Custom modes with live swatch color overrides, Session Templates & intention tags, versioned preset sync (`mode_preset_state`, `"Reset to recommended defaults"`), and strict `allowEmergency = false` enforcement.
2. **YouTube Study, Curated Catalogue & Multi-Window Browser Study (`SD-01`, `SD-02`):** Fail-closed local YouTube channel/video/playlist allowlists with split channel-owner vs video-title anti-spoofing + `YouTubeIdentityConfidence` indicators, `canLaunchYouTubeLesson` restriction guard, 6 curated Study Library channels, *Continue Learning* shelf, `schoolLevel`/`learningGoal` personalization, `ThirdPartyCompatRegistry` transparency card, and bounded Chrome & Brave multi-window inspection allowing cookies prompts, 3-dot overflow menus, and scroll-hidden omniboxes on allowlisted sites (`khanacademy.org`) while holding steady overlays over non-allowlisted domains (`example.com`).
3. **Six-State Shield, Hardened Blocking & Split-Screen Containment (`SD-03`, `SD-04b`, `FU-301/302`):** Consumer Shield status separating *Protection ready*, *Protection active*, *Protection paused*, *Next scheduled restriction*, *Protection interrupted*, and *Protection is turned off*; `windowAnimations = 0`, Keyguard & Home-transition holds, multi-pane split-screen support (`MultiPaneOverlayPlanner` + `secondaryPaneSlots` + smooth divider `updateViewLayout`), `48dp` TalkBack-accessible Floating Pill, and `CATEGORY_HOME` launcher fallback for fullscreen games.
4. **Hardened Caregiver Lock & Kids Mode (`SD-12b`, `FU-304/305`):** Rollback-bounded monotonic `PinLockoutPolicy` + `KeystoreMutationGuard` alias preservation, action/boot/nonce-bound `StrictExitProof`, off-main-thread PBKDF2 (`clearPassword()`), mandatory offline recovery code confirmation, Kids guided activity timers (honestly labeled as activity timers), and Family Link / YouTube Kids isolation with both `+15m pass` routes blocked on `YOUTUBE_KIDS_PKG`.
5. **Planner, Insights, Bedtime Cue & `schema = 6` Safe Backups:** 3-tab Planner (`Today`, `Subjects & Schedules`, `Chapters & Timetable`) with `"Open lesson"` task launch, weighted chapter-minute targets (`30/45/60/90m`), timetable `"Focus"` launch, 21:30 local Bedtime Reminder notifications, episode-based Shield analytics with `Clear history`, `Dispatchers.IO` Usage Insights (`SD-09`), and shared production `LocalBackupCodec` (`schema = 6`).

---

## Windows Build & Test Commands

```powershell
# Run core + both Android flavor unit tests + lint + APKs (JDK 17)
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug assembleAdfreeDebug assembleMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain

# Run Cloudflare Worker backend tests
node --test backend\test\*.test.mjs

# Install adfree debug build on connected device without clearing existing data
adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk
```

See [docs/V30_FULL_DEVICE_TESTING_AND_FIX_REPORT.md](docs/V30_FULL_DEVICE_TESTING_AND_FIX_REPORT.md) for the complete 2+ hour hardware testing, fix & performance report, [docs/FOCUSUP_COMPLETE_MASTER_REPORT.md](docs/FOCUSUP_COMPLETE_MASTER_REPORT.md), plus [docs/FEATURE_STATUS.md](docs/FEATURE_STATUS.md), [docs/VERIFICATION.md](docs/VERIFICATION.md), [docs/TEST_PLAN.md](docs/TEST_PLAN.md), [docs/v30-audit/README.md](docs/v30-audit/README.md), [docs/PERFORMANCE_REPORT.md](docs/PERFORMANCE_REPORT.md), and [artifacts/stage-e-release-candidate/reports/FINAL_RELEASE_CANDIDATE_REPORT.md](artifacts/stage-e-release-candidate/reports/FINAL_RELEASE_CANDIDATE_REPORT.md).
