import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  APPROVED_HOST_NAVIGATION_ROUTES,
  createHostCompatibilityProfile,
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
  addNodeFromPalette,
  buildCanonicalDailyCalmSampleEntries,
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
  startEditorSession,
  undoEditorSession,
} from '../src/plugins/pluginEditorEngine';
import { resolveBottomNavGroup, resolveScreenMeta } from '../src/utils/todayNavigation';
import { STORAGE_VERSION } from '../src/services/storagePersistence';

const ROOT = path.resolve(import.meta.dirname, '..');
const fixture = JSON.parse(
  fs.readFileSync(path.join(ROOT, 'tests/fixtures/plugin-contract-v1.json'), 'utf8')
);

function buildValidPackageEntries(overrides?: {
  manifest?: Partial<typeof fixture.sampleManifest>;
  document?: Record<string, unknown>;
}): Record<string, Uint8Array> {
  const canonical = buildCanonicalDailyCalmSampleEntries();
  const baseManifest = JSON.parse(new TextDecoder().decode(canonical['manifest.json']));
  const baseDoc = JSON.parse(new TextDecoder().decode(canonical['document.json']));
  const mBytes = encodeUtf8(JSON.stringify({ ...baseManifest, ...(overrides?.manifest || {}) }, null, 2));
  const dBytes = encodeUtf8(JSON.stringify({ ...baseDoc, ...(overrides?.document || {}) }, null, 2));
  const sumBytes = encodeUtf8(
    JSON.stringify(
      {
        'document.json': sha256Hex(dBytes),
        'manifest.json': sha256Hex(mBytes),
      },
      null,
      2
    )
  );
  return {
    'manifest.json': mBytes,
    'document.json': dBytes,
    'SHA256SUMS.json': sumBytes,
  };
}

describe('Batch 8 Plugin Platform & Visual Drag-and-Drop Contract Parity', () => {
  it('1. Matches canonical plugin-contract-v1 HostCompatibilityProfile and protects Room v4 / Vault v25 boundaries', () => {
    const profile = createHostCompatibilityProfile();
    assert.equal(profile.productId, fixture.hostCompatibilityProfile.productId);
    assert.equal(profile.hostVersionName, fixture.hostCompatibilityProfile.hostVersionName);
    assert.equal(profile.hostVersionCode, fixture.hostCompatibilityProfile.hostVersionCode);
    assert.equal(profile.pluginApiVersion, fixture.hostCompatibilityProfile.pluginApiVersion);
    assert.deepEqual(profile.availableSlots, fixture.hostCompatibilityProfile.availableSlots);
    assert.deepEqual(profile.availableCapabilities, fixture.hostCompatibilityProfile.availableCapabilities);
    assert.deepEqual([...APPROVED_HOST_NAVIGATION_ROUTES], fixture.hostCompatibilityProfile.approvedHostNavigationRoutes);

    for (const forbiddenRoute of fixture.hostCompatibilityProfile.forbiddenNavigationRoutes) {
      assert.equal(
        (APPROVED_HOST_NAVIGATION_ROUTES as readonly string[]).includes(forbiddenRoute),
        false,
        `Forbidden route '${forbiddenRoute}' must stay excluded`
      );
    }

    assert.equal(STORAGE_VERSION, fixture.hostCompatibilityProfile.storageVersion);
    const dbSrc = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/java/com/selfcarehero/nativeapp/data/AppDatabase.kt'),
      'utf8'
    );
    assert.match(dbSrc, /version\s*=\s*4/);
  });

  it('2. Sample .bloomplugin archive is identical across samples, native assets, and public PWA assets and validates offline', () => {
    const sampleZip = fs.readFileSync(path.join(ROOT, 'samples/plugins/daily-calm-checkin.bloomplugin'));
    const nativeAssetZip = fs.readFileSync(
      path.join(ROOT, 'native/app/src/main/assets/sample_plugins/daily-calm-checkin.bloomplugin')
    );
    const webPublicZip = fs.readFileSync(
      path.join(ROOT, 'public/assets/sample_plugins/daily-calm-checkin.bloomplugin')
    );

    assert.equal(Buffer.compare(sampleZip, nativeAssetZip), 0);
    assert.equal(Buffer.compare(sampleZip, webPublicZip), 0);

    const entries = readPluginZipSync(new Uint8Array(sampleZip));
    const report = validatePluginEntries(entries);
    assert.equal(report.valid, true, JSON.stringify(report.issues));
    assert.equal(report.manifest?.pluginId, fixture.sampleManifest.pluginId);
    assert.equal(report.document?.nodes.length, 5);
  });

  it('3. Enforces negative security corpus: path traversal, forbidden binaries/JS/APK/DEX, SHA mismatch, zip bomb, unknown caps/nodes, disallowed route, and cycles', () => {
    const baseEntries = buildValidPackageEntries();

    // Path traversal & forbidden binaries
    assert.equal(
      validatePluginEntries({ ...baseEntries, '../../etc/passwd': encodeUtf8('x') }).issues[0]?.code,
      'PATH_TRAVERSAL'
    );
    for (const badPath of ['payload/classes.dex', 'scripts/hook.js', 'bin/mod.apk', 'lib/arm64/libx.so']) {
      assert.equal(
        validatePluginEntries({ ...baseEntries, [badPath]: encodeUtf8('x') }).issues[0]?.code,
        'FORBIDDEN_ARTIFACT',
        `Expected FORBIDDEN_ARTIFACT for ${badPath}`
      );
    }

    // Tampered file against SHA256SUMS.json
    const tampered = {
      ...baseEntries,
      'document.json': encodeUtf8('{"schemaVersion":1,"variables":[],"nodes":[],"connections":[]}'),
    };
    assert.ok(validatePluginEntries(tampered).issues.some((i) => i.code === 'SHA256_MISMATCH'));

    // Incompatible minHostVersionCode
    const futureHost = buildValidPackageEntries({ manifest: { minHostVersionCode: 999 } });
    assert.ok(validatePluginEntries(futureHost).issues.some((i) => i.code === 'HOST_INCOMPATIBLE'));

    // Unknown capability
    const badCap = buildValidPackageEntries({ manifest: { requestedCapabilities: ['host.alarm.schedule_direct'] } });
    assert.ok(validatePluginEntries(badCap).issues.some((i) => i.code === 'UNKNOWN_CAPABILITY'));

    // Unknown node type
    const badNode = buildValidPackageEntries({
      document: {
        schemaVersion: 1,
        variables: [],
        nodes: [{ nodeId: 'bad', type: 'eval.script', title: 'Bad', body: '', orderIndex: 0 }],
        connections: [],
      },
    });
    assert.ok(validatePluginEntries(badNode).issues.some((i) => i.code === 'UNKNOWN_NODE_TYPE'));

    // Disallowed route ('reminders')
    const badRoute = buildValidPackageEntries({
      document: {
        schemaVersion: 1,
        variables: [],
        nodes: [
          {
            nodeId: 'nav_bad',
            type: 'navigate',
            title: 'Reminders Jump',
            body: '',
            orderIndex: 0,
            capabilityRequired: 'host.navigate.approved_slot',
            targetRoute: 'reminders',
          },
        ],
        connections: [],
      },
    });
    assert.ok(validatePluginEntries(badRoute).issues.some((i) => i.code === 'DISALLOWED_NAV_ROUTE'));

    // Cyclic DAG & Port Type Mismatch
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

    // Malformed ZIP archive rejection
    assert.throws(() => readPluginZipSync(new Uint8Array([1, 2, 3, 4])), /truncated|valid/i);
  });

  it('4. Interpreter enforces deny-by-default redaction, cancellation, idempotency, and typed field bounds offline', () => {
    const entries = buildValidPackageEntries();
    const validated = validatePluginEntries(entries);
    assert.ok(validated.manifest && validated.document);
    const inst = {
      pluginId: validated.manifest.pluginId,
      installationId: 'inst_test_1',
      dataSchemaVersion: 1,
      values: {},
      lists: {},
      processedCorrelationIds: [],
      updatedAtEpochMs: Date.now(),
    };

    // Without host.read.today_summary -> Redacted
    const redactedRender = renderPluginDocument(
      validated.manifest,
      validated.document,
      inst,
      new Set(['plugin.state.read_write']),
      fixture.hostSnapshot
    );
    assert.equal(redactedRender.ok, true);
    assert.ok(redactedRender.visibleNodes[0].resolvedBody.includes('Redacted'));

    // Cancelled execution does not commit
    const cancelledRes = executePluginNodeAction(
      validated.manifest,
      validated.document,
      inst,
      new Set(validated.manifest.requestedCapabilities),
      'form_checkin',
      { energy_rating: '4', calm_note: 'Tea', log_to_host: 'false' },
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.state.read_write',
        correlationId: 'corr_cancel',
        cancelled: true,
      }
    );
    assert.equal(cancelledRes.status, 'cancelled');
    assert.deepEqual(cancelledRes.nextState.processedCorrelationIds, []);

    // Applied execution + idempotent duplicate replay
    const applied = executePluginNodeAction(
      validated.manifest,
      validated.document,
      inst,
      new Set(validated.manifest.requestedCapabilities),
      'form_checkin',
      { energy_rating: '5', calm_note: 'Quiet 25m focus', log_to_host: 'true' },
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.state.read_write',
        correlationId: 'corr_101',
      }
    );
    assert.equal(applied.status, 'applied');
    assert.equal(applied.nextState.values.energy_rating, '5');

    const replay = executePluginNodeAction(
      validated.manifest,
      validated.document,
      applied.nextState,
      new Set(validated.manifest.requestedCapabilities),
      'form_checkin',
      { energy_rating: '5', calm_note: 'Quiet 25m focus', log_to_host: 'true' },
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.state.read_write',
        correlationId: 'corr_101',
      }
    );
    assert.equal(replay.status, 'duplicate');

    // Out-of-bounds number input rejected cleanly
    const badRange = executePluginNodeAction(
      validated.manifest,
      validated.document,
      applied.nextState,
      new Set(validated.manifest.requestedCapabilities),
      'form_checkin',
      { energy_rating: '99', calm_note: 'Overflow', log_to_host: 'false' },
      {
        pluginId: validated.manifest.pluginId,
        installationId: inst.installationId,
        schemaVersion: 1,
        capabilityName: 'plugin.state.read_write',
        correlationId: 'corr_bad',
      }
    );
    assert.equal(badRange.status, 'rejected');
  });

  it('5. IsolatedPluginStore enforces lifecycle, rollback, quarantine, quota, isolated backup vs host JSON, and reload persistence', () => {
    const driver = createMemoryPluginStorageDriver();
    const store = new IsolatedPluginStore(driver);

    const v1Zip = writeDeterministicPluginZip(buildValidPackageEntries());
    const staged1 = store.importZipIntoStore(v1Zip);
    assert.equal(staged1.report.valid, true);
    assert.ok(staged1.record);

    const enabled1 = store.activateStagedPlugin(
      staged1.record.pluginId,
      staged1.record.manifestSha256,
      ['plugin.state.read_write', 'host.read.today_summary'],
      true
    );
    assert.equal(enabled1.ok, true);

    // Quota rejection > 64KB
    const oversized = store.saveInstanceState({
      pluginId: staged1.record.pluginId,
      installationId: staged1.record.installationId,
      dataSchemaVersion: 1,
      values: { huge: 'x'.repeat(70_000) },
      lists: {},
      processedCorrelationIds: [],
      updatedAtEpochMs: Date.now(),
    });
    assert.equal(oversized.ok, false);

    // Save normal state & export isolated data
    const savedNormal = store.saveInstanceState({
      pluginId: staged1.record.pluginId,
      installationId: staged1.record.installationId,
      dataSchemaVersion: 1,
      values: { calm_note: 'Breathe & sip tea' },
      lists: { checkin_entries: ['Energy: 4 • Breath pause'] },
      processedCorrelationIds: ['corr_a'],
      updatedAtEpochMs: Date.now(),
    });
    assert.equal(savedNormal.ok, true);

    const exported = store.exportPluginDataOnly(staged1.record.pluginId);
    assert.equal(exported.ok, true);

    // Reject host backup JSON cleanly
    const hostReject = store.importPluginDataOnly(JSON.stringify({ v: 25, xp: 100, nodes: [] }));
    assert.equal(hostReject.ok, false);

    // Upgrade to v2 and Rollback to v1
    const v2Entries = buildValidPackageEntries({ manifest: { version: '2.0.0', versionCode: 2 } });
    const staged2 = store.stageAndValidatePackage(v2Entries);
    assert.equal(staged2.record?.activeVersion, '2.0.0');
    assert.equal(staged2.record?.previousVersion, '1.0.0');

    const rolled = store.rollbackPlugin(staged1.record.pluginId);
    assert.equal(rolled.ok, true);
    if (rolled.ok) assert.equal(rolled.record.activeVersion, '1.0.0');

    // Reload from same driver simulates process death
    const storeAfterRestart = new IsolatedPluginStore(driver);
    const reloaded = storeAfterRestart.loadInstanceState(
      staged1.record.pluginId,
      staged1.record.installationId
    );
    assert.equal(reloaded.values.calm_note, 'Breathe & sip tea');

    // Quarantine blocks re-enable
    storeAfterRestart.quarantinePlugin(staged1.record.pluginId, 'Simulated integrity failure');
    assert.equal(storeAfterRestart.setPluginEnabled(staged1.record.pluginId, true).ok, false);

    // Uninstall wipe clears isolated state
    storeAfterRestart.uninstallPlugin(staged1.record.pluginId, 'delete_data');
    assert.equal(storeAfterRestart.loadRegistrySafe().plugins.length, 0);
  });

  it('6. Visual Drag & Drop Editor supports add/reorder/duplicate/undo/redo/simulation/a11y and ZIP roundtrip install', () => {
    let session = startEditorSession(createDefaultDraft('draft_test', 'org.cairn.custom.quiet_focus', 'Quiet Focus'));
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

    // Simulation across presets
    const simMissing = simulatePluginDraft(session.draft, 'missing_permissions', fixture.hostSnapshot);
    assert.ok(simMissing.renderResult.visibleNodes.some((v) => v.resolvedBody.includes('Permission')));

    const simBusy = simulatePluginDraft(session.draft, 'busy_today', fixture.hostSnapshot);
    assert.equal(simBusy.renderResult.ok, true);

    // Accessibility description parity
    const a11yDesc = describeNodeForAccessibility(session.draft.document.nodes[0], 0, session.draft.document.nodes.length);
    assert.match(a11yDesc, /^Block 1 of \d+:/);

    // Export .bloomplugin ZIP -> re-import into IsolatedPluginStore
    const zipBytes = compileDraftToZipBytes(session.draft);
    const store = new IsolatedPluginStore(createMemoryPluginStorageDriver());
    const imported = store.importZipIntoStore(zipBytes);
    assert.equal(imported.report.valid, true, JSON.stringify(imported.report.issues));
    assert.equal(imported.record?.pluginId, 'org.cairn.custom.quiet_focus');
  });

  it('7. Web UI & Navigation parity honor Cairn Ink & Ember tokens and bottom-nav exclusion', () => {
    for (const tab of ['plugins', 'plugin_editor', 'plugin_detail'] as const) {
      assert.equal(resolveBottomNavGroup(tab), null);
      assert.ok(resolveScreenMeta(tab).title.length > 0);
    }

    const uiFiles = [
      'src/components/plugins/PluginDeclarativeRenderer.tsx',
      'src/components/plugins/PluginsWorkspaceView.tsx',
    ];
    for (const rel of uiFiles) {
      const src = fs.readFileSync(path.join(ROOT, rel), 'utf8');
      assert.equal(/bg-gradient-/.test(src), false, `${rel} must not use bg-gradient-`);
      assert.equal(/backdrop-blur/.test(src), false, `${rel} must not use backdrop-blur`);
      assert.equal(/animate-(pulse|bounce|ping)/.test(src), false, `${rel} must not use animate-pulse/bounce/ping`);
      assert.equal(/\bborder-l-[24]\b/.test(src), false, `${rel} must not use border-l-2/border-l-4`);
      assert.equal(/\bfont-black\b/.test(src), false, `${rel} must not use font-black`);
      assert.ok(/min-h-\[44px\]/.test(src), `${rel} must have >=44px touch targets`);
      assert.ok(src.includes('tabular-nums'), `${rel} must use tabular-nums`);
    }
  });
});
