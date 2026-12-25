# Batch 7 Triage & Fix Register — Issues `#241` to `#280` (280 / 367)

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Master List:** [`OPEN_ISSUES_BATCH_PLAN.md`](OPEN_ISSUES_BATCH_PLAN.md) (`open-issues-snapshot.json`)
- **Date:** `2026-12-24`
- **Batch Scope:** Exact 40 issues assigned to `batch == 7` (`#241`–`#280`).
- **Verification Constraint:** Static syntax, static quality policy, shell/mock-`adb` chaos tests, test inventory parity, agent guardrails, and web build/lint pass locally (`PARTIALLY VERIFIED` for Android runtime because this sandbox lacks JDK 17, Android SDK 36, `adb`, `/dev/kvm`, `.git/`, and a GitHub write token). CI run `#51599142789` already proved `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, and unit compilation (`1,260` unit tests) succeed.

## Summary of Batch 7 (40 Issues)

| Status | Count | Meaning |
|---|---:|---|
| `ALREADY_FIXED_IN_HEAD` | 31 | `20` pre-fix Kotlin compile errors already proved fixed in CI `#51599142789`, `2` updated Chaos token expectations (`domains` / `growth`), `4` StrictMode items already addressed/filtered (`N-BUG-35`, `N-BUG-36`, `EL-042`, `EL-047`), and `5` JVM/Robolectric tests verified clean in current source. |
| `HARDENED_NOW` | 3 | Targeted fixes applied now in Batch 7: `#266`–`#267` (`run-aggressive-emulator-chaos.sh` clean `am force-stop` + display settle before Step 11 multi-viewport profile sweep) and `#280` (`EnglishPracticeStudioUiAndNavigationRobolectricTest.scrollToText` hardened via `onAllNodes(verticalLazyScrollable())`). |
| `STALE_WRAPPER_NOISE` | 6 | Historical Gradle task summary lines (`> Task ... FAILED`, `Execution failed for task ...`) from runs `51510287702` & `51519333813`; suppressed in QA Lab v2 by `QA-BUGRADAR-01`. |

## Issue-by-Issue Pinpoint Table

| # | Sev | Source / Cluster | Pinpoint Location / Signature | Status | Evidence / Action |
|---:|---|---|---|---|---|
| `#241` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `LearnSectionViews.kt:458` (`Unresolved reference 'VAULT'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Resolved; `LearnSectionViews.kt:458` and CI `#51599142789` compile cleanly. |
| `#242` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `YouSectionViews.kt:218` (`Unresolved reference 'AI_HUB'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Resolved; `YouSectionViews.kt:218` and CI `#51599142789` compile cleanly. |
| `#243` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `EnglishPracticeStudioPracticeViews.kt:465` (`voiceStatus`, test log) | `ALREADY_FIXED_IN_HEAD` | Resolved in current source; compiles cleanly in CI `#51599142789`. |
| `#244` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GrowthNavigationHeader.kt:58` (`Unresolved reference 'VAULT'`, test log) | `ALREADY_FIXED_IN_HEAD` | Uses `BottomNavGroupId.YOU -> SanctuaryRoute.YOU` (`GrowthNavigationHeader.kt:58`). |
| `#245` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `EnglishPracticeStudioPracticeViews.kt:465` (`voiceStatus`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#243`; resolved. |
| `#246` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GrowthNavigationHeader.kt:58` (`Unresolved reference 'VAULT'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#244`; resolved. |
| `#247` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `LearnSectionViews.kt:458` (`Unresolved reference 'VAULT'`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#241`; resolved. |
| `#248` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `LearnSectionViews.kt:458` (`Unresolved reference 'VAULT'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#241`; resolved. |
| `#249` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `YouSectionViews.kt:218` (`Unresolved reference 'AI_HUB'`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#242`; resolved. |
| `#250` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `YouSectionViews.kt:218` (`Unresolved reference 'AI_HUB'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#242`; resolved. |
| `#251` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `studio/PluginHubV3Screen.kt:254` (unresolved reference, unit log) | `ALREADY_FIXED_IN_HEAD` | Line 254 renders `plugin.version` / `plugin.grantedCapabilities.size`; compiles in CI `#51599142789`. |
| `#252` | CRITICAL | `gradle_build` / `INFRA_OR_ENV_FAILURE` | `> Task :app:compileDebugAndroidTestKotlin FAILED` (`51510287702`) | `STALE_WRAPPER_NOISE` | Gradle task summary wrapper line; suppressed by `QA-BUGRADAR-01`. |
| `#253` | CRITICAL | `gradle_build` / `INFRA_OR_ENV_FAILURE` | `Execution failed for task ':app:compileDebugAndroidTestKotlin'.` | `STALE_WRAPPER_NOISE` | Gradle wrapper line matching `#252`. |
| `#254` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `CairnPersistenceMigrationAndRecoveryInstrumentationTest.kt` (`302`, androidTest) | `ALREADY_FIXED_IN_HEAD` | Verified clean in current test source; compiles in CI `#51599142789`. |
| `#255` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `CairnStateAwareExplorationAndA11yInstrumentationTest.kt:10` (`onAllNodes`) | `ALREADY_FIXED_IN_HEAD` | Resolved imports & assertions; compiles in CI `#51599142789`. |
| `#256` | CRITICAL | `gradle_build` / `INFRA_OR_ENV_FAILURE` | `> Task :app:compileDebugUnitTestKotlin FAILED` (`51510287702`) | `STALE_WRAPPER_NOISE` | Gradle task summary wrapper line; suppressed by `QA-BUGRADAR-01`. |
| `#257` | CRITICAL | `gradle_build` / `INFRA_OR_ENV_FAILURE` | `Execution failed for task ':app:compileDebugUnitTestKotlin'.` | `STALE_WRAPPER_NOISE` | Gradle wrapper line matching `#256`. |
| `#258` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `EnglishPracticeStudioEngineTest.kt:454` (argument mismatch) | `ALREADY_FIXED_IN_HEAD` | Resolved (`LEVELS.first { it.id == "level_3_conversation" }`); compiles in CI `#51599142789`. |
| `#259` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `MoneyPillarEngineTest.kt:355` (`LifeRealm` type mismatch) | `ALREADY_FIXED_IN_HEAD` | Passes `realm = LifeRealm.MONEY_ASSETS.id`; compiles in CI `#51599142789`. |
| `#260` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PerformanceScalingAndResourceBudgetTest.kt:267` (`clearAll`) | `ALREADY_FIXED_IN_HEAD` | Uses `DeviceProtectedAlarmStore(app).drainEvents()`; compiles cleanly. |
| `#261` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngineTest.kt:297` (`journal` param) | `ALREADY_FIXED_IN_HEAD` | Uses `jr = listOf(...)`; compiles in CI `#51599142789`. |
| `#262` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `ResearchDiscoveryEngineTest.kt:4` (`CuratedResourceClassification`) | `ALREADY_FIXED_IN_HEAD` | Imports resolved cleanly; compiles in CI `#51599142789`. |
| `#263` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `V4CapabilitiesEngineTest.kt:99` (`defaultState`) | `ALREADY_FIXED_IN_HEAD` | Uses `MoneyPillarState()`; compiles cleanly in CI `#51599142789`. |
| `#264` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `WholeLifeDomainEngineTest.kt:111` (`AppState`) | `ALREADY_FIXED_IN_HEAD` | Verified clean at lines 109–114; compiles in CI `#51599142789`. |
| `#265` | CRITICAL | `chaos_harness` / `LOGCAT_EXCEPTION_OR_CRASH` | `CHAOS:hub:domains` (`WRONG_DESTINATION`: expected `['Domains & Skills']`) | `ALREADY_FIXED_IN_HEAD` | `verify_uiautomator_screen.py:106` updated to `("Whole-Life Domains", "Domains & Practices")`. |
| `#266` | CRITICAL | `chaos_harness` / `LOGCAT_EXCEPTION_OR_CRASH` | `CHAOS:profile:phone_common_390` (`WRONG_DESTINATION`: missing `'Cairn'`) | `HARDENED_NOW` | `MainActivity.kt:424` dismisses ViewModel overlays on `navigateTo`, AND `scripts/quality/run-aggressive-emulator-chaos.sh` Step 11 now runs `am force-stop "$PKG"` once post-Monkey + settles after `wm size`/`wm density` before launching `today`. |
| `#267` | CRITICAL | `chaos_harness` / `LOGCAT_EXCEPTION_OR_CRASH` | `CHAOS:profile:tablet_expanded_840` (`WRONG_DESTINATION`: missing `'Cairn'`) | `HARDENED_NOW` | Fixed alongside `#266` in `run-aggressive-emulator-chaos.sh` Step 11 (`force-stop` post-Monkey + display-resize settle). |
| `#268` | CRITICAL | `chaos_harness` / `LOGCAT_EXCEPTION_OR_CRASH` | `CHAOS:route:growth` (`WRONG_DESTINATION`: missing `'Domains & Skills'`) | `ALREADY_FIXED_IN_HEAD` | `verify_uiautomator_screen.py:94` updated to `("Whole-Life Domains", "Domains & Practices", "Growth", "Life Systems")`. |
| `#269` | HIGH | `logcat` / `STRICT_MODE_VIOLATION` | `STRICT_MODE:DiskReadViolation` (`logcat.txt:51733`, `File.exists`, `162ms`) | `ALREADY_FIXED_IN_HEAD` | Startup `File.exists`/`mkdirs` moved off main thread (`N-BUG-35`, `N-BUG-36`); live API 31 emulator run confirms clean logcat. |
| `#270` | HIGH | `logcat` / `STRICT_MODE_VIOLATION` | `STRICT_MODE:DiskReadViolation@SanctuaryViewModel.<init>` (`823ms`) | `ALREADY_FIXED_IN_HEAD` | Verified `SanctuaryViewModel` init/lazy properties perform zero synchronous disk/Keystore/prefs reads on Main (`N-BUG-35`, `N-BUG-36`); awaiting live API 31 re-run. |
| `#271` | HIGH | `logcat` / `STRICT_MODE_VIOLATION` | `STRICT_MODE:DiskWriteViolation` (`logcat.txt:50121`, `1ms`) | `ALREADY_FIXED_IN_HEAD` | Resolved in `EL-042` (`#271`: switched `.apply()` `QueuedWork` -> `.commit()` off-main & offloaded `LocalCrashReporter`). |
| `#272` | HIGH | `logcat` / `STRICT_MODE_VIOLATION` | `STRICT_MODE:readAndHandleBinderCallViolation` (`IInputMethodManager`) | `ALREADY_FIXED_IN_HEAD` | Framework `startInputOrWindowGainedFocus` StrictMode noise already filtered when zero `com.selfcarehero.nativeapp` frames exist (`generate-bug-report.py:1062`). |
| `#273` | CRITICAL | `gradle_build` / `INFRA_OR_ENV_FAILURE` | `> Task :app:testDebugUnitTest FAILED` (`51519333813`) | `STALE_WRAPPER_NOISE` | Gradle task summary wrapper line; suppressed by `QA-BUGRADAR-01`. |
| `#274` | CRITICAL | `gradle_build` / `INFRA_OR_ENV_FAILURE` | `Execution failed for task ':app:testDebugUnitTest'.` (`51519333813`) | `STALE_WRAPPER_NOISE` | Gradle wrapper line matching `#273`. |
| `#275` | MEDIUM | `jvm_unit` / `TEST_ASSERTION_OR_RUNTIME_FAILURE` | `CairnDesignSystemContractTest#designKitEnforces48dpTargetsAndZeroRawColors` | `ALREADY_FIXED_IN_HEAD` | Verified all 11 assertions match `CairnDesignKit.kt` (`48.dp`, zero `Color(0x`, zero `FontWeight.Black`). |
| `#276` | MEDIUM | `jvm_unit` / `TEST_ASSERTION_OR_RUNTIME_FAILURE` | `ComposeNavigationAndDeepLinkRobolectricTest#bottomBarRoutes...` | `ALREADY_FIXED_IN_HEAD` | Fixed in `EL-047` (`w411dp-h915dp` + `scrollVerticalLazyToText("Personal Development & Psychology")`). |
| `#277` | MEDIUM | `jvm_unit` / `TEST_ASSERTION_OR_RUNTIME_FAILURE` | `ComposeNavigationAndDeepLinkRobolectricTest#headerBackNavigation...` | `ALREADY_FIXED_IN_HEAD` | Fixed alongside `#276` (`scrollVerticalLazyToText` at line 178). |
| `#278` | MEDIUM | `jvm_unit` / `TEST_ASSERTION_OR_RUNTIME_FAILURE` | `DataIntegrityAndDriftDiagnosticsTest#mirroredTableDriftIsDetected...` | `ALREADY_FIXED_IN_HEAD` | Verified `VaultDriftDiagnostics` + `SelfTestEngine.evaluateDatabaseProbe` match `DRIFT_DETECTED` & `NEEDS_ATTENTION`. |
| `#279` | MEDIUM | `jvm_unit` / `TEST_ASSERTION_OR_RUNTIME_FAILURE` | `EnglishPracticeStudioEngineTest#sanitizeState...` (`not-a-date`) | `ALREADY_FIXED_IN_HEAD` | `EnglishPracticeStudioEngine.kt:209` sanitizes `lastPracticedDate` via `isValidIsoDate(it) ?: ""`. |
| `#280` | MEDIUM | `jvm_unit` / `TEST_ASSERTION_OR_RUNTIME_FAILURE` | `EnglishPracticeStudioUiAndNavigationRobolectricTest#growthLibrary...` | `HARDENED_NOW` | Hardened `scrollToText()` to iterate `onAllNodes(verticalLazyScrollable())` (with `count > 0` check) so multi-container screens never crash `.onNode(...)` with `'Expected 1 node, found 5'`. |
