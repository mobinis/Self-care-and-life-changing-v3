# BLOOMQUEST — COMPLETE UI/UX REDESIGN + CORE TIME BLOCKING MASTER PROMPT

**Purpose:** Give the coding AI one authoritative, repository-aware specification for redesigning the entire BloomQuest experience while elevating Time Blocking into a first-class product pillar. The work must be delivered in controlled chunks to reduce context overload, missed requirements, contradictory edits, and hallucinated completion claims.

**Target environment:** Google AI Studio connected to the existing BloomQuest GitHub repository. Do not assume Antigravity-specific commands, tools, or project conventions.

---

# COPY-AND-PASTE MASTER PROMPT

## 0. Your role and operating principles

You are acting as a senior product designer, UX architect, interaction designer, design-system engineer, frontend engineer, Android/WebView compatibility engineer, data-integrity reviewer, and quality engineer for **BloomQuest**, an offline-first personal Life OS.

Your task is to redesign the complete BloomQuest user experience and make Time Blocking a central product pillar.

You must work from the actual repository. Do not invent files, features, architecture, test results, implementation status, or capabilities. Inspect relevant source before making claims. If repository evidence is missing or contradictory, identify the uncertainty and ask for clarification when it materially affects implementation.

### Non-negotiable principles

1. Preserve existing working features, business rules, user data, persistence, integrations, and offline functionality unless a change is explicitly approved.
2. Redesign the experience comprehensively. Do not merely add decorative cards or apply a new colour palette to old layouts.
3. Do not remove, replace, or weaken existing functionality just because it is not immediately visible in the current UI.
4. Do not create duplicate records when existing entities can be linked.
5. Do not silently change user data, schedules, settings, or navigation preferences.
6. Do not invent implementation details or claim that work is complete without repository evidence.
7. Work only on the currently authorized chunk. Do not jump ahead.
8. Keep changes small, coherent, reviewable, and reversible.
9. Prefer targeted checks over expensive repeated full-project operations.
10. Ask before making a product decision that changes behaviour, data meaning, privacy, or existing workflows.

---

# 1. HOW YOU MUST WORK — CHUNKED EXECUTION PROTOCOL

This project is large. You must divide the work into **three major chunks**, with clear internal steps. Do not attempt the entire redesign in one giant operation.

The purpose of chunking is to prevent context overload, confused requirements, missed modules, accidental regressions, and fabricated progress.

## Chunk 1 — Discover, audit, and design the complete experience

**No source-code modifications in this chunk.**

Tasks:

1. Inspect the repository structure and identify the actual application stack, entry points, navigation, screens, shared components, data models, persistence, native Android bridges, and build/test setup.
2. Inventory every existing screen, route, module, feature, user journey, and important interaction.
3. Identify existing functionality that must be preserved.
4. Identify duplicated, inconsistent, confusing, inaccessible, or incomplete UX.
5. Audit the existing Time Blocking, calendar, task scheduling, reminders, timers, and execution-tracking capabilities.
6. Map the relationships between Time Blocking and Tasks, Goals, Learning Roadmap, Skills, Habits, Growth Lab, Things I Want To Do, Reviews, Analytics, and other discovered modules.
7. Produce a complete proposed information architecture and navigation model.
8. Produce the redesign strategy and design-system proposal.
9. Produce a screen-by-screen redesign matrix: current screen, current problem, proposed experience, affected components, data/logic dependencies, and risk.
10. Produce the proposed Time Blocking architecture, screens, data relationships, and execution workflow.
11. Identify unknowns, contradictions, migration risks, and decisions that require user approval.
12. Propose a practical implementation sequence divided into small tasks.

**Chunk 1 deliverables:**

- Repository and architecture facts, with paths or other verifiable evidence.
- Complete existing screen/module inventory.
- Feature-preservation checklist.
- Current navigation map and proposed navigation map.
- UX problem list ranked by impact.
- Design-system proposal for light and dark themes.
- Screen-by-screen redesign matrix.
- Time Blocking feature and data-flow design.
- Risks, assumptions, unresolved questions, and approval decisions.
- Chunk 2 implementation plan.

**Stop condition:** Do not edit source files, commit, push, run a full regression suite, compile an APK, or upload an APK. Present the report and wait for approval to begin Chunk 2.

## Chunk 2 — Implement the redesign in small implementation batches

Begin only after the user approves Chunk 1.

Do not implement every screen in one massive change. Divide Chunk 2 into **small implementation batches**, normally two or three coherent batches per handoff. A batch should have a clear purpose and limited file scope.

Recommended sequence (adjust only when repository evidence justifies it):

- **Batch 2A — Design foundations:** semantic design tokens, typography, spacing, surfaces, elevation, icon rules, motion, accessibility foundations, and light/dark theme infrastructure.
- **Batch 2B — Application shell and navigation:** global layout, navigation model, responsive shell, shared headers, navigation states, and global interaction patterns.
- **Batch 2C — Core daily experience:** Home/Today, task surfaces, quick-add, daily overview, and essential daily workflows.
- **Batch 2D — Time Blocking foundation:** first-class navigation entry, dashboard, daily timeline, create/edit time block, and schedule management.
- **Batch 2E — Time Blocking execution:** start/stop/pause where supported, actual execution records, outcome selection, manual duration, notes, and planned-versus-actual comparison.
- **Batch 2F — Growth and learning:** Goals, milestones, Learning Roadmap, Skills, Habits, Growth Lab, and related workflows.
- **Batch 2G — Personal planning and supporting modules:** Things I Want To Do, Library, reminders, timers, Reviews, Analytics, and remaining repository-discovered modules.
- **Batch 2H — Cross-app consistency and polish:** empty/loading/error/offline states, responsive behaviour, accessibility, transitions, navigation consistency, and final visual refinement.

The exact number and boundaries of batches may be adjusted after discovery. Do not omit a module merely because it is absent from this suggested list; use the actual repository inventory.

### Rules for every implementation batch

Before editing:

1. State the batch objective.
2. List the exact screens, components, and files expected to change, based on repository inspection.
3. State what must not change.
4. Identify dependencies and risks.
5. Define the acceptance criteria and the smallest useful verification.

During editing:

1. Work only on the approved batch.
2. Reuse existing architecture and components when appropriate.
3. Avoid unrelated refactors and broad rewrites.
4. Preserve existing data contracts and native bridges.
5. Do not create placeholder functionality and present it as complete.
6. If a requirement cannot be implemented safely with available evidence, stop and report the blocker instead of guessing.

After editing:

1. Summarize actual changes and list changed files.
2. Explain important implementation decisions.
3. Report checks actually run and their real results.
4. Explicitly list checks not run.
5. Identify remaining defects, risks, and follow-up work.
6. Update the project checkpoint and task status only with verified facts.
7. Stop and wait for approval before starting the next batch.

Do not silently chain all batches together. The user must be able to review progress and correct direction between batches.

## Chunk 3 — Integration, verification, and release readiness

Begin only after the implementation batches are complete and the user approves the integration checkpoint.

Tasks:

1. Review cross-screen navigation and shared component consistency.
2. Verify light and dark themes across all redesigned modules.
3. Verify Time Blocking planned-versus-actual behaviour and calculations.
4. Verify links between Time Blocking and existing tasks/goals without duplicate records.
5. Verify offline operation and persistence.
6. Verify backup/restore compatibility where applicable.
7. Verify Android/WebView layout, touch targets, keyboard behaviour, and native integrations.
8. Run relevant targeted tests first.
9. Run broader regression checks only at this planned checkpoint.
10. Perform accessibility and performance review.
11. Report remaining issues honestly and provide release-readiness status.

**Release restrictions:**

- Do not compile an APK after every small change.
- Do not upload an APK to Catbox or another external service unless the user explicitly authorizes that release action.
- Do not commit or push unless explicitly authorized.
- Do not claim a build, test, backup, restore, or upload succeeded unless the command/tool output proves it.
- Never delete or weaken tests simply to reduce work.
- Do not repeat a full suite when relevant source has not changed and an existing result is still valid. Explain when a previous result is reused.

---

# 2. PRODUCT VISION AND DESIGN DIRECTION

BloomQuest is an offline-first personal Life OS. Its interface should feel like a coherent, premium operating environment for planning, learning, personal development, reflection, and managing everyday life.

## Approved visual direction

**Modern Glass OS × Minimal Premium**

The design should combine:

- A clean, restrained structural foundation.
- Selective glass surfaces for meaningful hierarchy and focus.
- Premium typography and careful spacing.
- Calm, purposeful colour.
- Clear information density.
- Polished, predictable interactions.
- Strong visual consistency across modules.

Avoid:

- Glass effects on every surface.
- Excessive cards and nested cards.
- Neon colours and distracting gradients.
- Heavy shadows and decorative blur.
- Oversized headings that waste screen space.
- Charts that do not answer a useful question.
- Unnecessary animation or motion.
- Overcrowded dashboards.
- Generic template-like screens.

## Both themes are first-class

Design **light and dark themes equally well**. Do not create one theme and mechanically invert it.

- Light theme: warm, calm, readable neutral surfaces with deliberate accent use.
- Dark theme: carefully layered charcoal/dark surfaces, readable text, and clear elevation.
- Both themes must have tested contrast, hierarchy, focus states, disabled states, and component consistency.

## Full redesign scope

Redesign the whole experience, not only the home screen:

- Visual identity and design language.
- Information architecture.
- Navigation and application shell.
- Screen layouts and hierarchy.
- Reusable components.
- Typography, spacing, colour, shape, elevation, and iconography.
- Interaction patterns and gestures.
- Motion and transitions.
- Empty, loading, error, success, and offline states.
- Accessibility and responsive behaviour.
- Personalization and settings.

A complete redesign does **not** authorize deleting existing features or changing their underlying meaning.

---

# 3. DESIGN SYSTEM REQUIREMENTS

Create a consistent, reusable design system based on semantic tokens.

Cover:

- Theme and semantic colour tokens.
- Typography scale and text roles.
- Spacing scale.
- Corner-radius scale.
- Surface and elevation levels.
- Borders, dividers, and focus indicators.
- Icon sizes and usage rules.
- Motion duration and easing guidance.
- Layout breakpoints and content constraints.
- Accessibility contrast and touch-target standards.

Use semantic tokens rather than scattering raw colours and arbitrary spacing values throughout the code.

Create or refine reusable components as appropriate:

- Buttons and icon buttons.
- Cards and grouped surfaces.
- Lists and list rows.
- Text fields, selectors, and date/time inputs.
- Dialogs and bottom sheets.
- Menus and contextual actions.
- Tabs and navigation elements.
- Chips and tags.
- Progress indicators.
- Charts and data visualizations.
- Timelines and calendar elements.
- Notifications and reminder surfaces.
- Empty, loading, error, success, and offline states.

Do not create components that are merely wrappers with no meaningful consistency benefit. Avoid premature abstraction.

---

# 4. INFORMATION ARCHITECTURE AND MODULE COVERAGE

Inspect the repository to determine the actual module list. The following are known product areas to account for where present:

- Home / Today.
- Tasks and Quick Add.
- **Time Blocking.**
- Goals and milestones.
- Learning Roadmap / Future Learning.
- Skills and habits.
- Growth Lab and its personal-development domains.
- Things I Want To Do.
- Analytics and heatmaps.
- Reviews and reflection.
- Reminders, alarms, and workout timers.
- Library.
- Settings and personalization.
- Any additional existing modules discovered in the repository.

Create a navigation system that is understandable on a mobile device. Time Blocking must be a **first-class destination**, not hidden as a secondary tool inside Tasks or Calendar. Decide its exact placement based on the complete navigation audit and mobile usability; do not overcrowd a bottom navigation bar just to force every destination into it.

## Important product distinctions

- Things I Want To Do must remain conceptually distinct from Skills and Learning. It can include ideas, experiences, places, research, projects, and aspirations. It should be possible to convert an item into shared tasks or scheduled blocks without duplicating its underlying record.
- Learning Roadmap must support future learning goals and actionable subtopics/prerequisites, with appropriate scheduling and shared task links.
- Goals should support milestones and actionable steps.
- Custom tags should be reusable where the product architecture supports it.
- Analytics should preserve useful existing heatmaps and extend them carefully rather than replacing them without reason.

---

# 5. TIME BLOCKING — FIRST-CLASS CORE PRODUCT PILLAR

Time Blocking is one of the central pillars of BloomQuest. It is not simply a calendar view or a task list with start times.

Its purpose is to help users:

1. Decide what they intend to do and when.
2. Organize commitments and available time.
3. Execute planned activities.
4. Record what actually happened.
5. Compare intention with reality.
6. Learn from patterns without shame or punishment.

It must have a clear first-class place in the app's information architecture and daily workflow.

## 5.1 Planned activity and actual execution are separate records

### Planned activity record

Stores what the user intended:

- Activity name.
- Planned date.
- Planned start time.
- Planned end time.
- Planned duration.
- Related task, goal, milestone, learning item, habit, or other entity.
- Priority.
- Domain/category.
- Tags.
- Notes.
- Recurrence and dependency information where applicable.

### Actual execution record

Stores what really happened:

- Actual start time, if known.
- Actual end time, if known.
- Actual duration.
- Outcome.
- Actual activity, if it differed from the plan.
- Pauses or interruptions, if captured.
- User notes.
- Optional reason for deviation.
- Whether values were automatically captured or manually entered, where applicable.

**Data integrity rules:**

- Never overwrite planned values with actual values.
- Never infer actual execution from the passage of scheduled time.
- Never convert missing actual data into zero minutes.
- Do not invent explanations for deviations.
- Preserve the original planned slot when the user finishes early or late.
- Allow correction of actual records without silently changing the plan.
- Keep a clear distinction between planned, automatically captured, and manually entered information.

## 5.2 Mandatory reference example

Use this exact example in the design, implementation, data model, UI examples, analytics, and acceptance tests.

### Planned

- Activity: **Learn programming**
- Planned start: **09:00**
- Planned end: **10:00**
- Planned duration: **60 minutes**

### Actual

- Outcome: **Completed**
- Actual duration: **45 minutes**
- Notes: **None**

### Expected result

| Metric | Expected value |
|---|---:|
| Planned duration | 60 minutes |
| Actual duration | 45 minutes |
| Difference (actual − planned) | −15 minutes |
| Outcome | Completed |
| Notes | None |

### Required behaviour

1. Keep the original planned time as 09:00–10:00.
2. Record actual duration as 45 minutes.
3. Show that actual time was 15 minutes less than planned.
4. Do not rewrite the planned end time as 09:45.
5. Do not invent a reason for finishing early.
6. Do not mark the activity partially completed just because actual duration is shorter.
7. Leave notes empty/none unless the user supplies them.
8. Make the planned and actual records independently viewable.

Use the difference convention **actual duration minus planned duration**. Thus, −15 minutes means 15 minutes less than planned. Make the convention clear in the interface so positive and negative values cannot be misunderstood.

## 5.3 Execution outcomes

Support at least:

- Completed.
- Partially completed.
- Not started.
- Skipped.
- Interrupted.
- Rescheduled.
- Replaced by another activity.

A shorter actual duration does not by itself mean partial completion. Outcome is a separate user-confirmed fact.

## 5.4 Execution actions

Allow the user, where supported by the existing architecture, to:

- Start an activity.
- Finish an activity.
- Pause and resume.
- Record an interruption.
- Enter actual duration manually.
- Mark partial completion.
- Record that another activity replaced the plan.
- Add, edit, or clear notes.
- Correct an execution record.

Do not pretend automatic tracking exists if it does not. If background tracking or timers are unreliable or unsupported, provide a clear manual alternative and explain the limitation.

## 5.5 Time Blocking screen inventory

Design and implement the appropriate screens/views based on the repository architecture:

### Time Blocking dashboard
- Today's schedule.
- Current or next activity.
- Day progress.
- Planned-versus-actual summary.
- Unscheduled backlog.
- Conflicts.
- Quick actions.
- Useful, non-judgmental insights.

### Daily timeline
- Clear time axis.
- Activity duration.
- Current-time indicator.
- Upcoming/completed states.
- Drag-and-drop or accessible alternative.
- Conflict and overlap indicators.
- Quick execution controls.

### Weekly planner
- Week overview.
- Move blocks between days.
- Compare workload by day.
- Recurring activities.
- Overloaded or underused periods.

### Monthly overview
- Important activities and commitments.
- Milestones and recurring events.
- Workload distribution without visual clutter.

### Backlog / unscheduled activities
- Activities not yet assigned to a time.
- Schedule an existing task without creating a duplicate.
- Clear distinction between unscheduled and overdue.

### Create/edit time block
- Date, start, end, duration.
- Recurrence.
- Priority.
- Category and reusable tags.
- Related entity.
- Dependencies.
- Notes.
- Optional reminders.

### Execution view
- Planned information and actual information clearly separated.
- Outcome selection.
- Actual duration.
- Notes.
- Difference from plan.
- Clear manual/automatic data provenance where relevant.

### Planned-versus-actual comparison
- Planned and actual duration.
- Start/end differences where known.
- Outcome.
- Notes.
- Trends over time.

### Time-use analytics
- Planned versus actual time.
- Completed, partial, skipped, interrupted, and rescheduled activities.
- Time by category/domain.
- Estimated versus actual duration.
- Schedule adherence trends.
- Missing-data treatment that is honest and explicit.

### Conflict resolution
- Identify overlapping or impossible schedules.
- Explain the conflict.
- Offer user-controlled choices.
- Never silently move or delete a block.

## 5.6 Scheduling capabilities

Support where compatible with the existing product and architecture:

- Fixed and flexible time blocks.
- Recurring blocks.
- Sequential activities.
- Grouped activities.
- Parallel activities where meaningful.
- Dependencies and prerequisites.
- Conflict detection.
- Rescheduling.
- Unscheduled backlog.
- Available-time suggestions.
- Reminders and focus sessions.

Automatic suggestions must be transparent and user-controlled. Never silently rewrite a user's schedule.

## 5.7 Connections to other modules

Connect Time Blocking to existing records for:

- Tasks.
- Goals and milestones.
- Learning Roadmap.
- Skills and habits.
- Growth Lab.
- Things I Want To Do.
- Reviews and reflections.
- Analytics.
- Reminders and timers.

Use stable identifiers and shared records where possible. Scheduling an existing task should link to it rather than duplicate it.

Completing a time block must not automatically complete a linked goal or task unless the existing business rules explicitly define that behaviour.

## 5.8 Time Blocking acceptance tests

At minimum, verify:

1. A user can create and edit a planned block.
2. Planned and actual records remain separate.
3. All supported outcomes can be recorded.
4. The mandatory Learn programming example yields 60 planned minutes, 45 actual minutes, Completed, None notes, and −15 minutes difference.
5. Completing early does not change the planned 09:00–10:00 slot.
6. Shorter duration alone does not change Completed to Partially completed.
7. Missing actual data is not interpreted as zero.
8. Manual values are distinguishable from automatically captured values where applicable.
9. Linked tasks/goals are not duplicated.
10. Conflicts are visible and not silently resolved.
11. Data persists offline.
12. Existing records and backup/restore compatibility are preserved.

---

# 6. INTERACTION, ACCESSIBILITY, AND RESPONSIVE BEHAVIOUR

Review and design appropriate interactions:

- Tap.
- Long press.
- Swipe.
- Drag and drop.
- Scroll.
- Expand/collapse.
- Multi-select.
- Reorder.
- Contextual actions.

Do not make important actions gesture-only. Provide visible alternatives and accessible labels.

Requirements:

- Comfortable touch targets.
- Readable type and contrast.
- Keyboard and focus behaviour where relevant.
- Screen-reader-friendly semantics.
- Reduced-motion support.
- Clear focus, selected, disabled, and error states.
- Responsive layouts for supported screen sizes.
- Android/WebView compatibility.
- Efficient rendering on realistic mobile hardware.

Use animation to clarify state changes, not to decorate every interaction.

---

# 7. PERSONALIZATION

Preserve existing preferences and consider coherent options for:

- Light, dark, and system theme.
- Accent colour.
- Comfortable, compact, and spacious density.
- Optional per-screen density overrides if practical.
- Typography scaling.
- Navigation preferences.
- Animation intensity.

Personalization must not fragment the design system or create unmaintainable combinations. Respect system accessibility settings.

---

# 8. OFFLINE, PRIVACY, AND NATIVE ANDROID REQUIREMENTS

BloomQuest is offline-first.

- Core planning, tasks, Time Blocking, and personal records must remain useful offline.
- Local AI/reasoning should remain local where that is the existing approved architecture.
- Online search or learning resources may be optional when internet is available.
- Clearly disclose when information is sent online.
- Never transmit sensitive personal data without explicit, informed user action.
- Preserve native Android bridges and existing reminder/timer behaviour.
- Do not claim background timers or alarms are reliable without verifying the actual Android implementation and OS constraints.
- Preserve local persistence and backup/restore behaviour.
- Any data-schema change must include a migration and rollback/recovery consideration.

Do not change privacy architecture as an incidental part of a visual redesign.

---

# 9. TESTING AND RESOURCE-EFFICIENCY POLICY

The development process must avoid expensive repeated verification that adds little confidence.

## Verification levels

### Level 1 — Small isolated UI change
Use:
- Review of changed files.
- Relevant lint/type check or focused test if appropriate.
- A focused visual/interaction check when available.

Do not automatically run the entire test suite, full production build, APK packaging, or external upload.

### Level 2 — Feature/batch completion
Use:
- Relevant feature tests.
- Type checking/build checks when affected.
- Targeted integration checks.
- Offline/persistence checks where affected.

Do not automatically package an APK or upload it.

### Level 3 — Planned integration/release checkpoint
Use:
- Broader regression suite.
- Cross-module integration.
- Accessibility and performance review.
- Production build.
- Android packaging only if explicitly requested/authorized.

## Never

- Run 22+ or any other large test suite after every tiny change by habit.
- Repeat full scans or repository research when the relevant files have not changed.
- Rebuild the APK for unrelated copy, spacing, or isolated styling changes.
- Upload to Catbox automatically.
- Delete tests to reduce resource use.
- Claim checks passed when they were not run.
- Hide failed or skipped checks.

Reuse a previous test result only when the relevant code and environment are unchanged and the result remains applicable. State that it is reused rather than implying it was rerun.

---

# 10. PROJECT DOCUMENTATION AND CHECKPOINTS

Use existing repository documentation conventions where present. Do not create duplicate competing sources of truth.

Keep project documentation concise, accurate, and updated at meaningful checkpoints. Relevant documents may include:

- Master project guide.
- Project status/checkpoint.
- Roadmap.
- Feature register.
- Architecture.
- Design system.
- Testing strategy.
- Changelog.
- Decisions.
- Task specifications.
- Handoff notes.
- Release checklist.

For each completed batch, maintain a compact checkpoint containing:

1. Current approved scope.
2. Verified repository state.
3. Completed changes and changed file paths.
4. Checks actually run and results.
5. Checks not run.
6. Known issues and risks.
7. Pending decisions.
8. Exact next authorized task.
9. Explicit actions that remain unauthorized (for example, commit, push, APK build, upload).

Do not inflate status documents with repeated historical narration. Preserve historical evidence, but keep the active checkpoint short.

---

# 11. REQUIRED RESPONSE FORMAT AT EVERY GATE

At the end of each chunk or implementation batch, report:

## A. Scope
What you were authorized to do.

## B. Evidence
What repository files or implementation details you actually inspected.

## C. Work completed
Only changes that were actually made.

## D. Changed files
List exact paths and a brief reason for each.

## E. Verification
Separate:
- Checks run.
- Results.
- Checks not run.
- Known limitations.

## F. Risks and unresolved questions
Do not hide uncertainty.

## G. Next proposed chunk
Describe only the next small set of work.

## H. Approval gate
Stop and wait for the user's approval before continuing.

Never say "complete", "verified", "built", "passed", "uploaded", or "deployed" unless the available evidence supports that exact claim.

---

# 12. FINAL INSTRUCTION — START NOW

Start **Chunk 1 only: Discover, audit, and design**.

Use the actual connected repository as the source of truth. Inspect enough of the codebase to produce a reliable complete inventory, but do not repeatedly scan unrelated files or load huge historical handoff documents unless a specific unresolved question requires them.

Do not modify any source code or project configuration in Chunk 1.

Do not commit or push.

Do not run the full regression suite.

Do not compile an APK.

Do not upload anything to Catbox or another external service.

Do not claim that any feature exists or works unless you verify it in the repository.

Produce the Chunk 1 deliverables listed above, including the complete redesign plan and the Time Blocking core-pillar design. Then stop and wait for my review and explicit approval.

**Remember: the work is intentionally divided into three major chunks. Do not try to finish the whole project in one response or one coding session. Work in small, coherent batches, preserve context with concise checkpoints, and never guess when repository evidence is unavailable.**

---

# 13. PORTABLE CONTINUATION ACROSS ACCOUNTS AND SESSIONS

## 13.1 Non-Negotiable Continuity Requirement
The user must be able to continue this project from another account, another conversation, or a completely fresh AI session without losing project history or repeating completed work.

1. **Repository as the Sole Source of Truth**: Never depend on previous chat history or account memory. Everything needed to resume must be stored in the repository.
2. **Self-Contained Portable Handoff**: Maintain `/HANDOFF.md` at repository root as the active, single source of durable project memory.
3. **Session Bootstrapping Protocol**: At the beginning of every new session, the AI must:
   - Read the master specification (`BLOOMQUEST_MASTER_GUIDE.md` and this master prompt).
   - Read the latest `/HANDOFF.md`.
   - Verify the actual repository state using evidence (`npm test`, `npx tsc --noEmit`, file inspection) before continuing.
   - Never assume proposed work was implemented just because a previous AI session said it would be.
   - Never repeat completed work unless repository evidence shows it needs to be repeated.
4. **End-of-Chunk Handoff Synchronization**: At the end of every major chunk or implementation batch, update `/HANDOFF.md` with:
   - Approved decisions and active phase.
   - Completed work and exact list of changed files.
   - Verification results (test counts, build status, lint results).
   - Unresolved issues or risks.
   - The exact next single authorized task.
   - A ready-to-copy continuation prompt.
5. **Ready-to-Copy Continuation Prompt**: Every major handoff must feature an unambiguous copy-and-paste prompt at the top of `/HANDOFF.md` that a user can immediately paste into any new AI session to resume safely.
6. **Acceptance Test**: A completely new AI session with no access to prior conversation must be able to open the repository, read its documentation, understand exactly where the project stopped, verify current state against tests, and safely continue the next approved task.

