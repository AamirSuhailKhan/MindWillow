# MindWillow / FocusUp — December 2 window-evidence recovery candidate

**Source repair candidate; Android build and device acceptance pending. NOT launch-ready.**

Input: `MindWillow-main (3).zip`, SHA-256 `58b9120abffe7a651363d564b5b2811646d058591153b3776c25721e13c59d5f`. The supplied ZIP has no Git history. This is a targeted revision of that exact source, not a replacement with an older archive. Package `com.stillfocus.app`, version 2.3.0 / code 4, SQLite v9 and existing signing/build flavors are preserved. No SDK, backend or database framework migration was justified by the evidence. No personal phone data or credentials were modified. No money spent.

## Source findings and actual changes

| Finding in supplied code | Implemented change | Remaining verification |
|---|---|---|
| `FocusAccessibility.observeCurrentWindows` treats any sufficiently large system window as the notification shade, even if inactive. `HideSystemWindow` removes the blocker. This contradicts the earlier recovery report. | `WindowEvidencePolicy` requires genuine system identity and focused/active-root evidence. Lockscreen handling preserved. | OEM shade, Recents, lock/unlock and actual flicker stress. |
| Own-activity flag, unfocused fallback windows, and rootless transitions could prematurely dismiss an existing overlay. IME path had no confirmation guard. | Hold the attached restriction on speculative own/IME/other-app observations; exact recent window-ID hint for rootless foreground; no stale primary content root or speculative secondary-pane scan. Allow genuine confirmed departure. | Real foreground transitions, legitimate system access and no stuck overlay. |
| Non-window events from ordinary apps were ignored; an OEM may miss or delay a window-state event. | Bounded new-app signal triggers a fresh window observation, not an authorization. State/window events remain immediate/coalesced as before. | FourPlayers/Amazon repeated launches and foreground latency. |
| Unbinding leaves queued callbacks/collectors until destruction. | Cancel pending evaluations and state/app collectors on unbind; guard evaluation on binding state. | Disable/re-enable accessibility and OEM interruptions. |
| YouTube selected feed can coexist with stale Watch containers and approved channel metadata. | Explicit selected visible feed takes precedence; uncertain primary roots do not provide approval metadata. | Approved lesson, Home, Shorts, comments, fullscreen, rapid switching and missing metadata. Conservative behavior may block approved content on unsupported versions. No claim to control recommendations. |
| Prewarm triggered on every snapshot revision, even analytics updates. Idle evaluation queried windows before checking active work. | Prewarm only on target-package changes; skip idle window inspection; avoid redundant DND calls. | Perfetto, startup, RAM and battery measurement; historical ANR remains open. |
| Picker persisted draft selection asynchronously on each tap, reordered items and placed activation below a long list. | Dedicated searchable picker with stable-key lazy list; draft and active rule explicitly distinguished; selected count/labels, duration and Block action on one screen. Persist selected packages together with timed-rule activation; applying replaces prior timed rule only. | Actual Compose layout, large fonts, app selection/save and protection state. |
| Session strip competes with Block UI; overlay repeats mode and exposes caregiver action for adult study. | Remove strip from Block tab; reduce repeated overlay labels, show caregiver settings action only for caregiver reason codes; preserve study library and explicit emergency controls where allowed. | Actual UI and policy-authorized navigation. |
| Living plant art already exists in this ZIP. | Enlarge illustrated focus landscape and specimen; existing time-driven growth retained; main tab motion respects reduced motion. | Actual plant animation video, pause, resume, background and garden. No claim of complete frontend redesign. |
| Mode ordering already uses SQLite v9 display_order and update-in-place in this upload. | Preserve newer ordering implementation rather than reapply stale fix. | Actual edit/restart/backup tests. |

The source findings above are concrete code paths, not proof they caused every observed device failure. A standard AccessibilityService cannot guarantee no initial app frame, operation when disabled/force-stopped, or universal third-party filtering. Do not rely on Kids Mode as the sole child-safety mechanism until acceptance. Do not bypass Android security, caregiver PIN, or permission controls.

## Verification in this environment

- 60/60 core test methods executed successfully using installed Kotlin 1.9, a temporary JUnit annotation/assertion adapter and reflection runner, including 3 added WindowEvidenceRegressionTest methods. Not the actual Gradle/JUnit test engine. Existing V240RegressionCases also run within the suite. See logs.
- 10/10 Node backend tests passed.
- Kotlin PSI parsed 73 Kotlin files with zero syntax errors. This is **not Android/Compose type checking or lint**.
- EN/HI string/plural key/type parity checked. `AppTheme` is a shared non-string style.
- Android Gradle build attempted: `UnknownHostException: services.gradle.org` while downloading Gradle. No Android SDK or ADB available here. No new APK, Android unit/instrumentation results, lint or device results. The full design and all 24 runtime mode checks remain open.

## Merge safely on Windows

Prefer the companion `MindWillow-Dec02-window-recovery.patch`. In `C:\Users\aamir\FocusUp`, preserve newer changes, run `git apply --check` against the downloaded patch, then `git apply` only if it matches. If not, merge reviewed changes rather than forcing. Or use the complete source-only ZIP in a temporary staging directory and compare it against your existing repo. Never replace your `.git`, keystore or `local.properties`. The 104MB input was mostly historical artifacts; the new ZIP excludes those, generated builds and local secrets. The original upload remains the backup.

Run from project root, after creating a local Git checkpoint for the merged source:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify-recovery.ps1
```

After success, record the actual debug APK SHA-256 and compare build info. Only then connect your phone and use the existing script with `-Install` or `adb install -r` on the exact APK. Do not uninstall or clear app data if signature mismatch. Pair locally, never send pairing codes. Never overwrite personal caregiver credentials. Use an isolated QA device/profile or app sandbox for destructive tests.

## Mandatory device acceptance before more features

1. Verify a 15-minute independent timed block of Amazon and FourPlayers. Confirm rule active, not merely selected. Open, Return Home, reopen immediately and at 5/15/60s, via Recents, and after switching to an allowed app. Repeat 30 times per available major target. Record real screen video + sanitized `FocusShield` log.
2. YouTube Study: 30 mixed transitions Home/Shorts/approved lesson/other app/Recents. Test unknown and unsupported content, non-kids comments, fullscreen, and known approved videos. No stale approval. No repeated overlay blinking after attachment. If an approved lesson is falsely blocked, keep issue open.
3. Test permitted apps, notification shade, system settings, permission revocation, actual rule expiry, split screen, PiP, rotation and lock/unlock. No stuck or touch-through overlay.
4. Verify UI: modal picker, clear activation, stable ordering, actual plant animation and focus time; all screens, EN/HI, dark/light, 200% fonts, TalkBack. Confirm no ANR and measure actual performance.
5. Complete Kids and caregiver tests in isolated QA, all 24 modes, real backup round trip, widget, alarms and reboot (owner-approved). Compare official Regain under equivalent conditions only after basics pass.
6. Keep commercial release NO-GO until build, device, owner visual acceptance and external production requirements pass.

Do not repeat optimistic completion reports. If any mandatory case fails, capture the failing recording and sanitized diagnostic chain before making the next targeted change. Do not add features merely to increase scope.
