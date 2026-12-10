# Continuation Prompt — Cairn / BloomQuest v3.5.0 Plugin Platform

Use the prompt below in your running session. It directs the agent to first re-verify and redo Phase 4 against the synced changes, ensure 100% parity across Web and Native, and then continue seamlessly into Phase 5.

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
