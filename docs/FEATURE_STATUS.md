# Feature status & release scope

Statuses: **authored** = actual source included but Android compilation/device integration not verified; **locally tested** = actual standalone automated checks executed; **pending** = not implemented or requires external setup. This is not full Regain parity.

| Capability | Status | Caveat |
|---|---|---|
| Native UI, dashboard, dark theme, onboarding | Authored | Device layout, animations and accessibility testing pending |
| Focus timer, flexible/strict commitment, manual Pomodoro break | Authored / clock locally tested | Strict is a voluntary 10-second delay; no OS lockdown. No automatic work/break cycling. |
| App picker and full app blocking | Authored / rules locally tested | Accessibility service/overlay must be tested on real phones, including emergency cases |
| Daily usage limits and usage report | Authored | UsageStats estimates may vary by device/time bucket. Requires permission |
| Recurring schedules, overnight days | Authored / schedule logic locally tested | Service must remain enabled; OEM behavior varies |
| Reels, Shorts, Facebook Reels | Experimental authored | Resource-ID heuristics; no claims of supported-version coverage; disable or hide if device tests fail |
| Website blocking | Experimental authored | Address-field heuristic for Chrome/Firefox/Edge; not a VPN or network firewall; private tabs/hidden URL unsupported |
| Study tasks, subjects, exam countdown, goals | Authored | Local only |
| Weekly stats, session history, streaks and leaf counter | Authored | Actual local DB data; visual garden and advanced achievements not implemented |
| Ambient sound | Authored | One original generated noise loop; stops when app leaves foreground; not a background player |
| Rewarded ad integration | Authored / signature+ledger locally tested | UMP, test/live ads, SSV end-to-end require device and account; adults only |
| 60 reward minutes | Backend and client authored, local ledger tests pass | Upfront planned minutes, no unused refund; on crash between debit/start credits may be lost; implement durable recovery before public sale |
| Play monthly billing | Authored / entitlement logic locally tested | Real Play products, price, purchase/renew/restore/ack not tested. New paid sessions online. |
| Private access code backup/recovery | Authored | User must save secret; no password/email recovery, no automatic device migration; test before sales |
| Cloudflare D1 and API | Authored / local Node SQLite route tests pass | No deployment, no Cloudflare runtime test, rate-limiting review pending |
| Local data delete / remote delete | Authored / remote SQLite route locally tested | Test on device. Does not cancel subscription. |
| Website, policy drafts, CI | Authored | No deployment/build/approval. |
| Hindi localization | Pending | UI English only. |
| Rich garden, achievements, home widgets, full theme library | Pending | Leaf counter/light-dark only. |
| Multiplayer, YouTube channel allowlist, cloud sync, AI assistant, iOS | Pending | Out of initial scope. |
| Custom admin dashboard, remote configuration, Crashlytics, feedback/referrals | Pending | Use provider consoles for initial monitoring. |
| Release signing, store listing, Play compliance, closed testing | Pending | Operator + account + testers required. |

**Public launch blockers:** Android compilation and lint, device verification (particularly blocking safety), billing/ad production sandbox tests and release compliance, private account recovery support, durable debit/start recovery and refund support, infrastructure abuse protection, website/legal completion, signed AAB and approval. Do not sell the selective blocker as reliable until tested on current versions. Do not claim full feature parity or launch-ready status.
