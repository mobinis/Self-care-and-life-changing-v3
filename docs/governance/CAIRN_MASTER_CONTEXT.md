# Cairn — Master Context, Product Identity & Permanent Constitution

**Governance Status:** `APPROVED` (Permanent Project Authority)  
**Target Package / Identity:** Native Android `io.github.mobinis.cairn` (`namespace = "com.selfcarehero.nativeapp"`)  
**Current Phase:** `Phase 2.5 — Product Decision Reconciliation, Architecture Challenge, and Implementation Readiness` *(Documentation-Only; Phase 3 NOT Authorized)*  
**Companion Governance Files:**
- [`CURRENT_PROJECT_STATE.md`](CURRENT_PROJECT_STATE.md)
- [`DECISION_REGISTER.md`](DECISION_REGISTER.md)
- [`PRODUCT_ROADMAP.md`](PRODUCT_ROADMAP.md)
- [`ENGINEERING_LESSONS.md`](ENGINEERING_LESSONS.md)
- [`VERIFICATION_LEDGER.md`](VERIFICATION_LEDGER.md)

---

## 1. What Cairn Is & Why It Exists

Cairn is an **offline-first Native Android personal development, structured execution, personal knowledge, and universal learning system**.

It exists to solve four structural failures in existing self-improvement and learning tools:
1. **The Passive Consumption Illusion:** Watching lectures or reading psychology notes without guided recall, structured practice, rubrics, or real-world transfer logs creates familiarity without behavioral change.
2. **All-or-Nothing Collapse:** Rigid 24-hour grids and punitive streak counters collapse on low-energy or chaotic days, triggering shame and abandonment.
3. **Tool & Context Fragmentation:** Tasks, goals, learning playlists, reference playbooks, life admin commitments, journal reflections, and speaking drills live in disconnected apps that never reinforce each other.
4. **Shallow Gamification Theater:** XP/coin loops reward button clicks rather than demonstrated competence, retention over time, and real-life application.

---

## 2. Owner Objectives & Personal-First, Public-Ready Strategy

- **Primary Customer First (`OD-01`):** Cairn is built first to genuinely serve the project owner's serious multi-domain personal growth, execution, and learning needs—without requiring multi-user accounts, cloud servers, or external validation to be useful.
- **Public-Ready Architecture (`OD-01`):** Personal-first does **not** mean hardcoded personal dogma or single-user spaghetti. All subject domains, starter packs, themes, and workflows load via neutral schemas/data packs, privacy defaults are strict (`allowBackup="false"`, Keystore AES-GCM, Play-safe execution), and distribution remains compatible with a future public release.

---

## 3. The Eleven Approved Permanent Product Decisions (`OD-01`–`OD-11`)

These eleven owner decisions are permanent architectural requirements (tracked with full details in [`DECISION_REGISTER.md`](DECISION_REGISTER.md)) and **must never be silently reversed**:

1. **`OD-01` — Personal-First, Public-Ready Later:** Solve the owner's real workflows first with neutral domain-agnostic architecture suitable for future public release.
2. **`OD-02` — Replace Plugin & Visual Builder Systems (Extensibility Mandatory):** Retire the fragmented 3-era legacy plugin/canvas code (`28,600` LOC core plugin/builder; `30,330` LOC incl. host bridges) and replace it with a safe, declarative **Extension Platform & Creation Studio** enabling broad customization and new workflow creation.
3. **`OD-03` — Replace Existing AI Infrastructure:** Retire legacy Harness/Swarm/MCP/OpenRouter OAuth/unbounded tool-registry code (`14,274` LOC across 20 files) cleanly and build a task-bounded, privacy-isolated, consent-gated **AI Gateway**.
4. **`OD-04` — Curated AND Personal Video Learning:** Support playlists, learning paths, external curated links, personal local media (SAF), bookmarks, clickable timestamped notes, and progress—never falsely claiming to host/own third-party streams, and clearly marking offline vs. online states.
5. **`OD-05` — Android First:** Native Android (`io.github.mobinis.cairn`) is the primary product; React Web (`src/`) is **not** an equal development priority (product expansion frozen; retained only as an optional thin companion/authoring path once ported).
6. **`OD-06` — Comprehensive Personal Development AND Universal Learning:** Support deep personal development (mental wellbeing within non-clinical boundaries, deep psychology, ethical influence/manipulation literacy & defense, communication, English speaking, self-respect, discipline) **AND** a subject-independent **Universal Learning Experience System (`.clx`)** where users obtain, create, import, customize, combine, export, and resume complete learning experiences for *any* subject (e.g., programming, photography, languages).
7. **`OD-07` — Initial Distribution via Directly Downloadable Android APKs:** Treat sideload install/upgrade integrity (canonical release keystore continuity, Room schema safety, pre-upgrade `.scb` backup, runtime permission UX) as first-class engineering requirements without sacrificing future Play compliance.
8. **`OD-08` — Redesign Gamification Around Demonstrated Progress:** Replace shallow XP/coin farming with evidence-gated competence stages (Consumed -> Recalled -> Understood -> Practised -> Applied Independently -> Retained Over Time) and sustainable, guilt-free weekly consistency.
9. **`OD-09` — Keep & Redesign Time Blocking:** Replace dense 24h dial/wave bloat (`10,097` LOC UI) with flexible, offline, energy-aware Day/Week/Horizon planning, goals/projects, dependencies, estimates vs. actuals, missed-block recovery, and reflection.
10. **`OD-10` — Merge & Redesign `Fieldbook` and `Life Atlas`:** Unify `Fieldbook` (`8,807` LOC practical guides/rehearsal) and `Life Atlas` (`3,598` LOC real-world commitments/cadences) with notes/reflection into one cohesive **Personal Knowledge & Life Vault** without breaking daily cues, schedules, or rehearsal utility.
11. **`OD-11` — Optional Voice Recording & Speech Analysis (Local-First Privacy):** Add optional speaking/voice practice from zero (`NONE_FOUND` currently), storing audio locally in backup-excluded private storage, requesting `RECORD_AUDIO` strictly on demand, separating objective DSP metrics from consent-gated STT/AI estimates and self-rubrics.

*(Both the **Universal Learning Experience System** and the **Extension Platform** are mandatory core product requirements, not optional extras.)*

---

## 4. What Cairn Must Become vs. What Cairn Must Never Become

| Must Become | Must Never Become |
|---|---|
| An offline-first daily life, learning, and execution companion (`Today`, `Plan`, `Learn`, `Vault`, `You`) | A bloated developer IDE, Swarm/MCP console, or fragmented 14-hub maze |
| Honest about competence, AI estimates, voice acoustic signals, and offline/online limits | A clinical therapy/medical replacement or a pseudoscientific voice "confidence detector" |
| Privacy-respecting by default (Journal & Voice isolated from automatic AI/cloud transfer) | A coercive "dark persuasion" manual or social leaderboard / streak-guilt trap |
| Cleanly modular, verifiable, accessible (`2.0×` font, TalkBack), and data-safe on sideload upgrades | Dependent on fake-green source-text tests, `WebView`/`DexClassLoader`, or silent data loss |

---

## 5. Major Target Subsystem Responsibilities & Architectural Boundaries

1. **Core Kernel & Security (`core:model`, `core:designsystem`, `core:security`, `core:data`, `core:alarms`):** Owns canonical normalized Room truth (migrating cleanly out of dual-write `state_vault` snapshots), Keystore AES-GCM encryption, Biometric/PIN lock, password `.scb` backups, Direct Boot alarms, and design tokens extracted out of legacy `plugins/`.
2. **Planning & Execution (`Today`, `Plan`):** Owns Day/Week/Horizon blocks, Goals/Projects, Energy/Low-Energy modes, missed-block recovery, and alarm links.
3. **Universal Learning (`Learn` — `.clx`):** Owns subject-independent Course -> Module -> Unit progression, curated/personal videos + timestamp notes, single unified SM-2 recall queue, exercises, rubrics, and real-world transfer logging (`OD-04`, `OD-06`, `OD-08`).
4. **Unified Knowledge & Life Vault (`Vault`):** Owns merged Playbooks (ex-Fieldbook), Notes & Concepts, Life Ledger (ex-Life Atlas), isolated Private Journal, and private Voice Recordings (`OD-10`, `OD-11`).
5. **Extensions & Studio (`You -> Studio`):** Pure-Kotlin declarative Schema + Bounded AST interpreter with hard Never-Grant capability denylist and quotas (`OD-02`).
6. **AI Gateway (`You -> AI`):** Task-bounded BYOK/local adapter (`WorkManager` + cancellation), structured JSON output validation, `AI-Generated Draft` labeling, and explicit human-confirmed Proposal Diffs (`OD-03`).

---

## 6. Mandatory Operating Governance Rules (Lifetime of Cairn)

### 6.1 Mandatory Session-Start Protocol
At the start of **every future session**, before proposing edits or writing code:
1. Read `docs/governance/CAIRN_MASTER_CONTEXT.md`.
2. Read `docs/governance/CURRENT_PROJECT_STATE.md`.
3. Read `docs/governance/DECISION_REGISTER.md`.
4. Read `docs/governance/PRODUCT_ROADMAP.md`.
5. Read relevant entries of `docs/governance/ENGINEERING_LESSONS.md` (and `docs/engineering/ENGINEERING_LESSONS.md` / `docs/quality/BUG_REGISTER.md` per `AGENTS.md`).
6. Read `docs/governance/VERIFICATION_LEDGER.md`.
7. Read the active phase's specification (`docs/product/phase_2_5/*` currently).
8. Inspect actual repository files before stating any fact; never rely on conversational memory.
Then explicitly establish: current phase, relevant approved decisions, what is implemented vs. merely proposed, permitted vs. prohibited work, risks/dependencies, and exact next action.

### 6.2 Mandatory Session-End Protocol
At the end of **every meaningful task**, update `CURRENT_PROJECT_STATE.md` and (when applicable) `PRODUCT_ROADMAP.md`, `DECISION_REGISTER.md`, `ENGINEERING_LESSONS.md`, `VERIFICATION_LEDGER.md`, and touched subsystem docs. Always report honestly: what changed, what was NOT changed, verified vs. unverified checks, new defects/risks, approval needs, and exact next action.

### 6.3 Status Discipline & Owner Authority
- Use only explicit statuses: `PROPOSED` | `UNDER REVIEW` | `APPROVED` | `IMPLEMENTING` | `IMPLEMENTED` | `VERIFIED` | `BLOCKED` | `DEPRECATED`.
- A written specification **does not** mean a feature exists; compiled code **does not** mean it works; passing unit tests **do not** prove an Android user journey works.
- **Owner Approval Required** before crossing phase gates, altering product direction, removing major existing subsystems, running destructive migrations, or changing security/privacy/release signing boundaries. Never assume permission to investigate grants permission to implement.
