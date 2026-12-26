# Cairn — Recovery Acceptance (Clean-Clone Test)

> Objective: a fresh clone of `origin/main` must contain the complete context-recovery system and pass the local static QA suite. This is a **local static** acceptance test; native Gradle/Robolectric/lint/emulator acceptance requires CI (see `BUGS_AND_QA.md`).

---

## 1. Prerequisites

- Network access to clone `https://github.com/mobinis/Self-care-and-life-changing-v3.git`.
- `git`, `bash`, Python 3 (for `scripts/quality/run-qa.sh`), Node/Bun for web checks (until preview removal).

## 2. Clean Clone

```bash
git clone https://github.com/mobinis/Self-care-and-life-changing-v3.git /tmp/cairn-acceptance
cd /tmp/cairn-acceptance
git status --porcelain   # must be empty
```

## 3. Context-Recovery Suite Present

Required files must exist and be tracked:

- `docs/context/START_HERE.md`
- `docs/context/CURRENT_STATE.md`
- `docs/context/project-state.json`
- `docs/context/MASTER_REQUIREMENTS.md`
- `docs/context/DECISIONS.md`
- `docs/context/ARCHITECTURE.md`
- `docs/context/DATA_AND_MIGRATIONS.md`
- `docs/context/BUGS_AND_QA.md`
- `docs/context/ARTIFACT_INDEX.md`
- `docs/context/RECOVERY_GUIDE.md`
- `docs/context/RECOVERY_ACCEPTANCE.md`
- `docs/context/SESSION_LOG.md`
- `CAIRN_BLUEPRINT/` containing: `00_READ_ME_FIRST.md`, `01_MASTER_PRODUCT_BLUEPRINT.md`, `02_REPOSITORY_TEARDOWN_REBUILD.md`, `03_DATA_MODEL_AND_INTEGRATION.md`, `04_VISUAL_REFERENCE_PROMPTS.md`, `05_OPENCODE_EXECUTION_PROMPTS.md`, `06_ACCEPTANCE_GATES_AND_QA.md`, `07_VISUAL_ARCHITECTURE_DIAGRAMS.md`, `08_SCREEN_INVENTORY_AND_CONTRACTS.md`, `MANIFEST.txt`, `README.md`.
- `CAIRN_SOURCE_PROMPT/` containing the foundational prompt archive file.

## 4. Local Static QA Gate

```bash
bash scripts/quality/run-qa.sh
```

Required: exit 0, `OVERALL: OK`, and no `SKIPPED > 0` unless an environment blocker is explicitly recorded (see `docs/quality/TEST_GAPS.md`).

## 5. Protected Invariants Intact

```bash
test -f native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json
grep -q 'io.github.mobinis.cairn' native/app/build.gradle.kts
grep -q 'sdk=34' native/app/src/test/resources/robolectric.properties 2>/dev/null || true
git ls-files | grep -c 'package-lock.json'   # must be 0
git ls-files | grep -c 'node_modules'        # must be 0
```

Explicitly verify (manual): Room schema version `5` unchanged, Keystore/PIN/biometric code untouched, Direct Boot alarm scheduling/manifest untouched, app identity unchanged.

## 6. Honest Status

This clean-clone acceptance test is a **local static** test. Native Gradle compile/lint/unit/emulator verification is delegated to GitHub Actions CI (`native.yml`, `cairn-qa-emulator.yml`) and is reported honestly as `PASS`/`FAIL`/`NOT RUN` only with real CI evidence.
