# Feature Inventory

High-level functional map of **Cairn** (`io.github.mobinis.cairn`). For exhaustive screen-by-screen traceability, see [CAIRN_WHOLE_APP_INVENTORY.md](CAIRN_WHOLE_APP_INVENTORY.md) and [CAIRN_REQUIREMENTS_TRACEABILITY.md](CAIRN_REQUIREMENTS_TRACEABILITY.md).

| Area | Key Screens / Engines | Primary Risk |
|---|---|---|
| Home / Today | `TodayScreen.kt`, `AppShellChrome.kt`, `SanctuaryMoreMenuSheet` | Navigation regression, quick-add sheet, dark/light theme |
| Time Blocking (24h Blocks) | `TimeBlockingScreen.kt`, `Square24HourDayGrid.kt`, `TimeBlockLifecycleEngine.kt` | Cross-date combine corruption, schedule drift, dense touch targets |
| Growth & Domains | `GrowthScreen.kt`, `MindMapSection.kt`, `FeynmanRecallSection.kt` | Icon fallback safety, mastery/state persistence |
| Reflect & Journal | `ReflectScreen.kt`, `InsightsScreen.kt`, `UrgeSurfingScreen.kt` | At-rest encryption, PIN gate bypass, secret leakage |
| Alarms & Direct Boot | `NativeAlarmScheduler.kt`, `DeviceProtectedAlarmStore.kt`, `AlarmWatchdogWorker.kt`, `NudgeAlarmWorker.kt`, `BootReceiver.kt`, `DeviceSelfTestRunner.kt` | Silent alarm drop, corrupt DE snapshot wipe, spoofed broadcasts |
| AI Hub & Providers | `AiHubV3Screen.kt`, `ProviderModelCatalog.kt`, `OpenRouterOAuthHelper.kt`, `DirectAiTransportClient.kt`, `OpenSourceHarnessClient.kt`, `CloudAiHubEngine.kt` | Cross-provider OpenRouter model leakage, SSRF, secret echo, redirect theft, OAuth URI tampering |
| Settings, Media & Backups | `SettingsScreen.kt`, `BackupSafManager.kt`, `MediaAndSoundPolicy.kt`, `ThemeAndSafeguardsPanels.kt`, `EncryptedBackupCodec.kt` | Missing image/file picker crash (`ActivityNotFoundException`), OOM on corrupt image, `.scb` tamper handling |
| Security & Persistence | `AppDatabase.kt` (Room v5), `AndroidKeystoreJournalCipher.kt`, `PinLockScreen.kt`, `PinAttemptLimiter.kt`, `SanctuaryRepository.kt` | Migration data loss (v2→v5), fail-open vault wipe, PIN lockout bypass |
| Web Preview Companion | `src/engines/*`, `src/App.tsx` | Pure engine regressions (`npm test`) |
