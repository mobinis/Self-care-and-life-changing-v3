package com.bloomquest.app;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.webkit.JavascriptInterface;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.ref.WeakReference;

/**
 * WebView @JavascriptInterface exposed as `window.BloomQuestNative` to fulfill all contracts in
 * `src/services/nativeReminderBridge.ts` with real Android OS permission & alarm scheduling APIs.
 */
public class BloomQuestNativeBridge {
    private static final String TAG = "BloomQuestNativeBridge";
    public static final int REQ_CODE_POST_NOTIFICATIONS = 4102;

    private final Context appContext;
    private final WeakReference<Activity> activityRef;

    public BloomQuestNativeBridge(Activity activity) {
        this.appContext = activity.getApplicationContext();
        this.activityRef = new WeakReference<>(activity);
    }

    @JavascriptInterface
    public String getPermissionStatus() {
        JSONObject out = new JSONObject();
        try {
            boolean exactAllowed = AlarmStorage.canScheduleExactAlarms(appContext);

            boolean notificationsAllowed;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationsAllowed = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                    && NotificationManagerCompat.from(appContext).areNotificationsEnabled();
            } else {
                notificationsAllowed = NotificationManagerCompat.from(appContext).areNotificationsEnabled();
            }

            boolean fullScreenAllowed = AlarmStorage.canUseFullScreenIntent(appContext);

            boolean batteryExempt = true;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PowerManager pm = (PowerManager) appContext.getSystemService(Context.POWER_SERVICE);
                batteryExempt = pm != null && pm.isIgnoringBatteryOptimizations(appContext.getPackageName());
            }

            out.put("sdkVersion", Build.VERSION.SDK_INT);
            out.put("exactAlarmAllowed", exactAllowed);
            out.put("notificationsAllowed", notificationsAllowed);
            out.put("fullScreenIntentAllowed", fullScreenAllowed);
            out.put("ignoringBatteryOptimizations", batteryExempt);
            out.put("overlayAllowed", false); // Deliberately not using SYSTEM_ALERT_WINDOW
            out.put("packageName", appContext.getPackageName());
        } catch (Exception e) {
            Log.e(TAG, "getPermissionStatus error: " + e.getMessage(), e);
        }
        return out.toString();
    }

    @JavascriptInterface
    public String postMessage(String jsonStr) {
        JSONObject resp = new JSONObject();
        try {
            if (jsonStr == null || jsonStr.trim().isEmpty()) {
                resp.put("status", "error");
                resp.put("message", "Empty payload");
                return resp.toString();
            }

            JSONObject req = new JSONObject(jsonStr);
            String action = req.optString("action", "");

            switch (action) {
                case "scheduleReminder": {
                    JSONObject reminder = req.optJSONObject("reminder");
                    if (reminder == null) {
                        resp.put("status", "error");
                        resp.put("message", "Missing reminder object");
                    } else {
                        AlarmStorage.saveAndScheduleReminder(appContext, reminder);
                        resp.put("status", "scheduled");
                    }
                    break;
                }
                case "cancelReminder": {
                    String id = req.optString("id", "");
                    AlarmStorage.cancelReminder(appContext, id);
                    resp.put("status", "cancelled");
                    break;
                }
                case "snoozeReminder": {
                    String id = req.optString("id", "");
                    String title = req.optString("title", "BloomQuest Reminder");
                    int minutes = req.optInt("minutes", 10);
                    String mode = req.optString("deliveryMode", "normal");
                    String customSoundUri = req.optString("customSoundUri", "");
                    AlarmStorage.scheduleSnooze(appContext, id, title, minutes, mode, customSoundUri, "default", null, "");
                    resp.put("status", "snoozed");
                    break;
                }
                case "testReminder": {
                    String mode = req.optString("deliveryMode", "hard");
                    String title = req.optString("title", "BloomQuest Alarm Test");
                    boolean ok = AlarmStorage.scheduleOneShotTest(appContext, mode, title);
                    resp.put("status", ok ? "scheduled" : "error");
                    break;
                }
                case "syncAllReminders": {
                    JSONArray list = req.optJSONArray("reminders");
                    AlarmStorage.syncAllReminders(appContext, list);
                    resp.put("status", "synced");
                    break;
                }
                case "consumePendingActions": {
                    JSONArray actions = AlarmStorage.consumePendingActionEvents(appContext);
                    resp.put("status", "ok");
                    resp.put("actions", actions);
                    break;
                }
                case "requestExactAlarmPermission":
                case "openAlarmSettings": {
                    openExactAlarmSettings();
                    resp.put("status", "opened");
                    break;
                }
                case "requestNotificationPermission": {
                    requestNotificationPermissionOrOpenSettings();
                    resp.put("status", "opened");
                    break;
                }
                case "requestFullScreenIntentPermission": {
                    openFullScreenIntentSettings();
                    resp.put("status", "opened");
                    break;
                }
                case "openBatterySettings": {
                    openBatteryOptimizationSettings();
                    resp.put("status", "opened");
                    break;
                }
                case "requestOverlayPermission": {
                    // SYSTEM_ALERT_WINDOW is intentionally removed in favor of USE_FULL_SCREEN_INTENT
                    openFullScreenIntentSettings();
                    resp.put("status", "opened");
                    break;
                }
                default: {
                    resp.put("status", "unknown_action");
                    break;
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "postMessage error: " + e.getMessage(), e);
            try {
                resp.put("status", "error");
                resp.put("message", e.getMessage());
            } catch (Exception ignored) {}
        }
        return resp.toString();
    }

    @JavascriptInterface
    public void setSystemTheme(boolean isDark) {
        Activity act = activityRef.get();
        if (act == null) return;
        act.runOnUiThread(() -> AppCompatDelegate.setDefaultNightMode(
            isDark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        ));
    }

    private void requestNotificationPermissionOrOpenSettings() {
        Activity act = activityRef.get();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && act != null) {
            if (ContextCompat.checkSelfPermission(act, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    act,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQ_CODE_POST_NOTIFICATIONS
                );
                return;
            }
        }
        Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, appContext.getPackageName());
        startSettingsActivity(intent);
    }

    private void openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            intent.setData(Uri.parse("package:" + appContext.getPackageName()));
            startSettingsActivity(intent);
        } else {
            openAppDetailsSettings();
        }
    }

    private void openFullScreenIntentSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
            intent.setData(Uri.parse("package:" + appContext.getPackageName()));
            startSettingsActivity(intent);
        } else {
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, appContext.getPackageName());
            startSettingsActivity(intent);
        }
    }

    private void openBatteryOptimizationSettings() {
        Intent intent = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
        startSettingsActivity(intent);
    }

    private void openAppDetailsSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.parse("package:" + appContext.getPackageName()));
        startSettingsActivity(intent);
    }

    private void startSettingsActivity(Intent intent) {
        try {
            Activity act = activityRef.get();
            if (act != null && !act.isFinishing()) {
                act.startActivity(intent);
            } else {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                appContext.startActivity(intent);
            }
        } catch (Exception e) {
            Log.w(TAG, "Primary settings intent failed, falling back to app details: " + e.getMessage());
            try {
                Intent fallback = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                fallback.setData(Uri.parse("package:" + appContext.getPackageName()));
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                appContext.startActivity(fallback);
            } catch (Exception ignored) {}
        }
    }
}
