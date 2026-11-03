# BloomQuest — Canonical Session Handoff Template

> **Authority:** Section 10 of BloomQuest Canonical Product, Design & Engineering Specification.  
> Every session handoff across AI instances, accounts, and developers MUST strictly follow this exact schema.

---

```text
SESSION: [Session Number or Identifier, e.g. Session 3]
DATE: [YYYY-MM-DD, e.g. 2026-11-03]
BRANCH: [Active Git Branch, e.g. main]
LAST VERIFIED COMMIT: [Commit Hash / Sandbox Snapshot ID]
WORKTREE STATUS: [Clean / Staged changes / Files modified]

CURRENT MILESTONE: [Milestone Number & Name, e.g. Milestone 1: Audit, Register & Baseline]
CURRENT TASK ID: [Current Task, e.g. BQ-003]
TASK STATUS: [VERIFIED | IN PROGRESS | BLOCKED | IMPLEMENTED — NOT VERIFIED | REGRESSION FOUND]

COMPLETED:
- [Item 1 completed during this session]
- [Item 2 completed during this session]

FILES CHANGED:
- [List of exact file paths modified or created]

TEST COMMANDS:
- [Exact test commands executed, e.g. npm test, npm run lint, npm run build]

TEST RESULTS:
- [Exact output metrics, e.g. 22/22 tests passing in 209ms, 0 tsc errors, clean build]

FEATURES REGRESSION-CHECKED:
- [List of features / manual procedures verified against REGRESSION_TEST_BASELINE.md]

KNOWN BUGS:
- [List of known issues, or "None identified"]

BLOCKERS:
- [List of external blockers, or "None"]

DOCUMENTATION UPDATED:
- [List of documentation files updated, e.g. PROJECT_STATUS.md, ROADMAP.md, HANDOFF.md]

NEXT SINGLE TASK: [Exact next single Task ID and Title, e.g. BQ-004: Research and final connected product architecture]
ACCEPTANCE CRITERIA:
- [Criterion 1 for next task]
- [Criterion 2 for next task]

FILES OR FEATURES THAT MUST NOT BE OVERWRITTEN:
- [Explicit list of protected files, user data keys, and features that must remain untouched]
```

---

## Instructions for Incoming Agents
1. Read `README.md`, `PROJECT_STATUS.md`, `ROADMAP.md`, `HANDOFF.md`, and the active task record in `TASKS/`.
2. Inspect the working tree and verify that `npm test` and `npm run lint` pass before making any edits.
3. Work strictly on the **NEXT SINGLE TASK** nominated in `HANDOFF.md`. Do not start subsequent tasks without explicit user approval.
