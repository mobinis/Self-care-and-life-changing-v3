import assert from 'node:assert/strict';
import test from 'node:test';
import {
  STARTER_CLX_PACKAGES,
  addTimestampNoteToProgress,
  applyNonDestructiveClxImport,
  createDefaultClxLibraryState,
  exportClxPackageJson,
  formatTimestampMmSs,
  isSafeHttpsUrl,
  isSafeLocalRef,
  parseTimestampToSeconds,
  validateClxPackageJson,
} from '../clxLearningEngine';
import {
  CXEXT_NEVER_GRANT_DENYLIST,
  CXEXT_QUOTAS,
  CXEXT_STUDIO_TEMPLATES,
  computeCxextPermissionDiff,
  createDefaultCxextPlatformState,
  evaluateCxextAction,
  instantiateExtensionFromManifest,
  validateCxextManifest,
} from '../cxextPlatformEngine';
import {
  AI_GATEWAY_TASKS,
  buildScopedAiPayload,
  exportOfflineTaskPrompt,
  parseAndValidateAiDraftJson,
} from '../aiGatewayEngine';
import { createSeedState } from '../../data/seedState';
import { sanitizeImportedSnapshot } from '../stateSanitizer';

test('G4 .clx starter packs include 3 distinct subjects and validate cleanly', () => {
  assert.equal(STARTER_CLX_PACKAGES.length, 3);
  for (const pkg of STARTER_CLX_PACKAGES) {
    const res = validateClxPackageJson(JSON.stringify(pkg));
    assert.equal(res.ok, true, `Expected starter pack ${pkg.manifest.packageId} to validate`);
  }
  assert.equal(isSafeHttpsUrl('https://example.com/v'), true);
  assert.equal(isSafeHttpsUrl('javascript:alert(1)'), false);
  assert.equal(isSafeHttpsUrl('http://insecure.example.com'), false);
  assert.equal(isSafeLocalRef('../secret.txt'), false);
  assert.equal(isSafeLocalRef('packs/boundaries/card.svg'), true);
  assert.equal(formatTimestampMmSs(95), '01:35');
  assert.equal(parseTimestampToSeconds('02:15'), 135);
});

test('G4 .clx rejects path traversal, unsafe URLs, and prototype pollution', () => {
  const badUrl = JSON.stringify({
    ...STARTER_CLX_PACKAGES[0],
    modules: [
      {
        id: 'm1',
        title: 'M1',
        description: '',
        units: [
          {
            id: 'u1',
            title: 'U1',
            summaryMarkdown: 'ok',
            keyTakeaways: [],
            durationMinutes: 5,
            mediaSlots: [{ id: 's1', label: 'Bad', kind: 'external_video', externalUrl: 'javascript:alert(1)', requiresInternet: true }],
            exercise: { id: 'e1', kind: 'RECALL_CARD', prompt: 'p', explanation: 'e' },
            recommendedPrerequisites: [],
          },
        ],
      },
    ],
  });
  assert.equal(validateClxPackageJson(badUrl).ok, false);

  const badPath = JSON.stringify({
    ...STARTER_CLX_PACKAGES[0],
    modules: [
      {
        id: 'm1',
        title: 'M1',
        description: '',
        units: [
          {
            id: 'u1',
            title: 'U1',
            summaryMarkdown: 'ok',
            keyTakeaways: [],
            durationMinutes: 5,
            mediaSlots: [{ id: 's1', label: 'Bad', kind: 'local_image', localRef: '../../etc/passwd', requiresInternet: false }],
            exercise: { id: 'e1', kind: 'RECALL_CARD', prompt: 'p', explanation: 'e' },
            recommendedPrerequisites: [],
          },
        ],
      },
    ],
  });
  assert.equal(validateClxPackageJson(badPath).ok, false);

  const protoRaw = JSON.stringify(STARTER_CLX_PACKAGES[0]).replace(
    '"manifest":{',
    '"manifest":{"__proto__":{"polluted":true},'
  );
  const protoRes = validateClxPackageJson(protoRaw);
  assert.equal(protoRes.ok, true);
  assert.equal(({} as Record<string, unknown>).polluted, undefined);
});

test('G4 .clx non-destructive re-import preserves progress and Clean vs Personal exports differ', () => {
  const lib = createDefaultClxLibraryState(1000);
  const pkgId = STARTER_CLX_PACKAGES[0].manifest.packageId;
  const orig = lib.packages[pkgId];
  const withProgress = {
    ...lib.progressByPackage[pkgId],
    completedUnitIds: ['unit_bound_101'],
  };
  const { nextProgress } = addTimestampNoteToProgress(withProgress, pkgId, 'unit_bound_101', 90, 'Slow down urgency', 2000);
  const preImport = {
    ...lib,
    progressByPackage: { ...lib.progressByPackage, [pkgId]: nextProgress },
  };
  const updated = {
    ...orig,
    manifest: { ...orig.manifest, contentVersion: '1.1.0' },
  };
  const { nextLibrary, diff } = applyNonDestructiveClxImport(preImport, updated, 3000);
  assert.equal(diff.previousVersion, '1.0.0');
  assert.equal(diff.incomingVersion, '1.1.0');
  assert.equal(diff.preservedProgressCount, 1);
  assert.equal(diff.preservedNotesCount, 1);
  assert.equal(nextLibrary.progressByPackage[pkgId].timestampNotes.length, 1);

  const cleanJson = exportClxPackageJson(updated, nextLibrary.progressByPackage[pkgId], 'clean_author');
  const personalJson = exportClxPackageJson(updated, nextLibrary.progressByPackage[pkgId], 'personal_archive');
  assert.equal(cleanJson.includes('Slow down urgency'), false);
  assert.equal(personalJson.includes('Slow down urgency'), true);
});

test('G6 .cxext enforces Never-Grant denylist, quotas, bounded AST eval, and auto-quarantine', () => {
  assert.equal(CXEXT_STUDIO_TEMPLATES.length, 5);
  assert.equal(CXEXT_NEVER_GRANT_DENYLIST.includes('journal.read'), true);
  assert.equal(CXEXT_NEVER_GRANT_DENYLIST.includes('room.raw_sql'), true);

  const blocked = validateCxextManifest({
    ...CXEXT_STUDIO_TEMPLATES[0],
    id: 'cx.evil.test',
    capabilities: ['storage.extension_kv', 'journal.read', 'network.raw_http'],
  });
  assert.equal(blocked.ok, false);
  if (!blocked.ok) {
    assert.equal(blocked.blockedCapabilities.includes('journal.read'), true);
  }

  const diff = computeCxextPermissionDiff(['storage.extension_kv', 'secrets.keystore', 'plan.create_task'], ['storage.extension_kv']);
  assert.deepEqual(diff.added, ['plan.create_task']);
  assert.deepEqual(diff.unchanged, ['storage.extension_kv']);
  assert.deepEqual(diff.denied, ['secrets.keystore']);

  const plat = createDefaultCxextPlatformState(1000);
  const ext = Object.values(plat.extensions)[0];
  const run1 = evaluateCxextAction(ext, 'rule_inc', 2000);
  assert.equal(run1.ok, true);
  assert.equal(run1.nextExtension.state.reps, 1);

  // Trigger 2 errors -> QUARANTINED
  const err1 = evaluateCxextAction(run1.nextExtension, 'missing_rule', 2001);
  assert.equal(err1.ok, false);
  assert.equal(err1.nextExtension.status, 'ACTIVE');
  const err2 = evaluateCxextAction(err1.nextExtension, 'missing_rule', 2002);
  assert.equal(err2.ok, false);
  assert.equal(err2.nextExtension.status, 'QUARANTINED');
  assert.equal(err2.nextExtension.errorCount, CXEXT_QUOTAS.quarantineErrorThreshold);

  const noCapExt = instantiateExtensionFromManifest(
    { ...CXEXT_STUDIO_TEMPLATES[0], capabilities: ['storage.extension_kv'] },
    ['storage.extension_kv']
  );
  const deniedEmit = evaluateCxextAction(noCapExt, 'rule_ev', 3000);
  assert.equal(deniedEmit.ok, false);
});

test('G7 AI Gateway blocks Journal/Money unless explicitly opted in and preserves malformed drafts', () => {
  const seed = createSeedState();
  const payloadDefault = buildScopedAiPayload(seed, 'GenerateRecallPrompts', 'Help me remember boundaries', []);
  assert.equal(payloadDefault.includedSensitiveIds.length, 0);
  assert.equal(payloadDefault.dataToBeSentPreview.includes('NONE (Journal, Voice, and Money excluded by default)'), true);

  const exported = exportOfflineTaskPrompt(payloadDefault);
  assert.equal(exported.includes('CAIRN AIR-GAPPED OFFLINE PROMPT PACKAGE'), true);
  assert.equal(AI_GATEWAY_TASKS.length, 7);

  const badDraft = parseAndValidateAiDraftJson('RoleplayCommunicationScenario', 'not valid json {{{', ['User Input']);
  assert.equal(badDraft.ok, false);
  if (!badDraft.ok) {
    assert.equal(badDraft.editableDraftText, 'not valid json {{{');
    assert.equal(badDraft.retriesAllowed, 1);
  }

  const goodDraft = parseAndValidateAiDraftJson(
    'RoleplayCommunicationScenario',
    JSON.stringify({ title: 'Calm Refusal', summary: 'Hold line calmly.' }),
    ['User Input']
  );
  assert.equal(goodDraft.ok, true);
  if (goodDraft.ok) {
    assert.equal(goodDraft.proposal.provenance, 'AI-Generated Draft');
    assert.equal(goodDraft.proposal.disclaimer.includes('Not Medical/Clinical Advice'), true);
  }
});

test('Legacy AppState snapshots keep clxLibrary and cxextState undefined', () => {
  const seed = createSeedState();
  assert.equal(seed.clxLibrary, undefined);
  assert.equal(seed.cxextState, undefined);
  const res = sanitizeImportedSnapshot(JSON.stringify(seed), seed);
  assert.equal(res.ok, true);
  if (res.ok) {
    assert.equal(res.state.clxLibrary, undefined);
    assert.equal(res.state.cxextState, undefined);
  }
});
