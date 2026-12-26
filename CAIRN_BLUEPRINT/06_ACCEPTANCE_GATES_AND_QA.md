
# Cairn — Acceptance Gates, Workflow QA and Release Verification

**Purpose:** Define measurable completion. Code presence, screenshots and a green compile are not sufficient.

---

## 1. Status and evidence vocabulary

Every feature and gate must use exactly one primary status:

- **NOT SPECIFIED:** behavior is not defined.
- **DESIGNED:** purpose, data, interactions, placement and states are specified.
- **PLANNED:** owner approved it for implementation.
- **IMPLEMENTED:** code exists but integration/verification may be incomplete.
- **INTEGRATED:** connected to canonical records and shared systems.
- **TESTED:** required automated tests pass.
- **VERIFIED:** real user workflow/device behavior has been observed and recorded.
- **DEFERRED:** intentionally postponed with a reason and revisit condition.
- **REJECTED:** explicitly removed from the approved scope.

Do not use “done” as an ambiguous status. Each claim needs evidence: test name/report, screenshot, migration parity report, device checklist, log snippet with secrets removed, or reproducible workflow record.

## 2. Global gate requirements

Every feature must pass all relevant checks:

1. User problem and outcome are defined.
2. Purpose and non-goals are explicit.
3. Canonical data owner and repository boundary are defined.
4. Screen placement and navigation behavior are correct.
5. Visual design matches the design system and reference prompts.
6. Interactions work; no decorative/inert controls masquerade as buttons.
7. Data persists across process death and device restart where appropriate.
8. Relationships are valid and update correctly.
9. Progress uses the appropriate evidence model.
10. Search/retrieval behavior is correct.
11. Privacy class is enforced on all data access paths.
12. Offline behavior is defined and tested.
13. Accessibility works with TalkBack, large fonts and alternative controls.
14. Empty/loading/error/locked/permission/interrupted states are designed.
15. Backup/restore covers the feature's data where applicable.
16. Automated tests prove behavior rather than source text.
17. Regression prevention exists for previous defect classes.
18. Visual QA covers real device sizes and theme variants.
19. Documentation and feature register are updated.
20. Limitations and untested behavior are explicit.

## 3. Gate sequence

### G0 — Baseline truth and data safety

Pass only when:
- Current source SHA/branch/dirty work are recorded.
- Native build/test/lint baseline is reported honestly.
- All persistent stores and user data classes are identified.
- Backup/export is created and successfully restored in a clean test environment.
- Authentic historical schema/state fixtures are preserved.
- Release signing is fail-closed and secrets are not committed.
- Major CI/environment blockers have root causes or precise blockers.

### G1 — Preview deletion and repository cleanup

Pass only when:
- React/Vite preview and companion are deleted.
- All preview-only manifests, dependencies, scripts, tests, configuration and CI/deployment paths are removed.
- No hidden/renamed copy or web build remains.
- Unique useful web content is ported and tested.
- Fake media seeds and misleading sample content are removed.
- Junk/archive deletion log exists and source-of-truth docs are corrected.
- Native build/test/lint still work.

### G2 — Canonical data ownership and migration

Pass only when:
- Every core record family has one canonical write owner.
- Current state, event history and evidence are distinct.
- Duplicate stores/queues/APIs are removed for migrated families.
- Migration tested against authentic fixtures.
- Row, ID, relationship, attachment, financial, journal and reminder parity passes.
- Corrupt/locked state triggers explicit recovery, never silent seed overwrite.
- Backup/restore remains valid after migration.

### G3 — Five-area native shell and design system

Pass only when:
- Exactly five root destinations: Today, Plan, Learn, Vault, You.
- Global Capture and Search available consistently.
- All retained routes map to a destination or are intentionally retired.
- No 14-hub maze or duplicate root navigation remains.
- Design tokens/components are consistent.
- Light/dark, Simple/Balanced/Detailed, large fonts, reduced motion and accessibility foundations are tested.
- Back stack, process recreation and state restoration pass.

### G4 — Life OS and shared foundations

Pass only when:
- Capture persists and can be triaged later.
- Search retrieves authorized canonical records and respects privacy.
- Today is a projection of shared Plan/Learn/Vault data.
- Plan goal/project/task/time relationships are real and persistent.
- Life assessment supports uncertainty and not-assessed states.
- Vault notes/resources/playbooks/Life Ledger/Journal behave correctly.
- Privacy/lock/backup workflows pass.
- Reminder/alarms are reliable and have one logical owner.

### G5 — Learning OS

Pass only when:
- At least two substantially different subjects use the same engine.
- Prerequisite graph supports valid DAGs, alternative routes and cycle detection.
- Guided foundations, exploration and demonstrated-knowledge skips work as specified.
- Lesson template contains relevant instructional parts.
- Practice attempts and rubric snapshots persist.
- Recall queue uses one scheduler and remains manageable.
- Resource bookmarks/timestamp notes work.
- `.clx` validation rejects malicious/invalid packages; re-import preserves user progress.
- Existing English and Personal Development content survives conversion.

### G6 — Progress OS

Pass only when:
- Activity, completion, knowledge, skill, outcomes and consistency are separately represented.
- Evidence artifacts have provenance and privacy.
- A lesson completion does not automatically mark mastery.
- Capability state is evidence-gated and criteria are skill-appropriate.
- Historical changes remain visible.
- XP/gamification can be disabled and never changes competence.

### G7 — Whole-life domain implementation

Pass only when:
- All approved domains are discoverable and user can capture records for each.
- Each implemented domain uses shared canonical engines.
- Domain-specific workflows exist beyond a menu item.
- Communication and English remain distinct.
- Psychology and wellbeing safety boundaries are respected.
- Finance currency and personal/business invariants pass.
- Venture work connects to Plan/Learn/Money/People only through explicit links.

### G8 — Optional AI and advanced services

Pass only when:
- App remains fully usable without AI.
- Permission scope is inspectable and revocable.
- Journal/recordings/finance/People are not automatically included.
- Suggestions are reviewable and consequential writes require confirmation.
- Offline, provider error, invalid credential and cancellation states work.
- AI output is labeled; sources and uncertainty are visible where needed.

### G9 — Production readiness

Pass only when:
- Clean debug/release build as supported by available signing setup.
- All mandatory JVM/instrumentation/lint checks pass.
- Real-device lifecycle, alarms, security, accessibility and restore tests pass.
- Full workflows below pass.
- No critical privacy, data-loss, crash, ANR, navigation or interaction bugs remain.
- Visual QA passes all required screens/states.
- Release artifacts are reproducible and checksummed.
- Documentation states exact verified scope and remaining limitations.

---

## 4. End-to-end workflow matrix

| ID | Workflow | Setup | User actions | Required assertions |
|---|---|---|---|---|
| W-01 | Capture a thought | Empty Inbox | Open global capture, enter thought, save, leave screen, reopen Inbox | Item saved immediately; correct content/ID; no category required; survives process death |
| W-02 | Capture→task→Plan→Today | Inbox available | Capture task, classify, add due date, view in Plan, complete from Today | One canonical task; status/history correct; Today is a projection; activity event once |
| W-03 | Goal→project→task | No goal | Create outcome/goal, project, milestone, task and schedule block | Stable relationships; parent/child navigation; no duplicated goal object |
| W-04 | Life assessment | Domains exist | Assess one domain, mark another unknown, add confidence/note, compare dates | Unknown differs from low; history preserved; no auto-created task |
| W-05 | Learning from zero | Unfamiliar subject | Start subject, follow prerequisites, read lesson, diagram, examples, practice, teach-back, assessment | Foundation order visible; attempts persisted; competence only updates from assessment/evidence |
| W-06 | Explore/skip | Known subject | Explore advanced lesson, skip prerequisite with proof or mark gap | Free exploration allowed; gap visible; no silent mastery claim |
| W-07 | Personal error intelligence | English errors recorded | Repeat grammar/pronunciation error, review suggested foundation, complete drill | Correct prerequisite surfaced; targeted practice linked; original attempts retained |
| W-08 | Resource→knowledge | Resource URL/file | Save resource, add bookmark/timestamp note, link concept, practice | Resource has one ID; note and concepts link; source metadata retained |
| W-09 | Practice→evidence→skill | Capability exists | Complete exercise, submit artifact, assessment, inspect skill tree | Activity, assessment and evidence are separate; rubric snapshot immutable; stage criteria met |
| W-10 | Journal privacy | Journal locked | Search while locked; open only after unlock; create entry; lock; inspect search/notifications/logs | No leak in results/previews/logs/AI; encryption/lock verified; entry restored correctly |
| W-11 | Low-energy day | Several tasks due | Enable low-energy, select minimum actions, defer one, discard irrelevant one | No red debt; historical statuses correct; remaining commitments remain visible in Plan |
| W-12 | Interruption recovery | Active lesson and draft task | Kill process/restart/return after gap | Exact lesson/draft context resumes; manageable summary; no lost notes or guilt language |
| W-13 | Time scheduling | Existing events | Create overnight block, change timezone/DST scenario, reschedule, log actual time | Correct times, no overlap errors, estimated and actual distinct, reminders update |
| W-14 | Alarm/Direct Boot | Configured alarm | Reboot device, cross Doze/lockscreen conditions, inspect alarm and dismiss/snooze | Alarm delivery behavior matches supported OS; minimal Direct Boot data; no private leak |
| W-15 | Finance transaction | Multiple currencies | Create BDT transaction, transfer, commitment, budget, add another currency | No currency mixing; transfer not double-counted; expected/paid/received distinct; personal/business separated |
| W-16 | Venture execution | Venture enabled | Add opportunity evidence, lead, offer, project/delivery, milestone, transaction, portfolio item | Links are explicit; no personal People auto-link; tasks and finance remain canonical |
| W-17 | Playbook to Today | Playbook exists | Open guide, use steps, pin to Today, mark use/reflection | One playbook owner; pin is a relation; usage logged once |
| W-18 | Search relationship graph | Linked records exist | Search concept/skill/goal | Search opens canonical records and shows real links; locked tiers excluded |
| W-19 | Backup/restore | Data in all domains | Create encrypted backup, validate, uninstall or clean profile, restore | IDs, records, links, journal, media policy, alarms/plan and progress parity; integrity checks pass |
| W-20 | `.clx` import/re-import | Valid and invalid packages | Import valid, modify pack, re-import, attempt traversal/oversized/invalid package | Valid import works; user notes/progress remain; unsafe packages rejected with clear reason |
| W-21 | AI consent | AI configured | Try without permission, explicitly allow a general resource, revoke, request journal | No access before consent; only allowed context used; revocation effective; Journal remains blocked by default |
| W-22 | Screen reader and large text | Accessibility tools enabled | Navigate all root tabs at 2.0× font, TalkBack, no color | Reading order, labels, hit targets and alternative views work; no clipping or lost controls |
| W-23 | Empty app experience | Fresh profile | Open each destination and capture first record | No fake records; helpful entry points and understandable empty states |
| W-24 | Process and memory stress | Large realistic dataset | Navigate Today/Plan/Learn/Vault/You, search, scroll, rotate/resize as supported | No crash/ANR/OOM; bounded query/compose work; responsive behavior |

---

## 5. Visual QA coverage matrix

For every major screen/component, verify the following states when applicable:

- Empty first-use state.
- Loading/skeleton state.
- Populated state with short content.
- Populated state with long titles/text and large data sets.
- Error and retry state.
- Offline state.
- Locked/private state.
- Permission denied/revoked state.
- Partial/in-progress state.
- Completed state.
- Interrupted/resume state.
- Destructive action/undo state.
- Dark theme.
- 2.0× font scale.
- TalkBack and semantic focus order.
- Reduced motion.
- Color-blind-safe status.
- Narrow screen / keyboard visible.

Screens requiring specific visual review:

| Area | Core visuals |
|---|---|
| Today | daily command center, next action, schedule preview, routines, low-energy/recovery, activity/evidence summary |
| Plan | day timeline, week calendar, horizon roadmap, project Kanban/timeline, task editor, milestone detail |
| Learn | subject/path map, outline, prerequisite graph, lesson player, diagram, exercise, scenario, recall queue, resource/video detail |
| Vault | capture sheet, inbox, notes, concept map, resource library, playbook, Life Ledger, Journal locked/unlocked, People/Money/Venture where enabled |
| You | profile, life wheel, capability tree, evidence archive, progress charts, reflection/review, settings/accessibility/privacy/backup |
| Cross-system | global search, related-record browser, notification/reminder, confirmation/undo, recovery screen |

Every graph/chart must have an accessible list or textual summary. No chart may be the only way to read key information.

---

## 6. Stability, reliability and engineering quality

Use repository `AGENTS.md` as the minimum engineering standard. Keep its root-cause-first rules:

- Discover → reproduce → investigate → identify root cause → assess impact → plan → implement → regression test → targeted verify → related tests → review diff → document lesson.
- Never delete, disable, skip or weaken a failing test to get a green result.
- Never add arbitrary delays, unbounded retries, catch-and-ignore or hidden fallbacks to mask timing/state defects.
- Never silence Android Lint, compiler, security or CI gates.
- Do not mistake test-count or source-text assertions for behavioral proof.
- Update `docs/engineering/ENGINEERING_LESSONS.md` for meaningful fixes.

Every test report separates:
- Passed tests.
- Failed tests.
- Not-run tests and blockers.
- Skipped/quarantined tests and reasons.
- Known unresolved defects.
- Temporary workarounds and risks.
- Remaining verification gaps.

A green build is necessary but not sufficient. Real workflow, device and restore testing matter.

## 7. Accessibility requirements

- Touch targets should generally meet Android accessibility guidance (48dp target where applicable).
- Text reflows at 2.0× font scale without clipping or hiding important controls.
- TalkBack labels and traversal order express purpose, value and state.
- Graphs and charts have equivalent textual/list representation.
- Color is never the only carrier of meaning.
- Focus does not jump unexpectedly after state changes.
- Keyboard and switch access must be considered for interactive screens.
- Reduced motion prevents nonessential transitions/celebrations.
- Haptic and sound cues are optional and user-controlled.
- Contrast remains adequate in light/dark/low-stimulation themes.

## 8. Security and privacy acceptance

- Journal and private records remain encrypted/locked as specified.
- No private body/content in notifications, logs, analytics, crash reports, search suggestions or debug snapshots.
- No plain-text passwords or authentication secrets.
- Exported Android components and deep links are validated and scoped.
- `.clx` importer prevents path traversal, ZIP bombs, invalid schema and executable payloads.
- AI Gateway enforces data grants at source and repository layers; UI toggles alone are insufficient.
- Backup encryption and portability limitations are stated clearly.
- Corrupt vault and migration failures fail closed and offer recovery; they never overwrite with sample seeds.

## 9. Release report format

Every phase and release candidate should include:

1. Scope completed.
2. Scope explicitly not completed.
3. Exact commit/working-tree state tested.
4. Tests genuinely passed.
5. Tests genuinely failed.
6. Tests not executed and exact blockers.
7. Tests skipped/quarantined and reason.
8. Bugs fixed with root causes and regression tests.
9. Known unresolved defects.
10. Temporary workarounds and owner/action/expiry.
11. Data migration and backup evidence.
12. Security/privacy findings.
13. Accessibility and visual evidence.
14. Performance findings.
15. Remaining risks and limitations.
16. Exact feature statuses: Implemented / Integrated / Tested / Verified.

Never say “the whole app is fixed,” “all bugs are gone,” “production ready” or “complete” without a defined scope and supporting evidence.
