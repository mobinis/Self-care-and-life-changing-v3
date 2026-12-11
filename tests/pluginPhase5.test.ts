import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  createHostCompatibilityProfile,
  type PluginInstanceState,
  type PluginRecordItem,
} from '../src/plugins/pluginSchema';
import {
  addRouteToDraft,
  applyDraftChange,
  compileDraftToEntries,
  compileDraftToManifestAndDoc,
  createDefaultDraft,
  deleteRouteFromDraft,
  insertNodeFromPaletteRelative,
  PALETTE_ITEMS,
  setNodeRoute,
  startEditorSession,
  updateRouteInDraft,
} from '../src/plugins/pluginEditorEngine';
import {
  executePluginNodeAction,
  navigatePluginRouteBack,
  renderPluginDocument,
} from '../src/plugins/pluginInterpreter';
import {
  DeterministicRuleDistiller,
  PluginTier2SearchEngine,
  PluginWikiLinkEngine,
} from '../src/plugins/pluginTier2Engine';
import { validatePluginEntries } from '../src/plugins/pluginValidator';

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

describe('Phase 5 Multi-Screen Nested Hubs & Tier-2 Visual Authoring UI', () => {
  it('1. Supports multi-screen route manager mutations (add, rename, delete fallback, setNodeRoute, activeRouteId placement, and 16-route cap)', () => {
    const profile = createHostCompatibilityProfile();
    let session = startEditorSession(
      createDefaultDraft('draft_p5_routes', 'org.cairn.p5-routes', 'Phase 5 Routes')
    );

    // Reject bad route slug or blank title
    const badSlug = addRouteToDraft(session, 'Invalid Route!', 'Title', '', profile);
    assert.equal(badSlug.accepted, false);
    assert.match(badSlug.rejectionReason || '', /lowercase/i);

    const blankTitle = addRouteToDraft(session, 'rehearsal', '   ', '', profile);
    assert.equal(blankTitle.accepted, false);

    // Reject deleting when only 1 screen exists
    const singleDelete = deleteRouteFromDraft(session, 'main');
    assert.equal(singleDelete.accepted, false);

    // Add valid sub-screen -> promotes draft to tier 2
    const addRehearsal = addRouteToDraft(
      session,
      'rehearsal',
      'Action Rehearsal',
      'Practice screen',
      profile
    );
    assert.equal(addRehearsal.accepted, true);
    session = addRehearsal.session;
    assert.equal(session.draft.tier, 2);
    assert.equal((session.draft.document.routes ?? []).length, 2);

    // Duplicate routeId rejected
    const dupRoute = addRouteToDraft(session, 'rehearsal', 'Duplicate', '', profile);
    assert.equal(dupRoute.accepted, false);

    // Update route title & description
    const updatedRoute = updateRouteInDraft(session, 'rehearsal', {
      title: 'Practice Hub',
      description: 'Updated offline screen',
    });
    assert.equal(updatedRoute.accepted, true);
    session = updatedRoute.session;
    assert.equal(
      session.draft.document.routes?.find((r) => r.routeId === 'rehearsal')?.title,
      'Practice Hub'
    );

    // Insert blocks scoped to activeRouteId='rehearsal' and navigate_route on 'main'
    const cardItem = PALETTE_ITEMS.find((p) => p.nodeType === 'card')!;
    const navItem = PALETTE_ITEMS.find((p) => p.nodeType === 'navigate_route')!;

    const rCard = insertNodeFromPaletteRelative(session, cardItem, null, 'after', profile, 'rehearsal');
    assert.equal(rCard.accepted, true);
    session = rCard.session;
    const rehearsalCardId = session.selectedNodeId!;
    assert.equal(
      session.draft.document.nodes.find((n) => n.nodeId === rehearsalCardId)?.routeId,
      'rehearsal'
    );

    const rNav = insertNodeFromPaletteRelative(session, navItem, null, 'after', profile, 'main');
    assert.equal(rNav.accepted, true);
    session = rNav.session;
    const navId = session.selectedNodeId!;
    const navWithTarget = {
      ...session.draft.document.nodes.find((n) => n.nodeId === navId)!,
      targetRouteId: 'rehearsal',
      targetRouteArgs: { mode: 'calm', step: '1' },
    };
    session = applyDraftChange(session, {
      ...session.draft,
      document: {
        ...session.draft.document,
        nodes: session.draft.document.nodes.map((n) => (n.nodeId === navId ? navWithTarget : n)),
      },
    });

    // Cross-route safety: even if caller still passes navId (on 'main') while activeRouteId='rehearsal', new node lands on 'rehearsal'
    const crossRouteTimer = PALETTE_ITEMS.find((p) => p.nodeType === 'timer_countdown')!;
    const crossInsert = insertNodeFromPaletteRelative(session, crossRouteTimer, navId, 'after', profile, 'rehearsal');
    assert.equal(crossInsert.accepted, true);
    session = crossInsert.session;
    const crossTimerId = session.selectedNodeId!;
    const crossTimerNode = session.draft.document.nodes.find((n) => n.nodeId === crossTimerId);
    assert.equal(crossTimerNode?.routeId, 'rehearsal');
    assert.equal(crossTimerNode?.parentId ?? null, null);

    // Move rehearsal card to main and back via setNodeRoute
    const moveMain = setNodeRoute(session, rehearsalCardId, 'main');
    assert.equal(moveMain.accepted, true);
    session = moveMain.session;
    assert.equal(
      session.draft.document.nodes.find((n) => n.nodeId === rehearsalCardId)?.routeId,
      'main'
    );
    session = setNodeRoute(session, rehearsalCardId, 'rehearsal').session;

    // Delete 'rehearsal' route -> safely reassigns blocks AND navigate_route.targetRouteId to 'main'
    const deleted = deleteRouteFromDraft(session, 'rehearsal', 'main');
    assert.equal(deleted.accepted, true);
    session = deleted.session;
    assert.equal((session.draft.document.routes ?? []).length, 1);
    assert.equal(
      session.draft.document.nodes.find((n) => n.nodeId === rehearsalCardId)?.routeId,
      'main'
    );
    assert.equal(
      session.draft.document.nodes.find((n) => n.nodeId === navId)?.targetRouteId,
      'main'
    );

    // Enforce max 16 routes ceiling
    let fullSess = session;
    for (let i = 1; i <= 15; i++) {
      const r = addRouteToDraft(fullSess, `screen_${i}`, `Screen ${i}`, '', profile);
      assert.equal(r.accepted, true);
      fullSess = r.session;
    }
    assert.equal((fullSess.draft.document.routes ?? []).length, 16);
    const overCap = addRouteToDraft(fullSess, 'screen_16', 'Overflow', '', profile);
    assert.equal(overCap.accepted, false);
    assert.match(overCap.rejectionReason || '', /16/);
  });

  it('2. Authors Tier-2 blocks, compiles, validates, navigates screens with args, and runs deterministic non-AI distillation', () => {
    const profile = createHostCompatibilityProfile();
    let session = startEditorSession(
      createDefaultDraft('draft_p5_tier2', 'org.cairn.p5-tier2', 'Tier 2 Offline Hub')
    );

    session = addRouteToDraft(session, 'tools', 'Tools Screen', 'Timer, search & distiller', profile).session;

    const navItem = PALETTE_ITEMS.find((p) => p.nodeType === 'navigate_route')!;
    const timerItem = PALETTE_ITEMS.find((p) => p.nodeType === 'timer_countdown')!;
    const searchItem = PALETTE_ITEMS.find((p) => p.nodeType === 'search_bar')!;
    const distillItem = PALETTE_ITEMS.find((p) => p.nodeType === 'distill_note')!;
    const wikiItem = PALETTE_ITEMS.find((p) => p.nodeType === 'wikilink_index')!;

    session = insertNodeFromPaletteRelative(session, navItem, null, 'after', profile, 'main').session;
    const navId = session.selectedNodeId!;
    session = insertNodeFromPaletteRelative(session, timerItem, null, 'after', profile, 'tools').session;
    const timerId = session.selectedNodeId!;
    session = insertNodeFromPaletteRelative(session, searchItem, null, 'after', profile, 'tools').session;
    const searchId = session.selectedNodeId!;
    session = insertNodeFromPaletteRelative(session, distillItem, null, 'after', profile, 'tools').session;
    const distillId = session.selectedNodeId!;
    session = insertNodeFromPaletteRelative(session, wikiItem, null, 'after', profile, 'tools').session;
    const wikiId = session.selectedNodeId!;

    session = applyDraftChange(session, {
      ...session.draft,
      document: {
        ...session.draft.document,
        nodes: session.draft.document.nodes.map((n) => {
          if (n.nodeId === navId) {
            return { ...n, targetRouteId: 'tools', targetRouteArgs: { focus: 'breathe' } };
          }
          if (n.nodeId === timerId) {
            return { ...n, timerMinutes: 10, autoPause: true, soundHook: 'calm_bell' };
          }
          if (n.nodeId === searchId) {
            return { ...n, recordCollection: 'notes', targetVariable: 'search_q', debounceMs: 400 };
          }
          if (n.nodeId === distillId) {
            return { ...n, sourceNodeId: 'note', recordCollection: 'notes' };
          }
          if (n.nodeId === wikiId) {
            return {
              ...n,
              recordCollection: 'notes',
              linkTargetCollection: 'notes',
              includeBacklinks: true,
              excludeArchived: true,
              allowDanglingCreation: true,
            };
          }
          return n;
        }),
      },
    });

    const entries = compileDraftToEntries(session.draft);
    const valReport = validatePluginEntries(entries, profile);
    assert.equal(valReport.valid, true, `Expected valid package, got issues: ${JSON.stringify(valReport.issues)}`);

    const { manifest, document } = compileDraftToManifestAndDoc(session.draft);
    const caps = new Set(manifest.requestedCapabilities);
    const startState: PluginInstanceState = {
      pluginId: manifest.pluginId,
      installationId: 'inst_p5_web',
      dataSchemaVersion: 1,
      values: {},
      records: {},
      processedCorrelationIds: [],
      updatedAtEpochMs: 1_765_600_000_000,
      activeRouteId: 'main',
      routeStack: [],
      routeArgs: {},
    };

    // Main screen only renders 'main' nodes
    const renderMain = renderPluginDocument(manifest, document, startState, caps, profile);
    assert.equal(renderMain.ok, true);
    assert.ok(renderMain.visibleNodes.some((rn) => rn.node.nodeId === navId));
    assert.equal(renderMain.visibleNodes.some((rn) => rn.node.nodeId === timerId), false);

    // Navigate to 'tools' with routeArgs
    const navExec = executePluginNodeAction(
      manifest,
      document,
      startState,
      caps,
      navId,
      {},
      {
        pluginId: manifest.pluginId,
        installationId: 'inst_p5_web',
        schemaVersion: 1,
        capabilityName: 'plugin.localComputation',
        correlationId: 'p5_nav',
        nowEpochMs: 1_765_600_001_000,
      },
      profile
    );
    assert.equal(navExec.status, 'applied');
    assert.equal(navExec.nextState.activeRouteId, 'tools');
    assert.equal(navExec.nextState.routeArgs?.focus, 'breathe');
    assert.deepEqual(navExec.nextState.routeStack, ['main']);

    // Tools screen renders timer, search, distill, wikilink blocks
    const renderTools = renderPluginDocument(manifest, document, navExec.nextState, caps, profile);
    assert.equal(renderTools.ok, true);
    assert.ok(renderTools.visibleNodes.some((rn) => rn.node.nodeId === distillId));

    // Execute rule-based distiller offline with zero AI calls
    const distillExec = executePluginNodeAction(
      manifest,
      document,
      navExec.nextState,
      caps,
      distillId,
      {
        source_text: '# Reflection\n- Felt steadier after breathing\nAction: Drink water\nNext step tomorrow?\n[[Evening Calm]]',
      },
      {
        pluginId: manifest.pluginId,
        installationId: 'inst_p5_web',
        schemaVersion: 1,
        capabilityName: 'plugin.localComputation',
        correlationId: 'p5_distill',
        nowEpochMs: 1_765_600_002_000,
      },
      profile
    );
    assert.equal(distillExec.status, 'applied');
    assert.equal(distillExec.nextState.values['distill_notice'], DeterministicRuleDistiller.NON_AI_NOTICE);
    assert.match(distillExec.nextState.values['distill_output'] || '', /Evening Calm/);
    assert.equal((distillExec.nextState.records['notes'] ?? []).length, 1);

    // Runtime-computed distill_output & distill_notice MUST survive renderPluginDocument even when not declared in document.variables
    const renderedAfterDistill = renderPluginDocument(
      manifest,
      document,
      distillExec.nextState,
      caps,
      profile
    );
    assert.equal(renderedAfterDistill.ok, true);
    assert.equal(
      renderedAfterDistill.resolvedVariables['distill_notice'],
      DeterministicRuleDistiller.NON_AI_NOTICE
    );
    assert.match(renderedAfterDistill.resolvedVariables['distill_output'] || '', /Evening Calm/);

    // Navigate back cleanly restores 'main'
    const backRes = navigatePluginRouteBack(distillExec.nextState, document, 1_765_600_003_000);
    assert.equal(backRes.status, 'applied');
    assert.equal(backRes.nextState.activeRouteId, 'main');
    assert.deepEqual(backRes.nextState.routeStack, []);
  });

  it('2b. Exercises DeterministicRuleDistiller edge cases, SearchEngine filters/ranking, and WikiLinkEngine archive exclusion', () => {
    // 1) Distiller: empty input
    const emptyRes = DeterministicRuleDistiller.distill('   \n  ');
    assert.equal(emptyRes.normalizedInputLength, 0);
    assert.match(emptyRes.structuredMarkdown, /No source text provided/);

    // 2) Distiller: 8000+ code points cap + deduplication + alias normalization + javascript: rejection
    const longBody = 'Calm\n'.repeat(2100);
    const edgeInput = [
      '# Evening Review',
      '# Evening Review',
      '- Practice slow exhales',
      '- Practice slow exhales',
      'Action: Prepare tomorrow block',
      'What shifted my focus?',
      'Links: [[Evening Calm|calm practice]] and [[javascript:alert(1)]]',
      'Unstructured reflection sentence.',
      longBody,
    ].join('\n');
    const edgeRes = DeterministicRuleDistiller.distill(edgeInput);
    assert.equal(edgeRes.wasTruncated, true);
    assert.deepEqual(edgeRes.headings, ['Evening Review']);
    assert.deepEqual(edgeRes.bullets, ['Practice slow exhales']);
    assert.deepEqual(edgeRes.nextActions, ['Action: Prepare tomorrow block']);
    assert.deepEqual(edgeRes.openQuestions, ['What shifted my focus?']);
    assert.deepEqual(edgeRes.wikiLinks, ['Evening Calm']);
    assert.ok(edgeRes.preservedSourceLines.includes('Unstructured reflection sentence.'));

    // 3) SearchEngine: PARA, favorites, drafts, archive exclusion, and title > tag > body scoring
    const mkNote = (
      id: string,
      title: string,
      para: string,
      body: string,
      opts: Partial<PluginRecordItem> = {}
    ): PluginRecordItem => ({
      id,
      pluginId: 'org.cairn.p5-notes',
      schemaVersion: 1,
      fields: { title, para_category: para, body, tags: opts.tags?.join(',') ?? '' },
      summary: `Title: ${title} • PARA: ${para}`,
      createdAt: '2026-12-10T09:00:00Z',
      updatedAt: opts.updatedAt ?? '2026-12-10T09:00:00Z',
      idempotencyKey: `k_${id}`,
      tags: opts.tags ?? [],
      isDraft: opts.isDraft ?? false,
      isFavorite: opts.isFavorite ?? false,
      isArchived: opts.isArchived ?? false,
      wikiLinks: opts.wikiLinks ?? [],
      editHistoryCount: 1,
    });

    const collections: Record<string, PluginRecordItem[]> = {
      notes: [
        mkNote('n1', 'Focus Anchor', 'Project', 'Links to [[Evening Calm]] and [[Missing Bridge]]', {
          tags: ['deep'],
          isFavorite: true,
        }),
        mkNote('n2', 'Evening Calm', 'Area', 'Practice breath pacing before sleep', {
          tags: ['focus'],
          isDraft: true,
          updatedAt: '2026-12-10T10:00:00Z',
        }),
        mkNote('n3', 'Old Focus Log', 'Archive', 'Archived focus note linking [[Evening Calm]]', {
          tags: ['focus'],
          isArchived: true,
        }),
      ],
    };

    // Archived excluded by default; title match n1 outranks tag-only match n2 when querying "anchor" or "focus"
    const focusHits = PluginTier2SearchEngine.searchRecords(collections, {
      queryText: 'focus',
      collectionId: 'notes',
      includeArchived: false,
    });
    assert.deepEqual(focusHits.map((h) => h.record.id), ['n1', 'n2']);

    // Favorites + Project filter
    const favHits = PluginTier2SearchEngine.searchRecords(collections, {
      favoritesOnly: true,
      paraFilter: 'Project',
    });
    assert.deepEqual(favHits.map((h) => h.record.id), ['n1']);

    // Drafts + includeArchived=true
    const draftHits = PluginTier2SearchEngine.searchRecords(collections, {
      draftsOnly: true,
    });
    assert.deepEqual(draftHits.map((h) => h.record.id), ['n2']);
    const archivedHits = PluginTier2SearchEngine.searchRecords(collections, {
      queryText: 'focus',
      includeArchived: true,
    });
    assert.equal(archivedHits.length, 3);

    // 4) WikiLinkEngine: excludes archived note n3 from backlinks & resolves dangling 'Missing Bridge'
    const wikiIdx = PluginWikiLinkEngine.buildIndex(collections.notes);
    assert.equal(wikiIdx.totalNotes, 2);
    assert.equal(wikiIdx.backlinksByRecordId['n2']?.length, 1);
    assert.equal(wikiIdx.backlinksByRecordId['n2']?.[0].sourceRecordId, 'n1');
    assert.deepEqual(
      wikiIdx.danglingLinks.map((d) => d.targetTitle),
      ['Missing Bridge']
    );

    const stub = PluginWikiLinkEngine.createNoteRecordForDanglingTarget({
      pluginId: 'org.cairn.p5-notes',
      schemaVersion: 1,
      targetTitle: 'Missing Bridge',
      nowEpochMs: 1_765_600_100_000,
      correlationId: 'wiki_stub_1',
    });
    const resolvedIdx = PluginWikiLinkEngine.buildIndex([...collections.notes, stub]);
    assert.equal(resolvedIdx.danglingLinks.length, 0);
  });

  it('3. Verifies Web & Native Phase 5 UI/Contract parity, Ink & Ember hygiene, and contract tests #83-#85', () => {
    const pluginUiDir = path.join(ROOT, 'src/components/plugins');
    const webTsx = fs
      .readdirSync(pluginUiDir)
      .filter((f) => f.endsWith('.tsx'))
      .map((f) => fs.readFileSync(path.join(pluginUiDir, f), 'utf8'))
      .join('\n');
    const webRenderer = fs.readFileSync(
      path.join(ROOT, 'src/components/plugins/PluginDeclarativeRenderer.tsx'),
      'utf8'
    );

    for (const marker of [
      'Screens &amp; Navigation',
      'Manage Screens',
      'Manage Screens &amp; Sub-Routes',
      'Screen Location',
      'Target Sub-Screen Route',
      'Timer Minutes (1–30 min bounded UI countdown)',
      'Auto-pause on screen switch',
      'Completion Sound Hook',
      'Target Collection Name',
      'Debounce (ms, 100–1000)',
      'Deterministic Non-AI Extraction',
      'Notes Collection Name',
      'Include Reverse Backlinks',
      'Exclude Archived Notes',
      'Allow Creating Stub Notes',
    ]) {
      assert.ok(webTsx.includes(marker), `src/components/plugins/*.tsx missing Phase 5 marker "${marker}"`);
    }

    for (const src of [webTsx, webRenderer]) {
      for (const banned of [
        'bg-gradient-',
        'backdrop-blur',
        'animate-pulse',
        'animate-bounce',
        'animate-ping',
        'border-l-2',
        'border-l-4',
        'font-black',
        'text-white',
      ]) {
        assert.ok(!src.includes(banned), `Web plugin UI contains banned class "${banned}"`);
      }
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

    for (const field of [
      'val debounceMs: Int = 300',
      'val autoPause: Boolean = true',
      'val soundHook: String? = null',
      'val includeBacklinks: Boolean = true',
      'val excludeArchived: Boolean = true',
      'val allowDanglingCreation: Boolean = true',
    ]) {
      assert.ok(schemaKt.includes(field), `PluginSchemaAndProfile.kt missing Phase 5 field "${field}"`);
    }

    for (const fn of [
      'fun addRouteToDraft(',
      'fun updateRouteInDraft(',
      'fun deleteRouteFromDraft(',
      'fun setNodeRoute(',
      'activeRouteId: String? = null',
    ]) {
      assert.ok(contractsKt.includes(fn), `PluginVisualBuilderContracts.kt missing Phase 5 helper "${fn}"`);
    }

    for (const vmMethod of [
      'fun addEditorRoute(',
      'fun updateEditorRoute(',
      'fun deleteEditorRoute(',
      'fun setEditorNodeRoute(',
      'activeRouteId: String? = null',
    ]) {
      assert.ok(vmKt.includes(vmMethod), `SanctuaryViewModel.kt missing Phase 5 method "${vmMethod}"`);
    }

    for (const marker of [
      'SCREENS & NAVIGATION',
      'Manage Screens',
      'ScreenManagerDialog',
      'Screen Location',
      'Navigation Target Settings',
      'Bounded Timer Configuration',
      'Auto-Pause on Screen Switch',
      'Completion Sound Hook',
      'Offline Search Bar Settings',
      'Rule-Based Note Distiller Settings',
      '[[WikiLink]] Graph Index Settings',
      'Include Reverse Backlinks',
      'Exclude Archived Notes',
      'Allow Creating Stub Notes',
    ]) {
      assert.ok(screensKt.includes(marker), `PluginsScreens.kt missing Phase 5 UI marker "${marker}"`);
    }

    for (const bannedRawToken of ['Color.White', 'Color.Black', 'Color(0x', 'FontWeight.Black']) {
      assert.ok(!screensKt.includes(bannedRawToken), `PluginsScreens.kt contains prohibited raw token "${bannedRawToken}"`);
    }

    assert.ok(contractTestKt.includes('fun `83 '), 'PluginPlatformContractTest missing #83');
    assert.ok(contractTestKt.includes('fun `84 '), 'PluginPlatformContractTest missing #84');
    assert.ok(contractTestKt.includes('fun `85 '), 'PluginPlatformContractTest missing #85');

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

    // Repaired Phase 5 behavioral contracts on Web & Native
    assert.ok(
      webRenderer.includes('debouncedQuery') && webRenderer.includes('clampedDebounceMs'),
      'PluginDeclarativeRenderer must implement search_bar debounceMs'
    );
    assert.ok(
      webRenderer.includes('renderedDistillOutput') && webRenderer.includes("renderResult.resolvedVariables['distill_output']"),
      'PluginDeclarativeRenderer must render persisted distill_output'
    );
    assert.ok(
      !webRenderer.match(/setSecondsLeft\(\(prev\)\s*=>\s*\{[\s\S]*?onExecute\(/),
      'PluginDeclarativeRenderer must NOT call onExecute inside setSecondsLeft state updater'
    );
    assert.ok(
      webTsx.includes('Accessibility Label') && webTsx.includes("selectedNode.soundHook || 'none'"),
      'PluginBuilderView must expose Accessibility Label under advanced controls and default soundHook honestly to none'
    );
    assert.ok(
      !screensKt.includes('onNavigatePluginRoute(destRoute, node.targetRouteArgs)\n                                    onExecuteAction'),
      'PluginsScreens.kt NAVIGATE_ROUTE must not double-dispatch navigate + execute coroutines'
    );
    assert.ok(
      screensKt.includes('debouncedQuery') && screensKt.includes('clampedDebounceMs') && vmKt.includes('previewAudioToneSafe'),
      'Native PluginsScreens.kt and SanctuaryViewModel.kt must wire debounced search_bar and non-alarm timer audio cues'
    );
  });
});
