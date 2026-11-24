# BloomQuest Beta Redesign Specification

## Selected direction

**Beta is selected.** The redesign should make the default experience calm and low-friction while keeping deeper tools available when the user needs them.

The selected combination is:

- **Time Blocking:** agenda first, optional visual timeline second.
- **Feynman Recall:** guided explanation loop with simple prompt-deck entry.
- **Mind Map:** outline first, auto-laid-out map view second.
- **Today:** layered command center with one clear primary action.
- **Layouts:** calm editorial default with controlled density for advanced screens.

This document is the product and implementation companion to the upload-ready prompt:

`BLOOMQUEST_BETA_REDESIGN_MASTER_PROMPT.txt`

## Protected behavior

Alarms and reminders remain exactly as they are. None of the Beta work may change scheduling, delivery, snooze, escalation, dismissal, vibration, sound timing, notification channels, permissions, Android receivers, Android services, boot handling, background execution, native alarm bridges, or reminder IDs.

The redesigned features may reference existing reminders. They must not retime, reschedule, duplicate, replace, escalate, or otherwise modify them.

## Beta design philosophy

The current problem is not that the app lacks features. The problem is that important actions are buried under friction, competing information, uncomfortable layouts, and unreliable interactions.

Beta therefore follows five rules:

1. The default view answers the immediate question quickly.
2. The user can complete the common action without precision dragging or long forms.
3. Advanced depth is available but does not occupy the first screen.
4. Existing records remain canonical.
5. Every interaction has a safe recovery path.

## Feature architecture

The implementation should separate four layers:

```text
Canonical records
  Existing practices, tasks, completions, reminders, goals, and reviews

Feature models
  Time blocks, recall attempts, mind-map structure, Life Systems

Pure view models
  Today agenda, next action, due recall, recovery state, map layout

Presentation
  Agenda, timeline, prompt loop, outline, map, layered Today cards
```

A view model must not silently become a second source of truth. A selector should be pure. A component should not mutate unrelated state while rendering.

## Time Blocking specification

### Default view

The default is a local-date Today agenda. It shows the current or next block, chronological items, durations, status, and a visible Add block action.

The user should not need a week grid to understand what is next. The week view is secondary and planning-focused.

### Creation flow

The first form asks for title, start time, and duration. It may optionally link an existing task, practice, Life System, or reminder. Type, energy, and notes remain secondary.

Duration presets should include 5, 15, 25, 45, and 60 minutes. Custom duration remains available.

### State model

A block can be planned, in progress, done, moved, skipped, or paused. A missed block does not automatically move every later block. The user chooses later, tomorrow, recovery, skip, or pause.

### View model example

```ts
type TimeBlockViewModel = {
  block: TimeBlock;
  isCurrent: boolean;
  isNext: boolean;
  isLate: boolean;
  linkedLabel?: string;
  primaryAction: 'start' | 'continue' | 'complete' | 'recover' | 'review';
};
```

This derived object is not persisted.

### Timeline

Add the timeline only after the agenda works. It must not be the only editing method. Drag and resize need tap, keyboard, and form alternatives.

### Performance

Keep draft changes local. Save on meaningful confirmation, not every pointer move. Memoize date selectors. Do not generate thousands of time rows. Measure list rendering and timeline rendering with realistic data.

## Feynman Recall specification

### Default session

A session begins with one topic and one short prompt. The user answers briefly, rates confidence, sees a reference or reflection prompt, and chooses a later review. A deeper explanation loop is available without being mandatory.

### Prompt modes

The first release should provide Definition, Explain simply, Why, How, Example, Non-example, Compare, Cause/effect, Misconception, Apply, Teach-back, Free recall, One-minute recall, Error correction, and Transfer.

Show a small recommended set first. Put the complete set behind More modes.

### Guided loop

```text
Prompt
  ↓
Short answer
  ↓
Confidence rating
  ↓
Reference answer or clearly labelled reflection prompt
  ↓
Missing piece / revise explanation
  ↓
Next review choice
```

Do not require long written essays. Do not treat confidence as correctness. Do not generate authoritative feedback without a trusted reference.

### Review choices

Use Soon, Tomorrow, In a few days, Next week, and Later. The schedule should be spaced and adjustable. Do not claim that an expanding interval algorithm is universally optimal. Do not create alarm notifications as part of this redesign.

### Feedback language

Feedback should identify a useful next move, such as adding a mechanism, example, non-example, distinction, cause, or application. It should not grade the user’s worth or create fake mastery.

## Mind Map specification

### Source of truth

The map is a hierarchy with one root and ordered children. The outline is the authoritative editing mode. The visual map is a derived view.

### Required actions

Create root, add child, rename, edit note, reorder siblings, collapse, expand, search, focus, fit to view, center selection, undo, redo, delete with warning, and link to existing records without duplication.

### Mobile

The outline is the default on mobile. The map is optional. A tiny zoomed-out canvas is not acceptable as the only mobile view.

### Rendering

Separate graph data from viewport state. Memoize nodes. Stabilize callbacks. Clean up pointer listeners. Avoid layout recalculation for every keystroke. Auto-layout first; manual positioning is optional.

## Today specification

### Layer 1

Show one primary Life System and one next useful action. If there is no system, show a calm setup state.

### Layer 2

Show only relevant context: current or next Time Block, recovery action, due recall, or existing reminder reference.

### Layer 3

Show secondary links to Systems, Time Blocking, Feynman Recall, and Mind Map. These must not compete with the primary action.

### States

Implement calm start, active, low-energy, bad-mood, time-pressure, missed-plan, illness/emergency, and empty states. Low-energy reduces choices; it does not delete data. Illness/emergency supports pause and care-first language.

## Layout system

Use readable typography, generous spacing, restrained cards, strong hierarchy, and few semantic colors. Advanced screens can offer a controlled density setting, but density must not shrink touch targets or reduce readability.

On phones, use one column, agenda lists, bottom sheets, and outline views. On tablets, use an optional split view. On desktop, use extra space for breathing room and context rather than additional widgets.

Avoid nested scroll containers, tiny controls, decorative gradients, fake progress, duplicate cards, vague labels, and non-functional actions.

## Migration and backup

Start with compatibility adapters if the old data model is unclear. Prefer optional fields and deterministic normalization. Make migrations sequential and idempotent. Preserve unknown fields where safe. Test old state, current state, repeated migrations, backup export/import, missing links, deleted media, and quota behavior.

Do not rewrite completion history. Do not duplicate existing practice events because a new screen displays the practice.

## Implementation phases

### Phase 0: audit

Inspect the real repository, map current data flows, identify protected files, document current behavior, and capture baseline performance and layout issues.

### Phase 1: relief

Implement the agenda-first Time Blocking view, the layered Today hierarchy, and the usable Mind Map outline. Keep the scope small enough to review.

### Phase 2: recall loop

Implement Feynman prompt categories, short answers, confidence, reference/feedback, and simple spaced review choices.

### Phase 3: visual depth

Add the Time Blocking timeline and auto-laid-out Mind Map view after the underlying models are stable.

### Phase 4: hardening

Run migration, backup, performance, accessibility, responsive, and alarm regression checks. Document known limitations and the next session’s exact starting point.

## Acceptance criteria

The Beta redesign is not complete unless:

- Time Blocking is usable without precision dragging.
- Today shows one clear next action.
- Feynman Recall supports short retrieval and several prompt modes.
- Feedback is useful and not falsely authoritative.
- Review timing is spaced and adjustable.
- Mind Map has a real root-and-branch structure.
- Mind Map outline mode works on mobile.
- Mind Map remains responsive with realistic data.
- All core actions work at 320px width.
- Keyboard and touch alternatives exist.
- Existing data loads and backups round-trip safely.
- No duplicate completion history is created.
- No alarm/native behavior changes.

## Required verification

```bash
npm test
npx tsc --noEmit
npm run build
```

Manual QA must include phone, tablet, desktop, light mode, dark mode, keyboard navigation, reduced motion, screen-reader labels, no horizontal overflow, and realistic data volume.

## Research basis

Retrieval practice, feedback, self-explanation, and spaced review inform Feynman Recall. Cognitive-load and usability principles inform the Time Blocking, Today, and layout work.

- [Practicing Retrieval Facilitates Learning](https://www.annualreviews.org/content/journals/10.1146/annurev-psych-010419-051019)
- [Retrieval Practice for Improved Learning](https://www.cmu.edu/teaching/resources/instructionalstrategies/activelearningstrategies/retrievalpractice/index.html)
- [Inducing Self-Explanation: a Meta-Analysis](https://link.springer.com/article/10.1007/s10648-018-9434-x)
- [A Meta-Analytic Review of the Benefit of Spacing out Retrieval Practice Episodes on Retention](https://link.springer.com/article/10.1007/s10648-020-09572-8)
- [Minimize Cognitive Load to Maximize Usability](https://www.nngroup.com/articles/minimize-cognitive-load/)
