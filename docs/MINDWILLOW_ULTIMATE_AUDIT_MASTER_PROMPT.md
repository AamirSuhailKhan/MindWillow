# MINDWILLOW — Ultimate independent end-to-end audit, defect closure and release-candidate freeze

## 1. Mission and authority
Act as an independent principal Android architect, Kotlin/Compose engineer, accessibility and WindowManager specialist, security/privacy reviewer, backend and database engineer, product designer, performance engineer, QA lead and Google Play release engineer. Treat every previous report as a claim to be checked, not proof. Audit the entire real repository, not just recently changed files. Find confirmed defects, incomplete features, inconsistent business rules, unsafe behavior, fake UI, missing tests and release gaps. Fix only locally reproducible defects and genuinely required missing implementation; preserve working behavior. Do not add unrelated features or rewrite the stack to make the report look impressive. The goal is a defensible candidate ready for owner acceptance, not another optimistic completion report.

## 2. Baseline and non-negotiable constraints
- Workspace: `C:\Users\aamir\FocusUp`. Inspect actual Git HEAD and working tree before making changes. Last reported checkpoint: `81e6f21`; package `com.stillfocus.app`, isolated QA package `com.stillfocus.app.qa`. Previously reported version 2.3.0/code 4, SQLite v9, backup schema 6, minSdk 26, targetSdk 36. Verify all against actual source; do not reset to old checkpoints.
- Last reported tests: 67 core, 29 adfree, 29 monetized, 12 backend; zero lint errors, 12 warnings per flavor; 16 KB alignment on four APKs reported; monetized release deliberately fails closed without production config. These are historical claims only. Do not reuse results after changes.
- Preserve Git history, signing identity, package ID, database, user settings, and caregiver credentials. Do not discard dirty/untracked work. Review diffs and make safe scoped checkpoints; never run destructive Git or data commands.
- Owner will perform all physical testing after development. No ADB, wireless pairing, device connection, phone installation, reboot, credential access or device setting changes in this task. Emulator and local tests are permitted if already available; mark unavailable tests accurately.
- No Git push, production deploy, real purchases, live ads, new accounts, or additional expenditure. Total budget INR 2,500; additional authorized spending INR 0. Do not change security settings, bypass platform restrictions, or use abusive keep-alive techniques.
- Public brand MindWillow is provisional until owner clearance. Preserve Kotlin, Compose, pure Kotlin core, SQLite, StateFlow, native AccessibilityService/WindowManager, Cloudflare Workers/D1 unless a demonstrated defect requires a scoped alternative. Do not introduce Android dependencies into the pure Kotlin core.

## 3. Audit procedure and evidence rules
First inventory all tracked production files, build variants, modules, dependencies, screens, components, database tables, migrations, permissions, services, receivers, routes, assets, tests and docs. Map all feature entry points to real operations. Read AGENTS.md and existing architecture, verification, feature status, design, issue and acceptance docs. Inspect current source before relying on older documents. Identify stale docs and contradictions. Use a single issue register. For each finding record ID, severity (P0 safety/security/core release blocker, P1 major, P2 minor, P3 polish), reproduction or concrete source evidence, root cause, source path/line, affected versions, fix, test, actual result and remaining gate. Do not treat a hypothetical risk as confirmed. Audit first, then fix in isolated milestones, rerun impacted tests after each, and perform a final clean verification. If external or hardware work is blocked, continue other locally achievable work. Keep the owner's unverified visual preferences distinct from confirmed bugs.

## 4. Historical 208-item reconciliation
The full original MW-001 through MW-208 inventory is embedded in Appendix A of THIS file; do not search the PC for a separate missing attachment. Validate that exactly 208 distinct IDs occur in the inventory rows, with none missing. Preserve exact descriptions, cross-reference repository issue series ISS, FU, SD, FU-REC and any newer IDs. For each entry record actual implementation, source file/function, observed evidence, regression test, remaining manual/external gate and classification. Historical entries include previous defects, source fixes, acceptance gaps and limitations; not all are current software defects. Do not force 208 fixes or infer a result from a group heading. Classifications: CONFIRMED_OPEN, SOURCE_FIXED, UNIT_VERIFIED, INTEGRATION_VERIFIED, EMULATOR_VERIFIED, OWNER_MANUAL_ACCEPTANCE_PENDING, PLATFORM_LIMITED, EXTERNAL_CONFIGURATION_REQUIRED, INTENTIONALLY_DEFERRED, NOT_APPLICABLE (with reason), INSUFFICIENT_EVIDENCE. Multiple evidence layers may apply. Never mark physical tests passed in this task.

## 5. Full code and architecture audit
Inspect core/, app/, backend/, website/, scripts/, CI, resources and all flavor-specific implementations. Review state ownership, concurrency, cancellation, I/O boundaries, dependency cycles, exception handling, null/error handling, caching, process lifecycle, immutable snapshots and transaction consistency. Audit large Store responsibilities without speculative rewrites. Check every event chain from UI through validation, authorization, persistence/service and observable success/failure. Trace TODO/FIXME/stub/mock/placeholder/no-op handlers, dead routes, hardcoded statistics, misleading flags and unsupported features; distinguish test fixtures from production. Document every advertised feature as working at a defined evidence level, partial, unavailable or deferred. Remove misleading claims, not useful functionality.

## 6. Restriction engine and blocking
Trace app selection -> persisted rule -> effective policy -> foreground observation -> decision -> native overlay -> navigation -> expiry. Ensure selected, saved, scheduled and actively restricted apps are distinct. Verify allow-only vs block-list, exceptions, mode restrictions, strict commitments, independent timed blocks, schedules, limits, caregiver rules and temporary exemptions use consistent precedence. Test current policy generation vs stale observations; never let analytics deduplication suppress enforcement. Inspect FocusAccessibility, BlockingOverlay, OverlayLifecycleController, WindowEvidencePolicy, ModeEngine, Store and related call sites. Check repeated reopening, immediate reopening, Back, Home, Recents, notification/deep-link launches, blocked-to-allowed transitions, rapid switches, screen off/on, split-screen, PiP, IME, lockscreen and Notification Shade. Verify overlay attachment/removal idempotence, opacity, no duplicate windows, no inadvertent touch-through, no timer reset, no stale overlay. Distinguish actual foreground windows from own overlay, speculative/rootless evidence and transient OEM windows. Preserve legitimate system/emergency controls. Do not promise zero initial app-launch frames or enforcement when the service is stopped. Build production-path synthetic tests for each source-level defect.

## 7. Protection health, XOS and background lifecycle
Verify enabled permission vs actual service connection, initialization, policy availability, active protection, interruption and recovery. Use appropriate lifecycle evidence, not a persisted connected Boolean or enabled-service list alone. Check stale health, return from settings, abrupt process death without callbacks, ordinary task removal, boot reconciliation and permission revocation. Distinguish XOS memory reclamation, OS force-stop, service unbind, ANR and crash; do not attribute every exit to one reason. Provide accurate supported recovery guidance. Audit receivers, AlarmManager, exact alarm fallback and Android service restrictions. No silent audio or inappropriate foreground service to keep the process alive. Physical long-duration and OEM reliability remain owner-only.

## 8. Notification filtering (latest changes)
Inspect commit 81e6f21 and actual NotificationFilterPolicy.resolveRestrictedPackages / FocusNotificationService implementation. Ensure no legacy rules applied outside their effective context, no allowlisted package treated as blocked, no global pause bypass of independently active timed blocks or strict policy. Compare all applicable active, paused, expired, scheduled, allow-only and temporary exception cases with the main restriction engine; prefer a shared pure policy decision where justified. Explicit opt-in, revocation and disconnected-service handling; preserve calls, alarms, emergency/system/ongoing essential alerts across supported packages/categories. Do not inspect message text, store private contents or transmit notifications. Do not claim dismissed notifications can be restored. Test disabled filtering, mode expiry, pause, strict/independent restrictions and allowlists, plus relevant essential exceptions. Review actual disclosure.

## 9. YouTube Study, Shorts/Reels, browser filtering
Maintain Android node collection in app and policy evaluation in pure core. Audit bounded node/depth/time budget, event coalescing, stale-result rejection, visible current player identity and resource lifetime. Do not approve arbitrary substring matches anywhere on screen; recommended videos/comments are not the active video. Preserve Home/feed precedence and verified identity-based allowlists, user-approved video/channel/playlist semantics, bounded loading grace, and honest unknown-version fallbacks. Verify both positive approved playback and negative restriction logic, transitions from approved to unapproved, similar names, empty library, search, comments, full-screen, miniplayer, PiP, Shorts/Reels and browser domains. Check version-dependent compatibility and safe full-app fallback where configured. Never promise control of YouTube recommendation algorithm, universal educational classification or tamper-proof filtering. Use real verified educational resources; offline search labeled offline. Optional live API remains disabled until legitimately configured. Respect YouTube policies and official playback requirements. Do not introduce arbitrary hardcoded approved channels or unbounded recursive scanner.

## 10. All modes, timers and strict authorization
Enumerate actual 24 built-in modes and all custom modes; audit each independently: defaults, restrictions, timing, start, edit, ordering, pause/resume, completion, independent rules, persistence, errors, authorization. Maintain stable IDs/order across edits, restart, migrations, favorites, backup; Group Study remains clearly deferred if no real service. Verify stopwatch, countdown, Pomodoro work/break transitions, strict exit, mode replacement, templates, notifications, widget, tile, schedules and floating timer all enter the same authorized session operation. Define paused timer vs paused protection accurately. Test expiry boundaries, monotonic vs wall time, reboot, time-zone/DST and duplicate completion. A new mode must not silently end protected sessions or unrelated timed blocks. Test all operation entry points, not just UI buttons.

## 11. Kids, caregiver and QA security
Audit all child policy paths: approved apps, limits, school schedules, bedtime, temporary access, protected settings, emergency access, parent authentication and exit. Verify PIN hashing, lockout, recovery, rotation, biometric flow if supported, temporary Keystore failure and stale/replayed authorization. Never overwrite personal credentials or expose bypasses. Verify QA package isolation for database, prefs, Keystore, provider authorities, pending intents, widgets/receivers, backup, backend identity, signing and QA-only code exclusion from release. Do not enable both blockers together during future testing. Prefer official YouTube Kids and supported caregiver-approved configuration; no silent fallback to regular YouTube. Do not claim verified third-party settings based solely on caregiver confirmation. Verify real offline learning activities vs timers; clearly label limitations. No ads or purchase prompts for child or unknown age; essential safety stays free. Child safety cannot be guaranteed if OS protection is unavailable.

## 12. UI/UX, branding and all screen routes
Audit actual native Compose screens against a route/action inventory: onboarding, Home, Focus, Pomodoro, Stopwatch, all modes, mode editor/custom builder, Block Apps/app picker/active rules/limits/schedules, Study Library/YouTube, Planner/subjects/chapters/tasks/exams/calendar, Progress/history, Garden, Kids/Parent, PIN/recovery, sounds, settings, backup, privacy, help, premium, dialog/sheet/empty/error/loading/offline states, blocking overlays, widgets/floating timer. Every action must work, every screen accessible, navigation predictable and actual state visible. Verify three-step blocking and four-step custom builder, stable app list order, labels and primary CTA. Review Easy View for real simplification. Distinguish cosmetic refinements from full visual redesign. Owner wants original premium Botanical Living Sanctuary, varied compositions with professional plants/trees/books/flowers, no generic identical cards, no AI-looking overdecorated art, no Regain copying. Minimal geometric logo, flat colors, good small-size legibility; do not finalize unapproved branding. Audit adaptive/round/themed icons, splash, notifications, naming consistency, licensing. Fix confirmed clipping, dead actions, inconsistent hierarchy and other evidence-based defects; no unnecessary redesign of accepted screens. Owner visual approval remains pending; actual emulator screenshots only if available, clearly label mockups.

## 13. Plant animation, garden and sound
Inspect all 10 actual plant species and actual Canvas paths, not just enumeration. Verify seed visible at 0%, natural sprout/stem/leaf growth, attached geometry, distinct species, mature foliage/flower, responsive rendering. Use actual persisted eligible focus progress; pause, resume, rotation, process recreation, timer mode, Pomodoro break exclusion, stopwatch milestones, reduced motion. Ensure exactly-once session-linked garden awards, no duplicate plants after import/retry, data preservation, useful garden scaling. Avoid independent fake animation timer, unbounded drawing allocations and background rendering. Review all 8 soundscapes, generated/bundled asset accuracy, licenses, preview/stop, volume persistence, resource cleanup, audio focus, background playback and interruptions. No unmeasured FPS/CPU guarantees or synthetic sound quality claims. Owner must assess real visuals and audio.

## 14. Planner, Study Library, progress and data
Trace actual CRUD for subjects, chapters, exams, tasks, timetable, notes, saved resources and linked sessions. Verify selectors refresh, chapter durations influence schedules, calendar boundaries and actual preferences. Do not fabricate watch progress, AI recommendations, lesson completion or generated study data. Audit analytics Today/Week/Month, time zones, sub-minute durations, cancellation, actual usage permission, duplicate session records and block-attempt episode counting. Verify database indexes, transactions, concurrent writes, migration fixtures, rollback, older supported schema, stable order, foreign references and duplicate reward prevention. Verify production backup export/parser/preview/merge/replace, malformed/oversized input, repeated imports, rollback and excluded secrets. Keep local delete available offline. Use synthetic fixtures only; no user database or caregiver credentials.

## 15. Android integrations and compatibility
Review widgets, Quick Settings, floating timer bounds, notifications, DND, ambient playback, alarms, receivers, boot, permission recovery, package visibility, foreground-service type, exported components, intents, PendingIntent flags, provider URI handling and OS-specific fallbacks. Check Android 8 through supported target versions by source/emulator where available. Test no permission, denied, revoked and restored states. Check min/target/compile SDK and build configuration. Do not claim hardware coverage from JVM tests.

## 16. Accessibility, localization and layout
Review English/Hindi strings/plurals/format parameters, dynamic labels, error and overlay messages, language switching; resource parity is not fluency. Test touch targets, contrast, semantics, TalkBack reading order, state announcements, keyboard/IME, inset/cutout, font scales 1/1.3/1.5/2, compact widths 320–430dp, landscape and wider displays where supported. Review dark theme, reduced motion, Easy View and clear instructions for children/older adults. Document manual TalkBack and OEM layout checks. Do not assert screenshots or tests that were not generated.

## 17. Performance and ANR
Audit main-thread I/O, runBlocking, synchronization, initialization, repeated package/icon queries, event storms, expensive scans, stale callbacks, coroutine leaks, StateFlow emissions, recomposition, drawing allocations, wakeups and logging. Examine historical ANR evidence if present; absence of Java crashes or StrictMode logs does not establish ANR elimination. Use appropriate profiling/benchmark tools locally if available. Measure or mark unavailable; do not invent current startup, PSS/RAM, CPU, battery, jank or blocking latency. Prepare consistent owner benchmark protocol including 10 startup repetitions, median/P95/max blocking latency, idle/active memory and long-duration battery under equivalent conditions. Performance fixes must preserve enforcement.

## 18. Security, privacy and dependencies
Threat model app, caregiver, exported component, backup, intents, WebView if present, API, entitlement, rate-limit and credential attacks. Check least privilege, input bounds, authorization, safe storage, logs, TLS, debug/QA exclusion, backup rules, SQL injection, replay, concurrent calls and secret leakage. Scan local dependencies and Git tracked content with available tools; distinguish outdated-version advisory from known vulnerability. Never upload private code to an external scanner without permission. Inventory actual data collected/processed/shared/stored and retention/deletion; no accessibility or notification message content off-device. Check adfree dependency/manifest/DEX isolation and monetized automatic init providers, child/unknown-age gating and adult-to-child transitions. Zero AD_ID alone is not proof of no data collection. Review licenses and bundled assets. Do not invent privacy/legal compliance.

## 19. Backend and monetization
Review Worker routes, D1 schema/migrations, atomic SQL, auth, request validation, rate limiting, idempotency, replay, deletion, expiry, concurrency and client/server duration units. Verify offline free features do not depend on backend. Proposed Plus INR 15/month (actual regional price from Play), one voluntary eligible-adult rewarded ad grants 60 minutes of premium feature usage, not distracting-app access or caregiver bypass. Review authoritative entitlement state, purchase pending/acknowledge/restore/revoke/expiry/refund, secure backend validation, RTDN where applicable, signed reward SSV, deduplication, balance updates and spend. No reward on mere ad-open or failed verification. Preserve existing free features and essential safety. No forced ads, ads during focus/overlay, child/unknown age ads. Use test configurations only. Production monetizedRelease must fail closed without required keys/endpoints; confirm reason, not just exit code. Check realistic cost assumptions for scale and INR 2,500 budget; no guarantee of revenue/profit.

## 20. Google Play, legal, accessibility and launch assets
Verify current official requirements as of actual submission date; use official Android/Play/YouTube/AdMob/Cloudflare sources and date-stamp any checked policies. If network unavailable, mark policy verification pending, don't invent rules. Review current target SDK, billing library, 16 KB compatibility (ELF AND ZIP alignment, AAB config and generated split APKs where relevant), signing, app bundle, restricted permission declarations, AccessibilityService designation and prominent disclosure/consent, foreground service, package visibility, Data Safety, target audience/Families, ads, content rating, account deletion if applicable, reviewer access, closed testing, identity verification. Review privacy/terms/support/deletion web pages against actual data flow; owner legal details, URLs and final brand clearance remain external. Prepare listing description, real screenshot plan, icon and feature graphic; no mockup presented as actual app. No guaranteed safety/blocking/productivity or competitor superiority claims. Do not deploy or submit. Prepare adfree vs monetized distribution strategy; do not assume flavors under same package can independently have policy declarations.

## 21. Tests — audit the tests themselves
Read every test suite and production call path. Identify tautologies, mocked logic instead of real production path, weakened assertions, missing negatives, skipped tests, brittle fixtures, duplicate counts. Compare modified AppLogicTest, RecoveryRegressionTest, CompletionFeatureTest and older regression suites. Add regression tests for confirmed defects before/alongside fixes. Use JVM and Android unit/integration tests, database fixtures, Compose/UI/emulator where possible, backend concurrency and security tests. Test all 24 modes individually in available local scope. Separate actual executed test count from unique scenarios and from planned tests. Check build task failures and raw reports, not copied summaries.

## 22. Full final build and binary audit
Run valid repository tasks for core tests, both flavor unit suites and lint, Node tests, adfreeDebug/adfreeQa/monetizedDebug, adfreeRelease and bundleAdfreeRelease. Confirm monetizedRelease blocks specifically for missing production configuration; do not disable gate. Use actual Gradle task names. Capture exit codes, JUnit XML counts, lint results, build commit/dirty state. Review all 12 historical warnings; fix justified real defects, don't blindly update libraries or suppress. Inspect actual manifests, DEX, native dependencies, 16 KB ELF and `zipalign -c -P 16 4` for APKs as applicable, verify AAB/bundletool if available, signing and QA identities, R8/minified release artifacts. Verify unsigned artifact is labeled unsigned. Check runtime release behavior locally if emulator available. Do not claim Play upload-ready merely because an unsigned AAB exists. If final source changes after build, rebuild relevant artifacts and regenerate manifest. Automatically compute full SHA-256 hashes (64 hex characters) rather than transcribing them manually.

## 23. CI, reproducibility and archive
Audit CI scripts/task names/SDK/Java versions, wrapper, dependency management, test logs, secret handling and reproducibility. Local CI configuration is not evidence of remote CI pass. No push. Generate clean development source ZIP under 20 MB where feasible, containing all required code/resources/assets/tests/wrapper/backend/migrations/docs plus Appendix A inventory and updated matrix. Exclude build caches, historical APKs/videos/screenshots, secrets, keystores, local config and private data; don't exclude necessary assets. Compare archive contents to tracked required files, verify CRC/integrity, report exact bytes/hash. Generate external artifact checksum manifest (avoid self-referential ZIP hash). Preserve exact artifact/source provenance.

## 24. Owner-only manual acceptance handover
Update OWNER_MANUAL_ACCEPTANCE_GUIDE.md with simple English and Hinglish quick smoke plus comprehensive tests. Use fields ID, prerequisites, steps, expected, actual, evidence, pass/fail, severity. Do NOT execute any physical actions. Include safe in-place install instructions, signing compatibility, separate QA build for destructive synthetic tests, one blocker/listener enabled at a time. No pm clear/uninstall of personal installation. Smoke: basic block, 10 reopens, switching, approved YouTube video, timer/plant, UI, protection status. Comprehensive: proposed 30 trials each for FourPlayers/Amazon/YouTube/Instagram/Snapchat/Chrome/Brave plus 100 mixed transitions (310 when available), normal navigation not just force-stop, long sessions 30m/1h/3h, screen off, OEM interruption/recovery, all 24 modes, Kids, all 10 plants/8 sounds, notification filter, planner, backup, widget/tile, reboot at owner discretion, TalkBack, Hindi, large fonts, dark/landscape, performance, release-like runtime and optional Regain comparison under identical conditions. Unavailable apps skipped and recorded. Compare competitor without inventing proprietary internals or buying premium. Document physical limitations and what failure evidence to collect without private screen data. If optional ADB script exists, make safe by default; do not execute it. Include owner signoff and external production/closed testing checklist.

## 25. Required final outputs and exit criteria
Maintain only useful authoritative documents, not repetitive reports:
1. MASTER_ISSUE_RESOLUTION_MATRIX.md: all 208 individual historical rows plus new confirmed findings and linked repository IDs.
2. FINAL_INDEPENDENT_AUDIT.md: actual file/module/feature coverage, evidence, findings by severity, source changes, unresolved risk and policy verification gaps.
3. COMPLETE_FEATURE_VERIFICATION.md: feature/route/action coverage, tests and explicit unverified states.
4. OWNER_MANUAL_ACCEPTANCE_GUIDE.md and GOOGLE_PLAY_SUBMISSION_CHECKLIST.md: updated, with owner/external gates.
5. Actual final APK/AAB artifacts where buildable, automated SHA256 manifest, exact source checkpoint, verified source ZIP and safe configuration templates.
6. Concise final verdict: local engineering, owner manual acceptance, adfree publishing, monetized publishing separately. Record blockers and steps to resolve. No numeric readiness percentage without defensible denominator/evidence.

A local candidate is ready for owner testing only if all locally reproducible P0 defects are resolved, required build/test/security gates pass and no known mandatory implementation is missing; otherwise mark LOCAL_BLOCKED with specific evidence. P1 issues must be fixed or transparently justified/deferred; no hiding mandatory blockers. Physical acceptance remains OWNER_MANUAL_ACCEPTANCE_PENDING. Commercial remains NOT_APPROVED until applicable manual, policy, signing, external service and Play review gates actually pass. Freeze the candidate once evidence-based local work is complete. Do not keep changing working code simply to create more commits or reports. Do not claim all bugs are eliminated, 100% complete, or better than Regain. Begin actual audit immediately; don't stop at a plan.

---

# APPENDIX A — Embedded original historical issue inventory

# MindWillow historical MW issue inventory

Source: the earlier ChatGPT response titled “MindWillow / FocusUp — Complete master problem list” in this conversation. This is a transcription of the historical issue descriptions, not a new source audit or a declaration that all 208 are current bugs. Some entries describe historical incidents, source-level fixes, verification gaps, platform limitations, or external tasks. Reconcile these against current source and evidence, preserving the IDs.

For each ID, add current classification, source location, test/evidence reference, related repository issue IDs, and remaining owner/external acceptance steps. Do not infer resolution from a passing build or shared tests. Do not manufacture evidence or modify working code simply to close an entry. Physical testing is owner-only.


## Application blocking (MW-001–MW-020)

| ID | Historical issue description |
|---|---|
| MW-001 | Selected applications sometimes open normally |
| MW-002 | First opening blocked, but reopening succeeds |
| MW-003 | Blocking overlay repeatedly blinks |
| MW-004 | Switching between applications weakens enforcement |
| MW-005 | Amazon opens despite being selected for blocking |
| MW-006 | FourPlayers game can load during intended restrictions |
| MW-007 | Recents-to-app enforcement inconsistent |
| MW-008 | Selected apps and actively blocked apps are confusing |
| MW-009 | Returning Home may prematurely remove blocking surface |
| MW-010 | Inactive system windows incorrectly trigger overlay dismissal |
| MW-011 | Stale foreground information can affect enforcement |
| MW-012 | Temporary null application roots affect detection |
| MW-013 | Some ordinary application accessibility events were ignored |
| MW-014 | Keyboard-related window transitions lacked confirmation |
| MW-015 | Service unbinding could leave pending callbacks |
| MW-016 | Rule expiry and overlapping restrictions need complete testing |
| MW-017 | Protection status after service interruption needs regression testing |
| MW-018 | Split-screen enforcement for two blocked apps |
| MW-019 | Picture-in-picture and floating-window restrictions |
| MW-020 | Repeated-launch blocking stress acceptance |

## YouTube Study (MW-021–MW-034)

| ID | Historical issue description |
|---|---|
| MW-021 | Normal YouTube opens during YouTube Study Mode |
| MW-022 | Shorts and distracting recommendations remain visible |
| MW-023 | YouTube blocking screen flickers during app switching |
| MW-024 | Previously approved video metadata can affect Home feed classification |
| MW-025 | Approved content may be incorrectly blocked |
| MW-026 | Unknown content identification is difficult |
| MW-027 | Channel names and aliases are weaker than stable content IDs |
| MW-028 | Navigation from approved to unapproved videos needs stronger testing |
| MW-029 | Comments-panel detection depends on YouTube version |
| MW-030 | Fullscreen, miniplayer and PiP filtering |
| MW-031 | No genuinely configured live YouTube search API |
| MW-032 | Educational catalogue is limited |
| MW-033 | Automatic educational classification is not established |
| MW-034 | YouTube updates can break selective filtering |

## Kids and caregiver safety (MW-035–MW-046)

| ID | Historical issue description |
|---|---|
| MW-035 | Complete child-session enforcement not established |
| MW-036 | Official YouTube Kids playback acceptance incomplete |
| MW-037 | Caregiver-approved video configuration cannot independently be guaranteed |
| MW-038 | Daily child allowance and YouTube Kids limits need live testing |
| MW-039 | School schedule and bedtime restriction testing incomplete |
| MW-040 | Previous automated testing overwrote caregiver credentials |
| MW-041 | Recovery following that credential incident not established |
| MW-042 | Destructive tests require fully isolated QA environment |
| MW-043 | Kids learning activities were largely activity timers |
| MW-044 | Adult blocking screen displayed irrelevant Ask Parent / Unlock action |
| MW-045 | Child advertising isolation needs complete runtime verification |
| MW-046 | Complete Family Link setup experience not verified |

## UI/UX (MW-047–MW-068)

| ID | Historical issue description |
|---|---|
| MW-047 | Overall interface remains excessively simple |
| MW-048 | Previous updates resemble banner additions rather than redesign |
| MW-049 | Too many repetitive rounded cards |
| MW-050 | Excessive use of similar green and cream surfaces |
| MW-051 | Insufficient original botanical illustrations |
| MW-052 | Weak visual personality across individual pages |
| MW-053 | Primary and secondary actions lack consistent hierarchy |
| MW-054 | Block Apps configuration confusing |
| MW-055 | Active session banner overlaps other controls |
| MW-056 | Blocking screen contains repeated text |
| MW-057 | Too many competing actions on blocking screen |
| MW-058 | Excessively long app-selection and configuration screens |
| MW-059 | Mode catalogue visually repetitive |
| MW-060 | Planner resembles technical forms |
| MW-061 | Settings contain excessive technical terminology |
| MW-062 | Analytics lack strong visual hierarchy |
| MW-063 | Garden feels repetitive and insufficiently immersive |
| MW-064 | Soundscape selector resembles a generic dialog |
| MW-065 | Secondary screens lack consistent visual treatment |
| MW-066 | Interface not sufficiently beginner-friendly |
| MW-067 | Elderly-friendly navigation and controls not established |
| MW-068 | Actual owner visual approval missing |

## Plant growth, garden and animation (MW-069–MW-084)

| ID | Historical issue description |
|---|---|
| MW-069 | Plant growth is not convincing in the owner's actual experience |
| MW-070 | Existing plant illustration was too small |
| MW-071 | Smooth natural stem growth and leaf unfolding need visual acceptance |
| MW-072 | Flower blooming needs actual animation verification |
| MW-073 | Plant growth pause/resume synchronization |
| MW-074 | Growth restoration after process recreation |
| MW-075 | Stopwatch growth milestone behavior |
| MW-076 | Pomodoro growth must exclude break duration |
| MW-077 | Completed plant rewards must not duplicate |
| MW-078 | Garden appearance is insufficiently rich |
| MW-079 | Garden scaling with hundreds of earned plants |
| MW-080 | Smooth page transitions not satisfactory |
| MW-081 | Mode-selection animation |
| MW-082 | Task-completion animation |
| MW-083 | Garden-placement and session-completion animation |
| MW-084 | Animation battery and CPU overhead |

## Modes and sessions (MW-085–MW-098)

| ID | Historical issue description |
|---|---|
| MW-085 | Editing a mode previously moved it to the bottom |
| MW-086 | Mode order after restart and backup needs testing |
| MW-087 | Activation message and active mode name were inconsistent |
| MW-088 | Custom mode settings must remain intact after editing |
| MW-089 | Group Study appears among available functionality |
| MW-090 | All 24 modes lack complete latest individual hardware acceptance |
| MW-091 | Strict commitment authorization across all entry points |
| MW-092 | Timer pause versus restriction pause is not sufficiently clear |
| MW-093 | Independent timed blocks must survive unrelated session transitions |
| MW-094 | Session templates must restore all configured settings |
| MW-095 | Multiple short-duration session records require accuracy checks |
| MW-096 | Stopwatch and Pomodoro state synchronization |
| MW-097 | Background and reboot session restoration |
| MW-098 | Daily usage and opening-limit thresholds |

## Database and state (MW-099–MW-110)

| ID | Historical issue description |
|---|---|
| MW-099 | Newly created subjects did not immediately appear in related selectors |
| MW-100 | UI and actual stored restriction state can differ |
| MW-101 | Mode editing previously used unstable replacement behavior |
| MW-102 | Backup schema was previously rejected by its own importer |
| MW-103 | Backup Merge and Replace require production-path testing |
| MW-104 | SQLite V9 migration requires actual data-preservation acceptance |
| MW-105 | Potential stale observable state across screens |
| MW-106 | Session completion must remain transactional |
| MW-107 | Database growth and index performance |
| MW-108 | Secure token preservation during temporary Keystore failure |
| MW-109 | Backup compatibility with old versions |
| MW-110 | Garden data and session rewards need complete persistence verification |

## Study Planner and Library (MW-111–MW-120)

| ID | Historical issue description |
|---|---|
| MW-111 | Planner UI is unnecessarily technical |
| MW-112 | Subject and exam associations require complete CRUD acceptance |
| MW-113 | Chapter duration must correctly influence timetable |
| MW-114 | Lecture-linked tasks require end-to-end verification |
| MW-115 | Study recommendations must actually reflect preferences |
| MW-116 | Continue Learning cannot automatically establish watch progress |
| MW-117 | Educational content catalogue lacks comprehensive coverage |
| MW-118 | Subject-wise analytics need further expansion |
| MW-119 | Exam preparation and revision workflows need stronger integration |
| MW-120 | Notes, lessons and focus sessions require consistent navigation |

## Performance (MW-121–MW-135)

| ID | Historical issue description |
|---|---|
| MW-121 | Historical Application Not Responding error |
| MW-122 | Owner-reported navigation lag |
| MW-123 | Cold startup performance inconsistent |
| MW-124 | RAM consumption increased in some previous measurements |
| MW-125 | Accessibility event storms may increase workload |
| MW-126 | Excessive accessibility-node inspection |
| MW-127 | Unnecessary application-icon prewarming |
| MW-128 | Idle enforcement performed unnecessary window queries |
| MW-129 | Redundant DND updates |
| MW-130 | Main-thread database operation and lock-contention risks |
| MW-131 | Excessive UI recomposition needs profiling |
| MW-132 | Battery consumption under active protection |
| MW-133 | Animation rendering performance |
| MW-134 | Long-duration memory growth |
| MW-135 | Actual blocking latency compared with Regain |

## Architecture and technology (MW-136–MW-147)

| ID | Historical issue description |
|---|---|
| MW-136 | Large Store with multiple responsibilities |
| MW-137 | Enforcement logic tightly coupled with window detection |
| MW-138 | Foreground detection depends on changing OEM behavior |
| MW-139 | UI state and effective restriction state need stronger separation |
| MW-140 | Asynchronous stale-result risks |
| MW-141 | Overlay lifecycle complexity |
| MW-142 | Third-party content filtering tightly coupled with accessibility metadata |
| MW-143 | Analytics must remain independent from enforcement |
| MW-144 | Previous incremental patches repeatedly caused regressions |
| MW-145 | UI design implementation lacks consistent screen compositions |
| MW-146 | Historical reports contain outdated verification claims |
| MW-147 | No complete equivalent-condition benchmark |

## Android integration (MW-148–MW-163)

| ID | Historical issue description |
|---|---|
| MW-148 | Physical reboot verification pending |
| MW-149 | BootReceiver reconciliation requires acceptance |
| MW-150 | OEM background-service interruption |
| MW-151 | Android Restricted Settings onboarding needs regression |
| MW-152 | Home widget pinning and navigation |
| MW-153 | Widget countdown synchronization |
| MW-154 | Quick Settings session-state synchronization |
| MW-155 | Floating timer and overlapping controls |
| MW-156 | Floating timer rotation and boundary behavior |
| MW-157 | Background ambient audio interruption |
| MW-158 | Pomodoro automatic background transitions |
| MW-159 | Exact-alarm permission and fallback behavior |
| MW-160 | Actual bedtime notification delivery |
| MW-161 | Notification permission denial and recovery |
| MW-162 | Multi-OEM physical testing missing |
| MW-163 | Representative older Android-version testing incomplete |

## Accessibility and consistency (MW-164–MW-176)

| ID | Historical issue description |
|---|---|
| MW-164 | Complete TalkBack spoken walkthrough pending |
| MW-165 | All screens at 200% font size need retesting |
| MW-166 | Landscape layouts need complete regression |
| MW-167 | Compact screen layouts and clipping |
| MW-168 | Natural Hindi rendering needs visual acceptance |
| MW-169 | Dark-mode consistency across all components |
| MW-170 | Effective touch-target verification |
| MW-171 | Keyboard-safe form layouts |
| MW-172 | Reduced-motion behavior |
| MW-173 | Elderly-user experience |
| MW-174 | First-time smartphone-user usability |
| MW-175 | Consistent error and empty states |
| MW-176 | Permission-denied and recovery screens |

## Testing and engineering process (MW-177–MW-191)

| ID | Historical issue description |
|---|---|
| MW-177 | Unit tests passing while actual device behavior fails |
| MW-178 | Previous superficial tests did not always exercise production code |
| MW-179 | Latest Android compilation pending |
| MW-180 | Latest Android lint and instrumentation verification pending |
| MW-181 | Latest recovery APK not generated in my environment |
| MW-182 | Installed APK and latest source provenance needs confirmation |
| MW-183 | Previous hardware passes used older source versions |
| MW-184 | Individual repeated-launch acceptance incomplete |
| MW-185 | Screen recordings not available for latest recovery |
| MW-186 | Insufficient controlled performance samples |
| MW-187 | Actual user testing not completed |
| MW-188 | Subjective UI ratings without owner acceptance |
| MW-189 | Regain black-box benchmark incomplete |
| MW-190 | Historical destructive credential-testing incident |
| MW-191 | Excessive focus on reports rather than observable functionality |

## Security, privacy and commercial launch (MW-192–MW-208)

| ID | Historical issue description |
|---|---|
| MW-192 | Complete caregiver security acceptance |
| MW-193 | Latest exported-component security review |
| MW-194 | Complete child and unknown-age runtime privacy audit |
| MW-195 | Production subscription verification |
| MW-196 | ₹15/month actual regional price validation |
| MW-197 | 60-minute rewarded premium entitlement |
| MW-198 | AdMob server-side reward verification |
| MW-199 | Production Cloudflare Worker deployment |
| MW-200 | Production D1 migration |
| MW-201 | Legal owner and support information placeholders |
| MW-202 | Google Play Accessibility declaration |
| MW-203 | Data Safety and applicable Families compliance |
| MW-204 | Production upload signing key and signed artifacts |
| MW-205 | Applicable closed testing requirements |
| MW-206 | Infrastructure cost and profitability validation |
| MW-207 | Clear free-versus-premium product value |
| MW-208 | Customer support and incident-response readiness |
