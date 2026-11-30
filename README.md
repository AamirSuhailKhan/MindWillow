# FocusUp (`com.stillfocus.app`)

FocusUp (**Organic Sanctuary**) is an original offline-first native Android (Kotlin + Jetpack Compose) focus timer, distraction blocker, study planner, and parental-protection assistant engineered for children, families, and focused adults.

---

## Current Release Candidate Status — `V2.3.0` (`versionCode = 4`, SQLite `v7`)

- **Default Flavor (`adfree`, `isDefault = true`):** Strictly offline-capable core with zero AdMob, zero UMP, zero `AD_ID`, zero `AdServices`, and zero `WorkManager` background initializers.
- **Adult Hybrid Variant (`monetized`):** Optional Google Play Billing (`stillfocus_monthly`, target `INR 15/month`) + adult `18+` UMP-gated rewarded focus boosts (`60` minutes) + Cloudflare Worker/D1 server verification (fail-closed until external owner setup in `docs/PRODUCTION_SETUP.md`).
- **Design Identity:** *FocusUp Signature — Organic Sanctuary* supporting **System / Light Sanctuary / Dark Canopy** themes, English + Hindi (`627` strings & `28` plurals matched 100%), adaptive `320dp..600dp+` / `1.0x..2.0x` font scaling, Landscape `NavigationRail`, Home-screen chronometer widget (`FocusWidgetProvider`), and Quick Settings tile (`FocusQuickTileService`).

---

## Key Capabilities Verified in V2.3.0

1. **Modes Library (`24` local built-in modes + `1` future `Group Study Mode` preview):** Study, Kids, YouTube Study, Deep Focus, Pomodoro (work + `"Rest & recharge"` break), Browser Study, Gaming Detox, Digital Minimalist, Reading, Safe Browsing, Custom modes, and versioned preset sync (`mode_preset_state`, `"Reset to recommended defaults"`).
2. **YouTube Study & Multi-Window Browser Study (`SD-01`, `SD-02`):** Fail-closed local YouTube channel/video/playlist allowlists; bounded Chrome & Brave multi-window inspection allowing cookies prompts, 3-dot overflow menus, and scroll-hidden omniboxes on allowlisted sites (`khanacademy.org`) while holding steady overlays over non-allowlisted domains (`example.com`).
3. **Six-State Shield & Strict Protection (`SD-03`, `SD-04b`):** Consumer Shield status separating *Protection ready*, *Protection active*, *Protection paused*, *Next scheduled restriction*, *Protection interrupted*, and *Protection is turned off*, plus `CATEGORY_HOME` launcher fallback for fullscreen games (`FourPlayers`).
4. **Hardened Caregiver Lock & Kids Mode (`SD-12b`):** Mandatory offline recovery code confirmation (checkbox + exact last-4 match + Strong Biometric opt-in + rotated code confirmation), timed 5-minute `ParentAuthController` lock, and non-overridable Kids Mode policy engine.
5. **Planner, Insights & Safe Backups:** 3-tab Planner (`Today`, `Subjects & Schedules`, `Chapters & Timetable`), resolved `PackageManager` Usage Insights labels (`SD-09`), and secret-excluding SAF JSON backup (`schema = 5`).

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

See [docs/FEATURE_STATUS.md](docs/FEATURE_STATUS.md), [docs/VERIFICATION.md](docs/VERIFICATION.md), [docs/TEST_PLAN.md](docs/TEST_PLAN.md), [docs/PERFORMANCE_REPORT.md](docs/PERFORMANCE_REPORT.md), and [artifacts/stage-e-release-candidate/reports/FINAL_RELEASE_CANDIDATE_REPORT.md](artifacts/stage-e-release-candidate/reports/FINAL_RELEASE_CANDIDATE_REPORT.md).
