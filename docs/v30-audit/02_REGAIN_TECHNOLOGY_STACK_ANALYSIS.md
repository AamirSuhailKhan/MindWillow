# Regain / Rewise vs FocusUp — Deep Technology Stack Analysis (`02_REGAIN_TECHNOLOGY_STACK_ANALYSIS.md`)

**Date:** `2026-12-01` · **Classification Scale:** `1. Officially Confirmed` | `2. Publicly Observable` | `3. Reasonable Technical Inference` | `4. Third-Party Reported` | `5. Unknown`

---

## 1. Platform & Stack Comparison

| Layer | Regain / Rewise Public Stack & Evidence | FocusUp (`com.stillfocus.app`) Implementation | Advantages & Disadvantages | Recommendation & Migration Verdict |
|---|---|---|---|---|
| **Android Language & UI** | Native Android app; exact Compose/XML ratio `5. Unknown` | Native **Kotlin + Jetpack Compose M3** (`compose-bom:2025.10.01`, `minSdk 26`, `targetSdk 36`) | Compose yields compact APKs (`3.12 MB` R8 `adfreeRelease`), 60fps Canvas art, instant dark/2.0x scaling | **Keep Kotlin + Compose.** Zero Flutter/RN rewrite needed. |
| **Android Blocking Service** | **AccessibilityService** (`1. Officially Confirmed` in `regain-legal/privacy`: checks foreground apps, Shorts/Reels & URLs strictly on-device, never uploaded) | **`FocusAccessibility`** + pure **`ModePolicyEngine`** + **`OverlayLifecycleController`** | Equal OS foundation; Regain relies on mature Play production tuning | **Keep AccessibilityService.** Hardened (`windowAnimations=0`, `KeyguardManager`, `TYPE_SYSTEM` height gate, split-screen multi-pane, Home/obscured holds). |
| **App Usage Metrics** | **Android UsageStatsManager** (`1. Officially Confirmed`) | **`UsageTracker.kt`** (`UsageStatsManager`, bounded LruCache 6 MB icons) | Same OS API capability | **Keep `UsageStatsManager`.** Moved Compose Stats queries to `Dispatchers.IO`. |
| **Notification Filtering** | **NotificationListenerService / Whitelist** (`2. Publicly Observable` in Store features) | Auto-DND via `ACCESS_NOTIFICATION_POLICY` only (`DndHelper`) | Regain can mute specific apps while whitelisting calls/mentors; FocusUp uses coarse DND | **Do NOT add full NotificationListener without privacy UX.** Optional scoped `NotificationListenerService` planned for V3.1 (`Priority P2`). |
| **Blocking Overlay Surface** | System overlay (`TYPE_ACCESSIBILITY_OVERLAY` / `TYPE_APPLICATION_OVERLAY` inferred `3. Reasonable Inference`) | **`BlockingOverlay.kt`** custom Android `View` host inside **`FrameLayout`** (`PixelFormat.OPAQUE`) | Native Views attach with zero Compose cold-window overhead | **Keep custom native View host.** Fixed `updateDecisionInPlace` colors, `dispatchKeyEvent` Back key, `48dp` pill targets. |
| **iOS Ecosystem** | **Swift, `FamilyControls`, `ManagedSettings`, `DeviceActivity`, `GRDB.swift`, `Kingfisher`, `Factory`, `APNs`** (`1. Officially Confirmed` in `regainapp.ai/legal/privacy-policy-ios/`) | **Android-only** (`INR 2,500` cap) | Cross-platform reach vs focused Android velocity | **Defer iOS** until Android Play revenue justifies `$99/yr` Apple Developer fee (`38_IOS_AND_SOCIAL_FEATURE_ROADMAP.md`). |
| **Local Database** | iOS `GRDB.swift` (`1. Confirmed`); Android SQLite/Room (`3. Inferred`) | **Raw SQLite WAL (`v8`)** + Keystore **`SecureVault`** | Direct SQL control, zero ORM bloat, deterministic forward migrations | **Keep SQLite v8.** Fixed `schema 6` backup preview, 15s `block_events` dedup, monotonic PIN lockout. |
| **Backend & Cloud Sync** | **Supabase (PostgreSQL + RLS)** + **Firebase Cloud Messaging** (`1. Officially Confirmed` in `regain-legal/privacy`) | **Cloudflare Workers + D1 (`0001..0003`)**, offline-first with zero required login | Regain enables multi-device sync & Focus Rooms; FocusUp runs near `₹0/mo` free tier with zero forced cloud data | **Keep Cloudflare Workers + D1.** Only add optional encrypted cloud sync in future paid Plus phase. |
| **Subscription Infrastructure** | **RevenueCat** (`1. Officially Confirmed` for Play/App Store entitlement management) | Direct **Play Billing `8.3.0`** + Cloudflare Worker `/purchase` & AdMob SSV | RevenueCat simplifies cross-platform receipts (~1% fee above threshold); direct Worker has `$0` middleman cut | **Keep direct Play Billing + Worker.** Isolate dormant Billing usage cleanly on release review. |

---

## 2. Final Architectural Judgment

**Zero framework migration is justified.** Switching FocusUp to Flutter, Supabase, or RevenueCat would consume the entire `₹2,500` budget and weaken FocusUp's offline-first privacy moat without solving a single Android OS blocking edge case.
