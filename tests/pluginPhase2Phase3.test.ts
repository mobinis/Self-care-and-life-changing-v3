import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  ALLOWED_PLUGIN_CAPABILITIES,
  PLUGIN_NODE_TYPE_LABELS,
  type PluginNodeTypeId,
  type PluginPaletteItem,
} from '../src/plugins/pluginSchema';
import {
  addNodeFromPalette,
  compileDraftToManifestAndDoc,
  compileDraftToZipBytes,
  createDefaultDraft,
  describeBlockInPlainEnglish,
  describePermissionInPlainEnglish,
  describeTemplateGoal,
  explainIssueInPlainEnglish,
  PALETTE_ITEMS,
  STARTER_TEMPLATES,
  startEditorSession,
} from '../src/plugins/pluginEditorEngine';
import { readPluginZipSync } from '../src/plugins/pluginZip';
import { validatePluginEntries } from '../src/plugins/pluginValidator';
import {
  createMemoryPluginStorageDriver,
  IsolatedPluginStore,
} from '../src/plugins/pluginStorage';
import {
  executePluginNodeAction,
  renderPluginDocument,
} from '../src/plugins/pluginInterpreter';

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

describe('Phase 2 & Phase 3 Guided Visual Builder + Native Static Parity', () => {
  it('1. Auto-syncs starter field & text variable when adding form or state_write blocks in Web builder', () => {
    const emptyDraft = {
      ...createDefaultDraft('draft_empty', 'org.cairn.starter-form', 'Starter Form'),
      document: {
        schemaVersion: 1,
        variables: [],
        nodes: [],
        connections: [],
      },
    };
    const formItem = PALETTE_ITEMS.find((p) => p.nodeType === 'form');
    const stateItem: PluginPaletteItem = {
      id: 'pal_test_state_write',
      category: 'Forms & Storage',
      title: 'Quick Choice Writer',
      description: 'Write a structured note value into plugin storage.',
      nodeType: 'state_write',
      defaultTitle: 'Quick Note Entry',
      defaultBody: 'Saved locally in plugin storage only.',
      defaultActionLabel: 'Save Entry',
      capabilityRequired: 'plugin.storage',
      defaultCollection: 'checkins',
    };
    assert.ok(formItem);

    const sessionAfterForm = addNodeFromPalette(startEditorSession(emptyDraft), formItem);
    assert.equal(sessionAfterForm.draft.document.variables.length, 1);
    assert.equal(sessionAfterForm.draft.document.variables[0].key, 'note');
    assert.equal(sessionAfterForm.draft.document.variables[0].type, 'text');
    assert.equal(sessionAfterForm.draft.document.variables[0].maxLength, 280);

    const addedForm = sessionAfterForm.draft.document.nodes[0];
    assert.equal(addedForm.fields?.length, 1);
    assert.equal(addedForm.fields?.[0].targetVariable, 'note');
    assert.equal(addedForm.fields?.[0].valueType, 'text');
    assert.equal(
      sessionAfterForm.issues.filter((i) => i.severity === 'error').length,
      0,
      `Expected no blocking errors after auto-sync: ${JSON.stringify(sessionAfterForm.issues)}`
    );

    const sessionAfterState = addNodeFromPalette(sessionAfterForm, stateItem);
    assert.equal(sessionAfterState.draft.document.variables.length, 1);
    const addedState = sessionAfterState.draft.document.nodes[1];
    assert.equal(addedState.fields?.length, 1);
    assert.equal(addedState.fields?.[0].targetVariable, 'note');
  });

  it('2. Plain-English helpers cover every template, block type, permission, and validation code', () => {
    for (const tpl of STARTER_TEMPLATES) {
      const desc = describeTemplateGoal(tpl.id);
      assert.ok(desc.length >= 20, `Template ${tpl.id} description missing`);
    }

    for (const typeId of Object.keys(PLUGIN_NODE_TYPE_LABELS) as PluginNodeTypeId[]) {
      const desc = describeBlockInPlainEnglish(typeId);
      assert.ok(desc.length >= 15, `Block ${typeId} description missing`);
    }

    for (const cap of ALLOWED_PLUGIN_CAPABILITIES) {
      const desc = describePermissionInPlainEnglish(cap);
      assert.ok(desc.length >= 20, `Permission ${cap} description missing`);
    }

    const sampleCodes = [
      'MISSING_DISPLAY_NAME',
      'INVALID_PLUGIN_ID',
      'INVALID_VERSION',
      'EMPTY_GRAPH',
      'MISSING_NODE_TITLE',
      'UNKNOWN_FIELD_VAR',
      'CAPABILITY_DENIED',
      'MIN_TOUCH_TARGET_TOO_SMALL',
      'QUOTA_EXCEEDED',
      'GRAPH_CYCLE_PROHIBITED',
      'NETWORK_FORBIDDEN',
      'MISSING_CONFIRMATION_PROMPT',
    ];
    for (const code of sampleCodes) {
      const exp = explainIssueInPlainEnglish({
        severity: 'error',
        code,
        message: 'Diagnostic check failed',
      });
      assert.ok(exp.headline.length >= 8);
      assert.ok(exp.fixHint.length >= 10);
      assert.ok(exp.technicalDetail.includes(`[${code}]`));
    }
  });

  it('3. Guided Web draft -> compile -> ZIP -> stage -> activate -> interactive execution roundtrip passes', async () => {
    const base = STARTER_TEMPLATES[0].draft;
    let session = startEditorSession({
      ...base,
      displayName: 'Evening Guided Reflection',
      description: 'Offline gratitude note and calm check-in',
    });
    const summaryItem = PALETTE_ITEMS.find((p) => p.nodeType === 'card');
    assert.ok(summaryItem);
    session = addNodeFromPalette(session, summaryItem);

    const { manifest, document } = compileDraftToManifestAndDoc(session.draft);
    assert.equal(manifest.displayName, 'Evening Guided Reflection');
    assert.equal(manifest.networkAllowed, false);

    const zipBytes = await compileDraftToZipBytes(session.draft);
    const entries = readPluginZipSync(zipBytes);
    const validation = validatePluginEntries(entries);
    assert.equal(validation.valid, true, JSON.stringify(validation.issues));

    const store = new IsolatedPluginStore(createMemoryPluginStorageDriver());
    const staged = store.stageAndValidatePackage(entries);
    assert.ok(staged.record, JSON.stringify(staged.report.issues));
    const activated = store.activateStagedPlugin(
      staged.record.pluginId,
      staged.record.manifestSha256,
      manifest.requestedCapabilities,
      true
    );
    assert.equal(activated.ok, true);
    if (!activated.ok) throw new Error(activated.error);
    assert.equal(activated.record.lifecycleState, 'enabled');

    const formNode = document.nodes.find((n) => n.type === 'form');
    assert.ok(formNode);
    const state0 = store.loadInstanceState(staged.record.pluginId, activated.record.installationId);
    const execRes = executePluginNodeAction(
      manifest,
      document,
      state0,
      new Set(manifest.requestedCapabilities),
      formNode.nodeId,
      { state: 'calm', note: 'Slow breath before sleep' },
      {
        pluginId: manifest.pluginId,
        installationId: activated.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.storage',
        correlationId: 'phase3_roundtrip_1',
        nowEpochMs: 1_765_100_000_000,
      }
    );
    assert.equal(execRes.status, 'applied');
    const rendered = renderPluginDocument(
      manifest,
      document,
      execRes.nextState,
      new Set(manifest.requestedCapabilities)
    );
    assert.equal(rendered.ok, true);
    assert.equal(
      (rendered.recordCollections['checkins'] || []).length,
      1
    );
  });

  it('4. Web Plugins UI modules render 3-step guided flow & respect UI hygiene constraints', () => {
    const pluginUiDir = path.join(ROOT, 'src/components/plugins');
    const tsxFiles = fs
      .readdirSync(pluginUiDir)
      .filter((f) => f.endsWith('.tsx'))
      .map((f) => fs.readFileSync(path.join(pluginUiDir, f), 'utf8'));
    const tsx = tsxFiles.join('\n');
    for (const marker of [
      '1. Pick Template & Name',
      '2. Design & Preview',
      '3. Check & Install',
      'Show Advanced Controls',
      'Hide Advanced Controls',
      'Live Interactive Preview',
      'Ready to install',
      'min-h-[44px]',
      'tabular-nums',
    ]) {
      assert.ok(tsx.includes(marker), `src/components/plugins/*.tsx missing "${marker}"`);
    }
    assert.match(tsx, /Install &(?:amp;)? Open Add-On/, 'src/components/plugins/*.tsx missing Install & Open Add-On CTA');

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
      assert.ok(!tsx.includes(banned), `src/components/plugins/*.tsx contains prohibited class "${banned}"`);
    }
  });

  it('5. Native Kotlin Phase 2 runtime hardening, contract tests & Phase 3 guided builder pass static checks', () => {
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
    const iconsKt = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/CairnIcons.kt'),
      'utf8'
    );
    const contractTestKt = fs.readFileSync(
      path.join(ROOT, 'native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt'),
      'utf8'
    );

    // Phase 2 hardening invariants
    assert.ok(schemaKt.includes('storeLock'), 'IsolatedPluginStore missing storeLock');
    assert.ok(schemaKt.includes('.tmp'), 'IsolatedPluginStore missing atomic .tmp writes');
    assert.ok(schemaKt.includes('renameTo'), 'IsolatedPluginStore missing atomic renameTo');
    assert.ok(
      schemaKt.includes('!it.isArchived') && schemaKt.includes('normalizeTargetKey'),
      'WIKILINK_INDEX duplicate non-archived check missing'
    );

    assert.ok(
      vmKt.includes('private val pluginIoDispatcher'),
      'SanctuaryViewModel missing pluginIoDispatcher'
    );
    const pluginSectionIdx = vmKt.indexOf('fun refreshPlugins()');
    assert.ok(pluginSectionIdx > 0, 'SanctuaryViewModel missing plugin section start');
    assert.ok(
      vmKt.includes('savedStateHandle["selectedPluginId"]'),
      'SanctuaryViewModel missing savedStateHandle selectedPluginId sync'
    );
    const vmTail = vmKt.slice(pluginSectionIdx);
    assert.ok(
      !vmTail.includes('Dispatchers.IO'),
      'SanctuaryViewModel plugin/editor section must use pluginIoDispatcher instead of raw Dispatchers.IO'
    );

    // Contract Test #35 fix + Tests #77-#79 present
    assert.ok(contractTestKt.includes('fun `35 '), 'Test #35 missing');
    assert.match(contractTestKt, /synthetic legacy/i, 'Test #35 synthetic legacy rejection check missing');
    assert.ok(contractTestKt.includes('fun `77 '), 'Test #77 missing');
    assert.ok(contractTestKt.includes('fun `78 '), 'Test #78 missing');
    assert.ok(contractTestKt.includes('fun `79 '), 'Test #79 missing');

    // Phase 3 shared contract invariants
    assert.ok(contractsKt.includes('data class BuilderIssueExplanation'));
    assert.ok(contractsKt.includes('fun describeTemplateGoal('));
    assert.ok(contractsKt.includes('fun describeBlockInPlainEnglish('));
    assert.ok(contractsKt.includes('fun describePermissionInPlainEnglish('));
    assert.ok(contractsKt.includes('fun explainIssueInPlainEnglish('));
    const exportContextKt = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/plugins/PluginExportContext.kt'),
      'utf8'
    );
    assert.ok(contractsKt.includes('Offline Studio Preview'), 'Must preserve previewSupport contract string');
    assert.ok(exportContextKt.includes('NOT SUPPORTED'), 'Must preserve unsupported tier marker in PluginExportContext.kt');

    // Native guided UI screen parity + token hygiene
    for (const marker of [
      'Create or Customize Add-On',
      '1. Pick Template & Name',
      '2. Design & Preview',
      '3. Check & Install',
      'Show Advanced Controls',
      'Hide Advanced Controls',
      'LIVE INTERACTIVE PREVIEW',
      'READY TO INSTALL',
      'Install & Open Add-On',
      'PluginVisualBuilderEngine.describeTemplateGoal(',
      'PluginVisualBuilderEngine.describeBlockInPlainEnglish(',
      'PluginVisualBuilderEngine.describePermissionInPlainEnglish(',
      'PluginVisualBuilderEngine.explainIssueInPlainEnglish(',
    ]) {
      assert.ok(screensKt.includes(marker), `PluginsScreens.kt missing "${marker}"`);
    }

    for (const bannedRawToken of ['Color.White', 'Color.Black', 'Color(0x', 'FontWeight.Black']) {
      assert.ok(!screensKt.includes(bannedRawToken), `PluginsScreens.kt contains prohibited raw token "${bannedRawToken}"`);
    }

    // Verify every CairnIcons.<Name> referenced in PluginsScreens.kt actually exists in CairnIcons.kt
    const declaredIcons = new Set(
      [...iconsKt.matchAll(/val\s+([A-Za-z0-9_]+)\s*:\s*ImageVector/g)].map((m) => m[1])
    );
    const usedIcons = new Set(
      [...screensKt.matchAll(/CairnIcons\.([A-Za-z0-9_]+)/g)].map((m) => m[1])
    );
    for (const iconName of usedIcons) {
      assert.ok(declaredIcons.has(iconName), `CairnIcons.${iconName} referenced in PluginsScreens.kt does not exist in CairnIcons.kt`);
    }

    // Balanced braces check across every touched Kotlin source file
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
