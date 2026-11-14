package com.bloomquest.app;

import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.media.AudioAttributes;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.view.WindowManager;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.TextView;
import android.widget.Button;

public class AlarmActivity extends AppCompatActivity {
    private static final String TAG = "BloomQuestAlarmActivity";
    private Ringtone alarmRingtone;
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "AlarmActivity created");

        // 1. Set window flags to show over lock screen and turn on display
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);

            KeyguardManager keyguardManager = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
            if (keyguardManager != null) {
                keyguardManager.requestDismissKeyguard(this, null);
            }
        } else {
            getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED |
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            );
        }

        // 2. Inflate layout
        int layoutId = getResources().getIdentifier("activity_alarm", "layout", getPackageName());
        if (layoutId != 0) {
            setContentView(layoutId);
        } else {
            Log.e(TAG, "activity_alarm layout not found, using programmatically built fallback");
            android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
            layout.setOrientation(android.widget.LinearLayout.VERTICAL);
            layout.setPadding(48, 96, 48, 48);
            layout.setBackgroundColor(0xFF1C2419);

            TextView titleView = new TextView(this);
            titleView.setId(android.R.id.text1);
            titleView.setTextSize(24);
            titleView.setTextColor(0xFFF4F7F2);
            titleView.setText("Time Block Alert");
            layout.addView(titleView);

            Button dismissBtn = new Button(this);
            dismissBtn.setId(android.R.id.button1);
            dismissBtn.setText("Dismiss");
            layout.addView(dismissBtn);

            setContentView(layout);
        }

        // 3. Extract data from intent
        String title = getIntent().getStringExtra("title");
        String blockId = getIntent().getStringExtra("blockId");

        Log.d(TAG, "Displaying alarm for block: " + blockId + ", title: " + title);

        // 4. Set title text
        int titleId = getResources().getIdentifier("alarmTitle", "id", getPackageName());
        if (titleId != 0) {
            TextView titleView = findViewById(titleId);
            if (titleView != null) {
                titleView.setText(title != null && !title.isEmpty() ? title : "Time Block Alert");
            }
        } else {
            TextView titleView = findViewById(android.R.id.text1);
            if (titleView != null) {
                titleView.setText(title != null && !title.isEmpty() ? title : "Time Block Alert");
            }
        }

        // 5. Set dismiss button action
        int dismissId = getResources().getIdentifier("dismissBtn", "id", getPackageName());
        if (dismissId != 0) {
            Button dismissBtn = findViewById(dismissId);
            if (dismissBtn != null) {
                dismissBtn.setOnClickListener(v -> handleDismiss(blockId));
            }
        } else {
            Button dismissBtn = findViewById(android.R.id.button1);
            if (dismissBtn != null) {
                dismissBtn.setOnClickListener(v -> handleDismiss(blockId));
            }
        }

        startAlarmSoundAndVibration();
    }

    private void startAlarmSoundAndVibration() {
        try {
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (alarmUri == null) {
                alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            }
            if (alarmUri != null) {
                alarmRingtone = RingtoneManager.getRingtone(getApplicationContext(), alarmUri);
                if (alarmRingtone != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                        alarmRingtone.setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build());
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        alarmRingtone.setLooping(true);
                    }
                    alarmRingtone.play();
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to start alarm ringtone: " + e.getMessage());
        }

        try {
            vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                long[] pattern = new long[]{0, 500, 300, 500, 300};
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0));
                } else {
                    vibrator.vibrate(pattern, 0);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "Unable to start alarm vibration: " + e.getMessage());
        }
    }

    private void stopAlarmSoundAndVibration() {
        try {
            if (alarmRingtone != null && alarmRingtone.isPlaying()) {
                alarmRingtone.stop();
            }
        } catch (Exception ignored) {}
        try {
            if (vibrator != null) {
                vibrator.cancel();
            }
        } catch (Exception ignored) {}
    }

    private void handleDismiss(String blockId) {
        Log.d(TAG, "Dismiss button clicked for block: " + blockId);
        stopAlarmSoundAndVibration();
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null && blockId != null) {
            int notifId = blockId.hashCode() & 0x7fffffff;
            nm.cancel(notifId);
        }
        finish();
    }

    @Override
    protected void onDestroy() {
        stopAlarmSoundAndVibration();
        super.onDestroy();
        Log.d(TAG, "AlarmActivity destroyed");
    }
}
