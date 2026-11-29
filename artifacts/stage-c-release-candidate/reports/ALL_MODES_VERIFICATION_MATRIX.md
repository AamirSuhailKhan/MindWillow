# All Modes Verification Matrix — FocusUp V2.2 Release Candidate

**Catalog Inventory (`ModeCatalog.defaultModes()`):** **`24` built-in active local modes** + **`1` disabled future preview (`group_study`, `futureScoped=true`, `enabled=false`)** + unlimited user custom modes (`custom_*`).

---

## Built-In Modes (`24` Active Local + `1` Future)

| # | ID | Built-In Category | Stage C Behavior / Preset Hardening | Verification Scope |
|---|---|---|---|---|
| 1 | `study` | Study (Fav) | Blocks expanded `DEFAULT_SOCIAL_PACKAGES` + `DEFAULT_GAMING_PACKAGES`, Shorts & Reels | `:core:test` (`ModeAndSafetyTest`) |
| 2 | `kids` | Family (Fav) | `allowlistMode = true` (`YOUTUBE_KIDS_PKG`), Kids PIN exit gate, Bedtime/School schedule supremacy, strictly ad-free | `:core:test`, `adfree` manifest audit |
| 3 | `youtube_study` | Study (Fav) | Fails closed when approved list is empty (`youtube_no_approved_items`), `STRUCTURED_META_IDS` extraction, Search blocked when `blockHomeAndRecs=true`, word-boundary token matcher (`>= 3` chars) | `:core:test` (`Milestone5CoreTest`, `ModeAndSafetyTest`) |
| 4 | `deep_focus` | Study (Fav) | `90m`, Strict 10s exit delay, blocks Social + Video (`+Hotstar/+JioCinema`) + Gaming (`+FreeFireMax/+LudoKing`) | `:core:test` (`Milestone5CoreTest`) |
| 5 | `pomodoro` | Study (Fav) | `25m` focus -> background auto 5m break handled deterministically in `Store` (`PomodoroCompletionPolicy`) | `:core:test` (`Milestone4CoreTest`) |
| 6 | `exam` | Study | `120m` Strict, Safe Browsing unsafe filter, Social + Video + Gaming blocked | `:core:test` (`ModeAndSafetyTest`) |
| 7 | `sleep` | Wellbeing | `480m` (22:30–06:30 overnight schedule), Social + Video + Gaming + Shorts/Reels | `:core:test` (`AppLogicTest` overnight schedule) |
| 8 | `work` | Productivity | `60m`, blocks Social + Gaming + Shorts | `:core:test` (`ModeCatalog`) |
| 9 | `social_detox` | Detox | Blocks expanded `DEFAULT_SOCIAL_PACKAGES` (`+Telegram`, `+Discord`), 30m limit / 10 opens | `:core:test` (`ModeAndSafetyTest` conflict union) |
| 10 | `reels_free` | Detox | Targets Instagram/FB Reels markers + UI experimental disclosure + 1-tap full IG/FB fallback | `:core:test` (`RulesTest`, `Milestone5CoreTest`) |
| 11 | `shorts_free` | Detox | Targets YouTube Shorts view IDs without false positives on `player_view` | `:core:test` (`RulesTest`) |
| 12 | `browser_study` | Study | Allowlist (`DEFAULT_STUDY_SAFE_DOMAINS`), **fails closed** even when omnibox hidden unless NTP (`Milestone5CoreTest`) | `:core:test` (`Milestone5CoreTest`) |
| 13 | `custom` | Custom | Base editable template (`4×2` swatches `48dp+`, `parseDomainRuleInput` normalized domains, categorized app picker) | `:core:test` (`Milestone3CoreTest`) |
| 14 | `safe_browsing` | Safety | Local domain category matching across 9 supported browsers + unsupported browser pause | `:core:test` (`ModeAndSafetyTest`) |
| 15 | `gaming_detox` | Detox | Expanded Indian & global games (`Free Fire MAX`, `Ludo King`, `2 3 4 Player`, `CODM`, `Chess`, `EA FC`, `BGMI/PUBG`) | `:core:test` (`Milestone5CoreTest`) |
| 16 | `morning_routine` | Wellbeing | `45m`, daily `06:30–07:30`, Social + Video | `:core:test` (`ModeCatalog`) |
| 17 | `family_time` | Family | `60m`, Social + Gaming + Video + DND suggested | `:core:test` (`ModeCatalog`) |
| 18 | `reading` | Study | Expanded allowlist (`Kindle`, `Play Books`, `Adobe`, `Docs`, `WPS`, `ReadEra`, `Moon+`); Safe Allowlist Review prevents empty-install lockout (`FU-025`) | `:core:test` (`Milestone2CoreTest`, `Milestone5CoreTest`) |
| 19 | `digital_minimalist` | Detox | `180m`, hard-blocks Gaming + Video, mindful pause on Social; validated non-allowlist safe config | `:core:test` (`ModeAndSafetyTest`) |
| 20 | `weekend` | Wellbeing | `120m` (Sat/Sun `09:00–18:00`), expanded work apps (`Slack`, `Teams`, `Gmail`, `Outlook`, `Zoom`) | `:core:test` (`Milestone5CoreTest`) |
| 21 | `meeting` | Productivity | `30m`, Social + Gaming + DND | `:core:test` (`ModeCatalog`) |
| 22 | `meditation` | Wellbeing | `15m`, Social + Video + Gaming + DND | `:core:test` (`ModeCatalog`) |
| 23 | `mindful` | Wellbeing | `60m`, Mindful Breathing Pause on Social + YouTube | `:core:test` (`ModePolicyEngine`) |
| 24 | `screen_reduction` | Detox | `120m`, daily 30m limit + 8 daily open cap on distracting apps | `:core:test` (`ModeAndSafetyTest`) |
| 25 (Preview) | `group_study` | Study (`futureScoped`) | `enabled = false`, `futureScoped = true` — **excluded** from `All 24 Modes` count (`FU-028`) and shows honest `"Future feature preview"` dialog | `:core:test` (`Milestone7CoreTest`) |
