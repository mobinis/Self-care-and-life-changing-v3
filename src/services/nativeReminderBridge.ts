/**
 * BloomQuest Native Reminder Bridge Service
 * Safely bridges the React web interface to the Android-native AlarmManager and HardAlarmActivity.
 * Supports WebViewCompat WebMessage (BloomQuestWebMessage) and @JavascriptInterface (BloomQuestNative),
 * with transparent fallback in standard browsers.
 */
import { resolveMediaUri } from './mediaStore';

export interface NativePermissionStatus {
  isNative: boolean;
  sdkVersion?: number;
  exactAlarmAllowed: boolean;
  notificationsAllowed: boolean;
  fullScreenIntentAllowed: boolean;
  ignoringBatteryOptimizations?: boolean;
  overlayAllowed?: boolean;
  packageName?: string;
}

export interface NativeReminderPayload {
  id: string;
  title: string;
  time?: string; // "HH:mm"
  triggerAtEpochMs?: number; // Explicit epoch timestamp for one-shot reminders / time blocks
  date?: string; // "YYYY-MM-DD"
  deliveryMode: 'normal' | 'hard' | 'intrusive';
  days?: number[]; // [0=Sun..6=Sat]
  intervalDays?: number;
  startDate?: string;
  type?: string; // 'reminder' | 'timeblock' | 'multiday' | 'alert' | 'horizon'
  enabled?: boolean;
  snoozeDurationMinutes?: number;
  soundPreset?: string;
  customSoundUri?: string;
  name?: string;
  timeSlots?: string[];
  vibrationPattern?: string;
  note?: string;
}


export interface NativeAlarmActionEvent {
  action: 'complete' | 'snooze' | 'dismiss' | 'open';
  alertId: string;
  snoozeMinutes?: number;
  frictionReason?: string;
  timestamp?: number;
}

declare global {
  interface Window {
    BloomQuestNative?: {
      postMessage: (jsonStr: string) => string;
      getPermissionStatus: () => string;
      setSystemTheme?: (isDark: boolean) => void;
    };
    BloomQuestNativeBridge?: {
      postMessage: (jsonStr: string) => void;
    };
    BloomQuestWebMessage?: {
      postMessage: (jsonStr: string) => void;
      onmessage?: ((event: MessageEvent) => void) | null;
    };
  }
}

export function normalizeDeliveryMode(mode?: string | null): 'normal' | 'hard' {
  return mode === 'hard' || mode === 'intrusive' ? 'hard' : 'normal';
}

export function validateNativeReminderPayload(raw: NativeReminderPayload): NativeReminderPayload | null {
  if (!raw || typeof raw.id !== 'string' || !raw.id.trim()) return null;
  const cleanId = raw.id.trim().slice(0, 128);
  const cleanTitle = (raw.title || 'BloomQuest Reminder').toString().trim().slice(0, 160) || 'BloomQuest Reminder';
  const deliveryMode = normalizeDeliveryMode(raw.deliveryMode);

  let cleanTime = typeof raw.time === 'string' && /^\d{1,2}:\d{2}$/.test(raw.time.trim())
    ? raw.time.trim()
    : undefined;
  if (cleanTime) {
    const [hStr, mStr] = cleanTime.split(':');
    const h = Math.min(23, Math.max(0, Number(hStr) || 0));
    const m = Math.min(59, Math.max(0, Number(mStr) || 0));
    cleanTime = `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
  }

  const triggerAtEpochMs = typeof raw.triggerAtEpochMs === 'number' && Number.isFinite(raw.triggerAtEpochMs) && raw.triggerAtEpochMs > 0
    ? Math.floor(raw.triggerAtEpochMs)
    : undefined;

  if (!cleanTime && !triggerAtEpochMs) {
    return null;
  }

  const cleanDays = Array.isArray(raw.days)
    ? Array.from(new Set(raw.days.map(d => Number(d)).filter(d => Number.isInteger(d) && d >= 0 && d <= 6)))
    : undefined;

  return {
    id: cleanId,
    title: cleanTitle,
    time: cleanTime,
    triggerAtEpochMs,
    date: typeof raw.date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(raw.date) ? raw.date : undefined,
    deliveryMode,
    days: cleanDays && cleanDays.length > 0 ? cleanDays : undefined,
    intervalDays: typeof raw.intervalDays === 'number' && raw.intervalDays >= 1 ? Math.min(365, Math.floor(raw.intervalDays)) : 1,
    startDate: typeof raw.startDate === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(raw.startDate) ? raw.startDate : undefined,
    type: (raw.type || 'reminder').toString().slice(0, 32),
    enabled: raw.enabled !== false,
    snoozeDurationMinutes: typeof raw.snoozeDurationMinutes === 'number'
      ? Math.min(180, Math.max(1, Math.floor(raw.snoozeDurationMinutes)))
      : 10,
    soundPreset: (raw.soundPreset || 'default').toString().slice(0, 40),
    customSoundUri: typeof raw.customSoundUri === 'string' && raw.customSoundUri.trim()
      ? raw.customSoundUri.trim().slice(0, 7340032)
      : undefined,
    vibrationPattern: (raw.vibrationPattern || (deliveryMode === 'hard' ? 'sos' : 'pulse')).toString().slice(0, 24),
    note: raw.note ? raw.note.toString().trim().slice(0, 240) : undefined
  };
}

class NativeReminderBridgeService {
  /**
   * Returns true if running within BloomQuest's Android WebView container.
   */
  isNative(): boolean {
    return typeof window !== 'undefined' && (
      !!window.BloomQuestNative ||
      !!window.BloomQuestNativeBridge ||
      !!window.BloomQuestWebMessage
    );
  }

  /**
   * Query Android runtime permissions for exact alarm, notifications, full-screen intent & battery exemptions.
   */
  async getPermissions(): Promise<NativePermissionStatus> {
    if (!this.isNative()) {
      const browserNotification = typeof Notification !== 'undefined' && Notification.permission === 'granted';
      return {
        isNative: false,
        sdkVersion: 0,
        exactAlarmAllowed: true, // Browser timers emulate dispatch in preview
        notificationsAllowed: browserNotification,
        fullScreenIntentAllowed: true, // Emulated via HighPriorityAlarmModal in preview
        ignoringBatteryOptimizations: true,
        overlayAllowed: true
      };
    }

    try {
      if (window.BloomQuestNative?.getPermissionStatus) {
        const raw = window.BloomQuestNative.getPermissionStatus();
        const parsed = JSON.parse(raw);
        return {
          isNative: true,
          sdkVersion: Number(parsed.sdkVersion) || 0,
          exactAlarmAllowed: !!parsed.exactAlarmAllowed,
          notificationsAllowed: !!parsed.notificationsAllowed,
          fullScreenIntentAllowed: !!parsed.fullScreenIntentAllowed,
          ignoringBatteryOptimizations: parsed.ignoringBatteryOptimizations !== undefined
            ? !!parsed.ignoringBatteryOptimizations
            : undefined,
          overlayAllowed: parsed.overlayAllowed !== undefined
            ? !!parsed.overlayAllowed
            : undefined,
          packageName: parsed.packageName
        };
      }
    } catch (e) {
      console.warn('[NativeReminderBridge] Failed to read permissions from native bridge:', e);
    }

    return {
      isNative: true,
      exactAlarmAllowed: false,
      notificationsAllowed: false,
      fullScreenIntentAllowed: false,
      overlayAllowed: false
    };
  }

  async requestExactAlarmPermission(): Promise<boolean> {
    if (!this.isNative()) return false;
    try {
      this.sendNativeCommand({ action: 'requestExactAlarmPermission' });
      return true;
    } catch (e) {
      console.error('[NativeReminderBridge] requestExactAlarmPermission error:', e);
      return false;
    }
  }

  async requestNotificationPermission(): Promise<boolean> {
    if (!this.isNative()) {
      if (typeof Notification !== 'undefined' && Notification.requestPermission) {
        const res = await Notification.requestPermission();
        return res === 'granted';
      }
      return false;
    }
    try {
      this.sendNativeCommand({ action: 'requestNotificationPermission' });
      return true;
    } catch (e) {
      console.error('[NativeReminderBridge] requestNotificationPermission error:', e);
      return false;
    }
  }

  async requestFullScreenIntentPermission(): Promise<boolean> {
    if (!this.isNative()) return false;
    try {
      this.sendNativeCommand({ action: 'requestFullScreenIntentPermission' });
      return true;
    } catch (e) {
      console.error('[NativeReminderBridge] requestFullScreenIntentPermission error:', e);
      return false;
    }
  }

  async openBatterySettings(): Promise<boolean> {
    if (!this.isNative()) return false;
    try {
      this.sendNativeCommand({ action: 'openBatterySettings' });
      return true;
    } catch (e) {
      console.error('[NativeReminderBridge] openBatterySettings error:', e);
      return false;
    }
  }

  async openAppAlarmSettings(): Promise<boolean> {
    if (!this.isNative()) return false;
    try {
      this.sendNativeCommand({ action: 'openAlarmSettings' });
      return true;
    } catch (e) {
      console.error('[NativeReminderBridge] openAppAlarmSettings error:', e);
      return false;
    }
  }

  async requestOverlayPermission(): Promise<boolean> {
    if (!this.isNative()) return false;
    try {
      this.sendNativeCommand({ action: 'requestOverlayPermission' });
      return true;
    } catch (e) {
      console.error('[NativeReminderBridge] requestOverlayPermission error:', e);
      return false;
    }
  }

  /**
   * Schedule a single reminder or hard alarm natively with AlarmManager.
   */
  async scheduleReminder(payload: NativeReminderPayload): Promise<boolean> {
    const validated = validateNativeReminderPayload(payload);
    if (!validated) return false;
    if (!this.isNative()) return true;
    try {
      if (validated.customSoundUri) {
        validated.customSoundUri = await resolveMediaUri(validated.customSoundUri);
      }
      const resp = this.sendNativeCommand({
        action: 'scheduleReminder',
        reminder: validated
      });
      return resp?.status === 'scheduled' || resp?.status === 'posted';
    } catch (e) {
      console.error('[NativeReminderBridge] scheduleReminder error:', e);
      return false;
    }
  }

  /**
   * Cancel a scheduled native reminder or alarm.
   */
  async cancelReminder(id: string): Promise<boolean> {
    if (!id || typeof id !== 'string') return false;
    if (!this.isNative()) return true;
    try {
      const resp = this.sendNativeCommand({
        action: 'cancelReminder',
        id: id.trim().slice(0, 128)
      });
      return resp?.status === 'cancelled' || resp?.status === 'posted';
    } catch (e) {
      console.error('[NativeReminderBridge] cancelReminder error:', e);
      return false;
    }
  }

  /**
   * Snooze a native reminder or hard alarm by N minutes.
   */
  async snoozeReminder(
    id: string,
    title: string,
    minutes: number,
    deliveryMode: 'normal' | 'hard' | 'intrusive' = 'normal',
    customSoundUri?: string
  ): Promise<boolean> {
    if (!id || typeof id !== 'string') return false;
    const safeMinutes = Math.min(180, Math.max(1, Math.floor(Number(minutes) || 10)));
    const normalizedMode = normalizeDeliveryMode(deliveryMode);
    if (!this.isNative()) return true;
    try {
      const resolvedAudio = customSoundUri ? await resolveMediaUri(customSoundUri) : undefined;
      const resp = this.sendNativeCommand({
        action: 'snoozeReminder',
        id: id.trim().slice(0, 128),
        title: (title || 'BloomQuest Reminder').toString().trim().slice(0, 160),
        minutes: safeMinutes,
        deliveryMode: normalizedMode,
        ...(resolvedAudio ? { customSoundUri: resolvedAudio } : {})
      });
      return resp?.status === 'snoozed' || resp?.status === 'posted';
    } catch (e) {
      console.error('[NativeReminderBridge] snoozeReminder error:', e);
      return false;
    }
  }

  /**
   * Trigger a test hard alarm or normal notification immediately (after short 2s native delay).
   */
  async testReminder(mode: 'normal' | 'hard' = 'hard', title = 'BloomQuest Alarm Test'): Promise<boolean> {
    if (!this.isNative()) return true;
    try {
      const resp = this.sendNativeCommand({
        action: 'testReminder',
        deliveryMode: normalizeDeliveryMode(mode),
        title: title.trim().slice(0, 160)
      });
      return resp?.status === 'scheduled' || resp?.status === 'posted';
    } catch (e) {
      console.error('[NativeReminderBridge] testReminder error:', e);
      return false;
    }
  }

  /**
   * Reconcile and synchronize all active reminders to Android native AlarmManager.
   */
  async syncAllReminders(reminders: NativeReminderPayload[]): Promise<boolean> {
    const validatedList = (reminders || [])
      .map(validateNativeReminderPayload)
      .filter((r): r is NativeReminderPayload => r !== null);
    if (!this.isNative()) return true;
    try {
      await Promise.all(
        validatedList.map(async item => {
          if (item.customSoundUri) {
            item.customSoundUri = await resolveMediaUri(item.customSoundUri);
          }
        })
      );
      const resp = this.sendNativeCommand({
        action: 'syncAllReminders',
        reminders: validatedList
      });
      return resp?.status === 'synced' || resp?.status === 'posted';
    } catch (e) {
      console.error('[NativeReminderBridge] syncAllReminders error:', e);
      return false;
    }
  }

  /**
   * Consume any pending actions performed in HardAlarmActivity or Notification buttons while WebView was closed/backgrounded.
   */
  consumePendingNativeActions(): NativeAlarmActionEvent[] {
    if (!this.isNative()) return [];
    try {
      const resp = this.sendNativeCommand({ action: 'consumePendingActions' });
      if (resp && Array.isArray(resp.actions)) {
        return resp.actions;
      }
    } catch (e) {
      console.warn('[NativeReminderBridge] consumePendingNativeActions error:', e);
    }
    return [];
  }

  /**
   * Subscribe to native alarm events (such as user pressing Complete, Dismiss or Snooze on HardAlarmActivity or notifications).
   */
  subscribeToNativeActions(callback: (event: NativeAlarmActionEvent) => void): () => void {
    if (typeof window === 'undefined') return () => {};

    const customHandler = (e: Event) => {
      const customEvent = e as CustomEvent<NativeAlarmActionEvent>;
      if (customEvent.detail && customEvent.detail.alertId) {
        callback(customEvent.detail);
      }
    };

    window.addEventListener('bloomquest-native-alarm-action', customHandler);
    return () => {
      window.removeEventListener('bloomquest-native-alarm-action', customHandler);
    };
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

    if (window.BloomQuestWebMessage?.postMessage) {
      window.BloomQuestWebMessage.postMessage(jsonStr);
      return { status: 'posted' };
    }

    if (window.BloomQuestNativeBridge?.postMessage) {
      window.BloomQuestNativeBridge.postMessage(jsonStr);
      return { status: 'posted' };
    }

    return null;
  }
}

export const nativeReminderBridge = new NativeReminderBridgeService();

