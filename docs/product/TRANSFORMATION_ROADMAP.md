# Cairn — Transformation Roadmap (Phases 0 to 8)

**Document Status:** Read-only teardown deliverable (Part J)  
**Guiding Rule:** Every phase delivers standalone user value, protects existing user data & Room v5 invariants, avoids big-bang rewrites, and ships honest verification gates.  
*(Note: No timeline promises invented — phases are ordered strictly by dependency, risk, and impact.)*

---

## Phase 0 — Honest Stabilization & Owner Sign-Off *(Immediate)*
**Goal:** Stop active trust damage and resolve blocking product questions before restructuring any code.

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **0.1** Owner sign-off on `ASSUMPTIONS_AND_UNANSWERED_QUESTIONS.md` (personal vs public app, Plugins/Swarm keep vs quarantine, video strategy, Web's future, flagship 2 paths) | Prevents building wrong product | P0 | None | Low | None | Signed decisions recorded in `docs/redesign/DECISION_LOG.md` | Document review |
| **0.2** Fix Native bottom nav `"Reflect"` deception (`AppShellChrome.kt:931` → route to `REFLECT` or rename accurately while full IA waits) | Fixes broken core tab immediately | P0 | None | Low | Low | Tapping `"Reflect"` opens Journal (`REFLECT`), NOT `INSIGHTS`; `BottomNavGroupId` updated cleanly | Unit nav test + device tap check |
| **0.3** Remove fake Google sample video URLs (`BigBuckBunny.mp4`, etc.) in `SeedDataFactory.kt:970-978`; replace with honest external-link / user-import empty cards | Restores basic honesty & trust | P0 | None | Low | Low | Zero `gtv-videos-bucket/sample/` URLs remain anywhere in repo | `grep` check + Library screen check |
| **0.4** Add Web `Journal/Reflect` to mobile bottom nav & honest notice on Web `"Alarms"` (`localStorage` cannot ring hard alarms) | Fixes mobile Web Journal access & false alarm promise | P1 | None | Low | Low | Mobile Web `< 768px` reaches Journal in 1 tap; Web alarms display clear browser caveat | Playwright viewport check + `npm test` |
| **0.5** Gate `SelfTestSection` behind `BuildConfig.DEBUG` / hidden 7× version tap (keep `AlarmHealthCheckSection` visible!) | Removes dev clutter from consumer Settings | P2 | None | Low | Low | Release Settings shows Alarm Reliability Check, zero raw QA probe runner | Unit/UI test + APK check |

---

## Phase 1 — Design Token Unification & Duplicate Modal Cleanup
**Goal:** Eliminate jarring Native vs Web drift and duplicate UI bugs.

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **1.1** Sync Web `src/index.css` to Native Warm Organic Editorial tokens (`#F7F4EC`, `#1D1B18`, `#A5583E`, `#84947A`) | Cohesive calm aesthetic across both apps | P1 | 0.1 (if Web retained) | Low | Low | Web default light/dark match `Color.kt`; WCAG AA contrast verified | Automated contrast check + visual screenshot |
| **1.2** Consolidate duplicate Native modals: 1 `BreathPacer`, 1 `QuickCaptureSheet` (6 actions), retire redundant wrappers | Consistent UX; single bug-fix target | P2 | None | Medium | Medium | `TodayModals` & `GlobalModals` share 1 canonical composable each; no broken call sites | Compile + UI modal tests |
| **1.3** Add Global Offline Search modal to Native header (mirroring Web's `CommandPalette` utility) | Instant lookup across scripts, skills, books, journal (if unlocked) | P1 | None | Medium | Low | 1-tap header search finds nodes, books, scripts, and unlocked entries offline | Unit search tests + device check |
| **1.4** Archive obsolete root clutter (`bloomquest-*.zip` 48 MB, stale `app/applet/`) | Faster clones & zero confusion | P2 | 0.1 | Low | None | Clean root; CI passes without referencing zips | Repo check + CI run |

---

## Phase 2 — Neutral Onboarding & Flagship Starter Pack Architecture
**Goal:** Make Day 1 welcoming for *any* beginner in under 60 seconds.

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **2.1** Move hardcoded `Faith` / `Quran` / `Namaz` & `Martial arts` from default `SeedDataFactory` into opt-in 1-tap Starter Packs (preserving full access for owner!) | Welcomes universal audience; removes alienation | P1 | 0.1 | Medium | Medium *(update tests asserting `"f1"`/`"faith"`)* | Fresh install shows neutral self-care/growth choices; opting into Faith/Martial Arts adds them cleanly | Migration + seed unit tests |
| **2.2** Build 60-second First-Launch Onboarding flow (pick 1–2 Focus Paths, optional Lifestyle Packs, optional gentle reminder time, zero account/API key!) | Eliminates blank-slate paralysis | P0 | 2.1 | Medium | Low | New user completes onboarding & lands on ready Day-1 session in `< 60s` | Emulator E2E journey test |
| **2.3** Replace random `PCT Hike` exploration seed with relevant starter goal templates | Coherent first impression | P2 | 2.1 | Low | Low | No unrelated demo hobby stubs on fresh install | Seed inspection test |

---

## Phase 3 — Core Product Shell Refactor (`Today · Learn · + · Journal · Progress`)
**Goal:** Replace the 14-hub cockpit with the 4-tab **Guided Transformation Studio**.

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **3.1** Refactor `TodayScreen.kt` (3,881 LOC) into modular single-flow sections (`Next Session Hero`, `Essentials`, `Quick Recall <= 3`, `Today Strip`); remove `HUBS`/`PULSE` tabs | Massive drop in daily cognitive overload | P0 | 0.2, 2.2 | High | Medium | Single scroll flow, 1 Primary CTA, every file `< 500 LOC`, `Low-Energy` visibly shrinks session | Compose tests + emulator scroll/font-scale test |
| **3.2** Promote `Journal` to full 1st-class tab (Mood Meter, uplifting wins, CBT reframe, skill tags, encrypted lock preserved untouched!) | Restores flagship journaling experience | P0 | 0.2 | Medium | Low | PIN/biometric gate intact; journal writes & decrypts safely; `imePadding` verified on device | Keystore + lock + IME emulator tests |
| **3.3** Create unified `Learn` tab (`Paths` | `Library` | `Skill Tree`), collapsing scattered hubs (`DOMAINS`, `LIBRARY`, `THINGS_LEARNED`, `RECALL`, `MINDMAP`, `LIFE_ATLAS` UI) | Turns 6 confused hubs into 1 crystal-clear studio | P0 | 2.1 | High | Medium-High | Every existing user record remains reachable; Outline default on Skill Tree; zero data loss | Mapping unit tests + migration test |
| **3.4** Create unified `Progress` tab (`Skills` | `Schedule` | `Insights`), demoting `Time Blocking` advanced views (`Week`/`Month`/`24h Grid`/`Solar Dial`) behind toggle | Keeps power scheduling available without drowning beginners | P1 | 3.3 | Medium | Timeline works seamlessly; 24h Grid still accessible via toggle | Timeline & check-in tests |
| **3.5** Fold `Urge Surfing` + `Breath Pacer` into 1 `Calm Reset` sheet | Faster emotional reset in tough moments | P2 | 1.2 | Low | Low | Reachable from `Journal` header & `⋯` sheet in 1 tap | UI test |

---

## Phase 4 — Practical Content & Unified Guided Practice Player *(Flagship Value!)*
**Goal:** Deliver real capability building — not fake videos or passive checkboxes.

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **4.1** Port all 16 **Real-Life Playbook Scripts** from Web `lifeSkillsPlaybook.ts` into Native `Learn → Library → Scripts` | Moves repo's best human-centered content to Native front door | P0 | 3.3 | Low-Medium | Low | All 16 scripts readable offline with recall prompt & bookmark | Content integrity test |
| **4.2** Build **Unified Guided Practice Player** (reusable timed drill for speaking prompts, posture cues, breathing, calisthenics, roleplay) | Bridges understanding → real practice across every domain | P0 | 3.1, 3.3 | Medium-High | Low | Smooth timer (`tabular-nums`), pause/finish, self-feedback tap, zero audio upload | Player state unit tests + device test |
| **4.3** Author **Flagship Path #1: *Everyday English Speaking & Confident Conversation*** (complete 4-week path: original lessons, speaking drills, follow-up scripts, micro-challenges, recall cards) | Validates entire product promise end-to-end! | P0 | 4.2 | Medium | Low | Complete Day 1 → Day 28 journey playable offline with zero placeholders | End-to-end journey test |
| **4.4** Author **Flagship Path #2 (*Calm Social Confidence*), #3 (*Posture, Grooming & Presentation*), #4 (*Emotional Maturity & Uplifting Habits*)** | Delivers full core domain coverage matching owner brief | P1 | 4.3 *(learn from Path #1 first!)* | Medium | Low | Each path includes Min/Std/Stretch + honest external video slots + real drills | Content validation test |

---

## Phase 5 — Honest Capability Progress & Journal→Practice Loop
**Goal:** Replace vanity XP/coins primacy with real evidence of growth.

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **5.1** Implement pure `EvidenceStage` evaluator (`Unstarted → Explored → Practised → Applied → Consistent`) derived from real drills, recall passes, and journal tags | Honest sense of true progress | P1 | 3.2, 4.2 | Medium | Low | Checking a habit alone never marks `Applied`; `Consistent` requires multi-week evidence | Pure domain unit tests |
| **5.2** Connect `Journal` tags to gentle tomorrow suggestions (e.g., *"Awkward chat"* → suggests 3-min script drill) + friction diagnosis after 3 missed cues | Closes the `Reflect → Improve` loop compassionately | P1 | 3.2, 4.1 | Medium | Low | Non-intrusive, dismissible, never alters critical alarms | Domain + UI tests |
| **5.3** Move `XP / Coins / Reward Store` behind optional Settings toggle (default OFF) | Cleaner intrinsic motivation | P2 | 5.1 | Low | Low | Toggling on restores existing coins/store cleanly; zero data deleted | Preference toggle test |
| **5.4** Unify **Recall Queue** (`SM-2` + simple 2-sentence Feynman prompt, capped `3–5` on `Today`; plain labels `Blanked / Fuzzy / Got It / Effortless`) | Makes retention effortless instead of intimidating | P1 | 3.1, 3.3 | Medium | Low | No overdue wall on `Today`; single fixed SM-2 engine | SM-2 invariant tests |

---

## Phase 6 — Quarantine Platform Bloat *(ONLY After Owner Sign-Off!)*
**Goal:** Reclaim maintainability, shrink APK/build time, and cut unnecessary security surface.

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **6.1** Decouple `Theme.kt`, `ThemePresets.kt`, and core screens from `plugins/` (25 external imports!) | Breaks toxic architectural coupling | P1 | 0.1 *(sign-off required!)* | High | **High** | Core app compiles with zero imports from `plugins/` | Full Gradle compile + theme/a11y tests |
| **6.2** Archive `plugins/` (17,260 LOC), `PluginVisualEditorScreen.kt` (3,237 LOC), and `PluginWorkspaceV2Screens.kt` (1,632 LOC) to archive branch/tag | Eliminates largest scope inversion in repo | P1 | 6.1 | Medium | Medium | Clean release build; legacy backup JSON ignores unknown plugin keys safely | Backup compat test + APK size diff |
| **6.3** Replace/quarantine MCP kernel, Multi-Agent Swarm, OpenCode CLI bridge, OpenRouter OAuth PKCE (`domain/harness/*`, 20 external imports!) + remove `cairn://auth/callback` if unused; keep optional **single-purpose Practice Coach** (manual prompt copy!) | Radical simplification + reduced network/deep-link surface | P1 | 0.1 *(sign-off required!)* | High | **High** | Zero swarm/MCP jargon in consumer app; optional prompt copy works offline | Manifest audit + compile + tests |
| **6.4** Retire duplicate `Fieldbook` & `LifeAtlas` UI wrappers after verifying migration of any saved notes into `Library → Notes` | Removes ~7,000 LOC of overlapping UI | P2 | 3.3 | Medium | Medium | Zero lost user notes from `companion_stores`; clean single Notes view | Migration test with seeded legacy records |

---

## Phase 7 — Modular Engineering & Reliability Hardening
**Goal:** Eliminate god-files, dual-source-of-truth risks, and weak smoke tests.

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **7.1** Decompose `SanctuaryViewModel.kt` (13,834 LOC combined) into scoped feature ViewModels (`Today`, `Learn`, `Journal`, `Progress`, `Reminders`) | Fewer UI janks, safer changes, faster debugging | P1 | Phases 3–6 | High | Medium | Each VM owns focused `StateFlow` slice; race-safe write-seq preserved | Coroutine/StateFlow unit tests |
| **7.2** Audit Play Store `USE_EXACT_ALARM` permission policy (`AndroidManifest.xml:8`) | Avoids sudden Play Store rejection | P1 | 0.1 (distribution model) | Low-Medium | Medium | Either alarm-app justification documented OR graceful fallback to `SCHEDULE_EXACT_ALARM` | Manifest + alarm delivery tests |
| **7.3** Upgrade `androidTest` assertions on all core journeys (replace "did not crash" checks with real behavioral assertions!) | Real confidence in every release | P1 | Phases 3–5 | Medium | Low | All 6 core journeys assert actual visible state, persistence after process death, and lock security | Emulator CI green with JUnit XML |

---

## Phase 8 — Real User Validation & Measured Iteration
**Goal:** Stop guessing — test with actual learners before expanding further!

| Task | User Value | Severity | Dependencies | Complexity | Regression Risk | Acceptance Criteria | Verification Method |
|---|---|---|---|---|---|---|---|
| **8.1** Recruit 5–10 consenting learners matching primary hypothesis (e.g., non-native English speakers / self-improvement beginners) for a 14-day test of **Path #1 + Journal + Low-Energy** | Replaces assumptions with real evidence | P0 | Phases 0–4 | Low (process) | None | Observe Day 1 completion, Day 3 drop-off, Low-Energy usage, navigation confusion | Structured qualitative diary notes |
| **8.2** Cut/refine based strictly on observed friction — *do NOT add new hubs until Paths #1–#2 prove genuine weekly return & real-world skill transfer!* | Keeps product sharp & human | P0 | 8.1 | Varies | Low | Written post-test iteration log | Review against `PRODUCT_PURPOSE_AND_GOALS.md` |
