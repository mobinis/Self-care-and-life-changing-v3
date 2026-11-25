# BloomQuest — Final Time-Blocking, Planned-vs-Actual Tracking, Mind Map, Heatmap, UI Quality & Performance Specification

**Document type:** Binding implementation and acceptance specification  
**Priority:** Critical — Time Blocking and reminder reliability take precedence over secondary polish  
**Scope:** Fix and optimize the existing application while preserving its established appearance, user data, and every existing feature. Explicit requested changes are the Time Blocking calendar replacement, easier planned-vs-actual logging with custom categories, Growth Lab all-tabs overview, and an optimized or replaced Orbital Mind Map plus improved heatmaps. These changes must preserve the underlying capabilities and records.

---

## 0. Mission and non-negotiable rules

BloomQuest is used as a daily life-management system. Time Blocking is not a decorative calendar or a basic list of tasks: it is a core execution system that helps the user plan the day, be interrupted at the right time, record what actually happened, and understand where their time went.

The implementation is successful only when the underlying behavior works—not merely when a screen looks finished.

### Non-negotiable rules

1. **Time Blocking is the top priority.** Fix its data model, exact-time entry, ordering, calendar visualization, reminders, alarms, completion flow, and time logging before secondary cleanup.
2. **Preserve all existing features and user data.** Do not remove, simplify away, rename into oblivion, or silently disable existing functionality.
3. **Preserve the established visual identity.** Do not perform another global redesign. Only make the specifically requested Time Blocking calendar replacement, Growth Lab layout change, and necessary visual bug fixes.
4. **Do not make superficial fixes.** Correct root causes in data, scheduling, state management, rendering, and native Android integration.
5. **Do not claim Android can bypass system controls.** Full-screen alarms, exact scheduling, notification delivery, sound, and background behavior depend on OS version, permissions, notification-channel settings, device state, and manufacturer restrictions. Implement the strongest legal/supported behavior and an explicit fallback.
6. **No fake verification.** A successful web build is not proof that Android alarms, background delivery, or the actual device UI work.
7. **No wasteful rewrites or upgrades.** Audit the current framework/dependencies first. Replace or update obsolete/broken components only when a demonstrated security, compatibility, reliability, or maintenance issue justifies it.
8. Work in small, testable chunks and update the canonical checkpoint after each chunk.
9. Make planned-versus-actual logging exceptionally quick to complete: minimize typing, prefill known information, and support reusable user-defined categories.
10. The Orbital Mind Map and heatmaps must be useful on a typical Android phone without causing avoidable RAM, CPU, battery, or rendering load. Replace a costly visualization implementation if optimization cannot make it reliably smooth, but preserve the user's data and the feature's useful capabilities.

## 1. Repository reconnaissance and safety gate

Before editing code:

- Inspect the entire repository structure, package scripts, lockfiles, app entry points, routing, state management, persistence layer, native Android/Capacitor configuration, and build pipeline.
- Read the canonical project specification, latest checkpoint/handoff, prior implementation plans, and relevant decision records.
- Determine the actual app architecture and installed dependency versions; do not assume an earlier session's architecture or package ID is still correct.
- Identify the source of truth for tasks, dates, time zones, time blocks, alarms, reminders, journal records, theme settings, and Growth Lab categories.
- Trace the existing Time Blocking flow from user input → persisted record → calendar/list rendering → native scheduling → notification/alarm receiver → completion/check-in → analytics/journal.
- Identify whether alarms are implemented in JavaScript timers, service workers, Capacitor plugins, native Android AlarmManager, WorkManager, or a mixture. Do not trust a timer running only while the app is open as a background alarm solution.
- Establish baseline build/test results and capture screenshots of current screens before modifications.
- Create a backup branch or safe commit before schema migrations or dependency changes, where the repository workflow allows it.

**No destructive migration.** Preserve all current block/task/journal data. If the data model must change, write a migration that maps old records to the new model, is idempotent, and can be tested on a copy of realistic existing data.

## 2. Time Blocking — required product behavior

### 2.1 Use an explicit date-time data model

Every independently timed block/segment must have, at minimum:

- stable unique ID;
- parent session/group ID when it belongs to a split sequence;
- title/activity;
- local calendar date;
- exact start timestamp and exact end timestamp;
- IANA time-zone identifier used when the block was created (for example `Asia/Dhaka`), plus the intended local wall-clock values;
- duration in minutes, derived from start/end rather than independently trusted;
- status: planned, in-progress, completed, skipped, missed, or cancelled;
- reminder enabled/status and delivery configuration;
- optional hard-alarm enabled/status and sound/vibration configuration;
- actual start/end and actual duration where available;
- completion outcome and per-block reflection/note;
- created/updated timestamps and schema version.

Use unambiguous timestamps internally (epoch milliseconds/seconds plus timezone metadata) and retain local date/time inputs for faithful display and editing. Never sort or compare human-readable strings such as `12:45 PM`.

### 2.2 Exact time input — minute precision, not vague ranges

The block creation/edit form must make exact start and end values easy to enter.

Required behavior:

- Use separate, clearly labelled **Start time** and **End time** fields.
- Provide a direct time picker and a practical manual time-entry option with minute precision (HH:MM or localized AM/PM, with an obvious AM/PM selector where applicable).
- Do not force users to choose a broad time range and then re-edit the saved block to correct its actual time.
- Do not silently round or change a typed minute value.
- Show the selected date and timezone context when useful.
- Calculate duration immediately and display it before saving.
- Validate end-after-start. For blocks crossing midnight, require an explicit next-day end or clear overnight option; do not silently reinterpret the date.
- If an existing block is edited, keep its exact times unless the user changes them.
- On validation failure, explain the exact field and reason without clearing entered values.
- Save the record and schedule reminders from the exact saved start/end instants.

**Acceptance:** Entering 12:30 and 12:45 must persist as 12:30 and 12:45 exactly. No save/reopen/re-edit workaround should be needed.

### 2.3 Split one planned period into independent consecutive blocks

A planned period may contain separately timed segments with their own activity, reminder, alarm setting, completion, and actual-time record. Support manual splitting by duration or by explicit boundary times.

Required example:

- Overall planned period: 10:10 PM–10:40 PM (30 minutes).
- Segment 1: 10:10 PM–10:20 PM (10 minutes).
- Segment 2: 10:20 PM–10:40 PM (20 minutes).

The UI must display two independent consecutive blocks—not one combined 30-minute card pretending to be a one-hour block, and never a misleading rounded-hour block.

Rules:

- Each segment has a stable ID and independently editable metadata.
- Segments are contiguous by default when generated from a split (no accidental gaps or overlaps).
- The total segment duration must equal the parent planned period duration unless the user intentionally leaves a gap or changes the parent range.
- Editing a segment must update/reconcile its parent and adjacent segments according to explicit user-visible rules; never silently shift other segments.
- Each segment has its own reminder and completion prompt.
- The parent session may also have a whole-session note (see §2.8).
- Allow a normal unsplit block too; splitting is an option, not a requirement for every record.

### 2.4 Chronological ordering — fix at the data/query layer

This is a critical defect and must be fixed everywhere Time Blocking data is shown.

Sort all blocks for a selected day by their actual start instant in ascending order. Use deterministic tie-breakers such as end instant, then creation timestamp, then stable ID. Sorting must not depend on insertion order, object-key order, string formatting, or the order in which the user created the records.

Example: If the user creates 12:45 first and 12:30 second, the UI must still show 12:30 first and 12:45 second.

Apply the same ordering to:

- calendar/time grid;
- day agenda/list;
- Today page time-block summary;
- upcoming-block view;
- alarms/reminders schedule overview;
- analytics and journal-linked time summaries;
- exported or backed-up records where order is presented.

Additional rules:

- Use a consistent timezone policy when determining the selected day.
- Handle blocks crossing midnight correctly.
- Keep true overlaps visible and detectable. Do not hide them by arbitrarily reordering or shifting their times.
- When two blocks start at the same instant, use stable deterministic tie-breaking and show the overlap clearly.
- Re-sort after create, edit, split, duplicate, import, date/timezone change, and restore.

### 2.5 Replace the existing Time Blocking visualizer with a real calendar/time grid

Replace the current Time Blocking visualizer with a purpose-built calendar-style time-blocking interface inspired by the usability of Google Calendar's time grid. Do not copy Google's branding, icons, proprietary assets, or exact visual design. Keep BloomQuest's existing warm, organic design language and component tokens.

Required calendar behavior:

- Day view as the primary execution view; add week view if the existing architecture can support it cleanly.
- A readable vertical time axis with consistent interval labels.
- Blocks positioned proportionally to their exact start/end times and duration.
- Visually distinct blocks with title, time, duration, and status when space permits.
- Short blocks must not collapse to zero height; use a compact accessible representation and open details on tap.
- Current-time indicator for the selected current day.
- Clear date navigation (previous day, next day, jump to today, date picker).
- Smooth vertical scrolling with a useful default scroll position around the current/first scheduled block.
- Tap an empty time slot to create a block prefilled with that exact time.
- Tap a block to inspect, edit, complete, split, reschedule, or cancel it.
- Drag-to-reschedule may be added only if precise, accessible alternatives (keyboard/manual edit) remain available and drag does not cause accidental time changes.
- Clear rendering of overlaps, adjacent segments, unscheduled gaps, and blocks crossing midnight.
- Mobile touch targets, contrast, and labels remain usable without horizontal scrolling for basic operation.
- Do not place the entire calendar inside a tiny horizontally scrolling card.
- Preserve fast access to agenda/list view where useful, but the main visualization must genuinely read and behave like time blocking.

### 2.6 Mandatory reminder for every planned segment; optional hard alarm

**Every active planned time segment must have a normal reminder enabled by default.** It is not optional for the product to offer a reminder. A user may intentionally disable reminders for an individual segment only through a clear, explicit control; otherwise a reminder is scheduled.

For each segment provide:

1. **Normal reminder** — enabled by default. A time-appropriate notification that identifies the segment and offers relevant actions.
2. **Hard alarm mode** — an independent optional per-segment toggle. When enabled, use the strongest supported Android alarm behavior appropriate to the app's legitimate user-set time-block alert use case.

Hard alarm expectations when permissions and platform policy allow:

- exact scheduling for the specified block boundary;
- alarm-category/high-importance notification channel with sound and vibration;
- user-selected loud ringtone/sound where the platform supports it;
- clear full-screen alarm-style screen when the OS authorizes a full-screen intent and device state permits it;
- prominent Stop/Dismiss and Snooze actions;
- a persistent active-alarm experience until acknowledged, subject to Android notification/channel rules;
- no duplicate firing from multiple receivers or rescheduling paths.

The hard-alarm setting must not silently degrade into an ordinary quiet notification. If required permission is missing or denied, show a clear status on the block and a guided way to enable the permission. Do not display a false “alarm active” state when the alarm cannot actually be scheduled.

### 2.7 Native Android alarm reliability and permission handling

Implement and verify the correct native Android pathway for the project's actual target SDK and app type. Do not rely solely on JavaScript `setTimeout`, browser timers, or an in-memory process.

Audit and handle as appropriate:

- `POST_NOTIFICATIONS` runtime permission on Android 13+;
- notification channel creation, importance, sound, vibration, and the fact that users can change channel settings;
- exact-alarm access on Android 12+ where required, checking `canScheduleExactAlarms()` and reacting when access is granted/revoked;
- the correct alarm scheduling primitive for the requirement: `setExact()` or `setExactAndAllowWhileIdle()` for exact user-timed alerts where appropriate; evaluate `setAlarmClock()` only when the feature legitimately represents an alarm-clock-style alert and its resource/policy implications are justified;
- `USE_FULL_SCREEN_INTENT` and `NotificationManager.canUseFullScreenIntent()` where the app is legitimately eligible and the OS exposes the capability;
- Android 14+ restrictions: full-screen intents are limited to apps whose core functionality qualifies as calling or alarms; do not assume a general productivity app will automatically receive the permission through Google Play;
- foreground/background activity start restrictions;
- device reboot, app update, app force-stop, permission changes, time changes, timezone changes, daylight-saving transitions where relevant, and app data restore;
- unique, deterministic PendingIntent request codes/identifiers per segment and correct cancellation/rescheduling when a block changes;
- exact alarm receivers must remain short and promptly hand off longer processing to an appropriate supported mechanism;
- manufacturer battery optimization/autostart restrictions should be explained with device-specific guidance where possible, not bypassed.

**Platform honesty:** Android does not permit an app to force a screen over every other app in all circumstances. Full-screen presentation depends on OS eligibility, permission, user settings, lock state, and app distribution policy. If full-screen intent is unavailable, the fallback must still make the alarm conspicuous using the highest permitted notification presentation, sound, vibration, and an in-app alarm screen when opened. Clearly tell the user which capability is unavailable and why.

Do not request broad overlay permission (`SYSTEM_ALERT_WINDOW`) as a shortcut for alarm delivery. Only use overlay permission if the existing product has a legitimate separately explained overlay feature and the user explicitly enables it. Do not claim that overlay permission is equivalent to an Android full-screen intent.

### 2.8 Alarm lifecycle and per-block completion check-in

At each segment's scheduled end, trigger its own check-in. This is required even when the segment is short.

Prompt the user to record:

- outcome: completed, partially completed, not completed, interrupted, or skipped;
- actual minutes spent (default suggestion may be planned duration, but user can change it);
- optional activity/result note;
- optionally what distracted or interrupted them, without judgement.

Example record:

`outcome=completed, actual minutes=45, notes=`

For each segment:

- The alert opens the check-in for that exact segment.
- Snooze postpones the alert according to the user's chosen/default snooze interval but does not modify the planned block end time unless the user explicitly edits it.
- Dismiss/Stop silences the active alarm; it must not silently mark the block completed.
- Marking complete records the outcome, actual duration, and note.
- If the user ignores the alert, keep a recoverable missed/pending check-in and show it in the app; do not lose the block's result.
- Do not open multiple duplicate check-ins after duplicate broadcasts or process restarts.
- Let the user complete a check-in later.

### 2.9 Planned-versus-actual logging — make the comparison quick and obvious

The user must be able to record **what was planned versus what actually happened** without navigating through a long form or repeatedly typing information already known to the app. This is a core Time Blocking workflow, not an analytics-only feature.

For each completed, partially completed, interrupted, skipped, or missed segment, provide a compact check-in with two clearly separated areas:

**Planned** (read-only summary by default, editable through the block editor):
- planned activity/title;
- planned category;
- planned start and end;
- planned duration;
- optional planned note or intention.

**What I actually did** (fast-entry area):
- actual activity/result, with a one-tap **Same as planned** option that copies the planned title/category;
- actual category, selectable from built-in or custom categories;
- actual start/end or actual minutes, with a convenient duration control and sensible prefill that the user can change;
- outcome: completed, partially completed, not completed, interrupted, or skipped;
- optional actual-work note and optional interruption/distraction note.

UX requirements:
- Put the actual-work field directly in the end-of-block check-in; do not hide it under a generic “More” menu.
- Prefill the planned activity and category as suggestions, but do not silently assume the actual work matched the plan. The user must be able to choose **Same as planned** or enter a different activity.
- Keep actual duration separate from planned duration. Never overwrite the planned duration with actual minutes.
- Allow saving with only an outcome and actual minutes; notes and custom category are optional.
- Provide a quick-save path with minimal taps, plus an expandable details area for users who want more information.
- Clearly show the difference between planned and actual time after saving (for example, planned 30 min / actual 20 min / 10 min difference) without judgemental language.
- Allow later editing from the block, agenda, and linked Journal record.
- Apply the same simple pattern to unplanned-time records so the user can state what they actually did.

The data model must retain planned and actual values independently, with stable references and timestamps. Historical records must remain interpretable after category names are edited or archived.

### 2.10 Custom categories for plans and actual activities

Provide a built-in category set plus user-created custom categories. The user must be able to add a category from the category picker without abandoning the current block/check-in form.

Required behavior:
- Add, rename, recolor (using accessible theme-safe colors), and archive custom categories.
- Prevent accidental loss of historical records when a category is renamed or archived. Existing records must retain a stable category ID and a safe display snapshot/name as needed.
- Do not allow deletion of a category that is still referenced unless the user explicitly reassigns affected records or confirms a safe archive/reassignment flow.
- Offer the same category system for planned activity, actual activity, and unplanned-time logs. A planned category and actual category may differ.
- Make categories available to filtering and analytics, but do not force the user to choose one to save a record.
- Provide a clear “Add category” action inline in the picker, a sensible default category option, and a category-management screen or compact manager.
- Persist categories locally and include them in backup/export/import and migrations.
- Do not create duplicate categories from case/whitespace variations without warning; normalize names for duplicate detection while preserving the user's chosen display label.
- Support custom category names that are long, non-English, or contain emoji without breaking layout.

**Acceptance:** From a block's end check-in, a user can select an existing category or create a new one inline, record a different actual activity/category from the planned one, and save without reopening or re-editing the record.

### 2.11 Unplanned time logging and session notes


Support unplanned time as a first-class record. Example: the user has 3 hours unplanned, followed by 2 hours planned, and spends the 3 unplanned hours on an activity they want to track.

Required fields:

- start/end or exact duration;
- activity/title (“what I did”);
- optional note for that unplanned period;
- date and time context;
- optional category/tag;
- actual duration.

Do not force the user to create a planned block after the fact just to record unplanned time. Make it possible to log it directly from the Time Blocking screen and place it chronologically in the calendar/agenda using the actual time.

Provide a separate **whole Time Blocking session note/reflection** for the day/session. It must not be conflated with an individual block note or unplanned-time note.

### 2.12 Journal integration

Connect Time Blocking records to the existing Journal module.

- Inspect whether a Journal exists before creating anything.
- If one exists, integrate without creating a duplicate journal system.
- If no usable Journal exists, create a simple, persistent Journal module consistent with BloomQuest's design and architecture.
- Save session-level reflection as a Journal entry linked to the date/session.
- Make per-block and unplanned-time notes accessible from the related Journal entry without duplicating data into conflicting copies.
- Journal entries should link back to their original time blocks.
- Editing a source note must remain consistent wherever it is displayed.
- Preserve old journal data and existing note timestamps.

## 3. Time source and timezone behavior

The user's request is to prefer an internet time reference when connectivity exists and use device time as fallback. Implement this carefully:

- The OS wall clock is required by Android's AlarmManager for epoch-based scheduling. Do not attempt to schedule against a private server clock that differs from Android's system clock.
- When online, the app may obtain a trusted time reference from a reputable HTTPS time endpoint or server Date header, with timeout, validation, and cached offset. Never trust arbitrary response text or a random website.
- Use the network reference to detect significant device-clock skew and to validate/display accurate current time where justified.
- Use the device/OS wall clock immediately when offline, when network time lookup fails, or when the result is stale/invalid. Block creation must never hang waiting for network time.
- Keep a bounded network-time offset for display/diagnostics only; convert the desired local date/time to the OS epoch using a clearly documented timezone strategy.
- Never change the user's device clock.
- Store the IANA timezone ID and local date/time intent for each record. Handle timezone changes explicitly: offer to keep the block at the same absolute instant or preserve its local wall-clock time according to product rules; never silently shift existing blocks.
- Recalculate/reschedule upcoming alarms when system time or timezone changes, and after reboot/app update where supported.
- Display a small status when a major clock discrepancy is detected, such as “Device time differs from network time; scheduled alerts use Android system time.”

## 4. Growth Lab — show every category at once

Change only the navigation/layout behavior needed to make all Growth Lab tabs/categories visible at once.

- Replace horizontally sliding/swipe-only tab discovery with an at-a-glance responsive grid, wrapped category selector, or compact overview that exposes every category without swiping sideways.
- All categories must be discoverable at once on the target mobile viewport.
- Selecting a category must still open its full existing content.
- Preserve each category, its data, actions, progress tracking, and interconnections.
- Avoid shrinking labels to unreadable sizes. Allow vertical scrolling rather than hiding categories off-screen horizontally.
- Do not redesign the rest of Growth Lab unnecessarily.

## 5. Orbital Mind Map — eliminate lag, excessive RAM use, and instability

The current Orbital Mind Map has been reported as poorly optimized, laggy, resource-heavy, and buggy. Treat this as a real performance defect. Do not keep the current implementation merely because it already exists.

### 5.1 Audit and choose the right implementation

- Trace the existing mind map component, graph/tree data model, layout algorithm, rendering library, animation loop, event handlers, state updates, and lifecycle/disposal behavior.
- Measure or profile initial render, interaction responsiveness, memory allocation/retention, CPU use, and behavior as node/edge count grows.
- Find root causes such as continuous force simulation, repeated full graph layout, too many DOM/SVG nodes, unnecessary React re-renders, unbounded graph traversal, duplicate derived state, expensive effects, uncancelled animation frames, and event/listener leaks.
- First determine whether the current implementation can be made lightweight without compromising the user's data or useful interactions.
- If it remains structurally expensive or unstable, replace it with a simpler, resource-efficient mind-map/tree/graph implementation. The replacement may use a lightweight Canvas, SVG, or DOM approach chosen after profiling; do not assume one rendering technology is always best.
- Preserve the meaning of existing nodes, parent/child relationships, cross-links, notes, categories, progress, and navigation. Write a data migration if the representation changes. Never flatten or discard relationships just to make rendering easier.

### 5.2 Required interaction and performance behavior

- Render the visible viewport and nearby nodes first; avoid laying out or updating off-screen content unnecessarily.
- Support practical zoom and pan with clear reset/fit-to-content controls and mobile touch gestures that do not conflict with page scrolling.
- Keep node labels readable; prevent overlapping labels and off-screen controls where practical.
- Support selecting/opening a node, viewing/editing its details, and navigating relationships using the capabilities the current mind map already provides.
- Collapse/expand branches or progressively reveal detail where the data is large.
- Cache stable layout calculations and only recalculate affected portions after a small edit where feasible.
- Avoid continuous animation when the user is not interacting. Use requestAnimationFrame only while an animation or gesture is active, then stop it and release resources.
- Respect reduced-motion settings. Provide a static/non-animated mode.
- Dispose observers, canvases, animation frames, workers, and listeners when the screen unmounts or becomes inactive.
- Avoid loading a large graph library solely for cosmetic effects. Any retained/new dependency must be justified by bundle size, maintenance, compatibility, accessibility, and measured performance.
- If using Canvas, provide accessible selection/detail controls and do not make essential actions canvas-only. If using SVG/DOM, avoid rendering huge numbers of expensive nodes at once.
- Adapt rendering quality to device capability and graph size without hiding or deleting content. Degradation may reduce decorative effects, not the underlying information.
- Include a clear loading/empty/error state and safe handling for malformed or orphaned nodes.

### 5.3 Mind map acceptance tests

- Open the Mind Map repeatedly and navigate away/back; memory must not grow continuously from leaked loops/listeners.
- Test small, medium, and large realistic graphs, including dense relationships and long labels.
- Test pan, zoom, selection, expand/collapse, edit, and return navigation on a touch device/emulator.
- Background the app and return; no duplicate animation loops or stale interaction state may appear.
- Verify that a large graph remains usable and that the main UI does not freeze during initial layout or updates.
- Compare measurements to a recorded baseline. Report device, graph size, render/interaction timings, and observed memory behavior. If exact RAM measurement is unavailable, label it NOT VERIFIED rather than inventing a number.
- Confirm every node, edge, note, and relationship survives app restart and migration.

## 6. Heatmaps and progress visualizations — improve clarity and efficiency

Improve BloomQuest's heatmaps and related progress visualizations while preserving their meaning, existing data, and established visual identity. Do not remove metrics or replace meaningful data with decorative charts.

Required improvements:
- Make heatmaps immediately understandable with a visible legend, clear intensity scale, readable date/day labels, and an explanation of what each cell represents.
- Use consistent theme-aware intensity colors that work in light and dark themes and remain distinguishable for common color-vision deficiencies. Do not rely on color alone; provide accessible labels/tooltips or text descriptions.
- Improve spacing, cell sizing, grid alignment, date navigation, and responsive behavior on narrow phone screens.
- Tapping a cell should show the underlying date/value/details where the data model supports it.
- Provide clear loading, empty-data, no-activity, and error states; do not render empty heatmaps as if values were zero without explanation.
- Keep metric definitions consistent. A color/intensity value must map to a documented value range; do not change the meaning of historical values.
- Add useful date-range controls and context only where supported by the existing data; avoid walls of statistics.
- Keep heatmaps and charts synchronized with saved Time Blocking, actual-time, habit, skill, and other existing records as appropriate.
- Ensure custom categories are filterable/groupable only where a meaningful category breakdown exists; do not invent analytics for missing data.
- Avoid rebuilding the entire heatmap on every small state update. Memoize stable transformations, aggregate by date efficiently, and render only the needed range.
- For large histories, use an efficient grid/canvas/virtualized approach selected after measurement. Do not add expensive chart packages without evidence they are needed.
- Pause or simplify off-screen visualizations and avoid decorative animations that consume battery or CPU.
- Preserve tap targets and accessibility in any Canvas-based rendering through a parallel semantic interaction layer.

Acceptance tests:
- Compare displayed heatmap values against source records for representative dates and date ranges.
- Check light and dark themes, low/high activity ranges, no data, missing data, and long date ranges.
- Verify tooltips/cell details, date navigation, and responsive behavior on phone-sized screens.
- Confirm visual improvements do not alter stored values or analytics calculations.
- Measure render performance with realistic history sizes and check that repeated visits do not leak resources.

## 7. Global UI bug and alignment audit

Audit all screens for defects while preserving the current design language and existing visual choices.

Check and fix:

- misaligned, misplaced, overlapping, clipped, or non-functional buttons;
- inconsistent icon placement, button sizing, spacing, padding, and baselines;
- long headings and header text that truncate with `...` or clip; headers must wrap or adapt height and must not cover controls;
- broken text wrapping, inaccessible contrast, clipped labels, and overflow;
- touch targets that are too small (use platform-appropriate accessible dimensions; aim for at least 48dp where applicable);
- keyboard covering fields/actions, incorrect focus, and missing scroll-to-focused-input behavior;
- system status/navigation bar insets, safe areas, dialogs, bottom sheets, and gesture navigation;
- incorrect back navigation and unexpected nested scrolling;
- light/dark theme consistency; verify that selecting each theme or UI preset changes the actual rendered application (not merely the selected setting), applies across screens, and persists after navigation, reload, and app restart; fix any mismatch;
- empty, loading, error, and offline states;
- layout on narrow and larger Android screens.

Keep buttons near the actions they control and use clear labels. Do not reposition buttons merely for symmetry if it harms the workflow. Do not add decorative cards, unnecessary gradients, animations, shadows, or new styling systems as a substitute for fixing layout.

## 8. Deep optimization — without changing looks or features

Profile and inspect before optimizing. Preserve the user-facing design and feature set.

### Frontend/runtime

- Identify unnecessary React renders, unstable props, duplicated derived state, redundant effects, and expensive calculations.
- Fix memory leaks: unsubscribe listeners, clear timers, cancel requests, and dispose observers/audio/canvas resources.
- Ensure alarm scheduling is native/persistent rather than relying on continuously running app timers.
- Debounce high-frequency search/input where appropriate without delaying exact time saves.
- Virtualize genuinely large lists where beneficial; avoid adding a virtualization dependency to small lists.
- Optimize charts/canvas/visualizers and pause or reduce hidden/offscreen work.
- Lazy-load non-critical routes/modules only where it improves startup without breaking offline use.
- Remove unused dependencies/assets only after confirming no runtime or build-time references.

### Persistence and network

- Batch related writes safely and avoid excessive full-database rewrites.
- Add indexes/queries for date and start timestamp where the storage engine supports them.
- Make migrations transactional or recoverable.
- Avoid network polling for time. Fetch a time reference sparingly, cache it with a freshness bound, and fall back offline.
- Do not send private journal or personal activity data to a server merely to obtain current time.

### Android/resource use

- Prefer scheduled OS alarms over permanent polling services.
- Avoid keeping CPU/wake locks or audio resources active longer than required.
- Use exact alarms only for user-visible exact-time block boundaries and hard alarms; do not create excess recurring exact alarms.
- Cancel replaced/expired alarms and prevent orphan alarms after block deletion.
- Check app startup time, memory pressure, battery behavior, and WebView rendering on a representative Android device/emulator.

### Dependency/framework audit

- Identify unsupported, vulnerable, abandoned, duplicated, incompatible, or clearly obsolete libraries/framework versions.
- Check release notes, compatibility, maintenance status, security advisories, and migration effort before changing anything.
- Upgrade in controlled steps with lockfile changes and targeted tests.
- Do not jump major framework versions or replace the stack purely for novelty.
- Record each dependency change, reason, risk, and verification evidence.

## 9. Required test plan and acceptance criteria

Create automated tests where practical and execute manual Android tests for OS-level behavior. Use fake/test schedules for alarms; do not wait real hours during test runs.

### 9.1 Time input and ordering

- Create 12:45 first, then 12:30; all views show 12:30 before 12:45.
- Create 10:10–10:40 PM; split into 10:10–10:20 and 10:20–10:40; confirm both are separate records/cards and accurately placed.
- Create blocks at 09:05, 09:15, and 09:10 in reverse order; confirm chronological display.
- Edit start/end and verify immediate correct re-sorting and alarm rescheduling.
- Test same start times, overlaps, adjacent blocks, midnight crossing, AM/PM selection, 00:00, 12:00 noon/midnight, timezone changes, and daylight-saving cases where applicable.
- Verify exact minute preservation after save, reload, app restart, and data migration.

### 9.2 Reminder/alarm behavior

For each type, test:

- app open/foreground;
- app backgrounded;
- screen off/device locked;
- device idle/Doze where test tooling permits;
- app process killed (not force-stopped unless explicitly testing platform behavior);
- device reboot;
- notification permission granted/denied;
- exact-alarm permission granted/denied/revoked;
- full-screen intent allowed/denied where supported;
- user-muted notification channel or silent device;
- sound/vibration selected and changed;
- block edited/deleted/completed before firing;
- duplicate/rescheduled receiver events;
- snooze, dismiss, completion, and later check-in.

Verify the notification/alarm actually fires at the expected time on device/emulator. Capture logs and evidence. Record the limitations encountered on each Android version/device.

### 9.3 Completion and time logs

- Confirm each segment triggers its own end prompt.
- Confirm dismissing does not mark a block complete.
- Confirm snooze does not silently change planned time.
- Confirm ignored prompts remain recoverable.
- Confirm planned and actual activity/category/duration remain separate and independently editable.
- Confirm the quick check-in supports Same as planned, different actual activity, and quick save.
- Create a custom category inline, use it for an actual activity, restart the app, and confirm the category and historical records persist.
- Rename/archive a custom category and confirm historical records remain readable.
- Confirm actual duration and notes persist.
- Log 3 hours of unplanned time with activity/note and verify chronology.
- Save a whole-session reflection and verify it appears in Journal and links back to the correct date/session.

### 9.4 Calendar, Growth Lab, and UI

- Verify proportional placement for 5-, 10-, 20-, 30-, 45-, and 60-minute blocks.
- Verify day navigation, today jump, current-time indicator, scrolling, create-by-tapping-slot, edit, split, and overlap visualization.
- Verify every Growth Lab category is visible without horizontal swiping at the target viewport.
- Check header wrapping, controls, touch targets, keyboard, bottom sheets, navigation insets, light/dark themes, and narrow/wide viewports.
- Test Orbital Mind Map with small/medium/large graphs, repeated mount/unmount, pan/zoom, and background/foreground transitions; inspect for memory/animation leaks.
- Compare heatmap cell values with source data and test legends, tooltips, date ranges, empty states, themes, and phone layouts.
- Verify planned-vs-actual entry and custom category creation are fast and do not require leaving the check-in flow.
- Use screenshots for before/after comparison and document all visual defects fixed.

### 9.5 Performance and regression

- Run targeted tests while implementing individual chunks.
- Run type checks, lint/build checks, relevant unit/integration tests, and the appropriate final regression suite at release candidate stage.
- Compare baseline versus final startup/render performance and bundle/dependency size where metrics are available.
- Confirm no critical pre-existing feature regressed.
- Reopen the app and confirm blocks, reminders, notes, themes, and Journal links persist.

### Acceptance gate

Do not declare the Time Blocking subsystem complete unless exact entry, chronological sorting, splitting, calendar placement, native reminders, optional hard alarm behavior, end check-in, unplanned logging, and Journal linking have all been tested or individually marked **NOT VERIFIED/BLOCKED** with evidence and a reason.

## 10. Implementation sequence and checkpoint discipline

Work in controlled chunks; do not attempt a massive unreviewed rewrite.

**Chunk 1 — Diagnose and model:** repository audit, reproduce ordering/time-entry faults, map current reminder pipeline, define/migrate the date-time/segment model. No unrelated visual changes.

**Chunk 2 — Exact entry and chronology:** implement exact minute-level input, validation, stable chronological sorting, timezone-safe date handling, and migration tests.

**Chunk 3 — Segment model and logs:** implement split segments, per-segment completion prompts, actual-time tracking, unplanned-time logging, session notes, and Journal linkage.

**Chunk 4 — Native notification/alarm reliability:** implement mandatory reminders, optional hard alarms, permission state checks, scheduling, cancellation/rescheduling, reboot/time-change handling, and fallbacks.

**Chunk 5 — Calendar visualizer:** replace the existing visualizer with the calendar/time-grid and test proportional placement, navigation, scrolling, overlaps, and mobile use.

**Chunk 6 — Growth Lab and global visual fixes:** expose all Growth Lab categories at once and correct alignment/clipping/button-placement defects without changing the established visual design.

**Chunk 7 — Orbital Mind Map replacement/optimization:** profile the current implementation, fix or replace it with a lightweight stable visualization, and prove data/relationship preservation.

**Chunk 8 — Heatmap and progress visualization improvements:** improve readability, interaction, responsive layout, accessibility, and rendering efficiency without changing the underlying metrics.

**Chunk 9 — Deep optimization and dependency review:** profile, fix proven inefficiencies, review framework/dependency health, and document any justified upgrades.

**Chunk 10 — Final Android QA and release:** run the final test plan, build and validate the installable APK, update checkpoint, and deliver artifacts if explicitly authorized.

After each chunk:

- summarize changes and files touched;
- record tests actually run and results;
- list unresolved issues and risks;
- update the canonical checkpoint with the exact next step;
- commit/checkpoint changes when the existing workflow permits.

Do not start the next chunk if a critical defect in the current chunk remains unresolved unless the reason is documented and the dependency is understood.

## 11. Required final report

Deliver a truthful report with:

1. Repository/architecture findings.
2. Root causes discovered for incorrect time input, ordering, alarm/reminder failures, and UI defects.
3. Implemented fixes, grouped by chunk.
4. Dependency/framework changes and why they were necessary—or confirmation that no upgrade was justified.
5. Exact tests run, with pass/fail counts and evidence.
6. Android device/emulator/OS versions used.
7. Alarm capabilities verified, permissions granted/denied, and limitations.
8. Screenshots of the calendar, block editor, alarm/check-in flow, Growth Lab, and corrected UI.
9. Performance measurements or observations with baseline comparison where possible.
10. Remaining issues labelled **NOT VERIFIED** or **BLOCKED**; never disguise them as completed.
11. Updated canonical checkpoint.

If final APK delivery is authorized, include the real APK filename, application ID, version, file size, SHA-256 checksum, and one verified direct download plus one separate verified mirror of the exact same file. Do not invent or reuse unverified URLs. If a mirror cannot be created in the current environment, say so and provide the verified direct artifact instead.

---

## 12. Official Android technical references

Use current documentation and verify behavior against the app's actual target SDK before implementation:

- Android Developers — Schedule alarms: https://developer.android.com/develop/background-work/services/alarms
- Android Developers — Android 14 behavior changes / secure full-screen intents: https://developer.android.com/about/versions/14/behavior-changes-14
- Android Developers — Notification permission (Android 13+): https://developer.android.com/develop/ui/compose/notifications/notification-permission
- Android Developers — Display time-sensitive notifications: https://developer.android.com/develop/ui/views/notifications/time-sensitive
- Android API reference — AlarmManager: https://developer.android.com/reference/android/app/AlarmManager

**Important engineering note:** Exact alarms and full-screen intents are not interchangeable. Exact-alarm access controls precise scheduling. Full-screen-intent eligibility controls whether an alarm notification may launch a full-screen activity in supported circumstances. Both must be checked separately. Android's restrictions and Play eligibility must be respected.
