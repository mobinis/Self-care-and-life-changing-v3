# Cairn — Architecture (Current Reality vs Approved Target)

> Always separate **what exists in code right now** from **what is approved as the target architecture**.

## 1. Current Repository Reality (`native/`, post-Phase-2 native-only)

- **Single Gradle module:** `:app` (`applicationId = "io.github.mobinis.cairn"`, `namespace = "com.selfcarehero.nativeapp"`, `versionName = "3.6.0"`, `versionCode = 37`).
- **Toolchain:** AGP `8.7.3`, Kotlin `2.0.21`, KSP `2.0.21-1.0.28`, JDK `17`, `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`, Compose BOM `2024.12.01`, Material 3 `1.3.1`, Navigation Compose `2.8.4`, Room `2.6.1`, DataStore `1.1.1`, WorkManager `2.10.0`, Biometric `1.1.0`, `kotlinx-serialization-json 1.7.3`, Robolectric `4.14.1` (requiring **both** `sdk34` runtime jar and `sdk35` compileSdk jar per `SandboxManager.java:65`).
- **Package breakdown (`native/app/src/main/java/com/selfcarehero/nativeapp/`, 247 main `.kt` files):**
  - `data/` (9 files): `AppDatabase.kt` (Room v5, 13 entities), `Entities.kt`, `SanctuaryDao.kt`, `SanctuaryRepository.kt`, `SettingsDataStore.kt`, `AndroidKeystoreJournalCipher.kt`, `AlarmInstanceMapper.kt`, `ShareIntentResourceExtractor.kt`, `VaultDriftDiagnostics.kt`.
  - `domain/` (101 files): planning/time-blocking, whole-life 16-domain catalog, English flagship studio, Personal Development 6-domain ecosystem, Money & Venture pillar, Fieldbook, Life Atlas, `.clx` engine, `.cxext` engine, unified search, AI/harness/MCP/OAuth (`domain/harness/`), backup/security/PIN, alarms policy, QA contract registry.
  - `ui/` (108 files): `SanctuaryViewModel.kt` + 19 `SanctuaryViewModel*.kt` extensions, `components/` (`AppShellChrome.kt`, `CairnDesignKit.kt`, `CairnIcons.kt`, `GlobalModals.kt`, `PinLockScreen.kt`, etc.), `screens/` (58 files incl. `TodayScreen.kt`, `PlanHubScreen.kt`, `LearnHubScreen.kt`, `VaultHubScreen.kt`, `YouHubScreen.kt`, `MoneyPillarScreen.kt`, `EnglishPracticeStudioScreen.kt`, `PersonalDevelopmentEcosystemScreen.kt`, etc.), `theme/` (`Color.kt`, `Theme.kt`, `ThemePresets.kt`, `Type.kt`).
  - `alarms/` (12 files): Direct Boot alarm store, `BootReceiver`, `AlarmReceiver`, `AlarmRingingService`, `HardAlarmActivity`, `NativeAlarmScheduler`, `AlarmWatchdogWorker`, `DeviceSelfTestRunner`.
  - `plugins/` (13 files): legacy `.bloomplugin` / visual builder / tier-2 workspace runtime. Theme files (`Theme.kt`, `ThemePresets.kt`) currently import `PluginThemePack`/`PluginFontPack` from `plugins/`!
  - `importexport/` (1 file): `BackupSafManager.kt`.
  - `widget/` (1 file): `SelfCareHeroWidgetProvider.kt`.
- **Native-only repository (Phase 2):** The React/Vite preview (`src/`), root JS manifests/lockfiles, `docs/site/`, `pages.yml`, `scripts/quality/run-web-tests.mjs`, and `.github/actions/setup-cairn-bun/` were deleted per Blueprint Prompt 2. See `docs/rebuild/DELETION_LOG.md` and `UNIQUE_CONTENT_MIGRATION_LIST.md`. Do not recreate a web companion.
- **Current CI Reality:** `repo-checks.yml` (agent-skill links + static/native checks + QA self-tests), `native.yml` (APK/unit/lint/release), `cairn-qa-emulator.yml` (static QA, API 31 visual QA & instrumentation, API 34/35 matrix, artifact HTML QA Lab, issue sync). QA Lab reports upload as GitHub Actions artifacts; GitHub Pages deployment was retired.

## 2. Approved Target Architecture (Incremental — Not Big-Bang)

- **Five-area native shell:** `Today · Plan · Learn · Vault · You` + persistent Global Capture & Universal Search. (5-tab shell + Vault route implemented in `a929185`; compile fix + verification pending CI.)
- **Logical module boundaries** (establish package discipline first, extract Gradle modules only when measured safe):
  - `core:designsystem` (warm neutral + editorial + dark/low-stim tokens, zero `plugins.*` imports!)
  - `core:persistence` / `core:database` (single canonical Room owner per record family)
  - `core:security` (Keystore, PIN/biometric, privacy tier enforcement)
  - `core:backup` (`.scb` encrypted backup/restore with manifest & checksums)
  - `core:search` (privacy-filtered offline index over canonical records)
  - `core:alarms` (single reminder/alarm engine + minimal Direct Boot mirror)
  - `core:relationships` (typed entity link graph + DAG cycle check for prerequisites)
  - `core:events` (append-only `ActivityEvent` + separate `EvidenceArtifact` & `Assessment`)
  - `core:learning` (`.clx` universal curriculum engine + single SM-2 scheduler)
  - `core:competence` (capabilities, 0–6 evidenced states, 6-dimension projections)
  - `feature:today`, `feature:plan`, `feature:learn`, `feature:vault`, `feature:you`
  - Optional bounded `core:ai` (task-scoped BYOK gateway with consent & proposal diffs; zero MCP/swarm/developer IDE).
- **One canonical write owner per data family:** UI/ViewModels are projections and command handlers; `DataStore` holds lightweight UI preferences only.
- **Current state ≠ Activity event ≠ Evidence artifact.**

## 3. Key Known Complexity Hotspots

1. `MainActivity.kt` owns root shell, navigation graph, overlay flags, Back dispatch, and Quick Add visibility.
2. `SanctuaryViewModel.kt` + 19 extension files mutate shared monolithic `AppState`.
3. `Theme.kt` / `ThemePresets.kt` import `plugins.*` types (decouple before retiring `plugins/`).
4. Legacy `GrowthHub` (14 hubs) + extra root routes (`TIME_BLOCK`, `REFLECT`, `INSIGHTS`, `URGE`, `PLUGINS*`) sprawl across shell navigation.
5. `domain/harness/` + AI studio files contain MCP/swarm/whole-app control surfaces outside consumer Blueprint scope.
6. `metadata.json` still carries legacy `"BloomQuest"` name.
