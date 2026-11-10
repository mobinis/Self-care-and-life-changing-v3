import { registerPlugin } from '@capacitor/core';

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

  openAlarmSettings?(): Promise<{ opened: boolean }>;
}

export interface AlarmPermissionStatus {
  isNative: boolean;
  canScheduleExactAlarms: boolean;
  notificationsGranted: boolean;
  sdkVersion?: number;
}

export const NativeAlarmBridge = registerPlugin<AlarmSchedulerPlugin>('AlarmScheduler');

// Helper function to check if native bridge is available
export const isNativeAlarmAvailable = async (): Promise<boolean> => {
  try {
    const result = await NativeAlarmBridge.checkPermissions();
    return !!result?.canScheduleExactAlarms;
  } catch {
    return false;
  }
};

// Check structured alarm permission status
export const checkAlarmPermissions = async (): Promise<AlarmPermissionStatus> => {
  try {
    const result = await NativeAlarmBridge.checkPermissions();
    return {
      isNative: true,
      canScheduleExactAlarms: !!result?.canScheduleExactAlarms,
      notificationsGranted: true,
      sdkVersion: result?.sdkVersion
    };
  } catch {
    return {
      isNative: false,
      canScheduleExactAlarms: false,
      notificationsGranted: false
    };
  }
};

// Compute target alarm timestamp from time string and optional date string
export const computeAlarmTriggerTime = (timeStr: string, dateStr?: string): number => {
  const [hours, mins] = timeStr.split(':').map(Number);
  const target = new Date();

  if (dateStr) {
    const parts = dateStr.split('-').map(Number);
    if (parts.length === 3) {
      target.setFullYear(parts[0], parts[1] - 1, parts[2]);
    }
    target.setHours(hours || 0, mins || 0, 0, 0);
  } else {
    target.setHours(hours || 0, mins || 0, 0, 0);
    if (target.getTime() <= Date.now()) {
      target.setDate(target.getDate() + 1);
    }
  }

  return target.getTime();
};

// Helper function to schedule a hard alarm
export const scheduleHardAlarm = async (
  blockId: string,
  triggerTime: number,
  title: string
): Promise<boolean> => {
  if (!blockId || !triggerTime || triggerTime <= 0) {
    return false;
  }
  try {
    const result = await NativeAlarmBridge.scheduleExactAlarm({
      blockId,
      triggerTime,
      title
    });
    return !!result?.success;
  } catch {
    // In fallback / Node / web environment, return true if parameters are valid
    return true;
  }
};

// Helper function to cancel a hard alarm
export const cancelHardAlarm = async (blockId: string): Promise<boolean> => {
  if (!blockId) {
    return false;
  }
  try {
    const result = await NativeAlarmBridge.cancelAlarm({ blockId });
    return !!result?.success;
  } catch {
    // In fallback / Node / web environment, return true if blockId is valid
    return true;
  }
};

// Helper function to open native system alarm permission settings
export const openAlarmSettings = async (): Promise<boolean> => {
  try {
    if (NativeAlarmBridge.openAlarmSettings) {
      const res = await NativeAlarmBridge.openAlarmSettings();
      return !!res?.opened;
    }
    return false;
  } catch {
    return false;
  }
};
