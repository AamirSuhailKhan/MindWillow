# Feature Completeness & User Journey Audit

Audited every file in `core/`, `app/`, `backend/`, and `website/` as of Milestone 9.

## End-to-End User Journeys

| Journey | Implementation Status | Verified Locally | Physical Device Verified | Notes |
|---|---|---|---|---|
| **1. First-Launch Onboarding** | Complete | Compiled & linted | Pending phone | 3-slide `HorizontalPager` disclosing local storage, optional accessibility, and emergency access. |
| **2. Free Focus Session + Strict Delay + Pomodoro** | Complete | Core clock & app tests pass | Pending phone | 5–180 min slider, 15/25/50/90 presets, subject picker, strict 10s exit delay, Pomodoro auto-cycle, completion dialog. |
| **3. Ambient Focus Audio (3 Modes)** | Complete | Compiled & linted | Pending phone | Soft Rain WAV + synthesized Forest Wind & Warm Study Hum (`AudioTrack`); stops automatically on background/session end. |
| **4. App Blocking, Study Allowlist & Mindful Pause** | Complete | Core & app tests pass | Pending phone | `BlockScreen` (`LazyColumn`, app icons, search, filters, limits, 5s pause) + `FocusAccessibility` + `BlockingOverlay`. |
| **5. Emergency Access & Safety Protections** | Complete | Core safety tests pass | Pending phone | Dialer, SMS/Safety, Settings, Installers, Launcher, IMEs protected; 60s per-app emergency access always free. |
| **6. Shorts / Reels / Browser Blocking** | Experimental | Core regex/URI/ID tests pass | Pending phone | Resource-ID & browser URL-bar heuristics; must test on real Play Store app versions before selling. |
| **7. Study Planner, Tasks, Subjects, Exams & Calendar** | Complete | Core & app tests pass | Pending phone | 7-day calendar strip, tasks with subject/priority, multi-exam `DatePickerDialog`, recurring/overnight schedules via `TimePicker`. |
| **8. Analytics, Virtual Garden, Achievements & Share** | Complete | Core & app tests pass | Pending phone | `Today` / `7d` / `30d` focus chart, `GardenIllustration`, 7 real DB achievements, `UsageEvents` time + open counts, text share. |
| **9. Hindi / English & Dark / Light Theme** | Complete | Resource lint 0 errors | Pending phone | `values-hi` + `LocaleHelper` + `bundle.language.enableSplit = false` + `FocusAccessibility` overlay localization + dynamic edge-to-edge bars. |
| **10. Home-Screen Widget** | Complete | Resource & manifest verified | Pending phone | `FocusWidgetProvider` updates on `Store` snapshot changes and opens Focus tab on tap. |
| **11. Rewarded Ad (18+, UMP, SSV) & Crash Recovery** | Complete | Backend 7/7 tests pass | Pending phone & AdMob | Awaits `MobileAds.initialize`, blocked during active focus, Keystore AES-256-GCM vault, `pending_spends` recovery + `/refund`. |
| **12. Monthly Subscription & Cross-Reinstall Restore** | Complete | Backend mocked Play tests pass | Pending Play Console | Billing `8.3.0` (`enablePrepaidPlans`), 5-min Play API cache, `restore: true` transfer (3/30d cap). |

## Placeholder / Dead-Code Check
- **Zero dummy buttons or fake analytics** in `app/` or `core/` (`StatsScreen` queries actual `sessions` and `usage_daily` tables only).
- **Website legal notices (`[OPERATOR_NAME]`, `[SUPPORT_EMAIL]`, `[EFFECTIVE_DATE]`):** Explicitly left as operator placeholders in `website/privacy.html` and `website/terms.html` until owner provides legal details in Phase 7.
