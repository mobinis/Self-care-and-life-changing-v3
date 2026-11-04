# BloomQuest — AI Visual Reference & Project Continuity Instructions

## Files in this handoff

Keep these files together and give all of them to the coding agent with the repository:

1. `BloomQuest_Visual_Reference.png` — visual moodboard and art-direction reference.
2. `BloomQuest_Redesign_Prompt.md` — the copy-paste task prompt.
3. `BloomQuest_AI_Design_Instructions.md` — detailed rules for interpreting the reference, working safely, and continuing across sessions.

The repository is the implementation source of truth. These handoff files define the intended direction and workflow.

---

## 1. How to use the visual reference

The PNG is a **moodboard**, not a finished screen specification and not a pixel-perfect UI kit.

Use it to understand:

- Warm, sunlit, welcoming atmosphere.
- Cream, ivory, parchment, peach, muted orange/amber, and restrained botanical green.
- Natural depth and soft surfaces.
- Clear, editorial typography.
- Connected mobile screens with a shared visual language.
- A primary light experience with a coordinated dark alternative.
- A distinctive identity that feels like a personal-growth environment.

### Important interpretation rules

- The light theme is the primary design direction. The dark screen in the moodboard is only evidence that a dark alternative can exist; do not let it determine the app's overall atmosphere.
- The reference contains AI-generated text and small details that may be misspelled, inconsistent, or functionally inaccurate. Do not reproduce those errors.
- Do not assume every illustrated feature in the moodboard exists in the repository. Confirm actual product requirements and existing code first.
- Do not copy the exact layouts blindly. Use the image for art direction, then design layouts around real BloomQuest workflows and content.
- Do not use the logo, flower/leaf motif, scenery, or decorative graphics everywhere. The app should feel organic through its complete visual system, not repeated decoration.
- Avoid excessive glassmorphism, card grids, gradients, shadows, glowing effects, and ornamental elements.
- Do not invent new product features because they appear in the image.

## 2. Visual system requirements

Create a central, reusable design system rather than styling each screen independently.

Document:

- Semantic color tokens for light and dark themes.
- Background, surface, elevated surface, border, text, muted text, and status colors.
- Typography families, sizes, weights, line heights, and hierarchy.
- Spacing scale and layout grid.
- Corner radii and shape language.
- Elevation and shadow rules.
- Icon style and sizing.
- Button, input, navigation, list, progress, chart, dialog, sheet, and empty-state patterns.
- Interaction states: default, hover where applicable, pressed, focused, disabled, loading, success, and error.
- Accessibility contrast and minimum touch target rules.
- Responsive behavior and density rules.

Use semantic tokens so theme changes do not require rewriting individual screens. The dark theme must be designed intentionally and remain readable; do not simply invert the light theme.

## 3. Product and repository protection

Before implementation, inspect the actual repository. Identify the frontend, Android/native layer, routing, state management, data storage, persistence, AI integration, offline behavior, tests, and build process.

Preserve:

- All existing working features and user-created data.
- Existing data contracts and persistence unless a migration is necessary and documented.
- Navigation, deep links, Android back behavior, and native integrations.
- Offline-first behavior and local-first AI behavior.
- Optional online access only where needed, with a clear privacy indication when data is sent online.
- Existing feature requirements that are not visible from the home screen.

Do not replace functional screens with static mockups. Do not delete, rename, or migrate data structures without understanding their use and documenting the impact.

### Known product requirements to retain

- Future Learning / Learning Roadmap: learning goals, calendar date/time, prerequisites and nested subtopics, custom tags, and notes.
- Time Blocking: planned versus actual execution, outcome, actual duration, and notes. Verification example: `outcome=completed`, `actual minutes=45`, `notes=`.
- Existing Growth Lab / personal development capabilities and other approved features.
- Existing reminder, task, goal, learning, analytics, and AI behavior wherever present in the repository.

Verify these against the project documents and implementation. Do not claim a feature is preserved until its behavior has been checked.

## 4. Design exploration and approval gate

Before coding the redesign:

1. Complete repository discovery and screen inventory.
2. Present three substantially different visual concepts.
3. Each concept must show a home screen, navigation approach, and at least one complex feature screen.
4. Explain how the visual language and information architecture work as one ecosystem.
5. Wait for user feedback and explicit selection.

If the user rejects the options, do not recycle the same composition with a different accent color. Identify the feedback and explore a different design approach.

Do not begin broad implementation before approval. Small discovery documents and design explorations are allowed.

## 5. Chunked implementation

Work in **two or three small chunks maximum per delivery cycle**.

For each chunk:

1. State the scope and acceptance criteria.
2. Inspect the existing code and dependencies.
3. Implement the smallest coherent change.
4. Preserve existing behavior.
5. Run targeted tests, type checks, linting, or builds relevant to the change.
6. Inspect the actual rendered UI when possible.
7. Record exact files changed and test results.
8. Update the changelog and checkpoint.
9. Stop at the agreed boundary and report the result.

Do not bundle unrelated refactors. Do not mark work complete because code was generated. Do not hide failing checks.

### Resource-conscious verification

- Use targeted checks for small changes.
- Run broad regression suites at planned milestones or when explicitly requested.
- Avoid repeated full test suites after every minor styling edit.
- Do not automatically compile APKs, create release builds, or upload artifacts.
- APK compilation, packaging, and external uploads require explicit user authorization.
- Do not run expensive commands without explaining why they are necessary.

## 6. Multi-session / multi-account continuity

A new session or account may not have access to the previous conversation, temporary workspace, or attachments. Therefore, project continuity must live in the repository.

Maintain one canonical copy of each document. If the project already has equivalent files, update them rather than creating competing versions.

Recommended documents:

- `BLOOMQUEST_MASTER_PLAN.md`
- `BLOOMQUEST_CHECKPOINT.md`
- `BLOOMQUEST_DESIGN_SYSTEM.md`
- `BLOOMQUEST_SCREEN_INVENTORY.md`
- `BLOOMQUEST_CHANGELOG.md`

If a documentation folder already exists, use it and record exact paths in the checkpoint.

### Start-of-session protocol

At the beginning of every session:

1. Read this instruction file and the redesign prompt.
2. Open and inspect the visual reference image.
3. Read the latest checkpoint, master plan, design system, screen inventory, and changelog.
4. Inspect the repository, current branch, recent commits, and uncommitted changes.
5. Verify checkpoint claims against the actual code.
6. Identify the last completed chunk and the next approved task.
7. Summarize the verified state and next action.
8. Ask only for a decision that is genuinely missing or blocking.

Do not rely on chat memory. Do not ask the user to repeat decisions already recorded in the repository. Do not guess when a checkpoint is incomplete.

### End-of-session protocol

Before stopping, update the checkpoint with:

- Actual date and timezone.
- Current phase and branch.
- Latest relevant commit and working-tree state.
- Approved visual direction and rejected concepts.
- Completed tasks and exact file paths.
- Commands actually run and their real results.
- Build status and relevant environment details.
- Known bugs, failed attempts, and unresolved issues.
- Current chunk and remaining acceptance criteria.
- Exact next task.
- Any user approval still required.
- A copy-paste continuation prompt.

Never state that a test passed if it was not run. Never state that a file was committed or backed up unless verified.

### Required continuation prompt in the checkpoint

```text
Continue BloomQuest using the repository as the source of truth.

Read the current master plan, checkpoint, design system, screen inventory,
changelog, redesign prompt, and visual reference at their recorded paths.
Inspect the current branch, worktree, and latest commits. Verify the checkpoint
against the actual code before editing. Do not repeat completed work or invent
missing decisions. Preserve the approved warm, light, organic BloomQuest
direction, all existing functionality and user data, and offline/local-first
behavior. Work only on the next approved two or three small chunks. Run
appropriate targeted checks, inspect the rendered UI, document actual results,
and update the checkpoint and changelog before stopping. Do not compile or
upload an APK unless the user explicitly authorizes it. If repository state
conflicts with the checkpoint, explain the conflict before proceeding.
```

## 7. Required project reporting

### Before a work cycle

Report:

- What repository areas were inspected.
- What was discovered.
- The proposed two or three chunks.
- Any user approval needed.

### After a work cycle

Report:

- What actually changed.
- Exact changed files.
- Checks actually run and their results.
- What passed, failed, or remains unverified.
- Known issues.
- Checkpoint location.
- Exact next task.

Be concise and evidence-based. Never claim visual verification without inspecting the rendered screen.

---

## 8. Definition of done

The redesign is complete only when:

- All existing screens and important states are inventoried.
- The approved design system is consistently applied.
- The app feels like one coherent, warm, organic ecosystem.
- The light theme is the primary visual experience and the dark theme is a complete alternative.
- Navigation and interactions work.
- Existing functionality, user data, offline behavior, and integrations are preserved.
- Time Blocking and Future Learning requirements remain intact.
- Responsive behavior and accessibility have been checked.
- Relevant tests and builds have been run, with failures disclosed.
- Actual rendered screens have been visually reviewed.
- Documentation and checkpoint are current.
- Another account or coding agent can continue using the repository without the previous chat.

**Final quality test:** BloomQuest must not look like a generic productivity app with a nature-inspired palette. It must feel like a distinctive, warm, connected environment in which every screen and interaction naturally belongs.
