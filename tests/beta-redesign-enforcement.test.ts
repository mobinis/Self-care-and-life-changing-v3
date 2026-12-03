import { describe, it, beforeEach, afterEach } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

import { SeedData } from '../src/data/seedData';
import { storagePersistence } from '../src/services/storagePersistence';
import {
  clearAllMediaAssets,
  resolveMediaUri,
  saveMediaAsset,
} from '../src/services/mediaStore';
import {
  createExportPayload,
  createExportPayloadWithMedia,
  validateBackupPayload,
} from '../src/utils/backupRestore';
import {
  collectMediaRefsFromState,
  collectReferencedMediaAssets,
  remapMediaRefsInState,
  restoreBundledMediaAssets,
} from '../src/utils/backupMediaPortability';
import { buildTimeBlockAgendaViewModel } from '../src/utils/betaViewModels';
import { normalizeLifeSystem } from '../src/types/systems';
import { DateUtils } from '../src/utils/dateUtils';
import type { AppState } from '../src/types';

const ROOT = path.resolve(import.meta.dirname, '..');
const readSrc = (rel: string) => fs.readFileSync(path.join(ROOT, rel), 'utf8');

class MockLocalStorage {
  private store: Record<string, string> = {};
  getItem(key: string): string | null {
    return this.store[key] ?? null;
  }
  setItem(key: string, value: string): void {
    this.store[key] = String(value);
  }
  removeItem(key: string): void {
    delete this.store[key];
  }
  clear(): void {
    this.store = {};
  }
}

describe('Track 1: Alarm Lock Verification, Backup Integrity Checksum & Media Portability', () => {
  let originalWindow: typeof globalThis.window;
  let mockStorage: MockLocalStorage;

  beforeEach(() => {
    mockStorage = new MockLocalStorage();
    originalWindow = (globalThis as any).window;
    (globalThis as any).window = { localStorage: mockStorage };
    (globalThis as any).localStorage = mockStorage;
  });

  afterEach(async () => {
    await clearAllMediaAssets();
    (globalThis as any).window = originalWindow;
    delete (globalThis as any).localStorage;
  });

  it('1. scripts/verify-alarm-lock.mjs confirms zero edits to all 7 protected alarm/native/media files', () => {
    const out = execFileSync('node', [path.join(ROOT, 'scripts/verify-alarm-lock.mjs')], {
      encoding: 'utf8',
    });
    assert.match(out, /\[ALARM-LOCK OK\] All 7 protected alarm\/native files match baseline SHA-256 checksums/);
  });

  it('2. validateBackupPayload and storagePersistence.importBackup reject tampered checksums', async () => {
    const state = SeedData.createInitialState();
    const payload = createExportPayload(state, 'selfcare_hero');
    assert.ok(payload.checksum.startsWith('chk_'));

    // Valid export passes
    const validRes = validateBackupPayload(JSON.stringify(payload));
    assert.equal(validRes.valid, true);

    // Tamper state after checksum generation
    const tamperedPayload = {
      ...payload,
      state: {
        ...payload.state,
        xp: payload.state.xp + 9999,
      },
    };
    const tamperedRes = validateBackupPayload(JSON.stringify(tamperedPayload));
    assert.equal(tamperedRes.valid, false);
    assert.match(tamperedRes.error || '', /checksum/i);

    // storagePersistence.exportBackup / importBackup also rejects tampered JSON
    const exportedJson = storagePersistence.exportBackup('selfcare_hero', state);
    const parsedExport = JSON.parse(exportedJson);
    parsedExport.state.coins = (parsedExport.state.coins || 0) + 500;
    await assert.rejects(
      () => storagePersistence.importBackup('selfcare_hero', JSON.stringify(parsedExport)),
      /checksum mismatch/i
    );
  });

  it('3. Media references and payloads export and restore cleanly across fresh/cleared media storage', async () => {
    await clearAllMediaAssets();
    const imgRef = await saveMediaAsset(
      'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=',
      'leaf.png',
      'img'
    );
    const audRef = await saveMediaAsset(
      'data:audio/wav;base64,UklGRiQAAABXQVZFZm10IBAAAAABAAEAQB8AAIA+AAACABAAZGF0YQAAAAA=',
      'chime.wav',
      'aud'
    );

    const state = SeedData.createInitialState();
    state.nodes = state.nodes.map((n, idx) => (idx === 0 ? { ...n, e: imgRef } : n));
    state.systems = [
      normalizeLifeSystem({
        id: 'sys_media',
        name: 'Mindful Sound Cue',
        icon: imgRef,
        minimum: { level: 'minimum', title: 'Breathe once', kind: 'check' },
      }),
    ];
    state.advancedReminders = [
      {
        id: 'rem_media_test',
        linkedEntityId: 'sys_media',
        linkedEntityType: 'custom',
        title: 'Sound Check',
        scheduledTime: Date.now() + 60_000,
        alertLevel: 'normal',
        soundPreset: 'zen_bell',
        customAudioUrl: audRef,
        customIcon: imgRef,
        vibrationPattern: 'pulse',
        snoozeCount: 0,
        status: 'pending',
      },
    ];

    const refs = collectMediaRefsFromState(state);
    assert.ok(refs.includes(imgRef));
    assert.ok(refs.includes(audRef));

    const bundled = await collectReferencedMediaAssets(state);
    assert.ok(bundled[imgRef]);
    assert.ok(bundled[audRef]);

    const portableJson = await storagePersistence.exportBackupWithMedia('selfcare_hero', state);
    const portableValidation = validateBackupPayload(portableJson);
    assert.equal(portableValidation.valid, true);
    assert.equal(portableValidation.mediaAssetsCount, 2);

    // Wipe media store to simulate moving to a new phone / browser profile
    await clearAllMediaAssets();
    assert.equal(await resolveMediaUri(imgRef), undefined);

    const restoredState = await storagePersistence.importBackup('selfcare_hero', portableJson);
    const restoredImgRef = restoredState.nodes[0].e;
    const restoredAudRef = restoredState.advancedReminders?.[0].customAudioUrl;

    assert.ok(restoredImgRef.startsWith('media://img_'));
    assert.ok(restoredAudRef?.startsWith('media://aud_'));
    assert.match((await resolveMediaUri(restoredImgRef)) || '', /^data:image\/png/);
    assert.match((await resolveMediaUri(restoredAudRef)) || '', /^data:audio\/wav/);
  });

  it('4. restoreBundledMediaAssets safely skips corrupt/non-media payloads and createExportPayloadWithMedia embeds assets', async () => {
    await clearAllMediaAssets();
    const imgRef = await saveMediaAsset(
      'data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=',
      'dot.png',
      'img'
    );
    const state = SeedData.createInitialState();
    state.nodes[0] = { ...state.nodes[0], e: imgRef };

    const payload = await createExportPayloadWithMedia(state, 'canonical');
    assert.ok(payload.mediaAssets && payload.mediaAssets[imgRef]);

    const res = await restoreBundledMediaAssets(state, {
      bad_key: {
        id: 'not_a_media_ref',
        dataUri: 'javascript:alert(1)',
        fileName: 'xss.txt',
        mimeType: 'text/plain',
        createdAt: 1,
      },
      [imgRef]: payload.mediaAssets[imgRef],
    });
    assert.equal(res.restoredCount, 1);
    assert.equal(res.skippedCount, 1);

    const remapped = remapMediaRefsInState({ nested: { icon: 'media://img_old' } }, {
      'media://img_old': 'media://img_new',
    });
    assert.equal(remapped.nested.icon, 'media://img_new');
  });
});

describe('Track 2 & Track 3: Phone-First UI Invariants, Calm Motion & Agenda Links', () => {
  it('5. Core phone & shell components contain zero animate-pulse or animate-bounce slop', () => {
    const files = [
      'src/screens/TodayScreen.tsx',
      'src/components/HeaderBar.tsx',
      'src/components/timeblocking/BetaTimeBlockAgenda.tsx',
      'src/components/recall/BetaFeynmanLoop.tsx',
      'src/components/systems/TodaysSystemCard.tsx',
      'src/App.tsx',
    ];
    for (const file of files) {
      const src = readSrc(file);
      assert.equal(/animate-pulse|animate-bounce/.test(src), false, `${file} must not contain animate-pulse or animate-bounce`);
    }
  });

  it('6. TodayScreen uses progressive disclosure ("More for today") and has no duplicate Daily Wisdom card', () => {
    const todaySrc = readSrc('src/screens/TodayScreen.tsx');
    assert.ok(todaySrc.includes('showMoreToday'), 'TodayScreen should manage showMoreToday progressive disclosure');
    assert.ok(todaySrc.includes('More for today'), 'TodayScreen should offer a clear More for today disclosure trigger');
    assert.equal(todaySrc.includes('Daily Wisdom & Recall'), false, 'Duplicate Section 7 Daily Wisdom & Recall card must be removed');
    assert.equal(/id:\s*['"]block_sample_/.test(todaySrc), false, 'TodayScreen must not invent sample time blocks');
    assert.equal(/id:\s*['"]rem_sample/.test(todaySrc), false, 'TodayScreen must not invent sample reminders');
  });

  it('7. Phone Header, Settings Import, and BetaTimeBlockAgenda enforce >=44px tap targets and bottom sheets', () => {
    const headerSrc = readSrc('src/components/HeaderBar.tsx');
    const agendaSrc = readSrc('src/components/timeblocking/BetaTimeBlockAgenda.tsx');
    const settingsSrc = readSrc('src/screens/SettingsScreen.tsx');
    const feynmanSrc = readSrc('src/components/recall/BetaFeynmanLoop.tsx');

    assert.ok(/min-w-\[44px\] min-h-\[44px\]/.test(headerSrc), 'HeaderBar buttons must have >=44px touch targets');
    assert.ok(/items-end sm:items-center/.test(agendaSrc), 'Agenda modal should open as a phone bottom-sheet');
    assert.ok(/items-end sm:items-center/.test(settingsSrc), 'Settings JSON import modal should open as a phone bottom-sheet');
    assert.ok(agendaSrc.includes('dayStripDates'), 'Agenda should provide a 7-day phone day scroller');
    assert.ok(agendaSrc.includes('lastDeletedBlock'), 'Agenda should support one-tap Undo Delete');
    assert.ok(agendaSrc.includes('editingBlock'), 'Agenda should support editing scheduled blocks');
    assert.ok(agendaSrc.includes('linkedSystemId') && agendaSrc.includes('linkedReminderId'), 'Agenda should support optional System and read-only Cue linking');
    assert.ok(/min-h-\[44px\]/.test(feynmanSrc), 'BetaFeynmanLoop action buttons must preserve >=44px touch targets');
  });

  it('8. Agenda blocks with linkedSystemId and read-only linkedReminderId group cleanly without mutating alarms', () => {
    const today = DateUtils.todayStr();
    const state: AppState = SeedData.createInitialState();
    state.systems = [
      normalizeLifeSystem({
        id: 'sys_focus',
        name: 'Morning Deep Craft',
        minimum: { level: 'minimum', title: 'Write 1 paragraph', kind: 'check' },
      }),
    ];
    state.advancedReminders = [
      {
        id: 'rem_readonly_cue',
        linkedEntityId: 'sys_focus',
        linkedEntityType: 'habit',
        title: 'Desk Bell',
        scheduledTime: Date.now() + 3600_000,
        alertLevel: 'normal',
        soundPreset: 'zen_bell',
        vibrationPattern: 'pulse',
        snoozeCount: 0,
        status: 'pending',
      },
    ];
    state.timeBlocks = [
      {
        id: 'tb_linked_1',
        title: 'Write intro section',
        category: 'deep-work',
        estimatedDurationMinutes: 25,
        scheduledTime: '09:00',
        plannedEndTime: '09:25',
        date: today,
        completed: false,
        completedAt: null,
        inTimeline: true,
        linkedSystemId: 'sys_focus',
        linkedReminderId: 'rem_readonly_cue',
      },
    ];

    const vm = buildTimeBlockAgendaViewModel(state, today, 540);
    assert.equal(vm.items.length, 1);
    assert.equal(vm.items[0].block.linkedSystemId, 'sys_focus');
    assert.equal(vm.items[0].block.linkedReminderId, 'rem_readonly_cue');
    assert.equal(vm.items[0].linkedLabel, 'System: Morning Deep Craft');
    assert.match(vm.items[0].linkedReminderLabel || '', /^Desk Bell/);
    assert.equal(state.advancedReminders.length, 1);
    assert.equal(state.advancedReminders[0].title, 'Desk Bell');
  });

  it('9. Resolves orphaned dead code, render-loop setState, fake 78% metrics, native confirm(), and stray alarm buttons', () => {
    // 1. Orphaned duplicate BetaAgendaView.tsx must not exist
    assert.equal(
      fs.existsSync(path.join(ROOT, 'src/components/timeblocking/BetaAgendaView.tsx')),
      false,
      'Orphaned BetaAgendaView.tsx must remain deleted'
    );

    // 2. VirtualizedOrbitalCanvas must not call setRenderedCount / useState inside renderCanvas and must not animate-pulse
    const orbitalSrc = readSrc('src/components/pillars/VirtualizedOrbitalCanvas.tsx');
    assert.equal(orbitalSrc.includes('setRenderedCount'), false, 'VirtualizedOrbitalCanvas must not call setState in renderCanvas');
    assert.equal(/animate-pulse|animate-bounce/.test(orbitalSrc), false, 'VirtualizedOrbitalCanvas must avoid animate-pulse');

    // 3. ThingsILearnedView must not render stray Test Alarm Pop-Up button
    const learnedSrc = readSrc('src/components/knowledge/ThingsILearnedView.tsx');
    assert.equal(learnedSrc.includes('Test Alarm Pop-Up'), false, 'ThingsILearnedView must not render Test Alarm Pop-Up');
    assert.equal(learnedSrc.includes('triggerAlarmPreview'), false, 'ThingsILearnedView must not invoke triggerAlarmPreview');

    // 4. GrowthScreen must not contain hardcoded 78% Equilibrium score or native confirm()
    const growthSrc = readSrc('src/screens/GrowthScreen.tsx');
    assert.equal(growthSrc.includes('78%'), false, 'GrowthScreen must not hardcode fake 78% score');
    assert.equal(/\bconfirm\s*\(/.test(growthSrc), false, 'GrowthScreen must not use browser window.confirm()');

    // 5. TimeBlockingView & GoogleCalendarTimeGrid & GlobalMindMapTree must not use animate-ping / animate-pulse
    for (const file of [
      'src/components/timeblocking/TimeBlockingView.tsx',
      'src/components/timeblocking/GoogleCalendarTimeGrid.tsx',
      'src/components/pillars/GlobalMindMapTree.tsx',
    ]) {
      const src = readSrc(file);
      assert.equal(/animate-pulse|animate-ping|animate-bounce/.test(src), false, `${file} must not use animate-pulse/ping/bounce`);
    }

    // 6. TodayScreen renders stateHeadline, Empty State Hero when no system exists, and Layer 3 links
    const todaySrc = readSrc('src/screens/TodayScreen.tsx');
    assert.ok(todaySrc.includes('todayLayers.stateHeadline'), 'TodayScreen must render todayLayers.stateHeadline');
    assert.ok(todaySrc.includes('Set up first system'), 'TodayScreen must render Empty State CTA when no system is active');
    assert.ok(
      todaySrc.includes("setActiveTab('systems')") &&
      todaySrc.includes("setActiveTab('timeblocking')") &&
      todaySrc.includes("setActiveTab('learn')") &&
      todaySrc.includes("setActiveTab('mindmap')"),
      'TodayScreen Quick Access must link all 4 Layer 3 destinations (Systems, Time Block, Recall, Mind Map)'
    );
  });

  it('10. Time Blocking overhaul enforces 3-tab Now/Plan/Review clarity, real Focus elapsedMinutes saving, and zero Test Alarm slop', () => {
    const tbSrc = readSrc('src/components/timeblocking/TimeBlockingView.tsx');
    const gridSrc = readSrc('src/components/timeblocking/GoogleCalendarTimeGrid.tsx');
    const focusSrc = readSrc('src/components/timeblocking/FocusSessionModal.tsx');

    for (const tab of ["'now'", "'plan'", "'review'"]) {
      assert.ok(tbSrc.includes(tab), `TimeBlockingView must expose the ${tab} tab`);
    }
    assert.ok(tbSrc.includes('Day Summary') && tbSrc.includes('Week & 28-Day Patterns'), 'TimeBlockingView Review tab must consolidate Day Summary and Week & 28-Day Patterns');
    assert.ok(tbSrc.includes('Log past time'), 'TimeBlockingView must expose Log past time entry point');
    assert.equal(/phone-stream|phone-stack|handleTestAlarm|onTestAlarm/.test(tbSrc), false, 'TimeBlockingView must not contain redundant stream/stack or Test Alarm handlers');
    assert.equal(/Test Alarm|onTestAlarm/.test(gridSrc), false, 'GoogleCalendarTimeGrid must not contain Test Alarm button');
    assert.equal(/animate-pulse|animate-bounce/.test(focusSrc), false, 'FocusSessionModal must not contain decorative pulse slop');
    assert.ok(tbSrc.includes('elapsedMinutes'), 'TimeBlockingView handleFocusComplete must persist actual elapsedMinutes');
    assert.ok(focusSrc.includes('loggedMinutesInput'), 'FocusSessionModal must expose editable actual elapsed minutes on finish');
  });
});
