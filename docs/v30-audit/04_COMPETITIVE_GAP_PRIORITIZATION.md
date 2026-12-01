# Competitive Gap Prioritization & Product Strategy (`04_COMPETITIVE_GAP_PRIORITIZATION.md`)

**Strategy Rule:** Do not build shallow Regain clones. Win trust first via rock-solid blocking stability, zero fake features, privacy, free student utility, and safe family controls.

---

## Tier 1 — P0 / P1 Solved & Ready for Hardware Acceptance

1. **Blocking Stability & Zero-Flicker Overlay (`P0` -> Code Fixed, Hardware Verification Pending):**
   - Eliminated WindowManager enter/exit animations (`windowAnimations = 0`), fixed cutout bleed, removed `FLAG_ALT_FOCUSABLE_IM`, fixed height-unbounded `TYPE_SYSTEM` teardown, added `KeyguardManager` check, added Home-exit & obscured content-block holds, enabled split-screen/PiP multi-pane evaluation, fixed `updateDecisionInPlace` styles, fixed `FloatingPill` RTL drag & `48dp` targets.
2. **Data Integrity (`P0` -> Fixed & Tested):**
   - Fixed `Store.previewLocalBackupJson()` rejecting `schema = 6` exports; fixed `sourceRuleId` / `last_opened_at` preservation across restore; protected Keystore `enc_token_v1` ciphertext from silent wipe.
3. **Centralized Monotonic Authorization (`P1` -> Fixed & Tested):**
   - Closed wall-clock bypasses on `StrictExitProof` & `SecureVault` lockout; fixed `ActiveModeClock.resume` across reboots; unified `SessionTemplate` overrides + `advancedMode` `intention`/`stopwatchMode` + `pomodoro_cycle` isolation; fixed `AmbientAudioService` rotation survival & pause sync.
4. **Google Play Accessibility & Value Truth (`P1` -> Fixed):**
   - Updated `disclosure_body` (EN+HI) to match actual free-mode/Kids/selective enforcement; removed false Plus unlock claims; enforced `legacyShortsEnabled`/`legacyDomains` honestly; hid non-functional `+15m pass` on YouTube Kids.

---

## Tier 2 — P2 Competitive Enhancements for V3.1 (Next Product Sprint Post-V2.4 Hardware Pass)

1. **Opt-In Distraction Notification Blocker (`NotificationListenerService`):** Mute distracting social notifications during active Focus with essential caller/calendar whitelisting (`₹0` infra cost, high student retention value).
2. **Optional Official YouTube Data API v3 Search Integration:** Plug into existing `YouTubeDataApiProvider` behind user/backend quota controls cleanly once Cloudflare Worker is deployed.
3. **Subject Analytics Card in Insights:** Aggregate real historical focus minutes per subject (`sessions.subject`) cleanly in `StatsScreen`.
4. **Richer Soundscapes:** Bundle 2–3 compact loopable SIL/CC0 ambient tracks or richer brown/pink/rain procedural presets (`₹0` cost).

---

## Tier 3 — Intentionally Deferred Until Post-Launch Revenue (`P3 / External`)

- **Invite-Only Study Rooms & Private Accountability Partners (`group_study`):** Requires Cloudflare Durable Objects/WebSockets, moderation tools, and abuse rate limits beyond the `INR 2,500` seed ceiling.
- **iOS Companion App (`FamilyControls` / SwiftUI):** Requires `$99/yr` Apple Developer membership and dedicated Apple Screen Time entitlements.
