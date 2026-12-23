/// <reference types="node" />
import assert from 'node:assert/strict';
import test from 'node:test';
import {
  DEFAULT_NAVIGATION_SNAPSHOT,
  GROWTH_HUB_OWNERS,
  PRIMARY_DESTINATIONS,
  parseLocationHash,
  resolveBackFallback,
  resolveDestinationMeta,
  resolveGrowthHubOwner,
  resolveNavigationTarget,
  serializeLocationHash,
} from '../navigationParityEngine';
import type { GrowthHubId } from '../../types';

test('PRIMARY_DESTINATIONS exposes the exact 5 native destinations without Quick Add', () => {
  assert.deepEqual(
    PRIMARY_DESTINATIONS.map((d) => ({ id: d.id, label: d.label })),
    [
      { id: 'today', label: 'Today' },
      { id: 'plan', label: 'Plan' },
      { id: 'learn', label: 'Learn' },
      { id: 'vault', label: 'Vault' },
      { id: 'you', label: 'You' },
    ]
  );
});

test('resolveNavigationTarget maps legacy growth, insights, and reflect routes cleanly', () => {
  const planSys = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', { hub: 'systems' });
  assert.equal(planSys.route, 'plan');
  assert.equal(planSys.planSection, 'systems');

  const planRoadmap = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', { hub: 'roadmap' });
  assert.equal(planRoadmap.route, 'plan');
  assert.equal(planRoadmap.planSection, 'roadmap');

  const planLab = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', { hub: 'lab' });
  assert.equal(planLab.route, 'plan');
  assert.equal(planLab.planSection, 'targets');

  const learnDomains = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', { hub: 'domains' });
  assert.equal(learnDomains.route, 'learn');
  assert.equal(learnDomains.learnSection, 'domains');

  const learnVoice = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', {
    hub: 'library',
    libraryTab: 'voice',
  });
  assert.equal(learnVoice.route, 'learn');
  assert.equal(learnVoice.learnSection, 'courses');
  assert.equal(learnVoice.libraryTab, 'voice');

  const learnRecall = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', { hub: 'recall' });
  assert.equal(learnRecall.route, 'learn');
  assert.equal(learnRecall.learnSection, 'resources');
  assert.equal(learnRecall.learnResourceMode, 'recall');

  // Explicit Vault recall link still opens Vault Records
  const vaultRecall = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'vault', { hub: 'recall' });
  assert.equal(vaultRecall.route, 'vault');
  assert.equal(vaultRecall.vaultSection, 'records');

  const vaultJournal = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'reflect');
  assert.equal(vaultJournal.route, 'vault');
  assert.equal(vaultJournal.vaultSection, 'journal');

  const vaultMindmap = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', { hub: 'mindmap' });
  assert.equal(vaultMindmap.route, 'vault');
  assert.equal(vaultMindmap.vaultSection, 'mindmap');

  const youInsights = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'insights');
  assert.equal(youInsights.route, 'you');
  assert.equal(youInsights.youSection, 'insights');

  const youVirtues = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', { hub: 'virtues' });
  assert.equal(youVirtues.route, 'you');
  assert.equal(youVirtues.youSection, 'body');
  assert.equal(youVirtues.youBodyMode, 'virtues');
});

test('GROWTH_HUB_OWNERS covers all 13 legacy Web Growth hubs with consistent primary destination routing', () => {
  const expectedHubs: GrowthHubId[] = [
    'systems',
    'roadmap',
    'studio',
    'lab',
    'domains',
    'library',
    'exploration',
    'recall',
    'things_learned',
    'mindmap',
    'body',
    'virtues',
    'compounding',
  ];
  assert.equal(Object.keys(GROWTH_HUB_OWNERS).length, 13);
  for (const hub of expectedHubs) {
    const spec = resolveGrowthHubOwner(hub);
    assert.equal(spec.hub, hub);
    const resolved = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'growth', { hub });
    assert.equal(
      resolved.route,
      spec.owner,
      `Legacy growth?hub=${hub} should route to canonical owner ${spec.owner}`
    );
    assert.equal(resolveDestinationMeta(resolved).navGroup, spec.owner);
  }
});

test('URL hash serialization and parsing restores route and sub-sections across reload', () => {
  const snap = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'learn', {
    section: 'courses',
    libraryTab: 'clx',
  });
  const hash = serializeLocationHash(snap);
  assert.equal(hash, '#/learn?section=courses&libTab=clx');

  const restored = parseLocationHash(hash);
  assert.equal(restored.route, 'learn');
  assert.equal(restored.learnSection, 'courses');
  assert.equal(restored.libraryTab, 'clx');

  const tbHash = serializeLocationHash(
    resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'timeblocking', { tbMode: 'plan' })
  );
  assert.equal(tbHash, '#/timeblocking?mode=plan');
  const tbRestored = parseLocationHash(tbHash);
  assert.equal(tbRestored.route, 'timeblocking');
  assert.equal(tbRestored.tbMode, 'plan');

  // Legacy hash URL gracefully redirects to canonical Vault Mind Map & Learn Recall
  const legacyMindmap = parseLocationHash('#/growth?hub=mindmap');
  assert.equal(legacyMindmap.route, 'vault');
  assert.equal(legacyMindmap.vaultSection, 'mindmap');

  const legacyRecall = parseLocationHash('#/growth?hub=recall');
  assert.equal(legacyRecall.route, 'learn');
  assert.equal(legacyRecall.learnSection, 'resources');
  assert.equal(legacyRecall.learnResourceMode, 'recall');

  const legacyVoice = parseLocationHash('#/growth?hub=library&libTab=voice');
  assert.equal(legacyVoice.route, 'learn');
  assert.equal(legacyVoice.learnSection, 'courses');
  assert.equal(legacyVoice.libraryTab, 'voice');

  // Malformed hash safely falls back to Today
  const badParsed = parseLocationHash('#/nonexistent_route?x=1');
  assert.equal(badParsed.route, 'today');
});

test('resolveDestinationMeta and resolveBackFallback preserve parent nav groups for child routes', () => {
  const tbSnap = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'timeblocking', { tbMode: 'week' });
  const tbMeta = resolveDestinationMeta(tbSnap);
  assert.equal(tbMeta.navGroup, 'plan');
  assert.equal(tbMeta.isChildRoute, true);
  assert.equal(resolveBackFallback(tbSnap).route, 'plan');

  const moneySnap = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'money');
  const moneyMeta = resolveDestinationMeta(moneySnap);
  assert.equal(moneyMeta.navGroup, 'you');
  assert.equal(moneyMeta.isChildRoute, true);
  assert.equal(resolveBackFallback(moneySnap).route, 'you');

  const vaultSnap = resolveNavigationTarget(DEFAULT_NAVIGATION_SNAPSHOT, 'vault', { section: 'journal' });
  assert.equal(resolveDestinationMeta(vaultSnap).isChildRoute, false);
  assert.equal(resolveBackFallback(vaultSnap).route, 'today');
});
