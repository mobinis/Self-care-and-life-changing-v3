package com.selfcarehero.nativeapp

import android.app.NotificationManager
import android.content.Context
import android.util.Base64
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.selfcarehero.nativeapp.alarms.AlarmChannelManager
import com.selfcarehero.nativeapp.data.AndroidKeystoreJournalCipher
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.domain.AesGcmJournalEnvelope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidKeystoreAndRoomInstrumentationTest {

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java
    )

    @Test
    fun hardwareKeystoreCipherEncryptsDecryptsAndRejectsTampering() {
        val cipher = AndroidKeystoreJournalCipher("cairn_instr_test_key_v1")
        val secretNote = "Private reflection from device instrumentation test"

        val encrypted = cipher.encrypt(secretNote)
        assertTrue(encrypted.startsWith(AesGcmJournalEnvelope.PREFIX_V1))
        assertNotEquals(secretNote, encrypted)
        assertEquals(secretNote, cipher.decrypt(encrypted))

        val raw = Base64.decode(encrypted.removePrefix(AesGcmJournalEnvelope.PREFIX_V1), Base64.DEFAULT)
        raw[raw.lastIndex] = (raw[raw.lastIndex].toInt() xor 0xFF).toByte()
        val tampered = AesGcmJournalEnvelope.PREFIX_V1 + Base64.encodeToString(raw, Base64.NO_WRAP)
        val decryptTampered = runCatching { cipher.decrypt(tampered) }
        assertTrue(decryptTampered.isFailure)

        val probe = cipher.verifyRoundTripWithTamperCheck("cairn_instr_probe")
        assertTrue(probe.second, probe.first)
    }

    @Test
    fun roomMigration2To5PreservesRowsAndCreatesV5Tables() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dbName = "instr_migration_v2_v5.db"
        context.deleteDatabase(dbName)
        try {
            migrationHelper.createDatabase(dbName, 2).use { db ->
                db.execSQL(
                    """
                    INSERT INTO state_vault (singletonKey, schemaVersion, updatedAtEpochMs, fullStateJson)
                    VALUES ('primary', 24, 1797595200000, '{"v":24}')
                    """.trimIndent()
                )
            }

            migrationHelper.runMigrationsAndValidate(
                dbName,
                5,
                true,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5
            ).use { migrated ->
                migrated.query("SELECT fullStateJson FROM state_vault WHERE singletonKey = 'primary'").use { cursor ->
                    assertTrue(cursor.moveToFirst())
                    assertEquals("{\"v\":24}", cursor.getString(0))
                }
            }
        } finally {
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun notificationChannelsConfigureHardAlarmBypassDndAndRecreateIfDeleted() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        AlarmChannelManager.ensureChannels(context)
        assertTrue(AlarmChannelManager.isChannelUsable(context, AlarmChannelManager.CHANNEL_NORMAL_REMINDERS))
        assertTrue(AlarmChannelManager.isChannelUsable(context, AlarmChannelManager.CHANNEL_HARD_ALARMS))

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.deleteNotificationChannel(AlarmChannelManager.CHANNEL_MISSED_ALARMS)
        assertFalse(AlarmChannelManager.isChannelUsable(context, AlarmChannelManager.CHANNEL_MISSED_ALARMS))

        assertTrue(AlarmChannelManager.recreateDeletedChannelsIfNeeded(context))
        assertTrue(AlarmChannelManager.isChannelUsable(context, AlarmChannelManager.CHANNEL_MISSED_ALARMS))
    }
}
