package com.bloomquest.app;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import org.json.JSONObject;

@CapacitorPlugin(name = "AlarmScheduler")
public class AlarmSchedulerPlugin extends Plugin {
    private static final String TAG = "BloomQuestAlarmPlugin";
    private static final String PREFS_NAME = "bloomquest_scheduled_alarms";

    @PluginMethod
    public void scheduleExactAlarm(PluginCall call) {
        String blockId = call.getString("blockId");
        Long triggerTime = call.getLong("triggerTime"); // Epoch milliseconds
        String title = call.getString("title");

        Log.d(TAG, "Scheduling exact alarm for block: " + blockId + " at " + triggerTime);

        // Validate inputs
        if (blockId == null || triggerTime == null) {
            call.reject("Missing required parameters: blockId, triggerTime");
            return;
        }

        if (title == null || title.trim().isEmpty()) {
            title = "Time Block Alert";
        }

        try {
            AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);

            if (alarmManager == null) {
                call.reject("AlarmManager not available on this device");
                return;
            }

            // Check if exact alarms are allowed (API 31+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    call.reject("Exact alarm permission not granted. User must enable in Settings.");
                    return;
                }
            }

            Intent intent = new Intent(getContext(), AlarmReceiver.class);
            intent.putExtra("blockId", blockId);
            intent.putExtra("title", title);

            int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            int requestCode = blockId.hashCode() & 0x7fffffff;
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                getContext(),
                requestCode,
                intent,
                pendingIntentFlags
            );

            // Schedule exact alarm (wakes device from Doze)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                );
                Log.d(TAG, "Scheduled exact alarm (setExactAndAllowWhileIdle) for block: " + blockId);
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                );
                Log.d(TAG, "Scheduled exact alarm (setExact) for block: " + blockId);
            }

            // Persist alarm metadata in SharedPreferences for native reboot rescheduling
            try {
                SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                JSONObject record = new JSONObject();
                record.put("blockId", blockId);
                record.put("triggerTime", triggerTime);
                record.put("title", title);
                prefs.edit().putString(blockId, record.toString()).apply();
            } catch (Exception e) {
                Log.w(TAG, "Failed to persist alarm record in SharedPreferences: " + e.getMessage());
            }

            JSObject res = new JSObject();
            res.put("success", true);
            res.put("blockId", blockId);
            res.put("triggerTime", triggerTime);
            call.resolve(res);

        } catch (Exception e) {
            Log.e(TAG, "Error scheduling alarm: " + e.getMessage(), e);
            call.reject("Failed to schedule alarm: " + e.getMessage());
        }
    }

    @PluginMethod
    public void cancelAlarm(PluginCall call) {
        String blockId = call.getString("blockId");

        if (blockId == null) {
            call.reject("Missing required parameter: blockId");
            return;
        }

        try {
            AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);

            if (alarmManager != null) {
                Intent intent = new Intent(getContext(), AlarmReceiver.class);
                int pendingIntentFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
                int requestCode = blockId.hashCode() & 0x7fffffff;
                PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    getContext(),
                    requestCode,
                    intent,
                    pendingIntentFlags
                );

                alarmManager.cancel(pendingIntent);
            }

            // Remove from native persistence
            try {
                SharedPreferences prefs = getContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                prefs.edit().remove(blockId).apply();
            } catch (Exception e) {
                Log.w(TAG, "Failed to remove alarm from SharedPreferences: " + e.getMessage());
            }

            Log.d(TAG, "Cancelled alarm for block: " + blockId);
            JSObject res = new JSObject();
            res.put("success", true);
            call.resolve(res);

        } catch (Exception e) {
            Log.e(TAG, "Error cancelling alarm: " + e.getMessage(), e);
            call.reject("Failed to cancel alarm: " + e.getMessage());
        }
    }

    @PluginMethod
    public void checkPermissions(PluginCall call) {
        try {
            AlarmManager alarmManager = (AlarmManager) getContext().getSystemService(Context.ALARM_SERVICE);

            boolean canScheduleExact = true;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                canScheduleExact = alarmManager != null && alarmManager.canScheduleExactAlarms();
            }

            JSObject result = new JSObject();
            result.put("canScheduleExactAlarms", canScheduleExact);
            result.put("sdkVersion", Build.VERSION.SDK_INT);

            call.resolve(result);

        } catch (Exception e) {
            Log.e(TAG, "Error checking permissions: " + e.getMessage(), e);
            call.reject("Failed to check permissions: " + e.getMessage());
        }
    }

    @PluginMethod
    public void openAlarmSettings(PluginCall call) {
        try {
            Context context = getContext();
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.setData(Uri.parse("package:" + context.getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                call.resolve(new JSObject().put("opened", true));
            } else {
                Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.parse("package:" + context.getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                call.resolve(new JSObject().put("opened", true));
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to open alarm settings: " + e.getMessage(), e);
            call.reject("Failed to open alarm settings: " + e.getMessage());
        }
    }
}
