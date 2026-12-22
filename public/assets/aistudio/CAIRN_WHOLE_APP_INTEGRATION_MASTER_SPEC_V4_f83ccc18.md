# Cairn Whole-App Integration Master Specification — V4

**Status:** Repository-aware target specification for audit, reconciliation and future gated implementation.  
**Repository baseline:** `mobinis/Self-care-and-life-changing-v3`, `main`, commit `ca9a0d7f66df2042792bcc55dda8858f04772f06` (2026-12-22).  
**Primary target:** Native Android (`io.github.mobinis.cairn`). **Companion:** React/Vite `src/`; Android-first governance applies.  
**Authority:** Current `AGENTS.md`, `docs/governance/*` and `docs/product/phase_2_5/*` outrank this document if they change.  
**Execution status:** This specification does not authorise Stage 1–5 implementation.

> **Core instruction:** Do not build a new whole-life app inside Cairn. Integrate, complete and reorganise capabilities Cairn already has. Add only proven gaps. Every new workflow must share canonical planning, learning, knowledge, reflection, evidence, reminders, relationships and persistence systems.

---

# Part I — Product contract

## 1. Product definition

Cairn is an offline-first personal development, self-understanding, learning, execution, knowledge and life-management system. It helps a person understand themselves and the world more accurately, learn from fundamentals to advanced application, practise capabilities, make better decisions, build healthier patterns, manage responsibilities, develop economic capability and demonstrate real-world progress.

Cairn is personal-first and public-ready. It must serve one person's real needs while allowing content packs, domains, goals, tools and routines to be customised without encoding that person's private life as universal defaults.

Cairn is not a collection of unrelated courses, disconnected trackers, a generic task manager with a psychology skin, a clinical therapy substitute, a manipulation manual, a social network, an activity counter that confuses taps with mastery, an unrestricted agent, or a greenfield rewrite.

## 2. Product outcomes

| ID | Outcome | Evidence Cairn helps capture |
|---|---|---|
| O-01 | Better self-understanding without rigid labels | Dated observations, values, hypotheses, counter-evidence, changed beliefs and reviewed profile items. |
| O-02 | Better understanding of psychology and behaviour | Explanations, evidence classification, limitations, scenarios and ethical application. |
| O-03 | More adaptive emotional/behavioural responses | User-selected skills practised, context/action reflections, recovery and support-seeking. |
| O-04 | Stronger communication and relationships | Practice, roleplay, boundary attempts, repair attempts, feedback and reflection. |
| O-05 | Improved physical capability and body care | Sustainable routines, practice records and contextualised trends. |
| O-06 | Better learning and reasoning | Retrieval, explanation, problem solving, spaced review and transfer. |
| O-07 | More reliable execution | Goals converted to projects/tasks/blocks, realistic replanning and completion evidence. |
| O-08 | Practical independence | Playbooks, life-admin records, assets and recurring commitments maintained. |
| O-09 | Higher earning capability | Skills, portfolio, market tests, customer conversations, paid work and repeatable delivery. |
| O-10 | Better money decisions | Accurate income/expense records, budgeting, savings, risk literacy and decision review. |
| O-11 | Coherent life direction | Values and priorities linked to goals and projects; no fake universal life score. |
| O-12 | Durable private knowledge | User-controlled notes, playbooks, resources, learning packages and recoverable backups. |

## 3. Non-negotiable principles

1. Existing implementation first: inspect and reuse actual engines/models/components before proposing new ones.
2. One canonical owner per record type: tasks, goals, blocks, journal, courses, reviews, contacts, assets, transactions and evidence each have one source of truth.
3. Link rather than copy: stable IDs and typed relations, not duplicated records.
4. Multiple active pillars: users can pursue several domains simultaneously; priority controls are user-owned, never a forced one-course path.
5. Fundamentals to advanced: visible prerequisites, diagnostic skip, parallel paths and return-to-foundations support.
6. Evidence before mastery: exposure, practice, application and retention are separate states.
7. Low-energy resilience: minimum/standard/stretch or a realistic fallback across all relevant domains.
8. Privacy by default: Journal, voice, self-profile, contacts and finance have explicit access/search/AI/export rules.
9. Epistemic honesty: distinguish findings, theories, debates, practical frameworks, examples, reflections and drafts.
10. Reversible and portable: stable IDs, versioning, export/import and safe migrations.
11. Native-first: no false Web parity while OD-05 freezes Web feature expansion.
12. Modular implementation: do not grow existing monoliths without extraction boundaries.
13. User-controlled expansion: future domains and businesses should be data/configuration, not a new root route every time.
14. No silent authority: AI or scores never decide a user's identity, diagnosis, values, relationships or financial choices.

# Part II — Existing app cohabitation

## 4. Verified current platform and constraints

The current native shell has 12 `SanctuaryRoute` values and 14 `GrowthHub` values. `PersonalDevelopmentCurriculumCatalog` already has six core learning domains. `PersonalDevelopmentEcosystemEngine` already handles lesson progress, exercises, scenarios, practice evidence, review, recommendation and scheduling. Existing subsystems include English Practice Studio, body/wellbeing, time blocking, journal/reflection, Fieldbook, Life Atlas, mind maps, Feynman/SM-2, skill mastery, cross-hub relations and connected planning.

Room schema is currently version 5. `AppState.v` is a separate serialised-state version (default 23). `SanctuaryRepository` encrypts the whole AppState JSON into `state_vault` while selected records are mirrored into Room entities and additional companion-store payloads. A Room v6 / normalised-data cutover is proposed but gated. Do not confuse versions, add a schema or write another JSON store as a shortcut.

Current approved product direction proposes `Today / Plan / Learn / Vault / You`; this is a target, not the current shell. Current Stage 1–5 implementation is marked unauthorised in governance. The immediate work is read-only reconciliation and specification.

## 5. Reuse/extend rules for current systems

| Existing subsystem | Preserve and reuse | Integration requirement | Do not create |
|---|---|---|---|
| PersonalDevelopmentCatalog + PersonalDevelopmentEcosystemEngine | Existing 6-domain content/progression, exercises, scenarios, competencies, applied challenges, review | Audit quality and gaps, expose multi-path use, connect Learn/Plan/Vault/You | A second course player/scenario/evidence engine |
| English Practice Studio | Language-specific lessons and speech practice | Link to communication lessons; separate language score from interpersonal skill | Combined fluency/charisma score |
| SelfCarePsychologyEngine | EmotionalWeather, self-compassion, boundary scripts, pocket wins, life graph | Audit UI/state coverage; extend only where proven | Diagnosis/personality classifier |
| RelationshipEngine | Connected tasks/goals/time blocks, domain seeds and conversions | Reconcile taxonomy with curriculum; use canonical planning links | Assume it is a full relationship-psychology curriculum |
| LifeSystem / habit / CBT engines | Min/Std/Stretch, cues, recovery and habit patterns | Reuse as shared behaviour-change infrastructure | Another habit tracker |
| TimeBlocking engines | Blocks, planned/actual time, alarms, lifecycle | One Plan scheduling authority for all domains | Separate learning/business calendars |
| Roadmap / Connected* / Horizon | Goals, milestones, tasks, blocks and future horizon | Audit and choose canonical write owner | New project manager per pillar |
| Fieldbook | Playbooks, step mode, rehearsal and use logs | Vault → Playbooks; connect cue/Plan/skill | Flatten into Notes |
| Life Atlas | 12 realms, trackers, due cadence and logs | Vault → Life Ledger; preserve all history | Duplicate life or budget tracker |
| Reflect / Journal / cipher | Private journal, locks and reflection | Vault → Journal; strict privacy boundary | Duplicate journal or silent AI access |
| MindMapEngine | Hierarchical knowledge/skill map | Learn → Skill Tree; Outline default, Map optional over same data | Two competing trees |
| Feynman / SM-2 / learned items / review state | Retrieval and spaced review | One canonical due-review queue/scheduler with adapters | One queue per course or pillar |
| SkillMasteryLedger + Personal Dev evidence | Skill/competency evidence | Reconcile stages and derive one canonical view | Conflicting mastery percentages |
| Library/resource/course/video/book | Sources and course/resource progress | One resource registry and relations | Duplicate media per lesson |
| Wellness/workout/sleep engines | Existing body records and systems | Link learning and execution to those sources | Another workout/sleep/nutrition tracker |
| LifeToolkit | Practical scripts/tools | Map useful content into Vault and quick actions | Second brain-dump/decision tool |
| AI Harness / MCP / Swarm | Existing legacy AI infrastructure | Follow OD-03 replacement and gate | Another agent framework |
| Plugins / Visual Builder | Existing legacy plugin infrastructure | Follow OD-02 bounded Extension Platform direction | Arbitrary code/WebView/DEX loading |
| AppShellChrome / CairnDesignKit | Shared navigation, design tokens and components | Reuse; redesign only within approved shell work | Separate design language |

## 6. Canonical data ownership — required before new data models

The next agent must audit these record families and choose exactly one canonical write owner for each. Read projections are allowed; duplicate write stores are not.

| Record family | Existing candidates to inspect | Required invariant |
|---|---|---|
| Task/action | `NodeItem`, `ConnectedTask`, time-block task, roadmap steps | A task appears in Today/Plan/domain views by reference, not copies. |
| Goal/milestone/project | `ConnectedGoal`, `RoadmapGoal/Step`, `FutureHorizonPlan`, transformation cycle | One goal/project identity; consistent progress and archive semantics. |
| Time block/actual time | `TimeBlockTask`, `ConnectedTimeBlock`, lifecycle and DB mirror | One schedule/lifecycle owner, preserving alarms and actual-time history. |
| Habit/system | `LifeSystem`, routines, habit stacks/contracts | One recurrence and Min/Std/Stretch owner. |
| Learning package/content | Personal Dev catalog, courses, StudyTopic and resources | Stable content IDs and versioned source. |
| Learning progress | `LearningEcosystemState`, course/session models, learned items | One canonical event/progress interpretation. |
| Recall/review | Personal Dev queue, SM-2, learned items, Feynman | One due scheduler; source identifies the reviewed content. |
| Competency evidence | Personal Dev competencies, SkillMasteryLedger | One evidence-stage derivation contract. |
| Notes/concepts/playbooks | Fieldbook, journal companions, learned items and library | Distinct object types in one Vault registry/graph. |
| Journal | Existing journal state and encrypted storage | Private source remains separate from general notes and search. |
| Contacts/relationships | `RelationshipContact` and associated screens | Contact identity not automatically treated as business lead or psychology lesson. |
| Life Ledger | `lifeAtlasItems/logs` | One source for actual-world trackers and due records. |
| Self profile | `identityCompass` and any related state | Trace existing field before designing a typed replacement/extension. |
| Ventures/customers | Existing goal/project/contact/CRM candidates | New business entities only if equivalent is genuinely absent. |
| Money transactions | Life Atlas budget caps, any financial models | A budget cap is not a ledger; one transaction owner if needed. |
| Resources | video/book/course/library models | Canonical source, availability and progress; no copied URLs. |
| Reminder/alarm | existing reminder/Direct Boot services | One scheduler preserving exact platform behaviour. |

For every type document ID format, owners, readers, write functions, persistence path, history, relation rules, privacy, delete/archive/restore, import/export and tests. If the authority cannot be selected, mark it unresolved and do not implement a new writer.

## 7. Typed cross-domain relations

Stable relations should connect canonical records without copying them. Proposed relation vocabulary (final names require source reconciliation):

- `supports_goal`, `scheduled_as`, `part_of`, `derived_from`, `references`;
- `practised_in`, `evidence_for`, `reviewed_by`, `pinned_to`;
- `owned_by`, `observed_in`, `challenges`, `continues`;
- `contact_for` (explicit user action only), `paid_by`, `paid_for`.

Define endpoint types, referential integrity, deletion/archive behaviour, privacy inheritance, cycle policy, source attribution, and repair for broken links. Derived summaries must be recomputable and must not silently overwrite source records.

## 8. Target information architecture — five destinations

### 8.1 Today — act now

**Purpose:** show the most useful realistic next action, not every dashboard.

1. Next action derived from active goal/path/project, with reason/source.
2. Active or next time block, planned vs actual.
3. Essentials using minimum/standard/stretch and low-energy fallback.
4. Small configurable due-recall preview (default cap 3).
5. Pinned Vault cues/playbooks.
6. Optional check-in or reflection prompt.
7. Compact active-path progress only when it changes action.

Actions: complete, pause, replan, reschedule, low-energy, open lesson/practice, log time, open cue, quick capture. Today reads canonical data; it owns no duplicate task, habit, course, venture or finance record.

### 8.2 Plan — commitments and execution

Sub-areas: Day, Week, Horizon, Projects, unscheduled inbox and recovery/replan. Projects support outcome, area, status, priority, dates, milestones, linked tasks, skills/learning paths, time blocks, dependencies, resources, notes and review cadence. Reuse canonical project/goal/task structures. Distinguish planned from complete; retain missed-plan history; reschedule without punitive debt. The Plan engine must serve learning, body, career, business and life admin.

### 8.3 Learn — universal learning environment

Sub-areas:
- My Paths: several active paths across multiple domains.
- Discover: first-party curriculum plus custom/imported `.clx` packages.
- Study: explanations, concepts, examples, sources and lesson sequence.
- Practice: exercises, scenarios, deliberate drills, speaking, projects and rubrics.
- Recall: one due queue.
- Skill Tree: Outline as default and optional Mind Map over the same hierarchy.
- Resources: local SAF/external video/book/link, timestamp notes and honest offline/online availability.

Lesson detail includes why it matters, prerequisite, objectives, time, evidence label, explanation, examples, misconceptions, sources, practice, rubric, recall, cross-domain links, evidence and next action. Multiple paths may be active; user chooses priority. Fundamentals → developing → applied → advanced/specialist. Placement recommendations are overridable.

### 8.4 Vault — durable knowledge and life records

Distinct types:
- **Playbook:** how to do something; Fieldbook lineage, steps, rehearsal and use logs.
- **Concept/Note:** what an idea means; explanation, model, source, tags and linked lesson.
- **Life Ledger item:** real-world asset, commitment, due date, metric or recurring maintenance; Life Atlas lineage.
- **Journal entry:** private reflection with existing encryption/lock boundary.
- **Resource:** local/external source with provenance and availability.
- **Recording:** optional later local-first audio; no microphone permission before user action.

The types may link, but are not interchangeable.

### 8.5 You — self model, competence and configuration

Sub-areas: Self Understanding, Values Compass, Competence & Evidence, Insights/Reviews, future Studio/Extensions, future AI Gateway, Privacy, Backup, Settings and diagnostics. Learn teaches self-understanding frameworks; You stores the user's revisable self-model; Journal remains private narrative. Do not merge these into one table or screen.

### 8.6 Global capture/search

Global `+` can capture Task, Time Block, Project, Note, Concept, Resource, Practice Attempt, Journal Entry (private path), Life Ledger item and approved Business Record. Each action must route to canonical owner. Search indexes approved non-private items; locked Journal and private voice are excluded. Search opens canonical detail, not detached copies. Back-stack/scroll state must be deterministic.

---

# Part III — Whole-life domains and feature requirements

## 9. Self-understanding and identity development

**Goal:** an accurate, revisable user-owned self-model, not a personality label.

Required dimensions:
- identity descriptions and context-dependent life roles;
- values/principles, user-authored definitions, trade-offs and lived examples;
- interests/curiosity, based on stated interest and actual exploration separately;
- strengths/capabilities, separating self-perception from demonstrated evidence and external feedback;
- constraints/resources: time, equipment, environment, responsibilities, energy and access;
- needs/motives/incentives and helpful/harmful working conditions;
- preferences: focus environment, learning mode, communication and schedule;
- patterns/self-beliefs with examples, counterexamples and alternative explanations;
- future direction, acceptable/unacceptable trade-offs and priority life areas.

Each profile item needs stable ID, type, user-authored statement, provenance (`self_report`, `observed_example`, `external_feedback`, `measured_record`, `AI_draft_unverified`), context, date, confidence, evidence links, counter-evidence, review status and privacy. Support create/edit/archive/review/history. Contradictory evidence is allowed. Private thoughts can remain Journal-only. Selected insights may link to a path, goal, Plan experiment or environment change.

Initial path: (1) observation vs interpretation vs judgement; (2) identity narratives and context; (3) values vs goals vs preferences vs needs; (4) interests; (5) strengths vs demonstrated ability; (6) constraints/resources; (7) motivation patterns; (8) alternative explanations; (9) self-compassion/accountability; (10) build/review a personal model.

Never infer trauma, attachment style, diagnosis, intelligence, moral character or personality type from a few answers or AI analysis.

## 10. Psychology and cognitive science

Curriculum families must progress from fundamentals to advanced evidence literacy:
- foundations of science, measurement, levels of explanation, introspection limits and correlation/causation;
- perception, attention, salience, context and interpretive uncertainty;
- memory: encoding, retrieval, forgetting, interference, reconstruction and confidence/accuracy;
- learning: conditioning, reinforcement, practice, spacing, feedback, transfer and expertise;
- motivation: goals, incentives, intrinsic/extrinsic factors, expectancy, values and motivational conflict;
- emotion: appraisal, body cues, vocabulary, regulation and model limitations;
- cognition: working memory, executive control, load, heuristics, biases and decision processes;
- development, individual differences, personality theories and measurement limitations;
- social psychology: norms, roles, status, identity, groups, cooperation, conformity and authority;
- research literacy: design, sampling, replication, meta-analysis, effect size, confounding and updating beliefs.

Every lesson needs objectives, prerequisites, explanation, examples, counterexamples/boundaries, misconceptions, epistemic label, sources, exercise, applied observation, recall, related concepts and transfer.

## 11. Human behaviour, social dynamics and influence literacy

Teach needs, goals, constraints, incentives, context, norms, trust, reciprocity, authority, conformity, social proof, scarcity/urgency framing, commitment pressure, group dynamics, status, cooperation, conflict, negotiation, consent and boundaries.

Practice is defensive/ethical: recognise pressure patterns; pause under false urgency; ask for evidence; distinguish request from obligation; identify incentives without assuming intent; preserve consent; negotiate transparently; say no; document important agreements; seek support and exit unsafe situations.

Do not teach coercion, deception, exploitation, stalking, isolation, induced dependency, abuse or consent bypass. Harmful tactics may be explained only to support recognition/resistance and autonomy protection.

## 12. Emotional skills and non-clinical wellbeing

Features: optional emotion/context check-in; vocabulary; trigger→interpretation→emotion→urge→action→consequence reflection; body/context cues without medical inference; grounding, breathing, pause, reframe, self-compassion, problem-solving and support-contact practice cards; controllable/uncontrollable distinction; user-selected recovery routines; support plan; low-energy adaptation.

Never diagnose, promise a cure, claim full recovery, replace therapy or guarantee crisis detection. Persistent/overwhelming distress warrants qualified human support. No automatic mental-state inference from app behaviour.

## 13. Habits and behavioural change

Support target definition, cue/context, smallest viable action, friction/environment design, implementation intention, schedule/cadence, feedback, barriers, recovery plan, experiment, evidence and weekly review. Reuse existing LifeSystem minimum/standard/stretch/fallback. Not every goal should become a daily habit. Do not punish missed days.

## 14. Communication, relationships and social skill

Curriculum: listening, questions, conversation, clarity, concise expression, explanation, storytelling, assertiveness, boundaries, feedback, criticism, disagreement, ethical persuasion, negotiation, apology, conflict de-escalation and repair.

Practice: roleplays, multi-turn scenarios, response rationale, scripts, text/speech rehearsal, real-world challenges, self-review rubric and optional trusted-human feedback. Rubric dimensions should be specific (clarity, relevance, listening accuracy, respect, directness, empathy, boundary clarity, outcome); avoid a universal charisma/social-intelligence score.

Relationship capability includes trust, reciprocity, consent, repair, shared commitments, relationship values, maintenance and support networks. Contact records remain distinct from learning content. No third-party dossiers or covert personality profiling.

Communication competence and English fluency remain separate. A communication skill can be practised in Bangla or English; English Studio retains language-specific measures.

## 15. Body and physical development

Learning: anatomy basics, sleep/circadian rhythms, movement, strength, mobility, posture, nutrition literacy, hydration, hygiene, grooming, presentation and injury-risk awareness. Execution reuses workout templates/sessions, wellness/nutrition, sleep/circadian engines and Life Ledger. Learning and actual measurements are distinct. Tracking is optional and user-controlled. No diagnosis or medical treatment.

## 16. Foundational education and learning capability

Required subject families: arithmetic/numeracy, fractions/ratios/percentages, algebra, geometry, functions, probability/statistics, logic, scientific reasoning, research literacy, English, reading/writing, computer fundamentals, digital/internet literacy, programming and computer science.

Learning capabilities: prerequisites, diagnostic placement/skip, explanations, worked examples, guided/independent practice, retrieval, spacing, Feynman explanation, error log, mixed practice, projects, transfer and review. Cairn orchestrates learning and links external tools; it need not replace IDEs, calculators or laboratories.

## 17. Creativity and content creation

Areas: writing, storytelling, photography, design, video editing, short-form production, content strategy, script writing, publishing, audience research, ethical marketing and portfolio.

Workflow: capture idea → brief → research → outline/script → production checklist → assets/rights → edit/review → publish/log → observe feedback → portfolio selection → retrospective. Views/followers are audience signals, not mastery or income.

## 18. Career and professional capability

Skills inventory, career exploration, role/market research, gap analysis, learning paths, portfolio, profile/CV, applications, professional writing, proposals, client communication, scope, estimation, negotiation, terms, project delivery, QA, time management, feedback and reliability. Career profiles link to competency evidence, projects, work samples and next experiments.

## 19. Business and entrepreneurial execution

Configurable business paths: freelance/service, AI automation, software services, agency, SaaS, AI-powered products/startups, digital products, content/media, affiliate, e-commerce and future models.

Shared venture cycle: capture opportunity → define customer/problem → evidence/research → hypothesis → smallest experiment → prospect outreach → log interactions/objections → offer/scope/pricing hypothesis → won/lost reason → delivery project → time/cost/revenue/quality/feedback → contribution/retention review → continue/pivot/pause/archive → preserve playbook.

Potential new business entities (only after proving no equivalent exists): Venture, Customer Segment, Problem Hypothesis, Offer, Experiment, Prospect/Lead, Interaction, Proposal, Terms/Agreement, Customer, Delivery, Portfolio Asset, Invoice/Payment Reference, Expense, Revenue, Feedback and Decision. Tasks/projects/time blocks stay in canonical Plan systems. Business records link, not duplicate, those records.

## 20. Money, financial literacy and wealth

Money is both a learning domain and a real-world record domain. A budgeting lesson is not a transaction. A Life Atlas budget-cap tracker is not assumed to be a ledger. An investment simulation is not a trade recommendation.

Personal finance curriculum: income, needs/wants, expenses, budgets, cash flow, saving, emergency buffer, debt/interest, inflation, taxes/legal obligations, banking/payment rails, fraud/security, insurance/risk, assets/liabilities, net worth, compounding, asset classes, diversification, volatility, liquidity, time horizon, fees, behavioural bias, scams and long-term goals.

Business finance curriculum: pricing, cost, gross/contribution margin, cash conversion, payment terms, tax/records, runway, unit economics, customer acquisition concepts, retention, reinvestment and risk.

If real transaction records are proven missing, specify: amount, explicit currency, category, effective/created date, paid/committed/expected status, personal/business distinction, payment/account label (never credentials), recurring flag, linked venture/project, receipt/reference, note, reconciliation, refund/transfer semantics and immutable history.

Bangladesh readiness: BDT plus multi-currency, configurable locale/date/number formats, local payment method labels and transfer references. Do not assume PayPal/Wise/Payoneer/bKash or any rail is available to every user. International payment/legal/tax information must be dated and labelled informational. No payment execution, credential storage, scraping or brokerage execution by default.

Show distinct values: revenue received vs expected; expense paid vs committed; gross revenue vs profit; cash vs net worth; budget vs actual; personal vs business; BDT vs foreign currency; estimate vs verified record.

Investing education: risk, diversification, liquidity, fees, time horizon and compounding. No default specific-trade recommendations or broker link.

## 21. Practical life and life direction

Preserve and connect home maintenance, docs/admin, renewals, appointments, safety, digital hygiene, account recovery, decision tools, shopping/receipts/warranties, cooking/travel/packing and daily operating procedures through Vault Playbooks and Life Ledger. Life direction supports life-area audit, purpose/values, constraints, priorities, long-horizon goals, trade-offs and periodic reviews. No imposed life score or value ranking.

---

# Part IV — Learning packages, evidence and shared services

## 22. `.clx` learning packages and `.cxext` extensions are separate

A `.clx` file is structured learning content, not executable code. A `.cxext` file is a declarative app extension and must follow the future bounded extension-platform decision. Never merge the two concepts.

A `.clx` package manifest should include stable package ID, title, description, semantic version, author, locale, subject/domain tags, level range, licence/source, updated date and Cairn compatibility. Content includes outcomes, prerequisites, paths, stages, modules, lessons, concepts, explanations, examples, misconceptions, terms, citations, local/external resources, exercises, scenarios, rubrics, recall prompts, applied transfer challenges and accessibility metadata.

Package operations: create, import, validate, preview, install, update, clone, customise, combine where compatible, export, archive and uninstall. Uninstall must not silently erase user-created notes, attempts or evidence. Use stable IDs and content-version migration. Unknown optional fields must be preserved or rejected by an explicit compatibility policy. A package cannot contain scripts, arbitrary code, network calls or private-data access.

A `.cxext` extension is a bounded declarative UI/workflow. It needs declared capabilities, user-visible permissions, validation, quotas, safe failure, compatibility and audit records. No arbitrary Kotlin/DEX/JavaScript/WebView execution. Implementation remains gated by OD-02.

## 23. Shared engine contracts

Treat these as responsibilities that must be assigned to existing engines or a justified shared service—not a mandate to create one class per row.

| Capability | Contract | Existing candidates to inspect |
|---|---|---|
| Domain registry | Configurable domains/categories, nested skills, packs, relations | `RelationshipEngine` seeds, Personal Dev catalog, `skill_nodes` |
| Learning runtime | Paths, prerequisites, lessons, resources, exercises, scenarios | Personal Dev, Courses, learning progression |
| Practice session | Prompt, steps/timer, attempt, response, rubric, outcome | Personal Dev, English Studio, workouts, Fieldbook rehearsal |
| Recall scheduler | One due queue with source IDs, scheduling history, limits | SM-2, learning review, learned items, Feynman |
| Competence evidence | Observable criteria, attempts, evidence events, derived stage/history | SkillMasteryLedger, Personal Dev snapshots |
| Cross-entity graph | Typed links, endpoint integrity and privacy inheritance | EntityRelation, CrossHubSynergy, RelationshipEngine |
| Planning | Canonical task/goal/project/block, schedule, planned/actual and recovery | Connected*, Roadmap, TimeBlocking, Horizon |
| Knowledge/Vault | Concepts, resources, playbooks, ledger and private journal | Fieldbook, Life Atlas, Library, Journal |
| Profile | User-authored facts/hypotheses/values/preferences and history | identityCompass audit; user-owned profile gap |
| Venture execution | Opportunity→test→offer→customer→delivery→review | Existing project/task/contacts; business gap to prove |
| Finance | Currency-safe transactions, reports, venture attribution | Life Atlas Money realm; real ledger gap to prove |
| Reminder/notification | Single alarm/reminder scheduler | Existing reminder/adaptive/Direct Boot systems |
| AI assistance | Task-limited draft/proposal, explicit consent and confirm-before-write | Future OD-03 AI Gateway |

## 24. Evidence model and progression states

Do not infer skill from time spent, content views, streaks, XP or course completion alone. A common vocabulary should be agreed and mapped to existing models:

1. **Not assessed:** no meaningful evidence exists.
2. **Explored:** user has engaged with relevant content or concept.
3. **Understood:** can retrieve/explain or complete a valid knowledge check.
4. **Practised:** has attempted a defined exercise/drill with a recorded outcome.
5. **Applied:** has used the capability in a real or realistic context with evidence and reflection.
6. **Retained/consistent:** repeated successful recall or application across time/contexts.
7. **Needs refresh / uncertain:** evidence is stale, contradictory, context-specific or insufficient.

A domain may require different criteria. A personal value is not “mastered”; an emotional state is not a competency. Store evidence events and derive display state based on the rubric. Never force every domain into one numeric score.

## 25. Curriculum content quality contract

Every authored first-party lesson must have:
- stable domain/path/module/lesson IDs and content version;
- level and transparent prerequisites;
- estimated duration and 2–5 measurable objectives;
- explanation from fundamentals, definitions and mechanisms;
- at least one concrete example and one counterexample or boundary condition;
- misconceptions and limitations;
- research label (established finding, theory, ongoing debate, practical framework, illustrative example, personal exercise, AI draft, needs sourcing);
- source/citation provenance and date checked for changing factual claims;
- practice, rubric, recall prompt with rationale, application/transfer challenge and cross-domain links.

Use active retrieval, worked examples, independent practice, scenario analysis, error correction, explain-in-own-words, delayed recall and real-life transfer. Multiple-choice recall alone is not proof of applied competence. No fabricated quotations, citations, studies, effect sizes or author statements. Avoid popular psychology myths, simplistic body-language inference and fixed learning-style claims.

---

# Part V — Required cross-domain journeys

## 26. J-01 Self-understanding insight → action

1. You → Self Understanding.
2. Create a self-statement/pattern/value/constraint.
3. Mark provenance: self-report, observed example, external feedback, measured record or unverified draft.
4. Add context, date, confidence and optional evidence/counter-evidence.
5. Choose private Journal or non-private profile item.
6. Optionally link to Learn path, Plan experiment or environment adjustment.
7. Plan creates/reuses canonical task and time block.
8. User records actual outcome after action.
9. Profile item is reviewed/edited; history retained.

**Pass condition:** profile never becomes a fixed personality verdict; provenance/history visible; Journal remains private unless separately selected.

## 27. J-02 Psychology concept → real-world practice

Learn lesson → evidence label/explanation/limits → exercise/scenario → save non-private concept/playbook in Vault → schedule applied challenge using Plan → complete real practice → log observable outcome → update evidence only to the supported stage → add recall to one queue → Today shows a small due preview.

**Pass condition:** opening a lesson alone is not mastery; private notes do not score; links and progress survive process death.

## 28. J-03 Emotional skill and low-energy recovery

Optional emotion/context check-in → user-selected tool → minimum viable action → Low-Energy Day scales Today/Plan/Learn and does not increase overdue pressure → optional private reflection or support action → later review shows patterns without causal claims.

**Pass condition:** non-clinical; no diagnosis; no punitive backlog; user controls whether the check-in is saved.

## 29. J-04 Communication and English practice

Select an interpersonal competency → choose language/practice mode → general communication rubric remains separate from English Studio rubric → scenario/script/voice/text rehearsal → schedule a real-world practice → log outcome/optional trusted feedback → update separate evidence records.

**Pass condition:** language fluency is not used as proxy for empathy, boundaries or listening; no charisma score.

## 30. J-05 Body learning → actual routine

Learn a body/health-literacy concept → launch an existing workout or life-system routine → schedule via Plan → execute through Today → log in existing body source → You shows trend/context without clinical claims.

**Pass condition:** no duplicate body records or medical diagnosis.

## 31. J-06 Any-subject learning

Create/import `.clx` → validate/preview → optional placement check → install → run lesson/practice/recall/rubric using shared engines → save Vault concept/playbook → schedule Plan practice → export with clear progress inclusion rules. Multiple packages active simultaneously.

**Pass condition:** new subject does not require a new root route or dedicated bespoke progression engine.

## 32. J-07 First 90-day income programme

This is one configurable career/business path in Cairn, not a separate app or a guaranteed earnings promise.

**Initial hypothesis:** short-form video editing service. Customer segment selection remains evidence-led: compare local small businesses/online sellers, creators/podcasters and educators by access, response, footage availability, need and willingness to pay. Faceless English content is a supporting content project. Start with Android/free tools; do not require a laptop purchase or paid subscription before evidence supports it.

Each milestone needs objective entry criteria, tasks, output artifact, quality rubric, measured result, exit criteria, fallback and a decision after a miss.

| ID | Window | Concrete milestone and evidence |
|---|---|---|
| M0 Baseline | Before Day 1 | Device/tool check; baseline edit; daily time availability; budget constraints; three customer-segment hypotheses; learning schedule. |
| M1 Editing foundations | Days 1–7 | 5 practice edits; show trimming, sequencing, pacing, captions, audio balance and 9:16 export; critique best sample. |
| M2 Commercial storytelling | Days 8–14 | 3 revised product videos with hook, benefit, visual hierarchy and CTA; pass quality checklist. |
| M3 Segment exploration | Days 15–21 | Research at least 5 candidates in each of up to 3 segments; create category-specific sample edits; record footage access, decision-maker reachability, visible need and response signals. |
| M4 Portfolio readiness | Days 22–30 | 6 labelled samples, service statement, portfolio location, delivery checklist, revision policy, sample brief and clear disclosure that practice samples are not paid client work. |
| M5 Market validation | Days 31–45 | Research 50 prospects; send 30–50 personalised approaches over the window; record reply, interest, objection, follow-up and customer segment; no spam. |
| M6 Paid-trial validation | Days 46–60 | Offer a bounded paid trial; aim for first paid project; record scope, price agreed, footage permission, due date, revision limit, delivery and customer feedback. If no sale, document a structured diagnosis of skill, segment, portfolio, offer and outreach. |
| M7 Delivery/retention | Days 61–75 | Standard intake→edit→review→delivery process; track editing time and revision causes; offer recurring package only when value and capacity support it. |
| M8 Day-90 decision | Days 76–90 | Review samples/quality, prospects, replies, interested leads, trials, revenue actually received, expenses, edit time, effective hourly return, repeat interest and segment results; decide continue, improve, change segment, pause or pivot. |

The programme uses Learn for editing/marketing/sales lessons; Plan for milestones, tasks and time blocks; Vault for samples, permissions and reusable client playbook; You for competency evidence; Venture/finance records only after canonical ownership is proven. Content production is a linked but distinct project: initial target 2 short posts/week plus one weekly breakdown. Views are not income or mastery.

## 33. J-08 Venture idea → customer → offer → delivery → finance review

Opportunity and segment → evidence/hypothesis → smallest experiment → prospect/interaction log → offer with scope, exclusions, price hypothesis, timeline and terms → won/lost outcome → link delivery to canonical Plan project/tasks/blocks → record actual time, costs, payments and feedback → review margin/retention/repeatability → continue/pivot/pause/archive → save reusable playbook.

**Pass condition:** expected revenue != received cash; gross revenue != profit; unpaid proposal != sale; currency explicit; refund/expense history not erased.

## 34. J-09 Life Ledger item → Plan → reminder

Create/install record in correct realm → cadence/due state computed by Life Atlas/Ledger authority → user chooses task/block/reminder projection → existing reminder engine schedules → log updates canonical Ledger item → Today/Plan show projection.

**Pass condition:** one due-date owner, no duplicate reminder engine, Direct Boot and permission failures preserved.

## 35. J-10 Journal → optional learning bridge

Write locked/private Journal → no default search/AI inclusion → optional existing bridge may propose a neutral action based only on approved metadata or a user-selected excerpt → user explicitly creates a separate non-private note/practice prompt → source link retained, but full text is not silently copied.

**Pass condition:** locked content excluded from search/AI and scoring; opt-in can be withdrawn.

## 36. J-11 Career skill → portfolio → proof

Choose competency and observable work sample → Learn foundations/practice → Plan project tasks/milestones → create artifact → Vault/portfolio stores artifact and provenance → feedback and public-display permission recorded → You evidence references artifact/attempt history.

**Pass condition:** course completion alone cannot confer professional-level skill; sharing is explicit.

## 37. J-12 Backup/restore continuity

Backup before migration → validate integrity/encryption → preview restore and conflicts → user confirms → rollback remains possible → all learning/profile/venture/finance/plan/vault/relation data survives restore.

**Pass condition:** no data loss; unknown content versions preserved or quarantined; existing journal encryption and settings remain valid.

---

# Part VI — Screen-level UI and interaction contracts

## 38. Shared design rules

Use the existing `CairnDesignKit` and semantic theme tokens; obey the approved Warm Organic Editorial direction and `AGENTS.md`. Do not hardcode palette values. Mobile-first at 360dp; adaptive layout only after testing. Minimum targets 48dp, TalkBack semantics, system bars/IME, 1.0–2.0 font scale, dark theme, reduced motion and accessible contrast. One clear primary action per screen. Prefer focused lists, outlines, timelines and structured detail over decorative nested cards.

Every screen needs designed empty, loading, error, offline, locked, permission-denied, low-energy and returning-after-gap states. Durable changes go through the established ViewModel/repository path; Compose local state is transient only.

## 39. Today screen contract

Header: date/context, energy mode, search, reminder entry point. Main body in priority order: next action; current/next block; essentials (minimum/standard/stretch); small recall preview; pinned Vault cue/playbook; optional check-in; compact active-path progress only when actionable. Provide complete/pause/replan/schedule/open practice/log time/capture. Never dump all analytics, courses, tasks or Ledger data here.

## 40. Plan screen contract

Day timeline; Week capacity/commitments; Horizon goals/projects/dependencies; Projects view; unscheduled inbox; reschedule/recovery view. Project details show intended outcome, status, milestones, tasks, learning/skills, linked blocks, resources, finance/venture relations and review. Use one source for planned/actual time. Handle timezone/date changes, alarm permissions and missed plans without punitive debt.

## 41. Learn screen contract

Overview with multi-path strip and domain filters; discover/catalog; path detail with outline/prerequisites/stage/evidence; lesson detail with objectives/explanation/examples/misconceptions/sources/practice/recall; practice player with prompt/steps/timer/answer/rubric/feedback/retry; recall queue; Skill Tree (Outline default, Map optional); resource detail with local/external availability, playlist, bookmark, timestamp notes and offline fallback.

## 42. Vault screen contract

Overview and type filters; Playbooks with guide structure, step mode, rehearsal and use logs; Notes/Concepts with source and cross-links; Life Ledger with the 12 realms/tracker types/due attention/history; private Journal with existing lock/encryption; later Recordings with explicit permission on user action only. Never conflate these object types.

## 43. You screen contract

Self-understanding/profile; values compass; competency/evidence; insights/reviews with source/time range/missing-data/correlation caveat; future Studio/Extensions; future AI Gateway; privacy, backup/restore, settings, accessibility and diagnostics. Profile is a revisable self-model, not Journal or curriculum.

## 44. Global capture/search contract

Global `+` capture routes to canonical owner for Task, Time Block, Project, Note, Concept, Resource, Practice Attempt, Journal Entry, Life Ledger item and (only after approved model design) Business Record. Search includes only approved non-private items, respects privacy labels and opens canonical records. Locked Journal and private voice content are excluded. Back-stack and scroll restoration must be deterministic.

---

# Part VII — Data, finance, privacy and security

## 45. Data architecture method

Before defining any model, answer: equivalent exists? current writer/engine? ViewModel/repository? persistence path? source of truth if mirror differs? IDs/consumers? delete/archive/restore/import semantics? history? privacy? tests?

Do not add a Room table, giant AppState blob, arbitrary companion-store key, DataStore payload or Compose-only durable state by convenience. Record ownership and migrations first. Version systems remain distinct: Room v5; AppState.v 23; `.clx` package version; `.cxext` schema/runtime version; content version.

## 46. Migration policy

No destructive migration; do not add `fallbackToDestructiveMigration`. No Room v6 until `TD-01` and `P3-GATE-04` pass. Create verified pre-migration `.scb` and anonymised golden Room v5 fixture. Define deterministic state_vault/mirrored-table/companion-store conflict rules. Verify counts, stable IDs, relation endpoints, timestamps, encrypted payloads and round-trip restore. Preserve legacy snapshot until approved retirement. Unknown object/package types must be retained or quarantined, never silently dropped.

## 47. Privacy matrix

| Data type | Default visibility | Search | AI | Backup/export |
|---|---|---|---|---|
| Public curriculum | App-local | Yes | Task-scoped draft use allowed, source-labelled | Include |
| Learning attempts | User-private | Limited metadata | Selected context with consent | Include |
| Self-profile | Sensitive/private | User-controlled | Excluded by default; selected item only with explicit consent | Protected backup |
| Journal | Locked/private | Exclude while locked | Never silently read/upload; explicit selected excerpt only | Existing encrypted policy |
| Voice | Highly sensitive | Exclude | No default STT/AI; explicit opt-in per action | Exclude by default unless changed by policy |
| Contacts/relationship notes | Sensitive | Minimal metadata | No third-party profiling; explicit field only | Protected backup |
| Finance | Highly sensitive | User-controlled | No external transfer by default | Protected backup; never credentials |
| Business customer records | Confidential | User-controlled | Selected non-sensitive data only with consent | Protected backup |
| Public portfolio | User-selected public | If explicitly public | May be used for requested draft | User-selected |

AI must show selected context, destination/provider, purpose and sensitivity; require confirmation for sensitive records. Never include locked Journal, voice, finance or contacts by default. AI output is a draft/proposal; no direct state mutation before validation and user confirmation.

Voice permission is requested only after user starts a workflow requiring it; denial is recoverable; local encrypted storage/deletion/playback; no inference of confidence, honesty, intelligence, charisma or mental state.

## 48. Financial record correctness

If the audit proves a real transaction ledger is missing, define amount, currency, category, effective/created date, paid/committed/expected, personal/business distinction, payment/account label (not credentials), recurring status, linked venture/project, receipt/reference, notes, reconciliation and audit history. Define transfers/refunds explicitly. Use explicit sign convention and rounding.

Separate: revenue received vs expected; paid expense vs commitment; gross revenue vs profit; cash vs net worth; budget vs actual; personal vs business; BDT vs foreign currency; estimated vs verified. Manual entry first. No bank credential storage, scraping, automatic payment execution or brokerage action by default.

---

# Part VIII — Milestones, rollout, verification and governance

## 49. First integration vertical slice

Prove one complete whole-app learning loop before launching a giant domain catalogue. Recommended slice: **Assertive Boundaries Under False Urgency**.

1. Find lesson in Learn using current Personal Development content/engine.
2. Read full offline explanation with source/evidence label and limits.
3. Complete a scenario exercise.
4. Save a non-private Vault Playbook/Concept cue.
5. Pin the cue to Today.
6. Schedule a 20–25 minute practice block through existing Plan/time-block owner.
7. Complete attempt and log neutral outcome.
8. Derive evidence stage only under approved competency rules.
9. Add recall to canonical queue.
10. Restart/process death; verify complete chain persists.
11. Backup/restore where current approved gates permit.

Do not include AI, voice, extension runtime, cloud sync or Room v6 migration in this first slice.

## 50. Gated implementation sequence

The current governance says Stage 1–5 implementation is not authorised. These are target phases only and must be reconciled against the current `PRODUCT_ROADMAP.md` and actual gate evidence.

| Phase | Scope | Deliverables | Exit gate |
|---|---|---|---|
| G0 | Read-only baseline reconciliation | Inventory, cohabitation/preservation map, canonical ownership, route mapping, requirement traceability, journeys, risks and decisions | Owner review; no unowned requirement or contradiction. |
| G1 | Stability/data readiness | Resolve Stage 0 blockers, green required Android build/unit/lint/emulator CI, release signing evidence, golden Room v5 fixture, Theme decoupling plan | All P3 gates satisfied and explicit Stage 1 authorisation. |
| G2 | Canonical foundations | Room migration spike, data ownership, relation graph contract, shared review/evidence model, `.clx` validation | Migration fidelity, integrity tests, rollback proof, explicit approval. |
| G3 | Cohesive shell + first slice | Approved navigation and route mapping; Today/Plan/Learn/Vault/You integration; J-02 slice | Device, process-death, accessibility, low-energy and backup journey pass. |
| G4 | Whole-life content/profile | Self-understanding, psychology, behaviour, emotion, communication and foundational learning upgrades; body/career paths | Content quality, evidence and end-to-end tests; no duplicate engines. |
| G5 | Career/money/business | Venture workflow, 90-day video editing path, portfolio, outreach, delivery, money records, BDT/multi-currency | J-07/J-08/J-11, financial correctness and privacy review. |
| G6 | Vault/practical life | Fieldbook/Life Atlas integration, Playbooks/Life Ledger, Journal protection | Data reconciliation, links, process death and backup/restore. |
| G7 | Extensions/AI replacement | Bounded `.cxext`, task-scoped AI Gateway, proposal confirmation | Threat model, quotas, data isolation and consent tests; OD-02/03 gates. |
| G8 | Voice/future packs | On-demand local voice practice, objective DSP, opt-in STT and more `.clx` packs | Permission denial, deletion, interruption, process death, privacy/device tests. |

## 51. Content rollout priorities (not access restrictions)

**Priority A:** self-understanding foundations; psychology/cognitive science; human behaviour/social dynamics (defensive framing); emotional skills; habits; critical thinking; communication/boundaries; existing English Studio audit/link; foundational mathematics/logic; computer/programming foundations; practical financial literacy/first-income; career/professional skills.

**Priority B:** relationships/conflict repair; sleep/movement/strength/mobility/nutrition; writing/photography/design/video; sales/customer research/service business; AI literacy/automation/software architecture; life admin/home systems/digital safety.

**Priority C:** user-created/imported `.clx` for advanced mathematics/science/CS, economics, entrepreneurship, languages, creative subjects and personal interests. User may create custom paths at any time.

## 52. Acceptance checklist

### Architecture
- [ ] Every current route/hub has a target, deferred status or owner-approved retirement.
- [ ] Every persisted record has preservation/migration decision.
- [ ] Every feature has one canonical owner and screen-to-data contract.
- [ ] No duplicate task/goal/project/calendar/journal/library/review/habit/reminder engine.
- [ ] Typed relation contract and privacy propagation defined.

### Experience
- [ ] Multiple active domains/paths visible simultaneously.
- [ ] Beginner can identify one next action without configuring a complex taxonomy.
- [ ] Outline default and map optional over same data.
- [ ] Low-energy affects Today/Plan/Learn.
- [ ] Returning-after-gap avoids punitive backlog.
- [ ] Empty/loading/error/offline/locked/permission-denied states defined.
- [ ] 360dp, font 2.0x, TalkBack, dark mode and reduced motion tested.

### Learning
- [ ] Each delivered lesson has prerequisites, objectives, explanation, example, limits, source label, practice, rubric and recall.
- [ ] Opening content does not imply mastery.
- [ ] Application requires evidence; retention has delayed signal.
- [ ] Private reflection excluded from scores/recommendations.
- [ ] Multiple paths work at once.

### Money/business
- [ ] Personal/business records distinct; BDT and multi-currency correct.
- [ ] Revenue/expected revenue/expense/profit/cash/net worth distinct.
- [ ] Customer outreach not spam-based; rights/permissions captured.
- [ ] Milestone completion links to actual artifact/conversation/delivery/payment evidence.
- [ ] No guaranteed income promise.

### Privacy/reliability
- [ ] Locked Journal excluded from search/AI.
- [ ] Voice permission only on user action.
- [ ] AI context explicitly shown/consented.
- [ ] Keystore, PIN/biometric, encrypted backup, Direct Boot alarms unchanged.
- [ ] Process death and backup/restore tested.
- [ ] No Room migration without golden fixture and migration tests.

## 53. Test matrix

| Area | Unit/contract | Integration/UI | Device/runtime |
|---|---|---|---|
| Navigation | Route IDs/back-stack contract | Every current route/hub, nested details, deep links | Back, process death, font scale |
| `.clx` | Manifest/IDs/prerequisites/version | Import/preview/install/update/clone/uninstall | Offline, corrupt package, low storage |
| Learning | Evidence stages, duplicate submissions, recall scheduler | Lesson→practice→Plan→evidence→recall | Process death, backup/restore |
| Self profile | Provenance/confidence/conflicts/version | Create/edit/review/link | Privacy, lock and export |
| Journal | Encryption, lock, exclusion from search/AI | Locked/unlocked/selected excerpt | Process death and backup |
| Plan | Task/goal/block invariants and time zones | Schedule from learning/business/Ledger | Alarm permission, reboot, offline |
| Business | Stage transitions, dedupe, proposal/pricing calculations | Opportunity→lead→offer→delivery→review | Process death/export/restore |
| Finance | Currency arithmetic, transfer/refund, rounding, ledger | Personal/business reports | BDT/multi-currency/locale |
| Body/wellbeing | Units/ranges/safety invariants | Learn→routine→Plan→Today→record | Permissions/offline/accessibility |
| Relations | Endpoint integrity/orphans/archive/delete | J-01..J-12 links | Restore/migration |
| Web boundary | Contract tests only where Web remains | Approved thin companion features | Honest offline/privacy state |

All tests must assert behaviour; source-text scans are supplemental only. Never weaken or delete tests to achieve green.

## 54. Required architecture documentation before code authorisation

Proposed new non-conflicting package: `docs/product/integration_v4/`. Do not overwrite existing governed specs. Required files:

1. `README.md` — status/authority/index/stop condition.
2. `CURRENT_APP_FEATURE_INVENTORY.md` — exact source feature inventory.
3. `COHABITATION_AND_PRESERVATION_MATRIX.md` — current→target disposition.
4. `CANONICAL_DATA_OWNERSHIP.md` — one owner/write path per record family.
5. `WHOLE_LIFE_INFORMATION_ARCHITECTURE.md` — routes, navigation and screen ownership.
6. `CROSS_DOMAIN_RELATIONSHIP_MODEL.md` — typed links and privacy propagation.
7. `FEATURE_REQUIREMENTS_TRACEABILITY.md` — user needs→source→gap→plan→test.
8. `USER_JOURNEYS_AND_SCREEN_CONTRACTS.md` — J-01…J-12 state transitions.
9. `CURRICULUM_AND_CONTENT_GAP_REGISTER.md` — exact existing/partial/missing content.
10. `MONEY_AND_VENTURE_WORKSPACE_SPEC.md` — business/finance gap analysis and exact workflows.
11. `DATA_MIGRATION_AND_PRIVACY_RECONCILIATION.md` — dual representation, backup and sensitive data.
12. `IMPLEMENTATION_ROADMAP_AND_TEST_GATES.md` — dependencies, real gate statuses and stop conditions.
13. `OPEN_DECISIONS_AND_RISKS.md` — options, evidence, consequences and owner choices.

Every claim references repo path/symbol or is marked assumption/unverified. Include a concise executive summary of the ten largest integration findings.

## 55. Explicit non-goals

- No separate “Whole Life” module owning duplicate data.
- No root tab for each domain.
- No money-only dashboard with a second task/project/transaction store.
- No larger GrowthScreen or SanctuaryViewModel monolith.
- No Room/schema/security/manifest/signing/Direct Boot changes outside gates.
- No deleting legacy feature data during renaming or migration.
- No unbounded agents, MCP additions, arbitrary code extensions, WebView or DEX loading.
- No mental-state inference or fixed personality labels.
- No coercive manipulation curriculum.
- No guarantees of psychological, health, income or investment results.
- No invented educational sources or fake completion claims.
- No Web parity expansion against OD-05.
- No commit, push, deployment or GitHub setting change.

## 56. Stop condition and definition of done

Current governance marks Stage 1–5 implementation as unauthorised. The immediate task is documentation and architecture reconciliation only. Stop before app source/test/schema/migration/security edits. If the checked-out authority changed, cite it and request the required explicit stage authorization.

V4 is complete only when source evidence answers: what Cairn already does; what is complete/partial/hidden/duplicated/unverified/missing; which model/engine owns each record; how each feature appears across Today/Plan/Learn/Vault/You; how IDs/relations/privacy/progress stay consistent; how existing user data/backups survive migration; how custom subjects/domains are added without bespoke engine code; the exact vertical slice, dependencies, gates and tests; and which owner decisions remain.

**Final test:** If the design could have been written without reading Cairn's current source, it is not repository-aware. If a developer cannot name the current owner, data path, journey and acceptance test for each requirement, it is not precise enough.
