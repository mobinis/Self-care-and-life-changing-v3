package com.bloomquest.app;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.PowerManager;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import org.json.JSONObject;
import java.util.Map;

public class AlarmReceiver extends BroadcastReceiver {
    private static final String TAG = "BloomQuestAlarm";
    private static final String CHANNEL_ID = "BLOOMQUEST_HARD_ALARM";
    private static final String CHANNEL_NAME = "Hard Alarms";
    private static final String PREFS_NAME = "bloomquest_scheduled_alarms";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent != null ? intent.getAction() : null;
        Log.d(TAG, "AlarmReceiver triggered with action: " + action);

        // Appendix A Resolution: Check if this broadcast is BOOT_COMPLETED
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            Log.d(TAG, "Device reboot detected: Rescheduling pending alarms from SharedPreferences...");
            rescheduleAlarmsOnBoot(context);
            return;
        }

        // 1. Acquire WakeLock to ensure CPU is awake and display turns on
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        PowerManager.WakeLock wakeLock = null;
        if (pm != null) {
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "BloomQuest::AlarmWakeLock"
            );
            wakeLock.acquire(10000); // 10 seconds max (prevent battery drain)
        }

        try {
            // 2. Extract data from intent
            String title = intent != null ? intent.getStringExtra("title") : null;
            String blockId = intent != null ? intent.getStringExtra("blockId") : null;

            if (title == null || title.trim().isEmpty()) title = "Time Block Alert";
            if (blockId == null || blockId.trim().isEmpty()) blockId = "0";

            Log.d(TAG, "Alarm firing for block: " + blockId + ", title: " + title);

            // Clean up SharedPreferences entry since this alarm is now firing
            try {
                SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit().remove(blockId).apply();
            } catch (Exception e) {
                Log.w(TAG, "Failed to remove alarm record from SharedPreferences: " + e.getMessage());
            }

            // 3. Create Full Screen Intent (launches AlarmActivity over lock screen)
            Intent fullScreenIntent = new Intent(context, AlarmActivity.class);
            fullScreenIntent.putExtra("title", title);
            fullScreenIntent.putExtra("blockId", blockId);
            fullScreenIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            PendingIntent fullScreenPendingIntent = PendingIntent.getActivity(
                context,
                blockId.hashCode() & 0x7fffffff,
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // 4. Create notification channel (required for API 26+)
            NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager != null) {
                NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription("Critical time block alarms that wake the device");
                channel.enableVibration(true);
                channel.setVibrationPattern(new long[]{0, 500, 200, 500, 200, 500});
                channel.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
                manager.createNotificationChannel(channel);
            }

            // 5. Build High-Priority Notification with FullScreenIntent
            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("🚨 BloomQuest Hard Alarm")
                .setContentText(title)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(fullScreenPendingIntent)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setAutoCancel(false)
                .setOngoing(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);

            // 6. Post notification
            if (manager != null) {
                int notificationId = blockId.hashCode() & 0x7fffffff;
                manager.notify(notificationId, builder.build());
                Log.d(TAG, "Notification posted with ID: " + notificationId);
            }

        } catch (Exception e) {
            Log.e(TAG, "Error in AlarmReceiver: " + e.getMessage(), e);
        } finally {
            // 7. Release WakeLock
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
        }
    }

    /**
     * Reschedules future alarms after device reboot using the native SharedPreferences store.
     */
    private void rescheduleAlarmsOnBoot(Context context) {
        try {
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            Map<String, ?> allEntries = prefs.getAll();
            AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            if (alarmManager == null || allEntries == null) return;

            long now = System.currentTimeMillis();
            SharedPreferences.Editor editor = prefs.edit();

            for (Map.Entry<String, ?> entry : allEntries.entrySet()) {
                String blockId = entry.getKey();
                Object val = entry.getValue();
                if (val instanceof String) {
                    JSONObject json = new JSONObject((String) val);
                    long triggerTime = json.optLong("triggerTime", 0);
                    String title = json.optString("title", "Time Block Alert");

                    if (triggerTime > now) {
                        Intent intent = new Intent(context, AlarmReceiver.class);
                        intent.putExtra("blockId", blockId);
                        intent.putExtra("title", title);

                        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                            context,
                            blockId.hashCode() & 0x7fffffff,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                        );

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
                        } else {
                            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
                        }
                        Log.d(TAG, "Rescheduled boot alarm for block: " + blockId + " at " + triggerTime);
                    } else {
                        // Past alarm expired while off
                        editor.remove(blockId);
                    }
                }
            }
            editor.apply();
        } catch (Exception e) {
            Log.e(TAG, "Failed to reschedule alarms on boot: " + e.getMessage(), e);
        }
    }
}
