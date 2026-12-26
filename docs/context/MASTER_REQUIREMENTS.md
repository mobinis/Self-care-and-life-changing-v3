# Cairn — Master Requirements (Complete Union: Foundational Prompt + Blueprint Bundle)

> **Purpose:** Single, lossless, independently usable product specification uniting **every single requirement** from:
> 1. The owner's original foundational whole-life prompt (archived in `docs/context/PROMPT_ARCHIVE/PROMPT-SRC-001_foundational_whole_life_prompt.md`; recovered from session history — see the provenance note in that file), AND
> 2. The owner-approved **CAIRN Blueprint Bundle** (`00`..`08`, `MANIFEST.txt`, `README.md`, archived in `docs/context/PROMPT_ARCHIVE/`).
>
> **Nothing from either document is silently dropped.** Where the two differ (e.g., 5-tab status or web preview disposition), the **Prompt-vs-Blueprint Reconciliation Table (§13)** records both and states the authoritative approved decision.

---

## 1. Product Identity, Operating Systems & Non-Negotiable Principles

- **One-sentence definition:** Cairn is a private, offline-first personal life and development environment that helps a person understand their life, organize responsibilities, learn anything from fundamentals, develop real capabilities, apply them in the world, and retain visible evidence of effort and change.
- **Core Product Principle:**
  > *Nothing important should disappear, nothing meaningful should go unrecorded, and nothing should be considered learned or improved without an appropriate level of evidence.*
- **Four fundamental requirements (non-optional):**
  1. **Whole-life coverage:** a place for every important area of life, with relationships between them.
  2. **Fundamentals-first learning:** understand foundations and prerequisites before advanced material.
  3. **Visible progress:** tangible evidence of what you did, learned, practised, completed, and improved.
  4. **Low-friction interaction:** externalize memory, reduce navigation/decision fatigue, and make restarting easy.
- **Three interconnected operating systems (sharing one data layer — NOT three separate apps):**
  - **Life OS:** understand, organize, manage, and improve every important area of life.
  - **Learning OS:** learn anything from foundations, build knowledge, practise, apply, and develop capabilities.
  - **Progress OS:** record meaningful activity, completion, knowledge, skill, outcomes, and consistency with evidence.
- **Seven non-compromisable pillars:**
  1. Self-understanding
  2. Fundamentals-first learning
  3. Real capability development
  4. Whole-life management
  5. Visible progress and evidence
  6. Cognitive accessibility
  7. An engaging, cozy, personal environment (visualizations, customization, satisfying interactions, meaningful rewards)
- **Approved Hybrid Defaults (`DEC-001`..`DEC-003`):**
  1. **Learning progression:** Hybrid — guided foundations and prerequisites by default, with freedom to explore and skip demonstrated knowledge (gaps remain visible and revisitable).
  2. **Visual experience:** Hybrid — calm, elegant, warm editorial daily screens + immersive, visual, subtly game-like learning and capability progression.
  3. **Learning content:** Both — built-in foundational curricula plus personal resources, external research, imported `.clx` packs, and custom paths.
- **Platform Mandate (`DEC-004`):** Native Android (`native/`, Kotlin + Jetpack Compose, `io.github.mobinis.cairn`). The React/Vite preview (`src/`) is **not** a permanent companion — it is approved for **eventual removal** after browser `localStorage` export and unique content migration (`src/data/lifeSkillsPlaybook.ts`).

---

## 2. Information Architecture & Global Chrome

### 2.1 Five Root Destinations ONLY (No Root Tab Per Life Domain)

| Root | Main Question | Primary Responsibility |
|---|---|---|
| **Today** | What matters now? | Immediate execution, orientation, next action, schedule preview, routines, learning resume, recall queue, daily evidence, low-energy & recovery, calm reset |
| **Plan** | Where am I going? | Life vision, goals, outcomes, milestones, projects, tasks, calendar, time blocks, routines/systems, reviews, reminders |
| **Learn** | What am I developing? | Subjects, paths (guided/custom/imported), foundations, concepts & prerequisite graph, lessons, exercises, scenarios, unified recall, assessments, resources/videos, `.clx` import |
| **Vault** | What should I retain? | Capture Inbox, notes & concepts, mind maps, resource library, Playbooks (pinned to Today), Life Ledger, optional Money / Venture / People, private lockable Journal, optional Recordings & attachments |
| **You** | How am I changing? | Profile & self-understanding, values/identity, Life Map / Wheel, competence registry & skill tree, evidence archive, 6-dimension progress dashboard, insights, reviews, modules, appearance/accessibility, privacy/lock, backup/restore, optional AI Gateway |

### 2.2 Global Chrome
- Persistent calm **Global Capture (`+`)** reachable from every root destination (with equivalent accessible trigger if hidden on a dense modal/editor).
- **Universal Search** (privacy-filtered at query/index layer).
- **Low-energy / rest mode** switch.
- **Reminders / alarms** access.
- **Quick Lock** when privacy lock is enabled.
- **Contextual back-to-origin** navigation across linked records.

---

## 3. Foundational Shared Infrastructure

### 3.1 Life Map & Personal Assessment
- Customizable life domains and subdomains.
- Initial whole-life assessment + baseline assessments for individual capabilities.
- Current circumstances & constraints; strengths, weaknesses/areas for development, interests, values; important responsibilities.
- Life satisfaction & wellbeing check-ins; areas to improve; areas **explicitly not focused on** right now.
- Historical assessments and comparisons.
- **Assessment confidence:** `known`, `estimated`, `uncertain`, or `not assessed`.
- **Never force rating every area.** Unassessed ≠ failing. A low score is information, **never** automatically converted into a task or pressure signal.
- Visual: **Life Wheel** with legible phone layout + accessible list alternative.

### 3.2 Personal Profile & Self-Understanding
- Values & personal principles; interests & motivations; strengths & development areas; preferred learning methods; personal goals & aspirations; sources of energy & friction; difficult situations & triggers; personal routines & preferences; decision-making patterns; personal history & important milestones; behaviors to change; personal boundaries & non-negotiables.
- **Provenance mandatory:** `user-stated`, `user-confirmed`, `measured/observed`, `imported`, or `AI-suggested/unconfirmed`. Cairn must never silently decide who you are.

### 3.3 Universal Capture & External Memory
All **16 capture types** (capture fast, organize later — no required category at save time):
1. Thought or idea
2. Task or responsibility
3. Goal or aspiration
4. Learning question
5. New concept / note
6. Resource or video
7. Book or article
8. Practice session / activity log
9. Journal entry
10. Mood or wellbeing observation
11. Expense or income (when Money enabled)
12. Business opportunity / lead / venture idea (when Venture enabled)
13. Person or relationship note (when People enabled)
14. Important event / milestone
15. Voice memo (permission-gated)
16. Photo, document, or attachment

- Persistent **Inbox**; auto-save & draft recovery; duplicate detection/suggested linking (never silent destructive merge); triage actions (classify, link, schedule, convert, archive, delete/undo); recent & deferred items; searchable history; backup coverage.

### 3.4 Universal Search & Relationship Navigation
- Searches goals, projects, tasks, skills, subjects, courses, lessons, concepts, notes, resources, journal (only if unlocked & opted in), people/records (subject to permissions), progress evidence, and financial records.
- **Relationship-rich results:** e.g. searching *"active listening"* shows the communication skill, foundational concepts, completed lessons, practised exercises, saved book, authorized journal reflections, real-world applications, and current competence assessment — opening canonical records, zero copies.
- Privacy enforcement at index/query layer (no locked snippets, autocomplete, or related previews).

### 3.5 Unified Notifications, Reminders & Alarms
- Single scheduling/reminder engine with one-time, recurring, multi-day, quiet hours, timezone/DST correctness, missed-reminder handling, Direct Boot minimal mirror, health diagnostics, and explicit OS permission states.

---

## 4. Complete Whole-Life Domain System (12 Top-Level Domains + 17 Curriculum Areas)

All domains are editable, configurable, and discoverable from the start (users can capture/organize in any domain before full curriculum authoring completes).

1. **Mind, psychology and self-understanding:** self-awareness, emotional literacy, emotional regulation, cognitive psychology (attention, memory, perception, learning, reasoning), behavioral psychology (conditioning, reinforcement, motivation, behavior), cognitive biases & assumption testing, self-concept (identity beliefs, confidence, self-respect), stress management, mental wellbeing, resilience, decision-making (uncertainty, trade-offs, consequences), **personal patterns** (recurring situations, responses, outcomes). *Boundary:* education/self-reflection/coping only; no diagnosis/therapy; signpost human support.
2. **Communication, social intelligence and relationships:** speaking clearly & organizing thoughts, active listening, asking good questions, reading conversational context, nonverbal communication, body language & facial expressions (with uncertainty caveats), emotional awareness in conversations, empathy & perspective-taking, assertiveness & boundaries, conflict resolution, negotiation, persuasion & ethical influence, public speaking, social confidence, difficult conversations, relationship maintenance, **manipulation/coercion/deceptive persuasion defense**, ethical communication & respect for autonomy. Advanced: social psychology, attribution, group dynamics, power relationships, influence, status, trust, interpersonal behavior. *Flow:* lessons → simulations/role-play → real-world experiments → reflection → reassessment.
3. **English and language development** *(kept DISTINCT from general communication)*: initial proficiency assessment, grammar from fundamentals, vocabulary & word families, pronunciation & phonetics, listening comprehension, speaking fluency, sentence construction, reading comprehension, writing, conversation practice, everyday situations, professional communication, presentation & storytelling, accent intelligibility (no accent shaming), **error notebook**, personal vocabulary collection, spaced repetition, permission-gated speech recordings, **playback & comparison of recordings**, speaking rubrics & progress assessments, and **Personal Error Intelligence** (connect repeated grammar/pronunciation errors back to the missing foundational concept and generate targeted exercises).
4. **Physical health, fitness and body:** fitness baseline, strength training, cardiovascular fitness, mobility & flexibility, **posture & movement**, exercise programs, workout logging, **exercise technique library**, progressive training plans, recovery tracking, sleep tracking, energy check-ins, nutrition education, meal planning & food records, hydration reminders, optional body measurements, **personal records**, **injury & limitation notes**, rest days & recovery plans. *Boundary:* educational only, not medical advice.
5. **Appearance, grooming and personal presentation:** hygiene routines, skincare education & routines, haircare, clothing fundamentals, **wardrobe inventory**, **outfit combinations**, **outfit boards**, optional **before-and-after records**, personal style exploration, grooming checklists, posture & presence, body language practice, occasion-based preparation, shopping lists & wardrobe gaps, personal presentation goals, saved visual references.
6. **Learning, knowledge and intellectual development:** reading programs, book library, video & article library, research projects, note-taking, concept maps, critical thinking, logic & reasoning, **scientific literacy**, **information evaluation**, memory & recall, study planning, knowledge connections, writing & explanation practice, learning experiments, personal knowledge graph.
7. **Career, business and professional development:** career direction & exploration, professional skill maps, portfolio & project history, business idea capture, market research, customer discovery, business model design, **7 explicit venture types:** (1) AI automation agency, (2) SaaS product, (3) software dev agency, (4) digital products & courses, (5) content creation/media, (6) e-commerce, (7) affiliate marketing — plus sales & negotiation, marketing & distribution, lead & contact management, offer development, delivery workflows, business financial tracking, venture milestones & post-project reviews. *Link ventures to required learning goals (e.g. SaaS → programming, product research, sales, UX, financial management).* Optional 90-day short-form editing path (`M0–M8`) is a configurable curriculum template, not a separate app.
8. **Money and financial literacy:** income & expense tracking, categories & budgets, recurring expenses, savings goals, emergency fund planning, debt tracking, financial obligations, net worth, asset & liability records, cash-flow projections, financial education, investing education, risk understanding, **personal/business separation**, financial milestones & review, **BDT first-class + multi-currency**, integer minor units, **no silent FX blending**, explicit distinctions (received vs expected, paid vs committed, gross vs profit, cash vs net worth, budget vs actual). *Boundary:* educational only, no guaranteed returns or personalized advice.
9. **Life management and responsibilities:** tasks, projects, calendar, time blocking, reminders, routines, checklists, recurring responsibilities, household management, document & renewal tracking, maintenance schedules, shopping lists, errands, important dates, travel planning, personal administration, **waiting-for lists**, **delegated responsibilities**, daily & weekly reviews.
10. **Identity, values and direction:** personal values, life vision, long-term aspirations, principles & commitments, identity exploration, strengths & interests, personal standards, boundaries, meaningful experiences, life milestones, decision journal, reflection on the person you want to become. *Non-prescriptive.*
11. **Creativity, hobbies and exploration:** creative projects, photography, music learning, writing, art & design, hobbies, personal experiments, **experiences to try**, **places to visit**, inspiration collections, creative practice logs, finished work portfolio.
12. **Safety, resilience and personal infrastructure:** important documents inventory, emergency contacts, emergency plans, digital security checklist, account & device security records (**never** plain-text passwords), backup status, important renewal dates, personal risk register, recovery plans, data privacy controls, access & deletion controls.

**17 Granular Curriculum Areas** (from Blueprint `01_MASTER_PRODUCT_BLUEPRINT.md §5`): (1) Self-understanding & identity, (2) Psychology & cognitive science, (3) Social dynamics & manipulation defense, (4) Emotional wellbeing & regulation, (5) Habits/behavior change/self-management, (6) Communication, (7) English, (8) Relationships & people, (9) Body/health/wellbeing, (10) Foundational education (math, logic, stats, science, programming, CS), (11) Creativity & content production, (12) Practical life & administration, (13) Career & work craft, (14) Money/personal finance/wealth literacy, (15) Business execution & freelancing/ventures (incl. optional M0–M8 editing path), (16) Life direction/purpose/critical thinking, (17) Digital & AI literacy + custom imported domains (`.clx` data packs, zero executable code).

---

## 5. Learning OS — Universal Engine Requirements

- **Hierarchy:** Subject → Domain/Branch → Foundational concepts → Prerequisite/dependency graph (DAG w/ cycle detection) → Modules/lessons → Guided practice → Independent practice → Realistic application/project → Assessment & mastery/evidence.
- **Worked prerequisite example (from original prompt):** *Persuasion:* Basic communication → Attention & perception → Motivation → Needs & incentives → Social influence → Persuasion mechanisms → Ethical application → Advanced negotiation.
- **17-part lesson contract:** why this matters, learning outcomes, prerequisites + status, plain-language explanation, first principles/mechanisms, visual explanation (diagram/model/animation/worked example), familiar & unfamiliar examples, counterexamples/boundary cases, common misconceptions, guided practice, independent practice, realistic application/experiment, delayed recall, teach-back in own words, mastery check with rubric/feedback, source/provenance & uncertainty, suggested next action & links.
- **Multi-modal delivery:** text, diagrams, concept maps, step-by-step walkthroughs, worked examples, counterexamples, short videos (with timestamps & honest offline/SAF state), audio/TTS, interactive exercises, scenario simulations/role-play, flashcards, Q&A, practical projects.
- **11 User-controlled explanation actions (union of Prompt + Blueprint):**
  1. Explain it more simply
  2. Start from zero
  3. Give me an analogy
  4. Show me a diagram
  5. Explain why it works
  6. Give me a practical example
  7. Test whether I actually understand it
  8. Show me the prerequisite I am missing
  9. Give a counterexample *(Blueprint addition)*
  10. Compare two concepts *(Blueprint addition)*
  11. Summarize without losing the mechanism *(Blueprint addition)*
- **Source quality & provenance:** author, source, publication date, subject/difficulty, reliability classification, references, objectives, related concepts, user notes, completion, application opportunities; distinguish fact vs hypothesis vs AI framing.
- **Unified Recall & SM-2:** single scheduler & queue across all subjects (merge Things Learned + Recall), manageable daily load (default 3–5, configurable), pausable without loss.
- **`.clx` portable content packages:** non-executable ZIP/JSON bundles with strict path-traversal/size/schema/cycle validation and non-destructive diff re-import preserving user notes, attempts & progress.

---

## 6. Progress OS — Six Dimensions, Evidence & Gentle Gamification

- **Six distinct progress dimensions (never collapsed into one fake percentage):**
  1. **Activity** (what you did — activity timeline)
  2. **Completion** (what you finished — milestones & checklists)
  3. **Knowledge** (what you understand & remember — concept mastery map)
  4. **Skill** (what you can perform — skill tree & evidence)
  5. **Outcomes** (what changed in life — before/after comparisons with provenance)
  6. **Consistency** (how regularly you engage — calendar heatmap & patterns)
- **Seven development states (`0–6`):** `0 Not started`, `1 Discovered`, `2 Understood`, `3 Practised`, `4 Applied`, `5 Demonstrated`, `6 Maintained` *(adapted per skill type; exposure ≠ competence)*.
- **Three distinct record classes:** `ActivityEvent` (what happened) ≠ `Assessment` (rubric evaluation) ≠ `EvidenceArtifact` (work product, recording, solved exercise, application log).
- **Personal achievement archive:** open any month/year and see tangible produced work.
- **Progress dashboard:** today/week activity, learning time (only when real), practice completed, developing skills, recent milestones, moving projects, achieved/reassessed goals, neglected areas (no shame), historical comparisons, evidence of improvement, top accomplishments.
- **Gentle gamification (configurable & disableable):** skill trees, milestone celebrations, personal badges, collections of completed work, level progression, personal quests, weekly challenges, optional streaks, optional XP for meaningful actions, visual growth maps, custom rewards, **progress animations** (prompt explicit).
  - **Hard rules:** XP ≠ competence; missing a day never erases progress; no punitive streak loss; no fake urgency; no points for opening the app; no leaderboards/social comparison by default; no rewards for unhealthy overwork.

---

## 7. Today — Adaptive Daily Command Center

- Answers immediately: *What is happening? What matters most? What is the next manageable action?*
- **Adaptive 3-level day capacity:** `Minimum` (2–5 min continuity), `Standard` (normal realistic workload), `Stretch` (optional extra).
- **6 explicit task states:** `Not completed`, `Deferred intentionally`, `No longer relevant`, `Blocked / waiting`, `Completed`, `Partially completed`. Missed tasks ask reschedule/simplify/discard/reconsider — never an infinitely growing overdue wall.
- **Today composition:** greeting + mode pill, `"Your day, in focus"`, Done/Remaining/Learning real stats, `"Your next step"` (10m example — real persisted data only, never mock numbers!), priorities, schedule preview, learning resume point, capped recall queue, routines/essentials, optional wellbeing check-in, daily evidence/progress summary, pinned playbooks, calm reset, global capture, and interruption recovery (`"Welcome back. Your previous work is safe..."`).

---

## 8. Plan, Vault, You & Cross-System Workflows

- **Plan:** Day / Week / Horizon / Projects / Systems & Reviews / Calendar & Alarms — Goal → Outcome → Project → Milestone → Task → TimeBlock → Capability → Practice → Evidence.
- **Vault:** Inbox/Triage, Notes & Concepts (mind maps, backlinks), Resource Library, Playbooks (when to use, why it works, prepare, steps, common mistakes, quick version, reflection, pin to Today), Life Ledger (12 realms), optional Money, optional Venture (+ Content Pipeline `IDEA→SCRIPT→EDIT→REVIEW→SCHEDULED→PUBLISHED→RETRO`), optional privacy-isolated People, private lockable Journal, optional Recordings.
- **You:** Profile/Identity, Values, Life Map/Wheel, Capability Registry & Skill Tree, Evidence Portfolio, 6-Dimension Progress Dashboard, Activity Timeline & Achievement Archive, Insights, Reviews (daily/weekly/monthly/quarterly/annual/goal/path/project retro), Settings/Modules, Appearance/Accessibility, Privacy/Security/Lock, Backup/Restore/Export, optional AI Gateway.
- **12 universal workflows (Prompt §14) & 24 QA workflows (`W-01..W-24` in Blueprint `06_ACCEPTANCE_GATES_AND_QA.md`).**

---

## 9. Neurodivergent-Friendly / Cognitive Accessibility System

First-class requirement, configurable per user:
- **Externalize memory:** universal capture, persistent inbox, auto-save, draft recovery, contextual reminders, waiting-for lists, deferred tracking, recent items, continue-where-you-left-off, automatic progress recording, visible unfinished work, searchable personal history.
- **Task initiation friction reduction:** concrete action, clear starting point, small first step, estimated duration, required materials, reason it matters, visible completion condition, 1-tap Start. *(Prompt example: "Study psychology" → open conditioning lesson → read 5-min explanation → look at diagram → answer 3 questions → record 1 everyday example.)*
- **3 adaptive density settings:** `Simple`, `Balanced`, `Detailed` (presentation only, same underlying data).
- **Full sensory & focus controls (union of Prompt + Blueprint):** reduced motion, **animation intensity**, sound effects on/off, haptic feedback on/off, adjustable contrast, font size & text spacing, **line-height controls**, **dyslexia-friendly font option**, light / dark / **low-stimulation** themes, **color-blind-friendly status indicators** (never color alone), hide distracting UI elements, focus mode, optional full-screen learning, configurable notifications, quiet hours, adjustable reminder frequency.
- **Automatic interruption recovery** & **visible record of effort** (learned, practised, created, organized, discovered, handled, attempted, completed).

---

## 10. Visual Design Language, Domain Palette & Visualizations

- **Character:** warm, calm, tactile, editorial, exploratory, subtly game-like. Everyday screens calm; learning immersive; progression subtly game-like. Soft gradients only for selected highlights; carefully designed diagrams/illustrations (no childish mascots or decorative noise).
- **Domain palette (context only, never success/failure):** Psychology: Lavender · Physical wellbeing: Sage · Communication: Teal · Learning: Indigo · Career & business: Amber · Money: Forest green · Creativity: Rose · Life management: Slate · Identity & direction: Deep blue · Safety: Charcoal.
- **14 Purposeful Visualizations:** Life wheel (overview), Skill tree (skill dev), Concept map (knowledge links), Timeline (daily activity), Calendar heatmap (weekly activity), Roadmap (goals), Kanban board (projects), Calendar & time-block view (time), Curriculum map (learning progress), Mastery profile (competence), Milestone timeline (history), Cash-flow charts & category breakdowns (money), Compact visual checklist (routines), Visual library cards (resources).
- **Tactile interactions:** animated completion states, progress rings, expandable cards, smooth transitions (respecting reduced motion), interactive concept maps (with list alternative), drag-and-drop planning (with accessible non-drag alternative), save feedback, undo for destructive actions, optional haptics, small milestone animations.
- **Personalization (gradual, not mandatory onboarding):** home dashboard layout, visible domains, favorite learning paths, pinned projects, preferred visualizations, theme & accent colors, information density, focus duration defaults, daily planning style, notification behavior.
- **37 visual reference prompts:** preserved verbatim in `docs/context/PROMPT_ARCHIVE/` (Blueprint `04_VISUAL_REFERENCE_PROMPTS.md`).

---

## 11. Optional AI Capabilities (13 Exact Tasks — Never Mandatory)

Core app works offline with zero AI keys/subscriptions. AI proposes; user decides.
1. Personal learning tutor
2. Foundation checker
3. Socratic tutor
4. Practice generator
5. Feedback assistant
6. Resource assistant
7. Reflection assistant (user-authorized reflections only)
8. Planning assistant
9. Review assistant
10. Research assistant (with sources)
11. Pattern assistant (uncertainty-labeled)
12. Capture assistant (classification suggestions)
13. Personal knowledge assistant (cross-record links)

**Hard boundaries:** explicit per-tier permissions; Journal / Recordings / Finance / People / Secrets excluded by default; task-bounded context; sources & uncertainty labeled; zero fabricated completion/metrics/citations; reviewable proposal diffs; no embedded MCP server / multi-agent swarm / developer CLI inside consumer app.

---

## 12. Feature Acceptance Standard & Status Vocabulary

Every feature requires: user problem, owner/architecture, visual design, working interaction, persistent data, cross-record relationships, progress mechanism, search/retrieval, accessibility, real-workflow tests, backup/recovery, and honest status.

**Canonical status vocabulary:** `Not specified` · `Designed` · `Planned` · `Implemented` · `Integrated` · `Tested` · `Verified` · `Deferred` · `Rejected`.

---

## 13. Prompt-vs-Blueprint Gap & Nuance Reconciliation Table

| Item | Original Foundational Prompt | Blueprint Bundle (`00`..`08`) | Authoritative Resolution in Core Memory |
|---|---|---|---|
| **5-Area Navigation** | Marked as "still a proposal" | **Approved** target: `Today · Plan · Learn · Vault · You` | **Approved** — 5 root destinations only |
| **React/Vite Preview (`src/`)** | Not yet decided | **Explicitly slated for deletion** after content/data migration | **Migrate-then-delete** (blocked until owner exports browser `localStorage`) |
| **Appearance / Outfit Boards** | Explicitly calls out **outfit boards**, optional **before-and-after records**, wardrobe combinations, occasion prep, shopping gaps | Summarized concisely in Domain 5 | **Retained explicitly** in §4 Domain 5 |
| **7 Venture Types** | Lists AI automation, SaaS, software agency, digital products, content creation, e-commerce, affiliate marketing + SaaS→skill link example | Included + adds optional `M0–M8` 90-day editing path | **Both retained** in §4 Domain 7 |
| **English Personal Error Intelligence** | Emphasizes error notebook, playback/comparison of recordings, accent intelligibility, linking repeated errors to foundations | Included in Blueprint Domain 3 + `W-07` | **Retained explicitly** in §4 Domain 3 |
| **Sensory Controls** | Explicitly lists **animation intensity**, **line-height controls**, **dyslexia-friendly font option**, hide distracting UI, optional full-screen learning, reminder frequency | Summarized in §12.4 | **All retained verbatim** in §9 |
| **Explanation Modes** | Lists 8 modes | Lists 11 modes (adds counterexample, compare two concepts, summarize without losing mechanism) | **All 11 retained** in §5 |
| **Persuasion Prerequisite Chain** | Worked 8-step chain (basic communication → advanced negotiation) | General concept graph rule | **Worked chain preserved** in §5 |
| **Progress Animations / Soft Gradients** | Explicitly lists "progress animations" & "soft gradients for selected highlights" | Lists subtle transitions & gradients only for selected highlights | **Retained with reduced-motion toggle** in §6 & §10 |
| **Today Mock Layout** | Illustrative values (`3 Done, 2 Remaining, 25m, Lesson 3, 45%`) | Explicit warning: illustrative only, never ship fake data | **Structure retained; mock data forbidden in app** |
| **`.clx`, `.cxext`, 17 Curriculum Areas, 18 Families, 24 Workflows (`W-01..W-24`), 10 Gates (`G0..G9`), 37 Visual Refs** | High-level only | Fully specified in Blueprint `02`–`08` | **Full Blueprint detail adopted** |
| **3 Product Decisions (§20)** | Open choices (Learning, Visual, Content) | Approved **Hybrid** defaults for all three | **Approved Hybrid defaults** (`DEC-001..DEC-003`) |
| **Cozy UI & Polish (2026-12-26 Owner Prompt)** | Warm, tactile, calm | Hybrid calm editorial + subtle game-like | Reinforced using `ui-ux-pro-max` + warm paper/evening palettes without raw hex outside `ui/theme/` |
