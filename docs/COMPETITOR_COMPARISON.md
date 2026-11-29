# FocusUp V2 — Competitor Research & Feature Comparison Matrix

Source-backed research compiled on `2026-11-29` covering **11 Android productivity, wellbeing, and parental-control products** plus **Google Play Families**, **Android Accessibility / VPN policies**, and **India DPDP Act, 2023** constraints. FocusUp is built purely in original Kotlin/Jetpack Compose with zero copied code, branding, or proprietary assets.

---

## 1. Productivity, Wellbeing & Parental Control Comparison Matrix

| Product | Primary Audience | Core Strengths (Verified Features) | Public User Complaints & Gaps | Privacy / Cost / Policy Notes |
|---|---|---|---|---|
| **1. Regain / Rewise** | Students & exam aspirants | Targeted Instagram Reels & YouTube Shorts blocking without blocking full app; Timer / Stopwatch / Pomodoro; ambient audio; floating live timer bubble; Strict Mode; exam-focused focus rooms & leagues; website blocker; screen-time widgets. | Heavy reliance on **Rewise/Regain PRO** subscription for strict mode, YouTube study mode, and website filters; users express anxiety granting Accessibility permissions; tech-savvy users mention safe-mode/force-stop bypasses. | Uses local Accessibility events; requires paid tier for advanced study modes; multiplayer rooms require cloud backend. |
| **2. Stay Focused** | Heavy phone-addiction blockers | Custom app & site blocklists; Strict Mode lock; location-based blocks; Pomodoro & ambient sounds; Reels/Shorts & keyword filtering. | Complex settings UI; aggressive OEM background task killers (Xiaomi/Samsung/Vivo) break scheduled blocks; determined users disable admin/safe mode unless locked tightly. | Freemium / subscription for unlimited profiles & strict locks. |
| **3. AppBlock** | General productivity & routines | Condition triggers (time, Wi-Fi network, GPS location); Strict Mode; Dumbphone-style allowlists; usage tracking & quick stats. | Without Strict Mode, rules are too easy to turn off; Android OEM battery savers terminate background services causing missed schedules; steep pro pricing vs built-in Android tools. | Freemium + paid Pro subscription. |
| **4. Freedom** | Cross-device workers & students | Multi-device synced blocklists (Android + iOS + Mac + Windows); Locked Mode; recurring schedules; website & app blocking. | Expensive annual/recurring subscription relative to native OS timers; background service kills on Android; occasional bypasses via alternative browsers. | Cross-platform cloud sync increases ongoing server cost and subscription fee. |
| **5. Forest** | Students wanting light motivation | Gamified focus timer + virtual trees that wither on exit; allowlist during sessions; session tags; partnered real tree planting. | Novelty fades for severe doomscrolling because there is no hard app/feed lockout; dead trees alone don't stop late-night Reels/Shorts habits. | Paid / Plus model; minimal system intervention (low permission friction). |
| **6. one sec** | Behavioral habit-breakers | Science-backed (Max Planck Institute) breathing pause before impulsive app opens; prompts *"Why open this?"*; selective Shorts/Reels pauses. | Repeated breathing delays frustrate users during urgent work/communication; hard-blocking missing unless paired with focus schedules; requires paid plan for multiple apps. | Lightweight cognitive friction; ~$20/yr Pro pricing. |
| **7. Android Digital Wellbeing** | All Android users (OS built-in) | Zero-cost OS dashboard (screen time, unlocks, notifications); App Timers; Bedtime Mode (grayscale + DND); Focus Mode; Heads Up. | Built for self-regulation only — standard users can pause/delete timers instantly; lacks Reels/Shorts granular blocking, YouTube study filters, or study planners; needs Family Link for child enforcement. | Free on Android; deeply trusted OS permissions. |
| **8. Google Family Link** | Parents supervising children (<13 / OS-supervised) | System-level daily screen limits, downtime/bedtime device lock, Play Store app download approval, per-app limits, Chrome SafeSearch filtering, GPS location & geofencing. | Children can graduate and turn off supervision upon reaching local digital consent age (e.g. 13 globally); cannot monitor third-party app internals/social DMs; requires separate Google child account setup. | Free Google ecosystem tool; cannot be replicated cleanly by third-party non-DPC apps without supervised accounts. |
| **9. YouTube Kids** | Parents of children ages ≤12 | Preschool (≤4), Younger (5–7), Older (8–12) tiers; **Approved Content Only** curated mode; Search Off toggle; built-in sleep timer & watch history. | Automated recommendations occasionally surface odd videos unless **Approved Content Only** is enabled; pre-teens outgrow its UI and move to main YouTube. | Free official Google app; third-party apps cannot inspect or alter its private recommendation APIs. |
| **10. Qustodio** | Cross-platform families | Cross-OS web/app category filtering (adult, gambling, violence); SMS/call & social keyword monitoring; SOS Panic button; parent dashboard. | High annual cost for full features; continuous background local VPN + inspection drains battery on mid/low-end phones; tech-savvy teens can use unsupported browsers/proxies. | Uses `VpnService` + `AccessibilityService` on Android; expensive commercial SaaS pricing; high privacy scrutiny for message logging. |
| **11. Kids Place** | Parents of toddlers / young kids | Locked child launcher sandbox with approved apps only; blocks settings, Play Store, browsers, and optionally incoming calls; simple local PIN exit. | Must be configured on-device (not remote); completely unsuitable for older students needing browsers/school tools; feels restrictive as a permanent launcher replacement. | Free + paid Pro; pure local device kiosk/launcher approach. |

---

## 2. Regulatory, Privacy & Platform Constraints (India + Google Play)

1. **India Digital Personal Data Protection (DPDP) Act, 2023:**
   - Defines a **child as under 18 years of age** (Section 2(f)).
   - Requires **verifiable parental/guardian consent** before processing personal data of a child and **strictly prohibits tracking, behavioral profiling, or targeted advertising toward children (Section 9)**.
   - *Design impact on FocusUp V2:* Local Parent PINs protect on-device caregiver settings, **never** constitute legally verified consent, and FocusUp keeps all child/Kids Mode data strictly local (`0` child telemetry, `0` ad SDK initialization or requests in Kids/unknown-age contexts, `0` hidden monitoring/keylogging/screenshots).
2. **Google Play `AccessibilityService` & Families Policies:**
   - FocusUp explicitly discloses Accessibility usage on-device (foreground package + optional user-enabled study filters), provides immediate opt-out/emergency access, and isolates child modes from ad SDKs (`MobileAds` only runs after adult confirmation).
   - Because Play Console restricts hybrid apps using `AccessibilityService` with child-directed marketing unless certified under Families parental-control rules, FocusUp keeps transparent documentation, disclosure videos, and strict ad-free child isolation before any Play Families or Teen submission.
3. **Google Play `VpnService` Policy:**
   - FocusUp does **not** run a background `VpnService` in v2.0 (preserving battery life and avoiding rootless HTTPS interception), instead using local supported-browser domain inspection + clear unsupported-browser disclosure warnings. An optional local DNS `VpnService` evaluation is documented honestly in `docs/PRIVACY_SAFETY_ASSESSMENT.md`.

---

## 3. Strategic Differentiation Within Our ₹2,500 Budget

- **Unified 24-Mode Engine + Family Safety (No Paid Cloud/AI Needed):** Combines Rewise-style Shorts/Reels/Study modes, "one sec"-style 5s breathing friction, Study Planner + Exam Timetable + Focus Garden, and a safe **PIN + Biometric Parent Area + YouTube Kids boundary mode** inside a single zero-polling engine.
- **Unbeatable Transparent Pricing:** Entire core wellbeing, planner, blocking, and Kids Mode stays **₹0 offline forever**; optional adult **₹15/month FocusUp Plus** (or 1 optional 18+ rewarded ad = 60 advanced minutes) keeps server cost near ₹0 via Cloudflare Worker free tier.
- **Radical Privacy:** No keystroke logging, no screenshot capture, no social DM surveillance, no child ad SDK initialization, and OEM battery-kill self-diagnostics built directly into the app.
