# Batch 2 Triage & Fix Register — Issues `#41` to `#80` (80 / 367)

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Master List:** [`OPEN_ISSUES_BATCH_PLAN.md`](OPEN_ISSUES_BATCH_PLAN.md) (`open-issues-snapshot.json`)
- **Date:** `2026-12-24`
- **Verification Constraint:** Local container has no JDK 17, Android SDK 36, `adb`, `/dev/kvm`, or authenticated GitHub token. Statuses distinguish **verified in current source** vs **changed now** vs **protected invariant** vs **requires JDK 17 / emulator CI confirmation before closing**.

## Summary of Batch 2 (40 Issues)

| Status | Count | Meaning |
|---|---:|---|
| `HARDENED_NOW` | 10 | Live null-safety hardening applied to `SelfCareHeroWidgetProvider.kt` (`IntArray?` check on platform `getAppWidgetIds`) and `CairnUiTestDriver.kt` (always return vertical `LazyColumn` to index `0` when a target isn't visible yet so off-screen top `CairnDomainTabStrip`s are rediscovered, plus axis-aware fallback swipe cap raised `2 -> 4`). |
| `ALREADY_FIXED_IN_HEAD` | 21 | Root cause verified fixed in current repository source; ready to close once next CI run confirms green. |
| `PROTECTED_INVARIANT_NEEDS_CI_VERIFY` | 1 | `#66` touches protected cryptography (`PinSecurityAndBackupEngine.kt`, `AGENTS.md` §5); left untouched and flagged for JDK 17 / API 34+ emulator diagnosis. |
| `NEEDS_CI_VERIFY` | 8 | Code paths checked and consistent in source, but require API 26/31/35 emulator or chaos-runner confirmation before closing. |

## Issue-by-Issue Pinpoint Table

| # | Sev | Source / Area | Pinpoint Location / Signature | Status | Evidence / Action |
|---:|---|---|---|---|---|
| `#41` | MEDIUM | `android_emulator` | `cloudAiHubSsrfAndEnvVarValidationF` | `ALREADY_FIXED_IN_HEAD` | `CloudAiHubEngine.kt:543–670` blocks private/metadata IPv4/IPv6, non-HTTPS (non-loopback), octal/hex IPs, userInfo, and enforces `isSafeEnvVarName` regex. |
| `#42` | MEDIUM | `android_emulator` | `directAiTransportGeminiErrorMatrix` | `ALREADY_FIXED_IN_HEAD` | `DirectAiTransportClient.kt:221–232` throws `IllegalStateException` for empty Gemini `candidates: []`. |
| `#43` | MEDIUM | `android_emulator` | `mcpProtocolKernelListsToolsResourc` | `ALREADY_FIXED_IN_HEAD` | `McpProtocolKernel.kt:691–711` checks `isLocalBridgeUrl()` (strict loopback allowlist `localhost`/`127.0.0.1`/`10.0.2.2`/`::1`, no userInfo/whitespace/control chars) and falls back to `http://127.0.0.1:8787/mcp`. |
| `#44` | MEDIUM | `android_emulator` | `aiHubRapidProviderSwitchingLoo` (`Cannot navigate to ai_hub`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` checks `graphReady` before calling `navController.navigate(...)`. |
| `#45` | MEDIUM | `android_emulator` | `alarmReceiverIgnoresSpoofedAct` (`UncaughtExceptionsBeforeTest`) | `HARDENED_NOW` | `AlarmReceiver.kt` hardened with 5 `as? NotificationManager` casts (Batch 1) + `BootReceiver.runWithWakeLockAndFinish` guards `pendingResult?.finish()`. |
| `#46` | MEDIUM | `android_emulator` | `heavyMultiDomainDatasetRenders` (`Cannot navigate to timeblocking`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` checks `graphReady` before navigating. |
| `#47` | MEDIUM | `android_emulator` | `widgetProviderIgnoresSpoofedAc` (`NullPointerException`) | `HARDENED_NOW` | `SelfCareHeroWidgetProvider.kt:28–29` now types platform `getAppWidgetIds(...)` as `IntArray?` and checks `!ids.isNullOrEmpty()`; `pendingResult?.finish()` already null-safe at line 87. |
| `#48` | CRITICAL | `android_emulator` | `widgetProviderIgnoresSpoofedAc` (`Process crashed.`) | `HARDENED_NOW` | Same root cause as `#47` (`SelfCareHeroWidgetProvider.kt:28–29`). |
| `#49` | HIGH | `logcat` | `E TestRunner: Suppressed: java.lang.NullPointerException` | `HARDENED_NOW` | Duplicate logcat trace of `#47`/`#48` (`SelfCareHeroWidgetProvider.kt` / `AlarmReceiver.kt`). |
| `#50` | HIGH | `logcat` | `W AndroidJUnitRunner: java.lang.NullPointerException` | `HARDENED_NOW` | Duplicate logcat trace of `#47`/`#48`. |
| `#51` | MEDIUM | `android_emulator` | `aiHubByokVaultNeverLeaksOpenRouterModelsWhenS` (`Cannot navigate to ai_hub`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` guards `graphReady` before navigating. |
| `#52` | MEDIUM | `android_emulator` | `securityPoliciesBlockSsrfPrivateAddressesRe` (API 35 dup of `#37`) | `ALREADY_FIXED_IN_HEAD` | `CloudAiHubEngine.kt:543–670` + `OpenRouterOAuthHelper.kt:80` `SAFE_OAUTH_CODE_REGEX` (`8..512`). |
| `#53` | MEDIUM | `android_emulator` | `quickAddSpeedDialAndMoreOptionsSheetRouteToAiCopilot` (`Close action sheet` timeout, dup of `#38`) | `NEEDS_CI_VERIFY` | `GlobalModals.kt:159` exposes `contentDescription = "Close action sheet"` on 48dp button; verify animation timing on API 31/35 emulator. |
| `#54` | MEDIUM | `android_emulator` | `themeTogglePersistsAcrossRecreationAndDeepLinkOpensA` (`Cannot navigate to ai_hub`, dup of `#39`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` guards `graphReady` before navigating. |
| `#55` | MEDIUM | `android_emulator` | `deviceProtectedAlarmStoreRecoversFrom` (API 35 dup of `#40`) | `ALREADY_FIXED_IN_HEAD` | `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt:207–210` now seeds `.bak` explicitly before corrupting primary. |
| `#56` | MEDIUM | `android_emulator` | `cloudAiHubSsrfAndEnvVarValidationF` (API 35 dup of `#41`) | `ALREADY_FIXED_IN_HEAD` | Same verified guard in `CloudAiHubEngine.kt:543–670`. |
| `#57` | MEDIUM | `android_emulator` | `directAiTransportGeminiErrorMatrix` (API 35 dup of `#42`) | `ALREADY_FIXED_IN_HEAD` | Same verified guard in `DirectAiTransportClient.kt:221–232`. |
| `#58` | MEDIUM | `android_emulator` | `mcpProtocolKernelListsToolsResourc` (API 35 dup of `#43`) | `ALREADY_FIXED_IN_HEAD` | Same verified guard in `McpProtocolKernel.kt:691–711`. |
| `#59` | MEDIUM | `android_emulator` | `aiHubRapidProviderSwitchingLoo` (API 35 dup of `#44`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` guards `graphReady` before navigating. |
| `#60` | MEDIUM | `android_emulator` | `alarmReceiverIgnoresSpoofedAct` (`NullPointerException`, API 35 dup of `#45`) | `HARDENED_NOW` | Same hardening in `AlarmReceiver.kt` (Batch 1) & `SelfCareHeroWidgetProvider.kt`. |
| `#61` | MEDIUM | `android_emulator` | `heavyMultiDomainDatasetRenders` (API 35 dup of `#46`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` guards `graphReady` before navigating. |
| `#62` | CRITICAL | `chaos_harness` | `CHAOS:process_death_relaunch` (missing `['Cairn', 'Small stones, steady days.']`) | `NEEDS_CI_VERIFY` | `verify_uiautomator_screen.py:89` matches `TodayNavigationEngine.kt:134,213`; verify cold-start relaunch settling / PIN gate state on API 31/35 chaos harness. |
| `#63` | HIGH | `logcat` | `E TestRunner: java.lang.NullPointerException` (API 35 dup of `#49`) | `HARDENED_NOW` | Duplicate logcat trace of `#47`/`#60`. |
| `#64` | MEDIUM | `android_emulator` | `mediaValidationPolicyFuzzCover` | `NEEDS_CI_VERIFY` | `MediaAndSoundPolicy.kt:187–286` verified (`image/png`, `image/jpeg`, `image/webp`, `audio/mpeg`, `MIN=16`, `MAX=4096`, `MAX_AUDIO_BYTES=15MiB`, `MAX_ICON_BYTES=5MiB`); confirm on API 31/35 emulator. |
| `#65` | MEDIUM | `android_emulator` | `backupEngineRejectsEmptyMalforme` (`Tampered checksum`) | `ALREADY_FIXED_IN_HEAD` | Test lines 220–233 now assert `checksumVerified == false`, `integritySource == "failed"`, and `commitValidatedImport` returns failure without overwriting `coins`. |
| `#66` | MEDIUM | `android_emulator` | `pinSecurityHashVerifyAndRateLimi` (`InvalidKeySpecException`) | `PROTECTED_INVARIANT_NEEDS_CI_VERIFY` | Protected invariant (`AGENTS.md` §5): `PinSecurityAndBackupEngine.kt` cryptography (PBKDF2WithHmacSHA256) was NOT modified. Re-test on API 34/35 emulator and capture full stack trace/provider cause before any approved security change. |
| `#67` | MEDIUM | `android_emulator` | `timeBlockingAlmanacEngineDayRhyt` | `NEEDS_CI_VERIFY` | `TimeBlockingAlmanacEngine.kt:132,270–305` sums `plannedMinutes=105`, `focusedMinutes=75`, `recoveryMinutes=30` cleanly; verify on API 31/35 emulator. |
| `#68` | MEDIUM | `android_emulator` | `aiHubAllFiveTabsAndSlashCommandsWorkW` (`Cannot navigate to ai_hub`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` guards `graphReady` before navigating. |
| `#69` | MEDIUM | `android_emulator` | `allFourteenGrowthHubsLaunchRenderAndS` (`Cannot navigate to growth`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` guards `graphReady` before navigating. |
| `#70` | MEDIUM | `android_emulator` | `allTwelveRoutesLaunchAndSurviveRecrea` (`Cannot navigate to timeblocking`) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` guards `graphReady` before navigating. |
| `#71` | CRITICAL | `chaos_harness` | `CHAOS:route:timeblocking` (missing `['Time Blocking', 'Planned vs actual timeline']`) | `NEEDS_CI_VERIFY` | `verify_uiautomator_screen.py:91` matches `TodayNavigationEngine`; verify deep-link render timing on API 31/35 chaos harness. |
| `#72` | MEDIUM | `android_emulator` | `growthAllFourPillarsAndNestedSubTabsC` (`Role.Tab 'Compounding'`) | `ALREADY_FIXED_IN_HEAD` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt:225–226` now uses `requireClickText(composeRule, hubLabel, substring = false)` instead of `requireClickTab`. |
| `#73` | MEDIUM | `android_emulator` | `insightsAllSixTabsAndDeepAnalyticsSub` (`Role.Tab 'Themes & UI'`) | `HARDENED_NOW` | `InsightsScreen.kt:248` defines tab in `CairnDomainTabStrip` (`LazyRow` inside `LazyColumn`). Fixed `CairnUiTestDriver.kt:446–457` so scrolled-off top `LazyRow` tab strips are always reached via `performScrollToIndex(0)` on the outer `LazyColumn`. |
| `#74` | MEDIUM | `android_emulator` | `moreOptionsShowsLockAppNowWhenPinEnab` (`Failed to inject touch input.`) | `NEEDS_CI_VERIFY` | `AppShellChrome.kt:719` defines `"Lock App Now"`; transient API 26 input injection flake — confirm on emulator CI. |
| `#75` | MEDIUM | `android_emulator` | `remindersAllFourTabsAndSubFiltersCycl` (`'Default: Hard Lockscreen'`) | `NEEDS_CI_VERIFY` | `RemindersScreen.kt:308` renders `"Default: Hard Lockscreen"` chip inside `Health Check`; `CairnUiTestDriver.kt:472` fallback swipe cap raised `2 -> 4`. Confirm on API 26/31 emulator. |
| `#76` | MEDIUM | `android_emulator` | `settingsAllSevenTabsCycleCleanlyAndSu` (`Role.Tab 'Self-Test'`) | `HARDENED_NOW` | `SettingsScreen.kt:214` defines `"Self-Test"` in `CairnDomainTabStrip`; fixed by `CairnUiTestDriver.kt:446–457` (`LazyColumn` index `0` recovery + `4` swipe cap). |
| `#77` | MEDIUM | `android_emulator` | `settingsAppearanceAndDataPrivacyNeste` (`Role.Tab 'Data & Privacy'`) | `HARDENED_NOW` | `SettingsScreen.kt:213` defines `"Data & Privacy"` in `CairnDomainTabStrip`; scrolled off-screen after clicking `"Screens & Tags"` in `Appearance` sub-tab — fixed by `CairnUiTestDriver.kt:446–457`. |
| `#78` | MEDIUM | `android_emulator` | `square24HourDayGridOccupiedAndOpenHou` (`open hour` tile) | `NEEDS_CI_VERIFY` | `Square24HourDayGrid.kt:408` sets `"$labelText, open hour. Tap to schedule a block."`; `CairnUiTestDriver.kt:472` fallback swipe cap raised `2 -> 4`. Confirm on API 26/31 emulator. |
| `#79` | MEDIUM | `android_emulator` | `timeBlockingAllFiveAlmanacTabsAndDate` (`'Next day'`) | `ALREADY_FIXED_IN_HEAD` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt:156` now clicks `"Next date"` (matching UI copy). |
| `#80` | MEDIUM | `jvm_unit` | `cairnAnd034_bootReceiverEnforcesExplicitActionAl` | `ALREADY_FIXED_IN_HEAD` | `BootReceiver.kt` enforces `SUPPORTED_ACTIONS`, `wakeLock.release()`, and `pendingResult?.finish()`. Needs JDK 17 unit-test confirm. |
