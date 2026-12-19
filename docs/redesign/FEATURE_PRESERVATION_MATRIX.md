# Cairn — Feature Preservation Matrix

Baseline inventory reconciled from actual source code under `native/app/src/main/java/com/selfcarehero/nativeapp/`.
**Rule:** Zero features below may be deleted or downgraded during the redesign.

---

## 1. Routes (`SanctuaryRoute` — 12 entries, `SanctuaryViewModel.kt:193-206`)

| Existing Route ID | Current Label | Current `BottomNavGroupId` | Target Environment | Deep Link / Shortcut / Caller | Redesign Status |
|---|---|---|---|---|---|
| `today` | Home | `TODAY` | **Home** | Shortcut `today_check`, launcher | `PRESERVE` |
| `timeblocking` | Plan *(route: Time Blocking)* | `TIME_BLOCK` | **Plan** | Shortcut `add_block` | `PRESERVE` |
| `growth` | Grow *(route: Growth)* | `GROWTH` | **Grow** | Shortcut `life_systems` (`hub=systems`) | `PRESERVE` |
| `insights` | Reflect *(route: Insights)* | `INSIGHTS` | **Reflect** | Bottom nav group | `PRESERVE` |
| `reflect` | Reflect | `INSIGHTS` | **REFLECT** | Header / hub link | `PRESERVE` |
| `urge` | Urge Surfing | `INSIGHTS` | **REFLECT / Quick Toolkit** | Quick action / toolkit | `PRESERVE` |
| `reminders` | Alarms & Reminders | `TODAY` | **PLAN / Settings** | Shortcut `alarm_health` (`hub=health`), Bell badge | `PRESERVE` |
| `settings` | Settings | `TODAY` | **Header / Profile / Settings** | Header overflow | `PRESERVE` |
| `ai_hub` | AI Co-Pilot | `TODAY` | **Integrated Assistant** | Header / Today quick button | `PRESERVE` |
| `plugins` | Plugins | `TODAY` | **Settings / Hubs** | Today Hubs / Settings | `PRESERVE` |
| `plugin_editor` | Visual Plugin Builder | `TODAY` | **Plugins** | Plugin Studio flow | `PRESERVE` |
| `plugin_detail` | Plugin Runner | `TODAY` | **Plugins** | Plugin launch flow | `PRESERVE` |

---

## 2. Growth Hubs (`GrowthHub` — 14 entries, `SanctuaryViewModel.kt:208-223`)

| Enum ID | Label | Key Screen / Engine Files | Target Placement | Preservation |
|---|---|---|---|---|
| `domains` | Domains | `GrowthScreen.kt` | GROW → Lab / Overview | `MUST PRESERVE` |
| `systems` | Life Systems | `LifeSystemsSection.kt`, `LifeSystemEngine.kt` | GROW → Habits & Systems | `MUST PRESERVE` (shortcut `life_systems`) |
| `things_learned` | Things I Learned | `GrowthScreen.kt` | GROW → Learning | `MUST PRESERVE` |
| `roadmap` | Roadmap | `RoadmapHubOverhaul.kt`, `CrossHubSynergyEngine.kt` | GROW → Learning Roadmap (6 domains + custom modal; Phase 4 editorial upgrade, zero kickers) | `MUST PRESERVE` |
| `mindmap` | Mind Map | `MindMapSection.kt`, `MindMapEngine.kt` | GROW → Outline default (Phase 5) + Hierarchy & Constellation toggles preserved | `MUST PRESERVE` |
| `body` | Calisthenics / Body & Fuel | `GrowthHubBodyAndMindMap.kt`, `WorkoutScienceEngine.kt`, `WellnessAndNutritionEngine.kt` | GROW → Body & Fuel (5 dietary prefs + meals + workouts) | `MUST PRESERVE` |
| `studio` | Transformation | `BecomingStudioSection.kt`, `BecomingEngine.kt` | GROW → Becoming Studio | `MUST PRESERVE` |
| `lab` | Progression Lab | `ProgressionLabOverhaul.kt` | GROW → Progression Lab | `MUST PRESERVE` |
| `recall` | Feynman Recall | `FeynmanRecallSection.kt`, `FeynmanEngine.kt`, `Sm2SpacedRepetitionEngine.kt` | GROW → Learning / Recall | `MUST PRESERVE` |
| `library` | Library | `GrowthScreen.kt`, `LibraryResourceEngine.kt`, `CourseAndLearningProgressionEngine.kt` | GROW → Learning / Library | `MUST PRESERVE` |
| `exploration` | Explorations (*Things I Want To Do*) | `GrowthScreen.kt` | **Independent wishlist** (Phase 4 search/filter/editorial; optional conversion preserved) | `MUST PRESERVE` |
| `compounding` | Compounding | `GrowthScreen.kt` | GROW / REFLECT | `MUST PRESERVE` |
| `virtues` | Franklin Virtues | `GrowthVirtuesAndModals.kt`, `VirtueEngine.kt` | GROW / REFLECT | `MUST PRESERVE` |
| `life_atlas` | Life Atlas | `LifeAtlasSection.kt`, `LifeAtlasWorkspaceModals.kt`, `LifeAtlasEngine.kt` | GROW → 12-realm tracker | `MUST PRESERVE` |

*Also preserve:* `FieldbookSection.kt` + `FieldbookModals.kt` (`FieldbookEngine.kt`), `ElevatedWellbeingAndImpactHubs.kt`, `SkillWorkspaceAndLedgerViews.kt` (`SkillMasteryLedgerEngine.kt`), `RelationshipEngine.kt`.

---

## 3. Core Subsystems & Technical Contracts

| Subsystem | Key Files | Protected Details |
|---|---|---|
| **Room Database & Persistence** | `data/AppDatabase.kt`, `Entities.kt`, `SanctuaryDao.kt`, `SanctuaryRepository.kt`, `SettingsDataStore.kt` | Schema v5 (`schemas/.../5.json`); migrations `1→2→3→4→5` (`companion_stores`, `ecosystem_feed`). Zero destructive resets. |
| **Security & Encryption** | `data/AndroidKeystoreJournalCipher.kt`, `JournalTextCipher.kt`, `PinSecurityAndBackupEngine.kt`, `EncryptedBackupAndCopilotEngine.kt`, `BiometricAuthHelper.kt`, `PinLockScreen.kt`, `ScreenSecurityEffect.kt`, `BackupSafManager.kt` | Android Keystore, PBKDF2 PIN, biometric gate, `.scb` encrypted backup & `.json` export, `allowBackup="false"`, `usesCleartextTraffic="false"`. |
| **Alarms & Direct Boot** | `alarms/AlarmChannelManager.kt`, `AlarmKlaxonPlayer.kt`, `AlarmReceiver.kt`, `AlarmRingingService.kt`, `AlarmScheduleGateway.kt`, `AlarmWatchdogWorker.kt`, `BootReceiver.kt`, `DeviceProtectedAlarmStore.kt`, `DeviceSelfTestRunner.kt`, `HardAlarmActivity.kt`, `NativeAlarmScheduler.kt`, `NudgeAlarmWorker.kt` | Direct Boot aware receivers/service/activity, `mediaPlayback` foreground service, full-screen intent, exact alarms, zero `SYSTEM_ALERT_WINDOW`. |
| **App Shortcuts & Deep Links** | `res/xml/shortcuts.xml`, `AndroidManifest.xml`, `MainActivity.kt` | `extra_open_route` / `extra_open_hub` for 4 shortcuts; `cairn://auth/callback` OAuth PKCE callback; MCP URIs (`cairn://today/overview`, `cairn://timeblocks/today`, `cairn://goals/roadmap`, `cairn://learning/due`, `cairn://plugins/registry`). |
| **Widget** | `widget/SelfCareHeroWidgetProvider.kt`, `res/xml/self_care_widget_info.xml` | Exported `APPWIDGET_UPDATE` receiver. |
| **Time Blocking Engine** | `TimeBlockingEngine.kt`, `TimeBlockLifecycleEngine.kt`, `TimeBlockingAlmanacEngine.kt`, `TimeBlockingAnalytics.kt`, `CircadianSleepEngine.kt`, `UnifiedAgendaAndHorizonEngine.kt`, `Square24HourDayGrid.kt` | Chronological timeline default (Phase 3), `Square24HourDayGrid` preserved as `24h Grid` toggle, AM/PM & overnight, planned vs actual separation, sub-blocks, mandatory check-in, hard alarm flag, unplanned time logs, split range, day shutdown, whole-day notes, circadian bands. *(Engines preserved intact; only dead unused screen reads removed.)* |
| **AI Hub, Harness & OAuth** | `AiCommandCenterScreen.kt`, `studio/AiHubV3Screen.kt`, `CairnAgentHarnessEngine.kt`, `CloudAiHubEngine.kt`, `DirectAiTransportClient.kt`, `ManualAiHandoffEngine.kt`, `harness/*` | Direct Gemini/BYOK/OpenRouter PKCE/OpenCode/Goose/Ollama/offline harness, `Freefall`/`OpenSky`/`Spacedive`, `MultiAgentSwarmEngine`, `UniversalToolCallParser`, `McpProtocolKernel` *(Phase 7: safe Elvis fallback in `OpenSourceHarnessClient.kt:151`, zero `!!` repo-wide)*. |
| **Plugins & Studio v3** | `plugins/*`, `plugins/studio/*`, `PluginsScreens.kt`, `PluginVisualEditorScreen.kt`, `PluginWorkspaceV2Screens.kt`, `studio/PluginHubV3Screen.kt`, `studio/StudioCanvasV3Screen.kt` | Sandboxed schemas, draft importer, Theme/Font/Media packs, Visual Builder, Studio Blueprint undo/redo. |
| **Modals & Toolkit** | `TodayModals.kt`, `GlobalModals.kt`, `LifeToolkitModal.kt`, `RewardStoreModal.kt`, `EcosystemFeedSheet.kt`, `OemBatteryGuideDialog.kt` | Breath pacer, urge surfing toolkit, reward store, ecosystem undo feed, OEM battery guide. |
| **Appearance & Customization** | `ThemePresets.kt`, `Theme.kt`, `Color.kt`, `Type.kt`, `ThemeAndSafeguardsPanels.kt` | Preset switching, density (`comfortable`/`compact`/`spacious`), border radius, custom accent, font family/scale, reduced motion, haptics, sound, per-screen overrides. |

---

## 4. Existing Test-Contract Tokens (Keep Intact Unless Jointly Updated)
- `RemindersScreen.kt`: `toggleQuickAlertActive(`, `toggleQuickAlertDeliveryMode(`
- `ThemeAndSafeguardsPanels.kt`: `appState.lockReviews ?: false`
- `SettingsScreen.kt`: `resolvedFontScale`, `resolvedMotionRuntime`
- `TodayScreen.kt`: `viewModel.setBreathPacerOpen(true)`, `BoundFederatedPluginSearchSection`, NO `BreathPacerDialog(`
- `FieldbookSection.kt`: `LiveRegionMode.Polite`, `key = { row -> row.joinToString("_") { it.id } }`
- `CairnDesignKit.kt`: `CairnDomainTabStrip(`, `CairnSubTabBar(`, `CairnSectionTitle(`, `CairnStatPill(`, `heightIn(min = 48.dp)`, `Role.Tab`
- `WholeAppOverhaulAndRoutingTest`: zero forbidden academic jargon tokens.
