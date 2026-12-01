# Test Plan — FocusUp `V2.4 Candidate` (`versionName = 2.3.0`, `versionCode = 4`)

## 1. Automated Suite Gate (Run Before Any Release Build)

```powershell
# Full Android core, both flavor unit tests, lint & APK/R8 builds
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug assembleAdfreeDebug assembleMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain

# Cloudflare Worker API & D1 duration/rate-limit checks
node --test backend\test\*.test.mjs
```

Expected: `:core:test` (`46/46`), `:app:testAdfreeDebugUnitTest` (`18/18`), `:app:testMonetizedDebugUnitTest` (`18/18`), `node --test` (`10/10`), `0` Kotlin compiler warnings/errors, `0` Lint errors (`10` warnings: `8` dependency/Gradle advisories + `2` physical-edge `Gravity.LEFT/RIGHT` `RtlHardcoded` notices).

---

## 2. Infinix NOTE 50X 5G Acceptance & Regain Benchmark Queue (`FU-311` / `FU-UNV-01`)

The prior V2.3.0 hardware matrix passed on **Infinix NOTE 50X 5G** at `ec51501` (`docs/VERIFICATION.md`). Before declaring V2.4 / V3.0 ready, execute these hardware checks once Wireless ADB is connected:

1. **In-Place Upgrade & `schema = 6` Backup Merge (`FU-303`):** Install `app-adfree-debug.apk` with `adb install -r` without wiping data -> verify `v7 -> v8` migration integrity, export JSON in `More -> Backup & Restore`, add a linked task, restore via **Merge** in Files app, and confirm `source_rule_id` + `last_opened_at` + `mode_preset_state` remain consistent.
2. **20x Launch Flicker Audit & Regain Benchmark (`FU-301`):** Launch a blocked app (e.g., Instagram / YouTube Shorts) 20 consecutive times with a 60s screen recording -> verify zero black-flash frames or card color stalls; compare blocking trigger latency and Home-return steadiness head-to-head against installed **Regain**.
3. **Split-Screen / PiP & Template Switching (`FU-302`, `FU-306/308`):** Open blocked app in Android split-screen alongside FocusUp/Settings and verify split-pane scoped overlay without locking the allowed pane; switch modes with swatches & templates and verify Pomodoro breaks stay isolated while ambient audio continues smoothly.
4. **Study Library, Plan Actions & Bedtime Notification (`FU-308`):** Edit custom video/playlist match labels & note labels, set `schoolLevel`/`learningGoal` in onboarding/filters, launch a lesson directly from a Plan linked task (`"Open lesson"`), start a session via timetable `"Focus"`, and verify the 21:30 Bedtime Reminder notification via `am broadcast` / alarm check.
5. **Kids Mode, YouTube Kids, TalkBack, Widget & Reboot (`FU-UNV-01`):** Verify Kids offline activity timers (`Quiet Reading`, `Number Practice`, `Sketch & Create`), Caregiver PIN & recovery rotation, YouTube Kids isolation, non-kids YouTube Comments sheet blocking, TalkBack traversal (`48dp` Pill + pane titles), Home-screen Chronometer Widget pin, and physical Reboot (`BootReceiver`).
