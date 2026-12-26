# Cairn — Recovery Guide

> Rules for recovering Cairn from a clean clone, for restoring context after interruption, and for handling secrets. Always treat this file as operational policy, not as a description of current code.

---

## 1. Clean-Clone Setup

Prerequisites (static phase): `git`, Python 3, and Node.js 22 (only for the two QA tooling `.js` self-tests). Android runtime verification additionally needs JDK 17 + Android SDK 36 + (for emulator) KVM; those are provided by GitHub Actions CI, not by this container.

```bash
git clone https://github.com/mobinis/Self-care-and-life-changing-v3.git
cd Self-care-and-life-changing-v3
bash scripts/quality/run-qa.sh --tier 1   # native static/syntax/inventory + QA self-tests
```

This is a native-only repository: do not reintroduce `src/`, root `package.json`/`bun.lock`, or a web preview/companion.

## 2. Mandatory Read Order (every new session)

Follow `docs/context/START_HERE.md` §3 exactly. The minimum set:

1. `docs/context/START_HERE.md`
2. `docs/context/CURRENT_STATE.md` + `docs/context/project-state.json`
3. `docs/context/DECISIONS.md`
4. `docs/context/MASTER_REQUIREMENTS.md`
5. `docs/context/ARCHITECTURE.md`
6. `docs/context/DATA_AND_MIGRATIONS.md`
7. `docs/context/BUGS_AND_QA.md`
8. `docs/context/ARTIFACT_INDEX.md`
9. `docs/context/RECOVERY_GUIDE.md`
10. `AGENTS.md`, `docs/engineering/ENGINEERING_LESSONS.md`, `docs/quality/BUG_REGISTER.md`, `docs/quality/TEST_GAPS.md`

## 3. Backup & Restore Rules

- **App data backup:** `.scb` encrypted backup via the native backup engine (Room vault + companion stores), with manifest and checksums. Restore is a supported workflow; never weaken checksum/manifest validation to make restore easier.
- **Room schema:** v5 (`native/app/schemas/.../5.json`) is a protected invariant until an owner-approved migration exists.
- **Keystore/PIN/biometrics:** `AndroidKeystoreJournalCipher` and PIN verification are fail-closed; do not alter cipher parameters or PIN policy to work around restore issues.
- **Retired web preview data:** the preview source was deleted in Phase 2. Any real browser `localStorage` data (`cairn_unified_state_v28`, `v27`, `*_corrupt_backup_*`) remains an owner-side recovery action from the original browser profile (`OPEN-001`); never recreate the preview.

## 4. Checkpoint Triggers

Update `docs/context/CURRENT_STATE.md`, `project-state.json`, and `SESSION_LOG.md` (append-only) after:

- each execution-prompt phase completion (PROMPT 0..10),
- each decision recorded in `DECISIONS.md`,
- each destructive operation (file deletion, `git rm`, preview teardown),
- every ~30 minutes of active work,
- session end or interruption.

Local-only checkpoints are marked `PENDING_OWNER_SYNC` until pushed and confirmed on `origin/main`.

## 5. Secret Handling

- Never commit API keys, tokens, passwords, signing keystores, or private journal content.
- `native/debug-only.keystore` is the only keystore allowed in Git (deterministic debug keystore).
- The canonical release keystore is owner-held outside Git; release signing is fail-closed (`TD-02` / `OPEN-007`).
