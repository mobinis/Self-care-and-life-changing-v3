# Cairn — Product Principles

**Document Status:** Phase 1 proposal (**awaiting user review**).  
**Purpose:** Concrete decision filters for Phase 2+ design, pruning, engineering, and QA reviews. Every principle names an **actual decision it forces** — not vague slogans.

---

## Principle 1: Practical Improvement Over Activity Metrics
- **Definition:** Measure whether a user can do something better in real life, not how many times they tapped the app, opened screens, or accumulated minutes.
- **Evidence / Tension (`VERIFIED FACT`):** `TodayScreen.kt:340,674` and `InsightsScreen.kt:362,422,735` foreground streaks, `Lv.`, and `coins` ahead of real capability.
- **How it changes actual product decisions:**
  - Remove raw tap counts and level badges as primary headlines.
  - Track distinct honest states: `Unstarted → Explored → Practised → Applied → Consistent`.
  - Test features by asking: *"What becomes easier in the user's real life outside the phone?"*

## Principle 2: Learning Over Passive Content Consumption
- **Definition:** Reading summaries or watching videos alone is discovery, not learning. Content inside Cairn must be paired with recall, plain-language explanation, or practice.
- **Evidence / Tension (`VERIFIED FACT`):** `SeedDataFactory` tracks `readingProgressPercent`/`pagesRead` and fake sample videos (`BigBuckBunny.mp4`) without pairing them to drills.
- **How it changes actual product decisions:**
  - Every lesson/book/video slot supports a 1-question takeaway/recall card and a 1-step drill.
  - Never ship placeholder/fake sample media disguised as lessons (`P-01`). If a real verified video isn't bundled/approved, show an honest empty slot (*"Add your video link"*) or original offline text guide.

## Principle 3: Application Over Checkbox Completion
- **Definition:** Checking *"Done"* on `"Vocal practice"` or `"Read pages"` proves a tap, not skill transfer.
- **Evidence / Tension (`VERIFIED FACT`):** `PinSecurityAndBackupEngine.kt:654-673` models almost everything as `k = "check"` booleans; Web's 16 real-life scripts (`src/data/lifeSkillsPlaybook.ts`) aren't even foregrounded on Native.
- **How it changes actual product decisions:**
  - Elevate real-world micro-challenges and **IF-THEN scripts** (like *"Use this phrase in one conversation"*) to first-class items.
  - Keep simple checkboxes only for genuine repeatable self-care maintenance (water, brushing teeth, multivitamin).

## Principle 4: Honest Progress Over Artificial Gamification
- **Definition:** Do not bribe users with coins, rank titles, or confetti for self-care, and never let gamification distort self-perception.
- **Evidence / Tension (`VERIFIED FACT`):** `RewardStoreModal.kt`, `coins = 25`, `progression.rankTitle` (`SettingsScreen.kt:315`), `dailyThreeStreak` appear across core screens.
- **How it changes actual product decisions:**
  - Demote XP, ranks, coins, and Reward Store to **optional / default-OFF** (`OPEN DECISION OD-08`) instead of placing them on `Today`, `Insights`, and `Settings` headers.
  - Show honest breakdowns: *read vs practiced vs applied*. Never fake accuracy (same rule applies to QA — Phase 0 flagged `86` source-read tests & `hasText("")` false-pass checks!).

## Principle 5: Sustainable Consistency Over Perfectionism
- **Definition:** Real life includes bad moods, fatigue, travel, illness, and multi-week breaks. Forgiving recovery is a **core feature**, not an afterthought.
- **Evidence / Tension (`VERIFIED FACT`):** Cairn's `LifeSystem` schema (`PinSecurityAndBackupEngine.kt:771-840`) already models `minimum` / `standard` / `stretch` + recovery action — yet UI chrome still highlights brittle streak counts.
- **How it changes actual product decisions:**
  - Show **rolling rhythm** (e.g., recent active days) and a welcoming comeback screen after absence — never red streak resets or overdue guilt walls.
  - Wire Low-Energy Mode to *genuinely shrink* lessons, drills, and recall queues (e.g., max 1 tiny 2-min step).
  - Never allow a streak or AI feature to modify or delete critical user alarms (medicine, wake-up).

## Principle 6: User Choice Over Imposed Lifestyles
- **Definition:** Respect diverse faiths, cultures, bodies, schedules, and goals. One author's personal habits must never be forced on every new user.
- **Evidence / Tension (`VERIFIED FACT`):** `SeedDataFactory` hardcodes `Faith` (`Daily Prayer (Namaz)` 5x/day `critical`, `Quran recitation` `high`), `Daily Prayer Call` alert, `Martial arts drills`, and `Hike Pacific Crest Trail Section`.
- **How it changes actual product decisions:**
  - Ship **neutral, universal defaults** at onboarding.
  - Preserve faith/spiritual, martial arts, and creative routines as **1-tap opt-in Starter Packs** (respecting personal use while welcoming everyone else).

## Principle 7: Simplicity Before Customization
- **Definition:** A beginner must experience real value in `< 60 seconds` without configuring pillars, taxonomies, 24h almanacs, or plugins. Depth lives cleanly one layer down.
- **Evidence / Tension (`VERIFIED FACT`):** `14` GrowthHubs, `10,097` LOC of Time Blocking UI, `17,260` LOC of `plugins/`, `5,394` LOC of self-test runner/UI inside Settings, duplicated modals (`BreathPacer`, `QuickAdd`, 4 AI UIs).
- **How it changes actual product decisions:**
  - Hard cap primary navigation to `4` clear destinations + contextual `+` (with labels matching exact destinations — fixing **`P-02`**!).
  - Default `Today` to a calm single view; tuck Skill Tree, Week/Month grids, and advanced options behind explicit secondary views.
  - Gate any new feature with: *"Does this help the core loop enough to justify its navigation and test cost?"*

## Principle 8: Privacy and Offline Usability
- **Definition:** Personal struggles, private journals, voice practice, and habits are deeply intimate. Core value must work offline with zero mandatory account, zero ads, and zero silent data loss.
- **Evidence / Tension (`VERIFIED FACT`):** Native already has strong foundations (`AndroidKeystoreJournalCipher`, `allowBackup="false"`, `usesCleartextTraffic="false"`, zero WebView, encrypted `.scb` backups, Direct Boot alarm store). Web uses **plaintext `localStorage`** (`src/store/AppStore.tsx`) with zero encryption parity. Phase 0 showed `0` UI-driven process-death survival tests on Android.
- **How it changes actual product decisions:**
  - Keep **core learning, practice, journaling, and reminders 100% functional offline** without AI keys or internet.
  - Never silently overwrite corrupted/undecryptable journal data; fail closed and preserve bytes.
  - State Web's plaintext `localStorage` limitation honestly to users (`OPEN DECISION OD-05`).
  - Prioritize real process-death & backup-restore verification ahead of new features.

## Principle 9: Accessibility and Beginner Friendliness
- **Definition:** Clear plain-English labels, large touch targets (`>= 48dp`), screen-reader support, high contrast, dynamic font scaling, and respectful non-jargon UI — especially important for non-native English learners and overwhelmed users.
- **Evidence / Tension (`VERIFIED FACT`):** Current UI exposes jargon like `MVD`, `MCP`, `PKCE`, `Harness`, `Swarm`, `Franklin Virtues`, `Compounding`, `Progression Lab`, `Life Atlas`, `Fieldbook`, and mislabels `Insights` as `"Reflect"`. Phase 0 confirmed real Compose ATF (API 34+) checks are **`BLOCKED`** / **`UNVERIFIED`**.
- **How it changes actual product decisions:**
  - Replace internal jargon with plain human words (*"Low-Energy Day"* instead of *"MVD"*, *"Journal"* instead of routing *"Reflect"* to charts, *"Notes"* instead of *"Life Atlas"* / *"Fieldbook"*).
  - Verify real TalkBack semantics, touch targets, and 1.5–2.0× font scaling on real API 34+ devices/emulators before claiming accessibility support.

---

## Decision Test (Quick Checklist for Future Proposals)

Before adding, redesigning, or keeping any feature in Phase 2+, it must answer:
1. Which **essential outcome** (`OUT-01`–`OUT-08`) does it move?
2. Does it still work **offline and privately**?
3. What happens on a **low-energy day** or **after 3 weeks away**?
4. Can a **beginner understand it in 5 seconds** without jargon?
5. What **existing surface** gets simpler, merged, or removed to pay for its complexity?
6. How will we verify it with a **real behavioral test** (not a source-regex or `hasText("")` test)?
