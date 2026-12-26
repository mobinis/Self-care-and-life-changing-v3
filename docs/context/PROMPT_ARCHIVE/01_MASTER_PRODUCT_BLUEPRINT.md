
# Cairn — Master Product Blueprint

**Status:** Owner-approved product target; implementation not yet authorized merely by this document.

**Product type:** Native Android personal life-management, learning, capability-development and progress-evidence ecosystem.

**Primary design mode:** Hybrid — guided where foundations matter, flexible where exploration matters; calm daily environment with immersive learning and visual progression; curated foundations plus personal resources.

---

## 1. Product identity and purpose

### 1.1 What Cairn is

Cairn is a connected personal environment for four interdependent jobs:

1. **External life-management system:** hold responsibilities, decisions, priorities, goals, projects, time, resources, routines, personal records and life administration so the user does not have to keep everything in working memory.
2. **Personal learning environment:** teach subjects from first principles, expose prerequisites, connect concepts, support multiple learning modes, and turn information into understanding.
3. **Capability-development system:** convert knowledge into deliberate practice, realistic application, feedback, assessment and demonstrated ability.
4. **Visible life and progress record:** preserve meaningful actions and artifacts so effort, work, learning and change are observable over time.

Cairn is not merely a productivity app, habit tracker, journal, course catalog, second brain, fitness tracker, finance app, or collection of domain-specific hubs. It combines the useful parts of those systems through shared records and workflows.

### 1.2 The three connected operating systems

- **Life OS:** understand, organize, manage and improve important areas of life.
- **Learning OS:** learn from foundations, build knowledge, practise, apply and develop capabilities.
- **Progress OS:** record meaningful activity, completion, knowledge, skill, outcomes and consistency with evidence.

These are conceptual systems, not three separate apps or databases. They share canonical records, actions, relationships, search, identity, privacy and progress history.

### 1.3 Seven pillars that must not be compromised

1. Self-understanding: understand current circumstances, patterns, needs, strengths, values and areas for development.
2. Fundamentals-first learning: learn from foundations through advanced understanding, with prerequisite visibility and several teaching methods.
3. Real capability development: move beyond reading and completion into deliberate practice, application and demonstrated performance.
4. Whole-life management: organize responsibilities, time, goals, projects, health, money, relationships, work and personal life.
5. Visible progress and evidence: preserve the history of real work and actual improvement.
6. Cognitive accessibility: reduce memory demands, task-initiation friction, information overload and the cost of restarting.
7. An engaging personal environment: coherent visual identity, useful visualizations, satisfying interactions, personalization and meaningful rewards.

### 1.4 Core product principle

> Nothing important should disappear, nothing meaningful should go unrecorded, and nothing should be considered learned or improved without an appropriate level of evidence.

### 1.5 Product principles

- Capability over collection: the goal is what the user understands and can do, not how many items are stored.
- Evidence over vanity metrics: completion, XP and activity are not proof of competence.
- Guided first, customizable second: give a useful starting path; allow exploration and control.
- One mental model, no hub soup: one coherent navigation and shared systems.
- Low-energy support is structural: recovery, flexible workload and forgiving rescheduling are normal behavior.
- Private and offline-first by default: essential capabilities work locally; personal data stays protected.
- Earned complexity: reveal detail progressively; do not force configuration before value.
- Content honesty: never fabricate resources, authors, citations, media, outcomes or progress.
- Personal autonomy: the user decides goals, identity, values and priorities; AI can suggest but not silently decide.
- Cultural and personal flexibility: examples, resources and lifestyle packs should not impose a single culture, ideology, religion or life plan.
- No punishment for interruption: no lost mastery, shame, streak debt or permanent backlog growth.
- Android-first: one primary native product, not parallel interface implementations.

---

## 2. Product architecture and navigation

### 2.1 Five root destinations

| Destination | Mental model | Main question | Owns |
|---|---|---|---|
| **Today** | Act now without overwhelm | What matters now? | Daily orientation, next action, daily plan, quick execution, current state |
| **Plan** | Coordinate direction and commitments | Where am I going and how will I get there? | Goals, outcomes, projects, tasks, calendar, time blocks, routines and reviews |
| **Learn** | Develop understanding and capability | What am I learning and practising? | Subjects, learning paths, concepts, lessons, exercises, practice, recall and assessments |
| **Vault** | Preserve and retrieve information | What should I retain and use? | Capture inbox, notes, concepts, resources, playbooks, personal records and private journal |
| **You** | Understand development and the system | Who am I becoming and what is changing? | Profile, life assessment, values, competencies, evidence, insights, preferences, privacy and settings |

No root tab for English, Psychology, Money, Business, Fitness, Habits or Extensions. Those are domains/workspaces within these destinations.

### 2.2 Global chrome

Persistent but calm controls:

- Global Capture (`+`) reachable from any root destination.
- Universal Search.
- Low-energy/rest mode switch.
- Reminders/alarms access.
- Quick Lock when privacy lock is enabled.
- Contextual navigation back to the origin of a linked record.

Do not overload the top bar. Actions not used daily belong in contextual menus or settings.

### 2.3 Destination-level structure

**Today**
- Overview / Now.
- Agenda / Next.
- Routines and essentials.
- Focus / active session.
- Daily evidence / Pulse.
- Calm reset and recovery.

**Plan**
- Day.
- Week.
- Horizon (goals, outcomes, milestones, recurring life commitments and upcoming dates).
- Projects.
- Systems / routines.
- Calendar and alarms as appropriate.

**Learn**
- Paths (guided, custom and imported).
- Subjects / foundations.
- Concepts and prerequisites.
- Practice (exercises, scenarios, drills and assessments).
- Recall queue.
- Resources / videos.
- Import and curriculum catalog.
- Skill/curriculum map.

**Vault**
- Inbox / capture processing.
- Notes and concepts.
- Resources.
- Playbooks.
- Life Ledger (life assets, responsibilities, trackers and admin records).
- Money (optional visible workspace).
- Venture (optional visible workspace).
- People (optional, privacy-isolated).
- Journal (private, lockable and AI-isolated by default).
- Recordings and attachments where enabled.

**You**
- Personal profile and identity.
- Life map / assessments.
- Competence / skill tree.
- Evidence archive.
- Insights and reviews.
- Preferences / accessibility.
- Domains and module visibility.
- Backup, restore, lock, privacy and AI permissions.

### 2.4 Global Capture

Capture should take seconds and should not require the user to know the final destination. Initial capture types:

- Thought or idea.
- Task / responsibility.
- Goal / aspiration.
- Learning question.
- Concept / note.
- Resource / video / book / article.
- Practice session / activity log.
- Journal / reflection.
- Mood or wellbeing observation.
- Expense / income (when Money is enabled).
- Business opportunity / lead / venture idea (when Venture is enabled).
- Person / relationship note (when People is enabled).
- Important event / milestone.
- Voice memo.
- Photo, document or attachment.

Every capture must be durably saved first, then optionally classified, connected, scheduled, converted, or archived. AI classification is optional and must never silently transform or discard the original capture.

### 2.5 Universal search and relationship navigation

Search authorized data across goals, projects, tasks, skills, subjects, courses, lessons, concepts, notes, resources, journal (only if unlocked and explicitly included), records, events and evidence. Search results should reveal relevant relationships, not just isolated text matches.

Example: searching for “active listening” can show the skill, prerequisites, lessons, saved resources, exercises, practice attempts, authorized reflections, real-world applications and current assessment. Every result must open the canonical record. Do not duplicate records for search.

Privacy filtering is mandatory at the index/query layer. Locked Journal, private Recordings and restricted Finance or People records must not leak through snippets, autocomplete, related-result previews or AI context.

---

## 3. Shared foundation features

### 3.1 Life map and personal assessment

**Purpose:** give the user a visual, revisable picture of current life circumstances and areas of attention.

Required:
- Customizable life domains and subdomains.
- Guided initial whole-life assessment.
- Baseline assessments for individual capabilities.
- Current circumstances, constraints and responsibilities.
- Strengths, weaknesses/areas for development, interests and values.
- Life satisfaction and subjective wellbeing check-ins.
- Focus areas and explicitly deprioritized areas.
- Assessment confidence: known, estimated, uncertain, not assessed.
- Historical assessments and time-based comparison.
- User notes and assessment provenance.
- A clear distinction between a low score and an unassessed domain.
- No automatic conversion of a low score into a task or pressure signal.

Visual: Life Wheel / editable life map with visible “not assessed” states and optional trend history. It is a reflection tool, not a scientifically validated diagnostic instrument.

### 3.2 Personal profile and self-understanding

A private, editable profile that grows from user-provided observations, not automated identity claims.

Fields/records can include:
- Values and principles.
- Interests, motivations and aspirations.
- Strengths and areas for development, with evidence.
- Preferred ways to learn.
- Sources of energy and friction.
- Difficult situations and contextual triggers.
- Routines, preferences and constraints.
- Decision-making patterns.
- Important personal history and milestones.
- Behavior the user wants to change.
- Boundaries and non-negotiables.

Every assertion should carry provenance: user-stated, user-confirmed, measured/observed, imported, or AI-suggested/unconfirmed. AI interpretation must never be silently promoted into fact.

### 3.3 Universal capture and external memory

Capture quickly; organize later. Requirements:
- Persistent inbox.
- Auto-save and draft recovery.
- Attachments and voice memo support where enabled.
- Duplicate detection/suggested linking, never destructive merge without approval.
- Inbox triage: classify, link, schedule, convert, archive, delete.
- Recent and deferred items.
- Searchable history.
- Restore and backup coverage.

### 3.4 Universal search and relationship browser

- One search entry point.
- Filters by type, domain, date, status and privacy.
- Recent searches and recent records.
- Result context and related records.
- Search within a subject, path, project or Vault collection.
- Offline index for local records.
- Optional full-text indexing; private tiers excluded until allowed/unlocked.

### 3.5 Shared notifications, reminders and alarms

One reminder policy and scheduling system. Support one-time, recurring and multi-day reminders, quiet hours, time-zone and daylight-saving correctness, missed-reminder handling, Direct Boot behavior where already supported, health diagnostics and clear permission states. Do not create separate module-specific notification engines.

---

## 4. Whole-life domain catalogue

The user approved the complete domain set. The domains are configurable. They should be visible as life areas and as curriculum/workspace content, not separate root applications. The following 12 top-level realms preserve the original blueprint; the 17 curriculum areas in §5 provide additional content granularity.

### Domain 1 — Mind, psychology and self-understanding

**Purpose:** understand thinking, emotion, reaction, decision-making and behavior.

Capabilities and features:
- Self-awareness: thoughts, emotions, needs and recurring patterns.
- Emotional literacy: name emotions, triggers, intensity and context.
- Emotional regulation: learn and practise appropriate regulation strategies.
- Cognitive psychology: attention, memory, perception, learning and reasoning.
- Behavioral psychology: conditioning, reinforcement, motivation and behavior.
- Cognitive biases and assumption testing.
- Self-concept, identity beliefs, confidence and self-respect.
- Stressors, stress response, coping and recovery.
- Subjective mental wellbeing tracking.
- Resilience, adaptability and recovery.
- Decision-making, uncertainty, trade-offs and consequences.
- Personal pattern logs, contextual observations and reflection.
- Beginner-to-advanced guided curriculum, exercises, scenario practice and reassessment.

Safety: education, self-reflection and supportive coping only; no diagnosis, treatment claims or substitute for professional mental healthcare. Use appropriate support signposting when a situation exceeds self-help. Never infer a diagnosis from journaling or behavior patterns.

### Domain 2 — Communication, social intelligence and relationships

**Purpose:** understand people, communicate clearly and manage relationships respectfully.

Capabilities:
- Clear speaking and thought organization.
- Active listening.
- Asking useful questions.
- Conversational context and turn-taking.
- Nonverbal communication, body language and facial expressions (with uncertainty caveats).
- Emotional awareness and empathy/perspective-taking.
- Assertiveness and boundaries.
- Conflict resolution and difficult conversations.
- Negotiation and ethical persuasion/influence.
- Public speaking, storytelling and presentation.
- Social confidence and relationship maintenance.
- Social psychology, attribution, group dynamics, power, status, trust and cooperation.
- Manipulation/coercion literacy: recognize and defend against pressure, deception, gaslighting, guilt tactics, false urgency and exploitative power dynamics.
- Ethical communication and respect for autonomy.

Safety: teach recognition, prevention, boundaries and ethical influence. Do not generate coercive scripts, exploitation tactics or manipulation playbooks.

### Domain 3 — English and language development

Keep English language acquisition and fluency practice distinct from general interpersonal communication.

Capabilities:
- Initial proficiency assessment.
- Grammar from first principles.
- Vocabulary, word families and usage.
- Pronunciation, phonetics and intelligibility.
- Listening comprehension.
- Speaking fluency and spontaneous speech.
- Sentence construction.
- Reading comprehension and writing.
- Everyday, social and professional conversation.
- Presentation and storytelling.
- Accent-respectful feedback; no accent shaming.
- Personal error notebook and vocabulary collection.
- Spaced repetition and recall.
- Text-to-speech, playback, user-authorized recordings and comparison where permissions permit.
- Speaking rubrics and progress assessments.

**Personal error intelligence:** repeated errors are connected to prerequisite grammar, vocabulary, pronunciation or listening concepts; generate targeted practice and reassess. Do not claim voice analysis detects intelligence, confidence or character.

### Domain 4 — Physical health, fitness and body

Capabilities:
- Fitness baseline and user-defined goals.
- Strength, cardiovascular fitness, mobility and flexibility.
- Posture and movement education.
- Exercise programs, templates and logging.
- Technique library, progressive training and workout history.
- Recovery, rest days and limitations.
- Sleep tracking or manual sleep logs.
- Subjective energy check-ins.
- Nutrition education, meal planning, food records and hydration reminders.
- Optional body measurements and personal records.
- Injury/limitation notes and appropriate cautions.

Safety: general education and tracking, not diagnosis or treatment. Avoid universal prescriptions; respect limitations and encourage qualified care for medical concerns.

### Domain 5 — Appearance, grooming and personal presentation

Capabilities:
- Hygiene routines.
- Skincare education and user-defined routines.
- Haircare.
- Clothing and style fundamentals.
- Wardrobe inventory and outfit combinations.
- Personal style exploration.
- Grooming checklists.
- Posture, presence and body-language practice.
- Occasion preparation.
- Shopping lists and wardrobe gaps.
- Outfit boards, optional before/after records and saved visual references.

### Domain 6 — Learning, knowledge and intellectual development

Capabilities:
- Reading programs and book library.
- Video, article, podcast, course and research library.
- Research projects and source evaluation.
- Notes and concept capture.
- Concept maps and prerequisite graphs.
- Critical thinking, logic and reasoning.
- Scientific and quantitative literacy.
- Information evaluation and media literacy.
- Memory, retrieval practice and spaced recall.
- Study planning and teach-back.
- Writing and explanation practice.
- Knowledge graph and cross-domain connections.
- Learning experiments.

This is the shared knowledge infrastructure for all other domains, not an isolated course collection.

### Domain 7 — Career, business and professional development

Capabilities:
- Career direction and exploration.
- Professional capability maps.
- Portfolio and project history.
- Business idea capture and evaluation.
- Market research and customer discovery.
- Business model and offer design.
- AI automation agency development.
- SaaS and AI product development.
- Software development agency workflows.
- Digital products.
- Content creation and distribution.
- E-commerce and affiliate marketing.
- Sales, negotiation and ethical marketing.
- Lead/contact management.
- Offer development, scoping and delivery workflows.
- Business financial tracking.
- Venture milestones, reviews and retrospectives.

Represent business types as configurable ventures, not separate root applications. Link a venture to the skills, learning paths, tasks, people, resources, financial records, delivery milestones and portfolio artifacts required to execute it. Never invent demand, income, conversion or market-validation claims.

### Domain 8 — Money and financial literacy

Capabilities:
- Income and expense tracking.
- Categories and budgets.
- Recurring expenses and commitments.
- Savings goals and emergency-fund planning.
- Debt and obligations.
- Accounts, assets, liabilities and net worth.
- Cash-flow tracking and projections.
- Financial education and risk literacy.
- Investing education.
- Personal/business finance separation.
- Financial milestones and reviews.
- Multi-currency support with BDT available as a first-class currency.
- Clear distinction between received vs expected, paid vs committed, gross vs profit, cash vs net worth, budget vs actual.

Safety: educational, not individualized financial, investment, legal or tax advice; no guaranteed returns. Store currency explicitly on every monetary record. Never silently mix FX rates or currencies.

### Domain 9 — Life management and responsibilities

Capabilities:
- Tasks and projects.
- Calendar and time blocking.
- Reminders and recurring events.
- Routines and checklists.
- Household/home management.
- Document and renewal tracking.
- Maintenance schedules.
- Shopping and errands.
- Important dates and travel planning.
- Personal administration.
- Waiting-for and delegated responsibilities.
- Daily, weekly, monthly and periodic reviews.
- Flexible handling of deferred, blocked, partial and irrelevant tasks.

### Domain 10 — Identity, values and direction

Capabilities:
- Personal values, vision and long-term aspirations.
- Principles and commitments.
- Identity exploration and becoming goals.
- Strengths, interests and personal standards.
- Boundaries and non-negotiables.
- Meaningful experiences and milestones.
- Decision journal and trade-off reflection.
- Reflection on desired future direction.

Cairn helps the user clarify their own direction; it must not prescribe identity, ideology, religion, relationships or values.

### Domain 11 — Creativity, hobbies and exploration

Capabilities:
- Creative projects.
- Photography, music, writing, art and design.
- Hobbies and exploration.
- Personal experiments and experiences to try.
- Places to visit and inspiration collections.
- Creative practice logs.
- Finished-work portfolio.
- Enjoyment and exploration, not only productivity outcomes.

### Domain 12 — Safety, resilience and personal infrastructure

Capabilities:
- Important-document inventory (not insecure storage of secrets).
- Emergency contacts and plans.
- Digital-security checklists.
- Account/device security records without plain-text passwords.
- Backup and recovery status.
- Renewal and expiry dates.
- Personal risk register.
- Recovery and continuity plans.
- Privacy and data-access controls.
- Personal information export, deletion and retention controls.

---

## 5. Curriculum and content taxonomy — 17 learning areas

These 17 curriculum areas preserve the more granular repository curriculum-gap taxonomy while fitting within the 12 top-level life domains above:

1. **Self-understanding and identity:** values, strengths/weaknesses evidence, personal blind spots and identity reflection.
2. **Psychology and cognitive science:** memory, attention, perception, learning, cognitive bias, reasoning and behavioral mechanisms.
3. **Social dynamics and manipulation defense:** ethical influence, coercion recognition, boundary drills, workplace power and defensive scenarios.
4. **Emotional wellbeing and regulation:** stress, burnout recovery, grief-informed pacing, emotional triggers, coping skills and recovery support; non-clinical boundary.
5. **Habits, behavior change and self-management:** environment design, motivation, relapse recovery, procrastination mechanisms, routines and energy-aware planning.
6. **Communication:** interpersonal communication, conflict, negotiation, listening, questions and writing clarity.
7. **English:** distinct language-fluency track with grammar, vocabulary, pronunciation, listening, speaking, reading and writing.
8. **Relationships and people:** friendship, family, trust repair, boundaries, caregiving and relationship maintenance; privacy-isolated personal notes.
9. **Body, health and wellbeing:** sleep, strength, movement, nutrition literacy, ergonomics and recovery; non-medical education.
10. **Foundational education:** mathematics, logic, statistics, science, scientific method, programming and computer-science fundamentals.
11. **Creativity and content production:** storytelling, visual hierarchy, short-form pacing, hooks, editing, audio hygiene, publishing and retrospectives; no viral guarantees.
12. **Practical life and administration:** household systems, documents, maintenance, travel, emergency preparation and regional checklists.
13. **Career and work craft:** deep work, portfolio, interviewing, client communication, estimation, professional practice and ethical self-advocacy.
14. **Money, personal finance and wealth literacy:** budgeting, runway, cash flow vs net worth, debt, taxes as region-specific education, risk/return and compound growth.
15. **Business execution and freelancing/ventures:** problem discovery, offer design, outreach ethics, scoping, contracts, delivery, pricing and review; configurable 90-day short-form editing path as one optional curriculum template with milestones M0–M8.
16. **Life direction, purpose and critical thinking:** decision journals, probabilistic thinking, trade-offs, long-horizon reviews and values-led decisions.
17. **Digital and AI literacy plus custom learning domains:** privacy, verification, hallucination awareness, prompt literacy, scams/phishing, backup discipline; user-imported custom domains such as photography, Rust, design or other languages/skills.

Custom learning domains and curricula must be content packages, not hardcoded Kotlin feature modules. `.clx` learning packs are data/content bundles. If a future declarative extension format exists, keep `.cxext` strictly separate from `.clx`; no executable content inside learning packages.

---

## 6. Learning OS — universal learning engine

### 6.1 Hybrid learning model

Default experience: guided foundations, visible prerequisites and mastery checks. User may freely explore, jump ahead, or skip material when existing knowledge is demonstrated. A skipped prerequisite remains visible as “not yet demonstrated” rather than silently counted mastered.

### 6.2 Hierarchy

Subject → branch/domain → foundational concepts → prerequisite/dependency graph → modules/lessons → guided practice → independent practice → application/project → assessment/mastery/evidence.

Not every subject is linear. Concepts may have multiple prerequisites, alternative routes, related concepts, contradictions or cross-domain links. Graph must detect cycles and invalid dependencies.

### 6.3 Required lesson structure

Each substantial lesson should provide, as appropriate:
1. Why it matters and the problem it solves.
2. Learning outcomes.
3. Prerequisites and their current status.
4. Plain-language explanation.
5. First principles and underlying mechanisms.
6. Visual explanation (diagram, map, model, animation or worked example).
7. Familiar examples and unfamiliar examples.
8. Counterexamples and boundary cases.
9. Common misconceptions and why they are wrong.
10. Guided, step-by-step practice.
11. Independent practice without hints.
12. Realistic application or experiment.
13. Retrieval/recall after a delay.
14. Teach-back in the user's own words.
15. Mastery check with rubric and clear feedback.
16. Source/provenance and uncertainty status for factual claims.
17. Suggested next action and links to relevant goals/projects where appropriate.

Lesson templates can adapt by subject. A language pronunciation drill, finance concept and psychology lesson need different exercise types, but the common instructional contract remains.

### 6.4 Learning modes

- Text explanation.
- Diagrams and concept maps.
- Step-by-step walkthroughs.
- Worked examples.
- Counterexamples.
- Short video with timestamps and offline/SAF support where feasible.
- Audio explanation and text-to-speech.
- Interactive exercise.
- Scenario simulation and role-play.
- Flashcards and recall prompts.
- Q&A and teach-back.
- Practical project or real-world task.

### 6.5 User-controlled explanation modes

Available contextually in lessons:
- Explain more simply.
- Start from zero.
- Give an analogy.
- Show a diagram.
- Explain why it works.
- Give a practical example.
- Test whether I understand.
- Identify the missing prerequisite.
- Give a counterexample.
- Compare two concepts.
- Summarize without losing the mechanism.

Offline fallback must still provide saved lesson text, examples, drills and notes. AI enhancement is optional.

### 6.6 Curriculum quality and provenance

Every substantial curriculum pack/lesson should track:
- Author/creator and source.
- Source publication date when available.
- Content creation/review date.
- Subject, difficulty and intended level.
- Learning objectives.
- Prerequisites.
- Source reliability/review classification.
- Citations and references.
- Related concepts and skills.
- User notes and corrections.
- Completion state and evidence.
- Content version and import provenance.

Classify source-backed facts separately from hypothesis, interpretation, approximation or AI-generated explanatory framing. Never invent citations.

### 6.7 Practice and attempt records

A practice attempt must record the exercise/scenario, date, user response or artifact where appropriate, rubric version, result/feedback, difficulty, and links to capability/lesson/goal. Preserve the rubric snapshot so later rubric edits do not rewrite historical assessments.

### 6.8 Recall and spaced repetition

One scheduler and one recall queue across subjects. Merge existing “Things Learned” and “Recall” concepts into the unified recall system. Support SM-2 or another chosen scheduler behind one stable API. Today should surface a small manageable recall load (default guide 3–5, user-configurable) rather than an unlimited queue. Track review history and allow pause/reschedule without destroying learned items.

### 6.9 Videos and personal resources

- Save local resources and external links honestly.
- Android Storage Access Framework support for user-selected media/files.
- Playback progress and bookmarks.
- Timestamp notes linked to resources and concepts.
- Source and license information where applicable.
- Offline availability status.
- Never seed fake placeholder media as real educational resources.

### 6.10 Portable curriculum packages

`.clx` should be a safe, versioned, portable learning-content bundle with schema validation, package manifest, content provenance, resources, exercises and prerequisites. Import must reject path traversal, oversized archives, invalid schemas and unsafe content. Re-import should use a non-destructive diff: preserve user notes, attempts and progress; present changes; do not overwrite user-created material silently. Export and backup must preserve referential integrity.

---

## 7. Progress OS — activity, evidence and competence

### 7.1 Six separate progress dimensions

| Dimension | Definition | Visual representation |
|---|---|---|
| Activity | What the user did | Personal activity timeline |
| Completion | What is finished | Milestones, checklists and project completion |
| Knowledge | What the user can explain/recall | Concept mastery map |
| Skill | What the user can perform | Skill tree, competence profile and evidence |
| Outcomes | What changed in life | Before/after and outcome trend, with provenance |
| Consistency | How regularly the user engaged | Calendar heatmap and activity patterns |

Do not collapse these into a single fake percentage.

### 7.2 Activity timeline

Meaningful activity events can include:
- Lesson studied/completed.
- Practice exercise completed.
- Reading session and pages/time if provided.
- English speaking/listening practice.
- Workout or mobility session.
- Reflection created.
- Communication skill applied.
- Project milestone reached.
- Concept recorded/understood/assessed.
- Responsibility handled.
- Resource saved or processed.
- Goal reviewed or adjusted.

Record what happened, when, what it relates to and whether an artifact/evidence exists. Do not fabricate durations or completion events.

### 7.3 Suggested development states

Use a state model with the following suggested progression:

0. **Not started** — not yet explored.
1. **Discovered** — encountered or identified.
2. **Understood** — can explain the basics, supported by an appropriate check.
3. **Practised** — guided and independent practice completed.
4. **Applied** — used in a realistic or real-world situation.
5. **Demonstrated** — evidence shows reliable performance against a rubric or criteria.
6. **Maintained** — retained and applied over time.

Not all concepts/skills require every stage. A factual concept, physical skill, conversation ability and personal routine need appropriate, different criteria. The state is a helpful summary, not an absolute scientific measurement.

### 7.4 Evidence system

Evidence types:
- Work products and documents.
- Solved exercises.
- Project outputs.
- Recordings and practice submissions.
- Real-world application logs.
- Structured observations/feedback.
- Assessments with rubric snapshot.
- Reflections and user-confirmed outcomes.
- Milestones and completed responsibilities.

Evidence must retain provenance, date, linked capability, assessment criteria, privacy tier and user control. Do not call an activity “proof of skill” without the appropriate artifact or assessment.

### 7.5 Personal achievement archive

Monthly and yearly views should show tangible work: notes, projects, exercises, recordings, reflections, decisions, milestones, applications and completed work. Provide filters by life domain, skill, project, date and artifact type.

### 7.6 Progress dashboard

Show, as configured:
- Today and week activity.
- Meaningful learning/practice time when known.
- Recent completed work.
- Skills in development.
- Milestones reached.
- Projects moving forward.
- Goals achieved or reassessed.
- Domains receiving or not receiving attention.
- Historical comparison.
- Evidence of improvement.
- Significant accomplishments.

Avoid competitive framing and avoid interpreting missing data as failure.

### 7.7 Gentle gamification

Potential elements:
- Skill trees.
- Milestone celebrations.
- Badges and collections of real work.
- Level progression.
- Personal quests.
- Weekly challenges.
- Optional streaks.
- Optional XP for meaningful actions.
- Visual growth maps.
- User-defined rewards.

Rules:
- XP is never competence or evidence.
- No lost progress after missed days.
- No punitive streak loss or red backlog debt.
- No points for merely opening the app.
- No fake urgency, pressure loops, leaderboards or social comparison by default.
- No rewards for unhealthy overwork.
- Gamification must be configurable and can be disabled without losing data.

---

## 8. Today — daily command center

### 8.1 Screen job

Within seconds answer: **What is happening? What matters most? What is the next manageable action?**

### 8.2 Required content

- Day overview and context.
- Next recommended action (clearly labeled as a suggestion, not an order).
- Small set of daily priorities.
- Schedule and commitments.
- Tasks due/available.
- Active learning path and resume point.
- Practice and recall queue.
- Selected routines and essentials.
- Optional wellbeing check-in (mood, energy, stress, needs).
- Global capture.
- Visible daily progress and completed work.
- Low-energy mode.
- Recovery mode.
- Pinned playbooks and guidance.
- Optional due finance/venture summary card when those modules are enabled.

### 8.3 Adaptive daily capacity

Three levels:
- **Minimum:** tiny continuity action, typically 2–5 minutes where appropriate; should not imply that all needs can be solved in five minutes.
- **Standard:** normal realistic workload.
- **Stretch:** optional additional work when capacity allows.

The user can choose or configure the day level. Do not silently reduce important obligations or assume a check-in is mandatory.

### 8.4 Task states and missed work

Support:
- Not completed.
- Deferred intentionally.
- No longer relevant.
- Blocked / waiting.
- Completed.
- Partially completed.

A missed task does not automatically create an ever-growing overdue queue. Offer a low-friction choice: reschedule, simplify, discard, mark blocked, or reconsider the goal. Preserve history.

### 8.5 Interruption recovery

Resume exact previous context: active record, lesson position, last note/draft, selected action and next suggested step. On return after a gap, show a limited, manageable summary rather than all historic missed items. Use neutral language; no guilt.

### 8.6 Calm reset

A quick-access sheet may contain user-approved reset tools such as a breath pacer, grounding cue, urge-surfing exercise, or personal playbook. These are optional self-help aids, not crisis care or therapy replacements. Keep accessible from Today and low-energy mode without a separate root tab.

---

## 9. Plan — direction, goals, projects and time

### 9.1 Direction and goals

- Life vision and long-range direction.
- Long-term, annual, quarterly, monthly and weekly goals/outcomes.
- Outcome definition and baseline.
- Milestones, dependencies and success criteria.
- Goal review and adjustment history.
- Links to life domains, capabilities, learning paths, projects and evidence.

### 9.2 Projects

Each project supports:
- Purpose/objective and expected outcome.
- Milestones and dependencies.
- Tasks and subtasks.
- Resources, concepts and learning prerequisites.
- Time estimates and actual time.
- Status, blockers and progress.
- Notes and decisions.
- Related people/ventures when explicitly linked.
- Retrospective and output portfolio.

### 9.3 Time and calendar

- Day and week calendars.
- Time blocks and flexible scheduling.
- Focus sessions.
- Recurring events.
- Reminders and Android alarms.
- Appointment and commitment handling.
- Estimate vs actual time.
- Reschedule and defer.
- Energy-aware planning.
- Time zones, daylight saving and overnight block correctness.
- Direct Boot/Doze behavior only where supported and tested.

The calendar is an execution aid, not a requirement to schedule every minute.

### 9.4 Personal systems

- Morning/evening routines.
- Weekly, monthly and quarterly reviews.
- Maintenance systems.
- Recurring responsibilities.
- Habit experiments.
- Min/Standard/Stretch variants.
- Recovery plans when a routine stops working.

### 9.5 Goal relationships

Goals are not isolated text entries. “Become a better communicator” can link to a baseline assessment, communication capabilities, prerequisites, learning paths, lessons, practice, real-world conversation experiments, weekly actions, evidence and reassessment. A project can generate tasks, learning requirements, milestones and evidence. Changes should update views through shared canonical records, not manual duplicated edits.

---

## 10. Vault — external brain and personal knowledge system

Vault is an organized personal library, not a dumping ground.

### 10.1 Knowledge library

- Notes, concepts, definitions, questions, explanations and insights.
- Mind maps and concept relationships.
- Source references and citations.
- Cross-domain connections.
- Tags, collections, filters and search.
- Plain notes plus structured note types.

### 10.2 Resource library

Support books, videos, articles, websites, courses, PDFs, documents, podcasts, research papers, tutorials and personal references. Each item may include metadata, bookmarks, timestamps, notes, key ideas, learning objectives, offline state, related practice and linked concepts. Preserve honest source details and distinguish local files from external links.

### 10.3 Personal Journal

- Daily journal and free writing.
- Guided reflection.
- Mood/wellbeing notes.
- Difficult experiences.
- Gratitude, decisions and lessons learned.
- Personal milestones.
- Private attachments.
- Optional encryption and app lock.

Privacy requirements: field-level encryption/appropriate secure storage, clear lock state, no auto-inclusion in global search while locked, no automatic AI reads, no analytics leakage, explicit user consent before any sharing or AI processing. Backup behavior must be transparent and documented.

### 10.4 Playbooks

Practical reusable guidance linking learning to action. Examples: prepare for a difficult conversation; calm down when overwhelmed; weekly review; research a business opportunity; prepare a presentation; handle a recurring responsibility; troubleshoot a problem.

Every playbook may define:
- When to use it.
- Why it may help and source/limitations.
- Preparation/materials.
- Step-by-step instructions.
- Common mistakes.
- Quick version.
- Reflection/review afterward.
- Related skills, lessons, resources and goals.
- Pin-to-Today action.

### 10.5 Personal records and Life Ledger

- Important life events and milestones.
- Document inventory and renewal tracking.
- Home and maintenance records.
- Assets, equipment and inventories.
- Body/fitness logs and measurements if enabled.
- Food/nutrition notes where desired.
- People/relationship records if enabled.
- Personal project and work archive.
- Financial records in protected Money workspace.
- Personal history.

Support both structured records and freeform notes. Life Ledger should consolidate the useful Life Atlas functions without retaining a separate Life Atlas hub maze.

### 10.6 People workspace

Optional privacy-isolated personal contacts and interactions. Personal/family contacts must not automatically become business leads. Linking a person to a venture/client context requires explicit action. Personal notes and interaction history have a separate privacy boundary.

### 10.7 Money workspace

Optional visible workspace; supports personal and business accounts with explicit scope, transactions, commitments, budgets, currencies and summaries. Keep financial details out of general notifications, search previews and AI context unless explicitly authorized.

### 10.8 Venture workspace

Optional visible workspace for opportunities, evidence, leads, offers, client delivery, milestones, portfolio and content production. It must link to Plan, Learn, People (with explicit relationship links) and Money without turning into a second CRM/accounting database.

### 10.9 Recordings and attachments

Optional voice notes/practice recordings with permission gating, local storage, playback, user-controlled deletion/export and explicit backup policy. Avoid collecting audio unless the user initiates it and has granted relevant OS permissions.

---

## 11. You — identity, competence and system observatory

### 11.1 Personal profile

Editable user profile, values, strengths, interests, preferences, constraints and history with provenance and privacy controls.

### 11.2 Competence registry

- Capability/skill library.
- Skill tree and prerequisite relationships.
- Current development state.
- Rubric/assessment history.
- Evidence portfolio.
- Last demonstrated date and maintenance/recall needs.
- User notes and correction.
- Historical comparisons.

### 11.3 Insights

- Activity trends.
- Learning and practice patterns.
- Skill development and assessment trends.
- Goal and project progress.
- Energy and friction patterns where the user has enabled collection.
- Neglected areas without shame or assumptions.
- Milestones and output archive.
- Historical comparisons and reflection prompts.

Insights are descriptive and uncertainty-aware. Correlation is not causation. No psychological diagnosis or personality labeling.

### 11.4 Review cadence

Daily, weekly, monthly, quarterly and annual reflection; goal reassessment; learning-path reassessment; project retrospectives; life-map updates. Reviews should be short, skippable and evidence-linked.

### 11.5 Preferences and system controls

- Domain/module visibility.
- Theme and accent.
- Simple/Balanced/Detailed density.
- Home layout, favorites, pinned projects and learning paths.
- Visualization preferences.
- Focus duration defaults.
- Planning style and reminder behavior.
- Accessibility controls.
- Privacy, AI permissions and data export.
- Backup, restore and lock/security settings.

---

## 12. Cognitive accessibility and interruption-friendly UX

This is a first-class requirement and must be configurable rather than based on assumptions about any user.

### 12.1 Externalize memory

Persistent capture inbox, auto-save, draft recovery, contextual reminders, waiting-for lists, deferred tasks, recent items, exact resume state, visible unfinished work and searchable personal history.

### 12.2 Reduce task-initiation friction

A task can expose:
- A concrete action.
- Clear starting point.
- Small first step.
- Estimated duration.
- Required materials.
- Reason it matters.
- Completion condition.
- A “Start” action that opens the relevant record directly.

Example: “Study psychology” becomes “Open the conditioning lesson → read the short explanation → inspect the diagram → answer three questions → record one everyday example.”

### 12.3 Density modes

- **Simple:** very few choices, one next action and minimal surrounding detail.
- **Balanced:** practical context and a manageable number of options.
- **Detailed:** full information, controls, metrics and relationships.

These are presentation modes. Do not hide capability or create different data models.

### 12.4 Sensory and focus controls

- Reduced motion and animation intensity.
- Sound effects on/off.
- Haptics on/off.
- Adjustable contrast.
- Font size, spacing and line height.
- Optional dyslexia-friendly font where technically supported and user-selected.
- Light, dark and low-stimulation themes.
- Color-blind-friendly status representation.
- Hide distracting UI elements.
- Focus mode and optional full-screen learning.
- Configurable notifications, quiet hours and reminder frequency.

Never communicate status using color alone; include text, icon, shape or accessibility semantics.

### 12.5 Interruption recovery

Resume exact point, active context, notes and next step. On re-entry, show a concise summary of relevant unfinished items, not a giant overdue backlog. The user can choose one item, start small, or dismiss/re-plan. No guilt wording, lost progress or punishment.

### 12.6 Visible effort records

Show what the user learned, practised, created, organized, discovered, handled, attempted and completed. Do not invent or exaggerate these records.

---

## 13. Visual identity and interaction design

### 13.1 Overall character

Cairn should feel calm, tactile, editorial, exploratory and subtly game-like. It should not look like a generic corporate dashboard or a collection of unrelated consumer app templates.

The design should lower cognitive effort. Visual beauty is functional: hierarchy, clear next actions, understandable relationships and visible progress.

### 13.2 Visual language

- Warm neutral foundations.
- Restrained, distinct domain accents.
- Strong typographic hierarchy and readable section titles.
- Consistent card geometry, corner radii and spacing.
- Carefully art-directed illustrations and diagrams.
- Gradients only for selected highlights, not every card.
- Clear icons with consistent stroke/visual weight.
- Subtle depth and layering.
- Useful progress indicators.
- Responsive layouts for narrow Android screens and 2.0× font scale.

### 13.3 Domain palette proposal

| Domain | Accent identity |
|---|---|
| Psychology | Lavender |
| Physical wellbeing | Sage |
| Communication | Teal |
| Learning | Indigo |
| Career/business | Amber |
| Money | Forest green |
| Creativity | Rose |
| Life management | Slate |
| Identity/direction | Deep blue |
| Safety | Charcoal |

Colors indicate context and must not be the only status encoding.

### 13.4 Visualization selection

| Information | Visualization |
|---|---|
| Whole-life overview | Life wheel / life map |
| Skill development | Skill tree / prerequisite map |
| Knowledge relationships | Concept map / graph |
| Daily activity | Timeline |
| Weekly activity | Calendar heatmap |
| Goals | Roadmap / milestone path |
| Project work | Kanban and project timeline |
| Time | Calendar and time-block view |
| Learning progress | Curriculum map |
| Competence | Mastery profile and evidence view |
| Personal history | Milestone timeline |
| Money | Cash-flow charts, budget vs actual and category breakdown |
| Routines | Compact checklist / routine board |
| Resources | Visual library cards |

Use a visualization only when it answers a specific user question. A skill tree must show prerequisites/progress, not be decorative. Charts must not invent precision.

### 13.5 Tactile interaction

- Clear saved/updated feedback.
- Undo for destructive or hard-to-reverse actions.
- Expand/collapse details.
- Smooth transitions with reduced-motion alternative.
- Animated completion state when appropriate.
- Interactive concept maps with list/linear alternatives.
- Drag-and-drop planning with accessible non-drag alternative.
- Haptics only when enabled.
- Small milestone celebration, never blocking the next action.
- No distracting motion during focus or reading.

### 13.6 Personalization

Customizable dashboard layout, domains, favorites, paths, pinned projects, visualizations, themes, density, focus duration, planning style and notification behavior. Configuration should be gradual, not a large mandatory onboarding form.

---

## 14. AI — optional assistance, never a dependency

### 14.1 AI capabilities

- Personal learning tutor.
- Foundation/prerequisite checker.
- Socratic tutor.
- Practice/scenario generator.
- Feedback assistant.
- Resource organizer and explainer.
- Reflection assistant, only for user-authorized records.
- Planning and task-breakdown assistant.
- Review/summary assistant.
- Research assistant with sources.
- Pattern assistant with uncertainty labels.
- Capture classifier.
- Personal knowledge/relationship assistant.

### 14.2 Safety and control

- Core app works without AI, subscription, key or internet.
- Explicit permissions for data sources and each privacy tier.
- Journal is excluded from automatic AI context.
- No silent reads of recordings, finance or people records.
- Factual research answers show sources and date context.
- Uncertainty and AI-generated content are labeled.
- AI cannot fabricate completion, evidence, assessments or progress.
- AI suggestions are proposals; user confirms consequential changes.
- User can inspect/edit/reject AI classifications and drafts.
- Task-bounded requests, cancellation and local privacy boundary.
- No unbounded autonomous life-plan modification.

### 14.3 Product AI vs developer tooling

User-facing AI is a bounded optional assistant. Do not embed a sprawling MCP server, multi-agent swarm, app-wide device-control system, AI developer IDE, or OpenCode CLI into the consumer app. OpenCode is the external development agent, not a Cairn product feature.

---

## 15. Universal end-to-end workflows

Every workflow is an integration test spanning the canonical records, not a screen demo.

1. **Start learning something new:** search/capture subject → assess prior knowledge → guided foundational path → lessons/practice → recall → evidence → capability update.
2. **Develop a skill:** capability registry → prerequisites → practice plan → deliberate attempts → application → evidence → assessment → next step.
3. **Understand a personal problem:** user-led reflection/assessment → structured observations → educational explanation/supportive resources → user-selected next action → optional follow-up assessment. No diagnosis.
4. **Manage a goal:** Plan goal → outcome/milestones → project/tasks → learning requirements → schedule → activity/evidence → review and reassessment.
5. **Handle an overwhelming day:** Today → choose low-energy/recovery mode → reduce to essential manageable actions → reschedule/simplify remaining commitments → preserve history without shame.
6. **Capture an idea:** global capture → durable inbox item → classification/linking → schedule, convert to goal/project/learning, or archive.
7. **Learn from a resource:** Vault/Resource → notes/bookmarks/timestamps → concepts → exercises → recall → application → evidence.
8. **Record real-world attempt:** action/application log → linked capability/project/goal → reflection/feedback/artifact → competence review.
9. **Review progress:** activity/evidence archive → six-dimension summary → trends/uncertainty → user decision to continue/adjust/pause.
10. **Resume after interruption:** saved context → concise return summary → select one manageable action → continue without loss.
11. **Build a business:** Venture → hypothesis/opportunity evidence → customer/lead (explicit scope) → offer → project/delivery → learning and skills → Plan milestones → Money records → portfolio/retrospective.
12. **Maintain wellbeing:** optional check-in → routines and self-support playbooks → trend review → professional support signposting when needed; no clinical diagnosis.

---

## 16. Core data and architecture principles

See `03_DATA_MODEL_AND_INTEGRATION.md` for the detailed record model and ownership map. Non-negotiable principles:

- One canonical record for each entity; many links, no copies per module.
- Stable IDs and explicit typed relationships.
- Separate current state, append-only activity history and evidence.
- Domain events update projections; do not use events as an excuse to store multiple conflicting truths.
- Room is the native durable data authority for structured app records after migration design is proven. DataStore is for fast UI preferences, not duplicate domain records.
- UI/ViewModels are projections and command handlers, not independent sources of truth.
- Migrations are explicit, reversible where practical, tested against authentic fixtures and never silently destructive.
- Privacy is enforced at storage, query, search, export, backup, notification and AI boundaries.
- Core flows work offline.
- Backups are restorable, versioned, integrity-checked and user-controlled.
- Feature modules share learning, task, search, notification, evidence and relationship engines.
- Do not create parallel stores simply to avoid migration work.

---

## 17. Screen-level interaction contracts

All screens must define and implement their loading, empty, populated, error, offline, locked, permission-denied, interrupted, and destructive-confirmation states where relevant. The exact design must remain consistent with Android navigation, Back behavior, saved state and accessibility.

### Today screen

- Header: date/day context, low-energy control and a calm title.
- “Next step” card with why/estimated time and direct start action.
- Priorities in an editable small list.
- Schedule preview with access to Plan.
- Learning resume card with exact lesson position.
- Practice/recall card with capped queue.
- Routine essentials.
- Wellbeing check-in, optional.
- Daily evidence/progress area.
- Capture action.
- Calm reset / recovery entry.
- Empty state explains how to add first item without fake data.

**Illustrative first-screen composition from the earlier concept (sample figures are mock design data, never user activity):**

```text
Good morning
Balanced day
Your day, in focus.
A manageable plan, not a perfect day.

3 Done                  2 Remaining
25m Learning

Your next step — 10 min
Continue: Foundations of human behaviour
Lesson 3 · Motivation and reinforcement
45% through this learning path

Today's priorities
- Complete one English exercise
- Review today's project task
- Take a short walk

Your progress today
Learning: 25 min · Practice: 2 activities · Completed work: 3 records
```

The purpose of this composition is to emphasize the next action, visible effort and a limited number of decisions. These values are illustrative only. The real screen must render only actual persisted records and must not seed fake user progress.

### Plan screen

- Day/Week/Horizon/Projects segmented navigation.
- Day shows schedule, tasks, time blocks and actual time.
- Week shows commitments, capacity and flexible priorities.
- Horizon shows outcomes/goals/milestones and recurring life dates.
- Projects show boards, timeline, dependencies, blockers, resources and retrospectives.
- Clear reschedule/defer/reduce/cancel workflows.
- Calendar layout must work on narrow Android screens and high font scale.

### Learn screen

- Continue learning, active paths and subject search.
- Foundation/prerequisite state.
- Curriculum map and a readable outline/list alternative.
- Lesson view with objectives, explanation, visuals, examples and practice.
- Guided/independent attempt modes.
- Recall and assessment.
- Resource/video tab with timestamps and notes.
- Import and personal curriculum controls.
- Clear offline and content-provenance state.

### Vault screen

- Capture inbox and triage.
- Notes/concepts and collections.
- Resource library with filter/search.
- Playbooks and pin-to-Today.
- Life Ledger.
- Optional Money, Venture and People workspaces.
- Journal entry point with clear lock/privacy state.
- Empty states with meaningful examples, not fake sample records presented as real.

### You screen

- Personal profile and values.
- Life wheel/map.
- Competence/skill tree and evidence.
- Progress dashboard across six dimensions.
- Accomplishment archive.
- Reflection/review entry points.
- Module/domain personalization.
- Accessibility, theme, notifications, privacy, AI permissions, backup/restore and security.

### Universal capture sheet

- Opens from all root destinations.
- Minimal first step; capture text quickly.
- Type selection can be postponed.
- Auto-save feedback.
- Optional date/time/link/domain.
- Save to inbox without requiring complete metadata.
- Destructive discard has undo/recovery where feasible.

### Universal search

- One input, recent items, filters and privacy-aware results.
- Group results by record category.
- Show why each result matches and useful connected records.
- Search must not surface locked content through snippets or suggestions.

---

## 18. Feature completion standard

A feature is not complete because a Kotlin file, ViewModel or UI exists. It must have:

1. Defined user problem.
2. Defined purpose and non-goals.
3. Canonical owner and data contract.
4. Screen placement and navigation behavior.
5. Visual specification.
6. Working interactions.
7. Persistence and process-death behavior.
8. Relationships with relevant records.
9. Appropriate progress/evidence mechanism.
10. Search and retrieval behavior where relevant.
11. Accessibility behavior.
12. Offline behavior.
13. Security/privacy behavior.
14. Error, empty, locked and interrupted states.
15. Unit/domain tests.
16. Persistence/migration tests.
17. UI/instrumentation workflow tests.
18. Backup/restore behavior where applicable.
19. Visual verification at small and large font sizes.
20. Honest status and evidence.

Status vocabulary:
- Not specified.
- Designed.
- Planned.
- Implemented.
- Integrated.
- Tested.
- Verified.
- Deferred.
- Rejected.

Also maintain a visual coverage matrix of screen/state/workflow combinations tested.

---

## 19. Build sequence — full product target, controlled delivery

The complete product scope is approved, but implementation must be staged so the app remains stable. Do not build all domains in one giant change.

### Stage A — truth, cleanup and preservation
- Re-audit repository and live app.
- Capture baseline builds/tests/device behavior.
- Identify data owners and export/backups.
- Delete current React preview/companion and preview-only support.
- Remove obsolete assets and duplicate/abandoned product surfaces after migration mapping.
- Repair release/build/test infrastructure defects.
- Establish source-of-truth and feature register.

### Stage B — product foundation and coherent shell
- Canonical data ownership and migrations.
- Navigation shell: Today/Plan/Learn/Vault/You.
- Design system and accessibility foundation.
- Global Capture, Search, privacy policy and event/evidence infrastructure.
- Backup/recovery and offline reliability.

### Stage C — Life OS
- Life map and baseline assessments.
- Today, Plan, goals, outcomes, projects, tasks, calendar, routines.
- Vault, journal, playbooks, Life Ledger and reviews.
- Personal profile and life direction.

### Stage D — Learning and Progress OS
- Subject/capability registry.
- Curriculum/prerequisite graph and portable content packages.
- Lesson and practice engine.
- Unified recall.
- Assessment and evidence.
- Six-dimension progress dashboard and skill visualization.

### Stage E — domain depth
- Psychology/self-understanding.
- Communication and social intelligence.
- English (distinct language track).
- Relationships.
- Physical wellbeing.
- Appearance/presentation.
- Foundational education/intellect.
- Career and work craft.
- Business/venture/content production.
- Money and finance.
- Practical life/admin.
- Creativity/hobbies/exploration.
- Safety/resilience/digital literacy.

Domain coverage is registered from Stage B. The user must be able to capture and organize information for every domain even while deep curriculum is being authored in later stages.

### Stage F — optional advanced capabilities
- User-authorized AI Gateway.
- Pattern analysis.
- Adaptive planning.
- Advanced visualizations.
- Additional integrations and automation.
- Extended customization.

### Stage G — production hardening
- Real-device, accessibility, performance, privacy, security, migration, backup/restore and complete workflow QA.
- Remove stale code, dead assets and temporary diagnostics.
- Release readiness and documented limitations.

---

## 20. Explicit product non-goals

- No React/Vite companion or parallel preview app.
- No root-tab-per-domain navigation.
- No independent mini-app or database for every feature.
- No unlimited feature expansion without a user workflow and owner.
- No XP/coins as proof of competence.
- No punitive streak mechanics or guilt-based notifications.
- No fake resource/video seeds or fictional citations.
- No automatic clinical diagnosis or therapy claims.
- No coercive manipulation instruction.
- No financial/investment guarantees or personalized advice presented as authoritative.
- No silent AI access to private journal, recording, people or finance data.
- No embedded autonomous developer-agent suite in the consumer app.
- No destructive schema migration without verified backup and migration tests.
- No fake-green tests, hidden failures or blanket “complete” status without evidence.

---

## 21. Product success criteria

Cairn is on the right path when a user can reliably:
- Capture anything important in seconds and find it later.
- Understand current life areas and unknowns without feeling graded.
- Turn an aspiration into a goal, project, learning requirement, schedule and evidence trail.
- Learn an unfamiliar subject from fundamentals and identify missing prerequisites.
- Practise and apply a skill, then see evidence and appropriately assessed progress.
- Manage the day without an expanding backlog or rigid schedule.
- Resume after interruption with context intact.
- See tangible artifacts and historical progress.
- Manage all approved life domains without navigating a confusing maze.
- Use core workflows offline and without AI.
- Trust that personal data is private, backed up and recoverable.
- Return to an app that is stable, coherent, understandable and genuinely useful.
