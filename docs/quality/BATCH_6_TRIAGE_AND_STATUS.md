# Batch 6 Triage & Fix Register — Issues `#201` to `#240` (240 / 367)

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Master List:** [`OPEN_ISSUES_BATCH_PLAN.md`](OPEN_ISSUES_BATCH_PLAN.md) (`open-issues-snapshot.json`)
- **Date:** `2026-12-24`
- **Batch Scope:** Exact 40 issues assigned to `batch == 6` (`#201`–`#240`).
- **Verification Constraint:** All 40 items are historical `KOTLIN_COMPILE_ERROR` findings (`36`) plus `4` Gradle build-summary/zero-tests wrapper lines from those old broken compiles. CI run `#51599142789` already proved `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, and `:app:testDebugUnitTest` (1,260 tests compiled/parsed) pass cleanly; remote issue closing requires a GitHub write token outside this container.

## Summary of Batch 6 (40 Issues)

| Status | Count | Meaning |
|---|---:|---|
| `ALREADY_FIXED_IN_HEAD` | 36 | Historical Kotlin compile errors across `14` files, all resolved in current source and proved compiling in CI `#51599142789`. |
| `STALE_WRAPPER_NOISE` | 4 | Duplicate Gradle wrapper/task summary lines (`#218`–`#220`) and `ZERO_TESTS_EXECUTED_GUARD` (`#238`) caused by that old compile break; resolved by CI `#51599142789` (1,260 unit tests parsed) and `QA-BUGRADAR-01`. |

## Issue-by-Issue Pinpoint Table

| # | Sev | Source / Cluster | Pinpoint Location / Signature | Status | Evidence / Action |
|---:|---|---|---|---|---|
| `#201` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `CompetenceRhythmEngine.kt:188` (`Unresolved reference 'folder'`, test log) | `ALREADY_FIXED_IN_HEAD` | Resolved in current `CompetenceRhythmEngine.kt`; passes CI `#51599142789`. |
| `#202` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `CompetenceRhythmEngine.kt:188` (`Unresolved reference 'folder'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#201`; resolved. |
| `#203` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `MoneyPillarEngine.kt:846` (`String == LifeRealm`, app log) | `ALREADY_FIXED_IN_HEAD` | Uses `LifeAtlasEngine.resolveRealm(it.realm) == LifeRealm.MONEY_ASSETS` (`MoneyPillarEngine.kt:1323`). |
| `#204` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `LearnWorkspaceEngine.kt:653` (nullable receiver, app log) | `ALREADY_FIXED_IN_HEAD` | Null-safe receiver handling fixed in current `LearnWorkspaceEngine.kt`; passes CI `#51599142789`. |
| `#205` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GlobalSearchEngine.kt:354` (`Unresolved reference 'title'`, test log) | `ALREADY_FIXED_IN_HEAD` | Uses `"${node.e} ${node.n}".trim()` at lines 345–367; passes CI `#51599142789`. |
| `#206` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GlobalSearchEngine.kt:528` (`Unresolved reference 'lastUpdatedAtMs'`, test log) | `ALREADY_FIXED_IN_HEAD` | Fixed in current `GlobalSearchEngine.kt`; passes CI `#51599142789`. |
| `#207` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GlobalSearchEngine.kt:354` (`Unresolved reference 'title'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#205`; resolved. |
| `#208` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GlobalSearchEngine.kt:528` (`Unresolved reference 'lastUpdatedAtMs'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#206`; resolved. |
| `#209` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `MoneyPillarEngine.kt:1323` (`String == LifeRealm`, app log) | `ALREADY_FIXED_IN_HEAD` | Line 1323 now compares `LifeAtlasEngine.resolveRealm(it.realm) == LifeRealm.MONEY_ASSETS`. |
| `#210` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `MoneyPillarEngine.kt:1323` (`String == LifeRealm`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#209`; resolved. |
| `#211` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GlobalSearchEngine.kt:356` (`Unresolved reference 'title'`, app log) | `ALREADY_FIXED_IN_HEAD` | Resolved alongside `#205`. |
| `#212` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelMoney.kt:437` (`MoneyOpportunityEvidence`, app log) | `ALREADY_FIXED_IN_HEAD` | `addMoneyOpportunityEvidence(evidence: MoneyOpportunityEvidence)` at line 438 compiles cleanly. |
| `#213` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelMoney.kt:450` (`MoneyOpportunityEvidence`, app log) | `ALREADY_FIXED_IN_HEAD` | `updateMoneyOpportunityEvidence(evidence: MoneyOpportunityEvidence)` at line 451 compiles cleanly. |
| `#214` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelMoney.kt:437` (`MoneyOpportunityEvidence`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#212`; resolved. |
| `#215` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelMoney.kt:450` (`MoneyOpportunityEvidence`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#213`; resolved. |
| `#216` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelMoney.kt:437` (`MoneyOpportunityEvidence`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#212`; resolved. |
| `#217` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelMoney.kt:450` (`MoneyOpportunityEvidence`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#213`; resolved. |
| `#218` | CRITICAL | `gradle_compile` / `GRADLE_TASK_SUMMARY_NOISE` | `> Task :app:compileDebugKotlin FAILED` | `STALE_WRAPPER_NOISE` | Gradle task summary line from pre-fix build; `:app:assembleDebug` passes in CI `#51599142789` and summary noise is now suppressed by `QA-BUGRADAR-01`. |
| `#219` | CRITICAL | `gradle_compile` / `GRADLE_TASK_SUMMARY_NOISE` | `Execution failed for task ':app:compileDebugKotlin'.` | `STALE_WRAPPER_NOISE` | Gradle wrapper line matching `#218`. |
| `#220` | CRITICAL | `gradle_compile` / `INFRA_OR_ENV_FAILURE` | `FAILURE: Build failed with an exception.` | `STALE_WRAPPER_NOISE` | Gradle wrapper line matching `#218`. |
| `#221` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GlobalSearchEngine.kt:356` (`Unresolved reference 'title'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate severity-retagged entry of `#211`; resolved. |
| `#222` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `LearnWorkspaceEngine.kt:653` (nullable receiver, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate severity-retagged entry of `#204`; resolved. |
| `#223` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:134` (`whatWasMissing`, app log) | `ALREADY_FIXED_IN_HEAD` | Fixed to `missing = ...` (Batch 4 `#147`/`#158`). |
| `#224` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:612` (nullable receiver, app log) | `ALREADY_FIXED_IN_HEAD` | Fixed via `.orEmpty()` (Batch 5 `#180`). |
| `#225` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelMoney.kt:437` (`MoneyOpportunityEvidence`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate severity-retagged entry of `#212`; resolved. |
| `#226` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelPersonalDev.kt:253` (`AppState` type mismatch, app log) | `ALREADY_FIXED_IN_HEAD` | Fixed in `SanctuaryViewModelPersonalDev.kt:255–265` (Batch 5 `#189`). |
| `#227` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GrowthScreen.kt:1168` (`Unresolved reference 'TransformationDomain'`, app log) | `ALREADY_FIXED_IN_HEAD` | Fixed in current `GrowthScreen.kt`; compiles cleanly in CI `#51599142789`. |
| `#228` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:428` (`@Composable invocations`, app log) | `ALREADY_FIXED_IN_HEAD` | Fixed inside `@Composable` `LazyColumn` `item(...)`; passes CI `#51599142789`. |
| `#229` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemScreen.kt:111` (`Unresolved reference 'journal'`, app log) | `ALREADY_FIXED_IN_HEAD` | Fixed in current `PersonalDevelopmentEcosystemScreen.kt`; passes CI `#51599142789`. |
| `#230` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SettingsScreen.kt:262` (`Unresolved reference 'Bitmap'`, app log) | `ALREADY_FIXED_IN_HEAD` | Fixed via `android.graphics.Bitmap` (Batch 4 `#133`). |
| `#231` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:612` (nullable receiver, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate of `#161` / `#224`; resolved. |
| `#232` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelMoney.kt:437` (`MoneyOpportunityEvidence`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate of `#216`; resolved. |
| `#233` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelPersonalDev.kt:253` (`AppState` type mismatch, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate of `#170`; resolved. |
| `#234` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GrowthScreen.kt:1168` (`Unresolved reference 'TransformationDomain'`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#227`; resolved. |
| `#235` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:428` (`@Composable invocations`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#228`; resolved. |
| `#236` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemScreen.kt:111` (`Unresolved reference 'journal'`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#229`; resolved. |
| `#237` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SettingsScreen.kt:262` (`Unresolved reference 'Bitmap'`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#139`; resolved. |
| `#238` | HIGH | `jvm_unit` / `ZERO_TESTS_EXECUTED_GUARD` | `0 JUnit test cases were parsed — refusing to report CLEAN.` | `STALE_WRAPPER_NOISE` | Blocked by old compile error (`#201`–`#237`); CI `#51599142789` compiled & parsed 1,260 unit tests. |
| `#239` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `EnglishPracticeStudioPracticeViews.kt:465` (`Unresolved reference 'voiceStatus'`) | `ALREADY_FIXED_IN_HEAD` | Uses local `voiceStatus.statusCode` cleanly (`EnglishPracticeStudioPracticeViews.kt:473`); passes CI `#51599142789`. |
| `#240` | HIGH | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `GrowthNavigationHeader.kt:58` (`Unresolved reference 'VAULT'`) | `ALREADY_FIXED_IN_HEAD` | Uses `BottomNavGroupId.YOU -> SanctuaryRoute.YOU` (`GrowthNavigationHeader.kt:58`). |
