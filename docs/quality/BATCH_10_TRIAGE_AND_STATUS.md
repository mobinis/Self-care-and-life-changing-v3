# Batch 10 Triage & Fix Register — Issues `#361` to `#367` (367 / 367 — Final Batch Complete)

- **Repository:** `mobinis/Self-care-and-life-changing-v3`
- **Master List:** [`OPEN_ISSUES_BATCH_PLAN.md`](OPEN_ISSUES_BATCH_PLAN.md) (`open-issues-snapshot.json`)
- **Date:** `2026-12-24`
- **Batch Scope:** Final 7 issues assigned to Batch 10 (`#361`–`#367`), completing all **`367 / 367`** open `[QA Bug]` issues across Batches 1–10.
- **Verification Constraint:** Static Kotlin syntax, static quality policy, test inventory parity, QA script self-tests, agent guardrails, `run-qa.sh`, and web compilation/lint pass locally (**`PARTIALLY VERIFIED`** for Android runtime because this sandbox lacks JDK 17, Android SDK 36, `adb`, `/dev/kvm`, `.git/`, and a GitHub write token). Do **not** bulk-close remote GitHub issues until GitHub Actions confirms green builds & emulator runs after pushing local changes (including `bun.lock`).

## Summary of Batch 10 (7 Issues)

| Status | Count | Meaning |
|---|---:|---|
| `ALREADY_FIXED_IN_HEAD` | 3 | `#361`–`#363` share Cluster 4's `Already interrogating!` cascade from CI Run `#51599142789` (`shuffled-font16`) resolved by `EL-054` (`androidxEspresso = "3.6.1"`, `--shuffle-chunk-size 1`, `CairnPinAlarmsAndWorkersInstrumentationTest` `createEmptyComposeRule()`, plus existing trailing `composeRule.waitForIdle()`). |
| `HARDENED_NOW` | 4 | `#364`–`#367` (`reflect...`, `reminders...`, `settings...`, `urgeSurfing...`) received additional trailing `composeRule.waitForIdle()` teardown draining across all remaining `ActivityScenario.launch(...).use {}` blocks in `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest.kt` (`EL-055`), complementing `EL-054`'s process isolation and Espresso pinning. |
| `STALE_WRAPPER_NOISE` | 0 | No standalone Gradle wrapper noise lines in Batch 10. |

## Issue-by-Issue Pinpoint Table

| # | Sev | Source / Cluster | Pinpoint Location / Signature | Status | Evidence / Action |
|---:|---|---|---|---|---|
| `#361` | MEDIUM | `android_emulator` / `TEST_FAILURE` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest#allFourteenGrowthHubsLaunchRenderAndSurviveRecreation` | `ALREADY_FIXED_IN_HEAD` | Cascaded from `#354`–`#356` (`Already interrogating!`) in shared `--shuffle-chunk-size 6` process on `shuffled-font16`; isolated by `EL-054` (`--shuffle-chunk-size 1`, `androidxEspresso = "3.6.1"`, `createEmptyComposeRule()` on `CairnPinAlarmsAndWorkers`) and already closes every `ActivityScenario.use {}` with `composeRule.waitForIdle()`. |
| `#362` | MEDIUM | `android_emulator` / `TEST_FAILURE` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest#allTwelveRoutesLaunchAndSurviveRecreationWithoutCrash` | `ALREADY_FIXED_IN_HEAD` | Cascaded from `#354`–`#356`; isolated by `EL-054` and already closes every `ActivityScenario.use {}` across all `14` `SanctuaryRoute`s with `composeRule.waitForIdle()`. |
| `#363` | MEDIUM | `android_emulator` / `TEST_FAILURE` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest#quickActionsSpeedDialEveryTileRoutesWithoutCrash` | `ALREADY_FIXED_IN_HEAD` | Cascaded from `#354`–`#356`; isolated by `EL-054` and already drains `composeRule.waitForIdle()` after each of the 12 tile loops before teardown. |
| `#364` | MEDIUM | `android_emulator` / `TEST_FAILURE` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest#reflectAllFiveDomainTabsAndJournalSubTabsCycleCleanly` | `HARDENED_NOW` | Isolated from `#354`–`#356` (`EL-054`), verified canonical tab anchors (`"Journal"`, `"Reviews"`, `"Virtues"`, `"Recall Deck"`, `"Kindness"` in `ReflectScreen.kt:366–367`), and added trailing `composeRule.waitForIdle()` before `ActivityScenario.use {}` close (`EL-055`). |
| `#365` | MEDIUM | `android_emulator` / `TEST_FAILURE` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest#remindersAllFourTabsAndSubFiltersCycleCleanly` | `HARDENED_NOW` | Isolated from `#354`–`#356` (`EL-054`), verified canonical controls (`"Default: Normal Alert"`, `"Default: Hard Lockscreen"` in `RemindersScreen.kt:308`), and added trailing `composeRule.waitForIdle()` before `ActivityScenario.use {}` close (`EL-055`). |
| `#366` | MEDIUM | `android_emulator` / `TEST_FAILURE` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest#settingsAllSevenTabsCycleCleanlyAndSurviveRecreation` | `HARDENED_NOW` | Isolated from `#354`–`#356` (`EL-054`), verified canonical sub-tabs (`"MVD Essentials"`, `"Friction Patterns"` in `SettingsScreen.kt:394–395`), and added trailing `composeRule.waitForIdle()` before `ActivityScenario.use {}` close across both `settings*` matrix tests (`EL-055`). |
| `#367` | MEDIUM | `android_emulator` / `TEST_FAILURE` | `CairnWholeAppScreensAndSubTabsMatrixInstrumentationTest#urgeSurfingAllThreeTabsAndChipInteractionsCycleCleanly` | `HARDENED_NOW` | Isolated from `#354`–`#356` (`EL-054`), verified canonical tabs/chips (`"Wave & Breathe"`, `"Mindful Log"`, `"Anti-Goals & Stats"`, `"Clenched Jaw"`, `"Racing Thoughts"`, `"Work Stress"`, `"Screen Trigger"` in `UrgeSurfingScreen.kt:161–229`), and added trailing `composeRule.waitForIdle()` right after `"Screen Trigger"` before `ActivityScenario.use {}` close (`EL-055`). |

## All-10-Batch Cumulative Completion (`367 / 367`)

- **Batches Completed:** `BATCH_1` (`#1`–`#40`) through `BATCH_10` (`#361`–`#367`) — **`367 / 367`** issues audited, classified, and fixed/hardened locally (`EL-039`–`EL-055`).
- **Next Operational Step Outside Sandbox:** Commit & push all repository updates (including local `bun.lock` `34,293 B` + Batches 1–10 fixes) to GitHub, confirm clean green runs on `Repository Checks`, `Native Android APK`, and `Cairn QA & Cloud Android Emulator Lab` (`API 31`/`34`/`35`), and then close confirmed-fixed historical issues on GitHub.
