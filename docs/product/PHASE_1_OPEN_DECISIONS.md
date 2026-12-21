# Cairn — Phase 1 Open Decisions Register

**Document Status:** Awaiting explicit user review and approval.  
**Rule Enforced:** No major product identity, scope, content, or destructive removal decision is assumed or silently executed on the user's behalf. **Phase 2 should not start until the blocking decisions below (`OD-01`–`OD-07`) are answered.**

---

## Decision Register

### `OD-01` — Who is Cairn primarily built for right now? *(BLOCKING)*
- **Question:** Is Cairn primarily **(A)** a personal tool built for the owner's own life, or **(B)** a public product intended for other people to install and use?
- **Available evidence (`VERIFIED FACT`):** `SeedDataFactory` embeds personal religious/hobby defaults (`Faith`, `Daily Prayer (Namaz)` 5x/day, `Quran recitation`, `Martial arts drills`, `PCT Hike`); `README.md` frames Cairn as a personal growth/habit/time-blocking tool; owner's product teardown brief describes broad beginner goals (English speaking, communication, posture, fashion, uplifting character, video/book paths).
- **Possible answers:**
  - **A — Personal tool:** Keep personal routines, advanced planning, and power-user AI/plugin tools easily accessible.
  - **B — Public product:** Neutral onboarding defaults, opt-in lifestyle packs, beginner-first simplicity, Play Store/privacy compliance.
  - **C — Personal-first, public-ready architecture:** Neutral defaults with 1-tap opt-in packs (*Faith*, *Martial Arts*) so the owner loses nothing while anyone else feels welcomed.
- **Recommendation (`RECOMMENDATION`):** **Option C** (or **B** if public launch is imminent).
- **Consequences:** Flips onboarding, `SeedDataFactory`, permission strategy (`USE_EXACT_ALARM`), and how aggressively meta-features should be pruned.
- **User approval required:** **YES — Mandatory.**

---

### `OD-02` — What is the fate of the Plugin Platform & Visual Plugin IDE (`17,260` LOC)? *(BLOCKING)*
- **Question:** Should `plugins/` (13 files, `17,260` LOC, imported by `25` external files including `Theme.kt` and `ThemePresets.kt`) be quarantined/removed, hidden, or kept?
- **Available evidence (`VERIFIED FACT`):** `plugins/` accounts for ~10% of the entire Native codebase; `N-BUG-22` currently breaks `plugin://` intent deep links; zero relevance to English speaking, communication, posture, fashion, or emotional maturity.
- **Possible answers:**
  - **A — Quarantine/archive** (after decoupling 25 external imports & verifying `.scb` compatibility).
  - **B — Keep hidden** behind an experimental/developer toggle (retains maintenance burden).
  - **C — Keep as core differentiator** (flips identity toward Direction 1: Personal Growth OS).
- **Recommendation (`RECOMMENDATION`):** **Option A** if public/focused (`OD-01` = B/C), **Option B/C** only if the owner actively uses custom plugins.
- **Consequences:** Decides ~17k LOC of ongoing maintenance, testing, and security surface.
- **User approval required:** **YES — Mandatory.**

---

### `OD-03` — What is the fate of the AI Harness, Multi-Agent Swarm, MCP Kernel & OpenRouter OAuth? *(BLOCKING)*
- **Question:** Should the developer-oriented AI stack (`domain/harness/` 8 files / `3,024` LOC / `9` external importers; broader AI layer `20` external importers; `AndroidManifest.xml:49` `cairn://auth/callback`; 4 overlapping AI UIs) be replaced by one small optional practice coach, hidden, or kept?
- **Available evidence (`VERIFIED FACT`):** Broad network/OAuth/tool-control surface (`34` tools in `WholeAppControlRegistry`); no live LLM endpoint tests run in CI (loopback mocks only); core self-care works 100% offline.
- **Possible answers:**
  - **A — Quarantine & replace** with one tiny optional **Practice Coach** (manual copy/paste prompt export first; zero OAuth callback or swarm UI).
  - **B — Keep isolated** behind a single `"Experimental AI Lab"` toggle (keeps `cairn://` deep link & code burden).
  - **C — Keep as core product pillar** (shifts identity toward an AI-first personal agent app).
- **Recommendation (`RECOMMENDATION`):** **Option A** for calm offline focus and low maintenance.
- **Consequences:** Controls manifest attack surface (`cairn://auth/callback`), network complexity, and ~11k+ LOC across AI engines/UIs.
- **User approval required:** **YES — Mandatory.**

---

### `OD-04` — How should Cairn deliver video-based learning honestly? *(BLOCKING)*
- **Question:** Since fake sample videos (`BigBuckBunny.mp4`, etc., `PinSecurityAndBackupEngine.kt:970-978`) must be removed (**`P-01`**), what replaces them?
- **Available evidence (`VERIFIED FACT`):** Zero real licensed/original videos exist in the repo; `USER REQUIREMENT` prioritizes video-based learning and books.
- **Possible answers:**
  - **A — Curated verified external links** (e.g., clearly labeled *"Opens externally on YouTube"*) paired with original offline text takeaways + practice drills. *(Risk: link rot; needs internet for video itself.)*
  - **B — User-imported link slots only** (zero preloaded external URLs; zero link rot; user pastes videos they already trust).
  - **C — Self-hosted / licensed original videos** (offline playback & full control; **very high** production, storage, bandwidth, and legal cost).
- **Recommendation (`RECOMMENDATION`):** **Option B** for immediate honesty + zero maintenance, optionally layering a small vetted list (**Option A**) once the owner selects trusted channels/videos.
- **Consequences:** Defines offline guarantee, maintenance load, and whether Cairn is a content publisher or a learning tool.
- **User approval required:** **YES — Mandatory.**

---

### `OD-05` — What is the official role of the React Web app (`src/`)? *(BLOCKING)*
- **Question:** Should Web (`51` files / `30,565` LOC, `64/64` engine tests passing, plaintext `localStorage`, non-working alarms, missing mobile Reflect, divergent palette) remain an active product surface?
- **Available evidence (`VERIFIED FACT`):** Dual Kotlin/TS engines already drifted (`W-BUG-14`/`N-BUG-13`, `W-BUG-15`/`N-BUG-14`); Web holds the best practical content (`src/data/lifeSkillsPlaybook.ts`, 16 scripts) and `CommandPalette` (`⌘K`), while Native holds encrypted Room/Keystore, `.scb` backups, Direct Boot alarms, and widgets.
- **Possible answers:**
  - **A — Synced thin companion/prototype** mirroring Native's exact labels, tokens, and honest browser caveats (*"No real alarms; unencrypted localStorage"*).
  - **B — Pause / freeze Web** and put 100% effort into Native Android (after porting the 16 Playbooks!).
  - **C — Invest in full cross-platform product** (requires backend/sync/encryption architecture — major scope jump!).
- **Recommendation (`RECOMMENDATION`):** **Option B** (or minimal **A**) until Native Android's CI baseline and core daily loop are proven rock-solid.
- **Consequences:** Eliminates double-fixing bugs and conflicting UX across two apps.
- **User approval required:** **YES — Mandatory.**

---

### `OD-06` — Which product direction & initial launch focus should Cairn commit to? *(BLOCKING)*
- **Question:** Which of the 3 Phase 1 directions (`PHASE_1_PRODUCT_STRATEGY.md`) — and if Direction 2, which **single** starter path (or template set) — comes first?
- **Available evidence (`VERIFIED FACT`):** Earlier AI proposal suggested *"4 flagship paths × 4 weeks"* (major authoring commitment). Zero English/posture/fashion content currently exists in code.
- **Possible answers:**
  - **A — Direction 2 (Scoped *Focused Practice Studio*):** 1 complete real starter path (e.g., *Everyday English Speaking* **OR** *Calm Social Confidence*) + 16+ 1-page Practice Templates.
  - **B — Direction 3 (*Calm Daily Sanctuary*):** Zero multi-week courses; 1-page templates + user-owned books/videos + Journal + forgiving habits.
  - **C — Direction 1 (*Personal Growth OS*):** Keep broad multi-hub cockpit and simply polish/fix bugs.
- **Recommendation (`RECOMMENDATION`):** **Option A** (strictly scoped to **1** real path + templates, NOT 4 massive courses) — or **Option B** if content-writing bandwidth is near zero.
- **Consequences:** Sets the entire Phase 2 information architecture, Phase 3 UX redesign, and content workload.
- **User approval required:** **YES — Mandatory.**

---

### `OD-07` — How will the Android APK be distributed? *(BLOCKING for Alarms/Manifest)*
- **Question:** Direct GitHub APK sideloading, F-Droid, or Google Play Store?
- **Available evidence (`VERIFIED FACT`):** `AndroidManifest.xml:7-8` explicitly warns that `USE_EXACT_ALARM` is auto-granted only for alarm/calendar apps and must be removed for non-alarm Play Store distribution.
- **Possible answers:**
  - **A — Direct sideload / GitHub Releases APK** (`USE_EXACT_ALARM` usable).
  - **B — Google Play Store** (likely switch to `SCHEDULE_EXACT_ALARM` with guided permission prompt).
- **Recommendation (`RECOMMENDATION`):** Decide before touching `AndroidManifest.xml` (protected invariant).
- **Consequences:** Directly shapes alarm permission UX and Play Store review eligibility.
- **User approval required:** **YES — Mandatory.**

---

### `OD-08` — XP, Coins, Levels & Reward Store: Default-OFF or Remove? *(NON-BLOCKING)*
- **Question:** Should gamification (`coins`, `Lv.`, `rankTitle`, `RewardStoreModal`) be hidden behind a default-OFF Settings toggle or deleted completely?
- **Available evidence (`VERIFIED FACT`):** Currently displayed across `Today`, `Insights`, and `Settings`.
- **Possible answers:** **(A)** Default-OFF optional setting (zero data loss, reversible) · **(B)** Complete removal.
- **Recommendation (`RECOMMENDATION`):** **Option A** (safer and reversible).
- **Consequences:** Low technical cost; removes clutter from core screens while respecting users who like gentle rewards.
- **User approval required:** Recommended (quick yes/no).

---

### `OD-09` — Advanced Time Blocking (`10,097` LOC UI): Optional Toggle or Full Pruning? *(NON-BLOCKING)*
- **Question:** Keep Week/Month/24h Grid/Wave/Solar Dial tucked behind an optional `"Calendar View"` toggle, or remove them?
- **Available evidence (`VERIFIED FACT`):** 6 `TimeBlocking*.kt` files = `10,097` LOC; beginners only need a calm daily slot.
- **Possible answers:** **(A)** Hide behind optional `"Calendar View"` toggle · **(B)** Remove advanced views and keep simple daily schedule only.
- **Recommendation (`RECOMMENDATION`):** **Option A** initially (low risk), revisit removal if maintenance costs outweigh usage.
- **Consequences:** Simplifies default UI without deleting working planning capabilities prematurely.
- **User approval required:** Recommended (quick yes/no).

---

### `OD-10` — Fate of `Fieldbook` (`5,563` LOC incl. modals) & `Life Atlas` *(NON-BLOCKING)*
- **Question:** Merge `Fieldbook` and `Life Atlas` into `Library → Notes`?
- **Available evidence (`VERIFIED FACT`):** Significant conceptual overlap with `Library`, `Skill Tree`, and `Journal`; `LIFE_ATLAS` does not exist on Web.
- **Possible answers:** **(A)** Merge UI after verifying zero data loss for existing `companion_stores` keys · **(B)** Keep as separate optional tabs.
- **Recommendation (`RECOMMENDATION`):** **Option A** (audit data keys first in a read-only check before any refactor).
- **Consequences:** Cuts `~5.5k+` LOC of overlapping UI surface.
- **User approval required:** Recommended before Phase 2 IA lock.

---

### `OD-11` — Real Audio Self-Recording for English Speaking Drills *(NON-BLOCKING)*
- **Question:** If English speaking is chosen in `OD-06`, should drills support optional local-only microphone recording/playback (requires `RECORD_AUDIO` permission!), or strictly silent/spoken timer prompts with no mic permission?
- **Available evidence (`VERIFIED FACT`):** `AndroidManifest.xml` currently does **not** request `RECORD_AUDIO` (keeping privacy posture tight).
- **Possible answers:** **(A)** Timer + prompt only (zero new permission, simplest privacy) · **(B)** Opt-in local-only recording & immediate playback (auto-delete option).
- **Recommendation (`RECOMMENDATION`):** Start with **Option A**; add **Option B** only if learners validate wanting playback (`PH-05`).
- **Consequences:** Affects privacy surface, manifest permissions, and Android audio testing.
- **User approval required:** Yes (before adding any permission).

---

## Summary: Blocking Decisions Before Phase 2

Please reply with your choices for **`OD-01` through `OD-07`** (and optionally `OD-08`–`OD-11`). No Phase 2 design, pruning, bug-fixing, or coding work will begin until you confirm.
