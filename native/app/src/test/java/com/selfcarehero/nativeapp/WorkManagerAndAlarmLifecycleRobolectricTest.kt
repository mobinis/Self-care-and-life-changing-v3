package com.selfcarehero.nativeapp

import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.alarms.AlarmReceiver
import com.selfcarehero.nativeapp.alarms.AlarmWatchdogWorker
import com.selfcarehero.nativeapp.alarms.BootReceiver
import com.selfcarehero.nativeapp.alarms.DeviceProtectedAlarmStore
import com.selfcarehero.nativeapp.alarms.DirectBootAlarmCodec
import com.selfcarehero.nativeapp.alarms.NudgeAlarmWorker
import com.selfcarehero.nativeapp.domain.ScheduledAlarmInstance
import com.selfcarehero.nativeapp.testutil.CairnTestFixtures
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WorkManagerAndAlarmLifecycleRobolectricTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @After
    fun tearDown() {
        CairnTestFixtures.resetRobolectricAppStorage(app)
    }

    @Test
    fun alarmChannelManagerCreatesAndRecreatesDeletedHighImportanceChannels() {
        AlarmChannelManager.ensureChannels(app)
        assertTrue(AlarmChannelManager.isChannelUsable(app, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS))
        assertTrue(AlarmChannelManager.isChannelUsable(app, AlarmChannelManager.CHANNEL_HARD_ALARMS))
        assertTrue(AlarmChannelManager.isChannelUsable(app, AlarmChannelManager.CHANNEL_MISSED_ALARMS))
        assertTrue(AlarmChannelManager.canChannelBypassDnd(app, AlarmChannelManager.CHANNEL_HARD_ALARMS))

        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val hardChannel = nm.getNotificationChannel(AlarmChannelManager.CHANNEL_HARD_ALARMS)
        assertNotNull(hardChannel)
        assertNull(hardChannel!!.sound)

        nm.deleteNotificationChannel(AlarmChannelManager.CHANNEL_HARD_ALARMS)
        assertFalse(AlarmChannelManager.isChannelUsable(app, AlarmChannelManager.CHANNEL_HARD_ALARMS))

        val recreated = AlarmChannelManager.recreateDeletedChannelsIfNeeded(app)
        assertTrue(recreated)
        assertTrue(AlarmChannelManager.isChannelUsable(app, AlarmChannelManager.CHANNEL_HARD_ALARMS))
    }

    @Test
    fun alarmWatchdogWorkerSucceedsAndRepairsNotificationChannels() {
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        AlarmChannelManager.ensureChannels(app)
        nm.deleteNotificationChannel(AlarmChannelManager.CHANNEL_NORMAL_REMINDERS)

        val worker = TestListenableWorkerBuilder<AlarmWatchdogWorker>(app).build()
        val result = runBlocking { worker.doWork() }

        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(AlarmChannelManager.isChannelUsable(app, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS))
    }

    @Test
    fun nudgeAlarmWorkerDispatchesExpectedBroadcastIntent() {
        val shadowApp = Shadows.shadowOf(app)
        shadowApp.clearBroadcastIntents()

        val worker = TestListenableWorkerBuilder<NudgeAlarmWorker>(app)
            .setInputData(
                workDataOf(
                    AlarmReceiver.EXTRA_SOURCE_ID to "rm_test_99",
                    AlarmReceiver.EXTRA_UNIQUE_KEY to "nudge:rm_test_99",
                    AlarmReceiver.EXTRA_TITLE to "Hydrate Pause",
                    AlarmReceiver.EXTRA_MESSAGE to "Drink a glass of water.",
                    AlarmReceiver.EXTRA_DELIVERY_MODE to "nudge",
                    AlarmReceiver.EXTRA_SNOOZE_MINUTES to 12
                )
            )
            .build()

        val result = runBlocking { worker.doWork() }
        assertEquals(ListenableWorker.Result.success(), result)

        val sent = shadowApp.broadcastIntents.lastOrNull { it.action == AlarmReceiver.ACTION_TRIGGER_ALARM }
        assertNotNull(sent)
        assertEquals("rm_test_99", sent!!.getStringExtra(AlarmReceiver.EXTRA_SOURCE_ID))
        assertEquals("Hydrate Pause", sent.getStringExtra(AlarmReceiver.EXTRA_TITLE))
        assertEquals("nudge", sent.getStringExtra(AlarmReceiver.EXTRA_DELIVERY_MODE))
        assertEquals(12, sent.getIntExtra(AlarmReceiver.EXTRA_SNOOZE_MINUTES, -1))
    }

    @Test
    fun bootReceiverIgnoresUnsupportedActionsAndHandlesTimezoneChange() {
        val receiver = BootReceiver()
        // Spoofed/unknown action returns immediately without exception
        receiver.onReceive(app, Intent("com.evil.SPOOFED_ACTION"))

        // Valid timezone change broadcasts without throwing
        receiver.onReceive(app, Intent(Intent.ACTION_TIMEZONE_CHANGED))
    }

    @Test
    fun deviceProtectedAlarmStoreUpsertsRemovesAndReschedulesGraceWindowInstances() {
        val nowMs = CairnTestFixtures.FIXED_EPOCH_MS
        val store = DeviceProtectedAlarmStore(app)
        val withinGrace = ScheduledAlarmInstance(
            uniqueKey = "alarm:1",
            sourceId = "1",
            sourceType = "alert_item",
            requestCode = 1001,
            title = "Morning Meditation",
            message = "Quiet breathing",
            triggerAtEpochMs = nowMs - 1_000L,
            deliveryMode = "hard"
        )
        val future = ScheduledAlarmInstance(
            uniqueKey = "alarm:2",
            sourceId = "2",
            sourceType = "alert_item",
            requestCode = 1002,
            title = "Evening Shutdown",
            message = "Close loops",
            triggerAtEpochMs = nowMs + 3_600_000L,
            deliveryMode = "normal"
        )

        store.savePlan(listOf(withinGrace), nowMs = nowMs)
        store.upsertSingleInstance(future, nowMs = nowMs)

        val upcoming = store.loadUpcoming(nowMs = nowMs)
        assertEquals(2, upcoming.size)
        assertEquals(nowMs + DirectBootAlarmCodec.CATCH_UP_DELAY_MS, upcoming.first { it.uniqueKey == "alarm:1" }.triggerAtEpochMs)
        assertEquals(nowMs + 3_600_000L, upcoming.first { it.uniqueKey == "alarm:2" }.triggerAtEpochMs)

        store.removeByKey("alarm:1", nowMs = nowMs)
        val afterRemove = store.loadSnapshot()
        assertEquals(1, afterRemove.instances.size)
        assertEquals("alarm:2", afterRemove.instances.first().uniqueKey)
    }
}
