# Cairn — Phase 2: Product Architecture (Master Blueprint)

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY.**  
**Restrictions Honored:** Zero production code changes. Zero test changes. Zero CI changes. Zero Room schema migrations. Zero file deletions/moves. Zero commits/pushes.  
**Notice on Unresolved Phase 1 Decisions:** This master blueprint uses Phase 1's recommended direction (*Scoped Focused Guided Practice Studio*) as a **provisional working frame**. Nothing dependent on **`OD-01` through `OD-11`** is finalized or irreversible until approved by the owner.

### Label Key
- **`VERIFIED FACT`** — Directly observed in repository source or Phase 0 evidence.
- **`EXISTING IMPLEMENTATION`** — Current code behavior/structure (even when buggy or misaligned).
- **`PROPOSED DESIGN`** — **`PROVISIONAL`** Phase 2 architecture awaiting owner approval.
- **`ASSUMPTION`** — Hypothesis requiring user/runtime validation.
- **`OPEN DECISION`** — Unresolved question from Phase 1 (`OD-01`–`OD-11`).
- **`USER APPROVAL REQUIRED`** — Cannot be finalized or executed without explicit owner sign-off.

---

## 1. Executive Architecture View

**`PROPOSED DESIGN` (`PROVISIONAL`):**  
Cairn is organized around **four calm primary destinations** (`Today`, `Learn`, `Journal`, `Progress`) + a contextual **`+` Quick Capture**, supported by a quiet persistent header (`Low-Energy`, `Search`, `Reminders`, `⋯`) and **one unified conceptual learning-to-practice loop**.

```mermaid
flowchart TB
    subgraph Shell["Calm App Shell (PROVISIONAL)"]
        H["Header: Low-Energy · Search · Reminders (Bell) · More (⋯)"]
        T["Today\nNext practice · Essentials · 3 Recall · Today slot"]
        L["Learn\nPaths · Library · Skill Tree"]
        J["Journal\nWrite · Archive · Calm Reset"]
        P["Progress\nSkills · Schedule · Insights"]
        Q["(+) Quick Capture Sheet"]
    end

    subgraph Core["Shared Conceptual Core"]
        ENG_LS["LifeSystem Engine\n(Min / Std / Stretch + Fallbacks)"]
        ENG_SM2["Single SM-2 Recall Engine"]
        ENG_EV["Capability Evidence Derivation\n(Unstarted → Explored → Practised → Applied → Consistent)"]
        ENG_PRAC["Unified Practice Player\n(Prompt · Timer · Cue · Privacy)"]
    end

    subgraph Boundaries["Platform & Safety Boundaries"]
        ROOM["Native: Room v5 + Keystore Cipher + .scb Backup"]
        ALM["Native: Direct Boot Alarms + Health Check"]
        WEB["Web: Role Pending OD-05 (Plaintext localStorage caveat)"]
    end

    subgraph Deferred["Isolated Pending Owner Decisions (DO NOT REMOVE YET)"]
        PLG["plugins/ (17,260 LOC, 25 ext imports) — OD-02"]
        AI["AI Harness / Swarm / MCP (cairn://) — OD-03"]
        ADV_TB["24h Grid / Wave / Dial (10,097 LOC) — OD-09"]
    end

    H --> T & L & J & P
    T --> ENG_PRAC & ENG_LS & ENG_SM2
    L --> ENG_PRAC & ENG_SM2
    J --> ENG_EV
    P --> ENG_EV & ENG_LS
    Core --> ROOM & ALM
    Core -.-> WEB
```

---

## 2. Contradictions Found Between Earlier AI Architecture & Actual Source Code

Inspecting actual code directly revealed concrete mismatches that Phase 2 corrects explicitly:

| Area | Earlier Proposal / Doc | Actual Source Reality (`VERIFIED FACT`) | Architectural Consequence |
|---|---|---|---|
| **Single source of truth** | Implied clean entity model | `Entities.kt:145-151` stores the **entire `AppState` inside `state_vault.fullStateJson`** alongside 12 normalized Room tables + `companion_stores` JSON store (`SanctuaryDao.kt`: `74` methods) | Cannot blindly replace Room v5; Phase 2 defines conceptual ownership rules **without** touching schema yet |
| **Plugin decoupling ease** | Suggested quick quarantine | `plugins/` (`17,260` LOC, 13 files) is imported by **`25` external files**, including `Theme.kt` and `ThemePresets.kt` | Must extract theme/appearance types **before** any future `plugins/` quarantine (`OD-02`) |
| **AI harness coupling** | Listed "20 harness imports" | `domain/harness/` + `WholeAppControlRegistry` = **`9`** external importers; broader AI classes (`CloudAiHubEngine`, `ManualAiHandoffEngine`, etc.) = **`20`**. `MainActivity.kt:126,160` parses `OpenRouterOAuthHelper.parseCallbackCode(...)` & routes to `"ai_hub"` | OAuth removal is directly coupled to `MainActivity` + `AndroidManifest.xml:49` (`android:scheme="cairn"`) |
| **SM-2 API unification** | Assumed single API | `Sm2SpacedRepetitionEngine.kt` still exposes **two** public objects: `SM2Algorithm` (`L64`) and `SpacedRepetitionEngine` (`L108`) | Must converge to 1 canonical public interface in future refactor |
| **Web typography & colors** | Earlier `DESIGN_SYSTEM_SPECIFICATION.md` flagged drift | Confirmed: `src/index.css` uses `#f6f5f2` / `#111111` / `#e4572e` and `'Plus Jakarta Sans'`; Native `Color.kt` uses `#F7F4EC` / `#302F29` / `#A5583E` and `Inter` / `Noto Serif Display` (and still contains `CairnPillarFaith` at `L257`) | Aligning Web tokens depends on `OD-05` |
| **Web persistence fragmentation** | Earlier docs emphasized one `localStorage` key | Actually uses **`5+` separate `localStorage` keys**: `cairn_unified_state_v28` (migrates `v27`), `cairn_toolkit_matrix_v1`, `cairn_toolkit_decision_v1`, `SOUND_PREF_KEY`, `cairn_ai_hub_v3`, plus timestamped `_corrupt_backup_*` keys | Any future export/sync must account for **all** keys, not just `AppStore` |
| **Self-test code size** | Prior audit stated `3,653` LOC | Actual **`5,394` LOC** across 4 files (`SelfTestEngine.kt`, `DeviceSelfTestRunner.kt`, `SelfTestSection.kt`, `FeatureTestRegistryEngine.kt`) | Larger debug-gating surface than previously estimated |
| **CI / runtime baseline** | Older docs assumed working tests | Phase 0 **`VERIFIED`**: local JDK/SDK/`adb`/emulator absent, `.git` absent, Run `#13` failed `:app:compileDebugAndroidTestKotlin`, `0` UI-driven process-death tests, `86/1,034` JVM tests read source text | **Stabilize CI & real tests before ANY large architectural rewrite** |

---

## 3. Architectural Dependencies on Unresolved Phase 1 Decisions (`OD-01`–`OD-11`)

No irreversible structural choice is locked in below:

| Unresolved Decision | Architectural Area Affected | Provisional Default Used in Phase 2 | Available Alternatives | What Cannot Be Finalized Without Approval |
|---|---|---|---|---|
| **`OD-01`** (Personal vs Public) | Onboarding, default seed, packs, manifest | Neutral defaults + 1-tap optional packs (`Faith`, `Martial Arts`, `Creative`) | Personal-only defaults / Public-only | Exact default `SeedDataFactory` & onboarding copy |
| **`OD-02`** (Plugins IDE, `17.3k` LOC) | `plugins/` package, `Theme.kt`, `Settings`, deep links | **Isolated/deferred slot** under `⋯ → Advanced Tools` (not in primary nav; **not deleted**) | Archive completely / Keep prominent | Decoupling `25` external imports; fixing vs removing `plugin://` (`N-BUG-22`) |
| **`OD-03`** (AI Harness / Swarm / MCP / OAuth) | `domain/harness/`, `MainActivity`, `AndroidManifest:49` | Single optional `Practice Coach` slot (manual prompt copy first; **zero deletion yet**) | Archive harness + remove `cairn://` / Keep isolated Lab | Removal of `cairn://auth/callback`, `OpenRouterOAuthHelper`, `AiHubV3Screen` |
| **`OD-04`** (Video delivery model) | `Resource` entity, Lesson Viewer, offline rules | User-importable video link slots + original offline text (zero fake `BigBuckBunny.mp4`!) | Curated verified external YouTube links / Self-hosted licensed video | Whether Cairn ships preloaded external URLs or bundles media |
| **`OD-05`** (Role of Web `src/`) | Dual-platform design, design-token sync, backups | Treat Native Android as **primary**; document Web as optional thin companion (**do not pause/delete without approval**) | Pause Web after porting 16 Playbooks / Full synced cross-platform app | Whether to invest in Web `Index.css` alignment, Playwright E2E, or sync backend |
| **`OD-06`** (Direction & first starter path) | `Learn → Paths`, content authoring scope | **1 complete starter path** (*Everyday English Speaking* used as worked example!) + 16 Playbook templates | Pure template-only (Dir 3) / Personal Growth OS (Dir 1) / Different first path | Actual launch curriculum authored |
| **`OD-07`** (APK Distribution) | `AndroidManifest.xml:7-8` (`USE_EXACT_ALARM`) | Keep manifest unchanged; document both permission flows | Sideload APK (`USE_EXACT_ALARM`) / Play Store (`SCHEDULE_EXACT_ALARM`) | Manifest alarm permission changes |
| **`OD-08`** (XP / Coins / Reward Store) | `Progress`, `Today`, `Settings` | Hide behind default-OFF toggle (preserve data fields) | Delete completely / Keep visible | Whether `RewardStoreModal` remains accessible |
| **`OD-09`** (Advanced Time Blocking `10k` LOC) | `Progress → Schedule` | Simple single-day timeline default + optional `"Calendar View"` toggle | Prune 24h Grid/Wave/Dial completely | Removal vs retention of `TimeBlocking*` screens |
| **`OD-10`** (`Fieldbook` & `Life Atlas`) | `Learn → Library → Notes` | Map conceptually to `Library → Notes` (no data deletion) | Keep separate optional hubs | Retiring `FieldbookSection` (`2,967` LOC) & `FieldbookModals` (`2,596` LOC) |
| **`OD-11`** (Mic self-recording) | `Guided Practice Player` | Timer + spoken prompt only (no `RECORD_AUDIO` permission) | Local-only opt-in audio self-check | Adding `RECORD_AUDIO` manifest permission |

---

## 4. Index of All 10 Phase 2 Deliverables

1. **`PHASE_2_ARCHITECTURE.md`** *(this document)* — Master blueprint, verified contradictions, unresolved decision boundaries.
2. [`INFORMATION_ARCHITECTURE.md`](INFORMATION_ARCHITECTURE.md) — Complete hierarchy, evaluation of 4 primary tabs, retention mapping, empty/first-use/returning states.
3. [`NAVIGATION_AND_ROUTE_SPECIFICATION.md`](NAVIGATION_AND_ROUTE_SPECIFICATION.md) — Complete navigation tree, canonical routes, back-stack rules, deep links, `P-02` & `N-BUG-22` resolutions.
4. [`CORE_USER_JOURNEYS.md`](CORE_USER_JOURNEYS.md) — Step-by-step specs for all **15 required user journeys**.
5. [`LEARNING_EXPERIENCE_ARCHITECTURE.md`](LEARNING_EXPERIENCE_ARCHITECTURE.md) — Entity relationships, loop critique, SM-2 rules, honest capability model, complete worked **Everyday English Speaking** example (zero fake videos).
6. [`SCREEN_SPECIFICATIONS.md`](SCREEN_SPECIFICATIONS.md) — Full specs for every primary & secondary screen (`16` screens + sheets).
7. [`CONCEPTUAL_DATA_MODEL.md`](CONCEPTUAL_DATA_MODEL.md) — `13` conceptual entities, ownership, integrity, backup, deletion, offline rules (zero schema changes).
8. [`ANDROID_WEB_ARCHITECTURE.md`](ANDROID_WEB_ARCHITECTURE.md) — Independent platform responsibilities, offline/sync model, failure handling, privacy/auth.
9. [`DESIGN_SYSTEM_SPECIFICATION.md`](DESIGN_SYSTEM_SPECIFICATION.md) — Warm Organic Editorial tokens, typography, layout, components, accessibility & responsive specs.
10. [`ARCHITECTURE_MIGRATION_CONSIDERATIONS.md`](ARCHITECTURE_MIGRATION_CONSIDERATIONS.md) — Technical comparison, preserve vs redesign table, duplicated code, security/perf/migration risks.
