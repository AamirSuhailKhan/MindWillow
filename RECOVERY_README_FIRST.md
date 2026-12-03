> **Superseded for this candidate:** read [DEC02_RECOVERY_README.md](DEC02_RECOVERY_README.md) for the latest input, repairs and verification. The report below is historical.

# FocusUp / MindWillow — enforcement recovery candidate (2 Dec 2026)

**Status: source repair candidate. NOT Android-build-verified, NOT device-verified, NOT launch-ready.**

This is the user's latest uploaded `MindWillow-main (2).zip` with targeted source repairs. Input SHA-256: `1cd7df11159e9bdf3de57b370e8e9e5988f6d9ea94f4627178df76f6314fe614`. It is not the older V2.4 archive. The input did not include `.git`; do not invent a commit identity. Package `com.stillfocus.app`, version 2.3.0 / code 4, database v9, existing signing configuration, and existing backend remain unchanged. Original source ZIP should be preserved separately. No charge, deployment, account registration or changes to a real device were made.

## Confirmed code-level issues and changes

1. **Focus stealing:** current full and partial blocking window parameters lacked `FLAG_NOT_FOCUSABLE`, reintroducing a known risk from the earlier flicker defect. Set the flag for both, preserve opaque touch-consuming windows, remove explicit requests for keyboard focus. Android system Home/Back and permission controls remain available. The exact device-level flicker cause is still unconfirmed; hardware test is mandatory.
2. **Wrong foreground identity:** old observer could use stale own-Activity state, any large system window, unrelated active roots, and a five-second cached window-event package. Foreground application evidence now takes precedence; shade must be active/focused; real application roots must match the evaluated package; recent event hints alone cannot dismiss an attached restriction. Distinct same-app panes and stable pane keys reduce duplicate overlays. Primary host geometry changes update in place rather than detaching.
3. **YouTube loading bypass:** deleted the explicit 1.2-second `ALLOW` for unknown Watch metadata and prevented an old adult temporary pass from bypassing YouTube Study. Unknown and unapproved content is denied; comments without underlying approval are denied even if the Comments preference is off. Scope owner/title fields to recognized content metadata, not arbitrary feed text; only match specific video/playlist approvals on appropriate surfaces. This is intentionally more conservative: approved resources may be falsely blocked on unsupported versions. Display-name/title matching remains best-effort, not cryptographic or stable-ID verification; do not claim universal classification or all educational content access.
4. **Enforcement cost:** preflight full-package blocks and protected apps before inspecting content; read persisted timed-block state from the immutable published snapshot; cache per-service boot count; bound BFS queue/time and reduce redundant anchors. Clear temporary adult passes on session change. These reduce identifiable hot-path work; they do not establish that the historical ANR is resolved or measure real latency.
5. **Manual-block persistence/UI:** do not clear an existing rule when a new selection has no valid packages. Reject partial selection acceptance and return actual preference commit result. Send timed-block UI callbacks on the main dispatcher. Show disabled/unavailable status and a save-failure message; do not silently report success. Add Show more so the selector is not limited to its first 12 results.
6. **Mode ordering:** this archive already contains schema v9 `display_order`, stable list keys and update-in-place storage. Preserve that implementation. The old V2.4 ordering defect is not assumed to still exist here. Still test editing all modes, restart and backup.
7. **Visual changes:** Home gains genuine Start focus and Block apps navigation. Navigation names become Home / Focus / Block / Plan / Progress in EN/HI. The focus timer now puts a 218dp illustrated botanical landscape with a large actual time-driven specimen above timer text and growth progress, rather than a small 96dp plant alongside the dominant ring. Pause/idle avoids unnecessary sway. Garden records require a finished focus session meeting its recorded planned duration; deduplicate session IDs, display at most 18 specimens and accurately count eligible records. An empty garden no longer depicts an unearned plant. This conservative rule does not yet define rewards for arbitrary stopwatch milestones or Pomodoro aggregate rewards. No full redesign of every route is claimed.
8. **Diagnostic portability:** explicitly use `java.util.ArrayDeque` for the diagnostic ring buffer, allowing the available Kotlin 1.9 compiler to compile the core.

## Research and technology decision

Retain native Kotlin/Compose, SQLite, Android AccessibilityService/WindowManager and Cloudflare Workers/D1. No evidence justifies replacing the whole stack. Android documents that accessibility overlays can intercept interactions without making underlying windows uninspectable, and identifies blocking I/O and synchronous Binder calls as ANR risks. A non-focusable overlay does not receive hardware key focus; system navigation remains permitted. See:
- https://developer.android.com/reference/android/view/accessibility/AccessibilityWindowInfo
- https://developer.android.com/reference/android/accessibilityservice/AccessibilityService
- https://developer.android.com/reference/android/view/WindowManager.LayoutParams#FLAG_NOT_FOCUSABLE
- https://developer.android.com/topic/performance/anrs/diagnose-and-fix-anrs

Ordinary Android accessibility enforcement cannot guarantee zero initial launch frames, continued enforcement while the OS disables the service, or complete control over YouTube's recommendations. Kids safety must be independently verified; do not rely on FocusUp as a sole parental safety mechanism before acceptance.

## Verification actually performed here

- 57/57 pure Kotlin test methods passed using the installed Kotlin 1.9 compiler and a temporary local assertion/reflection runner (JUnit-style assertions mapped to Kotlin assertions; **not** the actual Gradle/JUnit engine). Includes five new `RecoveryEnforcementTest` methods. Existing 17 bundled V2.4 regression scenarios also executed inside one test method. Repeated loops are simulated policy calls, not phone launches.
- 10/10 Node backend tests passed using `node --test backend/test/*.test.mjs`.
- Kotlin PSI syntax parser parsed 65 main-app/core Kotlin files with zero syntax errors. This is syntax-only, not Android or Compose type checking.
- EN/HI string/plural key and type parity checked. See logs in `artifacts/recovery-2026-12-02/`.
- Gradle build attempted on final code; blocked by `UnknownHostException: services.gradle.org` while downloading Gradle 8.13. This environment has no Android SDK or ADB. No APK, lint, Android UI/instrumentation, signing or physical tests were produced.
- No evidence of owner visual approval, current ANR resolution, universal content filtering or Regain superiority. The final full app audit, secondary-screen redesign, all 24 mode checks, complete caregiver/YouTube Kids checks, performance and commercial setup remain open.

## Install in the existing Windows project without data loss

Prefer applying the accompanying exact patch to the matching latest repository instead of overwriting a newer working tree. First preserve any newer local changes; run `git apply --check <patch-path>` from `C:\Users\aamir\FocusUp`. If it passes, `git apply <patch-path>`. If it fails, review/merge the differing files, do not force it. Alternatively open this source archive in a separate temporary folder and review the changes before merging into the existing repository. Preserve the original Gradle/Android SDK local configuration and original debug signing key. Do not uninstall or clear the phone app, and never change caregiver credentials for tests. Do not run the old APK.

From the root of the merged project:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\verify-recovery.ps1
```

After successful build, record the exact Git state and APK hash. On the phone, enable Wireless Debugging through normal Android settings and connect using the current IP:port. Enter any pairing code locally; never share it. Use the optional `-Install` switch only after confirming device and signature. If signature mismatch occurs, stop without uninstalling. Review the new Build Information UI already included in the baseline.

## Non-negotiable physical release gate

| Test | Required observation |
|---|---|
| Independent 15-minute block, FourPlayers | 30 openings, Home/Recents, immediate/5s/15s/60s reopening; no continued unauthorized access |
| Full-app block, Study Mode | Same repeated launches with YouTube and Instagram; no repeated flicker after attachment |
| YouTube Study | Empty approvals denies access; approved known lesson may play; unknown, entertainment, Home, Shorts and enabled comments blocked; 30 app-switch cycles; verify fallback if approved lesson not recognized |
| Allowed apps and Android controls | Always usable within the configured rule; no stuck overlay; normal permission revocation works |
| Expiration, lock/unlock, multi-window | Actual expiration restores access where no other rule applies; test PiP/split-screen and notification shade |
| Mode edit | Built-in order unchanged across edits, restart, preset reset and backup |
| UI | Actual native screenshots and plant growth video, pause/resume/background restoration, light/dark, Hindi/English, 200% fonts |
| ANR/performance | Actual logs and traces; repeated startup and navigation measurement; zero observed ANRs in defined workload |
| Caregiver/Kids | Isolated synthetic QA data, official YouTube Kids, full allowance and safe exit; no personal credential changes |
| Release | Both flavors compile/test/lint, physical acceptance, owner approval, verified signed artifact and external Play/Cloudflare/privacy gates |

If a test fails, retain the failing recording and sanitized log; reopen the issue. Do not claim launch readiness. No additional features should be added before these gates pass.

Historical screenshots, videos, APKs, raw UI dumps and caches were omitted from the compact archive; they remain in the original input archive. Historical reports included in docs may describe older builds and are not evidence for this patch.
