# Cairn — Feature Prioritisation & Dependency Check

**Document Status:** Read-only teardown deliverable (Part H — Feature Classification)  
**Rule Enforced:** No feature is marked `REMOVE` without first verifying its **source dependencies** in the repository.

### Classification Enum
- **`CORE`** — Essential to Cairn's core promise (*guided learning → practice → real-life application → journal reflection → honest progress*).
- **`SUPPORTING`** — Strengthens the core loop meaningfully, placed 1 level below the front door.
- **`OPTIONAL`** — Valuable for specific learners; off/collapsed by default so beginners aren't burdened.
- **`EXPERIMENTAL`** — Unproven idea; must not clutter main UI or block core releases.
- **`REMOVE`** — Actively harms clarity, trust, or maintainability relative to cost; **quarantine/delete only after decoupling dependencies & owner approval**.

---

## 1. Master Feature Classification Table

| Feature | Current Platform(s) | Classification | Justification (Tied to Owner Goals) | Dependency / Migration Check |
|---|---|---|---|---|
| **Guided Starter Paths** *(English Speaking, Communication, Posture/Presentation, Emotional Maturity)* | `MISSING` on both! | **`CORE`** | Directly delivers owner's stated goals; solves Day-1 blank slate. | New structured content seed layered onto existing `skill_nodes` / `lifeSystems` model. |
| **Today Calm Flow** *(Next Session + Essential Habits + 3 Recall Cards + Compact Slot)* | Both (bloated 4-tab Native) | **`CORE`** | Primary daily entry point reducing overwhelm. | Refactor `TodayScreen.kt` (3,881 LOC) incrementally; keep `SanctuaryRoute.TODAY`. |
| **Unified Guided Practice Player** *(Speaking timer, posture cues, breathing, calisthenics, micro-challenge)* | Split (`WorkoutPlayer`, `RoutinePlayerDialog`, `BreathPacer` ×2) | **`CORE`** | Bridges passive learning to real-world capability across *every* domain. | Consolidate duplicated players into 1 reusable composable/component. |
| **Real-Life Playbook Scripts (16+)** *(Boundaries, tough convos, calm listening, English phrases, presentation)* | Web `lifeSkillsPlaybook.ts` (`MISSING` front-door on Native) | **`CORE`** | Highest human-value content already in the repo! | Port 16 scripts + expand for English speaking, posture, fashion/grooming. |
| **Private Life Journal (Biometric/PIN-locked, Encrypted, Mood Meter, CBT Reframe)** | Both (Native `ReflectScreen`; Web unencrypted & hidden on mobile!) | **`CORE`** | Original flagship pillar + essential for emotional maturity & uplifting growth. | Preserve `AndroidKeystoreJournalCipher`, Room `journal_entries`, PIN lock **untouched**. Fix bottom nav bug! |
| **Honest Capability Progress** *(Explored → Practised → Applied → Consistent)* | `MISSING` (currently XP/coins/sliders) | **`CORE`** | Stops fake progress; proves real skill growth. | Derived view over existing events + journal tags + recall history. |
| **Life Systems (Min / Std / Stretch + Context Fallbacks)** | Both (`PinSecurityAndBackupEngine.kt:768`, `LifeSystemsSection.kt`) | **`CORE`** | World-class compassionate design preventing all-or-nothing quitting. | Keep engine; embed directly into Paths & Habits rather than isolating as a separate hub! |
| **Low-Energy / Minimum Viable Day Mode** | Both | **`CORE`** | Directly protects inconsistent learners on hard days. | Keep toggle; wire so Paths & Recall actually shrink to 2-min minimums! |
| **Unified Library (Books, Real External Video Links, Notes)** | Both (**Native serves fake `BigBuckBunny.mp4`!**) | **`CORE`** | Explicit owner priority (books & videos). | **Replace fake video URLs immediately!** Keep Room `learned_items` / `bookResources` compatible. |
| **Unified Recall Queue (SM-2 + Simple Feynman Prompt)** | Both (split across `Things I Learned` & `Recall`) | **`SUPPORTING`** | Proven retention science; capped at 3–5/day on `Today`. | Keep single fixed SM-2 engine (`N-BUG-13`/`W-BUG-14`); merge duplicate hubs. |
| **Customizable Skill Tree (Outline default + optional Map)** | Both (`MindMapSection.kt` 3,289 LOC) | **`SUPPORTING`** | Explicit owner goal (custom hierarchy). Kept 1 tap inside `Learn`. | Preserve `MindMapEngine.kt` & `skill_nodes` table; keep Outline default. |
| **Simple Daily Schedule + Direct-Boot Android Alarms + Alarm Health Check** | Native strong; Web fake alarms! | **`SUPPORTING`** *(Native)* / **`REMOVE` fake alarms** *(Web)* | Essential real-life reliability for waking/practice/meds on Android. | **Keep `alarms/` package & `DeviceProtectedAlarmStore` completely untouched!** |
| **Calm Reset (Single Breath Pacer + Urge Wave Timer)** | Both (duplicated Breath Pacer in Native!) | **`SUPPORTING`** | Practical emotional regulation & anti-scrolling support. | Merge `BreathPacerModal`, `BreathPacerDialog`, and `UrgeSurfingScreen` launcher into 1 sheet. |
| **Global Offline Search / Command Palette** | Web (`CommandPalette.tsx`); `MISSING` on Native | **`SUPPORTING`** | Essential once user accumulates books, scripts, skills, & notes. | Add lightweight offline search modal to Native header. |
| **Encrypted Backup (`.scb` / JSON) & Privacy Safeguards** | Native strong; Web JSON only | **`SUPPORTING`** | Protects irreplaceable journal & learning history offline. | Preserve `PinSecurityAndBackupEngine` / `EncryptedBackupAndCopilotEngine` (`allowBackup="false"`). |
| **Goals & Milestones (Merged `Roadmap` + `Lab`)** | Both | **`SUPPORTING`** | Useful context under `Progress → Skills`. | Merge `RoadmapHubOverhaul` & `ProgressionLabOverhaul` UI views. |
| **Franklin Virtues (Weekly Character Focus)** | Both | **`OPTIONAL`** | Aligns with uplifting character goal when framed gently. | Embed as optional weekly card inside `Journal` / `Progress`; remove top-level hub. |
| **Calisthenics / Workout Player (`BODY` hub)** | Both | **`OPTIONAL`** (as a Path!) | Good physical-vitality track; fits cleanly as *Strength & Mobility* Path. | Reuse inside Unified Practice Player rather than dedicated hub. |
| **Opt-In Cultural/Lifestyle Packs** *(Faith/Prayer, Martial Arts, etc.)* | Hardcoded universally in Native `SeedDataFactory`! | **`OPTIONAL`** | Respects owner's personal routine *without* forcing it on every user. | Move out of default seed into 1-tap onboarding pack! |
| **Advanced Time Blocking (Week/Month/24h Square Grid/Solar Dial)** | Both (~9,800 LOC on Native!) | **`OPTIONAL`** | Helps power planners, overwhelms beginners. | Keep behind `"Calendar View"` toggle in `Progress → Schedule`. |
| **Life Toolkit (Brain Dump, 2×2 Matrix, Decision Helper)** | Both | **`OPTIONAL`** | Nice quiet utility inside `⋯` menu. | Keep lightweight; don't promote to bottom nav. |
| **Someday Ideas / Explorations Wishlist** | Both (`PCT Hike` seed!) | **`OPTIONAL`** | Harmless idea parking lot. | Demote inside `Learn → Paths`; replace random PCT seed. |
| **Coins / XP / Reward Store** | Both | **`OPTIONAL`** | Can undermine intrinsic capability motivation. | Default hidden/subtle toggle in Settings (`"Show XP & Rewards"`). |
| **Home Screen App Widget** | Native (`SelfCareHeroWidgetProvider.kt`) | **`SUPPORTING`** | Low-friction daily reminder from Android launcher. | Update later to show Active Path next session (no manifest change needed yet). |
| **Optional Single-Purpose Practice Coach (Manual Prompt Copy / Direct Key)** | Fragmented across 4 AI UIs | **`EXPERIMENTAL`** | Could help generate English speaking dialogues or reframe notes — **unproven** if worth API complexity. | Default **OFF**. Works best as safe manual copy/paste prompt export first! |
| **Fake Sample Video URLs (`BigBuckBunny.mp4`, etc.)** | Native `SeedDataFactory.kt:970-978` | **`REMOVE`** | Actively destroys user trust! | Zero code dependencies; replace array entries directly. |
| **Hardcoded Universal `Faith` / `Martial Arts` Defaults** | Native `SeedDataFactory.kt:651,663,672-673` | **`REMOVE`** *(as forced defaults; keep as opt-in pack!)* | Alienates general learners on Day 1. | Check tests referencing `"f1"`, `"faith"`, `"m2"` before changing seed! |
| **Duplicated Modals** *(2× Breath Pacer, 2× Quick Add, 4× AI UIs)* | Native | **`REMOVE`** *(consolidate to 1 canonical each)* | Fixes drift & UX inconsistency. | Update call sites in `TodayScreen` & `MainActivity` to single component. |
| **Duplicate `Fieldbook` + `Life Atlas` Wrappers** | Native (`FieldbookSection` 2,967 LOC, `FieldbookModals` 2,596 LOC, `LifeAtlas*` ~1,600 LOC) | **`REMOVE`** *(after merging notes into `Library → Notes`)* | Massive duplication with `Library`, `Skill Tree`, and `Journal`. | Verify Room `companion_stores` keys before retiring UI so zero user notes are lost! |
| **Consumer-Visible `SelfTestSection` QA Runner** | Native `SettingsScreen` (`SelfTestEngine` 1,853 LOC, `DeviceSelfTestRunner` 1,800 LOC) | **`REMOVE` from release consumer UI** *(gate behind `BuildConfig.DEBUG` / dev tap)* | Confuses users in production Settings. | Note: **DO NOT remove `AlarmHealthCheckSection` or `OemBatteryGuideDialog`** — consumers need those! |
| **Plugin Platform & Visual Plugin IDE** (`plugins/`, 17,260 LOC + 3 huge screens) | Native + stub Web UI | **`REMOVE` / QUARANTINE** *(requires owner sign-off!)* | Biggest scope inversion in entire repo; 0 relevance to English/posture/self-care/learning! | **HIGH DEPENDENCY ALERT:** Imported by **25 files outside `plugins/`** (incl. `Theme.kt`, `ThemePresets.kt`, `TodayScreen.kt`, `GrowthScreen.kt`, `InsightsScreen.kt`, `TimeBlockingScreen.kt`, `SettingsScreen.kt`, `GlobalModals.kt`, `McpProtocolKernel.kt`). **Must decouple hooks cleanly before removing!** |
| **AI Developer Harness (MCP Kernel, Multi-Agent Swarm, OpenCode CLI, OpenRouter OAuth PKCE)** | Native `domain/harness/*` (3,024 LOC) + `AiHubV3Screen` + Web `AiHubView` | **`REMOVE` / QUARANTINE** *(requires owner sign-off!)* | Developer workbench inside a self-care app; adds `cairn://auth/callback` deep link & security surface. | **DEPENDENCY ALERT:** Imported by **20 files outside `harness/`** (incl. `MainActivity.kt`, `SanctuaryViewModel*.kt`, `ReflectScreen.kt`, `GlobalModals.kt`, `LocalCrashReporter.kt`). Remove incrementally + audit `AndroidManifest.xml` intent filter! |
| **Obsolete Root Zips & Duplicate Folder Snapshots** (`bloomquest-*.zip`, 48 MB) | Repo root | **`REMOVE`** | Pure repository clutter from legacy branding. | Zero runtime/build dependencies (verify CI scripts don't reference them). |

---

## 2. Explicit Reminder Before Any Destructive Removal

**`DESIGN RECOMMENDATION`:**  
Never delete `plugins/`, `domain/harness/`, `Fieldbook`, or `LifeAtlas` until:
1. The **project owner explicitly signs off** on whether they personally rely on Plugins or Swarm AI/MCP.
2. Every external import and `companion_stores` persistence key is verified and decoupled cleanly.
3. Existing user backups (`.scb`) remain readable without crashing (unknown JSON keys ignored safely via `ignoreUnknownKeys = true`).
