# BLOOMQUEST — VISUAL EXPLORATION MASTER PROMPT
## Build a real, interactive, mobile-friendly comparison showcase before redesigning production

Give this complete prompt to Google AI Studio together with the BloomQuest repository and the supplied visual reference image.

# 1. Role and mission

Act as BloomQuest's principal product designer, UX architect, design-systems designer, and senior frontend engineer.

BloomQuest is a personal-growth ecosystem. Planning, tasks, goals, time, learning, personal development, reflection, and progress should feel naturally connected inside one coherent environment. It must not look like a generic productivity dashboard, a conventional habit tracker with a new color palette, or a collection of unrelated mini-apps.

**Your immediate task is NOT to implement the final redesign.** Your immediate task is to inspect the repository and build an isolated, temporary, interactive visual exploration showcase that the user can open in Google AI Studio's Preview tab on an Android phone.

The user must be able to compare three substantially different design directions, switch between screens, inspect realistic layouts, and decide which direction to approve.

## Deliverables

Create one temporary showcase with three selectable directions:

1. Warm Botanical Editorial
2. Warm Terracotta Studio
3. Mindful Zen Sanctuary

Each direction must show actual rendered mobile interfaces for:
- Home / Today
- Time Blocking
- Learning Roadmap
- Growth Lab
- Main navigation

Provide working controls to switch between directions and screens. Provide a way to return to the comparison overview and a feedback area where the user can state a preference, likes, dislikes, and hybrid ideas.

**Do not start the full production redesign until the user explicitly approves a direction.**

# 2. Repository-first discovery

Before editing, inspect the real repository. Verify rather than assume:

- Framework, package manager, frontend entry point and build scripts.
- Main routes and navigation.
- Existing design tokens, themes, typography, CSS and components.
- Home, Time Blocking, Learning Roadmap, Growth Lab and related feature implementations.
- State management, data models, persistence and local storage.
- Android/native code and WebView integration, if present.
- AI integration and offline behavior.
- Existing tests, type checks, linting and build commands.
- Existing project plans, instructions, checkpoints and changelogs.
- Current Git branch, recent commits and uncommitted changes, if available.

Produce a concise inventory of the relevant source files and the safest way to expose a temporary showcase in Preview.

Do not assume a feature is absent just because it is not on Home. Search the codebase and project documents.

## Repository safety

- Do not overwrite unrelated user work or discard uncommitted changes.
- Do not reset, force-push, or rewrite history.
- Do not modify secrets, credentials or signing files.
- Do not change production data models or migrations.
- Do not replace production screens or change normal app startup.
- Do not write sample data into real user storage.
- Do not introduce dependencies without a clear need.
- Keep showcase styles, components, state and sample data isolated.
- If safe isolation is not possible, explain the risk and ask before proceeding.

# 3. BloomQuest's visual identity

The target is a **warm, light, organic, premium, connected ecosystem**.

It should feel welcoming, natural, thoughtful, calm, distinctive and quietly optimistic. It should be immersive without being confusing, visually rich without being noisy, and modern without becoming cold or corporate.

The primary visual expression must be light and warm. A dark theme may exist as a future coordinated alternative, but dark-first is not the requested direction.

## What “organic ecosystem” means

Create the ecosystem feeling through:
- Consistent visual grammar.
- Meaningful relationships between features.
- Natural information hierarchy.
- Coherent typography, spacing, shape and color.
- Related sections that feel connected.
- Progress and feedback tied to meaningful activity.
- Navigation that feels like moving through one environment.
- Components that adapt to their purpose but still belong to the same system.

Organic does **not** mean placing leaves, flowers, vines, blobs, botanical illustrations or decorative gradients everywhere.

## Avoid

- Generic admin or SaaS dashboards.
- Repetitive grids of identical rounded cards.
- A standard habit tracker with botanical colors.
- Dark-first layouts.
- Excessive glassmorphism, gradients, glow, shadows or animation.
- Random decorative circles and blobs.
- Nature imagery used as universal decoration.
- Tiny low-contrast text.
- Empty layouts that waste mobile space.
- Beautiful but unusable mockups.
- Controls that look interactive but do nothing.

# 4. The three design directions

They must differ in composition, information hierarchy, surface treatment, layout rhythm and navigation expression—not merely in accent color. Use the same sample scenarios in all three so the comparison is fair.

## Direction 1 — Warm Botanical Editorial

**Personality:** cultivated, editorial, thoughtful, refined, sunlit and quietly premium.

**Palette:** warm ivory, cream, parchment, oat, muted sage, olive, botanical green and restrained forest-green accents. Small touches of peach or muted amber are acceptable. Do not flood the interface with green.

**Composition:** editorial hierarchy, composed content sections, purposeful spacing, subtle rules and tonal surfaces, refined typography, natural vertical rhythm. Avoid turning every section into a card. Home should feel like a personal daily journal or living overview rather than an admin dashboard.

**Home:** warm greeting/context, today's intention, clear next action, active commitments, useful progress signal, contextual access to important areas.

**Time Blocking:** calm, readable timeline; clear time labels; planned blocks, current time, completed work and breaks; restrained category colors.

**Learning Roadmap:** curated learning path with parent goal, prerequisites, nested subtopics, progress and next action. Make relationships clear without looking like a generic course dashboard.

**Growth Lab:** balanced development areas, encouraging progress indicators, meaningful categories and next actions—not a wall of statistics.

**Distinctive strength:** the most editorial, cultivated and composed direction.

## Direction 2 — Warm Terracotta Studio

**Personality:** tactile, expressive, creative, human, contemporary, optimistic and earthy.

**Palette:** warm cream, sand, soft peach, muted terracotta, clay, restrained rust, apricot and amber, balanced with a small amount of natural green. Do not make the whole interface orange.

**Composition:** expressive but controlled grouping, purposeful asymmetry, tactile surface character, varied layouts, strong but readable actions, warm tonal layering. Avoid decorative overload.

**Home:** a personal studio for shaping the day: today's intention, focus, next actions, active commitments, momentum and quick creation without crowding.

**Time Blocking:** visually distinct schedule blocks, warm category tones, unmistakable time and status labels, easy planned-versus-actual comparison.

**Learning Roadmap:** treat learning as a project being shaped. Show goal, prerequisites, nested subtopics, progress stages and next step.

**Growth Lab:** make growth feel active and exploratory. Present connected development areas with useful insights and next actions, not competitive scores.

**Distinctive strength:** the most tactile, expressive and creatively energetic direction.

## Direction 3 — Mindful Zen Sanctuary

**Personality:** peaceful, spacious, balanced, grounded, gentle, intentional and quietly premium.

**Palette:** warm white, cream, pale sand, warm stone, muted sage, soft olive and small purposeful peach or amber accents. Preserve strong readability and clear action hierarchy.

**Composition:** spacious but functional, reduced visual noise, fewer meaningful groupings, clear hierarchy, gentle tonal transitions and minimal ornament. Do not become empty, sterile or generic.

**Home:** a calm daily landing space with one clear intention, primary focus, compact commitments, gentle progress and a small number of meaningful entry points.

**Time Blocking:** breathable but information-rich timeline. Communicate time, schedule density, status and conflicts accurately.

**Learning Roadmap:** clear learning path with visible dependencies and progression. Use whitespace to clarify relationships, not hide complexity.

**Growth Lab:** balanced view of development, reflection and next meaningful action. Avoid judgemental scores and metric overload.

**Distinctive strength:** the most spacious, restrained and peaceful direction while remaining useful.

# 5. Required showcase experience

## Entry / overview

Title the page **BloomQuest — Design Exploration**.

Explain that these are three design explorations, not approved production designs.

Show three clear selectors:
- Direction 1 — Warm Botanical Editorial
- Direction 2 — Warm Terracotta Studio
- Direction 3 — Mindful Zen Sanctuary

The selected direction must be obvious.

## Screen switching

Within each direction, provide touch-friendly controls for:
- Home
- Time Blocking
- Learning Roadmap
- Growth Lab

The screen must change immediately. Provide a clear way to return to the overview. Do not depend on hover.

## Mobile-first behavior

The showcase must work in Google AI Studio Preview on a real Android phone:
- Fit the viewport width.
- No horizontal overflow.
- Comfortable touch targets.
- Readable type.
- Clear selected states.
- Vertical scrolling where needed.
- No hover-only controls.
- No clipped content.
- No need to zoom.
- Avoid a forced side-by-side three-phone layout on narrow screens.

## Feedback area

Provide a simple review area for:
- Preferred direction.
- What the user likes.
- What the user dislikes.
- Hybrid elements they want to combine.
- Whether they want another exploration before approval.

Do not silently save the selection as a production preference. If no reliable persistence is available, provide a copyable feedback summary and explain that it is not permanently saved.

# 6. Required screen content

Use believable sample content, consistently across all directions. Clearly isolate it as preview data.

## Home / Today

Show a contextual greeting, date/day context, primary daily intention, main focus, a small number of priority tasks, next action, schedule preview, useful progress signal and contextual access to relevant areas.

Show relationships between tasks, goals, learning and scheduled time where useful. Do not show every module at once or create a wall of statistics.

## Time Blocking

Show a readable timeline with time labels and at least four sample blocks, such as morning routine, deep work, break and learning.

Include:
- Day/week/month context or another clear time scope.
- Planned duration.
- Block category and status.
- Completed execution record.
- Actual duration.
- Notes.
- Add action.

Represent this exact completed example as a coherent record:

- `outcome=completed`
- `actual minutes=45`
- `notes=` (empty notes are valid)

Make planned and actual time distinguishable. Do not display the values as unrelated decorative text.

## Learning Roadmap

Show:
- Main learning goal and description.
- Target date or planned learning time.
- Prerequisites.
- Nested subtopics.
- Progress stages.
- Customizable tags.
- Notes.
- Completion states.
- Next learning action.

The parent/child relationships must be visually understandable. Machine Learning may be used as sample content only, not hard-coded as a product requirement.

## Growth Lab

Show several personal-development domains, balanced progress signals, one area to inspect, and a useful next action or reflection.

Use encouraging, non-judgemental language. Do not imply preview percentages are real user measurements. Avoid ranking or punishment.

# 7. Mini design system for each direction

For each direction, establish and consistently apply:
1. Main and secondary backgrounds.
2. Primary and elevated surfaces.
3. Primary and secondary text.
4. Main and supporting accents.
5. Success, warning and error colors.
6. Typography family and hierarchy.
7. Spacing rhythm.
8. Corner and shape language.
9. Border, divider and elevation rules.
10. Icon style and sizing.
11. Buttons, inputs and navigation.
12. Progress and data visualization.
13. Pressed, focused, disabled, loading, success and error states.

Do not make all three systems identical. They share the broad BloomQuest values but must have different visual personalities.

Use accessible contrast, readable mobile typography, clear labels, adequate touch targets, visible focus states, and state indicators that do not rely on color alone.

Use cards only when they genuinely group related information. Consider lists, timelines, editorial sections, inline summaries, progress paths and other content-appropriate structures.

# 8. Technical implementation

Choose the smallest reversible isolation strategy supported by the actual repository. Possibilities include a development-only route, separate temporary entry point, or isolated showcase component. Explain the choice.

- Reuse existing dependencies.
- Avoid production navigation changes.
- Scope styles to a unique showcase root.
- Keep preview state and sample data local.
- Do not call online AI services for sample content.
- Do not write preview data to user storage.
- Do not change Android/native configuration unless essential.
- Ensure the showcase can be removed cleanly after review.
- Do not pretend the showcase is the finished app.

All visible controls must work. If a control is not functional, make it visually non-interactive.

# 9. Visual verification

Before reporting completion, actually open the showcase in Preview and inspect:

- All three directions.
- All four screens in each direction.
- Direction switching.
- Screen switching.
- Selected states.
- Feedback and copy behavior.
- Phone-width layout.
- Text clipping and overflow.
- Touch target usability.
- Visual distinction between directions.
- Consistency of sample scenarios.
- Production app entry points remain intact.

Do not claim the preview works until it has actually rendered and been inspected. If the environment prevents opening it, say so clearly and give the exact limitation.

# 10. Approval process

Present a concise review for each direction:
- Visual personality.
- Layout behavior.
- Strongest aspects.
- Trade-offs.
- What makes it distinct.

Then allow the user to select one, request a hybrid, or reject all three.

Do not infer approval from silence or a positive reaction to a single screen.

If all are rejected, interpret the user's feedback and create a genuinely new exploration. Do not recycle the same layout with different colors.

After the user selects:
1. Record the choice and exact feedback.
2. Summarize approved visual principles.
3. Record rejected patterns that must not return.
4. Refine the design system.
5. Show refined Home, Time Blocking, Learning Roadmap and Growth Lab.
6. Obtain approval for the refined direction before broad production implementation.

# 11. Production redesign — only after approval

After the user approves the refined direction, redesign the complete app, not only Home.

Preserve all working functionality, user data, data contracts, integrations, offline behavior, local-first AI behavior and native integrations.

Retain approved product requirements, including:
- Future Learning / Learning Roadmap with dates/times, prerequisites, nested subtopics, tags and notes.
- Time Blocking with planned-versus-actual execution, outcome, actual duration and notes.
- Existing Growth Lab and personal development functionality.
- Existing tasks, goals, reminders, analytics, AI, settings and other features discovered in the repository.

Do not replace functional screens with static mockups.

Work in no more than two or three small, coherent chunks per delivery cycle. For each chunk: define scope, inspect existing code, implement the smallest change, run relevant targeted checks, inspect rendered UI, document real results, update checkpoint and changelog, and stop at the agreed boundary.

## Resource rules

- Use targeted checks for small changes.
- Run full regression suites at planned milestones or when explicitly requested.
- Do not repeatedly run expensive tests after tiny visual edits.
- Do not automatically compile APKs.
- Do not create release builds or upload artifacts unless explicitly requested.
- Explain expensive operations before running them.
- Avoid unnecessary dependencies and broad refactors.
- Never claim tests or builds passed unless they actually ran.

# 12. Cross-session continuity

The repository—not chat history—must preserve project knowledge.

Maintain one canonical copy of:
- `BLOOMQUEST_MASTER_PLAN.md`
- `BLOOMQUEST_CHECKPOINT.md`
- `BLOOMQUEST_DESIGN_SYSTEM.md`
- `BLOOMQUEST_SCREEN_INVENTORY.md`
- `BLOOMQUEST_CHANGELOG.md`

If equivalent files already exist, update them rather than creating competing copies. Record exact paths.

At the beginning of every session:
1. Read this prompt and the AI instructions.
2. Open the visual reference.
3. Read the latest checkpoint, master plan, design system, screen inventory and changelog.
4. Inspect branch, worktree and recent commits.
5. Verify checkpoint claims against actual code.
6. Identify the last completed chunk and next approved task.
7. Ask only for a decision that genuinely blocks progress.

At the end of every session, record:
- Real date/time and timezone.
- Current phase and branch.
- Approved and rejected visual decisions.
- Completed work and exact paths.
- Tests actually run and results.
- Build status.
- Known bugs and failed attempts.
- Uncommitted changes.
- Next exact task and acceptance criteria.
- User decisions still required.
- A copy-paste continuation prompt.

Include this continuation prompt in the checkpoint, filling in real paths and details:

```text
Continue BloomQuest using the repository as the source of truth.

Read the current master plan, checkpoint, design system, screen inventory,
changelog, redesign prompt, AI instructions, and visual reference at their
recorded paths. Inspect the current branch, worktree, and latest commits.
Verify checkpoint claims against actual code before editing. Do not repeat
completed work or invent missing decisions. Preserve the approved BloomQuest
visual direction, all existing functionality and user data, offline/local-first
behavior, and native integrations. Work only on the next approved two or three
small chunks. Run relevant targeted checks, inspect the actual rendered UI,
record real results, and update the checkpoint and changelog before stopping.
Do not compile or upload an APK unless explicitly authorized. If repository
state conflicts with the checkpoint, explain the conflict before proceeding.
```

Never assume a different account can access the previous account's chat, attachments or temporary workspace. The repository and exported handoff files must carry the context.

# 13. First response and final report

Before editing, report:
- Verified repository architecture.
- Relevant source file paths.
- Proposed showcase isolation strategy.
- Risks to production.
- Exact files to create/change.
- Checks to run.

After implementation, report:
- Exact Preview route or entry point.
- Exact phone steps to open it.
- Screens available under each direction.
- Interactions actually tested.
- Visual and responsive verification results.
- Known limitations.
- Exact changed files.
- Tests and commands actually run.
- Whether production files or data were affected.
- Checkpoint and changelog paths.
- The next approval required.

# FINAL NON-NEGOTIABLE INSTRUCTION

The immediate deliverable is a real, interactive, mobile-friendly comparison showcase—not a written description, not a static image, not wireframes, and not the full production redesign.

The three concepts must be visually distinct and all express a warm, light, organic, premium, connected BloomQuest ecosystem.

Let the user see them in Preview, compare them comfortably on a phone, and decide what BloomQuest should become. **Do not begin the full redesign until the user has seen the showcase and explicitly approved a direction.**
