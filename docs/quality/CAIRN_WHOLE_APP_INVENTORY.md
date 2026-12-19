# Cairn Native Android — Verifiable Whole-App Inventory

Generated programmatically from the live repository source tree.

## 1. Application Identity & Build Configuration

- **Application ID:** `io.github.mobinis.cairn`
- **Namespace:** `com.selfcarehero.nativeapp`
- **Version:** `3.6.0` (`versionCode = 37`)
- **SDK Levels:** `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`
- **Main Kotlin Source:** **176 files**, **168,080 lines**
- **Test Kotlin Source:** **68 files** (61 pre-existing with 446 `@Test` + 7 QA suites with 425 `@Test` = **871 total `@Test`**)
- **Web Preview Workspace (Separate):** `src/` (`npm test`: 33 tests)

## 2. Package / Module Breakdown (`native/app/src/main/java`)

| Package | Files | Lines |
|---|---:|---:|
| `(root)` | 2 | 1,330 |
| `alarms` | 12 | 6,050 |
| `data` | 7 | 1,602 |
| `domain` | 66 | 45,881 |
| `importexport` | 1 | 468 |
| `plugins` | 13 | 17,259 |
| `ui` | 74 | 95,368 |
| `widget` | 1 | 101 |

## 3. Navigation Enums, Routes & Hubs

- **`AlmanacTab`** (`TimeBlockingAlmanacEngine.kt`): `TODAY`, `WEEK`, `MONTH`, `INBOX`, `REVIEW`
- **`GrowthHub`** (`SanctuaryViewModel.kt`): `DOMAINS`, `SYSTEMS`, `THINGS_LEARNED`, `ROADMAP`, `MINDMAP`, `BODY`, `STUDIO`, `LAB`, `RECALL`, `LIBRARY`, `EXPLORATION`, `COMPOUNDING`, `VIRTUES`, `LIFE_ATLAS`

## 4. Persistence: Room Database & Migrations

- **Room Schema Version:** `5` (`native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json`)
- **Destructive Fallback:** None (0 `fallbackToDestructiveMigration`)
- **Entities (13):** `SkillNodeEntity`, `XpEventEntity`, `TimeBlockEntity`, `AlarmReminderEntity`, `FuturePlanEntity`, `LearnedItemEntity`, `JournalEntryEntity`, `FrictionLogEntity`, `StateVaultEntity`, `AlarmInstanceEntity`, `AlarmEventEntity`, `CompanionStoreEntity`, `EcosystemFeedEntity`
- **Additive Migrations (4):** `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`
- **AppState JSON Vault:** `StateVaultEntity` encrypted at rest via `AndroidKeystoreJournalCipher` (AES-256-GCM; fails closed on Android).
- **Companion Stores:** Encrypted Room `companion_stores` table (`journal_hub_json`, `video_progress_json`, `cloud_ai_hub_json`, etc.).
- **Preferences:** `SettingsDataStore` (DataStore Preferences).
- **Backup / Export / Restore:** `BackupEngine` (v2 JSON + checksum + full 114-field `AppState` round-trip, preview diff now includes Becoming, Fieldguide, Courses, and Life Atlas), `EncryptedBackupCodec` (`.scb` PBKDF2 + AES-GCM), `SafBackupManager` with pre-import restore point.

## 5. AndroidManifest Permissions & Components

### Permissions (11)
- `android.permission.POST_NOTIFICATIONS`
- `android.permission.SCHEDULE_EXACT_ALARM`
- `android.permission.USE_EXACT_ALARM`
- `android.permission.USE_FULL_SCREEN_INTENT`
- `android.permission.FOREGROUND_SERVICE`
- `android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `android.permission.WAKE_LOCK`
- `android.permission.RECEIVE_BOOT_COMPLETED`
- `android.permission.VIBRATE`
- `android.permission.INTERNET`
- `android.permission.ACCESS_NETWORK_STATE`

### Components (6)

| Type | Component | Exported |
|---|---|---|
| `activity` | `.MainActivity` | `true` |
| `activity` | `.alarms.HardAlarmActivity` | `false` |
| `service` | `.alarms.AlarmRingingService` | `false` |
| `receiver` | `.alarms.AlarmReceiver` | `false` |
| `receiver` | `.alarms.BootReceiver` | `true` |
| `receiver` | `.widget.SelfCareHeroWidgetProvider` | `true` |

## 6. Dependencies (`native/gradle/libs.versions.toml`)

```toml
agp = "8.7.3"
kotlin = "2.0.21"
ksp = "2.0.21-1.0.28"
coreKtx = "1.15.0"
lifecycleRuntimeKtx = "2.8.7"
activityCompose = "1.9.3"
navigationCompose = "2.8.4"
composeBom = "2024.12.01"
material3 = "1.3.1"
room = "2.6.1"
datastore = "1.1.1"
kotlinxSerializationJson = "1.7.3"
coroutines = "1.9.0"
work = "2.10.0"
junit = "4.13.2"
biometric = "1.1.0"
coreSplashscreen = "1.0.1"
robolectric = "4.14.1"
androidxTestCore = "1.6.1"
androidxTestExtJunit = "1.2.1"
junit = { group = "junit", name = "junit", version.ref = "junit" }
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-core-splashscreen = { group = "androidx.core", name = "core-splashscreen", version.ref = "coreSplashscreen" }
androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleRuntimeKtx" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycleRuntimeKtx" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
androidx-ui = { group = "androidx.compose.ui", name = "ui" }
androidx-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
androidx-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
androidx-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
androidx-material3 = { group = "androidx.compose.material3", name = "material3", version.ref = "material3" }
androidx-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-room-testing = { group = "androidx.room", name = "room-testing", version.ref = "room" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
androidx-work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "work" }
```

## 7. Key Production Files by Domain

| Area | Key Files |
|---|---|
| Shell & Navigation | `MainActivity.kt`, `AppShellChrome.kt`, `GlobalModals.kt`, `SanctuaryViewModel.kt` |
| Today & Habits | `TodayScreen.kt`, `TodayModals.kt`, `XpAndStreakEngine.kt`, `SelfCareHeroWidgetProvider.kt` |
| Becoming | `BecomingSection.kt`, `BecomingModals.kt`, `BecomingEngine.kt`, `SanctuaryViewModelBecoming.kt` |
| Fieldguide / Fieldbook | `FieldbookSection.kt`, `FieldbookModals.kt`, `FieldbookEngine.kt`, `FieldbookModels.kt`, `SanctuaryViewModelFieldbook.kt` |
| Time Blocking & Focus | `TimeBlockingScreen.kt`, `TimeBlockingAlmanacViews.kt`, `TimeBlockingModals.kt`, `FocusSessionEngine.kt`, `TimeBlockTimerEngine.kt`, `UnifiedAgendaAndHorizonEngine.kt` |
| Growth, Learning & Atlas | `GrowthScreen.kt`, `FeynmanRecallSection.kt`, `LifeSystemsSection.kt`, `MindMapSection.kt`, `LifeAtlasEngine.kt`, `CourseAndLearningProgressionEngine.kt`, `SkillMasteryLedgerEngine.kt` |
| Reflect, Journal & Recovery | `ReflectScreen.kt`, `UrgeSurfingScreen.kt`, `JournalHubEngine.kt`, `BreathProtocolEngine.kt`, `SelfCarePsychologyEngine.kt` |
| Insights & Reviews | `InsightsScreen.kt`, `AnalyticsAndReviewEngine.kt` |
| Alarms & Direct Boot | `RemindersScreen.kt`, `alarms/*.kt` (12 files), `DirectBootAlarmCodec.kt`, `AdaptiveReminderEngine.kt` |
| AI Hub & Handoff | `AiHubV3Screen.kt`, `CloudAiHubEngine.kt`, `ManualAiHandoffEngine.kt`, `DirectAiTransportClient.kt`, `AiContextGraphBuilder.kt`, `CairnAgentHarnessEngine.kt`, `SanctuaryViewModelCloudAi.kt` |
| Plugins & Visual Builder | `PluginsScreens.kt`, `PluginVisualEditorScreen.kt`, `plugins/*.kt` (13 files) |
| Settings, Security & Backup | `SettingsScreen.kt`, `PinSecurityAndBackupEngine.kt`, `EncryptedBackupAndCopilotEngine.kt`, `AndroidKeystoreJournalCipher.kt`, `SafeExternalLinkPolicy.kt`, `LocalCrashReporter.kt` |

## 8. CI Workflow Steps (`.github/workflows/native.yml`)

- Checkout repository
- Read Android app metadata
- Set up JDK 17
- Cache Android SDK
- Configure Android SDK 36
- Set up Gradle cache
- Make Gradle wrapper executable
- Build Debug APK
- Verify and package Debug APK
- Upload Debug APK artifact
- Run unit tests
- Run Android Lint
- Generate and verify Cairn QA report
- Build signed Release APK (if keystore secret is configured)
- Upload signed Release APK artifact
- Publish APK to GitHub Release
- Optional Gofile.io mirror upload
- Upload build logs and failure reports

## 9. Aggregate QA Task & Artifacts

- **Gradle Tasks:** `:app:cairnQaReport`, `:app:cairnQaVerify` (`native/app/build.gradle.kts`)
- **Report Script:** `native/scripts/generate_qa_report.py` (outputs JUnit XML/HTML, JSON summary, Markdown summary; exits non-zero on failure, 0 executed tests, or blocking Lint errors).
- **CI Artifact Path:** `native/app/build/reports/cairn-qa/` (uploaded on failure).
- **Device Target:** Samsung Galaxy M31s (`360x800 dp`, Android 12 / One UI 4.1). Real device/emulator execution is `BLOCKED` in this container.
