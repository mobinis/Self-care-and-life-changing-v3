# Cairn — Android and Web Architecture

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY** (zero code changed).  
**Depends Directly On:** **`OPEN DECISION OD-05`** (*official role of the React Web app*) — **`USER APPROVAL REQUIRED`**.

---

## 1. Independent Inspection of Both Platforms (`VERIFIED FACT`)

| Dimension | Native Android (`native/`) | Web Companion (`src/`) |
|---|---|---|
| **Codebase Size** | `182` main `.kt` files / `176,629` LOC | `51` TS/TSX files / `30,565` LOC (`38` non-test / `28,452` + `13` test / `2,113`) |
| **Stack** | Kotlin `2.0.21`, Jetpack Compose, Material 3, Room v5, DataStore, WorkManager | React, TypeScript, Vite, Tailwind CSS |
| **Persistence** | Room v5 (13 entities) + `AndroidKeystoreJournalCipher` + encrypted `.scb` backups + Direct Boot alarm store | **Plaintext `localStorage`** across `5+` keys (`cairn_unified_state_v28`, `cairn_toolkit_matrix_v1`, `cairn_toolkit_decision_v1`, `SOUND_PREF_KEY`, `cairn_ai_hub_v3`) |
| **Alarms & Background** | Real `AlarmManager`, `AlarmRingingService`, `HardAlarmActivity`, `BootReceiver`, `AlarmWatchdogWorker`, Home Widget | **No OS alarm engine** — browser tabs sleep/close; current `"Alarms"` UI creates false expectations |
| **Security & Privacy** | `allowBackup="false"`, `usesCleartextTraffic="false"`, zero WebView, PIN/Biometric lock, optional `FLAG_SECURE` | Exposed to browser XSS/shared device storage; zero encryption at rest |
| **Unique Strengths Today** | Real alarms, encryption, `.scb`, widget, `LIFE_ATLAS`, `Fieldbook` | **`src/data/lifeSkillsPlaybook.ts` (16 real scripts!)**, `CommandPalette.tsx` (`⌘K`), fast `npm test` (`64/64 PASS`) |
| **Visual Palette** | Warm Organic Editorial (`#F7F4EC`, `#302F29`, `#A5583E`, `#1D1B18` dark) | Stale Ink & Ember (`#f6f5f2`, `#111111`, `#e4572e`, `Plus Jakarta Sans`) |
| **Current Nav Bugs** | `"Reflect"` tab opens `INSIGHTS` (`AppShellChrome.kt:931-938`, **`P-02`**); `plugin://` regex bug (**`N-BUG-22`**) | Mobile bottom bar (`src/App.tsx:565-572`) **omits `Reflect`/Journal completely** |
| **Verified Test Baseline (Phase 0)** | **`BLOCKED`** locally (no JDK/SDK/emulator); Run `#13` **`FAILED`** `androidTest` compile | `64/64` pure TS engine tests **`VERIFIED`**; **0** Playwright E2E in CI |

---

## 2. Primary Platform vs Secondary Companion (`PROPOSED DESIGN`)

**`PROPOSED DESIGN`:** **Native Android is the primary product.** Why:
1. Only Android delivers **encrypted private journaling (`Keystore`)**, **reliable offline lockscreen alarms (`Direct Boot`)**, **encrypted `.scb` backups**, **biometric lock**, and **home-screen widget**.
2. `README.md` designates `native/` as the official project.

**Feature Parity Is NOT Automatically Desirable:** Duplicating every 10k-LOC engine twice in Kotlin + TypeScript already caused silent bug drift (`W-BUG-14`/`N-BUG-13`, `W-BUG-15`/`N-BUG-14`) and double maintenance.

### Capability Allocation Matrix

| Capability | Must Be Equivalent? | Native Android | Web Companion (If Active per `OD-05`) |
|---|---|---|---|
| **Core IA & Labels** (`Today`, `Learn`, `Journal`, `Progress`, `+`) | **YES** (if Web kept) | Full implementation | Exact same labels & mobile bottom nav |
| **Design Tokens** (`Warm Organic Editorial`) | **YES** (if Web kept) | Canonical `Color.kt` / `Type.kt` | Mirror exact hex/typography tokens |
| **16+ Playbook Scripts & Starter Path Text** | **YES** | Primary home (port from Web!) | Shared JSON content schema later |
| **SM-2 & Evidence Stage Rules** | **YES** | Single Kotlin engine | Mirror spec test vectors (JSON fixtures!) |
| **Encrypted Journal / PIN / Biometrics / `FLAG_SECURE`** | **NO — Android-only** | Full Keystore + Biometric | Honest notice: *"Browser uses unencrypted local storage"* |
| **Direct Boot Lockscreen Alarms & OEM Health Check** | **NO — Android-only** | Full `alarms/` stack | Replace hard-alarm controls with *"In-tab visual cues only — Android required for real alarms"* |
| **Home Screen Widget** | **NO — Android-only** | `SelfCareHeroWidgetProvider` | N/A |
| **Keyboard `⌘K` Command Palette & Desktop 2-Col Reading** | **NO — Web-enhanced** | Mobile `Search` modal | Keep `⌘K` + calm desktop reading width |
| **Backup Format** | **Partial** | `.scb` encrypted + JSON | JSON export/import only (or WebCrypto `.scb` only if explicitly justified) |
| **Plugins IDE / AI Swarm (`OD-02`/`OD-03`)** | **NO — Deferred** | Pending owner decision | Do not mirror complex harness in browser |

---

## 3. Data Consistency & Future Sync Architecture (Offline-First!)

**Current Reality (`VERIFIED FACT`):** Zero backend, zero accounts, zero cross-device sync exist today.

**If Sync Is Ever Added Later (Strictly Optional — NOT MVP):**
1. **Manual Portable File Transfer (Recommended Interim — Zero Server Cost):** Standardized versioned JSON schema (`schemaVersion`, `exportedAt`, entity arrays with stable UUIDs, `ignoreUnknownKeys = true`) so users can optionally move backups between devices with **zero cloud accounts**.
2. **If Live Cloud Sync Is Ever Requested:**
   - **Offline-first local write** always succeeds immediately; sync queue runs opportunistically in background.
   - **Sync unit:** Per-entity (`id`, `updatedAtMs`, `deletedAtMs` tombstone), **never** overwriting the entire `state_vault.fullStateJson` blob!
   - **Conflict resolution:**
     - `JournalEntry`: keep **both** versions (`Conflict copy`) rather than silently overwriting someone's private writing!
     - `ProgressEvidence` / `PracticeSession` / `ApplicationAttempt`: **append-only union by ID** (zero lost effort!).
     - `UserPreferences` / `Habit`: last-write-wins using explicit logical/server timestamp.
     - `ESSENTIAL_ALARM`: device-local by default unless user explicitly opts into alarm sync (prevents silent double-ringing or wrong timezone firing!).
   - **Failure behavior:** Auth expired / network offline / server 5xx keeps local data 100% usable with a quiet *"Sync paused — saved locally on this device"* status. Never block saving or reading!
   - **Privacy/Auth:** End-to-end encryption (user passphrase / device key) before any private journal leaves the device — **no plaintext journals on servers**.

---

## 4. Honest Consequences of Pausing vs Retaining Web (`OPEN DECISION OD-05`)

We do **not** recommend pausing or removing Web without stating both sides clearly:

| Option (`OD-05`) | User Consequences | Technical Consequences |
|---|---|---|
| **Option A — Retain as Thin Synced Companion/Prototype** | Users on desktop/iOS can browse lessons, scripts, and prototypes without Android; must tolerate plaintext `localStorage` & no real alarms | Moderate cost: align `src/index.css`, fix mobile `Reflect`, sync JSON content vectors, add Playwright smoke E2E in CI |
| **Option B — Pause / Freeze Web After Porting Playbooks** | Desktop/iOS users lose live web preview until revisit; Android gets 100% focus | **Fastest reliability gain:** stops double-fixing bugs across Kotlin & TS; eliminates `30.5k` LOC active maintenance drift |
| **Option C — Full Cross-Platform Product + Sync** | Best multi-device convenience | **Major scope jump:** requires backend/auth/E2E encryption/conflict handling before core single-device Android product is even validated! |

**`RECOMMENDATION`:** Port the 16 Playbook Scripts + shared content JSON structure to Native first, fix Web's honest alarm/privacy labels, and pause *new* Web-only feature divergence until **`OD-05`** is decided.
