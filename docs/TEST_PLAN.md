# Test Plan — FocusUp `V2.4 Candidate` (`versionName = 2.3.0`, `versionCode = 4`)

## 1. Automated Suite Gate (Run Before Any Release Build)

```powershell
# Full core, both Android flavor unit tests, lint & APK builds (JDK 17)
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug assembleAdfreeDebug assembleMonetizedDebug --no-daemon --console=plain

# Optional full release R8 + monetized lint check
.\gradlew.bat :app:lintMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain

# Cloudflare Worker API & D1 duration/rate-limit checks
node --test backend\test\*.test.mjs
```

Latest observed baseline (`2026-12-01`): `:core:test` (`48/48`), `:app:testAdfreeDebugUnitTest` (`18/18`), `:app:testMonetizedDebugUnitTest` (`18/18`), `node --test` (`10/10`), `0` Lint errors (`10` warnings: `8` dependency/Gradle advisories + `2` physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices).

---

## 2. Infinix NOTE 50X 5G Acceptance Status (`2026-12-01`)

Verified live via Wireless ADB (`adfreeDebug`, Android 16 / API 36, `720×1600`):
1. **In-Place Upgrade & `schema = 6` Backup Merge (`FU-303`):** **PASS** (`v8` `integrity_check = ok`, `foreign_key_check = []`; SAF Export -> `"Physics"` Merge -> `study_preferences.subjects_csv = 'PHYSICS'` -> Replace cleanup verified).
2. **Blocking Overlay Stability (`FU-301/302`):** **PASS** (`20x` consecutive blocked launches, Notification Shade suspend/resume, Landscape compact, Split-Screen FocusUp+LudoKing, PiP Micro, & 10s strict exit countdown).
3. **YouTube `21.47.483` Study Mode (`FU-308`):** **PASS** (`@khanacademy`, `@iit -> nptelhrd` alias, `@3blue1brown` play; Comments sheet & `@MrBeast` block; Deep Focus lesson gate blocks as expected).
4. **UI/UX, Localization, Insights & Performance (`FU-309/310`):** **PASS** (`22b` Shield Ready, `23` template wrap, `24a/b` Settings back-bar & adfree copy, `25` Insights period titles, `29a` Clear History modal, Dark Canopy, Hindi, `200%` scale, Landscape, TalkBack, `0.31%` jank / `p99 = 32ms`).

### Remaining Manual / External Checks When Owner Resets PIN or Installs Target APKs
- Clear & re-set Caregiver PIN once (`Settings -> Parent Area`) if needed to exercise fresh PIN unlock, recovery code rotation, and Kids Mode exit on-device (previous test PIN hash in `stillfocus_vault.xml` was preserved untouched per zero-data-wipe rules).
- Install official **YouTube Kids** / **Regain** if direct side-by-side latency/Kids-app playback acceptance is desired, and test a full physical device power reboot (`BootReceiver`).
