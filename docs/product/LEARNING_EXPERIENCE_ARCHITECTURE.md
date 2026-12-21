# Cairn — Learning Experience Architecture

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY** (zero code changed).  
**Depends On:** `OD-04` (video delivery model), `OD-06` (first launch starter path), `OD-11` (optional mic recording).  
**Integrity Rule:** Zero invented real video URLs, zero fake sample cartoons (`BigBuckBunny.mp4` strictly excluded!), and zero artificial XP masquerading as skill mastery.

---

## 1. Conceptual Learning Object Relationships

```mermaid
erDiagram
    DEVELOPMENT_AREA ||--o{ LEARNING_PATH : organizes
    DEVELOPMENT_AREA ||--o{ SKILL : categorizes
    LEARNING_PATH ||--|{ SKILL : sequences
    SKILL ||--o{ SKILL : "subskill (parentId)"
    SKILL ||--o{ LEARNING_UNIT : contains
    LEARNING_UNIT ||--o{ RESOURCE : references
    LEARNING_UNIT ||--o{ EXERCISE : practices
    EXERCISE ||--o{ PRACTICE_SESSION : logged_as
    SKILL ||--o{ HABIT : reinforces
    SKILL ||--o{ APPLICATION_ATTEMPT : applied_in
    SKILL ||--o{ NOTE : annotated_with
    NOTE ||--o| RECALL_CARD : spawns
    RECALL_CARD ||--o{ REVIEW_EVENT : rated_via
    APPLICATION_ATTEMPT ||--o| REFLECTION : reflected_in
    PRACTICE_SESSION ||--|| PROGRESS_EVIDENCE : emits
    APPLICATION_ATTEMPT ||--|| PROGRESS_EVIDENCE : emits
    REVIEW_EVENT ||--|| PROGRESS_EVIDENCE : emits
```

| Concept | Plain Meaning | Example |
|---|---|---|
| **Development Area** | Broad human life area (user-selectable; neutral defaults) | *Communication*, *Body & Presence*, *Mind & Calm* |
| **Learning Path** | Ordered, optional sequence of lessons/skills for beginners | *Everyday English Speaking* (example below!) |
| **Skill / Subskill** | Concrete ability built over time | *Clear Everyday Speaking* → *Pausing Instead of Fillers* |
| **Concept / Technique** | Specific mental model or repeatable micro-method attached to a skill | *2-Second Pause* (technique), *Liking Gap* (concept) |
| **Habit** | Repeatable maintenance/anchor using `LifeSystem` Min/Std/Stretch | *2-min daily speaking warm-up after morning tea* |
| **Resource** | External video link (user/curated), book card, or playbook script | *User-added video link*, *16 Playbook Scripts* |
| **Lesson** | Short offline-readable unit (≤ 150–250 words + takeaway + cue) | *Why pausing sounds calmer than rushing* |
| **Exercise / Guided Practice** | Timed, prompt-led active drill inside the Practice Player | *60s "Describe your morning" with 2s pause after each sentence* |
| **Real-World Application** | Off-phone attempt using the skill in real life | *Used a 2s pause once in a chat or voice note today* |
| **Note / Reflection** | User's own takeaway (linked to skill) or private Journal entry | *"Felt awkward at first, then way less rushed"* |
| **Review (SM-2)** | Spaced retrieval card testing closed-book recall | *"What do I do instead of saying 'um'?"* |
| **Evidence of Improvement** | Verifiable event proving actual stage (never raw XP!) | `EXPLORED`, `PRACTISED`, `APPLIED`, `RECALL_PASSED` |

---

## 2. Critical Evaluation of the Proposed 7-Stage Loop

Proposed loop: **`DISCOVER → UNDERSTAND → LEARN → PRACTISE → APPLY → REFLECT → IMPROVE`**

**Verdict (`PROPOSED DESIGN`):** The loop is **directionally strong as a conceptual compass**, **but must NOT be enforced as a rigid 7-step mandatory pipeline!**

| Activity Type | Where Rigid 7-Step Fails | Flexible Shortcut Allowed |
|---|---|---|
| **Quick Self-Care Habit** (drink water, brush teeth, stretch) | Nobody needs a "Discover / Understand / Learn" lesson to drink water! | `HABIT → CHECK / MINIMUM → OPTIONAL RHYTHM` |
| **Emotional Tough Moment / Urge** | User needs calm **first**, theory later | `CALM RESET → REFLECT → OPTIONAL PRACTICE` |
| **Using a Real-Life Script** (declining a request warmly) | User needs the words *right now* | `SCRIPT → APPLY → QUICK REFLECT` |
| **New Skill (e.g. English Speaking)** | Full loop shines here — collapsed into **4 crisp user-facing steps** | **`Learn` (Discover+Understand) → `Practice` → `Apply` → `Reflect` (drives `Improve`)** |

**Rule:** Internally Cairn tracks distinct evidence (`EXPLORED`, `PRACTISED`, `APPLIED`, `RECALL_PASSED`); externally the learner sees **3–4 calm steps**, never a bureaucratic 7-box checklist.

---

## 3. Core Mechanics

### 3.1 How a Beginner Starts
- Zero taxonomy setup. Pick 1 focus area (or `"Not sure where to start?"`).
- First lesson opens directly to **< 1 minute of reading + 1–2 minutes of doing**.
- Pace adapts automatically: `Gentle` (5 min), `Steady` (10 min), `Low-Energy Day` (2 min Minimum).

### 3.2 How Lessons Are Structured (Offline-First, Honest Media)
Every lesson card fits on 1–2 mobile scrolls:
1. **One concrete goal** (*"By the end, you'll pause 2 seconds instead of filling silence."*).
2. **Short offline explanation** (plain English, ≤ 200 words, zero fluff).
3. **Optional Media Slot (`OPEN DECISION OD-04`):** Either a user-pasted video URL OR a vetted external link explicitly labeled `"Opens externally — offline summary available above"`. **Never** placeholder cartoons!
4. **1 Example / Script** (concrete lines you can say out loud).
5. **1-Tap CTA:** `Start 60s Practice`.

### 3.3 How Practice Sessions Work
- Runs inside the **Unified Guided Practice Player** (consolidating `WorkoutPlayer`, `RoutinePlayerDialog`, and duplicate `BreathPacer` modals).
- Displays: calm serif prompt → 1 clear physical/speaking cue → `JetBrains Mono` monotonic countdown timer → `Pause / Finish` → optional `Use 2-min version`.
- **Feedback:** Immediate, quiet, **self-observed** (since Cairn is offline-first and has zero fake AI grading!): e.g., 1 tap on *"How did that feel?"* (`Rushed` / `Okay` / `Steady`) + optional 1-sentence note. *(Zero fake pronunciation accuracy scores!)*

### 3.4 How Knowledge Is Reviewed & Spaced Repetition Rules
- **Single canonical SM-2 engine** (consolidating `SM2Algorithm` & `SpacedRepetitionEngine` inside `Sm2SpacedRepetitionEngine.kt`, preserving `NaN`/`Infinity` clamps, `easeFactor >= 1.3`, bounded max interval).
- **Daily cap on `Today`:** Default **3 cards/day** (user-adjustable `0–10`; **0 during Low-Energy Day**). Full deck remains accessible inside `Learn → Library → Recall`.
- **Ratings:** `Forgot` (reset interval gently to 1d — no shame!), `Hard`, `Got it`, `Easy`.
- **Only spawn cards that matter:** Notes created from lessons default to **1 plain-language Feynman prompt** (*"How would I explain or use this in real life?"*) — never auto-generating 50 trivia cards!

### 3.5 Honest Capability Progression (Zero Artificial XP!)

| Stage | Exact Derivation Rule (Computed — NEVER Manually Sliders!) | What It Means Honestly |
|---|---|---|
| **`Unstarted`** | Zero evidence events | Haven't opened yet |
| **`Explored`** | `>= 1 EXPLORED` event (read lesson / saved resource note) | *"I understand the idea."* |
| **`Practised`** | `>= 1 PRACTISED` event (completed guided drill) | *"I've tried it deliberately."* |
| **`Applied`** | `>= 1 APPLIED` event (logged real-world attempt) | *"I used it in real life."* |
| **`Consistent`** | `>= 3 APPLIED` events across `>= 2` separate weeks **OR** `>= 2 RECALL_PASSED` + `>= 2 APPLIED` *(tunable `ASSUMPTION`)* | *"It's becoming natural for me."* |

*(If `OD-08` keeps optional XP/coins behind a default-OFF toggle, XP **never** drives these stages!)*

---

## 4. Complete Worked Example: *Everyday English Speaking & Confident Conversation*

**IMPORTANT:** This is a **structural design example** (`PROVISIONAL` pending `OD-06` and `OD-04`). All video slots are intentionally **honest empty/user-link slots** — **zero invented YouTube URLs or fake sample media**.

### Path Overview
- **Goal:** Speak everyday English more calmly, clearly, and naturally in short real conversations — even when nervous.
- **Target Pace:** `5–10 min/day` (with `2-min Low-Energy` version for every single day!).
- **Core Skills Covered:** *Calm Pacing & Pauses* · *Simple Clear Sentences* · *Natural Conversation Openers* · *Listening & Follow-Up Questions* · *Handling "I Lost My Word"*.

### Sample Week 1 — *Calm Clarity First*

| Day | Lesson Type (Offline Text) | Optional Video Slot (`OD-04`) | Guided Practice Activity (Monotonic Timer) | Real-World Exercise (`Applied`) | Reflection Prompt (`Journal`) | Stage Unlocked |
|---|---|---|---|---|---|---|
| **Day 1** | **Short concept:** *Why a 2-second pause beats "um"* (140 words + 2 before/after scripts) | Empty honest slot: *"Add a favorite speaking video link (optional)"* | **60s Speaking Drill:** Describe your morning in 4 short sentences. Cue: pause 2 full seconds after each period. *(2-min alt: 2 sentences.)* | Pause once before replying in a real chat or voice note today. | *"What happened in my body when I paused for 2 seconds?"* | `Explored` → `Practised` → `Applied` |
| **Day 2** | **Phrase Script:** *3 friendly ways to introduce yourself without rushing* | Optional user link | **90s Rehearsal:** Say 3 versions out loud slowly (casual, work/study, new group). Self-check: `Rushed / Okay / Steady`. | Use a relaxed greeting with 1 person today (shopkeeper, classmate, coworker). | *"Which phrase felt most natural in my mouth?"* | `Practised` → `Applied` |
| **Day 3** | **Recovery Technique:** *What to say when you forget a word* (*"Let me put that another way..."*, *"What's the word for..."*) | Optional user link | **60s Mock Freeze Drill:** Explain *"making tea"* or *"your phone"* using simpler words if you pretend to forget one noun. | Catch yourself once today switching to simpler words instead of freezing. | *"Did using simpler words still get my point across?"* | `Practised` → `Applied` |
| **Day 4** | **Listening Bridge:** *The 2-part follow-up* (`React warmly + Ask 1 short question`) — linked to `lifeSkillsPlaybook.ts` *"Be a Calming Listener"* | Optional user link | **90s Prompt Drill:** Respond out loud to 3 sample statements (*"Long day today"*, *"I'm moving next month"*). | Ask 1 genuine follow-up question in a real conversation today. | *"How did the other person respond when I asked a follow-up?"* | `Practised` → `Applied` |
| **Day 5** | **Review + Recall:** 2 short SM-2 cards from Days 1–4 + 1 Feynman explain-back | None | **2-min Combined Story:** Tell a 30-sec story using a pause, simple words, and ending with a question. | Optional repeat of your favorite micro-challenge from Days 1–4. | *"Which speaking habit feels slightly easier than Day 1?"* | `Consistent` progress check |

### Progression Criteria (Path Completion Without Fake Percentages)
- **Completion** is **NOT** *"swiped through 5 cards"*.
- A learner sees honest counts: e.g., **`5/5 Lessons explored · 4/5 Drills practised · 2/5 Real-life attempts applied`**.
- Finishing Week 1 with 2 real-life attempts is **celebrated warmly as real growth** — never punished for missing 3!
- Missing Days 3–5 triggers **zero reset** — next open simply offers Day 3 (or a 2-min warm-up).

### Optional Future Mic Self-Review (`OPEN DECISION OD-11`)
- **Default (`PROVISIONAL`):** Timer + spoken prompt only (no `RECORD_AUDIO` permission, simplest privacy).
- **If `OD-11` approves:** Optional local-only 60s recording → immediate playback → 1-tap `Delete immediately` / auto-clear; zero cloud upload.
