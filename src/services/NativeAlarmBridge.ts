import { registerPlugin, Capacitor } from '@capacitor/core';

export interface AlarmSchedulerPlugin {
  scheduleExactAlarm(options: {
    blockId: string;
    triggerTime: number;
    title: string;
  }): Promise<{ success: boolean; blockId?: string; triggerTime?: number }>;

  cancelAlarm(options: {
    blockId: string;
  }): Promise<{ success: boolean }>;

  checkPermissions(): Promise<{
    canScheduleExactAlarms: boolean;
    sdkVersion: number;
  }>;

  openAlarmSettings(): Promise<{
    opened: boolean;
  }>;
}

export const NativeAlarmBridge = registerPlugin<AlarmSchedulerPlugin>('AlarmScheduler');

// In-memory web fallback map for dev / browser preview
const webScheduledAlarms = new Map<string, { triggerTime: number; title: string; timerId?: any }>();

/**
 * Check if the native alarm bridge is available and exact alarms are permitted.
 * Returns true if running natively and exact alarms are permitted, or false on web.
 */
export const isNativeAlarmAvailable = async (): Promise<boolean> => {
  if (!Capacitor.isNativePlatform()) {
    return false;
  }
  try {
    const result = await NativeAlarmBridge.checkPermissions();
    return !!result.canScheduleExactAlarms;
  } catch (error) {
    console.warn('[NativeAlarmBridge] Native alarm bridge not available:', error);
    return false;
  }
};

/**
 * Query detailed alarm permissions from the native plugin.
 */
export const checkAlarmPermissions = async (): Promise<{
  canScheduleExactAlarms: boolean;
  sdkVersion: number;
  isNative: boolean;
}> => {
  if (!Capacitor.isNativePlatform()) {
    return {
      canScheduleExactAlarms: true,
      sdkVersion: 0,
      isNative: false
    };
  }
  try {
    const result = await NativeAlarmBridge.checkPermissions();
    return {
      canScheduleExactAlarms: !!result.canScheduleExactAlarms,
      sdkVersion: result.sdkVersion || 0,
      isNative: true
    };
  } catch (error) {
    console.warn('[NativeAlarmBridge] checkPermissions failed:', error);
    return {
      canScheduleExactAlarms: false,
      sdkVersion: 0,
      isNative: true
    };
  }
};

/**
 * Open Android system settings for exact alarm permission or app details.
 */
export const openAlarmSettings = async (): Promise<boolean> => {
  if (!Capacitor.isNativePlatform()) {
    console.log('[NativeAlarmBridge Web Fallback] openAlarmSettings invoked on web platform');
    if (typeof Notification !== 'undefined' && Notification.requestPermission) {
      await Notification.requestPermission();
    }
    return true;
  }
  try {
    const result = await NativeAlarmBridge.openAlarmSettings();
    return !!result.opened;
  } catch (error) {
    console.error('[NativeAlarmBridge] openAlarmSettings failed:', error);
    return false;
  }
};

/**
 * Schedules an exact native hard alarm (or in-memory emulation on web).
 * If the scheduled trigger time is in the past, it rolls to tomorrow at the same time.
 */
export const scheduleHardAlarm = async (
  blockIdOrOptions: string | { blockId: string; triggerTime: number; title: string },
  triggerTimeParam?: number,
  titleParam?: string
): Promise<boolean> => {
  let blockId: string;
  let triggerTime: number;
  let title: string;

  if (typeof blockIdOrOptions === 'object' && blockIdOrOptions !== null) {
    blockId = blockIdOrOptions.blockId;
    triggerTime = blockIdOrOptions.triggerTime;
    title = blockIdOrOptions.title || 'BloomQuest Hard Alarm';
  } else {
    blockId = blockIdOrOptions;
    triggerTime = triggerTimeParam !== undefined ? triggerTimeParam : 0;
    title = titleParam || 'BloomQuest Hard Alarm';
  }

  if (!blockId || !triggerTime) {
    console.warn('[NativeAlarmBridge] Missing blockId or triggerTime for alarm');
    return false;
  }

  let resolvedTriggerTime = triggerTime;
  if (resolvedTriggerTime <= Date.now()) {
    resolvedTriggerTime += 24 * 60 * 60 * 1000;
  }

  if (!Capacitor.isNativePlatform()) {
    console.log(
      `[NativeAlarmBridge Web Fallback] Scheduled alarm for "${title}" (${blockId}) at ${new Date(
        resolvedTriggerTime
      ).toLocaleString()}`
    );
    const existing = webScheduledAlarms.get(blockId);
    if (existing?.timerId) {
      clearTimeout(existing.timerId);
    }
    webScheduledAlarms.set(blockId, {
      triggerTime: resolvedTriggerTime,
      title
    });
    return true;
  }

  try {
    const result = await NativeAlarmBridge.scheduleExactAlarm({
      blockId,
      triggerTime: resolvedTriggerTime,
      title: title || 'Time Block Hard Alarm'
    });
    return !!result.success;
  } catch (error) {
    console.error('[NativeAlarmBridge] Failed to schedule hard alarm:', error);
    return false;
  }
};

/**
 * Cancels a previously scheduled hard alarm.
 */
export const cancelHardAlarm = async (blockId: string): Promise<boolean> => {
  if (!blockId) return false;

  if (!Capacitor.isNativePlatform()) {
    console.log(`[NativeAlarmBridge Web Fallback] Cancelled alarm for ${blockId}`);
    const existing = webScheduledAlarms.get(blockId);
    if (existing?.timerId) {
      clearTimeout(existing.timerId);
    }
    webScheduledAlarms.delete(blockId);
    return true;
  }

  try {
    const result = await NativeAlarmBridge.cancelAlarm({ blockId });
    return !!result.success;
  } catch (error) {
    console.error('[NativeAlarmBridge] Failed to cancel hard alarm:', error);
    return false;
  }
};

/**
 * Helper to calculate trigger epoch ms from a time string e.g. "14:30" or Date string "YYYY-MM-DD"
 */
export const computeAlarmTriggerTime = (timeStr: string, dateStr?: string): number => {
  const [hours, minutes] = timeStr.split(':').map(Number);
  let target: Date;
  if (dateStr && /^\d{4}-\d{2}-\d{2}$/.test(dateStr)) {
    const [year, month, day] = dateStr.split('-').map(Number);
    target = new Date(year, (month || 1) - 1, day || 1);
  } else {
    target = dateStr ? new Date(dateStr) : new Date();
  }
  target.setHours(hours || 0, minutes || 0, 0, 0);

  let triggerTime = target.getTime();
  if (triggerTime <= Date.now() && !dateStr) {
    target.setDate(target.getDate() + 1);
    triggerTime = target.getTime();
  }
  return triggerTime;
};
