package com.bloomquest.app;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.UserManager;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.Locale;

/**
 * Device-Protected alarm & reminder persistence + next-trigger scheduler for Capacitor BloomQuest.
 * Survives Direct Boot before credential-encrypted storage is unlocked, reboots, app updates,
 * and clock/timezone changes while preserving exact IDs & delivery modes.
 */
public final class AlarmStorage {
    private static final String TAG = "BloomQuestAlarmStorage";

    private static final String DP_PREFS_NAME = "bloomquest_device_protected_alarms";
    private static final String LEGACY_CE_PREFS_NAME = "bloomquest_scheduled_alarms";

    private static final String KEY_REMINDERS_JSON = "reminders_map_json";
    private static final String KEY_SNOOZES_JSON = "snoozes_map_json";
    private static final String KEY_PENDING_ACTIONS = "pending_actions_json";
    private static final String KEY_LEGACY_MIGRATED = "legacy_migrated_v1";

    public static final String ACTION_TRIGGER_ALARM = "com.bloomquest.app.ACTION_TRIGGER_ALARM";
    public static final String ACTION_MARK_DONE = "com.bloomquest.app.ACTION_MARK_DONE";
    public static final String ACTION_SNOOZE = "com.bloomquest.app.ACTION_SNOOZE";
    public static final String ACTION_DISMISS = "com.bloomquest.app.ACTION_DISMISS";
    public static final String ACTION_ALARM_RINGING_STOPPED = "com.bloomquest.app.ACTION_ALARM_RINGING_STOPPED";
    public static final String ACTION_DISPATCH_JS_EVENT = "com.bloomquest.app.ACTION_DISPATCH_JS_EVENT";

    public static final String CHANNEL_HARD_ALARMS = "BLOOMQUEST_HARD_ALARM";
    public static final String CHANNEL_NORMAL_REMINDERS = "BLOOMQUEST_NORMAL_REMINDER";
    public static final String CHANNEL_MISSED_ALARMS = "BLOOMQUEST_MISSED_ALARM";

    private AlarmStorage() {}

    public static Context storageContext(Context context) {
        Context app = context.getApplicationContext();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return app.createDeviceProtectedStorageContext();
        }
        return app;
    }

    public static boolean isUserUnlocked(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return true;
        UserManager um = (UserManager) context.getSystemService(Context.USER_SERVICE);
        return um == null || um.isUserUnlocked();
    }

    public static SharedPreferences prefs(Context context) {
        SharedPreferences dp = storageContext(context).getSharedPreferences(DP_PREFS_NAME, Context.MODE_PRIVATE);
        migrateLegacyIfNeeded(context, dp);
        return dp;
    }

    private static synchronized void migrateLegacyIfNeeded(Context context, SharedPreferences dp) {
        if (dp.getBoolean(KEY_LEGACY_MIGRATED, false) || !isUserUnlocked(context)) {
            return;
        }
        try {
            SharedPreferences legacy = context.getApplicationContext().getSharedPreferences(LEGACY_CE_PREFS_NAME, Context.MODE_PRIVATE);
            if (!legacy.getAll().isEmpty()) {
                JSONObject map = loadJsonObject(dp, KEY_REMINDERS_JSON);
                for (String key : legacy.getAll().keySet()) {
                    Object raw = legacy.getAll().get(key);
                    if (raw instanceof String) {
                        try {
                            JSONObject legacyObj = new JSONObject((String) raw);
                            if (!map.has(key)) {
                                JSONObject normalized = new JSONObject();
                                normalized.put("id", key);
                                normalized.put("title", legacyObj.optString("title", "Time Block Alert"));
                                long trigger = legacyObj.optLong("triggerTime", 0L);
                                normalized.put("triggerAtEpochMs", trigger);
                                normalized.put("deliveryMode", legacyObj.optString("deliveryMode", "hard"));
                                normalized.put("enabled", true);
                                map.put(key, normalized);
                            }
                        } catch (Exception ignored) {}
                    }
                }
                dp.edit().putString(KEY_REMINDERS_JSON, map.toString()).putBoolean(KEY_LEGACY_MIGRATED, true).apply();
            } else {
                dp.edit().putBoolean(KEY_LEGACY_MIGRATED, true).apply();
            }
        } catch (Exception e) {
            Log.w(TAG, "Legacy alarm migration skipped: " + e.getMessage());
        }
    }

    private static JSONObject loadJsonObject(SharedPreferences prefs, String key) {
        String raw = prefs.getString(key, null);
        if (raw == null || raw.isEmpty()) return new JSONObject();
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static JSONArray loadJsonArray(SharedPreferences prefs, String key) {
        String raw = prefs.getString(key, null);
        if (raw == null || raw.isEmpty()) return new JSONArray();
        try {
            return new JSONArray(raw);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static synchronized void saveAndScheduleReminder(Context context, JSONObject reminder) {
        if (reminder == null) return;
        String id = reminder.optString("id", "").trim();
        if (id.isEmpty()) return;

        SharedPreferences dp = prefs(context);
        JSONObject map = loadJsonObject(dp, KEY_REMINDERS_JSON);
        boolean enabled = reminder.optBoolean("enabled", true);
        if (!enabled) {
            map.remove(id);
            dp.edit().putString(KEY_REMINDERS_JSON, map.toString()).apply();
            cancelAlarmOnly(context, id, false);
            return;
        }

        try {
            map.put(id, reminder);
        } catch (Exception ignored) {}
        dp.edit().putString(KEY_REMINDERS_JSON, map.toString()).apply();

        long now = System.currentTimeMillis();
        long triggerMs = computeNextTriggerMs(reminder, now, 0L);
        if (triggerMs > now) {
            schedulePendingIntent(context, id, reminder, triggerMs, false);
        } else {
            cancelAlarmOnly(context, id, false);
        }
    }

    public static synchronized void cancelReminder(Context context, String id) {
        if (id == null || id.trim().isEmpty()) return;
        String cleanId = id.trim();
        SharedPreferences dp = prefs(context);

        JSONObject map = loadJsonObject(dp, KEY_REMINDERS_JSON);
        map.remove(cleanId);

        JSONObject snoozes = loadJsonObject(dp, KEY_SNOOZES_JSON);
        snoozes.remove(cleanId);

        dp.edit()
            .putString(KEY_REMINDERS_JSON, map.toString())
            .putString(KEY_SNOOZES_JSON, snoozes.toString())
            .apply();

        cancelAlarmOnly(context, cleanId, false);
        cancelAlarmOnly(context, cleanId, true);
    }

    public static synchronized void clearSnooze(Context context, String id) {
        if (id == null || id.trim().isEmpty()) return;
        String cleanId = id.trim();
        SharedPreferences dp = prefs(context);
        JSONObject snoozes = loadJsonObject(dp, KEY_SNOOZES_JSON);
        snoozes.remove(cleanId);
        dp.edit().putString(KEY_SNOOZES_JSON, snoozes.toString()).apply();
        cancelAlarmOnly(context, cleanId, true);
    }

    public static synchronized void scheduleSnooze(
        Context context,
        String id,
        String title,
        int minutes,
        String deliveryMode,
        String customSoundUri,
        String soundPreset,
        String vibrationPattern,
        String note
    ) {
        if (id == null || id.trim().isEmpty()) return;
        String cleanId = id.trim();
        int safeMins = Math.max(1, Math.min(180, minutes));
        long triggerMs = System.currentTimeMillis() + safeMins * 60_000L;

        try {
            JSONObject snooze = new JSONObject();
            snooze.put("id", cleanId);
            snooze.put("title", (title == null || title.trim().isEmpty()) ? "BloomQuest Reminder" : title.trim());
            snooze.put("triggerAtEpochMs", triggerMs);
            snooze.put("deliveryMode", normalizeMode(deliveryMode));
            snooze.put("snoozeDurationMinutes", safeMins);
            if (customSoundUri != null && !customSoundUri.isEmpty()) snooze.put("customSoundUri", customSoundUri);
            if (soundPreset != null && !soundPreset.isEmpty()) snooze.put("soundPreset", soundPreset);
            if (vibrationPattern != null && !vibrationPattern.isEmpty()) snooze.put("vibrationPattern", vibrationPattern);
            if (note != null && !note.isEmpty()) snooze.put("note", note);

            SharedPreferences dp = prefs(context);
            JSONObject snoozes = loadJsonObject(dp, KEY_SNOOZES_JSON);
            snoozes.put(cleanId, snooze);
            dp.edit().putString(KEY_SNOOZES_JSON, snoozes.toString()).apply();

            schedulePendingIntent(context, cleanId, snooze, triggerMs, true);
        } catch (Exception e) {
            Log.e(TAG, "Failed to schedule snooze: " + e.getMessage(), e);
        }
    }

    public static synchronized void syncAllReminders(Context context, JSONArray list) {
        SharedPreferences dp = prefs(context);
        JSONObject oldMap = loadJsonObject(dp, KEY_REMINDERS_JSON);
        JSONObject newMap = new JSONObject();

        if (list != null) {
            for (int i = 0; i < list.length(); i++) {
                JSONObject rem = list.optJSONObject(i);
                if (rem == null) continue;
                String id = rem.optString("id", "").trim();
                if (id.isEmpty()) continue;
                if (rem.optBoolean("enabled", true)) {
                    try {
                        newMap.put(id, rem);
                    } catch (Exception ignored) {}
                }
            }
        }

        // Cancel alarms that were removed or disabled
        Iterator<String> oldKeys = oldMap.keys();
        while (oldKeys.hasNext()) {
            String oldId = oldKeys.next();
            if (!newMap.has(oldId)) {
                cancelAlarmOnly(context, oldId, false);
            }
        }

        dp.edit().putString(KEY_REMINDERS_JSON, newMap.toString()).apply();
        rescheduleAll(context, 0L);
    }

    public static synchronized void rescheduleSingleIfRecurring(Context context, String id, long minLeadMs) {
        if (id == null || id.trim().isEmpty()) return;
        SharedPreferences dp = prefs(context);
        JSONObject map = loadJsonObject(dp, KEY_REMINDERS_JSON);
        JSONObject rem = map.optJSONObject(id);
        if (rem == null) return;

        long now = System.currentTimeMillis();
        long nextTrigger = computeNextTriggerMs(rem, now, minLeadMs);
        if (nextTrigger > now + minLeadMs) {
            schedulePendingIntent(context, id, rem, nextTrigger, false);
        } else if (rem.optLong("triggerAtEpochMs", 0L) > 0 && !isRecurring(rem)) {
            // One-shot completed/fired
            map.remove(id);
            dp.edit().putString(KEY_REMINDERS_JSON, map.toString()).apply();
        }
    }

    public static synchronized int rescheduleAll(Context context, long minLeadMs) {
        SharedPreferences dp = prefs(context);
        long now = System.currentTimeMillis();
        int scheduledCount = 0;

        JSONObject map = loadJsonObject(dp, KEY_REMINDERS_JSON);
        boolean mapChanged = false;
        Iterator<String> keys = map.keys();
        JSONArray toRemove = new JSONArray();
        while (keys.hasNext()) {
            String id = keys.next();
            JSONObject rem = map.optJSONObject(id);
            if (rem == null || !rem.optBoolean("enabled", true)) {
                toRemove.put(id);
                cancelAlarmOnly(context, id, false);
                continue;
            }
            long nextMs = computeNextTriggerMs(rem, now, minLeadMs);
            if (nextMs > now + minLeadMs) {
                if (schedulePendingIntent(context, id, rem, nextMs, false)) {
                    scheduledCount++;
                }
            } else if (!isRecurring(rem)) {
                toRemove.put(id);
                cancelAlarmOnly(context, id, false);
            }
        }
        for (int i = 0; i < toRemove.length(); i++) {
            map.remove(toRemove.optString(i));
            mapChanged = true;
        }

        // Reschedule active snoozes
        JSONObject snoozes = loadJsonObject(dp, KEY_SNOOZES_JSON);
        boolean snoozeChanged = false;
        Iterator<String> sKeys = snoozes.keys();
        JSONArray expiredSnoozes = new JSONArray();
        while (sKeys.hasNext()) {
            String id = sKeys.next();
            JSONObject sn = snoozes.optJSONObject(id);
            if (sn == null) {
                expiredSnoozes.put(id);
                continue;
            }
            long triggerMs = sn.optLong("triggerAtEpochMs", 0L);
            if (triggerMs > now - 60_000L) {
                long adjusted = Math.max(triggerMs, now + 5_000L);
                if (schedulePendingIntent(context, id, sn, adjusted, true)) {
                    scheduledCount++;
                }
            } else {
                expiredSnoozes.put(id);
            }
        }
        for (int i = 0; i < expiredSnoozes.length(); i++) {
            snoozes.remove(expiredSnoozes.optString(i));
            snoozeChanged = true;
        }

        if (mapChanged || snoozeChanged) {
            SharedPreferences.Editor editor = dp.edit();
            if (mapChanged) editor.putString(KEY_REMINDERS_JSON, map.toString());
            if (snoozeChanged) editor.putString(KEY_SNOOZES_JSON, snoozes.toString());
            editor.apply();
        }
        return scheduledCount;
    }

    public static boolean scheduleOneShotTest(Context context, String mode, String title) {
        String cleanMode = normalizeMode(mode);
        String id = "__bq_test_" + cleanMode + "_" + System.currentTimeMillis();
        long triggerMs = System.currentTimeMillis() + 2_000L;
        try {
            JSONObject obj = new JSONObject();
            obj.put("id", id);
            obj.put("title", (title == null || title.trim().isEmpty()) ? "BloomQuest Alarm Test" : title.trim());
            obj.put("triggerAtEpochMs", triggerMs);
            obj.put("deliveryMode", cleanMode);
            obj.put("snoozeDurationMinutes", 5);
            obj.put("type", "test");
            return schedulePendingIntent(context, id, obj, triggerMs, false);
        } catch (Exception e) {
            Log.e(TAG, "Test schedule failed: " + e.getMessage(), e);
            return false;
        }
    }

    public static synchronized void enqueueActionEvent(
        Context context,
        String action,
        String alertId,
        int snoozeMinutes,
        String frictionReason
    ) {
        if (alertId == null || alertId.trim().isEmpty()) return;
        try {
            JSONObject ev = new JSONObject();
            ev.put("action", action);
            ev.put("alertId", alertId.trim());
            if (snoozeMinutes > 0) ev.put("snoozeMinutes", snoozeMinutes);
            if (frictionReason != null && !frictionReason.trim().isEmpty()) {
                ev.put("frictionReason", frictionReason.trim());
            }
            ev.put("timestamp", System.currentTimeMillis());

            SharedPreferences dp = prefs(context);
            JSONArray arr = loadJsonArray(dp, KEY_PENDING_ACTIONS);
            arr.put(ev);
            // Keep max 50 recent events
            if (arr.length() > 50) {
                JSONArray trimmed = new JSONArray();
                for (int i = arr.length() - 50; i < arr.length(); i++) {
                    trimmed.put(arr.get(i));
                }
                arr = trimmed;
            }
            dp.edit().putString(KEY_PENDING_ACTIONS, arr.toString()).apply();

            Intent jsBroadcast = new Intent(ACTION_DISPATCH_JS_EVENT);
            jsBroadcast.setPackage(context.getPackageName());
            jsBroadcast.putExtra("eventJson", ev.toString());
            context.sendBroadcast(jsBroadcast);
        } catch (Exception e) {
            Log.w(TAG, "Failed to queue native action event: " + e.getMessage());
        }
    }

    public static synchronized JSONArray consumePendingActionEvents(Context context) {
        SharedPreferences dp = prefs(context);
        JSONArray arr = loadJsonArray(dp, KEY_PENDING_ACTIONS);
        if (arr.length() > 0) {
            dp.edit().remove(KEY_PENDING_ACTIONS).apply();
        }
        return arr;
    }

    public static boolean canScheduleExactAlarms(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return am.canScheduleExactAlarms();
        }
        return true;
    }

    public static boolean canUseFullScreenIntent(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            return nm != null && nm.canUseFullScreenIntent();
        }
        return true;
    }

    public static String normalizeMode(String raw) {
        if (raw == null) return "normal";
        String lower = raw.trim().toLowerCase(Locale.US);
        return ("hard".equals(lower) || "intrusive".equals(lower)) ? "hard" : "normal";
    }

    public static int requestCodeFor(String id, boolean isSnooze) {
        String key = isSnooze ? ("snooze:" + id) : id;
        return key.hashCode() & 0x7fffffff;
    }

    public static int notificationIdFor(String id, boolean isSnooze) {
        return (requestCodeFor(id, isSnooze) % 900_000) + 1000;
    }

    private static boolean isRecurring(JSONObject rem) {
        JSONArray days = rem.optJSONArray("days");
        if (days != null && days.length() > 0) return true;
        int interval = rem.optInt("intervalDays", 1);
        if (interval > 1) return true;
        JSONArray slots = rem.optJSONArray("timeSlots");
        if (slots != null && slots.length() > 0) return true;
        String time = rem.optString("time", "");
        long explicit = rem.optLong("triggerAtEpochMs", 0L);
        return !time.isEmpty() && explicit <= 0L;
    }

    public static long computeNextTriggerMs(JSONObject rem, long nowMs, long minLeadMs) {
        long minTarget = nowMs + Math.max(0L, minLeadMs);
        long explicit = rem.optLong("triggerAtEpochMs", 0L);

        if (!isRecurring(rem)) {
            return explicit >= minTarget ? explicit : -1L;
        }

        // Gather time slots ("HH:mm")
        java.util.List<int[]> slots = new java.util.ArrayList<>();
        JSONArray slotsArr = rem.optJSONArray("timeSlots");
        if (slotsArr != null && slotsArr.length() > 0) {
            for (int i = 0; i < slotsArr.length(); i++) {
                int[] hm = parseHourMinute(slotsArr.optString(i, ""));
                if (hm != null) slots.add(hm);
            }
        }
        if (slots.isEmpty()) {
            int[] hm = parseHourMinute(rem.optString("time", ""));
            if (hm != null) slots.add(hm);
        }

        if (slots.isEmpty()) {
            return explicit >= minTarget ? explicit : -1L;
        }

        JSONArray daysArr = rem.optJSONArray("days");
        java.util.Set<Integer> allowedDays = null;
        if (daysArr != null && daysArr.length() > 0) {
            allowedDays = new java.util.HashSet<>();
            for (int i = 0; i < daysArr.length(); i++) {
                allowedDays.add(daysArr.optInt(i, -1));
            }
        }

        int intervalDays = Math.max(1, rem.optInt("intervalDays", 1));
        String startDateStr = rem.optString("startDate", "");
        long startDayEpochDays = parseEpochDays(startDateStr);

        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(nowMs);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        long earliest = Long.MAX_VALUE;
        for (int dayOffset = 0; dayOffset <= 400; dayOffset++) {
            Calendar dayCal = (Calendar) cal.clone();
            dayCal.add(Calendar.DAY_OF_YEAR, dayOffset);

            // JS day index: 0=Sun..6=Sat matches Calendar.SUNDAY (1) - 1
            int jsDow = dayCal.get(Calendar.DAY_OF_WEEK) - 1;
            if (allowedDays != null && !allowedDays.contains(jsDow)) {
                continue;
            }
            if (intervalDays > 1 && startDayEpochDays > 0) {
                long dayIndex = toLocalEpochDays(dayCal);
                if (dayIndex < startDayEpochDays || ((dayIndex - startDayEpochDays) % intervalDays) != 0) {
                    continue;
                }
            }

            for (int[] hm : slots) {
                Calendar candidate = (Calendar) dayCal.clone();
                candidate.set(Calendar.HOUR_OF_DAY, hm[0]);
                candidate.set(Calendar.MINUTE, hm[1]);
                long ts = candidate.getTimeInMillis();
                if (ts >= minTarget && ts < earliest) {
                    earliest = ts;
                }
            }
            if (earliest != Long.MAX_VALUE) {
                return earliest;
            }
        }
        return -1L;
    }

    private static int[] parseHourMinute(String hhmm) {
        if (hhmm == null) return null;
        String[] parts = hhmm.trim().split(":");
        if (parts.length != 2) return null;
        try {
            int h = Math.max(0, Math.min(23, Integer.parseInt(parts[0])));
            int m = Math.max(0, Math.min(59, Integer.parseInt(parts[1])));
            return new int[]{h, m};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static long parseEpochDays(String yyyyMmDd) {
        if (yyyyMmDd == null || yyyyMmDd.length() != 10) return -1L;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Date d = sdf.parse(yyyyMmDd);
            if (d == null) return -1L;
            Calendar c = Calendar.getInstance();
            c.setTime(d);
            return toLocalEpochDays(c);
        } catch (Exception e) {
            return -1L;
        }
    }

    private static long toLocalEpochDays(Calendar c) {
        Calendar utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
        utc.clear();
        utc.set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        return utc.getTimeInMillis() / 86_400_000L;
    }

    public static boolean schedulePendingIntent(
        Context context,
        String id,
        JSONObject data,
        long triggerMs,
        boolean isSnooze
    ) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return false;

        String title = data.optString("title", data.optString("name", "BloomQuest Reminder"));
        if (title.trim().isEmpty()) title = "BloomQuest Reminder";
        String mode = normalizeMode(data.optString("deliveryMode", "normal"));
        String note = data.optString("note", "");
        String type = data.optString("type", "reminder");
        int snoozeMins = Math.max(1, Math.min(180, data.optInt("snoozeDurationMinutes", 10)));
        String soundPreset = data.optString("soundPreset", "default");
        String customSoundUri = data.optString("customSoundUri", "");
        String vibrationPattern = data.optString("vibrationPattern", "hard".equals(mode) ? "sos" : "pulse");

        int reqCode = requestCodeFor(id, isSnooze);
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(ACTION_TRIGGER_ALARM);
        intent.addFlags(Intent.FLAG_RECEIVER_FOREGROUND);
        intent.putExtra("id", id);
        intent.putExtra("blockId", id);
        intent.putExtra("title", title);
        intent.putExtra("deliveryMode", mode);
        intent.putExtra("note", note);
        intent.putExtra("type", type);
        intent.putExtra("snoozeDurationMinutes", snoozeMins);
        intent.putExtra("soundPreset", soundPreset);
        intent.putExtra("customSoundUri", customSoundUri);
        intent.putExtra("vibrationPattern", vibrationPattern);
        intent.putExtra("isSnooze", isSnooze);
        intent.putExtra("plannedTriggerMs", triggerMs);

        PendingIntent triggerPi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        boolean canExact = canScheduleExactAlarms(context);
        try {
            if ("hard".equals(mode) && canExact && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                Intent showIntent = new Intent(context, MainActivity.class);
                showIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                PendingIntent showPi = PendingIntent.getActivity(
                    context,
                    (reqCode + 10_000) & 0x7fffffff,
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(triggerMs, showPi), triggerPi);
            } else if (canExact) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, triggerPi);
                } else {
                    am.setExact(AlarmManager.RTC_WAKEUP, triggerMs, triggerPi);
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, triggerPi);
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, triggerMs, triggerPi);
                }
            }
            return true;
        } catch (SecurityException sec) {
            Log.w(TAG, "Exact alarm denied, falling back to inexact: " + sec.getMessage());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, triggerPi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, triggerMs, triggerPi);
            }
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Error scheduling alarm for " + id + ": " + e.getMessage(), e);
            return false;
        }
    }

    private static void cancelAlarmOnly(Context context, String id, boolean isSnooze) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        int reqCode = requestCodeFor(id, isSnooze);
        Intent intent = new Intent(context, AlarmReceiver.class);
        intent.setAction(ACTION_TRIGGER_ALARM);
        PendingIntent existing = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );
        if (existing != null) {
            am.cancel(existing);
            existing.cancel();
        }
    }
}
