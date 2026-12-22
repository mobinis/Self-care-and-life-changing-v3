# Cairn — Cross-Domain Relationship Model

**Status:** `PROPOSED` (extends existing `OBSERVED` `domain/EntityRelationEngine.kt` [`562` LOC] and `domain/RelationshipEngine.kt` [`834` LOC])  
**Core Principle:** One typed, referentially sound link graph connecting `Today`, `Plan`, `Learn`, `Vault` (Playbooks, Notes, Life Ledger, Money, Venture, People, Journal, Recordings), and `You` (Competence) **without** copying record bodies across domains.

---

## 1. Existing Foundation (`OBSERVED`)

- **`EntityRelationEngine.kt` (`562` LOC)** already handles cascade delete & `repairReferentialIntegrity(state)` for: `nodes`, `habitStacks`, `systems`, `connectedTasks`, `timeBlocks`, `connectedTimeBlocks`, `habitContracts`, `roadmapGoals`, `roadmapSteps`, `measurableTargets`, `courses`, `courseSessions`, `explorationItems`, `compoundingMetrics`, `bookResources`, `readingSessions`, `becomingPathways`, and invokes `FieldbookEngine.repairReferentialIntegrity`.
- **Current Gaps in `EntityRelationEngine.kt` (`OBSERVED`):** No cascade/repair logic for `lifeAtlasItems`/`lifeAtlasLogs`, `relationshipContacts`, `journal_entries`, `englishPracticeStudio`, `learningEcosystem`, or `videoResources` deletion; no unified typed edge table.
- **`LearningCrossDomainLink` (`OBSERVED`):** `PersonalDevelopmentCurriculumCatalog.kt` already defines `8` **acyclic** cross-domain links with educational rationales (`dom_psych` ↔ `dom_social`, `dom_comm`, `dom_habits`, `dom_critical`, `dom_emotion`).

---

## 2. Canonical Typed Relationship Vocabulary (`16` Edge Types)

Proposed unified table (`entity_links` in Room v6: `id`, `relationType`, `sourceType`, `sourceId`, `targetType`, `targetId`, `note`, `createdAtMs`, `privacyClass`):

| Relation Type | Allowed Source → Target Examples | Semantic Meaning |
|---|---|---|
| `supports_goal` | `Project`, `Task`, `HabitSystem`, `LearningPackage`, `Venture` → `Goal` | Contributes progress toward outcome |
| `scheduled_as` | `Task`, `Lesson`, `Drill`, `ContentItem`, `LifeCommitment` → `TimeBlock` | Allocated to a concrete calendar/day slot |
| `part_of` | `Task` → `Project`, `Lesson` → `Module`, `Module` → `Course`, `Deliverable` → `Offer` | Strict hierarchical containment (acyclic!) |
| `derived_from` | `Playbook`, `RecallItem`, `Task`, `Concept` → `TimestampNote`, `Note`, `JournalEntry`* | Created/promoted from source (*respects privacy!) |
| `references` | `Playbook`, `Note`, `Lesson`, `ContentItem` → `Resource`, `Concept`, `Playbook` | Cross-link without ownership |
| `practised_in` | `Concept`, `Playbook`, `Skill` → `PracticeAttempt`, `VoiceRecording`* | Linked drill or rehearsal artifact |
| `evidence_for` | `PracticeAttempt`, `TransferLog`, `TimeBlock`, `ContentItem` → `Competency` | Evidence backing `OD-08` Competence Stage (0–6) |
| `reviewed_by` | `Concept`, `EnglishCue`, `Lesson` → `RecallItem` | Spaced-repetition retention check |
| `pinned_to` | `Playbook`, `Cue` → `TodaySurface` | Active quick cue surfaced on `Today` |
| `owned_by` | `Asset`, `Document`, `FinanceAccount`, `PortfolioItem` → `Profile` / `Venture` | Explicit ownership scope (`PERSONAL` vs `BUSINESS`) |
| `observed_in` | `Concept` (e.g., bias/tactic) → `JournalEntry`*, `Scenario` | Real-life observation tag |
| `challenges` | `Note`, `PracticeAttempt`, `Evidence` → `Concept`, `Belief`, `Playbook` | Counter-evidence / update trigger (critical thinking) |
| `continues` | `PracticeAttempt`, `Session`, `JournalEntry`*, `ContentItem` → prior same-type | Longitudinal iteration chain (acyclic!) |
| `contact_for` | `Contact` → `Lead`, `ClientDelivery`, `LifeCommitment`, `Goal` | Human link (keeps personal contacts separate from client pipeline unless explicitly linked) |
| `paid_by` | `FinanceTransaction`, `FinanceCommitment` → `FinanceAccount` / `Venture` | Payment source / funding account |
| `paid_for` | `FinanceTransaction`, `FinanceCommitment` → `Offer`, `ClientDelivery`, `Asset`, `LifeCommitment`, `LearningPackage` | What cash bought or what revenue settled |

*(Asterisk `*` = subject to strict privacy inheritance in §5.)*

---

## 3. Endpoint Integrity, Delete & Archive Semantics

1. **Endpoint Integrity Validation:** Every insert/update verifies `(sourceType, sourceId)` and `(targetType, targetId)` resolve to valid non-purged rows (replaces loose untyped `linkedEntityType: String` strings!). Periodic `repairReferentialIntegrity()` reports orphaned edges read-only before pruning.
2. **Archive vs. Hard Delete:**
   - **Archive (Default for `Goal`, `Project`, `Course`, `Playbook`, `Contact`, `Venture`, `Account`):** Target row marked `archivedAtMs != null`; edges stay intact for historical context (`evidence_for`, `paid_for`, `derived_from`), hidden from active pickers.
   - **Hard Delete (Required for `JournalEntry`, `VoiceRecording`, explicit user purge):**
     - **Cascade Delete Edges:** Remove all `entity_links` touching the deleted endpoint.
     - **Nullify Optional Foreign Keys (Preserve History):** Deleting a `TimeBlock` detaches `Task.timeBlockId = null` (returns task to backlog); deleting a `Goal` detaches linked tasks/courses (never deletes the user's tasks, notes, or practice evidence!).
     - **Never Cascade-Delete Financial Ledger Rows:** Deleting a `ClientDelivery` or `Offer` must **never** delete historical `FinanceTransaction` rows (`paid_for` detaches to archived reference string snapshot).
     - **Never Leave Ghost Alarms:** Deleting a `TimeBlock` or `LifeCommitment` cancels its `AlarmReminderEntity` + updates Direct Boot mirror.

---

## 4. Cycle Rules (DAG Enforcement)

| Edge Type | Cycle Allowed? | Enforcement Rule |
|---|---|---|
| `part_of` | **NO (Strict DAG)** | DFS/ancestor check before write (`EntityRelationEngine` pattern); reject self-loops (`source == target`). |
| `continues` | **NO (Strict DAG)** | Must point to strictly earlier/prior entity (`createdAtMs` / chain check). |
| `supports_goal` | **NO (Strict DAG)** | Prevents Goal A supporting Goal B supporting Goal A loops. |
| `derived_from` | **NO (Strict DAG)** | Provenance graph cannot be circular. |
| `references`, `challenges`, `observed_in`, `practised_in`, `reviewed_by`, `contact_for` | **YES (Undirected/Cyclic OK)** | Bounded traversal depth (`maxDepth = 2`) in UI backlinks & AI context assembler. |
| `LearningCrossDomainLink` | **NO (Checked by `check_phase5_curriculum()`)** | Existing static + runtime invariant preserved. |

---

## 5. Privacy Inheritance & Search/AI Leakage Rules

Every edge carries `privacyClass = max(source.privacyClass, target.privacyClass)`:

| Class | Included Entities | Global Search | Automatic AI Context | `.cxext` Extensions |
|---|---|---|---|---|
| `PUBLIC_STRUCTURAL` | Courses, `.clx` catalog lessons, Playbook templates, Public Portfolio metadata | Visible | Allowed if user selects scope | Tag-scoped read if granted |
| `PERSONAL_STANDARD` | Tasks, Goals, TimeBlocks, Habits, Recall items, Non-sensitive Notes | Visible | Allowed if user selects scope | Only explicitly granted capabilities |
| `SENSITIVE_FINANCE` | `FinanceAccount`, `FinanceTransaction`, `FinanceCommitment`, `Lead` contact notes | **Masked / Excluded** while App/Vault Lock enabled | **Denied by default** (explicit per-request preview only) | **Never-Grant** raw ledger |
| `PRIVATE_VAULT` | `JournalEntry`, `VoiceRecording`, `identityCompass` personal answers, `Contact` private notes | **Hard-Excluded** while locked; isolated section when unlocked | **Hard-Denied** at repository boundary (`OD-03`, `OD-11`) | **Never-Grant** (`hardDeniedCapabilityPrefixes`) |

- **One-Way Promotion Safety:** If a user promotes an insight from `JournalEntry` (`PRIVATE_VAULT`) into a `Playbook` (`PERSONAL_STANDARD`), the UI asks whether to keep the `derived_from` backlink **hidden/private** (default) so the Playbook never exposes private Journal text or triggers AI context leaks!
