# Cairn — Universal Learning Experience Specification (`.clx`)

**Phase:** 2.5 | **Status:** `PROPOSED` *(Documentation-Only; Phase 3 NOT Authorized)* | **Reconciles:** `OD-04` (Curated & Personal Video), `OD-06` (Personal Dev + Universal Subject-Independent Learning), `OD-08` (Competence Redesign)  
**Date:** 2026-12-21  
**Standards Research Grounding:** Comparison of `SCORM`, `xAPI`/`cmi5`, `IMS QTI`, and `IMS Common Cartridge` verified via web search (`2026-12-21`: `iseazy.com`, `xapi.com`, `scorm.com` summaries).  
**Governance Authority:** [`CAIRN_MASTER_CONTEXT.md`](../../governance/CAIRN_MASTER_CONTEXT.md) · [`CURRENT_PROJECT_STATE.md`](../../governance/CURRENT_PROJECT_STATE.md) · [`DECISION_REGISTER.md`](../../governance/DECISION_REGISTER.md) · [`PRODUCT_ROADMAP.md`](../../governance/PRODUCT_ROADMAP.md) · [`ENGINEERING_LESSONS.md`](../../governance/ENGINEERING_LESSONS.md) · [`VERIFICATION_LEDGER.md`](../../governance/VERIFICATION_LEDGER.md)

---

## 1. Honest Evaluation of Existing Learning Standards (Item 13)

| Standard | What It Actually Solves | Why It Does NOT Solve Cairn's Core Need Alone | How Cairn Relates to It |
|---|---|---|---|
| **SCORM (1.2 / 2004)** | Packaging self-paced HTML/JS slides in `.zip` (`imsmanifest.xml`) for browser LMS tracking | Requires a browser runtime frame + LMS (`xapi.com` / `scorm.com`); clunky offline mobile UX; Cairn explicitly rejects `WebView` (`VERIFIED FACT`: zero WebViews in Cairn) | **Do not adopt as runtime.** Optionally support *metadata extraction* of external reading links later if ever needed. |
| **xAPI / cmi5** | Capturing granular `Actor-Verb-Object` learning telemetry anywhere offline/online into an LRS | Tracks events (*what happened*), does **not** define course curriculum structure, UI exercises, SM-2 cards, or rubrics (`xapi.com`) | **Adopt the concept** for internal `PracticeEvidenceEvent` logs (timestamped action-verb evidence objects exportable as xAPI-aligned JSON if desired!). |
| **IMS QTI** | Standardized XML test-bank items & scoring rubrics | Heavy academic XML schema; covers quizzes only—not videos, timed communication drills, voice self-checks, or habit transfer | **Do not mandate QTI XML.** Support lightweight MCQ/Cloze/Rubric items cleanly inside JSON with future QTI->`.clx` converter option. |
| **IMS Common Cartridge (CC)** | Packaging academic syllabi, web links, discussions, QTI, LTI links | Built for Canvas/Blackboard institutional LMS; over-engineered XML boilerplate for solo self-learners on Android | **Adopt hierarchical Course -> Module -> Unit structure** in clean JSON/Markdown instead of heavy XML. |
| **Markdown + JSON Bundle (`.clx`)** | Human-readable, AI-authorable, version-controllable offline bundle | Requires publishing a clean documented schema | **SELECTED FORMAT** (Open `.clx` zip or single `.clx.json`: `manifest.json` + Markdown lessons + JSON drills/rubrics + local media refs). |

---

## 2. Core Universal Learning Engine Specification (All 20 Required Capabilities)

### 2.1 Package Format, Identity & Lifecycle (Items 1, 14, 15, 16)
A **Cairn Learning Experience (`.clx`)** is a portable `.zip` archive (or single self-contained `.clx.json`) containing:
- `manifest.json`: `packageId` (reverse-DNS), `schemaVersion`, `contentVersion` (SemVer), `title`, `domainTags` (`psychology`, `communication`, `programming`, `photography`, etc.), `license`, `attribution`, `difficultyRange`, `prerequisites`, `offlineCapabilities` (`FULL_OFFLINE` | `HYBRID_ONLINE_VIDEO`).
- **Import / Conflict / Export:**
  - Validate ZIP size (`max 100 MB` media cap, ZIP-slip path canonicalization, safe entry count limit) before extraction.
  - On re-import of an existing `packageId`: preserve all user progress, SM-2 schedules, video timestamps, and notes—show diff summary (`New/Updated Units`) instead of overwriting state.
  - Export supports **Clean Author Package** (shareable curriculum without personal notes) or **Personal Study Archive** (includes user notes & video bookmarks).

### 2.2 Hierarchical Structure & Dependencies (Items 2, 11)
`Course / Path` -> `Modules` -> `Units (Lessons / Labs / Scenarios)` -> `Learning Objects`:
- **Concept Nodes:** Core mental models, syntax rules, psychological biases, or photographic principles (`FeynmanPrompt` + `MisconceptionAlerts`).
- **Prerequisites & Flexible Unlocking:** Units can declare `recommendedPrerequisites` (soft warning *"Recommended: Complete Active Listening Basics first"* + **"Jump Anyway"** override—respecting adult autonomy).

### 2.3 Multi-Modal Content & Video Integration (Items 3, 4, 17 — `OD-04`)
Every Unit can combine:
1. **Offline Text & Diagrams:** Sanitized Markdown + local bundled PNG/SVG assets (`100%` offline).
2. **External Curated/Personal Videos:** `VideoResource` with `sourceUrl` (`https://` validated), `creatorAttribution`, `playlistGroup`, `estimatedDurationSec`, and explicit **`Requires Internet`** badge. Cairn **never claims** to own or cache copyrighted streams.
3. **Personal Local Videos:** User-selected device file via Android Storage Access Framework (`ACTION_OPEN_DOCUMENT` persisted URI permission)—playable offline with zero copy bloat.
4. **Video Learning Tools:** Clickable `TimestampNote` (`mm:ss` -> jump/open link), bookmark markers, playback position memory (`VideoPlaybackProgress`), and 1-tap **"Turn Note into Recall Card / Playbook Cue"**.

### 2.4 Practice, Active Recall, Rubrics & Real-World Transfer (Items 5–10, 12, 18, 19)
- **Supported Exercise Types:**
  - `RECALL_CARD` (Question/Prompt -> Answer + optional hint; feeds **one canonical SM-2 queue** resolving the duplicate `SM2Algorithm`/`SpacedRepetitionEngine` split in `Sm2SpacedRepetitionEngine.kt`).
  - `FEYNMAN_EXPLAIN` (User explains concept simply -> self-checks against key pillars).
  - `SCENARIO_DECISION` (Branching realistic prompt—e.g., handling a manipulative guilt-trip or debugging race condition -> feedback on *why* each choice works).
  - `TIMED_DRILL` / `VOICE_PROMPT` (`OD-11`: speaking prompt, duration target, optional recording & self-rubric).
  - `REAL_WORLD_CHALLENGE` (Take action in life/code/camera today -> log dated reflection/evidence artifact).
- **Skill / Rubric Assessment:** Explicit behavioral anchors (e.g., *Level 1: Named the tactic; Level 2: Held boundary calmly without over-explaining*) so mastery comes from structured reflection, not button spam (`OD-08`).
- **Missing Media / Broken Video Handling (Item 20):** If offline or external video URL returns 404/unavailable: unit remains studyable via its **mandatory offline text summary + exercises**, renders an actionable *"Video offline/unavailable — Open in Browser / Replace Link / Study Offline Summary"* state, and never crashes or blocks progression.

---

## 3. Worked `.clx` Example & Cross-Domain Proof

### 3.1 Conceptual `.clx` Package Layout
```text
ethical-boundaries-and-persuasion.clx (zip)
├── manifest.json
├── assets/
│   └── framing-loop-diagram.svg
├── modules/
│   ├── 01_recognizing_coercive_framing/
│   │   ├── unit.json            # Video link + offline summary + prerequisites
│   │   ├── guide.md             # Grounded concepts & safety disclaimers
│   │   ├── scenarios.json       # Branching boundary-setting drills
│   │   ├── recall.json          # SM-2 seed prompts
│   │   └── rubric.json          # Self-assessment & real-world transfer prompt
```

### 3.2 Full Worked Example: *Psychology & Manipulation Defense (`OD-06`)*
- **Unit 1.1 (`Recognizing False Urgency & Guilt Framing`):**
  - **Safety Header:** Educational awareness & assertive boundary skill—zero coercive counter-manipulation tactics.
  - **Curated/Personal Video Slot:** External expert lecture URL (`00:00`–`18:40`) + mandatory offline 400-word summary if network unavailable.
  - **Timestamped Note Action:** User pauses at `07:22` -> saves note *"Notice forced binary choices"* -> promotes to `Vault -> Playbook Cue`.
  - **Guided Practice (`SCENARIO_DECISION`):** Manager/peer says *"If you cared about this team you'd skip your family boundary tonight."* User evaluates responses, writes their own calm 1-sentence boundary, and optionally records a 20-second spoken delivery (`OD-11`) to check tone/pacing privately.
  - **Transfer Challenge (`Stage 5 -> 6`):** Log 1 real situation within 7 days where a boundary was held calmly; 21 days later, `Learn` triggers a **Delayed Retention Check** (`OD-08`).

### 3.3 Proof of Subject Independence: *Programming* & *Photography*
Without changing a single line of Kotlin engine code:
- **Programming (`Rust Ownership & Lifetimes`):** Same `.clx` schema maps `guide.md` (borrow-checker rules + SVG diagram), external conference talk URL with timestamped notes at `14:05`, `FEYNMAN_EXPLAIN` (*"Explain why two mutable references alias"*), `SCENARIO_DECISION` (predict compiler error), `REAL_WORLD_CHALLENGE` (refactor a module using slices), and 30-day SM-2 retention checks.
- **Photography (`Natural Portrait Lighting & Composition`):** Same `.clx` schema maps curated behind-the-scenes lighting video, offline visual ratios diagram, `TIMED_DRILL` (*"Shoot 5 window-light angles in 10 minutes"*), `rubric.json` (*Check catchlights, harsh shadow falloff, background separation*), and `Vault -> Playbook` field checklist card for outdoor shoots.
