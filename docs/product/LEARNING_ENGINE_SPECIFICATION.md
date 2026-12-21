# Cairn — Learning Engine Specification

**Document Status:** Read-only teardown deliverable (Part F)  
**Purpose:** Turn Cairn from a passive bookmark/checklist app into an **honest, evidence-based personal capability engine** covering videos, books, structured paths, speaking/physical practice, recall, and reflection.

---

## 1. Core Design Principle: Understanding ≠ Capability

**`PRODUCT HYPOTHESIS`:** Self-improvement fails at the exact gap between *"I watched a great 12-minute video"* and *"I actually did it differently when a real person spoke to me on Tuesday."*

Therefore, Cairn's learning engine distinguishes **four explicit, non-fakeable states** for every Skill, Technique, Concept, or Lesson:

| Stage | Definition (What Counts As Real Evidence) | What Does NOT Count |
|---|---|---|
| **0 · Unstarted** | In catalog or Skill Tree; never opened. | Bookmarking or adding to wishlist. |
| **1 · Explored** | User completed a 1-card lesson summary **and** wrote or tapped *1 concrete takeaway*. | Dragging a `readingProgressPercent` slider or opening a video link for 2 seconds. |
| **2 · Practised** | User completed **at least 1 guided drill** (timed speaking prompt, posture check, script rehearsal, movement set, or Feynman teach-back). | Checking a bare habit box labeled `"Vocal practice"`. |
| **3 · Applied** | User logged **at least 1 real-world attempt** with a brief outcome/feeling note (*"Asked 2 follow-up questions with coworker — felt less rushed"*). | Re-reading notes or watching another video. |
| **4 · Consistent** | **3+ `Applied` events across >= 14 days** AND **SM-2 recall passed** (for conceptual items) or **3+ timed drills across separate weeks** (for physical/speaking skills). | Raw XP points or consecutive login streaks. |

---

## 2. How Every Object Fits Together

| Object | Role in Learning Engine | Example (*English Speaking*) | Example (*Posture & Presence*) |
|---|---|---|---|
| **Pillar** | Broad life dimension (user-selectable; neutral defaults) | *Communication & Expression* | *Body & Presentation* |
| **Path** | Opinionated 4–8 week guided sequence (Stages → Sessions) | *Confident Everyday English Speaking* | *Calm Posture & Natural Presence* |
| **Root Skill** | Real capability built inside a Path or custom Skill Tree | *Clear Spontaneous Speaking* | *Upright, Relaxed Alignment* |
| **Subskill** | Focused facet of a Root Skill | *Pausing Instead of Filler Words* | *Neutral Head & Shoulder Stacking* |
| **Concept** | Mental model to understand & recall | *The 2-Second Pause Rule* | *Ribcage-Over-Pelvis Reset* |
| **Technique** | Repeatable how-to method | *Record → Listen Once → Retry (60s)* | *Wall-Touch Chin Tuck (30s)* |
| **Habit** | Daily micro-cue sustaining continuity | *2-min aloud shadow speaking after coffee* | *1 posture reset at every water refill* |
| **Video Resource** | Curated external educational link (**never fake `.mp4`**) OR user-pasted URL + structured offline summary + timestamp notes | User/curated 6-min clip on natural intonation + 3 key notes | 5-min physical-therapy clip on desk posture + cues |
| **Book Resource** | Book + key chapter cards (**1 actionable takeaway per chapter**, not massive summaries!) | *Talk Like TED* — Ch. 2 (Story arcs) | *Grooming & Fit Basics* guide |
| **Playbook Script** | Word-for-word, ready-to-use phrase/checklist (from Web's `lifeSkillsPlaybook.ts`!) | *"When I lose my word mid-sentence: 'Let me pause a second to put that clearly.'"* | *"Entering a room: soften shoulders, exhale, slow first step."* |
| **Guided Exercise / Drill** | Timed active output inside **Unified Practice Player** | 60-sec prompt: *"Explain your morning routine in 4 clear sentences."* | 3-step guided timer: *Chin tuck → Open chest → Slow walk (2 min).* |
| **Real-World Challenge** | Tiny low-stakes assignment outside the phone | *"Use 1 intentional pause before answering a question today."* | *"Notice phone neck once in line today and lift gaze."* |
| **Recall Card** | Active retrieval + SM-2 spacing + Feynman lens | Q: *"What replaces 'um/uh' without sounding robotic?"* | Q: *"What are the 3 points of the standing alignment check?"* |
| **Reflection Entry** | Journal note linking emotion, friction & win | *"Felt nervous saying 'no' politely, voice shook slightly, still proud I stayed brief."* | *"Felt noticeably calmer walking into meeting with dropped shoulders."* |
| **Weekly Review** | 3-minute calm calibration (Sunday / chosen day) | Keep pace? Shrink minimum? Swap drill? Promote next stage? | Move cue from evening to morning? |

---

## 3. Learning Science — Concrete Behavior (No Buzzwords!)

*(Note: Cairn already has `Sm2SpacedRepetitionEngine.kt` and `FeynmanEngine.kt`. Below is how they MUST behave in the product — not just exist in isolated domain files.)*

1. **Retrieval Practice (Testing Effect)**
   - **Rule:** After *every* lesson/book chapter/video note, prompt **1 closed-book question** (*"Before checking: what's the one thing you'd try tomorrow?"*) rather than offering a passive "Mark Read" button.
   - **Safety:** User can always skip if tired (`Low-Energy Mode`), never blocked.
2. **Spaced Repetition (Unified SM-2 — Single Source of Truth)**
   - **Rule:** One pure SM-2 engine (fixed NaN/Infinity/EF clamping from `N-BUG-13`/`W-BUG-14`).
   - **UX Constraint:** **Daily Review Cap = 3–5 cards max on `Today`** (no terrifying "147 overdue cards!" Anki guilt wall!). Overflow stays quietly available in `Learn → Library → Recall`.
   - **Honest Rating Buttons:** 3 or 4 plain human labels instead of dry numbers: `Blanked` (`Again`) · `Fuzzy` (`Hard`) · `Got It` (`Good`) · `Effortless` (`Easy`).
3. **Deliberate Practice (Output + Immediate Self-Feedback)**
   - **Rule:** Speaking, posture, and social skills are **motor/behavioral skills**, not trivia! Flashcards alone fail. Every guided drill prompts **1 active rep + 1 tiny feedback check**:
     - Speaking: *"Pick ONE thing for retry: ( ) Slower pace  ( ) Fewer fillers  ( ) Clearer ending"*
     - Posture: *"Check: ( ) Jaw loose  ( ) Shoulders down  ( ) Gaze level"*
     - Communication: *"Did I ask a question before giving advice?"*
4. **Interleaving (Small, Smart Variety)**
   - **Rule:** When a user has 2 active paths (e.g., *English Speaking* + *Posture & Presence*), `Today`'s practice alternates micro-drills (e.g., 5 min speaking + 2 min posture reset) instead of 40 monotonous minutes on one topic.
5. **Implementation Intentions (IF-THEN Cues — Preserved From Cairn's `LifeSystem`)**
   - **Rule:** Every Habit/Challenge attaches to a real physical anchor (*"After [pouring morning tea], I will [read 1 short script aloud for 60s]"*).
6. **Self-Compassion & Friction Diagnosis**
   - **Rule:** Missing 3× triggers **design adjustment**, never guilt (*"This drill keeps slipping after 9 PM. Try: (a) Shrink to 2 min, (b) Move to morning, (c) Pause for a week."*).
7. **Feynman Teach-Back (Keep It Tiny!)**
   - **Rule:** Replace intimidating 18-lens jargon on first contact with **1 crisp prompt**: *"Explain this in 2 simple sentences as if to a friend."* Keep advanced Feynman lenses tucked under an `"Explore deeper"` expander!

---

## 4. Supporting Four Distinct Learner Types (Without Fragmenting the UI)

| Learner Type | What Usually Breaks Them | How Cairn's Single Engine Adapts |
|---|---|---|
| **Complete Beginner** | Blank-slate anxiety; doesn't know what to learn first | Onboarding picks **1 Starter Path** (max 2); `Today` shows exactly 1 ready-to-tap 8-min session |
| **Self-Directed Learner** | Hates rigid locked curricula | Can jump to **any** stage, edit any Skill Tree node, paste own YouTube/book links, create custom drills & recall cards |
| **Visual / Practical Learner** | Tunes out walls of text | Visual `Outline \| Map` Skill Tree toggle; short video lesson slots; step-by-step posture cues; copy-ready real-life scripts; clean visual progress stages |
| **Inconsistent / Low-Energy Learner** | All-or-nothing collapse after missing 1–2 days | One-tap **Low-Energy Mode** turns every session into its pre-written **2-min Minimum**; zero streak-debt red walls; calm comeback card (*"Start with 60 seconds today"*) |

---

## 5. Complete End-to-End Example Journey: *Everyday English Speaking & Confident Conversation*

*(This is the flagship reference path another team can implement immediately.)*

- **Path Goal:** Move from *"hesitant, translated-in-my-head, rushing through sentences"* to *"calm, clear 2-minute everyday conversations in English with natural pauses and warm tone."*
- **Duration:** 4 weeks · **Standard:** 10 min/day · **Low-Energy Minimum:** 2 min/day.

### Day 1 — Onboarding & First Win (< 6 minutes)
1. **Pick Path:** User selects *Everyday English Speaking* (optional second: *Posture & Presence*).
2. **Self-Baseline (30s):** Quick honest snapshot (no fake score): *"Right now, speaking English feels: [Avoid it] [Hesitant] [Okay one-on-one] [Comfortable]."* One line: *"A moment I'd love to speak more clearly in:"* (e.g., `"Talking with colleagues"`).
3. **Lesson 1 (`Explored`):** *"Why Pauses Sound More Confident Than Fast English."* (120 words + optional curated external video link on pacing + **1 closed-book prompt:** *"What can you do instead of saying 'um'?"*).
4. **Drill 1 (`Practised`):** Unified Practice Player opens a **60-second Speaking Timer**: *"Say what you did yesterday in 4 slow sentences. Pause 2 full seconds after each sentence."* *(Optional private on-device voice memo note OR silent self-check — never uploads audio anywhere!)*
   - Self-feedback tap: *"Felt rushed · Paused once · Felt calm."*
5. **Micro-Challenge (`Applied` later today):** *"In one real conversation today (even ordering coffee), pause 1 beat before answering."*

### Day 3 — Recall + Script Rehearsal
1. `Today` surfaces **1 SM-2 Recall Card** (due from Day 1): *"What replaces filler words without sounding robotic?"* → User answers mentally → taps `Got It` (interval moves from 1d → 3d).
2. **Playbook Script:** *Asking a Warm Follow-Up Question* (`"That sounds interesting — how did that go?"`, `"What made you pick that?"`).
3. **Drill 2:** Say 3 follow-up questions aloud slowly, softening vocal pitch at the end of each sentence.

### Day 6 — Low-Energy / Missed-Day Survival
- User misses Day 5 (tired, late commute). **Zero red broken streak banner!**
- On Day 6, user taps **Low-Energy** toggle → Today's session shrinks to **2-Min Minimum**: *"Say 2 calm sentences aloud describing your room. Done."*
- Continuity preserved; **Evidence count stays honest** (only real completed reps count!).

### Day 10 — Real-World Application & Journal Loop
1. User tries a 3-minute small-talk chat at work using Day 3's follow-up script.
2. Opens **Journal** tab (1 tap!) → logs mood (`Nervous → Relieved`), tags `#EnglishSpeaking`, writes: *"I blanked on one word, paused instead of panicking, and smiled. Actually felt good."*
3. Cairn marks **Stage 2 Skill (`Pausing & Follow-Ups`) → `Applied`** (first real-world evidence!) and quietly suggests 1 optional follow-up card: *"Phrase to save: 'Let me pause a second to put that clearly.'"*

### Day 21–28 — Demonstrated Capability & Graduation
- **Evidence Summary on `Progress → Skills`:**
  - `Explored:` 6 lessons
  - `Practised:` 11 timed speaking drills
  - `Applied:` 4 real-world conversations logged in Journal
  - `Recall Passed:` 5/6 core concepts retained past 14-day interval
- **Status advances to `Consistent`!** (Earned via real action, *not* XP clicking.)
- **Self-Reflection Prompt:** Re-answer Day 1 baseline (*"How does speaking feel now?"*) and choose: *Keep as 2-min maintenance habit* · *Start Week 5 (Storytelling & Opinions)* · *Add Posture & Vocal Presence path*.

---

## 6. Content Honesty & Licensing Policy (Critical Guardrail!)

**`OBSERVED FACT`:** Current `SeedDataFactory.initialVideos()` ships **Google sample cartoons** (`BigBuckBunny.mp4`, etc.) disguised as educational videos.  
**`DESIGN RECOMMENDATION`:**
1. **Never ship placeholder media pretending to be lessons.**
2. **Original Cairn Text Lessons, Drills & Scripts** are authored offline, concise (80–200 words), warm, practical, and bundled in-app (`0` copyright risk, `100%` offline!).
3. **External Video Lessons** are clearly labeled *"External video · Opens YouTube/Browser"* with verified, real public URLs (or empty user-import slots `"Paste a YouTube link you want to learn from"` until curated links are verified by the owner!).
4. **Book Cards** summarize **concepts & actionable takeaways in Cairn's own original words** (never pirated text/PDFs), with clear attribution and optional user link.
