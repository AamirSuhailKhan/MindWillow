# Timer, Audio, Alarms & Background Reliability Report — FocusUp V2.1 (`777a9a6`)

**Sources Audited:** `Store.kt`, `FocusScheduler.kt` (`1-97`), `FocusAlarmReceiver.kt` (`1-25`), `BootReceiver.kt` (`1-28`), `MainActivity.kt:128-131, 221-233, 341-345, 452-455`, `AmbientAudio.kt` (`1-110`), `FocusQuickTileService.kt` (`1-119`), `FocusWidgetProvider.kt` (`1-83`), `AndroidManifest.xml:4-12`.
**Device Checks:** Physical Infinix NOTE 50X 5G (Android 16 / API 36), `active_notifications.txt`, `dumpsys activity services` (`task-2685`), `dumpsys appwidget`, `am kill` process-death test, `cmd appops`.

---

## 1. Verified Passing Foundations

1. **Epoch-Based Timer Math & Process-Death Survival:** Active focus sessions persist `started_at` / `target_duration` / `elapsed` in SQLite `sessions` + `active_mode`. Hardware `am kill` process-death recovery preserved the running session timer cleanly without resetting progress or losing elapsed time.
2. **Focus Countdown, Pause/Resume & Stopwatch Core State (`18d`, `18f`, `18j2`):** Countdown, pause (`18f_focus_paused.png`), resume, and Stopwatch (`18j2_stopwatch_running.png`) operate cleanly while foregrounded.
3. **Strict Commitment Countdown UI (`18g_strict_end_dialog.png`):** On the Focus screen itself, ending an active strict session enforces the 10-second `Hold on — Strict Commitment Active` countdown before termination.

---

## 2. Background & Timer Defects Exposed

| Issue | Severity | Component | Observed Defect & Impact |
|---|---|---|---|
| `FU-005` | **P1** | `FocusScheduler.kt:59-84`, `MainActivity.kt` | `POST_NOTIFICATIONS` permission is **never requested** (`granted=false`, notification channel `importance=NONE userSet=false` in `active_notifications.txt:2`). No ongoing chronometer notification exists while a session runs, and completion alerts never surface. |
| `FU-009` | **P1** | `MainActivity.kt:128-131`, `AmbientAudio.kt:33-108` | `MainActivity.onStop()` unconditionally calls `audio.stop()`. Ambient study audio cuts off the instant a user locks their screen or switches into YouTube Study / a PDF reader; lacks a foreground media service and `AudioFocusRequest`. |
| `FU-010` | **P1** | `FocusScheduler.kt:43-51`, `AndroidManifest.xml:4-12` | `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` are absent from `AndroidManifest.xml`, so `canScheduleExactAlarms()` always returns `false` on Android 12–16 and completion alarms fall back to inexact `setAndAllowWhileIdle()`, slipping under Doze. |
| `FU-012` | **P1** | `FocusQuickTileService.kt:30-50, 110-115` | `onClick()` launches `startModeAsync`/`finishActiveModeAsync` fire-and-forget on `ioScope` and calls `syncTileState()` synchronously afterward, reading stale `store.snapshot.value`; idle subtitle displays generic `"Start"`. |
| `FU-017` | **P1** | `Store.kt:616-617`, `MainActivity.kt:452-455`, `FocusScreen.kt:266-270` | Free Focus countdown & Stopwatch insert `mode_id = "study"`, displaying `"Study Mode"` (`18d`, `18j2`) instead of the user's selected subject/Stopwatch and unexpectedly pulling in `Study Mode` blocking rules. |
| `FU-023` | **P1** | `MainActivity.kt:221-233`, `FocusAlarmReceiver.kt:13-16` | Pomodoro automatic 5-minute break starts strictly inside Compose `LaunchedEffect(snap.lastNaturalFocusEventId)`. When backgrounded or killed at completion time, auto-break fails to run. |
| `FU-004` / `FU-PLAT-01` | **P0 / Platform** | `FocusAccessibility`, Infinix XOS | Device logs revealed `POPUP_BLOCK: deny`, `ACCESS_RESTRICTED_SETTINGS` sideload rejection, `Usf_Hiber` freezing, and 2 prior `DEAD ConnectionRecord` entries (`task-2685`). Users need clear App Info & Infinix Auto-Start / Unrestricted Battery setup steps. |
| `FU-042` | **P2** | `FocusWidgetProvider.kt:40-70` | Widget `id=379` omits `putExtra("open_tab", 1)` on its launch intent (fails to route directly to Focus tab) and relies on 30-min `updatePeriodMillis=1800000` with static text instead of `Chronometer`. |

---

## 3. Unverified Live Background Entry Points (`FU-UNV-01`)

The following surfaces were verified via source inspection and OS registration (`dumpsys`), but live hardware interaction remained unexecuted due to Wireless ADB timeout/reboot boundaries:
- **Physical Reboot Persistence (`BootReceiver.kt:1-28`):** Deferred to avoid cutting Wireless ADB without user preparation.
- **Floating Timer Pill Live Drag (`BlockingOverlay.kt:324`):** Toggle saved cleanly in `settings.xml`; live overlay positioning/drag unverified live (note also overlaps with `FU-001` window flicker if Shield active, and `SmartPanel_handleView` near right edge `y~730`).
- **Quick Settings Tile & Home Widget Live Taps:** Registered in OS services/widgets; manual shade tap & launcher tap deferred.
