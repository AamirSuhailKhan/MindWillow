# Competitor Feature Comparison & Gap Analysis

Verified against publicly available Android features, Play Store descriptions, and public user feedback (compiled 2026-11-28) for **Regain Study Focus**, **Stay Focused**, **AppBlock**, **one sec**, **Forest**, **Freedom**, and **Android Digital Wellbeing**.

---

## 1. Feature Comparison Matrix

| Capability | StillFocus (Current Build) | Regain | Stay Focused | AppBlock | one sec | Forest | Freedom | Digital Wellbeing |
|---|---|---|---|---|---|---|---|---|
| **Offline Focus Timer + Strict Exit Delay** | Yes (10s strict delay + monotonic clock) | Yes (lockout) | Yes (Strict Mode) | Yes (Strict Mode) | Yes (Focus Times) | Yes (Tree withering) | Yes (Locked Mode) | Basic Focus Mode |
| **Pomodoro Cycling (25m/5m)** | Yes (auto-cycle toggle + completion prompt) | Yes | Yes | Manual schedules | No | Yes | Schedules | No |
| **App Blocking (Blocklist + Study Allowlist)** | Yes (both Blocklist & Allowlist) | Yes | Yes | Yes ("Dumbphone" allowlist) | Yes | Allowlist | Yes | Pause apps only |
| **5s Mindful Breathing Pause** | Yes (`buildMindfulPause` breathing circle) | No | No | No | Core product | No | No | No |
| **Daily Usage Limits & App Open Counts** | Yes (`UsageEvents` duration + launch count) | Usage limits | Time + open count | Time + open count | No out-of-box daily cap | Duration stats | Schedules | App Timers (time only) |
| **Reels / Shorts / Feed Filtering** | Experimental (view-ID heuristics) | Yes | Yes | Keyword/URL | Yes | No | Website only | No |
| **Website Blocking** | Experimental (browser URL-bar heuristic) | Yes | Yes (VPN/Accessibility) | Yes | Yes | No | Yes (VPN) | No |
| **Recurring & Overnight Schedules** | Yes (Material 3 TimePicker) | Yes | Yes + Location | Yes + Location/Wi-Fi | Yes | No | Yes | Bedtime Mode |
| **Study Planner (Tasks, Subjects, Multi-Exam, 7d Strip)** | Yes (local SQLite) | Partial (tags/schedule) | No | No | No | Tags only | No | No |
| **Virtual Garden & Achievements** | Yes (`GardenIllustration` + 7 DB badges) | Visual/streaks | Streaks | Streaks | Streaks | Multi-species trees | No | No |
| **Offline Ambient Sounds** | Yes (3 offline soundscapes) | Yes | No | No | No | Yes | No | No |
| **Hindi + English In-App Switching** | Yes (`values-hi` + `LocaleHelper`) | Partial/OS | Limited | Multi-lang | Multi-lang | Multi-lang | English-first | System OS |
| **Home-Screen Widget** | Yes (`FocusWidgetProvider`) | Yes | Yes | Yes | Yes | Yes | No | Yes |
| **Zero-Cost Offline Core / No Forced Ads** | Yes (`₹0` core; `₹15/mo` proposed Plus; optional 18+ rewarded ad) | Freemium (`Pro`) | Freemium | Freemium | Freemium (`~$20/yr`) | Paid/Plus | Paid sub | Free (OS) |
| **Multiplayer Study Rooms / Cross-Device Sync** | Deferred (budget/infrastructure scope) | Yes | No | Cross-device (pro) | Cross-device | Plant Together | Cross-device VPN | No |

---

## 2. Common Public User Complaints & How StillFocus Addresses Them

1. **Aggressive OEM Battery Killing (Regain, Stay Focused, AppBlock, Forest):**
   - *Complaint:* Xiaomi/Samsung/Realme/OnePlus kill AccessibilityService in background so blocks silently fail.
   - *StillFocus action:* Zero-polling idle service (`0%` background ticks when idle or screen off) + proactive `PowerManager.isIgnoringBatteryOptimizations` warning card in `BlockScreen` with manufacturer-specific Battery settings shortcut.
2. **Over-Strict Lockouts & Emergency Access Risks (Regain, Stay Focused, AppBlock):**
   - *Complaint:* Users accidentally lock themselves out of banking, OTPs, calls, or settings during urgent moments.
   - *StillFocus action:* Always-free 60-second per-package emergency bypass, protected system/dialer/settings/launcher/IME/SafetyHub packages, and non-trapping 10-second voluntary strict delay.
3. **"Open Anyway" Bypass Fatigue vs Hard Blocking (one sec):**
   - *Complaint:* Pure breathing delays are easy to tap through late at night; hard blockers feel punitive when not studying.
   - *StillFocus action:* Combines **both**—a gentle 5-second breathing pause outside study sessions AND firm Focus/Schedule/Daily-limit boundaries during study sessions.
4. **Restore & Purchase Friction (Stay Focused, AppBlock):**
   - *Complaint:* Paid access lost across reinstalls or unclear subscription states.
   - *StillFocus action:* Keystore-encrypted bearer recovery code (`SecureVault`) + cross-reinstall Google Play ownership transfer (`restore = true`) + crash-safe `pending_spends` recovery & idempotent `/refund`.

---

## 3. Features Implemented From This Audit (Zero Added Infrastructure Cost)

- Added **5-Second Mindful Breathing Pause** (`BlockingOverlay.buildMindfulPause` + `shouldTriggerMindfulPause`).
- Added **Study Allowlist Mode** (`allowlist_mode` in `BlockScreen` + `blockReason(..., allowlistMode)`).
- Added **Daily App Launch Count Tracking** (`aggregateUsageDetails` in `Rules.kt`, shown in `BlockScreen` and `StatsScreen`).
- Added **Pomodoro Auto-Cycle (25m → 5m)** & **Session Complete Reflection Dialog**.
- Added **OEM Battery Optimization Diagnostic Card** in `BlockScreen`.
- Added **Tactile Haptic Feedback** and **Offline Study Summary Sharing** (`Intent.ACTION_SEND`).

*(Note: Live app-blocking reliability and YouTube/Instagram/Facebook heuristic coverage remain pending physical phone testing in Phase 6.)*
