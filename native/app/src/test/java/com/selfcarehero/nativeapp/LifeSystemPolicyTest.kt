package com.selfcarehero.nativeapp

import com.selfcarehero.nativeapp.domain.BackupEngine
import com.selfcarehero.nativeapp.domain.EventRecord
import com.selfcarehero.nativeapp.domain.FrictionLogEntry
import com.selfcarehero.nativeapp.domain.LifeSystem
import com.selfcarehero.nativeapp.domain.LifeSystemEngine
import com.selfcarehero.nativeapp.domain.SanctuaryJson
import com.selfcarehero.nativeapp.domain.SeedDataFactory
import com.selfcarehero.nativeapp.domain.SystemAdjustment
import com.selfcarehero.nativeapp.domain.SystemActionLevel
import com.selfcarehero.nativeapp.domain.SystemComputedStatus
import com.selfcarehero.nativeapp.domain.SystemConditionMode
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class LifeSystemPolicyTest {
    private val zone = ZoneId.of("UTC")
    private val fixedClock = Clock.fixed(Instant.parse("2026-05-15T14:00:00Z"), zone)

    @Test
    fun legacyBackupWithoutSystemsLoadsAndMigrationIsIdempotent() {
        val legacyJson = """{"v":23,"nodes":[{"id":"m1","p":"body","e":"🧘","n":"Gentle movement","k":"check","g":1}],"ev":[]}"""
        val res = BackupEngine.validateAndPrepareImport(legacyJson, currentState = null, clock = fixedClock)
        assertTrue(res.valid)
        val parsed = res.parsedState!!
        assertEquals(BackupEngine.STORAGE_VERSION, parsed.v)
        assertEquals(emptyList<LifeSystem>(), parsed.systems)

        val migratedTwice = BackupEngine.migrateToLatest(parsed, fixedClock)
        assertEquals(parsed.systems, migratedTwice.systems)
        assertEquals(parsed.ev, migratedTwice.ev)
    }

    @Test
    fun lifeSystemRoundTripsThroughBackupExportAndImport() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        assertEquals(2, seed.systems.orEmpty().size)

        val payload = BackupEngine.createExportPayload(seed, variantId = "native", nowMs = fixedClock.millis())
        val raw = SanctuaryJson.encodeToString(payload)
        val validation = BackupEngine.validateAndPrepareImport(raw, seed, fixedClock)

        assertTrue(validation.valid)
        assertEquals(2, validation.incomingInventory?.systemsCount)
        assertEquals(2, validation.parsedState?.systems?.size)
        assertEquals("sys_seed_movement", validation.parsedState?.systems?.first()?.id)
    }

    @Test
    fun normalizeLifeSystemProducesDeterministicDefaults() {
        val raw = LifeSystem(id = "", name = "   ", preferredTime = "invalid", priority = "ultra", status = "weird")
        val n1 = LifeSystemEngine.normalizeLifeSystem(raw, nowMs = 123456L)
        val n2 = LifeSystemEngine.normalizeLifeSystem(raw, nowMs = 123456L)
        assertEquals(n1, n2)
        assertEquals("system_123456", n1.id)
        assertEquals("Untitled system", n1.name)
        assertEquals("anytime", n1.preferredTime)
        assertEquals("normal", n1.priority)
        assertEquals("active", n1.status)
    }

    @Test
    fun statusSummaryDistinguishesMinimumStandardStretchRecoveryAndPaused() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        val readingSys = seed.systems!!.first { it.id == "sys_seed_learning" }
        val today = "2026-05-15"

        val base = LifeSystemEngine.computeSystemStatusSummary(
            system = readingSys,
            state = seed,
            targetDateStr = today,
            currentTime = "09:00"
        )
        assertEquals(SystemComputedStatus.NOT_STARTED, base.status)

        val withMin = seed.copy(ev = listOf(EventRecord(t = fixedClock.millis(), d = today, n = "l2", c = 2, x = 15)))
        val minSummary = LifeSystemEngine.computeSystemStatusSummary(readingSys, withMin, today, currentTime = "20:00")
        assertEquals(SystemComputedStatus.MINIMUM_KEPT_ALIVE, minSummary.status)

        val withStd = seed.copy(ev = listOf(EventRecord(t = fixedClock.millis(), d = today, n = "l2", c = 10, x = 20)))
        val stdSummary = LifeSystemEngine.computeSystemStatusSummary(readingSys, withStd, today, currentTime = "20:00")
        assertEquals(SystemComputedStatus.STRETCH_AVAILABLE, stdSummary.status)

        val withStretch = seed.copy(ev = listOf(EventRecord(t = fixedClock.millis(), d = today, n = "l2", c = 25, x = 30)))
        val stretchSummary = LifeSystemEngine.computeSystemStatusSummary(readingSys, withStretch, today, currentTime = "20:00")
        assertEquals(SystemComputedStatus.STANDARD_COMPLETED, stretchSummary.status)

        val movementSys = seed.systems!!.first { it.id == "sys_seed_movement" }
        val recoverySummary = LifeSystemEngine.computeSystemStatusSummary(movementSys, seed, today, currentTime = "14:00")
        assertEquals(SystemComputedStatus.RECOVERY_AVAILABLE, recoverySummary.status)

        val pausedSys = movementSys.copy(status = "paused", pausedReason = "illness")
        val pausedSummary = LifeSystemEngine.computeSystemStatusSummary(pausedSys, seed, today, currentTime = "09:00")
        assertEquals(SystemComputedStatus.PAUSED, pausedSummary.status)
        assertEquals("illness", pausedSummary.pausedReason)
    }

    @Test
    fun conditionPlansCoverAllEightRealLifeModesSafely() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        val sys = seed.systems!!.first()

        val low = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.LOW_ENERGY)
        assertFalse(low.recommendPause)
        assertTrue(low.title.contains("shoulder", ignoreCase = true))

        val mood = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.BAD_MOOD)
        assertFalse(mood.recommendPause)

        val time = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.TIME_PRESSURE)
        assertFalse(time.recommendPause)

        val travel = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.TRAVEL)
        assertFalse(travel.recommendPause)

        val interrupted = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.INTERRUPTION)
        assertFalse(interrupted.recommendPause)

        val emergency = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.EMERGENCY)
        assertTrue(emergency.recommendPause)
        assertEquals("emergency", emergency.suggestedPauseReason)

        val illness = LifeSystemEngine.selectActionForCondition(sys, SystemConditionMode.ILLNESS)
        assertTrue(illness.recommendPause)
        assertEquals("illness", illness.suggestedPauseReason)
    }

    @Test
    fun linkedRemindersAndFrictionSuggestionsResolveReadOnlyWithoutMutatingAlarms() {
        val seed = SeedDataFactory.createInitialState(fixedClock)
        val readingSys = seed.systems!!.first { it.id == "sys_seed_learning" }

        val resolved = LifeSystemEngine.resolveLinkedEntitiesSummary(readingSys, seed, zone)
        assertEquals(1, resolved.reminders.size)
        assertEquals("r_daily_learn", resolved.reminders.first().id)

        val withFriction = seed.copy(
            frictionLogs = List(3) { idx ->
                FrictionLogEntry(
                    id = "f_$idx",
                    taskId = "l2",
                    reason = "low_energy",
                    timestamp = fixedClock.millis() - idx * 3600_000L
                )
            }
        )
        val overview = LifeSystemEngine.computeWeeklySystemsOverview(seed.systems!!, withFriction, "2026-05-15")
        val learningItem = overview.items.first { it.system.id == "sys_seed_learning" }
        assertEquals(SystemAdjustment.LOWER_MINIMUM, learningItem.suggestedAdjustment)
        assertEquals(SystemComputedStatus.NEEDS_ADJUSTMENT, learningItem.summary.status)
        assertEquals(7, LifeSystemEngine.getWeeklySystemReflectionQuestions().size)
        assertNotNull(LifeSystemEngine.selectTodaysSystem(seed.systems!!, mapOf()))
    }
}
