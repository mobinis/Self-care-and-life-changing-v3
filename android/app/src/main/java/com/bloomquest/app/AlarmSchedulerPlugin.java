package com.bloomquest.app;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import org.json.JSONObject;

@CapacitorPlugin(name = "AlarmScheduler")
public class AlarmSchedulerPlugin extends Plugin {
    private static final String TAG = "BloomQuestAlarmPlugin";

    @PluginMethod
    public void scheduleExactAlarm(PluginCall call) {
        String blockId = call.getString("blockId");
        Long triggerTime = call.getLong("triggerTime");
        String title = call.getString("title");

        if (blockId == null || blockId.trim().isEmpty() || triggerTime == null) {
            call.reject("Missing required parameters: blockId, triggerTime");
            return;
        }
        String cleanId = blockId.trim();
        String cleanTitle = (title == null || title.trim().isEmpty()) ? "Time Block Alert" : title.trim();

        try {
            if (!AlarmStorage.canScheduleExactAlarms(getContext())) {
                call.reject("Exact alarm permission not granted. User must enable in Settings.");
                return;
            }

            AlarmRingingService.ensureChannels(getContext());
            JSONObject record = new JSONObject();
            record.put("id", cleanId);
            record.put("title", cleanTitle);
            record.put("triggerAtEpochMs", triggerTime);
            record.put("deliveryMode", "hard");
            record.put("type", "timeblock");
            record.put("enabled", true);

            AlarmStorage.saveAndScheduleReminder(getContext(), record);

            JSObject res = new JSObject();
            res.put("success", true);
            res.put("blockId", cleanId);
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
        if (blockId == null || blockId.trim().isEmpty()) {
            call.reject("Missing required parameter: blockId");
            return;
        }
        try {
            AlarmStorage.cancelReminder(getContext(), blockId.trim());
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
            JSObject result = new JSObject();
            result.put("canScheduleExactAlarms", AlarmStorage.canScheduleExactAlarms(getContext()));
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
            Intent intent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                intent.setData(Uri.parse("package:" + context.getPackageName()));
            } else {
                intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                intent.setData(Uri.parse("package:" + context.getPackageName()));
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
            call.resolve(new JSObject().put("opened", true));
        } catch (Exception e) {
            Log.e(TAG, "Failed to open alarm settings: " + e.getMessage(), e);
            call.reject("Failed to open alarm settings: " + e.getMessage());
        }
    }
}
