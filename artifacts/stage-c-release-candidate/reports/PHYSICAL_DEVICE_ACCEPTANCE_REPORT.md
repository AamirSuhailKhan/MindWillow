# Physical Device Acceptance Report — FocusUp V2.2 Release Candidate

**Target Hardware:** Infinix NOTE 50X 5G (`Infinix X6857B`, Android 16 / API 36)
**ADB Probe at Stage C Close:** `adb devices -l` -> **`0` devices attached** (Wireless ADB disconnected prior to Stage C execution; `Sdk\system-images` also empty on workstation).

---

## 1. Honest Hardware Verification Boundary

- In Stage A (baseline `777a9a6`), supervised Infinix NOTE 50X 5G checks captured baseline behavior (`app-debug-777a9a6.apk`, `45` screenshots, `logcat`, `dumpsys meminfo`, `am start -W`, `gfxinfo`).
- During Stage C, **no physical device or Android emulator was attached**, so post-fix Stage C changes across code, UI, FGS audio, notifications, tile/widget, pills, and live accessibility **have not yet been re-executed on Infinix hardware**.
- Per strict non-fabrication policy, **zero** Stage C hardware tests are claimed `DEVICE VERIFIED`. All hardware-only items remain tracked transparently as `FIX IMPLEMENTED` / `UNIT VERIFIED` / `UNVERIFIED (FU-UNV-01)`.

---

## 2. Windows Step-by-Step Reconnect & Supervised Acceptance Protocol

Once the user reconnects the Infinix NOTE 50X 5G over USB or Wireless ADB (`Developer options > Wireless debugging`), execute these commands from `C:\Users\aamir\FocusUp`:

```powershell
# 1. Pair (if first time) and connect over Wireless ADB
adb pair <PHONE_IP>:<PAIR_PORT>
adb connect <PHONE_IP>:<DEBUG_PORT>
adb devices -l

# 2. Install adfree debug RC cleanly preserving existing SQLite & Keystore data
adb install -r app\build\outputs\apk\adfree\debug\app-adfree-debug.apk
adb shell dumpsys package com.stillfocus.app | Select-String "versionCode|versionName"
```

### Supervised Manual Acceptance Checklist (`FU-UNV-01`)
1. **Restricted Settings (`FU-004`):** If Android 16 greys out Accessibility for a direct APK install, open FocusUp **App Info > 3-dot menu > Allow restricted settings**, enable **Digital Shield**, and verify `Shield` card switches to active Matcha state and tapping Switch opens **Manage Digital Shield** (`FU-007`) instead of consent loop.
2. **Sustained Blocking Overlay (`FU-001`, `FU-047`):** Start `Study Mode`, open `Maps` or `YouTube`, leave overlay visible `>= 60s`; confirm zero 1s self-destruct flicker, clean Back / Home exit, and 0 fatal `logcat` exceptions.
3. **Strict Mode, Reading Allowlist & Transitions (`FU-002`, `FU-025`):** Activate `Study Mode` with Strict `ON`, attempt switching modes or tapping Quick Settings Tile/Widget; verify 10s exit delay cannot be skipped. Attempt `Reading Mode` when Kindle/Books/Adobe are uninstalled -> verify Safe Allowlist Review sheet prevents lockout.
4. **Notifications, Audio FGS, Alarms, Tile & Widget (`FU-005`, `FU-009`, `FU-010`, `FU-012`, `FU-023`, `FU-042`, `FU-044`):** Verify notification permission prompt, ongoing live notification chronometer, ambient sound playback surviving home-screen backgrounding & pausing during call/media focus loss, Pomodoro background transition while screen is off, Quick Tile toggle sync, Widget opening `Focus` (`open_tab=1`), and Floating Pill drag/hide/bounds around XOS `SmartPanel`.
5. **Post-PIN Caregiver Kids Mode, YouTube Study & Browsers (`FU-013`, `FU-014`, `FU-016`, `FU-040`):** Unlock Parent Area (user enters PIN manually), toggle Kids Mode, confirm YouTube redirects to YouTube Kids, test Chrome `browser_study` scroll-hidden omnibox (`HOST_NULL` fails closed, NTP allowed), verify YouTube Study empty-allowlist fail-closed prompt, and test UI visually in Light/Dark, EN/HI, Landscape (`NavigationRail`), IME open (`Save domains`), and `1.3x–2.0x` font scaling.
6. **Process Death, Reboot & Telemetry (`FU-019`, `FU-020`):** Run `am kill com.stillfocus.app`, supervised device reboot (`BootReceiver`), and re-measure `am start -W` and `dumpsys meminfo com.stillfocus.app` into `docs/VERIFICATION.md`.
