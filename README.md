# Cairn

> **Small stones, steady days.** An offline-first Android sanctuary for intentional time-blocking, habits, spaced recall, Direct-Boot alarms, and private reflection — paired with a lightweight local React companion.

[![Repository Checks](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/repo-checks.yml/badge.svg)](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/repo-checks.yml)
[![Cairn Android Emulator QA Lab](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/cairn-qa-emulator.yml/badge.svg)](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/cairn-qa-emulator.yml)

**Package ID:** `io.github.mobinis.cairn` · **Version:** `3.6.0` (`versionCode = 37`) · **Android:** `minSdk 26` / `targetSdk 36` · **License:** None committed yet

---

## Download & Project Site

- **Latest prerelease APK:** [Cairn v3.6.0 Debug APK (`latest-apk`)](https://github.com/mobinis/Self-care-and-life-changing-v3/releases/tag/latest-apk) — includes `.sha256` checksum. *(Debug build, not Play Store signed.)*
- **Live project website:** [Cairn on GitHub Pages](https://mobinis.github.io/Self-care-and-life-changing-v3/) — built from [`docs/site/`](docs/site/index.html) and deployed automatically via [`.github/workflows/pages.yml`](.github/workflows/pages.yml).

---

## What Cairn Includes

| Area | Status | Notes |
|---|---|---|
| **Today & Time-Blocking** | Implemented | Four Today sub-tabs (`Now`, `Agenda`, `Pulse`, `Hubs`), Timeline & 24h Grid, Low-Energy Mode (MVD), Focus Timer, adjacent-block merging, Evening Shutdown. |
| **Growth Hubs & Recall** | Implemented | 14 hubs (Domains, Systems, Things Learned, Roadmap, Mindmap, Body, Studio, Lab, SM-2 Recall, Library, Exploration, Compounding, Virtues, Life Atlas). |
| **Reflect, Insights & Recovery** | Implemented | Private journal, Insights analytics, Breath Pacer, Urge Surfing, Thought Reframe, Pocket Wins Jar, Fieldbook guides. |
| **Direct-Boot Alarms & Cues** | Implemented | Device-protected alarm storage, `AlarmReceiver` / `BootReceiver`, health check panel, hard lockscreen & gentle cues. Zero `SYSTEM_ALERT_WINDOW`. |
| **Privacy & Local Vault** | Implemented | Room schema `v5`, Android Keystore AES-256-GCM encryption, PBKDF2 rate-limited PIN lock, optional biometric unlock, `FLAG_SECURE`, checksum-verified SAF backups & encrypted archives. |
| **Plugins & Visual Studio** | Implemented | Local plugin registry, validated `plugin://` deep links, visual studio panes, loopback-guarded MCP bridge config. |
| **Optional BYOK AI Hub** | Implemented | User-supplied keys only (Gemini, OpenRouter PKCE, Anthropic, Groq, Ollama). Completely optional — core app works 100% offline. |
| **Web Companion (`src/`)** | Implemented | React 19 + TypeScript + Vite mirror backed by `localStorage` for desktop preview and domain engine testing. |

---

## Architecture

- **`native/`** — Production Android app: Kotlin `2.0.21`, Jetpack Compose (Material 3, BOM `2024.12.01`), Navigation Compose `2.8.4`, Room `2.6.1` (schema `v5`), DataStore Preferences, WorkManager, AGP `8.7.3`, KSP `2.0.21-1.0.28`, R8 release shrinking. (`182` main `.kt`, `100` unit test `.kt`, `13` `androidTest` `.kt`.)
- **`src/`** — React `19.3` + TypeScript + Tailwind CSS v4 + Vite `8.4` web companion (`51` `.ts`/`.tsx` files, single `bun.lock` lockfile).
- **`docs/site/`** — Zero-dependency public GitHub Pages site (`HTML` / `CSS` / `JS` + editorial imagery under `docs/site/assets/`).
- **`scripts/quality/`** — Static QA, Kotlin syntax check, test inventory validation, Bug Radar v3, UIAutomator screen/modal classifier, and multi-API emulator exploration & instrumentation runners.

---

## Current Verification Status (Honest Summary)

Latest completed GitHub Actions baseline on commit `5f278f4f1f`:

- **`Repository Checks` (`50971666452`):** **PASS** (`verify-agent-skills`, `verify-static-and-ts`).
- **`Deploy GitHub Pages` (`50971666444`):** **PASS** — live at [mobinis.github.io/Self-care-and-life-changing-v3](https://mobinis.github.io/Self-care-and-life-changing-v3/).
- **`Cairn Android Emulator QA Lab` (`50971666463`):**
  - Android Static QA & JVM Tests (JDK 17): **PASS** (`+1` new PIN lifecycle regression test added locally → `1,048` total, `CI_PENDING`).
  - Web Companion (`bun install --frozen-lockfile`, `64/64` tests, build): **PASS**
  - Debug APK & Instrumentation Test APK: **PASS**
  - API 35 Exploration & Chaos (`157360065748`): **PASS** — Issue `#101` (`LAUNCHER_ANR`, `recovery=RECOVERED`) reported **`CLEAN`**.
  - API 26 Instrumentation: **PASS**
  - API 34 & API 35 Instrumentation: **Issue `#74` (`post_recreate_unlock`)** — full `uiSnapshot` recovered on **both** API 34 and API 35 showing `PIN entry 0 of 4 digits` (`Enter your 4-digit PIN to unlock`). That disproves the stuck-`isVerifying` hypothesis; follow-up hardening adds `rememberUpdatedState` in `PinLockScreen.kt`, sibling `try/finally` in `SettingsScreen.kt`, a JVM lifecycle regression test, and zero-secret VM/entry-trace diagnostics to pinpoint the exact branch on the next CI run.

See [`docs/engineering/FINAL_VERIFICATION_REPORT.md`](docs/engineering/FINAL_VERIFICATION_REPORT.md) and [`docs/governance/VERIFICATION_LEDGER.md`](docs/governance/VERIFICATION_LEDGER.md) for full details separating locally verified checks from CI-pending and blocked items.

---

## Build & Verify Locally

### Native Android (requires JDK 17 & Android SDK 36)

```bash
cd native
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
```

### Web Companion & Static Quality (requires Bun 1.4.5, Node 22+, Python 3)

```bash
bun install --frozen-lockfile
bun run lint
bun run test
bun run build
bash scripts/quality/run-qa.sh --tier 1
```

---

## Engineering Documentation

- [`AGENTS.md`](AGENTS.md) — Engineering rules, quality gates, and protected invariants
- [`docs/engineering/FULL_PROJECT_AUDIT.md`](docs/engineering/FULL_PROJECT_AUDIT.md) — Full project audit findings
- [`docs/engineering/ISSUE_REGISTRY.json`](docs/engineering/ISSUE_REGISTRY.json) — Structured issue registry
- [`docs/engineering/ARCHITECTURE_AND_CONSISTENCY_AUDIT.md`](docs/engineering/ARCHITECTURE_AND_CONSISTENCY_AUDIT.md) — Android ↔ Web & architectural consistency
- [`docs/engineering/DEPENDENCY_AND_COMPATIBILITY_AUDIT.md`](docs/engineering/DEPENDENCY_AND_COMPATIBILITY_AUDIT.md) — Dependencies, lockfiles, assets, and CI actions
- [`docs/engineering/TEST_COVERAGE_MATRIX.md`](docs/engineering/TEST_COVERAGE_MATRIX.md) — Test suites and verification gaps
- [`docs/engineering/GITHUB_PRESENCE_REDESIGN.md`](docs/engineering/GITHUB_PRESENCE_REDESIGN.md) — GitHub Pages & README redesign summary
- [`docs/engineering/ENGINEERING_LESSONS.md`](docs/engineering/ENGINEERING_LESSONS.md) — Root-cause knowledge base (`EL-001`–`EL-023`)
- [`docs/governance/VERIFICATION_LEDGER.md`](docs/governance/VERIFICATION_LEDGER.md) — CI history & verification ledger
- [`docs/quality/BUG_REGISTER.md`](docs/quality/BUG_REGISTER.md) — Historical and active defect register
