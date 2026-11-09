/**
 * BloomQuest Native Reminder Bridge Service
 * Safely bridges the React web interface to the Android-native AlarmManager and HardAlarmActivity.
 * When running in standard web browser / AI Studio preview, provides transparent fallback with Web Audio & Notifications.
 */

export interface NativePermissionStatus {
  isNative: boolean;
  exactAlarmAllowed: boolean;
  notificationsAllowed: boolean;
  fullScreenIntentAllowed: boolean;
}

export interface NativeReminderPayload {
  id: string;
  title: string;
  time: string; // "HH:mm"
  deliveryMode: 'normal' | 'hard';
  days?: number[]; // [0=Sun..6=Sat]
  type?: string;
  enabled?: boolean;
}

declare global {
  interface Window {
    BloomQuestNative?: {
      postMessage: (jsonStr: string) => string;
      getPermissionStatus: () => string;
    };
    BloomQuestNativeBridge?: {
      postMessage: (jsonStr: string) => void;
    };
  }
}

class NativeReminderBridgeService {
  /**
   * Returns true if running within BloomQuest's Android WebView container.
   */
  isNative(): boolean {
    return typeof window !== 'undefined' && (!!window.BloomQuestNative || !!window.BloomQuestNativeBridge);
  }

  /**
   * Query Android runtime permissions for exact alarm, notifications, and full-screen intent.
   */
  async getPermissions(): Promise<NativePermissionStatus> {
    if (!this.isNative()) {
      const browserNotification = typeof Notification !== 'undefined' && Notification.permission === 'granted';
      return {
        isNative: false,
        exactAlarmAllowed: true, // Browser timers emulate exact dispatch in preview
        notificationsAllowed: browserNotification,
        fullScreenIntentAllowed: true // Simulated via HighPriorityAlarmModal in preview
      };
    }

    try {
      if (window.BloomQuestNative?.getPermissionStatus) {
        const raw = window.BloomQuestNative.getPermissionStatus();
        const parsed = JSON.parse(raw);
        return {
          isNative: true,
          exactAlarmAllowed: !!parsed.exactAlarmAllowed,
          notificationsAllowed: !!parsed.notificationsAllowed,
          fullScreenIntentAllowed: !!parsed.fullScreenIntentAllowed
        };
      }
    } catch (e) {
      console.warn('[NativeReminderBridge] Failed to read permissions from native bridge:', e);
    }

    return {
      isNative: true,
      exactAlarmAllowed: false,
      notificationsAllowed: false,
      fullScreenIntentAllowed: false
    };
  }

  /**
   * Request Android exact alarm special app access in system settings.
   */
  async requestExactAlarmPermission(): Promise<void> {
    if (!this.isNative()) return;
    try {
      this.sendNativeCommand({ action: 'requestExactAlarmPermission' });
    } catch (e) {
      console.error('[NativeReminderBridge] requestExactAlarmPermission error:', e);
    }
  }

  /**
   * Request Android POST_NOTIFICATIONS runtime permission or open notification channel settings.
   */
  async requestNotificationPermission(): Promise<void> {
    if (!this.isNative()) {
      if (typeof Notification !== 'undefined' && Notification.requestPermission) {
        await Notification.requestPermission();
      }
      return;
    }
    try {
      this.sendNativeCommand({ action: 'requestNotificationPermission' });
    } catch (e) {
      console.error('[NativeReminderBridge] requestNotificationPermission error:', e);
    }
  }

  /**
   * Schedule a single reminder or hard alarm natively with AlarmManager.
   */
  async scheduleReminder(payload: NativeReminderPayload): Promise<boolean> {
    if (!this.isNative()) return true;
    try {
      const resp = this.sendNativeCommand({
        action: 'scheduleReminder',
        reminder: payload
      });
      return resp?.status === 'scheduled';
    } catch (e) {
      console.error('[NativeReminderBridge] scheduleReminder error:', e);
      return false;
    }
  }

  /**
   * Cancel a scheduled native reminder or alarm.
   */
  async cancelReminder(id: string): Promise<boolean> {
    if (!this.isNative()) return true;
    try {
      const resp = this.sendNativeCommand({
        action: 'cancelReminder',
        id
      });
      return resp?.status === 'cancelled';
    } catch (e) {
      console.error('[NativeReminderBridge] cancelReminder error:', e);
      return false;
    }
  }

  /**
   * Snooze a native reminder or hard alarm by N minutes.
   */
  async snoozeReminder(id: string, title: string, minutes: number, deliveryMode: 'normal' | 'hard' = 'normal'): Promise<boolean> {
    if (!this.isNative()) return true;
    try {
      const resp = this.sendNativeCommand({
        action: 'snoozeReminder',
        id,
        title,
        minutes,
        deliveryMode
      });
      return resp?.status === 'snoozed';
    } catch (e) {
      console.error('[NativeReminderBridge] snoozeReminder error:', e);
      return false;
    }
  }

  /**
   * Reconcile and synchronize all active reminders to Android native AlarmManager.
   */
  async syncAllReminders(reminders: NativeReminderPayload[]): Promise<boolean> {
    if (!this.isNative()) return true;
    try {
      const resp = this.sendNativeCommand({
        action: 'syncAllReminders',
        reminders
      });
      return resp?.status === 'synced';
    } catch (e) {
      console.error('[NativeReminderBridge] syncAllReminders error:', e);
      return false;
    }
  }

  /**
   * Subscribe to native alarm events (such as user pressing Complete or Snooze on HardAlarmActivity).
   */
  subscribeToNativeActions(callback: (event: { action: string; alertId: string }) => void): () => void {
    if (typeof window === 'undefined') return () => {};

    const handler = (e: Event) => {
      const customEvent = e as CustomEvent<{ action: string; alertId: string }>;
      if (customEvent.detail) {
        callback(customEvent.detail);
      }
    };

    window.addEventListener('bloomquest-native-alarm-action', handler);
    return () => window.removeEventListener('bloomquest-native-alarm-action', handler);
  }

  private sendNativeCommand(payload: Record<string, any>): any {
    const jsonStr = JSON.stringify(payload);

    if (window.BloomQuestNative?.postMessage) {
      const result = window.BloomQuestNative.postMessage(jsonStr);
      try {
        return JSON.parse(result);
      } catch {
        return { raw: result };
      }
    }

    if (window.BloomQuestNativeBridge?.postMessage) {
      window.BloomQuestNativeBridge.postMessage(jsonStr);
      return { status: 'posted' };
    }

    return null;
  }
}

export const nativeReminderBridge = new NativeReminderBridgeService();
