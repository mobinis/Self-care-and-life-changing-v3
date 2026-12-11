import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  createHostCompatibilityProfile,
  PLUGIN_STORAGE_NAMESPACE,
  type PluginNodeDef,
} from '../src/plugins/pluginSchema';
import {
  analyzeDeleteImpact,
  applyDraftChange,
  canPerformOutlineOp,
  collectDescendantIds,
  computeHierarchyDepthOfNode,
  computeSubtreeHeight,
  createDefaultDraft,
  deleteNodeSafely,
  duplicateNodeWithUniqueIds,
  extractComponent,
  findEndIndexOfSubtree,
  indentNode,
  insertNodeFromPaletteRelative,
  moveNodeByStep,
  moveNodeRelative,
  outdentNode,
  PALETTE_ITEMS,
  redoEditorSession,
  startEditorSession,
  summarizeDraftDiff,
  undoEditorSession,
  validateDropPlacement,
  wrapInContainer,
} from '../src/plugins/pluginEditorEngine';
import {
  createMemoryPluginStorageDriver,
  IsolatedPluginStore,
} from '../src/plugins/pluginStorage';

const ROOT = path.resolve(import.meta.dirname, '..');

function countBalancedBracesIgnoringCommentsAndStrings(source: string): { open: number; close: number } {
  let open = 0;
  let close = 0;
  let i = 0;
  let inLineComment = false;
  let inBlockComment = false;
  let inTripleQuote = false;
  let inDoubleQuote = false;
  let inSingleQuote = false;

  while (i < source.length) {
    const c = source[i];
    const next = source[i + 1];

    if (inLineComment) {
      if (c === '\n') inLineComment = false;
      i++;
      continue;
    }
    if (inBlockComment) {
      if (c === '*' && next === '/') {
        inBlockComment = false;
        i += 2;
      } else {
        i++;
      }
      continue;
    }
    if (inTripleQuote) {
      if (source.slice(i, i + 3) === '"""') {
        inTripleQuote = false;
        i += 3;
      } else {
        i++;
      }
      continue;
    }
    if (inDoubleQuote) {
      if (c === '\\') {
        i += 2;
      } else if (c === '"') {
        inDoubleQuote = false;
        i++;
      } else {
        i++;
      }
      continue;
    }
    if (inSingleQuote) {
      if (c === '\\') {
        i += 2;
      } else if (c === "'") {
        inSingleQuote = false;
        i++;
      } else {
        i++;
      }
      continue;
    }

    if (c === '/' && next === '/') {
      inLineComment = true;
      i += 2;
      continue;
    }
    if (c === '/' && next === '*') {
      inBlockComment = true;
      i += 2;
      continue;
    }
    if (source.slice(i, i + 3) === '"""') {
      inTripleQuote = true;
      i += 3;
      continue;
    }
    if (c === '"') {
      inDoubleQuote = true;
      i++;
      continue;
    }
    if (c === "'") {
      inSingleQuote = true;
      i++;
      continue;
    }

    if (c === '{') open++;
    else if (c === '}') close++;
    i++;
  }

  return { open, close };
}

describe('Phase 4 Full Drag-and-Drop + Accessible Outline Parity + History/Autosave', () => {
  it('1. Supports hierarchical palette placement (before, inside, after), starter field sync, and strict drop guardrails', () => {
    const profile = createHostCompatibilityProfile();
    const containerItem = PALETTE_ITEMS.find((p) => p.nodeType === 'container')!;
    const formItem = PALETTE_ITEMS.find((p) => p.nodeType === 'form')!;
    const cardItem = PALETTE_ITEMS.find((p) => p.nodeType === 'card')!;

    const emptyBase = {
      ...createDefaultDraft('draft_p4_hier', 'org.cairn.p4-hier', 'Phase 4 Hierarchy'),
      document: { schemaVersion: 1, variables: [], nodes: [], connections: [] },
    };
    let session = startEditorSession(emptyBase);

    const rContainer = insertNodeFromPaletteRelative(session, containerItem, null, 'after', profile);
    assert.equal(rContainer.accepted, true);
    session = rContainer.session;
    const containerId = session.selectedNodeId!;

    const rInsideForm = insertNodeFromPaletteRelative(session, formItem, containerId, 'inside', profile);
    assert.equal(rInsideForm.accepted, true);
    session = rInsideForm.session;
    const formId = session.selectedNodeId!;
    assert.equal(session.draft.document.nodes.find((n) => n.nodeId === formId)?.parentId, containerId);
    assert.equal(session.draft.document.variables.some((v) => v.key === 'note'), true);

    const rBeforeForm = insertNodeFromPaletteRelative(session, cardItem, formId, 'before', profile);
    assert.equal(rBeforeForm.accepted, true);
    session = rBeforeForm.session;
    const nestedCardId = session.selectedNodeId!;
    const nestedCard = session.draft.document.nodes.find((n) => n.nodeId === nestedCardId)!;
    assert.equal(nestedCard.parentId, containerId);
    assert.ok(nestedCard.orderIndex < session.draft.document.nodes.find((n) => n.nodeId === formId)!.orderIndex);

    // Reject dropping inside non-container
    const nonContainerErr = validateDropPlacement(
      session.draft,
      nestedCardId,
      formId,
      'inside',
      null,
      profile
    );
    assert.match(nonContainerErr || '', /Section Container/i);

    // Reject self-drop & cycle drop
    assert.match(
      validateDropPlacement(session.draft, containerId, containerId, 'after', null, profile) || '',
      /onto itself/i
    );
    // Add a nested child container to isolate cycle rejection from non-container rejection
    const rNestedContainer = insertNodeFromPaletteRelative(session, containerItem, containerId, 'inside', profile);
    assert.equal(rNestedContainer.accepted, true);
    session = rNestedContainer.session;
    const childContainerId = session.selectedNodeId!;

    // Reject dropping container inside its own descendant container OR after its descendant (cycle)
    assert.match(
      validateDropPlacement(session.draft, containerId, childContainerId, 'inside', null, profile) || '',
      /Cycle rejected/i
    );
    assert.match(
      validateDropPlacement(session.draft, containerId, nestedCardId, 'after', null, profile) || '',
      /Cycle rejected/i
    );

    // Reject disallowed capability, undersized touch target, and blank title on candidate
    const badCapNode: PluginNodeDef = {
      ...nestedCard,
      nodeId: 'bad_cap',
      capabilityRequired: 'host.alarm.write',
    };
    assert.match(
      validateDropPlacement(session.draft, null, null, 'after', badCapNode, profile) || '',
      /Denied or undeclared capability/i
    );
    assert.match(
      validateDropPlacement(
        session.draft,
        null,
        null,
        'after',
        { ...nestedCard, nodeId: 'bad_dp', minTouchTargetDp: 36 },
        profile
      ) || '',
      /48dp/i
    );
    assert.match(
      validateDropPlacement(
        session.draft,
        null,
        null,
        'after',
        { ...nestedCard, nodeId: 'bad_title', title: '   ' },
        profile
      ) || '',
      /title is required/i
    );

    // Enforce maxGraphDepth
    const deepNodes: PluginNodeDef[] = [];
    for (let d = 0; d < profile.quotas.maxGraphDepth; d++) {
      deepNodes.push({
        nodeId: `lvl_${d}`,
        type: 'container',
        title: `Level ${d}`,
        body: 'Nested',
        orderIndex: d,
        parentId: d === 0 ? null : `lvl_${d - 1}`,
        themeToken: 'surface',
        minTouchTargetDp: 48,
      });
    }
    const deepDraft = {
      ...session.draft,
      document: { ...session.draft.document, nodes: deepNodes },
    };
    const deepNodeMap = new Map(deepNodes.map((n) => [n.nodeId, n]));
    assert.equal(computeHierarchyDepthOfNode(deepNodeMap, `lvl_${profile.quotas.maxGraphDepth - 1}`), profile.quotas.maxGraphDepth);
    assert.equal(computeSubtreeHeight(deepNodes, 'lvl_0'), profile.quotas.maxGraphDepth);
    assert.match(
      validateDropPlacement(
        deepDraft,
        null,
        `lvl_${profile.quotas.maxGraphDepth - 1}`,
        'inside',
        { ...nestedCard, nodeId: 'too_deep' },
        profile
      ) || '',
      /depth limit/i
    );
  });

  it('2. Supports accessible outline parity ops (moveNodeRelative, moveNodeByStep, indent/outdent, wrap, extract, duplicate subtree, safe delete promotion)', () => {
    const profile = createHostCompatibilityProfile();
    const containerItem = PALETTE_ITEMS.find((p) => p.nodeType === 'container')!;
    const cardItem = PALETTE_ITEMS.find((p) => p.nodeType === 'card')!;

    let session = startEditorSession(createDefaultDraft('draft_p4_ops', 'org.cairn.p4-ops', 'Outline Ops'));
    session = insertNodeFromPaletteRelative(session, containerItem, null, 'after', profile).session;
    const containerId = session.selectedNodeId!;
    session = insertNodeFromPaletteRelative(session, cardItem, containerId, 'inside', profile).session;
    const childCardId = session.selectedNodeId!;

    // Outdent childCard out to root after container, then sibling move up/down & indent back
    const outdentRes = outdentNode(session, childCardId, profile);
    assert.equal(outdentRes.accepted, true);
    session = outdentRes.session;
    assert.equal(session.draft.document.nodes.find((n) => n.nodeId === childCardId)?.parentId, null);

    // Preceding sibling right above childCard is containerId, so indent is enabled
    assert.equal(canPerformOutlineOp(session.draft, childCardId, 'indent', profile).enabled, true);
    const indentRes = indentNode(session, childCardId, profile);
    assert.equal(indentRes.accepted, true);
    session = indentRes.session;
    assert.equal(session.draft.document.nodes.find((n) => n.nodeId === childCardId)?.parentId, containerId);

    // Add second nested child and reorder within sibling group
    session = insertNodeFromPaletteRelative(session, cardItem, containerId, 'inside', profile).session;
    const secondChildId = session.selectedNodeId!;
    const sibsBefore = session.draft.document.nodes
      .filter((n) => n.parentId === containerId)
      .sort((a, b) => a.orderIndex - b.orderIndex)
      .map((n) => n.nodeId);
    assert.deepEqual(sibsBefore, [childCardId, secondChildId]);

    session = moveNodeByStep(session, secondChildId, -1);
    const sibsAfter = session.draft.document.nodes
      .filter((n) => n.parentId === containerId)
      .sort((a, b) => a.orderIndex - b.orderIndex)
      .map((n) => n.nodeId);
    assert.deepEqual(sibsAfter, [secondChildId, childCardId]);

    // Move subtree to front cleanly via moveNodeRelative
    const moveRes = moveNodeRelative(session, containerId, 'card_header', 'before', profile);
    assert.equal(moveRes.accepted, true);
    session = moveRes.session;
    const orderedIds = [...session.draft.document.nodes]
      .sort((a, b) => a.orderIndex - b.orderIndex)
      .map((n) => n.nodeId);
    assert.equal(orderedIds[0], containerId);
    const containerEnd = findEndIndexOfSubtree(
      [...session.draft.document.nodes].sort((a, b) => a.orderIndex - b.orderIndex),
      0
    );
    assert.equal(containerEnd, 3);
    assert.deepEqual(collectDescendantIds(session.draft.document.nodes, containerId).sort(), [
      childCardId,
      secondChildId,
    ].sort());

    // Wrap & Extract preset
    const wrapRes = wrapInContainer(session, 'card_header', profile);
    assert.equal(wrapRes.accepted, true);
    session = wrapRes.session;
    const wrapperId = session.selectedNodeId!;
    assert.equal(session.draft.document.nodes.find((n) => n.nodeId === 'card_header')?.parentId, wrapperId);

    const extractRes = extractComponent(session, 'card_header');
    assert.equal(extractRes.accepted, true);
    session = extractRes.session;
    assert.equal((session.draft.components ?? []).length, 1);

    // Duplicate container subtree keeps unique IDs
    const dupRes = duplicateNodeWithUniqueIds(session, containerId, profile);
    assert.equal(dupRes.accepted, true);
    session = dupRes.session;
    const allIds = session.draft.document.nodes.map((n) => n.nodeId);
    assert.equal(allIds.length, new Set(allIds).size);

    // Analyze delete impact + safe delete promotes children & drops edges
    const impact = analyzeDeleteImpact(session.draft, containerId);
    assert.equal(impact.hasWarnings, true);
    assert.equal(impact.childIds.length, 2);

    const delRes = deleteNodeSafely(session, containerId);
    assert.equal(delRes.accepted, true);
    session = delRes.session;
    assert.equal(session.draft.document.nodes.some((n) => n.nodeId === containerId), false);
    assert.equal(session.draft.document.nodes.find((n) => n.nodeId === childCardId)?.parentId, null);
    assert.equal(session.draft.document.nodes.find((n) => n.nodeId === secondChildId)?.parentId, null);
  });

  it('3. Enforces isolated recovery snapshots, 15-cap FIFO version history, diff summaries, and Undo-preserving restore', () => {
    const driver = createMemoryPluginStorageDriver();
    const store = new IsolatedPluginStore(driver);
    const baseDraft = createDefaultDraft('draft_p4_hist', 'org.cairn.p4-hist', 'History Draft');

    // Recovery snapshot roundtrip + isolation check
    const initialSession = {
      ...startEditorSession(baseDraft),
      mode: 'accessible_outline' as const,
      selectedNodeId: 'form_checkin',
    };
    store.saveRecoveryDraft({
      draft: initialSession.draft,
      selectedNodeId: initialSession.selectedNodeId,
      mode: initialSession.mode,
      savedAtEpochMs: 1_765_400_000_000,
    });
    const keysAfterRecovery = driver.listKeys('');
    assert.ok(keysAfterRecovery.every((k) => k.startsWith(`${PLUGIN_STORAGE_NAMESPACE}::`)));
    assert.equal(store.listEditorDrafts().length, 0);

    const loadedRec = store.loadRecoveryDraft();
    assert.ok(loadedRec);
    assert.equal(loadedRec.mode, 'accessible_outline');
    assert.equal(loadedRec.selectedNodeId, 'form_checkin');
    assert.equal(loadedRec.savedAtEpochMs, 1_765_400_000_000);

    store.clearRecoveryDraft();
    assert.equal(store.loadRecoveryDraft(), null);

    // Identical draft checkpoint dedupes cleanly
    const cp1 = store.saveDraftCheckpoint(baseDraft, 'Initial', 1_000, 15);
    const cpDup = store.saveDraftCheckpoint(baseDraft, 'Repeat Save', 2_000, 15);
    assert.equal(cpDup.length, 1);
    assert.equal(cpDup[0].reason, 'Initial');

    // 17 distinct versions trim FIFO down to 15 newest
    let d = baseDraft;
    for (let i = 1; i <= 17; i++) {
      d = { ...d, displayName: `History Draft v${i}` };
      store.saveDraftCheckpoint(d, `Step ${i}`, 10_000 + i * 1_000, 15);
    }
    const checkpoints = store.listDraftCheckpoints(baseDraft.draftId);
    assert.equal(checkpoints.length, 15);
    assert.equal(checkpoints[0].reason, 'Step 17');
    assert.equal(checkpoints[14].reason, 'Step 3');
    assert.equal(store.listEditorDrafts().length, 0);

    // Diff summary + Undo-preserving restore + Redo
    const cardItem = PALETTE_ITEMS.find((p) => p.nodeType === 'card')!;
    const modSession = insertNodeFromPaletteRelative(
      startEditorSession(d),
      cardItem,
      null,
      'after'
    ).session;
    const diffStr = summarizeDraftDiff(checkpoints[0].draft, modSession.draft);
    assert.match(diffStr, /\+1 block/);

    const restoredSession = applyDraftChange(modSession, checkpoints[14].draft);
    assert.equal(restoredSession.draft.displayName, 'History Draft v3');
    assert.ok(restoredSession.undoStack.length >= 1);

    const undone = undoEditorSession(restoredSession);
    assert.equal(undone.draft.displayName, 'History Draft v17');
    const redone = redoEditorSession(undone);
    assert.equal(redone.draft.displayName, 'History Draft v3');

    store.deleteDraftCheckpoints(baseDraft.draftId);
    assert.equal(store.listDraftCheckpoints(baseDraft.draftId).length, 0);
  });

  it('4. Verifies Web Plugins UI modules & Native Kotlin Phase 4 parity, Ink & Ember hygiene, and contract tests #80-#82', () => {
    const pluginUiDir = path.join(ROOT, 'src/components/plugins');
    const webTsx = fs
      .readdirSync(pluginUiDir)
      .filter((f) => f.endsWith('.tsx'))
      .map((f) => fs.readFileSync(path.join(pluginUiDir, f), 'utf8'))
      .join('\n');
    for (const marker of [
      'Drag &amp; Drop',
      'Outline List',
      'Nest Inside',
      'Move Out',
      'Wrap in Group',
      'Add Child',
      'History (',
      'Version History',
      'Autosaved',
      'Restore Autosaved',
      'Confirm Delete',
      'resetToken={previewResetCounter}',
      'currentRouteId',
    ]) {
      assert.ok(webTsx.includes(marker), `src/components/plugins/*.tsx missing Phase 4 marker "${marker}"`);
    }
    assert.ok(
      webTsx.includes('prevResetTokenRef.current !== resetToken'),
      'PluginDeclarativeRenderer.tsx missing resetToken form reset guard'
    );
    for (const banned of [
      'bg-gradient-',
      'backdrop-blur',
      'animate-pulse',
      'animate-bounce',
      'animate-ping',
      'border-l-2',
      'border-l-4',
      'font-black',
    ]) {
      assert.ok(!webTsx.includes(banned), `src/components/plugins/*.tsx contains banned class "${banned}"`);
    }

    const schemaKt = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginSchemaAndProfile.kt'),
      'utf8'
    );
    const contractsKt = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginVisualBuilderContracts.kt'),
      'utf8'
    );
    const vmKt = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/ui/SanctuaryViewModel.kt'),
      'utf8'
    );
    const screensKt = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt'),
      'utf8'
    );
    const contractTestKt = fs.readFileSync(
      path.join(ROOT, 'native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt'),
      'utf8'
    );

    assert.ok(contractsKt.includes('data class DraftHistoryCheckpoint'));
    assert.ok(contractsKt.includes('fun summarizeDraftDiff('));
    assert.ok(schemaKt.includes('fun saveDraftCheckpoint('));
    assert.ok(schemaKt.includes('fun clearRecoveryEditorSession('));
    assert.ok(vmKt.includes('fun saveManualDraftCheckpoint('));
    assert.ok(vmKt.includes('fun restoreDraftCheckpoint('));
    assert.ok(vmKt.includes('fun dismissRecoveryPrompt('));

    for (const label of [
      'Nest Inside Container',
      'Move Out to Parent Level',
      'Wrap in Container',
      'Add Child',
    ]) {
      assert.ok(contractsKt.includes(label), `PluginVisualBuilderContracts.kt missing outline label "${label}"`);
    }

    for (const marker of [
      'showHistoryDialog',
      'Version History (',
      'Drag & Drop',
      'Outline List',
      'BuilderOutlineOp.INDENT',
      'BuilderOutlineOp.OUTDENT',
      'BuilderOutlineOp.WRAP_IN_CONTAINER',
      'Add Child inside Container',
      'Autosave recovered (',
      'Confirm Delete:',
    ]) {
      assert.ok(screensKt.includes(marker), `PluginsScreens.kt missing Phase 4 marker "${marker}"`);
    }

    for (const bannedRawToken of ['Color.White', 'Color.Black', 'Color(0x', 'FontWeight.Black']) {
      assert.ok(!screensKt.includes(bannedRawToken), `PluginsScreens.kt contains prohibited raw token "${bannedRawToken}"`);
    }

    assert.ok(contractTestKt.includes('fun `80 '), 'PluginPlatformContractTest missing #80');
    assert.ok(contractTestKt.includes('fun `81 '), 'PluginPlatformContractTest missing #81');
    assert.ok(contractTestKt.includes('fun `82 '), 'PluginPlatformContractTest missing #82');

    for (const [label, src] of [
      ['PluginSchemaAndProfile.kt', schemaKt],
      ['PluginVisualBuilderContracts.kt', contractsKt],
      ['SanctuaryViewModel.kt', vmKt],
      ['PluginsScreens.kt', screensKt],
      ['PluginPlatformContractTest.kt', contractTestKt],
    ] as const) {
      const { open, close } = countBalancedBracesIgnoringCommentsAndStrings(src);
      assert.equal(open, close, `${label}: brace mismatch ({=${open}, }=${close})`);
    }
  });
});
