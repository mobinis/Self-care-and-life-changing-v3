# Cairn — Product Purpose, Goals, and First-Principles Mandate

**Document Status:** Read-only teardown deliverable (Part A)  
**Evidence Boundary:** Grounded in the project owner's explicit brief and verified repository inspection (`src/`, `native/`, `docs/`). No user interviews, analytics telemetry, or retention data exist in this repository.

### Epistemic Label Key (used across all `docs/product/` documents)
- **`OBSERVED FACT`** — Directly verified in repository files, configs, enums, or source lines.
- **`TECHNICAL INFERENCE`** — Logical engineering deduction from observed code structure or dependencies.
- **`PRODUCT HYPOTHESIS`** — Reasoned bet about human learning, motivation, or usability requiring real user validation.
- **`DESIGN RECOMMENDATION`** — Specific, actionable product, IA, UI, or engineering decision proposed for Cairn.
- **`UNVERIFIED QUESTION`** — Cannot be answered from code alone; requires owner decision or real-world testing.

---

## 1. What Cairn Actually Exists To Do

**`OBSERVED FACT` (Owner Brief):**  
Cairn is intended to help people genuinely improve their lives through **structured personal development, self-care, skill acquisition, learning, practice, reflection, and meaningful progress** — across nine explicit human growth areas:

1. **Self-respect and self-care** (grooming, hygiene, rest, boundaries, treating oneself with dignity).
2. **Personal development and mindset** (clarity, self-awareness, resilience, reframing).
3. **Communication and social confidence** (listening, expressing clearly, boundaries, rapport, handling conflict).
4. **English speaking and communication skills** (pronunciation, speaking fluency, everyday conversation, vocal presence).
5. **Posture, fashion, presentation, and appearance** (spinal alignment, body language, clothing/style basics, grooming, calm presence).
6. **Goal fulfilment** (turning vague intentions into achievable, visible outcomes).
7. **Habits and personal discipline** (steady daily action that survives low energy, bad moods, and busy days).
8. **Happiness, emotional maturity, and becoming a more uplifting person** (emotional regulation, warmth, gratitude, encouragement, calm under pressure).
9. **Practical skills and lifelong learning** (learning from **video-based resources, books, structured learning paths, and practical guidance**).

**`PRODUCT HYPOTHESIS`:**  
The real human problem Cairn should solve is **not** *"I lack enough tracking dashboards, mind-map engines, or AI agent harnesses."* The real problem is:

> *"I want to become a calmer, clearer, better-presented, more confident, more capable, and kinder person — starting from zero — without drowning in scattered YouTube tabs, unread books, guilt-inducing habit streaks, or overwhelming productivity apps."*

That is a **transformation and capability-building problem**, not a task-management or plugin-builder problem.

---

## 2. How the Current Repository Drifts From That Purpose

**`OBSERVED FACT`:**  
Inspecting both implementations reveals a severe mission drift:

| What the owner actually asked for | What the repository actually built & foregrounds | Gap Severity |
|---|---|---|
| English speaking & communication fluency | **Zero** seeded English speaking paths, drills, pronunciation exercises, or fluency milestones in `SeedDataFactory.kt` or `src/data/seedState.ts`. Only one low-importance leaf node `b3` (`"Vocal practice"`, `importance = "low"`) under `Build`. | **CRITICAL** |
| Posture, fashion, presentation & appearance | Domains exist (`appearance_grooming`, `posture_body_language` in `RelationshipEngine.kt` & `seedState.ts`), plus one hydration/posture alarm and one calisthenics posture note — **zero** fashion/wardrobe/presentation guides, drills, or visual checklists. | **HIGH** |
| Video-based learning paths | `SeedDataFactory.initialVideos()` (`PinSecurityAndBackupEngine.kt:970-978`) serves **placeholder Google sample videos** (`BigBuckBunny.mp4`, `ElephantsDream.mp4`, `TearsOfSteel.mp4`, `ForBiggerBlazes.mp4`) labeled as *"Active Listening"*, *"Healthy Boundaries"*, *"Crucial Conversations"*, and *"Box Breathing"*. | **CRITICAL** |
| Books & structured learning paths | 4 seeded books (`How to Win Friends`, `Set Boundaries, Find Peace`, `Crucial Conversations`, `Permission to Feel`) link to Wikipedia/author marketing homepages with 2–3 static chapters — **no** guided multi-week path, **no** sequence from lesson → drill → real-world attempt → review. | **HIGH** |
| Universal, welcoming self-care defaults | `SeedDataFactory.initialNodes()` (`PinSecurityAndBackupEngine.kt:646-674`) hardcodes `🕌 Faith` (`Daily Prayer (Namaz)`, `Quran recitation`) as `critical`/`high` and `Martial arts drills` for **every** new user with no onboarding choice. | **HIGH** |
| Becoming a more uplifting, emotionally mature person | `ReflectScreen` / `Journal`, `Franklin Virtues`, and `Thought Reframe` exist, and `src/data/lifeSkillsPlaybook.ts` (16 concise scripts/checklists) is genuinely strong — yet on **Native**, `lifeSkillsPlaybook.ts` is not mirrored as a clean front-door playbook; on **Web**, mobile bottom nav **hides Reflect completely**; on **Native**, the bottom tab labeled `"Reflect"` actually navigates to **`INSIGHTS`**, not Journal (`AppShellChrome.kt:931-938`). | **HIGH** |
| Simple, calm, mobile-first usability | **176,629 LOC** on Native (`182` `.kt` files), **12 routes**, **14 `GrowthHub`s**, **17,260 LOC** plugin builder platform, **MCP protocol kernel**, **OpenRouter OAuth PKCE**, **Multi-Agent Swarm engine**, and **34 AI control tools**. | **CRITICAL** |

**`TECHNICAL INFERENCE`:**  
Engineering ambition expanded outward into **meta-software** (building a plugin platform, a visual plugin editor, a multi-agent swarm, an MCP kernel, a 3-tier self-test runner, 14 overlapping growth hubs) before the **core learning-to-capability loop** worked end-to-end with real content.

---

## 3. Target Audience Hypotheses (To Validate With Real Users)

Because no user research exists in the repo, all personas below are **`PRODUCT HYPOTHESIS`**:

1. **Primary Hypothesis — The Self-Starting Beginner ("Trying to Rebuild Myself")**
   - Young adult (18–32), mobile-first, likely non-native English speaker or aspiring confident communicator.
   - Watches YouTube self-improvement videos, saves book summaries, tries habit trackers, quits after 7–14 days when overwhelmed or after missing a day.
   - Needs: clear **first path to pick**, tiny daily practice (5–15 min), real scripts/videos/checklists, speaking/posture/confidence drills, forgiving streaks, and visible proof of growth.
2. **Secondary Hypothesis — The Inconsistent Learner ("Motivated, Then Overwhelmed")**
   - Cycles between high-energy planning bursts and low-energy burnout weeks.
   - Needs: a true **Minimum Viable Day** mode that shrinks the *learning and practice load* (not just toggling a badge), gentle restart without guilt, and zero dashboard clutter.
3. **Tertiary Hypothesis — The Structured Self-Improver ("I Already Know What I Want")**
   - Likes customizing their own Skill Tree, adding their own books/videos, journaling privately, and using SM-2 spaced recall.
   - Needs: clean customization *hidden one layer below* guided paths — **not** forced onto beginners on Day 1.
4. **Anti-Persona (Who Cairn Should NOT Build For Right Now)**
   - Power users building custom plugin apps, running local OpenCode CLI servers, configuring MCP tool schemas, or orchestrating multi-agent LLM swarms on a phone.

---

## 4. Product Principles (Non-Negotiable Filters for Every Future Decision)

**`DESIGN RECOMMENDATION`:**

1. **Capability Over Collection.** Saving a video, bookmarking a book, or checking a habit box is *not* progress. Progress is **understanding → practicing → applying in real life → reflecting**.
2. **Guided First, Customizable Second.** A beginner must reach a meaningful 10-minute session within **60 seconds of first launch** without configuring pillars, taxonomies, or JSON plugins.
3. **Content Honesty Over Fake Seeds.** Never ship placeholder videos (`BigBuckBunny.mp4`) disguised as lessons, fabricated metrics, or unverified claims. Empty or honest "Add your video URL / link" states beat deceptive placeholders.
4. **One Mental Model, Zero Hub Soup.** Every object in Cairn belongs to one clear, connected model (Path/Skill → Lesson/Resource → Practice/Habit → Journal/Evidence → Progress).
5. **Low-Energy Compassion Is Structural.** Missed days produce friction feedback and a 2-minute comeback option — never punitive red debt or shame loops.
6. **Private & Offline-First by Default.** Journals, PIN/biometric lock, encrypted backups, and core learning/practice work with **zero network, zero account, zero API keys**.
7. **Earned Complexity.** Every advanced feature (mind maps, plugin builders, AI agents, 24h grid, multi-day alarm matrices) must justify its navigation cost and maintenance burden. If it confuses 90% of users, remove it or isolate it cleanly.
8. **Respect Personal & Cultural Diversity.** Religious, dietary, cultural, and lifestyle practices (e.g., prayer, fasting, martial arts) must be **opt-in starter packs**, never hardcoded universal defaults.

---

## 5. Anti-Goals (What Cairn Must Explicitly Stop Trying To Be)

**`DESIGN RECOMMENDATION`:**
- **NOT** an extensible no-code app builder / plugin IDE (`plugins/` 17,260 LOC).
- **NOT** a developer AI orchestration workbench (MCP kernel, OpenCode CLI bridge, Multi-Agent Swarm, OpenRouter PKCE).
- **NOT** a 14-module personal-knowledge-management (PKM) operating system competing simultaneously with Notion, Obsidian, Anki, Hevy, Habitica, Day One, and Todoist.
- **NOT** a gamified coin-farming arcade where meaningless clicks inflate XP and streak counters.
- **NOT** a generic "AI wrapper" that answers every user struggle with a prompt box instead of concrete human guidance.

---

## 6. Measurable Outcome Hypotheses (What Success Looks Like)

Because Cairn is offline-first and privacy-respecting, outcomes should be defined as **local, user-visible behavioral outcomes** (or opt-in anonymized study metrics if ever tested with consenting users) — **`PRODUCT HYPOTHESIS`**:

| Outcome | Poor Proxy (Current Focus) | Meaningful Outcome Metric |
|---|---|---|
| Onboarding clarity | App opens to 6 pillars, 21 nodes, 4 alarms, 2 life systems, 14 hubs | First-time user selects 1–2 focus goals and completes **first 5-min lesson/practice** in `< 3 minutes` |
| Learning retention | Number of books/videos stored | % of started resources converted into **at least 1 completed practice or recall check** within 7 days |
| Speaking & communication growth | Checking `"Vocal practice"` | Number of **recorded/timed speaking drills + real-world conversation reflections** logged per week |
| Habit & discipline durability | Raw streak length | **7-day comeback rate** after a missed day (`>= 60%` target hypothesis) |
| Emotional maturity & self-care | Mood score average | Weekly reflection completion + self-reported **pre/post stress delta** & uplifting-action logs |
| UI comprehensibility | Number of screens/features shipped | First-time user locates **Journal, Today's practice, Active Learning Path, and Progress** in `<= 2 taps` without confusion |
| Engineering reliability | Raw `@Test` count | Zero crash/data-loss defects across core journeys + build/lint/instrumentation green in CI |

---

## 7. Top 3 Most Consequential Assumptions to Test First

1. **`PRODUCT HYPOTHESIS` — Guided Learning Paths Beat Open-Ended Tracking.**  
   *Risk if wrong:* If users actually prefer a blank canvas/tracker like Obsidian or Habitica, over-prescribing paths will feel rigid. *Mitigation:* Make paths selectable and editable, with a clean "Build custom" option inside **Grow**, not on the main screen.
2. **`PRODUCT HYPOTHESIS` — Video/Book Resources Must Be Paired With Active Practice & Scripts.**  
   *Risk if wrong:* Users might want Cairn primarily as a simple curated playlist/reader. *Test:* Prototype 1 complete path (e.g., *Confident Everyday English Speaking*) and test whether learners complete the 3-minute speaking drill after a video/reading lesson.
3. **`PRODUCT HYPOTHESIS` — Stripping Plugins, Swarm AI, and Redundant Hubs Increases Trust and Usage.**  
   *Risk if wrong:* If the owner's primary vision genuinely *requires* extensible user-built plugins or developer AI harnesses as a core differentiator, removing them changes the product identity. *(See `ASSUMPTIONS_AND_UNANSWERED_QUESTIONS.md` — explicit owner sign-off required before any destructive removal.)*

---

## 8. Unanswered Questions From Part A

- **`UNVERIFIED QUESTION`:** Is Cairn intended primarily as a **personal tool built by/for the owner** (where personal defaults like Prayer/Quran/Martial Arts and power-user AI harnesses make sense), OR as a **public product for other learners** (where universal onboarding, neutral defaults, and simplicity are mandatory)?
- **`UNVERIFIED QUESTION`:** Will Cairn host/license real educational video content, curate **external YouTube links** (with offline notes & drills), or ask users to bring their own video/book links? *(Licensing and offline video storage completely change architecture.)*
- **`UNVERIFIED QUESTION`:** Which **two** life areas should be Cairn's flagship launch paths (e.g., *English Speaking & Communication* + *Posture, Presence & Self-Care*) rather than launching 14 shallow domains equally?
- **`UNVERIFIED QUESTION`:** What is the intended future relationship between **React Web** (`src/`) and **Native Android** (`native/`)? Right now they are diverging rapidly (separate design tokens, separate seed data, separate feature sets, zero shared backend/sync).
