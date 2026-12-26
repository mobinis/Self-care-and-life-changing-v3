# Cairn — Canonical Decision Log

> **Append-only rationale record.** Never silently delete superseded or rejected decisions; mark status changes explicitly with dates and rationale.

## Active Approved Decisions

| ID | Date | Status | Decision | Rationale & Authority |
|---|---|---|---|---|
| **DEC-001** | `2026-12-25` | **APPROVED** | **Learning progression = Hybrid** | Guided foundations and prerequisites by default; free exploration and skip demonstrated knowledge; skipped gaps stay visible and revisitable (`00_READ_ME_FIRST.md`, Owner approval). |
| **DEC-002** | `2026-12-25` | **APPROVED** | **Visual experience = Hybrid** | Calm, warm, cozy, editorial daily screens; immersive, visual, subtly game-like learning and capability progression (`00_READ_ME_FIRST.md`, `04_VISUAL_REFERENCE_PROMPTS.md`, Owner 2026-12-26 cozy directive). |
| **DEC-003** | `2026-12-25` | **APPROVED** | **Learning content = Both** | Built-in foundational curricula plus personal resources, external research, imported `.clx` packs, and custom paths (`00_READ_ME_FIRST.md`). |
| **DEC-004** | `2026-12-25` | **APPROVED** | **Platform = Native Android (`native/`), React/Vite preview (`src/`) = Migrate-then-Delete** | Supersedes older `AGENTS.md §7` and `phase_2_5` "optional stateless web companion" option. **Hard gate:** do NOT delete `src/` until browser `localStorage` (`v28`/`v27`/`*_corrupt_backup_*`) is exported/classified and unique `src/data/lifeSkillsPlaybook.ts` content is migrated natively. |
| **DEC-005** | `2026-12-25` | **APPROVED** | **Root navigation = Exactly 5 destinations: `Today · Plan · Learn · Vault · You`** | No root tab per life domain. Global Capture and Global Search available across the app. `VaultHubScreen.kt` already exists and must be registered as `SanctuaryRoute.VAULT` (`BottomNavGroupId.VAULT`). |
| **DEC-006** | `2026-12-25` | **APPROVED** | **Context-recovery system (`docs/context/`) is mandatory core memory** | Must preserve the original foundational prompt (archived in `CAIRN_SOURCE_PROMPT/` with a provenance note; the recovered copy is not guaranteed byte-identical to the owner's original text) and the complete Blueprint Bundle, plus prompt-vs-blueprint gap items, manifest, append-only session log, and clean-clone acceptance test. |
| **DEC-007** | `2026-12-26` | **APPROVED** | **Restore Robolectric `sdk35` artifact alongside `sdk34` in `robolectricSdk`** | Proven from Robolectric `4.14.1` source (`SandboxManager.java:65`, `DefaultSdkProvider.java:78`): `SandboxManager` always resolves `sdkCollection.getMaxSupportedSdk()` (API 35) as `compileSdk` even when every test runs at `runtimeSdk = 34`. Fixes 217/217 failing JVM Robolectric tests. Supersedes `510c159`. |
| **DEC-008** | `2026-12-25` | **APPROVED** | **Protected Invariants Remain Intact Unless Explicitly Migrated** | Room schema v5 (`5.json`), Keystore AES-GCM cipher, PIN/biometrics, Direct Boot alarms, `AndroidManifest.xml` exported components, `io.github.mobinis.cairn` identity, and fail-closed release signing. |
| **DEC-009** | `2026-12-25` | **APPROVED** | **AI = Optional, bounded, permissioned assistance; no embedded developer agent IDE** | Core app works offline without AI keys. Journal, recordings, finance, People, and secrets excluded by default. Legacy MCP/swarm/developer harness is a replacement/removal candidate. |
| **DEC-010** | `2026-12-26` | **APPROVED (owner restated "do all the things in prompt")** | **Execute Blueprint Prompt 2 preview removal + docs/site retirement now** | Owner explicitly directed all Blueprint prompts be executed and prompt docs relocated to `CAIRN_BLUEPRINT/` / `CAIRN_SOURCE_PROMPT/`. Unique playbooks (8 categories / 16 guides) were verified natively (`LifeSkillsPlaybookParityTest`); `src/`, root JS manifests/lockfiles, `docs/site/`, `pages.yml`, Bun setup, web CI steps, and web-only QA scripts were removed. `OPEN-001` browser export could not be performed from the container and remains an owner-side recovery note. See `docs/rebuild/DELETION_LOG.md` and `VERIFICATION_LEDGER.md`. |
| **DEC-011** | `2026-12-26` | **APPROVED** | **Global Capture Inbox canonical owner = `AppState.captureInbox` via `CaptureInboxEngine`** | Fast auto-saved capture from Quick Add anywhere, durable across process death/backups, with optional type label and later Vault `Inbox` triage. Backward-compatible optional field keeps Room schema v5 intact; conversions write to canonical `connectedTasks` / `connectedGoals` / `learnedItems` and never create parallel task/goal/note stores. Converted captures remain immutable lineage records. Global Search includes non-trashed captures under Notes & Atlas while journal privacy isolation stays unchanged. |

## Superseded / Rejected Decisions

| ID | Date | Status | Prior Proposal / Decision | Why Superseded / Rejected |
|---|---|---|---|---|
| **SUP-001** | `2026-12-25` | **SUPERSEDED** | `AGENTS.md §7` & `phase_2_5`: keep `src/` as lightweight/optional web companion | Owner explicitly mandated deletion of the React/Vite preview after safe data/content migration (`DEC-004`). |
| **SUP-002** | `2026-12-25` | **SUPERSEDED** | 4-tab bottom bar (`Today · Plan · Learn · You`) with `Vault` hidden/mapped to `Learn` | Owner approved 5-root architecture including `Vault` (`DEC-005`). |
| **SUP-003** | `2026-12-26` | **SUPERSEDED** | Commit `510c159` removing `robolectric-android-all-sdk35` as "unneeded" | Based on false assumption that `@Config(sdk = [34])` skips SDK 35 resolution; disproved by `SandboxManager.java:65` (`DEC-007`). |
| **REJ-001** | `2026-12-25` | **REJECTED** | Clean-slate Android rewrite | High risk to proven alarms, Keystore, backup, and domain work; controlled teardown/rebuild on `native/` chosen instead. |
| **REJ-002** | `2026-12-25` | **REJECTED** | Root tab per domain (Money, English, Psychology, etc.) | Creates hub soup; domains live inside shared `Learn`/`Vault`/`Plan`/`You` systems. |
| **REJ-003** | `2026-12-25` | **REJECTED** | XP/coins/streaks as proof of competence or punitive debt mechanics | Violates core product principle and cognitive accessibility rules. |
| **REJ-004** | `2026-12-25` | **REJECTED** | Full dual-platform parity (React + Native) | Doubles engineering/QA burden and keeps plaintext `localStorage` risk alive. |

## Open Decisions Requiring Owner Input (Before Destructive Steps)

| ID | Topic | Blocking What | Default / Safe Posture Until Answered |
|---|---|---|---|
| **OPEN-001** | Browser `localStorage` data from the old preview (`v28`, `v27`, `*_corrupt_backup_*`) on the user's own browser/device | Any real user data recovery from the retired preview | Preview source/CI removed under DEC-010; owner should export keys from the original browser profile if real data exists (never recreate the preview) |
| **OPEN-002** | `docs/site/` + `.github/workflows/pages.yml` disposition | — | **CLOSED 2026-12-26**: removed as obsolete prototype showcase under DEC-010; QA Lab reports publish as downloadable Actions artifacts |
| **OPEN-003** | Golden real-device Room v5 `.scb` backup fixture (`P3-GATE-04`) | Room `v5 → v6` schema migration | Keep Room v5 untouched |
| **OPEN-004** | `RECORD_AUDIO` manifest permission timing (`P3-VOICE-01`) | Native voice recording practice | Keep TTS-only / silent drills until owner approves |
| **OPEN-005** | `.cxext` / legacy plugin IDE & visual builder retirement + user plugin export format | Deleting `plugins/` | Keep read-safe & export plan ready before any removal |
| **OPEN-006** | `F-06` (`SanctuaryRepository.kt` fail-closed corrupt vault UX), `F-07` (`AndroidKeystoreJournalCipher.kt`), `F-09` (Gemini model IDs) | Modifying protected storage/crypto/model defaults | Do not alter crypto/Room v5 without explicit approval |
| **OPEN-007** | Canonical release keystore continuity (`TD-02` / `P3-GATE-03`) | Signed sideload release APKs | Never commit secrets; fail-closed release task stays intact |
