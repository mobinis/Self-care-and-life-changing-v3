# BloomQuest — Developer & AI Engineering Protocol (CONTRIBUTING)

> **HISTORICAL — not current source of truth (reconciled 2026-11-29):**  
> This early BloomQuest protocol references archived files (`PROJECT_STATUS.md`, `ROADMAP.md`, `HANDOFF.md` -> `docs/archive/root-docs/`). Current multi-session rules and source-of-truth documents live in [`AI_PROJECT_CONTRACT.md`](AI_PROJECT_CONTRACT.md), [`docs/README.md`](docs/README.md), and `docs/CURRENT_*.md`.

**Document Authority:** Section 0, 10 & 11 of BloomQuest Canonical Product Specification  
**Core Rule:** One task at a time, verified and documented before the next task begins.  

---

## 1. Non-Negotiable Rules for Any AI or Developer

1. **Read Before Modifying**: Read `PROJECT_STATUS.md`, `ROADMAP.md`, `HANDOFF.md`, and the active task record before proposing or changing code.
2. **One Task at a Time**: Work on **one task ID only** per session. Do not implement ahead of schedule or bundle multiple roadmap items.
3. **No Silent Changes**: Do not delete, rename, rewrite, or redesign existing features or data structures to satisfy aesthetic preferences.
4. **Offline First**: The app must remain 100% offline-functional. Never add external network CDN links, web fonts, or required cloud APIs.
5. **Private by Default**: Never send personal reflections, body notes, or habits to third-party endpoints.
6. **Verification Required**: Never mark a task `VERIFIED` without executing `npm test`, `npm run lint`, and `npm run build`, and recording exact commands and outcomes.

---

## 2. Canonical Task Status Vocabulary

Only use these standardized statuses:
- `NOT STARTED`: Task has not begun.
- `IN PROGRESS`: Task is currently authorized and active.
- `BLOCKED`: Task cannot proceed due to an environmental or technical impediment (must record blocker details).
- `IMPLEMENTED — NOT VERIFIED`: Code changes have been made, but test or build verification is pending.
- `VERIFIED`: All acceptance criteria met, tests pass, build succeeds, and handoff is written.
- `REGRESSION FOUND`: A previous working capability was impaired and requires remediation.
- `DEFERRED — APPROVED`: Task was formally deferred by project owner decision.

---

## 3. Step-by-Step Task Lifecycle Protocol

For every authorized task:

```text
Step 1: Inspect ────► Read task specification, dependencies, and affected source files.
                         │
Step 2: Scope ──────► State exact scope, exclusions, acceptance criteria, and risks.
                         │
Step 3: Implement ──► Make the SMALLEST safe change for this single task only.
                         │
Step 4: Test ───────► Run `npm test`, `npm run lint`, and `npm run build`.
                         │
Step 5: Diff Review ─► Verify that adjacent features, data models, and styles were not broken.
                         │
Step 6: Document ───► Update `PROJECT_STATUS.md`, `ROADMAP.md`, and write `TASKS/<TASK_ID>.md`.
                         │
Step 7: Handoff ────► Fill out the canonical session handoff and nominate the NEXT single task.
                         │
Step 8: STOP ───────► Halt execution and wait for user authorization before next task.
```

---

## 4. Code & Architecture Standards

- **TypeScript**: Strict typing, no implicit `any`, descriptive interface names.
- **Tailwind CSS v4**: Utility-first with Modern Glass OS tokens (`backdrop-blur`, glass cards, slate canvas).
- **State Changes**: Immutable updates via `AppContext.tsx`. Always provide backward-compatible fallbacks for newly added state properties (`state.newProp ?? defaultValue`).
- **Web Audio**: Procedural sound generation only. Do not add raw audio file assets.
- **Commit Messages**: Clean, imperative summaries prefixed with task ID (e.g. `feat(BQ-003): establish durable repository memory and session handoff`).
