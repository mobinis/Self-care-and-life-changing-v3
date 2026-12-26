
# Cairn — Repository Teardown, Cleanup and Rebuild Mandate

**Owner instruction:** The existing preview and many parts of the current app are to go. Rebuild the product on the viable native Android skeleton. Do not equate “already implemented” with “belongs in the final product.”

---

## 1. Governing decision: controlled teardown, not preservation of the current product

The agent must perform a whole-repository, whole-app investigation and then remove, consolidate, replace or rebuild anything that does not serve the approved product blueprint.

The required result is:

- One coherent native Android application.
- One navigation model: Today, Plan, Learn, Vault, You.
- One canonical record owner per data family.
- One learning engine, one recall queue, one progress/evidence model, one task/planning model, one notification policy and one privacy policy.
- No current React/Vite preview/companion.
- No obsolete hub maze, duplicate modules, developer-only consumer screens, misleading demo data or abandoned infrastructure.
- No lost personal data.
- No broken release, build, backup, restore, alarm or privacy guarantees.

Do not simply add the new product on top of the old one. The goal is to reduce the amount of active code and mental models while increasing actual product capability and reliability.

## 2. Repository snapshot and verified context

Repository: `mobinis/Self-care-and-life-changing-v3`

The current `main` commit was observed as:

- Commit: `36bc1a9a6bac8c2ff003febc96edd8f77bddbb09`
- Commit date: `2026-12-25T10:18:51Z`
- Commit message: `fix(qa): correct nav_bar_clipping to flag only controls beyond the safe edge`
- Parent: `510c1591443d933d4a0710971f096d4a5fe7e44e`
- Tree inventory: 904 paths at the time of inspection.

Important files present at that snapshot:
- `AGENTS.md`
- `README.md`
- `docs/product/IDEAL_END_PRODUCT_BLUEPRINT.md`
- `docs/product/PRODUCT_PURPOSE_AND_GOALS.md`
- `docs/product/integration_v4/WHOLE_LIFE_INFORMATION_ARCHITECTURE.md`
- `docs/product/integration_v4/CURRENT_APP_FEATURE_INVENTORY.md`
- `docs/product/integration_v4/CANONICAL_DATA_OWNERSHIP.md`
- `docs/product/integration_v4/FEATURE_REQUIREMENTS_TRACEABILITY.md`
- `docs/product/integration_v4/CURRICULUM_AND_CONTENT_GAP_REGISTER.md`
- `docs/product/integration_v4/IMPLEMENTATION_ROADMAP_AND_TEST_GATES.md`
- Native Android build: `native/`
- React/Vite workspace: `src/` plus root JS/Bun support.

**This snapshot is a starting point only.** Before changing anything, OpenCode must fetch/inspect the live checkout and record the exact current commit, uncommitted changes, branch and file inventory. Do not assume the snapshot above is still the active local workspace.

### 2.1 Existing native foundation to preserve unless disproven

The repository's `AGENTS.md` records the following stack:

- Native Android app under `native/`.
- Package/application identity: `io.github.mobinis.cairn` (namespace `com.selfcarehero.nativeapp`).
- Kotlin `2.0.21`.
- AGP `8.7.3`.
- JDK `17`.
- `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`.
- Jetpack Compose / Material 3; UI is described as 100% Compose.
- Compose BOM `2024.12.01`, Material 3 `1.3.1`.
- Navigation Compose `2.8.4`.
- Room `2.6.1`, schema version `5` at the documented baseline.
- DataStore Preferences, WorkManager and Android Keystore-backed encryption.
- PIN/biometric lock and Direct Boot alarm storage are present in the current architecture.
- Release R8 shrinking/minification is enabled in the documented configuration.
- Existing JUnit, coroutine test, Room testing, Robolectric, Android instrumentation and Android Lint infrastructure.

The native foundation is the rebuild base. Do not replace Compose, navigation, persistence or the toolchain simply because another framework is fashionable. First establish actual reliability, compatibility and maintenance evidence.

### 2.2 Repository metrics reported in the dated inventory

`CURRENT_APP_FEATURE_INVENTORY.md` reports an on-disk inventory dated 2026-12-22:

| Area | Reported baseline | Interpretation |
|---|---:|---|
| Native main Kotlin | 195 files / 194,468 LOC | Large existing implementation; audit each subsystem rather than rewriting all blindly |
| Native JVM tests | 110 files / 1,120 `@Test` | Test count is not proof of behavioral coverage |
| Native Android tests | 13 files / 87 `@Test` | Must inspect actual scenarios and reliability |
| Web companion | 54 TS/TSX files / 31,503 LOC | To be deleted with preview-only support |
| Web tests | 14 files / 69 cases | Remove with web preview after porting any unique content |
| Room | v5 / 13 tables | Distinct from `AppState.v` |
| AppState | `v = 23`, 117 fields | Large serialized state; audit authoritative ownership and duplication |

These counts are staleable and must be recomputed locally before cleanup. Do not use LOC as a quality metric by itself.

### 2.3 Known complexity hotspots from the dated inventory

| Existing area | Reported size/issue | Required action |
|---|---:|---|
| Plugin/builder stack and UI/bridges | about 28,717 LOC core; about 30,447 LOC including host bridges | Audit; retire legacy builder/IDE and coupling if not needed for the approved consumer product |
| AI infrastructure/harness | about 13,542 LOC | Remove embedded developer harness/swarm/MCP/app-wide control; replace only with bounded optional user-facing AI Gateway where needed |
| Time-blocking UI/VM | about 11,167 LOC | Preserve correct scheduling/alarm logic; redesign and simplify UI rather than retaining dial/wave clutter |
| Fieldbook | about 8,812 LOC | Preserve unique playbook content and behavior, merge into Vault Playbooks, delete duplicate wrapper/system |
| Life Atlas | about 3,598 LOC | Preserve useful 12-realm/120-blueprint content and records, merge into Vault Life Ledger, delete duplicate wrapper/hub |
| English Studio | about 7,758 LOC | Preserve and improve; keep distinct from general Communication |
| Personal Development | about 8,369 LOC | Preserve useful curriculum/scenario/assessment content, move to shared learning architecture |

### 2.4 Known architecture and data risks

The repository's proposal/inventory documents identify these as observed or unresolved at the snapshot:

- 12 current `SanctuaryRoute`s and 14 `GrowthHub`s create navigation sprawl.
- Large `AppState` serialized into `state_vault` is mixed with normalized Room tables and companion stores.
- Tasks duplicated between `connectedTasks` and unscheduled `timeBlocks`.
- Goals duplicated across `connectedGoals`, `roadmapGoals`, `futureHorizonPlans` and related structures.
- Time-block data split between `timeBlocks`, `connectedTimeBlocks`, `time_blocks` and active timer state.
- Habits, routines and systems spread across AppState structures.
- Learning paths spread across courses, becoming pathways, English Studio and learning ecosystem models.
- Exercises and assessment attempts split across different stores.
- Two SM-2 public APIs (`SM2Algorithm` and `SpacedRepetitionEngine`) and multiple recall queues.
- XP/coins and mastery/competence models coexist without a single evidence standard.
- Resource metadata and video progress are split.
- Fieldbook and MindMap notes are not unified with Life Atlas or Quick Notes.
- Journal has multiple mirrors/caches and must remain private/AI-isolated.
- Relationship contacts and the entity `RelationshipEngine` have a naming/concept collision; they are different things.
- Life Atlas data is isolated from Fieldbook and Plan.
- User profile fields exist in both AppState and DataStore.
- Alarm state has multiple representations plus Direct Boot mirrors; alarm invariants must not be casually removed.
- `EntityRelationEngine` repair/cascade coverage is documented as incomplete for several record families.
- Theme code imports legacy plugin types; approximately 25 imports depend on `plugins.*` in the documented inventory.
- `.clx` universal learning package loader is documented as missing.
- Some repository documents disagree about current finance/venture implementation status. One ownership matrix describes a populated `moneyPillar` with accounts/transactions/ventures/leads/deliveries; feature traceability describes the ledger and venture capability as missing. **Resolve this discrepancy by reading actual models, repositories, UI, persistence, and behavioral tests. Do not assume either document is correct.**
- `README.md` and dated inventory report different test/file metrics. Treat live tests and generated reports as authoritative, not stale README counts.

### 2.5 Demo and clutter candidates recorded by the inventory

The dated inventory says these were still present:

- `bloomquest-release.zip`
- `BloomQuest-Restored-Checkpoint-Android.zip`
- root `app/` directory
- `checkpoints/` directory
- root web preview/dependency files such as `package.json` and `bun.lock` (confirm actual current tree)
- seven sample cartoon MP4 URLs (Big Buck Bunny / For Bigger Blazes / Elephants Dream / Tears of Steel) seeded under unrelated self-care/learning titles.

These are explicit cleanup candidates. Verify references/build dependence first, extract any unique required content or recovery data, then remove. Fake media seeds must not remain presented as real learning resources.

---

## 3. Required repository-wide audit before edits

OpenCode must inspect the complete repository, not only the files it plans to edit.

### 3.1 Inventory each tracked and untracked path

Produce `docs/rebuild/REPOSITORY_DISPOSITION_LEDGER.md` with one row per meaningful path or tightly grouped generated/build path:

- Exact path/pattern.
- Type: production code, data/content, design, docs, test, build/CI, generated, archive, preview, experimental, unknown.
- Current consumers/dependencies.
- User-facing workflow supported.
- Data owned or migrated.
- Test coverage and test quality.
- Current health: working, broken, partial, duplicate, dead, unknown.
- Blueprint target owner.
- Disposition: KEEP, FIX, MERGE, REPLACE, MIGRATE-THEN-DELETE, DELETE, ARCHIVE-TEMPORARILY, INVESTIGATE.
- Reason and evidence.
- Regression/migration verification required.

No “misc junk” blanket deletion. Every meaningful removal must be traceable. Generated build outputs and caches can be removed by policy, but source, user data, unique learning content, credentials, keys and backup fixtures require explicit handling.

### 3.2 Inspect actual application behavior

Audit every screen, route, dialog, overlay, menu, navigation path, ViewModel, repository, engine and storage path. Use UI automation/emulator/manual device inspection when available. Include:

- Navigation reachability and Back behavior.
- Misplaced, duplicate, orphaned or misleading UI.
- Dead buttons, inert controls and fake actions.
- Broken/partial screens and flows.
- Empty/loading/error/offline/locked/permission states.
- Responsive layout, small screens, 2.0× font scaling and TalkBack.
- State persistence across process death and device restart.
- Actual workflow integration, not source-code presence.
- Performance, ANR, memory and recomposition hotspots.
- Privacy leakage in search, notifications, logs, screenshots, backups and AI context.

### 3.3 Root-cause-first debugging

For every discovered bug record the 11 points already required in `AGENTS.md`:
1. Observed behavior.
2. Expected behavior.
3. Reproduction conditions.
4. Root cause.
5. Underlying mechanism.
6. Impact.
7. Consequences if unfixed.
8. Related scope.
9. Correct fix and alternatives.
10. Verification evidence.
11. Regression prevention.

Never fix symptoms by deleting or weakening tests, arbitrary sleeps/retries, catch-and-ignore, disabling lint/security gates, or fake-green assertions.

---

## 4. Explicit deletion mandate: current preview and its support

### 4.1 Delete the React/Vite preview/companion

The user explicitly requires deletion of the current preview. Remove the web companion/preview as a product and remove preview-only supporting infrastructure, including after auditing for uniquely valuable content:

- `src/` React application (54 TS/TSX files in the dated inventory).
- Root `package.json` and scripts that exist only for the preview.
- `bun.lock` if it exists only for the preview workspace.
- Web-only test files and preview-specific fixtures.
- Vite, React, Tailwind and web preview configuration that has no native/build/documentation purpose.
- Web-only CI workflows/jobs and preview deployment steps.
- Preview-specific README sections and architecture claims.
- Visual fidelity/preview tooling that exists solely to maintain the web mirror.

**Before deletion:** identify unique content in the web companion (the inventory specifically mentions `src/data/lifeSkillsPlaybook.ts`) and port useful playbook entries into the canonical native Vault/Playbooks or curriculum source. Verify parity and provenance, then delete the web copy. Also inspect other web-only data and port unique useful content where appropriate.

Do not leave the preview alive under a renamed directory, hidden route, separate package or “temporary” public demo. This product is native Android-first.

### 4.2 Static website and GitHub Pages

Inspect `docs/site/` and the Pages workflow separately. If it exists only to advertise or preview the obsolete prototype and has no approved product/documentation purpose, remove it and its deployment workflow. If it contains useful documentation, migrate the documentation into `docs/` first. Do not retain a second product UI or web companion in the name of documentation.

### 4.3 Preview deletion acceptance

- No production or preview React/Vite application remains.
- No root package scripts or lockfiles remain solely to build/test the deleted preview.
- No CI job attempts a web preview build.
- No documentation claims a web companion is part of Cairn.
- All unique useful web-only content is migrated and verified.
- Native Android build, tests, lint and installation still work.

---

## 5. What to preserve, consolidate, replace or remove

### 5.1 KEEP and strengthen (subject to live verification)

- Native Android Gradle project and application ID.
- Jetpack Compose UI foundation, Material 3, current stable navigation and existing toolchain unless evidence requires a controlled change.
- Room/DataStore foundation while resolving ownership and migration.
- Android Keystore, encrypted journal, PIN/biometric lock, `FLAG_SECURE` and privacy protections that pass tests.
- Offline-first capability and user-controlled backup/export/restore.
- Direct Boot alarm and reminder reliability if used by the user; preserve minimal protected Direct Boot storage and lifecycle guarantees.
- Proven scheduling logic: DST, overnight split, alarm synchronization, estimated vs actual time.
- Unique lessons, exercises, scenarios, scripts, playbooks, resources, user data and artifacts.
- Useful English curriculum and TTS.
- Useful psychology, social, habits, emotion and critical-thinking curriculum.
- Useful workout/body logs and templates.
- Useful user-facing optional BYOK/AI functionality only after security and permission audit; replace legacy internals with a bounded gateway if needed.
- Engineering lessons, regression tests and repository-level coding-agent instructions.

### 5.2 MERGE into canonical destinations

| Current concept/system | Final home | Required migration |
|---|---|---|
| `SanctuaryRoute.TODAY` | Today | Retain primary function, remove coin/shop clutter and duplicate panels |
| `TIME_BLOCK` | Plan → Day/Week and Today preview | Retain engine; redesign noisy UI; keep alarms and time invariants |
| `GROWTH` and 14 `GrowthHub`s | Learn, Vault and You | Dissolve hub maze; route each useful function to its canonical destination |
| `INSIGHTS` | You → Competence/Insights | Replace vanity XP-only display with six progress dimensions and evidence |
| `REFLECT` | Vault → Journal | Keep private encrypted journal, AI isolation and process-death durability |
| `URGE` | Today Calm Reset + Vault Playbook | Keep useful reset tools; no separate root navigation route |
| `SETTINGS` | You → Settings | Integrate preferences, modules, backups, alarms, privacy and lock |
| `REMINDERS` | Global reminder sheet + Plan | One authoritative reminder engine; preserve Direct Boot where required |
| `AI_HUB` | You → AI Gateway (optional) | Remove developer harness UI; bounded task-based AI only |
| `PLUGINS`, `PLUGIN_EDITOR`, `PLUGIN_DETAIL` | No consumer-facing legacy builder | Migrate useful user-authored content/data; retire old IDE/route system unless a future approved need exists |
| `DOMAINS` | You → Life Map/Competence | Separate whole-life assessment from skills and goal planning |
| `SYSTEMS` | Today essentials + Plan routines/systems | One routine/habit model |
| `THINGS_LEARNED` + `RECALL` | Learn → Practice/Recall | One recall queue and scheduler |
| `ROADMAP` | Plan → Horizon/Projects | One Goal → Project → Task hierarchy |
| `MINDMAP` | Vault → Notes/Concepts | Visual projection of canonical concept graph, not a separate store |
| `BODY` | Vault → Life Ledger + Plan | Merge logs, workouts and records without duplicate trackers |
| `STUDIO` / Becoming Studio | You → Competence and Learn → Paths | Preserve pathway/user links in canonical model |
| `LAB` | Learn experiments or Venture hypotheses | Separate learning experiment from business opportunity |
| `LIBRARY` | Learn resources/videos + Vault resources | Unified resource model, timestamp notes and honest sources |
| `EXPLORATION` | Vault Inbox/Ideas → Plan when promoted | Preserve idempotent conversion behavior |
| `COMPOUNDING` | You → Insights | Real consistency/evidence, no XP compounding substitute |
| `VIRTUES` | You → Values | User-defined values, non-prescriptive |
| `LIFE_ATLAS` | Vault → Life Ledger | Preserve useful 12 realms/120 blueprints and user records |
| `Fieldbook` | Vault → Playbooks | Port unique guide content, use logs, cue pins and practice links |
| English Studio | Learn → Paths / dedicated English path | Keep distinct from general communication |
| Personal Development ecosystem | Learn → Paths / curricula | Extract into shared subject-independent learning model |

### 5.3 REPLACE

- Replace fragmented AppState + Room + companion mirrors with clearly owned canonical records and explicit projections.
- Replace duplicated goal lists with Goal → Project → Task and Milestone hierarchy.
- Replace split time-block state with one canonical TimeBlock owner and distinct estimated/actual values.
- Replace multiple learning stacks with one curriculum/lesson/package engine.
- Replace two SM-2 APIs and fragmented queues with one recall scheduler/queue.
- Replace XP/coins-centric progress with activity, completion, knowledge, skill, outcomes and consistency, backed by evidence.
- Replace fragmented resource metadata/playback state with one Resource/Bookmark/TimestampNote owner.
- Replace disconnected quick notes, Fieldbook and Life Atlas with Vault records and relationships.
- Replace scattered identity/profile fields with one canonical profile, keeping DataStore for UI boot preferences only.
- Replace inconsistent search with one privacy-aware offline search.
- Replace multiple reminder stores with one authoritative reminder/alarm model and necessary protected system mirrors.
- Replace old AI harness and Swarm/MCP/control registry with bounded optional AI Gateway only if the product needs it.
- Replace static Kotlin-only curriculum catalogs over time with validated portable `.clx` content packages; preserve existing content during conversion.

### 5.4 DELETE after verified migration or proof of no value

- Current React/Vite web preview/companion and preview-only build/test/deploy infrastructure.
- Duplicate screen wrappers, orphan routes, dead menus, inert controls and repeated modal systems.
- Legacy 14-hub navigation structure after target destinations and deep links work.
- Duplicate Fieldbook/Life Atlas product surfaces after content/data migration.
- Duplicate recall/SM-2 APIs after single engine parity is proven.
- Vanity XP shop, coins and redundant reward stores; optional cosmetic badges may remain but are not competence.
- Fake sample video seeds and misleading demo resources.
- Embedded consumer-facing self-test/developer panels such as `SelfTestSection`, if confirmed developer-only.
- Legacy plugin IDE/builder and unsafe plugin:// route infrastructure after decoupling and preservation of user-created content.
- Multi-agent swarm, MCP developer harness, whole-app control registry, in-app OpenCode CLI or other developer-facing agent machinery inside the consumer app.
- Duplicate AI UIs/dialogs and duplicate auth/config flows.
- Unused libraries, dead code, old assets, stale archives, duplicate package manifests and obsolete generated files.
- Root ZIP archives, old BloomQuest artifacts and stale checkpoint directories only after their content and recovery value have been inspected and retained if needed.
- Documentation that describes obsolete behavior as current; preserve decision history only in clearly labeled archive if useful.

### 5.5 Do not build unless separately approved

- A new general-purpose plugin IDE or user-built executable extension platform.
- Multiple agent/autonomy frameworks inside Cairn.
- A second web app.
- Social network, public leaderboard or account-sharing platform.
- Broad automation that can change goals, records or private data without confirmation.

---

## 6. Data-preservation and migration protocol

This is mandatory before any destructive cleanup or schema conversion.

### 6.1 Baseline and backups

1. Record current Git SHA, working-tree state, local changes and branch.
2. Build/verify current native application as far as the environment permits; capture exact blockers.
3. Identify every persistent store: Room tables, `state_vault`, `companion_stores`, DataStore, files, SAF content, encrypted journal, Direct Boot mirrors, local media, user-generated curriculum and attachments.
4. Create a verified encrypted backup/export using the app's actual backup format where possible; record checksum and restore test.
5. Preserve authentic Room v5 schema/fixture and AppState v23 fixture separately from synthetic tests.
6. Count records by family, relationship edges, attachment bytes and key data invariants. Do not expose private values in logs.
7. Test backup restoration into a clean test profile/device before migration.

### 6.2 Migration rules

- Schema version and serialized AppState version are distinct; document both.
- Never infer that Room v6 is safe merely because a proposal document recommends it.
- Design a source-to-target mapping for every data family.
- Resolve each current write owner and read owner before conversion.
- Preserve stable IDs, timestamps, source/provenance, relationships, user notes, attempts and artifacts.
- Migrate transactionally where possible; preserve a read-only legacy snapshot until parity has been proven.
- A corrupt/locked vault must go to explicit Recovery/LockedOrCorrupt UI; do not silently seed or overwrite the user's data.
- No migration may silently clear broken links or drop rows without a report and user-appropriate recovery path.
- Backups must include and restore encrypted Journal consistently with documented policy; never leak journal content to debug logs.
- Direct Boot alarm mirror must remain minimal and must never contain journal/private personal data.
- Re-import of learning packages must not overwrite progress or user-authored notes.

### 6.3 Migration verification

Use authentic old-version fixtures and test:
- Row counts and primary keys by family.
- Relationship/link parity and foreign-key integrity.
- Transaction and currency invariants.
- Journal encryption and lock behavior.
- Attachments/media path validity.
- Reminder/alarm schedules, time zones and Direct Boot mirror correctness.
- Reopen after process death and device restart.
- Backup → clean install → restore → full data parity.
- Upgrade from every supported schema version, including interrupted migration recovery.

Any failed parity test blocks deletion of the old store or legacy snapshot.

---

## 7. Architecture refoundation requirements

### 7.1 Canonical ownership

Use the explicit target owners in `03_DATA_MODEL_AND_INTEGRATION.md`. The app must not have several write APIs for the same entity. UI modules may have different projections; they may not own separate copies of the data.

### 7.2 Module boundaries

Prefer domain-oriented modules with one owner and clean interfaces. A possible package/module grouping (adapt to existing Gradle structure; do not create dozens of tiny modules unnecessarily):

- `core:designsystem` — typography, color, spacing, iconography, shapes, components, adaptive layouts.
- `core:database` / `core:persistence` — Room, migrations, DAOs, transaction boundaries.
- `core:security` — encryption, lock, permissions and privacy classification.
- `core:backup` — export, backup, restore, integrity checks.
- `core:search` — privacy-aware full-text index and retrieval.
- `core:notifications` / `core:alarms` — single reminder/notification engine and platform bridge.
- `core:relationships` — typed record links, integrity and cascades.
- `core:events` — append-only activity events.
- `core:learning` — curriculum, lessons, prerequisites, practice, recall and assessment.
- `core:competence` — capabilities, evidence and mastery projections.
- `feature:today`, `feature:plan`, `feature:learn`, `feature:vault`, `feature:you` — user-facing destinations.
- Domain subpackages for psychology, communication, English, wellbeing, finance, venture and other content.

Do not mechanically adopt this exact module count if it would destabilize the current Gradle build. Establish ownership and dependency rules first, then refactor incrementally.

### 7.3 State flow

- Room is the authoritative persistent owner for structured native domain data after a tested migration.
- DataStore holds lightweight preferences required for quick startup, not shadow copies of goals/skills/lessons/finance.
- ViewModels expose screen projections and execute commands through repositories/use cases.
- AppState may remain temporarily as a migration/export model or UI state aggregate, but it must not remain an uncontrolled second source of truth.
- Cross-domain events update projections via deterministic logic; prevent recursive cascades, duplicate event handling and silent data loss.

### 7.4 Relationship graph

Typed links with referential integrity; each link records source record, target record, relation type and provenance. Support cycle rules for prerequisite DAGs separately from general graph links. Deletion behavior must be explicit: restrict, cascade, detach or archive by relationship type.

### 7.5 Security and privacy

- Classify records: PUBLIC/GENERAL, PERSONAL, PRIVATE_VAULT, SENSITIVE_FINANCE, PRIVATE_PEOPLE, RECORDING/BIOMETRIC-LIKE, SECURITY_SECRET.
- Enforce at storage, repository, query, search, notification, logging, backup, export, AI and UI preview layers.
- Never store passwords or authentication secrets as plain text.
- Never write private content into crash logs, analytics, notification content or diagnostic snapshots.
- Use Android Keystore appropriately and fail closed when protected data cannot be unlocked/decrypted.
- AI context must be allow-listed, task-bounded and consent-gated.

---

## 8. Root-level cleanup and documentation governance

- Remove root clutter and stale archives after verification.
- Remove duplicated package managers/lockfiles; native Gradle is primary.
- Keep only scripts that directly support native build, static QA, tests, release and documented maintenance.
- Keep `AGENTS.md` engineering safeguards; update it to match the new product architecture and deletion decision.
- Do not remove `docs/engineering/ENGINEERING_LESSONS.md`, known regression tests or root-cause records simply because they are long.
- Replace conflicting product docs with this blueprint as the product source of truth; mark older proposals superseded, preserve useful technical evidence and decisions.
- Maintain `docs/rebuild/REPOSITORY_DISPOSITION_LEDGER.md`, `MIGRATION_MATRIX.md`, `FEATURE_TRACEABILITY.md`, `DELETION_LOG.md` and `VERIFICATION_LEDGER.md`.
- Every removed subsystem must have an entry: what was deleted, why, where its user data/content went, which references were removed, and which tests prove the remaining app works.

---

## 9. Cleanup order — do not remove dependencies prematurely

1. Freeze new feature expansion. Capture current baseline and dirty changes.
2. Inventory all repository paths, routes, stores, dependencies and workflows.
3. Identify unique content/user data in preview and legacy systems.
4. Verify backups and restore them.
5. Create canonical destination/migration matrix.
6. Extract useful content out of React/legacy silos.
7. Build/verify the smallest coherent native shell and owners required for data migration.
8. Remove React preview and preview-only CI/dependencies.
9. Consolidate navigation and duplicate domain functions incrementally.
10. Migrate old data to canonical owners and prove parity.
11. Remove legacy wrappers/engines/routes only after replacements pass the same workflows.
12. Remove dead assets and root clutter.
13. Run complete regression, privacy, backup/restore, accessibility and real-device QA.
14. Update documentation and verify no deleted symbols/paths remain referenced.

---

## 10. Definition of successful teardown/rebuild

- Current React/Vite preview/companion is gone, including its preview-only support.
- No parallel web app remains.
- Native Android application identity and viable skeleton remain intact.
- All valuable personal records, content, links, progress and attachments are preserved or explicitly accounted for.
- All legacy/duplicate subsystems have a documented disposition.
- No obsolete root navigation/hub maze remains.
- One canonical owner exists per data family.
- Search, capture, tasks, learning, evidence, reminders and privacy work end-to-end.
- Direct Boot/alarms, encryption, lock, backup/restore and other retained native guarantees pass their tests.
- No fake sample media, dead buttons, duplicate AI screens or abandoned developer UI remains in the shipped app.
- Build, test and lint failures are honestly reported; no tests are weakened to obtain a green result.
- The app is smaller in conceptual complexity, coherent in navigation and reliable in real use.
