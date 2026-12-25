package com.selfcarehero.nativeapp

import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.ListenableWorker
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.AlarmReceiver
import com.selfcarehero.nativeapp.alarms.AlarmWatchdogWorker
import com.selfcarehero.nativeapp.alarms.BootReceiver
import com.selfcarehero.nativeapp.alarms.NativeAlarmScheduler
import com.selfcarehero.nativeapp.alarms.NudgeAlarmWorker
import com.selfcarehero.nativeapp.data.SettingsDataStore
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.PinAttemptLimiter
import com.selfcarehero.nativeapp.domain.PinLockoutState
import com.selfcarehero.nativeapp.domain.PinSecurity
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.testutil.SyntheticQaHarness
import com.selfcarehero.nativeapp.ui.components.PinLockGateScreen
import com.selfcarehero.nativeapp.ui.theme.SelfCareHeroNativeTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CairnPinAlarmsAndWorkersInstrumentationTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun resetFixtures() {
        SyntheticQaHarness.resetSharedAppStorage(context)
    }

    @Test
    fun pinLockGateTriggersCooldownAfterRepeatedIncorrectAttemptsAndUnlocksOnReset() {
        val settings = SettingsDataStore(context)
        val validPin = "7319"
        val hash = PinSecurity.hashPin(validPin)
        runBlocking {
            settings.setPin(rawPin = validPin, lockApp = true, precomputedHash = hash)
        }

        var unlocked = false
        val attemptsRecorded = AtomicInteger(0)
        val lockoutStateHolder = mutableStateOf(PinLockoutState())
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    SelfCareHeroNativeTheme(isDarkMode = false) {
                        PinLockGateScreen(
                            title = "Cairn QA Lock",
                            storedHash = hash,
                            lockoutState = lockoutStateHolder.value,
                            onAttemptPin = { attempt ->
                                val ok = PinSecurity.verifyPin(attempt, hash)
                                if (ok) {
                                    settings.resetPinAttempts()
                                    lockoutStateHolder.value = PinAttemptLimiter.recordSuccess()
                                    true
                                } else {
                                    val next = settings.recordPinFailure()
                                    lockoutStateHolder.value = next
                                    attemptsRecorded.incrementAndGet()
                                    false
                                }
                            },
                            onUnlocked = { unlocked = true }
                        )
                    }
                }
            }

            // Trigger threshold failures (4 free + 5th locks for 30s) via real keypad taps
            repeat(5) { idx ->
                repeat(4) { composeRule.onNodeWithText("0").performClick() }
                composeRule.waitUntil(timeoutMillis = 5_000L) { attemptsRecorded.get() >= idx + 1 }
                if (idx < 4) {
                    // Wait for PinLockGateScreen's 750ms error reset to restore default subtitle before next entry
                    composeRule.waitUntilAtLeastOneExists(
                        hasText("Enter your 4-digit PIN to unlock"),
                        timeoutMillis = 4_000L
                    )
                }
            }
            assertTrue("Expected rate-limiter lockout after 5th wrong PIN", PinAttemptLimiter.isLockedOut(lockoutStateHolder.value))
            composeRule.waitUntilAtLeastOneExists(
                hasText("Too many incorrect attempts", substring = true),
                timeoutMillis = 3_000L
            )
            assertFalse(unlocked)

            // Reset lockout and wait until error state clears before tapping valid synthetic PIN
            runBlocking { settings.resetPinAttempts() }
            lockoutStateHolder.value = PinAttemptLimiter.recordSuccess()
            composeRule.waitUntilAtLeastOneExists(
                hasText("Enter your 4-digit PIN to unlock"),
                timeoutMillis = 4_000L
            )
            listOf("7", "3", "1", "9").forEach { d ->
                composeRule.onNodeWithText(d).performClick()
            }
            composeRule.waitUntil(timeoutMillis = 6_000L) { unlocked }
            assertTrue(unlocked)
            composeRule.waitForIdle()
        }
    }

    @Test
    fun alarmWatchdogWorkerSucceedsWhenUnlockedAndRestoresDeletedNotificationChannels() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.deleteNotificationChannel(AlarmChannelManager.CHANNEL_MISSED_ALARMS)
        assertFalse(AlarmChannelManager.isChannelUsable(context, AlarmChannelManager.CHANNEL_MISSED_ALARMS))

        val worker = TestListenableWorkerBuilder<AlarmWatchdogWorker>(context).build()
        val result = runBlocking { worker.doWork() }
        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(AlarmChannelManager.isChannelUsable(context, AlarmChannelManager.CHANNEL_MISSED_ALARMS))

        if (runCatching { WorkManager.getInstance(context) }.isFailure) {
            WorkManagerTestInitHelper.initializeTestWorkManager(context)
        }
        AlarmWatchdogWorker.ensureScheduled(context)
        val infos = WorkManager.getInstance(context)
            .getWorkInfosForUniqueWork(AlarmWatchdogWorker.UNIQUE_WORK_NAME)
            .get()
        assertTrue("Watchdog periodic work must be enqueued", infos.isNotEmpty())
    }

    @Test
    fun nudgeAlarmWorkerProcessesValidAndMissingSourceInputsWithoutCrash() {
        val emptyWorker = TestListenableWorkerBuilder<NudgeAlarmWorker>(context).build()
        val emptyResult = runBlocking { emptyWorker.doWork() }
        assertEquals(ListenableWorker.Result.success(), emptyResult)

        val validWorker = TestListenableWorkerBuilder<NudgeAlarmWorker>(context)
            .setInputData(
                workDataOf(
                    AlarmReceiver.EXTRA_SOURCE_ID to "qa_nudge_42",
                    AlarmReceiver.EXTRA_UNIQUE_KEY to "nudge:qa_nudge_42",
                    AlarmReceiver.EXTRA_TITLE to "Synthetic Hydration Check",
                    AlarmReceiver.EXTRA_MESSAGE to "Drink a glass of water",
                    AlarmReceiver.EXTRA_DELIVERY_MODE to "normal",
                    AlarmReceiver.EXTRA_SNOOZE_MINUTES to 5,
                    AlarmReceiver.EXTRA_PLANNED_TRIGGER_MS to 1_797_600_060_000L
                )
            )
            .build()
        val validResult = runBlocking { validWorker.doWork() }
        assertEquals(ListenableWorker.Result.success(), validResult)
    }

    @Test
    fun bootReceiverIgnoresSpoofedActionsAndSchedulerAuditsHealthAndStateMachine() {
        val receiver = BootReceiver()
        receiver.onReceive(context, Intent("com.example.SPOOFED_BOOT_ACTION"))
        receiver.onReceive(context, Intent())

        val scheduler = NativeAlarmScheduler(context)
        val health = scheduler.getAlarmHealthReport()
        assertTrue(health.hardChannelUsable)
        assertTrue(health.normalChannelUsable)
        assertEquals(8, health.totalChecksCount)

        val nowMs = 1_797_600_000_000L
        val slot = ScheduledAlarmInstance(
            uniqueKey = "qa:routine:1",
            sourceId = "1",
            sourceType = "multi_day_alarm",
            requestCode = 4001,
            title = "Morning Breathwork",
            message = "4-4-4-4 steady cadence",
            triggerAtEpochMs = nowMs + 60_000L,
            deliveryMode = "hard"
        )
        val scheduled = AlarmInstanceStateMachine.createScheduled(slot, nowMs)
        val snoozed = AlarmInstanceStateMachine.createSnoozed(
            slot.copy(uniqueKey = "snooze:qa:routine:1", triggerAtEpochMs = nowMs + 300_000L),
            snoozeMinutes = 5,
            nowMs = nowMs
        )
        val plan = AlarmInstanceStateMachine.reconcileAfterReboot(listOf(scheduled, snoozed), nowMs = nowMs)
        assertEquals(2, plan.activeToSchedule.size)
        assertTrue(plan.transitionedToMissed.isEmpty())
        assertEquals(AlarmInstanceState.MISSED, AlarmInstanceStateMachine.transitionToMissed(scheduled, nowMs).state)
    }
}
