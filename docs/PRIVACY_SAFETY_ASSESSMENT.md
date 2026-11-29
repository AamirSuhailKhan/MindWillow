# FocusUp V2 — Privacy, Child Safety & Security Assessment

## 1. Security Architecture & Local Credential Protection
- **Parent PIN & Offline Recovery (`SecureVault.kt`):**
  - 4–8 digit caregiver PINs are hashed with 16-byte `SecureRandom` salts using `PBKDF2WithHmacSHA256` (65,536 iterations) and encrypted at rest via **Android Keystore (`AES/GCM/NoPadding`, 256-bit)**.
  - Rate-limited verification tracks failure counts and enforces escalating cooldown lockouts (30s after 5 tries, 2m after 7, 10m after 9) persisted across process restarts and clamped against far-future wall-clock manipulation.
  - Optional Android `BiometricPrompt` (`API 28+`) delegates unlock strictly to OS-verified biometrics with PIN fallback.
  - Installation bearer secrets stay inside `stillfocus_vault` (`allowBackup="false"`, excluded in `data_extraction_rules.xml` and `backup_rules.xml`, omitted from local JSON study exports).

## 2. Child Safety, DPDP (India) & Google Play Families Compliance
- **Ad & SDK Isolation (`Monetization.kt`, `MainActivity.kt`):**
  - Neutral `UserAgeContext` defaults to `UNKNOWN`.
  - When `ageContext != ADULT_18_PLUS` OR `kidsModeActive == true`: `MobileAds.initialize`, UMP consent forms, rewarded ad loads, and Play billing flows are **blocked in code** (`childSafeIsolated == true`) and hidden from UI.
  - Zero analytics SDKs, zero behavioral child profiling, zero keylogging, zero screenshot capture, and zero off-device transmission of app lists or screen text.
- **Honest Legal Limitation:** As clearly displayed inside the Parent Area and Privacy Policy, a local on-device caregiver PIN locks local FocusUp controls and does **not** substitute for verifiable statutory parental consent under India's DPDP Act, 2023 Section 9 or Google Play Families Program review.
- **Official YouTube Kids Boundary:** FocusUp does not claim to filter YouTube Kids or alter YouTube's recommendation algorithm. When Kids Mode is active and regular YouTube or `youtube.com` is opened, FocusUp presents a Kids-safe boundary directing to official `com.google.android.apps.youtube.kids` and guides parents toward **Approved Content Only** + **Google Family Link**.

## 3. Accessibility, VpnService & Web Filtering Limitations
- **Why No `VpnService` Yet:** Running an always-on local VPN tunnel drains battery, complicates Play Console `VpnService` declarations alongside mixed adult/child audiences, and breaks or prompts suspicion if HTTPS inspection were ever implied. FocusUp V2 therefore keeps `VpnService` absent and uses explicit local URL-bar domain/category matching on supported browsers (`Chrome`, `Firefox`, `Edge`, `Brave`, `Opera`, `Samsung Internet`, `Vivaldi`) plus an explicit `BLOCK_BROWSER_UNSUPPORTED` warning on unsupported browsers.
- **Experimental Content Rules:** YouTube Study Mode (Home/Explore/Comments view-ID checks) and Reels/Shorts detection depend on third-party app updates and are explicitly flagged as experimental until tested on live physical device app versions.
- **OS Security Controls Preserved:** Safe system packages (launcher, emergency/default dialer, Settings, PermissionController, PackageInstaller, active IME keyboards, SafetyHub) remain always accessible, and FocusUp never uses Device Admin / tamper locks that prevent lawful uninstallation.
