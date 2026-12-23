# Cairn — Sequential Implementation Prompt Pack

**Selected direction:** Editorial Calm as the foundation, combined with Canopy's whole-life perspective, Signal's action hierarchy, Focus System's efficiency, Nocturne's focused contrast, and Monastic Minimal's restraint.

**Execution strategy:** Build the complete useful capability set first. Then perform a separate simplification pass. Do not confuse “bulk first” with adding decorative clutter or duplicate features.

**Repository:** `mobinis/Self-care-and-life-changing-v3`

## How to use this pack

1. Run **one prompt at a time**, in the order below. Do not paste the entire pack into one coding-agent run.
2. Keep all prompts on the **same working branch** so later phases build on earlier changes. Start from the latest `main`; never reset or discard previous phase work.
3. At the start of every phase, inspect the current repository and the changes already made. Do not assume the file paths, model signatures, or earlier findings are still unchanged.
4. At the end of each phase, run the relevant checks, fix failures caused by that phase, and write a short handoff to `docs/implementation/CAIRN_IMPLEMENTATION_STATUS.md` with files changed, behavior added, tests run, results, known blockers, and the exact next phase.
5. Do not claim a test passed unless it actually ran. Distinguish `PASS`, `FAIL`, `BLOCKED`, `NOT_RUN`, and `INCONCLUSIVE`.
6. Preserve user data, privacy, encrypted storage, existing product capabilities, and backward compatibility. Do not delete seeded data or migrate user data destructively.
7. Do not push to `main`, publish releases, bulk-close GitHub issues, or change production credentials.

---

# Wave A — Build the complete system

## Prompt 0 — Restore a trustworthy, buildable baseline

```text
You are working in mobinis/Self-care-and-life-changing-v3. Before implementing new design, resource, or QA features, restore a trustworthy build baseline. This phase is defect repair only. Do not redesign screens, refactor unrelated modules, or add product features.

Start by inspecting the current HEAD, branch, working tree, package manifests, lockfiles, Gradle configuration, and latest GitHub Actions results. Preserve all existing user changes. Work on a dedicated working branch based on the latest main unless a suitable implementation branch already exists; continue an existing implementation branch rather than creating competing branches.

Known baseline evidence from commit bf1e9fb8e33b0f8116d8bff86f7047b24c78bf29 (verify whether these failures still apply before changing anything):
- Repository Checks run 51273178852 failed during `bun install --frozen-lockfile`: package.json and bun.lock disagree about the dependency group for `@tailwindcss/vite`.
- Cairn Android Emulator QA Lab run 51273178819 failed before emulator exploration. Android compilation reported errors across multiple source files, including CompetenceRhythmEngine, EnglishPracticeStudioEngine, GlobalSearchEngine, LearnWorkspaceEngine, MoneyPillarEngine, PersonalDevelopmentAssessmentEngine, PersonalDevelopmentEcosystemEngine, WholeAppControlRegistry, SanctuaryViewModelMoney, SanctuaryViewModelPersonalDev, SanctuaryViewModelWholeLife, GrowthScreen, InsightsScreen, PersonalDevelopmentEcosystemScreen, SettingsScreen, and WholeLifeDomainsSection.
- Example compiler contracts to re-check against current declarations: `folder`, `RewardEvalResult`, resource `title` / `lastUpdatedAtMs`, nullable `clxLibraryState`, String-versus-LifeRealm comparison, `whatWasMissing` versus `missing`, nullable learnedItems, reward result constructor/fields, `MoneyOpportunityEvidence`, cascade result type, `TransformationDomain` / `TransformationCycle`, `tagline` / `modelType`, Compose-scope errors, `Bitmap`, and `ToolkitTab.TOOLKIT`-like enum mismatch. Do not blindly apply these names if the current source differs.

Required work:
1. Reproduce each failing job locally or in CI; record the exact command, commit SHA, and complete first meaningful error for each lane.
2. Fix the Bun dependency-group mismatch correctly. Regenerate the lockfile with the repository's pinned Bun version and verify a frozen install. Do not remove the frozen-lockfile guarantee.
3. Repair Android compile errors by finding the underlying type/model/API mismatch. Group cascading errors by root cause before editing. Do not add `!!`, fake overloads, placeholder models, broad wildcard imports, suppressed compiler diagnostics, or dead compatibility shims just to force a green build.
4. Check the Kotlin app, androidTest compilation, JVM unit tests, web typecheck/tests/build, lint, and repository quality scripts independently. Ensure one failed lane does not get mislabeled as a UI test result.
5. Fix only baseline defects necessary to regain trustworthy validation. Keep changes small and explain any unavoidable schema/API migration.
6. Re-run the exact failed commands and the relevant GitHub Actions lanes. Verify that app APK, androidTest APK, and web build are produced where expected.

Acceptance criteria:
- Frozen Bun install passes from a clean checkout.
- Android main and androidTest source sets compile.
- JVM tests, web typecheck/tests/build, static quality checks, and Android lint have explicit results.
- The emulator test lane starts only after its APK prerequisites pass; it must not report a clean result when exploration was skipped.
- There are no new silent skips, fake assertions, blanket suppressions, or weakened tests.
- `docs/implementation/CAIRN_IMPLEMENTATION_STATUS.md` records the baseline SHA, each lane's actual status, exact remaining blockers, and the next phase.

Stop after the baseline is trustworthy. Do not begin the redesign in this phase.
```

## Prompt 1 — Whole-repository UX architecture and complete screen inventory

```text
Continue on the existing Cairn implementation branch. This phase establishes the product-wide UX blueprint before broad screen changes. Inspect the current code, navigation, Compose screen implementations, web companion, state owners, resource engines, and existing design system. Do not assume that the previous audit is still perfectly current; re-verify every finding.

The selected design is a hybrid system:
- Editorial Calm is the visual and information-architecture foundation: clear editorial hierarchy, calm surfaces, readable typography, strong content grouping.
- Canopy contributes the whole-life perspective: connected life domains, relationships between areas, balanced progress, context rather than isolated score tiles.
- Signal contributes strong action hierarchy: obvious next action, clear primary/secondary actions, meaningful progress and status.
- Focus System contributes compactness, predictable controls, efficient navigation, and low-friction workflows.
- Nocturne contributes excellent dark-mode contrast, focused work states, and restraint with emphasis.
- Monastic Minimal contributes whitespace, reduced chrome, and removal of decorative noise.
These are ingredients of ONE coherent Cairn design language, not six competing themes or six separate app implementations.

Inventory every real surface from the current source of truth. At minimum include all SanctuaryRoute destinations, all GrowthHub entries, Money subareas, Time Blocking/Plan, Learn, Vault, You, Today, Reflect, Insights, Settings, Reminders, AI Hub, Plugins, Plugin Runner/Editor, dialogs/sheets/overlays, onboarding/lock states, empty/error/loading states, and equivalent web companion surfaces. Build the inventory from the actual enums/NavHost and route handlers, not a hand-written partial list.

For every surface record:
- Its user purpose and primary user job.
- Canonical data owner / ViewModel / domain engine.
- Current route and how it is reached.
- Current navigation parent and whether that hierarchy is justified.
- Main content, primary action, secondary actions, empty/loading/error states.
- Related surfaces and cross-links.
- Existing duplicate controls, orphan destinations, unclear labels, misplaced actions, or excessive nesting.
- Important narrow-screen, keyboard, large-font, privacy, and accessibility risks.

Create:
1. `docs/design/CAIRN_INFORMATION_ARCHITECTURE.md` — route tree, hierarchy, screen ownership, global actions, and navigation contracts.
2. `docs/design/CAIRN_UX_AUDIT.md` — evidence-based defect list with severity, exact file/symbol/route, user impact, recommended correction, confidence, and verification method.
3. `docs/design/CAIRN_SCREEN_COVERAGE_MATRIX.md` — every route and Growth hub mapped to its current and intended layout, tests, and responsive states.
4. `docs/design/CAIRN_DESIGN_PRINCIPLES.md` — the hybrid Editorial Calm design principles and non-negotiable interaction rules.

Important design decisions to encode:
- Cairn is a whole-life operating system, not a collection of unrelated feature dashboards.
- Whole-life context should help the user understand what matters; it must not turn into an overwhelming life-score wall.
- Every major screen should expose a clear, contextually correct next action.
- Preserve specialist depth. Simplify navigation and presentation, not the underlying capability.
- Plan is a true planning workspace, not a relabelled Time Blocking screen.
- Learn is the learning and knowledge-development home, not just a link to a hidden Growth library.
- Vault is the secure personal knowledge and record store; it should not duplicate Learn's resource records.
- You owns personal profile, preferences, body/personal practices, Money entry, and settings according to the actual ownership model.
- Growth hubs must remain discoverable without forcing users through an oversized directory on every visit.
- Search must be a genuine cross-app discovery mechanism, not a decorative input or a duplicate resource-only search.

Do not make broad UI code changes in this phase. You may fix a clear critical navigation misroute only if the intended behavior is unambiguous and tests are added; otherwise log it for the appropriate implementation phase.

Acceptance criteria:
- The inventory accounts for 100% of route enum entries and 100% of GrowthHub entries at the time of implementation.
- Each item has a data owner and test plan.
- No proposed screen duplicates canonical state or invents a new owner.
- Each UX issue is evidence-based and independently verifiable.
- The design principles explicitly resolve trade-offs among whole-life context, action focus, information density, and calm presentation.
- Update the implementation status and hand off to Prompt 2.
```

## Prompt 2 — Build the hybrid design system and shared app shell

```text
Implement the Cairn visual foundation described in docs/design/CAIRN_DESIGN_PRINCIPLES.md. Use the selected hybrid: Editorial Calm foundation + Canopy whole-life context + Signal action hierarchy + Focus efficiency + Nocturne dark-mode discipline + Monastic restraint.

Do not redesign all screens in this phase. Build the reusable design system and shared shell first, then migrate a small representative set of components to prove it works.

Design goals:
- Calm, confident, mature, editorial; avoid childish gamification, excessive gradients, decorative dashboards, glassmorphism everywhere, and generic template-card overload.
- Warm neutral and natural surface tones can anchor light mode; use a restrained botanical/earth accent for whole-life context and one clear action accent. Status colors must be semantic and consistent. Do not use six unrelated accent colors.
- Dark mode must be deliberately designed, not simply invert light colors. Borrow Nocturne's controlled contrast and focus-state legibility.
- Typographic hierarchy must make screen title, section, supporting copy, metric, and action visibly distinct. Support system font scaling.
- Layout should be responsive and content-first. Keep primary actions in predictable positions and interactive targets accessible.
- Use whitespace to separate meaning, not to waste vertical space. Avoid oversized hero cards that push real content below the fold.

Audit existing `CairnDesignKit`, `LocalSanctuaryStyle`, theme, tokens, icons, cards, buttons, chips, fields, tabs, dialogs, and screen chrome before extending them. Consolidate duplicate primitives where safe. Do not create a second parallel design system.

Build/standardize:
1. Semantic color tokens: canvas, surface, elevated surface, text primary/secondary/tertiary, divider, border, focus, selection, success, warning, danger, info, and action.
2. Type scale and font weights, line heights, truncation rules, and heading semantics.
3. Spacing scale, content widths, card insets, safe area handling, corner radii, elevation, and dividers.
4. Buttons: primary, secondary, tertiary/text, destructive, icon-only, loading, disabled, and progress-aware states.
5. Input primitives: search, text, multiline, select, date/time, validation and error messaging.
6. Selection primitives: compact chips, segmented controls, tabs, filters, and menus.
7. Content primitives: section heading, metadata row, progress, status, empty state, warning/error state, resource row/card, and contextual action panel.
8. Shared responsive app shell: navigation chrome, page header, content container, global search entry, and a context-aware create/action entry point.
9. Accessibility defaults: semantic role/label/state, minimum 48dp targets, visible focus, contrast, reduced motion, and large font behavior.

Create component previews or Compose screenshot fixtures for light/dark, compact/expanded width, long text, and large font. Build a design gallery screen or preview catalog for internal validation; do not expose debug controls in production navigation.

Do not change business logic, state ownership, database schema, or feature routing in this phase.

Acceptance criteria:
- There is one token system and one set of canonical UI primitives; no parallel duplicate theme.
- Both light and dark modes are intentional and legible.
- Buttons, inputs, chips, cards, section headings, empty/error/loading states, and navigation shell have consistent behavior.
- A 360dp-wide screen and large font scale do not clip critical actions.
- Touch target, accessibility semantics, and contrast tests exist for shared primitives.
- Existing screens continue compiling and their current functionality is preserved.
- Update docs and implementation status; hand off to Prompt 3.
```

## Prompt 3 — Redesign the five primary workspaces: Today, Plan, Learn, Vault, You

```text
Using the established Cairn design system, implement the primary workspace experience across Today, Plan, Learn, Vault, and You. Inspect actual models, state owners, actions, and navigation before editing. Preserve all existing capabilities and canonical data owners. Do not replace real content with mock dashboards.

Shared experience rules:
- Each workspace needs a clear page purpose, a concise contextual summary, a visible primary action, useful secondary actions, and a comprehensible content hierarchy.
- Show only the most useful overview information first. Move detail into well-named sections or focused detail views without hiding important actions.
- Use progressive disclosure, but do not add extra nested screens merely to reduce visible content.
- All section changes should preserve sensible scroll and selection behavior. Avoid huge wrapping chip strips that dominate the top of the page.
- Empty states must tell users what is missing and allow the next useful action directly from that context.
- Keep user data, navigation, and action behavior real. No decorative/nonfunctional buttons.

TODAY:
- Present a useful daily orientation: today's commitments, immediate next action, essential check-ins, relevant life context, and concise progress.
- Distinguish what must happen now from later, optional, and low-energy alternatives.
- Expose fast capture/quick-add without duplicating Plan's full task management.
- Avoid competing summaries, redundant metrics, and repeated CTA rows.

PLAN:
- Make Plan a real planning workspace with goals, projects, tasks, routines/habits, calendar, review, priorities, dependencies, and recovery/rescheduling workflows where those features already exist.
- Clarify the relationships between goal -> project/milestone -> task -> schedule block. Show these relationships without duplicating entities.
- Provide a useful planning overview and focused sections. Do not turn Time Blocking into the Plan home.
- Keep schedule/calendar tools reachable, but treat time blocking as a connected execution view rather than the entire planning model.
- Provide clear states for overdue, unscheduled, blocked, planned, active, completed, and archived items.

LEARN:
- Make Learn the central home for learning goals, domains, skills, courses, books, videos, .clx content, practice, recall, and curated research resources.
- Show what to continue, what to study next, and useful pathways without fabricating progress or recommending ungrounded priorities.
- Make discovery and search easy to reach. Avoid a giant always-expanded set of filters at the top.
- Keep the future curated-research ingestion and classification capability extensible. Do not implement a second Library data store.

VAULT:
- Keep secure personal knowledge, notes, journal/reflection entry points, life records, mind/knowledge structure, and saved-resource access coherent.
- Make privacy and lock state obvious. Never expose private content in a redacted overview or diagnostics.
- Vault and Learn must resolve to the same canonical saved-resource records where appropriate; do not create copies.

YOU:
- Organize identity/profile, preferences, personal practices/body, Money entry points, application settings, and personal configuration according to existing ownership.
- Give Money clear entry and wayfinding; avoid mixing financial ledgers into learning content.
- Separate account/application settings from personal development content.

For every workspace, update all empty/loading/error states, interaction semantics, small-screen behavior, and navigation links. Audit related bottom navigation and secondary navigation for labels that do not match destinations.

Acceptance criteria:
- All five workspaces use the shared design system.
- Every primary action works end to end and has a success/error state.
- No route opens the wrong destination; tests assert exact expected page identity and meaningful content, not just generic text.
- Existing records are not duplicated and survive navigation/recreation.
- At 360dp width and larger font scale, primary content and actions remain usable.
- Update the screen coverage matrix and implementation status; hand off to Prompt 4.
```

## Prompt 4 — Reorganize Growth, all 14 Growth hubs, Money, and Time Blocking

```text
Continue the hybrid Cairn redesign for the Growth system and specialist workspaces. Use the live GrowthHub enum as the authoritative list and cover every entry. Inspect the current ownership map, cross-links, and screen-specific domain engines before changes.

Growth should feel like a coherent development system, not a second app hidden behind a large directory. It should connect personal development, psychological understanding, learning, skills, systems, life direction, relationships, wellbeing, and execution without forcing every user through every area.

Requirements:
1. Create a compact Growth landing/directory with clear categories, meaningful labels, contextual summaries, and direct routes. Do not show an always-expanded wall of 14 chips on every Growth detail screen.
2. Each GrowthHub must have a clear title, purpose, owner workspace, route, primary action, related resources, and a return path. Generate the coverage table from the actual enum so new hubs cannot silently go undocumented.
3. Preserve specialist depth in Domains, Life Systems, Things I Learned, Roadmap, Mind Map, Body/Calisthenics, Transformation/Becoming, Progression Lab, Recall, Library, Explorations, Compounding, Virtues, and Life Atlas (verify current names against the live enum).
4. Remove unnecessary cross-links and repeated CTA collections. Keep only the contextual links that help complete the current job.
5. Replace deep nesting with better grouping, tabs, filters, or focused panels only where that genuinely reduces navigation cost. Avoid introducing more horizontal tab bars than the screen can support.
6. Whole-life context should show relationships and evidence, not unsupported scores. Preserve explicit unknown/unassessed states and avoid implying a person is “ready” based on missing evidence.
7. Integrate Money as a coherent specialist area with clear separation of learning, financial records, business opportunities, decisions, and execution. Retain the real Money model and its validation. Do not turn Money into a generic dashboard.
8. Keep Time Blocking as a deep execution workspace with day/week views, schedules, block lifecycle, focus, analytics, and recovery, but connect it naturally to Plan. Avoid duplicate task editors or divergent schedule data.
9. Ensure Money, Whole-Life, opportunity validation, and resource links use the correct canonical state and real evidence.

Test every GrowthHub route and its return-to-owner action. Assert the expected title and at least one meaningful feature-specific content anchor. Verify deep links, restoration of selected hub, and cross-links to Plan/Learn/Vault/You.

Acceptance criteria:
- 100% of current GrowthHub entries are reachable and have an owner mapping.
- Growth directory is compact, comprehensible, and does not dominate every hub page.
- Every hub has a direct useful action and clear navigation out.
- Money and Time Blocking retain their functional depth while having clear ownership and integration.
- No duplicate records, unsupported readiness assumptions, or fabricated status values.
- Small-screen and large-font tests pass; update implementation status and hand off to Prompt 5.
```

## Prompt 5 — Redesign supporting routes, modal flows, and web companion parity

```text
Migrate every remaining route and important overlay to the hybrid Cairn design system. Use the route coverage matrix to prove completeness. Do not stop after the main tabs.

Cover all current supporting route destinations and their actual content: Reflect/Journal, Insights, Urge Surfing, Reminders/Alarms, Settings, AI Hub/Co-Pilot, Plugins Manager, Plugin Detail/Runner, Visual Plugin Editor, Fieldbook surfaces, lock/PIN states, backup/recovery, search overlays, quick-add, confirmation dialogs, forms, import/export, and any other route/dialog found in the current tree.

Requirements:
- Every screen has a correct title, purpose, hierarchy, back behavior, owner, and primary action.
- Important form flows have validation, actionable error messages, loading state, success feedback, and cancellation behavior.
- Destructive operations require clear consequences and confirmation; avoid accidental data loss.
- Privacy-sensitive screens and modals respect lock state and do not leak content through previews, global search, bug reports, or logs.
- AI and plugin states distinguish configured, connected, unavailable, pending approval, failed, and executed. Never imply a tool ran when it did not.
- Reminders and alarms distinguish permission limitations, scheduled state, delivery state, and recovery state.
- Reflect and Insights are separate destinations with correctly labeled navigation. Do not let one route masquerade as the other.
- The web companion must share the same product hierarchy and naming where it has equivalent capabilities. Do not force pixel-identical Android patterns into a browser; use platform-appropriate interaction while keeping terminology and ownership consistent.
- All search entry points should use one coherent global discovery model. Do not create conflicting search states or duplicate overlays.

Audit every click target in these routes: label must match destination, all visible controls must work, and disabled controls must explain why. Verify Back, Escape where relevant, system back, keyboard insets, rotation/recreation, and deep links.

Acceptance criteria:
- Every route and critical overlay in the route inventory has a working, tested path.
- Web and Android naming, destination meaning, and core interaction contracts agree.
- All form, error, permission, privacy, and destructive flows are tested.
- No placeholder buttons, silent no-ops, or incorrect route labels remain.
- Update implementation status and hand off to Prompt 6.
```

## Prompt 6 — Create the canonical curated-resource and research-pack model

```text
Build the data/domain foundation for a universal Curated Resources and Research Library. This is not a generic URL bookmark list and must not become a separate disconnected learning app.

First inspect all existing resource models and stores: books, videos, courses, lessons, .clx packages, saved resources, exploration links, learned items, research questions, fieldbook/notes, and current LibraryResourceEngine/LearnWorkspaceEngine/VaultWorkspaceEngine behavior. Map which object is canonical and which screens are projections. Do not create duplicate copies of existing records.

Support resource types including (but not limited to): web articles, official documentation, academic papers, books, book chapters, courses, tutorials, videos, podcasts, datasets, tools, reports, PDFs, ebooks, research notes, and curated collections. Use an extensible typed resource-kind model; unknown types must remain preservable.

Design a backward-compatible canonical model with:
- Stable ID and normalized canonical URL (where applicable).
- Type, title, subtitle/description, author/creator, publisher/organization, publication date, access date, language, duration/pages/format where known.
- Source identity, source URL, DOI/ISBN/arXiv or other identifiers where present, thumbnail/cover only when reliably available.
- Topic/tags, learning domain, skill, difficulty, intended audience, prerequisites, and related Cairn entities as links rather than duplicated entities.
- User notes, highlights, reading/watch/study status, progress, favorite, study queue, and timestamps.
- Import provenance (manual, Android share, browser/share, deep-research pack, file import, AI suggestion), verification status, and duplicate/merge relationships.
- Citation metadata and source attribution. Keep the original source and user-provided notes distinct from generated summaries.

Add a Research Pack / Curated Collection model:
- A research question or subject, scope, intended outcome, date, and collection title.
- A collection of references linked by stable IDs.
- Per-reference citation, source type, author/publisher/date, URL/identifier, source role (primary/secondary/review/opinion/documentation/data), evidence notes, and user annotation.
- Claims or findings linked back to one or more references, with confidence/evidence-strength fields and contradictory/uncertain findings represented explicitly.
- A concise synthesis that preserves citations and distinguishes source facts, interpretation, and open questions.

Do not invent authors, publishers, publication dates, citations, paper identifiers, or evidence strength. Unknown values must remain unknown. Generated content must be visibly marked as generated and traceable to its sources.

Persistence requirements:
- Inspect the existing AppState schema version, repository, migrations, encrypted stores, import/export, backup, sync, and serialization rules.
- Choose the least disruptive architecture that provides a single canonical resource identity. Prefer additive, versioned, backward-compatible storage and adapters to existing resource records where needed.
- Preserve all current books, courses, videos, .clx packages, exploration references, and saved links. Avoid one-time bulk migration unless it is proven reversible and tested.
- Add stable ID generation, URL normalization, duplicate detection, validation, merge/undo rules, and safe deletion/archive behavior.
- Ensure encryption/privacy expectations are met; sensitive notes must not be sent to external AI services by default.

Add domain tests for model serialization, migrations from real prior fixtures, duplicate matching, malformed metadata, unknown types, citations, merge/undo, and backup/restore.

Acceptance criteria:
- Existing resource records remain readable and usable.
- New resource kinds can be added without schema redesign.
- A research pack can hold multiple traceable sources and claims.
- No unsupported metadata is fabricated.
- Canonical identity prevents Learn and Vault from creating duplicate resource records.
- Backups, restore, and old-version migration pass tests.
- Update docs and implementation status; hand off to Prompt 7.
```

## Prompt 7 — Implement universal resource capture, bulk import, and Android Share integration

```text
Implement the full resource-ingestion workflow on top of the canonical models from Prompt 6. Users must be able to capture useful material from anywhere and add it to Cairn with minimal effort.

Capture entry points:
1. Android system Share action: accept shared text, one URL, multiple URLs/items where Android provides them, and shared files. Handle ACTION_SEND and ACTION_SEND_MULTIPLE safely; inspect current manifest/intent architecture before adding handlers.
2. In-app universal Add Resource entry point reachable from Learn, global search/discovery, and relevant contextual surfaces.
3. Paste URL or pasted research text/Markdown.
4. File picker for supported local files (at least PDF and Markdown/text; support additional formats only when a safe, tested extractor exists).
5. Bulk import of a curated research pack: structured JSON/CSV only with a documented schema, Markdown with source links/citations, and a pasted multi-source list. Support a preview before committing.
6. Optional browser/share capture via platform intents; do not build an unsafe background web crawler.

Import pipeline:
- Normalize and validate input; reject unsafe schemes, local/private network targets, credential-bearing URLs, malformed URLs, oversized files, and unsupported formats with clear explanation.
- For URLs, fetch metadata only through a safe, bounded network layer. Apply redirect limits, content-type checks, byte/time limits, and SSRF protections. Do not execute downloaded content.
- Extract title, author, publisher, date, canonical URL, identifiers, description, and source type only when actually present in page/file metadata. Keep raw URL and user-supplied title when metadata extraction fails.
- For PDFs and text documents, extract text locally when practical, keep the original attachment/file reference, and report extraction limitations. Never claim a full-text extraction if only metadata was read.
- Show a review preview with title, source, type, destination suggestions, duplicate result, and exactly what will be saved.
- Support batch selection, per-item correction/removal, progress, retry, and partial-success reporting. A single bad source must not discard the rest of the batch.
- Add idempotency: retrying the same import must not create duplicate resources.
- Allow users to add material to an existing Research Pack or create a new one.

Deep-research workflow:
- Accept a complete curated output from deep research, not just one URL. Parse source lists and inline citations from Markdown or the documented import schema.
- Preserve each citation's relationship to the relevant claim or note when possible. If relationship cannot be resolved reliably, import the source but flag the citation mapping for review.
- Do not claim the app itself performed deep research unless a real research workflow/provider was invoked and its output is recorded. This phase is ingestion of already-researched and curated material.

Privacy and feedback:
- Make local-only versus network metadata lookup clear.
- Never upload private files or personal notes to AI services without explicit, per-action consent.
- Provide clear errors and a retry route; never silently drop shared content.

Acceptance criteria:
- A URL can be shared into Cairn from another Android app and saved.
- A multi-source Markdown/JSON research pack can be previewed, edited, imported, and reopened with citations intact.
- Duplicate imports are idempotent.
- Invalid URLs and unsafe file/network inputs fail closed with clear explanations.
- Partial batch success is recoverable and reported accurately.
- Import works on narrow screens and with keyboard visible.
- Add instrumentation tests for Android share intents and end-to-end import flows. Update status; hand off to Prompt 8.
```

## Prompt 8 — Intelligent classification, evidence-aware routing, and cross-linking

```text
Implement intelligent but trustworthy resource classification and routing. The goal is: when a user adds a resource or a completed research pack, Cairn should place it in Learn and make it discoverable in every other relevant area without the user manually filing the same item multiple times.

Inspect the actual Learn domains/categories, skills, goals, Money topics, Whole-Life domains, Growth hubs, Vault categories, and EntityRelationEngine. Use existing taxonomies where possible. Do not invent a parallel uncontrolled taxonomy.

Classification pipeline:
1. Extract explicit metadata and user-provided context first.
2. Generate candidate resource type, topic, learning domain, skill, difficulty, audience, and related entities using deterministic rules and existing taxonomy.
3. If an AI classifier is available, make it optional and provider-aware. Use minimal necessary data, explicit privacy controls, structured output, and a deterministic fallback.
4. Store suggestion, confidence, explanation/evidence, classifier version, and user correction history separately from the resource's confirmed metadata.
5. Apply confidence thresholds: high-confidence classification may be auto-applied only for reversible tags/category links; medium confidence goes to a review queue; low confidence remains unclassified. Never auto-create a goal, task, financial opportunity, health regimen, or psychological assessment from a resource.
6. Let the user accept, edit, reject, or correct suggestions. Learn from corrections without silently changing previously confirmed classifications.
7. Support multiple topics/domains and multi-destination relationships where a source genuinely belongs in several areas. Keep one canonical resource ID with relationship edges, not copies.

Routing behavior:
- Every imported learning resource is available in Learn's canonical Library/discovery.
- Vault can display the same resource in its saved-resource view without a second resource record.
- Resources can be linked to a learning domain, skill, course, roadmap goal, exploration, Money curriculum, or Whole-Life domain when supported by explicit evidence or user confirmation.
- Search results should expose relevant resource type, topic, domain, collection, and provenance.
- Research Pack claims/findings must link back to the exact sources that support them.
- Add “why this was suggested” details and “move/unlink” controls.

Quality controls:
- Deduplicate by stable identifiers and canonical URL, plus a conservative title/author similarity fallback. Never merge solely because titles are similar.
- Preserve original source metadata and source text; user edits override suggestions.
- Track broken/unavailable source status without deleting records.
- Support export/import without losing citation and relationship data.

Acceptance criteria:
- A high-confidence article about a supported learning domain is placed in Learn automatically and appears in Vault as the same canonical record.
- An ambiguous resource is sent to review, not forced into a random category.
- A multi-domain resource can be linked to multiple destinations without duplicate records.
- A user correction persists and is respected on later imports.
- Search and related-entity navigation work from every linked surface.
- Tests cover false-positive prevention, duplicate edge cases, user corrections, classifier failure, and offline/deterministic fallback. Update status; hand off to Prompt 9.
```

## Prompt 9 — Build the research and resource experience inside Learn, Vault, and Search

```text
Build the user-facing research and curated-resource experience using the canonical data model, importer, and classifier from Prompts 6–8. Do not create another Library store.

LEARN:
- Add a first-class Research & Resources discovery experience within Learn.
- Make it easy to browse all saved sources, research packs, topic collections, learning domains, skills, courses, books, videos, papers, documentation, and imported files.
- Provide views for Continue, Recently Added, Research Packs, Topics/Domains, Saved for Later, and items needing classification review where these views are useful.
- Resource detail must show source provenance, citation, type, author/publisher/date where known, original link/file, notes/highlights, linked domains/skills/goals, classification rationale, and research-pack membership.
- Research Pack detail must show the research question, scope, synthesis, claims/findings, source list, citations, contradictory evidence, uncertainty, open questions, and user notes.
- Allow add/remove from a pack, link/unlink destination, edit metadata, mark status, add notes, and open original source.

VAULT:
- Show saved resources and research collections as references to canonical resource IDs.
- Keep private notes, journal, and locked records protected. Do not expose private content in Learn summaries unless intentionally shared by the user.

GLOBAL SEARCH / DISCOVERY:
- Search title, author, source, URL, topics, tags, descriptions, notes when permitted, research-pack names, claims, and linked entities.
- Provide filters that remain compact: type, domain/topic, collection, status, and source role. Use a filter sheet or collapsible advanced filters rather than a tall wall of chips.
- Make result actions contextual: open resource, open pack, continue learning, add to collection, or review classification.
- Preserve exact navigation destinations and query state on back.

Add resource capture from empty states and related screens, but avoid redundant Add buttons everywhere. Provide one global action and a small number of contextual shortcuts.

Research integrity:
- Make citations visible and openable.
- Visually distinguish source text, user notes, generated summaries, and inferred suggestions.
- Display publication/access dates only when known.
- Indicate uncertainty, missing metadata, inaccessible sources, and claims with insufficient support.
- Do not present generated synthesis as authoritative evidence.

Acceptance criteria:
- A resource can be captured, classified, found in Learn, opened from Vault, searched globally, and linked to a goal/domain without duplication.
- A Research Pack can be opened and audited back to its sources.
- Search is native, relevant, filterable, and preserves navigation state.
- Narrow layouts and larger type scales remain usable.
- Update screen coverage and implementation status; hand off to Prompt 10.
```

## Prompt 10 — Rebuild QA Lab around real runtime behavior

```text
Replace the current QA Lab's over-reliance on static/source-text checks and synthetic engine probes with a layered, evidence-producing quality system. Do not delete useful unit tests; put each test at the correct layer and make coverage claims honest.

Begin by auditing FeatureTestRegistryEngine, SelfTestEngine, DeviceSelfTestRunner, SelfTestSection, CairnUiTestDriver, all androidTest suites, Robolectric Compose tests, scripts/quality, run-aggressive-emulator-chaos.sh, run-cairn-emulator-exploration.sh, generate-bug-report.py, GitHub Actions workflows, and current bug-report synchronization. Record what each mechanism actually verifies.

Core architecture must distinguish:
A. Unit/domain verification — deterministic rules, reducers, validators, calculations, migrations.
B. Compose/Robolectric UI verification — component behavior and state rendering in a controlled test host.
C. Android instrumentation / emulator verification — real app navigation, input, OS permissions, lifecycle, persistence, process death, alarms, files, share intents, lock behavior, and Android APIs.
D. Model-based exploratory verification — safely explore real routes and visible enabled controls using the accessibility/Compose semantics tree, state-aware action adapters, and reproducible random seeds.
E. Visual verification — screenshots plus layout-bound, clipping, overlap, contrast, and overflow analysis.
F. User/device self-inspection — safe diagnostics and guided checks available in the installed app. Be explicit about which tests require external instrumentation; the app must not pretend that an in-process self-test can fully automate its own UI.

Build a route/feature contract registry generated or checked against the actual app route enum and GrowthHub enum. Each contract must include:
- Exact route/hub identity and expected screen title/content anchor.
- Required interactive controls and expected semantics labels/roles.
- Expected navigation destination for important actions.
- Critical state transition and persistence expectations.
- Empty, loading, error, locked, and permission-denied behavior.
- Destructive or privacy-sensitive action restrictions.

Runtime UI tests must:
- Launch the actual app and navigate to exact destinations.
- Assert the correct screen identity and meaningful feature-specific content.
- Interact with required controls and assert the resulting state/destination, not merely that the process is alive.
- Create/edit/complete/delete controlled fixture records where appropriate and verify exact IDs and values.
- Verify navigation away/back, recreation, cold relaunch, and actual `am kill` process death after creating real data through the UI.
- Verify deep links: valid links open the intended destination; invalid/malicious links safely fall back.
- Test permission denied, unavailable external provider, offline state, empty data, corrupted fixture, and interrupted operation.

Strict testing rules:
- Eliminate silent `*IfPresent` success paths for required controls. Missing required controls must fail with an informative UI snapshot.
- Replace vacuous `hasText("")`, generic route text checks, source-keyword pseudo-tests, and assertions that encode known wrong behavior.
- A test must not pass because it did not find the target or because an interaction was skipped.
- Keep pure domain tests on JVM; use scarce emulator time for actual Android boundaries and UI journeys.
- Every suite reports passed, failed, skipped, blocked, and not-run counts separately. Zero executed tests is never CLEAN.
- Preserve a clear distinction between app defect, test-harness defect, environment/infrastructure failure, and inconclusive observation.

QA Lab UI:
- Show coverage by actual screen/feature and verification layer.
- Show last run, device/build, route coverage, pass/fail/blocked/inconclusive, evidence, and known untested areas.
- Allow safe on-device diagnostics and export. Do not claim exhaustive discovery.
- Make every finding openable with evidence and repro details.

Acceptance criteria:
- Every current route and GrowthHub has a contract.
- Required UI controls cannot silently disappear without failing their owning test.
- Actual user journeys and process-death persistence tests exist.
- Test reports disclose skipped/unexecuted checks and environment blocks.
- Existing static checks remain clearly labeled as static signals, not runtime proof.
- Emulator exploration cannot report CLEAN when APK build, test installation, route coverage, or exploration did not run.
- Update status and hand off to Prompt 11.
```

## Prompt 11 — Add state-aware exploration, visual regression, accessibility, and device matrix

```text
Extend the new QA architecture with real exploratory and visual/device verification. This phase must find problems an ordinary user would notice, not merely execute a fixed list of synthetic checks.

STATE-AWARE EXPLORATION:
- Explore every route and GrowthHub using the actual UI semantics tree and visible controls.
- Build a bounded action graph: tap tab, open details, expand/collapse, enter text, choose options, scroll, go back, switch filters, create a controlled record, edit, complete, navigate away/back.
- Use deterministic seeds and persist every action sequence so failures can be replayed.
- Respect action safety: run against isolated QA data; destructive actions are permitted only for records created by the test. Never wipe or mutate real user data.
- Check for crashes, ANRs, hangs, blank/incorrect routes, unresponsive controls, stuck loading, duplicate submit, state mismatch, missing feedback, keyboard obstruction, focus loss, and data corruption.
- Record screenshot, semantics tree, active route, action, prior/next state, logcat delta, and reproduction seed at each failure.
- Apply invariant checks to real state after actions (unique IDs, valid references, valid time ranges, no duplicate canonical resource IDs, safe lock state, consistent task/block links).

VISUAL REGRESSION:
- Capture every route at approved viewport/device profiles, not only the home screen.
- At minimum test narrow Android widths around 360dp, common phone width around 390dp, a larger phone width, and a tablet/expanded layout. Use actual available emulator profiles and report unsupported configurations honestly.
- Test light and dark mode, default and larger font scale, portrait and landscape where supported, keyboard visible on forms, empty and populated data, and long localized/user-provided text.
- Detect horizontal overflow, clipped text, overlapping controls, content behind system bars/navigation, off-screen primary actions, compressed touch targets, broken scroll containers, image aspect issues, and unreadable contrast.
- Use screenshot diffs as evidence, but combine them with layout bounds and semantic checks. A pixel diff alone must not determine pass/fail when rendering noise is expected.
- Store approved visual baselines by app version/device profile and require explicit review for baseline updates. Never auto-approve a changed screenshot just because the test ran.

ACCESSIBILITY:
- Validate TalkBack semantics and traversal order for all primary screens and key dialogs.
- Check minimum target size, content descriptions, roles, selected/checked state, focus behavior, heading hierarchy, contrast, text scaling, reduced motion, and keyboard use.
- Avoid accessibility labels that are duplicated or ambiguous across simultaneous controls.

DEVICE / OS MATRIX:
- Cover the minimum supported API plus representative current Android APIs. Derive the actual min SDK and CI matrix from Gradle; do not assume API levels without inspection.
- Exercise lock/recreate flows, share intents, file picker, runtime permissions, notification/alarm permissions, process death, and OEM-sensitive behavior on the relevant profiles.
- Keep app defects separate from emulator/OS noise; recovered external OS dialogs must be recorded as infrastructure warnings, not silently ignored.

Acceptance criteria:
- Every route has screenshot and layout evidence for the required profiles.
- Exploratory failures are deterministic and replayable.
- No destructive action can affect real user data.
- Visual regressions identify the exact screen, device, bounds, and screenshot.
- Accessibility defects are individually reported with route and semantics evidence.
- The QA summary exposes coverage gaps and never claims “all bugs found.”
- Update status and hand off to Prompt 12.
```

## Prompt 12 — Build actionable bug reporting, deduplication, and regression closure

```text
Complete the QA Lab by making defects actionable and reportable. The system must let both automated QA and a real user submit an issue with enough evidence to reproduce it, while avoiding the current failure mode of creating many duplicate, low-quality GitHub issues.

USER REPORTING:
- Provide a “Report a problem” action accessible from every screen through a consistent menu/action, without obstructing normal use.
- Capture the active route and sub-area, app version/build SHA, Android version, device model, screen size/density, relevant sanitized app logs, and a screenshot only after explaining what is included.
- Let users state expected behavior and actual behavior, add reproduction steps, and select a category (visual/layout, navigation, data loss, broken action, performance, accessibility, other).
- Provide optional screen recording only with explicit consent; never capture in the background.
- Redact PINs, authentication tokens, API keys, private journal/notes, financial details, personal identifiers, notification contents, and any other sensitive payload by default. Never attach raw database files or full app state by default.
- Preview the report before submission. Support local save, copy/share/export, and GitHub submission only when configured and explicitly initiated.
- Allow the user to remove attachments or redact text.

AUTOMATED REPORTS:
- Every automated finding must include category, severity rationale, exact build/commit, route/hub, device/API, reproducible steps or test name, expected vs actual, evidence links, screenshot/semantics excerpt, stack trace/log excerpt when relevant, and whether it is confirmed, suspected, static-only, blocked, or inconclusive.
- Avoid assigning CRITICAL to every compile/diagnostic line. Severity must reflect user impact and reachability.
- Preserve complete compiler/test output in artifacts; summaries may be concise but must link to the full logs.

DEDUPLICATION / TRIAGE:
- Use stable fingerprints based on normalized exception/stack signature, failing assertion/contract, normalized route/action sequence, and relevant environment; line numbers alone must not create a new fingerprint.
- Group multiple symptoms from one root compile break or cascading failure into a parent incident with child evidence rather than opening one issue per cascade line.
- Before creating a GitHub issue, search for an open matching fingerprint. Update the existing issue with new run evidence and affected versions instead of creating duplicates.
- Track recurrence, first seen, last seen, affected commits, and verified-fixed SHA.
- A defect closes only after the relevant regression test passes on the fixed revision and the issue's verification conditions are met. A clean unrelated CI run must not close it.
- Separate source/static warnings, unit failures, compile failures, app runtime failures, test-harness failures, infrastructure failures, and user-submitted reports.

QA LAB EXPERIENCE:
- Dashboard shows actionable defects by severity and confidence, new vs recurring, route/feature, evidence completeness, and verification status.
- Every row opens a detail view with reproduction, screenshots, logs, affected screen, fix status, related test, and export/share action.
- User reports should be easy to review and should not be silently sent to GitHub.
- Add a local issue inbox and an explicit export or submit action. Do not require a GitHub token merely to file a local report.

Acceptance criteria:
- A user can report a broken button from any screen and submit a sanitized, reviewable report.
- An automated UI failure produces a reproducible issue with screenshot, semantics, route, device, and action sequence.
- Repeated identical failures update one issue/fingerprint rather than spamming GitHub.
- Cascading compiler errors are grouped by root cause where possible.
- “Fixed” requires a passing regression on the candidate fix, not only a code change.
- Sensitive data is absent from default reports and redaction tests prove it.
- Update status and hand off to Prompt 13.
```

## Prompt 13 — Product-wide integration, regression closure, and “cut the fat” pass

```text
This is the explicit simplification phase. The comprehensive capabilities have now been built. Audit the whole product and remove unnecessary complexity without reducing useful capability or deleting user data. Do not perform a visual redesign from scratch.

Review the current product against the route inventory, design principles, research-resource workflow, QA contracts, and bug register. Identify unnecessary complexity by evidence: duplicated actions, duplicate state, repeated content, unused components, unreachable destinations, redundant filters, overlong headers, excessive cards, over-nested navigation, duplicate search fields, competing primary actions, needless confirmation steps, inconsistent labels, dead code, repeated model projections, expensive recomposition, and fragmented resource ownership.

CUT THE FAT — UX:
- One clear primary action per context; retain secondary actions only when genuinely useful.
- Remove repeated CTA clusters and duplicated summaries.
- Reduce unnecessary Growth nesting and repeated 14-area navigation.
- Use a compact default filter set and an advanced filter surface only when needed.
- Keep whole-life context informative and connected, not a wall of metrics or badges.
- Preserve the selected editorial/natural/action-focused visual language. Do not remove meaningful whitespace or readability just to fit more cards.
- Keep empty states helpful and direct; never send users to an unrelated screen merely to perform the obvious next action.
- Remove only controls or labels proven to be duplicate, misleading, orphaned, or unused.

CUT THE FAT — CODE / ARCHITECTURE:
- Identify oversized screen files and split by cohesive feature responsibilities, not arbitrary line counts.
- Consolidate duplicated Compose primitives, state transformations, navigation helpers, formatters, and resource adapters where ownership is clear.
- Remove dead code only after repository-wide reference analysis and tests; preserve migration/serialization compatibility and intentional legacy compatibility paths.
- Avoid premature abstraction, generic frameworks used once, unnecessary dependencies, duplicate caches, and global mutable state.
- Optimize recomposition, list keys, derived state, image/file loading, and search indexing based on profiling or measured behavior.
- Keep domain logic out of composable functions and keep rendering separate from persistence/network operations.
- Do not weaken test coverage to speed up CI. Move tests to the correct layer and reduce duplicated work instead.

INTEGRATION / RELEASE QUALITY:
- Run every route/feature contract, user journey, visual regression, accessibility, persistence/process-death, resource import, classification, and reporting suite.
- Verify native Android and web companion consistency.
- Verify backups, import/export, old schema migration, restore, and corrupted-state recovery.
- Review open GitHub QA issues and group duplicates; do not bulk-close anything without evidence or owner authorization.
- Verify performance on real representative data volumes and low-end/narrow-screen profiles.
- Produce a final screen coverage report, UX defect closure report, QA trust report, research/resource workflow report, performance report, and remaining-risk register.

Acceptance criteria:
- No useful capability from the bulk implementation has been removed.
- Fewer unnecessary navigation steps, duplicate actions, repeated summaries, and redundant UI components.
- No regression in screen coverage, accessibility, data integrity, resource provenance, or QA sensitivity.
- All remaining known defects are listed with severity, reproduction, owner, verification status, and reason they remain open.
- Every claim of “verified” links to a test/run that actually passed on the candidate revision.
- Update `docs/implementation/CAIRN_IMPLEMENTATION_STATUS.md` with final architecture, coverage counts, measured improvements, test results, and unresolved risks.
```

---

# Recommended execution order at a glance

| Order | Prompt | Main outcome |
|---:|---|---|
| 0 | Restore build baseline | Reliable compiler, lockfile, and CI starting point |
| 1 | Whole-repository UX architecture | Complete route map, UX audit, design contract |
| 2 | Hybrid design system | One shared visual language and component foundation |
| 3 | Primary workspaces | Today, Plan, Learn, Vault, You |
| 4 | Growth, Money, Time Blocking | Connected specialist workspaces across every Growth hub |
| 5 | Supporting routes and web parity | Reflect, Insights, Settings, AI, Plugins, Reminders, overlays |
| 6 | Canonical research/resource model | Traceable resources and Research Packs |
| 7 | Universal capture and import | Share Sheet, URL, files, Markdown, bulk research packs |
| 8 | Intelligent classification | Evidence-aware automatic categorization and routing |
| 9 | Learn, Vault, and Search UX | Full resource discovery and research experience |
| 10 | QA Lab runtime architecture | Real route and behavior contracts |
| 11 | Exploratory, visual, accessibility QA | Device-realistic defect discovery and replayable evidence |
| 12 | Bug reporting and deduplication | Actionable user reports and reliable issue lifecycle |
| 13 | Cut the fat | Remove complexity only after the full system works |

**Important:** If any phase exposes a blocker in a prior phase, fix that blocker first and re-run its acceptance tests. Do not continue building on a broken foundation or mark a phase complete merely because code was written.
