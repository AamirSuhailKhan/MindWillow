# MindWillow — Provisional Google Play Store Listing & Policy Draft

> **STATUS:** `EXTERNAL_CONFIGURATION_REQUIRED` — Subject to final brand-name availability verification, legal review, owner logo sign-off, and live Play Console setup before submission.
> **Application Package:** `com.stillfocus.app` · **Version:** `2.3.0` (`versionCode = 4`)

---

## 1. Store Listing Metadata (Play Console Field Drafts)

- **App Title (`<= 30` chars):** `MindWillow` *(10 chars · provisional brand)*
- **Short Description (`<= 80` chars):**
  `Calm focus timer, study planner & app boundaries that grow your living garden.` *(79 chars)*
- **Category:** `Productivity` *(or `Education` depending on final primary store positioning)*
- **Primary Contact Email:** `[SUPPORT_EMAIL]` *(Owner action required)*
- **Privacy Policy URL:** `https://[YOUR_DOMAIN]/privacy.html` *(from `website/privacy.html`)*
- **Website / Support URL:** `https://[YOUR_DOMAIN]/support.html` *(from `website/support.html`)*

### Full Description Draft (`<= 4,000` chars)

```text
MindWillow helps students, professionals, and families step away from digital noise and build calmer daily study habits—offline-first, transparent, and free of manipulative streaks or mandatory accounts.

CORE TOOLS INCLUDED FREE & OFFLINE
• Focus Timer, Stopwatch & Pomodoro: Run 1 to 720-minute countdowns, pause/resume cleanly, pick a subject, set a session intention, or auto-transition into 5-minute or 15-minute breaks.
• Living Botanical Garden: Watch 8 hand-crafted plant species (Jade Succulent, Fern, Bonsai, Sunflower, Daisy, Lavender, Tulip, and Cherry Blossom) respond continuously as real focused minutes accumulate. Completed focus sessions plant permanent entries in your calm landscape with date, duration, subject, and intention notes.
• 24 Focus & Wellbeing Modes: Activate curated modes including Study Mode, Deep Focus, Pomodoro Study, Exam Mode, YouTube Study, Browser Study, Gaming Detox, Social Media Detox, Reading Mode, Digital Minimalist, Safe Browsing, Morning Routine, Sleep Mode, and Custom modes with quick session templates.
• Gentle App & Web Boundaries: Block selected distracting apps, set daily minute caps or opening limits, pause briefly with a 5-second Mindful Breathing screen, filter supported Shorts/Reels views, or allowlist trusted study websites in supported browsers.
• Study Library & Local Planner: Keep an approved list of official channels, lectures, and playlists for YouTube Study sessions; organize daily tasks, chapters, exam countdowns, recurring schedules, and deterministic local timetables.
• Usage Insights & Backups: Review 1-day, 7-day, or 30-day screen time and focus totals on-device alongside encrypted-free JSON backup export and restore.
• Kids Mode & Caregiver Controls: Isolate child sessions inside an ad-free Kids view with salted PBKDF2 caregiver PIN protection, School & Bedtime windows, approved-app lists, offline breathing/math/reading/sketch activities, and guided links to official YouTube Kids and Google Family Link settings.
• Bilingual Interface: Switch cleanly between English and हिन्दी (Hindi), Light Sanctuary and Dark Canopy themes, portrait and landscape layouts.

OPTIONAL ACCESSIBILITY DISCLOSURE & LIMITATIONS
MindWillow requests Android AccessibilityService permission only after explicit on-device disclosure and your approval in Android System Settings. It inspects only the foreground package name and, when enabled by you, supported short-video or supported browser URL bar elements on-device to enforce the boundaries you configured. MindWillow never uploads accessibility data, browsing history, screenshots, or keystrokes off your phone.

Because Android security and third-party app updates vary by device and OEM software, voluntary app/content boundaries are assistive tools rather than guaranteed parental filters or unbypassable locks. Uninstalling or changing Android settings remains under owner device control.
```

---

## 2. Graphic Assets Prepared Under `docs/play-assets/`

| Asset | Dimensions | File | Honest Notice |
|---|---|---|---|
| **App Store Icon** | `512 × 512` PNG (`RGB`) | [mindwillow-icon-512x512.png](mindwillow-icon-512x512.png) | Provisional geometric Botanical Arch artwork pending owner approval |
| **Feature Graphic** | `1024 × 500` PNG (`RGB`) | [mindwillow-feature-graphic-1024x500.png](mindwillow-feature-graphic-1024x500.png) | Labeled provisional store banner; not a device screenshot |
| **Phone Screenshots** | 2–8 × `720×1600`+ PNG/JPEG | **PENDING OWNER CAPTURE** | Do not upload synthetic web renders as phone screenshots; capture real frames during Manual Acceptance |

---

## 3. Release Notes Draft (`v2.3.0`, `versionCode = 4`)

- Unified **MindWillow** Botanical Sanctuary experience with 8 responsive plant specimens and persistent focus landscape.
- Hardened Accessibility Shield overlay stability, split-screen multi-pane enforcement, and browser/YouTube Study allowlists.
- Added offline interactive Kids Mode activities, salted PBKDF2 Keystore PIN vault recovery, deterministic Study Planner timetables, and full English / हिन्दी parity.

---

## 4. App Access & Reviewer Notes Draft

- **Login Credentials Required:** None for core functionality. MindWillow works completely offline with no email, phone number, or cloud login.
- **Caregiver Parent Area:** Unlocked by user-created PIN only if configured on that installation. No factory bypass or backdoor exists; reviewers can set a temporary test PIN inside **Shield > Kids / Parent > Set up Parent PIN**, verify approval controls, and clear it cleanly inside Parent settings.
- **Flavors Note:** Submit **`adfreeRelease`** (`ADS_ENABLED = false`) for child/family/offline-only tracks (`0` AdMob/UMP/AdServices/`AD_ID` SDK components). Only submit **`monetizedRelease`** (`ADS_ENABLED = true`) after completing live UMP consent, `app-ads.txt`, Adult `18+` declaration alignment, Cloudflare D1 deployment, and Play Console product verification (`stillfocus_monthly`).
