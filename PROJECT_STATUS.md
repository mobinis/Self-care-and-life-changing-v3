# BloomQuest — Project Status & Durable Repository Memory

**Project Name:** BloomQuest (formerly Self-Care Hero)  
**Current Version:** v1.6.0  
**Data Schema Version:** v20 (`STORAGE_VERSION = 20`)  
**Active Milestone:** Milestone 3 — Data Models, Unification & Foundation Components  
**Current Active Task:** `BQ-007` — Shared task and goal data model implementation  
**Task Status:** `VERIFIED`  
**Next Single Task:** `BQ-008` — Universal Quick Add and record linking  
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
  *Delivered:* `BQ-001_AUDIT_REPORT.md` (38-section comprehensive audit covering entry points, 5 screens, 6 Growth tabs, 4 Reflect tabs, 16 modals, persistence engines, security review, and contradictions).
- [x] **BQ-002: Feature Register and Regression-Test Baseline** — `VERIFIED`  
  *Delivered:* `FEATURE_REGISTER.md` (exhaustive catalog of all features and components), `/tests/regression-baseline.test.ts` (22 pure-logic automated unit tests across 6 test suites), and `REGRESSION_TEST_BASELINE.md` (15 manual QA procedures and 4 non-negotiable invariants).
- [x] **BQ-003: GitHub Documentation & Session Handoff Structure** — `VERIFIED`  
  *Delivered:* `PROJECT_STATUS.md`, `ROADMAP.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md`, `TESTING.md`, `CONTRIBUTING.md`, `RELEASE_CHECKLIST.md`, `DECISIONS/` (ADR-001 through ADR-004), `TASKS/` (BQ-001 through BQ-003), and `docs/SESSION_HANDOFF_TEMPLATE.md`.

### Milestone 2: Research, Relationship Architecture & Migration (COMPLETE)
- [x] **BQ-004: Research and final connected product architecture** — `VERIFIED`  
  *Delivered:* `docs/research/RESEARCH_REGISTER.md` (primary citations across all 14 transformation domains) and `docs/engineering/CONNECTED_PRODUCT_ARCHITECTURE.md` (unified ER graph, foreign key specs, lifecycle rules, de-duplication pipeline, and cross-screen topology).
- [x] **BQ-005: Shared goals/skills/tasks/time-block relationship design** — `VERIFIED`  
  *Delivered:* `src/types/relationships.ts` (canonical types for 14 domains, goals, tasks, time blocks, cycles, progress events), `src/services/relationshipEngine.ts` (domain seed factory, detachment helpers, progress calculators, adapters), `tests/relationship-design.test.ts` (11 unit tests).
- [x] **BQ-006: Safe data migration design and test strategy** — `VERIFIED`  
  *Delivered:* `src/services/storagePersistence.ts` (`migrateToV20`, safe defaults, non-destructive legacy preservation, automated time-blocking unification from `sch_timeblocking_v1`), `src/data/seedData.ts` (schema v20), `tests/migration-v20.test.ts` (6 automated migration tests, 39 tests passing total).

### Milestone 3: Core UX — Energy-Aware Time Blocking Engine (CURRENT)
- [x] **BQ-007: Shared task and goal data model implementation** — `VERIFIED`  
  *Delivered:* Unified `ConnectedTask`, `ConnectedGoal`, and `ConnectedTimeBlock` data structures in `AppState`, bidirectional conversion adapters in `src/services/relationshipEngine.ts`, first-class CRUD operations and actions in `src/context/AppContext.tsx`, AppState sync in `src/utils/timeBlockingEngine.ts`, live reward feedback (+15 XP, +5 coins, toast notification) and stats update in `src/components/timeblocking/TimeBlockingView.tsx`, direct time-block integration in `src/components/analytics/MultiHeatMapMatrix.tsx`, and `tests/bq-007-task-goal-model.test.ts` (6 automated unit tests, 45 total passing).
- [ ] **BQ-008: Universal Quick Add and record linking** — `READY TO START`

### Milestones 3–8: Full Feature Interconnection & Release
*(See `ROADMAP.md` for complete task tracking of BQ-008 through BQ-023)*

---

## 3. Verified System State & Health Metrics

| Metric | Measured Value | Standard / Requirement | Status |
|---|---|---|---|
| **Automated Unit Tests** | 45 passing / 0 failing (14 suites) | `npm test` (`npx tsx --test tests/*.test.ts`) | 🟢 PASS |
| **Test Execution Latency** | ~330 ms total | < 5.0 seconds | 🟢 OPTIMAL |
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
