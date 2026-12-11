import { describe, it } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  applyRedactedProjectionsToRenderResult,
  buildRedactedTimeBlockSummaryProjection,
  buildRedactedTodaySummaryProjection,
  getSlotContributions,
  HostCommandBroker,
  PREVIEW_TIME_BLOCK_PROJECTION,
  PREVIEW_TODAY_PROJECTION,
} from '../src/plugins/pluginHostContributions';
import {
  auditAndApplyThemePack,
  BUILTIN_AUDIO_PACK,
  BUILTIN_FONT_PACKS,
  BUILTIN_MOTION_PACKS,
  BUILTIN_THEME_PACKS,
  BUILTIN_WATCH_DIAL_CATALOG,
  discoverInstalledAppearanceCatalog,
  formatWatchDialProjectionSummary,
  requestGuardedRingtoneAssignment,
  resolveEffectiveMotion,
  validateAppearancePackBundle,
  validateAudioPack,
  validateFontPack,
} from '../src/plugins/pluginAppearanceEngine';
import {
  compileDraftToZipBytes,
  createDefaultDraft,
} from '../src/plugins/pluginEditorEngine';
import { renderPluginDocument } from '../src/plugins/pluginInterpreter';
import {
  createMemoryPluginStorageDriver,
  IsolatedPluginStore,
} from '../src/plugins/pluginStorage';

const ROOT = process.cwd();

describe('Phase 6 & Phase 7: Safe Host Contributions & Appearance/Media Extensions', () => {
  it('1. Builds strictly redacted Today & TimeBlock projections with zero raw notes or alarm fields', () => {
    const todayProj = buildRedactedTodaySummaryProjection(
      {
        nodes: [
          { id: 'h1', n: 'Sensitive private title', p: '1', t: 'Habit', f: 1, s: 2, str: 1 } as any,
          { id: 'h2', n: 'Second habit', p: '2', t: 'Habit', f: 1, s: 1, str: 0 } as any,
        ],
        ev: [{ d: '2026-12-10', n: 'h1', x: 10 } as any],
        systems: [{ id: 'sys1', status: 'active' } as any],
        timeBlocks: [
          {
            id: 'tb1',
            title: 'Private journaling',
            date: '2026-12-10',
            scheduledTime: '09:00',
            estimatedDurationMinutes: 45,
            category: 'deep',
            completed: false,
            status: 'planned',
          } as any,
        ],
        mvdModeEnabled: true,
        lowEnergyMode: false,
      },
      '2026-12-10',
      700
    );

    assert.equal(todayProj.totalHabitsCount, 2);
    assert.equal(todayProj.completedHabitsCount, 1);
    assert.equal(todayProj.activeSystemsCount, 1);
    assert.equal(todayProj.energyMode, 'low_energy');
    assert.equal(todayProj.overdueBlocksCount, 1);
    assert.equal(JSON.stringify(todayProj).includes('Sensitive private title'), false);

    const tbProj = buildRedactedTimeBlockSummaryProjection(
      [
        {
          id: 'tb1',
          title: 'Private therapy session',
          date: '2026-12-10',
          scheduledTime: '14:00',
          estimatedDurationMinutes: 60,
          category: 'mind',
          completed: false,
          status: 'planned',
        } as any,
      ],
      '2026-12-10',
      700
    );
    assert.equal(tbProj.plannedMinutesTotal, 60);
    assert.equal(tbProj.nextWindowLabel, '14:00–15:00 · Mindfulness');
    assert.equal(tbProj.blocksRemainingCount, 1);
    assert.equal(JSON.stringify(tbProj).includes('Private therapy session'), false);
  });

  it('2. HostCommandBroker enforces protected keyword blocks, confirmation gate, and 3/60s rate limit', () => {
    const broker = new HostCommandBroker();
    const caps = ['plugin.command.queueSuggestion', 'plugin.command.openHostRoute'];

    const blocked = broker.stageCommandProposal({
      pluginId: 'org.cairn.test',
      approvedCapabilities: caps,
      commandType: 'queue_suggestion',
      title: 'Modify alarm schedule',
      summary: 'Touch AlarmManager',
      nowEpochMs: 1_000,
    });
    assert.equal(blocked.ok, false);
    assert.equal(blocked.status, 'rejected');

    const badRoute = broker.stageCommandProposal({
      pluginId: 'org.cairn.test',
      approvedCapabilities: caps,
      commandType: 'open_host_route',
      title: 'Jump to secrets',
      summary: 'Open hidden screen',
      targetRoute: 'reminders' as any,
      nowEpochMs: 1_500,
    });
    assert.equal(badRoute.ok, false);
    assert.equal(badRoute.status, 'rejected');

    for (let i = 0; i < 3; i++) {
      const okStage = broker.stageCommandProposal({
        pluginId: 'org.cairn.test',
        approvedCapabilities: caps,
        commandType: 'queue_suggestion',
        title: `Breathing pause ${i + 1}`,
        summary: 'Optional 5m reset',
        suggestionKind: 'timeblock',
        suggestionDurationMin: 25,
        nowEpochMs: 2_000 + i * 100,
      });
      assert.equal(okStage.ok, true);
      assert.equal(okStage.status, 'staged');
    }

    const rateLimited = broker.stageCommandProposal({
      pluginId: 'org.cairn.test',
      approvedCapabilities: caps,
      commandType: 'queue_suggestion',
      title: '4th command',
      summary: 'Should rate limit',
      nowEpochMs: 3_000,
    });
    assert.equal(rateLimited.ok, false);
    assert.equal(rateLimited.status, 'rate_limited');

    const pending = broker.listPendingProposals();
    assert.equal(pending.length, 3);
    const confirmed = broker.confirmProposal(pending[0].proposalId, true);
    assert.equal(confirmed.ok, true);
    assert.equal(confirmed.status, 'applied');
    assert.equal(confirmed.proposal?.suggestionKind, 'timeblock');
    assert.equal(confirmed.proposal?.suggestionDurationMin, 25);
  });

  it('3. Appearance engine enforces 10-pair WCAG AA auto-rollback, font bounds, reduced motion, and non-alarm audio isolation', () => {
    const validAudit = auditAndApplyThemePack(BUILTIN_THEME_PACKS[1]);
    assert.equal(validAudit.valid, true);
    assert.equal(validAudit.rolledBackToDefault, false);
    assert.equal(validAudit.checks.length, 10);

    const lowContrastAudit = auditAndApplyThemePack({
      ...BUILTIN_THEME_PACKS[0],
      packId: 'bad_contrast',
      light: {
        ...BUILTIN_THEME_PACKS[0].light,
        text: '#D8D8D8',
        bg: '#E2E2E2',
      },
    });
    assert.equal(lowContrastAudit.valid, false);
    assert.equal(lowContrastAudit.rolledBackToDefault, true);
    assert.equal(lowContrastAudit.effectivePack.packId, BUILTIN_THEME_PACKS[0].packId);

    const badFont = validateFontPack({
      ...BUILTIN_FONT_PACKS[0],
      scaleFactor: 2.5,
    });
    assert.equal(badFont.valid, false);

    const motionReduced = resolveEffectiveMotion(BUILTIN_MOTION_PACKS[1], true);
    assert.equal(motionReduced.effectiveDurationMs, 0);
    assert.equal(motionReduced.motionMode, 'reduced_static');

    const audioCheck = validateAudioPack(BUILTIN_AUDIO_PACK);
    assert.equal(audioCheck.valid, true);

    const alarmDenied = requestGuardedRingtoneAssignment(BUILTIN_AUDIO_PACK.tones[0], {
      userConfirmed: true,
      isAlarmChannelTarget: true,
    });
    assert.equal(alarmDenied.ok, false);
    assert.equal(alarmDenied.status, 'rejected');

    const cueAssigned = requestGuardedRingtoneAssignment(BUILTIN_AUDIO_PACK.tones[0], {
      userConfirmed: true,
      isAlarmChannelTarget: false,
    });
    assert.equal(cueAssigned.ok, true);
    assert.equal(cueAssigned.status, 'assigned_preview_cue');

    const bundleCheck = validateAppearancePackBundle({
      themePack: BUILTIN_THEME_PACKS[1],
      fontPack: BUILTIN_FONT_PACKS[1],
      motionPack: BUILTIN_MOTION_PACKS[1],
      audioPack: BUILTIN_AUDIO_PACK,
      watchCatalog: BUILTIN_WATCH_DIAL_CATALOG,
    });
    assert.equal(bundleCheck.valid, true);
  });

  it('4. applyRedactedProjectionsToRenderResult substitutes tokens when granted and redacts them otherwise', () => {
    const draft = createDefaultDraft(
      'draft_proj_tokens',
      'org.cairn.proj-tokens',
      'Projection Tokens Add-On'
    );
    draft.targetSlots = ['home.card'];
    draft.document.nodes = [
      {
        nodeId: 'n_summary',
        type: 'card',
        title: 'Habits {{host.today.completedCount}}/{{host.today.totalCount}}',
        body: 'Next focus: {{host.timeblock.nextWindow}} ({{host.today.energyMode}})',
        capabilityRequired: 'plugin.metadata',
        hostCommand: {
          label: 'Draft {{host.today.overdueCount}} overdue recovery block',
          commandType: 'queue_suggestion',
          title: 'Recover {{host.today.overdueCount}} blocks',
          summary: 'Optional draft seeded from redacted projection',
          suggestionKind: 'timeblock',
          suggestionDurationMin: 20,
        },
      },
    ];
    draft.requestedCapabilities = [
      'plugin.metadata',
      'plugin.slot.contribute',
      'plugin.projection.todaySummary',
      'plugin.projection.timeBlockSummary',
      'plugin.command.queueSuggestion',
    ];

    const manifest = {
      schemaVersion: 1,
      pluginId: draft.pluginId,
      version: '1.0.0',
      versionCode: 1,
      displayName: draft.displayName,
      tier: 3,
      requestedCapabilities: [
        'plugin.metadata',
        'plugin.storage',
        'plugin.projection.todaySummary',
        'plugin.projection.timeBlockSummary',
        'plugin.command.queueSuggestion',
      ],
      targetSlots: ['home.card'],
      dataSchemaVersion: 1,
      minHostVersionCode: 36,
      storage: { namespace: draft.pluginId, quotaKb: 128 },
    } as any;

    const rawRender = renderPluginDocument(
      manifest,
      draft.document,
      { pluginId: draft.pluginId, installationId: 'inst_proj', schemaVersion: 1, activeRouteId: 'main', routeStack: [], routeArgs: {}, values: {}, records: {}, flags: {} },
      new Set(['plugin.metadata', 'plugin.storage'])
    );

    // Without projection capabilities -> redacted cleanly
    const redactedRender = applyRedactedProjectionsToRenderResult(
      rawRender,
      new Set(['plugin.metadata']),
      PREVIEW_TODAY_PROJECTION,
      PREVIEW_TIME_BLOCK_PROJECTION
    );
    assert.match(redactedRender.visibleNodes[0].resolvedTitle, /\[Projection redacted: permission not granted\]/);
    assert.match(redactedRender.visibleNodes[0].resolvedBody, /\[Projection redacted: permission not granted\]/);
    assert.match(redactedRender.visibleNodes[0].node.hostCommand!.label, /\[Projection redacted: permission not granted\]/);

    // With projection capabilities granted -> substitutes formatted metrics
    const grantedRender = applyRedactedProjectionsToRenderResult(
      rawRender,
      new Set(['plugin.metadata', 'plugin.projection.todaySummary', 'plugin.projection.timeBlockSummary']),
      PREVIEW_TODAY_PROJECTION,
      PREVIEW_TIME_BLOCK_PROJECTION
    );
    assert.equal(grantedRender.visibleNodes[0].resolvedTitle, 'Habits 3/5');
    assert.match(grantedRender.visibleNodes[0].resolvedBody, /Next focus: 14:00–14:45 · Deep Focus \(Standard\)/);
    assert.equal(grantedRender.visibleNodes[0].node.hostCommand?.label, 'Draft 0 overdue recovery block');
  });

  it('5. Host slots enforce node budgets & discoverInstalledAppearanceCatalog merges enabled Tier-4 plugin bundles', () => {
    const store = new IsolatedPluginStore(createMemoryPluginStorageDriver());

    for (let i = 1; i <= 4; i++) {
      const draft = createDefaultDraft(
        `draft_slot_${i}`,
        `org.cairn.slot-addon-${i}`,
        `Slot Add-On ${i}`
      );
      draft.tier = i === 1 ? 4 : 3;
      draft.targetSlots = ['quick.action'];
      // Exceed quick.action maxNodesPerPlugin (4) on plugin #1
      if (i === 1) {
        draft.document.connections = [];
        draft.document.nodes = Array.from({ length: 6 }, (_, idx) => ({
          nodeId: `node_${idx}`,
          type: 'card',
          title: `Line ${idx}`,
          body: 'Safe body',
          capabilityRequired: 'plugin.metadata',
        }));
        draft.requestedCapabilities = [
          'plugin.metadata',
          'plugin.slot.contribute',
          'plugin.appearance.themePack',
          'plugin.appearance.watchCatalog',
        ];
        draft.document.appearancePack = {
          themePack: {
            ...BUILTIN_THEME_PACKS[1],
            packId: 'plugin_pine_mist',
            name: 'Pine Mist Plugin Theme',
          },
          watchCatalog: [
            {
              dialId: 'dial_plugin_focus',
              name: 'Plugin Calm Ring',
              layout: 'ring_focus',
              showsHabitRatio: true,
              showsNextBlockWindow: true,
              accentToken: 'secondary',
              syncStatus: 'PREVIEW_ONLY_NO_WEARABLE_SDK',
            },
          ],
        };
      }
      const zip = compileDraftToZipBytes(draft);
      const imported = store.importZipIntoStore(zip);
      assert.equal(imported.report.valid, true, JSON.stringify(imported.report.issues));
      const act = store.activateStagedPlugin(
        draft.pluginId,
        imported.report.manifestSha256,
        imported.report.manifest!.requestedCapabilities,
        true
      );
      assert.equal(act.ok, true, act.ok ? undefined : act.error);
    }

    // quick.action budget caps active plugins at 3 and nodes per plugin at 4
    const quickItems = getSlotContributions({
      store,
      slotId: 'quick.action',
      todayProj: PREVIEW_TODAY_PROJECTION,
      timeBlockProj: PREVIEW_TIME_BLOCK_PROJECTION,
    });
    assert.equal(quickItems.length, 3);
    assert.equal(quickItems[0].renderResult.visibleNodes.length, 4);

    // Dynamic Tier-4 catalog discovers enabled plugin's theme pack and watch dial with attribution
    const catalog = discoverInstalledAppearanceCatalog(store);
    const customTheme = catalog.themePacks.find((entry) => entry.item.packId === 'plugin_pine_mist');
    assert.ok(customTheme, 'Expected plugin theme pack to appear in discovered catalog');
    assert.equal(customTheme?.sourcePluginId, 'org.cairn.slot-addon-1');

    const customDial = catalog.watchDials.find((entry) => entry.item.dialId === 'dial_plugin_focus');
    assert.ok(customDial, 'Expected plugin watch dial to appear in discovered catalog');
    const summary = formatWatchDialProjectionSummary(
      customDial!.item,
      PREVIEW_TODAY_PROJECTION,
      PREVIEW_TIME_BLOCK_PROJECTION
    );
    assert.equal(summary.primaryMetric, '3/5 habits');
    assert.equal(summary.progressPercent, 60);
  });

  it('6. Web Phase 6/7 UI and Native Kotlin Phase 6/7 components honor Ink & Ember and zero-drift parity', () => {
    const webFiles = [
      'src/components/plugins/PluginStudioView.tsx',
      'src/components/plugins/PluginBuilderView.tsx',
      'src/components/plugins/PluginBuilderAppearanceTab.tsx',
      'src/components/plugins/PluginRunnerView.tsx',
      'src/components/plugins/AppearanceMediaStudioPanel.tsx',
      'src/components/plugins/IsolatedPluginSlotSection.tsx',
      'src/components/plugins/PluginDeclarativeRenderer.tsx',
    ];
    for (const rel of webFiles) {
      const src = fs.readFileSync(path.join(ROOT, rel), 'utf8');
      for (const banned of ['text-white', 'bg-gradient-', 'backdrop-blur', 'animate-pulse', 'font-black']) {
        assert.ok(!src.includes(banned), `${rel} contains banned class "${banned}"`);
      }
      assert.ok(src.includes('min-h-[44px]'), `${rel} missing >=44px touch targets`);
    }

    const hostScreenMounts = [
      ['src/screens/TodayScreen.tsx', 'home.card'],
      ['src/screens/TodayScreen.tsx', 'quick.action'],
      ['src/components/timeblocking/TimeBlockingView.tsx', 'time_block.companion'],
      ['src/screens/GrowthScreen.tsx', 'systems.specialist_hub'],
      ['src/screens/GrowthScreen.tsx', 'growth.hub'],
      ['src/screens/StatsScreen.tsx', 'insights.tool'],
      ['src/screens/SettingsScreen.tsx', 'settings.section'],
    ] as const;
    for (const [rel, marker] of hostScreenMounts) {
      const src = fs.readFileSync(path.join(ROOT, rel), 'utf8');
      assert.ok(src.includes(marker), `${rel} missing Tier-3 host slot "${marker}"`);
    }

    const nativeFiles = [
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/components/PluginHostAndAppearanceComponents.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/PluginsScreens.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/TodayScreen.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingScreen.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/GrowthScreen.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/InsightsScreen.kt',
      'native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/SettingsScreen.kt',
    ];
    for (const rel of nativeFiles) {
      const src = fs.readFileSync(path.join(ROOT, rel), 'utf8');
      for (const bannedRaw of ['Color.White', 'Color.Black', 'Color(0x', 'FontWeight.Black']) {
        assert.ok(!src.includes(bannedRaw), `${rel} contains prohibited raw token "${bannedRaw}"`);
      }
    }

    const nativeMounts = [
      ['native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/TodayScreen.kt', 'BoundFederatedPluginSearchSection'],
      ['native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/TimeBlockingScreen.kt', 'PluginSlotId.TIME_BLOCK_COMPANION.id'],
      ['native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/GrowthScreen.kt', 'PluginSlotId.SYSTEMS_SPECIALIST_HUB.id'],
      ['native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/InsightsScreen.kt', 'PluginSlotId.INSIGHTS_TOOL.id'],
      ['native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/SettingsScreen.kt', 'PluginSlotId.SETTINGS_SECTION.id'],
      ['native/app/src/main/java/com/selfcarehero/nativeapp/ui/screens/SettingsScreen.kt', 'openAppearanceStudio()'],
    ] as const;
    for (const [rel, marker] of nativeMounts) {
      const src = fs.readFileSync(path.join(ROOT, rel), 'utf8');
      assert.ok(src.includes(marker), `${rel} missing Native Phase 6/7 mount "${marker}"`);
    }
  });
});
