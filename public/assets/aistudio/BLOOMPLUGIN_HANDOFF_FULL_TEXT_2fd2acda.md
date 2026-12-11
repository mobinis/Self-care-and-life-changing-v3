# BloomPlugin Studio handoff — full text and lightweight visuals

This is the full text-first companion to the image-heavy handoff. It retains the original contents of all included Markdown, Mermaid, JSON, HTML, SVG, and plain-text source files below. Source contents are fenced without rewriting. The older `BLOOMPLUGIN_PHASE4_CONTINUATION_PROMPT.md` is included for completeness but is superseded; follow `BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md`.

Raster screenshots are not embedded in this file. Their structural information is transcribed into compact wireframes below. Workflow diagram PNGs are represented by the original Mermaid source later in this file. The two source SVGs are included verbatim. Original files remain unchanged. This makes a lighter upload while preserving the full editable source text.

## Visual references translated into compact wireframes

These are semantic layout transcriptions, not pixel-accurate drawings or proof of implementation. Keep the phone-first structure, readable labels, monochrome/Ink & Ember direction, and accessible interactions. The original PNGs can be supplied separately if visual fidelity is needed.

### Latest four-screen builder concept

```text
1 · START / TEMPLATE              2 · VISUAL EDITOR
┌────────────────────────┐        ┌────────────────────────┐
│ What are you making?   │        │ Daily Check-in  Saved  │
│ [Short description___] │        │ [Simple] [Advanced]    │
│ [Journal            >] │        │ ┌── Phone preview ───┐ │
│ [Daily check-in     >] │        │ │ How are you feeling?│ │
│ [Learning hub       >] │        │ │ [Energy slider    ] │ │
│ [Start building       ]│        │ │ [Add a note       ] │ │
└────────────────────────┘        │ └─────────────────────┘ │
                                  │ [+ Add block] [Outline] │
                                  │ Build   Preview   Test  │
                                  └────────────────────────┘

3 · ADVANCED, SAME PROJECT         4 · TEST / REVIEW
┌────────────────────────┐        ┌────────────────────────┐
│ [Simple] [Advanced]    │        │ Test & review          │
│ Search settings        │        │ ✓ Schema valid         │
│ Screens & routes       │        │ ✓ Capabilities reviewed│
│ Data & collections     │        │ ○ Scenarios passed     │
│ Logic & rules          │        │ [Review changes]       │
│ Variables              │        │ [Install plugin]       │
│ Capabilities           │        │ Nothing installs until │
│ Accessibility          │        │ you approve            │
│ Tests / Import / Export│        └────────────────────────┘
└────────────────────────┘
```

Advanced controls are available from the start and edit the same project; they are not locked or a separate tier.

### Guided start and live preview concept

```text
PURPOSE                STARTING POINT              FIRST SCREEN
┌──────────────────┐   ┌──────────────────────┐   ┌──────────────────┐
│ Create a plugin  │   │ Journal              │   │ Welcome back     │
│ [Journal hub]    │   │ Daily check-in       │   │ Check in with    │
│ [Daily check-in] │   │ Knowledge hub        │   │ yourself         │
│ [Learning lib.]  │   │                      │   │ [Mood selector]  │
│ [Start building] │   │ Pick a template      │   │ [Save entry]     │
└──────────────────┘   └──────────────────────┘   │ Live preview     │
                                                   └──────────────────┘
```

### Visual editor and matching Outline mode

```text
VISUAL CANVAS                         OUTLINE / STRUCTURE
┌──────────────────────────┐          ┌──────────────────────────┐
│ Journal hub   [Saved]    │          │ Journal hub   [Saved]    │
│ [Design] [Outline view]  │          │ [Structure] [Preview]    │
│ ┌─ Welcome to Journal ─┐ │          │ [Add child][↑][↓][Indent]│
│ │ New entry form       │ │          │ [Outdent]                │
│ │  What's on your mind │ │          │ ▣ Home screen            │
│ │  Mood choice         │ │          │   ▾ Welcome              │
│ └─ Drop INSIDE target ─┘ │          │     ▾ New entry form     │
│ Recent entries           │          │       ▣ Mood choice      │
│                          │          │   ▾ Recent entries       │
│ Selected block sheet:    │          │   ▾ Review screen        │
│ Label / Visibility /     │          │   ▾ Search               │
│ Action                   │          │ Same underlying tree     │
└──────────────────────────┘          └──────────────────────────┘
```

Every drag action needs a non-drag equivalent: Add Child, Move up/down, Indent, Outdent. Preview and outline must reflect one shared document.

### Context-assisted edit concept — not an implementation claim

```text
┌────────────────────────┐
│ AI design assistant    │
│ Plugin context loaded  │
│ Requested edit:        │
│ “Move Mood above       │
│ Recent entries”        │
│ Place in: Home screen  │
│ [Preview draft]        │
│ Review before applying│
└────────────────────────┘
```

A proposed edit should be reviewable, diffable, rejectable, and undoable. Cloud AI is optional and future unless verified in source and tests; disclose/redact context before sending it.

### Test, capability review, and install

```text
TEST YOUR PLUGIN          REVIEW ACCESS            INSTALLED
┌──────────────────┐      ┌───────────────────┐    ┌──────────────────┐
│ Sample records   │      │ Private storage   │    │ Journal hub      │
│ Scenario tests   │      │ Host data: none   │    │ Recent records   │
│ ✓ All checks pass│      │ [Approve & install]│    │ [Open plugin]    │
│                  │      │ Back to editor    │    │ Export plugin data│
└──────────────────┘      └───────────────────┘    │ Disable plugin   │
                                                    └──────────────────┘
```

Do not report checks as passed unless tests really ran. User data remains local and isolated as defined by the app's verified storage behavior.

### AI workflow interview board

```text
A · DRAFT WHOLE PLUGIN     B · ONE REVIEWABLE EDIT    C · BUILD MANUALLY
Describe goal              Ask for a focused change  Choose template/screen
       ↓                            ↓                          ↓
AI proposes full draft     Preview proposed change  Visual / Outline controls
       ↓                            ↓                          ↓
Inspect and edit           Accept / reject / undo   Preview as you go

All options share one project model, Visual + Outline editing, local saves,
and preview before install. AI availability must not be implied by the mockup.
```

## Source files preserved below

Each source section gives its filename and original byte count and SHA-256. Text is inserted byte-for-byte between its generated fence markers. Raster PNGs are represented by the wireframes above rather than embedded.


### Original source: `BLOOMPLUGIN_MASTER_WORKFLOW_PROMPT.md`

- Original size: 13,018 bytes
- SHA-256: `ad64de666e67c1ac28d6b1bf12233043723d2ab16328e73be0aafc5e0b32870a`

````markdown
# BloomPlugin Studio master workflow prompt

Use this prompt with the listed attachments when continuing the Cairn / BloomQuest work. It begins with the user's explicit requirement: **save and document everything before any implementation or repair.**

## Attach these files with the prompt

Attach the authoritative continuation prompt, the critical-review prompt, this workflow prompt, and the visual references below. Attach the files themselves when moving to another AI or environment; the absolute paths are where they currently exist, not portable links.

**Required prompts and context**

- `BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md` — current Phase 4 verification gate and Phase 5 work list.
- `BLOOMPLUGIN_CRITICAL_REVIEW_RESOURCES_PROMPT.md` — skeptical review and blocker/resource instructions.
- `BLOOMPLUGIN_VISUAL_BUILDER_HANDOFF.html` — original self-contained builder handoff.
- `BLOOMPLUGIN_VISUAL_BUILDER_ADDENDUM.json` — structured product decisions, scope, prompt, and references.
- `BLOOMPLUGIN_BUILDER_REVIEW.md` — repository-specific architecture review and implementation risks.
- `BLOOMPLUGIN_VISUAL_WORKFLOW_GUIDE.md` — current workflow explanation and boundaries.

**Visual references**

- `BLOOMPLUGIN_VISUAL_BUILDER_PROGRESSIVE_DISCLOSURE.png` — latest simple-by-default, advanced-from-day-one builder concept.
- `BLOOMPLUGIN_EDITOR_LAYOUT_BLUEPRINT.svg` — editable layout breakdown.
- `bloomplugin-ui-sheet-01-guided-start.png` — guided start and template ideas.
- `bloomplugin-ui-sheet-02-editor-modes.png` — visual and outline editing direction.
- `bloomplugin-ui-sheet-02-ai-context-edited.png` — editor concept with an AI panel; conceptual only.
- `bloomplugin-ui-sheet-03-test-install.png` — testing, access review, and install concept.
- `BLOOMPLUGIN_AI_HUB_AGENT_WORKFLOW.png` — current AI Hub and plugin/app-action routing concept.
- `BLOOMPLUGIN_IN_APP_ACTIONS.png` — examples of safe in-app actions.

The rendered PNG diagrams are sufficient. The `.mmd` source files are optional and are intentionally excluded from the upload bundle.

Do **not** use the older `BLOOMPLUGIN_PHASE4_CONTINUATION_PROMPT.md` if it is present. It is superseded by `BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md`.

---

## Copy-ready prompt

```text
Continue the Cairn / BloomQuest project in the repository `mobinis/Self-care-and-life-changing-v3`, using the attached current Phase 4 audit / Phase 5 continuation prompt, critical-review prompt, JSON addendum, original visual handoff, and images.

NON-NEGOTIABLE FIRST STEP — SAVE AND DOCUMENT EVERYTHING BEFORE CHANGING ANYTHING

Before editing code, repairing tests, changing configuration, or deleting files:
1. Locate the actual repository and confirm the workspace path. Do not assume a path from an earlier session is still correct.
2. Record the current date/time, branch, HEAD commit, repository status, staged and unstaged diffs, untracked files, current phase/chunk, and existing checkpoints. Record the exact commands used to inspect these facts.
3. Preserve the full working state, including user and agent changes, untracked files, relevant generated artifacts, and dirty diffs. Create a recoverable checkpoint using the repository's approved process. If committing is not authorized or not appropriate, create a verified workspace snapshot and save staged/unstaged patch files plus a manifest. Never use `git reset`, `git clean`, checkout-overwrite, or another destructive operation to make the tree look clean.
4. Verify the checkpoint can be found and restored before continuing. Record its identifier/path and what it contains.
5. Read the existing current-state report, phase report, change ledger, test evidence, session logs, prompt/action history, and all attached instructions. Before implementation, write a baseline record in the repository's existing documentation format. Include what exists, what is dirty, what is complete, what is unverified, what is blocked, what tests have or have not run, and the next approved step.
6. If a reliable backup/checkpoint cannot be created, stop before code changes. Explain the exact problem and ask for the smallest decision needed.

Do not bury this baseline in a final report after the work. Save and document it first.

INSTRUCTION PRECEDENCE AND SCOPE

- Follow the attached `BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md` for the required Phase 4 verification gate, protected files, test commands/counts, status labels, and Phase 5 scope.
- Follow the attached critical-review prompt for fake/incomplete behavior, evidence, blockers, workarounds, and safe repairs.
- This prompt and the JSON addendum contain the latest user decisions about the builder and the meaning of app control. They update earlier visual/AI concepts where those conflict.
- The user clarified that the AI agent inside the app should perform supported Cairn actions and build plugins. Ordinary user requests are not requests to edit the source repository.
- Do not confuse developer work on the app's code with the installed app agent's user-facing tools.
- Cloud AI Hub and in-app agent tools are the user's product direction, but the current Phase 5 prompt remains bounded. Record AI Hub implementation as a separate follow-up milestone unless the user explicitly expands Phase 5.
- Phase 5's Rule-Based Distiller remains nine-step, deterministic, local, and independent of AI or network access.
- All images are visual concepts, not proof of implemented screens or services. Inspect source and tests before making status claims.

PHASE 4 GATE — VERIFY BEFORE PHASE 5

After the save-first baseline, re-audit Phase 4 across Web and Native against the exact files, symbols, behaviors, and test identifiers in the attached continuation prompt. Do not rewrite working Phase 4 code. Repair only confirmed in-scope defects. Run the exact permitted checks and report actual output, exit status, and test counts. Do not infer success from source presence, screenshots, comments, or mock-only tests.

Do not install JDK, Android SDK, Gradle, adb, or native build dependencies unless the user separately and explicitly authorizes it. If the native toolchain is not available, native compile/build/device verification stays BLOCKED or NOT_RUN with the specific cause. Preserve the continuation prompt's protected alarms, identity, security, signing, Room/DataStore, migrations, backup, metadata, design, and accessibility constraints.

Proceed to Phase 5 only after recording the Phase 4 gate results. If a required check fails, investigate and repair only the relevant in-scope issue, then rerun the required checks. If any gate is blocked, report it truthfully and do not claim full Phase 4 verification.

PHASE 5 — FOLLOW THE ATTACHED BOUNDED WORK LIST

Once the Phase 4 gate is satisfied, follow the attached Phase 5 order: multi-screen route manager; route-link configuration; Search Bar configuration; bounded countdown timer; deterministic nine-step Rule-Based Distiller; WikiLink backlinks. Maintain Web/Native parity with the shared contract, add the named test coverage, run the required checks, and update the named reports and ledgers. Work in small recoverable chunks. Do not add extra Phase 5 features silently.

BUILDER UX — SIMPLE BY DEFAULT, ADVANCED FROM DAY ONE

Use `BLOOMPLUGIN_VISUAL_BUILDER_PROGRESSIVE_DISCLOSURE.png` as the preferred direction, together with the editor SVG and earlier sheets:
- Keep a visible Simple / Advanced entry from the first builder screen. Advanced is never disabled, locked, a paid/pro tier, or a separate project.
- Both modes edit the same versioned plugin project and immediately reflect each other's changes.
- Simple mode uses guided templates, plain-language labels, a phone preview, common block actions, and clear save/test states. A beginner should be able to create a useful one-screen plugin without learning code or opening a flow graph.
- Advanced mode is available in one tap and exposes screens/routes, nested layouts, data/collections, variables, rules/conditions, capabilities, accessibility, tests/validation, and import/export.
- Keep visual editing and Outline/List editing equivalent. Every drag action has accessible non-drag controls such as Add Child, Move, Indent, and Outdent. Show placement targets and nesting clearly.
- Preserve phone-first layout, the repository's Ink & Ember tokens, minimum touch targets, autosave/recovery, undo/redo, version history, and errors next to the affected item.
- Treat these images as design guidance, not exact implementation. Reuse repository components and tokens, and test accessibility and Web/Native parity.

AI HUB AND IN-APP AGENT — FUTURE MILESTONE UNLESS SCOPE IS EXPANDED

Record this as a product requirement and future implementation milestone. Do not claim it exists based on the mockups and do not silently add it to bounded Phase 5 work.

The intended target is a cloud AI Hub with provider/account/model selection and a pluggable provider adapter. The agent/harness should use tool calling only when the selected provider/model supports it. It should save visible conversation, selected app context, current project/draft state, tool calls and results, and a task summary locally so a provider/model can be switched mid-chat. Finish or cancel an in-flight action before switching. The next provider receives the visible work and a fresh summary; hidden model reasoning cannot be transferred.

The in-app agent's work modes are:
1. Use supported Cairn functions for ordinary actions such as creating or changing goals and roadmaps, rewriting only journal text the user selected, and creating/editing/cancelling reminders through Cairn's own approved reminder service.
2. Create a data-only plugin when the requested feature fits the supported plugin schema and exposed host APIs. Validate schema, capabilities, security, and scenarios; preview and show requested access; install only after the user's approval.
3. If a requested feature needs a core Cairn capability that is not exposed through a supported in-app API or plugin interface, explain that it is unavailable. Do not pretend a plugin can implement it and do not edit the repository to fulfill an ordinary end-user request.

For journal rewriting, show the original and proposed text side by side and save as a new version so the original remains recoverable. Do not read or send all journal entries by default. For reminders, show the exact title, date, time, and time zone before scheduling. For goal and roadmap changes, preview the exact additions/edits and preserve history/undo. Tool permissions and any autonomy must be visible, scoped, and user-configured.

A cloud model receives data outside the device. Before a call, show the selected context and allow redaction. Never send secrets, API keys, tokens, private journal entries, user databases, or backups by default. Keep credentials in secure local storage. Do not promise that every named provider has a free API, tool calling, or compatible account linking; check the actual integration and model capability. Plugins remain declarative data and never get arbitrary code execution, shell, network, filesystem, direct Room/DataStore, direct alarms, identity/security, or backup access. Any reminders or host actions must go through a narrow Cairn-owned API.

TESTING, DOCUMENTATION, AND CHECKPOINTS

- Treat independent test-runner output as evidence. Save the command, environment/version, raw result or log location, exit status, and PASS/FAIL/BLOCKED/NOT_RUN status.
- Do not let the model mark its own work as passing without a real test run.
- For plugin features, test serialization/import/export, schema validation, capability denial, bounded runtime behavior, preview scenarios, recovery, and relevant Web/Native parity.
- For app actions, test the allowed tool contract, arguments, permission denials, exact confirmation, success, failure, cancellation/undo, and persistence using the existing app test architecture. Do not create a fake AI success path.
- After each bounded chunk, update the current-state record, phase report, change ledger, test evidence, session log, and next-step prompt required by the project. Include changed files, checkpoint ID, commands/results, blockers, and rollback instructions.
- Preserve existing data and user changes. Never report COMPLETE without evidence. Use COMPLETE_ON_DISK, PARTIAL, BLOCKED, UNVERIFIED, NOT_RUN, UNKNOWN, NEEDS_DECISION, DEFERRED, and FAIL accurately.

FINAL RESPONSE FORMAT

Report: (1) the save-first baseline and checkpoint identifier; (2) verified current phase/chunk; (3) what was inspected and changed; (4) exact tests and results; (5) remaining blockers and their cause; (6) what is future design rather than implemented; and (7) the next safe step. Keep verified facts separate from recommendations. Do not claim an APK, device test, cloud AI integration, app tool, or platform parity without direct evidence.
```

````

### Original source: `BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md`

- Original size: 6,165 bytes
- SHA-256: `89913a481cbe5d58ec5d7cea10ae35c60f25f514a64182c9cc23a982e7191ece`

````markdown
# Copy-ready continuation prompt: verify Phase 4, then continue Phase 5

```text
Continue the Cairn / BloomQuest plugin platform transformation in `/app/applet` (application ID `io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, version `3.5.0`, versionCode `36`). The user says Phase 4 was already completed and has provided a continuation prompt that requires Phase 4 to be thoroughly verified before Phase 5.

IMPORTANT: “Redo Phase 4” means re-audit and repair only confirmed gaps. Do not rewrite Phase 4 wholesale or repeat work whose source and tests are intact. Inspect first, run the required Web checks, fix failures in-scope, document exact evidence, then continue to Phase 5 only if the Phase 4 gate passes. If a test is blocked, report that exact blocker and do not claim Phase 4 verified.

Read the user's original continuation prompt at `/home/ubuntu/upload/pasted_content.txt` and follow its protected-file list, status vocabulary, exact filenames, test counts, and reporting requirements. Also read `docs/PHASE_4_REPORT.md`, `AI_CURRENT_STATE.md`, `AI_TEST_EVIDENCE.md`, `AI_CHANGE_LEDGER.md` (Session 2026-12-10 Part 38), and `docs/PROMPT_AND_ACTION_HISTORY.md`. Confirm branch, commit, working tree, and that the synced changes are present before edits.

## Phase 4 audit gate

Re-check the exact Phase 4 Web and Native files and symbols listed in the user's continuation prompt. Verify the Web behaviors for relative placement, nested hierarchy, cycle rejection, outline operations, component wrapping/extraction, safe duplicate/delete behavior, isolated recovery, 15-entry FIFO history, live diff summaries, recovery, and the editor UI. Verify the Native contract/engine, isolated draft recovery and history, debounced autosave, history restore with Undo preservation, builder UI, and tests #80–82 in `PluginPlatformContractTest.kt`.

Run exactly the required Web checks before Phase 5:
- `npm run verify:alarm-lock` — expected 7/7 protected alarm files.
- `npx tsc --noEmit` — expected zero TypeScript errors.
- `npm test` — expected 364/364 tests across 49 suites.
- `compile_applet` and `lint_applet` — both must pass.

Do not install JDK, Android SDK, Gradle, or adb. Native compilation remains honestly marked BLOCKED / NOT_RUN unless the user later authorizes installing the toolchain. If Web evidence disagrees with the expected counts, report actual output and investigate only the relevant failure. Preserve every invariant in the supplied continuation prompt, including protected alarms, identity, Room/migrations, signing, metadata.json name `BloomQuest`, Ink & Ember checks, and minimum touch targets.

## Then implement Phase 5 only

Once Phase 4 verification is green (or any in-scope Web regression has been repaired and retested), proceed to Phase 5: Multi-Screen Nested Hubs & Tier-2 Visual Authoring UI. Begin with an inventory of existing routes/screens/data/runtime support so completed work is not repeated. Implement bounded chunks in this order:
1. Route/screen manager with an active-screen switcher.
2. `navigate_route` target selector and route-parameter mapping.
3. Tier-2 Search Bar configuration: target collection, query variable, and debounce milliseconds.
4. Bounded countdown timer: 1–30 minutes, auto-pause, and a completion-sound hook that remains mediated by the host.
5. Rule-Based Distiller: nine deterministic local steps, explicitly no AI/network requirement.
6. WikiLink backlinks index: `[[Target]]` resolution and archive filtering.

Maintain 1:1 Web and Native behavior through the shared contract. Add `tests/pluginPhase5.test.ts` and native `PluginPlatformContractTest.kt` coverage. Run alarm-lock, TypeScript, Node tests, and headless browser verification. Update `docs/PHASE_5_REPORT.md`, `AI_CHANGE_LEDGER.md`, `AI_TEST_EVIDENCE.md`, and session logs. Finish one tested, documented, recoverable chunk at a time.

## Use the UI reference and SVG blueprint

Use the selected editor image as the visual target: `/home/ubuntu/upload/bloomplugin-ui-sheet-02-ai-context-edited.png`. Use the semantic vector/layout blueprint at `/home/ubuntu/upload/BLOOMPLUGIN_EDITOR_LAYOUT_BLUEPRINT.svg` as the code-readable breakdown. Preserve these visible product decisions:
- Two modes edit one project: Visual canvas and Outline List.
- Visual mode has a phone preview, selectable nested blocks, a visible inside-drop target, and a selected-block property sheet.
- Outline mode has an equivalent tree plus Add child, Move up, Move down, Indent, and Outdent.
- Show an honest local saved/recovery state and use undo/redo.
- The context-aware AI assistant is only a visual/concept direction here. Do not implement cloud AI or claim local AI generation exists. Phase 5's Rule-Based Distiller is deterministic, offline, and not an LLM.
- Placement controls in this concept position a block within the plugin's own screen. Do not add arbitrary placement on Cairn host screens. A host surface requires a separately approved slot/API.
- Use the repository's Ink & Ember tokens, phone-first layout, minimum 44px Web / 48dp Native targets, accessibility semantics, and platform parity.

## Safety and completion rules

Plugins remain declarative data. Never add plugin-supplied JavaScript, dynamic code loading, WebView, arbitrary filesystem access, network access, or direct access to host Room/DataStore, alarms, identity, PIN/security, or backups. Use deny-by-default capability checks, bounded runtime behavior, package integrity validation, isolated plugin data, and host-mediated APIs only.

Do not change the app ID, namespace, version, signing identity, Android SDK/toolchain setup, alarm/Direct Boot, protected files, Room schema/migrations, or user settings. Follow the protected-file exclusions exactly as written in the supplied continuation prompt.

At each checkpoint, record exact files changed, commands and results, current phase/chunk, blockers, and next action. Use COMPLETE only when test evidence exists. Otherwise use COMPLETE_ON_DISK, PARTIAL, BLOCKED, UNVERIFIED, NOT_RUN, UNKNOWN, NEEDS_DECISION, DEFERRED, or FAIL accurately. Stop at a recoverable checkpoint.
```

````

### Original source: `BLOOMPLUGIN_PHASE4_CONTINUATION_PROMPT.md`
> **ARCHIVED / SUPERSEDED:** Retained verbatim for completeness. Do not follow it; use `BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md`.


- Original size: 5,888 bytes
- SHA-256: `51647e8c2965db3d4ded16fe51160672c098fdb9e2b835efdf69aad5d645fb93`

````markdown
# Copy-ready prompt: continue BloomPlugin Studio at Phase 4

```text
Continue work in the actual GitHub repository: mobinis/Self-care-and-life-changing-v3.

The user confirms the BloomPlugin Studio work is at Phase 4, “real editing.” Resume Phase 4 only. First inspect the latest repository branch, commit, working tree, canonical current-state/checkpoint files, change ledger, phase report, session log, and continuation prompt. Compare the actual files and tests with the Phase 4 checklist below. Do not assume old summaries are current. Do not redo completed chunks. If the repository checkpoint names a different active chunk, explain the mismatch briefly and continue only with the matching Phase 4 work.

Design reference: follow the selected BloomPlugin Studio concept sheet exactly for the editor’s visual direction. The essential screen is a phone-first Android editor with two interchangeable modes over the same project:
1. Visual mode: live plugin phone preview, selectable blocks, visible drag handles, clear before/inside/after drop targets, obvious nesting, selected-block property editor, and Undo/Redo.
2. Outline mode: the same screen and component tree with Add child, Move up, Move down, Indent, Outdent, expand/collapse, and route/screen structure. Every visual operation must have a non-drag equivalent. Switching modes must not change or lose project data.
3. Selected block properties should use plain-language form controls for label, content, field definitions, visibility, action, route, and capability. Do not ask ordinary users to edit JSON.
4. Keep an honest saved/recovery status, local draft autosave, restore-after-process-death, bounded undo/redo, validation messages beside the affected item, and a preview mode that uses the actual shared project model.
5. Include the AI design assistant concept: the user describes a change in natural language, the assistant uses the repository’s plugin context file, then proposes a reviewable draft/diff. Example request: “Move Mood choice above Recent entries.” Let the user choose where within the plugin’s own screen to place a block, preview the result, accept or reject it, and undo it. Do not let the assistant modify host app screens freely. The native host currently exposes one plugin detail slot; other host locations require separate approved host-slot work.

The repository does not yet have an available local AI model. Do not claim that on-device generation works, do not silently send private context or drafts to a cloud service, and do not add cloud/network use. Reuse the existing context-pack and AI-draft validation/import flow where available. If a local inference engine is not already configured, keep AI generation clearly marked unavailable and implement only safe draft proposal/import boundaries if that is the planned Phase 4 chunk. Record the model dependency as NEEDS_DECISION; do not block unrelated Phase 4 editing work.

Before changing schemas, compare the actual TypeScript contract with Kotlin. The current web document is flatter, while native includes routes, collections, parent-child nesting, and richer builder metadata. Do not add separate incompatible web/native models. Use the repository’s versioned shared contract/fixtures as authoritative. Any needed schema expansion must be explicit, versioned, migration-tested, and validated by both platforms. Keep editor-only UI state separate from the portable plugin runtime document.

Safety and product requirements:
- Native Android first; web preview/editor must match supported native behavior and clearly label unsupported behavior.
- Plugins remain offline declarative data. Never execute plugin-supplied code.
- No network, arbitrary filesystem access, WebView, dynamic code loading, or direct access to host Room, DataStore, alarms, identity, PIN/security, or host backups.
- Use deny-by-default minimum capabilities, bounded execution, archive/path/integrity checks, isolated plugin storage, and host-mediated APIs only.
- Preserve application ID, namespace, signing identity, alarm/Direct Boot behavior, protected files, Room schema/migrations, DataStore, and host backup/import.
- Match Cairn Ink & Ember: warm paper and ink, restrained ember accent, flat surfaces, readable system type, phone-first single-column layout, accessible contrast, 44–48dp targets, TalkBack semantics, reduced motion, and an equivalent outline workflow.

Phase 4 scope: complete only the current bounded chunk among visible drag feedback, palette-to-canvas insertion, nested placement, drop targets, outline editing, form-field editing, variables, routes, conditions, connections, and reusable components. Implement, test, document, and checkpoint that chunk before starting another. Do not jump to Phase 5 large-plugin features or later host contributions.

Tests and evidence:
- Use the same fixtures to verify that visual edits and outline edits serialize to the same project.
- Cover reorder, nesting, indent/outdent, duplicate/delete effects, undo/redo, validation, autosave/recovery, routes/conditions, and package round-trip as applicable to the chosen chunk.
- Run existing web tests and type checks plus native unit tests, lint, and build when the environment supports them. Report exact commands and pass/fail counts. Clearly mark tests that were not run.
- Check accessibility and process-recreation behavior. Do not call native work complete without build and runtime evidence.

After the single Phase 4 chunk, update the current-state record, change ledger, dated session log, phase report, checkpoint identifier, test evidence, known blockers, and next continuation prompt. List exact files changed. Use COMPLETE only for work tested and evidenced; use PARTIAL, COMPLETE_ON_DISK, BLOCKED, UNVERIFIED, NOT_RUN, UNKNOWN, NEEDS_DECISION, DEFERRED, or FAIL accurately. Stop at a recoverable checkpoint.
```

````

### Original source: `BLOOMPLUGIN_CRITICAL_REVIEW_RESOURCES_PROMPT.md`

- Original size: 9,789 bytes
- SHA-256: `e331f508b16fab7bcea8027d4a7836bb0d6ea86ae54ae7b91d6ebe4a74f1f9fb`

````markdown
# Copy-ready prompt: critical review, real-code checks, blockers, and useful resources

```text
You are continuing the Cairn / BloomQuest plugin platform work in `/app/applet` for repository `mobinis/Self-care-and-life-changing-v3` (application ID `io.github.mobinis.cairn`, namespace `com.selfcarehero.nativeapp`, version `3.5.0`, versionCode `36`). I have already provided the phase continuation prompt. Follow that prompt and its current phase/checkpoint first. This prompt adds a skeptical quality-and-resource review; it does not authorize skipping a phase gate, changing protected systems, or installing the Android toolchain.

MAIN GOAL
Find what is actually implemented, what only appears implemented, what is broken or uncertain, and what blocks the next product step. Fix confirmed in-scope defects and real roadblocks when safe. Do not rewrite completed work just to make it look new. Do not report success without evidence.

1. Establish the actual state before editing
- Confirm repository root, branch, commit, dirty files, current checkpoint, and the exact phase/chunk. Read the continuation prompt, current-state report, change ledger, test evidence, phase report, relevant source, and relevant tests.
- Treat source code and executable tests as evidence. Treat comments, checklists, status reports, screenshots, generated summaries, and previous AI messages as claims to verify.
- Compare stated requirements with actual user-visible behavior, data flow, persistence, platform support, and test coverage. Identify mismatches between TypeScript/Web and Kotlin/Compose.
- Do not assume missing work, and do not assume claimed work exists. Search the repository before adding a duplicate implementation.

2. Look specifically for fake, placeholder, or incomplete implementation
For each feature in the current phase, check for:
- TODO/FIXME/stub functions, empty handlers, no-op callbacks, hardcoded “success” or “all checks passed,” fake progress, sample-only data wired as if it were real, simulated AI described as generated output, dead buttons, unreachable screens, or controls that do not change persisted state.
- Tests that only check source strings, balanced braces, mocked results, or a function’s existence while never exercising behavior. Separate useful static hygiene checks from runtime/behavioral tests; do not dismiss either without explaining what it proves.
- Unused code, duplicate sources of truth, stale docs, schema mismatches, hidden failures swallowed by `runCatching`/catch blocks, error states with no recovery path, race conditions, missing validation, and imports/exports that lose data.
- UI that advertises features the platform cannot run, including “offline AI” without a selected and verified local model. Label planned, simulated, unavailable, and implemented behavior plainly.

A placeholder is not automatically a defect if the UI labels it honestly and it is intentionally deferred. Report its status and dependency. Never replace it with a deceptive fake implementation.

3. Prove each important claim
- For every finding, provide file path and line or symbol, the behavior observed, how it was checked, why it matters, and the smallest safe fix.
- Run the project’s existing test/build/lint commands that are permitted and available. Record the exact command, exit status, and test counts. Do not invent results or infer a pass from source inspection.
- Add or improve behavioral tests for confirmed bugs. Prefer tests of user-visible behavior, serialization, migration, lifecycle, validation, and failure/recovery paths over source-presence assertions alone.
- If a check cannot run, state whether it is BLOCKED, NOT_RUN, or UNVERIFIED and give the specific cause and the next viable verification path.
- Check that “success” messages correspond to completed operations and that failure paths preserve recoverable user data.

4. Diagnose roadblocks and choose safe workarounds
For each blocker, state: symptom, root cause supported by evidence, affected work, fix options, risk, and recommended smallest next action. Separate environment/toolchain blockers from code defects, missing product decisions, unavailable devices, dependency failures, and external permissions.
- Try low-risk diagnosis first. Preserve logs and existing configuration. Do not delete user data, overwrite keys, change signing identity, or conceal a failed check.
- Do not install JDK, Android SDK, Gradle, adb, or native build dependencies unless I explicitly authorize it. Native compilation remains BLOCKED / NOT_RUN when the toolchain is unavailable.
- If the preferred path is blocked, propose a truthful workaround that preserves the product contract. Examples: run Web contract/tests while native compilation is blocked; add contract fixtures or static checks without calling them runtime proof; use a deterministic rule-based feature when the spec requires offline/no-AI behavior; defer a feature that needs an unapproved host slot or decision.
- Do not route around security boundaries or weaken validation just to make tests pass.

5. Find resources and design inspiration only when useful
Before choosing an external library, API, pattern, or design reference:
- First search the repository for an existing implementation or approved dependency. Prefer the existing architecture, platform components, and version catalog.
- For external technical claims, consult current official documentation first (Android Developers/Jetpack Compose, Kotlin, MDN or W3C for browser behavior, and official accessibility/security guidance as relevant). Record source title, URL, the specific API/pattern, access date, license if code/assets are reused, and the project versions it supports.
- For visual inspiration, study a small number of relevant native mobile builder/editor patterns. Extract the interaction principle (for example, bottom-sheet property editing, explicit nesting drop targets, or a tree outline) and adapt it to Cairn’s Ink & Ember tokens. Do not copy branded artwork, proprietary layouts, text, or assets. Prefer original UI built from repository components and tokens.
- Explain exactly how each selected resource will be used, where it fits in this repository, and how it will be tested. If it is only inspiration, say so; do not describe it as a dependency.
- Check dependency maintenance, Android/API compatibility, offline behavior, license, binary size, privacy, security, and whether it duplicates current code. Do not add a dependency unless it solves a demonstrated need and is permitted by the current task.
- Do not fetch or add images/assets just to decorate the report. Add assets only when the feature needs them and license/provenance are clear.

6. Enforce the product and repository boundaries
- The plugin format remains offline declarative data. Never execute plugin-supplied JavaScript/native code, load APK/DEX/JAR/SO, use WebView for plugin code, grant arbitrary filesystem/network access, or let plugins directly access host Room, DataStore, alarms, identity, PIN/security, or host backups.
- Use deny-by-default, minimum capabilities; bounded interpreters; archive/path/hash/size validation; isolated plugin storage; user-mediated actions; and a narrow host API.
- Keep one authoritative versioned project contract. Test Web, Native, package round trip, preview, and runtime against shared fixtures. Clearly label unsupported platform behavior.
- Follow the selected BloomPlugin Studio layout in `/home/ubuntu/upload/bloomplugin-ui-sheet-02-ai-context-edited.png` and the structured vector blueprint in `/home/ubuntu/upload/BLOOMPLUGIN_EDITOR_LAYOUT_BLUEPRINT.svg`. The SVG is a design reference, not a substitute for Compose/Web implementation or accessibility testing.
- The AI design-assistant panel is a concept only. Do not claim local inference exists or send private drafts/context to a cloud service. Keep proposed AI edits reviewable, diffable, rejectable, and undoable. Plugin placement controls refer to locations inside a plugin’s own screens. Host app slots need explicit native implementation and approval.
- Preserve every “Never touch” path and every constraint in the user's continuation prompt. In particular, keep `metadata.json` name `BloomQuest`, maintain Ink & Ember/accessibility rules, and do not install the Android toolchain without explicit permission.

7. Repair and checkpoint
- Rank findings as BLOCKER, HIGH, MEDIUM, or LOW by user impact and release risk. Include confidence: VERIFIED, LIKELY, or NEEDS_MORE_EVIDENCE.
- Fix only verified, in-scope issues. Keep changes small. Before changing a protected or ambiguous area, stop and report the conflict instead of guessing.
- After each bounded repair, rerun its focused test and the required regression checks. Do not move to later work while the current chunk is half-finished.
- Update the phase report, current-state file, change ledger, test evidence, session log, and continuation prompt required by the existing handoff. Include exact files changed and test results.
- Use honest status labels: COMPLETE, COMPLETE_ON_DISK, PARTIAL, BLOCKED, UNVERIFIED, NOT_RUN, UNKNOWN, NEEDS_DECISION, DEFERRED, or FAIL. Never call source that merely exists “verified.”

FINAL RESPONSE
Give me: (1) the current phase/chunk and concise verdict; (2) the highest-risk real findings with file locations; (3) what you fixed and exact test evidence; (4) remaining blockers with root cause and workaround/next action; (5) external resources or inspiration actually used, with links and how they informed the implementation; and (6) the next safe checkpoint. Clearly separate verified facts from suggestions. Do not claim an APK, device test, AI feature, or cross-platform parity unless the relevant evidence exists.
```

````

### Original source: `BLOOMPLUGIN_VISUAL_BUILDER_ADDENDUM.json`

- Original size: 20,316 bytes
- SHA-256: `d8c9abf786e49553b121f60ccbf483f2a2bc97f161efb4064d18605c577f8e80`

```json
{
  "schema_version": "1.0.0",
  "document_type": "BloomPlugin Studio visual-builder and AI-agent design addendum",
  "language": "English",
  "purpose": "Attach this JSON with the prior BloomPlugin prompts and visual references. It records the user's updated builder and in-app AI-agent requirements in a machine-readable format and provides a copy-ready instruction for the coding agent.",
  "how_to_use": {
    "steps": [
      "First follow BLOOMPLUGIN_MASTER_WORKFLOW_PROMPT.md: create and verify a recoverable checkpoint and record the current project state before any changes.",
      "Attach this JSON, BLOOMPLUGIN_MASTER_WORKFLOW_PROMPT.md, the authoritative Phase 4/5 continuation prompt, and the critical-review prompt.",
      "Attach the supported image/SVG/Markdown/HTML assets listed below, or upload the single BLOOMPLUGIN_ALL_IN_ONE_HANDOFF.zip package.",
      "Use the rendered PNG diagrams; .mmd source attachments are optional and intentionally omitted because the PNGs show the diagrams.",
      "Preserve the Phase 4 verification gate and bounded Phase 5 scope. Keep Cloud AI Hub implementation as a separate milestone unless the user explicitly expands the current phase."
    ],
    "copy_ready_prompt_field": "copy_ready_prompt.text",
    "asset_note": "The all-in-one ZIP contains supported prompts, JSON, PNG diagrams, PNG concept images, SVG blueprint, and HTML handoff. Mermaid .mmd sources are intentionally omitted; use the rendered PNG diagrams.",
    "save_first_gate": {
      "must_happen_before": [
        "code edits",
        "test repairs",
        "configuration changes",
        "deleting or overwriting files"
      ],
      "required_actions": [
        "Confirm repository path, branch, HEAD, working-tree status, staged/unstaged diffs, untracked files, current phase/chunk, and existing checkpoint.",
        "Preserve all current work, including user edits and untracked files, in a verified recoverable checkpoint or workspace snapshot.",
        "Do not use destructive reset, clean, or checkout-overwrite operations.",
        "Record the checkpoint identifier/path, current facts, known status, tests already run, and next approved action in the repository’s existing documentation format.",
        "Stop before code changes if a recoverable checkpoint cannot be verified."
      ]
    }
  },
  "instruction_precedence": {
    "latest_user_requirements": "This addendum updates earlier visual and AI-workflow concepts. The latest user clarification governs the meaning of app control: use supported in-app Cairn actions and create plugins for plugin-sized features; do not interpret ordinary user requests as repository/source-code engineering.",
    "phase_prompt": "The Phase 4 audit gate, protected-file list, test commands, status vocabulary, native toolchain restriction, and Phase 5 task list in BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md remain in force. This addendum does not replace that prompt.",
    "phase5_ai_boundary": "Phase 5 Rule-Based Distiller remains deterministic, local, and independent of LLMs or network access. The cloud AI Hub is a product direction for a separately scoped milestone; do not silently fold it into Phase 5.",
    "truthfulness": "Treat all newly created UI images as design concepts, not proof of implementation. Inspect the repository and tests before claiming any capability exists."
  },
  "project_context": {
    "product": "Cairn / BloomQuest with BloomPlugin Studio",
    "repository": "mobinis/Self-care-and-life-changing-v3",
    "application_id": "io.github.mobinis.cairn",
    "namespace": "com.selfcarehero.nativeapp",
    "target_device": "Samsung Galaxy M31s",
    "platform_direction": "Native Android is authoritative; Web authoring and preview should maintain parity through the shared plugin contract.",
    "data_direction": "Plugin definitions and user data remain local to the app. Cloud AI is optional and only receives selected, disclosed context.",
    "visual_direction": "Phone-first modern monochrome using the repository's Ink & Ember tokens: warm neutral surfaces, charcoal text, soft gray structure, restrained accent, large accessible controls."
  },
  "user_decisions": {
    "builder": "Make plugin building easy for a non-coder while keeping advanced features available from the beginning.",
    "progressive_disclosure": "Simple mode reduces visual clutter but must not hide, disable, or defer advanced features. Advanced opens immediately in the same project.",
    "ai_direction": "Prefer a cloud AI Hub with provider, account, and model choice over weak on-device inference. Support provider/model switching while preserving visible conversation and work state.",
    "agent_role": "The agent should use tool calling to understand the request, operate supported Cairn features, create/test plugins when appropriate, and report what it actually did.",
    "app_control_meaning": "App control means supported user-facing Cairn actions such as creating goals and roadmaps, drafting or rewriting selected journal text, and setting reminders through Cairn's own approved services. It does not mean editing the source repository to perform a user's ordinary in-app task.",
    "reversibility": "Keep history, previews, diffs, undo or cancellation paths, and an honest record of actions and test outcomes.",
    "sensitive_data": "Show and limit data sent to cloud providers. Never include secrets, tokens, private journal entries, user databases, or backups by default."
  },
  "visual_builder_specification": {
    "core_rule": "Simple by default; full power available from day one.",
    "same_project": "Simple and Advanced are two views of one plugin project and one authoritative project model. Switching modes must not fork, reset, or silently migrate the project.",
    "mode_access": "Keep a persistent, clearly labeled Simple / Advanced control on builder screens. Advanced must be one tap away from the start, not a locked tier, separate project, or future upgrade.",
    "simple_mode": [
      "Guide a new creator from purpose to a starter template or blank project.",
      "Keep the main editing canvas phone-first and uncluttered.",
      "Make common actions obvious: add block, preview, undo, outline, save status, and test.",
      "Allow creation of a useful simple plugin without opening a flow graph or writing code."
    ],
    "advanced_mode_available_from_start": [
      "Screens and routes",
      "Nested layout and component hierarchy",
      "Data collections, records, and typed fields",
      "Variables and connections",
      "Logic, conditions, and rules",
      "Capability requests and host API targets",
      "Accessibility settings",
      "Tests, validation, and scenario simulation",
      "Import and export"
    ],
    "editor_parity": "Visual canvas and Outline/List edit the same underlying project. Every drag operation has an accessible non-drag alternative such as Add Child, Move, Indent, and Outdent.",
    "required_interactions": [
      "Use a phone preview with visible nesting and placement targets.",
      "Use searchable advanced controls and plain-language labels.",
      "Keep autosave, recovery, undo/redo, version history, and validation feedback visible.",
      "Show a diff or preview before consequential changes.",
      "Meet the existing minimum touch targets: 44px on Web and 48dp on Native."
    ],
    "visual_acceptance": "The attached progressive-disclosure concept is the preferred direction, not a fixed pixel-perfect screen. Adapt its hierarchy to existing Ink & Ember components, platform conventions, and accessibility requirements."
  },
  "cloud_ai_hub_and_agent_specification": {
    "status": "Future product milestone; inspect existing code before claiming or implementing integrations.",
    "architecture": [
      "Provide an in-app AI Hub with provider/account/model selection and clear availability, cost, quota, and tool-call compatibility information.",
      "Place a provider adapter and an agent/harness controller between cloud models and Cairn's allowlisted app tools.",
      "Use only providers/models whose selected integration supports the required tool calling and structured plugin output. Provider names such as Gemini, OpenAI API, Qwen, DeepSeek, MiniMax, and others are examples, not guaranteed free integrations.",
      "Persist the visible conversation, current project/app state, approved context, action/tool calls and results, and a task hand-off summary locally so the user can switch provider/account/model mid-chat.",
      "On provider switch, finish or cancel an active tool call, save state, then resume using the saved visible work and a fresh summary. Do not claim hidden model reasoning transfers between providers.",
      "Keep provider credentials in secure device storage and never put keys or tokens into prompts, context exports, logs, or plugin packages."
    ],
    "supported_in_app_action_tools": [
      "Create or update goals and roadmaps through supported Cairn application functions.",
      "Read or rewrite only journal entries explicitly selected for the task; show original and proposed text, preserve the original, and save a new version only after the required approval.",
      "Create, edit, or cancel reminders only through Cairn's narrow, approved reminder service. Show exact title, date, time, and time zone before scheduling.",
      "Use other supported Cairn user-facing functions only when a narrow app tool/API exists and the required permission is granted."
    ],
    "plugin_creation": [
      "When the requested feature fits the supported declarative plugin schema and exposed host APIs, create or edit a plugin through the visual builder.",
      "Run independent schema, security, capability, compatibility, and scenario tests, then show the preview and proposed access before install.",
      "If a requested feature needs a core app capability that the host does not expose, explain the limitation. Do not fake it, bypass the host boundary, or silently change source code to fulfill an ordinary in-app request."
    ],
    "privacy_and_approval": [
      "Before any cloud call, show what context or selected text will leave the device and provide a way to remove or redact it.",
      "Do not read or upload all journal entries by default.",
      "Use preview-and-confirm for journal rewrites, reminder scheduling, installs, and other consequential changes. Any broader autonomy is opt-in, scoped, and user-configured.",
      "Save tool actions and outcomes locally. Show success only when the app operation actually completed; show errors and recovery options otherwise."
    ],
    "non_goals": [
      "No unrestricted control of the phone or unrelated apps.",
      "No arbitrary shell or device access from a plugin.",
      "No plugin-supplied JavaScript, native executable code, WebView code execution, or direct access to host Room/DataStore, alarms, identity, PIN/security, or backups.",
      "Do not confuse the installed app's in-app agent tools with developer tools used to change the repository during an explicitly authorized development task."
    ]
  },
  "phase_integration": {
    "phase4": "Follow BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md: re-audit and verify Phase 4 across Web and Native; repair only confirmed in-scope gaps; run the exact permitted Web checks; do not install JDK, Android SDK, Gradle, or adb without explicit authorization.",
    "phase5": "After the Phase 4 gate passes, follow the bounded Phase 5 tasks exactly: route manager, route-link configuration, Search Bar configuration, bounded countdown timer, deterministic nine-step Rule-Based Distiller, and WikiLink backlinks, with Web/Native contract parity and the required tests and reports.",
    "builder_visuals": "Use the new progressive-disclosure concept to inform relevant authoring UI touched in the approved phase. Do not expand a bounded Phase 5 chunk without a clear need and an updated checkpoint.",
    "ai_hub": "Keep the cloud AI Hub, provider accounts, and in-app agent action tools as a separately tracked future milestone unless the user explicitly expands the current phase. Preserve the user's cloud-first direction in the design record. The Rule-Based Distiller remains offline and non-AI.",
    "status_reporting": "Use the required honest status vocabulary. Separate implemented, tested, blocked, not run, proposed, and future work. Never claim the AI Hub or agent tools are implemented based on mockups."
  },
  "visual_references": [
    {
      "filename": "BLOOMPLUGIN_VISUAL_BUILDER_PROGRESSIVE_DISCLOSURE.png",
      "path": "/home/ubuntu/upload/BLOOMPLUGIN_VISUAL_BUILDER_PROGRESSIVE_DISCLOSURE.png",
      "purpose": "Preferred four-screen UI direction: start, visual editor, immediately available advanced tools, and test/review."
    },
    {
      "filename": "BLOOMPLUGIN_EDITOR_LAYOUT_BLUEPRINT.svg",
      "path": "/home/ubuntu/upload/BLOOMPLUGIN_EDITOR_LAYOUT_BLUEPRINT.svg",
      "purpose": "Editable semantic layout blueprint for the canvas, outline, and property editing."
    },
    {
      "filename": "BLOOMPLUGIN_AI_HUB_AGENT_WORKFLOW.png",
      "path": "/home/ubuntu/upload/BLOOMPLUGIN_AI_HUB_AGENT_WORKFLOW.png",
      "purpose": "Cloud AI Hub, provider switching, agent/harness, in-app tool gateway, plugin creation, and privacy boundaries."
    },
    {
      "filename": "BLOOMPLUGIN_IN_APP_ACTIONS.png",
      "path": "/home/ubuntu/upload/BLOOMPLUGIN_IN_APP_ACTIONS.png",
      "purpose": "Examples of goal, roadmap, journal, and reminder actions with review and undo."
    },
    {
      "filename": "bloomplugin-ui-sheet-01-guided-start.png",
      "path": "/home/ubuntu/upload/bloomplugin-ui-sheet-01-guided-start.png",
      "purpose": "Earlier guided-start visual reference."
    },
    {
      "filename": "bloomplugin-ui-sheet-02-editor-modes.png",
      "path": "/home/ubuntu/upload/bloomplugin-ui-sheet-02-editor-modes.png",
      "purpose": "Earlier visual and outline editor reference."
    },
    {
      "filename": "bloomplugin-ui-sheet-02-ai-context-edited.png",
      "path": "/home/ubuntu/upload/bloomplugin-ui-sheet-02-ai-context-edited.png",
      "purpose": "Earlier editor concept with a context-aware AI panel; treat AI as conceptual unless implemented and verified."
    },
    {
      "filename": "bloomplugin-ui-sheet-03-test-install.png",
      "path": "/home/ubuntu/upload/bloomplugin-ui-sheet-03-test-install.png",
      "purpose": "Earlier testing, capability review, and installation reference."
    },
    {
      "filename": "BLOOMPLUGIN_VISUAL_BUILDER_HANDOFF.html",
      "path": "/home/ubuntu/upload/BLOOMPLUGIN_VISUAL_BUILDER_HANDOFF.html",
      "purpose": "Original offline visual and implementation handoff."
    },
    {
      "filename": "BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md",
      "path": "/home/ubuntu/upload/BLOOMPLUGIN_PHASE4_AUDIT_PHASE5_CONTINUATION_PROMPT.md",
      "purpose": "Authoritative Phase 4 verification gate and Phase 5 task sequence."
    },
    {
      "filename": "BLOOMPLUGIN_CRITICAL_REVIEW_RESOURCES_PROMPT.md",
      "path": "/home/ubuntu/upload/BLOOMPLUGIN_CRITICAL_REVIEW_RESOURCES_PROMPT.md",
      "purpose": "Critical review instructions for fake/incomplete implementation, tests, blockers, safe fixes, and resources."
    }
  ],
  "copy_ready_prompt": {
    "title": "BloomPlugin Studio progressive-disclosure builder addendum",
    "text": "STOP — THE FIRST STEP IS TO SAVE AND DOCUMENT EVERYTHING. Before any code edit, test repair, configuration change, or deletion, inspect the actual repository path and record branch, HEAD, working-tree status, staged and unstaged diffs, untracked files, current phase/chunk, and existing checkpoint. Preserve all current tracked, untracked, user, and agent changes in a verified recoverable checkpoint or workspace snapshot. Do not use destructive reset/clean/overwrite operations. Write a baseline record with the checkpoint identifier, current state, tests already run, blockers, and next approved action. Do not proceed to implementation until the checkpoint and baseline record are verified. If they cannot be verified, stop and explain why.\n\nContinue the Cairn / BloomQuest project using the attached Phase 4 audit / Phase 5 continuation prompt and critical-review prompt. Read those prompts and this JSON before making changes. Read the attached visual references. Treat the newest user decisions recorded in this JSON as the current product direction.\n\nIMPORTANT CORRECTION: The installed app's AI agent is meant to operate Cairn through supported in-app functions. It should create goals and roadmaps, draft or rewrite explicitly selected journal text, set reminders through Cairn's own approved reminder service, and create/test data-only plugins when a requested feature fits the supported plugin schema and host APIs. Do not interpret ordinary end-user requests as requests to edit the source repository. If an app capability is not exposed through a supported in-app tool or plugin API, report the limitation rather than faking it or bypassing the boundary. Developer repository work is separate and must follow the project phase prompt.\n\nBUILDER UX TARGET: Use the attached BLOOMPLUGIN_VISUAL_BUILDER_PROGRESSIVE_DISCLOSURE.png as the preferred visual direction. Make the builder simple by default and fully capable from day one. Keep a visible Simple / Advanced selector available on builder screens. Simple and Advanced must edit the same project; Advanced must not be locked, disabled, deferred, or a separate tier. Advanced should expose screens/routes, nested layout, data and collections, variables, logic/rules, capabilities, accessibility, tests/validation, and import/export. Keep Visual and Outline editing in sync, provide accessible non-drag controls, and preserve phone-first preview, local saves, recovery, undo/redo, history, and clear validation. Follow the repository's Ink & Ember tokens and touch-target requirements rather than copying the concept image pixel for pixel.\n\nAGENT DESIGN TARGET: Record a future cloud AI Hub with provider/account/model selection, model tool-call capability checks, an agent/harness, Cairn-owned allowlisted tools, local conversation/action state, and provider switching without losing visible chat, project changes, tool results, or task summary. Hidden model reasoning does not transfer. Before cloud calls, show the exact selected context and allow redaction. Never send secrets, tokens, all journal data, user databases, or backups by default. Preserve originals and show diffs for journal rewrites. Preview and confirm reminder title/date/time/time zone before scheduling. Support cancellation, history, and honest action results. Do not claim these features exist unless source code and tests prove it.\n\nPHASE DISCIPLINE: First complete the Phase 4 audit gate and required checks from the attached continuation prompt. Repair only confirmed in-scope defects. Then implement only its listed Phase 5 work in bounded, tested chunks. Keep the nine-step Rule-Based Distiller deterministic, local, and independent of cloud AI. Do not silently fold the future Cloud AI Hub into Phase 5. Record it as a separate future milestone unless the user explicitly expands the current phase. Do not install JDK, Android SDK, Gradle, or adb without explicit authorization. Native compilation remains BLOCKED / NOT_RUN if the toolchain is unavailable.\n\nSAFETY AND EVIDENCE: Plugins stay declarative data. Never let plugin content execute code, access arbitrary files/network/device controls, or directly access host databases, alarms, identity, security, or backups. Use narrow host-mediated tools and deny-by-default capabilities. Check current Web/Native contracts and tests before editing. Do not invent success states or test results. Record exact files, tests, results, blockers, and recovery points using the phase prompt's status labels.\n\nBefore implementation, summarize the verified current state and identify which visual requirements fit the current approved phase. If a requirement would expand the bounded phase, preserve the design in the backlog and ask for explicit scope authorization rather than silently expanding the task."
  }
}

```

### Original source: `BLOOMPLUGIN_VISUAL_WORKFLOW_GUIDE.md`

- Original size: 10,876 bytes
- SHA-256: `956010702e56b149d9c2e078de1b9c7c439f88091d7604a5039c438940fdd836`

```markdown
# BloomPlugin Studio: visual workflow guide

BloomPlugin Studio should feel like designing a small app by arranging screens and blocks, while the software keeps one shared project behind the two editor views. The map below separates the intended journey from constraints that matter today.

![BloomPlugin creator workflow map](/home/ubuntu/upload/BLOOMPLUGIN_CREATOR_WORKFLOW.png)

[Editable Mermaid source](/home/ubuntu/upload/BLOOMPLUGIN_CREATOR_WORKFLOW.mmd)

## What you do as the creator

**Start with a goal.** Choose a template such as Journal, Learning library, or Daily check-in, or start blank. Your preferred direction is a cloud AI Hub—not weak on-device inference—with a provider/model/account selector and an agent/harness layer. This is a proposed architecture; I cannot verify that the hub, provider adapters, context exporter, or AI tool loop already exist in the current plugin source. [4]

![Cloud AI Hub, persistent session, agent tool loop, provider switching, and privacy boundaries](/home/ubuntu/upload/BLOOMPLUGIN_AI_HUB_AGENT_WORKFLOW.png)

[Editable Mermaid source](/home/ubuntu/upload/BLOOMPLUGIN_AI_HUB_AGENT_WORKFLOW.mmd)

In this design, the agent/harness controller sits between you, Cairn's supported in-app tools, and the selected cloud model. It should be able to call Cairn functions for creating goals and roadmaps, rewriting selected journal text as a reviewable version, and setting reminders through Cairn's own reminder service. It should also create and test data-only plugins when the requested feature fits the supported plugin schema and host APIs. These agent integrations are proposed; this is **in-app operation**, not editing the repository or writing new Cairn source code.

Every tool request goes through Cairn's allowlisted gateway, which checks the action, arguments, user permissions, and needed confirmation. The agent uses the app's supported functions rather than direct database or alarm access. Plugins remain declarative data; they cannot execute generated code or directly control host alarms, databases, identity, or security. If a requested feature needs a new core app capability that is not exposed to plugins, the agent should explain that boundary rather than pretend a plugin can implement it.

![Examples of in-app agent actions: goals, roadmaps, journal rewrites, and reminders](/home/ubuntu/upload/BLOOMPLUGIN_IN_APP_ACTIONS.png)

[Editable in-app actions workflow](/home/ubuntu/upload/BLOOMPLUGIN_IN_APP_ACTIONS.mmd)

**Make changes reversible.** A journal rewrite should use only the entry you select, show the original next to the proposed text, and save as a new version so the original can be restored. A reminder should show its exact title, date, time, and time zone before scheduling, and then support edit/cancel. Goal and roadmap changes should show what will be added or changed and keep history/undo. Any autonomy beyond preview-and-confirm should be an explicit permission you configure.

**Switch providers mid-chat without discarding work.** Cairn first saves the visible conversation, app state, plugin drafts, approved context, tool calls/results, and a concise task summary locally. It then converts that saved state into the selected provider's message/tool format and continues. That preserves user-visible work and project changes, but a new model cannot inherit another model's hidden internal reasoning; it receives the saved conversation and hand-off summary. Tool-calling capability must be checked for each provider/model, and any in-flight action should finish or be cancelled before switching.

**Cloud means some information leaves the device.** Before sending, show which project files/context will be shared and allow redaction. Exclude secrets, tokens, private journal entries, user databases, and backups by default. Keep provider credentials in secure device storage, never in prompts or exports. Free quotas, API access, account linking, model availability, and tool-call support vary by provider; listing Gemini, OpenAI API, Qwen, DeepSeek, MiniMax, or others is not a claim that every service currently provides a compatible free API or integration.

The context bundle would be a versioned snapshot, not a live connection to the app: it can give an AI the project's current structure and strict rules, but it cannot guarantee generated output will work. Cairn must still validate and preview every returned draft.

## Plugin feature work stays inside Cairn

For a plugin-sized feature, the agent should make the plugin through the builder, run its independent schema/security/scenario tests, preview it, and show the proposed access and install changes. If it needs a host capability Cairn does not already expose, stop and explain that limitation; do not silently edit source code or grant the plugin extra access.

For the “no hitch” export you described, the bundle should include a start-here brief; app version, repository commit and current tested/blocked status; the exact versioned plugin schema; allowed blocks, fields, actions, capabilities, routes and host slots; relevant architecture and protected-boundary notes; Android/web support and test matrix; design tokens and your saved product decisions; one or two known-good example plugins; and a strict output checklist. Include a manifest of included files, versions, checksums, and deliberately omitted data. Generate it from the current checkout each time, so it cannot silently describe an old project state.

Never include signing keys, API tokens, `.env` files, personal journal entries, plugin databases, app backups, or unredacted logs by default. Show the contents before export. If you give the bundle or selected journal text to a cloud AI, that content leaves the device; the cloud AI path is not local-only.

Keep four exports conceptually separate: **AI context bundle** tells a model how to make a plugin; **`.bloomplugin`** is the declarative plugin to install; **plugin-data export** contains that plugin's user records; **`.scb`** is the app-wide backup. The AI context bundle should not contain user records or be presented as a backup.

**Design the plugin's own screens.** A plugin can contain its own Home, Review, Search, or Settings screens as the multi-screen authoring work is completed. Within those screens, add a form, list, button, or group; put child blocks inside a parent; and choose where a block appears. This is placement inside the plugin, not placement anywhere in Cairn.

**Switch between two views without changing content.** Visual mode gives you a phone canvas with drag handles and clear Before, Inside, and After targets. Outline mode shows the same component tree and gives non-drag controls such as Add Child, Move, Indent, and Outdent. Your provided continuation prompt lists the Phase 4 implementations and tests to re-check, then names multi-screen routes and Tier-2 configurators as Phase 5 work. [1]

![Selected editor concept with visual mode, outline mode, and AI draft panel](/home/ubuntu/upload/bloomplugin-ui-sheet-02-ai-context-edited.png)

[Editable SVG layout blueprint](/home/ubuntu/upload/BLOOMPLUGIN_EDITOR_LAYOUT_BLUEPRINT.svg)

**Save, preview, and correct.** Each edit should update the same saved project. The creator needs autosave status, undo/redo, local history, recovery after interruption, and validation next to the block that needs fixing. Preview should exercise the draft rather than a separate mock version. These are explicit items in the continuation checklist; test evidence is what tells us whether the repo currently satisfies each one. [1]

**Review access before installing.** The plugin should ask only for the capabilities it uses. Its code is not allowed to execute because packages are declarative data. Keep plugin data isolated from the host’s Room database, alarms, identity, PIN/security, and settings. [2] [3]

## What stays separate after install

The `.bloomplugin` package contains the plugin definition and is different from the plugin's private user records. Plugin records use their own isolated local storage. The plugin-data export/import is separate from the app-wide `.scb` backup, so show users which item they are exporting or restoring. [3]

The native plugin contract currently names a single approved slot: Plugin Detail. A creator can organize their plugin’s own screens, but a “show on Today” or “add to Growth” option requires a native host slot and a reviewed host API. It should not appear as an available destination before that support exists. [5]

![Plugin test, access review, and install concept](/home/ubuntu/upload/bloomplugin-ui-sheet-03-test-install.png)

## The current model needs a parity check

The web contract has a flatter plugin document. The native Kotlin model adds route, collection, nesting, and richer builder fields. The project’s direction is one versioned contract shared by the builder, simulator, package, preview, and both runtimes. This should be a Phase 5 implementation gate: verify the current Phase 4 contract tests first, then add new features without creating two incompatible document formats. [2] [6]

## A visual interview, one decision at a time

I’ll ask one question per turn and show a small visual choice board. We can cover AI involvement, screen structure, block placement, data/forms, navigation, preview/testing, local backup/restore, accessibility, and how you want errors explained. I’ll use your choices to update the design, then mark each idea as existing, planned, or blocked so the next prompt does not promise a fake feature.

The first choice is how AI should participate. The middle option—AI suggests one reviewable edit at a time—fits the current layout and keeps you in control. That is a design recommendation, not a claim that local AI is already available.

![Visual interview question: choose how AI should help build](/home/ubuntu/upload/BLOOMPLUGIN_VISUAL_INTERVIEW_01.png)

[Editable SVG question board](/home/ubuntu/upload/BLOOMPLUGIN_VISUAL_INTERVIEW_01.svg)

## References

[1]: /home/ubuntu/upload/pasted_content.txt "User continuation prompt for Phase 4 verification and Phase 5"
[2]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/docs/CURRENT_ARCHITECTURE.md "Current architecture"
[3]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/docs/CURRENT_DATA_AND_MIGRATIONS.md "Current data and migrations"
[4]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/docs/CURRENT_KNOWN_LIMITATIONS.md "Current known limitations"
[5]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt "Native plugin schema and slot"
[6]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/src/plugins/pluginSchema.ts "Web plugin schema"

```

### Original source: `BLOOMPLUGIN_BUILDER_REVIEW.md`

- Original size: 10,816 bytes
- SHA-256: `faff74b14b60f5478d9c8ae195fcff28ed5b5976b603d63f07ca796b179c5631`

```markdown
# BloomPlugin builder: repository review and recommended setup

Keep BloomPlugin as a local, native-first creator for safe, data-only add-ons. The repository already has a useful offline runtime, validation, isolated storage, lifecycle controls, and visual editor foundations. The main design risk is that Android and web do not yet describe the same rich plugin project, even though the handoff calls for one model across the builder, simulator, package, preview, and app. [1] [2] [3] [4]

## The creator should move from idea to installed plugin in clear steps

On a phone, start with a plain-language question such as “What are you making?” Let the user choose a Journal, Daily check-in, Learning library, or an empty project. Then guide them through identity, screens and layout, optional data and behavior, preview, and install. Start with safe defaults and postpone package IDs, capability details, and advanced logic until the user needs them.

Keep a small live phone preview available while editing. On the Galaxy M31s-sized screen, put block choices in a bottom sheet, edit selected-block properties in a sheet or focused screen, and keep the main canvas single-column. Show “Saved on this device” and offer undo, redo, and restore draft. A creator should be able to complete a simple one-screen plugin without opening a flow graph.

The visual editor and outline editor must edit the same project. Dragging is a convenience, not a requirement: the outline mode needs Add child, Move up/down, Indent, Outdent, and screen/route controls so complex nesting remains possible with TalkBack, a keyboard, or limited dexterity. The handoff explicitly calls for this dual path, nesting, an immediate preview, and recoverable chunks. [1] [10]

![BloomPlugin concept sheet: guided start, template choice, and live preview](/home/ubuntu/upload/bloomplugin-ui-sheet-01-guided-start.png)

![BloomPlugin concept sheet: visual nesting and equivalent outline editing](/home/ubuntu/upload/bloomplugin-ui-sheet-02-editor-modes.png)

![BloomPlugin concept sheet: simulator, capability review, and install](/home/ubuntu/upload/bloomplugin-ui-sheet-03-test-install.png)

These are visual concepts, not screenshots or working UI. The existing Ink & Ember system is the right base: paper and ink surfaces, restrained ember for the active choice, flat tonal depth, system typography, and 44–48dp touch targets. The concepts should be tightened to the repository tokens before implementation. [10]

## Unify the project contract before adding more builder features

The TypeScript `PluginDocument` currently contains variables, a flat node list, and connections. Web nodes have order but no route or parent-child relationship. The Kotlin document includes routes and collections; its nodes also carry `parentId`, `routeId`, target-route data, and other properties. Kotlin drafts add screens, components, workflows, queries, assets, tests, and editor metadata. These differences can make a project preview successfully in one surface but lose features when it is packaged or opened in the other. [3] [4]

Make a versioned, machine-readable project contract the source of truth. It should define screens/routes, nested component identity and parentage, fields and typed values, collections, variables, connections, conditions, workflows, allowed host intents, and explicit capability requests. Keep editor-only selection and canvas state out of the portable runtime document. Generate or mechanically validate the Kotlin and TypeScript representations from that contract. Do not silently change the meaning of the existing v1 package; add an explicit schema version and migration path.

Use the same contract fixtures to test builder edits, package export/import, simulator output, web preview, and native rendering. For any feature a platform cannot run, show “not supported here” rather than previewing behavior that installation will not provide. Preserve the declarative interpreter: no embedded JavaScript, APK/DEX, WebView, arbitrary filesystem access, network access, or plugin-owned code execution. Keep execution bounded and validate package paths, hashes, sizes, and capabilities before staging. [2] [3] [4]

## Make the lifecycle local, understandable, and reversible

A useful phone workflow is:

1. **Create or resume a draft.** Start from a template or a blank project. Save locally after meaningful edits and keep a recoverable active-draft snapshot. Native code already has a recovery snapshot and a bounded undo/redo session; bring equivalent save and crash-recovery behavior to the web editor, whose toolbar currently offers an explicit Save Draft action. [5] [4] [6]
2. **Validate and simulate.** Explain errors beside the relevant block. Run a few predictable scenarios, including an empty/low-energy day, a busy day, missing capability approval, and boundary tests. The web editor already exposes four simulation presets; carry their semantics into the shared contract and native simulator. [5] [4]
3. **Review access in plain English.** Derive the minimum requested capability set from the project and explain each item before install. Storage should stay inside that plugin’s namespace. Host data and actions should remain unavailable unless a narrow, user-approved host API is explicitly requested and implemented.
4. **Stage, install, and manage.** Show compatibility, integrity, requested capabilities, and data effects before activation. Keep disable, rollback, quarantine, uninstall, and orphaned-data choices visible. Preserve the existing protected boundaries around alarms, identity, PIN/security, Room, DataStore, and the host backup system. [2] [7]
5. **Back up without cloud dependence.** Offer separate local actions for exporting the `.bloomplugin` package and exporting that plugin’s records. Show the file, schema version, record count, and restore impact before import. The current plugin-data format is separate from the host `.scb` backup, and the isolated plugin store is not automatically part of the host backup. Keep that separation unless the user explicitly enables an opt-in, documented backup policy; do not silently add plugin data to existing backups. [7] [8]

## Keep Android authoritative and make web parity explicit

Implement and verify each new runtime behavior on native Android first, as the handoff requires. The native app is pure Kotlin/Compose, while the web PWA is a useful preview and authoring surface. After native behavior passes, expose the same shared model on web. Share contract fixtures and expected render/validation results; do not promise parity because two screens look alike. [1] [2]

Begin with the current one-slot, offline runtime. Add future Home, Today, Search, Settings, or other host contributions only through declared slots and a narrow host command broker. Plugins should never write directly to host databases, alarms, security, identity, or backup files. Treat visual themes, audio, OS ringtone control, and wearable integrations as later, separately permissioned work. [2] [8]

## Build in checkpoints that can be tested and resumed

Follow the handoff’s phase discipline, but make the schema work the first product gate:

1. **Baseline and contract:** pin the reviewed commit, inventory current package fixtures and behavior, decide how the Kotlin superset maps to the shared contract, version the model, and add cross-platform fixtures.
2. **Native runtime and recovery:** validate and import/export the shared project format, preserve isolated storage, test lifecycle rollback and process-death recovery, and keep host protected-file checks green.
3. **Beginner builder:** deliver guided setup, templates, a live preview, local autosave/recovery, undo/redo, and complete outline editing.
4. **Nested projects:** add screen management, parent-child layout, fields, collections, variables, routes, conditions, and workflow editing. Pair every visual action with a non-drag operation.
5. **Testing and integration:** run shared fixtures through the builder, simulator, web preview, package round trip, and Android runner. Add new host contributions only after the base contract is stable.
6. **Release evidence:** run native unit tests, lint, APK build/signature checks, and device checks for import, process death, accessibility, larger text, dark mode, and offline use. Save a checkpoint and exact results after each bounded chunk. [1] [9]

Every chunk should record file changes, test evidence, status, blockers, and next step. Preserve the repository’s required distinction between tested work and code that merely exists on disk. [1]

## Build and APK status

The reviewed `main` commit is `973c1425926fbc826128d69727888f10478b2d11`. The repository’s Dec 9 state ledger reports 247/247 native tests passing and a signed debug APK build. The latest GitHub native workflow on Dec 10 failed at “Setup Android SDK”; tests, APK build, verification, and artifact upload were skipped. That latest workflow therefore produced no APK artifact and does not verify the current build. [11] [12]

## References

[1]: /home/ubuntu/upload/BLOOMPLUGIN_VISUAL_BUILDER_HANDOFF.html "BloomPlugin visual builder handoff"
[2]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/docs/CURRENT_ARCHITECTURE.md "Current architecture"
[3]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/src/plugins/pluginSchema.ts "Web plugin schema"
[4]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt "Native plugin schema and builder model"
[5]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/src/components/plugins/PluginsWorkspaceView.tsx "Web plugin workspace"
[6]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt "Native plugin screens"
[7]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginLifecycleAndRuntime.kt "Native plugin lifecycle and runtime"
[8]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/docs/CURRENT_DATA_AND_MIGRATIONS.md "Current data and migrations"
[9]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/docs/CURRENT_KNOWN_LIMITATIONS.md "Current known limitations"
[10]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/docs/DESIGN_TOKENS.md "Ink and Ember design tokens"
[11]: https://github.com/mobinis/Self-care-and-life-changing-v3/blob/main/AI_CURRENT_STATE.md "Repository state ledger"
[12]: https://github.com/mobinis/Self-care-and-life-changing-v3/actions/runs/48467307625 "Latest native Android CI run"

```

### Original source: `BLOOMPLUGIN_VISUAL_BUILDER_HANDOFF.html`

- Original size: 23,882 bytes
- SHA-256: `bc5df62b0287cefec7de1ba70eeb4a2b5230a148ad030657d0e95a32f627252c`

```html
<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Cairn BloomPlugin Visual Builder — Cross-Session Handoff</title>
<style>
:root{--ink:#17191c;--muted:#687078;--paper:#f7f4ee;--card:#fffdf9;--line:#ddd7ca;--ember:#b95438;--ember2:#e67b50;--sage:#547568;--blue:#507395;--yellow:#d6a541;--shadow:0 18px 45px #25201612;--radius:22px}*{box-sizing:border-box}body{margin:0;background:linear-gradient(135deg,#f8f5ef,#eef2ed);color:var(--ink);font:15px/1.55 Inter,ui-sans-serif,system-ui,-apple-system,Segoe UI,sans-serif}a{color:var(--blue)}button{font:inherit;border:0;cursor:pointer}.wrap{max-width:1240px;margin:auto;padding:24px}.hero{background:linear-gradient(120deg,#242925,#3a4b41 55%,#9c4d36);color:white;border-radius:30px;padding:42px;box-shadow:var(--shadow);position:relative;overflow:hidden}.hero:after{content:"";position:absolute;width:360px;height:360px;border:1px solid #ffffff32;border-radius:50%;right:-100px;top:-150px;box-shadow:0 0 0 30px #ffffff09,0 0 0 70px #ffffff07}.eyebrow{text-transform:uppercase;letter-spacing:.14em;font-size:12px;color:#f8c6a8;font-weight:800}.hero h1{font-size:clamp(31px,5vw,62px);line-height:1.02;max-width:850px;margin:12px 0}.hero p{max-width:790px;color:#e8eee8;font-size:18px}.pillrow{display:flex;gap:9px;flex-wrap:wrap;margin-top:24px}.pill{padding:8px 12px;border:1px solid #ffffff38;border-radius:99px;background:#ffffff12;color:#fff}.grid{display:grid;grid-template-columns:repeat(12,1fr);gap:18px;margin-top:18px}.card{background:var(--card);border:1px solid var(--line);border-radius:var(--radius);padding:24px;box-shadow:0 8px 24px #25201608}.span12{grid-column:span 12}.span8{grid-column:span 8}.span6{grid-column:span 6}.span4{grid-column:span 4}@media(max-width:900px){.span8,.span6,.span4{grid-column:span 12}.wrap{padding:12px}.hero{padding:28px 22px}}
h2{margin:0 0 12px;font-size:25px;line-height:1.15}h3{margin:20px 0 7px}p{margin:8px 0 13px}.muted{color:var(--muted)}.small{font-size:13px}.rule{height:1px;background:var(--line);margin:20px 0}.callout{border-left:5px solid var(--ember);background:#fff2eb;padding:14px 16px;border-radius:12px}.status{display:inline-flex;align-items:center;gap:7px;padding:5px 9px;border-radius:99px;font-size:12px;font-weight:800;background:#e8f1eb;color:#356352}.status.warn{background:#fff1d7;color:#886019}.status.block{background:#fde5e0;color:#9c392a}.list{padding-left:20px}.list li{margin:7px 0}.phase{border-top:1px solid var(--line);padding:18px 0}.phase:first-of-type{border-top:0}.phase strong{color:var(--ember)}
/* concept diagrams */
.concept-tabs{display:flex;gap:8px;flex-wrap:wrap;margin:12px 0 18px}.tab{padding:10px 14px;border-radius:12px;background:#eee9df;color:#4d514d}.tab.active{background:var(--ink);color:white}.concept{display:none}.concept.active{display:block}.phone{width:min(100%,380px);margin:auto;border:10px solid #272b2a;border-radius:34px;background:#edf0ea;box-shadow:0 15px 35px #151b1825;padding:12px}.phone-top{height:24px;display:flex;justify-content:space-between;font-size:11px;color:#5d665e;padding:0 5px}.phone h4{margin:8px 4px;font-size:20px}.mini-nav{display:flex;gap:6px;margin:10px 0}.mini-nav span{background:#fff;border-radius:8px;padding:6px 9px;font-size:11px}.mini-nav .sel{background:#40554a;color:#fff}.screen{background:#fffdf8;border-radius:16px;padding:12px;min-height:260px}.block{background:#f3eee5;border:2px solid #d9d1c1;border-radius:12px;padding:10px;margin:8px 0;position:relative}.block.accent{background:#fff0e7;border-color:#df8b68}.block.blue{background:#edf3f7;border-color:#9eb8ca}.block.green{background:#eaf1ec;border-color:#a9c2b0}.block .handle{position:absolute;right:8px;top:8px;color:#89908a}.dropzone{height:8px;border-radius:99px;background:#e67b5055;margin:4px 0;display:none}.dragging+.dropzone,.dropzone.show{display:block}.canvas-layout{display:grid;grid-template-columns:150px 1fr 190px;gap:12px;background:#f1eee7;padding:12px;border-radius:18px;min-height:320px}@media(max-width:700px){.canvas-layout{grid-template-columns:1fr}.palette,.inspector{display:none}}.panel{background:#fffdf9;border:1px solid var(--line);border-radius:13px;padding:12px}.panel h4{font-size:12px;text-transform:uppercase;letter-spacing:.08em;color:var(--muted);margin:0 0 10px}.palette-item{background:#eef3ed;border:1px solid #c5d6c9;padding:9px;border-radius:9px;margin:7px 0;cursor:grab}.palette-item:active{cursor:grabbing}.canvas{background:#e3e5de;border:2px dashed #a4b5a6;border-radius:13px;padding:12px}.canvas .block{background:white}.inspector label{display:block;font-size:11px;color:var(--muted);margin:8px 0 3px}.fake-input{background:#f2eee7;border:1px solid var(--line);padding:7px;border-radius:7px;font-size:12px}.outline{font-size:13px}.outline div{padding:7px 8px;border-radius:7px;margin:3px 0;background:#f1eee6}.outline .indent{margin-left:18px}.outline .active{background:#e9d6ca;border-left:3px solid var(--ember)}.nodegraph{position:relative;height:290px;background:radial-gradient(circle at 30% 30%,#ffffff 0 2px,transparent 3px) 0 0/24px 24px,#f0f1ed;border:1px solid var(--line);border-radius:16px;overflow:hidden}.wire{position:absolute;height:3px;background:#74958a;transform-origin:left center}.node{position:absolute;width:120px;padding:11px;border-radius:12px;background:#fffdf9;border:2px solid #b9c9bd;box-shadow:0 5px 14px #00000010}.node b{font-size:12px}.node small{display:block;color:var(--muted);margin-top:4px}.n1{left:7%;top:35%}.n2{left:42%;top:18%}.n3{left:42%;top:60%}.n4{right:6%;top:38%}.w1{left:24%;top:46%;width:160px;transform:rotate(-20deg)}.w2{left:24%;top:49%;width:160px;transform:rotate(22deg)}.w3{left:58%;top:43%;width:150px;transform:rotate(-3deg)}
/* interactive */
.demo-controls{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:10px}.demo-controls button,.copy{padding:9px 12px;border-radius:10px;background:var(--ink);color:white}.demo-controls button.alt{background:#e9e4da;color:var(--ink)}.demo-status{padding:10px;border-radius:10px;background:#edf3ed;color:#3d6653;font-size:13px;margin-top:10px}.drag-demo{display:grid;grid-template-columns:170px 1fr;gap:14px}.drag-palette,.drag-canvas{background:#f1eee7;border-radius:14px;padding:12px}.drag-item{padding:10px;background:white;border:1px solid var(--line);border-radius:10px;margin:8px 0;cursor:grab}.drag-item.dragging{opacity:.45}.drop-target{min-height:35px;border:2px dashed #9cb5a5;border-radius:9px;margin:8px 0;padding:7px;color:#6b7b70;text-align:center;font-size:12px}.drop-target.over{background:#e3f0e6;border-color:var(--sage);color:#356352}.saved{background:#edf3f7;border-radius:12px;padding:12px;white-space:pre-wrap;font:12px/1.5 ui-monospace,monospace;max-height:280px;overflow:auto}.checklist{display:grid;grid-template-columns:repeat(2,1fr);gap:9px}@media(max-width:650px){.checklist{grid-template-columns:1fr}}.check{padding:11px;border-radius:12px;background:#f1eee7}.check b{display:block;font-size:13px}.check span{font-size:12px;color:var(--muted)}footer{padding:30px 0;color:var(--muted);text-align:center;font-size:13px}
</style>
</head>
<body>
<div class="wrap">
<header class="hero">
  <div class="eyebrow">Cairn / BloomQuest · cross-session handoff</div>
  <h1>Build plugins like arranging a clear system, not writing an app from scratch.</h1>
  <p>This file is the visual and implementation handoff for the offline BloomPlugin platform and the full phone-first builder. It is self-contained and can be opened without internet access.</p>
  <div class="pillrow"><span class="pill">Native Android first</span><span class="pill">Offline declarative plugins</span><span class="pill">Beginner friendly</span><span class="pill">Small or deeply nested</span><span class="pill">Saved after every chunk</span></div>
</header>

<section class="grid">
<div class="card span8"><h2>What the builder must feel like</h2><p>The user should be able to choose a purpose, pick a template, arrange visible blocks, connect actions, test the result, and install it without knowing code. Every action should show an immediate phone preview.</p><div class="callout"><b>Core rule:</b> the builder is not only for small cards. It must support serious multi-screen hubs with nested layouts, data, workflows, search, history, settings, and accessibility.</div></div>
<div class="card span4"><h2>Current project anchor</h2><p class="small"><b>Repository:</b> mobinis/Self-care-and-life-changing-v3<br><b>Current main:</b> 973c142<br><b>Native:</b> <code>native/</code><br><b>App ID:</b> io.github.mobinis.cairn<br><b>Namespace:</b> com.selfcarehero.nativeapp<br><b>Version:</b> 3.5.0 / 36</p><p><span class="status">Web contract work exists</span> <span class="status warn">Native proof must be rerun</span></p></div>

<div class="card span12"><h2>Three visual concepts</h2><p class="muted">These are product directions, not separate products. The final builder should combine them.</p><div class="concept-tabs"><button class="tab active" data-tab="phone">1 · Phone-first guided builder</button><button class="tab" data-tab="canvas">2 · Canvas and nesting</button><button class="tab" data-tab="outline">3 · Outline and forms</button><button class="tab" data-tab="flow">4 · Flow logic map</button></div>
<div class="concept active" id="concept-phone"><div class="phone"><div class="phone-top"><span>9:41</span><span>Offline · 100%</span></div><h4>Build a Journal Hub</h4><div class="mini-nav"><span class="sel">Purpose</span><span>Layout</span><span>Logic</span><span>Test</span></div><div class="screen"><div class="block accent"><b>What do you want to make?</b><p class="small">A private place to write, review, and find entries.</p></div><div class="block"><b>Start with a template</b><p class="small">Journal · Daily check-in · Knowledge hub</p></div><div class="block green"><b>Next step</b><p class="small">Add your first screen</p></div></div></div><p><b>Best for beginners.</b> One clear step at a time, with a live phone preview and safe defaults.</p></div>
<div class="concept" id="concept-canvas"><div class="canvas-layout"><div class="panel palette"><h4>Blocks</h4><div class="palette-item">Title</div><div class="palette-item">Entry form</div><div class="palette-item">Record list</div><div class="palette-item">Search</div><div class="palette-item">Button</div></div><div class="canvas"><h4>Journal home · phone canvas</h4><div class="block accent">Welcome back <span class="handle">⠿</span></div><div class="dropzone show">Drop here to place inside Journal home</div><div class="block blue">New entry form <span class="handle">⠿</span><div class="block green">Mood choice <span class="handle">⠿</span></div></div><div class="block">Recent entries <span class="handle">⠿</span></div></div><div class="panel inspector"><h4>Selected item</h4><label>Title</label><div class="fake-input">New entry form</div><label>When visible</label><div class="fake-input">Always</div><label>Action</label><div class="fake-input">Save private entry</div></div></div><p><b>Best for visual thinkers.</b> Items visibly follow the finger. Drop zones explain nesting and placement.</p></div>
<div class="concept" id="concept-outline"><div class="canvas-layout"><div class="panel outline"><h4>App outline</h4><div class="active">▾ Journal Hub</div><div class="indent">▾ Home screen</div><div class="indent">↳ Welcome</div><div class="indent">↳ New entry form</div><div class="indent">↳ Recent entries</div><div class="indent">▾ Review screen</div><div class="indent">↳ Search</div><div class="indent">↳ Mood filter</div></div><div class="canvas"><h4>Non-drag editing</h4><div class="block"><b>New entry form</b><p class="small">Fields</p><div class="block green">Mood · choice · required</div><div class="block green">Body · long text · optional</div><div class="block green">Tags · multi-choice · optional</div><button class="demo-controls button">+ Add field</button></div></div><div class="panel inspector"><h4>Actions</h4><div class="fake-input">Add child</div><div class="fake-input">Indent</div><div class="fake-input">Outdent</div><div class="fake-input">Wrap in container</div><div class="fake-input">Extract component</div></div></div><p><b>Best for precision and accessibility.</b> Everything can be managed without dragging, including forms, variables, routes, and connections.</p></div>
<div class="concept" id="concept-flow"><div class="nodegraph"><div class="wire w1"></div><div class="wire w2"></div><div class="wire w3"></div><div class="node n1"><b>New entry</b><small>button tap</small></div><div class="node n2"><b>Show form</b><small>route: journal/new</small></div><div class="node n3"><b>Save record</b><small>journal_entries</small></div><div class="node n4"><b>Review list</b><small>search and filter</small></div></div><p><b>Best for behavior.</b> A future flow view can show what happens without exposing code. It must also have a list-based alternative.</p></div>
</div>

<div class="card span8"><h2>Try the drag-and-drop idea</h2><p class="muted">This tiny demonstration shows the expected interaction: drag a block from the palette into the phone structure. The real Android builder must add visible finger tracking, drop highlights, nesting, undo, and accessibility feedback.</p><div class="drag-demo"><div class="drag-palette"><b>Palette</b><div class="drag-item" draggable="true" data-label="Journal entry form">Journal entry form</div><div class="drag-item" draggable="true" data-label="Mood choice">Mood choice</div><div class="drag-item" draggable="true" data-label="Recent entries">Recent entries</div></div><div class="drag-canvas"><b>Journal home</b><div class="drop-target" data-zone="top">Drop before welcome</div><div class="drag-item" data-label="Welcome">Welcome</div><div class="drop-target" data-zone="inside">Drop inside this screen</div><div class="drag-item" data-label="Save button">Save button</div><div class="drop-target" data-zone="bottom">Drop after save button</div></div></div><div class="demo-status" id="drag-status">Pick a block and drag it to a highlighted drop zone.</div></div>
<div class="card span4"><h2>What must never happen</h2><ul class="list"><li>A pretty preview with no equivalent native behavior.</li><li>A plugin limited to one small card.</li><li>Forcing every creator to edit JSON.</li><li>Separate web and native schemas.</li><li>Plugins controlling alarms, security, identity, or host databases.</li><li>Calling native work complete without build and device evidence.</li></ul></div>

<div class="card span12"><h2>Full plugin scope</h2><p>The platform must support small additions and large nested systems. Examples include Journaling, Second Brain, Psycho-Cybernetics reflection, Feynman Recall, mind maps, Learning, Exploration, Life-System practice, courses, libraries, research collections, habit systems, dashboards, and project managers.</p><p>Host-controlled contributions may later include Home and Today cards, Quick Actions, Growth and Systems hubs, Insights, Time Blocking companion panels, Settings sections, search providers, and export formatters. Safe design extensions may include themes, fonts, animations, audio packs, ringtone selection through a host API, watch/dial catalog previews, and future wearable integration after a dedicated native contract.</p></div>

<div class="card span12"><h2>Phases and chunks</h2><p>Each chunk must be small enough to finish, test, document, and save during one session. Never move to the next chunk while silently leaving the current one half done.</p>
<div class="phase"><h3>Phase 0 · workspace truth</h3><p><strong>Chunks:</strong> repository comparison; source inventory; native/web/build-tool status; protected-hash check; gap table; checkpoint.</p></div>
<div class="phase"><h3>Phase 1 · one shared contract</h3><p><strong>Chunks:</strong> IDs and versions; manifest and package layout; target slots; deny-by-default capabilities; node and value types; integrity; sample-package conversion; web/native parity tests.</p></div>
<div class="phase"><h3>Phase 2 · safe native runtime</h3><p><strong>Chunks:</strong> package validator; isolated storage; interpreter limits; lifecycle; migration; rollback; quarantine; uninstall and orphan-data handling; native tests.</p></div>
<div class="phase"><h3>Phase 3 · beginner builder foundation</h3><p><strong>Chunks:</strong> guided setup; templates; phone preview; palette; plain-language labels; autosave; undo/redo; draft recovery; accessibility.</p></div>
<div class="phase"><h3>Phase 4 · real editing</h3><p><strong>Chunks:</strong> visible drag feedback; palette-to-canvas drag; nesting; drop targets; outline editor; form field editor; variables; routes; conditions; connections; reusable components.</p></div>
<div class="phase"><h3>Phase 5 · large multi-screen plugins</h3><p><strong>Chunks:</strong> screen manager; nested layouts; navigation; collections and records; search and links; timers; workflows; settings; history; imports and exports; simulator.</p></div>
<div class="phase"><h3>Phase 6 · host contributions</h3><p><strong>Chunks:</strong> slot contracts; redacted projections; command broker; Home/Today; Quick Actions; Growth/Systems; Insights; Time Blocking; Settings; Search; Export.</p></div>
<div class="phase"><h3>Phase 7 · appearance and media</h3><p><strong>Chunks:</strong> theme packs/editor; fonts/editor; animation presets/editor; audio packs; host ringtone API; watch/dial previews; wearable contract decision.</p></div>
<div class="phase"><h3>Phase 8 · parity and release</h3><p><strong>Chunks:</strong> web/native parity; accessibility; offline and process-death recovery; native build; APK identity and hash; device; TalkBack; large text; dark mode; reduced motion; Fresh-AI round trip.</p></div>
</div>

<div class="card span6"><h2>Save after every chunk</h2><div class="checklist"><div class="check"><b>Current state</b><span>Phase, chunk, status, exact stopping point.</span></div><div class="check"><b>Change ledger</b><span>Every changed, added, moved, and removed file.</span></div><div class="check"><b>Session log</b><span>Dated commands, results, failures, decisions.</span></div><div class="check"><b>Phase report</b><span>Completed, partial, blocked, deferred, unknown.</span></div><div class="check"><b>Checkpoint</b><span>Git commit or exact workspace snapshot.</span></div><div class="check"><b>Continuation prompt</b><span>Copy-paste instructions for another AI.</span></div></div></div>
<div class="card span6"><h2>Required status words</h2><p><span class="status">COMPLETE</span> tested and evidenced</p><p><span class="status warn">COMPLETE_ON_DISK</span> source exists but verification is missing</p><p><span class="status block">BLOCKED</span> a tool, decision, or environment stops verification</p><p class="small muted">Also use PARTIAL, UNVERIFIED, NOT_RUN, UNKNOWN, NEEDS_DECISION, DEFERRED, and FAIL. Never hide an unfinished item.</p></div>

<div class="card span12"><h2>Protected boundaries</h2><p>Do not break or replace alarms, AlarmManager, Direct Boot, boot and time receivers, ringing and full-screen services, notification channels, watchdogs, diagnostics, PIN security, application ID, namespace, signing identity, Room, DataStore, migrations, backup/import, or current native behavior. Plugins must not create a second scheduling, alarm, security, identity, or persistence system.</p><div class="callout"><b>Native-first rule:</b> implement the real native Android behavior first. Update the web preview only after the equivalent native behavior exists, or clearly label the preview feature unavailable.</div></div>

<div class="card span12"><h2>Continuation prompt for the next Manus session</h2><p class="muted">Use this after syncing the repository and this HTML file.</p><button class="copy" id="copyPrompt">Copy continuation prompt</button><div class="saved" id="promptText">Continue Cairn / BloomQuest from the latest saved checkpoint. Read this entire HTML handoff before editing. Read the current-state file, change ledger, latest session log, phase report, and continuation prompt in the repository. Verify the current Git branch, commit, workspace path, and whether local changes are synchronized with GitHub.

Resume at the exact saved phase and chunk. Do not repeat completed work unless verification proves it is missing or broken. Do not start a later phase early.

For the current chunk: inspect first, make only the planned changes, preserve the existing app, and protect alarms, AlarmManager, Direct Boot, receivers, ringing services, notification channels, watchdogs, diagnostics, PIN security, identity, signing, Room/DataStore, migrations, backup/import, and current native behavior.

The plugin platform must support ordinary non-coders through guided setup, templates, plain-English labels, phone previews, real drag feedback, palette-to-canvas placement, nesting, and a complete outline/list/form alternative. It must support both small plugins and large multi-screen nested hubs. The builder, simulator, web preview, exported package, imported package, and native Android app must share one authoritative model.

After this chunk, save all source changes and update the current-state record, change ledger, dated session log, phase report, checkpoint identifier, test evidence, known blockers, and next-session continuation prompt. Report exact files changed and exact test results. Use COMPLETE, COMPLETE_ON_DISK, PARTIAL, BLOCKED, UNVERIFIED, NOT_RUN, UNKNOWN, NEEDS_DECISION, DEFERRED, or FAIL. Never call native work COMPLETE without native build and runtime evidence.

Stop only after saving a recoverable checkpoint.</div></div>
</section>
<footer>Standalone offline handoff · no external libraries · no network required · intended to travel with the repository between Manus sessions.</footer>
</div>
<script>
(function(){
  const tabs=[...document.querySelectorAll('.tab')];
  tabs.forEach(t=>t.addEventListener('click',()=>{tabs.forEach(x=>x.classList.remove('active'));document.querySelectorAll('.concept').forEach(x=>x.classList.remove('active'));t.classList.add('active');document.getElementById('concept-'+t.dataset.tab).classList.add('active')}));
  let dragged=null;
  const status=document.getElementById('drag-status');
  document.querySelectorAll('.drag-item[draggable="true"]').forEach(item=>{
    item.addEventListener('dragstart',e=>{dragged=item;e.dataTransfer.setData('text/plain',item.dataset.label);item.classList.add('dragging');status.textContent='Move the block to a highlighted location. The real builder must also support nesting.'});
    item.addEventListener('dragend',()=>{item.classList.remove('dragging');dragged=null});
  });
  document.querySelectorAll('.drop-target').forEach(zone=>{
    zone.addEventListener('dragover',e=>{e.preventDefault();zone.classList.add('over')});
    zone.addEventListener('dragleave',()=>zone.classList.remove('over'));
    zone.addEventListener('drop',e=>{e.preventDefault();zone.classList.remove('over');if(!dragged)return;const clone=document.createElement('div');clone.className='drag-item';clone.textContent=dragged.dataset.label;clone.dataset.label=dragged.dataset.label;clone.draggable=true;zone.replaceWith(clone);status.textContent='Placed “'+dragged.dataset.label+'”. In the real builder this action must be undoable, saved, and announced accessibly.';dragged=null});
  });
  document.getElementById('copyPrompt').addEventListener('click',async()=>{const text=document.getElementById('promptText').textContent;try{await navigator.clipboard.writeText(text);document.getElementById('copyPrompt').textContent='Copied';setTimeout(()=>document.getElementById('copyPrompt').textContent='Copy continuation prompt',1600)}catch(e){alert('Select and copy the prompt manually.')}});
})();
</script>
</body>
</html>

```

### Original source: `BLOOMPLUGIN_EDITOR_LAYOUT_BLUEPRINT.svg`

- Original size: 11,120 bytes
- SHA-256: `6a9755f45e7051cb5448457179f0c9943d58917a7beacd609d1d702726db7b91`

```svg
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1600 1200" role="img" aria-labelledby="title desc">
  <title id="title">BloomPlugin Studio editor layout blueprint</title>
  <desc id="desc">Editable 4:3 vector blueprint of a phone-first plugin editor. The left phone shows a visual canvas and selected-block properties. The center phone shows the equivalent nested outline and reorder controls. A separate right-side panel shows context-assisted AI draft editing inside the plugin's own screen.</desc>
  <defs>
    <style>
      .paper{fill:#F7F4EE}.ink{fill:#17191C}.muted{fill:#687078}.line{stroke:#D9D4CB;stroke-width:1.5}.ember{fill:#B95438}.ember-stroke{stroke:#B95438;stroke-width:2}.surface{fill:#FFFDF9}.sunken{fill:#F1EEE7}.soft{fill:#F8EAE3}.phone{fill:#242725;stroke:#17191C;stroke-width:3}.screen{fill:#F7F4EE}.body{font-family:Inter,Arial,sans-serif}.display{font-family:Georgia,'Times New Roman',serif}.tiny{font-size:12px}.small{font-size:14px}.label{font-size:16px}.h2{font-size:22px;font-weight:600}.title{font-size:48px;font-weight:600}.hair{stroke:#CFC9BE;stroke-width:1}
    </style>
  </defs>
  <rect class="paper" width="1600" height="1200"/>

  <g id="board-header" class="body">
    <text x="64" y="80" class="display ink title">BloomPlugin Studio</text>
    <text x="70" y="118" class="ink small" letter-spacing="4">EDITOR LAYOUT BLUEPRINT</text>
    <text x="70" y="151" class="muted small">One project · two equivalent editing modes · local draft workflow</text>
    <text x="1000" y="76" class="display ink h2">Two ways to edit. Same design.</text>
    <text x="1000" y="108" class="muted small">Visual mode: arrange blocks and preview.</text>
    <text x="1000" y="132" class="muted small">Outline mode: structure, move, nest, and edit.</text>
    <text x="1000" y="156" class="muted small">AI suggestion: preview before applying.</text>
    <line x1="64" y1="174" x2="1536" y2="174" class="hair"/>
  </g>

  <g id="visual-editor-phone" class="body">
    <text x="92" y="202" class="muted tiny" letter-spacing="2">SCREEN A · VISUAL MODE</text>
    <rect x="82" y="216" width="566" height="858" rx="48" class="phone"/>
    <rect x="100" y="234" width="530" height="822" rx="34" class="screen"/>
    <rect x="301" y="241" width="122" height="19" rx="10" class="phone"/>
    <text x="126" y="270" class="ink tiny">9:15</text>
    <text x="540" y="270" class="ink tiny">● 100%</text>
    <text x="126" y="310" class="ink h2">☰  Journal hub</text>
    <rect x="510" y="284" width="88" height="32" rx="16" class="ink"/>
    <text x="526" y="305" fill="#FFFFFF" class="tiny">Saved</text>
    <line x1="100" y1="326" x2="630" y2="326" class="hair"/>

    <g id="editor-mode-toggle">
      <rect x="154" y="340" width="376" height="46" rx="23" class="sunken" stroke="#D9D4CB"/>
      <rect x="160" y="345" width="182" height="36" rx="18" class="ink"/>
      <text x="202" y="369" fill="#FFFFFF" class="small">✎  Design</text>
      <text x="365" y="369" class="muted small">▱  Outline view</text>
    </g>

    <g id="live-plugin-canvas">
      <rect x="126" y="402" width="416" height="368" rx="20" class="surface ember-stroke"/>
      <rect x="142" y="418" width="384" height="84" rx="14" class="sunken"/>
      <rect x="158" y="434" width="48" height="48" rx="8" fill="#DED8CE"/>
      <path d="M162 471 L176 452 L188 464 L198 446 L204 471Z" fill="#9A9B94"/>
      <text x="220" y="449" class="ink label">Welcome</text>
      <text x="220" y="473" class="ink label">to your Journal</text>
      <text x="158" y="493" class="muted tiny">A quiet space to reflect and grow.</text>

      <rect x="148" y="518" width="372" height="204" rx="16" class="surface ember-stroke"/>
      <text x="168" y="546" class="ink label">New entry form</text>
      <rect x="166" y="558" width="336" height="38" rx="8" class="surface" stroke="#D9D4CB"/>
      <text x="180" y="583" class="muted small">What’s on your mind?</text>
      <rect x="166" y="606" width="336" height="92" rx="12" class="sunken"/>
      <text x="182" y="632" class="ink small">Mood choice</text>
      <text x="182" y="659" class="ember label">☻  ☻  ☻  ☻</text>
      <text x="182" y="682" class="muted tiny">How are you feeling?</text>
      <rect x="166" y="704" width="336" height="1" class="ember"/>
      <text x="217" y="750" class="ember tiny">Drop inside New entry form</text>

      <rect x="142" y="784" width="384" height="65" rx="12" class="surface" stroke="#D9D4CB"/>
      <text x="160" y="811" class="ink label">Recent entries</text>
      <text x="160" y="834" class="muted tiny">Morning thoughts   ›</text>
      <rect x="540" y="416" width="56" height="168" rx="14" class="surface" stroke="#D9D4CB"/>
      <text x="559" y="449" class="ink h2">↶</text>
      <text x="559" y="487" class="ink h2">☆</text>
      <text x="559" y="527" class="ink h2">✎</text>
      <text x="559" y="566" class="ink h2">◉</text>
    </g>

    <g id="selected-block-properties">
      <rect x="108" y="865" width="514" height="176" rx="24" class="surface" stroke="#D9D4CB"/>
      <text x="132" y="897" class="ink h2">Selected block</text>
      <text x="574" y="897" class="muted h2">×</text>
      <line x1="108" y1="911" x2="622" y2="911" class="hair"/>
      <text x="132" y="941" class="muted small">Label</text>
      <rect x="222" y="922" width="366" height="34" rx="8" class="surface" stroke="#D9D4CB"/>
      <text x="238" y="945" class="ink small">New entry form</text>
      <text x="132" y="982" class="muted small">Visibility</text>
      <rect x="222" y="963" width="366" height="34" rx="8" class="surface" stroke="#D9D4CB"/>
      <text x="238" y="986" class="ink small">Visible  ▾</text>
      <text x="132" y="1023" class="muted small">Action</text>
      <rect x="222" y="1004" width="366" height="30" rx="8" class="surface" stroke="#D9D4CB"/>
      <text x="238" y="1025" class="ink small">Open form  ▾</text>
    </g>
  </g>

  <g id="outline-editor-phone" class="body">
    <text x="700" y="202" class="muted tiny" letter-spacing="2">SCREEN B · OUTLINE MODE</text>
    <rect x="690" y="216" width="500" height="858" rx="48" class="phone"/>
    <rect x="708" y="234" width="464" height="822" rx="34" class="screen"/>
    <rect x="879" y="241" width="122" height="19" rx="10" class="phone"/>
    <text x="734" y="270" class="ink tiny">9:15</text>
    <text x="1080" y="270" class="ink tiny">● 100%</text>
    <text x="734" y="310" class="ink h2">☰  Journal hub</text>
    <rect x="1058" y="284" width="90" height="32" rx="16" class="ink"/>
    <text x="1075" y="305" fill="#FFFFFF" class="tiny">Saved</text>
    <line x1="708" y1="326" x2="1172" y2="326" class="hair"/>

    <g id="outline-preview-toggle">
      <rect x="752" y="340" width="376" height="46" rx="23" class="sunken" stroke="#D9D4CB"/>
      <rect x="758" y="345" width="182" height="36" rx="18" class="ink"/>
      <text x="802" y="369" fill="#FFFFFF" class="small">☷  Structure</text>
      <text x="963" y="369" class="muted small">▣  Preview</text>
    </g>

    <g id="outline-operations">
      <rect x="724" y="402" width="432" height="70" rx="14" class="surface" stroke="#D9D4CB"/>
      <rect x="734" y="414" width="104" height="44" rx="10" class="ember"/>
      <text x="752" y="441" fill="#FFFFFF" class="tiny">Add child</text>
      <text x="850" y="432" class="ink tiny">↑</text><text x="838" y="451" class="muted tiny">Move up</text>
      <text x="929" y="432" class="ink tiny">↓</text><text x="910" y="451" class="muted tiny">Move down</text>
      <text x="1015" y="432" class="ink tiny">↳</text><text x="1000" y="451" class="muted tiny">Indent</text>
      <text x="1090" y="432" class="ink tiny">↰</text><text x="1070" y="451" class="muted tiny">Outdent</text>
    </g>

    <g id="nested-outline-tree">
      <rect x="724" y="488" width="432" height="438" rx="16" class="surface" stroke="#D9D4CB"/>
      <rect x="740" y="506" width="400" height="50" rx="10" class="sunken"/>
      <text x="758" y="538" class="ink label">▧  Home screen</text>
      <rect x="740" y="570" width="400" height="52" rx="10" class="ember"/>
      <text x="758" y="603" fill="#FFFFFF" class="label">⌄  ▤  Welcome</text>
      <text x="782" y="653" class="ink small">⌄  New entry form</text>
      <rect x="804" y="668" width="320" height="42" rx="8" class="sunken"/>
      <text x="822" y="695" class="ink small">▤  Mood choice</text>
      <line x1="758" y1="730" x2="1124" y2="730" class="hair"/>
      <text x="758" y="759" class="ink small">⌄  ▤  Recent entries</text>
      <line x1="758" y1="779" x2="1124" y2="779" class="hair"/>
      <text x="758" y="811" class="ink small">⌄  ▤  Review screen</text>
      <line x1="758" y1="831" x2="1124" y2="831" class="hair"/>
      <text x="758" y="864" class="ink small">⌄  ⚲  Search</text>
      <text x="740" y="955" class="muted tiny">Same project tree as Visual mode</text>
    </g>
  </g>

  <g id="ai-context-assistant" class="body">
    <text x="1242" y="202" class="muted tiny" letter-spacing="2">ASSISTED EDIT · CONCEPT</text>
    <rect x="1234" y="216" width="300" height="510" rx="34" class="phone"/>
    <rect x="1248" y="230" width="272" height="482" rx="24" class="screen"/>
    <rect x="1320" y="237" width="128" height="14" rx="8" class="phone"/>
    <text x="1264" y="276" class="ink tiny">9:15</text>
    <rect x="1260" y="292" width="248" height="400" rx="18" class="ink"/>
    <text x="1280" y="329" fill="#FFFFFF" class="label" font-weight="600">AI design assistant</text>
    <text x="1280" y="361" fill="#E8E4DE" class="tiny">▤  Plugin context loaded</text>
    <rect x="1278" y="380" width="212" height="92" rx="12" fill="#343633" stroke="#545650"/>
    <text x="1292" y="407" fill="#F7F4EE" class="tiny">Move Mood choice above</text>
    <text x="1292" y="430" fill="#F7F4EE" class="tiny">Recent entries</text>
    <text x="1280" y="505" fill="#E8E4DE" class="tiny">Place in: Home screen  ▾</text>
    <rect x="1278" y="528" width="212" height="48" rx="12" class="ember"/>
    <text x="1326" y="558" fill="#FFFFFF" class="small">Preview draft</text>
    <text x="1280" y="615" fill="#D8D2C9" class="tiny">Review before applying</text>
    <text x="1240" y="760" class="ink h2">User stays in control</text>
    <text x="1240" y="790" class="muted small">Describe a change in plain language.</text>
    <text x="1240" y="816" class="muted small">Preview, accept, reject, or undo.</text>
    <text x="1240" y="842" class="muted small">Placement is inside the plugin screen.</text>
  </g>

  <g id="implementation-notes" class="body">
    <line x1="64" y1="1100" x2="1536" y2="1100" class="hair"/>
    <text x="70" y="1135" class="ink small" font-weight="600">IMPLEMENTATION RULE</text>
    <text x="260" y="1135" class="muted small">One shared document tree drives canvas, outline, preview, package, and runtime.</text>
    <text x="70" y="1167" class="muted tiny">The AI panel is a design concept. Do not imply local AI inference exists until an offline model is selected and verified.</text>
  </g>
</svg>

```

### Original source: `BLOOMPLUGIN_VISUAL_INTERVIEW_01.svg`

- Original size: 5,183 bytes
- SHA-256: `40689721f5dd8dfbc984e0983cf016c4bda25ffab024496ad1efdcdec9e18ed8`

```svg
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1440 850" role="img" aria-labelledby="t d">
<title id="t">Choose how AI should help build a BloomPlugin</title>
<desc id="d">Three visual options: ask AI to draft the whole plugin, ask AI to make one reviewable change at a time, or build manually with AI optional.</desc>
<defs><style>
.bg{fill:#F6F5F2}.card{fill:#FFFFFF;stroke:#D8D5CE;stroke-width:2}.ink{fill:#17191C}.muted{fill:#625F59}.ember{fill:#E4572E}.light{fill:#FBE9E3}.soft{fill:#EFEDE8}.green{fill:#E9F0EA}.line{stroke:#B9B5AD;stroke-width:3;fill:none;stroke-linecap:round;stroke-linejoin:round}.txt{font-family:Inter,Arial,sans-serif}.head{font-size:42px;font-weight:700}.title{font-size:26px;font-weight:700}.body{font-size:20px}.small{font-size:16px}.step{font-size:17px;font-weight:600}
</style></defs>
<rect class="bg" width="1440" height="850"/>
<text x="60" y="75" class="txt ink head">How should AI help you build?</text>
<text x="62" y="116" class="txt muted body">Pick the workflow that feels easiest to control. We can refine the details next.</text>

<!-- Option A -->
<g id="option-a" class="txt">
<rect x="52" y="160" width="424" height="580" rx="28" class="card"/>
<circle cx="91" cy="207" r="23" class="ink"/><text x="83" y="215" fill="#fff" font-size="22" font-weight="700">A</text>
<text x="130" y="214" class="ink title">Create the whole draft</text>
<text x="82" y="260" class="muted body">You describe the plugin. AI proposes</text><text x="82" y="287" class="muted body">screens, blocks, data, and behavior.</text>
<rect x="86" y="326" width="352" height="62" rx="15" class="soft"/>
<text x="105" y="364" class="ink step">“Make a private journal hub”</text>
<path d="M262 393 L262 424" class="line"/><path d="M252 414 L262 424 L272 414" class="line"/>
<rect x="86" y="434" width="352" height="62" rx="15" class="light"/>
<text x="135" y="472" class="ink step">AI drafts the full plugin</text>
<path d="M262 501 L262 532" class="line"/><path d="M252 522 L262 532 L272 522" class="line"/>
<rect x="86" y="542" width="352" height="62" rx="15" class="green"/>
<text x="135" y="580" class="ink step">You inspect and edit it</text>
<text x="82" y="646" class="muted small">Fast start. Needs a verified offline model.</text>
<text x="82" y="677" class="muted small">No model is selected in the project today.</text>
</g>

<!-- Option B -->
<g id="option-b" class="txt">
<rect x="508" y="160" width="424" height="580" rx="28" class="card" stroke="#E4572E" stroke-width="4"/>
<circle cx="547" cy="207" r="23" class="ember"/><text x="539" y="215" fill="#fff" font-size="22" font-weight="700">B</text>
<text x="586" y="214" class="ink title">Ask for one change</text>
<text x="538" y="260" class="muted body">You ask for a focused edit to the</text><text x="538" y="287" class="muted body">plugin you are already building.</text>
<rect x="542" y="326" width="352" height="62" rx="15" class="soft"/>
<text x="570" y="364" class="ink step">“Move Mood above Recent entries”</text>
<path d="M718 393 L718 424" class="line"/><path d="M708 414 L718 424 L728 414" class="line"/>
<rect x="542" y="434" width="352" height="62" rx="15" class="light"/>
<text x="595" y="472" class="ink step">Preview the proposed change</text>
<path d="M718 501 L718 532" class="line"/><path d="M708 522 L718 532 L728 522" class="line"/>
<rect x="542" y="542" width="352" height="62" rx="15" class="green"/>
<text x="588" y="580" class="ink step">Accept · reject · undo</text>
<text x="538" y="646" class="muted small">Small, reviewable edits. Your layout stays yours.</text>
<text x="538" y="677" class="ember small" font-weight="700">Recommended starting workflow</text>
</g>

<!-- Option C -->
<g id="option-c" class="txt">
<rect x="964" y="160" width="424" height="580" rx="28" class="card"/>
<circle cx="1003" cy="207" r="23" class="ink"/><text x="995" y="215" fill="#fff" font-size="22" font-weight="700">C</text>
<text x="1042" y="214" class="ink title">Build it yourself</text>
<text x="994" y="260" class="muted body">Choose a template or blank screen.</text><text x="994" y="287" class="muted body">Place and edit each block yourself.</text>
<rect x="998" y="326" width="352" height="62" rx="15" class="soft"/>
<text x="1086" y="364" class="ink step">Choose a screen</text>
<path d="M1174 393 L1174 424" class="line"/><path d="M1164 414 L1174 424 L1184 414" class="line"/>
<rect x="998" y="434" width="352" height="62" rx="15" class="light"/>
<text x="1070" y="472" class="ink step">Drag or use outline controls</text>
<path d="M1174 501 L1174 532" class="line"/><path d="M1164 522 L1174 532 L1184 522" class="line"/>
<rect x="998" y="542" width="352" height="62" rx="15" class="green"/>
<text x="1088" y="580" class="ink step">Preview as you go</text>
<text x="994" y="646" class="muted small">Most direct control. Works without AI.</text>
<text x="994" y="677" class="muted small">AI suggestions can be added later.</text>
</g>

<rect x="52" y="770" width="1336" height="52" rx="16" class="ink"/>
<text x="85" y="803" fill="#fff" class="txt body">All options: same project model · visual + outline editing · local saves · preview before install</text>
</svg>

```

### Original source: `BLOOMPLUGIN_CREATOR_WORKFLOW.mmd`

- Original size: 1,926 bytes
- SHA-256: `ea4d28d5958c66e39ca021f3e26ff083efc485ae4fe738a8aaceb1933bd52cd3`

```mermaid
flowchart TB
    A["1 · Choose a goal<br/>Journal · learning hub · daily check-in"] --> B{"How do you start?"}
    B -->|Template or blank| C["2 · Create a local draft"]
    B -->|Describe it to AI| AI["AI proposal from plugin context<br/>Target concept only: local inference is not available yet"]
    AI --> C
    C --> M["One shared plugin project<br/>screens/routes · nested blocks · forms · data · rules"]
    M --> V["Visual mode<br/>phone canvas · drag · before/inside/after"]
    M --> O["Outline mode<br/>tree · add child · move · indent/outdent"]
    V --> S["Same model · same content"]
    O --> S
    S --> D["3 · Save locally<br/>autosave · undo/redo · history · recovery"]
    D --> T["4 · Preview and simulate<br/>empty day · busy day · denied access · limits"]
    T --> Q{"Validation passes?"}
    Q -->|No: show issue by block| S
    Q -->|Yes| R["5 · Review access and placement<br/>minimum capabilities · data effects"]
    R --> P["6 · Export or stage package<br/>.bloomplugin"]
    P --> I["7 · Install and run<br/>current native host slot: Plugin Detail"]
    I --> U["Plugin records stay in isolated local storage"]
    U --> E["Export plugin data separately<br/>preview before restore"]
    E --> U
    N["Host app placement such as Today or Growth<br/>requires a separately implemented and approved host slot"] -.-> R
    X["Never: plugin code execution, network, direct Room/alarms/security access"] -.-> T

    classDef step fill:#fffdf9,stroke:#9b958a,color:#17191c,stroke-width:1.5px;
    classDef choice fill:#f1eee7,stroke:#b95438,color:#17191c,stroke-width:2px;
    classDef ai fill:#f8eae3,stroke:#b95438,color:#17191c,stroke-width:2px,stroke-dasharray:5 4;
    classDef boundary fill:#f7f4ee,stroke:#687078,color:#444,stroke-width:1.2px,stroke-dasharray:4 4;
    class A,C,M,V,O,S,D,T,R,P,I,U,E step;
    class B,Q choice;
    class AI ai;
    class N,X boundary;

```

### Original source: `BLOOMPLUGIN_AI_HUB_AGENT_WORKFLOW.mmd`

- Original size: 3,659 bytes
- SHA-256: `7267857d9ddcc82cc8adbed403249e87f36b3139643920e3aa6c19d3bd4cf947`

```mermaid
flowchart TB
    U["YOU · Ask for an in-app action or a new feature"] --> H["TARGET DESIGN · Cloud AI Hub<br/>choose provider · account · model · task permissions"]
    H --> CAP{"Model supports tool calling<br/>and structured output?"}
    CAP -->|No| NO["Agent tools unavailable for this model<br/>choose a compatible model"] --> H
    CAP -->|Yes| AD["Provider adapter"]
    AD --> M["Cloud model provider<br/>Gemini · OpenAI API · Qwen · DeepSeek · MiniMax · others<br/>only compatible integrations; free access varies"]
    S["Local session state<br/>visible chat · approved context · actions/results · project draft"] --> AG["Agent / harness<br/>understands request · selects a permitted Cairn tool · checks result"]
    M -->|answer or tool request| AG
    AG -->|selected context + task| AD
    SW["Switch provider/account/model mid-chat<br/>save first; finish/cancel active action"] --> S
    S --> RES["Resume with visible chat, app state, drafts,<br/>tool results and a fresh hand-off summary"] --> AD

    AG --> G["Cairn tool gateway<br/>supported app APIs · validated arguments · user permissions"]
    G --> Q{"What did you ask for?"}
    Q -->|Use a feature already in Cairn| A["IN-APP ACTIONS<br/>create/edit goals and roadmaps · draft/rewrite selected journal text<br/>create/change/cancel reminders through Cairn's reminder service"]
    Q -->|Add a plugin-sized feature| P["PLUGIN WORKSHOP<br/>create/edit declarative plugin using supported schema and host APIs"]
    A --> REVIEW["Show exactly what will change or what text leaves device<br/>preview · confirm · apply via Cairn · save history/undo"]
    REVIEW --> LOG["Record action + result in the local session<br/>show success, failure, or a recovery option"]
    P --> TEST["Validate schema/security/capabilities<br/>run independent plugin tests and preview"]
    TEST --> POK{"Passes and fits supported host APIs?"}
    POK -->|Yes| INST["Show plugin diff and access request<br/>install only with your approval"] --> LOG
    POK -->|No; needs a new core capability| LIMIT["Explain the missing app capability<br/>do not edit the source repository or pretend a plugin can add it"]
    LOG --> AG

    PRIV["Cloud prompts leave the device: show and redact context first.<br/>Private journal entries are not read/sent unless you select them for this task."] -.-> AD
    KEY["Provider credentials remain in secure device storage; never send keys/tokens in prompts."] -.-> H
    SAFE["Plugins never directly access host database, alarms, security, or arbitrary device controls.<br/>Cairn exposes only narrow, approved tools such as its reminder service."] -.-> G
    REV["Journal rewrites preserve the original and show a diff.<br/>Goal/roadmap edits keep history. Reminders show exact date/time/time zone before setting."] -.-> REVIEW
    CONT["Switching keeps visible conversation, app changes, drafts and tool results.<br/>Hidden model reasoning does not transfer; the new model gets a fresh summary."] -.-> SW
    NOTREPO["This is in-app operation, not repository/source-code engineering."] -.-> G

    classDef core fill:#f4f1e9,stroke:#777268,color:#17191c,stroke-width:1.5px;
    classDef cloud fill:#fbe9e3,stroke:#b95438,color:#17191c,stroke-width:2px;
    classDef safe fill:#eaf0eb,stroke:#547568,color:#17191c,stroke-width:2px;
    classDef decision fill:#fff4d9,stroke:#ad812e,color:#17191c,stroke-width:1.5px;
    classDef note fill:#fff,stroke:#888,color:#454545,stroke-dasharray:4 4;
    class U,H,AD,AG,S,SW,RES,G,A,P,REVIEW,LOG,TEST,INST,LIMIT core;
    class M cloud;
    class CAP,NO,Q,POK decision;
    class PRIV,KEY,SAFE,REV,CONT,NOTREPO note;

```

### Original source: `BLOOMPLUGIN_IN_APP_ACTIONS.mmd`

- Original size: 2,394 bytes
- SHA-256: `1a84d0c626e23ab2678e83712f041b025c5481f782d727415ebe91bcbce871f9`

```mermaid
flowchart TB
    U["You ask: create a goal · make a roadmap · rewrite an entry · set a reminder"] --> ROUTE{"Which Cairn action?"}

    ROUTE --> GOAL["GOALS / ROADMAPS<br/>Draft title, steps, dates, and links"]
    GOAL --> GP["Preview the exact additions or edits"]
    GP --> GC{"Your setting for this action?"}
    GC -->|Confirm or configured autonomy| GA["Apply through Cairn's goal/roadmap API"]
    GC -->|Edit or cancel| U

    ROUTE --> JOURNAL["JOURNAL REWRITE<br/>Use only the entry you explicitly select"]
    JOURNAL --> CLOUD{"Send selected text to cloud AI?"}
    CLOUD -->|No| LOCAL["Keep draft local; use non-AI edit tools or cancel"]
    CLOUD -->|Yes, after disclosure| DRAFT["AI returns a proposed rewrite"]
    DRAFT --> DIFF["Show original vs rewrite<br/>original remains unchanged"]
    DIFF --> JC{"Approve this version?"}
    JC -->|Yes| JSAVE["Save as a new version<br/>restore the original any time"]
    JC -->|No / edit| JOURNAL

    ROUTE --> REM["REMINDER<br/>Prepare title, date, exact time, and time zone"]
    REM --> RC{"You confirm the exact reminder?"}
    RC -->|Yes| RSET["Cairn reminder service schedules it<br/>show active status; allow edit/cancel"]
    RC -->|No / edit| REM

    GA --> RESULT["Log the tool action and result locally<br/>show failure honestly · offer undo/history"]
    JSAVE --> RESULT
    RSET --> RESULT
    LOCAL --> RESULT

    BOUND["The agent uses Cairn's narrow app tools, not direct database or alarm access.<br/>Reminder scheduling stays in Cairn; plugins do not access alarms directly."] -.-> ROUTE
    PERM["You control scopes: read selected context · prepare drafts · apply approved actions.<br/>Autonomy is opt-in and limited to actions you configure."] -.-> GC
    PRIV["Cloud means selected text leaves the device. Show it before sending;<br/>never read or upload all journal entries by default."] -.-> CLOUD

    classDef action fill:#f4f1e9,stroke:#777268,color:#17191c,stroke-width:1.5px;
    classDef safe fill:#eaf0eb,stroke:#547568,color:#17191c,stroke-width:2px;
    classDef choice fill:#fff4d9,stroke:#ad812e,color:#17191c,stroke-width:1.5px;
    classDef note fill:#fff,stroke:#888,color:#454545,stroke-dasharray:4 4;
    class U,GOAL,GP,GA,JOURNAL,LOCAL,DRAFT,DIFF,JSAVE,REM,RSET,RESULT action;
    class JSAVE,RSET,RESULT safe;
    class ROUTE,GC,CLOUD,JC,RC choice;
    class BOUND,PERM,PRIV note;

```

### Original source: `BLOOMPLUGIN_AI_WORKFLOW_CHOICES.mmd`

- Original size: 1,866 bytes
- SHA-256: `3db9b31902a194973591cfb83973108bc8d415f03d946cf433fb03acdef3f644`

```mermaid
flowchart TB
    subgraph A["A · AI inside BloomPlugin Studio · future option"]
      A1["Describe goal in Cairn"] --> A2["On-device model proposes a draft"] --> A3["Validate against allowed plugin schema"]
    end
    subgraph B["B · Export context to a separate AI · can be built first"]
      B1["Cairn creates a versioned context bundle"] --> B2["You open it in a local AI tool or, only if you choose, a cloud AI"] --> B3["AI returns a data-only plugin draft"] --> B4["You import the draft back into Cairn"]
    end
    subgraph C["C · Visual builder without AI · works offline"]
      C1["Choose template or blank"] --> C2["Arrange blocks, screens, forms, and rules"]
    end
    A3 --> D["One strict validator checks schema, IDs, capabilities, limits, and compatibility"]
    B4 --> D
    C2 --> D
    D --> E["You review the draft in Visual + Outline modes"] --> F["Preview scenarios and fix issues"] --> G["Review access, export/install the declarative plugin"]
    H["Context bundle: app/version/commit and state · allowed schema/components/actions · host slots and security limits · relevant docs/examples · passed/failed/not-run tests · your brief"] -.-> B1
    I["Never include by default: secrets, tokens, personal journal entries, user databases, app backups"] -.-> B1
    J["AI output is data, not runnable code. New capabilities need developer work in the app."] -.-> D

    classDef current fill:#f4f1e9,stroke:#777268,color:#17191c,stroke-width:1.5px;
    classDef future fill:#fbe9e3,stroke:#b95438,color:#17191c,stroke-width:1.5px,stroke-dasharray:5 4;
    classDef gate fill:#eaf0eb,stroke:#547568,color:#17191c,stroke-width:2px;
    classDef note fill:#fff,stroke:#888,color:#454545,stroke-dasharray:4 4;
    class A1,A2,A3 future;
    class B1,B2,B3,B4 future;
    class C1,C2 current;
    class D,E,F,G gate;
    class H,I,J note;

```

### Original source: `pasted_content.txt`

- Original size: 7,132 bytes
- SHA-256: `bc537ff6a5c6246b2829ed67b0f0c5ff41c4d814826b78568afabfd3abe01093`

```text
Continue the Cairn / BloomQuest plugin platform transformation in `/app/applet` (application ID: `io.github.mobinis.cairn`, namespace: `com.selfcarehero.nativeapp`, version: `3.5.0`, `versionCode: 36`).

I have synced the latest changes from the previous session into this workspace.

FIRST: Redo and thoroughly verify Phase 4 before proceeding to subsequent phases.
Do not assume Phase 4 is intact without inspecting and verifying all files and running all verification tests. Re-check every single piece of Phase 4 across both Web and Native Android:

1. Phase 4 Ground Truth & Parity Verification:
   - Read and audit:
     * `docs/PHASE_4_REPORT.md`
     * `AI_CURRENT_STATE.md`
     * `AI_TEST_EVIDENCE.md`
     * `AI_CHANGE_LEDGER.md` (Session 2026-12-10 Part 38)
     * `docs/PROMPT_AND_ACTION_HISTORY.md`
   - Re-check the 5 Web files touched for Phase 4:
     * `src/plugins/pluginSchema.ts`: `BuilderDropPlacement`, `BuilderOutlineOp`, `BuilderComponentDef`, `BuilderOperationAvailability`, `DeleteImpactReport`, `EditorMutationResult`, `EditorRecoverySnapshot`, `DraftHistoryCheckpoint`, `components?: BuilderComponentDef[]`.
     * `src/plugins/pluginEditorEngine.ts`: `computeHierarchyDepthOfNode`, `collectDescendantIds`, `computeSubtreeHeight`, `findEndIndexOfSubtree`, `validateDropPlacement` (cycle rejection across `BEFORE`, `INSIDE`, `AFTER`), `insertNodeFromPaletteRelative`, `moveNodeRelative`, `canPerformOutlineOp`, `indentNode`, `outdentNode`, `wrapInContainer`, `extractComponent`, `duplicateNodeWithUniqueIds`, `analyzeDeleteImpact`, `deleteNodeSafely` (1-level child promotion), `summarizeDraftDiff`.
     * `src/plugins/pluginStorage.ts`: Isolated recovery storage (`cairn_plugins_v1::recovery::active`), 15-entry FIFO history with repeat deduplication (`cairn_plugins_v1::history::<draftId>`).
     * `src/components/plugins/PluginsWorkspaceView.tsx`: Step 2 promoted tabs (`Drag & Drop` / `Outline List`), relative placement chips (`Before`, `Inside Group`, `After`), Outline toolbar (`Nest Inside`, `Move Out`, `Wrap in Group`, `Add Child`), HTML5 drag zones, hierarchy depth indentation (`DEPTH_INDENT_CLASSES`), `Add Child inside Container` modal, `Confirm Delete` impact report dialog, 800ms debounced autosave banner (`Autosaved · HH:MM`), startup crash recovery banner, and `Version History` modal with live diffs and Undo-preserving snapshot restore.
     * `tests/pluginPhase4.test.ts`: 4-part suite covering drop validation, cycle rejection, child-promoting delete, 15-entry FIFO history deduplication, diff summaries, Undo-preserving restore, and Native Kotlin static hygiene/balanced braces.
   - Re-check the 5 Native Android files touched for Phase 4:
     * `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginVisualBuilderContracts.kt`: Matching `DraftHistoryCheckpoint`, `PluginVisualBuilderEngine.summarizeDraftDiff`, cycle rejection in `validateDropPlacement`.
     * `native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt`: `clearRecoveryEditorSession`, `listDraftCheckpoints`, thread-safe `saveDraftCheckpoint` (15-entry FIFO cap under `storeLock` in `draftsDir/history/<safeId>.history.json`), `deleteDraftCheckpoints`.
     * `native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt`: `_draftHistory`, `_lastAutosaveEpochMs`, `_pendingRecoveryPrompt`, debounced 800ms autosave, startup recovery detection, `refreshDraftHistoryForCurrentDraft`, `saveManualDraftCheckpoint`, `restoreDraftCheckpoint` with Undo preservation, `dismissRecoveryPrompt`, `revertToLastSavedDraft`, checkpoint save in `saveEditorDraft`.
     * `native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt`: Recovery banner, header `Autosaved · HH:MM`, `History (${draftHistory.size})` button & `Version History` dialog, promoted `Drag & Drop`/`Outline List` & Outline toolbar & placement chips in Step 2, drag gesture highlights, depth indicators, and `Confirm Delete: <Title>` impact dialog.
     * `native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt`: Tests #80, #81, #82 covering relative drop placement, cycle rejection, 15-entry FIFO history, diff summaries, Undo-preserving restore, and recovery session isolation.

2. Run Phase 4 Verification Suite:
   - `npm run verify:alarm-lock`: Must report `7/7 protected alarm files match expected lock state` (`PASS`).
   - `npx tsc --noEmit`: 0 TypeScript compiler errors (`PASS`).
   - `npm test`: Must run all tests across all suites (364/364 tests passing across 49 suites).
   - `compile_applet` & `lint_applet`: Applet compilation and linting must pass cleanly.
   - If any discrepancy or regression is found in Phase 4, repair it immediately until all checks pass.

3. Protected Systems Invariants (Never violate):
   - Never touch: `native/.../alarms/*` (12 files), `DirectBootAlarmCodec.kt`, `native/.../data/*`, `native/app/schemas/*`, `AndroidManifest.xml`, `native/app/build.gradle.kts`, `native/gradle/libs.versions.toml`, `native/gradle.properties`, `.local-signing/`, `native/debug-only.keystore`, `src/types/index.ts`, or the 7 Web `verify:alarm-lock` files.
   - Ink & Ember Styling: Zero `bg-gradient-`, `backdrop-blur`, `animate-pulse`, `animate-bounce`, `animate-ping`, `border-l-2`, `border-l-4`, `font-black` on Web; zero `Color.White`, `Color.Black`, `Color(0x`, `FontWeight.Black` in Compose; minimum 44px (Web) / 48.dp (Native) touch targets; tabular numbers for counters/timestamps.
   - Toolchain Rule: Do NOT install JDK 17, Android SDK, Gradle, or adb until I explicitly instruct you to do so ("don't install sdk and jdk now do it when i say"). Native compilation remains honestly labeled `BLOCKED` / `NOT_RUN`.
   - Preserve `metadata.json` (`"name": "BloomQuest"`).
   - Use honest status labels: `COMPLETE`, `COMPLETE_ON_DISK`, `PARTIAL`, `BLOCKED`, `UNVERIFIED`, `NOT_RUN`.

4. Proceed to Phase 5 (Multi-Screen Nested Hubs & Tier-2 Visual Authoring UI):
   Once Phase 4 is verified/redone cleanly:
   - Implement Multi-screen route manager (`routes` array in editor) with active screen switcher dropdown.
   - Implement route linking block configuration (`navigate_route` target route selector and parameter mapping).
   - Implement Tier-2 block configurators:
     * Search Bar (search target collection, query variable, debounce ms).
     * Bounded Countdown Timer (1–30 min bounded duration, auto-pause, completion sound hook).
     * Rule-Based Distiller (9-step deterministic extraction without AI).
     * WikiLink Backlinks Index (`[[Target]]` resolution, archive filtering).
   - Maintain 1:1 parity between Web (`src/plugins/*`, `src/components/plugins/*`) and Native Compose (`native/.../plugins/*`, `PluginsScreens.kt`, `SanctuaryViewModel.kt`).
   - Add comprehensive tests in `tests/pluginPhase5.test.ts` and contract tests in `PluginPlatformContractTest.kt`.
   - Run verification (alarm lock 7/7, TypeScript 0 errors, Node test runner, browser headless verification).
   - Document all actions in `docs/PHASE_5_REPORT.md`, `AI_CHANGE_LEDGER.md`, `AI_TEST_EVIDENCE.md`, and session logs.
```

### Original source: `SELFCARE_HERO_MANUS_ONE_FILE_HANDOFF.md`

- Original size: 21,190 bytes
- SHA-256: `78cde3c1ea27e5e5152a4b37fa1e41e8aae9398366ccb40de981f495c48ed234`

```markdown
# SELF-CARE HERO — ONE-FILE MASTER HANDOFF FOR MANUS AI

**Purpose:** Use this single file as both the personal context brief and the complete task prompt. Do not ask the user to upload any additional files. Work within the free-plan limits and deliver the most useful complete result possible.

---

## 1. INSTRUCTIONS FOR MANUS AI

You are helping create a practical, evidence-informed, beginner-friendly personal development curriculum called **Self-Care Hero: Zero to Hero**.

### Non-negotiable rules
1. Treat this file as the only required input. Do not request more uploads.
2. Work honestly within the current free-plan task/credit limits. Do not claim to have completed research, generated files, or checked sources unless you actually did.
3. Do not cut corners by returning a generic checklist. Prioritize useful, specific, actionable guidance. If the full scope cannot fit in one run, produce the most valuable complete core package first and clearly identify what remains.
4. Use current, credible sources for health and other factual claims. Prefer government health services, major hospitals, systematic reviews, textbooks, and reputable educational organizations. Cite sources with direct links and access dates. Distinguish strong evidence, reasonable practical advice, and uncertain claims.
5. Make the package **visual-first**: diagrams, simple flowcharts, timelines, illustrated examples, visual checklists, decision trees, and tables. The learner finds long blocks of prose harder to retain. If you cannot embed real images, create clear text-based diagrams and link to carefully selected videos or visual resources.
6. Use plain, simple English. Add helpful Bangla/Banglish wording where it improves understanding, but keep the core materials accessible in English.
7. Build the learning system around evidence-informed learning principles: retrieval practice, spaced repetition, interleaving when appropriate, elaboration, concrete examples, dual coding, small habits, implementation intentions (“If X happens, I will do Y”), environmental design, feedback loops, and regular review. Do not present any single “learning theory” as a magic guarantee.
8. Avoid shame, moralizing, unrealistic routines, “grindset” advice, fake certainty, and claims that a habit can be fixed instantly. Make the plan forgiving and restartable.
9. Create an achievable first month, then a longer 3–12 month roadmap. Include a minimum version for bad days, a normal version, and an optional stretch version.
10. The user has a history of serious illness and seizures, as described below. Put safety first: do not prescribe strenuous exercise or calisthenics until a clinician confirms what activity is safe. Include a medical follow-up checklist and low-risk questions to ask a clinician. Do not diagnose or prescribe treatment for the persistent groin rash.
11. Do not promise height increase. Explain what can and cannot be changed at age 18 without false hope or body-shaming.
12. Treat pornography and masturbation neutrally. Do not automatically label them an addiction. Focus on distress, loss of control, impact on daily life, personal values, and practical ways to change unwanted patterns.
13. Include practical ways to make friends offline, start conversations, maintain friendships, listen, show care, handle disagreements, set boundaries, apologize, and deal with slow replies or ghosting without spiraling.
14. Include hobbies, habit building and habit quitting, emotional literacy, self-respect, self-compassion, confidence without arrogance, adult life skills, grooming, and basic personal organization.
15. Include a clear table of contents, page/section labels, progress trackers, checklists, weekly reviews, “what to do when I fall off” recovery plans, and measurable outcomes.
16. Use Bangladesh-aware advice: low-cost or free options, locally realistic routines, home-cooked food, hot/humid weather, local access considerations, and Bangladeshi taka where budgets matter. Do not assume gym membership, paid apps, private space, or expensive products.
17. Avoid turning the plan into an overwhelming catalogue. Explain what to do first, what can wait, and why. Make the first seven days very easy to start.
18. Before final delivery, critique the package against the user’s goals and constraints. Fix obvious omissions, contradictions, unsafe advice, broken links, unrealistic workloads, and repetitive sections. If time/credits are running low, deliver a coherent useful version rather than stopping after a research outline.

### Requested deliverables
Create as many of the following as the free plan realistically allows, without pretending that missing files exist:
- A polished, detailed master guide in PDF if supported; also provide an editable Markdown or DOCX version if feasible.
- A visual-first 30-day starter curriculum with a day-by-day plan.
- A flexible 3–12 month roadmap with milestones and review points.
- One-page quick-start sheet and daily/weekly checklists.
- Habit tracker and spaced-repetition/review template.
- Conversation and friendship practice workbook with example dialogues.
- Grooming and self-care basics guide with budget-conscious options.
- Hobby discovery and “try one hobby at a time” plan.
- Phone-use/procrastination reset plan.
- A carefully curated resource list with useful, working links and short explanations of why each resource is included.
- A “bad day / relapse / restart” guide.
If only one main file can be produced, put the most important material in that file and use clear internal headings. Do not create a ZIP archive.

---

## 2. USER PROFILE AND CONSTRAINTS

Use these details to personalize the plan. They are user-reported and may be incomplete; do not treat them as independently verified medical facts.

### Basic situation
- Age: 18.
- Country: Bangladesh.
- Height and weight reported: about 5 ft 2 in and 60 kg.
- Currently unemployed and has no current income. Family covers essentials.
- Approximate personal budget: around ৳1,000 per month.
- Access to home-cooked food, clean water, a bathroom, a room, and space to walk; privacy at home is limited.
- Sleep pattern reported around 2–3 AM to 10 AM.
- Heavy phone use; struggles with consistency, procrastination, overthinking, and analysis paralysis.
- Can potentially devote 1–3 hours daily, but the plan must start much smaller so it is sustainable.
- No gym or workout equipment. Enjoys Free Fire, manhwa, web series, interesting videos, and online conversations.
- Prefers structured roadmaps and proof of progress rather than vague motivation. Wants beginner-level instructions and a clear sequence.

### Desired outcome
Become more self-loving and emotionally steady, confident without arrogance, kind but not a people-pleaser, and able to enjoy life without feeling hollow. Improve physical wellbeing, appearance, emotional resilience, social skills, adult skills, and consistency. Learn to be a better friend and make real-life friends. Build a life that feels meaningful rather than merely productive.

### Main priorities for the first month
1. Mindset, self-respect, and self-compassion.
2. Communication and friendship skills, including making friends in real life.
3. Safe posture awareness and general body care, subject to medical clearance for exercise.

### Emotional and social context
The user has described loneliness, low confidence, anxiety, anger, emotional numbness, comparison, low motivation, self-criticism, and sometimes feeling worthless or behind others. Mood has often been low and daily functioning affected. They previously said they had no self-harm thoughts, but that information can change; if discussing safety, ask directly and calmly when warranted.
- Talking online can provide relief; when someone goes offline or replies late, the user may feel emptiness or anxiety and worry about forcing the conversation.
- Offline support and privacy are limited.
- Family history includes a father’s abandonment and reported infidelity/physical abuse of the user’s mother. Handle this sensitively; do not force trauma disclosure or assume a diagnosis.
- The user wants to be someone others feel comfortable around: calm, kind, emotionally mature, a good listener, and able to maintain friendships without becoming dependent on one person.

### Habits the user wants to address
- Excessive phone use and procrastination.
- Starting plans but not following through.
- Overthinking and trying to plan everything before acting.
- Unwanted pornography/masturbation patterns.
- Becoming emotionally attached to an online contact and feeling distressed by slow replies.
- Wants to develop healthy habits, drop unhelpful habits, and find hobbies.
Make changes nonjudgmental and incremental. Avoid all-or-nothing rules and punishment-based streak systems.

---

## 3. HEALTH AND SAFETY CONTEXT — IMPORTANT

The user reported recovering after a serious illness approximately 6–7 months before this brief. They described “heart stroke” twice, a blood infection, falciparum/vivax malaria, seizures, and other complications. The exact medical diagnoses, treatment, current symptoms, medications, and medical clearance are unknown. They also reported a minor ulcer after the illness. Do not infer what “heart stroke” means or rewrite it as a confirmed diagnosis.

### Required safety approach
- Recommend a medical follow-up with a qualified clinician before starting a structured exercise program, intense walking targets, calisthenics, heavy exertion, breath-holding, or exercise challenges. Explain that this is due to the reported medical history, not because the user should be afraid of all movement.
- Until cleared, focus on ordinary daily activities that are already tolerated, rest, sleep routine, hydration, and gentle self-care; do not prescribe intensity or progression. Ask the clinician what activities are safe, what symptoms require stopping, and whether any seizure-related precautions apply.
- Provide a concise appointment-preparation list: previous diagnoses/hospital records if available; medicines and supplements; any recurrent symptoms; seizure history; questions about safe exercise and follow-up.
- Include general emergency red flags and advise urgent local medical help for sudden weakness/numbness, trouble speaking, chest pain, severe breathlessness, fainting, a new seizure, or other acute severe symptoms. Do not use the plan as a substitute for medical assessment.
- The user reports a persistent rash in the groin/private area that they suspect is ringworm (“dadu”). It has not been medically confirmed. Recommend clinician/pharmacist assessment, especially because it is long-lasting and in a sensitive area. Do not diagnose from text, recommend steroid-combination creams, or give a medication regimen. Provide general safe hygiene advice only, and explain when prompt assessment is needed.
- The user reports an allergy to taro (কচু). Include a reminder to avoid it and take suspected allergic reactions seriously.
- Do not recommend ash for teeth. Recommend standard oral hygiene and a dental professional for persistent pain, bleeding, ulcers, or other concerns.
- Skin, hair, acne, odor, and grooming guidance should be conservative, affordable, and avoid miracle products.
- At 18, explain that final height is mostly determined by genetics and growth-plate status; no supplement, stretch, or exercise can reliably increase adult height. A clinician can assess growth concerns if appropriate. Posture may affect how tall someone appears but does not lengthen bones.

---

## 4. CURRICULUM DESIGN

### First seven days: tiny starts
The first week should not require a personality overhaul. Establish only a few repeatable anchors:
- A brief morning/evening check-in.
- Basic hygiene and oral care.
- A small, achievable phone boundary.
- One short learning or reflection session.
- One low-pressure social action or communication practice.
- A consistent, gradual sleep-wake adjustment rather than a sudden unrealistic reset.
- Medical follow-up planning before any formal exercise plan.

Every task must say exactly what to do, how long it should take, how to make it easier, and how to tell whether it was completed.

### Days 8–30
Gradually add:
- Emotional naming and self-compassion.
- Listening and conversation practice.
- Friendship maintenance and small offline social steps.
- Phone/environment design and procrastination tools.
- Hobby sampling.
- Adult skills such as basic budgeting, planning, cleanliness, and handling small responsibilities.
- Grooming and self-care routines that fit the budget.
- Weekly review and spaced retrieval.

### Months 2–12
Use flexible phases, not a rigid “perfect person” checklist:
- Stabilize foundations.
- Improve emotional regulation and social confidence.
- Develop a small number of hobbies and skills.
- Improve health and fitness only within clinician-approved limits.
- Strengthen adult independence and meaningful daily structure.
- Reassess goals monthly and reduce the plan when it becomes too heavy.

### Every habit should include
- Why it matters.
- The smallest possible version.
- A normal version.
- A trigger/cue.
- An “if–then” plan.
- Common obstacles and workarounds.
- How to measure it without obsession.
- How to restart after missing days.

### Visual learning and retention
For each major topic, include:
- A simple diagram, flowchart, or visual metaphor.
- A real-life example and a counterexample.
- A short “teach it back” question.
- A small practice task.
- A review schedule (for example, next day, several days later, and a week later) adjusted to the topic.
- A short self-test that requires recall rather than only rereading.
- A one-page summary or checklist.

---

## 5. FRIENDSHIP, COMMUNICATION, AND EMOTIONAL MATURITY

This must be a major part of the package, not an afterthought.

Teach the user how to:
- Start a low-pressure conversation in a real-life setting.
- Ask open-ended but natural questions and share something about themselves too.
- Notice whether another person seems interested without overanalyzing every cue.
- Listen actively and remember details.
- Invite someone to a simple activity.
- Follow up without repeatedly chasing.
- Build familiarity through repeated low-stakes contact.
- Be reliable, respectful, and fun to be around.
- Show care without acting like a therapist or trying to fix everyone.
- Say no and set boundaries politely.
- Apologize specifically and repair a mistake.
- Handle disagreement without insults, silent treatment, or escalating.
- Accept that some friendships fade and that not every person will become close.
- Manage delayed replies, online/offline transitions, ghosting, and uncertainty.
- Avoid making one person the only source of emotional support.
- Build a broader social life gradually.

Provide example scripts that sound like a normal 18-year-old, not a corporate manual or AI-generated therapy script. Include Bangla/Banglish examples where useful. Use role-play exercises and small “social reps,” with no requirement to approach strangers in unsafe situations.

---

## 6. SELF-LOVE, CONFIDENCE, AND MENTAL WELLBEING

Teach self-love as behavior and relationship with oneself, not constant positive feelings. Cover:
- Self-respect versus ego, arrogance, and people-pleasing.
- Self-compassion without avoiding responsibility.
- Identifying emotions and needs.
- Handling shame, comparison, rejection, and mistakes.
- Separating facts from interpretations.
- Managing rumination with time limits, writing, and action.
- Building confidence through small evidence-based actions.
- Values and meaning beyond productivity or popularity.
- When to seek support from a trusted adult, qualified mental-health professional, or local health service.
- How to tell when low mood or anxiety is persistent enough to deserve professional support.

Do not diagnose the user. Avoid simplistic claims such as “just love yourself,” “ignore everyone,” or “discipline fixes everything.” If the user expresses current intent to harm themselves or immediate danger, prioritize immediate safety and connection to local emergency support/trusted people rather than continuing the curriculum.

---

## 7. GROOMING AND PRACTICAL SELF-CARE

Give a simple, low-cost baseline routine first. Include:
- Bathing and body hygiene appropriate to hot/humid weather.
- Clean clothes, underwear, socks, and towel habits.
- Hair and scalp basics.
- Basic skin care and acne precautions.
- Oral hygiene using a toothbrush and fluoride toothpaste if available; avoid ash, abrasive DIY whitening, and unsafe home remedies.
- Deodorant/odor management where affordable.
- Nail care and hand/foot care.
- Laundry and room cleanliness with limited privacy.
- Simple clothing fit, colors, and grooming that do not require expensive shopping.
- Safe, evidence-informed posture awareness, clearly separated from medical exercise advice.
- A “do not buy yet” list to protect the small budget.
- Warning signs that require a clinician or dentist rather than self-treatment.

Do not imply that appearance determines worth or that the user needs many products.

---

## 8. PHONE USE, PROCRASTINATION, HABITS, AND HOBBIES

Make a realistic plan for someone whose phone is both entertainment and social connection.
- Track current use briefly without shame.
- Identify the highest-cost distraction.
- Use environmental changes, friction, app placement, notifications, and planned entertainment.
- Replace a behavior with a realistic alternative rather than relying only on willpower.
- Use short focus blocks and a clear stopping point.
- Make the first action of a task very small.
- Create a restart protocol after a missed day.
- Build a hobby menu that fits little money and limited privacy. Start with one hobby trial at a time, not ten simultaneous commitments.
- Suggest options connected to the user’s interests (gaming, stories/manhwa, video creation, learning, writing, drawing/design, walking if medically safe, and social activities) while encouraging exploration beyond screens.
- For pornography/masturbation concerns, use trigger awareness, values, realistic boundaries, and non-shaming support. Distinguish normal sexual behavior from patterns that feel out of control or interfere with life.

---

## 9. FORMAT AND QUALITY CHECKLIST

The final material should:
- Have a clear title, table of contents, numbered sections, and a short “start here” page.
- Clearly separate **must-do basics**, **optional practices**, and **later goals**.
- Use readable typography, generous spacing, visual summaries, and short paragraphs.
- Include sample completed trackers so the user understands how to use them.
- Include weekly reflection prompts: What helped? What was hard? What did I learn? What is one adjustment for next week?
- Include a “minimum day” plan and a “restart after a bad week” plan.
- Have a budget table in Bangladeshi taka where relevant.
- Include citations and working links for research-based claims and recommended resources.
- Not promise a transformation in a fixed number of days.
- Not overload the user with too many simultaneous habits.
- Include an explicit statement that this is educational guidance and does not replace professional medical or mental-health care.

### Final self-audit before delivery
Check:
- Is the first action obvious and very small?
- Can a beginner follow each instruction without guessing?
- Is it safe given the user-reported medical history?
- Are friendship and offline social skills developed in practical detail?
- Are self-love, hobbies, habit change, and emotional resilience all included?
- Are visual learning and retention built into the curriculum?
- Are all recommendations affordable and realistic for Bangladesh?
- Are sources real, relevant, and linked?
- Are any claims exaggerated or unsupported?
- Is the output usable as a single main file if the free plan restricts attachments?
Fix the issues you can before delivering.

---

## 10. COPY-READY LAUNCH PROMPT

Use the entire uploaded file as the project brief. First, inspect it and make a concise execution plan internally. Then create the best complete, safe, evidence-informed, visual-first **Self-Care Hero: Zero to Hero** package possible within my free-plan limits. Do not ask me for more files, do not return only an outline, and do not make a ZIP. Prioritize a usable first-month curriculum, friendship/communication practice, self-love and emotional resilience, safe beginner self-care, habit/phone-use changes, hobby discovery, retention tools, and a flexible long-term roadmap. Cite reliable sources and link useful resources. Because I reported serious illness and seizures, do not prescribe structured exercise until clinician clearance; handle my persistent groin rash as an undiagnosed issue needing appropriate assessment. Be honest about limitations, audit your own work, and deliver the most useful finished files you can. If only one file is practical, put the core guide and all essential checklists in that one file.

```

## Raster image map (source PNGs intentionally not embedded)

| Original image | Lightweight representation in this Markdown |
|---|---|
| `BLOOMPLUGIN_VISUAL_BUILDER_PROGRESSIVE_DISCLOSURE.png` | Latest four-screen wireframe above |
| `bloomplugin-ui-sheet-01-guided-start.png` | Guided start/live preview wireframe |
| `bloomplugin-ui-sheet-02-editor-modes.png` | Visual/Outline editor wireframe |
| `bloomplugin-ui-sheet-02-ai-context-edited.png` | Context-assisted edit wireframe; conceptual only |
| `bloomplugin-ui-sheet-03-test-install.png` | Test/access/install wireframe |
| `BLOOMPLUGIN_VISUAL_INTERVIEW_01.png` | Three-option AI workflow interview board |
| `BLOOMPLUGIN_CREATOR_WORKFLOW.png` | Verbatim Mermaid source `BLOOMPLUGIN_CREATOR_WORKFLOW.mmd` above |
| `BLOOMPLUGIN_AI_HUB_AGENT_WORKFLOW.png` | Verbatim Mermaid source `BLOOMPLUGIN_AI_HUB_AGENT_WORKFLOW.mmd` above |
| `BLOOMPLUGIN_IN_APP_ACTIONS.png` | Verbatim Mermaid source `BLOOMPLUGIN_IN_APP_ACTIONS.mmd` above |
| `BLOOMPLUGIN_AI_WORKFLOW_CHOICES.png` | Verbatim Mermaid source `BLOOMPLUGIN_AI_WORKFLOW_CHOICES.mmd` above |

The PNG source files are not modified or deleted. If the target AI needs image-level visual styling or fine detail, upload only the relevant original image separately rather than reattaching all image sheets.
