# Cairn — Product Scope, Priorities, and Gamification Redesign

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-01`, `OD-02`, `OD-03`, `OD-05`, `OD-06`, `OD-08`, `OD-09`, `OD-10`, `OD-11`  
**Date:** 2026-12-21  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Feature Classification Matrix (Core v1 vs. Next vs. Experimental vs. Retired)

| Feature / Subsystem | Current Evidence (`VERIFIED FACT`) | Target Classification | Rationale (`OD-*`) |
|---|---|---|---|
| **Daily Operating Loop (`Today`)**: Priorities, Habits/LifeSystem (Min/Std/Stretch), Quick Capture, Urgent Cues | `TodayScreen.kt` + `LifeSystem` + `BehaviorLoopEngine` | **CORE v1** | Primary daily anchor (`OD-01`, `OD-08`, `OD-09`). |
| **Unified Planning & Time Blocking**: Day/Week/Horizon, Projects, Milestones, Flexible Reschedule, Planned vs Actual | `TimeBlocking*` (`10,097` LOC UI + 4 engines) | **CORE v1 (Redesigned)** | Rebuilds bloated 24h dial/wave UX into clean, fast day/week/horizon execution (`OD-09`). |
| **Universal Learning Engine (`.clx`)**: Paths, Modules, Concepts, Recall (single SM-2), Exercises, Rubrics | `CourseAndLearningProgressionEngine`, `Sm2SpacedRepetitionEngine` (2 public APIs currently) | **CORE v1 (Unified)** | Unifies SM-2 APIs and replaces fixed templates with subject-independent `.clx` (`OD-06`). |
| **Curated & Personal Video Learning**: Playlists, URLs, SAF local videos, Timestamped Notes, Progress | `LibraryResourceEngine.kt` (no player/notes timeline) | **CORE v1** | Centralizes video study without fake bundled MP4s (`OD-04`). |
| **Unified Knowledge & Life Vault** (`Fieldbook` + `Life Atlas` + Reflection Notes) | `Fieldbook` (`8,807` LOC) + `Life Atlas` (`3,598` LOC) + `Reflect` | **CORE v1 (Merged)** | Merges duplicate silos into structured Playbooks, Concepts, Notes, and Real-Life Trackers (`OD-10`). |
| **Competence & Integrity Engine** (Redesigned Gamification) | `XpAndStreakEngine.kt` + `MasteryEngine.kt` + `RewardStoreModal` | **CORE v1 (Redesigned)** | Replaces XP/Coin spam with multi-stage competence & sustainable consistency (`OD-08`). |
| **Encrypted Local Storage, Alarms & Backup (`.scb`)** | Room v5 + `state_vault` + Direct Boot + `BackupRules` | **CORE v1 (Hardened)** | Critical for sideload APK continuity & zero data loss (`OD-07`). |
| **Optional Voice Practice & Acoustic Self-Check** | `NONE_FOUND` (0 LOC) | **NEXT (Milestone 2)** | High-value speaking/English tool (`OD-11`); needs mic permission + DSP/STT prototype first. |
| **New AI Gateway & Study/Planning Co-Pilot** | `14,274` LOC (20 files) Harness/Swarm/MCP/OAuth | **NEXT (Milestone 2, Clean Replacement)** | Old stack retired first; clean task-bounded BYOK/OAuth replacement built cleanly (`OD-03`). |
| **Declarative Extension Platform & Creation Studio** | `28,600` LOC v1/v2/v3 plugins + `Theme.kt` coupling | **NEXT (Milestone 2/3, Clean Replacement)** | Theme coupling extracted in Foundation; safe declarative interpreter replaces v1/v2/v3 (`OD-02`). |
| **Optional On-Device / Cloud STT Pronunciation & AI Critique** | `NONE_FOUND` | **EXPERIMENTAL (Prototype-Gated)** | Requires empirical testing of Android `SpeechRecognizer` offline accuracy & privacy rules (`OD-11`). |
| **React Web Companion (`src/`)** | `51` TS/TSX files (`30,565` LOC), plaintext `localStorage` (`5+` keys) | **FROZEN -> THIN IMPORTER/PREVIEWER** | Android-first (`OD-05`); Web stops diverging and focuses on desktop `.clx`/Extension authoring & backup inspection or stays read-only/frozen. |
| **Legacy `McpProtocolKernel`, `MultiAgentSwarmEngine`, `OpenSourceHarnessClient`, `WholeAppControlRegistry`** | `domain/harness/` + `domain/` (`~9.9k` LOC) | **RETIRED** | Over-engineered developer complexity & unsafe direct coupling (`OD-03`). |
| **Legacy `PluginSchemaAndProfile` v1, `StudioBlueprintEngine` drag-canvas, `PluginVisualEditorScreen` (`3.2k` LOC)** | `plugins/` + `ui/screens/` (`28.6k` LOC) | **RETIRED (Post Theme Decoupling)** | Replaced completely by clean Extension Platform (`OD-02`). |
| **Coins, Cosmetic Reward Store, Streak Guilt Penalties, `BigBuckBunny` sample media** | `XpAndStreakEngine` / `SeedDataFactory` / `LibraryResourceEngine` | **RETIRED** | Actively harmful to authentic motivation & trust (`OD-08`, `OD-04`). |

---

## 2. Explicit Anti-Goals (What Cairn Refuses to Become)

1. **Not a Social Network or Public Leaderboard:** Zero public feeds, follower counts, or comparison anxiety (`OD-01`).
2. **Not a Medical/Therapy Replacement:** Zero clinical diagnoses or mental-health treatment claims (`OD-06`).
3. **Not a Dark-Persuasion / Coercion Manual:** Zero scripts for manipulating, deceiving, or harming people (`OD-06`).
4. **Not a Developer IDE on a Phone Screen:** Zero raw MCP JSON sockets, swarm graphs, or 3,000-line node-dragging canvases on mobile (`OD-02`, `OD-03`).
5. **Not a Habit-Shaming Casino:** Zero dopamine confetti for trivial taps or punishing streak resets when life happens (`OD-08`).

---

## 3. Gamification Redesign (`OD-08`): The Competence & Continuity Model

Current code (`XpAndStreakEngine.kt`, `VERIFIED FACT`) treats clicks and completions largely through uniform XP/coin deltas. Cairn replaces shallow XP/coins with **two honest, non-gameable dimensions**:

### 3.1 Dimension A — Seven-Stage Competence Progression (Per Skill / Concept / Path)
Users advance a capability only through distinct evidence types—never repeated clicks:

| Stage | Name | Required Evidence | Anti-Gaming Rule |
|---|---|---|---|
| **0** | **Unstarted** | Added to library/path | — |
| **1** | **Consumed** | Read guide / watched video segment / reviewed concept | Cannot advance past Stage 1 via passive consumption alone |
| **2** | **Recalled** | Answered active recall prompt(s) without hint | Min spacing gap; hints downgrade credit |
| **3** | **Understood** | Completed Feynman/explain-in-own-words, decision scenario, or timestamp synthesis | Requires non-trivial input / rubric self-check |
| **4** | **Practised (Guided)** | Executed guided drill, roleplay, voice attempt, or lab exercise | Logged attempt artifact or duration-verified drill |
| **5** | **Applied Independently** | Applied unprompted in real life or unguided project + reflection note | Separate timestamped real-world transfer entry |
| **6** | **Retained Over Time** | Passed delayed recall or real-world check after **≥ 14–30 days** | Enforced by system clock + monotonic elapsed guard |

### 3.2 Dimension B — Sustainable Consistency (Zero Guilt)
- **Weekly Rhythm Targets (e.g., 4 of 7 days or Low-Energy floor):** Missing a day never resets months of progress to "0".
- **Planned Rest & Recovery Mode:** Explicit *Rest Day* or *Low-Energy Mode* preserves continuity while shifting expectations to 1 small grounding/essential action.
- **Milestones Over Coins:** Retire virtual coins/shop completely. Celebrate real evidence milestones (*"First 5-minute unscripted speaking drill logged"*, *"30-day retained concept"*, *"10 real-world transfer notes"*).

---

## 4. Personal-v1 vs. Future-Public Boundary (`OD-01`)

| Dimension | Personal v1 (Immediate Priority) | Future Public Readiness (Built Into Architecture Now) |
|---|---|---|
| **Identity & Auth** | Local device profile, Biometric/PIN lock (`BiometricPrompt`) | Clean `UserProfileId` partitioning in schemas so optional cloud sync/multi-profile adds cleanly later |
| **Content Packs** | Owner-selected domains (Wellbeing, Psychology, Defense, Communication, English, Coding) | All domain packs load via `.clx` / Extension registries—zero domain assumptions in core code |
| **Telemetry** | Strictly **0** remote analytics; local debug diagnostics opt-in only | Opt-in privacy consent framework ready if crash/perf opt-in is ever desired |
| **Packaging** | Sideloaded APK (`OD-07`) with documented release keystore | No Play-banned capabilities (`DexClassLoader`, hidden background mic) so Play Store listing remains viable |
