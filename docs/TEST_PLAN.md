# Test Plan — FocusUp V2.3.0 (`versionCode = 4`)

## 1. Automated Suite Gate (Run Before Any Release Build)

```powershell
# Full Android core, both flavor unit tests, lint & APK/R8 builds
.\gradlew.bat :core:test :app:testAdfreeDebugUnitTest :app:testMonetizedDebugUnitTest :app:lintAdfreeDebug :app:lintMonetizedDebug assembleAdfreeDebug assembleMonetizedDebug assembleAdfreeRelease --no-daemon --console=plain

# Cloudflare Worker API & D1 duration/rate-limit checks
node --test backend\test\*.test.mjs
```

Expected: `:core:test` (`37/37`), `:app:testAdfreeDebugUnitTest` (`18/18`), `:app:testMonetizedDebugUnitTest` (`18/18`), `node --test` (`10/10`), `0` Lint errors & `0` code/resource warnings.

---

## 2. Manual Acceptance Checks for Owner Closed Testing (`FU-UNV-01`)

The core V2.3.0 hardware matrix passed on **Infinix NOTE 50X 5G** (`docs/VERIFICATION.md`). Before submitting to Google Play closed testing, complete the remaining 5 supervised checks on your phone:

1. **Launcher Chronometer Widget (`FU-UNV-01d`):** Long-press Home screen -> Widgets -> pin FocusUp widget -> start Focus session -> verify live countdown & tap opens **Focus** tab.
2. **Physical Reboot Persistence (`FU-UNV-01e`):** Start a timed session or scheduled rule, reboot the phone normally, unlock screen, and confirm `BootReceiver` reconciles session/alarm state cleanly without crashes.
3. **TalkBack Walkthrough (`FU-UNV-01f`):** Enable **Settings -> Accessibility -> TalkBack**, traverse `Modes`, `Focus`, `Shield`, `Plan`, `Insights`, `More`, and a live `BlockingOverlay` + Floating Pill, verifying readable labels and `Return home` button activation, then turn TalkBack off.
4. **SAF Merge Import (`FU-UNV-01c`):** Export JSON in `More -> Backup & Restore`, make a minor edit, choose **Restore backup (Merge)** -> select the saved JSON directly via Files app (ignoring third-party Quick Share popups), and confirm `mode_preset_state` stays synced.
5. **Non-Kids YouTube Comments & Full Kids Session (`SD-01` / `FU-UNV-01a`):** Under `YouTube Study Mode`, open an approved lecture that has comments enabled by the uploader and tap **Comments** to confirm the comments sheet triggers gentle restriction; also verify a child `Kids Mode` lock/unlock session using your Caregiver PIN & recovery code.
