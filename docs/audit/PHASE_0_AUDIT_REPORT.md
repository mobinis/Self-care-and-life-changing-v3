# Cairn — Phase 0 Repository Audit, Context-Recovery Design & Rebuild Readiness

**Date:** 2026-12-25  
**Phase:** Phase 0 — Read-only audit (report package authorized by owner on 2026-12-25)  
**Baseline branch / HEAD:** `main` / `8ffce93ef86aa34bcb112d8f73ca6d3e448e9083`  
**Remote:** `https://github.com/mobinis/Self-care-and-life-changing-v3.git` (`origin/main` matches local HEAD at audit time)  
**Working tree before this report:** clean (`git status --porcelain` empty). Ignored local artifacts existed under `dist/`, `node_modules/`, `native/app/build/`, and Python caches; none were touched or deleted.

> **Phase 0 hard stop:** This report documents the audit and proposed recovery design. It does **not** create `docs/context/` files, implement product changes, delete the React/Vite preview, refactor code, or resolve open owner decisions. Implementation remains unauthorized until the Blueprint bundle and recovery system are established and tested.

---

## 0. Executive verdict

**Readiness: NOT READY for implementation or destructive cleanup.**

The repository contains a substantial native Android Kotlin/Jetpack Compose foundation, but:

1. The approved five-root navigation (`Today`, `Plan`, `Learn`, `Vault`, `You`) is not implemented end-to-end. `VaultHubScreen.kt` exists but is **not registered** in `MainActivity.kt` and has no `SanctuaryRoute` entry; the bottom bar has only four destinations.
2. The native CI lane is not green. Latest run `51778974974` on `8ffce93` fails the JVM unit/lint lane and the API 34 compatibility matrix. The JVM failure is a shared Robolectric SDK dependency/configuration failure, not independent app defects.
3. The data layer has **dual/triple sources of truth** (`state_vault.fullStateJson`, mirrored Room tables, and `companion_stores`). No owner-approved conflict precedence or golden real-device backup fixture is present.
4. The complete approved **CAIRN Blueprint Bundle** (including all visual prompts and screen contracts) is not available in this checkout as a single immutable package; repository specs are numerous but partly `PROPOSED`, stale, or contradictory. It must be supplied before implementation.
5. Browser preview data is stored in browser `localStorage` (`cairn_unified_state_v28`, legacy `v27`, corrupt backups). It cannot be inspected from this checkout and must be exported/verified before any preview removal.
6. No local JDK 17, Android SDK, `adb`, `android` CLI, or `/dev/kvm` is available. No Gradle, Robolectric, emulator, or device tests were rerun during this audit.
7. Existing user plugin data and unique preview content have no verified migration archive.

---

## Report 1 — Repository inventory and architecture

### 1.1 Current inventory

Tracked file counts by top-level directory (source-inspected via `git ls-files`):

| Area | Observed |
|---|---|
| `native/` | 458 tracked files; 247 main Kotlin files, 129 JVM unit-test Kotlin files, 15 `androidTest` Kotlin files |
| `docs/` | 153 tracked files across design, engineering, governance, implementation, product, quality, redesign and `docs/site` |
| `src/` | 109 tracked Web/TypeScript/TSX source and test files |
| `scripts/` | 28 files (quality, QA, static checks, Web test runner) |
| `.github/` | 9 files (4 workflows, 2 local actions, 2 scripts, PR template) |
| `.agents/` | 21 tracked skill/license files |
| Root source/config | `AGENTS.md`, `README.md`, `bun.lock`, `index.html`, `metadata.json`, `package.json`, `tsconfig.json`, `vite.config.ts`, `walkthrough.md`, `.gitignore` |
| `AI_SESSION_LOGS/` | 2 historical session notes |
| Tests by annotation | 1,353 `@Test` annotations by source grep (not executed-test evidence) |

Ignored and untracked-local artifacts observed but not modified: `dist/` (generated web bundle), `node_modules/`, `native/app/build/`, Python `__pycache__/` directories.

### 1.2 Native Android architecture

Source-inspected in `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `native/settings.gradle.kts`, `AndroidManifest.xml`, `AppDatabase.kt`, `MainActivity.kt` and package directories:

- **Identity:** applicationId `io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, version `3.6.0` / code `37`.
- **Toolchain:** AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, minSdk `26`, compile/targetSdk `36`, JDK 17.
- **UI:** Jetpack Compose / Material 3; Navigation Compose `2.8.4`.
- **Persistence/security stack:** Room `2.6.1` schema v5, DataStore Preferences, WorkManager `2.10.0`, Android Keystore AES-GCM, biometrics, PIN, Direct Boot alarm storage, `.scb` backup, R8 release shrinking.
- **Package layering:** flat single `:app` module; no Gradle `:core:*` / `:feature:*` modules despite the Phase 2.5 target architecture.
  - `data/` — 9 files (Room DB/DAO/entities, repository, DataStore, Keystore cipher, SAF/share, drift diagnostics).
  - `domain/` — 101 files (planning, time blocking, growth/whole-life, learning/English/Personal Development, Money/Venture, alarms, backup/security, AI/harness/MCP, plugins, `.clx`, etc.).
  - `ui/` — 108 files including `MainActivity` shell support, one large `SanctuaryViewModel.kt` plus 17+ feature extensions, screens, modals, design components and theme.
  - `alarms/` — 12 files (scheduler, receivers, Direct Boot store, foreground ringing service, workers, health checks).
  - `plugins/` — 13 files; plugin host/UI/theme coupling also spans `ui/` and `domain/`.
  - `importexport/` — `BackupSafManager.kt`.
  - `widget/` — widget provider.
- **Route/shell ownership:** `MainActivity.kt` owns `Scaffold`, `NavHost`, overlay state, back handling, deep links and Quick Add visibility. `SanctuaryViewModel.kt` and extensions coordinate many domain fields; several screens directly collect `appState`, `prefs` and lock state.

**Assessment:** Strong functional foundation, but a large, tightly coupled monolith. The target single-truth normalized repository and per-feature ViewModel architecture in `docs/product/phase_2_5/ANDROID_TARGET_ARCHITECTURE.md` is `PROPOSED`, not implemented.

### 1.3 Build / deployment / dependency map

- **Native CI workflows:** `.github/workflows/native.yml` (debug/release APK, identity checks, unit tests, lint, instrumentation compilation, release signing) and `.github/workflows/cairn-qa-emulator.yml` (static QA, API 31 emulator instrumentation/exploration, API 34/35 matrix, HTML QA bundle and issue sync).
- **Repository checks:** `.github/workflows/repo-checks.yml` runs Node/Bun Web lint/tests/build plus Kotlin syntax, static quality and QA self-tests.
- **Static docs site deployment:** `.github/workflows/pages.yml` deploys `docs/site/` to GitHub Pages when `docs/site/**` or the workflow changes. `docs/site/` is a zero-dependency static site (HTML/CSS/JS + 4 images), **not** the React preview, though its copy currently advertises a “mirrored web companion.”
- **QA Lab deployment:** `cairn-qa-emulator.yml` also copies `docs/site/` and deploys the QA Lab bundle to GitHub Pages.
- **Preview coupling:** `src/`, `package.json`, `bun.lock`, Vite/TS config, `.github/actions/setup-cairn-bun`, the Web steps in `repo-checks.yml` and `cairn-qa-emulator.yml`, QA Web test runner/inventory assumptions, and `AGENTS.md`/README/site copy all reference the React preview.
- **Gradle dependency versions:** see `native/gradle/libs.versions.toml` (AGP/Kotlin/KSP, Compose BOM, Material3, Room, DataStore, WorkManager, Robolectric `4.14.1`, SDK 34 android-all artifact `14-robolectric-10818077-i7`).

### 1.4 Documentation/source contradictions

| Conflict | Evidence |
|---|---|
| Governance says Vault + five destinations implemented; source has four tabs and no Vault route | `docs/governance/CURRENT_PROJECT_STATE.md` lines 14, 26 vs `SanctuaryViewModel.kt:194-209`, `AppShellChrome.kt:956-1035`, `MainActivity.kt:770-841` |
| Agent guidance says keep `src/` as lightweight companion; owner direction says preview is to be removed | `AGENTS.md` §7 vs current owner directive |
| Target architecture doc discusses a frozen/optional web authoring companion | `docs/product/phase_2_5/ANDROID_TARGET_ARCHITECTURE.md:17-25` vs current removal direction |
| Static site advertises a mirrored web companion | `docs/site/index.html:406-449` vs removal direction |
| Metadata still names the product BloomQuest | `metadata.json:2-3` |
| Older docs claim verified/completed states while CI currently fails | `docs/governance/CURRENT_PROJECT_STATE.md` historical runs; current GitHub Actions below |
| Curriculum/catalog presence is treated as coverage in places | `WholeLifeDomainCatalog.kt:59-66`; `docs/product/integration_v4/CURRICULUM_AND_CONTENT_GAP_REGISTER.md` |
| Existing docs call `VaultHubScreen` active while source does not route to it | `VaultHubScreen.kt:48-64`; `MainActivity.kt` imports/routes |

---

## Report 2 — Product and feature audit

### 2.1 Root navigation and reachability

- `SanctuaryRoute` (`ui/SanctuaryViewModel.kt:194-209`) has 15 routes: TODAY, PLAN, TIME_BLOCK, LEARN, YOU, GROWTH, INSIGHTS, REFLECT, URGE, SETTINGS, REMINDERS, PLUGINS, PLUGIN_EDITOR, PLUGIN_DETAIL. **No VAULT.**
- `SanctuaryBottomBar` (`AppShellChrome.kt:956-1035`) has four tabs: Today, Plan, Learn, You.
- `MainActivity.kt:770-841` registers Today, Plan, Learn, You screens. `VaultHubScreen.kt` exists and is composed for five Vault sections (Journal, Notes/Knowledge, Life Records, Mind Map, Saved Resources) but has no route/nav destination. **Confirmed P0 visual/navigation defect.**
- `GrowthHub` (`SanctuaryViewModel.kt:211-225`) has 14 hubs (Domains, Life Systems, Things I Learned, Roadmap, Mind Map, Body/Calisthenics, Transformation, Progression Lab, Feynman Recall, Library, Explorations, Compounding, Franklin Virtues, Life Atlas) nested under Growth/legacy routes. This conflicts with the simplified five-root hierarchy until remapped.
- `Quick Add` FAB visibility is intentionally gated (`MainActivity.kt:685-700`): hidden on `TIME_BLOCK`, `PLUGIN_EDITOR`, `PLUGIN_DETAIL`, `GROWTH`, and full-screen overlays. “Global Capture accessible throughout” needs a defined product interaction standard and test coverage; current FAB is not universal.
- Deep links use `cairn://auth/callback` and `extra_open_route`/`extra_open_hub`; navigation history resolution runs through `TodayNavigationEngine`. Any re-rooting must preserve back-stack behavior and shortcuts (`res/xml/shortcuts.xml`).

### 2.2 Screen-by-screen inventory (source-level)

| Screen / entry | File(s) | Evidence / current status |
|---|---|---|
| Today | `ui/screens/TodayScreen.kt`, `TodayModals.kt` | Real daily workflow surface: routines, habits, energy modes, blocks, reminders, journal summary, Quick Add entry; very large local state surface. Runtime quality NOT visually verified here. |
| Plan | `ui/screens/PlanHubScreen.kt`, `PlanSectionViews.kt` | Goals, tasks, routines, reviews and workspace snapshot; separate Time Blocking route below. |
| Time Blocking | `ui/screens/TimeBlockingScreen.kt` and 6 `TimeBlocking*` view files | Detailed scheduling/timer/wave/dial/almanac UI; dense legacy surface requiring consolidation assessment. |
| Learn | `ui/screens/LearnHubScreen.kt`, `LearnSectionViews.kt` | Saved work progress, Personal Development/Psychology, categories, practice/retention, library/discovery; links to English, Personal Dev, Money, `.clx`. |
| Vault (exists, unreachable) | `ui/screens/VaultHubScreen.kt`, `VaultSectionViews.kt` | Five personal-information sections, privacy lock behavior; **not registered in shell navigation**. |
| You | `ui/screens/YouHubScreen.kt`, `YouSectionViews.kt` | Profile/preferences, personal development, Money/Venture entry points, body practices, settings. |
| Growth | `ui/screens/GrowthScreen.kt`, `GrowthNavigationHeader.kt`, `GrowthHubBodyAndMindMap.kt`, `GrowthVirtuesAndModals.kt`, `*Section.kt` | 14 hub bodies; substantial feature breadth, but nested navigation diverges from target five-root structure. |
| Reflect | `ui/screens/ReflectScreen.kt` | Journal/reflection workflow; overlaps journal records owned across AppState/`journal_entries`/companion store. |
| Urge Surfing | `ui/screens/UrgeSurfingScreen.kt` | Dedicated urge workflow and breath/support actions. |
| Reminders | `ui/screens/RemindersScreen.kt`, `AlarmHealthCheckSection.kt` + `alarms/` | Real native reminders/alarms; device/alarm runtime not verified in this audit. |
| Settings | `ui/screens/SettingsScreen.kt` + `ThemeAndSafeguardsPanels.kt` | Preferences, lock/security, appearance, integrations; compare with You workspace to eliminate duplicate ownership. |
| Plugins / editor / plugin detail | `ui/screens/PluginsScreens.kt`, `PluginVisualEditorScreen.kt`, `PluginWorkspaceV2Screens.kt`, `PluginEditorDialogs.kt` | Existing platform and visual editor; candidate for replacement/deferral after user-data export per owner direction. |
| AI command center | `ui/screens/AiCommandCenterScreen.kt`, `ManualAiHandoffContent.kt`, domain AI/harness | Existing AI/harness/MCP infrastructure; evaluate capability/privacy and replace/defer non-approved surfaces. |
| Insights | `ui/screens/InsightsScreen.kt` | Insights/review surface; also reachable through header/More menu, not a root tab. |
| English Practice Studio | `ui/screens/EnglishPracticeStudio*.kt`, `EnglishFlagshipCurriculumCatalog.kt`, `EnglishPracticeStudioEngine.kt` | Flagship curriculum, lessons, exercises, scenarios, practice; intended to be integrated into Learn. |
| Personal Development | `ui/screens/PersonalDevelopment*.kt`, `PersonalDevelopment*Catalog.kt`, `PersonalDevelopment*.kt` | Six-domain ecosystem/practice material; intended inside Learn, not a separate primary destination. |
| Money & Venture | `ui/screens/MoneyPillar*.kt`, `MoneyPillarEngine.kt`, `MoneyPillarModels.kt`, `MoneyPillarCurriculumCatalog.kt`, `SanctuaryViewModelMoney.kt` | Substantial multi-currency account/transaction/venture/evidence workflow. **INTEGRATE, not blindly rebuild.** |
| Whole-life domains | `WholeLifeDomainsSection.kt`, `WholeLifeDomainCatalog.kt`, `WholeLifeDomainEngine.kt` | 16-domain catalog with lessons/competencies/exercises. **Presence is not proof of full curriculum coverage**; gap register is the reference. |
| Fieldbook | `FieldbookSection.kt`, `FieldbookModals.kt`, `FieldbookEngine.kt`, `FieldbookModels.kt`, `SanctuaryViewModelFieldbook.kt` | Guides, rehearsal, stamps/collections/use logs. Candidate to merge into Vault Playbooks. |
| Life Atlas | `LifeAtlasSection.kt`, `LifeAtlasWorkspaceModals.kt`, `LifeAtlasCatalog.kt`, `LifeAtlasModels.kt`, `LifeAtlasEngine.kt`, `SanctuaryViewModelLifeAtlas.kt` | 12 life realms / 120 blueprints per catalog contract. Candidate to merge into Vault Life Ledger. |
| Mind Map / Feynman / Skill workspace | `MindMapSection.kt`, `FeynmanRecallSection.kt`, `SkillWorkspaceAndLedgerViews.kt`, related engines | Existing knowledge structure and recall; preserve relationships and IDs on consolidation. |
| Global Search | `ui/screens/GlobalSearchOverlay.kt`, `GlobalSearchEngine.kt` | Search overlay with lock-state handling; must respect privacy boundaries across future Vault merge. |
| `.clx` learning | `ui/screens/ClxLearningSection.kt`, `domain/ClxLearningEngine.kt`, `SanctuaryViewModelClx.kt` | Package/manifest/unit/exercise/progress/import-diff model present with size/ID/version validation; audit archive safety and real import/export flow. |
| `.cxext` / plugin platform | `plugins/*.kt`, `SanctuaryViewModelCxext.kt`, `PluginPlatformV2*` | Replacement/deferral candidate; archive user data first. |
| Capture / import-export | `UniversalResourceCaptureDialog.kt`, `SanctuaryQuickAddFab` in `AppShellChrome.kt:1038`, `importexport/BackupSafManager.kt`, share/manifest filters | Global FAB is route/overlay-gated; resource capture, share intent and `.scb` backup flows exist. Must verify actual capture/export/import journeys. |
| Widgets / shortcuts | `widget/SelfCareHeroWidgetProvider.kt`, `res/xml/shortcuts.xml`, `self_care_widget_info.xml` | Existing widget and launcher shortcuts; retain and test after navigation changes. |

### 2.3 Feature-quality disposition summary

- **Retain/repair:** native shell, Room/DataStore/security/alarm infrastructure, Today/Plan/Learn/You loops, English, Personal Development, Money/Venture, `.clx` candidate, Fieldbook, Life Atlas, recall/wisdom, capture and backup.
- **Integrate into approved roots:** Money/Venture under Vault (or approved location), English/Personal Development/`.clx` under Learn, Fieldbook/Life Atlas into merged Vault, legacy Growth hubs mapped to canonical owners.
- **Replace/defer after migration:** broad visitor/developer plugin IDE/visual builder and non-approved AI harness/MCP/swarm/OAuth surfaces unless the approved Blueprint requires them.
- **Remove eventually:** React/Vite preview after extracting browser data and unique content (`lifeSkillsPlaybook.ts` is called out by existing docs as content to port/verify).
- **Defer:** voice recording/DSP/STT until approved acceptance scope and device feasibility are established; do not add `RECORD_AUDIO` or claim voice exists from catalog/TTS-only code.
- **Investigate:** seed/media content status (old docs mention sample MP4/YouTube URLs; current governance claims placeholders were applied), curriculum completeness vs 16-domain catalog, and whether `docs/site` should be kept/rewritten/retired.

### 2.4 UI/UX findings (evidence-based, source-level)

1. **P0 navigation:** missing Vault tab/route; `VaultHubScreen` unreachable.
2. **Nested navigation:** 14 GrowthHub destinations plus separate Reflect/Insights/Settings/Reminders/Plugins routes create ambiguous ownership and long paths; the approved contracts expect five calm roots.
3. **Screen density/modularity:** `TodayScreen.kt`, `TimeBlocking*`, `GrowthScreen.kt` and global overlay dispatch in `MainActivity.kt` are large; high risk of Hidden actions, duplicated settings and inconsistent empty/error/loading states. No runtime verification was claimed.
4. **Global capture:** not available on several routes/overlays; verify what “throughout” means and provide an equivalent if FAB is hidden.
5. **Accessibility/visual:** Robolectric/Compose semantics and instrumentation exist; real TalkBack, 2× font, dark/light, narrow (320–360dp) and landscape visual inspection needs live emulator/device. API 31 instrumentation passed current CI; API 34 matrix failed.
6. **Feature discoverability:** Money, English, Personal Development, `.clx`, Fieldbook, Life Atlas and AI are implemented but mostly nested under Growth/legacy routes; the five-root redesign must expose them coherently without duplicating screens.

---

## Report 3 — Data preservation and migration

### 3.1 Version and store facts

- **Room schema version = 5** (`data/AppDatabase.kt:11-28`); migrations 1→2 through 4→5 are registered (`AppDatabase.kt:39-94`). Schemas 2–5 are tracked under `native/app/schemas/`.
- **Serialized AppState version = 23** (`domain/Models.kt:1570-1571`). This is the payload/backup migration version; it is unrelated to Room schema integer.
- **`state_vault`** (`data/Entities.kt:145-151`) holds `fullStateJson` (encrypted serialized AppState) plus `schemaVersion` and `updatedAtEpochMs`.
- **`SanctuaryRepository.kt:140-162`** decrypts/decodes `fullStateJson` to `VaultLoadState`. On `LockedOrCorrupt`, `mapVaultLoadStateToAppState` can fall back to `lastValidAppState ?: SeedDataFactory.createInitialState()` (lines 157-162). That risks silent seed use/masking corruption; the Phase 2.5 target requires fail-closed recovery UI. This is a concrete data-integrity/security concern.
- **`persistFullState()` (`SanctuaryRepository.kt:208+`)** migrates via `BackupEngine.migrateToLatest`, serializes/encrypts the full blob and writes mirrored normalized Room tables. Dual/multiple writes require deterministic conflict policy before any v6 migration.
- **Companion stores:** Room `companion_stores` (`Entities.kt:196-201`), keyed arbitrary JSON; used for journal hub, video progress and similar state. Must be enumerated before migration.
- **Settings DataStore:** `SettingsDataStore.kt` holds user preferences, PIN flags/hash format, lock settings, theme/profile and import timestamps. Some overlap AppState fields (e.g., dark mode, PIN/lock flags).
- **Journal tables:** `journal_entries` (`Entities.kt:117-129`), AppState `jr`, and companion `journal_hub_json` can all hold journal state; `AndroidKeystoreJournalCipher` encrypts at rest on Android.
- **Alarm data:** AppState reminders plus Room `alarm_reminders`, `alarm_instances`, `alarm_events`, Direct Boot snapshot/events and device-protected storage. Alarm behavior/distribution must be preserved separately from schema normalization.
- **Browser preview:** `src/store/AppStore.tsx:172` primary key `cairn_unified_state_v28`; line 628–629 reads v28 and falls back to legacy `cairn_unified_state_v27`; corrupt backups are preserved under `${STORAGE_KEY}_corrupt_backup_${Date.now()}` (lines 749–762); persistent writes at lines 793–815. `exportBackupJson` at line 3044 exports current JSON only—existing corrupt backups and other browser keys may not be included. Plaintext localStorage is outside Android Keystore protection.

### 3.2 Record families and preservation risks

| Family | Current storage owners | Duplicate/conflict risk | Preservation requirement |
|---|---|---|---|
| Profile / settings / security flags | AppState + DataStore | Duplicated name/theme/lock/PIN flags; conflict precedence undefined | Preserve all values; define canonical owner; exclude secrets from repo artifacts |
| Skill nodes / mind map / events / XP / coins / streak | AppState JSON; normalized SkillNode/XP tables; ecosystem feed | Dual-write drift; node IDs and relationships could diverge | Stable IDs, parent links, event history, sequence/date data; drift report first |
| Goals, tasks, routines, reviews, horizon | AppState fields; Room `future_plans`; related views | Different date/status/completion semantics and duplicates | Preserve IDs, dates, completion evidence, links, review history |
| Time blocks / timers / schedules | AppState `timeBlocks` and TimeBlocking state; Room `time_blocks`; companion state where applicable | Duplicate block state and timer snapshots | Preserve block IDs, linked entities, timer outcomes, category/energy metadata |
| Reminders / alarms | AppState `rm`/multi-day alarms; Room `alarm_reminders`/`alarm_instances`/`alarm_events`; Direct Boot files | Operational vs canonical duplication; alarm delivery audit history | Preserve IDs, schedules, status, audit events; device test reboot/snooze/DST/timezone |
| Journal / reflections | AppState `jr`; Room `journal_entries` (encrypted text); companion `journal_hub_json`; weekly reviews | Triple-source risk; sensitive; lock/gating | Encrypted export/backup; IDs/timestamps/mood/tags; strict privacy and no logs; fail-closed corrupt state |
| Learning courses / progress | AppState learning fields; `companion_stores`; `.clx` progress; English/Personal Dev state | Multiple progress models and curriculum IDs | Preserve lesson/unit IDs, completion, exercises, timestamps, SM-2 due data |
| Learned items / recall / Feynman / competence | `learned_items` mirror + AppState SM-2/attempts; skill mastery ledger | Multiple recall/SM-2 APIs and XP measures | Preserve due dates, interval/ease history, attempt evidence, linked concept IDs |
| Fieldbook / books / resources / explorations | AppState fieldbook guides/collections/use logs/preferences; book/video resources; companion playback progress | Merge target Vault; unique user edits/pins/cues | Export readable content and logs; verify links/pinned cues/collections |
| Life Atlas | AppState `lifeAtlasItems`/logs and related records | Merge target Vault; 120 blueprint templates vs user records | Preserve item state, cadence, logs, links, dates |
| Money / Venture | `AppState.moneyPillar` (`MoneyPillarModels.kt:6-13`) plus linked goals/tasks/time blocks | Single AppState field today, but consolidation to Vault can split ownership | Preserve currency codes/minor units, settled/expected status, evidence fields, lead/offer/delivery/content links |
| Contacts / People | `AppState.relationshipContacts`, `RelationshipEngine` links; LifeRealm people records | Compact CRM vs relationship link engine collision | Preserve names/contact history/notes with privacy separation; do not conflate relationship edges with contacts |
| Plugins / extensions / workspaces | plugin files/stores (`cairn_plugins_v1`/`v2` exclusions in backup rules), AppState plugin fields, web AppState plugins | Replacement/removal candidate; user-created data at risk | Enumerate installed/user data, export readable JSON/archive, verify before deletion |
| Raw media / imports / backups | SAF archives, restore points, `imported_media`, voice placeholders | Platform backup excludes these paths; loss outside owner-managed `.scb` | Inventory media references and archives; document secure user backup/restore |
| AI state / provider credentials | AppState history/settings? provider key vault; OAuth helper state | Secrets and personal context; harness replacement candidate | Never commit keys/tokens; inspect encrypted key storage; export only user-owned non-secret data; consent audits |

### 3.3 Migration / verification strategy (not executed)

1. **Inventory first:** dump counts, IDs and schema fields from every owner above using a read-only fixture; never use real journal/contact text in repo.
2. **Owner backup gate:** create an encrypted `.scb` backup and anonymized Room v5 fixture before any schema/DB change. Record checksum, schema version, app version, timestamp and restore test result.
3. **Duplicate truth diagnosis:** run existing read-only `VaultDriftDiagnostics.inspectReadOnly()` (in source at `data/VaultDriftDiagnostics.kt`, referenced by tests/docs) and archive its report; do not auto-repair during audit.
4. **Define canonical ownership + precedence** for each family (the current `TD-01` in docs recommends timestamp/non-empty merge; owner must approve a concrete policy).
5. **Make corrupt/locked state fail closed:** replace any path that silently seeds over corrupt data with explicit recovery UI offering `.scb` restore and diagnostic export; preserve raw DB/backup untouched.
6. **Staged migration with rollback:** snapshot `state_vault` read-only legacy data, add v6 schema/migration with `MigrationTestHelper`, verify every family count/ID/relation and meaningful fields; run restore + reopen + process-death tests.
7. **Browser-preview extraction:** owner exports v28, v27 if present, all `_corrupt_backup_*` and other Cairn keys from each browser/device; checksum, classify and map to native destinations; import into a test profile; compare; owner confirms before removal.
8. **Destructive gates:** only after verified export/migration, dependency scan, clean build and owner approval. Never delete preview or plugin files in Phase 0.

---

## Report 4 — Security, reliability, CI and defects

### 4.1 Security controls observed (source-inspected; not runtime-tested)

- `AndroidManifest.xml:19-31`: `allowBackup="false"`, `dataExtractionRules`, `fullBackupContent`, `networkSecurityConfig`, `usesCleartextTraffic="false"`.
- `AndroidManifest.xml:33-127`: launcher/`cairn://auth/callback`/SEND entry points; Direct Boot alarm activity/service/receivers; exported `BootReceiver`; widget provider. Exported components and permissions require change review.
- Backup exclusions: `res/xml/backup_rules.xml` and `data_extraction_rules.xml` exclude databases, shared prefs, DataStore, restore points, media, Direct Boot files, plugin dirs, icons and logs from cloud backup and device transfer.
- Network: `res/xml/network_security_config.xml` denies cleartext globally and allows loopback `127.0.0.1`, `10.0.2.2`, `localhost` only.
- Encryption: `AndroidKeystoreJournalCipher.kt:51-115` uses AES-GCM; on Android failure throws `SecurityException` rather than persisting plaintext. On host JVM without Keystore, encryption/decryption has a test pass-through path (lines 46–76) — do not confuse with device encryption.
- Journal screening: `ScreenSecurityEffect.kt` sets `FLAG_SECURE` while active; `VaultHubScreen.kt:92-93` enables it for Journal section when app lock enabled. Global search overlay has lock-state hardening references/docs; verify runtime.
- PIN/biometric/backup: `PinSecurityAndBackupEngine.kt`, `BiometricAuthHelper.kt`, `EncryptedBackupAndCopilotEngine.kt`, `BackupSafManager.kt`; not runtime-tested here.
- AI isolation claims in docs require actual payload inspection before trusting; browser preview has plaintext localStorage and must not be treated as security-equivalent.
- Source includes a host test pass-through and documented sensitive paths; do not commit keys, tokens, signing credentials, real journal content or private fixtures.

**Proven vs assumed:** Manifest/config/source protection mechanisms are proven by inspection. Hardware Keystore, PIN lockout, biometric flow, Direct Boot reboot/snooze, SAF backup/restore, `.scb` encryption, AI consent payloads, screen-capture blocking, process-death and OEM behavior are **assumed/unverified on this audit host**.

### 4.2 CI run baseline (queried from GitHub Actions during audit)

Current commit `8ffce93ef86aa34bcb112d8f73ca6d3e448e9083`:

| Workflow / run | Result | Details |
|---|---|---|
| `Repository Checks` #123 / run `51774259165` | **SUCCESS** | `verify-static-and-ts` and `verify-agent-skills` succeeded |
| `Cairn Visual QA Lab & Emulator CI` #86 / run `51774259091` (previous concurrent run) | **FAILURE** overall | API31 visual QA/chaos PASS; API31 emulator instrumentation **87/87 passed**; debug/instrumentation APK builds PASS; JVM/lint FAIL; publish/quality gate FAIL |
| `Cairn Visual QA Lab & Emulator CI` #87 / run `51778974974` | **FAILURE** overall | Debug/instrumentation APK PASS; API31 Visual QA/chaos PASS; API31 instrumentation PASS; API35 compatibility matrix PASS; **Android JVM Unit Tests, Coverage & Lint FAIL**; **API 34 / font 1.6 compatibility matrix FAIL**; Publish/quality gate FAIL; Pages QA deploy PASS |
| `Native Android APK` #146 / run `51774259161` | **FAILURE** | Instrumentation test compilation job PASS; `build-native-apk` FAIL; publish-release skipped |
| Historical older run `51769554042` (commit `36bc1a9`) | **FAILURE** | 6 API31 instrumentation failures, all `"Quick Add"` missing; JVM failures; fixed code later showed API31 pass in run #86/#87 |

**Investigated JVM root cause (run #86 log):** 217 tests failed with one shared error:
`java.lang.IllegalArgumentException: Path is not a file: .../native/app/build/robolectric-deps/android-all-instrumented-15-robolectric-12650502-i7.jar`.
This is a single **Robolectric SDK dependency/configuration failure** (SDK 35 JAR expected by tests but only SDK 34 artifact resolved/prefetched), not 217 independent app defects. Current source pins `sdk=34` in `native/app/src/test/resources/robolectric.properties`, uses SDK 34 artifact in `libs.versions.toml:19-20,52`, and configures `prepareRobolectricDeps`/offline dependency dir at `build.gradle.kts:85-100,188-195,259`; many tests declare `@Config(sdk=[34])`. **However, run #87 still fails the JVM lane**, and logs for run #87 jobs were not retrievable in this audit due API auth/rate limits. The assumption that pinning alone fixed it is false; root cause must be re-diagnosed from run #87 logs before any code change.

**Investigated Quick Add failures (run #85):** all six failed at `composeRule.onAllNodesWithContentDescription("Quick Add").onFirst().performClick()` with “Can't retrieve node at index '0' of 'ContentDescription = 'Quick Add' … There are no existing nodes for that selector.” Current code (`MainActivity.kt:685-700`) no longer hides FAB on `selectedGrowthHub == null` (GrowthHub defaults to DOMAINS and is non-null); it hides by conflicting routes/overlays. API31 instrumentation passed in run #86 and #87. This is evidence the locator failures were an app visibility regression, not flaky infrastructure. **Not all-device/route/overlay capture availability is proven.**

**Other current failure:** API 34 nightly compatibility matrix (font scale 1.6) failed in run #87 at “Run zero-Gradle ADB suite (API 34)” / “Summarize API 34 results”; exact log not retrieved. Do not claim fixed. Latest `Native Android APK` failure likely tracks the same unit-test failure but was not log-confirmed here.

**Local tool availability:** `java`, `javac`, `adb`, `android` absent; `/dev/kvm` absent; only `node`, `npm`, `python3` present. Therefore **no Gradle, Lint, Robolectric, emulator, instrumentation or screenshot tests were rerun locally during this audit**. No test result below is invented.

### 4.3 Test baseline categories

- **Passed (historical current CI):** Repository static/TS checks; API31 visual QA/chaos; API31 instrumentation 87/87; debug/instrumentation APK builds; API35 matrix entry; Pages QA deploy. Not locally rerun.
- **Failed (current CI):** JVM unit/coverage/lint lane (run #87 and #86); API34 compatibility matrix; `Native Android APK` build job (run #146); publish quality gate (blocked by upstream).
- **Not executed locally:** all Android Gradle/build/tests/lint/emulator and QA scripts requiring SDK/adb/emulator; coverage percentage not obtained from accessible logs.
- **Skipped:** release publish (skipped due failed build); workflow matrix entries conditional.
- **Known unresolved defects:** missing Vault route; CI JVM/Robolectric and API34 failures; potentially silent seed fallback on corrupt vault; duplicated data truth; stale docs/copy; unsupported claims about web/companion state.

### 4.4 Verified/possible code-level defects to carry into repair backlog

1. **P0 — Vault unreachable:** `VaultHubScreen.kt` exists, `MainActivity.kt` routes omit Vault; four-tab bottom bar violates approved five-root navigation.
2. **P0 — Native CI red:** JVM lane fails; current error requires fresh run #87 log download; do not repeat prior “fixed” claim.
3. **P1 — API34 compatibility matrix failure:** investigate zero-Gradle ADB suite/logs.
4. **P1 — Corrupt/locked vault fallback:** `SanctuaryRepository.kt:157-162` can substitute seed state/`lastValidAppState`; ensure no silent data overwrite and add fail-closed recovery path.
5. **P1 — Dual/triple truth:** `state_vault` vs mirrored tables/`companion_stores`; must define precedence and test migration with drift detection.
6. **P1 — Preview data safety:** plaintext localStorage; v27 fallback and corrupt backups must be exported before preview removal; `exportBackupJson` alone may miss backups/other keys.
7. **P2 — Growth nesting / route ambiguity:** 14 nested hubs vs five-root target; plan explicit mapping and deep-link/back-stack regression tests.
8. **P2 — Global Capture inconsistency:** FAB hidden on Growth/Time Blocking/plugin routes/overlays; define and test approved capture availability.
9. **P2 — Doc/claim drift:** README, AGENTS, governance snapshot, site copy and metadata conflict with source/current direction; correct after owner decisions.

---

## Report 5 — Repository disposition ledger

| Area / file group | Current purpose | Evidence / dependencies | User data affected | Recommended disposition | Required verification before change |
|---|---|---|---|---|---|
| `native/` Android app | Primary product foundation | Kotlin/Compose module, Gradle, schemas, tests, alarms, plugins, domain | All native user data | **RETAIN / REPAIR selectively / INTEGRATE** | Green CI baseline, source-linked test/drift audit, golden backup fixture; no big-bang rewrite |
| `native/app/schemas/` | Room v2–v5 schema history | 2.json–5.json + migration tests | All Room data | **RETAIN** | Used by migration contract tests; never delete |
| `data/AppDatabase.kt`, `Entities.kt`, `SanctuaryRepository.kt`, `SanctuaryDao.kt`, `SettingsDataStore.kt` | Persistence/security core | Room v5, AppState v23, state_vault, companion storage | All core data + security prefs | **INVESTIGATE / MIGRATE after gate** | Drift report, preserved backup, single-owner decision, migration/restore tests |
| `alarms/`, Direct Boot manifest/components, alarm XML | Native exact alarms and boot recovery | Manifest exported/directBootAware components, scheduler, workers | Reminder/alarm schedules + audit logs | **RETAIN / HARDEN** | Device/emulator reboot, snooze, timezone/DST, permission/health-check tests |
| `data/AndroidKeystoreJournalCipher.kt`, backup/import/export, PIN/biometric | Privacy/security | Keystore AES-GCM, `.scb`, SAF, DataStore lock state | Journal, secrets, all backups | **RETAIN / AUDIT; do not weaken** | Security review + real-device/SDK tests; fixtures sanitized |
| `domain/` core engines | Business logic across life/learning/money/planning/AI | Many engines, used by screens/ViewModel/tests | Domain records | **INVESTIGATE / INTEGRATE / REPLACE selectively** | Caller map, tests, data-owner mapping, no blind deletion |
| `ui/`, screen files, ViewModel extensions, theme/components | Shell, screens, dialogs, design system | `MainActivity.kt`, `AppShellChrome.kt`, Compose screens | UI-visible state, no separate store mostly | **INTEGRATE / REPLACE navigation after mapping** | Route/deep-link/back-stack/a11y/narrow-screen tests; TalkBack/2x font runtime check |
| `VaultHubScreen.kt`/`VaultSectionViews.kt` | Draft Vault workspace | Exists but no route/import; uses ViewModel state | Journal/notes/life records/resources | **INTEGRATE via approved Vault root** | Resolve journal privacy, lock, search and duplicated ownership; navigate/deep-link tests |
| Money/Venture files | Existing substantive Money & Venture pillar | Models/engine/screens/ViewModel/tests; integer minor units/currency helper | Accounts, tx, ventures, leads, content, evidence | **INTEGRATE into Vault/Money-Venture target** | End-to-end data preservation + existing tests + UI accessibility/narrow tests |
| English/Personal Development/`.clx` engines/screens | Curriculum/practice/import capabilities | Catalog/engine/UI/ViewModel; `.clx` validation/import diff | Course progress, attempts, packages, notes | **INTEGRATE into Learn (and Vault for saved resources)** | Content/curriculum gap verification; import/export/archive safety; progress parity |
| Fieldbook / Life Atlas / MindMap / Feynman | Practical guides, life records, recall | Large domain/UI/VM sets; merge target per Phase 2.5 `OD-10` | Guides, logs, life items, mind-map edges, recall | **INTEGRATE into Vault after migration** | Preserve IDs/cross-links/pins/rehearsal logs; migration/export proof |
| `plugins/`, plugin screens/studio, sample `.bloomplugin` assets | General plugin platform and editor | 13 `plugins/` files + UI/VM/theme callers; user plugin dirs excluded from backup | User-created plugin data, settings, theme packs | **REPLACE/DEFER after export** | Enumerate user data, readable archive, dependency/caller cut plan; owner approval |
| AI/harness/MCP/OAuth files (`domain/harness/`, AI screens/VM, `cairn://auth/callback`) | AI gateway/harness/swarm/OAuth | 20+ files and manifest deep link; privacy docs claim consent gates | AI history, BYOK/credentials, OAuth tokens | **INVESTIGATE / REPLACE/DEFER** | Audit real API calls/consent/credential storage; preserve approved capabilities only; never expose secrets |
| `src/`, `package.json`, `bun.lock`, `index.html`, Vite/TS config | React/Vite preview product | Bun/Node workflows, QA scripts, Web tests (`scripts/quality/run-web-tests.mjs`) | Browser localStorage (v28/v27/corrupt backups) and unique content | **MIGRATE-THEN-REMOVE** (owner direction) | Browser data export/classification/import parity; content port; remove all CI/deps/scripts in one coherent change |
| `.github/actions/setup-cairn-bun/` | Node 22/Bun 1.4.5 setup + lock parity | Used by `repo-checks.yml` and `cairn-qa-emulator.yml` | None directly | **REMOVE after Web/CI reference removal** | `grep` reference audit, workflow YAML/shell validation |
| `.github/workflows/repo-checks.yml` | Web checks + static/Kotlin checks + agent skills | Calls `bun run lint/test/build` and QA self-tests | None directly | **REPAIR/CONSOLIDATE** | Preserve relevant native/static/skill checks; validate required-check names/rulesets |
| `.github/workflows/cairn-qa-emulator.yml` | Emulator QA, chaos, diagnostics, GitHub issues, Pages QA | Bun setup/web checks plus large native QA pipeline | None directly | **REPAIR/CONSOLIDATE** | Fix JVM/API34 failures; preserve diagnostics; disentangle Web steps only after migration |
| `.github/workflows/native.yml` | Native APK/unit/lint/identity/release | Latest build-native apk failed | Native app artifacts | **RETAIN / REPAIR** | Green unit/lint/assemble; release keystore continuity decision (`TD-02`) |
| `.github/workflows/pages.yml`, `docs/site/` | Public static project site | Zero-dependency site + 4 images; deploys separately from preview; copy mentions web companion | None user data | **INVESTIGATE / RETAIN separately pending owner decision** | Decide documentation vs obsolete prototype; update copy; no assumption it is part of React preview |
| `scripts/quality/` | Static/inventory/QA/visual/explorer/bug tooling | Python/Node scripts; some Web test/inventory assumptions; native QA reports | None directly | **RETAIN / CONSOLIDATE** | Reference scan before removing Web paths; keep native QA and self-tests |
| `docs/product/phase_2_5/`, `docs/product/integration_v4/`, `docs/design/`, `docs/product/`, `docs/redesign/` | Product specs, journeys, gap registers, historical design | 40+ md files; mixed `APPROVED`/`PROPOSED`/historical; missing complete Blueprint package | None directly | **RETAIN as historical/spec evidence; RECONCILE with actual Blueprint** | Owner/agent must confirm authoritative source set and precedence; do not delete historical contradictions |
| `docs/governance/`, `docs/quality/`, `docs/engineering/`, `docs/implementation/` | Decisions, lessons, audit/QA ledger | Stale counts/claims vs current source; useful history | None directly | **RETAIN / UPDATE honestly after approval** | Reconcile counts/SHAs/status; append Phase 0 report; never silently rewrite history |
| `AI_SESSION_LOGS/` | Two old session summaries | Not exact prompt archive; no context system | None directly | **RETAIN / SUPPLEMENT with prompt archive** | Preserve as historical; create context system separately only if authorized |
| `AGENTS.md`, `README.md`, `walkthrough.md`, `metadata.json` | Agent guidance, docs, identity metadata | Conflicts: companion policy, BloomQuest metadata, web build instructions | None directly | **UPDATE after approved context/branding decisions** | Align with owner direction and current CI/source; keep invariants/security rules |
| `dist/`, `node_modules/`, `native/app/build/`, caches | Ignored generated artifacts | Not tracked; observed locally | None tracked | **LEAVE/IGNORE; clean only with explicit permission** | Confirm `.gitignore`; no destructive cleanup in Phase 0 |

No deletion is authorized by this audit.

---

## Report 6 — Context recovery specification (design only)

### 6.1 Proposed canonical files

Create under `docs/context/` only after separate implementation authorization:

- `docs/context/START_HERE.md` — read order, authority precedence, hard-stop rules and first-session operating instructions.
- `docs/context/CURRENT_STATE.md` — maintained snapshot: phase/gate, branch/HEAD, last completed prompt, changed files, truthful test status, open defects/decisions, exact next authorized action.
- `docs/context/MASTER_REQUIREMENTS.md` — full approved requirements, scope boundaries, root navigation (`Today`, `Plan`, `Learn`, `Vault`, `You`), global capture, native Android priority, preview removal, quality/security requirements — copied from the approved Blueprint, not reduced to summaries.
- `docs/context/DECISIONS.md` — append-only approved/rejected/proposed/superseded decisions with rationale, date, authority, alternatives and links.
- `docs/context/SESSION_LOG.md` — append-only chronological entries with commit SHA, files, commands/tests, evidence, blockers, next action.
- `docs/context/ARCHITECTURE.md` — clearly separates current architecture from approved target architecture and records subsystem ownership.
- `docs/context/DATA_AND_MIGRATIONS.md` — canonical data owners, schema/payload versions, backup/export formats, migration/rollback and verification evidence.
- `docs/context/BUGS_AND_QA.md` — defect register, root causes, test/CI evidence, pass/fail/not-run/skipped status, evidence links.
- `docs/context/ARTIFACT_INDEX.md` — immutable artifact paths/hashes and locations for Blueprint, visual references, screen contracts, prompts, precedent docs, fixtures.
- `docs/context/RECOVERY_GUIDE.md` — clean-clone/new-device/new-agent recovery, secure backup/restore procedures without credentials, context update triggers.
- `docs/context/PROMPT_ARCHIVE/` — exact user/owner prompts, supplements and corrections; one file per prompt ID/version with source metadata and SHA-256; never summaries in place of exact text.
- `docs/context/project-state.json` — machine-readable state manifest.
- Recommended extra: `docs/context/RECOVERY_ACCEPTANCE.md` — clean-clone test procedure/results.

Preserve historical docs as historical evidence; context docs must explicitly state precedence and point to immutable Blueprint files rather than rewriting history.

### 6.2 Manifest schema

```json
{
  "schema_version": "1.0",
  "specification_version": "APPROVED_BLUEPRINT_BUNDLE_SHA_OR_BLOCKED",
  "phase": "phase-0-audit-complete",
  "authorization_gate": "NO_IMPLEMENTATION_UNTIL_RECOVERY_SYSTEM_PASSES",
  "branch": "main",
  "latest_commit_sha": "8ffce93ef86aa34bcb112d8f73ca6d3e448e9083",
  "last_completed_prompt_id": "phase-0-audit",
  "files_changed": ["docs/audit/PHASE_0_AUDIT_REPORT.md"],
  "tests": {
    "passed": [],
    "failed": ["ci:JVM unit/lint", "ci:API34 compatibility matrix"],
    "not_run": ["local Gradle/lint/Robolectric/emulator: no JDK17/SDK/adb/KVM"],
    "blocked": [],
    "skipped": []
  },
  "outstanding_defects": ["vault-route-unreachable", "robolectric-sdk-resolution", "api34-matrix"],
  "outstanding_decisions": ["complete-blueprint-bundle", "browser-localstorage-export", "preview-removal-gate", "vault-data-precedence"],
  "next_authorized_action": "Owner review of Phase 0 report; provide Blueprint bundle and authorize context-recovery implementation.",
  "evidence": ["GitHub Actions runs 51778974974, 51774259091, 51774259165", "docs/audit/PHASE_0_AUDIT_REPORT.md"],
  "sync_status": "PENDING_PUSH_OR_VERIFIED"
}
```

Validators must reject missing status categories, unverified PASS claims, missing evidence, wrong SHA, secrets in text, and actions beyond the authorization gate.

### 6.3 Update rules and archive policy

- Before substantial sessions: add start checkpoint and refresh `CURRENT_STATE.md` + manifest.
- After decisions: append decision + rationale + authority; update snapshot links.
- After each execution prompt: append exact prompt reference, commit, changed files, command/test evidence, blockers and next action.
- After completed/blocked phase: append phase result and update gate; do not begin next phase automatically.
- After data migrations/destructive changes: pre- and post-checkpoint with backup/export checksum, verification, rollback plan.
- Every 30 minutes in long work and at end of every session, including interruptions: append checkpoint; never leave state only in conversation history.
- Prompt archive stores exact prompt text verbatim; corrections are new append-only entries referencing superseded IDs. No private journal/keys/passwords/signing secrets.
- Distinguish local clean working tree from pushed state; mark `PENDING_OWNER_SYNC` until remote HEAD matches.

### 6.4 Clean-clone recovery acceptance test

1. Clone `main` into a clean directory/device with no conversation context.
2. A fresh agent receives only `docs/context/START_HERE.md` and repository access; it follows the documented read order.
3. It must accurately reconstruct:
   - What Cairn is and the approved whole-life scope;
   - Approved root navigation and global capture requirement;
   - What must not be changed (security/backups/alarms/identity/release signing and current explicit owner gates);
   - Current vs target architecture;
   - What is implemented, incomplete, broken, blocked and deferred;
   - Data families, storage owners, versions and migration/backup risks;
   - Current phase/gate, latest commit, last completed prompt and exact next authorized action.
4. Compare against immutable Blueprint and authoritative records with a fixed checklist. Fail on invented work/tests, wrong decision status, missing data risk or unauthorized action.
5. Record environment, prompt, answer and comparison; pass only on complete accurate reconstruction in a clean environment.
6. Freeze implementation until this test passes and the required context files are committed and pushed.

---

## Report 7 — Rebuild readiness and execution plan

### 7.1 Prerequisites before implementation

1. Owner supplies/locates the complete approved CAIRN Blueprint Bundle (vision, requirements, architecture, visual references, screen contracts, execution prompts, acceptance criteria) as immutable repository artifacts or approved locations.
2. Owner approves this audit and context-recovery design; creates/appends Phase 0 decision record.
3. Implement `docs/context/` system (separate authorized documentation phase), commit/push, and pass clean-clone recovery acceptance.
4. Reconcile authoritative source set and every conflict listed in Reports 1–5; do not silently inherit stale “complete/verified” labels.
5. Establish truthful CI baseline: retrieve run #87 job logs, resolve Robolectric SDK failure and API34 matrix failure with root-cause fixes; keep tests intact.
6. Capture/verify owner data backup (native `.scb`/anonymized Room v5 fixture) and browser localStorage exports from real devices/browsers.
7. Decide guarded data-model precedence and ownership; explicitly keep protected invariants unless owner approves changes.
8. Obtain runtime access (emulator/device) for UI/a11y/security/restore verification when code changes begin.

### 7.2 Ordered phases and gates

| Phase / stage | Scope | Entry gate | Exit / acceptance gate |
|---|---|---|---|
| Phase 0 (current) | Read-only audit + this report | Owner read/write authorization for report creation | Report committed; owner review; no code changes |
| Context recovery | Create `docs/context/*`, archive Blueprint/prompts, manifest, validators, clean-clone test | Explicit separate authorization | Fresh clone reconstructs all required facts accurately; manifest valid; prompt archive complete |
| Baseline stabilization | Diagnose/fix native CI unit/lint and API34 failures without weakening tests; establish trusted test inventory | Context gate passed + owner Stage 0 authorization | `assembleDebug`, `testDebugUnitTest`, `lintDebug`, instrumentation compile and API31/34 relevant gates genuinely green; logs preserved |
| Data preservation gate | Export/archive browser and native data; drift diagnosis; define canonical record owners/precedence | Baseline + owner supplies fixtures/exports | Checksums + verified restore/migration proofs; no destructive changes without approval |
| Navigation vertical slice | Implement five-root shell with Vault route, safe deep links/back-stack, capture standard; map existing screens | Approved route/screen contracts + tests | End-to-end slice verified on emulator incl. process death, dark/light, 2× font, narrow/landscape, TalkBack as applicable |
| Workspace integration | Integrate Money/Venture, English/Personal Dev/`.clx`, Fieldbook/Life Atlas/Vault, Money etc. incrementally | Per-slice gate + data migration proof | Contract acceptance + regression/a11y/device evidence per slice; preserve records |
| Extension/AI replacement decision | Archive user plugin data; evaluate/retire/replace non-approved surfaces; scope safe AI per approved Blueprint | Explicit owner decision + data export | Lossless archive verified; security/privacy tests; no source data loss |
| Preview removal | Remove React/Vite code, dependencies, Bun action, web steps/scripts/config/deployment references; decide `docs/site` separately | Browser data exported/imported/verified; owner confirms preview removal | Clean builds/CI checks without Web; repo reference scan; docs updated |
| Release readiness | Release signing continuity, API matrix, physical device checks, backup/restore/Direct Boot/privacy/security, final truthful docs | All prior gates | Release APK/CI green with evidence; no unresolved high-risk data/security defects |

### 7.3 Open decisions requiring owner resolution

1. Provide complete Blueprint Bundle and identify authoritative specification precedence where repository docs conflict.
2. Whether optional stateless web authoring companion is rejected in favor of full eventual preview removal (current owner direction says preview removal; older docs propose optional companion).
3. Exact definition/exceptions of “Global Capture accessible throughout.”
4. `docs/site/` disposition: keep and update, rewrite, or retire separately from React preview.
5. Native backup fixture availability/anonymization method and owner data-export procedure.
6. Browser/device inventory for localStorage export and acceptable data handling/storage.
7. Plugin/extension data export format and whether broad plugin/visual-builder platform is retired.
8. Room v5→v6 canonical-data precedence and whether/when schema migration is approved.
9. Release keystore continuity requirements (`TD-02`) and release distribution checklist.
10. Whether voice/communication practice is in v1 or deferred; if in scope, device/permission/DSP boundaries.

### 7.4 Exact next authorized action

**Owner review of this Phase 0 audit package.** Then, if approved, authorize a separate **Context Recovery implementation phase** to create `docs/context/*`, preserve the Blueprint/prompts, and run the clean-clone acceptance test. Do not begin Prompt 1, do not implement UI/navigation fixes, do not modify data schemas, and do not delete the preview until the context recovery gate and required owner approvals pass.

---

## Appendix — Evidence index

- Repository state: `git status --porcelain`, `git rev-parse HEAD`, `git branch -avv`, `git ls-remote`.
- Navigation/source: `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt:194-225`, `MainActivity.kt:685-700,770-990`, `ui/components/AppShellChrome.kt:956-1076`, `ui/screens/VaultHubScreen.kt:48-130`.
- Persistence: `data/AppDatabase.kt:11-94`, `data/Entities.kt:117-201`, `data/SanctuaryRepository.kt:140-222`, `domain/Models.kt:1570-1625`, `data/SettingsDataStore.kt:24-127`, `data/AndroidKeystoreJournalCipher.kt:46-115`.
- Manifest/security: `native/app/src/main/AndroidManifest.xml:19-127`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`, `res/xml/network_security_config.xml`.
- Web preview: `src/store/AppStore.tsx:172,625-676,749-825,3044`.
- CI/source config: `native/app/build.gradle.kts:80-105,188-201,259`, `native/gradle/libs.versions.toml:19-20,52`, `native/app/src/test/resources/robolectric.properties`, `.github/workflows/*.yml`, `package.json`.
- Governance/specs: `docs/governance/CURRENT_PROJECT_STATE.md`, `docs/product/phase_2_5/*.md`, `docs/product/integration_v4/*.md`, `docs/engineering/ENGINEERING_LESSONS.md`, `docs/quality/BUG_REGISTER.md`.
- GitHub Actions API evidence collected during audit: runs `51778974974` (#87), `51774259091` (#86), `51774259161` (#146), `51774259165` (#123), older `51769554042` (#85); job logs for run #86 and #85 were inspected, run #87 job log retrieval was blocked (no new local CI execution).
