package com.bloomquest.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;

import androidx.core.app.NotificationCompat;

/**
 * Foreground Service owning hard-alarm sound, crescendo ramp, vibration, wakelock, and
 * auto-timeout so audio continues reliably across screen locks and Activity transitions.
 */
public class AlarmRingingService extends Service {
    private static final String TAG = "BloomQuestRingingSvc";

    public static final String CMD_START = "com.bloomquest.app.ring.START";
    public static final String CMD_SILENCE = "com.bloomquest.app.ring.SILENCE";
    public static final String CMD_RESUME = "com.bloomquest.app.ring.RESUME";
    public static final String CMD_STOP = "com.bloomquest.app.ring.STOP";

    private static final long AUTO_TIMEOUT_MS = 5L * 60L * 1000L;
    private static final long CRESCENDO_MS = 6_000L;

    public static volatile boolean isRinging = false;
    public static volatile boolean isSilenced = false;
    public static volatile String activeAlertId = null;

    private PowerManager.WakeLock wakeLock;
    private Handler mainHandler;
    private HandlerThread audioThread;
    private Handler audioHandler;
    private MediaPlayer mediaPlayer;
    private Vibrator vibrator;

    private String currentId = "alarm";
    private String currentTitle = "BloomQuest Hard Alarm";
    private String currentNote = "";
    private String currentMode = "hard";
    private int currentSnoozeMins = 10;
    private String currentCustomSoundUri = "";
    private String currentSoundPreset = "default";
    private String currentVibrationPattern = "sos";
    private int currentNotifId = 1001;
    private boolean currentIsSnooze = false;

    private final Runnable timeoutRunnable = this::handleAutoTimeout;

    public static Intent buildStartIntent(Context context, Intent source) {
        Intent svc = new Intent(context, AlarmRingingService.class);
        svc.setAction(CMD_START);
        if (source != null) {
            svc.putExtras(source);
        }
        return svc;
    }

    public static void silenceOnly(Context context) {
        Intent svc = new Intent(context, AlarmRingingService.class);
        svc.setAction(CMD_SILENCE);
        try {
            context.startService(svc);
        } catch (Exception ignored) {}
    }

    public static void resumeRinging(Context context) {
        Intent svc = new Intent(context, AlarmRingingService.class);
        svc.setAction(CMD_RESUME);
        try {
            context.startService(svc);
        } catch (Exception ignored) {}
    }

    public static void stopRinging(Context context) {
        isRinging = false;
        isSilenced = false;
        activeAlertId = null;
        Intent svc = new Intent(context, AlarmRingingService.class);
        svc.setAction(CMD_STOP);
        try {
            context.startService(svc);
        } catch (Exception ignored) {
            try {
                context.stopService(new Intent(context, AlarmRingingService.class));
            } catch (Exception ignored2) {}
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        mainHandler = new Handler(Looper.getMainLooper());
        audioThread = new HandlerThread("BloomQuestAlarmAudio");
        audioThread.start();
        audioHandler = new Handler(audioThread.getLooper());
        ensureChannels(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : CMD_START;
        if (CMD_STOP.equals(action)) {
            cleanupAndStop(false);
            return START_NOT_STICKY;
        }
        if (CMD_SILENCE.equals(action)) {
            isSilenced = true;
            stopAudioAndVibration();
            return START_NOT_STICKY;
        }
        if (CMD_RESUME.equals(action)) {
            isSilenced = false;
            startAudioAndVibration();
            return START_NOT_STICKY;
        }

        if (intent != null) {
            String rawId = intent.getStringExtra("id");
            if (rawId == null || rawId.isEmpty()) rawId = intent.getStringExtra("blockId");
            currentId = (rawId != null && !rawId.isEmpty()) ? rawId : "alarm";
            String t = intent.getStringExtra("title");
            currentTitle = (t != null && !t.trim().isEmpty()) ? t.trim() : "BloomQuest Hard Alarm";
            String n = intent.getStringExtra("note");
            currentNote = n != null ? n : "";
            currentMode = AlarmStorage.normalizeMode(intent.getStringExtra("deliveryMode"));
            currentSnoozeMins = Math.max(1, Math.min(180, intent.getIntExtra("snoozeDurationMinutes", 10)));
            currentCustomSoundUri = intent.getStringExtra("customSoundUri");
            if (currentCustomSoundUri == null) currentCustomSoundUri = "";
            currentSoundPreset = intent.getStringExtra("soundPreset");
            if (currentSoundPreset == null) currentSoundPreset = "default";
            currentVibrationPattern = intent.getStringExtra("vibrationPattern");
            if (currentVibrationPattern == null) currentVibrationPattern = "sos";
            currentIsSnooze = intent.getBooleanExtra("isSnooze", false);
            currentNotifId = AlarmStorage.notificationIdFor(currentId, currentIsSnooze);
        }

        activeAlertId = currentId;
        isRinging = true;
        isSilenced = false;

        acquireWakeLock();
        Notification fgNotif = buildOngoingAlarmNotification();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(currentNotifId, fgNotif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(currentNotifId, fgNotif);
        }

        mainHandler.removeCallbacks(timeoutRunnable);
        mainHandler.postDelayed(timeoutRunnable, AUTO_TIMEOUT_MS);

        startAudioAndVibration();

        // Also attempt immediate lockscreen activity launch (guarded by FSI notification fallback)
        try {
            startActivity(buildAlarmActivityIntent());
        } catch (Exception e) {
            Log.d(TAG, "Direct activity start deferred to FullScreenIntent notification: " + e.getMessage());
        }

        return START_NOT_STICKY;
    }

    private void acquireWakeLock() {
        try {
            if (wakeLock != null && wakeLock.isHeld()) {
                wakeLock.release();
            }
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BloomQuest::AlarmServiceWakeLock");
                wakeLock.setReferenceCounted(false);
                wakeLock.acquire(AUTO_TIMEOUT_MS + 30_000L);
            }
        } catch (Exception e) {
            Log.w(TAG, "WakeLock acquire error: " + e.getMessage());
        }
    }

    private void startAudioAndVibration() {
        audioHandler.post(() -> {
            stopMediaPlayerOnly();
            Uri targetUri = null;
            if (currentCustomSoundUri != null && !currentCustomSoundUri.trim().isEmpty()) {
                try {
                    targetUri = Uri.parse(currentCustomSoundUri.trim());
                } catch (Exception ignored) {
                    targetUri = null;
                }
            }
            if (!tryPlayUri(targetUri)) {
                Uri defaultAlarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (defaultAlarm == null) {
                    defaultAlarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE);
                }
                if (defaultAlarm == null) {
                    defaultAlarm = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                }
                tryPlayUri(defaultAlarm);
            }
        });

        try {
            Vibrator vib;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                VibratorManager vm = (VibratorManager) getSystemService(VIBRATOR_MANAGER_SERVICE);
                vib = vm != null ? vm.getDefaultVibrator() : null;
            } else {
                vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            }
            vibrator = vib;
            if (vib != null && vib.hasVibrator()) {
                long[] pattern = "gentle".equalsIgnoreCase(currentVibrationPattern)
                    ? new long[]{0, 250, 500, 250, 700}
                    : new long[]{0, 500, 250, 500, 250, 800};
                AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vib.vibrate(VibrationEffect.createWaveform(pattern, 0), attrs);
                } else {
                    vib.vibrate(pattern, 0, attrs);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Vibration start error: " + e.getMessage());
        }
    }

    private boolean tryPlayUri(Uri uri) {
        if (uri == null) return false;
        MediaPlayer mp = null;
        try {
            mp = new MediaPlayer();
            AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
            mp.setAudioAttributes(attrs);
            mp.setDataSource(getApplicationContext(), uri);
            mp.setLooping(true);
            mp.setVolume(0.2f, 0.2f);
            mp.prepare();
            mp.start();
            mediaPlayer = mp;
            scheduleVolumeRamp(mp);
            return true;
        } catch (Exception e) {
            Log.w(TAG, "Audio playback failed for URI (" + uri + "): " + e.getMessage());
            if (mp != null) {
                try { mp.release(); } catch (Exception ignored) {}
            }
            return false;
        }
    }

    private void scheduleVolumeRamp(MediaPlayer targetPlayer) {
        final int steps = 12;
        final long interval = CRESCENDO_MS / steps;
        for (int i = 1; i <= steps; i++) {
            final float vol = Math.min(1.0f, 0.2f + (0.8f * i / steps));
            audioHandler.postDelayed(() -> {
                try {
                    if (mediaPlayer == targetPlayer && !isSilenced && targetPlayer.isPlaying()) {
                        targetPlayer.setVolume(vol, vol);
                    }
                } catch (Exception ignored) {}
            }, i * interval);
        }
    }

    private void stopAudioAndVibration() {
        audioHandler.removeCallbacksAndMessages(null);
        audioHandler.post(this::stopMediaPlayerOnly);
        try {
            if (vibrator != null) {
                vibrator.cancel();
            }
        } catch (Exception ignored) {}
    }

    private void stopMediaPlayerOnly() {
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) mediaPlayer.stop();
            } catch (Exception ignored) {}
            try {
                mediaPlayer.release();
            } catch (Exception ignored) {}
            mediaPlayer = null;
        }
    }

    private void handleAutoTimeout() {
        Log.w(TAG, "Alarm auto-timed out after 5m: " + currentId);
        postMissedNotification();
        cleanupAndStop(true);
    }

    private void postMissedNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            Intent openIntent = new Intent(this, MainActivity.class);
            openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent openPi = PendingIntent.getActivity(
                this,
                (currentNotifId + 50_000) & 0x7fffffff,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            Notification notif = new NotificationCompat.Builder(this, AlarmStorage.CHANNEL_MISSED_ALARMS)
                .setSmallIcon(R.drawable.ic_stat_bloomquest)
                .setContentTitle("Missed alarm: " + currentTitle)
                .setContentText("Alarm timed out after 5 minutes without response.")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .build();
            nm.notify((currentNotifId + 100_000) & 0x7fffffff, notif);
        } catch (Exception ignored) {}
    }

    private void cleanupAndStop(boolean timedOut) {
        isRinging = false;
        isSilenced = false;
        activeAlertId = null;
        mainHandler.removeCallbacks(timeoutRunnable);
        stopAudioAndVibration();
        if (wakeLock != null && wakeLock.isHeld()) {
            try { wakeLock.release(); } catch (Exception ignored) {}
        }
        Intent stopped = new Intent(AlarmStorage.ACTION_ALARM_RINGING_STOPPED);
        stopped.setPackage(getPackageName());
        stopped.putExtra("timedOut", timedOut);
        sendBroadcast(stopped);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE);
        } else {
            stopForeground(true);
        }
        stopSelf();
    }

    private Intent buildAlarmActivityIntent() {
        Intent activityIntent = new Intent(this, AlarmActivity.class);
        activityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activityIntent.putExtra("id", currentId);
        activityIntent.putExtra("blockId", currentId);
        activityIntent.putExtra("title", currentTitle);
        activityIntent.putExtra("note", currentNote);
        activityIntent.putExtra("deliveryMode", currentMode);
        activityIntent.putExtra("snoozeDurationMinutes", currentSnoozeMins);
        activityIntent.putExtra("customSoundUri", currentCustomSoundUri);
        activityIntent.putExtra("soundPreset", currentSoundPreset);
        activityIntent.putExtra("vibrationPattern", currentVibrationPattern);
        activityIntent.putExtra("notifId", currentNotifId);
        return activityIntent;
    }

    private Notification buildOngoingAlarmNotification() {
        PendingIntent fullScreenPi = PendingIntent.getActivity(
            this,
            (currentNotifId + 20_000) & 0x7fffffff,
            buildAlarmActivityIntent(),
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        PendingIntent donePi = buildReceiverActionPi(AlarmStorage.ACTION_MARK_DONE, currentNotifId + 30_000);
        PendingIntent snoozePi = buildReceiverActionPi(AlarmStorage.ACTION_SNOOZE, currentNotifId + 40_000);
        PendingIntent dismissPi = buildReceiverActionPi(AlarmStorage.ACTION_DISMISS, currentNotifId + 50_000);

        String body = (currentNote != null && !currentNote.isEmpty())
            ? currentNote
            : "Hard lockscreen alarm active. Tap to complete or log friction.";

        return new NotificationCompat.Builder(this, AlarmStorage.CHANNEL_HARD_ALARMS)
            .setSmallIcon(R.drawable.ic_stat_bloomquest)
            .setContentTitle(currentTitle)
            .setContentText(body)
            .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, "Done (+20 XP)", donePi)
            .addAction(0, "Snooze " + currentSnoozeMins + "m", snoozePi)
            .addAction(0, "Dismiss", dismissPi)
            .build();
    }

    private PendingIntent buildReceiverActionPi(String actionName, int reqCode) {
        Intent act = new Intent(this, AlarmReceiver.class);
        act.setAction(actionName);
        act.putExtra("id", currentId);
        act.putExtra("blockId", currentId);
        act.putExtra("title", currentTitle);
        act.putExtra("note", currentNote);
        act.putExtra("deliveryMode", currentMode);
        act.putExtra("snoozeDurationMinutes", currentSnoozeMins);
        act.putExtra("customSoundUri", currentCustomSoundUri);
        act.putExtra("soundPreset", currentSoundPreset);
        act.putExtra("vibrationPattern", currentVibrationPattern);
        act.putExtra("notifId", currentNotifId);
        act.putExtra("isSnooze", currentIsSnooze);
        return PendingIntent.getBroadcast(
            this,
            reqCode & 0x7fffffff,
            act,
            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    public static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = (NotificationManager) context.getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;

        if (nm.getNotificationChannel(AlarmStorage.CHANNEL_HARD_ALARMS) == null) {
            NotificationChannel hard = new NotificationChannel(
                AlarmStorage.CHANNEL_HARD_ALARMS,
                "Hard Lockscreen Alarms",
                NotificationManager.IMPORTANCE_HIGH
            );
            hard.setDescription("Critical BloomQuest alarms that wake the screen and ring persistently.");
            hard.setSound(null, null); // Sound owned by AlarmRingingService
            hard.enableVibration(false);
            hard.setBypassDnd(true);
            hard.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(hard);
        }

        if (nm.getNotificationChannel(AlarmStorage.CHANNEL_NORMAL_REMINDERS) == null) {
            NotificationChannel normal = new NotificationChannel(
                AlarmStorage.CHANNEL_NORMAL_REMINDERS,
                "Daily Practice Reminders",
                NotificationManager.IMPORTANCE_HIGH
            );
            normal.setDescription("Standard practice and self-care reminders.");
            normal.enableVibration(true);
            normal.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
            nm.createNotificationChannel(normal);
        }

        if (nm.getNotificationChannel(AlarmStorage.CHANNEL_MISSED_ALARMS) == null) {
            NotificationChannel missed = new NotificationChannel(
                AlarmStorage.CHANNEL_MISSED_ALARMS,
                "Missed Alarms",
                NotificationManager.IMPORTANCE_HIGH
            );
            missed.setDescription("Alerts when an alarm timed out without response.");
            nm.createNotificationChannel(missed);
        }
    }

    @Override
    public void onDestroy() {
        isRinging = false;
        isSilenced = false;
        activeAlertId = null;
        if (mainHandler != null) mainHandler.removeCallbacks(timeoutRunnable);
        stopAudioAndVibration();
        if (audioThread != null) {
            audioThread.quitSafely();
        }
        if (wakeLock != null && wakeLock.isHeld()) {
            try { wakeLock.release(); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
