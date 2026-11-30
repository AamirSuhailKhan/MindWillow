# All-Modes Verification Matrix — FocusUp V2.3.0 (`versionCode = 4`)

**Catalog Contract (`ModeCatalog.defaultModes()` in `core/src/main/kotlin/com/stillfocus/core/ModeEngine.kt`):**
- **Total Catalog Entries:** `25` (`24` enabled local built-in modes + `1` future preview `group_study` with `futureScoped = true, enabled = false`).
- **Verification Integrity:** `ModeAndSafetyTest` and `StageEVerificationTest` assert exact counts (`24` + `1`), unique IDs, valid non-empty allowlist invariant (`!hasInvalidEmptyAllowlist()`), valid `#RRGGBB` hex colors, `PresetSyncEngine` version tracking (`24` rows in `mode_preset_state`), and mode-level enforcement behavior in `:core`. Physical Infinix hardware runs below distinguish **Device Verified Live** vs **Unit / Policy Verified Only** (`FU-UNV-01g`).

---

| # | Mode ID | Built-in Title | Category | Key Policy / Defaults | Live Infinix Evidence | Unit / Code Evidence & Notes |
|---|---|---|---|---|---|---|
| 1 | `study` | Study Mode | Study | 50m, blocks Social + Gaming, Shorts, Reels | **Device Verified** (`v230_device/14h..15f`) — Chrome & Brave domains + block rules | `ModeAndSafetyTest`, `Milestone7AppTest` |
| 2 | `kids` | Kids Mode | Family | 60m, allowlist (`YouTube Kids`), Strict, Kids PIN exit | **Partial Device Verified** (PIN/Recovery & Kids card `24d..31h`) | `ModeAndSafetyTest` (YouTube -> YT Kids redirect + adult override block); full post-PIN child session unexecuted |
| 3 | `youtube_study` | YouTube Study Mode | Study | 45m, YouTube Study allowlist + Shorts blocked, YT 90m limit | **Device Verified (`7925009`)** (`phase3_7925009/15d..18a`) — empty fail-closed, `@khanacademy` watch allowed, Home/Shorts/`@TSeries` blocked | `ModeAndSafetyTest` (`YouTubeAccessibilityRegistry`); sample Khan video lacked active comments on YT server |
| 4 | `deep_focus` | Deep Focus Mode | Study | 90m, Social + Video + Gaming, Shorts + Reels, Strict, DND suggested | **Device Verified (`v230_device/11g..11i`)** — v6 custom 50m preserved & Reset to 90m Strict verified | `PresetAndShieldTest`, `ModeAndSafetyTest` |
| 5 | `pomodoro` | Pomodoro Mode | Study | 25m work -> 5m break, Social, Shorts + Reels | **Device Verified (`v230_device/08i, 10c, 10d`)** — `"BREAK"` + `"Rest & recharge"` subtitle verified live | `Milestone5CoreTest`, `Milestone3CoreTest` |
| 6 | `exam` | Exam Mode | Study | 120m, Social + Video + Gaming, Shorts + Reels, Safe Web, Strict | UI card verified (`Modes`) — live session enforcement **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `ModePolicyEngine` |
| 7 | `sleep` | Sleep Mode | Wellbeing | 480m, Social + Video + Gaming, 22:30–06:30 daily schedule | Schedule evaluation tested via `:core`; live overnight run **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `PresetAndShieldTest` |
| 8 | `work` | Work Mode | Productivity | 60m, Social + Gaming, Mon–Fri 09:00–17:00 | UI card verified (`Modes`) — live session **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `ModePolicyEngine` |
| 9 | `social_detox` | Social Media Detox | Detox | 120m, Social apps, IG 5-launch limit, Reels blocked | Reels/Shield tested in Stage C (`55b2955`); Stage E live run **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `RulesTest` |
| 10 | `reels_free` | Reels-Free Mode | Detox | 60m, Reels blocking (`EXPERIMENTAL`) | Experimental disclosure + 1-tap full fallback tested (`55b2955`); Stage E **Unit Verified Only** | `ModeCatalog`, `RulesTest` |
| 11 | `shorts_free` | Shorts-Free Mode | Detox | 60m, Shorts blocking | Shorts block verified via YT Study live; standalone mode **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `RulesTest` |
| 12 | `browser_study` | Browser Study Mode | Study | 60m, `browserAllowlistMode`, built-in safe study domains | **Device Verified (`v230_device/16h..18c`)** — Chrome & Brave `khanacademy.org` + popup + scroll allow, `example.com` 60s block | `ModeAndSafetyTest`, `evaluateBrowserObservation` |
| 13 | `custom` | Custom Mode | Custom | 30m blank template | Custom creation & 4x2 swatches unit/Stage C verified (`55b2955`); Stage E catalog checked | `ModeCatalog`, `PresetAndShieldTest` |
| 14 | `safe_browsing` | Safe Browsing Mode | Safety | 120m, `blockUnsafeDomains = true` | Browser filtering verified via `Browser Study`; standalone mode **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `RulesTest` |
| 15 | `gaming_detox` | Gaming Detox | Detox | 120m, Gaming packages + 30m limits | **Live Upgrade (`v6->v7`)** & preset backfill unit verified; `FourPlayers` block verified live in Shield/Focus | `PresetAndShieldTest` (`com.dts.freefiremax`, `com.ludo.king`, `com.JindoBlu.FourPlayers`) |
| 16 | `morning_routine` | Morning Routine | Wellbeing | 45m, Social + Video, 06:30–07:30 daily schedule | **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `ModePolicyEngine` |
| 17 | `family_time` | Family Time | Family | 60m, Social + Gaming + Video, DND suggested | **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog` |
| 18 | `reading` | Reading Mode | Study | 45m allowlist (`DEFAULT_READING_STUDY_PACKAGES`), empty-allowlist guard | Guard modal verified (`55b2955`); Stage E live run **Unit Verified Only** (`FU-UNV-01g`) | `ModeAndSafetyTest` |
| 19 | `digital_minimalist` | Digital Minimalist Mode | Detox | 180m, blocks Gaming + Video, Mindful Pause on Social | **Unit Verified Only** (`FU-UNV-01g`) | `ModeAndSafetyTest` (verified Mindful Pause on IG, Allow on Notes, Block on PUBG) |
| 20 | `weekend` | Weekend Mode | Wellbeing | 120m, Work comm apps, Sat–Sun 09:00–18:00 | **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog` |
| 21 | `meeting` | Meeting Mode | Productivity | 30m, Social + Gaming, DND suggested | **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog` |
| 22 | `meditation` | Meditation Mode | Wellbeing | 15m, Social + Video + Gaming, DND suggested | **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog` |
| 23 | `mindful` | Mindful Mode | Wellbeing | 60m, Mindful Pause on Social + YouTube | **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `ModePolicyEngine` |
| 24 | `screen_reduction` | Screen-Time Reduction | Detox | 120m, 30m daily limits (Social + Video), 8-launch limits (Social) | **Unit Verified Only** (`FU-UNV-01g`) | `ModeCatalog`, `ModePolicyEngine` |
| 25 | `group_study` | Group Study Mode (Future) | Study (Preview) | 50m, `futureScoped = true`, `enabled = false` | **Device Verified (`7925009`)** (`phase3_7925009/08c, 08d`) — `"All (24)"` excludes it; clearly labeled `"Preview"` | `ModeAndSafetyTest`, `StageEVerificationTest` |
