# BLOOMQUEST — FINAL TODAY REDESIGN, REMINDER SYSTEM, VISUAL QA & ANDROID APK DELIVERY

**Canonical implementation prompt and cross-session handoff**  
**Project:** `mobinis/Self-care-and-life-changing-v3`  
**Selected Today direction:** HYBRID — focused daily command centre + practical daily workspace + restrained life-OS overview  
**Selected reminder behaviour:** BOTH Normal and Intrusive modes, selectable per reminder  
**Final deliverable:** Corrected application + verified, directly downloadable Android APK

---

# 0. EXECUTION MANDATE

You are continuing an existing application. Do not start a new project, create only a mockup, or stop after writing a plan.

Inspect the real repository, understand its current state, complete the approved remaining work, implement the Today redesign, implement both reminder delivery modes, fix visual and interaction defects, optimize the app, verify the actual result, and deliver the final Android APK.

The user has selected:
- A **HYBRID Today page** combining the strongest parts of a focused daily command centre, a practical daily workspace, and a restrained life-OS overview.
- **BOTH reminder modes**: Normal Android notification and Intrusive alarm-style reminder, selectable for each individual reminder.

Do not ask the user to choose these again.

## Non-negotiable rules

- Preserve the existing repository, architecture, features, user data, relationships, persistence and offline behaviour.
- Do not replace real functionality with mock data, decorative mockups, placeholders or non-working buttons.
- Do not merely recolour existing screens or add more cards.
- Do not make broad architectural rewrites without a verified technical reason.
- Do not silently skip incomplete approved tasks.
- Never claim a feature, permission, visual fix, test or build is complete without verification.
- Browser preview does not prove Android-native behaviour.
- Inspect Git status before editing; do not overwrite uncommitted user work.
- Work in coherent chunks of two or three related tasks. Verify each chunk before proceeding.
- Maintain durable repository checkpoints so another AI session, account or agent can continue without conversation history.
- The user explicitly authorizes the final APK build and wants the APK itself, not merely a GitHub link.
- Do not upload to Catbox or another external host without separate authorization.
- Never invent an artifact path or download link.

**Start implementation after the audit. Do not stop after producing a report.**

---

# 1. REPOSITORY DISCOVERY AND SESSION RECOVERY

Before editing:

1. Read the latest available versions of `BLOOMQUEST_CHECKPOINT.md`, `BLOOMQUEST_MASTER_GUIDE.md`, `BLOOMQUEST_MASTER_PLAN.md`, `BLOOMQUEST_SCREEN_INVENTORY.md`, `BLOOMQUEST_CHANGELOG.md`, `DESIGN_SYSTEM.md`, UX phase documents, reminder notes and Android build instructions. Search for actual filenames; do not assume all exist.
2. Inspect Git branch, latest commits, working tree and uncommitted changes.
3. Inspect package manager, scripts, runtime versions, React/TypeScript/Vite/Capacitor versions, Android/Gradle setup, package ID, version code/name and signing configuration.
4. Inspect the current Today page, reminder model/scheduler, notification integrations, permission handling, themes and shared components.
5. Identify unfinished, partially implemented, unintegrated and unverified approved tasks.
6. Record a baseline with cheap, relevant checks. Do not run expensive full suites repeatedly during small edits.
7. Reproduce important bugs where possible.

Maintain a task ledger with statuses:
- `NOT_STARTED`
- `IN_PROGRESS`
- `IMPLEMENTED_NOT_VERIFIED`
- `VERIFIED`
- `BLOCKED`

Each task needs an ID, description, affected files/modules, dependencies, status and verification evidence. Do not mark something verified from code inspection alone when runtime behaviour is required.

---

# 2. VISUAL NORTH STAR

Use the supplied BloomQuest visual reference image and the user's screenshots of the current Today page. The reference is a **design-language guide**, not a screen template to copy literally.

## Desired atmosphere

Warm, organic, premium, calm, encouraging, modern, human and cohesive. BloomQuest should feel like one connected life OS rather than a collection of unrelated feature cards.

Use a warm cream/off-white foundation, natural greens, restrained terracotta/orange accents, soft yellow highlights and meaningful semantic colours. Keep light and dark themes equally considered. Dark mode should use comfortable charcoal surfaces, not pure black everywhere.

Avoid:
- Neon gradients and excessive glassmorphism.
- Heavy shadows or blur on every component.
- Repeated nested cards and generic habit-tracker styling.
- Giant decorative headers that push actions below the fold.
- Excessive emoji as a substitute for a consistent icon system.
- Decorative charts that do not communicate useful information.
- Walls of statistics, repeated progress rings and arbitrary badges.
- One-off hardcoded styling when shared design tokens should be used.

Use shared semantic tokens for colours, typography, spacing, radii, elevation, icon sizes, touch targets, motion and safe-area spacing. Keep hierarchy clear: primary purpose, primary action, supporting context, secondary tools, advanced actions.

---

# 3. TODAY PAGE — COMPLETE HYBRID REDESIGN

The Today page is BloomQuest's daily command centre. Current screenshots show a warm visual direction but an overly tall, card-heavy and repetitive page. The header is crowded, the floating add action can collide with controls, and important daily sections are buried.

Redesign the actual information architecture and composition, not just CSS.

## 3.1 What Today must answer

- What matters most today?
- What should I do next?
- What time commitments are coming?
- Which reminders need attention?
- How am I progressing?
- How do I quickly add or open something?

Do not display every feature, metric, habit and life domain at full size simultaneously.

## 3.2 Proposed Today structure

Adapt this to actual app data and components while preserving all functionality.

### A. Compact identity/header

Possible content:
- BloomQuest identity/avatar.
- Level and compact XP indicator.
- Streak only if useful and not duplicated.
- Notification entry with unread indicator.
- Theme action if this is the established location.
- Overflow/settings.

Rules:
- Do not put every shortcut in the header.
- Do not show a large profile card that consumes excessive vertical space.
- Never let the floating + button overlap header controls.
- Give the title enough room.
- Move secondary actions into overflow or contextual locations.
- Use a predictable compact height.
- Respect Android status-bar and safe-area insets.
- On narrow screens, reflow deliberately rather than squeezing controls together.

### B. Daily greeting/context

Use a short time-aware greeting and restrained atmospheric accent. It may show a streak if meaningful. Do not let a large decorative hero dominate the first screenful.

### C. Today's focus

Show the selected focus/top priority, real progress, and one obvious action to open, continue or complete it. If none exists, show a useful empty state and a direct create/select action. Never invent progress.

### D. Next actions / Today queue

Combine the most useful next task, upcoming time block and reminder requiring attention. Prioritize by time and urgency. Do not repeat the same item in multiple sections without a clear contextual reason. Distinguish overdue items calmly.

### E. Quick actions

Provide concise access to high-frequency actions such as add task, time block, goal/milestone, learning item and reminder. Use consistent icons, labels, spacing and touch targets. Avoid an oversized grid of unrelated shortcuts.

### F. Schedule summary

Show the next relevant time block or a concise schedule preview, with a clear link to full Time Blocking. Do not embed a second full scheduler in Today.

Preserve planned-versus-actual tracking, including the existing example:
`outcome=completed, actual minutes=45, notes=`

Do not remove time-block relationships, completion state or notes.

### G. Pillar / life-balance overview

The current horizontally clipped cards consume too much space. Replace them with a compact readable summary, a small number of meaningful indicators and a clear route to Manage/full overview. Avoid a wall of progress rings. Handle new/untracked domains without implying that 0% means failure.

### H. Progression Lab targets

Show a limited number of relevant active targets with name, current value/target, unit and compact progress. Provide one obvious logging/increment action where relevant. Avoid making every row a large card. Make controls accessible and label them. Link to the full Progression Lab.

### I. Habits checklist

The current 16-item checklist is too tall for Today. Use progressive disclosure:
- A concise completion summary.
- A small selected/contextual subset of habits.
- A clear View all / Expand action.
- Quick completion controls.
- Readable decrement/current/target/increment controls for quantity-based habits.
- Clear indication that more habits exist.

Preserve every habit, its customization, daily completion and streak logic. Do not silently mark anything complete. The full list must remain accessible.

### J. Reflection and supporting modules

Keep journal, reflection, insights and other features accessible through concise previews or navigation. Do not force every module onto Today.

## 3.3 Composition rules

- Prioritize the first screenful.
- Avoid a long chain of identical white cards.
- Use whitespace intentionally.
- Group related content naturally.
- Align section titles and actions.
- Maintain consistent horizontal gutters.
- Avoid nested rounded rectangles unless hierarchy requires them.
- Do not use fragile fixed offsets for positioning.
- Keep the final scrollable content reachable above bottom navigation.
- The central add action must not cover content, tabs or header controls.
- Test realistic long titles, empty states and populated states.
- Keep forms usable when the Android keyboard is open.

## 3.4 Responsive acceptance

Test at 320, 360, 375, 390 and 412 CSS pixels, plus a larger Android viewport. Test both themes and larger system font/display scaling where available. No horizontal overflow, clipped controls, overlapping labels, hidden buttons or awkward wrapping.

---

# 4. REMINDER SYSTEM — NORMAL AND INTRUSIVE

Implement both modes as real, persistent, per-reminder settings.

## 4.1 Normal notification

A standard Android notification using appropriate notification channels and reminder content.

Expected:
- Appears in the notification shade according to Android settings.
- Uses configured sound/vibration where supported.
- Opens the correct reminder/app destination when tapped.
- Respects schedule, recurrence and existing offsets.
- Does not unexpectedly take over the screen.

## 4.2 Intrusive alarm-style reminder

An optional attention-grabbing alarm-style experience, explicitly selected by the user.

Where Android version, permission state, app eligibility and OS policy allow:
- Use the appropriate full-screen alarm notification/intent mechanism.
- In the foreground, show a dedicated in-app full-screen reminder experience.
- Use configured sound and vibration.
- Show reminder title and relevant details.
- Provide obvious Snooze and Dismiss actions.
- Respect configured snooze duration.
- Stop sound/vibration correctly on dismiss or snooze.
- Avoid duplicate alarms/notifications.
- Never trap the user in an uncloseable screen.

**Do not claim unrestricted overlay over every other app.** Android version, manufacturer behaviour, notification permission, full-screen intent eligibility and special access may restrict this behaviour.

## 4.3 Per-reminder selection

In reminder creation and editing, add a clear section:

**How should this reminder alert you?**
- Normal notification
- Intrusive alarm-style alert

Use a simple, aligned segmented selector, radio group or two clear option rows. Explain the difference briefly.

Requirements:
- Store the choice on each reminder.
- Persist it after restart.
- Editing other reminder fields must not reset it.
- Migrate existing reminders safely to `normal`.
- Do not make intrusive mode the default for old reminders.
- A global default may be a convenience, but individual reminder selection must override it.
- Do not bury the option or create an unnecessary wizard.

## 4.4 Sound, vibration and snooze

Preserve and improve existing sound functionality:
- App-provided sounds.
- User-selected ringtone/sound where Android APIs permit.
- Sound on/off.
- Vibration on/off.
- Configurable snooze duration.
- Existing reminder offsets and recurrence.
- Quiet hours if already supported.
- Graceful handling when a selected sound is unavailable.

Prevent double playback if notification and foreground handling both activate.

## 4.5 Android permissions and OS restrictions

Inspect the actual target SDK and Android implementation. Handle as applicable:
- `POST_NOTIFICATIONS` runtime permission on Android 13+.
- Exact alarm access using the correct API and eligibility rules.
- Full-screen intent permission/eligibility on Android 14+ and later.
- `SYSTEM_ALERT_WINDOW` only if a genuine overlay is necessary and policy-compliant.
- Notification channels and channel importance.
- Vibration API/permission behaviour.
- Boot rescheduling if already required by the product.
- Background/battery restrictions and manufacturer-specific behaviour.

Important:
- Prefer Android's appropriate full-screen alarm notification mechanism over an unrestricted overlay where possible.
- Do not request special access without a real user-visible need.
- Never bypass Android restrictions.
- Query actual permission state; do not infer that permission is granted because a request was launched.
- Explain why access is needed, what it enables and how to change it later.
- Provide a status refresh after returning from system settings.
- If declined, normal reminders must continue working.
- If intrusive mode is unavailable, explain the limitation and offer the best supported fallback.
- Do not repeatedly prompt.
- Handle permission revocation after the feature was enabled.

## 4.6 Reminder UX

Keep settings warm, clear and compact:
- Clear labels and concise explanations.
- Distinct but restrained icons.
- Consistent field spacing.
- Properly aligned switches and controls.
- Predictable button placement.
- Visible permission state.
- Preview/test action where appropriate.

Avoid huge settings cards, nested sheets, tiny controls, text wrapping beneath switches, duplicate settings without clear ownership, or a warning that looks like an enabled state.

## 4.7 Data and scheduling correctness

Inspect the existing model/migrations before changes. Extend the existing persistence layer; do not create a competing reminder database.

Represent, compatibly:
- Delivery mode (`normal` / `intrusive`).
- Sound and vibration preferences.
- Snooze configuration.
- Schedule and recurrence/offsets.
- Stable reminder identity.
- Completion/dismissal state.
- Existing quiet-hour settings where applicable.

Verify:
- No duplicate scheduling.
- Editing cancels/replaces old scheduled alerts.
- Deleting cancels pending notifications/alarms.
- Snoozing schedules exactly one next alert.
- Dismissal stops sound/vibration.
- Reboot behaviour follows existing requirements.
- Time-zone behaviour remains consistent.
- Existing reminders and user data remain intact.

## 4.8 Reminder test matrix

Test normal creation/delivery; intrusive creation/delivery where eligible; mode persistence; migration default; edit time; edit mode; delete; snooze; dismiss; sound off; vibration off; denied/granted/revoked permissions; foreground/background; reboot if supported; multiple reminders close together; duplicate prevention; and fallback when full-screen intent is unavailable.

Clearly distinguish automated tests from manual Android-device verification.

---

# 5. SHARED UI, HEADER, NAVIGATION AND QUICK ADD

Audit shared components so fixes are consistent across the app.

## Header
- Compact responsive composition.
- Separate identity from screen-specific controls.
- Align title and actions.
- Move secondary actions to overflow.
- No arbitrary absolute positioning.
- No wrapping/collisions on narrow screens.
- Accessible labels.
- Correct safe-area handling.
- Do not force identical header content on every screen.

## Bottom navigation
- Preserve approved main destinations.
- Align labels/icons.
- Keep central add action distinct but not intrusive.
- Prevent add button from covering tabs/content.
- Respect gesture navigation and safe areas.
- Add sufficient bottom content inset.
- Verify narrow widths and font scaling.

## Quick Add / Action Sheet
- Group related actions.
- Use short, clear labels.
- Avoid unnecessary full-width stacked buttons.
- Fit viewport and keyboard.
- Comfortable touch targets.
- No nested-sheet confusion.
- Every visible action must work.

Audit dialogs, sheets, buttons, tabs, chips, selectors, inputs, date/time pickers, progress indicators, empty/loading/error states.

---

# 6. VISUAL QA — ACTUAL RENDERED APPLICATION

Do not mark visual QA complete from source inspection alone. Inspect actual rendered screens at mobile sizes, preferably in Android WebView as well as browser preview.

Inspect:
- Today.
- Tasks.
- Time Blocking.
- Goals.
- Growth.
- Skills/habits.
- Future Learning / Learning Roadmap.
- Orbital Mind Map.
- Growth Lab / Looks & Life Maxing.
- Things I Want To Do.
- Progression Lab.
- Insights / Analytics.
- Journal / Reflection.
- Reminders.
- Reminder creation/editing.
- Intrusive reminder experience.
- Settings.
- Quick Add / Action Sheet.
- Global header and bottom navigation.

Look for:
- Cramped headers and overlapping controls.
- Misaligned icons and inconsistent button sizes.
- Bad text wrapping, clipping and horizontal overflow.
- Inconsistent gutters and excessive card nesting.
- Repeated information and awkward empty space.
- Fixed elements covering content.
- Modal/sheet overflow and keyboard obstruction.
- Theme/contrast problems.
- Tiny touch targets.
- Safe-area defects.
- Broken loading, empty and error states.
- Layout shifts.
- Unreadable visualizations.

Test 320, 360, 375, 390 and 412px; portrait; both themes; long titles; empty and populated data; keyboard open; larger text where available.

For each critical screen record viewport, theme, state, defect, fix and verification method. Save before/after screenshots if the environment supports it. Never claim device inspection if only browser preview was available.

---

# 7. ORBITAL MIND MAP AND PERFORMANCE

The Orbital Mind Map has previously been reported as buggy and poorly optimized. Include it even if a prior task list says the redesign is complete.

Inspect node positions, relationships, connections, collision/overlap, canvas/SVG/DOM sizing, centering, pan/zoom, touch gestures, selection, detail navigation, label readability, responsive scaling, re-renders, event listener lifecycle, memory and animation cost.

Do not show all nodes simultaneously if that makes the map unreadable. Use grouping, progressive disclosure, sensible zoom or focus-on-selection while preserving underlying relationships.

Inspect other expensive visualizations, charts, heatmaps and lists too.

Optimize actual bottlenecks:
- React render frequency.
- Expensive calculations.
- List rendering.
- Asset loading.
- Animation and blur/shadow cost.
- Event listener cleanup.
- Timers/background tasks.
- Memory leaks.
- Storage operations.
- Offline startup.
- Android WebView behaviour.

Preserve local-first operation, PWA/offline behaviour, IndexedDB/Capacitor persistence, existing Firebase integration, local AI, optional online resources with clear privacy indication, backups and user-created data. Do not add dependencies without justification.

---

# 8. FINISH REMAINING APPROVED TASKS

Inspect the master plan and checkpoint. Complete approved tasks that are not started, partially implemented, unintegrated or unverified. Do not invent new scope or silently skip work.

Preserve all approved product requirements, including tasks, reminders, goals, time blocking, learning roadmap, skills, growth domains, Things I Want To Do, analytics, reflection, workout timers and local-first AI.

If genuinely blocked:
1. Complete independent work.
2. Record the exact blocker and evidence.
3. Record attempts and remaining work.
4. Do not label it complete.

---

# 9. IMPLEMENTATION ORDER — COHERENT CHUNKS

Work in two or three related tasks per chunk. If a chunk is too large, split it further.

1. **Repository recovery/baseline:** docs, Git, current state, audit, remaining task ledger.
2. **Today architecture:** redesign hierarchy, reduce repetition and card nesting, preserve feature access.
3. **Today responsive polish:** header, quick actions, schedule, pillars, targets, habit summary; verify sizes/themes.
4. **Reminder model and normal mode:** migration, per-reminder selection, standard notifications.
5. **Intrusive mode and Android access:** full-screen/alarm experience where supported, permission explanation, snooze/dismiss/sound/vibration and fallback.
6. **Reminder lifecycle:** edit/delete/reschedule, duplicate prevention, permission changes, reboot if supported, foreground/background tests.
7. **Shared UI:** header, bottom navigation, Quick Add, sheets/dialogs and other high-impact defects.
8. **Orbital Mind Map/performance:** rendering, layout, gestures, navigation, optimization.
9. **Remaining approved tasks:** integration and verification.
10. **Final QA/release:** checks, visual inspection, Android APK, checkpoint and delivery.

At each chunk end, update the checkpoint and task ledger. Do not begin unrelated later chunks before the current chunk is implemented and checked.

---

# 10. TESTING AND VERIFICATION

Use targeted checks during implementation. Avoid expensive full suites after tiny CSS/copy changes. At final release run appropriate broader checks.

Required as applicable:
- TypeScript.
- Lint.
- Production Vite build.
- Relevant unit tests.
- Reminder migration/scheduling tests.
- UI/component tests.
- Integration/regression tests.
- Android Gradle build.
- APK metadata validation.
- Mobile smoke test where available.

Do not weaken tests to make them pass. For failures, distinguish pre-existing from introduced, diagnose regressions and record environment blockers.

Report exact commands and actual results. Label each check `PASSED`, `FAILED`, `NOT RUN` or `BLOCKED`.

---

# 11. FINAL ANDROID APK — EXPLICITLY AUTHORIZED

The user explicitly authorizes the final APK build after implementation and verification.

Requirements:
1. Build from the latest corrected source.
2. Ensure latest web assets are copied/synced into Android.
3. Preserve existing package/application ID.
4. Preserve signing configuration.
5. Avoid unnecessary version identity changes.
6. Produce an installable `.apk`, not only an `.aab`.
7. Use a build variant the user can install, based on available signing configuration.
8. Confirm exact output path and non-zero file size.
9. Inspect package ID, version name, version code and build variant.
10. Verify installability where possible; install/smoke-test if a device/emulator is available.
11. Record any limitation honestly.

The user wants the actual APK download. Do not merely push it to GitHub. Do not upload to Catbox or another external host without separate authorization. Do not fabricate a sandbox link. If direct attachment is impossible, explain why and give the verified output path and a practical retrieval method. Never claim an APK exists if only a web build or Android bundle exists.

---

# 12. CROSS-SESSION / CROSS-ACCOUNT CONTINUITY

Update existing canonical files rather than creating confusing duplicates. Maintain:

## `BLOOMQUEST_CHECKPOINT.md`
Include project/repository, branch/commit, current phase, last completed chunk, in-progress chunk, exact next action, completed/remaining tasks, known defects, changed files, tests/results, build/APK status, uncommitted changes and risks.

## `BLOOMQUEST_CHANGELOG.md`
Record date, chunk/task ID, summary, files/modules, behaviour changes, tests/evidence and limitations.

## `BLOOMQUEST_REMAINING_TASKS.md`
Maintain task statuses: `NOT_STARTED`, `IN_PROGRESS`, `IMPLEMENTED_NOT_VERIFIED`, `VERIFIED`, `BLOCKED`. Do not delete incomplete tasks to make the project appear finished.

## `BLOOMQUEST_RELEASE_NOTES.md`
Record Today redesign, reminder modes/permissions, bug fixes, performance improvements, compatibility notes, known limitations and APK metadata/path.

At the end of every chunk:
1. Update checkpoint.
2. Update task ledger.
3. Record files changed.
4. Record checks and results.
5. State exact next action.
6. Save changes in the repository.
7. Do not rely on chat-only notes.

At the beginning of a new session:
1. Read checkpoint.
2. Read master guide and relevant design/task docs.
3. Inspect Git status and latest commit.
4. Verify the stated current state.
5. Continue from exact next task.
6. Do not repeat completed work unless verification reveals a defect.

A new AI must be able to continue from the repository alone.

---

# 13. FINAL ACCEPTANCE CHECKLIST

## Today
- [ ] Hybrid Today direction implemented.
- [ ] Clear daily command-centre hierarchy.
- [ ] Compact responsive header.
- [ ] No floating add-button collisions.
- [ ] Focus, next actions and quick actions work.
- [ ] Schedule preview links to Time Blocking.
- [ ] Pillar summary is compact and readable.
- [ ] Progression targets are useful and correctly aligned.
- [ ] Habits use progressive disclosure.
- [ ] All habits remain accessible.
- [ ] No fake progress or placeholder data.
- [ ] Bottom navigation does not obscure content.

## Reminders
- [ ] Normal mode works.
- [ ] Intrusive mode works where supported.
- [ ] Per-reminder mode selection persists.
- [ ] Existing reminders migrate safely to normal.
- [ ] Sound and vibration controls work.
- [ ] Snooze and dismiss work.
- [ ] Edit/delete/reschedule work.
- [ ] Duplicate alerts prevented.
- [ ] Permission states are accurate.
- [ ] Permission explanation and status refresh work.
- [ ] Denied/revoked permission fallback works.
- [ ] Android restrictions respected.
- [ ] No misleading promise of unrestricted overlay behaviour.

## QA and release
- [ ] Critical screens visually inspected.
- [ ] 320–412px layouts checked.
- [ ] Both themes checked.
- [ ] Overflow, clipping and alignment defects resolved.
- [ ] Dialogs/sheets fit and keyboard does not hide critical actions.
- [ ] Touch targets are practical.
- [ ] Orbital Mind Map stable and usable.
- [ ] Performance hotspots addressed.
- [ ] Offline/persistence and user data preserved.
- [ ] Remaining approved tasks completed or explicitly blocked.
- [ ] Test results recorded.
- [ ] APK built from latest corrected code.
- [ ] APK metadata/file verified.
- [ ] APK delivered or retrieval limitation explained.
- [ ] Checkpoint, changelog, task ledger and release notes updated.
- [ ] Cross-session handoff is self-contained.

---

# 14. REQUIRED FINAL RESPONSE

Provide an evidence-based release report:
1. Today redesign changes and affected components.
2. Normal/intrusive reminder behaviour and per-reminder selection.
3. Android permissions required and actual status/limitations.
4. Screens and viewport sizes actually inspected.
5. Important bugs fixed.
6. Performance improvements.
7. Remaining tasks: completed, blocked and not run.
8. Exact test commands and results.
9. Android build variant, package ID, version name and version code.
10. APK filename, verified size and direct downloadable artifact.
11. Checkpoint/changelog paths and exact next action if anything remains.

Do not write “everything is complete” without evidence. Clearly state unresolved blockers.

---

# START NOW

Read the repository and checkpoint. Establish the baseline. Implement in controlled chunks.

**Selected Today direction: HYBRID. Selected reminder behaviour: BOTH NORMAL AND INTRUSIVE, selectable per reminder. Required final deliverable: corrected application and a verified, directly downloadable Android APK.**

Do the actual work. Do not stop at planning, mockups, reports or partial code changes.
