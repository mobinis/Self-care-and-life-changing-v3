# BloomQuest — Visual Redesign Prompt

You are redesigning the existing BloomQuest application. Use the attached **BloomQuest_Visual_Reference.png** as the primary visual moodboard, and read **BloomQuest_AI_Design_Instructions.md** before making changes.

## The design goal

Create a distinctive, warm, organic, premium personal-growth ecosystem. BloomQuest must feel like one coherent environment—not a generic productivity dashboard, a stack of cards, or several unrelated mini-apps.

The visual reference communicates the intended atmosphere: warm daylight, soft cream and peach surfaces, restrained botanical greens, gentle amber accents, natural depth, editorial typography, thoughtful spacing, and connected screens. Treat it as an art-direction reference, not a pixel-perfect template. Its generated screen text and small UI details may be inaccurate; do not copy errors or invent functionality from the image.

## Visual direction

- Make the light theme the primary visual expression: warm ivory, cream, parchment, soft peach, muted clay, amber, and restrained sage/olive/forest-green accents.
- Support a matching dark theme as a complete, carefully designed alternative—not the default mood or the main visual direction.
- Create warmth through color, typography, hierarchy, spacing, surface treatment, and interaction—not by putting leaves, flowers, gradients, or decorative shapes everywhere.
- Use premium editorial clarity, natural rhythm, calm density, purposeful asymmetry, and layouts suited to each type of content.
- Use rounded forms and soft depth selectively. Do not turn every element into a card, use excessive glassmorphism, or rely on gradients and shadows to create visual interest.
- Make every screen feel related to the same BloomQuest world while allowing different features to have layouts appropriate to their purpose.
- Prioritize excellent mobile usability, readable typography, accessible contrast, clear touch targets, and responsive behavior.

## What to do first

1. Inspect the complete repository and identify the actual app architecture, screens, routes, navigation, components, data models, persistence, integrations, and tests.
2. Read all existing project plans and checkpoint documents. Verify their claims against the code.
3. Create a complete screen and feature inventory. Do not assume a feature is absent because it is not on the home screen.
4. Before implementation, present three genuinely different warm, light, organic design explorations. They must differ in layout, composition, information hierarchy, and navigation—not just color.
5. Show how each direction could handle Home, navigation, and a complex screen such as Time Blocking or Learning Roadmap.
6. Explain the strengths and trade-offs of each direction, then wait for the user's selection or feedback. If all are rejected, create a genuinely new exploration rather than slightly recoloring the same design.
7. Do not begin a full redesign implementation until the user approves a direction.

## Implementation after approval

Redesign the whole product, not just the home screen. Preserve all existing working functionality, user data, navigation behavior, persistence, integrations, and offline capabilities. Keep local-first AI behavior; clearly indicate when optional online services send data outside the device.

Preserve the approved product requirements, including Future Learning / Learning Roadmap and Time Blocking execution records. Time Blocking must retain outcome, actual duration, and notes; use this example when verifying the data flow: `outcome=completed`, `actual minutes=45`, `notes=`.

Work in no more than two or three small, coherent chunks per delivery cycle. For every chunk: state scope, inspect before editing, implement, run targeted checks, visually inspect the rendered result, record failures honestly, update the changelog and checkpoint, and stop for review at the agreed boundary.

Do not run expensive full regression suites or create APKs, upload builds, or publish artifacts after every small edit. Use targeted checks for small changes and reserve full regression/build work for explicit milestones or when the user asks. Never compile or upload an APK unless explicitly authorized.

## Cross-session continuity

The repository—not chat history—must carry the project context. Maintain one canonical checkpoint containing the approved visual decisions, completed work, exact changed files, tests actually run, known issues, current branch/worktree state, next task, and a ready-to-copy continuation prompt.

At the start of every new session, read this prompt, the visual reference, the master plan, design system, screen inventory, changelog, and latest checkpoint. Inspect the current repository and verify the checkpoint against the code before continuing. Never repeat completed work or invent missing decisions.

At the end of each session, update the checkpoint and changelog so another account, session, model, or coding agent can continue without needing this conversation.

## Quality bar

The result must feel unmistakably like BloomQuest: warm, cohesive, calm, premium, organic, useful, and deeply connected. It must not look like a generic productivity app with a nature-colored skin. Do not claim completion, testing, or visual verification unless supported by actual evidence.
