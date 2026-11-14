package com.example.selfcarehero.ui

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.selfcarehero.MainActivity
import com.example.selfcarehero.data.SelfCareRepository
import com.example.selfcarehero.utils.ReminderScheduler
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HardAlarmActivity : ComponentActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        configureWindowForLockscreen()

        val alertId = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_ID) ?: ""
        val alertName = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_NAME) ?: "Hard Alarm"
        val alertType = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_TYPE) ?: "custom"
        val timeSlot = intent.getStringExtra(ReminderScheduler.EXTRA_TIME_SLOT)?.ifBlank { null }
            ?: SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

        startAlarmSoundAndVibration()

        setContent {
            HardAlarmScreen(
                alertId = alertId,
                alertName = alertName,
                alertType = alertType,
                timeSlot = timeSlot,
                onDismiss = { frictionReason ->
                    stopAlarm()
                    dismissNotification(alertId)
                    ReminderScheduler.recordPendingAction(
                        context = applicationContext,
                        action = "dismiss",
                        alertId = alertId,
                        frictionReason = frictionReason
                    )
                    finish()
                },
                onSnooze = { minutes, frictionReason ->
                    stopAlarm()
                    dismissNotification(alertId)
                    ReminderScheduler.recordPendingAction(
                        context = applicationContext,
                        action = "snooze",
                        alertId = alertId,
                        snoozeMinutes = minutes,
                        frictionReason = frictionReason
                    )
                    ReminderScheduler.snoozeAlert(
                        context = applicationContext,
                        alertId = alertId,
                        alertName = alertName,
                        alertType = alertType,
                        snoozeMinutes = minutes,
                        deliveryMode = "hard",
                        customSoundUri = intent.getStringExtra(ReminderScheduler.EXTRA_CUSTOM_SOUND_URI)
                    )
                    finish()
                },
                onComplete = {
                    stopAlarm()
                    dismissNotification(alertId)
                    ReminderScheduler.recordPendingAction(
                        context = applicationContext,
                        action = "complete",
                        alertId = alertId
                    )
                    val repo = SelfCareRepository(applicationContext)
                    repo.handleAlertMarkDone(alertId)
                    finish()
                },
                onOpenApp = {
                    stopAlarm()
                    dismissNotification(alertId)
                    val mainIntent = Intent(applicationContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra("open_alert_id", alertId)
                        putExtra("open_alert_action", "open")
                    }
                    startActivity(mainIntent)
                    finish()
                }
            )
        }
    }

    private fun dismissNotification(alertId: String) {
        if (alertId.isBlank()) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(alertId.hashCode())
    }

    private fun configureWindowForLockscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun resolveAlarmUri(customAudioUriStr: String?): Uri {
        if (customAudioUriStr.isNullOrBlank()) {
            return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }

        // Handle Base64 audio data URIs by writing a cache file
        if (customAudioUriStr.startsWith("data:audio")) {
            val commaIdx = customAudioUriStr.indexOf(',')
            if (commaIdx > 0) {
                return try {
                    val header = customAudioUriStr.substring(0, commaIdx)
                    val base64Data = customAudioUriStr.substring(commaIdx + 1)
                    val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                    val ext = when {
                        header.contains("wav") -> "wav"
                        header.contains("ogg") -> "ogg"
                        header.contains("m4a") || header.contains("mp4") -> "m4a"
                        else -> "mp3"
                    }
                    val tempFile = File(cacheDir, "bloomquest_custom_alarm.$ext")
                    tempFile.writeBytes(bytes)
                    Uri.fromFile(tempFile)
                } catch (_: Exception) {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
            }
        }

        // Preset sound IDs or valid content/file URIs
        return when (customAudioUriStr) {
            "zen_bell", "tibetan_bell", "gentle_harp", "crystal_chime", "sine_chime" ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            "digital_pulse", "urgent_beacon", "digital_siren", "referee_whistle", "default" ->
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> try {
                val parsed = Uri.parse(customAudioUriStr)
                if (parsed.scheme in listOf("content", "file", "android.resource")) {
                    parsed
                } else {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }
            } catch (_: Exception) {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
        }
    }

    private fun startAlarmSoundAndVibration() {
        val customAudioUriStr = intent.getStringExtra(ReminderScheduler.EXTRA_CUSTOM_SOUND_URI)
        val alarmUri = resolveAlarmUri(customAudioUriStr)

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, alarmUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (_: Exception) {
            // Final fallback to system default alarm tone
            try {
                val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                mediaPlayer?.release()
                mediaPlayer = MediaPlayer().apply {
                    setDataSource(applicationContext, fallbackUri)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    isLooping = true
                    prepare()
                    start()
                }
            } catch (_: Exception) {}
        }

        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            val pattern = longArrayOf(0, 500, 200, 500, 200, 800)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopAlarm() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (_: Exception) {}

        try {
            vibrator?.cancel()
            vibrator = null
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        stopAlarm()
        super.onDestroy()
    }

    override fun onPause() {
        super.onPause()
        if (isFinishing) {
            stopAlarm()
        }
    }
}

private val LOCKSCREEN_FRICTION_REASONS = listOf(
    "low_energy" to "🔋 Low Energy",
    "lack_of_focus" to "🎯 Lack of Focus",
    "unclear_instructions" to "📋 Unclear Steps",
    "environment_distraction" to "📱 Distraction",
    "overwhelmed" to "🌊 Overwhelmed",
    "other" to "⏳ Need Time"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HardAlarmScreen(
    alertId: String,
    alertName: String,
    alertType: String,
    timeSlot: String,
    onDismiss: (frictionReason: String) -> Unit,
    onSnooze: (minutes: Int, frictionReason: String) -> Unit,
    onComplete: () -> Unit,
    onOpenApp: () -> Unit
) {
    var selectedFriction by remember { mutableStateOf<String?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF101411)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Top Status Badge
            Box(
                modifier = Modifier
                    .background(
                        color = Color(0xFF3B1E1E),
                        shape = RoundedCornerShape(100.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = Color(0xFFE55353),
                        shape = RoundedCornerShape(100.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = Color(0xFFFF8B8B),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "HARD ALARM TAKEOVER",
                        color = Color(0xFFFFB5B5),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                }
            }

            // Center Pulse & Alarm Info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .scale(pulseScale)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFE55353), Color(0xFF8B2525), Color(0x00000000))
                            ),
                            shape = CircleShape
                        )
                        .border(3.dp, Color(0xFFFF8B8B), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = "Alarm Active",
                        tint = Color.White,
                        modifier = Modifier.size(48.dp)
                    )
                }

                Text(
                    text = timeSlot,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFFFAF6EF)
                )

                Text(
                    text = alertName,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )

                // Inline Friction Selector before Snooze/Dismiss
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1A1F1B), RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF2D362F), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (selectedFriction == null)
                            "Before snoozing or skipping, pick a friction reason:"
                        else
                            "Friction selected — ready to snooze or dismiss",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedFriction == null) Color(0xFFE5A93C) else Color(0xFF34D399)
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LOCKSCREEN_FRICTION_REASONS.forEach { (id, label) ->
                            val isSelected = selectedFriction == id
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = if (isSelected) Color(0xFF4A6B53) else Color(0xFF232924),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) Color(0xFF87A96B) else Color(0xFF384A41),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedFriction = id }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else Color(0xFFC9D1CB)
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onComplete,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4A6B53)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "COMPLETE & LOG (+20 XP)",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { selectedFriction?.let { onSnooze(5, it) } },
                        enabled = selectedFriction != null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFFAF6EF),
                            disabledContentColor = Color(0xFF5C655E)
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Snooze 5m", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { selectedFriction?.let { onSnooze(10, it) } },
                        enabled = selectedFriction != null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Color(0xFFE5A93C),
                            disabledContentColor = Color(0xFF5C655E)
                        )
                    ) {
                        Icon(imageVector = Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "Snooze 10m", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = onOpenApp,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            text = "Open Sanctuary",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF87A96B)
                        )
                    }

                    TextButton(
                        onClick = { selectedFriction?.let { onDismiss(it) } },
                        enabled = selectedFriction != null,
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            text = "Dismiss Alarm",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selectedFriction != null) Color(0xFFFF8B8B) else Color(0xFF5C655E)
                        )
                    }
                }
            }
        }
    }
}
