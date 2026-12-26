# Cairn — Current Project State (Maintained Snapshot)

> **This file is the live snapshot. Chronological history belongs in `docs/context/SESSION_LOG.md` (append-only).**

- **Last Updated:** `2026-12-26`
- **Branch:** `main`
- **Latest Local Commits:** `44f3905` (relocate Blueprint/prompt), `a929185` (5-tab Vault shell + native Playbooks), plus Phase 2 cleanup commit (pending push of compile fix `style.text1` → `style.text`).
- **Current Phase:** **Blueprint Phase 2 (preview removal) executed; Phase 4 5-tab shell implemented; CI verification of compile fix + Phase 2 commit pending.**
- **Sync Status:** Working tree contains Phase 2 cleanup + compile fix pending commit/push; verify `git status` and `origin/main` after push.
- **Local Toolchain Reality:** Python `3.12.3`, Node `v24.23.0` present. **JDK 17, Android SDK 36, `adb`, `android` CLI, `/dev/kvm` ABSENT locally.** Native Gradle/Robolectric/Lint/emulator verification runs only on GitHub Actions CI.

## 1. Completed

1. **Context-Recovery System:** full `docs/context/` package, top-level `CAIRN_BLUEPRINT/` (verbatim Blueprint) and `CAIRN_SOURCE_PROMPT/` (recovered source prompt), `docs/audit/PHASE_0_AUDIT_REPORT.md`.
2. **Robolectric SDK 35 fix (`194c131`):** CI verified PASS on prior baseline.
3. **5-Tab Shell + Vault Route (DEC-005, `a929185`):** `Today · Plan · Learn · Vault · You`; 15 canonical routes; Vault hub with Overview/Journal/Notes/Playbooks/Records/Mind Map/Resources sections; obsolete `vault` aliasing removed; contracts/QA scripts updated to 15 routes.
4. **Native Playbooks Migration:** 8 playbook categories + 16 guides with metadata/steps/scripts/recall; `VaultSection.PLAYBOOKS` UI using `englishPracticeStudio.completedPlaybookIds`; `LifeSkillsPlaybookParityTest` added.
5. **Blueprint Prompt 2 Preview Removal:** deleted `src/`, root JS manifests/lockfiles/Vite configs, `run-web-tests.mjs`, `.github/actions/setup-cairn-bun/`, `docs/site/`, `.github/workflows/pages.yml`, `walkthrough.md`, and local `dist/`/`node_modules/`; removed web CI/QA assumptions; updated `README.md`, `AGENTS.md`, `docs/rebuild/*`, `docs/context/*`. `OPEN-002` closed; `OPEN-001` remains owner-side browser data recovery note.
6. **Compile Fix:** `VaultSectionViews.kt` `style.text1` → `style.text` (3 occurrences) after CI failure on `a929185`.

## 2. Latest CI Truth

| Run | Status | Notes |
|---|---|---|
| `194c131` — `Repository Checks`, `Native Android APK`, `Cairn Visual QA Lab & Emulator CI` | **PASS** | Verified Robolectric SDK 34+35 fix baseline |
| `a929185` — `Repository Checks` | **PASS** | Static checks pass |
| `a929185` — `Native Android APK` / `Cairn QA Lab` | **FAIL** | `VaultSectionViews.kt:989,1031,1047 Unresolved reference 'text1'` — fixed locally, re-run pending push |
| Phase 2 commit — all workflows | **NOT RUN YET** | Push required |

## 3. Open Blockers & Owner-Gated Actions

1. **`OPEN-001` browser `localStorage` export (owner-side):** preview source was deleted per owner Prompt 2 instruction, but any real user data (`cairn_unified_state_v28`, `v27`, `*_corrupt_backup_*`) can only be exported from the owner's original browser profile. Never recreate preview to recover it.
2. **`OPEN-003`** golden Room v5 `.scb` backup fixture before any schema cutover.
3. **`OPEN-004`** `RECORD_AUDIO` manifest permission timing.
4. **`OPEN-005`** `.cxext`/plugin IDE retirement + export format.
5. **`OPEN-006`** `F-06` fail-closed corrupt vault UX, `F-07` Keystore cipher, `F-09` Gemini model IDs.
6. **`OPEN-007`** canonical release keystore continuity.
7. **Native runtime verification BLOCKED locally** (no JDK 17 / Android SDK 36 / adb / KVM).
8. **Remaining known defects:** API 34 font 1.6 matrix timeouts (`insightsAllSixTabs...`, `inAppCaptureFromQuickActions...` + cascading `Already interrogating!`); Phase 2 seed/empty-state cleanup and duplicate AI/plugin panels deferred to Phase 5/9.

## 4. Exact Next Authorized Action

1. Run local QA tier 1; commit and push Phase 2 cleanup + `style.text1` compile fix to `origin/main`.
2. Poll GitHub Actions and fix any remaining compile/Robolectric/instrumentation test failures (5-tab route expectations, `VaultSectionViews`, `LifeSkillsPlaybookParityTest`).
3. After green CI, continue Blueprint phases: Prompt 5 shared foundations/Global Capture/Vault capture triage + honest empty states, API 34 font 1.6 root-cause fix, Prompt 3 ownership map, Prompt 9 legacy AI/plugin cleanup, Prompt 10 final QA.
