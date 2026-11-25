package com.bloomquest.app;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

/**
 * Lockscreen full-screen alarm UI for Capacitor BloomQuest.
 * Audio and vibration are owned by AlarmRingingService; this Activity sends mute/resume/stop
 * commands and queues user actions (complete/snooze/dismiss + frictionReason) back to JS.
 */
public class AlarmActivity extends AppCompatActivity {
    private static final String TAG = "BloomQuestAlarmActivity";

    private String currentId = "alarm";
    private String currentTitle = "Time Block Alert";
    private String currentNote = "";
    private String currentMode = "hard";
    private int currentSnoozeMins = 10;
    private String currentCustomSoundUri = "";
    private String currentSoundPreset = "default";
    private String currentVibrationPattern = "sos";
    private int currentNotifId = 1001;
    private boolean isMuted = false;
    private boolean receiverRegistered = false;

    private Button muteToggleBtn;
    private Button snoozeBtn;
    private RadioGroup frictionRadioGroup;

    private final BroadcastReceiver stopBroadcastReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent != null && AlarmStorage.ACTION_ALARM_RINGING_STOPPED.equals(intent.getAction())) {
                finish();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setVolumeControlStream(AudioManager.STREAM_ALARM);
        configureLockScreenWindowFlags();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Keep alarm screen active until explicit user action
            }
        });

        setContentView(R.layout.activity_alarm);

        extractExtras(getIntent());
        isMuted = AlarmRingingService.isSilenced;

        // Ensure service is active if launched directly
        if (!AlarmRingingService.isRinging) {
            try {
                ContextCompat.startForegroundService(
                    getApplicationContext(),
                    AlarmRingingService.buildStartIntent(getApplicationContext(), getIntent())
                );
            } catch (Exception e) {
                Log.w(TAG, "Unable to ensure AlarmRingingService from Activity: " + e.getMessage());
            }
        }

        bindUi();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        extractExtras(intent);
        isMuted = AlarmRingingService.isSilenced;
        bindUi();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                stopBroadcastReceiver,
                new IntentFilter(AlarmStorage.ACTION_ALARM_RINGING_STOPPED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            );
            receiverRegistered = true;
        }
    }

    @Override
    protected void onStop() {
        if (receiverRegistered) {
            try {
                unregisterReceiver(stopBroadcastReceiver);
            } catch (Exception ignored) {}
            receiverRegistered = false;
        }
        super.onStop();
    }

    private void configureLockScreenWindowFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            );
        } else {
            getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    | WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            );
        }
    }

    private void extractExtras(Intent intent) {
        if (intent == null) return;
        String rawId = intent.getStringExtra("id");
        if (rawId == null || rawId.trim().isEmpty()) rawId = intent.getStringExtra("blockId");
        currentId = (rawId != null && !rawId.trim().isEmpty()) ? rawId.trim() : "alarm";

        String t = intent.getStringExtra("title");
        currentTitle = (t != null && !t.trim().isEmpty()) ? t.trim() : "Time Block Alert";

        String n = intent.getStringExtra("note");
        currentNote = n != null ? n.trim() : "";

        currentMode = AlarmStorage.normalizeMode(intent.getStringExtra("deliveryMode"));
        currentSnoozeMins = Math.max(1, Math.min(180, intent.getIntExtra("snoozeDurationMinutes", 10)));
        currentCustomSoundUri = intent.getStringExtra("customSoundUri");
        if (currentCustomSoundUri == null) currentCustomSoundUri = "";
        currentSoundPreset = intent.getStringExtra("soundPreset");
        if (currentSoundPreset == null) currentSoundPreset = "default";
        currentVibrationPattern = intent.getStringExtra("vibrationPattern");
        if (currentVibrationPattern == null) currentVibrationPattern = "sos";
        currentNotifId = intent.getIntExtra("notifId", AlarmStorage.notificationIdFor(currentId, false));
    }

    private void bindUi() {
        TextView modeBadge = findViewById(R.id.alarmModeBadge);
        TextView titleView = findViewById(R.id.alarmTitle);
        TextView messageView = findViewById(R.id.alarmMessage);
        Button completeBtn = findViewById(R.id.completeBtn);
        muteToggleBtn = findViewById(R.id.muteToggleBtn);
        frictionRadioGroup = findViewById(R.id.frictionRadioGroup);
        snoozeBtn = findViewById(R.id.snoozeBtn);
        Button dismissBtn = findViewById(R.id.dismissBtn);

        if (modeBadge != null) {
            modeBadge.setText("hard".equals(currentMode) ? "ACTIVE HARD ALARM" : "ACTIVE REMINDER");
        }
        if (titleView != null) {
            titleView.setText(currentTitle);
        }
        if (messageView != null) {
            messageView.setText(!currentNote.isEmpty()
                ? currentNote
                : "Complete your scheduled action, or log friction before snoozing/dismissing.");
        }
        if (snoozeBtn != null) {
            snoozeBtn.setText("Snooze " + currentSnoozeMins + "m");
            snoozeBtn.setOnClickListener(v -> handleSnooze());
        }
        if (muteToggleBtn != null) {
            updateMuteLabel();
            muteToggleBtn.setOnClickListener(v -> toggleMute());
        }
        if (completeBtn != null) {
            completeBtn.setOnClickListener(v -> handleComplete());
        }
        if (dismissBtn != null) {
            dismissBtn.setOnClickListener(v -> handleDismiss());
        }
    }

    private void updateMuteLabel() {
        if (muteToggleBtn != null) {
            muteToggleBtn.setText(isMuted ? "Resume Alarm Sound" : "Silence Sound While Choosing");
        }
    }

    private void toggleMute() {
        isMuted = !isMuted;
        if (isMuted) {
            AlarmRingingService.silenceOnly(getApplicationContext());
        } else {
            AlarmRingingService.resumeRinging(getApplicationContext());
        }
        updateMuteLabel();
    }

    private String selectedFrictionReason() {
        if (frictionRadioGroup == null) return "low_energy";
        int checkedId = frictionRadioGroup.getCheckedRadioButtonId();
        if (checkedId == R.id.frictionNeedMoreTime) return "need_more_time";
        if (checkedId == R.id.frictionDistraction) return "environment_distraction";
        if (checkedId == R.id.frictionUrgentPriority) return "unexpected_emergency";
        return "low_energy";
    }

    private void clearNotification() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.cancel(currentNotifId);
        } catch (Exception ignored) {}
    }

    private void handleComplete() {
        AlarmRingingService.stopRinging(getApplicationContext());
        AlarmStorage.clearSnooze(getApplicationContext(), currentId);
        clearNotification();
        AlarmStorage.enqueueActionEvent(getApplicationContext(), "complete", currentId, 0, null);
        finish();
    }

    private void handleSnooze() {
        String reason = selectedFrictionReason();
        AlarmRingingService.stopRinging(getApplicationContext());
        clearNotification();
        AlarmStorage.scheduleSnooze(
            getApplicationContext(),
            currentId,
            currentTitle,
            currentSnoozeMins,
            currentMode,
            currentCustomSoundUri,
            currentSoundPreset,
            currentVibrationPattern,
            currentNote
        );
        AlarmStorage.enqueueActionEvent(getApplicationContext(), "snooze", currentId, currentSnoozeMins, reason);
        finish();
    }

    private void handleDismiss() {
        String reason = selectedFrictionReason();
        AlarmRingingService.stopRinging(getApplicationContext());
        AlarmStorage.clearSnooze(getApplicationContext(), currentId);
        clearNotification();
        AlarmStorage.enqueueActionEvent(getApplicationContext(), "dismiss", currentId, 0, reason);
        finish();
    }
}
