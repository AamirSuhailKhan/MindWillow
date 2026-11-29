# Stage C Baseline Preservation Manifest (`777a9a6`)

- **Preserved Git Baseline Commit:** `777a9a6` (`git tag baseline-v2.1-777a9a6`)
- **Archived Original APK:** `artifacts/stage-c-release-candidate/baseline/app-debug-777a9a6.apk` (`25,241,380 bytes`)
- **Archived APK SHA-256:** `17FCC45641E1D1FAE717DE2A54060066316465968E24A16E58068946015701F5`
- **APK Signer Identity (`apksigner verify --print-certs`):**
  - `DN`: `C=US, O=Android, CN=Android Debug`
  - `SHA-256`: `e0dd00cccaee4e9f88722721100b5efab1d46f2cd7fb6e4f35be49aeaf59fabc`
- **Preserved Stage A/B Audit Evidence (Untouched):**
  - `80` baseline screenshots (`artifacts/full-device-audit/baseline/screenshots/`)
  - Sanitized logs & UI XML dumps (`artifacts/full-device-audit/logs/`)
  - Original 26 Stage A/B audit reports (`artifacts/full-device-audit/reports/`)
- **Preserved Baseline Automated Test Health:**
  - `:core:test` (`13/13` PASS: `RulesTest` 7, `ModeAndSafetyTest` 6)
  - `:app:testDebugUnitTest` (`11/11` PASS: `AppLogicTest`)
  - `backend` `node --test backend/test/*.test.mjs` (`7/7` PASS)
  - `:app:lintDebug` (`0` errors, `46` warnings)
