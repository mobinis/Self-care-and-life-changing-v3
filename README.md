# Cairn

> **Small stones, steady days.** A local-first, offline-capable Android sanctuary for whole-life planning, learning, reflection, and private records.

[![Repository Checks](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/repo-checks.yml/badge.svg)](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/repo-checks.yml)
[![Native Android APK](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/native.yml/badge.svg)](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/native.yml)
[![Cairn Android Emulator QA Lab](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/cairn-qa-emulator.yml/badge.svg)](https://github.com/mobinis/Self-care-and-life-changing-v3/actions/workflows/cairn-qa-emulator.yml)

**Package ID:** `io.github.mobinis.cairn` · **Version:** `3.6.0` (`versionCode = 37`) · **Android:** `minSdk 26` / `targetSdk 36` · **License:** None committed yet

---

## Download

- **Latest prerelease APK:** [Cairn v3.6.0 Debug APK (`latest-apk`)](https://github.com/mobinis/Self-care-and-life-changing-v3/releases/tag/latest-apk) — includes `.sha256` checksum. *(Debug build, not Play Store signed.)*

---

## What Cairn Includes

| Area | Status | Notes |
|---|---|---|
| **Five-root navigation** | Implemented | Persistent **Today · Plan · Learn · Vault · You** shell with global capture/search and mapped legacy routes. |
| **Today & Time-Blocking** | Implemented | Today sub-tabs, Timeline & 24h Grid, Low-Energy Mode, Focus Timer, energy/MVD controls. |
| **Plan & Learning** | Implemented | Goals, projects, tasks, routines, reviews, English Practice Studio, Personal Development, `.clx` learning packs, recall/SM-2, Fieldbook, Life Atlas. |
| **Vault** | Implemented | Privacy-redacted Journal boundary, Notes/Knowledge, Playbooks (16 real-life scripts), Life Records, Mind Map structure, Saved Resources, and Money/Venture workspaces. |
| **You** | Implemented | Profile, whole-life domains, insights/reviews, settings, appearance/accessibility. |
| **Direct-Boot Alarms & Cues** | Implemented | Device-protected alarm storage, `AlarmReceiver` / `BootReceiver`, health check panel, hard lockscreen & gentle cues. Zero `SYSTEM_ALERT_WINDOW`. |
| **Privacy & Local Vault** | Implemented | Room schema `v5`, Android Keystore AES-256-GCM encryption, PBKDF2 rate-limited PIN lock, optional biometric unlock, `FLAG_SECURE`, checksum-verified SAF backups & encrypted archives. |
| **Optional BYOK AI** | Implemented | User-supplied keys only (Gemini, OpenRouter PKCE, Anthropic, Groq, Ollama). Core app works offline without configuration. |
| **Plugins & Visual Studio** | Legacy/optional | Local plugin registry and visual studio remain under audit for Phase 9 simplification. |

---

## Architecture

- **`native/`** — Production Android app: Kotlin `2.0.21`, Jetpack Compose (Material 3, BOM `2024.12.01`), Navigation Compose `2.8.4`, Room `2.6.1` (schema `v5`), DataStore Preferences, WorkManager, AGP `8.7.3`, KSP `2.0.21-1.0.28`, R8 release shrinking.
- **`scripts/quality/`** — Static QA, Kotlin syntax check, test inventory validation, Bug Radar, UIAutomator screen/modal verifier, and multi-API emulator exploration/instrumentation runners.
- **`CAIRN_BLUEPRINT/` & `CAIRN_SOURCE_PROMPT/`** — Verbatim owner-approved Blueprint bundle and recovered source prompt.
- **`docs/rebuild/`** — Phase-by-phase rebuild records: `DELETION_LOG.md`, `VERIFICATION_LEDGER.md`, and migration notes.

The old React/Vite preview (`src/`), root JS manifests/lockfiles, `docs/site/`, and Pages deployment were removed in Blueprint Phase 2 after porting unique playbook content into the native catalog. See [`docs/rebuild/DELETION_LOG.md`](docs/rebuild/DELETION_LOG.md).

---

## Build & Verify

### Native Android (requires JDK 17 & Android SDK 36)

```bash
cd native
./gradlew :app:testDebugUnitTest --no-daemon
./gradlew :app:lintDebug --no-daemon
./gradlew :app:assembleDebug --no-daemon
```

### Repository static QA (requires Python 3 and Node 22 for QA-script checks)

```bash
bash scripts/quality/run-qa.sh --tier 1
```

Runtime Android/Gradle/emulator verification is performed in GitHub Actions CI; check the latest workflow runs and [`docs/rebuild/VERIFICATION_LEDGER.md`](docs/rebuild/VERIFICATION_LEDGER.md) for current evidence, failures, and blockers.

---

## Engineering Documentation

- [`AGENTS.md`](AGENTS.md) — Engineering rules, quality gates, and protected invariants
- [`docs/rebuild/VERIFICATION_LEDGER.md`](docs/rebuild/VERIFICATION_LEDGER.md) — Phase verification ledger (PASS / FAIL / NOT RUN / BLOCKED)
- [`docs/rebuild/DELETION_LOG.md`](docs/rebuild/DELETION_LOG.md) — Removed preview/junk paths, reasons, migration targets
- [`docs/context/MASTER_REQUIREMENTS.md`](docs/context/MASTER_REQUIREMENTS.md) — Authoritative reconciled specification
- [`docs/engineering/ENGINEERING_LESSONS.md`](docs/engineering/ENGINEERING_LESSONS.md) — Root-cause knowledge base
- [`docs/quality/BUG_REGISTER.md`](docs/quality/BUG_REGISTER.md) — Defect register
- [`docs/quality/TEST_GAPS.md`](docs/quality/TEST_GAPS.md) — Known verification gaps
