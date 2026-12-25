# Coding-Agent Prompt — Cairn Whole-App Integration Audit & V4 Specification

**Attach these two documents in the same coding-agent session:**
- `CAIRN_REPO_AWARE_INTEGRATION_AUDIT_V4.md`
- `CAIRN_WHOLE_APP_INTEGRATION_MASTER_SPEC_V4.md`

You are working inside the existing repository `mobinis/Self-care-and-life-changing-v3`.

Your task is to reconcile the user's whole-life development requirements with the actual Cairn application. This is not a greenfield build, not a second app module, and not a request to paste a large feature list into Cairn. Inspect the current code, identify what already exists, determine canonical ownership, map cross-domain flows, prove genuine gaps, and create a precise and traceable integration blueprint.

## 1. Mandatory operating rules

1. Read `AGENTS.md` first and obey it.
2. Read current governance before making proposals:
   - `docs/governance/CAIRN_MASTER_CONTEXT.md`
   - `docs/governance/CURRENT_PROJECT_STATE.md`
   - `docs/governance/DECISION_REGISTER.md`
   - `docs/governance/PRODUCT_ROADMAP.md`
   - `docs/governance/ENGINEERING_LESSONS.md`
   - `docs/governance/VERIFICATION_LEDGER.md`
3. Read relevant `docs/quality` artefacts: bug register, test gaps, whole-app inventory, requirements traceability and test catalogue.
4. Read current product architecture under `docs/product/phase_2_5/`. Historical `docs/redesign/*` is not the authority where it conflicts with Phase 2.5.
5. Confirm current branch and commit. The attached audit is based on `main` commit `ca9a0d7f66df2042792bcc55dda8858f04772f06`. If the checkout differs, inspect the actual checkout and update all claims.
6. Inspect source, call sites, models, persistence writes, dependencies and tests. Do not rely on this prompt or previous AI-generated documents as proof.
7. Keep these statuses distinct: `OBSERVED`, `APPROVED`, `PROPOSED`, `ASSUMPTION`, `UNVERIFIED`, `MISSING`, `PARTIAL`, `DUPLICATED`, `BROKEN`, `DEFERRED`.
8. Do not invent implementations, test results, content quality, citations, screen behaviour or migration safety.
9. Do not commit, push, deploy, publish, modify GitHub settings or claim repository synchronisation. The owner handles GitHub manually.

## 2. Critical governance stop

The inspected `CURRENT_PROJECT_STATE.md` says Stage 1–5 implementation is not authorised and identifies unresolved P3 readiness gates. This prompt does not override governance.

**Current authorisation: repository inspection, read-only analysis, architecture reconciliation and documentation only.** Do not edit application source, tests, Room schema, migrations, manifest, release signing, security configuration, plugin/AI implementation or user data. Do not start implementation just because the specification contains a future roadmap.

If the current checkout shows a changed governance state, report the exact updated source and current gate status. Do not infer authorisation from a broad feature request; obtain the required owner sign-off.

## 3. Mission

Answer, using source evidence:

**How must Cairn's full personal-development, self-understanding, psychology, behaviour, wellbeing, communication, relationships, body, learning, practical life, career, money, business, creativity and long-term wealth capabilities coexist inside the current app—reusing and connecting existing systems, adding only proven gaps, and preserving current data and product contracts?**

The user wants multiple pillars to remain visible/configurable. Do not force a single linear course. Do not create one root tab per domain. Do not create unrelated trackers.

## 4. Source inspection matrix

Inspect these exact starting points and follow all relevant references/call sites:

### App shell and navigation
- `SanctuaryViewModel.kt`: `SanctuaryRoute`, `GrowthHub`, state flows, navigation methods.
- `AppShellChrome.kt`, `MainActivity.kt`, `SelfCareHeroApp.kt`.
- navigation/deep-link/shortcut/widget tests.
- `src/App.tsx` only to document Web's current role and unique assets; do not assume parity.

### Learning and personal development
- `PersonalDevelopmentCurriculumCatalog.kt`
- `PersonalDevelopmentEcosystemEngine.kt`
- `PersonalDevelopmentScenariosCatalog.kt`
- `PersonalDevelopmentEcosystemScreen.kt`
- `PersonalDevelopmentPracticeViews.kt`
- `SanctuaryViewModelPersonalDev.kt`
- all `EnglishPracticeStudio*` model/engine/screen/ViewModel files
- `CourseAndLearningProgressionEngine.kt`
- `FeynmanEngine.kt`, `Sm2SpacedRepetitionEngine.kt`, `SkillMasteryLedgerEngine.kt`, `MindMapEngine.kt`

### Self-understanding, psychology, relationships, body and life systems
- `SelfCarePsychologyEngine.kt`
- `RelationshipEngine.kt` (do not mistake it for a complete relationship-skills engine)
- `LifeSystemEngine.kt`, `HabitAutomaticityAndCbtEngine.kt`
- workout, nutrition, wellness, sleep/circadian, urge-surfing and breath tools
- `FieldbookEngine.kt`, `FieldbookModels.kt`, Fieldbook UI and ViewModel
- `LifeAtlasEngine.kt`, `LifeAtlasModels.kt`, catalog, UI and ViewModel
- `ReflectScreen.kt`, Journal models, cipher and access control
- `LifeToolkitEngine.kt`, `RealLifeToolkit` and related Web-only content

### Planning, execution and relations
- `Models.kt` including complete `AppState`
- `RelationshipEngine.kt`, `CrossHubSynergyEngine.kt`, `EntityRelationEngine.kt`
- Roadmap, Goals, Tasks, Connected* and FutureHorizon models and conversions
- `TimeBlockingEngine.kt`, `TimeBlockLifecycleEngine.kt`, `SanctuaryViewModelTimeBlocking.kt`
- reminders, alarms, backup and settings

### Persistence and security
- `AppDatabase.kt`, `Entities.kt`, `SanctuaryDao.kt`, `SanctuaryRepository.kt`, `SettingsDataStore.kt`
- every Room migration and schema JSON
- `AndroidKeystoreJournalCipher.kt`, encrypted backup and restore, Direct Boot alarm storage
- every `companion_stores` key and caller

### Governance and quality
- `AGENTS.md`
- current governance docs
- Phase 2.5 Approved Product Constitution, Target IA, Learning, Planning/Knowledge/Reflection, Privacy/Migration, Android Architecture and implementation roadmap
- bug register, test gaps, engineering lessons, feature test matrix and verification ledger

## 5. Inventory every current capability

For every relevant current route, hub, screen, ViewModel, engine, model and persisted record, assign one primary disposition:

- `KEEP_AS_IS`
- `EXPOSE_BETTER`
- `IMPROVE_EXISTING`
- `CONNECT_TO_EXISTING`
- `CONSOLIDATE_DUPLICATE`
- `MIGRATE_AFTER_GATE`
- `NEW_GENUINE_GAP`
- `DEFER_BY_GOVERNANCE`
- `RETIRE_ONLY_AFTER_APPROVAL`
- `UNVERIFIED_NEEDS_RUNTIME_TEST`

For every inventory row provide:
- exact repository path and symbol;
- current route/hub or entry point;
- what the feature demonstrably does today;
- model(s) it reads/writes;
- persistence path and repository/DAO owner;
- key callers/dependants/importers;
- tests and known gaps;
- target home in proposed IA;
- disposition with reason;
- preservation/migration/privacy impact;
- acceptance test required.

A filename, class or data model does not prove a complete feature. Distinguish model-only, catalog-only, UI-only and end-to-end verified status. Do not simply write “reuse the engine”: state which methods and records are reusable and what exact missing operations/content remain.

## 6. Canonical ownership map — do this before new entities

Trace all overlapping representations and assign one canonical write owner or mark unresolved:
- tasks/actions;
- goals/milestones/projects;
- time blocks and planned/actual time;
- habits/life systems;
- learning paths/courses/lessons/progress;
- exercises/scenarios/practice attempts;
- recall/review queues;
- competencies/mastery/evidence;
- resources/video/bookmarks/timestamp notes;
- concepts/notes/playbooks;
- Journal/reflection;
- contacts/relationships;
- Life Ledger assets/trackers/commitments;
- self-profile/identity compass;
- business opportunities/leads/offers/delivery/portfolio;
- personal and business income/expenses;
- content-production/publishing records;
- reminders/alarms.

For each, record current model, stable ID, write functions, reads/projections, repository/DAO, persistence, history, privacy, archive/delete/restore/import, relation integrity and tests. Never propose a second writer until the equivalent-record search is complete.

**Version distinction:** Room is currently v5; `AppState.v` is separately versioned (default 23). Do not conflate them.

## 7. Reconcile full user scope with actual coverage

Classify each domain as `COMPLETE_ENOUGH`, `PARTIAL`, `CATALOG_ONLY`, `UI_ONLY`, `MODEL_ONLY`, `NOT_FOUND` or `UNVERIFIED`:

1. Self-understanding and personal model (identity, values, interests, strengths, constraints, needs, motives, roles, preferences, patterns and evolving beliefs).
2. Psychology/cognitive science from fundamentals to advanced research literacy.
3. Human behaviour/social dynamics, ethical influence and manipulation resistance.
4. Emotional skills and non-clinical mental wellbeing.
5. Habits, behaviour change and self-management.
6. Communication, boundaries, listening, ethical persuasion, negotiation and conflict repair.
7. Relationships and social life.
8. Body, sleep, movement, strength, mobility, nutrition, hygiene, posture and presentation.
9. Learning science and foundational education: maths, logic, science, English, computer fundamentals, programming/CS.
10. Creativity: writing, photography, design, video and content creation.
11. Practical life competence and administration.
12. Career and professional capability.
13. Personal finance, business finance, risk literacy, investing education and wealth.
14. Business execution: freelance services, agency, automation, software, SaaS, AI products, digital products, content business, affiliate and e-commerce.
15. Life direction, values, long-term planning and periodic review.
16. Digital literacy, privacy, online safety and AI literacy.
17. User-created domains, nested skills, concepts, techniques, habits, resources, projects and future paths.

A taxonomy seed is not a curriculum. A lesson is not a business workflow. A budget cap is not a transaction ledger. A contact list is not relationship education. A profile JSON field is not automatically a complete self-understanding product.

## 8. Design exact capability requirements

### 8.1 Self-understanding

Design a user-owned, revisable profile. Every item must show provenance: self-report, observed example, external feedback, measured record or unverified AI draft. Support context/date/confidence/counter-evidence/review history. Never infer diagnosis or hard personality labels. Audit `identityCompass` consumers and data shape before extending or replacing it.

### 8.2 Psychology and behaviour learning

Use the existing Personal Development catalog/progression. Audit lesson depth, evidence tags, citations, prerequisites, exercise/scenario coverage, rubrics, transfer and multi-path support. No second player/progress engine.

### 8.3 Shared whole-life loop

Design Learn → Practice → optional Plan scheduling → real-world application → evidence → recall/review → You competence view → Vault note/playbook. Specify exactly which parts are optional and how low-energy mode adapts.

### 8.4 Body/wellbeing

Connect existing body/workout/sleep/nutrition/breath/life-system tools. Separate education from actual measurements. No diagnosis or treatment claims.

### 8.5 Career/business/money

No money-only root tab. Design the path across Learn, Plan, Vault and You. Check whether project/customer/offer/transaction models already exist. Add new entities only for proven gaps. Support BDT + multi-currency and distinguish received/expected revenue, paid/committed expenses, gross revenue/profit and cash/net worth.

Build the 90-day short-form editing programme from the master spec as one configurable path, including milestones M0–M8, artifacts, metrics and fallback decisions. It must not become a separate mini-app.

### 8.6 Future expansion

Keep `.clx` content packages separate from `.cxext` declarative extensions. Define IDs, versions, prerequisites, validation, portability, install/update/export/uninstall and compatibility. `.clx` contains no executable code. `.cxext` remains governed by OD-02 and must be bounded.

## 9. Integrate routes and screens

Evaluate proposed `Today / Plan / Learn / Vault / You` against every current 12 route and 14 Growth hub. Map each one exactly, including what moves, becomes a subview, remains quick action, becomes a data projection or is deferred. Preserve deep links, back stack, notifications, widgets, shortcuts and existing user discoverability. Specify empty/loading/error/offline/locked/permission-denied/low-energy/returning-after-gap behaviour.

Do not edit navigation in this task. The five-tab shell is a proposed target; verify current governance.

## 10. Privacy, data and security

- Trace AppState, Room v5, mirrored tables, companion stores, encryption and backup.
- No Room v6/schema change or migration code in this task.
- Keep Journal/voice separate from general notes and AI context; define search exclusions and explicit opt-in.
- Define stable object IDs, typed relations, endpoint deletion/archive behaviour and privacy inheritance.
- Treat self-profile, contacts, Journal, voice and finance as sensitive.
- Never store passwords, payment credentials, PIN secrets or banking authentication material as feature records.
- Preserve application ID, signing, PIN/Keystore, backup, Direct Boot alarms, manifest and release configuration.

## 11. Required documentation package

Create a new non-conflicting proposed package at `docs/product/integration_v4/` unless the current repository policy requires another path. Do not overwrite authoritative product/governance documents.

Create all 13 files:
1. `README.md` — status, authority, index and stop condition.
2. `CURRENT_APP_FEATURE_INVENTORY.md` — source-level inventory.
3. `COHABITATION_AND_PRESERVATION_MATRIX.md` — current-to-target disposition.
4. `CANONICAL_DATA_OWNERSHIP.md` — owner/write path per record family.
5. `WHOLE_LIFE_INFORMATION_ARCHITECTURE.md` — exact screen and navigation ownership.
6. `CROSS_DOMAIN_RELATIONSHIP_MODEL.md` — typed links and privacy inheritance.
7. `FEATURE_REQUIREMENTS_TRACEABILITY.md` — requirement→source→gap→plan→test.
8. `USER_JOURNEYS_AND_SCREEN_CONTRACTS.md` — J-01 through J-12 detailed steps and state transitions.
9. `CURRICULUM_AND_CONTENT_GAP_REGISTER.md` — exact current and missing content by path/lesson/competency.
10. `MONEY_AND_VENTURE_WORKSPACE_SPEC.md` — business/finance gap analysis and exact workflows.
11. `DATA_MIGRATION_AND_PRIVACY_RECONCILIATION.md` — data lineage, split-brain risk, backup and privacy.
12. `IMPLEMENTATION_ROADMAP_AND_TEST_GATES.md` — dependencies, current P3 gate status, stop conditions.
13. `OPEN_DECISIONS_AND_RISKS.md` — owner decisions with options, evidence, consequence and recommendation.

Also put a concise executive summary in README with the ten highest-impact integration findings.

Each major requirement must include: ID, desired user outcome, current coverage status, exact source path/symbol, canonical data owner, current/target screen, interactions/data flow, privacy policy, empty/offline/low-energy behaviour, dependency/migration impact, acceptance criteria, exact test scenario and implementation gate.

Vague statements are unacceptable unless immediately followed by specific behaviour and test. Tables and data-flow diagrams are encouraged. Every source claim must have path/symbol or be marked uncertain.

## 12. Mandatory adversarial review

Before completion, challenge the design:
- Did it create another task/project/journal/finance/review engine?
- Did it mistake domain labels for working courses?
- Did it create too many tabs/hubs?
- Did it omit any current route, hub, model, data field, deep link, backup or shortcut?
- Did it conflate English fluency and communication competence?
- Did it mistake contacts or planning domains for relationship psychology?
- Did it confuse self-profile with private Journal?
- Did it confuse money education with financial accounting?
- Did it treat AI speculation as user evidence?
- Did it create unapproved mental/health claims or manipulative tactics?
- Did it make `.clx` executable or merge it with `.cxext`?
- Did it ignore Room v5/AppState.v/companion-store divergence?
- Did it propose code edits before authorisation?
- Did it follow deprecated docs/redesign rather than current governance?

Record unresolved issues in `OPEN_DECISIONS_AND_RISKS.md`.

## 13. Verification

This is a documentation-only task. Verify:
- all repository paths/symbols cited exist in the checked-out commit;
- route/hub/model names match source;
- all status claims match current governance;
- all 13 documents exist and cross-link;
- no existing authoritative documents were overwritten;
- no app source, tests, schema, migrations, manifest, signing/security files or user data changed.

Do not claim tests/builds were run if they were not. A build is unnecessary if source is untouched; state that it was not run and why.

## 14. Final report format

Report:
1. branch and commit inspected;
2. documents created/changed;
3. ten most important verified integration findings;
4. current capabilities reused;
5. proven gaps versus uncertain gaps;
6. canonical ownership decisions and unresolved conflicts;
7. governance blockers and exactly what remains unauthorised;
8. checks/tests executed and not executed;
9. remaining risks/owner choices;
10. next safe action.

Do not claim feature implementation is complete. No application code was changed by this task.

## 15. Definition of done

A developer who never saw this conversation must be able to determine where each feature exists today, whether it is actually functional or only a model/catalog/UI, which engine/data model owns it, how it appears in the integrated app, which cross-screen journey proves it, what tests verify it, what migration/security/governance gates block it, and what is genuinely new versus reused.

If any requirement lacks a current owner, target owner, data flow and acceptance test, do not invent an answer; record the precise gap and stop that part of the design.
