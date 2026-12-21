# Cairn — Product Problem Register (First-Principles Teardown)

**Document Status:** Read-only teardown deliverable (Part C)  
**Purpose:** Ruthlessly identify and rank the structural product defects that prevent Cairn from fulfilling its owner's goals. Every entry maps directly to verified source evidence.

---

## Summary Severity Distribution

| Severity | Count | Core Theme |
|---|---:|---|
| **P0 — Existential / Trust-Breaking** | 4 | Fake sample videos, nav-label deception, zero flagship learning paths, platform-builder scope inversion |
| **P1 — Severe UX & Learning Friction** | 6 | 14-hub soup, hardcoded personal defaults, dual-app divergence, hidden Journal, fragmented progress, monster monoliths |
| **P2 — Structural Drag & Confusion** | 5 | Premature gamification, duplicate modals/AI surfaces, developer diagnostics in consumer UI, alarm/learning entanglement, unguided blank-slate anxiety |

---

## Answering the 15 Core Diagnostic Questions

### P-01 — Fake Placeholder Videos Disguised as Real Lessons *(P0 · Critical)*
- **Which question it answers:** *Which features fail to deliver genuine learning value? Where is trust broken?*
- **Evidence (`OBSERVED FACT`):** `SeedDataFactory.initialVideos()` (`PinSecurityAndBackupEngine.kt:970-978`) maps titles like *"The Art of Active Listening"*, *"How to Set Healthy Boundaries Without Guilt"*, and *"Crucial Conversations"* to `BigBuckBunny.mp4`, `ElephantsDream.mp4`, `TearsOfSteel.mp4`, and `ForBiggerBlazes.mp4`.
- **Why it is a problem:** Opening a self-care/communication lesson and seeing a cartoon bunny destroys user trust instantly and makes the app feel like an unfinished demo.
- **Who it affects:** Every single new user who taps Library → Videos.
- **Consequences:** Immediate churn, perceived dishonesty, zero real learning transfer.
- **Recommended solution (`DESIGN RECOMMENDATION`):** Replace fake sample URLs with either (a) verified, curated embeddable/external educational video links (e.g., clearly marked external YouTube links with companion structured notes + drill), or (b) honest user-importable video lesson cards (`"Paste video link"`) with Cairn's structured reflection + recall wrapper.
- **Alternatives & trade-offs:** Self-hosting real video lessons gives offline playback and full control, *but* carries massive production, storage, bandwidth, and licensing cost. External curated links + offline text guides are dramatically cheaper and legal, *at the trade-off* of requiring internet to watch the video itself.

---

### P-02 — Bottom Navigation Misleads Users ("Reflect" Opens Insights, Web Hides Reflect) *(P0 · Critical)*
- **Which question it answers:** *Which parts of navigation are illogical, confusing, or broken?*
- **Evidence (`OBSERVED FACT`):**
  - Native `AppShellChrome.kt:931-938`: tab labeled **`"Reflect"`** binds to `BottomNavGroupId.INSIGHTS` and navigates to `SanctuaryRoute.INSIGHTS` (analytics/charts), NOT `SanctuaryRoute.REFLECT` (Journal). `TodayNavigationEngine.kt:9-14` has no `REFLECT` nav group.
  - Web `src/App.tsx:565-571`: mobile bottom bar renders `Home`, `Schedule`, `+`, `Growth`, `Insights` — **Journal/Reflect is completely inaccessible from the bottom bar on mobile.**
- **Why it is a problem:** Personal reflection and Life Journal are one of the owner's **two original flagship pillars**. Users tapping "Reflect" expecting to write a journal entry land on radar charts and heatmaps.
- **Who it affects:** 100% of mobile users on both platforms.
- **Consequences:** Core reflection habit breaks before it starts; broken trust in UI labels.
- **Recommended solution (`DESIGN RECOMMENDATION`):** Give **Journal / Reflect** a true first-class destination (with Insights accessible as a tab inside **Progress** / **You**, NOT hijacking the word "Reflect"). Align Web and Native nav labels identically.
- **Alternatives & trade-offs:** Using 5 tabs (`Today`, `Learn`, `Practice`, `Journal`, `Progress`) gives direct 1-tap access to everything, *but* crowds narrow phones. Using 4 tabs (`Today`, `Paths`, `Journal`, `You/Progress`) with a contextual `+` keeps breathing room while putting Journal front and center (recommended).

---

### P-03 — Complete Absence of Flagship Learning Paths Matching the Owner's Stated Goals *(P0 · Critical)*
- **Which question it answers:** *Is the product solving the right problem? What is missing? Would a beginner know where to start?*
- **Evidence (`OBSERVED FACT`):** `SeedDataFactory.initialNodes()` (`PinSecurityAndBackupEngine.kt:644-674`) has **zero** English speaking, pronunciation, conversation fluency, fashion/wardrobe, body-language, or uplifting-character tracks. `initialExplorations()` contains *"Hike Pacific Crest Trail Section"*.
- **Why it is a problem:** Cairn claims to help people improve English speaking, communication, posture, fashion, confidence, and emotional maturity — yet ships generic productivity nodes (`Deep-dive a topic`, `Work on main goal`) and random personal hobbies (`Martial arts drills`, `PCT Hike`).
- **Who it affects:** Beginners trying to follow a structured path in the owner's actual target domains.
- **Consequences:** Blank-slate paralysis; user must act as their own curriculum designer before they can even start Day 1.
- **Recommended solution (`DESIGN RECOMMENDATION`):** Ship **4 complete, opinionated, beginner-to-capable Starter Paths** (e.g., *Everyday English Speaking*, *Calm Social Confidence & Communication*, *Posture, Grooming & Presentation*, *Emotional Maturity & Daily Calm*), each containing real stages: **Learn → Drill → Real-Life Challenge → Reflect → Review**.
- **Alternatives & trade-offs:** Keeping generic templates maximizes flexibility for power users, *but* fails beginners completely. Guided optional paths preserve customization inside **Customize / Skill Tree** while solving Day 1.

---

### P-04 — Massive Scope Inversion: Meta-Platform Infrastructure Dwarfs Actual Self-Improvement Product *(P0 · Critical)*
- **Which question it answers:** *Where is the app bloated? Which features exist because they were technically interesting rather than genuinely helpful?*
- **Evidence (`OBSERVED FACT`):**
  - `plugins/` = **17,260 LOC** (13 files, imported by 25 files outside `plugins/`), including `PluginVisualEditorScreen.kt` (3,237 LOC) and `StudioCanvasV3Screen.kt` (1,333 LOC) — **68% the size of the entire Web app**.
  - `domain/harness/` + AI engines (`CloudAiHubEngine` 1,852 + `ManualAiHandoffEngine` 1,670 + `WholeAppControlRegistry` 1,479 + `AiHubV3Screen` 1,505 + `CairnAgentHarnessEngine` 705 + `DirectAiTransportClient` 633 + `AiContextGraphBuilder` 514 + `OpenRouterOAuthHelper` + `McpProtocolKernel` + `MultiAgentSwarmEngine` + `OpenSourceHarnessClient`) = **~11,400+ LOC**!
  - `SelfTestEngine.kt` (1,853 LOC) + `DeviceSelfTestRunner.kt` (1,800 LOC) = **3,653 LOC** of in-app QA diagnostics surfaced inside consumer Settings!
  - Combined **> 32,000 LOC** of platform/meta/diagnostic infrastructure — while **English speaking lessons = 0 LOC** and **real video lessons = 0**.
- **Why it is a problem:** Every extra 10,000 LOC of plugin/AI/diagnostic engineering multiplies build failures, test surface, UI clutter, security risk (`cairn://auth/callback`, external API calls, archive imports), and cognitive overload — while starving the actual human transformation product.
- **Who it affects:** Both users (confusion, bloated APK, cluttered menus) and maintainers (velocity collapse, regressions, impossible manual review).
- **Consequences:** Slow-killing maintainability death spiral — literally demonstrated by the recurring CI compile errors, duplicate code, and 5,500-LOC screens already documented in `BUG_REGISTER.md`.
- **Recommended solution (`DESIGN RECOMMENDATION`):** **Freeze and quarantine** the Plugin Studio IDE, Multi-Agent Swarm, MCP kernel, and OpenCode CLI bridge out of the main consumer product (after verifying owner sign-off and decoupling the 25 external imports!). Keep **one tiny, practical, optional AI Coach surface** (or manual prompt export) strictly scoped to helping with *learning, speaking practice, and reflection*. Move `SelfTestEngine` behind a debug-only build flag or developer screen.
- **Alternatives & trade-offs:** Keeping plugins/MCP creates a differentiator for niche technical tinkerers, *but* makes shipping a cohesive, reliable self-development product nearly impossible for a solo/small team.

---

### P-05 — 14-Hub "Growth" Soup Creates Severe Fragmentation and Overlap *(P1 · High)*
- **Which question it answers:** *What causes confusion, fatigue, overwhelm, or abandonment? Which screens/hubs overlap or compete?*
- **Evidence (`OBSERVED FACT`):** Native puts **14 hubs** under `GROWTH` (`DOMAINS`, `SYSTEMS`, `THINGS_LEARNED`, `ROADMAP`, `MINDMAP`, `BODY`, `STUDIO`, `LAB`, `RECALL`, `LIBRARY`, `EXPLORATION`, `COMPOUNDING`, `VIRTUES`, `LIFE_ATLAS`); Web puts **13 hubs** under `growth`. Look at the overlap:
  - Learning & Recall are scattered across **5 separate hubs:** `LIBRARY` (books/videos), `THINGS_LEARNED` (SM-2 deck), `RECALL` (Feynman studio), `MINDMAP` (concept graph), `LIFE_ATLAS` (notes/atlas).
  - Planning & Direction are scattered across **5 separate hubs:** `DOMAINS`, `SYSTEMS`, `ROADMAP`, `LAB` (Progression Lab), `STUDIO` (Transformation).
  - Progress & Character are scattered across **3 more hubs:** `COMPOUNDING`, `VIRTUES` (Franklin Virtues), `INSIGHTS` (Analytics).
  - Plus **separate `EXPLORATION` (wishlist)**, **separate `BODY` (Calisthenics)**, **separate `Fieldbook` (2,967 LOC)**, and **separate `Real-Life Playbook` (Web only!)**.
- **Why it is a problem:** A learner who wants to *"learn from a book chapter, practice speaking it, schedule 10 min tomorrow, and remember it next week"* has to bounce across **4–6 disconnected hubs** with different vocabularies!
- **Who it affects:** All users, especially beginners and inconsistent learners.
- **Consequences:** Feature blindness, high tap cost, abandoned half-used hubs, duplicate data models (`connectedDomains` vs `nodes` vs `lifeSystems` vs `roadmaps`).
- **Recommended solution (`DESIGN RECOMMENDATION`):** Collapse 14 hubs into **3 coherent pillars** inside the app:
  1. **Paths & Library** (unified learning paths, books, videos, playbooks, custom Skill Tree Outline/Map).
  2. **Practice & Daily Plan** (habits, scheduled sessions, speaking/posture/calisthenics drills, SM-2 + Feynman recall in one review queue).
  3. **Journal & Progress** (private reflections, character/virtues check, real capability evidence, gentle insights).
- **Alternatives & trade-offs:** Keeping 14 named tabs makes every past feature feel "preserved," *but* guarantees nobody understands the app as a whole.

---

### P-06 — Hardcoded Personal Cultural/Religious Defaults Alienate General Users *(P1 · High)*
- **Which question it answers:** *Does the product assume the wrong defaults? Would a beginner know where to start?*
- **Evidence (`OBSERVED FACT`):** `SeedDataFactory.initialNodes()` (`PinSecurityAndBackupEngine.kt:651,672-673`) seeds `🕌 Faith` (`Daily Prayer (Namaz)` 5x/day `critical`, `Quran recitation` `high`) and `initialAlerts()` seeds `Daily Prayer Call`, plus `Martial arts drills`.
- **Why it is a problem:** If Cairn is only for one individual, hardcoded defaults are convenient. For *any* other user (different faith, secular, or different hobbies), seeing mandatory `Namaz` prayer tracking labeled `critical` immediately breaks universal belonging and forces manual deletion during onboarding.
- **Who it affects:** Every new user who doesn't share the author's exact personal routine.
- **Consequences:** First-impression alienation; clutter on Day 1 Today screen.
- **Recommended solution (`DESIGN RECOMMENDATION`):** Replace hardcoded personal seeds with **neutral, universal onboarding choices** plus **optional opt-in Starter Packs** (including a *"Faith & Spiritual Practice (Islamic / Custom)"* pack and a *"Martial Arts & Movement"* pack). Nothing personal is lost for the owner — it's simply chosen in 1 tap instead of forced on everyone.

---

### P-07 — Web and Native Are Diverging Into Two Different Products *(P1 · High)*
- **Which question it answers:** *Which parts are inconsistent across Web and Native?*
- **Evidence (`OBSERVED FACT`):**
  - Palette: Native uses Warm Organic Editorial (`#F7F4EC`, `#1D1B18`); Web still uses old Ink & Ember (`#f6f5f2`, `#0c0c0c`).
  - Features: Native has `LIFE_ATLAS`, `Fieldbook`, `PluginVisualEditor` (17k LOC), Room v5, encrypted `.scb`, Keystore cipher, real alarms, widget. Web has `Real-Life Playbook` (16 scripts — **superior practical content!**), `CommandPalette` (`⌘K`), `localStorage` only, non-functional browser "alarms", 13 hubs.
  - Navigation: Desktop Web has 5 tabs; Mobile Web omits `Reflect`; Native labels `Insights` as `"Reflect"`.
  - Code duplication: Core engines (SM-2, compounding, radar, roadmap, mind map, harness) are maintained twice in Kotlin AND TypeScript — bugs fixed in one silently survive in the other (proven by `W-BUG-14`/`N-BUG-13` and `W-BUG-15`/`N-BUG-14`).
- **Why it is a problem:** Double engineering cost, contradictory user experience, and constant feature drift.
- **Recommended solution (`DESIGN RECOMMENDATION`):** Pick **one primary product** (Native Android per `README.md`) and explicitly define Web's role: either **(a) a shared design-token & content-spec companion/prototype** mirroring Native's exact IA and palette, or **(b) paused** until Native's core product is validated. Never keep rewriting 17k-LOC engines in two languages simultaneously without a single source of truth.

---

### P-08 — Passive Tracking & Streak/XP Mechanics Pretend To Measure Capability *(P1 · High)*
- **Which question it answers:** *Which features encourage passive consumption or fake progress instead of real growth? Where is the learning loop incomplete?*
- **Evidence (`OBSERVED FACT`):** `SeedDataFactory` tracks `coins = 25`, `dailyThreeStreak`, `xp_events`, `RewardStoreModal`, `readingProgressPercent = 45`, `pagesRead = 120`, and boolean `check` habits (`"Read pages"`, `"Lecture notes"`, `"Vocal practice"`).
- **Why it is a problem:** Tapping *"Done"* on *"Vocal practice"* or dragging a book progress slider to `60%` gives XP and coins **without any proof of skill transfer** (e.g., speaking for 60 seconds, practicing eye contact in a real conversation, recalling a framework closed-book, recording a posture check).
- **Who it affects:** Beginners who mistake streaks and XP for real-world change — leading to eventual disillusionment (*"I had a 30-day streak and still freeze in conversations"*).
- **Recommended solution (`DESIGN RECOMMENDATION`):** Replace XP/coin primacy with **Evidence-of-Capability Progression**:
  1. `Unstarted` → `Explored` (learned concept) → `Practised` (completed guided drill) → `Applied` (real-world attempt + brief reflection) → `Consistent` (repeated across weeks / passed recall).
  2. Demote Coins/Reward Store to **optional** (hidden unless enabled) so motivation comes from visible personal transformation, not virtual points.

---

### P-09 — Time Blocking Is Over-Built Into a Standalone Power-User App *(P1 · High)*
- **Which question it answers:** *Which features distract from the core purpose? Which workflows require excessive effort?*
- **Evidence (`OBSERVED FACT`):** Native Time Blocking spans **6 screen files (~9,800 LOC)** + `TimeBlockLifecycleEngine.kt` (2,367 LOC) + `TimeBlockingEngine.kt` (1,108 LOC) + `TimeBlockingAnalytics.kt` (997 LOC) + `TimeBlockingAlmanacEngine.kt` (577 LOC) + `Square24HourDayGrid.kt` + Wave/Solar Dial + Unified Horizon + Inbox + Week + Month + Review + 5 modals.
- **Why it is a problem:** A beginner wanting to build *15 minutes/day of English speaking + posture + reading* does NOT need a solar dial, 24-hour visual grid, consecutive range splitter, unplanned time logger, and almanac drift analyzer just to reserve 15 minutes at 8 AM.
- **Who it affects:** Everyday users who only need *"Pick a 10-minute practice slot today."*
- **Recommended solution (`DESIGN RECOMMENDATION`):** Keep a **calm, single-day Session Timeline** with optional gentle reminder + check-in as the default. Demote Week/Month/24h Grid/Solar Dial behind an optional `"Calendar View"` / `"Advanced Planning"` toggle.

---

### P-10 — Monolithic God-Files Create High Fragility & Prevent Iteration *(P1 · High)*
- **Which question it answers:** *Which technical/structural decisions silently poison UX and maintainability?*
- **Evidence (`OBSERVED FACT`):**
  - `GrowthScreen.kt`: **5,584 LOC**
  - `SanctuaryViewModel.kt`: **4,680 LOC** (+ 11 extension files = **13,834 LOC** of ViewModel!)
  - `PluginSchemaAndProfile.kt`: **4,267 LOC**
  - `TodayScreen.kt`: **3,881 LOC**
  - `BecomingStudioSection.kt`: **3,413 LOC**
  - `MindMapSection.kt`: **3,289 LOC**
  - `FieldbookSection.kt`: **2,967 LOC**
  - `src/views/GrowthView.tsx`: **2,895 LOC**
  - `src/store/AppStore.tsx`: **2,855 LOC**
- **Why it is a problem:** Impossible for humans or AI agents to hold full context; changes trigger unintended cross-screen recompositions, merge conflicts, state corruption, and slow builds. Worse, `StateVaultEntity.fullStateJson` stores the **entire `AppState` as one giant JSON blob** alongside 12 normalized Room tables — creating dual-source-of-truth sync risk!
- **Recommended solution (`DESIGN RECOMMENDATION`):** Incremental vertical-slice decomposition aligned with the new IA (Path/Skill feature module, Practice module, Journal module, Settings/Safety module). Do **not** rewrite Room schema v5 prematurely; migrate one slice at a time with characterization tests.

---

### P-11 — In-App Self-Test & QA Diagnostics Exposed Inside Consumer Settings *(P2 · Medium)*
- **Evidence (`OBSERVED FACT`):** `SelfTestEngine.kt` (1,853 LOC), `DeviceSelfTestRunner.kt` (1,800 LOC), `FeatureTestRegistryEngine.kt` (595 LOC), and `SelfTestSection.kt` are shipped in production UI inside `SettingsScreen`.
- **Why it is a problem:** Confuses regular users (*"Why is my self-care app running unit probes?"*) and bloats the release APK. (Note: **Alarm Health Check** IS genuinely useful for consumers on aggressive Android OEMs like Xiaomi/Samsung — keep that separate!)
- **Recommended solution:** Keep **Alarm Reliability Check** in consumer Settings; move `SelfTestSection` behind `BuildConfig.DEBUG` or a hidden developer menu (tap version 7×).

---

### P-12 — Duplicated Modals & 4 Overlapping AI Surfaces *(P2 · Medium)*
- **Evidence (`OBSERVED FACT`):**
  - `BreathPacerModal` (`GlobalModals.kt:500`) vs `BreathPacerDialog` (`TodayModals.kt:504`).
  - `UniversalQuickAddDialog` (`GlobalModals.kt:1086`) vs `TodayQuickAddDialog` (`TodayModals.kt:57`).
  - 4 AI UIs: `OfflineCopilotDialog`, `CloudAiHubDialogContent`, `ManualAiHandoffContent`, `AiHubV3Screen`.
- **Why it is a problem:** Bug fixes and accessibility upgrades fix one copy and leave the other broken. Users experience inconsistent behavior depending on *which button* opened Quick Add or Breath Pacer.
- **Recommended solution:** Consolidate to **1 Breath Pacer**, **1 Quick Capture Sheet**, and **1 Optional Coach Sheet** (or remove cloud AI entirely in MVP core).

---

### P-13 — Web "Alarms" Cannot Deliver What They Promise *(P2 · Medium)*
- **Evidence (`OBSERVED FACT`):** `src/views/InsightsReflectSettings.tsx:974` exposes `"Alarms & Reminders"` with hard-alarm toggles and quiet hours, backed only by `AppStore` (`localStorage`).
- **Why it is a problem:** Browsers kill background tabs and cannot ring lockscreen hard alarms. Users setting a `"Morning Medicine"` or `"Evening Shutdown"` hard alarm in Web will experience silent failure.
- **Recommended solution:** Clearly label Web reminders as *"In-tab visual cues only (Android app required for real alarms)"* — or hide hard-alarm controls on Web.

---

### P-14 — Missing First-Class Practical Playbooks & Micro-Scripts on Native *(P2 · Medium)*
- **Evidence (`OBSERVED FACT`):** Web's `src/data/lifeSkillsPlaybook.ts` (514 LOC) contains **16 extraordinarily practical, humane, real-life scripts and checklists** (*"Decline a Request Warmly"*, *"Start a Tricky Conversation"*, *"Recover From the Afternoon Dip"*, *"Reset Kindly After a Bad Day"*, *"Be a Calming Listener"*). Native doesn't foreground this exact lightweight script-card library at the front door!
- **Why it is a problem:** The **best human-centered content in the whole repo** is trapped in a Web modal!
- **Recommended solution:** Promote these 16 playbooks (expanded with **English speaking phrases, posture cues, and presentation scripts**) into **Core First-Class Lesson/Practice Cards** on Native Android.

---

### P-15 — Root-Level Clutter & Ambiguous Product Branding (`BloomQuest` Zips) *(P2 · Low-Medium)*
- **Evidence (`OBSERVED FACT`):** Two 24 MB zip archives (`bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`), `app/applet/docs/quality`, `checkpoints/`, and `AI_SESSION_LOGS/` sit at repo root.
- **Why it is a problem:** Wastes repo clone/indexing time, confuses new contributors/agents about canonical source of truth, and risks stale code being mistaken for live code.
- **Recommended solution:** Archive/remove obsolete root zip snapshots to external storage or Git releases (with owner confirmation).
