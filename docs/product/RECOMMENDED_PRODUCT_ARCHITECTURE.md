# Cairn — Recommended Product Architecture

**Document Status:** Read-only teardown deliverable (Part D — Selected Architecture)  
**Selected Direction:** **Architecture B — Guided Transformation Studio**

---

## 1. The Product Definition in One Sentence

> **Cairn is an offline-first personal practice studio that helps people build real capability — in speaking, confidence, appearance, mindset, and self-care — by turning videos, books, and daily intentions into small guided sessions, lived practice, and private reflection.**

---

## 2. Core Transformation Loop (Flexible & Non-Linear)

Every real skill — whether **speaking English naturally**, **holding calm eye contact**, **standing with confident posture**, or **saying no without guilt** — follows a natural cycle. Cairn MUST support entering at **any** stage without forcing rigid linear checklists:

```text
    ┌─────────────────────────────────────────────────────────────┐
    │                                                             ▼
[DISCOVER] ──▶ [UNDERSTAND] ──▶ [LEARN] ──▶ [PRACTISE] ──▶ [APPLY] ──▶ [REFLECT]
    ▲              │               │            │             │            │
    │         (Book/Video/     (Recall/      (Timed        (Real-life    (Journal/
    │          Playbook)       Feynman)      Drill)         attempt)      Mood/Gap)
    │                                                                      │
    └──────────────────────── [IMPROVE / ADJUST] ◀─────────────────────────┘
                     (Shrink min, retry, or level up)
```

| Stage | What the User Does | Concrete Cairn Mechanism | Can User Jump Straight Here? |
|---|---|---|---|
| **DISCOVER** | Pick a life area or stumble across a practical problem (*"I ramble when speaking"*, *"I slump at my desk"*) | Starter Paths catalog + Playbook scripts + Search | Yes (Day 1 onboarding or any time) |
| **UNDERSTAND** | See *why* it matters & the concrete 2-minute model | 1-card concept summary + clear framework (max 150 words) | Yes |
| **LEARN** | Consume 1 focused lesson from a **real** video link, book chapter, or script guide | Lesson Player Card (key ideas + **1 single takeaway** + optional external link) | Yes (user can paste own video/book!) |
| **PRACTISE** | Active output in a safe environment | **Unified Guided Practice Player** (speaking timer/prompts, posture check, breathing, calisthenics, roleplay script, or 1–3 Feynman/SM-2 recall cards) | Yes (daily 5–10 min Quick Practice) |
| **APPLY** | Try one tiny thing in real life today | **Real-World Micro-Challenge** attached to Today (*"Ask 2 follow-up questions in one conversation today"*) | Yes |
| **REFLECT** | Capture honestly what happened — feeling, friction, or win | **Life Journal** quick entry (pre/post confidence, affect label, what felt awkward, one uplifting win) | Yes (standalone Journal tab!) |
| **IMPROVE** | Adapt difficulty without guilt | Compassionate **Minimum / Standard / Stretch** scaling + friction feedback (*"Missed 3×? Shrink to 2 min or move cue"*) | Yes (weekly calm check-in) |

**Crucial Anti-Rigidity Rule (`DESIGN RECOMMENDATION`):**  
Never lock lessons behind artificial prerequisite walls or force a journal entry to unlock tomorrow's habit. A visual learner can jump straight to a video; a busy user can do a 2-minute drill; an overwhelmed user can go straight to **Journal** or **Breath Pacer**.

---

## 3. Why Architecture B Wins for *Both* Users and Engineering

1. **Fixes the Owner's Exact Complaints About Current Cairn:**
   - Elevates **English speaking, communication, posture, fashion/presentation, self-care, and uplifting emotional maturity** from buried/absent to **first-class flagship paths**.
   - Fixes the **broken `"Reflect"` navigation deception** (`Journal` becomes a genuine, dedicated tab with biometric privacy).
   - Turns **videos & books** into *active learning workflows* instead of fake `BigBuckBunny.mp4` stubs and passive page sliders.
   - Replaces **14-hub sprawl** with **4 crystal-clear destinations** (`Today`, `Learn`, `Journal`, `Progress`).
   - Preserves Cairn's **crown jewels**: Life Systems (Min/Std/Stretch + fallbacks), 16 Real-Life Playbooks, Skill Tree (Outline + Map), Feynman + SM-2 recall, Encrypted Life Journal, Reliable Direct-Boot Android Alarms, and Warm Organic Editorial aesthetic.
2. **Handles Diverse Learners Without Separate Apps:**
   - **Beginner:** Follows 1 guided Starter Path right from `Today`.
   - **Self-directed:** Opens `Learn → Skill Tree` to customize pillars, subskills, techniques, concepts, and habits — or adds personal books/videos.
   - **Inconsistent / Low-Energy:** One tap toggles **Low-Energy Mode**, replacing every path session & habit with its pre-written **2-minute Minimum**.
   - **Visual learner:** Toggles `Skill Tree` from `Outline` (default, fast, accessible) to `Map` (spatial overview).
3. **Dramatically Reduces Engineering Risk:**
   - Keeps **Room schema v5** intact during transition (no destructive big-bang database rewrite!).
   - Separates **core consumer product** from **quarantined experimental modules** (`plugins/`, `MultiAgentSwarmEngine`, `McpProtocolKernel`, `SelfTestEngine`).
   - Eliminates duplicate UI surfaces (1 Breath Pacer, 1 Quick Capture, 1 Review Queue, 1 optional AI Coach).

---

## 4. Platform Strategy (Resolving the Web vs Native Split)

**`DESIGN RECOMMENDATION`:**
- **Primary Production Product:** **Native Android (`native/`)** — offline-first, Room v5, Android Keystore encryption, Direct-Boot alarms, app widget, zero WebView.
- **Secondary Companion Role for Web (`src/`):** Stop treating Web as a parallel 25k-LOC feature parity engine with fake browser alarms and diverging CSS colors. Reposition Web explicitly as either:
  1. **Interactive Design & Content Prototype** synced to Native's exact tokens (`#F7F4EC`, `#1D1B18`) and exact 4-tab IA (`Today`, `Learn`, `Journal`, `Progress`), **with no fake hard-alarm promises**, OR
  2. **Read-only / Deferred** until Native's Architecture B MVP ships and validates with real users.

---

## 5. Key Trade-Offs We Are Explicitly Accepting

| Decision | What We Gain | What We Give Up |
|---|---|---|
| Quarantining Plugin Builder IDE (17k LOC) | Massive simplification, smaller APK, fewer bugs, faster iteration | Users cannot build custom JSON mini-apps inside Cairn |
| Quarantining MCP / Multi-Agent Swarm / OpenCode CLI | Calm consumer UX, reduced security surface, zero developer jargon | Power users cannot orchestrate multi-agent LLM swarms from the phone |
| Making XP / Coins / Reward Store optional | Honest capability-driven motivation, cleaner Today screen | Loses novelty hook for extrinsic game-mechanic fans |
| External curated video links (+ own links) instead of fake `.mp4` | 100% honest content, zero copyright violation, tiny APK | Requires internet to stream external video (notes & drills stay offline) |
| Demoting 24h Grid / Solar Dial / Week Planner to secondary toggle | Calm beginner-friendly daily view | Power time-blockers need 1 extra tap to open advanced calendar views |
| 4 bottom tabs (`Today`, `Learn`, `Journal`, `Progress`) | Direct 1-tap access to Journal + spacious touch targets | `Alarms`, `Schedule`, and `Settings` sit 1 tap deeper (header / `Today` / `Progress`) |
