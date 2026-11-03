# BloomQuest — Project Status & Durable Repository Memory

**Project Name:** BloomQuest (formerly Self-Care Hero)  
**Current Version:** v1.8.0  
**Data Schema Version:** v20 (`STORAGE_VERSION = 20`)  
**Active Milestone:** Milestone 5 — Looks & Life Maxing — Personal Transformation Studio  
**Current Active Task:** `BQ-013` — Connect Today, Growth Lab and Reflect  
**Task Status:** `VERIFIED`  
**Milestones Completed:** Milestone 1, Milestone 2, Milestone 3, Milestone 4 (`BQ-001` through `BQ-013` VERIFIED)  
**Next Single Task:** `BQ-014` — Looks & Life Maxing page structure  
**Date of Record:** 2026-11-03  
**Target Formats:** Offline-First Web Application (PWA) / Android APK (via Capacitor 6 & GitHub Actions)  
**Package Name / App ID:** `com.selfcarehero.app` (Android native: `com.selfcare.hero.core`)  
**Design Authority:** Modern Glass OS (Translucent glass layers, deep slate canvas, cyan/amber/emerald accents)  

---

## 1. Executive Summary

BloomQuest is an interconnected, offline-first personal life operating system unifying habits, deep work time-blocking, calisthenics progression, emotional resilience, spaced repetition, and reflective journaling into a single state-driven architecture.

Following the **Canonical Product, Design & Engineering Specification**, development strictly follows the **one-task-at-a-time execution protocol**. No task proceeds until its predecessor has met all acceptance criteria, passed automated test baselines, verified clean builds, and updated repository memory.

---

## 2. Milestone & Task Progression

### Milestone 1: Audit, Register & Baseline (COMPLETE)
- [x] **BQ-001: Existing Project Audit and Verified Baseline** — `VERIFIED`  
- [x] **BQ-002: Feature Register and Regression-Test Baseline** — `VERIFIED`  
- [x] **BQ-003: GitHub Documentation & Session Handoff Structure** — `VERIFIED`  

### Milestone 2: Research, Relationship Architecture & Migration (COMPLETE)
- [x] **BQ-004: Research and final connected product architecture** — `VERIFIED`  
- [x] **BQ-005: Shared goals/skills/tasks/time-block relationship design** — `VERIFIED`  
- [x] **BQ-006: Safe data migration design and test strategy** — `VERIFIED`  

### Milestone 3: Core UX — Energy-Aware Time Blocking Engine (COMPLETE)
- [x] **BQ-007: Shared task and goal data model implementation** — `VERIFIED` (`TASKS/BQ-007.md`, `tests/bq-007-task-goal-model.test.ts`)
- [x] **BQ-008: Universal Quick Add and record linking** — `VERIFIED` (`TASKS/BQ-008.md`, `tests/bq-008-quick-add.test.ts`)
- [x] **BQ-009: Time Blocking Day view** — `VERIFIED` (`TASKS/BQ-009.md`, `tests/bq-009-day-view.test.ts`)
- [x] **BQ-010: Week, agenda and backlog views** — `VERIFIED` (`TASKS/BQ-010.md`, `tests/bq-010-week-agenda.test.ts`)
- [x] **BQ-011: Time boxing and focus sessions** — `VERIFIED` (`TASKS/BQ-011.md`, `tests/bq-011-focus-session.test.ts`)

### Milestone 4: Record Interconnection & Navigation Harmony (COMPLETE)
- [x] **BQ-012: Connect skills, habits, learning and roadmap items** — `VERIFIED` (`TASKS/BQ-012.md`, `tests/bq-012-record-interconnection.test.ts`)
- [x] **BQ-013: Connect Today, Growth Lab and Reflect** — `VERIFIED` (`TASKS/BQ-013.md`, `tests/bq-013-unified-cross-screen.test.ts`)

### All Remaining Tasks to Completion (BQ-014 through BQ-023):
- [ ] **BQ-014: Looks & Life Maxing page structure** — Dedicated Growth Lab destination with Modern Glass OS visual hierarchy and domain navigation (`NOT STARTED`)
- [ ] **BQ-015: Fourteen domains and domain details** — 14 customisable domains (Grooming, Fitness, Posture, Nutrition, Sleep, etc.) with baselines & goals (`NOT STARTED`)
- [ ] **BQ-016: Transformation goals, actions and cycles** — 7, 30, 60, 90-day transformation planning intervals with flexible reviews (no punishment) (`NOT STARTED`)
- [ ] **BQ-017: Connect time blocks to transformation actions** — Direct 1-tap scheduling of transformation domain actions into Day/Week time-blocks (`NOT STARTED`)
- [ ] **BQ-018: Extend analytics while preserving heatmaps** — Audit formulas, preserve 28-day matrix and muscle heatmaps, add verified aggregation queries (`NOT STARTED`)
- [ ] **BQ-019: Add appropriate pie/donut, bar, line and other charts** — Clean SVG charts for category distributions, planned vs actual time, and habit-mood uplift (`NOT STARTED`)
- [ ] **BQ-020: Connect weekly and monthly reviews** — Guided reflection wizard compiling time spent, completed goals, and domain progression (`NOT STARTED`)
- [ ] **BQ-021: Verify backup, restore, export, privacy and offline operation** — Full JSON export/import with schema validation, encrypted PIN lock, zero-cloud verification (`NOT STARTED`)
- [ ] **BQ-022: Full regression, accessibility and performance checks** — Execution of all 15 manual QA procedures, 60fps canvas check, Lighthouse accessibility audit (`NOT STARTED`)
- [ ] **BQ-023: Final polish, release documentation and handoff** — Final release notes, APK build verification, clean working tree, durable documentation package (`NOT STARTED`)

---

## 3. Verified System State & Health Metrics

| Metric | Measured Value | Standard / Requirement | Status |
|---|---|---|---|
| **Automated Unit Tests** | 57 passing / 0 failing (13 suites) | `npm test` (`npx tsx --test tests/*.test.ts`) | 🟢 PASS |
| **Test Execution Latency** | ~600 ms total | < 5.0 seconds | 🟢 OPTIMAL |
| **TypeScript Compilation** | 0 errors / 0 warnings | `tsc --noEmit` | 🟢 PASS |
| **Vite Production Build** | Clean build to `dist/` | `npm run build` | 🟢 PASS |
| **Storage Schema** | Version 20 (`STORAGE_VERSION = 20`) | Backward-compatible migrations v1–v20 | 🟢 VERIFIED |
| **Persistence Dual-Tier** | IndexedDB + LocalStorage fallback | 100% offline, zero remote telemetry | 🟢 SECURE |
| **Offline Audio Engine** | Procedural Web Audio API | Zero external audio asset dependencies | 🟢 VERIFIED |

---

## 4. Architectural Boundaries & Known Blockers

### A. Environment & Sandbox Boundaries
1. **Git Repository Metadata**: The working sandbox directory does not contain a local `.git` metadata directory. Code changes are preserved locally in the workspace container and must be committed to the upstream repository (`mobinis/Self-care-and-life-changing-v3`) via manual push, Git export, or ZIP download.
2. **Android Native Builds**: Native Android APK compilation occurs via GitHub Actions (`.github/workflows/build-apk.yml`) when pushed to GitHub. The local sandbox validates web assets (`npm run build`), which are wrapped by Capacitor into the Android web assets directory.

### B. Technical Debt & Scheduled Architectural Refactorings
1. **Time Blocking Storage Isolation (Targeted for BQ-005 & BQ-006)**:
   - Currently, `TimeBlockingView.tsx` persists to a standalone LocalStorage key (`sch_timeblocking_v1`), while the rest of the application persists to `SelfCareHeroHardwareDB` / `selfcare_hero_${variantId}_hardware_state` (AppState schema v19).
   - *Resolution Plan:* In BQ-005 and BQ-006, Time Blocks will be formally incorporated into the shared `AppState` entity model with relational links to tasks, habits, and goals.

---

## 5. Repository Documentation Index

- `README.md`: High-level product overview and feature showcase.
- `PROJECT_STATUS.md`: Active operational memory, milestone status, and health metrics (this file).
- `ROADMAP.md`: Canonical 23-task implementation roadmap across 8 milestones.
- `FEATURE_REGISTER.md`: Complete register of all screens, tabs, engines, and modals.
- `REGRESSION_TEST_BASELINE.md`: Automated and manual regression test protocols.
- `ARCHITECTURE.md`: Detailed system architecture, data models, and persistence.
- `DESIGN_SYSTEM.md`: Modern Glass OS design tokens, visual hierarchy, and component standards.
- `TESTING.md`: Comprehensive testing guidelines and commands.
- `CONTRIBUTING.md`: One-task-at-a-time protocol, status vocabulary, and workflow rules.
- `RELEASE_CHECKLIST.md`: Pre-deployment and APK packaging checklist.
- `DECISIONS/`: Architectural Decision Records (ADRs).
- `TASKS/`: Per-task tracking and acceptance records.
- `docs/SESSION_HANDOFF_TEMPLATE.md`: Canonical template for multi-session handoffs.
- `HANDOFF.md`: Active multi-session handoff record.
