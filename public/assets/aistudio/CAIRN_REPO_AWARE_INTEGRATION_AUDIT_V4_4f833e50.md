# Cairn Repository-Aware Integration Audit — V4

**Repository:** `mobinis/Self-care-and-life-changing-v3` · **Branch:** `main` · **Inspected commit:** `ca9a0d7f66df2042792bcc55dda8858f04772f06` · **Commit date:** 2026-12-22 11:28:27 UTC · **Inspection date:** 2026-12-22  
**App identity:** `io.github.mobinis.cairn` · **Primary product:** Native Android (Kotlin/Jetpack Compose) · **Companion:** React/TypeScript/Vite in `src/`  
**Audit type:** Remote repository inspection only. No app files changed; no build, tests, emulator or device run.

## 0. Evidence labels and authority

Use these labels precisely: **Observed** = present in inspected source/docs; **Approved** = recorded permanent product decision; **Proposed** = documented future architecture not implemented; **Unverified** = code presence does not prove runtime behaviour; **Gap** = missing capability proven after inspecting all likely sources.

Authority order: `AGENTS.md`, `docs/governance/*`, current `docs/product/phase_2_5/*`; historical `docs/redesign/*` is superseded where conflicting and must not be treated as current instruction. The agent must re-read the current checkout because `main` can move.

## 1. Executive finding

Cairn is not an empty app. It already contains a substantial personal-development learning ecosystem, psychology utilities, learning progression, communication/English practice, behaviour and habit systems, body/wellbeing functionality, time blocking, journal/reflection, Fieldbook, Life Atlas, mind maps, skill evidence and cross-hub planning. The latest inspected commit itself adds a native Personal Development Learning Ecosystem.

The earlier briefs failed because they treated existing functionality as missing, added broad feature lists without mapping current owners, and did not define how records and workflows coexist. The correct task is **integration, completion, consolidation and content expansion**, not a greenfield build.

Cairn must not become a second app hidden inside itself. Every new capability must use or deliberately extend canonical app-wide learning, task/planning, goal/project, reminder, knowledge, reflection, evidence, relation and persistence services. Duplicate stores and duplicate engines are unacceptable unless the existing code audit proves a clear reason and an approved migration plan exists.

## 2. Current application baseline

### 2.1 Platform and engineering

`AGENTS.md` identifies Native Android as primary. Native uses Kotlin 2.0.21, AGP 8.7.3, JDK 17, SDK 36, min SDK 26, Jetpack Compose/Material 3 and Navigation Compose 2.8.4. Persistence/security include Room 2.6.1, DataStore, WorkManager, Android Keystore encryption, PIN/biometric protection, encrypted `.scb` backup and Direct Boot alarm infrastructure. Tests include JUnit4, coroutine tests, Room-testing, Robolectric and Android Lint.

The `src/` React/TypeScript/Vite companion is not security- or feature-equivalent to Native. Approved decision `OD-05` says Android first and freezes Web feature expansion unless the owner later changes the decision. Do not implement every feature twice or falsely promise parity.

### 2.2 Current navigation (observed)

`SanctuaryRoute` in `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt` currently has 12 route IDs: `TODAY`, `TIME_BLOCK`, `GROWTH`, `INSIGHTS`, `REFLECT`, `URGE`, `SETTINGS`, `REMINDERS`, `AI_HUB`, `PLUGINS`, `PLUGIN_EDITOR`, `PLUGIN_DETAIL`.

`GrowthHub` currently has 14 hubs: `DOMAINS`, `SYSTEMS`, `THINGS_LEARNED`, `ROADMAP`, `MINDMAP`, `BODY`, `STUDIO`, `LAB`, `RECALL`, `LIBRARY`, `EXPLORATION`, `COMPOUNDING`, `VIRTUES`, `LIFE_ATLAS`.

Large existing UI files include `GrowthScreen.kt`, `TodayScreen.kt`, `InsightsScreen.kt`, `ReflectScreen.kt`, multiple `TimeBlocking*.kt`, `Fieldbook*`, `LifeAtlas*`, plus dedicated learning, English and wellbeing screens. Avoid adding new logic to existing monoliths without a deliberate extraction design.

### 2.3 Existing UI / ViewModel entry points

Observed Native screens/components include:
- `TodayScreen.kt`, `TodayModals.kt`, `TimeBlockingScreen.kt` and `TimeBlockingAlmanacViews.kt`, `TimeBlockingUnifiedAndHorizon.kt`, `TimeBlockingReviewAndWeek.kt`, `TimeBlockingModals.kt`;
- `GrowthScreen.kt`, `GrowthHubBodyAndMindMap.kt`, `MindMapSection.kt`, `RoadmapHubOverhaul.kt`, `LifeSystemsSection.kt`, `FeynmanRecallSection.kt`, `ProgressionLabOverhaul.kt`, `BecomingStudioSection.kt`;
- `PersonalDevelopmentEcosystemScreen.kt`, `PersonalDevelopmentPracticeViews.kt`, `EnglishPracticeStudioScreen.kt`, `EnglishPracticeStudioPracticeViews.kt`;
- `ReflectScreen.kt`, `UrgeSurfingScreen.kt`, `InsightsScreen.kt`, `FieldbookSection.kt`, `FieldbookModals.kt`, `LifeAtlasSection.kt`, `LifeAtlasWorkspaceModals.kt`;
- shared `AppShellChrome.kt`, `CairnDesignKit.kt`, `CairnIcons.kt`, `GlobalModals.kt`, `LifeToolkitModal.kt` and other shared widgets;
- segmented ViewModel files such as `SanctuaryViewModelPersonalDev.kt`, `SanctuaryViewModelEnglishStudio.kt`, `SanctuaryViewModelFieldbook.kt`, `SanctuaryViewModelLifeAtlas.kt`, `SanctuaryViewModelGrowth.kt`, `SanctuaryViewModelTimeBlocking.kt`.

These are starting points, not a complete call graph. The coding agent must trace all routes, state flows, write functions, importers, tests and dependencies.

## 3. Existing learning and personal-development system

### 3.1 Existing six-domain catalog

`PersonalDevelopmentCurriculumCatalog.kt` includes:

| ID | Existing title | Existing scope |
|---|---|---|
| `dom_psych` | Self-Understanding & Human Psychology | Situation/context, interpretation, attention, memory, cognitive shortcuts and evidence limits |
| `dom_social` | Human Behaviour & Social Dynamics | Needs, incentives, trust, norms, negotiation and autonomy protection |
| `dom_comm` | Communication & Interpersonal Mastery | Listening, assertiveness, boundaries, disagreement and clarity |
| `dom_habits` | Habits, Behaviour Change & Self-Management | Habit loops, environment design, task initiation and setback recovery |
| `dom_critical` | Critical Thinking & Decision-Making | Evidence, causation, fallacies, uncertainty and trade-offs |
| `dom_emotion` | Emotional Skills & Personal Wellbeing | Emotion vocabulary, pause/response, self-compassion, rest and support |

The catalog already defines pathways, stages, modules, lessons, competencies, objectives, explanations, examples, misconceptions, epistemic tags, exercises, scenarios, applied challenges, recall and cross-domain links.

### 3.2 Existing progression engine

`PersonalDevelopmentEcosystemEngine.kt` already handles state sanitisation/invariants, prerequisites, lesson exploration, exercise submission and retry, multi-turn scenario progression, applied challenge logs, review queue, preferred domains, daily review cap, optional Journal-to-Practice suggestions, evidence-stage snapshots, recommendations and practice-block scheduling.

It has important integrity rules: opening a lesson is not practice/mastery; private reflection is not scored or leaked into recommendations; Journal-to-Practice is opt-in and dismissible. `PersonalDevelopmentEcosystemScreen.kt` already exposes Domains/Path/Lesson/Scenarios/Review. `PersonalDevelopmentPracticeViews.kt` renders pathway stages, lesson states and exercises. `SanctuaryViewModelPersonalDev.kt` exposes the related operations.

**Do not build:** another psychology course player, exercise/scenario engine, spaced-review queue, evidence score or journal bridge. Audit exact gaps, then extend the current system.

### 3.3 Existing psychology helpers — not necessarily a full self-model

`SelfCarePsychologyEngine.kt` has `EmotionalWeather`, `SelfCompassionDraft`, `BoundaryScript`, `PocketWinItem`, life-ecosystem graph types and helper functions such as weather resolution, self-compassion letter construction, pocket-win collection and graph computation. This is useful but does not prove that a full self-understanding profile exists.

`AppState.identityCompass` is an optional `JsonObject?`. Audit its exact schema, consumers, validation, UI, tests and persistence before treating it as a complete profile or replacing it.

A real self-model still needs an evidence-aware review of values, identity narratives, roles, needs, interests, strengths, constraints, preferences, motives, observed patterns and changes over time. It must separate self-report, observed examples, interpretation, hypotheses and external feedback. No fixed personality or clinical labels.

## 4. Other existing capabilities that must cohabit

### 4.1 Planning and connected execution

`RelationshipEngine` is substantially a task/goal/time-block interconnection engine: it defines transformation-domain seeds and conversions involving connected tasks, goals and time blocks. It includes taxonomy labels such as career/earning, financial capability, values/life direction, social confidence/relationships, body, nutrition and sleep. These taxonomy seeds do not prove complete curricula or customer/business workflows.

Current models also include Roadmap goals/steps, connected goals/tasks/blocks, future plans/horizon, TimeBlockTask, reminders and LifeSystem records. There may be multiple overlapping representations. The next design must discover the canonical write owner for each record before adding another.

### 4.2 Body and wellbeing

Existing code includes workout sessions/templates/exercises, nutrition/wellness, sleep/circadian engines, urge surfing, breathing/reset helpers and body-related Growth screens. The new design must identify which records are authoritative and connect learning/education to the actual existing body trackers. Do not add a second workout, sleep, nutrition or habit tracker.

### 4.3 Fieldbook and Life Atlas

Fieldbook is a structured practical guide/playbook system with guide patterns such as `MAKE_DO`, `REMEMBER`, `DECIDE`, `PRACTISE`, `FIX`, step rehearsal and real-world use logs.

Life Atlas defines 12 realms: Body & Vitals; Money & Assets; Home & Upkeep; Docs & Admin; People & Family; Work & Craft; Skills & Mastery; Knowledge & Ideas; Gear & Inventory; Food & Fuel; Media & Culture; Mind & Stillness. It supports counter, metric, checklist/cadence, due/renewal, mastery, collection and budget-cap trackers.

Approved `OD-10` calls for merging Fieldbook and Life Atlas into a cohesive Vault while preserving playbook rehearsal and life-record/cadence functionality. This is not permission to flatten both into one generic Notes list.

### 4.4 Communication and English

English Practice Studio exists separately from general communication learning. Preserve the distinction: English Studio measures language-specific skills; interpersonal communication measures listening, clarity, boundaries, disagreement, negotiation and relationship skills. They can cross-link, but must not merge their scores.

### 4.5 Learning/review/library overlap

Current models include course/course sessions, video/book resources, learned items, `LearningEcosystemState.reviewQueue`, Feynman recall and spaced repetition. `MindMapEngine` and skill mastery systems also exist. The new design must choose one canonical scheduler, one evidence contract and one resource/knowledge ownership pattern, with adapters for legacy records—not separate queues and skill trees per feature.

## 5. Persistence and migration facts

`native/.../data/AppDatabase.kt` declares Room schema version **5** and 13 entities: `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries`, `friction_logs`, `state_vault`, `alarm_instances`, `alarm_events`, `companion_stores`, `ecosystem_feed`.

`Models.kt` declares serializable `AppState` with `v = 23` by default. **Room v5 and AppState v23 are separate version systems.** `SanctuaryRepository.kt` serializes and encrypts the full `AppState` into `state_vault.fullStateJson` while mirroring selected records into Room tables and using `companion_stores` for some systems. Governance flags this as a dual-representation / split-brain risk; normalised Room v6 is proposed but gated.

`AppState` already contains numerous structures, including nodes/events/journal/reminders; routines/habit stacks/low-energy preferences; roadmaps, targets and activities; workout/reading/screen-time records; relationship contacts; connected domains/goals/tasks/time blocks; future horizon and time-blocking state; video/book resources; learned items/recall; identityCompass/userSettings JSON; Life Atlas items/logs; courses/sessions; Becoming data; Fieldbook guides/collections/use logs/preferences; English Studio state; Personal Development Learning Ecosystem state; AI session backup and ecosystem history.

**Never assume** a new Room table, AppState field, companion-store key or DataStore preference is safe just because it is easy to add. Trace the record owner, all write paths, all consumers, migration, backup/restore, encryption, stable ID, history and tests first. No schema v6 change before `TD-01` and `P3-GATE-04` are satisfied.

## 6. Main integration risks / likely gaps to prove

| ID | Risk or likely gap | Required investigation and outcome |
|---|---|---|
| IA-01 | Current 12 routes + 14 hubs fragment discovery. | Map every route/hub and deep link to target home; no feature/data orphan. |
| IA-02 | Six first-party learning domains do not yet equal all requested life domains. | Audit lesson counts/depth/source/exercises/scenarios per competency; expand packs, not player. |
| IA-03 | Self-understanding may be partial. | Trace identityCompass; specify provenance-aware profile only if a complete live path is absent. |
| IA-04 | Domain taxonomy and curriculum are different things. | Bridge RelationshipEngine seeds and learning catalog; do not treat labels as features. |
| IA-05 | Relationship contacts, planning links and relationship education may be separate. | Keep contact records, relational learning and task planning distinct but explicitly linkable. |
| IA-06 | Money is scattered across Life Atlas/domain seeds. | Prove whether true personal cash-flow and business venture workflows exist; budget-cap tracker is not a ledger. |
| IA-07 | Business execution may be absent or fragmented. | Inspect CRM-like models, client tracking, offers, portfolio, delivery and finances before introducing new entities. |
| IA-08 | Task/goal/project representations overlap. | Select canonical owner + adapters; no duplicate task/project store. |
| IA-09 | Recall and competence systems overlap. | Reconcile LearnedItems, Personal Dev queue, SM-2, Feynman and SkillMasteryLedger. |
| IA-10 | Knowledge/resource systems are split. | Link Fieldbook, Life Atlas, Library, resource/video/book/course, learned items and notes without copying. |
| IA-11 | Sensitive reflection/privacy risk. | Validate locks/encryption/search/AI boundaries and opt-in bridges with tests. |
| IA-12 | AI/plugin stacks are extensive and slated for replacement. | Follow OD-02/OD-03 stage gates; don't add another agent or plugin layer. |
| IA-13 | Room/JSON/companion-store dual representation can drift. | Inventory writes and conflicts; require golden fixture and migration proof. |
| IA-14 | Native and Web are materially different. | Android-first; port only selected unique assets under approved scope. |
| IA-15 | Large screens/ViewModels raise regression risk. | Modularise by bounded responsibility; don't extend monoliths. |
| IA-16 | Progress may reward activity rather than real capability. | Evidence stages must require recall, practice, application and retention. |
| IA-17 | Curriculum credibility requires provenance. | Every claim gets evidence class, sources, limitations and review date where needed. |
| IA-18 | Low-energy mode must cross domains. | Reuse LifeSystem Min/Std/Stretch/fallback everywhere. |
| IA-19 | User wants multiple active and customisable pillars. | Support concurrent paths and custom taxonomy; don't force one linear course. |
| IA-20 | Extensibility may recreate sprawl. | Distinguish safe `.clx` content from bounded `.cxext` extensions. |

## 7. Proposed target navigation — not current implementation

Phase 2.5 proposes five destinations:

- **Today:** next action, active block, essentials, small recall preview, pinned cues, optional check-in.
- **Plan:** day/week/horizon, projects, tasks, dependencies, time blocks and missed-plan recovery.
- **Learn:** multiple learning paths, personal-development curriculum, universal `.clx` courses, resources, practice, English Studio, recall and skill outline/mind map.
- **Vault:** Fieldbook Playbooks, Notes/Concepts, Life Ledger (Life Atlas), private Journal and later private Voice archive.
- **You:** self-understanding profile, competence/evidence, insights, future Studio/Extensions and AI Gateway, privacy/backups/settings.

A global capture action and unified search are proposed. This is not the current shell. The next spec must preserve and map every current route/hub before any navigation migration.

### Current-to-target mapping to verify

| Current route/hub | Proposed target | Preservation rule |
|---|---|---|
| TODAY | Today | Daily projection; no duplicate task store. |
| TIME_BLOCK | Plan | Preserve existing time-block and alarm engine. |
| GROWTH / DOMAINS | Learn, with personal priorities in You | Reuse current domain catalog. |
| SYSTEMS | Today/Plan/Learn | Shared Min/Std/Stretch system. |
| THINGS_LEARNED | Learn/Vault | Link recallable items to concepts. |
| ROADMAP | Plan/You | One goal/project owner. |
| MINDMAP | Learn | Outline default, optional visual graph over same data. |
| BODY | Learn/Today/Vault | Existing body tracking stays canonical. |
| STUDIO | You/Studio | Future OD-02 destination; preserve legacy data. |
| LAB | Learn/You | Reuse evidence and experiment systems. |
| RECALL | Learn/Today | Single review scheduler. |
| LIBRARY | Learn/Vault | Resources in Learn; saved knowledge in Vault. |
| EXPLORATION | Plan/Vault | Separate someday ideas from committed tasks. |
| COMPOUNDING | You | Derive insights, no fake life score. |
| VIRTUES | Learn/Vault/You | Optional values work, no imposed morality. |
| LIFE_ATLAS | Vault/Life Ledger | Preserve 12 realms and histories. |
| REFLECT | Vault/Journal | Preserve lock, encryption, folders and links. |
| URGE | Today quick action / Vault utility | Keep fast access to reset tools. |
| INSIGHTS | You/Insights | Derive from canonical data; show uncertainty. |
| REMINDERS | Header/Plan | One alarm/reminder authority. |
| SETTINGS | You/Settings | Preserve security/accessibility controls. |
| AI_HUB | You/AI Gateway (future) | Follow OD-03; no new AI stack. |
| PLUGINS/EDITOR/DETAIL | You/Studio (future) | Follow OD-02; preserve data during replacement. |
| English Studio | Learn/Speaking | Keep language and interpersonal scores separate. |
| Fieldbook | Vault/Playbooks | Preserve guide steps, rehearsal and use logs. |
| Life Atlas | Vault/Life Ledger | Preserve trackers, cadence and record history. |

## 8. Required integration decisions

Before implementation, answer with source evidence:
1. Who owns each task, goal, project, block, reminder, habit and progress event?
2. Who owns learning content, learning progress, practice attempts, review scheduling and competencies?
3. How do Fieldbook/Library/Life Atlas/Journal/resources fit Vault without flattening distinct object types?
4. How do self-profile observations connect to learning and action without converting private reflection into objective fact?
5. How do general communication and English practice cross-link without conflating skill measures?
6. How do relationships contacts, relationship learning and business prospects remain separate?
7. How will venture and finance records connect to Plan and You without duplicate tasks or unbalanced ledgers?
8. How are sensitive data privacy labels propagated through search, AI, backup and export?
9. What is the canonical content package/runtime path for new topics and custom domains?
10. What is allowed under current governance and which stages require explicit approval?

## 9. Product and safety boundaries

- Mental wellbeing content is educational and non-clinical; no diagnosis/treatment/cure claims, no impersonated therapy and no crisis-detection guarantee.
- Psychology/personality content must distinguish research, theory, debate, practical framework and reflection; no rigid user labels or unsupported mental-state inference.
- Manipulation topics are for recognition, resistance, consent and autonomy protection; do not teach coercive exploitation, stalking, deception or abuse.
- Voice metrics may describe objective signal properties; never infer confidence, honesty, intelligence, charisma or mental state.
- Journal and recordings are private by default; AI cannot silently read or upload them.
- AI-generated content is visibly marked as draft and requires verification; no fabricated sources.
- Financial features distinguish revenue from profit, expected from received, expense from committed, cash from net worth, and BDT from foreign currency. No payment credentials or automatic brokerage execution.

## 10. Source index the coding agent must re-read

### Governance and quality
`AGENTS.md`; `docs/governance/CAIRN_MASTER_CONTEXT.md`; `CURRENT_PROJECT_STATE.md`; `DECISION_REGISTER.md`; `PRODUCT_ROADMAP.md`; `ENGINEERING_LESSONS.md`; `VERIFICATION_LEDGER.md`; `docs/quality/BUG_REGISTER.md`; test gaps and inventory/traceability docs.

### Product design
`docs/product/EXISTING_PRODUCT_AUDIT.md`; `FEATURE_DECISION_REGISTER.md`; `CONCEPTUAL_DATA_MODEL.md`; `INFORMATION_ARCHITECTURE.md`; `CORE_USER_JOURNEYS.md`; `LEARNING_ENGINE_SPECIFICATION.md`; `LEARNING_EXPERIENCE_ARCHITECTURE.md`; `SCREEN_SPECIFICATIONS.md`; `ANDROID_WEB_ARCHITECTURE.md`; and current `docs/product/phase_2_5/*` including Approved Product Constitution, Target Product and Navigation Architecture, Planning/Knowledge/Reflection Architecture, Universal Learning Experience Spec, Product Scope, Data Privacy/Security/Migration Plan, Android Target Architecture and Implementation Roadmap.

### Source starting points
`SanctuaryViewModel.kt`; `SanctuaryViewModelPersonalDev.kt`; `SanctuaryViewModelGrowth.kt`; `SanctuaryViewModelTimeBlocking.kt`; `SanctuaryViewModelFieldbook.kt`; `SanctuaryViewModelLifeAtlas.kt`; `Models.kt`; `PersonalDevelopmentCurriculumCatalog.kt`; `PersonalDevelopmentEcosystemEngine.kt`; `SelfCarePsychologyEngine.kt`; `RelationshipEngine.kt`; `SkillMasteryLedgerEngine.kt`; `CrossHubSynergyEngine.kt`; `FieldbookEngine.kt`; `LifeAtlasEngine.kt`; `AppDatabase.kt`; `Entities.kt`; `SanctuaryDao.kt`; `SanctuaryRepository.kt`; `PersonalDevelopmentEcosystemScreen.kt`; `PersonalDevelopmentPracticeViews.kt`.

## 11. Governance constraint

`docs/governance/CURRENT_PROJECT_STATE.md` says Stage 1–5 implementation is not authorised and identifies readiness gates. The immediate coding-agent task must be **read-only audit, architecture reconciliation and documentation**. Do not edit app source, tests, Room schema/migrations, manifest, signing/security, legacy plugins/AI or user data. Do not commit or push. The phase roadmap is a future sequence, not permission to cross stage gates.

## 12. Audit conclusion

Cairn already has meaningful capabilities in personal-development learning, psychology, habits, practice, reflection, body/wellbeing, planning and life records. The missing work is a combination of content depth, self-profile structure, financial/business execution, cross-domain orchestration, canonical data ownership, navigation cohesion, privacy assurance and safe evolution.

Every proposed feature must be classified as: reuse as-is; expose better; improve existing; connect to existing; consolidate duplicate; extend after proof; add genuine gap; defer by governance; retire only after approval; or reject because it duplicates/conflicts. Anything less risks creating a second Cairn inside Cairn.
