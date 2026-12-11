# Phase 4 Skeptical Audit Gate & Detailed Remaining Inventory

**Date:** 2026-12-10  
**Checkpoint:** `/tmp/cairn-checkpoints/cairn-baseline-2026-12-11.tar.gz` (SHA-256: `e3e6fb19e33945899ee55b3ce2b9effff1cb28c4ae43fe0782e2b93c4a27a5e5`)

## 1. Phase 4 Audit Findings & Surgical Repairs Applied
- **Fixed (`src/components/plugins/PluginDeclarativeRenderer.tsx` + `src/components/plugins/PluginBuilderView.tsx`):**
  - **Live Interactive Preview `Reset` bug:** Previously, `PluginDeclarativeRenderer` retained user-typed `formValues` on `Reset` because `useEffect` only reset `formValues` when `pluginId` changed (`prevPluginIdRef`). Added `resetToken?: number` (`prevResetTokenRef`) plus keyed remount (`key="preview_${pluginId}_${previewResetCounter}"`) on template load and `Reset`. Verified in headless Chromium (`"Calm test entry 123"` -> `""`).
  - **Sub-screen `Add Child inside Container` route scoping:** Added missing `currentRouteId` argument (`insertNodeFromPaletteRelative(s, item, targetId, 'inside', hostProfile, currentRouteId)`) matching Native `PluginsScreens.kt:4322`. Verified in headless Chromium by creating sub-screen `Sub Check`, adding `Section Container`, and clicking `Add Child` (`Sub Check 2`, `L1 · Inside Section Group`).
- **Updated (`tests/pluginPhase4.test.ts`):** Added assertions verifying `resetToken={previewResetCounter}`, `prevResetTokenRef.current !== resetToken`, and `currentRouteId` wiring.

## 2. Discrepancies Found vs Existing Documentation
1. `tests/audit/expensive-device-reality-audit.test.ts`: **`22/23 PASS, 1 FAIL`** (Subtest `2.3` fails because root legacy `/app/applet/app/src/main/assets/web/` still contains `bloomquest-release.zip`, `downloads/`, and `assets/aistudio/`). Existing docs claimed `23/23 PASS`. Preserved on disk pending explicit deletion authorization.
2. `native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginDeclarativeRenderer.kt` (`20K`): Still exists on disk despite `docs/PHASE_6_REPORT.md` and `AI_CHANGE_LEDGER.md` claiming deletion (`PluginsScreens.kt:1105` defines the imported composable; `PluginHostAndAppearanceComponents.kt` imports from `ui.screens`). Preserved pending explicit cleanup authorization.
3. Builder Addendum / Phase 4 Web vs Native asymmetries: Native exposes `.bloomdraft.json` Load/Export & Step 3 AI Draft Import (`PluginsScreens.kt`); Web lacks `.bloomdraft.json` UI (`src/` has zero `.bloomdraft` handlers) and lacks Step 2 UI fields for `visibilityCondition`, `accessibilityLabel`, and `minTouchTargetDp`.
4. Phase 5 Web `PluginDeclarativeRenderer.tsx` (`search_bar`): `debounceMs` and `targetVariable` authored in `PluginBuilderView.tsx` are currently ignored in live preview/runner filtering.
5. `AI_CURRENT_STATE.md` / `PHASE_6_REPORT.md` cite non-existent `PluginBuilderBlockInspector.tsx` (inspector lives in `PluginBuilderView.tsx`).
