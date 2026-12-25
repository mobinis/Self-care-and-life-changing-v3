# Batch 5 Triage & Fix Register — Issues `#160` to `#200` (200 / 367)

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Master List:** [`OPEN_ISSUES_BATCH_PLAN.md`](OPEN_ISSUES_BATCH_PLAN.md) (`open-issues-snapshot.json`)
- **Date:** `2026-12-24`
- **Batch Scope:** Exact 40 issues assigned to `batch == 5` (`#160`–`#162`, `#164`–`#200`; note `#163` was in `batch == 4`).
- **Verification Constraint:** All 40 items are historical `KOTLIN_COMPILE_ERROR` findings across 5 `main/` Kotlin files (`PersonalDevelopmentEcosystemEngine.kt`, `PersonalDevelopmentAssessmentEngine.kt`, `WholeAppControlRegistry.kt`, `SanctuaryViewModelPersonalDev.kt`, `MoneyPillarEngine.kt`). CI run `#51599142789` already proved `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, and `:app:testDebugUnitTest` compile cleanly; remote issue closing requires a GitHub write token outside this container.

## Summary of Batch 5 (40 Issues)

| Status | Count | Meaning |
|---|---:|---|
| `ALREADY_FIXED_IN_HEAD` | 40 | All 40 historical Kotlin compile errors across `5` files are resolved in current source and proved compiling in CI `#51599142789` (`17` `PersonalDevelopmentEcosystemEngine.kt`, `13` `PersonalDevelopmentAssessmentEngine.kt`, `5` `WholeAppControlRegistry.kt`, `3` `SanctuaryViewModelPersonalDev.kt`, `2` `MoneyPillarEngine.kt`). |

## Issue-by-Issue Pinpoint Table

| # | Sev | Source / Cluster | Pinpoint Location / Signature | Status | Evidence / Action |
|---:|---|---|---|---|---|
| `#160` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:139` (`No value passed for 'missing'`, app log) | `ALREADY_FIXED_IN_HEAD` | Named arg `missing = ...` present at line 134; passes CI `#51599142789`. |
| `#161` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:612` (`nullable receiver`, test log) | `ALREADY_FIXED_IN_HEAD` | Line 612 unwraps `nextLearned.orEmpty()` cleanly. |
| `#162` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:615` (`Operator call on nullable receiver`, test log) | `ALREADY_FIXED_IN_HEAD` | Fixed alongside `#161` via `.orEmpty()`. |
| `#164` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:651` (`No value passed for 'rawCoins'`, test log) | `ALREADY_FIXED_IN_HEAD` | `GamificationAndRewardEngine` parameters fixed; compiles in CI `#51599142789`. |
| `#165` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:176` (`No value passed for 'missing'`, app log) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#149`; resolved. |
| `#166` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:654` (`Unresolved reference 'xpDelta'`, test log) | `ALREADY_FIXED_IN_HEAD` | Fixed in current `PersonalDevelopmentEcosystemEngine.kt`; passes CI `#51599142789`. |
| `#167` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:213` (`whatWasMissing`, app log) | `ALREADY_FIXED_IN_HEAD` | Uses `missing = ...`; passes CI `#51599142789`. |
| `#168` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:655` (`Unresolved reference 'coinsDelta'`, test log) | `ALREADY_FIXED_IN_HEAD` | Fixed in `PersonalDevelopmentEcosystemEngine.kt`; passes CI `#51599142789`. |
| `#169` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:218` (`No value passed for 'missing'`, app log) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#167`; resolved. |
| `#170` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelPersonalDev.kt:253` (`AppState` type mismatch, test log) | `ALREADY_FIXED_IN_HEAD` | `wrapExistingCascadeWithRipple { cascade.nextState }` at line 255–265 compiles cleanly. |
| `#171` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:251` (`whatWasMissing`, app log) | `ALREADY_FIXED_IN_HEAD` | Uses `missing = ...`; passes CI `#51599142789`. |
| `#172` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:256` (`No value passed for 'missing'`, app log) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#171`; resolved. |
| `#173` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:218` (`No value passed for 'missing'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#169`; resolved. |
| `#174` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:292` (`whatWasMissing`, app log) | `ALREADY_FIXED_IN_HEAD` | Uses `missing = ...`; passes CI `#51599142789`. |
| `#175` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:251` (`whatWasMissing`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#171`; resolved. |
| `#176` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:297` (`No value passed for 'missing'`, app log) | `ALREADY_FIXED_IN_HEAD` | Companion compile error of `#174`; resolved. |
| `#177` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:256` (`No value passed for 'missing'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#172`; resolved. |
| `#178` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:1178` (`Unresolved reference 'journal'`, app log) | `ALREADY_FIXED_IN_HEAD` | Line 1184 now passes `state.jr`. |
| `#179` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:292` (`whatWasMissing`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#174`; resolved. |
| `#180` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:612` (`nullable receiver`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#161`; resolved. |
| `#181` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentAssessmentEngine.kt:297` (`No value passed for 'missing'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#176`; resolved. |
| `#182` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:615` (`Operator call on nullable receiver`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#162`; resolved. |
| `#183` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:1178` (`Unresolved reference 'journal'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#178`; resolved. |
| `#184` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:651` (`No value passed for 'rawCoins'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#164`; resolved. |
| `#185` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:654` (`Unresolved reference 'xpDelta'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#166`; resolved. |
| `#186` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:612` (`nullable receiver`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#161`; resolved. |
| `#187` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:655` (`Unresolved reference 'coinsDelta'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#168`; resolved. |
| `#188` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:615` (`Operator call on nullable receiver`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#162`; resolved. |
| `#189` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelPersonalDev.kt:253` (`AppState` type mismatch, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#170`; resolved. |
| `#190` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:651` (`No value passed for 'rawCoins'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#164`; resolved. |
| `#191` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:654` (`Unresolved reference 'xpDelta'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#166`; resolved. |
| `#192` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `PersonalDevelopmentEcosystemEngine.kt:655` (`Unresolved reference 'coinsDelta'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#168`; resolved. |
| `#193` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `SanctuaryViewModelPersonalDev.kt:253` (`AppState` type mismatch, unit log) | `ALREADY_FIXED_IN_HEAD` | Duplicate unit-build log of `#170`; resolved. |
| `#194` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `MoneyPillarEngine.kt:840` (`String == LifeRealm`, unit log) | `ALREADY_FIXED_IN_HEAD` | Uses `LifeAtlasEngine.resolveRealm(it.realm) == LifeRealm.MONEY_ASSETS` (`MoneyPillarEngine.kt:1323`). |
| `#195` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `WholeAppControlRegistry.kt:927` (`Unresolved reference 'tagline'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Line 927 now uses `d.summary`. |
| `#196` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `MoneyPillarEngine.kt:840` (`String == LifeRealm`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#194`; resolved. |
| `#197` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `WholeAppControlRegistry.kt:936` (`Unresolved reference 'modelType'`, unit log) | `ALREADY_FIXED_IN_HEAD` | Lines 936–937 now use `v.modelKind.label` & `v.modelKind.id`. |
| `#198` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `WholeAppControlRegistry.kt:927` (`Unresolved reference 'tagline'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#195`; resolved. |
| `#199` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `WholeAppControlRegistry.kt:936` (`Unresolved reference 'modelType'`, app log) | `ALREADY_FIXED_IN_HEAD` | Duplicate app-build log of `#197`; resolved. |
| `#200` | CRITICAL | `gradle_compile` / `KOTLIN_COMPILE_ERROR` | `WholeAppControlRegistry.kt:927` (`Unresolved reference 'tagline'`, test log) | `ALREADY_FIXED_IN_HEAD` | Duplicate test-build log of `#195`; resolved. |
