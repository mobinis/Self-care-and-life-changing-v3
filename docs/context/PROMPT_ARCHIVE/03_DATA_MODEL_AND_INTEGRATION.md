
# Cairn — Canonical Data Model and Cross-System Integration

**Purpose:** Specify how the product remains one coherent system instead of a group of modules with duplicated state.

---

## 1. Architectural rules

1. One canonical record and write owner per entity family.
2. Screens and domain workspaces may present different projections of the same record; they must not create local shadow records.
3. Stable IDs across the lifecycle of a record. Never use display labels as identity.
4. Explicit, typed relationships with provenance and deletion behavior.
5. Current state, activity history and evidence are different kinds of data.
6. Append-only history for meaningful events and assessments where auditability matters; current-state projections may be updated deterministically.
7. Every mutation has a clear owner, transaction boundary and error result.
8. Data migration is explicit and parity-tested; no silent reset, silent seed fallback or data deletion to repair inconsistency.
9. Privacy classification travels with records and applies to every surface that reads or derives data.
10. Essential use cases remain local/offline. Network/AI services are optional adapters.

## 2. Canonical record families

The following is the target domain model. It is a logical ownership map, not a mandate to create a Room table for every word. OpenCode should choose normalized tables and embedded value objects based on real relationships, query patterns and migration safety.

### 2.1 Life and identity

| Record family | Canonical owner | Main fields/behavior | Projections |
|---|---|---|---|
| `UserProfile` | You/Profile | stable ID, preferences, values, interests, strengths, constraints, provenance and timestamps | Today greeting, personalization, assessment |
| `LifeDomain` | Life Map / domain registry | stable key, parent, title, description, visibility, user-defined order, active/paused state | You life map, Vault Life Ledger, Learn filters |
| `LifeAssessment` | You/Assessment | domain/capability, rubric/version, answers/results, confidence, user notes, date | Life wheel, insights, goal planning |
| `Outcome` | Plan | desired change, baseline, target/definition, time horizon, owner, review history | Horizon, project, progress |
| `Value/Principle` | You/Profile | user-defined value, meaning, importance, provenance, review state | You, goal decisions, reflection prompts |
| `PersonalMilestone` | You/History | date, type, description, linked records and artifacts | Personal timeline, achievement archive |

### 2.2 Plan and execution

| Record family | Canonical owner | Main fields/behavior | Projections |
|---|---|---|---|
| `Goal` | Plan | desired outcome, domain, status, horizon, criteria, priority, review date | Today, Horizon, You |
| `Project` | Plan | objective, outcome, status, start/end, dependencies, resources, retrospective | Plan board/timeline, Venture when linked |
| `Milestone` | Plan | parent goal/project, criteria, target date, completion evidence | Horizon, project timeline |
| `PlanTask` | Plan | action, starting point, due/estimate, state, context, recurrence and completion condition | Today, Project, Search |
| `TimeBlock` | Plan | start/end/timezone, linked task/project, estimated vs actual duration, recurrence, state | Today, calendar, Insights, alarms |
| `HabitSystem` | Plan | system/routine definition, trigger, min/standard/stretch, schedule and revision history | Today, Plan |
| `HabitLog` | Plan/Activity | event date, completion/partial/skipped state, context and optional note | Today, consistency and history |
| `Review` | Plan/You | review type, period, responses, decisions, changes and references | You insights, Plan adjustments |
| `Reminder` | Notification/Alarm service | trigger, timezone, schedule, target record, permission/delivery status | Today, Plan, system notification |
| `AlarmInstance/Event` | Android alarm subsystem | scheduled/fired/dismissed/snoozed/error events, boot state and diagnostic metadata without private content | Plan, alarm health |

### 2.3 Learning and knowledge

| Record family | Canonical owner | Main fields/behavior | Projections |
|---|---|---|---|
| `Subject` | Learn | title, description, level, domain, source/provenance, visibility | Learn catalog, Search |
| `LearningBranch` | Learn | subject hierarchy and alternative paths | Curriculum map, outline |
| `LearningPackage` | Learn/content registry | `.clx` manifest, version, license, source, hashes, schema, import state | Paths, Catalog, Vault resource |
| `LearningPath` | Learn | ordered/graph curriculum, intent, prerequisites, optional/required units, user route | Today continue, Learn map |
| `LearningUnit` / `Lesson` | Learn | outcomes, content blocks, prerequisites, examples, exercises, sources, estimated duration | Lesson view, Search |
| `Concept` | Vault/Knowledge | canonical concept, explanation, definitions, source, difficulty, confidence/provenance | Learn, mind map, Search |
| `PrerequisiteEdge` | Learn graph | source concept/unit/capability → required concept/unit/capability, relation, rationale | Curriculum map, foundation checker |
| `ConceptRelation` | Vault graph | related, contrasts-with, instance-of, explains, contradicts, example-of, part-of | Concept map, related content |
| `Resource` | Vault/Resource library | type, title, author, source URL/file, date, license, reliability class, metadata | Vault, Learn, Search |
| `VideoBookmark` | Learn/Resource | resource ID, playback position and timestamp | Video player, Today resume |
| `TimestampNote` | Learn/Vault | resource ID, timestamp, note and linked concepts | Resource view, knowledge graph |
| `RecallItem` | Learn/Recall | prompt, answer/criteria, source concept/skill, schedule and review stats | Today due queue, Practice |
| `RecallAttempt` | Learn/Recall history | item ID, rating/result, date, scheduler version, optional answer | Recall history, mastery projection |
| `PracticeExercise` | Learn | exercise spec, rubric, difficulty, prompt, expected behavior, prerequisites | Lesson, scenario player |
| `PracticeAttempt` | Learn/Practice | exercise/scenario, user response/artifact, rubric snapshot, result, feedback, date | You evidence, learning history |
| `Assessment` | Learning/Assessment | assessment type, rubric/version, criteria, results, confidence and date | You competence, Learn path |

### 2.4 Competence and evidence

| Record family | Canonical owner | Main fields/behavior | Projections |
|---|---|---|---|
| `Capability` | You/Competence registry | skill/ability definition, domain, criteria, applicability and level descriptors | Skill tree, goals, learning |
| `CompetenceState` | You/Competence | current evidenced stage, confidence, last demonstrated/maintained, review date | Skill tree, dashboard |
| `EvidenceArtifact` | You/Evidence | file or structured artifact reference, source, date, privacy tier, provenance | Evidence portfolio |
| `PracticeEvidenceEvent` | You/Evidence ledger | immutable event linking attempt/application to capability and criteria | Mastery history, insights |
| `OutcomeObservation` | You/Outcomes | before/after observation, metric or narrative, method and confidence | Outcomes view, life map |
| `ActivityEvent` | Core activity ledger | event type, timestamp, actor, entity refs, source, duration if known and metadata | Timeline, dashboards, summaries |

### 2.5 Vault, life ledger and people

| Record family | Canonical owner | Main fields/behavior | Projections |
|---|---|---|---|
| `VaultItem` | Vault | type (NOTE, CONCEPT, PLAYBOOK, IDEA, LIFE_COMMITMENT, ASSET, RECORD, etc.), content, metadata, privacy, source | Vault, Search, Today pins |
| `VaultLog` | Vault/activity | use, update, completion or review of a playbook/life record | Timeline, insights |
| `Playbook` | Vault | trigger/context, rationale, preparation, steps, quick mode, mistakes, review, links | Vault, Today |
| `LifeMetricLog` | Life Ledger | metric, value/unit, date, provenance, privacy and optional note | Life domain, You trends |
| `LifeCommitment` | Life Ledger | obligation, recurrence, due date, responsible party, status and linked task | Plan Horizon, Today |
| `AssetRecord` | Life Ledger | item/asset, owner, value optional, maintenance/renewal and attachments | Vault Life Ledger |
| `JournalEntry` | Vault/Journal | encrypted body, title/tags/date, lock policy, explicit AI consent state | Journal only when unlocked |
| `Contact` | Vault/People | name, contact fields, relationship type, private notes and visibility | People workspace |
| `ContactInteraction` | Vault/People | date, kind, note, linked follow-up, provenance | People, Plan task |

### 2.6 Finance and venture

| Record family | Canonical owner | Main fields/behavior | Projections |
|---|---|---|---|
| `FinanceAccount` | Vault/Money | scope PERSONAL/BUSINESS, currencyCode, account type, opening/current balance policy | Money overview |
| `FinanceTransaction` | Vault/Money | amount in minor units, currencyCode, direction, category, date, account, transfer linkage, state | Cash flow, budget, search |
| `FinanceCommitment` | Vault/Money | expected/committed/paid/received obligation, due date, currency and scope | Today due card, runway |
| `BudgetCap` | Vault/Money | period, category, scope, currency, limit and actual calculation | Budget vs actual |
| `FxRate` | Vault/Money | pair, rate, provider/source, timestamp, user override and stale status | Optional normalized comparison only |
| `Venture` | Vault/Venture | type, hypothesis, status, owner, goal/project links and milestones | Venture workspace |
| `OpportunityEvidence` | Vault/Venture | customer/problem evidence, source, confidence, date and caveats | Opportunity view |
| `Lead` | Vault/Venture | contact/link (explicit), source, stage, consent/provenance and next action | Venture pipeline |
| `Offer` | Vault/Venture | offer definition, scope, price/currency, terms, version and status | Venture, Money |
| `ClientDelivery` | Vault/Venture | deliverables, milestones, tasks, due dates, acceptance and linked transactions | Venture, Plan |
| `PortfolioItem` | Vault/Venture/Portfolio | work artifact, role, status, source, public/private state and links | Portfolio, You |
| `ContentItem` | Vault/Venture/Content | IDEA → SCRIPT → EDIT → REVIEW → SCHEDULED → PUBLISHED → RETRO; optional metrics with provenance | Content pipeline, Plan, Portfolio |

### 2.7 Security, backup and system records

| Record family | Canonical owner | Main fields/behavior | Projections |
|---|---|---|---|
| `PrivacyPolicyGrant` | Core security | subject/action/data tier, consent scope, granted/revoked date | You privacy controls, AI policy |
| `AIConfiguration` | Core AI Gateway | provider, encrypted credential reference, model/capability and permissions | You AI settings |
| `BackupManifest` | Core backup | format/schema version, item counts, checksums, timestamps and encryption metadata | Backup/restore UI |
| `MigrationRun` | Core migration | source/target version, steps, checks, status and recoverability | diagnostics/recovery |
| `SearchDocument` | Core search projection | canonical record ID, permitted indexed text, type, privacy and version | Search only; never source of truth |

---

## 3. Existing repository 18-family reconciliation

The repository's `CANONICAL_DATA_OWNERSHIP.md` identifies 18 record families. Keep this reconciliation table and verify actual live code before migration:

| # | Current family in repository | Target canonical owner | Important cleanup |
|---:|---|---|---|
| 1 | Tasks (`connectedTasks`, unscheduled `timeBlocks`) | `PlanTask` | Resolve duplicate task/time-block semantics; a time block is not another task |
| 2 | Goals/milestones/projects (`connectedGoals`, `roadmapGoals`, `futureHorizonPlans`) | `Goal`, `Project`, `Milestone` | Merge three overlapping goal lists; preserve IDs and hierarchy |
| 3 | Time blocks/actual time (`timeBlocks`, `connectedTimeBlocks`, `time_blocks`, active timer) | `TimeBlock` | One owner; preserve estimated vs actual time |
| 4 | Habits/life systems (`nodes`, stacks, systems, contracts, routines) | `HabitSystem`, `HabitLog` | Separate skills/categories from habits; stop JSON-only shadow store |
| 5 | Learning paths/courses/lessons (courses, becoming, English, ecosystem) | `LearningPackage`, `LearningPath`, `LearningUnitProgress` | Unify under shared learning engine; preserve English as its own path |
| 6 | Exercises/scenarios/attempts | `PracticeExercise`, `PracticeAttempt` | One attempt history and immutable rubric snapshot |
| 7 | Recall/SM-2 | `RecallItem`, `RecallAttempt`, one `Sm2Scheduler` | Remove duplicate APIs and queues |
| 8 | Competencies/mastery/evidence/XP | `Capability`, `CompetenceState`, `PracticeEvidenceEvent` | Separate XP, activity and competence; no XP mastery inference |
| 9 | Resources/videos/bookmarks/timestamp notes | `Resource`, `VideoBookmark`, `TimestampNote` | One metadata owner; remove fake MP4 seeds |
| 10 | Concepts/notes/playbooks/Fieldbook/MindMap | `VaultItem`, `Playbook`, `Concept` | Merge content and relations; do not create parallel stores |
| 11 | Journal/reflection/weekly reviews/urges | `JournalEntry`, `Review`, approved activity types | Enforce encryption, privacy and AI isolation |
| 12 | Contacts/relationships | `Contact`, `ContactInteraction` | Distinguish human contacts from entity relationship engine |
| 13 | Life Atlas assets/trackers/commitments | `AssetRecord`, `LifeCommitment`, `LifeMetricLog` | Preserve all useful realms/blueprints and connect to Plan |
| 14 | Self-profile/identityCompass/settings | `UserProfile`, DataStore UI preferences | One user profile owner; DataStore not a profile shadow |
| 15 | Venture/opportunities/leads/offers/delivery/portfolio | `Venture` family | Audit discrepancy between repository docs and actual implementation |
| 16 | Income/expenses/accounts/commitments/budgets | `Finance*` family | Audit discrepancy; BDT/multi-currency and personal/business separation |
| 17 | Content production | `ContentItem` | Implement a real pipeline if missing; do not fake it with generic tasks |
| 18 | Reminders/alarms | `Reminder`, `AlarmInstance`, `AlarmEvent` | One owner plus minimal Direct Boot mirror required by Android |

---

## 4. Typed relationships

Use an explicit typed relation table/graph (or equivalent well-normalized design) for links across modules. Each relationship needs:

- stable relationship ID;
- source entity type and ID;
- target entity type and ID;
- relationship type;
- provenance/source module;
- created/updated timestamp;
- optional context/strength where meaningful;
- privacy compatibility and access policy;
- deletion behavior (RESTRICT, CASCADE, DETACH, ARCHIVE) chosen by relation type.

Useful relation types include:

- `BELONGS_TO_DOMAIN`.
- `SUPPORTS_OUTCOME`.
- `CONTRIBUTES_TO_GOAL`.
- `HAS_PROJECT` / `HAS_MILESTONE` / `HAS_TASK`.
- `REQUIRES_CAPABILITY`.
- `DEVELOPS_CAPABILITY`.
- `HAS_PREREQUISITE`.
- `EXPLAINS_CONCEPT` / `RELATED_TO` / `CONTRASTS_WITH` / `EXAMPLE_OF` / `PART_OF`.
- `HAS_LESSON` / `HAS_EXERCISE` / `HAS_PRACTICE_ATTEMPT`.
- `USES_RESOURCE` / `HAS_TIMESTAMP_NOTE`.
- `APPLIED_IN`.
- `SUPPORTED_BY_EVIDENCE`.
- `ASSESSED_BY`.
- `RECORDED_IN_ACTIVITY`.
- `REFLECTED_IN` (must respect Journal privacy boundary).
- `SCHEDULED_AS`.
- `PINNED_AS_PLAYBOOK`.
- `LINKED_TO_VENTURE` / `LINKED_TO_FINANCE` / `LINKED_TO_PERSON` (explicit consent/linking for private People data).

General knowledge graphs can contain cycles. Prerequisite dependencies must form a DAG; validate cycles and make invalid paths unimportable or repairable with an explicit report.

## 5. Event ledger vs current state vs evidence

Do not conflate these:

- **Current state:** current title, due date, status, selected path, active goal, current competence projection.
- **Activity event:** an action happened (`LessonCompleted`, `TaskCompleted`, `PracticeCompleted`, `ResourceSaved`, `ReflectionCreated`).
- **Evidence:** an artifact, observation, result or assessment that supports a claim about knowledge or capability.

Example: completing a lesson is an activity event. A teach-back passed against criteria is an assessment. A recording/document is an evidence artifact. One must not automatically imply the others.

Suggested event catalog:

- `CaptureCreated`, `CaptureClassified`, `CaptureLinked`, `CaptureArchived`.
- `GoalCreated`, `GoalReviewed`, `GoalMilestoneReached`, `GoalDeferred`, `GoalCompleted`.
- `TaskCompleted`, `TaskPartiallyCompleted`, `TaskDeferred`, `TaskBlocked`, `TaskDiscarded`.
- `TimeBlockStarted`, `TimeBlockCompleted`, `TimeBlockRescheduled`, `TimeLogged`.
- `RoutineCompleted`, `RoutinePartial`, `RoutinePaused`.
- `LearningPathStarted`, `LessonStarted`, `LessonCompleted`, `ConceptEncountered`, `ConceptAssessed`.
- `PracticeCompleted`, `PracticeAttemptSubmitted`, `RecallReviewed`.
- `SkillAssessed`, `EvidenceAdded`, `CapabilityApplied`, `CapabilityMaintained`.
- `ResourceSaved`, `ResourceAnnotated`, `TimestampNoteCreated`.
- `JournalEntryCreated` (event metadata only; never include journal body in event payload).
- `ReflectionCreated`, `ReviewCompleted`.
- `ProjectUpdated`, `ProjectMilestoneReached`, `ProjectRetrospectiveCreated`.
- `FinanceTransactionRecorded`, `FinanceCommitmentUpdated` (amounts must be privacy-filtered in general events/logs).
- `VentureStageChanged`, `OpportunityEvidenceAdded`, `ClientDeliveryUpdated`.

Events must be idempotent where re-delivery is possible. Projection rebuilds must not double-count time, money, XP, habits or milestones.

## 6. Money invariants

- Every amount has an explicit ISO currency code and minor-unit representation.
- Never add or compare currencies without an explicit conversion using a dated, sourced FX rate.
- Preserve source amount and source currency even when displaying normalized totals.
- Distinguish received from expected; paid from committed; gross from profit; cash from net worth; revenue from cash flow; personal from business.
- Account-to-account transfers must not be double-counted as income/expense.
- Deleting or archiving a delivery/client record must not silently delete financial transactions.
- Corrections should be reversible/auditable.
- Default currency may be BDT but must remain configurable.
- Lock and privacy controls must mask balances/notes in previews and notifications.

## 7. Privacy classes and access matrix

Suggested privacy classes:

| Tier | Examples | Default search | Default AI context | Notification preview |
|---|---|---|---|---|
| `GENERAL` | Learning lesson, generic task, public resource | Included | Only when task-relevant | Normal |
| `PERSONAL` | Personal goals, ordinary notes, activity | Included when enabled | Explicitly scoped | Minimal/context-safe |
| `PRIVATE_VAULT` | Journal, sensitive reflection, personal attachments | Excluded while locked; explicitly selectable when unlocked | Never automatic; per-request consent | Never content-bearing by default |
| `SENSITIVE_FINANCE` | Accounts, balances, transactions, debts | Masked/filtered; only authorized views | Never automatic | No amount/details by default |
| `PRIVATE_PEOPLE` | Contact details and interaction notes | Only in People context/authorized search | Never automatic | No names/details by default |
| `RECORDING` | Voice recordings and transcripts | Excluded by default | No automatic read; explicit consent | No transcript/content |
| `SECURITY_SECRET` | Credentials, recovery tokens, key material | Never indexed | Never | Never |

The policy must be enforced in repositories and queries, not merely by hiding a screen. Search snippets, suggestions, widget data, logs, crash reports, backups and AI context all require the same classification.

## 8. State ownership and migration invariants

- Room schema version and serialized `AppState.v` are different version systems; document each.
- One authoritative owner per record family; legacy stores may be read-only during migration only.
- Do not keep a normalized Room row and a separately mutable JSON copy as equal authorities.
- Keep a recoverable legacy snapshot only for a defined migration period and only if encrypted and protected.
- Do not silently generate seeded default records when persisted data is corrupt or locked.
- Explicit Recovery UI distinguishes missing, locked, corrupt, incompatible and recoverable data.
- Relationship repairs report every dropped/detached edge and preserve underlying user records.
- DataStore can contain theme, density, onboarding completion and quick UI preferences; do not store duplicate goals, learning progress, journals or financial rows there.

## 9. `.clx` learning package contract

A `.clx` package is a versioned ZIP/JSON/content archive for non-executable learning content.

It may include:
- manifest, package ID/version, author, license, date, source/references;
- subject/branch/path/lesson definitions;
- prerequisites and concept relationships;
- text, diagrams, examples and exercise definitions;
- resources or links with checksums/metadata;
- assessment rubrics and recall prompts;
- content compatibility and migration declarations.

It must not include executable scripts, arbitrary code, app permissions or plugin behavior. Validate ZIP path entries, archive size, expanded size, schema, links, media type, duplicate IDs and prerequisite cycles. Import preview shows added/changed/removed content. Preserve user notes, progress, attempts and evidence during re-import.

If an optional `.cxext` declarative extension format is ever separately approved, it must have an independent parser/runtime, strict quotas and permissions; never merge it with `.clx` or create a legacy-style general-purpose plugin IDE by default.

## 10. Backup and restore contract

- Versioned backup manifest.
- Integrity checksums and encryption policy.
- Transparent included/excluded categories (especially Journal and Recordings).
- Preserve stable IDs, relations, timestamps, provenance and attachment links.
- Validate before restore.
- Restore to a staging area or new profile where feasible; do not overwrite the only copy on failure.
- Report success/failure by data family and attachment set.
- Test export/import across upgrades and fresh installations.
- Keep Android Keystore key management limitations explicit: user must understand if a backup is device-bound or portable and what recovery secret/credential is needed.

## 11. Repository ownership rules

- `Plan` owns goals, projects, tasks, milestones, time blocks, habits and reviews.
- `Learn` owns subjects, curriculum, lessons, exercises, practice attempts and recall schedule/history.
- `Vault` owns notes, concepts, resources, playbooks, Life Ledger, Journal, People, Money and Venture canonical content/records.
- `You` owns user profile, life assessments, capability definitions/projections, competence state, evidence portfolio and insights configuration.
- Core services own shared search, event ledger, relationships, privacy/security, backup, notifications and optional AI gateway.
- `Today` owns no separate copies of tasks/lessons/routines; it reads and commands shared records.

If a module needs information from another module, use a typed repository/use-case interface or event projection; do not import its internal database state or duplicate models casually.
