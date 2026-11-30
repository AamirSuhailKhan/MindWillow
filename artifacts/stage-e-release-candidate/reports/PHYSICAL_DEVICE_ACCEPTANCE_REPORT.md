# Physical Device Acceptance Report — FocusUp V2.3.0 (`Infinix NOTE 50X 5G`)

**Device Tested:** `Infinix X6857B` (`Infinix NOTE 50X 5G`), Android `16` (API `36`), `720×1600`, `280 dpi`, Wireless ADB.  
**Observed Target Apps:** `YouTube 21.47.483` (`1561317016`), `Chrome 158.0.8127.42` (`812704204`), `Brave 1.100.59` (`430005904`), `Instagram 457.0.0.55.73` (`386314341`), `FourPlayers 3.5.1` (`2590`).

---

## 1. Stage D Baseline (`7925009`) Regression Results (`phase3_7925009/`)

Verified installed `7925009` (`21,844,062` B, `SHA-256: 1DF4B99388A11138FADB0F638568E6EFC8BFBE18DAA54BBC432BEF49940E9F92`) after restoring `screen_off_timeout` (`1800000 -> 15000 ms`):

| Issue | Physical Result on `7925009` | Screenshot Evidence |
|---|---|---|
| **`SD-01` (`YouTube Study`)** | Empty allowlist failed closed (`@khanacademy` & Shorts blocked). After adding `@khanacademy`: channel opened (`16e`, `17g`), Khan lecture `"Testing an engineering design"` played without false comment-drawer block (`17i`), Home feed (`18a`), Shorts (`16h`, `17k`), and unapproved `@TSeries` (`17l`) blocked cleanly. *Honest limitation:* sample video had Made-for-Kids comments disabled by YouTube (`WATCH COMMENTS BTN: None`). Temporary YT rules removed (`0` remaining). | `phase3_7925009/15f, 16e, 16g, 17i, 17k, 17l, 18a` |
| **`SD-03` (`Return home`)** | Blocked fullscreen `FourPlayers` (`09e2`, `10h`); tapping `(360, 954)` `Return home` exited directly to `com.transsion.XOSLauncher/QuickstepLauncher` (`09f2`, `10i`, `12h`, `13e`) via `CATEGORY_HOME` fallback. | `phase3_7925009/09e2, 09f2, 10h, 10i, 13d, 13e` |
| **`SD-06` (`Start focusing`)** | Primary `Start focusing` CTA visibly above fold (`03_focus_tab_7925009.png`, `09c2`, `13b`). | `phase3_7925009/03_focus_tab_7925009.png` |
| **`SD-07` (`Mode count`)** | `All (24)` filter chip displayed accurately; `Group Study` clearly labeled `Preview` (`08b2`, `08c`, `08d`). | `phase3_7925009/08b2, 08c, 08d` |
| **`SD-08` (`Favourite tiles`)** | Equal-height favourite cards aligned cleanly without ragged offsets (`01`, `02d`, `08a`). | `phase3_7925009/01_modes_home_7925009.png`, `08a` |
| **`SD-09` (`Insights labels`)** | Resolved real `PackageManager` app names instead of raw package IDs (`04`, `04b`, `04c`). | `phase3_7925009/04_insights_tab_7925009.png` |
| **`SD-10` (`Customize chips`)** | `3×2` duration presets displayed cleanly inside dialog without edge clipping (`05b`). | `phase3_7925009/05b_customize_chips_7925009.png` |

---

## 2. V2.3.0 (`ec51501`, `versionCode = 4`) In-Place Upgrade & Acceptance (`v230_device/`)

| Area / Issue | Physical Infinix Verification Result | Screenshot / Check Evidence |
|---|---|---|
| **In-Place Upgrade (`v6 -> v7`)** | Seeded `OpticsChapter`, `DeepFocus=50m`, `6` sessions, `1` achievement -> `adb install -r` -> `Success`; Accessibility remained bound; `user_version = 7`, `integrity_check = ok`, `foreign_key_check = []`, `24` `mode_preset_state` rows backfilled (`deep_focus customized=1`). | SQLite PRAGMAs + `v230_device/01_v230_modes_home.png` |
| **`SD-02` (`Chrome` & `Brave`)** | Under `Browser Study Mode`, Chrome allowed `khanacademy.org` (`17a`), scroll-hidden omnibox (`17b`), cookies prompt & bottom 3-dot overflow menu (`18c`), and blocked `example.com` (`17d`) holding **`60s` steady overlay (`6/6` checks, `0` crashes)** (`17e`); Brave allowed `khanacademy.org` (`17f`) and blocked `example.com` even with Translate popup (`17g`). | `v230_device/17a..17g`, `18c_chrome_popup_menu_v230.png` |
| **`SD-04a` (Preset Reset)** | `Reset to recommended defaults` restored `Deep Focus Mode` `50 min -> 90 min · Strict`. | `v230_device/11h`, `11i_deep_after_reset.png` |
| **`SD-04b` (6-State Shield)** | Idle 1-rule displayed `"Protection ready"` / `"1 app will be restricted during sessions"` (`02b`, `02d`); running session displayed `"Protection active"` / `"1 app restricted right now"` (`08d`); force-stop/Accessibility-off displayed `"Protection is turned off"` (`SD-05`). | `v230_device/02b`, `02d`, `08d` |
| **`SD-11` (`2.0x` Font Scale)** | At `font_scale = 2.0`, bottom bar moved to `Modes / Focus / Shield / More` (`More` -> `Plan`, `Insights`), Focus timer tabs stacked, presets rendered cleanly in `2×3` (`19a..19d`). | `v230_device/19a..19d` |
| **`SD-12a` (`Dark Canopy`)** | Theme switched cleanly across `More`, `Modes`, `Focus`, and live `BlockingOverlay` (`20d..21g`); restored to `System`. | `v230_device/20d, 21c, 21g` |
| **`SD-12b` (`Recovery UX`)** | Mandatory checkbox + last-4 confirmation (`29e`), mismatch error (`29g`), Strong Biometric toggle (`29i`), recovery reset -> `"PIN Reset · Save New Recovery Code"` (`31h`); vault checked afterward (`['enc_token_v1', 'parent_pin_fails', 'parent_pin_lock_until']`). | `v230_device/28b..31h` |
| **`SD-13` & Insights Wording** | Pomodoro Break ring showed `"BREAK"`, `"04:58"`, `"Rest & recharge"` (`10d`); Insights Screen Time card updated to `"Grant usage access in Shield"` (`04b`, `08m`). | `v230_device/10d`, `04b`, `08m` |
| **Planner, Hindi, Landscape, SAF Export** | `Plan` `Today / Subjects & Schedules / Chapters & Timetable` + `Generate study timetable` (`33b..33g`); Hindi (`43e`, `43f`) & Landscape (`44a`, `44b`); SAF Export verified `schema=5` & `0` secrets (`22c`, temp file deleted). | `v230_device/22c, 33b..33g, 43e..44b` |

---

## 3. Clean Final Restored Device State & Open Unverified Hardware Gates

- **Restored Device Settings:** `screen_off_timeout = 15000 ms`, `font_scale = 1.0`, Appearance = `System`, Language = `System default` (English), Portrait rotation, `youtube_study_rules = 0`, `VAULT_KEY_NAMES_ONLY = ['enc_token_v1', 'parent_pin_fails', 'parent_pin_lock_until']`, temp `/sdcard/Download/focusup-backup.json` deleted.
- **Residual Synthetic Database Note:** Final DB check recorded `1` benign synthetic task (`OpticsChapter`) and `1` idle rule (`FourPlayers` blocked, `0` active sessions).
- **Still Honestly Unverified on Physical Device:** `FU-UNV-01c` (live Android SAF JSON Merge import completion — interrupted by system Quick Share picker), `FU-UNV-01d` (live launcher widget pin/tap — `0` pinned), `FU-UNV-01e` (supervised phone Reboot `BootReceiver`), `FU-UNV-01f` (live TalkBack voice walkthrough), `FU-UNV-01g` (remaining unlaunched individual built-in mode sessions among all 24), plus live `OLD_CODE_REJECTED` UI click & non-kids YouTube Watch Comments drawer toggle.
