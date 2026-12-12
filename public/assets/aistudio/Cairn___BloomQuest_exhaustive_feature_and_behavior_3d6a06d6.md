# Cairn / BloomQuest exhaustive feature and behavior test checklist

**Purpose:** Use this checklist in the active Gemini project session to inspect the real Cairn / BloomQuest app, find every feature and interactive detail, test whether each behaves as intended, repair confirmed safe defects, and leave an evidence-based report.

**Important:** This is an audit-and-execution checklist, not proof that any item has passed. Gemini must fill it from the actual workspace and running app. Do not mark an item `PASS` because code exists, a label is visible, a static scan passed, or a previous message claimed success.

## Copy-ready execution instruction for Gemini

```text
Use the attached Cairn / BloomQuest Exhaustive Feature and Behavior Test Checklist as an active test plan. Do not return it blank or merely summarize it.

First locate the actual current workspace, record its status, and create and verify a durable recovery checkpoint before changing code. Preserve all user changes and untracked files. Then inspect the actual app, repository, routes, source, tests, and documentation. Discover every screen, route, tab, button, icon button, menu item, text field, selector, slider, dialog, sheet, setting, gesture, notification action, and other interactive element. Add any discovered items missing from the checklist and assign each a unique ID. A checklist is not exhaustive until it is matched against the actual running UI and source.

For every item, write the intended behavior, test normal use, boundary and error cases, verify persistence where applicable, run an appropriate test, and record actual evidence. Use PASS, FAIL, BLOCKED, NOT RUN, or NOT APPLICABLE. Include command, exit code, test result, log or screenshot path, device/environment, and date. Never infer that a test ran. Static checks are not runtime verification; Web success is not Native success; a build is not a device test.

If an item fails, determine whether it is a real defect or an unclear requirement. After the checkpoint, add a focused failing regression test where practical, make the smallest safe fix, rerun that test and relevant regression tests, and record the diff. Do not change protected alarm, Direct Boot, identity/security, database, migration, backup, signing, or build boundaries without authorization. Do not install JDK 17, Android SDK 36, Gradle, or adb without explicit authorization. Do not delete or bulk-revert files.

Keep the user's requirements: native Android app, local-first data and local backup/restore, English, modern monochrome UI, Samsung Galaxy M31s target, accessible beginner-friendly plugin builder with advanced controls in the same project from the start, tutorial/video section with progress tracking, and required Cloud AI Hub/provider-account-model switching/Cairn agent gateway. Cloud features are planned product scope and must not be marked implemented unless tested. Keep the Rule-Based Distiller deterministic and independent of AI/network access.

At the end, return the fully populated checklist, a discovered screen/control inventory, exact tests run and results, defects repaired, remaining blockers, evidence paths, and prioritized next work. Report sync only if it is visibly confirmed.
```

## Status labels and evidence rules

Use one status per checklist item:

- `PASS` — the stated behavior was exercised and passed, with evidence recorded.
- `FAIL` — the behavior was exercised and did not meet its stated expectation.
- `BLOCKED` — a required check could not run because of a specific environment, tool, permission, or dependency issue.
- `NOT RUN` — no test was performed. State why and what test is needed.
- `NOT APPLICABLE` — the feature is absent by design or does not apply. Cite the source of that decision.

A visible button is not proof that the action works. A test that checks only for a class name, string, brace balance, or token is not proof of runtime behavior. A Web test does not prove Native behavior. A Native source check does not prove Android compilation. A successful build does not prove installability, signing, accessibility, or device behavior.

For every `PASS` or `FAIL`, record the evidence in this format:

| Field | Required detail |
|---|---|
| Checklist ID | Unique ID such as `UI-TODAY-001` or `DATA-BACKUP-004` |
| Screen/feature | Exact visible name and source feature |
| Intended behavior | What the user should see or be able to do |
| Test method | Automated test, browser journey, emulator, physical phone, or manual test |
| Steps and test data | Reproducible actions and non-sensitive sample data |
| Expected result | Observable expected behavior |
| Actual result | What actually happened |
| Status | PASS, FAIL, BLOCKED, NOT RUN, or NOT APPLICABLE |
| Evidence | Test name, command, exit code, log/screenshot path, environment/device, date |
| Follow-up | Defect, repair, owner/next step, or reason no work is needed |

## 0. Save-first workspace and audit setup

- [ ] Confirm the actual repository and workspace path. Do not assume a prior path is current.
- [ ] Record date/time, branch and commit if available, repository status, staged and unstaged diffs, untracked files, deletions, and current milestone.
- [ ] Reconcile the reported 114 edited files with the actual workspace. Do not assume every listed file is modified now or by the same agent.
- [ ] Create a durable checkpoint before any code edit. Include changed and untracked files, a manifest, checksums, integrity verification, and exact restore steps.
- [ ] Confirm the checkpoint is not only in `/tmp` and does not overwrite an existing backup.
- [ ] Record whether the workspace is synced only if that state is visible and confirmed.
- [ ] Read the real roadmap, current-state/status reports, phase reports, test evidence, blocker list, change ledger, session logs, prompt history, source, and tests.
- [ ] Resolve the Phase 5 naming conflict. Distinguish app phases from BloomPlugin platform phases if they are separate tracks.
- [ ] List all protected files and boundaries before testing or editing. Do not change them without authorization.
- [ ] Record available tools and environment versions. Do not install JDK 17, Android SDK 36, Gradle, or adb without explicit authorization.

## 1. Exhaustive screen and control discovery

Do not assume this list includes every control. Run the app, traverse every route and state, inspect the source, and add rows for every discovered UI item.

- [ ] List every screen, route, tab, nested route, modal, bottom sheet, drawer, menu, and full-screen flow.
- [ ] List every visible button, icon button, link, card action, floating action button, overflow action, gesture, and long-press action.
- [ ] List every text input, multiline field, search field, dropdown, picker, date/time selector, checkbox, radio button, switch, slider, segmented control, and filter.
- [ ] List every notification action, alarm action, widget/shortcut entry point, share/export action, file picker action, and OS permission prompt, if present.
- [ ] List every loading, empty, error, success, offline, disabled, selected, expanded, collapsed, and confirmation state.
- [ ] Identify controls that look interactive but are decorative, disabled, not implemented, or placeholders. Make that status clear in the UI or remove misleading affordances.
- [ ] Give every interactive control a unique checklist ID and map it to its source file/function and automated test, if one exists.
- [ ] For every control, test normal activation, repeated activation, rapid activation, back/cancel, navigation away and return, and process recreation where relevant.
- [ ] Check that each control has an accessible label, visible focus/pressed/disabled state, adequate touch target, and expected screen-reader behavior.
- [ ] Compare the real running UI with product requirements and documented designs. Do not treat a mockup or screenshot as proof of implementation.

### Dynamic inventory template

Repeat this row for **every** screen and interactive item discovered:

| ID | Screen/route | Control/feature | Intended action/result | State/data affected | Source file/symbol | Test ID/command | Status | Evidence | Defect/next step |
|---|---|---|---|---|---|---|---|---|---|
| UI-___-___ |  |  |  |  |  |  | NOT RUN |  |  |

## 2. App-wide navigation and interaction

- [ ] App opens to the intended first screen without a crash, blank page, or misleading loading state.
- [ ] Primary navigation reaches every main section and highlights the active section correctly.
- [ ] Back navigation returns to the expected prior screen and does not unexpectedly discard user input.
- [ ] Deep links, internal links, tabs, and nested routes open the correct destination, if supported.
- [ ] Repeated taps do not create duplicate records or schedule duplicate reminders.
- [ ] Long lists scroll correctly; list keys remain stable; filtering and sorting do not show the wrong record.
- [ ] Dialogs and sheets open, close, cancel, confirm, and return focus correctly.
- [ ] System back, app background/foreground, process death, and relaunch behave safely where supported.
- [ ] Every destructive action explains the consequence and requires the appropriate confirmation.
- [ ] Every success message follows a real successful operation; errors do not show success copy.
- [ ] Empty states explain what the user can do next and offer a working action.
- [ ] Offline and transient network failure states are understandable and recoverable.
- [ ] No route traps the user or loses a draft silently.

## 3. Common forms, inputs, and small interaction details

- [ ] Required fields are identified and validated before save.
- [ ] Optional fields are not accidentally required.
- [ ] Whitespace-only input is handled correctly.
- [ ] Minimum/maximum lengths and numeric boundaries are tested.
- [ ] Unicode, emoji, punctuation, multiline text, and long text behave correctly.
- [ ] Invalid values show actionable messages beside the relevant field.
- [ ] Saving, cancelling, resetting, and navigating away have clear and consistent behavior.
- [ ] The keyboard does not cover the active field, submit button, or essential error message.
- [ ] IME actions (Next, Done, Search) work where present.
- [ ] Double-submit, slow save, interrupted save, and retry do not duplicate or lose data.
- [ ] Date/time display uses the expected locale and time zone; stored values remain consistent.
- [ ] Selectors show the selected value and preserve it after reopening the screen.
- [ ] Switches and sliders update both their label/value and the underlying stored state.
- [ ] Text contrast, placeholder contrast, cursor visibility, and selection handles are usable in the chosen theme.
- [ ] Destructive reset/clear actions identify exactly what will be erased.

## 4. Today/home and daily check-in

- [ ] Home screen content matches the actual date and selected locale/time zone.
- [ ] Daily check-in can be started, completed, edited, and reopened as intended.
- [ ] Mood/energy selections display the chosen value clearly and persist if intended.
- [ ] Adding a note handles empty, long, Unicode, and interrupted input.
- [ ] Daily goals, reminders, or summaries link to the correct underlying records.
- [ ] No item is marked complete just because the user opened it.
- [ ] Empty-day and first-use states are useful and do not show fabricated history.
- [ ] Date changes, midnight rollover, and returning to a prior day behave correctly.

## 5. Goals and roadmaps

- [ ] Create a goal with valid and invalid inputs.
- [ ] View goal details and see accurate current status/progress.
- [ ] Edit title, description, due date, category, and other supported fields.
- [ ] Complete, pause, archive, restore, and delete behavior matches the design.
- [ ] Progress changes are based on real data and are not double-counted.
- [ ] Create, rename, reorder, edit, and archive a roadmap if supported.
- [ ] Goal-to-roadmap links remain correct after edits, archive, restore, and app restart.
- [ ] Empty roadmaps, overdue goals, due-today goals, and completed goals are displayed honestly.
- [ ] History/undo or recovery works for important edits if promised.
- [ ] Any AI-proposed goal or roadmap change is previewed, approved, and recorded before applying.

## 6. Journal and private writing

- [ ] Create, save, view, edit, and delete an entry according to the app's intended privacy model.
- [ ] Entry content survives navigation, app restart, and offline use where local storage is intended.
- [ ] A cancelled edit does not silently overwrite the saved entry.
- [ ] Search/filter, if present, returns the correct entries and handles private content appropriately.
- [ ] Empty journal, no search results, long entries, Unicode, and malformed/imported content are handled.
- [ ] Private journal content is excluded from cloud requests by default.
- [ ] Cloud or AI-assisted rewriting accepts only user-selected text, shows original and proposed text/diff, and preserves the original.
- [ ] Rewrites are not saved until the user approves them.
- [ ] Export, deletion, and backup behavior for journal content is explicit and matches the privacy policy.

## 7. Reminders, alarms, quiet hours, and time blocking

### Reminders and alarms

- [ ] Create a reminder with valid title, date, time, recurrence, and time zone where supported.
- [ ] Edit and cancel a reminder; confirm the notification no longer fires after cancellation.
- [ ] Test permission granted, denied, later granted, and notification channel disabled.
- [ ] Test exact-time and daylight-saving/time-zone transitions where applicable.
- [ ] Test app backgrounding, process death, restart, and reboot behavior if the implementation promises persistence.
- [ ] Verify the notification text/action opens the correct reminder and does not act on the wrong record.
- [ ] Check quiet hours at start, end, overnight, and boundary times.
- [ ] Ensure alarms and reminders are not confused with ordinary time-block records.
- [ ] Do not alter protected alarm or Direct Boot code to make a test pass. Report any boundary issue first.

### Time blocking

- [ ] Create, view, edit, move, split, copy, complete, and delete a time block if each action is supported.
- [ ] Check start/end ordering, zero or negative duration, overlap, adjacent blocks, midnight crossing, and maximum duration.
- [ ] Test Buffer Cushion behavior and document its exact calculation.
- [ ] Test Copy to Tomorrow and Copy to +2 days against date, recurrence, and duplicate behavior.
- [ ] Verify time-grid labels, scrolling, selection, and 24-hour display if enabled.
- [ ] Verify filters and routine selection show the correct blocks.
- [ ] Verify lifecycle transitions do not duplicate or lose a block.
- [ ] Confirm completion status and analytics reflect the real final state.

## 8. Growth, relationships, body map, and routines

- [ ] All visible categories, tabs, and filters open the correct content.
- [ ] Create, edit, complete, filter, and remove a routine where supported.
- [ ] Body-map Front, Back, and Both selections show the intended view.
- [ ] Muscle heatmap selection is interactive, labelled accessibly, and reflects the selected routine/filter.
- [ ] Selection remains correct after changing filters or navigating back.
- [ ] The relationship/growth views use accurate user data and explain empty states.
- [ ] Visual charts or maps do not imply precision unsupported by their data.
- [ ] Screen reader users can understand selections without relying on color alone.

## 9. Insights and analytics

- [ ] Each metric has a documented definition, time window, data source, and calculation.
- [ ] Charts render correctly with zero, one, sparse, large, and unusual data sets.
- [ ] Labels, scales, tooltips, legends, and units are understandable and accessible.
- [ ] Empty data is not shown as a misleading 0% success rate.
- [ ] Filtering by date/category changes the chart and summary consistently.
- [ ] Editing/deleting source entries updates derived analytics correctly.
- [ ] Time zones, week start, locale, and date boundaries are handled consistently.
- [ ] Any benchmark is clearly identified as a product convention, not medical advice.
- [ ] No insight is presented as a clinical diagnosis or guaranteed outcome.

## 10. Learning and video tutorials with progress tracking

- [ ] Tutorial/video section is reachable from its intended navigation point.
- [ ] Lesson title, source, duration, description, and availability are accurate.
- [ ] YouTube or external links open the intended content and return safely to the app.
- [ ] Missing, private, removed, region-blocked, or offline content has an honest fallback message.
- [ ] Start, resume, pause, complete, and reset progress behave as documented.
- [ ] Progress percentage is calculated from real stored progress, not a placeholder.
- [ ] Progress persists after navigation and app restart.
- [ ] Mark-as-complete behavior is explicit and can be corrected if needed.
- [ ] Lesson ordering, categories, and filters work and do not lose progress.
- [ ] Progress is per user/content item and is not accidentally shared between lessons.
- [ ] External content limitations and privacy implications are clear.

## 11. Settings and user controls

- [ ] Every setting has a plain-language label and an accurate current value.
- [ ] Changing a setting affects the intended behavior and persists after restart.
- [ ] Theme/monochrome options preserve readable contrast and selected-state visibility.
- [ ] Language, time format, week start, and time zone options are consistent if supported.
- [ ] Notification and quiet-hour settings match actual OS behavior.
- [ ] Privacy, permissions, AI context, and data controls explain their effect before use.
- [ ] Reset/clear actions state their scope and cannot be triggered accidentally.
- [ ] About, help, and safety content is accessible and current.
- [ ] Unsupported settings are not shown as working toggles.

## 12. Local data, backup, restore, and migrations

- [ ] Identify the actual source of truth for each kind of user data.
- [ ] Verify creates/edits/deletes persist locally after navigation and app restart.
- [ ] Confirm the app behaves offline for local features.
- [ ] Create a backup and verify its contents, format, version, timestamp, and integrity check.
- [ ] Restore a backup into an empty test profile and compare record counts and representative values.
- [ ] Restore over existing data only after clear confirmation and an appropriate safety backup.
- [ ] Reject corrupted, truncated, incompatible, or maliciously malformed backup input safely.
- [ ] Test old-version backup migration and unknown fields if supported.
- [ ] Verify interrupted backup/restore does not leave partial or corrupted user data.
- [ ] Confirm backups do not silently include credentials, tokens, or private cloud data.
- [ ] Verify export/import round trips and report any fields intentionally excluded.
- [ ] Check deletion behavior, storage limits, and recovery guidance.
- [ ] Never change database schema or migrations casually; inspect migration tests and preserve existing data.

## 13. BloomPlugin Studio and declarative plugin safety

- [ ] Start a plugin from each supported template and from blank.
- [ ] Save, reopen, duplicate, rename, import, and export a plugin.
- [ ] Verify Visual and Outline modes operate on the same underlying document.
- [ ] Test Add Child, Move, Indent, Outdent, and reorder without requiring drag-and-drop.
- [ ] Verify screen/route creation, switching, route targets, and parameter mapping where supported.
- [ ] Verify block properties, variables, rules, collections, reusable components, accessibility, and capability inspectors against actual runtime behavior.
- [ ] Validate required fields, types, unknown keys, malformed JSON, oversized inputs, and unsupported schema versions.
- [ ] Ensure preview and installed runtime behave consistently.
- [ ] Test capability grants and denials; denial must block the protected action clearly.
- [ ] Ensure plugins are declarative data. No arbitrary generated code, shell, direct database access, unrestricted network, direct alarm access, identity/security access, or backup access.
- [ ] Test scenario fixtures, deterministic behavior, error boundaries, uninstall/disable, and recovery.
- [ ] Plugin installation shows requested access and requires the proper user approval.
- [ ] Confirm a plugin cannot silently overwrite a different plugin or user data.

## 14. Required Cloud AI Hub and Cairn agent gateway

These are required roadmap capabilities. Do not mark them implemented unless actual end-to-end behavior and tests exist.

- [ ] Provider list reflects real configured integrations, not guessed provider availability.
- [ ] Account and model selection work and display actual tool-call/structured-output support.
- [ ] Cost, quota, connectivity, and authentication errors are handled honestly.
- [ ] Mid-chat provider/account/model switching preserves visible conversation, approved context, app/project state, drafts, and tool results.
- [ ] In-flight tools are finished or cancelled before switching; hidden reasoning is not promised to transfer.
- [ ] Before sending, the user sees the exact context and can remove/redact it.
- [ ] Secrets, tokens, databases, backups, all journal entries, and private logs are excluded by default.
- [ ] Credentials are stored securely and never appear in prompts, logs, exports, or plugins.
- [ ] Agent tools are allowlisted Cairn APIs for supported actions, not arbitrary shell or source-repository editing.
- [ ] Goal/roadmap changes show a preview and preserve history/undo where supported.
- [ ] Journal rewrite uses only selected text, shows original and diff, preserves the original, and saves only after approval.
- [ ] Reminder tools show exact title/date/time/time zone and schedule through Cairn's supported service only after approval.
- [ ] Plugin-sized requests create declarative drafts, run validation/scenario tests, show permissions, and require approval to install.
- [ ] Tool argument validation, permissions, timeout, failure, cancellation, retry, and user-visible result are tested.
- [ ] App remains useful without network or AI access.
- [ ] Rule-Based Distiller produces deterministic local results with network and AI disabled.

## 15. Accessibility, privacy, security, and safety

- [ ] TalkBack/screen-reader labels and reading order are checked on major flows.
- [ ] Touch targets, focus order, contrast, text scaling, and reduced-motion behavior are checked.
- [ ] Sensitive data is not exposed in logs, analytics, crash output, screenshots, or default exports.
- [ ] Permissions are requested only when needed and explained in context.
- [ ] Denied permissions leave a usable app path and explain how to recover.
- [ ] Network requests use secure transport and send only needed data.
- [ ] User-provided plugin/import files are validated before use.
- [ ] No secrets, signing credentials, or private test data are committed.
- [ ] Consequential edits are reviewable and reversible where feasible.
- [ ] No AI, analytics, or cloud service is implied to be local when data leaves the device.
- [ ] Privacy-related tests use synthetic data, not the user's real journal or credentials.

## 16. Reliability, performance, and lifecycle

- [ ] App cold start and navigation are checked on a representative constrained device or documented substitute.
- [ ] Long lists, large journal text, many time blocks, and large plugin documents do not freeze the UI.
- [ ] Rapid navigation, repeated taps, background/foreground, and process death do not corrupt or duplicate data.
- [ ] Network timeout, offline mode, server errors, authentication expiry, and retry are handled.
- [ ] Storage full, permission denied, invalid file, and interrupted operation paths are considered.
- [ ] Memory, battery, and notification scheduling behavior are reasonable for the target phone.
- [ ] Error messages help the user recover and do not expose stack traces or secrets.
- [ ] App update/install behavior preserves existing data where expected.

## 17. Web/Native parity and shared contracts

- [ ] Identify which features are implemented on Web, Native, both, or neither.
- [ ] Compare data shapes and validation rules for shared plugin/app concepts.
- [ ] Test TypeScript/Kotlin serialization round trips using shared fixtures if available.
- [ ] Verify imports/exports preserve all supported fields and reject unsupported versions safely.
- [ ] Compare empty, error, offline, permission, and success behavior across platforms.
- [ ] Document intentional platform differences with reasons; do not hide missing Native work behind a Web pass.
- [ ] Test migration compatibility when a shared contract changes.

## 18. Automated test, build, and release checklist

First inspect package scripts, Gradle configuration, CI workflows, and project instructions. Use only commands that actually exist in the workspace.

- [ ] Run the focused test for each changed behavior.
- [ ] Run Web unit/contract tests and record exact count and exit code.
- [ ] Run TypeScript/type checks and lint if configured.
- [ ] Run Web production build if configured.
- [ ] Run browser journeys and capture screenshots/logs for key flows.
- [ ] Run Native static checks separately from Gradle compilation.
- [ ] If the Native toolchain exists and is authorized, run Android compile, unit/Robolectric tests, and lint.
- [ ] Build an APK only when the environment supports it; record package ID, version, artifact path, and checksum.
- [ ] Verify APK signing and package metadata. Do not invent or expose a release keystore.
- [ ] Test installation and upgrade on an emulator or real device.
- [ ] Test on Samsung Galaxy M31s before claiming M31s compatibility.
- [ ] Run local backup/restore, offline, notification, accessibility, and process-death checks on device where relevant.
- [ ] Record each command, tool version, exit code, raw output/log, test count, date, and environment.
- [ ] Keep `NOT RUN` and `BLOCKED` items explicit. Never combine them into “all tests pass.”
- [ ] Do not install JDK 17, Android SDK 36, Gradle, or adb unless the user explicitly authorizes it.

### Test execution ledger template

| Test ID | Command/manual steps | Environment/device | Expected | Actual | Status | Exit code/count | Log/screenshot | Follow-up |
|---|---|---|---|---|---|---|---|---|
| TEST-___ |  |  |  |  | NOT RUN |  |  |  |

## 19. Defect handling and repair log

For every failure, create a defect record. Fix only after preserving the checkpoint and understanding the affected boundary.

| Defect ID | Checklist ID | Reproduction | User impact | Root cause | Regression test | Fix/diff | Retest evidence | Rollback |
|---|---|---|---|---|---|---|---|---|
| BUG-___ |  |  |  |  |  |  |  |  |

- [ ] Reproduce the failure before changing code where possible.
- [ ] Add a focused test that fails for the observed reason.
- [ ] Make the smallest cohesive fix.
- [ ] Run focused and relevant regression tests.
- [ ] Review for side effects and protected-boundary changes.
- [ ] Update the change ledger and current-state report.
- [ ] Do not mark fixed until the test is rerun and passes.

## 20. Final completion report

Gemini must return all of the following:

- [ ] Actual workspace path and checkpoint location, integrity, contents, and restore steps.
- [ ] Whether Sync completed, based only on observable confirmation.
- [ ] Full screen/route/control inventory with unique IDs.
- [ ] Fully populated checklist with status and evidence for every item.
- [ ] Complete list of tests actually run, commands, environment versions, exit codes, counts, and log paths.
- [ ] Defects found, fixes made, files changed, regression evidence, and rollback notes.
- [ ] Items that failed, were blocked, were not run, or require a product decision.
- [ ] Web, Native, build, APK, emulator, and physical Galaxy M31s status reported separately.
- [ ] Prioritized remaining work: release blockers, required product work, recommendations, and optional items.
- [ ] Updated roadmap and continuation note with unambiguous app/plugin phase naming.
- [ ] Confirmation that Cloud AI Hub/provider switching/Cairn agent gateway remain required roadmap scope and that the Rule-Based Distiller remains deterministic/local.

Do not say “complete,” “production-ready,” “fully verified,” “APK ready,” “tested on Galaxy M31s,” or “synced” unless the corresponding test or action actually occurred and its evidence is listed.
