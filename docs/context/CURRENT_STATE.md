# Cairn — Current Project State (Maintained Snapshot)

> **This file is the live snapshot. Chronological history belongs in `docs/context/SESSION_LOG.md` (append-only).**

- **Last Updated:** `2026-12-26`
- **Branch:** `main`
- **Latest Pushed Commit:** `fd11150` (Global Capture Inbox + stale 5-tab test fixes + visual-QA geometry mismatch guard + Today inline capture default)
- **Current Working Tree:** clean after `fd11150` push; CI re-run pending for latest pushed commits.
- **Current Phase:** **Blueprint Prompt 2 complete (CI verified compile/static); Prompt 5 shared foundations in progress (durable Global Capture Inbox implemented + honest first-run seed); Prompt 3/4/6–10 partially complete or pending.**
- **Sync Status:** Local changes unpushed; CI verification pending push.
- **Local Toolchain Reality:** Python `3.12.3`, Node `v24.23.0` present. **JDK 17, Android SDK 36, `adb`, `android` CLI, `/dev/kvm` ABSENT locally.** Native Gradle/Robolectric/Lint/emulator verification runs only on GitHub Actions CI.

## 1. Completed

1. **Context-Recovery System:** full `docs/context/` package, top-level `CAIRN_BLUEPRINT/` (verbatim Blueprint) and `CAIRN_SOURCE_PROMPT/` (recovered source prompt), `docs/audit/PHASE_0_AUDIT_REPORT.md`.
2. **Robolectric SDK 35 fix (`194c131`, `DEC-007`):** CI verified PASS on prior baseline.
3. **5-Tab Shell + Vault Route (DEC-005, `a929185`):** `Today · Plan · Learn · Vault · You`; 15 canonical routes; Vault hub with Overview/Inbox/Journal/Notes/Playbooks/Records/Mind Map/Resources sections; obsolete `vault` aliasing removed; contracts/QA scripts updated to 15 routes.
4. **Native Playbooks Migration:** 8 playbook categories + 16 guides with metadata/steps/scripts/recall; `VaultSection.PLAYBOOKS` UI using `englishPracticeStudio.completedPlaybookIds`; `LifeSkillsPlaybookParityTest` CI PASS on `65a208b`.
5. **Blueprint Prompt 2 Preview Removal (`a012368`, `65a208b`):** deleted `src/`, root JS manifests/lockfiles/Vite configs, `run-web-tests.mjs`, Bun setup action, `docs/site/`, `pages.yml`, `walkthrough.md`, local `dist/`/`node_modules/`; removed web CI/QA assumptions; rewrote README/AGENTS/context docs; `OPEN-002` closed; `OPEN-001` remains owner-side browser data recovery note.
6. **Phase 5 Global Capture Inbox (`DEC-011`, pending push):** `AppState.captureInbox` + pure `CaptureInboxEngine`, fast `Capture` default in `UniversalQuickAddDialog` with optional labels, Vault `Inbox` triage (canonical conversions to task/goal/note, archive/trash/restore/permanent delete with lineage), Global Search capture indexing with `OPEN_VAULT_INBOX` routing, `CaptureInboxEngineTest` (7 tests) + Robolectric VM persistence/conversion test.

## 2. Latest CI Truth

| Run | Status | Notes |
|---|---|---|
| `194c131` — `Repository Checks`, `Native Android APK`, `Cairn Visual QA Lab & Emulator CI` | **PASS** | Verified Robolectric SDK 34+35 fix baseline |
| `a929185` — `Repository Checks` PASS; APK/QA Lab FAIL | **FAIL** | `VaultSectionViews.kt` `style.text1` (fixed in `65a208b`, CI compile now PASS) |
| `65a208b` — `Repository Checks` | **PASS** | Static QA + skills |
| `65a208b` — `Native Android APK` | **FAIL** | JVM 1,264/1,265 PASS; 1 stale `Back to Home` assertion after Learn→Vault → fixed locally to `Back to Learn` + click-through (`EL-060`, `N-VAULT-BACKLABEL-01`) |
| `65a208b` — `Cairn Visual QA Lab & Emulator CI` | **FAIL** | API 31 instrumentation 92/93 PASS; 1 stale Growth `Courses & Library Studio` expectation after 5-tab Vault routing → fixed locally to Vault → Resources (`EL-060`, `N-VAULT-RESOURCES-TEST-01`) |
| `e8e8be9` — `Native Android APK` / JVM / Lint / Instrumentation API 31 | **PASS** | 5-tab stale-contract fixes verified; build/lint/unit/instrumentation green |
| `e8e8be9` — Visual QA Lab & Chaos Exploration (API 31) | **FAIL** | False HIGH `horizontal_overflow` from dump/screenshot geometry mismatch on `profile_phone_narrow_360` (fixed locally via origin-root window geometry, `EL-062`/`EL-065`) |
| `fd11150` — all workflows | **NOT RUN YET** | Visual-QA geometry guard + Today inline capture default pushed; CI pending |

## 3. Open Blockers & Owner-Gated Actions

1. **`OPEN-001` browser `localStorage` export (owner-side):** preview source deleted per owner Prompt 2 instruction, but any real user data (`cairn_unified_state_v28`, `v27`, `*_corrupt_backup_*`) can only be exported from the owner's original browser profile. Never recreate preview to recover it.
2. **`OPEN-003`** golden Room v5 `.scb` backup fixture before any schema cutover.
3. **`OPEN-004`** `RECORD_AUDIO` manifest permission timing.
4. **`OPEN-005`** `.cxext`/plugin IDE retirement + export format.
5. **`OPEN-006`** `F-06` fail-closed corrupt vault UX, `F-07` Keystore cipher, `F-09` Gemini model IDs.
6. **`OPEN-007`** canonical release keystore continuity.
7. **Native runtime verification BLOCKED locally** (no JDK 17 / Android SDK 36 / adb / KVM).
8. **Remaining known defects:** API 34 font 1.6 matrix timeouts (`insightsAllSixTabs...`, `inAppCaptureFromQuickActions...` + cascading `Already interrogating!`); demo-style seed values in `SeedDataFactory.createInitialState()` (Phase 5 honest empty states); duplicate AI/plugin/developer panels (Phase 9).

## 4. Exact Next Authorized Action

1. Commit and push Phase 5 Capture Inbox + `EL-060` stale-test fixes; poll GitHub Actions and fix any genuine failures.
2. Continue Blueprint Prompt 5: Today/Plan projection integration of captures, honest empty-state/seed cleanup, assessments/Life Map, interruption recovery.
3. Then Prompt 3 ownership verification, Prompt 4 density/adaptive completion, Prompt 6–10.
