package com.bloomquest.app;

import android.Manifest;
import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

/**
 * Direct-Boot-aware BroadcastReceiver handling:
 * - System events: BOOT_COMPLETED, LOCKED_BOOT_COMPLETED, QUICKBOOT_POWERON, MY_PACKAGE_REPLACED,
 *   TIME_SET, TIMEZONE_CHANGED, ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
 * - Alarm firing (hard -> AlarmRingingService w/ FSI fallback; normal -> high-priority notification)
 * - Notification action buttons: Done, Snooze, Dismiss
 */
public class AlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "BloomQuestAlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        String action = intent.getAction();
        Log.d(TAG, "onReceive action=" + action);

        Context appContext = context.getApplicationContext();
        AlarmRingingService.ensureChannels(appContext);

        if (isRescheduleBroadcast(action)) {
            AlarmStorage.rescheduleAll(appContext, 0L);
            return;
        }

        PowerManager pm = (PowerManager) appContext.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = null;
        if (pm != null) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BloomQuest::AlarmReceiverWakeLock");
            wakeLock.setReferenceCounted(false);
            wakeLock.acquire(15_000L);
        }

        try {
            String rawId = intent.getStringExtra("id");
            if (rawId == null || rawId.trim().isEmpty()) {
                rawId = intent.getStringExtra("blockId");
            }
            if (rawId == null || rawId.trim().isEmpty()) {
                rawId = "alarm";
            }
            final String id = rawId.trim();

            String title = intent.getStringExtra("title");
            if (title == null || title.trim().isEmpty()) title = "BloomQuest Reminder";
            String note = intent.getStringExtra("note");
            if (note == null) note = "";
            String mode = intent.getStringExtra("deliveryMode");
            if (mode == null || mode.trim().isEmpty()) {
                // Legacy AlarmSchedulerPlugin triggers default to hard alarm
                mode = intent.hasExtra("blockId") && !intent.hasExtra("id") ? "hard" : "normal";
            }
            mode = AlarmStorage.normalizeMode(mode);
            int snoozeMins = Math.max(1, Math.min(180, intent.getIntExtra("snoozeDurationMinutes", 10)));
            String customSoundUri = intent.getStringExtra("customSoundUri");
            String soundPreset = intent.getStringExtra("soundPreset");
            String vibrationPattern = intent.getStringExtra("vibrationPattern");
            boolean isSnooze = intent.getBooleanExtra("isSnooze", false);
            int notifId = intent.getIntExtra("notifId", AlarmStorage.notificationIdFor(id, isSnooze));

            if (AlarmStorage.ACTION_MARK_DONE.equals(action)) {
                AlarmRingingService.stopRinging(appContext);
                AlarmStorage.clearSnooze(appContext, id);
                cancelNotification(appContext, notifId);
                AlarmStorage.enqueueActionEvent(appContext, "complete", id, 0, null);
                return;
            }

            if (AlarmStorage.ACTION_SNOOZE.equals(action)) {
                AlarmRingingService.stopRinging(appContext);
                cancelNotification(appContext, notifId);
                AlarmStorage.scheduleSnooze(
                    appContext,
                    id,
                    title,
                    snoozeMins,
                    mode,
                    customSoundUri,
                    soundPreset,
                    vibrationPattern,
                    note
                );
                AlarmStorage.enqueueActionEvent(appContext, "snooze", id, snoozeMins, "notification_snooze");
                return;
            }

            if (AlarmStorage.ACTION_DISMISS.equals(action)) {
                AlarmRingingService.stopRinging(appContext);
                AlarmStorage.clearSnooze(appContext, id);
                cancelNotification(appContext, notifId);
                AlarmStorage.enqueueActionEvent(appContext, "dismiss", id, 0, "notification_dismiss");
                return;
            }

            // Default or explicit ACTION_TRIGGER_ALARM
            if (isSnooze) {
                AlarmStorage.clearSnooze(appContext, id);
            } else {
                String type = intent.getStringExtra("type");
                if (!"test".equals(type)) {
                    // Advance repeating occurrence with a 65s minimum lead so exact-minute wakeups never double-fire
                    AlarmStorage.rescheduleSingleIfRecurring(appContext, id, 65_000L);
                }
            }

            if ("hard".equals(mode)) {
                boolean startedService = false;
                try {
                    Intent svcIntent = AlarmRingingService.buildStartIntent(appContext, intent);
                    svcIntent.putExtra("id", id);
                    svcIntent.putExtra("deliveryMode", mode);
                    ContextCompat.startForegroundService(appContext, svcIntent);
                    startedService = true;
                } catch (Exception e) {
                    Log.w(TAG, "Foreground service rejected, posting FSI fallback notification: " + e.getMessage());
                }

                if (!startedService) {
                    postHardFallbackNotification(appContext, id, title, note, snoozeMins, customSoundUri, soundPreset, vibrationPattern, notifId, isSnooze);
                }
            } else {
                postNormalNotification(appContext, id, title, note, snoozeMins, customSoundUri, soundPreset, vibrationPattern, notifId, isSnooze);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error handling alarm broadcast: " + e.getMessage(), e);
        } finally {
            if (wakeLock != null && wakeLock.isHeld()) {
                try { wakeLock.release(); } catch (Exception ignored) {}
            }
        }
    }

    private boolean isRescheduleBroadcast(String action) {
        if (action == null) return false;
        return Intent.ACTION_BOOT_COMPLETED.equals(action)
            || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
            || "android.intent.action.QUICKBOOT_POWERON".equals(action)
            || "com.htc.intent.action.QUICKBOOT_POWERON".equals(action)
            || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
            || Intent.ACTION_TIME_CHANGED.equals(action)
            || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
            || AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(action);
    }

    private boolean canPostNotifications(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void cancelNotification(Context context, int notifId) {
        try {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(notifId);
        } catch (Exception ignored) {}
    }

    private void postHardFallbackNotification(
        Context context,
        String id,
        String title,
        String note,
        int snoozeMins,
        String customSoundUri,
        String soundPreset,
        String vibrationPattern,
        int notifId,
        boolean isSnooze
    ) {
        if (!canPostNotifications(context)) return;

        Intent activityIntent = new Intent(context, AlarmActivity.class);
        activityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activityIntent.putExtra("id", id);
        activityIntent.putExtra("blockId", id);
        activityIntent.putExtra("title", title);
        activityIntent.putExtra("note", note);
        activityIntent.putExtra("deliveryMode", "hard");
        activityIntent.putExtra("snoozeDurationMinutes", snoozeMins);
        activityIntent.putExtra("customSoundUri", customSoundUri);
        activityIntent.putExtra("soundPreset", soundPreset);
        activityIntent.putExtra("vibrationPattern", vibrationPattern);
        activityIntent.putExtra("notifId", notifId);

        PendingIntent fsiPi = PendingIntent.getActivity(
            context,
            (notifId + 20_000) & 0x7fffffff,
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        PendingIntent donePi = buildActionPi(context, AlarmStorage.ACTION_MARK_DONE, notifId + 30_000, id, title, note, "hard", snoozeMins, customSoundUri, soundPreset, vibrationPattern, notifId, isSnooze);
        PendingIntent snoozePi = buildActionPi(context, AlarmStorage.ACTION_SNOOZE, notifId + 40_000, id, title, note, "hard", snoozeMins, customSoundUri, soundPreset, vibrationPattern, notifId, isSnooze);
        PendingIntent dismissPi = buildActionPi(context, AlarmStorage.ACTION_DISMISS, notifId + 50_000, id, title, note, "hard", snoozeMins, customSoundUri, soundPreset, vibrationPattern, notifId, isSnooze);

        String body = (note != null && !note.trim().isEmpty()) ? note.trim() : "Hard alarm active. Tap to complete or respond.";
        Notification notif = new NotificationCompat.Builder(context, AlarmStorage.CHANNEL_HARD_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_bloomquest)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fsiPi)
            .setFullScreenIntent(fsiPi, true)
            .addAction(0, "Done (+20 XP)", donePi)
            .addAction(0, "Snooze " + snoozeMins + "m", snoozePi)
            .addAction(0, "Dismiss", dismissPi)
            .build();

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(notifId, notif);
    }

    private void postNormalNotification(
        Context context,
        String id,
        String title,
        String note,
        int snoozeMins,
        String customSoundUri,
        String soundPreset,
        String vibrationPattern,
        int notifId,
        boolean isSnooze
    ) {
        if (!canPostNotifications(context)) return;

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        openIntent.putExtra("alertId", id);

        PendingIntent openPi = PendingIntent.getActivity(
            context,
            (notifId + 15_000) & 0x7fffffff,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        PendingIntent donePi = buildActionPi(context, AlarmStorage.ACTION_MARK_DONE, notifId + 30_000, id, title, note, "normal", snoozeMins, customSoundUri, soundPreset, vibrationPattern, notifId, isSnooze);
        PendingIntent snoozePi = buildActionPi(context, AlarmStorage.ACTION_SNOOZE, notifId + 40_000, id, title, note, "normal", snoozeMins, customSoundUri, soundPreset, vibrationPattern, notifId, isSnooze);

        String body = (note != null && !note.trim().isEmpty()) ? note.trim() : "Scheduled practice reminder.";
        Notification notif = new NotificationCompat.Builder(context, AlarmStorage.CHANNEL_NORMAL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_bloomquest)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .addAction(0, "Complete (+20 XP)", donePi)
            .addAction(0, "Snooze " + snoozeMins + "m", snoozePi)
            .build();

        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(notifId, notif);
    }

    private PendingIntent buildActionPi(
        Context context,
        String actionName,
        int reqCode,
        String id,
        String title,
        String note,
        String mode,
        int snoozeMins,
        String customSoundUri,
        String soundPreset,
        String vibrationPattern,
        int notifId,
        boolean isSnooze
    ) {
        Intent act = new Intent(context, AlarmReceiver.class);
        act.setAction(actionName);
        act.putExtra("id", id);
        act.putExtra("blockId", id);
        act.putExtra("title", title);
        act.putExtra("note", note);
        act.putExtra("deliveryMode", mode);
        act.putExtra("snoozeDurationMinutes", snoozeMins);
        act.putExtra("customSoundUri", customSoundUri);
        act.putExtra("soundPreset", soundPreset);
        act.putExtra("vibrationPattern", vibrationPattern);
        act.putExtra("notifId", notifId);
        act.putExtra("isSnooze", isSnooze);
        return PendingIntent.getBroadcast(
            context,
            reqCode & 0x7fffffff,
            act,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
