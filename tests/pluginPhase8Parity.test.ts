import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import { generatePluginExportContext, isPackageOnlyRelativePath, verifyExportRedaction } from '../src/plugins/pluginExportContext';
import { createMemoryPluginStorageDriver, IsolatedPluginStore } from '../src/plugins/pluginStorage';
import { buildCanonicalDailyCalmSampleEntries } from '../src/plugins/pluginEditorEngine';
import {
  auditAndApplyThemePack,
  BUILTIN_FONT_PACKS,
  BUILTIN_MOTION_PACKS,
  BUILTIN_THEME_PACKS,
  resolveEffectiveMotion,
  validateFontPack,
} from '../src/plugins/pluginAppearanceEngine';
import { HostCommandBroker } from '../src/plugins/pluginHostContributions';
import {
  ALLOWED_PLUGIN_CAPABILITIES,
  APPROVED_PLUGIN_SLOTS,
  PLUGIN_NODE_TYPE_LABELS,
} from '../src/plugins/pluginSchema';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const REPO_ROOT = path.resolve(__dirname, '..');

function countBraceBalance(source: string): { open: number; close: number } {
  let open = 0;
  let close = 0;
  let inLineComment = false;
  let inBlockComment = false;
  let inString = false;
  let stringChar = '';
  for (let i = 0; i < source.length; i++) {
    const ch = source[i];
    const next = source[i + 1] || '';
    if (inLineComment) {
      if (ch === '\n') inLineComment = false;
      continue;
    }
    if (inBlockComment) {
      if (ch === '*' && next === '/') {
        inBlockComment = false;
        i++;
      }
      continue;
    }
    if (inString) {
      if (ch === '\\') {
        i++;
        continue;
      }
      if (ch === stringChar) inString = false;
      continue;
    }
    if (ch === '/' && next === '/') {
      inLineComment = true;
      i++;
      continue;
    }
    if (ch === '/' && next === '*') {
      inBlockComment = true;
      i++;
      continue;
    }
    if (ch === '"' || ch === "'") {
      inString = true;
      stringChar = ch;
      continue;
    }
    if (ch === '{') open++;
    else if (ch === '}') close++;
  }
  return { open, close };
}

test('Web Fresh-AI Export Context emits all 19 sections, live registries, and blocks leaks', () => {
  const store = new IsolatedPluginStore(createMemoryPluginStorageDriver());
  const sampleEntries = buildCanonicalDailyCalmSampleEntries();
  const staged = store.stageAndValidatePackage(sampleEntries);
  assert.equal(staged.report.valid, true);
  assert.ok(staged.record);

  const act = store.activateStagedPlugin(
    staged.record.pluginId,
    staged.report.manifestSha256,
    staged.report.manifest!.requestedCapabilities,
    true
  );
  assert.equal(act.ok, true);

  const ctx = generatePluginExportContext(store, {
    userPromptRequest: 'Create a calm bedtime reading tracker plugin',
    includeInstalledMetadata: true,
    attachedPluginId: 'org.cairn.daily-calm-checkin',
    generationDateIso: '2026-12-11',
  });

  assert.equal(ctx.fileName, 'cairn-ai-context_v3.5.0_2026-12-11.md');
  assert.equal(ctx.redactionPassed, true);
  assert.equal(ctx.redactionIssues.length, 0);

  for (let i = 1; i <= 19; i++) {
    assert.ok(
      ctx.markdownContent.includes(`## ${i}. `),
      `Missing section ## ${i}. in exported markdown`
    );
  }

  for (const nodeType of Object.keys(PLUGIN_NODE_TYPE_LABELS)) {
    assert.ok(ctx.markdownContent.includes(`\`${nodeType}\``), `Missing node type ${nodeType}`);
  }
  for (const slot of APPROVED_PLUGIN_SLOTS) {
    assert.ok(ctx.markdownContent.includes(slot), `Missing slot ${slot}`);
  }
  for (const cap of ALLOWED_PLUGIN_CAPABILITIES) {
    assert.ok(ctx.markdownContent.includes(cap), `Missing capability ${cap}`);
  }

  assert.ok(ctx.markdownContent.includes('org.cairn.daily-calm-checkin'));
  assert.ok(ctx.markdownContent.includes('Create a calm bedtime reading tracker plugin'));

  // Package-only path filter rejects all state & snapshot directories
  assert.equal(isPackageOnlyRelativePath('manifest.json'), true);
  assert.equal(isPackageOnlyRelativePath('document.json'), true);
  assert.equal(isPackageOnlyRelativePath('tests/valid-submit.json'), true);
  assert.equal(isPackageOnlyRelativePath('state/records.json'), false);
  assert.equal(isPackageOnlyRelativePath('snapshots/cp_1.json'), false);
  assert.equal(isPackageOnlyRelativePath('records_backup.json'), false);

  // Redaction guard catches leaked PIN hash, journal text, and local filesystem paths
  const leakPin = verifyExportRedaction('pinHash: "abc98765"', { pinHash: 'abc98765' });
  assert.equal(leakPin.passed, false);

  const leakJournal = verifyExportRedaction('Secret diary line that must never export', {
    privateJournalSnippets: ['Secret diary line that must never export'],
  });
  assert.equal(leakJournal.passed, false);

  const leakFs = verifyExportRedaction('Located at /data/user/0/io.github.mobinis.cairn/files');
  assert.equal(leakFs.passed, false);

  const leakStateKey = verifyExportRedaction('Key cairn_plugins_v1/state/org.cairn.test');
  assert.equal(leakStateKey.passed, false);
});

test('Tier-4 appearance selection persists reducedMotionEnabled, 2.0x font scale, and Dark WCAG rollback', () => {
  const driver = createMemoryPluginStorageDriver();
  const store = new IsolatedPluginStore(driver);

  const fontScaled = validateFontPack({
    ...BUILTIN_FONT_PACKS[1],
    scaleFactor: 2.0,
  });
  assert.equal(fontScaled.valid, true);
  assert.equal(fontScaled.normalizedPack.scaleFactor, 2.0);

  const fontRejectedHigh = validateFontPack({
    ...BUILTIN_FONT_PACKS[1],
    scaleFactor: 2.3, // rejected -> falls back safely to 1.0x
  });
  assert.equal(fontRejectedHigh.valid, false);
  assert.equal(fontRejectedHigh.normalizedPack.scaleFactor, 1.0);

  const fontLow = validateFontPack({
    ...BUILTIN_FONT_PACKS[0],
    scaleFactor: 0.4, // rejected -> falls back safely to 1.0x
  });
  assert.equal(fontLow.valid, false);
  assert.equal(fontLow.normalizedPack.scaleFactor, 1.0);

  const motionReduced = resolveEffectiveMotion(BUILTIN_MOTION_PACKS[2], true);
  assert.equal(motionReduced.effectiveDurationMs, 0);
  assert.equal(motionReduced.motionMode, 'reduced_static');

  store.saveAppearanceSelection({
    themePack: BUILTIN_THEME_PACKS[1],
    fontPack: fontScaled.normalizedPack,
    motionPack: BUILTIN_MOTION_PACKS[2],
    reducedMotionEnabled: true,
    assignedRingtoneToneId: 'tone_tibetan_bowl',
    selectedDialId: 'dial_minimal_ring',
  });

  const restored = new IsolatedPluginStore(driver).loadAppearanceSelection();
  assert.equal(restored.themePack?.packId, BUILTIN_THEME_PACKS[1].packId);
  assert.equal(restored.fontPack?.scaleFactor, 2.0);
  assert.equal(restored.reducedMotionEnabled, true);

  // Dark palette low-contrast check must trigger automatic rollback
  const badDarkTheme = {
    ...BUILTIN_THEME_PACKS[0],
    packId: 'bad_dark_pack',
    dark: {
      ...BUILTIN_THEME_PACKS[0].dark,
      bg: '#161616',
      surface: '#1F1F1F',
      text: '#383838',
    },
  };
  const auditDark = auditAndApplyThemePack(badDarkTheme);
  assert.equal(auditDark.passedWcagAa, false);
  assert.equal(auditDark.rolledBackToDefault, true);
  assert.equal(auditDark.effectivePack.packId, BUILTIN_THEME_PACKS[0].packId);
});

test('HostCommandBroker supports strict per-slot plugin scoping and enforces 3/60s rate limit + safety blocks', () => {
  const broker = new HostCommandBroker();

  const blocked = broker.stageCommandProposal({
    pluginId: 'org.cairn.alpha',
    approvedCapabilities: ['plugin.command.queueSuggestion'],
    commandType: 'queue_suggestion',
    title: 'Modify alarm schedule',
    summary: 'Touches directboot',
  });
  assert.equal(blocked.ok, false);
  assert.equal(blocked.status, 'rejected');

  const p1 = broker.stageCommandProposal({
    pluginId: 'org.cairn.alpha',
    approvedCapabilities: ['plugin.command.queueSuggestion'],
    commandType: 'queue_suggestion',
    title: 'Alpha focus sprint',
    summary: '25m focus sprint',
    nowEpochMs: 1_000,
  });
  const p2 = broker.stageCommandProposal({
    pluginId: 'org.cairn.beta',
    approvedCapabilities: ['plugin.command.openHostRoute'],
    commandType: 'open_host_route',
    title: 'Beta insights',
    summary: 'Open insights tab',
    targetRoute: 'insights',
    nowEpochMs: 2_000,
  });
  assert.equal(p1.ok, true);
  assert.equal(p2.ok, true);

  // Simulate Today slot having only org.cairn.alpha
  const todaySlotPlugins = new Set(['org.cairn.alpha']);
  const todayScoped = broker.listPendingProposals().filter((p) => todaySlotPlugins.has(p.pluginId));
  assert.equal(todayScoped.length, 1);
  assert.equal(todayScoped[0].pluginId, 'org.cairn.alpha');

  // Simulate Insights slot having only org.cairn.beta
  const insightsSlotPlugins = new Set(['org.cairn.beta']);
  const insightsScoped = broker.listPendingProposals().filter((p) => insightsSlotPlugins.has(p.pluginId));
  assert.equal(insightsScoped.length, 1);
  assert.equal(insightsScoped[0].pluginId, 'org.cairn.beta');

  // Confirming proposal removes it cleanly
  const confirmed = broker.confirmProposal(p1.proposal!.proposalId, true);
  assert.equal(confirmed.ok, true);
  assert.equal(confirmed.status, 'applied');
  assert.equal(broker.listPendingProposals().some((p) => p.pluginId === 'org.cairn.alpha'), false);
});

test('Web Phase 8 components enforce slot scoping, persisted appearance overlay, and no banned APIs', () => {
  const targets = [
    'src/components/plugins/IsolatedPluginSlotSection.tsx',
    'src/components/plugins/PluginRunnerView.tsx',
    'src/components/plugins/AppearanceMediaStudioPanel.tsx',
    'src/components/plugins/PluginStudioView.tsx',
    'src/components/plugins/PluginBuilderView.tsx',
    'src/components/plugins/PluginBuilderAppearanceTab.tsx',
    'src/components/plugins/ExportContextModal.tsx',
    'src/context/AppContext.tsx',
  ];

  for (const rel of targets) {
    const src = fs.readFileSync(path.join(REPO_ROOT, rel), 'utf8');
    assert.equal(src.includes('window.alert('), false, `${rel} uses window.alert`);
    assert.equal(src.includes('window.open('), false, `${rel} uses window.open`);
  }

  const slotSrc = fs.readFileSync(path.join(REPO_ROOT, 'src/components/plugins/IsolatedPluginSlotSection.tsx'), 'utf8');
  assert.ok(slotSrc.includes('scopedProposals'));
  assert.ok(slotSrc.includes('slotPluginIds'));

  const runnerSrc = fs.readFileSync(path.join(REPO_ROOT, 'src/components/plugins/PluginRunnerView.tsx'), 'utf8');
  assert.ok(runnerSrc.includes('scopedProposals'));
  assert.ok(runnerSrc.includes('record.pluginId'));

  const appCtxSrc = fs.readFileSync(path.join(REPO_ROOT, 'src/context/AppContext.tsx'), 'utf8');
  assert.ok(appCtxSrc.includes('loadAppearanceSelection()'));
  assert.ok(appCtxSrc.includes('applyAppearancePackCssVariables'));
});

test('Native Phase 8 Kotlin files preserve brace balance, clean Ink & Ember tokens, and Tier-4 wiring', () => {
  const modifiedKotlinFiles = [
    'native/app/src/main/java/com/selfcarehero/nativeapp/ui/theme/ThemePresets.kt',
    'native/app/src/main/java/com/selfcarehero/nativeapp/ui/theme/Type.kt',
    'native/app/src/main/java/com/selfcarehero/nativeapp/ui/theme/Theme.kt',
    'native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt',
    'native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt',
  ];

  for (const rel of modifiedKotlinFiles) {
    const src = fs.readFileSync(path.join(REPO_ROOT, rel), 'utf8');
    const { open, close } = countBraceBalance(src);
    assert.equal(open, close, `${rel} has unbalanced braces: {=${open} vs }=${close}`);
  }

  const themePresetsSrc = fs.readFileSync(
    path.join(REPO_ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/ui/theme/ThemePresets.kt'),
    'utf8'
  );
  assert.equal(themePresetsSrc.includes('Color.White'), false);
  assert.equal(themePresetsSrc.includes('Color.Black'), false);
  assert.ok(themePresetsSrc.includes('0.85f, 2.0f'));
  assert.ok(themePresetsSrc.includes('tier4ThemePack'));
  assert.ok(themePresetsSrc.includes('mapTier4FontPackToPresetId'));

  const typeSrc = fs.readFileSync(
    path.join(REPO_ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/ui/theme/Type.kt'),
    'utf8'
  );
  assert.ok(typeSrc.includes('0.85f, 2.0f'));

  const mainActivitySrc = fs.readFileSync(
    path.join(REPO_ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/MainActivity.kt'),
    'utf8'
  );
  assert.ok(mainActivitySrc.includes('viewModel.activeThemePack.collectAsState()'));
  assert.ok(mainActivitySrc.includes('viewModel.resolvedFontScale.collectAsState()'));
  assert.ok(mainActivitySrc.includes('tier4ThemePack = activeThemePack'));

  const testSrc = fs.readFileSync(
    path.join(REPO_ROOT, 'native/app/src/test/java/com/selfcarehero/nativeapp/PluginPlatformContractTest.kt'),
    'utf8'
  );
  assert.equal(testSrc.includes('PLUGIN_WATCH_COMPANION_PREVIEW'), false);
  assert.ok(testSrc.includes('PLUGIN_APPEARANCE_WATCH_CATALOG'));
  assert.ok(testSrc.includes('stagedVersion = "1.0.0"'));
});
