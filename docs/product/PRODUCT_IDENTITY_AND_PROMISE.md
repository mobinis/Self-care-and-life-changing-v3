# Cairn — Product Identity and Promise

**Document Status:** Phase 1 proposal (**awaiting user review & approval** — not confirmed user intent).  
**Evidence Base:** `docs/quality/PHASE_0_BASELINE.md`, `README.md`, `native/`, `src/`, `docs/product/PHASE_1_PRODUCT_STRATEGY.md`.

---

## 1. Identity Tension in the Current Repository (`VERIFIED FACT`)

The repository currently presents **three conflicting identities**:
1. **`README.md` identity:** *"An offline-first mindful habit, deep focus, time-blocking, reflection, and personal growth app."*
2. **Owner brief identity (`USER REQUIREMENT`):** Structured personal development covering self-care, self-respect, mindset, communication/social confidence, English speaking, posture/fashion/presentation, goal fulfilment, habits/discipline, emotional maturity/becoming a more uplifting person, and practical video/book-based lifelong learning.
3. **Actual UI/code identity (`VERIFIED FACT`):** A `176,629` LOC productivity/gamification/plugin-IDE/AI-agent-harness suite with `14` GrowthHubs, `10,097` LOC of time blocking, `17,260` LOC of plugin builder, `5,394` LOC of consumer-exposed self-tests, XP/coins/streaks on core screens, fake sample videos (`BigBuckBunny.mp4`), and zero English-speaking or fashion/posture paths.

Until one identity is chosen and approved by the owner (`OPEN DECISION OD-01`), every new feature deepens the split.

---

## 2. Recommended Product Identity (`RECOMMENDATION` — Subject to Owner Sign-Off)

### One-Sentence Identity
> **Cairn is an offline-first personal practice studio that helps you turn what you want to learn into small daily actions, real-life practice, private reflection, and honest progress — without guilt or clutter.**

### Core Promise
> *"Open Cairn and know one honest, doable step for today — even on a tired day — and keep a private record of how you are actually growing."*

### What Cairn IS (and Is NOT)

| Cairn **IS** | Cairn **IS NOT** (Recommended Anti-Goals) |
|---|---|
| A calm daily companion for practical self-improvement | An all-in-one Notion/Obsidian/Anki/Todoist replacement |
| A bridge from *learning → practice → real-world attempt → reflection* | A passive video/book bookmarking warehouse |
| Honest about progress (`Explored → Practised → Applied → Consistent`) | A coin-farming streak game that confuses taps with skill |
| Compassionate on low-energy days and after weeks away | A punitive tracker that flashes broken-streak debt |
| Offline-first and private (journals encrypted on Android) | A mandatory cloud account or telemetry platform |
| Beginner-friendly first, customizable second | A blank-slate taxonomy/plugin builder IDE |
| Built around **universal** self-care with opt-in personal packs | A hardcoded template of one person's religious/hobby routine |

---

## 3. Why Someone Would Choose Cairn Over Alternatives (`ASSUMPTION`)

| Alternative Category | What They Do Well | Where Cairn Must Beat Them |
|---|---|---|
| **Ordinary Habit Trackers** (streaks/checkboxes) | Fast check-off, simple reminders | Connects habits to *actual skill learning, guided drills, real-life scripts, and private reflection* — with **structural** Min/Std/Stretch comeback scaling instead of brittle streaks |
| **Journal Apps** | Calm private writing | Connects honest reflection directly to *tiny practical next steps* (e.g., turning a social awkwardness note into tomorrow's 3-minute script drill) while keeping Keystore encryption & offline ownership |
| **Course / Video Learning Apps** | Polished lessons & curricula | Doesn't stop at watching — pushes *active speaking/posture/communication practice, real-world attempts, spaced recall, and low-energy continuity* across a person's own books & videos |
| **Productivity / Second-Brain Suites** | Infinite flexibility | Zero setup paralysis; works meaningfully in under 60 seconds without building databases, plugins, or prompt pipelines |

---

## 4. Target Audience Hypothesis (`ASSUMPTION` — Zero User Research Exists)

**Primary Hypothesis:** People (e.g., young adults, mobile-first) who want to become clearer speakers, calmer communicators, better-presented, and steadier emotionally — who have tried random YouTube advice, unread books, and guilt-inducing habit trackers and want **one calm, honest place to actually practice**.

**Explicit Non-Goal Audience (Unless `OD-01` Flips to Personal Power-User Tool):** Software builders wanting a mobile visual plugin IDE, MCP tool kernel, or multi-agent LLM orchestration workspace.

---

## 5. Honest Platform Role Statement (`VERIFIED FACT` + `RECOMMENDATION`)

- **Native Android (`native/`):** Primary product — only platform capable of encrypted `AndroidKeystoreJournalCipher`, encrypted `.scb` backups, Direct Boot lockscreen alarms, and home-screen widget.
- **Web Companion (`src/`):** Currently diverges in palette, navigation (missing mobile `Reflect`), features (`lifeSkillsPlaybook.ts` exists here only; `localStorage` is plaintext; browser "alarms" cannot reliably fire), and engines (`64/64` TS engine tests pass, `0` Playwright CI E2E). **`RECOMMENDATION`:** Do **not** present Web and Native as equal feature-complete apps until `OD-05` decides whether Web is a synced lightweight prototype/companion or paused.
