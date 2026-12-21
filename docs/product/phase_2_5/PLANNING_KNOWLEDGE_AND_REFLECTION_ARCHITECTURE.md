# Cairn — Planning, Knowledge, and Reflection Architecture

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-09` (Time Blocking Redesign), `OD-10` (Merge `Fieldbook` + `Life Atlas`), `OD-06`, `OD-08`  
**Date:** 2026-12-21  
**Codebase Evidence (`VERIFIED FACT`):** `TimeBlocking*` (`10,097` LOC UI + `4` domain files), `Fieldbook` (`8,807` LOC), `Life Atlas` (`3,598` LOC), `ReflectScreen.kt` (imports Fieldbook cues & guides).  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Reconciling `OD-09` (Time Blocking) & `OD-10` (Fieldbook + Life Atlas Merge)

Today Cairn has **three overlapping life-management engines** that share links awkwardly (`linkedEntityType == "fieldbook"`, `linkedNodeId`, `linkedGoalId`):
1. **`TimeBlocking*` (`10k+` LOC UI):** Overbuilt 24-hour dials/waves and heavy modal forms alongside genuine value (estimates vs actuals, `hardAlarmEnabled`, `FuturePlanEntity` horizon plans).
2. **`Fieldbook` (`8,807` LOC):** Structured practical reference guides (`MAKE_DO`, `REMEMBER`, `DECIDE`, `PRACTISE`, `FIX`) with step-by-step rehearsal (`CalmRefresh` / `Rehearse`) and real-life use logs.
3. **`Life Atlas` (`3,598` LOC):** Real-world life-domain ledger (`LifeRealm`, `CADENCE_DUE`, `CHECKLIST`, documents/admin/health/home commitments).

Phase 2.5 replaces siloed complexity with **one interconnected Personal Operating System** spanning two clean tabs (`Plan` and `Vault`) linked directly to `Today` and `Learn`.

---

## 2. Unified Conceptual Entity Graph (`ARCHITECTURAL PROPOSAL`)

```mermaid
flowchart TB
    GOAL["Goal (Long-Term Outcome)"] --> PROJ["Project (Milestone Container)"]
    PROJ --> TASK["Task / Study Action"]
    LEARN["Learn Unit / Recall / Drill"] --> TASK
    VAULT_LIFE["Vault: Life Commitment\n(ex-Life Atlas Cadence/Admin)"] --> TASK
    TASK -->|"scheduled into"| BLOCK["TimeBlock (Day Slot · Energy Tag · Est/Actual · Optional Alarm)"]
    BLOCK -->|"completed / missed"| REFLECT["Reflection / Daily Check-In"]
    VAULT_GUIDE["Vault: Playbook / Concept\n(ex-Fieldbook Guide & Rehearsal)"] <-->|"pinned cue / takeaways"| TASK
    REFLECT -->|"promotes insight"| VAULT_GUIDE
```

---

## 3. Redesigned Time Blocking & Life Execution (`Plan` Tab — `OD-09`)

### 3.1 Core Horizons (Without Clutter)
1. **`Day` View (Default):** Clean vertical time-slot list + collapsible **"Unscheduled Pool"** drawer. Shows energy tag (`Deep`, `Steady`, `Light`), estimated duration, linked Course/Project/Playbook, and live `"Actual vs Estimated"` timer when active.
2. **`Week` View:** Compact 7-day load balance strip showing scheduled hours vs capacity per day (prevents overbooking Sundays/Mondays at a glance).
3. **`Horizon` View:** Quarterly/annual Goals, Projects, Deadlines, and recurring `Life Commitment` due dates (`OD-10` integration)—clicking any item lets you *"Pull into This Week"* or *"Auto-suggest Focus Slot"*.

### 3.2 Mandatory Planning Capabilities (`OD-09` Checklist)
- **Energy-Aware Scheduling & Low-Energy Mode:** Blocks carry `EnergyLevel` (`HIGH` / `MODERATE` / `LOW`). Turning on *Low-Energy Mode* surfaces light blocks & Minimum-Viable essentials while offering 1-tap **"Defer Heavy Blocks to Tomorrow/Pool"**.
- **Flexible Rescheduling & Recovery Blocks:** Swipe/tap *"Shift +1h"*, *"Move to Tomorrow"*, or *"Missed Block Recovery"* (splits a missed 90m block into two realistic 30m blocks cleanly without marking it as "failure shame").
- **Dependencies & Milestones:** Lightweight `blockedByTaskId` indicator prevents scheduling Step 3 before Step 1 is done.
- **100% Offline & Alarm-Integrated:** Explicit per-block reminder or optional hard alarm (`AlarmReminderEntity` bridge) works completely offline.

---

## 4. Merged Personal Knowledge & Life Vault (`Vault` Tab — `OD-10`)

Instead of keeping `Fieldbook` (`8.8k` LOC) and `Life Atlas` (`3.6k` LOC) as competing screens, `Vault` provides **one unified item architecture with four purposeful views**:

| Vault Sub-View | Replaces / Merges | Purpose & Core Capabilities |
|---|---|---|
| **1. `Playbooks`** | **`Fieldbook`** (`MAKE_DO`, `DECIDE`, `FIX`, `PRACTISE`) | Actionable step-by-step checklists, decision trees, communication scripts, **Rehearsal / Calm-Cue Mode**, and **"Pin to Today"** (`TodayScreen.kt` cue integration preserved!). |
| **2. `Notes & Concepts`** | Quick notes + Video takeaways + Knowledge cards | Unstructured inbox notes -> Evergreen concept summaries -> 1-tap **"Convert to Playbook"**, **"Create Task"**, or **"Add Recall Card"**. |
| **3. `Life Ledger`** | **`Life Atlas`** (`LifeRealm`, `LifeCadence`, trackers) | Real-world responsibilities (Documents/IDs, Health checkups, Finances/Renewals, Home maintenance, Relationships) with due cadences, checklists, and auto-surfacing into `Plan -> Horizon`. |
| **4. `Journal` & `Recordings`** | `ReflectScreen` Journal + `OD-11` Audio clips | Private dated reflections, emotional regulation check-ins, and private voice memos—explicitly lockable via Biometric/PIN and **strictly isolated from AI by default**. |

---

## 5. End-to-End Cohesive Workflows

1. **Goal -> Project -> Task -> Time Block -> Reflection:**
   - User creates Goal *"Launch Portfolio Backend"* in `Plan -> Horizon` -> adds Project milestones -> breaks Milestone 1 into 3 tasks -> places *"Auth endpoint"* into a Tuesday `HIGH` energy 60m `TimeBlock` -> finishes in 75m -> logs short *"Overestimated setup by 15m; next block calibrated"* reflection.
2. **Learning -> Study Task -> Competence:**
   - Inside `Learn`, user sees Module 2 requires 40m practice -> taps **"Schedule Practice"** -> creates linked `TimeBlock` in `Plan` -> completing block opens drill directly and writes `PracticeAttempt` evidence to `You -> Competence` (`OD-08`).
3. **Unstructured Thought -> Vault -> Action:**
   - On the bus, user taps global `+ Capture` -> saves raw note *"Manager keeps using urgent false deadlines"* -> later inside `Vault -> Inbox Notes`, converts it into a `Playbook` (`"Calm Deadline Boundary"`) + links it to `.clx` Manipulation Defense unit + pins cue to `Today`.
4. **Missed Plan -> Compassionate Recovery:**
   - Sick day leaves 3 blocks incomplete at 8 PM -> Evening Reflection offers **"Clear & Rebalance"** -> moves unfinished blocks back to Week Pool or Tomorrow, preserves Weekly Rhythm continuity (`OD-08`), zero red shame counters.
