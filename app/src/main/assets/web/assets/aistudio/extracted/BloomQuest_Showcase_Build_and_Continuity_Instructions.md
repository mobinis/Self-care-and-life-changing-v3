# BLOOMQUEST — SHOWCASE BUILD, VISUAL REVIEW & MULTI-SESSION INSTRUCTIONS

## Purpose and files

Use this document together with:
1. `BloomQuest_Visual_Reference.png`
2. `BloomQuest_Visual_Exploration_Master_Prompt.md`
3. The actual BloomQuest repository

The image is art direction, the master prompt defines the task, and this document defines the detailed rules for safe execution and continuity.

---

# 1. Scope boundary

### Authorized now
Build an isolated, temporary, interactive showcase containing three design directions and four screens per direction: Home, Time Blocking, Learning Roadmap and Growth Lab. Include working direction switching, screen switching, a comparison overview and a feedback area.

### Not authorized now
- Full production redesign.
- Replacing production screens.
- Permanent navigation or theme changes.
- Production data-model changes or migrations.
- Deleting or changing existing functionality.
- Changing real user settings or user data.
- APK compilation, release packaging, upload, publishing or deployment.
- Treating a preview concept as approved production UI.

Do not exceed the immediate scope without explicit approval.

# 2. How to interpret the visual reference

The reference establishes a warm, light, premium, organic mood. It may contain generated words, misspellings, inaccurate sample details or decorative elements. Follow its design principles, not every literal detail.

Required:
- Warm daylight atmosphere.
- Cream, ivory, parchment, oat, sand, peach, clay and controlled amber.
- Muted sage, olive and botanical green as supporting colors.
- Calm, readable typography.
- Purposeful spacing and subtle surface depth.
- Distinctive compositions.
- Connected information architecture.
- Mobile-first ergonomics.
- Light theme as the primary visual expression.
- A coordinated dark alternative only where appropriate; do not make the app dark-first.

Do not reproduce inaccurate generated text, fake features, repeated botanical decoration, or exact layouts that conflict with real workflows. Do not assume that every element pictured exists in the repository.

Organic design means coherence, natural hierarchy, relationships, rhythm, materials and interaction—not leaves on every screen.

# 3. Make the directions genuinely different

| Dimension | Botanical Editorial | Terracotta Studio | Mindful Zen |
|---|---|---|---|
| Personality | Cultivated, thoughtful, editorial | Tactile, expressive, creative | Spacious, grounded, peaceful |
| Rhythm | Editorial hierarchy and composed sections | Stronger grouping and expressive rhythm | Quiet, balanced, reduced noise |
| Palette | Ivory, sage, olive, forest accents | Cream, peach, clay, terracotta, amber | Warm white, sand, stone, muted sage |
| Surfaces | Paper/editorial, subtle layers | Earthy, tactile, material-inspired | Soft, restrained, low-noise |
| Composition | Refined, magazine-like | More expressive and asymmetric | Spacious and intentional |
| Risk to avoid | Too formal or text-heavy | Too orange or decorative | Empty or generic |

Changing only the accent color is not a new direction. The composition, hierarchy, layout rhythm, surfaces and navigation expression must differ.

# 4. Keep content consistent across directions

All directions must show the same sample scenarios so the user compares design, not different feature content.

### Home
Contextual greeting, daily intention, primary focus, a few priorities, next action, schedule preview, useful progress and contextual feature access. Avoid a wall of statistics.

### Time Blocking
A readable timeline, time labels, several sample blocks, statuses, planned duration and actual execution. Include this exact example as a completed record:

- `outcome=completed`
- `actual minutes=45`
- `notes=` (empty notes are valid)

Make planned and actual duration distinguishable.

### Learning Roadmap
A parent learning goal, prerequisites, nested subtopics, tags, notes, target timing, progress and next action. Show the parent-child relationships clearly.

### Growth Lab
Several development areas, balanced progress indicators, a way to inspect an area and a useful next action. Use encouraging, non-judgemental language. Do not imply preview values are real measurements.

# 5. Showcase interaction requirements

The showcase is not merely a screenshot gallery. It must support:
- Direction switching.
- Screen switching.
- Clear selected states.
- Return to comparison overview.
- Touch-friendly navigation.
- Vertical scrolling.
- Feedback entry.
- Copyable feedback if persistence is unavailable.

Do not create controls that look interactive but do nothing. Do not rely on hover. Do not force side-by-side phone mockups onto narrow screens.

# 6. Technical isolation and safety

Inspect the actual architecture before choosing how to expose the showcase. Prefer the smallest reversible approach:
1. Development-only route, if safe.
2. Separate temporary entry point, if safer.
3. Isolated showcase component opened without changing production navigation.

Explain the selected approach. Scope styles under a unique showcase root. Keep sample data and state local. Do not call online AI services for sample data or write it to user storage. Do not alter native Android configuration unless essential. Ensure the showcase can be removed cleanly after review.

If the route could become accessible to production users, explain the risk and choose a safer option.

# 7. Visual verification checklist

Do not tell the user the preview is ready until you have actually checked:

- [ ] Showcase renders in Preview.
- [ ] All three directions can be selected.
- [ ] Each direction has all four screens.
- [ ] Screen switching works.
- [ ] Selected states are clear.
- [ ] Feedback works or its limitation is disclosed.
- [ ] Phone width has no horizontal overflow.
- [ ] Text is readable and not clipped.
- [ ] Touch targets are usable.
- [ ] Navigation is visible and understandable.
- [ ] No fake interactive controls.
- [ ] Sample data is isolated from real user data.
- [ ] Normal production entry points still work.
- [ ] The three directions are genuinely different.
- [ ] The same sample scenarios appear in each direction.

Do not mark an item verified unless it was actually inspected or tested.

# 8. Give precise Preview instructions

The handoff must tell the user:
- Which Google AI Studio tab to open.
- Whether a special route is needed.
- The exact route/path, if applicable.
- How to switch directions.
- How to switch screens.
- How to return to the overview.
- How to enter and copy feedback.

If the environment cannot expose the showcase in Preview, state the exact limitation and offer a safe alternative. Never pretend it is available.

# 9. Approval gates

The user must explicitly approve a direction before production redesign. Silence is not approval. A request for more previews is not approval. A positive reaction to one screen is not necessarily approval.

If the user rejects all concepts, use their feedback to create a genuinely different round rather than recoloring or recycling the same composition.

After selection:
1. Record the choice and feedback.
2. Summarize approved visual principles.
3. Record rejected patterns.
4. Refine the design system.
5. Show refined Home, Time Blocking, Learning Roadmap and Growth Lab.
6. Obtain approval before broad production implementation.

# 10. Preserve BloomQuest functionality

After approval, preserve all existing working functionality, user data, data contracts, integrations, offline behavior, local-first AI behavior and native integrations.

Retain approved requirements including Future Learning / Learning Roadmap with dates, prerequisites, nested subtopics, tags and notes; Time Blocking with planned-versus-actual execution, outcome, actual duration and notes; existing Growth Lab; and all other discovered features.

Never replace functional screens with static mockups.

# 11. Chunked and resource-conscious work

Work in no more than two or three small chunks per delivery cycle. Each chunk must have scope, acceptance criteria, targeted checks, visual inspection, documentation and a clear stopping point.

- Use targeted checks for small changes.
- Run broad regression suites at planned milestones or when requested.
- Avoid repeated expensive test runs after tiny visual edits.
- Do not automatically compile APKs.
- Do not create release builds or upload artifacts unless explicitly asked.
- Explain expensive operations before running them.
- Avoid unnecessary dependencies and broad refactors.
- Never claim a test/build passed unless it actually ran.

# 12. Multi-session and cross-account continuity

The repository must carry the project context. Do not rely on the previous chat transcript, another account's attachments or a temporary workspace.

Maintain one canonical set of documents:
- `BLOOMQUEST_MASTER_PLAN.md`
- `BLOOMQUEST_CHECKPOINT.md`
- `BLOOMQUEST_DESIGN_SYSTEM.md`
- `BLOOMQUEST_SCREEN_INVENTORY.md`
- `BLOOMQUEST_CHANGELOG.md`

If equivalent files exist, update them instead of creating competing copies. Record exact paths.

### Start every session
1. Read the master prompt and these instructions.
2. Open the visual reference.
3. Read checkpoint, master plan, design system, screen inventory and changelog.
4. Inspect branch, worktree and recent commits.
5. Verify checkpoint claims against actual code.
6. Identify last completed chunk and next approved task.
7. Ask only for a genuinely blocking decision.

### End every session
Record real date/time and timezone, phase, branch/worktree, approved and rejected decisions, completed work and exact paths, tests actually run, build status, known issues, uncommitted changes, next exact task, required user approvals, and a continuation prompt.

### Copy-paste continuation prompt

```text
Continue BloomQuest using the repository as the source of truth.

Read the latest checkpoint, master plan, design system, screen inventory,
changelog, visual exploration prompt, AI instructions and visual reference
at their recorded paths. Inspect the current branch, worktree and latest
commits. Verify the checkpoint against actual code. Do not repeat completed
work or invent missing decisions. Preserve approved visual decisions,
existing functionality and user data, offline/local-first behavior and native
integrations. Work only on the next approved two or three small chunks.
Run appropriate targeted checks, inspect the actual rendered UI, record real
results, and update the checkpoint and changelog before stopping. Do not
compile or upload APKs unless explicitly authorized. If repository state
conflicts with the checkpoint, explain the conflict before proceeding.
```

# 13. Reporting requirements

### Before editing
Report verified architecture, relevant source paths, showcase isolation strategy, production risks, expected files changed and checks planned.

### After implementation
Report exact Preview entry point, phone opening steps, available screens, interactions tested, visual/responsive results, limitations, changed files, commands and actual results, production impact, checkpoint paths and the next user decision.

Be concise and evidence-based. Never claim visual verification without inspecting the rendered result.
