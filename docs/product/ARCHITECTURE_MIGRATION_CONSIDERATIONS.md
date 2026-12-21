# Cairn — Architecture Migration Considerations

**Document Status:** **`PROVISIONAL` — DESIGN & SPECIFICATION ONLY** (zero code changed).  
**Core Engineering Rule:** **Do NOT attempt a big-bang rewrite.** Phase 0 proved Cairn currently has **no local JDK/emulator**, **no `.git`**, **failing CI Run `#13` (`androidTest` compile)**, **`86` source-read JVM tests**, and **`0` UI-driven process-death tests**. Stabilize the real safety net *before* restructuring large modules.

---

## 1. Existing vs Proposed Technical Comparison

| Area | Existing Implementation (`VERIFIED FACT`) | Proposed Design (`PROVISIONAL`) | Reason | Dependencies | Risk | Migration Consideration |
|---|---|---|---|---|---|---|
| **Bottom Navigation & `Reflect` Tab** | `AppShellChrome.kt:931-938` routes `"Reflect"` → `INSIGHTS` (**`P-02`**); `TodayNavigationEngine.kt` lacks `REFLECT`; Web omits mobile Reflect (`src/App.tsx:565-572`) | 4 honest tabs (`Today`, `Learn`, `Journal`, `Progress`) + `+` | Fixes broken trust on core pillar | `AppShellChrome`, `TodayNavigationEngine`, `MainActivity`, `CairnEndToEndJourneysInstrumentationTest.kt:54-55` | Low | Update code + test **together**! Add legacy aliases for old route extras |
| **`Today` Screen** | `TodayScreen.kt` (`3,881` LOC), 4 sub-tabs, streak/Lv/coins HUDs | Calm single flow (Hero + Essentials + ≤3 Recall + Day Slot + Evening Cue) | Cuts Day-1 overwhelm | `SanctuaryViewModel`, `TodayModals`, `Plugins` host slots | Medium | Split vertically into focused composables (`<= 500` LOC each) only after characterizing behavior |
| **`Growth` 14-Hub Cockpit** | `GrowthScreen.kt` (`5,584` LOC) + 9 companion files (~19k LOC), 14 `GrowthHub`s | `Learn` (Paths/Library/Skill Tree) + `Progress` (Skills/Schedule/Insights) | Eliminates fragmentation & jargon | `SanctuaryViewModel`, `MindMapSection`, `FieldbookSection` (`OD-10`), `LifeSystemEngine` | High | Re-home UI tabs **before** touching underlying data tables; zero destructive DB change |
| **Learning Seed Content** | `SeedDataFactory` ships fake `BigBuckBunny.mp4` (`L970-978`), `Faith`/`Namaz`/`Quran`/`Martial arts`/`PCT Hike`, `0` English/posture paths | Neutral defaults + opt-in packs (`OD-01`) + honest video link slots (`OD-04`) + 16 ported Playbook scripts + 1 starter path (`OD-06`) | Fixes **`P-01`** trust collapse & alienation | Existing unit/instrumentation tests referencing seed IDs (`"faith"`, `"f1"`, `"m2"`) | Low-Med | Update tests explicitly to test neutral seeds + opt-in pack activation; **never delete tests!** |
| **State Management & Monolithic VM** | `SanctuaryViewModel.kt` (`4,680` LOC) + 11 extension files (`13,834` LOC total), single giant `StateFlow<AppState>` | Scoped slice ViewModels (`Today`, `Learn`, `Journal`, `Progress`, `Reminders`) reading narrow repository flows | Better recomposition perf, testability, maintainability | `SanctuaryRepository`, `MainActivity`, all screens | High | **Incremental only:** extract 1 slice at a time while keeping facade compatible |
| **Dual Persistence Truth** | `Entities.kt:145-151` `state_vault.fullStateJson` + 12 normalized Room tables + `companion_stores` JSON blobs | Per-slice authoritative Room tables; `fullStateJson` only for export/compat snapshot | Eliminates sync drift & silent stale reads | `AppDatabase` (v5), `SanctuaryDao` (`74` funcs), `BackupEngine` | High | Keep Room **v5 untouched** until additive `v5→v6` tables (`learning_paths`, `evidence_events`) are tested with real migration fixtures |
| **SM-2 Recall Engine** | `Sm2SpacedRepetitionEngine.kt` exports **2** objects (`SM2Algorithm` & `SpacedRepetitionEngine`) | Single canonical SM-2 API with shared JSON test vectors (for Web if kept) | Prevents divergent clamping bugs (`N-BUG-13`/`W-BUG-14`) | `ThingsLearned`, `Recall`, tests | Low | Keep thin deprecated wrapper briefly during migration |
| **Duplicated Modals** | `BreathPacerModal` vs `BreathPacerDialog`; `UniversalQuickAddDialog` vs `TodayQuickAddDialog`; 4 AI UIs | 1 `CalmReset` sheet, 1 `QuickCapture` sheet, 1 optional `PracticeCoach` (`OD-03`) | Fixes inconsistent UX & double bug-fixing | `GlobalModals.kt`, `TodayModals.kt`, `TodayScreen.kt` | Low | Switch call sites cleanly one modal at a time |
| **Alarms & Receivers (`alarms/`)** | `12` files / `6,591` LOC; **9 bare empty `catch` blocks** (`AlarmKlaxonPlayer`: 7, `AlarmRingingService`: 1, `BootReceiver`: 1) | **PRESERVE architecture**; log/surface swallowed exceptions; verify `USE_EXACT_ALARM` (`OD-07`) | Reliability & silent-failure prevention | `DeviceProtectedAlarmStore`, `AndroidManifest.xml` (protected invariant!) | Medium | Never alter Direct Boot invariants blindly; add real instrumentation tests |
| **Consumer `SelfTestSection`** | **`5,394` LOC** across 4 files surfaced in consumer `SettingsScreen` | Gate behind `BuildConfig.DEBUG` / dev tap; **keep `AlarmHealthCheckSection` visible!** | Removes confusing QA UI from users | `SettingsScreen`, `MainActivity` | Low | Verify release APK excludes debug menu without breaking Alarm Health Check |
| **Time Blocking (`10,097` LOC UI)** | 6 `TimeBlocking*.kt` files + almanac/analytics engines | Simple day timeline default + optional `"Calendar View"` toggle (`OD-09`) | Protects beginners while preserving power planning | `TimeBlockLifecycleEngine`, `TimeBlockEntity`, alarms | Low (if toggled) / Med (if pruned) | Toggle first — **do not delete** until `OD-09` approved |
| **`plugins/` IDE (`17,260` LOC)** | `13` files, **`25` external importers** (incl. `Theme.kt`, `ThemePresets.kt`!), `N-BUG-22` breaks `plugin://` | Isolated/quarantined **only if `OD-02` approves** | Biggest scope inversion & maintenance drag | `25` external files, `MainActivity`, `.scb` backup JSON | **HIGH** | Step 1: extract Theme types out of `plugins/`. Step 2: remove screen slots. Step 3: verify `.scb` `ignoreUnknownKeys=true`. Step 4: archive |
| **AI Harness / Swarm / MCP / OAuth** | `domain/harness/` (`3,024` LOC, `9` ext imports); broader AI (`20` ext imports); `AndroidManifest:49` `cairn://` + `MainActivity:126,160` | Isolated optional coach **only if `OD-03` approves** | Cuts attack surface (`cairn://auth/callback`) & complexity | `MainActivity`, `AndroidManifest.xml`, `SanctuaryViewModelAgentHarness`, `LocalCrashReporter` | **Med-High** | Audit every caller & keep `ignoreUnknownKeys=true` for old backups |
| **Web Companion (`src/`)** | `51` files / `30,565` LOC, divergent palette/fonts, plaintext `localStorage` (5+ keys), fake alarms, 16 Playbooks | Role determined by **`OD-05`** (port Playbooks to Native either way!) | Stops dual-engine drift & false alarm promises | `src/index.css`, `src/App.tsx`, `src/data/lifeSkillsPlaybook.ts`, `AppStore.tsx` | Low-Med | Port `lifeSkillsPlaybook.ts` first (high value, zero risk!) |

---

## 2. Components Worth Preserving As-Is (High Value!)

- `AndroidKeystoreJournalCipher.kt` & encrypted `.scb` backup engine (fail-closed privacy!)
- `DeviceProtectedAlarmStore.kt`, `BootReceiver.kt`, `AlarmRingingService.kt`, `HardAlarmActivity.kt`, `AlarmWatchdogWorker.kt`, `AlarmHealthCheckSection.kt`, `OemBatteryGuide` (Direct Boot alarm reliability — just harden the 9 bare empty catches!)
- `LifeSystem` / `LifeSystemEngine` (`minimum` / `standard` / `stretch` + context fallbacks!)
- `src/data/lifeSkillsPlaybook.ts` (16 humane real-life scripts — port to Native!)
- `Color.kt` Warm Organic Editorial palette & `Type.kt` bundled offline fonts (just rename `CairnPillarFaith` later!)
- Zero WebView, `allowBackup="false"`, `usesCleartextTraffic="false"`, zero `runBlocking`, zero `fallbackToDestructiveMigration`, zero `allowMainThreadQueries`.

---

## 3. Performance, Security & Testing Risks to Address Before Restructuring

1. **Performance:** Single giant `StateFlow<AppState>` triggers wide recompositions; monolithic screens (`5,584` / `3,881` / `3,413` / `3,289` LOC) slow compilation and invite bugs. Measure real frame drops on emulator before tuning blindly.
2. **Security:**
   - `AndroidManifest.xml:49` browsable `cairn://auth/callback` (remove if `OD-03` drops OAuth).
   - `MainActivity.kt:171,175,400` `N-BUG-22` deep-link mismatch (fix or remove dead branch per `OD-02`).
   - `AndroidManifest.xml:8` `USE_EXACT_ALARM` Play Store compliance (`OD-07`).
   - Web plaintext `localStorage` across 5+ keys (`OD-05`).
   - Strict `https://` validation for any external/user-pasted video URLs (zero WebView!).
3. **Code Hygiene Debt (Phase 0 `VERIFIED`):**
   - `11` empty `catch` blocks (`9` bare in `alarms/`).
   - `111` `.first(...)`/`.last(...)` calls in production Kotlin (review for empty-list safety!).
4. **Testing Gate Prerequisite (Phase 0 `VERIFIED`):**
   - **Never start large refactors** while CI Run `#13` is failing `:app:compileDebugAndroidTestKotlin`, **0** UI-driven process-death tests exist, and `86/1,034` JVM tests read raw source text!

---

## 4. Recommended Phased Transition Order (Zero Big-Bang Rewrites!)

```mermaid
flowchart LR
    S0["Gate 0: Approve OD-01..OD-07"] --> S1["Stage 1: Real CI Green\nCompile N-BUG-19..21 · Process-death tests · Remove silent skips"]
    S1 --> S2["Stage 2: Trust & Nav Fixes\nFix P-02 Reflect tab · Replace BigBuckBunny · Port 16 Playbooks · Neutral seeds + packs"]
    S2 --> S3["Stage 3: Calm Shell & Consolidation\n4-tab UI · Merge duplicate modals · Single Practice Player · Debug-gate SelfTest"]
    S3 --> S4["Stage 4: Approved Pruning\nDecouple Theme from plugins/ (OD-02) · Isolate AI Harness (OD-03) · Web sync/pause (OD-05)"]
    S4 --> S5["Stage 5: Focused Depth\nAuthor 1 complete starter path (OD-06) · Real API 34+ ATF & usability tests"]
```

**Why this order is safest:**
- Every stage ships verifiable user value and shrinks risk **before** touching high-coupling code (`plugins/` `25` importers, `SanctuaryViewModel` `13.8k` LOC, Room v5).
- Zero irreversible deletions occur before `OD-01`–`OD-07` approval and green real-emulator CI verification.
