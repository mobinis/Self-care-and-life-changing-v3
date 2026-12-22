# Cairn — Whole-Life Information Architecture & Design-System Integration

**Status:** `PROPOSED` (`AD-01` — reconciles existing `12` `SanctuaryRoute`s + `14` `GrowthHub`s + overlays into `5` calm root tabs **without** creating a parallel app or adding root tabs per domain)  
**Reconciles:** `OD-02`, `OD-04`, `OD-06`, `OD-08`, `OD-09`, `OD-10`, `OD-11`, `AD-01`, `P3-UX-01`, `P3-GATE-05`.

---

## 1. Anti-Sprawl Rule: Five Root Tabs Only

Cairn will **never** add root tabs for `Money`, `Business`, `English`, `Psychology`, `Habits`, or `Extensions`. Adding a root tab per domain repeats the `14`-hub sprawl and breaks mobile ergonomics at `2.0×` font scale.

| Root Tab (`AD-01`) | Single-Word Mental Model | Secondary Sub-Views (Single-Tier Segmented Control / Hub Cards) |
|---|---|---|
| **`Today`** | Act now without overwhelm | *Now / Next TimeBlock*, *Energy-Matched Essentials (Min/Std/Stretch)*, *Due Recall Queue (3–5)*, *Pinned Playbook Cues*, *Active Venture/Finance Due Check (opt-in summary card)*, *Active Extension Cards* |
| **`Plan`** | Schedule, goals, projects & horizon | `Day` · `Week` · `Horizon` (Goals, Milestones, Life Cadence dues, Venture milestones) · `Projects` (+ Alarm bridge) |
| **`Learn`** | Universal `.clx` courses, videos, practice & recall | `Paths` (Personal Dev `6` domains · **English Studio [separate flagship]** · Foundational/Custom `.clx` packs · **Optional 90-Day Editing Path**) · `Videos` (Curated/SAF + timestamp notes) · `Practice` (Unified SM-2 + Scenarios + Drills + Optional Voice) · `Import/Catalog` |
| **`Vault`** | Personal knowledge, life ledger, finance, venture & private archives | `Playbooks` (ex-Fieldbook + English playbooks + cues) · `Notes & Concepts` (Inbox, MindMap/Concepts) · `Life Ledger` (ex-Life Atlas `12` realms) · `Money` (optional personal/business ledger, BDT + multi-currency) · `Venture` (optional opportunities, leads, offers, delivery, portfolio, content pipeline) · `People` (optional contacts, privacy-isolated) · `Journal` (AES-GCM, lockable, AI-isolated) · `Recordings` (future `OD-11`, excluded from backups) |
| **`You`** | Competence, studio, AI, privacy & settings | `Competence & Insights` (`OD-08` 7-stage evidence, guilt-free weekly rhythm, `identityCompass`) · `Studio & Extensions` (`OD-02` `.cxext`) · `AI Gateway` (`OD-03`) · `Backups, Alarms, Lock & Privacy` (`OD-07`) |

**Global Chrome (Persistent, Calm):**
- **Top Bar:** Low-Energy / Rest toggle · Unified Global Search (excludes locked `Journal`/`Recordings`/locked `Finance`) · Reminders/Alarms · Quick Lock.
- **Global `+ Capture` FAB / Sheet:** Task/Block · Quick Note · Expense/Income Entry (if `Money` enabled) · Lead/Idea (if `Venture` enabled) · Practice Log · Voice Memo (when `OD-11` enabled) · Import `.clx` / `.cxext` / `.scb`.
- **Opt-In Domain Visibility (`OD-01`):** Optional `Vault` workspaces (`Money`, `Venture`, `People`) can be toggled visible/hidden in `You -> Modules` without deleting data, keeping `Today` and `Vault` calm for users who only want learning & wellbeing.

---

## 2. Exact Mapping: Current `12` `SanctuaryRoute`s → Target 5-Tab Shell

| Current `SanctuaryRoute` (`OBSERVED`, `SanctuaryViewModel.kt`) | Target Home (`PROPOSED`) | Migration / Compatibility Notes |
|---|---|---|
| `TODAY` | **`Today`** | Keep primary landing route; strip coin/shop chrome (`OD-08`); keep Quick Add & pinned cues. |
| `TIME_BLOCK` | **`Plan -> Day / Week / Horizon`** | Consolidate wave/dial clutter (`OD-09`); preserve `P3-TB-01` DST/overnight/alarm sync. |
| `GROWTH` | **Distributed across `Learn`, `Vault`, `You`** | Dissolves the `14`-hub maze cleanly (see §3 below). |
| `INSIGHTS` | **`You -> Competence & Insights`** | Replaces XP charts with 7-stage Competence & Weekly Rhythm (`OD-08`). |
| `REFLECT` | **`Vault -> Journal`** | Preserves `P-02` separation from `INSIGHTS`; enforces lock + AI isolation. |
| `URGE` | **`Today` Calm Reset Sheet / `Vault -> Playbooks` (Crisis/Grounding Cue)** | Keeps instant 1-tap access from `Today` / Low-Energy mode without wasting a root route. |
| `SETTINGS` | **`You -> Backups, Alarms, Lock & Privacy`** | Houses `.scb` backup, PIN/Biometric, Direct Boot diagnostics, `Modules` visibility, Theme. |
| `REMINDERS` | **Top Bar Alarms Sheet + `Plan -> Alarms`** | Retains full exact-alarm health check (`AlarmHealthCheckSection`) & `MultiDayAlarm` editor. |
| `AI_HUB` | **`You -> AI Gateway`** | Replaced post-`OD-03` (retires Swarm/MCP jargon); deep link `cairn://auth/callback` retired per `TD-06`. |
| `PLUGINS` | **`You -> Studio & Extensions`** | Replaced post-`OD-02` (retires legacy 3-era plugin list). |
| `PLUGIN_EDITOR` | **`You -> Studio & Extensions -> Create/Edit`** | Replaced by Guided Template Wizard + Linear Rule Cards + Optional JSON Inspector (`OD-02`). |
| `PLUGIN_DETAIL` | **`You -> Studio & Extensions -> {id}`** | Retains safe deep link `cairn://studio/{id}` (replaces `plugin://` string parsing after `G6`). |

---

## 3. Exact Mapping: Current `14` `GrowthHub`s & Embedded Studios → Target Homes

| Current `GrowthHub` / Embedded Screen (`OBSERVED`) | Target Home (`PROPOSED`) | Notes |
|---|---|---|
| `DOMAINS` | **`You -> Competence`** + **`Plan -> Horizon`** | Separates competence tracking from life goals/projects. |
| `SYSTEMS` | **`Today` Essentials** + **`Plan -> Systems`** | Preserves Min/Std/Stretch low-energy tiers. |
| `THINGS_LEARNED` | **`Learn -> Practice` (Unified SM-2 Queue)** | Merges with `RECALL` (`E` duplicate consolidation). |
| `ROADMAP` | **`Plan -> Horizon / Projects`** | Unifies `roadmapGoals` + `connectedGoals` + `futureHorizonPlans`. |
| `MINDMAP` | **`Vault -> Notes & Concepts` (Map view)** | Optional visual concept view over canonical `VaultItemEntity` graph. |
| `BODY` | **`Vault -> Life Ledger` (`BODY_VITALS` / Workouts)** | Preserves workout templates/sessions & personal records. |
| `STUDIO` (Becoming Studio) | **`You -> Competence / Becoming`** + **`Learn -> Paths`** | Keeps `becomingPathways` links intact during migration. |
| `LAB` | **`Learn -> Practice`** / **`Vault -> Venture` (Experiments)** | Splits learning experiments vs. business hypotheses cleanly. |
| `RECALL` | **`Learn -> Practice` (Unified SM-2 Queue)** | Single queue resolving dual `SM2Algorithm`/`SpacedRepetitionEngine`. |
| `LIBRARY` | **`Learn -> Videos & Resources`** | Fixes `7` sample MP4 URLs (`P3-CONTENT-01`); adds SAF + timestamp notes (`OD-04`). |
| `EXPLORATION` | **`Vault -> Notes & Concepts` (Inbox / Ideas)** | Preserves `convertExplorationToGoalIdempotent` bridge into `Plan`. |
| `COMPOUNDING` | **`You -> Competence & Insights`** | Replaces XP compounding with honest consistency & metric trends. |
| `VIRTUES` | **`You -> Competence / Values`** (`identityCompass`) | Connects to `Vault -> Journal` reflection prompts. |
| `LIFE_ATLAS` | **`Vault -> Life Ledger`** (`OD-10`) | Keeps all `12` realms / `120` blueprints; links `MONEY_ASSETS` into `Vault -> Money`. |
| *Embedded:* `EnglishPracticeStudioScreen` | **`Learn -> Paths -> English Practice Studio`** | **Kept distinct** from general Communication & Personal Dev! |
| *Embedded:* `PersonalDevelopmentEcosystemScreen` | **`Learn -> Paths -> Personal Development`** | Exposes all `6` domains, `48` lessons, `12` scenarios, `8` cross-domain links. |
| *Embedded:* `FieldbookSection` | **`Vault -> Playbooks`** (`OD-10`) | Preserves `MAKE_DO`/`DECIDE`/`FIX`/`PRACTISE`, rehearsal & `Today` pinned cues. |

---

## 4. Deep-Link Canonicalization & Back-Stack Determinism

- **Retire (post-approval):** `cairn://auth/callback` (`TD-06`, `OpenRouterOAuthHelper`) and legacy `plugin://` routing (after `G6` migration).
- **Proposed Canonical Deep Links (`cairn://`):** `cairn://today`, `cairn://plan/day?date=YYYY-MM-DD`, `cairn://learn/path/{id}`, `cairn://learn/video/{id}?t={sec}`, `cairn://vault/item/{id}`, `cairn://vault/money`, `cairn://vault/venture`, `cairn://you/studio`, `cairn://import` (strict MIME + regex + ZIP bounds validation; never bypass App Lock!).
- **Deterministic Back Stack:** `Active Sheet/Modal -> Detail View -> Sub-Tab Root -> Active Root Tab -> Today -> Exit`. Switching root tabs saves sub-tab scroll state without piling duplicate tab entries onto the stack.

---

## 5. Design-System Integration & `plugins/` Decoupling (`P3-GATE-05`)

**Observed Components (`native/app/src/main/java/com/selfcarehero/nativeapp/ui/`):**
- `components/CairnDesignKit.kt` (`1,265` LOC) — cards, stat pills, buttons, chips, editorial headers.
- `components/CairnIcons.kt` (`1,109` LOC) — unified vector/icon catalog.
- `theme/Theme.kt` (`111` LOC), `theme/ThemePresets.kt` (`844` LOC), `theme/Color.kt`, `theme/Type.kt` — `LocalSanctuaryStyle`, warm cream/peach/butter-yellow light & comfortable charcoal dark tokens.

**Observed Coupling Blocking `OD-02` (`P3-GATE-05`):**
- `Theme.kt` imports `PluginFontPack`, `PluginThemePack` from `com.selfcarehero.nativeapp.plugins.*`.
- `ThemePresets.kt` imports `PluginAppearanceAndMediaEngine`, `PluginFontPack`, `PluginThemePack`.
- Total: **`25` external `.kt` files** outside `plugins/` import `plugins.*`.

**Target Integration Pattern (`G2` / `P3-ARCH-01`):**
1. Move pure data contracts (`ThemePackSpec`, `FontPackSpec`, built-in presets catalog) into `:core:designsystem` (`ui/theme/`).
2. Zero `plugins.*` imports allowed in `Theme.kt`, `ThemePresets.kt`, `CairnDesignKit.kt`, or any core screen.
3. Optional user `.cxext` theme packs become pure validated token overrides mapped through `ThemePackSpec` with WCAG AA contrast guardrails (`>= 4.5:1` body text, `48dp` hit targets, `reducedMotion` respected, `2.0×` font scale tested — matching `P3-UX-01` & `P3-A11Y-01`).
4. Note: Existing `src/` Web companion uses divergent `#f6f5f2` / `#e4572e` tokens vs. Native warm cream/ember (`#F7F4EC` / `#A5583E`) — keep Android as design authority (`OD-05`).
