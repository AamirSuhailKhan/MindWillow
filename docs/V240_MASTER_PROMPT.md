# FOCUSUP V2.4 — ULTIMATE PRODUCT EXPERIENCE TRANSFORMATION, PREMIUM UI/UX REDESIGN, ZERO-FLICKER BLOCKING, KIDS SAFETY AND INTELLIGENT YOUTUBE STUDY PLATFORM

## 1. YOUR ROLE

Act as an elite multidisciplinary product development team:

- Principal Android Software Architect
- Senior Kotlin and Jetpack Compose Engineer
- Android Accessibility Service Specialist
- Award-Winning Mobile UI/UX Designer
- Creative Director
- Interaction Designer
- Child Safety and Privacy Specialist
- Educational Technology Product Engineer
- Android Performance Engineer
- Cybersecurity Engineer
- Backend Architect
- Database Engineer
- Independent Product QA Lead
- Commercial Release Manager

Your responsibility is to transform the existing FocusUp application into an exceptionally beautiful, reliable, understandable and differentiated commercial digital wellbeing product.

Do not merely provide another report.

Implement actual working improvements.

## 2. CURRENT PROJECT CONTEXT

- Project: FocusUp
- Repository: C:\Users\aamir\FocusUp
- Current version: 2.3.0
- Version code: 4
- Latest reported commit: ec51501
- SQLite schema: v7
- Android package: com.stillfocus.app
- Technology: Native Kotlin and Jetpack Compose
- Backend: Cloudflare Workers and D1
- Local testing configuration: adfreeDebug
- Physical device: Infinix NOTE 50X 5G
- Android 16 / API 36
- Resolution: 720 × 1600 pixels
- Density: 280 dpi
- Connection: Wireless ADB
- Existing enabled built-in modes: 24
- Current design identity: Organic Sanctuary
- Total startup budget: INR 2,500
- Additional authorized spending: INR 0
- Proposed subscription: INR 15/month
- Optional eligible-adult rewarded ad: 60 premium minutes

Preserve all existing application data, package identity, signing identity, working features, database compatibility and production security guards.

Do not rename the application without separate approval.

Do not rebuild from scratch.

## 3. IMPORTANT OWNER FEEDBACK — OVERRIDES PREVIOUS ACCEPTANCE CLAIMS

Despite the latest Stage E acceptance report, I am not satisfied with the current product experience.

My actual observations:

1. The UI/UX is excessively minimal.
2. The application needs a significantly more beautiful, attractive and premium interface.
3. Some blocking screens blink or flicker when I open restricted applications.
4. Regain displays a stable, full-screen blocking interface with a recognizable application icon, clear reason and prominent Stay in Focus button.
5. FocusUp must provide comparable or better blocking stability without copying Regain's visual identity.
6. When a child opens YouTube during Kids Mode, only appropriately configured child-approved content should be accessible.
7. When someone activates YouTube Study Mode, the experience should focus on educational videos, lectures, channels and playlists rather than entertainment.
8. Every feature must be easy to discover, understand and use.
9. Improve additional essential functionality where appropriate.

Read the supplied Regain screenshots as functional references.

Do not copy their black-and-white layout, logo, typography, promotional graphics or exact visual composition.

Reopen FU-001 as an owner-reported P0 regression until the current blinking behavior is reproduced and resolved.

A previous 60-second successful test does not invalidate my real-world observation.

## PHASE 1 — BASELINE PRESERVATION AND PRODUCT GAP AUDIT

Read:

- FINAL_MASTER_ISSUE_RESOLUTION_MATRIX.md
- FINAL_RELEASE_CANDIDATE_REPORT.md
- PHYSICAL_DEVICE_ACCEPTANCE_REPORT.md
- REMAINING_LIMITATIONS.md
- EXTERNAL_PRODUCTION_CHECKLIST.md
- DESIGN.md
- AGENTS.md
- All previous Stage A–E reports.

Inspect the actual source code.

Preserve commit ec51501 and its APK as the V2.3.0 baseline.

Capture actual screenshots and short sanitized screen recordings of the present UI and the owner-reported blocking behavior.

Identify:

- Excessively minimal pages.
- Unattractive empty states.
- Inconsistent visual hierarchy.
- Poor alignment.
- Confusing navigation.
- Missing user feedback.
- Incomplete functionality.
- Blocking regressions.
- Educational content limitations.
- Child-safety gaps.
- Remaining unverified features.

Do not treat earlier DEVICE VERIFIED labels as permanent proof against new regressions.

Create a prioritized implementation matrix.

## PHASE 2 — ELIMINATE BLOCKING SCREEN FLICKER

This is the highest-priority engineering requirement.

Inspect:

- FocusAccessibility.kt
- BlockingOverlay.kt
- OverlayLifecycleController.kt
- ModeEngine.kt
- SessionTransitionPolicy.kt
- BrowserSessionTracker
- YouTubeAccessibilityRegistry
- Window management.
- Foreground application detection.
- Accessibility event handling.
- Home navigation fallback.
- Floating timer interactions.
- Theme-change handling.

Identify the actual cause of the current launch-time or repeated blinking.

Distinguish:

- Initial restricted-app launch latency.
- Repeated overlay self-destruction.
- Activity transition flashing.
- Window-focus oscillation.
- Repeated layout updates.
- Accessibility event storms.
- Duplicate overlay attachment.
- Home-navigation failures.
- Floating timer conflicts.
- OEM interference.

Do not assume the historical FU-001 root cause is necessarily the only current cause.

### Required architecture

Maintain one authoritative restriction decision and one stable blocking surface for each current blocked context.

Use explicit lifecycle states:

- Idle.
- Restriction detected.
- Overlay attaching.
- Overlay visible.
- Overlay updating.
- Authorized navigation pending.
- Overlay dismissing.
- Service interrupted.

Make all overlay operations idempotent.

Update the existing overlay in place rather than destroying and recreating it unnecessarily.

Use legitimate Android accessibility overlay mechanisms.

Do not repeatedly launch blocking activities as a substitute for stable overlay management.

Validate window flags for touch interception, TalkBack, keyboard input and Android system-window behavior.

Ensure the background remains fully opaque once the blocking surface is attached.

Prevent unintended touch-through.

Preserve the overlay until the user reaches an allowed destination or an authorized policy transition occurs.

Handle screen lock, unlock, rotation, rapid app launches, recent-app switching, notifications, deep links, permission revocation, session expiry and service reconnection.

Never obstruct emergency functions or legitimate Android security controls.

### Required physical verification

Test available installed applications:

- Snapchat.
- Instagram.
- YouTube.
- Facebook, if available.
- Chrome.
- Brave.
- FourPlayers.
- Other available games.

For each representative restricted context:

- Test repeated cold and warm launches.
- Observe sustained blocking for at least 60 seconds.
- Test rapid repeated launches.
- Test Home and Back navigation.
- Verify allowed applications remain usable.
- Verify countdown state does not reset.
- Record overlay attach/detach counts.
- Measure detection and rendering latency.
- Check for visible flashing and touch-through.

Record short videos where they can be captured without exposing unrelated private content.

Run extended representative blocking tests.

If a defect persists, keep FU-001 OPEN.

Do not fabricate zero-flicker results.

## PHASE 3 — CREATE THE SIGNATURE FOCUS SHIELD

Redesign every restriction overlay into a recognizable FocusUp visual experience.

The screen must be:

- Full-screen within permitted Android window boundaries.
- Stable.
- Opaque.
- Beautiful.
- Calm.
- Instantly understandable.
- Accessible.
- Lightweight.

Include as applicable:

1. Small FocusUp brand mark.
2. Actual blocked application icon.
3. Restriction status.
4. Clear application name.
5. Active mode or restriction reason.
6. Remaining focus time or next permitted time.
7. Subtle relevant illustration.
8. Context-appropriate primary action.
9. Secondary action only when permitted.
10. Legitimate emergency or caregiver assistance.

Use the existing Organic Sanctuary visual direction but elevate its craftsmanship.

### Create dedicated designs for:

- Standard blocked app.
- Strict Commitment restriction.
- Daily app time limit.
- Application opening limit.
- Scheduled restriction.
- YouTube Shorts restriction.
- Instagram Reels restriction.
- Facebook Reels restriction where supported.
- YouTube Study unapproved content.
- Browser Study restricted domain.
- Unknown browser identity.
- Mindful Pause.
- Kids Mode restricted app.
- Kids screen-time allowance exhausted.
- School-time restriction.
- Bedtime restriction.
- Permission interrupted.
- Unsupported third-party content filtering.

Use reason-specific copy.

Do not display fake remaining times, fake analytics or unsupported protection claims.

For YouTube blocking, offer Open Study Library only when the current authorization policy permits it.

Do not introduce a shortcut that bypasses Strict Mode, Exam Mode, Sleep Mode or Kids Mode.

The primary action should return the user to an appropriate allowed destination, such as Home or the active focus interface.

Do not create misleading navigation buttons.

Support Light Sanctuary, Dark Canopy, System appearance, English, Hindi, large fonts and landscape.

Animations must be optional, subtle and never restart continuously.

## PHASE 4 — TRANSFORM THE COMPLETE DESIGN SYSTEM

The existing application is too minimal for my expectations.

Create a richer visual identity called Organic Sanctuary 2.0.

The design must feel like a professionally crafted commercial product, not an AI-generated template or a generic Material 3 application.

### Colour system

Preserve the core identity:

- Evergreen #204A39
- Warm Cream #F8F7F2
- Matcha #C5D8B3
- Soft Honey #E9CA9C
- Lavender Mist #D9D2EC
- Powder Sky #D2E5EB
- Night Canopy #102019

Introduce carefully selected contextual accents for different modes, including Soft Peach and Rose Petal where appropriate.

Create complete semantic colours for:

- Backgrounds.
- Elevated surfaces.
- Primary actions.
- Secondary actions.
- Selected states.
- Disabled states.
- Success.
- Warning.
- Error.
- Charts.
- Dialogs.
- Blocking overlays.

Maintain accessible contrast.

### Typography

Use bundled fonts where licensing permits.

Preserve appropriate Plus Jakarta Sans, Inter and Devanagari support.

Create distinct but consistent:

- Display headings.
- Page headings.
- Section headings.
- Card labels.
- Body text.
- Supporting labels.
- Timer numbers.
- Data visualizations.

Do not use excessive bold text or oversized headings.

### Visual richness

Introduce original lightweight vector or Canvas illustrations.

Use illustrations meaningfully for:

- Study.
- Deep Focus.
- Sleep.
- Meditation.
- Digital Detox.
- Kids Mode.
- Exam preparation.
- Reading.
- Achievements.
- Focus Garden.
- Empty states.
- Session completion.

Avoid excessive decoration and repetitive leaves on every page.

Use purposeful whitespace rather than barren layouts.

Do not overload screens with cards, gradients, heavy shadows or complex animations.

### Layout system

Use consistent alignment grids, semantic spacing tokens and adaptive component sizes.

Maintain minimum 48dp effective touch targets.

Support compact and wide layouts.

Handle system insets, display cutouts, keyboard, gesture navigation and font scaling correctly.

Do not sacrifice accessibility for visual appearance.

## PHASE 5 — COMPLETE MODES DASHBOARD REDESIGN

Create an attractive, personalized and immediately understandable dashboard.

Include:

- Original brand identity.
- Appropriate greeting.
- Real daily focus progress.
- Clear quick-start duration.
- Active session indicator.
- Favourite modes.
- Recommended modes.
- Mode categories.
- Search.
- All 24 enabled built-in modes.
- Custom modes.
- Relevant schedule information.

Each mode must have a recognizable icon, meaningful accent colour and clear explanation.

Avoid displaying every mode as a repetitive identical card.

Use varied but consistent layout compositions.

Make common actions accessible without excessive scrolling.

Preserve existing preset review and customization.

Exclude Group Study from active mode counts.

Do not invent mode recommendations or statistics.

Recommendations can use deterministic local rules initially.

## PHASE 6 — PREMIUM FOCUS TIMER EXPERIENCE

Create an immersive signature timer.

Improve:

- Focus countdown.
- Stopwatch.
- Pomodoro.
- Short break.
- Long break.
- Running state.
- Paused state.
- Session completion.
- Subject selection.
- Ambient sound selection.
- Strict commitment.
- Duration presets.
- Custom duration.
- Focus intention.
- Session summary.

Use a beautiful original timer ring, balanced organic visual elements and readable tabular numerals.

The timer should remain the main visual focus.

The Start focusing action must remain immediately discoverable.

Preserve background scheduling, audio service, notifications and session authorization.

Add focus intention only if it integrates correctly with existing session data.

Do not invent productivity gains.

## PHASE 7 — DIGITAL SHIELD REDESIGN

Make protection controls understandable for non-technical users.

Organize the experience into:

- Block apps.
- Daily time limits.
- App opening limits.
- Shorts and Reels.
- YouTube Study.
- Website restrictions.
- Automatic schedules.
- Kids and family.
- Protection health.

Display clear real-time status.

Distinguish configured rules from active enforcement.

Show recognizable application icons.

Support search, relevant categories, selected apps and blocked-app filters.

Make all important actions functional.

Use plain-language explanations instead of accessibility node IDs, package names or technical implementation terminology.

Display limitations where third-party compatibility is uncertain.

## PHASE 8 — REAL KIDS MODE EXPERIENCE

Redesign Kids Mode as a dedicated child-friendly environment.

Use:

- Large approved application shortcuts.
- Friendly original illustrations.
- Simple words.
- Appropriate pastel colours.
- Clear remaining-time feedback.
- Learning activities.
- Caregiver assistance.

Create a professional separate Parent Area.

Preserve existing caregiver authentication, recovery rotation, lockout and authorization.

### Required YouTube behavior

Do not claim that FocusUp can replace the recommendation algorithm inside regular YouTube.

When Kids Mode is active:

- Restrict regular YouTube according to the caregiver's policy.
- Provide a shortcut to the official YouTube Kids application.
- Guide caregivers through supported YouTube Kids parental settings.
- Recommend Approved content only for the strictest curated experience.
- Explain how to restrict Search using official settings.
- Provide Family Link guidance.
- Require caregiver involvement for setup.
- Distinguish caregiver-confirmed setup from independently verified settings.

Do not falsely claim FocusUp configured Google account settings automatically.

If YouTube Kids is not installed or configured:

- Display an understandable setup state.
- Do not silently open unrestricted regular YouTube.
- Offer caregiver-approved alternatives.
- Require caregiver authorization for configuration changes.

### Parent dashboard

Include:

- Approved apps.
- Daily allowance.
- Per-app limits.
- School schedule.
- Bedtime schedule.
- Learning activities.
- Temporary access.
- YouTube Kids setup.
- Family Link guidance.
- Permission health.
- Secure caregiver authentication.
- Recovery guidance.

No FocusUp advertisements, purchases, premium offers or behavioral profiling on child-facing interfaces.

Do not misrepresent advertisements or content inside third-party applications.

Do not claim tamper-proof parental controls.

Preserve legitimate Android system controls and emergency access.

Execute full supervised Kids Mode enforcement tests, not merely PIN dialog tests.

## PHASE 9 — BUILD THE YOUTUBE STUDY LIBRARY

Transform existing YouTube Study from a manually configured allowlist into a useful educational discovery and organization experience.

Create a dedicated Study Library inside FocusUp.

### First-time setup

Allow the user to select relevant learning interests:

- School level.
- Examination preparation.
- Subjects.
- Preferred language.
- Learning goals.
- Educational channels.
- Optional study schedules.

Do not require every question before allowing basic use.

### Suggested categories

- Class 6–10.
- Class 11–12.
- JEE.
- NEET.
- UPSC.
- SSC.
- Banking examinations.
- Mathematics.
- Physics.
- Chemistry.
- Biology.
- Computer Science.
- Coding.
- English.
- Languages.
- General education.
- Professional learning.
- Custom subjects.

Only display categories and content that are actually configured.

### Study Library functionality

Implement:

- Approved educational channel catalogue.
- Subject-based browsing.
- Search within the local approved catalogue.
- Saved videos.
- Saved playlists.
- Import educational YouTube links.
- Recently accessed lessons where legitimately observable.
- Continue learning.
- Study favorites.
- Lecture notes.
- Study tasks linked to videos.
- Channel approval and removal.
- Video approval and removal.
- Playlist approval and removal.

Reuse existing databases and architecture where appropriate.

Add forward schema migrations only when necessary.

Do not fabricate video thumbnails, view counts, channels, educational content or watch progress.

### Local curated implementation

Maintain a real, reviewable educational catalogue initially.

Verify channel identities and legitimate links before including them.

Use stable channel IDs and video IDs when available.

Do not treat a channel's display name or short keyword as definitive identity.

Allow the user to import and review links.

Do not automatically approve all videos simply because a channel name contains educational keywords.

### Future official API integration

Prepare an optional provider interface for the official YouTube Data API.

Support future:

- Educational search.
- Channel metadata.
- Video metadata.
- Playlist discovery.
- Subject and language filters.
- Appropriate SafeSearch options.
- Caching and quota-aware requests.

Do not activate paid services.

Do not require a new AI API for the initial version.

If no API key is configured, the local catalogue and imported links must still work.

Clearly distinguish local catalogue search from live YouTube search.

Store future secrets securely, preferably behind the existing backend.

Review current API quotas and official policies before enabling integration.

### Playback and policy

Use legitimate YouTube links or officially supported player integrations.

Respect YouTube branding, playback controls, advertisements, embedding restrictions and content availability.

Do not scrape private content, extract unauthorized video streams, remove YouTube advertisements or alter protected player controls.

Do not charge users merely to watch freely available embedded YouTube content.

The value of FocusUp Plus must come from permitted productivity features.

### Standard and Strict Study

Provide understandable study configurations.

Standard Study:

- Curated educational content.
- Configurable distraction restrictions.
- Supported selective blocking.
- Clearly communicated compatibility limitations.

Strict Study:

- Only approved educational content where identity can be adequately established.
- Unknown content is not silently approved.
- Rule changes respect active session authorization.

Do not promise complete educational classification across the entire YouTube platform.

## PHASE 10 — IMPROVE YOUTUBE, SHORTS AND REELS ENFORCEMENT

Preserve Stage E fixes and expand the real test matrix.

For YouTube Study test:

- Approved channel.
- Approved video.
- Approved playlist.
- Unapproved channel.
- Unapproved video.
- Entertainment content.
- Home feed.
- Search.
- Shorts.
- Watch page.
- Comments panel actually opened.
- Closed comments panel.
- Miniplayer.
- Fullscreen playback.
- Picture-in-picture where applicable.
- Deep links.
- Similar channel names.
- Unavailable metadata.
- App version changes.

The previous Khan Academy sample had comments disabled, so actual comments-panel behavior remains a separate verification requirement.

For Instagram and Facebook, test available real application versions.

Verify both positive and negative cases.

Do not restrict ordinary approved content unnecessarily.

Use an understandable limited-compatibility state when content identification is unreliable.

Provide full-app blocking as a legitimate fallback.

Do not advertise unsupported selective filtering as guaranteed.

## PHASE 11 — STUDY PLANNER EXPERIENCE

Make the planner feel like a beautiful personal study journal.

Improve:

- Today dashboard.
- Weekly calendar.
- Daily timeline.
- Subjects.
- Chapters.
- Tasks.
- Priority.
- Examination countdown.
- Syllabus completion.
- Smart timetable.
- Study schedules.
- Lecture-linked tasks.
- Study session history.

Use contextual subject colours and meaningful progress visualizations.

Preserve working CRUD and scheduling logic.

Avoid overwhelming new users with advanced settings.

Use progressive disclosure.

Ensure all save buttons remain accessible when the keyboard is open.

## PHASE 12 — INSIGHTS, ACHIEVEMENTS AND FOCUS GARDEN

Improve visual richness and usefulness.

Include verified metrics only:

- Daily focus time.
- Weekly focus time.
- Monthly history.
- Session count.
- Study consistency.
- Screen-time breakdown.
- App usage.
- Subject progress.
- Goal completion.
- Focus streaks.
- Distraction attempts where accurately observable.

Create a more beautiful Focus Garden with meaningful growth stages.

Use lightweight original illustrations.

Distinguish actual recorded progress from decorative visual elements.

Do not invent saved hours, brain health scores, dopamine metrics, memory retention scores or other unsupported measurements.

Make charts accessible and understandable.

Provide accurate no-data and permission-required states.

## PHASE 13 — ALL SECONDARY SCREENS

Apply the same quality standard to:

- Splash.
- Welcome.
- Onboarding.
- Language selection.
- Permission setup.
- Goal setup.
- All 24 mode configuration pages.
- Custom mode builder.
- App picker.
- Browser editor.
- YouTube Study.
- Kids dashboard.
- Parent Area.
- PIN and recovery dialogs.
- Study library.
- Subject and chapter editors.
- Calendar.
- History.
- Achievements.
- Focus sounds.
- Appearance.
- Settings.
- Backup and restore.
- Privacy.
- Help.
- FAQ.
- About.
- Premium.
- Reward credits.
- Error states.
- Empty states.
- Loading states.
- Offline states.
- Bottom sheets.
- Confirmation dialogs.
- All blocking overlays.

Do not leave secondary pages with generic or outdated styling.

## PHASE 14 — USEFUL ADDITIONAL FEATURES

Audit the actual existing feature inventory.

Where not already implemented, evaluate:

- Focus intention.
- Reusable focus session templates.
- Personalized mode recommendations using local rules.
- App-specific schedules.
- Distraction attempt tracking.
- Study playlist organization.
- Continue learning.
- Lecture-linked notes.
- Improved weekly wellbeing reports.
- Custom motivational blocking messages.
- Gentle bedtime reminders.
- Caregiver-approved educational activities.

Prioritize core reliability and usability first.

Implement only features that provide genuine value and fit the existing architecture.

Do not add unrelated decorative features merely to increase feature count.

Mark deferred enhancements transparently.

## PHASE 15 — ANIMATIONS AND MICRO-INTERACTIONS

Add polished native animations where appropriate:

- Navigation transitions.
- Mode selection.
- Timer progress.
- Breathing exercise.
- Calendar selection.
- Task completion.
- Session completion.
- Garden growth.
- Button feedback.
- Dialog transitions.
- Expand and collapse.
- Selected states.

Use purposeful, lightweight motion.

Support reduced motion and accessibility.

Never animate a blocking overlay in a way that temporarily exposes restricted content.

Do not introduce excessive battery or CPU consumption.

## PHASE 16 — ACCESSIBILITY AND UNIVERSAL USABILITY

Test:

- 320dp, 360dp, 393dp, 412dp and larger screen widths.
- Portrait.
- Landscape.
- English.
- Hindi.
- Light.
- Dark.
- System appearance.
- Font scales 1.0x, 1.3x, 1.5x and 2.0x.
- TalkBack.
- Reduced motion.
- Keyboard-open states.
- Gesture navigation.
- Display cutouts.

Preserve all Stage E adaptive layout fixes.

Test actual effective touch targets and screen-reader navigation.

Do not shrink labels simply to prevent clipping.

Design for students, professionals, parents, children and non-technical users.

Verify the primary action on every screen is immediately understandable.

## PHASE 17 — PRIVACY, SECURITY AND MONETIZATION

Preserve the intended business model:

- Free offline core functionality.
- Proposed INR 15/month Plus.
- One optional eligible-adult rewarded advertisement grants 60 premium minutes.
- No FocusUp advertisements during active focus sessions.
- No child-facing or unknown-age advertisements.

Maintain adfree as the default local testing configuration.

Do not enable live advertising.

Review actual packaged dependencies, runtime initialization and network behavior.

Preserve production configuration guards.

Do not deploy the Worker or configure real payment services without separate approval.

Keep all accessibility-derived data on-device unless a separately justified, disclosed and authorized operation requires otherwise.

Never retain unnecessary third-party screen content.

## PHASE 18 — COMPLETE PREVIOUSLY UNVERIFIED HARDWARE TESTS

Finish the actual pending Stage E checks:

- Full post-PIN Kids Mode session.
- Actual old recovery-code rejection.
- Home-screen widget pin, live countdown and tap.
- Supervised physical reboot and BootReceiver reconciliation.
- TalkBack spoken traversal.
- Complete SAF Merge import.
- Remaining individual launches among all 24 modes.
- Non-kids YouTube Comments sheet.
- Exact alarm permission denial and revocation.
- Mixed-age monetization isolation using official test mechanisms where configured.

Use synthetic data for destructive test scenarios.

Request my approval before rebooting or changing global device settings.

Never bypass caregiver authentication.

Restore original phone settings after testing.

## PHASE 19 — PERFORMANCE AND REGRESSION VERIFICATION

Measure actual final-build performance.

Inspect:

- Blocking response latency.
- Overlay attachment and removal counts.
- Main-thread stalls.
- Cold startup.
- Warm startup.
- Hot startup.
- Idle PSS.
- App-picker PSS.
- Post-navigation PSS.
- Active-blocking memory.
- Frame timings.
- Background CPU.
- Battery impact.
- Accessibility scanning overhead.
- Network activity.
- APK size.

The previous matrix reports approximately 250,490 KB PSS after loading the 104-app Shield list and a V2.3 cold-start observation of 1,014 ms.

Investigate these measurements with repeatable benchmarks.

Do not assume the earlier 789.4 ms average remains representative of the latest build.

Do not sacrifice blocking reliability or accessibility merely to improve benchmarks.

Run all applicable automated suites, instrumentation, Compose UI tests, lint, database migration tests and backend tests.

Add meaningful regression coverage for every new defect.

Verify both adfree and monetized builds.

Do not suppress valid warnings.

## PHASE 20 — REAL SCREENSHOT AND VIDEO ACCEPTANCE

Capture actual before-and-after screenshots of every implemented page.

Save under:

artifacts/v240-product-experience/

Include representative:

- Modes.
- Focus.
- Shield.
- Plan.
- Insights.
- Kids Mode.
- Parent Area.
- Study Library.
- YouTube Study.
- All restriction overlays.
- Light and dark.
- English and Hindi.
- Large-font layouts.
- Landscape.

Capture sanitized short recordings of blocking behavior.

Verify the new UI is genuinely richer, more beautiful and easier to understand.

Do not rely only on Compose previews or HTML mockups.

Create a screen-by-screen visual comparison.

Where possible, allow me to review the actual primary screens and blocking designs before finalizing major visual decisions.

## PHASE 21 — FINAL DELIVERABLES

Create:

1. V240_PRODUCT_GAP_ANALYSIS.md
2. V240_IMPLEMENTATION_PLAN.md
3. BLOCKING_FLICKER_ROOT_CAUSE_REPORT.md
4. BLOCKING_OVERLAY_ACCEPTANCE.md
5. ORGANIC_SANCTUARY_2_DESIGN_SYSTEM.md
6. COMPLETE_SCREEN_INVENTORY.md
7. UI_UX_BEFORE_AFTER_REPORT.md
8. KIDS_MODE_RUNTIME_SAFETY_REPORT.md
9. YOUTUBE_STUDY_LIBRARY_REPORT.md
10. YOUTUBE_CONTENT_COMPATIBILITY_MATRIX.md
11. ALL_24_MODES_DEVICE_VERIFICATION.md
12. ACCESSIBILITY_LOCALIZATION_REPORT.md
13. PERFORMANCE_COMPARISON.md
14. SECURITY_PRIVACY_VERIFICATION.md
15. FINAL_ISSUE_RESOLUTION_MATRIX.md
16. REMAINING_LIMITATIONS.md
17. FINAL_RELEASE_CANDIDATE_REPORT.md

Produce:

- Latest verified adfree debug APK.
- Appropriate monetized test APK.
- Actual screenshots.
- Sanitized device evidence.
- Updated DESIGN.md.
- Updated project documentation.
- Atomic Git checkpoints.

Only increment to V2.4.0 and the appropriate versionCode when the actual implementation milestone is completed.

## FINAL ACCEPTANCE REQUIREMENTS

Do not declare this milestone complete unless:

- Owner-reported blocking flicker is reproduced or thoroughly investigated.
- Blocking behavior is stable in actual repeated launches.
- Restriction overlays are beautiful and understandable.
- The UI has improved beyond the excessively minimal previous version.
- Every primary screen has consistent premium visual quality.
- Kids Mode provides a safe caregiver-configured YouTube Kids path.
- Regular unrestricted YouTube is not silently permitted during Kids Mode.
- YouTube Study has a genuinely useful curated educational library.
- Approved educational content works in supported scenarios.
- Unsupported content-filtering cases are accurately explained.
- Strict Mode authorization remains intact.
- Existing user data is preserved.
- All essential functionality remains working.
- Previously unverified core safety checks are completed or explicitly marked unresolved.
- Actual phone screenshots and regression evidence are available.

## NON-NEGOTIABLE RULES

- Do not rebuild from scratch.
- Do not visually copy Regain or Rewise.
- Do not remove existing working functionality.
- Do not introduce fake buttons or fake analytics.
- Do not fabricate educational content.
- Do not claim absolute YouTube content-classification accuracy.
- Do not claim 100% tamper-proof Kids Mode.
- Do not bypass Android security.
- Do not bypass caregiver authentication.
- Do not access unrelated private phone content.
- Do not fabricate screenshots or test results.
- Do not spend additional money.
- Do not introduce paid AI APIs.
- Preserve the INR 2,500 startup budget.
- Preserve native Kotlin Jetpack Compose.
- Preserve application package and signing identity.
- Continue all unblocked work if Wireless ADB disconnects.
- Do not declare launch readiness based only on successful compilation.

START NOW.

First reproduce and resolve the blocking flicker using the actual phone.

Then implement the new Focus Shield blocking design, richer Organic Sanctuary 2.0 UI/UX, caregiver-configured Kids YouTube experience and complete educational Study Library.

Make FocusUp genuinely beautiful, intuitive, reliable, trustworthy and useful—not merely minimal, technically functional or report-verified.