# BloomQuest — Final QA and Implementation Execution Prompt

**Read and follow:** `BloomQuest_Updated_Engineering_QA_and_Cloud_Security_Spec_v3.md`.

The attached specification is the binding requirements and acceptance document for this task. Read it completely before editing anything. Do not rely on this shorter prompt instead of the full specification.

You are working on the existing BloomQuest application. Your task is to inspect, diagnose, implement, verify, and document the requested work. **Do not stop after producing a plan.**

## 0. Cross-session recovery and consistency audit — do this first

This work is resuming after an earlier AI session ended. The user has supplied two binding project documents and has backed up changes to GitHub. Do not assume the prior session's summary is complete or that every workspace change was committed.

Before editing application code:

1. Confirm the exact repository, branch, latest commit, working-tree state, and files changed since the latest commit.
2. Read the full binding specification and this execution prompt, plus the repository's canonical project checkpoint, handoff, decision records, and relevant QA reports.
3. Compare the two supplied Markdown documents against each other and against the actual repository. Identify missing, weakened, contradictory, outdated, or duplicated requirements.
4. Inspect actual code and persisted data paths; file presence or a previous AI claim is not proof of working behavior.
5. Classify each major requirement as **VERIFIED COMPLETE**, **PARTIALLY COMPLETE**, **NOT STARTED**, **REGRESSED / BROKEN**, **CONFLICTING**, or **CANNOT VERIFY**. Give concrete code/test evidence and clearly separate implemented code from verified runtime behavior.
6. Identify unsaved/lost work only where evidence supports that conclusion. Do not guess.
7. Protect the repository. Do not reset, revert, force-push, overwrite, delete backups, or change branches destructively.

**This first phase is audit-only. Do not modify application code, migrate data, activate cloud billing, run an expensive full regression suite, compile an APK, or upload artifacts.** Produce a reconciliation report containing the exact repository/branch/commit, whether the documents agree, verified/partial/missing work, possible regressions, blockers, and the recommended next chunk. Then wait for the user's approval.

After the user approves the audit, continue with the cloud architecture/threat-model approval gate in the specification. After that architecture is explicitly approved, implement the remaining chunks. The instruction “do not stop after producing a plan” applies to approved implementation work; it does not override these two safety/approval gates.

## 1. Inspect and protect the actual project first

1. Inspect the current repository, branch, working tree, project structure, package scripts, lockfiles, framework versions, Android/Capacitor configuration, persistence layer, routing, and build pipeline.
2. Read the canonical BloomQuest specification, latest handoff/checkpoint, previous completed work, unresolved issues, and any existing QA reports.
3. Trace the real data and execution paths for Time Blocking, alarms/reminders, actual-time records, Journal, Growth Lab, Orbital Mind Map, and heatmaps.
4. Confirm the real app ID, target SDK, Android permissions, build variant, and current framework/dependency versions. Do not assume details from an old session are still correct.
5. Preserve all existing user data and features. Create a safe branch/commit or backup before risky schema, framework, or persistence changes where the repository workflow permits it.
6. Record the baseline and reproduce the reported defects before changing code. Capture screenshots/logs where possible.

Do not delete project files, replace the stack, perform broad dependency upgrades, or rewrite working modules without a demonstrated technical reason.

## 2. Implement in this priority order

### Priority 1 — Time Blocking must work correctly

Treat Time Blocking as BloomQuest's most important daily-use subsystem. Follow every relevant section and acceptance test in the specification.

- Make exact start/end time entry easy and minute-precise. Preserve the entered time on first save; users must not have to reopen and re-edit a block.
- Fix chronological sorting at the data/query layer using actual date-time values, not display strings or creation order. Reproduce the critical case: create 12:45 first and 12:30 second; every Time Blocking view must show 12:30 before 12:45.
- Handle dates, AM/PM, midnight, timezone changes, overlaps, and split segments correctly.
- Split periods into genuinely independent consecutive sub-blocks with their own reminders, optional hard alarm, status, actual time, and end check-in.
- Replace the current Time Blocking visualizer with the calendar/time-grid specified in the document. Use exact proportional positioning, clear time axis, day navigation, current-time indicator, tap-to-create/edit, visible overlaps, and a usable mobile layout. Be inspired by calendar time-grid interaction, not copied Google branding/assets.
- Every active block must have a normal reminder enabled by default. Provide an independent optional hard-alarm toggle for each block. Implement native Android scheduling and actual permission/state checks. Do not rely on JavaScript timers as the sole background alarm mechanism.
- Make alerts loud and conspicuous using the strongest behavior Android permits, including sound/vibration and full-screen alarm presentation only when the app is eligible and the user/OS has allowed it. Check exact-alarm access and full-screen-intent eligibility separately. Never claim an overlay/full-screen behavior is guaranteed when Android blocks it. Provide a clear, useful fallback and visible permission status.
- At each block's end, ask for the outcome, actual minutes, and what the user actually did. Snooze must not alter the planned block. Dismiss must not mark it completed. Ignored check-ins must remain recoverable.

### Priority 2 — Make planned-versus-actual entry fast and customisable

This is a primary workflow, not a later analytics feature.

- Show **What I planned** and **What I actually did** as separate, clearly labelled sections in the block check-in.
- Make actual activity, actual category, and actual minutes easy to enter. Provide a one-tap **Same as planned** choice, prefill helpful values without silently assuming the plan was followed, and support quick save with minimal typing.
- Keep planned and actual durations, titles, categories, and notes separate. Never overwrite the plan with actual values.
- Let the user add a custom category directly from the category picker without leaving the check-in. Support safe rename/archive, persistence, backup/migration, and historical-record preservation.
- Apply the category system to planned activities, actual activities, and unplanned-time logs. Allow planned and actual categories to differ.
- Preserve unplanned-time logging with duration, activity, and its own note. Preserve the separate whole-session Time Blocking reflection and integrate it with the existing Journal; create or improve Journal only if necessary.

### Priority 3 — Growth Lab, Orbital Mind Map, and heatmaps

- **Growth Lab:** show all categories/tabs at once in a responsive grid or wrapped overview instead of requiring horizontal swiping. Preserve every category, its content, data, and actions.
- **Orbital Mind Map:** profile the existing implementation rather than guessing. Remove root causes of lag, high RAM/CPU use, repeated layout calculations, unnecessary re-renders, continuous idle animation, and leaked event/animation resources. If the current renderer remains structurally heavy or buggy after justified optimization, replace it with a simpler lightweight tree/mind-map/graph approach. Preserve all nodes, links, notes, progress, and relationships; migrate data safely. Test realistic small, medium, and large graphs on mobile.
- **Heatmaps:** improve legends, intensity scales, labels, spacing, tap details/tooltips, date navigation, empty states, contrast, color accessibility, and phone layouts. Make the visuals clearer without changing the meaning of historical metrics or deleting data. Optimize aggregation/rendering and avoid unnecessary off-screen work.

### Priority 4 — Account, multi-device sync, and encrypted recovery

This is required core functionality. Follow Section 10 of the binding specification. Do not assume an existing Firebase configuration is sufficient; inspect the actual app and verify the current provider's free-tier restrictions.

- Assess the existing auth/database/storage architecture before selecting a provider. Reuse existing infrastructure only if it meets the requirements without requiring a paid plan, billing activation, or credit-card entry.
- Present a concise architecture and threat-model proposal and wait for explicit approval before implementing backend changes or migrating data.
- Provide BloomQuest account registration, sign-in, sign-out, recovery, linked-device management, and device revocation.
- Keep authentication separate from encryption. Encrypt private user content on-device with reviewed authenticated cryptography; keep raw keys and recovery secrets off the server and out of the repository/client bundle/logs.
- Provide a safe recovery key or equivalent recovery method, documented key versioning/rotation, and an honest warning about irreversible data loss if all valid decryption material is lost.
- Keep local-first/offline use working. Queue durable, idempotent changes and synchronise when connectivity returns.
- Handle simultaneous edits and deletes without blind global last-write-wins data loss. Preserve relationships across all BloomQuest modules.
- Maintain two rotating, independently restorable encrypted cloud snapshots: latest verified and previous verified. Never replace either known-good snapshot with an incomplete, corrupted, or unauthenticated upload.
- Provide encrypted portable export/import independent of the cloud provider.
- Verify account isolation, key recovery, two-device sync, conflict behavior, offline mode, backup integrity, and restore on a clean profile.
- Document free-tier quotas, storage/egress/function limits, and possible service changes. Never silently activate billing or imply unlimited permanent free service.

### Priority 5 — Global visual, bug-fix, and framework quality (comprehensive pass after core integration)


- Fix misaligned/broken buttons, clipping, long headers, text overflow, bad spacing, overlapping controls, small touch targets, keyboard/safe-area problems, theme inconsistencies, and broken navigation.
- Preserve BloomQuest's established visual identity. Do not do another global redesign, change the overall look, or remove features in the name of optimization.
- Deeply profile and optimize CPU, RAM, battery, rendering, storage, network activity, and startup where measurable.
- Audit obsolete, vulnerable, unsupported, or incompatible frameworks/dependencies. Upgrade or replace only when evidence justifies it. Make dependency changes incrementally and test compatibility. Do not upgrade merely for novelty.
- Use a trusted network time reference when online only to validate/detect clock skew; fall back immediately to device/OS time when offline or lookup fails. Android alarms must still be scheduled against Android's system clock/epoch. Never change the device clock or send private Journal data to obtain time.

## 3. Work in controlled chunks with continuity

Follow the revised 14-chunk implementation sequence in the specification. Complete the read-only cross-session audit first, then obtain approval for the cloud architecture/threat model before backend implementation. Do not skip ahead or begin unrelated work while a critical dependency remains unresolved. The comprehensive broad optimization and bug-fix pass comes after Time Blocking, visual features, account/sync, and encrypted recovery have been integrated; targeted fixes and tests remain appropriate during earlier chunks.

For each chunk:

1. State the specific scope and files/modules expected to change.
2. Implement the changes, not just recommendations.
3. Run targeted tests appropriate to that chunk.
4. Inspect the real mobile UI and Android behavior when relevant.
5. Record what changed, evidence, test commands/results, unresolved risks, and anything NOT VERIFIED/BLOCKED.
6. Update the canonical checkpoint/handoff with the exact current state and next action so a different AI session/account can continue without repeating work.

Avoid expensive full regression runs and APK builds after every tiny edit. Do run meaningful targeted checks during implementation and the complete appropriate final regression/Android QA before release.

Do not ask the user to repeat information already present in the repository, handoff, specification, or conversation. If something is genuinely blocked, continue with all safe independent work and document the precise blocker.

## 4. Evidence and acceptance are mandatory

Use the statuses **VERIFIED**, **FIXED**, **NOT VERIFIED**, and **BLOCKED** accurately. A source-code change is not proof that the behavior works.

At minimum, prove the following:

- exact time input is preserved after save, reload, and restart;
- reverse-creation test (12:45 then 12:30) sorts chronologically in every view;
- split segments have separate records and end check-ins;
- normal reminder defaults on and a hard-alarm toggle is independent per block;
- actual alarm/notification delivery is tested on an Android device/emulator with permission states and background/locked-screen behavior recorded;
- planned-versus-actual quick entry works, custom categories can be created inline, and both persist;
- unplanned time, session notes, and Journal links persist;
- calendar blocks are positioned correctly and respond to edits;
- all Growth Lab categories are visible without horizontal swiping;
- mind map interactions are stable, resource behavior is measured or honestly marked NOT VERIFIED, and all graph relationships survive;
- heatmaps match source records and work in light/dark themes and narrow screens;
- no critical alignment/clipping/button regressions remain;
- optimization has not changed the established visual design or removed existing features;
- account registration, sign-in, recovery, device linking/revocation, and per-account data isolation behave correctly;
- private cloud content is client-encrypted and no plaintext keys, recovery secrets, or private records leak to the backend/logs;
- offline changes synchronise across two devices without duplicate records or silent conflict loss;
- both rotating backup versions are verified and independently restorable;
- encrypted portable export/import works independently of the cloud provider;
- the selected service operates within verified free-tier limits without mandatory billing or paid features.

A web/Vite build alone does not verify native alarm delivery, full-screen intent, reboot behavior, or Android background behavior. Capture screenshots, logs, device/OS details, and measurements where available. Do not invent performance numbers or test results.

## 5. Final Android build and delivery

After the requirements are implemented and the final verification pass is complete, and only after the user explicitly authorizes APK release:

1. Build the final installable Android APK using the correct project configuration.
2. Verify that the APK exists, is non-empty, and is a valid Android package.
3. Confirm package/application ID, version, file size, and SHA-256 checksum.
4. Install and launch it on a device/emulator where available and test critical workflows.
5. Provide one **direct APK download link** and one separate **mirror link** to the exact same APK. Verify both links where possible and compare SHA-256 checksums to prove both files match.
6. Update the canonical checkpoint with final findings, tests, build identity, checksum, download locations, and remaining limitations.

Never fabricate a link or claim an upload, install, permission, test, or build succeeded when it did not. If the environment cannot create or verify a mirror, state that limitation clearly and still provide the verified direct artifact if available. Do not substitute a GitHub repository link or source ZIP for the APK.

## Additional release and cost safeguards

- Do not compile, sign, upload, or publish an APK merely because the implementation chunks are complete. Wait for explicit authorization to create/release the APK.
- Do not add billing, paid subscriptions, credit-card requirements, or chargeable cloud services. Verify the actual free-tier terms at implementation time and report the limits.
- Do not claim that cloud backups, account recovery, multi-device sync, or end-to-end encryption work unless the corresponding security and restoration tests have actually passed.
- Preserve an encrypted export path even if the selected provider later changes its free-tier terms. Never make a provider's continued free availability sound guaranteed.

## Final instruction

The specification is not a suggestion list. Implement and verify it. Time Blocking reliability comes first; planned-versus-actual tracking and custom categories must be easy to use; the Orbital Mind Map must stop wasting phone resources; heatmaps must become clearer and faster. Preserve BloomQuest's existing look and every existing feature. Deliver the actual working application and a truthful evidence-based report, not another plan.
