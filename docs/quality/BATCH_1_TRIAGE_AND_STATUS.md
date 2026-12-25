# Batch 1 Triage & Fix Register — Issues `#1` to `#40` (40 / 367)

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Master List:** [`OPEN_ISSUES_BATCH_PLAN.md`](OPEN_ISSUES_BATCH_PLAN.md) (`open-issues-snapshot.json`)
- **Date:** `2026-12-24`
- **Verification Constraint:** Local container has no JDK 17, Android SDK 36, `adb`, `/dev/kvm`, or authenticated GitHub token. Statuses distinguish **verified in current source** vs **changed now** vs **requires JDK 17 / emulator CI confirmation before closing**.

## Summary of Batch 1 (40 Issues)

| Status | Count | Meaning |
|---|---:|---|
| `HARDENED_NOW` | 5 | Live null-safety hardening applied to `AlarmReceiver.kt` (`as? NotificationManager` replacing unchecked casts across 5 lines). |
| `ALREADY_FIXED_IN_HEAD` | 15 | Root cause verified fixed in current repository code; ready to close once next CI run confirms clean. |
| `STALE_WRAPPER_NOISE` | 11 | Duplicate Gradle wrapper/task summary lines (`> Task :app:... FAILED`, `Execution failed`, `ZERO_TESTS_EXECUTED`) from old failed compiles that already pass APK build in CI `#51599142789`. |
| `NEEDS_CI_VERIFY` | 9 | Historical Robolectric/emulator failures whose code paths are present and guarded; must be confirmed on JDK 17 Gradle / API 31 emulator before closing. |

## Issue-by-Issue Pinpoint Table

| # | Sev | Run | Pinpoint Location / Signature | Status | Evidence / Action |
|---:|---|---:|---|---|---|
| `#1` | HIGH | `50674983396` | `ZERO_TESTS_EXECUTED` | `STALE_WRAPPER_NOISE` | Caused by old compile failure (`#5`/`#6`); CI `#51599142789` compiled both APKs cleanly. |
| `#2` | CRITICAL | `50674983396` | `> Task :app:compileDebugKotlin FAILED` | `STALE_WRAPPER_NOISE` | Wrapper line for `#5`/`#6`. |
| `#3` | CRITICAL | `50674983396` | `Execution failed for task ':app:compileDebugKotlin'` | `STALE_WRAPPER_NOISE` | Wrapper line for `#5`/`#6`. |
| `#4` | CRITICAL | `50674983396` | `FAILURE: Build failed with an exception.` | `STALE_WRAPPER_NOISE` | Wrapper line for `#5`/`#6`. |
| `#5` | CRITICAL | `50674983396` | `ProviderModelCatalog.kt:128` non-exhaustive `when` | `ALREADY_FIXED_IN_HEAD` | Line 136 now has `else -> fromCatalog("openai")` and all `DirectAiProviderKind` arms covered. |
| `#6` | CRITICAL | `50674983396` | `RemindersScreen.kt:1271` unresolved `viewModel` | `ALREADY_FIXED_IN_HEAD` | Line 1271 now uses `onToast`/`audioLauncher`; zero unresolved `viewModel` reference. |
| `#7` | CRITICAL | `50744689810` | `> Task :app:compileDebugUnitTestKotlin FAILED` | `STALE_WRAPPER_NOISE` | Wrapper line for `#9`/`#10`. |
| `#8` | CRITICAL | `50744689810` | `Execution failed for task ':app:compileDebugUnitTestKotlin'` | `STALE_WRAPPER_NOISE` | Wrapper line for `#9`/`#10`. |
| `#9` | CRITICAL | `50744689810` | `ComposeHubsAndFormsRobolectricTest.kt:37` `selectGrowthHub` | `ALREADY_FIXED_IN_HEAD` | `SanctuaryViewModel.kt:914` defines `fun selectGrowthHub(hub: GrowthHub)`. |
| `#10` | CRITICAL | `50744689810` | `DirectAiAndViewModelHardeningTest.kt:173` `FINANCE_ADMIN` | `ALREADY_FIXED_IN_HEAD` | Replaced with `LifeRealm.MONEY_ASSETS`; zero references to `FINANCE_ADMIN`. |
| `#11` | CRITICAL | `50747792550` | `CairnAiProvidersAndAdversarialInstrumentationTest.kt:208` `customRedactions` | `ALREADY_FIXED_IN_HEAD` | `CloudAiHubEngine.kt:134` defines `val customRedactions: List<String> = emptyList()`. |
| `#12` | CRITICAL | `50747792550` | `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt:208` `nowMs` | `ALREADY_FIXED_IN_HEAD` | `DeviceProtectedAlarmStore.kt:202` `savePlan` accepts `nowMs`. |
| `#13` | CRITICAL | `50747792550` | `CairnWholeAppDataAndPersistenceVariationsInstrumentationTest.kt:69` `getStateVaultSync` | `ALREADY_FIXED_IN_HEAD` | Test line 69 now calls `getPrimaryVaultSync()`. |
| `#14` | CRITICAL | `50747792550` | `> Task :app:compileDebugAndroidTestKotlin FAILED` | `STALE_WRAPPER_NOISE` | Wrapper line for `#11`–`#13`. |
| `#15` | CRITICAL | `50747792550` | `Execution failed for task ':app:compileDebugAndroidTestKotlin'` | `STALE_WRAPPER_NOISE` | Wrapper line for `#11`–`#13`. |
| `#16` | CRITICAL | `50796713650` | `> Task :app:testDebugUnitTest FAILED` | `STALE_WRAPPER_NOISE` | Wrapper line for `#18`–`#21`. |
| `#17` | CRITICAL | `50796713650` | `Execution failed for task ':app:testDebugUnitTest'` | `STALE_WRAPPER_NOISE` | Wrapper line for `#18`–`#21`. |
| `#18` | MEDIUM | `50796713650` | `ComposeHubsAndFormsRobolectricTest#fieldbookOverlay...` (`UncaughtExceptionsBeforeTest`) | `NEEDS_CI_VERIFY` | Cascading leak from prior test in old run; re-verify under `prepareRobolectricDeps` + `robolectric.offline=true`. |
| `#19` | MEDIUM | `50796713650` | `ComposeHubsAndFormsRobolectricTest#becomingStudio...` (2 `"Neuroplasticity"` nodes) | `ALREADY_FIXED_IN_HEAD` | Test line 169 now uses `onAllNodesWithText("Neuroplasticity", substring = true).onFirst()`. |
| `#20` | MEDIUM | `50796713650` | `ComposeHubsAndFormsRobolectricTest#growthLibrary...` (2 `"Courses"` nodes) | `ALREADY_FIXED_IN_HEAD` | Test line 220 now uses `onNodeWithContentDescription("Courses")`. |
| `#21` | MEDIUM | `50796713650` | `DirectAiAndViewModelHardeningTest#nBug08...` (10s timeout) | `NEEDS_CI_VERIFY` | Needs JDK 17 Robolectric run after heap/offline fixes (`EL-050`/`EL-052`). |
| `#22` | MEDIUM | `50799784536` | `RoomMigrationContractTest#migrate2To5...` (identity hash) | `NEEDS_CI_VERIFY` | Protected `5.json` hash is `09205b0892ad3aba1e7b7ea51d981e92`; verify under JDK 17 `room-testing`. |
| `#23` | MEDIUM | `50799784536` | `SanctuaryViewModelCoreAndPersistenceTest#quickAdd...` (10s timeout) | `NEEDS_CI_VERIFY` | Re-verify under JDK 17 Robolectric after `AppDatabase.resetInstanceForTesting()`. |
| `#24` | MEDIUM | `50799784536` | `VaultImportSafeguardTest#companionStoreDecryptBlock...` | `NEEDS_CI_VERIFY` | Re-verify under JDK 17 Robolectric (`CairnTestFixtures.resetRobolectricAppStorage`). |
| `#25` | MEDIUM | `50799784536` | `VaultImportSafeguardTest#viewModelCommitPendingImportBlocks...` | `NEEDS_CI_VERIFY` | Same as `#24`. |
| `#26` | MEDIUM | `50799784536` | `VaultImportSafeguardTest#viewModelRestoreLastPreImportSnapshot...` | `NEEDS_CI_VERIFY` | Same as `#24`. |
| `#27` | MEDIUM | `50799784536` | `VaultImportSafeguardTest#viewModelRestoreLocalSnapshotBlocks...` (`no such table: alarm_reminders`) | `ALREADY_FIXED_IN_HEAD` | `CairnTestFixtures.resetRobolectricAppStorage` now calls `AppDatabase.resetInstanceForTesting()`. Needs CI confirm. |
| `#28` | MEDIUM | `50799784536` | `VaultImportSafeguardTest#viewModelRestoreLocalSnapshotBlocksWhenVault...` (`no such table: state_vault`) | `ALREADY_FIXED_IN_HEAD` | Same singleton DB reset fix as `#27`. Needs CI confirm. |
| `#29` | MEDIUM | `50799784536` | `VaultImportSafeguardTest#viewModelSyncTokenRestore...` (`no such table: state_vault`) | `ALREADY_FIXED_IN_HEAD` | Same singleton DB reset fix as `#27`. Needs CI confirm. |
| `#30` | CRITICAL | `50807224963` | `FATAL: NullPointerException` at `AlarmReceiver.kt:37` | `HARDENED_NOW` | `BootReceiver.runWithWakeLockAndFinish` guards `pendingResult?.finish()`, plus 5 `as? NotificationManager` guards added today in `AlarmReceiver.kt`. |
| `#31` | HIGH | `50807224963` | `D MonitoringInstr: java.lang.NullPointerException` | `HARDENED_NOW` | Duplicate logcat line of `#30` (`AlarmReceiver`). |
| `#32` | HIGH | `50807224963` | `E MonitoringInstr: java.lang.NullPointerException` | `HARDENED_NOW` | Duplicate logcat line of `#30` (`AlarmReceiver`). |
| `#33` | HIGH | `50807224963` | `E System: IllegalStateException: Binder has been finalized!` | `NEEDS_CI_VERIFY` | Framework GC warning on emulator; confirm gone after API 31 run. |
| `#34` | HIGH | `50807224963` | `E TestRunner: Suppressed: java.lang.NullPointerException` | `HARDENED_NOW` | Duplicate logcat line of `#30` (`AlarmReceiver`). |
| `#35` | HIGH | `50807224963` | `W AndroidJUnitRunner: java.lang.NullPointerException` | `HARDENED_NOW` | Duplicate logcat line of `#30` (`AlarmReceiver`). |
| `#36` | MEDIUM | `50807224963` | `Cannot navigate to ai_hub. Navigation graph has not been set` (Chaos test) | `ALREADY_FIXED_IN_HEAD` | `MainActivity.kt:429–431` checks `graphReady` before `navController.navigate(...)`. |
| `#37` | MEDIUM | `50807224963` | `securityPoliciesBlockSsrfPrivateAddresses...` (`AssertionError`) | `ALREADY_FIXED_IN_HEAD` | `CloudAiHubEngine.kt:543–590` blocks metadata/private IPv4/non-HTTPS, and `OpenRouterOAuthHelper.kt:80` enforces `SAFE_OAUTH_CODE_REGEX` (`8..512`, matching `ok_1` reject vs `ok_code_1` accept). Needs CI confirm. |
| `#38` | MEDIUM | `50807224963` | `quickAddSpeedDial...` (`Close action sheet` timeout) | `NEEDS_CI_VERIFY` | `GlobalModals.kt:159` has `contentDescription = "Close action sheet"` on 48dp button; verify animation timing on API 31 emulator. |
| `#39` | MEDIUM | `50807224963` | `themeTogglePersistsAcrossRecreationAndDeepLinkOpensAiHub` | `ALREADY_FIXED_IN_HEAD` | Test now deep-links to `"plugins"` (line 100) and `MainActivity.kt:429–431` guards `graphReady`. |
| `#40` | MEDIUM | `50807224963` | `deviceProtectedAlarmStoreRecoversFrom...` | `ALREADY_FIXED_IN_HEAD` | Test lines 207–210 now seed `.bak` explicitly before corrupting primary (`AtomicFile.finishWrite()` deletes `.bak`). |

## Next Steps After Batch 1

1. Run the next GitHub Actions CI pass (with `EL-050`–`EL-053` + this `AlarmReceiver.kt` hardening pushed) to verify the 15 `ALREADY_FIXED_IN_HEAD`, 5 `HARDENED_NOW`, 11 `STALE_WRAPPER_NOISE`, and 9 `NEEDS_CI_VERIFY` issues.
2. Safe remote close rule: close `#1`–`#17`, `#19`–`#20`, `#27`–`#32`, `#34`–`#37`, `#39`–`#40` **only after** the corresponding CI lane passes green.
3. Ready to proceed to **Batch 2 (Issues `#42`–`#80`, 40 issues)** whenever you say go.
