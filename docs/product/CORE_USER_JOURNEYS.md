# Cairn — Core User Journeys (15 Specified Flows)

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY** (zero code changed).  
**Design Constraint:** No journey forces users to maintain unnecessary records, configure taxonomies before Day 1, or enter the same information twice. All journeys respect `OD-01`–`OD-11` provisionally.

---

## 1. Master Journey Map (High-Level Flow)

```mermaid
flowchart LR
    J1["1. First Launch"] --> J2["2. Choose Goal"]
    J2 --> J3["3. Discover Skill"]
    J3 --> J4["4. Start Path"]
    J4 --> J5["5. Watch/Read Resource"]
    J5 --> J6["6. Note & Retain"]
    J5 --> J7["7. Guided Practice"]
    J7 --> J8["8. Apply in Real Life"]
    J8 --> J9["9. Journal Experience"]
    J6 --> J10["10. Review Learning"]
    J8 & J9 & J10 --> J11["11. Meaningful Progress"]
    J12["12. Habits"] -.-> J7
    J13["13. Low-Energy Day"] -.-> J7
    J14["14. Returning After Gap"] -.-> J4
    J15["15. Search & Resume"] -.-> J5
```

---

## 2. Detailed Specifications (All 15 Required Journeys)

### Journey 1 — First Launch and Onboarding
- **Entry point:** Cold app launch when `onboardingCompleted == false`.
- **User intention:** Understand what Cairn is, trust it is private/offline, and start quickly without setup fatigue.
- **Screens visited:** `/onboarding` (Steps 1–3) → `/today`.
- **Available controls:** `Continue`, focus-area checkboxes (1–2 recommended), `Start Blank`, `Browse Optional Packs`, optional daily reminder time picker, `Skip for now`.
- **Expected state transitions:** `UserPreferences.onboardingCompleted = true`; selected starter pack/path materialized as active `LearningPath` or empty clean workspace (**zero** forced `Namaz`/`Quran`/`Martial arts`/`PCT Hike` defaults — pending **`OD-01`**).
- **Success outcome:** User lands on `/today` with 1 obvious next step in `< 60 seconds`.
- **Failure / recovery:** Notification permission denied → continue cleanly with a subtle note (*"You can turn on reminders later in Settings."*). App killed mid-onboarding → resumes cleanly at Step 1 without half-seeded duplicate records (idempotent seeding!).

### Journey 2 — Choosing a Personal Development Goal
- **Entry point:** Onboarding Step 2, `/learn/paths`, or `/progress/skills`.
- **User intention:** Turn a vague hope (*"I want to be more confident"*) into a concrete focus area.
- **Screens visited:** `/onboarding` or `/progress/skills` → `/learn/paths`.
- **Available controls:** Select focus area (`Speaking & Communication`, `Calm & Emotional Maturity`, `Posture & Presence`, `Daily Consistency`, or custom), pick timeframe (optional), save.
- **Expected state transitions:** Creates/updates `DevelopmentGoal` linked to 1 `LearningPath` or 1–3 `Skill` items — **single entry**, automatically reflected on `Today` and `Progress`.
- **Success outcome:** Goal visible in 1 calm line on `Progress → Skills` and drives `Today`'s hero card.
- **Failure / recovery:** Empty custom title → inline validation (*"Give your goal a short name."*). User cancels → zero orphan records created.

### Journey 3 — Discovering What Skill to Learn
- **Entry point:** `/learn/paths` ("Not sure where to start?" card) when user has no active path or wants a new one.
- **User intention:** Find a realistic, beginner-safe skill without browsing 14 hubs.
- **Screens visited:** `/learn/paths` → `/learn/paths/:pathId` (Preview).
- **Available controls:** Situation-based selector (*"I freeze when speaking"*, *"I feel scattered or tense"*, *"I want better posture & presence"*, *"I struggle to stay consistent"*), `Preview 5-min Lesson`, `Start This Path`.
- **Expected state transitions:** Read-only preview causes **zero** state pollution; only tapping `Start` activates the path.
- **Success outcome:** Beginner understands *what they will practice* in 10 seconds before committing.
- **Failure / recovery:** Path already active → button reads `Continue path` (never duplicates!).

### Journey 4 — Starting a Learning Path
- **Entry point:** `/learn/paths/:pathId` (`Start Path`).
- **User intention:** Commit lightly to a structured sequence and know Day 1 immediately.
- **Screens visited:** `/learn/paths/:pathId` → `/today` (or straight into Lesson 1).
- **Available controls:** `Start Path`, pace preference (`Gentle: 5m` / `Steady: 10m` / `Flexible`), optional reminder slot, `Do Day 1 Now`.
- **Expected state transitions:** Sets `LearningPath.status = ACTIVE`, `currentLessonIndex = 0`, optionally creates 1 linked `HabitSchedule` / `Reminder` (isolated from hard alarms!).
- **Success outcome:** `Today`'s primary hero card updates immediately to *Day 1*.
- **Failure / recovery:** User already has 2 active paths → calm prompt (*"Keeping 1–2 active paths works best. Pause one or add anyway?"*) — choice respected, never blocked harshly.

### Journey 5 — Watching or Reading a Learning Resource
- **Entry point:** `/today` Hero → Lesson, `/learn/paths/:pathId`, or `/learn/library`.
- **User intention:** Understand a short concept or watch a real video/read a book takeaway without getting lost.
- **Screens visited:** `/learn/lesson/:lessonId` (and external browser/YouTube **only** if user taps a real verified/user-pasted external link — **`OD-04`**).
- **Available controls:** Read offline lesson text, `Open external video` (explicitly labeled `"Opens outside Cairn"`), `Save my own video link`, `Add short note`, `Mark understood`, `Start Practice`.
- **Expected state transitions:** Completing/marking read logs `EvidenceEvent(type = EXPLORED)` (**never** `Practised` or `Applied`!). Saves last-read position/bookmark automatically.
- **Success outcome:** User grasps 1 concrete idea and sees a clear 1-tap next button: `Try the 2-min drill`.
- **Failure / recovery:** Offline when tapping external video → shows calm inline banner (*"You're offline — read the offline notes below or open when connected."*). Missing browser/app handler (`ActivityNotFoundException`) → copies URL safely with toast, zero crash. Invalid/non-`https://` URL → rejected safely.

### Journey 6 — Taking Notes and Retaining Useful Knowledge
- **Entry point:** Inside `/learn/lesson/:lessonId`, `/learn/library`, or `Quick Capture (+)`.
- **User intention:** Capture one memorable idea **once** and actually remember it next week.
- **Screens visited:** Lesson viewer / Note sheet → `/learn/library?filter=notes` or `Recall`.
- **Available controls:** Short note input (auto-links active skill/lesson — **zero re-typing!**), `Turn into Recall Card` toggle (1 tap!), plain-language prompt (*"How would you explain this simply?"*), `Save`.
- **Expected state transitions:** Persists `Note` with `linkedSkillId` + optional `RecallCard` initialized via single SM-2 engine (`interval=1`, `easeFactor=2.5`, `nextReviewDate=tomorrow`).
- **Success outcome:** One saved note automatically appears in `Library → Notes` AND schedules 1 gentle recall check without duplicating text.
- **Failure / recovery:** Empty note → disabled Save with clear hint. Process killed while editing → safe draft recovery (non-sensitive notes only) or warning before closing.

### Journey 7 — Starting Guided Practice
- **Entry point:** Lesson viewer (`Start Practice`), `/today` Hero (`Start practice (8m)`), or `Quick Capture (+) → Start Practice`.
- **User intention:** Practice actively (speak out loud, reset posture, run a boundary script, breathe calmly) with zero friction.
- **Screens visited:** `/practice/:sessionId` (Fullscreen player) → concise completion sheet → caller.
- **Available controls:** `Start / Pause / Resume`, `Use 2-min version`, `Skip step`, `Finish`, optional 1-line note (*"What felt awkward or good?"*). *(Mic recording strictly excluded unless `OD-11` approves!)*
- **Expected state transitions:** Timer uses **monotonic clock** (`System.nanoTime()` / elapsed ticks so wall-clock jumps never break it!). Completing logs `PracticeSession` + `EvidenceEvent(type = PRACTISED)` and queues 1 optional real-world micro-challenge.
- **Success outcome:** User physically practices instead of merely reading, leaving with 1 clear real-life cue.
- **Failure / recovery:** Phone locked / backgrounded mid-timer → preserves elapsed state safely. User exits early after > 10s → calm choice: `Keep practicing`, `Save as 2-min minimum`, or `Exit`.

### Journey 8 — Applying a Skill in Real Life
- **Entry point:** Completion card after practice, `/today` Essentials micro-challenge, or `Quick Capture (+) → Log Real-Life Attempt`.
- **User intention:** Record *"I actually tried that pause/phrase/posture/boundary in a real moment."*
- **Screens visited:** `/today` micro-challenge sheet OR `/journal/write?linkedSkill=:id`.
- **Available controls:** `I tried it`, `Not yet / tomorrow`, `This felt too hard (shrink it)`, optional 1-sentence outcome note.
- **Expected state transitions:** Creates `ApplicationAttempt` + `EvidenceEvent(type = APPLIED)`. Does **not** require a long journal essay — 1 tap + optional 1 line suffices!
- **Success outcome:** Skill advances honestly to `Applied` with user-grounded proof.
- **Failure / recovery:** Tapping `"Too hard"` never marks failure — offers a smaller step (*"Try it once alone or in a text message first."*).

### Journey 9 — Recording an Experience in the Journal
- **Entry point:** Bottom tab **`Journal`** (fixes **`P-02`**!), `/today` evening cue, or `Quick Capture (+) → Journal Note`.
- **User intention:** Process a real feeling, tough moment, or uplifting win privately.
- **Screens visited:** `/journal` (`Write`) → optional `/journal/archive`. (Gated by `/lock` if PIN/Biometric enabled.)
- **Available controls:** Mood level (`Heavy` / `Low` / `Steady` / `Warm` / `Light`), optional granular feeling chips, guided prompt shuffle, freeform text, optional `Reframe a thought` (CBT expander), tag (`Win` / `Friction` / `Lesson`), optional auto-suggested linked skill, `Save entry`.
- **Expected state transitions:** Encrypts body via `AndroidKeystoreJournalCipher` (Android) before writing Room `journal_entries`. If linked to a skill + tagged `Win`/`Applied`, optionally asks *"Record as real-life attempt?"* (never silently mutates without consent!).
- **Success outcome:** Private entry saved safely, immediately visible in `Archive` (and survives `am kill`!).
- **Failure / recovery:** Keystore/decrypt failure → **fail closed**, preserve raw ciphertext, show honest recovery instructions (never overwrite!). Unsaved draft + Back → confirm `Keep writing` / `Discard`.

### Journey 10 — Reviewing Previous Learning
- **Entry point:** `/today` `Quick recall` strip (capped at 3/day; hidden on Low-Energy Day) OR `/learn/library?filter=recall`.
- **User intention:** Check whether key ideas actually stuck in memory.
- **Screens visited:** Inline recall sheet on `/today` or `/learn/library?filter=recall`.
- **Available controls:** Read prompt → `Reveal answer`, rate honestly (`Forgot` / `Hard` / `Got it` / `Easy`), `Edit card`, `Archive card`.
- **Expected state transitions:** Calls single SM-2 engine (clamped against `NaN`/`Infinity`, `easeFactor >= 1.3`, bounded max interval). Passing logs `EvidenceEvent(type = RECALL_PASSED)`.
- **Success outcome:** User reinforces useful knowledge in `< 2 minutes` without drowning in an overdue backlog.
- **Failure / recovery:** Corrupt/invalid date or `NaN` parameters → sanitizer clamps cleanly to safe defaults (`interval=1`, `easeFactor=2.5`) without crash.

### Journey 11 — Understanding Meaningful Progress
- **Entry point:** Bottom tab **`Progress`** (`/progress/skills` or `/progress/insights`).
- **User intention:** See honestly what has improved vs what was only read/saved.
- **Screens visited:** `/progress/skills` → `/progress/skills/:skillId` or `/progress/insights`.
- **Available controls:** Filter by `Active` / `All`, tap skill for evidence timeline (*Explored · Practised · Applied · Consistent*), view rolling 7/30-day rhythm, review friction notes with 1-tap `Shrink` / `Move time` fix.
- **Expected state transitions:** Pure read/derived projection from `EvidenceEvent`, `RecallCard`, and `PracticeSession` — **never** inflated by coins/XP or dragged reading sliders!
- **Success outcome:** User trusts the screen because it distinguishes *reading* from *real-life application*.
- **Failure / recovery:** Zero activity yet → calm empty state explaining how the first practice creates real evidence (never shows red `0%` shame).

### Journey 12 — Creating and Managing Personal Habits
- **Entry point:** `Quick Capture (+) → Add Habit or Task`, `/today` Essentials (`+`), or `/learn/tree`.
- **User intention:** Build a repeatable daily habit that survives tired days.
- **Screens visited:** Bottom sheet Habit Creator → `/today` / `/progress/skills`.
- **Available controls:** Title, optional link to Skill/Path, **Minimum (2-min)** version, Standard version, optional Stretch, `IF-THEN` anchor (*"After morning tea..."*), optional gentle reminder time (decoupled from hard wake/meds alarms!), `Pause` / `Archive` / `Delete`.
- **Expected state transitions:** Writes `Habit` (backed by existing `LifeSystem` concept!) with optional linked reminder. Pausing stops reminders cleanly without losing history.
- **Success outcome:** Habit appears in `Today's Essentials` with built-in Low-Energy fallback ready automatically.
- **Failure / recovery:** Deleting a habit asks whether to keep past evidence/journal links (*"Archive instead?"* default recommended!).

### Journey 13 — Using Cairn With Very Little Time or Energy
- **Entry point:** Header `Low-Energy Day` toggle or hero link *"Too tired? Try 2-min version"*.
- **User intention:** Do **something tiny and dignified** today instead of giving up.
- **Screens visited:** `/today` (simplified Low-Energy view) → optional 2-min `/practice/:id` or 1-line `/journal/write`.
- **Available controls:** One 2-minute Minimum card, `1-line check-in`, `Calm Reset (Breath)`, `Turn off Low-Energy Day`.
- **Expected state transitions:** Sets `UserPreferences.lowEnergyMode = true`. Hides overdue recall backlog, secondary tabs' pressure cues, and stretch goals. Completing the minimum records `PracticeSession(variant = MINIMUM)` — **never** punitive!
- **Success outcome:** User closes the app in `< 2 minutes` feeling respected and steady.
- **Failure / recovery:** Toggle persists across `am kill` until the user turns it off (or optionally resets next morning with gentle prompt).

### Journey 14 — Returning After Missing Several Days or Weeks
- **Entry point:** Cold launch when `daysSinceLastActivity >= 3` (configurable threshold).
- **User intention:** Resume without feeling ashamed, lectured, or buried under overdue debt.
- **Screens visited:** `/today` (Warm Welcome-Back card inline at top — **never** a blocking full-screen popup!).
- **Available controls:** `Do a 2-min restart` · `Clear stale overdue cues` (keeps all records/history!) · `Pick a fresh focus` · `Dismiss`.
- **Expected state transitions:** Clearing overdue cues shifts missed flexible tasks/recall dates cleanly forward without deleting journal entries, notes, evidence, **or modifying any user alarm!**
- **Success outcome:** User completes 1 tiny step and feels welcomed back immediately.
- **Failure / recovery:** Dismissing keeps returning card hidden for the rest of the day; zero notification spam.

### Journey 15 — Searching for and Resuming Unfinished Work
- **Entry point:** Header `Search` icon (`⌘K` on Web).
- **User intention:** Instantly jump back to a half-read note, playbook script, skill, or unfinished practice/draft without hunting menus.
- **Screens visited:** `/search` overlay → target screen (`/learn/lesson/:id`, `/learn/paths/:id`, `/journal/entry/:id`, etc.).
- **Available controls:** Text input (live offline filtering), category filters (`Recent`, `Lessons`, `Scripts`, `Notes`, `Skills`, `Journal` [hidden when locked!], `Reminders`), `Resume` chips for unfinished sessions/drafts.
- **Expected state transitions:** Pure read-only local query; respects PIN lock strictly (never leaks private Journal snippets in search previews when locked!).
- **Success outcome:** Reaches exact unfinished item in `<= 2 taps` / `< 5 seconds`.
- **Failure / recovery:** Zero matches → calm suggestion (*"Try another word or save a new note."*). Corrupted/unreadable index → falls back gracefully to scanning live in-memory collections without crashing.
