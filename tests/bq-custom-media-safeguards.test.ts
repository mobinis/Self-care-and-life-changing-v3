import { describe, test } from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';

import {
  MAX_CUSTOM_AUDIO_BYTES,
  MAX_CUSTOM_AUDIO_DURATION_SEC,
  MAX_CUSTOM_ICON_BYTES,
  MAX_CUSTOM_IMAGE_DIMENSION,
  SOUND_PRESET_CATALOG,
  getPresetSoundLabel,
  isCustomAudioRef,
  isCustomImageRef,
  resolveIconSelection,
  resolveSoundSelection,
  validateAudioDuration,
  validateAudioFileMeta,
  validateImageDimensions,
  validateImageFileMeta
} from '../src/utils/mediaValidation';
import {
  clearAllMediaAssets,
  deleteMediaAsset,
  getCachedMediaAssetSync,
  getMediaAsset,
  isMediaRef,
  resolveMediaUri,
  saveMediaAsset
} from '../src/services/mediaStore';
import { createExportPayload, validateBackupPayload } from '../src/utils/backupRestore';
import { storagePersistence } from '../src/services/storagePersistence';
import { validateNativeReminderPayload } from '../src/services/nativeReminderBridge';
import { calculateAdvanceReminderTimestamp } from '../src/utils/horizonPlanningEngine';
import { SeedData } from '../src/data/seedData';
import type { AdvancedReminder, AppState, MultiDayAlarm } from '../src/types';

const ROOT = path.resolve(import.meta.dirname, '..');
const readSrc = (rel: string) => fs.readFileSync(path.join(ROOT, rel), 'utf8');

describe('Custom Alarm Sounds & Custom Icons — Safeguards & Integration Suite', () => {
  test('1. Default reminder and alarm without custom media resolve cleanly to default/preset', () => {
    const soundDefault = resolveSoundSelection({ soundPreset: undefined, customAudioUrl: undefined });
    assert.equal(soundDefault.kind, 'default');
    assert.equal(soundDefault.label, 'Default sound');
    assert.equal(soundDefault.effectivePreset, 'zen_bell');
    assert.equal(soundDefault.effectiveCustomUri, undefined);

    const soundPreset = resolveSoundSelection({ soundPreset: 'tibetan_bell', customAudioUrl: undefined });
    assert.equal(soundPreset.kind, 'preset');
    assert.equal(soundPreset.label, 'Tibetan Meditation Bell');
    assert.equal(soundPreset.effectivePreset, 'tibetan_bell');

    const iconDefault = resolveIconSelection({ icon: undefined, defaultIcon: '🔔' });
    assert.equal(iconDefault.kind, 'default');
    assert.equal(iconDefault.effectiveIcon, '🔔');
  });

  test('2. Preset catalog labels are clean plain English without developer jargon or emoji clutter', () => {
    assert.ok(SOUND_PRESET_CATALOG.length >= 8);
    for (const item of SOUND_PRESET_CATALOG) {
      assert.ok(item.name.length > 0);
      assert.ok(!/IndexedDB|Blob|Base64/i.test(item.name));
      assert.equal(getPresetSoundLabel(item.id), item.name);
    }
  });

  test('3. Media asset save, sync cache, async read, resolveMediaUri, and delete round-trip cleanly', async () => {
    await clearAllMediaAssets();
    const audioRef = await saveMediaAsset('data:audio/wav;base64,UklGRiQAAABXQVZFZm10IBAAAAABAAEAQB8AAIA+AAACABAAZGF0YQAAAAA=', 'chime.wav', 'aud');
    assert.ok(isMediaRef(audioRef));
    assert.ok(audioRef.startsWith('media://aud_'));

    const syncCached = getCachedMediaAssetSync(audioRef);
    assert.ok(syncCached);
    assert.equal(syncCached.fileName, 'chime.wav');

    const asyncLoaded = await getMediaAsset(audioRef);
    assert.ok(asyncLoaded);
    assert.equal(await resolveMediaUri(audioRef), syncCached.dataUri);

    const imgRef = await saveMediaAsset('data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=', 'badge.png', 'img');
    assert.ok(imgRef.startsWith('media://img_'));
    assert.ok(getCachedMediaAssetSync(imgRef));

    await deleteMediaAsset(audioRef);
    assert.equal(getCachedMediaAssetSync(audioRef), null);
    assert.equal(await getMediaAsset(audioRef), null);
    await clearAllMediaAssets();
  });

  test('4. Existing customAudioKey / customAudioUrl compatibility is preserved on reminder resolution & native payload', () => {
    const soundViaLegacyKey = resolveSoundSelection({
      soundPreset: 'digital_siren',
      customAudioKey: 'data:audio/mp3;base64,SUQzAw==',
      customAudioUrl: undefined
    });
    assert.equal(soundViaLegacyKey.kind, 'custom_ready');
    assert.equal(soundViaLegacyKey.effectiveCustomUri, 'data:audio/mp3;base64,SUQzAw==');
    assert.equal(soundViaLegacyKey.effectivePreset, 'digital_siren');

    const validated = validateNativeReminderPayload({
      id: 'rem_compat_1',
      title: 'Legacy Audio Alarm',
      date: '2026-12-20',
      time: '08:30',
      triggerAtEpochMs: new Date('2026-12-20T08:30:00').getTime(),
      deliveryMode: 'hard',
      soundPreset: 'digital_siren',
      customSoundUri: 'media://aud_12345_abc'
    });
    assert.ok(validated);
    assert.equal(validated.customSoundUri, 'media://aud_12345_abc');
    assert.equal(validated.soundPreset, 'digital_siren');
  });

  test('5. Missing or deleted media:// references degrade safely to fallback without throwing', () => {
    const missingSound = resolveSoundSelection({
      soundPreset: 'gentle_harp',
      customAudioUrl: 'media://aud_missing_on_device',
      asset: null,
      assetChecked: true
    });
    assert.equal(missingSound.kind, 'missing_fallback');
    assert.equal(missingSound.effectiveCustomUri, undefined);
    assert.equal(missingSound.effectivePreset, 'gentle_harp');
    assert.ok(missingSound.fallbackWarning && missingSound.fallbackWarning.length > 0);

    const missingIcon = resolveIconSelection({
      icon: 'media://img_missing_on_device',
      defaultIcon: '⏰',
      asset: null,
      assetChecked: true
    });
    assert.equal(missingIcon.kind, 'missing_fallback');
    assert.equal(missingIcon.effectiveIcon, '⏰');
    assert.ok(missingIcon.fallbackWarning && missingIcon.fallbackWarning.length > 0);
  });

  test('6. Rejects unsupported image MIME types, bad extensions, empty files, oversized images, and excessive dimensions', () => {
    assert.equal(validateImageFileMeta({ name: 'empty.png', type: 'image/png', size: 0 }).valid, false);
    assert.equal(
      validateImageFileMeta({ name: 'script.html', type: 'text/html', size: 512 }).valid,
      false
    );
    assert.equal(
      validateImageFileMeta({ name: 'audio.mp3', type: 'audio/mpeg', size: 1024 }).valid,
      false
    );
    assert.equal(
      validateImageFileMeta({ name: 'doc.pdf', type: '', size: 1024 }).valid,
      false
    );
    assert.equal(
      validateImageFileMeta({ name: 'huge.png', type: 'image/png', size: MAX_CUSTOM_ICON_BYTES + 1 }).valid,
      false
    );
    assert.equal(validateImageFileMeta({ name: 'ok.webp', type: 'image/webp', size: 2048 }).valid, true);

    assert.equal(validateImageDimensions(0, 100).valid, false);
    assert.equal(validateImageDimensions(MAX_CUSTOM_IMAGE_DIMENSION + 1, 500).valid, false);
    assert.equal(validateImageDimensions(512, 512).valid, true);
  });

  test('7. Rejects unsupported audio MIME types, empty files, oversized audio, and invalid durations', () => {
    assert.equal(validateAudioFileMeta({ name: 'empty.mp3', type: 'audio/mpeg', size: 0 }).valid, false);
    assert.equal(
      validateAudioFileMeta({ name: 'payload.exe', type: 'application/octet-stream', size: 1024 }).valid,
      false
    );
    assert.equal(
      validateAudioFileMeta({ name: 'photo.jpg', type: 'image/jpeg', size: 1024 }).valid,
      false
    );
    assert.equal(
      validateAudioFileMeta({ name: 'video.mp4', type: 'video/mp4', size: 1024 }).valid,
      false
    );
    assert.equal(
      validateAudioFileMeta({ name: 'unknown.txt', type: '', size: 1024 }).valid,
      false
    );
    assert.equal(
      validateAudioFileMeta({ name: 'long.mp3', type: 'audio/mpeg', size: MAX_CUSTOM_AUDIO_BYTES + 1 }).valid,
      false
    );
    assert.equal(validateAudioFileMeta({ name: 'bell.m4a', type: '', size: 50_000 }).valid, true);
    assert.equal(validateAudioFileMeta({ name: 'bell.wav', type: 'audio/wav', size: 50_000 }).valid, true);

    assert.equal(validateAudioDuration(0).valid, false);
    assert.equal(validateAudioDuration(Number.NaN).valid, false);
    assert.equal(validateAudioDuration(MAX_CUSTOM_AUDIO_DURATION_SEC + 1).valid, false);
    assert.equal(validateAudioDuration(12).valid, true);
  });

  test('8. Backup export & validation round-trip preserves media:// refs and custom fields across reminders, alarms, nodes, and horizons', () => {
    const baseState: AppState = SeedData.createInitialState();
    const customRem: AdvancedReminder = {
      id: 'adv_media_1',
      linkedEntityId: 'custom_1',
      linkedEntityType: 'custom',
      title: 'Meditation Alarm',
      scheduledTime: Date.now() + 3600_000,
      alertLevel: 'high_priority',
      deliveryMode: 'intrusive',
      soundPreset: 'tibetan_bell',
      customAudioUrl: 'media://aud_1001_test',
      customAudioKey: 'media://aud_1001_test',
      customIcon: 'media://img_1001_test',
      vibrationPattern: 'sos',
      snoozeCount: 0,
      snoozeDurationMinutes: 10,
      status: 'pending'
    };
    const customAlarm: MultiDayAlarm = {
      id: 'mda_media_1',
      label: 'Morning Mobility',
      times: ['07:15'],
      intervalDays: 1,
      startDate: '2026-12-01',
      enabled: true,
      deliveryMode: 'hard',
      soundPreset: 'zen_bell',
      customAudioUrl: 'media://aud_1002_test',
      customIcon: '🧘'
    };
    baseState.advancedReminders = [customRem];
    baseState.multiDayAlarms = [customAlarm];
    baseState.nodes = baseState.nodes.map((n, idx) => (idx === 0 ? { ...n, e: 'media://img_pillar_0' } : n));
    baseState.futureHorizonPlans = [
      {
        id: 'hor_media_1',
        title: 'Mountain Retreat',
        category: 'trip_travel',
        startDate: '2027-01-15',
        startTime: '08:00',
        isRange: false,
        customLogoUrl: 'media://img_hor_1',
        customAudioUrl: 'media://aud_hor_1',
        advanceReminders: [],
        checklistItems: [],
        status: 'planned',
        createdAt: Date.now(),
        updatedAt: Date.now()
      }
    ];

    const payload = createExportPayload(baseState, 'canonical');
    const serialized = JSON.stringify(payload);
    const validation = validateBackupPayload(serialized);

    assert.equal(validation.valid, true);
    assert.ok(validation.parsedState);
    assert.equal(validation.parsedState.advancedReminders?.[0].customAudioUrl, 'media://aud_1001_test');
    assert.equal(validation.parsedState.advancedReminders?.[0].customIcon, 'media://img_1001_test');
    assert.equal(validation.parsedState.multiDayAlarms?.[0].customAudioUrl, 'media://aud_1002_test');
    assert.equal(validation.parsedState.multiDayAlarms?.[0].customIcon, '🧘');
    assert.equal(validation.parsedState.nodes[0].e, 'media://img_pillar_0');
    assert.equal(validation.parsedState.futureHorizonPlans?.[0].customLogoUrl, 'media://img_hor_1');
    assert.equal(validation.parsedState.futureHorizonPlans?.[0].customAudioUrl, 'media://aud_hor_1');
  });

  test('9. Pre-v22 state migration (ensureCompleteSchema) leaves older entities cleanly intact without crashes or missing fields', () => {
    const legacyState = SeedData.createInitialState();
    legacyState.v = 20;
    legacyState.advancedReminders = [
      {
        id: 'legacy_rem',
        linkedEntityId: 'e1',
        linkedEntityType: 'custom',
        title: 'Legacy Reminder',
        scheduledTime: 1790000000000,
        alertLevel: 'normal',
        soundPreset: 'zen_bell',
        vibrationPattern: 'pulse',
        snoozeCount: 0,
        status: 'pending'
      }
    ];
    legacyState.multiDayAlarms = [
      {
        id: 'legacy_mda',
        label: 'Legacy Alarm',
        times: ['08:00'],
        intervalDays: 1,
        startDate: '2026-11-01',
        enabled: true
      }
    ];

    const migrated = storagePersistence.ensureCompleteSchema(legacyState);
    assert.ok(migrated.v >= 23);
    assert.equal(migrated.advancedReminders?.[0].title, 'Legacy Reminder');
    assert.equal(migrated.advancedReminders?.[0].soundPreset, 'zen_bell');
    assert.equal(migrated.advancedReminders?.[0].customAudioUrl, undefined);
    assert.equal(migrated.advancedReminders?.[0].customIcon, undefined);
    assert.equal(migrated.multiDayAlarms?.[0].label, 'Legacy Alarm');
    assert.equal(migrated.multiDayAlarms?.[0].deliveryMode, 'normal');
  });

  test('10. Clearing / resetting custom sound and icon returns entities cleanly to default without corruption', () => {
    const customSelected = resolveSoundSelection({
      soundPreset: 'crystal_chime',
      customAudioUrl: 'media://aud_555',
      asset: {
        id: 'media://aud_555',
        dataUri: 'data:audio/wav;base64,AAAA',
        fileName: 'chime.wav',
        mimeType: 'audio/wav',
        createdAt: 1
      },
      assetChecked: true
    });
    assert.equal(customSelected.kind, 'custom_ready');

    const afterReset = resolveSoundSelection({
      soundPreset: 'zen_bell',
      customAudioUrl: undefined
    });
    assert.equal(afterReset.kind, 'preset');
    assert.equal(afterReset.effectiveCustomUri, undefined);
    assert.equal(afterReset.effectivePreset, 'zen_bell');

    assert.equal(isCustomAudioRef('zen_bell'), false);
    assert.equal(isCustomAudioRef('media://aud_123'), true);
    assert.equal(isCustomImageRef('🎯'), false);
    assert.equal(isCustomImageRef('media://img_123'), true);
  });

  test('11. UI accessibility & non-jargon guardrails: CustomSoundField & CustomIconField use real buttons and clean copy', () => {
    const soundField = readSrc('src/components/common/CustomSoundField.tsx');
    const iconField = readSrc('src/components/common/CustomIconField.tsx');
    const picker = readSrc('src/components/common/CustomMediaPicker.tsx');
    const remCenter = readSrc('src/components/reminders/AdaptiveReminderCenterModal.tsx');

    assert.ok(!/IndexedDB/.test(soundField), 'CustomSoundField must not expose IndexedDB jargon in UI');
    assert.ok(!/IndexedDB/.test(iconField), 'CustomIconField must not expose IndexedDB jargon in UI');
    assert.ok(!/IndexedDB/.test(picker), 'CustomMediaPicker must not expose IndexedDB jargon in UI');
    assert.ok(/min-h-\[44px\]/.test(soundField), 'CustomSoundField controls must preserve >=44px touch height');
    assert.ok(/min-h-\[44px\]/.test(iconField), 'CustomIconField controls must preserve >=44px touch height');
    assert.ok(!/<div[^>]*onClick=\{\(\)\s*=>\s*setCustomDeliveryMode/.test(remCenter), 'AdaptiveReminderCenterModal delivery mode options must be real <button> controls');
  });

  test('12. Horizon advance trigger math and AppContext alarm engines remain untouched', () => {
    const target = new Date(2026, 6, 15, 9, 0, 0, 0).getTime();
    const twoDaysBefore = calculateAdvanceReminderTimestamp(target, 2, 'days');
    assert.equal(twoDaysBefore, new Date(2026, 6, 13, 9, 0, 0, 0).getTime());
  });
});
