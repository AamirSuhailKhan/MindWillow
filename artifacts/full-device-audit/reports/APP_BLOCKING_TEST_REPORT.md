# App Blocking, Time/Open Limits & Overlay Reliability Report — FocusUp V2.1 (`777a9a6`)

**Test Target Hardware:** Infinix NOTE 50X 5G (`Infinix X6857B`, Android 16 / API 36)
**Sampled Blocked Package:** `com.JindoBlu.FourPlayers` (`1 2 3 4 Player Games`)
**Installed Games/Distraction Targets Verified via `pm list packages -3`:** `com.JindoBlu.FourPlayers`, `com.dts.freefiremax`, `com.ludo.king`, `com.wildspike.wormszone`, `com.google.android.youtube`, `com.instagram.android`, `com.android.chrome`, `com.brave.browser`.

---

## 1. Android 16 Permission & Infinix OEM Gate Findings (`FU-004`, `FU-PLAT-01`)

Before Accessibility blocking could even activate on a sideloaded APK (`adb install -r`):
- **`cmd appops get com.stillfocus.app` output (Step 2430):**
  - `ACCESS_RESTRICTED_SETTINGS: default; rejectTime=+3m8s578ms ago` — Android 13–16 refuses to bind `FocusAccessibility` until the user manually visits App Info -> 3-dot menu -> `Allow restricted settings`.
  - `POPUP_BLOCK: deny` — Infinix XOS blocks background popup/window launches by default.
  - Background stability observation (`task-2685`, `dumpsys activity services`): `ServiceRecord createTime=-32s315ms` alongside **2 prior `DEAD ConnectionRecord`** instances, confirming XOS/OS rebinding churn under background load.
- **In-App Remediation Gap:** `BlockScreen.kt:250-281, 603-624` lacks step-by-step App Info Restricted Settings visual instructions (`FU-004`) and its active `Protection is active` switch mistakenly triggers onboarding `"I agree"` consent again when tapped (`FU-007`, `19_shield_bound.png`).

---

## 2. Live App Blocking Test (`com.JindoBlu.FourPlayers`) — P0 Flicker Defect (`FU-001`)

Once the user manually enabled `FocusAccessibility` (`19_shield_bound.png`), `Blocked (1)` was set to `com.JindoBlu.FourPlayers` and `YouTube Study Mode` was started:

1. **Detection & First Block:** `FocusAccessibility` accurately detected `com.JindoBlu.FourPlayers` on launch, counted `1m today · 2 opens`, and attached `BlockingOverlay`.
2. **CRITICAL P0 FAILURE (`FU-001`):** Captured verbatim in `artifacts/full-device-audit/logs/blocking_flicker_logcat.txt`:
   - `20:37:00.599 -> 20:37:06.729`: **6 consecutive `BlockingOverlay` attach -> `SurfaceFlinger onHandleDestroyed` self-destruct loops** occurred within 6 seconds!
   - Captured mid-loop frame: `artifacts/full-device-audit/baseline/screenshots/19a_blocking_overlay.png` (`35,585 B` white screen transition frame).
3. **Exact Root Cause (`FocusAccessibility.kt:251-259, 727-734`):**
   - `attachOverlay` adds a `TYPE_ACCESSIBILITY_OVERLAY` window **without `FLAG_NOT_FOCUSABLE`**, causing the overlay to become `rootInActiveWindow` (`packageName == "com.stillfocus.app"`).
   - Within ~100–950 ms (`ACTIVE_TICK_MS = 1200ms` or event stream), `evaluate()` inspects `rootInActiveWindow?.packageName == packageName` and hits line 255:
     `if (pkg == packageName ... ) { removeOverlay(); removeFloatingPill(); return }`
   - FocusUp **destroys its own blocking overlay**, revealing `com.JindoBlu.FourPlayers` underneath for ~200 ms, then re-detects it and re-attaches endlessly.
4. **Hardware Impact (`meminfo_active_blocking.txt` vs `meminfo_idle.txt`):**
   - `ViewRootImpl` jumped from **`1` (idle) -> `7` (active blocking)**.
   - `AppContexts` jumped from **`5` -> `14`**, generating garbage & SurfaceFlinger churn (`FU-047`).

---

## 3. App Time Limits, Opening Limits & `UsageTracker` Audit

- **Positive Fix Verified in Code (`UsageTracker.kt`):**
  - `queryWindowUsage` uses a 12-hour lookback window to avoid losing foreground launches that crossed midnight or window boundaries, and on-device UI confirmed `com.JindoBlu.FourPlayers` incremented cleanly to `1m today · 2 opens`.
- **Bypass / Reliability Risks:**
  1. **Memory Bloat (`FU-019`):** `AppIconCache` (`UsageTracker.kt:34-61`) caches unscaled `BitmapDrawable` instances inside an unbounded `ConcurrentHashMap`.
  2. **Mindful Pause Broken by `FU-001`:** 5-second pause countdown in `BlockingOverlay` cannot survive 1.2s self-destruction.
  3. **Inaccurate Gaming Catalog (`FU-041`):** Pre-built `Gaming Detox` misses `com.dts.freefiremax`, `com.ludo.king`, `com.JindoBlu.FourPlayers`, and `com.wildspike.wormszone` on the user's actual device.
  4. **Empty `Reading` Allowlist Hazard (`FU-025`):** `reading` allowlists `kindle`, `books`, `adobe` (0/3 installed -> locks all user apps).
  5. **Hardcoded Unsorted App List (`FU-048`):** `104` third-party apps render alphabetically without category chips or pinned blocked apps at top (`06_shield_app_list.png`).
