# Cairn — Screen-by-Screen Audit & Redesign Specification

**Document Status:** Read-only teardown deliverable (Part E)  
**Coverage:** Every existing route/screen across **Native Android** and **Web**, evaluated with all 20 required fields. Where a runtime visual check was impossible (no Android emulator in container), visual density/a11y assessments are honestly labeled **`TECHNICAL INFERENCE`** from Compose/TSX code inspection.

---

## Screen 1: `Today` (`TodayScreen.kt` 3,881 LOC · `src/views/TodayView.tsx` 1,339 LOC)

| Field | Analysis |
|---|---|
| **1. Current purpose** | Central daily dashboard for habits, agenda, stats, and hub launchers. |
| **2. Actual user problem** | *"What small meaningful thing should I do right now without getting overwhelmed?"* |
| **3. Target user** | All users (especially beginners & low-energy days). |
| **4. What works well** | Warm editorial header (`CairnEditorialDivider`), Low-Energy/MVD concept, contextual Today focus tone (`IMPLEMENTATION_STATUS.md`). |
| **5. What is broken/confusing** | Splits Today into **4 internal tabs** (`NOW`, `AGENDA`, `PULSE`, `HUBS`) on Native, duplicating `Growth` hub navigation and `Insights` pulse stats. 3,881 LOC makes screen noisy and slow to reason about. |
| **6. Missing capability** | **Active Learning Path's "Next 10-Min Session" hero card** (e.g., *"English Speaking · Day 3: 60s Story Drill"*). Currently shows habits/blocks, not guided learning progression! |
| **7. Remove / simplify / merge** | Remove `HUBS` and `PULSE` tabs from `Today` (they belong in `Learn` & `Progress`). Merge `NOW` + compact `AGENDA` into **one calm scrollable flow**. |
| **8. Primary action** | **`Start Today's Practice (8 min)`** (or 2-min Minimum in Low-Energy mode). |
| **9. Secondary actions** | Check off essential habit · Answer 1–3 due recall cards · Tap a time slot · Evening check-in link. |
| **10. Information hierarchy** | 1) Greeting + quiet date + Low-Energy banner if active → 2) **Next Session Hero Card** (1 primary CTA) → 3) **Today's Essentials** (habits + 1 micro-challenge, max 5 visible before "Show more") → 4) **Quick Recall** (max 3 due prompts) → 5) **Today's Schedule Strip** (next 2 slots + link to full schedule). |
| **11. Empty state** | First launch: calm welcome card to pick 1–2 Starter Paths (*"Start with one small focus"*). Zero guilt, zero fake tasks. |
| **12. Loading state** | Minimal skeleton paper rows (no jarring spinner). |
| **13. Error state** | If `VaultLoadState.LockedOrCorrupt` → safe recovery/backup prompt without overwriting vault data. |
| **14. Accessibility considerations** | `48.dp` min targets (verified in Phase 8 audit), TalkBack headings, dynamic font scaling without clipped cards, never color-only completion states (icon + text). |
| **15. Mobile vs Desktop layout** | Mobile: single-column editorial paper (`max-width 600dp`, generous padding). Desktop Web: 2-column (Left: Next Session + Essentials; Right: Quick Recall + Today Strip). |
| **16. Connected objects/flows** | `ActivePath` → Practice Player; `Habit` → `EvidenceEvent`; `RecallCard` → SM-2 update; `TimeSlot` → `Progress → Schedule`. |
| **17. Key micro-interactions** | Soft haptic tick on check; inline 2-min swap button (*"Too tired? Do 2-min version"*); gentle non-shaming toast with `Undo`. |
| **18. Verification criteria** | First-time user starts a guided session in `<= 2 taps`; `0` competing primary CTAs above the fold; usable at `200%` font scale. |
| **19. Redesign rationale** | Shifts `Today` from a crowded *habit-and-hub cockpit* to a *calm daily practice studio*. |
| **20. Decision** | **`REBUILD` (Keep concept, collapse 4 sub-tabs into 1 calm flow)** |

---

## Screen 2: `Time Blocking / Schedule` (`TimeBlockingScreen.kt` + 5 files ~9,800 LOC · `src/views/TimeBlockingView.tsx`)

| Field | Analysis |
|---|---|
| **1. Current purpose** | Full multi-view time blocking suite (`today`, `week`, `month`, `inbox`, `review`, `now`, `plan`, 24h grid, solar dial, wave canvas). |
| **2. Actual user problem** | *"When today will I do my 15-minute practice — and did my day go roughly as planned?"* |
| **3. Target user** | Secondary: structured planners. Beginners only need a simple daily slot list! |
| **4. What works well** | Chronological timeline default (Phase 3), active-view projection gating, `Planned vs Actual` check-in, clean `Almanac` inbox search. |
| **5. What is broken/confusing** | Massive overkill: 7 modes + 3 canvas visualizations (`sky_stream`, `solar_dial`, `24h grid`) + 5 complex modals compete directly with core learning/self-care. |
| **6. Missing capability** | One-tap **`"Reserve 10 min for [Active Lesson]"`** right from a learning path. |
| **7. Remove / simplify / merge** | Move to `Progress → Schedule`. Default to **Simple Daily Timeline**. Hide `Week`, `Month`, `24h Square Grid`, `Solar Dial`, and `Range Split` behind an opt-in `"Advanced Calendar"` switcher. |
| **8. Primary action** | **`+ Add Time Slot`** (pre-filled with duration 15/30/45 min). |
| **9. Secondary actions** | Mark complete / check-in · Move to tomorrow · Optional reminder toggle · Toggle Calendar view. |
| **10. Information hierarchy** | Date switcher → Compact unscheduled tasks strip (collapsible) → Chronological slot cards with left accent bar → Quiet end-of-day check-in link. |
| **11. Empty state** | *"An open day. Pick one 15-minute slot for something that matters."* + 1-tap suggestion from active path. |
| **12. Loading state** | Instant local Room read / subtle paper shimmer. |
| **13. Error state** | Warn clearly if reminder permission/exact alarm missing on Android; **never** fake hard alarms on Web. |
| **14. Accessibility** | Linear timeline is naturally screen-reader friendly (unlike 24h canvas grid); keep all controls `>= 48.dp`. |
| **15. Mobile vs Desktop** | Mobile: vertical chronological list. Desktop: day timeline + collapsible side inbox. |
| **16. Connected objects/flows** | Links to `PracticeTemplate`, `Habit`, and `AlarmReminder` (decoupled from destructive deletion). |
| **17. Key micro-interactions** | Quick `"Start Timer"` → Guided Focus Player; gentle `"Slide +30m"` reschedule button. |
| **18. Verification criteria** | Adding a 15-min practice slot takes `<= 10 seconds`; timeline never overlaps text at `1.5x`–`2.0x` font scale. |
| **19. Redesign rationale** | Time blocking should *serve* practice and self-care, not hijack 25% of the top-level app. |
| **20. Decision** | **`DEMOTE & SIMPLIFY` (Keep timeline + engine; demote out of primary bottom nav)** |

---

## Screen 3: `Growth` — **14 Hubs** (`GrowthScreen.kt` 5,584 LOC + 9 files ~19,000 LOC · `src/views/GrowthView.tsx` 2,895 LOC)

**Redesign Decision:** **`SPLIT & COLLAPSE`** from 14 disconnected hubs into the unified **`Learn`** tab (`Paths`, `Library`, `Skill Tree`) + **`Progress → Skills`**. Below are the key sub-screens:

### 3A. `Paths` *(NEW unified entry replacing fragmented `DOMAINS` / `SYSTEMS` / `EXPLORATION` / `BODY`)*
- **Purpose:** Guided, end-to-end starter & custom learning paths.
- **Problem:** Beginners currently see zero structured paths for English speaking, communication, posture, fashion, or emotional maturity.
- **Primary action:** **`Continue [Active Path]`** or **`Start This Path`**.
- **Hierarchy:** Active Path(s) (max 2 recommended) → Flagship Starter Catalog (English Speaking, Social Confidence & Communication, Posture & Presentation, Emotional Maturity & Calm, Strength & Mobility) → Opt-in Lifestyle Packs (Faith/Spiritual, Martial Arts, Creative) → `"Create Custom Path"` + collapsed `"Someday Ideas"`.
- **Empty/Error:** Never blank; always shows starter catalog offline.
- **Decision:** **`REBUILD` (New Flagship Centerpiece)**

### 3B. `Library` (`LIBRARY` + `THINGS_LEARNED` + `RECALL` + Web `Playbook` + `Fieldbook` + `LIFE_ATLAS`)
- **Purpose:** One calm home for **Books, Real Video Links, Practical Playbook Scripts, Notes, and Recall Cards**.
- **Broken right now (`OBSERVED FACT`):** Native serves **`BigBuckBunny.mp4` / `ElephantsDream.mp4` / `TearsOfSteel.mp4`** as fake communication lessons! Learning items are split across **5 hubs** (`Library`, `Things I Learned`, `Recall`, `Fieldbook`, `Life Atlas`).
- **Primary action:** **`Open / Practise Resource`** or **`+ Add Book / Video Link`**.
- **Sub-filters (clean horizontal underline tabs):** `Scripts (16+)` · `Books` · `Videos` · `Notes` · `Recall`.
- **Critical honesty rule:** External video cards display `"Opens video link externally · Notes & drill stay offline"` — **zero fake bundled cartoons**.
- **Decision:** **`MERGE & FIX CONTENT` (Critical P0 fix!)**

### 3C. `Skill Tree` (`MINDMAP` 3,289 LOC + `DOMAINS`)
- **Purpose:** Customizable hierarchy of Pillars → Root Skills → Subskills → Techniques → Concepts → Habits.
- **What works well:** Defaulting to **Outline** (Phase 5) instead of forcing spatial canvas first!
- **Problem:** Currently overloaded with node metadata, competing editors, and detached from active learning paths.
- **Primary action:** **`Explore / Add Node`**. Secondary toggle: `Outline` | `Map` (visual constellation).
- **Hierarchy:** Pillar selector strip → Expandable indented Outline list showing **capability state dot** (`Unstarted` / `Practised` / `Applied` / `Consistent`), linked resources count, and 1-tap `+ Add child / Start drill`.
- **Decision:** **`KEEP & STREAMLINE` (Essential owner goal — placed cleanly inside `Learn → Skill Tree`)**

### 3D. `Roadmap / Lab / Studio / Compounding / Virtues`
- **Problem:** Five separate hubs measuring overlapping concepts (goals, milestones, balance scores, slopes, character traits).
- **Decision:** **`MERGE & DEMOTE`**:
  - `Roadmap` + `Lab` goals → **`Progress → Skills`** (goals tied to actual capability evidence).
  - `Compounding` + `Studio` → **`Progress → Insights`** (1 simple visual trend, no vanity dashboards).
  - `Franklin Virtues` → optional weekly focus card inside **`Journal`** / **`Progress → Insights`**.
  - `Fieldbook` (2,967 LOC, 10 modals!) → fold simple guide notes into **`Learn → Library → Notes`**; retire redundant collection/purpose/export dialogs once data migrated cleanly.

---

## Screen 4: `Reflect / Life Journal` (`ReflectScreen.kt` 2,074 LOC · `src/views/InsightsReflectSettings.tsx:344`)

| Field | Analysis |
|---|---|
| **1. Current purpose** | Private journaling, mood/affect labeling, CBT thought record, folders, PIN/encryption. |
| **2. Actual user problem** | *"Give me a safe, calm place to unload my head, celebrate uplifting moments, and understand my patterns."* |
| **3. Target user** | All users (core flagship pillar!). |
| **4. What works well** | `AndroidKeystoreJournalCipher`, PIN/biometric lock, folders, search, warm editorial dividers (`ReflectScreen.kt`). |
| **5. What is broken/confusing** | **Native's bottom tab labeled `"Reflect"` routes to `INSIGHTS` instead of `REFLECT`!** **Web hides `Reflect` from the mobile bottom bar entirely!** |
| **6. Missing capability** | **Direct loop back into practice:** Tagging an entry with *"awkward conversation"* or *"slumped posture"* should gently offer a 1-tap *"Try the 3-min script / drill tomorrow"* — AND a dedicated **"Uplifting Moments / Kindness"** quick tag matching the owner's goal of becoming a happier, more uplifting person. |
| **7. Remove / simplify / merge** | Move **`Journal`** into a **true 1st-class bottom tab**! Simplify folder overload to `All`, `Reflections`, `Wins & Gratitude`, `CBT Reframes`, `Voice/Notes` (keep custom folders secondary). Add `Calm Reset` (Breath + Urge Wave) button in top right. |
| **8. Primary action** | **`+ New Entry`** (warm calm paper editor). |
| **9. Secondary actions** | Quick Mood Meter (5 calm levels + granular emotion chips) · Guided prompt picker · Search/filter · Lock immediately. |
| **10. Information hierarchy** | Lock screen (if PIN on) → Quiet prompt banner (*"What stayed with you today?"*) → Chronological literary journal entries with subtle date rail & linked skill tag. |
| **11. Empty state** | *"Your private space. Nothing here leaves your device."* + 3 gentle 1-line starter prompts. |
| **12. Loading / Error** | Decrypt error fails **closed** (never silently wipes encrypted entries!). |
| **13. Accessibility** | Generous editor padding, `imePadding()` inside inner container so keyboard never hides Save button, crisp high-contrast ink. |
| **14. Decision** | **`PROMOTE & FIX NAVIGATION` (Critical P0 fix!)** |

---

## Screen 5: `Insights` (`InsightsScreen.kt` 2,507 LOC · `src/views/InsightsReflectSettings.tsx:47`)

- **Current problem:** Multi-tab analytics sprawl (`6` tabs + deep analytics + radar + impact hubs + compounding) hijacking the `"Reflect"` nav label on Native! Creates passive chart-staring without actionable insight.
- **Redesign (`Progress → Skills` & `Progress → Insights`):**
  - **`Progress → Skills`**: Clear list of skills/paths with **honest Capability Stage** (`Explored` → `Practised` → `Applied` → `Consistent`), attached Goals/Milestones, and real count (*"4 speaking drills · 2 real-life uses"*).
  - **`Progress → Insights`**: Max **3 honest cards** per view: 1) *This Week's Practice Rhythm* (simple calm bar/dots), 2) *Friction & Comeback* (*"You missed 2× after 9 PM — want to move this cue to morning?"*), 3) *Mood vs Practice* (gentle non-causal observation). Plus optional `Weekly Review` prompt.
- **Decision:** **`SIMPLIFY & RELOCATE` (Under `Progress` tab; stop calling it "Reflect"!)**

---

## Screen 6: `Urge Surfing` (`UrgeSurfingScreen.kt` · `src/views/InsightsReflectSettings.tsx:763`)

- **What works well:** Wave timer, somatic awareness chips, pre/post intensity delta, compassionate framing.
- **Problem:** Occupies a standalone route with poor discoverability.
- **Redesign:** Combine with the **single canonical `Breath Pacer`** inside a sleek **`Calm Reset`** modal/sheet launched from `Journal` header, `Today` (optional calm chip), and `⋯` sheet.
- **Decision:** **`KEEP & RELOCATE` (Merge entry with Breath Pacer)**

---

## Screen 7: `Reminders & Alarms` (`RemindersScreen.kt` 1,458 LOC · `src/views/InsightsReflectSettings.tsx:974`)

- **What works well (Native):** Direct-Boot resilient scheduling, normal vs hard lockscreen alarms, quiet hours, medicine alerts, **Alarm Health Check** (`AlarmHealthCheckSection.kt`, `OemBatteryGuideDialog.kt`) — genuinely life-changing utility on Android OEMs!
- **What is broken:** Web UI pretends hard lockscreen alarms work in a browser tab (`localStorage` only!). Native seeds `"Daily Prayer Call"` for everyone.
- **Redesign:** Keep Native's alarm engine **rock-solid and decoupled**. Add clear permission/battery status banner only when action needed. Group reminders cleanly into `Daily Cues`, `Critical Alarms (Wake/Meds)`, `Quiet Hours`. On Web, replace fake alarm toggles with an honest notice.
- **Decision:** **`KEEP & REFINE` (Native)** · **`LABEL HONESTLY / HIDE` (Web)**

---

## Screen 8: `Settings` (`SettingsScreen.kt` + `ThemeAndSafeguardsPanels.kt` + `SelfTestSection.kt`)

- **What is broken:** Mixes consumer settings (themes, PIN lock, backups) with **developer QA self-test runners** (`SelfTestEngine` 1,853 LOC!) and plugin manager links.
- **Redesign:** Clean **grouped list** (max 5 rows above fold):
  1. **Personalization & Learning** (Starter packs, Low-Energy defaults, Focus areas, Optional XP/Coins toggle, Theme Light/Dark + Palette preset, Reduced Motion)
  2. **Alarms & Quiet Hours** (links to Reminders + Alarm Reliability Check)
  3. **Privacy & Security** (PIN/Biometric lock, Screen security `FLAG_SECURE`, Encrypted Backup `.scb` & Export)
  4. **Optional Tools** (AI Coach toggle — *off by default*; Web/Data notes)
  5. **About** (Version, Offline-only privacy promise, Open-source licenses — *developer self-test hidden behind `BuildConfig.DEBUG` or 7× version tap*)
- **Decision:** **`SIMPLIFY` (Clean consumer hierarchy)**

---

## Screen 9: `AI Hub V3` (`AiHubV3Screen.kt` 1,505 LOC · `src/views/AiHubView.tsx` 1,428 LOC)

- **What is broken:** **5 developer-workbench tabs** (`Agent`, `Squads`, `Connect`, `MCP Tools`, `Queue`), 34 registered tools, OpenRouter OAuth PKCE (`cairn://auth/callback`), OpenCode CLI bridge, Multi-Agent Swarm, Keyless External Bridge, **4 duplicated AI UIs**. Completely alien to a beginner learning English speaking or posture!
- **Redesign:** **Quarantine** the MCP kernel, Multi-Agent Swarm, OpenCode CLI bridge, and PKCE workbench out of the consumer app. *(Pending explicit owner confirmation on whether owner personally requires them.)* Replace any consumer-facing AI feature with **one tiny, opt-in `Practice Coach` sheet**:
  - 3 concrete prompts only: *"Give me a 2-min English dialogue to practise"*, *"Turn my note into 3 recall cards"*, *"Help me reframe this tough moment"*.
  - Works via **manual copy/paste prompt export** (zero API key risk, zero OAuth, works with any AI app the user already uses!) + optional direct Gemini/API key strictly if enabled.
- **Decision:** **`QUARANTINE / REPLACE` (Drastic simplification)**

---

## Screen 10: `Plugins`, `Plugin Editor`, `Plugin Detail` (17,260 LOC across 13 `plugins/` files + 3 giant screens!)

- **What is broken:** A full no-code IDE (`StudioCanvasV3Screen`, `PluginVisualEditorScreen` 3,237 LOC, `PluginWorkspaceV2Screens` 1,632 LOC) sitting inside a self-improvement app whose library still serves `BigBuckBunny.mp4`! **Dependency warning:** imported by **25 files outside `plugins/`** (`Theme.kt`, `ThemePresets.kt`, `TodayScreen.kt`, `GrowthScreen.kt`, `InsightsScreen.kt`, `TimeBlockingScreen.kt`, `SettingsScreen.kt`, `GlobalModals.kt`, `McpProtocolKernel.kt`, etc.).
- **Redesign:** Do **NOT** blindly delete files in one commit (would break 25 imports!). Phase the removal: **1)** Hide from UI menus/routes → **2)** Decouple `Theme.kt` / screens from plugin host hooks → **3)** Archive `plugins/` package behind an external branch/tag if owner approves.
- **Decision:** **`REMOVE / QUARANTINE` (After dependency decoupling & owner sign-off)**

---

## UI Quality Summary (`TECHNICAL INFERENCE` from code inspection)

- **Strengths:** Zero raw colors / zero `FontWeight.Black` / zero `!!` operators / Phase 8 `48.dp` touch target pass / `CairnEditorialDivider` & `CairnProgressTrack` adopted / warm organic paper palette on Native (`#F7F4EC`, `#1D1B18`).
- **Weaknesses remaining:** Extreme **vertical bloat** in monolithic composables (`GrowthScreen.kt` 5,584 LOC, `TodayScreen.kt` 3,881 LOC); **duplicated dialogs** (`BreathPacer`, `QuickAdd`, 4 AI dialogs); **missing Search button** on Native header; **stale `#0c0c0c` dark mode** on Web `src/index.css`; **runtime visual layout, keyboard overlap, TalkBack flow, and animations remain `UNVERIFIABLE`** until tested on a real Android device/emulator.
