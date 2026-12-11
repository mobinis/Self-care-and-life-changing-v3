# BLOOMQUEST — FINAL FUNCTIONALITY, BUG AUDIT, UI ALIGNMENT, OPTIMIZATION & APK RELEASE

## Mission and priority

Act as the senior product engineer, Android engineer, QA engineer, accessibility reviewer, and release manager for BloomQuest.

This is the final implementation-and-release pass. First inspect the real repository and current implementation. Then address the mandatory requirements below, audit the rest of the app, fix verified defects, optimize responsibly, validate the Android experience, and deliver the actual installable APK.

**The highest-priority feature is Time Blocking.** Do not treat the requirements in Section 1 as optional suggestions or defer them as future ideas. If an equivalent feature already exists, verify and correct it. If it is missing or incomplete, implement it before declaring the final audit complete.

Do not restart the entire redesign, replace working modules unnecessarily, or introduce unrelated features. Preserve existing app functionality, user data, integrations, and offline behavior.

---

## 0. Establish the real project state first

1. Inspect the complete current repository, branch, project structure, build configuration, and Android integration.
2. Read the current canonical BloomQuest specification, latest handoff/checkpoint, and relevant implementation notes in the repository.
3. Inspect the actual source code and screens. Do not assume previous AI summaries or completion claims are accurate.
4. Inventory the current Time Blocking, Journal, header/title, theme/UI settings, reminder, notification, and Android permission implementations.
5. Record what is already working, what is incomplete, and what is broken before editing.
6. Preserve existing work and data. Do not delete/recreate the repository, reset branches, or overwrite project state as a shortcut.
7. Make a concise checklist and update the canonical checkpoint after each controlled chunk.

If the repository's current state conflicts with an old checkpoint, trust the inspected source for what currently exists, document the discrepancy, and reconcile the checkpoint carefully.

## 1. Mandatory Time Blocking requirements — highest priority

Time Blocking is a core feature of BloomQuest, not a simple calendar card or an ordinary single-duration task. It must represent a user's planned time as a timeline of individually tracked, consecutive time blocks, while also allowing the user to account for unplanned time.

### 1.1 Create a time range and split it into real individual blocks

The user must be able to define a period and divide it into smaller blocks with their own durations, labels, and tracking.

**Required example:** The user plans a 30-minute period from **10:10 PM to 10:40 PM** and divides it as follows:

- Block 1: 10:10 PM–10:20 PM — 10 minutes.
- Block 2: 10:20 PM–10:40 PM — 20 minutes.

These must be two genuine, independently tracked blocks—not one 30-minute block that merely displays two visual sections, and never an accidental one-hour block. The example is illustrative; support arbitrary valid durations and times.

Requirements:

- Let the user add multiple blocks inside a time range and specify each duration.
- Recalculate consecutive start/end times when a duration or ordering changes.
- Make the total duration and each block's duration visible.
- Prevent accidental overlaps, invalid end times, and unintended gaps. Clearly show any intentional gap or unused time.
- Allow editing, reordering, splitting, and deleting a block without corrupting neighboring blocks or historical records.
- A block must have its own stable record/ID, start time, end time, planned duration, title/activity, status, reminder state, and execution log.
- Do not round a 10-minute or 20-minute duration into a 30-minute or 60-minute block. Respect the user's selected duration and local date/time.
- Handle midnight crossings, date changes, time-zone changes, and daylight-saving transitions safely where relevant to the device locale.
- Keep the timeline easy to read on a narrow Android screen.

### 1.2 End-of-block check-in is mandatory for every block

When each individual block reaches its scheduled end, BloomQuest must prompt the user to record what happened during **that specific block**.

For example, the 10-minute block must trigger its own check-in at 10:20 PM. The 20-minute block must trigger a separate check-in at 10:40 PM. Do not wait until the end of the whole parent period to ask one combined question.

Every block must have a normal end reminder/check-in enabled by default and must not provide a setting that silently removes the required end-of-block accountability prompt.

The check-in should allow the user to record at least:

- Outcome: completed, partially completed, skipped, interrupted, or another sensible status.
- What they actually did.
- Actual minutes spent (allow a value different from the planned duration).
- A note specific to this block.
- Optional reason/context for an incomplete or interrupted block, without judgemental language.

The user should be able to save, edit, or complete the check-in later. If the reminder fires while the app is unavailable, denied notification permission, or background restrictions prevent immediate delivery, preserve a pending check-in and surface it in the app on the next available opportunity. Never silently lose the check-in.

### 1.3 Optional hard reminder/alarm for each block

Every block has its mandatory normal end reminder/check-in. In addition, provide an **individual optional toggle** for a stronger/harder alarm for that block.

- Normal reminder/check-in: mandatory for every block and enabled by design.
- Hard alarm: optional; the user can turn it on or off independently for each block.
- Clearly distinguish the two controls in the UI. Do not make the hard-alarm toggle look like it controls whether the mandatory check-in exists.
- The optional hard alarm should be noticeably more attention-getting where Android permissions and platform capabilities permit, with appropriate sound/vibration and a clear way to dismiss or snooze.
- Explain and request any required Android notification, exact-alarm, full-screen-intent, or other applicable permission at the point it is needed. Do not claim to bypass Android restrictions or promise an over-other-apps popup unless the relevant permission and OS behavior genuinely allow it.
- If the stronger alarm cannot be delivered, fall back to the best permitted notification and keep the in-app check-in pending.
- Handle denied permissions, revoked permissions, reboot, app update, battery restrictions, duplicate scheduling, and rescheduling after the user edits a block.
- Avoid duplicate alerts. Cancel obsolete scheduled alerts when a block is edited or deleted.

### 1.4 Record unplanned time separately from planned blocks

The timeline must account for time that was not scheduled. The user must be able to log what they did during an unplanned period without pretending it was a planned block.

**Required example:** A day contains 3 hours of unplanned time followed by 2 hours of planned blocks. The user spends the 3 unplanned hours doing something. BloomQuest must let them record that 3-hour period and what they did, while retaining the separate 2-hour planned schedule.

Provide an obvious **Log unplanned time** action. It must support:

- Start/end time or duration entry (including a retrospective log after the time has passed).
- Duration, such as 3 hours.
- Activity/title describing what the user actually did.
- A dedicated note for that unplanned period.
- Optional category/tag and an edit capability.
- Clear distinction in the timeline and analytics between planned blocks, unplanned time, and unaccounted time.

Do not automatically convert unplanned time into a planned task or overwrite planned blocks. If unplanned time overlaps a planned block, flag the conflict and let the user correct or classify the time; do not silently double-count it.

### 1.5 Separate whole-session/day note connected to Journal

In addition to the note for each individual block and the note for each unplanned period, provide another, separate note for the **entire Time Blocking session/day**.

This overall note is for reflections about the whole time-blocking period, not a substitute for individual block notes.

- Inspect the existing Journal implementation first.
- If Journal exists, integrate the overall Time Blocking note with it using a real date-linked relationship and a clear way to open the related journal entry from Time Blocking and return to the relevant Time Blocking session from Journal.
- Avoid creating duplicate journal entries every time the same session note is edited. Preserve one stable relationship or update the linked entry.
- If no usable Journal exists, create or improve a proper Journal section with dated entries, editable text, persistence, and navigation.
- Save the Time Blocking session note and its Journal link reliably, including offline.
- Clearly distinguish the three note scopes: **individual block note**, **unplanned-period note**, and **whole-session/day reflection**.

### 1.6 Time Blocking data integrity and usability

- Preserve historical records if a future schedule is edited.
- Do not let a late reminder or a delayed app launch change the original planned time.
- Store planned values and actual execution values separately.
- Make overdue, upcoming, active, completed, and awaiting-check-in states understandable.
- Do not assume a block was completed merely because its end time passed.
- Support manual logging when the app or device was unavailable.
- Ensure all records survive app restart and offline use.
- Keep controls, text, and timeline rows aligned and accessible on mobile.
- Use clear, calm, non-punitive language.

### 1.7 Time Blocking acceptance tests

Execute and record the results of these tests:

1. Create a 10:10 PM–10:40 PM period split into 10 minutes and 20 minutes. Confirm the actual records are 10:10–10:20 and 10:20–10:40.
2. Confirm the first block produces its own check-in at its own end, and the second block produces a separate check-in at its own end.
3. Confirm each block has its mandatory normal reminder and an independent optional hard-alarm toggle.
4. Edit the first block's duration and verify later block times recalculate correctly without changing unrelated historical records.
5. Deny notification permission and confirm that the app explains the limitation and still preserves a pending check-in for the next app opening.
6. Test hard alarm enabled and disabled, to the extent the available Android device/emulator and permissions support it.
7. Log 3 hours of unplanned time beside a separate 2-hour planned schedule. Confirm both remain separate, correctly timed, editable, and not double-counted.
8. Add a note to an individual block, a separate note to the unplanned period, and a whole-session note. Confirm all three remain distinct.
9. Open the whole-session note from Journal and navigate back to the matching Time Blocking session. Confirm editing does not create duplicate journal entries.
10. Restart the app and verify that the timeline, alerts/check-ins, actual logs, notes, and journal relationship persist.

Do not mark any test VERIFIED unless it was actually executed. If device-level alarm delivery cannot be tested in the current environment, mark it NOT VERIFIED and explain the limitation.

---

## 2. Fix long header titles and header text clipping

There is a current UI defect where long text in headers—especially titles or writing placed in the header—gets clipped or truncated and displays `...` after a certain length.

Fix the underlying layout behavior across the app:

- Do not apply single-line ellipsis/truncation to meaningful screen titles or user-authored header text.
- Allow long titles to wrap onto multiple lines.
- Let the header height adapt naturally to the content, within sensible mobile limits.
- Adjust alignment of back buttons, action icons, and title containers when the title wraps.
- Prevent overlap with system status bars, action buttons, and adjacent content.
- Keep a sensible maximum width and readable line length; do not shrink text to an unreadable size to force one line.
- Where a truly compact header is necessary, provide a deliberate expandable/full-title presentation rather than silently hiding the text.
- Preserve accessibility text scaling and prevent horizontal overflow.

Test short, medium, and unusually long titles on narrow and wider phone dimensions, in both themes. Search for shared header components and fix the reusable source rather than patching only one screen.

---

## 3. Fix theme and UI-option selection so the actual app changes

There is a current defect: after choosing a particular theme or UI option in Settings, the selection indicator changes, but the actual application appearance stays the same.

Treat this as a functional bug, not merely a cosmetic issue.

- Inspect how theme and UI preferences are stored, propagated, and applied.
- Identify whether the problem is disconnected settings state, stale React context, incorrect CSS variables/classes, local-only preview state, route-level styling, or persistence failure.
- Ensure selecting a theme or UI preset changes the real rendered application immediately, not just the selected radio/button/preview.
- Apply the chosen design system consistently across the whole app: navigation, headers, backgrounds, surfaces, controls, dialogs, charts, and module screens.
- Keep semantic design tokens centralized. Avoid contradictory hard-coded colors that override the selected theme.
- Persist the selected option and restore it after reload, app restart, and navigation between screens.
- If the user chooses a UI layout/density option, make sure that option also changes the actual layout behavior wherever it is intended to apply—not just its label.
- Maintain first-class light and dark themes and all existing supported presets. Do not remove options that currently work.
- Ensure selected state accurately reflects the theme actually applied. Do not show a successful selection while the app remains visually unchanged.
- Provide a sensible default/fallback if a saved theme key is invalid or a preset is removed in a future migration.
- Check contrast, text readability, focus states, disabled states, and chart readability in every theme.

### Theme/UI acceptance tests

1. Select each available theme/preset and verify visible changes across multiple unrelated screens, not only the Settings preview.
2. Navigate away and back; verify the selection remains applied.
3. Restart/reload the app; verify the selected option is restored and still visibly applied.
4. Switch light/dark and verify headers, dialogs, charts, navigation, and controls update together.
5. Select each supported UI/density option and verify its intended layout change is real and consistent.
6. Check for screens or components that remain stuck in hard-coded colors or old styling.

---

## 4. General full-app bug audit

Inspect every major module and its interactions, including but not limited to:

- Home/Today and global navigation.
- Tasks, quick add, tags, due dates, archive, editing, and deletion.
- Time Blocking and all requirements in Section 1.
- Goals, milestones, and links to tasks.
- Skills, habits, Growth Lab, and related progress tracking.
- Future Learning/Learning Roadmap, prerequisites, subskills, notes, tags, and progress stages.
- Things I Want To Do and conversion into goals/tasks where supported.
- Analytics, heatmaps, charts, and historical metrics.
- Journal, reviews, and reflection flows.
- Reminders, alarms, snooze, quiet hours, and workout timers.
- Settings, themes, UI choices, accessibility, privacy, offline behavior, and backup.
- Local AI and optional online features, including clear privacy behavior when network access is used.

Check for crashes, blank screens, freezing, broken controls, navigation loops, stale state, data loss, duplicate records, incorrect calculations, incorrect dates/times, failed persistence, permission errors, unhandled exceptions, and broken module relationships.

A screen opening is not proof that its feature works. Test representative create/read/update/delete and cross-module flows.

## 5. Full mobile UI alignment and usability audit

Inspect the real app at narrow Android dimensions and at wider phone/tablet dimensions where supported. Review both light and dark themes.

Check:

- Alignment, spacing, margins, padding, typography, and visual hierarchy.
- Clipped, overlapping, wrapped, or overflowing text.
- Buttons, touch-target sizes, icon alignment, and reachable actions.
- Lists, cards, tables, charts, and empty/loading/error states.
- Dialogs, menus, bottom sheets, and forms.
- Keyboard obstruction of inputs and controls.
- Scrolling, nested scrolling, sticky elements, and system insets.
- Status bar, navigation bar, and safe-area behavior.
- Accessibility text scaling, contrast, labels, and focus order.

Pay particular attention to Today, Time Blocking, Reminders, Journal, Learning, Growth, Goals, Analytics, and Things I Want To Do.

Keep BloomQuest warm, organic, coherent, and premium. Do not add more cards or decorative effects as a substitute for fixing hierarchy and layout. Do not reintroduce an overcrowded screen.

## 6. Performance and resource optimization

Audit and improve where there is a credible benefit:

- Unnecessary React renders and repeated state updates.
- Duplicate or expensive calculations and effects.
- Memory leaks and uncleaned event listeners.
- Timers, intervals, alarm scheduling, and background work that remain active unnecessarily.
- Large or duplicated assets and avoidable dependencies.
- Excessive animations and expensive canvas/chart rendering.
- Repeated network requests and unnecessary polling.
- Bundle size, startup time, and loading delays.
- IndexedDB/local persistence efficiency and offline recovery.
- Android WebView memory, battery, and rendering behavior.

Preserve reliability, data integrity, accessibility, offline functionality, and reminder delivery. Do not perform an architectural rewrite for cosmetic code cleanliness.

Use targeted checks while fixing individual issues. Do not run a large full regression suite after every small edit. Run broader checks at meaningful checkpoints and the appropriate final suite before release. Do not repeatedly build APKs during small fixes; create the release candidate after the final fixes and verification.

## 7. Android-specific validation

Inspect and verify, as far as the environment allows:

- Correct application ID, version, SDK/build configuration, and package metadata.
- Notification permission behavior and notification channels.
- Exact-alarm scheduling and applicable permission handling.
- Full-screen intent/overlay behavior only where Android and user-granted permissions permit it.
- Background restrictions, battery optimization, reboot recovery, and fallback behavior.
- Reminder rescheduling after edits, deletion, app update, or restart.
- WebView configuration, offline launch, and local persistence.
- Keyboard, back button, system bars, and screen insets.

Do not overstate what the current Android version or test environment can guarantee. Distinguish emulator verification from real-device verification.

## 8. Data safety and regression checks

- Preserve user records and existing features.
- Verify persistence after restart and offline use.
- Verify migrations are safe and do not overwrite existing data.
- Keep planned schedule data separate from actual execution logs.
- Keep each block note, unplanned-time note, and whole-session Journal note separate and correctly linked.
- Verify notification/alarm records are not duplicated.
- Do not use destructive test data against the user's real data.
- Do not expose API keys, tokens, passwords, private credentials, or signing keys in code, logs, APK, or repository.

## 9. Final verification report

Produce a truthful report containing:

- Issues discovered and fixes made.
- Time Blocking implementation and each Section 1 acceptance-test result.
- Header clipping corrections and test dimensions.
- Theme/UI selection corrections and persistence test results.
- Other UI alignment corrections.
- Performance/resource changes.
- Android permission/reminder results.
- Tests actually executed, with passed/failed counts where available.
- Known limitations and anything not tested.

Use only these statuses:

- **VERIFIED** — actually tested and passed.
- **FIXED** — defect corrected and retested.
- **NOT VERIFIED** — not tested or insufficient evidence.
- **BLOCKED** — could not be completed; explain why.

Never claim a screen, feature, permission, test, upload, or build was verified unless there is evidence that it was.

## 10. Final Android APK build and validation

After the implementation, audit, and fixes:

1. Build the final installable Android APK using the actual current project's configuration.
2. Do not substitute an older APK or a build from another branch/session.
3. Confirm build success and that the APK exists with a non-zero file size.
4. Validate package metadata, application ID, version, and APK integrity.
5. Install and launch on an available emulator/device if supported; test launch and critical workflows.
6. Keep the final APK separate from temporary build outputs.
7. If release signing credentials are unavailable, do not invent or expose credentials. Clearly identify the artifact as a debug APK if that is what can be produced.

## 11. APK delivery — direct link and mirror link

The deliverable is the actual APK, not merely a GitHub commit, source ZIP, build log, or completion report.

Provide:

**DIRECT DOWNLOAD** — one direct link to the exact final APK artifact.

**MIRROR DOWNLOAD** — a second link hosted at a separate destination and pointing to the exact same APK.

Where possible, download or inspect both copies and compare SHA-256 checksums. Use only authorized hosting and credentials. Do not invent URLs or claim an upload succeeded when it did not.

If a separate mirror cannot be created in the available environment, say so clearly, explain the specific blocker, and still provide the verified direct APK link if one exists. Never fabricate the mirror link.

## 12. Final continuity checkpoint

Update the canonical project checkpoint/handoff with:

- Final audit date and current branch/commit.
- Completed implementation and fixes.
- Exact verification results and test limitations.
- APK filename, application ID, version, size, and SHA-256 checksum.
- Direct download location and mirror location, if created.
- Remaining limitations or blocked items.
- Exact next action, if any.

Preserve useful project history. Make the checkpoint understandable to a new AI session or a different account without relying on hidden chat context.

## 13. Work discipline and final acceptance

Work in controlled chunks. Complete one chunk, test the relevant changes, and update the checkpoint before moving to the next. Do not jump ahead, silently skip required functionality, or claim completion from a plan or partial dashboard.

Do not stop after writing a report. Execute the required fixes, verify them, build the APK, and deliver the artifact to the extent the environment permits.

The release is complete only when:

- The mandatory Time Blocking requirements are implemented and tested or explicitly marked blocked/not verified with reasons.
- Long header text is displayed without unwanted clipping/truncation.
- Theme and UI selections visibly affect the actual app and persist.
- The full app has received a bug and mobile alignment audit.
- Resource optimization has been performed where justified.
- Critical functionality and data persistence have been checked.
- Android-specific behavior has been checked within the available test environment.
- The final APK has been built and validated.
- A verified direct download link is supplied.
- A verified separate mirror link is supplied, or the exact blocker is disclosed.
- The canonical checkpoint is updated.

**Final response order:** show the two APK links first (or clearly state which one is blocked), then the APK identity/checksum, then the verification report and remaining limitations. Be exact and honest. The actual application is the deliverable.
