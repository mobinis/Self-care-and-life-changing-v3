# Cairn Native QA Test Catalogue (1:1 Reconciled)

- **App ID:** `io.github.mobinis.cairn` (`com.selfcarehero.nativeapp`)
- **Categorized QA Catalogue IDs:** **425** unique IDs across 7 categorized suites
- **Native JVM/Robolectric Unit Tests (`src/test/java`):** **1,008** `@Test` annotations across **91** test files (**95** total `.kt` files including helpers/fixtures; base `a865138e` had 1,000, Phase 2 added +6 in `Phase2AuditRegressionTest.kt`, Phase 3 added +2 in `Phase3AuditRegressionTest.kt`)
- **Android Instrumentation Tests (`src/androidTest/java`):** **5** `@Test` annotations across **2** files (`NOT_EXECUTED_REQUIRES_DEVICE`)
- **Historical Drift Note:** Earlier snapshot header listed **871** total native tests (446 pre-existing + 425 QA); superseded by the scope-labelled counts above.
- **Execution Status:** Through Phase 2 (`8c49dd04b6c5`, 1,006 unit tests) **verified `success` in GitHub Actions CI #122 (`50648478415`)**; Phase 3 additions (`+2` tests, `N-004..N-007`) statically verified in container (`0` syntax/static violations), JVM/Gradle execution awaiting next CI run (no JDK/Android SDK in container).
- **Upstream Legacy Note:** `docs/quality/catalog/` (1,450 JSONL records) was deleted upstream in commit `c4042e5` prior to this snapshot and is NOT fabricated or recreated.

## Category Summary

| Code | Category | Count | Suite Class |
|---|---|---:|---|
| A | Domain Logic, Calculations & Edge Cases | 107 | `CairnDomainQaSuiteTest.kt` |
| B | Persistence, Room Schema, Backup/Restore & Migrations | 83 | `CairnPersistenceAndMigrationQaSuiteTest.kt` |
| C | End-to-End Workflows & Cross-Feature Integration | 62 | `CairnWorkflowAndIntegrationQaSuiteTest.kt` |
| D | UI, Navigation, States & Accessibility Contracts | 63 | `CairnUiNavigationAndA11yQaSuiteTest.kt` |
| E | Android Lifecycle, Alarms, Direct Boot & Device Rules | 42 | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt` |
| F | Security, Privacy, Permissions & Sanitization | 36 | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt` |
| G | Performance, Build Config, Release & CI Gate Contracts | 32 | `CairnPerformanceReleaseAndCiQaSuiteTest.kt` |

## Complete 1:1 Test Catalogue

| ID | Cat | Feature | Summary | Layer | Source |
|---|---|---|---|---|---|
| `CAIRN-DOM-001` | A | Becoming (Identity & Practice) | Becoming Create Pathway Uses Provided Id And Stores Initial Revision | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:106` |
| `CAIRN-DOM-002` | A | Becoming (Identity & Practice) | Becoming Create Pathway Generates Unique Ids Within Same Millisecond | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:118` |
| `CAIRN-DOM-003` | A | Becoming (Identity & Practice) | Becoming Validate Pathway Draft Rejects Blank Direction | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:127` |
| `CAIRN-DOM-004` | A | Becoming (Identity & Practice) | Becoming Validate Pathway Draft Accepts Valid Grounded Direction | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:135` |
| `CAIRN-DOM-005` | A | Becoming (Identity & Practice) | Becoming Validate Practice Draft Rejects Blank Title | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:143` |
| `CAIRN-DOM-006` | A | Becoming (Identity & Practice) | Becoming Validate Practice Draft Rejects Zero Duration | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:150` |
| `CAIRN-DOM-007` | A | Becoming (Identity & Practice) | Becoming Update Pathway Appends Revision When Direction Changes | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:157` |
| `CAIRN-DOM-008` | A | Becoming (Identity & Practice) | Becoming Set Pathway Status Supports Pause And Archive And Resume | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:180` |
| `CAIRN-DOM-009` | A | Becoming (Identity & Practice) | Becoming Delete Pathway Cleans Logs Blocks Reminders And Prefs | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:192` |
| `CAIRN-DOM-010` | A | Becoming (Identity & Practice) | Becoming Apply Practice Action Supports All Four Outcomes | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:219` |
| `CAIRN-DOM-011` | A | Becoming (Identity & Practice) | Becoming Adjusted Size Included In Insights Size Breakdown | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:237` |
| `CAIRN-DOM-012` | A | Becoming (Identity & Practice) | Becoming Same Day Deduplication Prevents Double Log And Double Xp | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:254` |
| `CAIRN-DOM-013` | A | Becoming (Identity & Practice) | Becoming Insights Excludes Future Dated Entries Above Today Str | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:265` |
| `CAIRN-DOM-014` | A | Becoming (Identity & Practice) | Becoming Insights Uses Deterministic Now Ms For Recent Revisions | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:278` |
| `CAIRN-DOM-015` | A | Becoming (Identity & Practice) | Becoming Time Of Day Bucket Derived From Epoch Deterministic | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:289` |
| `CAIRN-DOM-016` | A | Becoming (Identity & Practice) | Becoming Repeat Stats Counts Calm Returns After Not Today Or Gap | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:300` |
| `CAIRN-DOM-017` | A | Becoming (Identity & Practice) | Becoming Compassionate Reset Preserves History While Starting Fresh Run | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:316` |
| `CAIRN-DOM-018` | A | Becoming (Identity & Practice) | Becoming Rehearsal Script Validation Requires Situation And Response | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:327` |
| `CAIRN-DOM-019` | A | Becoming (Identity & Practice) | Becoming Build Rehearsal Steps Respects Optional Grounding Flag | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:343` |
| `CAIRN-DOM-020` | A | Becoming (Identity & Practice) | Becoming Distress Check Triggers On Self Harm Language Without Fabricated Hotlines | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:361` |
| `CAIRN-DOM-021` | A | Becoming (Identity & Practice) | Becoming Distress Check Stays Quiet On Normal Practice Notes | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:370` |
| `CAIRN-DOM-022` | A | Becoming (Identity & Practice) | Becoming Relationship Domain Detection Flags Social Domains | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:377` |
| `CAIRN-DOM-023` | A | Becoming (Identity & Practice) | Becoming Overload Notice Warns When Four Or More Active Pathways | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:385` |
| `CAIRN-DOM-024` | A | Becoming (Identity & Practice) | Becoming Overload Notice Null When Three Or Fewer Active Pathways | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:396` |
| `CAIRN-DOM-025` | A | Becoming (Identity & Practice) | Becoming Today Candidate Returns Null When Hidden Or Paused Or Snoozed | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:407` |
| `CAIRN-DOM-026` | A | Becoming (Identity & Practice) | Becoming Practice Ordering And Deletion Stay Within Bounds | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:420` |
| `CAIRN-DOM-027` | A | Becoming (Identity & Practice) | Becoming Turning Point Add And Delete Work Cleanly | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:431` |
| `CAIRN-DOM-028` | A | Becoming (Identity & Practice) | Becoming Submit Review Schedules Next Review And Stores Friction Tags | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:442` |
| `CAIRN-DOM-029` | A | Becoming (Identity & Practice) | Becoming Barrier Adjustment Returns Tailored Advice For All Com B Keys | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:462` |
| `CAIRN-DOM-030` | A | Becoming (Identity & Practice) | Becoming Evidence Catalog Contains Zero Pseudoscience Terms | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:476` |
| `CAIRN-DOM-031` | A | Becoming (Identity & Practice) | Becoming Markdown Export Includes Direction Practices And Logs | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:487` |
| `CAIRN-DOM-032` | A | Becoming (Identity & Practice) | Becoming Ai Handoff Summary Omits Private Journals By Default | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:497` |
| `CAIRN-DOM-033` | A | Becoming (Identity & Practice) | Becoming Upsert Practice Clamps Duration And Weekly Target | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:507` |
| `CAIRN-DOM-034` | A | Becoming (Identity & Practice) | Becoming Apply Practice Action Returns Null For Unknown Pathway Id | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:522` |
| `CAIRN-DOM-035` | A | Becoming (Identity & Practice) | Becoming Toggle Entity Link Adds And Removes Cleanly | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:529` |
| `CAIRN-DOM-036` | A | Becoming (Identity & Practice) | Becoming Prune Missing Links Removes Deleted Habit And Goal Ids | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:539` |
| `CAIRN-DOM-037` | A | Becoming (Identity & Practice) | Becoming Cycle Today Candidate Rotates Across Active Practices | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:547` |
| `CAIRN-DOM-038` | A | Becoming (Identity & Practice) | Becoming Log List Is Capped At400 Entries | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:559` |
| `CAIRN-DOM-039` | A | Becoming (Identity & Practice) | Becoming Unicode Emoji And Rtl Text Preserve In Pathway And Logs | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:570` |
| `CAIRN-DOM-040` | A | Becoming (Identity & Practice) | Becoming Save Rehearsal Script Persists On Pathway | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:578` |
| `CAIRN-DOM-041` | A | AI Hub & Handoff | Xp Progression Baseline Starts At35 Xp Level1 | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:589` |
| `CAIRN-DOM-042` | A | AI Hub & Handoff | Xp Progression Crosses Level At100 Xp Threshold | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:598` |
| `CAIRN-DOM-043` | A | AI Hub & Handoff | Toggle Habit On Then Off Removes Same Day Event Cleanly | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:609` |
| `CAIRN-DOM-044` | A | AI Hub & Handoff | Toggle Pillar Completes Daily Three Streak Once Per Day | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:619` |
| `CAIRN-DOM-045` | A | AI Hub & Handoff | Rest Day Token Protects Streak And Rejects When Zero | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:632` |
| `CAIRN-DOM-046` | A | AI Hub & Handoff | Mvd Mode Filters Out Non Essential Low Importance Habits | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:643` |
| `CAIRN-DOM-047` | A | AI Hub & Handoff | Comeback Bonus Triggers At Two Missed Days Not One | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:653` |
| `CAIRN-DOM-048` | A | AI Hub & Handoff | Reward Engine Idempotency Blocks Duplicate Grant On Same Key | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:662` |
| `CAIRN-DOM-049` | A | AI Hub & Handoff | Reward Engine Enforces Daily Hard Xp Cap | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:673` |
| `CAIRN-DOM-050` | A | AI Hub & Handoff | Reward Store Redeem Checks Coin Balance And Cooldown | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:682` |
| `CAIRN-DOM-051` | A | AI Hub & Handoff | Weekly Quests Generated For Monday And Progress Completes | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:692` |
| `CAIRN-DOM-052` | A | AI Hub & Handoff | Habit Contract Creation And Cancellation Refund Safety | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:702` |
| `CAIRN-DOM-053` | A | Time Blocking & Focus | Focus Rewards Scale With Duration And Outcome | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:711` |
| `CAIRN-DOM-054` | A | AI Hub & Handoff | Format Time Remaining Handles Zero And Negative Safely | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:720` |
| `CAIRN-DOM-055` | A | AI Hub & Handoff | Record Habit Delta Allows Count Increment Without Negative Total | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:728` |
| `CAIRN-DOM-056` | A | AI Hub & Handoff | Planned Vs Actual Comparison Reports Exact Over And Under | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:736` |
| `CAIRN-DOM-057` | A | AI Hub & Handoff | Get Goal For Date Uses Weekday Override When Present | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:746` |
| `CAIRN-DOM-058` | A | AI Hub & Handoff | Reverse Awarded Action Reverts Coins Without Going Negative | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:754` |
| `CAIRN-DOM-059` | A | Time Blocking & Focus | Time Block Chronological Sort Orders Earliest First | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:764` |
| `CAIRN-DOM-060` | A | Time Blocking & Focus | Detect Time Block Overlaps Finds Intersecting Intervals | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:773` |
| `CAIRN-DOM-061` | A | Time Blocking & Focus | Detect Time Block Overlaps Ignores Touching Adjacent Blocks | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:782` |
| `CAIRN-DOM-062` | A | AI Hub & Handoff | Find Timeline Gaps Detects Free Window Between Blocks | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:790` |
| `CAIRN-DOM-063` | A | AI Hub & Handoff | Daily Time Metrics Computes Completion Rate Accurately | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:799` |
| `CAIRN-DOM-064` | A | Time Blocking & Focus | Focus Session Long To Int Overflow Regression Clamps Safely | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:809` |
| `CAIRN-DOM-065` | A | Time Blocking & Focus | Focus Session Clock Rollback Does Not Subtract Work Seconds | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:827` |
| `CAIRN-DOM-066` | A | Time Blocking & Focus | Unified Agenda Live Timer Overflow Regression Clamps Safely | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:844` |
| `CAIRN-DOM-067` | A | AI Hub & Handoff | Shutdown Rollover Moves Incomplete Blocks To Tomorrow | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:862` |
| `CAIRN-DOM-068` | A | AI Hub & Handoff | Adjust Block Duration Clamps Positive Minimum | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:871` |
| `CAIRN-DOM-069` | A | AI Hub & Handoff | Cross Midnight End Time Wraps Cleanly To Next Morning | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:879` |
| `CAIRN-DOM-070` | A | AI Hub & Handoff | Custom Category Add Rename And Archive Preserve Ids | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:886` |
| `CAIRN-DOM-071` | A | Time Blocking & Focus | Sync Time Blocking Round Trip Preserves Tasks | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:898` |
| `CAIRN-DOM-072` | A | AI Hub & Handoff | Week Workload Computes Seven Day Breakdown | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:910` |
| `CAIRN-DOM-073` | A | AI Hub & Handoff | Filter Backlog Pool Excludes Timeline Scheduled Items | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:918` |
| `CAIRN-DOM-074` | A | AI Hub & Handoff | Course Summary Handles Course With No Remaining Lessons Without Npe | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:927` |
| `CAIRN-DOM-075` | A | Learning & Memory | Sm2 Again Grade Resets Repetitions And Interval To One | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:942` |
| `CAIRN-DOM-076` | A | Learning & Memory | Sm2 Ease Factor Never Drops Below Floor1 Point3 | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:950` |
| `CAIRN-DOM-077` | A | Learning & Memory | Sm2 Good Sequence Follows1 Day Then6 Days Then Ease Scaled | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:957` |
| `CAIRN-DOM-078` | A | Learning & Memory | Sm2 Easy Grade Increases Ease Factor Above Default | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:968` |
| `CAIRN-DOM-079` | A | Learning & Memory | Sm2 Due Learned Items Filters Strictly Up To Today | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:975` |
| `CAIRN-DOM-080` | A | Learning & Memory | Sm2 Mastery Transitions To Mastered At High Interval | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:987` |
| `CAIRN-DOM-081` | A | Learning & Memory | Feynman Prompt Modes Include18 Modes With6 Recommended | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:994` |
| `CAIRN-DOM-082` | A | Learning & Memory | Feynman Unknown Prompt Mode Falls Back To Definition | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1001` |
| `CAIRN-DOM-083` | A | Learning & Memory | Feynman Review Choices Expose Expected Intervals | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1007` |
| `CAIRN-DOM-084` | A | Learning & Memory | Feynman Prompt Builder Embeds Topic Cleanly | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1016` |
| `CAIRN-DOM-085` | A | Journal, Reflect & Recovery | Journal Validation Rejects Blank Content | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1024` |
| `CAIRN-DOM-086` | A | Journal, Reflect & Recovery | Journal Validation Accepts Non Empty Reflection | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1031` |
| `CAIRN-DOM-087` | A | Journal, Reflect & Recovery | Journal Tag Normalization Deduplicates And Trims | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1038` |
| `CAIRN-DOM-088` | A | Journal, Reflect & Recovery | Journal Unknown Entry Type Falls Back Safely | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1046` |
| `CAIRN-DOM-089` | A | Journal, Reflect & Recovery | Journal Privacy Summary Never Exposes Entry Text | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1053` |
| `CAIRN-DOM-090` | A | Journal, Reflect & Recovery | Journal Folder Enum Covers Core Folders | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1063` |
| `CAIRN-DOM-091` | A | AI Hub & Handoff | Date Time Add Days Handles Leap Day2028 | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1071` |
| `CAIRN-DOM-092` | A | AI Hub & Handoff | Date Time Add Days Handles Non Leap Year2026 | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1078` |
| `CAIRN-DOM-093` | A | AI Hub & Handoff | Date Time Add Days Handles Year Rollover | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1084` |
| `CAIRN-DOM-094` | A | Alarms & Reminders | Date Time Advance Reminder Clamps March31 Minus One Month To Feb28 | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1091` |
| `CAIRN-DOM-095` | A | Alarms & Reminders | Date Time Advance Reminder Clamps March31 Minus One Month To Feb29 In Leap Year | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1099` |
| `CAIRN-DOM-096` | A | AI Hub & Handoff | Date Time Get Dates Between Caps Huge Ranges Against Oom | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1107` |
| `CAIRN-DOM-097` | A | AI Hub & Handoff | Date Time Get Dates Between Returns Empty When Start After End | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1115` |
| `CAIRN-DOM-098` | A | AI Hub & Handoff | Date Time Days Between Handles Malformed Inputs Without Throw | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1121` |
| `CAIRN-DOM-099` | A | AI Hub & Handoff | Date Time Parse Time Minutes Clamps Out Of Range Values | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1128` |
| `CAIRN-DOM-100` | A | AI Hub & Handoff | Date Time Format Minutes To Time Wraps Negative And Over24h | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1136` |
| `CAIRN-DOM-101` | A | AI Hub & Handoff | Date Time Parse Local Date Time Handles Dst Spring Forward Gap | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1143` |
| `CAIRN-DOM-102` | A | AI Hub & Handoff | Date Time Parse Local Date Time Handles Dst Fall Back Overlap | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1152` |
| `CAIRN-DOM-103` | A | AI Hub & Handoff | Date Time Next Unique Id Monotonically Unique Across Rapid Calls | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1160` |
| `CAIRN-DOM-104` | A | AI Hub & Handoff | Date Time Current Week Monday Handles Sunday Correctly | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1167` |
| `CAIRN-DOM-105` | A | AI Hub & Handoff | Date Time To Js Day Of Week Maps Sunday0 To Saturday6 | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1175` |
| `CAIRN-DOM-106` | A | AI Hub & Handoff | Cloud Ai Catalog Defaults To Free Tier And Includes Helium | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1183` |
| `CAIRN-DOM-107` | A | AI Hub & Handoff | Cross Hub Synergy Format Num Guards Non Finite And Overflow | JVM Unit (JUnit 4) | `CairnDomainQaSuiteTest.kt:1197` |
| `CAIRN-DB-001` | B | AI Hub & Handoff | Fresh Repository Seeds Initial State Atomically | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:93` |
| `CAIRN-DB-002` | B | Becoming (Identity & Practice) | Persist Full State And Reload Preserves Becoming Pathways | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:101` |
| `CAIRN-DB-003` | B | Becoming (Identity & Practice) | Persist Full State Preserves Becoming Logs And Rehearsal Script | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:116` |
| `CAIRN-DB-004` | B | AI Hub & Handoff | Corrupt Primary Vault Throws Instead Of Silent Wipe | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:128` |
| `CAIRN-DB-005` | B | AI Hub & Handoff | Repository With State Lock Serializes Concurrent Writes | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:137` |
| `CAIRN-DB-006` | B | AI Hub & Handoff | Companion Store Round Trip Encrypts And Reloads | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:149` |
| `CAIRN-DB-007` | B | AI Hub & Handoff | Companion Store Delete Removes Entry Cleanly | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:157` |
| `CAIRN-DB-008` | B | AI Hub & Handoff | Persist Full State Does Not Wipe Existing Companion Stores | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:165` |
| `CAIRN-DB-009` | B | AI Hub & Handoff | Toggle Habit By Id Persists Xp Event To Room | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:174` |
| `CAIRN-DB-010` | B | AI Hub & Handoff | Toggle Pillar By Id Persists And Round Trips | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:183` |
| `CAIRN-DB-011` | B | Learning & Memory | Review First Due Learned Item Updates Sm2 And Persists | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:191` |
| `CAIRN-DB-012` | B | Alarms & Reminders | Upsert Multi Day Alarm Inserts And Updates In Place | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:200` |
| `CAIRN-DB-013` | B | Alarms & Reminders | Toggle Alarm By Entity Id Flips Enabled State For Mda And Rm | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:213` |
| `CAIRN-DB-014` | B | Alarms & Reminders | Delete Alarm By Entity Id Removes Target Only | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:222` |
| `CAIRN-DB-015` | B | Alarms & Reminders | Add Sample Alert Item Persists To Rm And Alarm Table | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:231` |
| `CAIRN-DB-016` | B | Alarms & Reminders | Log Alarm Action Complete Grants Reward Idempotently | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:239` |
| `CAIRN-DB-017` | B | Alarms & Reminders | Log Alarm Action Snooze Records Friction Log | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:252` |
| `CAIRN-DB-018` | B | Alarms & Reminders | Record Alarm Event Prunes To Max Rows | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:260` |
| `CAIRN-DB-019` | B | Alarms & Reminders | Alarm Instance Upsert And State Update Persist Cleanly | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:271` |
| `CAIRN-DB-020` | B | Alarms & Reminders | Alarm Instance Unique Key Conflict Replaces Without Crash | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:284` |
| `CAIRN-DB-021` | B | AI Hub & Handoff | Ecosystem Feed Mark Undone And Delete Work Atomically | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:294` |
| `CAIRN-DB-022` | B | AI Hub & Handoff | Sqlite Pragma Integrity Check Returns Ok | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:305` |
| `CAIRN-DB-023` | B | AI Hub & Handoff | Sqlite Pragma Foreign Key Check Returns Zero Violations | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:314` |
| `CAIRN-DB-024` | B | AI Hub & Handoff | Commit Validated Import Rejects Invalid Result Without Overwriting Db | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:322` |
| `CAIRN-DB-025` | B | AI Hub & Handoff | Commit Validated Import Replaces State And Updates Settings Sync | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:333` |
| `CAIRN-DB-026` | B | AI Hub & Handoff | Non Primitive User Settings Name Does Not Crash Persist Full State | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:346` |
| `CAIRN-DB-027` | B | AI Hub & Handoff | Build Native Export Json Produces Valid Round Trippable Backup | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:358` |
| `CAIRN-DB-028` | B | Alarms & Reminders | Prune Old Alarm Instances Removes Stale Terminal Rows Only | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:368` |
| `CAIRN-DB-029` | B | Alarms & Reminders | Migration2 To3 Creates Alarm Instances And Events Tables | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:382` |
| `CAIRN-DB-030` | B | AI Hub & Handoff | Migration3 To4 Creates Companion Stores Table | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:396` |
| `CAIRN-DB-031` | B | AI Hub & Handoff | Migration4 To5 Creates Ecosystem Feed Table | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:408` |
| `CAIRN-DB-032` | B | Journal, Reflect & Recovery | Migration2 To5 Preserves Populated Vault Nodes And Journal Rows | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:420` |
| `CAIRN-DB-033` | B | Alarms & Reminders | Migration1 To5 Preserves V1 Alarms And Adds Default Status | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:441` |
| `CAIRN-DB-034` | B | AI Hub & Handoff | App State Migration V19 To Latest Populates Defaults Non Destructively | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:492` |
| `CAIRN-DB-035` | B | Alarms & Reminders | App State Migration V20 To V21 Adds Quiet Schedules And Explorations | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:502` |
| `CAIRN-DB-036` | B | Alarms & Reminders | App State Migration V21 To V22 Merges Connected Time Blocks And Normalizes Alarms | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:511` |
| `CAIRN-DB-037` | B | Learning & Memory | App State Migration V22 To V23 Seeds Learned Items When Empty | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:519` |
| `CAIRN-DB-038` | B | AI Hub & Handoff | App State Migration V23 To V24 Initializes Future Horizon Plans | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:527` |
| `CAIRN-DB-039` | B | AI Hub & Handoff | App State Migration Is Idempotent When Run Twice | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:535` |
| `CAIRN-DB-040` | B | Becoming (Identity & Practice) | Migration Preserves Custom Becoming Pathways Without Resetting | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:546` |
| `CAIRN-DB-041` | B | Fieldguide / Fieldbook | Migration Preserves Fieldbook Guides Intact | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:554` |
| `CAIRN-DB-042` | B | AI Hub & Handoff | Migration Preserves Life Systems And Normalizes Fields | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:562` |
| `CAIRN-DB-043` | B | AI Hub & Handoff | Schema Version5 Tables All Present On Fresh In Memory Db | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:571` |
| `CAIRN-DB-044` | B | AI Hub & Handoff | Open Test Namespace Isolates From Production Database Name | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:582` |
| `CAIRN-DB-045` | B | AI Hub & Handoff | State Vault Singleton Key Updates In Place Without Duplicates | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:594` |
| `CAIRN-DB-046` | B | Becoming (Identity & Practice) | App State Json Round Trip Preserves All Becoming Fields | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:604` |
| `CAIRN-DB-047` | B | AI Hub & Handoff | Backup Import Rejects Blank Payload | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:614` |
| `CAIRN-DB-048` | B | AI Hub & Handoff | Backup Import Rejects Json Array Root | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:621` |
| `CAIRN-DB-049` | B | AI Hub & Handoff | Backup Import Rejects Missing Nodes Collection | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:628` |
| `CAIRN-DB-050` | B | AI Hub & Handoff | Backup Import Rejects Non Array Nodes Field | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:636` |
| `CAIRN-DB-051` | B | AI Hub & Handoff | Backup Import Handles Malformed Object Checksum Without Uncaught Crash | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:643` |
| `CAIRN-DB-052` | B | AI Hub & Handoff | Backup Import Handles Malformed Array Integrity Checksum Without Crash | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:653` |
| `CAIRN-DB-053` | B | AI Hub & Handoff | Backup Inventory Handles Huge Xp Without Int Overflow Or Negative Level | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:663` |
| `CAIRN-DB-054` | B | AI Hub & Handoff | Backup Inventory Handles Negative Xp Without Nan Level | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:676` |
| `CAIRN-DB-055` | B | AI Hub & Handoff | Backup Import Accepts Raw App State Format | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:685` |
| `CAIRN-DB-056` | B | AI Hub & Handoff | Backup Import Verifies V2 Deterministic Checksum | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:694` |
| `CAIRN-DB-057` | B | AI Hub & Handoff | Backup Import Flags Tampered Checksum As Unverified | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:704` |
| `CAIRN-DB-058` | B | AI Hub & Handoff | Backup Import Computes Inventory Diff When Current State Provided | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:714` |
| `CAIRN-DB-059` | B | AI Hub & Handoff | Sanctuary Json Ignores Unknown Future Keys Gracefully | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:724` |
| `CAIRN-DB-060` | B | Journal, Reflect & Recovery | Journal Companion Store Deserialize Handles Corrupt Json Safely | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:732` |
| `CAIRN-DB-061` | B | Journal, Reflect & Recovery | Journal Companion Store Deserialize Handles Null And Blank | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:739` |
| `CAIRN-DB-062` | B | Journal, Reflect & Recovery | Journal Companion Store Round Trip Preserves Draft | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:746` |
| `CAIRN-DB-063` | B | AI Hub & Handoff | Checksum Deterministic Across Identical Strings | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:756` |
| `CAIRN-DB-064` | B | AI Hub & Handoff | Legacy Checksum Changes When State Counts Change | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:763` |
| `CAIRN-DB-065` | B | AI Hub & Handoff | Backup Import Rejects Truncated Json Cleanly | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:771` |
| `CAIRN-DB-066` | B | Learning & Memory | Backup Import Preserves Unicode And Emoji In Learned Items And Journals | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:780` |
| `CAIRN-DB-067` | B | AI Hub & Handoff | Backup Import Preserves Future Horizon Plans With Advance Offsets | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:794` |
| `CAIRN-DB-068` | B | Becoming (Identity & Practice) | Backup Import Preserves Becoming Preferences Hide Summary And Reset Timestamp | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:808` |
| `CAIRN-DB-069` | B | Time Blocking & Focus | Time Block Json Payload Persists Through Room Projection Table | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:820` |
| `CAIRN-DB-070` | B | AI Hub & Handoff | Future Plan Projection Table Populated On Persist Full State | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:831` |
| `CAIRN-DB-071` | B | Learning & Memory | Learned Items Projection Table Populated On Persist Full State | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:841` |
| `CAIRN-DB-072` | B | AI Hub & Handoff | Companion Store Get All Returns Inserted Keys | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:849` |
| `CAIRN-DB-073` | B | Alarms & Reminders | Alarm Event Record And Prune Maintains Bounded Count | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:858` |
| `CAIRN-DB-074` | B | Alarms & Reminders | Delete Alarm Events By Alarm Id Removes Only Target Alarm Logs | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:867` |
| `CAIRN-DB-075` | B | Alarms & Reminders | Delete Alarm Instance By Id Removes Single Instance | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:877` |
| `CAIRN-DB-076` | B | Alarms & Reminders | Get Active Alarm Instances Filters Out Dismissed And Missed | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:886` |
| `CAIRN-DB-077` | B | AI Hub & Handoff | Backup Import Rejects Unrecognized Object Without Core Keys | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:900` |
| `CAIRN-DB-078` | B | AI Hub & Handoff | Backup Import Rejects Invalid Json Syntax With Helpful Message | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:907` |
| `CAIRN-DB-079` | B | AI Hub & Handoff | Export Payload Variant Defaults To Native When Blank | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:915` |
| `CAIRN-DB-080` | B | Becoming (Identity & Practice) | Export Inventory Counts Becoming Blocks And Alarms Accurately | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:922` |
| `CAIRN-DB-081` | B | AI Hub & Handoff | Clear Companion Stores Empties Table Completely | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:932` |
| `CAIRN-DB-082` | B | Alarms & Reminders | Update Alarm Trigger Audit Updates Status And Timestamp | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:940` |
| `CAIRN-DB-083` | B | Becoming (Identity & Practice) | Backup Preview Diff Includes Becoming Fieldguide Courses And Life Atlas | JVM + Robolectric / Room In-Memory | `CairnPersistenceAndMigrationQaSuiteTest.kt:951` |
| `CAIRN-VM-001` | C | Becoming (Identity & Practice) | Becoming Practice Completion Syncs Matching Today Time Block | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:92` |
| `CAIRN-VM-002` | C | Becoming (Identity & Practice) | Becoming Not Today Does Not Mark Linked Time Block Completed | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:105` |
| `CAIRN-VM-003` | C | Becoming (Identity & Practice) | Becoming Practice Ripple Undo Restores Prior State Cleanly | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:118` |
| `CAIRN-VM-004` | C | Becoming (Identity & Practice) | Becoming Duplicate Same Day Tap Does Not Advance Weekly Quests Twice | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:133` |
| `CAIRN-VM-005` | C | Becoming (Identity & Practice) | Becoming Link To Habit Resolves Real Node Title | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:144` |
| `CAIRN-VM-006` | C | Becoming (Identity & Practice) | Becoming Link To Learned Card Survives Resolution | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:152` |
| `CAIRN-VM-007` | C | Becoming (Identity & Practice) | Becoming Link To Fieldbook Guide Discovered By Fieldbook Engine | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:160` |
| `CAIRN-VM-008` | C | Becoming (Identity & Practice) | Becoming Journal Link Label Resolves Pathway Domain Name | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:173` |
| `CAIRN-VM-009` | C | Becoming (Identity & Practice) | Becoming Delete Pathway Leaves Habit Nodes Intact | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:182` |
| `CAIRN-VM-010` | C | Becoming (Identity & Practice) | Becoming Capacity Check Flags Overloaded Day When Many Blocks Scheduled | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:191` |
| `CAIRN-VM-011` | C | Becoming (Identity & Practice) | Becoming Low Energy Day Recommends Minimum Action Version | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:202` |
| `CAIRN-VM-012` | C | Becoming (Identity & Practice) | Becoming Create Pathway With Explicit Id Matches Domain Conversion Contract | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:211` |
| `CAIRN-VM-013` | C | Becoming (Identity & Practice) | Becoming Insights Summary Counts Linked Blocks Completed | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:219` |
| `CAIRN-VM-014` | C | Becoming (Identity & Practice) | Becoming Reset Summary Window Excludes Older Logs Without Deleting Them | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:232` |
| `CAIRN-VM-015` | C | Becoming (Identity & Practice) | Becoming Restore Summary Window Shows Full History Again | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:242` |
| `CAIRN-VM-016` | C | Becoming (Identity & Practice) | Becoming Obstacle Library Aggregates Woop And Review Tags | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:251` |
| `CAIRN-VM-017` | C | Becoming (Identity & Practice) | Becoming Post Urge Follow Up Returns Candidate When Not Dismissed Today | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:259` |
| `CAIRN-VM-018` | C | Becoming (Identity & Practice) | Becoming Post Urge Follow Up Hidden When Dismissed Today | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:267` |
| `CAIRN-VM-019` | C | Becoming (Identity & Practice) | Becoming All Active Practice Pairs Excludes Archived Pathways | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:274` |
| `CAIRN-VM-020` | C | Becoming (Identity & Practice) | Becoming Active Pathway Domain Load Groups By Domain Name | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:281` |
| `CAIRN-VM-021` | C | Becoming (Identity & Practice) | Becoming Fit Ratings Separated From Observed Activity | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:289` |
| `CAIRN-VM-022` | C | Becoming (Identity & Practice) | Becoming Relationship Pathway Does Not Expose Other Person Tracking | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:297` |
| `CAIRN-VM-023` | C | AI Hub & Handoff | Habit Toggle Cascade Updates Events And Creates Undoable Ripple | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:306` |
| `CAIRN-VM-024` | C | AI Hub & Handoff | Habit Delta Cascade Increments Count Habit Cleanly | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:318` |
| `CAIRN-VM-025` | C | AI Hub & Handoff | Low Energy Day Adaptation Enables Mvd Mode And Preserves Habits | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:327` |
| `CAIRN-VM-026` | C | Journal, Reflect & Recovery | Breath Pacer Cascade Awards Gentle Progress Without Crashing | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:336` |
| `CAIRN-VM-027` | C | Learning & Memory | Recall Reviewed Cascade Updates Learned Item And Ripple | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:345` |
| `CAIRN-VM-028` | C | Journal, Reflect & Recovery | Evening Reflection Digest Summarizes Completed Activity | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:355` |
| `CAIRN-VM-029` | C | AI Hub & Handoff | Life System Condition Mode Selects Low Energy Plan On Tight Day | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:363` |
| `CAIRN-VM-030` | C | AI Hub & Handoff | Life System Select Todays System Returns Active System | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:371` |
| `CAIRN-VM-031` | C | AI Hub & Handoff | Life System Weekly Overview Aggregates All Active Systems | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:379` |
| `CAIRN-VM-032` | C | AI Hub & Handoff | Today Command Center State Builds Quick Stats And Next Step | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:387` |
| `CAIRN-VM-033` | C | Journal, Reflect & Recovery | Unified Day Agenda Reflects Scheduled Time Blocks | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:396` |
| `CAIRN-VM-034` | C | AI Hub & Handoff | Offline Copilot Briefing Produces Actionable Recommendations Offline | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:405` |
| `CAIRN-VM-035` | C | AI Hub & Handoff | Offline Copilot Answers Prompt Without Network | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:414` |
| `CAIRN-VM-036` | C | AI Hub & Handoff | Entity Relation Clear Placeholders Removes Seed Samples Safely | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:421` |
| `CAIRN-VM-037` | C | Fieldguide / Fieldbook | Fieldbook Home Projection Filters By Search Query | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:429` |
| `CAIRN-VM-038` | C | Fieldguide / Fieldbook | Fieldbook Delete Guide And Cascade Removes Guide Cleanly | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:443` |
| `CAIRN-VM-039` | C | Fieldguide / Fieldbook | Fieldbook Repair Referential Integrity Cleans Broken Child Links | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:455` |
| `CAIRN-VM-040` | C | Fieldguide / Fieldbook | Fieldbook Cycle Detection Blocks Self And Cyclic Guide Linking | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:464` |
| `CAIRN-VM-041` | C | AI Hub & Handoff | Growth Lab Reading Session Updates Book Pages Read | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:473` |
| `CAIRN-VM-042` | C | Time Blocking & Focus | Relationship Engine Converts Time Block Round Trip Without Data Loss | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:482` |
| `CAIRN-VM-043` | C | AI Hub & Handoff | Manual Ai Handoff Handles Malformed Non Primitive Summary Without Crash | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:494` |
| `CAIRN-VM-044` | C | AI Hub & Handoff | Manual Ai Handoff Handles Malformed Non Primitive Action Type Cleanly | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:503` |
| `CAIRN-VM-045` | C | AI Hub & Handoff | Manual Ai Handoff Rejects Over20 Actions Per Plan | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:512` |
| `CAIRN-VM-046` | C | Plugins & Studio Builder | Cloud Ai Hub Normalizes Malformed Plugin Node Json Without Crash | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:522` |
| `CAIRN-VM-047` | C | Plugins & Studio Builder | Plugin Validator Rejects Non String Integrity Hash Gracefully | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:542` |
| `CAIRN-VM-048` | C | Plugins & Studio Builder | Plugin Draft Importer Rejects Empty Files List | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:554` |
| `CAIRN-VM-049` | C | AI Hub & Handoff | Offline Deterministic Harness Produces Structured Reply Without Network | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:562` |
| `CAIRN-VM-050` | C | Plugins & Studio Builder | Studio Blueprint Templates Compile To Valid Workspaces | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:578` |
| `CAIRN-VM-051` | C | Plugins & Studio Builder | Studio Blueprint Add Screen Undo Redo Preserve Integrity | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:589` |
| `CAIRN-VM-052` | C | Plugins & Studio Builder | Studio Blueprint Parse Rejects Malformed Json Gracefully | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:601` |
| `CAIRN-VM-053` | C | Time Blocking & Focus | Focus Session Start Pause Resume End State Transitions | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:608` |
| `CAIRN-VM-054` | C | Time Blocking & Focus | Focus Session Extend Adds Minutes Cleanly | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:621` |
| `CAIRN-VM-055` | C | Time Blocking & Focus | Time Block Auto Slot Avoids Occupied Morning Hour | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:629` |
| `CAIRN-VM-056` | C | Journal, Reflect & Recovery | Time Block Sync Day Note To Journal Creates Entry Without Duplicates | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:637` |
| `CAIRN-VM-057` | C | Journal, Reflect & Recovery | Journal Filter Query Matches Tags And Search Text | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:645` |
| `CAIRN-VM-058` | C | Becoming (Identity & Practice) | Becoming Rehearsal Script Saved And Retained Across Practice Log | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:657` |
| `CAIRN-VM-059` | C | AI Hub & Handoff | Cloud Ai Hub Redacts Sensitive Bearer And Api Key Tokens | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:670` |
| `CAIRN-VM-060` | C | Fieldguide / Fieldbook | Fieldbook Ingredient Scaling Handles Fractions And Bounds | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:679` |
| `CAIRN-VM-061` | C | Fieldguide / Fieldbook | Fieldbook Markdown Export Contains Title And Steps | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:686` |
| `CAIRN-VM-062` | C | Becoming (Identity & Practice) | Becoming System Prompt Build Respects User Context Without Leaking Secrets | JVM / Integration | `CairnWorkflowAndIntegrationQaSuiteTest.kt:695` |
| `CAIRN-UI-001` | D | AI Hub & Handoff | Normalize Destination Maps Unknown Route To Today Safely | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:45` |
| `CAIRN-UI-002` | D | Becoming (Identity & Practice) | Normalize Destination Preserves Growth Studio Hub For Becoming | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:52` |
| `CAIRN-UI-003` | D | AI Hub & Handoff | Resolve Route Meta Returns Non Blank Title For Every Native Tab | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:60` |
| `CAIRN-UI-004` | D | AI Hub & Handoff | Resolve Growth Hub Meta Covers Every Growth Hub Enum | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:69` |
| `CAIRN-UI-005` | D | AI Hub & Handoff | Resolve Bottom Nav Group Maps Primary Destinations Accurately | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:78` |
| `CAIRN-UI-006` | D | AI Hub & Handoff | Push Nav History Avoids Duplicate Consecutive Entries | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:85` |
| `CAIRN-UI-007` | D | AI Hub & Handoff | Push Nav History And Resolve Back Destination Returns Prior Screen | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:93` |
| `CAIRN-UI-008` | D | AI Hub & Handoff | Resolve Back Destination From Today At Root Returns Null Or Fallback | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:103` |
| `CAIRN-UI-009` | D | AI Hub & Handoff | Nav History Serialization Round Trip Preserves Growth Hub Ids | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:110` |
| `CAIRN-UI-010` | D | AI Hub & Handoff | Nav History Deserialize Handles Corrupt String Gracefully | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:119` |
| `CAIRN-UI-011` | D | AI Hub & Handoff | Back Button Label Uses Target Title Or Default | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:125` |
| `CAIRN-UI-012` | D | AI Hub & Handoff | Native Tab Routes Are All Unique | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:132` |
| `CAIRN-UI-013` | D | AI Hub & Handoff | Growth Hub Ids Are All Unique | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:139` |
| `CAIRN-UI-014` | D | Learning & Memory | Growth Hub Contains Studio Recall Things Learned And Systems | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:146` |
| `CAIRN-UI-015` | D | AI Hub & Handoff | Nav History Caps Maximum Depth So Back Stack Never Leaks Memory | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:153` |
| `CAIRN-UI-016` | D | AI Hub & Handoff | Today Command Center Next Step Links To Valid Route | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:167` |
| `CAIRN-UI-017` | D | AI Hub & Handoff | Main Activity Sets Edge To Edge And Dark Light Bar Style | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:175` |
| `CAIRN-UI-018` | D | Becoming (Identity & Practice) | Navigation Shell Supports Saved State Handle For Growth And Becoming | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:184` |
| `CAIRN-UI-019` | D | Becoming (Identity & Practice) | Becoming View Model Convert Domain Selects Created Pathway Deterministically | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:192` |
| `CAIRN-UI-020` | D | Becoming (Identity & Practice) | Becoming View Model Practice Action Enables Same Day Deduplication | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:200` |
| `CAIRN-UI-021` | D | Becoming (Identity & Practice) | Growth Screen Wires Becoming Studio Section | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:207` |
| `CAIRN-UI-022` | D | Becoming (Identity & Practice) | Today Screen Integrates Becoming Surface Without Forcing It | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:214` |
| `CAIRN-UI-023` | D | Becoming (Identity & Practice) | Becoming Ui Contains Zero Pseudoscience Terms | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:223` |
| `CAIRN-UI-024` | D | Becoming (Identity & Practice) | Becoming Ui Exposes All Four Practice Outcomes | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:232` |
| `CAIRN-UI-025` | D | Becoming (Identity & Practice) | Becoming Ui Provides Hide Summary And Reset Summary Without Data Loss | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:242` |
| `CAIRN-UI-026` | D | Becoming (Identity & Practice) | Becoming Ui Offers Seven Day And Four Week Review Windows | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:251` |
| `CAIRN-UI-027` | D | Becoming (Identity & Practice) | Becoming Ui Offers Not Sure Skip And Other Choices In Dialogs | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:259` |
| `CAIRN-UI-028` | D | Becoming (Identity & Practice) | Becoming Mental Rehearsal Supports Start Pause Resume Stop Skip And Leave | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:268` |
| `CAIRN-UI-029` | D | Becoming (Identity & Practice) | Becoming Pattern Pause Is Voluntary Dismissible With Zero Fabricated Hotlines | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:280` |
| `CAIRN-UI-030` | D | Becoming (Identity & Practice) | Becoming Dialogs Include Ime Padding And Vertical Scroll For Small Screens | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:291` |
| `CAIRN-UI-031` | D | Becoming (Identity & Practice) | Becoming Buttons Enforce Minimum48dp Touch Targets | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:299` |
| `CAIRN-UI-032` | D | Becoming (Identity & Practice) | Becoming Dialogs Use Talk Back Heading Semantics | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:307` |
| `CAIRN-UI-033` | D | Becoming (Identity & Practice) | Becoming Review Separates Observed Activity From Self Reports | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:314` |
| `CAIRN-UI-034` | D | Becoming (Identity & Practice) | Becoming Feeling Labels Do Not Require Breathwork | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:322` |
| `CAIRN-UI-035` | D | AI Hub & Handoff | Settings Screen Uses Safe Json Primitive Reads For Profile | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:330` |
| `CAIRN-UI-036` | D | AI Hub & Handoff | Growth Hub Body Uses Safe Json Primitive For Workout Split | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:338` |
| `CAIRN-UI-037` | D | AI Hub & Handoff | Settings Screen Enables Flag Secure On Data And Reset Tabs | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:346` |
| `CAIRN-UI-038` | D | AI Hub & Handoff | Pin Lock Screen Enforces Secure Window And Zero Pin Logging | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:353` |
| `CAIRN-UI-039` | D | Plugins & Studio Builder | Studio Canvas V3 Supports Accessible Controls And Preview | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:361` |
| `CAIRN-UI-040` | D | AI Hub & Handoff | Ai Hub V3 Screen Exposes Autonomy Modes And Offline Fallback | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:368` |
| `CAIRN-UI-041` | D | Learning & Memory | Feynman Recall Screen Exposes Prompt Modes And Review Choices | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:375` |
| `CAIRN-UI-042` | D | Journal, Reflect & Recovery | Journal Screen Provides Privacy And Offline Editing | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:382` |
| `CAIRN-UI-043` | D | AI Hub & Handoff | Zero Raw Hex Colors In Screen Files Outside Theme Package | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:391` |
| `CAIRN-UI-044` | D | AI Hub & Handoff | Zero Hardcoded Color White Or Color Black In Screen Files | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:399` |
| `CAIRN-UI-045` | D | AI Hub & Handoff | Zero Font Weight Black In Screen Files | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:407` |
| `CAIRN-UI-046` | D | AI Hub & Handoff | Zero Web View Usage Across All Ui Screens | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:414` |
| `CAIRN-UI-047` | D | AI Hub & Handoff | Zero Global Scope Launches In Ui Package | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:421` |
| `CAIRN-UI-048` | D | AI Hub & Handoff | Zero Println Calls In Ui Package | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:428` |
| `CAIRN-UI-049` | D | AI Hub & Handoff | Zero Production Double Bang Assertions In Screen Files | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:435` |
| `CAIRN-UI-050` | D | AI Hub & Handoff | Theme Defines Dark And Light Palettes | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:445` |
| `CAIRN-UI-051` | D | AI Hub & Handoff | Theme Supports Font Scaling And Reduced Motion Preferences | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:454` |
| `CAIRN-UI-052` | D | AI Hub & Handoff | Screens Use Flow Row Or Wrap Layouts For Compact360dp Widths | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:461` |
| `CAIRN-UI-053` | D | Fieldguide / Fieldbook | Fieldbook Step Session Uses Live Region Semantics For Talk Back | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:468` |
| `CAIRN-UI-054` | D | Fieldguide / Fieldbook | Fieldbook Compact Grid Uses Stable Unique Keys In Lazy List | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:475` |
| `CAIRN-UI-055` | D | Plugins & Studio Builder | Plugin Hub V3 Uses Stable Template Keys In Lazy List | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:482` |
| `CAIRN-UI-056` | D | Plugins & Studio Builder | Studio Canvas V3 Preview Uses Stable Node Keys In Lazy List | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:489` |
| `CAIRN-UI-057` | D | AI Hub & Handoff | Zero Todo Or Fixme Left In Ui Screens | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:496` |
| `CAIRN-UI-058` | D | AI Hub & Handoff | View Model Uses Shared Repository Lock For Atomic State Mutations | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:506` |
| `CAIRN-UI-059` | D | Becoming (Identity & Practice) | Becoming View Model Uses Monotonic Id Generator Not Raw Millis | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:513` |
| `CAIRN-UI-060` | D | Alarms & Reminders | Alarm Health Check Section Uses Safe Accessibility And No Hardcoded Colors | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:522` |
| `CAIRN-UI-061` | D | Time Blocking & Focus | Time Block Screen Exists And Uses Local Sanctuary Style Tokens | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:529` |
| `CAIRN-UI-062` | D | AI Hub & Handoff | Cairn Components Provide Reusable Buttons With Touch Target Support | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:537` |
| `CAIRN-UI-063` | D | Plugins & Studio Builder | Studio And Plugin Hub Dialogs Apply Ime Padding Scroll And48dp Targets | Static Source & Contract (JUnit 4) | `CairnUiNavigationAndA11yQaSuiteTest.kt:546` |
| `CAIRN-AND-001` | E | Alarms & Reminders | Disabled Multi Day Alarm Returns Null Next Trigger | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:63` |
| `CAIRN-AND-002` | E | Alarms & Reminders | Enabled Multi Day Alarm Schedules Later Today When Time Ahead | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:70` |
| `CAIRN-AND-003` | E | Alarms & Reminders | Enabled Multi Day Alarm Rolls To Tomorrow When Time Passed | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:78` |
| `CAIRN-AND-004` | E | Alarms & Reminders | Multi Day Alarm Handles Leap Day2028 Transition Cleanly | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:86` |
| `CAIRN-AND-005` | E | Alarms & Reminders | Multi Day Alarm Handles Dst Spring Forward Gap Without Null | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:95` |
| `CAIRN-AND-006` | E | Alarms & Reminders | Multi Day Alarm Handles Dst Fall Back Overlap Without Loop | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:105` |
| `CAIRN-AND-007` | E | Alarms & Reminders | Multi Day Alarm Year End Midnight Rolls To Jan1 Next Year | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:115` |
| `CAIRN-AND-008` | E | AI Hub & Handoff | Snooze Trigger Clamps To Safe Minimum And Maximum Minutes | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:124` |
| `CAIRN-AND-009` | E | AI Hub & Handoff | Stable Request Code Is Deterministic And Distinct Per Key | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:133` |
| `CAIRN-AND-010` | E | AI Hub & Handoff | Resolve Mode Normalizes Unknown Delivery Modes To Normal | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:143` |
| `CAIRN-AND-011` | E | Alarms & Reminders | Quiet Hours Wrap Around Midnight Evaluated Accurately | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:151` |
| `CAIRN-AND-012` | E | AI Hub & Handoff | Prune Active Snoozes Drops Expired Snooze Records | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:160` |
| `CAIRN-AND-013` | E | AI Hub & Handoff | Alert Item Next Trigger Respects Inactive Flag | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:169` |
| `CAIRN-AND-014` | E | Alarms & Reminders | Build Reschedule Plan Sorts Back To Back One Minute Alarms Chronologically | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:176` |
| `CAIRN-AND-015` | E | AI Hub & Handoff | State Machine Valid Lifecycle Scheduled To Ringing To Snoozed To Dismissed | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:187` |
| `CAIRN-AND-016` | E | AI Hub & Handoff | State Machine Rejects Terminal Dismissed Back To Ringing | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:200` |
| `CAIRN-AND-017` | E | AI Hub & Handoff | State Machine Unknown Raw State Falls Back Safely | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:207` |
| `CAIRN-AND-018` | E | Alarms & Reminders | State Machine Resolves Same Minute Collision Prioritizing Hard Alarm | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:214` |
| `CAIRN-AND-019` | E | Alarms & Reminders | State Machine Reboot Reconciler Marks Overdue Ringing And Restores Future | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:224` |
| `CAIRN-AND-020` | E | AI Hub & Handoff | Permission Policy Flags Denied Notifications As Blocking | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:234` |
| `CAIRN-AND-021` | E | Alarms & Reminders | Permission Policy Flags Revoked Exact Alarm On Api31 Plus | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:260` |
| `CAIRN-AND-022` | E | AI Hub & Handoff | Permission Policy Samsung Oem Battery Guide Resolves For Galaxy M31s | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:286` |
| `CAIRN-AND-023` | E | AI Hub & Handoff | Permission Fix Actions Match Api Levels | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:294` |
| `CAIRN-AND-024` | E | Time Blocking & Focus | Ringing Policy Audio Focus Ducks On Transient Duck And Pauses On Loss | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:302` |
| `CAIRN-AND-025` | E | AI Hub & Handoff | Ringing Policy Ring Timeout Triggers After Max Duration | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:312` |
| `CAIRN-AND-026` | E | AI Hub & Handoff | Ringing Policy Crescendo Gain Increases Monotonically Within0 To1 | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:319` |
| `CAIRN-AND-027` | E | Alarms & Reminders | Watchdog Detects Missing System Alarm Clock And Requests Reschedule | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:330` |
| `CAIRN-AND-028` | E | Alarms & Reminders | Watchdog Detects Overdue Unfired Alarm As Missed | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:339` |
| `CAIRN-AND-029` | E | Alarms & Reminders | Alarm Diagnostic Policy Sanitizes Pii And Clamps Length | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:348` |
| `CAIRN-AND-030` | E | Alarms & Reminders | Alarm Diagnostic Policy Normalizes Unknown Event Types | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:356` |
| `CAIRN-AND-031` | E | Alarms & Reminders | Direct Boot Codec Caps Prunes Expired And Strips Private Messages | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:363` |
| `CAIRN-AND-032` | E | Alarms & Reminders | Direct Boot Codec Reports Corrupt Json Explicitly | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:404` |
| `CAIRN-AND-033` | E | Becoming (Identity & Practice) | Becoming Reminder Uses Gentle Normal Mode Never Forced Hard Alarm | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:384` |
| `CAIRN-AND-034` | E | Alarms & Reminders | Boot Receiver Enforces Explicit Action Allowlist And Wake Lock Release | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:392` |
| `CAIRN-AND-035` | E | Alarms & Reminders | Manifest Declares Direct Boot Aware On Boot Receiver And Alarm Receiver | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:410` |
| `CAIRN-AND-036` | E | AI Hub & Handoff | Manifest Disables Cloud Auto Backup And Cleartext Traffic | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:418` |
| `CAIRN-AND-037` | E | Alarms & Reminders | Manifest Keeps Internal Alarm Receiver Not Exported | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:426` |
| `CAIRN-AND-038` | E | Alarms & Reminders | Manifest Declares Exact Alarm And Post Notifications Permissions | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:434` |
| `CAIRN-AND-039` | E | Alarms & Reminders | Manifest Declares Foreground Service Special Use Or Media For Alarm Ringing | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:442` |
| `CAIRN-AND-040` | E | AI Hub & Handoff | Device Self Test Runner Guards Delete Database Against Production Db | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:450` |
| `CAIRN-AND-041` | E | Alarms & Reminders | Hard Alarm Activity Handles Lock Screen Flags Safely | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:459` |
| `CAIRN-AND-042` | E | Alarms & Reminders | Native Alarm Scheduler Exists And Supports Direct Boot Store | JVM / Contract (JUnit 4) | `CairnAndroidLifecycleAndAlarmsQaSuiteTest.kt:468` |
| `CAIRN-SEC-001` | F | AI Hub & Handoff | Pin Hash Uses Pbkdf2 V2 Format With Unique Random Salts | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:47` |
| `CAIRN-SEC-002` | F | AI Hub & Handoff | Pin Verify Rejects Blank And Malformed Stored Hashes | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:58` |
| `CAIRN-SEC-003` | F | AI Hub & Handoff | Pin Limiter Allows Four Free Attempts Then Locks Exponentially | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:66` |
| `CAIRN-SEC-004` | F | AI Hub & Handoff | Pin Limiter Caps Lockout Against Clock Rollback Do S | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:81` |
| `CAIRN-SEC-005` | F | AI Hub & Handoff | Pin Limiter Resets Completely On Success | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:88` |
| `CAIRN-SEC-006` | F | AI Hub & Handoff | Pin Security Enforces Minimum Salt And Iteration Bounds | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:96` |
| `CAIRN-SEC-007` | F | Journal, Reflect & Recovery | Aes Gcm Journal Envelope Prefix Contract Preserved | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:103` |
| `CAIRN-SEC-008` | F | AI Hub & Handoff | Keystore Cipher Fails Closed When Android Key Store Provider Present | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:109` |
| `CAIRN-SEC-009` | F | AI Hub & Handoff | Encrypted Backup Archive Round Trip Succeeds With Correct Passphrase | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:120` |
| `CAIRN-SEC-010` | F | AI Hub & Handoff | Encrypted Backup Archive Rejects Wrong Passphrase | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:130` |
| `CAIRN-SEC-011` | F | AI Hub & Handoff | Encrypted Backup Archive Rejects Single Bit Ciphertext Tampering | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:139` |
| `CAIRN-SEC-012` | F | AI Hub & Handoff | Encrypted Backup Archive Rejects Truncated Bytes | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:150` |
| `CAIRN-SEC-013` | F | AI Hub & Handoff | Encrypted Backup Archive Rejects Oversized Payload | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:157` |
| `CAIRN-SEC-014` | F | AI Hub & Handoff | Encrypted App State Round Trip Works Offline | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:165` |
| `CAIRN-SEC-015` | F | AI Hub & Handoff | Backup Import Enforces Max Byte Limit Against Oom | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:174` |
| `CAIRN-SEC-016` | F | AI Hub & Handoff | Backup Saf Manager Sanitizes Path Traversal Storage Segments | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:180` |
| `CAIRN-SEC-017` | F | AI Hub & Handoff | Safe External Link Policy Blocks Javascript File And Intent Schemes | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:190` |
| `CAIRN-SEC-018` | F | AI Hub & Handoff | Safe External Link Policy Blocks Credentialed And Blank Urls | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:199` |
| `CAIRN-SEC-019` | F | AI Hub & Handoff | Safe External Link Policy Allows Clean Https Urls | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:206` |
| `CAIRN-SEC-020` | F | Plugins & Studio Builder | Plugin Path Normalizer Blocks Zip Slip Traversal And Null Bytes | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:213` |
| `CAIRN-SEC-021` | F | AI Hub & Handoff | Direct Ai Transport Never Puts Gemini Api Key In Query String | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:223` |
| `CAIRN-SEC-022` | F | AI Hub & Handoff | Cloud Ai Hub Rejects Ssrf Loopback And Metadata Endpoints | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:232` |
| `CAIRN-SEC-023` | F | AI Hub & Handoff | Media Validation Rejects Executable Mime And Oversized Audio | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:240` |
| `CAIRN-SEC-024` | F | AI Hub & Handoff | Media Validation Rejects Oversized Or Zero Dimension Icons | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:249` |
| `CAIRN-SEC-025` | F | AI Hub & Handoff | Zero Deprecated Weak Crypto Algorithms In Main Source | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:257` |
| `CAIRN-SEC-026` | F | AI Hub & Handoff | Zero Tls Trust All Bypass In Main Source | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:265` |
| `CAIRN-SEC-027` | F | AI Hub & Handoff | Zero Dynamic Code Loading Or Runtime Exec In Main Source | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:272` |
| `CAIRN-SEC-028` | F | AI Hub & Handoff | Zero Hardcoded Secrets Or Api Keys In Main Source | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:282` |
| `CAIRN-SEC-029` | F | AI Hub & Handoff | Zero Destructive Room Calls Or Sql Concatenation In Main Source | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:290` |
| `CAIRN-SEC-030` | F | AI Hub & Handoff | Zero Telemetry Or Analytics Sdk Dependencies In Gradle | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:300` |
| `CAIRN-SEC-031` | F | AI Hub & Handoff | Zero Unbounded Read Bytes Calls Across Main Source | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:311` |
| `CAIRN-SEC-032` | F | Alarms & Reminders | Ai Mcp Kernel Blocks Hard Alarm Mutations | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:320` |
| `CAIRN-SEC-033` | F | AI Hub & Handoff | Custom Loopback Host Rejects User Info Spoofing | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:329` |
| `CAIRN-SEC-034` | F | Plugins & Studio Builder | Plugin Fixture Runner Uses Zero Unsafe Json Casts | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:349` |
| `CAIRN-SEC-035` | F | Time Blocking & Focus | Almanac Views Guard All Local Date Parse Calls | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:361` |
| `CAIRN-SEC-036` | F | AI Hub & Handoff | Universal Tool Call Parser Guards Substring Bounds | JVM / Contract (JUnit 4) | `CairnSecurityPrivacyAndBackupQaSuiteTest.kt:373` |
| `CAIRN-PERF-001` | G | AI Hub & Handoff | Xp Progression Scales Cleanly Across5000 Events | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:61` |
| `CAIRN-PERF-002` | G | Becoming (Identity & Practice) | Becoming Insights Summary Scales Across1500 Logs | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:72` |
| `CAIRN-PERF-003` | G | Time Blocking & Focus | Time Block Chronological Sort Scales Across1000 Blocks | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:86` |
| `CAIRN-PERF-004` | G | Learning & Memory | Sm2 Due Scan Scales Across2000 Learned Items | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:99` |
| `CAIRN-PERF-005` | G | Journal, Reflect & Recovery | Journal Search And Hydrate Scales Across1000 Entries | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:112` |
| `CAIRN-PERF-006` | G | Fieldguide / Fieldbook | Fieldbook Deep Step Chain Guarded Against Stack Overflow | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:126` |
| `CAIRN-PERF-007` | G | AI Hub & Handoff | Large App State Json Round Trip Stays Fast And Deterministic | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:137` |
| `CAIRN-PERF-008` | G | AI Hub & Handoff | Date Time Range Generation Never Allocates More Than Safe Cap | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:151` |
| `CAIRN-PERF-009` | G | AI Hub & Handoff | Date Time Unique Id Generation Handles10000 Ids With Zero Collisions | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:158` |
| `CAIRN-PERF-010` | G | Becoming (Identity & Practice) | Becoming Generate Id Handles5000 Ids With Zero Collisions | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:165` |
| `CAIRN-PERF-011` | G | AI Hub & Handoff | Week Workload Handles Full Year500 Blocks Without Slowdown | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:172` |
| `CAIRN-PERF-012` | G | AI Hub & Handoff | Backup Checksum On1 Mb Payload Completes Rapidly | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:183` |
| `CAIRN-PERF-013` | G | Becoming (Identity & Practice) | Becoming Note Length Is Bounded Against Oversized Blobs | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:194` |
| `CAIRN-PERF-014` | G | Becoming (Identity & Practice) | Becoming Revision History Retained Cleanly Across25 Edits | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:202` |
| `CAIRN-PERF-015` | G | Becoming (Identity & Practice) | Becoming Obstacle Library Caps List Size At16 Items | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:212` |
| `CAIRN-PERF-016` | G | Time Blocking & Focus | Time Block Overlap Detection Scales Across200 Blocks | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:220` |
| `CAIRN-PERF-017` | G | AI Hub & Handoff | Gradle Preserves Canonical Application Id And Namespace | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:236` |
| `CAIRN-PERF-018` | G | AI Hub & Handoff | Gradle Enables R8 Minification And Resource Shrinking For Release | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:244` |
| `CAIRN-PERF-019` | G | AI Hub & Handoff | Gradle Targets Sdk36 And Min Sdk26 | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:252` |
| `CAIRN-PERF-020` | G | AI Hub & Handoff | Gradle Enforces Android Lint Abort On Error | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:261` |
| `CAIRN-PERF-021` | G | AI Hub & Handoff | Proguard Rules File Exists And Preserves Serialization And Room | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:268` |
| `CAIRN-PERF-022` | G | AI Hub & Handoff | Room Schema V5 Json Exists And Is Committed | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:277` |
| `CAIRN-PERF-023` | G | AI Hub & Handoff | No Test Framework Imports Leak Into Main Source Set | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:285` |
| `CAIRN-PERF-024` | G | AI Hub & Handoff | Gradle Defines Cairn Qa Verify Aggregate Task | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:295` |
| `CAIRN-PERF-025` | G | AI Hub & Handoff | Native Ci Workflow Exists And Runs Unit Tests And Lint | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:302` |
| `CAIRN-PERF-026` | G | AI Hub & Handoff | Qa Report Generator Script Exists And Is Non Empty | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:312` |
| `CAIRN-PERF-027` | G | AI Hub & Handoff | Qa Test Catalogue Markdown And Json Exist In Docs Quality | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:320` |
| `CAIRN-PERF-028` | G | AI Hub & Handoff | Gitignore Ignores Native Build And Qa Report Artifacts | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:329` |
| `CAIRN-PERF-029` | G | AI Hub & Handoff | Gradle Does Not Configure Release Publishing Or Play Store Upload | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:338` |
| `CAIRN-PERF-030` | G | AI Hub & Handoff | Release Build Config Disables Debuggable Flag | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:347` |
| `CAIRN-PERF-031` | G | AI Hub & Handoff | Strings Xml Contains Cairn App Name And Valid Xml | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:354` |
| `CAIRN-PERF-032` | G | AI Hub & Handoff | All Seven Qa Test Suites Exist Under Qa Package | JVM / Contract (JUnit 4) | `CairnPerformanceReleaseAndCiQaSuiteTest.kt:362` |
