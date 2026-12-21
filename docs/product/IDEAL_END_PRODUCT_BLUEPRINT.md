# Cairn — Ideal End-Product Blueprint (Parts G & H)

**Document Status:** Read-only teardown deliverable  
**Purpose:** Complete blueprint enabling an engineering and design team to rebuild/evolve Cairn into a coherent, trustworthy, maintainable product **without guessing**. Incorporates **Part G (Technical & Architectural Deconstruction)** findings backed by exact files and symbols.

---

## 1. Product Vision & Positioning
Cairn is an **offline-first personal practice studio** that helps people improve real life — **English speaking, communication, social confidence, posture, grooming/presentation, habits, emotional maturity, and lifelong learning** — by turning books, videos, and scripts into small guided daily sessions, real-world attempts, private reflection, and honest evidence of capability.

## 2. Target Audience & Core Jobs-to-be-Done
1. **Primary (`PRODUCT HYPOTHESIS`):** Self-starting young adults (18–32), mobile-first, who want structured, shame-free growth across speaking, presence, and emotional steadiness.
2. **Core Jobs:**
   - *"Give me a clear 10-minute path so I stop wasting hours jumping between random YouTube tips."*
   - *"Help me turn what I read or watch into something I can actually say or do in real life."*
   - *"Give me a private, encrypted space to process tough days and notice uplifting moments."*
   - *"Help me restart gently after low-energy days instead of breaking a streak and quitting."*

## 3. Product Principles (Enforced in Code Reviews)
1. **Capability Over Collection** · 2. **Guided First, Customizable Second** · 3. **Content Honesty Over Fake Seeds** · 4. **One Mental Model, Zero Hub Soup** · 5. **Low-Energy Compassion Is Structural** · 6. **Private & Offline-First by Default** · 7. **Earned Complexity** · 8. **Respect Personal & Cultural Diversity (opt-in packs)**.

## 4. Complete Feature List (By Tier)
- **`CORE`:** 4 Flagship Starter Paths (*English Speaking*, *Social Confidence & Communication*, *Posture, Grooming & Presentation*, *Emotional Maturity & Calm*), Today Calm Flow, Unified Guided Practice Player, 16+ Real-Life Playbook Scripts, Encrypted Private Life Journal (Mood Meter + CBT Reframe + Uplifting Wins), Evidence-of-Capability Progression, Life Systems (Min/Std/Stretch + Fallbacks), Low-Energy Mode, Unified Library (Books, Honest External Video Links, Notes).
- **`SUPPORTING`:** Unified Recall Queue (SM-2 + simple Feynman prompt, capped 3–5/day on Today), Customizable Skill Tree (Outline default + optional Map), Simple Daily Schedule + Android Direct-Boot Alarms & Alarm Health Check, Calm Reset (single Breath Pacer + Urge Wave), Global Offline Search, Encrypted `.scb` Backup, Goals & Milestones, Home Screen Widget.
- **`OPTIONAL`:** Franklin Virtues weekly focus, Strength & Mobility (Calisthenics) path, Opt-in Lifestyle Packs (*Faith/Spiritual*, *Martial Arts*, *Creative*), Advanced Time Blocking (Week/Month/24h Grid/Solar Dial), Life Toolkit (Brain Dump / 2×2 / Decisions), Someday Ideas wishlist, XP/Coins toggle (default OFF).
- **`EXPERIMENTAL`:** Single opt-in Practice Coach (manual prompt copy first; direct key strictly optional).
- **`REMOVE / QUARANTINE`:** Fake `BigBuckBunny.mp4` seeds, hardcoded universal religious/hobby defaults, duplicate modals/AI UIs, consumer-facing `SelfTestSection`, duplicate `Fieldbook`/`LifeAtlas` wrappers, Plugin Builder IDE (17,260 LOC, post-decoupling & owner sign-off), AI Developer Harness / Swarm / MCP / OpenCode CLI (post-decoupling & owner sign-off), obsolete root zip files.

## 5. Navigation Architecture & Route Map
- **4 Bottom Tabs + Center `+`:** `Today` (`/today`) · `Learn` (`/learn`: `Paths` | `Library` | `Skill Tree`) · `+` (6-action Quick Capture) · `Journal` (`/journal`: `Write` | `Archive`) · `Progress` (`/progress`: `Skills` | `Schedule` | `Insights`).
- **Header Utilities:** `Low-Energy Toggle` · `Search` · `Bell (Reminders/Alarms)` · `⋯` (`Calm Reset`, `Life Toolkit`, `Optional Coach`, `Settings`, `Backup`, `Lock Now`).
- **Web vs Native Rule:** Exact same labels, tokens, and destinations. Web clearly labels Android-only alarms as unavailable in browsers.

## 6. Core User Journeys
1. **Day 1 Onboarding (< 60s):** Neutral welcome → pick 1–2 Focus Paths (or optional Lifestyle Packs / Custom Blank) → set gentle daily reminder time (optional) → land directly on Day 1 `Start practice (8m)` on `Today`.
2. **Daily Session (8–10 min):** Open `Today` → tap `Start practice` → read 120-word lesson + optional external video → 1 closed-book prompt → run timed drill inside Unified Practice Player → get 1 real-world micro-challenge.
3. **Low-Energy Survival (2 min):** Toggle `Low-Energy` → Today shrinks session + habits to 2-min Minimums → complete 1 tiny stone → zero red debt.
4. **Reflection-to-Action Loop:** Open `Journal` → log mood + honest note → tag `#SocialConfidence` → link automatically records `Applied` evidence (or offers tomorrow's 3-min script drill).
5. **Custom Lifelong Learning:** Open `Learn → Skill Tree` (Outline) → add Pillar/Skill/Technique → paste own book or YouTube URL → attach 1 recall card + 1 IF-THEN cue.
6. **Weekly Calibration (3 min):** Open `Progress → Insights` → view week's real evidence + friction flags → adjust cue time or shrink minimum.

## 7. Learning System Architecture
- **State Machine:** `Unstarted → Explored → Practised → Applied → Consistent` (strictly derived from real `EvidenceEvent` + `RecallCard` records, never vanity XP or dragged sliders).
- **Algorithms:** Single pure **SM-2** engine (bounded against `NaN`/`Infinity`, ease clamped `>= 1.3`, max interval capped) + tiny **Feynman plain-language teach-back** + **Implementation Intentions (IF-THEN)**.
- **Zero Deception:** No fake bundled sample videos. Original Cairn text lessons & scripts work 100% offline.

## 8. Habit, Routine & Self-Care System
- Built directly on Cairn's existing **best-in-class `LifeSystem` schema** (`minimum`, `standard`, `stretch`, `trigger`, `recoveryAction`, `lowEnergyPlan`, `badMoodPlan`, `timePressurePlan`, `travelFallback`, `interruptionPlan`, `emergencyPlan`, `illnessOrPainPause`).
- **Hard Boundary:** Learning, streaks, and AI **never** mutate or delete user alarms (`wake-up`, `medicine`).

## 9. Journal & Reflection System
- Dedicated `Journal` tab backed by `AndroidKeystoreJournalCipher` (Native) + PIN/biometric gate (`FLAG_SECURE` screen privacy optional).
- Supports affect labeling (Mood Meter + granular feeling chips), **Wins & Uplifting Moments**, CBT Thought Reframe, and **optional skill tag cross-links**.
- Decrypt/corruption errors **fail closed** and preserve raw bytes — never silently overwrite user journals!

## 10. Progress, Review & Feedback System
- Replaces vanity XP/coins primacy with **Capability Evidence**: counts of `Explored`, `Practised`, `Applied`, and `Recall Passed` across weeks.
- Friction alerts after `3+` missed cues offer **design fixes** (shrink minimum / move window / pause gently), never guilt.

## 11. Content Architecture (Honest Starter Curriculum)
- **Bundled Original Content (Offline JSON/Kotlin resources):**
  - 4 Flagship Paths × 4 weeks (start with **Path 1: Everyday English Speaking** complete end-to-end before authoring Paths 2–4!).
  - 16+ Real-Life Playbooks (ported from `src/data/lifeSkillsPlaybook.ts` + English speaking phrases, posture cues, and grooming/fit essentials).
  - Neutral Book Study Cards (original takeaways + attribution, zero pirated chapters).
  - External Video Slots (verified public URLs clearly marked `"Opens externally"`, OR clean user-importable link slots).

## 12. Visual Design System
- **Canonical Palette:** **Warm Organic Editorial** (`#F7F4EC` paper light, `#1D1B18` warm charcoal dark, `#A5583E` / `#D9947A` terracotta accent, muted sage `#84947A`). Sync `src/index.css` 1:1 with `native/.../Color.kt`.
- **Typography:** Serif display (`Noto Serif Display` / `Fraunces`), clean sans body (`Inter`), mono timers (`JetBrains Mono` `tabular-nums`). Flat editorial paper + hairline dividers; max 1 Primary CTA per section; `>= 48dp` hit targets; zero `FontWeight.Black`.

## 13. Technical & Architectural Deconstruction (Part G — Verified Codebase Findings)

**`OBSERVED FACT` & `TECHNICAL INFERENCE`:**

| Architectural Issue | Exact Files / Symbols | Impact & Risk | Recommended Fix |
|---|---|---|---|
| **Dual Source of Truth in Persistence** | `Entities.kt:145-151` (`StateVaultEntity.fullStateJson`) + 12 normalized Room tables (`skill_nodes`, `learned_items`, `journal_entries`, etc.) | Changes must keep JSON blob and SQL tables consistent; partial writes risk drift or silent stale reads. | Establish **strict repository ownership** per slice; long-term make normalized tables authoritative for hot collections while keeping `.scb` export serialization pure. |
| **God ViewModel (13,834 LOC)** | `SanctuaryViewModel.kt` (4,680 LOC) + 11 extension files (`SanctuaryViewModelPlugins` 1,851, `Growth` 1,429, `TimeBlocking` 1,042, etc.) | Everything triggers off one giant `StateFlow<AppState>`; high recomposition cost; hard to test individual slices. | Decompose incrementally into scoped feature ViewModels (`TodayViewModel`, `LearnViewModel`, `JournalViewModel`, `ProgressViewModel`, `RemindersViewModel`) reading focused repository slices. |
| **Monolithic UI Screens** | `GrowthScreen.kt` (5,584), `TodayScreen.kt` (3,881), `BecomingStudioSection.kt` (3,413), `MindMapSection.kt` (3,289), `PluginVisualEditorScreen.kt` (3,237), `FieldbookSection.kt` (2,967), `GrowthView.tsx` (2,895) | Unmaintainable, slow previews/compiles, accidental regressions, hidden dead code. | Split by screen/section (`<= 400–600 LOC` target per file) as each screen is redesigned. |
| **Plugin Coupling Across Core App** | `plugins/` (17,260 LOC, 13 files) imported by **25 files outside `plugins/`** (incl. `Theme.kt`, `ThemePresets.kt`, `TodayScreen.kt`, `GrowthScreen.kt`, `SettingsScreen.kt`, `GlobalModals.kt`, `McpProtocolKernel.kt`) | Theme and core screens depend on a bloated plugin builder! | Extract theme/appearance types out of `plugins/` first, remove UI host slots, then quarantine `plugins/`. |
| **AI Harness Coupling & Deep-Link Surface** | `domain/harness/*` (3,024 LOC) + `WholeAppControlRegistry.kt` (1,479 LOC, 34 tools) imported by **20 external files**; `MainActivity.kt:44-52` exposes browsable `cairn://auth/callback` | Broad intent surface & unnecessary complexity for an offline self-care app. | Isolate behind a clean interface or quarantine if owner confirms removal; keep `cairn://auth/callback` only if OpenRouter OAuth is actively kept. |
| **Play Store Policy Risk** | `AndroidManifest.xml:8`: `USE_EXACT_ALARM` *(comment explicitly warns to remove if non-alarm Play Store distribution)* | Automatic Play Store rejection if app isn't classified as an alarm/clock/calendar app. | Decide distribution model early; fallback gracefully to `SCHEDULE_EXACT_ALARM` with clear user prompt if targeting general Play Store! |
| **Unencrypted Web Storage** | `src/store/AppStore.tsx:301-488` (`localStorage` plaintext JSON) | Journals stored in plaintext in browser storage; vulnerable to XSS/shared device inspection. | Show clear honest notice on Web (*"Browser preview uses unencrypted local storage — use Android app for encrypted private journaling"*). |
| **Duplicated Logic & Modals** | `BreathPacerModal` vs `BreathPacerDialog`; `UniversalQuickAddDialog` vs `TodayQuickAddDialog`; 4 AI UIs; `SM2Algorithm` vs `SpacedRepetitionEngine`; dual Kotlin/TS engines | Fixes diverge silently (proven by `W-BUG-14`/`N-BUG-13` and `W-BUG-15`/`N-BUG-14`). | Consolidate to single canonical implementation per platform; make Native canonical source of truth. |
| **Dead/Orphaned Wrapper Files & Root Bloat** | `AiCommandCenterScreen.kt`, `PluginsScreens.kt`, `PluginVisualEditorScreen.kt` (pass-through wrappers); two 24 MB `bloomquest-*.zip` files at root | Indirection hides true code ownership; 48 MB binary bloat. | Delete pass-through wrappers during cleanup; archive root zips externally. |
| **Missing CI Runtime Execution Locally** | No JDK 17 / Android SDK / emulator in container; `androidTest` has 23/84 tests lacking obvious assertions (static heuristic) | Native changes can appear statically clean while failing compile or crashing on devices. | Keep GitHub Actions CI (`cairn-qa-emulator.yml`) strictly blocking on real compile, unit tests, lint, and meaningful behavior assertions on real journeys! |

## 14. Data Model Summary
Keep **Room schema v5** intact through Phases 0–4; evolve via additive migrations (`v5→v6` only when new tables genuinely needed):
- **Reuse:** `skill_nodes`, `learned_items`, `journal_entries`, `time_blocks`, `alarm_reminders`, `alarm_instances`, `alarm_events`, `friction_logs`, `companion_stores`, `state_vault`.
- **Add cleanly later (optional v6):** `learning_paths`, `evidence_events` (replacing `xp_events` as capability source of truth; retain `xp_events` read-only for backward compat).

## 15. Offline-First & Privacy Architecture
- Zero mandatory account, zero cloud database, zero telemetry tracking, zero WebView.
- `allowBackup="false"`, `usesCleartextTraffic="false"`, `FLAG_SECURE` option, Android Keystore AES cipher on journals, encrypted `.scb` backups, Direct-Boot isolated alarm storage.
- **No silent data loss:** Fail closed on decryption/corruption errors; quarantine corrupted raw bytes before any recovery prompt.

## 16. Accessibility & Inclusivity Requirements
- Minimum `48dp` interactive targets across all controls.
- TalkBack headings, semantic roles, `stateDescription`, and non-color-only state cues (dot + word + icon).
- Dynamic font scaling tested at `0.85×`, `1.0×`, `1.5×`, `2.0×` with zero clipped text or overlapping buttons.
- Reduced motion respected globally.
- Culturally neutral starter defaults; personal religious/lifestyle routines available as 1-tap opt-in packs.

## 17. Reliability & Security Boundaries
- Keep `BootReceiver`, `AlarmRingingService`, `HardAlarmActivity`, `AlarmWatchdogWorker`, `DeviceProtectedAlarmStore`, and `AlarmHealthCheckSection` intact and tested against real OEM battery restrictions.
- Strictly validate external URLs (`https://` only via safe intent launcher with missing-app fallback — zero WebView!).
- Keep `cairn://auth/callback` removed/disabled unless OAuth PKCE is intentionally enabled.
- Re-throw `CancellationException` in all suspend functions; use monotonic timers (`System.nanoTime()`) for retries/timers.

## 18. Quality, Testing & Verification Architecture
- **Tier 1 (Fast JVM / Node):** Pure domain logic invariants (SM-2 bounds, capability state derivation, onboarding seed neutrality, Life System scaling, backup round-trip + corruption quarantine, navigation route mapping).
- **Tier 2 (Robolectric / Component):** Room v5→v6 migration safety, Keystore failure fallback, ViewModel write-seq race guards, `Journal` lock gate behavior.
- **Tier 3 (Real Android Device/Emulator):** **End-to-end journey tests with real assertions** (*Day 1 onboarding → Start English Speaking lesson → Complete 60s drill → Verify `Practised` state → Open `Journal` tab & confirm it opens Journal NOT Insights → Write & lock entry → Toggle Low-Energy mode → Rotate & 200% font scale*).
- **Rule:** Never ship a test that only asserts "no crash" when verifying a user journey!

## 19. Explicitly Out of Scope (Do Not Build Now!)
- Custom plugin marketplace / visual no-code IDE.
- Multi-agent LLM swarm orchestration / MCP server hosting / OpenCode CLI bridge.
- Social feeds, public profiles, leaderboards, or multiplayer streaks.
- Paid subscription cloud video hosting (rely on offline text + curated external links until validated!).
- Real-time cross-device sync / backend accounts (revisit only if users explicitly demand multi-device after MVP succeeds).
