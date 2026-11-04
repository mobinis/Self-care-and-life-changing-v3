# BloomQuest — Canonical Product & Engineering Roadmap

**Document Authority:** BloomQuest Canonical Product, Design & Engineering Specification  
**Execution Standard:** One Task At A Time. Verification must be proven and documented before the next task begins.  
**Allowed Task Statuses:** `NOT STARTED`, `IN PROGRESS`, `BLOCKED`, `IMPLEMENTED — NOT VERIFIED`, `VERIFIED`, `REGRESSION FOUND`, `DEFERRED — APPROVED`  

---

## Roadmap Overview & Milestone Structure

The BloomQuest roadmap transforms the application into an interconnected, offline-first personal life operating system. The 23 canonical tasks are organized into 8 sequential milestones.

```
Milestone 1: Audit, Register & Baseline ──► [BQ-001 -> BQ-002 -> BQ-003] (Current)
Milestone 2: Architecture & Data Migration ──► [BQ-004 -> BQ-005 -> BQ-006]
Milestone 3: Core UX — Time Blocking Engine ──► [BQ-007 -> BQ-008 -> BQ-009 -> BQ-010 -> BQ-011]
Milestone 4: Record Interconnection ────────► [BQ-012 -> BQ-013]
Milestone 5: Looks & Life Maxing Studio ────► [BQ-014 -> BQ-015 -> BQ-016 -> BQ-017]
Milestone 6: Advanced Analytics & Reviews ──► [BQ-018 -> BQ-019 -> BQ-020]
Milestone 7: Safeguards, Backup & Offline ──► [BQ-021]
Milestone 8: Verification & Release ────────► [BQ-022 -> BQ-023]
```

---

## Detailed Task Register

### Milestone 1: Audit, Register & Baseline
*Goal: Establish rock-solid baseline, feature catalog, test automation, and repository memory before any code refactoring.*

| Task ID | Task Scope | Status | Deliverables | Target Milestone |
|---|---|---|---|---|
| **BQ-001** | Audit existing project, features, architecture, data, risks and verified baseline | `VERIFIED` | `BQ-001_AUDIT_REPORT.md`, entry point mapping, security review | Milestone 1 |
| **BQ-002** | Feature register and regression-test baseline | `VERIFIED` | `FEATURE_REGISTER.md`, `tests/regression-baseline.test.ts` (22 tests), `REGRESSION_TEST_BASELINE.md` | Milestone 1 |
| **BQ-003** | GitHub documentation and session handoff structure | `VERIFIED` | `PROJECT_STATUS.md`, `ROADMAP.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, `TESTING.md`, `CONTRIBUTING.md`, `RELEASE_CHECKLIST.md`, `DECISIONS/`, `TASKS/`, `docs/SESSION_HANDOFF_TEMPLATE.md` | Milestone 1 |

---

### Milestone 2: Research, Relationship Architecture & Migration
*Goal: Formalize the unified relational schema and design safe, non-destructive migration strategies.*

| Task ID | Task Scope | Status | Deliverables / Dependencies | Target Milestone |
|---|---|---|---|---|
| **BQ-004** | Research and final connected product architecture | `VERIFIED` | Evidence-based research citations (Appendix A), unified ER model, lifecycle rules, cross-screen topology | Milestone 2 |
| **BQ-005** | Shared goals/skills/tasks/time-block relationship design | `VERIFIED` | Formal TypeScript relational interfaces, domain seed factory, entity detachment, bidirectional adapters | Milestone 2 |
| **BQ-006** | Safe data migration design and test strategy | `VERIFIED` | Schema v20 migration pipeline (`migrateToV20`), `tests/migration-v20.test.ts` (6 automated migration tests), non-destructive legacy preservation | Milestone 2 |

---

### Milestone 3: Core UX — Energy-Aware Time Blocking Engine
*Goal: Elevate Time Blocking into a first-class operating feature integrated with the shared task repository.*

| Task ID | Task Scope | Status | Deliverables / Dependencies | Target Milestone |
|---|---|---|---|---|
| **BQ-007** | Shared task and goal data model implementation | `VERIFIED` | Unified task/goal data structure eliminating duplicate task representations | Milestone 3 |
| **BQ-008** | Universal Quick Add and record linking | `VERIFIED` | Global lightweight Quick Add modal with multi-target linking (Task, Goal, Skill, Block, Habit) | Milestone 3 |
| **BQ-009** | Time Blocking Day view | `VERIFIED` | Interactive Day timeline view, duration resizing, gap/break indicators, schedule/backlog drawer | Milestone 3 |
| **BQ-010** | Week, agenda and backlog views | `VERIFIED` | Multi-day workload distribution view, chronological agenda list, unscheduled backlog drag/assign | Milestone 3 |
| **BQ-011** | Time boxing and focus sessions | `VERIFIED` | Active focus countdown timer, notes/checklist drawer, completion outcomes (done/partly/interrupted) | Milestone 3 |

---

### Milestone 4: Record Interconnection & Navigation Harmony
*Goal: Connect all existing silos into a unified data flow across Today, Growth, and Reflect.*

| Task ID | Task Scope | Status | Deliverables / Dependencies | Target Milestone |
|---|---|---|---|---|
| **BQ-012** | Connect skills, habits, learning and roadmap items | `VERIFIED` | Contextual "Add to Schedule" across Skill Trees, Habit Anchors, Active Recall, Book Guides | Milestone 4 |
| **BQ-013** | Connect Today, Growth Lab and Reflect | `VERIFIED` | Unified progress event emission; completing an action in any screen updates all linked views | Milestone 4 |

---

### Milestone 5: Looks & Life Maxing — Personal Transformation Studio (COMPLETE)
*Goal: Build the 14-domain transformation engine with non-coercive, evidence-based habit and planning cycles.*

| Task ID | Task Scope | Status | Deliverables / Dependencies | Target Milestone |
|---|---|---|---|---|
| **BQ-014** | Looks & Life Maxing page structure | `VERIFIED` | Dedicated Growth Lab destination with Modern Glass OS visual hierarchy and domain navigation | Milestone 5 |
| **BQ-015** | Fourteen domains and domain details | `VERIFIED` | 14 customisable domains (Grooming, Fitness, Posture, Nutrition, Sleep, etc.) with baselines & goals | Milestone 5 |
| **BQ-016** | Transformation goals, actions and cycles | `VERIFIED` | 7, 30, 60, 90-day transformation planning intervals with flexible reviews (no punishment) | Milestone 5 |
| **BQ-017** | Connect time blocks to transformation actions | `VERIFIED` | Direct 1-tap scheduling of transformation domain actions into Day/Week time-blocks | Milestone 5 |

---

### Milestone 6: Advanced Analytics, Progression & Reviews
*Goal: Extend analytics with appropriate chart types while strictly preserving heatmaps and historical data.*

| Task ID | Task Scope | Status | Deliverables / Dependencies | Target Milestone |
|---|---|---|---|---|
| **BQ-018** | Extend analytics while preserving heatmaps | `VERIFIED` | Audit formulas, preserve 28-day matrix and muscle heatmaps, add verified aggregation queries | Milestone 6 |
| **BQ-019** | Add appropriate pie/donut, bar, line and other charts | `VERIFIED` | Clean SVG charts for category distributions, planned vs actual time, and habit-mood uplift | Milestone 6 |
| **BQ-020** | Connect weekly and monthly reviews | `VERIFIED` | Guided reflection wizard compiling time spent, completed goals, and domain progression | Milestone 6 |

---

### Milestone 7: Safeguards, Backup, Privacy & Offline Operation
*Goal: Verify 100% offline functionality, data integrity safeguards, and privacy controls.*

| Task ID | Task Scope | Status | Deliverables / Dependencies | Target Milestone |
|---|---|---|---|---|
| **BQ-021** | Verify backup, restore, export, privacy and offline operation | `VERIFIED` | Full JSON export/import with schema validation, encrypted PIN lock, zero-cloud verification | Milestone 7 |

---

### Milestone 8: Full Verification, Polish & Release (COMPLETE)
*Goal: Comprehensive end-to-end regression validation, performance profiling, and production release documentation.*

| Task ID | Task Scope | Status | Deliverables / Dependencies | Target Milestone |
|---|---|---|---|---|
| **BQ-022** | Full regression, accessibility and performance checks | `VERIFIED` | `tests/bq-022-full-regression-perf.test.ts` (17 tests), REG-01 to REG-15 invariants validated, latency profiling | Milestone 8 |
| **BQ-023** | Final polish, release documentation and handoff | `VERIFIED` | Version v1.9.0 synchronized in `package.json`, durable documentation package, all 23 roadmap tasks complete | Milestone 8 |

---

## Acceptance Criteria for Roadmap Completion

A task can only move to `VERIFIED` when:
1. Scope is strictly confined to the authorized Task ID.
2. Automated test suite passes (`npm test`).
3. TypeScript compiles with 0 errors (`tsc --noEmit`).
4. Production build succeeds (`npm run build`).
5. Relevant manual regression checks pass.
6. Documentation files (`PROJECT_STATUS.md`, `HANDOFF.md`, etc.) are updated with exact commands and outcomes.
