# Cairn — Intended User Outcomes and Core Journeys

**Document Status:** Phase 1 proposal (**awaiting user review**).  
**Evidence Boundary:** Zero real-user telemetry, retention data, or interview transcripts exist in the repository (`VERIFIED FACT`). All outcomes and behavioral expectations below are **`ASSUMPTION`** / target hypotheses designed to be observable **locally without invasive telemetry**.

---

## 1. Observable User Outcomes (Essential vs Optional)

Outcomes describe **what actually changed for a person**, not which features exist or how many buttons were clicked.

### 1.1 Essential Outcomes *(Must Be True for Cairn to Succeed)*

| ID | Outcome Area | Poor Proxy (Avoid) | Observable Outcome Signal (Local / Testable) | Why Essential |
|---|---|---|---|---|
| `OUT-01` | **Practical Life Skills** | Number of nodes/hubs created | User completes at least 1 real-world micro-action linked to a chosen skill (e.g., posture check, boundary script, calm shutdown) within first 3 days | Core purpose of Cairn (`USER REQUIREMENT`) |
| `OUT-02` | **Learning & Retention** | Books/videos saved or slider dragged to 60% | User completes a resource takeaway **plus** at least 1 closed-book recall check or teach-back note within 7 days | Stops passive content hoarding |
| `OUT-03` | **Communication & Social Confidence** | Checking `"Vocal practice"` | User logs timed speaking/conversation drills + brief reflection after real interactions | Directly addresses owner's core communication/English goals |
| `OUT-04` | **Deliberate Practice** | Minutes spent browsing app screens | User finishes a structured drill with clear cue/prompt/timer and records what to adjust next time | Bridges knowing vs doing |
| `OUT-05` | **Knowledge → Real-World Behaviour** | Reading a playbook card | User records an `Applied` event: tried the idea in real life, with 1-sentence outcome note | Defines genuine transfer |
| `OUT-06` | **Reflection & Learning From Experience** | Total journal word count | User reaches Journal in `<= 2` taps (fixing **`P-02`**), logs mood + honest note, and optionally links it to a skill or tomorrow's tiny step | Core pillar (`USER REQUIREMENT`) |
| `OUT-07` | **Sustainable Habits Without Guilt** | Max consecutive streak length | **Comeback after missed day/week:** user completes a 2-min Minimum step within 7 days of returning, with **zero** shame alerts or red debt counters | Prevents all-or-nothing quitting |
| `OUT-08` | **Honest Progress Understanding** | Total XP, level, or coin balance | User can accurately answer *"What did I only read, what did I practice, and what did I actually apply this month?"* | Builds self-trust instead of gamified illusion |

### 1.2 Optional Outcomes *(Valuable for Subsets — Not Required for Core Launch)*

| ID | Outcome Area | When It Applies |
|---|---|---|
| `OUT-09` | **Structured Day Scheduling / Time Blocking** | For users who want to block specific calendar hours (beyond a single simple daily session slot) |
| `OUT-10` | **Custom Knowledge Architecture (Skill Tree / Mind Map)** | For self-directed learners designing custom multi-level hierarchies |
| `OUT-11` | **Personal Spiritual / Fitness / Creative Routines** | Opt-in packs (e.g., prayer/Quran, martial arts, calisthenics, sketching) — never imposed universally |
| `OUT-12` | **Power-User Automation / Extensibility** | Only if `OD-02`/`OD-03` confirm Cairn must serve technical tinkerers |

---

## 2. Seven Required User Experience Scenarios

Each scenario contrasts **today's actual implementation (`VERIFIED FACT`)** with the **intended calm experience (`RECOMMENDATION`)**.

### Scenario 1: A completely new user opening Cairn for the first time
- **Today (`VERIFIED FACT`):** Drops into `Today` pre-populated with `6` pillars (including `Faith`), `16` leaf nodes (`Daily Prayer (Namaz)` critical 5x/day, `Quran recitation`, `Martial arts drills`), `4` alerts (including `Daily Prayer Call`), `2` Life Systems, `7` fake sample videos (`BigBuckBunny.mp4`), `1` exploration (`PCT Hike`), `14` GrowthHubs, streak/level/coins HUDs, and developer `SelfTestSection` inside Settings. Zero English speaking or fashion/posture items.
- **Intended experience (`RECOMMENDATION`):**
  1. Neutral, calm welcome (< 60 seconds) explaining offline privacy.
  2. One simple choice: *"What matters most right now?"* — pick 1–2 Focus Areas (or **Start Blank / Custom**, or browse **Optional Packs** like Spiritual Practice / Fitness / Creative).
  3. Optional gentle daily reminder time (clear explanation of Android alarm reliability; Web honestly notes browser limits).
  4. Land directly on a calm `Today` with **one clear 5–10 min first step** (`Start Day 1`), **zero fake videos**, and **zero unexplained clutter**.

### Scenario 2: Someone who does not know what skill to learn
- **Today (`VERIFIED FACT`):** Blank-slate overwhelm across `DOMAINS`, `SYSTEMS`, `ROADMAP`, `LAB`, `STUDIO`, `MINDMAP`, `EXPLORATION` (`PCT Hike`), and `LIFE_ATLAS`.
- **Intended experience (`RECOMMENDATION`):**
  - Inside `Learn`, show a concise **"Not sure where to start?"** selector with 3–4 everyday starting recommendations (*Speaking clearly*, *Feeling calmer & steadier*, *Posture & everyday presence*, *Building one tiny consistent habit*), each offering a **5-minute low-commitment preview** before committing.
  - Zero pressure to design a life taxonomy or fill out a 6-pillar wheel upfront.

### Scenario 3: Someone who wants to improve English speaking
- **Today (`VERIFIED FACT`):** Zero English-speaking paths, zero pronunciation drills, zero real-life conversation scripts; only one `low`-importance node `"Vocal practice"` under `Build` (`PinSecurityAndBackupEngine.kt:658`).
- **Intended experience (`RECOMMENDATION`):**
  - Clear starter entry (scoped per `OD-06`): short everyday speaking prompts (e.g., *Explain your day in 60 seconds*, *Introduce yourself calmly*, *Order/ask politely*, *Pause instead of saying "um"*).
  - Simple flow: **1 short phrase/tip (offline text, optional honest external video link)** → **60–90s spoken timer drill** (optional *local-only* private audio self-check — **`ASSUMPTION`**, requires user validation) → **1 tiny real-life attempt** (*"Use one phrase in a message or out loud today"*) → **quick honest reflection** (*Practised* vs *Applied*).
  - Works **100% offline** with zero AI key required.

### Scenario 4: Someone who struggles to stay consistent
- **Today (`VERIFIED FACT`):** Core `LifeSystem` schema already supports `minimum` / `standard` / `stretch`, `trigger`, `recoveryAction`, and fallback plans (`PinSecurityAndBackupEngine.kt:771-840`) — **a genuine hidden strength**. However, the front door prominently displays `dailyThreeStreak`, `Lv.`, and `coins` (`TodayScreen.kt:340,674`, `InsightsScreen.kt:362,422`).
- **Intended experience (`RECOMMENDATION`):**
  - Foreground **`LifeSystem` scaling** instead of fragile streak length.
  - Show steady **recent rhythm** (e.g., *"3 of the last 7 days — pick up gently"*) rather than resetting a number to `0` in red.
  - When a cue is missed repeatedly (e.g., 3+ times), suggest a **structural adjustment** (*"Want to shrink this to 2 minutes or move it to evening?"*) — never a scolding notification.

### Scenario 5: Someone who has very little time or energy
- **Today (`VERIFIED FACT`):** Low-Energy / MVD toggle exists on both Android and Web, **but** UI noise (4 sub-tabs, streak/coin HUD, 14 hubs) still competes for attention, and Phase 0 confirms MVD interaction is **`UNVERIFIED`** on real Android emulator (`FEAT-21`).
- **Intended experience (`RECOMMENDATION`):**
  - One-tap **Low-Energy Mode** visibly strips `Today` down to **one single 2-minute minimum action** (e.g., *"2 minutes of shoulder rolls"*, *"Read 1 sentence out loud"*, *"3 slow breaths"*, or *"1-line check-in"*).
  - Hides overdue recall backlogs, long lessons, analytics charts, and optional extras immediately.
  - Completing that tiny minimum counts honestly as *"Showed up on a low-energy day"* — preserving dignity without inflating fake mastery.

### Scenario 6: Someone who has learned something but cannot apply it
- **Today (`VERIFIED FACT`):** Checking off `"Read pages"` / `"Lecture notes"` or sliding `readingProgressPercent` earns XP/coins with no bridge to real life. Meanwhile `src/data/lifeSkillsPlaybook.ts` (16 practical scripts!) sits trapped in a Web modal.
- **Intended experience (`RECOMMENDATION`):**
  - Every saved lesson/book takeaway offers a simple **Bridge to Real Life** card:
    1. **IF-THEN Cue:** *"When [situation] happens, I will try [tiny script/action]."*
    2. **2-min Rehearsal:** practice out loud or mentally once using the playbook micro-script.
    3. **1-tap Real-Life Log (`Applied`):** later, answer *"Did it happen? What felt easier or awkward?"* — feeding directly into the private Journal and honest Capability state.

### Scenario 7: Someone returning after several weeks away
- **Today (`VERIFIED FACT`):** Streak counters fall back to `0`; overdue reminders/blocks/recall items can pile up as silent debt; no dedicated compassionate return flow exists (`UNVERIFIED`).
- **Intended experience (`RECOMMENDATION`):**
  - **Zero guilt, zero giant red overdue pile, zero `"You lost your 18-day streak!"` banner.**
  - Warm, neutral greeting: *"Welcome back. No catch-up required — pick one easy step for today or archive anything that no longer fits."*
  - Offer 3 calm one-tap choices: **(a)** Do today's 2-min reset step, **(b)** Keep current focus & clear stale overdue cues without penalty, **(c)** Pick a fresh focus area.
  - Preserve **every past journal, note, and capability record** intact (backed by real process-death & persistence testing in later phases).

---

## 3. Non-Negotiable Emotional Safety Rule
**`RECOMMENDATION` (reinforced by `USER REQUIREMENT`):** Across every notification, empty state, missed-day screen, and comeback prompt, **Cairn must never imply that a user has failed because they missed a day or a week.** Consistency is framed as *returning kindly*, never as *never stopping*.
