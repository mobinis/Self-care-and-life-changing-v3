# Cairn — Target Product and Navigation Architecture

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-01`–`OD-11`  
**Date:** 2026-12-21  
**Evidence Base:** Challenges Phase 2's provisional 4-tab layout (`PHASE_2_ARCHITECTURE.md`) against newly approved scope (`OD-02`, `OD-04`, `OD-06`, `OD-09`, `OD-10`, `OD-11`).  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Why Phase 2's Provisional Navigation Needed Re-Evaluation

Phase 2 proposed `Today | Learn | Journal | Progress` (`PHASE_2_ARCHITECTURE.md:26-29`) **before** the owner approved:
1. Full redesigned **Time Blocking** (`OD-09` — day/week/horizon, projects, deadlines, energy-aware replanning).
2. Merging **Fieldbook (`8,807` LOC) + Life Atlas (`3,598` LOC)** into one knowledge & life-ledger system (`OD-10`).
3. **Universal Learning (`OD-06`) + Curated/Personal Video (`OD-04`) + Voice Practice (`OD-11`)**.
4. **First-class Extension Platform & Creation Studio (`OD-02`)** (which Phase 2 had hidden under `⋯ -> Advanced Tools`).

Under Phase 2's draft, `Progress` was overloaded with Skills + Schedule + Insights, and `Learn` was overloaded with Courses + Videos + Fieldbook + Life Atlas + Extensions.

---

## 2. Information Architecture Alternatives Evaluated

| Evaluation Criterion | Option A: 4-Tab Phase 2 (`Today / Learn / Journal / Progress`) | Option B: 4-Tab Action + Header Hub (`Today / Plan / Learn / Vault`) + Top-bar `Progress` & `Studio` | **Option C (RECOMMENDED): 5-Tab Clear Separation (`Today / Plan / Learn / Vault / Studio & You`)** |
|---|---|---|---|
| **1. Daily cognitive load** | Low on `Today`, cramped everywhere else | Low on tabs; hides Progress & Extensions in chrome | **Clear 1-word mental model per tab; `Today` remains calm** |
| **2. Daily execution vs deep planning** | Poor (`Schedule` buried inside `Progress`) | **Strong** (`Plan` has dedicated space) | **Strong** (`Today` = act now; `Plan` = schedule/projects/horizon) |
| **3. Learning vs Practice vs PKM vs Reflection separation** | Blurry (`Fieldbook` & `Life Atlas` crammed under `Learn -> Library`) | Good (`Vault` unites PKM + Journal + Life Ledger) | **Best** (`Learn` = courses/videos/drills/recall; `Vault` = PKM playbooks, concepts, notes, journal, life ledger) |
| **4. Extension & Studio discoverability (`OD-02`)** | Buried in `⋯` overflow | Buried in header drawer | **Clean home** (`You / Studio` houses Competence Progress, Voice Lab/Archive, Extensions, AI Gateway, Settings) |
| **5. Voice practice integration (`OD-11`)** | Unclear home | Inside `Learn` drills + `Vault` recordings | **Seamless:** Drills launch from `Today`/`Learn`, recordings live privately in `Vault -> Recordings` & `Learn -> Speaking` |
| **6. Mobile thumb reachability** | Good (4 tabs) | Good (4 tabs) | **Good (5 Material 3 tabs max recommended)** — every label 1 short word (`Today`, `Plan`, `Learn`, `Vault`, `You`) |
| **7. Back-stack determinism** | Risk of nested tabs inside `Progress` | Risk of modal-vs-screen confusion for Progress | **Clean 5 root tabs** with single-level inner seg-tabs & explicit stack |
| **8. Multi-domain `.clx` scalability** | Cramped | Good | **Strong:** `Learn` scales cleanly across 10+ subjects (`OD-06`) |

**Decision (`ARCHITECTURAL PROPOSAL`):** Adopt **Option C — Five Clean Primary Destinations (`Today`, `Plan`, `Learn`, `Vault`, `You`)** plus a **Global `+ Capture` FAB/Sheet** and **Unified Search**.

*Why `You` instead of `Progress`?* `You` unites *Competence & Evidence* (`OD-08`), *Insights & Reflection Summary*, *AI Co-Pilot Settings (`OD-03`)*, *Extension Platform & Creation Studio (`OD-02`)*, and *Backup/Privacy/Settings (`OD-07`)* under one personal cockpit—while `Plan` owns all Day/Week/Horizon Scheduling (`OD-09`) and `Vault` owns Merged Fieldbook + Life Atlas + Private Journal (`OD-10`).

---

## 3. Target Navigation & Component Map

```mermaid
flowchart TB
    subgraph Shell["Cairn Android App Shell (5 Root Tabs + Global Actions)"]
        TOP["Top Utility Bar: Low-Energy Toggle · Unified Search · Reminders/Alarms · Quick Lock"]
        FAB["Global (+) Quick Capture: Task/Block · Quick Note · Voice Memo · Practice Log · Import .clx/.json"]

        T1["1. TODAY\nDo Next · Time Blocks Now · Essentials/Habits · Due Recall (3–5) · Active Cues"]
        T2["2. PLAN\nDay Timeline · Week Grid · Long-Term Horizon · Projects & Deadlines · Replan Recovery"]
        T3["3. LEARN\nUniversal Courses (.clx) · Video Playlists & Notes · Guided Drills (incl. Voice) · SM-2 Recall"]
        T4["4. VAULT\nMerged PKM: Playbooks (ex-Fieldbook) · Concepts · Life Ledger (ex-Life Atlas) · Private Journal · Voice Archive"]
        T5["5. YOU\nCompetence & Consistency · Insights · Creation Studio & Extensions · AI Co-Pilot · Backup & Privacy"]
    end

    TOP --> T1 & T2 & T3 & T4 & T5
    FAB -->|routes item| T1 & T2 & T4
    T3 -->|creates study block| T2
    T3 -->|saves takeaway / drill note| T4
    T4 -->|schedules review / life due| T2
    T4 -->|pins quick cue| T1
    T1 & T2 & T3 & T4 -->|emit verified evidence| T5
```

---

## 4. Detailed Route Ownership & Secondary Navigation

| Root Tab | Secondary Sub-Views (Single-Tier Segmented Tabs or Cards) | Owned Domain Entities |
|---|---|---|
| **`Today`** | Single focused scroll: *Now/Next Block*, *Energy-Matched Essentials (Min/Std/Stretch)*, *Due Recall Queue*, *Pinned Playbook Cues*, *Active Extension Widgets* | Read/execute projection over `Plan`, `Learn`, `Vault`, `Extensions` |
| **`Plan`** | `Day` (timeline + unscheduled inbox) · `Week` · `Horizon` (long-term goals & deadlines) · `Projects` | `Goal`, `Project`, `PlanTask`, `TimeBlock`, `Alarms` (`OD-09`) |
| **`Learn`** | `Paths` (installed `.clx` courses) · `Videos` (playlists & curated/personal links) · `Practice` (recall queue + speaking/timed drills) · `Catalog/Import` | `LearningPackage`, `LearningModule`, `VideoResource`, `VideoNote`, `RecallCard`, `PracticeAttempt` (`OD-04`, `OD-06`, `OD-11`) |
| **`Vault`** | `Playbooks` (merged `Fieldbook` guides & rehearsal) · `Life Ledger` (merged `Life Atlas` commitments/assets/cadences) · `Notes & Concepts` · `Journal` (Biometric/PIN-gated option + AI-isolated!) · `Recordings` (local voice clips) | `VaultItem`, `PlaybookGuide`, `LifeCommitment`, `JournalEntry`, `VoiceRecording` (`OD-10`, `OD-11`) |
| **`You`** | `Competence` (stage matrix & milestones, `OD-08`) · `Studio & Extensions` (`OD-02`) · `AI Gateway` (`OD-03`) · `Backups, Alarms & Privacy` (`OD-07`) | `CompetenceProfile`, `ExtensionManifest`, `AiWorkspaceConfig`, `BackupHealth` |

---

## 5. Cross-Cutting Shell Behaviors

### 5.1 Unified Global Search
- Single search modal indexing across **Tasks/Blocks**, **Courses/Videos/Timestamp Notes**, **Vault Playbooks/Concepts/Life Ledger**, and **Installed Extensions**.
- **Privacy Boundary:** Encrypted/locked `Journal` entries and `Voice` transcripts are **excluded** from global search results while Vault Lock is active, and clearly segmented when unlocked.

### 5.2 Deep Links (`cairn://`) & Hygiene
- **Retire:** `cairn://auth/callback` tied to old `OpenRouterOAuthHelper` once replaced (`OD-03`), and insecure raw `plugin://` string splitting (`N-BUG-22` in `PHASE_0_BASELINE.md`).
- **Approve Strict Canonical Routes:**
  - `cairn://today`, `cairn://plan/day?date=YYYY-MM-DD`, `cairn://learn/course/{id}`, `cairn://learn/video/{id}?t={sec}`, `cairn://vault/item/{id}`, `cairn://you/studio`, `cairn://import` (handled via Android `ACTION_VIEW` with MIME/extension validation, never trusting unvalidated query parameters).

### 5.3 Deterministic Back-Stack & State Matrix
- Switching top-level tabs preserves each tab's immediate scroll/sub-tab state without piling duplicate tab transitions onto the system back stack.
- System Back pops: `Active Modal/Sheet -> Detail Screen -> Root Tab -> Today -> Exit`.
- **Mandatory Non-Happy States Every Screen Must Design:**
  1. **Empty:** Clear 1-sentence explanation + 1 primary CTA (e.g., *"Import a `.clx` course or add a personal video playlist"*).
  2. **Loading:** Non-blocking skeleton for Vault/Extension hydration; explicit `"Unlocking encrypted vault..."` if Keystore/Biometric prompt pending.
  3. **Offline:** Explicit `"Offline — local learning, notes, planning, and voice practice active; external videos & remote AI paused"` badge only when relevant, never silent failures.
  4. **Permission Denied:** Exact actionable recovery card for `POST_NOTIFICATIONS`, `USE_EXACT_ALARM`/`SCHEDULE_EXACT_ALARM`, or `RECORD_AUDIO`—app continues cleanly without crashing.
  5. **Low-Energy Mode:** Hides non-essential stretch targets, metrics charts, and dense lists; keeps 1 Next Block, 1–3 Essentials, and Calm Reset.
  6. **App Lock / Process Death:** Restores route ID safely without leaking locked `Journal` or `Voice` UI frames before Biometric/PIN verification completes.
