# Cairn — Information Architecture (Phase 2 Specification)

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY** (zero code changed).  
**Depends On:** `OD-01`, `OD-02`, `OD-03`, `OD-05`, `OD-06`, `OD-08`, `OD-09`, `OD-10` (**`USER APPROVAL REQUIRED`**).  
**Supersedes:** Previous teardown version of `INFORMATION_ARCHITECTURE.md` by adding full evaluation of the 4-tab model, complete hierarchy, empty/first-use/returning states, and explicit handling of unresolved decisions.

---

## 1. Are Four Primary Destinations (`Today`, `Learn`, `Journal`, `Progress`) Genuinely Sufficient?

**Evaluation (`PROPOSED DESIGN` — `ASSUMPTION` requiring usability test `PH-06`):**

| Alternative Model | Strength | Fatal Weakness |
|---|---|---|
| **3 tabs** (`Today`, `Learn`, `Journal`) | Lowest visual density | Forces `Progress`, `Skills`, and `Schedule` into `Today` or `More`, hiding proof of growth |
| **5 tabs** (`Today`, `Schedule`, `Learn`, `Journal`, `Progress`) | Direct 1-tap Schedule | Crowds narrow Android phones (`360dp`) once center `+` is added (`6` items total!), and elevates `Schedule` above learning/reflection |
| **4 tabs + Center `+`** (`Today`, `Learn`, `Journal`, `Progress`) | Clear 1-word human labels, balanced thumb reach on `360dp+` phones, separates **doing (`Today`)**, **learning (`Learn`)**, **reflecting (`Journal`)**, and **reviewing (`Progress`)** | `Schedule` / `Alarms` require **2 taps** (`Bell` in header or `Progress → Schedule`) — acceptable **if** header `Bell` stays 1 tap away! |

**Verdict (`PROPOSED DESIGN`):** **Yes — 4 primary destinations + contextual `+` + persistent `Bell` (Reminders/Alarms)** is the cleanest coherent model. It eliminates the 14-hub soup (`GrowthHub` enum, `SanctuaryViewModel.kt:207`) while giving **Journal** its rightful first-class home (fixing **`P-02`**!).

---

## 2. Complete Product Hierarchy

```text
Cairn (PROVISIONAL)
├── Persistent Top Header
│   ├── Low-Energy Toggle ("Low-Energy Day" — replaces jargon "MVD")
│   ├── Global Search (offline lookup across paths, skills, scripts, library, unlocked journal, reminders)
│   ├── Bell → Reminders & Alarms (Android native alarms + Alarm Health Check; Web = honest notice)
│   └── More (⋯) → Secondary Sheet
│       ├── Calm Reset (Breath Pacer + Urge Wave Timer)
│       ├── Life Toolkit (Brain Dump · 2×2 Matrix · Simple Decision Draft) [OPTIONAL]
│       ├── Optional Packs (Faith & Spiritual · Martial Arts · Creative · Strength) [OD-01]
│       ├── Practice Coach (PROVISIONAL: manual prompt copy; full AI Lab slot pending OD-03)
│       ├── Advanced Tools (PROVISIONAL isolated slot for Plugins/Harness ONLY if OD-02/OD-03 keep them)
│       ├── Settings & Privacy
│       ├── Backup & Recovery (.scb encrypted / JSON)
│       └── Lock App Now (visible only when PIN/Biometric lock enabled)
│
├── Bottom Nav 1: Today (/today)
│   ├── Greeting & Gentle Context (Low-Energy banner OR Returning-after-gap welcome if applicable)
│   ├── Next Practice Hero (1 primary action: active path lesson OR chosen practice template)
│   ├── Today's Essentials (habits/routines using Min/Std/Stretch scaling — flat list)
│   ├── Quick Recall (max 3 due SM-2 cards; hidden during Low-Energy Day)
│   ├── Compact Today Slot Strip (0–3 scheduled items; tap → Progress → Schedule)
│   └── Gentle Evening Check-In Cue (links straight to Journal Write)
│
├── Bottom Nav 2: Learn (/learn)
│   ├── Tab: Paths (Active path + Guided Starter Paths + "Not sure where to start?" + 1-page Practice Templates + Someday Ideas)
│   ├── Tab: Library (Books · Videos [honest user/curated links] · Practical Scripts [16+ ported] · Notes · Recall Deck)
│   └── Tab: Skill Tree (Outline view default · Optional Map view · Add custom Pillar/Skill/Subskill/Technique/Concept)
│
├── Center Action: (+) Quick Capture Sheet (max 6 actions)
│   ├── Quick Journal Note
│   ├── Start Practice (timer / speaking / posture / breath)
│   ├── Add Habit or Task
│   ├── Schedule Today Slot
│   ├── Save Book / Video Link
│   └── Add Reminder / Alarm
│
├── Bottom Nav 3: Journal (/journal)  [FIRST-CLASS — Fixes P-02!]
│   ├── Tab: Write (Mood check · Granular feeling · Uplifting Win · Guided prompt · Optional CBT Reframe · Link to Skill)
│   ├── Tab: Archive (Entries · Folders · Search · Tag/Skill filter)
│   └── Contextual Header Action: Calm Reset (Breath Pacer / Urge Wave)
│
└── Bottom Nav 4: Progress (/progress)
    ├── Tab: Skills (Evidence-of-Capability list: Unstarted → Explored → Practised → Applied → Consistent + Milestones)
    ├── Tab: Schedule (Simple single-day timeline default · Optional "Calendar View" toggle [OD-09] · Alarms link)
    └── Tab: Insights (Calm weekly review · Rolling rhythm · Friction flags · Mood/practice patterns · Optional Virtues note)
```

---

## 3. Global Actions vs Contextual Actions

| Scope | Actions | Placement |
|---|---|---|
| **Global (every primary tab)** | `Low-Energy Day` toggle · `Search` · `Reminders/Alarms` · `More (⋯)` · `Quick Capture (+)` | Persistent header + center bottom bar |
| **Contextual (`Today`)** | Start/resume practice · Switch item to 2-min Minimum · Snooze/reschedule today · Rate recall card | Inline on each row/card |
| **Contextual (`Learn`)** | Start path · Add own video/book link · Launch 1-page script · Convert note to recall card · Add custom skill node | Inside selected tab |
| **Contextual (`Journal`)** | `Calm Reset` · Attach skill tag · Mark *Win* or *Friction* · Offer gentle tomorrow 2-min drill (dismissible) | Editor header / footer |
| **Contextual (`Progress`)** | Adjust cue time / shrink minimum after friction · Toggle `Calendar View` (`OD-09`) · Open Alarm Health Check | Section action |

---

## 4. Settings, Privacy & Account Structure (`⋯ → Settings`)

**`VERIFIED FACT`:** Cairn has **no mandatory account or cloud backend**. Settings must stay plain, concise, and free of developer QA noise:

1. **Daily Experience:** Low-Energy defaults, Recall daily cap (`0–10`, default `3`), Show optional XP & Rewards (`default OFF` pending `OD-08`), Calendar View toggle (`OD-09`).
2. **Appearance & Accessibility:** Theme (`Warm Organic Editorial` default, `Nordic Slate`, `Solaris Warmth`), Light / Dark / System, Font preset, Reduced motion, Haptics (Android).
3. **Alarms & Notifications (Android):** Notification channels, **Alarm Reliability Check** (`AlarmHealthCheckSection` — **KEEP visible!**), OEM battery guide (`OemBatteryGuide`), quiet hours. *(Web: displays honest statement that background alarms are Android-only.)*
4. **Privacy & Security:** PIN lock toggle, Biometric unlock toggle (Android), Auto-lock timeout, Screen privacy (`FLAG_SECURE`, Android).
5. **Data, Backup & Recovery:** Encrypted `.scb` export/import (Android), JSON export/import, Pre-import restore point browser, Corrupt-vault quarantine inspection.
6. **Optional Packs & Advanced:** Manage opt-in packs (*Faith & Spiritual*, *Martial Arts*, *Strength & Mobility*, *Creative*), isolated AI/Plugin slots **only if kept per `OD-02`/`OD-03`**.
7. **About & Diagnostics:** Version, Licenses, Offline Privacy Summary. *(`SelfTestSection` gated strictly behind `BuildConfig.DEBUG` or 7× version tap — removed from default consumer view!)*

---

## 5. Notifications, Reminders & Quiet Behavior

- **Hard Isolation Invariant (`VERIFIED FACT` rule from `AGENTS.md`):** Wake-up, medicine, and user-created hard alarms are **completely isolated** from learning streaks, missed-day resets, or AI suggestions.
- **Learning nudges:** Soft, single-line, **never guilt-based**, capped gently (default max 1/day), automatically softened during `Low-Energy Day` mode and quiet hours.
- **Missed notifications:** Never stack 10 nagging reminders after days away — show 1 quiet summary inside the app on return.

---

## 6. First-Use, Empty & Returning-User States

| State | Design Behavior (`PROPOSED DESIGN`) | Anti-Pattern Eliminated |
|---|---|---|
| **First-Use (Day 0)** | Neutral welcome (< 60s) → choose 1–2 Focus Areas (or Start Blank / Optional Packs) → optional reminder time → land on Day 1 `Today` | Preloaded `Namaz`, `Quran`, `Martial arts`, `PCT Hike`, fake `BigBuckBunny.mp4` |
| **Empty (`Library`)** | Calm serif line (*"Your saved books, videos, and scripts appear here."*) + `[Add link]` + `[Browse 16 starter scripts]` | Fake placeholder cartoons disguised as lessons |
| **Empty (`Journal`)** | Private reassurance (*"Encrypted on this device."*) + 1 soft prompt + blank writing box | Blank terrifying void or guilt reminder |
| **Empty (`Progress`)** | Honest explanation (*"Real progress builds from your first practice or real-world attempt."*) + `[Start a 5-min practice]` | Fake `0` streak red warnings or artificial XP `Lv.1` banners |
| **Returning After Gap (≥ 3–14+ days)** | Warm neutral banner on `Today`: *"Welcome back — no catch-up needed."* Offers: (1) 2-min reset step, (2) Archive stale overdue cues, (3) Switch focus. Preserves **all** past records intact | Giant overdue backlog, `"Streak lost!"` shame messaging |

---

## 7. Complete Mapping of Existing Features → New IA (Zero Orphaned User Data)

| Existing Feature / Hub (`VERIFIED FACT`) | Provisional New Home | Status / Dependency |
|---|---|---|
| `TODAY` (`NOW`/`AGENDA`/`PULSE`/`HUBS`) | `Today` (single calm flow) | Redesign |
| `GROWTH → LIBRARY` | `Learn → Library` | Fix fake videos (`OD-04`) |
| Web `RealLifeToolkit → Playbook` (16 scripts) | `Learn → Library → Scripts` | Port to Native |
| `GROWTH → MINDMAP` + `DOMAINS` | `Learn → Skill Tree` (Outline default + Map toggle) | Improve |
| `GROWTH → SYSTEMS` | Embedded in `Today` / `Paths` / `Progress → Skills` | Elevate |
| `GROWTH → THINGS_LEARNED` + `RECALL` | Unified `Recall` queue (`Learn → Library → Recall`; cap 3 on `Today`) | Merge |
| `GROWTH → BODY` (Calisthenics) | Optional Starter Path / Pack (`Strength & Mobility`) | Demote to optional |
| `GROWTH → ROADMAP` + `LAB` | `Progress → Skills` (Goals & Milestones) | Merge |
| `GROWTH → STUDIO` + `COMPOUNDING` + `INSIGHTS` | `Progress → Insights` | Simplify & trim |
| `GROWTH → VIRTUES` | Optional weekly reflection card in `Journal` / `Insights` | Demote |
| `GROWTH → EXPLORATION` (`PCT Hike`) | Optional `Someday` section in `Learn → Paths` | Demote & clean seed |
| `GROWTH → LIFE_ATLAS` + `Fieldbook` | `Learn → Library → Notes` | **`OPEN DECISION OD-10`** |
| `REFLECT` (was unreachable from bottom tab!) | `Journal` (Primary Bottom Tab 3) | Fix **`P-02`** |
| `URGE` (Urge Surfing) | `Calm Reset` (`Journal` header + `⋯`) | Relocate |
| `TIME_BLOCK` (`10,097` LOC UI) | `Progress → Schedule` (day view default; Calendar toggle) | **`OPEN DECISION OD-09`** |
| `REMINDERS` | Header `Bell` → `Reminders & Alarms` | Keep (Native) / honest label (Web) |
| `SETTINGS` + `SelfTestSection` | `⋯ → Settings` (`SelfTest` debug-gated) | Simplify |
| `AI_HUB` / Harness / Swarm / MCP | Isolated slot in `⋯` pending **`OD-03`** | **`USER APPROVAL REQUIRED`** |
| `PLUGINS` / Visual Editor / Detail | Isolated slot in `⋯` pending **`OD-02`** | **`USER APPROVAL REQUIRED`** |
| `Faith` (`Namaz`, `Quran`) & `Martial arts` | `⋯ → Optional Packs` (1-tap opt-in) | **`OPEN DECISION OD-01`** |
