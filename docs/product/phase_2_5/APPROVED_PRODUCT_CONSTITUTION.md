# Cairn — Approved Product Constitution

**Status:** `APPROVED` Product Direction / `PROPOSED` Target Architecture (`OD-01`–`OD-11` reconciled; **Phase 3 Implementation NOT Authorized**)  
**Date:** 2026-12-21  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. The Eight Foundational Product Answers

### 1.1 What Cairn Is
**`ARCHITECTURAL PROPOSAL`:** Cairn is an **offline-first Android personal growth, execution, and universal mastery system** that connects **what you care about** (values, mental steadiness, life responsibilities, long-term goals), **what you learn** (structured subject-independent courses, curated/personal videos, practical playbooks), **what you do today** (realistic energy-aware planning, habits, deliberate communication/voice/skill practice), and **what you keep** (reflection, evidence-backed competence, and reusable personal knowledge).

### 1.2 Who Cairn Is Built For First (Without Blocking Future Public Users)
**`EVIDENCE-BACKED CONCLUSION` (`OD-01`):**
- **Primary Customer in v1:** The project owner—someone pursuing serious, multi-domain self-improvement (mental steadiness, deep psychology, ethical influence & manipulation defense, discipline, English communication & social confidence, career/technical skills) who wants **one trustworthy, private, extensible Android tool** rather than 7 fragmented apps.
- **Public-Readiness Rule:** Every personal track, theme, voice prompt, and workflow ships as **portable data/packs over a neutral domain-agnostic core**—never hardcoded beliefs, developer jargon, or private owner content inside core Kotlin code (`VERIFIED FACT` contrast: current `Color.kt:257` still hardcodes `CairnPillarFaith` and `SeedDataFactory` mixes personal/sample items).

### 1.3 What Users Struggle With Before Using Cairn
1. **Passive learning illusion:** Watching hours of videos or reading psychology/self-help notes feels productive, yet nothing transfers to real conversations, work, or stress moments (`PHASE_1_PRODUCT_STRATEGY.md`).
2. **All-or-nothing collapse:** Rigid habit streaks and packed 24-hour schedules shatter on low-energy days, triggering guilt and abandonment.
3. **Fragmentation & context loss:** Tasks live in a calendar, notes live in Markdown, courses live in YouTube bookmarks, checklists live in random apps—nothing reinforces anything else.
4. **Shallow motivation tricks:** Points, badges, and fake encouragement reward clicking buttons rather than genuine capability.

### 1.4 Observable Outcomes That Prove Cairn Works
Outcomes are measurable user state changes, **not** taps or streak length:
1. **Rapid Recovery After Disruption:** When a user misses plans or hits a low-energy day, they re-plan or switch to a minimum viable mode in under 60 seconds without guilt or data mess.
2. **Knowledge-to-Action Conversion:** Concepts saved from videos, books, or psychology reflections turn into rehearsable playbooks, scheduled practice blocks, or recalled prompts rather than rotting in an unread archive.
3. **Demonstrated Skill Transfer:** Across communication, English speaking, programming, or manipulation defense, the user accumulates dated practice attempts, self-checks, delayed recall checks, and real-world reflection logs showing progression from *exposed* to *applied independently*.
4. **Trustworthy Life Execution:** Important real-world commitments (documents, renewals, deep projects, study milestones) live alongside daily blocks so urgent life friction drops.

### 1.5 Product Capability vs. User Outcome vs. Implementation Detail

Never confuse these three layers in specs, UI copy, or acceptance tests:

| Product Capability (What Cairn Enables) | User Outcome (Why It Matters) | Implementation Detail (How Android Builds It — Replaceable) |
|---|---|---|
| Flexible, energy-aware daily/weekly planning with compassionate replanning | User finishes high-priority work on good days and preserves momentum on hard days | `TimeBlock` Room entities, `LifeSystem` tier selector, Compose timeline & drag-free reschedule sheet |
| Timestamped video notes linked directly to recall & practice prompts | Video insights become reusable skill cues instead of forgotten browser tabs | `VideoNote` schema, URL/SAF media reference, SM-2 queue adapter |
| Local-first optional voice recording & objective speaking metrics | User hears blind spots in pacing, pauses, and clarity safely in private | `MediaRecorder`/`AudioRecord` M4A writer, pure-Kotlin RMS/silence analyzer, backup-excluded private directory |
| Sandboxed declarative Extensions & Universal `.clx` courses | User studies any field or tailors workflows without waiting for app updates | Versioned JSON manifest + AST expression evaluator + Room storage |

### 1.6 Personal Development Domain vs. Universal Learning Engine
**`ARCHITECTURAL PROPOSAL` (`OD-06`):**
- Cairn provides **two complementary layers that share one engine**:
  1. **First-Party Personal Development Ecosystem (Content Packs + Core Workflows):** Mental steadiness, emotion/regulation reflection, cognitive biases & psychological frameworks, ethical communication & persuasion/manipulation defense, self-respect/discipline habits, posture/presentation guides, English speaking & social practice.
  2. **Subject-Independent Universal Learning System (`.clx` Format):** Any subject—Python, photography, negotiation, anatomy, guitar—runs natively using the exact same Concept -> Resource/Video -> Guided Practice -> Recall -> Rubric/Evidence -> Real-World Transfer pipeline.

### 1.7 Non-Negotiable Ethics, Safety & Honesty Boundaries

Because `OD-06` explicitly covers **mental wellbeing/stability**, **deep psychology**, **influence/manipulation literacy**, and `OD-11` covers **voice analysis**, Cairn adopts strict constitutional red lines:

| Domain | Permitted & Encouraged | Strictly Prohibited |
|---|---|---|
| **Mental Wellbeing & Stability** | Evidence-grounded self-reflection, grounding/breathing tools, cognitive-distortion awareness, pattern journaling, sleep/energy/habit correlation, clear prompt suggesting qualified human/professional support when distress persists | Medical/psychiatric diagnosis, "cure/treat anxiety/depression" claims, clinical therapy impersonation by AI, crisis interception guarantees |
| **Psychology, Influence & Manipulation Defense** | Understanding cognitive biases, persuasion mechanics, boundary setting, assertive communication, spotting dark patterns / guilt-tripping / gaslighting / coercive framing, ethical negotiation & rapport | Instructional playbooks for psychological abuse, coercive control, deception, stalking, emotional exploitation, or harming others |
| **Voice & Speech Practice (`OD-11`)** | Objective signal metrics (recording duration, speaking vs pause ratio, volume floor/clipping, words/minute if STT enabled) + user self-review rubric + clearly labeled optional AI suggestions | Claiming acoustic signals measure "confidence", "honesty", "charisma", "intelligence", or "mental state" |
| **AI Coach & Content (`OD-03`)** | Drafts, practice roleplay, structured card/course scaffolding, summarizing user-selected notes—always visibly marked **`AI-Generated Draft`** | Presenting unverified AI claims as psychological/medical/factual truth; silent background reading of private Journals |

### 1.8 Constitutional Design Principles
1. **Calm Under Load:** Every primary screen answers *"What matters right now?"* in ≤ 3 seconds; power features live one deliberate layer deeper.
2. **Honesty Over Theater:** Never fake green tests, never fake offline video playback, never inflate progress with empty XP taps.
3. **Privacy by Default, Consent by Layer:** Everything sensitive stays local & encrypted; cloud AI, remote STT, microphone, and extension privileges require explicit, revocable permission.
4. **Reversible & Portable:** No user knowledge or course is trapped inside proprietary Room blobs; export/backup/import are first-class citizens.
