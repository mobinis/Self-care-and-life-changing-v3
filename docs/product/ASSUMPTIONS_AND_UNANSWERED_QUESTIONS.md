# Cairn — Assumptions, Hypotheses, Open Decisions & Unverifiable Items

**Document Status:** Read-only teardown deliverable  
**Purpose:** Maintain radical honesty about what is *known from code*, what is *assumed about humans*, what *only the owner can decide*, and what *could not be verified in this environment*.

---

## 1. Decisions Requiring Explicit Owner Sign-Off *(Blocking Phase 6 & Content Strategy)*

| ID | Question | Option A | Option B | Why It Changes Everything |
|---|---|---|---|---|
| **OD-01** | **Who is Cairn primarily for right now?** | **Personal tool for the owner** (keep personal defaults like Faith/Martial Arts & power-user AI harnesses accessible) | **Public product for general learners** (neutral defaults, opt-in packs, extreme simplicity, Play Store rules) | Completely flips onboarding, defaults, `USE_EXACT_ALARM` compliance, and feature pruning! |
| **OD-02** | **What is the fate of Plugins Studio IDE (17,260 LOC)?** | **Quarantine & archive** to separate branch/repo | **Keep hidden behind an experimental Developer/Power-User toggle** | Decides whether to decouple 25 external imports and drop ~17k LOC of maintenance burden. |
| **OD-03** | **What is the fate of AI Harness (MCP Kernel, Multi-Agent Swarm, OpenCode CLI, OpenRouter PKCE)?** | **Quarantine & replace** with tiny opt-in Practice Coach (manual prompt export first!) | **Keep full harness** isolated in a separate "Lab/Power" screen | Determines `cairn://auth/callback` deep-link exposure, network surface, and ~11k LOC complexity. |
| **OD-04** | **How should Cairn deliver video lessons?** | **Curated verified external YouTube links** + original offline text notes & drills | **User-imported link slots only** (zero preloaded URLs; zero maintenance/link-rot) *(Option C: self-hosted licensed videos — high cost!)* | Eliminates `BigBuckBunny.mp4` fake placeholders legally and honestly. |
| **OD-05** | **What is the future of Web (`src/`)?** | **Thin synced design/content prototype** (exact Warm Organic palette + 4-tab IA + honest browser limits) | **Pause / archive Web** and focus 100% on Native Android | Stops wasting time double-implementing 25k+ LOC of diverging engines & fixing bugs twice! |
| **OD-06** | **Which TWO Starter Paths launch first?** | Recommended: **(1) Everyday English Speaking & Conversation** + **(2) Posture, Grooming & Calm Presence** | Owner picks different top 2 (e.g., *Emotional Maturity* or *Social Confidence*) | Concentrates effort on 2 deep, unforgettable paths instead of 14 shallow stubs. |
| **OD-07** | **Distribution channel for Android APK?** | **Direct GitHub APK / sideloading** (`USE_EXACT_ALARM` stays usable) | **Google Play Store** (likely requires removing `USE_EXACT_ALARM` unless classified as alarm/clock app) | Directly affects `AndroidManifest.xml:8` and alarm UX. |
| **OD-08** | **Keep XP / Coins / Reward Store as default-OFF optional setting or delete completely?** | Default-OFF toggle (zero data loss, respectful of existing fans) | Delete completely | Low stakes; default-OFF is safer reversibility. |

---

## 2. Core Product Hypotheses *(Require Real User Validation — Not Proven by Code!)*

| ID | Hypothesis | Risk If Wrong | Cheap Validation Test |
|---|---|---|---|
| **PH-01** | Beginners prefer **1 guided Starter Path** on Day 1 over an empty customizable Skill Tree | Power learners feel constrained or patronized | Test onboarding choice screen: measure how many pick a path vs `"Start custom"` |
| **PH-02** | Pairing videos/books with a **60-second active speaking/posture drill** produces meaningfully better completion and real-world confidence than reading/watching alone | Users skip drills and just want calm reading summaries | Prototype Path #1 Day 1–3; observe drill completion vs skip rate |
| **PH-03** | **Evidence-of-Capability stages** (`Explored → Practised → Applied → Consistent`) motivate adults more durably than XP/coins/streaks | Some users miss instant visual reward pop & streak fire | Offer optional quiet toggle; compare 14-day retention & subjective pride |
| **PH-04** | Capping `Today` recall prompts at **3–5 cards/day** increases review consistency compared to showing full overdue backlog | Hardcore spaced-repetition learners feel slowed down | Overflow link stays 1 tap away in `Learn → Library → Recall` |
| **PH-05** | On-device **silent/optional private voice self-review** in English speaking drills dramatically helps learners notice filler words and pacing | Users feel awkward recording themselves even offline | Make recording 100% optional alongside silent spoken prompt timer |
| **PH-06** | **4 bottom tabs (`Today`, `Learn`, `Journal`, `Progress`)** + `+` lets 90%+ of first-time users find active path, journal, and progress within 2 taps without instruction | Users hunt for `Schedule` or `Alarms` in bottom bar | 5-person hallway click test (`"Where would you write a journal entry?"`, `"Where is your schedule?"`, `"Where is your alarm?"`) |
| **PH-07** | Connecting **Journal friction tags** to gentle tomorrow drill suggestions feels supportive rather than intrusive/robotic | Users dislike "coaching prompts" inside a private journal | Keep suggestions quiet, single-line, and dismissible; allow disabling in Settings |
| **PH-08** | Removing Plugins IDE and Multi-Agent Swarm reduces confusion without losing Cairn's real audience | If Cairn's core differentiator *was* power-user customization, audience narrows | Explicitly verify with owner (`OD-02`, `OD-03`) before touching code! |

---

## 3. Technical Assumptions & Migration Caveats

| ID | Assumption | Evidence / Caveat |
|---|---|---|
| **TA-01** | Room schema v5 tables (`skill_nodes`, `learned_items`, `journal_entries`, `time_blocks`, `alarm_reminders`, etc.) can back the redesigned 4-tab IA without a destructive DB wipe. | **`TECHNICAL INFERENCE`** from `Entities.kt` (13 entities). New concepts like `learning_paths` and `evidence_events` can start as lightweight additive tables (v5→v6) or `companion_stores` JSON while keeping existing rows intact. |
| **TA-02** | Existing user `.scb` backups remain deserializable after retiring `plugins/` / `harness/` fields. | **Must verify** `ignoreUnknownKeys = true` in `BackupEngine` / `EncryptedBackupAndCopilotEngine` JSON configuration before removing any serialized fields! |
| **TA-03** | Decoupling `plugins/` from 25 importing files is feasible cleanly without altering theme aesthetics. | **`TECHNICAL INFERENCE`** — requires inspecting exact imported symbols inside `Theme.kt`, `ThemePresets.kt`, and `McpProtocolKernel.kt` at implementation time. |
| **TA-04** | Replacing `SeedDataFactory` defaults (`faith`, `f1`, `m2`, fake videos) will break existing unit/instrumentation assertions that hardcode seed IDs. | Expected — update those tests cleanly to opt into the Lifestyle Pack or test neutral seed invariants explicitly (never delete tests!). |

---

## 4. What Could NOT Be Verified From This Repository / Container

**Honest Verification Boundary (`UNVERIFIABLE`):**
1. **Native Android Runtime & Build:** Container lacks **JDK 17, Android SDK 36, `gradle`, `adb`, and `/dev/kvm` emulator**. Therefore:
   - Live Gradle compilation (`:app:assembleDebug`), Android Lint (`:app:lintDebug`), unit test execution (`:app:testDebugUnitTest`, 1,034 `@Test`), and instrumentation execution (`androidTest`, 84 `@Test`) **could NOT be executed here**.
   - Actual visual layout, Warm Organic Editorial appearance, dark mode rendering, `200%` font scaling, keyboard (`imePadding`) overlap, TalkBack announcements, and 60fps scroll smoothness **remain `UNVERIFIABLE` until run on hardware/emulator**.
   - Direct-Boot alarm ringing, lockscreen `HardAlarmActivity`, OEM battery killing (Samsung/Xiaomi/OnePlus), and widget refresh **remain `UNVERIFIABLE` without physical devices**.
2. **Real User Data & Behavior:** Zero telemetry, analytics, crash logs from real users, Play Store reviews, or interview transcripts exist in the repo. All persona, retention, and motivational claims are explicitly marked **`PRODUCT HYPOTHESIS`**.
3. **Full Manual Assertion Audit of Tests:** Static regex heuristic flagged `23/84` `androidTest` and `27/1,034` `test` methods without an obvious inline `assert*`/`verify` call in the method body. Some may legitimately delegate assertions to helper functions or expect exceptions; **each method must be read manually before classifying as defective**.
4. **Git History & Branch State:** `.git/` is absent in this container, so commit history, PR discussions, and original design rationale for past refactors (e.g., why `plugins/` grew to 17k LOC or why `Reflect` was mapped to `INSIGHTS`) **cannot be verified**.
5. **External URLs / Link Health:** Web access was not used to verify whether Wikipedia/author URLs in `SeedDataFactory.initialBooks()` still resolve cleanly (only the Google sample video URLs like `BigBuckBunny.mp4` are unmistakably placeholder media from their filenames/domains).
