package com.selfcarehero.nativeapp.alarms

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.UserManagerCompat
import com.selfcarehero.nativeapp.data.SanctuaryRepository
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Lockscreen full-screen alarm UI. Audio & vibration are owned by [AlarmRingingService] so
 * sound/vibration continue uninterrupted even if this activity is backgrounded or launched via
 * Full-Screen Intent notification; this activity sends silence/stop commands to the service.
 */
class HardAlarmActivity : ComponentActivity() {
    private var payloadState = mutableStateOf(AlarmUiPayload())
    private var silencedState = mutableStateOf(false)
    private var receiverRegistered = false
    private val isSubmitting = AtomicBoolean(false)

    private val stopBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == AlarmRingingService.ACTION_ALARM_RINGING_STOPPED) {
                val stoppedSourceId = intent.getStringExtra(AlarmReceiver.EXTRA_SOURCE_ID)
                if (stoppedSourceId.isNullOrBlank() || stoppedSourceId == payloadState.value.sourceId) {
                    finish()
                }
            }
        }
    }

    private data class AlarmUiPayload(
        val uniqueKey: String = "",
        val sourceId: String = "hard_alarm",
        val sourceType: String = "multi_day_alarm",
        val title: String = "Hard Lockscreen Alarm",
        val message: String = "Full-Screen Intent alarm active. Complete or log friction to dismiss.",
        val deliveryMode: String = "hard",
        val snoozeMins: Int = 5,
        val notifId: Int = -1,
        val soundPreset: String = "chime",
        val customAudioUrl: String? = null,
        val vibrationPattern: String = "continuous",
        val previewOnly: Boolean = false
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_ALARM
        configureLockScreenBehavior()
        enableEdgeToEdge()

        // Prevent accidental Back press from dismissing a ringing alarm without acting
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Deliberate no-op while alarm is active
            }
        })

        payloadState.value = extractPayload(intent)
        silencedState.value = if (payloadState.value.previewOnly) true else AlarmRingingService.isSilenced

        // Ensure service is running if activity was launched standalone (unless safe visual preview mode)
        if (!payloadState.value.previewOnly && !AlarmRingingService.isRinging) {
            runCatching {
                ContextCompat.startForegroundService(
                    applicationContext,
                    AlarmRingingService.buildStartIntent(applicationContext, intent)
                )
            }
        }

        val scheduler = NativeAlarmScheduler(applicationContext)

        setContent {
            val p by payloadState
            val isMuted by silencedState
            SelfCareHeroNativeTheme(isDarkMode = true) {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    HardAlarmScreen(
                        title = p.title,
                        message = p.message,
                        snoozeMinutes = p.snoozeMins,
                        isMuted = isMuted,
                        previewOnly = p.previewOnly,
                        onToggleMute = {
                            if (p.previewOnly) return@HardAlarmScreen
                            if (!isMuted) {
                                AlarmRingingService.silenceOnly(applicationContext)
                                silencedState.value = true
                            } else {
                                if (AlarmRingingService.isRinging) {
                                    AlarmRingingService.resumeRinging(applicationContext)
                                } else {
                                    AlarmKlaxonPlayer.start(
                                        context = applicationContext,
                                        soundPreset = p.soundPreset,
                                        customAudioUrl = p.customAudioUrl,
                                        vibrationKey = p.vibrationPattern
                                    )
                                }
                                silencedState.value = false
                            }
                        },
                        onCompleteAndLog = {
                            val current = payloadState.value
                            if (current.previewOnly) {
                                finish()
                                return@HardAlarmScreen
                            }
                            if (!isSubmitting.compareAndSet(false, true)) return@HardAlarmScreen
                            val appCtx = applicationContext
                            AlarmRingingService.stopRinging(appCtx)
                            clearNotification(current.notifId)
                            actionScope.launch {
                                try {
                                    withTimeoutOrNull(3_000L) {
                                        scheduler.clearPendingSnooze(current.sourceId)
                                        scheduler.markInstanceDismissedSync(current.uniqueKey.ifBlank { null }, current.sourceId)
                                        if (UserManagerCompat.isUserUnlocked(appCtx)) {
                                            runCatching {
                                                SanctuaryRepository(appCtx).logAlarmActionAndFriction(
                                                    taskId = current.sourceId,
                                                    taskTitle = current.title,
                                                    actionTaken = "complete",
                                                    reason = "completed_on_hard_alarm"
                                                )
                                            }
                                        } else {
                                            runCatching {
                                                scheduler.recordEventSync(
                                                    alarmId = current.uniqueKey.ifBlank { current.sourceId },
                                                    eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_DISMISSED,
                                                    detail = "source=${current.sourceId};preUnlock=complete"
                                                )
                                            }
                                        }
                                    }
                                } finally {
                                    runOnUiThread {
                                        if (!isFinishing && !isDestroyed) finish()
                                    }
                                }
                            }
                        },
                        onSnoozeWithFriction = { minutes, reasonKey, customNote ->
                            val current = payloadState.value
                            if (current.previewOnly) {
                                finish()
                                return@HardAlarmScreen
                            }
                            if (!isSubmitting.compareAndSet(false, true)) return@HardAlarmScreen
                            val appCtx = applicationContext
                            AlarmRingingService.stopRinging(appCtx)
                            clearNotification(current.notifId)
                            actionScope.launch {
                                try {
                                    withTimeoutOrNull(3_000L) {
                                        runCatching {
                                            scheduler.scheduleSnoozeSync(
                                                sourceId = current.sourceId,
                                                sourceType = current.sourceType,
                                                title = current.title,
                                                message = current.message,
                                                deliveryMode = current.deliveryMode,
                                                snoozeMinutes = minutes,
                                                soundPreset = current.soundPreset,
                                                customAudioUrl = current.customAudioUrl,
                                                vibrationPattern = current.vibrationPattern
                                            )
                                        }
                                        if (UserManagerCompat.isUserUnlocked(appCtx)) {
                                            runCatching {
                                                SanctuaryRepository(appCtx).logAlarmActionAndFriction(
                                                    taskId = current.sourceId,
                                                    taskTitle = current.title,
                                                    actionTaken = "snooze",
                                                    reason = reasonKey,
                                                    snoozeMinutes = minutes,
                                                    note = customNote
                                                )
                                            }
                                        } else {
                                            runCatching {
                                                scheduler.recordEventSync(
                                                    alarmId = current.uniqueKey.ifBlank { current.sourceId },
                                                    eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_SNOOZED,
                                                    detail = "minutes=$minutes;reason=$reasonKey;preUnlock=true"
                                                )
                                            }
                                        }
                                    }
                                } finally {
                                    runOnUiThread {
                                        if (!isFinishing && !isDestroyed) finish()
                                    }
                                }
                            }
                        },
                        onDismissWithFriction = { reasonKey, customNote ->
                            val current = payloadState.value
                            if (current.previewOnly) {
                                finish()
                                return@HardAlarmScreen
                            }
                            if (!isSubmitting.compareAndSet(false, true)) return@HardAlarmScreen
                            val appCtx = applicationContext
                            AlarmRingingService.stopRinging(appCtx)
                            clearNotification(current.notifId)
                            actionScope.launch {
                                try {
                                    withTimeoutOrNull(3_000L) {
                                        scheduler.clearPendingSnooze(current.sourceId)
                                        scheduler.markInstanceDismissedSync(current.uniqueKey.ifBlank { null }, current.sourceId)
                                        if (UserManagerCompat.isUserUnlocked(appCtx)) {
                                            runCatching {
                                                SanctuaryRepository(appCtx).logAlarmActionAndFriction(
                                                    taskId = current.sourceId,
                                                    taskTitle = current.title,
                                                    actionTaken = "dismiss",
                                                    reason = reasonKey,
                                                    note = customNote
                                                )
                                            }
                                        } else {
                                            runCatching {
                                                scheduler.recordEventSync(
                                                    alarmId = current.uniqueKey.ifBlank { current.sourceId },
                                                    eventType = com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy.EVENT_DISMISSED,
                                                    detail = "source=${current.sourceId};reason=$reasonKey;preUnlock=true"
                                                )
                                            }
                                        }
                                    }
                                } finally {
                                    runOnUiThread {
                                        if (!isFinishing && !isDestroyed) finish()
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isSubmitting.set(false)
        payloadState.value = extractPayload(intent)
        silencedState.value = AlarmRingingService.isSilenced
    }

    override fun onStart() {
        super.onStart()
        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                stopBroadcastReceiver,
                IntentFilter(AlarmRingingService.ACTION_ALARM_RINGING_STOPPED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        }
    }

    override fun onStop() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(stopBroadcastReceiver) }
            receiverRegistered = false
        }
        super.onStop()
    }

    private fun extractPayload(src: Intent): AlarmUiPayload {
        return AlarmUiPayload(
            uniqueKey = src.getStringExtra(AlarmReceiver.EXTRA_UNIQUE_KEY) ?: "",
            sourceId = src.getStringExtra(AlarmReceiver.EXTRA_SOURCE_ID) ?: "hard_alarm",
            sourceType = src.getStringExtra(AlarmReceiver.EXTRA_SOURCE_TYPE) ?: "multi_day_alarm",
            title = src.getStringExtra(AlarmReceiver.EXTRA_TITLE) ?: "Hard Lockscreen Alarm",
            message = src.getStringExtra(AlarmReceiver.EXTRA_MESSAGE)
                ?: "Full-Screen Intent alarm active. Complete or log friction to dismiss.",
            deliveryMode = src.getStringExtra(AlarmReceiver.EXTRA_DELIVERY_MODE) ?: "hard",
            snoozeMins = src.getIntExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, 5).coerceIn(1, 180),
            notifId = src.getIntExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, -1),
            soundPreset = src.getStringExtra(AlarmReceiver.EXTRA_SOUND_PRESET) ?: "chime",
            customAudioUrl = src.getStringExtra(AlarmReceiver.EXTRA_CUSTOM_AUDIO_URL),
            vibrationPattern = src.getStringExtra(AlarmReceiver.EXTRA_VIBRATION_PATTERN) ?: "continuous",
            previewOnly = src.getBooleanExtra(AlarmReceiver.EXTRA_PREVIEW_ONLY, false)
        )
    }

    /**
     * Lockscreen flags adapted from AOSP DeskClock (`AlarmActivity.kt`, Apache 2.0):
     * displays over lockscreen & wakes display without popping up an immediate keyguard prompt.
     */
    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            window.addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            )
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
            )
        }
    }

    private fun clearNotification(notifId: Int) {
        if (notifId >= 0) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
        }
    }

    companion object {
        // Detached from Activity lifecycle so finish() never cancels snooze scheduling or XP/friction writes
        private val actionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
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
    previewOnly: Boolean,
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
            .imePadding()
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
                text = if (previewOnly) "VISUAL LOCKSCREEN PREVIEW (AUDIO MUTED)" else "ACTIVE HARD ALARM",
                style = MaterialTheme.typography.labelLarge,
                color = if (previewOnly) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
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
                Text(
                    if (previewOnly) "Close Visual Preview" else "Complete & Log (+20 XP)",
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (!previewOnly) {
                OutlinedButton(
                    onClick = onToggleMute,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isMuted) "Resume Alarm Sound" else "Silence Ringtone While Choosing")
                }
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
                        onValueChange = { customNote = it.take(280) },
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
