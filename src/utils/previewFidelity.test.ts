import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import type { GrowthHubId, SanctuaryRouteId } from '../types';
import {
  ANDROID_VIEWPORT_PRESETS,
  GROWTH_HUB_FIDELITY_MAP,
  PLATFORM_CAPABILITY_MATRIX,
  ROUTE_FIDELITY_MAP,
  formatPreviewBuildIdentity,
  isEmbeddedPreviewMode,
  resolveFidelityBadgeLabel,
  sanitizePreviewToken,
} from './previewFidelity';

describe('previewFidelity', () => {
  it('never labels any browser-rendered route or growth hub as Native', () => {
    const routes: SanctuaryRouteId[] = [
      'today',
      'plan',
      'learn',
      'vault',
      'you',
      'timeblocking',
      'growth',
      'insights',
      'reflect',
      'money',
      'urge',
      'ai_hub',
      'settings',
      'reminders',
      'plugins',
      'plugin_editor',
      'plugin_detail',
    ];
    for (const r of routes) {
      assert.ok(ROUTE_FIDELITY_MAP[r], `Missing route fidelity for ${r}`);
      assert.notEqual(ROUTE_FIDELITY_MAP[r].tier, 'native');
    }

    const hubs: GrowthHubId[] = [
      'systems',
      'domains',
      'things_learned',
      'roadmap',
      'mindmap',
      'body',
      'studio',
      'lab',
      'recall',
      'library',
      'exploration',
      'compounding',
      'virtues',
    ];
    for (const h of hubs) {
      assert.ok(GROWTH_HUB_FIDELITY_MAP[h], `Missing hub fidelity for ${h}`);
      assert.notEqual(GROWTH_HUB_FIDELITY_MAP[h], 'native');
    }
  });

  it('marks hardware-only Android capabilities as unavailable in browser', () => {
    const byKey = new Map(PLATFORM_CAPABILITY_MATRIX.map((c) => [c.key, c.tier]));
    assert.equal(byKey.get('direct_boot_alarms'), 'unavailable');
    assert.equal(byKey.get('biometrics_pin'), 'unavailable');
    assert.equal(byKey.get('saf_backups'), 'unavailable');
    assert.equal(byKey.get('talkback_atf'), 'unavailable');
    assert.equal(byKey.get('design_tokens'), 'shared-code');
  });

  it('sanitizes and formats build identity including optional debug marker', () => {
    assert.equal(sanitizePreviewToken('probe marker!|<>', ''), 'probemarker');
    const base = formatPreviewBuildIdentity({
      appKind: 'Web Companion',
      versionName: '3.6.0',
      gitSha: '10a61293c76a928e90664c6facbb53369010501b',
      buildRunId: '50992431866',
      debugMarker: '',
      sourceHash: 'abc123def456',
      buildTimeUtc: '2026-12-22T06:40:00Z',
    });
    assert.match(base, /Web v3\.6\.0/);
    assert.match(base, /rev 10a61293c7/);
    assert.match(base, /hash abc123def456/);
    assert.match(base, /run 50992431866/);
    assert.ok(!base.includes('marker='));

    const marked = formatPreviewBuildIdentity({
      appKind: 'Web Companion',
      versionName: '3.6.0',
      gitSha: '10a61293c76a928e90664c6facbb53369010501b',
      buildRunId: '50992431866',
      debugMarker: 'probe-01',
      sourceHash: 'abc123def456',
      buildTimeUtc: '2026-12-22T06:40:00Z',
    });
    assert.match(marked, /marker=probe-01/);
  });

  it('includes Pixel 6 CI reference preset and parses embed query param', () => {
    assert.ok(ANDROID_VIEWPORT_PRESETS.some((p) => p.id === 'pixel_6' && p.width === 412 && p.height === 915));
    assert.equal(isEmbeddedPreviewMode('?embed=1'), true);
    assert.equal(isEmbeddedPreviewMode('?embed=0'), false);
    assert.equal(isEmbeddedPreviewMode(''), false);
    assert.equal(resolveFidelityBadgeLabel('simulated'), 'Simulated');
    assert.equal(resolveFidelityBadgeLabel('unavailable'), 'Unavailable');
  });
});
