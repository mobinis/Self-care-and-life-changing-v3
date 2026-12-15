package com.selfcarehero.nativeapp

import androidx.sqlite.db.SupportSQLiteDatabase
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.domain.AlarmEventDiagnosticPolicy
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.AlertItem
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmEventAndDiagnosticTest {
    private val utcZone = ZoneId.of("UTC")

    @Test
    fun alertItemRespectsPerReminderTreatAsHardAlarmToggle() {
        val now = LocalDateTime.parse("2026-07-10T07:00:00").atZone(utcZone).toInstant().toEpochMilli()
        val alerts = listOf(
            AlertItem(id = "med_hard", n = "Morning Insulin", tm = "08:00", active = true, deliveryMode = "hard"),
            AlertItem(id = "water_default", n = "Drink Water", tm = "08:30", active = true, deliveryMode = null)
        )

        val plan = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = emptyList(),
            alerts = alerts,
            defaultDeliveryMode = "normal",
            nowEpochMs = now,
            zoneId = utcZone
        )

        assertEquals(2, plan.size)
        val hardInst = plan.first { it.sourceId == "med_hard" }
        val normalInst = plan.first { it.sourceId == "water_default" }
        assertEquals("hard", hardInst.deliveryMode)
        assertEquals("continuous", hardInst.vibrationPattern)
        assertEquals("normal", normalInst.deliveryMode)
        assertEquals("pulse", normalInst.vibrationPattern)

        // Global allowHardAlarms=false safely downgrades hard AlertItem to normal
        val downgraded = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = emptyList(),
            alerts = alerts,
            defaultDeliveryMode = "normal",
            nowEpochMs = now,
            zoneId = utcZone,
            allowHardAlarms = false
        ).first { it.sourceId == "med_hard" }
        assertEquals("normal", downgraded.deliveryMode)
    }

    @Test
    fun diagnosticPolicyNormalizesAndFormatsNonPiiReport() {
        assertEquals(2000, AlarmEventDiagnosticPolicy.MAX_EVENT_ROWS)
        assertEquals(AlarmEventDiagnosticPolicy.EVENT_RINGING_STARTED, AlarmEventDiagnosticPolicy.normalizeEventType("Ringing Started"))
        assertEquals(AlarmEventDiagnosticPolicy.EVENT_ERROR, AlarmEventDiagnosticPolicy.normalizeEventType("unknown_state"))

        val cleanId = AlarmEventDiagnosticPolicy.sanitizeAlarmId("  mda:morning wakeup!\n ")
        assertFalse(cleanId.contains("\n"))
        assertFalse(cleanId.contains(" "))

        val summary = AlarmEventDiagnosticPolicy.HealthSummarySnapshot(
            sdkInt = 36,
            manufacturer = "Google",
            model = "Pixel 9",
            appVersion = "3.0.0",
            notificationsGranted = true,
            notificationsEnabledInSystem = true,
            exactAlarmGranted = true,
            fullScreenIntentGranted = true,
            batteryExempt = false,
            backgroundRestricted = false,
            powerSaveActive = false,
            dndActive = false,
            hardChannelUsable = true,
            hardChannelBypassDnd = true,
            normalChannelUsable = true,
            alarmVolume = 5,
            alarmVolumeMax = 7,
            scheduledCount = 3,
            nextAlarmAtMs = 1_780_000_000_000L,
            lastScheduleMode = "setAlarmClock",
            lastFiredAtMs = 1_779_999_000_000L,
            lastResultSummary = "dismissed [mda:wake]"
        )
        val events = listOf(
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = 1_779_999_100_000L,
                alarmId = "mda:wake",
                eventType = AlarmEventDiagnosticPolicy.EVENT_DISMISSED,
                detail = "source=wake"
            ),
            AlarmEventDiagnosticPolicy.DiagnosticEventRow(
                timestampMs = 1_779_999_000_000L,
                alarmId = "mda:wake",
                eventType = AlarmEventDiagnosticPolicy.EVENT_RINGING_STARTED,
                detail = "mode=hard"
            )
        )

        val report = AlarmEventDiagnosticPolicy.formatDiagnosticClipboardReport(summary, events, utcZone)
        assertTrue(report.contains("Zero Personal Data"))
        assertTrue(report.contains("Android API 36"))
        assertTrue(report.contains("dismissed (mda:wake)"))
        assertTrue(report.contains("retention max 2000"))

        val lastResult = AlarmEventDiagnosticPolicy.summarizeLastResult(events, 0L, utcZone)
        assertTrue(lastResult.startsWith("dismissed [mda:wake]"))
    }

    @Test
    fun migration3To4SqlMatchesExportedRoomSchemaV4() {
        val executedSql = mutableListOf<String>()
        val recordingDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    val sql = args?.firstOrNull() as? String
                    if (sql != null) executedSql.add(sql)
                    Unit
                }
                else -> when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase
        AppDatabase.MIGRATION_3_4.migrate(recordingDb)

        assertEquals(3, AppDatabase.MIGRATION_3_4.startVersion)
        assertEquals(4, AppDatabase.MIGRATION_3_4.endVersion)
        assertEquals(4, executedSql.size)

        val schemaFile = listOf(
            File("schemas/com.selfcarehero.nativeapp.data.AppDatabase/4.json"),
            File("app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/4.json"),
            File("native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/4.json")
        ).first { it.exists() }
        val schemaRoot = SanctuaryJson.parseToJsonElement(schemaFile.readText()).jsonObject
        val dbObj = schemaRoot["database"]!!.jsonObject
        assertEquals(4, dbObj["version"]!!.jsonPrimitive.content.toInt())

        val eventsSchema = dbObj["entities"]!!.jsonArray
            .map { it.jsonObject }
            .first { it["tableName"]!!.jsonPrimitive.content == "alarm_events" }

        val expectedCreateSql = eventsSchema["createSql"]!!.jsonPrimitive.content
            .replace("\${TABLE_NAME}", "alarm_events")
            .replace(Regex("\\s+"), " ")
            .trim()
        val actualCreateSql = executedSql.first().replace(Regex("\\s+"), " ").trim()
        assertEquals(expectedCreateSql, actualCreateSql)

        val expectedIndices = eventsSchema["indices"]!!.jsonArray.map {
            it.jsonObject["createSql"]!!.jsonPrimitive.content
                .replace("\${TABLE_NAME}", "alarm_events")
                .trim()
        }
        assertEquals(expectedIndices, executedSql.drop(1).map { it.trim() })
        assertFalse(actualCreateSql.contains("DEFAULT "))
    }

    @Test
    fun migration4To5SqlMatchesExportedRoomSchemaV5() {
        val executedSql = mutableListOf<String>()
        val recordingDb = Proxy.newProxyInstance(
            SupportSQLiteDatabase::class.java.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            when (method.name) {
                "execSQL" -> {
                    val sql = args?.get(0)?.toString().orEmpty()
                    executedSql.add(sql)
                    Unit
                }
                else -> when (method.returnType) {
                    Boolean::class.javaPrimitiveType -> false
                    Int::class.javaPrimitiveType -> 0
                    Long::class.javaPrimitiveType -> 0L
                    else -> null
                }
            }
        } as SupportSQLiteDatabase
        AppDatabase.MIGRATION_4_5.migrate(recordingDb)

        assertEquals(4, AppDatabase.MIGRATION_4_5.startVersion)
        assertEquals(5, AppDatabase.MIGRATION_4_5.endVersion)
        assertEquals(4, executedSql.size)

        val schemaFile = listOf(
            File("schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json"),
            File("app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json"),
            File("native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/5.json")
        ).first { it.exists() }
        val schemaRoot = SanctuaryJson.parseToJsonElement(schemaFile.readText()).jsonObject
        val dbObj = schemaRoot["database"]!!.jsonObject
        assertEquals(5, dbObj["version"]!!.jsonPrimitive.content.toInt())

        val companionSchema = dbObj["entities"]!!.jsonArray
            .map { it.jsonObject }
            .first { it["tableName"]!!.jsonPrimitive.content == "companion_stores" }
        val feedSchema = dbObj["entities"]!!.jsonArray
            .map { it.jsonObject }
            .first { it["tableName"]!!.jsonPrimitive.content == "ecosystem_feed" }

        val expectedCompanionSql = companionSchema["createSql"]!!.jsonPrimitive.content
            .replace("\${TABLE_NAME}", "companion_stores")
            .replace(Regex("\\s+"), " ")
            .trim()
        val expectedFeedSql = feedSchema["createSql"]!!.jsonPrimitive.content
            .replace("\${TABLE_NAME}", "ecosystem_feed")
            .replace(Regex("\\s+"), " ")
            .trim()

        assertEquals(expectedCompanionSql, executedSql[0].replace(Regex("\\s+"), " ").trim())
        assertEquals(expectedFeedSql, executedSql[1].replace(Regex("\\s+"), " ").trim())

        val expectedFeedIndices = feedSchema["indices"]!!.jsonArray.map {
            it.jsonObject["createSql"]!!.jsonPrimitive.content
                .replace("\${TABLE_NAME}", "ecosystem_feed")
                .trim()
        }
        assertEquals(expectedFeedIndices, executedSql.drop(2).map { it.trim() })
    }
}
