# Cairn — User Journeys (`J-01`–`J-12`) & Screen Contracts

**Status:** `PROPOSED` (reconciles existing screens with `AD-01` 5-tab target; includes mandatory non-happy states on every contract)  
**Global Non-Happy State Baseline (Required on Every Screen):**
1. **Empty:** 1-sentence plain explanation + 1 clear CTA (no dead blank canvas).
2. **Loading:** Non-blocking skeleton or `"Unlocking encrypted vault..."` (never flash protected Journal/Finance data before unlock).
3. **Offline:** Clear inline badge only where online resources apply (*"Offline — local tools active; external video / remote AI paused"*).
4. **Error / Corrupt:** Never overwrite with `SeedDataFactory`; show recovery action (Retry / Export Diagnostics / Restore `.scb`).
5. **Locked:** Respect App Lock & Vault Lock (mask `Journal`, `Recordings`, `Finance` totals, sensitive `People` notes).
6. **Permission Denied:** Graceful inline alternative (`POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `RECORD_AUDIO`).
7. **Low-Energy Mode:** Hide stretch goals, analytics charts, and dense lists; surface `1` Next Block, `1–3` Essentials, and Calm Reset.
8. **Returning After Gap:** Zero red shame streaks or piled-up overdue walls — offer 1-tap **"Rebalance & Pick 1 Restart Step"**.

---

## 1. End-to-End User Journeys (`J-01`–`J-12`)

| ID | Journey Name | Step-by-Step Cross-Tab Flow | Data Families Touched | Gate |
|---|---|---|---|---|
| **`J-01`** | **Calm Morning Start & Low-Energy Mode** | Open `Today` -> optionally toggle Low-Energy -> view 1 Next Block + 1–3 Essentials + pinned `Playbook` cue -> complete or defer cleanly. | `TimeBlock`, `HabitSystem`, `Playbook`, `UserProfile` | `G3` |
| **`J-02`** | **Flexible Planning & Missed-Block Recovery** | In `Plan -> Day`, add/resize/move block (with energy tag + optional alarm) -> miss 90m block -> Evening prompt offers **Shift to Tomorrow** or **Split into two 30m blocks** with zero shame counters. | `TimeBlock`, `Goal`, `AlarmReminder` | `G3` |
| **`J-03`** | **Curated/Personal Video → Timestamp Note → Playbook Cue** | Open `Learn -> Videos` -> select external HTTPS link (`Requires Internet`) or local SAF video -> pause at `04:15` -> save clickable `TimestampNote` -> 1-tap **Promote to Vault Playbook** & **Pin to Today**. | `Resource`, `TimestampNote`, `Playbook`, `entity_links` | `G4` |
| **`J-04`** | **Personal Dev Scenario → Real-World Transfer → Competence** | In `Learn -> Paths -> Personal Dev` (e.g., *Manipulation Defense*), read offline guide -> complete `SCENARIO_DECISION` rubric -> log real-life transfer within 7 days -> `You -> Competence` advances Stage `4 → 5`. | `LearningPackage`, `PracticeAttempt`, `CompetenceState` | `G4` |
| **`J-05`** | **Distinct English Fluency Drill (+ Optional Voice Later)** | Open `Learn -> Paths -> English Practice Studio` -> listen via `EnglishTtsController` -> run 60s timed drill (silent now; optional local `.m4a` + Tier 1 DSP + Tier 3 self-rubric post-`P3-VOICE-01`) -> save phrase to unified SM-2 queue. | `English` path, `RecallItem`, `VoiceRecording`* | `G4`/`G8` |
| **`J-06`** | **Universal `.clx` Import, Non-Destructive Update & Export** | Global `+ Capture -> Import .clx` -> ZIP/schema validator previews diff (`New`/`Updated` units) -> keeps existing progress, notes & SM-2 intervals intact -> later export Clean Author or Personal Study Archive. | `LearningPackage`, `RecallItem`, `TimestampNote` | `G4` |
| **`J-07`** | **Fieldbook + Life Atlas Unified Flow (`Vault`)** | Open `Vault -> Life Ledger` -> track quarterly document renewal -> auto-surfaces in `Plan -> Horizon` -> link to `Vault -> Playbooks` prep checklist -> pin reminder day-of to `Today`. | `VaultItem`, `Goal`/`Horizon`, `AlarmReminder` | `G3` |
| **`J-08`** | **Private Journal & Biometric Isolation** | Open `Vault -> Journal` -> Biometric/PIN prompt -> write reflection -> optionally tag mood/concept (private one-way `observed_in` link) -> confirm **0** leakage into Global Search (when locked) or AI Gateway. | `JournalEntry`, `entity_links` (`PRIVATE_VAULT`) | `G3`/`G7` |
| **`J-09`** | **Personal vs. Business Money Check (`BDT` + Multi-Currency)** | Open `Vault -> Money` -> log personal rent (`BDT`, `PAID`) & expected freelance invoice (`USD`, `EXPECTED`, `BUSINESS`) -> view separate Personal Cash vs. Business Received/Expected/Profit totals without silent FX blending. | `FinanceAccount`, `FinanceTransaction`, `FinanceCommitment` | `G5` |
| **`J-10`** | **90-Day Short-Form Editing Venture Path (`M0–M8`)** | Enable `Vault -> Venture` -> activate optional `90-Day Short-Form Editing` template -> build sample cuts (`Portfolio`), log prospects (`Lead`), send `Offer`, deliver client video (`ClientDelivery`), schedule edit blocks in `Plan`, record payment (`paid_for` → `Finance`). | `Venture`, `Lead`, `Offer`, `ClientDelivery`, `Portfolio`, `ContentItem`, `Finance` | `G5` |
| **`J-11`** | **Declarative Extension Creation & Quarantine (`OD-02`)** | Open `You -> Studio & Extensions` -> choose Guided Template (*Drill Timer* / *Decision Matrix*) -> configure fields & linear `When → Then` rule -> preview in sandbox -> install `.cxext` (Never-Grant denylist enforced; crashing extension auto-quarantines). | `ExtensionManifest`, `ExtensionKV` | `G6` |
| **`J-12`** | **Consent-Gated AI Proposal Diff & Encrypted Backup/Restore** | In `Learn` or `Plan`, request AI breakdown (BYOK or Offline Prompt Packager) -> inspect exact *"Data to Be Sent"* preview (zero Journal/Voice) -> inspect `AI-Generated Draft` `Proposal Diff` -> **Apply** or **Dismiss** -> export `.scb` backup (Journal encrypted; Voice/Keys opt-in). | `AiWorkspaceConfig`, `.scb` archive | `G7`/`G0` |

---

## 2. Primary Screen Contracts (`Today`, `Plan`, `Learn`, `Vault`, `You`)

### 2.1 `Today`
- **Components:** `TopUtilityBar`, `LowEnergyBanner` (conditional), `NowNextBlockCard`, `EssentialsSection` (`Min/Std/Stretch`), `DueRecallCard` (capped 3–5), `PinnedCueStrip` (from `Vault -> Playbooks`), optional `Money/Venture` compact due card (only if enabled & unlocked), `ActiveExtensionSlots`, `QuickCaptureFAB`.
- **Primary Actions:** Start/Pause block timer, Complete/Defer essential, Launch Recall session, Open Calm Reset, Capture note/task/expense.
- **Data Dependencies:** Read projections from `Plan`, `Learn`, `Vault`, `Extensions`; never writes canonical data directly outside owning repository methods.

### 2.2 `Plan`
- **Sub-tabs:** `Day` · `Week` · `Horizon` · `Projects`.
- **Components:** Vertical energy-tagged timeline (replaces noisy 24h wave/dial default), collapsible Unscheduled Task Pool, 7-day capacity bar, Horizon goals/renewals/venture milestones, Alarm toggle bridge.
- **Key Non-Happy States:** Empty day → *"Pull 1 task from Horizon or add a 25m focus block."* Offline → fully functional (exact alarms remain local). Returning after gap → calm `"Rebalance unfinished blocks"` banner.

### 2.3 `Learn`
- **Sub-tabs:** `Paths` · `Videos` · `Practice` · `Catalog/Import`.
- **Components:** Distinct cards for *Personal Development (`6` domains)*, *English Practice Studio*, *Installed `.clx` Paths*, and *Optional Venture Path (`M0–M8`)*; external video badge (`Requires Internet`) + local SAF picker + clickable `TimestampNote` list; unified SM-2 queue + scenario/rubric runner + optional TTS/Voice panel (`MANIFEST_GATED` clearly stated).
- **Key Non-Happy States:** Missing/404 video → offline text summary stays readable + *"Open in Browser / Replace Link"*. Permission denied for `RECORD_AUDIO` → silent timed drill + TTS + self-rubric.

### 2.4 `Vault`
- **Sub-tabs:** `Playbooks` · `Notes & Concepts` · `Life Ledger` · `Money` (opt-in) · `Venture` (opt-in) · `People` (opt-in) · `Journal` (lockable) · `Recordings` (future `OD-11`).
- **Components:** Unified list/search per sub-view; horizontal chip rail (`Role.Tab`, axis-aware scroll safe); `Playbook` Rehearsal mode + `Pin to Today`; `Life Ledger` 12-realm blueprint picker; `Money` scope filter (`PERSONAL | BUSINESS | ALL-SEPARATED`), currency pill (`BDT`, `USD`, ...), Paid vs Committed / Received vs Expected cards; `Venture` pipeline stages (`IDEA -> OUTREACH -> OFFER -> ACTIVE -> DELIVERED`); `Journal` Biometric/PIN gate.
- **Key Non-Happy States:** Locked `Journal`/`Finance` → blank calm lock card (never leaks snippets in recents/notifications/search). Corrupt vault → Dedicated Recovery screen offering `.scb` restore or raw diagnostic export (never `SeedDataFactory` overwrite).

### 2.5 `You`
- **Sub-tabs:** `Competence & Insights` · `Studio & Extensions` · `AI Gateway` · `Backups, Alarms & Privacy`.
- **Components:** 7-stage Competence matrix (`OD-08`), guilt-free Weekly Consistency view, `identityCompass` editor, opt-in module toggles (`Money`, `Venture`, `People`), `.cxext` Guided Template Studio + Quarantine log, BYOK / Offline Prompt Handoff AI settings, `.scb` Export/Import (explicit checkboxes for Journal/Voice/Keys), Alarm Health Check (`AlarmHealthCheckSection`), PIN/Biometric lock settings, App Version & Signing Fingerprint info (`OD-07`).
- **Key Non-Happy States:** `USE_EXACT_ALARM`/`POST_NOTIFICATIONS` denied → exact Android Settings deep-link + non-blocking banner. Unconfigured AI key → Offline Prompt Packager remains active with zero paywall/error spam.
