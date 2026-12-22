# Cairn — Current App Feature Inventory (`OBSERVED` on Disk `2026-12-22`)

**Status:** `OBSERVED` (source-file inventory; runtime behavior on Android JDK 17 / emulator is `UNVERIFIED` in this container)  
**Scope:** Native Android (`native/app/src/main/java/com/selfcarehero/nativeapp/**`), Persistence (`Room v5` / `AppState.v = 23` / `DataStore` / `companion_stores`), Web companion (`src/**`), Test suites (`native/app/src/test/`, `native/app/src/androidTest/`, `src/**/*.test.*`).

---

## 1. Live Workspace Metrics vs. Prior Governance Snapshot

| Metric | Prior Doc Snapshot (`CURRENT_PROJECT_STATE.md`, 2026-12-21) | Live Disk (`2026-12-22`) | Delta / Note |
|---|---|---|---|
| Native main `.kt` files / LOC | `182` files / `176,629` LOC | **`195` files / `194,468` LOC** | `+13` files (`+17,839` LOC) — Phase 4, Phase 5, Ultimate Upgrade & helper files |
| Native JVM unit test `.kt` / `@Test` | `100` files / `1,047 @Test` | **`110` files / `35,739` LOC / `1,120 @Test`** | `+10` files (`+73 @Test`) |
| Native `androidTest` `.kt` / `@Test` | `13` files / `85 @Test` | **`13` files / `3,850` LOC / `87 @Test`** | `+2 @Test` (`QA-PHASE31-PERSIST`) |
| Web companion `.ts`/`.tsx` / LOC | `51` files / `30,565` LOC | **`54` files / `31,503` LOC** | `+3` files (`previewFidelity`, etc.) |
| Web test files / cases | `13` files / `64` cases | **`14` files / `69` cases** | `+1` file (`+5` cases) |
| Room schema version / tables | `v5` / `13` tables | **`v5` / `13` tables** (`identityHash = 09205b0892ad3aba1e7b7ea51d981e92`) | Unchanged (protected invariant) |
| `AppState.v` default / field count | Not explicitly enumerated | **`AppState.v = 23` / `117` fields** | Includes `englishPracticeStudio` & `learningEcosystem` |
| Root archive/clutter check | Claimed removed (`CURRENT_PROJECT_STATE.md:67`) | **`bloomquest-release.zip`, `BloomQuest-Restored-Checkpoint-Android.zip`, `app/`, `checkpoints/` ALL STILL PRESENT** | `checkpoints/` contains `pre-4phase-2026-12-13/baseline.tar.gz.sha256`; `package-lock.json` is absent (`bun.lock` present) |
| `RECORD_AUDIO` in `AndroidManifest.xml` | Absent | **Absent (`false`)** | Protected invariant; `EnglishSpeechAndVoiceBridge.kt` detects this honestly as `MANIFEST_GATED` |
| `TextToSpeech` in main `.kt` | Reported `0` (`NONE_FOUND`) | **Present (`EnglishTtsController` in `EnglishSpeechAndVoiceBridge.kt`)** | Real Android TTS playback exists; zero `MediaRecorder`/`AudioRecord`/`SpeechRecognizer` |

---

## 2. Live Subsystem LOC Breakdown (`native/app/src/main/java/`)

| Subsystem Group | Files | Live LOC | Observed Status & Notes |
|---|---|---|---|
| `plugins/` + `plugins/studio/` | `13` | `17,331` | 3-era plugin/builder core; slated for replacement under `OD-02` |
| Dedicated plugin UI/VM (`PluginVisualEditorScreen`, `StudioCanvasV3Screen`, `PluginsScreens`, `PluginWorkspaceV2Screens`, `SanctuaryViewModelPlugins`, `PluginEditorDialogs`, `PluginHubV3Screen`) | `7` | `11,386` | Total core plugin/builder = `28,717` LOC (`20` files) |
| Plugin host bridges (`SanctuaryViewModelPlatformV2`, `PluginHostAndAppearanceComponents`) | `2` | `1,730` | Total incl. bridges = `30,447` LOC (`22` files) |
| Current AI infrastructure (`domain/harness/*`, `WholeAppControlRegistry`, `CloudAiHubEngine`, `ManualAiHandoffEngine`, `CairnAgentHarnessEngine`, `DirectAiTransportClient`, `AiContextGraphBuilder`, `OpenRouterOAuthHelper`, `AiHubV3Screen`, `AiCommandCenterScreen`, `ManualAiHandoffContent`, `SanctuaryViewModelAgentHarness`, `SanctuaryViewModelCloudAi`) | `19` | `13,542` | Down from `20` files / `14,274` LOC after `CloudAiHubDialogContent.kt` deletion (`QA-PHASE31-CI`); slated for replacement under `OD-03` |
| Time Blocking UI/VM (`ui/` files matching `*TimeBlock*`) | `7` | `11,167` | Redesigned under `OD-09`; includes `P3-TB-01` hardening (uncompiled locally) |
| Time Blocking domain (`*TimeBlock*`, `*Circadian*`) | `5` | `5,407` | Core execution, DST/overnight/lifecycle/circadian logic |
| Fieldbook (incl. `SanctuaryViewModelFieldbook.kt`) | `6` | `8,812` | Practical guides, stamps, rehearsal; merges into `Vault` (`OD-10`) |
| Life Atlas (incl. `SanctuaryViewModelLifeAtlas.kt`) | `6` | `3,598` | `12` `LifeRealm`s × `10` blueprints = `120` blueprints (`10` `MONEY_ASSETS`); merges into `Vault` (`OD-10`) |
| English Practice Studio (Phase 4 / 4 2.0) | `6` | `7,758` | `EnglishFlagshipCurriculumCatalog` (`2,902`), `EnglishPracticeStudioEngine` (`1,617`), `EnglishSpeechAndVoiceBridge` (`252`), `SanctuaryViewModelEnglishStudio` (`450`), `EnglishPracticeStudioScreen` (`1,383`), `EnglishPracticeStudioPracticeViews` (`1,155`) |
| Personal Development Ecosystem (Phase 5 / Ultimate Upgrade) | `7` | `8,369` | `PersonalDevelopmentCurriculumCatalog` (`3,640`), `PersonalDevelopmentScenariosCatalog` (`886`), `PersonalDevelopmentEcosystemEngine` (`1,384`), `PersonalDevelopmentAssessmentEngine` (`397`), `SanctuaryViewModelPersonalDev` (`419`), `PersonalDevelopmentEcosystemScreen` (`672`), `PersonalDevelopmentPracticeViews` (`971`) |

---

## 3. Navigation Inventory (`SanctuaryRoute` & `GrowthHub`)

### 3.1 `SanctuaryRoute` (`12` entries — `ui/SanctuaryViewModel.kt`)
`TODAY`, `TIME_BLOCK`, `GROWTH`, `INSIGHTS`, `REFLECT`, `URGE`, `SETTINGS`, `REMINDERS`, `AI_HUB`, `PLUGINS`, `PLUGIN_EDITOR`, `PLUGIN_DETAIL`.

- **Deep links & intent extras (`MainActivity.kt`):**
  - `EXTRA_OPEN_ROUTE` (`MainActivity.kt:166,204,211`) sanitized via `sanitizeNavExtra` accepting `plugin://<id>[/<screen>]` (`MainActivity.kt:137,496`).
  - `cairn://auth/callback` (`AndroidManifest.xml` `<data android:scheme="cairn" android:host="auth" android:pathPrefix="/callback" />`) wired to `OpenRouterOAuthHelper` (`MainActivity.kt:71,168,200`; `OpenRouterOAuthHelper.kt:246`).
- **Hydration & launch PIN gate (`MainActivity.kt:119,125,338,351`):** `isVaultAwaitingInitialHydration(...)` and `shouldShowAppLaunchPinGate(...)`.

### 3.2 `GrowthHub` (`14` entries — `ui/SanctuaryViewModel.kt`)
`DOMAINS`, `SYSTEMS`, `THINGS_LEARNED`, `ROADMAP`, `MINDMAP`, `BODY`, `STUDIO`, `LAB`, `RECALL`, `LIBRARY`, `EXPLORATION`, `COMPOUNDING`, `VIRTUES`, `LIFE_ATLAS`.

- *Observation:* Notice that `PersonalDevelopmentEcosystemScreen`, `EnglishPracticeStudioScreen`, and `FieldbookSection` live **inside** existing `GROWTH` / `GrowthHub` / `REFLECT` surfaces rather than having dedicated root `SanctuaryRoute` entries.

---

## 4. Core Domain Engines & Observed Capabilities

| Domain / Engine File | LOC | Observed Scope (Implemented vs. Partial/UI-Only) |
|---|---|---|
| `domain/Models.kt` | — | `AppState` (`v = 23`, `117` fields), `IdentityCompass`, `RelationshipContact`, `Connected*`, `Roadmap*`, `Course*`, `Becoming*`, `Fieldbook*`, `LifeAtlas*`, `englishPracticeStudio`, `learningEcosystem`. |
| `domain/EntityRelationEngine.kt` | `562` | Pure-Kotlin cascade delete + `repairReferentialIntegrity(state)` across nodes, stacks, systems, tasks, blocks, contracts, goals, targets, courses, explorations, metrics, books, becoming pathways, and calls `FieldbookEngine.repairReferentialIntegrity`. Missing cascades for `lifeAtlas*`, `relationshipContacts`, `journal_entries`, `englishPracticeStudio`, `learningEcosystem`, `videoResources`. |
| `domain/RelationshipEngine.kt` | `834` | `24` functions bridging `TimeBlockTask` ↔ `ConnectedTimeBlock` ↔ `ConnectedTask`, `TransformationCycle`, goal progress, domain matching (`normalizeDomainKey`, `domainsMatch`). **NOTE:** Name refers to *entity* relationships, NOT a human CRM/interpersonal contact graph! |
| `domain/CrossHubSynergyEngine.kt` | `1,862` | `21` functions cascading workout/reading/roadmap/target/digital/relationship-check-in/good-deed/time-block/exploration events across hubs (`applyRelationshipCheckInCascade`, `applyTimeBlockCompletedBackCascade`, etc.). |
| `domain/Sm2SpacedRepetitionEngine.kt` | — | **DUPLICATED public APIs:** exposes both `SM2Algorithm` and `SpacedRepetitionEngine` plus `SM2State`, `SM2CalculationResult`, `SM2ReviewInput`, `SM2ReviewOutput`, `MasteryMetadata`. |
| `domain/FieldbookEngine.kt` & `FieldbookModels.kt` | `1,738` + `335` | Practical guides (`FieldbookGuide`), collections, use logs, preferences, rehearsal/calm cues, `Today` pinning, referential integrity repair. |
| `domain/LifeAtlasModels.kt` & `LifeAtlasCatalog.kt` | — | `12` `LifeRealm`s (`BODY_VITALS`, `MONEY_ASSETS`, `HOME_MAINTENANCE`, `DOCS_ADMIN`, `PEOPLE_FAMILY`, `WORK_CRAFT`, `SKILLS_MASTERY`, `KNOWLEDGE_IDEAS`, `GEAR_INVENTORY`, `FOOD_NUTRITION`, `MEDIA_CULTURE`, `MIND_STILLNESS`), `120` `LifeAtlasBlueprint`s (`10` per realm). `MONEY_ASSETS` hardcodes `"$"` currency (`LifeAtlasCatalog.kt:23-32`). |
| `domain/EnglishFlagshipCurriculumCatalog.kt` + `EnglishPracticeStudioEngine.kt` | `2,902` + `1,617` | `7` `EnglishLevelSpec`, `7` `EnglishSkillDimension`, `13` `EnglishModuleSpec`, `26` `EnglishLessonSpec`, `39` `EnglishExerciseSpec` (`55` options), `13` `EnglishConversationScenarioSpec`, `34` `EnglishDialogueExample`, `27` `EnglishMistakeContrast`, `17` `EnglishPlaybookGuideSpec` (`20` script items), `26` `EnglishSpeakingCue`. Contains incidental words (`"taka"`, `"budget"`, `"invoice"`, `"finance"`) inside English dialogue examples — **not** a finance engine. |
| `ui/EnglishSpeechAndVoiceBridge.kt` | `252` | Real `EnglishTtsController` (`android.speech.tts.TextToSpeech`, rate `0.7f..1.3f`, `AtomicBoolean` shutdown guard) + `VoiceCaptureCapabilityInspector` (reports `MANIFEST_GATED` cleanly). Zero recording/STT. |
| `domain/PersonalDevelopmentCurriculumCatalog.kt` + `ScenariosCatalog.kt` + `EcosystemEngine.kt` + `AssessmentEngine.kt` | `3,640` + `886` + `1,384` + `397` | `6` domains (`dom_psych`, `dom_social`, `dom_comm`, `dom_habits`, `dom_critical`, `dom_emotion`), `6` pathways, `18` stages, `18` modules, `48` lessons (`42` core + `6` optional), `96` exercises, `24` competencies, `12` scenarios (`24` turns, `60` options), `8` acyclic `LearningCrossDomainLink`s, 6-type rubric assessment engine, bounded append-only history, `dismissedRecommendationIds`. |
| `domain/PinSecurityAndBackupEngine.kt` | — | `PinSecurity`, `BackupEngine`, `CompanionStorageContract` (`4` keys listed; excludes 5th key `"cairn_ai_agent_vault_json"`). **Defective seed content:** still holds `7` Google sample cartoon MP4 URLs (`BigBuckBunny`, `ForBiggerBlazes`, `ElephantsDream`, `TearsOfSteel`). |
| `ui/components/CairnDesignKit.kt`, `CairnIcons.kt`, `ui/theme/Theme.kt`, `ThemePresets.kt` | `1,265` + `1,109` + `111` + `844` | Active Material 3 design system. **`Theme.kt`** imports `PluginFontPack`, `PluginThemePack`; **`ThemePresets.kt`** imports `PluginAppearanceAndMediaEngine`, `PluginFontPack`, `PluginThemePack`. **`25`** external files import `plugins.*`. |

---

## 5. Persistence & Security Inventory (`OBSERVED`)

- **Room (`data/AppDatabase.kt`, `Entities.kt`, `SanctuaryDao.kt`, `SanctuaryRepository.kt`):**
  - Schema **`v5`**, `13` entities: `skill_nodes`, `xp_events`, `time_blocks`, `alarm_reminders`, `future_plans`, `learned_items`, `journal_entries` (AES-GCM encrypted w/ 1024-entry LRU cache), `friction_logs`, `state_vault` (`singletonKey = "primary"`, `schemaVersion = migrated.v` [= `23`], AES-GCM encrypted `fullStateJson`), `alarm_instances`, `alarm_events`, `companion_stores` (`5` live keys: `journal_hub_json`, `video_progress_json`, `cloud_ai_hub_json`, `manual_ai_handoff_json`, `cairn_ai_agent_vault_json`), `ecosystem_feed`.
  - Migrations on disk: `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`.
  - **Defect / Risk (`SanctuaryRepository.kt:157-162`):** `mapVaultLoadStateToAppState` still falls back to `SeedDataFactory.createInitialState()` on `VaultLoadState.LockedOrCorrupt` if `lastValidAppState == null` (while `SanctuaryViewModel.kt:1040` observes `LockedOrCorrupt`).
- **DataStore (`data/SettingsDataStore.kt`, `selfcare_hero_settings`):** Mirrors dark mode, MVD/low-energy, coins, rest tokens, streaks, PIN/lock flags/hash/rate-limit, alarm delivery defaults, quiet hours, last import info, user name, style preset, avatar path.
- **AndroidManifest (`native/app/src/main/AndroidManifest.xml`):**
  - `allowBackup="false"`, `usesCleartextTraffic="false"`.
  - Permissions: `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE`, `INTERNET`, `ACCESS_NETWORK_STATE`.
  - Absent permissions: `RECORD_AUDIO`, `FOREGROUND_SERVICE_MICROPHONE`.
  - Exported components (`exported="true"`): `.MainActivity`, `.alarms.BootReceiver`, `.widget.SelfCareHeroWidgetProvider`.
- **WebView:** Zero actual `WebView` components in app UI (`WebView` string matches appear only inside plugin denylist/sanitizer contracts and settings copy).

---

## 6. Web Companion Inventory (`src/`, `OD-05`)

- `54` `.ts`/`.tsx` files (`31,503` LOC); `14` test files (`69` test cases).
- Key files: `src/App.tsx` (`879`), `src/store/AppStore.tsx` (`2,855`), `src/views/GrowthView.tsx` (`2,897`), `src/views/InsightsReflectSettings.tsx` (`1,510`), `src/views/AiHubView.tsx` (`1,428`), `src/views/TodayView.tsx` (`1,339`), `src/views/TimeBlockingView.tsx` (`590`), `src/data/lifeSkillsPlaybook.ts` (`514` — unique content to check for Android porting before archiving Web).
- **Plaintext `localStorage` keys (`9`):** `cairn_ai_hub_v3`, `cairn_almanac_sound_v1`, `cairn_architecture_root`, `cairn_playbook_checks_v1`, `cairn_preview_chrome_v1`, `cairn_toolkit_decision_v1`, `cairn_toolkit_matrix_v1`, `cairn_unified_state_v27`, `cairn_unified_state_v28`.
- No Room, Keystore, Direct Boot alarm, or mic parity.

---

## 7. Key Automated Test Coverage Present on Disk (`1,120` JVM / `87` `androidTest` / `69` Web)

- **Phase 4 / Phase 5:** `EnglishPracticeStudioEngineTest.kt` (`12`), `EnglishPracticeStudioUiAndNavigationRobolectricTest.kt` (`3`), `PersonalDevelopmentEcosystemEngineTest.kt` (`19`), `PersonalDevelopmentEcosystemUiRobolectricTest.kt` (`4`).
- **Integrity / Migration / Security:** `EntityRelationIntegrityTest.kt` (`8`), `RoomMigrationContractTest.kt` (`3`), `VaultImportSafeguardTest.kt` (`27`), `DataIntegrityAndDriftDiagnosticsTest.kt` (`5`), `PinSecurityBackupMigrationTest.kt` (`8`), `PersistenceAndProcessDeathRecoveryRobolectricTest.kt` (`4`), `CairnPersistenceAndMigrationQaSuiteTest.kt` (`83`), `CairnSecurityPrivacyAndBackupQaSuiteTest.kt` (`36`).
- **Core Modules:** `FieldbookEngineTest.kt` (`7`), `LifeAtlasEngineAndContractTest.kt` (`6`), `CourseAndLearningProgressionTest.kt` (`11`), `SkillMasteryLedgerEngineTest.kt` (`3`), `XpStreakAndSm2Test.kt` (`6`), `FeynmanRecallParityTest.kt` (`7`), `MindMapParityTest.kt` (`9`), `JournalAndLibraryEngineTest.kt` (`5`), `BecomingFeatureTest.kt` (`6`), `BecomingHardeningAndFlowsTest.kt` (`9`), `WholeAppSynergyAndOverhaulTest.kt` (`7`), Time Blocking suites (`47` combined across 6 files).
- **Missing Test Coverage (`GAP`):** Zero behavioral tests for Finance/Money ledger, Venture CRM, Content pipeline, `.clx` package import/export, `.cxext` declarative extension runtime, real mic `AudioRecord` / DSP / `SpeechRecognizer`, real-device Direct Boot reboot, OEM `BiometricPrompt`, or real-device TalkBack ATF (`API 34+`).
