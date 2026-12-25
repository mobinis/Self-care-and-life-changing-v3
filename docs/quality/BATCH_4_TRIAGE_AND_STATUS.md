# Batch 4 Triage & Fix Register — Issues `#118` to `#163` (160 / 367)

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Master List:** [`OPEN_ISSUES_BATCH_PLAN.md`](OPEN_ISSUES_BATCH_PLAN.md) (`open-issues-snapshot.json`)
- **Date:** `2026-12-24`
- **Batch Scope:** Exact 40 issues assigned to `batch == 4` (`#118`, `#122`–`#159`, `#163`).
- **Verification Constraint:** All 40 items are historical `KOTLIN_COMPILE_ERROR` findings across 5 `main/` Kotlin files (`InsightsScreen.kt`, `SettingsScreen.kt`, `PersonalDevelopmentEcosystemEngine.kt`, `MoneyPillarEngine.kt`, `PersonalDevelopmentAssessmentEngine.kt`). CI run `#51599142789` already proved both `:app:assembleDebug` and `:app:assembleDebugAndroidTest` plus unit-test compilation pass cleanly; remote issue closing requires a GitHub write token outside this container.

## Summary of Batch 4 (40 Issues)

| Status | Count | Meaning |
|---|---:|---|
| `ALREADY_FIXED_IN_HEAD` | 40 | All 40 historical Kotlin compile errors across `5` files are resolved in current source and already verified compiling in CI `#51599142789` (`17` `InsightsScreen.kt`, `12` `PersonalDevelopmentAssessmentEngine.kt`, `7` `PersonalDevelopmentEcosystemEngine.kt`, `2` `SettingsScreen.kt`, `2` `MoneyPillarEngine.kt`). |

## Issue-by-Issue Pinpoint Table

| # | Sev | Source / Cluster | Pinpoint Location / Signature | Status | Evidence / Action |
|---:|---|---|---|---|---|
| `#118` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:418` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#111`; fixed in current `InsightsScreen.kt` and compiles cleanly in CI `#51599142789`. |
| `#122` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:917` (`@Composable invocations`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; `:app:assembleDebug` passed in CI `#51599142789`. |
| `#123` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:891` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#113`; resolved. |
| `#124` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:920` (`@Composable invocations`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; `:app:assembleDebug` passed in CI `#51599142789`. |
| `#125` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:892` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#114`; resolved. |
| `#126` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:923` (`@Composable invocations`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; `:app:assembleDebug` passed in CI `#51599142789`. |
| `#127` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:893` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#115`; resolved. |
| `#128` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:926` (`@Composable invocations`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; `:app:assembleDebug` passed in CI `#51599142789`. |
| `#129` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:899` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#117`; resolved. |
| `#130` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:929` (`@Composable invocations`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `InsightsScreen.kt`; `:app:assembleDebug` passed in CI `#51599142789`. |
| `#131` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:905` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#119`; resolved. |
| `#132` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:911` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#121`; resolved. |
| `#133` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SettingsScreen.kt:262` (`Unresolved reference 'Bitmap'`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | `android.graphics.Bitmap` imported and `Bitmap.Config.RGB_565` compiles at `SettingsScreen.kt:263`. |
| `#134` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:917` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#122`; resolved. |
| `#135` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:920` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#124`; resolved. |
| `#136` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:923` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#126`; resolved. |
| `#137` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:926` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#128`; resolved. |
| `#138` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `InsightsScreen.kt:929` (`@Composable invocations`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#130`; resolved. |
| `#139` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SettingsScreen.kt:262` (`Unresolved reference 'Bitmap'`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#133`; resolved. |
| `#140` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:1102` (`Unresolved reference 'journal'`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Line 1184 now passes `state.jr` to `deriveJournalBridgeSuggestions(...)`. |
| `#141` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:583` (`nullable receiver`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Lines 585 & 612 now unwrap `orEmpty()` cleanly and compile in CI `#51599142789`. |
| `#142` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:586` (`Operator call prohibited on nullable receiver`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Same nullable `List` fix at lines 585 & 612 (`currentLearned = nextLearned.orEmpty()`). |
| `#143` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:622` (`No value passed for 'rawCoins'`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `PersonalDevelopmentEcosystemEngine.kt`; passes `:app:assembleDebug` in CI `#51599142789`. |
| `#144` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:625` (`Unresolved reference 'xpDelta'`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `PersonalDevelopmentEcosystemEngine.kt`; passes `:app:assembleDebug` in CI `#51599142789`. |
| `#145` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:626` (`Unresolved reference 'coinsDelta'`, `gradle-unit.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed in `PersonalDevelopmentEcosystemEngine.kt`; passes `:app:assembleDebug` in CI `#51599142789`. |
| `#146` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `MoneyPillarEngine.kt:696` (`String == LifeRealm`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed via `LifeAtlasEngine.resolveRealm(it.realm) == LifeRealm.MONEY_ASSETS` (`MoneyPillarEngine.kt:1323`). |
| `#147` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:134` (`whatWasMissing`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Uses named parameter `missing = ...` at line 134. |
| `#148` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:139` (`No value passed for 'missing'`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#147`; fixed at line 134. |
| `#149` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:171` (`whatWasMissing`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed to `missing = ...` in `ScenarioAnalysisEvaluator`; passes CI `#51599142789`. |
| `#150` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:176` (`No value passed for 'missing'`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#149`; resolved. |
| `#151` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:213` (`whatWasMissing`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed to `missing = ...`; passes CI `#51599142789`. |
| `#152` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:218` (`No value passed for 'missing'`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#151`; resolved. |
| `#153` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:251` (`whatWasMissing`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed to `missing = ...`; passes CI `#51599142789`. |
| `#154` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:256` (`No value passed for 'missing'`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#153`; resolved. |
| `#155` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:292` (`whatWasMissing`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Fixed to `missing = ...`; passes CI `#51599142789`. |
| `#156` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:297` (`No value passed for 'missing'`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#155`; resolved. |
| `#157` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `MoneyPillarEngine.kt:696` (`String == LifeRealm`, `gradle-app-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#146`; resolved. |
| `#158` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:134` (`whatWasMissing`, `gradle-app-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#147`; resolved. |
| `#159` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:1178` (`Unresolved reference 'journal'`, `gradle-test-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#140` (`state.jr` at line 1184); resolved. |
| `#163` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:171` (`whatWasMissing`, `gradle-app-build.log`) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#149`; resolved. |
