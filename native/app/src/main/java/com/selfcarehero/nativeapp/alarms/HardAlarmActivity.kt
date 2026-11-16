package com.selfcarehero.nativeapp.alarms

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class HardAlarmActivity : ComponentActivity() {
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var soundMuted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenBehavior()
        enableEdgeToEdge()

        val sourceId = intent.getStringExtra(AlarmReceiver.EXTRA_SOURCE_ID) ?: "hard_alarm"
        val sourceType = intent.getStringExtra(AlarmReceiver.EXTRA_SOURCE_TYPE) ?: "multi_day_alarm"
        val title = intent.getStringExtra(AlarmReceiver.EXTRA_TITLE) ?: "Hard Lockscreen Alarm"
        val message = intent.getStringExtra(AlarmReceiver.EXTRA_MESSAGE)
            ?: "Full-Screen Intent alarm active. Complete or log friction to dismiss."
        val deliveryMode = intent.getStringExtra(AlarmReceiver.EXTRA_DELIVERY_MODE) ?: "hard"
        val snoozeMins = intent.getIntExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 5)
        val notifId = intent.getIntExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, -1)
        val customAudioUrl = intent.getStringExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL)
        val vibrationPattern = intent.getStringExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN) ?: "continuous"

        startAlarmFeedback(customAudioUrl = customAudioUrl, vibrationKey = vibrationPattern)

        val repo = SanctuaryRepository(applicationContext)
        val scheduler = NativeAlarmScheduler(applicationContext)

        setContent {
            val scope = rememberCoroutineScope()
            SelfCareHeroNativeTheme(isDarkMode = true) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    HardAlarmScreen(
                        title = title,
                        message = message,
                        snoozeMinutes = snoozeMins,
                        isMuted = soundMuted,
                        onToggleMute = {
                            soundMuted = !soundMuted
                            if (soundMuted) {
                                stopAlarmFeedback()
                            } else {
                                startAlarmFeedback(customAudioUrl = customAudioUrl, vibrationKey = vibrationPattern)
                            }
                        },
                        onCompleteAndLog = {
                            stopAlarmFeedback()
                            clearNotification(notifId)
                            scope.launch(Dispatchers.IO) {
                                repo.logAlarmActionAndFriction(
                                    taskId = sourceId,
                                    taskTitle = title,
                                    actionTaken = "complete",
                                    reason = "completed_on_hard_alarm"
                                )
                            }
                            finish()
                        },
                        onSnoozeWithFriction = { minutes, reasonKey, customNote ->
                            stopAlarmFeedback()
                            clearNotification(notifId)
                            scope.launch(Dispatchers.IO) {
                                repo.logAlarmActionAndFriction(
                                    taskId = sourceId,
                                    taskTitle = title,
                                    actionTaken = "snooze",
                                    reason = reasonKey,
                                    snoozeMinutes = minutes,
                                    note = customNote
                                )
                                scheduler.scheduleSnooze(
                                    sourceId = sourceId,
                                    sourceType = sourceType,
                                    title = title,
                                    message = message,
                                    deliveryMode = deliveryMode,
                                    snoozeMinutes = minutes
                                )
                            }
                            finish()
                        },
                        onDismissWithFriction = { reasonKey, customNote ->
                            stopAlarmFeedback()
                            clearNotification(notifId)
                            scope.launch(Dispatchers.IO) {
                                repo.logAlarmActionAndFriction(
                                    taskId = sourceId,
                                    taskTitle = title,
                                    actionTaken = "dismiss",
                                    reason = reasonKey,
                                    note = customNote
                                )
                            }
                            finish()
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }

    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun startAlarmFeedback(customAudioUrl: String? = null, vibrationKey: String = "continuous") {
        try {
            val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val chosenUri = customAudioUrl?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching {
                    if (raw.startsWith("/")) android.net.Uri.fromFile(java.io.File(raw))
                    else android.net.Uri.parse(raw)
                }.getOrNull()
            } ?: defaultUri

            if (chosenUri != null && mediaPlayer == null) {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    try {
                        setDataSource(applicationContext, chosenUri)
                    } catch (_: Exception) {
                        if (defaultUri != null && chosenUri != defaultUri) {
                            reset()
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ALARM)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build()
                            )
                            setDataSource(applicationContext, defaultUri)
                        } else {
                            throw IllegalStateException("No audio URI playable")
                        }
                    }
                    isLooping = true
                    prepare()
                    start()
                }
            }
        } catch (_: Exception) {
            // Audio may be unavailable on emulators/silent hardware; vibration remains active
        }

        if (vibrationKey == "none") return

        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = vib
            val pattern = when (vibrationKey) {
                "subtle" -> longArrayOf(0L, 180L, 600L, 180L, 1200L)
                "pulse" -> longArrayOf(0L, 300L, 250L, 300L, 650L)
                "sos" -> longArrayOf(0L, 150L, 120L, 150L, 120L, 150L, 300L, 420L, 150L, 420L, 150L, 420L, 500L)
                else -> longArrayOf(0L, 500L, 350L, 500L, 350L)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(pattern, 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopAlarmFeedback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
        }
    }

    private fun clearNotification(notifId: Int) {
        if (notifId >= 0) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
        }
    }

    override fun onDestroy() {
        stopAlarmFeedback()
        super.onDestroy()
    }
}

private data class FrictionReasonOption(
    val key: String,
    val label: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HardAlarmScreen(
    title: String,
    message: String,
    snoozeMinutes: Int,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onCompleteAndLog: () -> Unit,
    onSnoozeWithFriction: (Int, String, String) -> Unit,
    onDismissWithFriction: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val frictionOptions = remember {
        listOf(
            FrictionReasonOption("low_energy", "Low Energy"),
            FrictionReasonOption("lack_of_focus", "Lack of Focus"),
            FrictionReasonOption("need_more_time", "Need More Time"),
            FrictionReasonOption("overwhelmed", "Overwhelmed"),
            FrictionReasonOption("environment_distraction", "Distraction"),
            FrictionReasonOption("unexpected_emergency", "Urgent Priority")
        )
    }
    var selectedReason by remember { mutableStateOf("") }
    var customNote by remember { mutableStateOf("") }
    var validationWarning by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "ACTIVE HARD ALARM",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = onCompleteAndLog,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Complete & Log (+20 XP)", fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onToggleMute,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (isMuted) "Resume Alarm Sound" else "Silence Ringtone While Choosing")
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Required to Snooze or Dismiss: Select Friction Reason",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        frictionOptions.forEach { option ->
                            FilterChip(
                                selected = selectedReason == option.key,
                                onClick = {
                                    selectedReason = option.key
                                    validationWarning = false
                                },
                                label = { Text(option.label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = customNote,
                        onValueChange = { customNote = it },
                        label = { Text("Optional context note") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (validationWarning) {
                        Text(
                            text = "Pick a friction reason above before snoozing or dismissing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (selectedReason.isBlank()) {
                                    validationWarning = true
                                } else {
                                    onSnoozeWithFriction(snoozeMinutes, selectedReason, customNote)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Snooze ${snoozeMinutes}m")
                        }
                        OutlinedButton(
                            onClick = {
                                if (selectedReason.isBlank()) {
                                    validationWarning = true
                                } else {
                                    onDismissWithFriction(selectedReason, customNote)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }
    }
}
