# YouTube Filtering & Browser Restriction Test Report — FocusUp V2.1 (`777a9a6`)

**Scope:** `YouTubeAndBrowser.kt` (`1-343`), `Rules.kt` (`1-200`), `ModeEngine.kt:888-908`, `FocusAccessibility.kt:300-345`, `ModesScreen.kt:962`, `BlockScreen.kt:325-343, 361`.
**Live Hardware Targets:** Google YouTube (`com.google.android.youtube`), Google Chrome (`com.android.chrome`), Brave Browser (`com.brave.browser`), Instagram (`com.instagram.android`).

---

## 1. YouTube Shorts & YouTube Study Mode Audit (`FU-001`, `FU-014`)

### 1.1 Live Hardware Test (`https://www.youtube.com/shorts/aqz-KE-bpKQ`)
- **Test setup:** `FocusAccessibility` bound, `YouTube Study Mode` (`youtube_study`) active (`shorts=true`).
- **Observed Result (`yt_study_shorts_logcat.txt`):** FocusUp successfully recognized the Shorts view hierarchy and attached `BlockingOverlay` immediately.
- **Defect Hit:** Triggered **`FU-001`** (1.2s self-destruct strobe loop), allowing touch bleed-through back into the Shorts player during destroy/recreate gaps.

### 1.2 Code Audit Defects in `YouTube Study Mode` (`FU-014`)
1. **Empty Allowlist = Unrestricted Regular Videos:** `YouTubeAndBrowser.kt:180-223` (`evaluateYouTubeScreen`) immediately returns `null` when `approvedItems.isEmpty()` (the out-of-the-box state shown in `06c_shield_yt_study.png`), meaning tapping 1-tap `YouTube Study Mode` leaves **all distracting regular YouTube videos unblocked**.
2. **`SEARCH` Always Permitted:** `SEARCH` screen returns `null`, letting users browse unlimited YouTube search thumbnails and descriptions.
3. **Permissive 4-Char Substring Matching:** Matching scans a concatenated `350`-character `ytSnippet` (title + comments preview + description + channel text) with `cleanHandle.length >= 4 && cleanHandle in normalizedScreen` — any video mentioning a 4-letter study keyword (e.g., `"ncert"`, `"khan"`) anywhere visible on screen slips through.

---

## 2. Instagram Reels Audit (`com.instagram.android`) — Live Failure (`FU-013`)

- **Test setup:** `FocusAccessibility` bound, `shorts = true` (`Block Reels & Shorts` toggled ON), `YouTube Study Mode` active (`reelsRequested = true`).
- **Live Test (`steps/2577/output.txt:67-95`):** Launched `https://www.instagram.com/reels/` (`UrlHandlerActivity -> InstagramMainActivity`).
- **Observed Result:** **0 `BlockingOverlay` windows attached** across a 3-second observation window while Instagram Reels played on screen.
- **Root Cause (`Rules.kt:139-157`, `FocusAccessibility.kt:300`):** Current Play Store Instagram builds either obfuscate/rename Reels container view IDs beyond `INSTAGRAM_REEL_IDS` (`clips_viewer_view_pager`, `clips_viewer_root`, `clips_video_container`, `clips_swipe_refresh_container`) or nest them deeper than `scanNodes` `maxNodes = 180`.
- **Launch Alignment:** Per `docs/TEST_PLAN.md` requirements, FocusUp must either capture verified live Play Store IG Reels view signatures or avoid overclaiming IG Reels enforcement until proven reliable.

---

## 3. Chrome & Brave Browser Blocking Audit (`FU-001`, `FU-015`, `FU-016`, `FU-026`)

### 3.1 Live Hardware Test (`https://example.org` Blocked Domain)
- **Browser UI Inspection (`task-2548`):** Both `com.android.chrome` and `com.brave.browser` expose `url_bar` cleanly via accessibility when visible.
- **Observed Result (`chrome_domain_block_logcat.txt`, `brave_domain_block_logcat.txt`):**
  - Chrome: Blocked `example.org`, then cycled attach/destroy at `20:47:38.280 -> .517 -> .809` (`FU-001`).
  - Brave: Blocked `example.org`, then cycled attach/destroy at `20:47:42.325 -> 43.267 -> 43.576 -> 43.657` (`FU-001`).

### 3.2 Serious Browser Domain & Allowlist Defects
1. **`browserAllowMode` Fails Open When `url_bar` Is Hidden (`FU-016`):**
   - `ModeEngine.kt:888-908` guards `if (browserAllowMode != null && ctx.detectedBrowserHost != null)`.
   - Scrolling down inside Chrome/Brave collapses the top toolbar (`url_bar` leaves screen or exceeds `maxNodes = 180`), and once the `15,000 ms` (`BROWSER_HOST_CACHE_MS`) cache expires, `detectedBrowserHost` becomes `null` — silently dropping `Browser Study Mode` allowlist protection until the user scrolls back up.
2. **`ModesScreen` Skips `normalizeDomainRule()` (`FU-026`):**
   - `BlockScreen.kt:336` normalizes saved domains cleanly, whereas `ModesScreen.kt:962` splits raw text (`domainsText.split(',')`), so saving `https://example.org/foo` inside a custom mode fails `hostMatches()`.
3. **Keyboard Crushes `Save domains` CTA (`FU-015`):**
   - On physical hardware (`ui_sw_mid.xml`), opening the keyboard to enter blocked domains keeps `NavigationBar` pinned above the IME (`y = 1110..1250`), slicing `Save domains` into `[67,1051][653,1110]` and ignoring automated/tight taps (`task-2647`) until the keyboard is dismissed and the list is manually scrolled (`task-2657`).
4. **Hardcoded Category Copy & Technical Jargon (`FU-035`, `FU-039`):**
   - Browser category labels (`BlockScreen.kt:361`, `"Adult & Unsafe Sites"`, `"Social Media"`) stay English in Hindi mode, and consumer cards expose `"accessibility view IDs"` / `"HTTPS MITM interception"`.
