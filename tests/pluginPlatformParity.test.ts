import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  ALLOWED_PLUGIN_CAPABILITIES,
  ALLOWED_VALUE_TYPES,
  APPROVED_PLUGIN_SLOTS,
  createHostCompatibilityProfile,
  EXPLICITLY_DENIED_CAPABILITIES,
  PLUGIN_NODE_TYPE_LABELS,
  type PluginInstanceState,
  type PluginManifest,
} from '../src/plugins/pluginSchema';
import {
  encodeUtf8,
  readPluginZipSync,
  sha256Hex,
  writeDeterministicPluginZip,
} from '../src/plugins/pluginZip';
import { validatePluginEntries } from '../src/plugins/pluginValidator';
import {
  createMemoryPluginStorageDriver,
  IsolatedPluginStore,
} from '../src/plugins/pluginStorage';
import {
  executePluginNodeAction,
  renderPluginDocument,
} from '../src/plugins/pluginInterpreter';
import {
  DeterministicRuleDistiller,
  NON_AI_NOTICE,
  PluginTier2SearchEngine,
  PluginWikiLinkEngine,
} from '../src/plugins/pluginTier2Engine';
import {
  addNodeFromPalette,
  buildCanonicalDailyCalmSampleEntries,
  buildCanonicalSampleEntriesBySlug,
  compileDraftToZipBytes,
  connectNodes,
  createDefaultDraft,
  describeNodeForAccessibility,
  duplicateNode,
  moveNodeByStep,
  moveNodeToIndex,
  PALETTE_ITEMS,
  redoEditorSession,
  simulatePluginDraft,
  STARTER_TEMPLATES,
  startEditorSession,
  undoEditorSession,
} from '../src/plugins/pluginEditorEngine';
import {
  getActiveSlotPluginRenders,
  runAndCommitPluginAction,
} from '../src/plugins/pluginHostBridge';
import { resolveBottomNavGroup, resolveScreenMeta } from '../src/utils/todayNavigation';
import { STORAGE_VERSION } from '../src/services/storagePersistence';

const ROOT = path.resolve(import.meta.dirname, '..');
const fixture = JSON.parse(
  fs.readFileSync(path.join(ROOT, 'tests/fixtures/plugin-contract-v1.json'), 'utf8')
);
const nativeHostProfileDoc = JSON.parse(
  fs.readFileSync(path.join(ROOT, 'docs/plugin-context/HOST_COMPATIBILITY_PROFILE.json'), 'utf8')
);

function buildValidPackageEntries(overrides?: {
  manifest?: Partial<PluginManifest>;
  document?: Record<string, unknown>;
  extraEntries?: Record<string, Uint8Array>;
}): Record<string, Uint8Array> {
  const canonical = buildCanonicalDailyCalmSampleEntries();
  const baseManifest = JSON.parse(new TextDecoder().decode(canonical['manifest.json']));
  const baseDoc = JSON.parse(new TextDecoder().decode(canonical['document.json']));
  const mergedManifest = { ...baseManifest, ...(overrides?.manifest || {}) };
  const mergedDoc = { ...baseDoc, ...(overrides?.document || {}) };
  const mBytes = encodeUtf8(JSON.stringify(mergedManifest, null, 2));
  const dBytes = encodeUtf8(JSON.stringify(mergedDoc, null, 2));
  const iconBytes = canonical['assets/icon.svg'];
  const sumMap: Record<string, string> = {
    'document.json': sha256Hex(dBytes),
    'manifest.json': sha256Hex(mBytes),
  };
  if (iconBytes) {
    sumMap['assets/icon.svg'] = sha256Hex(iconBytes);
  }
  const extra = overrides?.extraEntries || {};
  for (const [k, v] of Object.entries(extra)) {
    sumMap[k] = sha256Hex(v);
  }
  const sumBytes = encodeUtf8(JSON.stringify(sumMap, null, 2));
  return {
    ...(iconBytes ? { 'assets/icon.svg': iconBytes } : {}),
    ...extra,
    'manifest.json': mBytes,
    'document.json': dBytes,
    'SHA256SUMS.json': sumBytes,
  };
}

describe('Phase 1 Native-Aligned Plugin Platform & Visual Builder Contract Parity', () => {
  it('1. Matches native HOST_COMPATIBILITY_PROFILE.json 1:1 and protects Room v4 / Vault v25 boundaries', () => {
    const profile = createHostCompatibilityProfile();

    assert.equal(profile.productId, nativeHostProfileDoc.productId);
    assert.equal(profile.namespace, nativeHostProfileDoc.namespace);
    assert.equal(profile.hostVersionName, nativeHostProfileDoc.hostVersionName);
    assert.equal(profile.hostVersionCode, nativeHostProfileDoc.hostVersionCode);
    assert.equal(profile.pluginApiVersion, nativeHostProfileDoc.pluginApiVersion);
    assert.equal(profile.packageFormatVersion, nativeHostProfileDoc.packageFormatVersion);
    assert.deepEqual(profile.availableSlots, nativeHostProfileDoc.availableSlots);
    assert.deepEqual(profile.availableCapabilities, nativeHostProfileDoc.availableCapabilities);
    assert.deepEqual(profile.deniedCapabilities, nativeHostProfileDoc.deniedCapabilities);
    assert.deepEqual(profile.supportedNodeTypes, nativeHostProfileDoc.supportedNodeTypes);
    assert.deepEqual(profile.supportedValueTypes, nativeHostProfileDoc.supportedValueTypes);
    assert.deepEqual(profile.quotas, nativeHostProfileDoc.quotas);
    assert.deepEqual(profile.lifecycleStates, nativeHostProfileDoc.lifecycleStates);
    assert.deepEqual(profile.allowedThemeTokens, nativeHostProfileDoc.allowedThemeTokens);
    assert.deepEqual([...APPROVED_PLUGIN_SLOTS], [
      'approved.plugin.detail',
      'home.card',
      'quick.action',
      'growth.hub',
      'systems.specialist_hub',
      'insights.tool',
      'time_block.companion',
      'settings.section',
      'search.provider',
    ]);
    assert.deepEqual([...ALLOWED_PLUGIN_CAPABILITIES], [
      'plugin.metadata',
      'plugin.storage',
      'plugin.themeTokens',
      'plugin.localComputation',
      'plugin.slot.contribute',
      'plugin.projection.todaySummary',
      'plugin.projection.timeBlockSummary',
      'plugin.command.queueSuggestion',
      'plugin.command.openHostRoute',
      'plugin.appearance.themePack',
      'plugin.appearance.fontPack',
      'plugin.appearance.motionPack',
      'plugin.media.audioPack',
      'plugin.media.ringtoneCatalog',
      'plugin.appearance.watchCatalog',
    ]);
    assert.equal(Object.keys(PLUGIN_NODE_TYPE_LABELS).length, 13);
    assert.equal(ALLOWED_VALUE_TYPES.length, 7);
    assert.equal(EXPLICITLY_DENIED_CAPABILITIES.length, 26);

    assert.equal(STORAGE_VERSION, fixture.hostCompatibilityProfile.storageVersion);
    const dbSrc = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt'),
      'utf8'
    );
    assert.match(dbSrc, /version\s*=\s*(?:4|5)/);
  });

  it('2. Sample .bloomplugin packages (Tier 1 & Tier 2) are byte-identical across native, samples, and public assets and validate cleanly', () => {
    const slugs = ['daily-calm-checkin', ...fixture.tier2SampleSlugs] as const;
    for (const slug of slugs) {
      const sampleZip = fs.readFileSync(path.join(ROOT, `samples/plugins/${slug}.bloomplugin`));
      const nativeAssetZip = fs.readFileSync(
        path.join(ROOT, `native/app/src/main/assets/sample_plugins/${slug}.bloomplugin`)
      );
      const webPublicZip = fs.readFileSync(
        path.join(ROOT, `public/assets/sample_plugins/${slug}.bloomplugin`)
      );

      assert.equal(Buffer.compare(sampleZip, nativeAssetZip), 0, `${slug}: samples != native asset`);
      assert.equal(Buffer.compare(sampleZip, webPublicZip), 0, `${slug}: samples != public asset`);

      const entries = readPluginZipSync(new Uint8Array(sampleZip));
      const report = validatePluginEntries(entries);
      assert.equal(report.valid, true, `${slug} failed validation: ${JSON.stringify(report.issues)}`);
      assert.deepEqual(report.manifest?.targetSlots, ['approved.plugin.detail']);
      assert.equal(report.manifest?.networkAllowed, false);
      assert.equal(report.manifest?.alarmsAllowed, false);
      assert.equal(report.manifest?.notificationsAllowed, false);
      assert.equal(report.manifest?.backgroundWorkAllowed, false);
    }

    // Unpacked docs/plugin-context/DAILY_CALM_CHECKIN_PACKAGE matches validator cleanly
    const ctxDir = path.join(ROOT, 'docs/plugin-context/DAILY_CALM_CHECKIN_PACKAGE');
    const ctxEntries: Record<string, Uint8Array> = {
      'manifest.json': fs.readFileSync(path.join(ctxDir, 'manifest.json')),
      'document.json': fs.readFileSync(path.join(ctxDir, 'document.json')),
      'SHA256SUMS.json': fs.readFileSync(path.join(ctxDir, 'SHA256SUMS.json')),
      'assets/icon.svg': fs.readFileSync(path.join(ctxDir, 'assets/icon.svg')),
      'docs/README.md': fs.readFileSync(path.join(ctxDir, 'docs/README.md')),
    };
    const ctxReport = validatePluginEntries(ctxEntries);
    assert.equal(ctxReport.valid, true, JSON.stringify(ctxReport.issues));
    assert.equal(ctxReport.manifest?.pluginId, fixture.sampleManifest.pluginId);
    assert.equal(ctxReport.document?.nodes.length, 4);
  });

  it('3. Supports S2 package layout (graph/screens.json + graph/workflows.json + graph/selectors.json + graph/commands.json + SIGNATURE_STATUS.txt + checksums.sha256)', () => {
    const s2Manifest = {
      formatVersion: 1,
      pluginId: 'org.cairn.s2-demo',
      version: '1.0.0',
      displayName: 'S2 Layout Demo',
      description: 'Tests native S2 normalization parity.',
      author: { name: 'Cairn Contributors' },
      provenance: { sourcePrompt: 'local_unsigned_dev', humanReviewed: false },
      humanReviewStatus: 'UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED',
      hostCompatibility: {
        pluginApi: '>=1.0.0 <2.0.0',
        minimumHostVersion: '3.5.0',
      },
      slots: ['approved.plugin.detail'],
      capabilities: ['plugin.metadata', 'plugin.storage', 'plugin.themeTokens'],
      entrypoints: {
        screens: ['screen_main'],
        commands: ['cmd_save'],
      },
      network: { allowed: false },
      alarms: { allowed: false },
      notifications: { allowed: false },
      backgroundWork: { allowed: false },
      storage: {
        namespace: 'org.cairn.s2-demo',
        schemaVersion: 1,
        quotaBytes: 65536,
        retention: 'user-controlled',
      },
      accessibility: {
        hostEnforcedSemantics: true,
      },
      localization: {
        defaultLocale: 'en-US',
      },
      integrity: {
        algorithm: 'sha256',
        filesHashRequired: true,
        checksumsFile: 'checksums.sha256',
      },
    };
    const s2Selectors = {
      hostSelectors: [],
      pluginLocalSelectors: [
        {
          id: 'plugin.records.entries',
          namespace: 'org.cairn.s2-demo',
          readsHostTables: false,
          maxItems: 50,
        },
      ],
    };
    const s2Commands = {
      hostCommands: [],
      pluginCommands: [
        {
          id: 'cmd_save',
          allowedNamespace: 'org.cairn.s2-demo',
          hostDataRead: 'none',
          hostDataWritten: 'none',
          offlineCapable: true,
          workflowRef: 'wf_save',
          requiresCapabilities: ['plugin.storage'],
        },
      ],
    };
    const s2Screens = {
      screens: [
        {
          id: 'screen_main',
          title: 'S2 Screen',
          slot: 'approved.plugin.detail',
          limits: { maxNodes: 20, maxDepth: 4, timeoutMs: 150 },
          layout: {
            minTouchTargetDp: 48,
            supportsLargeText: true,
            supportsReducedMotion: true,
          },
          themeTokens: { card: 'surfacePrimary' },
          nodes: [
            {
              id: 's_card',
              type: 'ui.card',
              title: 'S2 Card',
              body: 'Normalized from graph/screens.json',
              themeToken: 'surfacePrimary',
              requiredCapabilities: ['plugin.metadata'],
              minTouchTargetDp: 48,
            },
            {
              id: 's_enum',
              type: 'form.enum',
              label: 'Energy',
              options: [
                { value: 'calm', label: 'Calm' },
                { value: 'mixed', label: 'Mixed' },
              ],
              required: true,
              minTouchTargetDp: 48,
            },
            {
              id: 's_list',
              type: 'ui.list',
              title: 'Saved Entries',
              source: 'plugin.records.entries',
              itemTemplate: {
                itemActionButton: {
                  id: 's_delete_btn',
                  label: 'Delete',
                  command: 'cmd_save',
                  minTouchTargetDp: 48,
                },
              },
              minTouchTargetDp: 48,
            },
            {
              id: 's_submit',
              type: 'ui.button',
              label: 'Save Entry',
              command: 'cmd_save',
              requiredCapabilities: ['plugin.storage'],
              minTouchTargetDp: 48,
            },
          ],
        },
      ],
    };
    const s2Workflows = {
      workflows: [
        {
          graphId: 'wf_save',
          limits: {
            allowRecursion: false,
            maxLoopIterations: 16,
            maxNodes: 10,
            timeoutMs: 150,
          },
          capabilitiesUsed: ['plugin.storage'],
          errorPath: 'node.w_card',
          nodes: [
            { id: 'w_card', type: 'ui.card' },
            { id: 'w_write', type: 'write.record', namespace: 'org.cairn.s2-demo', hostWrites: 0 },
          ],
        },
      ],
    };
    const mBytes = encodeUtf8(JSON.stringify(s2Manifest, null, 2));
    const scrBytes = encodeUtf8(JSON.stringify(s2Screens, null, 2));
    const wfBytes = encodeUtf8(JSON.stringify(s2Workflows, null, 2));
    const selBytes = encodeUtf8(JSON.stringify(s2Selectors, null, 2));
    const cmdBytes = encodeUtf8(JSON.stringify(s2Commands, null, 2));
    const sigBytes = encodeUtf8('UNSIGNED_DEVELOPMENT_HUMAN_REVIEW_REQUIRED\n');
    const cksumText =
      [
        `${sha256Hex(sigBytes)}  SIGNATURE_STATUS.txt`,
        `${sha256Hex(cmdBytes)}  graph/commands.json`,
        `${sha256Hex(scrBytes)}  graph/screens.json`,
        `${sha256Hex(selBytes)}  graph/selectors.json`,
        `${sha256Hex(wfBytes)}  graph/workflows.json`,
        `${sha256Hex(mBytes)}  manifest.json`,
      ].join('\n') + '\n';

    const report = validatePluginEntries({
      'manifest.json': mBytes,
      'graph/screens.json': scrBytes,
      'graph/workflows.json': wfBytes,
      'graph/selectors.json': selBytes,
      'graph/commands.json': cmdBytes,
      'SIGNATURE_STATUS.txt': sigBytes,
      'checksums.sha256': encodeUtf8(cksumText),
    });
    assert.equal(report.valid, true, JSON.stringify(report.issues));
    assert.ok(report.document?.nodes.some((n) => n.type === 'form'));
    assert.ok(report.document?.nodes.some((n) => n.type === 'delete_record'));
  });

  it('4. Enforces exhaustive negative security corpus matching native PluginArchiveAndS2Validator', () => {
    const baseEntries = buildValidPackageEntries();

    // Path traversal & duplicate colliding paths
    assert.equal(
      validatePluginEntries({ ...baseEntries, '../../etc/passwd': encodeUtf8('x') }).issues[0]?.code,
      'PATH_TRAVERSAL'
    );
    assert.equal(
      validatePluginEntries({ ...baseEntries, 'Manifest.json': encodeUtf8('{}') }).issues[0]?.code,
      'DUPLICATE_PATH'
    );

    // Forbidden artifacts & binary magic headers
    for (const badPath of ['payload/classes.dex', 'scripts/hook.js', 'bin/mod.apk', 'lib/arm64/libx.so']) {
      assert.equal(
        validatePluginEntries({ ...baseEntries, [badPath]: encodeUtf8('x') }).issues[0]?.code,
        'FORBIDDEN_ARTIFACT',
        `Expected FORBIDDEN_ARTIFACT for ${badPath}`
      );
    }
    const elfEntries = buildValidPackageEntries({
      extraEntries: { 'docs/elf.txt': new Uint8Array([0x7f, 0x45, 0x4c, 0x46, 0x00]) },
    });
    assert.ok(validatePluginEntries(elfEntries).issues.some((i) => i.code === 'FORBIDDEN_BINARY_HEADER'));

    // Unsafe SVG & forbidden script/URI content
    const unsafeSvg = buildValidPackageEntries({
      extraEntries: { 'assets/icon.svg': encodeUtf8('<svg><script>alert(1)</script></svg>') },
    });
    assert.ok(validatePluginEntries(unsafeSvg).issues.some((i) => i.code === 'UNSAFE_SVG_ASSET'));

    const httpContent = buildValidPackageEntries({
      document: {
        schemaVersion: 1,
        variables: [],
        nodes: [{ nodeId: 'c1', type: 'card', title: 'Bad', body: 'https://evil.example', orderIndex: 0 }],
        connections: [],
      },
    });
    assert.ok(validatePluginEntries(httpContent).issues.some((i) => i.code === 'FORBIDDEN_CONTENT'));

    // Duplicate JSON key & tampered SHA256
    const dupJson = {
      ...baseEntries,
      'document.json': encodeUtf8('{"schemaVersion":1,"schemaVersion":2,"variables":[],"nodes":[],"connections":[]}'),
    };
    assert.ok(validatePluginEntries(dupJson).issues.some((i) => i.code === 'DUPLICATE_JSON_KEY'));

    const tampered = {
      ...baseEntries,
      'document.json': encodeUtf8('{"schemaVersion":1,"variables":[],"nodes":[],"connections":[]}'),
    };
    assert.ok(validatePluginEntries(tampered).issues.some((i) => i.code === 'SHA256_MISMATCH'));

    // Underscore pluginId rejected; hyphen pluginId accepted
    const badId = buildValidPackageEntries({
      manifest: { pluginId: 'org.cairn.bad_underscore_id' },
    });
    assert.ok(validatePluginEntries(badId).issues.some((i) => i.code === 'INVALID_PLUGIN_ID'));

    // Host incompatible version, subsystem request, denied host.*, unknown capability, mismatched capability
    const futureHost = buildValidPackageEntries({ manifest: { minHostVersionCode: 999 } });
    assert.ok(validatePluginEntries(futureHost).issues.some((i) => i.code === 'HOST_INCOMPATIBLE'));

    const netFlag = buildValidPackageEntries({ manifest: { networkAllowed: true } });
    assert.ok(validatePluginEntries(netFlag).issues.some((i) => i.code === 'DENIED_SUBSYSTEM_REQUEST'));

    const deniedHostCap = buildValidPackageEntries({
      manifest: { requestedCapabilities: ['host.read.today_summary'] },
    });
    assert.ok(validatePluginEntries(deniedHostCap).issues.some((i) => i.code === 'CAPABILITY_DENIED'));

    const unknownCap = buildValidPackageEntries({
      manifest: { requestedCapabilities: ['plugin.nonexistent_cap'] },
    });
    assert.ok(validatePluginEntries(unknownCap).issues.some((i) => i.code === 'UNKNOWN_CAPABILITY'));

    const capMismatch = buildValidPackageEntries({
      manifest: { requestedCapabilities: ['plugin.metadata'] },
    });
    assert.ok(validatePluginEntries(capMismatch).issues.some((i) => i.code === 'CAPABILITY_MISMATCH'));

    // Unknown node, delete confirmation, a11y touch target, cycle + port type mismatch
    const badNode = buildValidPackageEntries({
      document: {
        schemaVersion: 1,
        variables: [],
        nodes: [{ nodeId: 'bad', type: 'eval.script', title: 'Bad', body: '', orderIndex: 0 }],
        connections: [],
      },
    });
    assert.ok(validatePluginEntries(badNode).issues.some((i) => i.code === 'UNKNOWN_NODE_TYPE'));

    const badDeleteA11y = buildValidPackageEntries({
      document: {
        schemaVersion: 1,
        variables: [],
        nodes: [
          {
            nodeId: 'del',
            type: 'delete_record',
            title: 'Delete',
            body: '',
            orderIndex: 0,
            capabilityRequired: 'plugin.storage',
            requiresConfirmation: false,
            minTouchTargetDp: 32,
          },
        ],
        connections: [],
      },
    });
    const delIssues = validatePluginEntries(badDeleteA11y).issues;
    assert.ok(delIssues.some((i) => i.code === 'DELETE_REQUIRES_CONFIRMATION'));
    assert.ok(delIssues.some((i) => i.code === 'ACCESSIBILITY_VIOLATION'));

    const cyclicDoc = buildValidPackageEntries({
      document: {
        schemaVersion: 1,
        variables: [{ key: 'n', label: 'Count', type: 'number', defaultValue: '1', required: false }],
        nodes: [
          { nodeId: 'a', type: 'card', title: 'A', body: '', orderIndex: 0, targetVariable: 'n' },
          { nodeId: 'b', type: 'card', title: 'B', body: '', orderIndex: 1, targetVariable: 'n' },
        ],
        connections: [
          { edgeId: 'e1', fromNodeId: 'a', fromPort: 'out', toNodeId: 'b', toPort: 'in', dataType: 'text' },
          { edgeId: 'e2', fromNodeId: 'b', fromPort: 'out', toNodeId: 'a', toPort: 'in', dataType: 'number' },
        ],
      },
    });
    const cyclicIssues = validatePluginEntries(cyclicDoc).issues;
    assert.ok(cyclicIssues.some((i) => i.code === 'GRAPH_CYCLE_PROHIBITED'));
    assert.ok(cyclicIssues.some((i) => i.code === 'PORT_TYPE_MISMATCH'));

    assert.throws(() => readPluginZipSync(new Uint8Array([1, 2, 3, 4])), /truncated|valid/i);
  });

  it('5. Interpreter enforces capability redaction, multi-route navigation, confirmed delete, Tier-2 search/wikilink/distiller, cancellation, and idempotency', () => {
    const entries = buildValidPackageEntries();
    const validated = validatePluginEntries(entries);
    assert.ok(validated.manifest && validated.document);

    const inst: PluginInstanceState = {
      pluginId: validated.manifest.pluginId,
      installationId: 'inst_test_1',
      dataSchemaVersion: 1,
      values: {},
      records: {},
      processedCorrelationIds: [],
      updatedAtEpochMs: Date.now(),
      activeRouteId: 'main',
      routeStack: [],
      routeArgs: {},
    };

    // Missing plugin.metadata redacts header card
    const redactedRender = renderPluginDocument(
      validated.manifest,
      validated.document,
      inst,
      new Set(['plugin.storage', 'plugin.localComputation'])
    );
    assert.equal(redactedRender.ok, true);
    assert.ok(redactedRender.visibleNodes[0].resolvedBody.includes('not granted'));

    // Cancelled execution commits nothing
    const cancelledRes = executePluginNodeAction(
      validated.manifest,
      validated.document,
      inst,
      new Set(validated.manifest.requestedCapabilities),
      'form_checkin',
      { state: 'calm', note: 'Tea' },
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.storage',
        correlationId: 'corr_cancel',
        cancelled: true,
      }
    );
    assert.equal(cancelledRes.status, 'cancelled');
    assert.deepEqual(cancelledRes.nextState.processedCorrelationIds, []);

    // Applied save + idempotent duplicate replay
    const applied = executePluginNodeAction(
      validated.manifest,
      validated.document,
      inst,
      new Set(validated.manifest.requestedCapabilities),
      'form_checkin',
      { state: 'calm', note: 'Quiet 25m focus' },
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.storage',
        correlationId: 'corr_101',
      }
    );
    assert.equal(applied.status, 'applied');
    assert.equal(applied.nextState.values.state, 'calm');
    assert.equal(applied.nextState.records.checkins.length, 1);

    const replay = executePluginNodeAction(
      validated.manifest,
      validated.document,
      applied.nextState,
      new Set(validated.manifest.requestedCapabilities),
      'form_checkin',
      { state: 'calm', note: 'Quiet 25m focus' },
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.storage',
        correlationId: 'corr_101',
      }
    );
    assert.equal(replay.status, 'duplicate');

    // Invalid enum rejected
    const badEnum = executePluginNodeAction(
      validated.manifest,
      validated.document,
      applied.nextState,
      new Set(validated.manifest.requestedCapabilities),
      'form_checkin',
      { state: 'invalid_mood', note: '' },
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.storage',
        correlationId: 'corr_bad_enum',
      }
    );
    assert.equal(badEnum.status, 'rejected');

    // Confirmed delete blocked when confirmed=false, succeeds when confirmed=true
    const savedId = applied.nextState.records.checkins[0].id;
    const unconfirmedDel = executePluginNodeAction(
      validated.manifest,
      validated.document,
      applied.nextState,
      new Set(validated.manifest.requestedCapabilities),
      'delete_checkin',
      {},
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.storage',
        correlationId: 'corr_del_1',
        targetRecordId: savedId,
        confirmed: false,
      }
    );
    assert.equal(unconfirmedDel.status, 'cancelled');

    const confirmedDel = executePluginNodeAction(
      validated.manifest,
      validated.document,
      applied.nextState,
      new Set(validated.manifest.requestedCapabilities),
      'delete_checkin',
      {},
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.storage',
        correlationId: 'corr_del_2',
        targetRecordId: savedId,
        confirmed: true,
      }
    );
    assert.equal(confirmedDel.status, 'applied');
    assert.equal(confirmedDel.nextState.records.checkins.length, 0);

    // Tier-2 Second Brain multi-route switch (__nav_route__ + __nav_back__), 9-step Rule Distiller, Search, and WikiLinks
    const sbEntries = buildCanonicalSampleEntriesBySlug('second-brain');
    const sbValid = validatePluginEntries(sbEntries);
    assert.ok(sbValid.manifest && sbValid.document);
    assert.equal(sbValid.manifest.tier, 2);

    const sbState: PluginInstanceState = {
      pluginId: sbValid.manifest.pluginId,
      installationId: 'inst_sb_1',
      dataSchemaVersion: 1,
      values: {},
      records: {},
      processedCorrelationIds: [],
      updatedAtEpochMs: 1_765_000_000_000,
      activeRouteId: sbValid.document.routes?.[0]?.routeId ?? 'capture',
      routeStack: [],
      routeArgs: {},
    };

    const routeIds = (sbValid.document.routes ?? []).map((r) => r.routeId);
    assert.ok(routeIds.length >= 2);
    const secondRoute = routeIds[1];
    const navForward = executePluginNodeAction(
      sbValid.manifest,
      sbValid.document,
      sbState,
      new Set(sbValid.manifest.requestedCapabilities),
      '__nav_route__',
      { targetRouteId: secondRoute },
      {
        pluginId: sbValid.manifest.pluginId,
        installationId: sbState.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.localComputation',
        correlationId: 'corr_nav_1',
      }
    );
    assert.equal(navForward.status, 'applied');
    assert.equal(navForward.nextState.activeRouteId, secondRoute);
    assert.equal(navForward.nextState.routeStack?.length, 1);

    const navBack = executePluginNodeAction(
      sbValid.manifest,
      sbValid.document,
      navForward.nextState,
      new Set(sbValid.manifest.requestedCapabilities),
      '__nav_back__',
      {},
      {
        pluginId: sbValid.manifest.pluginId,
        installationId: sbState.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.localComputation',
        correlationId: 'corr_nav_2',
      }
    );
    assert.equal(navBack.status, 'applied');
    assert.equal(navBack.nextState.activeRouteId, routeIds[0]);

    // Deterministic Rule Distiller & WikiLink Engine
    const distilled = DeterministicRuleDistiller.distill(
      '# Deep Focus Architecture\n- Keep plugin storage isolated\nAction: Review [[Atomic Systems]] tonight\nWhat breaks if storage leaks?'
    );
    assert.equal(distilled.noticeBanner, NON_AI_NOTICE);
    assert.equal(distilled.headings.length, 1);
    assert.equal(distilled.bullets.length, 1);
    assert.equal(distilled.nextActions.length, 1);
    assert.equal(distilled.openQuestions.length, 1);
    assert.deepEqual(distilled.wikiLinks, ['Atomic Systems']);

    const newNote = PluginWikiLinkEngine.createNoteRecordForDanglingTarget({
      pluginId: sbValid.manifest.pluginId,
      schemaVersion: 1,
      targetTitle: 'Atomic Systems',
      paraCategory: 'Resource',
      nowEpochMs: 1_765_000_001_000,
      correlationId: 'wl_1',
    });
    const wikiIndex = PluginWikiLinkEngine.buildIndex([
      newNote,
      {
        ...newNote,
        id: 'note_ref_1',
        fields: { title: 'Morning Review', body: 'See [[Atomic Systems]] and [[Missing Link]].', para_category: 'Area' },
        summary: 'Title: Morning Review',
        wikiLinks: ['Atomic Systems', 'Missing Link'],
      },
    ]);
    assert.equal(wikiIndex.backlinksByRecordId[newNote.id]?.length, 1);
    assert.equal(wikiIndex.danglingLinks.length, 1);
    assert.equal(wikiIndex.danglingLinks[0].targetTitle, 'Missing Link');

    const hits = PluginTier2SearchEngine.searchRecords(
      { notes: [newNote] },
      { queryText: 'Atomic', paraFilter: 'Resource' }
    );
    assert.equal(hits.length, 1);
  });

  it('6. IsolatedPluginStore enforces S4/S5 lifecycle, quarantine/recovery, quota, rollback, downgrade block, orphan relink, and cairn_plugin_data_v1 export/import', () => {
    const driver = createMemoryPluginStorageDriver();
    const store = new IsolatedPluginStore(driver);

    const v1Zip = writeDeterministicPluginZip(buildValidPackageEntries());
    const staged1 = store.importZipIntoStore(v1Zip);
    assert.equal(staged1.report.valid, true);
    assert.ok(staged1.record);

    // Denied host.* capability blocked at activation
    const deniedAct = store.activateStagedPlugin(
      staged1.record.pluginId,
      staged1.record.manifestSha256,
      ['plugin.storage', 'host.read.today_summary'],
      true
    );
    assert.equal(deniedAct.ok, false);

    const enabled1 = store.activateStagedPlugin(
      staged1.record.pluginId,
      staged1.record.manifestSha256,
      ['plugin.metadata', 'plugin.storage', 'plugin.themeTokens', 'plugin.localComputation'],
      true
    );
    assert.equal(enabled1.ok, true);

    // Host bridge renders in 'approved.plugin.detail' and executes action cleanly
    const renderedSlot = getActiveSlotPluginRenders(store, 'approved.plugin.detail');
    assert.equal(renderedSlot.length, 1);
    const bridgeRun = runAndCommitPluginAction({
      store,
      pluginId: staged1.record.pluginId,
      nodeId: 'form_checkin',
      formInputs: { state: 'calm', note: 'Morning walk' },
      correlationId: 'bridge_1',
    });
    assert.equal(bridgeRun.status, 'applied');

    // Tier-1 quota rejection > 64KB
    const oversized = store.saveInstanceState({
      pluginId: staged1.record.pluginId,
      installationId: staged1.record.installationId,
      dataSchemaVersion: 1,
      values: { huge: 'x'.repeat(70_000) },
      records: {},
      processedCorrelationIds: [],
      updatedAtEpochMs: Date.now(),
    });
    assert.equal(oversized.ok, false);

    // Export isolated cairn_plugin_data_v1 JSON & reject host Vault backup JSON cleanly
    const exported = store.exportPluginDataOnly(staged1.record.pluginId);
    assert.equal(exported.ok, true);
    if (exported.ok) {
      const parsedEnv = JSON.parse(exported.json);
      assert.equal(parsedEnv.format, 'cairn_plugin_data_v1');
      const stagedPreview = store.stageDataImportPreview(exported.json, staged1.record.pluginId);
      assert.equal(stagedPreview.valid, true);
      const committed = store.commitStagedDataImport(stagedPreview, true);
      assert.equal(committed.ok, true);
    }

    const hostReject = store.importPluginDataOnly(JSON.stringify({ v: 25, xp: 100, nodes: [] }));
    assert.equal(hostReject.ok, false);

    // Upgrade v2 with forward migration & rollback to v1
    const v2Entries = buildValidPackageEntries({
      manifest: {
        version: '2.0.0',
        versionCode: 2,
        dataSchemaVersion: 2,
        migrations: ['1->2'],
      },
    });
    const staged2 = store.stageAndValidatePackage(v2Entries);
    assert.ok(staged2.record);
    const activated2 = store.activateStagedPlugin(
      staged2.record.pluginId,
      staged2.record.manifestSha256,
      staged2.record.approvedCapabilities,
      true
    );
    assert.equal(activated2.ok, true);

    const rolled = store.rollbackPlugin(staged1.record.pluginId);
    assert.equal(rolled.ok, true);
    if (rolled.ok) assert.equal(rolled.record.activeVersion, '1.0.0');

    // Re-upgrade to v2, then block downgrade to dataSchemaVersion=1 without losing v2 data
    const staged2b = store.stageAndValidatePackage(v2Entries);
    assert.ok(staged2b.record);
    assert.equal(
      store.activateStagedPlugin(
        staged2b.record.pluginId,
        staged2b.record.manifestSha256,
        staged2b.record.approvedCapabilities,
        true
      ).ok,
      true
    );

    const downgradeEntries = buildValidPackageEntries({
      manifest: { version: '2.1.0', versionCode: 3, dataSchemaVersion: 1, migrations: [] },
    });
    const stagedDown = store.stageAndValidatePackage(downgradeEntries);
    assert.ok(stagedDown.record);
    const blockedDown = store.activateStagedPlugin(
      stagedDown.record.pluginId,
      stagedDown.record.manifestSha256,
      stagedDown.record.approvedCapabilities,
      true
    );
    assert.equal(blockedDown.ok, false);
    assert.ok(store.listRetainedNewerData(staged1.record.pluginId).length >= 1);

    // Re-stage v1 (valid package matching rolled-back active state for subsequent restart & quarantine recovery)
    const stagedV1Restore = store.stageAndValidatePackage(buildValidPackageEntries());
    assert.ok(stagedV1Restore.record);
    store.activateStagedPlugin(
      stagedV1Restore.record.pluginId,
      stagedV1Restore.record.manifestSha256,
      ['plugin.metadata', 'plugin.storage', 'plugin.themeTokens', 'plugin.localComputation'],
      true
    );

    // Reload from same driver simulates process death
    const storeAfterRestart = new IsolatedPluginStore(driver);
    const reloaded = storeAfterRestart.loadInstanceState(
      staged1.record.pluginId,
      staged1.record.installationId
    );
    assert.equal(reloaded.values.note, 'Morning walk');

    // Auto-quarantine after 3 failures & S5 recovery to disabled
    storeAfterRestart.recordExecutionFailure(staged1.record.pluginId, 'err1');
    storeAfterRestart.recordExecutionFailure(staged1.record.pluginId, 'err2');
    const qRec = storeAfterRestart.recordExecutionFailure(staged1.record.pluginId, 'err3');
    assert.equal(qRec?.lifecycleState, 'quarantined');
    assert.equal(storeAfterRestart.setPluginEnabled(staged1.record.pluginId, true).ok, false);

    const recovered = storeAfterRestart.recoverQuarantinedToDisabled(staged1.record.pluginId);
    assert.equal(recovered.ok, true);
    if (recovered.ok) assert.equal(recovered.record.lifecycleState, 'disabled');

    // Preserve data uninstall creates orphaned data -> delete_data uninstall cleans up completely
    storeAfterRestart.uninstallPlugin(staged1.record.pluginId, 'preserve_data');
    const orphans = storeAfterRestart.scanOrphanedData();
    assert.equal(orphans.length, 1);

    const delOrphan = storeAfterRestart.deleteOrphanedData(
      orphans[0].pluginId,
      orphans[0].installationId,
      true
    );
    assert.equal(delOrphan.ok, true);
    assert.equal(storeAfterRestart.scanOrphanedData().length, 0);
  });

  it('7. Visual Builder supports all 7 starter templates, 12 palette blocks, reorder/duplicate/undo/redo, simulation presets, and ZIP roundtrip', () => {
    assert.equal(STARTER_TEMPLATES.length, 7);
    assert.equal(PALETTE_ITEMS.length, 12);

    let session = startEditorSession(
      createDefaultDraft('draft_test', 'org.cairn.custom.quiet-focus', 'Quiet Focus')
    );
    const initialCount = session.draft.document.nodes.length;

    // Add from palette & reorder
    session = addNodeFromPalette(session, PALETTE_ITEMS[2]);
    assert.equal(session.draft.document.nodes.length, initialCount + 1);
    const addedId = session.draft.document.nodes[initialCount].nodeId;

    session = moveNodeToIndex(session, addedId, 0);
    assert.equal(session.draft.document.nodes[0].nodeId, addedId);

    session = moveNodeByStep(session, addedId, 1);
    assert.equal(session.draft.document.nodes[1].nodeId, addedId);

    // Duplicate & Undo/Redo
    session = duplicateNode(session, addedId);
    assert.equal(session.draft.document.nodes.length, initialCount + 2);

    session = undoEditorSession(session);
    assert.equal(session.draft.document.nodes.length, initialCount + 1);

    session = redoEditorSession(session);
    assert.equal(session.draft.document.nodes.length, initialCount + 2);

    // Cycle connection blocked cleanly
    const n0 = session.draft.document.nodes[0].nodeId;
    const n1 = session.draft.document.nodes[1].nodeId;
    let cyclicSession = connectNodes(session, n0, n1, 'text');
    cyclicSession = connectNodes(cyclicSession, n1, n0, 'text');
    assert.ok(cyclicSession.issues.some((i) => i.code === 'GRAPH_CYCLE_PROHIBITED'));

    // Simulation across canonical presets
    const simMissing = simulatePluginDraft(session.draft, 'missing_permissions');
    assert.ok(simMissing.renderResult.visibleNodes.some((v) => v.resolvedBody.includes('Permission')));

    const simSaved = simulatePluginDraft(session.draft, 'saved_record');
    assert.equal(simSaved.renderResult.ok, true);

    const simQuota = simulatePluginDraft(session.draft, 'boundary_quota');
    assert.equal(simQuota.simulatedActionStatus, 'rejected');

    // Accessibility description parity
    const a11yDesc = describeNodeForAccessibility(
      session.draft.document.nodes[0],
      0,
      session.draft.document.nodes.length
    );
    assert.match(a11yDesc, /^Block 1 of \d+:/);

    // Export .bloomplugin ZIP -> re-import into IsolatedPluginStore
    const zipBytes = compileDraftToZipBytes(session.draft);
    const store = new IsolatedPluginStore(createMemoryPluginStorageDriver());
    const imported = store.importZipIntoStore(zipBytes);
    assert.equal(imported.report.valid, true, JSON.stringify(imported.report.issues));
    assert.equal(imported.record?.pluginId, 'org.cairn.custom.quiet-focus');
    assert.deepEqual(imported.record?.targetSlots, ['approved.plugin.detail']);
  });

  it('8. Web UI & Navigation honor Cairn Ink & Ember discipline and bottom-nav exclusion', () => {
    for (const tab of ['plugins', 'plugin_editor', 'plugin_detail'] as const) {
      assert.equal(resolveBottomNavGroup(tab), null);
      assert.ok(resolveScreenMeta(tab).title.length > 0);
    }

    const interactiveUiFiles = [
      'src/components/plugins/PluginDeclarativeRenderer.tsx',
      'src/components/plugins/PluginStudioView.tsx',
      'src/components/plugins/PluginBuilderView.tsx',
      'src/components/plugins/PluginBuilderAppearanceTab.tsx',
      'src/components/plugins/PluginRunnerView.tsx',
      'src/components/plugins/AppearanceMediaStudioPanel.tsx',
      'src/components/plugins/IsolatedPluginSlotSection.tsx',
    ];
    for (const rel of ['src/components/plugins/PluginsWorkspaceView.tsx', ...interactiveUiFiles]) {
      const src = fs.readFileSync(path.join(ROOT, rel), 'utf8');
      assert.equal(/bg-gradient-/.test(src), false, `${rel} must not use bg-gradient-`);
      assert.equal(/backdrop-blur/.test(src), false, `${rel} must not use backdrop-blur`);
      assert.equal(
        /animate-(pulse|bounce|ping)/.test(src),
        false,
        `${rel} must not use animate-pulse/bounce/ping`
      );
      assert.equal(/\bborder-l-[24]\b/.test(src), false, `${rel} must not use border-l-2/border-l-4`);
      assert.equal(/\bfont-black\b/.test(src), false, `${rel} must not use font-black`);
      assert.equal(/\btext-white\b/.test(src), false, `${rel} must not use raw text-white`);
    }
    for (const rel of interactiveUiFiles) {
      const src = fs.readFileSync(path.join(ROOT, rel), 'utf8');
      assert.ok(/min-h-\[44px\]/.test(src), `${rel} must have >=44px touch targets`);
      assert.ok(src.includes('tabular-nums'), `${rel} must use tabular-nums`);
    }
  });
});
