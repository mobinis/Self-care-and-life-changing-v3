package com.selfcarehero.nativeapp

import androidx.sqlite.db.SupportSQLiteDatabase
import com.selfcarehero.nativeapp.data.AppDatabase
import com.selfcarehero.nativeapp.data.toDomainRecord
import com.selfcarehero.nativeapp.data.toEntity
import com.selfcarehero.nativeapp.domain.AlarmInstanceRecord
import com.selfcarehero.nativeapp.domain.AlarmInstanceState
import com.selfcarehero.nativeapp.domain.AlarmInstanceStateMachine
import com.selfcarehero.nativeapp.domain.AlarmNextTriggerCalculator
import com.selfcarehero.nativeapp.domain.MultiDayAlarm
import com.selfcarehero.nativeapp.domain.PendingSnoozeRecord
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.lang.reflect.Proxy
import java.time.LocalDateTime
import java.time.ZoneId

class AlarmInstanceStateMachineTest {
    private val utcZone = ZoneId.of("UTC")

    private fun epoch(iso: String): Long =
        LocalDateTime.parse(iso).atZone(utcZone).toInstant().toEpochMilli()

    @Test
    fun stateTransitionsCoverScheduledRingingSnoozedDismissedAndMissed() {
        val t0 = epoch("2026-06-01T07:00:00")
        val sched = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = listOf(
                MultiDayAlarm(
                    id = "morning_wake",
                    label = "Wake Up",
                    times = listOf("08:00"),
                    startDate = "2026-06-01",
                    deliveryMode = "hard",
                    snoozeDurationMinutes = 7,
                    enabled = true
                )
            ),
            nowEpochMs = t0,
            zoneId = utcZone
        ).single()

        val created = AlarmInstanceStateMachine.createScheduled(sched, nowMs = t0)
        assertEquals(AlarmInstanceState.SCHEDULED, created.state)
        assertEquals(created.plannedTriggerMs, created.effectiveTriggerMs)

        // Entity round-trip preserves every field accurately
        val roundTripped = created.toEntity().toDomainRecord()
        assertEquals(created, roundTripped)

        // Re-scheduling updates fields while keeping original createdAtMs
        val laterSched = AlarmInstanceStateMachine.createOrUpdateScheduled(created, sched, nowMs = t0 + 10_000L)
        assertEquals(t0, laterSched.createdAtMs)
        assertEquals(t0 + 10_000L, laterSched.updatedAtMs)

        // SCHEDULED -> RINGING -> SNOOZED -> RINGING -> DISMISSED
        val ringTime = epoch("2026-06-01T08:00:00")
        val ringing = AlarmInstanceStateMachine.transitionToRinging(laterSched, ringTime)
        assertEquals(AlarmInstanceState.RINGING, ringing.state)

        val snoozed = AlarmInstanceStateMachine.transitionToSnoozed(ringing, snoozeMinutes = 7, nowMs = ringTime + 5_000L)
        assertEquals(AlarmInstanceState.SNOOZED, snoozed.state)
        assertEquals(ringTime + 5_000L + 7 * 60_000L, snoozed.snoozeUntilMs)
        assertEquals(snoozed.snoozeUntilMs, snoozed.effectiveTriggerMs)

        val reRinging = AlarmInstanceStateMachine.transitionToRinging(snoozed, nowMs = snoozed.snoozeUntilMs!!)
        assertEquals(AlarmInstanceState.RINGING, reRinging.state)

        val missed = AlarmInstanceStateMachine.transitionToMissed(reRinging, nowMs = snoozed.snoozeUntilMs!! + 600_000L)
        assertEquals(AlarmInstanceState.MISSED, missed.state)

        val dismissed = AlarmInstanceStateMachine.transitionToDismissed(ringing, nowMs = ringTime + 15_000L)
        assertEquals(AlarmInstanceState.DISMISSED, dismissed.state)
        assertNull(dismissed.snoozeUntilMs)
    }

    @Test
    fun rebootWhileSnoozedAndInterruptedRingingReconcileCleanly() {
        val now = epoch("2026-06-01T09:00:00")

        val futureSnooze = AlarmInstanceRecord(
            instanceId = "snooze:a_wake",
            sourceId = "a_wake",
            uniqueKey = "snooze:a_wake",
            sourceType = "multi_day_alarm",
            title = "Wake Up (Snoozed 10m)",
            message = "Get up",
            state = AlarmInstanceState.SNOOZED,
            deliveryMode = "hard",
            plannedTriggerMs = now + 4 * 60_000L,
            snoozeUntilMs = now + 4 * 60_000L,
            snoozeMinutes = 10,
            createdAtMs = now - 6 * 60_000L,
            updatedAtMs = now - 6 * 60_000L
        )
        val nearPastScheduled = futureSnooze.copy(
            instanceId = "mda:a_meds:08:55",
            uniqueKey = "mda:a_meds:08:55",
            sourceId = "a_meds",
            title = "Meds",
            state = AlarmInstanceState.SCHEDULED,
            plannedTriggerMs = now - 5 * 60_000L,
            snoozeUntilMs = null
        )
        val staleOverdue = futureSnooze.copy(
            instanceId = "mda:a_old:08:00",
            uniqueKey = "mda:a_old:08:00",
            sourceId = "a_old",
            title = "Too Old",
            state = AlarmInstanceState.SCHEDULED,
            plannedTriggerMs = now - 60 * 60_000L,
            snoozeUntilMs = null
        )
        val interruptedRinging = futureSnooze.copy(
            instanceId = "mda:a_ringing:08:58",
            uniqueKey = "mda:a_ringing:08:58",
            sourceId = "a_ringing",
            title = "Cut off by battery",
            state = AlarmInstanceState.RINGING,
            plannedTriggerMs = now - 2 * 60_000L,
            snoozeUntilMs = null
        )
        val alreadyDismissed = futureSnooze.copy(
            instanceId = "mda:a_done:07:00",
            uniqueKey = "mda:a_done:07:00",
            sourceId = "a_done",
            state = AlarmInstanceState.DISMISSED
        )

        val plan = AlarmInstanceStateMachine.reconcileAfterReboot(
            persisted = listOf(futureSnooze, nearPastScheduled, staleOverdue, interruptedRinging, alreadyDismissed),
            nowMs = now
        )

        assertEquals(2, plan.activeToSchedule.size)
        assertEquals("mda:a_meds:08:55", plan.activeToSchedule[0].uniqueKey) // catch-up +1500ms comes before +4m snooze
        assertEquals(now + 1_500L, plan.activeToSchedule[0].effectiveTriggerMs)
        assertEquals("snooze:a_wake", plan.activeToSchedule[1].uniqueKey)
        assertEquals(AlarmInstanceState.SNOOZED, plan.activeToSchedule[1].state)

        // Overdue > 15m AND interrupted RINGING -> MISSED
        val missedKeys = plan.transitionedToMissed.map { it.uniqueKey }.toSet()
        assertEquals(setOf("mda:a_old:08:00", "mda:a_ringing:08:58"), missedKeys)

        // Room SNOOZED record recovers even when SharedPreferences snooze list is empty after reboot/restore
        val mergedSnoozes = AlarmInstanceStateMachine.mergeActiveSnoozes(
            roomRecords = plan.activeToSchedule,
            prefSnoozes = listOf(
                PendingSnoozeRecord(
                    uniqueKey = "snooze:expired_pref",
                    sourceId = "expired_pref",
                    sourceType = "alert_item",
                    title = "Old",
                    message = "",
                    triggerAtEpochMs = now - 1_000L,
                    deliveryMode = "normal",
                    snoozeDurationMinutes = 5
                )
            ),
            nowMs = now
        )
        assertEquals(1, mergedSnoozes.size)
        assertEquals("snooze:a_wake", mergedSnoozes.single().uniqueKey)
        assertEquals(now + 4 * 60_000L, mergedSnoozes.single().triggerAtEpochMs)

        // Exclude currently ringing key during an in-process reschedule
        val livePlan = AlarmInstanceStateMachine.reconcileAfterReboot(
            persisted = listOf(interruptedRinging),
            nowMs = now,
            excludeLiveRingingKeys = setOf("mda:a_ringing:08:58")
        )
        assertTrue(livePlan.transitionedToMissed.isEmpty())
    }

    @Test
    fun twoAlarmsAtSameMinuteHaveDistinctInstancesAndHandleOverlap() {
        val now = epoch("2026-06-01T07:50:00")
        val sameMinuteAlarms = listOf(
            MultiDayAlarm(
                id = "alarm_meds",
                label = "Take Medication",
                times = listOf("08:00"),
                startDate = "2026-06-01",
                deliveryMode = "hard",
                enabled = true
            ),
            MultiDayAlarm(
                id = "alarm_water",
                label = "Drink 500ml Water",
                times = listOf("08:00"),
                startDate = "2026-06-01",
                deliveryMode = "hard",
                enabled = true
            )
        )

        val scheduled = AlarmNextTriggerCalculator.buildReschedulePlan(
            multiDayAlarms = sameMinuteAlarms,
            nowEpochMs = now,
            zoneId = utcZone
        )
        assertEquals(2, scheduled.size)
        assertEquals(scheduled[0].triggerAtEpochMs, scheduled[1].triggerAtEpochMs)
        assertNotEquals(scheduled[0].uniqueKey, scheduled[1].uniqueKey)
        assertNotEquals(scheduled[0].requestCode, scheduled[1].requestCode)
        val notifId0 = (scheduled[0].requestCode % 900_000) + 1000
        val notifId1 = (scheduled[1].requestCode % 900_000) + 1000
        assertNotEquals(notifId0, notifId1)

        val records = scheduled.map { AlarmInstanceStateMachine.createScheduled(it, now) }
        val rebooted = AlarmInstanceStateMachine.reconcileAfterReboot(records, nowMs = now + 5_000L)
        assertEquals(2, rebooted.activeToSchedule.size)

        // Simultaneous fire: first rings, second supersedes -> first MISSED, second RINGING
        val fireTime = epoch("2026-06-01T08:00:00")
        val firstRinging = AlarmInstanceStateMachine.transitionToRinging(records[0], fireTime)
        val (prevOutcome, nextOutcome) = AlarmInstanceStateMachine.handleConcurrentRing(
            currentlyRinging = firstRinging,
            incoming = records[1],
            nowMs = fireTime + 100L
        )
        assertEquals(AlarmInstanceState.MISSED, prevOutcome.state)
        assertEquals(AlarmInstanceState.RINGING, nextOutcome.state)
        assertEquals(records[1].uniqueKey, nextOutcome.uniqueKey)
    }

    @Test
    fun sameMinuteCollisionRespectsDeliveryPriorityAndValidTransitions() {
        assertTrue(AlarmInstanceStateMachine.isValidTransition(AlarmInstanceState.SCHEDULED, AlarmInstanceState.RINGING))
        assertTrue(AlarmInstanceStateMachine.isValidTransition(AlarmInstanceState.RINGING, AlarmInstanceState.SNOOZED))
        assertFalse(AlarmInstanceStateMachine.isValidTransition(AlarmInstanceState.DISMISSED, AlarmInstanceState.SNOOZED))

        val minuteBase = 1_700_040_000_000L
        val normalFresh = AlarmInstanceRecord(
            instanceId = "rm:water",
            sourceId = "water",
            uniqueKey = "rm:water",
            sourceType = "alert_item",
            title = "Drink Water",
            message = "Hydrate",
            state = AlarmInstanceState.SCHEDULED,
            deliveryMode = "normal",
            plannedTriggerMs = minuteBase,
            createdAtMs = minuteBase - 60_000L,
            updatedAtMs = minuteBase - 60_000L
        )
        val hardAlarm = normalFresh.copy(
            instanceId = "mda:meds",
            uniqueKey = "mda:meds",
            sourceId = "meds",
            sourceType = "multi_day_alarm",
            title = "Take Meds",
            deliveryMode = "hard",
            createdAtMs = minuteBase - 30_000L
        )
        val hardSnoozed = hardAlarm.copy(
            instanceId = "snooze:workout",
            uniqueKey = "snooze:workout",
            sourceId = "workout",
            title = "Workout (Snoozed 5m)",
            state = AlarmInstanceState.SNOOZED,
            snoozeUntilMs = minuteBase,
            createdAtMs = minuteBase - 10_000L
        )

        val res1 = AlarmInstanceStateMachine.resolveSameMinuteCollision(
            candidates = listOf(normalFresh, hardAlarm, hardSnoozed),
            activeRinging = emptyList(),
            nowMs = minuteBase + 2_000L
        )!!
        assertEquals("snooze:workout", res1.winner.uniqueKey)
        assertEquals(AlarmInstanceState.RINGING, res1.winner.state)
        assertEquals(2, res1.superseded.size)
        assertTrue(res1.superseded.all { it.state == AlarmInstanceState.MISSED })

        val activeHard = hardAlarm.copy(state = AlarmInstanceState.RINGING)
        val res2 = AlarmInstanceStateMachine.resolveSameMinuteCollision(
            candidates = listOf(normalFresh),
            activeRinging = listOf(activeHard),
            nowMs = minuteBase + 5_000L
        )!!
        assertEquals("mda:meds", res2.winner.uniqueKey)
        assertEquals(listOf("rm:water"), res2.superseded.map { it.uniqueKey })

        val laterAlarm = normalFresh.copy(
            instanceId = "rm:later",
            uniqueKey = "rm:later",
            plannedTriggerMs = minuteBase + 5 * 60_000L
        )
        val res3 = AlarmInstanceStateMachine.resolveSameMinuteCollision(
            candidates = listOf(laterAlarm),
            activeRinging = listOf(activeHard),
            nowMs = minuteBase + 5 * 60_000L
        )!!
        assertEquals("rm:later", res3.winner.uniqueKey)
        assertEquals("mda:meds", res3.superseded.single().uniqueKey)
    }

    @Test
    fun migration2To3SqlMatchesExportedRoomSchemaV3() {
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
        AppDatabase.MIGRATION_2_3.migrate(recordingDb)

        assertEquals(2, AppDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, AppDatabase.MIGRATION_2_3.endVersion)
        assertEquals(5, executedSql.size)

        val schemaFile = listOf(
            File("schemas/com.selfcarehero.nativeapp.data.AppDatabase/3.json"),
            File("app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/3.json"),
            File("native/app/schemas/com.selfcarehero.nativeapp.data.AppDatabase/3.json")
        ).first { it.exists() }
        val schemaRoot = SanctuaryJson.parseToJsonElement(schemaFile.readText()).jsonObject
        val dbObj = schemaRoot["database"]!!.jsonObject
        assertEquals(3, dbObj["version"]!!.jsonPrimitive.content.toInt())

        val alarmInstancesSchema = dbObj["entities"]!!.jsonArray
            .map { it.jsonObject }
            .first { it["tableName"]!!.jsonPrimitive.content == "alarm_instances" }

        val expectedCreateSql = alarmInstancesSchema["createSql"]!!.jsonPrimitive.content
            .replace("\${TABLE_NAME}", "alarm_instances")
            .replace(Regex("\\s+"), " ")
            .trim()
        val actualCreateSql = executedSql.first().replace(Regex("\\s+"), " ").trim()
        assertEquals(expectedCreateSql, actualCreateSql)

        val expectedIndices = alarmInstancesSchema["indices"]!!.jsonArray.map {
            it.jsonObject["createSql"]!!.jsonPrimitive.content
                .replace("\${TABLE_NAME}", "alarm_instances")
                .trim()
        }
        assertEquals(expectedIndices, executedSql.drop(1).map { it.trim() })
        assertFalse(actualCreateSql.contains("DEFAULT "))
    }
}
